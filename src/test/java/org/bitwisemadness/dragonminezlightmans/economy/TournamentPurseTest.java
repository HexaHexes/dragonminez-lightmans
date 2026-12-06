package org.bitwisemadness.dragonminezlightmans.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the tournament purse resolution (issue #18): the `id=amount`
 * config parse with its malformed entries skipped, the explicit-entry
 * rule, and the approved star-scaled fallback for tournaments the pack
 * has never heard of.
 */
class TournamentPurseTest {

    @Test
    void parseKeepsValidEntriesAndSkipsJunk() {
        List<String> entries = new ArrayList<>(List.of(
                "otherworld=25000000",
                " budokai = 10000000 ",
                "broken",
                "x=y",
                "=500",
                "negative=-1",
                "unparsable=many"));
        entries.add(null);
        Map<String, Long> parsed = TournamentPurse.parse(entries);
        assertEquals(2, parsed.size(), "only well-formed entries survive");
        assertEquals(25_000_000L, parsed.get("otherworld"));
        assertEquals(10_000_000L, parsed.get("budokai"), "ids and values trim");
        assertTrue(parsed.get("negative") == null, "non-positive amounts are skipped");
    }

    @Test
    void configuredEntriesWinOverTheStarFallback() {
        Map<String, Long> configured = Map.of("otherworld", 25_000_000L);
        assertEquals(25_000_000L,
                TournamentPurse.amountFor(configured, 1_000_000L, "otherworld", 5));
        // The approved fallback: unknown ids pay stars x per-star.
        assertEquals(5_000_000L,
                TournamentPurse.amountFor(configured, 1_000_000L, "mystery", 5));
        assertEquals(3_000_000L,
                TournamentPurse.amountFor(configured, 1_000_000L, "mystery", 3));
        assertEquals(0L,
                TournamentPurse.amountFor(configured, 1_000_000L, "mystery", 0));
        assertEquals(0L,
                TournamentPurse.amountFor(configured, 1_000_000L, null, 5));
    }

    @Test
    void parseAndResolveComposeOnTheConfigShape() {
        Map<String, Long> fromConfig = TournamentPurse.parse(
                List.of("baba=1000000", "budokai=10000000", "cell=5000000",
                        "otherworld=25000000"));
        assertEquals(4, fromConfig.size());
        assertEquals(25_000_000L, TournamentPurse.amountFor(fromConfig,
                1_000_000L, "otherworld", 5));
        assertEquals(4_000_000L, TournamentPurse.amountFor(fromConfig,
                1_000_000L, "never_heard_of", 4));
    }
}
