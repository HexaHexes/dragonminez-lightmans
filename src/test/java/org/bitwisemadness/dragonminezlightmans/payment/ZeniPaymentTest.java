package org.bitwisemadness.dragonminezlightmans.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the Zeni payment arithmetic and vocabulary (issues #80 and
 * #82): the owner's rate ruling ({@code zeniPerTp = 10}), the knob's
 * linear scaling, free and quest-locked rows never pricing money, and
 * the three mode strings the config validates against - so a drift in
 * any of them fails here before a server can ship it.
 */
class ZeniPaymentTest {

    @Test
    void ownerRateRulingConvertsTpToZeni() {
        assertEquals(20_000L, ZeniPayment.priceFor(2_000, 10),
                "kiboost first rung: 2,000 TP at 10 Zeni per TP");
        assertEquals(80_000L, ZeniPayment.priceFor(8_000, 10),
                "kiboost max: 8,000 TP at 10 Zeni per TP");
        assertEquals(90_000L, ZeniPayment.priceFor(9_000, 10),
                "gum_bind: 9,000 TP at 10 Zeni per TP");
        assertEquals(1_040_000L, ZeniPayment.priceFor(104_000, 10),
                "top superform: 104,000 TP at 10 Zeni per TP");
    }

    @Test
    void rateKnobScalesLinearly() {
        assertEquals(2_000L, ZeniPayment.priceFor(2_000, 1),
                "1:1 keeps the raw TP number");
        assertEquals(200_000L, ZeniPayment.priceFor(2_000, 100),
                "a hundred-fold rate multiplies exactly");
        assertEquals(10L, ZeniPayment.priceFor(1, 10),
                "the smallest positive price is one TP at the rate");
    }

    @Test
    void freeAndLockedRowsPriceAtZero() {
        assertEquals(0L, ZeniPayment.priceFor(0, 10),
                "a free row stays free in either mode");
        assertEquals(0L, ZeniPayment.priceFor(-1, 10),
                "the quest-locked sentinel never prices money");
        assertEquals(0L, ZeniPayment.priceFor(-104_000, 10),
                "any negative stays zero, never a negative price");
    }

    @Test
    void modeVocabularyIsTheRuledTrio() {
        assertEquals(3, ZeniPayment.MODES.size(),
                "exactly the three modes the owner ruled");
        assertTrue(ZeniPayment.MODES.contains(ZeniPayment.MODE_ZENI),
                "zeni is a mode");
        assertTrue(ZeniPayment.MODES.contains(ZeniPayment.MODE_TP),
                "stock tp is a mode");
        assertTrue(ZeniPayment.MODES.contains(ZeniPayment.MODE_MATERIAL),
                "material is a mode");
        assertEquals("zeni", ZeniPayment.MODE_ZENI,
                "the config's zeni string");
        assertEquals("tp", ZeniPayment.MODE_TP,
                "the config's stock string");
        assertEquals("material", ZeniPayment.MODE_MATERIAL,
                "the config's material string");
        assertFalse(ZeniPayment.MODE_ZENI.equals(ZeniPayment.MODE_TP),
                "the modes are distinct");
        assertFalse(ZeniPayment.MODE_TP.equals(ZeniPayment.MODE_MATERIAL),
                "the modes are distinct");
    }
}
