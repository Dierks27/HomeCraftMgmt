package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The great house's mouse holes, the ways down to Mouse Town, and everybody's size ({@link MouseHoles}, {@link ClubSizes}). */
class MouseHolesTest {

    private static final Box BOX = HideSim.GREAT.box();
    private static final ClubhouseSite SITE = HideSim.GREAT.site();
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final RegularWays WAYS = HideSim.GREAT.ways();

    private static String at(int[] c, int up) {
        return B.get(RegularSpots.key(BOX.minX() + c[0], BOX.minY() + c[1] + up, BOX.minZ() + c[2]));
    }

    /** Free of blocks, as the game counts it (whole blocks are near enough here). */
    private static final Predicate<BoundingBox> FREE = b -> {
        for (int x = (int) Math.floor(b.getMinX()); x <= Math.floor(b.getMaxX()); x++) {
            for (int y = (int) Math.floor(b.getMinY()); y <= Math.floor(b.getMaxY()); y++) {
                for (int z = (int) Math.floor(b.getMinZ()); z <= Math.floor(b.getMaxZ()); z++) {
                    String s = B.get(RegularSpots.key(x, y, z));
                    if (!WalkGrid.free(s) && !WalkGrid.carpet(s)) {
                        return false;
                    }
                }
            }
        }
        return true;
    };

    @Test
    void thePotionMakesAMouseAndACrumbOnlyInTheSmallPlaces() {
        assertEquals(1, ClubSizes.size(false, false, false));
        assertEquals(0.3, ClubSizes.size(false, true, false), "the potion: a mouse, anywhere");
        assertEquals(0.3, ClubSizes.size(true, false, false), "the Mini World and Mouse Town: a mouse without it");
        assertEquals(0.15, ClubSizes.size(true, true, false), "and with it a crumb, as it always was");
        assertEquals(1, ClubSizes.size(true, true, true), "who watches is as they are");
        double carpet = 24 + 1.0 / 16; // 0.75.2: the trophy hall's floor, with whoever has just come in a hair in its carpet
        assertArrayEquals(new double[]{21.5, 24, 48.5}, ClubSizes.roomFor(21.5, 24, 48.5, 1, b -> b.getMinY() >= carpet),
                "a carpet under one's feet is no wall");
        org.junit.jupiter.api.Assertions.assertNull(ClubSizes.roomFor(21.5, 24, 48.5, 1, b -> b.getMinY() >= 24.5), "a slab is");
        assertTrue(ClubSizes.out(true, false, false), "0.75.2: out of the Mini World or home from Mouse Town: oneself again");
        assertFalse(ClubSizes.out(false, false, false), "drunk out in the Clubhouse it lasts its time");
        assertFalse(ClubSizes.out(true, true, false), "and so it does inside");
        assertFalse(ClubSizes.out(true, false, true), "nobody grows out of a round of Hide and Seek");
        assertTrue(ClubSizes.HIGH * ClubSizes.MOUSE < 1 && 1.5 > 1, "a mouse walks into a hole one block high; big, even crouched"
                + " (a block and a half), nobody does");
    }

    /** In every mouse hole nobody has room for their own size, and a few steps out of it everybody has. */
    @Test
    void nobodyGrowsInAHoleAndEverybodyGrowsOutsideIt() {
        List<int[]> holes = new ArrayList<>(MouseHoles.ways());
        HidePlaces.of(SITE).stream().filter(HidePlace::low).forEach(p -> holes.addAll(p.cells()));
        assertTrue(holes.size() > 25);
        for (int[] c : holes) {
            double x = BOX.minX() + c[0] + 0.5;
            double y = BOX.minY() + c[1];
            double z = BOX.minZ() + c[2] + 0.5;
            assertFalse(FREE.test(ClubSizes.body(x, y, z, 1)), "no room for a big body at " + c[0] + "," + c[2]);
            assertNull(ClubSizes.roomFor(x, y, z, 1, FREE), "so she stays small, and where she is: " + c[0] + "," + c[2]);
        }
        for (HidePlace p : HidePlaces.of(SITE)) {
            WalkGrid.Point out = p.outside(BOX);
            if (p.low() && p.room() != HideRoom.MICE) { // (the bed's is another mouse hole)
                assertNotNull(ClubSizes.roomFor(out.x(), out.y() + 0.07, out.z(), 1, b -> FREE.test(b)), p.key() + ": she grows before it");
            }
        }
    }

