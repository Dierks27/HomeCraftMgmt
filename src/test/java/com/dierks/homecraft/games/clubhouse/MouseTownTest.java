package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mouse Town ({@link MouseTown}, {@link TownPlaces}): rules for all of it. It is whole and lit; wherever a mouse gets to
 * she gets home from; every hiding place is walked into and out of, hides as its level says, is got to by the helpers
 * while the looker counts, and is found by the lookers fairly.
 */
class MouseTownTest {

    private static final Box HOUSE = ClubhouseSettings.defaults().domeBox();
    private static final Box BOX = ClubhouseSettings.defaults().miceBox();
    private static final ClubhouseSite SITE = MouseTown.plan(BOX);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final RegularWays WAYS = RegularWays.seek(SITE);
    private static final WalkGrid GRID = WAYS.grid();
    private static final HideCovers COVERS = HideCovers.of(SITE);
    private static final HideSight PLAIN = HideSight.of(SITE.plan(), MouseTown.inside(BOX));
    private static final HideSight SIGHT = PLAIN.with(COVERS);
    private static final List<HidePlace> PLACES = HidePlaces.of(SITE);
    private static final double MOUSE = ClubSizes.HIGH * ClubSizes.MOUSE;
    private static final List<WalkGrid.Cell> FLOOR = GRID.cellsOf(GRID.floor(GRID.at(count())));

    private static WalkGrid.Point count() {
        ClubhouseSite.Spot c = HideSpots.count(BOX);
        return new WalkGrid.Point(c.x(), c.y(), c.z());
    }

    private static WalkGrid.Point post() {
        ClubhousePlanner.Place3 p = HideSpots.post(BOX);
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    private static WalkGrid.Point feet(HidePlace p, int n) {
        return RegularWays.centre(GRID.at(p.at(BOX, n)));
    }

    private static String at(int i, int j, int k) {
        return B.get(RegularSpots.key(BOX.minX() + i, BOX.minY() + j, BOX.minZ() + k));
    }

    // ---- the town itself ------------------------------------------------------------------------------------------------

    @Test
    void itLiesRightUnderTheHouseAndIsPinned() {
        assertEquals(HOUSE.minY() - 1, BOX.maxY(), "its sky is under the house's floor");
        assertEquals(HOUSE.minX(), BOX.minX());
        assertEquals(HOUSE.sizeZ(), BOX.sizeZ(), "as long as the house");
        assertFalse(BOX.intersects(HOUSE), "and none of it is the house's");
        assertEquals("11fd87610d19", SITE.plan().hash(), "a change of the town is a decision");
        Box far = BOX.translate(320, -8, 640);
        assertEquals(SITE.plan().ops().size(), MouseTown.plan(far).plan().ops().size(), "the same anywhere");
    }

    @Test
    void itIsShutOnEverySide() {
        for (int i = 0; i < MouseTown.SIZE_X; i++) {
            for (int j = 0; j < MouseTown.SIZE_Y; j++) {
                for (int k = 0; k < MouseTown.SIZE_Z; k++) {
                    boolean edge = i == 0 || j == 0 || k == 0 || i == MouseTown.SIZE_X - 1 || j == MouseTown.SKY
                            || k == MouseTown.SIZE_Z - 1;
                    if (edge) {
                        String b = at(i, j, k);
                        assertTrue(b != null && HideSight.inTheWay(b) && !b.contains("slab") && !b.contains("stairs"),
                                "whole at " + i + "," + j + "," + k + ": " + b);
                    }
                }
            }
        }
    }

    /** Light reaches every place a mouse stands, so nobody is in the dark and nothing ever spawns there. */
    @Test
    void itIsLitEverywhere() {
        Map<Long, Integer> light = new HashMap<>();
        List<ArrayDeque<int[]>> by = new ArrayList<>();
        for (int n = 0; n <= 15; n++) {
            by.add(new ArrayDeque<>());
        }
        for (int i = 0; i < MouseTown.SIZE_X; i++) {
            for (int j = 0; j < MouseTown.SIZE_Y; j++) {
                for (int k = 0; k < MouseTown.SIZE_Z; k++) {
                    int l = ClubhousePlanner.lightOf(at(i, j, k));
                    if (l > 0) {
                        by.get(l).add(new int[]{i, j, k});
                        light.put(RegularSpots.key(i, j, k), l);
                    }
                }
            }
        }
        for (int l = 15; l > 1; l--) {
            for (int[] c; (c = by.get(l).poll()) != null; ) {
                for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int[] n = {c[0] + d[0], c[1] + d[1], c[2] + d[2]};
                    String b = at(n[0], n[1], n[2]);
                    long key = RegularSpots.key(n[0], n[1], n[2]);
                    if ((b == null || ClubhousePlanner.letsLight(b)) && light.getOrDefault(key, 0) < l - 1 && n[0] > 0 && n[1] > 0
                            && n[2] > 0 && n[0] < 31 && n[1] < MouseTown.SKY && n[2] < 63) {
                        light.put(key, l - 1);
                        by.get(l - 1).add(n);
                    }
                }
            }
        }
        List<String> dark = new ArrayList<>();
        int sum = 0;
        for (WalkGrid.Cell c : FLOOR) {
            boolean step = !WalkGrid.free(at(c.x() - BOX.minX(), c.y() - BOX.minY(), c.z() - BOX.minZ())); // (lit from over it)
            int l = light.getOrDefault(RegularSpots.key(c.x() - BOX.minX(), c.y() - BOX.minY() + (step ? 1 : 0), c.z()
                    - BOX.minZ()), 0);
            sum += l;
            if (l < 4) {
                dark.add((c.x() - BOX.minX()) + "," + (c.y() - BOX.minY()) + "," + (c.z() - BOX.minZ()) + "=" + l);
            }
        }
        assertEquals(List.of(), dark);
        assertTrue(sum / (double) FLOOR.size() > 9.5, "bright: " + sum / (double) FLOOR.size());
    }

