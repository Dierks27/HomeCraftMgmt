package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The Clubhouse's Elf, small and cheeky: very big green eyes, long pointed ears, freckles, a tuft of copper hair under a red
 * cap that has fallen over to one side; a green coat whose hem and collar end in points with a golden bell on each, striped
 * stockings, and red shoes with curled toes. Nothing on it shines in the dark, and it is hardly taller than it was: it is as
 * hard to find as ever.
 */
final class ElfArt {

    private static final int GREEN = 0x37A845;
    private static final int LEAF = 0x7FD45A;
    private static final int RED = 0xD3202F;
    private static final int GOLD = 0xF5C431;
    private static final int BELT = 0x5A3A24;

    private static final Face FACE = new Face(0xFFD3AE, 0x43B04A, 0xB4622A, 0xD8605A, 1.4, false, false, 0, 0, Mouth.NONE);
    /** The eyes: the first dot of each, five wide and five high. */
    private static final int[] EYES = {1, 10};
    private static final int TOP = 5;

    private ElfArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), body(), null, Map.of("humanoid/person_elf", clothes()));
    }

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        FaceArt.paint(c, FACE);
        face(c.panel(Part.HEAD, Side.FRONT));
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 3 && (s == Side.RIGHT ? x > 3 : x < 5) ? SkinCanvas.KEEP
                    : SkinCanvas.hair(0xB4622A, 5).at(p, x, y));
        }
        c.cover(Part.BODY, false, SkinCanvas.cloth(shade(GREEN, 0.8), 1.4, 3));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            RoundInk sleeve = SkinCanvas.cloth(GREEN, 1, 7);
            RoundInk mitten = SkinCanvas.knit(RED, 4);
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 9 ? mitten.at(p, x, y)
                    : sleeve.at(p, x, y));
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) { // stripes, white and red
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM || y > 10 ? shade(RED, 0.8)
                    : (int) (y / 1.5) % 2 == 0 ? 0xFFFDF6 : shade(RED, p.side == Side.FRONT ? 1.05 : 0.95));
        }
        return c;
    }

    /** Its own face: eyes so big that they are half of it, looking a little to one side, a crooked grin, freckles. */
    private static void face(Panel p) {
        int skin = FACE.skin();
        p.ink((x, y) -> SkinCanvas.skin(skin).at(p, x, y));
        int white = 0xFFFDF8;
        int lash = 0x4A2A1C;
        int dark = 0x14301C;
        int[] iris = {shade(FACE.iris(), 0.62), FACE.iris(), shade(FACE.iris(), 1.35)};
        for (int e = 0; e < 2; e++) {
            int x0 = EYES[e];
            int out = e == 0 ? 0 : 4; // the outer corner's dot
            int in = 4 - out;
            for (int i = 0; i < 5; i++) {
                for (int row = 0; row < 5; row++) {
                    if (row > 0 || i > 0 && i < 4) {
                        p.dot(x0 + i, TOP + row, row == 4 && (i == 0 || i == 4) ? FaceArt.mix(white, skin, 0.5) : white);
                    }
                }
                p.dot(x0 + i, TOP + 5, i > 0 && i < 4 ? shade(skin, 0.86) : skin);
                if (i != out && i != in) {
                    p.dot(x0 + i, TOP - 1, lash);
                }
            }
            p.dot(x0 + out, TOP, lash).dot(x0 + in, TOP, FaceArt.mix(lash, skin, 0.4));
            // a round iris, four high, towards the nose; its light
            int step = e == 0 ? 1 : -1;
            int a = x0 + out + step;
            for (int k = 0; k < 4; k++) {
                for (int row = 0; row < 5; row++) {
                    if ((k == 0 || k == 3) && (row == 0 || row == 4)) {
                        continue;
                    }
                    int rgb = row < 2 ? iris[0] : row < 4 ? iris[1] : iris[2];
                    if ((k == 1 || k == 2) && row >= 1 && row <= 3) {
                        rgb = dark;
                    }
                    p.dot(a + step * k, TOP + row, rgb);
                }
            }
            p.dot(x0 + 1, TOP + 1, 0xFFFFFF).dot(x0 + 1, TOP, 0xFFFFFF).dot(x0 + 3, TOP + 4, 0xBFF2B0);
            // brows: one of them up
            int up = e == 0 ? 1 : 2;
            for (int i = 0; i < 4; i++) {
                p.dot(x0 + i + (e == 0 ? 0 : 1), TOP - 1 - up - (e == 0 ? (i == 0 ? 0 : 1) : (i == 3 ? 0 : i == 0 ? 0 : 1)), 0xB4622A);
            }
            // cheeks
            int rosy = FaceArt.mix(skin, 0xFF6A62, 0.5);
            for (int i = 0; i < 4; i++) {
                p.dot((e == 0 ? 0 : 12) + i, 12, FaceArt.mix(skin, rosy, i == (e == 0 ? 3 : 0) ? 0.5 : 0.9));
                p.dot((e == 0 ? 0 : 12) + i, 13, FaceArt.mix(skin, rosy, 0.5));
            }
        }
        int freckle = 0xE09A6A;
        p.dot(1, 11, freckle).dot(3, 12, freckle).dot(12, 12, freckle).dot(14, 11, freckle).dot(6, 11, freckle).dot(9, 11, freckle);
        // the grin: wide, up on one side, two teeth and the tip of a tongue
        int line = shade(FACE.lips(), 0.62);
        p.dot(4, 12, line).dot(12, 11, line).dot(11, 12, line).dot(5, 13, line).dot(10, 13, line);
        for (int x = 5; x <= 10; x++) {
            p.dot(x, 12, x == 5 || x == 10 ? FaceArt.mix(line, 0xFFFFFF, 0.25) : 0xFFFFFF);
        }
        p.dot(7, 12, 0xE6E2DE);
        for (int x = 6; x <= 9; x++) {
            p.dot(x, 13, x < 8 ? 0x8A2A32 : 0xF08088).dot(x, 14, FaceArt.mix(line, skin, x == 6 || x == 9 ? 0.75 : 0.35));
        }
    }

    private static int[] lids() {
        Tex t = new Tex(16, 16);
        int skin = FACE.skin();
        for (int x0 : EYES) {
            for (int i = 0; i < 5; i++) {
                for (int row = i == 0 || i == 4 ? 0 : -1; row < 5; row++) {
                    t.set(x0 + i, TOP + row, row == 4 && i > 0 && i < 4 || row == 3 && (i == 0 || i == 4) ? 0x4A2A1C
                            : shade(skin, row < 1 ? 0.86 : 0.95));
                }
            }
        }
        return t.px;
    }

    /** Over the skin: sleeves with pointed cuffs, and the shoes. */
    private static Tex clothes() {
        RoundInk green = SkinCanvas.cloth(GREEN, 1.4, 9);
        RoundInk shoe = SkinCanvas.cloth(RED, 1, 8);
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case RIGHT_ARM -> p.side == Side.BOTTOM ? SkinCanvas.CLEAR : p.side == Side.TOP ? green.at(p, x, y)
                    : y < 6.5 ? green.at(p, x, y) : y < 7 + 1.5 * (1 - Math.abs(x % 2 - 1)) ? LEAF : SkinCanvas.CLEAR;
            case RIGHT_LEG -> p.side == Side.TOP ? SkinCanvas.CLEAR : p.side == Side.BOTTOM ? shade(RED, 0.6)
                    : y < 9 - 1.2 * (1 - Math.abs(x % 2 - 1)) ? SkinCanvas.CLEAR : y > 11.5 ? shade(RED, 0.66) : shoe.at(p, x, y);
            default -> SkinCanvas.CLEAR;
        });
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(0xB4622A, 1.3, 111);
        int light = s.hair(0xD98240, 1.2, 112);
        int red = s.cloth(RED, 113);
        int trim = s.cloth(GREEN, 114);
        int leaf = s.cloth(LEAF, 118);
        int gold = s.metal(GOLD);
        int slot = s.plain(0x6B4A10);
        int skin = s.plain(FACE.skin());
        int pink = s.plain(FaceArt.mix(FACE.skin(), 0xF27A6A, 0.45));
        s.face(FaceArt.front(skin())).lids(lids(), 43, 67, 12, 81);
        s.lit(true);
        s.puff(0, 2.75, -4.35, 0.75, 1.1, 0, pink); // a round nose
        // the ears: long leaves that go out, up and a little back
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * 16, side * 4.0, 3.6, -0.8);
            double[][] leaves = {{4.6, 2.6, 2.4}, {5.9, 2.2, 2.0}, {7.1, 1.6, 1.7}, {8.1, 1.0, 1.5}, {8.9, 0.55, 1.2}};
            for (double[] l : leaves) {
                s.block(side * l[0], 3.6 + (l[0] - 4.6) * 0.12, -0.8, 1.4, l[1], 0.9, skin);
            }
            s.block(side * 5.4, 3.55, -1.25, 1.9, 1.3, 0.3, pink).block(side * 6.8, 3.8, -1.25, 1.4, 0.7, 0.3, pink).straight();
        }
        // a tuft that has got out from under the cap, and locks before the ears
        s.turned(0, 0, 24, 0.4, 8, -4.4).lobe(0.4, 8.6, 6.3, -4.6, 1.5, 0.9, 0.1, light).straight();
        s.turned(0, 0, -14, -1.0, 8, -4.4).lobe(-1.0, 8.6, 6.5, -4.5, 1.4, 0.9, -0.2, hair).straight();
        s.turned(0, 0, 40, 1.8, 8.2, -4.4).lobe(1.8, 8.6, 6.7, -4.4, 1.3, 0.8, 0, hair).straight();
        for (int side = -1; side <= 1; side += 2) {
            s.lobe(side * 4.2, 7.8, 4.6, -3.5, 0.9, 1.3, side * 0.25, side > 0 ? light : hair);
        }
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) {
            s.lock(side * 4.4, 7.8, 1.2, 0.9, 3.8, 2.0, 4, 0, side * 8, hair).lock(side * 4.3, 7.8, 3.2, 1.0, 5.0, 2.0, 10, 0, side * 8, light);
        }
        for (int i = -2; i <= 2; i++) {
            s.lock(i * 1.7, 7.8, 4.1, 1.9, 5.0 + (i & 1) * 0.8, 1.1, 14, 0, i * 5, i % 2 == 0 ? hair : light);
        }

        // the cap: a turned-up brim in points, the crown falls over to its left, a bell at its end
        s.drum(7.5, 9.0, 4.75, -4.75, 4.8, trim);
        for (int i = 0; i < 12; i++) {
            double[] p = Crowns.at(s, Math.PI / 6 * i, 0, 4.9, 4.95);
            s.box(p[0] - 1.25, 7.4, p[1] - 0.1, p[0] + 1.25, 8.6, p[1] + 0.35, i % 2 == 0 ? leaf : trim)
                    .box(p[0] - 0.75, 8.5, p[1] - 0.1, p[0] + 0.75, 9.3, p[1] + 0.35, i % 2 == 0 ? leaf : trim)
                    .box(p[0] - 0.3, 9.2, p[1] - 0.1, p[0] + 0.3, 9.9, p[1] + 0.35, i % 2 == 0 ? leaf : trim);
            s.straight().lit(false);
        }
        s.tube(0.2, red, new double[]{0.2, 8.6, 4.5}, new double[]{-0.1, 9.4, 4.1}, new double[]{-0.8, 10.0, 3.5},
                new double[]{-1.9, 10.4, 2.9}, new double[]{-3.3, 10.4, 2.4}, new double[]{-4.6, 10.0, 1.9},
                new double[]{-5.6, 9.2, 1.5}, new double[]{-6.3, 8.3, 1.2}, new double[]{-6.7, 7.5, 0.9});
        bell(s, -6.8, 6.9, 0.2, 1.15, gold, slot);
        return s;
    }

    /** A little round bell with its slit. */
    private static void bell(Sculpt s, double x, double y, double z, double r, int gold, int slot) {
        s.block(x, y, z, 2 * r, 1.2 * r, 1.2 * r, gold).block(x, y, z, 1.2 * r, 2 * r, 1.2 * r, gold)
                .block(x, y, z, 1.2 * r, 1.2 * r, 2 * r, gold).block(x, y, z, 1.6 * r, 1.6 * r, 1.6 * r, gold);
        s.block(x, y - r * 0.45, z, r * 1.7, r * 0.22, r * 2.04, slot);
    }

    // ---- the coat and the shoes ------------------------------------------------------------------------------------------

    private static Sculpt body() {
        Sculpt s = new Sculpt(Sculpt.On.BODY);
        int green = s.cloth(GREEN, 121);
        int fold = s.cloth(shade(GREEN, 0.84), 122);
        int leaf = s.cloth(LEAF, 123);
        int red = s.cloth(RED, 124);
        int toe = s.cloth(0xE8202C, 126);
        int belt = s.cloth(BELT, 125);
        int gold = s.metal(GOLD);
        int slot = s.plain(0x6B4A10);
        // the coat: over the chest, in at the belt, out to the hem
        s.drum(18.6, 24.1, 4.55, -2.75, 2.75, green);
        s.drum(14.6, 18.8, 4.75, -3.0, 2.95, green);
        s.drum(11.4, 13.0, 5.1, -3.5, 3.5, fold);
        s.drum(10.0, 11.6, 5.6, -4.1, 4.1, green);
        s.drum(12.8, 14.7, 5.0, -3.3, 3.3, belt);
        s.block(0, 13.75, -3.45, 2.6, 2.4, 0.5, gold).block(0, 13.75, -3.6, 1.4, 1.2, 0.5, belt).block(0.4, 13.75, -3.75, 1.0, 0.35, 0.4, gold);
        for (int i = 0; i < 10; i++) { // the hem's points, a bell on every one
            double a = Math.PI * 2 * i / 10;
            double x = Math.sin(a) * 5.7;
            double z = -Math.cos(a) * 4.3;
            int stuff = i % 2 == 0 ? leaf : green;
            s.turned(16, -Math.toDegrees(Math.atan2(Math.sin(a) / 5.7, Math.cos(a) / 4.3)), 0, x, 11.4, z);
            s.box(x - 1.65, 9.2, z - 0.1, x + 1.65, 11.4, z + 0.5, stuff).box(x - 1.1, 8.1, z - 0.1, x + 1.1, 9.3, z + 0.5, stuff)
                    .box(x - 0.5, 7.2, z - 0.1, x + 0.5, 8.2, z + 0.5, stuff);
            bell(s, x, 6.7, z + 0.1, 0.62, gold, slot);
            s.straight();
        }
        for (int i = 0; i < 10; i++) { // the collar's
            double a = Math.PI * 2 * i / 10;
            double x = Math.sin(a) * 3.6;
            double z = -Math.cos(a) * 2.4;
            int stuff = i % 2 == 0 ? red : leaf;
            s.turned(38, -Math.toDegrees(Math.atan2(Math.sin(a) / 3.6, Math.cos(a) / 2.4)), 0, x, 24.2, z);
            s.box(x - 1.25, 22.4, z - 0.35, x + 1.25, 24.6, z + 0.15, stuff).box(x - 0.75, 21.4, z - 0.35, x + 0.75, 22.5, z + 0.15, stuff);
            if (i % 2 == 0) {
                bell(s, x, 21.1, z - 0.1, 0.5, gold, slot);
            }
            s.straight();
        }
        for (int i = 0; i < 2; i++) {
            s.block(0, 19.3 - i * 2.4, -3.1, 0.9, 0.9, 0.5, gold);
        }
        // the shoes: long toes that curl up and back, a bell at each end
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 2.05;
            s.turned(0, side * -8, 0, x, 0, -2);
            s.block(x, 1.05, -3.4, 3.3, 2.1, 2.6, red).block(x, 0.95, -5.0, 2.7, 1.8, 1.6, toe).block(x, 1.45, -6.2, 2.1, 1.7, 1.3, toe);
            s.plate(0, x, 2.0, -7.4, 1.7, 1.4, 1.0, 20, 0, toe).plate(0, x, 3.2, -7.0, 1.4, 1.5, 0.9, 58, 0, toe);
            bell(s, x, 4.1, -5.2, 0.95, gold, slot);
            s.straight();
        }
        return s;
    }
}
