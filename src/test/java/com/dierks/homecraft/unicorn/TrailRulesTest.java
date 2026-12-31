package com.dierks.homecraft.unicorn;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The band behind a gliding unicorn: without a gap, the right way round from both sides, and always at an end. */
class TrailRulesTest {

    private static final Vector3d EAST = new Vector3d(0, 0, 1);

    /** A point of a sheet: {@code across} -0.5 at the first stripe to 0.5 at the last, {@code along} 0 at its foot to 1. */
    private static Vector3d on(TrailRules.Sheet s, double across, double along) {
        Vector3f size = TrailRules.stretch(TrailRules.WIDE, s.length());
        double dots = TrailRules.STRIPES * 9;
        // where the letters are, by the game's own reckoning: 27 dots left of the middle, one more to the right, 9 up
        Vector3f p = new Vector3f((float) (TrailRules.DOT * (1 + across * dots)) * size.x,
                (float) (TrailRules.DOT * 9 * along) * size.y, 0);
        s.turn().transform(p).add(TrailRules.place(s, TrailRules.WIDE));
        return new Vector3d(s.from()).add(p);
    }

    @Test
    void aSheetGoesFromOnePlaceToTheNext() {
        Vector3d a = new Vector3d(3000, -20, 3000);
        Vector3d b = new Vector3d(3001.4, -20.46, 3000.3);
        for (boolean front : new boolean[]{true, false}) {
            TrailRules.Sheet s = TrailRules.sheet(a, b, null, EAST, 30, front);
            assertEquals(TrailRules.UNDER, on(s, 0, 0).distance(a), 0.02, "it begins just before it");
            assertTrue(on(s, 0, 1).distance(b) < 0.02, "it ends there");
            assertTrue(TrailRules.on(s, 0.25, 0.5).distance(on(s, -0.25, 0.5)) < 0.01, "the dust lies where the letters do");
            assertEquals(TrailRules.WIDE, on(s, -0.5, 0.5).distance(on(s, 0.5, 0.5)), 1e-3);
        }
    }

    /** From below the stripes stand where they stand from above, the first on top. */
    @Test
    void bothSidesShowTheSameStripes() {
        Vector3d a = new Vector3d(0, 0, 0);
        for (Vector3d b : List.of(new Vector3d(1.4, -0.5, 0), new Vector3d(-1, -0.4, 1), new Vector3d(0.2, -0.3, -1.4),
                new Vector3d(0, -1.5, 0))) {
            TrailRules.Sheet up = TrailRules.sheet(a, b, null, EAST, 30, true);
            TrailRules.Sheet down = TrailRules.sheet(a, b, null, EAST, 30, false);
            assertTrue(on(up, -0.4, 0.5).distance(on(down, 0.4, 0.5)) < 0.02);
            if (b.x != 0 || b.z != 0) {
                assertTrue(on(up, -0.5, 0.5).y > on(up, 0.5, 0.5).y + 0.5, "the first stripe is on top");
            }
            Vector3f faces = up.turn().transform(new Vector3f(0, 0, 1));
            Vector3f back = down.turn().transform(new Vector3f(0, 0, 1));
            assertEquals(-1, faces.dot(back), 1e-3, "they look away from each other");
            assertTrue(faces.y > -1e-6);
        }
    }

    /** Laid as in the game: {@code way} is where the server hears of the unicorn, tick by tick, {@code eyes} who looks on. */
    private static List<TrailRules.Sheet> laid(List<Vector3d> way, Function<Integer, List<Vector3d>> eyes) {
        TrailLine line = new TrailLine();
        List<TrailRules.Sheet> band = new ArrayList<>();
        for (int t = 0; t < way.size(); t++) {
            assertTrue(line.goesTo(way.get(t), 0.05, true));
            for (int i = line.steps(); i > 0; i--) {
                Vector3d to = line.next(way.get(t));
                if (to == null) {
                    break;
                }
                if (line.cuts(to)) {
                    band.add(line.lay(to, eyes.apply(t).stream().map(e -> new Vector3d(e).sub(to).normalize()).toList())[0]);
                }
            }
        }
        return band;
    }

