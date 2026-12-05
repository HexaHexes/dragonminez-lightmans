package org.bitwisemadness.dragonminezlightmans.currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/**
 * Pins the x100 file patch (issue #25): ladder chains get every non-base
 * rate re-pinned, the emeralds chain's vanilla block rate survives, and a
 * second pass reports no change so the reload hook can never recurse.
 */
class LadderStepPatcherTest {

    private static final String SAMPLE = "{"
            + "\"Chains\":["
            + "{\"chain\":\"main\",\"CoreChain\":["
            + "{\"Coin\":\"lightmanscurrency:coin_copper\"},"
            + "{\"Coin\":\"lightmanscurrency:coin_iron\",\"exchangeRate\":10},"
            + "{\"Coin\":\"lightmanscurrency:coin_gold\",\"exchangeRate\":10},"
            + "{\"Coin\":\"lightmanscurrency:coin_emerald\",\"exchangeRate\":10},"
            + "{\"Coin\":\"lightmanscurrency:coin_diamond\",\"exchangeRate\":10},"
            + "{\"Coin\":\"lightmanscurrency:coin_netherite\",\"exchangeRate\":10}]},"
            + "{\"chain\":\"emeralds\",\"CoreChain\":["
            + "{\"Coin\":\"minecraft:emerald\"},"
            + "{\"Coin\":\"minecraft:emerald_block\",\"exchangeRate\":9}]},"
            + "{\"chain\":\"dokuro\",\"CoreChain\":["
            + "{\"Coin\":\"dragonminez_lightmans:dokuro_copper\"},"
            + "{\"Coin\":\"dragonminez_lightmans:dokuro_iron\",\"exchangeRate\":100},"
            + "{\"Coin\":\"dragonminez_lightmans:dokuro_gold\",\"exchangeRate\":100}]},"
            + "{\"chain\":\"no_core\"}]}";

    private static JsonObject sample() {
        return JsonParser.parseString(SAMPLE).getAsJsonObject();
    }

    private static int rate(JsonObject root, String chain, int tier) {
        for (var element : root.getAsJsonArray("Chains")) {
            JsonObject candidate = element.getAsJsonObject();
            if (!chain.equals(candidate.get("chain").getAsString())) {
                continue;
            }
            JsonArray core = candidate.getAsJsonArray("CoreChain");
            return core.get(tier).getAsJsonObject().get("exchangeRate").getAsInt();
        }
        throw new AssertionError("chain not found: " + chain);
    }

    @Test
    void ladderChainsGetPinnedToThePackStep() {
        JsonObject root = sample();
        assertTrue(LadderStepPatcher.patch(root), "an x10 file must report a change");
        assertEquals(100, rate(root, "main", 1));
        assertEquals(100, rate(root, "main", 5));
        assertEquals(100, rate(root, "dokuro", 1), "already-pinned rates stay put");
    }

    @Test
    void theVanillaBlockRateAndBaseEntriesSurvive() {
        JsonObject root = sample();
        LadderStepPatcher.patch(root);
        // Emeralds has two core entries: no steps, block stays x9.
        assertEquals(9, rate(root, "emeralds", 1));
        for (var element : root.getAsJsonArray("Chains")) {
            JsonObject chain = element.getAsJsonObject();
            if (!chain.has("CoreChain")) {
                continue;
            }
            JsonObject base = chain.getAsJsonArray("CoreChain")
                    .get(0).getAsJsonObject();
            assertFalse(base.has("exchangeRate"),
                    "base entries never gain a rate: " + chain.get("chain"));
        }
    }

    @Test
    void aPinnedFileReportsNoChange() {
        JsonObject root = sample();
        assertTrue(LadderStepPatcher.patch(root));
        assertFalse(LadderStepPatcher.patch(root), "second pass must be a no-op");
    }

    @Test
    void aFileWithoutChainsIsLeftAlone() {
        assertFalse(LadderStepPatcher.patch(JsonParser.parseString("{}")
                .getAsJsonObject()));
    }
}
