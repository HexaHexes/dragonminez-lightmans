package org.bitwisemadness.dragonminezlightmans.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pins the pure chain spec: both custom currencies must climb the standard
 * Zeni ladder (1/10/100/1,000/10,000/100,000), and the ids the registry,
 * lang files and gametests key off stay the ruled-on ones.
 */
class CurrencyChainSpecTest {

    @Test
    void ladderMirrorsTheStandardChain() {
        long[] expected = {1L, 10L, 100L, 1_000L, 10_000L, 100_000L};
        for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
            assertEquals(expected[tier], CurrencyChainSpec.coreValue(tier),
                    "tier " + tier + " must match the standard ladder");
        }
    }

    @Test
    void chainsAndTiersAreTheRuledOnes() {
        assertEquals(List.of("pol", "dokuro"), CurrencyChainSpec.CHAINS);
        assertEquals(List.of("copper", "iron", "gold", "emerald", "diamond", "netherite"),
                CurrencyChainSpec.TIERS);
        assertEquals(10, CurrencyChainSpec.TIER_RATIO);
    }

    @Test
    void displayNameKeysLiveInThisModsNamespace() {
        assertEquals("dragonminez_lightmans.chain.pol",
                CurrencyChainSpec.displayNameKey(CurrencyChainSpec.POL_CHAIN));
        assertEquals("dragonminez_lightmans.chain.dokuro",
                CurrencyChainSpec.displayNameKey(CurrencyChainSpec.DOKURO_CHAIN));
    }
}
