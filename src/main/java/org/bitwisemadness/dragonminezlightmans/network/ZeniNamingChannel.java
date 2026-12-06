package org.bitwisemadness.dragonminezlightmans.network;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;

/**
 * Owns the mod's play-phase {@link SimpleChannel} and the one login message
 * it carries (issues #2 and #16). Follows the quick-loot pattern: Forge has
 * no payload-handler event on this line, so the channel is created and its
 * clientbound message registered from the mod constructor, and the channel
 * is optional in both directions ({@code acceptMissingOr}) so a client
 * without this mod still connects - it just never receives the flags and
 * renders Lightman's stock coin names.
 *
 * <p>The flags are sent once per login, on the server thread, carrying the
 * server's six current naming values as a bitmask; a client cannot supply
 * or alter them. The protocol version moved from "1" to "2" when issue #16
 * widened the payload from one boolean to the bitmask - a change older and
 * newer ends could not understand, which is exactly what the version is
 * for.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID)
public final class ZeniNamingChannel {

    /** Wire protocol version; bump only for a breaking payload change. */
    private static final String PROTOCOL = "2";

    /**
     * The channel, created on first use - which is the mod constructor on
     * both physical sides, never later than the handshake that advertises
     * it.
     */
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(DragonMineZLightmans.MOD_ID, "zeni_naming"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL::equals))
            .simpleChannel();

    private ZeniNamingChannel() {
    }

    /** Registers the clientbound payload. Called from the mod constructor. */
    public static void register() {
        CHANNEL.messageBuilder(ZeniNamingPayload.class, 0)
                .encoder(ZeniNamingPayload::encode)
                .decoder(ZeniNamingPayload::decode)
                // consumerMainThread enqueues onto the client thread; the
                // body only ever runs there.
                .consumerMainThread(ZeniNamingChannel::handle)
                .add();
    }

    /** Applies the flags on the client thread; the context is unused. */
    private static void handle(ZeniNamingPayload payload,
            Supplier<NetworkEvent.Context> context) {
        payload.apply();
    }

    /** Sends the server's current flags to each player as they join. */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ZeniNamingPayload(ZeniNamingState.flags()));
        }
    }
}
