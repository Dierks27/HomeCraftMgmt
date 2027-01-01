package com.dierks.homecraft.football.feed;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How often the internet is asked, and what is shown when it does not answer. Nothing here goes online. */
class FootballFeedTest {

    private static final String ID = "401873104";
    private static final long KICKOFF = java.time.Instant.parse("2026-12-06T21:05:00Z").toEpochMilli();

    private long now = KICKOFF + 3_600_000;
    private String answer = FootballFiles.until(FootballFiles.CLOSE, 40, "in").toString();
    private final List<String> asked = new ArrayList<>();
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private final FootballFeed feed = new FootballFeed(path -> {
        asked.add(path);
        if (answer == null) {
            throw new IOException("gone");
        }
        return answer;
    }, waiting::add, () -> now);

    private void run() {
        while (!waiting.isEmpty()) {
            waiting.poll().run();
        }
    }

    private int asksIn(long millis) {
        int before = asked.size();
        for (long end = now + millis; now < end; now += 500) {
            feed.game(ID);
            feed.game(ID);
            run();
        }
        return asked.size() - before;
    }

    @Test
    void askingNeverWaits() {
        FootballFeed.Answer<Tape> a = feed.game(ID);
        assertNull(a.value());
        assertEquals(FootballFeed.Mood.WAITING, a.mood());
        assertTrue(asked.isEmpty(), "the read is for the background");
        for (int i = 0; i < 50; i++) {
            now += 10_000;
            feed.game(ID); // still not back: no second one is sent after it
        }
        assertEquals(1, waiting.size());
        run();
        assertEquals(List.of("summary?event=" + ID), asked);
        assertNotNull(feed.game(ID).value());
        assertEquals("", feed.game(ID).words());
    }

    /** A sentence without end once ran the reading out of its stack, and nobody was ever told. */
    @Test
    void aSentenceWithoutEndIsCutAndAnythingElseIsToldOf() {
        com.google.gson.JsonObject root = FootballFiles.until(FootballFiles.CLOSE, 40, "in");
        FootballFiles.rows(root).get(10).addProperty("text", "E.Ff ".repeat(20_000));
        answer = root.toString();
        feed.game(ID);
        run();
        assertEquals(FootballFeed.Mood.GOOD, feed.game(ID).mood());
        FootballFeed broken = new FootballFeed(path -> {
            throw new StackOverflowError();
        }, waiting::add, () -> now);
        broken.game(ID);
        run();
        assertEquals(FootballFeed.Mood.NONE, broken.game(ID).mood());
        assertFalse(broken.trouble().isEmpty());
    }

    @Test
    void howOften() {
        feed.game(ID);
        run();
        assertEquals(8, asksIn(64_000), 1);
        Tape t = feed.game(ID).value();
        asksIn(20_000);
        assertSame(t, feed.game(ID).value(), "the same answer is the same tape");
        answer = FootballFiles.read(FootballFiles.CLOSE); // the whistle
        asksIn(9_000);
        assertEquals(Tape.State.OVER, feed.game(ID).value().state());
        int after = asksIn(3_600_000);
        assertTrue(after >= 8 && after <= 12, "once a minute for ten minutes, then never again: " + after);
        assertEquals(0, asksIn(3_600_000));
    }

    @Test
    void beforeTheKickoff() {
        answer = FootballFiles.until(FootballFiles.CLOSE, 0, "pre").toString();
        now = KICKOFF - 600_000;
        feed.game(ID);
        run();
        assertTrue(asksIn(300_000) <= 5);
        assertTrue(feed.game(ID).value().plays().isEmpty());
        asksIn(300_000);
        assertTrue(asksIn(64_000) >= 7, "it should have begun: looked at as if it had");
        answer = FootballFiles.until(FootballFiles.CLOSE, 1, "in").toString();
        asksIn(9_000);
        assertEquals(1, feed.game(ID).value().plays().size());
    }

    @Test
    void theInternetDropsAndComesBack() {
        feed.game(ID);
        run();
        Tape t = feed.game(ID).value();
        answer = null;
        int tries = asksIn(300_000);
        assertTrue(tries >= 5 && tries <= 9, "less and less often: " + tries);
        FootballFeed.Answer<Tape> a = feed.game(ID);
        assertSame(t, a.value());
        assertEquals(FootballFeed.Mood.OLD, a.mood());
        assertFalse(a.words().isEmpty());
        assertEquals("gone", feed.trouble());
        answer = FootballFiles.until(FootballFiles.CLOSE, 44, "in").toString();
        asksIn(61_000);
        assertEquals(FootballFeed.Mood.GOOD, feed.game(ID).mood());
        assertTrue(feed.game(ID).value().plays().size() > t.plays().size());
        assertEquals("", feed.trouble());
    }

