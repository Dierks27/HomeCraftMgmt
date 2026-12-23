package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 19 (0.69.0; the owner: "that trophy room looks really rough still"): the trophy hall made over, in every size of
 * the room that has one: with its dome, under its low ceiling in the attic, and at the old height over the Party Room.
 */
class TrophyHallTest {

    /** At the corner the room's hashes are pinned at. */
    private static final Box CORNER = com.dierks.homecraft.games.gen.api.LegacyBoxes.clubhouse();
    private static final ClubhouseSettings S = new ClubhouseSettings(true, List.of(CORNER.minX(), CORNER.minY(),
            CORNER.minZ()), 30, true, true, true);
    private static final Box DOME = S.domeBox();
    /** The whole room with the dome, pinned. */
    static final String DOME_HASH = "3e337c0cfaca";

    private record Room(String name, ClubhouseSite site, Map<Long, String> b, TrophyHall.Form form) {
        static Room of(String name, Box box) {
            ClubhouseSite s = ClubhousePlanner.plan(box);
            return new Room(name, s, RegularSpots.blocks(s.plan()), TrophyHall.Form.of(box));
        }

        Box box() {
            return site.box();
        }

        /** The block in the hall's own numbers. */
        String at(int u, int h, int z) {
            return b.get(RegularSpots.key(box().minX() + form.x0() + u, box().minY() + form.floor() + h,
                    box().minZ() + z));
        }

        String under(ClubhousePlanner.Place3 p) {
            return b.get(RegularSpots.key((int) Math.floor(p.x()), (int) Math.ceil(p.y() - 1e-9) - 1,
                    (int) Math.floor(p.z())));
        }

        String in(double x, double y, double z) {
            return b.get(RegularSpots.key((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)));
        }
    }

    private static final List<Room> ROOMS = List.of(Room.of("dome", DOME), Room.of("low ceiling", S.highBox()),
            Room.of("old height", S.box()));

    private static String id(String s) {
        return s == null ? "minecraft:air" : ClubhousePlanner.id(s);
    }

    /** Air, or a lamp nobody sees. */
    private static boolean clear(String s) {
        return s == null || id(s).equals("minecraft:light");
    }

    /** The hall alone, its floor and all, from the attic's floor up to the box's top: a hash of its blocks. */
    private static String hall(Room r) {
        return hall(r, r.b());
    }

    private static String hall(Room r, Map<Long, String> b) {
        Box attic = ClubhousePlanner.regions(r.box(), ClubhousePlanner.Rooms.BOTH).get("secret.attic");
        List<BlockOp> ops = new ArrayList<>();
        List<String> palette = new ArrayList<>();
        for (int x = attic.minX(); x <= attic.maxX(); x++) {
            for (int y = attic.minY(); y <= attic.maxY(); y++) {
                for (int z = attic.minZ(); z <= attic.maxZ(); z++) {
                    String s = b.get(RegularSpots.key(x, y, z));
                    if (s != null) {
                        if (!palette.contains(s)) {
                            palette.add(s);
                        }
                        ops.add(new BlockOp(x, y, z, (short) palette.indexOf(s)));
                    }
                }
            }
        }
        return Plan.of("clubhouse", 19, 0L, attic, palette, ops, List.of(), List.of(), null, List.of("the hall"), 0).hash();
    }

    /**
     * The hall of now, with its dome and under its low ceiling. Changed on purpose (the owner, of plan 19's: "make the
     * door into the trophy room in the center of the room and take the podium and move that to the other side ... It
     * feels very tight"): the door in the east wall, the podium against the north one, the middle free, and no column
     * under the great arches (one hid 3rd's step from the door and left a block to skirt by).
     */
    static final String HALL_HASH = "70c7d173dd80";
    static final String LOW_CEILING_HASH = "a066a70e3bb1";
    /** Plan 19's own hall, taken from plan 19's own room: with its dome, and under its low ceiling. */
    static final String PLAN_19_HASH = "a4ff65a2ebfc";
    static final String PLAN_19_LOW_HASH = "48db996e7eba";

    /**
     * Plan 20 built the house round the hall; the hall opened up since is still all that changed: with plan 19's put
     * back it is plan 19's, block for block, and at the old height plan 18's
     * hall put back is plan 18's room but for the Parlor's closed ceiling: no other room changed there. The dome adds only itself.
     */
    @Test
    void onlyTheHallItselfChanged() {
        assertEquals(DOME_HASH, ROOMS.get(0).site().plan().hash(), "pinned: a change is a decision");
        assertEquals(21, ClubhousePlanner.ALGO);
        assertEquals(HALL_HASH, hall(ROOMS.get(0)), "the hall with its dome");
        assertEquals(LOW_CEILING_HASH, hall(ROOMS.get(1)), "the hall under its low ceiling");
        assertEquals(PLAN_19_HASH, hall(ROOMS.get(0), Plan19Hall.blocks(ROOMS.get(0).site().plan(), DOME)), "plan 19's");
        assertEquals(PLAN_19_LOW_HASH, hall(ROOMS.get(1), Plan19Hall.blocks(ROOMS.get(1).site().plan(), ROOMS.get(1)
                .box())), "and its low one");
        assertEquals(OldTrophyHall.LOW_HASH, OldTrophyHall.plan(ROOMS.get(2).site()).hash(), "the old height");
        Room r = ROOMS.get(0);
        assertEquals(39, DOME.sizeY());
        int over = 0;
        for (BlockOp op : r.site().plan().ops()) {
            assertTrue(DOME.contains(op.x(), op.y(), op.z()), "inside the claimed box: " + op);
            if (op.y() >= S.domeRows().minY()) {
                over++;
                int u = op.x() - DOME.minX() - r.form().x0();
                assertTrue(u >= 0 && u <= TrophyHall.LAST && op.z() >= DOME.minZ() + TrophyHall.Z0, "only over the"
                        + " attic: " + op);
            }
        }
        assertTrue(over > 400, "the dome is there: " + over);
        for (Room one : ROOMS) {
            for (String state : one.site().plan().palette()) {
                assertNotNull(Material.getMaterial(id(state).substring("minecraft:".length()).toUpperCase(Locale.ROOT)),
                        "a block of the 26.2 API: " + state);
            }
        }
    }

