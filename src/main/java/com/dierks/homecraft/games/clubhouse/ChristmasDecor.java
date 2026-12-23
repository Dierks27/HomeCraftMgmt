package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.pack.BallArt;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Clubhouse dressed for Christmas (0.62.0; the owner: "nothing has happened for events or anything like that on the
 * server"), pure: where everything stands in the generated room, as {@link ClubhousePlanner.Prop}s that
 * {@link ClubDecor} draws. Nothing here is a block, so the plan (and its pinned hash) is untouched, nothing is in
 * anyone's way, and it all comes and goes with its keys ({@value #PREFIX}...) when the season starts or ends.
 *
 * <ul>
 *   <li><b>The tree</b> stands where everyone arriving faces it: in the tall house (plan 20) upstairs on the green over
 *   the toy castle's bay, in a lower one at the head of the Great Hall under the results board. Stacked, tapering tiers of spruce leaves,
 *   each two squares turned an eighth of a turn apart (a rounder look from every side), on a red tree skirt over a
 *   spruce trunk; coloured lights round each tier's lower edge (they twinkle while someone is in, {@link ClubDecor}),
 *   the ball pit's shiny balls as ornaments ({@link BallArt}), and a glowing gold star on top. Short enough that the
 *   results board above it stays in view. No regular walks through it ({@link #keepOut}).</li>
 *   <li><b>Presents</b> (Christmas morning) in an arc round the tree's front: a box in a bright colour with a ribbon
 *   round it and a bow on top, a name over it, and a tap target ({@code look tap}). Each player's present keeps its
 *   place and its colour while the others come and go.</li>
 *   <li><b>Stockings</b> hang from the fireplace's mantel in the 19th Hole, red and green with white cuffs, a name under
 *   each.</li>
 *   <li><b>Garland and lights</b> along the back bar's top, and <b>a wreath</b> with a red bow between the archways to
 *   the side rooms.</li>
 * </ul>
 * Where each of them is depends on the house: {@link Where#of} gives a box's places. Snow falls outside the windows and over the glass roof while someone is in ({@link #snowPoint}); inside stays dry.
 */
final class ChristmasDecor {

    /** Every Christmas decoration's key starts with this. */
    static final String PREFIX = "xmas.";
    /** The lights' keys start with this: they twinkle. */
    static final String LIGHT = "xmas.light.";
    /** A present's keys: {@code xmas.present.<player>.<part>}. */
    static final String PRESENT = "xmas.present.";
    /** The star's key. */
    static final String STAR = "xmas.tree.star";

    // ---- the tree (block offsets from the box's corner) ------------------------------------------------------------
    /** Its tiers: each {side, bottom over the floor, height}; the side of each of its two turned squares. */
    static final double[][] TIERS = {{2.9, 0.42, 1.0}, {2.4, 1.18, 0.95}, {1.95, 1.9, 0.9}, {1.5, 2.6, 0.85},
            {1.05, 3.25, 0.8}, {0.6, 3.85, 0.75}};
    /** Lights round each tier's lower edge (the top tier has the star instead), and the ball ornaments on each. */
    static final int[] TIER_LIGHTS = {12, 10, 8, 6, 4, 0};
    static final int[] TIER_BALLS = {5, 4, 4, 3, 0, 0};
    /** A light's size, an ornament's, the star's. */
    static final float LIGHT_SIZE = 0.13f;
    static final float BALL_SIZE = 0.3f;
    static final float STAR_SIZE = 0.52f;
    /** The colours the lights cycle through. */
    static final String[] LIGHT_COLOURS = {"RED_CONCRETE", "YELLOW_CONCRETE", "LIGHT_BLUE_CONCRETE", "LIME_CONCRETE",
            "MAGENTA_CONCRETE", "ORANGE_CONCRETE", "BLUE_CONCRETE"};

    /** The tree's top (its last tier's top) over the floor. */
    static double treeTop() {
        double[] t = TIERS[TIERS.length - 1];
        return t[1] + t[2];
    }

    /** The star's middle over the floor. */
    static double starY() {
        return treeTop() + 0.3;
    }

    // ---- the presents ----------------------------------------------------------------------------------------------
    /** The presents' arc: how far from the tree's middle, and how far apart at most (radians). */
    static final double PRESENT_R = 2.5;
    static final double PRESENT_STEP = 0.27;
    /** The arc's whole width (radians): from the tree's west side round its front to its east side. */
    static final double PRESENT_ARC = Math.toRadians(220);
    /** On the tall house's bay: how many stand between its rails, and where the others' arc begins on either side. */
    static final int BAY_FRONT = 8;
    static final double BAY_STEP = 0.25;
    static final double BAY_SIDE = 1.24;
    static final double BAY_SIDE_STEP = 0.232;
    static final double BAY_SIDE_ARC = 3 * BAY_SIDE_STEP;
    /** A present's box (its width and height), and its tap target. */
    static final float BOX_W = 0.5f;
    static final float BOX_H = 0.4f;
    static final float TAP_W = 0.75f;
    static final float TAP_H = 0.8f;
    /** The presents' colours, and their ribbons'. */
    static final String[] BOXES = {"RED_CONCRETE", "BLUE_CONCRETE", "LIME_CONCRETE", "PURPLE_CONCRETE",
            "LIGHT_BLUE_CONCRETE", "MAGENTA_CONCRETE", "ORANGE_CONCRETE", "YELLOW_CONCRETE"};
    static final String[] RIBBONS = {"YELLOW_CONCRETE", "WHITE_CONCRETE", "RED_CONCRETE", "YELLOW_CONCRETE",
            "WHITE_CONCRETE", "YELLOW_CONCRETE", "WHITE_CONCRETE", "RED_CONCRETE"};

    // ---- the stockings -------------------------------------------------------------------------------------------
    /** The mantel's front face (x), the top of the stockings (under the mantel's slab), its length (z). */
    static final double MANTEL_X = 3.0;
    static final double MANTEL_Y = 3.5;
    static final double MANTEL_LEN = 5;
    /** The most stockings the mantel holds, and how far apart they hang at most. */
    static final int MAX_STOCKINGS = 10;
    static final double STOCKING_STEP = 0.5;

    // ---- the bar and the wreath ------------------------------------------------------------------------------------
    /** The back bar's top (y) and its ends (z): the garland lies along it. */
    static final double BAR_TOP = 4.0;
    static final int BAR_Z0 = 2;
    static final int BAR_Z1 = 10;
    /** How big the wreath is. */
    static final double WREATH_R = 0.42;

    /**
     * Where a house has its Christmas things (offsets from the box's corner).
     *
     * @param treeX    the tree's middle, on the hall's middle line
     * @param treeY    the floor it stands on (its carpet's block)
     * @param front    which way its front looks: 1 south, -1 north (the arrivals' side; the presents lie there)
     * @param keep     the floor the tree and its presents take: {x0, z0, x1, z1}
     * @param mantelZ  the middle of the fireplace's mantel
     * @param barFront the back bar's front, where the garland hangs
     * @param wreathY  the wreath's middle over the floor's layer, on the wall's face {@code wreathZ}, over the middle line
     * @param roof     over this the hall is outside (the snow falls there)
     */
    record Where(double treeX, int treeY, double treeZ, int front, int[] keep, double mantelZ, double barFront,
                 double wreathY, double wreathZ, double roof) {

        private static final Where LOW = new Where(16.0, 1, 4.3, 1, new int[]{13, 2, 18, 6},
                (ClubhousePlanner.CHIMNEY_Z0 + ClubhousePlanner.CHIMNEY_Z1 + 1) / 2.0, 2.0, 3.4, ClubhousePlanner.MAIN_Z - 1,
                ClubhousePlanner.ROOF + 1);
        /** The tall house: on the bay over the toy castle, so it hides nothing; the presents by the galleries' stairs. */
        private static final Where TALL = new Where(16.0, GrandHall.DECK + 1, 26.8, -1, new int[]{13, 24, 18, 28},
                (GrandHall.CHIMNEY_Z0 + GrandHall.CHIMNEY_Z1 + 1) / 2.0, 2.44, 5.6, GrandHall.BAY_Z0, 23);

        static Where of(Box box) {
            return ClubhousePlanner.high(box) ? TALL : LOW;
        }
    }

    private ChristmasDecor() {
    }

    /** One player with a stocking or a present: who, and the name on it. */
    record Named(UUID id, String name) {
    }

    /**
     * What Christmas looks like in the room in {@code box} now: nothing when {@code on} is false; else the tree, the
     * stockings for {@code stockings} (the first {@value #MAX_STOCKINGS}), the garland, the wreath, and the presents for
     * {@code presents} (each in its place among {@code listed}, the whole list, so it keeps it).
     */
    static List<ClubhousePlanner.Prop> props(Box box, boolean on, List<Named> stockings, List<Named> listed,
                                             java.util.Set<UUID> presents) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        if (!on || box == null) {
            return out;
        }
        double x0 = box.minX();
        double y0 = box.minY();
        double z0 = box.minZ();
        Where at = Where.of(box);
        tree(out, x0 + at.treeX(), y0 + at.treeY() + RegularSpots.CARPET, z0 + at.treeZ());
        stockings(out, x0, y0, z0 + at.mantelZ(), stockings);
        bar(out, x0 + at.barFront(), y0, z0);
        wreath(out, x0 + at.treeX(), y0 + at.wreathY(), z0 + at.wreathZ());
        for (int i = 0; i < listed.size(); i++) {
            Named n = listed.get(i);
            if (presents != null && presents.contains(n.id())) {
                present(out, box, n, i, listed.size());
            }
        }
        return out;
    }

    // ---- the tree --------------------------------------------------------------------------------------------------

    /** The tree on the floor at {@code base}, its middle at (cx, cz). */
    private static void tree(List<ClubhousePlanner.Prop> out, double cx, double base, double cz) {
        // the skirt: a red octagon on the floor, and the trunk
        out.add(turn("xmas.tree.skirt.0", "RED_WOOL", cx, base, cz, 0f, 3.3f, 0.04f, 3.3f, false));
        out.add(turn("xmas.tree.skirt.1", "RED_WOOL", cx, base, cz, 45f, 3.3f, 0.04f, 3.3f, false));
        out.add(turn("xmas.tree.trunk", "SPRUCE_LOG", cx, base, cz, 0f, 0.5f, 0.6f, 0.5f, false));
        for (int t = 0; t < TIERS.length; t++) {
            float side = (float) TIERS[t][0];
            double bottom = base + TIERS[t][1];
            float h = (float) TIERS[t][2];
            out.add(turn("xmas.tree.tier." + t + ".a", "SPRUCE_LEAVES", cx, bottom, cz, 0f, side, h, side, false));
            out.add(turn("xmas.tree.tier." + t + ".b", "SPRUCE_LEAVES", cx, bottom, cz, 45f, side, h, side, false));
            int n = TIER_LIGHTS[t];
            for (int k = 0; k < n; k++) {
                double a = 2 * Math.PI * k / n + t * 0.37;
                double r = surface(a, side / 2.0) + 0.03;
                String colour = LIGHT_COLOURS[Math.floorMod(k + 2 * t, LIGHT_COLOURS.length)];
                out.add(turn(LIGHT + "tree." + t + "." + k, colour, cx + r * Math.sin(a), bottom + 0.06,
                        cz + r * Math.cos(a), 0f, LIGHT_SIZE, LIGHT_SIZE, LIGHT_SIZE, true));
            }
            int balls = TIER_BALLS[t];
            for (int k = 0; k < balls; k++) {
                double a = 2 * Math.PI * (k + 0.5) / balls + t * 0.9;
                double r = surface(a, side / 2.0) + BALL_SIZE * 0.25;
                BallArt.Ball ball = BallArt.BALLS.get(Math.floorMod(k * 3 + t, BallArt.BALLS.size()));
                out.add(ClubhousePlanner.Prop.item("xmas.tree.ball." + t + "." + k, ball.modelId(),
                        cx + r * Math.sin(a), bottom + h * 0.45, cz + r * Math.cos(a), 0f, BALL_SIZE, "ball"));
            }
        }
        // the star: two gold diamonds crossed, lit
        double sy = starY();
        out.add(new ClubhousePlanner.Prop(STAR + ".0", "GOLD_BLOCK", true, cx, base + sy, cz, 0f, STAR_SIZE,
                STAR_SIZE, 0.1f, "diamond+lit"));
        out.add(new ClubhousePlanner.Prop(STAR + ".1", "GOLD_BLOCK", true, cx, base + sy, cz, 90f, STAR_SIZE,
                STAR_SIZE, 0.1f, "diamond+lit"));
    }

    /**
     * How far the tree's side is from its middle at angle {@code a} (radians, 0 towards +z) for a tier of half-side
     * {@code half}: the further of its two squares there (one square, and one turned an eighth of a turn).
     */
    static double surface(double a, double half) {
        double s0 = half / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a)));
        double b = a - Math.PI / 4;
        double s1 = half / Math.max(Math.abs(Math.cos(b)), Math.abs(Math.sin(b)));
        return Math.max(s0, s1);
    }

    /** A block display standing on (x, y, z) by its middle, turned {@code yaw} about the upright: {@code look turn}. */
    static ClubhousePlanner.Prop turn(String key, String what, double x, double y, double z, float yaw, float sx,
                                      float sy, float sz, boolean lit) {
        return new ClubhousePlanner.Prop(key, what, true, x, y, z, yaw, sx, sy, sz, lit ? "turn+lit" : "turn");
    }

    /** Where the tree and its presents stand in {@code box}: no regular (or Santa) walks there while it is up. */
    static Box keepOut(Box box) {
        Where at = Where.of(box);
        int[] k = at.keep();
        return new Box(box.minX() + k[0], box.minY() + at.treeY() - 1, box.minZ() + k[1], box.minX() + k[2],
                box.minY() + at.treeY() + 2, box.minZ() + k[3]);
    }

    // ---- the presents ----------------------------------------------------------------------------------------------

    /** Where present {@code i} of {@code n} stands (x, z offsets from the box's corner), and the way it faces (yaw). */
    static double[] presentAt(Box box, int i, int n) {
        Where at = Where.of(box);
        double a = at.front() > 0 ? lowArc(i, n) : bayArc(i - (n - 1) / 2.0, n);
        double x = at.treeX() + PRESENT_R * Math.sin(a);
        double z = at.treeZ() + at.front() * PRESENT_R * Math.cos(a);
        return new double[]{x, z, at.front() > 0 ? Math.toDegrees(-a) : 180 + Math.toDegrees(a)};
    }

    /** A present's angle round the tree: 0 is straight in front of it (the hall's way), all of them side by side. */
    private static double lowArc(int i, int n) {
        return (i - (n - 1) / 2.0) * (n <= 1 ? 0 : Math.min(PRESENT_STEP, PRESENT_ARC / (n - 1)));
    }

    /**
     * The same on the tall house's bay, whose rails close in on either side of the tree's front: up to
     * {@value #BAY_FRONT} presents stand between them, the rest behind their ends, on the bridge ({@code from}: how many
     * places from the middle).
     */
    private static double bayArc(double from, int n) {
        double far = Math.abs(from);
        double front = (BAY_FRONT - 1) / 2.0;
        if (far <= front) {
            return from * BAY_STEP;
        }
        double beyond = Math.ceil(far - front) - 1; // 0: the first one past the rail's end
        double last = Math.ceil((n - 1) / 2.0 - front) - 1;
        return Math.signum(from) * (BAY_SIDE + beyond * (last <= 0 ? 0 : Math.min(BAY_SIDE_STEP, BAY_SIDE_ARC / last)));
    }

    /** The box colour of a player's present (the same every time for them). */
    static int colourOf(UUID id) {
        return Math.floorMod(id.hashCode(), BOXES.length);
    }

    /** Present {@code i} of {@code n} for {@code who}: its box, ribbon, bow, name and tap target. */
    private static void present(List<ClubhousePlanner.Prop> out, Box box, Named who, int i, int n) {
        double[] at = presentAt(box, i, n);
        double x = box.minX() + at[0];
        double z = box.minZ() + at[1];
        double y = box.minY() + Where.of(box).treeY() + RegularSpots.CARPET;
        float yaw = (float) at[2] + (Math.floorMod(who.id().hashCode() >> 4, 21) - 10);
        int c = colourOf(who.id());
        String k = PRESENT + who.id() + ".";
        out.add(turn(k + "box", BOXES[c], x, y, z, yaw, BOX_W, BOX_H, BOX_W, false));
        out.add(turn(k + "ribbon.a", RIBBONS[c], x, y - 0.005, z, yaw, BOX_W + 0.02f, BOX_H + 0.01f, 0.09f, false));
        out.add(turn(k + "ribbon.b", RIBBONS[c], x, y - 0.005, z, yaw, 0.09f, BOX_H + 0.01f, BOX_W + 0.02f, false));
        out.add(turn(k + "bow", RIBBONS[c], x, y + BOX_H, z, yaw + 45f, 0.17f, 0.1f, 0.17f, false));
        out.add(new ClubhousePlanner.Prop(k + "label", "&f" + who.name(), false, x, y + 0.78 + (i % 2) * 0.28, z, 0f,
                0.45f, 0.45f, 0.45f, "label"));
        out.add(new ClubhousePlanner.Prop(k + "tap", "INTERACTION", false, x, y - 0.05, z, 0f, TAP_W, TAP_H, TAP_W,
                "tap"));
    }

    /** Whose present a prop key is ({@code xmas.present.<id>.tap}), or {@code null}. */
    static UUID presentOf(String key) {
        if (key == null || !key.startsWith(PRESENT)) {
            return null;
        }
        String rest = key.substring(PRESENT.length());
        int dot = rest.indexOf('.');
        try {
            return UUID.fromString(dot < 0 ? rest : rest.substring(0, dot));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** The top of a player's present (where the sparkle only they see goes), or {@code null} when it isn't listed. */
    static double[] presentTop(Box box, List<Named> listed, UUID id) {
        for (int i = 0; i < listed.size(); i++) {
            if (listed.get(i).id().equals(id)) {
                double[] at = presentAt(box, i, listed.size());
                return new double[]{box.minX() + at[0], box.minY() + Where.of(box).treeY() + BOX_H + 0.35, box.minZ() + at[1]};
            }
        }
        return null;
    }

    // ---- the stockings -----------------------------------------------------------------------------------------------

    /** The middle of stocking {@code i} of {@code n} along the mantel (z, from the mantel's middle). */
    static double stockingZ(int i, int n) {
        double step = Math.min(STOCKING_STEP, (MANTEL_LEN - 0.4) / Math.max(1, n));
        return (i - (n - 1) / 2.0) * step;
    }

    private static void stockings(List<ClubhousePlanner.Prop> out, double x0, double y0, double middle,
                                  List<Named> names) {
        int n = Math.min(MAX_STOCKINGS, names.size());
        double face = x0 + MANTEL_X;
        double top = y0 + MANTEL_Y;
        for (int i = 0; i < n; i++) {
            Named who = names.get(i);
            double c = middle + stockingZ(i, n);
            String k = "xmas.stocking." + who.id() + ".";
            String body = i % 2 == 0 ? "RED_WOOL" : "GREEN_WOOL";
            out.add(block(k + "cuff", "WHITE_WOOL", face, top - 0.16, c - 0.13, 0.13f, 0.16f, 0.26f));
            out.add(block(k + "leg", body, face + 0.01, top - 0.6, c - 0.1, 0.1f, 0.45f, 0.2f));
            out.add(block(k + "foot", body, face + 0.01, top - 0.62, c - 0.1, 0.1f, 0.15f, 0.34f));
            out.add(new ClubhousePlanner.Prop(k + "label", "&f" + who.name(), false, face + 0.2,
                    top - 0.85 - (i % 2) * 0.2, c, 0f, 0.32f, 0.32f, 0.32f, "label"));
        }
    }

    private static ClubhousePlanner.Prop block(String key, String what, double x, double y, double z, float sx,
                                               float sy, float sz) {
        return new ClubhousePlanner.Prop(key, what, true, x, y, z, 0f, sx, sy, sz, "block");
    }

    // ---- the bar's garland and the wreath ------------------------------------------------------------------------

    private static void bar(List<ClubhousePlanner.Prop> out, double front, double y0, double z0) {
        double top = y0 + BAR_TOP;
        for (int k = BAR_Z0; k <= BAR_Z1; k++) {
            out.add(block("xmas.garland." + k, "SPRUCE_LEAVES", front - 0.42, top, z0 + k, 0.4f, 0.24f, 1f));
        }
        int n = 0;
        for (double z = BAR_Z0 + 0.375; z < BAR_Z1 + 1; z += 0.75) {
            out.add(turn(LIGHT + "bar." + n, LIGHT_COLOURS[n % LIGHT_COLOURS.length], front + 0.02, top + 0.05,
                    z0 + z, 0f, LIGHT_SIZE, LIGHT_SIZE, LIGHT_SIZE, true));
            n++;
        }
    }

    /** The wreath on the wall's face at {@code face} (z), its middle at (cx, cy). */
    private static void wreath(List<ClubhousePlanner.Prop> out, double cx, double cy, double face) {
        int leaves = 10;
        float s = 0.26f;
        for (int k = 0; k < leaves; k++) {
            double a = 2 * Math.PI * k / leaves;
            out.add(block("xmas.wreath.leaf." + k, "SPRUCE_LEAVES", cx + WREATH_R * Math.sin(a) - s / 2,
                    cy + WREATH_R * Math.cos(a) - s / 2, face - 0.2, s, s, 0.2f));
        }
        for (int k = 0; k < 4; k++) {
            double a = 2 * Math.PI * (k + 0.5) / 4 + 0.4;
            out.add(new ClubhousePlanner.Prop("xmas.wreath.berry." + k, "RED_CONCRETE", true,
                    cx + WREATH_R * Math.sin(a) - 0.05, cy + WREATH_R * Math.cos(a) - 0.05, face - 0.26, 0f, 0.1f,
                    0.1f, 0.06f, "block+lit"));
        }
        // the bow at its bottom: two loops and the knot, red
        double by = cy - WREATH_R - 0.08;
        out.add(block("xmas.wreath.bow.0", "RED_WOOL", cx - 0.24, by, face - 0.25, 0.2f, 0.14f, 0.05f));
        out.add(block("xmas.wreath.bow.1", "RED_WOOL", cx + 0.04, by, face - 0.25, 0.2f, 0.14f, 0.05f));
        out.add(block("xmas.wreath.bow.knot", "RED_WOOL", cx - 0.06, by - 0.01, face - 0.27, 0.12f, 0.16f, 0.07f));
    }

    // ---- the snow --------------------------------------------------------------------------------------------------

    /**
     * A snowflake's start outside the main room of {@code box}, from four numbers in [0, 1): past its north, west or east
     * wall (by the windows' height) or over its glass roof; never inside the room, so inside stays dry.
     */
    static double[] snowPoint(Box box, double side, double u, double v, double w) {
        double x0 = box.minX();
        double y0 = box.minY();
        double z0 = box.minZ();
        double len = ClubhousePlanner.MAIN_Z;
        double out = 0.6 + 3.4 * v;
        double up = y0 + 3 + 11 * w;
        if (side < 0.25) {
            return new double[]{x0 + len * u, up, z0 - out}; // north
        }
        if (side < 0.5) {
            return new double[]{x0 - out, up, z0 + len * u}; // west
        }
        if (side < 0.75) {
            return new double[]{x0 + box.sizeX() + out, up, z0 + len * u}; // east
        }
        // over the roof (its glass is the room's top), the whole main room
        return new double[]{x0 + len * u, y0 + Where.of(box).roof() + 0.5 + 2.5 * w, z0 + len * v};
    }

    /** Whether a point is inside the main room's walls and under its roof (the snow never is). */
    static boolean insideMain(Box box, double x, double y, double z) {
        return x >= box.minX() && x < box.minX() + box.sizeX() && z >= box.minZ() && z < box.minZ() + ClubhousePlanner.MAIN_Z
                && y >= box.minY() && y < box.minY() + Where.of(box).roof();
    }
}
