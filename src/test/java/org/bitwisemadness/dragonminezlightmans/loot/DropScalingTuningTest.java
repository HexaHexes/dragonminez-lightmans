package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.junit.jupiter.api.Test;

/**
 * Pins the drop-scaling tuning layer (issue #35): the JSON parse (the
 * lore pack's shape, junk rejected), the merge (later files win per
 * field), the resolve layering (TOML = hard clamps, no JSON = the #17
 * curve exactly), and the tunable baseline / step knobs feeding the
 * curve.
 */
class DropScalingTuningTest {

    private static final double EPSILON = 1.0E-9;

    private static DropScalingTuning.Supplied parse(String json) {
        return DropScalingTuning.parse(JsonParser.parseString(json));
    }

    @Test
    void parsesTheLoreShapeAndIgnoresExtras() {
        DropScalingTuning.Supplied supplied = parse(""
                + "{\"baseline\": 100.0, \"stepPerDecade\": 1.0,"
                + " \"min\": 0.25, \"max\": 6.0, \"note\": \"ignored\"}");
        assertEquals(100.0D, supplied.baseline(), EPSILON);
        assertEquals(1.0D, supplied.stepPerDecade(), EPSILON);
        assertEquals(0.25D, supplied.min(), EPSILON);
        assertEquals(6.0D, supplied.max(), EPSILON);
    }

    @Test
    void absentOrJunkFieldsStayNull() {
        DropScalingTuning.Supplied empty = parse("{}");
        assertNull(empty.baseline());
        assertNull(empty.stepPerDecade());
        assertNull(empty.min());
        assertNull(empty.max());

        DropScalingTuning.Supplied junk = parse(""
                + "{\"baseline\": 0, \"stepPerDecade\": -1,"
                + " \"min\": \"low\", \"max\": 1e999}");
        assertNull(junk.baseline(), "a non-positive baseline is rejected");
        assertNull(junk.stepPerDecade(), "a non-positive step is rejected");
        assertNull(junk.min(), "non-numbers are rejected");
        assertNull(junk.max(), "non-finite numbers are rejected");

        assertNull(parse("[1, 2]").baseline());
        assertNull(DropScalingTuning.parse(null).baseline());
    }

    @Test
    void noJsonAppliesTheTomlDirectly() {
        DropScalingTuning.Resolved resolved = DropScalingTuning
                .resolve(DropScalingTuning.Supplied.EMPTY, 0.25D, 4.0D);
        assertEquals(100.0D, resolved.baseline(), EPSILON);
        assertEquals(1.0D, resolved.stepPerDecade(), EPSILON);
        assertEquals(0.25D, resolved.min(), EPSILON);
        assertEquals(4.0D, resolved.max(), EPSILON);

        // The no-file path is the issue #17 curve, both drivers.
        for (long power : new long[] {0L, 25L, 100L, 1_000L, 1_000_000L}) {
            assertEquals(DropScaling.fromBattlePower(power, 0.25D, 4.0D),
                    DropScaling.fromBattlePower(power, resolved.baseline(),
                            resolved.stepPerDecade(), resolved.min(), resolved.max()),
                    EPSILON);
        }
        assertEquals(DropScaling.fromVanillaStats(37.0D, 6.0D, 0.25D, 4.0D),
                DropScaling.fromVanillaStats(37.0D, 6.0D, resolved.min(), resolved.max()),
                EPSILON);
    }

    @Test
    void loreJsonReproducesTheCurveInsideTheDefaultClamp() {
        DropScalingTuning.Resolved resolved = DropScalingTuning.resolve(parse(""
                + "{\"baseline\": 100.0, \"stepPerDecade\": 1.0,"
                + " \"min\": 0.25, \"max\": 6.0}"), 0.25D, 6.0D);
        assertEquals(0.25D, resolved.min(), EPSILON);
        assertEquals(6.0D, resolved.max(), EPSILON);
        assertEquals(1.0D, DropScaling.fromBattlePower(100, resolved.baseline(),
                resolved.stepPerDecade(), resolved.min(), resolved.max()), EPSILON);
        // One step per decade from 100: a million power is five steps, not a cap hit.
        assertEquals(5.0D, DropScaling.fromBattlePower(1_000_000, resolved.baseline(),
                resolved.stepPerDecade(), resolved.min(), resolved.max()), EPSILON);
        // A billion still clamps at the ceiling.
        assertEquals(6.0D, DropScaling.fromBattlePower(1_000_000_000L,
                resolved.baseline(), resolved.stepPerDecade(),
                resolved.min(), resolved.max()), EPSILON);
    }

