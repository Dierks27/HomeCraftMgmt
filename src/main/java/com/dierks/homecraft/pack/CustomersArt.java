package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.DressArt.speck;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Who waits at the door for a parcel ({@code courier.BuildingService}), one for each kind of country, dressed for it: a
 * leatherworker in a turban and a long robe in the desert, a shepherdess with a great knotted headscarf in the savanna, a
 * bearded fletcher with a feather in his green hat in the taiga, somebody in a hood of fur in the snow, and on the plains a
 * farmer with red cheeks under a wide straw hat. Their clothes are on their skins; only what is on the head stands out.
 */
final class CustomersArt {

    private CustomersArt() {
    }

    static PeopleArt.Made made(String id) {
        return switch (id) {
            case "door_desert" -> desert();
            case "door_savanna" -> savanna();
            case "door_taiga" -> taiga();
            case "door_snowy" -> snowy();
            case "door_plains" -> plains();
            default -> throw new IllegalArgumentException("nobody painted " + id);
        };
    }

    private static PeopleArt.Made of(SkinCanvas skin, Sculpt head, Sculpt body, Sculpt hand) {
        return new PeopleArt.Made(skin, head, body, hand, Map.of());
    }

    // ---- what is in their hand -------------------------------------------------------------------------------------------
    // Their trade, made for the hand and not the game's own item, which hangs edge on there: it lies before the fist, its broad
    // side to whoever comes to the door, in full light, and the fingers go round it.

