package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The technique creator's affordability gate reads wallet-Zeni instead
 * of TP in zeni mode (issue #80): {@code canAfford} compares
 * {@code availableTrainingPoints()} against the draft's TP cost, and
 * that helper's single stock read - the only caller is the afford gate
 * - becomes the wallet's Zeni in TP units, so the create button greys
 * exactly when the wallet cannot pay the Zeni price. tp mode passes
 * the real training points through.
 *
 * <p>material mode (issue #82) also passes the real training points
 * through: cultivation's kept {@code canAfford} injection owns this
 * draft's decision once its price sync arrives (in every mode - the
 * composition note on #82), and before it the stock check stands, so
 * this redirect never second-guesses either.</p>
 *
 * <p>Client array: the class never loads on a dedicated server.</p>
 */
@Mixin(TechniqueDraft.class)
public final class TechniqueDraftZeniAffordMixin {

    private TechniqueDraftZeniAffordMixin() {
    }

    @Redirect(method = "availableTrainingPoints", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$tpUnits(Resources resources) {
        if (!ZeniPayment.zeniMode()) {
            return resources.getTrainingPointsExact();
        }
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return -1.0D;
        }
        return ZeniPayment.walletInTpUnits(player);
    }
}
