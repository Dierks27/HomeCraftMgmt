package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The lost tiara's models ({@link CastleArt} says how to add one): the tiaras of the Wardrobe as they lie on the cushion,
 * without their jewels and as a dark shape, the three jewels (a red heart, a green square, a blue round one, so they are
 * told apart by more than their colour) and the dark places they are missing from, the cushion, the curtain with its eyes
 * shut, the jewel box, and what comes out of the castle's bushes, books, vases, hat boxes and toy chests.
 */
public final class CastleHuntArt {

    /** The Wardrobe's head pieces that can be the lost tiara, by day; the first until everybody here has it for good. */
    public static final List<String> TIARAS = List.of(DressCatalog.ROSE_TIARA, "crown_gold", "tiara_silver", "crown_flower",
            "tiara_star");
    /** The three jewels, in the order they are hidden and lie on the tiara from the left. */
    public static final List<String> JEWELS = List.of("red", "green", "blue");
    /** A butterfly's colours. */
    public static final List<String> BUTTERFLIES = List.of("pink", "blue", "yellow");

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int INK = 0x3A2A4C;
    /** What is missing: the tiara's own shape, and the darker places of its jewels. */
    private static final int SHAPE = 0x6E5F88;
    private static final int SHAPE_DARK = 0x584A72;
    private static final int HOLE = 0x241C36;

    private CastleHuntArt() {
    }

    static List<Art> all() {
        List<Art> out = new ArrayList<>();
        for (String id : TIARAS) {
            out.add(tiara(id, false));
            out.add(tiara(id, true));
        }
        for (String j : JEWELS) {
            out.add(jewel(j, false));
            out.add(jewel(j, true));
        }
        out.addAll(List.of(cushion(), curtain(), jewelBox(), book(), teddy(), duck(), ball(), daisy()));
        for (String b : BUTTERFLIES) {
            out.add(butterfly(b));
        }
        return out;
    }

    // ---- the tiaras ------------------------------------------------------------------------------------------------------------

    /** How much bigger than on a head it lies on the cushion. */
    private static final double BIG = 1.1;
    /** The Rose Tiara's own three stones: on the cushion the lost jewels go there instead. */
    private static final Set<Integer> STONES = Set.of(7, 8, 9);

    /** {@code castle_lost_<piece>}, or the dark shape it leaves behind, {@code ..._dark}. */
    public static String lost(String piece, boolean dark) {
        return "castle_lost_" + piece + (dark ? "_dark" : "");
    }

    /** A head piece of the Wardrobe standing on its floor, from the very boxes that are worn. */
    private static Art tiara(String id, boolean dark) {
        DressArt.Shape3 worn = DressArt.shape(id);
        Piece piece = DressCatalog.get(id);
        double low = worn.boxes().stream().mapToDouble(DressArt.Box::y0).min().orElseThrow();
        Model m = new Model(lost(id, dark), dark ? new int[]{SHAPE, SHAPE_DARK} : worn.swatches());
        for (DressArt.Box b : worn.boxes()) {
            if (id.equals(DressCatalog.ROSE_TIARA) && STONES.contains(b.swatch())) {
                continue;
            }
            m.box((b.x0() - 8) * BIG, (b.y0() - low) * BIG, (b.z0() - 8) * BIG, (b.x1() - 8) * BIG, (b.y1() - low) * BIG,
                    (b.z1() - 8) * BIG, dark ? b.swatch() % 2 : b.swatch());
        }
        return m.plain(dark ? Material.NETHERITE_HELMET : piece.plain(), 0.75).done();
    }

    // ---- the jewels --------------------------------------------------------------------------------------------------------------

    /** {@code castle_jewel_<colour>}, or the dark place it is missing from, {@code ..._dark}. */
    public static String jewel(int n, boolean dark) {
        return "castle_jewel_" + JEWELS.get(n) + (dark ? "_dark" : "");
    }

    /** The vanilla thing a jewel is without the pack. */
    private static Material plainJewel(String colour) {
        return switch (colour) {
            case "red" -> Material.REDSTONE;
            case "green" -> Material.EMERALD;
            default -> Material.DIAMOND;
        };
    }

