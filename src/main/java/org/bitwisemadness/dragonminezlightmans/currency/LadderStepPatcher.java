package org.bitwisemadness.dragonminezlightmans.currency;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.lightman314.lightmanscurrency.api.money.coins.CoinAPI;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * The x100 ladder guarantee (issue #25): Lightman's stock coin list
 * regenerates with x10 steps whenever the master file is missing, and an
 * existing copy predates this pack - either way the live chain data would
 * disagree with {@link CurrencyChainSpec} and every decomposition would
 * mint the wrong coins. On server start the file is re-pinned to
 * {@link CurrencyChainSpec#TIER_RATIO} and Lightman's own loader re-reads
 * it, so fresh installs, existing installs and hand-edited files all land
 * on the pack's ladder.
 *
 * <p>Only ladder chains are touched: an entry needs at least three core
 * coins, which leaves the emeralds chain (emerald block = 9, fixed by
 * vanilla) exactly as it is. The patch is idempotent - an already-pinned
 * file reports no change and no reload happens, so the hook can never
 * recurse. The server-side sync covers every connected client; clients
 * receive the same data on login regardless.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LadderStepPatcher {

    /** Lightman's coin list, relative to the game directory. */
    static final String FILE = "config/lightmanscurrency/MasterCoinList.json";

    private LadderStepPatcher() {
    }

    /**
     * Re-pin the file after Lightman has loaded it (its about-to-start
     * hook created a fresh copy on first run), then reload so the live
     * chains match the spec before any test, trade or kill reads them.
     *
     * @param event the server, fully started with coin data loaded
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        try {
            Path file = FMLPaths.GAMEDIR.get().resolve(FILE);
            if (ensureHundredSteps(file)) {
                CoinAPI.getApi().ReloadCoinDataFromFile(true);
                DragonMineZLightmans.LOGGER.info(
                        "Stepped every coin ladder to x100 in {}", FILE);
            }
        } catch (Exception e) {
            DragonMineZLightmans.LOGGER.warn(
                    "Could not step the coin ladders to x100: {}", e.toString());
        }
    }

    /**
     * Reads the file, pins it when it drifts and writes it back.
     *
     * @param file the master coin list
     * @return true when the file changed and must be reloaded
     * @throws IOException                    the file could not be read or written
     * @throws com.google.gson.JsonParseException the file is not valid JSON
     */
    static boolean ensureHundredSteps(Path file) throws IOException {
        if (!Files.exists(file)) {
            return false;
        }
        JsonObject root = JsonParser
                .parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        if (!patch(root)) {
            return false;
        }
        Files.writeString(file,
                new GsonBuilder().setPrettyPrinting().create().toJson(root),
                StandardCharsets.UTF_8);
        return true;
    }

    /**
     * The pure patch: every ladder chain's non-base core coins are pinned
     * to {@link CurrencyChainSpec#TIER_RATIO}, in place.
     *
     * @param root the parsed master coin list, modified in place
     * @return true when at least one rate changed
     */
    static boolean patch(JsonObject root) {
        JsonArray chains = root.getAsJsonArray("Chains");
        if (chains == null) {
            return false;
        }
        boolean changed = false;
        for (JsonElement element : chains) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonArray core = element.getAsJsonObject().getAsJsonArray("CoreChain");
            // Two-entry chains (emeralds: emerald, block x9) carry no steps.
            if (core == null || core.size() < 3) {
                continue;
            }
            for (int tier = 1; tier < core.size(); tier++) {
                if (!core.get(tier).isJsonObject()) {
                    continue;
                }
                JsonObject coin = core.get(tier).getAsJsonObject();
                JsonElement rate = coin.get("exchangeRate");
                if (rate == null || !rate.isJsonPrimitive()
                        || rate.getAsInt() == CurrencyChainSpec.TIER_RATIO) {
                    continue;
                }
                coin.addProperty("exchangeRate", CurrencyChainSpec.TIER_RATIO);
                changed = true;
            }
        }
        return changed;
    }
}
