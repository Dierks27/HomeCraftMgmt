package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowArena.Box;
import com.dierks.homecraft.games.snow.SnowArena.Spot;
import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, the Snowball Fight's snowy square: forts that stop snowballs, everyone starting on the square facing in,
 * helpers hiding behind the forts (never inside one), strays and lost snowballs noticed, and a flat open place found
 * near the Hub's arrival spot (never on it).
 */
class SnowArenaTest {

    private static final SnowArena A = new SnowArena("fairyhub", 100.5, 64, -20.5, 9);

    @Test
    void fortsAndPilesStandOnTheSquareApart() {
        List<SnowArena.Piece> pieces = A.pieces();
        assertEquals(12, pieces.size(), "six forts and six piles");
        assertEquals(6, pieces.stream().filter(p -> p.kind() == SnowArena.Kind.FORT).count());
        for (SnowArena.Piece p : pieces) {
            Box b = p.box();
            assertTrue(A.inside(b.minX(), b.minZ(), 0) && A.inside(b.maxX(), b.maxZ(), 0), "on the square: " + b);
            assertEquals(64, b.minY(), 1e-9, "standing on the floor");
            for (SnowArena.Piece q : pieces) {
                if (p != q) {
                    assertEquals(-1, b.grow(0.4).crossedAt(q.box().minX(), q.box().minY() + 0.1, q.box().minZ(),
                            q.box().minX(), q.box().minY() + 0.1, q.box().minZ()), 1e-9, "apart: " + b + " " + q.box());
                }
            }
        }
        assertEquals(SnowArena.FORT_HIGH, pieces.get(0).box().sizeY(), 1e-9, "a child crouching behind is hidden");
    }

    @Test
    void aFortStopsASnowballThatReachesIt() {
        Box b = new Box(0, 0, 0, 1, 1.3, 3);
        assertEquals(0.25, b.crossedAt(-1, 0.5, 1, 3, 0.5, 1), 1e-9, "a quarter of the way it meets the wall");
        assertEquals(-1, b.crossedAt(-1, 2, 1, 3, 2, 1), 1e-9, "over the top: it flies on");
        assertEquals(-1, b.crossedAt(-1, 0.5, 5, 3, 0.5, 5), 1e-9, "beside it");
        assertEquals(0, b.crossedAt(0.5, 0.5, 1, 0.6, 0.5, 1), 1e-9, "already inside it");
        assertEquals(-1, b.crossedAt(-3, 0.5, 1, -2, 0.5, 1), 1e-9, "a line that stops short");
        assertTrue(b.grow(0.6).contains(-0.5, 0.5, 1), "the reach a player's throw gets");
    }

    @Test
    void everyoneStartsOnTheSquareFacingIn() {
        for (int count = 1; count <= 7; count++) {
            Set<String> seen = new HashSet<>();
            for (int n = 0; n < count; n++) {
                Spot s = A.start(Mode.EVERYONE, null, n, count);
                assertTrue(A.inside(s.x(), s.z(), 0) && !A.strayed(s.x(), s.y(), s.z()), "on it: " + s);
                assertTrue(seen.add(Math.round(s.x()) + "," + Math.round(s.z())), "each their own spot");
                double fx = -Math.sin(Math.toRadians(s.yaw()));
                double fz = Math.cos(Math.toRadians(s.yaw()));
                assertTrue(fx * (A.x() - s.x()) + fz * (A.z() - s.z()) > 0, "facing the middle");
            }
        }
        Spot red = A.start(Mode.TEAMS, Team.RED, 0, 2);
        Spot green = A.start(Mode.TEAMS, Team.GREEN, 0, 2);
        assertTrue(red.x() < A.x() && green.x() > A.x(), "red on the west, green on the east");
        assertEquals(-90f, red.yaw(), 1e-6, "red faces east");
        assertEquals(90f, green.yaw(), 1e-6, "green faces west");
    }

    @Test
    void helpersHideBehindTheirOwnSidesFortsNeverInsideOne() {
        List<Spot> red = A.covers(Team.RED);
        List<Spot> green = A.covers(Team.GREEN);
        List<Spot> all = A.covers(null);
        assertFalse(red.isEmpty());
        assertTrue(all.size() > red.size() && all.size() > green.size());
        for (Spot s : all) {
            assertTrue(A.inside(s.x(), s.z(), 0), "on the square: " + s);
            for (Box b : A.forts()) {
                assertFalse(b.contains(s.x(), s.y() + 0.5, s.z()), "never inside a fort: " + s);
            }
        }
        for (Spot s : red) {
            assertTrue(s.x() < A.x() + 1, "red hides on its own half or the middle: " + s);
        }
        for (Spot s : green) {
            assertTrue(s.x() > A.x() - 1, "green on its own: " + s);
        }
    }