    @Test
    void growingFindsTheRoomBesideAWall() {
        Predicate<BoundingBox> wall = b -> b.getMinX() >= 0; // a wall west of x 0
        double[] at = ClubSizes.roomFor(0.1, 5, 0.5, 1, wall);
        assertArrayEquals(new double[]{0.5, 5, 0.5}, at, 1e-9, "a step off the wall");
        assertArrayEquals(new double[]{2.2, 5, 0.7}, ClubSizes.roomFor(2.2, 5, 0.7, 1, wall), 1e-9, "where she is, if there is room");
        assertNull(ClubSizes.roomFor(0.5, 5, 0.5, 1, b -> b.getHeight() < 1), "in a tunnel: not yet");
    }

    /** Somebody who can't be put a step off the wall (another plugin says no) doesn't grow into it. */
    @Test
    void whoeverIsNotMovedDoesNotGrow() {
        double[] there = {5.5, 60, 7.5};
        assertTrue(ClubSizes.ready(there, 5.5, 7.5, () -> {
            throw new AssertionError("room where she stands: nobody is moved");
        }));
        assertTrue(ClubSizes.ready(there, 5.1, 7.5, () -> true), "a step off the wall, and big");
        assertFalse(ClubSizes.ready(there, 5.1, 7.5, () -> false), "not moved: small still, and it is tried again");
    }

    /** A room its owner saved: where the wall is whole again, or something stands on the way back, there is no way down. */
    @Test
    void aWayDownThatIsWalledUpIsNoneAndHasNoPicture() {
        assertEquals(MouseHoles.GATES, MouseHoles.open(SITE), "as it is built, all of them");
        for (MouseHoles.Gate g : MouseHoles.GATES) {
            for (int[] c : List.of(g.at(), g.back())) {
                ClubhouseSite saved = with(c, "minecraft:diamond_block", c == g.at() ? 1 : 2);
                List<MouseHoles.Gate> open = MouseHoles.open(saved);
                assertFalse(open.contains(g), g.key());
                assertEquals(MouseHoles.GATES.size() - 1, open.size(), "and the others are as they were: " + g.key());
                List<ClubhousePlanner.Prop> drawn = MouseHoles.drains(BOX, open);
                assertTrue(drawn.size() < MouseHoles.drains(BOX).size());
                for (ClubhousePlanner.Prop p : drawn) {
                    assertTrue(Math.hypot(p.x() - BOX.minX() - g.at()[0] - 0.5, p.z() - BOX.minZ() - g.at()[2] - 0.5) > 2,
                            "nothing hangs on the wall where " + g.key() + " was: " + p.key());
                }
            }
        }
        assertEquals(List.of(), MouseHoles.drains(BOX, List.of()));
    }

    /** The house with {@code block} at offset {@code c}, that many high. */
    private static ClubhouseSite with(int[] c, String block, int high) {
        var ops = new ArrayList<>(SITE.plan().ops());
        var palette = new ArrayList<>(SITE.plan().palette());
        palette.add(block);
        for (int up = 0; up < high; up++) {
            int y = BOX.minY() + c[1] + up;
            ops.removeIf(o -> o.x() == BOX.minX() + c[0] && o.y() == y && o.z() == BOX.minZ() + c[2]);
            ops.add(new com.dierks.homecraft.games.gen.api.BlockOp(BOX.minX() + c[0], y, BOX.minZ() + c[2], (short) (palette.size() - 1)));
        }
        var plan = com.dierks.homecraft.games.gen.api.Plan.of(SITE.plan().slot(), SITE.plan().algo(), 0L, BOX, palette, ops, List.of(),
                List.of(), null, List.of(), 0);
        return new ClubhouseSite(plan, SITE.spawns(), SITE.podium(), SITE.board(), SITE.inside(), SITE.more());
    }

