package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner's fixed rule, looked at with eyes ("no window, balcony, open floor, glass ... may show it"): from every place
 * somebody stands in every room of the Clubhouse, and from all round and over the house, standing and in a jump, no line
 * reaches the Game Parlor's air. ({@link GreatHouseTest} proves the same for every choice of rooms the other way: sight
 * has no way out of it at all.)
 */
class ParlorLeakTest {

    private static final ClubhouseSettings S = ClubhouseSettings.defaults();

    @Test
    void nobodySeesIntoTheParlorFromAnywhere() {
        for (Box box : List.of(S.domeBox(), S.highBox(), S.box(), S.oldBox())) {
            HouseCheck c = new HouseCheck(box, ClubhousePlanner.Rooms.BOTH);
            Map<String, int[]> eyes = c.eyesIntoTheParlor();
            String what = box.sizeX() + " x " + box.sizeY() + " x " + box.sizeZ();
            boolean high = ClubhousePlanner.high(box);
            for (String room : high ? List.of("the hall", "the galleries", "the skywalk", "the Arcade Room", "the Party Room",
                    "the trophy hall", "outside") : List.of("the hall", "the Arcade Room", "the Party Room",
                    "the trophy hall", "outside")) {
                for (String how : room.equals("outside") ? List.of("") : List.of(", standing", ", in a jump")) {
                    int[] n = eyes.get(room + how);
                    assertTrue(n != null && n[1] >= 40, what + ": looked from " + room + how);
                    assertEquals(0, n[0], what + ": of " + n[1] + " eyes in " + room + how);
                }
            }
            assertTrue(Set.of("the hall", "the galleries", "the skywalk", "the Arcade Room", "the Party Room", "the trophy hall")
                    .containsAll(eyes.keySet().stream().filter(k -> !k.equals("outside")).map(k -> k.substring(0,
                            k.indexOf(','))).toList()), "every room is one of these");
            assertEquals(List.of(), c.parlorSeenFrom(), what);
            assertEquals(List.of(), c.waysOut(), what + ": no walk leads in");
        }
    }

    /**
     * The same for whoever is as small as a mouse or a crumb. An eye that small, pressed to a wall, is nearer to it than the
     * nearest thing the game draws: it looks into the wall. No look that begins in one ends in the Parlor, up to
     * the widest view the game's settings have.
     */
    @Test
    void norDoesAMouseWithItsNoseToAWall() {
        for (Box box : List.of(S.domeBox(), S.box())) {
            HouseCheck c = new HouseCheck(box, ClubhousePlanner.Rooms.BOTH);
            for (double size : new double[]{1, ClubSizes.MOUSE, ClubSizes.CRUMB}) {
                for (double fov : new double[]{70, 110}) {
                    assertEquals(List.of(), c.throughTheWalls(size, fov), box.sizeY() + " high, size " + size + ", view " + fov);
                }
            }
        }
        // and the check sees what it is there for: with whole blocks where the panes are buried it finds the way through
        HouseCheck c = new HouseCheck(S.domeBox(), ClubhousePlanner.Rooms.BOTH);
        int panes = 0;
        for (int x = 1; x < 31; x++) {
            for (int y = 8; y <= 12; y++) {
                for (int z = 31; z <= 62; z++) {
                    boolean shut = "minecraft:glass".equals(c.at(x, y, z));
                    for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                        String n = c.at(x + d[0], y + d[1], z + d[2]);
                        shut &= HouseCheck.stopsSight(n) || "minecraft:glass".equals(n) || "minecraft:stone".equals(n);
                    }
                    if (shut) {
                        c.put(x, y, z, "minecraft:stone");
                        panes++;
                    }
                }
            }
        }
        assertTrue(panes > 100, "panes nobody ever sees: " + panes);
        assertTrue(!c.throughTheWalls(ClubSizes.CRUMB, 70).isEmpty(), "a crumb in the doll's bedroom");
        assertTrue(!c.throughTheWalls(ClubSizes.MOUSE, 110).isEmpty(), "a mouse at the gallery's end");
    }

    /** The eyes find a hole when there is one: a window in its roof, a pane in its wall, an open block in its floor. */
    @Test
    void aHoleIsFound() {
        Box box = S.domeBox();
        record Hole(String what, String room, int x, int y, int z) {
        }
        for (Hole h : List.of(new Hole("a pane in the ceiling", "outside", 4, SecretParlor.CEILING, 40),
                new Hole("a window in the west wall", "outside", 0, SecretParlor.FLOOR + 2, 40),
                new Hole("glass in the skywalk's ceiling", "the skywalk, standing", 15, SecretParlor.FLOOR, 42))) {
            HouseCheck c = new HouseCheck(box, ClubhousePlanner.Rooms.BOTH);
            for (int dz = 0; dz < 2; dz++) { // the ceiling hangs one block lower beside the attic: through both
                for (int y = h.y() - 1; y <= h.y() + (h.y() == SecretParlor.FLOOR ? 1 : 0); y++) {
                    c.put(h.x(), y, h.z() + dz, "minecraft:glass");
                }
            }
            assertTrue(c.eyesIntoTheParlor().get(h.room())[0] > 0, h.what());
            assertTrue(!c.parlorSeenFrom().isEmpty(), h.what());
        }
    }
}
