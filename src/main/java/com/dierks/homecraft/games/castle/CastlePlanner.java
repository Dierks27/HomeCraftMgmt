package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.dierks.homecraft.games.castle.CastleBuilder.axis;
import static com.dierks.homecraft.games.castle.CastleBuilder.disc;
import static com.dierks.homecraft.games.castle.CastleBuilder.fence;
import static com.dierks.homecraft.games.castle.CastleBuilder.hash;
import static com.dierks.homecraft.games.castle.CastleBuilder.inward;
import static com.dierks.homecraft.games.castle.CastleBuilder.leaves;
import static com.dierks.homecraft.games.castle.CastleBuilder.ring;
import static com.dierks.homecraft.games.castle.CastleBuilder.slab;
import static com.dierks.homecraft.games.castle.CastleBuilder.stair;

/**
 * Rosebell Castle, whole, as a pure plan: a garden island in the sky with a stream, a bridge and cherry trees, and on
 * it a white castle with pink and purple roofs and six towers. No seed: the same box always holds the same castle, and
 * {@link #ALGO} goes up when a block of it changes, so a built one is made over at its next check.
 *
 * <p><b>The lie of it</b> (offsets from the box's corner: x east, y up, z south). Visitors arrive in the south, at
 * (40, 87), and look north up the path at the gate. The ground is y {@value #GROUND}, so feet are at
 * {@value #FEET}. The great hall is in the middle with the gallery over it; the tea room is its west wing, under a
 * glass roof; the ballroom is its east wing. The great tower stands behind on the left: its winding stair goes up past
 * the gallery to the tower room, with a balcony that looks over the garden.
 *
 * <p><b>Made for someone who is four.</b> There is no door anywhere she walks, every step up is half a block (she never
 * needs to jump), nothing can be fallen off that isn't railed in, the island's edge is a hedge with an unseen wall over
 * it, and every place indoors is lit. The tests walk it.
 *
 * <p><b>The five things to look in</b> ({@link Peek}: a flowering bush, a bookcase, a vase, a hat box, a toy chest)
 * stand in thirty places and nowhere else, so what looks like a place to look in is one. The library's other shelves
 * are the chiseled kind, and the hedges are leaves.
 */
public final class CastlePlanner {

    /**
     * The plan's version: 2 keeps eight places by the path free of wild flowers, for the golden bushes; 3 has unseen lights
     * where the animals watch the fireworks; 4 has a slab for a cushion wherever somebody sits, and a shelf for the menu;
     * 5 has no such shelf any more: it was too high to see what stood on it, and the tea party puts up a lower one itself.
     */
    public static final int ALGO = 5;
    /** What its plan is called. */
    public static final String SLOT = "castle";
    /** The box, in blocks. */
    public static final int SIZE_X = 80;
    public static final int SIZE_Y = 64;
    public static final int SIZE_Z = 96;
    /** The ground's blocks, and a visitor's feet on them. */
    static final int GROUND = 15;
    static final int FEET = 16;
    /** The gallery's floor under foot, and the tower room's. */
    static final int GALLERY = 27;
    static final int ROOM = 38;
    /** The great tower's middle. */
    static final int TX = 20;
    static final int TZ = 28;
    /** The least block light where a visitor can be: indoors, and in the garden (which has the sun too). */
    static final int LIT_IN = 8;
    static final int LIT_OUT = 4;

    // ---- the blocks it is made of -------------------------------------------------------------------------------------

    private static final String QUARTZ = "smooth_quartz";
    private static final String BRICKS = "quartz_bricks";
    private static final String CALCITE = "calcite";
    private static final String CARVED = "chiseled_quartz_block";
    private static final String PILLAR = axis("quartz_pillar", 'y');
    private static final String BAND = "pink_wool";
    private static final String PURPUR = "purpur_block";
    private static final String CHERRY = "cherry_planks";
    private static final String CHERRY_WOOD = axis("stripped_cherry_wood", 'y');
    private static final String GOLD = "gold_block";
    private static final String ROD = "waxed_lightning_rod[facing=up,powered=false,waterlogged=false]";
    private static final String GLOW = axis("pearlescent_froglight", 'y');
    private static final String LANTERN = "lantern[hanging=false,waterlogged=false]";
    private static final String HANGING = "lantern[hanging=true,waterlogged=false]";
    private static final String CHAIN = "iron_chain[axis=y,waterlogged=false]";
    private static final String GRASS = "grass_block[snowy=false]";
    private static final String BLOSSOM = "spore_blossom";
    private static final String PINK_GLASS = "pink_stained_glass";
    private static final String MAGENTA_GLASS = "magenta_stained_glass";
    private static final String WHITE_GLASS = "white_stained_glass";
    private static final String RAIL = fence("cherry");
    private static final String HEDGE = leaves("azalea");
    private static final String ROSES = leaves("flowering_azalea");
    private static final String WATER_STEP = "smooth_quartz_slab[type=bottom,waterlogged=true]";

    private final CastleBuilder b = new CastleBuilder(SIZE_X, SIZE_Y, SIZE_Z);
    private final CastleSite.Places places = new CastleSite.Places();
    private final Box box;
    /** Ground the scattered flowers keep off: paths, beds, the places to tap. */
    private final Set<Long> kept = new HashSet<>();

    private CastlePlanner(Box box) {
        this.box = box;
    }

    /**
     * The castle in {@code box}.
     *
     * @throws IllegalArgumentException when the box isn't the castle's size
     */
    public static CastleSite plan(Box box) {
        if (box == null || box.sizeX() != SIZE_X || box.sizeY() != SIZE_Y || box.sizeZ() != SIZE_Z) {
            throw new IllegalArgumentException("the castle's box is " + SIZE_X + " x " + SIZE_Y + " x " + SIZE_Z + ", not "
                    + (box == null ? "missing" : box.sizeX() + " x " + box.sizeY() + " x " + box.sizeZ()));
        }
        return new CastlePlanner(box).build();
    }

    private CastleSite build() {
        island();
        walls();
        roofs();
        towers();
        gatehouse();
        greatTower();
        hollowRooms();
        openings();
        hall();
        teaRoom();
        ballroom();
        gallery();
        towerRoom();
        balcony();
        paths();
        water();
        garden();
        homeDoors();
        peeks();
        spots();
        meadow();
        hollowIsland();
        b.finish();
        CastleWalk walk = light();
        for (double[] f : FRIENDS) { // over their clouds: a night sky leaves an animal dark
            b.put((int) Math.floor(f[0]), (int) Math.floor(f[1]) + 1, (int) Math.floor(f[2]), CastleBlocks.LIGHT);
        }
        Plan plan = Plan.of(SLOT, ALGO, 0L, box, b.states(), b.ops(box), List.of(), List.of(), null, List.of(), 0L);
        return new CastleSite(plan, places, walk);
    }

    // ---- the island ---------------------------------------------------------------------------------------------------

    /** How far out a column is: up to 1 is on the island. */
    static double oval(double x, double z) {
        return StrictMath.pow(Math.abs(x - 40) / 37.5, 2.4) + StrictMath.pow(Math.abs(z - 48) / 45.5, 2.4);
    }

    /** Whether a column is the island's outermost: the hedge stands on it. */
    static boolean rim(int x, int z) {
        return oval(x, z) <= 1 && (oval(x + 1, z) > 1 || oval(x - 1, z) > 1 || oval(x, z + 1) > 1 || oval(x, z - 1) > 1);
    }

