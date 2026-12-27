package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;

import java.util.List;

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
    /** The steps where the picture jumps. */
    private final boolean[] jump;

    Lens(Play play, Show show) {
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
        for (int i = 0; i < n; i++) {
            double t = i * STEP;
            show.at(t, f);
            boolean point = show.extraAt() >= 0 && t >= show.extraAt();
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
        jump = new boolean[n];
        List<Cue> cues = show.cues();
        int from = 0;
        for (int i = 1; i <= n; i++) {
            if (i == n || cut(cues, i)) {
                smooth(x, middle, from, i, 0.75);
                smooth(s, yard, from, i, 0.9);
                from = i;
                if (i < n) {
                    jump[i] = true;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            double half = WIDE / 2 / yard[i];
            middle[i] = Math.max(half - PAST, Math.min(100 + PAST - half, middle[i]));
        }
    }

    /** Is everybody somewhere else from this step on? Then the picture jumps too, and is not smoothed across it. */
    private static boolean cut(List<Cue> cues, int step) {
        for (Cue c : cues) {
            if (c.what() == Cue.What.CUT && Math.ceil(c.t() / STEP - 1e-6) == step) {
                return true;
            }
        }
        return false;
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

    private double at(double[] a, double t) {
        double i = Math.max(0, Math.min(a.length - 1, t / STEP));
        int k = (int) i;
        int n = Math.min(a.length - 1, k + 1);
        return jump[n] ? a[k] : a[k] + (a[n] - a[k]) * (i - k);
    }

    /** Where the middle was {@code lag} seconds ago; after a jump, where it is now. */
    double middle(double t, double lag) {
        int now = (int) Math.max(0, Math.min(middle.length - 1, t / STEP));
        for (int k = (int) Math.max(0, Math.min(middle.length - 1, (t - lag) / STEP)) + 1; k <= now; k++) {
            if (jump[k]) {
                return at(middle, t);
            }
        }
        return at(middle, t - lag);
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
