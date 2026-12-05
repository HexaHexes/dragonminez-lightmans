package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the humanoid gate (issue #3): the toggle decides whether the tag
 * decides, in both states, without a game runtime.
 */
class DropGateTest {

    @Test
    void toggleOnLetsOnlyTheTaggedThrough() {
        assertTrue(DropGate.allows(true, true));
        assertFalse(DropGate.allows(true, false));
    }

    @Test
    void toggleOffLetsEveryoneThrough() {
        assertTrue(DropGate.allows(false, true));
        assertTrue(DropGate.allows(false, false));
    }
}
