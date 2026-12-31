package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.sound.Clip.Kind;
import com.dierks.homecraft.football.sound.Evenings.Game;
import com.dierks.homecraft.football.sound.Evenings.Heard;
import com.dierks.homecraft.football.sound.Hank.Talk;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hank speaks seldom, never twice the same, and never of what one has not seen. */
class HankTest {

    /** These he always says: the calls, the greetings, and what nobody would forgive him for missing. */
    private static final Set<Kind> ALWAYS = EnumSet.of(Kind.TEAM, Kind.TD_ANY, Kind.SIGN_ON, Kind.NEW_GAME, Kind.TD_BIG, Kind.SAFETY, Kind.BLOCKED,
            Kind.LEAD, Kind.TIE, Kind.OVERTIME, Kind.FINAL, Kind.FINAL_CLOSE, Kind.FINAL_ROUT);

    private static List<List<Heard>> evenings(Talk talk) {
        List<List<Heard>> out = new ArrayList<>();
        for (int k = 0; k < 12; k++) {
            List<Game> games = new ArrayList<>(Evenings.GAMES);
            Collections.shuffle(games, new Random(k));
            out.add(Evenings.whole(Evenings.evening(Evenings.NOON + k * 86_400_000L), talk, games));
        }
        return out;
    }

    @Test
    void heTakesBreathers() {
        Map<Talk, Double> often = new HashMap<>();
        for (Talk talk : Talk.values()) {
            int plays = 0;
            int spoken = 0;
            for (List<Heard> evening : evenings(talk)) {
                int quiet = 9;
                for (Heard h : evening) {
                    plays++;
                    spoken += h.says().isEmpty() ? 0 : 1;
                    if (quiet < 2) {
                        assertTrue(h.says().stream().allMatch(s -> ALWAYS.contains(s.clip().kind())), h.says() + " so soon");
                    }
                    assertTrue(h.says().size() <= 2);
                    quiet = h.says().isEmpty() ? quiet + 1 : 0;
                }
            }
            often.put(talk, (double) plays / spoken);
        }
        assertTrue(often.get(Talk.NORMAL) > 5.5 && often.get(Talk.NORMAL) < 11, often.toString());
        assertTrue(often.get(Talk.LESS) > often.get(Talk.NORMAL) * 1.2 && often.get(Talk.MORE) < often.get(Talk.NORMAL), often.toString());
    }

    @Test
    void nothingTwiceAnEvening() {
        for (List<Heard> evening : evenings(Talk.MORE)) {
            Map<String, Integer> when = new HashMap<>();
            for (int i = 0; i < evening.size(); i++) {
                for (Hank.Say s : evening.get(i).says()) {
                    Integer before = when.put(s.clip().id(), i);
                    if (before != null) {
                        assertTrue(s.clip().kind() == Kind.TEAM || s.clip().kind() == Kind.TD_ANY && i - before >= 100, s.clip().id());
                        assertTrue(i - before > 8, s.clip().id() + " after " + (i - before));
                    }
                }
            }
        }
    }

    @Test
    void neverOverTheSnapNeverTooEarlyNeverTwoAtOnce() {
        for (Talk talk : Talk.values()) {
            for (Heard h : evenings(talk).get(0)) {
                double free = h.from();
                for (Hank.Say s : h.says()) {
                    assertTrue(s.at() >= free, "over himself: " + h.play().text());
                    free = s.end() + 0.29;
                    if (!h.play().kind().acted()) {
                        continue;
                    }
                    Kind k = s.clip().kind();
                    if (s.at() < h.show().snapAt()) {
                        assertTrue(s.end() <= h.show().snapAt() - 0.59, "over the snap: " + s);
                        assertTrue(Set.of(Kind.SIGN_ON, Kind.NEW_GAME, Kind.BIG_DOWN).contains(k), s.toString());
                    } else if (k == Kind.TEAM || k == Kind.TD_ANY) {
                        assertEquals(Evenings.cue(h.show(), Cue.What.TOUCHDOWN) + 0.15, s.at(), 1e-9);
                    } else {
                        assertTrue(s.at() >= Hank.over(h.show()) + 0.69, "before one has seen it: " + s + " in " + h.play().text());
                    }
                }
            }
        }
    }

    @Test
    void theRightTeamIsCalled() {
        int called = 0;
        int all = 0;
        for (Heard h : evenings(Talk.NORMAL).get(0)) {
            if (h.play().td() == Play.Side.NONE) {
                assertTrue(h.says().stream().noneMatch(s -> s.clip().kind() == Kind.TEAM || s.clip().kind() == Kind.TD_ANY || s.clip().kind() == Kind.TD_BIG));
                continue;
            }
            all++;
            called += h.says().isEmpty() ? 0 : 1;
            for (Hank.Say s : h.says()) {
                assertTrue(s.clip().kind() != Kind.TEAM || s.clip().words().contains(h.game().tape().team(h.play().td()).name()), s + " " + h.play().text());
            }
        }
        assertTrue(called >= all - 1 && all > 8, called + " of " + all);
    }