    private static Art jewel(String colour, boolean dark) {
        // rows from the bottom up: {from, to} high, {from, to} across
        double[][] rows = switch (colour) {
            case "red" -> new double[][]{{0, 1.2, -0.9, 0.9}, {1.2, 2.4, -2, 2}, {2.4, 3.6, -3.2, 3.2}, {3.6, 4.8, -4.3, 4.3},
                    {4.8, 6, -5.3, 5.3}, {6, 8.6, -6, 6}, {8.6, 9.8, -5.6, -0.6}, {8.6, 9.8, 0.6, 5.6}, {9.8, 10.9, -4.6, -1.7},
                    {9.8, 10.9, 1.7, 4.6}};
            case "green" -> new double[][]{{0, 1.5, -3.6, 3.6}, {1.5, 9.5, -5.2, 5.2}, {9.5, 11, -3.6, 3.6}};
            default -> new double[][]{{0, 1, -2.2, 2.2}, {1, 2.3, -4, 4}, {2.3, 3.8, -5.1, 5.1}, {3.8, 7.2, -5.6, 5.6},
                    {7.2, 8.7, -5.1, 5.1}, {8.7, 10, -4, 4}, {10, 11, -2.2, 2.2}};
        };
        String name = "castle_jewel_" + colour;
        if (dark) {
            Model m = new Model(name + "_dark", HOLE, 0x3B3050);
            layer(m, rows, 1, -1.3, 1.3, 0);
            layer(m, rows, 0.62, -1.7, -1.3, 1);
            return m.plain(Material.GRAY_DYE, 0.7).done();
        }
        int[] c = switch (colour) {
            case "red" -> new int[]{0xB50F2B, 0xF0304E, 0xFF7C93, WHITE};
            case "green" -> new int[]{0x11803B, 0x2CC765, 0x9AF2B6, WHITE};
            default -> new int[]{0x1C4FB8, 0x3F8BF0, 0xA6D4FF, WHITE};
        };
        Model m = new Model(name, c);
        layer(m, rows, 1, -1.6, 1.6, 0); // cut in steps to the front and to the back
        layer(m, rows, 0.82, -2.5, -1.6, 1);
        layer(m, rows, 0.82, 1.6, 2.5, 1);
        layer(m, rows, 0.52, -3.1, -2.5, 2);
        layer(m, rows, 0.52, 2.5, 3.1, 2);
        double y = colour.equals("red") ? 8 : 7.6;
        m.block(-3, y, -3.2, 1.6, 1.2, 0.5, 3).block(-3.6, y - 1.1, -3.2, 0.8, 0.8, 0.5, 3).block(3, y, 3.2, 1.6, 1.2, 0.5, 3);
        return m.plain(plainJewel(colour), 0.7).done();
    }

    private static void layer(Model m, double[][] rows, double by, double z0, double z1, int swatch) {
        double mid = 5.8;
        for (double[] r : rows) {
            m.box(r[2] * by, mid + (r[0] - mid) * by, z0, r[3] * by, mid + (r[1] - mid) * by, z1, swatch);
        }
    }

    // ---- round the pedestal --------------------------------------------------------------------------------------------------------

    /** A velvet cushion with gold tassels. */
    private static Art cushion() {
        Model m = new Model("castle_velvet", 0xD63B79, 0xB52A62, 0xF2689C, GOLD, GOLD_DARK);
        m.box(-6.6, 0, -6.6, 6.6, 0.9, 6.6, 1).box(-7.4, 0.9, -7.4, 7.4, 2.5, 7.4, 0).box(-6.4, 2.5, -6.4, 6.4, 3.3, 6.4, 2)
                .box(-7.55, 1.5, -7.55, 7.55, 1.9, 7.55, 3);
        for (double x : new double[]{-7.5, 7.5}) {
            for (double z : new double[]{-7.5, 7.5}) {
                m.block(x, 0.9, z, 1.5, 1.5, 1.5, 3).block(x, 0, z, 1.1, 0.9, 1.1, 4);
            }
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.85, 0.2, 0.85).done();
    }

