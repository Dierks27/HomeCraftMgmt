package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The Wardrobe's mirror in the Clubhouse: its spot is clear in every size of room the Clubhouse can have (the main room
 * alone, with its wing at the old size, with the grown wing, and with the high Parlor), with every choice of side
 * rooms, at Christmas too; a spot with anything in the way is refused, so the mirror never stands in a wall, a
 * table, a seat or where somebody arrives; and its tap box, the biggest in the room, never covers another figure's
 * (December's Elf and reindeer hide "in the corner by the planter", which is where it would stand first).
 */
class ClubMirrorSpotTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();

    /** Every room the Clubhouse can be: its box and the side rooms built in it. */
    private static List<Object[]> rooms() {
        List<Object[]> out = new ArrayList<>();
        out.add(new Object[]{"the main room alone", SETTINGS.mainBox(), ClubhousePlanner.Rooms.NONE});
        for (Box box : new Box[]{SETTINGS.oldBox(), SETTINGS.box(), SETTINGS.highBox(), SETTINGS.domeBox()}) {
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
            boolean tall = ClubhousePlanner.high(box);
            ClubhousePlanner.Rooms rooms = (ClubhousePlanner.Rooms) room[2];
            ClubhouseSite site = ClubhousePlanner.plan(box, rooms);
            List<String> why = new ArrayList<>();
            ClubMirrorSpot.Spot spot = ClubMirrorSpot.pick(site, rooms, why);
            assertNotNull(spot, room[0] + ": no clear spot - " + why);
            // the first two choices are December's Elf's and a reindeer's corners by the planters: the mirror yields
            // to them all year, and stands two blocks further along the wall from the east planter
            // (plan 20, a tall box: the wall made for it in the Rose Corner, the first choice)
            assertEquals(ClubMirrorSpot.candidates(box).get(tall ? 0 : 2), spot, room[0] + ": its own choice - " + why);
            if (tall) {
                assertEquals(List.of(), why, room[0].toString());
                assertEquals(GrandHall.mirrorWall(box), spot);
            } else {
                assertEquals(2, why.size(), room[0] + ": " + why);
                assertTrue(why.get(0).contains("the Elf") && why.get(1).contains("a reindeer"), why.toString());
                assertEquals(box.minX() + ClubhousePlanner.ARCH_TROPHY_X0 + ClubhousePlanner.ARCH_W + 5.0, spot.x());
            }
            assertNull(ClubMirrorSpot.crowded(spot, box, ClubMirrorSpot.figures(box)));
            for (ClubMirrorSpot.Other o : ClubMirrorSpot.figures(box)) { // the rule itself, worked out again here
                double reach = (ClubMirrorSpot.TAP_W + o.wide()) / 2;
                double gap = Math.max(Math.abs(ClubMirrorSpot.tapX(spot) - box.minX() - o.x()) - reach,
                        Math.abs(ClubMirrorSpot.tapZ(spot) - box.minZ() - o.z()) - reach);
                assertTrue(gap >= ClubMirrorSpot.TAP_CLEAR, room[0] + ": " + o.name() + " is " + gap + " away");
            }
            if (first == null) {
                first = spot;
            }
            if (!tall) {
                assertEquals(first.x() - SETTINGS.mainBox().minX(), spot.x() - box.minX(), room[0]
                        + ": the same place in every lower room (the main room never moves)");
                assertEquals(first.z() - SETTINGS.mainBox().minZ(), spot.z() - box.minZ());
            }
            // in the main room, on its floor, against its south wall, looking north into the room
            assertEquals(box.minY() + 1.0, spot.y());
            assertEquals(ClubhousePlanner.high(box) ? box.minZ() + GrandHall.CORNER_Z : box.minZ() + ClubhousePlanner.MAIN_Z - 1.0, spot.z());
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
            for (boolean arcade : new boolean[]{true, false}) {
                int x0 = ClubhousePlanner.archX0(box, arcade);
                double lo = box.minX() + x0 - 0.5;
                double hi = box.minX() + x0 + ClubhousePlanner.archW(box) + 0.5;
                assertTrue(spot.x() + ClubMirrorSpot.WIDE / 2.0 <= lo || spot.x() - ClubMirrorSpot.WIDE / 2.0 >= hi,
                        room[0] + ": beside the archway at " + x0 + ", not in it");
            }
        }
    }

    @Test
    void theOtherChoicesAreRealPlacesToo() {
        // the two beside the planters are clear rooms to stand in; only the little figures' corners refuse them
        Box box = SETTINGS.box();
        ClubhouseSite site = ClubhousePlanner.plan(box, ClubhousePlanner.Rooms.BOTH);
        List<ClubMirrorSpot.Spot> all = ClubMirrorSpot.candidates(box);
        assertEquals(6, all.size());
        Map<Long, String> blocks = ClubMirrorSpot.blocks(site.plan());
        for (int i = 0; i <= 2; i++) {
            assertNull(ClubMirrorSpot.blocked(all.get(i), blocks, site.spawns(), ClubhousePlanner.seats(box),
                    ClubhousePlanner.decor(box, ClubhousePlanner.Rooms.BOTH)), "choice " + i);
        }
        // the wall between the archways is clear of blocks, but the Christmas wreath hangs there
        assertNull(ClubMirrorSpot.blocked(all.get(3), blocks, site.spawns(), ClubhousePlanner.seats(box),
                ClubhousePlanner.decor(box, ClubhousePlanner.Rooms.BOTH)));
        String wreath = ClubMirrorSpot.blocked(all.get(3), blocks, site.spawns(), ClubhousePlanner.seats(box),
                ChristmasDecor.props(box, true, List.of(), List.of(), Set.of()));
        assertNotNull(wreath, "which is why it comes late");
        assertTrue(wreath.contains("xmas.wreath"), wreath);
        // each faces into the room from its wall
        assertEquals(180f, all.get(1).yaw());
        assertEquals(180f, all.get(2).yaw());
        assertEquals(-90f, all.get(4).yaw(), "on the west wall, looking east");
        assertEquals(90f, all.get(5).yaw(), "on the east wall, looking west");
    }

    /**
     * The mirror's tap box covers its whole frame, 1.8 wide and 2.7 high, and a client gives a click to the first box
     * its ray meets: a small figure standing in it could never be tapped (the Elf "in the corner by the planter" would
     * not be found on its day). So the mirror keeps a clear gap from every other tap box, and the two corners by the
     * planters, where it would stand first, are the Elf's and a reindeer's.
     */
    @Test
    void theMirrorsTapBoxNeverCoversAnotherFiguresTapBox() {
        Box box = SETTINGS.mainBox();
        List<ClubMirrorSpot.Spot> all = ClubMirrorSpot.candidates(box);
        String elf = ClubMirrorSpot.crowded(all.get(0), box, ClubMirrorSpot.FIGURES);
        assertNotNull(elf, "west of the Arcade archway's planter: the Elf's corner");
        assertTrue(elf.contains("the Elf's place in the corner by the planter"), elf);
        String deer = ClubMirrorSpot.crowded(all.get(1), box, ClubMirrorSpot.FIGURES);
        assertNotNull(deer, "east of the Trophy archway's planter: a reindeer's corner");
        assertTrue(deer.contains("reindeer"), deer);
        assertNull(ClubMirrorSpot.crowded(all.get(2), box, ClubMirrorSpot.FIGURES));
        assertNotNull(ClubMirrorSpot.crowded(all.get(4), box, ClubMirrorSpot.FIGURES),
                "the west corner is the Elf's place beside the fireplace");
        // the tap box: its middle 0.6 out from the wall, into the room
        ClubMirrorSpot.Spot spot = all.get(2);
        assertEquals(spot.x(), ClubMirrorSpot.tapX(spot));
        assertEquals(spot.z() - ClubMirrorSpot.TAP_OUT, ClubMirrorSpot.tapZ(spot));
        assertEquals(all.get(4).x() + ClubMirrorSpot.TAP_OUT, ClubMirrorSpot.tapX(all.get(4)), "from the west wall");
        // the gap is measured box to box, along the floor, either way round
        double rx = spot.x() - box.minX();
        double rz = ClubMirrorSpot.tapZ(spot) - box.minZ();
        double touch = (ClubMirrorSpot.TAP_W + 0.8) / 2;
        assertNotNull(ClubMirrorSpot.crowded(spot, box, List.of(new ClubMirrorSpot.Other("inside", rx, rz, 0.8))));
        assertNotNull(ClubMirrorSpot.crowded(spot, box, List.of(new ClubMirrorSpot.Other("touching", rx + touch, rz,
                0.8))));
        assertNotNull(ClubMirrorSpot.crowded(spot, box, List.of(new ClubMirrorSpot.Other("too near", rx,
                rz - touch - ClubMirrorSpot.TAP_CLEAR + 0.05, 0.8))));
        assertNull(ClubMirrorSpot.crowded(spot, box, List.of(new ClubMirrorSpot.Other("beside it", rx + touch
                + ClubMirrorSpot.TAP_CLEAR + 0.05, rz, 0.8))));
        assertNull(ClubMirrorSpot.crowded(spot, box, List.of(new ClubMirrorSpot.Other("in front of it", rx,
                rz - touch - ClubMirrorSpot.TAP_CLEAR - 0.05, 0.8))));
        assertNull(ClubMirrorSpot.crowded(spot, box, List.of()));
        assertNull(ClubMirrorSpot.crowded(spot, box, null));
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
        assertEquals(6, why.size());
        assertNull(ClubMirrorSpot.pick(null, ClubhousePlanner.Rooms.NONE, why), "no room, no mirror");
    }

    /**
     * Everything else in the Clubhouse that answers a tap and that this build has: the room's own tap targets, the tree
     * and its presents, Santa at each of his stops, the Hide and Seek start post.
     */
    @Test
    void theMirrorKeepsClearOfTheRoomsOwnTapTargets() {
        for (Object[] room : rooms()) {
            Box box = (Box) room[1];
            ClubhousePlanner.Rooms rooms = (ClubhousePlanner.Rooms) room[2];
            ClubMirrorSpot.Spot spot = ClubMirrorSpot.pick(ClubhousePlanner.plan(box, rooms), rooms, new ArrayList<>());
            List<ClubhousePlanner.Prop> props = new ArrayList<>(ClubhousePlanner.decor(box, rooms));
            List<ChristmasDecor.Named> everyone = new ArrayList<>();
            Set<UUID> ids = new HashSet<>();
            for (int i = 0; i < 16; i++) {
                UUID id = UUID.nameUUIDFromBytes(("p" + i).getBytes());
                everyone.add(new ChristmasDecor.Named(id, "Player" + i));
                ids.add(id);
            }
            props.addAll(ChristmasDecor.props(box, true, everyone, everyone, ids));
            List<ClubMirrorSpot.Other> taps = new ArrayList<>();
            for (ClubhousePlanner.Prop p : props) {
                if (("tap".equals(p.look()) || p.key().equals("feast.pot")) && p.y() < spot.y() + 3) { // (not upstairs)
                    taps.add(new ClubMirrorSpot.Other(p.key(), p.x() - box.minX(), p.z() - box.minZ(),
                            Math.max(0.9, p.sx() + 0.2)));
                }
            }
            for (int[] s : ClubSanta.stops(box)) {
                taps.add(new ClubMirrorSpot.Other("Santa", s[0] + 0.5, s[1] + 0.5, 0.6));
            }
            if (rooms.trophy() && ClubhousePlanner.grown(box)) {
                ClubhousePlanner.Place3 post = HideSpots.post(box);
                taps.add(new ClubMirrorSpot.Other("the start post", post.x() - box.minX(), post.z() - box.minZ(), 1.0));
            }
            assertTrue(taps.size() > ClubSanta.STOPS.length, "the presents at least");
            assertNull(ClubMirrorSpot.crowded(spot, box, taps), room[0].toString());
        }
    }

    /**
     * The little Christmas events are another release. In a build that has them this reads their own lists (every
     * hiding place of the Elf, every reindeer's place and spare, Santa's plate), so a place added or moved there can
     * never end up under the mirror unseen; in a build without them it is skipped, and {@link ClubMirrorSpot#FIGURES}
     * stands for them.
     */
    @Test
    void theMirrorKeepsClearOfEveryChristmasFigureInABuildThatHasThem() throws ReflectiveOperationException {
        Class<?> fun;
        try {
            fun = Class.forName("com.dierks.homecraft.games.clubhouse.ChristmasFunDecor");
        } catch (ClassNotFoundException e) {
            assumeTrue(false, "the little Christmas events are not in this build");
            return;
        }
        for (Object[] room : rooms()) {
            Box box = (Box) room[1];
            List<ClubMirrorSpot.Other> taps = figures(fun, ClubhousePlanner.high(box) ? "TALL_" : "");
            ClubhousePlanner.Rooms rooms = (ClubhousePlanner.Rooms) room[2];
            ClubMirrorSpot.Spot spot = ClubMirrorSpot.pick(ClubhousePlanner.plan(box, rooms), rooms, new ArrayList<>());
            assertNotNull(spot, room[0].toString());
            assertNull(ClubMirrorSpot.crowded(spot, box, taps), room[0].toString());
        }
        // and the numbers kept in ClubMirrorSpot are still theirs
        for (ClubMirrorSpot.Other o : ClubMirrorSpot.FIGURES) {
            assertTrue(figures(fun, "").stream().anyMatch(t -> t.x() == o.x() && t.z() == o.z()), o.name() + " has moved");
        }
    }

    /** Every figure's place in the lists whose names start with {@code house} (the tall house has its own). */
    private static List<ClubMirrorSpot.Other> figures(Class<?> fun, String house) throws ReflectiveOperationException {
        List<Object> places = new ArrayList<>();
        for (String list : new String[]{"ELF_SPOTS", "DEER_PLACES", "DEER_SPARE"}) {
            places.addAll((List<?>) field(fun, house + list));
        }
        places.add(field(fun, house + "PLATE_AT"));
        assertTrue(places.size() > 30, "every list was read: " + places.size());
        List<ClubMirrorSpot.Other> taps = new ArrayList<>();
        for (Object p : places) {
            if (number(p, "y") < 5) { // upstairs is another floor
                taps.add(new ClubMirrorSpot.Other(p.toString(), number(p, "x"), number(p, "z"), 0.95)); // the widest
            }
        }
        return taps;
    }

    private static Object field(Class<?> type, String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(null);
    }

    private static double number(Object place, String name) throws ReflectiveOperationException {
        java.lang.reflect.Method m = place.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        return ((Number) m.invoke(place)).doubleValue();
    }

    private static long key(int x, int y, int z) {
        return ClubMirrorSpot.key(x, y, z);
    }

    private static void put(Map<Long, String> blocks, int x, int y, int z, String block) {
        blocks.put(key(x, y, z), block);
    }
}
