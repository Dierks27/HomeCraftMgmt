package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 20's children's wing ({@link KidsWing}): a booth of its own colour behind every cabinet, the toadstool round the Mini
 * World's door, the brick road to the cave, the lamp flowers, the doll's house's rooms; and that nobody climbs or bounces to
 * where they shouldn't be. (That it is lit, whole and holds nobody fast is {@link GreatHouseTest}'s.)
 */
class KidsWingTest {

    private static final Box BOX = ClubhouseSettings.defaults().domeBox();
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX, ClubhousePlanner.Rooms.BOTH);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final Set<HouseCheck.Top> CLIMBED = new HouseCheck(BOX, ClubhousePlanner.Rooms.BOTH).climbed();

    private static String at(int i, int j, int k) {
        return B.get(RegularSpots.key(BOX.minX() + i, BOX.minY() + j, BOX.minZ() + k));
    }

    private static boolean air(String s) {
        return s == null || s.contains("_carpet") || s.startsWith("minecraft:light[");
    }

    /** Whether a hiding place is dug there: its picture shows the wall that was. */
    private static boolean dug(int i, int j, int k) {
        return HideFurniture.ALL.stream().flatMap(p -> p.edits.stream()).anyMatch(e -> e.i() == i && e.j() == j && e.k() == k);
    }

    /** "The pink one": each cabinet's wall has a colour, never its neighbour's, and a lamp over the machine. */
    @Test
    void everyCabinetHasABoothOfItsOwnColour() {
        List<ClubhousePlanner.Place3> all = ClubhousePlanner.cabinets(BOX);
        Set<String> colours = new HashSet<>();
        for (ClubhousePlanner.Place3 c : all) {
            int i = c.yaw() > 0 ? 15 : 0;
            int k = (int) Math.floor(c.z()) - BOX.minZ();
            String mine = at(i, 1, k);
            colours.add(mine);
            for (int d = -1; d <= 1; d++) {
                for (int j = 1; j <= 3; j++) {
                    if (d == 0 && j == 3) {
                        assertEquals(15, ClubhousePlanner.lightOf(at(i, j, k)), "a lamp over the machine");
                    } else if (!dug(i, j, k + d)) {
                        assertEquals(mine, at(i, j, k + d));
                    }
                }
            }
            for (ClubhousePlanner.Place3 o : all) {
                if (o.x() == c.x() && Math.abs(o.z() - c.z()) == 3) {
                    assertNotEquals(mine, at(i, 1, (int) Math.floor(o.z()) - BOX.minZ()), "not its neighbour's: " + c);
                }
            }
        }
        assertTrue(colours.size() >= 6, colours.toString());
    }

    /** Turned round to the hall, each room still shows its own walls: never the back of the green's hills or of the roses. */
    @Test
    void eachRoomsWallToTheHallIsItsOwn() {
        for (int j = 1; j <= GrandHall.DECK; j++) {
            for (int i = 1; i <= 6; i++) {
                String s = at(i, j, 31);
                assertTrue(dug(i, j, 31) || HouseCheck.stopsSight(s) && (s.contains("concrete") || s.contains("froglight")), "the Arcade Room's: "
                        + i + "," + j + " " + s);
                assertTrue(!dug(i, j, 31) || !dug(i, j, GrandHall.CORNER_Z), "one whole wall is left at " + i + "," + j);
                assertTrue(dug(i, j, GrandHall.CORNER_Z) || HouseCheck.stopsSight(at(i, j, GrandHall.CORNER_Z)), "the green's, on its own side");
                String party = at(31 - i, j, 31);
                assertTrue(dug(31 - i, j, 31) || party.contains("lime") || party.equals(KidsWing.SKY) || party.equals(KidsWing.CLOUD),
                        "hills and sky behind the trampoline: " + (31 - i) + "," + j + " " + party);
                assertTrue(HouseCheck.stopsSight(at(31 - i, j, GrandHall.CORNER_Z)), "the roses', on its own side");
            }
        }
        Set<String> pit = new HashSet<>();
        for (int k = 50; k <= 61; k++) {
            pit.add(at(0, 2, k));
        }
        assertTrue(pit.size() >= 7, "a rainbow behind the balls: " + pit);
    }

    /** The road is one unbroken line of bricks from the side door's sill to the cave's mouth, walked without a step. */
    @Test
    void theBrickRoadLeadsFromTheSideDoorToTheCave() {
        int[][] road = KidsWing.ROAD_AT;
        int[] door = ClubhousePlanner.MINI_SIDE_DOOR;
        assertEquals(1, Math.abs(road[0][0] - door[0]) + Math.abs(road[0][1] - door[1]), "from the side door");
        int[] end = road[road.length - 1];
        assertTrue(end[0] == ClubhousePlanner.CAVE_X1 + 1 && end[1] == ClubhousePlanner.CAVE_Z, "to the cave's mouth");
        WalkGrid grid = WalkGrid.of(SITE.plan());
        int lamps = 0;
        for (int n = 0; n < road.length; n++) {
            if (n > 0) {
                assertEquals(1, Math.abs(road[n][0] - road[n - 1][0]) + Math.abs(road[n][1] - road[n - 1][1]), "brick " + n);
            }
            String brick = at(road[n][0], 0, road[n][1]);
            assertTrue(brick.contains("yellow_concrete") || brick.contains("orange_concrete") || ClubhousePlanner.lightOf(
                    brick) == 15, brick);
            lamps += ClubhousePlanner.lightOf(brick) == 15 ? 1 : 0;
            for (int j = 1; j <= 3; j++) {
                assertTrue(air(at(road[n][0], j, road[n][1])), "nothing on it");
            }
            assertTrue(grid.at(BOX.minX() + road[n][0] + 0.5, BOX.minY() + 1, BOX.minZ() + road[n][1] + 0.5) != null);
        }
        assertTrue(lamps >= 5, "lit all along");
    }

    /**
     * By walking, hopping and falling, at any size, nobody gets onto a hedge, the giant toadstool, a lamp flower, a rail or a
     * roof: not in the Mini World, not from its castle, the doll's house, the skywalk or the slide.
     */
    @Test
    void nobodyClimbsWhereTheyShouldNot() {
        assertTrue(CLIMBED.size() > 1500, "a walk of the whole house: " + CLIMBED.size());
        List<String> bad = new ArrayList<>();
        for (HouseCheck.Top t : CLIMBED) {
            if (t.z() < 32) {
                continue;
            }
            String under = at(t.x(), (int) Math.ceil(t.h() - 1e-9) - 1, t.z());
            String id = under == null ? "" : ClubhousePlanner.id(under);
            if (t.x() <= 18 && t.x() >= 17 && t.z() >= 55 && t.z() <= 61 && t.h() == 1) {
                continue; // the secret garden's own floor
            }
            boolean flower = id.endsWith("bamboo_block") || t.h() > 3 && t.x() <= 24 && t.x() >= 19 && t.z() > 42;
            if (id.endsWith("azalea") || id.endsWith("moss_block") || id.endsWith("mushroom_block") || id.endsWith("_fence")
                    || flower || t.h() > 7.2) {
                bad.add(t + " on " + under);
            }
        }
        assertEquals(List.of(), bad);
    }

    /** Down the slide between two sides: from the chute nobody steps over them but into the balls, and it is a way down only. */
    @Test
    void theSlidesSidesHoldWhoeverGoesDown() {
        for (int n = 0; n < 4; n++) {
            int i = 12 - n;
            for (int k : new int[]{KidsWing.SLIDE_Z[0] - 1, KidsWing.SLIDE_Z[1] + 1}) {
                assertTrue(HouseCheck.stopsSight(at(i, 5 - n, k)), "a side at step " + n);
                assertTrue(at(i, 6 - n, k) != null, "higher than the step");
            }
        }
        for (int k : KidsWing.SLIDE_Z) {
            assertTrue(ClubhousePlanner.ballPitInside(BOX).contains(BOX.minX() + 7 + 0.5, BOX.minY() + 1, BOX.minZ() + k + 0.5),
                    "its foot is in the ball pit");
        }
    }

    /** The highest bounce, with a jump's worth over it, ends well under the skywalk, the toadstool's cap and the balcony. */
    @Test
    void aBounceReachesNothing() {
        Box t = ClubhousePlanner.trampoline(BOX);
        for (int x = t.minX() - 5; x <= t.maxX(); x++) {
            for (int z = t.minZ() - 1; z <= t.maxZ() + 5; z++) {
                for (int y = 3; y <= 1 + PartyRoom.CAP; y++) {
                    int i = x - BOX.minX();
                    int k = z - BOX.minZ();
                    if (k < 32 || i > 30) {
                        continue;
                    }
                    assertTrue(air(at(i, y, k)), "nothing to land on: " + i + "," + y + "," + k + " " + at(i, y, k));
                }
            }
        }
    }

    /** The toadstool's cap is round and closed over the door, its white spots a few; the way under it stays two high. */
    @Test
    void theToadstoolStandsRoundTheDoor() {
        int x = KidsWing.MINI_DOOR[0];
        int z = KidsWing.MINI_DOOR[1];
        int caps = 0;
        int spots = 0;
        for (int i = -3; i <= 3; i++) {
            for (int out = -1; out <= 1; out++) {
                for (int j = 5; j <= 7; j++) {
                    String s = at(x + i, j, z + out);
                    caps += ClubhousePlanner.CAP.equals(s) ? 1 : 0;
                    spots += KidsWing.CLOUD.equals(s) ? 1 : 0;
                    assertEquals(s == null, at(x - i, j, z + out) == null, "as wide on both sides");
                }
            }
        }
        assertTrue(caps >= 25 && spots >= 5 && spots <= 10, caps + " red, " + spots + " white");
        for (int out = -1; out <= 1; out++) {
            assertTrue(air(at(x, 1, z + out)) && air(at(x, 2, z + out)), "the way in");
        }
        assertEquals(ClubhousePlanner.ARCH, at(x, 3, z), "its lintel switches the shrinking on");
    }

    /** Four rooms, each with its own rug and paper; the furniture still where it was, a hop high. */
    @Test
    void theDollsHouseHasFourColouredRooms() {
        Set<Set<String>> rugs = new HashSet<>();
        Set<String> papers = new HashSet<>();
        for (int[] r : new int[][]{{45, 1}, {49, 1}, {45, 5}, {49, 5}}) {
            Set<String> rug = new HashSet<>();
            for (int k = r[0]; k < r[0] + 2; k++) {
                for (int i = 27; i <= 30; i++) {
                    String s = at(i, r[1], k);
                    if (s != null && s.contains("_carpet")) {
                        rug.add(s);
                    }
                }
                papers.add(at(31, r[1], k));
                assertTrue(HouseCheck.stopsSight(at(31, r[1], k)), "the outside wall stays whole");
            }
            assertTrue(rugs.add(rug), "a floor of its own (the kitchen's is tiles): " + rug);
        }
        assertTrue(papers.size() >= 5, papers.toString());
        for (int[] low : new int[][]{{28, 1, 46}, {30, 1, 45}, {30, 1, 49}, {30, 1, 50}, {29, 5, 46}, {30, 5, 46}, {30, 5, 47}}) {
            assertTrue(at(low[0], low[1], low[2]) != null && air(at(low[0], low[1] + 1, low[2])), "a hop up, room over it");
        }
    }

    /** The shrink-bottle's stand, the balloons beside the door and the seeker's floor keep out of one another's way. */
    @Test
    void theStandAndTheBalloonsKeepClearOfTheWays() {
        int[] stand = KidsWing.STAND;
        double[] door = {KidsWing.MINI_DOOR[0] + 0.5, KidsWing.MINI_DOOR[1] + 0.5};
        assertTrue(stand[1] > ClubhousePlanner.DANCE_Z1, "off the dance floor");
        for (double[] b : ClubhousePlanner.balloons(BOX)) {
            assertTrue(Math.hypot(b[0] - stand[0] - 0.5, b[1] - stand[1] - 0.5) > 0.5 + 0.4 + 0.2, "clear of the stand's tap: "
                    + b[0] + "," + b[1]);
            assertTrue(Math.abs(b[0] - door[0]) > 1 || Math.abs(b[1] - door[1]) > 3, "not in the doorway");
            boolean dance = b[0] >= ClubhousePlanner.DANCE_X0 && b[0] <= ClubhousePlanner.DANCE_X1 + 1
                    && b[1] >= ClubhousePlanner.DANCE_Z0 && b[1] <= ClubhousePlanner.DANCE_Z1 + 1;
            assertFalse(dance, "not on the dance floor");
        }
    }
}
