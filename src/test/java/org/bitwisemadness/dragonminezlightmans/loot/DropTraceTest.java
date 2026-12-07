package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the anomaly-trace decisions (issues #56, #58 and #60): the four
 * probes fire on impossible or misconfigured states only, and the
 * standard-coin and ladder-leg tests draw the line where the designed
 * pass-throughs begin.
 */
class DropTraceTest {

    @Test
    void lostCaptureTracesAnyNonEmptyRoll() {
        assertFalse(DropTrace.traceLostCapture(0));
        assertTrue(DropTrace.traceLostCapture(1));
        assertTrue(DropTrace.traceLostCapture(7));
    }

    @Test
    void bridgeDownTracesAnyNonEmptyRoll() {
        assertFalse(DropTrace.traceBridgeDown(0));
        assertTrue(DropTrace.traceBridgeDown(1));
        assertTrue(DropTrace.traceBridgeDown(4));
    }

    @Test
    void leakFiresWithoutAStandardPayingLeg() {
        // Dokuro/Pol ladders and a standard coin in the output: impossible.
        assertTrue(DropTrace.traceLeaked(false, true));
        // A Zeni or main leg pays standard coins: survivors are correct.
        assertFalse(DropTrace.traceLeaked(true, true));
        // Nothing standard survived: conversion did its job.
        assertFalse(DropTrace.traceLeaked(false, false));
    }

    @Test
    void regionFallbackFiresInPaidRegionsOnly() {
        // A Dokuro or Pol world resolved to pure Zeni: impossible with the
        // toggles on, the documented fallback with them off - either way
        // the line carries the toggle reads.
        assertTrue(DropTrace.traceRegionFallback(true, true));
        assertFalse(DropTrace.traceRegionFallback(true, false));
        // Zeni regions resolve to Zeni by design and stay silent.
        assertFalse(DropTrace.traceRegionFallback(false, true));
        assertFalse(DropTrace.traceRegionFallback(false, false));
    }

    @Test
    void standardPayingLegsAreZeniAndMain() {
        assertTrue(DropTrace.isStandardPaying("zeni"));
        assertTrue(DropTrace.isStandardPaying("main"));
        assertFalse(DropTrace.isStandardPaying("dokuro"));
        assertFalse(DropTrace.isStandardPaying("pol"));
        assertFalse(DropTrace.isStandardPaying(null));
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
