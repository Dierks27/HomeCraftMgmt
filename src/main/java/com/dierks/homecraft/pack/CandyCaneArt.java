package com.dierks.homecraft.pack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.62.0: Santa's candy canes, painted here in code like the ball pit's balls ({@link BallArt}; the owner: "Can you make
 * a simple model for this?"). A red and white striped candy cane, a hook at its top, each a flat 32 x 32 item icon on a
 * clear background: a round tube lit from the left, its stripes running round it on a slant, a darker rim so it reads on
 * any background. The keepsake (the first candy cane of a Christmas, kept and never eaten) has a gold bow tied on its
 * stick and a gold sparkle by its hook.
 *
 * <p><b>In the pack</b>, the same way as the balls: for each an item definition {@code assets/hcm/items/<name>.json}
 * ({@code hcm:candy_cane}, {@code hcm:candy_cane_keepsake}), its model under {@code models/item/placeholder/} (held like
 * a tool, {@code minecraft:item/handheld}), and its picture at {@code textures/item/candy/<name>.png}. The owner's
 * drop-in can replace one (an item definition of that name) or only repaint it (a PNG at the same path).
 *
 * <p>Pure: no server.
 */
public final class CandyCaneArt {

    /** Each picture is this many pixels square. */
    public static final int SIZE = CardArt.SIZE;
    /** The edible candy cane's model name, and the keepsake's. */
    public static final String CANE = "candy_cane";
    public static final String KEEPSAKE = "candy_cane_keepsake";
    /** Both, in order. */
    public static final List<String> NAMES = List.of(CANE, KEEPSAKE);

    /** The stripes' colours, and the bow's gold (and its shadow). */
    static final int RED = 0xD7232B;
    static final int WHITE = 0xF7F4EE;
    static final int GOLD = 0xF5C431;
    static final int GOLD_DARK = 0xA87612;

    /** {@code assets/hcm/textures/item/candy/<name>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/item/candy/([a-z0-9_]+)\\.png$");

    // ---- the cane's shape: a tube along a path (pixels, y down) ------------------------------------------------------
    /** The stick's middle line (x), and where it starts at the bottom and meets the hook. */
    static final double STICK_X = 11.0;
    static final double STICK_BOTTOM = 28.2;
    static final double HOOK_Y = 12.5;
    /** The hook: a half circle over the top, from the stick round to its tip, which hangs down a little. */
    static final double HOOK_R = 5.6;
    static final double TIP_DROP = 3.6;
    /** The tube's width, and how long one stripe is along it. */
    static final double WIDTH = 5.4;
    static final double STRIPE = 2.7;
    /** How much the stripes slant across the tube. */
    static final double SLANT = 0.85;
    /** The path, as points every so far along it: x, y, the length so far, and the way it goes (dx, dy). */
    private static final double STEP = 0.05;
    private static final double[][] PATH = path();

    private CandyCaneArt() {
    }

    /** The path's points, bottom of the stick to the hook's tip. */
    private static double[][] path() {
        List<double[]> pts = new ArrayList<>();
        double s = 0;
        // the stick, bottom to top
        for (double y = STICK_BOTTOM; y > HOOK_Y; y -= STEP) {
            pts.add(new double[]{STICK_X, y, s, 0, -1});
            s += STEP;
        }
        // the hook, over the top: angle pi (the stick's side) to 2 pi (the tip's side), y down so up is -sin
        double cx = STICK_X + HOOK_R;
        int n = (int) Math.ceil(Math.PI * HOOK_R / STEP);
        for (int i = 0; i <= n; i++) {
            double a = Math.PI + Math.PI * i / n;
            pts.add(new double[]{cx + HOOK_R * Math.cos(a), HOOK_Y + HOOK_R * Math.sin(a), s, -Math.sin(a),
                    Math.cos(a)});
            s += Math.PI * HOOK_R / n;
        }
        // the tip, hanging down
        for (double d = STEP; d <= TIP_DROP; d += STEP) {
            pts.add(new double[]{cx + HOOK_R, HOOK_Y + d, s, 0, 1});
            s += STEP;
        }
        return pts.toArray(new double[0][]);
    }

    /** The nearest point of the path to (x, y): its index. */
    private static int nearest(double x, double y) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < PATH.length; i++) {
            double dx = x - PATH[i][0];
            double dy = y - PATH[i][1];
            double d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /** Whether (x, y) is on the cane: within half its width of the path. */
    static boolean onCane(double x, double y) {
        double[] p = PATH[nearest(x, y)];
        return Math.hypot(x - p[0], y - p[1]) <= WIDTH / 2;
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /** The edible candy cane, {@link #SIZE} square, as ARGB pixels row by row: each pixel clear or solid. */
    public static int[] paintCane() {
        return paint(false);
    }

    /** The keepsake: the candy cane with a gold bow on its stick and a gold sparkle by its hook. */
    public static int[] paintKeepsake() {
        return paint(true);
    }

    /** The picture of {@code name} ({@link #CANE} or {@link #KEEPSAKE}). */
    public static int[] paint(String name) {
        return paint(KEEPSAKE.equals(name));
    }

    private static int[] paint(boolean keepsake) {
        int[] px = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int in = 0;
                for (int sy = 0; sy < 4; sy++) { // four by four samples a pixel: a smooth edge, the same every time
                    for (int sx = 0; sx < 4; sx++) {
                        in += onCane(x + (sx + 0.5) / 4.0, y + (sy + 0.5) / 4.0) ? 1 : 0;
                    }
                }
                if (in < 8) {
                    continue; // clear
                }
                double cx = x + 0.5;
                double cy = y + 0.5;
                double[] p = PATH[nearest(cx, cy)];
                // across the tube: +1 on the path's left (the stick's left, the hook's outside), -1 on its right
                double across = ((cx - p[0]) * p[4] - (cy - p[1]) * p[3]) / (WIDTH / 2);
                across = Math.max(-1, Math.min(1, across));
                boolean red = Math.floorMod((int) Math.floor((p[2] + SLANT * across * WIDTH / 2) / STRIPE), 2) == 0;
                int base = red ? RED : WHITE;
                // a round tube lit from the left: bright down its lit side, darker to the other, a white shine
                double light = across; // the stick's left (and the hook's outside) faces the light
                double shade = 0.72 + 0.28 * Math.sqrt(1 - across * across) + 0.12 * light;
                double shine = Math.abs(across - 0.45) < 0.2 ? 0.45 : 0;
                double r = (base >>> 16 & 0xFF) / 255.0 * shade;
                double g = (base >>> 8 & 0xFF) / 255.0 * shade;
                double b = (base & 0xFF) / 255.0 * shade;
                r += (1 - r) * shine;
                g += (1 - g) * shine;
                b += (1 - b) * shine;
                if (Math.abs(across) > 0.8) { // a darker rim, so it reads on white snow and on a white shelf
                    r *= 0.72;
                    g *= 0.72;
                    b *= 0.72;
                }
                px[y * SIZE + x] = 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
            }
        }
        if (keepsake) {
            bow(px);
            sparkle(px, 26, 5);
        }
        return px;
    }

    /** The bow's knot, a little under the hook on the stick (pixels). */
    static final int BOW_X = (int) STICK_X;
    static final int BOW_Y = 18;

    /** A gold bow tied on the stick: two loops out to the sides, the knot, and two ribbon ends hanging down. */
    private static void bow(int[] px) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x + 0.5 - (BOW_X + 0.5);
                double dy = y + 0.5 - (BOW_Y + 0.5);
                boolean knot = Math.abs(dx) <= 1.5 && Math.abs(dy) <= 1.5;
                double out = Math.abs(dx);
                boolean loop = out > 1 && out <= 6 && Math.abs(dy) <= out * 0.62 + 0.3;
                boolean loopEdge = loop && (out > 5.2 || Math.abs(dy) > out * 0.62 - 0.7);
                boolean tail = dy > 1.5 && dy <= 6.5 && Math.abs(Math.abs(dx) - (1 + (dy - 1.5) * 0.45)) <= 0.7;
                if (knot || loop || tail) {
                    int c = knot ? GOLD_DARK : loopEdge ? GOLD_DARK : GOLD;
                    px[y * SIZE + x] = 0xFF000000 | c;
                }
            }
        }
    }

    /** A small four-pointed sparkle at (cx, cy): white in the middle, gold arms. */
    private static void sparkle(int[] px, int cx, int cy) {
        for (int d = -3; d <= 3; d++) {
            set(px, cx + d, cy, d == 0 ? 0xFFFFFF : GOLD);
            set(px, cx, cy + d, d == 0 ? 0xFFFFFF : GOLD);
        }
        for (int[] o : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            set(px, cx + o[0], cy + o[1], 0xFFF2B0);
        }
    }

    private static void set(int[] px, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            px[y * SIZE + x] = 0xFF000000 | rgb;
        }
    }

    private static int channel(double c) {
        return (int) Math.round(Math.max(0, Math.min(1, c)) * 255);
    }

    // ---- the pack's files --------------------------------------------------------------------------------------------

    /** {@code hcm:<name>}: what an item's {@code item_model} says it is. */
    public static String modelId(String name) {
        return ClubModels.NS + ":" + name;
    }

    /** Where a cane's picture lives: {@code assets/hcm/textures/item/candy/<name>.png}. */
    public static String texturePath(String name) {
        return "assets/" + ClubModels.NS + "/textures/item/candy/" + name + ".png";
    }

    /** The cane names whose picture a drop-in source repaints (a PNG at the cane's {@link #texturePath}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches() && NAMES.contains(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    private static volatile Map<String, byte[]> pictures;

    /** Both canes' PNGs by name, painted once. */
    static Map<String, byte[]> pictures() {
        Map<String, byte[]> p = pictures;
        if (p == null) {
            Map<String, byte[]> made = new LinkedHashMap<>();
            for (String name : NAMES) {
                made.put(name, CardArt.png(paint(name)));
            }
            p = Collections.unmodifiableMap(made);
            pictures = p;
        }
        return p;
    }

    /**
     * HCM's candy cane files by path: for each an item definition, its model and its picture, but none of the three for
     * a name in {@code owners} (the owner's drop-in has it) and no picture for one in {@code repainted}.
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> cane : pictures().entrySet()) {
            String name = cane.getKey();
            if (owners != null && owners.contains(name)) {
                continue;
            }
            out.put(ClubModels.itemPath(name), ("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS
                    + ":item/placeholder/" + name + "\"}}\n").getBytes(StandardCharsets.UTF_8));
            out.put(ClubModels.placeholderModelPath(name), ("{\"parent\":\"minecraft:item/handheld\",\"textures\":"
                    + "{\"layer0\":\"" + ClubModels.NS + ":item/candy/" + name + "\"}}\n")
                    .getBytes(StandardCharsets.UTF_8));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), cane.getValue());
            }
        }
        return out;
    }
}
