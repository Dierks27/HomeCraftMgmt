package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.CastleArt.Art;
import com.dierks.homecraft.pack.CastleArt.Model;
import org.bukkit.Material;

import java.util.List;

/**
 * The castle's own pictures: what is behind a doorway (the teapot of {@link CastleTeaArt}, a music note, a tiara, a
 * house, a bell, a gift), the three rose lamps and their bud, the hand that says "tap this", the parrot's perch, the
 * portcullis, the pennants, the mirror's frame, the three animals of how hard a game is with their stands and the picture
 * that says "play this one", the open book that tells how to play, and the toy castle that stands in the Clubhouse.
 */
public final class CastleSignArt {

    private static final int GOLD = 0xF6C645;
    private static final int GOLD_DARK = 0xC98A1E;
    private static final int GOLD_LIGHT = 0xFFE795;
    private static final int WHITE = 0xFFFFFF;
    private static final int PINK = 0xFF8FBE;
    private static final int ROSE = 0xF2558F;
    private static final int LEAF = 0x5DB548;

    private CastleSignArt() {
    }

    static List<Art> all() {
        return List.of(note(), bowTie(), tiara(), house(), bell(), gift(), rose(true), rose(false), bud(), portcullis(), pennant(), mirror(),
                turtle(), rabbit(), fox(), grey(turtle()), grey(rabbit()), grey(fox()),
                stand("easy", 1, 0x58C24C, 0x2F9A3A, Material.LIME_WOOL), stand("normal", 2, 0xFFD21E, 0xD98E00, Material.YELLOW_WOOL),
                stand("hard", 3, 0xF03C4C, 0xC4243A, Material.RED_WOOL), play(), again(), tap(), perch(), reading(), rules(), toy());
    }

