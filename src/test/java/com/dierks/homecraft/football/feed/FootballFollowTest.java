package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A game that is on: finished ones told bit by bit, and a real one as its answers came in. */
class FootballFollowTest {

    private static Tape cut(int rows, String state) {
        return GameReader.game(FootballFiles.until(FootballFiles.CLOSE, rows, state).toString());
    }

    private static void drain(Follow f, List<String> seen) {
        for (Play p; (p = f.next()) != null; ) {
            seen.add(p.id());
            f.at(p);
        }
    }

    @Test
    void fromBeforeTheKickoffToTheWhistle() {
        Follow f = new Follow();
        assertNull(f.next());
        f.take(cut(0, "pre"));
        f.join(2);
        assertNull(f.next());
        assertFalse(f.done());
        List<String> seen = new ArrayList<>();
        for (int n = 1; n < 170; n += 3) {
            Follow.Change c = f.take(cut(n, "in"));
            if (n == 1) {
                assertNotNull(f.next(), "the first play starts by itself");
            }
            assertTrue(c.gone().isEmpty());
            assertTrue(f.take(cut(n, "in")).nothing(), "the same answer twice");
            drain(f, seen);
            assertFalse(f.done());
        }
        Follow.Change end = f.take(cut(999, "post"));
        assertTrue(end.whistle());
        drain(f, seen);
        assertTrue(f.done());
        assertEquals(f.tape().plays().stream().map(Play::id).toList(), seen, "every play once and in order");
    }

    @Test
    void joiningStartsTwoPlaysBack() {
        Follow f = new Follow();
        f.take(cut(80, "in"));
        f.join(2);
        List<Play> ps = f.tape().plays();
        List<Play> acted = ps.stream().filter(p -> p.kind().acted()).toList();
        assertEquals(acted.get(acted.size() - 2), f.next());
        assertTrue(f.left() < 5);
        f.rewind();
        assertEquals(ps.getFirst(), f.next());
    }

    @Test
    void aPlayThatChangesOrDisappears() {
        Follow f = new Follow();
        f.take(cut(40, "in"));
        f.join(1);
        Play last = f.next();
        f.at(last);
        assertNull(f.next());

        JsonObject changed = FootballFiles.until(FootballFiles.CLOSE, 40, "in");
        JsonObject row = FootballFiles.rows(changed).stream().filter(r -> r.get("id").getAsString().equals(last.id())).findFirst().orElseThrow();
        row.addProperty("text", row.get("text").getAsString() + " PHI-J.Carter was injured during the play.");
        assertTrue(f.take(GameReader.game(changed.toString())).nothing(), "an injury is no other play");
        row.addProperty("text", "A.Somebody up the middle to PHI 40 for 3 yards.");
        Follow.Change c = f.take(GameReader.game(changed.toString()));
        assertTrue(c.changed().stream().anyMatch(p -> p.id().equals(last.id())));
        assertNull(f.next(), "not shown a second time");
        assertEquals("Somebody runs up the middle to the PHI 40 for 3 yards.", f.current().text());

        // the officials take it away; the place falls back and nothing old comes again
        List<String> ids = f.tape().plays().stream().map(Play::id).toList();
        int rows = 40;
        while (cut(rows, "in").plays().stream().anyMatch(p -> p.id().equals(last.id()))) {
            rows--;
        }
        c = f.take(cut(rows, "in"));
        assertTrue(c.gone().contains(last.id()));
        assertNull(f.next());
        assertTrue(ids.contains(f.current().id()));
        // and goes on with what comes instead
        f.take(cut(60, "in"));
        List<String> seen = new ArrayList<>();
        drain(f, seen);
        assertFalse(seen.contains(last.id()));
        assertFalse(seen.isEmpty());
        assertTrue(seen.stream().noneMatch(ids.subList(0, ids.indexOf(last.id()))::contains));
    }

    @Test
    void anEmptyAnswerIsNone() {
        Follow f = new Follow();
        f.take(cut(40, "in"));
        f.join(1);
        Play last = f.next();
        f.at(last);
        Tape had = f.tape();
        assertTrue(f.take(cut(0, "in")).nothing());
        assertEquals(had, f.tape());
        assertEquals(last, f.current());
        f.take(cut(60, "in"));
        assertNotNull(f.next(), "and it goes on");
        assertFalse(f.next().id().equals(last.id()));
    }