    private void island() {
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                double e = oval(x, z);
                if (e > 1) {
                    continue;
                }
                double deep = 1 + 12.5 * StrictMath.pow(1 - e, 0.55) + hash(Math.floorDiv(x, 3), 0,
                        Math.floorDiv(z, 3), 0, 3);
                int d = (int) Math.max(1, Math.min(14, deep));
                for (int k = 0; k <= d; k++) {
                    int n = hash(x, GROUND - k, z, 0, 12);
                    b.put(x, GROUND - k, z, k == 0 ? GRASS : k < 3 ? "dirt" : n < 4 ? "stone" : n < 7 ? "andesite"
                            : n < 10 ? "diorite" : n < 11 ? CALCITE : "amethyst_block");
                }
            }
        }
        for (int i = 0; i < 26; i++) { // clouds it rests on
            double a = 2 * Math.PI * i / 26;
            double c = StrictMath.cos(a);
            double s = StrictMath.sin(a);
            double x = 40 + Math.copySign(StrictMath.pow(Math.abs(c), 2 / 2.4), c) * 36;
            double z = 48 + Math.copySign(StrictMath.pow(Math.abs(s), 2 / 2.4), s) * 44;
            blob(x, 9 + hash(i, 1, 2, 0, 3), z, 3 + hash(i, 3, 3, 0, 2), 0.6, i % 3 == 0 ? "pink_wool" : "white_wool", 0);
        }
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                if (rim(x, z)) {
                    b.put(x, FEET, z, hash(x, 1, z, 0, 3) > 0 ? ROSES : HEDGE);
                    for (int y = FEET + 1; y <= FEET + 3; y++) {
                        b.put(x, y, z, CastleBlocks.BARRIER);
                    }
                    keep(x, z);
                }
            }
        }
    }

    /** A soft round lump of one block, only where there is nothing yet; {@code ragged} in 10 of its skin is left out. */
    private void blob(double cx, double cy, double cz, double r, double flat, String block, int ragged) {
        for (int x = (int) Math.floor(cx - r); x <= (int) Math.ceil(cx + r); x++) {
            for (int y = (int) Math.floor(cy - r); y <= (int) Math.ceil(cy + r); y++) {
                for (int z = (int) Math.floor(cz - r); z <= (int) Math.ceil(cz + r); z++) {
                    double d = sq(x - cx) + sq((y - cy) / flat) + sq(z - cz);
                    if (d <= r * r + 0.5 && (d < sq(r - 0.9) || hash(x, y, z, 7, 10) >= ragged)) {
                        b.ifAir(x, y, z, block);
                    }
                }
            }
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    private void keep(int x, int z) {
        kept.add((long) x << 32 | z);
    }

    private void keep(int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                keep(x, z);
            }
        }
    }

    /** The island is a shell three blocks thick: nobody ever sees inside it. */
    private void hollowIsland() {
        List<int[]> out = new ArrayList<>();
        for (int x = 2; x < SIZE_X - 2; x++) {
            for (int z = 2; z < SIZE_Z - 2; z++) {
                for (int y = 2; y < GROUND - 2; y++) {
                    if (b.air(x, y, z)) {
                        continue;
                    }
                    boolean deep = true;
                    for (int k = 1; k <= 2 && deep; k++) {
                        deep = !b.air(x + k, y, z) && !b.air(x - k, y, z) && !b.air(x, y + k, z) && !b.air(x, y - k, z)
                                && !b.air(x, y, z + k) && !b.air(x, y, z - k);
                    }
                    if (deep) {
                        out.add(new int[]{x, y, z});
                    }
                }
            }
        }
        for (int[] c : out) {
            b.put(c[0], c[1], c[2], null);
        }
    }

    // ---- walls --------------------------------------------------------------------------------------------------------

    /** The white walls' stone: smooth quartz, with quartz bricks here and there. */
    private static String stone(int x, int y, int z) {
        int n = hash(x, y, z, 0, 10);
        return n < 7 ? QUARTZ : BRICKS;
    }

    /**
     * Four walls: a carved foot, white stone, a pink band under the top, and pillars at the corners. A wing's wall that is
     * already the hall's stays the hall's.
     */
    private void shell(int x0, int x1, int z0, int z1, int high) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean ex = x == x0 || x == x1;
                boolean ez = z == z0 || z == z1;
                if (!ex && !ez) {
                    continue;
                }
                for (int y = FEET; y < FEET + high; y++) {
                    b.ifAir(x, y, z, y == FEET ? CARVED : ex && ez ? PILLAR : y == FEET + high - 2 ? BAND
                            : stone(x, y, z));
                }
            }
        }
    }

    /** The battlements round a wing: a walk one block out on brackets, with merlons on it. */
    private void crown(int x0, int x1, int z0, int z1, int y) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean ex = x == x0 - 1 || x == x1 + 1;
                boolean ez = z == z0 - 1 || z == z1 + 1;
                if (!ex && !ez) {
                    continue;
                }
                int in = ez && !ex ? (z < z0 ? 2 : 0) : x < x0 ? 1 : 3;
                b.ifAir(x, y - 1, z, stair("smooth_quartz", in, true));
                b.ifAir(x, y, z, QUARTZ);
                if ((x + z) % 2 == 0) {
                    b.ifAir(x, y + 1, z, QUARTZ);
                }
            }
        }
    }

    /** A pilaster against a wall: a carved foot and a fluted pillar up to the brackets. */
    private void pilaster(int x, int z, int high) {
        for (int y = FEET; y < FEET + high; y++) {
            b.ifAir(x, y, z, y == FEET ? CARVED : PILLAR);
        }
    }

    /**
     * A tall pointed window three wide in a wall ({@code alongX}: the wall runs east to west), leaded in diamonds, with a
     * sill outside it.
     *
     * @param out the way outside (+1 or -1 along the other axis)
     */
    private void window(int x, int z, boolean alongX, int out, int y0, int high, String main, String light) {
        for (int k = -1; k <= 1; k++) {
            int px = alongX ? x + k : x;
            int pz = alongX ? z : z + k;
            for (int y = y0; y < y0 + high - Math.abs(k); y++) {
                int n = Math.floorMod(y - y0 + Math.abs(k) * 2, 4);
                b.put(px, y, pz, n == 1 ? WHITE_GLASS : n == 3 ? light : main);
            }
            int ox = alongX ? px : px + out;
            int oz = alongX ? pz + out : pz;
            int in = alongX ? (out > 0 ? 0 : 2) : out > 0 ? 3 : 1;
            b.ifAir(ox, y0 - 1, oz, stair("smooth_quartz", in, true));
        }
    }

    private void walls() {
        shell(32, 48, 30, 54, 19);
        b.fill(33, 47, FEET + 18, FEET + 18, 31, 53, QUARTZ);
        shell(14, 32, 36, 52, 9);
        shell(48, 66, 28, 52, 14);
        b.fill(49, 65, FEET + 13, FEET + 13, 29, 51, QUARTZ);
        // the tea room's windows: south and west
        for (int x : new int[]{18, 23, 28}) {
            window(x, 52, true, 1, FEET + 2, 6, PINK_GLASS, MAGENTA_GLASS);
        }
        for (int z : new int[]{40, 44, 48}) {
            window(14, z, false, -1, FEET + 2, 6, PINK_GLASS, MAGENTA_GLASS);
        }
        // the ballroom's, twice as tall: south, east and north
        for (int x : new int[]{52, 57, 62}) {
            window(x, 52, true, 1, FEET + 2, 10, MAGENTA_GLASS, PINK_GLASS);
        }
        for (int x : new int[]{52, 57, 62}) {
            window(x, 28, true, -1, FEET + 2, 10, MAGENTA_GLASS, PINK_GLASS);
        }
        for (int z : new int[]{32, 36, 40, 44, 48}) {
            window(66, z, false, 1, FEET + 2, 10, MAGENTA_GLASS, PINK_GLASS);
        }
        // the gallery's: over the gate, over the tea room's roof, and at the back
        for (int x : new int[]{35, 40, 45}) {
            window(x, 54, true, 1, FEET + 13, 5, PINK_GLASS, MAGENTA_GLASS);
        }
        for (int z : new int[]{37, 42, 47}) {
            window(32, z, false, -1, FEET + 14, 4, PINK_GLASS, MAGENTA_GLASS);
        }
        for (int x : new int[]{36, 40, 44}) {
            window(x, 30, true, -1, FEET + 13, 4, PINK_GLASS, MAGENTA_GLASS);
        }
        for (int x : new int[]{16, 20, 21, 25, 26, 30}) {
            pilaster(x, 53, 8);
        }
        for (int z : new int[]{38, 42, 46, 50}) {
            pilaster(13, z, 8);
        }
        for (int x : new int[]{50, 54, 55, 59, 60, 64}) {
            pilaster(x, 53, 13);
            pilaster(x, 27, 13);
        }
        for (int z : new int[]{30, 34, 38, 42, 46, 50}) {
            pilaster(67, z, 13);
        }
        for (int x : new int[]{33, 34, 46, 47}) {
            pilaster(x, 29, 18);
        }
        crown(32, 48, 30, 54, FEET + 19);
        crown(14, 31, 36, 52, FEET + 9);
        crown(49, 66, 28, 52, FEET + 14);
        roseWindow();
    }

    /** The round rose window in the hall's north wall, glowing both ways: glass, light, glass, in a ring of quartz. */
    private void roseWindow() {
        for (int x = 34; x <= 46; x++) {
            for (int y = FEET; y <= FEET + 11; y++) {
                double d = Math.sqrt(sq(x - 40) + sq(y - (FEET + 5.5)));
                if (d <= 4.05) {
                    double a = StrictMath.atan2(y - (FEET + 5.5), x - 40);
                    int petal = (int) Math.floor((a + Math.PI) / (Math.PI / 4));
                    String glass = d < 1.2 ? "yellow_stained_glass" : d < 2.3 ? WHITE_GLASS : d < 3.4
                            ? petal % 2 == 0 ? MAGENTA_GLASS : PINK_GLASS : "purple_stained_glass";
                    b.put(x, y, 30, glass);
                    b.put(x, y, 29, GLOW);
                    b.put(x, y, 28, glass);
                } else if (d <= 5.1) {
                    b.put(x, y, 29, QUARTZ);
                    b.put(x, y, 28, QUARTZ);
                }
            }
        }
    }

    // ---- roofs --------------------------------------------------------------------------------------------------------

    /** A hipped roof of stairs over a rectangle, with a pink course every fourth, and a gilded ridge. */
    private void hip(int x0, int x1, int z0, int z1, int y0) {
        int y = y0;
        for (int i = 0; ; i++, y++) {
            int ax = x0 + i;
            int bx = x1 - i;
            int az = z0 + i;
            int bz = z1 - i;
            if (ax > bx || az > bz) {
                return;
            }
            boolean ridge = ax == bx || az == bz;
            String kind = i % 4 == 0 ? "cherry" : "purpur";
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    if (ridge) {
                        boolean end = az == bz ? x == ax || x == bx : z == az || z == bz;
                        b.put(x, y, z, end ? GOLD : i % 4 == 0 ? CHERRY : PURPUR);
                        b.put(x, y + 1, z, end ? ROD : RAIL);
                    } else if (x == ax || x == bx || z == az || z == bz) {
                        int in = z == az ? 2 : z == bz ? 0 : x == ax ? 1 : 3;
                        b.put(x, y, z, stair(kind, in, false));
                    }
                }
            }
            if (ridge) {
                return;
            }
        }
    }

    /** The tea room's roof: pink glass between quartz ribs, open underneath. */
    private void glassRoof(int x0, int x1, int z0, int z1, int y0) {
        for (int i = 0; ; i++) {
            int y = y0 + i;
            int ax = x0 + i;
            int bx = x1 - i;
            int az = z0 + i;
            int bz = z1 - i;
            boolean ridge = ax == bx || az == bz;
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    boolean ex = x == ax || x == bx;
                    boolean ez = z == az || z == bz;
                    if (ridge) {
                        boolean end = x == ax || x == bx;
                        b.put(x, y, z, end ? GOLD : QUARTZ);
                        b.put(x, y + 1, z, end ? ROD : fence("cherry"));
                    } else if (ex || ez) {
                        boolean corner = ex && ez;
                        boolean rib = corner || (ez ? (x - 23) % 4 == 0 : (z - 44) % 4 == 0);
                        int in = z == az ? 2 : z == bz ? 0 : x == ax ? 1 : 3;
                        b.put(x, y, z, rib ? stair("smooth_quartz", in, false)
                                : i % 3 == 2 ? WHITE_GLASS : PINK_GLASS);
                    }
                }
            }
            if (ridge) {
                return;
            }
        }
    }

    private void roofs() {
        hip(32, 48, 30, 54, FEET + 19);
        glassRoof(15, 31, 37, 51, FEET + 9);
        hip(49, 65, 29, 51, FEET + 14);
    }

    /** A cone of purpur with pink rings, its steps smoothed with stairs, a gold ball and a rod on its tip. */
    private void cone(int cx, int cz, double r, int y0, int high) {
        List<Set<Long>> layers = new ArrayList<>();
        int out = (int) Math.ceil(r) + 1;
        for (int i = 0; i < high; i++) {
            double rr = r * StrictMath.pow(1 - (double) i / high, 1.12);
            Set<Long> layer = new HashSet<>();
            for (int dx = -out; dx <= out; dx++) {
                for (int dz = -out; dz <= out; dz++) {
                    if (disc(dx, dz, rr)) {
                        layer.add(key(dx, dz));
                    }
                }
            }
            layer.add(key(0, 0));
            layers.add(layer);
        }
        for (int i = 0; i < high; i++) {
            Set<Long> here = layers.get(i);
            Set<Long> over = i + 1 < high ? layers.get(i + 1) : Set.of(key(0, 0));
            String kind = i % 4 == 0 ? "cherry" : "purpur";
            for (int dx = -out; dx <= out; dx++) {
                for (int dz = -out; dz <= out; dz++) {
                    if (!here.contains(key(dx, dz))) {
                        continue;
                    }
                    int x = cx + dx;
                    int z = cz + dz;
                    int y = y0 + i;
                    if (over.contains(key(dx, dz))) {
                        boolean skin = false;
                        for (int a = -1; a <= 1; a++) {
                            for (int c = -1; c <= 1; c++) {
                                skin |= !over.contains(key(dx + a, dz + c)) || !here.contains(key(dx + a, dz + c));
                            }
                        }
                        if (skin) {
                            b.put(x, y, z, i % 4 == 0 ? CHERRY : PURPUR);
                        }
                        continue;
                    }
                    int rise = -1;
                    int first = inward(dx, dz);
                    for (int k = 0; k < 4 && rise < 0; k++) {
                        int d = (first + new int[]{0, 1, 3, 2}[k]) % 4;
                        if (over.contains(key(dx + CastleBuilder.DX[d], dz + CastleBuilder.DZ[d]))) {
                            rise = d;
                        }
                    }
                    if (rise < 0) { // a corner between two sides: the stair turns by itself
                        for (int d = 0; d < 4 && rise < 0; d++) {
                            int e = (d + 1) % 4;
                            if (over.contains(key(dx + CastleBuilder.DX[d] + CastleBuilder.DX[e],
                                    dz + CastleBuilder.DZ[d] + CastleBuilder.DZ[e]))) {
                                rise = first == e ? e : d;
                            }
                        }
                    }
                    b.put(x, y, z, rise < 0 ? slab(kind, false) : stair(kind, rise, false));
                }
            }
        }
        b.put(cx, y0 + high, cz, GOLD);
        b.put(cx, y0 + high + 1, cz, ROD);
        if (y0 > FEET + 10) { // a tower's, not the garden pavilion's
            places.tips.add(spot(cx + 0.5, y0 + high + 1, cz + 0.5, 180, 0));
        }
    }

    private static long key(int dx, int dz) {
        return (long) dx << 32 | dz & 0xFFFFFFFFL;
    }

    // ---- towers --------------------------------------------------------------------------------------------------------

    /**
     * A round tower nobody goes into: a flared foot, pink rings, lit slits, a crown on brackets and a tall cone.
     *
     * @param over whether its wall takes the place of what stands there (a turret on the gatehouse); a tower at a
     *             wing's corner leaves the wing's own wall as the room behind it sees it
     */
    private void tower(int cx, int cz, int r, int high, int cone, boolean over) {
        int top = FEET + high;
        for (int dx = -r - 2; dx <= r + 2; dx++) {
            for (int dz = -r - 2; dz <= r + 2; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (ring(dx, dz, r, r - 1)) {
                    for (int y = FEET; y < top; y++) {
                        if (over || b.air(x, y, z) || CastleBlocks.step(b.get(x, y, z))) {
                            b.put(x, y, z, y == FEET ? CARVED : y == top - 4 || y == FEET + 5 ? BAND : stone(x, y, z));
                        }
                    }
                } else if (disc(dx, dz, r)) {
                    for (int y = FEET; y < top && over; y++) {
                        b.put(x, y, z, null);
                    }
                    b.put(x, top, z, QUARTZ);
                }
                if (ring(dx, dz, r + 1, r)) {
                    b.ifAir(x, FEET, z, stair("smooth_quartz", inward(dx, dz), false));
                    b.ifAir(x, top - 1, z, stair("smooth_quartz", inward(dx, dz), true));
                }
                if (ring(dx, dz, r + 1, r - 1)) {
                    b.put(x, top, z, QUARTZ);
                }
            }
        }
        for (int d = 0; d < 4; d++) {
            for (int y0 = FEET + 8; y0 < top - 6; y0 += 6) {
                int x = cx + CastleBuilder.DX[d] * r;
                int z = cz + CastleBuilder.DZ[d] * r;
                if (!b.air(x + CastleBuilder.DX[d], y0 + 1, z + CastleBuilder.DZ[d])) {
                    continue; // it would look into a wall
                }
                for (int y = y0; y < y0 + 3; y++) {
                    b.put(x, y, z, y == y0 + 1 ? MAGENTA_GLASS : PINK_GLASS);
                    b.put(x - CastleBuilder.DX[d], y, z - CastleBuilder.DZ[d], GLOW);
                }
            }
        }
        cone(cx, cz, r + 1.2, top + 1, cone);
    }

    private void towers() {
        tower(11, 54, 4, 22, 13, false);
        tower(69, 54, 4, 22, 13, false);
        tower(68, 28, 3, 25, 12, false);
    }

    /** The gatehouse between its two turrets: a pointed arch to walk through, and a heart of glass over it. */
    private void gatehouse() {
        for (int x = 36; x <= 44; x++) {
            for (int z = 55; z <= 58; z++) {
                for (int y = FEET; y < FEET + 14; y++) {
                    b.put(x, y, z, y == FEET ? CARVED : y == FEET + 13 ? QUARTZ : stone(x, y, z));
                }
            }
            b.put(x, FEET + 13, 59, stair("smooth_quartz", 0, true));
            b.put(x, FEET + 14, 59, QUARTZ);
            if (x % 2 == 0) {
                b.put(x, FEET + 15, 59, QUARTZ);
            }
            for (int z = 55; z <= 58; z++) {
                b.put(x, FEET + 14, z, QUARTZ);
            }
        }
        // behind the gallery's windows over the gate: light, so they glow into the room
        for (int x : new int[]{35, 40, 45}) {
            for (int k = -1; k <= 1; k++) {
                for (int y = FEET + 13; y < FEET + 15; y++) {
                    if (!b.air(x + k, y, 55)) {
                        b.put(x + k, y, 55, GLOW);
                    }
                }
            }
        }
        tower(35, 57, 2, 16, 9, true);
        tower(45, 57, 2, 16, 9, true);
        String[] heart = {"xx.xx", "xxxxx", ".xxx.", "..x.."};
        for (int row = 0; row < heart.length; row++) {
            for (int c = 0; c < 5; c++) {
                if (heart[row].charAt(c) == 'x') {
                    boolean heart0 = row == 1 && c > 0 && c < 4 || row == 2 && c == 2;
                    b.put(38 + c, FEET + 12 - row, 58, heart0 ? PINK_GLASS : "pink_concrete");
                    b.put(38 + c, FEET + 12 - row, 57, heart0 ? GLOW : QUARTZ);
                }
            }
        }
    }

    // ---- the great tower --------------------------------------------------------------------------------------------------

    private static final int RISE = 11;
    private static final double LANDING = 0.10;
    private static final double ENTRY = StrictMath.atan2(4, 7);

    /**
     * How high the winding stair is over the ground floor at a cell beside the tower's middle: one height for each time it
     * passes (none off the stair). It climbs {@value #RISE} a turn in half steps, two turns, with a level landing at each
     * door.
     */
    static List<Double> winding(int dx, int dz) {
        if (!disc(dx, dz, 7) || disc(dx, dz, 2.6)) {
            return List.of();
        }
        double turn = 2 * Math.PI;
        double a = StrictMath.atan2(dz, dx) - ENTRY;
        a -= turn * Math.floor(a / turn);
        double t = a / turn + LANDING / 2;
        t -= Math.floor(t);
        List<Double> out = new ArrayList<>();
        for (int n = 0; n <= 2; n++) {
            if (t < LANDING) {
                out.add((double) n * RISE);
            } else if (n < 2) {
                out.add(n * RISE + Math.ceil((t - LANDING) / (1 - LANDING) * RISE * 2) / 2.0);
            }
        }
        return out;
    }

    /**
     * Whether a cell beside the tower's middle is open in the tower room's floor, over the stair's last steps: over every
     * step a body couldn't climb on from with that floor over its head (a step up needs the room at the higher step's
     * height over the lower one too), and one more, for a body is wider than its middle.
     */
    static boolean opening(int dx, int dz) {
        List<Double> hs = winding(dx, dz);
        if (hs.isEmpty()) {
            return false;
        }
        double most = hs.get(hs.size() - 1);
        return most >= 18.5 && most < 2 * RISE;
    }

    private void greatTower() {
        int deck = ROOM - 1;
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                int x = TX + dx;
                int z = TZ + dz;
                if (disc(dx, dz, 7)) {
                    for (int y = FEET; y <= ROOM + 14; y++) {
                        b.put(x, y, z, null);
                    }
                    b.put(x, GROUND, z, disc(dx, dz, 2.6) ? QUARTZ : (x + z) % 2 == 0 ? QUARTZ : CHERRY);
                }
                if (ring(dx, dz, 8, 7)) {
                    for (int y = z == 36 ? FEET + 9 : FEET; y < deck; y++) { // the tea room's wall stays its own
                        b.put(x, y, z, y == FEET ? CARVED : y == FEET + 11 || y == FEET + 5 ? BAND : stone(x, y, z));
                    }
                }
                if (ring(dx, dz, 9, 8)) {
                    b.ifAir(x, FEET, z, stair("smooth_quartz", inward(dx, dz), false));
                    b.ifAir(x, deck - 1, z, stair("smooth_quartz", inward(dx, dz), true));
                }
                if (disc(dx, dz, 2.6)) {
                    for (int y = FEET; y < deck; y++) {
                        b.put(x, y, z, (y - FEET) % 11 == 5 ? BAND : PILLAR);
                    }
                }
                if (disc(dx, dz, 9)) {
                    b.put(x, deck, z, roomFloor(dx, dz));
                }
                if (ring(dx, dz, 9, 8)) {
                    double a = StrictMath.atan2(dz, dx) * 180 / Math.PI;
                    double m = a - 45 * Math.floor(a / 45);
                    for (int y = ROOM; y < ROOM + 6; y++) {
                        boolean glass = m > 14 && m < 31 && y >= ROOM + 1 && y <= ROOM + 3;
                        b.put(x, y, z, glass ? y == ROOM + 2 ? PINK_GLASS : MAGENTA_GLASS : y == ROOM + 5 ? BAND
                                : y == ROOM ? CARVED : stone(x, y, z));
                    }
                }
                if (ring(dx, dz, 10, 8)) {
                    b.put(x, ROOM + 6, z, QUARTZ);
                }
                if (ring(dx, dz, 10, 9)) {
                    b.ifAir(x, ROOM + 5, z, stair("smooth_quartz", inward(dx, dz), true));
                }
            }
        }
        cone(TX, TZ, 10.2, ROOM + 7, 15);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                List<Double> hs = winding(dx, dz);
                double far = Math.sqrt(dx * dx + dz * dz);
                boolean runner = far > 3.8 && far < 6.1; // a pink runner winds up the middle of the steps
                for (double h : hs) {
                    if (h == 2 * RISE) {
                        continue;
                    }
                    int fl = (int) Math.floor(h);
                    boolean half = h != fl;
                    if (half) {
                        b.put(TX + dx, FEET + fl, TZ + dz, slab(runner ? "cherry" : "smooth_quartz", false));
                    }
                    if (fl > 0 || half) {
                        b.put(TX + dx, FEET + fl - 1, TZ + dz, !half && runner ? CHERRY : QUARTZ);
                    }
                    if (fl < 4) {
                        for (int y = FEET; y < FEET + fl - 1; y++) {
                            b.put(TX + dx, y, TZ + dz, QUARTZ);
                        }
                    }
                }
                if (opening(dx, dz)) {
                    double most = hs.get(hs.size() - 1);
                    if (most <= 21) {
                        b.put(TX + dx, deck, TZ + dz, null);
                    }
                }
            }
        }
        for (int dx = -8; dx <= 8; dx++) { // the rail round the opening, but not at its top step
            for (int dz = -8; dz <= 8; dz++) {
                if (!disc(dx, dz, 8) || opening(dx, dz)) {
                    continue;
                }
                // its corners too: two posts that only meet corner to corner leave a gap a body slips through
                boolean rail = false;
                boolean side = false;
                boolean top = false;
                for (int k = 0; k < 9; k++) {
                    int qx = dx + k / 3 - 1;
                    int qz = dz + k % 3 - 1;
                    if (opening(qx, qz)) {
                        List<Double> hs = winding(qx, qz);
                        boolean last = hs.get(hs.size() - 1) >= 2 * RISE - 0.6;
                        top |= last;
                        rail |= !last;
                        side |= !last && (qx == dx || qz == dz);
                    }
                }
                if (rail && (side || !top)) {
                    // a whole block with a lantern ends it at the top step: past a post there is a ledge to walk on
                    b.put(TX + dx, ROOM, TZ + dz, top ? CARVED : RAIL);
                    if (top) {
                        b.put(TX + dx, ROOM + 1, TZ + dz, LANTERN);
                    }
                }
            }
        }
        for (int[] c : new int[][]{{6, -2}, {1, -6}, {-5, -4}, {-6, 2}, {-1, 6}, {4, 5}}) { // lamps under the next turn
            for (double h : winding(c[0], c[1])) {
                for (int y = FEET + (int) Math.ceil(h) + 3; y < deck; y++) {
                    if (!b.air(TX + c[0], y + 1, TZ + c[1])) {
                        b.ifAir(TX + c[0], y, TZ + c[1], HANGING);
                        break;
                    }
                }
            }
        }
        // slits that climb with the stair
        for (int d = 0; d < 4; d++) {
            int dx = CastleBuilder.DX[d];
            int dz = CastleBuilder.DZ[d];
            for (double h : winding(dx * 6, dz * 6)) {
                int y0 = FEET + (int) Math.floor(h) + 1;
                for (int y = y0; y < y0 + 3 && y < ROOM - 3; y++) {
                    if (b.air(TX + dx * 9, y, TZ + dz * 9) && (d != 2 || y > FEET + 15)) {
                        b.put(TX + dx * 8, y, TZ + dz * 8, y == y0 + 1 ? MAGENTA_GLASS : PINK_GLASS);
                    }
                }
            }
        }
        annex();
    }

    /** The tower room's floor: rings of wood round a rose, seen from the stair as its ceiling. */
    private static String roomFloor(int dx, int dz) {
        double far = Math.sqrt(dx * dx + dz * dz);
        return far > 7.6 ? QUARTZ : far > 6.6 ? CHERRY_WOOD : CHERRY;
    }

    /**
     * The passage house between the great tower and the hall: two corridors, one over the other, under a little roof. It
     * begins against the tower's round wall, so there is no slot between the two to fall down or to look out of.
     */
    private void annex() {
        for (int x = 25; x <= 31; x++) {
            for (int z = 30; z <= 35; z++) {
                if (disc(x - TX, z - TZ, 8) && x < 27) {
                    continue; // the tower's
                }
                for (int y = FEET; y <= GALLERY + 5; y++) {
                    if (b.air(x, y, z) || disc(x - TX, z - TZ, 9) && !disc(x - TX, z - TZ, 8)) {
                        boolean in = z > 30 && z < 34;
                        b.put(x, y, z, in && y > FEET + 4 && y < GALLERY - 1 ? null : y == FEET ? CARVED
                                : y == GALLERY + 4 ? BAND : stone(x, y, z));
                    }
                }
            }
            for (int z = 30; z <= 35; z++) {
                int up = Math.min(z - 30, 35 - z);
                int y = GALLERY + 6 + up;
                if (disc(x - TX, z - TZ, 8)) {
                    continue;
                }
                b.put(x, y, z, up == 2 ? PURPUR : stair("purpur", z < 33 ? 2 : 0, false));
                for (int k = GALLERY + 6; k < y; k++) {
                    b.put(x, k, z, PURPUR);
                }
            }
        }
        for (int y0 : new int[]{FEET, GALLERY}) {
            for (int x = 26; x <= 32; x++) {
                for (int z = 31; z <= 33; z++) {
                    for (int y = y0; y < y0 + (z == 32 ? 4 : 3); y++) {
                        b.put(x, y, z, null);
                    }
                    if (z != 32) {
                        b.put(x, y0 + 3, z, stair("smooth_quartz", z == 31 ? 0 : 2, true));
                    }
                    b.put(x, y0 - 1, z, z == 32 ? "pink_wool" : CHERRY);
                }
            }
            b.put(29, y0 + 4, 32, GLOW);
            window(29, 30, true, -1, y0 + 1, 3, PINK_GLASS, MAGENTA_GLASS);
        }
    }

    // ---- rooms and ways through ---------------------------------------------------------------------------------------------

    private void hollowRooms() {
        b.clear(33, 47, FEET, FEET + 9, 31, 53);
        b.clear(33, 47, GALLERY, FEET + 17, 31, 53);
        b.clear(15, 31, FEET, FEET + 8, 37, 51);
        b.clear(49, 65, FEET, FEET + 12, 29, 51);
        for (int x = 33; x <= 47; x++) { // the gallery's floor is the hall's ceiling
            for (int z = 31; z <= 53; z++) {
                b.put(x, GALLERY - 1, z, x == 33 || x == 47 || z == 31 || z == 53 ? CHERRY_WOOD
                        : (x - 40) % 4 == 0 || (z - 41) % 4 == 0 ? axis("stripped_cherry_log", 'x') : CHERRY);
            }
        }
        // light behind the wall between the gallery and the ballroom's roof, and round the annex's end
        b.fill(32, 32, FEET + 11, FEET + 13, 31, 33, null);
    }

    /** A pointed way through a wall, its steps rounded off with stairs. */
    private void arch(int from, int to, int through0, int through1, int high, boolean alongX) {
        double mid = (from + to) / 2.0;
        for (int k = from; k <= to; k++) {
            int top = FEET + high - (int) Math.round(Math.abs(k - mid));
            for (int t = through0; t <= through1; t++) {
                int x = alongX ? k : t;
                int z = alongX ? t : k;
                for (int y = FEET; y < top; y++) {
                    b.put(x, y, z, null);
                }
                if (k != mid) {
                    int d = alongX ? (k < mid ? 3 : 1) : k < mid ? 0 : 2;
                    b.put(x, top, z, stair("smooth_quartz", d, true));
                }
            }
        }
    }

    private void openings() {
        arch(38, 42, 54, 58, 8, true);
        arch(42, 46, 32, 32, 6, false);
        arch(42, 46, 48, 48, 7, false);
        for (int z = 42; z <= 46; z++) {
            b.put(32, GROUND, z, CHERRY);
            b.put(48, GROUND, z, CHERRY);
        }
        for (int s = -1; s <= 1; s += 2) { // a lantern on either side of the gate
            int x = 40 + 3 * s;
            b.put(x, FEET + 4, 59, CARVED); // whole, for a lantern hangs from the middle of what is over it
            b.put(x, FEET + 3, 59, HANGING);
        }
    }

    // ---- the great hall -----------------------------------------------------------------------------------------------------

    private void hall() {
        for (int x = 33; x <= 47; x++) {
            for (int z = 31; z <= 54; z++) {
                boolean runner = x >= 39 && x <= 41 && z >= 38 || z >= 43 && z <= 45;
                boolean edge = x >= 38 && x <= 42 && z >= 38 || z >= 42 && z <= 46;
                double far = Math.sqrt(sq(x - 40) + sq(z - 37));
                String floor = (x + z) % 2 == 0 ? QUARTZ : CHERRY;
                if (far <= 3.3) {
                    floor = far < 1.5 ? GOLD : far < 2.6 ? "white_wool" : "pink_wool";
                } else if (runner) {
                    floor = "pink_wool";
                } else if (edge) {
                    floor = "white_wool";
                }
                if (z == 54 && (x < 38 || x > 42)) {
                    continue;
                }
                b.put(x, GROUND, z, floor);
            }
        }
        b.put(40, FEET, 37, CARVED);
        b.put(40, FEET + 1, 37, CastleBlocks.BARRIER);
        for (int z : new int[]{35, 39, 49}) {
            for (int x = 33; x <= 47; x++) {
                b.put(x, FEET + 9, z, axis("stripped_cherry_log", 'x'));
            }
            for (int x : new int[]{35, 45}) {
                for (int y = FEET; y <= FEET + 9; y++) {
                    b.put(x, y, z, y == FEET || y == FEET + 8 ? CARVED : y == FEET + 9 ? QUARTZ : y == FEET + 7 ? GOLD
                            : PILLAR);
                }
                for (int d = 0; d < 4; d++) {
                    b.ifAir(x + CastleBuilder.DX[d], FEET + 8, z + CastleBuilder.DZ[d],
                            stair("smooth_quartz", d + 2 & 3, true));
                }
            }
        }
        chandelier(40, 44, FEET + 9, 2);
        chandelier(40, 51, FEET + 9, 1);
        for (int z : new int[]{40, 48}) {
            b.put(33, FEET + 6, z, "pink_wall_banner[facing=east]");
            b.put(47, FEET + 6, z, "pink_wall_banner[facing=west]");
            b.put(33, FEET + 6, z - 1, "magenta_wall_banner[facing=east]");
            b.put(47, FEET + 6, z - 1, "magenta_wall_banner[facing=west]");
        }
        for (int z = 38; z <= 40; z++) { // benches to rest on
            bench(33, FEET, z, 3);
            bench(47, FEET, z, 1);
        }
        for (int x : new int[]{37, 43}) { // flowers by the gate, inside
            b.put(x, FEET, 53, CARVED);
            b.put(x, FEET + 1, 53, "potted_pink_tulip");
        }
        for (int k = 0; k < 3; k++) {
            places.roses.add(spot(37 + 3 * k + 0.5, FEET + 3, 31.1, 0, 0));
        }
    }

    /** A slab for a cushion; its back is to the north (0), the east (1), the south (2) or the west (3), as a stair's is. */
    private CastleSite.Seat seat(int x, int y, int z, int way) {
        b.put(x, y, z, slab("cherry", false));
        return new CastleSite.Seat(cell(x, y, z), new float[]{0, 90, 180, -90}[way]);
    }

    /** A seat anywhere but at the tea table: a tap on it is a tap to sit down. */
    private void bench(int x, int y, int z, int way) {
        places.taps.put(cell(x, y, z), CastleSite.BENCH + places.benches.size());
        places.benches.add(seat(x, y, z, way));
    }

    /** A gilded chandelier on a chain, {@code arm} blocks each way, hung from under {@code ceiling}. */
    private void chandelier(int x, int z, int ceiling, int arm) {
        b.ifAir(x, ceiling, z, CHAIN);
        b.ifAir(x, ceiling - 1, z, CHAIN);
        int y = ceiling - 2;
        b.put(x, y, z, GOLD);
        b.put(x, y - 1, z, HANGING);
        for (int d = 0; d < 4; d++) {
            for (int k = 1; k <= arm; k++) {
                b.put(x + CastleBuilder.DX[d] * k, y, z + CastleBuilder.DZ[d] * k, RAIL);
            }
            int ex = x + CastleBuilder.DX[d] * arm;
            int ez = z + CastleBuilder.DZ[d] * arm;
            b.put(ex, y + 1, ez, "pink_candle[candles=3,lit=true,waterlogged=false]");
            b.put(ex, y - 1, ez, HANGING);
        }
    }

    // ---- the tea room --------------------------------------------------------------------------------------------------------

    private static final int TABLE_X = 23;
    private static final int TABLE_Z = 44;

    private void teaRoom() {
        for (int x = 15; x <= 31; x++) {
            for (int z = 37; z <= 51; z++) {
                double far = Math.sqrt(sq(x - TABLE_X) + sq(z - TABLE_Z));
                b.put(x, GROUND, z, far <= 2.6 ? "white_wool" : far <= 4.7 ? "pink_wool" : far <= 5.6 ? "white_wool"
                        : x == 15 || x == 31 || z == 37 || z == 51 ? CHERRY_WOOD
                        : (Math.floorDiv(x, 2) + Math.floorDiv(z, 2)) % 2 == 0 ? CHERRY : QUARTZ);
                if (table(x - TABLE_X, z - TABLE_Z)) {
                    b.put(x, FEET, z, slab("smooth_quartz", true));
                }
            }
        }
        int[][] stools = {{23, 40, 0}, {23, 48, 2}, {19, 42, 3}, {19, 46, 3}, {27, 42, 1}, {27, 46, 1}};
        for (int[] s : stools) {
            places.stools.add(seat(s[0], FEET, s[1], s[2]));
        }
        for (int z = 39; z <= 49; z++) { // the sideboard, with the foods' unseen places on it
            b.put(15, FEET, z, stair("cherry", 3, true));
            b.put(15, FEET + 1, z, CastleBlocks.BARRIER);
        }
        for (int z = 40; z <= 47; z++) { // the menu's pictures are over it, on a small shelf the tea party itself puts up
            b.put(15, FEET + 2, z, CastleBlocks.BARRIER);
            b.put(15, FEET + 3, z, CastleBlocks.BARRIER); // nobody hops up there among them, or on to the window
        }
        // a cornice of flowers and blossoms under the glass
        for (int x = 15; x <= 31; x++) {
            for (int z = 37; z <= 51; z++) {
                boolean ex = x == 15 || x == 31;
                boolean ez = z == 37 || z == 51;
                if (ex || ez) {
                    int d = z == 37 ? 0 : z == 51 ? 2 : x == 15 ? 3 : 1;
                    b.put(x, FEET + 8, z, stair("cherry", d, true));
                }
            }
        }
        for (int[] c : new int[][]{{15, 37}, {31, 37}, {15, 51}, {31, 51}}) { // a garland grows in every corner
            for (int y = FEET + 5; y <= FEET + 7; y++) {
                b.put(c[0], y, c[1], ROSES);
            }
        }
        for (int[] c : new int[][]{{19, 40}, {27, 40}, {19, 48}, {27, 48}}) { // lamps under the ribs
            int y = FEET + 9 + Math.min(Math.min(c[0] - 15, 31 - c[0]), Math.min(c[1] - 37, 51 - c[1])) - 1;
            b.put(c[0], y, c[1], CHAIN);
            b.put(c[0], y - 1, c[1], CHAIN);
            b.put(c[0], y - 2, c[1], HANGING);
        }
        b.put(TABLE_X, FEET + 15, TABLE_Z, BLOSSOM);
        for (int x : new int[]{20, 26}) { // a stand of flowers on either side of the bookcase
            b.put(x, FEET, 37, CARVED);
            b.put(x, FEET + 1, 37, x == 20 ? "potted_pink_tulip" : "potted_cherry_sapling");
        }
        for (int x : new int[]{17, 29}) { // roses trained on the wall that has no windows
            for (int k = -1; k <= 1; k++) {
                for (int y = FEET + 2 + Math.abs(k); y <= FEET + 6 - Math.abs(k); y++) {
                    b.put(x + k, y, 37, hash(x + k, y, 37, 2, 4) == 0 ? HEDGE : ROSES);
                }
            }
        }
        for (int x : new int[]{20, 26}) {
            b.put(x, FEET + 6, 37, "pink_wall_banner[facing=south]");
        }
    }

    // ---- the ballroom ---------------------------------------------------------------------------------------------------------

    private void ballroom() {
        for (int x = 49; x <= 65; x++) {
            for (int z = 29; z <= 51; z++) {
                boolean tile = x >= 53 && x <= 61 && z >= 36 && z <= 44;
                boolean frame = x >= 52 && x <= 62 && z >= 35 && z <= 45;
                boolean edge = x == 49 || x == 65 || z == 29 || z == 51;
                String floor = tile ? ((x - 53) / 3 + (z - 36) / 3) % 2 == 0 ? QUARTZ : PURPUR : frame ? GOLD
                        : edge ? CHERRY_WOOD : (Math.floorDiv(x, 2) + Math.floorDiv(z, 2)) % 2 == 0 ? QUARTZ : CHERRY;
                b.put(x, GROUND, z, floor);
                double far = Math.sqrt(sq(x - 57) + sq(z - 40));
                b.put(x, FEET + 13, z, far < 1.5 ? GOLD : far < 3.2 ? "pink_wool" : far < 4.4 ? "white_wool" : far < 5.5
                        ? PURPUR : QUARTZ);
                boolean ex = x == 49 || x == 65;
                boolean ez = z == 29 || z == 51;
                if (ex || ez) {
                    b.put(x, FEET + 12, z, stair("smooth_quartz", z == 29 ? 0 : z == 51 ? 2 : x == 49 ? 3 : 1, true));
                }
            }
        }
        for (int x = 52; x <= 62; x++) {
            for (int z = 29; z <= 31; z++) {
                b.put(x, FEET, z, slab("cherry", false));
            }
        }
        for (int y = FEET + 1; y <= FEET + 11; y++) { // curtains on either side of the stage, a swag over it
            for (int x : new int[]{54, 55, 59, 60}) {
                b.put(x, y, 29, x == 54 || x == 60 ? "magenta_wool" : "pink_wool");
            }
        }
        for (int x = 54; x <= 60; x++) {
            b.put(x, FEET + 11, 29, x % 3 == 0 ? GOLD : "magenta_wool");
        }
        for (int[] c : new int[][]{{52, 33}, {62, 33}, {52, 47}, {62, 47}}) {
            chandelier(c[0], c[1], FEET + 12, 1);
        }
        for (int z : new int[]{32, 34, 36, 38, 48}) { // chairs along the walls
            bench(49, FEET, z, 3);
        }
        for (int z : new int[]{32, 34, 36, 44, 46, 48}) {
            bench(65, FEET, z, 1);
        }
        for (int[] c : new int[][]{{49, 33}, {49, 37}, {65, 33}, {65, 47}}) {
            b.put(c[0], FEET, c[1], CARVED);
            b.put(c[0], FEET + 1, c[1], c[1] == 33 ? "potted_pink_tulip" : "potted_cherry_sapling");
        }
        for (int z : new int[]{32, 36, 39, 49}) {
            b.put(49, FEET + 8, z, z % 2 == 0 ? "magenta_wall_banner[facing=east]" : "pink_wall_banner[facing=east]");
        }
    }

    // ---- the gallery -----------------------------------------------------------------------------------------------------------

    private void gallery() {
        for (int z = 35; z <= 46; z++) { // low shelves under the west windows, a peek case at 37 and 44
            if (z == 37 || z == 44) {
                continue;
            }
            for (int y = GALLERY; y <= GALLERY + 1; y++) {
                b.put(33, y, z, shelf(z, y));
            }
            b.put(33, GALLERY + 2, z, slab("cherry", false));
        }
        for (int z : new int[]{41, 42, 43}) { // tall ones on the east wall
            for (int y = GALLERY; y <= GALLERY + 4; y++) {
                b.put(47, y, z, CastleBuilder.with(shelf(z, y), "facing", "west"));
            }
            b.put(47, GALLERY + 5, z, slab("cherry", false));
        }
        for (int x = 34; x <= 46; x++) { // seats in the windows over the gate
            if (x != 37 && x != 38 && x != 42 && x != 43) {
                bench(x, GALLERY, 53, 2);
            }
        }
        for (int x : new int[]{37, 43}) {
            b.put(x, GALLERY, 53, CARVED);
            b.put(x, GALLERY + 1, 53, "potted_cherry_sapling");
        }
        for (int x = 37; x <= 43; x++) { // a rug and a reading table
            for (int z = 38; z <= 44; z++) {
                double far = Math.sqrt(sq(x - 40) + sq(z - 41));
                if (far <= 3.3) {
                    b.put(x, GALLERY - 1, z, CHERRY);
                    b.put(x, GALLERY, z, far < 2.3 ? "white_carpet" : "pink_carpet");
                }
            }
        }
        b.put(40, GALLERY, 41, RAIL);
        b.put(40, GALLERY + 1, 41, "pink_carpet");
        bench(39, GALLERY, 41, 3);
        bench(41, GALLERY, 41, 1);
        b.put(45, GALLERY, 32, "lectern[facing=south,has_book=true,powered=false]"); // a big book by the north windows
        b.put(44, GALLERY, 31, CARVED);
        b.put(44, GALLERY + 1, 31, "pink_candle[candles=3,lit=true,waterlogged=false]");
        b.put(36, GALLERY, 31, CARVED);
        b.put(36, GALLERY + 1, 31, "potted_pink_tulip");
        for (int z = 50; z <= 51; z++) { // a soft corner on the east side
            bench(47, GALLERY, z, 1);
        }
        for (int z = 52; z <= 53; z++) { // flowers fill the corner: behind the window seat nobody could step out of it
            b.put(47, GALLERY, z, CARVED);
            b.put(47, GALLERY + 1, z, z == 52 ? "potted_cherry_sapling" : "potted_pink_tulip");
        }
        for (int x = 34; x <= 37; x++) {
            for (int z = 48; z <= 51; z++) {
                b.put(x, GALLERY, z, x == 37 || z == 48 || z == 51 ? "white_carpet" : "pink_carpet");
            }
        }
        // the dressing corner on the west wall: posts and a gold head, the mirror itself hangs between them
        for (int y = GALLERY; y <= GALLERY + 3; y++) {
            b.put(33, y, 48, axis("stripped_cherry_log", 'y'));
            b.put(33, y, 51, axis("stripped_cherry_log", 'y'));
        }
        for (int z = 48; z <= 51; z++) {
            b.put(33, GALLERY + 4, z, z == 48 || z == 51 ? GOLD : axis("stripped_cherry_log", 'z'));
        }
        for (int z : new int[]{35, 41, 47}) { // beams, lamps and hanging blossoms
            for (int x = 33; x <= 47; x++) {
                if (b.air(x, FEET + 17, z)) {
                    b.put(x, FEET + 17, z, axis("stripped_cherry_log", 'x'));
                }
            }
            for (int x : new int[]{36, 44}) {
                b.put(x, FEET + 16, z, CHAIN);
                b.put(x, FEET + 15, z, HANGING);
            }
            b.put(40, FEET + 16, z, BLOSSOM);
        }
    }

    /** A shelf of books with a gap here and there: never the kind that is a place to look in. */
    private static String shelf(int z, int y) {
        StringBuilder s = new StringBuilder("chiseled_bookshelf[facing=east");
        for (int n = 0; n < 6; n++) {
            s.append(",slot_").append(n).append("_occupied=").append(hash(z, y, n, 3, 5) > 0);
        }
        return s.append(']').toString();
    }

    // ---- the tower room and its balcony --------------------------------------------------------------------------------------------

    /** The bed's north-west corner: two long and three wide. */
    private static final int BED_X = 13;
    private static final int BED_Z = 24;

    private void towerRoom() {
        int deck = ROOM - 1;
        for (int dx = -8; dx <= 8; dx++) { // a rug in the floor, over by the south-west windows
            for (int dz = -8; dz <= 8; dz++) {
                double far = Math.sqrt(sq(dx + 2) + sq(dz - 2));
                if (disc(dx, dz, 8) && !opening(dx, dz) && !b.air(TX + dx, deck, TZ + dz) && far <= 3.7
                        && !disc(dx, dz, 1)) {
                    b.put(TX + dx, deck, TZ + dz, far < 1.2 ? "yellow_wool" : far < 2.5 ? "white_wool" : "pink_wool");
                }
            }
        }
        for (int z = BED_Z; z <= BED_Z + 2; z++) { // the canopy bed, its head to the west wall
            b.put(BED_X, ROOM, z, "pink_bed[facing=west,occupied=false,part=head]");
            b.put(BED_X + 1, ROOM, z, "pink_bed[facing=west,occupied=false,part=foot]");
        }
        for (int z : new int[]{BED_Z - 1, BED_Z + 3}) {
            for (int y = ROOM; y <= ROOM + 2; y++) {
                b.put(BED_X + 1, y, z, RAIL);
            }
        }
        for (int x = BED_X; x <= BED_X + 1; x++) {
            for (int z = BED_Z - 1; z <= BED_Z + 3; z++) {
                if (disc(x - TX, z - TZ, 8)) {
                    b.put(x, ROOM + 3, z, (x + z) % 2 == 0 ? "pink_wool" : "white_wool");
                }
            }
        }
        for (int[] c : new int[][]{{15, 34}, {25, 34}}) { // little tables with flowers
            b.put(c[0], ROOM, c[1], CARVED);
            b.put(c[0], ROOM + 1, c[1], "potted_pink_tulip");
        }
        for (int dx = -1; dx <= 1; dx++) { // roses in the north window, across the stair
            b.put(TX + dx, ROOM, TZ - 8, ROSES);
        }
        bench(12, ROOM, 28, 3); // a seat under the west window
        b.put(22, ROOM, 33, RAIL); // a doll's tea table with two chairs
        b.put(22, ROOM + 1, 33, "white_carpet");
        b.put(21, ROOM, 33, stair("cherry", 3, false));
        b.put(23, ROOM, 33, stair("cherry", 1, false));
        // a night sky for a ceiling, with stars that light the room and a gold moon
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                for (int k = 0; k < 3; k++) {
                    double in = new double[]{6.6, 4.6, 0}[k];
                    double out = new double[]{8, 6.6, 4.6}[k];
                    if (disc(dx, dz, out) && (k == 2 || !disc(dx, dz, in))) {
                        int n = hash(TX + dx, k, TZ + dz, 11, 9);
                        boolean moon = k == 2 && sq(dx) + sq(dz) <= 8.5 && sq(dx - 1.6) + sq(dz - 1.6) > 7.5;
                        b.put(TX + dx, ROOM + 6 + k, TZ + dz, moon ? GOLD : n == 0 ? GLOW : n < 5 ? "purple_concrete"
                                : "blue_concrete");
                    }
                }
            }
        }
        for (int[] c : new int[][]{{-4, -3}, {-4, 4}, {4, 4}}) {
            b.put(TX + c[0], ROOM + 6, TZ + c[1], CHAIN);
            b.put(TX + c[0], ROOM + 5, TZ + c[1], HANGING);
        }
        int[][] gifts = {{24, 31}, {14, 31}, {18, 34}, {26, 32}, {26, 29}}; // none beside the bed: a tap there goes home
        for (int[] g : gifts) {
            places.gifts.add(cell(g[0], ROOM, g[1]));
        }
    }

    private void balcony() {
        int deck = ROOM - 1;
        for (int x = 17; x <= 23; x++) {
            for (int z = 36; z <= 40; z++) {
                if (disc(x - TX, z - TZ, 9)) {
                    continue;
                }
                boolean rail = x == 17 || x == 23 || z == 40;
                b.put(x, deck, z, rail ? QUARTZ : (x + z) % 2 == 0 ? QUARTZ : BAND);
                b.put(x, deck - 1, z, z == 40 ? null : x == 17 ? stair("smooth_quartz", 1, true) : x == 23
                        ? stair("smooth_quartz", 3, true) : QUARTZ);
                if (rail) {
                    boolean post = z == 40 && (x == 17 || x == 23);
                    b.put(x, ROOM, z, post ? CARVED : RAIL);
                    b.put(x, ROOM + 1, z, post ? LANTERN : CastleBlocks.BARRIER);
                    b.put(x, ROOM + 2, z, CastleBlocks.BARRIER);
                    b.put(x, ROOM + 3, z, CastleBlocks.BARRIER);
                }
            }
            b.put(x, deck, 40, QUARTZ);
            b.put(x, deck - 1, 40, stair("smooth_quartz", 0, true));
        }
        for (int x = 18; x <= 22; x++) {
            b.put(x, deck - 2, 38, stair("smooth_quartz", 0, true));
        }
        for (int x = 19; x <= 21; x++) {
            for (int z = 36; z <= 37; z++) {
                for (int y = ROOM; y < ROOM + 4 - Math.abs(x - TX); y++) {
                    b.put(x, y, z, null);
                }
            }
        }
        b.put(22, ROOM, 39, "bell[attachment=floor,facing=south,powered=false]");
    }

    // ---- outdoors ----------------------------------------------------------------------------------------------------------------

    private void paths() {
        for (int x = 38; x <= 42; x++) {
            for (int z = 55; z <= 92; z++) {
                String s = b.get(x, GROUND, z);
                if (s != null && !rim(x, z)) {
                    b.put(x, GROUND, z, x == 38 || x == 42 ? BAND : (x + z) % 2 == 0 ? QUARTZ : BRICKS);
                    keep(x, z);
                }
            }
        }
        trail(new double[][]{{36, 85}, {30, 83}, {25, 80}, {20, 79}});
        trail(new double[][]{{44, 85}, {51, 84}, {57, 81}, {60, 78}});
        // a walk all the way round the castle, over the lawns between the walls and the hedge
        trail(new double[][]{{37, 60}, {20, 60.5}, {9, 60}, {4.8, 54}, {4.6, 40}, {7.5, 26}, {15, 14.5}, {28, 8}, {40, 7.5},
                {54, 9}, {65, 15.5}, {73, 27}, {75.4, 40}, {75, 54}, {71, 60}, {58, 60.5}, {43, 60}});
        for (int dx = -5; dx <= 5; dx++) { // the arrival plaza: a rose in the ground
            for (int dz = -5; dz <= 5; dz++) {
                if (!disc(dx, dz, 5)) {
                    continue;
                }
                double far = Math.sqrt(dx * dx + dz * dz);
                b.put(40 + dx, GROUND, 86 + dz, far < 1.2 ? GOLD : far < 2.4 ? "pink_concrete" : far < 3.4 ? QUARTZ : far < 4.5
                        ? (dx + dz) % 2 == 0 ? QUARTZ : BRICKS : BAND);
                keep(40 + dx, 86 + dz);
            }
        }
        for (int x : new int[]{36, 44}) {
            for (int z : new int[]{67, 73, 79}) {
                post(x, z);
            }
        }
    }

    /** A garden path of pale stones along a line. */
    private void trail(double[][] line) {
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                double near = 99;
                for (int i = 0; i + 1 < line.length; i++) {
                    near = Math.min(near, far(x, z, line[i], line[i + 1]));
                }
                if (near <= 1.25 && GRASS.equals(b.get(x, GROUND, z)) && !rim(x, z)) {
                    b.put(x, GROUND, z, hash(x, 5, z, 0, 3) == 0 ? BRICKS : QUARTZ);
                    keep(x, z);
                }
            }
        }
    }

    private static double far(double x, double z, double[] a, double[] c) {
        double dx = c[0] - a[0];
        double dz = c[1] - a[1];
        double t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
        return Math.sqrt(sq(x - a[0] - t * dx) + sq(z - a[1] - t * dz));
    }

    /** A lamp post: a carved foot, a post and a lantern. */
    private void post(int x, int z) {
        b.put(x, FEET, z, CARVED);
        b.put(x, FEET + 1, z, RAIL);
        b.put(x, FEET + 2, z, LANTERN);
        keep(x, z);
    }

    private void water() {
        for (int x = 5; x < 76; x++) {
            for (int z = 62; z <= 64; z++) {
                if (oval(x, z) < 0.90 && (x < 37 || x > 43)) {
                    b.put(x, GROUND, z, WATER_STEP);
                    b.put(x, GROUND - 1, z, QUARTZ);
                    if (hash(x, 9, z, 0, 9) == 0) {
                        b.ifAir(x, FEET, z, "lily_pad");
                    }
                    keep(x, z);
                }
            }
        }
        for (int x : new int[]{37, 43}) { // the bridge's rails, a lamp at each end
            for (int z = 61; z <= 65; z++) {
                b.put(x, GROUND, z, QUARTZ);
                boolean end = z == 61 || z == 65;
                b.put(x, FEET, z, end ? CARVED : RAIL);
                if (end) {
                    b.put(x, FEET + 1, z, LANTERN);
                }
                keep(x, z);
            }
        }
        // the fountain: a round basin, and two bowls that brim over
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (ring(dx, dz, 3, 2)) {
                    b.put(20 + dx, FEET, 76 + dz, stair("smooth_quartz", inward(dx, dz), false));
                    b.put(20 + dx, GROUND, 76 + dz, QUARTZ);
                } else if (disc(dx, dz, 2)) {
                    b.put(20 + dx, FEET, 76 + dz, WATER_STEP);
                    b.put(20 + dx, GROUND, 76 + dz, QUARTZ);
                }
                if (disc(dx, dz, 4)) {
                    keep(20 + dx, 76 + dz);
                }
            }
        }
        b.put(20, FEET, 76, CARVED);
        b.put(20, FEET + 1, 76, PILLAR);
        b.put(20, FEET + 2, 76, QUARTZ);
        for (int d = 0; d < 4; d++) {
            b.put(20 + CastleBuilder.DX[d], FEET + 2, 76 + CastleBuilder.DZ[d],
                    CastleBuilder.with(stair("smooth_quartz", d + 2 & 3, true), "waterlogged", "true"));
        }
        b.put(20, FEET + 3, 76, PILLAR);
        b.put(20, FEET + 4, 76, WATER_STEP);
        b.put(20, FEET + 5, 76, "end_rod[facing=up]");
    }

    private void garden() {
        // the flower beds, thirty of them, in two formal squares beside the path
        for (int side = 0; side < 2; side++) {
            int x0 = side == 0 ? 29 : 45;
            for (int x = x0; x <= x0 + 6; x++) {
                for (int z = 67; z <= 77; z++) {
                    boolean edge = x == x0 || x == x0 + 6 || z == 67 || z == 77;
                    boolean bed = (x - x0) % 2 == 1 && z % 2 == 0 && !edge;
                    b.put(x, GROUND, z, bed ? "coarse_dirt" : edge ? QUARTZ : "moss_block");
                    keep(x, z);
                }
            }
            for (int[] c : new int[][]{{x0, 67}, {x0 + 6, 67}, {x0, 77}, {x0 + 6, 77}}) {
                b.put(c[0], FEET, c[1], ROSES);
            }
        }
        for (int z = 68; z <= 76; z += 2) {
            for (int x : new int[]{30, 32, 34, 46, 48, 50}) {
                places.flowers.add(cell(x, GROUND, z));
            }
        }
        int[][] trees = {{14, 70}, {66, 70}, {24, 87}, {57, 88}, {40, 20}, {53, 18}, {27, 15}, {9, 44}, {71, 41}};
        for (int[] t : trees) {
            tree(t[0], t[1], 5 + hash(t[0], 2, t[1], 0, 2));
        }
        int[][] lamps = {{22, 71}, {58, 71}, {20, 60}, {60, 60}, {28, 80}, {52, 80}, {11, 63}, {69, 63}, {7, 38},
                {72, 34}, {20, 9}, {60, 9}, {48, 13}, {33, 12}, {6, 25}, {70, 18}, {30, 90}, {50, 90}, {10, 68}, {70, 66},
                {40, 25}};
        for (int[] l : lamps) {
            if (oval(l[0], l[1]) < 0.9 && b.air(l[0], FEET, l[1]) && GRASS.equals(b.get(l[0], GROUND, l[1]))) {
                post(l[0], l[1]);
            }
        }
        stable();
        arbour();
        // roses climb the great tower and the tea room's west wall
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                if (ring(dx, dz, 9, 8)) {
                    climb(TX + dx, TZ + dz, 9, 2);
                }
            }
        }
        for (int[] t : new int[][]{{11, 54}, {69, 54}, {68, 28}}) {
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    int r = t[1] == 28 ? 3 : 4;
                    if (ring(dx, dz, r + 1, r)) {
                        climb(t[0] + dx, t[1] + dz, 6, 4);
                    }
                }
            }
        }
        // benches: at the back, by the fountain, by the arrival plaza
        for (int[] s : new int[][]{{43, 24, 2}, {44, 24, 2}, {17, 71, 0}, {18, 71, 0}, {33, 88, 3}, {33, 87, 3},
                {47, 88, 1}, {47, 87, 1}}) {
            bench(s[0], FEET, s[1], s[2]);
            keep(s[0] - 1, s[0] + 1, s[1] - 1, s[1] + 1);
        }
    }

    /** Climbing roses on a round wall, higher here and lower there, but never low enough to hop onto from the ground. */
    private void climb(int x, int z, int most, int seldom) {
        if (hash(Math.floorDiv(x, 2), 8, Math.floorDiv(z, 2), 0, seldom) != 0 || !inGrass(x, z)) {
            return;
        }
        int high = 3 + hash(x, 8, z, 1, most - 2);
        for (int y = FEET; y < FEET + high; y++) {
            String s = b.get(x, y, z);
            if (s == null || y == FEET && CastleBlocks.step(s)) {
                b.put(x, y, z, hash(x, y, z, 2, 3) == 0 ? HEDGE : ROSES);
            } else {
                return;
            }
        }
    }

    private boolean inGrass(int x, int z) {
        return GRASS.equals(b.get(x, GROUND, z));
    }

    /** A cherry tree: a leaning trunk with a few boughs, and blossom in soft clouds. */
    private void tree(int x, int z, int high) {
        String log = axis("cherry_log", 'y');
        for (int y = FEET; y < FEET + high; y++) {
            b.put(x, y, z, log);
        }
        int lean = hash(x, 4, z, 0, 4);
        int top = FEET + high;
        for (int k = 0; k < 4; k++) {
            int d = (lean + k) % 4;
            int long0 = k == 0 ? 2 : 1;
            for (int n = 1; n <= long0; n++) {
                b.ifAir(x + CastleBuilder.DX[d] * n, top - 2 + (k + n) % 2, z + CastleBuilder.DZ[d] * n,
                        axis("cherry_log", d % 2 == 0 ? 'z' : 'x'));
            }
        }
        String pink = leaves("cherry");
        blob(x, top + 1, z, 3.0, 0.75, pink, 2);
        for (int k = 0; k < 4; k++) {
            int d = (lean + k) % 4;
            int e = (d + 1) % 4;
            double ox = CastleBuilder.DX[d] * 2 + CastleBuilder.DX[e] * (k % 2 == 0 ? 0.8 : 0.3);
            double oz = CastleBuilder.DZ[d] * 2 + CastleBuilder.DZ[e] * (k % 2 == 0 ? 0.8 : 0.3);
            blob(x + ox, top - 0.4 + (k % 3) * 0.6, z + oz, 2.2 + (k % 2) * 0.4, 0.7, pink, 3);
        }
        for (int dx = -4; dx <= 4; dx++) { // blossom that hangs, and blossom that fell
            for (int dz = -4; dz <= 4; dz++) {
                for (int y = top - 3; y <= top; y++) {
                    if (pink.equals(b.get(x + dx, y, z + dz)) && b.air(x + dx, y - 1, z + dz)
                            && hash(x + dx, y, z + dz, 5, 4) == 0 && y - 1 >= FEET + 3) {
                        b.put(x + dx, y - 1, z + dz, pink);
                    }
                }
                if (dx * dx + dz * dz <= 14 && inGrass(x + dx, z + dz) && hash(x + dx, 6, z + dz, 0, 5) < 3) {
                    b.ifAir(x + dx, FEET, z + dz, petals("pink_petals", x + dx, z + dz));
                }
            }
        }
        keep(x, z);
    }

    private static String petals(String kind, int x, int z) {
        return kind + "[facing=" + CastleBuilder.DIRS[hash(x, 7, z, 0, 4)] + ",flower_amount=" + (2 + hash(x, 7, z, 1, 3))
                + "]";
    }

    /** The unicorn's stable: four posts, a manger of hay and a little pink roof. */
    private void stable() {
        for (int x = 57; x <= 63; x++) {
            for (int z = 72; z <= 76; z++) {
                b.put(x, GROUND, z, x == 57 || x == 63 || z == 72 || z == 76 ? CHERRY_WOOD : CHERRY);
                keep(x, z);
            }
        }
        for (int x : new int[]{57, 63}) {
            for (int z : new int[]{72, 76}) {
                for (int y = FEET; y <= FEET + 3; y++) {
                    b.put(x, y, z, axis("stripped_cherry_log", 'y'));
                }
            }
            b.put(x, FEET, 73, RAIL);
            b.put(x, FEET, 75, RAIL);
        }
        for (int x = 58; x <= 62; x++) {
            b.put(x, FEET, 72, x == 58 || x == 62 ? axis("hay_block", 'y') : RAIL);
            b.put(x, FEET + 3, 76, axis("stripped_cherry_log", 'x'));
            b.put(x, FEET + 3, 72, axis("stripped_cherry_log", 'x'));
        }
        b.put(58, FEET + 1, 72, axis("hay_block", 'x'));
        for (int i = 0; i <= 3; i++) {
            for (int x = 56; x <= 64; x++) {
                int y = FEET + 4 + i;
                if (i == 3) {
                    b.put(x, y, 74, x == 56 || x == 64 ? GOLD : CHERRY);
                } else {
                    b.put(x, y, 71 + i, stair(i == 0 ? "cherry" : "purpur", 2, false));
                    b.put(x, y, 77 - i, stair(i == 0 ? "cherry" : "purpur", 0, false));
                }
                if (x == 57 || x == 63) { // the gable ends
                    for (int z = 72 + i; z <= 76 - i; z++) {
                        if (b.air(x, y, z)) {
                            b.put(x, y, z, "pink_wool");
                        }
                    }
                }
            }
        }
        b.put(60, FEET + 6, 74, CHAIN);
        b.put(60, FEET + 5, 74, HANGING);
    }

    /** A little round pavilion behind the castle, on the walk round it, looking at the rose window. */
    private void arbour() {
        int x0 = 40;
        int z0 = 8;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (disc(dx, dz, 3)) {
                    b.put(x0 + dx, GROUND, z0 + dz, disc(dx, dz, 1) ? "pink_wool" : ring(dx, dz, 3, 2) ? QUARTZ : CHERRY);
                    b.put(x0 + dx, FEET, z0 + dz, null);
                }
                if (disc(dx, dz, 4)) {
                    keep(x0 + dx, z0 + dz);
                }
            }
        }
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            for (int y = FEET; y <= FEET + 3; y++) {
                b.put(x0 + c[0], y, z0 + c[1], y == FEET ? CARVED : PILLAR);
            }
            b.put(x0 + c[0] * 3 / 2, FEET, z0 + c[1] * 3 / 2, ROSES);
        }
        for (int k = -1; k <= 1; k++) {
            bench(x0 + k, FEET, z0 - 3, 0);
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (ring(dx, dz, 3.2, 1)) {
                    b.put(x0 + dx, FEET + 4, z0 + dz, ring(dx, dz, 3.2, 2) ? stair("smooth_quartz", inward(dx, dz), true)
                            : QUARTZ);
                }
            }
        }
        cone(x0, z0, 3.6, FEET + 5, 5);
        b.put(x0, FEET + 4, z0, HANGING);
        for (int y = FEET + 5; b.air(x0, y, z0); y++) { // on a chain from the roof's tip
            b.put(x0, y, z0, CHAIN);
        }
    }

    /** Two pink doors that go home: one in the garden, seen from where one arrives, and one in the hall. */
    private void homeDoors() {
        for (int x = 46; x <= 49; x++) { // the garden's, in a round pink arch with a little house on it
            b.put(x, GROUND, 82, QUARTZ);
            b.put(x, FEET + 3, 82, "pink_wool");
            for (int z = 81; z <= 85; z++) {
                keep(x, z);
            }
            b.put(x, GROUND, 83, QUARTZ);
        }
        for (int y = FEET; y <= FEET + 2; y++) {
            b.put(46, y, 82, "pink_wool");
            b.put(49, y, 82, "pink_wool");
        }
        b.put(47, FEET + 2, 82, stair("purpur", 3, true));
        b.put(48, FEET + 2, 82, stair("purpur", 1, true));
        b.put(46, FEET + 3, 82, stair("cherry", 1, false));
        b.put(49, FEET + 3, 82, stair("cherry", 3, false));
        b.put(47, FEET + 4, 82, QUARTZ);
        b.put(48, FEET + 4, 82, QUARTZ);
        b.put(47, FEET + 5, 82, stair("purpur", 1, false));
        b.put(48, FEET + 5, 82, stair("purpur", 3, false));
        door(47, 82, 0, true);
        door(48, 82, 0, false);
        for (int x : new int[]{45, 50}) {
            b.put(x, FEET, 82, ROSES);
        }
        for (int x = 45; x <= 46; x++) { // the hall's, in its south wall by the gate
            for (int y = FEET; y <= FEET + 2; y++) {
                b.put(x, y, 55, stone(x, y, 55));
            }
            b.put(x, FEET + 2, 54, "pink_wool");
        }
        for (int y = FEET; y <= FEET + 2; y++) {
            b.put(44, y, 54, "pink_wool");
            b.put(47, y, 54, "pink_wool");
        }
        door(46, 54, 2, true);
        door(45, 54, 2, false);
    }

    private void door(int x, int z, int facing, boolean left) {
        for (int k = 0; k < 2; k++) {
            b.put(x, FEET + k, z, "cherry_door[facing=" + CastleBuilder.DIRS[facing] + ",half=" + (k == 0 ? "lower" : "upper")
                    + ",hinge=" + (left ? "left" : "right") + ",open=false,powered=false]");
            tap(x, FEET + k, z, CastleSite.HOME);
        }
    }

    // ---- places ---------------------------------------------------------------------------------------------------------------------

    private static final Object[][] PEEKS = {
            {Area.HALL, Peek.VASE, 33, 16, 36}, {Area.HALL, Peek.CASE, 47, 16, 36}, {Area.HALL, Peek.CHEST, 33, 16, 49},
            {Area.HALL, Peek.HAT_BOX, 47, 16, 49}, {Area.HALL, Peek.BUSH, 33, 16, 53},
            {Area.TEA_ROOM, Peek.BUSH, 15, 16, 37}, {Area.TEA_ROOM, Peek.VASE, 31, 16, 37},
            {Area.TEA_ROOM, Peek.CASE, 23, 16, 37}, {Area.TEA_ROOM, Peek.CHEST, 31, 16, 51},
            {Area.TEA_ROOM, Peek.HAT_BOX, 19, 16, 51},
            {Area.BALLROOM, Peek.VASE, 49, 16, 29}, {Area.BALLROOM, Peek.BUSH, 65, 16, 29},
            {Area.BALLROOM, Peek.CHEST, 65, 16, 51}, {Area.BALLROOM, Peek.HAT_BOX, 49, 16, 51},
            {Area.BALLROOM, Peek.CASE, 65, 16, 40},
            {Area.GALLERY, Peek.CASE, 33, 27, 37}, {Area.GALLERY, Peek.CASE, 33, 27, 44},
            {Area.GALLERY, Peek.HAT_BOX, 47, 27, 38}, {Area.GALLERY, Peek.CHEST, 47, 27, 47},
            {Area.GALLERY, Peek.VASE, 40, 27, 31},
            {Area.TOWER_ROOM, Peek.VASE, 15, 38, 22}, {Area.TOWER_ROOM, Peek.CHEST, 12, 38, 29},
            {Area.TOWER_ROOM, Peek.HAT_BOX, 17, 38, 21}, {Area.TOWER_ROOM, Peek.CASE, 16, 38, 34},
            {Area.GARDEN, Peek.BUSH, 28, 16, 59}, {Area.GARDEN, Peek.BUSH, 52, 16, 59}, {Area.GARDEN, Peek.BUSH, 18, 16, 68},
            {Area.GARDEN, Peek.VASE, 24, 16, 66}, {Area.GARDEN, Peek.CHEST, 60, 16, 79},
            {Area.GARDEN, Peek.HAT_BOX, 55, 16, 82}};

    private void peeks() {
        int n = 0;
        for (Object[] p : PEEKS) {
            Area area = (Area) p[0];
            Peek kind = (Peek) p[1];
            int x = (int) p[2];
            int y = (int) p[3];
            int z = (int) p[4];
            // the way it opens: into the room
            int to = switch (area) {
                case GARDEN -> 2;
                case TOWER_ROOM -> z < TZ ? 2 : 0;
                default -> x == 33 || x == 49 || x == 15 ? 1 : x == 47 || x == 65 || x == 31 ? 3 : z > 44 ? 0 : 2;
            };
            String f = "facing=" + CastleBuilder.DIRS[to];
            b.put(x, y, z, switch (kind) {
                case BUSH, CASE -> kind.block();
                case VASE -> "decorated_pot[cracked=false," + f + ",waterlogged=false]";
                case HAT_BOX -> "pink_shulker_box[facing=up]";
                case CHEST -> "chest[" + f + ",type=single,waterlogged=false]";
            });
            if (kind == Peek.BUSH && !inGrass(x, z)) {
                b.put(x, y - 1, z, "moss_block"); // a bush lives on earth or moss: on a floor it would pop off
            }
            places.peeks.add(new CastleSite.PeekPlace(kind, area, cell(x, y, z)));
            tap(x, y, z, CastleSite.PEEK + n++);
            if (area == Area.GARDEN) {
                keep(x - 1, x + 1, z - 1, z + 1);
            }
        }
    }

    /** The tea table's cells, from its middle: five across with the corners off, as round as blocks go. */
    private static boolean table(int dx, int dz) {
        return Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && Math.abs(dx) + Math.abs(dz) < 4;
    }

    /** Where the animals watch the fireworks from: in the air before the balcony, over the tea room's roof. */
    private static final double[][] FRIENDS = {{12.5, 37.4, 47}, {16, 38, 49.4}, {19.6, 37.3, 50.4}, {23.2, 38.1, 50},
            {26.6, 37.5, 48.4}, {29, 38.2, 45.6}};

    private void spots() {
        double[][] in = {{40.5, 87.5}, {39, 87.5}, {42, 87.5}, {37.5, 88}, {43.5, 88}, {40.5, 89}};
        for (double[] a : in) {
            places.arrivals.add(spot(a[0], FEET, a[1], 180, -13));
        }
        for (int x = BED_X; x <= BED_X + 1; x++) {
            for (int z = BED_Z; z <= BED_Z + 2; z++) {
                tap(x, ROOM, z, CastleSite.BED);
            }
        }
        tap(22, ROOM, 39, CastleSite.BELL);
        tap(40, FEET, 37, CastleSite.PEDESTAL);
        tap(40, FEET + 1, 37, CastleSite.PEDESTAL);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (table(dx, dz)) {
                    tap(TABLE_X + dx, FEET, TABLE_Z + dz, CastleSite.TABLE);
                }
            }
        }
        for (int n = 0; n < 8; n++) {
            places.foods.add(cell(15, FEET + 1, 40 + n));
            tap(15, FEET + 1, 40 + n, CastleSite.FOOD + n);
        }
        for (int n = 0; n < places.stools.size(); n++) {
            places.taps.put(places.stools.get(n).at(), CastleSite.SEAT + n);
        }
        for (int n = 0; n < places.flowers.size(); n++) {
            places.taps.put(places.flowers.get(n), CastleSite.FLOWER + n);
        }
        for (int x0 : new int[]{29, 45}) { // round the beds: a small hand aims badly
            for (int x = x0; x <= x0 + 6; x++) {
                for (int z = 67; z <= 77; z++) {
                    places.taps.putIfAbsent(cell(x, GROUND, z), CastleSite.GARDEN);
                }
            }
            for (int[] c : new int[][]{{x0, 67}, {x0 + 6, 67}, {x0, 77}, {x0 + 6, 77}}) { // the bush before a corner's bed
                places.taps.put(cell(c[0], FEET, c[1]), CastleSite.GARDEN);
            }
        }
        for (int z : new int[]{69, 71, 75, 77}) { // between the lamp posts, from the bridge on
            for (int x : new int[]{37, 43}) {
                places.bushes.add(spot(x + 0.5, FEET, z + 0.5, x == 37 ? -90 : 90, 0));
                keep(x, z);
            }
        }
        for (double[] f : FRIENDS) {
            places.friends.add(spot(f[0], f[1], f[2], 180, 0).facing(spot(20.5, ROOM, 38.5, 0, 0)));
        }
        for (int row = 0; row < 3; row++) {
            for (int c = 0; c < 3; c++) {
                places.tiles.add(cell(53 + 3 * c, FEET, 36 + 3 * row));
            }
        }
        for (int x : new int[]{54, 57, 60}) {
            places.frogs.add(cell(x, FEET + 1, 30));
        }
        places.cells.put("pedestal", cell(40, FEET, 37));
        places.cells.put("bell", cell(22, ROOM, 39));
        places.cells.put("gift_box", cell(17, ROOM, 30));
        places.spots.put("hall", spot(40.5, FEET, 44.5, 180, 0));
        places.spots.put("tea_room", spot(29.5, FEET, 44.5, 90, 0));
        places.spots.put("ballroom", spot(57.5, FEET, 47.5, 180, 0));
        places.spots.put("gallery", spot(40.5, GALLERY, 47.5, 180, 0));
        places.spots.put("tower_room", spot(18.5, ROOM, 26.5, 180, 0));
        places.spots.put("balcony", spot(20.5, ROOM, 38.5, 0, 15));
        places.spots.put("balcony_door", spot(20.5, ROOM + 2.3, 36.9, 0, 0));
        places.spots.put("bed", spot(BED_X + 1.2, ROOM + 0.9, BED_Z + 1.5, -90, 0)); // over its blanket
        places.spots.put("table", spot(TABLE_X + 0.5, FEET + 1, TABLE_Z + 0.5, 0, 0));
        places.spots.put("mirror", spot(33.02, GALLERY, 50, -90, 0));
        places.spots.put("unicorn", spot(60.5, FEET, 74.5, 0, 0));
        places.spots.put("home_garden", spot(48, FEET + 5, 82.5, 0, 0));
        places.spots.put("home_hall", spot(46, FEET + 3, 53.3, 180, 0));
        places.spots.put("tea_level", spot(29.6, FEET, 40.4, -45, 0));
        places.spots.put("tea_sign", spot(33.8, FEET + 6.3, 44.5, -90, 0));
        places.spots.put("ball_sign", spot(47.2, FEET + 7.2, 44.5, 90, 0));
        places.spots.put("gate", spot(40.5, FEET, 56.5, 180, 0));
        places.spots.put("tower_arch", spot(33.5, FEET + 4, 32.5, 90, 0));
        places.spots.put("waltz", spot(57.5, FEET, 40.5, 0, 0));
        // the open books that tell how to play: beside every way, and in sight of whoever comes in
        places.spots.put("book_hall", spot(37.2, FEET, 51, -35, 0));
        places.spots.put("book_tea", spot(25.4, FEET, 51.2, -165, 0));
        places.spots.put("book_ball", spot(54.6, FEET, 51.1, 165, 0));
        places.spots.put("book_tiara", spot(36.9, FEET, 40.6, -10, 0));
        way(40.5, 85.5, 40.5, 44.5);
        way(40.5, 44.5, 29.5, 44.5, 29.5, 49.5);
        way(40.5, 44.5, 51.5, 44.5);
        way(40.5, 44.5, 37.5, 36.5, 37.5, 32.5, 33.5, 32.5);
    }

    private void way(double... xz) {
        List<Spot> line = new ArrayList<>();
        for (int i = 0; i < xz.length; i += 2) {
            line.add(spot(xz[i], FEET, xz[i + 1], 0, 0));
        }
        places.ways.add(List.copyOf(line));
    }

    private Spot spot(double x, double y, double z, float yaw, float pitch) {
        return new Spot(box.minX() + x, box.minY() + y, box.minZ() + z, yaw, pitch);
    }

    private Cell cell(int x, int y, int z) {
        return new Cell(box.minX() + x, box.minY() + y, box.minZ() + z);
    }

    private void tap(int x, int y, int z, String key) {
        String was = places.taps.put(cell(x, y, z), key);
        if (was != null && !was.equals(key)) {
            throw new IllegalStateException("two taps on one block at " + x + "," + y + "," + z + ": " + was + ", " + key);
        }
    }

    /** Wild flowers and grass on the lawns, thicker at the back where nobody trims it. */
    private void meadow() {
        String[] flowers = {"pink_tulip", "azure_bluet", "oxeye_daisy", "allium", "lily_of_the_valley", "white_tulip"};
        for (int x = 1; x < SIZE_X - 1; x++) {
            for (int z = 1; z < SIZE_Z - 1; z++) {
                if (!inGrass(x, z) || !b.air(x, FEET, z) || kept.contains((long) x << 32 | z)) {
                    continue;
                }
                int patch = hash(Math.floorDiv(x + 2, 5), 21, Math.floorDiv(z + 1, 5), 0, 10);
                int n = hash(x, 22, z, 0, 20);
                String s = null;
                if (patch < 4 && n < 9) {
                    s = n < 6 ? flowers[hash(Math.floorDiv(x, 5), 23, Math.floorDiv(z, 5), 0, flowers.length)]
                            : petals("pink_petals", x, z);
                } else if (patch == 4 && n < 12) {
                    s = petals("wildflowers", x, z);
                } else if (n == 19) {
                    s = "short_grass";
                }
                if (s != null) {
                    b.put(x, FEET, z, s);
                }
            }
        }
    }

    // ---- light ------------------------------------------------------------------------------------------------------------------------

    /** Which part of the castle a place is in (offsets from the box's corner). */
    static Area area(double x, double y, double z) {
        if (x >= 33 && x < 48 && z >= 31 && z < 54.5) {
            return y >= GALLERY - 1.5 ? Area.GALLERY : Area.HALL;
        }
        if (y >= ROOM - 1.6) {
            return disc((int) Math.floor(x) - TX, (int) Math.floor(z) - TZ, 9) || z < 41 && x < 32 ? Area.TOWER_ROOM
                    : Area.GARDEN;
        }
        if (disc((int) Math.floor(x) - TX, (int) Math.floor(z) - TZ, 7) || x >= 26 && x < 33 && z >= 31 && z < 34) {
            return Area.STAIR;
        }
        if (x >= 15 && x < 33 && z >= 37 && z < 52) {
            return Area.TEA_ROOM;
        }
        return x >= 48 && x < 66 && z >= 29 && z < 52 ? Area.BALLROOM : Area.GARDEN;
    }

    /** Whether feet are inside the tower room's walls, at a height one stands or climbs to in it. */
    static boolean inTowerRoom(int x, double y, int z) {
        return y >= ROOM && y <= ROOM + 3 && disc(x - TX, z - TZ, 8);
    }

    /** The least light at a floor's feet and head. */
    static int brightness(CastleBuilder b, byte[] light, CastleWalk.Stand s) {
        int y = (int) Math.floor(s.y());
        return Math.max(b.lightAt(light, s.x(), y, s.z()), b.lightAt(light, s.x(), y + 1, s.z()));
    }

    /** The light a floor needs. */
    static int wanted(CastleWalk.Stand s) {
        return area(s.x() + 0.5, s.y(), s.z() + 0.5) == Area.GARDEN ? LIT_OUT : LIT_IN;
    }

    /** Unseen lights wherever the lamps leave a floor too dark, always in the same order. */
    private CastleWalk light() {
        CastleWalk walk = new CastleWalk(b, 40, 87, FEET);
        byte[] light = b.blockLight();
        List<CastleWalk.Stand> floors = new ArrayList<>(walk.reach());
        floors.sort(Comparator.comparingDouble(CastleWalk.Stand::y).thenComparingInt(CastleWalk.Stand::x)
                .thenComparingInt(CastleWalk.Stand::z));
        for (CastleWalk.Stand s : floors) {
            if (brightness(b, light, s) >= wanted(s)) {
                continue;
            }
            for (int up = 3; up >= 1; up--) {
                int y = (int) Math.ceil(s.y()) + up;
                if (b.air(s.x(), y, s.z())) {
                    b.lamp(light, s.x(), y, s.z());
                    break;
                }
            }
        }
        return walk;
    }

    /** The builder of a box's castle once it is drawn, for the tests: the same steps as {@link #plan}. */
    static CastleBuilder drawn(Box box) {
        CastlePlanner p = new CastlePlanner(box);
        p.build();
        return p.b;
    }
}
