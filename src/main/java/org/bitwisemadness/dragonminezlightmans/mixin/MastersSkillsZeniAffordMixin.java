package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.client.gui.MastersSkillsScreen;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.bitwisemadness.dragonminezlightmans.payment.MaterialPayment;
import org.bitwisemadness.dragonminezlightmans.payment.ZeniPayment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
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
 * <p>Material mode (issue #82) answers the same comparison with the
 * synced teaching row against the real inventory - a live button
 * exactly when the buyer holds the items - forms pass free, a
 * pre-synced row reads affordable (the server enforces), and a failed
 * probe greys every non-form buy. The {@code "%d TPS"} cost lines
 * become the material price line too, replacing cultivation's own
 * display redirect, which yields this screen while this mod ships
 * (cultivation#67): without it the screen would show TP for an item
 * charge. tp mode keeps the stock line.</p>
 *
 * <p>Client array: the screen never loads on a dedicated server. The
 * nearby-master and form-lock gates behind this button are server
 * logic and stay stock either way.</p>
 */
@Mixin(value = MastersSkillsScreen.class, remap = false)
public final class MastersSkillsZeniAffordMixin {

    /** The skill the details pane and the buy button are showing. */
    @Shadow
    private String selectedSkill;

    private MastersSkillsZeniAffordMixin() {
    }

    @Redirect(method = "initPurchaseButton", remap = false, at = @At(
            value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/character/Resources;"
                    + "getTrainingPointsExact()D"))
    private double zeni$tpUnits(Resources resources) {
        Player buyer = Minecraft.getInstance().player;
        if (ZeniPayment.materialMode()) {
            if (buyer == null) {
                return -1.0D;
            }
            return MaterialPayment.canAffordSkill(buyer, this.selectedSkill)
                    ? Double.MAX_VALUE : -1.0D;
        }
        if (!ZeniPayment.zeniMode()) {
            return resources.getTrainingPointsExact();
        }
        if (buyer == null) {
            return -1.0D;
        }
        return ZeniPayment.walletInTpUnits(buyer);
    }

    // Every "%d TPS" cost line in the screen becomes the material
    // price in material mode (format-string identified - no ordinals);
    // an unsynced or unpriceable row keeps the stock line.
    @Redirect(method = {"renderSkillDetails", "renderLearnedFooter"},
            remap = false, at = @At(
            value = "INVOKE",
            target = "Ljava/lang/String;formatted([Ljava/lang/Object;)Ljava/lang/String;"))
    private String zeni$materialLine(String format, Object[] args) {
        if (ZeniPayment.materialMode() && format != null
                && format.contains("TPS")) {
            String line = MaterialPayment.priceLine(this.selectedSkill);
            if (line != null) {
                return line;
            }
        }
        return format.formatted(args);
    }
}
