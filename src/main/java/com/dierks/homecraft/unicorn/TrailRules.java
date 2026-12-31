package com.dierks.homecraft.unicorn;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;

/**
 * How the band behind a gliding unicorn is laid through the sky, as plain sums with no server: where it is cut into
 * pieces, how each lies, how long it hangs there and how many there may be.
 *
 * <p>A piece is a flat sheet with six stripes along the way, laid from where the unicorn was to where it went on. They
 * follow each other end to end, so the band has no gap at any speed; where it turned they are cut shorter, and each reaches
 * back under the one before it as far as the outer side of the bend would gape.
 */
final class TrailRules {

    /** A piece hangs in the sky this long, and then grows thinner and thinner for so long (ticks). */
    static final int HANGS = 20 * 12;
    static final int FADES = 60;
    /** Down again, the band goes on behind the gallop for this long (ticks). */
    static final int AFTER = 40;
    /** Its last steps on the ground belong to the leap (ticks), and what of a leap is remembered at most. */
    static final int RUN_UP = 6;
    static final int REMEMBERED = 100;
    /**
     * A band is for a flight, not for every hop on the village green: it begins once the unicorn has come down so far from
     * where it leapt, or has so much air under it (blocks). The highest jump on the flat is five.
     */
    static final double COMES_DOWN = 5;
    static final double HIGH = 7;

    /** Whatever moves further than this in a tick (blocks) hasn't walked there ... */
    static final double JUMPS = 8;
    /**
     * ... unless the server has stood still meanwhile and its rider's game flew on: so fast at most (blocks a second; the
     * quickest glide that can be set is 14), and never further than this.
     */
    static final double FASTEST = 16;
    static final double FURTHEST = 40;
    /** What is left of that time from tick to tick. */
    static final double RUNS_OUT = 0.95;
    /** Less than this is no step (blocks), and a longer one than that is told as several. */
    static final double STILL = 0.05;
    static final double STEP = 0.8;
    /** The band goes along the mean of each place and so many before and after it. */
    static final int EVENS = 2;

    /**
     * How wide the band is, and how much of that is left when it goes (blocks, share). It stays solid to the end: the pieces
     * lie under each other and each letter on its neighbour's shadow, and half gone all that would show twice, as a ladder.
     */
    static final double WIDE = 2.6;
    static final double THIN = 0.02;
    /**
     * How far it leans over (degrees; 0 lies flat, 90 stands up) when nobody looks on, how much that counts beside each
     * who does, and how far it turns at most from piece to piece ({@link #lean}).
     */
    static final double LEANS = 65;
    static final double OF_ITSELF = 0.05;
    static final double TURNS = 5;
    /**
     * A ribbon can't be bent along its flat side without a crease: where it bends as sharply as this (degrees a block), to
     * stand upright, which goes round any bend, counts as much as all who look on, and far more in a sharper one.
     */
    static final double UPRIGHT = 14;
    /** The middle of it is this high over the hooves, and it ends this far behind the saddle (blocks). */
    static final double UP = 0.85;
    static final double BEHIND = 1.0;

    /** A piece is as long as this, or in a bend at least so long once it has turned so far (blocks, degrees). */
    static final double LONG = 1.9;
    static final double SHORT = 0.4;
    static final double BENDS = 10;

    /**
     * ... and it begins this far back under the one before it (blocks): a line of letters lacks a dot in two corners of
     * each letter, a ninth of its length, which show as holes where the pieces meet. And
     * a client may hear of the next piece a tick before the last one has grown to its end. In a sharp bend it is this much
     * less: what reaches back straight there sticks out of the round.
     */
    static final double UNDER = 0.6;
    static final double UNDER_BENT = 0.2;

    /** So many pieces hang behind one unicorn at most, and behind all of them: past that the oldest fade early. */
    static final int MOST_EACH = 92;
    static final int MOST = 150;

    /**
     * Whoever rides a unicorn isn't shown what is nearer to them than this (blocks), of any band: neither they nor the eye
     * behind their back, four blocks away, ever look through one. It is shown again a good step further on, so that nothing
     * jumps there and back at the limit. (It is measured from {@link #SEAT} over the unicorn's own hooves: a rider's own height
     * is told now with the seat and now without.)
     */
    static final double CLEAR = 6;
    static final double CLEAR_AGAIN = 7.5;
    static final double SEAT = 1.85;

