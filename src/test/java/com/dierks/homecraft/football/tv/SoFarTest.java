package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is told in a long break is counted from the plays that were shown. */
class SoFarTest {

    private static Tape game() throws IOException {
        try (InputStream in = new GZIPInputStream(SoFarTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz"))) {
            return GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void theNumbersOfAWholeGame() throws IOException {
        Tape t = game();
        List<String> lines = SoFar.lines(t, t.plays().size() - 1, false);
        assertEquals(List.of("Milton (Eagles): 15 of 28 passes for 155 yards, 2 touchdowns, 2 interceptions",
                "Barkley (Eagles): 13 runs for 100 yards, 2 touchdowns", "Smith (Eagles): 4 catches for 60 yards, 1 touchdown",
                "Slovis (Cardinals): 17 of 23 passes for 308 yards, 3 touchdowns, 1 interception",
                "Allgeier (Cardinals): 29 runs for 144 yards, 1 touchdown", "Wallace (Cardinals): 10 catches for 114 yards"), lines);
    }

    @Test
    void nothingBeforeItHasHappened() throws IOException {
        Tape t = game();
        assertTrue(SoFar.lines(t, -1, true).isEmpty());
        assertTrue(SoFar.lines(t, 0, true).isEmpty());
        for (int i = 0; i < t.plays().size(); i++) {
            for (String line : SoFar.lines(t, i, true)) {
                assertTrue(line.length() < 90, line);
            }
        }
    }
}