    /** A little stage curtain with two eyes shut: somebody is hiding something, don't look. */
    private static Art curtain() {
        Model m = new Model("castle_curtain", 0xF27BB0, 0xE05C98, 0xC94784, GOLD, GOLD_DARK, INK, 0xFFD9E8);
        m.box(-13, 19.6, -0.7, 13, 20.9, 0.7, 3).wheel(-13.4, 20.2, 1.6, -1.2, 1.2, 4).wheel(13.4, 20.2, 1.6, -1.2, 1.2, 4);
        for (int i = 0; i < 12; i++) { // folds, one before the other
            double x = -12 + i * 2;
            double z = i % 2 == 0 ? -1 : -0.4;
            m.box(x, i % 2 == 0 ? 1 : 1.5, z, x + 2, 19.6, 0.6, i % 2);
            m.box(x, i % 2 == 0 ? 0.2 : 0.7, z, x + 2, i % 2 == 0 ? 1 : 1.5, 0.6, 3);
        }
        for (int i = 0; i < 6; i++) { // the scalloped top
            m.box(-12 + i * 4, 16.8, -1.5, -8 + i * 4, 19.6, -1, 2).box(-11 + i * 4, 15.8, -1.5, -9 + i * 4, 16.8, -1, 2);
        }
        for (double x : new double[]{-5.4, 5.4}) { // the eyes
            m.wheel(x, 9.4, 4.1, -1.6, -1, 6);
            m.box(x - 1.7, 7, -2, x + 1.7, 8, -1.6, 5).box(x - 3, 7.7, -2, x - 1.7, 8.7, -1.6, 5)
                    .box(x + 1.7, 7.7, -2, x + 3, 8.7, -1.6, 5);
            m.box(x - 0.4, 5.6, -2, x + 0.4, 7, -1.6, 5).box(x - 2.4, 6.2, -2, x - 1.6, 7.6, -1.6, 5)
                    .box(x + 1.6, 6.2, -2, x + 2.4, 7.6, -1.6, 5);
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 1.5, 1.25, 0.06).plain(Material.GOLD_BLOCK, 0, 1.25, 0, 1.6, 0.08, 0.08)
                .plain(Material.BLACK_WOOL, -0.35, 0.5, -0.05, 0.42, 0.08, 0.04)
                .plain(Material.BLACK_WOOL, 0.35, 0.5, -0.05, 0.42, 0.08, 0.04).done();
    }

    /** An open jewel box on a little table: for whoever wants to hide the jewels themselves. */
    private static Art jewelBox() {
        Model m = new Model("castle_jewelbox", 0xFFB9D6, 0xE86FA4, GOLD, GOLD_DARK, 0xD63B79, 0xF0304E, 0x2CC765, 0x3F8BF0,
                WHITE, GOLD_LIGHT);
        m.disc(0, 0, 4.4, 0, 1, 3).block(0, 1, 0, 2.2, 6.4, 2.2, 2).disc(0, 0, 6.6, 7.4, 8.4, 2).disc(0, 0, 6.2, 8.4, 8.9, 8);
        m.box(-5.4, 8.9, -3.8, 5.4, 13, 3.8, 0).box(-5.7, 8.9, -4.1, 5.7, 9.8, 4.1, 2).box(-5.7, 12.4, -4.1, 5.7, 13.2, 4.1, 2)
                .box(-4.8, 13.2, -3.2, 4.8, 13.5, 3.2, 4);
        m.box(-1, 10.6, -4.5, 1, 12.6, -3.8, 9);
        // the lid, leaning back open
        m.box(-5.4, 13.2, 3.4, 5.4, 15.4, 5.2, 1).box(-5.4, 15.4, 4, 5.4, 17.6, 5.9, 1).box(-5.4, 17.6, 4.7, 5.4, 19, 6.6, 1)
                .box(-4.6, 13.6, 3, 4.6, 15.4, 3.4, 4).box(-4.6, 15.4, 3.6, 4.6, 17.6, 4, 4)
                .box(-5.7, 18.6, 4.5, 5.7, 19.5, 6.8, 2);
        m.box(-4.3, 13.4, -2.4, -1.5, 16, 0, 5).box(-1.2, 13.4, -1.6, 1.3, 16.9, 0.6, 6).box(1.7, 13.4, -2.5, 4.3, 15.9, 0, 7);
        m.block(-3.4, 15, -2.6, 0.7, 0.7, 0.3, 8).block(-0.4, 15.8, -1.8, 0.7, 0.7, 0.3, 8).block(2.5, 14.9, -2.7, 0.7, 0.7, 0.3,
                8);
        return m.plain(Material.QUARTZ_PILLAR, 0, 0, 0, 0.25, 0.5, 0.25).plain(Material.PINK_WOOL, 0, 0.5, 0, 0.7, 0.3, 0.5)
                .plain(Material.REDSTONE, -0.22, 0.8, 0, 0.3, 0.3, 0.3).plain(Material.EMERALD, 0, 0.84, 0, 0.3, 0.3, 0.3)
                .plain(Material.DIAMOND, 0.22, 0.8, 0, 0.3, 0.3, 0.3).done();
    }

