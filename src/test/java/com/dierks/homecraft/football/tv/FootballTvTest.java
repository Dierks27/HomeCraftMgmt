package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Moment;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Show;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Asking for plays, at good moments and at bad ones. Nothing is ever really drawn; games come from files. */
class FootballTvTest {

    private static final String ID = "401873104";

    @TempDir
    Path folder;
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private final List<String> said = new ArrayList<>();
    private FootballTv tv;
    private final Ears sounds = new Ears();

    @BeforeEach
    void aGameOnFile() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/football/eagles_cardinals.json.gz")) {
            Files.write(folder.resolve(ID + ".json.gz"), in.readAllBytes());
        }
        tv = new FootballTv(waiting::add, Logger.getLogger("football test"), folder, sounds, (feed, team) -> rosters);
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

    // ---- what is told to the loudspeaker ---------------------------------------------------------------------------------

    /** Writes down what the television tells: h heard, s silence, x cut, and the round of each showing that begins. */
    private static final class Ears implements Sounds {
        final StringBuilder told = new StringBuilder();
        final List<String> plays = new ArrayList<>();
        double early;
        double begun;
        double last = Double.NaN;
        boolean backwards;

        @Override
        public void hear(Collection<? extends Player> now, TvStage.Wall wall) {
            told.append(now.isEmpty() ? "s" : told.length() > 0 && told.charAt(told.length() - 1) == 'h' ? "" : "h");
        }

        @Override
        public double begins(Tape tape, int index, Show show, double from, int round) {
            told.append(round);
            plays.add(tape.plays().get(index).id());
            begun = from - early;
            last = begun - 0.1;
            return begun;
        }

        @Override
        public void at(double t) {
            backwards |= Math.abs(t - last - 0.1) > 1e-6;
            last = t;
        }

        @Override
        public void cut() {
            told.append('x');
        }

        @Override
        public String words() {
            return "";
        }
    }

    /** A screen of nothing. */
    private static final Screen NOTHING = new Screen() {
        @Override
        public TvStage.Wall wall() {
            return new TvStage.Wall(null, 0, 0, 0, 90f, 11, 6);
        }

        @Override
        public boolean alive() {
            return true;
        }

        @Override
        public void raise(Picture picture) {
        }

        @Override
        public void viewers(Collection<? extends Player> now) {
        }

        @Override
        public void draw(Picture picture, int glide) {
        }

        @Override
        public void remove() {
        }
    };

    private static final Player DAD = (Player) Proxy.newProxyInstance(FootballTvTest.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> null);

    private void watched(int ticks) {
        for (int i = 0; i < ticks; i++) {
            tv.tick(List.of(DAD), () -> NOTHING);
            background();
        }
    }

    /** Ticks for one whole showing and the rest after it, with a second to spare. */
    private int showing() {
        return 20 * 45;
    }

    private String told() {
        String s = sounds.told.toString().replace("h", "");
        sounds.told.setLength(0);
        return s;
    }

    @Test
    void theRoundsAreCountedAndTheOldPlayIsCutButNotByTheNextOne() {
        tv.show(ID, 5, "", said::add);
        watched(showing());
        assertTrue(told().matches("x123?4?"), "again and again");
        tv.step(1, said::add);
        watched(20);
        assertEquals("1", told(), "the next one goes on without a cut");
        tv.step(-1, said::add);
        watched(20);
        assertEquals("x1", told());
        tv.show(ID, 9, "", said::add);
        watched(20);
        assertEquals("x1", told());
        String nine = sounds.plays.getLast();
        tv.show(ID, 9, "", said::add);
        watched(20);
        assertEquals("x2", told(), "the same one once more is not new");
        assertEquals(nine, sounds.plays.getLast());
        assertFalse(sounds.backwards, "every moment is told, in steps of a tenth");
        tv.stop();
        assertEquals("s", told(), "silence at once");
    }

    /** Nobody there: silence, once. Who comes back sees it again from its beginning. */
    @Test
    void withNobodyThereItIsSilent() {
        tv.show(ID, 5, "", said::add);
        aWhile(5);
        assertEquals("x", told(), "nobody has seen it yet");
        watched(60);
        assertEquals("1", told());
        aWhile(200);
        assertEquals("s", told());
        watched(5);
        assertEquals("2", told());
    }

    /** A stage beside the big screen: writes down what becomes of it. */
    private static final class Table implements Beside {
        Collection<Player> now = List.of();
        int drawn;
        int cuts;
        int downs;
        boolean breaks;

        @Override
        public Collection<? extends Player> watching() {
            return now;
        }

        @Override
        public void draw(Picture picture, int glide) {
            if (breaks) {
                throw new IllegalStateException("the table falls over");
            }
            drawn++;
            cuts += glide == 0 ? 1 : 0;
        }

        @Override
        public void down() {
            downs++;
        }
    }

    private static final FootballTv.Stages WALL_ONLY = new FootballTv.Stages() {
        @Override
        public Screen make() {
            throw new AssertionError("nobody is before the big screen");
        }

        @Override
        public TvStage.Wall wall() {
            return NOTHING.wall();
        }
    };

    @Test
    void anotherStageKeepsTheGameGoingWithNobodyBeforeTheScreen() {
        Table table = new Table();
        tv.beside(table);
        tv.show(ID, 5, "", said::add);
        aWhile(5);
        assertEquals(0, table.drawn, "nobody looks at it");
        told();
        table.now = List.of(DAD);
        for (int i = 0; i < 60; i++) {
            tv.tick(List.of(), WALL_ONLY);
        }
        assertTrue(tv.running());
        assertTrue(table.drawn >= 29 && table.cuts <= 2, table.drawn + " " + table.cuts);
        assertEquals("1", told(), "and it is heard");
        watched(10); // he walks to the big screen, and looks at both
        assertEquals("", told(), "the play does not begin anew for that");
        table.now = List.of();
        int drawn = table.drawn;
        table.downs = 0;
        watched(10);
        assertEquals(drawn, table.drawn);
        assertTrue(table.downs > 0, "nobody looks: it is taken down");
        tv.tick(List.of(), () -> null);
        assertEquals("s", told());
        table.now = List.of(DAD);
        tv.stop();
        assertTrue(table.downs > 0);
        assertFalse(tv.running());
    }

    @Test
    void aStageThatFailsLeavesTheGameOn() {
        Table table = new Table();
        Table other = new Table();
        tv.beside(table);
        tv.beside(other);
        Logger.getLogger("football test").setLevel(Level.OFF);
        table.breaks = true;
        table.now = other.now = List.of(DAD);
        tv.show(ID, 5, "", said::add);
        aWhile(5);
        told();
        watched(100);
        assertTrue(other.drawn > 40, "the other one goes on");
        assertTrue(table.downs > 0);
        assertEquals("", told().replaceAll("[12]", ""));
        table.breaks = false;
        watched(100);
        assertEquals(0, table.drawn, "it is left alone for a while");
        watched(FootballTv.RESTS);
        assertTrue(table.drawn > 0, "and then tried again");
    }

    /** Somebody takes the screen away again and again: the play does not begin anew each time, it goes on. */
    @Test
    void aLostScreenComesBackWhereThePlayWas() {
        tv.show(ID, 5, "", said::add);
        aWhile(5);
        Screen lost = (Screen) Proxy.newProxyInstance(FootballTvTest.class.getClassLoader(), new Class<?>[]{Screen.class},
                (p, m, a) -> m.getName().equals("alive") ? false : m.getName().equals("wall") ? NOTHING.wall() : null);
        for (int i = 0; i < 100; i++) {
            tv.tick(List.of(DAD), () -> lost);
        }
        assertEquals("x1", told());
        assertEquals(sounds.begun + 4.95, sounds.last, 0.06, "and no slower");
    }

    /** The numbers come later: the same play again is not another round. */
    @Test
    void theSamePlayWithItsNumbersKeepsItsRound() {
        rosters = new FootballFeed.Answer<>(null, FootballFeed.Mood.WAITING, "", 0);
        tv.show(ID, 5, "", said::add);
        watched(100);
        assertEquals("x1", told());
        rosters = new FootballFeed.Answer<>(Roster.NOBODY, FootballFeed.Mood.GOOD, "", 0);
        for (int i = 0; i < 20 * 60 && sounds.told.indexOf("x") < 0; i++) {
            watched(1);
        }
        watched(10);
        assertEquals("2x2", told());
    }

    /** He needs a moment before the snap: then it begins earlier, and the picture with him. */
    @Test
    void theShowingBeginsWhenTheSoundSaysSo() {
        sounds.early = 2;
        tv.show(ID, 5, "", said::add);
        watched(40);
        assertFalse(sounds.backwards);
        assertTrue(sounds.last > sounds.begun && sounds.last < sounds.begun + 2.5);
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

    /** A game that goes on by itself goes on by itself, whatever is asked for and not found; only a play that is there ends it. */
    @Test
    void whatIsNotFoundDoesNotEndTheGameThatIsFollowed() throws IOException {
        Files.createDirectories(folder.resolve("live"));
        Files.copy(folder.resolve(ID + ".json.gz"), folder.resolve("live").resolve(ID + ".json.gz")); // that evening once more, from before its kickoff
        JsonObject none;
        try (InputStream in = new GZIPInputStream(getClass().getResourceAsStream("/football/eagles_cardinals.json.gz"))) {
            none = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        none.remove("drives");
        Files.writeString(folder.resolve("7777.json"), none.toString());
        long[] now = {1_800_000_000_000L};
        tv.clock = () -> now[0];
        Runnable second = () -> {
            for (int i = 0; i < 20; i++) {
                now[0] += 50;
                watched(1);
            }
        };
        tv.watch(ID, ZoneId.of("America/Chicago"), false, "", said::add);
        for (int i = 0; i < 5; i++) {
            second.run();
        }
        assertEquals(0, tv.tape().plays().size(), "long before its kickoff");
        tv.show("7777", 1, "", said::add);
        second.run();
        assertTrue(said.getLast().contains("no plays yet"), said.toString());
        tv.step(1, said::add);
        for (int i = 0; i < 240; i++) {
            second.run();
        }
        assertNotNull(tv.live());
        assertTrue(tv.number() > 1, "the kickoff came by itself");
        tv.show(ID, 1, "nosuchword", said::add);
        second.run();
        assertTrue(said.getLast().contains("No such play"), said.toString());
        int was = tv.number();
        for (int i = 0; i < 240; i++) {
            second.run();
        }
        assertTrue(tv.live() != null && tv.number() > was, "and it still does");
        tv.show(ID, 9, "", said::add);
        second.run();
        assertNull(tv.live());
        assertEquals(9, tv.number());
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
        }, Logger.getLogger("football test"), folder, sounds, (feed, team) -> rosters);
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

    /** He puts a game on and walks out before it is there: it waits for him, and nobody is told that anything is wrong. */
    @Test
    void whoWalksOutAtOnceIsToldNothing() {
        tv.watch(ID, ZoneId.of("America/Chicago"), false, "", said::add);
        for (int i = 0; i < FootballTv.PATIENCE * 2; i++) {
            tick();
        }
        assertEquals(List.of(), said);
        for (int i = 0; i < FootballTv.PATIENCE + 2; i++) { // he is back, and nothing comes
            tv.tick(List.of(DAD), () -> NOTHING);
        }
        assertEquals(1, said.size());
        assertTrue(said.getFirst().contains("can't be reached"), said.toString());
    }

    /** What is told is where it really begins. */
    @Test
    void whereAGameBeginsIsTold() {
        tv.show(ID, 1, "", said::add);
        aWhile(3);
        Tape t = tv.tape();
        assertEquals("the whole game from its kickoff.", FootballTv.begins(t, FootballTv.find(t, 0, ""), "the 1st quarter, 15:00", true));
        assertEquals("on from the 3rd quarter, 15:00.", FootballTv.begins(t, 90, "the 3rd quarter, 15:00", true));
        assertEquals("from now on it runs by itself.", FootballTv.begins(t, 90, "", false));
        assertTrue(FootballTv.begins(t, 0, "the 1st quarter, 15:00", false).startsWith("from its kickoff"));
    }
}
