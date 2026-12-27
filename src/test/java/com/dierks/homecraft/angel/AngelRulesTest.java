package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.AngelRules.No;
import com.dierks.homecraft.angel.AngelRules.Now;
import com.dierks.homecraft.angel.AngelRules.Snow;
import com.dierks.homecraft.angel.AngelRules.Spot;
import com.dierks.homecraft.angel.AngelRules.Tap;
import com.dierks.homecraft.angel.AngelRules.Taps;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AngelRulesTest {

    private static final UUID LILAH = new UUID(1, 1);
    private static final UUID DAD = new UUID(2, 2);
    private static final long T0 = 1_000_000;

    // ---- taps

    private static List<Tap> taps(Taps t, boolean one, long... at) {
        List<Tap> out = new ArrayList<>();
        for (long a : at) {
            out.add(t.tap(T0 + a, one));
        }
        return out;
    }

    @Test
    void oneClickOnlyPuffs() {
        assertEquals(List.of(Tap.PUFF, Tap.PUFF, Tap.PUFF), taps(new Taps(), false, 0, 2_000, 9_000),
                "and so does another one much later");
        assertEquals(List.of(Tap.PUFF, Tap.NOTHING), taps(new Taps(), false, 0, 200),
                "a slow single click, which the client sends twice, is still one");
    }

    @Test
    void twoTapsOrAHeldButtonLieDown() {
        assertEquals(List.of(Tap.PUFF, Tap.FLOP), taps(new Taps(), false, 0, 400));
        assertEquals(List.of(Tap.PUFF, Tap.FLOP), taps(new Taps(), false, 0, 1_400));
        assertEquals(List.of(Tap.PUFF, Tap.NOTHING, Tap.FLOP), taps(new Taps(), false, 0, 200, 400), "held down");
        assertEquals(List.of(Tap.PUFF, Tap.NOTHING, Tap.FLOP), taps(new Taps(), false, 0, 130, 270), "or hammered");
    }

    @Test
    void aFingerThatStaysOnTheButtonLiesDownOnce() {
        Taps t = new Taps();
        taps(t, false, 0, 200, 400);
        for (long a = 600; a < 9_000; a += 200) {
            assertEquals(Tap.NOTHING, t.tap(T0 + a, false));
        }
        assertEquals(List.of(Tap.PUFF, Tap.FLOP), taps(t, false, 9_500, 9_900), "let go, and again");
        t.other(T0 + 15_700); // up again at 15 seconds, and let be for a moment
        assertEquals(List.of(Tap.NOTHING, Tap.NOTHING, Tap.NOTHING), taps(t, false, 15_450, 15_650, 15_850), "still held");
        assertEquals(List.of(Tap.PUFF, Tap.FLOP), taps(t, false, 16_400, 16_800));
        assertEquals(List.of(Tap.NOTHING, Tap.NOTHING, Tap.NOTHING), taps(t, false, 17_000, 17_400, 17_600), "it stutters");
    }

    @Test
    void inTheWandsSnowOneTapIsEnoughButNotTheOneThatMadeIt() {
        assertEquals(List.of(Tap.FLOP, Tap.NOTHING), taps(new Taps(), true, 0, 200));
        Taps t = new Taps();
        t.other(T0); // the spell's own click, and the button stays down
        assertEquals(List.of(Tap.NOTHING, Tap.NOTHING), taps(t, true, 200, 400));
        assertEquals(List.of(Tap.FLOP), taps(t, true, 1_000));
    }

    // ---- may they

    @Test
    void whoOnlyBuildsPlaysOrRidesDoesNotLieDown() {
        assertNull(AngelRules.refusal(Now.STANDING, false));
        assertEquals(No.DEAD, AngelRules.refusal(new Now(false, false, false, true, false, false, false, false, false, false,
                true, false), true));
        assertEquals(No.GAME, AngelRules.refusal(new Now(true, true, false, true, false, false, false, false, false, false,
                true, false), true));
        assertEquals(No.SNEAKING, AngelRules.refusal(new Now(true, false, true, true, false, false, false, false, false, false,
                true, false), true));
        assertEquals(No.AIR, AngelRules.refusal(new Now(true, false, false, false, false, false, false, false, false, false,
                true, false), true));
        assertEquals(No.WET, AngelRules.refusal(new Now(true, false, false, true, true, false, false, false, false, false,
                true, false), true));
        assertEquals(No.RIDING, AngelRules.refusal(new Now(true, false, false, true, false, true, false, false, false, false,
                true, false), true));
        assertEquals(No.AIR, AngelRules.refusal(new Now(true, false, false, true, false, false, true, false, false, false,
                true, false), true));
        assertEquals(No.BUSY, AngelRules.refusal(new Now(true, false, false, true, false, false, false, true, false, false,
                true, false), true));
        assertEquals(No.BUSY, AngelRules.refusal(new Now(true, false, false, true, false, false, false, false, true, false,
                true, false), true));
        assertEquals(No.MONSTER, AngelRules.refusal(new Now(true, false, false, true, false, false, false, false, false, true,
                true, false), true));
        Now full = new Now(true, false, false, true, false, false, false, false, false, false, false, false);
        Now building = new Now(true, false, false, true, false, false, false, false, false, false, true, true);
        assertEquals(No.HANDS, AngelRules.refusal(full, false));
        assertEquals(No.BUILDING, AngelRules.refusal(building, false));
        assertNull(AngelRules.refusal(full, true), "asked for in words it minds neither");
        assertNull(AngelRules.refusal(building, true));
    }

    // ---- the place

    private static Snow snow(BiFunction<Double, Double, Double> top) {
        return new Snow() {
            @Override
            public double top(double x, double z) {
                return top.apply(x, z);
            }

            @Override
            public boolean clear(double x, double z, double t) {
                return true;
            }
        };
    }

    private static final Snow FIELD = snow((x, z) -> 64.125);

    @Test
    void theHeadPointsTheWayTheyLookAndTheRightIsTheirRight() {
        Spot south = new Spot(0, 64, 0, 0, 2);
        assertEquals(2, south.at(0, 1)[1], 1e-9, "south is +z, twice as far for one twice as big");
        assertEquals(-2, south.at(1, 0)[0], 1e-9, "and west is on the right");
        Spot east = new Spot(0, 64, 0, -90, 1);
        assertEquals(1, east.at(0, 1)[0], 1e-9);
        assertEquals(1, east.at(1, 0)[1], 1e-9);
    }

    @Test
    void theyLieDownRightBeforeThemAndNeverOnTheirOwnFeet() {
        for (double size : new double[]{0.35, 1, 2.5}) {
            Spot s = AngelRules.find(AngelRules.ways(10, 64, 10, 40, size, null), List.of(), FIELD, x -> true, 10, 10);
            assertNotNull(s);
            assertEquals(40, s.yaw());
            assertEquals(64.125, s.y());
            double[] heels = s.at(0, -AngelRules.HEELS);
            assertEquals(AngelRules.BEFORE * size, Math.hypot(heels[0] - 10, heels[1] - 10), 1e-6);
        }
    }

    @Test
    void besideAWallOrAtTheEdgeOfTheSnowTheyTurn() {
        Snow half = snow((x, z) -> z < 10.2 ? 64.125 : Double.NaN);
        Spot s = AngelRules.find(AngelRules.ways(10, 64, 9, 0, 1, null), List.of(), half, x -> true, 10, 9);
        assertNotNull(s, "there is snow behind them");
        assertTrue(!Double.isNaN(AngelRules.lies(s, half)));
        assertNull(AngelRules.find(AngelRules.ways(10, 64, 20, 0, 1, null), List.of(), half, x -> true, 10, 20), "none anywhere near");
        Spot tapped = AngelRules.find(AngelRules.ways(10, 64, 12.5, 180, 1, new double[]{10, 8.9}), List.of(), half, x -> true, 10, 12.5);
        assertNotNull(tapped, "from the path beside it they lie down where they tapped");
    }

    @Test
    void oneLayerLowerIsStillFlatEnough() {
        Spot s = new Spot(0, 0, 0, 0, 1);
        assertEquals(64.25, AngelRules.lies(s, snow((x, z) -> x > 0.3 ? 64.25 : 64.125)), "it lies on the higher one");
        assertTrue(Double.isNaN(AngelRules.lies(s, snow((x, z) -> x > 0.3 ? 64.375 : 64.125))));
        assertTrue(Double.isNaN(AngelRules.lies(s, snow((x, z) -> z > 0.4 ? Double.NaN : 64.125))), "none under the head");
        assertEquals(64.125, AngelRules.lies(s, snow((x, z) -> x > 0.85 ? Double.NaN : 64.125)), "a tuft of grass at a wing's tip");
    }

    @Test
    void anAngelIsGoneWithItsSnow() {
        Spot s = new Spot(0.5, 64.125, 0.5, 0, 1);
        assertTrue(!AngelRules.gone(s, FIELD));
        assertTrue(AngelRules.gone(s, snow((x, z) -> x >= 0 && x < 1 && z >= 0 && z < 1 ? Double.NaN : 64.125)), "its heart");
        assertTrue(!AngelRules.gone(s, snow((x, z) -> x >= 1 && z >= 1 ? Double.NaN : 64.125)), "a corner is nothing");
        assertTrue(AngelRules.gone(s, snow((x, z) -> x < 0 || x >= 1 ? Double.NaN : 64.125)), "both its sides");
        assertTrue(AngelRules.gone(s, snow((x, z) -> 64.25)), "another layer lies on it");
        assertTrue(AngelRules.gone(s, snow((x, z) -> Double.NaN)));
    }

    // ---- side by side

    private static Angel angel(UUID who, Spot s, long made) {
        return new Angel(made, "world", s, who, false, made, 0, null);
    }

    @Test
    void besideAFriendsAngelTheyLieSideBySideAndThereIsAHeart() {
        Spot first = new Spot(0, 64.125, 0, 25, 1);
        for (double size : new double[]{0.35, 1, 2.5}) {
            for (float yaw : new float[]{0, 90, 200, -70}) {
                Spot s = AngelRules.find(AngelRules.ways(1.6, 64, 1.2, yaw, size, null), List.of(first), FIELD, x -> true,
                        1.6, 1.2);
                assertNotNull(s);
                assertEquals(25, s.yaw(), "the same way round, " + size + " " + yaw);
                Spot heart = AngelRules.heart(angel(LILAH, first, 1), angel(DAD, s, 2));
                assertNotNull(heart, "a heart, " + size + " " + yaw);
                assertTrue(!AngelRules.overlap(first, s));
                assertTrue(heart.far(first) < first.far(s) && heart.far(s) < first.far(s), "between the two");
            }
        }
        assertNull(AngelRules.heart(angel(LILAH, first, 1), angel(LILAH, first.moved(2.35, 0), 2)), "it takes two");
        assertNull(AngelRules.heart(angel(LILAH, first, 1), angel(DAD, first.moved(5, 0), 2)), "too far");
        assertNull(AngelRules.heart(angel(LILAH, first, 1), angel(DAD, first.moved(0, 2.35), 2)), "head to heels");
    }

    /** Wherever she stands near his, she isn't on her own angel when she is up, and there is a heart. */
    @Test
    void besideAFriendsAngelTheyStandBesideTheirOwn() {
        Random r = new Random(5);
        Spot first = new Spot(0, 64.125, 0, 25, 1);
        for (double size : new double[]{0.35, 1, 2.5}) {
            for (int i = 0; i < 400; i++) {
                double x = 5 * r.nextDouble() - 2.5;
                double z = 5 * r.nextDouble() - 2.5;
                Spot s = AngelRules.find(AngelRules.ways(x, 64, z, 360 * r.nextFloat(), size, null), List.of(first), FIELD,
                        a -> true, x, z);
                assertNotNull(s);
                assertFalse(AngelRules.under(s, x, z), size + ": " + x + " " + z + " " + s);
            }
        }
    }

    /** She may be tiny and he not, or a giant: the heart is by both wings and under neither. */
    @Test
    void theHeartLiesOnNobodysWing() {
        for (double[] two : new double[][]{{1, 1}, {0.35, 1}, {1, 0.35}, {0.35, 2.5}, {2.5, 1}}) {
            for (double along : new double[]{0, 0.4, -0.75}) {
                double mean = (two[0] + two[1]) / 2;
                Spot p = new Spot(3, 64.125, 4, 25, two[0]);
                double[] at = new Spot(3, 64.125, 4, 25, mean).at(AngelRules.BESIDE, along);
                Spot q = new Spot(at[0], 64.125, at[1], 25, two[1]);
                Spot h = AngelRules.heart(angel(LILAH, p, 1), angel(DAD, q, 2));
                assertNotNull(h);
                for (int a = 0; a < 360; a += 10) { // round as it is, about
                    double[] o = h.at(0.37 * Math.cos(Math.toRadians(a)), 0.37 * Math.sin(Math.toRadians(a)));
                    assertTrue(p.outside(o[0], o[1]) > 0 && q.outside(o[0], o[1]) > 0, two[0] + "+" + two[1] + " " + along);
                }
                double[] mid = new Spot(3, 64.125, 4, 25, 1).at(AngelRules.BESIDE * mean / 2, AngelRules.HEART_UP);
                if (two[0] == 1 && two[1] == 1 && along == 0) {
                    assertEquals(0, Math.hypot(h.x() - mid[0], h.z() - mid[1]), 1e-6, "between two of a size, where it always was");
                }
                assertTrue(p.outside(h.x(), h.z()) < 1.6 * mean && q.outside(h.x(), h.z()) < 1.6 * mean, "near both");
            }
        }
    }

    @Test
    void nobodyLiesOnAFriendsAngel() {
        Spot first = new Spot(10, 64.125, 12, 0, 1);
        Snow lane = snow((x, z) -> Math.abs(x - 10) < 1.3 ? 64.125 : Double.NaN); // no room beside it
        Spot s = AngelRules.find(AngelRules.ways(10, 64, 9.8, 0, 1, null), List.of(first), lane, x -> true, 10, 9.8);
        if (s != null) {
            assertTrue(!AngelRules.overlap(first, s));
        }
    }

    // ---- how many, how long

    @Test
    void theOldestGoFirstAndTheirOwnUnderANewOne() {
        List<Angel> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            all.add(angel(i % 2 == 0 ? LILAH : DAD, new Spot(3 * i + 0.5, 64, 0.5, 0, 1), 100 - i));
        }
        Angel far = angel(LILAH, new Spot(500, 64, 500, 0, 1), 200);
        assertEquals(List.of(), AngelRules.making(all, far, 12, 6));
        assertEquals(List.of(all.get(4)), AngelRules.making(all, far, 3, 6), "three of hers, and the oldest is the last made first");
        assertEquals(List.of(all.get(4), all.get(2)), AngelRules.making(all, far, 2, 6));
        Angel here = angel(LILAH, new Spot(8, 64, 8, 0, 1), 200);
        assertEquals(List.of(all.get(4)), AngelRules.making(all, here, 12, 5), "a full chunk, whoever made them");
        Angel on = angel(LILAH, new Spot(0.9, 64, 0.9, 90, 1), 200);
        assertEquals(List.of(all.get(0)), AngelRules.making(all, on, 12, 12), "her own under it");
        assertEquals(List.of(), AngelRules.making(all, angel(DAD, new Spot(0.9, 64, 0.9, 90, 1), 200), 12, 12),
                "never somebody else's");
    }

    @Test
    void daysAndFallingSnowEndIt() {
        Angel a = angel(LILAH, new Spot(0, 64, 0, 0, 1), T0);
        assertTrue(!AngelRules.over(a, T0 + 6 * AngelRules.DAY_MS, 7));
        assertTrue(AngelRules.over(a, T0 + 7 * AngelRules.DAY_MS + 1, 7));
        assertTrue(!AngelRules.faint(a.snowed(60)));
        assertTrue(AngelRules.faint(a.snowed(AngelRules.FAINT_S)));
        assertTrue(!AngelRules.over(a.snowed(AngelRules.FAINT_S), T0, 7));
        assertTrue(AngelRules.over(a.snowed(AngelRules.SNOWED_OVER_S), T0, 7));
    }
}
