package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * The tea party's models: the four and twenty dishes, the tea set, the table cloths, the wish clouds and the guests' crowns.
 * Every dish is about as wide as it is high and shows its best side to the front, since it is looked at on the sideboard, in
 * a wish cloud and in a hand. Two dishes of one course share neither a colour nor a shape: somebody who can't read tells
 * them apart from across the room, in the pack's look and in the plain one.
 */
public final class CastleTeaArt {

    /** The cloths: the turtle's, the rabbit's, the fox's. */
    public static final List<String> CLOTHS = List.of("mint", "pink", "peach");
    /** How high the lid and the cake stand are, drawn their own size (blocks): something may stand on top. */
    public static final double LID_HIGH = 10.6 / 16;
    public static final double STAND_HIGH = 20.3 / 16;
    /** How high a cloud with a wish in it is, drawn its own size (blocks). */
    public static final double CLOUD_HIGH = 17.2 / 16;
    /** Whose plate, cup and cushion it is: a guest's, the first player's, the second's. */
    public static final List<String> WHOSE = List.of("white", "pink", "blue");

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int CREAM = 0xFFF6E4;
    private static final int PINK = 0xFF8FBE;
    private static final int ROSE = 0xF2558F;
    private static final int RED = 0xE8304A;
    private static final int LEAF = 0x5DB548;
    private static final int DOUGH = 0xE9A95C;
    private static final int DOUGH_DARK = 0xC27F36;

    private CastleTeaArt() {
    }

    static List<Art> all() {
        List<Art> out = new ArrayList<>(List.of(tomatoSoup(), cheese(), egg(), melon(), carrots(), salad(), pizza(),
                burger(), spaghetti(), fish(), drumstick(), pancakes(), hotChocolate(), lemonade(), milk(), orangeJuice(),
                blueberryShake(), mintTea(), donut(), cupcake(), shortcake(), iceCream(), toast(), waffles(), teapot(),
                cakeStand(), candle(false), candle(true), cake(3), cake(2), cake(1), lid(), menuStar(), wish(), wishLids(1),
                wishLids(2), wishLids(3), crown(), cushion()));
        for (String c : CLOTHS) {
            out.add(cloth(c));
        }
        for (String w : WHOSE) {
            out.add(plate(w));
            out.add(bowl(w));
            out.add(doily(w));
            out.add(dessert(w));
            out.add(feast(w));
            out.add(seat(w));
            out.add(cup(w));
        }
        return out;
    }

    // ---- starters ------------------------------------------------------------------------------------------------------------

    /** A red bowl with a white heart, full of red soup, with a spoon standing in it. */
    private static Art tomatoSoup() {
        Model m = new Model("castle_food_tomato_soup", 0xE23B2E, 0xB3241E, 0xFF7A3C, WHITE, 0xC9D3DE, 0xEEF3F8, LEAF);
        m.disc(0, 0, 3, 0, 1, 1).disc(0, 0, 4.4, 1, 2.6, 0).disc(0, 0, 5.6, 2.6, 5, 0).ring(0, 0, 6.2, 5, 5, 7, 0)
                .ring(0, 0, 6.4, 5.2, 7, 7.7, 3).disc(0, 0, 5.1, 5, 6.8, 2);
        m.block(-1, 4.6, -6.3, 1.7, 1.5, 0.6, 3).block(1, 4.6, -6.3, 1.7, 1.5, 0.6, 3).block(0, 3.4, -6.1, 3.4, 1.3, 0.6, 3)
                .block(0, 2.5, -5.8, 1.7, 1, 0.9, 3);
        m.block(1.4, 6.8, -1, 2.6, 0.3, 1, 3).block(2.2, 6.8, 0.2, 1, 0.3, 1.8, 3).block(-1.2, 6.8, -2.4, 1.6, 0.5, 1, 6);
        m.box(-3.4, 6.4, 0.6, -2.4, 13, 1.4, 4).box(-3.9, 12, 0.5, -1.9, 15, 1.5, 5);
        return m.plain(Material.RABBIT_STEW, 0.75).done();
    }

    /** A yellow wedge, high on one side, with holes. */
    private static Art cheese() {
        Model m = new Model("castle_food_cheese", 0xFFD23C, 0xE9A91E, 0xFFE98A, 0xC98412);
        for (int i = 0; i < 11; i++) { // from its tip at the right up to its rind
            double x = -6 + i * 1.1;
            double y = 1.6 + i * 0.86;
            m.box(x, 0, -2.6, x + 1.1, y, 2.6, 0).box(x, y, -2.6, x + 1.1, y + 0.7, 2.6, 2);
        }
        m.box(6.1, 0, -2.8, 7, 11.2, 2.8, 1);
        for (double[] h : new double[][]{{4, 6.6, 1.5}, {1.6, 3.2, 1.4}, {4.6, 2.6, 1.1}, {-1.6, 2.2, 0.9}}) {
            m.wheel(h[0], h[1], h[2], -2.9, -2.6, 3).wheel(h[0] - 0.2, h[1] - 0.2, h[2] * 0.62, -3, -2.9, 1);
        }
        return m.plain(Material.SPONGE, 0.6).done();
    }

    /** A white egg in a blue cup, its top off, the yolk to be seen. */
    private static Art egg() {
        Model m = new Model("castle_food_egg", 0x3F7FE0, 0x2C5FB4, 0xFFFDF6, 0xECE3D2, 0xFFB01F, 0xFFD76A, WHITE);
        m.disc(0, 0, 3.4, 0, 0.9, 1).disc(0, 0, 1.6, 0.9, 2.4, 0).disc(0, 0, 3.2, 2.4, 3.6, 0).ring(0, 0, 4.2, 3, 3.6, 6.4, 0)
                .ring(0, 0, 4.4, 3.2, 6.4, 7, 6);
        for (double x : new double[]{-2.4, 0, 2.4}) {
            m.block(x, 4.5, Math.abs(x) > 1 ? -3.6 : -4.3, 1, 1, 0.4, 6);
        }
        m.disc(0, 0, 3.3, 5, 7.6, 2).disc(0, 0, 3.4, 7.6, 10.2, 2).disc(0, 0, 3, 10.2, 11.4, 2);
        m.wheel(0, 9.6, 1.7, -3.9, -3.3, 4).block(-0.5, 10, -4.1, 0.8, 0.8, 0.3, 5); // a window onto the yolk
        m.block(-1.8, 11.4, 0, 1.4, 1, 3, 2).block(0, 11.4, 1.6, 2, 1.2, 1.6, 2).block(1.8, 11.4, 0, 1.4, 0.8, 3, 3)
                .disc(0, 0, 1.6, 11.4, 12, 4);
        return m.plain(Material.EGG, 0.65).done();
    }

    /** A big half round slice standing on its rind: pink, with black seeds, and a broad green edge. */
    private static Art melon() {
        Model m = new Model("castle_food_melon", 0xFF6B86, 0x3FA34D, 0xC8F0A8, 0x2B1B22, 0xFF97A8, 0x2B7D39);
        double[] rows = {0, 1.6, 3.2, 4.8, 6.4, 8, 9.6};
        for (int i = 0; i < rows.length - 1; i++) {
            double y0 = rows[i];
            double y1 = rows[i + 1];
            double top = i == rows.length - 2 ? 0.12 : 0;
            double down = 9.6 - (y0 + y1) / 2; // it hangs down in a half round from its flat top
            double out = Math.sqrt(Math.max(10, 8.6 * 8.6 - down * down));
            double pale = Math.sqrt(Math.max(0, 7.2 * 7.2 - down * down));
            double red = Math.sqrt(Math.max(0, 6.4 * 6.4 - down * down));
            m.box(-out, y0, -1.4, out, y1, 1.4, i % 2 == 0 ? 1 : 5);
            if (pale > 0) {
                m.box(-pale, y0, -1.7, pale, y1 + top, 1.7, 2);
            }
            if (red > 0) {
                m.box(-red, y0, -1.9, red, y1 + top * 2, 1.9, 0);
            }
        }
        for (double[] s : new double[][]{{-3.6, 7.6}, {-1.2, 7.2}, {1.4, 7.6}, {3.8, 7.2}, {-2.2, 5.4}, {0.2, 5}, {2.6, 5.4}}) {
            m.block(s[0], s[1], -2.05, 0.7, 1.1, 0.3, 3);
        }
        return m.plain(Material.MELON_SLICE, 0.75).done();
    }

