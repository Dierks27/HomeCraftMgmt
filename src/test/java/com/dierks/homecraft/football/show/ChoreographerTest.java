package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every play is watched from beginning to end by the {@link Umpire}. */
class ChoreographerTest {

    @Test
    void everyKindOfPlayIsRightForBothTeams() {
        List<String> wrong = new ArrayList<>();
        for (Side s : new Side[]{Side.HOME, Side.AWAY}) {
            for (Play p : SomePlays.byHand(s)) {
                wrong.addAll(new Umpire().watch(p, Choreographer.show(p, null)));
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void aLongRowOfPlaysIsRightEachBeginningWhereTheLastEnded() {
        Random r = new Random(77);
        Umpire umpire = new Umpire();
        List<String> wrong = new ArrayList<>();
        Stance before = null;
        for (int i = 0; i < 350; i++) {
            Play p = SomePlays.any(r, "row" + i);
            Show s = Choreographer.show(p, before);
            wrong.addAll(umpire.watch(p, s));
            if (before != null && !cut(s)) {
                Frame f = new Frame();
                s.at(0, f);
                for (int m = 0; m < Show.MEN; m++) {
                    assertEquals(before.x(m), f.x[m], 0.05, "man " + m + " of " + p.id() + " starts elsewhere");
                    assertEquals(before.z(m), f.z[m], 0.05);
                }
            }
            before = s.end();
        }
        assertEquals(List.of(), wrong);
        assertTrue(umpire.closest >= Show.BODY, "closest " + umpire.closest);
    }

    /** No play may fall back to everybody standing about: the umpire wouldn't notice. */
    @Test
    void nothingGoesWrongInside() {
        Random r = new Random(3);
        List<Play> plays = new ArrayList<>(SomePlays.byHand(Side.AWAY));
        for (int i = 0; i < 500; i++) {
            plays.add(SomePlays.any(r, "in" + i));
        }
        for (Play p : plays) {
            if (p.kind().acted()) {
                Director d = new Director(p, Choreographer.seed(p.id()), false);
                d.direct();
                d.d.play(false);
                assertTrue(d.d.over < Drill.LONGEST, p.id() + " never ends");
            }
        }
    }

    @Test
    void theSamePlayIsTheSameShow() {
        for (Play p : SomePlays.byHand(Side.HOME)) {
            Show a = Choreographer.show(p, null);
            Show b = Choreographer.show(p, null);
            assertEquals(a.length(), b.length());
            assertEquals(a.cues(), b.cues());
            Frame f = new Frame();
            Frame g = new Frame();
            for (double t = 0; t < a.length(); t += 0.37) {
                a.at(t, f);
                b.at(t, g);
                assertArrayEquals(f.x, g.x);
                assertArrayEquals(f.z, g.z);
                assertEquals(f.ballX, g.ballX);
            }
        }
    }

    /** Whoever comes in later sees the same play: only the way to the line-up differs, not what each role does. */
    @Test
    void whatWasBeforeChangesOnlyTheJog() {
        List<Play> plays = SomePlays.byHand(Side.HOME);
        Play first = plays.get(0);
        Play run = SomePlays.play("again", Side.HOME, Kind.RUN, 34, SomePlays.NO, 39, 1, Side.NONE, Side.NONE, false, false, false,
                Extra.NONE, "Back right guard for 5 yards.", "Back");
        Show alone = Choreographer.show(run, null);
        Show after = Choreographer.show(run, Choreographer.show(first, null).end());
        assertFalse(cut(after));
        assertTrue(after.snapAt() > alone.snapAt() + 0.8 && after.snapAt() < alone.snapAt() + 6);
        Frame f = new Frame();
        Frame g = new Frame();
        for (double t = 0; t < alone.length() - alone.snapAt(); t += 0.21) {
            alone.at(alone.snapAt() + t, f);
            after.at(after.snapAt() + t, g);
            assertEquals(f.ballX, g.ballX, 0.02);
            assertEquals(f.ballZ, g.ballZ, 0.02);
            assertArrayEquals(sorted(f.x), sorted(g.x), 0.02);
        }
    }

    @Test
    void elevenOnEachSideAndEachWhereHeBelongsAtTheSnap() {
        for (Side s : new Side[]{Side.HOME, Side.AWAY}) {
            Show show = Choreographer.show(SomePlays.byHand(s).get(0), null);
            Frame f = new Frame();
            show.at(show.snapAt() - 0.01, f);
            for (int i = 0; i < Show.MEN; i++) {
                boolean theirs = i < 11 != (s == Side.HOME);
                double line = s == Side.HOME ? 30 : 70;
                double past = (f.x[i] - line) * s.way();
                assertTrue(theirs ? past > 0.4 : past < -0.4, "man " + i + " is offside: " + past);
                // Ours look toward the goal they attack, theirs back at them.
                assertTrue(Math.cos(f.heading[i]) * s.way() * (theirs ? -1 : 1) > 0.7, "man " + i + " looks the wrong way");
            }
            assertEquals(1, count(f, Role.QUARTERBACK));
            assertEquals(1, count(f, Role.CENTER));
        }
    }

    @Test
    void aNameIsNeverToldBeforeHeHasTheBall() {
        for (Play p : SomePlays.byHand(Side.HOME)) {
            Show s = Choreographer.show(p, null);
            Frame f = new Frame();
            double had = s.cues().stream().filter(c -> c.what() == Cue.What.CATCH || c.what() == Cue.What.INTERCEPTION || c.what() == Cue.What.RECOVERY)
                    .mapToDouble(Cue::t).min().orElse(0);
            for (double t = 0; t < had - 0.01; t += 0.05) {
                s.at(t, f);
                assertTrue(f.name.isEmpty() || f.name.equals(p.who().get(0)), p.id() + " tells " + f.name + " at " + t);
            }
        }
        Show pass = Choreographer.show(named("pass-short"), null);
        Frame f = new Frame();
        pass.at(pass.overAt(), f);
        assertEquals("End", f.name);
        Show pick = Choreographer.show(named("pick"), null);
        pick.at(pick.overAt(), f);
        assertEquals("Thief", f.name);
        assertTrue(f.holder >= 11);
    }

    /** Run back and only then lost: the returner has it between the two, and it comes loose where the sentence says. */
    @Test
    void aReturnerHasTheBallUntilHeLosesIt() {
        for (Object[] w : new Object[][]{{"kickoff-lost", 98 - 34, 63, true}, {"kickoff-kept", 99 - 27, 37, false}, {"punt-lost", 77 + 3, 81, true}}) {
            Play p = named((String) w[0]);
            Show s = Choreographer.show(p, null);
            Frame f = new Frame();
            double caught = at(s, Cue.What.CATCH);
            double lost = at(s, Cue.What.FUMBLE);
            assertTrue(lost > caught + 0.5, p.id());
            s.at((caught + lost) / 2, f);
            assertEquals("Returner", f.name, p.id());
            assertTrue(f.holder >= 11, p.id());
            s.at(lost, f);
            assertEquals((int) w[1], f.ballX, 1, p.id());
            s.at(s.length(), f);
            assertEquals("Finder", f.name, p.id());
            assertEquals(w[3], f.holder < 11, p.id());
            assertEquals((int) w[2], f.ballX, 0.5, p.id());
        }
    }

    @Test
    void afterALateralNoWrongNameStandsOverTheBall() {
        Show s = Choreographer.show(named("pass-lateral"), null);
        Frame f = new Frame();
        s.at(at(s, Cue.What.CATCH) + 0.02, f);
        assertEquals("End", f.name);
        for (double t = s.snapAt() + 1; t < s.length(); t += 0.05) {
            s.at(t, f);
            assertTrue(f.ballX < 46.5 || f.name.isEmpty(), f.name + " at " + f.ballX);
        }
    }

    /** On a long way to the end zone a few go along; the others don't follow in a row. */
    @Test
    void nobodyRunsInAQueueBehindALongReturn() {
        Show s = Choreographer.show(named("punt-score"), null);
        Frame f = new Frame();
        s.at(at(s, Cue.What.TOUCHDOWN), f);
        int near = 0;
        for (int i = 0; i < Show.MEN; i++) {
            near += i != f.holder && Math.hypot(f.x[i] - f.x[f.holder], f.z[i] - f.z[f.holder]) < 12 ? 1 : 0;
        }
        assertTrue(near >= 2 && near <= 9, near + " are with him");
    }

    private static double at(Show s, Cue.What what) {
        return s.cues().stream().filter(c -> c.what() == what).mapToDouble(Cue::t).findFirst().orElseThrow();
    }

    @Test
    void afterATouchdownComesTheExtraPointAsItsOwnScene() {
        Show s = Choreographer.show(named("run-goal"), null);
        assertTrue(s.extraAt() > s.overAt());
        assertTrue(s.cues().stream().anyMatch(c -> c.what() == Cue.What.CUT && c.t() == s.extraAt()));
        assertTrue(s.cues().stream().anyMatch(c -> c.what() == Cue.What.GOOD && c.t() > s.extraAt()));
        assertTrue(last(named("run-long-score"), Cue.What.NO_GOOD));
        assertTrue(last(named("pass-score"), Cue.What.GOOD));
        assertTrue(last(named("pass-run-score"), Cue.What.NO_GOOD));
        assertEquals(-1, Choreographer.show(named("run-end"), null).extraAt());
    }

    @Test
    void aGoodKickGoesBetweenThePostsAndABadOneDoesNot() {
        for (String name : List.of("field-goal", "field-goal-miss")) {
            Show s = Choreographer.show(named(name), null);
            Frame f = new Frame();
            boolean through = false;
            for (double t = s.snapAt(); t < s.length(); t += 0.005) {
                s.at(t, f);
                if (f.ballX >= 110) {
                    through = Math.abs(f.ballZ) < 3.08 && f.ballY > 3.34;
                    break;
                }
            }
            assertEquals(name.equals("field-goal"), through, name);
        }
    }

    @Test
    void mostPlaysTakeAFewSecondsAndSomebodyMakesTheTackle() {
        Random r = new Random(12);
        List<Double> lengths = new ArrayList<>();
        int tackles = 0;
        int alone = 0;
        Frame f = new Frame();
        for (int i = 0; i < 400; i++) {
            Play p = SomePlays.any(r, "t" + i);
            Show s = Choreographer.show(p, null);
            if (p.kind() == Kind.RUN || p.kind() == Kind.PASS || p.kind() == Kind.INCOMPLETE || p.kind() == Kind.SACK) {
                lengths.add((s.extraAt() > 0 ? s.extraAt() : s.length()) - s.snapAt() + Director.LINED_UP);
            }
            for (Cue c : s.cues()) {
                if (c.what() == Cue.What.TACKLE || c.what() == Cue.What.SACK) {
                    s.at(c.t(), f);
                    double near = 99;
                    for (int m = 0; m < Show.MEN; m++) {
                        if (m / 11 != c.man() / 11) {
                            near = Math.min(near, Math.hypot(f.x[m] - f.x[c.man()], f.z[m] - f.z[c.man()]));
                        }
                    }
                    tackles++;
                    alone += near > 2 ? 1 : 0;
                }
            }
        }
        Collections.sort(lengths);
        double middle = lengths.get(lengths.size() / 2);
        assertTrue(middle > 4.5 && middle < 9, "the usual play takes " + middle);
        assertTrue(alone * 20 < tackles, alone + " of " + tackles + " fall over alone");
    }

    @Test
    void whatIsNoPlayOrMakesNoSenseIsStillAShow() {
        double no = Double.NaN;
        List<Play> odd = new ArrayList<>();
        for (Kind k : Kind.values()) {
            for (Side td : Side.values()) {
                odd.add(new Play("odd" + k + td, 9, null, Side.NONE, k, no, no, no, 7, -1, 99, false, td, true, true, td, Extra.TWO, List.of(), null, 0, 0));
                odd.add(new Play("far" + k + td, 1, "", Side.AWAY, k, 400, -300, 1e9, 0, 0, 0, true, td, false, false, Side.HOME, Extra.MISS, List.of("A"), "BLOCKED FUMBLES MUFFS touchback", 0, 0));
            }
        }
        Stance before = null;
        Frame f = new Frame();
        for (Play p : odd) {
            Show s = Choreographer.show(p, before);
            assertTrue(s.length() > 0 && s.length() < 90, p.id());
            for (double t = -1; t < s.length() + 1; t += 0.25) {
                s.at(t, f);
                for (int i = 0; i < Show.MEN; i++) {
                    assertTrue(Math.abs(f.x[i] - 50) < 65 && Math.abs(f.z[i]) < 30, p.id());
                }
            }
            before = s.end();
        }
    }

    @Test
    void everybodyWaitsAtTheLineForThePlayThatIsNotKnownYet() {
        Show last = Choreographer.show(SomePlays.byHand(Side.HOME).get(0), null);
        Show wait = Choreographer.waiting(Side.HOME, 34, last.end());
        assertFalse(cut(wait));
        assertTrue(wait.cues().isEmpty());
        Frame f = new Frame();
        wait.at(999, f);
        assertEquals(34, f.ballX, 0.01);
        assertEquals(-1, f.holder);
        // And the real one then starts from there nearly at once.
        Play next = SomePlays.play("next", Side.HOME, Kind.RUN, 34, SomePlays.NO, 36, 0, Side.NONE, Side.NONE, false, false, false, Extra.NONE, "Back up the middle.", "Back");
        Show s = Choreographer.show(next, wait.end());
        assertFalse(cut(s));
        assertEquals(List.of(), new Umpire().watch(next, s));
    }

    private static boolean cut(Show s) {
        return !s.cues().isEmpty() && s.cues().get(0).what() == Cue.What.CUT && s.cues().get(0).t() == 0;
    }

    private static boolean last(Play p, Cue.What what) {
        Show s = Choreographer.show(p, null);
        return s.cues().stream().anyMatch(c -> c.what() == what && c.t() > s.extraAt());
    }

    private static Play named(String name) {
        return SomePlays.byHand(Side.HOME).stream().filter(p -> p.id().equals(name)).findFirst().orElseThrow();
    }

    private static double[] sorted(double[] a) {
        double[] b = a.clone();
        java.util.Arrays.sort(b);
        return b;
    }

    private static int count(Frame f, Role role) {
        int n = 0;
        for (Role r : f.role) {
            n += r == role ? 1 : 0;
        }
        return n;
    }
}
