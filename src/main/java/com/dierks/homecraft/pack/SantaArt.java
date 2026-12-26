package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Santa: a big soft beard in rows of curls, a moustache, white brows over merry eyes, a round nose; a floppy hat with a fur
 * brim and a bobble; a red coat over a round belly, fur down its front, at its hem, collar and cuffs, a broad black belt with
 * a gold buckle; mittens, boots; and on his back the sack, with a bear, a cane, a present and a star peeping out.
 */
final class SantaArt {

    static final int RED = 0xC8191F;
    private static final int DEEP = 0x9C1018;
    private static final int FUR = 0xFFFFFF;
    private static final int BEARD = 0xFFFFFF;
    private static final int BLACK = 0x26242B;
    private static final int GOLD = 0xF2BC2E;
    private static final int SACK = 0x9A6B3C;

    private static final Face FACE = new Face(0xF3BE9C, 0x3F7FBF, 0xE9E6E0, 0xC9584E, 1.6, false, true, 0, 2, Mouth.NONE);

    private SantaArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), body(), null, Map.of("humanoid/person_santa", clothes()));
    }

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(false);
        FaceArt.paint(c, FACE);
        // white hair round the head, a bare forehead under the hat
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            c.panel(Part.HEAD, s).ink((x, y) -> SkinCanvas.hair(0xEDEAE4, 5).at(c.panel(Part.HEAD, s), x, y));
        }
        c.cover(Part.BODY, false, SkinCanvas.cloth(RED, 1.5, 3));
        c.band(Part.BODY, false, 8, 10, BLACK);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, SkinCanvas.cloth(RED, 1, 7));
            c.round(arm, false, 8.5, 12, SkinCanvas.knit(0x2F8F4E, 4)); // green mittens
            c.panel(arm, Side.BOTTOM).ink((x, y) -> SkinCanvas.knit(0x2F8F4E, 4).at(c.panel(arm, Side.BOTTOM), x, y));
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, SkinCanvas.cloth(shade(RED, 0.92), 1, 11));
            c.round(leg, false, 6, 12, SkinCanvas.leather(BLACK, 2));
            c.panel(leg, Side.BOTTOM).fill(0x141217);
        }
        return c;
    }

    /** What lies over the skin like armour: puffy sleeves with fur cuffs, tall boots with fur at the top. */
    private static Tex clothes() {
        SkinCanvas.RoundInk red = SkinCanvas.cloth(RED, 1.2, 9);
        SkinCanvas.RoundInk fur = SkinCanvas.fur(FUR, 6);
        SkinCanvas.RoundInk boot = SkinCanvas.leather(BLACK, 8);
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case RIGHT_ARM -> p.side == Side.BOTTOM ? SkinCanvas.CLEAR : p.side == Side.TOP ? red.at(p, x, y)
                    : y < 7 ? red.at(p, x, y) : y < 9.5 ? fur.at(p, x, y) : SkinCanvas.CLEAR;
            case RIGHT_LEG -> p.side == Side.TOP ? SkinCanvas.CLEAR : p.side == Side.BOTTOM ? 0x141217
                    : y < 4.5 ? SkinCanvas.CLEAR : y < 6.5 ? fur.at(p, x, y) : y > 11 ? 0x16141A : boot.at(p, x, y);
            default -> SkinCanvas.CLEAR;
        });
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int beard = s.hair(BEARD, 0.34, 21);
        int soft = s.hair(shade(BEARD, 0.95), 0.4, 22);
        int fur = s.fur(FUR, 23);
        int red = s.cloth(RED, 24);
        int deep = s.cloth(DEEP, 25);
        int nose = s.plain(0xF08A74);
        int cheek = s.plain(0xF59A86);
        s.lids(FaceArt.lids(FACE), 66, 92, 8);

        // the nose, a round button, and two cheeks as red as apples
        s.block(0, 3.1, -4.7, 2.0, 1.8, 1.6, nose).block(0, 3.1, -5.0, 1.4, 1.3, 1.6, nose);
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 2.75, 2.75, -4.1, 1.9, 1.3, 0.9, cheek).block(side * 2.75, 2.75, -4.25, 1.3, 0.9, 0.9, cheek);
            // brows, bushy and lifted in a laugh
            s.turned(0, 0, side * 5, side * 2.5, 6.4, -4.3);
            s.block(side * 2.3, 6.35, -4.5, 2.2, 0.85, 1.0, beard).straight();
            s.turned(0, 0, side * -28, side * 3.4, 6.3, -4.3);
            s.block(side * 3.8, 6.2, -4.45, 1.5, 0.75, 0.9, beard).straight();
        }

        // hair at the sides and behind, under the brim
        for (int side = -1; side <= 1; side += 2) {
            s.lock(side * 4.35, 6.4, 0.2, 1.4, 5.2, 3.0, 0, 0, side * -6, soft);
            s.lock(side * 4.45, 6.4, 2.6, 1.5, 6.0, 3.0, 4, 0, side * -7, beard);
            s.lock(side * 2.9, 6.4, 4.4, 3.0, 6.6, 1.6, 8, 0, side * -4, soft);
        }
        s.lock(0, 6.4, 4.6, 3.6, 7.2, 1.7, 9, 0, 0, beard);

        // the beard: rows of curls from ear to ear, each row lower, nearer the middle and further out
        for (int side = -1; side <= 1; side += 2) { // down the cheeks
            s.lock(side * 4.2, 4.2, -1.4, 1.7, 5.6, 2.8, -4, 0, side * -4, beard);
            s.lock(side * 3.7, 3.2, -3.4, 2.2, 5.6, 2.2, -8, side * 14, side * -5, soft);
        }
        // the mass itself, round in front of the chin and down to the belly
        s.drum(-1.4, 1.6, 4.6, -7.7, -1.0, soft);
        s.drum(-3.6, -1.2, 4.0, -7.0, -1.8, soft);
        s.drum(-4.9, -3.4, 2.9, -7.2, -2.6, soft);
        double[][] rows = { // height, how many, how far to the side, how far out, long
                {2.2, 5, 3.7, 5.7, 4.6}, {0.0, 5, 3.5, 6.7, 4.8}, {-2.2, 4, 2.6, 7.0, 4.6}, {-4.2, 3, 1.5, 6.9, 4.2}};
        for (int r = 0; r < rows.length; r++) {
            int n = (int) rows[r][1];
            for (int i = 0; i < n; i++) {
                double o = n == 1 ? 0 : 2.0 * i / (n - 1) - 1; // -1..1 across
                double x = o * rows[r][2];
                double z = -rows[r][3] + Math.abs(o) * Math.abs(o) * 2.1;
                s.lock(x, rows[r][0] - Math.abs(o) * 0.2, z, 2.3, rows[r][4] - Math.abs(o) * 0.7, 1.7, -5 + r * 3, o * 26, o * -7,
                        (i + r) % 2 == 0 ? beard : soft);
            }
        }
        // the moustache: two sweeps from under the nose, their ends curled up
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, side * 8, side * -14, side * 0.3, 2.3, -5.6);
            s.block(side * 1.3, 1.95, -5.9, 2.5, 1.5, 1.8, beard);
            s.block(side * 2.9, 1.75, -5.6, 1.7, 1.2, 1.5, beard);
            s.straight();
            s.turned(0, side * 14, side * 18, side * 3.9, 0.9, -5.0);
            s.block(side * 4.4, 1.0, -5.0, 1.7, 0.95, 1.2, beard);
            s.straight();
        }
        // the lower lip, smiling between the moustache and the beard
        s.block(0, 1.15, -6.35, 1.7, 0.55, 0.6, s.plain(0xC25048));

        // the hat: a brim of fur, a soft crown that leans back and falls over to his left, and the bobble
        s.drum(7.0, 9.3, 5.0, -5.0, 5.0, fur);
        for (int i = 0; i < 12; i++) { // the brim's tufts
            double a = Math.PI * 2 * i / 12;
            s.turned(0, 30 * i, 0, Math.sin(a) * 4.6, 8.1, -Math.cos(a) * 4.6);
            s.block(Math.sin(a) * 4.75, 8.1 + (i % 2) * 0.3 - 0.15, -Math.cos(a) * 4.75, 2.1, 2.1, 1.6, fur);
        }
        s.straight();
        s.drum(8.9, 10.6, 4.5, -4.4, 4.5, red);
        s.turned(6, 0, 8, 0, 10.4, 0.4).drum(10.3, 12.2, 3.9, -3.5, 4.3, red);
        s.turned(12, 0, 20, 0, 11.6, 0.8).drum(11.8, 13.6, 3.1, -2.4, 3.8, red);
        s.turned(16, 0, 48, -1.0, 13.0, 1.2);
        s.block(-1.6, 14.0, 1.3, 4.4, 2.6, 4.2, red).block(-1.6, 14.0, 1.3, 3.6, 3.1, 3.4, red);
        s.turned(10, 0, 96, -3.6, 13.6, 1.6);
        s.block(-3.6, 15.2, 1.7, 3.2, 3.4, 3.0, red).block(-3.6, 15.0, 1.7, 3.5, 1.2, 3.2, deep);
        s.turned(4, 0, 150, -6.2, 12.6, 1.9);
        s.block(-6.0, 13.8, 1.9, 2.3, 3.4, 2.2, red);
        s.straight();
        s.ball(-7.4, 8.5, 1.9, 1.8, fur);
        return s;
    }

    // ---- the coat and the sack -------------------------------------------------------------------------------------------

    /** The coat's shape from the shoulders to the hem: from and to which height, half its width, its reach in front and behind. */
    private static final double[][] COAT = {{22.6, 24.2, 4.2, 2.6, 2.6}, {20.8, 22.8, 4.6, 3.8, 2.9}, {18.8, 21, 5.1, 5.2, 3.1},
            {16, 19, 5.6, 6.3, 3.3}, {13.2, 16.2, 5.9, 6.7, 3.4}, {11.2, 13.4, 6.0, 6.2, 3.6}, {9.6, 11.4, 6.2, 5.8, 4.0}};

    private static Sculpt body() {
        Sculpt s = new Sculpt(Sculpt.On.BODY);
        int red = s.cloth(RED, 31);
        int fur = s.fur(FUR, 32);
        int belt = s.stuff((x, y) -> shade(BLACK, 1 + (y % 6 == 0 ? 0.25 : 0) + (speck(x, y, 5) % 5 - 2) * 0.02));
        int gold = s.metal(GOLD);
        int sack = s.stuff((x, y) -> shade(SACK, 1 + ((x + y) % 2 == 0 ? 0.05 : -0.04) + (speck(x / 3, y / 5, 7) % 5 - 2) * 0.03));
        for (double[] c : COAT) {
            s.drum(c[0], c[1], c[2], -c[3], c[4], red);
        }
        // fur: the collar, all down the front, the hem
        s.drum(23.2, 24.9, 4.7, -3.4, 3.4, fur);
        for (double[] c : COAT) {
            s.block(0, (c[0] + c[1]) / 2, -c[3] - 0.15, 2.1, c[1] - c[0] + 0.05, 1.3, fur);
        }
        s.drum(8.2, 10.2, 6.8, -6.5, 4.6, fur);
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            double x = Math.sin(a) * 6.1;
            double z = -0.95 - Math.cos(a) * 5.0;
            s.turned(0, 360.0 * i / 14, 0, x, 9.2, z);
            s.block(x, 9.2 + (i % 2) * 0.36 - 0.18, z, 2.6, 2.3, 1.6, fur);
        }
        s.straight();
        // the belt, and its buckle
        s.drum(13.3, 15.6, 6.2, -7.15, 3.8, belt);
        s.block(-1.7, 14.4, -7.7, 0.8, 3.2, 0.9, gold).block(1.7, 14.4, -7.7, 0.8, 3.2, 0.9, gold);
        s.block(0, 15.6, -7.7, 4.2, 0.8, 0.9, gold).block(0, 13.2, -7.7, 4.2, 0.8, 0.9, gold);
        s.block(0.5, 14.4, -7.7, 2.2, 0.5, 0.8, gold);
        for (double y : new double[]{17.6, 20}) { // two big buttons on the fur
            s.block(0, y, y > 18 ? -6.2 : -7.3, 1.1, 1.1, 0.6, belt);
        }

        // the sack over his left shoulder
        s.turned(-6, 0, -5, 0, 14, 6);
        s.drum(7.6, 9.6, 4.0, 4.0, 11.2, sack);
        s.drum(9.4, 12.4, 5.0, 3.2, 12.6, sack);
        s.drum(12.2, 17.0, 5.3, 3.0, 13.0, sack);
        s.drum(16.8, 19.6, 4.6, 3.3, 12.2, sack);
        s.drum(19.4, 21.4, 3.7, 3.8, 11.0, sack);
        int patch = s.stuff((x, y) -> x % 8 == 0 || y % 8 == 0 ? 0xF4E3B0 : (x / 4 + y / 4) % 2 == 0 ? 0x3E8E5A : 0x347A4D);
        s.block(1.8, 13.6, 12.95, 3.4, 3.4, 0.5, patch);
        int rope = s.stuff((x, y) -> shade(0xE8C98A, (x + 2 * y) % 4 == 0 ? 0.72 : 1));
        s.drum(20.9, 21.9, 4.1, 3.4, 11.4, rope);
        s.drum(21.8, 23.0, 4.3, 3.2, 11.6, sack);
        toys(s);
        s.straight();
        // the rope over his shoulder and down his chest
        s.turned(0, 0, 0, 0, 0, 0);
        s.block(-3.1, 24.6, 1.4, 1.2, 1.0, 7.4, rope);
        s.turned(-13, 0, -12, -3.1, 24.6, -2.6).block(-3.1, 20.0, -3.9, 1.2, 9.2, 0.9, rope);
        s.straight();
        return s;
    }

    /** What peeps out of the sack: a bear, a striped cane, a present with a bow, a star. */
    private static void toys(Sculpt s) {
        int bear = s.fur(0xB57A42, 41);
        int muzzle = s.plain(0xF0D2A4);
        int dark = s.plain(0x2A1A14);
        int cane = s.stuff((x, y) -> (x + y) % 8 < 4 ? 0xD8232E : 0xFFFFFF);
        int gift = s.stuff((x, y) -> (x % 8 < 2 && y % 8 < 2) ? 0xFFFFFF : 0x3C8FD6);
        int ribbon = s.plain(0xFFD84A);
        // the bear looks over the rim, back at whoever walks behind him
        s.block(-1.6, 24.8, 9.4, 4.2, 3.8, 3.6, bear);
        s.block(-3.3, 26.9, 9.2, 1.5, 1.5, 1.1, bear).block(0.1, 26.9, 9.2, 1.5, 1.5, 1.1, bear);
        s.block(-1.6, 24.2, 11.4, 1.9, 1.5, 0.8, muzzle).block(-1.6, 24.6, 11.9, 0.8, 0.6, 0.4, dark);
        s.block(-2.7, 25.4, 11.3, 0.6, 0.7, 0.4, dark).block(-0.5, 25.4, 11.3, 0.6, 0.7, 0.4, dark);
        // the present
        s.turned(8, 22, 10, 2.4, 24, 7);
        s.block(2.4, 24.4, 6.6, 3.6, 4.4, 3.6, gift).block(2.4, 24.4, 6.6, 0.9, 4.5, 3.7, ribbon)
                .block(2.4, 24.4, 6.6, 3.7, 4.5, 0.9, ribbon);
        s.block(1.7, 27.1, 6.6, 1.3, 1.0, 0.9, ribbon).block(3.1, 27.1, 6.6, 1.3, 1.0, 0.9, ribbon);
        // the cane: its stem, and the hook in five pieces
        s.turned(0, -30, 12, -2.6, 23, 5.4);
        s.block(-2.6, 25.6, 5.4, 1.1, 6.4, 1.1, cane).block(-2.0, 29.0, 5.4, 1.5, 1.1, 1.1, cane)
                .block(-0.9, 29.5, 5.4, 1.7, 1.1, 1.1, cane).block(0.2, 28.9, 5.4, 1.2, 1.3, 1.1, cane)
                .block(0.5, 27.9, 5.4, 1.1, 1.3, 1.1, cane);
        s.straight();
    }
}
