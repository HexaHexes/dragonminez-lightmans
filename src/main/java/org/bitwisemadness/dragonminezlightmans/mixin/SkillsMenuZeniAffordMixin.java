package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.client.gui.character.SkillsMenuScreen;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The skills menu's TP affordability reads become wallet-Zeni reads in
 * zeni mode (issue #80): every stock check compares training points
 * against a TP cost, so returning the wallet's Zeni divided by the
 * rate answers those same comparisons with the currency the server
 * will actually charge. The upgrade button, the forms tree and the
 * click gate therefore grey exactly when the wallet cannot pay the
 * Zeni price - a zeni-rich, TP-poor player (TP funds stat points) can
 * still buy, and an empty wallet denies like stock TP zero. tp mode
 * passes the real training points through. material mode (issue #82)
 * reads "enough" everywhere: forms are free, and the server enforces
 * the datapack row on the click the gate lets through.
 *
 * <p>Client array: the screen never loads on a dedicated server. The
 * {@code mouseClicked} selector is a vanilla override, so its redirect
 * keeps remapping on (default) for the SRG refmap; the DMZ-only
 * selectors set {@code remap = false} in the house style.</p>
 */
@Mixin(SkillsMenuScreen.class)
public final class SkillsMenuZeniAffordMixin {

    private SkillsMenuZeniAffordMixin() {
    }

    @Redirect(method = {"initUpgradeButton", "renderFormsTree"},
            remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$tpUnits(Resources resources) {
        return zeni$unitsOrStock(resources);
    }

    @Redirect(method = "mouseClicked", at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$clickGate(Resources resources) {
        return zeni$unitsOrStock(resources);
    }

    /**
     * The shared afford read: stock TP in tp mode, wallet Zeni in TP
     * units in zeni mode, always enough in material mode, and a deny
     * when there is no local player.
     *
     * @param resources the buyer's stock resources
     * @return what the stock comparison should see
     */
    private static double zeni$unitsOrStock(Resources resources) {
        if (ZeniPayment.materialMode()) {
            return Double.MAX_VALUE;
        }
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
