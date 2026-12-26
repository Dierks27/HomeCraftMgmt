package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Biscuit, a big boy who plays whatever comes into his head: the game's own Kai as he has always been here, with his tan skin,
 * his pale blond mop down to the shoulders, the dark red band in it, the dark purple jacket edged in lilac, the red sash and
 * the pink sandals. His own now: a freckled nose, a grin with a gap in it, hair that stands up where he slept on it, and a
 * biscuit with a bite out of it on his headband (and a big one on his back, where the ring was).
 */
final class BiscuitArt {

    private static final int SKIN = 0xE7A56C;
    private static final int HAIR = 0xF9D380;
    private static final int RED = 0xC43450;
    private static final int COAT = 0x6A3F86;
    private static final int EDGE = 0xD2A2E4;
    private static final int BLACK = 0x373048;
    private static final int DOUGH = 0xE0A354;
    private static final int CHIP = 0x5A3320;

    private static final Face FACE = new Face(SKIN, 0x3F9A86, 0xD8A658, 0xB4574A, 0.9, false, false, 1, 0, Mouth.NONE);

    /** The biscuit: round, a bite out of its upper corner, chips in it, a pale edge where the light falls. */
    static final Stamp BISCUIT = new Stamp("odlc", new int[]{0xB87A34, DOUGH, 0xF6CB83, CHIP},
            "   oddd   ",
            "  ollddd  ",
            " oldcddo  ",
            "olddddddo ",
            "oldddcdddo",
            "odcddddddo",
            "oddddddcdo",
            " oddcdddo ",
            "  oddddo  ",
            "   oooo   ");

