package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.common.config.RaceCharacterConfig;
import com.dragonminez.common.network.C2S.UpdateSkillC2S;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.server.level.ServerPlayer;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skill, form and technique-skill purchases charge Zeni instead of TP
 * when the server config mode says so (issue #80; owner rulings: global
 * mode, shipped default zeni, 10 Zeni per TP, wallet coins only).
 *
 * <p>The packet's stock flow in {@code lambda$handle$0}: compute the TP
 * cost ({@code computeTpCost} for skills, the race's form table for a
 * form PURCHASE), refuse {@code -1} (quest-locked), refuse when
 * training points run short, then {@code removeTrainingPoints} and
 * grant. Every stock gate before the price - form lock, nearby-master
 * offer, race allowlist, max level, the potentialunlock cap - runs
 * untouched; only the currency changes. In {@code tp} mode every
 * redirect calls the original through, so stock behaviour stays DMZ's
 * own.</p>
 *
 * <p>The wallet charge sits at {@code removeTrainingPoints}, not at the
 * balance check, because the UPGRADE path can still refuse after
 * passing the balance check (the potentialunlock level-10 cap):
 * charging earlier would take money for a refused purchase. Nothing
 * touches the wallet between the two points - one server thread - so
 * the balance check's simulation makes the later charge exact.</p>
 */
@Mixin(value = UpdateSkillC2S.class, remap = false)
public abstract class ZeniSkillPaymentMixin {

    /** The buyer, captured at HEAD - the redirects need who pays. */
    private ServerPlayer zeni$player;

    /** The stock TP cost captured before the balance check. */
    private int zeni$pendingCost;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"))
    private void zeni$captureBuyer(ServerPlayer player, StatsData data,
                                   CallbackInfo ci) {
        this.zeni$player = player;
        this.zeni$pendingCost = 0;
    }

    // Skills price through computeTpCost (UPGRADE and a non-form
    // PURCHASE): capture the stock cost - the -1 sentinel included -
    // and let the stock computation stand.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/network/C2S/UpdateSkillC2S;"
                    + "computeTpCost(Lcom/dragonminez/common/stats/StatsData;"
                    + "Ljava/lang/String;I)I"))
    private int zeni$captureSkillCost(StatsData data, String skillName,
                                      int level) {
        int cost =
                UpdateSkillC2SInvoker.zeni$computeTpCost(data, skillName, level);
        this.zeni$pendingCost = cost;
        return cost;
    }

    // A form PURCHASE reads the race's table directly - the one cost
    // path computeTpCost never sees. Capture prices[0]; the stock code
    // re-derives its own -1 for null/empty rows.
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/config/RaceCharacterConfig;"
                    + "getFormSkillTpCosts(Ljava/lang/String;)"
                    + "[Ljava/lang/Integer;"))
    private Integer[] zeni$captureFormCost(RaceCharacterConfig config,
                                           String skillName) {
        Integer[] costs = config.getFormSkillTpCosts(skillName);
        this.zeni$pendingCost = costs != null && costs.length > 0
                && costs[0] != null ? costs[0] : -1;
        return costs;
    }

    // The stock balance check becomes a wallet simulation in zeni mode:
    // "enough training points" reads as "the wallet covers the price".
    @Redirect(method = "lambda$handle$0", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$balance(Resources resources) {
        if (!ZeniPayment.zeniMode()) {
            return resources.getTrainingPointsExact();
        }
        if (this.zeni$pendingCost < 0) {
            // Defensive: -1 is refused by the stock sentinel check
            // before this point, so a stale capture must never read as
            // "enough".
            return -1.0D;
        }
        long price = ZeniPayment.price(this.zeni$pendingCost);
        if (price <= 0 || ZeniPayment.canAfford(this.zeni$player, price)) {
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
    private void zeni$charge(Resources resources, float cost) {
        if (!ZeniPayment.zeniMode()) {
            resources.removeTrainingPoints(cost);
            return;
        }
        ZeniPayment.charge(this.zeni$player,
                ZeniPayment.price(this.zeni$pendingCost));
    }
}
