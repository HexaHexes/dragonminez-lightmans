package org.bitwisemadness.dragonminezlightmans.display;

/**
 * The money format (issues #2, #13 and #55): a chain's currency name,
 * thousands grouping and the composed {@code grouped number + space +
 * name} string this mod's chains render as while their naming switch is
 * on, plus the tournament prize line's wording. Free of Minecraft classes
 * so the unit suite pins the whole rendering matrix - the names,
 * grouping boundaries, zero and billion-scale values - without a game
 * runtime.
 *
 * <p>Grouping is done by hand rather than through a {@link java.util.Locale}
 * formatter so the output is byte-identical on every server and client
 * locale: {@code 24,000,000}, never {@code 24.000.000}.</p>
 */
public final class MoneyDisplay {

    /** Standard chain (Zeni) name. */
    public static final String ZENI = "Zeni";

    /** Dokuro name - Dokuro has no official symbol, so totals spell it out. */
    public static final String DOKURO = "Dokuro";

    /** Pol name - Pol has no official symbol, so totals spell it out. */
    public static final String POL = "Pol";

    private MoneyDisplay() {
    }

    /**
     * The currency name of a Lightman's Currency chain, or {@code null}
     * for a chain this mod does not format: Lightman's own chains keep
     * his stock display byte for byte (issue #55 - a null return is the
     * deliberate no-op). {@code main} is the one stock exception: the
     * tournament purse line resolves zeni regions to main through the
     * venue matrix and announces this mod's own prize, so it names the
     * amount Zeni - that line is this mod's addition, not one of
     * Lightman's totals.
     *
     * @param chainId the chain id ({@code main}, {@code zeni},
     *                {@code dokuro}, {@code pol})
     * @return the chain's currency name, or null to leave the display stock
     */
    public static String nameForChain(String chainId) {
        if (chainId == null) {
            return null;
        }
        return switch (chainId) {
            case "main" -> ZENI;
            case "zeni" -> ZENI;
            case "dokuro" -> DOKURO;
            case "pol" -> POL;
            default -> null;
        };
    }

    /**
     * Groups an integer with thousands separators, locale-free.
     *
     * @param value the amount to group
     * @return the grouped digits, with a leading minus for negatives
     */
    public static String group(long value) {
        String digits = Long.toString(value);
        int start = digits.charAt(0) == '-' ? 1 : 0;
        int length = digits.length();
        int firstGroup = start + ((length - start) % 3 == 0 ? 3 : (length - start) % 3);
        if (firstGroup == length) {
            return digits;
        }
        StringBuilder grouped = new StringBuilder(digits.length() + (length / 3));
        grouped.append(digits, 0, firstGroup);
        for (int index = firstGroup; index < length; index += 3) {
            grouped.append(',').append(digits, index, index + 3);
        }
        return grouped.toString();
    }

    /**
     * The rendered total: grouped integer, one space, currency name.
     *
     * @param name  the chain's currency name (never null here)
     * @param value the amount in chain base units
     * @return {@code "24,000,000 Zeni"}-style output
     */
    public static String format(String name, long value) {
        return group(value) + " " + name;
    }
}
