package org.bitwisemadness.dragonminezlightmans.display;

/**
 * The Zeni money format (issue #2): a chain's currency symbol, thousands
 * grouping and the composed {@code prefix + space + grouped number} string
 * every LC money total renders as while {@code zeniNaming} is on. Free of
 * Minecraft classes so the unit suite pins the whole rendering matrix -
 * the five prefixes, grouping boundaries, zero and billion-scale values -
 * without a game runtime.
 *
 * <p>Grouping is done by hand rather than through a {@link java.util.Locale}
 * formatter so the output is byte-identical on every server and client
 * locale: {@code 24,000,000}, never {@code 24.000.000}.</p>
 */
public final class MoneyDisplay {

    /** Standard chain (Zeni) symbol. */
    public static final String ZENI = "Ƶ";

    /** Chocolate chain symbol. */
    public static final String CHOCOLATE = "CƵ";

    /** Antique money symbol - LC's ancient coins are the third Zeni ladder. */
    public static final String ANTIQUE = "AƵ";

    /** Dokuro symbol - Dokuro has no official unicode symbol (README, issue #4). */
    public static final String DOKURO = "DƵ";

    /** Pol symbol - Pol has no official unicode symbol (README, issue #4). */
    public static final String POL = "PƵ";

    private MoneyDisplay() {
    }

    /**
     * The symbol of a Lightman's Currency chain, or {@code null} for a chain
     * this issue does not format (an unknown or event-only chain keeps
     * Lightman's stock display - a null prefix is the deliberate no-op).
     *
     * @param chainId the chain id ({@code main}, {@code chocolate_coins},
     *                {@code pol}, {@code dokuro}, ...)
     * @return the chain's symbol, or null to leave the display stock
     */
    public static String prefixForChain(String chainId) {
        if (chainId == null) {
            return null;
        }
        return switch (chainId) {
            case "main" -> ZENI;
            case "chocolate_coins" -> CHOCOLATE;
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
     * The rendered total: symbol, one space, grouped integer.
     *
     * @param prefix the chain symbol (never null here)
     * @param value  the amount in chain base units
     * @return {@code "Ƶ 24,000,000"}-style output
     */
    public static String format(String prefix, long value) {
        return prefix + " " + group(value);
    }
}
