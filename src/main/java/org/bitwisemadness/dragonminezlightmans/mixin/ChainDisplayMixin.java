package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;
import org.bitwisemadness.dragonminezlightmans.display.MoneyDisplay;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * This mod's chain money totals render with the pack's names (issues #2,
 * #16 and #39): every formatted chain value funnels through
 * {@code ChainData.formatValue} - {@code CoinValue.getText} is the only
 * caller - so one injection covers wallets, terminals, trade prices and
 * every other total, per chain id.
 *
 * <p>Narrowed by the issue #39 ruling: the hook formats <em>this mod's
 * chains only</em> (Zeni, Dokuro and Pol - {@link CurrencyChainSpec}),
 * so Lightman's own chains - main, chocolate and the rest - fall through
 * to his stock composition byte for byte, and only our chains carry pack
 * names. With a chain's naming flag off (issue #16 gives every chain its
 * own) it also returns nothing and Lightman's stock formatting runs
 * untouched. The name lookup returns null for chains this mod does not
 * format, which is the deliberate no-op.</p>
 *
 * <p>{@code remap = false}: {@code formatValue} is Lightman's own method,
 * absent from the MC mappings; every class in the descriptor keeps its
 * name in production.</p>
 */
@Mixin(ChainData.class)
public abstract class ChainDisplayMixin {

    @Inject(method = "formatValue(Lio/github/lightman314/lightmanscurrency"
            + "/api/money/value/builtin/CoinValue;Lnet/minecraft/network/chat"
            + "/MutableComponent;)Lnet/minecraft/network/chat/MutableComponent;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void dragonminezLightmans$formatZeni(CoinValue value, MutableComponent original,
            CallbackInfoReturnable<MutableComponent> cir) {
        ChainData self = (ChainData) (Object) this;
        if (!CurrencyChainSpec.CHAINS.contains(self.chain)) {
            return;
        }
        if (!ZeniNamingState.enabledFor(self.chain)) {
            return;
        }
        String name = MoneyDisplay.nameForChain(self.chain);
        if (name == null) {
            return;
        }
        cir.setReturnValue(Component.literal(
                MoneyDisplay.format(name, value.getCoreValue())));
    }
}
