package org.bitwisemadness.dragonminezlightmans.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pins the pure chain spec: both custom currencies climb the pack's x100
 * Zeni ladder (1/100/10,000/1,000,000/100,000,000/10,000,000,000 - issue
 * #25), and the ids the registry, lang files and gametests key off stay
 * the ruled-on ones.
 */
class CurrencyChainSpecTest {

    @Test
    void ladderMirrorsTheStandardChain() {
        long[] expected = {
            1L, 100L, 10_000L, 1_000_000L, 100_000_000L, 10_000_000_000L};
        for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
            assertEquals(expected[tier], CurrencyChainSpec.coreValue(tier),
                    "tier " + tier + " must match the standard ladder");
        }
    }

    @Test
    void chainsAndTiersAreTheRuledOnes() {
        assertEquals(List.of("zeni", "pol", "dokuro"),
                CurrencyChainSpec.CHAINS);
        assertEquals(List.of("copper", "iron", "gold", "emerald", "diamond", "netherite"),
                CurrencyChainSpec.TIERS);
        assertEquals(100, CurrencyChainSpec.TIER_RATIO);
    }

    @Test
    void displayNameKeysLiveInThisModsNamespace() {
        assertEquals("dragonminez_lightmans.chain.pol",
                CurrencyChainSpec.displayNameKey(CurrencyChainSpec.POL_CHAIN));
        assertEquals("dragonminez_lightmans.chain.dokuro",
                CurrencyChainSpec.displayNameKey(CurrencyChainSpec.DOKURO_CHAIN));
    }
}
