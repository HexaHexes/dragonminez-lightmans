package org.bitwisemadness.dragonminezlightmans.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the Lightman config patch (issue #39): the toggle stance derives
 * the exact key table (Zeni loot ids when drops are on, stock ids when
 * off, the vanilla-trader flags stood down only while trades pay this
 * mod's Zeni), and the line patcher rewrites only those keys - every
 * comment and every other line surviving byte for byte, a missing key
 * leaving the file alone.
 */
class LightmansConfigPatchTest {

    private static final String SAMPLE = "#Loot Options\n"
            + "[loot]\n"
            + "\t#T1 loot item.\n"
            + "\tlootItemT1=\"lightmanscurrency:coin_copper\"\n"
            + "\tlootItemT6=\"lightmanscurrency:coin_netherite\"\n"
            + "[events]\n"
            + "\tlootReplacements=true\n"
            + "[villagers.modification]\n"
            + "\tchangeVanillaTrades=true\n"
            + "\tchangeWanderingTrades=true\n"
            + "\totherKey=\"keep me\"\n";

    private static List<String> sampleLines() {
        return SAMPLE.lines().toList();
    }

    @Test
    void dropsOnPinsZeniLootIdsAndKeepsEveryComment() {
        List<String> patched = LightmansConfigPatch.patchLines(sampleLines(),
                LightmansConfigPatch.stance(true, true, false));

        assertNotSame(sampleLines(), patched);
        String joined = String.join("\n", patched);
        assertTrue(joined.contains(
                "\tlootItemT1=\"dragonminez_lightmans:zeni_copper\""),
                joined);
        assertTrue(joined.contains(
                "\tlootItemT6=\"dragonminez_lightmans:zeni_netherite\""),
                joined);
        assertTrue(joined.contains("\t#T1 loot item."), "comments survive");
        assertTrue(joined.contains("#Loot Options"), "comments survive");
        assertTrue(joined.contains("\totherKey=\"keep me\""),
                "keys outside the table are untouched");
    }

    @Test
    void dropsOffRestoresStockLootIds() {
        List<String> patched = LightmansConfigPatch.patchLines(sampleLines(),
                LightmansConfigPatch.stance(false, false, false));

        String joined = String.join("\n", patched);
        assertTrue(joined.contains(
                "\tlootItemT1=\"lightmanscurrency:coin_copper\""), joined);
        assertTrue(joined.contains(
                "\tlootItemT6=\"lightmanscurrency:coin_netherite\""), joined);
    }

    @Test
    void tradesOnStandsDownLightmansVanillaConversion() {
        Map<String, String> stance = LightmansConfigPatch.stance(true, true, false);
        assertEquals("false", stance.get("changeVanillaTrades"));
        assertEquals("false", stance.get("changeModdedTrades"));
        assertEquals("false", stance.get("changeWanderingTrades"));

        List<String> patched = LightmansConfigPatch.patchLines(sampleLines(),
                stance);
        assertTrue(String.join("\n", patched)
                .contains("\tchangeVanillaTrades=false"));
    }

    @Test
    void tradesOffLeavesLightmansTraderKeysUntouched() {
        Map<String, String> stance = LightmansConfigPatch.stance(true, false, false);
        assertTrue(!stance.containsKey("changeVanillaTrades"),
                "the flags are only pinned while this mod's bridge owns them");

        List<String> patched = LightmansConfigPatch.patchLines(sampleLines(),
                stance);
        assertTrue(String.join("\n", patched)
                .contains("\tchangeVanillaTrades=true"));
    }

    @Test
    void patchingIsIdempotentAndANoOpWhenNothingMatches() {
        List<String> once = LightmansConfigPatch.patchLines(sampleLines(),
                LightmansConfigPatch.stance(true, true, false));
        List<String> twice = LightmansConfigPatch.patchLines(once,
                LightmansConfigPatch.stance(true, true, false));
        assertSame(once, twice, "a second pass changes nothing");

        List<String> untouched = List.of("# nothing here");
        assertSame(untouched,
                LightmansConfigPatch.patchLines(untouched,
                        LightmansConfigPatch.stance(true, true, false)),
                "a config without the keys is left alone");
    }

    @Test
    void chocolateSuppressionStandsDownEventLootReplacement() {
        Map<String, String> stance = LightmansConfigPatch.stance(true, true, true);
        assertEquals("false", stance.get("lootReplacements"));

        List<String> patched = LightmansConfigPatch.patchLines(sampleLines(),
                stance);
        assertTrue(String.join("\n", patched).contains("\tlootReplacements=false"));

        Map<String, String> stock = LightmansConfigPatch.stance(true, true, false);
        assertTrue(!stock.containsKey("lootReplacements"),
                "off leaves Lightman's event key untouched");
        List<String> untouched = LightmansConfigPatch.patchLines(sampleLines(),
                stock);
        assertTrue(String.join("\n", untouched)
                .contains("\tlootReplacements=true"));
    }
}
