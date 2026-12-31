package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Whoever runs faces where he runs, as in a real game; the few who go backwards are named here, and are slow. */
class FacingTest {

    private static final double STEP = 0.05;
    /** Yards a second: faster than this is no jog any more. */
    private static final double JOG = 3.5;
    /** Who may go back with his face to the play: the first steps of the defense, the passer, and whoever blocks or is blocked. */
    private static final Set<Role> BACKPEDAL = EnumSet.of(Role.CORNERBACK, Role.SAFETY, Role.LINEBACKER, Role.QUARTERBACK);

    /** One man in one step: how fast, and how far his body is turned from his way, degrees. */
    private record Going(Show show, int man, double t, double speed, double off, double turned, Role role, Body body, double head) {
    }

    private interface Eye {
        void sees(Going g);
    }

    private static double off(double a, double b) {
        return Math.abs(Math.toDegrees(Math.IEEEremainder(a - b, 2 * Math.PI)));
    }

    /** Every man in every step; his way is taken over a fifth of a second, or a shove would count. */
    private static void watch(Show s, Eye eye) {
        Frame was = new Frame();
        Frame f = new Frame();
        Frame next = new Frame();
        for (double t = 0.1; t < s.length() - 0.1; t += STEP) {
            double at = t;
            if (s.cues().stream().anyMatch(c -> c.what() == Cue.What.CUT && Math.abs(c.t() - at) < 0.2)) {
                continue;
            }
            s.at(t - 0.1, was);
            s.at(t, f);
            s.at(t + 0.1, next);
            for (int i = 0; i < Show.MEN; i++) {
                double dx = next.x[i] - was.x[i];
                double dz = next.z[i] - was.z[i];
                eye.sees(new Going(s, i, t, Math.hypot(dx, dz) / 0.2, off(Math.atan2(dz, dx), f.heading[i]), off(next.heading[i], was.heading[i]) / 0.2,
                        f.role[i], f.body[i], off(f.head[i], f.heading[i])));
            }
        }
    }

    private static List<Show> many(int n) {
        List<Show> out = new ArrayList<>();
        for (Side s : new Side[]{Side.HOME, Side.AWAY}) {
            for (Play p : SomePlays.byHand(s)) {
                out.add(Choreographer.show(p, null));
            }
        }
        Random r = new Random(11);
        Stance before = null;
        for (int i = 0; i < n; i++) {
            Play p = SomePlays.any(r, "facing" + i);
            Show s = Choreographer.show(p, before);
            before = s.end();
            out.add(s);
        }
        return out;
    }

    @Test
    void whoeverRunsFacesWhereHeRuns() {
        long[] all = new long[3];
        Map<Role, Integer> strange = new EnumMap<>(Role.class);
        Map<String, Double> back = new HashMap<>();
        List<String> wrong = new ArrayList<>();
        for (Show s : many(260)) {
            back.clear();
            watch(s, g -> {
                if (g.speed > JOG) {
                    all[0]++;
                    if (g.off > 60) {
                        all[1]++;
                        if (g.body != Body.BACKING && g.body != Body.BLOCKING && g.body != Body.WRAPPING) {
                            strange.merge(g.role, 1, Integer::sum);
                        } else if (g.body == Body.BACKING && !BACKPEDAL.contains(g.role)) {
                            strange.merge(g.role, 1, Integer::sum);
                        }
                    }
                }
                if (g.body == Body.BACKING && g.speed > 5.8) {
                    all[2]++; // the moment he turns, or a jump out of the runner's way
                }
                if (g.body == Body.BACKING && g.speed > 3) {
                    double so = back.merge(g.man + " " + g.role, STEP, Double::sum);
                    if (so > 2.2) {
                        wrong.add(g.role + " goes back for " + so + " s");
                    }
                }
            });
        }
        assertEquals(List.of(), wrong);
        assertTrue(all[0] > 100_000, "ran: " + all[0]);
        assertTrue(all[1] < all[0] * 0.03, "turned away from their way: " + 100.0 * all[1] / all[0] + " %");
        assertTrue(all[2] < all[0] * 0.002, "backwards at full speed: " + 100.0 * all[2] / all[0] + " %");
        int others = strange.values().stream().mapToInt(Integer::intValue).sum();
        assertTrue(others < all[0] * 0.007, "and nobody told them to: " + 100.0 * others / all[0] + " % " + strange);
    }

    @Test
    void nobodySpinsRoundAtOnce() {
        for (Show s : many(60)) {
            watch(s, g -> assertTrue(g.turned < 480, g.role + " turns " + g.turned + " degrees a second at " + g.t));
        }
    }

    @Test
    void aHeadTurnsOnlyAsFarAsANeckDoes() {
        for (Show s : many(60)) {
            watch(s, g -> assertTrue(g.head < 78, g.role + " looks " + g.head + " degrees aside"));
        }
    }

