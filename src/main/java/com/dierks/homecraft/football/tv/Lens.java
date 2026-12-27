package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;

/**
 * The camera high at the side line: which part of the field the screen shows at a moment of a {@link Show}. It follows the
 * ball as a good camera man does, knowing a little beforehand where it goes, and stands farther off for a kick. Always the
 * whole field from side line to side line. Pure, worked out once for a show.
 */
final class Lens {

    /** The screen's own measures: everything of the picture is in these blocks. */
    static final double WIDE = 11;
    static final double HIGH = 6;

    /** Where the far side line is on the screen: over it only the crowd. */
    static final double FAR = 5.2;
    /** Half the field's width in yards. */
    static final double HALF = 26.65;

    /**
     * Blocks up the screen to a yard across the field, always the same: the field fills the screen from side line to side line
     * however far off the camera is (for a kick it also stands higher).
     */
    static final double ACROSS = 4.41 / (2 * HALF);

    /** Blocks to a yard along the field: for most plays, for long passes and field goals, and for kicks. */
    private static final double NEAR_BY = 0.235;
    private static final double FARTHER = 0.212;
    private static final double WHOLE = 0.182;
    /** Grass shown past the end lines at most, yards. */
    private static final double PAST = 14;

    private static final double STEP = 0.05;

    private final double[] middle;
    private final double[] yard;
    /** The first step of the extra point's scene, where the picture jumps, and when that is. */
    private final int next;
    private final double nextAt;

    /** How long it takes to come over from where it looked last, seconds. */
    private static final double OVER = 2.2;

    /** @param last where the camera looked when the play before was over: the middle and the blocks to a yard; or null */
    Lens(Play play, Show show, double[] last) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        double[] x = new double[n];
        double[] s = new double[n];
        Frame f = new Frame();
        boolean kick = play.kind() == Play.Kind.KICKOFF || play.kind() == Play.Kind.PUNT;
        double far = play.kind() == Play.Kind.FIELD_GOAL || !Double.isNaN(play.xc()) && Math.abs(play.xc() - play.x0()) > 24 ? FARTHER : NEAR_BY;
        double down = 0;
        if (kick) {
            for (Cue c : show.cues()) {
                if (c.t() > show.snapAt() && (c.what() == Cue.What.CATCH || c.what() == Cue.What.RECOVERY || c.what() == Cue.What.FAIR_CATCH
                        || c.what() == Cue.What.TOUCHBACK || c.what() == Cue.What.OUT_OF_BOUNDS || c.what() == Cue.What.WHISTLE)) {
                    down = c.t();
                    break;
                }
            }
        }
        nextAt = show.extraAt() >= 0 ? show.extraAt() : Double.MAX_VALUE;
        next = show.extraAt() >= 0 ? Math.min(n - 1, (int) Math.ceil(show.extraAt() / STEP - 1e-6)) : n;
        for (int i = 0; i < n; i++) {
            boolean point = i >= next;
            double t = point ? Math.max(i * STEP, nextAt) : i * STEP;
            show.at(t, f);
            double to = play.offense().way();
            // a little more room ahead than behind; at a kick all of the way it will fly
            x[i] = f.ballX + (point ? 6 * play.td().way() : kick && t < down ? 0 : 3 * to);
            s[i] = kick && !point && t < down + 0.4 ? WHOLE : point ? FARTHER : far;
            if (kick && t < show.snapAt() + 1.2) {
                x[i] = f.ballX + to * 22;
            }
        }
        middle = new double[n];
        yard = new double[n];
        smooth(x, middle, 0, next, 0.75);
        smooth(s, yard, 0, next, 0.9);
        smooth(x, middle, next, n, 0.75);
        smooth(s, yard, next, n, 0.9);
        for (int i = 0; i < n; i++) {
            double half = WIDE / 2 / yard[i];
            middle[i] = Math.max(half - PAST, Math.min(100 + PAST - half, middle[i]));
        }
        for (int i = 0; last != null && i < (play.kind().acted() ? Math.min(next, OVER / STEP) : n); i++) {
            double part = play.kind().acted() ? i * STEP / OVER : 0; // in a break it stands still too
            part = part * part * (3 - 2 * part);
            middle[i] = last[0] + (middle[i] - last[0]) * part;
            yard[i] = last[1] + (yard[i] - last[1]) * part;
        }
    }

    /** A bell of {@code wide} seconds to both sides, so that the camera starts before the ball does. */
    private static void smooth(double[] in, double[] out, int from, int to, double wide) {
        int r = (int) Math.round(wide * 2 / STEP);
        for (int i = from; i < to; i++) {
            double sum = 0;
            double all = 0;
            for (int d = -r; d <= r; d++) {
                double w = Math.exp(-0.5 * Math.pow(d * STEP / (wide * 0.7), 2));
                sum += w * in[Math.max(from, Math.min(to - 1, i + d))];
                all += w;
            }
            out[i] = sum / all;
        }
    }

    /** Exactly when the men are in the next scene the camera is too, never a step before or after them. */
    private double at(double[] a, double t) {
        double i = Math.max(0, Math.min(a.length - 1, t / STEP));
        i = t >= nextAt ? Math.max(i, next) : Math.min(i, next - 1);
        int k = (int) i;
        int n = Math.min(a.length - 1, k + 1);
        return a[k] + (a[n] - a[k]) * (i - k);
    }

    /** Where the middle was {@code lag} seconds ago; after a jump, where it is now. */
    double middle(double t, double lag) {
        return at(middle, t >= nextAt ? Math.max(nextAt, t - lag) : t - lag);
    }

    /** Where it looks when it is over. */
    double[] end() {
        return new double[]{middle[middle.length - 1], yard[yard.length - 1]};
    }

    /** The yard line in the middle of the screen. */
    double middle(double t) {
        return at(middle, t);
    }

    /** Blocks to a yard along the field. */
    double yard(double t) {
        return at(yard, t);
    }
}
