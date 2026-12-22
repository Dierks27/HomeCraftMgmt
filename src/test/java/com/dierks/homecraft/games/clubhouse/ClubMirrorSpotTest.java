package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Wardrobe's mirror in the Clubhouse: its spot is clear in every size of room the Clubhouse can have (the main room
 * alone, with its wing at the old size, with the grown wing, and with the high Parlor), with every choice of side
 * rooms, at Christmas too; and a spot with anything in the way is refused, so the mirror never stands in a wall, a
 * table, a seat or where somebody arrives.
 */
class ClubMirrorSpotTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();

    /** Every room the Clubhouse can be: its box and the side rooms built in it. */
    private static List<Object[]> rooms() {
        List<Object[]> out = new ArrayList<>();
        out.add(new Object[]{"the main room alone", SETTINGS.mainBox(), ClubhousePlanner.Rooms.NONE});
        for (Box box : new Box[]{SETTINGS.oldBox(), SETTINGS.box(), SETTINGS.highBox()}) {
            String size = box.sizeX() + " x " + box.sizeY() + " x " + box.sizeZ();
            out.add(new Object[]{size + ", every room", box, ClubhousePlanner.Rooms.BOTH});
            out.add(new Object[]{size + ", the Arcade Room only", box, new ClubhousePlanner.Rooms(true, false)});
            out.add(new Object[]{size + ", the Trophy Room only", box, new ClubhousePlanner.Rooms(false, true)});
            out.add(new Object[]{size + ", no side room", box, ClubhousePlanner.Rooms.NONE});
        }
        return out;
    }

    @Test
    void theSpotIsClearInEveryRoomTheClubhouseCanBe() {
        ClubMirrorSpot.Spot first = null;
        for (Object[] room : rooms()) {
            Box box = (Box) room[1];
            ClubhousePlanner.Rooms rooms = (ClubhousePlanner.Rooms) room[2];
            ClubhouseSite site = ClubhousePlanner.plan(box, rooms);
            List<String> why = new ArrayList<>();
            ClubMirrorSpot.Spot spot = ClubMirrorSpot.pick(site, rooms, why);
            assertNotNull(spot, room[0] + ": no clear spot - " + why);
            assertEquals(ClubMirrorSpot.candidates(box).get(0), spot, room[0] + ": the first choice is clear - " + why);
            if (first == null) {
                first = spot;
            }
            assertEquals(first.x() - SETTINGS.mainBox().minX(), spot.x() - box.minX(), room[0]
                    + ": the same place in every room (the main room never moves)");
            assertEquals(first.z() - SETTINGS.mainBox().minZ(), spot.z() - box.minZ());
            // in the main room, on its floor, against its south wall, looking north into the room
            assertEquals(box.minY() + 1.0, spot.y());
            assertEquals(box.minZ() + ClubhousePlanner.MAIN_Z - 1.0, spot.z());
            assertEquals(0, spot.outX());
            assertEquals(-1, spot.outZ());
            assertEquals(180f, spot.yaw());
            assertTrue(spot.x() - box.minX() > 1 + ClubMirrorSpot.WIDE / 2.0
                    && spot.x() - box.minX() < 31 - ClubMirrorSpot.WIDE / 2.0, "inside the side walls");
            // nobody arrives into it, nobody sits in it, no decoration (the plan's, or Christmas's) is in it
            for (ClubhouseSite.Spot s : site.spawns()) {
                assertTrue(Math.hypot(s.x() - spot.x(), s.z() - (spot.z() - 0.5)) >= ClubMirrorSpot.KEEP_CLEAR,
                        room[0] + ": an arrival spot at " + s);
            }
            List<ClubhousePlanner.Prop> christmas = ChristmasDecor.props(box, true, List.of(), List.of(), Set.of());
            assertTrue(christmas.size() > 20, "the tree, the garland and the wreath");
            assertNull(ClubMirrorSpot.blocked(spot, ClubMirrorSpot.blocks(site.plan()), site.spawns(),
                    ClubhousePlanner.seats(box), christmas), room[0] + ": clear of the Christmas decorations");
            // and it is not in an archway (a way through to a side room)
            for (int x0 : new int[]{ClubhousePlanner.ARCH_ARCADE_X0, ClubhousePlanner.ARCH_TROPHY_X0}) {
                double lo = box.minX() + x0 - 0.5;
                double hi = box.minX() + x0 + ClubhousePlanner.ARCH_W + 0.5;
                assertTrue(spot.x() + ClubMirrorSpot.WIDE / 2.0 <= lo || spot.x() - ClubMirrorSpot.WIDE / 2.0 >= hi,
                        room[0] + ": beside the archway at " + x0 + ", not in it");
            }
        }
    }

    @Test
    void theOtherChoicesAreRealPlacesToo() {
        // if the first is ever built over, the second (east of the other archway's flower tub) is clear as well
        Box box = SETTINGS.highBox();
        ClubhouseSite site = ClubhousePlanner.plan(box, ClubhousePlanner.Rooms.BOTH);
        List<ClubMirrorSpot.Spot> all = ClubMirrorSpot.candidates(box);
        assertEquals(5, all.size());
        Map<Long, String> blocks = ClubMirrorSpot.blocks(site.plan());
        assertNull(ClubMirrorSpot.blocked(all.get(1), blocks, site.spawns(), ClubhousePlanner.seats(box),
                ClubhousePlanner.decor(box, ClubhousePlanner.Rooms.BOTH)));
        // the wall between the archways is clear of blocks, but the Christmas wreath hangs there
        assertNull(ClubMirrorSpot.blocked(all.get(2), blocks, site.spawns(), ClubhousePlanner.seats(box),
                ClubhousePlanner.decor(box, ClubhousePlanner.Rooms.BOTH)));
        String wreath = ClubMirrorSpot.blocked(all.get(2), blocks, site.spawns(), ClubhousePlanner.seats(box),
                ChristmasDecor.props(box, true, List.of(), List.of(), Set.of()));
        assertNotNull(wreath, "which is why it is not the first choice");
        assertTrue(wreath.contains("xmas.wreath"), wreath);
        // each faces into the room from its wall
        assertEquals(180f, all.get(1).yaw());
        assertEquals(-90f, all.get(3).yaw(), "on the west wall, looking east");
        assertEquals(90f, all.get(4).yaw(), "on the east wall, looking west");
    }

    @Test
    void anythingInTheWayRefusesASpot() {
        Box box = SETTINGS.mainBox();
        ClubhouseSite site = ClubhousePlanner.plan(box, ClubhousePlanner.Rooms.NONE);
        ClubMirrorSpot.Spot spot = ClubMirrorSpot.candidates(box).get(0);
        Map<Long, String> blocks = ClubMirrorSpot.blocks(site.plan());
        List<ClubhousePlanner.Seat> seats = ClubhousePlanner.seats(box);
        assertNull(ClubMirrorSpot.blocked(spot, blocks, site.spawns(), seats, List.of()));
        int x = (int) Math.floor(spot.x());
        int y = (int) spot.y();
        int z = (int) Math.floor(spot.z());

        // a block where the mirror would hang, at any of its three heights, on either of its two blocks
        for (int dx = -1; dx <= 0; dx++) {
            for (int h = 0; h < ClubMirrorSpot.HIGH; h++) {
                Map<Long, String> built = new HashMap<>(blocks);
                put(built, x + dx, y + h, z - 1, "minecraft:bookshelf");
                String no = ClubMirrorSpot.blocked(spot, built, site.spawns(), seats, List.of());
                assertNotNull(no, "a bookshelf at " + dx + ", " + h);
                assertTrue(no.contains("bookshelf"), no);
            }
        }
        // a table where she would stand to look into it (but not something over her head there)
        Map<Long, String> table = new HashMap<>(blocks);
        put(table, x, y, z - 2, "minecraft:spruce_fence");
        assertNotNull(ClubMirrorSpot.blocked(spot, table, site.spawns(), seats, List.of()));
        Map<Long, String> beam = new HashMap<>(blocks);
        put(beam, x, y + 2, z - 2, "minecraft:spruce_slab");
        assertNull(ClubMirrorSpot.blocked(spot, beam, site.spawns(), seats, List.of()), "a beam overhead is no bother");
        // a rug on the floor is fine; a rug hung on the wall is not a floor rug
        Map<Long, String> rug = new HashMap<>(blocks);
        put(rug, x, y, z - 1, "minecraft:red_carpet");
        put(rug, x - 1, y, z - 2, "minecraft:red_carpet");
        assertNull(ClubMirrorSpot.blocked(spot, rug, site.spawns(), seats, List.of()));
        // a window or a gap instead of the wall behind it
        Map<Long, String> window = new HashMap<>(blocks);
        put(window, x, y + 1, z, "minecraft:glass_pane");
        assertTrue(ClubMirrorSpot.blocked(spot, window, site.spawns(), seats, List.of()).contains("no wall"));
        Map<Long, String> gap = new HashMap<>(blocks);
        gap.remove(key(x - 1, y, z));
        assertTrue(ClubMirrorSpot.blocked(spot, gap, site.spawns(), seats, List.of()).contains("no wall"));
        // no floor under it
        Map<Long, String> pit = new HashMap<>(blocks);
        pit.remove(key(x, y - 1, z - 1));
        assertTrue(ClubMirrorSpot.blocked(spot, pit, site.spawns(), seats, List.of()).contains("no floor"));
        // somebody arrives there, or sits there
        List<ClubhouseSite.Spot> arrivals = new ArrayList<>(site.spawns());
        arrivals.add(new ClubhouseSite.Spot(spot.x() + 0.5, spot.y(), spot.z() - 1.0, 180f));
        assertTrue(ClubMirrorSpot.blocked(spot, blocks, arrivals, seats, List.of()).contains("arrival"));
        List<ClubhousePlanner.Seat> chairs = new ArrayList<>(seats);
        chairs.add(new ClubhousePlanner.Seat(spot.x(), spot.y() + 0.5, spot.z() - 0.5, 0f, "red"));
        assertTrue(ClubMirrorSpot.blocked(spot, blocks, site.spawns(), chairs, List.of()).contains("seat"));
        // a seat upstairs over it is no seat in it
        List<ClubhousePlanner.Seat> upstairs = new ArrayList<>(seats);
        upstairs.add(new ClubhousePlanner.Seat(spot.x(), spot.y() + 9, spot.z() - 0.5, 0f, "red"));
        assertNull(ClubMirrorSpot.blocked(spot, blocks, site.spawns(), upstairs, List.of()));
        // with nothing clear anywhere there is no mirror, and every refusal is named
        List<String> why = new ArrayList<>();
        Map<Long, String> full = new HashMap<>(blocks);
        for (ClubMirrorSpot.Spot s : ClubMirrorSpot.candidates(box)) { // a barrel in the cell at each one's wall
            if (s.outX() == 0) {
                int wz = s.outZ() < 0 ? (int) Math.floor(s.z()) : (int) Math.floor(s.z()) - 1;
                put(full, (int) Math.floor(s.x()), y, wz + s.outZ(), "minecraft:barrel");
            } else {
                int wx = s.outX() < 0 ? (int) Math.floor(s.x()) : (int) Math.floor(s.x()) - 1;
                put(full, wx + s.outX(), y, (int) Math.floor(s.z()), "minecraft:barrel");
            }
        }
        for (ClubMirrorSpot.Spot s : ClubMirrorSpot.candidates(box)) {
            String no = ClubMirrorSpot.blocked(s, full, site.spawns(), seats, List.of());
            assertNotNull(no, "a barrel in " + s);
            why.add(no);
        }
        assertEquals(5, why.size());
        assertNull(ClubMirrorSpot.pick(null, ClubhousePlanner.Rooms.NONE, why), "no room, no mirror");
    }

    private static long key(int x, int y, int z) {
        return ClubMirrorSpot.key(x, y, z);
    }

    private static void put(Map<Long, String> blocks, int x, int y, int z, String block) {
        blocks.put(key(x, y, z), block);
    }
}