    /** The same animal in stone: a level nobody has finished yet. */
    private static Art grey(Art of) {
        int[] to = new int[of.swatches().length];
        for (int i = 0; i < to.length; i++) {
            int c = of.swatches()[i];
            double lit = ((c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.59 + (c & 255) * 0.11) / 255;
            int g = (int) (70 + 95 * lit);
            to[i] = g << 16 | g << 8 | Math.min(255, g + 10);
        }
        return new Art(of.name() + "_grey", to, of.cubes(), List.of(new CastleArt.Part(Material.GRAY_DYE, 0, 0, 0, 0.6, 0.6, 0.6)));
    }

    /** Two notes joined, for the ballroom. */
    private static Art note() {
        Model m = new Model("castle_note", 0x8A5BE8, 0xB48CFF, 0x5F37BC, PINK, 0xFFC5DF);
        for (double x : new double[]{-4.2, 4.2}) {
            int c = x < 0 ? 0 : 3;
            m.wheel(x - 0.8, 2.6, 2.6, -1.4, 1.4, c).block(x - 1.6, 3.2, -1.6, 1.2, 1, 0.4, x < 0 ? 1 : 4);
            m.box(x + 0.8, 2.8, -0.8, x + 2, 13, 0.8, 2);
        }
        m.box(-3.4, 11.4, -0.9, 6.2, 14.2, 0.9, 0).box(-3.4, 13.2, -1.1, 6.2, 14.2, 1.1, 1);
        return m.flip().plain(Material.NOTE_BLOCK, 0.8).done();
    }

    /** A black bow tie on a white shirt front, for a gentleman. */
    private static Art bowTie() {
        Model m = new Model("castle_bow_tie", 0x23252F, 0x4A4E60, 0x8A90A8, WHITE, 0xDDE1EC, 0x343848, GOLD);
        m.box(-6, 0, 0, 6, 12, 1, 3).box(-6, 12, 0, -2, 14, 1, 3).box(2, 12, 0, 6, 14, 1, 3); // the shirt and its collar
        m.box(-3.4, 0, -0.15, -2.8, 6, 0, 4).box(2.8, 0, -0.15, 3.4, 6, 0, 4);
        for (int s = -1; s <= 1; s += 2) { // the lapels at its sides, and the tie's two ends
            m.box(s * 5, 0, -0.6, s * 7.4, 8, 0.2, 5).box(s * 6, 8, -0.6, s * 7.4, 13, 0.2, 5);
            m.box(s * 1.2, 7.6, -1.6, s * 3, 11.2, -0.2, 0).box(s * 3, 6.8, -1.7, s * 4.8, 12, -0.2, 0)
                    .box(s * 4.8, 6, -1.8, s * 6.6, 12.8, -0.2, 0).box(s * 2, 9.6, -1.95, s * 5.8, 10.6, -1.5, 1);
        }
        m.box(-1.4, 7.6, -2.3, 1.4, 11.2, 0, 1).box(-1, 9.6, -2.5, 0.2, 10.8, -2.2, 2);
        m.block(0, 1.2, -0.2, 1.1, 1.1, 0.5, 6).block(0, 4, -0.2, 1.1, 1.1, 0.5, 6);
        return m.plain(Material.WHITE_WOOL, 0, 0, 0.05, 0.7, 0.75, 0.05).plain(Material.BLACK_WOOL, 0, 0.42, 0, 0.8, 0.28, 0.14)
                .done();
    }

    /** A gold tiara with a big pink jewel, for the lost tiara. */
    private static Art tiara() {
        Model m = new Model("castle_tiara", GOLD, GOLD_DARK, GOLD_LIGHT, ROSE, 0xFFB3D1, 0x5AA9FF, 0x57D08A);
        m.box(-7, 0, -4, 7, 1.8, -2.8, 0).box(-7, 0, -2.8, -5.8, 1.8, 3.4, 0).box(5.8, 0, -2.8, 7, 1.8, 3.4, 0)
                .box(-7.2, -0.3, -4.2, 7.2, 0.4, -2.7, 1);
        m.box(-4.8, 1.8, -3.9, 4.8, 3.4, -2.9, 0).box(-3.4, 3.4, -3.9, 3.4, 5, -2.9, 0).box(-2.2, 5, -3.9, 2.2, 7.4, -2.9, 0)
                .box(-1.2, 7.4, -3.8, 1.2, 9.4, -3, 0).box(-0.6, 9.4, -3.7, 0.6, 10.8, -3.1, 2);
        m.wheel(0, 5, 1.9, -4.9, -3.9, 3).block(-0.5, 5.4, -5.1, 0.9, 0.9, 0.3, 4);
        for (double x : new double[]{-6.2, 6.2}) {
            m.block(x, 1.8, -3.4, 1.3, 2.4, 1, 0).block(x, 4.2, -3.4, 1.2, 1.2, 1.2, 5);
        }
        for (double x : new double[]{-3.8, 3.8}) {
            m.block(x, 3.4, -3.4, 1.2, 1.6, 1, 0).block(x, 1.4, -4.2, 1.2, 1.2, 0.6, 6).block(x, 5, -3.4, 1.1, 1.1, 1.1, 3);
        }
        return m.plain(Material.GOLDEN_HELMET, 0.8).done();
    }

    /** A pink house with a heart over its door, for the ways home. */
    private static Art house() {
        Model m = new Model("castle_house", 0xFFE9F2, 0xE86FA4, 0xC94F88, 0x9C6036, GOLD, 0x9CD8FF, ROSE, WHITE);
        m.box(-5, 0, -4, 5, 6.6, 4, 0);
        for (int i = 0; i < 6; i++) { // the roof, step by step, its gable to the front
            m.box(-6.6 + i * 1.1, 6 + i, -5, 6.6 - i * 1.1, 7 + i, 5, i % 2 == 0 ? 1 : 2);
        }
        m.box(3, 8.4, 0.6, 4.8, 13, 2.4, 7).box(2.8, 13, 0.4, 5, 13.8, 2.6, 2);
        m.box(-1.6, 0, -4.4, 1.6, 4.8, -4, 3).box(-1.2, 4.8, -4.4, 1.2, 5.4, -4, 3).box(0.7, 2.2, -4.7, 1.2, 2.7, -4.4, 4);
        for (double x : new double[]{-3.4, 3.4}) {
            m.block(x, 2.2, -4.1, 1.9, 2.2, 0.5, 5).block(x, 1.7, -4.2, 2.3, 0.5, 0.8, 7);
        }
        m.block(-0.8, 8.2, -5.1, 1.3, 1.3, 0.6, 6).block(0.8, 8.2, -5.1, 1.3, 1.3, 0.6, 6).block(0, 7.4, -5.1, 2.4, 1, 0.6, 6)
                .block(0, 6.7, -5.1, 1, 0.8, 0.6, 6);
        return m.plain(Material.RED_BED, 0.8).done();
    }

    /** A gold bell with a pink bow, for the tower. */
    private static Art bell() {
        Model m = new Model("castle_bell", GOLD, GOLD_DARK, GOLD_LIGHT, PINK, ROSE);
        m.disc(0, 0, 1.4, 0, 1.6, 1).disc(0, 0, 5.8, 1.2, 2.6, 1).disc(0, 0, 5, 2.6, 4.6, 0).disc(0, 0, 4.3, 4.6, 7.6, 0)
                .disc(0, 0, 3.6, 7.6, 9.4, 0).disc(0, 0, 2.4, 9.4, 10.4, 2);
        m.block(-2, 5, -4.3, 1, 3, 0.6, 2);
        m.box(-4.6, 9.8, -1.6, -1, 13, 0.6, 3).box(1, 9.8, -1.6, 4.6, 13, 0.6, 3).box(-1.1, 10.4, -2, 1.1, 12.6, 0.9, 4);
        return m.plain(Material.BELL, 0.9).done();
    }

    /** A wrapped box with a gold bow. */
    private static Art gift() {
        Model m = new Model("castle_gift", PINK, 0xE86FA4, GOLD, GOLD_DARK, WHITE);
        m.box(-5, 0, -5, 5, 8, 5, 0).box(-5.6, 8, -5.6, 5.6, 10.4, 5.6, 1);
        m.box(-1.2, 0, -5.3, 1.2, 8, 5.3, 2).box(-5.3, 0, -1.2, 5.3, 8, 1.2, 2).box(-1.3, 8, -5.9, 1.3, 10.6, 5.9, 2)
                .box(-5.9, 8, -1.3, 5.9, 10.65, 1.3, 2);
        m.box(-4.8, 10.6, -0.9, -0.8, 13.8, 0.9, 2).box(0.8, 10.6, -0.9, 4.8, 13.8, 0.9, 2).box(-3.6, 11.6, -1, -1.6, 12.8, 1,
                3).box(1.6, 11.6, -1, 3.6, 12.8, 1, 3).block(0, 10.6, 0, 2, 2.4, 2.2, 2);
        for (double[] d : new double[][]{{-3.2, 2}, {3.2, 5}, {-3.2, 5.6}, {3.2, 1.8}}) {
            m.block(d[0], d[1], -5.05, 1, 1, 0.3, 4);
        }
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 0.66, 0.6, 0.66).plain(Material.GOLD_BLOCK, 0, 0, 0, 0.16, 0.62, 0.69)
                .plain(Material.GOLD_BLOCK, 0, 0.62, 0, 0.4, 0.18, 0.16).done();
    }

