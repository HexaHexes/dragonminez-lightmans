package org.bitwisemadness.dragonminezlightmans.gametest;

import io.github.lightman314.lightmanscurrency.api.money.value.MoneyValue;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import io.github.lightman314.lightmanscurrency.common.items.ancient_coins.AncientCoinType;
import io.github.lightman314.lightmanscurrency.common.money.ancient_money.AncientMoneyValue;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;

/**
 * Issues #2 and #13: LC money totals render as Zeni names after the amount
 * while the flag is on and fall back to Lightman's stock composition when
 * it is off - asserted through the real {@code formatValue} /
 * {@code AncientMoneyValue.getText} paths the shipped mixins hook.
 *
 * <p>One test, not three: a GameTest batch runs its structures
 * concurrently, and the toggle test's temporary flag flip must never race
 * a sibling's assertion. The rename half is client-only (the mixin lives
 * in the client array) and is pinned by {@code RenameTableTest} plus the
 * {@code runClient} gate.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DisplayGameTests {

    private DisplayGameTests() {
    }

    /** Names on every present ladder, then the stock fallback, then back. */
    @GameTest(template = "empty")
    public static void zeni_display_and_toggle(GameTestHelper helper) {
        try {
            ZeniNamingState.setEnabled(true);

            expectRendered(helper, CoinValue.fromNumber("main", 24_000_000L),
                    "24,000,000 Zeni");
            expectRendered(helper, CoinValue.fromNumber("emeralds", 24_000_000L),
                    "24,000,000 Emeralds");
            expectRendered(helper, CoinValue.fromNumber("dokuro", 300L), "300 Dokuro");
            expectRendered(helper, CoinValue.fromNumber("pol", 45_000L), "45,000 Pol");
            expectRendered(helper, AncientMoneyValue.of(AncientCoinType.COPPER, 300L),
                    "300 Antique");

            // flag off: Lightman's stock composition, no Zeni residue
            ZeniNamingState.setEnabled(false);
            String stockChain = CoinValue.fromNumber("main", 24_000_000L)
                    .getText().getString();
            if (stockChain.endsWith(" Zeni")) {
                helper.fail("stock display still carries the Zeni name: " + stockChain);
                return;
            }
            String stockAntique = AncientMoneyValue.of(AncientCoinType.COPPER, 300L)
                    .getText().getString();
            if (stockAntique.endsWith(" Antique")) {
                helper.fail("stock antique display still carries the Antique name: "
                        + stockAntique);
                return;
            }

            // flag back on: the rendering returns without a reload
            ZeniNamingState.setEnabled(true);
            expectRendered(helper, CoinValue.fromNumber("main", 24_000_000L),
                    "24,000,000 Zeni");

            // one chain off leaves its siblings named (issue #16)
            ZeniNamingState.setChain("dokuro", false);
            String stockDokuro = CoinValue.fromNumber("dokuro", 300L)
                    .getText().getString();
            if (stockDokuro.endsWith(" Dokuro")) {
                helper.fail("dokuroNaming off still renders Dokuro: " + stockDokuro);
                return;
            }
            expectRendered(helper, CoinValue.fromNumber("main", 24_000_000L),
                    "24,000,000 Zeni");
            ZeniNamingState.setChain("antique", false);
            String stockAntiqueOnly = AncientMoneyValue.of(AncientCoinType.COPPER, 300L)
                    .getText().getString();
            if (stockAntiqueOnly.endsWith(" Antique")) {
                helper.fail("antiqueNaming off still renders Antique: "
                        + stockAntiqueOnly);
                return;
            }
            ZeniNamingState.setChain("dokuro", true);
            ZeniNamingState.setChain("antique", true);
            expectRendered(helper, CoinValue.fromNumber("dokuro", 300L), "300 Dokuro");
            helper.succeed();
        } finally {
            ZeniNamingState.setEnabled(true);
        }
    }

    private static void expectRendered(GameTestHelper helper, MoneyValue value,
            String expected) {
        String rendered = value.getText().getString();
        if (!expected.equals(rendered)) {
            helper.fail("expected '" + expected + "' but rendered '" + rendered + "'");
        }
    }
}
