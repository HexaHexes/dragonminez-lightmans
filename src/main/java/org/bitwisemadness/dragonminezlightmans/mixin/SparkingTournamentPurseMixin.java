package org.bitwisemadness.dragonminezlightmans.mixin;

import com.yami.dmzsparking.tournament.TournamentFormat;
import com.yami.dmzsparking.tournament.TournamentParticipant;
import com.yami.dmzsparking.tournament.TournamentService;
import com.yami.dmzsparking.tournament.TournamentState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sparking's own tournaments pay too (issue #18): DMZ Sparking runs two
 * tournament systems that never touch DragonMineZ's {@code crown} -
 * {@code TENKAICHI} and {@code TOURNAMENT_OF_POWER}, keyed by
 * {@code TournamentState.kind()} and resolved from the same
 * {@code tournamentPurses} config (their explicit defaults matter: the
 * star fallback does not apply, these systems carry no difficulty stars).
 *
 * <p>The payout mirrors the DMZ path: at {@code finish} RETURN the
 * champion is recomputed from the state's public accessors (the local is
 * gone by then, but {@code format().champion()} and {@code bySlot} are
 * stable), only human entrants are paid (CPU fighters have no player
 * id), and the purse goes to {@code state.arenaLevel()} - the venue the
 * bracket fought in, so the ladder follows the arena.</p>
 *
 * <p>{@code remap = false} throughout: the tournament calls are
 * Sparking's own names and the production jar keeps
 * {@code net.minecraft.*} class names in descriptors. The full
 * tournament lifecycle is a manual test plan (same stance as
 * {@code SparkingTradeMixin}); the mixin applies at class load, where
 * {@code required = true} fails loudly.</p>
 */
@Mixin(TournamentService.class)
public abstract class SparkingTournamentPurseMixin {

    @Inject(method = "finish(Lcom/yami/dmzsparking/tournament/TournamentState;"
            + "Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At("RETURN"), remap = false)
    private static void dragonminezLightmans$payKindPrize(TournamentState state,
            ServerLevel level, CallbackInfo ci) {
        if (state == null || level == null || state.kind() == null) {
            return;
        }
        TournamentFormat format = state.format();
        if (format == null || format.champion() < 0) {
            return;
        }
        TournamentParticipant champion = state.bySlot(format.champion());
        if (champion == null || !champion.isPlayer() || champion.playerId() == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList()
                .getPlayer(champion.playerId());
        if (player == null) {
            return;
        }
        long amount = TournamentPurse.amountFor(
                TournamentPurse.parse(ServerConfig.tournamentPurses()),
                ServerConfig.tournamentPursePerStar(), state.kind().name(), 0);
        if (amount <= 0L) {
            return;
        }
        TournamentPurse.pay(player, amount, state.arenaLevel());
        TournamentPurse.announce(player, amount, state.arenaLevel());
    }
}
