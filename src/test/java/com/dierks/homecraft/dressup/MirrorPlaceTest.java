package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.MirrorPlace.Image;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mirror in a house: the way it looks, the room it takes, what it shows of whoever stands before it, how it is kept. */
class MirrorPlaceTest {

    private static final List<MirrorPlace> FOUR = List.of(new MirrorPlace(10, 64, -5, 0, 1), new MirrorPlace(10, 64, -5, 0, -1),
            new MirrorPlace(10, 64, -5, 1, 0), new MirrorPlace(10, 64, -5, -1, 0));

    /** A point {@code away} blocks in front of the wall's face and {@code side} along it. */
    private static double[] before(MirrorPlace m, double side, double away) {
        double x = m.x() + 0.5 + (m.outX() == 0 ? side : (away - 0.5) * m.outX());
        double z = m.z() + 0.5 + (m.outX() == 0 ? (away - 0.5) * m.outZ() : side);
        return new double[]{x, z};
    }

    @Test
    void itLooksBackAtWhoeverPutsItDown() {
        assertEquals(new MirrorPlace(1, 2, 3, 0, -1), MirrorPlace.facing(1, 2, 3, 0), "they look south: it looks north");
        assertEquals(new MirrorPlace(1, 2, 3, 1, 0), MirrorPlace.facing(1, 2, 3, 90), "west: east");
        assertEquals(new MirrorPlace(1, 2, 3, 0, 1), MirrorPlace.facing(1, 2, 3, 180));
        assertEquals(new MirrorPlace(1, 2, 3, 0, 1), MirrorPlace.facing(1, 2, 3, -180));
        assertEquals(new MirrorPlace(1, 2, 3, -1, 0), MirrorPlace.facing(1, 2, 3, -90));
        assertEquals(new MirrorPlace(1, 2, 3, 0, -1), MirrorPlace.facing(1, 2, 3, 360 + 30), "the nearest of four ways");
        for (float yaw = -720; yaw <= 720; yaw += 7.5f) {
            MirrorPlace m = MirrorPlace.facing(0, 0, 0, yaw);
            double lookX = -Math.sin(Math.toRadians(yaw));
            double lookZ = Math.cos(Math.toRadians(yaw));
            assertTrue(lookX * m.outX() + lookZ * m.outZ() < -0.7, yaw + " -> " + m);
        }
        assertThrows(IllegalArgumentException.class, () -> new MirrorPlace(0, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new MirrorPlace(0, 0, 0, 0, 0));
    }

    @Test
    void itTakesThreeBlocksAndTheFrameReachesOverThoseBesideThem() {
        for (MirrorPlace m : FOUR) {
            assertTrue(m.has(10, 64, -5) && m.has(10, 66, -5));
            assertFalse(m.has(10, 67, -5) || m.has(10, 63, -5) || m.has(11, 64, -5) || m.has(10, 64, -4));
            assertEquals(6, m.beside().size());
            for (int[] b : m.beside()) {
                assertEquals(0, (b[0] - 10) * m.outX() + (b[2] + 5) * m.outZ(), "beside it, not before or behind it");
                assertEquals(1, Math.abs(b[0] - 10) + Math.abs(b[2] + 5));
                assertTrue(b[1] >= 64 && b[1] < 67);
            }
            assertEquals(m.outZ() < 0 ? 180f : m.outZ() > 0 ? 0f : m.outX() > 0 ? -90f : 90f, m.spot().yaw());
        }
    }

    @Test
    void twoMirrorsNeedABlockBetweenThem() {
        MirrorPlace m = FOUR.get(0);
        assertTrue(m.crowds(new MirrorPlace(11, 64, -5, 0, 1)));
        assertTrue(m.crowds(new MirrorPlace(11, 66, -4, 1, 0)), "a corner, a little higher");
        assertFalse(m.crowds(new MirrorPlace(12, 64, -5, 0, 1)), "one block between: both frames fit");
        assertFalse(m.crowds(new MirrorPlace(10, 67, -5, 0, 1)), "one floor up");
        assertFalse(m.crowds(new MirrorPlace(10, 64, -7, 0, -1)), "back to back with a wall between");
        assertTrue(2 * (MirrorFrame.INNER_W / 2 + MirrorFrame.BAR) < 2, "two frames two blocks apart don't touch");
    }

    @Test
    void whoStandsBeforeItIsInIt() {
        for (MirrorPlace m : FOUR) {
            for (double away : new double[]{1.4, 3, 4.4}) {
                double[] p = before(m, 0.4, away);
                assertTrue(m.before(p[0], 64, p[1], false), m + " from " + away);
                double[] side = before(m, 3.5, away);
                assertFalse(m.before(side[0], 64, side[1], true), "too far to the side");
            }
            double[] behind = before(m, 0, -1);
            assertFalse(m.before(behind[0], 64, behind[1], true), "behind it");
            double[] edge = before(m, 0, 4.9);
            assertFalse(m.before(edge[0], 64, edge[1], false), "too far off to appear");
            assertTrue(m.before(edge[0], 64, edge[1], true), "but not to stay: no flicker at the edge");
            double[] p = before(m, 0, 2);
            assertTrue(m.before(p[0], 65.2, p[1], false), "in the middle of a jump");
            assertFalse(m.before(p[0], 68, p[1], false), "a floor up");
            assertFalse(m.before(p[0], 60, p[1], false), "a floor down");
        }
    }

    @Test
    void itTurnsThemAsAMirrorDoes() {
        for (MirrorPlace m : FOUR) {
            for (float yaw = -180; yaw < 180; yaw += 15) {
                double[] p = before(m, 0, 2);
                Image i = m.image(p[0], 64, p[1], yaw, 20, false, false);
                double lx = -Math.sin(Math.toRadians(yaw));
                double lz = Math.cos(Math.toRadians(yaw));
                double ix = -Math.sin(Math.toRadians(i.yaw()));
                double iz = Math.cos(Math.toRadians(i.yaw()));
                // along the wall the same way, in and out of it the other way
                assertEquals(m.outX() == 0 ? lx : -lx, ix, 1e-5, m + " " + yaw);
                assertEquals(m.outX() == 0 ? -lz : lz, iz, 1e-5, m + " " + yaw);
                assertEquals(20, i.pitch());
                assertTrue(i.yaw() >= -180 && i.yaw() < 180);
            }
        }
    }

    @Test
    void theReflectionStandsOnItsStageBehindTheGlass() {
        for (MirrorPlace m : FOUR) {
            for (double side = -2.5; side <= 2.5; side += 0.25) {
                double[] p = before(m, side, 2);
                Image i = m.image(p[0], 64.9, p[1], 0, 0, false, false);
                assertEquals(MirrorRoom.FIGURE_OUT, m.out(i.x(), i.z()), 1e-9);
                double along = m.along(i.x(), i.z());
                assertTrue(Math.abs(along) <= MirrorPlace.SLIDE + 1e-9 && along * side >= -1e-9, "to the side they are on");
                Image w = m.image(p[0], 64.9, p[1], 0, 0, true, false);
                assertTrue(Math.abs(m.along(w.x(), w.z())) <= MirrorPlace.WINGED_SLIDE + 1e-9, "wings need the room");
                assertEquals(64 + MirrorRoom.STAGE + MirrorRoom.HOP, i.y(), 1e-9, "it hops with them, not out of the frame");
            }
            double[] p = before(m, 0, 2);
            assertEquals(64 + MirrorRoom.STAGE, m.image(p[0], 63.5, p[1], 0, 0, false, false).y(), 1e-9, "never into the floor");
            assertEquals(64 + MirrorRoom.STAGE - MirrorRoom.CURTSY, m.image(p[0], 64, p[1], 0, 0, false, true).y(), 1e-9,
                    "a crouch in a skirt is a curtsy");
            assertEquals(MirrorRoom.pitch(-90), m.image(p[0], 64, p[1], 0, -90, false, false).pitch(),
                    "a tall hat doesn't lean out of the case");
        }
    }

    @Test
    void thePlainFrameIsTheSameCase() {
        double half = MirrorRoom.HALF_WIDE;
        java.util.List<MirrorFrame.Bar> all = new java.util.ArrayList<>(MirrorFrame.frame());
        all.addAll(MirrorFrame.box());
        // a wall on every side of the room the figure needs, reaching from corner to corner
        double[][] needs = {{-half, half, 0.05, MirrorRoom.HIGH, MirrorRoom.BACK, MirrorRoom.BACK}, // the back
                {-half, -half, 0.05, MirrorRoom.HIGH, MirrorRoom.BACK, MirrorRoom.GLASS},
                {half, half, 0.05, MirrorRoom.HIGH, MirrorRoom.BACK, MirrorRoom.GLASS}};
        for (double[] n : needs) {
            assertTrue(covered(all, n), java.util.Arrays.toString(n));
        }
        for (double a = -half + 0.01; a < half; a += 0.05) {
            for (double o = MirrorRoom.BACK; o < MirrorRoom.GLASS; o += 0.05) {
                double x = a;
                double z = o;
                assertTrue(all.stream().anyMatch(b -> b.a0() <= x && b.a1() >= x && b.o0() <= z && b.o1() >= z
                        && b.y0() < 0.06), "a floor");
                assertTrue(all.stream().anyMatch(b -> b.a0() <= x && b.a1() >= x && b.o0() <= z && b.o1() >= z
                        && b.y1() > 2.5), "a lid");
            }
        }
        for (MirrorFrame.Bar b : all) {
            assertTrue(b.a0() < b.a1() && b.y0() < b.y1() && b.o0() < b.o1() && b.o0() > 0, b.toString());
        }
    }

    /** Whether at every height and depth of a wall's face some bar or other stands there. */
    private static boolean covered(List<MirrorFrame.Bar> all, double[] n) {
        for (double y = n[2] + 0.001; y < n[3]; y += 0.1) {
            for (double t = 0.001; t < 1; t += 0.05) {
                double a = n[0] + (n[1] - n[0]) * t;
                double o = n[4] + (n[5] - n[4]) * t;
                double h = y;
                if (all.stream().filter(b -> b.block() != org.bukkit.Material.GLASS).noneMatch(b -> b.a0() <= a + 1e-9
                        && b.a1() >= a - 1e-9 && b.y0() <= h && b.y1() >= h && b.o0() <= o + 1e-9 && b.o1() >= o - 1e-9)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Test
    void aBodyFollowsItsHeadAsTheGameTurnsIt() {
        assertEquals(0, MirrorRoom.body(0, 50));
        assertEquals(0, MirrorRoom.body(0, -49));
        assertEquals(40, MirrorRoom.body(0, 90));
        assertEquals(-40, MirrorRoom.body(0, -90));
        assertEquals(-170, MirrorRoom.body(170, -120), 1e-4, "past the back, the short way");
        float body = 0;
        for (float head = 0; head <= 360; head += 10) {
            body = MirrorRoom.body(body, MirrorPlace.wrap(head));
            assertTrue(Math.abs(MirrorPlace.wrap(head - body)) <= 50.001);
        }
        assertEquals(-50, body, 1e-3, "once round, half a head behind");
        assertTrue(MirrorRoom.straight(15) && MirrorRoom.straight(-15) && MirrorRoom.straight(355));
        assertFalse(MirrorRoom.straight(40) || MirrorRoom.straight(180));
    }

    @Test
    void theButtonThatPutItUpIsNoTapButAnEagerChildIsHeard() {
        // held down: a tap every 200 ms, none of them counts
        for (long t = 200; t < 1800; t += 200) {
            assertTrue(MirrorRoom.stillHeld(t, 200), "" + t);
        }
        assertFalse(MirrorRoom.stillHeld(900, 400), "let go, and tapped again");
        // two or three taps a second from the first moment on: heard at the very first, or after two seconds at last
        assertFalse(MirrorRoom.stillHeld(350, 350));
        assertFalse(MirrorRoom.stillHeld(2000, 100), "whatever the button does, it opens after two seconds");
    }

    @Test
    void aChunkRemembersItsMirrors() {
        assertEquals(FOUR, MirrorPlace.read(MirrorPlace.write(FOUR)));
        List<MirrorPlace> far = List.of(new MirrorPlace(-30_000_000, -64, 29_999_999, 1, 0));
        assertEquals(far, MirrorPlace.read(MirrorPlace.write(far)));
        assertEquals(List.of(), MirrorPlace.read(""));
        assertEquals(List.of(), MirrorPlace.read(null));
        assertEquals("", MirrorPlace.write(List.of()));
        assertEquals(List.of(FOUR.get(0)), MirrorPlace.read("nonsense;1,2,3;1,2,x,s; 10,64,-5,s ;1,2,3,q;1,2,3,se;;"),
                "what can't be read is left out, the rest is kept");
        assertEquals(new HashSet<>(FOUR).size(), Set.of(MirrorPlace.write(FOUR).split(";")).size());
    }

    // ---- a twirl -----------------------------------------------------------------------------------------------------------

    @Test
    void onceRoundIsATwirl() {
        for (int way : new int[]{1, -1}) {
            Twirl t = new Twirl();
            int twirls = 0;
            long now = 0;
            for (int i = 0; i <= 14; i++, now += 100) { // 30 degrees every 2 ticks: once round and a bit
                twirls += t.look(MirrorPlace.wrap(170 + way * i * 30), now) ? 1 : 0;
            }
            assertEquals(1, twirls, "one, not one for every step after it");
            assertFalse(t.look(0, now + 50));
        }
    }

    @Test
    void lookingAboutIsNoTwirl() {
        Twirl t = new Twirl();
        long now = 0;
        for (int i = 0; i < 200; i++, now += 100) { // left and right, left and right
            assertFalse(t.look((i / 5) % 2 == 0 ? 60 : -60, now));
        }
        Twirl slow = new Twirl();
        for (int i = 0; i < 100; i++, now += 400) { // a slow turn while looking round the room
            assertFalse(slow.look(MirrorPlace.wrap(i * 15), now));
        }
        Twirl rest = new Twirl();
        int n = 0;
        now = 0;
        for (int i = 0; i < 100; i++, now += 100) { // spinning on and on for ten seconds
            n += rest.look(MirrorPlace.wrap(i * 60), now) ? 1 : 0;
        }
        assertTrue(n >= 2 && n <= 4, "a sparkle now and then, not a storm: " + n);
    }
}
