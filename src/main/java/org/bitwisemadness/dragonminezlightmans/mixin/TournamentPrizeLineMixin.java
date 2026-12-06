package org.bitwisemadness.dragonminezlightmans.mixin;

import com.dragonminez.client.gui.tournament.TournamentBracketScreen;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.network.TournamentPackets;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.bitwisemadness.dragonminezlightmans.display.TournamentPurseState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The prize line on the tournament information menu (issue #18): the
 * bracket screen builds its rule list in {@code buildRules}, and this
 * tail injection appends one more line - `Prize: 25,000,000 Zeni` - from
 * the purse table the login payload carried. The amount resolves from
 * the packet's tournament id and difficulty stars (configured entry, or
 * stars x per-star fallback), the currency from the dimension the
 * bracket is viewed in, formatted by the pack's money display.
 *
 * <p>The screen's {@code RuleLine} record is private with a private
 * constructor, so the line is built reflectively (the mixin merges into
 * the screen, but javac still sees a foreign class) and added to a copy
 * of the returned list - if DragonMineZ ever moves the type, the prize
 * line is skipped rather than the screen breaking. Client array only:
 * it reads {@code Minecraft} - {@code runClient} is its apply gate.</p>
 */
@Mixin(TournamentBracketScreen.class)
public abstract class TournamentPrizeLineMixin {

    /** Gold, matching the screen's champion accents. */
    private static final int DRAGONMINEZ_LIGHTMANS$PRIZE_COLOR = 0xFFFFD700;

    @Shadow
    private TournamentPackets.OpenBracketS2C data;

    @Inject(method = "buildRules", at = @At("RETURN"), remap = false)
    private void dragonminezLightmans$appendPrize(int width,
            CallbackInfoReturnable<List<?>> cir) {
        if (data == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        String prize = TournamentPurseState.prizeText(data.getTournamentId(),
                data.getDifficultyStars(), minecraft.level.dimension().location().toString());
        if (prize == null) {
            return;
        }
        List<?> existing = cir.getReturnValue();
        if (existing == null) {
            return;
        }
        List<FormattedCharSequence> lines = TextUtil.split(minecraft.font,
                Component.translatable("dragonminez_lightmans.tournament.prize", prize),
                300);
        if (lines.isEmpty()) {
            return;
        }
        try {
            Class<?> ruleLine = Class.forName(
                    "com.dragonminez.client.gui.tournament.TournamentBracketScreen$RuleLine");
            Constructor<?> constructor =
                    ruleLine.getDeclaredConstructor(int.class, List.class, int.class);
            constructor.setAccessible(true);
            Object line = constructor.newInstance(existing.size() + 1, lines,
                    DRAGONMINEZ_LIGHTMANS$PRIZE_COLOR);
            List<Object> updated = new ArrayList<>(existing);
            updated.add(line);
            cir.setReturnValue(updated);
        } catch (ReflectiveOperationException exception) {
            // DragonMineZ moved the rule line type - skip the prize line.
        }
    }
}
