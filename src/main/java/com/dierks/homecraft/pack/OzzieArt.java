package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Ozzie, who goes for it and mostly gets away with it: the game's own Efe as he has always been here, with his brown skin, his
 * lilac hair, the pale mint blouse over something black, the gold belt and bangles, the plum trousers and the black boots with
 * gold on them. His own now: a quiff like a wave about to break, one brow up, a gold star in his ear, at his neck and big on
 * his back, and sleeves like sails.
 */
final class OzzieArt {

    private static final int SKIN = 0xBF8258;
    private static final int HAIR = 0xA87ABA;
    private static final int LIGHT = 0xD0A4E0;
    private static final int DEEP = 0x7E5690;
    private static final int MINT = 0xB4F5E4;
    private static final int PLUM = 0x5A3650;
    private static final int BLACK = 0x23222C;
    private static final int GOLD = 0xF6C834;

    private static final Face FACE = new Face(SKIN, 0x8E4A3A, 0x6E4680, 0xA8483E, 0.6, false, false, 0, 1, Mouth.NONE);

    /** A star of five points. */
    static final Stamp STAR = new Stamp("gls", new int[]{GOLD, 0xFFE98A, 0xC98F1E},
            "      l      ",
            "      l      ",
            "     lgs     ",
            "     lgs     ",
            "llllllggggggs",
            " lllgggggggs ",
            "  llggggggs  ",
            "   lggggss   ",
            "   lgggggs   ",
            "  llggsgggs  ",
            "  lgss  sgs  ",
            " lss      ss ");
    private static final Stamp SMALL = new Stamp("gl", new int[]{GOLD, 0xFFE98A}, "  l  ", " lgg ", "lgggg", " ggg ", " g g ");
    private static final Stamp SPARK = new Stamp("l", new int[]{0xFFE98A}, " l ", "lll", " l ");

