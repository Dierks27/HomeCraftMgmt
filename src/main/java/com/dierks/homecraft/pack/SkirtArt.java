package com.dierks.homecraft.pack;

import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.dressup.WardrobePage;
import com.dierks.homecraft.pack.DressArt.Tex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.dierks.homecraft.pack.DressArt.GOLD;
import static com.dierks.homecraft.pack.DressArt.GOLD_LIGHT;
import static com.dierks.homecraft.pack.DressArt.RAINBOW;
import static com.dierks.homecraft.pack.DressArt.WHITE;
import static com.dierks.homecraft.pack.Paint.shade;

/**
 * The dresses' real skirts: for each dress a flared box model ({@code hcm:skirt_pink} for {@code dress_pink}), the same
 * skirt spread over a lap ({@code hcm:skirt_pink_seated}), and the waistband with its bow that goes with either
 * ({@code hcm:skirt_pink_waist}), all in one painted sheet.
 *
 * <p><b>Who sees them.</b> Only a client with CraftBridge Client: it draws the skirt as part of the wearer's body
 * wherever a worn item names the dress's equipment asset. The game itself can only paint a dress on the armour's shape,
 * and that painted dress ({@link DressArt#bodice}, {@link DressArt#skirt}) stays as it is, for everyone else and under
 * the skirt. Nothing on the server uses these models.
 *
 * <p><b>The model's place.</b> The model's middle (8, 8, 8) is the middle of the waist, {@value #WAIST} sixteenths down
 * the body part, at the painted sash; one model unit is one sixteenth of a block on the player's model (the same as a
 * skin's pixel), up is up the body and north is the front. The client relies on this.
 *
 * <p><b>How it is made.</b> The waistband lies over the painted sash, with a bow at the back. It is a model of its own
 * because it sits firmly on the body, while the client lets the skirt swing and give way with the legs. Under it {@value #SIDES}
 * panels, all as wide as each other, stand round the waist in three layers: an overskirt in the dress's colour with its
 * motif on every other panel and a scalloped edge, a paler underskirt below it, and a lace petticoat peeping out at the
 * bottom. Every other panel stands a little proud of its neighbours, which reads as folds. A panel is thin boxes turned
 * to lie on the skirt's curve, each beginning exactly where the one above it ends. A box is as wide at its top as at its
 * bottom, so the panel's own shape, narrow at the waist, is cut out of the picture.
 */
final class SkirtArt {

    /** How far down the body part (which is 12 high) the model's middle belongs. */
    static final int WAIST = 10;
    /** Panels round the skirt: number 0 is the middle of the front, {@value #SIDES} / 2 the middle of the back. */
    static final int SIDES = 12;
    /** What a skirt spread over a lap adds to its name. */
    static final String SEATED = "_seated";
    /** What the waistband with the bow adds to its skirt's name. */
    static final String BAND = "_waist";
    /** What each dress's models here add to its skirt's name. */
    static final List<String> PARTS = List.of("", SEATED, BAND);
    /** The sheet's size: about three texels to one model unit. */
    static final int SHEET = 64;

    private SkirtArt() {
    }

    /** {@code skirt_pink} for {@code dress_pink}. */
    static String name(String dress) {
        return "skirt_" + dress.substring("dress_".length());
    }