    /** Somebody lies on the grass: a touchdown is still called, but nothing else is said, in the next play neither. */
    @Test
    void nobodyJokesWhenSomebodyIsHurt() {
        int hurt = 0;
        for (Heard h : evenings(Talk.MORE).get(0)) {
            boolean before = h.i() > 0 && h.game().play(h.i() - 1).facts().hurt();
            if (h.play().facts().hurt() || before) {
                hurt++;
                assertTrue(h.says().stream().allMatch(s -> EnumSet.of(Kind.TEAM, Kind.TD_ANY, Kind.BIG_DOWN, Kind.NEW_GAME, Kind.SIGN_ON).contains(s.clip().kind())),
                        h.says() + " in " + h.play().text());
            }
        }
        assertTrue(hurt > 3, "somebody was hurt in these games");
    }

    @Test
    void theWhistleIsForTheBigOnesOnly() {
        int last = -100;
        int n = 0;
        for (List<Heard> evening : evenings(Talk.NORMAL)) {
            last = -100;
            for (int i = 0; i < evening.size(); i++) {
                for (Hank.Say s : evening.get(i).says()) {
                    if (s.whistle()) {
                        assertTrue(s.clip().kind() == Kind.TD_BIG || s.clip().kind() == Kind.LONG);
                        assertTrue(Hank.gain(evening.get(i).play(), evening.get(i).show()) >= 40);
                        assertTrue(i - last >= 12);
                        assertEquals(s.at() + Hank.WHISTLE, s.speaks());
                        last = i;
                        n++;
                    }
                }
            }
        }
        assertTrue(n > 12, "whistles " + n);
    }

    @Test
    void theSignOnComesOnceAndAPlayOfTonightIsNotToldAgain() {
        Evening e = Evenings.evening(Evenings.NOON);
        Game g = Evenings.GAMES.getFirst();
        Heard first = Evenings.watch(e, Talk.NORMAL, g, 0);
        assertEquals("sign_on_1", first.says().getFirst().clip().id(), "the one they love");
        assertTrue(first.from() <= first.says().getFirst().at() - 0.39);
        assertEquals(List.of(), Evenings.watch(e, Talk.NORMAL, g, 0).says());
        assertFalse(Evenings.whole(e, Talk.NORMAL, List.of(g)).stream().flatMap(h -> h.says().stream()).anyMatch(s -> s.clip().kind() == Kind.SIGN_ON));
        e.watched(Evenings.NOON + Evening.APART + 1);
        Clip second = Evenings.watch(e, Talk.NORMAL, g, 0).says().getFirst().clip();
        assertTrue(second.kind() == Kind.SIGN_ON && !second.id().equals("sign_on_1"), second.id());
    }

    /** He was not heard: then he still has to say good evening. */
    @Test
    void aSignOnThatWasNeverSentIsKept() {
        Evening e = Evenings.evening(Evenings.NOON);
        Game g = Evenings.GAMES.getFirst();
        assertEquals(1, Evenings.HANK.says(e, Talk.NORMAL, g.tape(), 0, g.shows().getFirst(), 0).size());
        assertEquals(Kind.SIGN_ON, Evenings.watch(e, Talk.NORMAL, g, 1).says().getFirst().clip().kind());
    }

    /** What he says to the play before may not run into the next one's snap, nor into his own next word. */
    @Test
    void aShowingBeginsEarlierWhenHeIsStillTalking() {
        Game g = Evenings.GAMES.getFirst();
        double snap = g.shows().get(5).snapAt();
        assertEquals(2, Hank.begins(2, List.of(), g.shows().get(5), 0));
        assertEquals(snap - 4 - Hank.BREATH, Hank.begins(snap - 3, List.of(), g.shows().get(5), 4));
        Hank.Say big = new Hank.Say(new Clip("x", Kind.BIG_DOWN, "x", 2), snap - 3, false);
        assertEquals(snap - 3 - 2 - Hank.BREATH, Hank.begins(snap - 4, List.of(big), g.shows().get(5), 2));
    }

    /** One line only: when the lines for something are used up he is quiet. */
    @Test
    void withoutLinesHeIsQuiet() {
        Hank mute = new Hank(List.of());
        for (Game g : Evenings.GAMES) {
            Evening e = Evenings.evening(1);
            for (int i = 0; i < g.shows().size(); i++) {
                assertEquals(List.of(), mute.says(e, Talk.MORE, g.tape(), i, g.shows().get(i), 0));
            }
        }
    }
}
