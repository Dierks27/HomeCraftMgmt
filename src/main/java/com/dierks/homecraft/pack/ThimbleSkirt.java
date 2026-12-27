package com.dierks.homecraft.pack;

import com.dierks.homecraft.pack.DressArt.Tex;
import com.dierks.homecraft.pack.SkirtArt.Bell;
import com.dierks.homecraft.pack.SkirtArt.P;

import static com.dierks.homecraft.pack.Paint.shade;

/**
 * Lady Thimble's skirt, for a client with CraftBridge Client: the Wardrobe's bell ({@link SkirtArt}), its twelve panels in
 * folds, in a cut of its own. A violet overskirt opens before her in a soft curve, edged with cream lace, over a rose one; a
 * lace petticoat peeps out below. Each panel has a column of its own on the sheet, so the curve goes on from one to the next.
 */
final class ThimbleSkirt {

    private static final int W = 256;
    private static final int H = 128;
    private static final int COL = SkirtArt.COL;
    private static final int SIDES = SkirtArt.SIDES;
    /** How much further than its own part a panel reaches behind, or over, its neighbours. */
    private static final double LAP = 0.75;
    private static final double THICK = 0.12;

    /**
     * A layer: how far out of the bell it is, how deep its folds, where it bends from its top to its hem, where its rows begin
     * on the sheet and how many they are, and how many panels to each side of the front's middle it has.
     */
    private record Layer(double out, double pleat, double[] t, int row, int rows, int wide) {
        double top() {
            return t[0];
        }

        double hem() {
            return t[t.length - 1];
        }

        double at(double part) {
            return top() + (hem() - top()) * part;
        }

        double row(double at) {
            return row + (at - top()) / (hem() - top()) * rows;
        }
    }

    private static final Layer OVER = new Layer(0.45, 0.3, new double[]{0, 0.13, 0.3, 0.74, 0.94}, 0, 36, SIDES);
    private static final Layer ROSE = new Layer(-0.35, 0.14, new double[]{0.02, 0.13, 0.3, 0.74, 0.985}, 40, 36, 2);
    private static final Layer LACE = new Layer(-0.75, 0.12, new double[]{0.86, 1.06}, 80, 8, SIDES);
    private static final Layer[] LAYERS = {OVER, ROSE, LACE};
    /** The rows of the overskirt's inside, seen from under the hem and where it is open. */
    private static final int LINING = 90;
    /** The column of plain violet, for the skirt's own top and what lies under it on a lap. */
    private static final int PLAIN = 13 * COL;

    private ThimbleSkirt() {
    }

    /** Which panel this is, counted from the front's middle: to her left below 0. */
    private static int from(int i) {
        return i > SIDES / 2 ? i - SIDES : i;
    }

    private static double part(int i, double t, double out) {
        return SkirtArt.STANDING.corner(i, t, out).minus(SkirtArt.STANDING.corner(i + 1, t, out)).length();
    }

    /** Half as wide as the overskirt is open, in panels: closed at her waist, a wide round sweep at the hem. */
    static double open(double t) {
        double round = Math.max(0, (t - 0.62) / 0.32);
        return 0.1 + 1.25 * Math.pow(t, 1.35) + 0.75 * round * round;
    }

    static byte[] png(int silk, int rose, int cream) {
        Tex sheet = new Tex(W, H);
        for (Layer layer : LAYERS) {
            for (int i = 0; i < SIDES; i++) {
                double hem = part(i, layer.hem(), layer.out) + LAP;
                // the game draws what looks to a side at half its colour: a lighter silk there, or she has a dark skirt beside a light one
                int side = Math.abs(from(i));
                int violet = FaceArt.mix(silk, 0xE2B6FF, side > 1 && side < 5 ? 0.8 : 0);
                for (int y = 0; y < layer.rows; y++) {
                    double t = layer.at((y + 0.5) / layer.rows);
                    double own = part(i, t, layer.out);
                    for (int x = 0; x < COL; x++) {
                        double s = (x + 0.5 - COL / 2.0) / COL * hem;
                        if (Math.abs(s) > (own + LAP) / 2 + 0.05) {
                            continue; // a panel is narrow at the waist
                        }
                        double q = Math.abs(from(i) - s / own);
                        int rgb = dot(layer, i, x, y, t, (q - open(t)) * own, violet, rose, cream);
                        if (rgb >= 0) {
                            sheet.set(i * COL + x, layer.row + y, rgb);
                        }
                    }
                }
            }
        }
        for (int y = 0; y < OVER.rows; y++) { // each panel's inside: its mirror image with the light gone
            for (int x = 0; x < SIDES * COL; x++) {
                if (sheet.solid(x, y)) {
                    sheet.set(x / COL * COL + COL - 1 - x % COL, LINING + y, shade(silk, 0.74));
                }
            }
        }
        sheet.fill(PLAIN, 0, PLAIN + 16, 16, shade(silk, 0.88));
        return DressArt.png(sheet.px, W, H);
    }

