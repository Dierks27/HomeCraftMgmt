package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.show.Cue.What;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the owner learned from watching real games, as he wrote it down: his seven tests with his numbers, over three whole
 * games from the kickoff to the end, each play beginning where the last one ended.
 */
class LessonsTest {

    private record Scene(Play play, Show show, Stance before) {
    }

    private static final double STEP = 0.05;
    private static final List<Scene> ALL = new ArrayList<>();

    @BeforeAll
    static void playThemAll() throws IOException {
        for (String name : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers")) {
            try (InputStream in = new GZIPInputStream(LessonsTest.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
                Stance before = null;
                for (Play p : GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8)).plays()) {
                    Show s = Choreographer.show(p, before);
                    ALL.add(new Scene(p, s, before));
                    before = s.end();
                }
            }
        }
        assertTrue(ALL.size() > 450);
    }

    /** 1: closer than 1.1 at most 2% of the time, closer than 0.75 almost never. */
    @Test
    void nobodyStandsInsideAnybody() {
        long moments = 0;
        long close = 0;
        double closest = 99;
        Frame f = new Frame();
        for (Scene s : ALL) {
            for (double t = 0; t < s.show.length(); t += STEP) {
                s.show.at(t, f);
                double least = 99;
                for (int i = 0; i < Show.MEN; i++) {
                    for (int j = 0; j < i; j++) {
                        least = Math.min(least, Math.hypot(f.x[i] - f.x[j], f.z[i] - f.z[j]));
                    }
                }
                moments++;
                close += least < 1.1 ? 1 : 0;
                closest = Math.min(closest, least);
            }
        }
        assertTrue(close <= moments * 0.02, close + " of " + moments);
        assertTrue(closest > 0.75, "closest " + closest);
    }

    /** 2: nobody covers more than 1.3 blocks in a tick; ours are stricter: 13 yards a second for a few, 9.4 for all others. */
    @Test
    void nobodyIsQuickerThanAMan() {
        long steps = 0;
        long quick = 0;
        Frame f = new Frame();
        Frame last = new Frame();
        for (Scene s : ALL) {
            s.show.at(0, last);
            if (s.before != null && !cut(s.show, 0)) {
                for (int i = 0; i < Show.MEN; i++) {
                    assertEquals(s.before.x(i), last.x[i], 0.1, at(s.play) + " man " + i);
                    assertEquals(s.before.z(i), last.z[i], 0.1, at(s.play) + " man " + i);
                }
            }
            for (double t = STEP; t < s.show.length(); t += STEP) {
                s.show.at(t, f);
                boolean cut = cut(s.show, t);
                for (int i = 0; i < Show.MEN && !cut; i++) {
                    double v = Math.hypot(f.x[i] - last.x[i], f.z[i] - last.z[i]) / STEP;
                    assertTrue(v < 13.1, at(s.play) + " man " + i + " " + f.role[i] + " runs " + v + " at " + t);
                    steps++;
                    quick += v > 9.45 ? 1 : 0;
                }
                s.show.at(t, last);
            }
        }
        assertTrue(quick < steps * 0.001, quick + " of " + steps);
    }

    /** 3: a defender within 2.2 of the runner at every tackle, usually two; and no pile: the others stay off. */
    @Test
    void twoMenMakeATackle() {
        int tackles = 0;
        int two = 0;
        int others = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            for (Cue c : s.show.cues()) {
                if (c.what() == What.TACKLE || c.what() == What.SACK) {
                    s.show.at(c.t(), f);
                    int in = 0;
                    for (int i = c.man() < 11 ? 11 : 0, end = i + 11; i < end; i++) {
                        in += far(f, i, c.man()) < 2.2 ? 1 : 0;
                    }
                    assertTrue(in > 0, at(s.play) + ": he falls over alone");
                    tackles++;
                    two += in > 1 ? 1 : 0;
                    s.show.at(c.t() + 0.8, f);
                    for (int i = 0; i < Show.MEN; i++) {
                        others += i != c.man() && f.body[i] != Body.DOWN && far(f, i, c.man()) < 2.5 ? 1 : 0;
                    }
                }
            }
        }
        assertTrue(two > tackles * 0.95, two + " of " + tackles);
        assertTrue(others < tackles * 0.6, others + " others in " + tackles + " tackles");
    }

    /** 4: out of bounds is past the side line, without a tackle; who was pushed has somebody at him, who ran out has not. */
    @Test
    void outOfBoundsIsNoTackle() {
        int pushed = 0;
        int shoved = 0;
        int ran = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            Facts.Out out = s.play.facts().out();
            if (s.play.td() != Side.NONE || out != Facts.Out.RAN && out != Facts.Out.PUSHED) {
                continue;
            }
            assertTrue(s.show.cues().stream().noneMatch(c -> c.what() == What.TACKLE || c.what() == What.SACK), at(s.play));
            assertEquals(1, s.show.cues().stream().filter(c -> c.what() == What.OUT_OF_BOUNDS).count(), at(s.play));
            s.show.at(s.show.overAt(), f);
            int man = f.holder;
            assertTrue(Math.abs(f.z[man]) > 26.67 && Math.abs(f.ballZ) > 26.67, at(s.play) + " ends at " + f.z[man]);
            double near = nearest(s.show, man, s.show.overAt() - 0.7, s.show.overAt());
            if (out == Facts.Out.PUSHED) {
                pushed++;
                shoved += near < 1.8 ? 1 : 0;
            } else {
                ran++;
                assertTrue(near > 2, at(s.play) + ": somebody is at him, " + near);
            }
        }
        assertTrue(pushed > 15 && ran > 5, pushed + " " + ran);
        assertTrue(shoved > pushed * 0.95, shoved + " of " + pushed);
    }

    /** 5: only a kick that was blocked is shown as a blocked one; a flag with a block in its name is none. */
    @Test
    void aFlagIsNoBlockedKick() {
        for (Scene s : ALL) {
            if (s.show.cues().stream().anyMatch(c -> c.what() == What.BLOCKED && (s.show.extraAt() < 0 || c.t() < s.show.extraAt()))) {
                assertTrue(s.play.facts().blocked(), at(s.play));
            }
        }
        Play flag = SomePlays.play("flag", Side.HOME, Kind.PUNT, 30, 78, 67, 0, Side.NONE, Side.AWAY, false, false, false, Extra.NONE,
                "Punter punts 48 yards. Returner for 11 yards. Penalty on the Others: Illegal Block Above the Waist, blocked, out of bounds.",
                "Punter", "Returner");
        List<What> seen = Choreographer.show(flag, null).cues().stream().map(Cue::what).toList();
        assertFalse(seen.contains(What.BLOCKED) || seen.contains(What.OUT_OF_BOUNDS));
        assertTrue(seen.contains(What.TACKLE));
    }

    /** 6: the ball begins where it ended, but after a cut; and cuts are for a new half, a score and a few far ways. */
    @Test
    void theBallIsBroughtAndNeverJumps() {
        int cuts = 0;
        int brought = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            if (s.before == null || s.play.kind() == Kind.KICKOFF && cut(s.show, 0)) {
                continue;
            }
            if (cut(s.show, 0)) {
                cuts++;
                continue;
            }
            s.show.at(0, f);
            assertEquals(s.before.ballX(), f.ballX, 0.05, at(s.play));
            assertEquals(s.before.ballZ(), f.ballZ, 0.05, at(s.play));
            if (!s.play.kind().acted()) {
                continue;
            }
            // Somebody in stripes has had it, and it lies between the hash marks when they line up.
            boolean had = false;
            double x = f.ballX;
            double z = f.ballZ;
            for (double t = STEP; t < s.show.snapAt(); t += STEP) {
                s.show.at(t, f);
                had |= f.officialBall >= 0;
                assertEquals(-1, f.officialBall >= 0 ? f.holder : -1);
                assertTrue(Math.hypot(f.ballX - x, f.ballZ - z) < 2, at(s.play) + " the ball jumps at " + t);
                x = f.ballX;
                z = f.ballZ;
            }
            assertTrue(had, at(s.play));
            assertTrue(Math.abs(f.ballZ) < 3.2, at(s.play));
            brought++;
        }
        assertTrue(cuts < brought * 0.06, cuts + " cuts, " + brought + " times brought");
    }

    /** 7: in a timeout, at the two-minute warning and between two quarters nobody moves and nobody is somebody else. */
    @Test
    void inATimeoutNothingMoves() {
        int breaks = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            if (s.play.kind().acted() || s.before == null) {
                continue;
            }
            breaks++;
            for (double t = 0; t <= s.show.length(); t += 0.25) {
                s.show.at(t, f);
                for (int i = 0; i < Show.MEN; i++) {
                    assertEquals(s.before.x(i), f.x[i], 1e-4);
                    assertEquals(s.before.z(i), f.z[i], 1e-4);
                    assertEquals(s.before.body[i], f.body[i]);
                }
                assertArrayEquals(s.before.role, f.role);
                assertArrayEquals(s.before.named, f.named);
                assertEquals(s.before.ballX(), f.ballX, 1e-4);
                assertEquals(s.before.ballZ(), f.ballZ, 1e-4);
                assertEquals(s.before.ballY, f.ballY, 1e-4);
                assertEquals(s.before.holder, f.holder);
            }
            assertEquals(s.before.offense, s.show.end().offense, "the ball stays with the team that had it");
        }
        assertTrue(breaks > 40);
    }

    /** Whoever keeps his role is the same man with the same name, unless this play knows his name better. */
    @Test
    void aManStaysWhoHeIs() {
        int stayed = 0;
        Frame f = new Frame();
        Frame last = new Frame();
        for (Scene s : ALL) {
            s.show.at(0, last);
            double end = s.show.extraAt() >= 0 ? s.show.extraAt() - STEP : s.show.length();
            for (double t = 0; t < end; t += 0.2) { // nobody changes in the middle
                s.show.at(t, f);
                assertArrayEquals(last.role, f.role, at(s.play));
                assertArrayEquals(last.named, f.named, at(s.play));
            }
            for (int i = 0; i < Show.MEN && s.before != null; i++) {
                if (s.before.role[i] == Role.QUARTERBACK && has(f.role, i, Role.QUARTERBACK)) {
                    assertEquals(Role.QUARTERBACK, f.role[i], at(s.play) + ": the quarterback is another man");
                    stayed++;
                }
            }
            List<String> names = new ArrayList<>();
            for (int i = 0; i < Show.MEN; i++) {
                String n = i / 11 + f.named[i];
                assertFalse(f.named[i] != null && !f.named[i].isEmpty() && names.contains(n), at(s.play) + " " + f.named[i] + " is there twice");
                names.add(n);
            }
        }
        assertTrue(stayed > 200);
    }

    private static boolean has(Role[] all, int man, Role role) {
        for (int i = man / 11 * 11; i < man / 11 * 11 + 11; i++) {
            if (all[i] == role) {
                return true;
            }
        }
        return false;
    }

    @Test
    void aQuarterbackWhoRunsKeepsIt() {
        int kept = 0;
        for (Scene s : ALL) {
            if (s.play.keeper()) {
                kept++;
                assertTrue(s.show.cues().stream().noneMatch(c -> c.what() == What.HANDOFF), at(s.play));
            }
        }
        assertTrue(kept > 10);
        for (String how : List.of("Passer runs up the middle to 41 for 1 yard.", "(Shotgun) Passer runs right end to 49 for 9 yards.", "Passer runs left end to 44 for 4 yards.")) {
            Play p = SomePlays.play(how, Side.AWAY, Kind.RUN, 40, SomePlays.NO, how.contains("49") ? 49 : how.contains("44") ? 44 : 41, how.contains("right") ? 1 : how.contains("left") ? -1 : 0,
                    Side.NONE, Side.NONE, false, false, false, Extra.NONE, how, "Passer").with(Facts.of(Facts.Out.NO, true));
            Show s = Choreographer.show(p, null);
            assertEquals(List.of(), new Umpire().watch(p, s));
            Frame f = new Frame();
            for (double t = s.snapAt() + 0.35; t < s.overAt(); t += 0.1) {
                s.at(t, f);
                assertEquals(Role.QUARTERBACK, f.role[f.holder], how);
                assertEquals("Passer", f.name);
            }
        }
    }

    /** The two lines and the men in them have room; a blocker and his man go together. */
    @Test
    void theLinesHaveRoomAndBlockersGoInPairs() {
        Frame f = new Frame();
        Frame g = new Frame();
        double apart = 0;
        double slip = 0;
        int n = 0;
        for (Scene s : ALL.subList(0, 150)) {
            if (s.play.kind() != Kind.RUN && s.play.kind() != Kind.PASS && s.play.kind() != Kind.INCOMPLETE) {
                continue;
            }
            s.show.at(s.show.snapAt() - 0.02, f);
            for (int i = 0; i < Show.MEN; i++) {
                for (int j = 0; j < i; j++) {
                    if (f.role[i].big() && f.role[j].big()) {
                        assertTrue(far(f, i, j) > 1.95, at(s.play) + " " + f.role[i] + " and " + f.role[j] + ": " + far(f, i, j));
                    }
                }
            }
            for (double t = 0.95; t < 1.55; t += 0.1) { // they have met by then, across the strip that was between them
                s.show.at(s.show.snapAt() + t, f);
                s.show.at(s.show.snapAt() + t + 0.1, g);
                for (int i = 0; i < Show.MEN; i++) {
                    if (f.role[i] == Role.TACKLE && f.body[i] == Body.BLOCKING) {
                        int his = -1;
                        for (int e = i < 11 ? 11 : 0, last = e + 11; e < last; e++) {
                            his = his < 0 || far(f, e, i) < far(f, his, i) ? e : his;
                        }
                        apart += far(f, i, his);
                        slip += Math.abs(far(g, i, his) - far(f, i, his));
                        n++;
                    }
                }
            }
        }
        assertTrue(n > 200);
        assertEquals(1.7, apart / n, 0.12);
        assertTrue(slip / n < 0.05, "they slip " + slip / n);
    }

    /** A punt hangs for its distance / 14.5, at most 4.3 seconds, and the two from outside are there when it comes down. */
    @Test
    void aPuntHangsUntilTheOutsideMenAreThere() {
        int caught = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            if (s.play.kind() != Kind.PUNT || s.play.facts().blocked()) {
                continue;
            }
            double kick = s.show.cues().stream().filter(c -> c.what() == What.KICK).findFirst().orElseThrow().t();
            Cue down = s.show.cues().stream().filter(c -> c.what() == What.CATCH && c.t() > kick).findFirst().orElse(null);
            if (down == null) {
                continue;
            }
            s.show.at(kick, f);
            double far = Math.abs(down.x() - f.ballX);
            assertTrue(down.t() - kick > Math.min(4.3, far / 14.5) - 0.2 && down.t() - kick < 4.5, at(s.play) + " hangs " + (down.t() - kick));
            s.show.at(down.t(), f);
            double near = 99;
            for (int i = 0; i < Show.MEN; i++) {
                near = f.role[i] == Role.GUNNER ? Math.min(near, far(f, i, down.man())) : near;
            }
            assertTrue(near < 14 || Math.abs(down.x() - s.play.x0()) > 50, at(s.play) + ": the nearest one is " + near + " away");
            caught++;
        }
        assertTrue(caught > 8);
    }

    private static double nearest(Show s, int man, double from, double to) {
        Frame f = new Frame();
        double near = 99;
        for (double t = from; t <= to; t += STEP) {
            s.at(t, f);
            for (int i = man < 11 ? 11 : 0, end = i + 11; i < end; i++) {
                near = Math.min(near, far(f, i, man));
            }
        }
        return near;
    }

    private static double far(Frame f, int a, int b) {
        return Math.hypot(f.x[a] - f.x[b], f.z[a] - f.z[b]);
    }

    private static boolean cut(Show s, double t) {
        return s.cues().stream().anyMatch(c -> c.what() == What.CUT && c.t() > t - STEP - 1e-6 && c.t() <= t + 1e-6);
    }

    private static String at(Play p) {
        return p.id() + " Q" + p.quarter() + " " + p.clock() + " " + p.kind();
    }
}
