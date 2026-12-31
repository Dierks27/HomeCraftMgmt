package com.dierks.homecraft.pack;

import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.EmoteStills;
import com.dierks.homecraft.emote.Pose;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.emote.Pose.Place;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.AngelArt.Side;
import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.EmoteArt.Wrap;
import com.dierks.homecraft.pack.Paint.Shape;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.people.Regulars;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Draws somebody of ours in a pose, without the game: the pictures of the emotes' screen. Every dot of the skin is a little
 * square, the far ones first. Pip does each move; Wren holds up the other hand, and Lady Thimble curtsies.
 */
final class EmotePainter {

    /** A picture's width and height. */
    static final int DOTS = 64;
    /** Each of its dots is this many by this many while it is drawn, for soft edges. */
    private static final int FINE = 4;
    private static final int N = DOTS * FINE;

    /**
     * How a move is shown.
     *
     * @param tick   its best moment
     * @param yaw    how far Pip is turned to his left
     * @param scale  how big a pixel of his is (of {@value #N} fine dots)
     * @param under  how far his feet are under the lower edge
     * @param aside  how far he stands from the middle, to the picture's right
     * @param apart  how far the other one stands off, in pixels, or 0: he is alone
     * @param ground the colour behind him
     */
    private record Shot(double tick, double yaw, double scale, double under, double aside, double apart, int ground) {
    }

    private static Shot shot(Emote e) {
        return switch (e) {
            case FLEX -> new Shot(20, 0, 9.5, 90, 0, 0, 0xF2C14E);
            case CHEER -> new Shot(13, 0, 6.8, -10, 0, 0, 0xF27C5E);
            case KISS -> new Shot(24, 38, 9, 84, -34, 0, 0xF49AC2);
            case WAVE -> new Shot(12, 0, 9, 75, 0, 0, 0x7FC4F0);
            case CLAP -> new Shot(10, 0, 9.5, 85, 0, 0, 0xB5D86B);
            case BOW -> new Shot(15, 42, 7, -22, -8, 0, 0xC7A4E8);
            case CURTSY -> new Shot(26, 0, 8, 14, 0, 0, 0xA9E3BE);
            case TWIRL -> new Shot(14, -125, 6.4, -30, 0, 0, 0xF7A8D8);
            case DANCE -> new Shot(51, 0, 7.2, -14, 0, 0, 0x8ED6C4);
            case LAUGH -> new Shot(8, 16, 10.5, 118, -6, 0, 0xF6D56A);
            case FIVE -> new Shot(12, 80, 8, 50, 0, 20, 0xF29E4C);
            case HUG -> new Shot(26, 75, 8.4, 66, 0, 9, 0xF58FA0);
            default -> throw new IllegalArgumentException(e + " has no picture");
        };
    }

    private EmotePainter() {
    }

    /** One square on the picture: its four corners, how near it is, its colour. */
    private record Square(double[] x, double[] y, double near, int rgb) {
    }

    /** The picture of a move: {@value #DOTS} by {@value #DOTS}, ARGB. */
    static int[] picture(Emote e) {
        Shot s = shot(e);
        int[] fine = new int[N * N];
        Shape card = Paint.round(2, 2, N - 2, N - 2, 20);
        fill(fine, card, card, s.ground());
        List<Square> all = new ArrayList<>();
        Pose pose = EmoteStills.at(e, s.tick());
        double feet = N + s.under();
        // looked at a little from above; but she bows her head, and it is her face one is to see
        put(all, e == Emote.CURTSY ? People.THIMBLE : Regulars.PIP, pose, s.yaw(), e == Emote.CURTSY ? -8 : 8, N / 2.0 + s.aside(), feet, s.scale(),
                s.apart() / 2, 0, e == Emote.LAUGH || e == Emote.CHEER || e == Emote.DANCE);
        if (s.apart() > 0) {
            put(all, Regulars.WREN, pose, s.yaw(), 8, N / 2.0 + s.aside(), feet, s.scale(), -s.apart() / 2, 180, false);
        }
        if (e == Emote.TWIRL) {
            swirl(fine, card, N / 2.0, 206, 98, 28);
        }
        draw(fine, card, all);
        extras(fine, card, e);
        return small(fine);
    }

