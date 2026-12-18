package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.network.C2S.CreateTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezlightmans.payment.MaterialPayment;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creating a custom technique charges Zeni instead of TP when the
 * server config mode says so (issue #80; owner rulings: global mode,
 * shipped default zeni, 10 Zeni per TP, wallet coins only).
 *
 * <p>The packet's stock flow in {@code lambda$handle$0}: the cost is
 * {@code max(0, round(technique.getTpCost()))} right after
 * {@code calculateDerivedValues}, the balance check refuses when
 * training points fall short (a silent {@code ProgressionSyncS2C}),
 * and only then does {@code removeTrainingPoints} charge before the
 * grant. In zeni mode the balance check becomes a wallet simulation and
 * the charge becomes the wallet extraction of the same captured cost; in tp
 * mode both redirects call the original through. The stock name,
 * registry-collision, capacity and fusion gates all stay untouched.</p>
 *
 * <p>Material mode (issue #82) prices creation from cultivation's
 * datapack instead: the balance check peeks at both affordances -
 * realm progress on the price's track, then ki or hp, with
 * cultivation's canonical deny messages - and the charge spends them,
 * the same two-point structure as the wallet so nothing can refuse
 * between pay and grant (the bytecode has the pair adjacent).
 * Cultivation's own {@code enabled} switch is captured with the mode:
 * with it off the redirects fall through to stock, exactly as
 * cultivation's own mixin does, and without a compatible cultivation
 * at all the creation is denied fail-closed.</p>
 */
@Mixin(value = CreateTechniqueC2S.class, remap = false)
public abstract class CreateTechniquePaymentMixin {

    /** The draft's technique type key (target-declared, final). */
    @Shadow
    @Final
    private String type;

    /** The buyer, captured at HEAD - the redirects need who pays. */
    private ServerPlayer zeni$player;

    /** The buyer's stats, captured at HEAD - the material price reads ki. */
    private StatsData zeni$stats;

    /** The stock TP cost captured from the technique's derived price. */
    private int zeni$pendingCost;

    /** Whether material payment is in force for this packet. */
    private boolean zeni$material;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"))
    private void zeni$captureBuyer(ServerPlayer player, StatsData data,
                                   CallbackInfo ci) {
        this.zeni$player = player;
        this.zeni$stats = data;
        this.zeni$pendingCost = 0;
        this.zeni$material = ZeniPayment.materialMode()
                && MaterialPayment.available()
                && MaterialPayment.creationEnabled();
    }

    // The stock cost read: capture the value the packet is about to
    // use - max(0, round(tpCost)) - and hand the raw float back so the
    // stock rounding and clamp stand.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/techniques/KiAttackData;"
                    + "getTpCost()F"))
    private float zeni$captureCost(KiAttackData technique) {
        float cost = technique.getTpCost();
        this.zeni$pendingCost = Math.max(0, Math.round(cost));
        return cost;
    }

    // The stock balance check becomes a wallet simulation in zeni mode;
    // material mode peeks at cultivation's price instead (the failed
    // probe denies, disabled cultivation falls back to stock TP).
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$balance(Resources resources) {
        if (this.zeni$material) {
            return MaterialPayment.canPayCreation(
                    this.zeni$player, this.zeni$stats, this.type)
                    ? Double.MAX_VALUE : -1.0D;
        }
        if (ZeniPayment.materialMode()) {
            if (!MaterialPayment.available()) {
                MaterialPayment.denyUnavailable();
                return -1.0D;
            }
            return resources.getTrainingPointsExact();
        }
        if (!ZeniPayment.zeniMode()) {
            return resources.getTrainingPointsExact();
        }
        long price = ZeniPayment.price(this.zeni$pendingCost);
        if (price <= 0 || ZeniPayment.canAfford(this.zeni$player, price)) {
            return Double.MAX_VALUE;
        }
        return -1.0D;
    }

    // The stock charge becomes the wallet charge; tp mode spends
    // training points as DMZ wrote it. Material mode spends
    // cultivation's price here - the balance just approved it.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "removeTrainingPoints(F)V"))
    private void zeni$charge(Resources resources, float cost) {
        if (this.zeni$material) {
            MaterialPayment.payCreation(
                    this.zeni$player, this.zeni$stats, this.type);
            return;
        }
        if (ZeniPayment.materialMode()) {
            if (!MaterialPayment.available()) {
                return;
            }
            resources.removeTrainingPoints(cost);
            return;
        }
        if (!ZeniPayment.zeniMode()) {
            resources.removeTrainingPoints(cost);
            return;
        }
        ZeniPayment.charge(this.zeni$player,
                ZeniPayment.price(this.zeni$pendingCost));
    }
}
