package org.bitwisemadness.dragonminezlightmans.config;

import io.github.lightman314.lightmanscurrency.LCConfig;
import io.github.lightman314.lightmanscurrency.api.config.options.basic.StringListOption;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.loot.DropRoster;

/**
 * Lightman's config patch behind the Zeni switches (issues #39 and #47):
 * on every server start the loot tier items are re-pinned to the stance
 * the toggles describe - this mod's Zeni coins when {@code zeniDrops} is
 * on, Lightman's stock ids when it is off - with {@code zeniTrades} on
 * Lightman's own vanilla-trader conversion is stood down so
 * {@code VanillaTradeBridge}'s yen-priced pass owns those trades, and this
 * mod's drop roster folds into Lightman's entity droplists so a config
 * written before the roster existed still pays the roster's mobs.
 *
 * <p>The family patcher contract: line-based (Lightman's config carries
 * two hundred lines of comments a full rewrite would destroy), idempotent
 * (the desired value is derived from the toggles every boot, so both
 * stances converge), backup-first (a pristine {@code .bak} beside the
 * file before the first change), and it never touches a key outside its
 * table - an older config missing a key logs a warning and moves on. The
 * roster half is additive and section-aware: only the twelve list keys
 * inside {@code [loot.entities.lists]} gain ids, so admin entries, the
 * comments and the chest lists survive byte for byte.</p>
 *
 * <p>Run policy (issue #47): {@code always} patches on every start,
 * {@code once} patches and then flips {@code lightmansConfigPatch} to
 * {@code off}, {@code off} never opens Lightman's file.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LightmansConfigPatch {

    /** Lightman's config file, under the game directory. */
    static final String CONFIG_FILE = "config/lightmanscurrency-common.txt";

    /** The patcher run modes, in config order (issue #47). */
    static final List<String> PATCH_MODES = List.of("always", "once", "off");

    /** The default patcher run mode (issue #47): the roster reaches every world. */
    static final String DEFAULT_MODE = "always";

    /** The droplist section the roster merges into (issue #47). */
    private static final String ROSTER_SECTION = "[loot.entities.lists]";

    /** File key -&gt; roster tier for Lightman's twelve entity droplists. */
    private static final String[][] ROSTER_KEYS = {
        {"T1", "T1"}, {"T2", "T2"}, {"T3", "T3"},
        {"T4", "T4"}, {"T5", "T5"}, {"T6", "T6"},
        {"BossT1", "BOSS_T1"}, {"BossT2", "BOSS_T2"},
        {"BossT3", "BOSS_T3"}, {"BossT4", "BOSS_T4"},
        {"BossT5", "BOSS_T5"}, {"BossT6", "BOSS_T6"}
    };

    /** One quoted id inside a list value. */
    private static final Pattern QUOTED_ID = Pattern.compile("\"([^\"]*)\"");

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
     * @param suppressChocolate the chocolate suppression switch (default on, issue #51)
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
     * Whether a run mode opens Lightman's file at all (issue #47): only
     * {@code off} stands completely down, leaving Lightman's config - and
     * any admin edit in it - exactly as it is.
     *
     * @param mode the configured run mode
     * @return whether the patch runs for that mode
     */
    static boolean runs(String mode) {
        return !"off".equals(mode);
    }

    /**
     * Whether a run mode turns itself off after a successful pass (issue
     * #47): {@code once} patches this boot and sets the key to {@code off},
     * so the next boot finds Lightman's file exactly as it left it.
     *
     * @param mode the configured run mode
     * @return whether the mode self-disables
     */
    static boolean selfDisables(String mode) {
        return "once".equals(mode);
    }

    /**
     * The roster merge result (issue #47): the lines with this mod's ids
     * folded into Lightman's entity droplists, plus every list found as it
     * now stands - the memory half of the merge, applied to Lightman's own
     * options before the lines go back to disk.
     *
     * @param lines the merged lines, the input instance when unchanged
     * @param lists file key -&gt; merged list, for each list found in the section
     */
    record RosterMerge(List<String> lines, Map<String, List<String>> lists) {
    }

    /**
     * Folds this mod's drop roster into Lightman's entity droplists (issue
     * #47): inside {@code [loot.entities.lists]} only, each of the twelve
     * list lines gains the roster ids it does not already carry. Additive,
     * so admin entries and comments survive; idempotent, so a second pass
     * changes nothing; section-aware, so the chest lists - which share the
     * {@code T1}..{@code T6} key names - are never touched.
     *
     * @param lines the file's lines, in order
     * @return the merged lines and every list found
     */
    static RosterMerge mergeRoster(List<String> lines) {
        List<String> merged = new ArrayList<>(lines);
        Map<String, List<String>> lists = new LinkedHashMap<>();
        Set<String> found = new HashSet<>();
        String section = "";
        boolean sectionSeen = false;
        boolean changed = false;
        for (int index = 0; index < merged.size(); index++) {
            String line = merged.get(index);
            String trimmed = line.trim();
            if (trimmed.startsWith("[")) {
                section = trimmed;
                sectionSeen = sectionSeen || ROSTER_SECTION.equals(section);
                continue;
            }
            if (!ROSTER_SECTION.equals(section)) {
                continue;
            }
            for (String[] pair : ROSTER_KEYS) {
                String prefix = pair[0] + "=";
                if (!trimmed.startsWith(prefix)) {
                    continue;
                }
                found.add(pair[0]);
                int open = trimmed.indexOf('[');
                int close = trimmed.lastIndexOf(']');
                String inner = open >= 0 && close > open
                        ? trimmed.substring(open + 1, close) : null;
                if (inner == null) {
                    DragonMineZLightmans.LOGGER.warn(
                            "Lightman's {} line is not a list; the roster merge "
                                    + "skipped it", pair[0]);
                    break;
                }
                List<String> existing = idsIn(inner);
                if (existing.isEmpty() && !inner.trim().isEmpty()) {
                    DragonMineZLightmans.LOGGER.warn(
                            "Lightman's {} list carries ids this mod cannot parse; "
                                    + "the roster merge skipped it", pair[0]);
                    break;
                }
                List<String> combined = new ArrayList<>(existing);
                Set<String> seen = new HashSet<>(existing);
                for (String id : DropRoster.idsFor(pair[1])) {
                    if (seen.add(id)) {
                        combined.add(id);
                    }
                }
                lists.put(pair[0], combined);
                if (combined.size() != existing.size()) {
                    String indent = line.substring(0, line.length() - trimmed.length());
                    merged.set(index, indent + pair[0] + "=[" + joinIds(combined) + "]"
                            + trimmed.substring(close + 1));
                    changed = true;
                }
                break;
            }
        }
        if (!sectionSeen) {
            DragonMineZLightmans.LOGGER.warn(
                    "Lightman's config carries no {} section; the roster merge "
                            + "skipped it", ROSTER_SECTION);
        } else {
            for (String[] pair : ROSTER_KEYS) {
                if (!found.contains(pair[0])) {
                    DragonMineZLightmans.LOGGER.warn(
                            "Lightman's config carries no {} key in {}; the roster "
                                    + "merge skipped it", pair[0], ROSTER_SECTION);
                }
            }
        }
        return new RosterMerge(changed ? merged : lines, lists);
    }

    /** The quoted ids inside one list value, in the order they appear. */
    private static List<String> idsIn(String inner) {
        List<String> ids = new ArrayList<>();
        Matcher matcher = QUOTED_ID.matcher(inner);
        while (matcher.find()) {
            ids.add(matcher.group(1));
        }
        return ids;
    }

    /** One list value quoted the way Lightman writes his own entries. */
    private static String joinIds(List<String> ids) {
        StringBuilder joined = new StringBuilder();
        for (String id : ids) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append('"').append(id).append('"');
        }
        return joined.toString();
    }

    /**
     * The roster's half that lives in Lightman's memory (issue #47): each
     * list found in the file is set on Lightman's own option, so the merge
     * is live on this very boot - and so his next write of his own file,
     * which always rebuilds from memory, keeps the ids instead of reverting
     * them. Setting a value the option already holds does nothing.
     *
     * @param lists file key -&gt; merged list
     */
    private static void applyRoster(Map<String, List<String>> lists) {
        for (Map.Entry<String, List<String>> entry : lists.entrySet()) {
            StringListOption option = optionFor(entry.getKey());
            if (option == null) {
                continue;
            }
            List<String> current = option.get();
            if (current == null || !current.equals(entry.getValue())) {
                option.set(new ArrayList<>(entry.getValue()));
            }
        }
    }

    /** Lightman's option behind one droplist file key, or null if unknown. */
    private static StringListOption optionFor(String key) {
        return switch (key) {
            case "T1" -> LCConfig.COMMON.entityDropsT1;
            case "T2" -> LCConfig.COMMON.entityDropsT2;
            case "T3" -> LCConfig.COMMON.entityDropsT3;
            case "T4" -> LCConfig.COMMON.entityDropsT4;
            case "T5" -> LCConfig.COMMON.entityDropsT5;
            case "T6" -> LCConfig.COMMON.entityDropsT6;
            case "BossT1" -> LCConfig.COMMON.bossEntityDropsT1;
            case "BossT2" -> LCConfig.COMMON.bossEntityDropsT2;
            case "BossT3" -> LCConfig.COMMON.bossEntityDropsT3;
            case "BossT4" -> LCConfig.COMMON.bossEntityDropsT4;
            case "BossT5" -> LCConfig.COMMON.bossEntityDropsT5;
            case "BossT6" -> LCConfig.COMMON.bossEntityDropsT6;
            default -> null;
        };
    }

    /**
     * One patch pass over Lightman's config (issue #47): the roster merges
     * into memory first, then the stance lines and the merged roster are
     * written back last - Lightman rewrites his own file from memory on
     * every option change, so this mod's file write has to come after his.
     *
     * @param file Lightman's config file
     * @throws IOException when the file cannot be read or written
     */
    private static void patch(Path file) throws IOException {
        List<String> original = Files.readAllLines(file, StandardCharsets.UTF_8);
        RosterMerge merge = mergeRoster(original);
        List<String> patched = patchLines(merge.lines(),
                stance(ServerConfig.zeniDrops(), ServerConfig.zeniTrades(),
                        ServerConfig.suppressChocolateDrops()));
        if (patched == merge.lines() && merge.lines() == original) {
            return;
        }
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        if (!Files.exists(backup)) {
            Files.copy(file, backup);
        }
        applyRoster(merge.lists());
        Files.write(file, patched, StandardCharsets.UTF_8);
        DragonMineZLightmans.LOGGER.info(
                "Re-pinned Lightman's coin config to the pack's stance and "
                        + "drop roster ({})",
                CONFIG_FILE);
    }

    /**
     * Re-pins Lightman's config once the server has started, where both
     * this mod's server config and Lightman's own file are loaded - unless
     * the run policy stands down (issue #47): {@code off} never opens the
     * file, {@code once} patches a single time and then flips the key to
     * {@code off} (an I/O failure leaves the key alone so the next boot
     * retries), and {@code always} patches every boot. Every boot first
     * writes the drop stance it actually loaded (issue #64), so the log
     * documents the config reads without a forensic chain - the line
     * prints regardless of the run policy.
     *
     * @param event the fully started server
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        DragonMineZLightmans.LOGGER.info(
                "Drop stance: zeniEnabled={} dokuro={} pol={} zeniDrops={} "
                        + "humanoidOnly={} chocolate={} antique={} emeralds={} "
                        + "suppressChocolate={} suppressAntique={} "
                        + "dropStatScaling={} patch={}",
                ServerConfig.zeniEnabled(), ServerConfig.dokuroEnabled(),
                ServerConfig.polEnabled(), ServerConfig.zeniDrops(),
                ServerConfig.humanoidDropsOnly(), ServerConfig.chocolateEnabled(),
                ServerConfig.antiqueEnabled(), ServerConfig.emeraldsEnabled(),
                ServerConfig.suppressChocolateDrops(),
                ServerConfig.suppressAntiqueDrops(),
                ServerConfig.dropStatScaling(), ServerConfig.lightmansPatch());
        String mode = ServerConfig.lightmansPatch();
        if (!runs(mode)) {
            return;
        }
        Path file = FMLPaths.GAMEDIR.get().resolve(CONFIG_FILE);
        boolean ran = false;
        try {
            if (Files.exists(file)) {
                patch(file);
                ran = true;
            }
        } catch (IOException exception) {
            DragonMineZLightmans.LOGGER.warn(
                    "Could not patch Lightman's config {}: {}",
                    CONFIG_FILE, exception.toString());
            return;
        }
        if (ran && selfDisables(mode)) {
            ServerConfig.LIGHTMANS_PATCH.set("off");
            DragonMineZLightmans.LOGGER.info(
                    "Lightman's config patch ran once; lightmansConfigPatch is "
                            + "now off ({})",
                    CONFIG_FILE);
        }
    }
}
