package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Clubhouse dressed for Christmas (0.62.0): every piece is a display keyed {@code xmas.}, so the plan is untouched and
 * it all comes and goes with the date; the tree and its presents stand on the empty green at the head of the hall,
 * clear of every arrival spot, seat, regular's place and cabinet, inside no block, under the results board, and the
 * regulars' and Santa's walks go round them; the stockings hang on the fireplace's mantel, the garland on the back bar,
 * the wreath on a wall; the snow falls only outside.
 */
class ChristmasDecorTest {

    private static final Box BOX = ClubhouseSettings.defaults().highBox();
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX);
    private static final Map<Long, String> BLOCKS = RegularSpots.blocks(SITE.plan());
    private static final Box KEEP = ChristmasDecor.keepOut(BOX);
    private static final ChristmasDecor.Where AT = ChristmasDecor.Where.of(BOX);

    private static List<ChristmasDecor.Named> players(int n) {
        List<ChristmasDecor.Named> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new ChristmasDecor.Named(UUID.nameUUIDFromBytes(("p" + i).getBytes()), "Player" + i));
        }
        return out;
    }

    private static Set<UUID> ids(List<ChristmasDecor.Named> names) {
        Set<UUID> out = new HashSet<>();
        for (ChristmasDecor.Named n : names) {
            out.add(n.id());
        }
        return out;
    }

    private static List<ClubhousePlanner.Prop> all(int n) {
        List<ChristmasDecor.Named> p = players(n);
        return ChristmasDecor.props(BOX, true, p, p, ids(p));
    }

    private static String at(int x, int y, int z) {
        return BLOCKS.get(RegularSpots.key(x, y, z));
    }

    private static boolean clear(String block) {
        return block == null || block.equals(ClubhousePlanner.AIR) || block.contains("carpet")
                || block.startsWith("minecraft:light");
    }

    // ---- keys ------------------------------------------------------------------------------------------------------

    @Test
    void everyPieceIsAKeyedDisplayThatComesAndGoesWithTheDate() {
        List<ClubhousePlanner.Prop> props = all(16);
        Set<String> keys = new HashSet<>();
        for (ClubhousePlanner.Prop p : props) {
            assertTrue(p.key().startsWith(ChristmasDecor.PREFIX), "keyed as Christmas's: " + p.key());
            assertTrue(keys.add(p.key()), "one display a key: " + p.key());
        }
        for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH)) {
            assertFalse(p.key().startsWith(ChristmasDecor.PREFIX), "never one of the room's own: " + p.key());
        }
        assertEquals(List.of(), ChristmasDecor.props(BOX, false, players(3), players(3), ids(players(3))),
                "out of season: nothing");
        assertTrue(props.stream().anyMatch(p -> p.key().equals(ChristmasDecor.STAR + ".0")), "a star on top");
        assertTrue(props.stream().filter(p -> p.key().startsWith(ChristmasDecor.LIGHT)).count() >= 40, "lights");
        assertTrue(props.stream().filter(p -> p.what().startsWith("hcm:ball_")).count() >= 12,
                "the ball pit's balls as ornaments");
        assertTrue(props.stream().anyMatch(p -> p.key().startsWith("xmas.wreath.")), "a wreath");
        assertTrue(props.stream().anyMatch(p -> p.key().startsWith("xmas.garland.")), "garland on the bar");
    }

    @Test
    void thePlanIsUntouched() {
        assertEquals(22, ClubhousePlanner.ALGO, "plan 22: the low table for the little football field in the high Parlor, nothing else; 21: the trophy hall opened up, no other room; before it: plan 20 (the great house): Christmas is displays, never blocks");
    }

    // ---- the tree ----------------------------------------------------------------------------------------------------

    @Test
    void theTreeAndItsPresentsStandInsideTheKeptOutGround() {
        for (int n = 1; n <= 16; n++) {
            for (ClubhousePlanner.Prop p : all(n)) {
                boolean tree = p.key().startsWith("xmas.tree.") || p.key().startsWith(ChristmasDecor.LIGHT + "tree.")
                        || p.key().startsWith(ChristmasDecor.PRESENT);
                if (tree) {
                    assertTrue(KEEP.contains(p.x(), BOX.minY() + AT.treeY(), p.z()), "inside the kept-out ground: " + p.key()
                            + " at " + (p.x() - BOX.minX()) + ", " + (p.z() - BOX.minZ()));
                }
            }
        }
    }

    @Test
    void theTreeStandsInNoBlockAndUnderTheRoof() {
        double base = BOX.minY() + AT.treeY() + RegularSpots.CARPET;
        for (int t = 0; t < ChristmasDecor.TIERS.length; t++) {
            double half = ChristmasDecor.TIERS[t][0] / 2;
            double y0 = base + ChristmasDecor.TIERS[t][1];
            double y1 = y0 + ChristmasDecor.TIERS[t][2];
            for (double a = 0; a < 2 * Math.PI; a += 0.05) {
                for (double f = 0; f <= 1.0; f += 0.25) {
                    double r = ChristmasDecor.surface(a, half) * f - 0.01;
                    double x = BOX.minX() + AT.treeX() + r * Math.sin(a);
                    double z = BOX.minZ() + AT.treeZ() + r * Math.cos(a);
                    for (double y = y0; y < y1; y += 0.3) {
                        String b = at((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
                        assertTrue(clear(b), "tier " + t + " in " + b + " at " + (x - BOX.minX()) + ","
                                + (y - BOX.minY()) + "," + (z - BOX.minZ()));
                    }
                }
            }
        }
        double top = ChristmasDecor.starY() + ChristmasDecor.STAR_SIZE;
        assertTrue(AT.treeY() + top < GrandHall.RESULTS_Y, "the star stays under the results board's panel, which hangs behind"
                + " it: " + top);
        assertTrue(top > 5, "a big tree, taller than a grown-up: " + top);
    }

    @Test
    void theTreeBlocksNothingAnyoneUses() {
        List<double[]> places = new ArrayList<>();
        for (ClubhouseSite.Spot s : SITE.spawns()) {
            places.add(new double[]{s.x(), s.y(), s.z()});
        }
        for (ClubhouseSite.Spot s : SITE.podium()) {
            places.add(new double[]{s.x(), s.y(), s.z()});
        }
        for (ClubhousePlanner.Seat s : ClubhousePlanner.seats(BOX)) {
            places.add(new double[]{s.x(), s.y(), s.z()});
        }
        for (RegularSpots.Spot s : RegularSpots.of(SITE, ClubhousePlanner.Rooms.BOTH)) {
            places.add(new double[]{s.x(), s.y(), s.z()});
        }
        for (ClubhousePlanner.Place3 c : ClubhousePlanner.cabinets(BOX)) {
            places.add(new double[]{c.x(), c.y(), c.z()});
        }
        for (double[] p : places) {
            assertFalse(KEEP.contains((int) Math.floor(p[0]), (int) Math.floor(p[1]), (int) Math.floor(p[2]))
                    || KEEP.contains(p[0], p[1], p[2]), "the tree is in the way of "
                    + (p[0] - BOX.minX()) + "," + (p[2] - BOX.minZ()));
        }
    }

    @Test
    void theRegularsStillGetEverywhereRoundTheTree() {
        RegularWays open = RegularWays.of(SITE, ClubhousePlanner.Rooms.BOTH);
        RegularWays round = RegularWays.of(SITE, ClubhousePlanner.Rooms.BOTH, List.of(KEEP));
        assertNotNull(round.door(), "the front door is still the door");
        assertEquals(open.door().key(), round.door().key());
        int reached = 0;
        for (RegularSpots.Spot s : RegularSpots.of(SITE, ClubhousePlanner.Rooms.BOTH)) {
            WalkGrid.Point to = RegularWays.point(s);
            if (open.walkIn(to) != null) {
                assertNotNull(round.walkIn(to), "still a walk to " + s);
                reached++;
            }
        }
        assertTrue(reached > 20, "walks checked: " + reached);
        for (WalkGrid.Cell c : round.grid().cellsOf(round.grid().floor(round.door()))) {
            assertFalse(KEEP.contains(c.x(), c.y(), c.z()), "no cell where the tree stands");
        }
    }

    // ---- Santa's stops -------------------------------------------------------------------------------------------

    @Test
    void santasStopsAreOpenFloorHeCanWalkTo() {
        RegularWays ways = RegularWays.of(SITE, ClubhousePlanner.Rooms.BOTH, List.of(KEEP));
        int ground = ways.grid().floor(ways.door());
        Set<Long> seen = new HashSet<>();
        for (int n = 0; n < ClubSanta.stops(BOX).length; n++) {
            WalkGrid.Point p = ClubSanta.stopPoint(BOX, ways.grid(), n);
            assertNotNull(p, "stop " + n + " is on the grid");
            WalkGrid.Cell c = ways.grid().at(p);
            assertFalse(c.seat(), "stop " + n + " is no seat");
            assertEquals(ground, ways.grid().floor(c), "stop " + n + " is on the ground floor");
            assertTrue(c.z() - BOX.minZ() < ClubhousePlanner.MAIN_Z, "stop " + n + " is in the main room");
            assertFalse(KEEP.contains(c.x(), c.y(), c.z()), "stop " + n + " is not in the tree");
            assertTrue(seen.add(c.key()), "each stop its own place");
            assertNotNull(ways.walkIn(p), "he can walk in to stop " + n);
            for (ClubhouseSite.Spot s : SITE.spawns()) {
                assertFalse((int) Math.floor(s.x()) == c.x() && (int) Math.floor(s.z()) == c.z(),
                        "stop " + n + " is no arrival spot");
            }
        }
    }

    // ---- the presents ------------------------------------------------------------------------------------------------

    @Test
    void eachPresentKeepsItsPlaceAndGoesWhenOpened() {
        List<ChristmasDecor.Named> p = players(6);
        Set<UUID> wrapped = ids(p);
        List<ClubhousePlanner.Prop> before = ChristmasDecor.props(BOX, true, p, p, wrapped);
        wrapped.remove(p.get(2).id());
        List<ClubhousePlanner.Prop> after = ChristmasDecor.props(BOX, true, p, p, wrapped);
        String gone = ChristmasDecor.PRESENT + p.get(2).id() + ".";
        assertTrue(before.stream().anyMatch(x -> x.key().startsWith(gone)));
        assertFalse(after.stream().anyMatch(x -> x.key().startsWith(gone)), "opened: its present is gone");
        for (ClubhousePlanner.Prop x : after) {
            assertTrue(before.contains(x), "everything else just as it was (nothing made again): " + x.key());
        }
        assertEquals(List.of(), ChristmasDecor.props(BOX, true, p, p, null).stream()
                .filter(x -> x.key().startsWith(ChristmasDecor.PRESENT)).toList(), "no presents before Christmas");
    }

    @Test
    void aPresentHasABoxARibbonABowAName() {
        List<ChristmasDecor.Named> p = players(3);
        List<ClubhousePlanner.Prop> props = ChristmasDecor.props(BOX, true, p, p, ids(p));
        String k = ChristmasDecor.PRESENT + p.get(1).id() + ".";
        Set<String> parts = new HashSet<>();
        for (ClubhousePlanner.Prop x : props) {
            if (x.key().startsWith(k)) {
                parts.add(x.key().substring(k.length()));
                if (x.key().endsWith(".label")) {
                    assertEquals("&fPlayer1", x.what(), "the name over it");
                    assertEquals("label", x.look());
                }
                if (x.key().endsWith(".tap")) {
                    assertEquals("tap", x.look());
                    assertEquals(p.get(1).id(), ChristmasDecor.presentOf(x.key()), "a tap says whose it is");
                }
            }
        }
        assertEquals(Set.of("box", "ribbon.a", "ribbon.b", "bow", "label", "tap"), parts);
        assertNull(ChristmasDecor.presentOf("xmas.tree.star.0"));
        assertNull(ChristmasDecor.presentOf("xmas.present.not-a-uuid.tap"));
        assertNull(ChristmasDecor.presentOf(null));
        assertEquals(ChristmasDecor.colourOf(p.get(0).id()), ChristmasDecor.colourOf(p.get(0).id()), "its own colour");
    }

    @Test
    void thePresentsFanOutRoundTheTreesFront() {
        for (int n = 1; n <= 16; n++) {
            for (int i = 0; i < n; i++) {
                double[] a = ChristmasDecor.presentAt(BOX, i, n);
                double dist = Math.hypot(a[0] - AT.treeX(), a[1] - AT.treeZ());
                assertEquals(ChristmasDecor.PRESENT_R, dist, 1e-9);
                double tier = ChristmasDecor.surface(Math.atan2(a[0] - AT.treeX(),
                        a[1] - AT.treeZ()), ChristmasDecor.TIERS[0][0] / 2);
                assertTrue(dist - ChristmasDecor.BOX_W / Math.sqrt(2) > tier - 0.05,
                        "outside the bottom tier: " + i + " of " + n);
                if (i > 0) {
                    double[] b = ChristmasDecor.presentAt(BOX, i - 1, n);
                    assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) > ChristmasDecor.BOX_W + 0.05,
                            "boxes apart: " + i + " of " + n);
                }
            }
        }
    }

    /** No corner of a box is in a rail or a wall, and each lies on the green or the bridge's carpet. */
    @Test
    void thePresentsStandInNoRail() {
        double half = ChristmasDecor.BOX_W / 2;
        int y = BOX.minY() + AT.treeY();
        for (int n = 1; n <= 16; n++) {
            for (ClubhousePlanner.Prop p : all(n)) {
                if (!p.key().startsWith(ChristmasDecor.PRESENT) || !p.key().endsWith(".box")) {
                    continue;
                }
                double yaw = Math.toRadians(p.yaw());
                for (double u = -half; u <= half; u += half / 4) {
                    for (double v = -half; v <= half; v += half / 4) {
                        double x = p.x() + u * Math.cos(yaw) - v * Math.sin(yaw);
                        double z = p.z() + u * Math.sin(yaw) + v * Math.cos(yaw);
                        String b = at((int) Math.floor(x), y, (int) Math.floor(z));
                        double fx = x - Math.floor(x);
                        double fz = z - Math.floor(z);
                        boolean inX = fx > 0.37 && fx < 0.63;
                        boolean inZ = fz > 0.37 && fz < 0.63;
                        boolean rail = b != null && b.contains("_fence") && (inX && (inZ || b.contains(fz < 0.5 ? "north=true"
                                : "south=true")) || inZ && b.contains(fx < 0.5 ? "west=true" : "east=true"));
                        assertTrue(!rail && b != null && (b.contains("_carpet") || b.contains("_fence")), p.key() + " of "
                                + n + " in " + b + " at " + (x - BOX.minX()) + ", " + (z - BOX.minZ()));
                    }
                }
            }
        }
    }

    // ---- the stockings, the bar and the wreath --------------------------------------------------------------------

    @Test
    void theStockingsHangOnTheMantel() {
        List<ClubhousePlanner.Prop> props = all(16);
        int stockings = 0;
        for (ClubhousePlanner.Prop p : props) {
            if (!p.key().startsWith("xmas.stocking.")) {
                continue;
            }
            double z = p.z() - BOX.minZ();
            assertTrue(z >= GrandHall.CHIMNEY_Z0 - 0.2 && z <= GrandHall.CHIMNEY_Z1 + 1.2,
                    "along the chimney breast: " + p.key() + " at z " + z);
            if (p.key().endsWith(".leg")) {
                stockings++;
                assertTrue(p.x() - BOX.minX() >= ChristmasDecor.MANTEL_X, "in front of the bricks");
                int k = (int) Math.floor(z + 0.1);
                assertEquals(ClubhousePlanner.LEDGE, at(BOX.minX() + 2, BOX.minY() + 3, BOX.minZ() + k),
                        "under the mantel's shelf");
            }
        }
        assertEquals(ChristmasDecor.MAX_STOCKINGS, stockings, "as many as the mantel holds");
        assertEquals(3, all(3).stream().filter(p -> p.key().endsWith(".leg")).count(), "one each");
        for (int n = 1; n <= ChristmasDecor.MAX_STOCKINGS; n++) {
            for (int i = 1; i < n; i++) {
                assertTrue(ChristmasDecor.stockingZ(i, n) - ChristmasDecor.stockingZ(i - 1, n) >= 0.45,
                        "room between stockings");
            }
        }
    }

    @Test
    void theGarlandLiesOnTheBackBarAndTheWreathHangsOnAWall() {
        for (ClubhousePlanner.Prop p : all(1)) {
            if (p.key().startsWith("xmas.garland.")) {
                int k = (int) Math.floor(p.z() - BOX.minZ() + 0.5);
                assertTrue(at(BOX.minX() + 1, BOX.minY() + 3, BOX.minZ() + k).contains("shelf"), "on the shelves");
                assertTrue(clear(at(BOX.minX() + 2, BOX.minY() + 4, BOX.minZ() + k)), "along the front of the lamps over"
                        + " them, over the way behind the bar");
                assertTrue(p.x() >= BOX.minX() + 2 && p.y() >= BOX.minY() + 4, "in no block, and over every head but one"
                        + " who jumps");
            }
            if (p.key().startsWith("xmas.wreath.")) {
                int x = (int) Math.floor(p.x());
                int y = (int) Math.floor(p.y());
                int wall = BOX.minZ() + (int) AT.wreathZ();
                assertFalse(clear(at(x, y, wall)), "a wall behind it, at the bay's front");
                assertTrue(clear(at(x, y, wall - 1)), "the room in front");
            }
        }
    }

    // ---- snow ------------------------------------------------------------------------------------------------------

    @Test
    void snowFallsOnlyOutside() {
        SplittableRandom r = new SplittableRandom(7);
        int[] sides = new int[4];
        for (int i = 0; i < 20_000; i++) {
            double side = r.nextDouble();
            double[] at = ChristmasDecor.snowPoint(BOX, side, r.nextDouble(), r.nextDouble(), r.nextDouble());
            assertFalse(ChristmasDecor.insideMain(BOX, at[0], at[1], at[2]), "inside stays dry");
            sides[(int) (side * 4)]++;
            String b = at((int) Math.floor(at[0]), (int) Math.floor(at[1]), (int) Math.floor(at[2]));
            assertTrue(clear(b), "in the open air, never in a block: " + b);
        }
        for (int s : sides) {
            assertTrue(s > 4000, "every side gets snow");
        }
        assertTrue(ChristmasDecor.insideMain(BOX, BOX.minX() + 16, BOX.minY() + 2, BOX.minZ() + 16));
    }

    // ---- the displays ------------------------------------------------------------------------------------------------

    @Test
    void aTurnedBlockStandsOnItsMiddle() {
        for (float yaw : new float[]{0f, 45f, 90f, 17f}) {
            Transformation t = ClubDecor.turned(yaw, 2f, 1f, 2f);
            Vector3f middle = t.getLeftRotation().transform(new Vector3f(1f, 0f, 1f)).add(t.getTranslation());
            assertEquals(0f, middle.x(), 1e-5, "its middle on its place");
            assertEquals(0f, middle.z(), 1e-5);
            Vector3f corner = t.getLeftRotation().transform(new Vector3f(0f, 0f, 0f)).add(t.getTranslation());
            assertEquals(Math.sqrt(2), Math.hypot(corner.x(), corner.z()), 1e-5, "a corner a half-diagonal away");
            assertEquals(0f, corner.y(), 1e-6, "its bottom on its place");
        }
        assertTrue(ClubDecor.lit("turn+lit"));
        assertEquals("turn", ClubDecor.shape("turn+lit"));
        assertEquals("diamond", ClubDecor.shape("diamond"));
        assertFalse(ClubDecor.lit("block"));
    }

    @Test
    void theLightsTwinkle() {
        int on = 0;
        int changes = 0;
        for (int beat = 0; beat < 20; beat++) {
            for (int n = 0; n < 50; n++) {
                on += ClubDecor.twinkleOn(n, beat) ? 1 : 0;
                changes += ClubDecor.twinkleOn(n, beat) != ClubDecor.twinkleOn(n, beat + 1) ? 1 : 0;
            }
        }
        assertEquals(0.75, on / 1000.0, 0.08, "most are lit");
        assertTrue(changes > 200, "a different few each second");
    }
}
