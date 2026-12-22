package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * The tea party's models: the eight foods, the tea set, the table cloths, the wish clouds and the guests' crowns. Every
 * food is as wide as it is high and shows its best side to the front, since it is looked at on the sideboard, in a
 * wish cloud and in a hand. Two foods never share a colour and a shape: somebody who can't read tells them apart from
 * across the room, in the pack's look and in the plain one.
 */
public final class CastleTeaArt {

    /** The cloths, a new one each party. */
    public static final List<String> CLOTHS = List.of("pink", "lilac", "mint", "sky", "lemon");
    /** Whose plate and cup it is: a guest's, the first player's, the second's. */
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
        List<Art> out = new ArrayList<>(List.of(donut(), cupcake(), shortcake(), iceCream(), toast(), waffles(),
                hotChocolate(), lemonade(), teapot(), cakeStand(), candle(false), candle(true), cake(3), cake(2),
                cake(1), wish(), wishShut(), crown(), chair(), cushion()));
        for (String c : CLOTHS) {
            out.add(cloth(c));
        }
        for (String w : WHOSE) {
            out.add(plate(w));
            out.add(cup(w));
        }
        return out;
    }

    // ---- the foods ---------------------------------------------------------------------------------------------------------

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
            case "lilac" -> 0xCDB0FF;
            case "mint" -> 0xA9ECCB;
            case "sky" -> 0xAEDCFF;
            case "lemon" -> 0xFFEFA0;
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
            case "lilac" -> Material.MAGENTA_CARPET;
            case "mint" -> Material.LIME_CARPET;
            case "sky" -> Material.LIGHT_BLUE_CARPET;
            case "lemon" -> Material.YELLOW_CARPET;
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
        Model m = new Model(name, WHITE, 0xEAF1FF, 0xD9E4FA, 0xFFC9DF, ROSE);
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

    /** The cloud when the wish has closed: three pink dots, tap to see it again. */
    private static Art wishShut() {
        Model m = cloud("castle_wish_shut");
        for (double x : new double[]{-5, 0, 5}) {
            m.wheel(x, 9.6, 1.6, -1.4, -0.6, 4).block(x - 0.4, 9.9, -1.6, 0.8, 0.8, 0.3, 3);
        }
        return m.plain(Material.WHITE_WOOL, 0, 0.3, 0.03, 1.1, 0.8, 0.12).plain(Material.PINK_WOOL, -0.3, 0.6, -0.08, 0.15,
                0.15, 0.1).plain(Material.PINK_WOOL, 0, 0.6, -0.08, 0.15, 0.15, 0.1).plain(Material.PINK_WOOL, 0.3, 0.6, -0.08,
                0.15, 0.15, 0.1).done();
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

    /** What a small guest sits on, to look over the table. */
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

    /** "Sit here": a little pink chair with a gold heart, over a stool nobody has. */
    private static Art chair() {
        Model m = new Model("castle_chair", 0xFF9CC8, 0xD9A066, 0xB47A42, GOLD, 0xFFC5DF);
        for (double[] l : new double[][]{{-3.6, -3}, {3.6, -3}, {-3.6, 3}, {3.6, 3}}) {
            m.block(l[0], 0, l[1], 1.2, 4, 1.2, 2);
        }
        m.box(-4.4, 4, -3.8, 4.4, 5, 3.8, 1).box(-3.8, 5, -3.2, 3.8, 6.2, 3, 0).box(-4.4, 5, 2.8, 4.4, 13, 3.9, 1)
                .box(-3.2, 6.6, 2.3, 3.2, 12, 2.9, 4).box(-2.6, 13, 2.8, 2.6, 14.2, 3.9, 1);
        m.block(-0.9, 9.6, 2, 1.4, 1.4, 0.6, 3).block(0.9, 9.6, 2, 1.4, 1.4, 0.6, 3).block(0, 8.7, 2, 2.6, 1, 0.6, 3)
                .block(0, 7.9, 2, 1.1, 0.9, 0.6, 3);
        return m.plain(Material.CHERRY_STAIRS, 0.7).done();
    }
}