    /** Orange sticks with their green in a glass. */
    private static Art carrots() {
        Model m = new Model("castle_food_carrots", 0xFF8A1E, 0xE56A0A, 0xDDF2FF, 0xB9DDF2, LEAF, 0x3F8F35);
        m.disc(0, 0, 3.6, 0, 1, 3);
        double[][] sticks = {{-2.4, 0.6, 12.4}, {-0.8, -1.4, 13.6}, {0.9, -1.2, 11.8}, {2.4, 0.4, 13.2}, {0, 1.4, 14.4}};
        boolean dark = false;
        for (double[] c : sticks) {
            m.box(c[0] - 0.8, 1, c[1] - 0.8, c[0] + 0.8, c[2] - 1.6, c[1] + 0.8, dark ? 1 : 0)
                    .box(c[0] - 0.6, c[2] - 1.6, c[1] - 0.6, c[0] + 0.6, c[2], c[1] + 0.6, dark ? 5 : 4);
            dark = !dark;
        }
        for (double[] w : new double[][]{{-3.6, -1.4, -3.2, 1.4}, {3.2, -1.4, 3.6, 1.4}, {-1.4, 3.2, 1.4, 3.6}}) {
            m.box(w[0], 1, w[1], w[2], 7, w[3], 2); // the glass's sides; its front is a rim and two bright lines
        }
        m.ring(0, 0, 3.8, 2.9, 6.6, 7.4, 2).box(-3, 1, -2.9, -2.4, 6.6, -2.5, 2).box(2.4, 1, -2.9, 3, 6.6, -2.5, 2);
        return m.plain(Material.CARROT, 0.75).done();
    }

    /** A wooden bowl heaped with green leaves, two small tomatoes and a ring of onion. */
    private static Art salad() {
        Model m = new Model("castle_food_salad", 0xA9713A, 0x7F4F24, 0x63C24B, 0x3F9A36, 0xA4E36C, RED, 0xE9C9F5);
        m.disc(0, 0, 3.4, 0, 0.9, 1).disc(0, 0, 5, 0.9, 2.6, 0).disc(0, 0, 6, 2.6, 5, 0).ring(0, 0, 6.5, 5.4, 5, 6, 1);
        m.disc(0, 0, 5.3, 5, 6.8, 3);
        double[][] leaves = {{-4, -2.6, 6, 3.4, 2, 2}, {-0.6, -4, 6, 3.6, 2.6, 4}, {3.4, -2.8, 6, 3.4, 2.2, 2}, {-3.4, 2, 6.6, 3.2, 2.6, 4},
                {0, 0.4, 6.8, 4.2, 4, 2}, {3.4, 1.8, 6.6, 3.4, 2.8, 3}, {-1.6, -1.4, 9, 2.6, 2.6, 3}, {1.4, 0.6, 10, 2.8, 2.2, 4}};
        for (double[] l : leaves) {
            m.block(l[0], l[2], l[1], l[3], l[4], l[3], (int) l[5]);
        }
        m.block(-2.6, 8, -3.4, 2, 2, 2, 5).block(2.6, 8.4, -3, 1.9, 1.9, 1.9, 5);
        m.hoop(0.4, 9.2, 1.7, 1, -4.7, -4.2, 6);
        return m.plain(Material.AZALEA, 0.6).done();
    }

    // ---- mains -----------------------------------------------------------------------------------------------------------------

    /** A slice pointing down, its crust on top, with three red rounds and cheese running off its tip. */
    private static Art pizza() {
        Model m = new Model("castle_food_pizza", 0xFFD257, 0xD98E3C, 0xB56A22, 0xD93A2B, 0xF36A52, LEAF, 0xFFE89A);
        for (int i = 0; i < 9; i++) {
            double half = 0.8 + i * 0.66;
            m.box(-half, 1 + i * 1.15, -0.8, half, 2.15 + i * 1.15, 0.6, 0).box(-half, 1 + i * 1.15, 0.6, half, 2.15 + i * 1.15, 1.3,
                    1);
        }
        m.box(-6.8, 11.35, -1.7, 6.8, 13, 1.7, 1).box(-6.2, 13, -1.3, 6.2, 13.8, 1.3, 2).box(-7.4, 11.7, -1.2, -6.8, 13, 1.2, 2)
                .box(6.8, 11.7, -1.2, 7.4, 13, 1.2, 2);
        for (double[] r : new double[][]{{-2.7, 8.6, 1.8}, {2.6, 8.9, 1.8}, {0, 5, 1.7}}) {
            m.wheel(r[0], r[1], r[2], -1.4, -0.8, 3).block(r[0] + 0.4, r[1] + 0.2, -1.6, 0.8, 0.7, 0.3, 4);
        }
        m.block(0, 9.6, -1.2, 1.5, 0.8, 0.6, 5).block(-1.4, 6.4, -1.2, 1, 0.8, 0.5, 5).block(0.2, 0, -0.7, 0.9, 1.6, 0.8, 6);
        return m.plain(Material.HONEYCOMB, 0.7).done();
    }

    /** A bun with seeds, and between its halves lettuce, tomato, cheese and meat, each a stripe of its own. */
    private static Art burger() {
        Model m = new Model("castle_food_burger", 0xD9883A, 0xEBA653, 0x6B3A20, 0x67C746, 0xE23B2E, 0xFFC928, 0xFFF1C9);
        m.disc(0, 0, 5.6, 0, 2.4, 0).disc(0, 0, 6, 2.4, 4.6, 2).box(-5.6, 4.6, -5.6, 5.6, 5.2, 5.6, 5);
        for (double x : new double[]{-4, 0.4, 4}) {
            m.block(x, 3.6, -5.8, 1.6, 1.2, 0.5, 5);
        }
        m.disc(0, 0, 5.6, 5.2, 6.2, 4).disc(0, 0, 6.6, 6.2, 7.2, 3);
        for (double x : new double[]{-5, -2, 1.4, 4.4}) {
            m.block(x, 5.6, -6, 1.8, 0.9, 1.1, 3);
        }
        m.disc(0, 0, 5.8, 7.2, 9, 1).disc(0, 0, 5.2, 9, 10.6, 1).disc(0, 0, 3.8, 10.6, 11.6, 1);
        for (double[] s : new double[][]{{-3, 9.4, -4.3}, {0.2, 9.8, -5.2}, {3, 9.4, -4.4}, {-1.6, 11, -3.6}, {1.8, 11, -3.4}}) {
            m.block(s[0], s[1], s[2], 0.9, 0.6, 0.6, 6);
        }
        return m.plain(Material.COOKED_BEEF, 0.75).done();
    }

    /** A heap of yellow noodles in a blue bowl, red sauce and two meatballs on top, a fork in it. */
    private static Art spaghetti() {
        Model m = new Model("castle_food_spaghetti", 0x4B8DE6, 0x2F66B5, 0xFFE38A, 0xEDC255, 0xD9301F, 0x6E3A22, 0xD5DEE8, LEAF);
        m.disc(0, 0, 3.4, 0, 0.9, 1).disc(0, 0, 5.2, 0.9, 2.4, 0).disc(0, 0, 6.6, 2.4, 4.2, 0).ring(0, 0, 7, 5.6, 4.2, 5, 1);
        m.disc(0, 0, 5.8, 4.2, 6, 3).disc(0, 0, 4.9, 6, 7.8, 2).disc(0, 0, 3.6, 7.8, 9.4, 3);
        for (int i = 0; i < 6; i++) { // loose ends over the edge, and strands across
            double x = -5 + i * 2;
            double w = Math.sqrt(36 - x * x);
            m.block(x, i % 2 == 0 ? 2.6 : 3.4, -w - 0.7, 0.8, i % 2 == 0 ? 3.6 : 2.6, 0.7, i % 2 == 0 ? 2 : 3);
        }
        m.box(-4, 6.6, -4.7, 1, 7.3, -4.2, 3).box(0, 5.4, -5.6, 4.4, 6.1, -5, 2);
        m.disc(0, 0, 3.2, 9.4, 10.4, 4).block(-2.6, 7.6, -3.4, 1.8, 2.2, 1, 4).block(1.8, 8, -3.6, 1.6, 1.8, 1, 4);
        m.block(-1.4, 10.4, -0.8, 2.6, 2.3, 2.6, 5).block(1.7, 10.4, 0, 2.4, 2.1, 2.4, 5).block(0.2, 12.2, -0.6, 1, 0.6, 1, 7);
        m.box(3.4, 6, 1.4, 4.2, 15.4, 2.2, 6).box(2.8, 13, 1.3, 4.8, 13.8, 2.3, 6);
        return m.plain(Material.WHEAT, 0.75).done();
    }

