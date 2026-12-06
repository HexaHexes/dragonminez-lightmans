package org.bitwisemadness.dragonminezlightmans.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;

/**
 * Owns the mod's play-phase {@link SimpleChannel} and the two login
 * messages it carries (issues #2, #16 and #18): the per-chain naming
 * flags and the tournament purse table. Follows the quick-loot pattern:
 * Forge has no payload-handler event on this line, so the channel is
 * created and its clientbound messages registered from the mod
 * constructor, and the channel is optional in both directions
 * ({@code acceptMissingOr}) so a client without this mod still connects -
 * it just never receives the data and renders Lightman's stock display.
 *
 * <p>Both payloads are sent once per login, on the server thread; a
 * client cannot supply or alter them. The protocol version moved to "3"
 * when issue #18 added the purse message: an older client registered no
 * handler for it, so the version bump fails the handshake cleanly instead
 * of erroring mid-join.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID)
public final class ZeniNamingChannel {

    /** Wire protocol version; bump only for a breaking payload change. */
    private static final String PROTOCOL = "3";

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

    /** Registers the clientbound payloads. Called from the mod constructor. */
    public static void register() {
        CHANNEL.messageBuilder(ZeniNamingPayload.class, 0)
                .encoder(ZeniNamingPayload::encode)
                .decoder(ZeniNamingPayload::decode)
                // consumerMainThread enqueues onto the client thread; the
                // body only ever runs there.
                .consumerMainThread((payload, context) -> payload.apply())
                .add();
        CHANNEL.messageBuilder(TournamentPursePayload.class, 1)
                .encoder(TournamentPursePayload::encode)
                .decoder(TournamentPursePayload::decode)
                .consumerMainThread((payload, context) -> payload.apply())
                .add();
    }

    /** Sends the server's current flags and purse table as players join. */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ZeniNamingPayload(ZeniNamingState.flags()));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new TournamentPursePayload(
                            TournamentPurse.parse(ServerConfig.tournamentPurses()),
                            ServerConfig.tournamentPursePerStar(),
                            ServerConfig.dokuroEnabled(), ServerConfig.polEnabled()));
        }
    }
}