    @Test
    void noAnswerAtAll() {
        answer = null;
        feed.game(ID);
        run();
        FootballFeed.Answer<Tape> a = feed.game(ID);
        assertNull(a.value());
        assertEquals(FootballFeed.Mood.NONE, a.mood());
        assertTrue(a.words().startsWith("The game can't be reached"), a.words());
        feed.games();
        run();
        assertTrue(feed.games().words().startsWith("The games can't be reached"), feed.games().words());
        answer = "<html>";
        asksIn(61_000);
        assertEquals(FootballFeed.Mood.NONE, feed.game(ID).mood());
        answer = FootballFiles.read(FootballFiles.CLOSE);
        asksIn(61_000);
        assertEquals(FootballFeed.Mood.GOOD, feed.game(ID).mood());
    }

    @Test
    void aGameThatLosesAllItsPlaysIsNotBelieved() {
        feed.game(ID);
        run();
        Tape t = feed.game(ID).value();
        answer = FootballFiles.until(FootballFiles.CLOSE, 0, "in").toString();
        asksIn(20_000);
        assertSame(t, feed.game(ID).value());
    }

    /** "Ours froze." It blinks once and goes on; when it stays empty we say so, and still keep what we have. */
    @Test
    void anEmptyAnswerDoesNotFreezeAnything() {
        feed.game(ID);
        run();
        Tape t = feed.game(ID).value();
        answer = FootballFiles.until(FootballFiles.CLOSE, 0, "in").toString();
        asksIn(9_000);
        assertEquals(FootballFeed.Mood.GOOD, feed.game(ID).mood(), "one slip is nothing to talk about");
        assertSame(t, feed.game(ID).value());
        answer = FootballFiles.until(FootballFiles.CLOSE, 44, "in").toString();
        asksIn(9_000);
        assertTrue(feed.game(ID).value().plays().size() > t.plays().size(), "eight seconds later it goes on");
        Tape more = feed.game(ID).value();
        answer = FootballFiles.until(FootballFiles.CLOSE, 0, "post").toString();
        asksIn(600_000);
        assertSame(more, feed.game(ID).value());
        assertEquals(FootballFeed.Mood.OLD, feed.game(ID).mood());
        answer = FootballFiles.read(FootballFiles.CLOSE);
        asksIn(61_000);
        assertEquals(Tape.State.OVER, feed.game(ID).value().state());
    }

    @Test
    void mostOfTheGameGoneIsBelievedOnlyTheThirdTime() {
        feed.game(ID);
        run();
        Tape t = feed.game(ID).value();
        answer = FootballFiles.until(FootballFiles.CLOSE, 5, "in").toString();
        asksIn(16_000);
        assertSame(t, feed.game(ID).value());
        asksIn(9_000);
        assertTrue(feed.game(ID).value().plays().size() < 6);
        assertFalse(FootballFeed.lost(t, GameReader.game(FootballFiles.until(FootballFiles.CLOSE, 38, "in").toString())), "two plays taken back are two plays taken back");
        Tape nothing = GameReader.game(FootballFiles.until(FootballFiles.CLOSE, 0, "pre").toString());
        assertFalse(FootballFeed.lost(nothing, nothing));
    }

    @Test
    void anOlderAnswerInBetweenTakesNothingBack() {
        feed.game(ID);
        run();
        Tape t = feed.game(ID).value();
        String newest = answer;
        String older = FootballFiles.until(FootballFiles.CLOSE, 39, "in").toString();
        for (int i = 0; i < 4; i++) {
            answer = i % 2 == 0 ? older : newest;
            asksIn(8_500);
            assertEquals(t.plays(), feed.game(ID).value().plays());
        }
        answer = older;
        asksIn(17_000);
        assertEquals(t.plays().size() - 1, feed.game(ID).value().plays().size(), "twice in a row: the officials took it back");
    }

    // ---- rosters ----

    private static final Team CARDINALS = GameReader.game(FootballFiles.read(FootballFiles.CLOSE)).home();

    private int rosterAsksIn(long millis) {
        int before = asked.size();
        for (long end = now + millis; now < end; now += 5_000) {
            feed.roster(CARDINALS);
            run();
        }
        return asked.size() - before;
    }

    @Test
    void aRosterIsReadOnceInTheBackground() {
        answer = FootballFiles.read("roster_cardinals");
        assertNull(feed.roster(CARDINALS).value());
        assertTrue(asked.isEmpty(), "asking never waits");
        run();
        assertEquals(List.of("teams/22/roster"), asked);
        assertEquals("15", feed.roster(CARDINALS).value().find("K.Slovis", null).number());
        assertEquals(0, rosterAsksIn(4 * 3_600_000), "once a game");
        assertEquals(1, rosterAsksIn(9 * 3_600_000), "and again for the next day's");
    }

