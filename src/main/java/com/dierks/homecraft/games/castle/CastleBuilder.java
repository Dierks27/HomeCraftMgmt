package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The castle being drawn: a grid of block texts in offsets from the box's corner (x east, y up, z south), with the
 * shapes a castle is made of (walls, round towers, cones, hip roofs), and the two passes at the end that a world would
 * do by itself and a build without physics must do on paper: how stairs turn their corners and what fences join on to
 * ({@link #finish}), and how far light reaches ({@link #blockLight}).
 *
 * <p>Pure: no server, no randomness. Anything that looks scattered is {@link #hash} of its own place, so the same box
 * always holds the same castle.
 */
final class CastleBuilder {

    static final String[] DIRS = {"north", "east", "south", "west"};
    static final int[] DX = {0, 1, 0, -1};
    static final int[] DZ = {-1, 0, 1, 0};

    final int sx;
    final int sy;
    final int sz;
    private final short[] cells;
    private final List<String> palette = new ArrayList<>();
    private final Map<String, Short> index = new HashMap<>();

    CastleBuilder(int sx, int sy, int sz) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.cells = new short[sx * sy * sz];
    }

    // ---- blocks ---------------------------------------------------------------------------------------------

    private int at(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) {
            throw new IllegalArgumentException("outside the castle's box: " + x + "," + y + "," + z);
        }
        return (y * sz + z) * sx + x;
    }

    boolean inside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
    }

    /** Put a block (its whole state, without {@code minecraft:}); {@code null} is air. */
    void put(int x, int y, int z, String block) {
        int at = at(x, y, z);
        if (block == null) {
            cells[at] = 0;
            return;
        }
        Short n = index.get(block);
        if (n == null) {
            palette.add(block);
            n = (short) palette.size();
            index.put(block, n);
        }
        cells[at] = n;
    }

    /** The block there, or {@code null} for air (and for anywhere outside the box). */
    String get(int x, int y, int z) {
        int n = inside(x, y, z) ? cells[at(x, y, z)] : 0;
        return n == 0 ? null : palette.get(n - 1);
    }

    boolean air(int x, int y, int z) {
        return get(x, y, z) == null;
    }

    /** Put a block only where there is nothing yet. */
    void ifAir(int x, int y, int z, String block) {
        if (inside(x, y, z) && air(x, y, z)) {
            put(x, y, z, block);
        }
    }

    void fill(int x0, int x1, int y0, int y1, int z0, int z1, String block) {
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    put(x, y, z, block);
                }
            }
        }
    }

    void clear(int x0, int x1, int y0, int y1, int z0, int z1) {
        fill(x0, x1, y0, y1, z0, z1, null);
    }

    // ---- words for blocks -------------------------------------------------------------------------------------

    /** A stair of {@code material} rising towards {@code facing} (0 north, 1 east, 2 south, 3 west). */
    static String stair(String material, int facing, boolean upsideDown) {
        return material + "_stairs[facing=" + DIRS[facing & 3] + ",half=" + (upsideDown ? "top" : "bottom")
                + ",shape=straight,waterlogged=false]";
    }

    static String slab(String material, boolean top) {
        return material + "_slab[type=" + (top ? "top" : "bottom") + ",waterlogged=false]";
    }

    static String fence(String material) {
        return material + "_fence[east=false,north=false,south=false,waterlogged=false,west=false]";
    }

    static String leaves(String material) {
        return material + "_leaves[distance=7,persistent=true,waterlogged=false]";
    }

    static String axis(String block, char axis) {
        return block + "[axis=" + axis + "]";
    }

    static String id(String state) {
        int n = state == null ? -1 : state.indexOf('[');
        return n < 0 ? state : state.substring(0, n);
    }

    /** One property of a state, or {@code null}. */
    static String prop(String state, String key) {
        int n = state == null ? -1 : state.indexOf('[');
        if (n < 0) {
            return null;
        }
        for (String kv : state.substring(n + 1, state.length() - 1).split(",")) {
            if (kv.startsWith(key + "=")) {
                return kv.substring(key.length() + 1);
            }
        }
        return null;
    }

    static String with(String state, String key, String value) {
        String was = prop(state, key);
        return was == null ? state : state.replace(key + "=" + was, key + "=" + value);
    }

    // ---- scattering ---------------------------------------------------------------------------------------------

    /** A fixed scatter: 0 to {@code n - 1}, from a place alone. */
    static int hash(int x, int y, int z, int salt, int n) {
        int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * (int) 2654435761L);
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return Integer.remainderUnsigned(h, n);
    }

    // ---- round shapes ---------------------------------------------------------------------------------------------

    /** Whether a cell is on the round floor of radius {@code r} about a cell's middle. */
    static boolean disc(int dx, int dz, double r) {
        return r >= 0 && dx * dx + dz * dz <= r * r + r * 0.35;
    }

    /** Whether a cell is on the ring between two discs. */
    static boolean ring(int dx, int dz, double outer, double inner) {
        return disc(dx, dz, outer) && !disc(dx, dz, inner);
    }

    /** The way in, from a cell of a ring to its middle (0 north, 1 east, 2 south, 3 west). */
    static int inward(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 3 : 1) : (dz > 0 ? 0 : 2);
    }

    // ---- the end: corners and joins --------------------------------------------------------------------------------

    /** Turn every stair's corner and join every fence and pane, as the game would when they are placed by hand. */
    void finish() {
        String[] turned = new String[cells.length];
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    String s = get(x, y, z);
                    if (s == null) {
                        continue;
                    }
                    String id = id(s);
                    if (id.endsWith("_stairs")) {
                        turned[at(x, y, z)] = with(s, "shape", shape(x, y, z, s));
                    } else if (id.endsWith("_fence") || id.endsWith("_pane")) {
                        String t = s;
                        for (int d = 0; d < 4; d++) {
                            t = with(t, DIRS[d], String.valueOf(joins(id, get(x + DX[d], y, z + DZ[d]))));
                        }
                        turned[at(x, y, z)] = t;
                    }
                }
            }
        }
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    String t = turned[at(x, y, z)];
                    if (t != null) {
                        put(x, y, z, t);
                    }
                }
            }
        }
    }

    private static int facing(String state) {
        String f = prop(state, "facing");
        for (int d = 0; d < 4; d++) {
            if (DIRS[d].equals(f)) {
                return d;
            }
        }
        return 0;
    }

    private static boolean stairs(String state) {
        return state != null && id(state).endsWith("_stairs");
    }

    private String shape(int x, int y, int z, String s) {
        int f = facing(s);
        String half = prop(s, "half");
        String ahead = get(x + DX[f], y, z + DZ[f]);
        if (stairs(ahead) && half.equals(prop(ahead, "half"))) {
            int o = facing(ahead);
            if ((o - f & 1) == 1 && free(x, y, z, s, o + 2 & 3)) {
                return o == (f + 3 & 3) ? "outer_left" : "outer_right";
            }
        }
        int b = f + 2 & 3;
        String behind = get(x + DX[b], y, z + DZ[b]);
        if (stairs(behind) && half.equals(prop(behind, "half"))) {
            int o = facing(behind);
            if ((o - f & 1) == 1 && free(x, y, z, s, o)) {
                return o == (f + 3 & 3) ? "inner_left" : "inner_right";
            }
        }
        return "straight";
    }

    /** Whether the stair on side {@code d} isn't one of the same run (which would keep this one straight). */
    private boolean free(int x, int y, int z, String s, int d) {
        String o = get(x + DX[d], y, z + DZ[d]);
        return !stairs(o) || facing(o) != facing(s) || !prop(o, "half").equals(prop(s, "half"));
    }

    private static boolean joins(String id, String next) {
        if (next == null) {
            return false;
        }
        String n = id(next);
        if (id.endsWith("_fence")) {
            return n.endsWith("_fence") || CastleBlocks.full(next) && !n.endsWith("_leaves") && !n.equals("barrier")
                    && !n.endsWith("shulker_box");
        }
        return n.endsWith("_pane") || CastleBlocks.full(next) && !n.endsWith("_leaves") && !n.equals("barrier")
                && !n.endsWith("shulker_box");
    }

    // ---- light ------------------------------------------------------------------------------------------------------

    private static final int[][] SIX = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** How bright every cell is from the castle's own lamps (0 to 15), as the game spreads it. */
    byte[] blockLight() {
        byte[] light = new byte[cells.length];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    int l = CastleBlocks.glow(get(x, y, z));
                    if (l > 0) {
                        light[at(x, y, z)] = (byte) l;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        spread(light, q);
        return light;
    }

    private void spread(byte[] light, ArrayDeque<int[]> q) {
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int l = light[at(c[0], c[1], c[2])];
            for (int[] d : SIX) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                int z = c[2] + d[2];
                if (!inside(x, y, z)) {
                    continue;
                }
                String s = get(x, y, z);
                int to = l - 1;
                if (to > light[at(x, y, z)] && !CastleBlocks.opaque(s)) {
                    light[at(x, y, z)] = (byte) to;
                    q.add(new int[]{x, y, z});
                }
            }
        }
    }

    /** Put an unseen light in an empty cell and let it spread. */
    void lamp(byte[] light, int x, int y, int z) {
        put(x, y, z, CastleBlocks.LIGHT);
        light[at(x, y, z)] = 15;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y, z});
        spread(light, q);
    }

    int lightAt(byte[] light, int x, int y, int z) {
        return inside(x, y, z) ? light[at(x, y, z)] : 0;
    }

    // ---- the plan's blocks ----------------------------------------------------------------------------------------------

    /** The blocks used, spelled in full, in the order they were first used. */
    List<String> states() {
        List<String> out = new ArrayList<>();
        boolean[] used = new boolean[palette.size()];
        for (short c : cells) {
            if (c > 0) {
                used[c - 1] = true;
            }
        }
        for (int i = 0; i < used.length; i++) {
            if (used[i]) {
                out.add("minecraft:" + palette.get(i));
            }
        }
        return out;
    }

    /** One op per block, moved to where the box stands, over {@link #states}. */
    List<BlockOp> ops(Box box) {
        short[] to = new short[palette.size()];
        List<String> states = states();
        Map<String, Integer> where = new HashMap<>();
        for (int i = 0; i < states.size(); i++) {
            where.put(states.get(i), i);
        }
        for (int i = 0; i < to.length; i++) {
            to[i] = where.getOrDefault("minecraft:" + palette.get(i), 0).shortValue();
        }
        List<BlockOp> out = new ArrayList<>();
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    int c = cells[at(x, y, z)];
                    if (c > 0) {
                        out.add(new BlockOp(box.minX() + x, box.minY() + y, box.minZ() + z, to[c - 1]));
                    }
                }
            }
        }
        return out;
    }
}
