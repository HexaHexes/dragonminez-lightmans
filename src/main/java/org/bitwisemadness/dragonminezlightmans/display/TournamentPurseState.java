package org.bitwisemadness.dragonminezlightmans.display;

import java.util.Map;
import org.bitwisemadness.dragonminezlightmans.economy.CurrencyMatrix;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;

/**
 * The client-side tournament purse table (issue #18): what the login
 * payload carried, resolved to a prize line when the bracket screen asks.
 * Defaults mirror the shipped config so a window before the payload - or
 * a client that never received it - still formats something sane rather
 * than nothing.
 *
 * <p>The chain comes from the dimension the bracket is viewed in (the
 * venue - players open the bracket at the announcer), resolved through
 * the same matrix as trades and drops with the server's two payment
 * toggles riding the payload. The line always renders with the pack's
 * currency name: it is this mod's own addition, not a Lightman's total,
 * so the naming flags do not gate it.</p>
 */
public final class TournamentPurseState {

    private static volatile Map<String, Long> amounts = Map.of();
    private static volatile long perStar = 1_000_000L;
    private static volatile boolean dokuroEnabled = true;
    private static volatile boolean polEnabled = true;

    private TournamentPurseState() {
    }

    /**
     * Replaces the table - the login payload handler calls this.
     *
     * @param configured  tournament id -> purse in zeni
     * @param starWorth   fallback purse per difficulty star
     * @param dokuro      the server's dokuroEnabled
     * @param pol         the server's polEnabled
     */
    public static void set(Map<String, Long> configured, long starWorth,
            boolean dokuro, boolean pol) {
        amounts = Map.copyOf(configured);
        perStar = Math.max(0L, starWorth);
        dokuroEnabled = dokuro;
        polEnabled = pol;
    }

    /**
     * The prize line for one tournament, or null when it pays nothing.
     *
     * @param tournamentId the bracket's tournament id
     * @param stars        its difficulty stars
     * @param dimensionId  the dimension the bracket is viewed in
     * @return {@code "25,000,000 Zeni"}-style text, or null
     */
    public static String prizeText(String tournamentId, int stars, String dimensionId) {
        long amount = TournamentPurse.amountFor(amounts, perStar, tournamentId, stars);
        if (amount <= 0L) {
            return null;
        }
        String chain = CurrencyMatrix.chainFor(dimensionId, dokuroEnabled, polEnabled);
        String name = MoneyDisplay.nameForChain(chain);
        return name == null ? null : MoneyDisplay.format(name, amount);
    }
}
