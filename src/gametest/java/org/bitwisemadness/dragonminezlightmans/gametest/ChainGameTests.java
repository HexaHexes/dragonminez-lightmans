package org.bitwisemadness.dragonminezlightmans.gametest;

import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_COPPER;
import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_DIAMOND;
import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_EMERALD;
import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_GOLD;
import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_IRON;
import static io.github.lightman314.lightmanscurrency.common.core.ModItems.COIN_NETHERITE;

import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.ModItems;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * Issue #5: the Pol and Dokuro chains exist inside Lightman's Currency,
 * their twelve coins are recognized as money, both ladders carry the
 * pack's x100 Zeni values (issue #25 - the mirror also proves the file
 * patcher re-pinned Lightman's own ladder), and LC's own exchange
 * machinery converts between the tiers.
 *
 * <p>Keep the {@code expectedTests} count in {@code build.gradle} in sync
 * with the number of {@code @GameTest} methods across this source set, or
 * the harness fails the run.</p>
 */
@GameTestHolder(DragonMineZLightmans.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChainGameTests {

    /** Lightman's standard ladder, tier for tier, for the mirror assertion. */
    private static final Item[] STANDARD_COINS = {
        COIN_COPPER.get(), COIN_IRON.get(), COIN_GOLD.get(),
        COIN_EMERALD.get(), COIN_DIAMOND.get(), COIN_NETHERITE.get()
    };

    private ChainGameTests() {
    }

    /** Both chains exist with a full six-coin core ladder. */
    @GameTest(template = "empty")
    public static void chains_registered(GameTestHelper helper) {
        CoinAPI api = requireCoinData(helper);
        for (String chain : CurrencyChainSpec.CHAINS) {
            ChainData data = api.ChainData(chain);
            if (data == null) {
                helper.fail("chain not registered with Lightman's Currency: " + chain);
                return;
            }
            if (data.getCoreChain().size() != CurrencyChainSpec.TIERS.size()) {
                helper.fail(chain + " has " + data.getCoreChain().size()
                        + " core coins, expected " + CurrencyChainSpec.TIERS.size());
                return;
            }
        }
        helper.succeed();
    }

    /**
     * Every tier of both custom chains is worth what the standard chain's
     * tier is worth - the mirror asserted against the spec and against
     * Lightman's own ladder in the same pass, plus an explicit x100 check
     * so a failed file patch reads as itself rather than a drift.
     */
    @GameTest(template = "empty")
    public static void chain_values_mirror_the_standard_ladder(GameTestHelper helper) {
        CoinAPI api = requireCoinData(helper);
        ChainData standard = api.ChainData("main");
        if (standard == null) {
            helper.fail("Lightman's standard chain is missing");
            return;
        }
        long netherite = standard.getCoreValue(STANDARD_COINS[5]);
        if (netherite != 10_000_000_000L) {
            helper.fail("standard ladder is not stepped to x100 (netherite = "
                    + netherite + ")");
            return;
        }
        for (String chain : CurrencyChainSpec.CHAINS) {
            ChainData data = api.ChainData(chain);
            if (data == null) {
                helper.fail("chain not registered: " + chain);
                return;
            }
            List<Supplier<Item>> coins = ModItems.coinsFor(chain);
            for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
                String label = chain + " " + CurrencyChainSpec.TIERS.get(tier);
                long expected = CurrencyChainSpec.coreValue(tier);
                long actual = data.getCoreValue(coins.get(tier).get());
                if (actual != expected) {
                    helper.fail(label + " is worth " + actual + ", expected " + expected);
                    return;
                }
                long standardValue = standard.getCoreValue(STANDARD_COINS[tier]);
                if (standardValue != expected) {
                    helper.fail("standard chain tier " + tier + " drifted to "
                            + standardValue + ", expected " + expected);
                    return;
                }
            }
        }
        helper.succeed();
    }

    /** All twelve items: ids from the spec, and LC recognizes them as coins. */
    @GameTest(template = "empty")
    public static void coin_items_recognized_as_money(GameTestHelper helper) {
        CoinAPI api = requireCoinData(helper);
        for (String chain : CurrencyChainSpec.CHAINS) {
            List<Supplier<Item>> coins = ModItems.coinsFor(chain);
            for (int tier = 0; tier < CurrencyChainSpec.TIERS.size(); tier++) {
                Item coin = coins.get(tier).get();
                String expectedPath = chain + "_" + CurrencyChainSpec.TIERS.get(tier);
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(coin);
                if (id == null || !expectedPath.equals(id.getPath())) {
                    helper.fail("expected item id " + expectedPath + " but registry says " + id);
                    return;
                }
                if (!api.IsCoin(coin, false)) {
                    helper.fail("Lightman's Currency does not recognize " + id + " as a coin");
                    return;
                }
                ChainData owner = api.ChainDataOfCoin(coin);
                if (owner == null || !chain.equals(owner.chain)) {
                    helper.fail(id + " belongs to "
                            + (owner == null ? "no chain" : owner.chain)
                            + ", expected " + chain);
                    return;
                }
            }
        }
        helper.succeed();
    }

    /**
     * A hundred Pol coppers exchange up into one Pol iron inside a plain
     * container - the x100 step in action (issue #25): the ladder is live
     * LC machinery and its total value is conserved through the conversion.
     * The hundred rides two stacks because one ItemStack caps at 64; the
     * exchange counts the whole container, not one slot.
     */
    @GameTest(template = "empty")
    public static void coin_exchange_round_trips_value(GameTestHelper helper) {
        CoinAPI api = requireCoinData(helper);
        SimpleContainer container = new SimpleContainer(2);
        container.setItem(0, new ItemStack(ModItems.POL_COPPER.get(), 64));
        container.setItem(1, new ItemStack(ModItems.POL_COPPER.get(), 36));
        api.CoinExchangeAllUp(container);

        long value = 0L;
        boolean mintedIron = false;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ChainData owner = api.ChainDataOfCoin(stack.getItem());
            if (owner == null || !CurrencyChainSpec.POL_CHAIN.equals(owner.chain)) {
                helper.fail("non-Pol stack after the exchange: " + stack);
                return;
            }
            value += owner.getCoreValue(stack.getItem()) * stack.getCount();
            mintedIron |= stack.getItem() == ModItems.POL_IRON.get();
        }
        if (value != 100L) {
            helper.fail("a hundred coppers in, worth " + value + " out - value not conserved");
            return;
        }
        if (!mintedIron) {
            helper.fail("a hundred Pol coppers did not exchange into Pol iron");
            return;
        }
        helper.succeed();
    }

    /**
     * LC loads its money data at server-about-to-start (GameTestServer
     * fires that hook too); reload explicitly if it somehow has not run, so
     * a timing quirk fails loudly instead of surfacing as a null map.
     *
     * @param helper the running test, failed on the spot if data cannot load
     * @return the coin API, with data available
     */
    private static CoinAPI requireCoinData(GameTestHelper helper) {
        CoinAPI api = CoinAPI.getApi();
        if (api.NoDataAvailable()) {
            api.ReloadCoinDataFromFile(false);
        }
        if (api.NoDataAvailable()) {
            helper.fail("Lightman's Currency coin data failed to load");
        }
        return api;
    }

    /** Issue #40: our chains carry ATM exchange pages like Lightman's main chain. */
    @GameTest(template = "empty")
    public static void our_chains_have_atm_pages(GameTestHelper helper) {
        CoinAPI api = requireCoinData(helper);
        for (String chain : CurrencyChainSpec.CHAINS) {
            ChainData data = api.ChainData(chain);
            if (data == null) {
                helper.fail("chain is not registered: " + chain);
                return;
            }
            if (!data.hasATMData()) {
                helper.fail("chain has no ATM data: " + chain);
                return;
            }
            int buttons = data.getAtmData().getExchangeButtons().size();
            if (buttons != 12) {
                helper.fail(chain + " has " + buttons
                        + " ATM buttons, expected 12 (all-up, all-down "
                        + "and five tier pairs)");
                return;
            }
        }
        helper.succeed();
    }
}