    private BiscuitArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), null, null, Map.of(
                "humanoid/person_biscuit", Clothes.humanoid(Clothes.sloped((p, x, y) -> p.part == Part.RIGHT_LEG ? SkinCanvas.CLEAR : jacket(p, x, y))),
                "humanoid_leggings/person_biscuit", Clothes.humanoid(BiscuitArt::sash)));
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(false);
        FaceArt.paint(c, FACE);
        Panel f = c.panel(Part.HEAD, Side.FRONT);
        int freckle = shade(SKIN, 0.76);
        for (int[] d : new int[][]{{6, 9}, {9, 9}, {4, 12}, {2, 11}, {11, 12}, {13, 11}}) {
            f.dot(d[0], d[1], freckle);
        }
        for (int[] d : new int[][]{{3, 6}, {4, 6}, {11, 6}, {12, 6}}) {
            f.dot(d[0], d[1], 0x7A5230); // the lids
        }
        // a wide grin, and the gap between his front teeth
        int soft = FaceArt.mix(SKIN, 0xC4604E, 0.6);
        f.dot(4, 11, soft(soft)).dot(11, 11, soft(soft)).dot(4, 12, soft).dot(11, 12, soft);
        for (int x = 5; x <= 10; x++) { // teeth in one row, only a small dark dot for the one that is still to come
            f.dot(x, 12, 0xFFFDF8).dot(x, 13, x == 5 || x == 10 ? soft : x == 8 ? 0x9A4A40 : 0xFFFDF8);
        }
        for (int x = 6; x <= 9; x++) {
            f.dot(x, 14, x == 6 || x == 9 ? soft(soft) : 0xD07060);
        }
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> SkinCanvas.hair(shade(HAIR, 0.9), 5).at(p, x, y));
        }
        f.ink((x, y) -> y < 1 ? SkinCanvas.hair(shade(HAIR, 0.9), 5).at(f, x, y) : SkinCanvas.KEEP);
        SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
        SkinCanvas.RoundInk shirt = SkinCanvas.cloth(BLACK, 1.5, 3);
        c.cover(Part.BODY, false, (p, x, y) -> p.side == Side.FRONT && Math.abs(x - 4) < 1.8 - y * 0.8 ? skin.at(p, x, y)
                : p.side == Side.FRONT && Math.abs(x - 4) < 2.3 - y * 0.8 ? 0x4A4458 : shirt.at(p, x, y));
        c.cover(Part.BODY, true, (p, x, y) -> jacket(p, x, y)); // the jacket again: with wings on he has no coat over it
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side != Side.TOP && (y > 8 || p.side == Side.BOTTOM) ? skin.at(p, x, y) : sleeve(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 2) < 0.26, 0.85);
        }
        Clothes.shoulders(c, BiscuitArt::sleeve);
        SkinCanvas.RoundInk trousers = SkinCanvas.cloth(BLACK, 1.4, 11);
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? 0x7A3038 : p.side == Side.TOP || y < 8 ? trousers.at(p, x, y)
                    : y < 9 ? shade(BLACK, 1.45) : y < 11.5 ? skin.at(p, x, y) : 0x7A3038);
            c.cover(leg, true, BiscuitArt::sandal); // close to his feet: over them like a boot it is an empty box round them
        }
        return c;
    }

    /** The end of his grin, where it goes into his cheek. */
    private static int soft(int in) {
        return FaceArt.mix(in, SKIN, 0.5);
    }

    // ---- the clothes -----------------------------------------------------------------------------------------------------

    /** The jacket, open in front over the shirt, edged in lilac; the biscuit on its back. */
    private static int jacket(Panel p, double x, double y) {
        SkinCanvas.RoundInk cloth = SkinCanvas.cloth(COAT, 1.6, 4);
        if (p.part.arm()) {
            return p.side == Side.BOTTOM || p.side != Side.TOP && y > 8 ? SkinCanvas.CLEAR : sleeve(p, x, y);
        }
        double m = Math.abs(x - 4);
        return switch (p.side) {
            case BOTTOM -> SkinCanvas.CLEAR;
            case TOP -> m < 2 ? SkinCanvas.CLEAR : cloth.at(p, x, y);
            case FRONT -> {
                double open = 1.4 + 0.06 * y;
                if (m < open || m > 2.6 && y < 8.5) { // where a sleeve lies over it
                    yield SkinCanvas.CLEAR;
                }
                yield m < open + 1 ? shade(EDGE, (m < open + 0.5 ? 1.08 : 0.86) - y * 0.012) : y > 11 ? shade(EDGE, 0.8) : cloth.at(p, x, y);
            }
            case BACK -> m > 2.6 && y < 8.5 ? SkinCanvas.CLEAR : y > 11 ? shade(EDGE, 0.8) : y < 0.5 ? EDGE : BISCUIT.on(x, y, 4, 5.4, cloth.at(p, x, y));
            default -> y < 8.5 ? SkinCanvas.CLEAR : y > 11 ? shade(EDGE, 0.8) : cloth.at(p, x, y);
        };
    }

    /** A wide sleeve to below the elbow, two lilac bands round it. */
    private static int sleeve(Panel p, double x, double y) {
        if (p.side != Side.TOP && (y > 5 && y < 6.5 || y > 7.5)) {
            return shade(EDGE, y > 7.5 ? 1.04 : y > 6 ? 0.78 : 0.94);
        }
        return SkinCanvas.cloth(COAT, 1.4, 7).at(p, x, y);
    }

    /** The red sash round his hips, knotted at his right, its two ends down the leg; the trousers' wide legs. */
    private static int sash(Panel p, double x, double y) {
        SkinCanvas.RoundInk red = SkinCanvas.cloth(RED, 1.2, 5);
        if (p.part == Part.BODY) {
            return p.side == Side.TOP || p.side == Side.BOTTOM || y < 9 ? SkinCanvas.CLEAR : y > 9.9 && y < 10.4 ? shade(RED, 0.7) : red.at(p, x, y);
        }
        if (p.part != Part.RIGHT_LEG) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.TOP) {
            return shade(RED, 0.9);
        }
        if (p.side == Side.BOTTOM || y > 8.5 || Clothes.past(p, x)) {
            return SkinCanvas.CLEAR;
        }
        return y < 1 ? red.at(p, x, y) : y > 7.8 ? shade(BLACK, 1.5) : SkinCanvas.cloth(shade(BLACK, 1.12), 1.4, 12).at(p, x, y);
    }

    /** Sandals, on the skin's outer layer: a pink sole, a red strap over the toes, a white one from it to the ankle and round it. */
    private static int sandal(Panel p, double x, double y) {
        if (p.side == Side.BOTTOM) {
            return shade(0xF0C3CE, 0.7);
        }
        if (p.side == Side.TOP || y < 9.5) {
            return SkinCanvas.KEEP;
        }
        if (y > 11) {
            return shade(0xF0C3CE, y > 11.5 ? 0.84 : 1.04);
        }
        if (y > 10.5) {
            return 0xC04A56;
        }
        return y < 10 || p.side == Side.FRONT && Math.abs(x - 2) < 0.5 ? 0xFFF1F3 : SkinCanvas.KEEP;
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.3, 61);
        int light = s.hair(0xFFE7A8, 1.2, 62);
        int gold = s.hair(0xF2BE5C, 1.2, 66);
        int red = s.cloth(RED, 64);
        int knot = s.cloth(shade(RED, 0.8), 65);
        int dough = s.plain(0xCE8A3E);
        int crust = s.plain(0x96571F);
        int rim = s.plain(0xF2BD70);
        int chip = s.plain(CHIP);
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 83, 47, 101);

        s.lit(true);
        s.nose(2.75, 1.5, 0.8, 0.4, s.plain(0xF2B380));
        // the band goes round over his brow, a little askew as everything on him, the biscuit on it, bitten
        s.turned(0, 0, 3, 0, 7.2, 0);
        s.block(0, 7.2, -4.75, 9.6, 1.2, 0.7, red);
        s.block(0, 6.75, -4.8, 9.6, 0.3, 0.7, knot).straight();
        double by = 8.7;
        s.turned(0, 0, 8, 0, by, -5);
        // its crust stands out all round, darker than his hair
        s.block(0, by, -5.4, 4.3, 2.0, 0.7, crust).block(0.15, by - 0.45, -5.4, 2.4, 3.6, 0.7, crust).block(0.55, by + 1.3, -5.4, 1.7, 1.5, 0.7, crust)
                .block(0.1, by - 0.4, -5.42, 3.6, 2.9, 0.7, crust).block(1.0, by + 0.7, -5.42, 1.8, 1.8, 0.7, crust);
        s.block(0, by, -5.55, 3.6, 1.6, 0.7, dough).block(0.15, by - 0.4, -5.55, 1.9, 2.9, 0.7, dough).block(0.5, by + 1.25, -5.55, 1.2, 1.0, 0.7, dough)
                .block(0.1, by - 0.35, -5.57, 2.9, 2.2, 0.7, dough).block(0.9, by + 0.7, -5.57, 1.3, 1.3, 0.7, dough);
        s.block(1.1, by + 1.15, -5.65, 0.7, 0.45, 0.7, rim).block(1.5, by + 0.5, -5.65, 0.45, 0.9, 0.7, rim);
        s.block(0.8, by - 0.25, -5.7, 0.6, 0.6, 0.7, chip).block(-0.8, by - 0.1, -5.7, 0.6, 0.6, 0.7, chip).block(0.35, by + 0.85, -5.7, 0.55, 0.55, 0.7, chip)
                .block(-0.35, by - 1.15, -5.7, 0.55, 0.5, 0.7, chip);
        s.straight();
        // under the band his fringe, blown to his left: short tufts of different length, none a slab
        for (int i = 0; i < 7; i++) {
            double x = 3.7 - i * 1.25;
            s.turned(0, 0, -20 - i % 3 * 9, x, 7.0, -4.5);
            s.lobe(x, 7.2, 5.9 - (i == 0 || i == 6 ? 0.8 : i % 2 * 0.35), -4.5 - i % 2 * 0.12, 1.15, 0.7, 0, i % 3 == 0 ? hair : i % 3 == 1 ? light : gold).straight();
        }
        // over it the mop starts, to both sides of the biscuit
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 2; i++) {
                double x = side * (2.8 + i * 1.1);
                s.turned(0, 0, side * (16 + i * 22), x, 8.3 + i * -0.25, -4.7);
                s.puff(x, 9.0 - i * 0.55, -4.7, 1.15, 1.3, 0, i % 2 == 0 ? light : hair).straight();
            }
            // shaggy locks beside his cheeks, their ends flicked out
            s.lobe(side * 4.5, 6.6, 1.6, -3.9, 1.3, 1.2, side * 0.6, side > 0 ? light : hair);
            s.lobe(side * 5.0, 6.8, 0.4, -3.3, 1.3, 1.2, side * 0.9, side > 0 ? hair : light);
        }
        for (int side = -1; side <= 1; side += 2) { // the same locks as one sees them from the side
            s.lit(side * 90);
            s.lobe(side * 5.3, 7.0, 1.2, -3.5, 0.9, 1.1, 0, light).lobe(side * 5.35, 7.0, 0.2, -2.6, 0.9, 1.3, 0, hair);
        }
        s.lit(false);

        // the mop: rows of shaggy tufts, each row over the one below it, down to his shoulders. They lean back so far that the
        // game draws them as bright as tops: he is as fair behind as before
        s.box(-4.4, 5.0, -3.8, 4.4, 8.7, 4.6, hair);
        s.drum(8.3, 9.4, 3.9, -4.0, 4.1, hair);
        s.box(-4.35, 0.6, -1.2, 4.35, 6.0, 4.6, hair);
        int[] straws = {light, hair, gold};
        s.fall(8.2, -1.0, 4.85, -4.2, 5.1, 20, 62, 1.6, light, hair, light, gold, hair);
        s.fall(5.6, -0.4, 5.6, -4.7, 5.8, 15, 70, 1.4, hair, light, gold); // shaggier below
        double[][] rows = {{8.4, 4.5, 11, 30}, {9.5, 3.0, 9, 0}, {10.3, 1.3, 5, 0}}; // the crown, tousled
        for (int r = 0; r < rows.length; r++) {
            double[] row = rows[r];
            int n = (int) row[2];
            for (int i = 0; i < n; i++) {
                double to = 360.0 * (i + r % 2 * 0.5) / n;
                if (Math.abs(Math.IEEEremainder(to, 360)) < row[3]) {
                    continue;
                }
                double a = Math.toRadians(to);
                int k = DressArt.speck(i, r, 7);
                double out = row[1] + k % 3 * 0.15;
                s.plate(to, Math.sin(a) * out, row[0] + k % 4 * 0.12, 0.4 - Math.cos(a) * out, 2 * Math.PI * row[1] / n * 1.22, 3.0, 0.4, 62 + r * 7, k % 5 * 5 - 10, straws[k % 3]);
            }
        }
        // where he slept on it
        s.fur(10.5, 0.9, -0.4, 1.8, 5, 1.1, 0, light, hair, gold).fur(11.3, 0.4, 0.4, 1.4, 4, 0.8, 0, hair, light); // one fluffy tuft

        // the band's way round, and its knot behind with two ends that hang
        // close to his hair, one piece from the front all round
        double[][] way = {{4.5, -4.75}, {5.4, -3.7}, {5.75, -1.6}, {5.75, 1.6}, {5.2, 4.0}, {3.6, 5.7}, {0, 6.2}};
        for (int side = -1; side <= 1; side += 2) {
            double[][] w = new double[way.length][];
            for (int i = 0; i < way.length; i++) {
                w[i] = new double[]{side * way[i][0], way[i][1]};
            }
            s.belt(6.55, 7.75, 0.7, 0.05, red, w);
        }
        s.block(0, 7.0, 6.7, 1.8, 1.7, 1.2, knot);
        s.lock(1.0, 6.8, 6.9, 1.4, 5.4, 0.6, 14, 0, 18, red).lock(-1.0, 6.8, 6.9, 1.4, 4.6, 0.6, 18, 0, -20, red);
        return s;
    }
}
