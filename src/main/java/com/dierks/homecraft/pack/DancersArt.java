package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.FaceArt.Eyes;
import com.dierks.homecraft.pack.FaceArt.Face;
import com.dierks.homecraft.pack.FaceArt.Mouth;
import com.dierks.homecraft.pack.SkinCanvas.Panel;
import com.dierks.homecraft.pack.SkinCanvas.Part;
import com.dierks.homecraft.pack.SkinCanvas.RoundInk;
import com.dierks.homecraft.pack.SkinCanvas.Side;

import java.util.Map;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The eight who dance at the ball ({@code people.CastlePeople}), each somebody one knows again from across the hall: a high
 * dark knot, a cloud of curls, a grandmother's silver buns and spectacles, two ginger braids in loops; a moustache with curled
 * ends, short twists over a neat beard, a bald grandfather with white tufts, black hair under a straw hat. Their clothes are
 * the Wardrobe's own; the crown or hat is built into the hair ({@link Crowns}).
 *
 * <p>They waltz face to face, fourteen pixels from one middle to the other: nothing here goes further forward than a hat's
 * brim, and nothing hangs down before them.
 */
final class DancersArt {

    private DancersArt() {
    }

    static PeopleArt.Made made(String id) {
        return switch (id) {
            case "ball_blue", "window_yellow" -> knot(id);
            case "ball_pink", "window_green" -> cloud(id);
            case "ball_yellow" -> grandmother(id);
            case "ball_rainbow", "window_purple", "window_rainbow" -> braids(id);
            case "ball_midnight" -> whiskers(id);
            case "ball_rose", "window_prince" -> twists(id);
            case "ball_dinner", "window_tuxedo" -> grandfather(id);
            case "ball_straw" -> straw(id);
            default -> throw new IllegalArgumentException("nobody painted " + id);
        };
    }

    private static PeopleArt.Made of(SkinCanvas skin, Sculpt head) {
        return new PeopleArt.Made(skin, head, null, null, Map.of());
    }

    // ---- skins -----------------------------------------------------------------------------------------------------------

