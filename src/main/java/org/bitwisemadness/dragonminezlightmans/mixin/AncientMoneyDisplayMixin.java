package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.common.money.ancient_money.AncientMoneyValue;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.bitwisemadness.dragonminezlightmans.display.MoneyDisplay;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Antique money totals render as the Antique name (issues #2 and #13):
 * LC's ancient coins are the third Zeni ladder, but they are not a chain -
 * their total formats through {@code AncientMoneyValue.getText}, the one
 * place the {@code lightmanscurrency.money.ancient_coins.*} text entry is
 * composed. With the {@code antiqueNaming} flag on (issue #16) the entry
 * is replaced by the grouped core
 * value and the Antique name; empty values pass through untouched, and
 * with that flag off the whole method falls to Lightman's stock
 * composition.
 *
 * <p>{@code remap = false}: {@code getText} is Lightman's own method,
 * absent from the MC mappings; the MutableComponent descriptor keeps its
 * name in production.</p>
 */
@Mixin(AncientMoneyValue.class)
public abstract class AncientMoneyDisplayMixin {

    @Inject(method = "getText(Lnet/minecraft/network/chat/MutableComponent;)"
            + "Lnet/minecraft/network/chat/MutableComponent;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void dragonminezLightmans$formatAntique(MutableComponent original,
            CallbackInfoReturnable<MutableComponent> cir) {
        if (!ZeniNamingState.enabledFor("antique")) {
            return;
        }
        AncientMoneyValue self = (AncientMoneyValue) (Object) this;
        if (self.isEmpty()) {
            return;
        }
        cir.setReturnValue(Component.literal(
                MoneyDisplay.format(MoneyDisplay.ANTIQUE, self.getCoreValue())));
    }
}