    /** One dot of a layer, or -1; {@code past}: how far it is from the overskirt's edge, below 0 in the opening. */
    private static int dot(Layer layer, int i, int x, int y, double t, double past, int violet, int rose, int cream) {
        int in = Math.min(x, COL - 1 - x);
        boolean proud = i % 2 == 0;
        double fold = proud ? 0.92 + 0.02 * in : 0.84 + 0.02 * in;
        int left = layer.rows - y; // rows to the hem, this one counted
        // gathered at the waist: fine creases that run out over the hips
        double gather = in % 3 == 1 && t < 0.34 - in * 0.02 ? 0.86 + 0.4 * t : 1;
        if (layer == OVER) {
            int scallop = x % 8 == 0 || x % 8 == 7 ? 1 : 0;
            if (past < 0 || left <= scallop) {
                return -1;
            }
            double edge = Math.min(past * 3.2, left - scallop - 1);
            if (edge < 1) {
                return shade(cream, fold + 0.06);
            }
            if (edge < 2) {
                return shade((x + y) % 2 == 0 ? cream : FaceArt.mix(cream, violet, 0.45), fold + 0.04);
            }
            return shade(violet, (edge < 3 ? 0.9 : 1) * fold * gather * (1.02 + 0.05 * t));
        }
        if (layer == ROSE) {
            if (past > 1.6) {
                return -1; // well under the other
            }
            int scallop = x % 8 == 0 || x % 8 == 7 ? 1 : 0;
            return left <= scallop ? -1 : shade(rose, (left < 3 ? 0.92 : 1) * (past > -0.6 ? 0.9 : 1) * fold * gather);
        }
        boolean dot = left == 3 && in % 4 == 2;
        return left == 1 && x % 4 == 0 ? -1 : shade(cream, (fold + 0.05) * (dot ? 0.86 : 1));
    }

    /** The box model, its sheet at {@code tex}: standing, or spread over a lap. */
    static String json(String tex, boolean seated) {
        Bell bell = seated ? SkirtArt.SEATED_BELL : SkirtArt.STANDING;
        StringBuilder el = new StringBuilder();
        for (Layer layer : LAYERS) {
            for (int i = 0; i < SIDES; i++) {
                if (Math.abs(from(i)) <= layer.wide) {
                    for (int k = 1; k < layer.t.length; k++) {
                        panel(el, bell, layer, i, k);
                    }
                }
            }
        }
        plain(el, 4.9, -2.8, -1.55, -2.9, 2.9);
        if (seated) { // cloth in under the folds, over the saddle and the legs
            plain(el, 6.7, -5.2, -2.95, -4, 7);
            plain(el, 6.6, -4.6, -0.4, -8.4, -3.5);
        }
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"elements\":[" + el + "]}\n";
    }

    private static void panel(StringBuilder el, Bell bell, Layer layer, int i, int k) {
        double shift = layer.out + (i % 2 == 0 ? layer.pleat : -layer.pleat);
        P top = bell.middle(i, layer.t[k - 1], shift);
        P low = bell.middle(i, layer.t[k], shift);
        P across = bell.corner(i, layer.t[k], shift).minus(bell.corner(i + 1, layer.t[k], shift));
        double wide = across.length() + LAP;
        across = across.unit(); // out is across times up
        P up = top.minus(low);
        up = up.plus(across, -up.dot(across));
        double high = up.length();
        up = up.unit();
        P out = across.cross(up);
        double half = COL / 2.0 * Math.min(1, (part(i, layer.t[k], layer.out) + LAP) / (part(i, layer.hem(), layer.out) + LAP));
        double v0 = layer.row(layer.t[k - 1]);
        double v1 = layer.row(layer.t[k]);
        double u = i * COL + COL / 2.0;
        double in = layer == OVER ? LINING : 0; // the others are seen through: the petticoat's inside is as white as it is
        SkirtArt.box(el, low, across, up, out, wide, high, THICK, new String[]{"north", uv(u - half, v0, u + half, v1),
                "south", uv(u - half, in + v0, u + half, in + v1)});
    }

    /** A box of plain cloth under the skirt. */
    private static void plain(StringBuilder el, double halfX, double low, double high, double front, double back) {
        String cloth = uv(PLAIN + 4, 4, PLAIN + 12, 12);
        String[] all = {"north", cloth, "east", cloth, "south", cloth, "west", cloth, "up", cloth, "down", cloth};
        SkirtArt.box(el, new P(0, low, front), new P(-1, 0, 0), new P(0, 1, 0), new P(0, 0, -1), 2 * halfX, high - low,
                back - front, all);
    }

    private static String uv(double u0, double v0, double u1, double v1) {
        return String.format(java.util.Locale.ROOT, "[%.3f,%.3f,%.3f,%.3f]", u0 * 16 / W, v0 * 16 / H, u1 * 16 / W, v1 * 16 / H);
    }
}
