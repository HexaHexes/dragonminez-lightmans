package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.client.gui.MastersSkillsScreen;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The master shop's purchase button reads wallet-Zeni instead of TP in
 * zeni mode (issue #80): {@code initPurchaseButton} decides the
 * button's active state from {@code training points >= cost}, and the
 * same number divided by the rate answers that comparison with what
 * the wallet can actually pay - so a zeni-rich, TP-poor buyer gets a
 * live button and an empty wallet gets a grey one. tp mode passes the
 * real training points through.
 *
 * <p>Client array: the screen never loads on a dedicated server. The
 * nearby-master and form-lock gates behind this button are server
 * logic and stay stock either way.</p>
 */
@Mixin(MastersSkillsScreen.class)
public final class MastersSkillsZeniAffordMixin {

    private MastersSkillsZeniAffordMixin() {
    }

    @Redirect(method = "initPurchaseButton", remap = false, at = @At(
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