    /** The next piece begins under the end of the last one, on both edges, and its stripes go on where they were. */
    private static void isWhole(List<TrailRules.Sheet> band) {
        for (int i = 1; i < band.size(); i++) {
            TrailRules.Sheet last = band.get(i - 1);
            TrailRules.Sheet next = band.get(i);
            Vector3d on = next.turn().transform(new Vector3d(0, 1, 0));
            for (double across : new double[]{-0.5, 0, 0.5}) {
                Vector3d step = new Vector3d(on(next, across, 0)).sub(on(last, across, 1));
                double gap = step.dot(on);
                // (each letter of the last one lacks a dot at its end, a ninth of its length, which the next has to cover)
                assertTrue(gap < -last.length() / 9 || across != 0 && gap < 0, "a gap of " + gap + " at piece " + i);
                double aside = Math.abs(step.dot(next.turn().transform(new Vector3d(1, 0, 0))));
                assertTrue(aside < TrailRules.WIDE / TrailRules.STRIPES / 6, "a stripe jumps by " + aside + " at piece " + i);
                double off = step.sub(new Vector3d(on).mul(gap)).length();
                assertTrue(off < TrailRules.WIDE / 7, "a step of " + off + " at piece " + i);
            }
        }
    }

    /** A flight that turns {@code turns} degrees a tick, heard of by fits and starts when {@code halting}. */
    private static List<Vector3d> flight(double speed, IntToDoubleFunction turns, int ticks, boolean halting) {
        Random r = new Random(5);
        List<Vector3d> way = new ArrayList<>();
        Vector3d at = new Vector3d();
        double yaw = 0;
        for (int t = 0; t < ticks; t++) {
            yaw += turns.applyAsDouble(t);
            at.add(Math.cos(Math.toRadians(yaw)) * speed, -0.16, Math.sin(Math.toRadians(yaw)) * speed);
            way.add(new Vector3d(at));
            if (halting && t > 0 && r.nextInt(5) == 0) {
                way.set(t, new Vector3d(way.get(t - 1))); // nothing was heard: two steps at once the next time
            }
        }
        return way;
    }

    /** At any speed and in every bend a horse in the air can take, and fewer pieces than there may be. */
    @Test
    void theBandHasNoGap() {
        for (double speed : new double[]{0.3, 0.475, 0.7}) {
            for (boolean halting : new boolean[]{false, true}) {
                List<TrailRules.Sheet> band = laid(flight(speed, t -> t % 90 > 60 ? 6 : t % 90 > 30 ? -4 : 0, 300, halting),
                        t -> List.of());
                isWhole(band);
                double perSecond = band.size() / 15.0;
                assertTrue(perSecond * TrailRules.HANGS / 20 <= TrailRules.MOST_EACH, perSecond + " pieces a second");
            }
        }
    }

    /** A wild pull at the mouse, right round and round, with people walking about who look on: a loop, and no knot. */
    @Test
    void aSpinIsARoundLoop() {
        for (double turns : new double[]{9, 14}) {
            for (boolean halting : new boolean[]{false, true}) {
                List<TrailRules.Sheet> band = laid(flight(0.475, t -> t > 40 && t < 120 ? turns : 0, 170, halting),
                        t -> List.of(new Vector3d(40, -30, 25),
                                new Vector3d(20 + 20 * Math.sin(t * 0.1), -20, 20 * Math.cos(t * 0.1) - 15)));
                isWhole(band);
                // in the middle of it the band stands up, and so goes round without a crease
                TrailRules.Sheet s = band.get(band.size() / 2);
                assertTrue(on(s, -0.5, 0.5).y - on(s, 0.5, 0.5).y > 0.85 * TrailRules.WIDE);
            }
        }
    }

