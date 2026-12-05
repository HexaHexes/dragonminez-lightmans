package org.bitwisemadness.dragonminezlightmans.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pins the shipped tag defaults (issue #3) straight from the classpath
 * resources: both files parse, carry the counts and the vanilla rulings -
 * zombies and pillagers keep paying, slimes, silverfish and the ender
 * dragon stop - and every Frieza entry sits inside the humanoid gate,
 * without a game runtime.
 */
class TagDefaultsTest {

    private static final String HUMANOID =
            "/data/dragonminez_lightmans/tags/entity_types/coin_drop_humanoids.json";
    private static final String FRIEZA =
            "/data/dragonminez_lightmans/tags/entity_types/frieza_forces.json";

    @Test
    void humanoidTagCarriesTheRosterAndTheVanillaDefaults() throws IOException {
        List<String> values = readValues(HUMANOID);
        assertEquals(472, values.size());
        assertEquals(472, new HashSet<>(values).size(), "duplicate tag entry");
        assertTrue(values.contains("minecraft:zombie"), "zombies keep paying");
        assertTrue(values.contains("minecraft:pillager"), "pillagers keep paying");
        assertFalse(values.contains("minecraft:slime"), "slimes stop paying");
        assertFalse(values.contains("minecraft:silverfish"), "silverfish stop paying");
        assertFalse(values.contains("minecraft:creeper"), "creepers stop paying");
        assertFalse(values.contains("minecraft:ender_dragon"), "the dragon stops paying");
        assertTrue(values.contains("dragonminez:bandit"), "DMZ roster missing");
        assertTrue(values.contains("dmzsparking:saga_beerus"), "Sparking roster missing");
    }

    @Test
    void friezaTagIsASubsetOfTheHumanoidTag() throws IOException {
        Set<String> humanoids = new HashSet<>(readValues(HUMANOID));
        List<String> frieza = readValues(FRIEZA);
        assertEquals(27, frieza.size());
        assertEquals(27, new HashSet<>(frieza).size(), "duplicate tag entry");
        for (String id : frieza) {
            assertTrue(humanoids.contains(id), "Frieza entry outside the humanoid gate: " + id);
        }
        assertTrue(frieza.contains("dragonminez:saga_friezasoldier01"));
        assertTrue(frieza.contains("dragonminez:saga_king_cold"));
        assertTrue(frieza.contains("dmzsparking:saga_u6_frost"));
        // The FrostCrew skin variants are not entity types - never tag entries.
        assertFalse(frieza.contains("dragonminez:saga_friezasoldier02_1"));
    }

    private static List<String> readValues(String resource) throws IOException {
        try (InputStream stream = TagDefaultsTest.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("missing classpath resource " + resource);
            }
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject tag = JsonParser.parseString(text).getAsJsonObject();
            JsonArray values = tag.getAsJsonArray("values");
            List<String> ids = new java.util.ArrayList<>();
            values.forEach(value -> ids.add(value.getAsString()));
            return ids;
        }
    }
}
