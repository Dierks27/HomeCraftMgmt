package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.Place;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stadium as it is planned: every seat sees all of the field, it is bright by night, nobody gets out of his rows, and nothing of it is a game of chance. */
class StadiumPlanTest {

    private static final Box BOX = ClubhouseSettings.defaults().stadiumBox();
    private static final ClubhouseSite SITE = StadiumPlan.plan(BOX);
    private static final Map<Long, String> BLOCKS = new HashMap<>();

    static {
        for (BlockOp op : SITE.plan().ops()) {
            BLOCKS.put(key(op.x() - BOX.minX(), op.y() - BOX.minY(), op.z() - BOX.minZ()), SITE.plan().blockOf(op));
        }
    }

    private static long key(int x, int y, int z) {
        return (long) x << 40 | (long) y << 20 | z;
    }

    private static String at(int x, int y, int z) {
        return BLOCKS.getOrDefault(key(x, y, z), "minecraft:air");
    }

    private static boolean seenThrough(String b) {
        return b.equals("minecraft:air") || b.startsWith("minecraft:light[") || b.startsWith("minecraft:barrier");
    }

    private static boolean walkedThrough(String b) {
        return b.equals("minecraft:air") || b.startsWith("minecraft:light[");
    }

    @Test
    void itFitsItsBoxAndSaysNothing() {
        for (BlockOp op : SITE.plan().ops()) {
            assertTrue(BOX.contains(op.x(), op.y(), op.z()));
        }
        assertTrue(SITE.plan().signs().isEmpty());
        assertTrue(SITE.plan().ops().size() < 60_000, SITE.plan().ops().size() + " blocks");
        assertEquals(SITE.plan().hash(), StadiumPlan.plan(BOX).plan().hash());
    }

    /** From every seat's eyes to the corners of the field, the feet of both goals and the middle, over whoever sits in the row before. */
    @Test
    void everySeatSeesTheWholeField() {
        Place field = StadiumPlan.field(BOX);
        List<StadiumPlan.Seat> seats = StadiumPlan.seats(BOX);
        assertEquals(30, seats.size());
        for (StadiumPlan.Stand s : StadiumPlan.Stand.values()) {
            List<StadiumPlan.Seat> here = seats.stream().filter(x -> x.stand() == s).toList();
            assertEquals(s == StadiumPlan.Stand.LOW ? 12 : 6, here.size());
            assertEquals(1, Math.hypot(here.get(1).x() - here.get(0).x(), here.get(1).z() - here.get(0).z()), "the first two sit beside each other");
            for (StadiumPlan.Seat x : here) {
                assertEquals(s, StadiumPlan.where(BOX, x.x(), x.y(), x.z()));
                double way = Math.toRadians(x.yaw());
                double ahead = (BOX.minX() + 88 - x.x()) * -Math.sin(way) + (BOX.minZ() + 50 - x.z()) * Math.cos(way);
                assertTrue(ahead > 30, "he looks at the field: " + x);
            }
            assertEquals(s, StadiumPlan.where(BOX, StadiumPlan.stand(BOX, s).x(), StadiumPlan.stand(BOX, s).y(), StadiumPlan.stand(BOX, s).z()));
        }
        for (StadiumPlan.Seat s : seats) {
            for (double[] to : new double[][]{{-10, -26.65, 0.3}, {110, -26.65, 0.3}, {-10, 26.65, 1.5}, {110, 26.65, 1.5}, {50, 26.65, 0.3}, {50, 0, 0}, {-10, 0, 0.3}, {110, 0, 0.3}, {-10, 3, 13}, {110, 3, 13}}) {
                sees(s, field.atX(to[0], to[1]), field.atY(to[2]), field.atZ(to[0], to[1]));
            }
            for (double x = -20; x <= 20; x += 20) { // and the board, from the ends across the corner
                sees(s, BOX.minX() + 88 + x, BOX.minY() + StadiumPlan.BOARD_FOOT + 1, BOX.minZ() + StadiumPlan.BOARD_Z + 0.1);
            }
        }
    }

