package org.bitwisemadness.dragonminezlightmans.gametest;

import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.display.builtin.CoinDisplay;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * Issue #23: both chains carry Lightman's coin display, so hovering a
 * Pol or Dokuro coin renders the worth lines - every tier produces
 * non-empty lines, copper (the lowest) has no lower-exchange line,
 * netherite (the highest) no upper one, and the tiers between show both.
 * The display attach and the stale-entry replacement live in
 * {@code CurrencyChains}; this drives the rendered result against a real
 * boot, where the persisted MasterCoinList (predating the fix) exercises
 * the replacement path.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoinWorthLineGameTests {

    private static final List<String> CHAINS = List.of("pol", "dokuro");
    private static final List<String> TIERS = List.of(
            "copper", "iron", "gold", "emerald", "diamond", "netherite");
    private static final String WORTH_DOWN =
            "tooltip.lightmanscurrency.coinworth.down";
    private static final String WORTH_UP =
            "tooltip.lightmanscurrency.coinworth.up";

    private CoinWorthLineGameTests() {
    }

    /** Every tier renders worth lines, shaped by its place in the ladder. */
    @GameTest(template = "empty")
    public static void pol_and_dokuro_coins_render_worth_lines(
            GameTestHelper helper) {
        CoinAPI api = CoinAPI.getApi();
        for (String chain : CHAINS) {
            ChainData data = api.ChainData(chain);
            if (data == null) {
                helper.fail("chain " + chain + " is not registered");
                return;
            }
            if (!(data.getDisplayData() instanceof CoinDisplay)) {
                helper.fail("chain " + chain + " has no coin display, found "
                        + data.getDisplayData());
                return;
            }
            for (String tier : TIERS) {
                ItemStack stack = new ItemStack(item(helper, chain, tier));
                List<Component> lines = new ArrayList<>();
                data.formatCoinTooltip(stack, lines, TooltipFlag.NORMAL);
                if (lines.isEmpty()) {
                    helper.fail("no worth lines for " + chain + "_" + tier);
                    return;
                }
                boolean lower = mentions(lines, WORTH_DOWN);
                boolean upper = mentions(lines, WORTH_UP);
                if (tier.equals("copper") && lower) {
                    helper.fail("copper is the lowest tier and must have no "
                            + "lower-exchange line: " + describe(lines));
                    return;
                }
                if (tier.equals("netherite") && upper) {
                    helper.fail("netherite is the highest tier and must have "
                            + "no upper-exchange line: " + describe(lines));
                    return;
                }
                if (!tier.equals("copper") && !tier.equals("netherite")
                        && !(lower && upper)) {
                    helper.fail("mid tier " + chain + "_" + tier
                            + " must show both exchange lines: "
                            + describe(lines));
                    return;
                }
                if (tier.equals("copper") && !upper) {
                    helper.fail("copper must still show its upper line: "
                            + describe(lines));
                    return;
                }
                if (tier.equals("netherite") && !lower) {
                    helper.fail("netherite must still show its lower line: "
                            + describe(lines));
                    return;
                }
            }
        }
        helper.succeed();
    }

    private static Item item(GameTestHelper helper,
            String chain, String tier) {
        Item found = ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(DragonMineZLightmans.MOD_ID,
                        chain + "_" + tier));
        if (found == null) {
            helper.fail("item " + chain + "_" + tier + " is not registered");
        }
        return found;
    }

    private static boolean mentions(List<Component> lines, String key) {
        for (Component line : lines) {
            if (mentions(line, key)) {
                return true;
            }
        }
        return false;
    }

    private static boolean mentions(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents
                && key.equals(contents.getKey())) {
            return true;
        }
        for (Component sibling : component.getSiblings()) {
            if (mentions(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    private static String describe(List<Component> lines) {
        return lines.stream().map(Component::getString)
                .reduce((a, b) -> a + " | " + b).orElse("");
    }
}
