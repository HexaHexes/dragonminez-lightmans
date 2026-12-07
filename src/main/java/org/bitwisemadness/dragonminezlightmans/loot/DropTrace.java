package org.bitwisemadness.dragonminezlightmans.loot;

/**
 * The anomaly-trace decisions (issue #56), pure: the funnel warns only for
 * states the code cannot produce - a rewrite whose captured entity went
 * missing, and a roll that carried standard coins into non-Zeni ladders and
 * came back with nothing converted. Free of Minecraft classes so the unit
 * suite pins both conditions and the standard-coin test without a game
 * runtime; {@link CoinDropRewrite} supplies the facts and keeps the log
 * line itself. Both probes are bounded by construction: they fire on
 * impossible states only, never on a designed pass-through.
 */
public final class DropTrace {

    private DropTrace() {
    }

    /**
     * Whether a rewrite that lost its captured entity must be traced: any
     * non-empty roll reached the funnel without the entity the gate
     * recorded, so nothing in it can be re-denominated.
     *
     * @param rollSize the stacks the roll held
     * @return true when the lost capture must be logged
     */
    public static boolean traceLostCapture(int rollSize) {
        return rollSize > 0;
    }

    /**
     * Whether an unconverted roll must be traced: the ladders were not
     * pure Zeni (so conversion of standard coins was forced), the input
     * carried a standard coin, and nothing in the roll converted. Every
     * designed pass-through fails one of the three - pure-Zeni ladders
     * (the identity), rolls without standard money (side chains pass by
     * design), and rolls where any stack did convert.
     *
     * @param pureZeni       whether the kill's ladders collapsed to Zeni
     * @param inputStandard  whether the input held a standard coin
     * @param converted      whether any stack in the roll converted
     * @return true when the pass-through must be logged
     */
    public static boolean traceUnconverted(boolean pureZeni, boolean inputStandard,
            boolean converted) {
        return !pureZeni && inputStandard && !converted;
    }

    /**
     * Whether one item id is a standard coin the funnel must re-denominate
     * under non-Zeni ladders: Lightman's six main-chain core coins and this
     * mod's own zeni coins. Chocolate, antique, emeralds, this mod's
     * dokuro/pol coins and every side chain pass through by design and can
     * never trace on their own.
     *
     * @param itemId the stack's registry id ({@code namespace:path})
     * @return true when the id must convert away under non-Zeni ladders
     */
    public static boolean isStandardCoin(String itemId) {
        if (itemId == null) {
            return false;
        }
        String stockPrefix = "lightmanscurrency:coin_";
        if (itemId.startsWith(stockPrefix)) {
            return switch (itemId.substring(stockPrefix.length())) {
                case "copper", "iron", "gold", "emerald", "diamond", "netherite" -> true;
                default -> false;
            };
        }
        return itemId.startsWith("dragonminez_lightmans:zeni_");
    }
}
