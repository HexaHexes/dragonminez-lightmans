package org.bitwisemadness.dragonminezlightmans.display;

import java.util.Map;

/**
 * The coin rename table (issue #2): Lightman's Currency's stock
 * description ids mapped to this mod's pack names, keyed the way the client
 * mixin resolves them - the stock id off {@code Item.getDescriptionId},
 * which already folds the antique ladder's per-type ids (nine netherite
 * sub-variants collapse to one via LC's {@code translationTag}).
 *
 * <p>Pure strings on both sides so the unit suite pins all twenty mappings
 * without a registry. Pol and Dokuro are deliberately absent: those are
 * this mod's own items, already named by its own lang, and are never
 * gated by {@code zeniNaming} (decision recorded in issue #2).</p>
 */
public final class RenameTable {

    private static final String PREFIX = "dragonminez_lightmans.rename.";

    private static final Map<String, String> RENAMES = Map.ofEntries(
            // standard ladder -> Zeni
            Map.entry("item.lightmanscurrency.coin_copper", PREFIX + "coin_copper"),
            Map.entry("item.lightmanscurrency.coin_iron", PREFIX + "coin_iron"),
            Map.entry("item.lightmanscurrency.coin_gold", PREFIX + "coin_gold"),
            Map.entry("item.lightmanscurrency.coin_emerald", PREFIX + "coin_emerald"),
            Map.entry("item.lightmanscurrency.coin_diamond", PREFIX + "coin_diamond"),
            Map.entry("item.lightmanscurrency.coin_netherite", PREFIX + "coin_netherite"),
            // chocolate ladder -> <tier> Chocolate
            Map.entry("item.lightmanscurrency.coin_chocolate_copper",
                    PREFIX + "coin_chocolate_copper"),
            Map.entry("item.lightmanscurrency.coin_chocolate_iron",
                    PREFIX + "coin_chocolate_iron"),
            Map.entry("item.lightmanscurrency.coin_chocolate_gold",
                    PREFIX + "coin_chocolate_gold"),
            Map.entry("item.lightmanscurrency.coin_chocolate_emerald",
                    PREFIX + "coin_chocolate_emerald"),
            Map.entry("item.lightmanscurrency.coin_chocolate_diamond",
                    PREFIX + "coin_chocolate_diamond"),
            Map.entry("item.lightmanscurrency.coin_chocolate_netherite",
                    PREFIX + "coin_chocolate_netherite"),
            // antique ladder -> Antique Zeni (all eight type ids)
            Map.entry("item.lightmanscurrency.coin_ancient.copper",
                    PREFIX + "coin_ancient.copper"),
            Map.entry("item.lightmanscurrency.coin_ancient.iron",
                    PREFIX + "coin_ancient.iron"),
            Map.entry("item.lightmanscurrency.coin_ancient.gold",
                    PREFIX + "coin_ancient.gold"),
            Map.entry("item.lightmanscurrency.coin_ancient.emerald",
                    PREFIX + "coin_ancient.emerald"),
            Map.entry("item.lightmanscurrency.coin_ancient.diamond",
                    PREFIX + "coin_ancient.diamond"),
            Map.entry("item.lightmanscurrency.coin_ancient.netherite",
                    PREFIX + "coin_ancient.netherite"),
            Map.entry("item.lightmanscurrency.coin_ancient.lapis",
                    PREFIX + "coin_ancient.lapis"),
            Map.entry("item.lightmanscurrency.coin_ancient.ender_pearl",
                    PREFIX + "coin_ancient.ender_pearl"));

    private RenameTable() {
    }

    /**
     * The rename key for a stock coin name, or {@code null} when the item
     * is not one of Lightman's three coin ladders (everything else keeps
     * its stock name).
     *
     * @param stockDescriptionId the item's stock description id
     * @return this mod's translation key, or null for a pass-through
     */
    public static String keyFor(String stockDescriptionId) {
        if (stockDescriptionId == null) {
            return null;
        }
        return RENAMES.get(stockDescriptionId);
    }

    /**
     * Which naming toggle gates a stock coin's rename (issue #16): the
     * ladder a stock id belongs to, as the chain id
     * {@link ZeniNamingState#enabledFor(String)} understands - {@code main}
     * for the standard ladder, {@code chocolate_coins} for the seasonal
     * one, {@code antique} for ancient money (which is not a chain), and
     * {@code null} for anything this table does not rename.
     *
     * @param stockDescriptionId the item's stock description id
     * @return the gating chain id, or null for a pass-through
     */
    public static String chainFor(String stockDescriptionId) {
        String key = keyFor(stockDescriptionId);
        if (key == null) {
            return null;
        }
        if (key.contains("chocolate")) {
            return "chocolate_coins";
        }
        if (key.contains("ancient")) {
            return "antique";
        }
        return "main";
    }
}