    /** The heart that flies: half as many dots, pink with a white edge and a glint. */
    static int[] heart() {
        int[] fine = new int[N * N];
        Shape all = (x, y) -> true;
        fill(fine, all, heart(N / 2.0, N / 2.0, 104), WHITE);
        fill(fine, all, heart(N / 2.0, N / 2.0, 90), 0xE02458);
        fill(fine, all, heart(N / 2.0 - 5, N / 2.0 - 6, 80), PINK);
        fill(fine, all, Paint.ellipse(92, 86, 20, 13), 0xFFC4D6);
        int[] big = small(fine);
        int n = DOTS / 2;
        int[] out = new int[n * n];
        for (int i = 0; i < out.length; i++) { // no half-clear edge: it stands before anything
            int c = big[i / n * 2 * DOTS + i % n * 2];
            out[i] = c >>> 24 < 128 ? 0 : 0xFF000000 | c;
        }
        return out;
    }

    // ---- the body ------------------------------------------------------------------------------------------------------

    /**
     * Put every dot of somebody into the picture.
     *
     * @param back how far back they stand (pixels), {@code turn} which way round
     * @param glad with their eyes shut and their mouth open for laughing
     */
    static void put(List<Square> all, Person who, Pose pose, double yaw, double pitch, double cx, double cy, double scale,
                    double back, double turn, boolean glad) {
        PeopleArt.Made made = PeopleArt.made(who);
        Quaternionf own = new Quaternionf().rotateY((float) Math.toRadians(turn));
        Quaternionf view = new Quaternionf().rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(180 + yaw));
        Vector3f sun = new Vector3f(0.25f, 0.75f, 0.6f);
        if (who.both()) {
            sculpted(all, made, pose, own, back, view, sun, cx, cy, scale);
        }
        pose.parts(who.slim()).forEach((part, place) -> {
            if (who.both() && part.name().matches("(ARM|FORE)_.")) {
                return; // models, as above
            }
            Limb l = EmoteArt.limb(part, who.slim());
            double x0 = l.x;
            double x1 = x0 + l.wide;
            double y0 = l.y;
            double y1 = y0 + l.high;
            double z0 = l.z;
            double z1 = z0 + l.deep;
            double h = 1.0 / SkinCanvas.K;
            for (Side side : Side.values()) {
                boolean lid = side == Side.TOP || side == Side.BOTTOM;
                int wide = side == Side.RIGHT || side == Side.LEFT ? l.deep : l.wide;
                int high = lid ? l.deep : l.high;
                for (double v = 0; v < high; v += h) {
                    for (double u = 0; u < wide; u += h) {
                        double a = u + h;
                        double b = v + h;
                        double[][] c = switch (side) {
                            case FRONT -> new double[][]{{x1 - u, y1 - v, z0}, {x1 - a, y1 - v, z0}, {x1 - a, y1 - b, z0}, {x1 - u, y1 - b, z0}};
                            case BACK -> new double[][]{{x0 + u, y1 - v, z1}, {x0 + a, y1 - v, z1}, {x0 + a, y1 - b, z1}, {x0 + u, y1 - b, z1}};
                            case RIGHT -> new double[][]{{x1, y1 - v, z1 - u}, {x1, y1 - v, z1 - a}, {x1, y1 - b, z1 - a}, {x1, y1 - b, z1 - u}};
                            case LEFT -> new double[][]{{x0, y1 - v, z0 + u}, {x0, y1 - v, z0 + a}, {x0, y1 - b, z0 + a}, {x0, y1 - b, z0 + u}};
                            case TOP -> new double[][]{{x1 - u, y1, z1 - v}, {x1 - a, y1, z1 - v}, {x1 - a, y1, z1 - b}, {x1 - u, y1, z1 - b}};
                            case BOTTOM -> new double[][]{{x1 - u, y0, z1 - v}, {x1 - a, y0, z1 - v}, {x1 - a, y0, z1 - b}, {x1 - u, y0, z1 - b}};
                        };
                        int rgb = colour(made, who, part, l, side, u + h / 2, v + h / 2);
                        if (glad && part == Part.HEAD && side == Side.FRONT) {
                            rgb = glad(rgb, made.skin().t, (int) (u * SkinCanvas.K), (int) (v * SkinCanvas.K));
                        }
                        all.add(square(c, place, own, back, view, sun, cx, cy, scale, rgb));
                    }
                }
            }
        });
    }

    /** Pip's face when he laughs, on the finer dots it is painted with: two arches for eyes, and a big mouth. */
    private static final String[] GLAD = {
            "................", "................", "................", "................",
            "................", "................", "................", "................",
            "...##......##...", "..#ss#....#ss#..", "................", "....mwwwwwwm....",
            "....mmmmmmmm....", "....smmttmms....", ".....smttms.....", "................"};

    private static int glad(int rgb, Tex skin, int x, int y) {
        int cheek = skin.px[(8 + 5) * SkinCanvas.K * skin.w + (8 + 1) * SkinCanvas.K + 1] & 0xFFFFFF;
        boolean eye = (y == 8 || y == 9) && (x >= 2 && x <= 5 || x >= 10 && x <= 13);
        return switch (GLAD[y].charAt(x)) {
            case '#' -> 0x2A1A14;
            case 'm' -> 0x5E1620;
            case 'w' -> 0xFFFFFF;
            case 't' -> 0xE0606C;
            case 's' -> cheek;
            default -> eye ? cheek : rgb;
        };
    }

    /** What of Lady Thimble is models: hair and wreath, gown, sleeves, hands; as {@code emote.Body} hangs them on her. */
    private static void sculpted(List<Square> all, PeopleArt.Made made, Pose pose, Quaternionf own, double back, Quaternionf view,
                                 Vector3f sun, double cx, double cy, double scale) {
        Map<Part, Place> parts = pose.parts(true);
        Place body = parts.get(Part.BODY);
        List<Map.Entry<Sculpt, Place>> hung = new ArrayList<>(List.of(Map.entry(made.head(), parts.get(Part.HEAD)),
                Map.entry(ThimbleArt.body(false), Pose.waist(body)), Map.entry(ThimbleGown.skirt(), pose.skirt(body))));
        for (boolean right : new boolean[]{true, false}) {
            Place arm = parts.get(right ? Part.ARM_R : Part.ARM_L);
            hung.add(Map.entry(ThimbleGown.upper(right), arm));
            hung.add(Map.entry(ThimbleGown.puff(right, false), arm));
            hung.add(Map.entry(ThimbleGown.fore(false), parts.get(right ? Part.FORE_R : Part.FORE_L)));
        }
        for (Map.Entry<Sculpt, Place> h : hung) {
            for (Sculpt.Dot d : h.getKey().dots()) {
                Square q = square(d.at(), h.getValue(), own, back, view, sun, cx, cy, scale, d.rgb());
                double round = 0; // its back isn't drawn
                for (int i = 0; i < 4; i++) {
                    round += q.x[i] * q.y[(i + 1) % 4] - q.x[(i + 1) % 4] * q.y[i];
                }
                if (round > 0) {
                    all.add(d.lit() ? new Square(q.x, q.y, q.near, d.rgb()) : q);
                }
            }
        }
    }

    private static Square square(double[][] corners, Place place, Quaternionf own, double back, Quaternionf view, Vector3f sun,
                                 double cx, double cy, double scale, int rgb) {
        double[] x = new double[4];
        double[] y = new double[4];
        double near = 0;
        Vector3f[] at = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            Vector3f p = new Vector3f((float) corners[i][0], (float) corners[i][1], (float) corners[i][2]).mul(place.big());
            place.turn().transform(p).add(place.at());
            own.transform(p).add(0, 0, (float) back);
            view.transform(p);
            at[i] = p;
            x[i] = cx + p.x * scale;
            y[i] = cy - p.y * scale;
            near += p.z;
        }
        Vector3f out = new Vector3f(at[1]).sub(at[0]).cross(new Vector3f(at[3]).sub(at[0])).normalize();
        return new Square(x, y, near, Paint.shade(rgb, 0.62 + 0.38 * Math.abs(out.dot(sun))));
    }

    /** The colour of a place on somebody: their skin, its second layer, and their clothes. */
    private static int colour(PeopleArt.Made made, Person who, Part part, Limb l, Side side, double u, double v) {
        double row = v + l.from;
        Side from = side;
        if (l.whole != null && side == (l.from == 0 ? Side.BOTTOM : Side.TOP)) { // where it is cut: as beside it
            from = Side.FRONT;
            row = 5;
        } else if (side == Side.TOP || side == Side.BOTTOM) {
            row = v;
        }
        int c = 0x808080;
        c = over(c, made.skin().t, EmoteArt.skin(part, who.slim(), false), l, from, u, row);
        c = over(c, made.skin().t, EmoteArt.skin(part, who.slim(), true), l, from, u, row);
        if (part != Part.HEAD) {
            boolean leg = part.name().startsWith("LEG") || part.name().startsWith("SHIN");
            if (leg || part == Part.BODY) {
                c = over(c, layer(made, "humanoid_leggings", who.legs()), EmoteArt.armour(part), l, from, u, row);
            }
            if (!leg) {
                c = over(c, layer(made, "humanoid", who.chest()), EmoteArt.armour(part), l, from, u, row);
            } else {
                c = over(c, layer(made, "humanoid", who.feet()), EmoteArt.armour(part), l, from, u, row);
            }
        }
        return c;
    }

    private static Tex layer(PeopleArt.Made made, String layer, String asset) {
        return asset == null ? null : made.layers().get(layer + "/" + asset);
    }

    private static int over(int under, Tex t, Wrap w, Limb l, Side side, double u, double row) {
        if (t == null) {
            return under;
        }
        int d = l.deep;
        boolean flank = side == Side.RIGHT || side == Side.LEFT;
        double x = flank ? u : u * w.wide() / l.wide;
        Side s = side;
        if (w.mirrored()) {
            x = (flank ? d : w.wide()) - x;
            s = side == Side.RIGHT ? Side.LEFT : side == Side.LEFT ? Side.RIGHT : side;
        }
        double px = w.u() + switch (s) {
            case RIGHT -> x;
            case FRONT, TOP -> d + x;
            case LEFT, BOTTOM -> d + w.wide() + x;
            case BACK -> 2 * d + w.wide() + x;
        };
        double py = w.v() + (s == Side.TOP || s == Side.BOTTOM ? row : d + row);
        double k = t.w / 64.0;
        int i = (int) (py * k) * t.w + (int) (px * k);
        return i < 0 || i >= t.px.length || t.px[i] >>> 24 < 128 ? under : t.px[i] & 0xFFFFFF;
    }

    // ---- onto the picture ----------------------------------------------------------------------------------------------

    private static void draw(int[] fine, Shape card, List<Square> all) {
        all.sort(Comparator.comparingDouble(Square::near));
        for (Square q : all) {
            double x0 = N;
            double x1 = 0;
            double y0 = N;
            double y1 = 0;
            for (int i = 0; i < 4; i++) {
                x0 = Math.min(x0, q.x[i]);
                x1 = Math.max(x1, q.x[i]);
                y0 = Math.min(y0, q.y[i]);
                y1 = Math.max(y1, q.y[i]);
            }
            for (int y = Math.max(0, (int) y0 - 1); y <= Math.min(N - 1, y1 + 1); y++) {
                for (int x = Math.max(0, (int) x0 - 1); x <= Math.min(N - 1, x1 + 1); x++) {
                    if (card.in(x + 0.5, y + 0.5) && in(q, x + 0.5, y + 0.5)) {
                        fine[y * N + x] = 0xFF000000 | q.rgb;
                    }
                }
            }
        }
    }

    /** Whether a dot is in a square, or so near its edge that a gap between two would show. */
    private static boolean in(Square q, double x, double y) {
        double least = Double.MAX_VALUE;
        double most = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            double ex = q.x[j] - q.x[i];
            double ey = q.y[j] - q.y[i];
            double far = (ex * (y - q.y[i]) - ey * (x - q.x[i])) / Math.max(0.05, Math.hypot(ex, ey));
            least = Math.min(least, far);
            most = Math.max(most, far);
        }
        return least > -0.5 || most < 0.5;
    }

    private static void fill(int[] fine, Shape card, Shape s, int rgb) {
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (s.in(x + 0.5, y + 0.5) && card.in(x + 0.5, y + 0.5)) {
                    fine[y * N + x] = 0xFF000000 | rgb;
                }
            }
        }
    }

    private static int[] small(int[] fine) {
        int[] out = new int[DOTS * DOTS];
        for (int j = 0; j < DOTS; j++) {
            for (int i = 0; i < DOTS; i++) {
                int a = 0;
                int r = 0;
                int g = 0;
                int b = 0;
                for (int k = 0; k < FINE * FINE; k++) {
                    int c = fine[(j * FINE + k / FINE) * N + i * FINE + k % FINE];
                    if (c >>> 24 != 0) {
                        a++;
                        r += c >> 16 & 255;
                        g += c >> 8 & 255;
                        b += c & 255;
                    }
                }
                out[j * DOTS + i] = a == 0 ? 0 : a * 255 / (FINE * FINE) << 24 | r / a << 16 | g / a << 8 | b / a;
            }
        }
        return out;
    }

    // ---- hearts, notes, stars ------------------------------------------------------------------------------------------

    private static final int PINK = 0xFF3D6E;
    private static final int INK = 0x4A3A8C;
    private static final int WHITE = 0xFFFFFF;

    private static void extras(int[] f, Shape card, Emote e) {
        switch (e) {
            case FLEX -> {
                burst(f, card, 34, 40, 1);
                burst(f, card, 222, 40, 1);
            }
            case KISS -> {
                heart(f, card, 204, 92, 36);
                heart(f, card, 222, 34, 18);
            }
            case HUG -> heart(f, card, 128, 36, 26);
            case CLAP -> { // the hands come together, and it bangs
                burst(f, card, 38, 212, 0.9);
                burst(f, card, 218, 212, 0.9);
            }
            case BOW -> curtain(f, card); // on a stage
            case CURTSY -> {
                burst(f, card, 42, 60, 0.8);
                burst(f, card, 214, 60, 0.8);
            }
            case FIVE -> burst(f, card, 128, 42, 1.3);
            case DANCE -> {
                note(f, card, 26, 70);
                note(f, card, 212, 52);
            }
            case WAVE -> { // the hand goes to and fro
                arc(f, card, 58, 62, 40);
                arc(f, card, 58, 62, 56);
            }
            case CHEER -> {
                burst(f, card, 30, 110, 0.8);
                burst(f, card, 226, 110, 0.8);
            }
            case LAUGH -> { // ha, ha: three strokes from the mouth
                for (int side = -1; side <= 1; side += 2) {
                    double x = 122 + side * 82;
                    fill(f, card, Paint.line(x, 60, x + side * 26, 46, 9).or(Paint.line(x + side * 4, 86, x + side * 34, 84, 9))
                            .or(Paint.line(x, 112, x + side * 28, 124, 9)), WHITE);
                }
            }
            default -> {
                // nothing
            }
        }
    }

    private static void curtain(int[] f, Shape card) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                double wide = 13;
                double x = side == 0 ? i * wide : N - (i + 1) * wide;
                double low = 250 - 26 * i;
                fill(f, card, (px, py) -> px >= x && px < x + wide && py < low, i % 2 == 0 ? 0xB8203A : 0xD83A52);
            }
        }
        for (int i = 0; i < 5; i++) {
            fill(f, card, Paint.ellipse(26 + i * 51, 0, 27, 34), i % 2 == 0 ? 0xD83A52 : 0xB8203A);
        }
        fill(f, card, (px, py) -> py < 9, 0xF2C14E);
    }

    private static Shape heart(double cx, double cy, double r) {
        double k = r * 0.86;
        return (px, py) -> {
            double x = (px - cx) / k;
            double y = -(py - cy) / k + 0.12;
            double q = x * x + y * y - 1;
            return q * q * q - x * x * y * y * y < 0;
        };
    }

    private static void heart(int[] f, Shape card, double x, double y, double r) {
        fill(f, card, heart(x, y, r + 6), WHITE);
        fill(f, card, heart(x, y, r), PINK);
    }

    private static void note(int[] f, Shape card, double x, double y) {
        for (int i = 0; i < 2; i++) {
            double w = i == 0 ? 15 : 7;
            double r = i == 0 ? 15 : 11;
            Shape s = Paint.line(x + 10, y, x + 10, y - 34, w).or(Paint.line(x + 10, y - 34, x + 26, y - 26, w))
                    .or(Paint.ellipse(x, y + 2, r, r - 2));
            fill(f, card, s, i == 0 ? WHITE : INK);
        }
    }

    private static void burst(int[] f, Shape card, double x, double y, double k) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            fill(f, card, Paint.line(x + Math.cos(a) * 13 * k, y + Math.sin(a) * 13 * k, x + Math.cos(a) * 26 * k,
                    y + Math.sin(a) * 26 * k, 8 * k), WHITE);
        }
    }

    /** Round and round: two arrows chase each other round the feet. */
    private static void swirl(int[] f, Shape card, double x, double y, double wide, double high) {
        for (int half = 0; half < 2; half++) {
            double[] last = null;
            for (int i = 0; i <= 24; i++) { // against the clock, seen from above: from the back round to the front
                double a = Math.toRadians(half * 180 + 160 - i * 5.2);
                double[] at = {x + Math.cos(a) * wide, y + Math.sin(a) * high};
                if (last != null) {
                    fill(f, card, Paint.line(last[0], last[1], at[0], at[1], 10), WHITE);
                }
                if (i == 24) {
                    double dx = at[0] - last[0];
                    double dy = at[1] - last[1];
                    double n = Math.hypot(dx, dy);
                    dx *= 24 / n;
                    dy *= 24 / n;
                    fill(f, card, Paint.poly(at[0] - dy * 0.7, at[1] + dx * 0.7, at[0] + dy * 0.7, at[1] - dx * 0.7,
                            at[0] + dx, at[1] + dy), WHITE);
                }
                last = at;
            }
        }
    }

    /** A piece of a ring over a waving hand. */
    private static void arc(int[] f, Shape card, double x, double y, double r) {
        Shape s = (px, py) -> {
            double a = Math.toDegrees(Math.atan2(py - y, px - x));
            return Math.abs(Math.hypot(px - x, py - y) - r) < 4 && a > -170 && a < -115;
        };
        fill(f, card, s, WHITE);
    }
}
