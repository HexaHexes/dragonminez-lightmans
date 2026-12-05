package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.Set;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The pure currency matrix (issue #1): which ladder a trade in a given
 * dimension pays in, and what a coin of that ladder is called. Free of
 * Minecraft classes so the unit suite pins the whole ruling - the dimension
 * lists, the toggle fallbacks and the coin-id mapping - without a game
 * runtime; {@link CoinMap} consumes it when real stacks are built.
 *
 * <p>The ladder is decided by the merchant's dimension (the matrix from the
 * issue), then the currency toggles apply: a disabled Dokuro or Pol ladder
 * falls back to Zeni before any stack exists, so the fallback is the same
 * pure table rather than a special case at each call site.</p>
 */
public final class CurrencyMatrix {

    /**
     * Lightman's standard chain - Zeni. The id is LC's own ({@code main});
     * written here so the pure table never loads Lightman's classes.
     */
    public static final String ZENI_CHAIN = "main";

    /** Dokuro dimensions: Namek, New Namek, the Demon Realm. */
    private static final Set<String> DOKURO_DIMENSIONS = Set.of(
            "dragonminez:namek",
            "dmzsparking:new_namek",
            "dragonminez:demon_realm");

    /** Pol dimensions: the Frieza Army's worlds. */
    private static final Set<String> POL_DIMENSIONS = Set.of(
            "dmzsparking:vegeta",
            "dmzsparking:new_planet_vegeta",
            "dmzsparking:frost_origin",
            "dmzsparking:space",
            "dmzsparking:ship_interiors");

    private CurrencyMatrix() {
    }

    /**
     * The ladder a trade in a dimension pays in, after the currency toggles.
     * Every dimension outside the two lists is Zeni (the Overworld, the
     * Nether, the End, Future Earth and every unlisted dimension).
     *
     * @param dimensionId   the merchant's dimension ({@code level.dimension()})
     * @param dokuroEnabled whether Dokuro emissions are allowed
     * @param polEnabled    whether Pol emissions are allowed
     * @return {@code dokuro}, {@code pol} or {@code main} (Zeni)
     */
    public static String chainFor(String dimensionId, boolean dokuroEnabled, boolean polEnabled) {
        if (DOKURO_DIMENSIONS.contains(dimensionId)) {
            return dokuroEnabled ? CurrencyChainSpec.DOKURO_CHAIN : ZENI_CHAIN;
        }
        if (POL_DIMENSIONS.contains(dimensionId)) {
            return polEnabled ? CurrencyChainSpec.POL_CHAIN : ZENI_CHAIN;
        }
        return ZENI_CHAIN;
    }

    /**
     * Whether a dimension is one of Dokuro's three worlds. The Frieza mix
     * needs the list itself even while Dokuro is toggled off - the Dokuro
     * share of the mix then falls back to Zeni - so the mix and the ladder
     * lookup share this one table.
     *
     * @param dimensionId a dimension id
     * @return true for Namek, New Namek and the Demon Realm
     */
    static boolean isDokuroDimension(String dimensionId) {
        return DOKURO_DIMENSIONS.contains(dimensionId);
    }

    /**
     * The coin item id of a ladder's tier: same-material mapping, so an
     * emerald becomes the emerald-tier coin of the ladder ({@code 1:1}) and
     * an emerald block becomes nine of them.
     *
     * @param chainId one of {@link ZENI_CHAIN} or {@link CurrencyChainSpec#CHAINS}
     * @param tier    the coin tier ({@code copper} ... {@code netherite})
     * @return the item id of that tier on that ladder
     */
    public static String coinItemId(String chainId, String tier) {
        if (CurrencyChainSpec.DOKURO_CHAIN.equals(chainId)) {
            return "dragonminez_lightmans:dokuro_" + tier;
        }
        if (CurrencyChainSpec.POL_CHAIN.equals(chainId)) {
            return "dragonminez_lightmans:pol_" + tier;
        }
        return "lightmanscurrency:coin_" + tier;
    }
}
