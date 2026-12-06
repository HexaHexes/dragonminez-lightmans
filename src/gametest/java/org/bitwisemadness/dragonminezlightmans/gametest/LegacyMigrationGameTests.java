package org.bitwisemadness.dragonminezlightmans.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.economy.LegacyCoinMigration;

/**
 * Issue #39 workstream 6: legacy Lightman coins migrate to this mod's
 * Zeni - tier for tier, worth preserved - at both ruled touch points: a
 * joining player's inventory and any container they open. Chocolate and
 * antique coins are never touched (the owner's ruling: only the normal
 * coins migrate), already-converted stacks stay put (idempotency), and
 * the switch off leaves everything exactly as it was.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LegacyMigrationGameTests {

    private static final String LC = "lightmanscurrency:";
    private static final String OWN = "dragonminez_lightmans:";

    private LegacyMigrationGameTests() {
    }

    /** Login and container conversion, the ruling's exclusions, idempotency. */
    @GameTest(template = "empty")
    public static void legacy_coins_migrate_on_login_and_container_open(
            GameTestHelper helper) {
        ServerConfig.MIGRATE_LEGACY_COINS.set(true);
        try {
            Player player = helper.makeMockPlayer();
            player.getInventory().setItem(0, stack(LC + "coin_copper", 12));
            player.getInventory().setItem(1, stack(LC + "coin_netherite", 2));
            player.getInventory().setItem(2, stack(LC + "coin_chocolate_gold", 7));
            player.getInventory().setItem(3, stack(LC + "coin_ancient", 5));
            player.getInventory().setItem(4, stack(OWN + "zeni_copper", 3));

            LegacyCoinMigration.onPlayerLogin(
                    new PlayerEvent.PlayerLoggedInEvent(player));

            if (!is(player.getInventory().getItem(0), OWN + "zeni_copper", 12)
                    || !is(player.getInventory().getItem(1),
                            OWN + "zeni_netherite", 2)) {
                helper.fail("login must convert standard coins tier for tier, found "
                        + describe(player));
                return;
            }
            if (!is(player.getInventory().getItem(2),
                            LC + "coin_chocolate_gold", 7)
                    || !is(player.getInventory().getItem(3),
                            LC + "coin_ancient", 5)) {
                helper.fail("chocolate and antique never migrate (ruling), found "
                        + describe(player));
                return;
            }
            if (!is(player.getInventory().getItem(4), OWN + "zeni_copper", 3)) {
                helper.fail("already-Zeni stacks stay put, found " + describe(player));
                return;
            }

            SimpleContainer chest = new SimpleContainer(9);
            chest.setItem(0, stack(LC + "coin_gold", 4));
            chest.setItem(1, stack(LC + "coin_chocolate_copper", 2));
            ChestMenu menu = new ChestMenu(MenuType.GENERIC_9x1, 0,
                    player.getInventory(), chest, 1);
            PlayerContainerEvent.Open open =
                    new PlayerContainerEvent.Open(player, menu);
            LegacyCoinMigration.onContainerOpen(open);
            if (!is(chest.getItem(0), OWN + "zeni_gold", 4)
                    || !is(chest.getItem(1), LC + "coin_chocolate_copper", 2)) {
                helper.fail("opening a container converts its legacy coins only");
                return;
            }

            LegacyCoinMigration.onContainerOpen(open);
            if (!is(chest.getItem(0), OWN + "zeni_gold", 4)) {
                helper.fail("a second open must change nothing");
                return;
            }

            ServerConfig.MIGRATE_LEGACY_COINS.set(false);
            SimpleContainer untouched = new SimpleContainer(9);
            untouched.setItem(0, stack(LC + "coin_emerald", 1));
            LegacyCoinMigration.onContainerOpen(new PlayerContainerEvent.Open(
                    player, new ChestMenu(MenuType.GENERIC_9x1, 0,
                            player.getInventory(), untouched, 1)));
            if (!is(untouched.getItem(0), LC + "coin_emerald", 1)) {
                helper.fail("switch off must leave legacy coins untouched");
                return;
            }
            helper.succeed();
        } finally {
            ServerConfig.MIGRATE_LEGACY_COINS.set(true);
        }
    }

    private static ItemStack stack(String id, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static boolean is(ItemStack stack, String id, int count) {
        return stack.getCount() == count
                && id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())
                        .toString());
    }

    private static String describe(Player player) {
        StringBuilder text = new StringBuilder();
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()) {
                text.append(BuiltInRegistries.ITEM.getKey(stack.getItem()))
                        .append("x").append(stack.getCount()).append(" ");
            }
        }
        return text.toString();
    }
}
