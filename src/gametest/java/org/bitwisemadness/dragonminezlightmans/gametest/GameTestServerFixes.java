package org.bitwisemadness.dragonminezlightmans.gametest;

import java.io.File;
import java.lang.reflect.Field;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.players.GameProfileCache;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * GameTestServer environment fixes. This class lives only in the gametest
 * source set (the jar packages main alone) but registers like any other
 * subscriber, because the dev runs join both source sets into the mod.
 *
 * <p>Vanilla's {@code GameTestServer} boots with {@code NO_SERVICES} - a
 * {@link Services} whose profile cache is {@code null} by design, since a
 * headless test run never resolves game profiles. Staged mods (DragonMine Z
 * and Lightman's Currency name lookups among them) may dereference
 * {@code server.getProfileCache()} unconditionally, so this handler runs at
 * {@link EventPriority#HIGHEST} and swaps in a real, empty profile cache.
 * {@code GameProfileCache.get(UUID)} is a pure map lookup (miss yields an
 * empty {@code Optional}), so the still-null profile repository underneath is
 * never touched.</p>
 *
 * <p>When this mod gains a server config (issue #2), add a
 * {@code ServerStartedEvent} handler here that removes the config file's
 * night-config watch (paths under {@code ./world/serverconfig/}): every config
 * {@code set()} autosaves and the watcher reloads on its own thread, a reload
 * can revert a value a test just flipped, and removing the watch makes memory
 * the single writer for the run (the lost-update storm documented in
 * neoforge-mod-template#116). Production keeps live reload because this class
 * ships only in the gametest source set.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID)
public final class GameTestServerFixes {

    private GameTestServerFixes() {
    }

    /** Gives a profile-cache-less GameTestServer the cache staged mods assume. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        if (server.getProfileCache() != null) {
            return;
        }
        try {
            Field services = MinecraftServer.class.getDeclaredField("services");
            services.setAccessible(true);
            Services current = (Services) services.get(server);
            services.set(server, new Services(
                    current.sessionService(),
                    current.servicesKeySet(),
                    current.profileRepository(),
                    new GameProfileCache(current.profileRepository(), new File("usercache.json"))));
        } catch (ReflectiveOperationException reflectionFailure) {
            throw new IllegalStateException(
                    "GameTest profile-cache setup failed - staged mods assume a real server",
                    reflectionFailure);
        }
    }
}
