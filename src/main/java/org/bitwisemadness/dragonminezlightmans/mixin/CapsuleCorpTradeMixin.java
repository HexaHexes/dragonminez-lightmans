package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.init.CapsuleCorpMapTrade;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.MerchantOffer;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Capsule Corp map trades pay in coins (issue #1): the map price is built
 * in {@code CapsuleCorpMapTrade.getOffer(Entity, RandomSource)} through the
 * 6-arg {@link MerchantOffer} constructor, and the trader entity handed to
 * that method is the level-having site - its dimension picks the ladder
 * (Capsule Corp sits in the Overworld, so its trades pay Zeni).
 *
 * <p>The offer is converted on the way out; a non-emerald price returns
 * untouched, and the early returns (client level, wrong thread) pass
 * through their null unchanged.</p>
 */
@Mixin(CapsuleCorpMapTrade.class)
public abstract class CapsuleCorpTradeMixin {

    @Inject(method = "getOffer(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/item/trading/MerchantOffer;",
            at = @At("RETURN"), cancellable = true)
    private void dragonminezLightmans$convertOffer(Entity trader, RandomSource random,
            CallbackInfoReturnable<MerchantOffer> cir) {
        MerchantOffer offer = cir.getReturnValue();
        if (offer == null || trader == null) {
            return;
        }
        cir.setReturnValue(CoinMap.convert(offer, trader.level().dimension()));
    }
}
