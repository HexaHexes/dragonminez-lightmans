package org.bitwisemadness.dragonminezlightmans.display;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Pins the worth-line plurals (issue #22): every rename key in the lang
 * file has a {@code .plural} entry, the two sets match one to one at the
 * twenty keys of the three ladders (six standard, six chocolate, eight
 * antique), and each plural reads the same as its singular - the pack
 * names are mass nouns ("Worth 9 Copper Zeni"), correct at any count.
 */
class RenamePluralTest {

    private static final String PREFIX = "dragonminez_lightmans.rename.";

    private static JsonObject lang() {
        try (InputStream stream = RenamePluralTest.class
                .getResourceAsStream("/assets/dragonminez_lightmans/lang/en_us.json")) {
            if (stream == null) {
                throw new IllegalStateException("shipped lang file is missing");
            }
            return JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("cannot read the lang file", exception);
        }
    }

    private static Set<String> keys(JsonObject lang, boolean plural) {
        return lang.keySet().stream()
                .filter(key -> key.startsWith(PREFIX))
                .filter(key -> key.endsWith(".plural") == plural)
                .collect(Collectors.toSet());
    }

    @Test
    void everyRenameKeyHasExactlyOnePluralEntry() {
        JsonObject lang = lang();
        Set<String> renames = keys(lang, false);
        Set<String> plurals = keys(lang, true);

        assertEquals(20, renames.size(),
                "six standard, six chocolate and eight antique rename keys");
        assertEquals(renames.stream()
                .map(key -> key + ".plural")
                .collect(Collectors.toSet()),
                plurals, "the plural set must mirror the rename set 1:1");
    }

    @Test
    void everyPluralReadsTheSameAsItsSingularAtAnyCount() {
        JsonObject lang = lang();
        List<String> renames = keys(lang, false).stream().sorted()
                .collect(Collectors.toList());
        assertFalse(renames.isEmpty());

        for (String key : renames) {
            String singular = lang.get(key).getAsString();
            String plural = lang.get(key + ".plural").getAsString();
            assertTrue(!plural.isBlank(), "plural must not be blank: " + key);
            assertEquals(singular, plural,
                    "the pack names are mass nouns: " + key);
        }
    }
}
