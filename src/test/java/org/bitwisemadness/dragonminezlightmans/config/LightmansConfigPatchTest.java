package org.bitwisemadness.dragonminezlightmans.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.bitwisemadness.dragonminezlightmans.loot.DropRoster;
import org.junit.jupiter.api.Test;

/**
 * Pins the Lightman config patch (issues #39 and #47): the toggle stance
 * derives the exact key table (Zeni loot ids when drops are on, stock ids
 * when off, the vanilla-trader flags stood down only while trades pay this
 * mod's Zeni), the line patcher rewrites only those keys - every comment
 * and every other line surviving byte for byte, a missing key leaving the
 * file alone - the roster merge folds this mod's ids into Lightman's
 * entity droplists without disturbing a single admin entry or the chest
 * lists, and the run policy is always/once/off with once self-disabling.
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

    private static final String ROSTER_SAMPLE = "[loot.entities]\n"
            + "\t[loot.entities.lists]\n"
            + "\t\t#List of Entities that will drop loot.\n"
            + "\t\tT1=[\"minecraft:slime\"]\n"
            + "\t\tT2=[\"minecraft:zombie\",\"admin:custom\"]\n"
            + "\t\tBossT4=[\"minecraft:warden\"]\n"
            + "\t\tT6=[]\n"
            + "[loot.chests.lists]\n"
            + "\t\tT2=[\"minecraft:chests/simple_dungeon\"]\n";

    /** Issue #47: additive, section-aware, and admin entries survive. */
    @Test
    void rosterMergeFoldsTheRosterIntoTheEntityListsOnly() {
        List<String> sample = ROSTER_SAMPLE.lines().toList();
        LightmansConfigPatch.RosterMerge merge =
                LightmansConfigPatch.mergeRoster(sample);
        List<String> merged = merge.lines();

        assertEquals(sample.size(), merged.size(), "merge only rewrites lines");
        assertEquals(sample.get(0), merged.get(0));
        assertEquals(sample.get(2), merged.get(2), "comments survive");
        assertEquals(sample.get(8), merged.get(8),
                "the chest lists share the key names and stay untouched");
        assertCarries(merged, 3, DropRoster.idsFor("T1"));
        assertCarries(merged, 4, List.of("minecraft:zombie", "admin:custom"));
        assertCarries(merged, 4, DropRoster.idsFor("T2"));
        assertCarries(merged, 5, DropRoster.idsFor("BOSS_T4"));
        assertCarries(merged, 6, DropRoster.idsFor("T6"));
        assertTrue(merged.get(4).startsWith("\t\tT2=["), merged.get(4));
        assertTrue(merged.get(4).endsWith("]"), "no trailing junk: " + merged.get(4));

        Map<String, List<String>> lists = merge.lists();
        assertEquals(List.of("minecraft:zombie", "admin:custom"),
                lists.get("T2").subList(0, 2), "the admin entry leads the list");
        assertFalse(lists.get("T2").contains("minecraft:chests/simple_dungeon"),
                "the chest list is a different section");
        assertTrue(lists.get("T6").containsAll(DropRoster.idsFor("T6")));

        assertSame(merged, LightmansConfigPatch.mergeRoster(merged).lines(),
                "a second pass changes nothing");
    }

    /** A config without the section is left exactly as it stands. */
    @Test
    void rosterMergeSkipsAConfigWithoutTheEntitySection() {
        List<String> plain = List.of("# nothing here",
                "\tT2=[\"minecraft:zombie\"]");
        LightmansConfigPatch.RosterMerge merge =
                LightmansConfigPatch.mergeRoster(plain);

        assertSame(plain, merge.lines());
        assertTrue(merge.lists().isEmpty());
    }

    /** Issue #47: the run policy is always/once/off, and once turns itself off. */
    @Test
    void patchModesAreAlwaysOnceOff() {
        assertEquals(List.of("always", "once", "off"),
                LightmansConfigPatch.PATCH_MODES);
        assertEquals("always", LightmansConfigPatch.DEFAULT_MODE);
        assertTrue(LightmansConfigPatch.runs("always"));
        assertTrue(LightmansConfigPatch.runs("once"));
        assertFalse(LightmansConfigPatch.runs("off"),
                "off never touches Lightman's file");
        assertTrue(LightmansConfigPatch.selfDisables("once"),
                "once patches this boot then sets itself to off");
        assertFalse(LightmansConfigPatch.selfDisables("always"),
                "always keeps patching every boot");
    }

    private static void assertCarries(List<String> lines, int index,
            List<String> ids) {
        String line = lines.get(index);
        for (String id : ids) {
            assertTrue(line.contains("\"" + id + "\""),
                    "line " + index + " must carry " + id + ": " + line);
        }
    }
}
