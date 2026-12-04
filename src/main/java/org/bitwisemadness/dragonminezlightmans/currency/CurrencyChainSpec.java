package org.bitwisemadness.dragonminezlightmans.currency;

import java.util.List;

/**
 * The pure description of this mod's two Lightman's Currency chains (issue
 * #5): their ids, their coin tiers and the value ladder both climb. Free of
 * Minecraft classes so the unit suite can pin the ladder without a game
 * runtime; {@link CurrencyChains} consumes it when registering the chains.
 *
 * <p>Both ladders mirror Lightman's Currency's standard chain exactly: six
 * tiers, each worth ten of the tier below (1, 10, 100, 1,000, 10,000,
 * 100,000).</p>
 */
public final class CurrencyChainSpec {

    /** The Pol chain - the Frieza Army's wage currency. */
    public static final String POL_CHAIN = "pol";

    /** The Dokuro chain - the currency of Namek and the Demon Realm. */
    public static final String DOKURO_CHAIN = "dokuro";

    /** Both chains this mod registers, in registration order. */
    public static final List<String> CHAINS = List.of(POL_CHAIN, DOKURO_CHAIN);

    /**
     * The coin tiers, low to high. A coin's item id is its chain id, an
     * underscore and its tier ({@code pol_copper}), and each tier is worth
     * {@link #TIER_RATIO} of the one below it.
     */
    public static final List<String> TIERS = List.of(
            "copper", "iron", "gold", "emerald", "diamond", "netherite");

    /** The exchange ratio between consecutive tiers, as Lightman's uses. */
    public static final int TIER_RATIO = 10;

    private CurrencyChainSpec() {
    }

    /**
     * The core value of one coin of a tier, in chain base units - the ladder
     * the gametests assert against Lightman's standard chain.
     *
     * @param tier index into {@link #TIERS}; 0 (copper) is the base value
     * @return that tier's value: ten times the tier below, starting at one
     */
    public static long coreValue(int tier) {
        long value = 1L;
        for (int step = 0; step < tier; step++) {
            value *= TIER_RATIO;
        }
        return value;
    }

    /**
     * The translation key of a chain's display name ("Pol", "Dokuro").
     *
     * @param chain one of {@link #CHAINS}
     * @return this mod's lang key for that chain's display name
     */
    public static String displayNameKey(String chain) {
        return "dragonminez_lightmans.chain." + chain;
    }
}
