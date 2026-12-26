package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Wren, who looks twice and moves once: the game's own Noor as she has always been here, with her red-brown skin, the very
 * long dark brown hair over her shoulders, the red checked shirt open over a black one, the green trousers and brown boots.
 * Her own now: a small brown bird that lives on her head, a green band in shining hair, a calm smile, and the field glasses
 * of somebody who watches.
 */
final class WrenArt {

    private static final int SKIN = 0xC98060;
    private static final int HAIR = 0x4E2C1A;
    private static final int SHINE = 0x8A5432;
    private static final int RED = 0xCB3A22;
    private static final int GREEN = 0x33875F;
    private static final int BLACK = 0x2A2D36;
    private static final int BROWN = 0x7A4828;

    private static final Face FACE = new Face(SKIN, 0x6E8A3A, 0x3E2214, 0xB8504A, 0.8, true, false, 1, 1, Mouth.SMILE);

    /** Field glasses on her chest. */
    private static final Stamp GLASSES = new Stamp("kgbw", new int[]{0x98A0B4, 0xE8AE4C, 0x9ADCF0, 0xFFFFFF},
            " kk  kk ",
            "kggkkggk",
            "kggggggk",
            "kggkkggk",
            "kwbkkwbk",
            "kbbkkbbk",
            " kk  kk ");

