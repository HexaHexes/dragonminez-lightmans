package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pins the seeded roster (issue #3): 486 ids, every one namespaced and in
 * exactly one of the twelve tiers, and the placements the issue rules on -
 * without a game runtime.
 */
class DropRosterTest {

    private static final List<String> TIERS = List.of(
            "T1", "T2", "T3", "T4", "T5", "T6",
            "BOSS_T1", "BOSS_T2", "BOSS_T3", "BOSS_T4", "BOSS_T5", "BOSS_T6");

    @Test
    void rosterIs486UniqueNamespacedIds() {
        Set<String> seen = new HashSet<>();
        int total = 0;
        for (String tier : TIERS) {
            for (String id : DropRoster.idsFor(tier)) {
                assertTrue(id.contains(":"), "id without a namespace: " + id);
                assertTrue(seen.add(id), "id in two tiers: " + id);
                total++;
            }
        }
        assertEquals(486, total);
    }

    @Test
    void theIssueKeyPlacementsHold() {
        assertTrue(DropRoster.T1.contains("dragonminez:bandit"));
        assertTrue(DropRoster.T2.contains("dragonminez:saga_friezasoldier01"));
        // The dinos pay only while humanoidDropsOnly is off - tagged, not seeded out.
        assertTrue(DropRoster.T3.contains("dragonminez:dino1"));
        assertTrue(DropRoster.BOSS_T6.contains("dmzsparking:saga_beerus"));
        assertFalse(DropRoster.BOSS_T6.contains("dragonminez:bandit"));
    }

    @Test
    void idsForIsKeyedByLevelNameAndSafeOnUnknowns() {
        assertSame(DropRoster.T2, DropRoster.idsFor("T2"));
        assertSame(DropRoster.BOSS_T3, DropRoster.idsFor("BOSS_T3"));
        assertTrue(DropRoster.idsFor("nonsense").isEmpty());
        assertTrue(DropRoster.idsFor("").isEmpty());
    }
}
