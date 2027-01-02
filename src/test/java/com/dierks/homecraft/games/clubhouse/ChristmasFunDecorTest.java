package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import com.dierks.homecraft.games.chance.mobraces.RaceTrack;
import com.dierks.homecraft.games.clubhouse.ChristmasFunDecor.Place;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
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
 * reach of somewhere a player can stand. Every place on the lists, the reindeer's spares too, keeps a clear gap from
 * everything else in the Clubhouse that answers a tap, so a tap meant for a figure is never another thing's (0.66.0
 * shipped Cupid inside the Hide and Seek start post, whose bigger tap box took every tap). The plan is untouched; every
 * piece is a display keyed as Christmas's.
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
            Room.of("dome", S.domeBox(), ClubhousePlanner.Rooms.BOTH),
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
            taken.add(new double[]{s.x(), s.z(), s.y()});
        }
        for (ClubhouseSite.Spot s : r.site().podium()) {
            taken.add(new double[]{s.x(), s.z(), s.y()});
        }
        for (ClubhousePlanner.Seat s : ClubhousePlanner.seats(box)) {
            taken.add(new double[]{s.x(), s.z(), s.y()});
        }
        for (RegularSpots.Spot s : RegularSpots.of(r.site(), r.rooms())) {
            taken.add(new double[]{s.x(), s.z(), s.y()});
        }
        if (r.rooms().arcade()) {
            for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(box)) {
                taken.add(new double[]{c.x(), c.z(), c.y()});
            }
        }
        for (double[] t : taken) {
            assertTrue(Math.hypot(t[0] - x, t[1] - z) >= 0.95 || Math.abs(t[2] - y) > 3, where + " is on a seat, an arrival spot, a cabinet or a"
                    + " regular's place at " + (t[0] - box.minX()) + ", " + (t[1] - box.minZ()));
        }
        // on no colour path, in no archway
        for (int dy = -1; dy <= 0; dy++) {
            String b = r.blocks().get(RegularSpots.key((int) Math.floor(x), (int) Math.floor(y + 1e-6) + dy,
                    (int) Math.floor(z)));
            assertFalse(ClubhousePlanner.PATH_ARCADE.equals(b) || ClubhousePlanner.PATH_TROPHY.equals(b)
                    || ClubhousePlanner.RUNNER.equals(b), where + " is on a walkway: " + b);
        }
        assertFalse(ClubhousePlanner.arch(box, true).contains(x, y + 0.3, z)
                || ClubhousePlanner.arch(box, false).contains(x, y + 0.3, z),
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
        ChristmasDecor.Where at = ChristmasDecor.Where.of(box);
        double tree = Math.hypot(p.x() - at.treeX(), p.z() - at.treeZ());
        assertTrue(tree > ChristmasDecor.TIERS[0][0] * Math.sqrt(2) / 2 + 0.3 || p.y() < at.treeY() - 1, where
                + " is in the tree");
        // within reach of somewhere a player stands
        WalkGrid grid = WalkGrid.of(r.site().plan());
        RegularWays ways = RegularWays.of(r.site(), r.rooms());
        List<WalkGrid.Cell> walked = new ArrayList<>(grid.cellsOf(grid.floor(ways.door())));
        walked.addAll(galleries(r, grid));
        boolean reach = false;
        for (WalkGrid.Cell c : walked) {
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

    /** The tall house's galleries, up the stairs a visitor walks (no regular does: his grid is the floor's alone). */
    private static List<WalkGrid.Cell> galleries(Room r, WalkGrid grid) {
        if (!ClubhousePlanner.high(r.box())) {
            return List.of();
        }
        ClubhouseSite.Spot up = ClubhousePlanner.parlorReturn(r.box());
        WalkGrid.Cell c = grid.at(up.x(), up.y(), up.z());
        assertNotNull(c, "the library's floor");
        return grid.cellsOf(grid.floor(c));
    }

    // ---- what else answers a tap ------------------------------------------------------------------------------------

    /**
     * A tap target's box as the client picks it: its middle on the floor, its bottom, how wide and how high.
     */
    private record Tap(String name, double x, double y, double z, double w, double h) {

        /** The widest gap between the two boxes along any axis (under 0: one is in the other). */
        double gap(Tap o) {
            double gx = Math.abs(x - o.x) - (w + o.w) / 2;
            double gz = Math.abs(z - o.z) - (w + o.w) / 2;
            double gy = Math.max(y - (o.y + o.h), o.y - (y + h));
            return Math.max(gx, Math.max(gz, gy));
        }
    }

    /** The clear gap (blocks) a figure's tap box keeps from every other tap box, every way round. */
    private static final double CLEAR = 0.4;

    private static Tap elfTap(Box box, Place p) {
        return new Tap("the Elf " + p.name(), box.minX() + p.x(), box.minY() + p.y() - ClubElf.TAP_DOWN,
                box.minZ() + p.z(), ClubElf.TAP_W, ClubElf.TAP_H);
    }

    private static Tap deerTap(Box box, Place p) {
        return new Tap("a reindeer " + p.name(), box.minX() + p.x(), box.minY() + p.y() - ChristmasFunDecor.TAP_DOWN,
                box.minZ() + p.z(), ChristmasFunDecor.DEER_TAP_W, ChristmasFunDecor.DEER_TAP_H);
    }

    private static Tap tapOf(ClubhousePlanner.Prop p) {
        return new Tap(p.key(), p.x(), p.y(), p.z(), p.sx(), p.sy());
    }

    /**
     * Every other thing in {@code r} that answers a tap with a box of its own, as the Clubhouse makes them:
     * <ul>
     *   <li>the Hide and Seek start post on the party floor ({@code HideAndSeek.makePost}: 1 wide, 2 high, while the
     *   Party Room is built);</li>
     *   <li>the Arcade Room's cabinets, The Floor Is Lava's among them ({@code SideRooms.cabinet}: 1 wide, 2 high), and
     *   its race table ({@code RaceShow.draw}: three boxes side by side over the whole table);</li>
     *   <li>the Feast Pot ({@code ClubDecor.potTap});</li>
     *   <li>Santa, at each place he stops (a mannequin a player's size);</li>
     *   <li>the presents under the tree (with every stocking's player: sixteen);</li>
     *   <li>in the great house, the pink bottles and the cakes on the toadstool tables and the mice's ways down
     *   ({@code MouseHoles}; 0.75.0 nearly shipped a reindeer in front of the bottle by the fire);</li>
     *   <li>the secret room's door ({@code SideRooms.door}, {@code tinyDoor}) and the Parlor's secret book
     *   ({@code SideRooms.secretBook}).</li>
     * </ul>
     * The upstairs rooms' machines, boards and doors are a floor up ({@link #everyPlaceIsDownstairs}).
     */
    private static List<Tap> others(Room r) {
        Box box = r.box();
        List<Tap> out = new ArrayList<>();
        if (r.rooms().trophy() && ClubhousePlanner.grown(box)) {
            ClubhousePlanner.Place3 post = HideSpots.post(box);
            out.add(new Tap("the Hide and Seek start post", post.x(), post.y(), post.z(), 1.0, 2.0));
        }
        if (r.rooms().arcade()) {
            for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(box)) {
                out.add(new Tap("a cabinet", c.x(), c.y(), c.z(), 1.0, 2.0));
            }
            RaceTable.Frame f = ClubhousePlanner.arcadeTable(box);
            double wide = RaceTrack.DEPTH + 2 * RaceShow.TAP_PAST;
            for (double u : new double[]{RaceTrack.DEPTH / 2.0, RaceTrack.LENGTH / 2.0,
                    RaceTrack.LENGTH - RaceTrack.DEPTH / 2.0}) {
                out.add(new Tap("the race table", f.x(u, RaceTrack.DEPTH / 2.0), f.top() - 1 - RaceShow.TAP_PAST,
                        f.z(u, RaceTrack.DEPTH / 2.0), wide, 1 + RaceShow.TAP_UP + 2 * RaceShow.TAP_PAST));
            }
        }
        for (ClubhousePlanner.Prop d : ClubhousePlanner.decor(box, r.rooms())) {
            if (d.key().equals("feast.pot")) {
                out.add(new Tap("the Feast Pot", d.x(), d.y() - 0.05, d.z(), Math.max(0.9f, d.sx() + 0.2f),
                        Math.max(0.9f, d.sy() + 0.3f)));
            } else if ("tap".equals(d.look())) {
                out.add(tapOf(d));
            }
        }
        if (r.rooms().trophy() && ClubhousePlanner.high(box)) { // 0.75.0: the small ones' bottle and cake, and their ways down
            for (ClubhousePlanner.Prop d : MouseHoles.tables(box, MouseHoles.TABLES)) {
                if ("tap".equals(d.look())) {
                    out.add(tapOf(d));
                }
            }
            for (MouseHoles.Gate g : MouseHoles.GATES) {
                for (int[] c : List.of(g.at(), g.back())) {
                    out.add(new Tap("a mouse's way down", box.minX() + c[0] + 0.5, box.minY() + c[1], box.minZ() + c[2] + 0.5, 0.9, 0.9));
                }
            }
        }
        for (int[] s : ClubSanta.stops(box)) {
            out.add(new Tap("Santa", box.minX() + s[0] + 0.5, box.minY() + 1, box.minZ() + s[1] + 0.5, 0.6, 1.8));
        }
        List<ChristmasDecor.Named> all = players(16);
        Set<UUID> ids = new HashSet<>();
        all.forEach(n -> ids.add(n.id()));
        for (ClubhousePlanner.Prop d : ChristmasDecor.props(box, true, all, all, ids)) {
            if ("tap".equals(d.look())) {
                out.add(tapOf(d));
            }
        }
        if (r.rooms().secret()) {
            ClubhousePlanner.Place3 door = ClubhousePlanner.secretDoor(box);
            boolean tiny = ClubhousePlanner.tinySecretDoor(box);
            out.add(new Tap("the secret room's door", Math.floor(door.x()) + 0.5, door.y(), Math.floor(door.z()) + 0.5,
                    tiny ? 0.8 : 1.0, tiny ? 1.1 : 2.0));
        }
        if (r.rooms().parlor()) {
            ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(box);
            out.add(new Tap("the Parlor's secret book", Math.floor(book.x()) + 0.5, Math.floor(book.y()) - 0.01,
                    Math.floor(book.z()) + 0.5, 1.04, 1.02));
        }
        return out;
    }

    /**
     * What a figure is never in, though it may be right beside it (the Elf hides behind the bar, under its bottles, and
     * on the bar, by a regular's stool): what answers a tap as a block or hangs on a wall (the jukebox, the back bar's
     * shelves with the drinks, the shrink-bottle stand, the trophy case's and the feast table's frames; each its whole
     * block), every seat's cushion (26.3), each NPC regular's place, and the ball pit's inside.
     */
    private static List<Tap> solid(Room r) {
        Box box = r.box();
        List<Tap> out = new ArrayList<>();
        List<int[]> cells = new ArrayList<>(ClubhousePlanner.barShelves(box));
        cells.add(ClubhousePlanner.jukebox(box));
        cells.addAll(ClubhousePlanner.trophyFrames(box));
        cells.addAll(ClubhousePlanner.feastCells(box));
        if (r.rooms().trophy() && ClubhousePlanner.grown(box)) {
            cells.add(ClubhousePlanner.stand(box));
        }
        for (int[] c : cells) {
            out.add(new Tap("a tapped block at " + (c[0] - box.minX()) + ", " + (c[1] - box.minY()) + ", "
                    + (c[2] - box.minZ()), c[0] + 0.5, c[1], c[2] + 0.5, 1, 1));
        }
        List<ClubhousePlanner.Seat> seats = new ArrayList<>(ClubhousePlanner.seats(box));
        if (r.rooms().arcade()) {
            seats.addAll(ClubhousePlanner.arcadeSeats(box));
        }
        if (r.rooms().trophy()) {
            seats.addAll(ClubhousePlanner.trophySeats(box));
        }
        for (ClubhousePlanner.Seat seat : seats) { // on 26.3 each has a cushion, an entity a tap sits on
            out.add(new Tap("a seat's cushion at " + (seat.x() - box.minX()) + ", " + (seat.z() - box.minZ()), seat.x(),
                    seat.y(), seat.z(), ClubhousePlanner.CUSHION_WIDTH, 0.3));
        }
        for (RegularSpots.Spot s : RegularSpots.of(r.site(), r.rooms())) { // a mannequin a player's size
            out.add(new Tap("an NPC regular's place at " + (s.x() - box.minX()) + ", " + (s.z() - box.minZ()), s.x(),
                    s.y(), s.z(), 0.6, 1.8));
        }
        if (r.rooms().arcade() && ClubhousePlanner.grown(box)) {
            Box pit = ClubhousePlanner.ballPitInside(box);
            // the pit is square: one box as wide as it is
            assertEquals(pit.sizeX(), pit.sizeZ(), "the ball pit is square");
            out.add(new Tap("the ball pit", (pit.minX() + pit.maxX() + 1) / 2.0, pit.minY(),
                    (pit.minZ() + pit.maxZ() + 1) / 2.0, pit.sizeX(), pit.sizeY()));
        }
        return out;
    }

    /** {@code places} as they are on a list, each once (a spare may be the reindeer's own place again). */
    private static List<Place> distinct(List<Place> a, List<Place> b) {
        List<Place> out = new ArrayList<>(a);
        for (Place p : b) {
            if (!out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    @Test
    void everyPlaceOnTheListsKeepsClearOfEverythingElseThatAnswersATap() {
        for (Room r : ROOMS) {
            Box box = r.box();
            List<Place> deer = distinct(ChristmasFunDecor.deerOwn(box), ChristmasFunDecor.deerSpare(box));
            assertEquals(12, deer.size(), "eight places and the four spares that are another place");
            List<Tap> figures = new ArrayList<>();
            List<Tap> elves = new ArrayList<>();
            List<Tap> reindeer = new ArrayList<>();
            for (Place p : ChristmasFunDecor.elfSpots(r.blocks(), box)) {
                elves.add(elfTap(box, p));
            }
            for (Place p : deer) { // every one the room has, whether or not a reindeer stands there today
                if (ChristmasFunDecor.usable(r.blocks(), box, p, ChristmasFunDecor.DEER_HEIGHT)) {
                    reindeer.add(deerTap(box, p));
                }
            }
            figures.addAll(elves);
            figures.addAll(reindeer);
            List<Tap> others = others(r);
            for (ClubhousePlanner.Prop p : ChristmasFunDecor.plate(r.blocks(), box, false, Map.of())) {
                if ("tap".equals(p.look())) {
                    others.add(tapOf(p));
                }
            }
            assertTrue(others.stream().anyMatch(t -> t.name().equals("xmas.plate.tap")), r.name() + ": the plate");
            for (Tap f : figures) {
                for (Tap t : others) {
                    assertTrue(f.gap(t) >= CLEAR, r.name() + ": " + f.name() + " is too near " + t.name()
                            + ", which would take its tap (a gap of " + f.gap(t) + ")");
                }
                for (Tap t : solid(r)) {
                    assertTrue(f.gap(t) > 1e-6, r.name() + ": " + f.name() + " is in " + t.name());
                }
            }
            for (Tap d : reindeer) {
                for (Tap e : elves) {
                    assertTrue(d.gap(e) >= CLEAR, r.name() + ": " + d.name() + " is too near " + e.name());
                }
                for (Tap o : reindeer) {
                    assertTrue(o == d || d.gap(o) >= CLEAR, r.name() + ": " + d.name() + " is too near " + o.name());
                }
            }
        }
        // the Clubhouse as it ships has every place on the lists, so every one was looked at above
        for (Place p : distinct(ChristmasFunDecor.deerOwn(HIGH.box()), ChristmasFunDecor.deerSpare(HIGH.box()))) {
            assertTrue(ChristmasFunDecor.usable(HIGH.blocks(), HIGH.box(), p, ChristmasFunDecor.DEER_HEIGHT), p.name());
        }
        // and the list of what else answers a tap is the whole one there
        List<Tap> shipped = others(HIGH);
        for (String kind : List.of("the Hide and Seek start post", "a cabinet", "the race table", "the Feast Pot",
                "Santa", "the secret room's door", "the Parlor's secret book", "tiny.0.bottle", "tiny.2.cake", "a mouse's way down")) {
            assertTrue(shipped.stream().anyMatch(t -> t.name().equals(kind)), "looked at: " + kind);
        }
        assertEquals(ClubhousePlanner.cabinets(HIGH.box()).size(),
                shipped.stream().filter(t -> t.name().equals("a cabinet")).count());
        assertEquals(16, shipped.stream().filter(t -> t.name().startsWith("xmas.present.")).count(), "the presents");
    }

    @Test
    void theTestSeesAReindeerInsideTheHideAndSeekPost() {
        // where 0.66.0 first put Cupid: the post's own block. The old checks all passed there; this one must not.
        Place first = new Place("in the Party Room, by the trampoline", 24.5, 1, 39.5, 90);
        assertTrue(ChristmasFunDecor.usable(HIGH.blocks(), HIGH.box(), first, ChristmasFunDecor.DEER_HEIGHT),
                "a free floor block, as far as the plan knows");
        Tap post = others(HIGH).stream().filter(t -> t.name().equals("the Hide and Seek start post")).findFirst()
                .orElseThrow();
        assertTrue(deerTap(HIGH.box(), first).gap(post) < 0, "wholly inside the post's box: never tapped");
        Place now = ChristmasFunDecor.deerOwn(HIGH.box()).get(6);
        assertEquals("Cupid", ChristmasFun.NAMES.get(6));
        assertTrue(deerTap(HIGH.box(), now).gap(post) >= 2, "Cupid stands well clear of it now");
        for (Room r : ROOMS) {
            if (r.rooms().trophy() && ClubhousePlanner.grown(r.box())) {
                assertEquals(ChristmasFunDecor.deerOwn(r.box()).get(6), ChristmasFunDecor.deerPlaces(r.blocks(), r.box()).get(6), r.name());
            }
        }
    }

    @Test
    void everyPlaceIsDownstairs() {
        // the Parlor's machines, boards, ticket booth and way out, and the secret room's, are on the floor above
        for (Room r : ROOMS) {
            Box box = r.box();
            for (Place p : distinct(distinct(ChristmasFunDecor.elves(box), ChristmasFunDecor.deerOwn(box)),
                    ChristmasFunDecor.deerSpare(box))) {
                assertTrue(p.y() + 1.2 < ClubhousePlanner.upFloor(box) - 1, p.name() + " is under the upstairs' floor");
                assertFalse(r.rooms().parlor() && ClubhousePlanner.parlorInside(box).contains(box.minX() + p.x(),
                        box.minY() + p.y(), box.minZ() + p.z()), p.name() + " is not in the Parlor");
            }
        }
    }

    // ---- the plan --------------------------------------------------------------------------------------------------

    @Test
    void thePlanIsUntouched() {
        assertEquals(22, ClubhousePlanner.ALGO, "plan 22: the low table for the little football field in the high Parlor, nothing else; 21: the trophy hall opened up, no other room; before it: plan 20 (the great house), and no more: the little events are displays, never blocks");
    }

    // ---- the Elf -----------------------------------------------------------------------------------------------------

    @Test
    void theWholeRoomHasEveryHidingPlaceAndSmallerRoomsTheirShare() {
        assertEquals(ChristmasFunDecor.TALL_ELF_SPOTS, ChristmasFunDecor.elfSpots(HIGH.blocks(), HIGH.box()),
                "the Clubhouse as it ships has them all");
        assertTrue(ChristmasFunDecor.ELF_SPOTS.size() >= 16, "a good list");
        assertEquals(ChristmasFunDecor.ELF_SPOTS.size(), ChristmasFunDecor.TALL_ELF_SPOTS.size(), "as many in either house");
        for (List<Place> list : List.of(ChristmasFunDecor.ELF_SPOTS, ChristmasFunDecor.TALL_ELF_SPOTS)) {
            Set<String> names = new HashSet<>();
            for (Place p : list) {
                assertTrue(names.add(p.name()), "each place its own name: " + p.name());
            }
        }
        for (int n = 0; n < ChristmasFunDecor.ELF_SPOTS.size(); n++) { // the day picks by number: the same room either way
            Place low = ChristmasFunDecor.ELF_SPOTS.get(n);
            Place tall = ChristmasFunDecor.TALL_ELF_SPOTS.get(n);
            assertEquals(low.z() < ClubhousePlanner.MAIN_Z, tall.z() < ClubhousePlanner.MAIN_Z, "number " + n);
            assertEquals(low.x() < 16 || low.z() < ClubhousePlanner.MAIN_Z, tall.x() < 16
                    || tall.z() < ClubhousePlanner.MAIN_Z, "number " + n);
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
        assertEquals(ChristmasFunDecor.TALL_DEER_PLACES, whole, "the Clubhouse as it ships: each in its own place");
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
                Place at = ChristmasFunDecor.TALL_DEER_PLACES.get(n);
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
        assertEquals(8 * 17, props.size(), "sixteen blocks and a tap target each");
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

    /** Whether a tree tier's leaves are at (x, y, z), offsets from the box's corner. */
    private static boolean leaves(double x, double y, double z) {
        ChristmasDecor.Where at = ChristmasDecor.Where.of(HIGH.box());
        double base = at.treeY() + RegularSpots.CARPET;
        double dx = x - at.treeX();
        double dz = z - at.treeZ();
        double r = Math.hypot(dx, dz);
        for (double[] t : ChristmasDecor.TIERS) {
            if (y >= base + t[1] && y <= base + t[1] + t[2] && r <= ChristmasDecor.surface(Math.atan2(dx, dz), t[0] / 2)) {
                return true;
            }
        }
        return false;
    }

    /** Whether someone with their eyes at (x, y, z) sees {@code nose}: nothing between, and the face turned to them. */
    private static boolean seesFace(Room r, double x, double y, double z, double[] nose, float yaw) {
        double dx = nose[0] - x;
        double dy = nose[1] - y;
        double dz = nose[2] - z;
        double flat = Math.hypot(dx, dz);
        double facing = (-Math.sin(Math.toRadians(yaw)) * -dx + Math.cos(Math.toRadians(yaw)) * -dz) / flat;
        if (facing < Math.cos(Math.toRadians(60))) {
            return false; // from the side or behind there is no face
        }
        int steps = (int) (flat / 0.05);
        for (int i = 0; i < steps - 3; i++) {
            double k = (double) i / steps;
            double px = x + dx * k;
            double py = y + dy * k;
            double pz = z + dz * k;
            String b = r.blocks().get(RegularSpots.key(r.box().minX() + (int) Math.floor(px),
                    r.box().minY() + (int) Math.floor(py), r.box().minZ() + (int) Math.floor(pz)));
            if (!WalkGrid.free(b) && !WalkGrid.carpet(b) || leaves(px, py, pz)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void rudolphHidesBehindTheTreeAndShowsHisFaceToWhoeverLooks() {
        Box box = HIGH.box();
        ClubhousePlanner.Prop nose = ChristmasFunDecor.deer(HIGH.blocks(), box).stream()
                .filter(p -> p.key().equals(ChristmasFunDecor.DEER + ChristmasFun.RUDOLPH + ".nose")).findFirst()
                .orElseThrow();
        Place at = ChristmasFunDecor.TALL_DEER_PLACES.get(ChristmasFun.RUDOLPH);
        double[] n = {nose.x() - box.minX(), nose.y() - box.minY() + nose.sy() / 2, nose.z() - box.minZ()};
        for (ClubhouseSite.Spot s : HIGH.site().spawns()) {
            assertFalse(seesFace(HIGH, s.x() - box.minX(), 2.62, s.z() - box.minZ(), n, at.yaw()),
                    "hidden: not in the open from where anyone arrives, " + s);
        }
        WalkGrid grid = WalkGrid.of(HIGH.site().plan());
        int near = 0;
        int hall = 0;
        List<WalkGrid.Cell> walked = new ArrayList<>(grid.cellsOf(grid.floor(RegularWays.of(HIGH.site(), HIGH.rooms())
                .door())));
        walked.addAll(galleries(HIGH, grid));
        for (WalkGrid.Cell c : walked) {
            double x = c.cx() - box.minX();
            double z = c.cz() - box.minZ();
            double y = c.h() - box.minY() + 1.62;
            if (c.seat() || z >= ClubhousePlanner.MAIN_Z || !seesFace(HIGH, x, y, z, n, at.yaw())) {
                continue;
            }
            if (Math.hypot(x - at.x(), z - at.z()) <= 6) {
                near++;
            } else {
                hall++;
            }
        }
        assertTrue(near >= 10, "whoever comes round the tree's west side meets his face: from " + near + " places");
        assertTrue(hall >= 8, "and it can be spotted from up the hall: from " + hall + " places");
    }

    @Test
    void theTwoInTheShadeAreBright() {
        for (ClubhousePlanner.Prop p : ChristmasFunDecor.deer(HIGH.blocks(), HIGH.box())) {
            int n = ChristmasFunDecor.deerOf(p.key());
            if (p.key().endsWith(".head") || p.key().endsWith(".body")) {
                boolean shade = n == ChristmasFun.RUDOLPH || ChristmasFun.NAMES.get(n).equals("Vixen");
                assertEquals(shade, ClubDecor.lit(p.look()), ChristmasFun.NAMES.get(n));
            }
        }
    }

    // ---- Santa's plate -----------------------------------------------------------------------------------------------

    @Test
    void thePlateIsOnTheLittleTableByTheFireInEveryRoom() {
        for (Room r : ROOMS) {
            Place at = ChristmasFunDecor.plate(r.blocks(), r.box());
            assertNotNull(at, r.name() + ": the table in front of the fire");
            fair(r, at, 0.6, "the plate");
            assertTrue(Math.abs(at.z() - ChristmasDecor.Where.of(r.box()).mantelZ()) < 1 && at.x() - ChristmasDecor.MANTEL_X < 2.5,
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
        Place at = ChristmasFunDecor.TALL_PLATE_AT;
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

    // ---- a saved room with something in a reindeer's way --------------------------------------------------------------

    /** {@code blocks} with a block standing in the cell {@code p}'s feet are in. */
    private static Map<Long, String> blocked(Map<Long, String> blocks, Box box, Place... places) {
        Map<Long, String> out = new HashMap<>(blocks);
        for (Place p : places) {
            out.put(RegularSpots.key(box.minX() + (int) Math.floor(p.x()), box.minY() + (int) Math.floor(p.y() + 1e-6),
                    box.minZ() + (int) Math.floor(p.z())), "minecraft:spruce_planks");
        }
        return out;
    }

    @Test
    void aReindeerWithNoPlaceLeftTakesASpareNobodyUses() {
        Box box = HIGH.box();
        List<Place> whole = ChristmasFunDecor.deerPlaces(HIGH.blocks(), box);
        // the first four have no spare of their own (it is the same spot): an owner's saved room with a block there
        for (int n = 0; n < 4; n++) {
            Place own = ChristmasFunDecor.TALL_DEER_PLACES.get(n);
            assertEquals(own, ChristmasFunDecor.TALL_DEER_SPARE.get(n), "no other spare: " + ChristmasFun.NAMES.get(n));
            Map<Long, String> saved = blocked(HIGH.blocks(), box, own);
            assertFalse(ChristmasFunDecor.usable(saved, box, own, ChristmasFunDecor.DEER_HEIGHT));
            List<Place> places = ChristmasFunDecor.deerPlaces(saved, box);
            assertEquals(ChristmasFunDecor.TALL_DEER_SPARE.get(4), places.get(n),
                    ChristmasFun.NAMES.get(n) + " takes the first spare no other reindeer uses");
            for (int m = 0; m < places.size(); m++) {
                assertNotNull(places.get(m), "all eight stand: " + ChristmasFun.NAMES.get(m));
                if (m != n) {
                    assertEquals(whole.get(m), places.get(m), "the others stay where they were");
                }
            }
            assertEquals(8, new HashSet<>(places).size(), "each in a place of its own");
            assertEquals(8, ChristmasFunDecor.deer(saved, box).stream().filter(p -> "tap".equals(p.look())).count(),
                    "eight to tap: the hunt can be finished");
        }
        // two at once: each a spare of its own
        Map<Long, String> two = blocked(HIGH.blocks(), box, ChristmasFunDecor.TALL_DEER_PLACES.get(0),
                ChristmasFunDecor.TALL_DEER_PLACES.get(2));
        List<Place> places = ChristmasFunDecor.deerPlaces(two, box);
        assertEquals(ChristmasFunDecor.TALL_DEER_SPARE.get(4), places.get(0));
        assertEquals(ChristmasFunDecor.TALL_DEER_SPARE.get(5), places.get(2));
        assertEquals(8, new HashSet<>(places).size());
        // a spare another reindeer already stands in is never shared: with the side rooms gone, Vixen to Blitzen are
        // in the four spares, and a blocked Rudolph has nowhere
        Room main = ROOMS.get(ROOMS.size() - 1);
        Map<Long, String> none = blocked(main.blocks(), main.box(), ChristmasFunDecor.DEER_PLACES.get(0));
        List<Place> few = ChristmasFunDecor.deerPlaces(none, main.box());
        assertNull(few.get(0), "no spare left: nowhere");
        assertEquals(7, few.stream().filter(java.util.Objects::nonNull).count());
        assertEquals(7, new HashSet<>(few.subList(1, 8)).size());
        assertEquals(7, ChristmasFunDecor.deer(none, main.box()).stream().filter(p -> "tap".equals(p.look())).count());
    }

    // ---- a place that isn't there ------------------------------------------------------------------------------------

    @Test
    void aPlaceInABlockOrInTheAirIsNoPlace() {
        Box box = HIGH.box();
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the wall", 0.5, 1, 5.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in a pillar", 8.5, 1, 3.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the air", 16.5, 5, 16.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("in the bar", 4.5, 1, 6.5, 0), 1));
        assertFalse(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("outside", 40.5, 1, 6.5, 0), 1));
        assertTrue(ChristmasFunDecor.usable(HIGH.blocks(), box, new Place("the floor", 13.5, 1, 9.5, 0), 1));
        assertEquals(List.of(), ChristmasFunDecor.elfSpots(Map.of(), box), "no room: nowhere");
        assertNull(ChristmasFunDecor.elfSpot(Map.of(), box, 20810, 0));
    }
}
