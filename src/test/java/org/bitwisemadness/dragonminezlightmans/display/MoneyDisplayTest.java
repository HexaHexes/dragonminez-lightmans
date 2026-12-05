package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins the money format (issues #2 and #13): the six currency names, the
 * chain-id lookup with its deliberate no-op for unformatted chains, and
 * locale-free grouping from zero to the netherite-coin scale.
 */
class MoneyDisplayTest {

    @Test
    void namesFollowTheChain() {
        assertEquals("Zeni", MoneyDisplay.nameForChain("main"));
        assertEquals("Chocolate", MoneyDisplay.nameForChain("chocolate_coins"));
        assertEquals("Dokuro", MoneyDisplay.nameForChain("dokuro"));
        assertEquals("Pol", MoneyDisplay.nameForChain("pol"));
        assertEquals("Emeralds", MoneyDisplay.nameForChain("emeralds"));
        // unformatted chains keep Lightman's stock display
        assertNull(MoneyDisplay.nameForChain("something_else"));
        assertNull(MoneyDisplay.nameForChain(null));
    }

    @Test
    void formatsEveryName() {
        assertEquals("24,000,000 Zeni", MoneyDisplay.format(MoneyDisplay.ZENI, 24_000_000L));
        assertEquals("1,250 Chocolate", MoneyDisplay.format(MoneyDisplay.CHOCOLATE, 1_250L));
        assertEquals("300 Antique", MoneyDisplay.format(MoneyDisplay.ANTIQUE, 300L));
        assertEquals("300 Dokuro", MoneyDisplay.format(MoneyDisplay.DOKURO, 300L));
        assertEquals("45,000 Pol", MoneyDisplay.format(MoneyDisplay.POL, 45_000L));
        assertEquals("1,000 Emeralds", MoneyDisplay.format(MoneyDisplay.EMERALDS, 1_000L));
    }

    @Test
    void groupsAtThousands() {
        assertEquals("0", MoneyDisplay.group(0L));
        assertEquals("999", MoneyDisplay.group(999L));
        assertEquals("1,000", MoneyDisplay.group(1_000L));
        assertEquals("1,234", MoneyDisplay.group(1_234L));
        assertEquals("12,345", MoneyDisplay.group(12_345L));
    }

    @Test
    void groupsLargeAndNegativeValues() {
        assertEquals("1,000,000,000", MoneyDisplay.group(1_000_000_000L));
        assertEquals("12,345,678,901", MoneyDisplay.group(12_345_678_901L));
        assertEquals("9,223,372,036,854,775,807", MoneyDisplay.group(Long.MAX_VALUE));
        assertEquals("-1,234", MoneyDisplay.group(-1_234L));
        assertEquals("-100", MoneyDisplay.group(-100L));
    }
}
