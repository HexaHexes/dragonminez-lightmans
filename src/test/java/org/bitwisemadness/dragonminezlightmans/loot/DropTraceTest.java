package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the anomaly-trace decisions (issue #56): both probes fire on the
 * impossible states only, and the standard-coin test draws the line where
 * the designed pass-throughs begin.
 */
class DropTraceTest {

    @Test
    void lostCaptureTracesAnyNonEmptyRoll() {
        assertFalse(DropTrace.traceLostCapture(0));
        assertTrue(DropTrace.traceLostCapture(1));
        assertTrue(DropTrace.traceLostCapture(7));
    }

    @Test
    void unconvertedTracesOnlyTheImpossibleState() {
        // Forced conversion (non-Zeni ladders), standard coin in, nothing converted.
        assertTrue(DropTrace.traceUnconverted(false, true, false));
        // Pure-Zeni ladders pass through by design (the identity).
        assertFalse(DropTrace.traceUnconverted(true, true, false));
        // Nothing standard in the roll - side chains pass by design.
        assertFalse(DropTrace.traceUnconverted(false, false, false));
        // Something did convert.
        assertFalse(DropTrace.traceUnconverted(false, true, true));
    }

    @Test
    void standardCoinsAreLightmanMainAndOurZeniOnly() {
        assertTrue(DropTrace.isStandardCoin("lightmanscurrency:coin_copper"));
        assertTrue(DropTrace.isStandardCoin("lightmanscurrency:coin_netherite"));
        assertTrue(DropTrace.isStandardCoin("dragonminez_lightmans:zeni_iron"));
        assertFalse(DropTrace.isStandardCoin("lightmanscurrency:coin_chocolate_gold"));
        assertFalse(DropTrace.isStandardCoin("lightmanscurrency:coin_ancient.copper"));
        assertFalse(DropTrace.isStandardCoin("lightmanscurrency:coinpile_copper"));
        assertFalse(DropTrace.isStandardCoin("dragonminez_lightmans:dokuro_iron"));
        assertFalse(DropTrace.isStandardCoin("dragonminez_lightmans:pol_iron"));
        assertFalse(DropTrace.isStandardCoin("minecraft:emerald"));
        assertFalse(DropTrace.isStandardCoin(null));
    }
}
