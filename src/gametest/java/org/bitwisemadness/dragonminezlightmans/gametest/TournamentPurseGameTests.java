package org.bitwisemadness.dragonminezlightmans.gametest;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;

/**
 * Issue #18: a tournament purse pays as decomposed coin stacks of the
 * venue's ladder. The resolution rules (configured id vs stars x
 * per-star) are unit-pinned in {@code TournamentPurseTest}; this drives
 * the payout itself against a real inventory - Zeni in the Overworld,
 * Dokuro on Namek - through the same decomposition the drops use.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TournamentPurseGameTests {

    private TournamentPurseGameTests() {
    }

    /** A purse lands as venue-ladder coins in the champion's inventory. */
    @GameTest(template = "empty")
    public static void purse_pays_venue_ladder_coins(GameTestHelper helper) {
        ServerConfig.ZENI_DROPS.set(false);
        Player champion = helper.makeMockPlayer();

        // 1,250 Zeni in the Overworld: twelve iron and fifty copper.
        TournamentPurse.pay(champion, 1_250L, Level.OVERWORLD);
        if (countOf(champion, "lightmanscurrency:coin_iron") != 12
                || countOf(champion, "lightmanscurrency:coin_copper") != 50) {
            helper.fail("expected 12 iron + 50 copper in the inventory, found "
                    + describe(champion));
            return;
        }

        // The same figure on Namek pays the Dokuro ladder: ten iron.
        ResourceKey<Level> namek = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation("dragonminez", "namek"));
        TournamentPurse.pay(champion, 1_000L, namek);
        if (countOf(champion, "dragonminez_lightmans:dokuro_iron") != 10) {
            helper.fail("expected 10 Dokuro iron on Namek, found " + describe(champion));
            return;
        }

        // Nothing pays for a non-positive purse.
        int before = countOf(champion, "lightmanscurrency:coin_iron");
        TournamentPurse.pay(champion, 0L, Level.OVERWORLD);
        if (countOf(champion, "lightmanscurrency:coin_iron") != before) {
            helper.fail("a zero purse still paid out");
            return;
        }
        helper.succeed();
    }

    private static int countOf(Player player, String id) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()
                    && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static String describe(Player player) {
        List<String> parts = new java.util.ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()) {
                parts.add(BuiltInRegistries.ITEM.getKey(stack.getItem()) + ":"
                        + stack.getCount());
            }
        }
        return parts.toString();
    }
}