    private static void sees(StadiumPlan.Seat s, double x, double y, double z) {
        double ex = s.x();
        double ey = s.y() + 1.15;
        double ez = s.z();
        for (double a = 0; a < 0.995; a += 0.0005) {
            int i = (int) Math.floor(ex + (x - ex) * a) - BOX.minX();
            int j = (int) Math.floor(ey + (y - ey) * a) - BOX.minY();
            int k = (int) Math.floor(ez + (z - ez) * a) - BOX.minZ();
            boolean overSlab = at(i, j, k).contains("_slab") && (ey + (y - ey) * a) % 1 >= 0.5;
            assertTrue(overSlab || seenThrough(at(i, j, k)), at(i, j, k) + " at " + i + " " + j + " " + k + " hides " + x + " " + y + " " + z + " from " + s);
        }
        // nor do the people on their feet, their arms up, in the middle of a jump; but those at the board's foot may wave before it
        for (StadiumCrowd.Piece p : StadiumCrowd.pieces()) {
            double way = Math.toRadians(p.yaw());
            double fx = -Math.sin(way);
            double fz = Math.cos(way);
            for (int row = 0; row < 4 && y < BOX.minY() + 20; row++) {
                if (p.box() == s.stand() && !(p.before() && row < 2)) {
                    continue; // he does not see them: he sits there
                }
                double px = BOX.minX() + p.x() - fx * row;
                double pz = BOX.minZ() + p.z() - fz * row;
                double way0 = (ex - px) * fx + (ez - pz) * fz;
                double way1 = (x - px) * fx + (z - pz) * fz;
                if (way0 * way1 >= 0) {
                    continue;
                }
                double a = way0 / (way0 - way1);
                double side = (ex + (x - ex) * a - px) * fz - (ez + (z - ez) * a - pz) * fx;
                double up = ey + (y - ey) * a - BOX.minY() - p.y() - row;
                assertTrue(Math.abs(side) > p.wide() / 2.0 || up > 2.35 || up < 0, "row " + row + " of " + p + " hides " + x + " " + y + " " + z + " from " + s);
            }
        }
    }

    /** Wherever he walks and jumps from there, he stays in the box he sits in. */
    @Test
    void nobodyGetsOutOfHisRows() {
        for (StadiumPlan.Stand s : StadiumPlan.Stand.values()) {
            staysIn(s);
        }
    }

