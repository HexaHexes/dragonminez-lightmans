package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.init.entities.demon.DemonVillagersEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Demon World merchants pay in coins (issue #1): the Resident and the
 * TimePatroller each declare their own {@code updateTrades} (the trade
 * build hook - bug trades and boss maps flow through them), so one mixin
 * targets both declarations (docs/mixin-rules.md rule 5). The offers list
 * is converted on the way out; an entity whose build early-returned has an
 * empty list and is a no-op.
 *
 * <p>The dimension comes from the entity itself. Reaching the inherited
 * offers list uses a plain bytecode cast and call - never {@code @Shadow},
 * which rule 1 forbids for members inherited from a Minecraft class.</p>
 */
@Mixin({DemonVillagersEntity.Resident.class, DemonVillagersEntity.TimePatroller.class})
public abstract class DemonTradeMixin {

    @Inject(method = "updateTrades()V", at = @At("RETURN"))
    private void dragonminezLightmans$convertOffers(CallbackInfo ci) {
        AbstractVillager self = (AbstractVillager) (Object) this;
        MerchantOffers offers = self.getOffers();
        if (offers == null || offers.isEmpty()) {
            return;
        }
        CoinMap.convertAll(offers, self.level().dimension());
    }
}