    /** A place a mouse's feet can be: the top of something, with this much air over it. */
    private record Top(int i, int k, double h, double room) {
    }

    private static double top(String b) {
        return b == null || WalkGrid.free(b) ? 0 : WalkGrid.carpet(b) ? 0.0625 : b.contains("type=bottom") || b.contains("_stairs")
                && !b.contains("half=top") ? 0.5 : 1;
    }

    /** Whatever she climbs, wherever she falls: a mouse gets back to the bubble on her own (a hop is a block and a quarter). */
    @Test
    void nobodyIsEverStuck() {
        Map<Long, List<Top>> all = new HashMap<>();
        for (int i = 1; i < 31; i++) {
            for (int k = 1; k < 63; k++) {
                List<Top> tops = new ArrayList<>();
                for (int j = 0; j < MouseTown.SKY; j++) {
                    double t = top(at(i, j, k));
                    if (t == 0) {
                        continue;
                    }
                    double room = 1 - t;
                    for (int up = j + 1; up < MouseTown.SIZE_Y; up++) {
                        String b = at(i, up, k);
                        if (top(b) > 0) {
                            room += b.contains("type=top") ? 0.5 : 0;
                            break;
                        }
                        room++;
                    }
                    if (room >= MOUSE) {
                        tops.add(new Top(i, k, j + t, room));
                    }
                }
                all.put(RegularSpots.key(i, 0, k), tops);
            }
        }
        Map<Top, List<Top>> back = new HashMap<>();
        Top start = all.get(RegularSpots.key(MouseTown.LIFT[0], 0, MouseTown.LIFT[1])).getFirst();
        assertEquals(1, start.h(), 1e-9);
        Map<Top, List<Top>> on = new HashMap<>();
        for (Top a : all.values().stream().flatMap(List::stream).toList()) {
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                for (Top n : all.getOrDefault(RegularSpots.key(a.i() + d[0], 0, a.k() + d[1]), List.of())) {
                    double up = n.h() - a.h();
                    if (up <= 1.25 && a.room() >= Math.max(0, up) + MOUSE && n.room() >= Math.max(0, -up) + MOUSE) {
                        back.computeIfAbsent(n, x -> new ArrayList<>()).add(a);
                        on.computeIfAbsent(a, x -> new ArrayList<>()).add(n);
                    }
                }
            }
        }
        Set<Top> there = new HashSet<>(Set.of(start));
        ArrayDeque<Top> q = new ArrayDeque<>(there);
        while (!q.isEmpty()) {
            for (Top n : on.getOrDefault(q.poll(), List.of())) {
                if (there.add(n)) {
                    q.add(n);
                }
            }
        }
        Set<Top> home = new HashSet<>(Set.of(start));
        q.add(start);
        while (!q.isEmpty()) {
            for (Top a : back.getOrDefault(q.poll(), List.of())) {
                if (home.add(a)) {
                    q.add(a);
                }
            }
        }
        List<String> stuck = there.stream().filter(t -> !home.contains(t)).map(t -> t.i() + "," + t.h() + "," + t.k()).sorted().toList();
        assertEquals(List.of(), stuck, "from everywhere there is a way home");
        assertTrue(there.size() > 1700, "a big place: " + there.size());
        for (Map.Entry<Long, List<Top>> e : all.entrySet()) { // and wherever one floats down to
            for (Top t : e.getValue()) {
                assertTrue(t.room() < 14 || home.contains(t), "landed on " + t);
            }
        }
    }

    @Test
    void oneFloatsDownFreelyAndRisesFreely() {
        for (int j = 1; j < MouseTown.SKY; j++) {
            for (int i = 15; i <= 16; i++) {
                for (int k = 8; k <= 9; k++) {
                    assertTrue(WalkGrid.free(at(i, j, k)), "the way down at " + j);
                }
            }
            for (int di = -1; di <= 1; di++) {
                for (int dk = -1; dk <= 1; dk++) {
                    assertTrue(WalkGrid.free(at(MouseTown.LIFT[0] + di, j, MouseTown.LIFT[1] + dk)), "the bubble's way at " + j);
                }
            }
        }
    }

    /** 0.75.1: one comes in on the floor, by a mouse hole in the wall, with room to walk on; never out of the sky again. */
    @Test
    void oneComesInByAMouseHoleAndMayGoHomeByIt() {
        ClubhouseSite.Spot in = MouseTown.door(BOX);
        WalkGrid.Cell cell = GRID.at(in.x(), in.y(), in.z());
        assertTrue(FLOOR.contains(cell), "on the floor, and from there to everywhere");
        assertEquals(BOX.minY() + 1, in.y(), 1e-9);
        assertEquals("minecraft:black_concrete", at(MouseTown.DOOR, 1, 0), "the dark hole behind the frame");
        assertFalse(MouseTown.inDoor(BOX, in.x(), in.y(), in.z()), "they don't stand in it as they arrive");
        assertTrue(MouseTown.byDoor(BOX, in.x(), in.z()), "but beside it, so it doesn't take them back at once");
        assertTrue(MouseTown.inDoor(BOX, in.x(), in.y(), BOX.minZ() + 1.1), "up against it one is in it");
        assertFalse(MouseTown.inDoor(BOX, in.x() + 0.6, in.y(), BOX.minZ() + 1.1), "not beside its post");
        for (int n = 0; n <= 60; n++) { // straight on into the square: nothing in the way, and no bubble
            double z = in.z() + n * 0.1;
            double x = in.x() + Math.tan(Math.toRadians(-in.yaw())) * n * 0.1;
            assertTrue(WalkGrid.free(at((int) Math.floor(x - BOX.minX()), 1, (int) Math.floor(z - BOX.minZ()))), "free at " + n);
            assertNull(MouseTown.lift(BOX, x, BOX.minY() + 1, z), "the way in is not the way home");
        }
        for (ClubhousePlanner.Prop p : TownPlaces.decor(BOX)) { // no table, no mouse and no button in the doorway
            if ("tap".equals(p.look())) {
                assertTrue(Math.hypot(p.x() - in.x(), p.z() - in.z()) > 1, p.key() + " is not in it");
            }
        }
        for (ClubhousePlanner.Prop p : MouseHoles.tables(BOX, MouseHoles.TOWN_TABLES)) {
            assertTrue(Math.hypot(p.x() - in.x(), p.z() - in.z()) > 0.9, p.key() + " is not in it");
        }
        for (int i = 14; i <= 17; i++) {
            for (int k = 7; k <= 10; k++) {
                assertTrue(WalkGrid.free(at(i, 20, k)), "no pipe hangs in the sky");
            }
        }
        for (HidePlace p : PLACES) {
            assertFalse(p.holds(BOX, in.x(), in.y(), in.z()), p.key() + " is no doorway");
        }
    }

    /** The middle of the great maze has a way home of its own, on the same gold tile with the same little house over it. */
    @Test
    void theCupcakeLiftsOneHomeToo() {
        assertEquals(2, MouseTown.LIFTS.size());
        for (MouseTown.Lift l : MouseTown.LIFTS) {
            assertEquals("minecraft:gold_block", at(l.x(), 0, l.z()));
            for (int j = 1; j <= l.top() + 1; j++) {
                assertTrue(WalkGrid.free(at(l.x(), j, l.z())), "free up to where it bursts: " + l + " at " + j);
            }
            WalkGrid.Cell tile = GRID.at(BOX.minX() + l.x() + 0.5, BOX.minY() + 1, BOX.minZ() + l.z() + 0.5);
            assertTrue(FLOOR.contains(tile), "one walks there");
            assertEquals(l, MouseTown.lift(BOX, tile.cx(), BOX.minY() + 1.2, tile.cz()));
            assertNull(MouseTown.lift(BOX, tile.cx() + 1, BOX.minY() + 1.2, tile.cz()), "beside it one stays");
            for (HidePlace p : PLACES) {
                assertFalse(p.holds(BOX, tile.cx(), BOX.minY() + 1, tile.cz()), p.key() + " is no way out of a round");
            }
        }
        for (int i = 1; i < 31; i++) { // and no other tile of gold on the floor to stand on and wait
            for (int k = 1; k < 63; k++) {
                int x = i;
                int z = k;
                assertTrue(!"minecraft:gold_block".equals(at(i, 0, k)) || !WalkGrid.free(at(i, 1, k))
                        || MouseTown.LIFTS.stream().anyMatch(l -> l.x() == x && l.z() == z), "a gold tile that does nothing at " + i + "," + k);
            }
        }
        WalkGrid.Point inside = new WalkGrid.Point(BOX.minX() + 11.5, BOX.minY() + 1, BOX.minZ() + 49.5);
        double far = WAYS.route(inside, new WalkGrid.Point(BOX.minX() + MouseTown.CAKE_LIFT[0] + 0.5, BOX.minY() + 1, BOX.minZ()
                + MouseTown.CAKE_LIFT[1] + 0.5), null).stream().mapToDouble(RegularWalk.Leg::length).sum();
        assertTrue(far < 4, "a step or two from the cupcake's door: " + far);
    }

    /** Whoever looks, as small as everybody down there, sees into every place from as near as finding takes. */
    @Test
    void aFinderSeesIntoEveryPlaceOnceItIsOpen() {
        double reach = HideSeekSettings.defaults().findReach() * HideAndSeek.MOUSE_REACH;
        for (HidePlace p : PLACES) {
            HideCovers mine = HideCovers.of(SITE);
            mine.open(p.key(), true);
            HideSight sight = PLAIN.with(mine);
            WalkGrid.Point in = feet(p, 0);
            assertTrue(FLOOR.stream().map(RegularWays::centre).anyMatch(c -> HideRules.near(c.x(), c.y(), c.z(), in.x(), in.y(), in.z(),
                    reach, HideRules.UP) && Math.hypot(c.x() - in.x(), c.z() - in.z()) > 0.5 && sight.sees(c, in)), p.key());
        }
    }

    // ---- the great maze -------------------------------------------------------------------------------------------------

    @Test
    void theMazeIsBigHasMoreThanOneWayAndAMiddleWorthReaching() {
        MouseTown.Maze m = MouseTown.MAZE;
        Set<Long> ways = new HashSet<>();
        for (int i = MouseTown.MAZE_X0; i <= MouseTown.MAZE_X1; i++) {
            for (int k = MouseTown.MAZE_Z0; k <= MouseTown.MAZE_Z1; k++) {
                if (m.way(i, k)) {
                    ways.add(RegularSpots.key(i, 0, k));
                }
            }
        }
        assertTrue(ways.size() > 220, "four times the Mini World's and more: " + ways.size());
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>(List.of(MouseTown.GATE));
        int joints = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (!ways.contains(RegularSpots.key(c[0], 0, c[1])) || !seen.add(RegularSpots.key(c[0], 0, c[1]))) {
                continue;
            }
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                joints += ways.contains(RegularSpots.key(c[0] + d[0], 0, c[1] + d[1])) ? 1 : 0;
                q.add(new int[]{c[0] + d[0], c[1] + d[1]});
            }
        }
        assertEquals(ways, seen, "every corner of it is walked to from its gate");
        assertTrue(joints / 2 - seen.size() + 1 >= 8, "there are ways round");
        assertTrue(m.ends.size() >= 8, "dead ends to find something in: " + m.ends.size());
        assertNotNull(WAYS.route(post(), new WalkGrid.Point(BOX.minX() + 11.5, BOX.minY() + 1, BOX.minZ() + 50.5), null),
                "into the cupcake");
        assertNotNull(WAYS.route(post(), new WalkGrid.Point(BOX.minX() + MouseTown.BELL[0] + 0.5, BOX.minY() + MouseTown.BELL[1],
                BOX.minZ() + MouseTown.BELL[2] + 0.5), null), "up the books, along the shelf, over the pencil: to the bell");
    }

    // ---- its hiding places ----------------------------------------------------------------------------------------------

    @Test
    void thereAreALotOfThem() {
        assertTrue(PLACES.size() >= 50, "places: " + PLACES.size());
        Map<HideRoom, Integer> rooms = new EnumMap<>(HideRoom.class);
        Map<SkillLevel, Integer> levels = new EnumMap<>(SkillLevel.class);
        Set<String> names = new HashSet<>();
        HidePlaces.ALL.forEach(p -> names.add(p.key()));
        for (HidePlace p : PLACES) {
            rooms.merge(p.room(), 1, Integer::sum);
            levels.merge(p.level(), 1, Integer::sum);
            assertTrue(names.add(p.key()), "a key of its own, in the house too: " + p.key());
            assertEquals(HideArea.TOWN, p.room().area, p.key());
        }
        assertTrue(rooms.size() >= 10 && rooms.values().stream().allMatch(n -> n >= 2), "all over the town: " + rooms);
        assertTrue(levels.get(SkillLevel.EASY) >= 10 && levels.get(SkillLevel.NORMAL) >= 15 && levels.get(SkillLevel.HARD) >= 8,
                "" + levels);
    }

    @Test
    void everyOneIsWalkedIntoAndOutOfAndHidesAsItsLevelSays() {
        Set<Long> floor = new HashSet<>();
        FLOOR.forEach(c -> floor.add(c.key()));
        Set<Long> taken = new HashSet<>();
        for (HidePlace p : PLACES) {
            for (int n = 0; n < p.cells().size(); n++) {
                WalkGrid.Cell c = GRID.at(p.at(BOX, n));
                assertTrue(c != null && floor.contains(c.key()), p.key() + " is on the floor everybody walks");
                assertTrue(taken.add(c.key()), p.key() + " shares a block with another");
                assertNotNull(WAYS.route(post(), RegularWays.centre(c), null), p.key() + ": a way in");
                assertNotNull(WAYS.route(RegularWays.centre(c), post(), null), p.key() + ": and out");
                assertFalse(HideSpots.watch(BOX).contains(c.cx(), c.h() + 0.1, c.cz()), p.key() + " is not where the found sit");
            }
            assertTrue(floor.contains(GRID.at(p.outside(BOX)).key()), p.key() + ": a step before it");
            WalkGrid.Point best = feet(p, 0);
            assertFalse(SIGHT.sees(count(), best) || SIGHT.sees(post(), best), p.key() + " is not seen from where they start");
            int around = 0;
            int seen = 0;
            for (WalkGrid.Cell c : FLOOR) {
                WalkGrid.Point from = RegularWays.centre(c);
                if (!p.holds(BOX, from.x(), from.y(), from.z()) && Math.hypot(from.x() - best.x(), from.z() - best.z()) <= 10) {
                    around++;
                    seen += SIGHT.sees(from, best) ? 1 : 0;
                }
            }
            switch (p.level()) {
                case HARD -> assertTrue(seen <= 4, p.key() + " hides from nearly everybody: " + seen + "/" + around);
                case NORMAL -> assertTrue(seen * 3 <= around, p.key() + ": " + seen + "/" + around);
                default -> assertTrue(seen * 2 <= around && seen > 0, p.key() + ": " + seen + "/" + around);
            }
        }
    }

    @Test
    void aCurtainHidesUntilItIsOpened() {
        for (HidePlace p : PLACES) {
            if (!p.closed()) {
                continue;
            }
            HideCovers mine = HideCovers.of(SITE);
            HideSight sight = PLAIN.with(mine);
            WalkGrid.Point out = RegularWays.centre(GRID.at(p.outside(BOX)));
            boolean before = false;
            for (int n = 0; n < p.cells().size(); n++) {
                before |= sight.sees(out, feet(p, n));
            }
            assertFalse(before, p.key() + ": closed, it hides from right before it");
            mine.open(p.key(), true);
            boolean any = false;
            for (int n = 0; n < p.cells().size(); n++) {
                any |= sight.sees(out, feet(p, n));
            }
            assertTrue(any, p.key() + ": opened, whoever is in it is seen");
        }
    }

    @Test
    void everythingThatStandsAboutHasItsKeyAndIsInTheTown() {
        Set<String> keys = new HashSet<>();
        List<ClubhousePlanner.Prop> all = new ArrayList<>(TownPlaces.decor(BOX));
        MouseHoles.tables(BOX, MouseHoles.TOWN_TABLES).forEach(all::add);
        for (ClubhousePlanner.Prop p : all) {
            assertTrue(keys.add(p.key()), "one of each: " + p.key());
            assertTrue(MouseTown.inside(BOX).contains(p.x(), p.y(), p.z()), p.key() + " is in the town");
            assertFalse(p.what().toLowerCase().contains("parlor"), p.key());
        }
        assertTrue(all.size() <= 480, "not more than a home computer draws easily (0.75.1: 18 more for the mouse hole one comes in by): " + all.size());
        for (double[] t : MouseHoles.TOWN_TABLES) {
            WalkGrid.Cell c = GRID.at(BOX.minX() + t[0], BOX.minY() + 1, BOX.minZ() + t[1]);
            assertNotNull(c, "a table stands on the floor: " + t[0] + "," + t[1]);
            assertTrue(FLOOR.contains(c));
        }
    }

    // ---- a round down there ---------------------------------------------------------------------------------------------

    @Test
    void helpersReallyGetThereWhileTheLookerCounts() {
        long count = HideSeekSettings.defaults().countMs(HideArea.TOWN, true);
        List<HideNooks.Nook> pool = HideNooks.of(SITE, HideArea.TOWN);
        assertEquals(PLACES.size(), pool.size(), "the whole town plays with them all");
        for (HideNooks.Nook n : pool) {
            RegularWalk walk = new RegularWalk(WAYS.route(post(), n.point(), null), 0f);
            assertTrue(walk.ticks() * 50L < count, n.name() + " takes " + walk.ticks() / 20 + " s");
            while (!walk.done()) {
                WalkGrid.Point was = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
                walk.step();
                assertTrue(Math.abs(walk.y() - was.y()) < 0.6, n.name() + ": on foot all the way: " + was);
            }
        }
        for (HideArea a : HideArea.HOUSE) {
            assertTrue(HideNooks.of(SITE, a).isEmpty(), "none of it is in a round upstairs");
        }
    }

    @Test
    void everythingAboutARoundIsInTheTown() {
        List<Box> area = HideArea.TOWN.boxes(BOX);
        for (ClubhouseSite.Spot s : List.of(HideSpots.count(BOX), HideSpots.start(BOX), HideSpots.watchSpot(BOX))) {
            assertTrue(HideArea.contains(area, s.x(), s.y(), s.z()));
            assertNotNull(GRID.at(s.x(), s.y(), s.z()));
        }
        assertTrue(HideSpots.watch(BOX).contains(HideSpots.watchSpot(BOX).x(), HideSpots.watchSpot(BOX).y(), HideSpots.watchSpot(BOX).z()));
        assertFalse(HideNpcs.homeCells(GRID, BOX).isEmpty(), "somewhere for the found helpers to stand");
        assertTrue(HideArea.TOWN.boxes(HOUSE).isEmpty() && HideArea.CLUBHOUSE.holds(HideArea.PARTY)
                && !HideArea.CLUBHOUSE.holds(HideArea.TOWN) && !HideArea.TOWN.holds(HideArea.PARTY));
    }

    @Test
    void lookersFindWhoeverHidesThereFairly() {
        HideSim.House town = new HideSim.House(BOX, SITE, WAYS, PLAIN);
                double[] rate = new double[3];
        StringBuilder report = new StringBuilder("Lookers in Mouse Town:");
        for (SkillLevel skill : SkillLevel.values()) {
            int seek = (int) (HideSeekSettings.defaults().npcSeekMs(HideArea.TOWN, true, skill) / 50);
            int found = 0;
            int rounds = 0;
            for (HideNooks.Nook n : HideNooks.of(SITE, HideArea.TOWN)) {
                for (long seed = 0; seed < 2; seed++) {
                    rounds++;
                    found += HideSim.round(town, skill, HideArea.TOWN, n.point(), seed * 7919 + n.key(), seek) >= 0 ? 1 : 0;
                }
            }
            rate[skill.ordinal()] = found / (double) rounds;
            report.append(' ').append(skill).append(' ').append(found).append('/').append(rounds);
        }
        System.out.println(report);
        assertTrue(rate[0] < rate[1] && rate[1] <= rate[2], "each level finds more: " + report);
        assertTrue(rate[0] > 0.1 && rate[2] > 0.5 && rate[1] < 0.85, "Easy now and then, Hard most: " + report);
    }

    @Test
    void theDeckDealsTheWholeTown() {
        List<HideNooks.Nook> pool = HideNooks.of(SITE, HideArea.TOWN);
        for (SkillLevel level : SkillLevel.values()) {
            HideDeck deck = new HideDeck();
            Set<String> used = new HashSet<>();
            for (int round = 0; round < 12; round++) {
                List<HideNooks.Nook> taken = new ArrayList<>();
                for (int n = 0; n < HideSeekSettings.HELPERS_MAX; n++) {
                    HideNooks.Nook nook = deck.next(pool, taken, level, new Random(31L * round + n));
                    assertNotNull(nook);
                    taken.add(nook);
                    used.add(nook.place().key());
                }
            }
            assertTrue(used.size() >= 10, level + ": " + used.size());
        }
    }
}
