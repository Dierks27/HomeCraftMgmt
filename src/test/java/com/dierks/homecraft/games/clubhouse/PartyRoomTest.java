package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.Material;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 15 (0.59.0), the Kids' Party Room in the grown wing (the owner: "The trophy room is massive now and very empty",
 * and their daughter: "maybe a trampoline in there, and a place you can turn mini and run around in a maze or mini
 * world? Or a mini dollhouse"): a dance floor kept open for party games, a trampoline that bounces, the Mini World
 * (hedged in, two little doorways, a maze with a prize at its middle, a doll's house of two floors) and every cup at the
 * far end; and the live maths of the bounce, the size and the ball pit's balls.
 *
 * <p>Where a body can be is worked out here from the blocks' own shapes ({@link #surfaces}): every top a body could stand
 * on and how much room is over it. A body of full size needs 1.8 blocks, a small one ({@link PartyRoom#MINI}) 0.54,
 * and (0.61.0) one small and tiny from the bar's drink at once ({@link BarDrinks#TINY}) 0.27;
 * walking climbs a step of 0.6 at most and a hop a block and a quarter. Jumping and stepping are the same at any size
 * (26.2 reads both attributes as they are).
 */
class PartyRoomTest {

    private static final ClubhouseSettings SETTINGS = ClubhouseSettings.defaults();
    private static final Box BOX = SETTINGS.box();
    private static final Box OLD = SETTINGS.oldBox();
    private static final ClubhouseSite SITE = ClubhousePlanner.plan(BOX);
    private static final Map<Long, String> B = RegularSpots.blocks(SITE.plan());
    private static final Map<Long, Integer> LIGHT = light();
    private static final int FLOOR = BOX.minY();
    private static final int FEET = FLOOR + 1;
    private static final double TALL = 1.8;
    private static final double SMALL = TALL * PartyRoom.MINI;
    /** 0.61.0: the bar's tiny drink in the Mini World: both shrinks at once (about 0.15, a quarter of a block). */
    private static final double TINY = TALL * PartyRoom.MINI * BarDrinks.TINY;
    private static final double STEP = 0.6;
    private static final double HOP = 1.25;
    private static final Box ROOM = ClubhousePlanner.trophyInside(BOX);
    private static final Box MINI = ClubhousePlanner.miniWorld(BOX);

    private static long key(int x, int y, int z) {
        return RegularSpots.key(x, y, z);
    }

    private static String at(int x, int y, int z) {
        return B.get(key(x, y, z));
    }

    /** The block at box offset (i, j, k). */
    private static String rel(int i, int j, int k) {
        return at(BOX.minX() + i, BOX.minY() + j, BOX.minZ() + k);
    }

    private static Map<Long, Integer> light() {
        Map<Long, Integer> light = new HashMap<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (BlockOp op : SITE.plan().ops()) {
            int l = ClubhousePlanner.lightOf(SITE.plan().blockOf(op));
            if (l > 0) {
                light.put(key(op.x(), op.y(), op.z()), l);
                q.add(new int[]{op.x(), op.y(), op.z(), l});
            }
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (light.getOrDefault(key(c[0], c[1], c[2]), 0) > c[3] || c[3] <= 1) {
                continue;
            }
            for (int[] d : dirs) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                int z = c[2] + d[2];
                String n = B.get(key(x, y, z));
                if (!BOX.contains(x, y, z) || (n != null && !ClubhousePlanner.letsLight(n))) {
                    continue;
                }
                if (light.getOrDefault(key(x, y, z), 0) < c[3] - 1) {
                    light.put(key(x, y, z), c[3] - 1);
                    q.add(new int[]{x, y, z, c[3] - 1});
                }
            }
        }
        return light;
    }

    // ---- where a body can be ---------------------------------------------------------------------------------------

    /** Nothing to bump into: air, the invisible light, a banner, an open trapdoor (an armchair's thin arm). */
    private static boolean passable(String b) {
        if (b == null) {
            return true;
        }
        String id = ClubhousePlanner.id(b);
        return id.equals("minecraft:light") || id.endsWith("_banner") || (id.endsWith("_trapdoor") && b.contains("open=true"));
    }

    /** How high the top of what is in a block is (a carpet a sixteenth, a bottom slab a half, a fence 1.5, else 1). */
    private static double top(String b) {
        if (passable(b)) {
            return 0;
        }
        String id = ClubhousePlanner.id(b);
        if (id.endsWith("_carpet")) {
            return 1.0 / 16;
        }
        if (id.endsWith("_slab") && b.contains("type=bottom")) {
            return 0.5;
        }
        return id.endsWith("_fence") ? 1.5 : 1;
    }

    /** 0.61.0: how far up its block the bottom of what is in it is: a top slab's is half way, anything else's 0. */
    private static double bottom(String b) {
        return b != null && ClubhousePlanner.id(b).endsWith("_slab") && b.contains("type=top") ? 0.5 : 0;
    }

    /** A top to stand on: its column, its height, and the room over it (to the next thing above, or the box's top). */
    record Surface(int x, int z, double h, double room) {
    }

    /** Every top in the column (x, z) from the floor up to the side rooms' roof, and the room over each. */
    private static List<Surface> column(int x, int z) {
        List<Surface> out = new ArrayList<>();
        for (int y = FLOOR; y <= FLOOR + ClubhousePlanner.SIDE_TOP; y++) {
            String b = at(x, y, z);
            double t = top(b);
            if (t <= 0) {
                continue;
            }
            double h = y + t;
            double over = FLOOR + ClubhousePlanner.SIDE_ROOF + 1 - h;
            for (int y2 = (int) Math.floor(h + 1e-9); y2 <= FLOOR + ClubhousePlanner.SIDE_ROOF; y2++) {
                if (y2 == y) {
                    continue; // the rest of its own block (over a carpet, a slab)
                }
                if (!passable(at(x, y2, z))) {
                    over = y2 + bottom(at(x, y2, z)) - h; // 0.61.0: a top slab's bottom is half way up its block
                    break;
                }
            }
            if (over > 1e-9) {
                out.add(new Surface(x, z, h, over));
            }
        }
        return out;
    }

    private static Map<Long, List<Surface>> surfaces(Box area) {
        Map<Long, List<Surface>> out = new HashMap<>();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                out.put(key(x, 0, z), column(x, z));
            }
        }
        return out;
    }

    /** Every top a full-size body walks to from {@code from} (steps of {@value #STEP}, any drop it fits through). */
    private static Set<Surface> walked(Map<Long, List<Surface>> all, Surface from) {
        return reached(all, from, TALL, STEP);
    }

    /**
     * Every top a body {@code body} high gets to from {@code from}, climbing at most {@code rise} at a time: a move onto
     * the next column's top is only where the body fits over it from the height it comes from (nobody walks through
     * the wall over a lower floor), and a hop only with room over the top it hops from.
     */
    /** How each top was last reached (a failure's message says the way there). */
    private static final Map<Surface, Surface> CAME = new HashMap<>();

    private static String way(Surface s) {
        StringBuilder b = new StringBuilder();
        for (Surface c = s; c != null && b.length() < 1500; c = CAME.get(c)) {
            b.append(where(c.x(), c.z())).append('@').append(c.h() - FLOOR).append(" < ");
        }
        return b.toString();
    }

    private static Set<Surface> reached(Map<Long, List<Surface>> all, Surface from, double body, double rise) {
        Set<Surface> seen = new HashSet<>();
        ArrayDeque<Surface> q = new ArrayDeque<>();
        seen.add(from);
        q.add(from);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            Surface s = q.poll();
            for (int[] d : dirs) {
                for (Surface n : all.getOrDefault(key(s.x() + d[0], 0, s.z() + d[1]), List.of())) {
                    double up = n.h() - s.h();
                    boolean fits = n.room() >= Math.max(0, -up) + body && s.room() >= Math.max(0, up) + body;
                    // a stair has a half step in front: a body walks up a block onto one
                    String b = at(n.x(), (int) Math.round(n.h()) - 1, n.z());
                    double climb = b != null && b.contains("_stairs") && b.contains("half=bottom") ? Math.max(rise, 1.0)
                            : rise;
                    if (fits && up <= climb + 1e-9 && seen.add(n)) {
                        q.add(n);
                        CAME.put(n, s);
                    }
                }
            }
        }
        return seen;
    }

    /** The block a body standing on {@code s} has its feet in (a carpet's own block; over a slab, the next one up). */
    private static int feet(Surface s) {
        int y = (int) Math.floor(s.h() + 1e-9);
        String b = at(s.x(), y, s.z());
        return b == null || passable(b) || ClubhousePlanner.id(b).endsWith("_carpet") ? y : y + 1;
    }

    private static Surface floorAt(Map<Long, List<Surface>> all, int x, int z, double near) {
        for (Surface s : all.get(key(x, 0, z))) {
            if (Math.abs(s.h() - near) < 0.2) {
                return s;
            }
        }
        throw new AssertionError("no floor at " + (x - BOX.minX()) + "," + (z - BOX.minZ()) + " near " + near);
    }

    private static String where(int x, int z) {
        return (x - BOX.minX()) + "," + (z - BOX.minZ());
    }

    // ---- the room --------------------------------------------------------------------------------------------------

    @Test
    void theGrownWingsTrophyRoomIsThePartyRoomAndAWingAtItsOldSizeKeepsItsTrophyRoom() {
        assertTrue(SITE.plan().summary().get(1).contains("Kids' Party Room"), SITE.plan().summary().toString());
        ClubhouseSite old = ClubhousePlanner.plan(OLD);
        assertTrue(old.plan().summary().get(1).contains("the Trophy Room"));
        assertEquals(ClubhousePlannerTest.OLD_HASH, ClubhousePlanner.plan(ClubhousePlannerTest.OLD).plan().hash(),
                "a wing at its old size is plan 12's room, block for block");
        assertTrue(ClubhousePlanner.trophySeats(OLD).isEmpty(), "no seats in the old Trophy Room");
        for (Box b : List.of(ClubhousePlanner.miniWorld(BOX), ClubhousePlanner.trampoline(BOX))) {
            assertTrue(ROOM.contains(b.minX(), FEET, b.minZ()) && ROOM.contains(b.maxX(), FEET, b.maxZ()), "in the room: " + b);
        }
        assertTrue(ClubhousePlanner.keepOut(OLD).isEmpty(), "nothing kept from the regulars at the old size");
        // the main room and the Arcade Room are what they were (GrownWingTest and ClubhousePlannerTest pin them)
        Map<Long, String> arcadeOld = RegularSpots.blocks(ClubhousePlanner.plan(BOX, new ClubhousePlanner.Rooms(true,
                false)).plan());
        for (int i = 0; i <= 15; i++) {
            for (int j = 0; j <= ClubhousePlanner.SIDE_ROOF; j++) {
                for (int k = ClubhousePlanner.MAIN_Z; k < BOX.sizeZ(); k++) {
                    long p = key(BOX.minX() + i, BOX.minY() + j, BOX.minZ() + k);
                    assertEquals(arcadeOld.get(p), B.get(p), "the Arcade Room is its own");
                }
            }
        }
    }

    /**
     * The dance floor: light-up tiles and coloured ones set in the floor, nothing standing on any of it, every tile walked
     * on from the archway; balloons at its corners and bunting over it.
     */
    @Test
    void theDanceFloorIsOpenLitAndLightsUp() {
        Map<Long, List<Surface>> all = surfaces(ROOM);
        Surface in = floorAt(all, BOX.minX() + ClubhousePlanner.ARCH_TROPHY_X0 + 1, ROOM.minZ(), FEET);
        Set<Surface> walked = walked(all, in);
        int lit = 0;
        int tiles = 0;
        for (int i = ClubhousePlanner.DANCE_X0; i <= ClubhousePlanner.DANCE_X1; i++) {
            for (int k = ClubhousePlanner.DANCE_Z0; k <= ClubhousePlanner.DANCE_Z1; k++) {
                String tile = rel(i, 0, k);
                assertTrue(tile.endsWith("_concrete") || tile.contains("froglight"), "a tile: " + tile);
                lit += ClubhousePlanner.lightOf(tile) == 15 ? 1 : 0;
                tiles++;
                for (int j = 1; j <= 3; j++) {
                    assertNull(rel(i, j, k), "nothing on the dance floor at " + i + "," + j + "," + k);
                }
                assertTrue(walked.contains(floorAt(all, BOX.minX() + i, BOX.minZ() + k, FEET)), "danced on: " + i + "," + k);
            }
        }
        assertTrue(lit * 3 >= tiles, "a light-up floor: " + lit + " of " + tiles);
        assertTrue(tiles >= 40, "room for the party games: " + tiles);
        List<ClubhousePlanner.Prop> decor = ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH);
        balloonsReadAsBalloons(decor);
        assertTrue(decor.stream().filter(p -> p.key().startsWith("party.bunting.") && "diamond".equals(p.look())).count()
                >= 40, "bunting");
        for (ClubhousePlanner.Prop p : decor) {
            if (p.key().startsWith("party.")) {
                assertTrue(ROOM.contains(p.x(), p.y(), p.z()), "in the room: " + p);
                assertNotNull(Material.matchMaterial(p.what()), p.what());
            }
        }
        assertTrue(ClubhousePlanner.decor(OLD, ClubhousePlanner.Rooms.BOTH).stream()
                .noneMatch(p -> p.key().startsWith("party.")), "no party at the old size");
    }

    /**
     * 0.61.0 (the owner: the balloons "are rough... they look pretty bad"): every balloon a body of solid colour taller
     * than wide, round from every side (crossing boxes), a little wider over its middle, a knot under it, a shine near
     * its top, a string from its weight to its knot; two or three a cluster at their own heights; all of a balloon's
     * body bobbing together (the parts' keys say which balloon), never its string or its weight.
     */
    private static void balloonsReadAsBalloons(List<ClubhousePlanner.Prop> decor) {
        Map<String, Map<String, ClubhousePlanner.Prop>> balloons = new HashMap<>();
        for (ClubhousePlanner.Prop p : decor) {
            if (p.key().startsWith("party.balloon.") && !p.key().endsWith(".weight")) {
                assertTrue(p.block(), "a block display: " + p.key());
                String of = ClubhousePlanner.balloonOf(p.key());
                balloons.computeIfAbsent(of, k -> new HashMap<>()).put(p.key().substring(of.length() + 1), p);
                assertEquals(!p.key().endsWith(".string"), ClubhousePlanner.balloonPart(p.key()), p.key());
            }
        }
        assertFalse(ClubhousePlanner.balloonPart("party.balloon.0.weight"));
        assertFalse(ClubhousePlanner.balloonPart("party.goal.cake"));
        assertEquals(ClubhousePlanner.BALLOONS.length * ClubhousePlanner.BALLOON_AT.length, balloons.size());
        assertTrue(ClubhousePlanner.BALLOON_AT.length >= 2 && ClubhousePlanner.BALLOON_AT.length <= 3);
        Set<Double> heights = new HashSet<>();
        for (double[] at : ClubhousePlanner.BALLOON_AT) {
            heights.add(at[1]);
        }
        assertEquals(ClubhousePlanner.BALLOON_AT.length, heights.size(), "each at its own height");
        for (Map.Entry<String, Map<String, ClubhousePlanner.Prop>> b : balloons.entrySet()) {
            Map<String, ClubhousePlanner.Prop> parts = b.getValue();
            assertEquals(Set.of("core", "belt_x", "belt_z", "crown", "knot", "shine", "string"), parts.keySet(), b.getKey());
            double x0 = Double.MAX_VALUE;
            double x1 = -Double.MAX_VALUE;
            double y0 = Double.MAX_VALUE;
            double y1 = -Double.MAX_VALUE;
            double z0 = Double.MAX_VALUE;
            double z1 = -Double.MAX_VALUE;
            String colour = parts.get("core").what();
            for (String part : List.of("core", "belt_x", "belt_z", "crown")) {
                ClubhousePlanner.Prop p = parts.get(part);
                assertEquals(colour, p.what(), "one colour");
                x0 = Math.min(x0, p.x());
                x1 = Math.max(x1, p.x() + p.sx());
                y0 = Math.min(y0, p.y());
                y1 = Math.max(y1, p.y() + p.sy());
                z0 = Math.min(z0, p.z());
                z1 = Math.max(z1, p.z() + p.sz());
            }
            assertTrue(colour.endsWith("_CONCRETE") && !colour.startsWith("WHITE") && !colour.startsWith("GRAY"),
                    "a solid bright colour: " + colour);
            assertNotNull(Material.matchMaterial(colour));
            double h = y1 - y0;
            assertTrue(h > x1 - x0 && h > z1 - z0, "taller than wide: " + b.getKey());
            assertEquals(x1 - x0, z1 - z0, 1e-9, "as wide every way");
            assertTrue(x1 - x0 >= 0.4, "big enough to read");
            ClubhousePlanner.Prop core = parts.get("core");
            ClubhousePlanner.Prop belt = parts.get("belt_x");
            double mid = (y0 + y1) / 2;
            assertTrue(belt.y() + belt.sy() / 2 >= core.y() + core.sy() / 2, "widest over its middle: an egg");
            assertTrue(core.sx() < belt.sx() && core.sz() < parts.get("belt_z").sz(), "round: narrower at its ends");
            ClubhousePlanner.Prop knot = parts.get("knot");
            assertEquals(y0, knot.y() + knot.sy(), 1e-6, "the knot under it");
            ClubhousePlanner.Prop shine = parts.get("shine");
            assertEquals("WHITE_CONCRETE", shine.what());
            assertTrue(shine.y() > mid, "the shine near its top");
            ClubhousePlanner.Prop string = parts.get("string");
            assertEquals(knot.y(), string.y() + string.sy(), 1e-6, "the string up to its knot");
            assertTrue(string.sy() > 1.5, "a long string down to its weight");
            assertTrue(ROOM.contains(core.x(), core.y(), core.z()), "in the room");
        }
        assertTrue(ClubhousePlanner.BALLOON_BOB > 0 && ClubhousePlanner.BALLOON_BOB < 0.1, "a gentle bob");
    }

    /**
     * The trampoline: slime against the walls behind a padded rim with a gap, nothing over it up to above the highest
     * bounce, lit, stools facing it; and too far from the Mini World's hedge for a bounce to reach it.
     */
    @Test
    void theTrampolineIsSlimeBehindAPaddedRimWithRoomToBounce() {
        Box t = ClubhousePlanner.trampoline(BOX);
        double peak = PartyRoom.height(PartyRoom.BOUNCE);
        assertTrue(peak > 2.5 && peak < PartyRoom.CAP, "about three blocks, under the cap: " + peak);
        for (int x = t.minX(); x <= t.maxX(); x++) {
            for (int z = t.minZ(); z <= t.maxZ(); z++) {
                assertEquals(ClubhousePlanner.SLIME, at(x, FLOOR, z), "slime at " + where(x, z));
                for (int y = FEET; y < FEET + PartyRoom.CAP + TALL; y++) {
                    assertTrue(passable(at(x, y, z)), "room to bounce at " + where(x, z) + " y " + (y - FLOOR));
                }
                assertTrue(LIGHT.getOrDefault(key(x, FEET, z), 0) >= 4, "lit");
            }
        }
        int gaps = 0;
        for (int k = ClubhousePlanner.TRAMP_Z0; k <= ClubhousePlanner.TRAMP_RIM_Z; k++) {
            String rim = rel(ClubhousePlanner.TRAMP_RIM_X, 1, k);
            if (rim == null) {
                gaps++;
                continue;
            }
            assertTrue(rim.endsWith("_wool"), "a padded rim: " + rim);
            assertEquals(ClubhousePlanner.PIT_RIM, rel(ClubhousePlanner.TRAMP_RIM_X, 2, k));
        }
        assertEquals(ClubhousePlanner.TRAMP_GAP_Z.length, gaps, "a way in");
        for (int i = ClubhousePlanner.TRAMP_RIM_X; i <= ClubhousePlanner.TRAMP_X1; i++) {
            assertTrue(rel(i, 1, ClubhousePlanner.TRAMP_RIM_Z).endsWith("_wool"), "the south rim");
        }
        // a bounce never carries anyone onto the hedge: the furthest it goes while over the hedge's top
        double hedgeOver = 2.0; // the hedge's top over the slime's
        int ticks = 0;
        double y = 0;
        double v = PartyRoom.BOUNCE;
        while (v > 0 || y > hedgeOver) {
            y += v;
            v = (v - 0.08) * 0.98;
            ticks++;
        }
        double reach = ticks * 0.29; // sprinting in the air
        assertTrue(ClubhousePlanner.MINI_Z0 - (ClubhousePlanner.TRAMP_Z1 + 1) > reach, "out of a bounce's reach: "
                + reach);
        // stools facing it
        List<ClubhousePlanner.Seat> seats = ClubhousePlanner.trophySeats(BOX);
        assertEquals(ClubhousePlanner.PARTY_STOOLS.length, seats.size(), "the four stools (plan 17: no armchairs)");
        for (int[] s : ClubhousePlanner.PARTY_STOOLS) {
            assertEquals(ClubhousePlanner.VIEW_STOOL, rel(s[0], 1, s[1]));
        }
    }

    /**
     * The Mini World: hedged in two high all round (or the room's wall), nobody hops in or out but by its two doorways;
     * every floor of it walked on at full size from the way in; its doll's house's two floors walked on, up the steps;
     * every piece of furniture a hop up from a floor with room over it; no hedge climbed; and nowhere in the whole Party
     * Room is a space a small visitor fits in but a full-size one doesn't, so growing back anywhere sticks nobody.
     */
    @Test
    void theMiniWorldIsHedgedInWalkedAtFullSizeAndHasNoSmallOnlySpace() {
        // hedged in: its edge is hedge (two high), a doorway or the room's wall
        int doors = 0;
        for (int x = MINI.minX(); x <= MINI.maxX(); x++) {
            for (int z = MINI.minZ(); z <= MINI.maxZ(); z++) {
                boolean edge = x == MINI.minX() || z == MINI.minZ(); // plan 17: its east and back are the room's
                if (!edge) {
                    continue;
                }
                boolean door = false;
                for (ClubhousePlanner.Place3 d : ClubhousePlanner.miniDoors(BOX)) {
                    door |= Math.floor(d.x()) == x && Math.floor(d.z()) == z;
                }
                if (door) {
                    doors++;
                    assertEquals(ClubhousePlanner.ARCH_SILL, at(x, FLOOR, z), "its sill, in the floor");
                    assertNull(at(x, FEET, z), "a flat floor under the lintel: no step up");
                    assertNull(at(x, FEET + 1, z), "two high to walk through");
                    assertEquals(ClubhousePlanner.ARCH, at(x, FEET + 2, z), "under its lintel");
                    continue;
                }
                assertFalse(passable(at(x, FEET, z)) || passable(at(x, FEET + 1, z)), "two high at " + where(x, z));
            }
        }
        assertEquals(2, doors);
        assertEquals(ROOM.maxX(), MINI.maxX(), "to the room's east wall");
        assertEquals(ROOM.maxZ(), MINI.maxZ(), "plan 17: to the room's back wall");
        int[] lintel = ClubhousePlanner.miniLintel(BOX);
        assertEquals(ClubhousePlanner.ARCH, at(lintel[0], lintel[1], lintel[2]), "the lintel says the Mini World is there");
        assertEquals(Material.PURPLE_CONCRETE, Material.matchMaterial(ClubhousePlanner.ARCH));
        // walked at full size from the party floor, through the way in
        Map<Long, List<Surface>> all = surfaces(ROOM);
        ClubhousePlanner.Place3 in = ClubhousePlanner.miniDoors(BOX).get(0);
        Surface start = floorAt(all, (int) Math.floor(in.x()), (int) Math.floor(in.z()) - 1, FEET);
        Set<Surface> walked = walked(all, start);
        double upFloor = FLOOR + ClubhousePlanner.HOUSE_UP + 1;
        int floors = 0;
        int ups = 0;
        for (List<Surface> col : all.values()) {
            for (Surface s : col) {
                boolean inMini = MINI.contains(s.x(), FEET, s.z());
                boolean ground = s.h() < FEET + 0.1 && s.room() >= TALL;
                int hx = s.x() - BOX.minX();
                int hz = s.z() - BOX.minZ();
                boolean house = hx >= ClubhousePlanner.HOUSE_X0 && hx <= ClubhousePlanner.HOUSE_X1
                        && hz > ClubhousePlanner.HOUSE_Z0 && hz < ClubhousePlanner.HOUSE_Z1;
                boolean upstairs = house && s.h() >= upFloor - 1e-9 && s.h() < upFloor + 0.1 && s.room() >= TALL;
                if (ground || upstairs) {
                    assertTrue(walked.contains(s), "walked to at full size: " + where(s.x(), s.z()) + " at " + (s.h()
                            - FLOOR));
                    floors += inMini ? 1 : 0;
                    ups += upstairs ? 1 : 0;
                }
            }
        }
        assertTrue(floors > 60, "the Mini World's floors: " + floors);
        assertTrue(ups >= 8, "the doll's house's upper floor: " + ups);
        // everywhere a small visitor gets to (hopping too), a full-size one fits: growing back there sticks nobody; and
        // nobody, small or not, gets onto a hedge or a doorway's top
        Set<Surface> small = reached(all, start, SMALL, HOP);
        assertTrue(small.containsAll(walked));
        // 0.61.0: small and tiny from the bar's drink at once, a quarter of a block: everywhere that body gets but the
        // mouse hole, a full-size one fits too (the drink wearing off, or the Mini World's size coming off, sticks
        // nobody); the mouse hole is the only way into the Mouse House, and nobody grows in it (BarDrinks)
        Set<Surface> tiny = reached(all, start, TINY, HOP);
        assertTrue(tiny.containsAll(small));
        Box hole = ClubhousePlanner.mouseHole(BOX);
        for (Surface s : tiny) {
            if (s.x() == hole.minX() && s.z() == hole.minZ() && Math.abs(s.h() - hole.minY()) < 0.01) {
                assertTrue(s.room() >= TINY && s.room() < SMALL, "the mouse hole: only the tiniest fit");
                continue;
            }
            assertTrue(s.room() >= TALL, "a space only a tiny visitor fits at " + where(s.x(), s.z()) + " at "
                    + (s.h() - FLOOR) + " (" + s.room() + " high): " + way(s));
        }
        int furniture = 0;
        for (Surface s : tiny) {
            if (s.x() == hole.minX() && s.z() == hole.minZ() && Math.abs(s.h() - hole.minY()) < 0.01) {
                continue; // the mouse hole: a step through a wall (the Mouse House's tests)
            }
            assertTrue(s.room() >= TINY, "a space only a small visitor fits at " + where(s.x(), s.z()) + " at "
                    + (s.h() - FLOOR) + " (" + s.room() + " high)");
            String under = at(s.x(), (int) Math.round(s.h()) - 1, s.z());
            boolean raised = s.h() > FEET + 0.5; // (the doorways' sills and the dance floor's tiles are in the floor)
            assertFalse(ClubhousePlanner.SHRUB.equals(under) || ClubhousePlanner.PLANTER.equals(under)
                    || (raised && (ClubhousePlanner.ARCH.equals(under) || ClubhousePlanner.ARCH_CAP.equals(under))),
                    "never on a hedge's or a doorway's top: " + way(s));
            String feetIn = at(s.x(), feet(s), s.z()); // (in an armchair's arm is no place: ClubhousePlannerTest's rule)
            assertTrue((feetIn != null && feetIn.contains("_trapdoor"))
                    || LIGHT.getOrDefault(key(s.x(), feet(s), s.z()), 0) >= 4, "lit wherever anyone gets: "
                    + where(s.x(), s.z()) + " at " + (s.h() - FLOOR));
            furniture += MINI.contains(s.x(), FEET, s.z()) && !walked.contains(s) ? 1 : 0;
        }
        assertTrue(furniture >= 8, "chunky furniture to climb onto: " + furniture);
    }

    /** The maze: three by four little rooms, in at the doorway, out by the doll's house, its gold middle off the way. */
    @Test
    void theMazeHasAWayThroughAndItsPrizeAtItsMiddleOffTheWay() {
        int cells = 0;
        for (int i = ClubhousePlanner.MINI_X0; i <= ClubhousePlanner.MAZE_X1; i++) {
            for (int k = ClubhousePlanner.MINI_Z0; k <= ClubhousePlanner.MAZE_Z1; k++) {
                if (ClubhousePlanner.mazeCell(i, k)) {
                    cells++;
                    assertEquals(ClubhousePlanner.LIGHT, rel(i, 0, k), "lit from under its grass");
                }
            }
        }
        assertEquals(12, cells);
        assertEquals(11, ClubhousePlanner.MAZE_OPEN.length, "a tree: every room joined, one way between any two");
        int[] g = ClubhousePlanner.MAZE_GOAL;
        assertTrue(ClubhousePlanner.mazeCell(g[0], g[1]));
        assertEquals(ClubhousePlanner.GOAL_CARPET, rel(g[0], 1, g[1]), "its middle is gold");
        int ways = 0;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            ways += ClubhousePlanner.mazeOpen(g[0] + d[0], g[1] + d[1]) ? 1 : 0;
        }
        assertEquals(1, ways, "a dead end: off the way through");
        // the way through: from the doorway's room to the way out, not through the gold room
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{ClubhousePlanner.MINI_DOOR[0], ClubhousePlanner.MINI_DOOR[1] + 1});
        boolean out = false;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (!seen.add(key(c[0], 0, c[1]))) {
                continue;
            }
            if (c[0] == ClubhousePlanner.MAZE_EXIT[0] && c[1] == ClubhousePlanner.MAZE_EXIT[1]) {
                out = true;
            }
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0];
                int z = c[1] + d[1];
                if ((ClubhousePlanner.mazeCell(x, z) || ClubhousePlanner.mazeOpen(x, z)) && !(x == g[0] && z == g[1])) {
                    q.add(new int[]{x, z});
                }
            }
        }
        assertTrue(out, "a way through");
        assertEquals(ClubhousePlanner.MAZE_X1, ClubhousePlanner.MAZE_EXIT[0], "out on its east side");
        // the prize on it: a cake and a star
        List<ClubhousePlanner.Prop> decor = ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH);
        ClubhousePlanner.Place3 goal = ClubhousePlanner.mazeGoal(BOX);
        for (String k : List.of("party.goal.cake", "party.goal.star")) {
            ClubhousePlanner.Prop p = decor.stream().filter(x -> x.key().equals(k)).findFirst().orElseThrow();
            assertTrue(Math.floor(p.x()) == Math.floor(goal.x()) && Math.floor(p.z()) == Math.floor(goal.z()), k);
        }
        assertTrue(PartyRoom.atGoal(goal, goal.x(), goal.y() + RegularSpots.CARPET, goal.z()));
        assertFalse(PartyRoom.atGoal(goal, goal.x() + 1, goal.y(), goal.z()));
        assertFalse(PartyRoom.atGoal(goal, goal.x(), goal.y() + 3, goal.z()), "not over it");
    }

    /** The doll's house: two floors, the steps up walled on the maze's side, a railing upstairs, lamps in its walls. */
    @Test
    void theDollsHouseHasTwoFloorsAndChunkyFurniture() {
        int x0 = ClubhousePlanner.HOUSE_X0;
        int up = ClubhousePlanner.HOUSE_UP;
        for (int i = x0; i <= ClubhousePlanner.HOUSE_X1; i++) {
            for (int k = ClubhousePlanner.HOUSE_Z0 + 1; k < ClubhousePlanner.HOUSE_Z1; k++) {
                String f = rel(i, up, k);
                assertTrue(ClubhousePlanner.DOLL_FLOOR.equals(f) || ClubhousePlanner.LIGHT.equals(f), "an upper floor: " + f);
                for (int j = 1; j < up; j++) {
                    String b = rel(i, j, k);
                    assertTrue(b == null || !passable(b), "nothing thin downstairs to squeeze under");
                }
            }
        }
        for (int n = 0; n < ClubhousePlanner.STEP_Z.length; n++) {
            int k = ClubhousePlanner.STEP_Z[n];
            assertEquals(ClubhousePlanner.DOLL_STAIRS, rel(ClubhousePlanner.PORCH_X, n + 1, k), "a stair");
            for (int j = 1; j <= ClubhousePlanner.SIDE_TOP; j++) {
                assertEquals(ClubhousePlanner.DOLL_WALL, rel(ClubhousePlanner.PORCH_X - 1, j, k), "walled on the maze's side");
            }
        }
        assertEquals(ClubhousePlanner.CLOTH, rel(ClubhousePlanner.DOLL_TABLE[0], 1, ClubhousePlanner.DOLL_TABLE[1]),
                "a kitchen table");
        assertTrue(rel(ClubhousePlanner.DOLL_TABLE[0], 1, ClubhousePlanner.DOLL_TABLE[1] - 1).contains("_stairs"),
                "and its chair");
        int lamps = 0;
        for (int[] l : ClubhousePlanner.HOUSE_LAMPS) {
            assertEquals(15, ClubhousePlanner.lightOf(rel(l[0], l[1], l[2])), "a lamp in its wall");
            lamps++;
        }
        assertTrue(lamps >= 4);
        int rails = 0;
        for (int k = ClubhousePlanner.HOUSE_Z0 + 1; k < ClubhousePlanner.HOUSE_Z1; k++) {
            String r = rel(x0, up + 1, k);
            if (k == ClubhousePlanner.HOUSE_MID_Z) {
                assertNull(r, "the landing is open");
            } else {
                assertTrue(r.contains("_fence"), "a railing: " + r);
                rails++;
            }
        }
        assertEquals(5, rails);
    }

    /**
     * Plan 17 (merged: the ground floor from Hide and Seek's bigger Mini World, the upstairs from the High Parlor): the
     * cups left the Party Room (the Mini World runs to its back wall) for the trophy hall upstairs, the secret room's
     * front half, and "Photo time!" with them; the secret room's door is a tiny one at the back of the Mini World's
     * cave, its return a step out of it, both inside the Mini World; a wing at its old size keeps all of them.
     */
    @Test
    void theCupsAreInTheTrophyHallAndTheSecretDoorIsTinyInTheCave() {
        Box hall = ClubhousePlanner.secretInside(BOX);
        List<ClubhousePlanner.Pedestal> ps = ClubhousePlanner.pedestals(BOX);
        assertEquals(3 + ClubhousePlanner.RECORD_PEDESTALS, ps.size(), "the podium's three and the eight records");
        for (ClubhousePlanner.Pedestal p : ps) {
            for (ClubhousePlanner.Place3 c : List.of(p.trophy(), p.head())) {
                assertTrue(hall.contains(c.x(), c.y(), c.z()), "in the trophy hall upstairs: " + c);
                assertFalse(ROOM.contains(c.x(), c.y(), c.z()), "not in the Party Room: " + c);
            }
        }
        assertEquals(3 + ClubhousePlanner.RECORD_PEDESTALS, ClubhousePlanner.pedestals(OLD).size(),
                "a wing at its old size keeps its Trophy Room");
        assertEquals(3, SITE.podium().size(), "Photo time!'s three places");
        for (ClubhouseSite.Spot sp : SITE.podium()) {
            assertTrue(hall.contains(sp.x(), sp.y(), sp.z()), "Photo time! in the trophy hall: " + sp);
        }
        for (int x = ROOM.minX(); x <= ROOM.maxX(); x++) {
            for (int z = ROOM.minZ(); z <= ROOM.maxZ(); z++) {
                for (int y = FEET; y <= FEET + 3; y++) {
                    String b = at(x, y, z);
                    assertFalse(ClubhousePlanner.PEDESTAL.equals(b) || ClubhousePlanner.GOLD.equals(b)
                            || ClubhousePlanner.TROPHY_RUG.equals(b), "nothing of the trophy end at " + where(x, z));
                }
            }
        }
        assertTrue(ClubhousePlanner.trophySeats(BOX).size() == ClubhousePlanner.PARTY_STOOLS.length, "its stools");
        ClubhousePlanner.Place3 door = ClubhousePlanner.secretDoor(BOX);
        assertTrue(ClubhousePlanner.tinySecretDoor(BOX));
        assertFalse(ClubhousePlanner.tinySecretDoor(OLD));
        assertTrue(MINI.contains(door.x() + 0.5, door.y(), door.z() + 0.5), "in the Mini World");
        assertEquals(BOX.minX() + ClubhousePlanner.CAVE_X0, (int) door.x(), "at the cave's back");
        assertEquals(BOX.minZ() + ClubhousePlanner.CAVE_Z, (int) door.z());
        assertFalse(WalkGrid.free(at((int) door.x() - 1, FEET, (int) door.z())), "against the hedge behind it");
        ClubhouseSite.Spot back = ClubhousePlanner.secretReturn(BOX);
        assertTrue(MINI.contains(back.x(), back.y(), back.z()), "back into the Mini World, small");
        assertNull(at((int) Math.floor(back.x()), FEET, (int) Math.floor(back.z())), "room to stand");
        assertNull(at((int) Math.floor(back.x()), FEET + 1, (int) Math.floor(back.z())));
        ClubhousePlanner.Place3 oldDoor = ClubhousePlanner.secretDoor(OLD);
        assertEquals(OLD.minZ() + ClubhousePlanner.z1(OLD), (int) oldDoor.z(), "the old room's dark door where it was");
    }

    /** The regulars never go into the Mini World: no place of theirs there, no cell of their grid. */
    @Test
    void theRegularsKeepOutOfTheMiniWorld() {
        WalkGrid g = RegularWays.of(SITE, ClubhousePlanner.Rooms.BOTH).grid();
        for (int x = MINI.minX(); x <= MINI.maxX(); x++) {
            for (int z = MINI.minZ(); z <= MINI.maxZ(); z++) {
                for (int y = MINI.minY(); y <= MINI.maxY(); y++) {
                    assertNull(g.cell(x, y, z), "no regular's cell at " + where(x, z));
                }
            }
        }
        for (RegularSpots.Spot s : RegularSpots.of(SITE, ClubhousePlanner.Rooms.BOTH)) {
            assertFalse(MINI.contains(s.x(), s.y(), s.z()), "no place there: " + s);
        }
        // and it is a grid of the room without it all the same: the whole grid has the cells there
        WalkGrid whole = WalkGrid.build(B, SITE.plan().half());
        assertNotNull(whole.at(BOX.minX() + ClubhousePlanner.MAZE_GOAL[0] + 0.5, FEET + RegularSpots.CARPET,
                BOX.minZ() + ClubhousePlanner.MAZE_GOAL[1] + 0.5), "the maze is walkable, only not theirs");
    }

    /**
     * Plan 17, the Mouse House (the owner's design): its mouse hole is the only way in, and only the tiniest (small and
     * tiny from the bar's drink at once) fit through it, never one only Mini-World small; its room is two blocks high
     * everywhere; its window out is reached from every place in it, at both sizes, and nobody comes back in by it, at
     * any size, walking, hopping, or bounced off the trampoline; and its treat isn't seen from outside.
     */
    @Test
    void theMouseHouseLetsOnlyTheTiniestInAndEveryoneOut() {
        Map<Long, List<Surface>> all = surfaces(ROOM);
        ClubhousePlanner.Place3 in = ClubhousePlanner.miniDoors(BOX).get(0);
        Surface start = floorAt(all, (int) Math.floor(in.x()), (int) Math.floor(in.z()) - 1, FEET);
        Box nook = ClubhousePlanner.mouseRoom(BOX);
        Box hole = ClubhousePlanner.mouseHole(BOX);
        Predicate<Surface> inNook = sf -> nook.contains(sf.x() + 0.5, sf.h() + 0.01, sf.z() + 0.5);
        List<Surface> floor = new ArrayList<>();
        for (List<Surface> col : all.values()) {
            for (Surface sf : col) {
                if (inNook.test(sf)) {
                    floor.add(sf);
                    assertTrue(sf.room() >= 2.0 - 1e-9, "two blocks high in the Mouse House at " + where(sf.x(), sf.z()));
                }
            }
        }
        assertTrue(floor.size() >= 4, "a room: " + floor.size());
        assertTrue(MINI.contains(nook.minX(), nook.minY(), nook.minZ()) && MINI.contains(nook.maxX(), nook.maxY(),
                nook.maxZ()), "inside the Mini World: anyone in it stays Mini-World small");
        // the hole: half a block of room; the only way in
        Surface gap = floorAt(all, hole.minX(), hole.minZ(), hole.minY());
        assertEquals(0.5, gap.room(), 1e-9, "a half-block hole");
        assertTrue(TINY < gap.room() && SMALL > gap.room(), "only the tiniest fit through");
        Set<Surface> tiny = reached(all, start, TINY, HOP);
        Set<Surface> small = reached(all, start, SMALL, HOP);
        Set<Surface> full = reached(all, start, TALL, HOP);
        assertTrue(tiny.containsAll(floor), "the tiniest get in, everywhere in it");
        for (Set<Surface> outside : List.of(small, full)) {
            assertTrue(outside.stream().noneMatch(inNook), "nobody bigger gets in");
            assertFalse(outside.contains(gap), "nor into the hole");
        }
        // the hole stopped up: nobody at all gets in, at any size (the window is no way in)
        Map<Long, List<Surface>> shut = new HashMap<>(all);
        shut.put(key(hole.minX(), 0, hole.minZ()), all.get(key(hole.minX(), 0, hole.minZ())).stream()
                .filter(sf -> sf != gap).toList());
        for (double body : List.of(TINY, SMALL, TALL)) {
            assertTrue(reached(shut, floorAt(shut, (int) Math.floor(in.x()), (int) Math.floor(in.z()) - 1, FEET), body,
                    HOP).stream().noneMatch(inNook), "no way in but the hole, at " + body);
        }
        // the window out: from every place in the room, at both sizes, out to the meadow (two blocks down)
        int[] w = ClubhousePlanner.MOUSE_OUT;
        Surface window = floorAt(all, BOX.minX() + w[0], BOX.minZ() + w[1], FEET + ClubhousePlanner.MOUSE_UP);
        Surface below = floorAt(all, BOX.minX() + w[0], BOX.minZ() + w[1] + 1, FEET);
        assertTrue(window.h() - below.h() >= 1.5 + 1e-9 && window.h() - below.h() > HOP, "a drop nobody hops back up");
        for (Surface sf : floor) {
            for (double body : List.of(TINY, SMALL)) {
                Set<Surface> out = reached(all, sf, body, HOP);
                assertTrue(out.contains(below), "out by the window from " + where(sf.x(), sf.z()) + " at " + body);
                assertTrue(out.contains(start), "and on out of the Mini World");
            }
        }
        // round the window, nothing anyone stands on is within a hop of it (diagonals too): nobody climbs in by it
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                for (Surface sf : all.getOrDefault(key(window.x() + dx, 0, window.z() + dz), List.of())) {
                    if (!inNook.test(sf) && sf != window && full.contains(sf)) {
                        assertTrue(window.h() - sf.h() > HOP, "nothing to climb in from at " + where(sf.x(), sf.z()));
                    }
                }
            }
        }
        // the trampoline's highest bounce is nowhere near it
        Box t = ClubhousePlanner.trampoline(BOX);
        assertTrue(Math.abs(window.z() - t.maxZ()) > 12, "far from the trampoline");
        // the treat: in the room, out of sight of the hole (a pillar between) and of the window (below its sill)
        ClubhousePlanner.Place3 treat = ClubhousePlanner.mouseTreat(BOX);
        assertTrue(nook.contains(treat.x(), treat.y(), treat.z()));
        int[] pil = ClubhousePlanner.MOUSE_PILLAR;
        assertEquals(ClubhousePlanner.MOUSE_HOLE[0], pil[0], "the pillar between the hole and the treat");
        assertTrue(pil[1] > ClubhousePlanner.MOUSE_HOLE[1] && pil[1] < ClubhousePlanner.MOUSE_TREAT[1]);
        assertEquals(ClubhousePlanner.MOUSE_HOLE[0], ClubhousePlanner.MOUSE_TREAT[0]);
        assertFalse(passable(rel(pil[0], ClubhousePlanner.MOUSE_UP + 1, pil[1])));
        assertFalse(passable(rel(pil[0], ClubhousePlanner.MOUSE_UP + 2, pil[1])));
        assertTrue(FEET + ClubhousePlanner.MOUSE_UP > FEET + 1.62, "its floor over a full-size eye on the meadow");
        // live: who is in the hole and in the house
        assertTrue(PartyRoom.inMouseHole(hole, hole.minX() + 0.5, hole.minY(), hole.minZ() + 0.5));
        assertTrue(PartyRoom.inMouseHole(hole, hole.minX() + 0.1, hole.minY() + 0.3, hole.minZ() + 0.9));
        assertFalse(PartyRoom.inMouseHole(hole, hole.minX() + 0.5, hole.minY(), hole.minZ() - 0.5), "on the doorstep");
        assertFalse(PartyRoom.inMouseHole(hole, hole.minX() + 0.5, hole.minY(), hole.minZ() + 1.5), "in the room");
        assertTrue(PartyRoom.inMouseHouse(hole, nook, hole.minX() + 0.5, hole.minY(), hole.minZ() + 1.5));
        assertFalse(PartyRoom.inMouseHouse(hole, nook, below.x() + 0.5, below.h(), below.z() + 0.5), "out");
        assertFalse(PartyRoom.inMouseHouse(null, null, 0, 0, 0));
        ClubhouseSite.Spot out = ClubhousePlanner.mouseOut(BOX);
        assertTrue(MINI.contains(out.x(), out.y(), out.z()), "put out onto the Mini World's floor");
        assertTrue(full.contains(floorAt(all, (int) Math.floor(out.x()), (int) Math.floor(out.z()), FEET)),
                "where anyone stands at full size");
    }

    /**
     * Plan 17, the Mini World's meadow: the castle's lookout up its stair and down its slide, the toadstool to stand
     * under, the cave two blocks high with the tiny door at its back, the shrink-bottle stand by the doorways.
     */
    @Test
    void theMeadowHasACastleAToadstoolACaveAndTheStandIsByTheDoorways() {
        Map<Long, List<Surface>> all = surfaces(ROOM);
        ClubhousePlanner.Place3 in = ClubhousePlanner.miniDoors(BOX).get(0);
        Surface start = floorAt(all, (int) Math.floor(in.x()), (int) Math.floor(in.z()) - 1, FEET);
        Set<Surface> walked = walked(all, start);
        // the lookout: walked to at full size, up the stair; over the hedges
        int look = FEET + ClubhousePlanner.CASTLE_UP;
        int seen = 0;
        for (int i = ClubhousePlanner.CASTLE_X0; i <= ClubhousePlanner.MINI_X1; i++) {
            for (int k = ClubhousePlanner.CASTLE_Z0; k <= ClubhousePlanner.MINI_Z1; k++) {
                for (Surface sf : all.get(key(BOX.minX() + i, 0, BOX.minZ() + k))) {
                    if (Math.abs(sf.h() - look) < 0.01) {
                        assertTrue(walked.contains(sf), "the lookout walked to at " + i + "," + k);
                        assertTrue(sf.room() >= TALL);
                        seen++;
                    }
                }
            }
        }
        assertTrue(seen >= 12, "a lookout: " + seen);
        assertTrue(look + PartyRoom.MINI * 1.62 > FEET + 2, "a small visitor sees over the hedges from it");
        // the slide's foot and the stair's foot are on the meadow
        Surface slideFoot = floorAt(all, BOX.minX() + ClubhousePlanner.CASTLE_X0 - ClubhousePlanner.CASTLE_UP - 1,
                BOX.minZ() + ClubhousePlanner.MINI_Z1, FEET + RegularSpots.CARPET);
        assertTrue(walked.contains(slideFoot));
        // the toadstool: three blocks to stand under its cap
        int[] t = ClubhousePlanner.TOADSTOOL;
        Surface under = floorAt(all, BOX.minX() + t[0] - 1, BOX.minZ() + t[1], FEET + RegularSpots.CARPET);
        assertTrue(under.room() >= 2.9, "room under the cap: " + under.room());
        assertTrue(walked.contains(under));
        // the cave: two high, walked to its back
        for (int i = ClubhousePlanner.CAVE_X0; i <= ClubhousePlanner.CAVE_X1; i++) {
            Surface c = floorAt(all, BOX.minX() + i, BOX.minZ() + ClubhousePlanner.CAVE_Z, FEET);
            assertEquals(2.0, c.room(), 1e-9, "two blocks high in the cave");
            assertTrue(walked.contains(c));
        }
        // the stand: a shelf on the party floor, by both doorways, outside the Mini World
        int[] st = ClubhousePlanner.stand(BOX);
        assertTrue(at(st[0], st[1], st[2]).contains("_shelf"), "a shelf");
        assertFalse(MINI.contains(st[0] + 0.5, st[1], st[2] + 0.5), "outside the Mini World");
        for (ClubhousePlanner.Place3 d : ClubhousePlanner.miniDoors(BOX)) {
            assertTrue(Math.hypot(d.x() - st[0], d.z() - st[2]) < 12, "near the doorway at " + d);
        }
        assertTrue(Math.hypot(in.x() - st[0], in.z() - st[2]) < 4, "right by the way in");
        // the garden path ends at the side doorway; a hedge beyond it to the back wall, never climbed
        int[] side = ClubhousePlanner.MINI_SIDE_DOOR;
        assertTrue(walked.contains(floorAt(all, BOX.minX() + ClubhousePlanner.GARDEN_X1, BOX.minZ() + side[1],
                FEET + RegularSpots.CARPET)), "the garden path to the side doorway");
        for (int k = ClubhousePlanner.GARDEN_Z1 + 1; k <= ClubhousePlanner.MINI_Z1; k++) {
            assertEquals(ClubhousePlanner.SHRUB, rel(ClubhousePlanner.GARDEN_X0, 2, k), "a hedge beyond it");
        }
    }

    // ---- the live parts --------------------------------------------------------------------------------------------

    @Test
    void aVisitorIsSmallOnlyInTheMiniWorld() {
        ClubhousePlanner.Place3 door = ClubhousePlanner.miniDoors(BOX).get(0);
        assertTrue(PartyRoom.smallAt(MINI, true, false, door.x(), door.y(), door.z()), "in its doorway");
        assertFalse(PartyRoom.smallAt(MINI, true, false, door.x(), door.y(), door.z() - 1), "a step out");
        assertFalse(PartyRoom.smallAt(MINI, false, false, door.x(), door.y(), door.z() + 1), "not a visitor");
        assertFalse(PartyRoom.smallAt(MINI, true, true, door.x(), door.y(), door.z() + 1), "a spectator watching");
        assertFalse(PartyRoom.smallAt(null, true, false, door.x(), door.y(), door.z() + 1), "no Mini World");
        ClubhousePlanner.Place3 goal = ClubhousePlanner.mazeGoal(BOX);
        assertTrue(PartyRoom.smallAt(MINI, true, false, goal.x(), goal.y(), goal.z()));
        assertTrue(PartyRoom.MINI >= 0.25 && PartyRoom.MINI <= 0.35);
        // small enough to feel tiny, too big to fit where only an azalea's stem is (half a block under its top)
        assertTrue(SMALL > 0.5, "a small visitor is still taller than half a block: " + SMALL);
    }

    @Test
    void theTrampolineBouncesALandingStopsAtTheCapAndACrouchStops() {
        assertEquals(PartyRoom.Jump.BOUNCE, PartyRoom.jump(0, true, false, false, Integer.MAX_VALUE));
        assertEquals(PartyRoom.Jump.BOUNCE, PartyRoom.jump(0.03, true, false, false, PartyRoom.BOUNCE_TICKS));
        assertEquals(PartyRoom.Jump.NONE, PartyRoom.jump(0, true, true, false, 100), "a crouch: no bounce");
        assertEquals(PartyRoom.Jump.NONE, PartyRoom.jump(0, false, false, false, 100), "no slime: no bounce");
        assertEquals(PartyRoom.Jump.NONE, PartyRoom.jump(0, true, false, true, 100), "flying: no bounce");
        assertEquals(PartyRoom.Jump.NONE, PartyRoom.jump(0, true, false, false, 2), "a landing is one bounce");
        assertEquals(PartyRoom.Jump.NONE, PartyRoom.jump(1.5, true, false, false, 100), "in the air");
        assertEquals(PartyRoom.Jump.STOP, PartyRoom.jump(PartyRoom.CAP + 0.1, true, false, false, 100), "too high");
        assertTrue(PartyRoom.height(0.42) > 1.0 && PartyRoom.height(0.42) < 1.3, "a plain jump: "
                + PartyRoom.height(0.42));
    }

    /**
     * The ball pit's balls (the owner: "The ball pit in the arcade would be amazing if the balls moved!!"): pushed away
     * from whoever is in it, harder the nearer and the faster, and never out of the pit, whatever the push.
     */
    @Test
    void theBallsArePushedAwayAndNeverLeaveThePit() {
        Box pit = ClubhousePlanner.ballPitInside(BOX);
        List<ClubhousePlanner.Prop> balls = ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH).stream()
                .filter(p -> p.key().startsWith("arcade.ball.")).toList();
        assertTrue(balls.size() >= 100);
        Random r = new Random(15);
        int pushed = 0;
        for (int n = 0; n < 5_000; n++) {
            ClubhousePlanner.Prop b = balls.get(r.nextInt(balls.size()));
            double fx = pit.minX() - 1 + r.nextDouble() * (pit.maxX() - pit.minX() + 3);
            double fz = pit.minZ() - 1 + r.nextDouble() * (pit.maxZ() - pit.minZ() + 3);
            double[] to = BallPit.pushed(pit, b.sx() / 2.0, b.x(), b.y(), b.z(), fx, fz, r.nextDouble() * 0.8,
                    r.nextDouble());
            if (to == null) {
                assertTrue(Math.hypot(b.x() - fx, b.z() - fz) > BallPit.REACH, "only the far ones are left");
                continue;
            }
            pushed++;
            double half = b.sx() / 2.0;
            assertTrue(to[0] - half >= pit.minX() - 1e-9 && to[0] + half <= pit.maxX() + 1 + 1e-9, "inside the walls");
            assertTrue(to[2] - half >= pit.minZ() - 1e-9 && to[2] + half <= pit.maxZ() + 1 + 1e-9, "inside the walls");
            assertTrue(to[1] > pit.minY() && to[1] <= pit.maxY() + 0.6 + 1e-9, "on the floor to a little over the rim");
            assertTrue(Math.hypot(to[0] - fx, to[2] - fz) >= Math.hypot(b.x() - fx, b.z() - fz) - 0.3, "away, or at"
                    + " the wall");
        }
        assertTrue(pushed > 500, "pushed: " + pushed);
        // every ball's own place is inside the walls already (so going back is never out)
        for (ClubhousePlanner.Prop b : balls) {
            double[] k = BallPit.keep(pit, b.sx() / 2.0, b.x(), b.y(), b.z());
            assertEquals(b.x(), k[0], 1e-9);
            assertEquals(b.z(), k[2], 1e-9);
            assertEquals(b.y(), k[1], 1e-9, "its place is a place it may be");
        }
        // a jump in pushes further than a step
        ClubhousePlanner.Prop b = balls.get(0);
        double[] slow = BallPit.pushed(pit, 0.25, b.x(), b.y(), b.z(), b.x() - 0.6, b.z(), 0.0, 0.5);
        double[] fast = BallPit.pushed(pit, 0.25, b.x(), b.y(), b.z(), b.x() - 0.6, b.z(), 0.6, 0.5);
        assertTrue(fast[1] >= slow[1], "higher");
        assertTrue(Math.abs(fast[0] - b.x()) >= Math.abs(slow[0] - b.x()) - 1e-9, "further");
        assertNull(ClubhousePlanner.decor(OLD, ClubhousePlanner.Rooms.BOTH).stream()
                .filter(p -> p.key().startsWith("arcade.ball.")).findFirst().orElse(null), "no pit at the old size");
    }

    /** A bunting flag is turned on its corner about its own middle: its middle stays on its place. */
    @Test
    void aBuntingFlagTurnsAboutItsMiddle() {
        Transformation t = ClubDecor.diamond(0.3f, 0.3f, 0.03f);
        Vector3f middle = new Vector3f(0.15f, 0.15f, 0.015f);
        Vector3f drawn = t.getLeftRotation().transform(new Vector3f(middle)).add(t.getTranslation());
        assertEquals(0, drawn.length(), 1e-6, "its middle on its place");
        Vector3f corner = t.getLeftRotation().transform(new Vector3f(0.3f, 0.3f, 0f)).add(t.getTranslation());
        assertEquals(0, corner.x(), 1e-6, "a corner straight up: a diamond");
        assertTrue(corner.y() > 0.2);
    }

    /** Plan 15, the secret room tidied to match: its trophies in its far half, a runner from the door to its big cup. */
    @Test
    void theSecretRoomsTrophiesAreAtItsFarEndWithARunnerToItsCup() {
        List<ClubhousePlanner.Place3> shelf = ClubhousePlanner.secretShelf(BOX);
        assertTrue(shelf.size() >= 30, "room for many trophies: " + shelf.size());
        for (ClubhousePlanner.Place3 t : shelf) {
            assertTrue(t.z() >= BOX.minZ() + ClubhousePlanner.SECRET_LEDGE_Z0, "in the far half: " + t);
        }
        ClubhousePlanner.Place3 cup = ClubhousePlanner.secretCentre(BOX);
        assertEquals(BOX.minZ() + ClubhousePlanner.GROWN_SECRET_CZ + 1.0, cup.z(), 1e-9, "plan 19: on its plinth");
        assertEquals(ClubhousePlanner.PEDESTAL, at((int) Math.floor(cup.x()), (int) cup.y() - 1, (int) Math.floor(cup.z())));
        int up = BOX.minY() + ClubhousePlanner.UP_FLOOR + 1;
        ClubhouseSite.Spot in = ClubhousePlanner.secretArrival(BOX);
        for (int k = (int) Math.floor(in.z()); k < BOX.minZ() + TrophyHall.STAGE_Z - 1; k++) {
            if (k == TrophyHall.STAGE_Z - 4 + BOX.minZ()) {
                continue; // plan 19: the gold ring of the stage's own rug, which the runner leads onto
            }
            assertEquals(ClubhousePlanner.TROPHY_RUG, at((int) Math.floor(cup.x()), up, k), "the runner to the podium");
        }
        // the old size's room is as it was
        List<ClubhousePlanner.Place3> oldShelf = ClubhousePlanner.secretShelf(OLD);
        assertEquals(34, oldShelf.size(), "seventeen a row, as before");
    }
}
