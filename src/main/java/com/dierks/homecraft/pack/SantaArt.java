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
 * Santa: a big soft white beard in rows of tufts, a moustache that curls up, white brows over laughing eyes, a round red nose
 * and cheeks; a floppy hat with a fur brim and a bobble; a red cape round his shoulders and a coat over a round belly, fur
 * down its front, at its hem and cuffs, a broad black belt with a gold buckle; mittens, red trousers in black boots; and on
 * his back the sack, with a bear, a cane and a present peeping out.
 */
final class SantaArt {

    static final int RED = 0xC8191F;
    private static final int DEEP = 0x9C1018;
    private static final int FUR = 0xFFFFFF;
    private static final int BEARD = 0xFFFEFA;
    /** Every other lock of it: a warm white, so that one sees them. */
    private static final int CREAM = 0xF1E8D9;
    /** The ones furthest in. */
    private static final int DEEP_WHITE = 0xD8CBB8;
    /** His white is white in the Clubhouse as well, not grey. */
    private static final int WHITE_LIGHT = 15;
    private static final int BLACK = 0x26242B;
    private static final int GOLD = 0xF2BC2E;
    private static final int SACK = 0x9A6B3C;

    private static final Face FACE = new Face(0xFBCBA8, 0x3F8FDC, 0xE9E6E0, 0xC9584E, 1.6, false, false, 0, 2, Mouth.NONE);

