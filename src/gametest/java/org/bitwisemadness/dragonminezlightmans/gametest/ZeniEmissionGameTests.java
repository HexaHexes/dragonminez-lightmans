package org.bitwisemadness.dragonminezlightmans.gametest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.CoinMap;
import org.bitwisemadness.dragonminezlightmans.economy.TournamentPurse;

/**
 * Issue #39: the shipped defaults pay this mod's Zeni - the two switches
 * default on by ruling, so a drop (a tournament purse in the Overworld)
 * lands as {@code zeni_*} coins, a trade's emerald cost prices into them
 * at the merchant's spread, and Lightman's config is re-pinned to the
 * matching loot ids at boot (skipped with a notice when this environment
 * has no Lightman config file yet). The stock stances are pinned by the
 * existing suites with the switches set off.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZeniEmissionGameTests {

    private ZeniEmissionGameTests() {
    }

    /** Drops, trades and the config re-pin all follow the default stance. */
    @GameTest(template = "empty")
    public static void defaults_pay_own_zeni(GameTestHelper helper) {
        ServerConfig.ZENI_ENABLED.set(true);
        ServerConfig.ZENI_DROPS.set(true);
        ServerConfig.ZENI_TRADES.set(true);

        Player player = helper.makeMockPlayer();
        TournamentPurse.pay(player, 1_250L, Level.OVERWORLD);
        if (countOf(player, "dragonminez_lightmans:zeni_iron") != 12
                || countOf(player, "dragonminez_lightmans:zeni_copper") != 50) {
            helper.fail("expected our Zeni coins from the purse, found "
                    + describe(player));
            return;
        }

        MerchantOffer offer = new MerchantOffer(new ItemStack(Items.EMERALD, 3),
                ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT),
                2, 5, 3, 0.05F, 1);
        MerchantOffer converted = CoinMap.convert(offer, Level.OVERWORLD);
        ItemStack cost = converted.getBaseCostA();
        String id = BuiltInRegistries.ITEM.getKey(cost.getItem()).toString();
        if (!id.startsWith("dragonminez_lightmans:zeni_")
                || cost.getCount() != 24) {
            helper.fail("expected 24 of our Zeni coins for three emeralds, "
                    + "found " + id + " x" + cost.getCount());
            return;
        }

        Path config = FMLPaths.GAMEDIR.get()
                .resolve("config/lightmanscurrency-common.txt");
        if (Files.exists(config)) {
            try {
                String text = Files.readString(config, StandardCharsets.UTF_8);
                if (!text.contains(
                        "lootItemT1=\"dragonminez_lightmans:zeni_copper\"")) {
                    helper.fail("Lightman's config was not re-pinned to the "
                            + "pack's Zeni loot ids");
                    return;
                }
            } catch (IOException exception) {
                helper.fail("cannot read Lightman's config: " + exception);
                return;
            }
        }
        helper.succeed();
    }

    private static int countOf(Player player, String id) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()
                    && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())
                            .toString())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static String describe(Player player) {
        List<String> parts = new ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()) {
                parts.add(BuiltInRegistries.ITEM.getKey(stack.getItem()) + ":"
                        + stack.getCount());
            }
        }
        return parts.toString();
    }
}