    /**
     * The hall mirrors about its middle line, but for 2nd's iron and 3rd's copper, the eight records' colours, and the
     * rows where the door is on one side and the bench across from it on the other.
     */
    @Test
    void bothSidesAreTheSame() {
        for (Room r : ROOMS) {
            for (int z = TrophyHall.Z0; z <= TrophyHall.Z1; z++) {
                for (int h = 1; h <= TrophyHall.DOME_TOP; h++) {
                    for (int u = 0; u < 8; u++) {
                        String w = id(r.at(u, h, z));
                        String e = id(r.at(15 - u, h, z));
                        boolean step = h == 1 && (u == 4 || u == 5) && (z == TrophyHall.STAGE_Z
                                || z == TrophyHall.STAGE_Z + 1);
                        boolean door = u <= 1 && z >= TrophyHall.DOOR_Z - 1 && z <= TrophyHall.DOOR_Z + 2;
                        boolean checked = w.endsWith("_carpet") && e.endsWith("_carpet");
                        if (!step && !checked && !door && !w.endsWith("_wall_banner")) {
                            assertEquals(w, e, r.name() + " " + u + "," + h + "," + z);
                        }
                    }
                }
            }
            assertEquals(r.box().minX() + r.form().x0() + 8.0, r.site().podium().get(0).x(), 1e-9);
            assertEquals(r.site().podium().get(0).x(), ClubhousePlanner.secretCentre(r.box()).x(), 1e-9,
                    "1st place, the star and their cup are on one line");
            double star = r.box().minZ() + TrophyHall.DOME_Z + 0.5;
            assertEquals(star, ClubhousePlanner.secretArrival(r.box()).z(), 1e-9, "and the door and the visitor on the"
                    + " line across it");
            assertEquals(star, ClubhousePlanner.secretExit(r.box()).z(), 1e-9);
        }
    }