    @Test
    void theJsonBandCanNeverEscapeTheTomlClamps() {
        DropScalingTuning.Resolved resolved = DropScalingTuning
                .resolve(parse("{\"min\": 0.1, \"max\": 12.0}"), 0.25D, 4.0D);
        assertEquals(0.25D, resolved.min(), EPSILON);
        assertEquals(4.0D, resolved.max(), EPSILON);
        // Untouched knobs keep their fallbacks.
        assertEquals(100.0D, resolved.baseline(), EPSILON);
        assertEquals(1.0D, resolved.stepPerDecade(), EPSILON);

        // A band the clamps collapse is never inverted.
        DropScalingTuning.Resolved collapsed = DropScalingTuning
                .resolve(parse("{\"min\": 5.0, \"max\": 3.0}"), 0.25D, 64.0D);
        assertEquals(5.0D, collapsed.min(), EPSILON);
        assertEquals(5.0D, collapsed.max(), EPSILON);
        assertTrue(collapsed.min() <= collapsed.max(), "the band must stay usable");
    }

    @Test
    void baselineAndStepRetuneTheCurve() {
        DropScalingTuning.Resolved resolved = DropScalingTuning
                .resolve(parse("{\"baseline\": 1000.0, \"stepPerDecade\": 2.0}"),
                        0.25D, 64.0D);
        // x1.0 sits on the new baseline, two steps per decade beyond it.
        assertEquals(1.0D, DropScaling.fromBattlePower(1_000, resolved.baseline(),
                resolved.stepPerDecade(), resolved.min(), resolved.max()), EPSILON);
        assertEquals(3.0D, DropScaling.fromBattlePower(10_000, resolved.baseline(),
                resolved.stepPerDecade(), resolved.min(), resolved.max()), EPSILON);
        assertEquals(5.0D, DropScaling.fromBattlePower(100_000, resolved.baseline(),
                resolved.stepPerDecade(), resolved.min(), resolved.max()), EPSILON);
    }

    @Test
    void laterFilesWinPerField() {
        DropScalingTuning.Supplied merged = DropScalingTuning.merge(
                parse("{\"baseline\": 100.0, \"max\": 4.0}"),
                parse("{\"max\": 6.0}"));
        assertEquals(100.0D, merged.baseline(), EPSILON);
        assertEquals(6.0D, merged.max(), EPSILON);
        assertNull(merged.min(), "an absent field keeps the earlier value");

        DropScalingTuning.Supplied unchanged = DropScalingTuning.merge(merged, null);
        assertEquals(6.0D, unchanged.max(), EPSILON);
        assertEquals(100.0D, unchanged.baseline(), EPSILON);
    }

    @Test
    void applyRunsBeforeTheConfigIsLoaded() {
        // The initial data reload runs before the server config loads, so
        // apply must parse and log without touching ServerConfig - the
        // gametest gate executes this same path on every boot.
        Map<ResourceLocation, JsonElement> files = new HashMap<>();
        files.put(ResourceLocation.parse("testpack:drop_scaling/curve"),
                JsonParser.parseString("{\"baseline\": 50.0, \"max\": 3.0}"));
        assertDoesNotThrow(() -> DropScalingTuning.INSTANCE.apply(files, null, null));
        assertDoesNotThrow(() -> DropScalingTuning.INSTANCE.apply(Map.of(), null, null));
    }

    @Test
    void theConfigCeilingDefaultIsSix() {
        assertEquals(6.0D, ServerConfig.DROP_SCALING_MAX.getDefault(), EPSILON);
        assertEquals(0.25D, ServerConfig.DROP_SCALING_MIN.getDefault(), EPSILON);
    }
}