    /** Fingers closed round whatever goes past the palm, at most {@code r} before the hand; {@code half}: half the arm's width. */
    static void fist(Sculpt s, int rgb, double half, double r) {
        int skin = s.plain(rgb);
        int crease = s.plain(shade(rgb, 0.86));
        double z = -2.05 - r;
        s.box(-half + 0.1, 0.2, z, half - 0.1, 2.5, z + 0.5, crease);
        for (int i = 0; i < 3; i++) {
            s.box(-half, 0.25 + i * 0.78, z - 0.1, half, 0.87 + i * 0.78, z + 0.5, skin);
        }
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * half, 0.2, z, side * (half - 0.45), 2.5, -1.9, crease);
        }
    }

    /** A big iron horseshoe for luck, the one on his apron too: he has it by one of its ends, open above, so that all of it is seen. */
    private static Sculpt horseshoe() {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int iron = s.plain(0xBCC6D4);
        int light = s.plain(0xF2F6FB);
        int nail = s.plain(0x3A4152);
        fist(s, DESERT.skin(), 2, 1.1);
        double m = 3.1; // the shoe's middle; his fist is round its inner end
        double z = -2.8;
        s.lit(true);
        double[][] way = {{3.0, 4.6}, {3.5, 2.6}, {3.5, 0.4}, {2.9, -1.5}, {1.6, -2.8}, {0, -3.2}};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i + 1 < way.length; i++) {
                double[] a = way[i];
                double[] b = way[i + 1];
                double x = m + side * (a[0] + b[0]) / 2;
                double y = (a[1] + b[1]) / 2;
                double len = Math.hypot(b[0] - a[0], b[1] - a[1]) + 0.5;
                s.turned(0, 0, Math.toDegrees(Math.atan2(side * (b[0] - a[0]), a[1] - b[1])), x, y, z);
                s.block(x, y, z, 1.8, len, 0.9, iron).block(x + side * 0.65, y, z - 0.03, 0.4, len, 0.9, light);
                if (i > 0) {
                    s.block(x - side * 0.1, y, z - 0.1, 0.55, 0.9, 0.9, nail);
                }
                s.straight();
            }
            s.block(m + side * 2.95, 4.7, z - 0.02, 2.2, 0.9, 1.0, iron); // its two heels
        }
        s.lit(false);
        return s;
    }

    /** A lamb on her arm, white and woolly, that looks at you. */
    private static Sculpt lamb() {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int wool = s.curls(0xFFFAF0, 0.9, 251);
        int soft = s.curls(0xF1E7D8, 0.9, 252);
        int face = s.plain(0xF3CDB4);
        int ear = s.plain(0xE9AE9E);
        int dark = s.plain(0x2A1C1E);
        int white = s.plain(0xFFFFFF);
        int nose = s.plain(0xD9797F);
        int hoof = s.plain(0x6A4A3E);
        int skin = s.plain(SAVANNA.skin());
        double z = -3.7;
        // her arm goes round it, her hand on its belly
        s.box(-1.6, -0.9, -6.6, 1.6, 0.1, -1.8, skin);
        s.lit(true).straight();
        // its body, a cloud, its forelegs over her hand
        s.puff(0, 3.0, z, 3.3, 3.6, 0, soft);
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 2.5, 2.4, z - 0.6, 1.7, 2.6, side * -14, wool).puff(side * 2.6, 4.6, z - 0.4, 1.6, 2.4, side * -14, wool);
            s.block(side * 2.5, -0.2, z - 1.4, 1.3, 2.6, 1.2, soft).block(side * 2.5, -1.7, z - 1.4, 1.3, 0.8, 1.2, hoof);
        }
        s.puff(0, 3.2, z - 1.3, 1.5, 2.2, 0, wool);
        for (int i = 0; i < 4; i++) { // her fingers come up before it
            s.block(-1.35 + i * 0.9, 0.25 + (i == 1 || i == 2 ? 0.25 : 0), z - 2.85, 0.72, 2.2, 0.5, skin);
        }
        // its head: a soft face, ears that stand out, a cap of wool
        double f = z - 1.9;
        s.puff(0, 5.6, z - 0.6, 2.1, 3.0, 0, soft);
        s.block(0, 6.0, f, 3.4, 3.4, 1.8, face).block(0, 5.9, f - 0.02, 2.6, 4.2, 1.8, face); // no snout that throws a dark line under its eyes
        s.puff(0, 7.9, f + 0.1, 1.5, 2.2, 0, wool);
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 1.4, 7.6, f + 0.2, 1.0, 2.0, 0, wool);
            s.block(side * 1.0, 6.3, f - 0.85, 0.8, 1.0, 0.4, dark).block(side * 1.0 + 0.2, 6.6, f - 0.9, 0.35, 0.35, 0.4, white);
            s.turned(0, 0, side * 16, side * 1.8, 6.6, f).block(side * 2.7, 6.5, f + 0.2, 2.0, 1.1, 0.8, face)
                    .block(side * 2.7, 6.45, f + 0.1, 1.4, 0.5, 0.8, ear).straight();
        }
        s.block(0, 5.4, f - 0.8, 0.9, 0.55, 0.4, nose).block(0, 4.85, f - 0.78, 0.3, 0.6, 0.4, nose);
        s.straight().lit(false);
        return s;
    }

    /** His bow, upright, its whole curve and its string to be seen. */
    private static Sculpt bow() {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int wood = s.cloth(0xA8642C, 251);
        int light = s.cloth(0xD08A44, 252);
        int grip = s.cloth(0x5A3420, 253);
        int gold = s.metal(0xF2C24A);
        int string = s.plain(0xFFF9E8);
        fist(s, TAIGA.skin(), 2, 1.1);
        double z = -2.75;
        double m = 1.3;
        s.lit(true);
        for (int up = -1; up <= 1; up += 2) {
            double[][] way = {{0, 0}, {0.1, 2.6}, {0.9, 5.2}, {2.3, 7.3}, {4.2, 8.7}, {5.7, 8.8}};
            for (int i = 0; i + 1 < way.length; i++) {
                double[] a = way[i];
                double[] b = way[i + 1];
                double len = Math.hypot(b[0] - a[0], b[1] - a[1]) + 0.35;
                double w = 1.35 - i * 0.13;
                double x = (a[0] + b[0]) / 2;
                double y = m + up * (a[1] + b[1]) / 2;
                s.turned(0, 0, Math.toDegrees(Math.atan2(a[0] - b[0], up * (b[1] - a[1]))), x, y, z);
                s.block(x, y, z, w, len, 0.9, i == 0 ? grip : wood);
                if (i > 0) {
                    s.block(x, y, z - 0.05, w * 0.35, len, 0.92, light);
                }
                if (i == 1) {
                    s.block(x, y - up * 1.0, z - 0.1, w + 0.3, 0.6, 1.1, gold);
                }
            }
        }
        s.straight().block(4.5, m, z, 0.32, 17.2, 0.32, string);
        s.straight().lit(false);
        return s;
    }

    /** A lantern that hangs from a mitten and glows. */
    private static Sculpt lantern(int mitten) {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int iron = s.cloth(0x4A4F66, 251);
        int light = s.cloth(0x7C84A2, 252);
        int glass = s.bright(s.stuff((x, y) -> shade(0xFFC94A, 1 + (speck(x, y, 5) % 5 - 2) * 0.012)), 15);
        int flame = s.bright(s.plain(0xFFF6C8), 15);
        fist(s, mitten, 1.6, 1.15); // round the ring, whose two ends come out below
        double z = -2.6;
        s.lit(true);
        s.block(-1.0, -0.4, z, 0.5, 3.0, 0.5, light).block(1.0, -0.4, z, 0.5, 3.0, 0.5, light).block(0, 1.0, z, 2.4, 0.5, 0.5, light);
        s.block(0, -1.9, z, 2.4, 0.8, 2.4, iron).block(0, -2.6, z, 4.2, 0.9, 4.2, light);
        s.block(0, -5.0, z, 3.2, 4.2, 3.2, glass).block(0, -5.3, z - 0.1, 1.2, 2.2, 3.2, flame).block(0, -4.4, z - 0.12, 0.6, 1.4, 3.2, flame);
        for (int i = 0; i < 4; i++) {
            s.block(i % 2 == 0 ? -1.65 : 1.65, -5.0, z + (i < 2 ? -1.65 : 1.65), 0.6, 4.2, 0.6, iron);
        }
        s.block(0, -7.3, z, 4.2, 0.9, 4.2, light);
        s.straight().lit(false);
        return s;
    }

    /** Three carrots fresh from the bed, held by their leaves. */
    private static Sculpt carrots() {
        Sculpt s = new Sculpt(Sculpt.On.HAND);
        int carrot = s.plain(0xFF8A24);
        int ring = s.plain(0xDB6A14);
        int light = s.plain(0xFFAE55);
        int leaf = s.plain(0x4FB43A);
        int deep = s.plain(0x34862C);
        fist(s, PLAINS.skin(), 1.5, 1.0);
        double[][] three = {{-1.5, -22, 0.35}, {1.6, 20, 0.2}, {0, 0, 0}};
        s.lit(true);
        for (double[] c : three) {
            double z = -2.8 + c[2];
            s.turned(0, 0, c[1], 0, 1.2, z);
            double x = c[0] * 0.35;
            s.block(x, 0.0, z, 1.3, 1.6, 0.7, leaf);
            s.block(x, -1.4, z, 2.3, 1.7, 1.4, carrot).block(x, -3.0, z, 1.9, 1.8, 1.3, carrot).block(x, -4.6, z, 1.4, 1.7, 1.2, carrot)
                    .block(x, -5.9, z, 0.9, 1.2, 1.0, carrot).block(x, -6.8, z, 0.45, 0.9, 0.6, carrot);
            s.block(x + 0.45, -1.7, z - 0.05, 0.4, 1.7, 1.4, light).block(x - 0.5, -2.5, z - 0.05, 1.0, 0.28, 1.4, ring).block(x + 0.3, -3.9, z - 0.05, 0.9, 0.28, 1.3, ring);
        }
        for (int i = -2; i <= 2; i++) { // their leaves stand up out of her fist, each a feather
            double z = -2.75 - Math.abs(i) * 0.06;
            s.turned(0, 0, i * -20, 0, 1.6, z);
            double top = 5.6 - Math.abs(i) * 0.6;
            s.box(-0.35, 1.8, z - 0.25, 0.35, top, z + 0.25, i % 2 == 0 ? leaf : deep);
            s.box(-0.95, top - 2.3, z - 0.2, 0.95, top - 1.5, z + 0.2, i % 2 == 0 ? leaf : deep).box(-0.8, top - 1.0, z - 0.2, 0.8, top - 0.3, z + 0.2, i % 2 == 0 ? leaf : deep);
        }
        s.straight().lit(false);
        return s;
    }

    /**
     * Cloth that hangs in folds all round, from {@code top} to {@code hem} (pixels over the ground): half as wide as
     * {@code hx} and {@code hz} at the top, {@code out} more at the hem. They stand still at a door, so a robe or a skirt may
     * ride on the body; every other fold stands proud, and the stuff may change on the way down ({@code rows}, from the top).
     */
    private static void gown(Sculpt s, double top, double hem, double hx, double hz, double out, int n, int... rows) {
        double lean = Math.toDegrees(Math.atan2(out, top - hem));
        double len = Math.hypot(out, top - hem);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double to = Math.toDegrees(Math.atan2(Math.sin(a) / hx, Math.cos(a) / hz));
            double x = Math.sin(a) * hx;
            double z = -Math.cos(a) * hz;
            double proud = i % 2 == 0 ? 0.35 : 0;
            double wide = 2 * Math.tan(Math.PI / n) * Math.max(Math.hypot(hx * Math.cos(a), hz * Math.sin(a)), 1.5);
            for (int k = 0; k < rows.length; k++) {
                double y1 = top - len * k / rows.length;
                double y0 = top - len * (k + 1) / rows.length;
                double w = wide * (1 + out / Math.max(hx, hz) * (k + 1) / rows.length) + 0.25;
                s.turned(lean, -to, 0, x, top, z);
                s.box(x - w / 2, y0, z - 0.3 - proud, x + w / 2, y1, z + 0.4 - proud, rows[k]);
            }
        }
        s.straight();
    }

    private static Sculpt head(SkinCanvas skin, Face f, int... ticks) {
        return new Sculpt(Sculpt.On.HEAD).face(FaceArt.front(skin)).lids(FaceArt.lids(f), ticks);
    }

    /** The body's stuffs: a coat to the hips, sleeves down to {@code wrist}, trousers or a skirt, boots from {@code boot} down. */
    private static SkinCanvas dressed(Face f, boolean slim, int hair, RoundInk coat, RoundInk sleeve, double wrist, RoundInk legs,
                                      double boot, int leather) {
        SkinCanvas c = new SkinCanvas(slim);
        FaceArt.paint(c, f);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> s != Side.TOP && (y > 5.5 || s != Side.BACK && y > 3 && (s == Side.RIGHT ? x > 4 : x < 4)) ? SkinCanvas.KEEP
                    : SkinCanvas.hair(hair, 5).at(p, x, y));
        }
        c.cover(Part.BODY, false, coat);
        RoundInk bare = SkinCanvas.skin(f.skin());
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.cover(arm, false, (p, x, y) -> p.side == Side.BOTTOM || p.side != Side.TOP && y > wrist ? bare.at(p, x, y)
                    : sleeve.at(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.84);
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, legs);
            c.round(leg, false, boot, 12, SkinCanvas.leather(leather, 4));
            c.panel(leg, Side.BOTTOM).fill(shade(leather, 0.6));
        }
        return c;
    }

    /** What hangs down over both legs, a robe's or an apron's lower half, in the outer layer. */
    private static void skirt(SkinCanvas c, double to, RoundInk ink) {
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.round(leg, true, 0, to, ink);
        }
    }

    private static void nose(Sculpt s, Face f, double w, double h, double d) {
        int stuff = s.plain(FaceArt.mix(shade(f.skin(), 1.04), 0xF08A70, 0.12));
        s.nose(2.75, w, h, d, stuff);
    }

    private static void ears(Sculpt s, Face f) {
        int stuff = s.plain(FaceArt.mix(f.skin(), 0xF08A70, 0.12));
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.35, 3.6, -0.3, 0.8, 2.1, 1.3, stuff).block(side * 4.45, 4.1, -0.2, 0.8, 1.1, 1.7, stuff);
        }
    }

    // ---- the desert ------------------------------------------------------------------------------------------------------

    private static final Face DESERT = new Face(0xC98A55, 0x5A3418, 0x1E1512, FaceArt.bareLips(0xC98A55), 0.9, false, false, 1, 1,
            Mouth.LAUGH);

    private static PeopleArt.Made desert() {
        int sand = 0xFFEFC8;
        int teal = 0x22B0AC;
        int hide = 0xC46A34;
        RoundInk robe = SkinCanvas.cloth(sand, 1.6, 3);
        SkinCanvas c = dressed(DESERT, false, 0x1E1512, robe, SkinCanvas.cloth(sand, 1.1, 8), 9, robe, 10, 0x8A5A34);
        // an open collar with a teal border, a leather apron with stitches, a broad sash
        c.panel(Part.BODY, Side.FRONT).fill((x, y) -> Math.abs(x - 4) < 1.6 - y * 0.7, DESERT.skin())
                .fill((x, y) -> Math.abs(x - 4) >= 1.6 - y * 0.7 && Math.abs(x - 4) < 2.2 - y * 0.7 && y < 3, teal);
        RoundInk apron = SkinCanvas.leather(hide, 6);
        Panel f = c.over(Part.BODY, Side.FRONT);
        f.ink((x, y) -> x > 1 && x < 7 && y > 4 ? x < 1.5 || x > 6.5 || y < 4.5 ? (int) (x * 2 + y * 2) % 2 == 0 ? 0xF2DCA8 : shade(hide, 0.8)
                : apron.at(f, x, y) : SkinCanvas.KEEP);
        c.round(Part.BODY, true, 7.5, 9.5, (p, x, y) -> y < 8 || y > 9 ? shade(teal, 0.75) : (int) (x * 2) % 4 == 0 ? 0xF2C24A : teal);
        skirt(c, 9, (p, x, y) -> p.side == Side.FRONT && y < 5 ? apron.at(p, x, y) : y > 8 ? y > 8.5 ? teal : 0xF2C24A : robe.at(p, x, y));
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.round(arm, true, 7, 9, (p, x, y) -> y > 8 ? teal : y > 7.5 ? 0xF2C24A : robe.at(p, x, y));
        }
        Sculpt s = head(c, DESERT, 57, 91, 66);
        int wrap = s.cloth(sand, 201);
        int fold = s.cloth(shade(sand, 0.86), 202);
        int blue = s.cloth(teal, 203);
        int hair = s.hair(0x2A1D18, 1.2, 204);
        int light = s.hair(0x40302A, 1.2, 205);
        int gold = s.metal(0xF2C24A);
        nose(s, DESERT, 1.5, 1.5, 1.0);
        ears(s, DESERT);
        // the beard: short, round, to a point
        s.lit(true);
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 3.9, 2.4, -3.9, 0.7, 1.0, side * -12, hair).puff(side * 3.6, 1.0, -4.0, 0.95, 1.1, side * -10, light)
                    .puff(side * 2.3, -0.1, -4.3, 1.1, 1.2, side * -5, hair);
            s.turned(0, 0, side * -13, side * 0.3, 2.2, -4.3).block(side * 1.25, 2.2, -4.3, 2.0, 0.55, 0.6, hair).straight();
        }
        s.puff(0, -0.6, -4.5, 1.3, 1.3, 0, light).puff(0, -1.6, -4.5, 0.8, 1.2, 0, hair);
        s.lit(false);
        s.box(-4.25, -0.2, -3.8, 4.25, 3.0, -1.4, hair);
        for (int i = -3; i <= 3; i++) { // short dark curls at his nape, under the wrap
            s.lock(i * 1.3, 7.2, 4.4, 1.7, 5.4 - Math.abs(i) * 0.25, 1.2, -3, 0, i * 2, i % 2 == 0 ? hair : light);
        }
        // the turban: bands wound over one another, crossed in front, a brooch, an end over the shoulder behind
        s.drum(6.6, 10.4, 4.9, -4.7, 5.0, fold);
        s.drum(10.2, 11.4, 3.6, -3.4, 3.7, wrap);
        for (int k = 0; k < 3; k++) {
            for (int i = 0; i < 12; i++) {
                double[] p = Crowns.at(s, Math.PI / 6 * (i + k * 0.5), 0.15, 5.15 - k * 0.45, 5.15 - k * 0.45);
                double at = 7.4 + k * 1.35;
                s.turned(0, -Math.toDegrees(Math.PI / 6 * (i + k * 0.5)), 0, p[0], at, p[1]);
                s.block(p[0], at, p[1] + 0.3, 2.9 - k * 0.2, 1.5, 1.2, (i + k) % 4 == 0 ? blue : (i + k) % 2 == 0 ? wrap : fold).straight().lit(false);
            }
        }
        s.lit(true).block(0, 7.4, -4.1, 8.3, 1.5, 0.3, wrap); // no skin beside it
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -30, 0, 9.4, -5.1).block(side * 1.7, 9.3, -5.0, 3.6, 1.3, 1.0, side > 0 ? wrap : blue).straight();
        }
        s.block(0, 9.6, -5.6, 1.5, 1.5, 0.6, gold).block(0, 9.6, -5.8, 0.8, 0.8, 0.6, s.plain(0x3FC0E0)).lit(false);
        s.ribbon(-2.6, 2.4, 0.5, wrap, 8.4, 5.0, 4.0, 5.6, -0.5, 5.3).ribbon(-2.6, 2.4, 0.52, blue, -0.5, 5.3, -1.6, 5.3);
        // what hangs on him: the robe's wide skirt over his boots, a red sash with its two ends, the leather apron on top,
        // a horseshoe on it, as the one in his hand
        Sculpt b = new Sculpt(Sculpt.On.BODY);
        int linen = b.cloth(sand, 206);
        int hem = b.cloth(teal, 207);
        int coral = b.cloth(0xE8553F, 208);
        int deep = b.cloth(0xB83C2C, 209);
        int leather = b.cloth(hide, 210);
        int dark = b.plain(shade(hide, 0.6));
        int stitch = b.plain(0xFFE7B0);
        int shoe = b.metal(0xD5DCE6);
        gown(b, 13, 2.6, 4.4, 2.6, 1.5, 14, linen, linen, linen, linen, linen, hem);
        b.drum(12.2, 14.6, 4.6, -3.3, 2.75, coral).drum(13.0, 13.6, 4.7, -3.4, 2.85, deep);
        // the apron, one piece from his chest to his knees and close to him, the sash tied over it
        b.box(-3.0, 13.5, -2.55, 3.0, 19.6, -2.0, leather).box(-3.0, 19.1, -2.6, 3.0, 19.6, -2.0, dark);
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 1.9, 19.4, -2.45, side * 2.7, 24.05, -2.0, dark);
            for (int i = 0; i < 4; i++) {
                b.block(side * 2.6, 15.5 + i * 1.1, -2.52, 0.35, 0.6, 0.12, stitch);
            }
        }
        b.turned(8.5, 0, 0, 0, 13, -2.6);
        b.box(-3.0, 4.6, -3.65, 3.0, 13.4, -3.0, leather).box(-3.05, 4.4, -3.7, 3.05, 5.0, -3.0, dark);
        for (int i = 0; i < 6; i++) {
            b.block(-2.6, 5.8 + i * 1.1, -3.66, 0.35, 0.6, 0.12, stitch).block(2.6, 5.8 + i * 1.1, -3.66, 0.35, 0.6, 0.12, stitch);
        }
        horseshoe(b, 8.5, -3.8, shoe, dark);
        b.straight();
        for (int i = 0; i < 2; i++) { // the sash's ends, at his left hip
            b.turned(8, 0, -4 - i * 10, -3.6, 12.8, -3.2).box(-4.4, 6.6 + i * 1.2, -3.7 - i * 0.2, -2.9, 12.8, -3.3 - i * 0.2, i == 0 ? deep : coral).straight();
        }
        b.block(-3.6, 13.2, -3.4, 1.9, 1.9, 1.0, coral);
        return of(c, s, b, horseshoe());
    }

    /** An iron shoe, open below. */
    private static void horseshoe(Sculpt b, double y, double z, int iron, int nail) {
        for (int side = -1; side <= 1; side += 2) {
            b.block(side * 1.25, y - 0.3, z, 0.7, 2.0, 0.4, iron).block(side * 0.95, y + 0.9, z, 0.8, 0.8, 0.41, iron).block(side * 0.95, y - 1.4, z, 0.7, 0.6, 0.41, iron);
            b.block(side * 1.25, y - 0.1, z - 0.08, 0.25, 0.4, 0.4, nail).block(side * 0.95, y + 0.8, z - 0.08, 0.25, 0.3, 0.4, nail);
        }
        b.block(0, y + 1.25, z, 1.6, 0.7, 0.42, iron);
    }

    // ---- the savanna -----------------------------------------------------------------------------------------------------

    private static final Face SAVANNA = new Face(0x6B4430, 0x7A4420, 0x1C120E, 0xC04C50, 0.6, true, false, 2, 1, Mouth.GRIN);

    /** Cloth printed with diamonds and stripes. */
    private static int print(double x, double y, int ground) {
        int band = (int) Math.floor(y / 3);
        double u = Math.abs(((x + (band % 2) * 1) % 2 + 2) % 2 - 1);
        double v = Math.abs((y % 3) - 1.5);
        return y % 3 < 0.5 ? 0x2A6E8C : u + v < 0.6 ? 0xFFF1C8 : u + v < 1.1 ? 0xD8402E : ground;
    }

    private static PeopleArt.Made savanna() {
        int ochre = 0xF2A32C;
        RoundInk cloth = SkinCanvas.cloth(ochre, 1.4, 3);
        RoundInk printed = (p, x, y) -> { // the print in borders: at the shoulders, over the knees and at the hem
            boolean leg = p.part == Part.RIGHT_LEG || p.part == Part.LEFT_LEG;
            boolean border = p.side.ordinal() < 4 && (leg ? y > 2 && y < 3.5 || y > 6.5 : p.part.arm() || y > 4.5 && y < 6.5);
            int c = border ? print(x + (p.side == Side.LEFT ? 1 : 0), leg && y < 4 ? y - 2 : leg ? y - 6.5 : p.part.arm() ? y : y - 4.5, ochre) : ochre;
            return c == ochre ? cloth.at(p, x, y) : c;
        };
        RoundInk bare = SkinCanvas.skin(SAVANNA.skin());
        SkinCanvas c = dressed(SAVANNA, true, 0x1C120E, printed, (p, x, y) -> y > 3 && p.side != Side.TOP ? bare.at(p, x, y) : printed.at(p, x, y),
                3, printed, 11, 0x7A4A2A);
        // a collar of beads in rings, bangles, a girdle
        Panel neck = c.panel(Part.BODY, Side.FRONT);
        neck.fill((x, y) -> Math.hypot(x - 4, y + 0.6) < 1.7, SAVANNA.skin());
        int[] beads = {0xE23B34, 0xFFF1C8, 0x2FA6C8, 0xF7D13C};
        Panel f = c.over(Part.BODY, Side.FRONT);
        f.ink((x, y) -> {
            double r = Math.hypot(x - 4, (y + 0.6) * 1.05);
            return r > 1.7 && r < 3.7 ? (int) (x * 2 + y * 2) % 3 == 0 ? shade(beads[(int) ((r - 1.7) * 2)], 0.82) : beads[(int) ((r - 1.7) * 2)]
                    : SkinCanvas.KEEP;
        });
        c.round(Part.BODY, true, 8, 9.5, (p, x, y) -> y < 8.5 || y > 9 ? 0x2A6E8C : 0xF7D13C);
        skirt(c, 11, printed);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.round(arm, true, 8, 10, (p, x, y) -> beads[(int) ((y - 8) * 2) % 4]);
        }
        Sculpt s = head(c, SAVANNA, 72, 49, 88);
        Sculpt.Dots pattern = (x, y) -> shade(print(x / 2.0, y / 2.0, ochre), 1 + (speck(x, y, 5) % 5 - 2) * 0.012);
        int scarf = s.stuff(pattern);
        int plain = s.cloth(ochre, 212);
        int blue = s.cloth(0x2A7E9C, 213);
        int red = s.cloth(0xD8402E, 214);
        int gold = s.metal(0xF7D13C);
        nose(s, SAVANNA, 1.4, 0.8, 0.6);
        // the headscarf: a band over the brow, a high soft fold, and a great knot like two leaves
        s.drum(6.8, 9.2, 4.9, -4.6, 4.9, scarf);
        s.drum(4.4, 7.2, 4.6, -2.0, 4.7, plain);
        s.box(-4.4, 1.6, 1.4, 4.4, 5.0, 4.9, plain).box(-4.45, 1.2, 1.3, 4.45, 1.9, 5.0, blue); // it covers her nape
        s.box(-4.3, 4.8, -0.5, 4.3, 7.2, 4.6, plain); // and the corners of her head
        s.box(-4.1, 6.45, -3.85, 4.1, 7.55, 4.1, blue).box(-4.08, 7.5, -3.85, 4.08, 8.1, 4.08, plain);
        s.lit(true).block(0, 7.0, -4.1, 8.3, 1.1, 0.3, blue).block(0, 7.85, -4.1, 8.3, 0.7, 0.3, plain).lit(false); // no skin beside the band
        for (int i = 0; i < 12; i++) {
            double[] p = Crowns.at(s, Math.PI / 6 * i, 0.1, 5.0, 5.0);
            s.block(p[0], 7.0, p[1] + 0.2, 2.8, 1.1, 0.8, blue).block(p[0], 8.4, p[1] + 0.3, 2.75, 1.8, 0.8, plain).straight().lit(false);
        }
        s.drum(9.0, 11.6, 4.5, -3.4, 5.4, plain);
        s.drum(11.4, 13.2, 3.6, -2.4, 5.0, plain);
        s.lit(true);
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -34, 0, 9.6, -4.4);
            s.block(side * 1.5, 11.4, -4.4, 2.6, 4.6, 1.2, scarf).block(side * 1.4, 13.9, -4.4, 1.7, 1.4, 1.1, blue);
            s.turned(0, 0, side * -66, 0, 9.4, -4.5).block(side * 1.2, 11.2, -4.7, 1.9, 3.6, 1.0, red).straight();
        }
        s.puff(0, 9.7, -4.9, 1.35, 1.6, 0, red).lit(false);
        for (int side = -1; side <= 1; side += 2) { // earrings, discs of beads
            s.block(side * 4.6, 2.4, -1.4, 0.5, 0.8, 0.4, gold).block(side * 4.7, 1.3, -1.4, 0.4, 1.7, 1.7, gold)
                    .block(side * 4.75, 1.3, -1.4, 0.45, 0.8, 0.8, red);
        }
        // a wide skirt to her ankles, a border of the print at the knee and at the hem, a girdle of beads
        Sculpt b = new Sculpt(Sculpt.On.BODY);
        int cloth2 = b.cloth(ochre, 215);
        int fold = b.cloth(shade(ochre, 0.9), 216);
        int print = b.stuff(pattern);
        int sea = b.cloth(0x2A7E9C, 217);
        int coral = b.cloth(0xD8402E, 218);
        int cream = b.cloth(0xFFF1C8, 219);
        gown(b, 13.2, 1.6, 4.0, 2.5, 3.2, 14, coral, cloth2, fold, print, cloth2, fold, sea, print, cream);
        b.drum(12.8, 14.6, 4.35, -2.6, 2.6, sea).drum(13.3, 14.1, 4.45, -2.7, 2.7, b.metal(0xF7D13C));
        return of(c, s, b, lamb());
    }

    // ---- the taiga -------------------------------------------------------------------------------------------------------

    private static final Face TAIGA = new Face(0xF6C4A2, 0x5E8A48, 0x7A3E1C, FaceArt.bareLips(0xF6C4A2), 1.4, false, false, 0, 1,
            Mouth.LAUGH);

    private static PeopleArt.Made taiga() {
        int moss = 0x4F7A3A;
        int bark = 0x6B4528;
        RoundInk linen = SkinCanvas.cloth(0xEBDDBE, 1.2, 8);
        SkinCanvas c = dressed(TAIGA, false, 0x8A4720, SkinCanvas.cloth(moss, 1.4, 3), linen, 9.5, SkinCanvas.cloth(0x7A5A3A, 1, 6), 7, 0x5A3A22);
        // a jerkin laced over a linen shirt, a belt, a strap for the quiver across it
        Panel f = c.panel(Part.BODY, Side.FRONT);
        f.ink((x, y) -> Math.abs(x - 4) < 1 && y < 8 ? (int) (y * 2) % 3 == 0 ? bark : linen.at(f, x, y) : SkinCanvas.KEEP);
        c.round(Part.BODY, true, 8.5, 10, (p, x, y) -> p.side == Side.FRONT && Math.abs(x - 4) < 1 ? 0xD8B04A : y < 9 ? shade(bark, 1.2) : bark);
        c.over(Part.BODY, Side.FRONT).ink((x, y) -> Math.abs(x - (y * 0.85 + 0.3)) < 0.8 && y < 8.5 ? shade(bark, Math.abs(x - (y * 0.85 + 0.3)) < 0.3 ? 1.3 : 1) : SkinCanvas.KEEP);
        c.over(Part.BODY, Side.BACK).ink((x, y) -> Math.abs(8 - x - (y * 0.85 + 0.3)) < 0.8 && y < 8.5 ? bark : SkinCanvas.KEEP);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) { // short sleeves over the shirt's, leather at the wrists
            c.round(arm, true, 0, 3.5, (p, x, y) -> y > 3 ? shade(moss, 0.75) : SkinCanvas.cloth(moss, 1, 9).at(p, x, y));
            c.over(arm, Side.TOP).fill(moss);
            c.round(arm, true, 7.5, 10, (p, x, y) -> (int) (y * 2) % 2 == 0 ? shade(bark, 1.25) : bark);
        }
        skirt(c, 2.5, (p, x, y) -> y > 2 ? shade(moss, 0.75) : SkinCanvas.cloth(moss, 1, 9).at(p, x, y));
        Sculpt s = head(c, TAIGA, 85, 60, 73);
        int hair = s.hair(0x8E4A22, 1.3, 221);
        int light = s.hair(0xB0662F, 1.2, 222);
        int shine = s.hair(0xD08C4A, 0.9, 223);
        int felt = s.cloth(0x3F6E35, 224);
        int dark = s.cloth(0x2C4F27, 225);
        int band = s.cloth(0xB8862F, 226);
        int red = s.plain(0xD23B30);
        int white = s.plain(0xF6F2E8);
        nose(s, TAIGA, 1.7, 1.4, 1.1);
        ears(s, TAIGA);
        s.drum(4.6, 8.0, 4.6, -3.6, 4.7, hair);
        for (int i = -3; i <= 3; i++) {
            s.lock(i * 1.3, 7.8, 4.5, 1.7, 6.0 - Math.abs(i) * 0.2, 1.1, -2, 0, i * 2, i % 2 == 0 ? hair : light);
        }
        // a great brown beard, a cloud of locks in three rows, and a moustache
        s.lit(true);
        double[][] beard = {{4.1, 4.3, -3.7, 0.9, 0}, {4.4, 2.8, -3.9, 1.2, 1}, {4.2, 1.1, -4.1, 1.35, 0}, {3.2, -0.5, -4.6, 1.4, 1},
                {1.9, -1.7, -5.0, 1.4, 0}, {1.9, -0.3, -4.7, 1.2, 1}, {0.7, -2.9, -5.1, 1.1, 1}, {0.5, -1.0, -4.8, 1.2, 0}};
        for (double[] b : beard) {
            for (int side = -1; side <= 1; side += 2) {
                s.puff(side * b[0], b[1] + (side > 0 ? 0.15 : 0), b[2], b[3], 1.4, side * -b[0] * 4, b[4] > 0 ? light : hair);
                s.block(side * b[0], b[1] + 0.1, b[2] - 0.72, 0.4, b[3] * 1.2, 0.3, shine);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -12, side * 0.2, 2.2, -4.8).block(side * 1.4, 2.15, -4.7, 2.5, 0.8, 0.8, hair).block(side * 1.5, 2.3, -4.8, 1.8, 0.3, 0.8, shine).straight();
            DancersArt.arch(s, side, 6.15, 0.7, hair); // bushy brows, merry ones
        }
        s.lit(false);
        s.box(-4.2, -0.8, -4.0, 4.2, 3.4, -1.0, hair);
        // the hat: its brim up behind and down to a peak before, a long feather
        s.turned(-6, 0, 3, 0, 8, 0);
        s.drum(7.5, 8.4, 5.3, -6.2, 5.6, felt);
        s.box(-4.5, 7.52, -4.6, 4.5, 8.5, 4.5, felt); // round is less than his square head: none of it looks out
        s.box(-4.2, 8.3, -4.3, 4.2, 9.35, 4.2, band);
        s.box(-3.0, 7.55, -7.2, 3.0, 8.3, -6.0, felt);
        s.box(-4.4, 8.2, 4.4, 4.4, 10.0, 5.6, dark);
        s.drum(8.2, 9.4, 4.4, -4.3, 4.6, band);
        s.drum(9.2, 11.2, 4.1, -4.0, 4.3, felt).drum(11.0, 12.4, 3.1, -3.4, 3.2, felt).box(-0.6, 12.2, -2.8, 0.6, 12.9, 2.8, dark);
        s.straight();
        // the feather: its quill in the band before his left ear, its broad side to whoever looks at him, bent back at the tip
        s.lit(true);
        double[][] vane = {{0.3, 0.8}, {1.3, 1.7}, {2.3, 2.3}, {3.3, 2.5}, {4.3, 2.2}, {5.3, 1.7}, {6.2, 1.0}};
        for (int i = 0; i < vane.length; i++) {
            s.turned(0, 0, 24 + i * 5, -2.9, 9.0, -4.7);
            s.block(-2.9, 9.3 + vane[i][0], -4.75, vane[i][1], 1.25, 0.4, i > 4 ? white : red);
            s.block(-2.9, 9.3 + vane[i][0], -4.85, 0.35, 1.25, 0.4, i > 4 ? red : white);
        }
        s.turned(0, 0, 24, -2.9, 9.0, -4.7).block(-2.9, 8.9, -4.7, 0.5, 1.4, 0.4, white).straight().lit(false);
        // his jerkin's skirt with its belt, and a quiver full of arrows on his back
        Sculpt b = new Sculpt(Sculpt.On.BODY);
        int green = b.cloth(moss, 227);
        int edge = b.cloth(0xB8862F, 228);
        int hide = b.cloth(0x8A5A30, 229);
        int rim = b.cloth(0xC08A4A, 230);
        int wood = b.plain(0xE2C48E);
        int[] flights = {b.plain(0xE8463A), b.plain(0xFFFFFF), b.plain(0xF7C02E)};
        gown(b, 13.2, 7.4, 4.5, 2.6, 1.3, 14, green, green, green, edge);
        b.drum(12.6, 14.3, 4.65, -2.8, 2.8, hide).block(0, 13.45, -2.95, 2.0, 1.9, 0.4, b.metal(0xF2C24A));
        b.turned(0, 0, 18, 0, 18, 4);
        b.drum(12.5, 22, 1.9, 2.3, 5.9, hide).drum(21.4, 22.6, 2.1, 2.1, 6.1, rim).drum(12.2, 13.3, 2.0, 2.2, 6.0, rim);
        for (int i = 0; i < 5; i++) {
            double x = -1.1 + i % 3 * 1.1;
            double z = 3.4 + i / 3 * 1.5;
            double up = 25.2 + i * 3 % 4 * 0.4;
            b.block(x, 23.6, z, 0.35, 4.0, 0.35, wood).block(x, up, z, 1.1, 2.0, 0.3, flights[i % 3]).block(x, up, z, 0.3, 2.0, 1.1, flights[i % 3]);
        }
        b.straight();
        return of(c, s, b, bow());
    }

    // ---- the snow --------------------------------------------------------------------------------------------------------

    private static final Face SNOWY = new Face(0xD39A6C, 0x3A2418, 0x1A1418, 0xC45A54, 1.5, true, false, 2, 0, Mouth.SMILE);

    private static PeopleArt.Made snowy() {
        int blue = 0x3F7FC0;
        int fur = 0xFBF6EE;
        RoundInk parka = SkinCanvas.cloth(blue, 1.3, 3);
        RoundInk white = SkinCanvas.fur(fur, 7);
        SkinCanvas c = dressed(SNOWY, true, 0x1A1418, parka, SkinCanvas.cloth(blue, 1, 8), 9, SkinCanvas.cloth(0x55405E, 1, 6), 5.5, 0xB98A58);
        int[] trim = {0xD6402F, 0xFFE9B0, 0x1F4E86};
        RoundInk border = (p, x, y) -> (int) (x + y) % 2 == 0 ? trim[0] : (int) (x * 2) % 3 == 0 ? trim[2] : trim[1];
        c.panel(Part.BODY, Side.FRONT).box(3.6, 0, 4.4, 12, shade(blue, 0.7));
        Panel f = c.over(Part.BODY, Side.FRONT);
        for (int i = 0; i < 3; i++) { // toggles
            f.box(3, 2.5 + i * 2, 5, 3.2 + i * 2, 0xEBD9B0).box(3, 3.0 + i * 2, 5, 3.2 + i * 2, 0x9A7446);
        }
        c.round(Part.BODY, true, 9.5, 12, (p, x, y) -> y > 10.5 ? white.at(p, x, y) : border.at(p, x, y));
        skirt(c, 1.5, white);
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) { // fur cuffs and red mittens
            c.round(arm, false, 9, 12, SkinCanvas.knit(0xD6402F, 4));
            c.panel(arm, Side.BOTTOM).fill(shade(0xD6402F, 0.8));
            c.round(arm, true, 7, 9, (p, x, y) -> y < 7.5 ? border.at(p, x, y) : white.at(p, x, y));
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.round(leg, true, 5, 6.5, white);
            c.round(leg, true, 8, 8.5, (p, x, y) -> trim[0]).round(leg, true, 8.5, 9, (p, x, y) -> trim[1]);
        }
        Sculpt s = head(c, SNOWY, 63, 97, 54);
        int cloth = s.cloth(blue, 231);
        int deep = s.cloth(shade(blue, 0.8), 232);
        int tuft = s.fur(fur, 233);
        int cream = s.fur(0xE6D8C4, 234);
        int hair = s.hair(0x241E28, 1.3, 235);
        int light = s.hair(0x3C3444, 1.3, 236);
        int red = s.cloth(0xD6402F, 237);
        nose(s, SNOWY, 1.2, 0.8, 0.5);
        // the hood, round over the head, a ring of fur about the face, a red tassel at its tip
        s.drum(-0.3, 8.6, 4.9, -3.4, 5.2, cloth);
        s.drum(8.4, 9.7, 4.0, -3.2, 4.4, cloth).drum(9.6, 10.4, 2.6, -2.2, 3.4, deep);
        s.box(-3.6, 1.0, 5.0, 3.6, 7.6, 5.8, deep).box(-4.75, -0.2, -3.2, 4.75, 8.5, 4.6, cloth);
        s.lit(true);
        for (int side = -1; side <= 1; side += 2) { // hair in two smooth wings under it
            s.turned(0, 0, side * -26, 0, 8, -4.3).block(side * 1.7, 7.7, -4.35, 3.6, 1.3, 0.7, side > 0 ? hair : light).straight();
            s.lobe(side * 3.75, 6.6, 1.8, -4.2, 0.9, 0.6, 0, side > 0 ? light : hair);
        }
        for (int i = 0; i < 20; i++) {
            double a = Math.PI * 2 * i / 20;
            double x = Math.sin(a) * 5.1;
            double y = 4.0 + Math.cos(a) * 5.2;
            s.puff(x, y, -4.0 - (i % 2) * 0.25, 1.25, 2.0, x * -3, i % 2 == 0 ? tuft : cream);
        }
        s.lit(false);
        s.ribbon(0, 0.6, 0.6, red, 10.4, 1.6, 9.6, 4.6, 7.2, 6.0).ball(0, 6.6, 6.2, 1.0, red);
        // the parka stands out over her knees with a thick roll of fur at its hem, more of it round her cuffs' height and boots
        Sculpt b = new Sculpt(Sculpt.On.BODY);
        int coat = b.cloth(blue, 238);
        int under = b.cloth(shade(blue, 0.84), 239);
        int gay = b.stuff((x, y) -> y % 4 == 0 ? 0xFFE9B0 : (x / 2 + y / 2) % 2 == 0 ? 0xD6402F : 0xFFE9B0);
        int f1 = b.fur(fur, 240);
        int f2 = b.fur(0xF0E6D8, 241);
        gown(b, 14, 8.2, 4.3, 2.7, 1.9, 12, coat, coat, gay, under);
        b.ruffle(7.4, 6.5, -4.9, 4.9, 16, 2.2, 1.2, 52, 52, 0, f1, f2);
        for (int side = -1; side <= 1; side += 2) {
            // fur round the tops of her boots, a roll each
            b.block(side * 2.06, 5.6, 0, 4.1, 1.5, 5.2, f1).block(side * 2.06, 5.6, 0, 4.12, 1.0, 5.6, f2);
        }
        return of(c, s, b, lantern(0xD6402F));
    }

    // ---- the plains ------------------------------------------------------------------------------------------------------

    private static final Face PLAINS = new Face(0xEDB58C, 0x4E8FC0, 0x8A4A28, 0xC85A56, 1.25, true, false, 2, 1, Mouth.LAUGH);

    private static PeopleArt.Made plains() {
        int leaf = 0x7FA552;
        int apronCloth = 0xF7EFDC;
        RoundInk check = (p, x, y) -> {
            boolean u = Math.floorMod((int) x, 2) == 0;
            boolean v = Math.floorMod((int) y, 2) == 0;
            return shade(u && v ? 0xD8574A : u || v ? 0xEFA498 : 0xFBEFE6, 1 - 0.05 * y / 12 - (p.side == Side.BOTTOM ? 0.15 : 0));
        };
        SkinCanvas c = dressed(PLAINS, true, 0x9A5230, check, check, 5, SkinCanvas.cloth(leaf, 1.6, 6), 8.5, 0x7A4F2C);
        RoundInk apron = SkinCanvas.cloth(apronCloth, 1.2, 9);
        Panel f = c.over(Part.BODY, Side.FRONT);
        f.ink((x, y) -> x > 1.5 && x < 6.5 && y > 3 ? apron.at(f, x, y) : (Math.abs(x - 2) < 0.5 || Math.abs(x - 6) < 0.5) && y <= 3 ? apronCloth : SkinCanvas.KEEP);
        Panel back = c.over(Part.BODY, Side.BACK);
        back.ink((x, y) -> y < 8 && (Math.abs(x - (1.5 + y * 0.3)) < 0.5 || Math.abs(x - (6.5 - y * 0.3)) < 0.5) ? apronCloth : SkinCanvas.KEEP);
        c.round(Part.BODY, true, 8, 9.5, (p, x, y) -> y < 8.5 ? shade(apronCloth, 0.86) : apronCloth);
        skirt(c, 8, (p, x, y) -> {
            RoundInk green = SkinCanvas.cloth(leaf, 1.6, 6);
            boolean front = p.side == Side.FRONT;
            if (front && y < 5.5 && (p.part == Part.RIGHT_LEG ? x > 0.5 : x < 3.5)) { // the apron's skirt, a pocket with a carrot in it
                return p.part == Part.LEFT_LEG && x < 2.5 && x > 0.5 && y > 1.5 && y < 4 ? y < 2 ? 0x5FA83A : y < 2.5 ? 0xF08A2A : shade(apronCloth, 0.82)
                        : y > 5 ? 0xD8574A : apron.at(p, x, y);
            }
            return y > 7.5 ? shade(leaf, 0.7) : green.at(p, x, y);
        });
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            c.round(arm, true, 4, 5.5, (p, x, y) -> check.at(p, x, y + 0.5)); // rolled up
        }
        // the neckerchief
        c.round(Part.BODY, true, 0, 1.5, (p, x, y) -> 0x3E86C2);
        f.fill((x, y) -> y >= 1.5 && Math.abs(x - 4) < 1.6 - (y - 1.5) * 0.9, 0x3E86C2);
        Sculpt s = head(c, PLAINS, 68, 80, 51);
        int hair = s.curls(0x9A5230, 1.2, 241);
        int light = s.curls(0xBE7040, 1.2, 242);
        int straw = s.stuff((x, y) -> shade(0xF0CF7C, (x + y) % 4 < 2 ? 1.03 : (x - y & 3) == 0 ? 0.84 : 0.93));
        int edge = s.stuff((x, y) -> shade(0xD9B25E, x % 3 == 0 ? 0.84 : 1));
        int band = s.cloth(0xD8574A, 243);
        int white = s.plain(0xFFFDF6);
        int yolk = s.plain(0xF7C02E);
        nose(s, PLAINS, 1.3, 1.0, 0.7);
        // auburn curls all round under the hat
        s.drum(3.4, 7.6, 4.7, -3.0, 4.9, hair);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            double to = Math.abs(Math.IEEEremainder(Math.toDegrees(a), 360));
            for (int row = 0; row < 3; row++) {
                if (to < 50 && row > 0 || to < 20) {
                    continue;
                }
                double x = Math.sin(a + row * 0.2) * (5.0 - row * 0.15);
                double z = 0.3 - Math.cos(a + row * 0.2) * (5.0 - row * 0.15);
                if (z < -2.6 && row > 0) {
                    continue;
                }
                s.lit(to < 58 && z < -2.6).curl(x, 6.7 - row * 1.8, z, 1.25, i * 40 % 60 - 30, (i + row) % 2 == 0 ? hair : light).lit(false);
            }
        }
        s.lit(true);
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 4.5, 4.9, -3.6, 1.0, 1.2, side * -20, light).puff(side * 4.7, 3.2, -3.4, 0.9, 1.2, side * -20, hair);
            s.puff(side * 1.7, 6.6, -4.4, 0.85, 0.8, 0, side > 0 ? hair : light).puff(side * 3.3, 6.2, -4.3, 0.9, 0.8, side * -8, side > 0 ? light : hair);
        }
        s.puff(0.1, 6.8, -4.45, 0.85, 0.8, 0, light).lit(false);
        // the hat: a wide straw brim that hangs a little, a round crown, a daisy in its band; it sits down on her curls
        double y = 7.2;
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            double x = Math.sin(a) * 4.0;
            double z = -Math.cos(a) * 4.0;
            s.turned(-80, -Math.toDegrees(a), 0, x, y, z);
            s.box(x - 1.45, y - 0.3, z - 0.2, x + 1.45, y + 4.0, z + 0.25, straw).box(x - 1.6, y + 3.7, z - 0.25, x + 1.6, y + 4.3, z + 0.3, edge);
        }
        s.turned(-3, 0, -3, 0, 8, 0);
        s.drum(y, y + 1.3, 4.95, -4.95, 4.95, band).drum(y + 1.1, y + 3.0, 4.7, -4.7, 4.7, straw).drum(y + 2.9, y + 4.1, 3.7, -3.7, 3.7, straw)
                .drum(y + 3.9, y + 4.5, 2.3, -2.3, 2.3, edge);
        s.straight();
        s.lit(true);
        for (int k = 0; k < 4; k++) {
            s.turned(0, 0, 45 * k, 2.4, 9.3, -4.95).block(2.4, 9.3, -4.95, 2.6, 0.75, 0.5, white);
        }
        s.straight().block(2.4, 9.3, -5.1, 0.9, 0.9, 0.5, yolk).lit(false);
        // a full green skirt, a clean white apron over it, and two carrots that look out of its pocket
        Sculpt b = new Sculpt(Sculpt.On.BODY);
        int skirt = b.cloth(leaf, 244);
        int deep = b.cloth(shade(leaf, 0.86), 245);
        int red = b.cloth(0xD8574A, 246);
        int linen = b.cloth(0xFFFAEE, 247);
        int pocket = b.cloth(0xEBDDC2, 248);
        int carrot = b.plain(0xFF8A24);
        int ring = b.plain(0xD96A12);
        int green = b.plain(0x4FA838);
        gown(b, 13.4, 3.2, 4.1, 2.5, 2.6, 14, skirt, deep, skirt, skirt, deep, red);
        b.drum(12.8, 14.4, 4.4, -3.5, 2.65, linen);
        b.turned(14.5, 0, 0, 0, 13.4, -2.9);
        b.box(-3.4, 5.0, -3.5, 3.4, 13.4, -2.8, linen).box(-3.45, 4.6, -3.55, 3.45, 5.3, -2.8, red);
        b.box(-2.4, 7.0, -3.9, 2.4, 10.0, -3.4, pocket).box(-2.45, 9.5, -3.95, 2.45, 10.1, -3.4, red);
        for (int side = -1; side <= 1; side += 2) {
            b.block(side * 1.1, 10.6, -3.6, 1.1, 2.0, 0.6, carrot).block(side * 1.1, 10.9, -3.63, 1.15, 0.25, 0.6, ring);
            b.block(side * 1.1 - 0.35, 12.0, -3.6, 0.4, 1.4, 0.4, green).block(side * 1.1 + 0.35, 11.9, -3.6, 0.4, 1.2, 0.4, green).block(side * 1.1, 12.1, -3.55, 0.4, 1.6, 0.4, green);
        }
        b.straight();
        // the bow behind
        b.block(0, 13.4, 3.1, 1.4, 1.4, 0.8, linen);
        for (int side = -1; side <= 1; side += 2) {
            b.turned(0, 0, side * 18, 0, 13.4, 3.1).block(side * 1.9, 13.4, 3.1, 2.6, 2.0, 0.7, linen).straight();
            b.turned(-10, 0, side * 10, 0, 13, 3.2).box(side * 0.3, 7.4, 3.0, side * 1.6, 13, 3.5, linen).straight();
        }
        return of(c, s, b, carrots());
    }
}
