package org.bitwisemadness.dragonminezlightmans.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * Issues #21 and #72: every storage form crafts and uncracts through the
 * real recipe system - nine coins make a pile, a pile breaks back into
 * nine, four piles in a square make a block, a block breaks into four
 * piles - for all thirty-six forms, and all seventy-two recipe keys
 * resolve. The shipped files themselves (ratios, ids, tags, art, lang)
 * are pinned by {@code StorageFormsTest}.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in
 * sync with the number of {@code @GameTest} methods across this source
 * set, or the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StorageRoundTripGameTests {

    private static final List<String> CHAINS =
            List.of("zeni", "pol", "dokuro");
    private static final List<String> TIERS = List.of(
            "copper", "iron", "gold", "emerald", "diamond", "netherite");

    private StorageRoundTripGameTests() {
    }

    /** All four recipe directions resolve and produce the right stacks. */
    @GameTest(template = "empty")
    public static void storage_forms_craft_and_uncraft_round_trip(
            GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getRecipeManager();
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                String coinPath = chain + "_" + tier;
                String pilePath = chain + "_coinpile_" + tier;
                String blockPath = chain + "_coinblock_" + tier;
                for (String key : List.of(
                        "coins/" + pilePath + "_from_coin",
                        "coins/" + coinPath + "_from_pile",
                        "coins/" + blockPath + "_from_pile",
                        "coins/" + pilePath + "_from_block")) {
                    if (manager.byKey(id(key)).isEmpty()) {
                        helper.fail("missing recipe " + id(key));
                        return;
                    }
                }
                Item coin = item(helper, coinPath);
                Item pile = item(helper, pilePath);
                Item block = item(helper, blockPath);
                if (coin == null || pile == null || block == null) {
                    return;
                }

                TestGrid nineCoins = new TestGrid(3, 3);
                for (int slot = 0; slot < 9; slot++) {
                    nineCoins.place(slot, new ItemStack(coin));
                }
                if (!craftProduces(helper, nineCoins, pile, 1,
                        "a pile from nine " + coinPath + " coins")) {
                    return;
                }

                TestGrid onePile = new TestGrid(3, 3);
                onePile.place(0, new ItemStack(pile));
                if (!craftProduces(helper, onePile, coin, 9,
                        "nine " + coinPath + " coins from a pile")) {
                    return;
                }

                TestGrid fourPiles = new TestGrid(2, 2);
                for (int slot = 0; slot < 4; slot++) {
                    fourPiles.place(slot, new ItemStack(pile));
                }
                if (!craftProduces(helper, fourPiles, block, 1,
                        "a block from four " + pilePath + " piles")) {
                    return;
                }

                TestGrid oneBlock = new TestGrid(3, 3);
                oneBlock.place(0, new ItemStack(block));
                if (!craftProduces(helper, oneBlock, pile, 4,
                        "four " + pilePath + " piles from a block")) {
                    return;
                }
            }
        }
        helper.succeed();
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(DragonMineZLightmans.MOD_ID, path);
    }

    private static Item item(GameTestHelper helper, String path) {
        Item found = ForgeRegistries.ITEMS.getValue(id(path));
        if (found == null) {
            helper.fail("item " + id(path) + " is not registered");
        }
        return found;
    }

    private static boolean craftProduces(GameTestHelper helper,
            CraftingContainer grid, Item expected, int count, String what) {
        RecipeManager manager = helper.getLevel().getRecipeManager();
        List<CraftingRecipe> hits = manager.getRecipesFor(RecipeType.CRAFTING,
                grid, helper.getLevel());
        for (CraftingRecipe recipe : hits) {
            ItemStack result = recipe.assemble(grid,
                    helper.getLevel().registryAccess());
            if (result.getItem() == expected && result.getCount() == count) {
                return true;
            }
        }
        helper.fail("expected " + what + ", matching recipes produced "
                + describe(hits, grid, helper));
        return false;
    }

    private static String describe(List<CraftingRecipe> hits,
            CraftingContainer grid, GameTestHelper helper) {
        if (hits.isEmpty()) {
            return "nothing";
        }
        return hits.stream()
                .map(recipe -> recipe.assemble(grid,
                        helper.getLevel().registryAccess()).toString())
                .collect(Collectors.joining(", "));
    }

    /** A minimal crafting grid: matching only ever reads it. */
    private static final class TestGrid implements CraftingContainer {

        private final int width;
        private final int height;
        private final List<ItemStack> items;

        private TestGrid(int width, int height) {
            this.width = width;
            this.height = height;
            this.items = new ArrayList<>(Collections.nCopies(width * height,
                    ItemStack.EMPTY));
        }

        private TestGrid place(int index, ItemStack stack) {
            items.set(index, stack);
            return this;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public List<ItemStack> getItems() {
            return List.copyOf(items);
        }

        @Override
        public int getContainerSize() {
            return items.size();
        }

        @Override
        public boolean isEmpty() {
            return items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int index) {
            return items.get(index);
        }

        @Override
        public ItemStack removeItem(int index, int amount) {
            ItemStack stack = items.get(index);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = stack.split(amount);
            if (stack.isEmpty()) {
                items.set(index, ItemStack.EMPTY);
            }
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            ItemStack stack = items.get(index);
            items.set(index, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            items.set(index, stack);
        }

        @Override
        public void setChanged() {
        }

        @Override
        public void clearContent() {
            Collections.fill(items, ItemStack.EMPTY);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void fillStackedContents(StackedContents contents) {
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    contents.accountStack(stack);
                }
            }
        }
    }
}
