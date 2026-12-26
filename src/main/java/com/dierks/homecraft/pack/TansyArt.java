package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Tansy, the clever one who thinks before she moves: the game's own Zuri as she has always been here, with her dark brown
 * skin, her short black curls, the raspberry red T-shirt with white cuffs, the brown belt with its blue buckle and the sand
 * coloured trousers. Her own now: big round glasses, yellow as the flower she is named for, a pencil behind her ear, curls
 * one can count, and a white chess horse on her shirt.
 */
final class TansyArt {

    private static final int SKIN = 0x93623F;
    private static final int HAIR = 0x33241F;
    private static final int RED = 0xDC3350;
    private static final int SAND = 0xDDBE92;
    private static final int YELLOW = 0xFFD02E;
    private static final int BELT = 0x8A5230;

    private static final Face FACE = new Face(SKIN, 0x7A4A24, 0x2A1A14, 0xB05450, 0.8, false, false, 1, 0, Mouth.GRIN);

    /** The horse of a game of chess, looking to her right. */
    private static final Stamp HORSE = new Stamp("wgk", new int[]{0xFFFFFF, 0xE3C9D0, 0x7A2030},
            "    w w  ",
            "   wwww  ",
            "  wwkwwg ",
            " wwwwwwgg",
            "wwwwwwwgg",
            "wwg wwwgg",
            "    wwwwg",
            "   wwwwgg",
            "  wwwwwwg",
            "  ggggggg",
            " wwwwwwwww");