    /** A teal fish swimming to the left, with half a lemon before its tail. */
    private static Art fish() {
        Model m = new Model("castle_food_fish", 0x3FB4C4, 0x2A8697, 0xD8F6F4, 0x7FD8DE, 0x1D1D26, WHITE, 0xFFE14D, 0xFFF9C2,
                0xF2C21E);
        m.disc(0, 0, 7.6, 0, 0.7, 5).ring(0, 0, 7.9, 7, 0.7, 1.1, 8);
        double[][] body = {{6.4, 3.4, 6}, {5, 2.2, 7.4}, {3.4, 1.4, 8.4}, {1.6, 1, 8.8}, {-0.4, 1.4, 8.4}, {-2.2, 2.2, 7.6},
                {-3.8, 3.2, 6.4}};
        for (double[] b : body) {
            m.box(b[0] - 1.9, b[1], -1.5, b[0], b[2], 1.5, 0).box(b[0] - 1.9, b[1] - 0.1, -1.7, b[0], b[1] + (b[2] - b[1]) * 0.36,
                    1.7, 2);
        }
        m.box(-8, 1.4, -0.8, -6.4, 8.6, 0.8, 1).box(-6.6, 2.6, -1, -5.6, 7.2, 1, 1); // its tail
        m.box(-1, 8.4, -0.7, 3.2, 9.8, 0.7, 1).box(0, 9.8, -0.6, 2.4, 10.6, 0.6, 1).box(0.6, 3.4, -2.2, 2.4, 5, -1.5, 1);
        m.wheel(4.4, 5.8, 0.9, -2, -1.5, 5).block(4.5, 5.5, -2.2, 0.8, 0.9, 0.3, 4);
        for (double[] c : new double[][]{{1.4, 6.4}, {-0.6, 6.8}, {-0.6, 5.2}, {-2.6, 5.8}}) {
            m.block(c[0], c[1], -1.75, 0.9, 0.6, 0.4, 3);
        }
        m.wheel(-3.4, 3.3, 2.6, -4.4, -3.4, 8).wheel(-3.4, 3.3, 2.1, -4.7, -4.4, 7).block(-3.4, 1.5, -4.9, 0.5, 3.6, 0.3, 6)
                .block(-3.4, 3.05, -4.9, 3.6, 0.5, 0.3, 6);
        return m.plain(Material.SALMON, 0.8).done();
    }

    /** A roast leg, fat and brown, on its white bone. */
    private static Art drumstick() {
        Model m = new Model("castle_food_drumstick", 0xB5601F, 0x8E4513, 0xE08E3C, 0xFFF8EA, 0xE8DBC2);
        for (int i = 0; i < 8; i++) { // leaning: the meat at the top left, the bone at the bottom right
            double r = new double[]{2.4, 3.6, 4.4, 4.8, 4.8, 4.4, 3.5, 2.2}[i];
            double x = -1 + i * 0.62;
            m.disc(x, 0, r, 4.4 + i * 1.25, 5.65 + i * 1.25, i < 3 ? 1 : 0);
        }
        m.block(3.4, 10, -4.4, 2.4, 2.2, 0.8, 2).block(1, 11.6, -4.2, 1.6, 1, 0.8, 2).block(0.6, 7.4, -4.6, 1.8, 0.9, 0.6, 1);
        m.block(-2.6, 3, 0, 2.4, 2.6, 2.4, 3).block(-3.8, 1.8, 0, 2.4, 2.4, 2.4, 4);
        m.ball(-6.2, 1.4, 0, 1.8, 3, 3, 3).ball(-4, 0, 0, 1.8, 2.8, 3, 3);
        return m.plain(Material.COOKED_CHICKEN, 0.75).done();
    }

    /** Five high on a white plate, syrup down the front, butter and a strawberry on top. */
    private static Art pancakes() {
        Model m = new Model("castle_food_pancakes", 0xF2C26B, 0xD6943A, 0x7A3E14, 0xFFF3A0, RED, WHITE, LEAF, 0x9A541C);
        m.disc(0, 0, 7, 0, 0.7, 5);
        double[] off = {0, 0.4, -0.4, 0.3, -0.2};
        for (int i = 0; i < 5; i++) {
            m.disc(off[i], 0, 5.4, 0.7 + i * 1.9, 1.9 + i * 1.9, 0).disc(off[i], 0, 5.1, 1.9 + i * 1.9, 2.6 + i * 1.9, 1);
        }
        m.disc(0, 0, 4.4, 10.2, 10.7, 2);
        for (double[] d : new double[][]{{-3, 5, 5.7, 4.6}, {-0.2, 3.2, 7.5, 5.7}, {2.6, 6.2, 4.5, 5}}) { // the syrup
            m.block(d[0], d[1], -d[3] - 0.3, 1.7, d[2], 0.8, d[0] == -0.2 ? 7 : 2);
        }
        m.block(-0.8, 10.7, -0.6, 3.4, 1.4, 3, 3).block(1.4, 12, 0, 2.4, 2, 2.4, 4).block(1.4, 14, 0, 1.6, 1, 1.6, 4)
                .block(1.4, 15, 0, 1.8, 0.5, 1.8, 6);
        return m.plain(Material.HAY_BLOCK, 0.6).done();
    }

    // ---- drinks -----------------------------------------------------------------------------------------------------------------

    /** A milk bottle with a cow's black patches, and a striped straw. */
    private static Art milk() {
        Model m = new Model("castle_food_milk", WHITE, 0xE3ECF6, 0x2E2A33, 0xFF6FA8, 0xFFB3D1);
        m.disc(0, 0, 3.7, 0, 0.8, 1).disc(0, 0, 4, 0.8, 8.4, 0).disc(0, 0, 3.2, 8.4, 9.6, 0).disc(0, 0, 2.3, 9.6, 11.2, 0)
                .ring(0, 0, 2.8, 1.7, 11.2, 12.4, 1);
        m.block(-1.7, 4.4, -4, 2.6, 2.6, 0.6, 2).block(-0.6, 5.4, -4.15, 1.6, 2.2, 0.6, 2).block(2.5, 1.6, -3.3, 2.1, 2.2, 1.2, 2)
                .block(1.9, 6.6, -3.8, 1.4, 1.2, 0.8, 2).block(-3.9, 1.6, -0.6, 1, 2, 2.2, 2);
        for (int i = 0; i < 5; i++) {
            m.block(0.6 + i * 0.25, 11 + i * 1.2, 0, 1, 1.2, 1, i % 2 == 0 ? 3 : 0);
        }
        m.block(2.8, 16.2, 0, 2.6, 1, 1, 3);
        return m.plain(Material.MILK_BUCKET, 0.7).done();
    }

    /** A wide low glass, orange all through, with a big slice of orange on its rim. */
    private static Art orangeJuice() {
        Model m = new Model("castle_food_orange_juice", 0xFF9A1F, 0xFFB648, 0xE4F6FF, 0xF07A0A, 0xFFD48A, WHITE, LEAF);
        m.disc(0, 0, 4.6, 0, 0.9, 2).disc(0, 0, 4.8, 0.9, 5.6, 0).disc(0, 0, 4.9, 5.6, 7.4, 1).ring(0, 0, 5.3, 4.4, 7.4, 8.6, 2);
        m.block(-1.8, 7.2, -1.4, 2.4, 1.6, 2.4, 5).block(-3.4, 2, -3.7, 0.7, 4.4, 0.5, 5);
        m.wheel(2.4, 10.6, 4.2, -2, -0.8, 3).wheel(2.4, 10.6, 3.6, -2.4, -2, 5).wheel(2.4, 10.6, 3.2, -2.7, -2.4, 0);
        for (double[] l : new double[][]{{0, 0, 0.5, 6}, {0, 0, 6, 0.5}}) {
            m.block(2.4, 10.6 - l[3] / 2, -2.95, l[2], l[3], 0.3, 4);
        }
        m.block(2.4, 14.6, -1.4, 2, 0.8, 1, 6);
        return m.plain(Material.PUMPKIN, 0.55).done();
    }

