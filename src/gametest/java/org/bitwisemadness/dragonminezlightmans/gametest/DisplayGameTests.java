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
 * Issue #2: LC money totals render as Zeni while the flag is on and fall
 * back to Lightman's stock composition when it is off - asserted through
 * the real {@code formatValue} / {@code AncientMoneyValue.getText} paths
 * the shipped mixins hook.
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

    /** Prefixes on every present ladder, then the stock fallback, then back. */
    @GameTest(template = "empty")
    public static void zeni_display_and_toggle(GameTestHelper helper) {
        try {
            ZeniNamingState.setEnabled(true);

            expectRendered(helper, CoinValue.fromNumber("main", 24_000_000L),
                    "Ƶ 24,000,000");
            expectRendered(helper, CoinValue.fromNumber("dokuro", 300L), "DƵ 300");
            expectRendered(helper, CoinValue.fromNumber("pol", 45_000L), "PƵ 45,000");
            expectRendered(helper, AncientMoneyValue.of(AncientCoinType.COPPER, 300L),
                    "AƵ 300");

            // flag off: Lightman's stock composition, no Zeni residue
            ZeniNamingState.setEnabled(false);
            String stockChain = CoinValue.fromNumber("main", 24_000_000L)
                    .getText().getString();
            if (stockChain.startsWith("Ƶ ")) {
                helper.fail("stock display still carries the Zeni prefix: " + stockChain);
                return;
            }
            String stockAntique = AncientMoneyValue.of(AncientCoinType.COPPER, 300L)
                    .getText().getString();
            if (stockAntique.startsWith("AƵ ")) {
                helper.fail("stock antique display still carries the A-Z prefix: "
                        + stockAntique);
                return;
            }

            // flag back on: the rendering returns without a reload
            ZeniNamingState.setEnabled(true);
            expectRendered(helper, CoinValue.fromNumber("main", 24_000_000L),
                    "Ƶ 24,000,000");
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
