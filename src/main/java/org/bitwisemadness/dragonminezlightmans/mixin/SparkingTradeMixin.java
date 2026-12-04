package org.bitwisemadness.dragonminezlightmans.mixin;

import com.yami.dmzsparking.living.SaiyanResident;
import com.yami.dmzsparking.living.Trade;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DMZ Sparking's living trades pay in coins (issue #1). {@code Trade.open}
 * is the only trade-building caller of the static, context-free
 * {@code Trade.build}, so the dimension is captured at {@code open}'s head
 * (the resident's level - the level-having site the issue names) and
 * applied to the offer {@code build} just produced, before it is stored: a
 * {@code @ModifyVariable} on the built local rather than a redirect into
 * {@code build}, because the mixin compiles in this mod's package and
 * {@code build} is package-private to DMZ Sparking.
 *
 * <p>The capture is a thread-local because {@code open} is static: the
 * build-site handler has no instance to read. It is set at HEAD, read
 * within the same call, and cleared at RETURN; the other build site
 * ({@code check()}, the self-test) is deliberately not touched, so a stale
 * value can never be read.</p>
 */
@Mixin(Trade.class)
public abstract class SparkingTradeMixin {

    @Unique
    private static final ThreadLocal<ResourceKey<Level>> dragonminezLightmans$dimension =
            new ThreadLocal<>();

    // remap = false: open and build are DMZ Sparking's own names, absent
    // from the MC mappings the refmap is built from - descriptors keep
    // their names either way (SRG only renames members).
    @Inject(method = "open(Lnet/minecraft/server/level/ServerPlayer;"
            + "Lcom/yami/dmzsparking/living/SaiyanResident;)Ljava/lang/String;",
            at = @At("HEAD"), remap = false)
    private static void dragonminezLightmans$captureDimension(ServerPlayer player,
            SaiyanResident resident, CallbackInfoReturnable<String> cir) {
        dragonminezLightmans$dimension.set(resident.level().dimension());
    }

    // The store anchored here is the offer Trade.build just returned -
    // open constructs no other MerchantOffer, so the first (only) typed
    // store is the one to convert before it reaches the menu.
    @ModifyVariable(method = "open(Lnet/minecraft/server/level/ServerPlayer;"
            + "Lcom/yami/dmzsparking/living/SaiyanResident;)Ljava/lang/String;",
            at = @At("STORE"), ordinal = 0, remap = false)
    private static MerchantOffer dragonminezLightmans$convertBuilt(MerchantOffer offer) {
        ResourceKey<Level> dimension = dragonminezLightmans$dimension.get();
        if (offer == null || dimension == null) {
            return offer;
        }
        return CoinMap.convert(offer, dimension);
    }

    @Inject(method = "open(Lnet/minecraft/server/level/ServerPlayer;"
            + "Lcom/yami/dmzsparking/living/SaiyanResident;)Ljava/lang/String;",
            at = @At("RETURN"), remap = false)
    private static void dragonminezLightmans$clearDimension(ServerPlayer player,
            SaiyanResident resident, CallbackInfoReturnable<String> cir) {
        dragonminezLightmans$dimension.remove();
    }
}
