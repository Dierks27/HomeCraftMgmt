package com.dierks.homecraft.courier;

import com.dierks.homecraft.courier.Doorstep.Area;
import com.dierks.homecraft.courier.Doorstep.Cell;
import com.dierks.homecraft.courier.Doorstep.Door;
import com.dierks.homecraft.courier.Doorstep.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Little houses of letters, a map for each height from the ground up: whoever waits stands before the door, never behind it. */
class DoorstepTest {

    /** # a block, . air, X a fence or furniture, s a step, D a door, , grass, * a flower, ~ water, % a field; under it all is ground. */
    private static final class House {
        final String[][] floors;
        final int turns;

        House(int turns, String... floors) {
            this.turns = turns;
            this.floors = new String[floors.length][];
            for (int i = 0; i < floors.length; i++) {
                this.floors[i] = floors[i].split("\n");
            }
        }

        Cell at(int x, int y, int z) {
            int a = x;
            int b = z;
            for (int i = 0; i < turns; i++) { // back again: a house is turned about the corner it is put at
                int c = a;
                a = b;
                b = -c;
            }
            if (y < 0) {
                return Cell.FLOOR;
            }
            if (y >= floors.length || b < 0 || b >= floors[y].length || a < 0 || a >= floors[y][b].length()) {
                return Cell.FREE;
            }
            return switch (floors[y][b].charAt(a)) {
                case '#' -> Cell.FLOOR;
                case 'X' -> Cell.WALL;
                case 's' -> Cell.STEP;
                case 'D' -> Cell.DOOR;
                case ',' -> Cell.GRASS;
                case '*' -> Cell.PLANT;
                case '~' -> Cell.LIQUID;
                case '%' -> Cell.BED;
                default -> Cell.FREE;
            };
        }

        /** {@code inwards}: the doors are hung the other way round. */
        Spot find(boolean inwards) {
            List<Door> doors = new ArrayList<>();
            for (int y = 0; y < floors.length; y++) {
                for (int x = -20; x <= 20; x++) {
                    for (int z = -20; z <= 20; z++) {
                        if (at(x, y, z) == Cell.DOOR && at(x, y - 1, z) != Cell.DOOR) {
                            boolean alongX = at(x + 1, y, z) == Cell.FLOOR || at(x - 1, y, z) == Cell.FLOOR;
                            int side = inwards ? -1 : 1;
                            doors.add(new Door(x, y, z, alongX ? 0 : side, alongX ? side : 0));
                        }
                    }
                }
            }
            return Doorstep.find(this::at, new Area(-12, -3, -12, 12, 12, 12), doors);
        }
    }

    private static final String FLOOR = "......\n.#####\n.#####\n.#####\n.#####\n.#####";
    private static final String DOOR = "......\n.#####\n.#..X#\n.D...#\n.#...#\n.#####";
    private static final String ROOF = "......\n.#####\n.#####\n.#####\n.#####\n.#####";

    /** The village's house: its floor a block above the ground, nothing before its door; however it is turned, and its door hung. */
    @Test
    void outsideBesideTheDoorHoweverTheHouseIsTurned() {
        for (int turns = 0; turns < 4; turns++) {
            for (boolean inwards : new boolean[]{false, true}) {
                Spot s = new House(turns, FLOOR, DOOR, DOOR, ROOF).find(inwards);
                String what = "turned " + turns + ", inwards " + inwards + ": " + s;
                assertNotNull(s, what);
                assertEquals(0, s.y(), what);
                // back into the house's own measures: the door is at (1, 3) and leads to -x
                int x = s.x();
                int z = s.z();
                int dx = s.dx();
                int dz = s.dz();
                for (int i = 0; i < turns; i++) {
                    int c = x;
                    x = z;
                    z = -c;
                    c = dx;
                    dx = dz;
                    dz = -c;
                }
                assertEquals(-1, x, what);
                assertEquals(1, Math.abs(z - 3), what + ": not in the way");
                assertEquals(-1, dx, what);
                assertEquals(0, dz, what);
            }
        }
        assertEquals(90f, new House(0, FLOOR, DOOR, DOOR, ROOF).find(false).yaw(), 0.01f, "to the west, away from the house");
    }