    private static void staysIn(StadiumPlan.Stand s) {
        Set<Long> seen = new HashSet<>();
        java.util.ArrayDeque<int[]> go = new java.util.ArrayDeque<>();
        ClubhouseSite.Spot from = StadiumPlan.stand(BOX, s);
        go.add(new int[]{(int) Math.floor(from.x()) - BOX.minX(), (int) from.y() - BOX.minY(), (int) Math.floor(from.z()) - BOX.minZ()});
        while (!go.isEmpty()) {
            int[] c = go.poll();
            if (!walkedThrough(at(c[0], c[1], c[2])) || !seen.add(key(c[0], c[1], c[2]))) {
                continue;
            }
            assertEquals(s, StadiumPlan.where(BOX, BOX.minX() + c[0] + 0.5, BOX.minY() + c[1], BOX.minZ() + c[2] + 0.5), "out at " + c[0] + " " + c[1] + " " + c[2]);
            boolean ground = !walkedThrough(at(c[0], c[1] - 1, c[2]));
            go.add(new int[]{c[0], c[1] - 1, c[2]});
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                go.add(new int[]{c[0] + d[0], c[1], c[2] + d[1]});
                if (ground) { // he jumps up a block, or from a seat's slab a little higher
                    go.add(new int[]{c[0] + d[0], c[1] + 1, c[2] + d[1]});
                    go.add(new int[]{c[0], c[1] + 1, c[2]});
                }
            }
        }
        assertTrue(seen.size() > 40, s + " " + seen.size());
        for (StadiumPlan.Seat seat : StadiumPlan.seats(BOX)) { // and he can walk to every seat and to the door
            long feet = key((int) Math.floor(seat.x()) - BOX.minX(), (int) Math.ceil(seat.y()) - BOX.minY(), (int) Math.floor(seat.z()) - BOX.minZ());
            assertTrue(seat.stand() != s || seen.contains(feet), "no way to " + seat);
        }
        ClubhouseSite.Spot door = StadiumPlan.door(BOX, s);
        double way = Math.toRadians(door.yaw());
        for (int side = -1; side <= 1; side += 2) {
            double x = door.x() - BOX.minX() + side * 0.5 * Math.cos(way);
            double z = door.z() - BOX.minZ() + side * 0.5 * Math.sin(way);
            assertTrue(seen.contains(key((int) Math.floor(x - 0.5 * Math.sin(way)), (int) door.y() - BOX.minY(), (int) Math.floor(z + 0.5 * Math.cos(way)))), "no way to the door of " + s);
            String leaf = at((int) Math.floor(x + 0.5 * Math.sin(way)), (int) door.y() - BOX.minY(), (int) Math.floor(z - 0.5 * Math.cos(way)));
            assertFalse(seenThrough(at((int) Math.floor(x + 0.5 * Math.sin(way)), (int) door.y() - BOX.minY() - 1, (int) Math.floor(z - 0.5 * Math.cos(way)))), "sky under the door of " + s);
            assertTrue(leaf.startsWith("minecraft:iron_door[facing=" + (door.yaw() == 180 ? "north" : door.yaw() < 0 ? "east" : "west")), s + ": " + leaf);
        }
    }

    /** The way from one to the next, and what is written down of it. */
    @Test
    void oneClickAfterTheOther() {
        assertEquals(StadiumPlan.Stand.HIGH, StadiumPlan.Stand.LOW.next());
        assertEquals(StadiumPlan.Stand.LEFT, StadiumPlan.Stand.HIGH.next());
        assertEquals(StadiumPlan.Stand.RIGHT, StadiumPlan.Stand.LEFT.next());
        assertEquals(StadiumPlan.Stand.LOW, StadiumPlan.Stand.RIGHT.next());
        for (StadiumPlan.Stand s : StadiumPlan.Stand.values()) {
            assertEquals(s, StadiumPlan.Stand.of(s.name().toLowerCase(java.util.Locale.ROOT)));
        }
        assertEquals(StadiumPlan.Stand.LOW, StadiumPlan.Stand.of(null));
        assertEquals(StadiumPlan.Stand.LOW, StadiumPlan.Stand.of("the roof"));
        // the stool and the cushion lie on nothing else, whatever else is in his bar
        for (boolean party : new boolean[]{true, false}) {
            for (boolean trip : new boolean[]{true, false}) {
                for (boolean call : new boolean[]{true, false}) {
                    int remote = ParlorRemote.slot(party, trip, call);
                    List<Integer> two = Stadium.slots(remote, call, trip).subList(0, 2);
                    assertEquals(2, Set.copyOf(two).size());
                    assertFalse(two.contains(remote) || call && two.contains(4) || trip && (two.contains(3) || two.contains(5)) || two.contains(0) || two.contains(8), two.toString());
                }
            }
        }
    }

    /** A thing in the middle of the field that is moved inside itself is where it should be, whichever way it looks. */
    @Test
    void everythingIsMovedFromTheMiddle() {
        for (float yaw : new float[]{0, 90, -90, 180, 45}) {
            org.joml.Vector3f v = StadiumDress.off(-70, 12, yaw);
            new org.joml.Quaternionf().rotationYXZ((float) Math.toRadians(-yaw), 0, 0).transform(v); // as the game turns a display
            assertEquals(-70, v.x, 0.001);
            assertEquals(12, v.z, 0.001);
        }
        for (StadiumPlan.Seat s : StadiumPlan.seats(BOX)) {
            assertTrue(Math.hypot(s.x() - BOX.minX() - 88, s.z() - BOX.minZ() - 50) < 100, "further from the middle the server tells him nothing of it");
        }
    }

    /** As bright by night as by day: on the turf and on every row. */
    @Test
    void noDarkSpot() {
        List<int[]> lamps = SITE.plan().ops().stream().filter(o -> SITE.plan().blockOf(o).startsWith("minecraft:light["))
                .map(o -> new int[]{o.x() - BOX.minX(), o.y() - BOX.minY(), o.z() - BOX.minZ()}).toList();
        for (int i = 0; i < StadiumPlan.SIZE_X; i++) {
            for (int k = 0; k < StadiumPlan.SIZE_Z; k++) {
                double out = StadiumPlan.out(i + 0.5, k + 0.5);
                int ring = (int) Math.floor(out);
                int y = ring < 0 ? StadiumPlan.GRASS : StadiumPlan.top(ring);
                if (y < 0 || StadiumPlan.inEnd(i, k) || StadiumPlan.inBox(i, Math.min(k, k < 89 ? StadiumPlan.BOX_Z2 : k))) { // nobody sits right behind the box
                    continue;
                }
                int x = i;
                int z = k;
                int best = lamps.stream().mapToInt(l -> 15 - Math.abs(l[0] - x) - Math.abs(l[1] - y) - Math.abs(l[2] - z)).max().orElse(0);
                assertTrue(best >= 7, "dark at " + i + " " + y + " " + k + ": " + best);
            }
        }
        for (StadiumPlan.Seat s : StadiumPlan.seats(BOX)) {
            int best = lamps.stream().mapToInt(l -> 15 - (int) (Math.abs(l[0] + 0.5 - s.x() + BOX.minX()) + Math.abs(l[1] - Math.floor(s.y()) + BOX.minY()) + Math.abs(l[2] + 0.5 - s.z() + BOX.minZ()))).max().orElse(0);
            assertTrue(best >= 9, "dark at " + s + ": " + best);
        }
    }

    /** The people sit on the rows and nobody in a box, but for those who see it from elsewhere: for them it is full, and no gap is anywhere. */
    @Test
    void everybodyHasASeat() {
        List<StadiumCrowd.Piece> all = StadiumCrowd.pieces();
        assertTrue(all.size() > 90 && all.size() < 130, all.size() + " pieces");
        for (StadiumPlan.Stand s : StadiumPlan.Stand.values()) {
            assertEquals(s == StadiumPlan.Stand.HIGH ? 0 : 2, all.stream().filter(p -> p.box() == s).count());
            assertEquals(s == StadiumPlan.Stand.HIGH || s == StadiumPlan.Stand.LOW ? 0 : 1, all.stream().filter(p -> p.box() == s && p.before()).count());
        }
        for (int g = 0; g < 3; g++) { // along each side, from one piece to the next there is an aisle at most
            int from = all.size() / 3 * g;
            List<StadiumCrowd.Piece> tier = all.subList(from, from + all.size() / 3);
            for (float yaw : new float[]{0, 180, 90, -90}) {
                double[] at = tier.stream().filter(p -> p.yaw() == yaw).mapToDouble(p -> yaw % 180 == 0 ? p.x() : p.z()).sorted().toArray();
                for (int i = 1; i < at.length; i++) {
                    assertTrue(at[i] - at[i - 1] <= 13.5, "a hole at " + at[i] + " of yaw " + yaw);
                }
            }
        }
        for (StadiumCrowd.Piece p : all) {
            if (p.box() == StadiumPlan.Stand.LOW) {
                continue; // on that box's own floor
            }
            double way = Math.toRadians(p.yaw());
            double fx = -Math.sin(way);
            double fz = Math.cos(way);
            for (int row = 0; row < 4; row++) {
                for (double side = -p.wide() / 2.0 + 0.5; side <= p.wide() / 2.0; side++) {
                    double x = p.x() - fx * (row + 0.2) + fz * side;
                    double z = p.z() - fz * (row + 0.2) - fx * side;
                    int i = (int) Math.floor(x);
                    int k = (int) Math.floor(z);
                    assertFalse(StadiumPlan.inBox(i, k) || p.box() == null && StadiumPlan.inEnd(i, k), "somebody sits in the box: " + p);
                    boolean straight = Math.abs(p.yaw() % 90) < 0.01;
                    assertTrue(!straight || StadiumPlan.top((int) Math.floor(StadiumPlan.out(x, z))) == p.y() + row, p + " row " + row + " at " + x + " " + z + ": "
                            + StadiumPlan.out(x, z));
                }
            }
        }
    }

    @Test
    void itStandsFarFromEverythingAsShipped() {
        ClubhouseSettings s = ClubhouseSettings.defaults();
        assertEquals(0, BOX.minX() % 16);
        assertEquals(0, BOX.minZ() % 16);
        assertTrue(s.domeBox().gap(BOX) > 500);
        List<com.dierks.homecraft.games.gen.engine.Regions.Extra> others = new java.util.ArrayList<>(ClubhouseRegions.extras(s));
        assertTrue(ClubhouseRegions.problems(BOX, com.dierks.homecraft.games.gen.DailySettings.defaults(), others, null, null).isEmpty());
        assertNull(s.withRooms(false, true).stadium() ? null : "off");
    }

    /** They jump when the hosts score, sit when nothing is on, the wave comes by everybody, and none of it costs much. */
    @Test
    void theyCheerAndTheWaveGoesRound() {
        StadiumCrowd crowd = new StadiumCrowd();
        int[] told = new int[1];
        boolean[] stood = new boolean[crowd.all().size()];
        StadiumCrowd.Changes count = new StadiumCrowd.Changes() {
            @Override
            public void mood(int piece) {
                told[0]++;
            }

            @Override
            public void jump(int piece) {
                told[0]++;
            }
        };
        com.dierks.homecraft.football.stage3d.Tableau t = new com.dierks.homecraft.football.stage3d.Tableau();
        crowd.all(com.dierks.homecraft.pack.StadiumArt.Mood.SIT, count);
        told[0] = 0;
        for (int i = 0; i < 100; i++) {
            crowd.next(t, count);
        }
        assertEquals(0, told[0], "nothing happens, nothing is sent");
        t.homeCheers = true;
        for (int second = 0; second < 8; second++) {
            told[0] = 0;
            for (int i = 0; i < 10; i++) {
                crowd.next(t, count);
            }
            assertTrue(told[0] <= 330, told[0] + " packets in second " + second);
            for (int i = 0; i < stood.length; i++) {
                assertEquals(com.dierks.homecraft.pack.StadiumArt.Mood.UP, crowd.mood(i));
            }
        }
        t.homeCheers = false;
        t.wave = 0;
        for (int i = 0; i < 100; i++) {
            t.wave += 2.7;
            crowd.next(t, count);
            int up = 0;
            for (int k = 0; k < stood.length; k++) {
                boolean is = crowd.mood(k) == com.dierks.homecraft.pack.StadiumArt.Mood.UP;
                stood[k] |= is;
                up += is ? 1 : 0;
            }
            assertTrue(i == 0 || up < stood.length / 3, "a wave, not everybody at once");
        }
        for (boolean b : stood) {
            assertTrue(b);
        }
        // after the whistle they stay a while, and then go home a block after the other
        t.wave = Double.NaN;
        for (int i = 0; i < 100; i++) {
            crowd.next(t, true, count);
        }
        assertEquals(0, gone(crowd));
        told[0] = 0;
        for (int i = 0; i < 10 * 45; i++) {
            crowd.next(t, true, count);
        }
        assertTrue(gone(crowd) > stood.length / 4 && gone(crowd) < stood.length, gone(crowd) + " have gone");
        assertTrue(told[0] <= stood.length, "each is told of once");
        for (int i = 0; i < 10 * 60; i++) {
            crowd.next(t, true, count);
        }
        assertEquals(stood.length, gone(crowd));
        crowd.next(t, false, count); // another play of it once more: they are back
        assertEquals(0, gone(crowd));
    }

    private static int gone(StadiumCrowd crowd) {
        int n = 0;
        for (int i = 0; i < crowd.all().size(); i++) {
            n += crowd.mood(i) == com.dierks.homecraft.pack.StadiumArt.Mood.AWAY ? 1 : 0;
        }
        return n;
    }
}
