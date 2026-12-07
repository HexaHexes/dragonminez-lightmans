package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.input.MoneyInputHandler;
import io.github.lightman314.lightmanscurrency.api.money.input.MoneyValueWidget;
import io.github.lightman314.lightmanscurrency.client.gui.screen.inventory.ATMScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.bitwisemadness.dragonminezlightmans.display.AtmMoneyInputs;
import org.bitwisemadness.dragonminezlightmans.display.ZeniNamingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The ATM money-input whitelist (issue #52): the four ATM tabs that pick
 * a money type - withdraw or deposit, balance notification, transfer and
 * salaries - build their {@code MoneyValueWidget} while this screen is
 * open, and the widget enumerates its dropdown from
 * {@code ClientMoneyAPI.GetMoneyInputs}. One redirect filters that list
 * to the {@link AtmMoneyInputs} whitelist while the hide-builtin switch
 * is on, so the tabs show Zeni, Dokuro, Pol and Emeralds instead of every
 * chain in the master coin list. With the switch off, or on any other
 * screen (the wallet's bank tab, traders, terminals), the list passes
 * through untouched - stock Lightman's everywhere else.
 *
 * <p>The filter never returns an empty list: {@code setupHandlers}
 * throws on empty, so if the whitelist somehow matched nothing the
 * original list stands instead of the screen failing to open. A widget
 * whose remembered value sat on a hidden chain falls back through
 * Lightman's own {@code findDefaultHandler}, which ends on the first
 * available handler - stock behaviour, minus the hidden entries.</p>
 *
 * <p>Client array only - the screen check reads the client's current
 * screen. {@code remap = false}: {@code setupHandlers} and
 * {@code GetMoneyInputs} are Lightman's own names, and every class in
 * the descriptor keeps its name in production.</p>
 */
@Mixin(MoneyValueWidget.class)
public abstract class ATMMoneyInputMixin {

    @Redirect(method = "setupHandlers", at = @At(value = "INVOKE",
            target = "Lio/github/lightman314/lightmanscurrency/api/money"
                    + "/client/ClientMoneyAPI;GetMoneyInputs(Lnet/minecraft"
                    + "/world/entity/player/Player;)Ljava/util/List;",
            remap = false), remap = false)
    private List<MoneyInputHandler> dragonminezLightmans$atmWhitelist(
            List<MoneyInputHandler> inputs) {
        if (!ZeniNamingState.hideBuiltins()) {
            return inputs;
        }
        if (!(Minecraft.getInstance().screen instanceof ATMScreen)) {
            return inputs;
        }
        List<MoneyInputHandler> kept = new ArrayList<>();
        for (MoneyInputHandler handler : inputs) {
            if (AtmMoneyInputs.keep(handler.getUniqueName())) {
                kept.add(handler);
            }
        }
        return kept.isEmpty() ? inputs : kept;
    }
}