    private TansyArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), null, null, Map.of(
                "humanoid/person_tansy", Clothes.humanoid(Clothes.sloped((p, x, y) -> p.part == Part.RIGHT_LEG ? SkinCanvas.CLEAR : shirt(p, x, y))),
                "humanoid_leggings/person_tansy", Clothes.humanoid(TansyArt::trousers)));
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        FaceArt.paint(c, FACE);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> (s == Side.RIGHT || s == Side.LEFT) && y > 4.5 || y > 6.5 ? SkinCanvas.KEEP : SkinCanvas.fur(HAIR, 5).at(p, x, y));
        }
        Panel f = c.panel(Part.HEAD, Side.FRONT);
        f.ink((x, y) -> y < 0.5 ? SkinCanvas.fur(HAIR, 5).at(f, x, y) : SkinCanvas.KEEP);
        SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
        c.cover(Part.BODY, false, (p, x, y) -> p.side == Side.FRONT && Math.abs(x - 4) < 1.8 - y ? skin.at(p, x, y)
                : p.side != Side.TOP && y > 9 ? SkinCanvas.cloth(SAND, 1.4, 5).at(p, x, y) : shirt(p, x, y) < 0 ? RED : shirt(p, x, y));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side != Side.TOP && (y > 4 || p.side == Side.BOTTOM) ? skin.at(p, x, y) : shirt(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.5) < 0.26, 0.82);
        }
        Clothes.shoulders(c, TansyArt::shirt);
        // a watch on her left wrist: she takes her time
        c.round(Part.LEFT_ARM, true, 9, 10, (p, x, y) -> p.side == Side.LEFT && Math.abs(x - 2) < 1 ? 0xF7FBFF : YELLOW);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? 0xD8D0C8 : p.side != Side.TOP && y > 10 ? 0x3A3A42
                    : SkinCanvas.cloth(SAND, 1.3, 11).at(p, x, y));
        }
        return c;
    }

    // ---- the clothes -----------------------------------------------------------------------------------------------------

    /** A loose T-shirt with a white neck and white cuffs, the horse on its front. */
    private static int shirt(Panel p, double x, double y) {
        SkinCanvas.RoundInk red = SkinCanvas.cloth(RED, 1.7, 4);
        if (p.part.arm()) {
            return p.side == Side.BOTTOM || p.side != Side.TOP && y > 4.5 ? SkinCanvas.CLEAR : p.side != Side.TOP && y > 3.5
                    ? shade(0xFFFFFF, y > 4 ? 0.9 : 1) : red.at(p, x, y);
        }
        double m = Math.abs(x - 4);
        return switch (p.side) {
            case BOTTOM -> SkinCanvas.CLEAR;
            case TOP -> m < 2.2 ? SkinCanvas.CLEAR : m < 2.8 ? 0xFFFFFF : red.at(p, x, y);
            case FRONT -> m > 2.6 && y < 5 || m < 1.7 - y ? SkinCanvas.CLEAR : m < 2.5 - y ? 0xFFFFFF : y > 9.5 ? SkinCanvas.CLEAR
                    : y > 9 ? shade(RED, 0.72) : HORSE.on(x, y, 4, 5.2, red.at(p, x, y));
            default -> y > 9.5 || y < 5 && (m > 2.6 || p.side != Side.BACK) ? SkinCanvas.CLEAR : y > 9 ? shade(RED, 0.72) : p.side == Side.BACK && y < 0.5 && m < 2.5 ? 0xFFFFFF
                    : red.at(p, x, y);
        };
    }

    /** The belt, and wide trousers turned up over the shoes. */
    private static int trousers(Panel p, double x, double y) {
        SkinCanvas.RoundInk sand = SkinCanvas.cloth(SAND, 1.3, 12);
        if (p.part == Part.BODY) {
            if (p.side == Side.TOP || p.side == Side.BOTTOM || y < 9.5) {
                return SkinCanvas.CLEAR;
            }
            double m = Math.abs(x - 4);
            return y < 11 ? p.side == Side.FRONT && m < 1 ? m < 0.5 && y > 10 && y < 10.5 ? shade(BELT, 0.7) : 0x86B6DC
                    : shade(BELT, y < 10 ? 1.15 : 0.9) : sand.at(p, x, y);
        }
        if (p.part != Part.RIGHT_LEG) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.BOTTOM || p.side != Side.TOP && y > 9.5) {
            return shoe(p, x, y); // no wider than the trousers: as boots they stood off her legs all round
        }
        if (p.side == Side.TOP) {
            return sand.at(p, x, y);
        }
        if (Clothes.past(p, x)) {
            return SkinCanvas.CLEAR;
        }
        if (y > 8.5) { // turned up
            return y < 9 ? shade(SAND, 0.72) : shade(SAND, 1.12);
        }
        boolean pocket = p.side == Side.RIGHT && y > 3 && y < 6 && Math.abs(x - 2) < 1.4;
        return pocket ? shade(SAND, y < 3.5 || y > 5.5 || Math.abs(x - 2) > 0.9 ? 0.8 : 1.04)
                : p.side == Side.FRONT && y > 5 && y < 5.6 && x > 0.8 && x < 3 ? shade(SAND, 0.86) : sand.at(p, x, y);
    }

    /** Black shoes with white toes and yellow laces. */
    private static int shoe(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side != Side.BOTTOM && (y < 9.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        return p.side == Side.BOTTOM ? 0xCFC6BE : y > 11.5 ? 0xFFFFFF : p.side == Side.FRONT && y > 10.5 ? Clothes.seam(p, x) ? 0xA8A09A : 0xF6F2EE
                : p.side == Side.FRONT && x > 1 && x < 3 && (int) (y * 2) % 2 == 0 ? YELLOW : shade(0x3A3A46, y < 10 ? 1.25 : 1);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.curls(HAIR, 1.6, 71);
        int light = s.curls(0x584038, 1.4, 72);
        int deep = s.fur(0x241815, 73);
        int frame = s.plain(YELLOW);
        int shine = s.plain(0xFFF0A0);
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 118, 71, 40);

        s.lit(true);
        s.nose(2.7, 1.5, 0.75, 0.4, s.plain(shade(SKIN, 1.12)));
        // her glasses: two big round rings and a bridge
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 2.05;
            double y = 3.75;
            s.block(x, y + 1.75, -4.75, 2.4, 0.55, 0.5, frame).block(x, y - 1.75, -4.75, 2.4, 0.55, 0.5, frame);
            s.block(x + 1.65, y, -4.75, 0.55, 2.4, 0.5, frame).block(x - 1.65, y, -4.75, 0.55, 2.4, 0.5, frame);
            for (int i = 0; i < 4; i++) {
                double a = i % 2 * 2 - 1;
                double b = i / 2 * 2 - 1;
                s.turned(0, 0, a * b * 45, x + a * 1.33, y + b * 1.42, -4.75);
                s.block(x + a * 1.33, y + b * 1.42, -4.76, 0.55, 0.9, 0.5, b > 0 && a > 0 ? shine : frame);
            }
            s.straight();
        }
        s.block(0, 4.2, -4.8, 0.9, 0.5, 0.5, frame);
        // curls over her brow, each its own
        double[][] fringe = {{3.9, 7.7, 1.15}, {2.3, 8.2, 1.25}, {0.7, 7.9, 1.2}, {-0.9, 8.3, 1.25}, {-2.5, 7.9, 1.2}, {-4.0, 7.6, 1.15}};
        for (int i = 0; i < fringe.length; i++) {
            s.puff(fringe[i][0], fringe[i][1], -4.4, fringe[i][2], 1.7, 0, i % 2 == 0 ? hair : light);
        }
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 4.7, 6.2, -3.5, 1.1, 1.6, side * -20, side > 0 ? light : hair);
        }
        s.lit(false);

        // a round cloud of curls, close to the head
        s.box(-4.4, 4.6, -3.8, 4.4, 8.7, 4.5, deep);
        s.box(-4.2, 2.2, 0.6, 4.2, 5.0, 4.4, deep);
        double[][] rows = {{9.4, 2.4, 6, 0}, {8.5, 4.3, 10, 0.3}, {6.7, 5.0, 12, 0}, {4.8, 5.0, 12, 0.5}, {2.9, 4.7, 12, 0}};
        for (int r = 0; r < rows.length; r++) {
            double[] k = rows[r];
            for (int i = 0; i < k[2]; i++) {
                double a = Math.PI * 2 * (i + k[3]) / k[2];
                double z = 0.3 - Math.cos(a) * k[1];
                if (r > 0 && z < (r < 2 ? -3.6 : r < 3 ? -2.4 : 0.2)) {
                    continue;
                }
                s.turned(0, Math.toDegrees(-a), 0, Math.sin(a) * k[1], k[0], z);
                s.curl(Math.sin(a) * k[1], k[0], z, 1.35, 0, (i + r) % 2 == 0 ? hair : light);
            }
        }
        s.straight().ball(0, 9.6, 0.2, 1.6, hair);

        // the glasses' sides, and the pencil behind her right ear
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.45, 4.3, -2.9, 0.4, 0.5, 3.6, frame);
        }
        // it stands beside her temple, its point down, so that all of it is seen from before too
        double px = 5.35;
        double pz = -3.4;
        s.lit(true).turned(0, 0, -12, px, 5.4, pz);
        s.block(px, 5.9, pz, 0.95, 3.6, 0.95, s.plain(0x4FB3E8)).block(px + 0.25, 5.9, pz - 0.03, 0.25, 3.6, 0.95, s.plain(0x9ADAF8));
        s.block(px, 3.75, pz, 0.7, 0.8, 0.7, s.plain(0xF6D9B0)).block(px, 3.2, pz, 0.35, 0.5, 0.35, deep);
        s.block(px, 7.85, pz, 1.05, 0.5, 1.05, s.plain(0xD8DEE8)).block(px, 8.5, pz, 1.0, 0.9, 1.0, s.plain(0xFF8FA8)).straight().lit(false);
        return s;
    }
}