    @Test
    void straysAndLostSnowballsAreNoticed() {
        assertFalse(A.strayed(A.x() + 9, 64, A.z()), "the edge is still on");
        assertFalse(A.strayed(A.x() + 10.5, 64, A.z()), "a step off is forgiven");
        assertTrue(A.strayed(A.x() + 12, 64, A.z()), "further is put back");
        assertTrue(A.strayed(A.x(), 50, A.z()), "fallen through");
        assertFalse(A.shotGone(A.x() + 14, 66, A.z()), "a snowball just over the edge flies on");
        assertTrue(A.shotGone(A.x() + 20, 66, A.z()), "far off: gone");
        assertTrue(A.shotGone(A.x(), 55, A.z()), "under the floor: gone");
    }

    @Test
    void theSnowmanStandsJustOffTheEdgeTowardTheArrival() {
        Spot s = A.snowman(A.x() - 30, A.z() + 2);
        assertEquals(A.x() - 11, s.x(), 1e-9, "the west edge, two off");
        assertFalse(A.inside(s.x(), s.z(), 0), "off the square");
        assertTrue(A.inside(s.x(), s.z(), 2.0));
        Spot n = A.snowman(A.x(), A.z() - 40);
        assertEquals(A.z() - 11, n.z(), 1e-9);
        assertEquals(180f, Math.abs(SnowArena.yawTo(0, 0, 0, -5)), 1e-6, "facing north");
        assertEquals(0f, SnowArena.yawTo(0, 0, 0, 5), 1e-6, "facing south");
        assertEquals(90f, SnowArena.yawTo(0, 0, -5, 0), 1e-6, "facing west");
    }

    @Test
    void aKeptSpotReadsBack() {
        assertArrayEquals(new double[] {100.5, 64, -20.5}, SnowArena.spot(A.text()), 1e-9);
        assertEquals("fairyhub", SnowArena.spotWorld(A.text()));
        assertNull(SnowArena.spot("fairyhub,1,2"));
        assertNull(SnowArena.spot("fairyhub,a,2,3"));
        assertNull(SnowArena.spotWorld(""));
    }

    // ---- finding a place -------------------------------------------------------------------------------------------

    @Test
    void aFlatOpenPlaceNearTheArrivalIsFoundAndNeverOnIt() {
        // flat ground at 70 everywhere except a fountain at the arrival spot and a hill to the east
        ArenaFinder.Ground ground = (x, z) -> {
            if (Math.abs(x) <= 3 && Math.abs(z) <= 3) {
                return 72; // the fountain
            }
            if (x > 8) {
                return 70 + (x - 8) / 3; // a slope
            }
            return 70;
        };
        int[] at = ArenaFinder.find(ground, 0, 70, 0, 9, 6);
        assertNotNull(at);
        assertEquals(70, at[1]);
        assertTrue(Math.abs(at[0]) > 10 || Math.abs(at[2]) > 10, "the arrival spot is not on it");
        for (int x = at[0] - 9; x <= at[0] + 9; x++) {
            for (int z = at[2] - 9; z <= at[2] + 9; z++) {
                assertEquals(70, ground.floor(x, z), "flat everywhere on it");
            }
        }
        assertNotNull(ArenaFinder.find(ground, 0, 70, 0, 9, 6), "the same ground, the same place");
        assertArrayEquals(at, ArenaFinder.find(ground, 0, 70, 0, 9, 6));
    }

    @Test
    void noFlatPlaceMeansNoneAndARoofIsNeverTheFloor() {
        ArenaFinder.Ground bumpy = (x, z) -> 70 + ((x * 7 + z * 3) & 1);
        assertNull(ArenaFinder.find(bumpy, 0, 70, 0, 9, 6));
        ArenaFinder.Ground unloaded = (x, z) -> ArenaFinder.Ground.NONE;
        assertNull(ArenaFinder.find(unloaded, 0, 70, 0, 9, 6));
        ArenaFinder.Ground roofs = (x, z) -> 90;
        assertNull(ArenaFinder.find(roofs, 0, 70, 0, 9, 6), "far above the arrival: a roof, not the floor");
    }

    @Test
    void aHubWithLessRoomGetsASmallerSquare() {
        // flat ground only in a 15 by 16 yard north of the arrival (z -30 to -15), bumps everywhere else
        ArenaFinder.Ground yard = (x, z) -> (z >= -30 && z <= -15 && x >= -7 && x <= 7) ? 70 : 70 + ((x + z) & 1);
        assertNull(ArenaFinder.find(yard, 0, 70, 0, 9, 6), "no room for the whole square");
        int[] at = ArenaFinder.findAny(yard, 0, 70, 0, 9, 6, 6);
        assertNotNull(at, "a smaller one fits");
        assertEquals(7, at[3], "the biggest that fits, two at a time");
        assertEquals(-22, at[2]);
        assertArrayEquals(new int[] {at[0], at[1], at[2]}, ArenaFinder.find(yard, 0, 70, 0, 7, 6));
        assertNull(ArenaFinder.findAny((x, z) -> ArenaFinder.Ground.NONE, 0, 70, 0, 9, 6, 6), "none at all");
    }
}
