package org.bitwisemadness.dragonminezlightmans.mixin;

import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.common.seasonal_events.chocolate.ChocolateEventCoins;
import java.util.function.Supplier;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The chocolate ladder steps x100 like every other chain (issue #25), but
 * Lightman builds it in code with a literal ten per tier inside
 * {@code ChocolateEventCoins.getChainData} - no config file reaches it.
 * The ratio argument is redirected at the call site: tens become hundreds,
 * while the chain's nine-step side ladder and everything else stay exactly
 * as Lightman builds them. The chain only exists while a seasonal event
 * runs, so out of season the injection simply never fires.
 *
 * <p>{@code remap = false} throughout: the target is Lightman's own method,
 * absent from the MC mappings the refmap is built from.</p>
 */
@Mixin(ChocolateEventCoins.class)
public final class ChocolateChainRatioMixin {

    @Redirect(method = "getChainData", remap = false, at = @At(
            value = "INVOKE",
            target = "Lio/github/lightman314/lightmanscurrency/api/money/coins/data/"
                    + "ChainData$Builder$ChainBuilder;withCoin(Ljava/util/function/Supplier;I)"
                    + "Lio/github/lightman314/lightmanscurrency/api/money/coins/data/"
                    + "ChainData$Builder$ChainBuilder;"))
    private static ChainData.Builder.ChainBuilder dragonminezLightmans$hundredStep(
            ChainData.Builder.ChainBuilder ladder,
            Supplier<? extends ItemLike> coin, int ratio) {
        return ladder.withCoin(coin, ratio == 10 ? 100 : ratio);
    }
}
