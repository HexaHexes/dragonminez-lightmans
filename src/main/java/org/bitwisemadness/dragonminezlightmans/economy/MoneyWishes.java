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
     * @return the merged lists - {@code current} itself when already merged
     */
    public static Map<String, List<Wish>> merge(Map<String, List<Wish>> current,
            ResourceManager resources) {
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
                collect(current, additions, files.get(id));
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
     * Reads one shipped file and stages its wishes per dragon, skipping
     * every name the current lists (or an earlier file) already carry.
     *
     * @param current  DragonMine Z's wish lists after its own merge
     * @param additions dragon -&gt; new wishes, accumulated across files
     * @param resource  the shipped file to read
     * @throws IOException resource or parse failure, logged per file
     */
    private static void collect(Map<String, List<Wish>> current,
            Map<String, List<Wish>> additions, Resource resource) throws IOException {
        try (Reader reader = new InputStreamReader(resource.open(),
                StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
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
