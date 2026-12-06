package org.bitwisemadness.dragonminezlightmans.display;

/**
 * The money format (issues #2 and #13): a chain's currency name, thousands
 * grouping and the composed {@code grouped number + space + name} string
 * every LC money total renders as while {@code zeniNaming} is on. Free of
 * Minecraft classes so the unit suite pins the whole rendering matrix -
 * the six names, grouping boundaries, zero and billion-scale values -
 * without a game runtime.
 *
 * <p>Grouping is done by hand rather than through a {@link java.util.Locale}
 * formatter so the output is byte-identical on every server and client
 * locale: {@code 24,000,000}, never {@code 24.000.000}.</p>
 */
public final class MoneyDisplay {

    /** Standard chain (Zeni) name. */
    public static final String ZENI = "Zeni";

    /** Chocolate chain name. */
    public static final String CHOCOLATE = "Chocolate";

    /** Antique money name - LC's ancient coins are the third Zeni ladder. */
    public static final String ANTIQUE = "Antique";

    /** Dokuro name - Dokuro has no official symbol, so totals spell it out. */
    public static final String DOKURO = "Dokuro";

    /** Pol name - Pol has no official symbol, so totals spell it out. */
    public static final String POL = "Pol";

    /** Emeralds name - Lightman's emerald ladder, stock-displayed as "E". */
    public static final String EMERALDS = "Emeralds";

    private MoneyDisplay() {
    }

    /**
     * The currency name of a Lightman's Currency chain, or {@code null} for
     * a chain this mod does not format (an unknown or event-only chain
     * keeps Lightman's stock display - a null return is the deliberate
     * no-op).
     *
     * @param chainId the chain id ({@code main}, {@code chocolate_coins},
     *                {@code dokuro}, {@code pol}, {@code emeralds}, ...)
     * @return the chain's currency name, or null to leave the display stock
     */
    public static String nameForChain(String chainId) {
        if (chainId == null) {
            return null;
        }
        return switch (chainId) {
            case "main" -> ZENI;
            case "zeni" -> ZENI;
            case "chocolate_coins" -> CHOCOLATE;
            case "dokuro" -> DOKURO;
            case "pol" -> POL;
            case "emeralds" -> EMERALDS;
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
