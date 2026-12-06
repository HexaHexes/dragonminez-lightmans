package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.coins.display.builtin.CoinDisplay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import org.bitwisemadness.dragonminezlightmans.display.RenameTable;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coin description worth lines read their plural names with the pack's
 * naming (issue #22): {@code CoinRenameMixin} fixes the item name, but
 * Lightman's worth lines compose their plural separately through
 * {@code CoinDisplay$ItemData.getPlural} - whose stock path falls to a
 * generic-plural entry built from the coin's hover name, so the line
 * next to a renamed item still reads "... copper coins". This head
 * injection returns this mod's plural key instead, gated exactly like the
 * item name: a null rename key, or the chain's naming flag off, falls
 * through to Lightman's stock composition untouched.
 *
 * <p>Client array only - worth lines render client-side (the same rule
 * as {@code CoinRenameMixin}). {@code remap = false}: {@code getPlural}
 * and the {@code coin} field are Lightman's own names, both declared on
 * the target, so the same strings match in the dev and reobfuscated jars
 * without the refmap - the contract of {@code AncientMoneyDisplayMixin}.
 * The only MC call in the handler body ({@code Component.translatable})
 * is a static the annotation processor refmaps as usual.</p>
 */
@Mixin(CoinDisplay.ItemData.class)
public abstract class CoinPluralMixin {

    @Shadow
    private Item coin;

    @Inject(method = "getPlural", at = @At("HEAD"), cancellable = true,
            remap = false)
    private void dragonminezLightmans$renamePlural(
            CallbackInfoReturnable<Component> cir) {
        String stockId = coin.getDescriptionId();
        String renameKey = RenameTable.keyFor(stockId);
        if (renameKey == null) {
            return;
        }
        if (!ZeniNamingState.enabledFor(RenameTable.chainFor(stockId))) {
            return;
        }
        cir.setReturnValue(Component.translatable(renameKey + ".plural"));
    }
}
