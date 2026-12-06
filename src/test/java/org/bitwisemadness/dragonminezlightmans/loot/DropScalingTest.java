package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pins the drop scaling curve (issue #17): battle power against the
 * peak-human baseline of 100, vanilla stats weighted health over attack
 * against a plain zombie (20 health, 2 attack), and the config clamps
 * holding both drivers inside the configured band.
 */
class DropScalingTest {

    private static final double MIN = 0.25D;
    private static final double MAX = 4.0D;
    private static final double EPSILON = 1.0E-9;

    @Test
    void battlePowerScalesFromTheHundredBaseline() {
        assertEquals(1.0D, DropScaling.fromBattlePower(100, MIN, MAX), EPSILON);
        assertEquals(0.25D, DropScaling.fromBattlePower(25, MIN, MAX), EPSILON);
        assertEquals(2.0D, DropScaling.fromBattlePower(200, MIN, MAX), EPSILON);
        // Clamped at both ends.
        assertEquals(MAX, DropScaling.fromBattlePower(1_000, MIN, MAX), EPSILON);
        assertEquals(MIN, DropScaling.fromBattlePower(0, MIN, MAX), EPSILON);
        assertEquals(0.0D, DropScaling.fromBattlePower(-5, 0.0D, MAX), EPSILON);
    }

    @Test
    void vanillaStatsWeightHealthOverAttack() {
        // A plain zombie: 0.7 x (20/20) + 0.3 x (3/2).
        assertEquals(1.15D, DropScaling.fromVanillaStats(20.0D, 3.0D, MIN, MAX), EPSILON);
        // A cow: half health, no attack.
        assertEquals(0.35D, DropScaling.fromVanillaStats(10.0D, 0.0D, MIN, MAX), EPSILON);
        // An iron golem clamps at the ceiling, a chicken at the floor.
        assertEquals(MAX, DropScaling.fromVanillaStats(100.0D, 18.0D, MIN, MAX), EPSILON);
        assertEquals(MIN, DropScaling.fromVanillaStats(4.0D, 0.0D, MIN, MAX), EPSILON);
        // Degenerate inputs stay finite.
        assertEquals(MIN, DropScaling.fromVanillaStats(0.0D, -1.0D, MIN, MAX), EPSILON);
    }
}
