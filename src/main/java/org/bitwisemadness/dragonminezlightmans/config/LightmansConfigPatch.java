package org.bitwisemadness.dragonminezlightmans.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * Lightman's config patch behind the Zeni switches (issue #39): on every
 * server start the loot tier items are re-pinned to the stance the
 * toggles describe - this mod's Zeni coins when {@code zeniDrops} is on,
 * Lightman's stock ids when it is off - and with {@code zeniTrades} on
 * Lightman's own vanilla-trader conversion is stood down so
 * {@code VanillaTradeBridge}'s yen-priced pass owns those trades.
 *
 * <p>The family patcher contract: line-based (Lightman's config carries
 * two hundred lines of comments a full rewrite would destroy), idempotent
 * (the desired value is derived from the toggles every boot, so both
 * stances converge), backup-first (a pristine {@code .bak} beside the
 * file before the first change), and it never touches a key outside its
 * table - an older config missing a key logs a warning and moves on.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LightmansConfigPatch {

    /** Lightman's config file, under the game directory. */
    static final String CONFIG_FILE = "config/lightmanscurrency-common.txt";

    /** The stock loot tier items, T1 (copper) through T6 (netherite). */
    private static final String[] STOCK_TIERS = {
        "lightmanscurrency:coin_copper", "lightmanscurrency:coin_iron",
        "lightmanscurrency:coin_gold", "lightmanscurrency:coin_emerald",
        "lightmanscurrency:coin_diamond", "lightmanscurrency:coin_netherite"
    };

    /** Lightman's vanilla-trader modification flags. */
    private static final String[] VANILLA_FLAGS = {
        "changeVanillaTrades", "changeModdedTrades", "changeWanderingTrades"
    };

    private LightmansConfigPatch() {
    }

    /**
     * The desired value of every key this patch owns, in file order, for
     * the current toggle stance: the six loot tier items always (Zeni ids
     * when drops pay this mod's coins, Lightman's stock ids when they pay
     * his), the three trader flags only while {@code zeniTrades} is on
     * (stood down for this mod's bridge; off leaves Lightman's file - and
     * any admin edit in it - untouched), and the event loot replacement
     * only while {@code suppressChocolateDrops} is on (the seasonal
     * events stop substituting chocolate into entity and chest loot; off
     * leaves Lightman's file untouched).
     *
     * @param zeniDrops        the drops switch (default on)
     * @param zeniTrades       the trades switch (default on)
     * @param suppressChocolate the chocolate suppression switch (default off)
     * @return key -&gt; value, in the order they are applied
     */
    static Map<String, String> stance(boolean zeniDrops, boolean zeniTrades,
            boolean suppressChocolate) {
        Map<String, String> desired = new LinkedHashMap<>();
        for (int tier = 0; tier < STOCK_TIERS.length; tier++) {
            String value = zeniDrops
                    ? DragonMineZLightmans.MOD_ID + ":zeni_"
                            + tierName(STOCK_TIERS[tier])
                    : STOCK_TIERS[tier];
            desired.put("lootItemT" + (tier + 1), value);
        }
        if (zeniTrades) {
            for (String flag : VANILLA_FLAGS) {
                desired.put(flag, "false");
            }
        }
        if (suppressChocolate) {
            desired.put("lootReplacements", "false");
        }
        return desired;
    }

    /** The tier name out of a stock id ({@code ...coin_gold} -&gt; {@code gold}). */
    private static String tierName(String stockId) {
        return stockId.substring(stockId.lastIndexOf('_') + 1);
    }

    /**
     * Re-pins the desired keys in the config's lines, preserving every
     * comment and every line outside the table (the family contract: a
     * key this patch does not own is never rewritten).
     *
     * @param lines   the file's lines, in order
     * @param desired key -&gt; value to pin
     * @return the patched lines - the same instance when nothing changed
     */
    static List<String> patchLines(List<String> lines, Map<String, String> desired) {
        List<String> patched = new ArrayList<>(lines);
        boolean changed = false;
        for (Map.Entry<String, String> entry : desired.entrySet()) {
            String prefix = entry.getKey() + "=";
            boolean found = false;
            for (int index = 0; index < patched.size(); index++) {
                String line = patched.get(index);
                String trimmed = line.trim();
                if (trimmed.startsWith(prefix)) {
                    String indent = line.substring(0, line.length() - trimmed.length());
                    String original = trimmed.substring(prefix.length());
                    String value = entry.getValue();
                    if (original.startsWith("\"")) {
                        value = "\"" + value + "\"";
                    } else if (original.startsWith("'")) {
                        value = "'" + value + "'";
                    }
                    String replacement = indent + prefix + value;
                    if (!line.equals(replacement)) {
                        patched.set(index, replacement);
                        changed = true;
                    }
                    found = true;
                    break;
                }
            }
            if (!found) {
                DragonMineZLightmans.LOGGER.warn(
                        "Lightman's config carries no {} key; the patch "
                                + "skipped it (did Lightman rename it?)",
                        entry.getKey());
            }
        }
        return changed ? patched : lines;
    }

    /**
     * Re-pins Lightman's config once the server has started, where both
     * this mod's server config and Lightman's own file are loaded.
     *
     * @param event the fully started server
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        Path file = FMLPaths.GAMEDIR.get().resolve(CONFIG_FILE);
        if (!Files.exists(file)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            List<String> patched = patchLines(lines,
                    stance(ServerConfig.zeniDrops(), ServerConfig.zeniTrades(),
                            ServerConfig.suppressChocolateDrops()));
            if (patched == lines) {
                return;
            }
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            if (!Files.exists(backup)) {
                Files.copy(file, backup);
            }
            Files.write(file, patched, StandardCharsets.UTF_8);
            DragonMineZLightmans.LOGGER.info(
                    "Re-pinned Lightman's coin config to the pack's stance ({})",
                    CONFIG_FILE);
        } catch (IOException exception) {
            DragonMineZLightmans.LOGGER.warn(
                    "Could not patch Lightman's config {}: {}",
                    CONFIG_FILE, exception.toString());
        }
    }
}
