package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.TournamentDefinition;
import com.dragonminez.server.world.tournament.Tournament;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.display.MoneyDisplay;
import org.bitwisemadness.dragonminezlightmans.economy.CurrencyMatrix;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The tournament purse payout (issue #18): DragonMineZ's {@code crown}
 * resolves the champion and definition, runs its own training-point,
 * alignment and command rewards, and this tail injection hands the
 * champion the configured purse - the explicit {@code id=amount} entry
 * when the tournament is known, difficulty stars x per-star otherwise -
 * as decomposed coin stacks of the venue's ladder (the level the crown
 * runs in decides Dokuro/Pol/Zeni through the same matrix as trades and
 * drops), plus a gold prize message.
 *
 * <p>{@code remap = false} throughout: {@code crown} and the ConfigManager
 * / tournament calls are DragonMineZ's own names, and the production jar
 * keeps {@code net.minecraft.*} class names in descriptors, so the same
 * strings match in the dev and reobfuscated jars without a refmap - the
 * same contract as {@code LootDropMixin}. Both crown paths (bracket and
 * gauntlet) funnel through this method, so one injection covers both.</p>
 */
@Mixin(Tournament.Manager.class)
public abstract class TournamentPurseMixin {

    @Inject(method = "crown(Lnet/minecraft/server/level/ServerLevel;"
            + "Lcom/dragonminez/server/world/tournament/Tournament$Progress;"
            + "Lcom/dragonminez/server/world/tournament/Tournament$Run;"
            + "Ljava/util/UUID;)V",
            at = @At("RETURN"), remap = false)
    private static void dragonminezLightmans$payPrize(ServerLevel level,
            Tournament.Progress progress, Tournament.Run run, UUID champion,
            CallbackInfo ci) {
        if (level == null || run == null || champion == null) {
            return;
        }
        String id = run.getTournamentId();
        TournamentDefinition definition = ConfigManager.getTournament(id);
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(champion);
        if (definition == null || player == null) {
            return;
        }
        long amount = TournamentPurse.amountFor(
                TournamentPurse.parse(ServerConfig.tournamentPurses()),
                ServerConfig.tournamentPursePerStar(), id,
                definition.difficultyStarsOr(0));
        if (amount <= 0L) {
            return;
        }
        TournamentPurse.pay(player, amount, level.dimension());
        String chain = CurrencyMatrix.chainFor(level.dimension().location().toString(),
                ServerConfig.dokuroEnabled(), ServerConfig.polEnabled(),
                ServerConfig.zeniDrops());
        String name = MoneyDisplay.nameForChain(chain);
        if (name != null) {
            player.sendSystemMessage(Component
                    .translatable("dragonminez_lightmans.tournament.prize",
                            MoneyDisplay.format(name, amount))
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
