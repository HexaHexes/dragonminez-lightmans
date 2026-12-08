package org.bitwisemadness.dragonminezlightmans.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Pins the storage forms (issues #21 and #72) by reading everything this
 * mod ships: the seventy-two recipes with Lightman's craft ratios (nine
 * coins per pile, four piles per block, full uncraft chain), the
 * thirty-six worth-preserving loot tables, the three convention tags as
 * exact sets, the blockstates and item models that reuse Lightman's stock
 * art, and the lang names - plus a sweep asserting every referenced id
 * stays inside this mod's three chains.
 */
class StorageFormsTest {

    private static final String NS = "dragonminez_lightmans";
    private static final List<String> CHAINS =
            List.of("zeni", "pol", "dokuro");
    private static final List<String> TIERS = List.of(
            "copper", "iron", "gold", "emerald", "diamond", "netherite");

    private static String coin(String chain, String tier) {
        return NS + ":" + chain + "_" + tier;
    }

    private static String pile(String chain, String tier) {
        return NS + ":" + chain + "_coinpile_" + tier;
    }

    private static String block(String chain, String tier) {
        return NS + ":" + chain + "_coinblock_" + tier;
    }

    private static Set<String> expectedStorageIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                ids.add(pile(chain, tier));
                ids.add(block(chain, tier));
            }
        }
        return ids;
    }

    private static Set<String> expectedBlockIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                ids.add(block(chain, tier));
            }
        }
        return ids;
    }

    private static Set<String> expectedCoinIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                ids.add(coin(chain, tier));
            }
        }
        return ids;
    }

    private static JsonObject json(String path) {
        try (InputStream stream = StorageFormsTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "shipped resource must exist: " + path);
            return JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("cannot read " + path, exception);
        }
    }

    private static List<String> listing(String directory) {
        URL url = StorageFormsTest.class.getResource(directory);
        assertNotNull(url, "shipped directory must exist: " + directory);
        String[] names = new File(url.getPath()).list();
        assertNotNull(names, "shipped directory must be listable: " + directory);
        return Arrays.stream(names)
                .filter(name -> name.endsWith(".json"))
                .sorted()
                .collect(Collectors.toList());
    }

    private static Set<String> idSet(String tagPath) {
        Set<String> ids = new LinkedHashSet<>();
        for (var value : json(tagPath).getAsJsonArray("values")) {
            ids.add(value.getAsString());
        }
        return ids;
    }

    @Test
    void everyChainTierHasTheFourRecipeShapes() {
        int total = 0;
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                String coin = coin(chain, tier);
                String pile = pile(chain, tier);
                String block = block(chain, tier);
                String dir = "/data/" + NS + "/recipes/coins/";

                JsonObject fromCoin = json(dir + chain + "_coinpile_" + tier
                        + "_from_coin.json");
                assertEquals("minecraft:crafting_shapeless",
                        fromCoin.get("type").getAsString());
                JsonArray ingredients = fromCoin.getAsJsonArray("ingredients");
                assertEquals(9, ingredients.size(),
                        "a pile costs nine coins");
                for (var ingredient : ingredients) {
                    assertEquals(coin, ingredient.getAsJsonObject()
                            .get("item").getAsString());
                }
                JsonObject pileResult = fromCoin.getAsJsonObject("result");
                assertEquals(pile, pileResult.get("item").getAsString());
                assertFalse(pileResult.has("count"),
                        "a single pile is the default result count");

                JsonObject fromPile = json(dir + chain + "_" + tier
                        + "_from_pile.json");
                assertEquals(1, fromPile.getAsJsonArray("ingredients").size());
                assertEquals(pile, fromPile.getAsJsonArray("ingredients")
                        .get(0).getAsJsonObject().get("item").getAsString());
                JsonObject coinResult = fromPile.getAsJsonObject("result");
                assertEquals(coin, coinResult.get("item").getAsString());
                assertEquals(9, coinResult.get("count").getAsInt(),
                        "uncrafting a pile returns its nine coins");

                JsonObject blockFromPile = json(dir + chain + "_coinblock_"
                        + tier + "_from_pile.json");
                assertEquals("minecraft:crafting_shaped",
                        blockFromPile.get("type").getAsString());
                assertEquals("xx", blockFromPile.getAsJsonArray("pattern")
                        .get(0).getAsString());
                assertEquals("xx", blockFromPile.getAsJsonArray("pattern")
                        .get(1).getAsString());
                assertEquals(pile, blockFromPile.getAsJsonObject("key")
                        .getAsJsonObject("x").get("item").getAsString());
                assertEquals(block, blockFromPile.getAsJsonObject("result")
                        .get("item").getAsString());
                assertTrue(blockFromPile.get("show_notification")
                        .getAsBoolean());

                JsonObject pileFromBlock = json(dir + chain + "_coinpile_"
                        + tier + "_from_block.json");
                assertEquals(1, pileFromBlock.getAsJsonArray("ingredients")
                        .size());
                assertEquals(block, pileFromBlock.getAsJsonArray("ingredients")
                        .get(0).getAsJsonObject().get("item").getAsString());
                JsonObject uncraftResult = pileFromBlock
                        .getAsJsonObject("result");
                assertEquals(pile, uncraftResult.get("item").getAsString());
                assertEquals(4, uncraftResult.get("count").getAsInt(),
                        "uncrafting a block returns its four piles");
                total += 4;
            }
        }
        assertEquals(72, total, "every chain and tier ships four recipes");
        assertEquals(72, listing("/data/" + NS + "/recipes/coins").size(),
                "no stray recipe files");
    }

    @Test
    void everyLootTablePopsWorthPreservingCoins() {
        int total = 0;
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                String coin = coin(chain, tier);
                String dir = "/data/" + NS
                        + "/loot_tables/blocks/falling/";
                for (var entry : List.of(
                        new String[] {chain + "_coinpile_" + tier, "9.0"},
                        new String[] {chain + "_coinblock_" + tier, "36.0"})) {
                    JsonObject table = json(dir + entry[0] + ".json");
                    assertEquals("minecraft:empty",
                            table.get("type").getAsString());
                    JsonObject pool = table.getAsJsonArray("pools")
                            .get(0).getAsJsonObject();
                    assertEquals(Double.parseDouble(entry[1]),
                            pool.get("rolls").getAsDouble());
                    assertEquals(coin, pool.getAsJsonArray("entries")
                            .get(0).getAsJsonObject().get("name")
                            .getAsString());
                    assertEquals(NS + ":blocks/falling/" + entry[0],
                            table.get("random_sequence").getAsString());
                    total++;
                }
            }
        }
        assertEquals(36, total, "one loot table per storage form");
        assertEquals(36,
                listing("/data/" + NS + "/loot_tables/blocks/falling")
                        .size(),
                "no stray loot tables");
    }

    @Test
    void everyTagFollowsTheStockConventions() {
        assertEquals(expectedStorageIds(),
                idSet("/data/minecraft/tags/blocks/mineable/pickaxe.json"),
                "every storage form mines with a pickaxe");
        assertEquals(expectedBlockIds(),
                idSet("/data/minecraft/tags/blocks/beacon_base_blocks.json"),
                "every block of coins is a beacon base, as Lightman's are");
        Set<String> goldStorage = new LinkedHashSet<>();
        goldStorage.add(pile("zeni", "gold"));
        goldStorage.add(block("zeni", "gold"));
        goldStorage.add(pile("pol", "gold"));
        goldStorage.add(block("pol", "gold"));
        goldStorage.add(pile("dokuro", "gold"));
        goldStorage.add(block("dokuro", "gold"));
        assertEquals(goldStorage,
                idSet("/data/minecraft/tags/items/piglin_loved.json"),
                "only the gold forms are piglin-loved, as Lightman's are");
    }

    @Test
    void everyBlockstateAndItemModelReusesTheStockArt() {
        for (String chain : CHAINS) {
            for (String tier : TIERS) {
                String assetDir = "/assets/" + NS + "/";
                JsonObject pileState = json(assetDir + "blockstates/"
                        + chain + "_coinpile_" + tier + ".json");
                JsonObject variants = pileState.getAsJsonObject("variants");
                assertEquals(8, variants.size(),
                        "four facings, waterlogged or not");
                String pileModel = "lightmanscurrency:block/coinpile_" + tier;
                assertEquals(pileModel, variants
                        .getAsJsonObject("facing=north,waterlogged=false")
                        .get("model").getAsString());
                assertEquals(90, variants
                        .getAsJsonObject("facing=east,waterlogged=false")
                        .get("y").getAsInt());
                assertEquals(180, variants
                        .getAsJsonObject("facing=south,waterlogged=false")
                        .get("y").getAsInt());
                assertEquals(270, variants
                        .getAsJsonObject("facing=west,waterlogged=false")
                        .get("y").getAsInt());

                JsonObject blockState = json(assetDir + "blockstates/"
                        + chain + "_coinblock_" + tier + ".json");
                assertEquals("lightmanscurrency:block/coinblock_" + tier,
                        blockState.getAsJsonObject("variants")
                                .getAsJsonObject("").get("model")
                                .getAsString());

                JsonObject pileItem = json(assetDir + "models/item/"
                        + chain + "_coinpile_" + tier + ".json");
                assertEquals("minecraft:item/generated",
                        pileItem.get("parent").getAsString());
                assertEquals("lightmanscurrency:item/coinpile_" + tier,
                        pileItem.getAsJsonObject("textures")
                                .get("layer0").getAsString());

                JsonObject blockItem = json(assetDir + "models/item/"
                        + chain + "_coinblock_" + tier + ".json");
                assertEquals("lightmanscurrency:block/coinblock_" + tier,
                        blockItem.get("parent").getAsString());
            }
        }
        assertEquals(36, listing("/assets/" + NS + "/blockstates").size(),
                "one blockstate per storage block");
    }

    @Test
    void everyBlockHasItsLangNameAndPlural() {
        JsonObject lang = json("/assets/" + NS + "/lang/en_us.json");
        for (String chain : CHAINS) {
            String chainName = Character.toUpperCase(chain.charAt(0))
                    + chain.substring(1);
            for (String tier : TIERS) {
                String tierName = Character.toUpperCase(tier.charAt(0))
                        + tier.substring(1);
                String pileKey = "block." + NS + "." + chain + "_coinpile_"
                        + tier;
                String blockKey = "block." + NS + "." + chain + "_coinblock_"
                        + tier;
                assertEquals(tierName + " " + chainName + " Pile",
                        lang.get(pileKey).getAsString());
                assertEquals(tierName + " " + chainName + " Piles",
                        lang.get(pileKey + ".plural").getAsString());
                assertEquals("Block of " + tierName + " " + chainName,
                        lang.get(blockKey).getAsString());
                assertEquals("Blocks of " + tierName + " " + chainName,
                        lang.get(blockKey + ".plural").getAsString());
            }
        }
    }

    @Test
    void everyReferencedIdStaysInsideTheThreeChains() {
        Set<String> storage = new LinkedHashSet<>();
        Set<String> coins = new LinkedHashSet<>();
        for (String file : listing("/data/" + NS + "/recipes/coins")) {
            JsonObject recipe = json("/data/" + NS + "/recipes/coins/" + file);
            collectIds(recipe.getAsJsonObject("result"), storage, coins);
            if (recipe.has("ingredients")) {
                for (var ingredient : recipe.getAsJsonArray("ingredients")) {
                    collectIds(ingredient.getAsJsonObject(), storage, coins);
                }
            }
            if (recipe.has("key")) {
                collectIds(recipe.getAsJsonObject("key")
                        .getAsJsonObject("x"), storage, coins);
            }
        }
        for (String file : listing(
                "/data/" + NS + "/loot_tables/blocks/falling")) {
            JsonObject table = json("/data/" + NS
                    + "/loot_tables/blocks/falling/" + file);
            JsonObject entry = table.getAsJsonArray("pools").get(0)
                    .getAsJsonObject().getAsJsonArray("entries").get(0)
                    .getAsJsonObject();
            collectIds(entry, storage, coins);
        }
        assertEquals(expectedStorageIds(), storage,
                "every storage id is one of this mod's thirty-six");
        assertEquals(expectedCoinIds(), coins,
                "every other referenced id is one of this mod's eighteen coins");
    }

    private static void collectIds(JsonObject holder, Set<String> storage,
            Set<String> coins) {
        if (!holder.has("item")) {
            return;
        }
        String id = holder.get("item").getAsString();
        if (id.contains("coinpile") || id.contains("coinblock")) {
            storage.add(id);
        } else {
            coins.add(id);
        }
    }
}