    /** A tall purple glass on a foot, a cloud of cream with blueberries and a cherry. */
    private static Art blueberryShake() {
        Model m = new Model("castle_food_blueberry_shake", 0x8A5BD6, 0xA880EA, 0xE4F6FF, WHITE, 0x3D3AA8, RED, 0x6B3FB8, 0xFFE07A);
        m.disc(0, 0, 3, 0, 0.7, 2).disc(0, 0, 0.9, 0.7, 2, 2).disc(0, 0, 2.2, 2, 4, 6).disc(0, 0, 2.7, 4, 7.2, 0)
                .disc(0, 0, 3.2, 7.2, 10.2, 1).ring(0, 0, 3.7, 2.9, 10.2, 11.2, 2);
        m.disc(0, 0, 3.4, 11.2, 12.8, 3).disc(0, 0, 2.5, 12.8, 14.2, 3).disc(0, 0, 1.4, 14.2, 15.2, 3);
        m.block(-2, 11.8, -2.6, 1.6, 1.6, 1.6, 4).block(1.7, 12, -2.6, 1.6, 1.6, 1.6, 4).block(-0.2, 13.4, -2.3, 1.4, 1.4, 1.2, 4);
        m.block(0, 15.2, 0, 2, 1.8, 2, 5).block(-1, 5, -2.8, 1.3, 1.3, 0.6, 4).block(1.2, 8, -3.3, 1.3, 1.3, 0.6, 4);
        m.box(2.2, 10.6, 0.8, 3, 18, 1.6, 7);
        return m.plain(Material.CHORUS_FRUIT, 0.7).done();
    }

    /** A wide clear cup of green tea on a saucer, with a handle and big leaves of mint. */
    private static Art mintTea() {
        Model m = new Model("castle_food_mint_tea", 0x86D66A, 0xB6EE9A, 0xE4F6FF, 0x2F9A4A, 0x57C268, WHITE, GOLD);
        m.disc(0, 0, 6.6, 0, 0.8, 5).ring(0, 0, 6.8, 6, 0.8, 1.3, 6);
        m.disc(0, 0, 3, 1, 2, 2).disc(0, 0, 4.4, 2, 4, 0).disc(0, 0, 5, 4, 6.8, 0).disc(0, 0, 5, 6.8, 7.6, 1)
                .ring(0, 0, 5.4, 4.5, 7.6, 8.6, 2);
        m.box(-7.8, 6.6, -0.6, -5, 7.6, 0.6, 2).box(-7.8, 3.4, -0.6, -6.9, 6.6, 0.6, 2).box(-7.4, 2.8, -0.6, -4.6, 3.6, 0.6, 2);
        m.block(-1.8, 7.8, -1.6, 3.4, 1, 2, 3).block(1.7, 8, -1.2, 3.2, 1, 2, 4).block(0, 8.8, 0, 2.2, 2.6, 0.8, 3)
                .block(-1.5, 9.8, 0, 2.4, 2, 0.7, 4).block(1.6, 10.2, 0, 2.4, 2, 0.7, 3).block(0, 11.4, 0, 1.6, 1.8, 0.7, 4);
        m.block(-2.8, 3.4, -4.4, 0.7, 3, 0.6, 5);
        return m.plain(Material.EXPERIENCE_BOTTLE, 0.7).done();
    }

    /** A pink ring standing up like a wheel, with icing, a wavy edge and sprinkles. */
    private static Art donut() {
        Model m = new Model("castle_food_donut", DOUGH, DOUGH_DARK, PINK, 0xFFB5D5, 0xFFF27A, 0x7FD6FF, 0x9BE27E, WHITE,
                0xB98BFF);
        m.hoop(0, 5.6, 5.4, 2, -1.2, 2, 0).hoop(0, 5.6, 5, 2.3, 2, 2.6, 1);
        m.hoop(0, 5.6, 4.7, 2.2, -2.2, -1.2, 2).hoop(0, 5.6, 4, 2.7, -2.6, -2.2, 3);
        for (double[] d : new double[][]{{-4.6, 8, 2}, {4.4, 3.4, 2}, {-3.4, 1.7, 2}, {3, 9.6, 2}}) { // icing runs over
            m.block(d[0], d[1] - 0.7, -1.4, 1.3, 1.5, 1.2, (int) d[2]);
        }
        double[][] sprinkles = {{-3.2, 7.6, 4}, {-1, 9, 5}, {1.9, 8.6, 7}, {3.4, 6.4, 8}, {3.2, 4, 4}, {0.9, 2.3, 6},
                {-1.7, 2.4, 7}, {-3.4, 4.6, 5}};
        boolean flat = false;
        for (double[] s : sprinkles) {
            m.block(s[0], s[1] - 0.3, -2.8, flat ? 1.3 : 0.6, flat ? 0.6 : 1.3, 0.5, (int) s[2]);
            flat = !flat;
        }
        return m.plain(Material.COOKIE, 0.65).done();
    }

    /** A purple case with pleats, three swirls of cream and glowing berries on top. */
    private static Art cupcake() {
        Model m = new Model("castle_food_cupcake", 0x8E5BD0, 0xB48AF0, 0xFFF1DA, 0xFFE3BC, 0xFF9D2E, 0xFFD25A, LEAF);
        m.disc(0, 0, 3, 0, 1.6, 0).disc(0, 0, 3.5, 1.6, 3.2, 0).disc(0, 0, 4, 3.2, 4.6, 0);
        for (double x : new double[]{-2.4, -0.8, 0.8, 2.4}) { // the pleats
            m.block(x, 0.2, 0, 0.7, 4.2, 6.6 + (Math.abs(x) < 1 ? 1.4 : 0), 1);
            m.block(0, 0.2, x, 6.6 + (Math.abs(x) < 1 ? 1.4 : 0), 4.2, 0.7, 1);
        }
        m.disc(0, 0, 4.7, 4.6, 6.4, 2).disc(0, 0, 4.1, 6.4, 7, 3).disc(0, 0, 3.6, 7, 8.6, 2).disc(0, 0, 2.9, 8.6, 9.1, 3)
                .disc(0, 0, 2.3, 9.1, 10.4, 2);
        m.glow(true).block(0, 10.4, 0, 2.4, 2.4, 2.4, 4).block(0, 12.8, 0, 1.4, 0.5, 1.4, 5);
        m.block(-3, 6.4, -2.6, 1.6, 1.6, 1.6, 4).block(2.9, 6.6, -2.4, 1.5, 1.5, 1.5, 4).glow(false);
        m.block(1.5, 11, -0.6, 1.6, 0.6, 1.2, 6);
        return m.plain(Material.GLOW_BERRIES, 0.7).done();
    }

    /** A round sponge of two layers with cream between, and whole strawberries on it. */
    private static Art shortcake() {
        Model m = new Model("castle_food_shortcake", 0xF5CF86, 0xDDA958, WHITE, RED, 0xB81C36, LEAF, 0xFFE9A8);
        m.disc(0, 0, 5, 0, 0.5, 1).disc(0, 0, 5, 0.5, 3, 0).disc(0, 0, 5.3, 3, 4.4, 2).disc(0, 0, 5, 4.4, 6.8, 0)
                .disc(0, 0, 5.3, 6.8, 8.2, 2);
        for (double x : new double[]{-3.4, -1.1, 1.2, 3.5}) { // strawberry slices peeking from the cream
            m.block(x, 2.9, Math.abs(x) > 2 ? -4 : -5, 1.5, 1.6, 0.9, 3);
        }
        for (double[] d : new double[][]{{-4.2, 5.9, -3.4}, {-1.6, 5.5, -5.2}, {2.2, 5.9, -5}}) { // cream runs down
            m.block(d[0], d[1], d[2], 1.4, 1.4, 0.7, 2);
        }
        for (double[] s : new double[][]{{-2.3, -1.2}, {2.3, -1.2}, {0, 2}}) {
            m.block(s[0], 8.2, s[1], 2.7, 1.9, 2.7, 3).block(s[0], 10.1, s[1], 1.8, 1.2, 1.8, 3)
                    .block(s[0], 11.3, s[1], 1.9, 0.5, 1.9, 5).block(s[0] - 0.6, 9, s[1] - 1.45, 0.4, 0.5, 0.3, 6)
                    .block(s[0] + 0.6, 9.4, s[1] - 1.45, 0.4, 0.5, 0.3, 6);
        }
        return m.plain(Material.CAKE, 0.7).done();
    }

