package org.bitwisemadness.dragonminezlightmans.display;

import java.util.Map;

/**
 * The storage-form rename table (issue #39, workstream 4): Lightman's
 * stock coinpile and block-of-coins items map to this mod's pack wording
 * ("Block of Copper Zeni", "Copper Zeni Pile"). Lightman's <em>coins</em>
 * are deliberately absent - the owner's ruling is that every LC-coin
 * display mixin comes out and only this mod's chains carry pack names, so
 * coin items, worth lines and the LC-chain totals all read stock. The
 * blocks keep a rename path of their own because a cross-mod lang
 * override is not deterministic in the pack's load order (the issue's
 * spike): this table resolves by id, never by pack priority.
 *
 * <p>Pure strings on both sides so the unit suite pins the twelve
 * mappings without a registry. The gating chain is {@code main} for every
 * entry, so the {@code zeniNaming} switch (which renames the Zeni
 * wording) is the one that gates these forms.</p>
 */
public final class RenameTable {

    private static final String PREFIX = "dragonminez_lightmans.rename.block.";

    private static final Map<String, String> RENAMES = Map.ofEntries(
            Map.entry("block.lightmanscurrency.coinpile_copper",
                    PREFIX + "coinpile_copper"),
            Map.entry("block.lightmanscurrency.coinpile_iron",
                    PREFIX + "coinpile_iron"),
            Map.entry("block.lightmanscurrency.coinpile_gold",
                    PREFIX + "coinpile_gold"),
            Map.entry("block.lightmanscurrency.coinpile_emerald",
                    PREFIX + "coinpile_emerald"),
            Map.entry("block.lightmanscurrency.coinpile_diamond",
                    PREFIX + "coinpile_diamond"),
            Map.entry("block.lightmanscurrency.coinpile_netherite",
                    PREFIX + "coinpile_netherite"),
            Map.entry("block.lightmanscurrency.coinblock_copper",
                    PREFIX + "coinblock_copper"),
            Map.entry("block.lightmanscurrency.coinblock_iron",
                    PREFIX + "coinblock_iron"),
            Map.entry("block.lightmanscurrency.coinblock_gold",
                    PREFIX + "coinblock_gold"),
            Map.entry("block.lightmanscurrency.coinblock_emerald",
                    PREFIX + "coinblock_emerald"),
            Map.entry("block.lightmanscurrency.coinblock_diamond",
                    PREFIX + "coinblock_diamond"),
            Map.entry("block.lightmanscurrency.coinblock_netherite",
                    PREFIX + "coinblock_netherite"));

    private RenameTable() {
    }

    /**
     * The rename key for a stock description id, or {@code null} when the
     * item is not one of Lightman's storage forms (everything else -
     * Lightman's coins included - keeps its stock name).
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
     * Which naming toggle gates a stock id's rename: {@code main} for the
     * storage forms (the Zeni wording follows {@code zeniNaming}), null
     * for anything this table does not rename.
     *
     * @param stockDescriptionId the item's stock description id
     * @return the gating chain id, or null for a pass-through
     */
    public static String chainFor(String stockDescriptionId) {
        return keyFor(stockDescriptionId) == null ? null : "main";
    }
}
