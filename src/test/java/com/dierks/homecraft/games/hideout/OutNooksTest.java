package com.dierks.homecraft.games.hideout;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where a regular hides outside: nowhere on a bare lawn, behind a hedge or in a house, never in the water, by the edge or in pairs. */
class OutNooksTest {

    private static final int REACH = 16;
    private static final OutNooks.Cell MIDDLE = new OutNooks.Cell(0, 64, 0);
    private static final int STONE = OutGround.kind("STONE", true, true);
    private static final int AIR = OutGround.kind("AIR", false, false);

    /** Grass at 63, air over it. */
    private static OutGround lawn() {
        OutGround g = new OutGround(-REACH - 1, 56, -REACH - 1, 2 * REACH + 3, 24);
        fill(g, -17, 56, -17, 17, 63, 17, STONE);
        fill(g, -17, 64, -17, 17, 79, 17, AIR);
        return g;
    }

    private static void fill(OutGround g, int x0, int y0, int z0, int x1, int y1, int z1, int kind) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    g.set(x, y, z, kind);
                }
            }
        }
    }

    /** Walls, a floor of its own, a roof, and a doorway in the side that looks at the middle. */
    private static void house(OutGround g, int x0, int z0, int door) {
        fill(g, x0, 64, z0, x0 + 5, 67, z0 + 5, STONE);
        fill(g, x0 + 1, 64, z0 + 1, x0 + 4, 66, z0 + 4, AIR);
        fill(g, x0, 64, z0 + 2, x0, 65, z0 + 2, door);
    }

    private static List<OutNooks.Nook> nooks(OutGround g) {
        return OutNooks.of(g, MIDDLE, REACH, new Random(7));
    }

    private static void allGood(OutGround g, List<OutNooks.Nook> all) {
        for (OutNooks.Nook n : all) {
            OutNooks.Cell c = n.at();
            assertTrue(g.stands(c.x(), c.y(), c.z()), c.toString());
            assertTrue(Math.max(Math.abs(c.x()), Math.abs(c.z())) <= REACH - OutNooks.FROM_EDGE, "not by the edge: " + c);
            assertTrue(c.away(MIDDLE) >= OutNooks.FROM_MIDDLE, "nor where everybody starts: " + c);
            assertTrue(n.seen() <= OutNooks.SEEN, c + " is seen from " + n.seen());
            for (OutNooks.Nook o : all) {
                assertTrue(o == n || o.at().away(c) >= OutNooks.APART, "never two together: " + c + " " + o.at());
            }
        }
    }

    @Test
    void aBareLawnHasNone() {
        OutGround g = lawn();
        assertEquals(33 * 33, OutNooks.walk(g, MIDDLE, REACH).size());
        assertEquals(List.of(), nooks(g));
    }

    @Test
    void behindAHedgeCornerAndInAHouse() {
        OutGround g = lawn();
        int leaves = OutGround.kind("OAK_LEAVES", true, false);
        fill(g, 9, 64, 4, 13, 65, 4, leaves); // a corner of hedge, open away from the middle
        fill(g, 9, 64, 4, 9, 65, 9, leaves);
        List<OutNooks.Nook> hedge = nooks(g);
        assertFalse(hedge.isEmpty());
        allGood(g, hedge);
        assertEquals(new OutNooks.Cell(10, 64, 5), hedge.get(0).at(), "right in its corner");
        house(g, 9, -12, OutGround.kind("OAK_DOOR", true, false));
        List<OutNooks.Nook> both = nooks(g);
        allGood(g, both);
        assertTrue(both.stream().anyMatch(n -> n.at().x() > 9 && n.at().x() < 14 && n.at().z() > -12 && n.at().z() < -7),
                "through its door: " + both);
    }

    @Test
    void neverWhereNobodyCanWalk() {
        OutGround g = lawn();
        house(g, 9, -12, STONE); // no door at all
        assertTrue(nooks(g).stream().noneMatch(n -> n.at().x() > 9 && n.at().x() < 14 && n.at().z() > -12 && n.at().z() < -7));
        OutGround pond = lawn();
        fill(pond, 9, 64, 4, 13, 65, 9, STONE);
        fill(pond, 10, 64, 5, 13, 65, 9, OutGround.kind("WATER", false, false));
        assertEquals(List.of(), nooks(pond), "not in the water");
    }

    @Test
    void oneClimbsABlockAndJumpsDownThreeButNotAFence() {
        OutGround g = lawn();
        fill(g, 5, 64, -17, 5, 64, 17, STONE); // a step across the lawn
        assertEquals(33 * 33, OutNooks.walk(g, MIDDLE, REACH).size());
        fill(g, 5, 64, -17, 5, 64, 17, OutGround.kind("OAK_FENCE", true, false));
        assertEquals(33 * 21, OutNooks.walk(g, MIDDLE, REACH).size(), "the near side of it");
        fill(g, 5, 64, 0, 5, 64, 0, OutGround.kind("OAK_FENCE_GATE", true, false));
        assertEquals(33 * 32 + 1, OutNooks.walk(g, MIDDLE, REACH).size(), "through its gate");
        OutGround pit = lawn();
        fill(pit, 5, 61, -17, 17, 63, 17, AIR); // three down
        assertEquals(33 * 33, OutNooks.walk(pit, MIDDLE, REACH).size());
        fill(pit, 5, 60, -17, 17, 60, 17, AIR); // four
        assertEquals(33 * 21, OutNooks.walk(pit, MIDDLE, REACH).size());
    }

    @Test
    void neverDownAHoleOneDoesNotClimbOutOf() {
        OutGround g = lawn();
        fill(g, 9, 61, 4, 13, 63, 9, AIR); // three down, and sheer walls: a fine place to sit, and no way back
        OutNooks.Cell in = new OutNooks.Cell(9, 61, 4);
        Set<OutNooks.Cell> walk = OutNooks.walk(g, MIDDLE, REACH);
        assertTrue(walk.contains(in));
        assertFalse(OutNooks.back(g, MIDDLE, walk).contains(in));
        assertEquals(List.of(), nooks(g));
        fill(g, 9, 61, 9, 9, 61, 9, STONE); // steps out of it
        fill(g, 10, 61, 9, 10, 62, 9, STONE);
        assertTrue(OutNooks.back(g, MIDDLE, OutNooks.walk(g, MIDDLE, REACH)).contains(in));
        allGood(g, nooks(g));
        assertFalse(nooks(g).isEmpty());
    }

    @Test
    void whatIsInTheWayAndWhatIsNoPlaceToBe() {
        assertEquals(0, OutGround.kind("SHORT_GRASS", false, false));
        assertEquals(0, OutGround.kind("SNOW", true, false), "a dusting of it");
        assertEquals(OutGround.BODY | OutGround.STEP, OutGround.kind("GLASS", true, false), "one sees through a window");
        for (String bad : List.of("WATER", "LAVA", "FIRE", "SOUL_FIRE", "CACTUS", "SWEET_BERRY_BUSH", "POWDER_SNOW", "MAGMA_BLOCK")) {
            assertTrue((OutGround.kind(bad, true, false) & OutGround.BAD) != 0, bad);
        }
        OutGround g = lawn();
        assertFalse(g.stands(500, 64, 0), "what isn't loaded is nowhere to go");
    }

    @Test
    void notWhereTheyWereLastTimeWhileThereAreOthers() {
        List<OutNooks.Nook> three = List.of(new OutNooks.Nook(new OutNooks.Cell(10, 64, 0), 0.1),
                new OutNooks.Nook(new OutNooks.Cell(0, 64, 10), 0.1), new OutNooks.Nook(new OutNooks.Cell(-10, 64, 0), 0.2));
        Set<OutNooks.Cell> last = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            List<OutNooks.Nook> one = OutNooks.pick(three, 1, last, new Random(i));
            assertEquals(1, one.size());
            assertFalse(last.contains(one.get(0).at()));
            last = Set.of(one.get(0).at());
        }
        assertEquals(3, new HashSet<>(OutNooks.pick(three, 3, last, new Random(1))).size(), "all of them if all are wanted");
        assertEquals(3, OutNooks.pick(three, 5, last, new Random(1)).size(), "no more than there are");
    }
}
