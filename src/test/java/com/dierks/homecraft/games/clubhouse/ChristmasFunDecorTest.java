package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import com.dierks.homecraft.games.clubhouse.ChristmasFunDecor.Place;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Elf's hiding places, the reindeer's places and Santa's plate (0.66.0), in every room the Clubhouse can be: the
 * whole one (high and not), the one with its wing at the old size, each side room alone, and the main room alone. Every
 * place a room has is in no block, stands on something, is no seat, arrival spot, cabinet or regular's place, is on no
 * colour path and in no archway, is clear of the room's own decoration and of the tree and its presents, and is within
 * reach of somewhere a player can stand. The plan is untouched; every piece is a display keyed as Christmas's.
 */
class ChristmasFunDecorTest {

    /** A room the Clubhouse can be. */
    private record Room(String name, Box box, ClubhousePlanner.Rooms rooms, ClubhouseSite site,
                        Map<Long, String> blocks) {
        static Room of(String name, Box box, ClubhousePlanner.Rooms rooms) {
            ClubhouseSite site = ClubhousePlanner.plan(box, rooms);
            return new Room(name, box, rooms, site, RegularSpots.blocks(site.plan()));
        }
    }

    private static final ClubhouseSettings S = ClubhouseSettings.defaults();
    private static final List<Room> ROOMS = List.of(
            Room.of("high", S.highBox(), ClubhousePlanner.Rooms.BOTH),
            Room.of("whole", S.box(), ClubhousePlanner.Rooms.BOTH),
            Room.of("old wing", S.oldBox(), ClubhousePlanner.Rooms.BOTH),
            Room.of("arcade only", S.box(), new ClubhousePlanner.Rooms(true, false)),
            Room.of("party only", S.box(), new ClubhousePlanner.Rooms(false, true)),
            Room.of("main only", S.mainBox(), ClubhousePlanner.Rooms.NONE));
    private static final Room HIGH = ROOMS.get(0);

