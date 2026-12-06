package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins the storage-form rename table (issue #39, workstream 4): the
 * twelve of Lightman's coinpile and block-of-coins ids map to the pack's
 * wording, and everything else - his coins above all, per the ruling
 * that only this mod's chains carry pack names - passes through untouched.
 */
class RenameTableTest {

    private static final String STOCK_PREFIX = "block.lightmanscurrency.";

    private static final String[] FORMS = {
        "coinpile_copper", "coinpile_iron", "coinpile_gold",
        "coinpile_emerald", "coinpile_diamond", "coinpile_netherite",
        "coinblock_copper", "coinblock_iron", "coinblock_gold",
        "coinblock_emerald", "coinblock_diamond", "coinblock_netherite"
    };

    @Test
    void everyStorageFormMapsToThePackWording() {
        for (String form : FORMS) {
            assertEquals("dragonminez_lightmans.rename.block." + form,
                    RenameTable.keyFor(STOCK_PREFIX + form),
                    form);
            assertEquals("main", RenameTable.chainFor(STOCK_PREFIX + form),
                    "the Zeni wording follows the zeniNaming switch");
        }
    }

    @Test
    void lightmansCoinsAndEverythingElsePassThrough() {
        assertNull(RenameTable.keyFor("item.lightmanscurrency.coin_copper"),
                "Lightman's coins read stock per the ruling");
        assertNull(RenameTable.keyFor("item.lightmanscurrency.coin_ancient.lapis"));
        assertNull(RenameTable.keyFor("item.lightmanscurrency.coin_chocolate_gold"));
        assertNull(RenameTable.keyFor("item.lightmanscurrency.wallet_leather"));
        assertNull(RenameTable.keyFor("minecraft:stone"));
        assertNull(RenameTable.keyFor("dragonminez_lightmans:pol_copper"),
                "this mod's own items are named by their own lang");
        assertNull(RenameTable.keyFor(null));
    }

    @Test
    void unmappedIdsHaveNoGatingChain() {
        assertNull(RenameTable.chainFor("item.lightmanscurrency.coin_copper"));
        assertNull(RenameTable.chainFor("minecraft:stone"));
        assertNull(RenameTable.chainFor(null));
    }
}
