package com.dierks.homecraft.games.castle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A real body in the castle: 0.6 wide and 1.8 tall, on an eighth-of-a-block grid, among blocks with the shapes the game
 * gives them (a fence is a post with arms, a stair two boxes or three). {@link CastleWalk} asks which floor lies beside
 * which; this asks what the planner can't see: whether a body slips between two posts, falls through a slot beside a
 * walk, or can't step out of a corner it stepped into.
 *
 * <p>{@link #shape} was compared with the 26.2 server's own collision shapes for every block the castle is built of.
 */
final class CastleBody {

    /** Steps in a block. */
    static final int Q = 8;
    private static final double HALF = 0.3;
    private static final double TALL = 1.8;
    private static final double STEP = 0.6;
    private static final double E = 1e-7;
    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double[][] FULL = {{0, 0, 0, 1, 1, 1}};

    /** Where the feet are: x and z in eighths, y in thousandths. {@code y < 0} is the void. */
    record Feet(int x, int z, int y) {
        double px() {
            return x / (double) Q;
        }

        double py() {
            return y / 1000.0;
        }

        double pz() {
            return z / (double) Q;
        }

        /** The cell they are over, for a message. */
        String cell() {
            return (int) Math.floor(px()) + "," + py() + "," + (int) Math.floor(pz());
        }
    }

    private final int sx;
    private final int sy;
    private final int sz;
    /** Boxes in castle offsets by cell, with an empty cell all round. */
    private final double[][][] boxes;

    CastleBody(CastleBuilder b) {
        sx = b.sx + 4;
        sy = b.sy + 4;
        sz = b.sz + 4;
        boxes = new double[sx * sy * sz][][];
        Map<String, double[][]> known = new HashMap<>();
        for (int y = 0; y < b.sy; y++) {
            for (int z = 0; z < b.sz; z++) {
                for (int x = 0; x < b.sx; x++) {
                    String s = b.get(x, y, z);
                    double[][] shape = s == null ? new double[0][] : known.computeIfAbsent(s, CastleBody::shape);
                    if (shape.length == 0) {
                        continue;
                    }
                    double[][] here = new double[shape.length][];
                    for (int i = 0; i < here.length; i++) {
                        double[] a = shape[i];
                        here[i] = new double[]{x + a[0], y + a[1], z + a[2], x + a[3], y + a[4], z + a[5]};
                    }
                    boxes[at(x, y, z)] = here;
                }
            }
        }
    }

    private int at(int x, int y, int z) {
        return ((y + 2) * sz + z + 2) * sx + x + 2;
    }

    private double[][] in(int x, int y, int z) {
        return x < -2 || y < -2 || z < -2 || x >= sx - 2 || y >= sy - 2 || z >= sz - 2 ? null : boxes[at(x, y, z)];
    }

    // ---- shapes ----------------------------------------------------------------------------------------------------

    /** What a block is to a body: boxes in its cell, {x0, y0, z0, x1, y1, z1}. */
    static double[][] shape(String state) {
        String id = CastleBuilder.id(state);
        if (CastleBlocks.solid(state).length == 0) {
            return new double[0][];
        }
        if (id.endsWith("_stairs")) {
            return stairs(state);
        }
        if (id.endsWith("_fence")) {
            List<double[]> out = new ArrayList<>();
            out.add(px(6, 0, 6, 10, 24, 10));
            double[][] arms = {px(6, 0, 0, 10, 24, 6), px(10, 0, 6, 16, 24, 10), px(6, 0, 10, 10, 24, 16), px(0, 0, 6, 6, 24, 10)};
            for (int d = 0; d < 4; d++) {
                if ("true".equals(CastleBuilder.prop(state, CastleBuilder.DIRS[d]))) {
                    out.add(arms[d]);
                }
            }
            return out.toArray(new double[0][]);
        }
        if (id.endsWith("_slab")) {
            return new double[][]{"bottom".equals(CastleBuilder.prop(state, "type")) ? px(0, 0, 0, 16, 8, 16)
                    : px(0, 8, 0, 16, 16, 16)};
        }
        if (id.endsWith("_carpet")) {
            return new double[][]{px(0, 0, 0, 16, 1, 16)};
        }
        if (id.endsWith("_door")) {
            return new double[][]{"north".equals(CastleBuilder.prop(state, "facing")) ? px(0, 0, 13, 16, 16, 16)
                    : px(0, 0, 0, 16, 16, 3)};
        }
        if (id.endsWith("_bed")) { // three beds side by side, their heads to the west
            double x = "head".equals(CastleBuilder.prop(state, "part")) ? 0 : 13;
            return new double[][]{px(0, 3, 0, 16, 9, 16), px(x, 0, 0, x + 3, 3, 3), px(x, 0, 13, x + 3, 3, 16)};
        }
        if (id.startsWith("potted_")) {
            return new double[][]{px(5, 0, 5, 11, 6, 11)};
        }
        return switch (id) {
            case "lantern" -> "true".equals(CastleBuilder.prop(state, "hanging"))
                    ? new double[][]{px(5, 1, 5, 11, 8, 11), px(6, 8, 6, 10, 10, 10)}
                    : new double[][]{px(5, 0, 5, 11, 7, 11), px(6, 7, 6, 10, 9, 10)};
            case "iron_chain" -> new double[][]{px(6.5, 0, 6.5, 9.5, 16, 9.5)};
            case "waxed_lightning_rod", "end_rod" -> new double[][]{px(6, 0, 6, 10, 16, 10)};
            case "flowering_azalea" -> new double[][]{px(6, 0, 6, 10, 8, 10), px(0, 8, 0, 16, 16, 16)};
            case "decorated_pot" -> new double[][]{px(1, 0, 1, 15, 16, 15)};
            case "chest" -> new double[][]{px(1, 0, 1, 15, 14, 15)};
            case "lily_pad" -> new double[][]{px(1, 0, 1, 15, 1.5, 15)};
            case "pink_candle" -> new double[][]{px(5, 0, 6, 10, 6, 11)};
            case "lectern" -> new double[][]{px(0, 0, 0, 16, 2, 16), px(4, 2, 4, 12, 14, 12)};
            case "bell" -> new double[][]{px(0, 0, 4, 16, 16, 12)};
            default -> FULL;
        };
    }

    private static double[] px(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new double[]{x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16};
    }

    /** A half block, and its other half over the quarters its way and its corner fill. */
    private static double[][] stairs(String state) {
        int f = List.of(CastleBuilder.DIRS).indexOf(CastleBuilder.prop(state, "facing"));
        boolean top = "top".equals(CastleBuilder.prop(state, "half"));
        String turn = CastleBuilder.prop(state, "shape");
        List<double[]> out = new ArrayList<>();
        out.add(top ? px(0, 8, 0, 16, 16, 16) : px(0, 0, 0, 16, 8, 16));
        int left = f + 3 & 3;
        int side = turn.endsWith("_left") ? left : left + 2 & 3;
        for (int k = 0; k < 4; k++) { // the four quarters: the front two, and what a corner takes or gives
            int ahead = k < 2 ? f : f + 2 & 3;
            int beside = k % 2 == 0 ? side : side + 2 & 3;
            boolean filled = turn.startsWith("outer") ? k == 0 : turn.startsWith("inner") ? k != 3 : k < 2;
            if (filled) {
                int dx = CastleBuilder.DX[ahead] + CastleBuilder.DX[beside];
                int dz = CastleBuilder.DZ[ahead] + CastleBuilder.DZ[beside];
                double x = dx > 0 ? 8 : 0;
                double z = dz > 0 ? 8 : 0;
                out.add(px(x, top ? 0 : 8, z, x + 8, top ? 8 : 16, z + 8));
            }
        }
        return out.toArray(new double[0][]);
    }

    // ---- moving ------------------------------------------------------------------------------------------------------

    /** Whether a body with its feet at (x, y, z) and its head at {@code top} touches nothing. */
    boolean free(double x, double y, double z, double top) {
        double x0 = x - HALF + E;
        double x1 = x + HALF - E;
        double z0 = z - HALF + E;
        double z1 = z + HALF - E;
        for (int by = (int) Math.floor(y + E) - 1; by <= (int) Math.floor(top - E); by++) {
            for (int bz = (int) Math.floor(z0); bz <= (int) Math.floor(z1); bz++) {
                for (int bx = (int) Math.floor(x0); bx <= (int) Math.floor(x1); bx++) {
                    double[][] all = in(bx, by, bz);
                    if (all == null) {
                        continue;
                    }
                    for (double[] a : all) {
                        if (a[0] < x1 && a[3] > x0 && a[2] < z1 && a[5] > z0 && a[1] < top - E && a[4] > y + E) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /** The highest thing under a body whose feet are at (x, y, z), or -99 over the void. */
    double ground(double x, double y, double z) {
        double x0 = x - HALF + E;
        double x1 = x + HALF - E;
        double z0 = z - HALF + E;
        double z1 = z + HALF - E;
        double best = -99;
        for (int by = (int) Math.floor(y); by >= -1 && best < by; by--) {
            for (int bz = (int) Math.floor(z0); bz <= (int) Math.floor(z1); bz++) {
                for (int bx = (int) Math.floor(x0); bx <= (int) Math.floor(x1); bx++) {
                    for (int k = by; k >= by - 1; k--) { // a fence is taller than its cell
                        double[][] all = in(bx, k, bz);
                        if (all == null) {
                            continue;
                        }
                        for (double[] a : all) {
                            if (a[0] < x1 && a[3] > x0 && a[2] < z1 && a[5] > z0 && a[4] <= y + 10 * E) {
                                best = Math.max(best, a[4]);
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    static Feet feet(double x, double y, double z) {
        return new Feet((int) Math.round(x * Q), (int) Math.round(z * Q), (int) Math.round(y * 1000));
    }

    /** An eighth of a block that way, up a step if there is one and down whatever there is; {@code null}: a wall. */
    private Feet step(Feet s, int[] way) {
        double x = s.px() + way[0] / (double) Q;
        double z = s.pz() + way[1] / (double) Q;
        double y = s.py();
        if (free(x, y, z, y + TALL)) {
            return feet(x, ground(x, y, z), z);
        }
        for (int k = 1; k <= 10; k++) {
            double h = k == 10 ? STEP : k / 16.0;
            if (!free(s.px(), y, s.pz(), y + h + TALL)) {
                return null;
            }
            if (free(x, y + h, z, y + h + TALL)) {
                return feet(x, ground(x, y + h, z), z);
            }
        }
        return null;
    }

    /** Everywhere one eighth of a block away on foot. */
    List<Feet> beside(Feet s) {
        List<Feet> out = new ArrayList<>(8);
        for (int[] way : WAYS) {
            Feet t = step(s, way);
            if (t != null) {
                out.add(t);
            }
        }
        return out;
    }

    /** A jump that way at a speed in blocks a tick: where it lands, or {@code null} where that is no place on the grid. */
    private Feet jump(Feet s, double angle, double speed) {
        double x = s.px();
        double y = s.py();
        double z = s.pz();
        double dx = Math.cos(angle) * speed;
        double dz = Math.sin(angle) * speed;
        double up = 0.42;
        double top = y;
        for (int t = 0; t < 400; t++) {
            if (up > 0) {
                double to = y + up;
                while (to > y && !free(x, y, z, to + TALL)) {
                    to -= 0.05;
                }
                if (to < y + up - 1e-9) {
                    up = 0;
                }
                y = Math.max(to, y);
            } else {
                double g = ground(x, y, z);
                if (g >= y + up - 1e-9) {
                    return g < 0 ? feet(x, -99, z) : landed(x, g, z);
                }
                y += up;
            }
            if (y < 0) {
                return feet(x, -99, z);
            }
            top = Math.max(top, y);
            up = (up - (top - y > SafeFall.DROP ? 0.01 : 0.08)) * 0.98;
            if (free(x + dx, y, z, y + TALL)) {
                x += dx;
            }
            if (free(x, y, z + dz, y + TALL)) {
                z += dz;
            }
        }
        return null;
    }

    private Feet landed(double x, double y, double z) {
        Feet best = null;
        double near = 9;
        for (int a = -1; a <= 1; a++) {
            for (int c = -1; c <= 1; c++) {
                double gx = (Math.round(x * Q) + a) / (double) Q;
                double gz = (Math.round(z * Q) + c) / (double) Q;
                double d = Math.hypot(gx - x, gz - z);
                if (d < near && free(gx, y, gz, y + TALL) && Math.abs(ground(gx, y, gz) - y) < 1e-6) {
                    near = d;
                    best = feet(gx, y, gz);
                }
            }
        }
        return best;
    }

    // ---- everywhere -----------------------------------------------------------------------------------------------------

    /**
     * Everywhere a body gets to from (x, y, z), and from where.
     *
     * @param seen  every place, with one it was come to from
     * @param stuck the places with no way back
     */
    record Roamed(Map<Feet, Feet> seen, Set<Feet> stuck) {
    }

    /**
     * Roam from (x, y, z): on foot, and with {@code jumps} also with a jump each of eight ways, walking and at a sprint,
     * from every half block.
     */
    Roamed roam(double x, double y, double z, boolean jumps) {
        Feet from = feet(x, y, z);
        Map<Feet, Feet> seen = new HashMap<>(1 << 20);
        Map<Feet, List<Feet>> to = new HashMap<>(1 << 20);
        ArrayDeque<Feet> q = new ArrayDeque<>();
        seen.put(from, from);
        q.add(from);
        while (!q.isEmpty()) {
            Feet s = q.poll();
            if (s.y() < 0) {
                continue;
            }
            List<Feet> next = beside(s);
            if (jumps && s.x() % 4 == 0 && s.z() % 4 == 0) {
                for (int k = 0; k < 8; k++) {
                    next.add(jump(s, k * Math.PI / 4, 0.2));
                    next.add(jump(s, k * Math.PI / 4, 0.34));
                }
            }
            for (Feet t : next) {
                if (t == null) {
                    continue;
                }
                to.computeIfAbsent(t, k -> new ArrayList<>(8)).add(s);
                if (seen.putIfAbsent(t, s) == null) {
                    q.add(t);
                }
            }
        }
        Set<Feet> back = new HashSet<>(seen.size() * 2);
        back.add(from);
        q.add(from);
        while (!q.isEmpty()) {
            for (Feet t : to.getOrDefault(q.poll(), List.of())) {
                if (back.add(t)) {
                    q.add(t);
                }
            }
        }
        Set<Feet> stuck = new HashSet<>(seen.keySet());
        stuck.removeAll(back);
        return new Roamed(seen, stuck);
    }
}
