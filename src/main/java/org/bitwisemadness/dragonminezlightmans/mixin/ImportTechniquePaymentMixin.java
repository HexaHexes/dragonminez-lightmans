package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.network.C2S.ImportTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Importing a technique charges Zeni instead of TP when the server
 * config mode says so (issue #80; owner rulings: global mode, shipped
 * default zeni, 10 Zeni per TP, wallet coins only).
 *
 * <p>The packet's stock flow: {@code lambda$handle$0} is static and
 * receives the already-computed cost as its {@code int} parameter, so
 * HEAD captures both the buyer and that cost; the balance check then
 * answers with the stock {@code NOT_ENOUGH_TP} result packet when
 * training points fall short, and {@code removeTrainingPoints} charges
 * before the grant. In zeni mode the balance check becomes a wallet
 * simulation and the charge the wallet extraction; in tp mode both
 * redirects call the original through. The fusion and 256-technique
 * capacity gates stay untouched.</p>
 *
 * <p>Static target, static state: the lambda has no instance to hang
 * fields on, and packet handling runs on the server thread, so the two
 * static fields are written and read only there.</p>
 */
@Mixin(value = ImportTechniqueC2S.class, remap = false)
public abstract class ImportTechniquePaymentMixin {

    /** The buyer, captured at HEAD - the redirects need who pays. */
    private static ServerPlayer zeni$player;

    /** The stock TP cost the packet was invoked with. */
    private static int zeni$cost;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"))
    private static void zeni$capture(ServerPlayer player, int cost,
                                     KiAttackData technique, StatsData data,
                                     CallbackInfo ci) {
        zeni$player = player;
        zeni$cost = cost;
    }

    // The stock balance check becomes a wallet simulation in zeni mode.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private static double zeni$balance(Resources resources) {
        if (!ZeniPayment.zeniMode()) {
            return resources.getTrainingPointsExact();
        }
        long price = ZeniPayment.price(zeni$cost);
        if (price <= 0 || ZeniPayment.canAfford(zeni$player, price)) {
            return Double.MAX_VALUE;
        }
        return -1.0D;
    }

    // The stock charge becomes the wallet charge; tp mode spends
    // training points exactly as DMZ wrote it.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "removeTrainingPoints(F)V"))
    private static void zeni$charge(Resources resources, float cost) {
        if (!ZeniPayment.zeniMode()) {
            resources.removeTrainingPoints(cost);
            return;
        }
        ZeniPayment.charge(zeni$player, ZeniPayment.price(zeni$cost));
    }
}
