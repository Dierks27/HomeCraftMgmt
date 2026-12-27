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
        assertFalse(a.words().isEmpty());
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