    /** The stripes, side by side. */
    static final int STRIPES = 6;

    private TrailRules() {
    }

    // ---- when ------------------------------------------------------------------------------------------------------

    /** Whether a glide is a flight: {@code down} blocks lower than its leap, {@code air} blocks over the ground. */
    static boolean flight(double down, double air) {
        return down > COMES_DOWN || air > HIGH;
    }

    /**
     * Whether the band goes on being laid. A flight begins it; it ends some steps after the unicorn has come down, whether
     * or not the glide has noticed, and hops after the landing don't draw it out.
     *
     * @param laying   it was, a tick ago
     * @param flies    it glides, and that is a {@link #flight}
     * @param grounded for how long it has stood on something (ticks; 0: it is in the air)
     * @param since    for how long it hasn't flown (ticks)
     */
    static boolean lays(boolean laying, boolean flies, int grounded, int since) {
        return laying ? grounded < AFTER && since < AFTER : flies && grounded == 0;
    }

    /** Whether {@code step} blocks can have been flown in {@code seconds}. */
    static boolean flown(double step, double seconds) {
        return step <= Math.min(FURTHEST, JUMPS + FASTEST * seconds);
    }

    /** Whether a rider isn't shown a piece {@code away} blocks from them. {@code hidden}: they weren't, a tick ago. */
    static boolean hides(boolean hidden, double away) {
        return away < (hidden ? CLEAR_AGAIN : CLEAR);
    }

    /** Whether the band is cut here: {@code length} blocks after the last cut, {@code turned} degrees off the piece before. */
    static boolean cuts(double length, double turned) {
        return length >= LONG || length >= SHORT && turned >= BENDS;
    }

    /** How many of {@code each} unicorn's pieces, {@code all} together, are too many. */
    static int tooMany(int each, int all) {
        return Math.max(0, Math.max(each - MOST_EACH, all - MOST));
    }

    // ---- how it lies -----------------------------------------------------------------------------------------------

    /** The mean of {@code at} and as many places right before it as right after it, so that it is never drawn to one side. */
    static Vector3d mean(List<Vector3d> before, Vector3d at, List<Vector3d> after) {
        int each = Math.min(before.size(), after.size());
        Vector3d sum = new Vector3d(at);
        for (int i = 0; i < each; i++) {
            sum.add(before.get(before.size() - 1 - i)).add(after.get(i));
        }
        return sum.div(1 + 2 * each);
    }

    /** The angle between two ways (degrees); 0 when one of them is no way at all. */
    static double turned(Vector3d a, Vector3d b) {
        return a == null || a.lengthSquared() < 1e-9 || b.lengthSquared() < 1e-9 ? 0 : Math.toDegrees(a.angle(b));
    }

    /**
     * One side of a piece.
     *
     * @param from   where it begins (it grows from there)
     * @param turn   its right is across the band, its up is along the way
     * @param length how long it is (blocks)
     * @param front  whether it is seen from above, or from below
     */
    record Sheet(Vector3d from, Quaternionf turn, double length, boolean front) {
    }

    /**
     * The sheet from {@code a} to {@code b}.
     *
     * @param before the way of the piece before it, or null for the first
     * @param leans  how far it leans over to the right (degrees)
     * @param across level and to the right of the way, for a way straight down that has no right of its own
     */
    static Sheet sheet(Vector3d a, Vector3d b, Vector3d before, Vector3d across, double leans, boolean front) {
        Vector3d along = new Vector3d(b).sub(a);
        double length = along.length();
        along.normalize();
        Vector3d right = right(along, across);
        Vector3d over = new Vector3d(right).cross(along); // up from the way
        double lean = Math.toRadians(leans);
        // from the stripe on top to the lowest: down to the right
        Vector3d x = right.mul(Math.cos(lean)).sub(over.mul(Math.sin(lean)));
        if (!front) {
            x.negate();
        }
        // only what bends along its flat side gapes at the outer edge
        double back = UNDER - UNDER_BENT * Math.min(1, turned(before, along) / 20)
                + (before == null || before.lengthSquared() < 1e-9 ? 0
                : WIDE / 2 * Math.abs(new Vector3d(before).normalize().dot(x)));
        Vector3d z = new Vector3d(x).cross(along);
        Quaternionf turn = new Quaternionf().setFromNormalized(new org.joml.Matrix3f(new Vector3f(x), new Vector3f(along),
                new Vector3f(z)));
        return new Sheet(new Vector3d(a).sub(new Vector3d(along).mul(back)), turn, length + back, front);
    }

