package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Tape.State;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.remote.Tile.When;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuideTest {

    private static final long HOUR = 3_600_000L;
    private static final long NOW = 1_800_000_000_000L;
    private static final Team A = new Team("1", "BAL", "Ravens", "Baltimore Ravens", 1, 2);
    private static final Team H = new Team("2", "CIN", "Bengals", "Cincinnati Bengals", 3, 4);

    private static Game game(String id, double hours, State state, int quarter) {
        return new Game(id, NOW + Math.round(hours * HOUR), state, "Final/OT", H, A, quarter, "0:00", 31, 30);
    }

    private static List<String> order(List<Game> last, List<Game> now) {
        return Guide.tiles(List.of(last, now), new Seen(), NOW, 8).stream().map(Tile::id).toList();
    }

    @Test
    void whatIsOnComesFirstThenTheFinishedOnesThenThoseToCome() {
        List<Game> last = List.of(game("10", -150, State.OVER, 4), game("11", -100, State.OVER, 5), game("12", -300, State.OVER, 4));
        List<Game> now = List.of(game("1", 50, State.BEFORE, 0), game("2", 0.5, State.BEFORE, 0), game("3", -1, State.ON, 2), game("4", -3, State.ON, 4),
                game("5", -5, State.OVER, 4), game("6", 20, State.BEFORE, 0), game("7", 10, State.OFF, 0), game("8", -20, State.BEFORE, 0));
        assertEquals(List.of("4", "3", "2", "5", "11", "10", "7", "6", "1"), order(last, now), "one of two weeks ago, and one that never began, are not there");
    }

    /** The newest list knows best: a game on both is told once. */
    @Test
    void aGameIsThereOnce() {
        assertEquals(List.of("3"), order(List.of(game("3", -1, State.ON, 2)), List.of(game("3", -1, State.OVER, 4))));
        assertEquals(When.REPLAY, Guide.tiles(List.of(List.of(game("3", -1, State.ON, 2)), List.of(game("3", -1, State.OVER, 4))), new Seen(), NOW, 8).getFirst().when());
    }

    /** What a button doesn't know it can't tell: no score, not the feed's words, and no overtime. */
    @Test
    void aButtonKnowsNoScore() {
        List<String> knows = Arrays.stream(Tile.class.getRecordComponents()).map(c -> c.getName()).toList();
        assertEquals(List.of("id", "away", "home", "kickoff", "when", "quarter", "seen"), knows);
        Tile t = Guide.tiles(List.of(List.of(game("1", -3, State.ON, 5))), new Seen(), NOW, 8).getFirst();
        assertEquals(4, t.quarter());
        assertFalse(t.toString().contains("OT"));
    }

    @Test
    void twelveToAPageInFourRows() {
        List<Integer> all = java.util.stream.IntStream.range(0, 31).boxed().toList();
        assertEquals(3, Guide.pages(31));
        assertEquals(1, Guide.pages(0));
        assertEquals(List.of(24, 25, 26, 27, 28, 29, 30), Guide.page(all, 2));
        assertEquals(List.of(), Guide.page(all, 9));
        assertEquals(9, Guide.slot(0));
        assertEquals(42, Guide.slot(11), "and its last slot is the last of row 4");
    }

    @Test
    void howFarItWasWatchedIsKept() {
        Seen s = new Seen();
        assertEquals(Seen.Stop.NEVER, s.of("401"));
        assertTrue(s.at("401", "4011234", 2));
        assertFalse(s.at("401", "4011234", 2), "nothing new");
        assertTrue(s.at("402", "4021", 1));
        assertTrue(s.end("401"));
        assertFalse(s.end("401"));
        Seen back = Seen.parse(s.text());
        assertEquals(new Seen.Stop("", 0, true), back.of("401"));
        assertEquals(new Seen.Stop("4021", 1, false), back.of("402"));
        assertEquals("401", back.last());
        back.at("401", "4015", 3); // once more, and stopped there
        assertEquals(new Seen.Stop("4015", 3, true), back.of("401"));
        assertEquals("", Seen.parse("what; 12 :;:;a:b:c:d;" + null).text());
        assertEquals("", Seen.parse(null).last());
    }

    @Test
    void onlyTheNewestAreRemembered() {
        Seen s = new Seen();
        for (int i = 1; i <= Seen.KEPT + 5; i++) {
            s.at(String.valueOf(i), "1", 1);
        }
        assertEquals(Seen.Stop.NEVER, s.of("5"));
        assertEquals("1", s.of("6").play());
    }
}