    /** The server stood still for two seconds and her game flew on: the band is whole all the same. */
    @Test
    void aHitchLeavesNoHole() {
        List<Vector3d> way = flight(0.475, t -> 0, 40, false);
        Vector3d last = way.getLast();
        TrailLine line = new TrailLine();
        List<TrailRules.Sheet> band = new ArrayList<>();
        way.add(new Vector3d(last).add(20, -7, 0));
        for (int t = 1; t < 60; t++) {
            way.add(new Vector3d(way.get(40)).add(0.475 * t, -0.16 * t, 0));
        }
        int most = 0;
        for (int t = 0; t < way.size(); t++) {
            assertTrue(line.goesTo(way.get(t), t == 40 ? 2.4 : 0.05, true), "at " + t);
            int cut = band.size();
            for (int i = line.steps(); i > 0; i--) {
                Vector3d to = line.next(way.get(t));
                if (to != null && line.cuts(to)) {
                    band.add(line.lay(to, List.of())[0]);
                }
            }
            most = Math.max(most, band.size() - cut);
        }
        isWhole(band);
        assertTrue(on(band.getLast(), 0, 1).x > way.getLast().x - 4, "it has caught up");
        assertTrue(most <= 4, "and not all at once");

        assertFalse(line.goesTo(new Vector3d(way.getLast()).add(20, 0, 0), 0.05, true), "nobody flies there in a tick");
        assertFalse(line.goesTo(new Vector3d(way.getLast()).add(20, 0, 0), 2.4, false), "nor on foot");
        assertFalse(line.goesTo(new Vector3d(way.getLast()).add(60, 0, 0), 30, true), "called to the other end of the world");
    }

    /** As a real server does it: the time is gone in one tick, and its rider's way is heard of in the next ones, in two halves. */
    @Test
    void aHitchIsHeardOfLate() {
        TrailLine line = new TrailLine();
        Vector3d at = new Vector3d();
        for (int t = 0; t < 40; t++) {
            assertTrue(line.goesTo(at.add(0.475, -0.16, 0), 0.05, true));
        }
        assertTrue(line.goesTo(at, 2.5, true));
        assertTrue(line.goesTo(at, 0.05, true));
        assertTrue(line.goesTo(at.add(12, -4, 0), 0.05, true));
        assertTrue(line.goesTo(at.add(11, -4, 0), 0.05, true));
        for (int t = 0; t < 100; t++) {
            assertTrue(line.goesTo(at.add(0.475, -0.16, 0), 0.05, true));
        }
        assertFalse(line.goesTo(at.add(16, 0, 0), 0.05, true), "but it is forgotten soon");
    }

    /** Hanging in a web it remembers nothing new, and what it remembers of a leap has an end. */
    @Test
    void itRemembersNoMoreThanItNeeds() {
        TrailLine line = new TrailLine();
        for (int t = 0; t < 1000; t++) {
            line.goesTo(new Vector3d(3, 4 - t * 1e-3, 5), 0.05, true);
        }
        assertTrue(line.steps() <= 4);
        line.keeps(TrailRules.RUN_UP);
        assertEquals(2, line.steps());
        line = new TrailLine();
        line.goesTo(new Vector3d(), 0.05, true);
        for (int t = 0; t < 40; t++) {
            line.goesTo(new Vector3d(0.01, 0, 0), 0.05, true);
        }
        assertEquals(1, line.steps());
    }

    /** Whoever looks on sees it broad, wherever they stand; it turns there gently, and the first stripe begins on top. */
    @Test
    void itTurnsItsFlatSideToWhoLooksOn() {
        Vector3d way = new Vector3d(1.8, -0.6, 0);
        Vector3d along = new Vector3d(way).normalize();
        Vector3d right = TrailRules.right(along, EAST);
        for (Vector3d sight : List.of(new Vector3d(0.3, -0.5, 1), new Vector3d(0.3, -0.5, -1), new Vector3d(1, -1, 0),
                new Vector3d(0, 1, 0), new Vector3d(0, 0, 1))) {
            sight.normalize();
            double leans = TrailRules.lean(Double.NaN, way, right, List.of(sight), 0);
            assertTrue(leans >= 0 && leans <= 180);
            TrailRules.Sheet s = TrailRules.sheet(new Vector3d(), way, null, right, leans, true);
            double seen = Math.abs(new Vector3d(s.turn().transform(new Vector3f(0, 0, 1))).dot(sight));
            double most = Math.sqrt(1 - Math.pow(sight.dot(along), 2)); // the rest of it lies along the sight
            assertTrue(seen > 0.93 * most, sight + " sees " + seen + " of " + most);
            assertTrue(on(s, -0.5, 0.5).y >= on(s, 0.5, 0.5).y - 1e-3);
        }
        assertEquals(TrailRules.LEANS, TrailRules.lean(Double.NaN, way, right, List.of(), 0), 1e-6);
        double last = 170;
        for (int i = 0; i < 40; i++) {
            double next = TrailRules.lean(last, way, right, List.of(), 0);
            assertTrue(Math.abs(next - last) <= TrailRules.TURNS + 1e-9);
            last = next;
        }
        assertEquals(180 + TrailRules.LEANS, last, 1e-6, "the short way round: both sides are alike");
        Vector3d below = new Vector3d(0, -1, 0);
        assertTrue(TrailRules.lean(Double.NaN, way, right, List.of(below), 0) < 20, "flat for who stands under it");
        assertTrue(TrailRules.lean(Double.NaN, way, right, List.of(below), 8) < 30, "in a wide bend too");
        assertEquals(90, TrailRules.lean(Double.NaN, way, right, List.of(below), 20), 10, "but upright in a sharp one");
    }

