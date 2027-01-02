package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The dancing animals' models: what they wear, and the little theatre they come out of.
 *
 * <p>A tutu and a tie are drawn about their own middle ({@link #MIDDLE} over the model's floor), so that a display turned
 * there turns them where they are. A tutu stands up as a wheel does, its opening round the animal's belly, its front to the
 * animal's; lying down (turned by a quarter) it is round a bird.
 */
public final class CastleShowArt {

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int PINK = 0xFF8FBE;
    private static final int ROSE = 0xF2558F;

    /** Over the floor of a tutu and of a tie: their middle (blocks, drawn their own size). */
    public static final double MIDDLE = 0.5;
    /** From a tutu's middle to the edge of the opening, and to its frills (blocks). */
    public static final double OPENING = 3.2 / 16;
    public static final double FRILLS = 8 / 16.0;

    /** Light, main and dark, and the ribbon round the waist. */
    private static final Map<String, int[]> TUTUS = Map.of(
            "pink", new int[]{0xFFD3E6, 0xFF9CC8, 0xF2669F, ROSE},
            "blue", new int[]{0xDDF0FF, 0x9AD0FF, 0x5AA4F0, 0x2F7DE0},
            "yellow", new int[]{0xFFF6C9, 0xFFE072, 0xF5B93A, 0xF08A24},
            "mint", new int[]{0xDDFBE8, 0x9BEBC0, 0x56C994, 0x2FA36F},
            "lilac", new int[]{0xEFE2FF, 0xCBAAFB, 0x9F74E6, 0x7A4BD0},
            "white", new int[]{WHITE, 0xFFE3F0, 0xFFB3D4, GOLD});

    /** The cloth, its light, its knot and its dots. */
    private static final Map<String, int[]> TIES = Map.of(
            "red", new int[]{0xE8413C, 0xFF7A70, 0xB52520, WHITE},
            "blue", new int[]{0x3F7FE8, 0x86B6FF, 0x2457B5, WHITE},
            "green", new int[]{0x35B567, 0x83E3A3, 0x1F8447, 0xFFF3B0},
            "gold", new int[]{GOLD, GOLD_LIGHT, GOLD_DARK, ROSE},
            "pink", new int[]{PINK, 0xFFC9DF, ROSE, WHITE});

    private CastleShowArt() {
    }

    static List<Art> all() {
        List<Art> out = new ArrayList<>();
        TUTUS.keySet().stream().sorted().forEach(c -> out.add(tutu(c)));
        TIES.keySet().stream().sorted().forEach(c -> out.add(tie(c)));
        out.add(theatre());
        out.add(drapes());
        return out;
    }

    /** Three frills one over the other, petals round the edge, a ribbon round the waist with its bow on top. */
    private static Art tutu(String colour) {
        int[] c = TUTUS.get(colour);
        Model m = new Model("castle_tutu_" + colour, c[0], c[1], c[2], c[3], WHITE, CastleArt.shade(c[1], 1.06));
        double cy = MIDDLE * 16;
        double in = OPENING * 16;
        m.hoop(0, cy, 7.1, in, 1, 1.7, 2).hoop(0, cy, 7.4, in, 0.3, 1, 1).hoop(0, cy, 6.1, in, -0.4, 0.3, 5)
                .hoop(0, cy, 4.9, in, -1.1, -0.4, 0);
        for (int i = 0; i < 16; i++) { // petals all round, a light one and a darker one in turn
            double a = Math.PI * 2 * i / 16;
            double r = 6.95;
            m.box(Math.cos(a) * r - 1, cy + Math.sin(a) * r - 1, i % 2 == 0 ? 0.1 : 0.5, Math.cos(a) * r + 1, cy + Math.sin(a) * r + 1,
                    i % 2 == 0 ? 1.1 : 1.9, i % 2 == 0 ? 0 : 1);
        }
        m.glow(true);
        for (int i = 0; i < 8; i++) { // and a little glitter
            double a = Math.PI * 2 * (i + 0.5) / 8;
            double r = i % 2 == 0 ? 5.4 : 4.2;
            m.box(Math.cos(a) * r - 0.28, cy + Math.sin(a) * r - 0.28, i % 2 == 0 ? -0.6 : -1.3, Math.cos(a) * r + 0.28,
                    cy + Math.sin(a) * r + 0.28, i % 2 == 0 ? -0.4 : -1.1, 4);
        }
        m.glow(false);
        m.hoop(0, cy, 3.9, in, -2.1, -1.1, 3);
        for (int s = -1; s <= 1; s += 2) {
            m.box(s * 0.5, cy + 3.4, -2.7, s * 2.9, cy + 5.4, -1.3, 3).box(s * 1.2, cy + 3.9, -2.9, s * 2.3, cy + 4.9, -2.7, 0);
        }
        m.box(-0.6, cy + 3.5, -3, 0.6, cy + 5, -1.2, 0);
        Material wool = switch (colour) {
            case "blue" -> Material.LIGHT_BLUE_CARPET;
            case "yellow" -> Material.YELLOW_CARPET;
            case "mint" -> Material.LIME_CARPET;
            case "lilac" -> Material.PURPLE_CARPET;
            case "white" -> Material.WHITE_CARPET;
            default -> Material.PINK_CARPET;
        };
        Material block = Material.valueOf(wool.name().replace("CARPET", "STAINED_GLASS"));
        return m.plain(block, 0, 0.05, 0, 0.9, 0.9, 0.08).done();
    }

    /** A big bow tie with dots. */
    private static Art tie(String colour) {
        int[] c = TIES.get(colour);
        Model m = new Model("castle_tie_" + colour, c);
        double cy = MIDDLE * 16;
        for (int s = -1; s <= 1; s += 2) {
            m.box(s, cy - 1.5, -0.8, s * 2.6, cy + 1.5, 0.8, 0).box(s * 2.6, cy - 2.4, -0.95, s * 4.3, cy + 2.4, 0.95, 0)
                    .box(s * 4.3, cy - 3.3, -1.05, s * 6, cy + 3.3, 1.05, 0);
            m.box(s * 2, cy + 0.2, -1.1, s * 5.4, cy + 0.9, -0.8, 1);
            for (double[] d : new double[][]{{3.4, 1.5}, {5.1, 2.1}, {5.2, -1.9}, {3.5, -1.3}}) {
                m.box(s * d[0] - 0.4, cy + d[1] - 0.4, -1.25, s * d[0] + 0.4, cy + d[1] + 0.4, -0.9, 3);
            }
        }
        m.box(-1.3, cy - 1.9, -1.4, 1.3, cy + 1.9, 1.2, 2);
        m.box(-0.9, cy + 0.3, -1.6, 0.1, cy + 1.3, -1.4, 1);
        Material wool = switch (colour) {
            case "blue" -> Material.BLUE_WOOL;
            case "green" -> Material.LIME_WOOL;
            case "gold" -> Material.YELLOW_WOOL;
            case "pink" -> Material.PINK_WOOL;
            default -> Material.RED_WOOL;
        };
        return m.plain(wool, 0, MIDDLE - 0.16, 0, 0.72, 0.32, 0.12).done();
    }

    /** How high the theatre's own little stage is, and how far its curtain hangs before its middle (blocks, drawn its own size). */
    public static final double BOARDS = 4.6 / 16;
    public static final double FOOTLIGHTS = 5.4 / 16;

    /** A toy theatre: a gold frame with a swag and a star, rose drapes at its sides, stars on its back wall, footlights. */
    private static Art theatre() {
        Model m = new Model("castle_theatre", GOLD, GOLD_DARK, GOLD_LIGHT, ROSE, 0xC93A74, 0x3E3A8C, 0xFFF1A8, 0xFFE3EF, PINK, 0xD98C50);
        m.box(-15, 0, -7.4, 15, 1.4, 7.4, 1).box(-14.4, 1.4, -6.8, 14.4, 4, 6.8, 7).box(-14.8, 4, -7.2, 14.8, 4.6, 7.2, 9);
        for (int i = -2; i <= 2; i++) { // hearts along the front
            m.box(i * 5.4 - 1.5, 2.4, -7.2, i * 5.4 + 1.5, 3.4, -6.8, 3).box(i * 5.4 - 0.8, 1.8, -7.2, i * 5.4 + 0.8, 2.4, -6.8, 3);
        }
        m.box(-14, 4.6, 5.8, 14, 26, 6.8, 5); // the night behind
        m.box(-14.4, 4.6, -6.4, -12.6, 26, 6.8, 0).box(12.6, 4.6, -6.4, 14.4, 26, 6.8, 0);
        m.box(-15, 24, -6.9, 15, 26.4, 7, 0).box(-15.6, 26.4, -7.3, 15.6, 27.4, 7.3, 1);
        for (int s = -1; s <= 1; s += 2) { // drapes held at the sides
            m.box(s * 9.2, 17, -5.6, s * 12.6, 24, -4, 3).box(s * 10.4, 10.6, -5.6, s * 12.6, 17, -4, 4)
                    .box(s * 9.8, 4.6, -5.6, s * 12.6, 10, -4, 3).box(s * 10, 9.8, -5.9, s * 12.8, 10.8, -3.7, 2);
            m.ball(s * 13.5, 27.4, 0, 1.9, 3.4, 4, 2);
        }
        for (int i = 0; i < 7; i++) { // the swag
            double x = -12 + i * 4;
            double deep = 2.2 + 1.8 * Math.abs(i - 3) / 3;
            m.box(x - 2, 24 - deep, -6.5, x + 2, 24, -5.7, i % 2 == 0 ? 3 : 4).box(x - 2, 24 - deep - 0.6, -6.6, x + 2, 24 - deep, -5.6, 2);
        }
        m.glow(true);
        for (double[] s : new double[][]{{-8, 20.6}, {-3.6, 17}, {1.4, 21}, {6.6, 18}, {-7, 13}, {8.4, 12.6}, {3.2, 14.4}}) {
            m.box(s[0] - 0.9, s[1] - 0.3, 5.5, s[0] + 0.9, s[1] + 0.3, 5.8, 6).box(s[0] - 0.3, s[1] - 0.9, 5.45, s[0] + 0.3, s[1] + 0.9, 5.75, 6);
        }
        for (int i = 0; i < 6; i++) {
            m.block(-10 + i * 4, 4.6, -6.5, 1.5, 1.1, 1, 6);
        }
        m.box(-1.2, 27.4, -1, 1.2, 31.6, 1, 6).box(-3, 28.8, -1, 3, 30.4, 1, 6).box(-2.2, 27.4, -0.9, -0.8, 28.8, 0.9, 6)
                .box(0.8, 27.4, -0.9, 2.2, 28.8, 0.9, 6);
        m.glow(false);
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 1.8, 0.28, 0.9).plain(Material.BLUE_WOOL, 0, 0.28, 0.39, 1.75, 1.34, 0.06)
                .plain(Material.GOLD_BLOCK, 0, 1.5, 0, 1.9, 0.2, 0.9).plain(Material.GOLD_BLOCK, -0.84, 0.28, 0, 0.11, 1.22, 0.84)
                .plain(Material.GOLD_BLOCK, 0.84, 0.28, 0, 0.11, 1.22, 0.84).plain(Material.GLOWSTONE, 0, 1.7, 0, 0.25, 0.25, 0.25).done();
    }

    /** The theatre's curtain, shut: it stands before the boards with its foot on them. */
    private static Art drapes() {
        Model m = new Model("castle_theatre_curtain", ROSE, 0xC93A74, GOLD_LIGHT, 0xFF7FB0);
        for (int i = 0; i < 12; i++) {
            double x = -12.6 + i * 2.1;
            m.box(x, 0, i % 2 == 0 ? -0.5 : 0, x + 2.1, 19.4, 0.8, i % 3 == 0 ? 3 : i % 2 == 0 ? 0 : 1);
        }
        m.box(-12.6, 0, -0.8, -0.1, 0.9, -0.5, 2).box(0.1, 0, -0.8, 12.6, 0.9, -0.5, 2).box(-0.15, 0.9, -0.8, 0.15, 19.4, -0.5, 2);
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 1.58, 1.2, 0.06).done();
    }
}
