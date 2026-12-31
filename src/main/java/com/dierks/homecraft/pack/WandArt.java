package com.dierks.homecraft.pack;

import com.dierks.homecraft.wand.Spell;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.dierks.homecraft.pack.Paint.circle;
import static com.dierks.homecraft.pack.Paint.ellipse;
import static com.dierks.homecraft.pack.Paint.line;
import static com.dierks.homecraft.pack.Paint.poly;
import static com.dierks.homecraft.pack.Paint.rect;
import static com.dierks.homecraft.pack.Paint.round;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The Magic Wand's pictures, painted here in code like the Kitchen's foods ({@link FoodArt}): the wand itself (a pink
 * stick with a gold star at its tip, sparkles about it), the wand as it looks with each spell chosen (its star in the
 * spell's colour and the spell's own little picture beside it), each spell's picture for the spell wheel and the Spell
 * School, each spell's mystery silhouette (what the School shows before a spell is next), the gold and grey stars of the
 * School's progress bar, the School's book, and three butterflies. Each a flat 32 x 32 item icon on a clear background
 * with a darker rim. Lilah is four and can't read: the picture is the spell.
 *
 * <p><b>In the pack</b>, the same way as the foods: for each an item definition {@code assets/hcm/items/<name>.json}
 * ({@code hcm:<name>}), its model under {@code models/item/placeholder/} (the wands held like a tool,
 * {@code minecraft:item/handheld}; the rest {@code minecraft:item/generated}) and its picture at
 * {@code textures/item/wand/<name>.png}. The owner's drop-in can replace one (an item definition of that name) or only
 * repaint it (a PNG at the same path), and a PNG in the jar at {@code /art/wand/<name>.png} takes the place of the
 * painted one, as the owner's food pictures do ({@link FoodArt#bundled}).
 *
 * <p>Who sees the art is {@link PackModels#drawsFor}; the model goes on a wand only for a holder who draws it
 * ({@code wand.WandItem}). Pure: no server.
 */
public final class WandArt {

    /** Each picture is this many pixels square. */
    public static final int SIZE = Paint.N;

    /** The wand item's own picture ({@code hcm:magic_wand}): what its recipe shows, and a wand with no spell. */
    public static final String WAND = "magic_wand";
    /** The Spell School's progress bar: a gold star (done) and a grey one (to do). */
    public static final String STAR_ON = "wand_star_on";
    public static final String STAR_OFF = "wand_star_off";
    /** The Spell School's own picture: a book with a star on its cover. */
    public static final String SCHOOL = "wand_school";
    /** The butterflies the Butterflies spell sets flying. */
    public static final List<String> BUTTERFLIES = List.of("wand_butterfly_pink", "wand_butterfly_blue",
            "wand_butterfly_yellow");

    /** {@code assets/hcm/textures/item/wand/<name>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/item/wand/([a-z0-9_]+)\\.png$");

    // ---- the colours -------------------------------------------------------------------------------------------------
    static final int GOLD = 0xFFD23B;
    static final int GOLD_LIGHT = 0xFFF2A8;
    static final int STICK = 0xF48FB1;
    static final int STICK_DARK = 0xC2477A;
    static final int WHITE = 0xFFFFFF;
    static final int LEAF = 0x43A047;
    static final int LEAF_LIGHT = 0x7ED957;
    static final int SHADOW = 0x3A2F5B;
    static final int SHADOW_RIM = 0x211838;
    static final int SHADOW_MARK = 0xC9B8FF;
    static final int[] BOW = {0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x1E88E5, 0x8E24AA};

    /** A picture: its body (rimmed afterwards), then anything that goes on top with no rim (a sparkle, a highlight). */
    private record Picture(Consumer<Paint> body, Consumer<Paint> glitter) {
    }

    private static final Map<String, Picture> PAINTERS = new LinkedHashMap<>();
    /** The names held like a tool. */
    private static final Set<String> HANDHELD = new TreeSet<>();

    static {
        put(WAND, p -> wand(p, GOLD), WandArt::wandGlitter);
        HANDHELD.add(WAND);
        // each spell's own picture first: the wands and the silhouettes are made from them
        put(Spell.SPARKLE.picture(), WandArt::sparkle, WandArt::sparkleGlitter);
        put(Spell.BUBBLES.picture(), WandArt::bubbles, WandArt::bubblesGlitter);
        put(Spell.BLOOM.picture(), WandArt::bloom, null);
        put(Spell.BUTTERFLIES.picture(), p -> butterfly(p, 0xB37BFF, 0xFF8AD8), null);
        put(Spell.FIREWORKS.picture(), WandArt::fireworks, null);
        put(Spell.RAINBOW_SHEEP.picture(), WandArt::sheep, null);
        put(Spell.FLOAT.picture(), WandArt::feather, WandArt::featherGlitter);
        put(Spell.HAPPY_HOP.picture(), WandArt::bunny, null);
        put(Spell.GROW.picture(), WandArt::sprout, WandArt::sproutGlitter);
        put(Spell.SNOW.picture(), WandArt::snowflake, null);
        put(Spell.RAINBOW.picture(), WandArt::rainbow, null);
        put(Spell.TINY.picture(), WandArt::tiny, null);
        put(Spell.GIANT.picture(), WandArt::giant, null);
        put(Spell.DANCE.picture(), WandArt::dance, WandArt::danceGlitter);
        for (Spell s : Spell.values()) {
            if (!PAINTERS.containsKey(s.picture())) {
                throw new IllegalStateException("no picture for the spell " + s.id());
            }
            put(s.wandPicture(), p -> wandWith(p, s), WandArt::wandGlitter);
            HANDHELD.add(s.wandPicture());
            put(s.shadow(), p -> shadow(p, s.picture()), WandArt::questionMark);
        }
        put(STAR_ON, p -> barStar(p, GOLD, GOLD_LIGHT), null);
        put(STAR_OFF, p -> barStar(p, 0x7C7C90, 0x9A9AAE), null);
        put(SCHOOL, WandArt::school, null);
        put(BUTTERFLIES.get(0), p -> butterfly(p, 0xFF7FBF, 0xFFD1E8), null);
        put(BUTTERFLIES.get(1), p -> butterfly(p, 0x5BB8FF, 0xC9ECFF), null);
        put(BUTTERFLIES.get(2), p -> butterfly(p, 0xFFD23B, 0xFFF3B0), null);
    }

    private static void put(String name, Consumer<Paint> body, Consumer<Paint> glitter) {
        PAINTERS.put(name, new Picture(body, glitter));
    }

    private WandArt() {
    }

    // ---- names ---------------------------------------------------------------------------------------------------

    /** Every picture's name: the wand, each spell's wand, picture and silhouette, the stars, the book, the butterflies. */
    public static List<String> names() {
        return List.copyOf(PAINTERS.keySet());
    }

    /** Whether the pack draws {@code name} ({@code hcm:<name>}). */
    public static boolean draws(String name) {
        return name != null && PAINTERS.containsKey(name);
    }

    /** {@code hcm:<name>}: what an item's {@code item_model} says it is. */
    public static String modelId(String name) {
        return ClubModels.NS + ":" + name;
    }

    /** Where a picture lives: {@code assets/hcm/textures/item/wand/<name>.png}. */
    public static String texturePath(String name) {
        return "assets/" + ClubModels.NS + "/textures/item/wand/" + name + ".png";
    }

    /** The names whose picture a drop-in source repaints (a PNG at the picture's {@link #texturePath}). */
    public static Set<String> repaintedBy(Collection<String> paths) {
        Set<String> out = new TreeSet<>();
        for (String p : paths) {
            Matcher m = TEXTURE.matcher(p.replace('\\', '/'));
            if (m.matches() && PAINTERS.containsKey(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    /** The picture of {@code name}, {@link #SIZE} square, as ARGB pixels row by row (each clear or solid). */
    public static int[] paint(String name) {
        Picture picture = PAINTERS.get(name);
        if (picture == null) {
            throw new IllegalArgumentException("no picture for " + name);
        }
        Paint p = new Paint();
        picture.body().accept(p);
        p.outline();
        if (picture.glitter() != null) {
            picture.glitter().accept(p);
        }
        return p.px;
    }

    private static volatile Map<String, byte[]> pictures;

    /** Where the jar keeps the owner's own pictures, one PNG per name ({@code /art/wand/<name>.png}). */
    static final String BUNDLED = "/art/wand/";

    /** Every PNG by name, made once: the owner's own from the jar where there is one, else the one painted here. */
    static Map<String, byte[]> pictures() {
        Map<String, byte[]> p = pictures;
        if (p == null) {
            Map<String, byte[]> made = new LinkedHashMap<>();
            for (String name : PAINTERS.keySet()) {
                byte[] own = bundled(name);
                made.put(name, own != null ? own : CardArt.png(paint(name)));
            }
            p = Collections.unmodifiableMap(made);
            pictures = p;
        }
        return p;
    }

    /** The owner's picture of {@code name} as the jar holds it, or {@code null} (none, or not a PNG). */
    static byte[] bundled(String name) {
        try (java.io.InputStream in = WandArt.class.getResourceAsStream(BUNDLED + name + ".png")) {
            if (in == null) {
                return null;
            }
            byte[] b = in.readAllBytes();
            return FoodArt.isPng(b) ? b : null;
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * HCM's wand files by path: for each an item definition, its model and its picture, but none of the three for a name
     * in {@code owners} (the owner's drop-in has it) and no picture for one in {@code repainted}.
     */
    public static Map<String, byte[]> files(Set<String> owners, Set<String> repainted) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> pic : pictures().entrySet()) {
            String name = pic.getKey();
            if (owners != null && owners.contains(name)) {
                continue;
            }
            out.put(ClubModels.itemPath(name), ("{\"model\":{\"type\":\"minecraft:model\",\"model\":\"" + ClubModels.NS
                    + ":item/placeholder/" + name + "\"}}\n").getBytes(StandardCharsets.UTF_8));
            String parent = HANDHELD.contains(name) ? "minecraft:item/handheld" : "minecraft:item/generated";
            out.put(ClubModels.placeholderModelPath(name), ("{\"parent\":\"" + parent + "\",\"textures\":"
                    + "{\"layer0\":\"" + ClubModels.NS + ":item/wand/" + name + "\"}}\n")
                    .getBytes(StandardCharsets.UTF_8));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), pic.getValue());
            }
        }
        return out;
    }

    // ---- shapes ------------------------------------------------------------------------------------------------------

    /** A star of {@code points} points about (cx, cy): its tips {@code outer} away, its dents {@code inner}. */
    static Paint.Shape star(double cx, double cy, double outer, double inner, int points, double turn) {
        double[] xy = new double[points * 4];
        for (int i = 0; i < points * 2; i++) {
            double r = i % 2 == 0 ? outer : inner;
            double a = turn + Math.PI * i / points;
            xy[2 * i] = cx + r * Math.sin(a);
            xy[2 * i + 1] = cy - r * Math.cos(a);
        }
        return poly(xy);
    }

    /** A heart about (cx, cy), {@code r} to each side. */
    static Paint.Shape heart(double cx, double cy, double r) {
        return circle(cx - r / 2, cy - r / 3, r / 1.8).or(circle(cx + r / 2, cy - r / 3, r / 1.8))
                .or(poly(cx - r, cy - r / 6.0, cx + r, cy - r / 6.0, cx, cy + r));
    }

    /** A little plus-shaped twinkle (after the rim, so it stays bright). */
    private static void twinkle(Paint p, int cx, int cy, int arm, int rgb) {
        for (int d = -arm; d <= arm; d++) {
            p.dot(cx + d, cy, d == 0 ? WHITE : rgb);
            p.dot(cx, cy + d, d == 0 ? WHITE : rgb);
        }
    }

    // ---- the wand ----------------------------------------------------------------------------------------------------

    /** The wand: a pink stick from the bottom left, white bands on it, a star of {@code colour} at its tip. */
    private static void wand(Paint p, int colour) {
        stick(p, 4, 28, 17, 15);
        Paint.Shape tip = star(21.5, 10.5, 9.8, 4.4, 5, 0);
        p.fill(tip, colour);
        p.fill(star(21.5, 10.8, 5.6, 2.6, 5, 0), shade(colour, 1.45));
        p.fill(circle(19.6, 8.6, 1.3), WHITE);
    }

    private static void stick(Paint p, double x0, double y0, double x1, double y1) {
        p.fill(line(x0, y0, x1, y1, 3.4), STICK);
        double dx = (x1 - x0) / 13.0;
        double dy = (y1 - y0) / 13.0;
        p.fill(line(x0, y0, x0 + dx * 2.2, y0 + dy * 2.2, 3.6), STICK_DARK); // the grip
        for (double t : new double[]{5, 8.5}) {
            p.over(line(x0 + dx * t - 0.9, y0 + dy * t - 0.9, x0 + dx * t + 0.9, y0 + dy * t + 0.9, 1.5), WHITE);
        }
    }

    private static void wandGlitter(Paint p) {
        twinkle(p, 7, 9, 2, GOLD_LIGHT);
        twinkle(p, 28, 24, 1, GOLD_LIGHT);
        twinkle(p, 11, 17, 1, WHITE);
    }

    /**
     * The wand with a spell chosen: the same stick, a smaller star of the spell's colour at its tip, and the spell's
     * own picture at half size in the corner beside it, so the hotbar shows which spell is on without a word.
     */
    private static void wandWith(Paint p, Spell s) {
        stick(p, 3, 29, 13, 19);
        Paint.Shape tip = star(15.5, 15.5, 7.6, 3.4, 5, 0);
        p.fill(tip, s.rgb());
        p.fill(star(15.5, 15.7, 4.2, 2.0, 5, 0), shade(s.rgb(), 1.45));
        p.stamp(paint(s.picture()), 16, 0);
    }

    // ---- the spells --------------------------------------------------------------------------------------------------

    private static void sparkle(Paint p) {
        p.fill(star(14, 17, 12.5, 3.6, 4, 0), GOLD);
        p.fill(star(14, 17, 7, 2.2, 4, 0), GOLD_LIGHT);
        p.fill(star(25.5, 7.5, 5.5, 1.7, 4, 0), GOLD);
        p.fill(star(25, 26, 4.2, 1.4, 4, 0), 0xFFE680);
    }

    private static void sparkleGlitter(Paint p) {
        p.dot(14, 17, WHITE);
        p.dot(13, 17, WHITE);
        p.dot(14, 16, WHITE);
        p.dot(25, 7, WHITE);
        twinkle(p, 5, 6, 1, GOLD_LIGHT);
    }

    private static void bubble(Paint p, double cx, double cy, double r) {
        p.fill(circle(cx, cy, r), 0x8FD8FF);
        p.fill(circle(cx, cy, r - 1.3), 0xD4F3FF);
        p.fill(circle(cx + r * 0.2, cy + r * 0.25, r * 0.55), 0xEAFAFF);
    }

    private static void bubbles(Paint p) {
        bubble(p, 12, 19, 9);
        bubble(p, 24, 9, 6);
        bubble(p, 25, 25, 4);
    }

    private static void bubblesGlitter(Paint p) {
        for (int[] s : new int[][]{{8, 14}, {9, 13}, {10, 13}, {8, 15}, {21, 6}, {22, 5}, {23, 23}}) {
            p.dot(s[0], s[1], WHITE);
        }
    }

    private static void bloom(Paint p) {
        p.fill(line(16, 17, 16, 30, 2.2), LEAF); // the stem
        p.fill(ellipse(11.5, 25, 4.2, 2.2), LEAF_LIGHT);
        p.fill(ellipse(20.5, 23, 4.2, 2.2), LEAF_LIGHT);
        for (int i = 0; i < 5; i++) {
            double a = 2 * Math.PI * i / 5;
            double x = 16 + 6.2 * Math.sin(a);
            double y = 11.5 - 6.2 * Math.cos(a);
            p.fill(circle(x, y, 4.6), 0xFF7FBF);
            p.fill(circle(x, y, 2.4), 0xFFB8DC);
        }
        p.fill(circle(16, 11.5, 3.6), 0xFFD23B);
        p.fill(circle(15.2, 10.7, 1.3), 0xFFF2A8);
    }

    private static void butterfly(Paint p, int wing, int spot) {
        p.fill(ellipse(9, 12, 7, 6.5), wing); // the upper wings
        p.fill(ellipse(23, 12, 7, 6.5), wing);
        p.fill(ellipse(10.5, 21.5, 5.2, 5), shade(wing, 0.86)); // the lower wings
        p.fill(ellipse(21.5, 21.5, 5.2, 5), shade(wing, 0.86));
        p.fill(circle(8.5, 11.5, 3), spot);
        p.fill(circle(23.5, 11.5, 3), spot);
        p.fill(circle(10.5, 22, 1.8), spot);
        p.fill(circle(21.5, 22, 1.8), spot);
        p.fill(line(16, 8.5, 16, 25, 2.6), 0x4A3560); // the body
        p.fill(line(15.5, 8, 12.5, 3.5, 1.1), 0x4A3560); // the feelers
        p.fill(line(16.5, 8, 19.5, 3.5, 1.1), 0x4A3560);
    }

    private static void fireworks(Paint p) {
        int[] colours = {0xFF5A4F, 0xFFD23B, 0x5BB8FF, 0x7ED957, 0xFF7FBF, 0xFFA53B, 0xB37BFF, 0x4FE0D0};
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8 + 0.2;
            double sx = Math.sin(a);
            double sy = -Math.cos(a);
            p.fill(line(16 + sx * 4.5, 15 + sy * 4.5, 16 + sx * 11, 15 + sy * 11, 2.0), colours[i]);
            p.fill(circle(16 + sx * 12.5, 15 + sy * 12.5, 1.7), shade(colours[i], 1.35));
        }
        p.fill(circle(16, 15, 3.1), GOLD_LIGHT);
        p.fill(circle(16, 15, 1.6), WHITE);
        p.fill(line(16, 31, 16, 27, 1.4), 0xD9C27A); // the rocket's trail
    }

    private static void sheep(Paint p) {
        p.fill(rect(9, 21, 12, 28), 0x4A4A55); // legs
        p.fill(rect(18, 21, 21, 28), 0x4A4A55);
        Paint.Shape wool = circle(8.5, 15, 5).or(circle(13, 11.5, 5.2)).or(circle(18.5, 11.5, 5.2))
                .or(circle(22, 15.5, 5)).or(circle(18, 19, 5)).or(circle(12.5, 19.5, 5)).or(rect(8, 12, 22, 20));
        double band = 21.0 / BOW.length;
        for (int i = 0; i < BOW.length; i++) {
            p.fill(wool.and(rect(3 + i * band, 0, 3 + (i + 1) * band + 0.5, 32)), BOW[i]);
        }
        p.fill(ellipse(26, 13.5, 4, 4.6), 0x4A4A55); // the face
        p.fill(ellipse(23.5, 9.8, 1.6, 2.2), 0x4A4A55); // an ear
        p.fill(circle(27.2, 12.6, 1.1), WHITE);
    }

    private static void feather(Paint p) {
        Paint.Shape blade = circle(24.3, 22.4, 16.5).and(circle(7.7, 9.6, 16.5)).and(line(8, 26, 24, 6, 30));
        p.fill(blade, 0xF4FBFF);
        p.fill(blade.and(circle(26.5, 24.5, 16.5)), 0xCFE8F7); // the far half, in shade
        p.fill(line(5.5, 29.5, 23.5, 6.5, 1.3), 0x8FB4CC); // the quill
        for (double t : new double[]{0.3, 0.5, 0.7}) {
            double x = 8 + 16 * t;
            double y = 26 - 20 * t;
            p.over(line(x, y, x - 4.2, y - 1.6, 0.9), 0xB7D6E8);
            p.over(line(x, y, x + 1.8, y + 4.2, 0.9), 0xB7D6E8);
        }
    }

    private static void featherGlitter(Paint p) {
        // two little arrows up: it floats
        for (int[] a : new int[][]{{5, 9}, {27, 20}}) {
            p.dot(a[0], a[1] - 2, 0x8FD8FF);
            p.dot(a[0] - 1, a[1] - 1, 0x8FD8FF);
            p.dot(a[0] + 1, a[1] - 1, 0x8FD8FF);
            p.dot(a[0], a[1] - 1, 0x8FD8FF);
            p.dot(a[0], a[1], 0x8FD8FF);
            p.dot(a[0], a[1] + 1, 0x8FD8FF);
        }
    }

    private static void bunny(Paint p) {
        int fur = 0xFFF6EA;
        p.fill(ellipse(11.5, 9, 3.3, 8), fur); // the ears
        p.fill(ellipse(20.5, 9, 3.3, 8), fur);
        p.fill(ellipse(11.5, 9.5, 1.5, 5.5), 0xFFB3C9);
        p.fill(ellipse(20.5, 9.5, 1.5, 5.5), 0xFFB3C9);
        p.fill(ellipse(16, 21, 9.5, 8.5), fur); // the face
        p.fill(circle(10.5, 23, 1.9), 0xFFC9D8); // cheeks
        p.fill(circle(21.5, 23, 1.9), 0xFFC9D8);
        p.fill(circle(12.6, 19.3, 1.4), 0x3A2A2A); // eyes
        p.fill(circle(19.4, 19.3, 1.4), 0x3A2A2A);
        p.fill(poly(14.6, 21.6, 17.4, 21.6, 16, 23.4), 0xFF6F91); // the nose
        p.fill(heart(27, 7, 3.6), 0xFF4F7B);
    }

    private static void sprout(Paint p) {
        p.fill(ellipse(16, 27, 12, 4), 0x8D5A2B); // the soil
        p.fill(ellipse(13, 26, 5, 1.6), 0xA9713A);
        p.fill(line(16, 26, 16, 12, 2.4), LEAF);
        Paint.Shape left = circle(9.5, 16.5, 7).and(circle(11.5, 9.5, 7));
        Paint.Shape right = circle(22.5, 13.5, 7).and(circle(20.5, 6.5, 7));
        p.fill(left, LEAF_LIGHT);
        p.fill(right, LEAF_LIGHT);
        p.fill(line(15.5, 15, 8, 11, 0.9).and(left), LEAF);
        p.fill(line(16.5, 12, 24, 8, 0.9).and(right), LEAF);
    }

    private static void sproutGlitter(Paint p) {
        twinkle(p, 5, 6, 1, GOLD);
        twinkle(p, 27, 18, 1, GOLD);
    }

    private static void snowflake(Paint p) {
        int ice = 0xE3F4FF;
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * i / 3;
            double sx = Math.sin(a);
            double sy = -Math.cos(a);
            p.fill(line(16 - sx * 13, 16 - sy * 13, 16 + sx * 13, 16 + sy * 13, 3.0), ice);
            for (int side = -1; side <= 1; side += 2) {
                double bx = 16 + side * sx * 8.5;
                double by = 16 + side * sy * 8.5;
                for (int twig = -1; twig <= 1; twig += 2) {
                    double b = a + twig * Math.PI / 3.4;
                    p.fill(line(bx, by, bx + side * Math.sin(b) * 4.2, by - side * Math.cos(b) * 4.2, 2.2), ice);
                }
            }
        }
        p.fill(circle(16, 16, 3.0), 0xBFE3FA);
    }

    private static void rainbow(Paint p) {
        double r = 14.5;
        for (int colour : BOW) {
            p.fill(circle(16, 24, r).minus(circle(16, 24, r - 1.9)).and(Paint.above(24)), colour);
            r -= 1.7;
        }
        for (double[] c : new double[][]{{4.5, 24.5, 3.6}, {8.5, 25.5, 3.2}, {6.5, 22, 2.8}, {27.5, 24.5, 3.6},
                {23.5, 25.5, 3.2}, {25.5, 22, 2.8}}) {
            p.fill(circle(c[0], c[1], c[2]), WHITE);
        }
    }

    private static void mushroom(Paint p, double cx, double base, double w, double h, int cap) {
        double stemW = w * 0.38;
        p.fill(round(cx - stemW, base - h * 0.55, cx + stemW, base, stemW * 0.6), 0xFFF3DC);
        Paint.Shape top = ellipse(cx, base - h * 0.5, w, h * 0.5).and(Paint.above(base - h * 0.45));
        p.fill(top, cap);
        p.fill(circle(cx - w * 0.45, base - h * 0.68, w * 0.17).and(top), WHITE);
        p.fill(circle(cx + w * 0.35, base - h * 0.78, w * 0.2).and(top), WHITE);
        p.fill(circle(cx + w * 0.62, base - h * 0.58, w * 0.11).and(top), WHITE);
    }

    private static void tiny(Paint p) {
        mushroom(p, 16, 28, 5.5, 10, 0x5B8DEF);
        int arrow = 0x8FB7FF;
        p.fill(poly(12.5, 9, 19.5, 9, 16, 15), arrow); // three arrows pointing in at it
        p.fill(rect(14.8, 3, 17.2, 9.5), arrow);
        p.fill(poly(5.5, 18, 5.5, 25, 10.5, 21.5), arrow);
        p.fill(rect(1, 20.3, 6, 22.7), arrow);
        p.fill(poly(26.5, 18, 26.5, 25, 21.5, 21.5), arrow);
        p.fill(rect(26, 20.3, 31, 22.7), arrow);
    }

    private static void giant(Paint p) {
        mushroom(p, 16, 30, 14.5, 28, 0xE0453A);
    }

    /** A baby chick on one leg, wings out and one foot kicked up, and a note to each side of it. */
    private static void dance(Paint p) {
        int down = 0xFFDD4A;
        int beak = 0xFF9430;
        p.fill(line(14.5, 25, 13, 30, 1.9), beak); // the leg it stands on
        p.fill(line(11, 30, 15.5, 30, 1.7), beak);
        p.fill(line(20, 24, 25.5, 25.5, 1.9), beak); // the leg it kicks
        p.fill(line(25.5, 23.2, 26, 27, 1.7), beak);
        p.fill(ellipse(7.6, 17.4, 4.6, 2.3), shade(down, 0.84)); // the wings, out
        p.fill(ellipse(25.2, 14.8, 4.6, 2.3), shade(down, 0.84));
        p.fill(ellipse(16.5, 19, 8, 7), down); // the body
        p.fill(ellipse(17, 21, 5, 4), 0xFFEFA0);
        p.fill(circle(15, 9.6, 6.2), down); // the head, on one side
        p.fill(line(14.6, 4, 13.2, 1.6, 1.5), down); // a tuft
        p.fill(poly(10.6, 9.6, 10.6, 13, 6.8, 11.4), beak);
        p.fill(rect(11, 7, 13, 10), 0x3A2A2A); // big eyes
        p.fill(rect(16, 7, 18, 10), 0x3A2A2A);
        p.fill(rect(17, 11, 19, 13), 0xFFB08A); // a cheek
        int note = 0x2FC9BC;
        p.fill(circle(25, 8.6, 2.1), note); // a note to its right
        p.fill(line(26.6, 8.6, 26.6, 1.8, 1.5), note);
        p.fill(line(26.6, 2.2, 30, 4.2, 1.7), note);
        p.fill(circle(3.6, 27, 2.1), 0xFF6FA8); // and one to its left
        p.fill(line(5.2, 27, 5.2, 20.6, 1.5), 0xFF6FA8);
        p.fill(line(5.2, 21, 8.2, 22.6, 1.7), 0xFF6FA8);
    }

    private static void danceGlitter(Paint p) {
        p.dot(11, 7, WHITE); // a glint in each eye
        p.dot(16, 7, WHITE);
    }

    // ---- the Spell School's own ----------------------------------------------------------------------------------

    private static void barStar(Paint p, int colour, int light) {
        p.fill(star(16, 17, 14, 6.2, 5, 0), colour);
        p.fill(star(16, 17.3, 8, 3.6, 5, 0), light);
    }

    private static void school(Paint p) {
        p.fill(round(6, 4, 27, 29, 2.5), 0x7E57C2); // the cover
        p.fill(rect(6, 4, 10, 29), 0x5E3DA0); // its spine
        p.fill(rect(10, 26, 26.5, 28), 0xF4EEDC); // the pages
        p.fill(star(18, 14.5, 7, 3.1, 5, 0), GOLD);
        p.fill(star(18, 14.7, 3.6, 1.7, 5, 0), GOLD_LIGHT);
    }

    /** A spell's picture as a dark shape with a lighter middle: something is there, and it isn't known yet. */
    private static void shadow(Paint p, String picture) {
        int[] src = paint(picture);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (src[y * SIZE + x] >>> 24 == 255) {
                    p.dot(x, y, SHADOW);
                }
            }
        }
    }

    /** The mark on a silhouette: a pale question mark in its middle. */
    private static void questionMark(Paint p) {
        // a dark rim first, so the mark reads on any shape (and where the shape has a gap)
        int[][] mark = {{14, 10}, {15, 9}, {16, 9}, {17, 9}, {18, 10}, {19, 11}, {19, 12}, {18, 13}, {17, 14},
                {16, 15}, {16, 16}, {16, 17}, {16, 20}, {16, 21}, {13, 11}, {15, 10}, {16, 10}, {17, 10}, {18, 11},
                {18, 12}, {17, 13}, {15, 15}, {15, 16}, {15, 17}, {15, 20}, {15, 21}, {14, 11}};
        for (int[] m : mark) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    p.dot(m[0] + dx, m[1] + dy, SHADOW_RIM);
                }
            }
        }
        for (int[] m : mark) {
            p.dot(m[0], m[1], SHADOW_MARK);
        }
    }
}
