package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins the rename table (issue #2): all twenty stock coin ids across
 * Lightman's three ladders map to this mod's pack names, everything else
 * - wallets, other mods' items, a null id - passes through untouched, and
 * each ladder resolves to the naming toggle that gates it (issue #16).
 */
class RenameTableTest {

    private static final String STOCK_PREFIX = "item.lightmanscurrency.";

    private static final String[] SUFFIXES = {
        "coin_copper", "coin_iron", "coin_gold", "coin_emerald",
        "coin_diamond", "coin_netherite",
        "coin_chocolate_copper", "coin_chocolate_iron", "coin_chocolate_gold",
        "coin_chocolate_emerald", "coin_chocolate_diamond",
        "coin_chocolate_netherite",
        "coin_ancient.copper", "coin_ancient.iron", "coin_ancient.gold",
        "coin_ancient.emerald", "coin_ancient.diamond",
        "coin_ancient.netherite", "coin_ancient.lapis",
        "coin_ancient.ender_pearl"
    };

    @Test
    void everyStockCoinIdMapsToItsPackName() {
        assertEquals(20, SUFFIXES.length, "the table has three ladders of 6+6+8");
        for (String suffix : SUFFIXES) {
            assertEquals("dragonminez_lightmans.rename." + suffix,
                    RenameTable.keyFor(STOCK_PREFIX + suffix),
                    "missing rename for " + suffix);
        }
    }

    @Test
    void packNamesAreTheRuledOnes() {
        assertEquals("dragonminez_lightmans.rename.coin_copper",
                RenameTable.keyFor("item.lightmanscurrency.coin_copper"));
        assertEquals("dragonminez_lightmans.rename.coin_ancient.netherite",
                RenameTable.keyFor("item.lightmanscurrency.coin_ancient.netherite"));
        assertEquals("dragonminez_lightmans.rename.coin_ancient.lapis",
                RenameTable.keyFor("item.lightmanscurrency.coin_ancient.lapis"));
        assertEquals("dragonminez_lightmans.rename.coin_ancient.ender_pearl",
                RenameTable.keyFor("item.lightmanscurrency.coin_ancient.ender_pearl"));
    }

    @Test
    void everythingElsePassesThrough() {
        assertNull(RenameTable.keyFor("item.lightmanscurrency.wallet_leather"));
        assertNull(RenameTable.keyFor("item.lightmanscurrency.coin_ancient.unknown"));
        assertNull(RenameTable.keyFor("minecraft:stone"));
        assertNull(RenameTable.keyFor("dragonminez_lightmans:pol_copper"));
        assertNull(RenameTable.keyFor(null));
    }

    @Test
    void chainForMapsEveryLadderToItsNamingToggle() {
        for (String suffix : SUFFIXES) {
            assertNotNull(RenameTable.chainFor(STOCK_PREFIX + suffix),
                    "no gating chain for " + suffix);
        }
        assertEquals("main", RenameTable.chainFor(STOCK_PREFIX + "coin_copper"));
        assertEquals("main", RenameTable.chainFor(STOCK_PREFIX + "coin_netherite"));
        assertEquals("chocolate_coins",
                RenameTable.chainFor(STOCK_PREFIX + "coin_chocolate_gold"));
        assertEquals("chocolate_coins",
                RenameTable.chainFor(STOCK_PREFIX + "coin_chocolate_netherite"));
        assertEquals("antique", RenameTable.chainFor(STOCK_PREFIX + "coin_ancient.lapis"));
        assertEquals("antique",
                RenameTable.chainFor(STOCK_PREFIX + "coin_ancient.ender_pearl"));
        assertNull(RenameTable.chainFor("minecraft:stone"));
        assertNull(RenameTable.chainFor(null));
    }
}
