package org.bitwisemadness.dragonminezlightmans.display;

import java.util.Set;

/**
 * The ATM money-input whitelist (issue #52): while the hide-builtin
 * switch is on, the ATM's money-type dropdowns - withdraw or deposit,
 * balance notification, transfer and salaries - keep only this mod's
 * Zeni, Dokuro and Pol plus Lightman's emeralds, instead of every chain
 * in the master coin list. Pure strings on both sides so the unit suite
 * pins the whitelist without a game runtime: the handler's unique name is
 * Lightman's coin-type prefix plus the chain id
 * ({@code lightmanscurrency:coins_<chain>}), which is the only stable
 * identifier a {@code MoneyInputHandler} exposes.
 */
public final class AtmMoneyInputs {

    /** Lightman's coin currency-type prefix in a handler's unique name. */
    private static final String COIN_PREFIX = "lightmanscurrency:coins_";

    /** The chains the ATM dropdowns keep (the #52 ruling). */
    private static final Set<String> ATM_CHAINS =
            Set.of("zeni", "dokuro", "pol", "emeralds");

    private AtmMoneyInputs() {
    }

    /**
     * Whether one input handler survives the ATM whitelist: a coin-type
     * handler for Zeni, Dokuro, Pol or Emeralds. Everything else - Lightman's
     * main, chocolate and antique money, every side chain and any foreign
     * currency type - is dropped while the switch is on.
     *
     * @param uniqueName the handler's unique name, or null
     * @return true when the dropdown keeps this handler
     */
    public static boolean keep(String uniqueName) {
        if (uniqueName == null || !uniqueName.startsWith(COIN_PREFIX)) {
            return false;
        }
        return ATM_CHAINS.contains(uniqueName.substring(COIN_PREFIX.length()));
    }
}
