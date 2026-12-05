package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.common.loot.LootManager;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.loot.CoinDropRewrite;
import org.bitwisemadness.dragonminezlightmans.loot.DropCapture;
import org.bitwisemadness.dragonminezlightmans.loot.DropGate;
import org.bitwisemadness.dragonminezlightmans.loot.DropTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The humanoid gate and the currency rewrite (issue #3), on Lightman's
 * single drop funnel: a HEAD injection decides whether a death may pay at
 * all and records the entity, every original return releases it, and one
 * {@code ModifyArg} re-denominates the coin list at the exact call that
 * dumps the roll.
 *
 * <p>{@code remap = false} throughout: {@code onEntityDeath},
 * {@code DropEntityLoot} and {@code dumpContents} are Lightman's own names,
 * absent from every mapping - and the production jar keeps
 * {@code net.minecraft.*} class names in descriptors, so the same strings
 * match in the dev and reobfuscated jars without a refmap. Calls made in
 * the injection bodies are ordinary bytecode and reobfuscate as usual.</p>
 */
@Mixin(LootManager.class)
public abstract class LootDropMixin {

    /**
     * Gate first: with the toggle on, a death outside the humanoid tag
     * never reaches Lightman's drop logic; an eligible death records its
     * entity for the rewrite below. Client deaths return before any config
     * read - a remote client has no server config - and Lightman returns
     * at its own client check anyway, so nothing is lost by skipping it.
     */
    @Inject(method = "onEntityDeath(Lnet/minecraftforge/event/entity/living/LivingDeathEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void gateCoinDrops(LivingDeathEvent event, CallbackInfo ci) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (!DropGate.allows(ServerConfig.humanoidDropsOnly(),
                DropTags.isHumanoid(entity))) {
            ci.cancel();
            return;
        }
        DropCapture.set(entity);
    }

    /**
     * Every original return path releases the capture. The cancelled path
     * returns from inside the gate above without setting it, so this never
     * clears a value it did not set.
     */
    @Inject(method = "onEntityDeath(Lnet/minecraftforge/event/entity/living/LivingDeathEvent;)V",
            at = @At("RETURN"), remap = false)
    private static void releaseCapture(CallbackInfo ci) {
        DropCapture.clear();
    }

    /**
     * The rewrite: Lightman's rolled coins are the list argument of its one
     * {@code dumpContents} call, so re-denominating that argument sees
     * exactly what the roll produced - no re-rolling, worth preserved.
     */
    @ModifyArg(method = "DropEntityLoot(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/player/Player;Lio/github/lightman314/lightmanscurrency/common/loot/tiers/EntityPoolLevel;Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At(value = "INVOKE",
                    target = "Lio/github/lightman314/lightmanscurrency/util/InventoryUtil;dumpContents(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/List;)V"),
            index = 2, remap = false)
    private static List<ItemStack> rewriteCoinDrops(List<ItemStack> drops) {
        return CoinDropRewrite.rewrite(drops, DropCapture.get());
    }
}
