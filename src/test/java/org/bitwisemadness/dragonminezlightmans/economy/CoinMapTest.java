package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pins the pure conversion plan (issues #1 and #20): the merchant spread
 * (800 units per emerald bought, 500 sold), the nine-emerald block rule,
 * and the slot-aware denomination search - exact single tier, exact
 * two-tier split when a second slot is free, nearest expressible value
 * below as the documented rounding. The NBT-carrying half of the ruling
 * needs real stacks and is asserted in {@code TradeConversionGameTests}.
 */
class CoinMapTest {

    @Test
    void emeraldsPriceAtTheMerchantSpread() {
        assertEquals(2_400L, CoinMap.worthFor(CoinMap.EMERALD_ID, 3, CoinMap.COST_RATE));
        assertEquals(1_500L, CoinMap.worthFor(CoinMap.EMERALD_ID, 3, CoinMap.RESULT_RATE));
        assertEquals(500L, CoinMap.worthFor(CoinMap.EMERALD_ID, 1, CoinMap.RESULT_RATE));
    }

    @Test
    void emeraldBlocksAreNineEmeraldsWorth() {
        assertEquals(14_400L,
                CoinMap.worthFor(CoinMap.EMERALD_BLOCK_ID, 2, CoinMap.COST_RATE));
        assertEquals(4_500L,
                CoinMap.worthFor(CoinMap.EMERALD_BLOCK_ID, 1, CoinMap.RESULT_RATE));
    }

    @Test
    void onlyEmeraldsPrice() {
        assertNull(CoinMap.worthFor("minecraft:dirt", 64, CoinMap.COST_RATE));
        assertNull(CoinMap.worthFor("minecraft:iron_ingot", 5, CoinMap.COST_RATE));
        assertNull(CoinMap.worthFor("lightmanscurrency:coin_emerald", 7, CoinMap.COST_RATE));
        assertNull(CoinMap.worthFor("minecraft:emerald", 0, CoinMap.COST_RATE));
    }

    @Test
    void aValueThatFitsOneStackStaysOneStack() {
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_iron", 24)),
                CoinMap.plansForWorth(2_400L, "main", 2));
        assertEquals(List.of(new CoinMap.Plan("dragonminez_lightmans:dokuro_iron", 24)),
                CoinMap.plansForWorth(2_400L, "dokuro", 2));
        assertEquals(List.of(new CoinMap.Plan("dragonminez_lightmans:pol_iron", 24)),
                CoinMap.plansForWorth(2_400L, "pol", 2));
        // A result side has one slot; a hundred emeralds' worth is ten iron.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_iron", 10)),
                CoinMap.plansForWorth(1_000L, "main", 1));
    }

    @Test
    void aValueNeedingTwoSlotsSplitsAcrossThem() {
        // 2 blocks = 14,400: no single tier holds it, gold + iron does.
        assertEquals(List.of(
                new CoinMap.Plan("lightmanscurrency:coin_gold", 1),
                new CoinMap.Plan("lightmanscurrency:coin_iron", 44)),
                CoinMap.plansForWorth(14_400L, "main", 2));
        // 64 emeralds = 51,200: five gold and twelve iron, worth exact.
        assertEquals(List.of(
                new CoinMap.Plan("lightmanscurrency:coin_gold", 5),
                new CoinMap.Plan("lightmanscurrency:coin_iron", 12)),
                CoinMap.plansForWorth(51_200L, "main", 2));
        // Same-tier pairs count too: 64 iron plus one more.
        assertEquals(List.of(
                new CoinMap.Plan("lightmanscurrency:coin_iron", 64),
                new CoinMap.Plan("lightmanscurrency:coin_iron", 1)),
                CoinMap.plansForWorth(6_500L, "main", 2));
    }

    @Test
    void oneSlotRoundsDownToTheNearestExpressibleValue() {
        // 14,400 in one slot (barter occupies the companion): 10,000, never more.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_gold", 1)),
                CoinMap.plansForWorth(14_400L, "main", 1));
        // 51,200 in one slot: five gold (50,000).
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_gold", 5)),
                CoinMap.plansForWorth(51_200L, "main", 1));
        // 150 in one slot: one iron beats sixty-four copper, never above.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_iron", 1)),
                CoinMap.plansForWorth(150L, "main", 1));
    }

    @Test
    void nonPositiveWorthsDenominateToNothing() {
        assertTrue(CoinMap.plansForWorth(0L, "main", 2).isEmpty());
        assertTrue(CoinMap.plansForWorth(-5L, "pol", 1).isEmpty());
    }

    @Test
    void resultsDenominateToTheNearestSingleStack() {
        // The diamond override at the sell spread (25,000 x 500/800 =
        // 15,625) rounds to the closest expressible figure - two gold,
        // not a cliff down to one.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_gold", 2)),
                CoinMap.plansForResult(15_625L, "main"));
        // Exact tiers stay exact.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_iron", 15)),
                CoinMap.plansForResult(1_500L, "main"));
        // Wool at the sell spread (100 x 18 x 500/800 = 1,125) lands on
        // the nearest iron, never above the figure.
        assertEquals(List.of(new CoinMap.Plan("lightmanscurrency:coin_iron", 11)),
                CoinMap.plansForResult(1_125L, "main"));
        assertTrue(CoinMap.plansForResult(0L, "main").isEmpty());
    }
}
