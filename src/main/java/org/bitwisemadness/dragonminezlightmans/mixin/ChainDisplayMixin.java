package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.value.builtin.CoinValue;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezlightmans.display.MoneyDisplay;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chain money totals render as Zeni (issue #2): every formatted chain value
 * funnels through {@code ChainData.formatValue} - {@code CoinValue.getText}
 * is the only caller - so this one injection covers wallets, terminals,
 * trade prices and every other LC total, per chain id.
 *
 * <p>The recorded fallback became the implementation: Lightman's display
 * data lives behind final fields on an already-loaded {@link ChainData},
 * so the API cannot swap a stock chain's display in place, while this hook
 * replaces only the return value - with the chain's flag off (issue #16
 * gives every chain its own) it returns nothing
 * and Lightman's stock formatting runs untouched, byte for byte. The
 * name lookup returns null for chains this mod does not format (unknown
 * or event-only chains), which is the deliberate no-op.</p>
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