    /** A cone with a criss-cross, a mint and a pink scoop, and a cherry. */
    private static Art iceCream() {
        Model m = new Model("castle_food_ice_cream", 0xE8B066, 0xB87A35, 0x9FE8CB, 0x74CFAC, 0xFF9CC6, 0xF67BB0, RED, LEAF,
                0x7A4A24);
        double[] r = {0.8, 1.4, 2, 2.6, 3.2};
        for (int i = 0; i < 5; i++) {
            m.block(0, i * 1.4, 0, r[i] * 2, 1.4, r[i] * 2, i % 2 == 0 ? 0 : 1);
        }
        m.disc(0, 0, 3.9, 6.6, 7.6, 0);
        m.ball(0, 7.4, 0, 4.4, 5.2, 4, 2).block(-3, 6.4, -2.6, 1.6, 1.4, 1.6, 2).block(2.8, 6.2, -2.8, 1.5, 1.6, 1.5, 3);
        m.ball(0, 11.6, 0, 3.5, 4.2, 4, 4).block(-2, 11, -2.4, 1.4, 1.2, 1.2, 5);
        for (double[] c : new double[][]{{-2.2, 9.6, -3.9}, {1.4, 8.8, -4.4}, {2.6, 10.4, -3.4}}) { // chips in the mint
            m.block(c[0], c[1], c[2], 0.8, 0.8, 0.6, 8);
        }
        m.block(0, 15.6, 0, 2, 1.9, 2, 6).block(0.4, 17.4, 0, 0.4, 1.4, 0.4, 7);
        return m.plain(Material.SNOWBALL, 0.65).done();
    }

    /** A slice standing up, brown at its edge, with a red jam heart. */
    private static Art toast() {
        Model m = new Model("castle_food_toast", 0xA8662A, 0xFFE2A6, 0xF6CC80, 0xD81E3F, 0xFF6E86, 0x8C1030);
        m.box(-4.6, 0, -1, 4.6, 7.4, 1.4, 0).box(-5.4, 7.4, -1, 5.4, 10.4, 1.4, 0).box(-4.4, 10.4, -1, 4.4, 11.4, 1.4, 0);
        m.box(-3.8, 0.8, -1.3, 3.8, 7.6, 1.7, 1).box(-4.6, 7.6, -1.3, 4.6, 9.8, 1.7, 1).box(-3.6, 9.8, -1.3, 3.6, 10.6, 1.7,
                1);
        for (double[] c : new double[][]{{-3.2, 1.6}, {3, 2.2}, {-3.6, 9}}) {
            m.block(c[0], c[1], -1.35, 0.7, 0.7, 0.3, 2);
        }
        m.box(-3, 6.4, -1.9, -0.4, 8.8, -1.2, 3).box(0.4, 6.4, -1.9, 3, 8.8, -1.2, 3).box(-0.4, 6.2, -1.9, 0.4, 7.9, -1.2, 3);
        m.box(-3, 5, -1.9, 3, 6.3, -1.2, 3).box(-2.1, 3.8, -1.9, 2.1, 5, -1.2, 3).box(-1.1, 2.6, -1.9, 1.1, 3.8, -1.2, 3)
                .box(-0.45, 1.8, -1.9, 0.45, 2.6, -1.2, 5);
        m.box(-2.4, 7.4, -2.1, -1.4, 8.3, -1.8, 4);
        return m.plain(Material.BREAD, 0.7).done();
    }

    /** Two round waffles leaning together, their squares facing you, with butter and syrup. */
    private static Art waffles() {
        Model m = new Model("castle_food_waffles", 0xF0B44A, 0xC77F22, 0x7A3E14, 0xFFF3A0, 0x9A541C, 0xFFD27A);
        m.wheel(1.6, 5.4, 5, 0.4, 1.8, 1).wheel(-0.6, 5.6, 5.5, -1.2, 0.4, 1);
        for (int i = -2; i <= 2; i++) { // the raised squares' bars
            double w = Math.sqrt(5.4 * 5.4 - 4.2 * i * i) * 0.98;
            m.box(-0.6 - w, 5.25 + i * 2.1, -2, -0.6 + w, 5.95 + i * 2.1, -1.2, 0);
            m.box(-0.95 + i * 2.1, 5.6 - w, -2.05, -0.25 + i * 2.1, 5.6 + w, -1.2, 5);
        }
        m.box(-3.9, 7.4, -2.5, 2.9, 9.6, -2, 2).box(-3.2, 5, -2.5, -1.9, 7.4, -2, 2).box(-0.4, 6, -2.5, 0.7, 7.4, -2, 2)
                .box(1.5, 3.6, -2.5, 2.7, 7.4, -2, 4).box(-2.6, 9.6, -2.5, 1.6, 10.4, -2, 2);
        m.box(-2, 7.6, -3.4, 0.8, 10.2, -2.5, 3);
        return m.plain(Material.PUMPKIN_PIE, 0.7).done();
    }

    /** A teal mug with a gold heart, cream and marshmallows on top. */
    private static Art hotChocolate() {
        Model m = new Model("castle_food_hot_chocolate", 0x2FB5B0, 0x1F8C8A, 0x6B3A1C, WHITE, 0xFFC9DC, GOLD, 0x8F5228);
        m.disc(0, 0, 3.8, 0, 0.8, 1).disc(0, 0, 4.3, 0.8, 7, 0).ring(0, 0, 4.5, 3.4, 7, 8.4, 1).disc(0, 0, 3.4, 7, 7.4, 2);
        m.box(4, 5.8, -0.7, 6.8, 7, 0.7, 0).box(5.8, 2.6, -0.7, 6.9, 5.8, 0.7, 0).box(4, 1.8, -0.7, 6.8, 2.8, 0.7, 0);
        m.block(-0.9, 4.2, -4.5, 1.5, 1.4, 0.6, 5).block(0.9, 4.2, -4.5, 1.5, 1.4, 0.6, 5).block(0, 3.2, -4.5, 3.3, 1.1, 0.6, 5)
                .block(0, 2.3, -4.5, 1.7, 0.9, 0.6, 5);
        m.disc(0, 0, 2.9, 7.2, 9.2, 3).disc(0, 0, 1.9, 9.2, 10.3, 3);
        m.block(-1.7, 8.4, -1.7, 1.9, 1.9, 1.9, 4).block(1.5, 8.8, -1.5, 1.8, 1.8, 1.8, 3).block(0.3, 10.3, 0.6, 1.8, 1.6, 1.8,
                4);
        m.block(-0.2, 9.9, -1.4, 0.9, 0.7, 0.9, 6);
        return m.plain(Material.BEETROOT_SOUP, 0.7).done();
    }

    /** A tall glass, pink below and yellow above, a slice of lemon on its rim, berries and a striped straw. */
    private static Art lemonade() {
        Model m = new Model("castle_food_lemonade", 0xF0508C, 0xFF86A8, 0xFFB98A, 0xFFE05A, 0xE4F6FF, 0xFFF9C8, 0xFFFFFF,
                0x5B3FC4, RED);
        m.disc(0, 0, 3.1, 0, 0.9, 4).disc(0, 0, 3, 0.9, 3.4, 0).disc(0, 0, 3.2, 3.4, 5.6, 1).disc(0, 0, 3.3, 5.6, 7.6, 2)
                .disc(0, 0, 3.4, 7.6, 9.4, 3).ring(0, 0, 3.8, 3, 9.4, 11, 4);
        m.block(0, 9.4, 0, 2.2, 1.2, 2.2, 6);
        m.wheel(3, 11, 2.6, -1.6, -0.6, 3).wheel(3, 11, 1.9, -1.9, -1.6, 5).block(3, 9.4, -2.05, 0.4, 3.2, 0.2, 3)
                .block(3, 10.8, -2.05, 3.2, 0.4, 0.2, 3);
        for (int i = 0; i < 5; i++) {
            m.block(-1.8, 9.4 + i * 1.3, 1, 0.9, 1.3, 0.9, i % 2 == 0 ? 8 : 6);
        }
        m.block(-1.4, 1.8, -3.1, 1.5, 1.5, 0.8, 7).block(1.3, 4, -3.3, 1.4, 1.4, 0.8, 7).block(-0.9, 6.4, -3.4, 1.3, 1.3, 0.8,
                8);
        return m.plain(Material.HONEY_BOTTLE, 0.7).done();
    }

