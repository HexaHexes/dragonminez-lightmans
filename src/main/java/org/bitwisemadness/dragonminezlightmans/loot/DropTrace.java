package org.bitwisemadness.dragonminezlightmans.loot;

/**
 * The anomaly-trace decisions (issues #56, #58 and #60), pure: the funnel
 * warns only for states it cannot produce or can only produce as a
 * misconfiguration - a rewrite whose captured entity went missing, a
 * bridge that stood down with a roll waiting, a paid region (Dokuro's or
 * Pol's worlds) whose ladders resolved to pure Zeni, and an output that
 * still holds standard coins although no ladder leg pays them. Free of
 * Minecraft classes so the unit suite pins every decision without a game
 * runtime; {@link CoinDropRewrite} supplies the facts and keeps the log
 * lines. All four probes are bounded by construction: they fire on
 * impossible or misconfigured states only, never on a designed
 * pass-through.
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
     * Whether a stood-down bridge must be traced (issue #60): the gate
     * returned a non-empty roll untouched because {@code zeniEnabled}
     * reads false - every other probe sits behind that gate, so without
     * this line that state pays total Zeni in silence. Fires per kill only
     * while the bridge is off (an intentional stock stance), the same
     * bounded-misconfig rationale as the region probe.
     *
     * @param rollSize the stacks the roll held
     * @return true when the stand-down must be logged
     */
    public static boolean traceBridgeDown(int rollSize) {
        return rollSize > 0;
    }

    /**
     * Whether an output must be traced (issue #58): the kill's ladders had
     * no standard-paying leg - neither Zeni nor Lightman's main pays this
     * kill - yet the output still holds a standard coin. Conversion was
     * forced for those coins, so any survivor leaked: a full pass-through,
     * or the tier floor appending its raw item after a missed chain
     * lookup (an empty roll has no input to check, which is why this keys
     * on the output). Kills that legitimately pay in Zeni or main have a
     * standard leg and never trace.
     *
     * @param standardPayingLeg whether either ladder leg pays standard coins
     * @param outputStandard    whether the output holds a standard coin
     * @return true when the leak must be logged
     */
    public static boolean traceLeaked(boolean standardPayingLeg,
            boolean outputStandard) {
        return !standardPayingLeg && outputStandard;
    }

    /**
     * Whether a region fallback must be traced (issue #58): a kill in a
     * paid region whose ladders collapsed to pure Zeni. With the toggles
     * on that state is impossible; with them off it is the documented
     * fallback - either way the printed line carries the toggle reads that
     * say which it was.
     *
     * @param paidRegion whether the dimension belongs to a paid region
     * @param pureZeni   whether the ladders collapsed to Zeni
     * @return true when the fallback must be logged
     */
    public static boolean traceRegionFallback(boolean paidRegion, boolean pureZeni) {
        return paidRegion && pureZeni;
    }

    /**
     * Whether one ladder leg pays standard coins: this mod's Zeni and
     * Lightman's main chain do; Dokuro and Pol do not.
     *
     * @param leg a ladder leg's chain id, or null
     * @return true when the leg pays standard coins
     */
    public static boolean isStandardPaying(String leg) {
        return "zeni".equals(leg) || "main".equals(leg);
    }

    /**
     * Whether one item id is a standard coin the funnel must re-denominate
     * under non-standard ladders: Lightman's six main-chain core coins and
     * this mod's own zeni coins. Chocolate, antique, emeralds, this mod's
     * dokuro/pol coins and every side chain pass through by design and can
     * never trace on their own.
     *
     * @param itemId the stack's registry id ({@code namespace:path})
     * @return true when the id must convert away under non-standard ladders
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
