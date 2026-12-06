package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the yen table's parse (issue #28): overrides merge across files,
 * non-positive and non-numeric worths are dropped, and files without an
 * {@code overrides} object contribute nothing - an empty table just means
 * every item derives its price from the offer.
 */
class YenPricesTest {

    @Test
    void parsesOverridesAndSkipsJunk() {
        Map<String, Long> target = new HashMap<>();
        YenPrices.parseInto(target, JsonParser.parseString(
                "{\"overrides\": {\"minecraft:diamond\": 25000,"
                        + " \"minecraft:fern\": 80,"
                        + " \"minecraft:cookie\": 0,"
                        + " \"minecraft:kelp\": \"many\"}}"));
        assertEquals(25_000L, target.get("minecraft:diamond"));
        assertEquals(80L, target.get("minecraft:fern"));
        assertNull(target.get("minecraft:cookie"), "non-positive worths are skipped");
        assertNull(target.get("minecraft:kelp"), "non-numbers are skipped");
    }

    @Test
    void filesWithoutOverridesContributeNothing() {
        Map<String, Long> target = new HashMap<>();
        YenPrices.parseInto(target, JsonParser.parseString("{}"));
        YenPrices.parseInto(target, JsonParser.parseString("[1, 2]"));
        YenPrices.parseInto(target, JsonParser.parseString("{\"overrides\": 5}"));
        YenPrices.parseInto(target, null);
        assertTrue(target.isEmpty());
    }

    @Test
    void filesMergeIntoOneTable() {
        Map<String, Long> target = new HashMap<>();
        YenPrices.parseInto(target, JsonParser.parseString(
                "{\"overrides\": {\"minecraft:sand\": 25}}"));
        YenPrices.parseInto(target, JsonParser.parseString(
                "{\"overrides\": {\"minecraft:diamond\": 25000}}"));
        assertEquals(2, target.size());
        assertEquals(25L, target.get("minecraft:sand"));
        assertEquals(25_000L, target.get("minecraft:diamond"));
    }
}