    /** What a course waits under: a shining silver dome with a gold knob, on its own rim. */
    private static Art lid() {
        Model m = new Model("castle_lid", 0xC3CEDB, 0xE6EDF5, 0xA3B0C0, WHITE, GOLD, GOLD_LIGHT);
        m.disc(0, 0, 6.6, 0, 0.8, 2).disc(0, 0, 6.2, 0.8, 2.6, 0).disc(0, 0, 5.9, 2.6, 4.4, 1).disc(0, 0, 5.1, 4.4, 6, 0)
                .disc(0, 0, 3.9, 6, 7.2, 1).disc(0, 0, 2.3, 7.2, 8, 0);
        m.block(0, 8, 0, 1.2, 0.8, 1.2, 4).block(0, 8.8, 0, 2.2, 1.6, 2.2, 4).block(0, 10.4, 0, 1.2, 0.2, 1.2, 5);
        m.block(2.4, 2.2, -5.9, 1.2, 2, 0.6, 3).block(2.2, 4.6, -5, 1, 1, 0.6, 3); // it shines
        return m.plain(Material.IRON_BLOCK, 0, 0, 0, 0.76, 0.3, 0.76).plain(Material.IRON_BLOCK, 0, 0.3, 0, 0.5, 0.18, 0.5)
                .plain(Material.GOLD_BLOCK, 0, 0.48, 0, 0.14, 0.14, 0.14).done();
    }

    /** A feast in the menu: a gold star that is dark when its light is out (the lamp's star shines by itself). */
    private static Art menuStar() {
        Model m = new Model("castle_menu_star", 0xFFE14D, 0xFFC928, 0xFFF9D0);
        double[][] rows = {{0, 1.8, 1.4, 4.2}, {1.8, 3.8, 0, 3.8}, {3.8, 6, 0, 3}, {6, 8.2, 0, 6.6}, {8.2, 9.4, 0, 2.6}, {9.4, 11, 0, 1.6},
                {11, 12.6, 0, 0.7}};
        for (double[] r : rows) {
            m.box(r[2], r[0], -0.9, r[3], r[1], 0.9, 0).box(-r[3], r[0], -0.9, r[2] == 0 ? 0 : -r[2], r[1], 0.9, 0);
        }
        m.wheel(0, 6, 2.1, -1.3, -0.9, 2);
        return m.plain(Material.GOLD_BLOCK, 0, 0, 0, 0.32, 0.32, 0.06).done();
    }

    // ---- the tea set --------------------------------------------------------------------------------------------------------

    /** The round white teapot with a pink rose on its front, a gold rim and a gold knob. Also the tea party's sign. */
    private static Art teapot() {
        Model m = new Model("castle_teapot", WHITE, 0xF3E4F0, PINK, ROSE, GOLD, LEAF, GOLD_LIGHT, 0xFFC7DE);
        m.disc(0, 0, 3.4, 0, 0.9, 4);
        m.disc(0, 0, 4.6, 0.9, 2.2, 1).disc(0, 0, 5.7, 2.2, 4, 0).disc(0, 0, 6.1, 4, 6.6, 0).disc(0, 0, 5.7, 6.6, 8.2, 0)
                .disc(0, 0, 4.6, 8.2, 9.4, 0).disc(0, 0, 4.1, 9.4, 10, 4);
        m.disc(0, 0, 3.6, 10, 11, 7).disc(0, 0, 2.2, 11, 11.8, 7).block(0, 11.8, 0, 1.8, 1.7, 1.8, 4)
                .block(0, 13.5, 0, 1, 0.5, 1, 6);
        // the spout to the left, the handle to the right
        m.box(5.4, 3.2, -1.1, 7.6, 5.2, 1.1, 0).box(6.8, 4.4, -1, 8.8, 7, 1, 0).box(7.9, 6.6, -0.9, 9.8, 9, 0.9, 0)
                .box(7.8, 8.6, -1.1, 10.3, 9.5, 1.1, 4);
        m.box(-8.8, 7.4, -0.8, -5, 8.7, 0.8, 4).box(-9.4, 3.6, -0.8, -8.1, 7.8, 0.8, 4).box(-8.8, 2.8, -0.8, -5.2, 4, 0.8, 4);
        // a rose with two leaves
        m.wheel(0, 5.3, 2.1, -6.7, -6, 2).wheel(0, 5.3, 1.3, -7.1, -6.7, 3).block(0, 4.9, -7.3, 0.8, 0.8, 0.5, 6);
        m.block(-2.7, 3.9, -6.1, 1.7, 1, 0.8, 5).block(2.7, 3.9, -6.1, 1.7, 1, 0.8, 5);
        for (double x : new double[]{-3.6, 3.6}) {
            m.block(x, 6.8, -4.6, 0.9, 0.9, 0.6, 3);
        }
        return m.plain(Material.FLOWER_POT, 1.2).done();
    }

    private static int whose(String who, boolean dark) {
        return switch (who) {
            case "pink" -> dark ? 0xF0709F : 0xFFA9CB;
            case "blue" -> dark ? 0x4F9BE8 : 0x9CCBFF;
            default -> dark ? 0xE9DCE8 : WHITE;
        };
    }

    /** A plate with a gold rim. */
    private static Art plate(String who) {
        Model m = new Model("castle_plate_" + who, whose(who, false), whose(who, true), GOLD);
        m.disc(0, 0, 2.6, 0, 0.5, 1).disc(0, 0, 4.6, 0.5, 1, 0).ring(0, 0, 5.2, 4, 0.9, 1.4, 2).ring(0, 0, 3.2, 2.2, 1, 1.1,
                1);
        return m.plain(who.equals("pink") ? Material.PINK_CARPET : who.equals("blue") ? Material.LIGHT_BLUE_CARPET
                : Material.WHITE_CARPET, 0.6).done();
    }

    /** How high a dish stands on what lies at a place ({@code plate}, {@code bowl}...), drawn its own size (blocks). */
    public static double surface(String lies) {
        return switch (lies) {
            case "bowl" -> 1.2 / 16;
            case "doily" -> 0.6 / 16;
            case "dessert" -> 2.8 / 16;
            default -> 1.0 / 16;
        };
    }

    /** For the starters: a wide low bowl with a high rim. */
    private static Art bowl(String who) {
        Model m = new Model("castle_bowl_" + who, whose(who, false), whose(who, true), GOLD, WHITE);
        m.disc(0, 0, 2.8, 0, 0.5, 1).disc(0, 0, 4.4, 0.5, 1.2, 0).ring(0, 0, 5.3, 4.3, 1, 2.6, 0).ring(0, 0, 5.6, 4.5, 2.6, 3, 2);
        for (int i = 0; i < 8; i++) { // dots round it
            double a = Math.PI / 4 * i + Math.PI / 8;
            m.block(Math.sin(a) * 5.25, 1.5, Math.cos(a) * 5.25, 0.8, 0.7, 0.8, 1);
        }
        return m.plain(who.equals("pink") ? Material.PINK_CARPET : who.equals("blue") ? Material.LIGHT_BLUE_CARPET
                : Material.WHITE_CARPET, 0.66).done();
    }

    /** For the drinks: a lace doily with a little coaster on it. */
    private static Art doily(String who) {
        Model m = new Model("castle_doily_" + who, whose(who, false), whose(who, true), GOLD, WHITE);
        m.disc(0, 0, 4.6, 0, 0.25, 3).disc(0, 0, 3.1, 0.25, 0.6, who.equals("white") ? 1 : 0).ring(0, 0, 3.4, 2.9, 0.25, 0.75, 2);
        for (int i = 0; i < 16; i++) { // scallops, every other in its colour
            double a = Math.PI / 8 * i;
            m.block(Math.sin(a) * 4.9, 0, Math.cos(a) * 4.9, 1.5, 0.3, 1.5, i % 2 == 0 ? 1 : 3);
        }
        return m.plain(who.equals("pink") ? Material.PINK_CARPET : who.equals("blue") ? Material.LIGHT_BLUE_CARPET
                : Material.WHITE_CARPET, 0.5).done();
    }

