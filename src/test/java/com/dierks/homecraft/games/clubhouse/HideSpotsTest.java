package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, Hide and Seek's places in the generated Clubhouse, read against the plan's own blocks: the areas (the Party
 * Room; with the Arcade Room and the Foyer between; everything downstairs; never the Parlor or the secret room), the
 * post, the seeker's counting spot, and every NPC hiding spot: a place a body stands (a cell of the walk grid, no seat),
 * reachable on foot from the party floor, with room over it, inside its area, and where it says it is.
 */
class HideSpotsTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.box();
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final WalkGrid GRID = WalkGrid.of(SITE.plan(), List.of());

    private static String at(int x, int y, int z) {
        return B.get(RegularSpots.key(x, y, z));
    }

    private static int partyFloor() {
        ClubhouseSite.Spot c = HideSpots.count(BOX);
        WalkGrid.Cell cell = GRID.at(c.x(), c.y(), c.z());
        assertNotNull(cell, "the counting spot is a place to stand");
        return GRID.floor(cell);
    }

    @Test
    void theAreasGrowAndNeverGoUpstairs() {
        Box party = ClubhousePlanner.trophyInside(BOX);
        Box arcade = ClubhousePlanner.arcadeInside(BOX);
        Box parlor = ClubhousePlanner.parlorInside(BOX);
        Box secret = ClubhousePlanner.secretInside(BOX);
        ClubhouseSite.Spot foyer = SITE.spawn(0);
        double[] trampoline = {BOX.minX() + 28.5, BOX.minY() + 4.0, BOX.minZ() + 34.5};
        double[] pit = {BOX.minX() + 7.5, BOX.minY() + 1, BOX.minZ() + 53.5};
        double[] bar = {BOX.minX() + 2.5, BOX.minY() + 1, BOX.minZ() + 5.5};
        for (HideArea a : HideArea.values()) {
            List<Box> boxes = a.boxes(BOX);
            assertTrue(HideArea.contains(boxes, party.minX() + 5.5, party.minY(), party.minZ() + 3.5),
                    a + " has the party floor");
            assertTrue(HideArea.contains(boxes, trampoline[0], trampoline[1], trampoline[2]),
                    a + ": a bounce stays inside");
            assertFalse(HideArea.contains(boxes, parlor.minX() + 3.5, parlor.minY(), parlor.minZ() + 3.5),
                    a + " never has the Parlor (the money games)");
            assertFalse(HideArea.contains(boxes, secret.minX() + 3.5, secret.minY(), secret.minZ() + 3.5),
                    a + " never has the secret room");
            assertFalse(HideArea.contains(boxes, BOX.minX() + 20.5, BOX.maxY() + 2, BOX.minZ() + 40.5),
                    a + ": nothing over the roof");
        }
        List<Box> p = HideArea.PARTY.boxes(BOX);
        assertFalse(HideArea.contains(p, pit[0], pit[1], pit[2]), "the Party Room alone has no ball pit");
        assertFalse(HideArea.contains(p, foyer.x(), foyer.y(), foyer.z()), "nor the Foyer");
        assertFalse(HideArea.contains(p, BOX.minX() + 19.5, BOX.minY() + 1, BOX.minZ() + ClubhousePlanner.MAIN_Z - 0.5),
                "its archway is the way out: a step into it is a step out");
        List<Box> kids = HideArea.KIDS.boxes(BOX);
        assertTrue(HideArea.contains(kids, pit[0], pit[1], pit[2]), "the Arcade's ball pit");
        assertTrue(HideArea.contains(kids, foyer.x(), foyer.y(), foyer.z()), "and the Foyer between the archways");
        assertTrue(HideArea.contains(kids, arcade.minX() + 0.5, arcade.minY(), arcade.minZ() + 0.5));
        assertFalse(HideArea.contains(kids, bar[0], bar[1], bar[2]), "not the bar");
        assertTrue(HideArea.contains(HideArea.CLUBHOUSE.boxes(BOX), bar[0], bar[1], bar[2]), "everywhere: the bar too");
        assertEquals(HideArea.KIDS, HideArea.PARTY.next());
        assertEquals(HideArea.PARTY, HideArea.CLUBHOUSE.next());
        assertEquals(3, HideArea.CLUBHOUSE.size());
    }

    @Test
    void everyHidingSpotIsAPlaceToStandReachedOnFootInItsArea() {
        int floor = partyFloor();
        Set<String> names = new HashSet<>();
        Set<Long> blocks = new HashSet<>();
        for (HideSpots.Spot s : HideSpots.ALL) {
            assertTrue(names.add(s.name()), "one name each: " + s.name());
            WalkGrid.Point pt = HideSpots.point(BOX, s);
            WalkGrid.Cell c = GRID.at(pt);
            assertNotNull(c, s.name() + " is a place a body stands (feet and head free, a floor under)");
            assertTrue(blocks.add(c.key()), s.name() + " is a place of its own");
            assertFalse(c.seat(), s.name() + " is not a seat");
            assertEquals(floor, GRID.floor(c), s.name() + " is reached on foot from the party floor");
            assertTrue(HideArea.contains(s.room().boxes(BOX), c.cx(), c.h(), c.cz()), s.name() + " is in its area");
            if (s.room() != HideArea.PARTY) {
                HideArea smaller = HideArea.values()[s.room().ordinal() - 1];
                assertFalse(HideArea.contains(smaller.boxes(BOX), c.cx(), c.h(), c.cz()),
                        s.name() + " is not in a smaller area than it says");
            }
            // room over it: the feet's block and the head's free (a full-size body is 1.8 high)
            assertTrue(WalkGrid.free(at(c.x(), c.y() + 1, c.z())), s.name() + " has room for a head");
            List<RegularWalk.Leg> way = new RegularWays(GRID, null, null, null).route(post(),
                    RegularWays.centre(c), null);
            assertNotNull(way, s.name() + ": an NPC walks there from the post");
        }
        assertTrue(HideSpots.of(BOX, HideArea.PARTY).size() >= 5, "five or more spots in the Party Room alone");
        assertTrue(HideSpots.of(BOX, HideArea.KIDS).size() > HideSpots.of(BOX, HideArea.PARTY).size());
        assertEquals(HideSpots.ALL.size(), HideSpots.of(BOX, HideArea.CLUBHOUSE).size());
        assertTrue(HideSpots.of(BOX, HideArea.PARTY).size() >= HideSeekSettings.HELPERS_MAX, "a spot for every helper");
    }

    /**
     * The tall house (plan 20) has its own rooms, so its own areas and its own spots: none of them reaches the high Parlor
     * or the attic, and only the whole Clubhouse has the galleries and the skywalk; every NPC hiding spot of it is a place to stand, reached on foot from the party floor, in its area.
     */
    @Test
    void inTheTallBoxTheAreasAndSpotsAreItsOwnAndNeverReachTheRoomsOverThem() {
        Box high = SETTINGS.highBox();
        ClubhouseSite site = ClubhousePlanner.plan(high);
        WalkGrid grid = WalkGrid.of(site.plan(), List.of());
        Box parlor = ClubhousePlanner.parlorInside(high);
        Box attic = ClubhousePlanner.secretInside(high);
        for (HideArea a : HideArea.values()) {
            for (Box b : a.boxes(high)) {
                assertFalse(b.intersects(parlor), a + " never reaches the high Parlor: " + b);
                assertFalse(b.intersects(attic), a + " never reaches the attic: " + b);
            }
            assertEquals(a == HideArea.CLUBHOUSE, HideArea.contains(a.boxes(high), high.minX() + 16.0, high.minY() + 6.1,
                    high.minZ() + 45.5), a + ": the skywalk");
            assertEquals(a == HideArea.CLUBHOUSE, HideArea.contains(a.boxes(high), high.minX() + 4.5, high.minY()
                    + GrandHall.DECK + 1.1, high.minZ() + 10.5), a + ": the galleries");
        }
        ClubhouseSite.Spot count = HideSpots.count(high);
        WalkGrid.Cell start = grid.at(count.x(), count.y(), count.z());
        assertNotNull(start, "the counting spot is a place to stand");
        int floor = grid.floor(start);
        ClubhousePlanner.Place3 post = HideSpots.post(high);
        WalkGrid.Point from = new WalkGrid.Point(post.x(), post.y(), post.z());
        assertEquals(HideSpots.ALL.stream().map(HideSpots.Spot::name).toList(), HideSpots.all(high).stream()
                .map(HideSpots.Spot::name).toList(), "the same eighteen, some of them elsewhere");
        for (HideSpots.Spot s : HideSpots.all(high)) {
            WalkGrid.Cell c = grid.at(HideSpots.point(high, s));
            assertNotNull(c, s.name() + " is a place a body stands in the tall box");
            assertFalse(c.seat(), s.name() + " is not a seat");
            assertEquals(floor, grid.floor(c), s.name() + " is reached on foot from the party floor");
            assertTrue(HideArea.contains(s.room().boxes(high), c.cx(), c.h(), c.cz()), s.name() + " is in its area");
            assertNotNull(new RegularWays(grid, null, null, null).route(from, RegularWays.centre(c), null),
                    s.name() + ": an NPC walks there from the post");
        }
        for (HideArea a : HideArea.values()) {
            for (WalkGrid.Cell c : HideNpcs.areaCells(grid, high, a.boxes(high))) {
                assertFalse(parlor.contains(c.cx(), c.h(), c.cz()) || attic.contains(c.cx(), c.h(), c.cz()),
                        a + ": an NPC looker never looks upstairs");
            }
        }
    }

    @Test
    void theSpotsAreWhereTheirNamesSay() {
        Box mini = ClubhousePlanner.miniWorld(BOX);
        Box pit = ClubhousePlanner.ballPitInside(BOX);
        for (HideSpots.Spot s : HideSpots.ALL) {
            WalkGrid.Point p = HideSpots.point(BOX, s);
            int x = (int) Math.floor(p.x());
            int z = (int) Math.floor(p.z());
            int i = x - BOX.minX();
            int k = z - BOX.minZ();
            switch (s.name()) {
                case "maze dead end", "maze corner" -> {
                    assertTrue(mini.contains(p.x(), p.y(), p.z()), s.name() + " is in the Mini World (small!)");
                    assertTrue(ClubhousePlanner.mazeCell(i, k), s.name() + " is one of the maze's little rooms");
                }
                case "doll's kitchen", "doll's living room" -> assertTrue(i >= ClubhousePlanner.HOUSE_X0
                        && i <= ClubhousePlanner.HOUSE_X1 && k > ClubhousePlanner.HOUSE_Z0
                        && k < ClubhousePlanner.HOUSE_Z1, s.name() + " is inside the doll's house");
                case "ball pit" -> assertTrue(pit.contains(p.x(), p.y(), p.z()), "in the ball pit");
                case "behind the toy counter" -> assertEquals(ClubhousePlanner.CABINET,
                        at(x, BOX.minY() + 1, z - 1), "the counter is in front of it");
                case "behind the bar" -> assertEquals(ClubhousePlanner.CABINET, at(BOX.minX() + 4, BOX.minY() + 1, z),
                        "the bar counter is between it and the room");
                default -> {
                }
            }
        }
    }

    private static WalkGrid.Point post() {
        ClubhousePlanner.Place3 p = HideSpots.post(BOX);
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    @Test
    void thePostTheCountAndTheStartAreOnThePartyFloorClearOfItsWays() {
        int floor = partyFloor();
        Box party = ClubhousePlanner.trophyInside(BOX);
        ClubhousePlanner.Place3 post = HideSpots.post(BOX);
        WalkGrid.Cell pc = GRID.at(post.x(), post.y(), post.z());
        assertNotNull(pc, "the post stands on the floor");
        assertEquals(floor, GRID.floor(pc));
        assertTrue(party.contains(post.x(), post.y(), post.z()));
        assertTrue(HideSpots.POST_X > ClubhousePlanner.DANCE_X1, "off the dance floor (kept for party games)");
        for (int gap : ClubhousePlanner.TRAMP_GAP_Z) {
            assertTrue(Math.abs(HideSpots.POST_Z - gap) >= 2, "clear of the way onto the trampoline");
        }
        for (double[] b : ClubhousePlanner.BALLOONS) {
            assertTrue(Math.hypot(b[0] - (HideSpots.POST_X + 0.5), b[1] - (HideSpots.POST_Z + 0.5)) > 1.2,
                    "clear of the balloons");
        }
        ClubhouseSite.Spot count = HideSpots.count(BOX);
        assertTrue(party.contains(count.x(), count.y(), count.z()));
        assertFalse(WalkGrid.free(at((int) Math.floor(count.x()), BOX.minY() + 1, (int) Math.floor(count.z()) - 1)),
                "the seeker faces the wall");
        assertFalse(WalkGrid.free(at((int) Math.floor(count.x()), BOX.minY() + 2, (int) Math.floor(count.z()) - 1)),
                "eyes to the wall, not an archway");
        assertEquals(180f, count.yaw(), "north, at it");
        ClubhouseSite.Spot start = HideSpots.start(BOX);
        WalkGrid.Cell sc = GRID.at(start.x(), start.y(), start.z());
        assertNotNull(sc);
        assertEquals(floor, GRID.floor(sc));
        for (HideArea a : HideArea.values()) {
            assertTrue(HideArea.contains(a.boxes(BOX), start.x(), start.y(), start.z()), "a stray goes back inside " + a);
        }
    }

    @Test
    void anNpcLookerHasThePartyRoomToLookIn() {
        for (HideArea a : HideArea.values()) {
            List<WalkGrid.Cell> cells = HideNpcs.areaCells(GRID, BOX, a.boxes(BOX));
            assertTrue(cells.size() > 150, a + ": somewhere to look, " + cells.size());
            for (WalkGrid.Cell c : cells) {
                assertFalse(c.seat());
                assertTrue(HideArea.contains(a.boxes(BOX), c.cx(), c.h(), c.cz()));
            }
        }
        Box mini = ClubhousePlanner.miniWorld(BOX);
        assertTrue(HideNpcs.areaCells(GRID, BOX, HideArea.PARTY.boxes(BOX)).stream()
                .anyMatch(c -> mini.contains(c.cx(), c.h(), c.cz())), "it looks in the Mini World too");
    }
}