    /** Every model here: each dress's skirt, standing and seated, and its waistband. */
    static List<String> names() {
        List<String> out = new ArrayList<>();
        for (Piece p : DressCatalog.of(Kind.DRESS, WardrobePage.PRINCESS)) {
            for (String part : PARTS) {
                out.add(name(p.id()) + part);
            }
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

    /**
     * The skirt's curve: the corner between panels {@code i} - 1 and {@code i}, {@code t} of the way down it (0 the
     * waist, 1 the hem), {@code out} units outside the curve itself.
     */
    interface Bell {
        P corner(int i, double t, double out);

        /** The middle of panel {@code i}. */
        default P middle(int i, double t, double out) {
            P l = corner(i, t, out);
            return l.plus(corner(i + 1, t, out).minus(l), 0.5);
        }
    }

    /** Where the skirt bends, from the waist to the hem: two bends over the hips, the overskirt's edge, the hem. */
    private static final double[] T = {0, 0.13, 0.3, 0.74, 1};
    private static final double EDGE = T[3];

    /**
     * One ring round the body: half its width, its reach to the front and to the back, how square it is (2 is an
     * ellipse), and how high it lies at the front, at the sides and at the back.
     */
    private record Ring(double halfX, double front, double back, double square, double yFront, double ySide,
                        double yBack) {

        /** The ring {@code o} of the way to {@code next}. */
        Ring to(Ring next, double o) {
            return new Ring(mix(halfX, next.halfX, o), mix(front, next.front, o), mix(back, next.back, o),
                    mix(square, next.square, o), mix(yFront, next.yFront, o), mix(ySide, next.ySide, o),
                    mix(yBack, next.yBack, o));
        }

        private P at(double a, double out) {
            double s = Math.sin(a);
            double c = Math.cos(a);
            double x = Math.signum(s) * Math.pow(Math.abs(s), 2 / square) * (halfX + out);
            double deep = Math.pow(Math.abs(c), 2 / square);
            double z = c > 0 ? -deep * (front + out) : deep * (back + out);
            // level round the side; towards the front it climbs softly over the thighs and the lap
            double k = Math.max(0, Math.min(1, c > 0 ? (deep - 0.2) / 0.4 : (deep - 0.75) / 0.2));
            k = k * k * (3 - 2 * k);
            double y = mix(ySide, c > 0 ? yFront : yBack, k);
            double lies = yFront == ySide || c < 0 ? 0 : 0.75 * k; // where cloth lies, its layers lie on each other
            return new P(x, y + out * lies, z);
        }

        /** Corner {@code i}: the ring cut into {@value #SIDES} equal lengths, with the middle of one at the front. */
        P corner(int i, double out) {
            int n = 720;
            double[] far = new double[n + 1];
            P before = at(0, out);
            for (int k = 1; k <= n; k++) {
                P now = at(Math.PI * k / n, out);
                far[k] = far[k - 1] + now.minus(before).length();
                before = now;
            }
            int j = Math.floorMod(i, SIDES); // corner 0 is left of the front's middle, corner 1 right of it
            boolean left = j == 0 || j > SIDES / 2;
            double want = far[n] * ((j == 0 ? 1 : left ? 2 * (SIDES - j) + 1 : 2 * j - 1) / (double) SIDES);
            int k = 1;
            while (k < n && far[k] < want) {
                k++;
            }
            double a = Math.PI * (k - (far[k] - want) / (far[k] - far[k - 1])) / n;
            return at(left ? -a : a, out);
        }
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static Bell bell(Ring... rings) {
        return (i, t, out) -> {
            int k = 1;
            while (k < T.length - 1 && t > T[k]) {
                k++;
            }
            double o = (t - T[k - 1]) / (T[k] - T[k - 1]); // past the hem it goes on the same way
            P a = rings[k - 1].corner(i, out);
            return a.plus(rings[k].corner(i, out).minus(a), o);
        };
    }

    private static Ring level(double halfX, double halfZ, double square, double y) {
        return new Ring(halfX, halfZ, halfZ, square, y, y, y);
    }

    /** Standing: out quickly over the hips, then down to well under the knee. */
    static final Bell STANDING = bell(level(4.7, 2.7, 3.6, -1.5), level(5.6, 3.75, 3.2, -3.2), level(6.7, 5.1, 2.8, -5.3),
            level(8.5, 7.4, 2.5, -8.6), level(9.7, 8.9, 2.4, -10.9));

    /** Seated: over the lap and the shins to the shoes in front, down past the seat at the sides and behind. */
    static final Bell SEATED_BELL = bell(new Ring(4.7, 2.7, 2.7, 3.6, 0.6, -1.4, -1.4),
            new Ring(6, 4.8, 4, 3.6, 1.4, -2.3, -2.3), new Ring(7.3, 7.4, 5.8, 3.6, 1.4, -3.3, -2.5),
            new Ring(8.3, 10, 7.9, 3.6, 1, -5.2, -2.7), new Ring(8.9, 11.2, 9.1, 3.6, 0.4, -6.7, -3.4));

    // ---- the sheet ---------------------------------------------------------------------------------------------------
    // Four columns of 16 texels, one panel each: a proud panel with the motif, one standing back between two of those,
    // a proud one without the motif, and the lining (darker, seen from under the hem). Rows, top to bottom: the
    // overskirt, the underskirt, the petticoat's lace. Below them the waistband and the bow.

    static final int COL = 16;
    static final int OVER = 0;
    static final int OVER_ROWS = 28;
    static final int UNDER = 29;
    static final int UNDER_ROWS = 14;
    static final int LACE = 44;
    static final int LACE_ROWS = 6;
    static final int SASH = 52;
    static final int SASH_ROWS = 9;
    static final int SASH_FRONT = 32;
    /** One texel column of the waistband without its brooch; and, right of it, the bow's parts. */
    static final int SASH_PLAIN = 33;
    private static final int TAIL_U = 36;
    private static final int TAIL_W = 6;
    private static final int LOOP_U = 43;
    private static final int LOOP_W = 10;
    private static final int SWATCH_U = 54;
    private static final int KNOT_U = 58;

    private static final int PROUD = 0;
    private static final int BACK = 1;
    private static final int PLAIN = 2;
    private static final int LINING = 3;

    /** How far up its panel each texel column's edge is cut, from the side to the middle: a round scallop. */
    private static final int[] SCALLOP = {4, 3, 2, 1, 1, 0, 0, 0};
    /** The light on a panel, from its side to its middle: soft, as the game darkens the skirt's sides as well. */
    private static final double[] PROUD_FOLD = {0.9, 0.94, 0.97, 1, 1.02, 1.04, 1.06, 1.06};
    private static final double[] BACK_FOLD = {0.84, 0.87, 0.9, 0.93, 0.96, 0.98, 1, 1};

    /** A colour nearer to white by {@code t} (0 to 1). */
    private static int pale(int rgb, double t) {
        return shade(rgb, 1 + t);
    }

    private static int blend(int a, int b, double t) {
        int out = 0;
        for (int sh = 0; sh <= 16; sh += 8) {
            out |= (int) Math.round(mix(a >> sh & 0xFF, b >> sh & 0xFF, t)) << sh;
        }
        return out;
    }

    /** The painted sheet of {@code dress}'s skirt. */
    static int[] sheet(Piece dress) {
        Tex t = new Tex(SHEET, SHEET);
        boolean rainbow = dress.id().equals("dress_rainbow");
        int cloth = cloth(dress);
        int salt = dress.id().hashCode();
        for (int panel = PROUD; panel <= PLAIN; panel++) {
            for (int x = 0; x < COL; x++) {
                int u = panel * COL + x;
                int in = Math.min(x, COL - 1 - x); // from the panel's side: 0 to 7
                double fold = (panel == BACK ? BACK_FOLD : PROUD_FOLD)[in];
                int edge = OVER_ROWS - SCALLOP[in];
                for (int y = 0; y < edge; y++) {
                    if (!on(LAYERS[0], y, x)) {
                        continue;
                    }
                    int left = edge - y; // rows to the edge, this one counted
                    int base = rainbow ? RAINBOW[y < 9 ? 0 : y < 15 ? 1 : y < 20 ? 2 : 3] : cloth;
                    // gathered at the waist: fine creases that run out over the hips
                    double gather = in % 3 == 1 && y < 12 - in ? mix(0.84, 1, y / 12.0) : 1;
                    int col = shade(base, fold > 1 && gather < 1 ? gather : fold * gather);
                    if (left <= 3) {
                        col = left == 1 ? shade(trimPale(dress), Math.min(1, fold + 0.06)) : shade(trim(dress),
                                Math.min(1, fold + 0.06));
                    }
                    t.set(u, OVER + y, col);
                }
                for (int y = 0; y < UNDER_ROWS; y++) {
                    if (!on(LAYERS[1], y, x)) {
                        continue;
                    }
                    int base = rainbow ? RAINBOW[y < 10 ? 4 : 5] : pale(cloth, 0.45);
                    int col = y == UNDER_ROWS - 2 || y == UNDER_ROWS - 3 ? trim(dress) : y == UNDER_ROWS - 1 ? WHITE : base;
                    t.set(u, UNDER + y, shade(col, y >= UNDER_ROWS - 3 ? Math.min(1, fold + 0.06)
                            : fold > 1 ? 1 + (fold - 1) * 0.8 : mix(fold, 1, 0.2)));
                }
                for (int y = 0; y < LACE_ROWS; y++) { // white, a row of little dots, a wavy edge: a shade, no holes (a shoe looks out)
                    boolean dot = y == LACE_ROWS - 3 && in % 4 == 2;
                    boolean cut = y == LACE_ROWS - 1 && in % 4 == 0;
                    if (on(LAYERS[2], y, x)) {
                        t.set(u, LACE + y, shade(WHITE, Math.min(1, fold + 0.06) * (dot ? 0.86 : cut ? 0.8 : 1)));
                    }
                }
            }
            sprinkles(t, dress, panel * COL, salt + panel);
        }
        motif(t, dress, PROUD * COL, OVER + 12 - (dress.id().equals("dress_yellow") ? 1 : 0));
        // the lining: the plain panel with the light gone, its mirror image, as an inside face is
        for (int y = 0; y < SASH; y++) {
            for (int x = 0; x < COL; x++) {
                if (t.solid(PLAIN * COL + x, y)) {
                    t.set(LINING * COL + COL - 1 - x, y,
                            shade(y >= LACE ? WHITE : rainbow ? 0xF7D6E6 : pale(cloth, 0.25), 0.74));
                }
            }
        }
        ribbon(t, dress);
        return t.px;
    }

    // ---- spread on the snow --------------------------------------------------------------------------------------------

    /** The skirt spread flat, as it lies under somebody in the snow ({@code angel}): so many texels, three to a model unit. */
    static final int FLAT_W = 80;
    static final int FLAT_H = 48;
    static final double PER_UNIT = 3;
    /** Its panels side by side: the front one in the middle, and two and a half to each side. */
    private static final double FLAT_PANELS = 5;
    /** The rows seen from the waist to the hem: the whole overskirt, the edge of the underskirt, the lace. */
    private static final int[][] FLAT_ROWS = {{0, OVER, OVER_ROWS}, {1, UNDER + UNDER_ROWS - 6, 6}, {2, LACE + LACE_ROWS - 4, 4}};

    /** {@code dress}'s skirt spread flat, its waist at the top: the panels of its sheet in a fan with a round hem. */
    static int[] spread(Piece dress) {
        int[] from = sheet(dress);
        int[] px = new int[FLAT_W * FLAT_H];
        int rows = 0;
        for (int[] r : FLAT_ROWS) {
            rows += r[2];
        }
        for (int j = 0; j < FLAT_H; j++) {
            for (int i = 0; i < FLAT_W; i++) {
                double x = (i + 0.5 - FLAT_W / 2.0) / PER_UNIT;
                double down = (j + 0.5) / PER_UNIT + 0.022 * x * x; // the sides hang from the hips as far as the front does
                double t = down / 10.4;
                double wide = mix(5.2, 11.6, Math.pow(Math.min(1, t), 0.8));
                if (t >= 1 || Math.abs(x) >= wide) {
                    continue;
                }
                double along = x / wide * FLAT_PANELS / 2 + 0.5;
                int panel = (int) Math.floor(along);
                int u = Math.min(COL - 1, (int) ((along - panel) * COL));
                int row = (int) (t * rows);
                int k = 0;
                while (row >= FLAT_ROWS[k][2]) {
                    row -= FLAT_ROWS[k++][2];
                }
                int v = FLAT_ROWS[k][1] + row;
                int col = (Math.floorMod(panel, 2) == 0 ? PROUD : BACK) * COL;
                int c = from[v * SHEET + col + u];
                for (int in = 1; c >>> 24 == 0 && in < COL / 2; in++) { // a panel is narrow at the waist: its own edge there
                    c = from[v * SHEET + col + u + (u < COL / 2 ? Math.min(in, COL / 2 - u) : -Math.min(in, u - COL / 2 + 1))];
                }
                px[j * FLAT_W + i] = c;
            }
        }
        return px;
    }

    /** Whether texel {@code x} of row {@code y} of {@code layer} is on the panel: narrow at the top, all 16 below. */
    private static boolean on(Layer layer, int y, int x) {
        return Math.abs(x + 0.5 - COL / 2.0) < half(layer, y + 1) + 0.01;
    }

    /** The waistband, with a small brooch in front, and the bow: its tails, loops, knot and plain sides. */
    private static void ribbon(Tex t, Piece dress) {
        int c = dress.accent();
        boolean white = c == 0xFFFFFF;
        c = white ? WHITE : c;
        // a white ribbon is shaded in the dress's colour, or it is a pale blob on a pale skirt
        int dim = white ? blend(WHITE, dress.colour(), 0.3) : shade(c, 0.86);
        int line = white ? blend(WHITE, dress.colour(), 0.62) : shade(c, 0.7);
        int light = white ? WHITE : pale(c, 0.35);
        for (int u = 0; u < SASH_PLAIN + 1; u++) {
            for (int y = 0; y < SASH_ROWS; y++) {
                t.set(u, SASH + y, y == 0 ? line : y == 1 ? light : y == 4 ? dim : y == SASH_ROWS - 1 ? line
                        : y == SASH_ROWS - 2 ? dim : c);
            }
        }
        int gem = switch (dress.id()) {
            case "dress_pink" -> 0xFF4F9E;
            case "dress_purple" -> 0x9B6BD6;
            case "dress_blue" -> 0x4FA3E0;
            case "dress_yellow" -> 0xFFF3B0;
            case "dress_green" -> 0xFFD84A;
            default -> 0x5FB8F5;
        };
        String[] brooch = {"..gggg..", ".ggjjgg.", "ggjljjgg", "ggjjjjgg", "ggjjjjgg", ".ggjjgg.", "..gggg.."};
        for (int y = 0; y < brooch.length; y++) {
            for (int x = 0; x < 8; x++) {
                char ch = brooch[y].charAt(x);
                if (ch != '.') {
                    t.set(SASH_FRONT / 2 - 4 + x, SASH + 1 + y, ch == 'g' ? goldRim(dress) : ch == 'l' ? WHITE : gem);
                }
            }
        }
        for (int y = 0; y < SHEET - SASH; y++) { // a tail, with a notch in its end
            for (int x = 0; x < TAIL_W; x++) {
                int in = Math.min(x, TAIL_W - 1 - x);
                if (y < SHEET - SASH - in) {
                    t.set(TAIL_U + x, SASH + y, in == 0 || y == SHEET - SASH - in - 1 ? line : x == 2 ? dim : c);
                }
            }
        }
        String[] loop = { // the right one, seen from behind: the knot is at its left
                "....llllll", "..lloooool", "lloooooool", "ddddoooool", "dddddddool", "ddddoooool", "lloooooool",
                "..lloooool", "....llllll"};
        for (int y = 0; y < loop.length; y++) {
            for (int x = 0; x < LOOP_W; x++) {
                char ch = loop[y].charAt(x);
                if (ch != '.') {
                    t.set(LOOP_U + x, SASH + y, ch == 'l' ? line : ch == 'd' ? dim : c);
                }
            }
        }
        t.fill(SWATCH_U, SASH, SWATCH_U + 3, SASH + 3, dim);
        t.fill(SWATCH_U, SASH + 4, SWATCH_U + 3, SASH + 7, line);
        // what lies under a skirt spread over a lap: the underskirt's cloth in its own shade
        t.fill(SWATCH_U, SASH + 8, SWATCH_U + 3, SASH + 11,
                shade(dress.id().equals("dress_rainbow") ? RAINBOW[3] : cloth(dress), 0.88));
        // and at its very top, close to the waistband: the rainbow begins with red there
        t.fill(KNOT_U, SASH + 8, KNOT_U + 3, SASH + 11, shade(dress.id().equals("dress_rainbow") ? RAINBOW[0] : cloth(dress), 0.88));
        t.fill(KNOT_U, SASH, KNOT_U + 5, SASH + 7, c);
        t.fill(KNOT_U, SASH, KNOT_U + 5, SASH + 1, line);
        t.fill(KNOT_U, SASH + 6, KNOT_U + 5, SASH + 7, line);
        t.fill(KNOT_U, SASH, KNOT_U + 1, SASH + 7, line);
        t.fill(KNOT_U + 4, SASH, KNOT_U + 5, SASH + 7, line);
        t.fill(KNOT_U + 2, SASH + 2, KNOT_U + 3, SASH + 5, dim);
    }

    private static int goldRim(Piece dress) {
        return dress.id().equals("dress_purple") || dress.id().equals("dress_yellow") ? WHITE
                : dress.id().equals("dress_blue") ? 0xDCEBF5 : GOLD;
    }

    /** The overskirt's cloth: the dress's colour; the yellow a little sunnier, as shade makes mustard of it. */
    private static int cloth(Piece dress) {
        return dress.id().equals("dress_yellow") ? 0xFFE272 : dress.colour();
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
        return dress.id().equals("dress_rainbow") ? WHITE : pale(cloth(dress), 0.75);
    }

    /** Small things strewn on the pale underskirt, in the row that shows between the two edges: the dress's own. */
    private static void sprinkles(Tex t, Piece dress, int u, int salt) {
        int rgb = switch (dress.id()) {
            case "dress_pink" -> 0xFF7DBE;
            case "dress_rainbow", "dress_blue" -> WHITE;
            case "dress_green" -> 0xFFFFFF;
            default -> dress.accent();
        };
        int v = UNDER + 7;
        for (int k = 0; k < 2; k++) {
            int x = u + 4 + k * 7 + Math.floorMod(salt >> k, 2);
            int y = v + (k == 0 ? 1 : 0);
            if (dress.id().equals("dress_green")) { // daisies
                t.set(x - 1, y, rgb);
                t.set(x + 1, y, rgb);
                t.set(x, y - 1, rgb);
                t.set(x, y + 1, rgb);
                t.set(x, y, 0xFFD84A);
            } else {
                t.set(x, y, rgb);
                t.set(x + 1, y, rgb);
                t.set(x, y + 1, rgb);
                t.set(x + 1, y + 1, rgb);
            }
        }
    }

    /**
     * The left half of each dress's own mark, 8 texels wide; its right half is the mirror image, so that it sits in the
     * middle of its panel. {@code .} is left as it is.
     */
    private static String[] halfMotif(String dress) {
        return switch (dress) {
            case "dress_pink" -> new String[]{ // a heart
                    "...www..", "..wwwww.", ".wwwwwww", ".wwwwwww", ".wwwwwww", ".wwwwwww", "..wwwwww", "...wwwww",
                    "....wwww", ".....www", "......ww", ".......w"};
            case "dress_blue" -> new String[]{ // a snowflake
                    ".......w", ".....w.w", "......ww", "..ww...w", "..www..w", "...www.w", ".....www", "w.w..www",
                    ".wwwwwww"};
            case "dress_yellow" -> new String[]{ // a sun, with a face
                    ".......o", ".oo....o", "..oo....", "......oo", ".....oll", "....olel", "oo..olel", "oo..olll",
                    "....olmm", ".....olm", "..oo..oo", ".oo.....", ".......o"};
            case "dress_green" -> new String[]{ // a flower with two leaves
                    "......pp", ".....ppp", "..pp.ppp", ".ppppqpp", ".ppppqyy", "..ppqyyy", "...ppqyy", "..ppppqq",
                    "..pppp.g", "..gpp..g", "...ggg.g", ".....ggg"};
            default -> new String[]{ // a star, on the purple and the rainbow dress
                    ".......g", "......gg", "......gl", ".....ggl", ".gggggll", "..ggllll", "...gglll", "....glll",
                    "...ggllg", "...glgg.", "..ggg...", "..g....."};
        };
    }

    private static void motif(Tex t, Piece dress, int u, int v) {
        String[] art = halfMotif(dress.id());
        boolean rainbow = dress.id().equals("dress_rainbow");
        if (dress.id().equals("dress_blue")) { // its lower half is its upper one upside down
            String[] whole = Arrays.copyOf(art, art.length * 2 - 2);
            for (int y = art.length; y < whole.length; y++) {
                whole[y] = art[whole.length - 1 - y];
            }
            art = whole;
        }
        for (int y = 0; y < art.length; y++) {
            for (int x = 0; x < COL; x++) {
                int rgb = switch (art[y].charAt(Math.min(x, COL - 1 - x))) {
                    case 'w' -> WHITE;
                    case 'o' -> 0xF27A1E;
                    case 'l' -> dress.id().equals("dress_yellow") ? 0xFFF7C8 : GOLD_LIGHT;
                    case 'e', 'm' -> 0x7A3A10;
                    case 'p' -> dress.accent();
                    case 'q' -> shade(dress.accent(), 0.82);
                    case 'y' -> 0xFFD84A;
                    case 'g' -> rainbow ? WHITE : dress.id().equals("dress_purple") ? GOLD : 0x3E8F3C;
                    default -> -1;
                };
                if (rgb >= 0) {
                    t.set(u + x, v + y, rgb);
                }
            }
        }
    }

    // ---- the model ---------------------------------------------------------------------------------------------------

    /**
     * One layer of the skirt, {@code out} proud of the curve and its folds {@code pleat} deep: it begins at the first
     * of {@code t}, bends at the ones between and ends at the last, at the rows {@code v} of the sheet.
     */
    private record Layer(double out, double pleat, double[] t, int[] v) {
        double hem() {
            return t[t.length - 1];
        }
    }

    // Under another layer a layer begins only just above that one's edge: higher up it would show through the folds.
    private static final Layer[] LAYERS = {
            new Layer(0.45, 0.28, new double[]{0, T[1], T[2], EDGE}, new int[]{OVER, OVER + 6, OVER + 14, OVER + OVER_ROWS}),
            new Layer(-0.4, 0.2, new double[]{0.56, 0.95}, new int[]{UNDER, UNDER + UNDER_ROWS}),
            new Layer(-0.95, 0.12, new double[]{0.88, 1.05}, new int[]{LACE, LACE + LACE_ROWS})};

    private static final double THICK = 0.2;
    /** How much further than its own part a panel reaches behind, or over, its neighbours. */
    private static final double LAP_PROUD = 0.6;
    private static final double LAP_BACK = 0.9;

    /** Half a panel's width in texels at {@code row} of its layer: as the standing skirt widens. */
    private static double half(Layer layer, double row) {
        int k = 1;
        while (k < layer.v.length - 1 && layer.v[0] + row > layer.v[k]) {
            k++;
        }
        double o = (layer.v[0] + row - layer.v[k - 1]) / (layer.v[k] - layer.v[k - 1]);
        return COL / 2.0 * mix(wide(layer, layer.t[k - 1]), wide(layer, layer.t[k]), o) / wide(layer, layer.hem());
    }

    private static double wide(Layer layer, double t) {
        return STANDING.corner(1, t, layer.out).minus(STANDING.corner(0, t, layer.out)).length()
                + (LAP_PROUD + LAP_BACK) / 2;
    }

    /** The JSON of one of {@code dress}'s models: {@code part} is one of {@link #PARTS}. */
    static String json(String dress, String part) {
        StringBuilder el = new StringBuilder();
        if (part.equals(BAND)) {
            waistband(el);
        } else {
            Bell bell = part.equals(SEATED) ? SEATED_BELL : STANDING;
            for (Layer layer : LAYERS) {
                for (int i = 0; i < SIDES; i++) {
                    for (int k = 1; k < layer.t.length; k++) {
                        panel(el, bell, layer, i, k);
                    }
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 1; k < TAIL.length; k++) {
                    tail(el, bell, side, k);
                }
            }
            // the skirt's own top, close round the body: seen when the skirt gives way further than the band covers
            plain(el, 5, -2.8, -1.55, -3, 3, uv(KNOT_U + 0.4, SASH + 8.4, KNOT_U + 2.6, SASH + 10.6));
            if (part.equals(SEATED)) { // cloth in under the folds, over the saddle and the legs
                plain(el, 6.7, -5.2, -2.95, -4, 7, swatch(2));
                plain(el, 6.6, -4.6, -0.4, -8.4, -3.5, swatch(2));
            }
        }
        String tex = ClubModels.NS + ":block/" + DressArt.DIR + "/" + name(dress);
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"elements\":[" + el + "]}\n";
    }

    // ---- a plain skirt -------------------------------------------------------------------------------------------------

    /** A plain skirt's cloth and its hem on the sheet: where their rows begin, and how many there are. */
    static final int CLOTH_ROWS = 34;
    static final int HEM = LACE;
    static final int HEM_ROWS = LACE_ROWS;
    /** Less wide than the dresses', and down to the ankles. */
    private static final Bell SLENDER = bell(level(4.7, 2.7, 3.6, -1.5), level(5.5, 3.7, 3.2, -3.2),
            level(6.3, 4.8, 2.8, -5.3), level(7.6, 6.5, 2.5, -9.1), level(8.4, 7.5, 2.4, -11.9));
    private static final Layer[] SIMPLE = {
            new Layer(0.3, 0.2, new double[]{0, T[1], T[2], EDGE, 0.97}, new int[]{0, 5, 11, 25, CLOTH_ROWS}),
            new Layer(-0.3, 0.12, new double[]{0.86, 1.06}, new int[]{HEM, HEM + HEM_ROWS})};

    /**
     * A plain skirt: one cloth from the waist to the ankles and a hem under it, no bow and no tails, for a sheet of its own at
     * {@code tex}. Its four columns there are as the dresses' ({@link #COL}): a proud panel, one standing back, the {@code own}
     * panel's, and the lining.
     *
     * @param own the one panel that has something of its own on it: 0 is before her, 3 at her right
     */
    static String plain(String tex, boolean seated, int own) {
        StringBuilder el = new StringBuilder();
        for (Layer layer : SIMPLE) {
            for (int i = 0; i < SIDES; i++) {
                int column = i == own ? PLAIN : i % 2 == 0 ? PROUD : BACK;
                for (int k = 1; k < layer.t.length; k++) {
                    panel(el, seated ? SEATED_BELL : SLENDER, layer, i, k, column);
                }
            }
        }
        String under = uv(LINING * COL + 6, 2, LINING * COL + 10, 6);
        plain(el, 5, -2.8, -1.55, -3, 3, under);
        if (seated) {
            plain(el, 6.7, -5.2, -2.95, -4, 7, under);
            plain(el, 6.6, -4.6, -0.4, -8.4, -3.5, under);
        }
        return "{\"textures\":{\"particle\":\"" + tex + "\",\"s\":\"" + tex + "\"},\"elements\":[" + el + "]}\n";
    }

    /** A box of plain cloth under a skirt: {@code halfX} to either side, from low to high, from front to back. */
    private static void plain(StringBuilder el, double halfX, double low, double high, double front, double back, String cloth) {
        String[] all = sides(cloth, 2);
        for (int i = 1; i < all.length; i += 2) {
            all[i] = cloth;
        }
        box(el, new P(0, low, front), new P(-1, 0, 0), new P(0, 1, 0), new P(0, 0, -1), 2 * halfX, high - low, back - front, all);
    }

    private static void panel(StringBuilder el, Bell bell, Layer layer, int i, int k) {
        panel(el, bell, layer, i, k, i % 2 != 0 ? BACK : i == SIDES / 2 ? PLAIN : PROUD); // no motif under the bow
    }

    private static void panel(StringBuilder el, Bell bell, Layer layer, int i, int k, int column) {
        boolean proud = i % 2 == 0;
        double shift = layer.out + (proud ? layer.pleat : -layer.pleat);
        P top = bell.middle(i, layer.t[k - 1], shift);
        P low = bell.middle(i, layer.t[k], shift);
        P across = bell.corner(i, layer.t[k], shift).minus(bell.corner(i + 1, layer.t[k], shift));
        double wide = across.length() + (proud ? LAP_PROUD : LAP_BACK);
        across = across.unit(); // out is across times up
        P up = top.minus(low);
        up = up.plus(across, -up.dot(across));
        double high = up.length();
        up = up.unit();
        P out = across.cross(up);
        if (out.x() * low.x() + out.z() * low.z() < 0 && out.y() < 0.7) { // over a lap it may look straight up
            throw new IllegalStateException("a panel inside out");
        }
        int u = column * COL;
        double half = half(layer, layer.v[k] - layer.v[0]);
        double u0 = COL / 2.0 - half;
        double u1 = COL / 2.0 + half;
        box(el, low, across, up, out, wide, high, THICK, new String[]{
                "north", uv(u + u0, layer.v[k - 1], u + u1, layer.v[k]),
                "south", uv(LINING * COL + u0, layer.v[k - 1], LINING * COL + u1, layer.v[k])});
    }

    /** The waistband over the painted sash, and at its back a bow: two loops and a knot. */
    private static void waistband(StringBuilder el) {
        P y = new P(0, 1, 0);
        P z = new P(0, 0, 1);
        // the body goes through the band, so its lid is a rim
        box(el, new P(0, -1.7, -3.5), new P(-1, 0, 0), y, new P(0, 0, -1), 11, 3.5, 7, new String[]{
                "north", uv(0, SASH, SASH_FRONT, SASH + SASH_ROWS), "east", plainSash(), "south", plainSash(),
                "west", plainSash(), "up", swatch(1)});
        P right = new P(1, 0, 0); // across, for a box that looks to the back
        box(el, new P(0, -0.45, 4.7), right, y, z, 2.2, 3.3, 1.3, sides(uv(KNOT_U, SASH, KNOT_U + 5, SASH + 7), 0));
        for (int side = -1; side <= 1; side += 2) { // the tails come out of the knot, down over the band to the skirt's
            P from = new P(0.62 * side, -2.2, side < 0 ? 4.22 : 4.14);
            box(el, from, right, y, z, 1.9, 2.6, THICK, new String[]{"north", uv(TAIL_U, SASH, TAIL_U + TAIL_W, SASH + 4),
                    "south", uv(TAIL_U, SASH, TAIL_U + TAIL_W, SASH + 4)});
        }
        for (int side = -1; side <= 1; side += 2) {
            double tilt = Math.toRadians(14 * side);
            P across = new P(Math.cos(tilt), Math.sin(tilt), 0);
            P up = new P(-across.y(), across.x(), 0);
            P foot = new P(2.7 * side, 1.65, 0).plus(up, -1.85);
            String face = side < 0 ? uv(LOOP_U + LOOP_W, SASH, LOOP_U, SASH + SASH_ROWS)
                    : uv(LOOP_U, SASH, LOOP_U + LOOP_W, SASH + SASH_ROWS);
            box(el, foot.plus(z, 4.35), across, up, z, 4, 3.7, THICK, new String[]{"north", face, "south", face});
            // its puff: a smaller box behind the painted face
            box(el, foot.plus(up, 0.65).plus(across, -0.3 * side).plus(z, 4.2), across, up, z, 3, 2.4, 0.8,
                    sides(swatch(0), 0));
        }
    }

    private static final double[] TAIL = {0.04, T[1], T[2], 0.68};

    /** A piece of the bow's tail on the back of the skirt: from the knot down over the hip, leaning outward. */
    private static void tail(StringBuilder el, Bell bell, int side, int k) {
        P top = tailAt(bell, side, TAIL[k - 1]);
        P low = tailAt(bell, side, TAIL[k]);
        P up = top.minus(low).unit();
        P x = new P(1, 0, 0);
        P across = x.plus(up, -x.dot(up)).unit();
        P out = across.cross(up);
        String face = k < TAIL.length - 1 ? uv(TAIL_U, SASH, TAIL_U + TAIL_W, SASH + 4)
                : uv(TAIL_U, SASH, TAIL_U + TAIL_W, SHEET);
        // a hair further out on one side, as the two lie over each other under the knot
        box(el, low.plus(out, side < 0 ? 0.08 : 0), across, up, out, 1.9, top.minus(low).length() + 0.05, THICK,
                new String[]{"north", face, "south", face});
    }

    private static P tailAt(Bell bell, int side, double t) {
        return bell.middle(SIDES / 2, t, 1.05).plus(new P(side, 0, 0), 0.55 + 2.6 * t);
    }

    private static String plainSash() {
        return uv(SASH_PLAIN - 0.9, SASH, SASH_PLAIN + 0.9, SASH + SASH_ROWS);
    }

    private static String swatch(int s) {
        return uv(SWATCH_U + 0.4, SASH + s * 4 + 0.4, SWATCH_U + 2.6, SASH + s * 4 + 2.6);
    }

    /** All six faces: {@code front} outside, swatch {@code s} round the sides. */
    private static String[] sides(String front, int s) {
        List<String> faces = new ArrayList<>(List.of("north", front));
        for (String f : new String[]{"east", "south", "west", "up", "down"}) {
            faces.add(f);
            faces.add(swatch(s));
        }
        return faces.toArray(new String[0]);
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
