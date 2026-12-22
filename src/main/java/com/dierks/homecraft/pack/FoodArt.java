package com.dierks.homecraft.pack;

import com.dierks.homecraft.food.FoodCatalog;
import com.dierks.homecraft.food.FoodTag;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
import static com.dierks.homecraft.pack.Paint.wave;

/**
 * 0.63, the Kitchen's pictures, painted here in code like the ball pit's balls ({@link BallArt}) and Santa's candy canes
 * ({@link CandyCaneArt}): every food, every ingredient, and the crops' six produce and six seed packets, each a flat 32
 * x 32 item icon on a clear background with a darker rim (so it reads on any background). Lilah is four and can't read:
 * the picture is what tells her it is a pizza slice, a burger or an ice cream cone.
 *
 * <p><b>In the pack</b>, the same way as the balls and canes: for each an item definition
 * {@code assets/hcm/items/<id>.json} ({@code hcm:<id>}), its model under {@code models/item/placeholder/}
 * ({@code minecraft:item/generated}) and its picture at {@code textures/item/food/<id>.png}. The owner's drop-in can
 * replace one (an item definition of that name) or only repaint it (a PNG at the same path).
 *
 * <p>Who sees the art is {@link PackModels#drawsFor}; the model goes on an item only for a holder who draws it
 * ({@code food.KitchenItems#withModel}). Pure: no server.
 */
public final class FoodArt {

    /** Each picture is this many pixels square. */
    public static final int SIZE = Paint.N;

    /** {@code assets/hcm/textures/item/food/<id>.png} anywhere in a source (a zip may have one extra folder). */
    private static final Pattern TEXTURE = Pattern.compile("(?:^|.*/)assets/" + ClubModels.NS
            + "/textures/item/food/([a-z0-9_]+)\\.png$");

    // ---- the colours -------------------------------------------------------------------------------------------------
    static final int CRUST = 0xE0A35A;
    static final int BREAD = 0xE8B86A;
    static final int TOASTED = 0xB8722E;
    static final int CHEESE = 0xFFD43B;
    static final int SAUCE = 0xD9302A;
    static final int MEAT = 0x7A4426;
    static final int LETTUCE = 0x62C23A;
    static final int LEAF = 0x3E9B2C;
    static final int TOMATO = 0xE8392E;
    static final int CHOCOLATE = 0x6B3A1E;
    static final int CREAM = 0xFFF8EC;
    static final int PINK = 0xFF8FB8;
    static final int STRAWBERRY = 0xE5233A;
    static final int GOLDEN = 0xE9A23B;
    static final int WHITE = 0xF6F3EC;
    static final int GLASS = 0xCFEFF7;
    static final int BOWL_BLUE = 0x4C86D9;
    static final int BOWL_RED = 0xD94C4C;
    static final int BOWL_WHITE = 0xEDEDED;
    static final int EGG_WHITE = 0xFFFDF5;
    static final int YOLK = 0xFFB300;
    static final int WAFFLE = 0xD99A4E;
    static final int PAPER = 0xEFE4C8;

    /** 0.64.0: the Cookbook item's picture ({@code hcm:cookbook}): an open book with a slice of pizza on its page. */
    public static final String COOKBOOK = "cookbook";
    /** 0.64.0: the fat arrow the Cookbook's pages point with ({@code hcm:cookbook_arrow}), a menu picture only. */
    public static final String ARROW = "cookbook_arrow";
    /**
     * The Cookbook's own buttons, menu pictures only: the page before and the page after ({@code hcm:cookbook_prev},
     * {@code hcm:cookbook_next}: a red arrow on a cream button), Back ({@code hcm:cookbook_back}: a blue arrow turning
     * round) and Close ({@code hcm:cookbook_close}). A viewer without the pack keeps the plain vanilla arrow and barrier.
     */
    public static final String PREV = "cookbook_prev";
    public static final String NEXT = "cookbook_next";
    public static final String BACK = "cookbook_back";
    public static final String CLOSE = "cookbook_close";

    private static final Map<String, Consumer<Paint>> PAINTERS = new LinkedHashMap<>();

    static {
        // ---- meals ----
        PAINTERS.put("pizza", FoodArt::pizza);
        PAINTERS.put("cheeseburger", FoodArt::cheeseburger);
        PAINTERS.put("taco", FoodArt::taco);
        PAINTERS.put("spaghetti", FoodArt::spaghetti);
        PAINTERS.put("sushi_roll", FoodArt::sushi);
        PAINTERS.put("fried_chicken", p -> drumstick(p, GOLDEN, 0xB96A1F, true));
        PAINTERS.put("chicken_noodle_soup", FoodArt::soup);
        PAINTERS.put("grilled_cheese", FoodArt::grilledCheese);
        PAINTERS.put("hot_dog", FoodArt::hotDog);
        PAINTERS.put("fries", FoodArt::fries);
        PAINTERS.put("mac_and_cheese", FoodArt::macAndCheese);
        PAINTERS.put("fried_rice", FoodArt::friedRice);
        // ---- breakfast ----
        PAINTERS.put("pancakes", FoodArt::pancakes);
        PAINTERS.put("waffles", FoodArt::waffles);
        PAINTERS.put("bacon_and_eggs", FoodArt::baconAndEggs);
        PAINTERS.put("cereal", FoodArt::cereal);
        PAINTERS.put("donut", FoodArt::donut);
        PAINTERS.put("toast_with_jam", p -> toast(p, true));
        PAINTERS.put("toast", p -> toast(p, false));
        // ---- treats ----
        PAINTERS.put("ice_cream_cone", p -> iceCream(p, CREAM, 0xF1DDB8, false));
        PAINTERS.put("strawberry_ice_cream", p -> iceCream(p, PINK, 0xE46A98, true));
        PAINTERS.put("glow_cupcake", FoodArt::cupcake);
        PAINTERS.put("brownie", FoodArt::brownie);
        PAINTERS.put("strawberry_shortcake", p -> cakeSlice(p, 0xF7D98B, CREAM, true));
        PAINTERS.put("popcorn", FoodArt::popcorn);
        PAINTERS.put("smores", FoodArt::smores);
        PAINTERS.put("carrot_cake", p -> cakeSlice(p, 0xC98A4B, CREAM, false));
        // ---- drinks ----
        PAINTERS.put("hot_chocolate", FoodArt::hotChocolate);
        PAINTERS.put("berry_lemonade", p -> glass(p, 0xFF7FAE, 0xFFE34D, false));
        PAINTERS.put("strawberry_smoothie", p -> glass(p, 0xF0446A, STRAWBERRY, true));
        PAINTERS.put("apple_juice", FoodArt::appleJuice);
        PAINTERS.put("chocolate_milk", FoodArt::chocolateMilk);
        PAINTERS.put("milkshake", FoodArt::milkshake);
        // ---- ingredients ----
        PAINTERS.put("dough", FoodArt::dough);
        PAINTERS.put("cheese", FoodArt::cheese);
        PAINTERS.put("noodles", FoodArt::noodles);
        PAINTERS.put("tomato_sauce", FoodArt::tomatoSauce);
        PAINTERS.put("bacon", FoodArt::bacon);
        PAINTERS.put("chocolate", FoodArt::chocolate);
        PAINTERS.put("cone", p -> cone(p, 0));
        PAINTERS.put("tortilla", FoodArt::tortilla);
        PAINTERS.put("jam", FoodArt::jam);
        PAINTERS.put("marshmallow", FoodArt::marshmallow);
        PAINTERS.put("toasted_marshmallow", FoodArt::toastedMarshmallow);
        PAINTERS.put("batter", FoodArt::batter);
        PAINTERS.put("raw_pizza", FoodArt::rawPizza);
        PAINTERS.put("breaded_chicken", p -> drumstick(p, 0xEADBB8, 0xC9B48A, false));
        PAINTERS.put("fried_egg", FoodArt::friedEgg);
        // ---- the crops' produce, and their seed packets ----
        PAINTERS.put("tomato", FoodArt::tomato);
        PAINTERS.put("lettuce", FoodArt::lettuce);
        PAINTERS.put("corn", FoodArt::corn);
        PAINTERS.put("rice", FoodArt::rice);
        PAINTERS.put("strawberry", FoodArt::strawberry);
        PAINTERS.put("chili_pepper", FoodArt::chili);
        for (String produce : FoodTag.PRODUCE) {
            PAINTERS.put(FoodTag.seedsOf(produce), p -> seeds(p, produce));
        }
        // ---- 0.64.0: the Cookbook you hold, and the arrow its pages point with ----
        PAINTERS.put(COOKBOOK, FoodArt::cookbook);
        PAINTERS.put(ARROW, FoodArt::arrow);
        // ---- the Cookbook's buttons ----
        PAINTERS.put(PREV, p -> turnButton(p, false));
        PAINTERS.put(NEXT, p -> turnButton(p, true));
        PAINTERS.put(BACK, FoodArt::backButton);
        PAINTERS.put(CLOSE, FoodArt::closeButton);
    }

