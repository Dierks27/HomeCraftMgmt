package com.dierks.homecraft.unicorn;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    /** Along any way, at any speed, the next piece begins where the last one ended, on its outer side as well. */
    @Test
    void theBandHasNoGap() {
        for (double speed : new double[]{0.3, 0.425, 0.7}) {
            List<TrailRules.Sheet> band = new ArrayList<>();
            Vector3d at = new Vector3d();
            Vector3d end = new Vector3d();
            Vector3d before = null;
            double yaw = 0;
            int longest = 0;
            int since = 0;
            for (int t = 0; t < 300; t++) {
                yaw += t % 90 > 60 ? 6 : t % 90 > 30 ? -4 : 0; // as sharp as a horse in the air can turn
                at.add(Math.cos(Math.toRadians(yaw)) * speed, -0.14, Math.sin(Math.toRadians(yaw)) * speed);
                Vector3d way = new Vector3d(at).sub(end);
                since++;
                if (!TrailRules.cuts(way.length(), TrailRules.turned(before, way))) {
                    continue;
                }
                band.add(TrailRules.sheet(end, at, before, EAST, 30, true));
                longest = Math.max(longest, since);
                since = 0;
                before = way;
                end = new Vector3d(at);
            }
            assertTrue(longest <= 6, "it never waits long for the next piece");
            for (int i = 1; i < band.size(); i++) {
                TrailRules.Sheet last = band.get(i - 1);
                TrailRules.Sheet next = band.get(i);
                Vector3d on = next.turn().transform(new Vector3d(0, 1, 0));
                for (double across : new double[]{-0.5, 0, 0.5}) {
                    Vector3d step = new Vector3d(on(next, across, 0)).sub(on(last, across, 1));
                    double gap = step.dot(on);
                    // (each letter of the last one lacks a dot at its end, a ninth of its length, which the next has to cover)
                    assertTrue(gap < -last.length() / 9 || across != 0 && gap < 0, "a gap of " + gap + " at piece " + i);
                    double aside = step.sub(new Vector3d(on).mul(gap)).length();
                    assertTrue(aside < TrailRules.WIDE / 10, "a step of " + aside + " at piece " + i);
                }
            }
            // eight seconds of it are the length of a street, and fewer pieces than there may be
            double perSecond = band.size() / 15.0;
            assertTrue(perSecond * TrailRules.HANGS / 20 <= TrailRules.MOST_EACH, perSecond + " pieces a second");
        }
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
            double leans = TrailRules.lean(Double.NaN, way, right, List.of(sight));
            assertTrue(leans >= 0 && leans <= 180);
            TrailRules.Sheet s = TrailRules.sheet(new Vector3d(), way, null, right, leans, true);
            double seen = Math.abs(new Vector3d(s.turn().transform(new Vector3f(0, 0, 1))).dot(sight));
            double most = Math.sqrt(1 - Math.pow(sight.dot(along), 2)); // the rest of it lies along the sight
            assertTrue(seen > 0.93 * most, sight + " sees " + seen + " of " + most);
            assertTrue(on(s, -0.5, 0.5).y >= on(s, 0.5, 0.5).y - 1e-3);
        }
        assertEquals(TrailRules.LEANS, TrailRules.lean(Double.NaN, way, right, List.of()), 1e-6);
        double last = 170;
        for (int i = 0; i < 40; i++) {
            double next = TrailRules.lean(last, way, right, List.of());
            assertTrue(Math.abs(next - last) <= TrailRules.TURNS + 1e-9);
            last = next;
        }
        assertEquals(180 + TrailRules.LEANS, last, 1e-6, "the short way round: both sides are alike");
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
        assertFalse(TrailRules.lays(true, false, 0, TrailRules.AFTER), "even if it never comes down");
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