    private WrenArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), null, null, Map.of(
                "humanoid/person_wren", Clothes.humanoid(Clothes.sloped((p, x, y) -> p.part == Part.RIGHT_LEG ? boot(p, x, y) : shirt(p, x, y))),
                "humanoid_leggings/person_wren", Clothes.humanoid(WrenArt::trousers)));
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        FaceArt.paint(c, FACE);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 4 && (s == Side.RIGHT ? x > 6 : x < 2) ? SkinCanvas.KEEP : SkinCanvas.hair(HAIR, 5).at(p, x, y));
        }
        Panel f = c.panel(Part.HEAD, Side.FRONT);
        f.ink((x, y) -> y < 1.5 - Math.abs(x - 4) * 0.35 ? SkinCanvas.KEEP : y < 1.5 ? SkinCanvas.hair(HAIR, 5).at(f, x, y) : SkinCanvas.KEEP);
        SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
        SkinCanvas.RoundInk black = SkinCanvas.cloth(BLACK, 1.6, 3);
        c.cover(Part.BODY, false, (p, x, y) -> {
            double m = Math.abs(x - 4);
            if (p.side == Side.FRONT && y < 2.2 && m < 2.1 - y * 0.5) {
                return skin.at(p, x, y);
            }
            if (p.side == Side.FRONT) {
                int g = GLASSES.at(x, y, 4, 6.4);
                boolean strap = y < 5 && Math.abs(m - (2.3 - y * 0.2)) < 0.3;
                return g != SkinCanvas.KEEP ? g : strap ? BROWN : p.side != Side.TOP && y > 10.5 ? shade(GREEN, 0.7) : black.at(p, x, y);
            }
            return black.at(p, x, y);
        });
        c.cover(Part.BODY, true, WrenArt::shirt);
        Clothes.shoulders(c, WrenArt::plaid);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side != Side.TOP && (y > 7.5 || p.side == Side.BOTTOM) ? skin.at(p, x, y) : plaid(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.5) < 0.26, 0.84);
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? 0x3A2214 : p.side != Side.TOP && y > 9 ? SkinCanvas.leather(BROWN, 4).at(p, x, y)
                    : SkinCanvas.cloth(GREEN, 1.4, 11).at(p, x, y));
        }
        return c;
    }

    // ---- the clothes -----------------------------------------------------------------------------------------------------

    /** Checked cloth: dark bands across and down, a thin yellow line in them. */
    private static int plaid(Panel p, double x, double y) {
        int i = Math.floorMod((int) (x * 2) + (p.side.ordinal() % 2 == 0 ? 0 : 2), 8);
        int j = Math.floorMod((int) (y * 2) + 2, 8);
        int over = (i < 3 ? 1 : 0) + (j < 3 ? 1 : 0);
        double fold = 1 - 0.09 * y / 12 - (Math.min(x, p.w - x) < 0.5 ? 0.06 : 0);
        if (i == 5 || j == 5) {
            return shade(0xF0A050, fold * (over > 0 ? 0.8 : 1));
        }
        return shade(over == 2 ? 0x741A12 : over == 1 ? 0xA02A1A : RED, fold);
    }

    /** The shirt, open over the black one, its sleeves rolled up. */
    private static int shirt(Panel p, double x, double y) {
        if (p.part.arm()) {
            if (p.side == Side.BOTTOM || p.side != Side.TOP && y > 7.5) {
                return SkinCanvas.CLEAR;
            }
            return p.side != Side.TOP && y > 6 ? shade(0xE8866A, y > 7 ? 0.84 : y > 6.5 ? 1.02 : 0.76) : plaid(p, x, y);
        }
        double m = Math.abs(x - 4);
        boolean front = p.side == Side.FRONT;
        if (p.side == Side.BOTTOM || p.side != Side.TOP && y < 8 && (m > 2.6 || !front && p.side != Side.BACK)) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.TOP) {
            return m < 2.2 ? SkinCanvas.CLEAR : plaid(p, x, y);
        }
        if (front) {
            double open = 1.9 + 0.05 * y;
            if (m < open) {
                return SkinCanvas.CLEAR;
            }
            if (m < open + 0.5) {
                return shade(RED, 0.62);
            }
        }
        return y > 11.5 ? shade(RED, 0.6) : plaid(p, x, y);
    }

    private static int trousers(Panel p, double x, double y) {
        SkinCanvas.RoundInk green = SkinCanvas.cloth(GREEN, 1.4, 12);
        if (p.part == Part.BODY) {
            return p.side == Side.TOP || p.side == Side.BOTTOM || y < 9.5 ? SkinCanvas.CLEAR
                    : y < 10.5 ? p.side == Side.FRONT && Math.abs(x - 4) < 0.6 ? 0xF0C850 : BROWN : green.at(p, x, y);
        }
        if (p.part != Part.RIGHT_LEG || p.side == Side.BOTTOM || p.side != Side.TOP && (y > 9.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.TOP) {
            return green.at(p, x, y);
        }
        // a patch on the knee, a pocket at the side
        if (p.side == Side.FRONT && y > 4.5 && y < 7 && x > 0.8 && x < 3.2) {
            return y < 5 || y > 6.5 || x < 1.3 || x > 2.7 ? shade(GREEN, 0.7) : shade(GREEN, 1.22);
        }
        return y > 8.5 ? shade(GREEN, 0.68) : p.side == Side.RIGHT && y > 2.5 && y < 5.5 && Math.abs(x - 2) < 1.3
                ? shade(GREEN, y < 3.4 ? 0.74 : 1.1) : green.at(p, x, y);
    }

    /** Laced walking boots with a turned down top of wool. */
    private static int boot(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side != Side.BOTTOM && (y < 8.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.BOTTOM || y > 11.5) {
            return 0x3E2616;
        }
        if (y < 9.5) {
            return SkinCanvas.knit(0xF0E2C4, 3).at(p, x, y);
        }
        boolean lace = p.side == Side.FRONT && x > 1.2 && x < 2.8 && (int) (y * 2) % 2 == 1;
        return lace ? 0xF4D9A0 : Clothes.seam(p, x) ? 0x4A2A18 : SkinCanvas.leather(0x92562E, 8).at(p, x, y);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.5, 81);
        int light = s.hair(0x66391F, 1.4, 82);
        int shine = s.hair(SHINE, 1.0, 83);
        int band = s.cloth(0x3FA873, 84);
        int bandLight = s.plain(0x7FD8A0);
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 91, 64, 109);

        s.lit(true);
        s.nose(2.75, 1.4, 0.8, 0.4, s.plain(shade(SKIN, 1.12)));
        s.block(0, 8.1, -4.3, 8.8, 2.2, 0.6, hair);
        // parted in the middle: from there two smooth sweeps, then long locks down beside her face
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -26, side * 0.1, 8.3, -4.5);
            s.block(side * 2.2, 8.0, -4.5, 4.4, 1.5, 0.9, side > 0 ? hair : light).block(side * 2.3, 8.2, -4.65, 3.4, 0.4, 0.9, shine).straight();
            s.turned(0, 0, side * -58, side * 3.6, 6.9, -4.4);
            s.block(side * 4.1, 6.7, -4.4, 2.0, 1.2, 0.9, hair).straight();
            s.lobe(side * 4.45, 7.0, -0.9, -3.8, 1.5, 1.4, side * -0.1, side > 0 ? light : hair);
            s.block(side * 4.6, 4.2, -4.0, 0.4, 3.6, 1.3, shine);
        }
        // the band's front, a bow over her brow
        s.block(0, 9.35, -4.0, 4.4, 0.9, 0.7, band).block(0, 9.65, -4.05, 4.2, 0.25, 0.7, bandLight);
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -24, side * 2.1, 9.35, -4.0);
            s.block(side * 3.5, 9.35, -4.0, 3.0, 0.9, 0.7, band).block(side * 3.5, 9.65, -4.05, 2.6, 0.25, 0.7, bandLight).straight();
        }
        s.block(0, 8.9, -3.9, 5.4, 1.0, 0.6, light);
        bird(s, true);
        s.lit(false);

        // long smooth hair, all the way down her back
        s.box(-4.6, 4.4, -3.8, 4.6, 7.9, 4.8, hair).box(-4.2, 7.8, -3.7, 4.2, 8.6, 4.6, hair);
        s.drum(8.2, 9.3, 4.2, -4.0, 4.4, light).drum(9.2, 9.9, 3.2, -2.8, 3.6, hair);
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.6, 7.6, -3.2, 0.9, 2.6, 1.0, band);
            s.lock(side * 4.6, 8.0, -1.8, 1.4, 8.6, 2.6, 2, 0, side * 2, light);
            s.lock(side * 4.7, 8.0, 0.8, 1.5, 10.4, 2.8, 3, 0, side * 3, hair);
            s.lock(side * 4.5, 8.0, 3.4, 1.7, 12.6, 2.6, 4, 0, side * 3, light);
        }
        double[][] back = {{-3.2, 13.6}, {-1.1, 14.8}, {1.1, 15.0}, {3.2, 13.8}};
        for (int i = 0; i < back.length; i++) {
            s.lock(back[i][0], 8.4, 4.7, 2.3, back[i][1], 1.6, 3 + i % 2, 0, back[i][0] * 0.7, i % 2 == 0 ? hair : light);
            s.lock(back[i][0] + 0.3, 8.0, 5.3, 0.5, 5.0, 0.8, 3 + i % 2, 0, back[i][0] * 0.7, shine);
        }
        bird(s, false);
        return s;
    }

    /** The bird: round and brown, a cream breast and brow, a thin beak, its tail straight up as a wren's is. */
    private static void bird(Sculpt s, boolean front) {
        double x = 1.6;
        double y = 11.3;
        double z = -2.5;
        if (front) {
            int feather = s.plain(0xB4743C);
            int cream = s.plain(0xF8E3BC);
            int eye = s.plain(0x17110E);
            s.puff(x, y, z - 1.2, 1.5, 0.7, 0, feather);
            s.block(x, y - 0.55, z - 1.45, 1.9, 1.5, 0.7, cream).block(x, y - 0.9, z - 1.5, 1.2, 1.2, 0.7, cream);
            for (int side = -1; side <= 1; side += 2) {
                s.block(x + side * 0.72, y + 0.45, z - 1.45, 0.62, 0.66, 0.7, eye).block(x + side * 0.6, y + 0.62, z - 1.5, 0.22, 0.22, 0.7, cream);
                // its light brow, a little over the eye and lower outside: a friendly bird
                s.turned(0, 0, side * -24, x + side * 0.7, y + 1.12, z).block(x + side * 0.8, y + 1.15, z - 1.42, 0.8, 0.24, 0.7, cream).straight();
            }
            s.block(x, y + 0.1, z - 2.1, 0.5, 0.42, 1.1, s.plain(0xF0A83A));
            s.block(x - 0.5, y - 1.5, z - 1.3, 0.3, 0.5, 0.5, eye).block(x + 0.5, y - 1.5, z - 1.3, 0.3, 0.5, 0.5, eye);
        } else {
            int back = s.fur(0xA0622E, 86);
            int wing = s.stuff((i, j) -> j % 4 < 2 ? 0x7A4520 : 0xB87A42);
            s.ball(x, y, z, 1.5, back);
            s.turned(34, 0, 0, x, y + 0.3, z + 1.2).block(x, y + 1.6, z + 1.3, 1.0, 2.6, 0.5, wing).straight();
            for (int side = -1; side <= 1; side += 2) {
                s.turned(18, 0, 0, x, y, z).block(x + side * 1.5, y - 0.1, z + 0.4, 0.4, 1.3, 2.2, wing).straight();
            }
        }
    }
}