    private OzzieArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), null, null, Map.of(
                "humanoid/person_ozzie", Clothes.humanoid(Clothes.sloped((p, x, y) -> p.part == Part.RIGHT_LEG ? boot(p, x, y) : blouse(p, x, y))),
                "humanoid_leggings/person_ozzie", Clothes.humanoid(OzzieArt::trousers)));
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(false);
        FaceArt.paint(c, FACE);
        Panel f = c.panel(Part.HEAD, Side.FRONT);
        // sure of himself: one corner of his smile up, teeth in it; one brow up
        int lip = FaceArt.mix(SKIN, 0xB05048, 0.6);
        int end = FaceArt.mix(lip, SKIN, 0.45); // soft at both ends: a dark one is a smear
        f.dot(4, 12, end).dot(5, 13, lip).dot(11, 11, end).dot(11, 12, lip).dot(10, 13, lip);
        for (int x = 5; x <= 10; x++) {
            f.dot(x, 12, x > 6 ? 0xFFFDF8 : lip);
        }
        for (int x = 6; x <= 9; x++) {
            f.dot(x, 13, 0xFFFDF8).dot(x, 14, lip);
        }
        int brow = 0x6E4680;
        for (int i = 0; i < 4; i++) {
            f.dot(2 + i, i == 0 ? 5 : 4, brow).dot(10 + i, i == 3 ? 4 : 3, brow);
        }
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            // short at the sides, a sideburn before the ear
            p.ink((x, y) -> {
                double front = s == Side.RIGHT ? 8 - x : x;
                return side && y > 5 || side && y > 3.5 && front > 3 || s == Side.BACK && y > 6.5 ? SkinCanvas.KEEP
                        : SkinCanvas.hair(shade(HAIR, y > 3 ? 0.8 : 0.94), 5).at(p, x, y);
            });
        }
        f.ink((x, y) -> y < 0.5 ? SkinCanvas.hair(HAIR, 5).at(f, x, y) : SkinCanvas.KEEP);
        SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
        c.cover(Part.BODY, false, (p, x, y) -> p.side == Side.FRONT && SMALL.at(x, y, 4.25, 2.4) != SkinCanvas.KEEP ? SMALL.at(x, y, 4.25, 2.4)
                : p.side == Side.FRONT && Math.abs(x - 4) < 2.8 - y * 0.35 || p.side == Side.TOP ? shade(BLACK, 1 + 0.15 * Math.sin(y * 6))
                : p.side != Side.TOP && y > 9.5 ? SkinCanvas.cloth(PLUM, 1.4, 11).at(p, x, y) : SkinCanvas.cloth(MINT, 1.8, 3).at(p, x, y));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side != Side.TOP && (y > 7 || p.side == Side.BOTTOM) ? skin.at(p, x, y)
                    : SkinCanvas.cloth(MINT, 1.6, 7).at(p, x, y));
            c.round(arm, true, 9, 10, (p, x, y) -> (int) (x * 2) % 4 == 0 ? 0xFFF2A8 : shade(GOLD, y > 9.5 ? 0.8 : 1));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 2) < 0.26, 0.84);
        }
        Clothes.shoulders(c, OzzieArt::blouse);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? 0x14131A : p.side != Side.TOP && y > 7 ? BLACK
                    : SkinCanvas.cloth(PLUM, 1.4, 11).at(p, x, y));
        }
        return c;
    }

    // ---- the clothes -----------------------------------------------------------------------------------------------------

    /** A blouse of thin silk that billows over the belt, wide open at the neck; the star on its back. */
    private static int blouse(Panel p, double x, double y) {
        SkinCanvas.RoundInk silk = SkinCanvas.cloth(MINT, 2.2, 4);
        if (p.part.arm()) {
            if (p.side == Side.BOTTOM || p.side != Side.TOP && y > 7.5) {
                return SkinCanvas.CLEAR;
            }
            return p.side != Side.TOP && y > 6.5 ? y > 7 ? GOLD : shade(GOLD, 0.8) : shade(silk.at(p, x, y), p.side != Side.TOP && y > 5.5 ? 0.88 : 1.03);
        }
        double m = Math.abs(x - 4);
        boolean round = p.side == Side.FRONT || p.side == Side.BACK;
        if (p.side == Side.BOTTOM || p.side != Side.TOP && (y > 9 || y < 8 && (!round || m > 2.6))) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.TOP) {
            return m < 2.2 ? SkinCanvas.CLEAR : silk.at(p, x, y);
        }
        if (y > 8.5) {
            return shade(MINT, 0.72);
        }
        if (p.side == Side.FRONT) {
            double open = 2.5 - y * 0.36;
            return m < open ? SkinCanvas.CLEAR : m < open + 0.6 && y < 6.5 ? 0xF1FFFB : m < 0.3 ? shade(MINT, 0.76)
                    : silk.at(p, x, y);
        }
        return p.side == Side.BACK ? STAR.on(x, y, 4, 4.6, silk.at(p, x, y)) : silk.at(p, x, y);
    }

    /** A broad gold belt with a star for a buckle; trousers with a gold stripe down the side. */
    private static int trousers(Panel p, double x, double y) {
        SkinCanvas.RoundInk plum = SkinCanvas.cloth(PLUM, 1.5, 12);
        if (p.part == Part.BODY) {
            if (p.side == Side.TOP || p.side == Side.BOTTOM || y < 8.5) {
                return SkinCanvas.CLEAR;
            }
            if (y < 10.5) {
                int k = p.side == Side.FRONT ? SPARK.at(x, y, 4, 9.7) : SkinCanvas.KEEP;
                return k != SkinCanvas.KEEP ? k : p.side == Side.FRONT && Math.abs(x - 4) < 1.1 ? 0xB8801A : shade(GOLD, y < 9 ? 1.1 : y > 10 ? 0.78 : 0.95 + (int) (x * 2) % 3 * 0.05);
            }
            return plum.at(p, x, y);
        }
        if (p.part != Part.RIGHT_LEG || p.side == Side.BOTTOM || p.side != Side.TOP && (y > 7.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        return p.side == Side.RIGHT && Math.abs(x - 2) < 0.5 ? GOLD : plum.at(p, x, y);
    }

    /** Tall black boots, gold at the toes, the heels and the top, a little star at the side. */
    private static int boot(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side != Side.BOTTOM && (y < 6.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.BOTTOM) {
            return 0x14131A;
        }
        if (y < 7.5) {
            return shade(GOLD, y < 7 ? 1.1 : 0.82);
        }
        if (y > 11.5 || p.side == Side.FRONT && y > 10.5 && x > 0.5 && x < 3) {
            return p.side == Side.FRONT && y < 11 ? 0xFFE98A : GOLD;
        }
        if (p.side == Side.RIGHT) {
            int k = SPARK.at(x, y, 2, 9.2);
            if (k != SkinCanvas.KEEP) {
                return k;
            }
        }
        return Clothes.seam(p, x) ? 0x101016 : SkinCanvas.leather(0x34323F, 8).at(p, x, y);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.4, 101);
        int light = s.hair(LIGHT, 1.0, 102);
        int deep = s.hair(DEEP, 1.4, 103);
        int gold = s.metal(GOLD);
        int bright = s.plain(0xFFE98A);
        int black = s.cloth(BLACK, 104);
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 69, 113, 52);

        s.lit(true);
        s.nose(2.75, 1.6, 0.85, 0.45, s.plain(shade(SKIN, 1.12)));
        // the quiff: fat locks that rise from his brow, each a little higher, and break over to his left like a wave
        double[][] wave = {{3.7, 1.9, 1.7, -6}, {2.5, 2.9, 1.9, 2}, {1.1, 3.7, 2.1, 8}, {-0.4, 4.1, 2.2, 15}, {-1.9, 3.7, 2.2, 25}, {-3.1, 2.9, 2.0, 38},
                {-3.9, 2.0, 1.7, 54}};
        int glint = s.hair(0xEBC8F6, 0.8, 105);
        for (int i = 0; i < wave.length; i++) {
            double[] w = wave[i];
            double z = -4.55 - 0.12 * (i % 2);
            s.turned(0, 0, w[3], w[0], 7.7, z);
            s.block(w[0], 7.7 + w[1] / 2, z, w[2], w[1], 1.7, i % 2 == 0 ? hair : light);
            s.block(w[0] - 0.15, 7.7 + w[1] + 0.35, z - 0.1, w[2] * 0.86, 0.9, 1.6, i % 2 == 0 ? light : glint); // its crest
            s.block(w[0] + w[2] * 0.42, 7.7 + w[1] * 0.45, z - 0.04, 0.2, w[1] * 0.9, 1.7, hair);
            s.puff(w[0] - 0.1, 7.7 + w[1] + 0.55, z - 0.05, w[2] * 0.52, 1.6, 0, i % 2 == 0 ? light : glint); // round at its top
        }
        s.straight();
        for (int i = 0; i < 6; i++) { // where it grows out of his brow: soft tufts, no straight edge
            double x = 3.5 - i * 1.4;
            s.puff(x, 7.85 - Math.abs(i - 2.5) * 0.14 + i % 2 * 0.2, -4.5, 0.95, 1.0, 0, i % 2 == 0 ? light : hair);
        }
        // one curl that got away, down on his brow
        s.turned(0, 0, 24, 1.6, 8.2, -4.7).lobe(1.6, 8.2, 6.3, -4.7, 0.9, 0.7, -0.3, hair).straight();
        // ears, and a gold ring in the left one
        int ear = s.plain(shade(SKIN, 0.94));
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.35, 3.7, -0.6, 0.8, 1.9, 1.3, ear);
        }
        s.block(-4.95, 2.6, -0.9, 0.9, 0.4, 0.45, bright).block(-4.95, 1.4, -0.9, 0.9, 0.4, 0.45, gold)
                .block(-5.5, 2.0, -0.9, 0.4, 1.0, 0.45, gold).block(-4.45, 2.0, -0.9, 0.4, 1.0, 0.45, bright);
        s.lit(false);

        // swept up and back from the brow over the crown, short below
        s.box(-4.3, 6.2, -3.7, 4.3, 8.4, 4.4, hair);
        s.box(-4.2, 3.6, 1.2, 4.2, 6.6, 4.4, deep);
        s.drum(8.0, 9.3, 3.9, -4.4, 3.2, deep);
        for (int i = 0; i < 5; i++) {
            double x = -3.4 + 1.7 * i;
            double up = 1.6 - Math.abs(i - 1.6) * 0.45;
            s.ribbon(x, 1.75, 1.5, i % 2 == 0 ? hair : light, 9.3 + up, -4.4, 10.6 + up * 0.7, -1.2, 9.6 + up * 0.3, 2.2, 7.4, 4.3);
            s.lock(x, 8.3, 4.2, 1.9, 4.4 + i % 2 * 0.5, 1.6, 0, 0, x * -1.5, i % 2 == 0 ? hair : light);
        }
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -10, side * 4.2, 8.4, 0).block(side * 4.35, 7.2, 0.2, 0.9, 2.6, 8.2, hair).straight();
            s.turned(-12, 0, 0, side * 4.6, 6.2, 0).block(side * 4.5, 6.0, 0.6, 0.6, 0.5, 6.6, light).straight();
        }
        // the black collar up round his neck
        s.drum(-0.9, 0.12, 3.0, -2.9, 2.9, black);
        return s;
    }
}
