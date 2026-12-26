package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Mabel, who goes by her nose and laughs when it was wrong: the game's own Makena as she has always been here, with her very
 * dark skin, the plum-dark hair swept over her brow and down over one shoulder, the mustard jumper and the dusty rose
 * trousers. Her own now: a big daisy over her ear, dimples, a jumper so thick one wants to be hugged by it, its collar rolled
 * up to her chin. (Lady Thimble has the same skin in the game: Mabel is young, has loose curls
 * and no plait, and nothing pink or gold about her.)
 */
final class MabelArt {

    private static final int SKIN = 0x6E4A36;
    private static final int HAIR = 0x43212B;
    private static final int SHINE = 0x8E4C5C;
    private static final int WOOL = 0xE9A21E;
    private static final int ROSE = 0xB95A58;
    private static final int CREAM = 0xFFF6E2;

    private static final Face FACE = new Face(SKIN, 0x8A5A2A, 0x2A1618, 0xB4595A, 1.0, true, false, 1, 0, Mouth.GRIN);

    private MabelArt() {
    }

    static PeopleArt.Made made() {
        return new PeopleArt.Made(skin(), head(), null, null, Map.of(
                "humanoid/person_mabel", Clothes.humanoid(Clothes.sloped((p, x, y) -> p.part == Part.RIGHT_LEG ? shoe(p, x, y) : jumper(p, x, y, true))),
                "humanoid_leggings/person_mabel", Clothes.humanoid(MabelArt::trousers)));
    }

    // ---- the skin --------------------------------------------------------------------------------------------------------