    private static List<ChristmasDecor.Named> players(int n) {
        List<ChristmasDecor.Named> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new ChristmasDecor.Named(UUID.nameUUIDFromBytes(("p" + i).getBytes()), "Player" + i));
        }
        return out;
    }

    /** Everything a figure at {@code p} must be clear of, checked in {@code r}. */
    private static void fair(Room r, Place p, double height, String what) {
        Box box = r.box();
        String where = r.name() + ": " + what + " " + p.name() + " (" + p.x() + ", " + p.y() + ", " + p.z() + ")";
        double x = box.minX() + p.x();
        double y = box.minY() + p.y();
        double z = box.minZ() + p.z();
        assertTrue(ChristmasFunDecor.usable(r.blocks(), box, p, height), where + " stands on something, in no block");
        assertTrue(r.site().in(x, y + 0.3, z) || p.y() >= 2, where + " is in the room");
        // nobody's place
        List<double[]> taken = new ArrayList<>();
        for (ClubhouseSite.Spot s : r.site().spawns()) {
            taken.add(new double[]{s.x(), s.z()});
        }
        for (ClubhouseSite.Spot s : r.site().podium()) {
            taken.add(new double[]{s.x(), s.z()});
        }
        for (ClubhousePlanner.Seat s : ClubhousePlanner.seats(box)) {
            taken.add(new double[]{s.x(), s.z()});
        }
        for (RegularSpots.Spot s : RegularSpots.of(r.site(), r.rooms())) {
            taken.add(new double[]{s.x(), s.z()});
        }
        if (r.rooms().arcade()) {
            for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(box)) {
                taken.add(new double[]{c.x(), c.z()});
            }
        }
        for (double[] t : taken) {
            assertTrue(Math.hypot(t[0] - x, t[1] - z) >= 0.95, where + " is on a seat, an arrival spot, a cabinet or a"
                    + " regular's place at " + (t[0] - box.minX()) + ", " + (t[1] - box.minZ()));
        }
        // on no colour path, in no archway
        for (int dy = -1; dy <= 0; dy++) {
            String b = r.blocks().get(RegularSpots.key((int) Math.floor(x), (int) Math.floor(y + 1e-6) + dy,
                    (int) Math.floor(z)));
            assertFalse(ClubhousePlanner.PATH_ARCADE.equals(b) || ClubhousePlanner.PATH_TROPHY.equals(b)
                    || ClubhousePlanner.RUNNER.equals(b), where + " is on a walkway: " + b);
        }
        assertFalse(ClubhousePlanner.arch(box, ClubhousePlanner.ARCH_ARCADE_X0).contains(x, y + 0.3, z)
                || ClubhousePlanner.arch(box, ClubhousePlanner.ARCH_TROPHY_X0).contains(x, y + 0.3, z),
                where + " is in an archway");
        // clear of the room's own decoration and of Christmas's (the tree, the presents, the stockings, the garland)
        List<ClubhousePlanner.Prop> decor = new ArrayList<>(ClubhousePlanner.decor(box, r.rooms()));
        List<ChristmasDecor.Named> all = players(16);
        Set<UUID> ids = new HashSet<>();
        all.forEach(n -> ids.add(n.id()));
        decor.addAll(ChristmasDecor.props(box, true, all, all, ids));
        for (ClubhousePlanner.Prop d : decor) {
            if (d.key().startsWith("xmas.tree.skirt") || "tap".equals(d.look()) || "label".equals(d.look())) {
                continue; // the skirt lies flat on the floor; names and tap targets are checked by the presents' boxes
            }
            boolean level = d.y() < y + height && d.y() + Math.max(0.2, d.sy()) > y;
            // a plain block display's place is its corner; a turned one's and an item's is its middle
            boolean corner = d.block() && "block".equals(ClubDecor.shape(d.look()));
            double mx = corner ? d.x() + d.sx() / 2 : d.x();
            double mz = corner ? d.z() + d.sz() / 2 : d.z();
            assertFalse(level && Math.hypot(mx - x, mz - z) < 0.55 + Math.max(d.sx(), d.sz()) / 2,
                    where + " is in the way of " + d.key());
        }
        double tree = Math.hypot(p.x() - ChristmasDecor.TREE_X, p.z() - ChristmasDecor.TREE_Z);
        assertTrue(tree > ChristmasDecor.TIERS[0][0] * Math.sqrt(2) / 2 + 0.3 || p.y() > 6, where + " is in the tree");
        // within reach of somewhere a player stands
        WalkGrid grid = WalkGrid.of(r.site().plan());
        RegularWays ways = RegularWays.of(r.site(), r.rooms());
        int ground = grid.floor(ways.door());
        boolean reach = false;
        for (WalkGrid.Cell c : grid.cellsOf(ground)) {
            if (c.seat()) {
                continue;
            }
            double flat = Math.hypot(c.cx() - x, c.cz() - z);
            if (flat <= 2.2 && y - c.h() <= 1.3 && y - c.h() >= -0.6) {
                reach = true;
                break;
            }
        }
        assertTrue(reach, where + " is within a small player's reach of the floor");
    }

    // ---- the plan --------------------------------------------------------------------------------------------------

    @Test
    void thePlanIsUntouched() {
        assertEquals(17, ClubhousePlanner.ALGO, "plan 17 still: the little events are displays, never blocks");
    }

    // ---- the Elf -----------------------------------------------------------------------------------------------------

    @Test
    void theWholeRoomHasEveryHidingPlaceAndSmallerRoomsTheirShare() {
        assertEquals(ChristmasFunDecor.ELF_SPOTS, ChristmasFunDecor.elfSpots(HIGH.blocks(), HIGH.box()),
                "the Clubhouse as it ships has them all");
        assertTrue(ChristmasFunDecor.ELF_SPOTS.size() >= 16, "a good list");
        Set<String> names = new HashSet<>();
        for (Place p : ChristmasFunDecor.ELF_SPOTS) {
            assertTrue(names.add(p.name()), "each place its own name: " + p.name());
        }
        for (Room r : ROOMS) {
            List<Place> spots = ChristmasFunDecor.elfSpots(r.blocks(), r.box());
            assertTrue(spots.size() >= 8, r.name() + " has places enough: " + spots.size());
            long main = spots.stream().filter(p -> p.z() < ClubhousePlanner.MAIN_Z).count();
            assertEquals(10, main, r.name() + ": the main room's places are in every room");
            if (!r.rooms().arcade()) {
                assertFalse(spots.stream().anyMatch(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() < 16),
                        r.name() + ": none in an Arcade Room that isn't there");
            }
            if (!r.rooms().trophy()) {
                assertFalse(spots.stream().anyMatch(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() >= 16),
                        r.name() + ": none in a Party Room that isn't there");
            }
        }
        List<Place> whole = ChristmasFunDecor.elfSpots(HIGH.blocks(), HIGH.box());
        assertTrue(whole.stream().anyMatch(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() < 16), "the Arcade Room");
        assertTrue(whole.stream().anyMatch(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() >= 16), "the Party Room");
    }

    @Test
    void everyHidingPlaceIsFairInEveryRoom() {
        for (Room r : ROOMS) {
            for (Place p : ChristmasFunDecor.elfSpots(r.blocks(), r.box())) {
                fair(r, p, ChristmasFunDecor.ELF_HEIGHT, "the Elf");
            }
        }
    }

    @Test
    void theElfIsSomewhereNewEachDayAndTheSameAllDay() {
        long start = LocalDate.of(2026, 12, 1).toEpochDay();
        for (Room r : ROOMS) {
            Set<Place> month = new HashSet<>();
            for (long d = start; d <= start + 31; d++) {
                Place today = ChristmasFunDecor.elfSpot(r.blocks(), r.box(), d, 0);
                assertNotNull(today, r.name());
                assertEquals(today, ChristmasFunDecor.elfSpot(r.blocks(), r.box(), d, 0), "the same after a restart");
                assertNotEquals(today, ChristmasFunDecor.elfSpot(r.blocks(), r.box(), d + 1, 0),
                        r.name() + ": never the same two days running");
                assertNotEquals(today, ChristmasFunDecor.elfSpot(r.blocks(), r.box(), d, 1), "an admin's move moves it");
                month.add(today);
            }
            assertEquals(ChristmasFunDecor.elfSpots(r.blocks(), r.box()).size(), month.size(),
                    r.name() + ": every place has its turn in December");
        }
        long today = LocalDate.of(2026, 12, 22).toEpochDay();
        Set<String> rooms = new HashSet<>();
        for (int i = 0; i < 11; i++) {
            Place p = ChristmasFunDecor.elfSpot(HIGH.blocks(), HIGH.box(), today + i, 0);
            rooms.add(p.z() < ClubhousePlanner.MAIN_Z ? "main" : p.x() < 16 ? "arcade" : "party");
        }
        assertEquals(Set.of("main", "arcade", "party"), rooms, "from today to New Year's Day it is in all three rooms");
    }

    // ---- the reindeer ------------------------------------------------------------------------------------------------

    @Test
    void eightReindeerEachInAFairPlaceOfItsOwnInEveryRoom() {
        for (Room r : ROOMS) {
            List<Place> places = ChristmasFunDecor.deerPlaces(r.blocks(), r.box());
            assertEquals(ChristmasFun.REINDEER, places.size());
            for (int n = 0; n < places.size(); n++) {
                Place p = places.get(n);
                assertNotNull(p, r.name() + ": a place for " + ChristmasFun.NAMES.get(n));
                fair(r, p, ChristmasFunDecor.DEER_HEIGHT, ChristmasFun.NAMES.get(n));
                for (int m = 0; m < n; m++) {
                    assertTrue(Math.hypot(p.x() - places.get(m).x(), p.z() - places.get(m).z()) >= 2,
                            r.name() + ": " + ChristmasFun.NAMES.get(n) + " apart from " + ChristmasFun.NAMES.get(m));
                }
                for (Place e : ChristmasFunDecor.elfSpots(r.blocks(), r.box())) {
                    assertTrue(Math.hypot(p.x() - e.x(), p.z() - e.z()) >= 1.0, r.name() + ": "
                            + ChristmasFun.NAMES.get(n) + " is not where the Elf hides " + e.name());
                }
            }
        }
        List<Place> whole = ChristmasFunDecor.deerPlaces(HIGH.blocks(), HIGH.box());
        assertEquals(ChristmasFunDecor.DEER_PLACES, whole, "the Clubhouse as it ships: each in its own place");
        assertEquals(4, whole.stream().filter(p -> p.z() < ClubhousePlanner.MAIN_Z).count(), "four in the main room");
        assertEquals(2, whole.stream().filter(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() < 16).count(),
                "two in the Arcade Room");
        assertEquals(2, whole.stream().filter(p -> p.z() >= ClubhousePlanner.MAIN_Z && p.x() >= 16).count(),
                "two in the Party Room");
    }

    @Test
    void eachReindeerLooksItsOwnWayAndOneHasARedNose() {
        List<ClubhousePlanner.Prop> props = ChristmasFunDecor.deer(HIGH.blocks(), HIGH.box());
        Set<String> keys = new HashSet<>();
        Set<String> looks = new HashSet<>();
        int red = 0;
        int taps = 0;
        for (ClubhousePlanner.Prop p : props) {
            assertTrue(p.key().startsWith(ChristmasDecor.PREFIX), "keyed as Christmas's: " + p.key());
            assertTrue(keys.add(p.key()), "one display a key: " + p.key());
            int n = ChristmasFunDecor.deerOf(p.key());
            assertTrue(n >= 0 && n < 8, p.key());
            if (p.key().endsWith(".nose")) {
                boolean rudolph = p.what().equals("RED_CONCRETE");
                assertEquals(n == ChristmasFun.RUDOLPH, rudolph, "only Rudolph's nose is red");
                assertEquals(rudolph, ClubDecor.lit(p.look()), "and it glows");
                red += rudolph ? 1 : 0;
            }
            if (p.key().endsWith(".body")) {
                String collar = props.stream().filter(c -> c.key().equals(ChristmasFunDecor.DEER + n + ".collar"))
                        .findFirst().orElseThrow().what();
                assertTrue(looks.add(p.what() + "+" + collar + "+" + p.sx()), "its own coat and collar: " + n);
            }
            if ("tap".equals(p.look())) {
                taps++;
                assertTrue(p.sx() >= 0.8f && p.sy() >= 1.0f, "a tap target a small player can hit");
            } else {
                assertTrue(p.block(), "a block display: " + p.key());
                assertNotNull(org.bukkit.Material.matchMaterial(p.what()), "a real block: " + p.what());
                Place at = ChristmasFunDecor.DEER_PLACES.get(n);
                double dx = p.x() - HIGH.box().minX() - at.x();
                double dz = p.z() - HIGH.box().minZ() - at.z();
                assertTrue(Math.hypot(dx, dz) < 0.6, "a small figure, all of it by its place: " + p.key());
                assertTrue(p.y() - HIGH.box().minY() - at.y() + p.sy() <= ChristmasFunDecor.DEER_HEIGHT + 0.2,
                        "no taller than its tap target: " + p.key());
            }
        }
        assertEquals(1, red, "one red nose");
        assertEquals(8, taps);
        assertEquals(8, looks.size());
        assertEquals(8 * 15, props.size(), "fourteen blocks and a tap target each");
        assertEquals(3, ChristmasFunDecor.deerOf("xmas.deer.3.tap"));
        assertEquals(-1, ChristmasFunDecor.deerOf("xmas.deer.9.tap"));
        assertEquals(-1, ChristmasFunDecor.deerOf("xmas.present.x.tap"));
        assertEquals(-1, ChristmasFunDecor.deerOf("xmas.deer.x.tap"));
        assertEquals(-1, ChristmasFunDecor.deerOf(null));
        assertNull(ChristmasDecor.presentOf("xmas.deer.3.tap"), "never taken for a present");
        for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(HIGH.box(), ClubhousePlanner.Rooms.BOTH)) {
            assertEquals(-1, ChristmasFunDecor.deerOf(p.key()));
            assertFalse(ChristmasFunDecor.isPlate(p.key()));
        }
    }

    // ---- Santa's plate -----------------------------------------------------------------------------------------------

    @Test
    void thePlateIsOnTheLittleTableByTheFireInEveryRoom() {
        for (Room r : ROOMS) {
            Place at = ChristmasFunDecor.plate(r.blocks(), r.box());
            assertNotNull(at, r.name() + ": the table in front of the fire");
            fair(r, at, 0.6, "the plate");
            assertTrue(Math.abs(at.z() - ChristmasDecor.MANTEL_Z) < 1 && at.x() - ChristmasDecor.MANTEL_X < 2.5,
                    "by the fireplace, under the stockings' mantel");
            for (Place e : ChristmasFunDecor.elfSpots(r.blocks(), r.box())) {
                assertTrue(Math.hypot(at.x() - e.x(), at.z() - e.z()) >= 2, "the Elf never hides on the plate");
            }
            for (Place d : ChristmasFunDecor.deerPlaces(r.blocks(), r.box())) {
                assertTrue(Math.hypot(at.x() - d.x(), at.z() - d.z()) >= 2, "nor a reindeer");
            }
        }
    }

    @Test
    void thePlateShowsWhatWasLeftAndCrumbsOnChristmasMorning() {
        Box box = HIGH.box();
        Map<UUID, Long> none = Map.of();
        List<ClubhousePlanner.Prop> empty = ChristmasFunDecor.plate(HIGH.blocks(), box, false, none);
        Set<String> keys = new HashSet<>();
        empty.forEach(p -> keys.add(p.key()));
        assertEquals(Set.of("xmas.plate.dish.0", "xmas.plate.dish.1", "xmas.plate.glass", "xmas.plate.milk",
                "xmas.plate.tap"), keys, "an empty plate and a glass of milk: decoration");
        assertEquals(keys, keysOf(ChristmasFunDecor.plate(HIGH.blocks(), box, true, none)),
                "nobody left anything: on Christmas morning it is as it was");

        Map<UUID, Long> treats = new LinkedHashMap<>();
        UUID lilah = UUID.nameUUIDFromBytes("Lilah".getBytes());
        UUID dad = UUID.nameUUIDFromBytes("Dad".getBytes());
        treats.put(lilah, (long) ChristmasFun.COOKIE);
        treats.put(dad, (long) ChristmasFun.MILK);
        List<ClubhousePlanner.Prop> eve = ChristmasFunDecor.plate(HIGH.blocks(), box, false, treats);
        ClubhousePlanner.Prop hers = eve.stream().filter(p -> p.key().equals(ChristmasFunDecor.TREAT + lilah))
                .findFirst().orElseThrow();
        ClubhousePlanner.Prop his = eve.stream().filter(p -> p.key().equals(ChristmasFunDecor.TREAT + dad))
                .findFirst().orElseThrow();
        assertEquals("COOKIE", hers.what());
        assertEquals("MILK_BUCKET", his.what());
        assertFalse(hers.block(), "the treat itself, lying on the plate");
        assertEquals("flat", hers.look());
        Place at = ChristmasFunDecor.PLATE_AT;
        for (ClubhousePlanner.Prop t : List.of(hers, his)) {
            assertTrue(Math.hypot(t.x() - box.minX() - at.x(), t.z() - box.minZ() - at.z()) <= 0.25, "on the plate");
        }
        assertTrue(Math.hypot(hers.x() - his.x(), hers.z() - his.z()) > 0.2, "side by side");
        double[] top = ChristmasFunDecor.treatTop(HIGH.blocks(), box, treats, lilah);
        assertNotNull(top, "her own sparkle");
        assertEquals(hers.x(), top[0], 1e-9);
        assertEquals(hers.z(), top[2], 1e-9);
        assertNull(ChristmasFunDecor.treatTop(HIGH.blocks(), box, treats, UUID.randomUUID()), "none for one who left nothing");
        for (ClubhousePlanner.Prop p : eve) {
            assertTrue(eve.stream().filter(q -> q.key().equals(p.key())).count() == 1, "one display a key");
            assertTrue(ChristmasFunDecor.isPlate(p.key()));
        }

        Set<String> morning = keysOf(ChristmasFunDecor.plate(HIGH.blocks(), box, true, treats));
        assertFalse(morning.contains("xmas.plate.milk"), "the glass is empty");
        assertTrue(morning.contains("xmas.plate.glass"));
        assertTrue(morning.stream().filter(k -> k.startsWith("xmas.plate.crumb.")).count() >= 4, "crumbs");
        assertFalse(morning.stream().anyMatch(k -> k.startsWith(ChristmasFunDecor.TREAT)), "Santa ate them");
        assertTrue(morning.contains("xmas.plate.tap"), "tap it for the thank-you");

        Map<UUID, Long> many = new LinkedHashMap<>();
        for (int i = 0; i < 16; i++) {
            many.put(UUID.nameUUIDFromBytes(("p" + i).getBytes()), (long) ChristmasFun.COOKIE);
        }
        assertEquals(ChristmasFunDecor.MAX_TREATS, ChristmasFunDecor.plate(HIGH.blocks(), box, false, many).stream()
                .filter(p -> p.key().startsWith(ChristmasFunDecor.TREAT)).count(), "a full plate holds eight");
        assertEquals(List.of(), ChristmasFunDecor.plate(Map.of(), box, false, treats), "no table: no plate");
    }

    private static Set<String> keysOf(List<ClubhousePlanner.Prop> props) {
        Set<String> out = new HashSet<>();
        props.forEach(p -> out.add(p.key()));
        return out;
    }

    // ---- a place that isn't there ------------------------------------------------------------------------------------

    @Test
    void aPlaceInABlockOrInTheAirIsNoPlace() {
        Box box = HIGH.box();
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the wall", 0.5, 1, 5.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in a pillar", 8.5, 1, 5.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the air", 16.5, 5, 16.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the bar", 4.5, 1, 6.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("outside", 40.5, 1, 6.5, 0), 1));
        assertTrue(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("the floor", 9.5, 1, 12.5, 0), 1));
        assertEquals(List.of(), ChristmasFunDecor.elfSpots(Map.of(), box), "no room: nowhere");
        assertNull(ChristmasFunDecor.elfSpot(Map.of(), box, 20810, 0));
    }
}
