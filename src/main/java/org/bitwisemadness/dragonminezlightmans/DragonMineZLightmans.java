package org.bitwisemadness.dragonminezlightmans;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.bitwisemadness.dragonminezlightmans.config.ServerConfig;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChains;
import org.bitwisemadness.dragonminezlightmans.loot.DropRoster;
import org.bitwisemadness.dragonminezlightmans.network.ZeniNamingChannel;
import org.slf4j.Logger;

/**
 * DragonMine Z: Lightman's Currency Support - the mod entry point.
 *
 * <p>The mod bridges DragonMine Z and DMZ Sparking with Lightman's Currency,
 * gated behind the mandatory dependencies declared in {@code mods.toml}
 * (DragonMine Z, DMZ Sparking, Lightman's Currency - without them there is
 * nothing to bridge): trades that cost or pay emeralds cost and pay
 * Lightman's Currency coin items instead (issue #1), money displays as Zeni
 * totals behind a server config toggle (issue #2), DragonMine Z and DMZ
 * Sparking hostile mobs drop Lightman's Currency coins (issue #3), and the
 * pack's own Pol and Dokuro currency chains register with Lightman's
 * Currency (issue #5). This class carries the identity constants every other
 * class references; feature wiring (event subscribers, mixins, config) lives
 * in its own classes as each feature lands.</p>
 */
@Mod(DragonMineZLightmans.MOD_ID)
public final class DragonMineZLightmans {

    public static final String MOD_ID = "dragonminez_lightmans";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DragonMineZLightmans() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
    ModBlocks.BLOCKS.register(modBus);
        // The chain load hooks subscribe themselves on the Forge bus; the
        // coin creative tab event is mod-bus and client-only, so it wires
        // here beside the item registry.
        modBus.addListener(CurrencyChains::onCreativeTabContents);
        // Issue #1 lands the mod's first config: the two currency toggles
        // in the shared dragonminez_lightmans-server.toml.
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC,
                "dragonminez_lightmans-server.toml");
        // Issue #3: seed Lightman's droplist defaults with the pack's
        // roster while its config is still ungenerated - LC reads the
        // file at server start, never before the constructor runs.
        DropRoster.registerSeeding();
        // Issue #2's login flag rides a channel created here, on both
        // physical sides, before any handshake can advertise it.
        ZeniNamingChannel.register();
        LOGGER.info("DragonMine Z: Lightman's Currency Support initialized");
    }
}
