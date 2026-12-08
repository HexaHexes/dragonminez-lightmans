package org.bitwisemadness.dragonminezlightmans.loot;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * The drop curve's datapack tuning (issue #35, the reader half): a
 * {@code data/<ns>/drop_scaling/*.json} listener - the exact shape
 * {@link org.bitwisemadness.dragonminezlightmans.economy.YenPrices} uses
 * for {@code price_table} - that supplies the curve's baseline, steps per
 * decade and band, so a pack recalibrates with {@code /reload} instead of
 * a restart. Any namespace is read: datapacks are global, so the lore
 * mod's pack loads like any other.
 *
 * <p>Layering (the Option A ruling): the config's {@code dropScalingMin}
 * and {@code dropScalingMax} are the <em>hard clamps</em> - the effective
 * band is the JSON's, bounded by them - and with no JSON anywhere the
 * TOML values apply directly with the formula defaults, so the no-file
 * path is the issue #17 curve unchanged. Parse, merge and resolve are
 * pure and unit-tested; only {@link #apply} and {@link #effective} touch
 * Forge. Files merge per field in resource-id order (later ids win), so
 * a partial file can retune one knob without restating the rest.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DropScalingTuning extends SimpleJsonResourceReloadListener {

    /** The datapack root: {@code data/<ns>/drop_scaling/<file>.json}. */
    public static final String ROOT = "drop_scaling";

    /** The shared instance the reload event registers. */
    public static final DropScalingTuning INSTANCE = new DropScalingTuning();

    private volatile Supplied supplied = Supplied.EMPTY;

    private DropScalingTuning() {
        super(new Gson(), ROOT);
    }

    /** Registers the tuning with server data reloads (mod constructor path). */
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /**
     * One file's supplied fields: {@code null} means "not supplied - use
     * the fallback". Absent, non-numeric, non-finite and (for baseline and
     * step) non-positive values all parse to {@code null}, so junk can
     * never reach the curve.
     */
    public record Supplied(Double baseline, Double stepPerDecade, Double min, Double max) {

        /** No file at all: every field falls back. */
        static final Supplied EMPTY = new Supplied(null, null, null, null);
    }

    /** The effective tuning: supplied values bounded by the TOML clamps. */
    public record Resolved(double baseline, double stepPerDecade, double min, double max) {
    }

    /**
     * The tuning the curve runs on right now: the datapack's values
     * bounded by the live config clamps. With no JSON anywhere this is
     * exactly the TOML pair with the formula defaults - the no-file path
     * of issue #17. Production calls this per kill from
     * {@code CoinDropRewrite.multiplierFor}.
     *
     * @return the effective baseline, step and band
     */
    public static Resolved effective() {
        return resolve(INSTANCE.supplied, ServerConfig.dropScalingMin(),
                ServerConfig.dropScalingMax());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
            ResourceManager resourceManager, ProfilerFiller profiler) {
        List<ResourceLocation> ids = new ArrayList<>(map.keySet());
        ids.sort(Comparator.naturalOrder());
        Supplied merged = Supplied.EMPTY;
        for (ResourceLocation id : ids) {
            merged = merge(merged, parse(map.get(id)));
        }
        supplied = merged;
        // No config read here: the initial data reload runs before the
        // server config is loaded (the gametest gate proves it) - the
        // TOML clamps are applied at read time, in effective().
        if (merged.baseline() == null && merged.stepPerDecade() == null
                && merged.min() == null && merged.max() == null) {
            DragonMineZLightmans.LOGGER.info(
                    "Drop scaling tuning: no datapack file - the config clamps are the curve");
        } else {
            DragonMineZLightmans.LOGGER.info(
                    "Drop scaling tuning: baseline={}, step/decade={}, band={}..{}"
                            + " (the config clamps bound the band)",
                    merged.baseline() == null
                            ? Double.valueOf(DropScaling.BATTLE_POWER_BASELINE)
                            : merged.baseline(),
                    merged.stepPerDecade() == null
                            ? Double.valueOf(DropScaling.DEFAULT_STEP_PER_DECADE)
                            : merged.stepPerDecade(),
                    merged.min(), merged.max());
        }
    }

    /**
     * One tuning file's fields - the pure half, unit-tested without a
     * resource manager. Files that are not objects (or are null)
     * contribute nothing.
     *
     * @param file one parsed drop-scaling file
     * @return what the file supplies, every field null when it supplies nothing
     */
    static Supplied parse(JsonElement file) {
        if (file == null || !file.isJsonObject()) {
            return Supplied.EMPTY;
        }
        JsonObject root = file.getAsJsonObject();
        return new Supplied(positive(root, "baseline"), positive(root, "stepPerDecade"),
                finite(root, "min"), finite(root, "max"));
    }

    /**
     * Merges one file's fields over the running view: a supplied field
     * wins, an absent one keeps the earlier value, so files can split the
     * knobs between them.
     *
     * @param base     the fields merged so far
     * @param incoming one file's fields (null-safe)
     * @return the merged view
     */
    static Supplied merge(Supplied base, Supplied incoming) {
        if (incoming == null) {
            return base;
        }
        return new Supplied(
                incoming.baseline() != null ? incoming.baseline() : base.baseline(),
                incoming.stepPerDecade() != null ? incoming.stepPerDecade() : base.stepPerDecade(),
                incoming.min() != null ? incoming.min() : base.min(),
                incoming.max() != null ? incoming.max() : base.max());
    }

    /**
     * The effective tuning for a pair of TOML clamps: every supplied
     * field replaces its fallback, the band is the supplied one bounded
     * by the clamps (it can never escape them), and nothing supplied
     * hands back exactly the TOML values with the formula defaults - the
     * no-file curve of issue #17.
     *
     * @param supplied the merged file fields (null-safe)
     * @param tomlMin  the config floor - hard clamp
     * @param tomlMax  the config ceiling - hard clamp
     * @return the baseline, step and band the curve runs on
     */
    static Resolved resolve(Supplied supplied, double tomlMin, double tomlMax) {
        Supplied data = supplied == null ? Supplied.EMPTY : supplied;
        double baseline = data.baseline() != null
                ? data.baseline() : DropScaling.BATTLE_POWER_BASELINE;
        double step = data.stepPerDecade() != null
                ? data.stepPerDecade() : DropScaling.DEFAULT_STEP_PER_DECADE;
        double min = data.min() != null ? clamp(data.min(), tomlMin, tomlMax) : tomlMin;
        double max = data.max() != null ? clamp(data.max(), tomlMin, tomlMax) : tomlMax;
        if (max < min) {
            // A band the clamps collapsed: keep it usable, never inverted.
            max = min;
        }
        return new Resolved(baseline, step, min, max);
    }

    private static Double positive(JsonObject root, String key) {
        Double value = finite(root, key);
        return value != null && value > 0.0D ? value : null;
    }

    private static Double finite(JsonObject root, String key) {
        JsonElement element = root.get(key);
        if (element == null || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isNumber()) {
            return null;
        }
        double value = element.getAsDouble();
        return Double.isFinite(value) ? value : null;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