    private static SkinCanvas skin() {
        SkinCanvas c = new SkinCanvas(true);
        FaceArt.paint(c, FACE);
        Panel f = c.panel(Part.HEAD, Side.FRONT);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 4 && (s == Side.RIGHT ? x > 6 : x < 2) ? SkinCanvas.KEEP : SkinCanvas.hair(HAIR, 5).at(p, x, y));
        }
        f.ink((x, y) -> y < 1 ? SkinCanvas.hair(HAIR, 5).at(f, x, y) : SkinCanvas.KEEP);
        f.dot(3, 13, shade(SKIN, 0.86)).dot(12, 13, shade(SKIN, 0.86)); // dimples, no more than a shade
        SkinCanvas.RoundInk skin = SkinCanvas.skin(SKIN);
        c.cover(Part.BODY, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > 11.5 ? SkinCanvas.cloth(ROSE, 1.4, 11).at(p, x, y)
                : jumper(p, x, y, false));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side != Side.TOP && (y > 9.5 || p.side == Side.BOTTOM) ? skin.at(p, x, y)
                    : jumper(p, x, y, false));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.5) < 0.26, 0.82);
        }
        Clothes.shoulders(c, (p, x, y) -> jumper(p, x, y, false));
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, (p, x, y) -> p.side == Side.BOTTOM ? 0xE8CFC6 : p.side != Side.TOP && y > 10 ? 0x4A3440
                    : SkinCanvas.cloth(ROSE, 1.4, 11).at(p, x, y));
        }
        return c;
    }

    // ---- the clothes -----------------------------------------------------------------------------------------------------

    /** Thick wool: stitches, a plait up and down it here and there, ribs at its hem and cuffs, a cream zigzag round it. */
    private static int wool(Panel p, double x, double y, int salt) {
        int i = Math.floorMod((int) Math.floor((x - p.w / 2.0) * 2) + 1, 8);
        int stitch = SkinCanvas.knit(WOOL, salt).at(p, x, y);
        if (i < 2) { // the plait: two strands that cross
            int j = Math.floorMod((int) (y * 2) + i * 2, 4);
            return shade(WOOL, j < 2 ? 1.2 : 0.96);
        }
        return i == 7 || i == 2 ? shade(stitch, 0.8) : stitch;
    }

    private static int jumper(Panel p, double x, double y, boolean over) {
        boolean lid = p.side == Side.TOP || p.side == Side.BOTTOM;
        int rib = shade(WOOL, (int) (x * 2) % 2 == 0 ? 1.06 : 0.78);
        if (p.part.arm()) {
            if (p.side == Side.BOTTOM || !lid && y > 10) {
                return SkinCanvas.CLEAR;
            }
            int band;
            // the pattern only below the elbow, and a shade darker than the body: arms one sees, not one broad box
            band = lid || y < 6 ? SkinCanvas.KEEP : zigzag(x, y - 2.5);
            return !lid && y > 9 ? rib : band != SkinCanvas.KEEP ? band : shade(wool(p, x, y, 2), 0.9);
        }
        if (p.side == Side.BOTTOM || over && !lid && y < 10.5 && (p.side == Side.FRONT || p.side == Side.BACK ? Math.abs(x - 4) > 2.6 : true)) {
            return SkinCanvas.CLEAR;
        }
        if (lid) {
            return wool(p, x, y, 1);
        }
        if (y > 10) {
            return rib;
        }
        int band = zigzag(x, y);
        return band != SkinCanvas.KEEP ? band : wool(p, x, y, 1);
    }

    /** The band knitted into it: a cream zigzag on rust, between two cream lines. */
    private static int zigzag(double x, double y) {
        int j = (int) (y * 2) - 7;
        if (j < 0 || j > 6) {
            return SkinCanvas.KEEP;
        }
        int up = Math.abs(Math.floorMod((int) (x * 2), 8) - 4); // 4 3 2 1 0 1 2 3
        return j == 0 || j == 6 ? CREAM : up == j - 1 || up == j - 0 && j > 4 ? CREAM : 0xC4552A;
    }

    /** Soft trousers with fine cords in them. */
    private static int trousers(Panel p, double x, double y) {
        if (p.part == Part.BODY && (p.side == Side.TOP || p.side == Side.BOTTOM || y < 11.5) || p.part.arm() || p.side == Side.BOTTOM
                || p.part == Part.RIGHT_LEG && p.side != Side.TOP && (y > 10.5 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        if (p.side == Side.TOP) {
            return shade(WOOL, 0.6); // seen from above, inside the jumper's hem
        }
        int cloth = SkinCanvas.cloth(ROSE, 1.3, 12).at(p, x, y);
        return p.side != Side.TOP && y > 9.5 && p.part == Part.RIGHT_LEG ? shade(ROSE, 0.7) : shade(cloth, (int) (x * 2) % 2 == 0 ? 1.06 : 0.94);
    }

    /** Dark clogs with pale soles. */
    private static int shoe(Panel p, double x, double y) {
        if (p.side == Side.TOP || p.side != Side.BOTTOM && (y < 10 || Clothes.past(p, x))) {
            return SkinCanvas.CLEAR;
        }
        return p.side == Side.BOTTOM || y > 11.5 ? 0xEED8CE : Clothes.seam(p, x) ? 0x33222C
                : SkinCanvas.leather(0x5C3E4C, 8).at(p, x, y);
    }

    // ---- the head --------------------------------------------------------------------------------------------------------

    private static Sculpt head() {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        int hair = s.hair(HAIR, 1.5, 91);
        int light = s.hair(0x743E50, 1.4, 92);
        int shine = s.hair(SHINE, 1.0, 93);
        int petal = s.plain(0xFFFFFF);
        int petalShade = s.plain(0xE4DBE6);
        int vein = s.plain(0xD2C4C0);
        int eye = s.stuff((x, y) -> (x + y) % 2 == 0 ? 0xFFCE2A : 0xF2A81C);
        int wool = s.stuff((x, y) -> shade(WOOL, (x % 4 < 2 ? 1.06 : 0.82) + (y % 4 == 0 ? -0.05 : 0)));
        s.face(FaceArt.front(skin())).lids(FaceArt.lids(FACE), 57, 105, 78);

        s.lit(true);
        s.nose(2.75, 1.5, 0.75, 0.4, s.plain(shade(SKIN, 1.14)));
        // swept from her left over the brow to her right, in three waves one before the other
        s.block(0, 8.1, -4.4, 8.4, 1.3, 0.9, hair);
        s.turned(0, 0, -15, 0, 7.8, -4.5);
        s.block(0.6, 7.7, -4.6, 7.0, 1.6, 1.0, hair).block(0.4, 8.0, -4.75, 5.6, 0.45, 1.0, shine);
        s.turned(0, 0, -46, 3.6, 6.8, -4.5);
        s.block(4.0, 6.7, -4.6, 3.0, 1.6, 1.1, light).block(4.0, 7.0, -4.75, 2.2, 0.4, 1.1, shine).straight();
        // big loose curls over her right shoulder, the light in each
        double[][] curls = {{5.0, 5.6, -3.4, 1.5, 0}, {6.0, 4.0, -2.9, 1.5, 1}, {4.9, 3.0, -3.9, 1.6, 1}, {6.2, 1.8, -3.2, 1.7, 0},
                {4.8, 0.7, -4.2, 1.7, 0}, {6.3, -0.4, -3.6, 1.6, 1}, {4.9, -1.5, -4.4, 1.6, 1}, {5.9, -2.6, -4.2, 1.4, 0}, {4.7, -3.4, -4.5, 1.2, 0}};
        for (double[] c : curls) { // each round, a light high on it
            s.puff(c[0], c[1], c[2], c[3], 1.7, -12, c[4] == 0 ? hair : light);
            s.turned(0, -12, 0, c[0], c[1], c[2]).block(c[0] + 0.25, c[1] + c[3] * 0.5, c[2] - 0.12, c[3] * 0.8, 0.4, 1.8, shine)
                    .block(c[0] + c[3] * 0.62, c[1] + c[3] * 0.12, c[2] - 0.12, 0.4, c[3] * 0.5, 1.8, shine).straight();
        }
        s.lobe(-4.4, 7.4, 3.2, -3.8, 1.2, 1.2, -0.2, hair); // short on the other side, behind her ear
        // the daisy: eight petals round a yellow button
        double x = -4.2;
        double y = 7.4;
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i;
            double z = -5.2 - i % 2 * 0.08;
            s.turned(0, 0, 45 * i, x, y, z).block(x, y + 1.6, z, 1.15, 1.8, 0.4, i % 2 == 0 ? petal : petalShade)
                    .block(x, y + 1.05, z - 0.03, 0.4, 1.1, 0.4, vein);
        }
        s.straight().block(x, y, -5.5, 1.6, 1.0, 0.7, eye).block(x, y, -5.5, 1.0, 1.6, 0.7, eye);
        s.lit(false);

        // the crown, round, and all of it combed over to one side behind
        s.box(-4.5, 4.6, -3.8, 4.6, 8.6, 4.7, hair);
        s.box(-4.0, 1.2, 0.8, 4.4, 5.0, 4.6, hair);
        s.drum(8.2, 9.4, 4.2, -4.3, 4.4, light).drum(9.3, 10.0, 3.1, -3.0, 3.4, hair);
        s.lock(-4.4, 8.0, -1.6, 1.3, 5.4, 2.6, 6, 0, 2, hair).lock(-4.5, 8.0, 1.0, 1.4, 6.4, 2.8, 8, 0, 4, light).lock(-4.3, 8.0, 3.4, 1.5, 7.6, 2.4, 6, 0, 10, hair);
        s.lock(4.6, 8.0, -1.4, 1.6, 7.0, 2.8, 0, 0, 4, light);
        double[][] back = {{-3.0, 9.0, 24}, {-1.0, 10.2, 20}, {1.0, 11.0, 14}, {3.0, 11.2, 8}};
        for (int i = 0; i < back.length; i++) {
            s.lock(back[i][0], 8.2, 4.7, 2.5, back[i][1], 1.7, 3 + i % 2 * 2, 0, back[i][2], i % 2 == 0 ? hair : light);
            s.lock(back[i][0] + 0.3, 7.9, 5.3, 0.5, 4.4, 0.8, 3 + i % 2 * 2, 0, back[i][2], shine);
        }
        for (double[] c : new double[][]{{5.4, 4.6, 0.6, 1.9}, {5.7, 2.4, 0.2, 2.1}, {5.5, 0.6, -1.4, 1.9}}) {
            s.ball(c[0], c[1], c[2], c[3] * 0.85, c[1] > 3 ? light : hair);
        }
        // the collar, rolled up to her chin
        s.drum(-1.5, 0.35, 4.5, -4.35, 4.0, wool);
        s.drum(-0.9, -0.1, 4.8, -4.65, 4.3, wool);
        return s;
    }
}
