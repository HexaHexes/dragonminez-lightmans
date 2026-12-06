package org.bitwisemadness.dragonminezlightmans.economy;

import java.util.List;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;

/**
 * Vanilla villager and wandering trader trades join the bridge (issue #39,
 * folded from #24): Lightman's own conversion is stood down in its config
 * (see {@code LightmansConfigPatch}) and this handler wraps every vanilla
 * listing so the offers it builds run through the same yen-priced pass as
 * the DMZ and Sparking bridges - {@link CoinMap#convertAll} with the
 * trading entity's own dimension, so a trader in Namek pays Dokuro exactly
 * like an NPC merchant would.
 *
 * <p>The wrapper converts at offer-build time (per villager, per roll),
 * gated by {@code zeniTrades}; {@link CoinMap} itself still answers to the
 * master {@code zeniEnabled} switch inside, so a bridge that stands down
 * leaves raw emeralds. Lightman's config comment applies here too: trade
 * tables are built once, so flipping the switch needs a reboot - the same
 * contract its own modification keys document.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VanillaTradeBridge {

    private VanillaTradeBridge() {
    }

    /** Wraps every profession's listings behind the yen-priced pass. */
    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (!ServerConfig.zeniTrades()) {
            return;
        }
        for (List<ItemListing> listings : event.getTrades().values()) {
            convertListings(listings);
        }
    }

    /** Wraps the wandering trader's two lists behind the same pass. */
    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent event) {
        if (!ServerConfig.zeniTrades()) {
            return;
        }
        convertListings(event.getGenericTrades());
        convertListings(event.getRareTrades());
    }

    private static void convertListings(List<ItemListing> listings) {
        for (int index = 0; index < listings.size(); index++) {
            ItemListing delegate = listings.get(index);
            listings.set(index, (trader, random) -> CoinMap.convert(
                    delegate.getOffer(trader, random),
                    trader.level().dimension()));
        }
    }
}