    private FoodArt() {
    }

    // ---- names ---------------------------------------------------------------------------------------------------

    /**
     * Every picture's name: each dish of the catalog, each produce and each seed packet, (0.64.0) the Cookbook's two,
     * and the Cookbook's four buttons.
     */
    public static List<String> names() {
        return List.copyOf(PAINTERS.keySet());
    }

    /** Whether the pack draws {@code id} ({@code hcm:<id>}). */
    public static boolean draws(String id) {
        return id != null && PAINTERS.containsKey(id);
    }

    /** {@code hcm:<id>}: what an item's {@code item_model} says it is. */
    public static String modelId(String id) {
        return ClubModels.NS + ":" + id;
    }

    /** Where a picture lives: {@code assets/hcm/textures/item/food/<id>.png}. */
    public static String texturePath(String id) {
        return "assets/" + ClubModels.NS + "/textures/item/food/" + id + ".png";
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

    /** The picture of {@code id}, {@link #SIZE} square, as ARGB pixels row by row (each clear or solid). */
    public static int[] paint(String id) {
        Consumer<Paint> painter = PAINTERS.get(id);
        if (painter == null) {
            throw new IllegalArgumentException("no picture for " + id);
        }
        Paint p = new Paint();
        painter.accept(p);
        p.outline();
        return p.px;
    }

    private static volatile Map<String, byte[]> pictures;

    /** 0.65.0: where the jar keeps the owner's own pictures, one PNG per name ({@code /art/food/<id>.png}). */
    static final String BUNDLED = "/art/food/";

    /**
     * Every PNG by name, made once. 0.65.0: the owner's own picture from the jar ({@link #bundled}) where there is one;
     * a name without one keeps the picture painted here ({@link #paint}).
     */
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

    /**
     * The owner's picture of {@code id} as the jar holds it, or {@code null} when the jar has none or it is not a PNG.
     * The bytes go into the pack as they are, so the pack stays the same from one start to the next.
     */
    static byte[] bundled(String id) {
        try (java.io.InputStream in = FoodArt.class.getResourceAsStream(BUNDLED + id + ".png")) {
            if (in == null) {
                return null;
            }
            byte[] b = in.readAllBytes();
            return isPng(b) ? b : null;
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    /** Whether {@code b} starts as a PNG does (its signature and an IHDR chunk). */
    static boolean isPng(byte[] b) {
        return b != null && b.length > 24 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[12] == 'I' && b[13] == 'H' && b[14] == 'D' && b[15] == 'R';
    }

    /**
     * HCM's food files by path: for each an item definition, its model and its picture, but none of the three for a name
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
            out.put(ClubModels.placeholderModelPath(name), ("{\"parent\":\"minecraft:item/generated\",\"textures\":"
                    + "{\"layer0\":\"" + ClubModels.NS + ":item/food/" + name + "\"}}\n")
                    .getBytes(StandardCharsets.UTF_8));
            if (repainted == null || !repainted.contains(name)) {
                out.put(texturePath(name), pic.getValue());
            }
        }
        return out;
    }

    /** The catalog's dishes the pack has no picture for (none: pinned by a test). */
    public static List<String> missing() {
        List<String> out = new ArrayList<>();
        for (String id : FoodCatalog.ids()) {
            if (!draws(id)) {
                out.add(id);
            }
        }
        return out;
    }

    // ---- 0.64.0: the Cookbook ----------------------------------------------------------------------------------------

    /** An open book lying flat: a red cover, two cream pages, a pizza slice on the left one, writing on the right. */
    private static void cookbook(Paint p) {
        int cover = 0xC0392B;
        int page = 0xFFF6DD;
        p.fill(poly(1, 9, 16, 12, 31, 9, 31, 26, 16, 29, 1, 26), cover); // the cover, a little wider than the pages
        p.fill(poly(3, 7, 16, 10, 16, 26.5, 3, 23.5), page); // the left page
        p.fill(poly(16, 10, 29, 7, 29, 23.5, 16, 26.5), page); // the right page
        p.fill(poly(3, 22, 16, 25, 16, 26.5, 3, 23.5), shade(page, 0.82)); // the pages' edge
        p.fill(poly(16, 25, 29, 22, 29, 23.5, 16, 26.5), shade(page, 0.82));
        p.fill(rect(15.5, 10, 16.5, 27), shade(page, 0.7)); // the fold
        // the left page's picture: a slice of pizza
        p.fill(poly(5, 11, 14, 13, 9, 21.5), CHEESE);
        p.fill(poly(4.5, 10, 14.5, 12.2, 14.2, 14, 4.8, 12), CRUST);
        p.fill(circle(8.5, 14.5, 1.3), 0xB3202A);
        p.fill(circle(11.2, 16, 1.2), 0xB3202A);
        // the right page: a little red tomato over three lines of writing
        p.fill(circle(22.5, 13.5, 2.8), TOMATO);
        p.fill(rect(21, 10, 24, 11), LEAF);
        p.dot(21, 12, 0xFF8A80);
        for (int y : new int[]{18, 20, 22}) {
            p.fill(rect(19, y, y == 22 ? 24 : 27, y + 1), 0x9A8F7A);
        }
        p.fill(poly(14.5, 26, 17.5, 26, 17.5, 31, 16, 29.5, 14.5, 31), 0xF2C230); // the ribbon
    }

    /** A fat arrow pointing right: "these make that". Green, with a lighter top edge. */
    private static void arrow(Paint p) {
        int green = 0x5FBF3A;
        Paint.Shape a = poly(3, 12, 17, 12, 17, 5, 30, 16, 17, 27, 17, 20, 3, 20);
        p.fill(a, green);
        p.fill(poly(4, 13, 18, 13, 18, 8, 22, 11.5, 18, 15, 4, 15), shade(green, 1.35));
        p.fill(poly(3, 18.5, 17, 18.5, 17, 20, 3, 20), shade(green, 0.8));
    }

    /** A round button: its face, a darker lower rim. */
    private static void button(Paint p, int face) {
        p.fill(circle(16, 16, 14), shade(face, 0.82));
        p.fill(circle(16, 15, 13), face);
    }

    /** The page before (pointing left) or after (right): a red arrow on a cream button. */
    private static void turnButton(Paint p, boolean next) {
        button(p, 0xFFF3D6);
        int red = 0xD9433A;
        double[] arrow = {7, 16, 16, 7.5, 16, 12.5, 25, 12.5, 25, 19.5, 16, 19.5, 16, 24.5};
        double[] light = {10, 15, 16, 9.5, 16, 13.5, 24, 13.5, 24, 15};
        if (next) {
            for (int i = 0; i < arrow.length; i += 2) {
                arrow[i] = 32 - arrow[i];
            }
            for (int i = 0; i < light.length; i += 2) {
                light[i] = 32 - light[i];
            }
        }
        p.fill(poly(arrow), red);
        p.fill(poly(light), shade(red, 1.25));
        p.edge(poly(arrow), shade(red, 0.6));
    }

    /** Back: a blue arrow that goes right, turns round and comes back pointing left, on a cream button. */
    private static void backButton(Paint p) {
        button(p, 0xFFF3D6);
        int blue = 0x2F6FD6;
        Paint.Shape bend = round(11, 8, 25, 21, 6.5).minus(round(11, 11.5, 21.5, 17.5, 3)).minus(rect(0, 11.5, 15, 32));
        Paint.Shape head = poly(7, 19.2, 15, 13.5, 15, 25);
        Paint.Shape all = bend.or(head);
        p.fill(all, blue);
        p.fill(rect(12, 9, 22, 10.5), shade(blue, 1.35));
        p.edge(all, shade(blue, 0.6));
    }

    /** Close: a white cross on a red button. */
    private static void closeButton(Paint p) {
        button(p, 0xD9433A);
        Paint.Shape cross = line(11, 10, 21, 20, 3.2).or(line(21, 10, 11, 20, 3.2));
        p.fill(cross, 0xFFFFFF);
        p.fill(circle(11, 9, 1.5), 0xEE7A6E);
    }

    // ---- the meals ---------------------------------------------------------------------------------------------------

    private static void pizza(Paint p) {
        // a slice, its point down: cheese on sauce, a thick crust along the top, three pepperoni
        p.fill(poly(4, 7, 28, 7, 16.5, 30), SAUCE);
        p.fill(poly(5.5, 8, 26.5, 8, 16.5, 28), CHEESE);
        p.fill(wave(6, 27, 9.5, 3, 0.8, 5), 0xFFE680);
        p.fill(round(3, 3, 29, 9.5, 3), CRUST);
        p.fill(round(4, 3.5, 28, 6, 2), shade(CRUST, 1.25));
        p.edge(round(3, 3, 29, 9.5, 3), shade(CRUST, 0.8));
        for (double[] c : new double[][]{{11.5, 13}, {20.5, 13.5}, {16, 20}}) {
            p.fill(circle(c[0], c[1], 2.6), 0xB3202A);
            p.dot((int) c[0] - 1, (int) c[1] - 1, 0xD9484F);
        }
        p.fill(line(22, 17, 21, 21, 1.4), 0xFFE680);
    }

    private static void cheeseburger(Paint p) {
        p.fill(round(4, 21, 28, 27, 3), BREAD); // the bottom bun
        p.fill(rect(4.5, 21, 27.5, 22), shade(BREAD, 0.85));
        p.fill(round(3.5, 16.5, 28.5, 21.5, 2), MEAT); // the patty
        p.fill(rect(5, 17.5, 27, 18.5), shade(MEAT, 1.2));
        p.fill(poly(3, 15, 29, 15, 29, 17, 24, 17, 22, 20, 20, 17, 12, 17, 10, 20, 8, 17, 3, 17), CHEESE); // cheese
        p.fill(wave(2.5, 29.5, 14, 2.6, 0.9, 4), LETTUCE); // lettuce
        p.fill(rect(6, 12.5, 26, 14), TOMATO);
        Paint.Shape top = ellipse(16, 13, 13, 9.5).and(Paint.above(13));
        p.fill(top, GOLDEN); // the top bun
        p.fill(ellipse(12, 7.5, 5, 2.5).and(top), shade(GOLDEN, 1.3));
        for (int[] s : new int[][]{{10, 9}, {15, 6}, {19, 9}, {22, 7}, {13, 11}, {24, 11}, {8, 11}}) {
            p.dot(s[0], s[1], 0xFFF4D0);
        }
    }

    private static void taco(Paint p) {
        // the fillings above, the shell's front over them: a half moon, its round side down
        p.fill(wave(5, 27, 12, 4, 1.2, 4), LETTUCE);
        p.fill(rect(7, 12, 25, 15), MEAT);
        for (int[] t : new int[][]{{9, 11}, {14, 10}, {19, 11}, {23, 10}}) {
            p.fill(rect(t[0], t[1], t[0] + 2, t[1] + 2), TOMATO);
        }
        for (int[] c : new int[][]{{11, 12}, {17, 12}, {21, 13}}) {
            p.fill(rect(c[0], c[1], c[0] + 3, c[1] + 1), CHEESE);
        }
        Paint.Shape shell = circle(16, 13, 13).and(Paint.below(13));
        p.fill(shell, 0xF2C14E);
        p.fill(circle(16, 13, 13).minus(circle(16, 13, 11)).and(Paint.below(13)), 0xDDA23A);
        for (int[] s : new int[][]{{11, 17}, {18, 19}, {14, 22}, {21, 16}, {9, 21}, {23, 21}}) {
            p.dot(s[0], s[1], 0xC9862B);
        }
    }

    /** A bowl seen from the side, its rim at y 15: the food heaped in it is painted after. */
    private static void bowl(Paint p, int colour) {
        Paint.Shape body = ellipse(16, 16, 14, 12).and(Paint.below(16));
        p.fill(body, colour);
        p.fill(ellipse(11, 21, 4, 3).and(body), shade(colour, 1.3));
        p.fill(rect(10, 27, 22, 29), shade(colour, 0.8)); // the foot
    }

    private static void spaghetti(Paint p) {
        p.fill(ellipse(16, 14, 13, 6), 0xF3D27A); // the noodles, heaped
        for (int i = 0; i < 4; i++) {
            p.fill(wave(5, 27, 11 + i * 2.2, 0.9, 1, 3 + i), 0xD9AE4C);
        }
        p.fill(ellipse(16, 11, 7, 3.5), SAUCE);
        p.fill(circle(12, 11, 2.6), MEAT);
        p.fill(circle(19.5, 10.5, 2.6), MEAT);
        p.dot(11, 10, shade(MEAT, 1.4));
        p.dot(18, 9, shade(MEAT, 1.4));
        p.fill(ellipse(16, 7.5, 1.6, 1), LEAF); // a basil leaf
        bowl(p, BOWL_WHITE);
    }

    private static void sushi(Paint p) {
        // a maki roll standing up: nori round the side, the top white rice round pink salmon
        p.fill(round(5, 13, 27, 27, 4), 0x234A2A);
        p.fill(ellipse(16, 26, 11, 3.5), 0x234A2A);
        p.fill(rect(6, 18, 26, 20), 0x2F6338);
        p.fill(ellipse(16, 12.5, 11, 7.5), 0x234A2A);
        p.fill(ellipse(16, 12.5, 9, 6), WHITE);
        for (int[] g : new int[][]{{10, 11}, {13, 8}, {20, 9}, {22, 13}, {11, 15}, {19, 16}}) {
            p.dot(g[0], g[1], 0xDCD6C8);
        }
        p.fill(ellipse(16, 12.5, 4, 2.8), 0xFF8A5C);
        p.fill(ellipse(15, 12, 1.6, 1), 0xFFC2A3);
        p.fill(rect(18, 12, 20, 14), 0x7BC043); // a bit of cucumber
    }

    /** A drumstick: a bone at the bottom left, the meat up to the top right. */
    private static void drumstick(Paint p, int meat, int dark, boolean crispy) {
        p.fill(line(7, 25, 13, 19, 3.2), BOWL_WHITE); // the bone
        p.fill(circle(5.5, 25, 2.3), BOWL_WHITE);
        p.fill(circle(7.5, 27, 2.3), BOWL_WHITE);
        p.fill(ellipse(19.5, 12.5, 10, 8).and((x, y) -> x + y > 20), meat);
        p.fill(poly(10, 19, 14, 14, 18, 21), meat);
        p.fill(ellipse(17, 9, 4.5, 2.5), shade(meat, 1.25));
        int[][] bits = {{20, 7}, {24, 10}, {15, 13}, {22, 16}, {26, 14}, {18, 18}, {13, 17}, {25, 6}, {19, 14}};
        for (int[] b : bits) {
            p.dot(b[0], b[1], dark);
            if (crispy) {
                p.dot(b[0] + 1, b[1], dark);
            }
        }
    }

    private static void soup(Paint p) {
        p.fill(ellipse(16, 15, 13, 4), 0xF2C94C); // the broth
        for (int i = 0; i < 3; i++) {
            p.fill(wave(6 + i, 26 - i, 13.5 + i * 1.3, 0.9, 0.8, 4), 0xFFF0B0); // noodles
        }
        for (int[] c : new int[][]{{9, 14}, {21, 15}, {15, 12}}) {
            p.fill(rect(c[0], c[1], c[0] + 2, c[1] + 2), 0xF08A24); // carrot
        }
        for (int[] c : new int[][]{{12, 15}, {18, 13}}) {
            p.fill(rect(c[0], c[1], c[0] + 2, c[1] + 2), 0xFFF6E0); // chicken
        }
        for (int[] s : new int[][]{{11, 3}, {16, 2}, {21, 3}}) { // steam
            p.fill(line(s[0], s[1] + 7, s[0] + 1, s[1] + 4, 1.1), 0xE6EEF5);
            p.fill(line(s[0] + 1, s[1] + 4, s[0], s[1] + 1, 1.1), 0xE6EEF5);
        }
        bowl(p, BOWL_BLUE);
    }

    private static void grilledCheese(Paint p) {
        // a sandwich from the side: two toasted slices, melted cheese oozing out between them and dripping
        Paint.Shape top = circle(10, 9, 5.5).or(circle(22, 9, 5.5)).or(rect(4.5, 9, 27.5, 15)).or(rect(10, 3.5, 22, 10));
        p.fill(round(4, 18, 28, 26, 2), TOASTED); // the bottom slice
        p.fill(round(5, 19, 27, 21, 1), 0xD9963F);
        p.fill(round(3, 14, 29, 19, 2), CHEESE); // the cheese
        p.fill(poly(7, 18, 10, 18, 9, 24), CHEESE);
        p.fill(poly(18, 18, 21, 18, 20, 28), CHEESE);
        p.fill(poly(24, 18, 27, 18, 26, 22), CHEESE);
        p.fill(rect(4, 14, 28, 15), 0xFFE680);
        p.fill(top, TOASTED); // the top slice
        p.fill(circle(10, 9.5, 4).or(circle(22, 9.5, 4)).or(rect(6, 9, 26, 13.5)).or(rect(10, 5.5, 22, 10)),
                0xD9963F);
        for (int i = 0; i < 3; i++) {
            p.fill(line(9 + i * 5, 12, 13 + i * 5, 7, 1), 0x9C5A22); // grill marks
        }
    }

    private static void hotDog(Paint p) {
        p.fill(line(5, 24, 27, 9, 5), 0xB5452E); // the sausage, longer than the bun
        p.fill(line(5.5, 23, 26.5, 8.5, 1.5), 0xD9654A);
        p.fill(line(7, 27, 25, 14, 6), BREAD); // the bun's front half
        p.fill(line(8, 26.5, 24, 15, 2.5), shade(BREAD, 1.2));
        p.fill(line(3.5, 20, 23.5, 7.5, 4).minus(line(5, 24, 27, 9, 5)), BREAD); // the back half
        for (int i = 0; i < 6; i++) { // mustard
            double x = 8 + i * 3;
            double y = 21 - i * 2.2;
            p.fill(line(x, y, x + 1.8, y - 2.5, 1.2), 0xFFD21F);
        }
    }

    private static void fries(Paint p) {
        int[][] sticks = {{9, 5}, {12, 3}, {15, 6}, {18, 2}, {21, 5}, {11, 8}, {17, 7}, {20, 9}, {14, 4}};
        for (int[] s : sticks) {
            p.fill(rect(s[0], s[1], s[0] + 2.5, 18), 0xFFD54A);
            p.fill(rect(s[0], s[1], s[0] + 0.9, 18), 0xF2B630);
        }
        p.fill(poly(7, 14, 25, 14, 23, 29, 9, 29), 0xE03A2F); // the red carton
        p.fill(poly(7, 14, 25, 14, 24.5, 17, 7.5, 17), 0xF25A4E);
        p.fill(circle(16, 22, 3), 0xFFD21F);
        p.fill(circle(16, 22, 1.6), 0xE03A2F);
    }

    private static void macAndCheese(Paint p) {
        p.fill(ellipse(16, 14, 13, 6), 0xFFB020);
        int[][] elbows = {{8, 13}, {12, 10}, {17, 11}, {22, 13}, {14, 15}, {19, 16}, {10, 16}, {24, 16}, {16, 8}};
        for (int[] e : elbows) {
            p.fill(circle(e[0], e[1], 2).minus(circle(e[0], e[1], 1)).and(Paint.above(e[1] + 0.5)), 0xE08A10);
        }
        bowl(p, BOWL_RED);
    }

    private static void friedRice(Paint p) {
        p.fill(ellipse(16, 14, 13, 7), 0xF2E1B0);
        int[][] peas = {{9, 13}, {15, 10}, {21, 12}, {18, 16}, {12, 16}};
        for (int[] q : peas) {
            p.fill(rect(q[0], q[1], q[0] + 2, q[1] + 2), 0x4CAF38);
        }
        int[][] carrots = {{12, 11}, {19, 10}, {23, 15}, {8, 16}};
        for (int[] c : carrots) {
            p.fill(rect(c[0], c[1], c[0] + 2, c[1] + 2), 0xF08A24);
        }
        int[][] egg = {{16, 13}, {10, 10}, {21, 9}};
        for (int[] e : egg) {
            p.fill(rect(e[0], e[1], e[0] + 2, e[1] + 1), YOLK);
        }
        p.fill(line(18, 13, 30, 2, 1.6), 0x8B5A2B); // chopsticks
        p.fill(line(21, 14, 31, 6, 1.6), 0x8B5A2B);
        bowl(p, BOWL_WHITE);
    }

    // ---- breakfast --------------------------------------------------------------------------------------------------

    private static void pancakes(Paint p) {
        for (int i = 0; i < 3; i++) {
            double y = 23 - i * 4;
            p.fill(ellipse(16, y, 13, 4), 0xC9822F);
            p.fill(ellipse(16, y - 1, 13, 3.2), 0xF0B45A);
        }
        p.fill(ellipse(16, 13, 10, 2.5), 0xB8641A); // syrup on top
        p.fill(poly(7, 13, 10, 13, 9, 20), 0xB8641A);
        p.fill(poly(21, 13, 24, 13, 23, 18), 0xB8641A);
        p.fill(rect(13, 9, 19, 13), 0xFFE680); // butter
        p.fill(rect(13, 9, 19, 10), 0xFFF5C2);
    }

    private static void waffles(Paint p) {
        p.fill(round(3, 3, 29, 29, 5), WAFFLE);
        p.edge(round(3, 3, 29, 29, 5), shade(WAFFLE, 0.75));
        for (int gy = 0; gy < 4; gy++) {
            for (int gx = 0; gx < 4; gx++) {
                int x = 6 + gx * 6;
                int y = 6 + gy * 6;
                p.fill(rect(x, y, x + 4, y + 4), shade(WAFFLE, 0.72));
                p.dot(x, y, shade(WAFFLE, 0.6));
            }
        }
        p.fill(rect(13, 12, 19, 17), 0xFFE680); // butter
        p.fill(rect(13, 12, 19, 13), 0xFFF5C2);
        p.fill(poly(19, 16, 24, 21, 22, 22, 18, 18), 0xB8641A); // syrup
    }

    private static void baconAndEggs(Paint p) {
        p.fill(ellipse(16, 17, 15, 11), 0xEDEDED); // the plate
        p.fill(ellipse(16, 17, 12, 8.5), 0xFFFFFF);
        p.edge(ellipse(16, 17, 12, 8.5), 0xD5D5D5);
        p.fill(ellipse(11, 14, 5.5, 4.5), EGG_WHITE);
        p.edge(ellipse(11, 14, 5.5, 4.5), 0xE5E0D0);
        p.fill(circle(11, 13.5, 2.2), YOLK);
        p.dot(10, 12, 0xFFE07A);
        p.fill(ellipse(20, 14, 4.5, 3.8), EGG_WHITE);
        p.edge(ellipse(20, 14, 4.5, 3.8), 0xE5E0D0);
        p.fill(circle(20, 13.5, 1.9), YOLK);
        baconStrip(p, 5, 21.5, 27, 20.5, 3.6);
        baconStrip(p, 6, 25.5, 26, 24.5, 3.6);
    }

    private static void baconStrip(Paint p, double x0, double y0, double x1, double y1, double w) {
        Paint.Shape strip = (x, y) -> {
            if (x < x0 || x >= x1) {
                return false;
            }
            double t = (x - x0) / (x1 - x0);
            double mid = y0 + (y1 - y0) * t + 0.9 * Math.sin(t * Math.PI * 3);
            return Math.abs(y - mid) <= w / 2;
        };
        p.fill(strip, 0xC0392B);
        p.fill((x, y) -> {
            if (x < x0 || x >= x1) {
                return false;
            }
            double t = (x - x0) / (x1 - x0);
            double mid = y0 + (y1 - y0) * t + 0.9 * Math.sin(t * Math.PI * 3);
            return Math.abs(y - mid) <= w / 7;
        }, 0xF6C9B8);
    }

    private static void cereal(Paint p) {
        p.fill(ellipse(16, 15, 13, 4.5), WHITE); // milk
        int[][] rings = {{8, 14}, {12, 12}, {17, 13}, {21, 12}, {24, 15}, {14, 16}, {19, 16}, {10, 17}};
        int[] colours = {0xE53935, 0xFFD21F, 0x43A047, 0xFB8C00, 0x8E4FD6, 0xE53935, 0xFFD21F, 0x43A047};
        for (int i = 0; i < rings.length; i++) {
            p.fill(circle(rings[i][0], rings[i][1], 1.8).minus(circle(rings[i][0], rings[i][1], 0.7)), colours[i]);
        }
        p.fill(line(22, 13, 29, 4, 2), 0xC8C8C8); // the spoon
        p.fill(ellipse(29, 4, 2, 1.5), 0xC8C8C8);
        bowl(p, BOWL_BLUE);
    }

    private static void donut(Paint p) {
        p.fill(circle(16, 16, 13).minus(circle(16, 16, 4.3)), 0xD9964A);
        Paint.Shape frosting = ((Paint.Shape) (x, y) -> {
            double a = Math.atan2(y - 16, x - 16);
            double r = Math.hypot(x - 16, y - 16);
            return r <= 11 + 1.1 * Math.sin(a * 7) && r >= 5.2;
        });
        p.fill(frosting, PINK);
        p.fill(ellipse(11, 10, 3.5, 1.8).and(frosting), 0xFFC2DA);
        int[][] sprinkles = {{10, 15}, {14, 8}, {20, 9}, {23, 14}, {21, 21}, {15, 23}, {9, 20}, {18, 7}};
        int[] colours = {0xFFFFFF, 0x4FC3F7, 0xFFD21F, 0x8BC34A, 0xFFFFFF, 0x4FC3F7, 0xFFD21F, 0x8E4FD6};
        for (int i = 0; i < sprinkles.length; i++) {
            p.dot(sprinkles[i][0], sprinkles[i][1], colours[i]);
            p.dot(sprinkles[i][0] + 1, sprinkles[i][1] + (i % 2 == 0 ? 0 : 1), colours[i]);
        }
    }

    /** A slice of bread: the loaf's rounded top, toasted, with jam spread on it or a pat of butter. */
    private static void toast(Paint p, boolean jam) {
        Paint.Shape slice = circle(9.5, 10, 6.5).or(circle(22.5, 10, 6.5)).or(rect(3, 10, 29, 29))
                .or(rect(9, 3.5, 23, 12));
        Paint.Shape slice2 = round(3, 4, 29, 29, 4).and(slice);
        p.fill(slice2, 0xA8632A);
        Paint.Shape inner = circle(9.5, 10.5, 4.8).or(circle(22.5, 10.5, 4.8)).or(rect(5, 10, 27, 27))
                .or(rect(9, 5.5, 23, 12));
        p.fill(inner, 0xE3A55B);
        p.fill(ellipse(14, 13, 6, 3).and(inner), 0xEDBA77);
        if (jam) {
            Paint.Shape j = (x, y) -> {
                double a = Math.atan2(y - 17, x - 16);
                double r = Math.hypot((x - 16) / 1.15, y - 17);
                return r <= 7 + 0.9 * Math.sin(a * 5);
            };
            p.fill(j, 0xC2185B);
            p.fill(ellipse(13, 14, 2.5, 1.3).and(j), 0xE8578A);
        } else {
            p.fill(rect(13, 14, 19, 19), 0xFFE680);
            p.fill(rect(13, 14, 19, 15), 0xFFF5C2);
        }
    }

    // ---- treats ------------------------------------------------------------------------------------------------------

    /** A waffle cone, point down, with a crosshatch; {@code top} lifts the scoop's line (0 for the empty cone). */
    private static void cone(Paint p, int top) {
        double y0 = top == 0 ? 4 : 13;
        double half = top == 0 ? 11 : 8;
        p.fill(poly(16 - half, y0, 16 + half, y0, 16.5, 30.5), WAFFLE);
        for (int i = -4; i < 8; i++) {
            p.over(line(16 - half + i * 4, y0, 26 - half + i * 4 + (top == 0 ? 6 : 0), 31, 0.8), shade(WAFFLE, 0.75));
            p.over(line(16 + half - i * 4, y0, 6 + half - i * 4 - (top == 0 ? 6 : 0), 31, 0.8), shade(WAFFLE, 0.75));
        }
        p.fill(ellipse(16, y0, half + 0.5, 2), shade(WAFFLE, 1.15));
        if (top == 0) {
            p.fill(ellipse(16, y0, half - 2, 1.2), shade(WAFFLE, 0.6));
        }
    }

    private static void iceCream(Paint p, int scoop, int shadow, boolean berries) {
        cone(p, 1);
        p.fill(circle(16, 9.5, 8.5), scoop);
        p.fill(circle(16, 9.5, 8.5).and(Paint.below(13)), shadow);
        p.fill(wave(7.5, 24.5, 13.5, 2.5, 1, 5), scoop); // the scoop's frilly edge over the cone
        p.fill(poly(21, 13, 23, 13, 22, 18), scoop); // a drip
        p.fill(ellipse(13, 6.5, 3, 2), shade(scoop, 1.5));
        if (berries) {
            for (int[] b : new int[][]{{18, 7}, {12, 11}, {20, 11}}) {
                p.fill(rect(b[0], b[1], b[0] + 2, b[1] + 2), STRAWBERRY);
            }
        } else {
            p.fill(circle(16, 1.8, 1.8), 0xE5233A); // a cherry
        }
    }

    private static void cupcake(Paint p) {
        p.fill(poly(7, 17, 25, 17, 23, 29, 9, 29), 0x26A69A); // the wrapper
        for (int i = 0; i < 5; i++) {
            p.over(rect(9 + i * 3.4, 17, 10.4 + i * 3.4, 29), 0x1E8077);
        }
        // the frosting: a swirl in three tiers, a bright glowing yellow-green
        p.fill(ellipse(16, 16, 11, 3.5), 0xC6FF5E);
        p.fill(ellipse(16, 12.5, 8.5, 3.2), 0xD8FF7E);
        p.fill(ellipse(16, 9, 5.5, 2.8), 0xE8FFA6);
        p.fill(circle(16, 5.5, 2.4), 0xF4FFD0);
        // sparkles round it: it glows
        for (int[] s : new int[][]{{4, 6}, {27, 5}, {28, 14}, {3, 14}}) {
            p.dot(s[0], s[1], 0xFFFFFF);
            p.dot(s[0] - 1, s[1], 0xFFF59D);
            p.dot(s[0] + 1, s[1], 0xFFF59D);
            p.dot(s[0], s[1] - 1, 0xFFF59D);
            p.dot(s[0], s[1] + 1, 0xFFF59D);
        }
    }

    private static void brownie(Paint p) {
        p.fill(poly(4, 12, 20, 7, 28, 12, 12, 17), 0x8A4E2A); // the top
        p.fill(poly(4, 12, 12, 17, 12, 27, 4, 22), 0x4E2A14); // the left side
        p.fill(poly(12, 17, 28, 12, 28, 22, 12, 27), 0x5E341B); // the right side
        p.fill(line(9, 12, 13, 11, 0.9), 0x6B3A1E); // cracks
        p.fill(line(16, 10, 20, 12, 0.9), 0x6B3A1E);
        p.fill(line(14, 14, 18, 13, 0.9), 0x6B3A1E);
        for (int[] c : new int[][]{{7, 18}, {9, 22}, {16, 20}, {22, 18}, {25, 15}, {19, 23}}) {
            p.dot(c[0], c[1], 0x3A1E0E); // chocolate chips
        }
    }

    /** A slice of layer cake on its side, cream between the layers and on top; a strawberry or a little carrot. */
    private static void cakeSlice(Paint p, int sponge, int cream, boolean strawberry) {
        p.fill(poly(3, 14, 29, 9, 29, 27, 3, 27), sponge); // the slice's face
        p.fill(poly(3, 13, 29, 8, 29, 10.5, 3, 15.5), cream); // the top
        p.fill(poly(3, 19.5, 29, 16, 29, 18, 3, 21.5), cream); // the cream between
        p.fill(rect(3, 26, 29, 27), shade(sponge, 0.8));
        if (strawberry) {
            p.fill(poly(18, 7, 25, 6.5, 21.5, 0.5), 0x3E9B2C);
            p.fill(circle(21.5, 6.5, 3.8).and(Paint.below(5)), STRAWBERRY);
            p.fill(poly(17.8, 7, 25.2, 7, 21.5, 12), STRAWBERRY);
            p.dot(20, 8, 0xFFE680);
            p.dot(23, 8, 0xFFE680);
            p.dot(21, 10, 0xFFE680);
            for (int[] b : new int[][]{{8, 17}, {15, 16}, {23, 14}}) {
                p.fill(rect(b[0], b[1], b[0] + 2, b[1] + 2), STRAWBERRY);
            }
        } else {
            p.fill(poly(15, 9.5, 24, 4, 25.5, 6.5), 0xF08A24); // a little frosting carrot
            p.fill(line(24.5, 5, 26, 1.5, 1.2), LEAF);
            p.fill(line(24.5, 5, 28.5, 3.5, 1.2), LEAF);
            for (int[] s : new int[][]{{7, 23}, {13, 24}, {20, 22}, {25, 24}, {10, 17}, {22, 13}}) {
                p.dot(s[0], s[1], 0xF08A24);
            }
        }
    }

    private static void popcorn(Paint p) {
        int[][] puffs = {{9, 10}, {13, 7}, {17, 9}, {21, 7}, {24, 11}, {11, 13}, {16, 12}, {20, 13}, {8, 14},
                {15, 5}, {23, 14}};
        for (int[] q : puffs) {
            p.fill(circle(q[0], q[1], 2.9), 0xFFF8E1);
            p.fill(circle(q[0] + 0.7, q[1] + 0.8, 1.2), 0xFFE082);
        }
        p.fill(poly(6, 14, 26, 14, 23, 30, 9, 30), 0xFFFFFF); // the striped bucket
        for (int i = 0; i < 3; i++) {
            double x0 = 8.5 + i * 6;
            p.fill(poly(x0, 14, x0 + 3, 14, x0 + 2.4, 30, x0 + 0.6, 30), 0xE53935);
        }
        p.fill(rect(6, 14, 26, 16), 0xE53935);
    }

    private static void smores(Paint p) {
        p.fill(round(4, 21, 28, 27, 1), 0xD9A25B); // the bottom cracker
        p.fill(rect(5, 22, 27, 23), shade(0xD9A25B, 1.15));
        p.fill(rect(5, 18.5, 27, 21), CHOCOLATE); // chocolate
        Paint.Shape mallow = round(5, 12, 27, 19, 3);
        p.fill(mallow, 0xFFFBF2); // the toasted marshmallow
        p.fill(wave(5, 27, 13, 1.8, 0.7, 6).and(mallow), 0xE7B985);
        p.fill(round(4, 6, 28, 12.5, 1), 0xD9A25B); // the top cracker
        p.fill(rect(5, 7, 27, 8), shade(0xD9A25B, 1.15));
        for (int[] d : new int[][]{{9, 9}, {14, 10}, {19, 9}, {24, 10}, {9, 24}, {15, 25}, {21, 24}}) {
            p.dot(d[0], d[1], 0xA8702F); // the cracker's holes
        }
    }

    // ---- drinks ------------------------------------------------------------------------------------------------------

    private static void hotChocolate(Paint p) {
        p.fill(round(6, 10, 23, 28, 2.5), 0xD84343); // a red mug
        p.fill(circle(23, 18, 5).minus(circle(23, 18, 2.6)), 0xD84343); // its handle
        p.fill(rect(7, 12, 9, 26), shade(0xD84343, 1.3));
        p.fill(ellipse(14.5, 11, 8.5, 2.2), CHOCOLATE);
        p.fill(round(9, 8, 14, 12, 1.5), WHITE); // two marshmallows
        p.fill(round(15, 8.5, 20, 12, 1.5), 0xFFE9F0);
        for (int[] s : new int[][]{{10, 1}, {15, 0}}) { // steam
            p.fill(line(s[0], s[1] + 6, s[0] + 1.5, s[1] + 3.5, 1.1), 0xE6EEF5);
            p.fill(line(s[0] + 1.5, s[1] + 3.5, s[0], s[1] + 1, 1.1), 0xE6EEF5);
        }
    }

    /** A tall glass of a drink, a straw, and on the rim a lemon slice or a strawberry. */
    private static void glass(Paint p, int drink, int garnish, boolean berry) {
        p.fill(line(18, 2, 15, 14, 1.8), 0xFF5A8A); // the straw
        p.fill(poly(7, 7, 25, 7, 23, 29, 9, 29), GLASS);
        p.fill(poly(7.6, 11, 24.4, 11, 22.7, 28, 9.3, 28), drink);
        p.fill(poly(9, 12, 11, 12, 11, 27, 10, 27), shade(drink, 1.3));
        p.edge(poly(7, 7, 25, 7, 23, 29, 9, 29), 0xA8D0DC);
        p.fill(line(18, 2, 16, 10, 1.8), 0xFF5A8A);
        if (berry) {
            p.fill(circle(24, 7.5, 3.6), garnish);
            p.fill(poly(22, 4.5, 26, 4.5, 24, 2), LEAF);
            p.dot(23, 7, 0xFFE680);
            p.dot(25, 9, 0xFFE680);
        } else {
            p.fill(circle(24.5, 8, 4.2).minus(rect(19, 8, 30, 14)), garnish); // a lemon slice on the rim
            p.fill(circle(24.5, 8, 2.8).minus(rect(19, 8, 30, 14)), 0xFFF59D);
            for (int[] b : new int[][]{{12, 20}, {17, 16}, {19, 23}, {14, 25}}) {
                p.dot(b[0], b[1], 0xFFFFFF); // bubbles
            }
        }
    }

    private static void appleJuice(Paint p) {
        p.fill(poly(8, 8, 24, 8, 22.5, 29, 9.5, 29), GLASS);
        p.fill(poly(8.5, 11, 23.5, 11, 22, 28, 10, 28), 0xF2B233);
        p.fill(poly(10, 12, 12, 12, 12, 27, 11, 27), 0xFFD36B);
        p.edge(poly(8, 8, 24, 8, 22.5, 29, 9.5, 29), 0xA8D0DC);
        p.fill(circle(23.5, 6.5, 4.3), 0xE53935); // an apple on the rim
        p.fill(circle(22, 5.5, 1.3), 0xFF7B73);
        p.fill(line(24, 2.5, 25, 0.5, 1), 0x6D4C2E);
        p.fill(ellipse(26.5, 1.5, 1.6, 0.8), LEAF);
    }

    private static void chocolateMilk(Paint p) {
        // a little gable-top carton, brown with a white band and a chocolate drop on it
        p.fill(poly(9, 9, 16, 3, 23, 9), 0xF0E6DA);
        p.fill(rect(15, 1, 17, 4), 0xF0E6DA);
        p.fill(rect(8, 9, 24, 29), 0x8D5A34);
        p.fill(rect(8, 9, 11, 29), 0xA66F45);
        p.fill(rect(8, 14, 24, 22), WHITE);
        p.fill(circle(16, 18.5, 2.6), CHOCOLATE);
        p.fill(poly(14, 17.5, 18, 17.5, 16, 14), CHOCOLATE);
    }

    private static void milkshake(Paint p) {
        p.fill(line(19, 1, 16, 12, 1.8), 0xFF5A8A); // the straw
        p.fill(poly(8, 12, 24, 12, 21, 27, 11, 27), GLASS);
        p.fill(poly(8.6, 14, 23.4, 14, 20.6, 26, 11.4, 26), 0xFFF1DC);
        p.fill(rect(12, 27, 20, 29), 0xA8D0DC); // the glass's foot
        p.fill(circle(12, 11, 3.2).or(circle(16, 9.5, 3.6)).or(circle(20, 11, 3.2)), WHITE); // whipped cream
        p.fill(circle(16, 5, 2.4), 0xE5233A); // a cherry
        p.dot(15, 4, 0xFF8A8A);
        p.fill(line(16.5, 3, 18, 0.5, 0.9), 0x6D4C2E);
    }

    // ---- ingredients -------------------------------------------------------------------------------------------------

    private static void dough(Paint p) {
        Paint.Shape lump = ellipse(16, 19, 12.5, 8).or(circle(12, 15, 6)).or(circle(19, 14, 6.5));
        p.fill(lump, 0xF2E2C2);
        p.fill(ellipse(13, 13, 4, 2.5).and(lump), 0xFFF7E8);
        p.fill(ellipse(16, 24, 10, 2.5).and(lump), 0xDCC79F);
        for (int[] f : new int[][]{{20, 12}, {9, 18}, {23, 19}}) {
            p.dot(f[0], f[1], 0xFFFFFF);
        }
    }

    private static void cheese(Paint p) {
        p.fill(poly(3, 22, 23, 9, 29, 15, 29, 26, 3, 26), CHEESE); // a wedge
        p.fill(poly(3, 22, 23, 9, 29, 15, 9, 22), 0xFFE680); // its top
        p.fill(rect(3, 22, 29, 23), 0xE8B020);
        for (double[] h : new double[][]{{11, 24.5, 1.6}, {18, 23.5, 1.2}, {24, 20, 1.8}, {16, 16.5, 1.2},
                {21, 13, 1}}) {
            p.fill(circle(h[0], h[1], h[2]), 0xE0A010);
        }
    }

    private static void noodles(Paint p) {
        // noodles twirled round a fork, a few strands hanging down
        p.fill(line(19, 18, 27, 30, 2.6), 0xB8B8C0); // the fork's handle
        p.fill(line(19.5, 18.5, 26.5, 29.5, 0.9), 0xDADAE0);
        for (int t = 0; t < 4; t++) {
            p.fill(line(9 + t * 3, 2, 9 + t * 3, 8, 1.2), 0xB8B8C0); // its tines, over the twirl
        }
        Paint.Shape ball = ellipse(14, 13, 10, 7.5);
        p.fill(ball, 0xF3D27A);
        for (int i = 0; i < 5; i++) {
            double y = 8 + i * 2.6;
            p.over(ellipse(14, y + 4, 10, 4).minus(ellipse(14, y + 4.9, 10, 4)), 0xD9AE4C);
        }
        p.fill(ellipse(11, 9.5, 3.5, 1.5).and(ball), 0xFBE7A8);
        p.fill(line(8, 18, 6.5, 27, 2.6), 0xF3D27A); // strands hanging down
        p.fill(line(13, 20, 14, 29, 2.6), 0xF3D27A);
        p.fill(line(18, 19, 17.5, 24, 2.6), 0xF3D27A);
    }

    private static void tomatoSauce(Paint p) {
        // a small white bowl of red sauce, a basil leaf on top
        p.fill(ellipse(16, 17, 13, 5), SAUCE);
        p.fill(ellipse(13, 16, 5, 2), 0xF05A4E);
        p.fill(ellipse(20, 15, 3, 1.6), LEAF);
        p.fill(line(18, 15.5, 22, 14.5, 0.6), 0x2E7D32);
        Paint.Shape body = ellipse(16, 18, 14, 11).and(Paint.below(18));
        p.fill(body, BOWL_WHITE);
        p.fill(ellipse(11, 22, 4, 2.5).and(body), 0xFFFFFF);
        p.fill(rect(11, 28, 21, 29.5), 0xC8C8C8);
    }

    private static void bacon(Paint p) {
        for (int i = 0; i < 4; i++) {
            double off = (i - 1.5) * 2.6;
            p.fill((x, y) -> {
                double t = (x - 3) / 26;
                double mid = 27 - t * 22 + 2.2 * Math.sin(t * Math.PI * 3) + off;
                return x >= 3 && x < 29 && Math.abs(y - mid) <= 1.45;
            }, i == 1 || i == 3 ? 0xF4C7B0 : 0xC0392B);
        }
    }

    private static void chocolate(Paint p) {
        p.fill(round(5, 4, 27, 28, 2), CHOCOLATE);
        for (int gy = 0; gy < 4; gy++) {
            for (int gx = 0; gx < 3; gx++) {
                int x = 7 + gx * 6;
                int y = 6 + gy * 5;
                p.fill(rect(x, y, x + 5, y + 4), 0x7E4525);
                p.fill(rect(x, y, x + 5, y + 1), 0x93552F);
            }
        }
        p.fill(poly(5, 18, 27, 13, 27, 28, 5, 28), 0xC62828); // the wrapper, opened at the top
        p.fill(poly(5, 18, 27, 13, 27, 15, 5, 20), 0xD8D8D8); // its foil edge
        p.fill(rect(10, 22, 22, 25), 0xFFD21F);
    }

    private static void tortilla(Paint p) {
        p.fill(circle(16, 16, 13), 0xF3DC9B);
        p.edge(circle(16, 16, 13), 0xE0C27A);
        p.fill(ellipse(12, 11, 5, 2.5), 0xFAEBC0);
        for (int[] s : new int[][]{{10, 10}, {19, 8}, {23, 15}, {13, 18}, {20, 22}, {9, 21}, {16, 13}, {25, 20}}) {
            p.fill(circle(s[0], s[1], 1.1), 0xC9933F);
        }
    }

    private static void jam(Paint p) {
        p.fill(round(7, 10, 25, 29, 3), 0xC2185B); // the jar of jam
        p.fill(rect(9, 13, 11, 26), 0xE8578A);
        p.fill(round(10, 18, 22, 25, 1), WHITE); // its label
        p.fill(circle(16, 21.5, 2.3), STRAWBERRY);
        p.dot(16, 19, LEAF);
        p.fill(round(6, 5, 26, 10, 1.5), 0xE53935); // the gingham lid
        for (int i = 0; i < 5; i++) {
            p.fill(rect(7 + i * 4, 5, 9 + i * 4, 10), WHITE);
        }
        p.fill(rect(6, 8, 26, 9), WHITE);
    }

    private static void marshmallow(Paint p) {
        for (double[] m : new double[][]{{20, 11}, {11, 19}}) {
            p.fill(round(m[0] - 8, m[1] - 7, m[0] + 8, m[1] + 9, 4.5), 0xFFFDF8);
            p.fill(ellipse(m[0], m[1] - 4, 8, 3), 0xFFFFFF);
            p.edge(ellipse(m[0], m[1] - 4, 8, 3), 0xE6DCD2);
            p.fill(rect(m[0] - 7, m[1] + 5, m[0] + 7, m[1] + 8), 0xF8E1E8);
        }
    }

    private static void toastedMarshmallow(Paint p) {
        p.fill(line(4, 29, 17, 14, 1.8), 0x8B5A2B); // the stick
        Paint.Shape m = round(14, 4, 28, 18, 4);
        p.fill(m, 0xE9B36A);
        p.fill(round(16, 6, 26, 15, 3), 0xF7D7A4);
        p.fill(ellipse(19, 8, 3, 1.4), 0xFFF2DC);
        p.edge(m, 0xB0702E);
    }

    private static void batter(Paint p) {
        p.fill(ellipse(16, 15, 13, 4.5), 0xFBE7A1); // the batter
        p.fill(ellipse(13, 14, 5, 1.6), 0xFFF4CC);
        p.fill(line(18, 14, 27, 2, 1.6), 0xB0B0B0); // the whisk
        p.fill(ellipse(16.5, 12, 2.5, 4).minus(ellipse(16.5, 12, 1.4, 3)), 0xC8C8C8);
        bowl(p, BOWL_BLUE);
    }

    private static void rawPizza(Paint p) {
        p.fill(circle(16, 16, 13.5), 0xF2DDB0); // pale dough, not baked
        p.fill(circle(16, 16, 11), SAUCE);
        for (int[] c : new int[][]{{11, 11}, {19, 10}, {22, 17}, {16, 16}, {10, 19}, {17, 22}, {13, 14}, {20, 13}}) {
            p.fill(rect(c[0], c[1], c[0] + 3, c[1] + 1), 0xFFF3C4); // cheese, not melted yet
        }
        for (int[] c : new int[][]{{13, 9}, {21, 21}, {9, 15}, {18, 19}}) {
            p.fill(rect(c[0], c[1], c[0] + 1, c[1] + 3), 0xFFF3C4);
        }
    }

    private static void friedEgg(Paint p) {
        Paint.Shape white = (x, y) -> {
            double a = Math.atan2(y - 16, x - 16);
            return Math.hypot(x - 16, y - 16) <= 12 + 1.4 * Math.sin(a * 5) + 0.8 * Math.cos(a * 3);
        };
        p.fill(white, EGG_WHITE);
        p.fill(circle(17, 15, 5), YOLK);
        p.fill(circle(15.5, 13.5, 1.6), 0xFFE07A);
        p.fill(ellipse(10, 22, 3, 1.5).and(white), 0xFFFFFF);
    }

    // ---- the crops ---------------------------------------------------------------------------------------------------

    private static void tomato(Paint p) {
        p.fill(ellipse(16, 18, 12.5, 11), TOMATO);
        p.fill(ellipse(11, 14, 3.5, 2.5), 0xFF7A6E);
        p.fill(poly(16, 6, 12, 10, 16, 9, 20, 10), LEAF); // the green star on top
        p.fill(poly(16, 6, 10, 7, 15, 9), LEAF);
        p.fill(poly(16, 6, 22, 7, 17, 9), LEAF);
        p.fill(line(16, 7, 17, 3, 1.3), 0x2E7D32);
    }

    private static void lettuce(Paint p) {
        p.fill(circle(16, 17, 12.5), LEAF);
        p.fill(circle(12, 15, 8), LETTUCE);
        p.fill(circle(20, 15, 8), 0x7FD34E);
        p.fill(circle(16, 19, 7), 0x9BE066);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * (0.65 + i * 0.25);
            p.fill(line(16, 20, 16 + Math.cos(a) * 9, 20 - Math.sin(a) * 9, 0.8), 0xD4F5B0);
        }
    }

    private static void corn(Paint p) {
        Paint.Shape cob = line(9, 25, 22, 8, 8);
        p.fill(cob, 0xF5C518);
        for (int i = 0; i < 6; i++) {
            for (int j = -1; j <= 1; j++) {
                double t = i / 6.0;
                double x = 9 + 13 * t + j * 2.4 + 2;
                double y = 25 - 17 * t + j * 1.8 - 1;
                p.over(circle(x, y, 0.7), 0xD9A10C);
            }
        }
        p.fill(poly(4, 29, 8, 18, 13, 24), LEAF); // the husk leaves
        p.fill(poly(4, 29, 14, 27, 11, 22), 0x7BC043);
        p.fill(line(22, 8, 26, 3, 1), 0xD9C27A); // the silk
    }

    private static void rice(Paint p) {
        // a little sack, open, full of white rice
        p.fill(poly(6, 13, 26, 13, 28, 29, 4, 29), 0xC9A66B);
        p.fill(rect(5, 27, 27, 29), shade(0xC9A66B, 0.8));
        p.fill(ellipse(16, 13, 10.5, 3.5), 0xFFFFFF);
        p.fill(ellipse(16, 11, 7, 3), 0xFAF7EE);
        for (int[] g : new int[][]{{11, 12}, {15, 10}, {19, 11}, {21, 13}, {13, 14}, {17, 13}}) {
            p.dot(g[0], g[1], 0xDCD6C8);
        }
        p.fill(rect(6, 15, 26, 16.5), 0x9E7B45); // the string round its neck
        p.fill(circle(23, 23, 0.9), 0xFAF7EE);
        p.fill(circle(20, 26, 0.9), 0xFAF7EE);
    }

    private static void strawberry(Paint p) {
        Paint.Shape berry = circle(11, 13, 7).or(circle(21, 13, 7)).or(poly(4.5, 15, 27.5, 15, 16, 30));
        p.fill(berry, STRAWBERRY);
        p.fill(ellipse(10, 12, 3, 2).and(berry), 0xFF6B7A);
        for (int[] s : new int[][]{{9, 16}, {14, 13}, {19, 16}, {23, 13}, {12, 20}, {17, 21}, {15, 25}, {21, 19},
                {8, 12}, {18, 11}}) {
            p.dot(s[0], s[1], 0xFFE680);
        }
        p.fill(poly(16, 4, 9, 7, 13, 9, 16, 7, 19, 9, 23, 7), LEAF);
        p.fill(line(16, 6, 16, 2, 1.3), 0x2E7D32);
    }

    private static void chili(Paint p) {
        Paint.Shape pepper = (x, y) -> {
            double t = (x - 7) / 21;
            if (t < 0 || t > 1) {
                return false;
            }
            double mid = 9 + t * 15 + 3.5 * Math.sin(t * Math.PI);
            double half = 5 * Math.sqrt(1 - t) * (t < 0.12 ? 0.6 + t * 3.3 : 1);
            return Math.abs(y - mid) <= half;
        };
        p.fill(pepper, 0xD32F2F);
        p.fill(line(10, 8.5, 19, 13, 1.6).and(pepper), 0xFF6B6B);
        p.fill(round(3, 5, 9.5, 13, 2), LEAF); // the green cap
        p.fill(line(4.5, 8, 3, 2, 1.6), 0x2E7D32); // the stem
    }

    /** A seed packet: paper, a crimped top, the plant's picture and a few seeds at the bottom. */
    private static void seeds(Paint p, String produce) {
        p.fill(rect(6, 3, 26, 29), PAPER);
        for (int i = 0; i < 10; i++) {
            p.dot(6 + i * 2, 3, shade(PAPER, 0.8));
        }
        p.fill(rect(6, 4, 26, 6), shade(PAPER, 0.92));
        p.fill(rect(8, 7, 24, 23), 0xFFFFFF);
        Paint pic = new Paint();
        PAINTERS.get(produce).accept(pic);
        pic.outline();
        p.stamp(pic.px, 8, 7);
        for (int[] s : new int[][]{{10, 25}, {14, 26}, {18, 25}, {22, 26}}) {
            p.fill(ellipse(s[0], s[1], 1.2, 0.8), 0x8D6E3F);
        }
    }
}
