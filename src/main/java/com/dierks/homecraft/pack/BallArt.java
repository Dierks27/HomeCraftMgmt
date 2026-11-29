package com.dierks.homecraft.pack;

import org.bukkit.Material;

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
 * 0.61.0: the Arcade Room's ball pit balls, painted here in code (the owner: "Is there any way we can recolor the balls
 * so we don't have to use apples in the ball pit? I ask because Lilah keeps asking if we can eat them."). Seven bright,
 * shiny plastic balls, red, yellow, blue, green, orange, pink and purple, each a flat 32 x 32 item icon: a round ball
 * lit from the top left, darker to its far side, a soft white shine and a small bright highlight, on a clear
 * background. The pit's displays are turned wholly to whoever looks, so a flat round picture is a ball from every side.
 *
 * <p><b>In the pack</b>, the same way as the cards ({@link CardArt}): for each colour an item definition
 * {@code assets/hcm/items/ball_<colour>.json}, its {@code minecraft:item/generated} model under
 * {@code models/item/placeholder/}, and the picture at {@code textures/item/balls/<colour>.png}. The owner's drop-in can
 * replace a ball (an item definition of that name: HCM leaves out all three files) or only repaint it (a PNG at the same
 * {@code textures/item/balls/} path: HCM leaves out its own picture).
 *
 * <p><b>Without the pack</b> (no CraftBridge, the pack declined or not loaded yet) a ball is a firework star tinted its
 * own colour ({@link #FALLBACK}): the one round vanilla item a client draws in any colour, and nothing anyone can take
 * for food. Pure: no server.
 */
public final class BallArt {

    /** Each picture is this many pixels square (the cards' size, so {@link CardArt#png} writes it). */
    public static final int SIZE = CardArt.SIZE;

    /** What a ball is for a player without the pack: a firework star in the ball's colour, never food. */
    public static final Material FALLBACK = Material.FIREWORK_STAR;

    /** {@code assets/hcm/textures/item/balls/<colour>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/item/balls/([a-z0-9_]+)\\.png$");

    /**
     * One ball colour.
     *
     * @param colour its name ({@code red})
     * @param rgb    its plastic's colour (0xRRGGBB): the picture's, and the firework star's tint without the pack
     */
    public record Ball(String colour, int rgb) {

        /** The model's name: {@code ball_<colour>}. */
        public String modelName() {
            return "ball_" + colour;
        }

        /** {@code hcm:ball_<colour>}: what the pit's props say they are. */
        public String modelId() {
            return ClubModels.NS + ":" + modelName();
        }
    }

    /** The seven colours of a ball pit, in the order the pit mixes them. */
    public static final List<Ball> BALLS = List.of(
            new Ball("red", 0xE8302F),
            new Ball("yellow", 0xFFD21F),
            new Ball("blue", 0x2E7BE6),
            new Ball("green", 0x3DBA3F),
            new Ball("orange", 0xFF8A1A),
            new Ball("pink", 0xFF6FB5),
            new Ball("purple", 0x8E4FD6));

    // ---- the picture's geometry: a circle in the 32 x 32 square ---------------------------------------------------
    /** The ball's middle and radius, in pixels: 29 across, a clear pixel or more all round. */
    static final double CENTRE = SIZE / 2.0;
    static final double RADIUS = 14.3;
    /** The light: from the top left and in front (x right, y down, z towards the viewer). */
    private static final double[] LIGHT = unit(-0.5, -0.62, 0.6);
    /** The small bright highlight, in pixels: its middle (on a pixel corner, so it comes out even) and half its size. */
    private static final double SPOT_X = 11;
    private static final double SPOT_Y = 10;
    private static final double SPOT_W = 2.6;
    private static final double SPOT_H = 2.1;

    private BallArt() {
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /**
     * A ball of colour {@code rgb} (0xRRGGBB), {@link #SIZE} square, as ARGB pixels row by row: every pixel is either
     * clear or solid (a crisp edge, like a vanilla item's), so nothing blurs into a halo round it.
     */
    public static int[] paint(int rgb) {
        int[] px = new int[SIZE * SIZE];
        double r0 = (rgb >>> 16 & 0xFF) / 255.0;
        double g0 = (rgb >>> 8 & 0xFF) / 255.0;
        double b0 = (rgb & 0xFF) / 255.0;
        double[] half = unit(LIGHT[0], LIGHT[1], LIGHT[2] + 1); // half-way between the light and the eye: the shine
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int in = 0;
                for (int sy = 0; sy < 4; sy++) { // four by four samples a pixel: a round edge, the same every time
                    for (int sx = 0; sx < 4; sx++) {
                        double u = (x + (sx + 0.5) / 4.0 - CENTRE) / RADIUS;
                        double v = (y + (sy + 0.5) / 4.0 - CENTRE) / RADIUS;
                        in += u * u + v * v <= 1 ? 1 : 0;
                    }
                }
                if (in < 8) {
                    continue; // clear: outside the ball
                }
                double u = (x + 0.5 - CENTRE) / RADIUS;
                double v = (y + 0.5 - CENTRE) / RADIUS;
                double d2 = Math.min(1, u * u + v * v);
                double nz = Math.sqrt(1 - d2);
                double diffuse = Math.max(0, u * LIGHT[0] + v * LIGHT[1] + nz * LIGHT[2]);
                // a soft light: never black on the far side (the room's light comes round it), brightest towards it
                double shade = 0.5 + 0.62 * diffuse;
                // a little light bounced back up off the other balls, on the lower right
                shade += 0.08 * Math.max(0, u * 0.5 + v * 0.7) * (1 - nz);
                double r = r0 * shade;
                double g = g0 * shade;
                double b = b0 * shade;
                // shiny plastic: a soft white sheen towards the light, and a small bright spot in it
                double sheen = Math.pow(Math.max(0, u * half[0] + v * half[1] + nz * half[2]), 24) * 0.55;
                double su = (x + 0.5 - SPOT_X) / SPOT_W;
                double sv = (y + 0.5 - SPOT_Y) / SPOT_H;
                double spot = su * su + sv * sv <= 1 ? 0.92 : 0;
                double white = Math.max(sheen, spot);
                r = r + (1 - r) * white;
                g = g + (1 - g) * white;
                b = b + (1 - b) * white;
                // a darker rim, so the ball reads against a ball of the same colour behind it
                if (d2 > 0.86) {
                    r *= 0.78;
                    g *= 0.78;
                    b *= 0.78;
                }
                px[y * SIZE + x] = 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
            }
        }
        return px;
    }

    private static int channel(double c) {
        return (int) Math.round(Math.max(0, Math.min(1, c)) * 255);
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / l, y / l, z / l};
    }

    // ---- the pack's files --------------------------------------------------------------------------------------------

    /** Every ball's model name: {@code ball_red} … {@code ball_purple}. */
    public static List<String> names() {
        List<String> out = new ArrayList<>(BALLS.size());
        for (Ball b : BALLS) {
            out.add(b.modelName());
        }
        return out;
    }

    /** The ball a prop's item is ({@code hcm:ball_red}, or just {@code ball_red}), or {@code null} for anything else. */
    public static Ball named(String what) {
        if (what == null) {
            return null;
        }
        String name = what.startsWith(ClubModels.NS + ":") ? what.substring(ClubModels.NS.length() + 1) : what;
        for (Ball b : BALLS) {
            if (b.modelName().equals(name)) {
                return b;
            }
        }
        return null;
    }

    /** Where a ball's picture lives: {@code assets/hcm/textures/item/balls/<colour>.png}. */
    public static String texturePath(String modelName) {
        return "assets/" + ClubModels.NS + "/textures/item/balls/" + modelName.substring("ball_".length()) + ".png";
    }

    /** The ball model names whose picture a drop-in source repaints (a PNG at the ball's {@link #texturePath}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> names = new TreeSet<>(names());
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches() && names.contains("ball_" + m.group(1))) {
                out.add("ball_" + m.group(1));
            }
        }
        return out;
    }

    private static volatile Map<String, byte[]> pictures;

    /** Every ball's PNG by model name, painted once. */
    static Map<String, byte[]> pictures() {
        Map<String, byte[]> p = pictures;
        if (p == null) {
            Map<String, byte[]> made = new LinkedHashMap<>();
            for (Ball b : BALLS) {
                made.put(b.modelName(), CardArt.png(paint(b.rgb())));
            }
            p = Collections.unmodifiableMap(made);
            pictures = p;
        }
        return p;
    }

    /**
     * HCM's ball files by path: for each ball an item definition, its model and its picture, but none of the three for
     * a name in {@code owners} (the owner's drop-in has that ball) and no picture for one in {@code repainted}.
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> ball : pictures().entrySet()) {
            String name = ball.getKey();
            if (owners != null && owners.contains(name)) {
                continue;
            }
            out.put(ClubModels.itemPath(name), ("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS
                    + ":item/placeholder/" + name + "\"}}\n").getBytes(StandardCharsets.UTF_8));
            out.put(ClubModels.placeholderModelPath(name), ("{\"parent\":\"minecraft:item/generated\",\"textures\":"
                    + "{\"layer0\":\"" + ClubModels.NS + ":item/balls/" + name.substring("ball_".length()) + "\"}}\n")
                    .getBytes(StandardCharsets.UTF_8));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), ball.getValue());
            }
        }
        return out;
    }
}
