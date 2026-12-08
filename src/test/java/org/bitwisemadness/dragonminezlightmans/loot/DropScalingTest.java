package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the drop scaling curve (issue #17): the logarithmic battle-power
 * driver against the peak-human baseline of 100 (so transformations and
 * lore millions stay distinguishable instead of pinning the cap), the
 * vanilla driver weighted health over attack against a plain zombie
 * (20 health, 2 attack), the config clamps holding both inside the
 * configured band, and - since issue #35 - the tunable baseline and
 * steps-per-decade knobs with their degenerate-input fallbacks.
 */
class DropScalingTest {

    private static final double MIN = 0.25D;
    private static final double MAX = 4.0D;
    private static final double EPSILON = 1.0E-9;

    @Test
    void battlePowerStepsPerDecadeFromTheHundredBaseline() {
        assertEquals(1.0D, DropScaling.fromBattlePower(100, MIN, MAX), EPSILON);
        assertEquals(2.0D, DropScaling.fromBattlePower(1_000, MIN, MAX), EPSILON);
        assertEquals(3.0D, DropScaling.fromBattlePower(10_000, MIN, MAX), EPSILON);
        // Lore-scale power (a transformed fighter at a million) clamps.
        assertEquals(MAX, DropScaling.fromBattlePower(1_000_000, MIN, MAX), EPSILON);
        assertEquals(MAX, DropScaling.fromBattlePower(1_000_000_000L, MIN, MAX), EPSILON);
        // A weak mob still drops less than stock, floored at the config min.
        double weak = DropScaling.fromBattlePower(25, MIN, MAX);
        assertEquals(1.0D + Math.log10(0.25D), weak, EPSILON);
        assertTrue(weak < 1.0D, "a weak mob must drop below stock");
        assertEquals(MIN, DropScaling.fromBattlePower(0, MIN, MAX), EPSILON);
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

    @Test
    void baselineAndStepAreTunable() {
        // Two steps per decade: x1.0 at the baseline, +2 per tenfold beyond.
        assertEquals(3.0D, DropScaling.fromBattlePower(1_000, 100.0D, 2.0D, MIN, 64.0D),
                EPSILON);
        // A shifted baseline moves the x1.0 point with it.
        assertEquals(1.0D, DropScaling.fromBattlePower(1_000, 1_000.0D, 1.0D, MIN, 64.0D),
                EPSILON);
        assertEquals(2.0D, DropScaling.fromBattlePower(10_000, 1_000.0D, 1.0D, MIN, 64.0D),
                EPSILON);
        // Degenerate knobs fall back to the defaults instead of dividing by zero.
        assertEquals(1.0D, DropScaling.fromBattlePower(100, 0.0D, 1.0D, MIN, 64.0D),
                EPSILON);
        assertEquals(2.0D, DropScaling.fromBattlePower(1_000, 100.0D, 0.0D, MIN, 64.0D),
                EPSILON);
    }
}
