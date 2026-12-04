package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Pins the pure conversion plan (issue #1): only emeralds convert, counts
 * are preserved 1:1, an emerald block becomes nine coins, and everything
 * else plans to nothing. The NBT-carrying half of the ruling needs real
 * stacks and is asserted in {@code TradeConversionGameTests} instead.
 */
class CoinMapTest {

    @Test
    void emeraldsBecomeTheLaddersEmeraldCoin() {
        CoinMap.Plan plan = CoinMap.planFor(CoinMap.EMERALD_ID, 3, "main");
        assertEquals("lightmanscurrency:coin_emerald", plan.itemId());
        assertEquals(3, plan.count());

        CoinMap.Plan dokuro = CoinMap.planFor(CoinMap.EMERALD_ID, 3, "dokuro");
        assertEquals("dragonminez_lightmans:dokuro_emerald", dokuro.itemId());
        assertEquals(3, dokuro.count());

        CoinMap.Plan pol = CoinMap.planFor(CoinMap.EMERALD_ID, 3, "pol");
        assertEquals("dragonminez_lightmans:pol_emerald", pol.itemId());
        assertEquals(3, pol.count());
    }

    @Test
    void emeraldBlocksBecomeNineCoins() {
        CoinMap.Plan plan = CoinMap.planFor(CoinMap.EMERALD_BLOCK_ID, 2, "pol");
        assertEquals("dragonminez_lightmans:pol_emerald", plan.itemId());
        assertEquals(18, plan.count());
    }

    @Test
    void onlyEmeraldsConvert() {
        assertNull(CoinMap.planFor("minecraft:dirt", 64, "main"));
        assertNull(CoinMap.planFor("minecraft:iron_ingot", 5, "dokuro"));
        assertNull(CoinMap.planFor("lightmanscurrency:coin_emerald", 7, "pol"));
        assertNull(CoinMap.planFor("minecraft:emerald", 0, "main"));
    }
}
