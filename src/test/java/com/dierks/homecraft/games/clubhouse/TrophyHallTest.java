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
    static final String DOME_HASH = "afd595d71e50";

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

    /** Plan 18's hall put back, the room is plan 18's block for block: no other room changed; the dome adds only itself. */
    @Test
    void onlyTheTrophyHallChanged() {
        assertEquals(DOME_HASH, ROOMS.get(0).site().plan().hash(), "pinned: a change is a decision");
        assertEquals(19, ClubhousePlanner.ALGO);
        assertEquals(OldTrophyHall.HIGH_HASH, OldTrophyHall.plan(ROOMS.get(1).site()).hash(), "the tall box");
        assertEquals(OldTrophyHall.LOW_HASH, OldTrophyHall.plan(ROOMS.get(2).site()).hash(), "the old height");
        assertEquals(OldTrophyHall.HIGH_HASH, OldTrophyHall.plan(ROOMS.get(0).site()).hash(), "and with the dome");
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

    /** The hall mirrors about its middle line, but for 2nd's iron and 3rd's copper, and the eight records' colours. */
    @Test
    void bothSidesAreTheSame() {
        for (Room r : ROOMS) {
            for (int z = TrophyHall.Z0; z <= TrophyHall.Z1; z++) {
                for (int h = 1; h <= TrophyHall.DOME_TOP; h++) {
                    for (int u = 0; u < 8; u++) {
                        String w = id(r.at(u, h, z));
                        String e = id(r.at(15 - u, h, z));
                        boolean step = h == 1 && (u == 4 || u == 5) && (z == TrophyHall.STAGE_Z
                                || z == TrophyHall.STAGE_Z - 1);
                        boolean checked = w.endsWith("_carpet") && e.endsWith("_carpet");
                        if (!step && !checked && !w.endsWith("_wall_banner")) {
                            assertEquals(w, e, r.name() + " " + u + "," + h + "," + z);
                        }
                    }
                }
            }
            assertEquals(r.box().minX() + r.form().x0() + 8.0, r.site().podium().get(0).x(), 1e-9);
            for (double x : new double[]{ClubhousePlanner.secretArrival(r.box()).x(), ClubhousePlanner.secretExit(r.box())
                    .x(), ClubhousePlanner.secretCentre(r.box()).x()}) {
                assertEquals(r.site().podium().get(0).x(), x, 1e-9, "the door, the visitor, 1st place and their cup are"
                        + " on one line");
            }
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
            List<ClubhousePlanner.Seat> seats = ClubhousePlanner.secretSeats(box);
            assertEquals(6, seats.size(), "three either side of the podium");
            for (ClubhousePlanner.Seat s : seats) {
                assertTrue(r.in(s.x(), s.y(), s.z()).startsWith("minecraft:dark_oak_stairs["), "a seat under " + s);
                assertTrue(clear(r.in(s.x(), s.y() + 1, s.z())) && clear(r.in(s.x(), s.y() + 2, s.z())), "head room " + s);
                assertEquals(s.x() < cup.x() ? -90f : 90f, s.yaw(), "looking into the hall");
            }
        }
        assertEquals(List.of(), ClubhousePlanner.secretSeats(S.oldBox()), "none in the old size's secret room");
        assertEquals(List.of("red", "orange", "yellow", "lime"), List.of(TrophyHall.RECORD_COLOURS).subList(0, 4));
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
                to.add(new int[]{u, 46});
                to.add(new int[]{u, 52});
            }
            for (int[] t : to) {
                WalkGrid.Cell c = g.at(r.box().minX() + r.form().x0() + t[0] + 0.5, a.y(), r.box().minZ() + t[1] + 0.5);
                assertNotNull(c, r.name() + ": a place to stand " + t[0] + "," + t[1]);
                assertEquals(g.floor(start), g.floor(c), r.name() + ": reached from the door " + t[0] + "," + t[1]);
            }
            for (int[] side : new int[][]{{6, 7}, {9, 8}}) { // the floor, 0.5 and 1 (stairs), 1.5 and 2 (stairs), the gold
                assertTrue(r.at(side[0], 1, 47).matches(".*stairs.facing=south,half=bottom,shape=straight.*"));
                assertEquals(TrophyHall.QUARTZ, r.at(side[0], 1, 48));
                assertTrue(r.at(side[0], 2, 48).matches(".*stairs.facing=south,half=bottom,shape=straight.*"),
                        "the same way on: each tread as wide as the block, so a body fits on it");
                assertEquals(ClubhousePlanner.GOLD, r.at(side[1], 2, 48));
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

    /** Which hall stands is read from its blocks: plan 19's, plan 18's (and its places, all where they were), plan 17's. */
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
            assertEquals(ClubhousePlanner.roomPodium(box), ClubhousePlanner.roomPodium(box, old), "the podium stayed");
            assertEquals(x0 + 3.5, ClubhousePlanner.secretShelf(box, old).get(7).x(), 1e-9);
            assertEquals(x0 + 4.0, ClubhousePlanner.secretShelf(box).get(7).x(), 1e-9);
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
                    assertTrue(ClubhousePlanner.secretInside(r.box()).contains(p.x(), p.y(), p.z()), r.name() + " " + p);
                }
            }
            assertTrue(hall.size() >= 9 && hall.size() <= 40, "a few: " + hall.size());
            assertEquals(r.form().dome(), hall.containsKey("hall.sun.0"), "the chandelier's star only under the dome");
        }
        for (List<ClubhousePlanner.Prop> none : List.of(ClubhousePlanner.decor(S.oldBox(), ClubhousePlanner.Rooms.BOTH),
                ClubhousePlanner.decor(DOME, new ClubhousePlanner.Rooms(true, true, false, true)))) {
            assertFalse(none.stream().anyMatch(p -> p.key().startsWith(TrophyHall.DECOR)));
        }
    }

    /** A hall saved with its dome, read where the dome's rows are gone: HCM's own hall, never one open to the sky. */
    @Test
    void aSavedDomeWithoutItsRowsComesFromThePlan() {
        String text = ClubSave.text(ROOMS.get(0).site().plan(), "x", ClubhousePlanner.regions(DOME,
                ClubhousePlanner.Rooms.BOTH).keySet());
        ClubhouseSite high = ROOMS.get(1).site();
        Map<String, Box> regions = ClubhousePlanner.regions(S.highBox(), ClubhousePlanner.Rooms.BOTH);
        assertEquals(high.plan().hash(), ClubSave.merged(ClubSave.read(text, S.highBox()), high.plan(), regions).hash());
        // but an old hall saved in the tallest box had nothing up there: it stays the owner's
        String old = ClubSave.text(OldTrophyHall.plan(ROOMS.get(0).site()), "x", regions.keySet());
        assertEquals(OldTrophyHall.HIGH_HASH, ClubSave.merged(ClubSave.read(old, S.highBox()), high.plan(), regions)
                .hash());
    }
}
