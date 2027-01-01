package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornWays.Cell;
import com.dierks.homecraft.unicorn.UnicornWays.Is;
import com.dierks.homecraft.unicorn.UnicornWays.Meeting;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where a called unicorn comes to and from, on little worlds of blocks: a meadow with its ground at y 63 (feet at 64) and
 * whatever each test builds on it.
 */
class UnicornWaysTest {

    /** A meadow without end, and the blocks put on (or dug out of) it. */
    private static final class Meadow implements UnicornWays.Ground {
        final Map<Cell, Is> put = new HashMap<>();

        @Override
        public Is at(int x, int y, int z) {
            return put.getOrDefault(new Cell(x, y, z), y < 64 ? Is.FLOOR : Is.AIR);
        }

        @Override
        public boolean open(int x, int y, int z) {
            for (int up = y + 1; up < y + 60; up++) {
                if (at(x, up, z) == Is.FLOOR) {
                    return false;
                }
            }
            return true;
        }

        Meadow fill(int x0, int y0, int z0, int x1, int y1, int z1, Is is) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        put.put(new Cell(x, y, z), is);
                    }
                }
            }
            return this;
        }

        /** A house from -r to r with walls and a roof; its door is in the middle of the south wall. */
        Meadow house(int r) {
            fill(-r, 64, -r, r, 67, r, Is.FLOOR);
            fill(-r + 1, 64, -r + 1, r - 1, 66, r - 1, Is.AIR);
            return fill(0, 64, r, 0, 65, r, Is.DOOR);
        }

        /** A fence round the square from -r to r. */
        Meadow fence(int r) {
            fill(-r, 64, -r, r, 64, -r, Is.WALL);
            fill(-r, 64, r, r, 64, r, Is.WALL);
            fill(-r, 64, -r, -r, 64, r, Is.WALL);
            return fill(r, 64, -r, r, 64, r, Is.WALL);
        }
    }

    /** Somebody in the middle of (0, 0) who looks south (+z). */
    private static Meeting meet(UnicornWays ways) {
        return ways.meet(0.5, 64, 0.5, 0, 1, UnicornWays.STEPS);
    }

    @Test
    void onAMeadowItMeetsHerRightThereAndComesFromWhereSheLooks() {
        UnicornWays ways = new UnicornWays(new Meadow());
        Meeting m = meet(ways);
        assertNotNull(m);
        assertFalse(m.away(), "nothing to show the way for");
        double beside = m.place().from(0.5, 0.5);
        assertTrue(beside >= UnicornWays.BESIDE && beside <= 5, "beside her, not on her: " + m.place());
        assertTrue(m.place().z() > 0, "on the side she looks at");
        List<Cell> starts = ways.starts(m.place(), 0.5, 0.5, 0, 1);
        assertFalse(starts.isEmpty());
        double off = starts.getFirst().from(0.5, 0.5);
        assertTrue(off >= 12 && off <= 20, "some way off, to be seen coming: " + off);
        assertTrue(starts.getFirst().z() > Math.abs(starts.getFirst().x()), "before her eyes: " + starts.getFirst());
        for (Cell c : starts) {
            assertTrue(c.from(0.5, 0.5) >= 12 && c.from(0.5, 0.5) <= 20, c.toString());
        }
    }

    @Test
    void inHerHouseItWaitsOutsideTheDoorAndTheWayLeadsThroughIt() {
        Meadow world = new Meadow().house(5);
        UnicornWays ways = new UnicornWays(world);
        Meeting m = meet(ways);
        assertNotNull(m);
        assertTrue(m.place().z() > 5, "outside, where the door is: " + m.place());
        assertTrue(m.away(), "so the way is shown");
        assertTrue(m.way().contains(new Cell(0, 64, 5)), "through the door");
        assertEquals(m.place(), m.way().getLast());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                assertFalse(m.place().to(dx, 0, dz).equals(new Cell(0, 64, 5)), "never in the way of a door");
            }
        }
        // and it comes from outside: nothing in the house is a place for it
        for (Cell c : ways.starts(m.place(), m.place().x(), m.place().z(), 0, 1)) {
            assertTrue(Math.abs(c.x()) > 5 || Math.abs(c.z()) > 5, c.toString());
        }
    }

    @Test
    void inACaveUnderTheMeadowItWaitsAtTheTopOfTheLadder() {
        Meadow world = new Meadow().fill(-3, 55, -3, 3, 57, 3, Is.AIR).fill(3, 55, 0, 3, 63, 0, Is.CLIMB);
        Meeting m = new UnicornWays(world).meet(0.5, 55, 0.5, 0, 1, UnicornWays.STEPS);
        assertNotNull(m);
        assertEquals(64, m.place().y(), "up on the meadow");
        assertTrue(m.away());
    }

    @Test
    void farFromAnyOpenPlaceThereIsNone() {
        Meadow sealed = new Meadow().fill(-3, 40, -3, 3, 42, 3, Is.AIR);
        assertNull(new UnicornWays(sealed).meet(0.5, 40, 0.5, 0, 1, UnicornWays.STEPS), "a cave with no way out");
        Meadow hall = new Meadow().house(40);
        assertNull(meet(new UnicornWays(hall)), "the door is much too far");
    }

    /** In a fenced garden it comes from the far end of the garden: never over the fence, nor through the closed gate. */
    @Test
    void itNeverComesThroughAFence() {
        Meadow world = new Meadow().fence(9);
        world.fill(0, 64, 9, 1, 64, 9, Is.DOOR); // the gate, shut
        UnicornWays ways = new UnicornWays(world);
        Meeting m = meet(ways);
        List<Cell> starts = ways.starts(m.place(), 0.5, 0.5, 0, 1);
        assertFalse(starts.isEmpty(), "as far off as there is");
        for (Cell c : starts) {
            assertTrue(Math.abs(c.x()) < 8 && Math.abs(c.z()) < 8, "in the garden: " + c);
        }
        assertTrue(ways.comesFrom(m.place(), 0.5, 0.5, 20).keySet().stream()
                .allMatch(c -> Math.abs(c.x()) < 9 && Math.abs(c.z()) < 9));
        Meadow yard = new Meadow().fence(4);
        UnicornWays small = new UnicornWays(yard);
        Meeting there = meet(small);
        assertNotNull(there, "a small yard still has room for it to stand");
        assertTrue(small.starts(there.place(), 0.5, 0.5, 0, 1).isEmpty(), "but none to run in: it is simply there");
    }

    @Test
    void itStandsOnNoEdgeInNoWaterAndUnderNoRoof() {
        UnicornWays water = new UnicornWays(new Meadow().fill(3, 63, -40, 3, 63, 40, Is.WATER));
        assertTrue(water.stands(new Cell(0, 64, 0)));
        assertFalse(water.stands(new Cell(3, 64, 0)), "on a brook");
        UnicornWays wall = new UnicornWays(new Meadow().fill(3, 64, -40, 3, 66, 40, Is.FLOOR));
        assertFalse(wall.stands(new Cell(2, 64, 0)), "with its side in a wall");
        assertTrue(wall.stands(new Cell(1, 64, 0)));
        UnicornWays cliff = new UnicornWays(new Meadow().fill(3, 40, -40, 40, 63, 40, Is.AIR));
        assertFalse(cliff.stands(new Cell(2, 64, 0)), "with its feet over a drop");
        assertTrue(cliff.comesFrom(new Cell(0, 64, 0), 0.5, 0.5, 20).keySet().stream().allMatch(c -> c.x() < 3),
                "and it runs over none");
        UnicornWays roof = new UnicornWays(new Meadow().fill(-3, 68, -3, 3, 68, 3, Is.FLOOR));
        assertFalse(roof.stands(new Cell(0, 64, 0)));
        Meeting m = meet(roof);
        assertNotNull(m, "under a porch");
        assertTrue(Math.abs(m.place().x()) > 3 || Math.abs(m.place().z()) > 3, "out from under it: " + m.place());
    }

    @Test
    void upAndDownAHillItRunsBlockByBlock() {
        Meadow hill = new Meadow();
        for (int step = 0; step < 6; step++) { // a stair of terraces, two deep, going up to the south
            hill.fill(-40, 64 + step, 6 + 2 * step, 40, 64 + step, 60, Is.FLOOR);
        }
        UnicornWays ways = new UnicornWays(hill);
        assertTrue(ways.comesFrom(meet(ways).place(), 0.5, 0.5, 20).keySet().stream().anyMatch(c -> c.y() == 70),
                "down from the top");
        UnicornWays cliff = new UnicornWays(new Meadow().fill(-40, 64, 6, 40, 65, 60, Is.FLOOR));
        assertTrue(cliff.comesFrom(meet(cliff).place(), 0.5, 0.5, 20).keySet().stream().allMatch(c -> c.y() == 64),
                "but not off a wall two blocks high");
    }

    @Test
    void swimmingSheIsMetOnTheShore() {
        Meadow lake = new Meadow().fill(-10, 58, -10, 10, 63, 10, Is.WATER);
        Meeting m = new UnicornWays(lake).meet(0.5, 62.4, 0.5, 0, 1, UnicornWays.STEPS);
        assertNotNull(m);
        assertTrue(m.place().z() > 10 && m.place().y() == 64, "on the bank she looks at: " + m.place());
    }

    @Test
    void sheMayStandOnAnEdgeOrBeInTheMiddleOfAHop() {
        Meadow block = new Meadow().fill(0, 64, 0, 0, 64, 0, Is.FLOOR);
        assertNotNull(new UnicornWays(block).meet(1.2, 65, 0.5, 0, 1, 6), "leaning over the edge of a block");
        assertNotNull(new UnicornWays(new Meadow()).meet(0.5, 65.2, 0.5, 0, 1, 6), "in the air");
        assertNotNull(new UnicornWays(new Meadow()).meet(0.5, 63.9, 0.5, 0, 1, 6), "on a path or a field, a bit lower");
    }

    @Test
    void sayingGoodbyeItTrotsOffAwayFromHer() {
        Cell here = new Cell(0, 64, 3);
        Cell to = new UnicornWays(new Meadow()).off(here, 0.5, 0.5);
        assertNotNull(to);
        double far = to.from(0.5, 3.5);
        assertTrue(far >= 6 && far <= UnicornWays.GOES + 1, "a few steps: " + far);
        assertTrue(to.z() > 8, "and not past her: " + to);
    }

    @Test
    void inAPenItGoesAsFarAsItCanAndInASmallOneNowhere() {
        Cell here = new Cell(0, 64, 0);
        Cell to = new UnicornWays(new Meadow().fence(7)).off(here, 0.5, 2.5);
        assertNotNull(to);
        assertTrue(Math.abs(to.x()) < 7 && Math.abs(to.z()) < 7, "not through the fence: " + to);
        assertNull(new UnicornWays(new Meadow().fence(2)).off(here, 0.5, 2.5), "then it only twinkles");
    }
}
