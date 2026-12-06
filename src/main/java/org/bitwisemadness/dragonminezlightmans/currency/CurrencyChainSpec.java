package org.bitwisemadness.dragonminezlightmans.currency;

import java.util.List;

/**
 * The pure description of this mod's Lightman's Currency chains (issues
 * #5 and #39): their ids, their coin tiers and the value ladder all of
 * them climb. Free of Minecraft classes so the unit suite can pin the
 * ladder without a game runtime; {@link CurrencyChains} consumes it when
 * registering the chains.
 *
 * <p>All ladders mirror Lightman's Currency's standard chain exactly: six
 * tiers, each worth a hundred of the tier below (1, 100, 10,000, 1,000,000,
 * 100,000,000, 10,000,000,000). The pack steps every ladder x100 (issue
 * #25) - {@link LadderStepPatcher} re-pins Lightman's own coin list to
 * match on every server start, so live chain data never drifts from this
 * spec.</p>
 */
public final class CurrencyChainSpec {

    /** The Zeni chain - this mod's own Overworld currency (issue #39). */
    public static final String ZENI_CHAIN = "zeni";

    /** The Pol chain - the Frieza Army's wage currency. */
    public static final String POL_CHAIN = "pol";

    /** The Dokuro chain - the currency of Namek and the Demon Realm. */
    public static final String DOKURO_CHAIN = "dokuro";

    /** The chains this mod registers, in registration order. */
    public static final List<String> CHAINS =
            List.of(ZENI_CHAIN, POL_CHAIN, DOKURO_CHAIN);

    /**
     * The coin tiers, low to high. A coin's item id is its chain id, an
     * underscore and its tier ({@code pol_copper}), and each tier is worth
     * {@link #TIER_RATIO} of the one below it.
     */
    public static final List<String> TIERS = List.of(
            "copper", "iron", "gold", "emerald", "diamond", "netherite");

    /**
     * The exchange ratio between consecutive tiers - x100 since issue #25;
     * {@link LadderStepPatcher} rewrites Lightman's MasterCoinList to match
     * on every server start so live chain data and this spec never drift.
     */
    public static final int TIER_RATIO = 100;

    private CurrencyChainSpec() {
    }

    /**
     * The core value of one coin of a tier, in chain base units - the ladder
     * the gametests assert against Lightman's standard chain.
     *
     * @param tier index into {@link #TIERS}; 0 (copper) is the base value
     * @return that tier's value: {@link #TIER_RATIO} times the tier below, starting at one
     */
    public static long coreValue(int tier) {
        long value = 1L;
        for (int step = 0; step < tier; step++) {
            value *= TIER_RATIO;
        }
        return value;
    }

    /**
     * The index of the highest tier worth no more than a value - the tier a
     * coin decomposition starts from.
     *
     * @param value a coin worth in chain base units
     * @return the largest index into {@link #TIERS} whose core value fits
     *         under {@code value}; 0 (copper) when nothing larger fits
     */
    public static int tierForValue(long value) {
        int tier = 0;
        while (tier < TIERS.size() - 1 && coreValue(tier + 1) <= value) {
            tier++;
        }
        return tier;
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