    /**
     * A skin to go under the Wardrobe's clothes: the face, hair painted on the head's other sides, bare skin where a gown shows
     * it, and under everything else a stuff of the clothes' colour.
     *
     * @param glove the colour of gloves over the hands, or 0: bare hands
     * @param from  how far down the arm they begin (12: the end of the hand)
     */
    private static SkinCanvas skin(Face f, boolean lady, int hair, int cloth, int glove, double from) {
        SkinCanvas c = new SkinCanvas(lady);
        FaceArt.paint(c, f);
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            boolean side = s == Side.RIGHT || s == Side.LEFT;
            p.ink((x, y) -> side && y > 3.5 && (s == Side.RIGHT ? x > 3.5 : x < 4.5) ? SkinCanvas.KEEP
                    : SkinCanvas.hair(hair, 5).at(p, x, y));
        }
        RoundInk under = SkinCanvas.cloth(cloth, 1.4, 3);
        RoundInk bare = SkinCanvas.skin(f.skin());
        c.cover(Part.BODY, false, under);
        c.panel(Part.BODY, Side.TOP).fill((x, y) -> Math.abs(x - 4) < 2.6, f.skin());
        if (lady) {
            Panel neck = c.panel(Part.BODY, Side.FRONT);
            neck.ink((x, y) -> y < 3 && Math.abs(x - 4) < 3 ? bare.at(neck, x, y) : SkinCanvas.KEEP);
        }
        for (Part arm : new Part[]{Part.RIGHT_ARM, Part.LEFT_ARM}) {
            RoundInk silk = SkinCanvas.cloth(glove, 1, 9);
            c.cover(arm, false, (p, x, y) -> glove != 0 && (p.side == Side.BOTTOM || p.side != Side.TOP && y > from)
                    ? y > from + 0.5 || p.side == Side.BOTTOM ? silk.at(p, x, y) : shade(glove, 0.86)
                    : lady || p.side == Side.BOTTOM || p.side != Side.TOP && y > 9 ? bare.at(p, x, y) : under.at(p, x, y));
            c.panel(arm, Side.FRONT).tone((x, y) -> y > 10.5 && Math.abs(x - 1.75) < 0.26, 0.84); // fingers
        }
        for (Part leg : new Part[]{Part.RIGHT_LEG, Part.LEFT_LEG}) {
            c.cover(leg, false, SkinCanvas.cloth(lady ? 0xF6EFF2 : shade(cloth, 0.8), 1, 11));
        }
        return c;
    }

    /** Bare skin at the nape and behind the ears, below hair that is cut short or put up. */
    private static SkinCanvas nape(SkinCanvas c, Face f, double from) {
        RoundInk bare = SkinCanvas.skin(f.skin());
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> y > from ? bare.at(p, x, y) : SkinCanvas.KEEP);
        }
        return c;
    }

    /** Freckles over the nose and the cheeks. */
    private static SkinCanvas freckles(SkinCanvas c, int rgb) {
        Panel p = c.panel(Part.HEAD, Side.FRONT);
        for (int[] at : new int[][]{{6, 10}, {9, 10}, {5, 11}, {10, 11}, {2, 11}, {13, 11}, {3, 12}, {12, 12}, {1, 12}, {14, 12}}) {
            p.dot(at[0], at[1], FaceArt.mix(p.seen(at[0], at[1]), rgb, 0.4));
        }
        return c;
    }

    private static Sculpt head(SkinCanvas skin, Face f, int... ticks) {
        Sculpt s = new Sculpt(Sculpt.On.HEAD);
        return s.face(FaceArt.front(skin)).lids(FaceArt.lids(f), ticks);
    }

    /** A small nose, lit from before. */
    private static void nose(Sculpt s, int stuff, double w, double h, double d) {
        s.nose(2.75, w, h, d, stuff);
    }

    /** An ear as one sees it from the side, in full light there: a rim, a hollow, a lobe. */
    private static void ear(Sculpt s, int side, double z, double size, int flesh, int hollow) {
        s.lit(side * 90);
        double x = side * 4.35;
        s.block(x, 3.9, z, 0.8, 2.0 * size, 1.5 * size, flesh).block(x, 4.3, z + 0.1, 0.9, 1.1 * size, 1.9 * size, flesh).block(x, 2.9 * size - 0.05, z - 0.1, 0.7, 0.9, 0.9 * size, flesh);
        s.block(x + side * 0.3, 4.1, z - 0.05, 0.5, 1.1 * size, 0.7 * size, hollow).lit(false);
    }

    /** Ears, for whose hair doesn't cover them. */
    private static void ears(Sculpt s, int stuff, double size) {
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, side * 16, 0, side * 4, 3.6, -0.4);
            s.block(side * 4.35, 3.7, -0.3, 0.8, 2.3 * size, 1.5 * size, stuff);
            s.block(side * 4.5, 4.3, -0.2, 0.8, 1.2 * size, 1.9 * size, stuff).straight();
        }
    }

    /** A strand of hair from one place to another: {@code w} wide, {@code d} thick, its ends rounded off. */
    static void strand(Sculpt s, double[] from, double[] to, double w, double d, int stuff) {
        double x = to[0] - from[0];
        double y = to[1] - from[1];
        double z = to[2] - from[2];
        double len = Math.sqrt(x * x + y * y + z * z);
        s.turned(Math.toDegrees(Math.asin(z / len)), 0, Math.toDegrees(Math.atan2(-x, y)), from[0], from[1], from[2]);
        s.box(from[0] - w / 2, from[1], from[2] - d / 2, from[0] + w / 2, from[1] + len, from[2] + d / 2, stuff);
        s.box(from[0] - w * 0.36, from[1] - w * 0.18, from[2] - d * 0.4, from[0] + w * 0.36, from[1] + len + w * 0.18, from[2] + d * 0.4, stuff);
        s.straight();
    }

    /** Hair combed up from the temples, the ears and the nape to where it is tied, at height {@code y} and depth {@code z}. */
    private static void up(Sculpt s, double y, double z, double r, int a, int b, int c) {
        for (int side = -1; side <= 1; side += 2) {
            double[][] roots = {{4.45, 7.0, -3.0}, {4.75, 5.8, -2.2}, {4.85, 4.7, -1.0}, {4.8, 3.9, 0.6}, {4.6, 3.3, 2.4}, {3.9, 2.8, 4.2}};
            for (int i = 0; i < roots.length; i++) {
                double[] to = {side * r * (1 - i * 0.08), y - 0.2, z - r + i * r * 0.36};
                strand(s, new double[]{side * roots[i][0], roots[i][1], roots[i][2]}, to, 1.5, 1.2, i % 3 == 0 ? a : i % 3 == 1 ? b : c);
            }
        }
        // behind, from both sides to a roll in the middle, each strand over the one below it
        s.lit(180);
        for (int i = 0; i < 5; i++) {
            for (int side = -1; side <= 1; side += 2) {
                strand(s, new double[]{side * (3.9 + i * 0.12), 2.5 + i * 1.05, 5.0 + i * 0.04}, new double[]{side * 0.5, 4.9 + i * 1.05, 5.0 + i * 0.04}, 1.5, 0.9,
                        (i + (side > 0 ? 1 : 0)) % 2 == 0 ? a : b);
            }
        }
        for (int i = 0; i < 4; i++) {
            s.turned(0, 0, 32, 0, 3.4 + i * 1.7, 5.3).block(0, 3.4 + i * 1.7, 5.2, 2.0 - Math.abs(i - 1.5) * 0.25, 1.5, 1.5, i % 2 == 0 ? c : a).straight();
        }
        s.lit(false);
    }

    /** Hair combed close over the crown, the sides and the back, down to {@code low}. */
    private static void close(Sculpt s, double low, int hair, int light) {
        s.drum(4.4, 7.4, 4.75, -3.6, 4.8, hair);
        s.box(-4.15, 6.2, 1.4, 4.15, 8.15, 4.15, hair); // round is less than his square head: its corners would look out
        s.drum(7.2, 8.5, 4.55, -4.45, 4.6, light);
        s.drum(8.3, 9.0, 3.7, -3.6, 3.8, hair);
        s.drum(8.9, 9.5, 2.5, -2.2, 2.6, light);
        s.box(-4.2, low, 2.0, 4.2, 5, 4.75, hair);
    }

    // ---- the ladies ------------------------------------------------------------------------------------------------------

    private static final Face KNOT = new Face(0xB9754F, 0x6A8F3E, 0x2E1A12, 0xCC4A55, 0.9, true, false, 2, 1, Mouth.SMILE);

    /** Dark hair, parted and swept back into a high round knot, a lock curling down at each temple. */
    private static PeopleArt.Made knot(String id) {
        boolean ball = id.equals("ball_blue");
        SkinCanvas skin = nape(skin(KNOT, true, 0x3E261A, ball ? 0x7CC4F2 : 0xFFD84A, ball ? 0xF7FBFF : 0, 5), KNOT, 5);
        skin.panel(Part.HEAD, Side.FRONT).dot(12, 12, shade(KNOT.skin(), 0.42)); // a beauty spot
        Sculpt s = head(skin, KNOT, 71, 103, 47);
        int hair = s.hair(0x40281C, 1.4, 61);
        int light = s.hair(0x5A3826, 1.4, 62);
        int shine = s.hair(0x8E5F42, 1.0, 63);
        int pearl = s.plain(0xFFF6EC);
        nose(s, s.plain(shade(KNOT.skin(), 1.08)), 1.0, 0.8, 0.5);
        close(s, 3.6, hair, light);
        // parted in the middle: two shining sweeps from the brow to over the ears
        s.lit(true);
        s.block(0, 7.95, -4.05, 8.6, 0.9, 0.5, hair); // and hair from there up to the tiara: no skin over it
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -18, side * 2.0, 7.9, -4.1).block(side * 2.9, 7.45, -4.1, 3.4, 1.0, 0.5, light);
            s.turned(0, 0, side * -20, side * 0.2, 7.9, -4.4);
            s.block(side * 1.5, 7.75, -4.5, 3.2, 1.3, 1.0, side > 0 ? hair : light).block(side * 1.6, 7.95, -4.65, 2.4, 0.4, 1.0, shine);
            s.turned(0, 0, side * -50, side * 2.9, 6.9, -4.4);
            s.block(side * 3.6, 6.8, -4.4, 2.3, 1.2, 1.0, side > 0 ? light : hair).block(side * 3.6, 7.0, -4.55, 1.6, 0.35, 1.0, shine);
            s.straight();
            // a lock that curls in at the end
            s.lobe(side * 4.45, 6.4, 1.0, -3.5, 0.95, 0.95, side * -0.3, light);
            s.puff(side * 4.2, 0.9, -3.5, 0.62, 1.0, 0, shine);
        }
        s.lit(false);
        double kz = 2.2;
        up(s, 9.3, kz, 2.7, light, hair, shine);
        // the knot: a rope of hair wound round and round
        s.drum(8.6, 13.4, 2.5, kz - 2.5, kz + 2.5, hair);
        double[][] rings = {{9.4, 3.1}, {10.7, 3.35}, {12.0, 2.95}, {13.1, 2.0}};
        for (int r = 0; r < rings.length; r++) {
            int n = r == 3 ? 6 : 8;
            for (int i = 0; i < n; i++) {
                double[] p = Crowns.at(s, Math.PI * 2 * (i + r * 0.4) / n, kz, rings[r][1], rings[r][1]);
                s.lit(false).turned(0, -Math.toDegrees(Math.PI * 2 * (i + r * 0.4) / n), 14, p[0], rings[r][0], p[1]);
                s.block(p[0], rings[r][0], p[1] + 0.5, rings[r][1] * 0.9, 1.25, 1.3, (i + r) % 3 == 0 ? shine : (i + r) % 2 == 0 ? light : hair);
                s.straight();
            }
        }
        s.block(0, 13.6, kz, 2.2, 0.9, 2.2, light);
        for (int i = 0; i < 10; i++) { // pearls round its foot
            double a = Math.PI * 2 * i / 10;
            s.block(Math.sin(a) * 3.2, 8.95, kz - Math.cos(a) * 3.2, 0.75, 0.75, 0.75, pearl);
        }
        drops(s, pearl, 1.6);
        s.drum(8.0, 8.8, 4.55, -4.3, 4.5, light); // hair right up to the band
        Crowns.on(s, ball ? "tiara_silver" : "tiara_star", 0.1, -0.35, 1.22);
        return of(skin, s);
    }

    /** Something bright hanging from each ear. */
    private static void drops(Sculpt s, int stuff, double y) {
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 5.1, y + 1.0, -1.2, 0.4, 0.9, 0.4, stuff).block(side * 5.1, y, -1.2, 0.8, 1.0, 0.8, stuff);
        }
    }

    private static final Face CLOUD = new Face(0x80513A, 0x8A4B1E, 0x20120E, 0xD04A62, 0.8, true, false, 2, 0, Mouth.GRIN);

    /** A great round cloud of dark curls, with something bright in it. */
    private static PeopleArt.Made cloud(String id) {
        boolean ball = id.equals("ball_pink");
        SkinCanvas skin = skin(CLOUD, true, 0x2A1A18, ball ? 0xFF8FC8 : 0x6CCB6A, ball ? 0xFFF4FA : 0, 8);
        Sculpt s = head(skin, CLOUD, 58, 88, 64);
        int[] curl = {s.curls(0x3A2420, 1.2, 64), s.curls(0x4E322B, 1.2, 65), s.curls(0x6B473B, 1.1, 66)};
        int gold = s.metal(DressArt.GOLD);
        nose(s, s.plain(shade(CLOUD.skin(), 1.08)), 1.3, 0.8, 0.5);
        // the mass of it
        s.drum(2.0, 8.5, 5.4, -2.6, 6.2, curl[0]);
        s.drum(8.0, 11.0, 5.2, -4.2, 5.6, curl[0]);
        s.drum(10.8, 12.4, 3.8, -2.8, 4.4, curl[0]);
        // curls all over it: rings of puffs, bigger behind
        double[][] rings = {{12.6, 2.4, 6}, {11.4, 4.7, 11}, {9.4, 6.0, 14}, {7.2, 6.4, 14}, {5.0, 6.3, 14}, {2.8, 5.8, 13}, {0.9, 4.8, 11}};
        for (int r = 0; r < rings.length; r++) {
            int n = (int) rings[r][2];
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * (i + (r % 2) * 0.5) / n;
                double to = Math.abs(Math.IEEEremainder(Math.toDegrees(a), 360));
                if (rings[r][0] < 8.5 && to < (rings[r][0] < 4 ? 62 : 48)) {
                    continue; // her face
                }
                double x = Math.sin(a) * rings[r][1];
                double z = 1.1 - Math.cos(a) * rings[r][1];
                s.lit(to < 60).turned(0, -Math.max(-30, Math.min(30, Math.IEEEremainder(Math.toDegrees(a), 360))), 0, x, rings[r][0], z);
                if (to < 60) {
                    s.puff(x, rings[r][0] + (i % 2) * 0.3, z, 1.55, 1.9, x * -5, curl[(i + r) % 3]);
                } else {
                    s.straight().curl(x, rings[r][0] + (i % 2) * 0.3, z, 1.75, i * 37 % 40 - 20, curl[(i * 2 + r) % 3]);
                }
                s.straight().lit(false);
            }
        }
        // little ones along her brow
        s.lit(true);
        for (int i = -3; i <= 3; i++) {
            s.puff(i * 1.3, 8.1 - Math.abs(i) * 0.32, -4.5 + Math.abs(i) * 0.1, 0.85, 1.0, i * -4, curl[Math.floorMod(i, 2) + 1]);
        }
        for (int side = -1; side <= 1; side += 2) {
            s.puff(side * 4.6, 5.4, -3.6, 1.05, 1.3, side * -20, curl[1]).puff(side * 5.1, 3.7, -3.2, 1.1, 1.3, side * -20, curl[2]);
        }
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) { // a hoop in each ear
            double e = side * 5.6;
            s.block(e, 2.2, -2.6, 0.4, 0.4, 1.7, gold).block(e, 0.5, -2.6, 0.4, 0.4, 1.7, gold)
                    .block(e, 1.35, -3.4, 0.4, 1.7, 0.4, gold).block(e, 1.35, -1.8, 0.4, 1.7, 0.4, gold);
        }
        if (ball) {
            Crowns.gold(s, 12.0, 0.3, 4.9);
        } else {
            Crowns.flowers(s, 10.4, 0.9, 6.7, 6.8);
        }
        return of(skin, s);
    }

    private static final Face GRANDMOTHER = new Face(0xF6CDB4, 0x5B8FD0, 0xB9B4BC, 0xC86A68, 1.4, false, false, 1, 2, Mouth.SMILE);

    /** Silver hair in soft rolls round her face, piled up behind in two buns, one on the other; round golden spectacles. */
    private static PeopleArt.Made grandmother(String id) {
        SkinCanvas skin = nape(skin(GRANDMOTHER, true, 0xDEDBE4, 0xFFD84A, 0xFFFFFF, 6), GRANDMOTHER, 5);
        Sculpt s = head(skin, GRANDMOTHER, 83, 61, 97);
        int hair = s.bright(s.hair(0xEDEBF2, 0.9, 71), 12);
        int light = s.bright(s.hair(0xFFFFFF, 0.6, 72), 12);
        int deep = s.bright(s.hair(0xCFCBDA, 0.9, 73), 12);
        int gold = s.metal(DressArt.GOLD);
        int pearl = s.plain(0xFFF6EC);
        nose(s, s.plain(shade(FaceArt.mix(GRANDMOTHER.skin(), 0xFF8A7A, 0.18), 1.02)), 1.3, 1.0, 0.7);
        close(s, 3.6, deep, hair);
        // rolls from one ear over the brow to the other
        s.lit(true);
        double[][] rolls = {{0, 8.7, 1.5, 0}, {2.1, 8.4, 1.4, 1}, {3.9, 7.4, 1.35, 0}, {4.9, 5.8, 1.25, 1}, {5.0, 4.1, 1.05, 0}};
        for (double[] r : rolls) {
            for (int side = r[0] == 0 ? 1 : -1; side <= 1; side += 2) {
                s.puff(side * r[0], r[1], -4.1 + r[0] * 0.15, r[2], 1.8, side * -r[0] * 5, r[3] > 0 ? light : hair);
                s.turned(0, 0, side * (-20 - r[0] * 14), side * r[0], r[1], -4.6 + r[0] * 0.15);
                s.block(side * r[0], r[1] - 0.15, -4.95 + r[0] * 0.15, 0.32, r[2] * 1.25, 0.6, r[3] > 0 ? hair : deep).straight();
            }
        }
        // spectacles: two round rims, a bridge
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 8; k++) { // eight sides
                double a = Math.toRadians(45 * k);
                double x = side * 2.05 + Math.sin(a) * 1.7;
                double y = 3.8 + Math.cos(a) * 1.7;
                double z = -4.75 - k * 0.004;
                s.turned(0, 0, -45 * k, x, y, z).block(x, y, z, 1.5, 0.26, 0.3, gold).straight();
            }
        }
        s.block(0, 4.2, -4.85, 0.9, 0.26, 0.3, gold);
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) { // their arms, and the sides swept up in rolls
            s.block(side * 4.25, 4.2, -3.4, 0.3, 0.3, 2.6, gold);
        }
        up(s, 9.6, 1.4, 3.6, light, hair, deep);
        // the buns
        bun(s, 11.0, 1.4, 4.3, 3.8, hair, light, deep);
        bun(s, 13.9, 1.4, 2.7, 2.6, light, hair, deep);
        Crowns.flowers(s, 9.7, 0.9, 5.3, 5.7); // over the rolls, before the bun
        drops(s, pearl, 1.9);
        return of(skin, s);
    }

    /** A round bun, its middle at {@code y}: fat strands wound round it, what is seen from before in full light. */
    private static void bun(Sculpt s, double y, double z, double r, double h, int a, int b, int deep) {
        s.drum(y - h * 0.45, y + h * 0.4, r * 0.8, z - r * 0.8, z + r * 0.8, deep);
        double[][] rings = {{-0.33, 0.9}, {0.0, 1.0}, {0.32, 0.82}};
        for (int k = 0; k < rings.length; k++) { // three coils, each one smooth: strand by strand it was a wall of bricks
            int n = 12;
            double hx = r * rings[k][1];
            for (int i = 0; i < n; i++) {
                double t = Math.PI * 2 * (i + 0.5 * (k % 2)) / n;
                double to = Math.IEEEremainder(Math.toDegrees(t), 360);
                double x = Math.sin(t) * hx;
                double back = z - Math.cos(t) * hx;
                double w = 2 * hx * Math.tan(Math.PI / n) * 1.12;
                s.turned(0, -s.lit(to), 0, x, 0, back);
                s.box(x - w / 2, y + h * (rings[k][0] - 0.17), back, x + w / 2, y + h * (rings[k][0] + 0.17), back + 1.2, k == 1 ? b : a);
                s.box(x - w / 2, y + h * (rings[k][0] - 0.2), back + 0.25, x + w / 2, y + h * (rings[k][0] - 0.1), back + 1.0, deep);
                s.straight().lit(false);
            }
        }
        s.drum(y + h * 0.36, y + h * 0.56, r * 0.62, z - r * 0.62, z + r * 0.62, a);
    }

    private static final Face BRAIDS = new Face(0xFAD2BA, 0x2FA58C, 0xA5501E, 0xD8626A, 1.0, true, false, 2, 0, Mouth.LAUGH);

    /** Ginger, freckled: a soft fringe, and two braids tied up in loops at her ears with bows. */
    private static PeopleArt.Made braids(String id) {
        SkinCanvas skin = freckles(skin(BRAIDS, true, 0xB8501E, id.equals("window_purple") ? 0x9B6BD6 : 0xFFFFFF, 0, 0), 0xC56A3C);
        Sculpt s = head(skin, BRAIDS, 49, 77, 69);
        int hair = s.hair(0xC4591F, 1.3, 81);
        int light = s.hair(0xE07B32, 1.2, 82);
        int shine = s.hair(0xF7AE62, 0.9, 83);
        int bow = s.cloth(id.equals("window_purple") ? 0xF5C431 : 0x2FA8E0, 84);
        nose(s, s.plain(FaceArt.mix(BRAIDS.skin(), 0xFF9A80, 0.25)), 0.9, 0.8, 0.5);
        close(s, 1.4, hair, light);
        s.lit(true);
        // the fringe: fat locks side by side, each a little longer to the temples
        s.block(0, 8.1, -4.25, 8.4, 0.9, 0.6, hair);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 2; i >= 0; i--) { // each lock falls outwards from the parting, over the next one
                s.turned(0, 0, side * (34 + i * 9), side * (0.35 + i * 1.15), 8.5, -4.45);
                s.lobe(side * (0.35 + i * 1.15), 8.5, 6.0 - i * 0.15, -4.45 - (2 - i) * 0.14, 1.75, 0.9, side * 0.15, (i + (side > 0 ? 1 : 0)) % 2 == 0 ? light : hair);
                s.block(side * (0.25 + i * 1.15), 7.75, -4.95 - (2 - i) * 0.14, 0.45, 1.1, 0.3, shine).straight();
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            s.lobe(side * 4.4, 7.6, 2.2, -3.7, 1.1, 1.2, side * -0.2, light);
        }
        s.lit(false);
        s.fall(8.4, 1.0, 4.75, -4.0, 5.0, 18, 100, 0.6, light, hair, light, hair); // behind, in soft locks
        s.fur(8.05, 4.55, -4.2, 4.8, 14, 0.8, 100, hair, light); // their beginning, under the tiara
        for (int side = -1; side <= 1; side += 2) {
            s.lit(side * 90);
            for (int i = 0; i < 4; i++) { // at the sides combed back to where the braid begins
                s.turned(16 + 10 * i, 0, 0, side * 4.7, 7 - i, 0.5);
                s.block(side * 4.75, 7.3 - i * 1.2, 0.8, 0.9, 1.5, 6.8 - i * 0.6, i % 2 == 0 ? light : hair).straight();
            }
            s.block(side * 4.5, 2.6, 1.2, 0.8, 4.4, 5.0, hair); // hair in the middle of the loop as well, not her bare head
            // the loop: down from behind the ear and up again, link by link
            int n = 11;
            for (int i = 0; i < n; i++) {
                double t = Math.PI * (i / (n - 1.0));
                double z = 1.0 - Math.cos(t) * 2.5;
                double y = 4.6 - Math.sin(t) * 3.9;
                double x = side * (5.6 + Math.sin(t) * 0.5);
                double turn = Math.toDegrees(Math.atan2(Math.sin(t) * 2.5, -Math.cos(t) * 3.9));
                s.turned(turn + (i % 2 == 0 ? 14 : -14), 0, 0, x, y, z);
                s.block(x, y, z, 1.6, 1.75, 1.9, i % 2 == 0 ? hair : light).block(x + side * 0.12, y + 0.3, z, 1.65, 0.45, 1.5, shine).straight();
            }
            s.lit(false);
            // its bow
            double bx = side * 5.5;
            s.lit(true).block(bx, 5.6, -2.7, 0.9, 0.9, 1.1, shine);
            for (int k = -1; k <= 1; k += 2) {
                s.turned(0, 0, side * 28, bx, 5.6, -2.6);
                s.block(bx + k * 1.3, 5.6, -2.6, 1.5, 2.0, 0.9, bow).block(bx + k * 0.6, 5.6, -2.6, 0.8, 1.2, 0.95, bow);
                s.turned(0, 0, k * 16, bx, 5.4, -2.5).block(bx + k * 0.4, 4.0, -2.5, 0.8, 2.4, 0.5, bow).straight();
            }
            s.lit(false);
        }
        switch (id) {
            case "ball_rainbow" -> {
                s.drum(8.2, 9.4, 4.5, -4.3, 5.0, light); // hair right up to the band
                Crowns.on(s, "tiara_star", 0.6, -1.05, 1.2);
            }
            case "window_purple" -> Crowns.cone(s, 8.8, 4.3);
            default -> Crowns.gold(s, 8.5, 0.2, 4.9);
        }
        return of(skin, s);
    }

    // ---- the gentlemen ---------------------------------------------------------------------------------------------------

    private static final Face WHISKERS = new Face(0xF0BE98, 0x3F7FC4, 0x8A5E22, FaceArt.bareLips(0xF0BE98), 1.0, false, false, 0, 1,
            Mouth.LAUGH);

    /** Sandy side whiskers and a moustache whose ends curl up; his top hat a little on one side. */
    private static PeopleArt.Made whiskers(String id) {
        SkinCanvas skin = nape(skin(WHISKERS, false, 0xB98C42, 0x1E2C5E, 0xFFFFFF, 9), WHISKERS, 6.8);
        Sculpt s = head(skin, WHISKERS, 90, 52, 76);
        int hair = s.hair(0xC4954A, 1.2, 91);
        int light = s.hair(0xDDB468, 1.1, 92);
        int shine = s.hair(0xF3D797, 0.8, 93);
        int flesh = s.plain(FaceArt.mix(WHISKERS.skin(), 0xF08A70, 0.22));
        s.nose(3.0, 1.4, 1.1, 0.7, flesh);
        close(s, 3.4, hair, light);
        s.lit(true);
        int wax = s.hair(0xA06A2A, 1.1, 94);
        // under the nose, over the smile, both halves alike: down a little and out past the eyes, its ends turned up on his cheeks
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -7, 0, 2.2, -4.4).block(side * 0.95, 2.17, -4.4, 1.95, 0.66, 0.7, wax);
            s.turned(0, 0, side * 14, side * 1.8, 1.95, -4.4).block(side * 2.35, 1.92, -4.38, 1.3, 0.56, 0.66, wax);
            s.straight().block(side * 3.1, 2.28, -4.38, 0.55, 0.95, 0.66, wax);
        }
        for (int side = -1; side <= 1; side += 2) {
            // whiskers: from under the hat down before the ear, wide at the jaw
            s.puff(side * 4.3, 5.6, -3.6, 0.7, 1.1, side * -18, hair).puff(side * 4.45, 4.4, -3.6, 0.8, 1.2, side * -18, light)
                    .puff(side * 4.55, 3.1, -3.55, 0.95, 1.3, side * -20, hair).puff(side * 4.4, 1.9, -3.6, 0.8, 1.3, side * -18, light);
            arch(s, side, 6.25, 0.55, wax);
            s.lobe(side * 3.0, 7.5, 6.7, -4.25, 1.9, 0.6, side * 0.3, light); // hair under the brim
        }
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) {
            // the whiskers from the side, up to the ear, in one with his hair
            s.lit(side * 90);
            s.lobe(side * 4.55, 7.8, 1.7, -2.6, 1.0, 1.9, 0, hair).lobe(side * 4.6, 7.8, 2.5, -1.6, 1.0, 1.5, 0, light)
                    .lobe(side * 5.1, 6.4, 1.2, -3.1, 0.95, 1.3, 0, light).lit(false);
            ear(s, side, 0.1, 1, flesh, s.plain(shade(WHISKERS.skin(), 0.8)));
            s.lit(side * 90);
            s.block(side * 4.55, 6.6, 0.2, 1.1, 2.6, 2.8, hair).lit(false); // over the ear
        }
        s.fall(8.0, 1.7, 4.7, -4.2, 5.0, 20, 108, 1.0, hair, light, hair);
        s.turned(0, 0, -3, 0, 8, 0);
        Crowns.topHat(s, 7.5);
        s.straight();
        return of(skin, s);
    }

    /** Hair at the back of a gentleman's head, in short locks. */
    private static void nape(Sculpt s, double length, int hair, int light) {
        for (int i = -3; i <= 3; i++) {
            s.lock(i * 1.3, 7.8, 4.5, 1.7, length - (i & 1) * 0.6 - Math.abs(i) * 0.15, 1.1, -2, 0, i * 2, i % 2 == 0 ? hair : light);
        }
    }

    /** A brow that stands out of the face: its outer end the lower one. */
    private static void brow(Sculpt s, int side, double y, double w, double h, int stuff, double tilt) {
        s.turned(0, 0, side * -tilt, side * 2.1, y, -4.3).block(side * 2.1, y, -4.35, w * 1.25, h, 0.7, stuff).straight();
    }

    /** A merry brow: a bow, up from the nose and down again to its outer end. */
    static void arch(Sculpt s, int side, double y, double h, int stuff) {
        s.turned(0, 0, side * 12, side * 1.7, y, -4.3).block(side * 1.7, y, -4.35, 1.5, h, 0.7, stuff);
        s.turned(0, 0, side * -16, side * 2.8, y, -4.3).block(side * 2.8, y - 0.02, -4.34, 1.3, h * 0.9, 0.7, stuff).straight();
    }

    /** A moustache in two fat sweeps from under the nose, its ends turned up; it ends on the cheeks, well before the whiskers. */
    private static void moustache(Sculpt s, int main, int light, int deep, double y, double size) {
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * -16, side * 0.1, y, -4.6);
            s.block(side * 0.95 * size, y, -4.75, 1.9 * size, 1.15 * size, 1.0, main)
                    .block(side * 1.0 * size, y + 0.28 * size, -4.9, 1.4 * size, 0.35, 1.0, light).straight();
            s.turned(0, 0, side * 24, side * 1.75 * size, y - 0.45, -4.6);
            s.block(side * 2.05 * size, y - 0.35, -4.65, 1.05 * size, 0.85 * size, 0.9, main).straight();
            s.block(side * 2.55 * size, y + 0.3 * size, -4.65, 0.6 * size, 1.0 * size, 0.8, light);
            if (size > 1) {
                s.block(side * 2.3 * size, y + 0.8 * size, -4.65, 0.5 * size, 0.4 * size, 0.8, light);
            }
        }
        s.block(0, y + 0.3, -4.75, 1.0, 0.7, 0.9, deep);
    }

    private static final Face TWISTS = new Face(0x6E4734, 0x7A4A20, 0x1A100C, FaceArt.bareLips(0x7E5540), 0.45, false, false, 0, 1,
            Mouth.LAUGH);

    /** Short twists that stand up all over his head, the sides close, a neat beard along his jaw. */
    private static PeopleArt.Made twists(String id) {
        boolean ball = id.equals("ball_rose");
        SkinCanvas skin = skin(TWISTS, false, 0x2A1C18, ball ? 0xB4BACA : 0x2A56C6, ball ? 0 : 0xFFFFFF, 9);
        Sculpt s = head(skin, TWISTS, 64, 95, 55);
        int hair = s.curls(0x2E201C, 1.0, 94);
        int light = s.curls(0x46322B, 1.0, 95);
        int shine = s.hair(0x664A40, 1.0, 96);
        int flesh = s.plain(shade(TWISTS.skin(), 1.1));
        nose(s, flesh, 1.6, 0.9, 0.7);
        ears(s, flesh, 0.85);
        // close at the sides and behind
        s.drum(5.0, 8.4, 4.35, -3.8, 4.4, hair);
        s.box(-4.2, 1.2, 1.2, 4.2, 5.2, 4.3, hair);
        s.lit(true);
        // the beard: along the jaw from ear to ear, round the chin, a thin moustache
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.0, 2.4, -3.95, 0.7, 3.6, 0.8, hair).block(side * 3.4, 0.7, -4.05, 1.3, 1.3, 0.8, light)
                    .block(side * 2.1, 0.1, -4.15, 1.9, 1.1, 0.9, hair);
            s.turned(0, 0, side * -12, side * 0.3, 2.25, -4.2).block(side * 1.15, 2.25, -4.2, 1.9, 0.42, 0.5, hair).straight();
            arch(s, side, 6.4, 0.5, hair);
        }
        s.block(0, -0.1, -4.25, 2.8, 1.2, 1.0, light).block(0, -0.7, -4.2, 1.8, 0.7, 0.9, hair).block(0, 0.55, -4.2, 0.7, 0.4, 0.5, hair);
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) {
            s.box(side * 3.9, 0.2, -3.8, side * 4.35, 3.8, -1.6, hair);
        }
        s.box(-4.2, -0.35, -4.0, 4.2, 0.4, -2.2, hair);
        if (ball) {
            // a round crown of twists, each bent over a little, those before falling on his brow: no straight edge anywhere
            s.drum(8.2, 9.9, 3.9, -3.7, 3.9, hair);
            double[][] rings = {{3.75, 8.1, 13, 30}, {2.6, 9.3, 9, 20}, {1.1, 10.0, 4, 8}};
            for (int r = 0; r < rings.length; r++) {
                for (int i = 0; i < rings[r][2]; i++) {
                    double a = Math.PI * 2 * (i + r * 0.5) / rings[r][2];
                    double to = Math.toDegrees(Math.IEEEremainder(a, Math.PI * 2));
                    double x = Math.sin(a) * rings[r][0];
                    double z = 0.1 - Math.cos(a) * rings[r][0];
                    int n = DressArt.speck(i, r, 5);
                    double h = 1.6 + n % 3 * 0.3;
                    s.turned(-Math.cos(a) * rings[r][3], n % 30, -Math.sin(a) * rings[r][3], x, rings[r][1], z);
                    s.block(x, rings[r][1] + h / 2, z, 1.35, h, 1.35, n % 2 == 0 ? hair : light);
                    s.block(x, rings[r][1] + h, z, 0.95, 0.8, 0.95, n % 3 == 0 ? shine : light).straight();
                    if (r == 0 && Math.abs(to) < 60) {
                        s.lit(true).puff(x * 1.05, 7.75 + n % 3 * 0.18, -4.35, 0.85, 0.8, 0, n % 2 == 0 ? light : hair).lit(false);
                    }
                }
            }
        } else {
            s.drum(8.2, 9.2, 4.2, -4.0, 4.2, light);
            Crowns.on(s, "crown_king", 0.2, 0, 1.06);
        }
        hearts(s, 0xFF5FA8, 0xFFC2DE);
        s.block(-4.75, 2.7, -0.6, 0.5, 0.6, 0.6, s.metal(DressArt.GOLD)); // a stud in his left ear
        return of(skin, s);
    }

    /** Spectacles with a heart round each eye: nobody else has those. */
    private static void hearts(Sculpt s, int rim, int light) {
        int pink = s.plain(rim);
        int shine = s.plain(light);
        s.lit(true);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 2.12;
            for (int half = -1; half <= 1; half += 2) {
                s.block(x + half * 0.95, 4.9, -4.8, 1.1, 0.5, 0.4, half > 0 ? shine : pink).block(x + half * 1.75, 4.05, -4.8, 0.5, 1.6, 0.4, pink);
                s.block(x + half * 1.5, 4.65, -4.79, 0.55, 0.55, 0.4, pink).block(x + half * 0.2, 4.5, -4.79, 0.45, 0.5, 0.4, pink);
                s.turned(0, 0, half * -52, x + half * 0.9, 2.65, -4.8).block(x + half * 0.9, 2.65, -4.81, 0.5, 2.3, 0.4, pink).straight(); // clear of his mouth
            }
        }
        s.block(0, 4.05, -4.85, 0.8, 0.45, 0.4, pink).lit(false);
        for (int side = -1; side <= 1; side += 2) {
            s.block(side * 4.35, 4.05, -2.8, 0.35, 0.45, 3.8, pink);
        }
    }

    private static final Face GRANDFATHER = new Face(0xE8B48C, 0x7A5230, 0xE9E6E0, 0xC0625A, 1.2, false, false, 0, 2,
            Mouth.NONE, Eyes.BEADS);

    /** A shining bald head, white tufts over big ears, brows like brushes and a great white moustache. */
    private static PeopleArt.Made grandfather(String id) {
        boolean ball = id.equals("ball_dinner");
        SkinCanvas skin = skin(GRANDFATHER, false, 0xE6E3DD, ball ? 0xE9E1CE : 0x1C1D26, 0xFFFFFF, ball ? 12 : 9);
        bald(skin);
        Sculpt s = head(skin, GRANDFATHER, 101, 67, 85);
        int hair = s.bright(s.hair(0xEFEDE8, 0.9, 97), 12);
        int white = s.bright(s.hair(0xFFFFFF, 0.6, 98), 12);
        int deep = s.bright(s.hair(0xD3CEC6, 0.9, 99), 12);
        int flesh = s.plain(GRANDFATHER.skin());
        int rosy = s.plain(FaceArt.mix(GRANDFATHER.skin(), 0xF0806A, 0.4));
        int pink = s.plain(FaceArt.mix(GRANDFATHER.skin(), 0xF0806A, 0.22));
        s.lit(true);
        s.nose(3.2, 2.2, 1.3, 0.6, rosy); // a nose like a potato
        // he chuckles: the corners of it up, a tongue in it, all of it under the moustache and not behind it
        s.block(0, 1.15, -4.25, 3.9, 0.55, 0.4, s.plain(0x8A2430)).block(0, 0.75, -4.26, 3.1, 0.6, 0.4, s.plain(0x8A2430))
                .block(0, 0.5, -4.3, 2.0, 0.55, 0.4, s.plain(0xE8807A));
        // the moustache: two fat sweeps out to his cheeks, their ends curled up
        for (int side = -1; side <= 1; side += 2) {
            s.turned(0, 0, side * 2, 0, 2.1, -4.6).block(side * 1.1, 2.0, -4.5, 2.3, 1.05, 0.9, white).block(side * 1.3, 1.7, -4.55, 1.5, 0.4, 0.9, hair);
            s.turned(0, 0, side * 20, side * 2.1, 2.0, -4.6).block(side * 2.75, 2.05, -4.45, 1.6, 0.95, 0.8, white).straight();
            s.puff(side * 3.5, 2.85, -4.4, 0.5, 0.8, 0, white);
            brow(s, side, 6.3, 1.9, 0.9, white, 12);
            for (int i = 0; i < 3; i++) { // wisps that stand out over his ears, none round
                s.turned(0, side * -24, side * (84 - i * 15), side * 4.1, 4.4 + i * 0.75, -1.9 + i * 0.15);
                s.block(side * 4.1, 5.5 + i * 0.75, -1.9 + i * 0.15, 0.95, 2.7 - i * 0.2, 1.0, i % 2 == 0 ? white : hair).straight();
            }
            s.puff(side * 5.5, 5.5, -1.9, 0.9, 1.0, side * -20, white).puff(side * 6.0, 4.4, -1.5, 1.0, 1.0, side * -24, hair);
        }
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) {
            ear(s, side, -1.9, 1.2, pink, s.plain(shade(GRANDFATHER.skin(), 0.8)));
        }
        // the bald crown: round, not square, and as fair behind and at the sides as before
        for (int to = 90; to < 360; to += 90) {
            s.turned(0, -s.lit(to), 0, 0, 0, 0).box(-4.0, to == 180 ? 5 : 1.0, -4.025, 4.0, 7.98, -3.6, flesh).straight().lit(false);
        }
        for (double[] d : new double[][]{{7.9, 8.55, 4.0}, {8.5, 9.0, 3.2}, {8.95, 9.3, 2.2}}) {
            for (int i = 0; i < 12; i++) {
                double w = d[2] * Math.tan(Math.PI / 12) + 0.02;
                s.turned(0, -s.lit(30 * i), 0, 0, 0, 0).box(-w, d[0], -d[2], w, d[1], -d[2] + 0.6, flesh).straight().lit(false);
            }
            s.disc(d[0], d[1] + 0.03, d[2] - 0.07, flesh);
        }
        // the hair he has left: soft white locks from ear to ear behind, a tuft like a cloud over each ear
        s.drum(1.6, 6.0, 4.6, -0.6, 4.8, hair);
        s.fall(6.8, 1.2, 4.9, -3.6, 5.2, 18, 80, 0.8, white, hair, white, hair);
        s.fur(6.6, 4.75, -3.6, 5.0, 16, 1.0, 74, white, hair);
        for (int side = -1; side <= 1; side += 2) {
            double[][] tuft = {{5.0, 5.9, -0.7, 1.3, 0}, {5.2, 5.2, 1.0, 1.6, 1}, {5.0, 3.6, 1.6, 1.5, 0}, {4.9, 4.9, 2.9, 1.5, 0}, {4.8, 3.2, 3.2, 1.3, 1}};
            for (double[] t : tuft) {
                s.lit(side * 90);
                s.puff(side * t[0], t[1], t[2], t[3], 1.6, -side * 90, t[4] > 0 ? hair : white).lit(false);
            }
        }
        if (!ball) {
            Crowns.topHat(s, 7.7);
        }
        return of(skin, s);
    }

    /** No painted hair on his crown: skin. */
    private static void bald(SkinCanvas c) {
        RoundInk bare = SkinCanvas.skin(GRANDFATHER.skin());
        for (Side s : new Side[]{Side.RIGHT, Side.LEFT, Side.BACK, Side.TOP}) {
            Panel p = c.panel(Part.HEAD, s);
            p.ink((x, y) -> s == Side.TOP || y < 2 ? bare.at(p, x, y) : SkinCanvas.KEEP);
        }
    }

    private static final Face STRAW = new Face(0xF0C592, 0x4A2F1E, 0x1C1A20, FaceArt.bareLips(0xF0C592), 0.9, false, false, 0, 0, Mouth.LAUGH);

    /** Straight black hair, swept to one side under a straw hat that sits a little askew. */
    private static PeopleArt.Made straw(String id) {
        SkinCanvas skin = nape(skin(STRAW, false, 0x1E1D26, 0xFFFFFF, 0, 0), STRAW, 5.5);
        Sculpt s = head(skin, STRAW, 46, 82, 93);
        int hair = s.hair(0x24232E, 1.4, 101);
        int light = s.hair(0x363647, 1.4, 102);
        int shine = s.hair(0x5C5F7A, 1.0, 103);
        int flesh = s.plain(FaceArt.mix(STRAW.skin(), 0xF0A078, 0.2));
        nose(s, flesh, 1.2, 0.8, 0.5);
        ears(s, flesh, 0.85);
        close(s, 3.4, hair, light);
        s.lit(true);
        for (int i = 0; i < 6; i++) { // the fringe falls from his left to his right
            double x = -3.4 + i * 1.35;
            s.turned(0, 0, 26, x, 7.2, -4.4);
            s.lobe(x, 7.5, 6.0 + (i == 0 ? 0.4 : 0) - (i == 3 ? 0.35 : 0), -4.4 - (i & 1) * 0.12, 1.5, 0.8, 0, i % 2 == 0 ? hair : light);
            s.block(x, 7.0, -4.85, 0.4, 0.6, 0.3, shine).straight();
        }
        for (int side = -1; side <= 1; side += 2) {
            s.lobe(side * 4.25, 7.4, 3.4, -3.6, 0.9, 1.2, side * 0.1, side > 0 ? light : hair);
            brow(s, side, 5.55, 1.7, 0.45, hair, 6);
        }
        s.lit(false);
        for (int side = -1; side <= 1; side += 2) {
            s.lock(side * 4.6, 7.6, -2.2, 0.9, 3.0, 2.0, 0, 0, side * 2, light).lock(side * 4.5, 7.6, 1.8, 1.0, 4.6, 2.4, 0, 0, side * 2, hair)
                    .lock(side * 4.4, 7.6, 3.6, 1.0, 5.4, 2.0, 0, 0, side * 2, light);
        }
        nape(s, 5.4, hair, light);
        s.turned(-3, 0, 4, 0, 8, 0);
        Crowns.on(s, "hat_straw", 0.35, 0, 1.13);
        s.straight();
        return of(skin, s);
    }
}