    @Test
    void aRosterThatDoesNotCome() {
        answer = null;
        int tries = rosterAsksIn(600_000);
        assertTrue(tries >= 8 && tries <= 13, "less and less often: " + tries);
        assertNull(feed.roster(CARDINALS).value());
        assertEquals("", feed.trouble(), "a game without numbers is no trouble");
        answer = "{\"athletes\":[]}";
        rosterAsksIn(61_000);
        assertNull(feed.roster(CARDINALS).value(), "nobody in it");
        answer = FootballFiles.read("roster_cardinals");
        rosterAsksIn(61_000);
        Roster r = feed.roster(CARDINALS).value();
        assertNotNull(r);
        answer = null; // the next day it can't be read: the old one is still good
        assertTrue(rosterAsksIn(13 * 3_600_000) <= 2);
        assertSame(r, feed.roster(CARDINALS).value());
        assertNull(feed.roster(new Team("../x", "X", "X", "X", 0, 0)).value());
        assertFalse(asked.stream().anyMatch(a -> a.contains("..")));
    }

    /** Thursday's list, asked for again on Saturday, still has Thursday's game on: that is known of it. */
    @Test
    void anOldListIsNotFresh() {
        answer = FootballFiles.read("scoreboard");
        feed.games();
        assertFalse(feed.fresh(""), "on its way");
        run();
        assertTrue(feed.fresh(""));
        now += 2 * 24 * 3_600_000L;
        assertFalse(feed.fresh(""));
        assertNotNull(feed.games().value(), "the old one is there at once");
        assertFalse(feed.fresh(""));
        answer = null;
        run();
        assertFalse(feed.fresh(""), "could not be read");
        now += 60_000;
        answer = FootballFiles.read("scoreboard");
        feed.games();
        run();
        assertTrue(feed.fresh(""));
    }

    @Test
    void theGamesOwnPageIsRight() {
        answer = FootballFiles.live().getLast(); // over, on its own page
        feed.game("401873145");
        run();
        answer = FootballFiles.read("scoreboard"); // still on, says the list
        feed.games();
        run();
        Game g = feed.games().value().getFirst();
        assertEquals(Tape.State.OVER, g.state());
        assertEquals(41, g.awayScore());
        assertEquals(List.of("summary?event=401873145", "scoreboard"), asked);
    }

    /** The list tells which week it is; the one before is asked for by its number, and once over it is not read again for long. */
    @Test
    void theWeekBeforeIsThereToo() {
        answer = "{\"season\":{\"type\":2},\"week\":{\"number\":17},\"events\":[]}";
        assertNull(feed.lastWeek().value(), "first this week's");
        run();
        answer = FootballFiles.read("scoreboard");
        assertNull(feed.lastWeek().value());
        run();
        assertFalse(feed.lastWeek().value().isEmpty());
        assertEquals(List.of("scoreboard", "scoreboard?seasontype=2&week=16"), asked);
    }

    @Test
    void whichWeekWasBefore() {
        assertEquals("seasontype=2&week=18", GameReader.weekBefore("{\"season\":{\"type\":3},\"week\":{\"number\":1}}"));
        assertEquals("seasontype=3&week=2", GameReader.weekBefore("{\"season\":{\"type\":3},\"week\":{\"number\":3}}"));
        assertEquals("", GameReader.weekBefore("{\"season\":{\"type\":2},\"week\":{\"number\":1}}"));
        assertEquals("", GameReader.weekBefore("{\"season\":{\"type\":1},\"week\":{\"number\":3}}"));
        assertEquals("", GameReader.weekBefore("[]"));
    }

    @Test
    void onlyRealIdsAndDaysAreAsked() {
        assertThrows(IllegalArgumentException.class, () -> feed.game("1&x=../"));
        assertThrows(IllegalArgumentException.class, () -> feed.games("tomorrow"));
        feed.games("20261227");
        run();
        assertEquals(List.of("scoreboard?dates=20261227"), asked);
        feed.close();
        feed.game(ID);
        assertTrue(waiting.isEmpty(), "closed");
    }

    @Test
    void neverSentToAnotherHost() throws IOException {
        URI at = URI.create(Espn.HOME + "scoreboard");
        assertEquals("https://site.api.espn.com/apis/v3/x", Espn.next(at, "/apis/v3/x").toString());
        for (String bad : List.of("https://example.com/x", "http://site.api.espn.com/x", "//example.com/x", "", "https://site.api.espn.com:81/x", "::")) {
            assertThrows(IOException.class, () -> Espn.next(at, bad), bad);
        }
    }

    @Test
    void anAnswerThatIsTooBigUnpacked() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream z = new GZIPOutputStream(out)) {
            z.write(new byte[Espn.MAX_BYTES + 10]);
        }
        assertThrows(IOException.class, () -> Espn.unpack(out.toByteArray(), "gzip"));
        assertEquals(3, Espn.unpack(new byte[3], "").length);
    }
}