    /** Everything with a place stands on something, with air round it: cups, heads, icons, the big cup, the seats. */
    @Test
    void everyCupAndHeadHasItsPlace() {
        for (Room r : ROOMS) {
            Box box = r.box();
            List<ClubhousePlanner.Place3> shelf = ClubhousePlanner.secretShelf(box);
            assertEquals(38, shelf.size(), r.name());
            for (ClubhousePlanner.Place3 p : shelf) {
                double t = Math.toRadians(p.yaw());
                for (double w : new double[]{-0.42, 0.42}) {
                    double x = p.x() - Math.cos(t) * w;
                    double z = p.z() - Math.sin(t) * w;
                    assertEquals(ClubhousePlanner.LEDGE_SLAB, r.in(x, p.y() - 0.5, z), r.name() + ": on its ledge " + p);
                    assertTrue(clear(r.in(x, p.y() + 0.5, z)), r.name() + ": air round the cup " + p);
                }
                for (double w : new double[]{-0.18, 0.18}) {
                    double x = p.x() - Math.cos(t) * (SideRooms.SECRET_ICON_SIDE + w);
                    double z = p.z() - Math.sin(t) * (SideRooms.SECRET_ICON_SIDE + w);
                    String icon = r.in(x, p.y() + 0.3, z);
                    assertTrue(clear(icon) || icon.equals(ClubhousePlanner.LEDGE_SLAB), r.name() + ": its icon beside it "
                            + p + ": " + icon); // the low ceiling's beams come out of a top slab: the icon hangs under it
                }
                // the plaque in front of the ledge
                assertTrue(clear(r.in(p.x() - Math.sin(t) * 0.6, p.y() - 0.42, p.z() + Math.cos(t) * 0.6)), "its plaque");
            }
            // the first few trophies stand together: the back wall from its middle, then the sides from the back
            // (six a row there now, for the two the door took: the first two either side of the middle)
            assertEquals(1, Math.abs(ClubhousePlanner.secretCentre(box).x() - shelf.get(0).x()), 1e-9, r.name());
            for (int n = 0; n < 12; n++) {
                assertEquals(180f, shelf.get(n).yaw(), "the back wall's twelve first " + n);
            }
            for (int n = 14; n < 25; n++) {
                assertTrue(shelf.get(n).z() <= shelf.get(n - 2).z(), "then from the back wall to the star " + n);
            }
            assertTrue(shelf.stream().allMatch(p -> p.z() > box.minZ() + TrophyHall.DOME_Z + 1), "all in its own half");
            assertEquals(38, new HashSet<>(shelf).size(), "each place once");
            assertEquals(11, ClubhousePlanner.pedestals(box).size());
            List<ClubhousePlanner.Pedestal> all = ClubhousePlanner.pedestals(box);
            for (int n = 0; n < all.size(); n++) {
                for (ClubhousePlanner.Place3 p : List.of(all.get(n).trophy(), all.get(n).head())) {
                    assertTrue(ClubhousePlanner.id(r.under(p)).matches(".*(pillar|gold|iron|copper).*"), r.under(p));
                    for (double up = 0.55; up < 1.8; up += 0.5) {
                        String s = r.in(p.x(), p.y() + up, p.z());
                        assertTrue(clear(s) || n >= 3 && up > 1 && s.contains("_wall_banner"), r.name() + ": over " + p
                                + " " + s);
                    }
                }
            }
            ClubhousePlanner.Place3 cup = ClubhousePlanner.secretCentre(box);
            for (double dx : new double[]{-0.5, 0.5}) {
                for (double dz : new double[]{-0.5, 0.5}) {
                    assertEquals(ClubhousePlanner.PEDESTAL, r.in(cup.x() + dx, cup.y() - 0.5, cup.z() + dz));
                    for (double up = 0.5; up < 2.6; up++) {
                        assertTrue(clear(r.in(cup.x() + dx, cup.y() + up, cup.z() + dz)), r.name() + ": the big cup");
                    }
                }
            }
            for (int n = 0; n < 3; n++) { // what stands for a whole step of the podium is in its middle, a head on its outside
                assertEquals(r.site().podium().get(n).x(), SideRooms.cupMiddle(n, all.get(n)).x(), 1e-9);
                assertTrue(n == 0 || Math.abs(all.get(n).head().x() - cup.x()) > Math.abs(all.get(n).trophy().x()
                        - cup.x()), "the outside " + n);
            }
            assertEquals(all.get(4).trophy(), SideRooms.cupMiddle(4, all.get(4)));
            for (int n : new int[]{3, 7}) { // in the corners a label has a block to either side: no wall cuts a name
                ClubhousePlanner.Place3 mid = SideRooms.cupMiddle(n, all.get(n));
                assertEquals((all.get(n).trophy().x() + all.get(n).head().x()) / 2, mid.x(), 1e-9);
                for (double dx : new double[]{-0.95, 0.95}) {
                    assertTrue(clear(r.in(mid.x() + dx, mid.y() + SideRooms.CUP_LABEL_UP, mid.z())), r.name() + " " + n);
                }
            }
            List<ClubhousePlanner.Seat> seats = ClubhousePlanner.secretSeats(box);
            assertEquals(6, seats.size(), "four across from the door, two beside it");
            for (ClubhousePlanner.Seat s : seats) {
                assertTrue(r.in(s.x(), s.y(), s.z()).startsWith("minecraft:dark_oak_stairs["), "a seat under " + s);
                assertTrue(clear(r.in(s.x(), s.y() + 1, s.z())) && clear(r.in(s.x(), s.y() + 2, s.z())), "head room " + s);
                assertEquals(s.x() < cup.x() ? -90f : 90f, s.yaw(), "looking into the hall");
            }
        }
        assertEquals(List.of(), ClubhousePlanner.secretSeats(S.oldBox()), "none in the old size's secret room");
        assertEquals(List.of("red", "orange", "white", "lime"), List.of(TrophyHall.RECORD_COLOURS).subList(0, 4));
        assertEquals(8, Set.of(TrophyHall.RECORD_COLOURS).size(), "a colour each");
    }

