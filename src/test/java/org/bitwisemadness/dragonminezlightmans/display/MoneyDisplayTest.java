package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins the Zeni format (issue #2): the five prefixes, the chain-id lookup
 * with its deliberate no-op for unformatted chains, and locale-free
 * grouping from zero to the netherite-coin scale.
 */
class MoneyDisplayTest {

    @Test
    void prefixesFollowTheChain() {
        assertEquals("Ƶ", MoneyDisplay.prefixForChain("main"));
        assertEquals("CƵ", MoneyDisplay.prefixForChain("chocolate_coins"));
        assertEquals("DƵ", MoneyDisplay.prefixForChain("dokuro"));
        assertEquals("PƵ", MoneyDisplay.prefixForChain("pol"));
        // unformatted chains keep Lightman's stock display
        assertNull(MoneyDisplay.prefixForChain("emeralds"));
        assertNull(MoneyDisplay.prefixForChain("something_else"));
        assertNull(MoneyDisplay.prefixForChain(null));
    }

    @Test
    void formatsEveryPrefix() {
        assertEquals("Ƶ 24,000,000", MoneyDisplay.format(MoneyDisplay.ZENI, 24_000_000L));
        assertEquals("CƵ 1,250", MoneyDisplay.format(MoneyDisplay.CHOCOLATE, 1_250L));
        assertEquals("AƵ 300", MoneyDisplay.format(MoneyDisplay.ANTIQUE, 300L));
        assertEquals("DƵ 300", MoneyDisplay.format(MoneyDisplay.DOKURO, 300L));
        assertEquals("PƵ 45,000", MoneyDisplay.format(MoneyDisplay.POL, 45_000L));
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
