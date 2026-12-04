package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.init.entities.namek.NamekTraderEntity;
import com.dragonminez.common.init.entities.namek.NamekVillagerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.MerchantOffers;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Namek villager trades pay in coins (issue #1). Every Namek trader builds
 * its offers through {@code NamekVillagerEntity.getOffers} - the lazy entry
 * that runs {@code updateTrades} on first access - and the trader subclass
 * overrides that method, so the mixin targets both declarations (docs/
 * mixin-rules.md rule 5: inject only into methods the target declares).
 * Converting at the return covers freshly built offers and offers loaded
 * from old saves alike; the walk is idempotent, so repeated reads of the
 * same list cost one pass over already-converted coins.
 *
 * <p>The dimension comes from the entity itself ({@code this}), which is
 * the level-having site the issue allows for the no-context
 * {@code CustomTrade.createOffer()} deeper in the stack.</p>
 */
@Mixin({NamekVillagerEntity.class, NamekTraderEntity.class})
public abstract class NamekTradeMixin {

    @Inject(method = "getOffers()Lnet/minecraft/world/item/trading/MerchantOffers;",
            at = @At("RETURN"))
    private void dragonminezLightmans$convertOffers(CallbackInfoReturnable<MerchantOffers> cir) {
        MerchantOffers offers = cir.getReturnValue();
        if (offers == null || offers.isEmpty()) {
            return;
        }
        // Cast through Object to Entity: resolving level() on the Namek type
        // itself would make javac complete geckolib's GeoEntity, which is not
        // on this source set's compile classpath (gametest runtime only).
        Entity self = (Entity) (Object) this;
        CoinMap.convertAll(offers, self.level().dimension());
    }
}
