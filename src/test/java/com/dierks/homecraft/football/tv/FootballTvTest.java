package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Moment;
import com.dierks.homecraft.football.feed.Roster;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Asking for plays, at good moments and at bad ones. Nobody is watching, so nothing is ever drawn; games come from files. */
class FootballTvTest {

    private static final String ID = "401873104";

    @TempDir
    Path folder;
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private final List<String> said = new ArrayList<>();
    private FootballTv tv;

    @BeforeEach
    void aGameOnFile() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/football/eagles_cardinals.json.gz")) {
            Files.write(folder.resolve(ID + ".json.gz"), in.readAllBytes());
        }
        tv = new FootballTv(waiting::add, Logger.getLogger("football test"), folder, (feed, team) -> rosters);
    }

    /** No test asks the internet. */
    private FootballFeed.Answer<Roster> rosters = new FootballFeed.Answer<>(Roster.NOBODY, FootballFeed.Mood.GOOD, "", 0);

    private void tick() {
        tv.tick(List.of(), () -> null);
    }

    private void background() {
        while (!waiting.isEmpty()) {
            waiting.poll().run();
        }
    }

    /** As it goes on a server: a tick, then the background, again and again. */
    private void aWhile(int ticks) {
        for (int i = 0; i < ticks; i++) {
            tick();
            background();
        }
        tick();
    }

    @Test
    void aPlayIsShownAndTheNextAndTheOneBefore() {
        assertFalse(tv.step(1, said::add), "nothing is on");
        tv.show(ID, 5, "", said::add);
        aWhile(3);
        assertTrue(tv.on());
        assertEquals(5, tv.number());
        tv.step(1, said::add);
        aWhile(3);
        int next = tv.number();
        assertTrue(next > 5);
        tv.step(-1, said::add);
        aWhile(3);
        assertEquals(5, tv.number());
        assertTrue(tv.shows("PHI", "ARZ") && !tv.shows("ARZ", "PHI"), "the board's spelling of a team");
    }

    /** What was made for an older wish comes back between two ticks: once that switched the screen off for good. */
    @Test
    void askingInTheVeryMomentTheLastAnswerIsReady() {
        for (boolean stop : new boolean[]{false, true}) {
            tv.show(ID, 3, "", said::add);
            tick();
            background();
            if (stop) {
                tv.stop();
            }
            tv.show(ID, 9, "", said::add);
            aWhile(15);
            assertTrue(tv.on());
            assertEquals(9, tv.number());
            tv.stop();
            aWhile(2);
            assertFalse(tv.on());
        }
    }

    @Test
    void askingAgainAndAgain() {
        for (int i = 0; i < 400; i++) {
            if (i % 3 != 1) {
                tv.show(ID, 3 + i % 7, "", said::add);
            }
            if (i % 5 == 0) {
                background();
            }
            tick();
        }
        tv.show(ID, 20, "", said::add);
        aWhile(15);
        assertEquals(20, tv.number());
    }

    @Test
    void aBackgroundThatRefusesOrNeverComesBackIsNotTheEnd() {
        boolean[] closed = {true};
        tv = new FootballTv(r -> {
            if (closed[0]) {
                throw new RejectedExecutionException();
            }
            waiting.add(r);
        }, Logger.getLogger("football test"), folder, (feed, team) -> rosters);
        tv.show(ID, 3, "", said::add);
        tick();
        closed[0] = false;
        aWhile(15);
        assertTrue(tv.on());

        tv.show(ID, 4, "", said::add);
        for (int i = 0; i < FootballTv.PATIENCE + 5; i++) {
            tick(); // it is at it, and at it
        }
        assertTrue(said.getLast().contains("can't be reached"), said.getLast());
        assertFalse(said.getLast().contains("Exception"));
        background();
        tv.show(ID, 6, "", said::add);
        aWhile(15);
        assertEquals(6, tv.number());
    }

    @Test
    void whatIsNoGameIsSaidOnce() throws IOException {
        Files.writeString(folder.resolve("7777.json"), "not a game");
        Logger.getLogger("football test").setLevel(Level.OFF);
        tv.show("7777", 1, "", said::add);
        aWhile(30);
        assertEquals(1, said.size());
        assertTrue(said.getFirst().contains("can't be shown"));
    }

    /** A game that is on grows while one of its plays is shown: the next one is looked for in the newest answer, by its id. */
    @Test
    void nextFindsAPlayThatWasNotThereYet() throws IOException {
        JsonArray live;
        try (InputStream in = new GZIPInputStream(getClass().getResourceAsStream("/football/bengals_colts_live.json.gz"))) {
            live = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray();
        }
        Path file = folder.resolve("1.json");
        Files.writeString(file, live.get(0).toString());
        int last = GameReader.game(live.get(0).toString()).plays().size();
        tv.show("1", last, "", said::add);
        aWhile(3);
        while (tv.on() && !tv.tape().plays().get(tv.number() - 1).kind().acted()) {
            tv.step(-1, said::add);
            aWhile(3);
        }
        long before = shown();
        said.clear();
        tv.step(1, said::add);
        aWhile(40);
        assertEquals(List.of(), said, "there may be one in a moment");
        aWhile(80);
        assertTrue(said.size() == 1 && said.getFirst().contains("No newer play yet"), said.toString());
        Files.writeString(file, live.get(live.size() / 2).toString());
        tv.step(1, said::add);
        aWhile(3);
        assertTrue(shown() > before, said.toString()); // its place in the list says nothing: an answer may begin later
    }

    private long shown() {
        return Long.parseLong(tv.tape().plays().get(tv.number() - 1).id());
    }

    /** "Q3 7:51", as he tells it: the play nearest to it. */
    @Test
    void aPlayIsFoundByQuarterAndClock() {
        tv.show(ID, 1, "", said::add);
        aWhile(3);
        Play there = tv.tape().plays().stream().filter(p -> p.quarter() == 3 && p.kind().acted()).skip(9).findFirst().orElseThrow();
        tv.show(ID, Moment.parse("Q3 " + there.clock()), said::add);
        aWhile(3);
        Play shown = tv.tape().plays().get(tv.number() - 1);
        assertEquals(3, shown.quarter());
        assertEquals(there.clock(), shown.clock());
        tv.show(ID, Moment.parse("ot 5:00"), said::add);
        aWhile(3);
        assertTrue(said.getLast().contains("no plays in that quarter"), said.getLast());
        assertEquals(shown, tv.tape().plays().get(tv.number() - 1), "and the other one stays on");
    }

    /** A touchdown and the kickoff after it have the same clock: he is told that there is a second one. */
    @Test
    void twoPlaysAtTheSameMomentAreSaid() {
        tv.show(ID, 1, "", said::add);
        aWhile(3);
        List<Play> plays = tv.tape().plays();
        int both = java.util.stream.IntStream.range(0, plays.size() - 1).filter(i -> plays.get(i).td() != Play.Side.NONE && plays.get(i + 1).kind() == Play.Kind.KICKOFF
                && plays.get(i).clock().equals(plays.get(i + 1).clock())).findFirst().orElseThrow();
        assertTrue(FootballTv.sameClock(tv.tape(), both));
        assertTrue(!FootballTv.sameClock(tv.tape(), plays.size() - 1));
        tv.show(ID, Moment.parse("q" + plays.get(both).quarter() + " " + plays.get(both).clock()), said::add);
        aWhile(3);
        assertTrue(said.getLast().contains("same clock"), said.toString());
    }

    @Test
    void timeoutsCanBeSeenToo() {
        tv.show(ID, 0, "timeout", said::add);
        aWhile(3);
        int at = tv.number();
        assertEquals(Play.Kind.TIMEOUT, tv.tape().plays().get(at - 1).kind());
        tv.step(-1, said::add);
        aWhile(3);
        tv.step(1, said::add);
        aWhile(3);
        assertEquals(at, tv.number());
    }

    /** Rosters that are slow hold nothing up for long. */
    @Test
    void withoutRostersThePlayComesAMomentLater() {
        rosters = new FootballFeed.Answer<>(null, FootballFeed.Mood.WAITING, "", 0);
        tv.show(ID, 5, "", said::add);
        aWhile(30);
        assertFalse(tv.on());
        aWhile(80);
        assertTrue(tv.on());
        assertEquals(5, tv.number());
    }

    @Test
    void theLastPlayOfAFinishedGame() {
        tv.show(ID, 1, "", said::add);
        aWhile(3);
        tv.show(ID, tv.tape().plays().size(), "", said::add);
        aWhile(3);
        said.clear();
        tv.step(1, said::add);
        aWhile(3);
        assertTrue(said.getFirst().contains("last play of this game"), said.toString());
    }
}
