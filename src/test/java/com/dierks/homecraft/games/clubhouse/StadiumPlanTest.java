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
        assertEquals(12, seats.size());
        assertEquals(1, seats.get(1).x() - seats.get(0).x(), "the first two sit beside each other");
        for (StadiumPlan.Seat s : seats) {
            for (double[] to : new double[][]{{-10, -26.65, 0.3}, {110, -26.65, 0.3}, {-10, 26.65, 1.5}, {110, 26.65, 1.5}, {50, 26.65, 0.3}, {50, 0, 0}, {-10, 0, 0.3}, {110, 0, 0.3}, {-10, 3, 13}, {110, 3, 13}}) {
                sees(s, field.atX(to[0], to[1]), field.atY(to[2]), field.atZ(to[0], to[1]));
            }
            for (double x = -20; x <= 20; x += 20) { // and the board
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
    }

    /** Wherever he walks and jumps from there, he stays in the box at midfield. */
    @Test
    void nobodyGetsOutOfHisRows() {
        Set<Long> seen = new HashSet<>();
        java.util.ArrayDeque<int[]> go = new java.util.ArrayDeque<>();
        ClubhouseSite.Spot from = StadiumPlan.stand(BOX);
        go.add(new int[]{(int) Math.floor(from.x()) - BOX.minX(), (int) from.y() - BOX.minY(), (int) Math.floor(from.z()) - BOX.minZ()});
        while (!go.isEmpty()) {
            int[] c = go.poll();
            if (!walkedThrough(at(c[0], c[1], c[2])) || !seen.add(key(c[0], c[1], c[2]))) {
                continue;
            }
            assertTrue(StadiumPlan.inBox(c[0], c[2]) && c[1] >= StadiumPlan.LOW && c[1] < StadiumPlan.HIGH + 3, "out at " + c[0] + " " + c[1] + " " + c[2]);
            assertTrue(StadiumPlan.walks(BOX, BOX.minX() + c[0] + 0.5, BOX.minY() + c[1], BOX.minZ() + c[2] + 0.5));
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
        assertTrue(seen.size() > 40);
        for (int i = StadiumPlan.BOX_X0 + 1; i < StadiumPlan.BOX_X1; i++) { // and sees no sky under the door
            assertFalse(seenThrough(at(i, StadiumPlan.HIGH - 1, StadiumPlan.BOX_Z2)));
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
                if (y < 0 || StadiumPlan.inBox(i, Math.min(k, k < 89 ? StadiumPlan.BOX_Z2 : k))) { // nobody sits right behind the box
                    continue;
                }
                int x = i;
                int z = k;
                int best = lamps.stream().mapToInt(l -> 15 - Math.abs(l[0] - x) - Math.abs(l[1] - y) - Math.abs(l[2] - z)).max().orElse(0);
                assertTrue(best >= 7, "dark at " + i + " " + y + " " + k + ": " + best);
            }
        }
    }

    /** The people sit on the rows and nobody in the box at midfield. */
    @Test
    void everybodyHasASeat() {
        List<StadiumCrowd.Piece> all = StadiumCrowd.pieces();
        assertTrue(all.size() > 90 && all.size() < 130, all.size() + " pieces");
        for (StadiumCrowd.Piece p : all) {
            double way = Math.toRadians(p.yaw());
            double fx = -Math.sin(way);
            double fz = Math.cos(way);
            for (int row = 0; row < 4; row++) {
                for (double side = -p.wide() / 2.0 + 0.5; side <= p.wide() / 2.0; side++) {
                    double x = p.x() - fx * (row + 0.2) + fz * side;
                    double z = p.z() - fz * (row + 0.2) - fx * side;
                    int i = (int) Math.floor(x);
                    int k = (int) Math.floor(z);
                    assertFalse(StadiumPlan.inBox(i, k), "somebody sits in the box: " + p);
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