    private SantaArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), body(), bell(), Map.of("humanoid/person_santa", clothes()));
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
        SkinCanvas.RoundInk boot = SkinCanvas.leather(0x37333E, 8);
        return Clothes.humanoid((p, x, y) -> switch (p.part) {
            case RIGHT_ARM -> p.side == Side.BOTTOM || p.side == Side.TOP || y < 1.5 ? SkinCanvas.CLEAR // the cape lies there
                    : y < 7 ? red.at(p, x, y) : y < 9.5 ? fur.at(p, x, y) : SkinCanvas.CLEAR;
            case RIGHT_LEG -> p.side == Side.TOP ? SkinCanvas.CLEAR : p.side == Side.BOTTOM ? 0x141217
                    : y < 6 ? SkinCanvas.CLEAR : y < 7.5 ? fur.at(p, x, y) : y > 11 ? 0x6B4A32 // the sole
                    : p.side == Side.FRONT && x > 3.4 || p.side == Side.BACK && x < 0.6 ? 0x121015 // between the two boots
                    : p.side == Side.FRONT && y > 8.5 && y < 9 && x > 0.5 && x < 2 ? 0x6A6676 // a light on the toe
                    : boot.at(p, x, y);
            default -> SkinCanvas.CLEAR;
        });
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int beard = s.bright(s.hair(BEARD, 0.5, 21), WHITE_LIGHT);
        int soft = s.bright(s.hair(CREAM, 0.6, 22), WHITE_LIGHT);
        int fur = s.bright(s.fur(FUR, 23), WHITE_LIGHT);
        int snow = s.bright(s.fur(CREAM, 26), WHITE_LIGHT);
        int red = s.cloth(RED, 24);
        int nose = s.bright(s.plain(0xF0705E), 8);
        int cheek = s.bright(s.plain(0xFF9F8C), 8);
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 66, 92, 8);

        // in full light, all that is his face: a round red nose, cheeks like apples, brows, the laugh, the moustache
        s.lit(true);
        s.block(0, 2.75, -4.5, 2.0, 1.3, 1.4, nose).block(0, 2.75, -4.5, 1.4, 1.8, 1.4, nose).block(0, 2.75, -4.6, 1.5, 1.3, 1.5, nose); // no further out, or it hides an eye
        s.block(0.3, 3.15, -5.38, 0.45, 0.45, 0.1, s.bright(s.plain(0xFFC9BC), 8)); // the light on it
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 2.95, 2.5, -4.1, 1.05, 0.9, 0, cheek);
            s.turned(0, 0, side * 3, side * 2.4, 6.6, -4.4); // brows: thick, lifted, their outer ends down
            s.block(side * 2.1, 6.55, -4.6, 2.0, 1.0, 1.1, beard).straight();
            s.turned(0, 0, side * -24, side * 3.2, 6.6, -4.4);
            s.block(side * 3.7, 6.55, -4.6, 1.7, 0.85, 1.0, soft).straight();
        }
        // the laugh: wide above, round below, a tongue in it
        int mouth = s.plain(0x8A2430);
        s.block(0, 0.9, -5.9, 4.2, 1.0, 0.8, mouth).block(0, 0.4, -5.9, 3.4, 1.4, 0.82, mouth)
                .block(0, 0.1, -5.9, 2.2, 1.7, 0.84, mouth);
        s.block(0, -0.25, -6.0, 2.0, 0.7, 0.9, s.plain(0xF27E7C));
        // the moustache: two fat sweeps from under the nose, their ends curled up
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, side * 6, side * -14, side * 0.2, 2.0, -6.4);
            s.block(side * 1.25, 1.9, -6.5, 2.5, 1.5, 1.4, beard).block(side * 1.4, 1.75, -6.75, 1.7, 1.0, 1.4, beard).straight();
            s.turned(0, 0, side * 6, side * 2.4, 1.5, -6.0);
            s.block(side * 3.2, 1.5, -6.05, 2.0, 1.3, 1.3, beard).straight();
            s.puff(side * 4.35, 1.75, -5.9, 0.85, 1.2, 0, beard).puff(side * 5.0, 2.6, -5.7, 0.6, 1.0, 0, beard);
        }
        // the beard: a cloud of puffs from ear to ear, in rows that get narrower, each row before the one under it
        double[][] puffs = { // side, height, depth, size, turned to the side, which white
                {4.6, 4.9, -3.7, 1.15, 30, 0}, {4.9, 3.2, -4.0, 1.4, 30, 1}, {5.0, 1.3, -4.3, 1.6, 30, 0}, {4.8, -0.8, -4.7, 1.7, 28, 1},
                {4.0, -2.8, -5.3, 1.75, 22, 0}, {2.9, -4.7, -6.0, 1.7, 14, 1}, {1.4, -6.2, -6.6, 1.6, 6, 0},
                {3.6, -0.7, -5.9, 1.4, 18, 0}, {2.3, -2.5, -6.6, 1.4, 12, 1}, {1.2, -4.4, -7.2, 1.45, 5, 0},
                {2.4, -0.9, -5.6, 1.7, 0, 2}, {3.2, -3.6, -5.5, 1.9, 0, 2}, {1.5, -5.0, -6.3, 1.9, 0, 2}};
        int white = s.bright(s.hair(0xE6DCCB, 0.6, 27), WHITE_LIGHT);
        int[] whites = {beard, soft, s.bright(s.hair(DEEP_WHITE, 0.6, 27), WHITE_LIGHT)};
        for (double[] c : puffs) {
            for (int side = -1; side <= 1; side += 2) {
                s.puff(side * c[0], c[1] + (side > 0 ? 0.2 : 0), c[2], c[3], 1.8, side * -c[4], whites[(int) c[5]]);
            }
        }
        s.puff(0, -7.4, -6.9, 1.4, 1.7, 0, soft).puff(0, -2.4, -7.3, 1.35, 1.7, 0, beard);
        // the bobble's front, and the brim's: puffs of fur
        for (int i = -2; i <= 2; i++) {
            double a = Math.toRadians(i * 19);
            s.puff(Math.sin(a) * 5.6, 8.7 + (i & 1) * 0.15, 0.2 - Math.cos(a) * 5.6, 1.35, 1.5, i * -17, i % 2 == 0 ? fur : snow);
        }
        s.puff(-7.3, 9.0, -1.6, 1.9, 1.4, 0, fur).puff(-7.9, 9.7, -2.0, 1.0, 1.2, 12, snow).puff(-6.7, 8.4, -2.1, 1.0, 1.2, -8, snow);
        s.lit(false);

        // hair at the sides and behind: soft locks side by side from under the brim down to his collar
        s.drum(0.8, 7.6, 4.7, -4.0, 4.8, soft); // its corners off, or they come through the locks
        s.fall(7.6, 1.0, 5.2, -4.6, 5.4, 22, 62, 0.9, beard, soft, white);
        s.fall(4.4, 0.2, 5.7, -4.6, 5.9, 18, 66, 0.8, soft, beard, beard); // and fuller below
        // what is behind the beard's locks: its round mass
        s.drum(-0.6, 2.4, 4.6, -5.0, 0, soft);
        s.drum(-2.6, -0.5, 4.5, -5.6, -0.6, soft);
        s.drum(-4.6, -2.5, 3.6, -6.2, -1.4, soft);
        s.drum(-6.2, -4.5, 2.2, -6.6, -2.4, soft);

        // the hat: a rolled brim of fur, a soft crown that falls over to his left in one bow, and the bobble at its end
        s.drum(7.7, 10.0, 4.7, -4.7, 4.9, fur);
        s.fur(8.75, 5.8, -5.5, 6.0, 18, 1.35, 50, fur, snow);
        s.tube(0.2, red, s.cloth(shade(RED, 0.9), 28), new double[]{0, 9.4, 4.6}, new double[]{0, 10.6, 4.5}, new double[]{-0.1, 11.8, 4.2},
                new double[]{-0.5, 13.0, 3.8}, new double[]{-1.3, 14.1, 3.4}, new double[]{-2.4, 14.9, 3.0},
                new double[]{-3.7, 15.2, 2.7}, new double[]{-5.0, 14.9, 2.4}, new double[]{-6.0, 14.1, 2.1},
                new double[]{-6.7, 13.0, 1.8}, new double[]{-7.1, 11.8, 1.5}, new double[]{-7.2, 10.6, 1.2});
        s.ball(-7.4, 9.1, 0.4, 1.7, fur);
        for (int to = 90; to < 360; to += 90) { // round and white from every side
            double a = Math.toRadians(to);
            s.puff(-7.4 + Math.sin(a) * 1.2, 9.1, 0.4 - Math.cos(a) * 1.2, 2.0, 1.4, -s.lit(to), to == 180 ? snow : fur).lit(false);
        }
        return s;
    }

    // ---- the coat and the sack -------------------------------------------------------------------------------------------

    /** The coat's shape from the shoulders to the hem: from and to which height, half its width, its reach in front and behind. */
    private static final double[][] COAT = {{21.2, 24.0, 4.6, 3.4, 2.9}, {19.6, 21.4, 5.2, 4.4, 3.1},
            {17.8, 19.8, 6.0, 6.0, 3.2}, {15.6, 18, 6.8, 7.4, 3.3}, {13.2, 15.8, 7.0, 7.6, 3.4}, {11.6, 13.4, 6.8, 7.0, 3.6},
            {10.4, 11.8, 6.6, 6.4, 4.0}};

    private static Sculpt body() {
        Sculpt s = new Sculpt(Sculpt.On.BODY);
        int red = s.cloth(RED, 31);
        int cape = s.cloth(shade(RED, 1.06), 33);
        int fur = s.bright(s.fur(FUR, 32), WHITE_LIGHT);
        int belt = s.stuff((x, y) -> shade(BLACK, 1 + (y % 6 == 0 ? 0.25 : 0) + (speck(x, y, 5) % 5 - 2) * 0.02));
        int gold = s.metal(GOLD);
        int sack = s.stuff((x, y) -> shade(SACK, 1 + ((x + y) % 2 == 0 ? 0.05 : -0.04) + (speck(x / 3, y / 5, 7) % 5 - 2) * 0.03));
        for (double[] c : COAT) {
            s.drum(c[0], c[1], c[2], -c[3], c[4], red);
        }
        // the belly is round: its upper half catches the light
        for (int i = -2; i <= 2; i++) {
            double a = Math.toRadians(i * 30);
            s.plate(i * 30, Math.sin(a) * 6.4, 16.6, -0.4 - Math.cos(a) * 7.0, 4.2, 3.4, 0.8, 49, 0, red);
            s.plate(i * 30, Math.sin(a) * 4.8, 18.4, -0.4 - Math.cos(a) * 5.0, 3.6, 2.6, 0.8, 49, 0, red);
        }
        // fur: down the front in tufts, and the hem
        for (double[] f : new double[][]{{18.2, -6.2}, {17.2, -7.4}, {15.6, -8.0}, {11.7, -7.9}}) {
            s.plate(0, 0, f[0], f[1], 2.6, 2.4, 0.9, 49, 0, fur);
        }
        s.drum(9.2, 11.0, 6.7, -6.6, 4.4, fur);
        s.ruffle(8.7, 8.1, -8.3, 5.8, 16, 3.2, 0.5, 48, 48, 0, fur).ruffle(10.3, 7.5, -7.8, 5.3, 16, 1.8, 0.5, 60, 60, 0, fur);
        // the cape: it goes round over his shoulders, so nobody sees how square they are
        double[][] fall = {{24.0, 25.0, 6.4, 2.9}, {23.3, 24.3, 7.9, 3.2}, {22.4, 23.6, 8.9, 3.4}, {20.4, 22.7, 9.4, 3.5}};
        for (double[] f : fall) {
            s.drum(f[0], f[1], f[2], -f[3], f[3], cape); // shallow before him: his beard goes over it when he looks aside
        }
        s.drum(23.6, 25.4, 5.0, -3.6, 3.8, fur);
        // the belt, and its buckle
        s.drum(13.0, 15.6, 7.25, -7.95, 3.8, belt);
        s.block(-1.9, 14.35, -7.9, 0.9, 4.0, 0.9, gold).block(1.9, 14.35, -7.9, 0.9, 4.0, 0.9, gold);
        s.block(0, 16.0, -7.9, 3.4, 0.9, 0.9, gold).block(0, 12.7, -7.9, 3.4, 0.9, 0.9, gold);
        s.block(0.9, 14.35, -7.95, 1.4, 0.55, 0.8, gold);

        // the sack over his left shoulder
        s.turned(-6, 0, -5, 0, 14, 6);
        s.drum(7.6, 9.6, 4.0, 4.0, 11.2, sack);
        s.drum(9.4, 12.4, 5.0, 3.2, 12.6, sack);
        s.drum(12.2, 17.0, 5.3, 3.0, 13.0, sack);
        s.drum(16.8, 19.6, 4.6, 3.3, 12.2, sack);
        s.drum(19.4, 21.4, 3.7, 3.8, 11.0, sack);
        int patch = s.stuff((x, y) -> x % 8 == 0 || y % 8 == 0 ? 0xF4E3B0 : (x / 4 + y / 4) % 2 == 0 ? 0x3E8E5A : 0x347A4D);
        s.block(0.2, 13.8, 12.85, 3.4, 3.4, 0.5, patch); // where the sack is flat: beside it, it stood off
        int rope = s.stuff((x, y) -> shade(0xE8C98A, (x + 2 * y) % 4 == 0 ? 0.72 : 1));
        s.drum(20.9, 21.9, 4.1, 3.4, 11.4, rope);
        s.drum(21.8, 23.0, 4.3, 3.2, 11.6, sack);
        toys(s);
        s.straight();
        // he has it on by two broad straps, over the cape and down before his shoulders
        int strap = s.stuff((x, y) -> shade(0x8A5226, x % 4 == 0 ? 0.8 : 1 + (speck(x, y, 9) % 5 - 2) * 0.02));
        for (int side = -1; side <= 1; side += 2) {
            s.ribbon(side * 6.6, 1.6, 0.3, strap, 20.5, 4.6, 23.4, 3.6, 24.3, 2.6, 24.45, 0, 23.9, -2.5, 22.9, -3.45, 20.2, -3.75, 17.0, -4.8); // flat: his beard goes over it when he turns his head
        }
        return s;
    }

    /** The golden bell he rings: his mitten closed round its wooden handle, the bell below it, clear of his coat. */
    private static Sculpt bell() {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int gold = s.plain(GOLD);
        int light = s.plain(0xFFE794);
        int dark = s.plain(0xC98A1C);
        int inside = s.plain(0x7A4E12);
        int wood = s.plain(0x9A5F34);
        CustomersArt.fist(s, 0x2F8F4E, 2.05, 2.0);
        double z = -3.1;
        s.lit(true).turned(0, 0, 14, 0, 1.4, z);
        s.block(0, 1.6, z, 1.2, 4.2, 1.2, wood).block(0, 3.9, z, 1.9, 1.1, 1.9, wood);
        // round and smooth: a shoulder, a waist, a wide lip; one light down its side
        double[][] rings = {{-1.2, -0.2, 1.2}, {-2.2, -1.1, 2.1}, {-4.6, -2.1, 2.6}, {-5.6, -4.5, 3.1}, {-6.5, -5.5, 3.8}};
        for (int i = 0; i < rings.length; i++) {
            double[] r = rings[i];
            s.disc(0, z, r[0], r[1], r[2], i == 0 || i == 4 ? dark : gold);
        }
        s.block(0, -3.3, z - 2.6, 0.7, 2.4, 0.12, light).block(0, -5.05, z - 3.1, 0.8, 0.9, 0.12, light);
        s.block(0, -6.7, z, 5.0, 0.4, 4.0, inside).block(0, -7.3, z, 1.6, 1.4, 1.6, wood);
        s.straight().lit(false);
        return s;
    }

    /** What peeps out of the sack: a bear, a striped cane, a present with a bow. */
    private static void toys(Sculpt s) {
        int bear = s.fur(0xB57A42, 41);
        int muzzle = s.plain(0xF0D2A4);
        int dark = s.plain(0x2A1A14);
        int cane = s.stuff((x, y) -> Math.floorMod(y, 6) < 3 ? 0xD8232E : 0xFFFFFF);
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
        // it leans out to his left, clear of his white hair
        s.turned(0, 0, 22, -4.4, 22.5, 6.8);
        s.block(-4.4, 25.6, 6.8, 1.2, 6.6, 1.2, cane).block(-4.9, 29.2, 6.8, 1.6, 1.2, 1.2, cane)
                .block(-6.1, 29.7, 6.8, 1.8, 1.2, 1.2, cane).block(-7.3, 29.2, 6.8, 1.3, 1.3, 1.2, cane)
                .block(-7.6, 28.1, 6.8, 1.2, 1.5, 1.2, cane);
        s.straight();
    }
}