    // ---- what comes out of things ----------------------------------------------------------------------------------------------------

    /** An open book on the wing, its pages spread, with two eyes. */
    private static Art book() {
        Model m = new Model("castle_book", 0xB23A6B, 0x8C2551, 0xFFF9EC, 0xE8DCC4, GOLD, INK, WHITE);
        m.box(-0.6, 3, -4.6, 0.6, 4.2, 4.6, 1);
        for (int i = 0; i < 4; i++) { // both sides rise like wings
            double x = 0.6 + i * 1.7;
            double y = 3.4 + i * 1.1;
            for (int side = -1; side <= 1; side += 2) {
                m.box(side * x, y, -4.8, side * (x + 1.7), y + 0.8, 4.8, 0);
                m.box(side * x, y + 0.8, -4.3, side * (x + 1.6), y + 2, 4.3, i % 2 == 0 ? 2 : 3);
            }
        }
        for (double x : new double[]{-1.6, 1.6}) {
            m.block(x, 3.9, -5, 1.7, 1.9, 0.5, 6).block(x * 0.85, 4.2, -5.3, 0.8, 1, 0.4, 5);
        }
        m.box(-0.3, 0.2, -5.1, 0.3, 3.6, -4.6, 4);
        return m.plain(Material.BOOK, 0.6).done();
    }

    private static Art teddy() {
        Model m = new Model("castle_teddy", 0xB77A45, 0x8F5A2E, 0xF0D2A4, INK, WHITE, 0xF2558F, 0xD63B79);
        m.ball(0, 0.6, 0.6, 3.8, 6, 4, 0).block(0, 1.6, -3, 4, 3.8, 1, 2);
        m.block(0, 6.2, 0, 6.6, 5.6, 5, 0).block(0, 6.8, -2.9, 3, 2.4, 1.2, 2).block(0, 8.2, -3.7, 1.2, 0.8, 0.5, 3);
        for (double x : new double[]{-1, 1}) {
            m.block(x * 2.9, 11, 0, 2.4, 2.2, 1.6, 0).block(x * 2.9, 11.4, -0.9, 1.3, 1.2, 0.4, 2);
            m.block(x * 1.8, 9, -2.7, 0.9, 1.1, 0.4, 3).block(x * 1.6, 9.6, -2.9, 0.35, 0.35, 0.3, 4);
            m.block(x * 4, 3.4, -1, 1.9, 2.4, 3.4, 0).block(x * 2.5, 0, -3.4, 2.4, 2.4, 3.4, 0).block(x * 2.5, 0.4, -5.2, 1.5, 1.5,
                    0.4, 1);
        }
        m.block(0, 5.4, -2.9, 1.2, 1.2, 0.9, 6).box(-2.8, 5.1, -3.2, -0.6, 7, -2.6, 5).box(0.6, 5.1, -3.2, 2.8, 7, -2.6, 5);
        return m.plain(Material.BROWN_WOOL, 0, 0, 0, 0.4, 0.36, 0.34).plain(Material.BROWN_WOOL, 0, 0.36, 0, 0.36, 0.32, 0.32)
                .plain(Material.BROWN_WOOL, -0.15, 0.66, 0, 0.13, 0.13, 0.1)
                .plain(Material.BROWN_WOOL, 0.15, 0.66, 0, 0.13, 0.13, 0.1).done();
    }

    private static Art duck() {
        Model m = new Model("castle_duck", 0xFFD83D, 0xF2B71E, 0xFF8A2B, INK, WHITE, 0xFFEB94);
        m.ball(0, 0, 0.8, 5, 5.4, 5, 0).box(-2, 3.4, 4.4, 2, 6.4, 6.6, 0).box(-1.2, 5.6, 5.6, 1.2, 7.4, 7, 5);
        m.block(-4.7, 2, 1, 1, 2.6, 4.4, 1).block(4.7, 2, 1, 1, 2.6, 4.4, 1);
        m.ball(0, 5, -1.8, 3.4, 5.8, 5, 0).block(0, 10.6, -1.8, 1, 1.4, 1.4, 5);
        m.box(-1.9, 6.6, -6.4, 1.9, 7.5, -4.4, 2).box(-1.5, 6, -6, 1.5, 6.6, -4.4, 2);
        for (double x : new double[]{-1.9, 1.9}) {
            m.block(x, 8, -4.7, 1.1, 1.5, 0.6, 3).block(x - 0.2, 8.8, -5.1, 0.45, 0.45, 0.3, 4);
        }
        return m.plain(Material.YELLOW_WOOL, 0, 0, 0, 0.5, 0.3, 0.55).plain(Material.YELLOW_WOOL, 0, 0.3, -0.1, 0.32, 0.32, 0.32)
                .plain(Material.ORANGE_WOOL, 0, 0.38, -0.32, 0.16, 0.08, 0.14).done();
    }