    /** A rose on a gold hook, glowing, or grey and asleep. */
    private static Art rose(boolean lit) {
        Model m = lit ? new Model("castle_rose_lit", 0xFF4F86, 0xFF7FA8, 0xFFB6CF, 0xFFE98C, LEAF, GOLD, 0xD92C66)
                : new Model("castle_rose", 0x9A8FA0, 0xAFA5B5, 0xC3BAC8, 0xB8AFBE, 0x71866E, GOLD_DARK, 0x857A8C);
        m.block(0, 0, 0, 0.9, 5, 0.9, 4).block(-1.9, 2, 0, 3, 0.9, 1.4, 4).block(1.9, 3, 0, 3, 0.9, 1.4, 4);
        m.glow(lit);
        m.wheel(0, 9, 5.2, -0.4, 1.6, 6).wheel(0, 9, 4.6, -1.4, -0.4, 0);
        for (int i = 0; i < 5; i++) { // five petals round the heart
            double a = Math.PI * 2 / 5 * i;
            m.wheel(Math.sin(a) * 3.1, 9 + Math.cos(a) * 3.1, 1.9, -2.2 - i * 0.06, -1.4, i % 2 == 0 ? 1 : 0);
        }
        m.wheel(0, 9, 2, -3, -2, 2).wheel(0, 9, 1.1, -3.5, -3, 3);
        m.glow(false).block(0, 13.8, 0.6, 0.8, 1.8, 0.8, 5).block(0, 15.4, 1.2, 0.8, 0.7, 2, 5);
        return m.plain(lit ? Material.POPPY : Material.WITHER_ROSE, 0.9).done();
    }

    /** The same rose, still shut: something was begun there and waits to be gone on with. */
    private static Art bud() {
        Model m = new Model("castle_rose_bud", 0xE23E78, 0xFF6F9F, 0xFFA3C3, LEAF, 0x3F8E38, GOLD_DARK);
        m.block(0, 0, 0, 0.9, 6, 0.9, 3).block(-1.9, 2, 0, 3, 0.9, 1.4, 3).block(1.9, 3, 0, 3, 0.9, 1.4, 3);
        m.disc(0, 0, 1.6, 5.4, 6.4, 4).disc(0, 0, 2.6, 6.4, 7.4, 4).disc(0, 0, 2.9, 7.4, 10.4, 0).disc(0, 0, 2.2, 10.4, 12, 1)
                .disc(0, 0, 1.2, 12, 13, 2);
        for (int s = -1; s <= 1; s += 2) { // the green leaves that still hold it
            m.box(s * 2, 7, -1.2, s * 3.4, 10, 1.2, 3).box(s * 2.4, 10, -0.7, s * 3.1, 11.4, 0.7, 3);
        }
        m.box(-1.2, 7, -3.5, 1.2, 9.4, -2.6, 3).box(-0.6, 9.4, -3.3, 0.6, 10.6, -2.6, 3).box(-0.4, 10.4, -2.5, 1.6, 11.6, -1.9, 2);
        m.block(0, 13, 0.6, 0.8, 2.6, 0.8, 5).block(0, 15.4, 1.2, 0.8, 0.7, 2, 5);
        return m.plain(Material.PINK_TULIP, 0.9).done();
    }

    /** The gate's golden grille, a quarter of its size: five blocks wide and eight high when it is drawn. */
    private static Art portcullis() {
        Model m = new Model("castle_portcullis", GOLD, GOLD_DARK, GOLD_LIGHT, ROSE);
        for (int i = 0; i < 6; i++) {
            double x = -8.5 + i * 3.4;
            m.box(x - 0.45, 1.6, -0.5, x + 0.45, 32, 0.5, 0).box(x - 0.3, 0.7, -0.35, x + 0.3, 1.6, 0.35, 2)
                    .box(x - 0.15, 0, -0.2, x + 0.15, 0.7, 0.2, 2);
        }
        for (int i = 0; i < 7; i++) {
            double y = 3 + i * 4.4;
            m.box(-10, y, -0.35, 10, y + 0.8, 0.35, 1);
            for (int k = 0; k < 6; k++) {
                m.block(-8.5 + k * 3.4, y, 0, 1.3, 0.8, 1.3, 2);
            }
        }
        m.wheel(0, 12.2, 2.2, -0.9, 0.9, 3).wheel(0, 12.2, 1.2, -1.1, 1.1, 2);
        double q = 1 / PORTCULLIS_SCALE;
        for (double x : new double[]{-2, 0, 2}) {
            m.plain(Material.GOLD_BLOCK, x * q, 0, 0, 0.18 * q, 8 * q, 0.18 * q);
        }
        for (double y : new double[]{1, 3.2, 5.4}) {
            m.plain(Material.GOLD_BLOCK, 0, y * q, 0, 5 * q, 0.18 * q, 0.14 * q);
        }
        return m.done();
    }

    /** How much bigger than its model the portcullis is drawn. */
    public static final double PORTCULLIS_SCALE = 4;

