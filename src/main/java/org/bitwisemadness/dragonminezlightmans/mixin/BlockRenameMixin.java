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
 * Lightman's storage forms read as the pack's wording (issue #39,
 * workstream 4): the coinpile and block-of-coins items take this mod's
 * "Block of Copper Zeni" / "Copper Zeni Pile" names while the
 * {@code zeniNaming} switch is on. This is the blocks-only rename path
 * the issue sanctions - a cross-mod lang override is not deterministic in
 * the pack's load order, so the visible base name resolves by id through
 * {@link RenameTable} instead of by pack priority. {@code Item.getName}
 * is the tail every hover, tooltip and placed name flows through, so one
 * gated hook covers them all; anything the table does not list - every
 * Lightman coin, per the ruling that his coins read stock - keeps its
 * stock name.
 *
 * <p>Client array only - names resolve client-side. Vanilla target, so
 * the refmap carries {@code getName} and {@code getDescriptionId} to SRG
 * for production.</p>
 */
@Mixin(Item.class)
public abstract class BlockRenameMixin {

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
