package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.ArrayList;
import java.util.List;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The drop currency rules (issue #3), pure: which ladders a dying entity's
 * coins are denominated in, how a Frieza-army kill partitions its worth,
 * and how a worth decomposes into same-material coin stacks. Free of
 * Minecraft classes so the unit suite pins the matrix precedence, the
 * per-share toggle fallbacks, the 50/50 rounding and exact decomposition
 * without a game runtime; {@link CoinDropRewrite} builds the real stacks.
 *
 * <p>The Frieza override runs ahead of the dimension matrix: army kills
 * pay a Dokuro+Pol mix in the Dokuro worlds and Pol everywhere else, each
 * share through its own currency toggle. Equal ladders collapse to one, so
 * a single-ladder region or a fully-disabled mix degrades to one ladder
 * and the caller can pass the drops through untouched.</p>
 */
public final class DropCurrency {

    private DropCurrency() {
    }

    /**
     * The ladders one kill's coins are denominated in: {@code first} takes
     * the Dokuro share of a Frieza mix, {@code second} the Pol share.
     *
     * @param first  the first ladder
     * @param second the second ladder
     */
    public record Ladders(String first, String second) {

        /** Whether the kill pays two different ladders - a real Frieza mix. */
        public boolean isSplit() {
            return !first.equals(second);
        }

        /**
         * Splits a worth 50/50 by value, the odd coin going to
         * {@code first} - Dokuro takes the odd coin of an odd split, the
         * issue's rounding rule.
         *
         * @param worth the rolled worth in chain base units
         * @return both shares; a collapsed ladder sends everything to first
         */
        public Shares partition(long worth) {
            if (!isSplit()) {
                return new Shares(worth, 0L);
            }
            long firstShare = (worth + 1L) / 2L;
            return new Shares(firstShare, worth - firstShare);
        }
    }

    /**
     * Two ladder shares of one worth.
     *
     * @param first  the first ladder's share
     * @param second the second ladder's share
     */
    public record Shares(long first, long second) {
    }

    /**
     * The ladders a kill pays in: the region matrix, overridden for
     * Frieza's forces - a Dokuro+Pol mix in the Dokuro worlds, Pol
     * everywhere else - each share through its own currency toggle.
     *
     * @param dimensionId   the dying entity's dimension
     * @param frieza        whether the type is in {@code frieza_forces}
     * @param dokuroEnabled whether Dokuro emissions are allowed
     * @param polEnabled    whether Pol emissions are allowed
     * @return the ladders, collapsed to one when they coincide
     */
    public static Ladders laddersFor(String dimensionId, boolean frieza,
            boolean dokuroEnabled, boolean polEnabled, boolean ownZeni) {
        String regional = CurrencyMatrix.chainFor(dimensionId, dokuroEnabled,
                polEnabled, ownZeni);
        if (!frieza) {
            return new Ladders(regional, regional);
        }
        String wages = polEnabled ? CurrencyChainSpec.POL_CHAIN
                : (ownZeni ? CurrencyChainSpec.ZENI_CHAIN
                        : CurrencyMatrix.LC_MAIN_CHAIN);
        if (CurrencyMatrix.isDokuroDimension(dimensionId)) {
            // Stolen local loot (the Dokuro share, toggle-fallback applied)
            // plus army wages - the mix exists even while Dokuro is off.
            return new Ladders(regional, wages);
        }
        return new Ladders(wages, wages);
    }

    /**
     * Denominates a worth into coin stacks of one ladder, greedily from the
     * highest tier that fits down, never above a stack of 64, preserving
     * the worth exactly.
     *
     * @param worth the share to denominate, in chain base units
     * @param chain the ladder to denominate on
     * @return the coin plans, highest tier first; empty for a zero share
     */
    public static List<CoinMap.Plan> decompose(long worth, String chain) {
        if (worth <= 0L) {
            return List.of();
        }
        List<CoinMap.Plan> plans = new ArrayList<>();
        long remaining = worth;
        for (int tier = CurrencyChainSpec.tierForValue(remaining); tier >= 0; tier--) {
            long unit = CurrencyChainSpec.coreValue(tier);
            long count = remaining / unit;
            remaining %= unit;
            while (count > 64L) {
                plans.add(plan(chain, tier, 64L));
                count -= 64L;
            }
            if (count > 0L) {
                plans.add(plan(chain, tier, count));
            }
        }
        return plans;
    }

    private static CoinMap.Plan plan(String chain, int tier, long count) {
        return new CoinMap.Plan(
                CurrencyMatrix.coinItemId(chain, CurrencyChainSpec.TIERS.get(tier)),
                (int) count);
    }
}
