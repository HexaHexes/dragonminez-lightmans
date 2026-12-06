package org.bitwisemadness.dragonminezlightmans.economy;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.bitwisemadness.dragonminezlightmans.DragonMineZLightmans;

/**
 * The yen override table (issue #28): datapack-loaded {@code item id ->
 * worth in chain units} entries for items whose price must differ from the
 * offer-derived figure - the wandering trader's absurd flora prices, the
 * dual-direction conflicts (wool, dye, string, coal, flint, glowstone),
 * the one-emerald diamond, and this pack's own goods. One override per
 * item, applied to both trade directions (buys at full worth, sells at
 * worth x 500/800).
 *
 * <p>Loaded from {@code data/<ns>/price_table/*.json} on every server data
 * reload, so a pack can retune a price without a code change; an empty
 * table (before the first reload, or a pack that ships none) simply means
 * every item derives its worth from the offer, which is the correct
 * default. The parse step is pure and unit-tested; the listener half is
 * Forge plumbing.</p>
 */
@Mod.EventBusSubscriber(modid = DragonMineZLightmans.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YenPrices extends SimpleJsonResourceReloadListener {

    /** The datapack root: {@code data/<ns>/price_table/<file>.json}. */
    public static final String ROOT = "price_table";

    /** The shared instance the reload event registers. */
    public static final YenPrices INSTANCE = new YenPrices();

    private volatile Map<String, Long> overrides = Map.of();

    private YenPrices() {
        super(new Gson(), ROOT);
    }

    /** Registers the table with server data reloads (mod constructor path). */
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /**
     * The override worth for one item, or {@code null} when the item has
     * no entry (derive its price from the offer instead).
     *
     * @param item the item to price
     * @return the override in chain units, or null for none
     */
    public static Long overrideFor(Item item) {
        if (item == null) {
            return null;
        }
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(item);
        return id == null ? null : INSTANCE.overrides.get(id.toString());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map,
            net.minecraft.server.packs.resources.ResourceManager resourceManager,
            ProfilerFiller profiler) {
        Map<String, Long> parsed = new HashMap<>();
        for (JsonElement file : map.values()) {
            parseInto(parsed, file);
        }
        overrides = Map.copyOf(parsed);
        DragonMineZLightmans.LOGGER.info("Loaded {} yen price override(s)", parsed.size());
    }

    /**
     * Merges one price-table file's entries into the target map - the pure
     * half, unit-tested without a resource manager. Files that are not
     * objects, or carry no {@code overrides} object, contribute nothing.
     *
     * @param target the running override map, modified in place
     * @param file   one parsed price-table file
     */
    static void parseInto(Map<String, Long> target, JsonElement file) {
        if (file == null || !file.isJsonObject()) {
            return;
        }
        JsonObject root = file.getAsJsonObject();
        JsonElement overrides = root.get("overrides");
        if (overrides == null || !overrides.isJsonObject()) {
            return;
        }
        for (Map.Entry<String, JsonElement> entry : overrides.getAsJsonObject().entrySet()) {
            JsonElement value = entry.getValue();
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                long worth = value.getAsLong();
                if (worth > 0L) {
                    target.put(entry.getKey(), worth);
                }
            }
        }
    }
}