    /** Not for a jump on the village green, nor off a wall or a roof: only for a flight. */
    @Test
    void aHopDrawsNone() {
        for (double air = 0; air <= 5; air += 0.5) {
            assertFalse(TrailRules.flight(-air, air), "a jump on the flat, " + air + " blocks up");
        }
        for (int drop = 1; drop <= 4; drop++) {
            assertFalse(TrailRules.flight(drop, 0.2), "off a wall of " + drop);
        }
        assertTrue(TrailRules.flight(0.5, 8), "off a cliff");
        assertTrue(TrailRules.flight(5.5, 3), "down along a slope");
    }

    /** What is hidden from her stays so until it is well away, however her height is told; and it is shown again. */
    @Test
    void nothingFlickersBeforeHerEyes() {
        boolean hidden = true;
        int changes = 0;
        for (int t = 0; t < 400; t++) {
            boolean now = TrailRules.hides(hidden, 4 + t * 0.02 + (t % 2 == 0 ? 0.5 : -0.5));
            changes += now == hidden ? 0 : 1;
            hidden = now;
        }
        assertEquals(1, changes);
        assertFalse(hidden);
        assertTrue(TrailRules.hides(false, 5.9));
    }

    @Test
    void itBeginsWithTheGlideAndAlwaysEnds() {
        assertFalse(TrailRules.lays(false, false, 0, 5));
        assertFalse(TrailRules.lays(false, true, 3, 0), "a glide that says it goes on on the ground begins none");
        assertTrue(TrailRules.lays(false, true, 0, 0));
        assertTrue(TrailRules.lays(true, false, 1, 1), "on for a while after the landing");
        assertTrue(TrailRules.lays(true, false, TrailRules.AFTER - 1, TrailRules.AFTER - 1));
        assertFalse(TrailRules.lays(true, false, TrailRules.AFTER, TrailRules.AFTER));
        assertFalse(TrailRules.lays(true, true, TrailRules.AFTER, 0), "even if the glide has missed its landing");
        assertFalse(TrailRules.lays(true, false, 0, TrailRules.AFTER), "even if it never comes down, or hops on and on");
    }

    @Test
    void thereAreNeverTooMany() {
        assertEquals(0, TrailRules.tooMany(TrailRules.MOST_EACH, TrailRules.MOST));
        assertEquals(1, TrailRules.tooMany(TrailRules.MOST_EACH + 1, TrailRules.MOST_EACH + 1));
        assertEquals(3, TrailRules.tooMany(40, TrailRules.MOST + 3));
    }

    /** Six stripes for the rainbow; every other colour's own shades, light in the middle and none twice in a row. */
    @Test
    void everyWingHasItsStripes() {
        for (WingColour c : WingColour.values()) {
            int[] rgb = TrailRules.stripes(c);
            assertEquals(TrailRules.STRIPES, rgb.length);
            for (int i = 1; i < rgb.length; i++) {
                assertTrue(rgb[i] != rgb[i - 1], c + " has two alike side by side");
            }
        }
        Set<Integer> bow = new HashSet<>();
        for (int rgb : TrailRules.stripes(WingColour.RAINBOW)) {
            bow.add(rgb);
        }
        assertEquals(6, bow.size());
    }
}
