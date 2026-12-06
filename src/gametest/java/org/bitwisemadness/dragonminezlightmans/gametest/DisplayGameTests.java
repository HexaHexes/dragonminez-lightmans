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
 * Issue #39 workstream 4: this mod's three chains render with the pack's
 * names through the narrowed chain-display hook, while Lightman's own
 * chains - main, chocolate, antique - fall through to his stock
 * composition byte for byte (the mixin no longer touches them), and the
 * per-chain naming switches still gate our chains. Asserted through the
 * real {@code formatValue} / {@code AncientMoneyValue.getText} paths the
 * shipped mixins hook.
 *
 * <p>One test, not several: a GameTest batch runs its structures
 * concurrently, and the toggle test's temporary flag flip must never race
 * a sibling's assertion.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DisplayGameTests {

    private DisplayGameTests() {
    }

    /** Our chains named, Lightman's chains stock, then the toggles. */
    @GameTest(template = "empty")
    public static void zeni_display_and_toggle(GameTestHelper helper) {
        try {
            ZeniNamingState.setEnabled(true);

            expectRendered(helper, CoinValue.fromNumber("zeni", 24_000_000L),
                    "24,000,000 Zeni");
            expectRendered(helper, CoinValue.fromNumber("dokuro", 300L), "300 Dokuro");
            expectRendered(helper, CoinValue.fromNumber("pol", 45_000L), "45,000 Pol");

            // Lightman's chains render stock - the mixin never touches them.
            // (Chocolate is not asserted: Lightman's own stock name for it
            // reads the same word, so no observable difference exists.)
            String stockMain = CoinValue.fromNumber("main", 24_000_000L)
                    .getText().getString();
            if (stockMain.endsWith(" Zeni")) {
                helper.fail("Lightman's main chain still carries the Zeni name: "
                        + stockMain);
                return;
            }
            String stockAntique = AncientMoneyValue.of(AncientCoinType.COPPER, 300L)
                    .getText().getString();
            if (stockAntique.endsWith(" Antique")) {
                helper.fail("antique display still carries the Antique name: "
                        + stockAntique);
                return;
            }

            // one of our chains off leaves its siblings named (issue #16)
            ZeniNamingState.setChain("dokuro", false);
            String stockDokuro = CoinValue.fromNumber("dokuro", 300L)
                    .getText().getString();
            if (stockDokuro.endsWith(" Dokuro")) {
                helper.fail("dokuroNaming off still renders Dokuro: " + stockDokuro);
                return;
            }
            expectRendered(helper, CoinValue.fromNumber("zeni", 24_000_000L),
                    "24,000,000 Zeni");
            ZeniNamingState.setChain("dokuro", true);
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
