package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the shipped money wishes (issue #19): one currency wish per dragon,
 * each a single {@code item_list_wish} stack whose count times the pack's
 * ladder value equals the intended lore amount, every stack at or under the
 * 64-coin cap - and every name and description key present in the lang file.
 */
class MoneyWishesTest {

    /** The pack's ladder, every chain: one step up is worth a hundred. */
    private static final Map<String, Long> LADDER = Map.of(
            "copper", 1L,
            "iron", 100L,
            "gold", 10_000L,
            "emerald", 1_000_000L,
            "diamond", 100_000_000L,
            "netherite", 10_000_000_000L);

    private static JsonObject resource(String path) throws IOException {
        try (InputStream stream = MoneyWishesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "shipped resource must exist: " + path);
            return JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    private static JsonObject wishFile(String set) throws IOException {
        return resource("/data/dragonminez_lightmans/dragonballs/" + set
                + "/definitions/wishes.json");
    }

    @Test
    void shenronWishesForOneMillionZeniAsOneEmeraldCoin() throws IOException {
        assertWish("earth", "shenron", "lightmanscurrency:coin_emerald", 1,
                1_000_000L, "wish.shenron.money.name");
    }

    @Test
    void porungaWishesForThreeHundredThousandDokuroAsThirtyGoldCoins()
            throws IOException {
        assertWish("namek", "porunga", "dragonminez_lightmans:dokuro_gold", 30,
                300_000L, "wish.porunga.money.name");
    }

    @Test
    void daimaWishesForOneHundredThousandDokuroAsTenGoldCoins()
            throws IOException {
        assertWish("demon", "porunga_daima", "dragonminez_lightmans:dokuro_gold",
                10, 100_000L, "wish.porunga_daima.money.name");
    }

    @Test
    void everyShippedStackStaysWithinTheCoinCap() throws IOException {
        for (String set : List.of("earth", "namek", "demon")) {
            for (var wish : wishFile(set).getAsJsonArray("wishes")) {
                for (var stack : wish.getAsJsonObject().getAsJsonArray("items")) {
                    int count = stack.getAsJsonObject().get("count").getAsInt();
                    assertTrue(count <= 64,
                            set + " stack must fit one item stack: " + stack);
                }
            }
        }
    }

    @Test
    void everyWishKeyHasALangEntry() throws IOException {
        JsonObject lang = resource("/assets/dragonminez_lightmans/lang/en_us.json");
        for (String set : List.of("earth", "namek", "demon")) {
            for (var wish : wishFile(set).getAsJsonArray("wishes")) {
                JsonObject entry = wish.getAsJsonObject();
                for (String key : List.of("name", "description")) {
                    String translation = entry.get(key).getAsString();
                    assertTrue(lang.has(translation)
                            && !lang.get(translation).getAsString().isBlank(),
                            "lang must carry " + translation);
                }
            }
        }
    }

    private static void assertWish(String set, String dragon, String itemId,
            int count, long amount, String nameKey) throws IOException {
        JsonObject file = wishFile(set);
        assertEquals(dragon, file.get("dragon").getAsString());
        var wishes = file.getAsJsonArray("wishes");
        assertEquals(1, wishes.size(), "one currency wish per dragon");
        JsonObject wish = wishes.get(0).getAsJsonObject();
        assertEquals("item_list_wish", wish.get("type").getAsString());
        assertEquals(nameKey, wish.get("name").getAsString());
        var items = wish.getAsJsonArray("items");
        assertEquals(1, items.size(), "one stack keeps the decomposition trivial");
        JsonObject stack = items.get(0).getAsJsonObject();
        assertEquals(itemId, stack.get("itemId").getAsString());
        assertEquals(count, stack.get("count").getAsInt());
        String material = itemId.substring(itemId.lastIndexOf('_') + 1);
        Long step = LADDER.get(material);
        assertNotNull(step, "unknown ladder material: " + material);
        assertEquals(amount, step * count,
                "count times the ladder step must equal the lore amount");
    }
}
