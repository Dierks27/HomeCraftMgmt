package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.pack.DressArt.Tex;

import java.util.ArrayList;
import java.util.List;

import static com.dierks.homecraft.pack.DressArt.GOLD;
import static com.dierks.homecraft.pack.DressArt.GOLD_LIGHT;
import static com.dierks.homecraft.pack.DressArt.RAINBOW;
import static com.dierks.homecraft.pack.DressArt.WHITE;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The dresses' real skirts: for each dress a flared box model ({@code hcm:skirt_pink} for {@code dress_pink}) and the
 * same skirt spread over a lap ({@code hcm:skirt_pink_seated}), both in one painted sheet.
 *
 * <p><b>Who sees them.</b> Only a client with CraftBridge Client: it draws the skirt as part of the wearer's body
 * wherever a worn item names the dress's equipment asset. The game itself can only paint a dress on the armour's shape,
 * and that painted dress ({@link DressArt#bodice}, {@link DressArt#skirt}) stays as it is, for everyone else and under
 * the skirt. Nothing on the server uses these models.
 *
 * <p><b>The model's place.</b> The model's middle (8, 8, 8) is the middle of the waist, {@value #WAIST} sixteenths down
 * the body part, right under the painted sash; one model unit is one sixteenth of a block on the player's model (the
 * same as a skin's pixel), up is up the body and north is the front. The client relies on this.
 *
 * <p><b>How it is made.</b> {@value #SIDES} panels stand round the waist in three layers: an overskirt in the dress's
 * colour with its motif on every other panel and a scalloped edge, a paler underskirt below it, and a lace petticoat
 * peeping out at the bottom. Every other panel stands a little proud of its neighbours, which reads as folds. A panel
 * is one thin box turned to lie on the skirt's curve; its edge is cut out of the picture, not of the box.
 */
final class SkirtArt {

    /** How far down the body part (which is 12 high) the model's middle belongs. */
    static final int WAIST = 10;
    /** Panels round the skirt: number 0 is the middle of the front. */
    static final int SIDES = 12;
    /** What a skirt spread over a lap adds to its name. */
    static final String SEATED = "_seated";
    /** The sheet's size: about two texels to one model unit, as fine as the Wardrobe's pictures. */
    static final int SHEET = 64;

    private SkirtArt() {
    }

    /** {@code skirt_pink} for {@code dress_pink}. */
    static String name(String dress) {
        return "skirt_" + dress.substring("dress_".length());
    }

    /** Every model here: each dress's skirt, standing and seated. */
    static List<String> names() {
        List<String> out = new ArrayList<>();
        for (Piece p : DressCatalog.of(Kind.DRESS)) {
            out.add(name(p.id()));
            out.add(name(p.id()) + SEATED);
        }
        return out;
    }

    // ---- the shape ---------------------------------------------------------------------------------------------------

    /** A point of the skirt in model units from the middle of the waist: x to the side, y up, z to the back. */
    record P(double x, double y, double z) {
        P plus(P o, double k) {
            return new P(x + o.x * k, y + o.y * k, z + o.z * k);
        }

        P minus(P o) {
            return plus(o, -1);
        }

        double dot(P o) {
            return x * o.x + y * o.y + z * o.z;
        }

        P cross(P o) {
            return new P(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
        }

        double length() {
            return Math.sqrt(dot(this));
        }

        P unit() {
            double l = length();
            return new P(x / l, y / l, z / l);
        }
    }

    /** One line of a skirt from the waist to the hem at angle {@code a} (0 the front), {@code t} from 0 to 1 down it. */
    interface Bell {
        P at(double a, double t);
    }

    /** A rounded rectangle round the waist: {@code n} 2 is an ellipse, more is squarer. */
    private static P ring(double a, double halfX, double front, double back, double n, double y) {
        double s = Math.sin(a);
        double c = Math.cos(a);
        double x = Math.signum(s) * Math.pow(Math.abs(s), 2 / n) * halfX;
        double z = -Math.signum(c) * Math.pow(Math.abs(c), 2 / n) * (c > 0 ? front : back);
        return new P(x, y, z);
    }

    /** {@code v} along the points {@code at}[i] -> {@code to}[i], straight between them. */
    private static double along(double v, double[] at, double[] to) {
        for (int i = 1; i < at.length; i++) {
            if (v <= at[i]) {
                return to[i - 1] + (to[i] - to[i - 1]) * (v - at[i - 1]) / (at[i] - at[i - 1]);
            }
        }
        return to[to.length - 1];
    }

    /** Where the cloth turns from going out over the hips to going down. */
    private static final double HIP = 0.3;
    private static final double[] T = {0, HIP, 1};

    /** Standing: out quickly over the hips, then down to just over the knee. */
    static P standing(double a, double t) {
        return ring(a, along(t, T, new double[]{4.7, 7.2, 9.8}), along(t, T, new double[]{2.7, 5.6, 8.8}),
                along(t, T, new double[]{2.7, 5.6, 8.8}), along(t, T, new double[]{4, 2.7, 2.5}),
                along(t, T, new double[]{0.2, -3.4, -10.7}));
    }

    /** Seated: over the knees in front, down to the seat at the sides and behind. */
    static P seated(double a, double t) {
        double front = Math.max(0, Math.cos(a));
        double drop = 4.6 - 3.3 * Math.pow(front, 1.5);
        return ring(a, along(t, T, new double[]{4.7, 7.2, 8.6}), along(t, T, new double[]{2.7, 6.2, 11}),
                along(t, T, new double[]{2.7, 5.2, 7.2}), along(t, T, new double[]{4, 3, 2.6}),
                along(t, T, new double[]{1.3, 1.3 - 0.45 * drop, 0.6 - drop}));
    }

    // ---- the sheet ---------------------------------------------------------------------------------------------------
    // Columns of 12 texels, one panel each: the panel with the motif, the plain one, then both again as the lining
    // (darker, seen from under the hem). Rows, top to bottom: the overskirt, the underskirt, the petticoat's lace.

    static final int COL = 12;
    static final int OVER = 0;
    static final int OVER_ROWS = 19;
    static final int UNDER = 20;
    static final int UNDER_ROWS = 16;
    static final int LACE = 37;
    static final int LACE_ROWS = 7;
    /** Two swatches for the bow, 4 x 4 each, at the right of the sheet. */
    static final int BOW_U = 52;

    /** How far up its panel each texel column's edge is cut: a round scallop. */
    private static final int[] SCALLOP = {3, 2, 1, 0, 0, 0, 0, 0, 0, 1, 2, 3};

    /** A colour nearer to white by {@code t} (0 to 1). */
    private static int pale(int rgb, double t) {
        return shade(rgb, 1 + t);
    }

    /** The painted sheet of {@code dress}'s skirt. */
    static int[] sheet(Piece dress) {
        Tex t = new Tex(SHEET, SHEET);
        boolean rainbow = dress.id().equals("dress_rainbow");
        int c = dress.colour();
        int salt = dress.id().hashCode();
        for (int panel = 0; panel < 2; panel++) {
            for (int x = 0; x < COL; x++) {
                int u = panel * COL + x;
                // a fold: lit down the middle of a panel that stands proud, shaded into the seams
                double fold = panel == 0 ? new double[]{0.84, 0.93, 1, 1.05, 1.12, 1.12, 1.07, 1.03, 1, 0.97, 0.9, 0.8}[x]
                        : new double[]{0.72, 0.78, 0.86, 0.93, 0.97, 1, 1, 0.97, 0.92, 0.86, 0.78, 0.72}[x];
                for (int y = 0; y < OVER_ROWS - SCALLOP[x]; y++) {
                    int left = OVER_ROWS - SCALLOP[x] - y; // rows to the edge, this one counted
                    int base = rainbow ? RAINBOW[Math.min(3, y / 5)] : c;
                    double gather = y < 5 && (x + panel) % 3 == 0 ? 0.86 : 1; // the cloth gathered at the waist
                    int col = shade(base, Math.min(fold, 1.3) * gather * (0.93 + 0.07 * y / OVER_ROWS));
                    if (fold > 1 && gather == 1) {
                        col = shade(base, fold);
                    }
                    if (left <= 2) {
                        col = left == 2 ? trim(dress) : shade(trimPale(dress), fold < 0.9 ? 0.93 : 1);
                    }
                    t.set(u, OVER + y, col);
                }
                int under = rainbow ? 0 : underColour(dress);
                for (int y = 0; y < UNDER_ROWS; y++) {
                    int base = rainbow ? RAINBOW[y < 11 ? 4 : 5] : under;
                    int col = shade(base, fold > 1 ? 1 + (fold - 1) * 0.8 : 1 - (1 - fold) * 0.7);
                    if (!rainbow && y > 1 && y < UNDER_ROWS - 4 && x > 0 && x < COL - 1
                            && DressArt.speck(u, y, salt) % 13 == 0) {
                        col = sprinkle(dress);
                    }
                    if (y >= UNDER_ROWS - 2) {
                        col = y == UNDER_ROWS - 2 ? trim(dress) : WHITE;
                    }
                    t.set(u, UNDER + y, col);
                }
                for (int y = 0; y < LACE_ROWS; y++) { // white, a row of little holes, a wavy edge
                    boolean hole = y == LACE_ROWS - 3 && x % 3 == 1;
                    boolean cut = y == LACE_ROWS - 1 && x % 3 == 0;
                    if (!hole && !cut) {
                        t.set(u, LACE + y, shade(WHITE, fold < 0.9 ? 0.88 : fold < 1 ? 0.95 : 1));
                    }
                }
            }
        }
        motif(t, dress, 0, OVER + 8);
        // the lining: the same panels with the light gone, mirrored, as an inside face is
        for (int y = 0; y < SHEET; y++) {
            for (int u = 0; u < 2 * COL; u++) {
                if (t.solid(u, y)) {
                    int panel = u / COL;
                    t.set((2 + panel) * COL + COL - 1 - u % COL, y,
                            shade(y >= LACE ? WHITE : rainbow ? 0xF7D6E6 : pale(c, 0.25), 0.72));
                }
            }
        }
        int bow = dress.accent();
        for (int i = 0; i < 2; i++) {
            t.fill(BOW_U, i * 4, BOW_U + 4, i * 4 + 4, shade(bow, i == 0 ? 0.97 : 0.84));
            t.set(BOW_U, i * 4, shade(bow, i == 0 ? 1.1 : 0.93));
        }
        return t.px;
    }

    private static int underColour(Piece dress) {
        return pale(dress.colour(), 0.45);
    }

    /** The ribbon over a hem: the dress's accent, or a deeper shade of the dress where that is white. */
    private static int trim(Piece dress) {
        return switch (dress.id()) {
            case "dress_pink" -> 0xFF5FA8;
            case "dress_blue" -> 0x4FA3E0;
            default -> dress.accent();
        };
    }

    private static int trimPale(Piece dress) {
        return dress.id().equals("dress_rainbow") ? WHITE : pale(dress.colour(), 0.75);
    }

    private static int sprinkle(Piece dress) {
        return switch (dress.id()) {
            case "dress_pink" -> 0xFF8FC8;
            case "dress_blue" -> WHITE;
            default -> dress.accent();
        };
    }

    /** The dress's own mark on a panel, 12 texels wide, its top row at {@code v}; {@code .} is left as it is. */
    private static void motif(Tex t, Piece dress, int u, int v) {
        String[] art = switch (dress.id()) {
            case "dress_pink" -> new String[]{ // a heart
                    "..ww...ww...", ".wwwwwwwww..", ".wwwwwwwww..", ".wwwwwwwww..", "..wwwwwww...", "...wwwww....",
                    "....www.....", ".....w......"};
            case "dress_blue" -> new String[]{ // a snowflake
                    ".....w......", "..w.www.w...", "...w.w.w....", ".w..www..w..", "wwwwwwwwwww.", ".w..www..w..",
                    "...w.w.w....", "..w.www.w...", ".....w......"};
            case "dress_yellow" -> new String[]{ // a sun
                    ".....o......", ".o.......o..", "...ooooo....", "..oollloo..", "o.olllllo.o.", "..oollloo..",
                    "...ooooo....", ".o.......o..", ".....o......"};
            case "dress_green" -> new String[]{ // a flower
                    "....ppp.....", "....ppp.....", ".pppppppp...", ".pppyyppp...", ".pppyyppp...", ".pppppppp...",
                    "...pgpp.....", "....gpp.....", "....g......."};
            default -> new String[]{ // a star, on the purple and the rainbow dress
                    ".....g......", "....ggg.....", "....glg.....", "ggggglggggg.", ".ggglllggg..", "..gglllgg...",
                    "..ggggggg...", ".ggg...ggg..", ".gg.....gg.."};
        };
        boolean star = dress.id().equals("dress_purple") || dress.id().equals("dress_rainbow");
        for (int y = 0; y < art.length; y++) {
            for (int x = 0; x < art[y].length(); x++) {
                int rgb = switch (art[y].charAt(x)) {
                    case 'w' -> WHITE;
                    case 'o' -> dress.accent();
                    case 'l' -> star ? GOLD_LIGHT : 0xFFB35C;
                    case 'p' -> dress.accent();
                    case 'y' -> 0xFFD84A;
                    case 'g' -> dress.id().equals("dress_rainbow") ? WHITE : star ? GOLD : 0x3E8F3C;
                    default -> -1;
                };
                if (rgb >= 0) {
                    t.set(u + x, v + y, rgb);
                }
            }
        }
    }

    // ---- the model ---------------------------------------------------------------------------------------------------

    /** One layer of the skirt: from {@code t0} to {@code t1} down it, {@code out} proud of it, and its rows of the sheet. */
    private record Tier(double t0, double t1, double out, int v0, int v1) {
    }

    private static final List<Tier> TIERS = List.of(
            new Tier(0, HIP / 2, 0.45, OVER, OVER + 3),
            new Tier(HIP / 2, HIP, 0.45, OVER + 3, OVER + 7),
            new Tier(HIP, 0.74, 0.45, OVER + 7, OVER + OVER_ROWS),
            new Tier(HIP, 0.95, -0.2, UNDER, UNDER + UNDER_ROWS),
            new Tier(0.7, 1.05, -0.75, LACE, LACE + LACE_ROWS));

    private static final double THICK = 0.2;
    /** How far a panel stands proud of, or behind, the skirt's curve: the folds. */
    private static final double PLEAT = 0.28;

    /** The JSON of {@code dress}'s skirt, standing or spread over a lap. */
    static String json(String dress, boolean seated) {
        Bell bell = seated ? SkirtArt::seated : SkirtArt::standing;
        StringBuilder el = new StringBuilder();
        for (Tier tier : TIERS) {
            for (int i = 0; i < SIDES; i++) {
                panel(el, bell, tier, i);
            }
        }
        bow(el, bell);
        String tex = ClubModels.NS + ":block/" + DressArt.DIR + "/" + name(dress);
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"elements\":[" + el + "]}\n";
    }

    private static void panel(StringBuilder el, Bell bell, Tier tier, int i) {
        double step = Math.PI * 2 / SIDES;
        double a = i * step;
        boolean proud = i % 2 == 0;
        P top = mid(bell, a, step, tier.t0());
        P low = mid(bell, a, step, tier.t1());
        P l = bell.at(a - step / 2, tier.t1());
        P r = bell.at(a + step / 2, tier.t1());
        P across = l.minus(r).unit(); // out is across times up
        P up = top.minus(low);
        up = up.plus(across, -up.dot(across));
        double high = up.length();
        up = up.unit();
        P out = across.cross(up);
        if (out.x() * low.x() + out.z() * low.z() < 0) {
            throw new IllegalStateException("a panel inside out");
        }
        // proud at the hem, flush at the waist, where all the panels come out from under the sash
        double shift = tier.out() + (proud ? PLEAT : -PLEAT) + (tier.t1() < HIP ? -0.15 : 0);
        P foot = low.plus(out, shift);
        double wide = r.minus(l).length() + 2 * Math.max(0, shift) * Math.tan(step / 2) + (proud ? 0.7 : 0.4);
        int u = proud ? 0 : COL;
        box(el, foot, across, up, out, wide, high + 0.1, THICK, new String[]{
                "north", uv(u, tier.v0(), u + COL, tier.v1()),
                "south", uv(u + 2 * COL, tier.v0(), u + 3 * COL, tier.v1())});
    }

    private static P mid(Bell bell, double a, double step, double t) {
        P l = bell.at(a - step / 2, t);
        return l.plus(bell.at(a + step / 2, t).minus(l), 0.5);
    }

    /** A bow at the back of the waist: two loops, a knot and two long tails lying on the skirt. */
    private static void bow(StringBuilder el, Bell bell) {
        P x = new P(1, 0, 0);
        P y = new P(0, 1, 0);
        P z = new P(0, 0, 1);
        P at = new P(0, -0.1, 3.7);
        swatch(el, at.plus(z, 0.5), x, y, z, 1.4, 1.6, 0.9, 1);
        for (int side = -1; side <= 1; side += 2) {
            double tilt = Math.toRadians(16 * side);
            P across = new P(Math.cos(tilt), Math.sin(tilt), 0);
            P up = new P(-across.y(), across.x(), 0);
            swatch(el, at.plus(across, 1.9 * side).plus(up, -0.35).plus(z, 0.35), across, up, z, 2.8, 2.3, 0.7, 0);
            // a tail: from the knot down along the back of the overskirt, over the hip and on
            tail(el, bell, side, 0.05, HIP);
            tail(el, bell, side, HIP, 0.64);
        }
    }

    /** A piece of the bow's tail on the back of the skirt, from {@code t0} to {@code t1} down it, leaning outward. */
    private static void tail(StringBuilder el, Bell bell, int side, double t0, double t1) {
        P top = bell.at(Math.PI, t0).plus(new P(side, 0, 0), 0.5 + 1.8 * t0);
        P low = bell.at(Math.PI, t1).plus(new P(side, 0, 0), 0.5 + 1.8 * t1);
        P up = top.minus(low).unit();
        P x = new P(1, 0, 0);
        P across = x.plus(up, -x.dot(up)).unit();
        P out = across.cross(up);
        swatch(el, low.plus(out, 1.15), across, up, out, 1.3, top.minus(low).length() + 0.2, 0.25, side < 0 ? 0 : 1);
    }

    private static void swatch(StringBuilder el, P foot, P across, P up, P out, double w, double h, double thick, int s) {
        List<String> faces = new ArrayList<>();
        for (String f : new String[]{"north", "east", "south", "west", "up", "down"}) {
            faces.add(f);
            faces.add(uv(BOW_U + 0.4, s * 4 + 0.4, BOW_U + 3.6, s * 4 + 3.6));
        }
        box(el, foot, across, up, out, w, h, thick, faces.toArray(new String[0]));
    }

    /** A face's part of the sheet, texels to the 16ths the format counts in. */
    private static String uv(double u0, double v0, double u1, double v1) {
        double k = 16.0 / SHEET;
        return "[" + num(u0 * k) + "," + num(v0 * k) + "," + num(u1 * k) + "," + num(v1 * k) + "]";
    }

    /**
     * A box standing on {@code foot} (the middle of the lower edge of its outer face), {@code w} along {@code across},
     * {@code h} along {@code up}, its outer face, the box's north one, towards {@code out}: written unturned, with the
     * turn about its foot that puts it there.
     */
    private static void box(StringBuilder el, P foot, P across, P up, P out, double w, double h, double thick,
                            String[] faces) {
        // The box's own x, y and z go to -across, up and -out: columns of the turn. The format turns about x, then y,
        // then z.
        P cx = new P(-across.x(), -across.y(), -across.z());
        P cz = new P(-out.x(), -out.y(), -out.z());
        double ry = Math.asin(Math.max(-1, Math.min(1, -cx.z())));
        boolean side = Math.abs(cx.z()) > 0.9999; // a quarter turn about y: the other two turns are one
        double rx = side ? Math.atan2(-Math.signum(cx.z()) * up.x(), -Math.signum(cx.z()) * cz.x())
                : Math.atan2(up.z(), cz.z());
        double rz = side ? 0 : Math.atan2(cx.y(), cx.x());
        double x = 8 + foot.x();
        double y = 8 + foot.y();
        double z = 8 + foot.z();
        StringBuilder f = new StringBuilder();
        for (int i = 0; i < faces.length; i += 2) {
            f.append(i == 0 ? "" : ",").append('"').append(faces[i]).append("\":{\"uv\":").append(faces[i + 1])
                    .append(",\"texture\":\"#s\"}");
        }
        el.append(el.length() == 0 ? "" : ",").append("{\"from\":[").append(num(x - w / 2)).append(',').append(num(y))
                .append(',').append(num(z)).append("],\"to\":[").append(num(x + w / 2)).append(',').append(num(y + h))
                .append(',').append(num(z + thick)).append("],\"rotation\":{\"origin\":[").append(num(x)).append(',')
                .append(num(y)).append(',').append(num(z)).append("],\"x\":").append(num(Math.toDegrees(rx)))
                .append(",\"y\":").append(num(Math.toDegrees(ry))).append(",\"z\":").append(num(Math.toDegrees(rz)))
                .append("},\"faces\":{").append(f).append("}}");
    }

    private static String num(double d) {
        double r = Math.round(d * 100) / 100.0;
        return r == Math.rint(r) ? Integer.toString((int) r) : Double.toString(r);
    }
}