    /**
     * A visitor walks from the door to every record, both benches, round the podium, along every ledge and round their
     * cup; up the podium by half steps, with no jump; and there is no way out but the door: from every place feet can be,
     * even jumping, nothing leads over the walls.
     */
    @Test
    void aVisitorWalksEverywhereAndNowhereOut() {
        for (Room r : ROOMS) {
            WalkGrid g = WalkGrid.of(r.site().plan());
            ClubhouseSite.Spot a = ClubhousePlanner.secretArrival(r.box());
            WalkGrid.Cell start = g.at(a.x(), a.y(), a.z());
            assertNotNull(start, r.name());
            List<int[]> to = new ArrayList<>();
            for (int u : new int[]{2, 13}) {
                for (int z = 34; z <= 61; z++) {
                    to.add(new int[]{u, z});
                }
            }
            for (int u = 3; u <= 12; u++) {
                to.add(new int[]{u, 61});
                to.add(new int[]{u, 36});
                to.add(new int[]{u, 46});
                to.add(new int[]{u, TrophyHall.DOME_Z});
                to.add(new int[]{u, 52});
            }
            for (int[] t : to) {
                WalkGrid.Cell c = g.at(r.box().minX() + r.form().x0() + t[0] + 0.5, a.y(), r.box().minZ() + t[1] + 0.5);
                assertNotNull(c, r.name() + ": a place to stand " + t[0] + "," + t[1]);
                assertEquals(g.floor(start), g.floor(c), r.name() + ": reached from the door " + t[0] + "," + t[1]);
            }
            for (int[] side : new int[][]{{6, 7}, {9, 8}}) { // the floor, 0.5 and 1 (stairs), 1.5 and 2 (stairs), the gold
                assertTrue(r.at(side[0], 1, 35).matches(".*stairs.facing=north,half=bottom,shape=straight.*"));
                assertEquals(TrophyHall.QUARTZ, r.at(side[0], 1, 34));
                assertTrue(r.at(side[0], 2, 34).matches(".*stairs.facing=north,half=bottom,shape=straight.*"),
                        "the same way on: each tread as wide as the block, so a body fits on it");
                assertEquals(ClubhousePlanner.GOLD, r.at(side[1], 2, 34));
            }
            nobodyIsStuckOnTheStage(r);
            for (int u = 7; u <= 8; u++) {
                assertEquals(ClubhousePlanner.GOLD, r.at(u, 2, TrophyHall.STAGE_Z - 1), "the gold goes to the velvet");
                assertTrue(clear(r.at(u, 3, TrophyHall.STAGE_Z - 1)) && clear(r.at(u, 4, TrophyHall.STAGE_Z - 1)),
                        "with room to stand on it");
                assertEquals(TrophyHall.VELVET, r.at(u, 3, TrophyHall.STAGE_Z - 2));
            }
            // shut in: no air inside the hall touches the air outside it
            Set<Long> seen = new HashSet<>();
            ArrayDeque<int[]> q = new ArrayDeque<>(List.of(new int[]{8, 2, 35}));
            int top = r.form().dome() ? TrophyHall.DOME_TOP : TrophyHall.CEILING;
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int u = c[0] + d[0];
                    int h = c[1] + d[1];
                    int z = c[2] + d[2];
                    if (WalkGrid.free(r.at(u, h, z)) && seen.add(ClubhousePlanner.Builder.key(u, h, z))) {
                        assertTrue(u > 0 && u < 15 && z > 32 && z < 63 && h > 0 && h < top, r.name()
                                + ": a hole in the shell at " + u + "," + h + "," + z);
                        q.add(new int[]{u, h, z});
                    }
                }
            }
            assertTrue(seen.size() > 1000, "the whole hall: " + seen.size());
        }
    }

    /** How high feet are in a quarter of the stage's column ({@code north}: its north half), over the hall's floor. */
    private static double feet(Room r, int u, int z, boolean north) {
        double top = 1;
        for (int h = 1; h <= 6; h++) {
            String s = r.at(u, h, z);
            if (WalkGrid.free(s) || WalkGrid.carpet(s)) {
                break;
            }
            String id = id(s);
            top = h + (id.endsWith("_slab") ? 0.5 : id.endsWith("_stairs") && !north ? 0.5 : 1); // they climb north
        }
        return top;
    }

    /** From everywhere on the podium the way down to the front's floor has no step up of more than half a block. */
    private static void nobodyIsStuckOnTheStage(Room r) {
        int z0 = TrophyHall.STAGE_Z + 2;
        int rows = 8; // half rows: the floor before the stage, its step, the podium's row and the arch's
        double[][] top = new double[10][rows];
        for (int u = 3; u <= 12; u++) {
            for (int k = 0; k < rows; k++) {
                top[u - 3][k] = feet(r, u, z0 - k / 2, k % 2 == 1);
            }
        }
        boolean[][] out = new boolean[10][rows];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int n = 0; n < 10; n++) {
            assertEquals(1, top[n][0], "the floor");
            out[n][0] = true;
            q.add(new int[]{n, 0});
        }
        while (!q.isEmpty()) { // back from the floor: from where a body walks to c
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int n = c[0] + d[0];
                int k = c[1] + d[1];
                if (n >= 0 && n < 10 && k >= 0 && k < rows && !out[n][k] && top[c[0]][c[1]] - top[n][k] <= 0.5) {
                    out[n][k] = true;
                    q.add(new int[]{n, k});
                }
            }
        }
        for (int n = 0; n < 10; n++) {
            for (int k = 0; k < rows; k++) {
                assertTrue(out[n][k], r.name() + ": a hole on the podium at " + (n + 3) + ", " + (z0 - k / 2));
            }
        }
        assertEquals(3, top[4][7], "the gold, to the velvet");
    }

    /** Light on everything a mob could stand on, inside the hall and on its ledges, steps and roofs, with the dome too. */
    @Test
    void everyTopIsLit() {
        for (Room r : ROOMS) {
            Map<Long, Integer> light = flood(r.site().plan(), r.b(), r.box());
            int places = 0;
            for (int u = -1; u <= 16; u++) {
                for (int z = 32; z <= 63; z++) {
                    for (int h = 1; h <= TrophyHall.DOME_TOP; h++) {
                        int x = r.box().minX() + r.form().x0() + u;
                        int y = r.box().minY() + r.form().floor() + h;
                        if (y > r.box().maxY() || x < r.box().minX() || x > r.box().maxX()) {
                            continue;
                        }
                        String below = r.at(u, h - 1, z);
                        String here = r.at(u, h, z);
                        if (below == null || ClubhousePlanner.noFooting(below) || !clear(here)
                                && !id(here).endsWith("_carpet")) {
                            continue;
                        }
                        int l = light.getOrDefault(RegularSpots.key(x, y, r.box().minZ() + z), 0);
                        boolean outside = u <= 0 || u >= 15 || z == 32 || z == 63 || h > TrophyHall.CEILING;
                        assertTrue(l >= (outside ? 1 : 4), r.name() + ": lit at " + u + "," + h + "," + z + " over "
                                + below + ": " + l);
                        places++;
                    }
                }
            }
            assertTrue(places > 380, "the floor and every top: " + places);
        }
    }

    private static Map<Long, Integer> flood(Plan plan, Map<Long, String> b, Box box) {
        Map<Long, Integer> light = new HashMap<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (BlockOp op : plan.ops()) {
            int l = ClubhousePlanner.lightOf(plan.blockOf(op));
            if (l > 0) {
                light.put(RegularSpots.key(op.x(), op.y(), op.z()), l);
                q.add(new int[]{op.x(), op.y(), op.z(), l});
            }
        }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (light.get(RegularSpots.key(c[0], c[1], c[2])) > c[3]) {
                continue;
            }
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                long k = RegularSpots.key(c[0] + d[0], c[1] + d[1], c[2] + d[2]);
                String n = b.get(k);
                if (box.contains(c[0] + d[0], c[1] + d[1], c[2] + d[2]) && (n == null || ClubhousePlanner.letsLight(n))
                        && light.getOrDefault(k, 0) < c[3] - 1) {
                    light.put(k, c[3] - 1);
                    q.add(new int[]{c[0] + d[0], c[1] + d[1], c[2] + d[2], c[3] - 1});
                }
            }
        }
        return light;
    }

    /**
     * The owner: "you kind of got to skirt by on each side in a 1 or 2 block space". A square of five blocks goes from
     * the door to the podium, and to the big cup and all the way round it, without touching anything.
     */
    @Test
    void theWayToEitherEndIsFiveBlocksWide() {
        for (Room r : ROOMS) {
            Set<List<Integer>> been = new HashSet<>();
            ArrayDeque<int[]> q = new ArrayDeque<>(List.of(new int[]{TrophyHall.LAST - 6, TrophyHall.DOOR_Z - 2}));
            assertTrue(open(r, TrophyHall.LAST - 6, TrophyHall.DOOR_Z - 2), r.name() + ": before the door");
            ClubhouseSite.Spot a = ClubhousePlanner.secretArrival(r.box());
            assertEquals(13, (int) Math.floor(a.x()) - r.box().minX() - r.form().x0(), "the visitor arrives in it");
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int u = c[0] + d[0];
                    int z = c[1] + d[1];
                    if (open(r, u, z) && been.add(List.of(u, z))) {
                        q.add(new int[]{u, z});
                    }
                }
            }
            int step = TrophyHall.STAGE_Z + 1;
            for (int u = 4; u <= 7; u++) {
                assertTrue(been.contains(List.of(u, step + 1)), r.name() + ": right up to the podium's step " + u);
            }
            for (int[] c : new int[][]{{2, TrophyHall.CUP_Z - 2}, {9, TrophyHall.CUP_Z - 2}, {2, 57}, {5, 57}, {9, 57}}) {
                assertTrue(been.contains(List.of(c[0], c[1])), r.name() + ": round the big cup to the far wall " + c[0]
                        + "," + c[1]);
            }
        }
    }

    /** Whether the five blocks square from (u, z) is all bare floor with room to stand. */
    private static boolean open(Room r, int u, int z) {
        for (int i = u; i < u + 5; i++) {
            for (int k = z; k < z + 5; k++) {
                if (i < 1 || i > 14 || !WalkGrid.carpet(r.at(i, 1, k)) || !clear(r.at(i, 2, k)) || !clear(r.at(i, 3, k))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** From the podium's step to the back wall the floor is bare between the walls' shelves, but for the cup's plinth. */
    @Test
    void nothingStandsOnTheFloorButTheBigCup() {
        for (Room r : ROOMS) {
            for (int u = 2; u <= 13; u++) {
                for (int z = TrophyHall.STAGE_Z + 2; z < TrophyHall.Z1 - 1; z++) {
                    boolean plinth = (u == 7 || u == 8) && (z == TrophyHall.CUP_Z || z == TrophyHall.CUP_Z + 1);
                    assertEquals(!plinth, WalkGrid.carpet(r.at(u, 1, z)) && clear(r.at(u, 2, z)) && clear(r.at(u, 3, z)),
                            r.name() + ": " + u + "," + z);
                }
            }
        }
    }

    /**
     * What the owner builds on the free floor and saves (a Christmas tree under the dome, a tall thing where plan 17 had
     * its podium) is never taken for an old hall's podium: his door and his winners stay where they are.
     */
    @Test
    void whatTheOwnerPutsUnderTheDomeIsNoOldPodium() {
        for (Room r : ROOMS) {
            Map<Long, String> b = new HashMap<>(r.b());
            Box box = r.box();
            for (int u = 6; u <= 9; u++) {
                for (int z : new int[]{45, 46, 48, 49}) {
                    for (int h = 1; h <= 4; h++) {
                        b.put(RegularSpots.key(box.minX() + r.form().x0() + u, box.minY() + r.form().floor() + h,
                                box.minZ() + z), "minecraft:spruce_leaves[persistent=true]");
                    }
                }
                b.remove(RegularSpots.key(box.minX() + r.form().x0() + u, box.minY() + r.form().floor() + 2,
                        box.minZ() + 48));
                assertEquals(ClubhousePlanner.Hall.NOW, ClubhousePlanner.Hall.of(box, at -> b.get(RegularSpots.key(at[0],
                        at[1], at[2]))), r.name());
                b.put(RegularSpots.key(box.minX() + r.form().x0() + u, box.minY() + r.form().floor() + 2,
                        box.minZ() + 48), "minecraft:spruce_leaves[persistent=true]");
                assertEquals(ClubhousePlanner.Hall.NOW, ClubhousePlanner.Hall.of(box, at -> b.get(RegularSpots.key(at[0],
                        at[1], at[2]))), r.name());
            }
        }
    }

    /** Under the dome is the star and nothing else: three blocks and more round its middle, up to the chandelier. */
    @Test
    void nothingStandsUnderTheDome() {
        for (Room r : ROOMS) {
            for (int u = 3; u <= 12; u++) {
                for (int z = TrophyHall.DOME_Z - 5; z <= TrophyHall.DOME_Z + 5; z++) {
                    assertTrue(id(r.at(u, 1, z)).endsWith("_carpet"), r.name() + ": the rug " + u + "," + z);
                    boolean middle = u >= 4 && u <= 11 && Math.abs(z - TrophyHall.DOME_Z) <= 3; // the low hall's lamps
                    for (int h = 2; h <= (middle ? 5 : 3); h++) { // hang from its beams' ends, past it
                        assertTrue(clear(r.at(u, h, z)), r.name() + ": free " + u + "," + h + "," + z);
                    }
                }
            }
            for (ClubhousePlanner.Prop p : TrophyHall.decor(r.box())) {
                if (p.key().startsWith("hall.rug")) {
                    assertTrue(p.y() + p.sy() - r.box().minY() - r.form().floor() < 1.2, "flat on the floor: " + p);
                }
            }
        }
    }

    /** The podium looks at whoever comes, from the door or the star, and its back is the hall's own wall. */
    @Test
    void thePodiumFacesTheHallWithItsBackToTheWall() {
        for (Room r : ROOMS) {
            Box box = r.box();
            List<ClubhousePlanner.Place3> looking = new ArrayList<>();
            for (ClubhousePlanner.Pedestal p : ClubhousePlanner.pedestals(box)) {
                looking.add(p.trophy());
                looking.add(p.head());
            }
            for (ClubhouseSite.Spot s : r.site().podium()) {
                looking.add(new ClubhousePlanner.Place3(s.x(), s.y(), s.z(), s.yaw()));
            }
            ClubhouseSite.Spot in = ClubhousePlanner.secretArrival(box);
            double starX = box.minX() + r.form().x0() + 8;
            for (ClubhousePlanner.Place3 p : looking) {
                double t = Math.toRadians(p.yaw());
                for (double[] who : new double[][]{{in.x(), in.z()}, {starX, in.z()}}) {
                    boolean own = p.yaw() == 90f && who[0] == in.x(); // the east wall's, seen from the star
                    assertTrue(own || -Math.sin(t) * (who[0] - p.x()) + Math.cos(t) * (who[1] - p.z()) > 0, r.name() + ": "
                            + p + " faces the visitor");
                }
            }
            for (int u = 3; u <= 12; u++) { // from the step to the wall there is no floor: nobody gets behind it
                for (int z = TrophyHall.Z0; z <= TrophyHall.STAGE_Z + 1; z++) {
                    assertFalse(WalkGrid.free(r.at(u, 1, z)) || WalkGrid.carpet(r.at(u, 1, z)), u + "," + z);
                }
                for (int h = 1; h <= TrophyHall.WALLS; h++) {
                    assertFalse(WalkGrid.free(r.at(u, h, TrophyHall.Z0)), "the wall is whole " + u + "," + h);
                }
            }
            assertEquals(90f, in.yaw(), "one looks across the hall");
            ClubhousePlanner.Place3 out = ClubhousePlanner.secretExit(box);
            assertTrue(WalkGrid.carpet(r.in(out.x(), out.y(), out.z())) && clear(r.in(out.x(), out.y() + 1, out.z())),
                    "the door's own two blocks");
            assertFalse(WalkGrid.free(r.in(out.x() + 1, out.y(), out.z())), "in the wall");
        }
    }

    /** A hall saved under plan 19 keeps plan 19's places, each on its own block of it: nothing of them moved. */
    @Test
    void aPlan19HallIsKnownAndKeepsItsPlaces() {
        ClubhousePlanner.Hall old = ClubhousePlanner.Hall.PLAN_19;
        for (Room r : ROOMS) {
            Box box = r.box();
            Room was = new Room("plan 19, " + r.name(), r.site(), Plan19Hall.blocks(r.site().plan(), box), r.form());
            assertEquals(old, ClubhousePlanner.Hall.of(box, at -> was.b().get(RegularSpots.key(at[0], at[1], at[2]))),
                    r.name());
            assertEquals(r.form().dome(), TrophyHall.domeStands(box, at -> was.b().get(RegularSpots.key(at[0], at[1],
                    at[2]))));
            double x0 = box.minX() + r.form().x0();
            double y0 = box.minY() + r.form().floor() + 1;
            double z0 = box.minZ();
            assertEquals(new ClubhouseSite.Spot(x0 + 8, y0, z0 + 34.5, 0f), ClubhousePlanner.secretArrival(box, old));
            assertEquals(new ClubhousePlanner.Place3(x0 + 8, y0, z0 + 33.15, 0f), ClubhousePlanner.secretExit(box, old));
            assertEquals(ClubhousePlanner.secretCentre(box), ClubhousePlanner.secretCentre(box, old), "the cup stayed");
            assertEquals(List.of(new ClubhouseSite.Spot(x0 + 8, y0 + 2, z0 + 48.5, 180f), new ClubhouseSite.Spot(x0 + 11,
                    y0 + 1, z0 + 48.5, 180f), new ClubhouseSite.Spot(x0 + 5, y0 + 0.5, z0 + 48.5, 180f)),
                    ClubhousePlanner.roomPodium(box, old));
            List<ClubhousePlanner.Pedestal> all = ClubhousePlanner.pedestals(box, old);
            assertEquals(11, all.size());
            String[] tops = {ClubhousePlanner.GOLD, ClubhousePlanner.IRON, ClubhousePlanner.COPPER_STEP};
            for (int n = 0; n < 11; n++) {
                for (ClubhousePlanner.Place3 p : List.of(all.get(n).trophy(), all.get(n).head())) {
                    assertEquals(n < 3 ? tops[n] : ClubhousePlanner.PEDESTAL, was.under(p), "on its own step " + n);
                    assertTrue(clear(was.in(p.x(), p.y() + 0.6, p.z())));
                }
            }
            assertEquals(x0 + 5.5, all.get(2).trophy().x(), 1e-9, "3rd's head on the outside");
            assertEquals(new ClubhousePlanner.Place3(x0 + 1.5, y0 + 1, z0 + 33.5, -90f), all.get(3).trophy());
            List<ClubhousePlanner.Place3> shelf = ClubhousePlanner.secretShelf(box, old);
            assertEquals(38, new HashSet<>(shelf).size());
            assertEquals(x0 + 8, shelf.get(0).x(), 1e-9);
            for (ClubhousePlanner.Place3 p : shelf) {
                assertEquals(ClubhousePlanner.LEDGE_SLAB, was.under(p), "on its ledge " + p);
            }
            List<ClubhousePlanner.Seat> seats = ClubhousePlanner.secretSeats(box, old);
            assertEquals(6, new HashSet<>(seats).size());
            for (ClubhousePlanner.Seat s : seats) {
                assertTrue(was.in(s.x(), s.y(), s.z()).startsWith("minecraft:dark_oak_stairs["), "a seat under " + s);
            }
            for (ClubhousePlanner.Prop p : TrophyHall.decor(box, old)) { // its numbers and edges on its own steps
                if (p.key().startsWith("hall.number.")) {
                    assertTrue(clear(was.in(p.x() + p.sx() / 2, p.y() + p.sy() / 2, p.z())), "seen " + p);
                    assertFalse(clear(was.in(p.x() + p.sx() / 2, p.y() + p.sy() / 2, p.z() + 0.1)), "on a wall " + p);
                }
            }
        }
    }

    /** Which hall stands is read from its blocks: now's, plan 18's (and its places, all where they were), plan 17's. */
    @Test
    void anOldHallIsKnownByItsBlocksAndKeepsItsPlaces() {
        for (Room r : ROOMS) {
            Box box = r.box();
            assertEquals(ClubhousePlanner.Hall.NOW, ClubhousePlanner.Hall.of(box, at -> r.b().get(RegularSpots.key(at[0],
                    at[1], at[2]))), r.name());
            Map<Long, String> was = OldTrophyHall.blocks(r.site().plan(), box);
            assertEquals(ClubhousePlanner.Hall.PLAN_18, ClubhousePlanner.Hall.of(box, at -> was.get(RegularSpots.key(
                    at[0], at[1], at[2]))), r.name());
            double x0 = box.minX() + r.form().x0();
            ClubhousePlanner.Hall old = ClubhousePlanner.Hall.PLAN_18;
            assertEquals(x0 + 7.5, ClubhousePlanner.secretArrival(box, old).x(), 1e-9);
            assertEquals(x0 + 7.5, ClubhousePlanner.secretExit(box, old).x(), 1e-9);
            ClubhousePlanner.Place3 cup = ClubhousePlanner.secretCentre(box, old);
            assertEquals(ClubhousePlanner.PEDESTAL, was.get(RegularSpots.key((int) Math.floor(cup.x()), (int) cup.y() - 1,
                    (int) Math.floor(cup.z()))), "the old cup on its one pedestal");
            assertEquals(box.minZ() + 55.5, cup.z(), 1e-9);
            for (int n = 3; n < 11; n++) {
                ClubhousePlanner.Pedestal p = ClubhousePlanner.pedestals(box, old).get(n);
                assertEquals(box.minZ() + 35.5 + 2 * ((n - 3) % 4), p.trophy().z(), 1e-9);
                assertEquals(ClubhousePlanner.PEDESTAL, was.get(RegularSpots.key((int) Math.floor(p.head().x()),
                        (int) p.head().y() - 1, (int) Math.floor(p.head().z()))));
            }
            assertEquals(ClubhousePlanner.roomPodium(box, ClubhousePlanner.Hall.PLAN_19), ClubhousePlanner.roomPodium(box,
                    old), "plan 19 left the podium where it was");
            assertNotEquals(ClubhousePlanner.roomPodium(box), ClubhousePlanner.roomPodium(box, old));
            assertEquals(x0 + 3.5, ClubhousePlanner.secretShelf(box, old).get(7).x(), 1e-9);
            assertNotEquals(ClubhousePlanner.roomPodium(box), ClubhousePlanner.roomPodium(box,
                    ClubhousePlanner.Hall.PLAN_17));
        }
    }

    /** What displays add: each once, inside the hall, none in the winners' space; none with no hall or in an old wing. */
    @Test
    void theDecorationOnlyEdgesTheHall() {
        for (Room r : ROOMS) {
            List<ClubhousePlanner.Prop> all = ClubhousePlanner.decor(r.box(), ClubhousePlanner.Rooms.BOTH);
            Map<String, ClubhousePlanner.Prop> hall = new LinkedHashMap<>();
            for (ClubhousePlanner.Prop p : all) {
                if (p.key().startsWith(TrophyHall.DECOR)) {
                    assertEquals(null, hall.put(p.key(), p), "one each: " + p.key());
                    assertTrue(p.block() && Material.getMaterial(p.what()) != null, p.what());
                    boolean roof = p.key().startsWith("hall.roof.");
                    assertTrue(roof || ClubhousePlanner.secretInside(r.box()).contains(p.x(), p.y(), p.z()), r.name()
                            + " " + p);
                    if (p.key().startsWith("hall.star.")) {
                        assertFalse(clear(r.in(p.x(), p.y() + 0.5, p.z())), "close under the dome's glass " + p);
                        assertTrue(clear(r.in(p.x(), p.y() - 0.1, p.z())), "and not in it " + p);
                    }
                    assertTrue(r.form().dome() || !TrophyHall.ofTheDome(p.key()), "of the dome: " + p.key());
                }
            }
            assertTrue(hall.size() >= 40 && hall.size() <= 100, "a few: " + hall.size());
            assertEquals(r.form().dome(), hall.containsKey("hall.sun.0"), "the chandelier's star only under the dome");
            assertEquals(r.form().dome(), TrophyHall.domeStands(r.box(), at -> r.b().get(RegularSpots.key(at[0], at[1],
                    at[2]))), r.name());
            for (int n = 1; n <= 3; n++) { // each place's number is in the middle of its step, clear of any block
                String key = "hall.number." + n + ".";
                List<ClubhousePlanner.Prop> bars = hall.values().stream().filter(p -> p.key().startsWith(key)).toList();
                assertTrue(bars.size() >= 3, "a " + n);
                double from = bars.stream().mapToDouble(ClubhousePlanner.Prop::x).min().orElseThrow();
                double to = bars.stream().mapToDouble(p -> p.x() + p.sx()).max().orElseThrow();
                assertEquals(r.site().podium().get(n - 1).x(), (from + to) / 2, 1e-6, "over the place " + n);
                for (ClubhousePlanner.Prop p : bars) {
                    assertTrue(clear(r.in(p.x() + p.sx() / 2, p.y() + p.sy() / 2, p.z() + p.sz())), "seen " + p);
                    assertFalse(clear(r.in(p.x() + p.sx() / 2, p.y() + p.sy() / 2, p.z() - 0.1)), "on its wall " + p);
                }
            }
            List<ClubhousePlanner.Prop> two = hall.values().stream().filter(p -> p.key().startsWith("hall.number.2."))
                    .toList(); // read from the south: a 2's upper stroke is on its reader's right, east
            assertTrue(two.get(3).x() > two.get(1).x(), "no mirrored 2");
        }
        for (List<ClubhousePlanner.Prop> none : List.of(ClubhousePlanner.decor(S.oldBox(), ClubhousePlanner.Rooms.BOTH),
                ClubhousePlanner.decor(DOME, new ClubhousePlanner.Rooms(true, true, false, true)))) {
            assertFalse(none.stream().anyMatch(p -> p.key().startsWith(TrophyHall.DECOR)));
        }
    }

    /** A hall saved under its low ceiling, in the box as it is once the dome's rows are claimed: no dome is there. */
    @Test
    void aLowHallInTheTallestBoxHasNoDome() {
        Map<Long, String> low = ROOMS.get(1).b();
        java.util.function.Function<int[], String> at = c -> low.get(RegularSpots.key(c[0], c[1], c[2]));
        assertEquals(ClubhousePlanner.Hall.NOW, ClubhousePlanner.Hall.of(DOME, at));
        assertFalse(TrophyHall.domeStands(DOME, at));
        List<ClubhousePlanner.Prop> left = TrophyHall.decor(DOME).stream().filter(p -> !TrophyHall.ofTheDome(p.key()))
                .toList();
        assertEquals(TrophyHall.decor(S.highBox()), left, "what is left is the low hall's own");
    }

    /** A hall saved with its dome, read where the dome's rows are gone: HCM's own hall, never one open to the sky. */
    @Test
    void aSavedDomeWithoutItsRowsComesFromThePlan() {
        String text = ClubSave.text(ROOMS.get(0).site().plan(), "x", ClubhousePlanner.regions(DOME,
                ClubhousePlanner.Rooms.BOTH).keySet());
        ClubhouseSite high = ROOMS.get(1).site();
        Map<String, Box> regions = ClubhousePlanner.regions(S.highBox(), ClubhousePlanner.Rooms.BOTH);
        assertEquals(high.plan().hash(), ClubSave.merged(ClubSave.read(text, S.highBox()), high.plan(), regions).hash());
        // what the owner built up there over another room is no dome: his hall stays his
        Map<Long, String> was = OldTrophyHall.blocks(ROOMS.get(0).site().plan(), DOME);
        String flag = ClubSave.text(ClubSave.snapshot(DOME, at -> at[1] == DOME.maxY() && at[0] == DOME.minX() + 5
                && at[2] == DOME.minZ() + 5 ? "minecraft:red_wool" : was.get(RegularSpots.key(at[0], at[1],
                at[2]))), "x", regions.keySet());
        String his = OldTrophyHall.plan(high).hash();
        assertEquals(his, ClubSave.merged(ClubSave.read(flag, S.highBox()), high.plan(), regions).hash());
        // but an old hall saved in the tallest box had nothing up there: it stays the owner's
        String old = ClubSave.text(OldTrophyHall.plan(ROOMS.get(0).site()), "x", regions.keySet());
        assertEquals(his, ClubSave.merged(ClubSave.read(old, S.highBox()), high.plan(), regions).hash());
    }
}
