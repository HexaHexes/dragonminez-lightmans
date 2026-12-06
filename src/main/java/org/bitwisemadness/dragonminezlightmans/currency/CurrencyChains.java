package org.bitwisemadness.dragonminezlightmans.currency;

import io.github.lightman314.lightmanscurrency.ModCreativeGroups;
import io.github.lightman314.lightmanscurrency.api.events.BuildDefaultMoneyDataEvent;
import io.github.lightman314.lightmanscurrency.api.events.ChainDataReloadedEvent;
import io.github.lightman314.lightmanscurrency.api.money.coins.data.ChainData;
import io.github.lightman314.lightmanscurrency.api.money.coins.display.builtin.CoinDisplay;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.ModItems;

/**
 * Registers the Pol and Dokuro chains with Lightman's Currency and puts
 * their twelve coins in LC's coin creative tab (issue #5).
 *
 * <p>Both load hooks are required: {@link BuildDefaultMoneyDataEvent} only
 * fires when {@code MasterCoinList.json} is missing or corrupt, so it
 * persists the chains on fresh installs; {@link ChainDataReloadedEvent.Pre}
 * fires on every load with the live chain map, so existing installs whose
 * file predates this mod gain the chains in-memory.</p>
 *
 * <p>Chain existence never consults a config toggle (ruling): the currency
 * toggles from issue #1 gate whether trades and drops PAY in these chains,
 * never whether the chains exist, so no held balance can ever be stranded
 * as non-money.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CurrencyChains {

    /**
     * One builder per chain for the lifetime of the JVM. Every builder
     * validates its entries against (and appends them to) LC's static
     * duplicate-check list, which is only cleared when the default-data
     * event fires - so a second, freshly-built builder for a chain we
     * already registered would see our own entries and throw. Building
     * exactly once makes every later hook a pure insert.
     */
    private static final ConcurrentMap<String, ChainData.Builder> CHAIN_BUILDERS =
            new ConcurrentHashMap<>();

    private CurrencyChains() {
    }

    /**
     * Fresh-install path: LC posts this only when the master coin file is
     * absent, and the accepted builders become that file's contents.
     *
     * @param event the default-chain collection LC then persists
     */
    @SubscribeEvent
    public static void onBuildDefaultMoneyData(BuildDefaultMoneyDataEvent event) {
        for (String chain : CurrencyChainSpec.CHAINS) {
            event.addDefault(chainBuilder(chain));
        }
    }

    /**
     * Every-load path: the map handed to this event is the one LC keeps as
     * its loaded chains (it is consumed after the post), so inserting here
     * covers existing installs whose file predates this mod. Chains already
     * present - the fresh-install file, or a previous in-memory insert
     * still to be written back - are skipped: adding is a no-op for them,
     * and rebuilding would re-validate our own entries (see
     * {@link #CHAIN_BUILDERS}).
     *
     * @param event the live chain map, posted before LC consumes it
     */
    /**
     * Gains the chains on every load (issue #1): a chain the persisted
     * file does not know is added, and a chain whose display predates the
     * worth-line fix (issue #23) - {@code displayType "null"} loaded empty
     * display data, so hover tooltips rendered nothing - is force-replaced
     * so the coin display renders. A chain already carrying a
     * {@link CoinDisplay} keeps its file contents, manual edits included.
     *
     * @param event the live chain map, before it becomes authoritative
     */
    @SubscribeEvent
    public static void onChainDataReloaded(ChainDataReloadedEvent.Pre event) {
        for (String chain : CurrencyChainSpec.CHAINS) {
            ChainData existing = event.chainExists(chain)
                    ? event.getChain(chain)
                    : null;
            if (existing == null) {
                event.addEntry(chainBuilder(chain).build());
            } else if (!(existing.getDisplayData() instanceof CoinDisplay)) {
                event.addEntry(chainBuilder(chain).build(), true);
            }
        }
    }

    /**
     * Adds the twelve coins and the twenty-four storage forms to Lightman's
     * coin creative tab. LC's tab generator hardcodes its own items, so a
     * foreign mod's items join through this event instead - mod-bus and
     * client-only, which is why it is wired from the entry point rather
     * than the class annotation above (that one subscribes on the Forge
     * bus).
     *
     * @param event the tab being populated
     */
    public static void onCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().equals(ModCreativeGroups.COIN_GROUP_ID)) {
            return;
        }
        for (String chain : CurrencyChainSpec.CHAINS) {
            for (Supplier<Item> coin : ModItems.coinsFor(chain)) {
                event.accept(coin);
            }
        }
        for (Supplier<Item> storage : ModItems.storageItems()) {
            event.accept(storage);
        }
    }

    /**
     * Builds one chain exactly the way LC builds its standard chain: a core
     * ladder where every tier is worth the previous one times the shared
     * ratio. No side chains - coin piles and blocks are out of scope (the
     * default display and input-type data apply, same as LC's own defaults).
     *
     * @param chain one of {@link CurrencyChainSpec#CHAINS}
     * @return the builder, ready for the default-data event or a build
     */
    private static ChainData.Builder chainBuilder(String chain) {
        return CHAIN_BUILDERS.computeIfAbsent(chain, CurrencyChains::buildChain);
    }

    /**
     * The actual construction - called at most once per chain per JVM by
     * {@link #chainBuilder(String)}.
     *
     * <p>The coin display attaches here (issue #23): without it the chains
     * load Lightman's empty display and hover tooltips render nothing.
     * {@code easyDefine} is the stock convention - it defines an ItemData
     * for every coin of the chain builder it is created under (this one,
     * inside this method, where it is the latest builder) with the
     * standard {@code item.<ns>.<path>.initial/.plural} keys, which this
     * mod's lang already ships for all twelve coins.</p>
     *
     * @param chain one of {@link CurrencyChainSpec#CHAINS}
     * @return a fresh builder holding the chain's six-tier ladder
     */
    private static ChainData.Builder buildChain(String chain) {
        ChainData.Builder builder = ChainData.builder(chain,
                Component.translatable(CurrencyChainSpec.displayNameKey(chain)));
        List<Supplier<Item>> coins = ModItems.coinsFor(chain);
        ChainData.Builder.ChainBuilder ladder = builder.withCoreChain(coins.get(0));
        for (int tier = 1; tier < coins.size(); tier++) {
            ladder = ladder.withCoin(coins.get(tier), CurrencyChainSpec.TIER_RATIO);
        }
        builder.withDisplay(CoinDisplay.easyDefine());
        return ladder.back();
    }
}
