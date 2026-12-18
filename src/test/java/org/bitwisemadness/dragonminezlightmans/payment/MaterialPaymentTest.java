package org.bitwisemadness.dragonminezlightmans.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins material mode's pure halves (issue #82): the cost-line text
 * the master shop renders in place of the TP line, and the inventory
 * comparison behind the buy button's afford - kept formatting- and
 * arithmetic-only so the suite grades them on a plain JVM with no
 * Minecraft and no cultivation on the classpath, so a drift in either
 * fails here before a server can ship it.
 */
class MaterialPaymentTest {

    @Test
    void materialCostLineReadsCountThenName() {
        assertEquals("1x Nether Star", MaterialPayment.priceLine(1,
                        "Nether Star"),
                "the placeholder row's line, exactly as cultivation"
                        + " renders it");
        assertEquals("12x Cobblestone", MaterialPayment.priceLine(12,
                        "Cobblestone"),
                "a stacked row keeps its count");
    }

    @Test
    void inventoryCoversTheRowExactlyOrBetter() {
        assertTrue(MaterialPayment.hasEnough(3, 3),
                "an exact count covers the row");
        assertTrue(MaterialPayment.hasEnough(5, 3),
                "a surplus covers the row");
        assertFalse(MaterialPayment.hasEnough(2, 3),
                "one short denies");
        assertTrue(MaterialPayment.hasEnough(0, 0),
                "a free row needs nothing");
        assertFalse(MaterialPayment.hasEnough(0, 1),
                "an empty inventory denies a paid row");
    }
}
