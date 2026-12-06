package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.MoneyWishes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The money-wish merge point (issue #19): DragonMineZ's
 * {@code WishManager.loadWishes} seeds from its packs, lets the world's own
 * config files replace each dragon's list, and stores the result - this
 * tail injection merges this mod's shipped money wishes into that final map
 * before the server accepts players, so the login-time wish sync carries
 * them and the reload command's re-reads stay idempotent (the merge appends
 * by wish name only).
 *
 * <p>{@code remap = false} with a full descriptor, the same contract as
 * {@code TournamentPurseMixin}: {@code loadWishes} is DragonMineZ's own
 * method, the descriptor's {@code net.minecraft.*} class name is unchanged
 * in the production jar, and {@code @At("TAIL")} names no member at all.
 * Every failure path is swallowed to a log line - a money wish is an
 * addition, never a reason for the boot to fail.</p>
 */
@Mixin(WishManager.class)
public abstract class WishMergeMixin {

    @Inject(method = "loadWishes(Lnet/minecraft/server/MinecraftServer;)V",
            at = @At("TAIL"), remap = false)
    private static void dragonminezLightmans$appendMoneyWishes(MinecraftServer server,
            CallbackInfo ci) {
        try {
            if (server == null || !ServerConfig.moneyWishesEnabled()) {
                return;
            }
            Map<String, List<Wish>> current = DragonWishRegistry.getServerWishes();
            Map<String, List<Wish>> merged = MoneyWishes.merge(
                    current, server.getResourceManager(),
                    ServerConfig.zeniDrops());
            if (merged != current) {
                DragonWishRegistry.setServerWishes(merged);
                long changed = merged.entrySet().stream()
                        .filter(entry -> current.get(entry.getKey()) != entry.getValue())
                        .count();
                DragonMineZLightmans.LOGGER.info(
                        "Merged the money wishes into {} dragon wish list(s)",
                        changed);
            }
        } catch (RuntimeException exception) {
            DragonMineZLightmans.LOGGER.warn(
                    "Could not merge the money wishes: {}",
                    exception.toString());
        }
    }
}