    /**
     * How a piece leans so that who looks on sees it broad: a flat band is a hair's breadth from its edge, and somebody in
     * the village stands to the edge of any band that always leans alike. Its flat side is turned to all of them as well as
     * can be (the greatest sum of squares of what each sees of it), a little from piece to piece, like a ribbon.
     *
     * @param last   how the piece before it leans, or NaN for the first
     * @param along  its way
     * @param right  level and to the right of it
     * @param sights from it to each who looks on, one block long each
     * @param bends  how sharply it bends here (degrees a block): {@link #UPRIGHT}
     */
    static double lean(double last, Vector3d along, Vector3d right, List<Vector3d> sights, double bends) {
        Vector3d way = new Vector3d(along).normalize();
        Vector3d over = new Vector3d(right).cross(way);
        double own = Math.toRadians(2 * LEANS);
        double cos = OF_ITSELF * Math.cos(own) - Math.pow(bends / UPRIGHT, 4) * Math.max(1, sights.size());
        double sin = OF_ITSELF * Math.sin(own);
        for (Vector3d s : sights) {
            double x = s.dot(right);
            double y = s.dot(over);
            cos += y * y - x * x;
            sin += 2 * x * y;
        }
        double best = Math.toDegrees(Math.atan2(sin, cos)) / 2; // -90 to 90
        if (Double.isNaN(last)) {
            return best < 0 ? best + 180 : best; // the first stripe on top
        }
        double off = best - last - 180 * Math.rint((best - last) / 180); // both sides are alike
        return last + Math.clamp(off, -TURNS, TURNS);
    }

    /** Level, and to the right of a way {@code along}; {@code otherwise} for one straight up or down. */
    static Vector3d right(Vector3d along, Vector3d otherwise) {
        Vector3d r = new Vector3d(along).cross(0, 1, 0);
        return r.length() < 0.05 ? new Vector3d(otherwise) : r.normalize();
    }

    /** A place on a sheet: {@code across} from the edge of its first letter (0) to that of its last (1), {@code along} the way. */
    static Vector3d on(Sheet s, double across, double along) {
        Vector3f p = s.turn().transform(new Vector3f((float) ((across - 0.5) * WIDE), (float) (along * s.length()), 0f));
        return new Vector3d(s.from()).add(p);
    }

    // ---- its letters -----------------------------------------------------------------------------------------------

    /**
     * A sheet is a line of six full blocks: a letter that every game has, eight dots square, whose shadow (one dot down and
     * to the right, in its own colour) closes the gap to the next one. A line is {@code DOT} blocks a dot, its middle one
     * dot right of the display's own, its foot at the display's own height.
     */
    static final double DOT = 0.025;
    private static final double LINE_WIDE = STRIPES * 9 * DOT;
    private static final double LINE_HIGH = 9 * DOT;

    /** How a sheet's line of letters is stretched to be {@code wide} and {@code length} blocks. */
    static Vector3f stretch(double wide, double length) {
        return new Vector3f((float) (wide / LINE_WIDE), (float) (length / LINE_HIGH), 1f);
    }

    /** Where such a line is put, from {@link Sheet#from}, so that its middle lies on the way. */
    static Vector3f place(Sheet s, double wide) {
        // (a hair apart, so that the two sides of a piece aren't in the same place)
        return s.turn().transform(new Vector3f((float) (-DOT * wide / LINE_WIDE), 0f, 0.004f));
    }

    // ---- its colours ----------------------------------------------------------------------------------------------

    /**
     * The six stripes, from the one on top down: the rainbow's own, or the wings' shades with the light on the second, as
     * on a satin ribbon.
     */
    static int[] stripes(WingColour c) {
        int[] out = new int[STRIPES];
        if (!c.dyed()) {
            for (int i = 0; i < STRIPES; i++) {
                out[i] = c.sparkle(i);
            }
            return out;
        }
        int[] s = c.shades(); // from the shoulder to the tips
        return new int[]{s[3], s[4], s[3], s[2], s[1], s[0]};
    }
}
