package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.LegacyBoxes;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 20's great house, the tall box's: the owner's fixed rule first ("The casino stuff has to stay in a secret space
 * though - I dont want kids in there"), then that nobody gets out, lost, stuck or hurt in it, whichever rooms are on, and
 * that everything the Clubhouse does has its place there. (The trophy hall is {@link TrophyHallTest}'s, the Parlor's
 * inside {@link HighParlorTest}'s, Christmas {@link ChristmasDecorTest}'s and {@link ChristmasFunDecorTest}'s.)
 */
class GreatHouseTest {

    private static final ClubhouseSettings S = ClubhouseSettings.defaults();
    private static final Box DOME = S.domeBox();
    private static final ClubhousePlanner.Rooms ALL = ClubhousePlanner.Rooms.BOTH;
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(DOME, ALL);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());

    private static String at(Map<Long, String> b, int i, int j, int k) {
        return b.get(RegularSpots.key(DOME.minX() + i, DOME.minY() + j, DOME.minZ() + k));
    }

    private static String at(int i, int j, int k) {
        return at(B, i, j, k);
    }

    private static boolean air(String s) {
        return s == null || s.contains("_carpet") || s.startsWith("minecraft:light[");
    }

    // ---- the fixed rule ----------------------------------------------------------------------------------------------

    /** No line of sight and no walk leads into the Parlor from anywhere, or out of the house, whichever rooms are on. */
    @Test
    void nothingShowsTheParlorAndNobodyGetsInOrOut() {
        for (Box box : List.of(DOME, S.highBox(), S.box(), S.oldBox())) {
            for (ClubhousePlanner.Rooms r : HouseCheck.combinations()) {
                HouseCheck c = new HouseCheck(box, r);
                String what = box.sizeY() + " x " + box.sizeZ() + ", " + r;
                assertEquals(List.of(), c.parlorSeenFrom(), what + ": seen into the Parlor from");
                assertEquals(List.of(), c.waysOut(), what);
            }
        }
        // the check sees a hole when there is one (as {@link ParlorLeakTest}'s eyes do)
        HouseCheck open = new HouseCheck(S.box(), ALL);
        open.put(5, ClubhousePlanner.UP_TOP, 42, "minecraft:glass");
        assertFalse(open.parlorSeenFrom().isEmpty(), "a pane in a lower box's ceiling, under its roof of glass");
    }

    /**
     * The way in is a book like every book round it, out of a child's play: nothing that answers a tap, no seat, no
     * hiding place and no figure within four and a half blocks; and whoever comes back stands before it.
     */
    @Test
    void theSecretBookLooksLikeItsNeighboursAndIsOutOfTheWay() {
        ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(DOME);
        int i = (int) Math.floor(book.x()) - DOME.minX();
        int j = (int) Math.round(book.y()) - DOME.minY();
        int k = (int) Math.floor(book.z()) - DOME.minZ();
        assertEquals(List.of(1, 8, 5), List.of(i, j, k), "what the father is told: world 6081 168 8549");
        for (int[] d : new int[][]{{0, 0}, {0, -1}, {0, 1}, {-1, 0}, {-1, 1}, {-1, -1}}) {
            assertEquals(ClubhousePlanner.BOOKS, at(i, j + d[0], k + d[1]), "a book among books");
        }
        assertNotEquals(ClubhousePlanner.BOOKS, at(i, j, k + 2), "second from the left: who faces it (west) has south on the"
                + " left, and there the case ends");
        assertNotEquals(ClubhousePlanner.BOOKS, at(i, j + 1, k), "its top row");
        awayFromPlay(SITE);
        ClubhouseSite.Spot back = ClubhousePlanner.parlorReturn(DOME);
        assertTrue(RegularSpots.standOn(B, (int) Math.floor(back.x()), (int) back.y(), (int) Math.floor(back.z())) >= 0);
        assertTrue(SITE.in(back.x(), back.y(), back.z()));
        assertTrue(Math.abs(back.z() - book.z()) < 0.01 && back.x() - book.x() < 3, "before its bookcase");
        // no regular shows it: whoever goes up leaves by the front door
        RegularWays ways = RegularWays.of(SITE, ALL);
        assertNotNull(ways.upFrom());
        assertEquals(ways.door().key(), ways.upFrom().key());
    }

    /**
     * The secret way in of every size of the house: four and a half blocks from whatever a child taps, sits on, hides at or
     * looks for (the owner: "I dont want kids in there"), and whoever comes back stands before it.
     */
    @Test
    void theSecretWayInIsOutOfTheWayInEverySize() {
        for (Box box : List.of(DOME, S.highBox(), S.box(), S.oldBox())) {
            ClubhouseSite site = ClubhousePlanner.plan(box);
            awayFromPlay(site);
            ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(box);
            ClubhouseSite.Spot back = ClubhousePlanner.parlorReturn(box);
            Map<Long, String> b = RegularSpots.blocks(site.plan());
            assertTrue(RegularSpots.standOn(b, (int) Math.floor(back.x()), (int) back.y(), (int) Math.floor(back.z())) >= 0);
            assertTrue(site.in(back.x(), back.y(), back.z()));
            assertTrue(Math.hypot(back.x() - book.x(), back.z() - book.z()) < 3, "before it");
        }
    }

    private static void awayFromPlay(ClubhouseSite site) {
        Box box = site.box();
        ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(box);
        List<Object[]> near = new ArrayList<>();
        for (List<ChristmasFunDecor.Place> l : List.of(ChristmasFunDecor.elves(box), ChristmasFunDecor.deerOwn(box),
                ChristmasFunDecor.deerSpare(box))) {
            for (ChristmasFunDecor.Place p : l) {
                near.add(new Object[]{p.name(), box.minX() + p.x(), box.minY() + p.y(), box.minZ() + p.z()});
            }
        }
        for (ClubhousePlanner.Seat s : ClubhousePlanner.seats(box)) {
            near.add(new Object[]{"a seat", s.x(), s.y(), s.z()});
        }
        for (HideNooks.Nook n : HideNooks.of(site, HideArea.CLUBHOUSE)) {
            near.add(new Object[]{n.name(), n.point().x(), n.point().y(), n.point().z()});
        }
        for (HideSpots.Spot h : HideSpots.all(box)) {
            near.add(new Object[]{h.name(), box.minX() + h.i() + 0.5, box.minY() + 1.0, box.minZ() + h.k() + 0.5});
        }
        for (int n = 0; n < 16; n++) {
            double[] at = ChristmasDecor.presentAt(box, n, 16);
            near.add(new Object[]{"a present", box.minX() + at[0], box.minY() + (ClubhousePlanner.high(box) ? 6.0 : 1.0), box.minZ() + at[1]});
        }
        int[] juke = ClubhousePlanner.jukebox(box);
        int[] pot = ClubhousePlanner.pot(box);
        near.add(new Object[]{"the jukebox", juke[0] + 0.5, (double) juke[1], juke[2] + 0.5});
        near.add(new Object[]{"the Feast Pot", pot[0] + 0.5, (double) pot[1], pot[2] + 0.5});
        for (int[] c : ClubhousePlanner.trophyFrames(box)) {
            near.add(new Object[]{"a record", c[0] + 0.5, (double) c[1], c[2] + 0.5});
        }
        int[] stand = ClubhousePlanner.stand(box);
        near.add(new Object[]{"the shrink bottle", stand[0] + 0.5, (double) stand[1], stand[2] + 0.5});
        for (int[] c : ClubhousePlanner.barShelves(box)) {
            near.add(new Object[]{"a silly drink", c[0] + 0.5, (double) c[1], c[2] + 0.5});
        }
        for (Object[] n : near) {
            double far = Math.sqrt(Math.pow((double) n[1] - book.x(), 2) + Math.pow((double) n[2] - book.y() - 0.5, 2)
                    + Math.pow((double) n[3] - book.z(), 2));
            boolean under = ClubhousePlanner.high(box) && (double) n[2] < box.minY() + GrandHall.DECK; // the bar is under the floor it is on
            assertTrue(far >= 4.5 || under, n[0] + " is " + far + " from the secret way in, " + box.describe());
        }
    }

    /** The way to the trophy hall (the Mini World's tiny door and back) never passes the Parlor. */
    @Test
    void theWayToTheTrophyHallNeverPassesTheParlor() {
        Box parlor = ClubhousePlanner.parlorInside(DOME);
        for (ClubhouseSite.Spot s : List.of(ClubhousePlanner.secretArrival(DOME), ClubhousePlanner.secretReturn(DOME))) {
            assertFalse(parlor.contains(s.x(), s.y(), s.z()));
            assertTrue(SITE.in(s.x(), s.y(), s.z()));
        }
        assertTrue(ClubhousePlanner.miniWorld(DOME).contains(ClubhousePlanner.secretReturn(DOME).x(),
                ClubhousePlanner.secretReturn(DOME).y(), ClubhousePlanner.secretReturn(DOME).z()));
    }

    // ---- nobody lost, stuck or hurt ----------------------------------------------------------------------------------

    @Test
    void litWholeAndNoPlaceToBeLostOrStuckInWhicheverRoomsAreOn() {
        for (Box box : List.of(DOME, S.highBox(), S.box(), S.oldBox())) {
            for (ClubhousePlanner.Rooms r : HouseCheck.combinations()) {
                HouseCheck c = new HouseCheck(box, r);
                String what = box.sizeY() + " x " + box.sizeZ() + ", " + r;
                assertEquals(List.of(), c.dark(), what + ": dark places a mob could stand in");
                assertEquals(List.of(), c.lost(), what + ": places to stand that count as outside");
                assertEquals(List.of(), c.loose(), what);
                if (ClubhousePlanner.high(box)) {
                    assertEquals(List.of(), c.turned(), what + ": blocks the game would turn");
                }
            }
        }
    }

    /**
     * Wherever somebody small gets to, somebody whole has room, so growing back sticks nobody. The kid race's own table
     * (under its unseen lid) and the record frames' boxes are a block high and hold things, as in every house before.
     */
    @Test
    void nobodyIsStuckGrowingBack() {
        Set<String> known = new HashSet<>();
        for (int i = ClubhousePlanner.KID_TRACK_X0; i < ClubhousePlanner.KID_TRACK_X0 + 3; i++) {
            for (int k = ClubhousePlanner.KID_TRACK_Z0; k < ClubhousePlanner.KID_TRACK_Z0 + 8; k++) {
                known.add(i + "," + k + " at 2.0");
            }
        }
        for (int[] f : ClubhousePlanner.trophyFrames(DOME)) {
            known.add((f[0] - DOME.minX()) + "," + (f[2] - DOME.minZ()) + " at 7.0");
        }
        for (ClubhousePlanner.Rooms r : List.of(ALL, new ClubhousePlanner.Rooms(true, false),
                new ClubhousePlanner.Rooms(false, true))) {
            List<String> tight = new HouseCheck(DOME, r).tight();
            tight.removeIf(t -> known.contains(t.substring(0, t.indexOf(" has"))));
            assertEquals(List.of(), tight, r.toString());
        }
    }

    /** Up either stair without a jump, all round upstairs, over the skywalk, and down the slide into the ball pit. */
    @Test
    void theStairsTheWalkRoundAndTheSlide() {
        for (int side = 0; side < 2; side++) {
            for (int n = 0; n < 5; n++) {
                for (int m = GrandHall.STAIR_X0; m <= GrandHall.STAIR_X1; m++) {
                    int i = side == 0 ? m : 31 - m;
                    String step = at(i, n + 1, GrandHall.STAIR_Z0 + n);
                    assertTrue(step.contains("_stairs[facing=south,half=bottom"), "step " + n + ": " + step);
                    for (int up = n + 2; up <= n + 4; up++) {
                        assertTrue(air(at(i, up, GrandHall.STAIR_Z0 + n)), "head room over step " + n + " at " + up);
                    }
                }
            }
        }
        Set<HouseCheck.Top> walked = new HouseCheck(DOME, ALL).climbed();
        for (int[] p : new int[][]{{4, 10}, {27, 10}, {12, 2}, {8, 28}, {23, 28}, {16, 29}, {16, 31}, {16, 40}, {16, 60},
                {13, 53}, {9, 54}, {5, 52}}) {
            assertTrue(walked.stream().anyMatch(t -> t.x() == p[0] && t.z() == p[1]), "walked: " + p[0] + "," + p[1]);
        }
        Box walk = KidsWing.walk(DOME);
        for (int k = 32; k <= 60; k++) { // its rails: two a side but where the slide goes down, and nothing low overhead
            boolean slide = k == KidsWing.SLIDE_Z[0] || k == KidsWing.SLIDE_Z[1];
            assertEquals(!slide, at(KidsWing.SKY_X0, 6, k) != null && at(KidsWing.SKY_X0, 6, k).contains("_fence"), "row " + k);
            assertTrue(at(KidsWing.SKY_X1, 6, k).contains("_fence"), "row " + k);
            for (int i = 14; i <= 17; i++) {
                assertNull(at(i, 6, k), "a clear road");
                assertNull(at(i, 7, k), "a clear road");
            }
        }
        for (int k : KidsWing.SLIDE_Z) { // a clear way down for a grown-up too, on both of its rows
            for (int n = 0; n < 5; n++) {
                assertTrue(at(12 - n, 5 - n, k).contains("_stairs[facing=east,half=bottom"), "the slide, row " + k);
                for (int up = 6 - n; up <= 8 - n; up++) {
                    assertTrue(air(at(12 - n, up, k)), "nothing hangs over the slide: " + (12 - n) + "," + up + "," + k + " "
                            + at(12 - n, up, k));
                }
            }
        }
        for (List<Box> room : List.of(ClubhousePlanner.arcadeBoxes(DOME), ClubhousePlanner.trophyBoxes(DOME))) {
            for (Box b : room) {
                assertFalse(b.intersects(walk), "the skywalk is a room of its own: " + b);
            }
        }
    }

    // ---- rooms switched off ------------------------------------------------------------------------------------------

    /** A room that is off leaves whole wall: no archway, no balcony, no road, no gate (the skywalk needs both). */
    @Test
    void aRoomThatIsOffLeavesWholeWall() {
        for (boolean arcade : new boolean[]{true, false}) {
            for (boolean party : new boolean[]{true, false}) {
                ClubhouseSite site = ClubhousePlanner.plan(DOME, new ClubhousePlanner.Rooms(arcade, party));
                Map<Long, String> b = RegularSpots.blocks(site.plan());
                for (int i = 1; i <= 30; i++) {
                    for (int j = 1; j <= 13; j++) {
                        String s = at(b, i, j, 31);
                        boolean west = i <= 15;
                        boolean on = west ? arcade : party;
                        boolean gate = i >= 14 && i <= 17;
                        if (gate && j > GrandHall.DECK ? !(arcade && party) : !on) {
                            assertTrue(s != null && HouseCheck.stopsSight(s), arcade + " " + party + ": wall at " + i + ","
                                    + j + ": " + s);
                        }
                    }
                }
                int a = GrandHall.ARCH_ARCADE_X0 + 2;
                assertEquals(arcade, air(at(b, a, 2, 31)), "the way to the Arcade Room");
                assertEquals(party, air(at(b, 31 - a, 2, 31)), "the way to the Party Room");
                assertEquals(arcade, ClubhousePlanner.PATH_ARCADE.equals(at(b, 10, 1, 24)), "its road");
                assertEquals(party, ClubhousePlanner.PATH_TROPHY.equals(at(b, 21, 1, 24)), "its road");
                assertEquals(arcade && party, at(b, 14, 5, 45) != null, "the skywalk");
                assertTrue(site.podium().size() == 3 && site.in(site.podium().get(0).x(), site.podium().get(0).y(),
                        site.podium().get(0).z()), "\"Photo time!\" has a place without the trophy hall");
            }
        }
    }

    // ---- everything the Clubhouse does ----------------------------------------------------------------------------------

    /** The way behind the bar is open at both its ends, so nobody small is shut in there or has to go all the way round. */
    @Test
    void theBarIsOpenAtBothEnds() {
        WalkGrid grid = WalkGrid.of(SITE.plan());
        for (int k : new int[]{GrandHall.BAR_Z0 - 1, GrandHall.BAR_Z1 + 1}) {
            for (int i = 2; i <= 5; i++) {
                assertNotNull(grid.at(DOME.minX() + i + 0.5, DOME.minY() + 1, DOME.minZ() + k + 0.5), i + "," + k);
            }
        }
    }

    /** Whether nothing whole stands between two points (offsets). */
    private static boolean clear(double[] a, double[] c) {
        int steps = (int) (Math.hypot(Math.hypot(c[0] - a[0], c[1] - a[1]), c[2] - a[2]) / 0.05);
        for (int n = 0; n < steps; n++) {
            double t = (double) n / steps;
            if (HouseCheck.stopsSight(at((int) Math.floor(a[0] + (c[0] - a[0]) * t), (int) Math.floor(a[1] + (c[1] - a[1])
                    * t), (int) Math.floor(a[2] + (c[2] - a[2]) * t)))) {
                return false;
            }
        }
        return true;
    }

    /** What a four-year-old sees as she comes in: the toy castle, both rooms' pictures, the results over them. */
    @Test
    void fromEveryArrivalSpotTheWaysAreSeen() {
        assertEquals(16, SITE.spawns().size());
        WallBoards.Wall results = WallBoards.generated(WallBoards.RESULTS, DOME);
        for (ClubhouseSite.Spot s : SITE.spawns()) {
            assertEquals(0f, s.yaw(), "looking south, down the hall");
            double[] eye = {s.x() - DOME.minX(), 1 + 1.05, s.z() - DOME.minZ()}; // a small child's
            for (boolean arcade : new boolean[]{true, false}) {
                ClubhousePlanner.Place3 sign = ClubhousePlanner.door(DOME, arcade);
                assertTrue(clear(eye, new double[]{sign.x() - DOME.minX(), sign.y() - DOME.minY(), sign.z() - DOME.minZ()}),
                        "the picture of the " + (arcade ? "Arcade" : "Party") + " Room from " + s);
            }
            assertTrue(clear(eye, new double[]{16, 2, 23.9}), "the toy castle from " + s);
            assertTrue(clear(eye, new double[]{16, results.y() - DOME.minY() + 2, results.z() - DOME.minZ()}),
                    "the results from " + s);
        }
    }

    /**
     * The pictures at the bar, the mirror and the cave to the cups hang in free air, over every head, each seen from where it
     * is looked for: the first two from every arrival spot, the cup by whoever comes down the Mini World's road.
     */
    @Test
    void thePicturesHangFreeAndAreSeen() {
        List<WaySigns.Sign> signs = WaySigns.of(DOME, ALL);
        assertEquals(List.of(WaySigns.BAR, WaySigns.DRESS, WaySigns.CUPS, WaySigns.CUPS_PATH, WaySigns.CUPS_DOOR), signs.stream().map(WaySigns.Sign::what).toList());
        for (WaySigns.Sign s : signs) {
            double x = s.at().x() - DOME.minX();
            double y = s.at().y() - DOME.minY();
            double z = s.at().z() - DOME.minZ();
            double half = s.model().scale() * s.size() / 2;
            double yaw = Math.toRadians(s.at().yaw());
            for (double along = -half; along <= half + 0.01; along += half / 3) {
                for (double up = -half; up <= half + 0.01; up += half / 3) {
                    int i = (int) Math.floor(x + along * Math.cos(yaw));
                    int j = (int) Math.floor(y + up);
                    int k = (int) Math.floor(z + along * Math.sin(yaw));
                    assertTrue(air(at(i, j, k)), "free: " + s + " " + at(i, j, k));
                }
            }
            boolean cups = s.what().equals(WaySigns.CUPS);
            assertTrue(y - half > (cups ? 1 + 2.1 : s.what().startsWith(WaySigns.CUPS) ? 1 + 2.4 : 1 + 3.1), "over the head of whoever jumps under it (or walks into the"
                    + " cave): " + s);
            if (s.what().equals(WaySigns.CUPS_PATH)) { // the way to the trophy hall is seen from the party
                for (double[] from : new double[][]{{18.6, 41.5}, {20.5, 38.5}, {21.5, 34.5}, {19.5, 32.5}, {23.5, 36.5}}) {
                    assertTrue(clear(new double[]{from[0], 1 + 1.05, from[1]}, new double[]{x, y, z - 0.1}), "the first cup from "
                            + from[0] + "," + from[1]);
                }
                assertEquals(180f, s.at().yaw(), "its face to the dance floor");
                continue;
            }
            if (s.what().equals(WaySigns.CUPS_DOOR)) {
                for (double k = 44.5; k < 51; k++) {
                    assertTrue(clear(new double[]{18, 1 + 1.05, k}, new double[]{x, y, z}), "the second all along the path");
                }
                continue;
            }
            if (cups) {
                for (int[] c : KidsWing.ROAD_AT) {
                    if (c[1] == ClubhousePlanner.CAVE_Z) {
                        assertTrue(clear(new double[]{c[0] + 0.9, 1 + 0.6, c[1] + 0.5}, new double[]{x, y, z}), "from the road");
                    }
                }
                continue;
            }
            int inView = 0;
            for (ClubhouseSite.Spot from : SITE.spawns()) {
                double[] eye = {from.x() - DOME.minX(), 1 + 1.05, from.z() - DOME.minZ()};
                assertTrue(clear(eye, new double[]{x, y, z}), "seen from every arrival spot: " + s);
                double toX = eye[0] - x;
                double toZ = eye[2] - z;
                double facing = (-Math.sin(yaw) * toX + Math.cos(yaw) * toZ) / Math.hypot(toX, toZ);
                assertTrue(facing > 0.6, "its face, not its edge: " + s + " from " + from);
                double aside = Math.toDegrees(Math.atan2(Math.abs(toX), -toZ)); // everybody arrives looking south
                inView += aside < 50 ? 1 : 0;
                assertTrue(aside < 50 || eye[2] > 5, "in view from the front door: " + s + " from " + from + ": " + aside);
            }
            assertTrue(inView >= 11, "in view as they arrive, without turning: " + s + ": " + inView);
        }
        assertEquals(List.of(WaySigns.BAR, WaySigns.DRESS), WaySigns.of(DOME, new ClubhousePlanner.Rooms(true, true, false,
                true)).stream().map(WaySigns.Sign::what).toList(), "no trophy hall, no cup");
        assertEquals(List.of(), WaySigns.of(S.box(), ALL), "a lower house has none");
        assertEquals("door_party", WaySigns.archway(DOME, false).name(), "the cups are not in the Party Room");
        assertEquals("door_party", WaySigns.archway(S.box(), false).name());
        assertEquals("door_trophy", WaySigns.archway(S.oldBox(), false).name(), "a small wing still has its cups there");
        assertEquals("door_trophy", WaySigns.archway(null, false).name(), "a room the owner built");
        assertEquals("door_arcade", WaySigns.archway(DOME, true).name());
    }

    @Test
    void everyThingToUseIsWhereItsCodeLooksForIt() {
        int[] j = ClubhousePlanner.jukebox(DOME);
        assertEquals(ClubhousePlanner.JUKEBOX, B.get(RegularSpots.key(j[0], j[1], j[2])), "the jukebox");
        assertTrue(air(B.get(RegularSpots.key(j[0] - 1, j[1], j[2]))), "its face free, to the west");
        int[] p = ClubhousePlanner.pot(DOME);
        assertEquals(ClubhousePlanner.CLOTH, B.get(RegularSpots.key(p[0], p[1] - 1, p[2])), "the Feast Pot on its cloth");
        assertNull(B.get(RegularSpots.key(p[0], p[1], p[2])));
        Set<List<Integer>> plates = new HashSet<>();
        for (int[] c : ClubhousePlanner.feastCells(DOME)) {
            String table = B.get(RegularSpots.key(c[0], c[1] - 1, c[2])); // (or on the board over the tent between the chairs)
            assertTrue(ClubhousePlanner.CLOTH.equals(table) || MouseHoles.TABLE_TOP.equals(table), "a plate on a table: " + table);
            assertNull(B.get(RegularSpots.key(c[0], c[1], c[2])), "in the air over it");
            assertTrue(plates.add(List.of(c[0], c[1], c[2])));
        }
        assertEquals(20, plates.size());
        for (int[] f : ClubhousePlanner.trophyFrames(DOME)) {
            assertNull(B.get(RegularSpots.key(f[0], f[1], f[2])), "a record's frame hangs in air");
            assertTrue(HouseCheck.stopsSight(B.get(RegularSpots.key(f[0] + 1, f[1], f[2]))), "on a whole wall");
            assertTrue(RegularSpots.standOn(B, f[0] - 2, DOME.minY() + GrandHall.DECK + 1, f[2]) >= 0, "and is walked up to");
        }
        for (int[] s : ClubhousePlanner.barShelves(DOME)) {
            assertEquals(ClubhousePlanner.shelf("east"), B.get(RegularSpots.key(s[0], s[1], s[2])), "a silly drink's shelf");
            assertTrue(RegularSpots.standOn(B, s[0] + 1, DOME.minY() + 1, s[2]) >= 0, "a child stands before it");
        }
        int[] stand = ClubhousePlanner.stand(DOME);
        assertEquals(ClubhousePlanner.shelf("north"), B.get(RegularSpots.key(stand[0], stand[1], stand[2])), "tiny-you");
        assertTrue(RegularSpots.standOn(B, stand[0], stand[1], stand[2] - 1) >= 0);
        List<ClubhousePlanner.Prop> decor = ClubhousePlanner.decor(DOME, ALL);
        ClubhousePlanner.Prop bottle = decor.stream().filter(d -> d.key().equals("party.stand.bottle")).findFirst()
                .orElseThrow();
        for (ClubhousePlanner.Prop d : decor) {
            if (d.key().startsWith("party.balloon.")) {
                assertTrue(Math.hypot(d.x() - bottle.x(), d.z() - bottle.z()) > 0.6 || d.y() > stand[1] + 2.4, "no balloon in"
                        + " the way of the bottle: " + d);
            }
        }
        assertEquals(ClubhousePlanner.CABINETS, ClubhousePlanner.cabinets(DOME).size());
        for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(DOME)) {
            int x = (int) Math.floor(c.x());
            int z = (int) Math.floor(c.z());
            int out = c.yaw() > 0 ? -1 : 1;
            assertEquals(ClubhousePlanner.MAT, B.get(RegularSpots.key(x, DOME.minY(), z)), "a cabinet's mat");
            for (int d = 0; d <= 2; d++) {
                for (int up = 1; up <= 2; up++) {
                    assertTrue(air(B.get(RegularSpots.key(x + out * d, DOME.minY() + up, z))), "a cabinet and two steps"
                            + " before it: " + c);
                }
            }
        }
        for (Object[] seats : new Object[][]{{"main", ClubhousePlanner.seats(DOME), 30}, {"Arcade", ClubhousePlanner.arcadeSeats(
                DOME), 7}, {"Party", ClubhousePlanner.trophySeats(DOME), 4}, {"Parlor", ClubhousePlanner.parlorSeats(DOME), 32}}) {
            @SuppressWarnings("unchecked") List<ClubhousePlanner.Seat> all = (List<ClubhousePlanner.Seat>) seats[1];
            assertEquals(seats[2], all.size(), "seats: " + seats[0]);
            for (ClubhousePlanner.Seat s : all) {
                String b = B.get(RegularSpots.key((int) Math.floor(s.x()), (int) Math.floor(s.y()), (int) Math.floor(s.z())));
                assertTrue(b != null && (b.contains("_stairs[") || b.contains("_slab[")), "a seat under the cushion: " + s);
            }
        }
        ClubhouseSite.Spot count = HideSpots.count(DOME);
        assertTrue(HouseCheck.stopsSight(B.get(RegularSpots.key((int) Math.floor(count.x()), (int) count.y() + 1,
                (int) Math.floor(count.z()) - 1))), "the looker counts facing a wall");
        Box tramp = ClubhousePlanner.trampoline(DOME);
        for (int x = tramp.minX(); x <= tramp.maxX(); x++) {
            for (int z = tramp.minZ(); z <= tramp.maxZ(); z++) {
                assertEquals(ClubhousePlanner.SLIME, B.get(RegularSpots.key(x, DOME.minY(), z)));
                for (int y = 1; y <= 6; y++) {
                    assertNull(B.get(RegularSpots.key(x, DOME.minY() + y, z)), "six clear blocks to bounce in");
                }
            }
        }
        int[] lintel = ClubhousePlanner.miniLintel(DOME);
        assertEquals(ClubhousePlanner.ARCH, B.get(RegularSpots.key(lintel[0], lintel[1], lintel[2])), "the shrinking is on");
    }

    /** Each board on its own framed blue panel, a solid wall, with clear air before it. */
    @Test
    void everyBoardHasItsPanel() {
        for (String which : List.of(WallBoards.RESULTS, WallBoards.FAME, WallBoards.PLAYING, WallBoards.STATS)) {
            WallBoards.Wall w = WallBoards.generated(which, DOME);
            double yaw = Math.toRadians(w.yaw());
            int dx = (int) Math.round(-Math.sin(yaw));
            int dz = (int) Math.round(Math.cos(yaw));
            for (double along = -w.width() / 2; along <= w.width() / 2; along += 0.5) {
                for (double up = 0; up < w.height(); up += 0.5) {
                    int x = (int) Math.floor(w.x() + along * Math.abs(dz) - 0.2 * dx);
                    int y = (int) Math.floor(w.y() + up);
                    int z = (int) Math.floor(w.z() + along * Math.abs(dx) - 0.2 * dz);
                    assertEquals(GrandHall.DEEP, B.get(RegularSpots.key(x, y, z)), which + " on its panel");
                    assertNull(B.get(RegularSpots.key(x + dx, y, z + dz)), which + ": nothing before it");
                }
            }
        }
        assertEquals(WallBoards.generated(WallBoards.PLAYING, S.mainBox()), WallBoards.generated(WallBoards.PLAYING, S.box()),
                "a lower box's boards hang in its main room, whichever box is asked for");
    }

    // ---- saves ---------------------------------------------------------------------------------------------------------

    /** Together the regions are the whole box, so nothing of a save of the rooms before is left standing in the walls. */
    @Test
    void theRegionsCoverTheHouseAndASaveKeepsWhatItCovers() {
        Map<String, Box> regions = ClubhousePlanner.regions(DOME, ALL);
        assertEquals(List.of("hall.v20", "arcade.v20", "party.v20", "skywalk", "parlor.v20", "secret.attic"),
                List.copyOf(regions.keySet()));
        for (int x = DOME.minX(); x <= DOME.maxX(); x++) {
            for (int y = DOME.minY(); y <= DOME.maxY(); y++) {
                for (int z = DOME.minZ(); z <= DOME.maxZ(); z++) {
                    int px = x;
                    int py = y;
                    int pz = z;
                    assertTrue(regions.values().stream().anyMatch(r -> r.contains(px, py, pz)), x + "," + y + "," + z);
                }
            }
        }
        // a save of the tall rooms before: gold where a room was, and gold in his trophy hall
        Box attic = regions.get("secret.attic");
        java.util.function.Function<int[], String> his = p -> p[0] == attic.minX() + 3 && p[1] == attic.minY() + 1
                && p[2] == attic.minZ() + 3 || p[0] == DOME.minX() + 16 && p[1] == DOME.minY() + 2 && p[2] == DOME.minZ()
                + 13 || p[0] == DOME.minX() + 20 && p[1] == DOME.minY() + 12 && p[2] == DOME.minZ() + 50
                ? "minecraft:gold_block" : null;
        String text = ClubSave.text(ClubSave.snapshot(DOME, his), "x", List.of("main", "arcade", "trophy", "parlor.high",
                "secret.attic"));
        Map<Long, String> merged = RegularSpots.blocks(ClubSave.merged(ClubSave.read(text, DOME), SITE.plan(), regions));
        int gold = 0;
        for (Map.Entry<Long, String> e : merged.entrySet()) {
            gold += "minecraft:gold_block".equals(e.getValue()) && !"minecraft:gold_block".equals(B.get(e.getKey())) ? 1 : 0;
        }
        assertEquals(1, gold, "only what he put in his trophy hall is still his");
        for (BlockOp op : SITE.plan().ops()) {
            if (!attic.contains(op.x(), op.y(), op.z())) {
                assertEquals(SITE.plan().blockOf(op), merged.get(RegularSpots.key(op.x(), op.y(), op.z())), "the new house");
            }
        }
        // and a save of this house is kept whole
        String now = ClubSave.text(SITE.plan(), SITE.plan().hash(), regions.keySet());
        assertEquals(SITE.plan().hash(), ClubSave.merged(ClubSave.read(now, DOME), SITE.plan(), regions).hash());
    }

    /** The planner is pure: a box at another corner is the same house. */
    @Test
    void theSameHouseAnywhere() {
        Box c = LegacyBoxes.clubhouse();
        Box there = Box.sized(c.minX(), c.minY(), c.minZ(), 32, ClubhousePlanner.DOME_Y, ClubhouseSettings.SIZE_Z);
        assertEquals(TrophyHallTest.DOME_HASH, ClubhousePlanner.plan(there).plan().hash());
        assertEquals(SITE.plan().ops().size(), ClubhousePlanner.plan(there).plan().ops().size());
    }
}
