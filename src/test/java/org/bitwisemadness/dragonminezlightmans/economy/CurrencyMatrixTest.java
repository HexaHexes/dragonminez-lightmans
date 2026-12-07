package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pins the pure currency matrix (issue #1): the dimension ladder list, the
 * currency-toggle fallback to Zeni and the coin-id mapping - the whole
 * ruling, without a Minecraft runtime.
 */
class CurrencyMatrixTest {

    @Test
    void dokuroDimensionsPayDokuro() {
        assertEquals("dokuro", CurrencyMatrix.chainFor("dragonminez:namek", true, true));
        assertEquals("dokuro",
                CurrencyMatrix.chainFor("dmzsparking:namek_origin", true, true));
        assertEquals("dokuro", CurrencyMatrix.chainFor("dmzsparking:new_namek", true, true));
        assertEquals("dokuro", CurrencyMatrix.chainFor("dragonminez:demon_realm", true, true));
    }

    @Test
    void friezaDimensionsPayPol() {
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:vegeta", true, true));
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:new_planet_vegeta", true, true));
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:frost_origin", true, true));
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:space", true, true));
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:ship_interiors", true, true));
    }

    @Test
    void everythingElsePaysZeni() {
        assertEquals("main", CurrencyMatrix.chainFor("minecraft:overworld", true, true));
        assertEquals("main", CurrencyMatrix.chainFor("minecraft:the_nether", true, true));
        assertEquals("main", CurrencyMatrix.chainFor("minecraft:the_end", true, true));
        assertEquals("main", CurrencyMatrix.chainFor("dmzsparking:future_earth", true, true));
        assertEquals("main", CurrencyMatrix.chainFor("dmzsparking:imecka", true, true));
    }

    @Test
    void disabledCurrencyFallsBackToZeni() {
        assertEquals("main", CurrencyMatrix.chainFor("dragonminez:namek", false, true));
        assertEquals("main", CurrencyMatrix.chainFor("dmzsparking:vegeta", true, false));
        assertEquals("main", CurrencyMatrix.chainFor("dragonminez:demon_realm", false, false));
        // an enabled currency in its own dimension is unaffected by the other toggle
        assertEquals("dokuro", CurrencyMatrix.chainFor("dragonminez:namek", true, false));
        assertEquals("pol", CurrencyMatrix.chainFor("dmzsparking:vegeta", false, true));
    }

    @Test
    void coinIdsFollowTheLadder() {
        assertEquals("lightmanscurrency:coin_emerald",
                CurrencyMatrix.coinItemId(CurrencyMatrix.LC_MAIN_CHAIN, "emerald"));
        assertEquals("dragonminez_lightmans:dokuro_emerald",
                CurrencyMatrix.coinItemId("dokuro", "emerald"));
        assertEquals("dragonminez_lightmans:pol_copper",
                CurrencyMatrix.coinItemId("pol", "copper"));
        // an unknown chain reads as Zeni rather than inventing an id
        assertEquals("lightmanscurrency:coin_netherite",
                CurrencyMatrix.coinItemId("something_else", "netherite"));
    }

    @Test
    void disabledFallbackRoundTripsThroughCoinIds() {
        // the whole issue-1 fallback in one assertion: a Namek trade with
        // Dokuro disabled plans to the Zeni coin of the same material
        String chain = CurrencyMatrix.chainFor("dragonminez:namek", false, true);
        assertEquals("lightmanscurrency:coin_emerald",
                CurrencyMatrix.coinItemId(chain, "emerald"));
    }

    @Test
    void ownZeniRoutesZeniOutcomesToOurChain() {
        assertEquals("zeni",
                CurrencyMatrix.chainFor("minecraft:overworld", true, true, true));
        assertEquals("zeni",
                CurrencyMatrix.chainFor("dragonminez:namek", false, true, true));
        assertEquals("dokuro",
                CurrencyMatrix.chainFor("dragonminez:namek", true, true, true));
        assertEquals("main",
                CurrencyMatrix.chainFor("minecraft:overworld", true, true, false));
    }

    @Test
    void ownZeniCoinIdsAreThisModsItems() {
        assertEquals("dragonminez_lightmans:zeni_emerald",
                CurrencyMatrix.coinItemId("zeni", "emerald"));
        assertEquals("lightmanscurrency:coin_emerald",
                CurrencyMatrix.coinItemId(CurrencyMatrix.LC_MAIN_CHAIN, "emerald"));
    }

    @Test
    void paidRegionsCoverDokuroAndPolWorlds() {
        assertTrue(CurrencyMatrix.isPaidRegion("dragonminez:namek"));
        assertTrue(CurrencyMatrix.isPaidRegion("dmzsparking:namek_origin"));
        assertTrue(CurrencyMatrix.isPaidRegion("dmzsparking:new_namek"));
        assertTrue(CurrencyMatrix.isPaidRegion("dragonminez:demon_realm"));
        assertTrue(CurrencyMatrix.isPaidRegion("dmzsparking:vegeta"));
        assertTrue(CurrencyMatrix.isPaidRegion("dmzsparking:space"));
        assertFalse(CurrencyMatrix.isPaidRegion("minecraft:overworld"));
        assertFalse(CurrencyMatrix.isPaidRegion("dmzsparking:imecka"));
    }
}