    /** For the sweets: a dish on a foot, with a wavy edge. */
    private static Art dessert(String who) {
        Model m = new Model("castle_dessert_" + who, whose(who, false), whose(who, true), GOLD, WHITE);
        m.disc(0, 0, 3, 0, 0.6, 2).disc(0, 0, 1.3, 0.6, 2, 1).disc(0, 0, 4.7, 2, 2.8, 0);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 6 * i;
            m.block(Math.sin(a) * 4.9, 2.3, Math.cos(a) * 4.9, 1.7, i % 2 == 0 ? 1.3 : 0.9, 1.7, i % 2 == 0 ? 1 : 0);
        }
        return m.plain(Material.QUARTZ_BLOCK, 0, 0, 0, 0.2, 0.12, 0.2).plain(who.equals("pink") ? Material.PINK_CARPET
                : who.equals("blue") ? Material.LIGHT_BLUE_CARPET : Material.WHITE_CARPET, 0, 0.1, 0, 0.6, 0.6, 0.6).done();
    }

    /** For the feast: a golden plate under a small one, with gems round its rim. */
    private static Art feast(String who) {
        Model m = new Model("castle_feast_" + who, whose(who, false), whose(who, true), GOLD, GOLD_LIGHT, ROSE, 0x5AA9FF);
        m.disc(0, 0, 5.4, 0, 0.5, 2).ring(0, 0, 5.8, 4.9, 0.4, 1, 3).disc(0, 0, 4.1, 0.5, 1, 0).ring(0, 0, 4.4, 3.7, 0.9, 1.2, 1);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            m.block(Math.sin(a) * 5.3, 1, Math.cos(a) * 5.3, 0.9, 0.5, 0.9, i % 2 == 0 ? 4 : 5);
        }
        return m.plain(Material.YELLOW_CARPET, 0, 0, 0, 0.72, 0.7, 0.72).plain(who.equals("pink") ? Material.PINK_CARPET
                : who.equals("blue") ? Material.LIGHT_BLUE_CARPET : Material.WHITE_CARPET, 0, 0.03, 0, 0.5, 0.6, 0.5).done();
    }

    /** What one sits on where the game has no cushions of its own: as wide and as high as those are. */
    private static Art seat(String who) {
        Model m = new Model("castle_cushion_" + who, whose(who, false), whose(who, true), GOLD, who.equals("white") ? 0xFFC9DE : WHITE);
        m.box(-7, 0, -7, 7, 0.4, 7, 1).box(-7.7, 0.4, -7.7, 7.7, 1.7, 7.7, 0).box(-7.9, 1.7, -7.9, 7.9, 2.2, 7.9, 3)
                .box(-7.6, 2.2, -7.6, 7.6, 3.3, 7.6, 0).box(-6.6, 3.3, -6.6, 6.6, 4, 6.6, 0);
        for (double x : new double[]{-7.4, 7.4}) {
            for (double z : new double[]{-7.4, 7.4}) {
                m.block(x, 1.2, z, 1.1, 1.5, 1.1, 2);
            }
        }
        m.block(0, 3.9, 0, 1.6, 0.2, 1.6, 2);
        return m.plain(who.equals("pink") ? Material.PINK_WOOL : who.equals("blue") ? Material.LIGHT_BLUE_WOOL : Material.WHITE_WOOL,
                0, 0, 0, 0.96, 0.25, 0.96).done();
    }

    /** A cup of tea on a saucer. */
    private static Art cup(String who) {
        Model m = new Model("castle_cup_" + who, whose(who, false), whose(who, true), GOLD, 0xB5652B, 0xD98A4A);
        m.disc(0, 0, 3.4, 0, 0.5, 1).disc(0, 0, 1.5, 0.5, 1, 2).disc(0, 0, 2.1, 1, 2, 0).ring(0, 0, 2.7, 1.9, 2, 4.6, 0)
                .disc(0, 0, 1.95, 2, 4, 3).ring(0, 0, 2.8, 2, 4.6, 5, 2).block(-0.5, 4, -0.3, 1.2, 0.1, 0.8, 4);
        m.box(-4.4, 3.4, -0.4, -2.4, 4.1, 0.4, 2).box(-4.6, 2, -0.4, -3.9, 3.8, 0.4, 2).box(-4.4, 1.7, -0.4, -2.2, 2.3, 0.4,
                2);
        return m.plain(Material.BOWL, 0.4).done();
    }

    /** Three tiers with little cakes and berries, a gold stem and a heart on top. */
    private static Art cakeStand() {
        Model m = new Model("castle_cake_stand", WHITE, GOLD, 0xFFC4DC, PINK, RED, 0xB48AF0, 0x9BE2C4, 0x7A4522, LEAF);
        m.disc(0, 0, 2.6, 0, 0.7, 1).block(0, 0.7, 0, 1, 17, 1, 1);
        m.disc(0, 0, 6.8, 2.6, 3.2, 0).ring(0, 0, 7.2, 6.4, 3, 3.6, 1).disc(0, 0, 4.9, 9, 9.6, 0).ring(0, 0, 5.3, 4.5, 9.4, 10,
                1).disc(0, 0, 3.1, 14.4, 15, 0).ring(0, 0, 3.5, 2.7, 14.8, 15.3, 1);
        int n = 0;
        int[] tops = {3, 5, 6};
        for (int i = 0; i < 8; i++) { // little cakes round the lowest plate
            double a = Math.PI / 4 * i + Math.PI / 8;
            double x = Math.sin(a) * 4.7;
            double z = Math.cos(a) * 4.7;
            m.block(x, 3.2, z, 2.2, 1.6, 2.2, n % 2 == 0 ? 7 : 2).block(x, 4.8, z, 1.9, 0.9, 1.9, tops[n % 3])
                    .block(x, 5.7, z, 0.8, 0.7, 0.8, 4);
            n++;
        }
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * 2 / 5 * i;
            double x = Math.sin(a) * 3.1;
            double z = -Math.cos(a) * 3.1;
            m.block(x, 9.6, z, 1.9, 1.5, 1.9, i % 2 == 0 ? 5 : 3).block(x, 11.1, z, 1.2, 0.6, 1.2, 0);
        }
        for (double[] s : new double[][]{{-1.6, -1}, {1.6, -1}, {0, 1.8}}) {
            m.block(s[0], 15, s[1], 1.5, 1.5, 1.5, 4).block(s[0], 16.5, s[1], 1, 0.4, 1, 8);
        }
        m.block(-0.9, 19, 0, 1.3, 1.3, 1, 3).block(0.9, 19, 0, 1.3, 1.3, 1, 3).block(0, 18.2, 0, 2.4, 1.2, 1, 3)
                .block(0, 17.5, 0, 1, 0.8, 1, 3);
        return m.plain(Material.QUARTZ_PILLAR, 0, 0, 0, 0.12, 0.95, 0.12).plain(Material.CAKE, 0, 0.12, 0, 0.6, 0.6, 0.6)
                .plain(Material.CAKE, 0, 0.6, 0, 0.45, 0.45, 0.45).done();
    }

    /** A gold branch with three pink candles, out or burning. */
    private static Art candle(boolean lit) {
        Model m = new Model(lit ? "castle_candles_lit" : "castle_candles", GOLD, GOLD_DARK, 0xFFB3D1, WHITE, 0xFFC93A, 0xFFF6C0,
                0x5A4632);
        m.disc(0, 0, 2.6, 0, 0.8, 1).disc(0, 0, 1.6, 0.8, 1.5, 0).block(0, 1.5, 0, 1, 6, 1, 0);
        m.box(-4.4, 5, -0.4, 4.4, 5.8, 0.4, 0);
        for (double x : new double[]{-4.2, 0, 4.2}) {
            double y = x == 0 ? 7.5 : 5.8;
            m.block(x, y, 0, 2, 0.6, 2, 1).block(x, y + 0.6, 0, 1.3, 4, 1.3, 2).block(x + 0.5, y + 3.2, -0.5, 0.5, 1.6, 0.5, 3);
            m.block(x, y + 4.6, 0, 0.3, 0.7, 0.3, 6);
            if (lit) {
                m.glow(true).block(x, y + 5.1, 0, 0.9, 1.4, 0.9, 4).block(x, y + 5.4, 0, 0.5, 1.8, 0.5, 5).glow(false);
            }
        }
        return m.plain(Material.PINK_CANDLE, 0.7).done();
    }

    /** Her own cake: a tall pink one with a crown of cream, {@code slices} of its three thirds left. */
    private static Art cake(int slices) {
        Model m = new Model("castle_cake_" + slices, 0xFF9CC8, 0xF6CF8C, WHITE, RED, 0xFFE27A, LEAF, 0xFFC5DF);
        double r = 6;
        double to = slices == 3 ? r : slices == 2 ? 2 : -2; // it is eaten from the right
        for (int i = 0; i < 12; i++) { // strips across, each a third's worth or less
            double x0 = -r + i;
            double x1 = x0 + 1;
            if (x0 >= to) {
                break;
            }
            double mid = (x0 + x1) / 2;
            double w = Math.sqrt(r * r - mid * mid);
            boolean cut = x1 >= to && slices < 3;
            m.box(x0, 0.6, -w, x1, 7.6, w, cut ? 1 : 0).box(x0, 7.6, -w, x1, 8.4, w, 6);
            if (cut) {
                m.box(x1, 3.6, -w, x1 + 0.1, 4.6, w, 2);
            } else {
                m.box(x0, 3.5, -w - 0.25, x1, 4.5, -w, i % 2 == 0 ? 2 : 4).box(x0, 3.5, w, x1, 4.5, w + 0.25, 2);
            }
            m.box(x0, i % 2 == 0 ? 6.4 : 7, -w - 0.35, x1, 8.4, -w, 2);
        }
        m.disc(0, 0, 6.8, 0, 0.6, 2);
        for (double[] s : new double[][]{{-4, 0}, {0, -3.6}, {0, 3.6}, {4, 0}, {0, 0}}) {
            if (s[0] + 1 <= to) {
                m.block(s[0], 8.4, s[1], 2.2, 1, 2.2, 2).block(s[0], 9.4, s[1], 1.6, 1.5, 1.6, 3).block(s[0], 10.9, s[1], 1,
                        0.4, 1, 5);
            }
        }
        return m.plain(Material.CAKE, slices == 3 ? 0.9 : slices == 2 ? 0.7 : 0.5).done();
    }

    /** A round cloth over the whole table, with a white lace edge and hearts, drawn a third of its size. */
    private static Art cloth(String colour) {
        int c = switch (colour) {
            case "mint" -> 0xA9ECCB;
            case "peach" -> 0xFFC08A;
            default -> 0xFFB6D6;
        };
        Model m = new Model("castle_cloth_" + colour, c, CastleArt.shade(c, 0.86), WHITE, ROSE);
        m.disc(0, 0, 13, 0, 0.3, 0).ring(0, 0, 14.2, 12.9, 0, 0.25, 2);
        m.ring(0, 0, 11.6, 11, 0.3, 0.4, 2).disc(0, 0, 4, 0.3, 0.4, 1).ring(0, 0, 4.6, 4, 0.3, 0.42, 2);
        for (int i = 0; i < 24; i++) { // the scallops, hanging a little over the edge
            double a = Math.PI / 12 * i;
            m.block(Math.sin(a) * 14, -0.7, Math.cos(a) * 14, 1.5, 0.95, 1.5, i % 2 == 0 ? 2 : 0);
        }
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            double x = Math.sin(a) * 8;
            double z = Math.cos(a) * 8;
            m.block(x - 0.45, 0.3, z - 0.4, 0.8, 0.12, 0.8, 3).block(x + 0.45, 0.3, z - 0.4, 0.8, 0.12, 0.8, 3)
                    .block(x, 0.3, z + 0.3, 1, 0.12, 0.7, 3);
        }
        Material carpet = switch (colour) {
            case "mint" -> Material.LIME_CARPET;
            case "peach" -> Material.ORANGE_CARPET;
            default -> Material.PINK_CARPET;
        };
        double third = 1 / CLOTH_SCALE;
        return m.plain(carpet, 0, 0, 0, 5 * third, 0.4, 3 * third).plain(carpet, 0, 0, 2 * third, 3 * third, 0.4, third)
                .plain(carpet, 0, 0, -2 * third, 3 * third, 0.4, third).done();
    }

    /** How much bigger than its model a cloth is drawn: the table is five blocks across. */
    public static final double CLOTH_SCALE = 2.75;

    // ---- the guests' things ---------------------------------------------------------------------------------------------------

    private static Model cloud(String name) {
        Model m = new Model(name, WHITE, 0xEAF1FF, 0xD9E4FA, 0x9AA8BA, 0xC9D4E0, GOLD);
        m.box(-9, 6, -0.6, 9, 13, 1.4, 0).box(-7.5, 4.6, -0.6, 7.5, 6, 1.4, 1).box(-11, 7.4, -0.5, -9, 11.6, 1.3, 0)
                .box(9, 7.4, -0.5, 11, 11.6, 1.3, 0);
        m.box(-7.8, 13, -0.6, -1.6, 15.4, 1.4, 0).box(-6.4, 15.4, -0.5, -2.6, 16.8, 1.3, 0).box(-1.6, 13, -0.5, 1.4, 14.4,
                1.3, 0).box(1.4, 13, -0.6, 7.6, 16, 1.4, 0).box(2.8, 16, -0.5, 6.2, 17.2, 1.3, 0);
        m.box(-8.6, 6.4, 1.4, 8.6, 12.6, 2.2, 2); // its shaded back, so it is as good from behind
        m.block(0, 2.4, 0.4, 3, 1.6, 1.6, 0).block(0, 0.4, 0.4, 1.8, 1.2, 1.4, 0); // the little puffs under it
        return m;
    }

    /** The cloud a wish floats in: the food is drawn in front of it. */
    private static Art wish() {
        return cloud("castle_wish").plain(Material.WHITE_WOOL, 0, 0.3, 0.03, 1.1, 0.8, 0.12).plain(Material.WHITE_WOOL, 0,
                0.05, 0.03, 0.15, 0.15, 0.1).done();
    }

    /** The cloud when the wish is shut: a little lid for each of {@code n} dishes. */
    private static Art wishLids(int n) {
        Model m = cloud("castle_wish_lids_" + n);
        for (int i = 0; i < n; i++) {
            double k = n == 1 ? 1.5 : n == 2 ? 1.25 : 1;
            double x = (i - (n - 1) / 2.0) * 5.6 * k;
            double[][] parts = {{-2.6, 0, 2.6, 0.8, 1.5, 3}, {-2.3, 0.8, 2.3, 2.4, 1.3, 4}, {-1.7, 2.4, 1.7, 3.4, 1.3, 4},
                    {-0.9, 3.4, 0.9, 4, 1.3, 4}, {-0.6, 4, 0.6, 5, 1.4, 5}, {0.7, 1.1, 1.4, 2.2, 1.45, 0}};
            for (double[] q : parts) {
                m.box(x + q[0] * k, 7 + q[1] * k, -q[4], x + q[2] * k, 7 + q[3] * k, -0.6, (int) q[5]);
            }
        }
        m.plain(Material.WHITE_WOOL, 0, 0.3, 0.03, 1.1, 0.8, 0.12);
        for (int i = 0; i < n; i++) {
            m.plain(Material.IRON_BLOCK, (i - (n - 1) / 2.0) * 0.32, 0.5, -0.08, 0.26, 0.2, 0.1);
        }
        return m.done();
    }

    /** A guest's tiny crown. */
    private static Art crown() {
        Model m = new Model("castle_crown", GOLD, GOLD_DARK, GOLD_LIGHT, ROSE, 0x5AA9FF);
        m.ring(0, 0, 4, 3, 0, 2, 0).ring(0, 0, 4.2, 3, 0, 0.6, 1);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            m.block(Math.sin(a) * 3.5, 2, -Math.cos(a) * 3.5, 1.1, 1.8, 1.1, 0).block(Math.sin(a) * 3.5, 3.8,
                    -Math.cos(a) * 3.5, 0.8, 0.8, 0.8, i % 2 == 0 ? 3 : 4);
        }
        return m.plain(Material.GOLD_NUGGET, 0.5).done();
    }

    /** What a small guest has on its stool besides, to look over the table. */
    private static Art cushion() {
        Model m = new Model("castle_cushion", 0xFF8FBE, 0xFFB3D1, GOLD, 0xE86FA4);
        m.box(-5.4, 0.4, -5.4, 5.4, 4, 5.4, 0).box(-4.6, 4, -4.6, 4.6, 4.8, 4.6, 1).box(-4.6, 0, -4.6, 4.6, 0.4, 4.6, 3)
                .box(-5.7, 1.9, -5.7, 5.7, 2.5, 5.7, 2);
        for (double x : new double[]{-5.5, 5.5}) {
            for (double z : new double[]{-5.5, 5.5}) {
                m.block(x, 1.3, z, 1.5, 1.8, 1.5, 2);
            }
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.7, 0.3, 0.7).done();
    }
}