    /** A swallow-tailed pink flag, flying from a tower's tip. */
    private static Art pennant() {
        Model m = new Model("castle_pennant", 0xFF6FA8, 0xFFA3C8, GOLD, WHITE);
        m.box(-0.4, 0, -0.4, 0.4, 14, 0.4, 2).block(0, 14, 0, 1.6, 1.4, 1.6, 2);
        m.box(0.4, 6.6, -0.3, 5, 13.4, 0.3, 0).box(5, 7, -0.3, 9, 13, 0.3, 0).box(9, 10.6, -0.3, 13, 12.6, 0.3, 1)
                .box(9, 7.4, -0.3, 13, 9.4, 0.3, 1).box(0.4, 9.4, -0.4, 9, 10.6, 0.4, 3);
        return m.plain(Material.GOLD_BLOCK, 0, 0, 0, 0.06, 0.9, 0.06).plain(Material.PINK_WOOL, 0.42, 0.42, 0, 0.8, 0.42,
                0.05).done();
    }

    /** The dressing mirror's gold frame, half its size; the glass and whoever is in it are the game's own. */
    private static Art mirror() {
        Model m = new Model("castle_mirror", GOLD, GOLD_DARK, GOLD_LIGHT, ROSE, 0xFFB3D1, 0x9CD8FF);
        m.box(-7.6, 0, -0.8, -5.8, 20, 0.8, 0).box(5.8, 0, -0.8, 7.6, 20, 0.8, 0).box(-7.6, 0, -0.9, 7.6, 1, 0.9, 1);
        m.box(-7, 20, -0.8, -4.4, 21.6, 0.8, 0).box(4.4, 20, -0.8, 7, 21.6, 0.8, 0).box(-5.4, 21.6, -0.8, 5.4, 23.2, 0.8, 0)
                .box(-5.8, 1, -0.6, -5.4, 20, 0.6, 1).box(5.4, 1, -0.6, 5.8, 20, 0.6, 1);
        for (double x : new double[]{-6.7, 6.7}) { // roses at the corners, pearls down the sides
            m.wheel(x, 20.6, 1.7, -1.5, -0.8, 3).wheel(x, 20.6, 0.9, -1.8, -1.5, 4).wheel(x, 1.2, 1.7, -1.5, -0.8, 3)
                    .wheel(x, 1.2, 0.9, -1.8, -1.5, 4);
            for (int i = 0; i < 5; i++) {
                m.block(x, 4.4 + i * 3, -0.95, 0.9, 0.9, 0.4, 2);
            }
        }
        m.box(-3, 23.2, -0.7, 3, 24.6, 0.7, 0).block(-2.5, 24.6, 0, 1, 1.8, 1, 0).block(0, 24.6, 0, 1.2, 2.8, 1, 0).block(2.5,
                24.6, 0, 1, 1.8, 1, 0).block(0, 27.4, 0, 1, 1, 1, 3).block(-2.5, 26.4, 0, 0.9, 0.9, 0.9, 5).block(2.5, 26.4, 0,
                0.9, 0.9, 0.9, 5);
        double h = 1 / MIRROR_SCALE;
        return m.plain(Material.GOLD_BLOCK, -0.84 * h, 0, 0, 0.16 * h, 2.6 * h, 0.16 * h)
                .plain(Material.GOLD_BLOCK, 0.84 * h, 0, 0, 0.16 * h, 2.6 * h, 0.16 * h)
                .plain(Material.GOLD_BLOCK, 0, 2.6 * h, 0, 1.84 * h, 0.16 * h, 0.16 * h).done();
    }

    /** How much bigger than its model the mirror is drawn. */
    public static final double MIRROR_SCALE = 1.9;

    // ---- how hard: a turtle, a rabbit, a fox ---------------------------------------------------------------------------------

    private static Art turtle() {
        Model m = new Model("castle_level_easy", 0x6FCB62, 0x4F9E47, 0x9BE28C, 0x8A6A3A, 0xB58E52, 0x222222, WHITE, 0xFFB3C8);
        m.ball(0, 2.4, 1, 5.4, 6, 5, 3).disc(0, 1, 5.7, 2.6, 3.6, 4);
        for (double[] s : new double[][]{{0, 0.8}, {-2.8, 2.6}, {2.8, 2.6}, {-2.8, -1.6}, {2.8, -1.6}}) {
            m.block(s[0], s[0] == 0 ? 8 : 7.1, s[1], 1.9, 0.5, 1.9, 4);
        }
        for (double[] l : new double[][]{{-4, -3}, {4, -3}, {-4, 5}, {4, 5}}) {
            m.block(l[0], 0, l[1], 2.6, 2.6, 2.6, 0);
        }
        m.block(0, 2.6, -6.4, 5.4, 5, 4.4, 0).block(0, 2.4, -6.8, 4.6, 1.2, 4, 2);
        eyes(m, 1.7, 4.8, -8.6, 5, 6);
        m.block(-2.2, 3.9, -8.7, 0.9, 0.7, 0.3, 7).block(2.2, 3.9, -8.7, 0.9, 0.7, 0.3, 7).block(0, 1.6, 6.8, 1.4, 1.4, 2, 0);
        return m.plain(Material.TURTLE_SPAWN_EGG, 0.75).done();
    }

