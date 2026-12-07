package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the ATM money-input whitelist (issue #52): the four ruling chains
 * survive, everything else - Lightman's built-ins, side chains and
 * foreign currency types - is dropped, and no malformed name slips
 * through.
 */
class AtmMoneyInputsTest {

    @Test
    void keepsTheRulingChains() {
        assertTrue(AtmMoneyInputs.keep("lightmanscurrency:coins_zeni"));
        assertTrue(AtmMoneyInputs.keep("lightmanscurrency:coins_dokuro"));
        assertTrue(AtmMoneyInputs.keep("lightmanscurrency:coins_pol"));
        assertTrue(AtmMoneyInputs.keep("lightmanscurrency:coins_emeralds"));
    }

    @Test
    void dropsLightmansBuiltInsAndSideChains() {
        assertFalse(AtmMoneyInputs.keep("lightmanscurrency:coins_main"));
        assertFalse(AtmMoneyInputs.keep("lightmanscurrency:coins_chocolate_coins"));
        assertFalse(AtmMoneyInputs.keep("lightmanscurrency:coins_ancient"));
        // a foreign currency type never carries the coin prefix
        assertFalse(AtmMoneyInputs.keep("lightmanscurrency:ancient_money"));
        assertFalse(AtmMoneyInputs.keep("impactor:impactor"));
    }

    @Test
    void malformedNamesNeverMatch() {
        assertFalse(AtmMoneyInputs.keep(null));
        assertFalse(AtmMoneyInputs.keep(""));
        // a chain id containing the kept name as a suffix still fails
        assertFalse(AtmMoneyInputs.keep("lightmanscurrency:coins_old_zeni"));
        assertFalse(AtmMoneyInputs.keep("zeni"));
    }
}
