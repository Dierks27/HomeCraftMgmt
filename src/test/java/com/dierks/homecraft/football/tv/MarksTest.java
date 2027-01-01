package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which plays one would want to go back to, and what they are called. */
class MarksTest {

    private static Tape tape(String game) throws IOException {
        try (InputStream in = new GZIPInputStream(MarksTest.class.getResourceAsStream("/football/" + game + ".json.gz"))) {
            return GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static List<String> big(Tape t) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < t.plays().size(); i++) {
            if (Marks.big(t, i)) {
                out.add(Marks.mark(t, i, true).line());
            }
        }
        return out;
    }

    @Test
    void theBigPlaysOfRealGames() throws Exception {
        for (String game : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers")) {
            Tape t = tape(game);
            List<String> big = big(t);
            assertTrue(big.size() >= 6 && big.size() <= 35, big.size() + "");
            long huge = 0;
            for (int i = 0; i < t.plays().size(); i++) {
                Play p = t.plays().get(i);
                huge += Marks.huge(t, i) ? 1 : 0;
                assertFalse(Marks.huge(t, i) && !Marks.big(t, i), p.text());
                assertFalse(Marks.scores(p) && !Marks.big(t, i), p.text());
                if (p.kind() == Play.Kind.FIELD_GOAL) {
                    assertTrue(p.text().contains(Marks.words(p).replaceAll("\\D", "")), Marks.words(p) + ": " + p.text());
                }
            }
            assertTrue(huge <= big.size() * 3 / 4, "seldom: " + huge + " of " + big.size());
        }
    }

    @Test
    void aFewWordsForEach() throws Exception {
        List<String> close = big(tape("eagles_cardinals"));
        assertTrue(close.containsAll(List.of("Q1 4:52 touchdown, Smith 14 yards", "Q1 5:07 fumble lost", "Q2 5:57 touchdown after an interception, Carter 17 yards",
                "Q3 8:50 field goal, 49 yards", "Q3 12:58 punt brought back, Williams 22 yards")), close.toString());
        List<String> over = big(tape("titans_bengals_overtime"));
        assertTrue(over.containsAll(List.of("Q2 3:12 stopped on fourth down", "Q3 0:46 safety", "OT 7:00 touchdown, Burrow 9 yards")), over.toString());
    }
}
