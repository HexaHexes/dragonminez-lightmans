package org.bitwisemadness.dragonminezlightmans.display;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * The client-visible {@code zeniNaming} flag (issue #2). Display and rename
 * formatting run wherever Lightman's Currency renders - including the
 * client, where the SERVER config never loads - so the server's value is
 * mirrored here twice: config events update it on the side that owns the
 * config, and one login payload copies it to the joining client
 * ({@code ZeniNamingChannel}).
 *
 * <p>Defaults to {@code true}, the shipped config default, so the window
 * between join and payload - and a gametest run with no player at all -
 * formats exactly like the server's stock setting.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZeniNamingState {

    private static volatile boolean enabled = true;

    private ZeniNamingState() {
    }

    /** Whether Zeni formatting and renames are on right now. */
    public static boolean enabled() {
        return enabled;
    }

    /**
     * Sets the flag - the config events and the login payload handler call
     * this; gametests flip it directly and restore it in a finally.
     *
     * @param value the server's current {@code zeniNaming}
     */
    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /**
     * Mirrors the server config into the flag whenever it loads or reloads
     * (mod bus - only this mod's configs reach this subscriber).
     *
     * @param event the config load/reload signal
     */
    @SubscribeEvent
    public static void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() == ServerConfig.SPEC) {
            enabled = ServerConfig.zeniNaming();
        }
    }
}