    @Test
    void theOfficialsRunFacingTheirWayToo() {
        long all = 0;
        long bad = 0;
        Frame f = new Frame();
        Frame g = new Frame();
        for (Show s : many(80)) {
            for (double t = 0; t < s.length() - 0.2; t += 0.1) {
                s.at(t, f);
                s.at(t + 0.1, g);
                for (int i = 0; i < Show.OFFICIALS; i++) {
                    double dx = g.officialX[i] - f.officialX[i];
                    double dz = g.officialZ[i] - f.officialZ[i];
                    double v = Math.hypot(dx, dz) / 0.1;
                    if (v > JOG && v < 14) {
                        all++;
                        bad += off(Math.atan2(dz, dx), f.officialHeading[i]) > 60 ? 1 : 0;
                    }
                }
            }
        }
        assertTrue(all > 1000 && bad < all * 0.03, bad + " of " + all);
    }

    private static Show one(Kind kind, double from, double caught, double to, String text, int which) {
        return Choreographer.show(SomePlays.play("face" + which, Side.HOME, kind, from, caught, to, 1, Side.NONE, Side.NONE, false, false, false,
                Extra.NONE, text, "Smith", "Jones"), null);
    }

    /** The first yards of the deep men go backwards, and when they really run they have turned. */
    @Test
    void theDeepMenBackpedalAndThenTurnAndRun() {
        int backed = 0;
        int ran = 0;
        for (int k = 0; k < 12; k++) {
            Show s = one(Kind.PASS, 30, 62, 64, "Smith pass deep right to Jones for 34 yards.", k);
            boolean[] back = new boolean[Show.MEN];
            boolean[] run = new boolean[Show.MEN];
            watch(s, g -> {
                if (g.role == Role.CORNERBACK || g.role == Role.SAFETY) {
                    double since = g.t - s.snapAt();
                    back[g.man] |= since > 0 && since < 1.5 && g.body == Body.BACKING && g.speed > 1.5;
                    run[g.man] |= since > 1.5 && g.speed > 6 && g.off < 45;
                }
            });
            for (int i = 0; i < Show.MEN; i++) {
                backed += back[i] ? 1 : 0;
                ran += back[i] && run[i] ? 1 : 0;
            }
        }
        assertTrue(backed >= 36, "went back at first: " + backed);
        assertTrue(ran >= 24, "then ran: " + ran);
    }

    /** He goes back from the line with his eyes down the field, and nobody ever sees the passer run away from it. */
    @Test
    void thePasserDropsBackLookingDownTheField() {
        for (int k = 0; k < 12; k++) {
            Show s = one(Kind.PASS, 40, 48, 52, "Smith pass short right to Jones for 12 yards.", k);
            double thrown = s.cues().stream().filter(c -> c.what() == Cue.What.THROW).findFirst().orElseThrow().t();
            Frame f = new Frame();
            for (double t = s.snapAt() + 0.1; t < thrown; t += STEP) {
                s.at(t, f);
                for (int i = 0; i < Show.MEN; i++) {
                    if (f.role[i] == Role.QUARTERBACK) {
                        assertTrue(Math.cos(f.head[i]) > 0.3, "looks away at " + t);
                    }
                }
            }
        }
    }

    /** They don't all start in the same moment: the line first, the deep men a little later. */
    @Test
    void theyDontStartAllAtOnce() {
        double spread = 0;
        for (int k = 0; k < 10; k++) {
            Show s = one(Kind.PASS, 40, 48, 52, "Smith pass short right to Jones for 12 yards.", k);
            double[] first = new double[Show.MEN];
            watch(s, g -> {
                if (g.t > s.snapAt() && g.speed > 1 && first[g.man] == 0) {
                    first[g.man] = g.t - s.snapAt();
                }
            });
            double[] in = java.util.Arrays.stream(first).filter(x -> x > 0).sorted().toArray();
            spread += in[in.length - 4] - in[3];
        }
        assertTrue(spread / 10 > 0.25, "all within " + spread / 10 + " s");
    }

    /** After the whistle they walk back to their own sides, not all to where the ball is. */
    @Test
    void afterTheWhistleNobodyIsDrawnToTheBall() {
        long[] n = new long[2];
        for (Show s : many(80)) {
            Frame f = new Frame();
            watch(s, g -> {
                if (g.t > s.overAt() + 0.6 && s.extraAt() < 0 && g.speed > 1.2) {
                    s.at(g.t, f);
                    Frame next = new Frame();
                    s.at(g.t + 0.1, next);
                    double way = Math.atan2(next.z[g.man] - f.z[g.man], next.x[g.man] - f.x[g.man]);
                    n[0]++;
                    n[1] += off(way, Math.atan2(f.ballZ - f.z[g.man], f.ballX - f.x[g.man])) < 25 ? 1 : 0;
                }
            });
        }
        assertTrue(n[1] < n[0] * 0.5, 100.0 * n[1] / n[0] + " % go to the ball");
    }
}
