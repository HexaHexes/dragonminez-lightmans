package org.bitwisemadness.dragonminezlightmans.economy;

import com.dragonminez.common.util.gson.GsonUtils;
import com.dragonminez.common.wish.Wish;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;
import org.bitwisemadness.dragonminezlightmans.currency.CurrencyChainSpec;

/**
 * The money wishes (issue #19): one currency wish per dragon, shipped as
 * JSON under this mod's own {@code data/dragonminez_lightmans/dragonballs/}
 * root and merged into DragonMine Z's wish lists at the merge point.
 *
 * <p>DragonMine Z seeds its lists from filesystem packs and then lets the
 * world's own {@code <world>/dragonminez/wishes/*.json} files replace them
 * per dragon - its datapack root is never consulted for wishes - so a
 * shipped file alone can never reach the three dragons that matter. The
 * merge therefore runs <em>after</em> that replacement (see
 * {@code WishMergeMixin}) and appends each entry only when its wish name is
 * not already in the list, which keeps it idempotent across the reload
 * command's re-reads and immune to double-application. Off behind the
 * {@code moneyWishesEnabled} toggle, DragonMine Z's lists load stock.</p>
 */
public final class MoneyWishes {

    /** The directory under this mod's namespace that holds the shipped wish files. */
    private static final String DIRECTORY = "dragonballs";

    private MoneyWishes() {
    }

    /**
     * Merges this mod's shipped money wishes into a wish-list map.
     *
     * <p>Returns the given map untouched when nothing needs adding, so the
     * caller can compare identities and skip the registry write.</p>
     *
     * @param current   DragonMine Z's wish lists after its own merge
     * @param resources the server's resource manager, where this mod's
     *                  shipped files live
     * @param ownZeni   whether grants pay this mod's Zeni coins instead of
     *                  Lightman's standard coins (issue #39)
     * @return the merged lists - {@code current} itself when already merged
     */
    public static Map<String, List<Wish>> merge(Map<String, List<Wish>> current,
            ResourceManager resources, boolean ownZeni) {
        Map<ResourceLocation, Resource> files = resources.listResources(DIRECTORY,
                id -> DragonMineZLightmans.MOD_ID.equals(id.getNamespace())
                        && id.getPath().endsWith(".json"));
        if (files.isEmpty()) {
            return current;
        }
        List<ResourceLocation> sorted = new ArrayList<>(files.keySet());
        sorted.sort(Comparator.comparing(ResourceLocation::toString));
        Map<String, List<Wish>> additions = new LinkedHashMap<>();
        for (ResourceLocation id : sorted) {
            try {
                collect(current, additions, files.get(id), ownZeni);
            } catch (Exception exception) {
                DragonMineZLightmans.LOGGER.warn(
                        "Could not read money wishes from {}: {}",
                        id, exception.toString());
            }
        }
        if (additions.isEmpty()) {
            return current;
        }
        Map<String, List<Wish>> merged = new LinkedHashMap<>(current);
        additions.forEach((dragon, wishes) -> {
            List<Wish> combined = new ArrayList<>(merged.getOrDefault(dragon, List.of()));
            combined.addAll(wishes);
            merged.put(dragon, combined);
        });
        return merged;
    }

    /**
     * Rewrites Lightman's standard coin ids in one shipped file to this
     * mod's Zeni coins, tier for tier (issue #39). Only main-chain ids on
     * the six ladder tiers move; chocolate, antique or unknown ids pass
     * through untouched.
     *
     * @param root the parsed shipped file, mutated in place
     */
    private static void remapToOwnZeni(JsonObject root) {
        String stockPrefix = "lightmanscurrency:coin_";
        String ownPrefix = DragonMineZLightmans.MOD_ID + ":zeni_";
        JsonArray wishes = root.getAsJsonArray("wishes");
        if (wishes == null) {
            return;
        }
        for (JsonElement wish : wishes) {
            if (!wish.isJsonObject()) {
                continue;
            }
            JsonElement items = wish.getAsJsonObject().get("items");
            if (items == null || !items.isJsonArray()) {
                continue;
            }
            for (JsonElement entry : items.getAsJsonArray()) {
                if (!entry.isJsonObject()) {
                    continue;
                }
                JsonObject item = entry.getAsJsonObject();
                if (!item.has("itemId")) {
                    continue;
                }
                String id = item.get("itemId").getAsString();
                if (id.startsWith(stockPrefix) && CurrencyChainSpec.TIERS
                        .contains(id.substring(stockPrefix.length()))) {
                    item.addProperty("itemId",
                            ownPrefix + id.substring(stockPrefix.length()));
                }
            }
        }
    }

    /**
     * Reads one shipped file and stages its wishes per dragon, skipping
     * every name the current lists (or an earlier file) already carry.
     *
     * @param current  DragonMine Z's wish lists after its own merge
     * @param additions dragon -&gt; new wishes, accumulated across files
     * @param resource  the shipped file to read
     * @param ownZeni   whether Lightman's coin ids in the file resolve to
     *                  this mod's Zeni coins instead (issue #39)
     * @throws IOException resource or parse failure, logged per file
     */
    private static void collect(Map<String, List<Wish>> current,
            Map<String, List<Wish>> additions, Resource resource,
            boolean ownZeni) throws IOException {
        try (Reader reader = new InputStreamReader(resource.open(),
                StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (ownZeni) {
                remapToOwnZeni(root);
            }
            String dragon = root.get("dragon").getAsString();
            JsonArray wishes = root.getAsJsonArray("wishes");
            if (dragon == null || wishes == null) {
                return;
            }
            Set<String> taken = current.getOrDefault(dragon, List.of()).stream()
                    .map(Wish::getName).collect(Collectors.toSet());
            List<Wish> target = additions.computeIfAbsent(dragon, key -> new ArrayList<>());
            for (JsonElement element : wishes) {
                Wish wish = GsonUtils.GSON.fromJson(element, Wish.class);
                // taken.add doubles as the guard: it reports whether the
                // name was already present, in the lists or in an earlier file.
                if (wish == null || wish.getName() == null
                        || !taken.add(wish.getName())) {
                    continue;
                }
                target.add(wish);
            }
            if (target.isEmpty()) {
                additions.remove(dragon);
            }
        }
    }
}
