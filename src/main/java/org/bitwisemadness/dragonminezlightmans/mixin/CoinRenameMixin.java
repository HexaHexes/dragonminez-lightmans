package org.bitwisemadness.dragonminezlightmans.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.bitwisemadness.dragonminezlightmans.display.RenameTable;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coin items read as the pack's currencies while their chain's naming
 * flag is on (issues #2 and #16): {@code Item.getName} is the tail every
 * hover name flows through - inventory, tooltips, trade slots and drops -
 * so one gated hook
 * covers all of them. The stock id comes from
 * {@code Item.getDescriptionId(stack)}, which already resolves the antique
 * ladder's per-type ids (nine netherite sub-variants collapse to one), and
 * {@link RenameTable} decides the rest: anything unlisted, and everything
 * whose chain flag is off, falls through to Lightman's stock name.
 *
 * <p>Client array only - item names resolve client-side. A client without
 * this mod never runs the hook and shows stock names while totals stay
 * correct (server-authored text); the pack ships the mod to everyone.
 * Vanilla target, so the refmap carries {@code getName} and
 * {@code getDescriptionId} to SRG for production.</p>
 */
@Mixin(Item.class)
public abstract class CoinRenameMixin {

    @Inject(method = "getName(Lnet/minecraft/world/item/ItemStack;)"
            + "Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true)
    private void dragonminezLightmans$rename(ItemStack stack,
            CallbackInfoReturnable<Component> cir) {
        String stockId = stack.getItem().getDescriptionId(stack);
        String renameKey = RenameTable.keyFor(stockId);
        if (renameKey == null) {
            return;
        }
        if (!ZeniNamingState.enabledFor(RenameTable.chainFor(stockId))) {
            return;
        }
        cir.setReturnValue(Component.translatable(renameKey));
    }
}