    /** A striped ball. */
    private static Art ball() {
        Model m = new Model("castle_bounce_ball", 0xF2558F, 0xFFF6F0, 0x5AA9FF, 0xFFD83D, 0x5DD08A);
        int[] c = {0, 1, 2, 1, 3, 1, 4, 1, 0};
        for (int i = 0; i < c.length; i++) {
            double at = (i + 0.5) / c.length * 2 - 1;
            m.disc(0, 0, 5.4 * Math.sqrt(1 - at * at * 0.92), 10.8 * i / c.length, 10.8 * (i + 1) / c.length, c[i]);
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.5, 0.17, 0.5).plain(Material.WHITE_WOOL, 0, 0.17, 0, 0.52, 0.17, 0.52)
                .plain(Material.LIGHT_BLUE_WOOL, 0, 0.34, 0, 0.5, 0.17, 0.5).done();
    }

    /** A daisy with a face: what pops up out of a vase. Its stalk goes down into it. */
    private static Art daisy() {
        Model m = new Model("castle_daisy", 0x5DB548, WHITE, 0xFFD83D, INK, 0xFF8FBE, 0xFFE9F2, 0x478F38);
        m.block(0, 0, 0, 1, 9, 1, 0).box(0.5, 2.6, -0.5, 4, 3.5, 0.9, 6).box(-4, 4.4, -0.5, -0.5, 5.3, 0.9, 6);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            m.wheel(Math.sin(a) * 4.3, 12.6 + Math.cos(a) * 4.3, 2, -0.5 - i % 2 * 0.2, 0.6, i % 2 == 0 ? 1 : 5);
        }
        m.wheel(0, 12.6, 3.3, -1.4, 0.8, 2);
        m.block(-1.2, 12.9, -1.5, 0.8, 1.2, 0.4, 3).block(1.2, 12.9, -1.5, 0.8, 1.2, 0.4, 3);
        m.box(-0.9, 11, -1.65, 0.9, 11.6, -1.3, 3).box(-1.6, 11.4, -1.65, -0.9, 12, -1.3, 3).box(0.9, 11.4, -1.65, 1.6, 12, -1.3, 3);
        m.block(-2.1, 11.8, -1.5, 0.9, 0.7, 0.3, 4).block(2.1, 11.8, -1.5, 0.9, 0.7, 0.3, 4);
        return m.plain(Material.OXEYE_DAISY, 0.8).done();
    }

    private static Art butterfly(String colour) {
        int[] c = switch (colour) {
            case "pink" -> new int[]{0xFF6FA8, 0xFFB3D1};
            case "blue" -> new int[]{0x5AA9FF, 0xBFE0FF};
            default -> new int[]{0xFFC53D, 0xFFEB94};
        };
        Model m = new Model("castle_butterfly_" + colour, c[0], c[1], INK, WHITE);
        m.block(0, 0.8, 0, 0.9, 0.9, 6, 2).block(0, 0.9, -3.4, 1.3, 1.3, 1.3, 2);
        m.block(-0.7, 2, -4, 0.35, 1.8, 0.35, 2).block(0.7, 2, -4, 0.35, 1.8, 0.35, 2);
        for (int side = -1; side <= 1; side += 2) { // the wings half up, as in the middle of a beat
            for (int i = 0; i < 5; i++) {
                double x = 0.3 + i * 0.95;
                double y = 1 + i * 1.25;
                m.box(side * x, y, i == 0 ? -2.4 : i == 4 ? -4 : -4.8, side * (x + 0.95), y + 1.4, i == 4 ? -0.8 : 0.1,
                        i == 4 ? 2 : i == 2 ? 1 : 0);
                if (i < 4) {
                    m.box(side * x, y - 0.3, 0.1, side * (x + 0.95), y + 1.1, i == 0 ? 2.4 : 4.2 - i * 0.4, i == 2 ? 3 : 0);
                }
            }
        }
        return m.plain(colour.equals("pink") ? Material.PINK_TULIP : colour.equals("blue") ? Material.CORNFLOWER
                : Material.DANDELION, 0.35).done();
    }
}
