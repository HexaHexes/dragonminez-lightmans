package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.coins.atm.data.ATMData;
import io.github.lightman314.lightmanscurrency.api.money.coins.atm.data.ATMPageManager;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import java.util.List;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The ATM exchange pages follow the hide-builtin ruling (issue #40): with
 * the switch on, main and chocolate fail the constructor's
 * {@code hasATMData} filter - they never join the page manager's chain
 * list, so the dropdown and the pages show only this mod's Zeni (with
 * Dokuro and Pol beside it) - and the initial selection falls to Zeni
 * rather than to index zero of a hash-ordered list or the remembered
 * stock "main" default. Both redirects are gated by the mirrored
 * {@code hideBuiltinChains} flag; with it off every call passes straight
 * through and Lightman's ATM behaves exactly as stock.
 *
 * <p>Client array only - the page manager is built by the ATM screens.
 * {@code remap = false}: {@code hasATMData}, the constructor and
 * {@code List.get} resolve without the refmap - the descriptor classes
 * keep their names in production.</p>
 */
@Mixin(ATMPageManager.class)
public abstract class ATMPageManagerMixin {
    /**
     * Lightman's built-ins fail the chain filter while the switch is on,
     * so they never reach the page list.
     */
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lio/github/lightman314/lightmanscurrency"
                    + "/api/money/coins/data/ChainData;hasATMData()Z"),
            remap = false)
    private boolean dragonminezLightmans$hideBuiltins(ChainData chain) {
        if (ZeniNamingState.hideBuiltins() && isBuiltin(chain.chain)) {
            return false;
        }
        return chain.hasATMData();
    }

    /**
     * The stock fallback picks index zero of the hash-ordered page list -
     * arbitrary. While the switch is on, Zeni takes that slot so the ATM
     * opens on this mod's default currency.
     */
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Ljava/util/List;get(I)Ljava/lang/Object;"),
            remap = false)
    private Object dragonminezLightmans$defaultToZeni(List<ATMData> pages,
            int index) {
        if (ZeniNamingState.hideBuiltins()) {
            for (ATMData page : pages) {
                if (CurrencyChainSpec.ZENI_CHAIN.equals(page.chain.chain)) {
                    return page;
                }
            }
        }
        return pages.get(index);
    }

    private static boolean isBuiltin(String chain) {
        return "main".equals(chain) || "chocolate_coins".equals(chain);
    }
}