    @Test
    void anotherGameLeavesNothingOfTheOldOne() {
        Follow f = new Follow();
        assertFalse(f.take(cut(80, "in")).other());
        f.join(1);
        f.at(f.next());
        assertFalse(f.score().equals(new Follow.Score(0, 0)));
        Tape other = GameReader.game(FootballFiles.until(FootballFiles.OVERTIME, 30, "in").toString());
        Follow.Change c = f.take(other);
        assertTrue(c.other());
        assertFalse(c.nothing());
        assertEquals(other.plays(), c.added());
        assertTrue(c.gone().isEmpty() && c.changed().isEmpty() && c.tries().isEmpty() && !c.whistle());
        assertNull(f.current());
        assertEquals(new Follow.Score(0, 0), f.score());
        assertEquals(other.plays().getFirst(), f.next());
        assertEquals(other.plays().size(), f.left());
        // and back again: the first game is as new, also when it has no plays yet
        c = f.take(cut(0, "pre"));
        assertTrue(c.other());
        assertTrue(f.tape().plays().isEmpty());
        assertNull(f.next());
        assertFalse(f.take(cut(1, "in")).other());
        assertNotNull(f.next(), "the first play starts by itself");
    }

    /** A touchdown that is taken back takes its points along; one that only blinks out of the list is not shown again. */
    @Test
    void theCorrectedScore() {
        List<Play> all = cut(999, "post").plays();
        int td = 0;
        while (all.get(td).td() == Play.Side.NONE) {
            td++;
        }
        String id = all.get(td).id();
        int rows = 1;
        while (cut(rows, "in").plays().stream().noneMatch(p -> p.id().equals(id))) {
            rows++;
        }
        Follow f = new Follow();
        f.take(cut(rows, "in"));
        List<String> seen = new ArrayList<>();
        drain(f, seen);
        assertEquals(id, f.current().id());
        Play p = f.current();
        assertEquals(new Follow.Score(p.homeScore(), p.awayScore()), f.score());
        assertTrue(f.score().home() + f.score().away() >= 6);

        f.take(cut(rows - 1, "in"));
        assertEquals(new Follow.Score(0, 0), f.score());
        assertNull(f.next());
        f.take(cut(rows, "in"));
        assertEquals(id, f.current().id(), "it is back, and so are we");
        assertNull(f.next(), "not a second time");
        assertTrue(f.score().home() + f.score().away() >= 6);

        // the same play, but no touchdown any more
        JsonObject changed = FootballFiles.until(FootballFiles.CLOSE, rows, "in");
        JsonObject row = FootballFiles.rows(changed).stream().filter(r -> r.get("id").getAsString().equals(id)).findFirst().orElseThrow();
        row.addProperty("text", "A.Somebody up the middle to PHI 1 for 3 yards.");
        row.addProperty("homeScore", 0);
        row.addProperty("awayScore", 0);
        row.remove("scoringType");
        changed.getAsJsonObject("header").getAsJsonArray("competitions").get(0).getAsJsonObject().getAsJsonArray("competitors")
                .forEach(t -> t.getAsJsonObject().addProperty("score", "0"));
        Follow.Change c = f.take(GameReader.game(changed.toString()));
        assertTrue(c.changed().stream().anyMatch(x -> x.id().equals(id)));
        assertEquals(id, f.current().id());
        assertEquals(new Follow.Score(0, 0), f.score());
    }

    @Test
    void aRealGameAsItsAnswersCameIn() {
        List<String> answers = FootballFiles.live();
        Follow f = new Follow();
        List<String> seen = new ArrayList<>();
        int tries = 0;
        int changed = 0;
        int h = 0;
        int a = 0;
        for (int i = 0; i < answers.size(); i++) {
            Follow.Change c = f.take(GameReader.game(answers.get(i)));
            if (i == 0) {
                f.join(2);
            } else {
                changed += c.changed().size();
                tries += c.tries().size();
                c.tries().forEach(p -> assertEquals(Extra.GOOD, p.xp()));
            }
            assertTrue(f.take(GameReader.game(answers.get(i))).nothing());
            for (Play p; (p = f.next()) != null; ) {
                assertFalse(seen.contains(p.id()));
                assertTrue(p.homeScore() >= h && p.awayScore() >= a, p::toString);
                h = p.homeScore();
                a = p.awayScore();
                seen.add(p.id());
                f.at(p);
            }
        }
        assertEquals(2, tries, "both touchdowns came without their extra point at first");
        assertTrue(changed >= 5, "plays were reworded after they came");
        assertTrue(f.done());
        assertEquals(23, h);
        assertEquals(41, a);
        // Milton's run came in after the two-minute warning that follows it, and is shown all the same
        List<Play> ps = f.tape().plays();
        List<String> all = ps.stream().map(Play::id).toList();
        assertEquals(all.size() - all.indexOf(seen.getFirst()), seen.size());
    }
}