    /** Not in the flowers and not on the field, if there is a place without; in them rather than nowhere. */
    @Test
    void notInTheFlowerBed() {
        House h = new House(0, FLOOR, DOOR, DOOR, ROOF);
        List<Door> door = List.of(new Door(1, 1, 3, 1, 0));
        Area area = new Area(-12, -3, -12, 12, 12, 12);
        Spot beds = Doorstep.find((x, y, z) -> x == -1 && z == 2 && y == 0 ? Cell.PLANT : x == -1 && z == 4 && y == -1 ? Cell.BED
                : h.at(x, y, z), area, door);
        assertNotNull(beds);
        assertTrue(beds.x() != -1 && beds.x() < 1 && beds.z() != 3, "neither in them nor in the way: " + beds);
        Spot flowers = Doorstep.find((x, y, z) -> y == 0 && h.at(x, y, z) == Cell.FREE ? Cell.PLANT : h.at(x, y, z), area, door);
        assertNotNull(flowers, "flowers everywhere: in them, but outside");
        assertTrue(flowers.x() < 1);
    }

    /** A yard with a wall round it is not outside, and nobody waits behind a wall: at the gate. */
    @Test
    void notBehindTheWallOfAYard() {
        String floor = "........\n########\n########\n########\n########";
        String rooms = "........\nXXXX####\n....D..#\nXXXX####\n........";
        Spot s = new House(0, floor, rooms, rooms, floor).find(false);
        assertNotNull(s);
        assertEquals(1, Math.abs(s.z() - 2), "beside the gate: " + s);
        assertEquals(-1, s.x(), "before it: " + s);
    }

    /** Two doors side by side: before neither of them. */
    @Test
    void notInTheWayOfASecondDoor() {
        String two = "......\n.#####\n.#..X#\n.D...#\n.D...#\n.#####";
        Spot s = new House(0, FLOOR, two, two, ROOF).find(true);
        assertNotNull(s);
        assertTrue(s.x() < 1 && s.z() != 3 && s.z() != 4, s.toString());
    }

    /** A house on a mound, its door three blocks over the field, and one that has a roof over the step. */
    @Test
    void downFromAMound() {
        Spot s = new House(0, FLOOR, FLOOR, FLOOR, DOOR, DOOR, ROOF).find(false);
        assertNotNull(s);
        assertEquals(0, s.y(), "on the ground: " + s);
        assertTrue(s.x() < 1, s.toString());
    }

    /** No door that leads out, no air to stand in, water all round: nowhere, and the caller does what it did before. */
    @Test
    void nowhereIsNowhere() {
        assertNull(new House(0, FLOOR, ROOF, ROOF, ROOF).find(false), "no door");
        House h = new House(0, FLOOR, DOOR, DOOR, ROOF);
        List<Door> door = List.of(new Door(1, 1, 3, 1, 0));
        Area area = new Area(-12, -3, -12, 12, 12, 12);
        assertNull(Doorstep.find((x, y, z) -> x < 1 && y >= 0 ? Cell.WALL : h.at(x, y, z), area, door), "walled in");
        assertNull(Doorstep.find((x, y, z) -> x < 1 && y < 0 ? Cell.LIQUID : h.at(x, y, z), area, door), "in a lake");
    }

    /** Head room: not under a low roof. */
    @Test
    void notUnderALowRoof() {
        House h = new House(0, FLOOR, DOOR, DOOR, ROOF);
        Spot s = Doorstep.find((x, y, z) -> x == -1 && y == 1 ? Cell.WALL : h.at(x, y, z), new Area(-12, -3, -12, 12, 12, 12),
                List.of(new Door(1, 1, 3, 1, 0)));
        assertTrue(s == null || s.x() == 0, "not where one's head is in it: " + s);
    }
}