    private static Art rabbit() {
        Model m = new Model("castle_level_normal", 0xF3E6D6, 0xDCC6AC, 0xFFB3C8, WHITE, 0xF27C9E, 0x222222, WHITE);
        m.ball(0, 0, 2, 4.2, 7, 4, 0).block(0, 1.6, -2.2, 4.4, 4.2, 1, 3).ball(0, 1.6, 6.2, 1.8, 3, 3, 3);
        for (double x : new double[]{-2.4, 2.4}) {
            m.block(x, 0, -2.4, 2.2, 1.4, 4, 1).block(x, 1.4, -2.6, 1.6, 2.6, 1.6, 0);
            m.box(x - 1.1, 11.6, -1.4, x + 1.1, 18, 0, 0).box(x - 0.6, 12, -1.6, x + 0.6, 17.2, -1.3, 2);
        }
        m.block(0, 5.8, -1, 6.6, 6, 5.4, 0).block(0, 6.2, -3.9, 3.4, 2.2, 0.8, 3).block(0, 7.9, -4.3, 1, 0.8, 0.5, 4);
        eyes(m, 2, 8.6, -3.8, 5, 6);
        m.block(-2.6, 7.2, -3.8, 1.1, 0.8, 0.3, 2).block(2.6, 7.2, -3.8, 1.1, 0.8, 0.3, 2);
        return m.plain(Material.RABBIT_SPAWN_EGG, 0.75).done();
    }

    private static Art fox() {
        Model m = new Model("castle_level_hard", 0xF08A34, 0xCF6A1E, WHITE, 0x4A3026, 0xFFB3C8, 0x222222, WHITE);
        m.ball(0, 0, 2, 4, 7, 4, 0).block(0, 1, -2, 4, 5, 1, 2);
        for (double x : new double[]{-2.4, 2.4}) {
            m.block(x, 0, -2.6, 2, 1.6, 2.4, 3).block(x, 1.6, -2.4, 1.6, 3, 1.6, 0);
            m.box(x - 1.3, 11.4, -1.2, x + 1.3, 13.4, 0.2, 0).box(x - 0.8, 13.4, -1.1, x + 0.8, 14.8, 0.1, 3)
                    .box(x - 0.7, 11.6, -1.4, x + 0.7, 13, -1.1, 4);
        }
        m.block(0, 5.6, -1, 7.4, 6, 5.4, 0).block(0, 5.8, -4.8, 3, 2.4, 2.4, 2).block(0, 7.7, -6, 1.2, 0.9, 0.6, 3)
                .box(-3.75, 5.6, -3.9, -1.8, 7.6, -1, 2).box(1.8, 5.6, -3.9, 3.75, 7.6, -1, 2);
        eyes(m, 2.2, 8.6, -3.8, 5, 6);
        m.block(5, 0.6, 5, 3.4, 3, 5, 0).block(5.6, 1.6, 3, 3.2, 4.6, 3.4, 1).block(5.8, 6, 2.6, 2.6, 2.4, 2.8, 2);
        return m.plain(Material.FOX_SPAWN_EGG, 0.75).done();
    }

    /** Two round dark eyes with a white glint. */
    private static void eyes(Model m, double x, double y, double z, int dark, int glint) {
        for (double e : new double[]{-x, x}) {
            m.block(e, y, z, 1.5, 1.9, 0.4, dark).block(e - 0.3, y + 1, z - 0.2, 0.6, 0.6, 0.3, glint);
        }
    }

