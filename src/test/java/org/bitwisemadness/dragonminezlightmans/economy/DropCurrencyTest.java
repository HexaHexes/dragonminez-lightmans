package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.junit.jupiter.api.Test;

/**
 * Pins the drop currency rules (issue #3): the dimension matrix with the
 * Frieza army override ahead of it, the per-share currency toggles, the
 * 50/50 split and its odd-coin rule, and exact decomposition on the pack's
 * x100 ladder (issue #25) - all pure, without a game runtime.
 */
class DropCurrencyTest {

    private static final String ZENI = CurrencyMatrix.LC_MAIN_CHAIN;
    private static final String DOKURO = CurrencyChainSpec.DOKURO_CHAIN;
    private static final String POL = CurrencyChainSpec.POL_CHAIN;

    @Test
    void nonFriezaKillsPayTheRegionalLadder() {
        // Zeni regions: the Overworld, the Nether, the End, Future Earth, unlisted dims.
        assertLadders("minecraft:overworld", false, true, true, ZENI, ZENI);
        assertLadders("minecraft:the_nether", false, true, true, ZENI, ZENI);
        assertLadders("minecraft:the_end", false, true, true, ZENI, ZENI);
        assertLadders("dmzsparking:future_earth", false, true, true, ZENI, ZENI);
        assertLadders("somepack:somewhere", false, true, true, ZENI, ZENI);
        // Dokuro regions.
        assertLadders("dragonminez:namek", false, true, true, DOKURO, DOKURO);
        assertLadders("dmzsparking:new_namek", false, true, true, DOKURO, DOKURO);
        assertLadders("dragonminez:demon_realm", false, true, true, DOKURO, DOKURO);
        // Pol regions.
        assertLadders("dmzsparking:vegeta", false, true, true, POL, POL);
        assertLadders("dmzsparking:new_planet_vegeta", false, true, true, POL, POL);
        assertLadders("dmzsparking:frost_origin", false, true, true, POL, POL);
        assertLadders("dmzsparking:space", false, true, true, POL, POL);
        assertLadders("dmzsparking:ship_interiors", false, true, true, POL, POL);
        // A disabled currency falls back to Zeni, same material, same counts.
        assertLadders("dragonminez:namek", false, false, true, ZENI, ZENI);
        assertLadders("dmzsparking:vegeta", false, true, false, ZENI, ZENI);
    }

    @Test
    void friezaKillsOverrideTheMatrix() {
        // Dokuro worlds: stolen local loot plus army wages - a real mix.
        assertLadders("dragonminez:namek", true, true, true, DOKURO, POL);
        assertLadders("dmzsparking:new_namek", true, true, true, DOKURO, POL);
        assertLadders("dragonminez:demon_realm", true, true, true, DOKURO, POL);
        // Each share through its own toggle - the mix survives a disabled Dokuro.
        assertLadders("dragonminez:namek", true, false, true, ZENI, POL);
        assertLadders("dragonminez:namek", true, true, false, DOKURO, ZENI);
        assertLadders("dragonminez:namek", true, false, false, ZENI, ZENI);
        // Everywhere else: Pol wages only, collapsing to the single ladder.
        assertLadders("minecraft:overworld", true, true, true, POL, POL);
        assertLadders("dmzsparking:vegeta", true, true, true, POL, POL);
        assertLadders("dmzsparking:future_earth", true, true, true, POL, POL);
        assertLadders("minecraft:overworld", true, true, false, ZENI, ZENI);
    }

    @Test
    void splitSharesPartitionFiftyFiftyWithTheOddCoinGoingFirst() {
        DropCurrency.Ladders split = new DropCurrency.Ladders(DOKURO, POL);
        assertTrue(split.isSplit());
        assertEquals(new DropCurrency.Shares(25L, 25L), split.partition(50L));
        // The odd coin of an odd split goes to first - Dokuro takes it.
        assertEquals(new DropCurrency.Shares(26L, 25L), split.partition(51L));

        DropCurrency.Ladders one = new DropCurrency.Ladders(ZENI, ZENI);
        assertFalse(one.isSplit());
        // A collapsed ladder sends the whole worth to first, never splitting.
        assertEquals(new DropCurrency.Shares(51L, 0L), one.partition(51L));
        assertEquals(new DropCurrency.Shares(0L, 0L), one.partition(0L));
    }

    @Test
    void decomposePreservesWorthExactlyAndNeverExceedsAStack() {
        assertEquals(List.of(), DropCurrency.decompose(0L, ZENI));
        assertEquals(List.of(), DropCurrency.decompose(-5L, ZENI));
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_copper", 1)),
                DropCurrency.decompose(1L, ZENI));
        // 25 Dokuro: below the x100 iron step, so twenty-five copper.
        assertEquals(List.of(new CoinMap.Plan("dragonminez_lightmans:dokuro_copper", 25)),
                DropCurrency.decompose(25L, DOKURO));

        // Every tier of 10,203,040,506 at once, each stack well under a full one.
        assertEquals(List.of(
                new CoinMap.Plan("lightmanscurrency:coin_netherite", 1),
                new CoinMap.Plan("lightmanscurrency:coin_diamond", 2),
                new CoinMap.Plan("lightmanscurrency:coin_emerald", 3),
                new CoinMap.Plan("lightmanscurrency:coin_gold", 4),
                new CoinMap.Plan("lightmanscurrency:coin_iron", 5),
                new CoinMap.Plan("lightmanscurrency:coin_copper", 6)),
                DropCurrency.decompose(10_203_040_506L, ZENI));

        // 65 netherite coins never exceed one stack: 64 plus the remainder.
        assertEquals(List.of(
                new CoinMap.Plan("lightmanscurrency:coin_netherite", 64),
                new CoinMap.Plan("lightmanscurrency:coin_netherite", 1)),
                DropCurrency.decompose(650_000_000_000L, ZENI));
        assertEquals(List.of(
                new CoinMap.Plan("dragonminez_lightmans:pol_netherite", 64),
                new CoinMap.Plan("dragonminez_lightmans:pol_netherite", 64),
                new CoinMap.Plan("dragonminez_lightmans:pol_netherite", 2)),
                DropCurrency.decompose(1_300_000_000_000L, POL));
    }

    private static void assertLadders(String dimensionId, boolean frieza,
            boolean dokuroEnabled, boolean polEnabled, String first, String second) {
        assertEquals(new DropCurrency.Ladders(first, second),
                DropCurrency.laddersFor(dimensionId, frieza, dokuroEnabled, polEnabled,
                        false),
                dimensionId + " frieza=" + frieza
                        + " dokuro=" + dokuroEnabled + " pol=" + polEnabled);
    }

    /** Issue #39: with the switch on, every Zeni outcome is this mod's chain. */
    @Test
    void ownZeniReplacesZeniOutcomes() {
        assertEquals(new DropCurrency.Ladders("zeni", "zeni"),
                DropCurrency.laddersFor("minecraft:overworld", false,
                        true, true, true));
        assertEquals(new DropCurrency.Ladders("dokuro", "dokuro"),
                DropCurrency.laddersFor("dragonminez:namek", false,
                        true, true, true));
        assertEquals(new DropCurrency.Ladders("dokuro", "zeni"),
                DropCurrency.laddersFor("dragonminez:namek", true,
                        true, false, true));
        assertEquals(new DropCurrency.Ladders("zeni", "zeni"),
                DropCurrency.laddersFor("dmzsparking:vegeta", false,
                        true, false, true));
    }
}