    @Test
    void theWaysDownAreHolesAndOneComesBackBesideThem() {
        Set<String> keys = new HashSet<>();
        for (MouseHoles.Gate g : MouseHoles.GATES) {
            assertTrue(keys.add(g.key()));
            assertTrue(WalkGrid.free(at(g.at(), 0)) || WalkGrid.carpet(at(g.at(), 0)), g.key() + " is open");
            boolean mini = ClubhousePlanner.miniWorld(BOX).contains(BOX.minX() + g.at()[0], BOX.minY() + 1, BOX.minZ() + g.at()[2]);
            assertTrue(mini || !WalkGrid.free(at(g.at(), 1)), g.key() + ": one block high, or where everybody is small");
            ClubhouseSite.Spot b = MouseWays.back(BOX, g);
            assertTrue(SITE.in(b.x(), b.y(), b.z()), g.key());
            assertTrue(FREE.test(ClubSizes.body(b.x(), b.y(), b.z(), 1)), g.key() + ": room to be big again");
            assertNull(MouseWays.gate(BOX, b.x(), b.y(), b.z()), g.key() + ": and not on the way down again");
            assertEquals(g, MouseWays.gate(BOX, BOX.minX() + g.at()[0] + 0.5, BOX.minY() + 1.06, BOX.minZ() + g.at()[2] + 0.5));
            assertNotNull(WAYS.route(new WalkGrid.Point(b.x(), b.y(), b.z()), new WalkGrid.Point(HideSpots.post(BOX).x(),
                    HideSpots.post(BOX).y(), HideSpots.post(BOX).z()), null), g.key() + ": and off one goes");
            assertEquals(g, MouseWays.named(g.key()));
        }
        assertEquals("meadow", MouseWays.named(null).key(), "who came some other way comes up in the Mini World");
    }

    /** The fixed rule, for the small too: nothing in the library or the west gallery, nothing near the secret book. */
    @Test
    void nothingForTheSmallIsNearASecret() {
        ClubhousePlanner.Place3 book = ClubhousePlanner.parlorStar(BOX);
        List<double[]> all = new ArrayList<>();
        MouseHoles.ways().forEach(c -> all.add(new double[]{c[0] + 0.5, c[1], c[2] + 0.5}));
        MouseHoles.GATES.forEach(g -> all.add(new double[]{g.at()[0] + 0.5, 1, g.at()[2] + 0.5}));
        for (double[] t : MouseHoles.TABLES) {
            all.add(new double[]{t[0], 1, t[1]});
        }
        for (ClubhousePlanner.Prop p : MouseHoles.drains(BOX)) {
            all.add(new double[]{p.x() - BOX.minX(), p.y() - BOX.minY(), p.z() - BOX.minZ()});
        }
        for (double[] c : all) {
            assertTrue(c[1] < GrandHall.DECK, "downstairs");
            double d = Math.hypot(BOX.minX() + c[0] - book.x(), BOX.minZ() + c[2] - book.z()) + Math.abs(BOX.minY() + c[1] - book.y());
            assertTrue(d > 8, "far from the secret book: " + d);
        }
        assertTrue(BOX.minY() > ClubhouseSettings.defaults().miceBox().maxY(), "Mouse Town is under the whole house, the Parlor over it");
    }

    @Test
    void theToadstoolTablesStandInNobodysWay() {
        List<ClubhousePlanner.Prop> props = MouseHoles.tables(BOX, MouseHoles.TABLES);
        Set<String> keys = new HashSet<>();
        props.forEach(p -> assertTrue(keys.add(p.key()), p.key()));
        for (int n = 0; n < MouseHoles.TABLES.length; n++) {
            assertTrue(keys.contains(MouseHoles.TABLE + n + ".bottle") && keys.contains(MouseHoles.TABLE + n + ".cake"));
            double x = BOX.minX() + MouseHoles.TABLES[n][0];
            double z = BOX.minZ() + MouseHoles.TABLES[n][1];
            WalkGrid.Cell c = WAYS.grid().at(x, BOX.minY() + 1, z);
            assertNotNull(c, "on the floor");
            assertFalse(c.seat());
            for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH)) {
                assertFalse(p.look().equals("tap") && Math.hypot(p.x() - x, p.z() - z) < 1.0 && Math.abs(p.y() - BOX.minY() - 1) < 2,
                        "table " + n + " takes no other tap: " + p.key());
            }
        }
    }
}