    /**
     * The little stand the turtle, the rabbit or the fox sits on: a round cushion on a gold foot, green, yellow or red, and
     * from its tray hangs a sign with one, two or three stars.
     */
    private static Art stand(String level, int stars, int colour, int dark, Material wool) {
        Model m = new Model("castle_level_stand_" + level, GOLD, GOLD_DARK, colour, CastleArt.shade(colour, 1.2), WHITE, dark, 0xFFFBE0);
        m.disc(0, 0, 4.4, 0, 1, 1).disc(0, 0, 3, 1, 1.8, 0).block(0, 1.8, 0, 2, 8, 2, 0).disc(0, 0, 2, 5, 5.8, 1)
                .disc(0, 0, 5.6, 9.8, 10.8, 0).disc(0, 0, 5.4, 10.8, 12.4, 2).disc(0, 0, 4.4, 12.4, 13, 3);
        m.box(-6.3, 3.9, -6.1, 6.3, 9.8, -5.5, 0).box(-5.9, 4.3, -6.3, 5.9, 9.4, -6.1, 5);
        for (int n = 0; n < stars; n++) {
            star(m.glow(true), (n - (stars - 1) / 2.0) * 3.85, 5.2, -6.6, 0.49, 6);
        }
        m.glow(false);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            m.block(Math.sin(a) * 5.2, 9.2, Math.cos(a) * 5.2, 1.1, 1.1, 1.1, 4);
        }
        m.plain(Material.QUARTZ_PILLAR, 0, 0, 0, 0.3, 0.62, 0.3).plain(wool, 0, 0.62, 0, 0.66, 0.2, 0.66);
        for (int n = 0; n < stars; n++) {
            m.plain(Material.NETHER_STAR, (n - (stars - 1) / 2.0) * 0.24, 0.3, -0.38, 0.26, 0.26, 0.26);
        }
        return m.done();
    }

    /** A star with five points, seven dots wide and high, its foot's middle at x and y. */
    private static void star(Model m, double x, double y, double z, double dot, int swatch) {
        m.box(x - 3.5 * dot, y, z, x - 1.5 * dot, y + dot, z + 0.3, swatch).box(x + 1.5 * dot, y, z, x + 3.5 * dot, y + dot, z + 0.3, swatch);
        m.box(x - 2.5 * dot, y + dot, z, x - 0.5 * dot, y + 2 * dot, z + 0.3, swatch)
                .box(x + 0.5 * dot, y + dot, z, x + 2.5 * dot, y + 2 * dot, z + 0.3, swatch);
        int row = 2;
        for (double wide : new double[]{4, 5, 7, 2, 1}) {
            m.block(x, y + row * dot, z + 0.15, wide * dot, dot, 0.3, swatch);
            row++;
        }
    }

    /** Play this one: a white arrow on a round green button. */
    private static Art play() {
        Model m = new Model("castle_play", WHITE, 0x37B34A, 0x258A36, 0x66D977);
        m.glow(true).wheel(0, 8, 7.6, -0.4, 0.8, 0).wheel(0, 8, 6.6, -0.8, -0.4, 1);
        for (int i = 0; i < 8; i++) { // narrower and narrower, to the right
            double high = 3.9 - i * 0.5;
            m.box(-2.6 + i * 0.85, 8 - high, -1.3, -1.75 + i * 0.85, 8 + high, -0.8, 0);
        }
        return m.flip().plain(Material.LIME_CONCRETE, 0, 0.05, 0, 0.85, 0.85, 0.08).plain(Material.WHITE_CONCRETE, -0.1, 0.33, -0.05, 0.3, 0.3,
                0.08).plain(Material.WHITE_CONCRETE, 0.12, 0.2, -0.05, 0.16, 0.56, 0.08).done();
    }

    /** Look once more: an eye, and round it an arrow that comes back to where it began. */
    private static Art again() {
        Model m = new Model("castle_again", GOLD, GOLD_LIGHT, WHITE, 0x4FA3F7, 0x1C2C55, 0x8A5BE8);
        m.glow(true);
        for (int i = 0; i <= 24; i++) { // most of a ring, from the arrow's head on
            double a = Math.toRadians(62 + i * 11.6);
            m.block(Math.sin(a) * 7.4, 8 + Math.cos(a) * 7.4 - 0.95, i % 2 * 0.02, 1.9, 1.9, 1.2, 0);
        }
        for (int i = 0; i < 5; i++) { // its head, at the end of the way round
            double w = 6 - i * 1.3;
            m.box(-1.2 + i * 0.9, 15.4 - w / 2, -0.9, -0.3 + i * 0.9, 15.4 + w / 2, 0.9, 1);
        }
        m.wheel(0, 7.8, 4.6, -0.5, 0.5, 5).wheel(0, 7.8, 3.9, -0.9, -0.5, 2).wheel(0, 7.8, 2.5, -1.3, -0.9, 3)
                .wheel(0, 7.8, 1.3, -1.6, -1.3, 4).block(-0.8, 8.4, -1.8, 0.9, 0.9, 0.3, 2);
        return m.flip().plain(Material.ENDER_EYE, 0, 0.1, 0, 0.6, 0.6, 0.6).plain(Material.CLOCK, 0.3, 0, -0.05, 0.35, 0.35, 0.35).done();
    }

    /** Tap this: a white glove, its finger up at the thing, and three little rays round the tip. */
    private static Art tap() {
        Model m = new Model("castle_tap", WHITE, 0xD9D2E6, PINK, ROSE, 0x8E82A8, 0xFFD94F);
        m.glow(true).box(-2.6, 0, -2, 3.8, 2.4, 2, 2).box(-2.9, 2, -2.3, 4.1, 3.2, 2.3, 3); // the cuff
        m.box(-3.2, 3.2, -1.6, 4.4, 8.4, 1.6, 0).box(-3.2, 8.4, -1.6, -0.6, 14, 1, 0).box(-2.8, 14, -1.3, -1, 14.9, 0.7, 0);
        for (int i = 0; i < 3; i++) { // the other fingers are folded
            m.box(-0.3 + i * 1.65, 5.2, -2.3, 1.1 + i * 1.65, 9.4 - i * 0.5, 0.8, 0).box(-0.6 + i * 1.65, 5.2, -2, -0.3 + i * 1.65, 8.8 - i * 0.4,
                    -1.5, 4);
        }
        m.box(-4.8, 4.4, -2, -3.2, 7.6, 0.8, 0).box(-3.2, 4.2, -2.2, -0.9, 5.8, -1.5, 0).box(-3.2, 5.8, -1.8, -0.9, 6.1, -1.5, 4);
        m.box(-2.4, 16, -0.5, -1.4, 18.4, 0.3, 5).box(-6.4, 13.6, -0.5, -4.2, 14.6, 0.3, 5).box(0.4, 13.6, -0.5, 2.6, 14.6, 0.3, 5);
        return m.flip().plain(Material.QUARTZ_BLOCK, 0, 0.1, 0, 0.45, 0.4, 0.2).plain(Material.QUARTZ_BLOCK, -0.12, 0.45, 0, 0.16, 0.42, 0.16)
                .plain(Material.PINK_WOOL, 0, 0, 0, 0.45, 0.14, 0.24).done();
    }

    /** Where the parrot sits and waits for somebody to look the other way: a gold stand with a bar, a little cup at each end. */
    private static Art perch() {
        Model m = new Model("castle_perch", GOLD, GOLD_DARK, GOLD_LIGHT, PINK, ROSE);
        m.disc(0, 0, 4.6, 0, 1, 1).disc(0, 0, 3.2, 1, 1.8, 0).block(0, 1.8, 0, 1.4, 15, 1.4, 0).disc(0, 0, 1.6, 8, 9, 1);
        m.box(-5.4, 16.2, -0.8, 5.4, 17.8, 0.8, 2).box(-2.6, 15.9, -1.1, 2.6, 18, 1.1, 3);
        for (int s = -1; s <= 1; s += 2) {
            m.block(s * 5.8, 15.8, 0, 1.6, 2.4, 1.6, 4);
        }
        return m.plain(Material.QUARTZ_PILLAR, 0, 0, 0, 0.12, 1.05, 0.12).plain(Material.GOLD_BLOCK, 0, 1, 0, 0.7, 0.1, 0.1).done();
    }

    /** The gold stand of an open book, with a ledge to lay it on. */
    private static Art reading() {
        Model m = new Model("castle_reading_stand", GOLD, GOLD_DARK, GOLD_LIGHT, WHITE, PINK, ROSE);
        m.disc(0, 0, 4.4, 0, 1, 1).disc(0, 0, 3, 1, 1.8, 0).block(0, 1.8, 0, 2, 9.6, 2, 3).disc(0, 0, 1.8, 4.6, 5.4, 0)
                .disc(0, 0, 2.6, 10, 11.2, 0);
        for (int s = -1; s <= 1; s += 2) { // a bow round it
            m.box(s * 0.8, 7.2, -1.9, s * 3.4, 9.4, -1, 4).box(s * 0.5, 4.8, -1.8, s * 1.7, 7.4, -1, 4);
        }
        m.box(-0.8, 7.4, -2.2, 0.8, 9.2, -0.9, 5);
        return m.plain(Material.QUARTZ_PILLAR, 0, 0.06, 0, 0.16, 0.66, 0.16).plain(Material.GOLD_BLOCK, 0, 0, 0, 0.5, 0.07, 0.5).done();
    }

    /**
     * An open book lying flat, its top away from whoever reads in it: a heart on one page and lines
     * to read on the other. It is laid on its stand aslant.
     */
    private static Art rules() {
        Model m = new Model("castle_rules", ROSE, 0xC23A74, 0xFFFBF0, 0xEDE4D2, 0x9A7FC0, PINK, GOLD, GOLD_LIGHT);
        m.box(-9, 0, -6.2, 9, 0.7, 6.2, 0).box(-0.6, -0.2, -6.3, 0.6, 0.8, 6.3, 1);
        for (int s = -1; s <= 1; s += 2) {
            m.box(s * 0.2, 0.7, -5.6, s * 8.3, 1.5, 5.6, 3).box(s * 0.2, 1.5, -5.5, s * 8, 1.8, 5.5, 2)
                    .box(s * 0.5, 1.8, -5.5, s * 5.4, 2.1, 5.5, 2).box(s * 0.8, 2.1, -5.5, s * 3, 2.4, 5.5, 2); // they rise to the fold
            for (int t = -1; t <= 1; t += 2) {
                m.block(s * 8.5, -0.2, t * 5.7, 1.6, 1.2, 1.6, 6);
            }
        }
        for (int i = 0; i < 5; i++) { // lines to read, on the left as one reads
            double z = 3.6 - i * 1.9;
            m.box(5.6, 1.8, z, 7.4, 1.88, z + 0.7, 4).box(3.2, 2.1, z, 5.4, 2.18, z + 0.7, 4);
            if (i < 4) {
                m.box(1.2, 2.4, z, 3, 2.48, z + 0.7, 4);
            }
        }
        String[] heart = {".xx.xx.", "xxxxxxx", "xxxxxxx", ".xxxxx.", "..xxx..", "...x..."}; // and a heart on the right
        for (int row = 0; row < heart.length; row++) {
            for (int k = 0; k < heart[row].length(); k++) {
                if (heart[row].charAt(k) == 'x') {
                    double x = -1.7 - k * 0.85;
                    double on = x > -3 ? 2.4 : x > -5.4 ? 2.1 : 1.8;
                    m.box(x, on, 3.4 - row * 1.1, x - 0.85, on + 0.09, 2.3 - row * 1.1, row == 1 && k == 1 ? 5 : 0);
                }
            }
        }
        m.box(-0.35, 1.7, -7.4, 0.35, 2.6, 5.5, 5).box(-0.6, 0.4, -7.8, 0.6, 2.6, -7.2, 5); // a ribbon in the fold
        double w = 0.52;
        return m.plain(Material.PINK_WOOL, 0, 0, 0, 1.1, 0.06, 0.76).plain(Material.QUARTZ_BLOCK, -w / 2, 0.06, 0, w - 0.03, 0.06, 0.68)
                .plain(Material.QUARTZ_BLOCK, w / 2, 0.06, 0, w - 0.03, 0.06, 0.68).done();
    }

    // ---- the toy castle -----------------------------------------------------------------------------------------------------

    /** Rosebell Castle as a toy: its island, its gate, its towers with their pink and purple roofs. */
    private static Art toy() {
        Model m = new Model("castle_toy", 0xF7F2F4, 0xDDD3DC, 0xB07CC6, 0x9462AE, PINK, 0xE86FA4, GOLD, 0x7CC65E, 0x5EA348,
                0x9A7B5C, 0x7A4A8C, 0x7CC4F2, 0xFFD9E8, 0xFFFFFF, 0x5B3A2C);
        m.disc(0, 0, 9.5, 0, 1.4, 9).disc(0, 0, 12.5, 1.4, 2.6, 9).disc(0, 0, 14, 2.6, 4, 7).disc(0, 0, 13.4, 3.6, 4.1, 8);
        m.box(-1.6, 4, -13.6, 1.6, 4.3, -6, 12); // the path to the gate
        m.box(-11, 4.05, -9.6, -2.2, 4.25, -8, 11).box(2.2, 4.05, -9.6, 11, 4.25, -8, 11); // the stream
        // the hall, its two wings and their roofs
        m.box(-4, 4, -5, 4, 13, 5, 0).box(-9, 4, -2, -4, 9.4, 4.4, 0).box(4, 4, -3, 9.6, 11, 4.4, 0);
        for (int i = 0; i < 4; i++) {
            m.box(-4.6 + i * 1.1, 13 + i * 1.1, -5.6 + i * 1.1, 4.6 - i * 1.1, 14.1 + i * 1.1, 5.6 - i * 1.1, i % 2 == 0 ? 2 : 3);
        }
        for (int i = 0; i < 3; i++) {
            m.box(-9.4 + i * 0.9, 9.4 + i, -2.5 + i, -4, 10.4 + i, 4.9 - i, i % 2 == 0 ? 4 : 12);
            m.box(4, 11 + i, -3.5 + i, 10 - i * 0.9, 12 + i, 4.9 - i, i % 2 == 0 ? 4 : 5);
        }
        // the gate with its golden grille, and the rose window over it
        m.box(-2.6, 4, -6.4, 2.6, 10.4, -5, 1).box(-1.5, 4, -6.6, 1.5, 7.8, -6.3, 14).box(-0.9, 7.8, -6.6, 0.9, 8.6, -6.3, 14);
        for (double x : new double[]{-1, 0, 1}) {
            m.box(x - 0.18, 5.4, -6.8, x + 0.18, 8.2, -6.6, 6);
        }
        m.box(-1.6, 6.2, -6.75, 1.6, 6.5, -6.55, 6);
        m.wheel(0, 11.6, 1.5, -5.4, -5, 4).wheel(0, 11.6, 0.8, -5.6, -5.4, 6);
        // the towers
        tower(m, -5.4, -5.6, 1.7, 4, 13.4, 5, false);
        tower(m, 5.4, -5.6, 1.7, 4, 13.4, 5, false);
        tower(m, -10.4, -3.4, 2, 4, 14.4, 6, true);
        tower(m, 10.6, -3.4, 2, 4, 14.4, 6, true);
        tower(m, 8, 6, 1.8, 4, 17, 6, false);
        tower(m, -5.6, 6.4, 3, 4, 21.4, 8.4, true);
        for (double[] t : new double[][]{{-10.5, -7.4}, {9.6, -7.6}, {11, 2.4}, {-11.4, 2}, {5, -11}, {-5.4, -11}}) {
            m.block(t[0], 4, t[1], 0.8, 1.6, 0.8, 14).block(t[0], 5.6, t[1], 2.8, 2, 2.8, 4).block(t[0], 7.6, t[1], 1.7, 1, 1.7,
                    12); // cherry trees
        }
        m.flip(); // the great tower stands behind on the left, as the castle itself is seen from the path
        return m.plain(Material.GRASS_BLOCK, 0, 0, 0, 1.7, 0.25, 1.7).plain(Material.QUARTZ_BLOCK, 0, 0.25, 0, 1.1, 0.55, 0.6)
                .plain(Material.PURPUR_BLOCK, 0, 0.8, 0, 0.7, 0.2, 0.5).plain(Material.QUARTZ_PILLAR, 0.45, 0.25, 0.25, 0.4, 1.1,
                        0.4).plain(Material.PURPUR_PILLAR, 0.45, 1.35, 0.25, 0.3, 0.4, 0.3)
                .plain(Material.QUARTZ_PILLAR, -0.55, 0.25, -0.25, 0.3, 0.7, 0.3).plain(Material.PINK_WOOL, -0.55, 0.95, -0.25, 0.24,
                        0.3, 0.24).plain(Material.GOLD_BLOCK, 0, 0.25, -0.3, 0.3, 0.35, 0.06).done();
    }

    private static void tower(Model m, double x, double z, double r, double y0, double y1, double roof, boolean purple) {
        m.block(x, y0, z, r * 2, y1 - y0, r * 1.3, 0).block(x, y0, z, r * 1.3, y1 - y0, r * 2, 0);
        m.block(x, y1 - 1.4, z, r * 2.4, 1.2, r * 1.8, 1).block(x, y1 - 1.4, z, r * 1.8, 1.2, r * 2.4, 1);
        m.block(x, y1 - 4.2, z - r, 0.8, 1.6, 0.3, 10);
        int steps = 5;
        for (int i = 0; i < steps; i++) {
            double w = (r * 2.5) * (1 - i / (double) steps) + 0.3;
            m.block(x, y1 + roof * i / steps, z, w, roof / steps, w, purple ? 2 + i % 2 : 4 + i % 2);
        }
        m.block(x, y1 + roof, z, 0.5, 1.3, 0.5, 6);
    }
}
