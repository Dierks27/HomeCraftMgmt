package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * The evening's models ({@link CastleArt} says how to add one): the garden's singing flowers, their sprout and the dark
 * shape of the one that is missing from a bed, the golden rose bush, the clouds the animals ride on, the big present and its lid, and the five gifts of the
 * tower room (a music box and its dancer, a kitten's basket, a lamp of stars, a rocking horse, a snow globe).
 */
public final class CastleEveningArt {

    /** The flowers of the garden, in the order of their letters. */
    public static final List<String> FLOWERS = List.of("sunflower", "daisy", "tulip", "rose", "violet", "poppy", "cornflower");

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int INK = 0x3A2A4C;
    private static final int LEAF = 0x5DB548;
    private static final int LEAF_DARK = 0x478F38;
    private static final int CHEEK = 0xFF8FBE;
    /** What is missing, in the same two colours as the tiara's dark places. */
    private static final int SHAPE = 0x6E5F88;
    private static final int SHAPE_DARK = 0x584A72;

    private CastleEveningArt() {
    }

    static List<Art> all() {
        List<Art> out = new ArrayList<>();
        for (String f : FLOWERS) {
            out.add(flower(f));
        }
        out.addAll(List.of(dark(), sprout(), goldenBush(), cloud(), box(), lid(), musicBox(), dancer(), basket(), starLamp(), star(),
                rockingHorse(), snowGlobe()));
        return out;
    }

    // ---- the flowers -----------------------------------------------------------------------------------------------------------

    /** {@code castle_flower_<kind>}: a flower of the garden, with a face, on its stalk. */
    public static String flower(int n) {
        return "castle_flower_" + FLOWERS.get(n);
    }

    /** What grows in the garden is a flower for whoever has no pack too, each its own. */
    private static Material plainFlower(String kind) {
        return switch (kind) {
            case "sunflower" -> Material.SUNFLOWER;
            case "daisy" -> Material.OXEYE_DAISY;
            case "tulip" -> Material.PINK_TULIP;
            case "rose" -> Material.POPPY;
            case "violet" -> Material.ALLIUM;
            case "poppy" -> Material.ORANGE_TULIP;
            default -> Material.CORNFLOWER;
        };
    }

    /** Colours: petal, petal behind, heart, face's ink, cheeks, leaf, dark leaf, glint. */
    private static Art flower(String kind) {
        int[] c = switch (kind) {
            case "sunflower" -> new int[]{0xFFC928, 0xF29E1B, 0xA9672F};
            case "daisy" -> new int[]{WHITE, 0xFFD9E8, 0xFFD83D};
            case "tulip" -> new int[]{0xFF7FB2, 0xE85494, 0xFFB3D1};
            case "rose" -> new int[]{0xF0405F, 0xC4213F, 0xFF8096};
            case "violet" -> new int[]{0xA06BE8, 0x7C46C9, 0xF3D34A};
            case "poppy" -> new int[]{0xFF8A3C, 0xE8641C, 0xFFC27A};
            default -> new int[]{0x4F9BF5, 0x2F74D6, 0xCDE6FF};
        };
        Model m = new Model("castle_flower_" + kind, c[0], c[1], c[2], INK, CHEEK, LEAF, LEAF_DARK, WHITE);
        m.block(0, 0, 0.4, 1.3, 9.5, 1.3, 5);
        m.box(0.6, 1.6, -0.6, 3.2, 2.8, 1.2, 6).box(3.2, 2.6, -0.6, 5.2, 3.8, 1.2, 5);
        m.box(-3.2, 3.2, -0.6, -0.6, 4.4, 1.2, 6).box(-5.2, 4.2, -0.6, -3.2, 5.4, 1.2, 5);
        double y = 13;
        switch (kind) {
            case "sunflower" -> {
                petals(m, 12, y, 4.9, 1.5, 0, 1);
                m.wheel(0, y, 4, -1.4, 0.9, 2);
            }
            case "daisy" -> {
                petals(m, 8, y, 4.3, 2, 0, 1);
                m.wheel(0, y, 3.4, -1.4, 0.9, 2);
            }
            case "violet", "poppy", "cornflower" -> {
                int n = kind.equals("cornflower") ? 9 : 5;
                petals(m, n, y, 3.8, n == 5 ? 3 : 2, 0, 1);
                m.wheel(0, y, 3.4, -1.4, 0.9, kind.equals("violet") ? 2 : 0);
                if (!kind.equals("violet")) {
                    m.wheel(0, y, 3.1, -1.5, -1.4, 2);
                }
            }
            case "rose" -> { // round, a petal over the other
                m.wheel(0, y, 5.4, -0.8, 1.8, 1).wheel(-1.5, y + 1.4, 3.6, -1.3, -0.8, 0).wheel(1.7, y + 1, 3.4, -1.4, -0.8, 0)
                        .wheel(0, y - 1.4, 3.9, -1.5, -0.8, 0).wheel(0, y - 0.1, 3.3, -1.6, -1.5, 2);
            }
            default -> { // a tulip's cup, three points up
                m.box(-2, y - 5.4, -0.9, 2, y - 4.4, 1.7, 1).box(-3.6, y - 4.4, -1.1, 3.6, y - 3, 2, 1);
                for (int side = -1; side <= 1; side += 2) { // the outer petals
                    m.box(side * 2.6, y - 3, -0.9, side * 4.9, y + 3, 1.9, 1).box(side * 2.6, y + 3, -0.7, side * 4.7, y + 4.6, 1.7, 1)
                            .box(side * 3.2, y + 4.6, -0.4, side * 4.4, y + 5.7, 1.4, 1);
                }
                m.box(-3.4, y - 3, -1.3, 3.4, y + 2.6, 0.6, 0).box(-2.5, y + 2.6, -1.3, 2.5, y + 4.4, 0.6, 0)
                        .box(-1.4, y + 4.4, -1.3, 1.4, y + 5.8, 0.6, 0).box(-0.6, y + 5.8, -1.3, 0.6, y + 6.8, 0.6, 2);
            }
        }
        face(m, y, kind.equals("tulip") ? -1.3 : -1.6);
        return m.plain(plainFlower(kind), 0.95).done();
    }

    /** A ring of round petals, every other one a little behind. */
    private static void petals(Model m, int n, double y, double far, double r, int front, int behind) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 / n * i;
            boolean f = i % 2 == 0;
            m.wheel(Math.sin(a) * far, y + Math.cos(a) * far, r, (f ? -0.9 : -0.6) - i * 0.02, 0.7, f ? front : behind);
        }
    }

    /** Two eyes with a glint, a smile, two cheeks. */
    private static void face(Model m, double y, double z) {
        for (double x : new double[]{-1.35, 1.35}) {
            m.block(x, y - 0.1, z - 0.15, 0.95, 1.5, 0.4, 3).block(x - 0.18, y + 0.75, z - 0.38, 0.36, 0.4, 0.2, 7);
            m.block(x * 1.85, y - 1.1, z - 0.1, 0.9, 0.7, 0.3, 4);
        }
        m.box(-0.8, y - 1.8, z - 0.32, 0.8, y - 1.25, z, 3).box(-1.35, y - 1.4, z - 0.32, -0.8, y - 0.85, z, 3)
                .box(0.8, y - 1.4, z - 0.32, 1.35, y - 0.85, z, 3);
    }

    /** The dark shape of a flower: one is missing here. */
    private static Art dark() {
        Model m = new Model("castle_flower_dark", SHAPE, SHAPE_DARK);
        m.block(0, 0, 0.4, 1.3, 9.5, 1.3, 1).box(0.6, 1.8, -0.4, 4.4, 3, 1, 1).box(-4.4, 3.4, -0.4, -0.6, 4.6, 1, 1);
        petals(m, 8, 13, 4.3, 2, 0, 0);
        m.wheel(0, 13, 3.4, -1.2, 0.8, 1);
        return m.plain(Material.WITHER_ROSE, 0.9).done();
    }

    /** Two leaves out of the ground. */
    private static Art sprout() {
        Model m = new Model("castle_sprout", LEAF, LEAF_DARK, 0x8A5A38, 0xA9744C, 0x9BE28C);
        m.disc(0, 0, 5, 0, 1.2, 2).disc(0, 0, 3.2, 1.2, 2.1, 3).block(0, 2.1, 0, 1.2, 4.2, 1.2, 1);
        m.box(0.4, 5.6, -1.4, 3, 6.6, 1.4, 0).box(2.4, 6.4, -1.8, 5.2, 7.4, 1.8, 0).box(4.6, 7.2, -1, 6, 8, 1, 4);
        m.box(-3, 5.6, -1.4, -0.4, 6.6, 1.4, 0).box(-5.2, 6.4, -1.8, -2.4, 7.4, 1.8, 0).box(-6, 7.2, -1, -4.6, 8, 1, 4);
        return m.plain(Material.SHORT_GRASS, 0.6).done();
    }

    /** A round bush of golden roses, for a garden that was in bloom from end to end. */
    private static Art goldenBush() {
        Model m = new Model("castle_golden_rose", 0x4F9E47, 0x6FBF57, GOLD, GOLD_DARK, GOLD_LIGHT, 0xFFF6D6, 0xF7F2F4, 0xE86FA4);
        // a white pot with a pink rim
        m.box(-4.4, 0, -4.4, 4.4, 3.8, 4.4, 6).box(-5.2, 3.8, -5.2, 5.2, 5.4, 5.2, 7);
        m.disc(0, 0, 5.4, 5.4, 7.4, 0).disc(0, 0, 7, 7.4, 10, 1).disc(0, 0, 7.6, 10, 13.4, 0).disc(0, 0, 6.8, 13.4, 16, 1)
                .disc(0, 0, 5, 16, 18.2, 0).disc(0, 0, 2.8, 18.2, 19.6, 1);
        double[][] at = {{-3.4, 10.2, -6.6}, {3.4, 11.6, -7}, {-0.6, 15.6, -6.4}, {5.2, 16.4, -3.8}, {-5.2, 16.2, -4.2},
                {2.2, 11, 6.8}, {-3.4, 13.6, 6.8}, {3.6, 16.6, 4.6}};
        m.glow(true);
        for (double[] p : at) { // a rose, to the front or to the back: a dark round, a gold one, a light heart
            double out = Math.signum(p[2]);
            m.wheel(p[0], p[1], 2.4, p[2] - 0.8, p[2] + 0.8, 3).wheel(p[0], p[1], 1.7, p[2] + out * 0.8, p[2] + out * 1.4, 2)
                    .wheel(p[0], p[1], 0.8, p[2] + out * 1.4, p[2] + out * 1.9, 4);
        }
        for (int side = -1; side <= 1; side += 2) { // and one to each side
            m.block(side * 7.4, 9.6, 1.2, 1.6, 2.6, 4.4, 3).block(side * 7.4, 8.7, 1.2, 1.6, 4.4, 2.6, 3)
                    .block(side * 8, 9.6, 1.2, 1.6, 2.6, 2.6, 2).block(side * 8.5, 10.2, 1.2, 1.4, 1.4, 1.4, 4);
        }
        m.block(0.4, 19.2, 0, 3.6, 2.2, 3.6, 3).block(0.4, 20, 0, 2.6, 2.2, 2.6, 2).block(0.4, 21.6, 0, 1.4, 1.2, 1.4, 5);
        return m.glow(false).plain(Material.QUARTZ_BLOCK, 0, 0, 0, 0.6, 0.34, 0.6).plain(Material.MOSS_BLOCK, 0, 0.34, 0, 0.8, 0.7, 0.8)
                .plain(Material.GOLD_BLOCK, -0.2, 0.55, -0.42, 0.22, 0.22, 0.1).plain(Material.GOLD_BLOCK, 0.22, 0.75, -0.42, 0.22, 0.22,
                        0.1).plain(Material.GOLD_BLOCK, 0, 1.04, 0, 0.3, 0.2, 0.3).done();
    }

    /** A little cloud to sit on, a star on its front. */
    private static Art cloud() {
        Model m = new Model("castle_cloud", WHITE, 0xF1E6F7, 0xFFDCEB, 0xFFE27A, 0xFFF6D0);
        m.box(-9, 2, -6, 9, 6.6, 6, 0).box(-11.4, 2.6, -4, -9, 5.6, 4, 1).box(9, 2.6, -4, 11.4, 5.6, 4, 1)
                .box(-6.6, 1, -4.6, 6.6, 2, 4.6, 2).box(-7, 2.6, -8, 7, 5.8, -6, 1).box(-7, 2.6, 6, 7, 5.8, 8, 1);
        m.box(-10, 4.6, -5, -4.4, 8, -0.4, 0).box(4.8, 4.6, -4.6, 10.2, 7.6, 0.6, 0).box(-9.6, 4.6, 1, -4.6, 7.4, 6.4, 1)
                .box(4.4, 4.6, 1.4, 9.6, 8.2, 6.4, 1);
        m.glow(true).block(0, 2.8, -8.2, 3.4, 1.1, 0.5, 3).block(0, 2, -8.2, 1.1, 2.9, 0.5, 3).block(0, 3, -8.5, 1.1, 0.8, 0.3, 4);
        return m.glow(false).plain(Material.WHITE_WOOL, 0, 0.08, 0, 1.3, 0.34, 0.95).plain(Material.PINK_WOOL, 0, 0.02, 0, 0.9, 0.1, 0.6)
                .plain(Material.GOLD_BLOCK, 0, 0.18, -0.48, 0.2, 0.2, 0.04).done();
    }

    // ---- the present ---------------------------------------------------------------------------------------------------------------

    /** The big box, without its lid: white stars on purple, a wide gold ribbon. */
    private static Art box() {
        Model m = new Model("castle_giftbox", 0x9A6BE0, 0x7E4FC4, GOLD, GOLD_DARK, 0xFFF1B8, 0xFFB9D6);
        m.box(-7, 0, -7, 7, 11, 7, 0).box(-7.15, 0, -7.15, 7.15, 0.8, 7.15, 1);
        m.box(-1.5, 0, -7.4, 1.5, 11.1, 7.4, 2).box(-7.4, 0, -1.5, 7.4, 11.2, 1.5, 2);
        for (double[] s : new double[][]{{-4.6, 2.2}, {4.4, 4}, {-4.2, 7}, {4.8, 8.4}}) {
            for (int side = -1; side <= 1; side += 2) {
                star(m, s[0], s[1], side * 7.05, false, 4);
                star(m, s[0], s[1], side * 7.05, true, 4);
            }
        }
        return m.plain(Material.PURPLE_WOOL, 0, 0, 0, 0.875, 0.69, 0.875).plain(Material.GOLD_BLOCK, 0, 0, 0, 0.2, 0.69, 0.92)
                .plain(Material.GOLD_BLOCK, 0, 0, 0, 0.92, 0.69, 0.2).done();
    }

    /** A little star, on the front or back ({@code turned}: on a side). */
    private static void star(Model m, double a, double y, double out, boolean turned, int swatch) {
        double[][] parts = {{2.2, 0.8, 0.7}, {0.8, 2.2, 0}};
        for (double[] p : parts) {
            if (turned) {
                m.block(out, y + p[2], a, 0.3, p[1], p[0], swatch);
            } else {
                m.block(a, y + p[2], out, p[0], p[1], 0.3, swatch);
            }
        }
    }

    /** Its lid, with a bow as wide as itself. */
    private static Art lid() {
        Model m = new Model("castle_giftlid", 0xB48CFF, 0x7E4FC4, GOLD, GOLD_DARK, GOLD_LIGHT);
        m.box(-7.8, 0, -7.8, 7.8, 3, 7.8, 0).box(-7.9, 0, -7.9, 7.9, 0.7, 7.9, 1);
        m.box(-1.6, 0, -8.1, 1.6, 3.25, 8.1, 2).box(-8.1, 0, -1.6, 8.1, 3.3, 1.6, 2);
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 0.8, 3.3, -1.7, side * 3.4, 7.6, 1.7, 2).box(side * 3.4, 4.4, -2, side * 6.8, 9, 2, 2)
                    .box(side * 6.8, 5.4, -1.5, side * 7.8, 8, 1.5, 3).box(side * 3.6, 5.6, -2.2, side * 5.8, 7.6, 2.2, 3);
            m.box(side * 1.2, 3.2, -4.6, side * 3.6, 4.2, -1.4, 4).box(side * 2.2, 3.2, -7, side * 4.6, 4, -4.6, 4);
        }
        m.block(0, 3.3, 0, 3, 4, 3.6, 3).block(0, 4, 0, 2.2, 3.8, 4, 4);
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.98, 0.19, 0.98).plain(Material.GOLD_BLOCK, -0.26, 0.19, 0, 0.34, 0.3, 0.2)
                .plain(Material.GOLD_BLOCK, 0.26, 0.19, 0, 0.34, 0.3, 0.2).done();
    }

    // ---- the five gifts ----------------------------------------------------------------------------------------------------------------

    /** A round pink music box with its lid up and a mirror in it; a dancer turns on its gold plate. */
    private static Art musicBox() {
        Model m = new Model("castle_music_box", 0xFFB9D6, 0xE86FA4, GOLD, GOLD_DARK, WHITE, 0xCDEBFF, 0xF2558F, 0xFFE3EF);
        for (double x : new double[]{-5, 5}) {
            for (double z : new double[]{-4, 4}) {
                m.block(x, 0, z, 1.8, 1.4, 1.8, 3);
            }
        }
        m.box(-7, 1.4, -5.6, 7, 6.6, 5.6, 0).box(-7.3, 1.4, -5.9, 7.3, 2.2, 5.9, 2).box(-7.3, 6, -5.9, 7.3, 6.9, 5.9, 2);
        for (double x : new double[]{-4.6, 0, 4.6}) { // roses along the front
            m.wheel(x, 4.2, 1.3, -6.2, -5.6, 6).wheel(x, 4.2, 0.6, -6.4, -6.2, 7);
        }
        m.disc(0, -0.4, 4.4, 6.9, 7.5, 3).disc(0, -0.4, 3.6, 7.5, 7.9, 2);
        m.box(-7, 6.9, 4.8, 7, 17, 6.2, 1).box(-6, 7.6, 4.5, 6, 16.2, 4.8, 5).box(-7.3, 16.4, 4.6, 7.3, 17.4, 6.4, 2)
                .box(-7.3, 6.9, 4.6, -6.4, 17, 6.4, 2).box(6.4, 6.9, 4.6, 7.3, 17, 6.4, 2);
        m.wheel(0, 17.8, 1.5, 4.7, 6.3, 6).wheel(0, 17.8, 0.7, 4.4, 4.7, 4);
        m.block(8.2, 3.4, 0, 2, 0.9, 0.9, 3).block(9.2, 3.4, 0.9, 0.8, 0.9, 2.6, 3).block(9.9, 3.2, 2, 1.8, 1.4, 1.4, 6); // its crank
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.88, 0.42, 0.7).plain(Material.GOLD_BLOCK, 0, 0.42, 0, 0.5, 0.05, 0.5)
                .plain(Material.PINK_STAINED_GLASS, 0, 0.44, 0.36, 0.86, 0.62, 0.06).done();
    }

    /** The dancer: on one toe, her arms over her head. */
    private static Art dancer() {
        Model m = new Model("castle_dancer", 0xFFD9BC, 0xFF8FBE, 0xFFC4DC, 0x7A4A2B, INK, WHITE, GOLD, 0xF2558F);
        m.block(0, 0, 0, 0.9, 3.4, 0.9, 7).block(0, 3.4, 0, 0.9, 2.4, 0.9, 0);
        m.box(0.3, 4, 0.2, 2.8, 4.9, 1.1, 0).box(2.4, 3, 0.2, 3.2, 4.9, 1.1, 7); // the other foot at her knee
        m.disc(0, 0, 5.2, 5.6, 6.2, 2).disc(0, 0, 4.4, 6.2, 6.7, 1).disc(0, 0, 3, 6.7, 7.1, 2);
        m.block(0, 7, 0, 2.2, 3, 1.6, 1).block(0, 10, 0, 0.9, 0.7, 0.9, 0);
        m.block(0, 10.6, 0, 2.8, 2.8, 2.6, 0).box(-1.6, 12.2, -0.9, 1.6, 13.7, 1.6, 3).box(-1.6, 11, 0.6, 1.6, 12.2, 1.6, 3)
                .block(0, 13.6, 0.4, 1.4, 1.2, 1.4, 3).box(-1.6, 12.9, -1.6, 1.6, 13.4, -1, 6);
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 1.1, 9, -0.4, side * 2.4, 9.8, 0.4, 0).box(side * 2.2, 9.4, -0.4, side * 3, 12.6, 0.4, 0)
                    .box(side * 1.6, 12.6, -0.4, side * 2.8, 14.6, 0.4, 0).box(side * 0.3, 14.6, -0.4, side * 1.8, 15.4, 0.4, 0);
            m.block(side * 0.7, 11.6, -1.35, 0.45, 0.7, 0.2, 4);
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.12, 0.3, 0.12).plain(Material.PINK_CARPET, 0, 0.3, 0, 0.5, 0.6, 0.5)
                .plain(Material.PINK_WOOL, 0, 0.32, 0, 0.16, 0.24, 0.12).plain(Material.BROWN_WOOL, 0, 0.56, 0, 0.2, 0.2, 0.2).done();
    }

    /** A round basket with a blue blanket; the kitten in it is the game's own. */
    private static Art basket() {
        Model m = new Model("castle_basket", 0xC58B4E, 0xA06B34, 0xE0B074, 0x9CD0F5, 0xCDE9FF, 0xF2558F, 0xFFC4DC);
        m.disc(0, 0, 8.6, 0, 1.6, 1).disc(0, 0.2, 7.6, 1.6, 2.6, 3);
        m.ring(0, 0, 9.4, 7.6, 1.4, 3, 0).ring(0, 0, 9.8, 7.9, 3, 4.4, 2).ring(0, 0, 10, 8.2, 4.4, 5.4, 1);
        for (int i = 0; i < 16; i++) { // the weave
            double a = Math.PI / 8 * i;
            m.block(Math.sin(a) * 9.4, i % 2 == 0 ? 1.2 : 2.8, Math.cos(a) * 9.4, 1.9, 1.6, 1.9, i % 2 == 0 ? 2 : 0);
        }
        m.box(-3, 4.6, -9.9, 3, 5.8, -7, 4).box(-3.4, 2.4, -10.3, 3.4, 4.8, -9.6, 3).box(-3.4, 2, -10.4, 3.4, 2.5, -9.5, 4);
        m.box(-9.8, 5, -3, -6.6, 7.4, -0.8, 5).box(-9.8, 5, 0.8, -6.6, 7.4, 3, 5).block(-8.6, 5.2, 0, 2, 1.8, 2, 6); // a bow
        return m.plain(Material.HAY_BLOCK, 0, 0, 0, 1.05, 0.2, 1.05).plain(Material.LIGHT_BLUE_WOOL, 0, 0.2, 0, 0.8, 0.04, 0.8)
                .plain(Material.HAY_BLOCK, 0, 0.16, -0.5, 1.05, 0.16, 0.12).plain(Material.HAY_BLOCK, 0, 0.16, 0.5, 1.05, 0.16, 0.12)
                .plain(Material.HAY_BLOCK, -0.5, 0.16, 0, 0.12, 0.16, 1.05).plain(Material.HAY_BLOCK, 0.5, 0.16, 0, 0.12, 0.16, 1.05)
                .done();
    }

    /** A blue ball full of holes like stars, on a gold foot. */
    private static Art starLamp() {
        Model m = new Model("castle_star_lamp", 0x2C3E8F, 0x3F57B8, GOLD, GOLD_DARK, 0xFFF1A8, 0xFFFBE0);
        m.disc(0, 0, 5, 0, 1.2, 3).disc(0, 0, 3.6, 1.2, 2.2, 2).block(0, 2.2, 0, 1.6, 2.6, 1.6, 2);
        for (int side = -1; side <= 1; side += 2) { // the fork it turns in
            m.box(side * 0.6, 3.6, -0.7, side * 7.2, 4.6, 0.7, 2).box(side * 6.4, 4.6, -0.7, side * 7.4, 11.4, 0.7, 2)
                    .block(side * 6.9, 10, 0, 1.6, 1.6, 2, 3);
        }
        m.ball(0, 5, 0, 5.9, 11.6, 7, 0).disc(0, 0, 6.05, 10, 11.6, 1);
        m.glow(true);
        for (double[] s : new double[][]{{-2.6, 8, -5.1}, {2.6, 9.4, -5.1}, {0, 12.4, -4.7}, {-1, 6, -4.4}, {3, 13.4, -3.3}}) {
            m.block(s[0], s[1] + 0.6, s[2], 2, 0.7, 1, 4).block(s[0], s[1], s[2], 0.7, 1.9, 1.1, 5);
            m.block(-s[0], s[1] + 0.6, -s[2], 2, 0.7, 1, 4).block(-s[0], s[1], -s[2], 0.7, 1.9, 1.1, 5);
        }
        for (double[] s : new double[][]{{7.4, -2.4}, {12.4, 1.8}}) {
            for (int side = -1; side <= 1; side += 2) {
                m.block(side * 5.3, s[0] + 0.6, s[1], 1, 0.7, 2, 4).block(side * 5.35, s[0], s[1], 1, 1.9, 0.7, 5);
            }
        }
        m.block(0, 16.2, 0, 1.8, 0.8, 1.8, 4);
        return m.glow(false).plain(Material.GOLD_BLOCK, 0, 0, 0, 0.5, 0.12, 0.5).plain(Material.GOLD_BLOCK, 0, 0.12, 0, 0.1, 0.2, 0.1)
                .plain(Material.BLUE_WOOL, 0, 0.3, 0, 0.62, 0.62, 0.62).plain(Material.GLOWSTONE, 0, 0.5, 0, 0.66, 0.2, 0.3)
                .plain(Material.GLOWSTONE, 0, 0.5, 0, 0.3, 0.2, 0.66).done();
    }

    /** One star of the lamp's, on the ceiling. */
    private static Art star() {
        Model m = new Model("castle_star", 0xFFF1A8, 0xFFD94F, 0xFFFBE0);
        m.glow(true);
        double[][] rows = {{0, 1.8, 1.4, 4.2}, {1.8, 3.8, 0, 3.8}, {3.8, 6, 0, 3}, {6, 8.2, 0, 6.6}, {8.2, 9.4, 0, 2.6}, {9.4, 11, 0, 1.6},
                {11, 12.6, 0, 0.7}};
        for (double[] r : rows) {
            m.box(r[2], r[0], -0.9, r[3], r[1], 0.9, 0).box(-r[3], r[0], -0.9, r[2] == 0 ? 0 : -r[2], r[1], 0.9, 0);
        }
        m.wheel(0, 6, 2.1, -1.3, -0.9, 2).wheel(0, 6, 2.1, 0.9, 1.3, 2);
        return m.glow(false).plain(Material.GLOWSTONE, 0, 0, 0, 0.32, 0.32, 0.06).done();
    }

    /** A white horse with a pink mane on two gold rockers. */
    private static Art rockingHorse() {
        Model m = new Model("castle_rocking_horse", 0xFFF6F0, 0xE8D8D4, 0xFF8FBE, 0xF2558F, GOLD, GOLD_DARK, INK, WHITE, 0x9A6BE0,
                0xFFC4DC);
        for (double x : new double[]{-3.4, 3.4}) { // the rockers, up at both ends
            m.box(x - 0.8, 0, -6, x + 0.8, 1.2, 6, 4).box(x - 0.8, 0.8, -9.4, x + 0.8, 2, -6, 4).box(x - 0.8, 0.8, 6, x + 0.8, 2, 9.4, 4)
                    .box(x - 0.8, 1.8, -11.4, x + 0.8, 3.2, -9.4, 5).box(x - 0.8, 1.8, 9.4, x + 0.8, 3.2, 11.4, 5);
            m.box(x - 1, 1.2, -6, x + 1, 8.4, -4, 0).box(x - 1, 1.2, 4, x + 1, 8.4, 6, 0).box(x - 1.1, 1.2, -6.1, x + 1.1, 2.6, -3.9, 3)
                    .box(x - 1.1, 1.2, 3.9, x + 1.1, 2.6, 6.1, 3);
        }
        m.box(-4.2, 0.4, -5.6, 4.2, 1.1, -4.6, 5).box(-4.2, 0.4, 4.6, 4.2, 1.1, 5.6, 5);
        m.box(-3.4, 7.6, -6.4, 3.4, 13, 6.4, 0).box(-3, 7.2, -5.6, 3, 7.6, 5.6, 1);
        m.box(-3.7, 12.6, -2.6, 3.7, 13.8, 3, 8).box(-3.3, 13.8, -2.6, 3.3, 15, -1.6, 8).box(-3.3, 13.8, 2.2, 3.3, 15.6, 3.2, 8)
                .box(-3.8, 9, -0.6, 3.8, 12.8, 0.6, 9).box(-4.6, 7.4, -0.9, -3.6, 9, 0.9, 5).box(3.6, 7.4, -0.9, 4.6, 9, 0.9, 5);
        // neck and head, looking ahead
        m.box(-2, 11, -8.2, 2, 19, -4.6, 0).box(-2.2, 17.4, -12.6, 2.2, 21.6, -5.4, 0).box(-2.3, 17, -14, 2.3, 20.2, -11.6, 1);
        m.box(-1, 12, -4.8, 1, 22.4, -3.4, 2).box(-1.1, 21.6, -8.6, 1.1, 23, -4, 3).box(-0.9, 20.8, -10.6, 0.9, 22.4, -8.6, 2);
        for (int side = -1; side <= 1; side += 2) {
            m.box(side * 1, 21.6, -7, side * 2, 24, -5.8, 0).box(side * 2.15, 19, -10.2, side * 2.45, 20.6, -9, 6)
                    .box(side * 2.4, 20, -9.9, side * 2.55, 20.5, -9.4, 7).box(side * 2.2, 17.6, -13.4, side * 2.5, 18.3, -12.7, 6)
                    .box(side * 2.15, 17.9, -9, side * 2.4, 18.7, -7.8, 9).box(side * 1, 13.4, -4.2, side * 2.3, 16.4, -2.8, 3);
            m.box(side * 2, 16.6, -7.4, side * 5.6, 17.7, -6.4, 4); // to hold on to
        }
        m.box(-2.4, 18.4, -11.8, 2.4, 19, -11.2, 3);
        m.box(-1.2, 11, 6.2, 1.2, 13.4, 9, 2).box(-1.5, 6.4, 8.2, 1.5, 12, 10.4, 3).box(-1, 4.6, 8.8, 1, 6.4, 10.2, 2);
        return m.plain(Material.WHITE_WOOL, 0, 0.45, 0, 0.42, 0.36, 0.8).plain(Material.WHITE_WOOL, 0, 0.7, -0.42, 0.26, 0.5, 0.24)
                .plain(Material.WHITE_WOOL, 0, 1.06, -0.6, 0.28, 0.28, 0.5).plain(Material.PINK_WOOL, 0, 0.8, -0.27, 0.12, 0.6, 0.1)
                .plain(Material.GOLD_BLOCK, -0.2, 0, 0, 0.1, 0.1, 1.3).plain(Material.GOLD_BLOCK, 0.2, 0, 0, 0.1, 0.1, 1.3)
                .plain(Material.WHITE_WOOL, -0.2, 0.1, -0.3, 0.12, 0.36, 0.12).plain(Material.WHITE_WOOL, 0.2, 0.1, -0.3, 0.12, 0.36, 0.12)
                .plain(Material.WHITE_WOOL, -0.2, 0.1, 0.3, 0.12, 0.36, 0.12).plain(Material.WHITE_WOOL, 0.2, 0.1, 0.3, 0.12, 0.36, 0.12)
                .plain(Material.PURPLE_WOOL, 0, 0.8, 0, 0.46, 0.08, 0.34).done();
    }

    /** A snow globe: the castle's own towers on a snowy hill, under a frame of glass one looks through. */
    private static Art snowGlobe() {
        Model m = new Model("castle_snow_globe", 0x7A4A8C, 0x9462AE, GOLD, WHITE, 0xE4F1FF, 0xF7F2F4, 0xB07CC6, PINK_ROOF, 0xBFE4FF,
                0x4F9E47);
        m.disc(0, 0, 7.4, 0, 2, 0).disc(0, 0, 6.8, 2, 3.6, 1).ring(0, 0, 7.1, 5.4, 3.4, 4.2, 2);
        m.disc(0, 0, 6.2, 3.6, 5, 3).disc(0.6, 0.4, 4.4, 5, 6, 4);
        // three towers and a gate
        m.block(0, 6, 0.4, 3.4, 4.4, 2.6, 5).block(0, 10.4, 0.4, 2.8, 1, 2.2, 6).block(0, 6, -1.1, 1.3, 2, 0.4, 0);
        for (double[] t : new double[][]{{-2.7, 6.2}, {2.7, 5.2}}) {
            m.block(t[0], 5.4, 0.2, 1.9, t[1], 1.9, 5).block(t[0], 5.4 + t[1], 0.2, 2.4, 1, 2.4, 7).block(t[0], 6.4 + t[1], 0.2, 1.5, 1, 1.5, 7)
                    .block(t[0], 7.4 + t[1], 0.2, 0.6, 1.1, 0.6, 2);
        }
        for (double[] t : new double[][]{{-4.3, -2.2}, {4.3, -1.8}}) {
            m.block(t[0], 4.8, t[1], 1.7, 1.2, 1.7, 9).block(t[0], 6, t[1], 1, 1, 1, 9).block(t[0], 7, t[1], 0.6, 0.5, 0.6, 3);
        }
        // the ball: hoops of light round it, nothing in front of what is in it
        for (int k = 0; k < 20; k++) {
            double a = Math.PI / 10 * (k + 0.5);
            double x = Math.sin(a) * 7.2;
            double y = 10.8 + Math.cos(a) * 7.2;
            double w = 0.7 + Math.abs(Math.cos(a)) * 1.8;
            double h = 0.7 + Math.abs(Math.sin(a)) * 1.8;
            if (y > 4) {
                m.box(x - w / 2, y - h / 2, -0.35 - k * 0.01, x + w / 2, y + h / 2, 0.35 + k * 0.01, 8);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (double[] s : new double[][]{{3.8, 6, 6.4}, {6, 10, 7.2}, {10, 13.4, 7}, {13.4, 16, 5.4}, {16, 17.6, 3.2}}) {
                m.box(-0.35, s[0], side * (s[2] - 0.3), 0.35, s[1], side * (s[2] + 0.3), 8);
            }
        }
        m.block(0, 17.6, 0, 1.6, 0.8, 1.6, 2);
        m.block(-3.6, 13.6, -4.8, 0.9, 1.8, 0.5, 3).block(-2.7, 15, -4.4, 0.8, 0.8, 0.5, 3); // a glint
        for (double[] s : new double[][]{{-1.6, 13.4, -1.6}, {3.4, 12.6, -1.4}, {1.2, 15, 0.8}, {-4.6, 10.6, 0.6}, {4.8, 9.2, 1}, {0.4, 12.4, -2.2}}) {
            m.block(s[0], s[1], s[2], 0.55, 0.55, 0.55, 3);
        }
        return m.plain(Material.PURPUR_BLOCK, 0, 0, 0, 0.8, 0.22, 0.8).plain(Material.SNOW_BLOCK, 0, 0.22, 0, 0.62, 0.12, 0.62)
                .plain(Material.QUARTZ_BLOCK, 0, 0.34, 0, 0.24, 0.3, 0.2).plain(Material.PINK_WOOL, 0, 0.64, 0, 0.2, 0.12, 0.2)
                .plain(Material.GLASS, 0, 0.24, 0, 0.8, 0.8, 0.8).done();
    }

    private static final int PINK_ROOF = 0xE86FA4;
}
