package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;

/**
 * The camera high at the side line: which part of the field the screen shows at a moment of a {@link Show}. It follows the
 * ball as a good camera man does, knowing a little beforehand where it goes: as near as it can be with everything in the picture
 * that matters, farther off for a long pass and a kick. The far side line is always seen; the near one may lie under the score
 * strip while nobody who matters is there. Pure, worked out once for a show.
 */
final class Lens {

    /** The screen's own measures: everything of the picture is in these blocks. */
    static final double WIDE = 11;
    static final double HIGH = 6;

    /** Where the far side line is on the screen: over it only the crowd. */
    static final double FAR = 5.2;
    /** Half the field's width in yards. */
    static final double HALF = 26.65;

    /** Blocks up the screen to a yard across the field with all of it in the picture, and at most: the camera a little higher. */
    static final double ACROSS = 4.41 / (2 * HALF);
    private static final double STEEPEST = 0.1;

    /** Blocks to a yard along the field, at most: then for a field goal, for the extra point, and at least: a kick or a long pass. */
    private static final double NEAR_BY = 0.3;
    private static final double GOAL = 0.26;
    private static final double POINT = 0.25;
    private static final double WHOLE = 0.2;
    /** A kick is followed as near as a long pass is not: it is the ball one looks at, and the men are not to be specks. */
    private static final double KICKED = 0.245;
    /** Yards to both sides of where the ball was a moment ago and will be in a moment. */
    private static final double SEEN = 11;
    private static final double PAST_TIME = 0.4;
    private static final double AHEAD = 1.3;
    /** Whoever is this near to the ball must be seen from head to foot. */
    private static final double MATTERS = 13;
    /** Grass shown past the end lines at most, yards. */
    private static final double PAST = 14;
    /** And for a kick at the goal: it comes down behind it. */
    private static final double BEHIND = 18;
    /** The near post is drawn so far behind the end line, yards. */
    static final double POSTS = 1.75;

    private static final double STEP = 0.05;

    private final double[] middle;
    private final double[] yard;
    private final double[] across;
    /** The first step of the extra point's scene, where the picture jumps, and when that is. */
    private final int next;
    private final double nextAt;

    /** How long it takes to come over from where it looked last, seconds. */
    private static final double OVER = 2.2;

    /** @param last where the camera looked when the play before was over: {@link #end}, or null */
    Lens(Play play, Show show, double[] last) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        double[] x = new double[n];
        double[] s = new double[n];
        double[] a = new double[n];
        double[] ball = new double[n];
        Frame f = new Frame();
        boolean kick = play.kind() == Play.Kind.KICKOFF || play.kind() == Play.Kind.PUNT;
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
            double t = time(i);
            show.at(t, f);
            ball[i] = f.ballX;
            double near = f.ballZ;
            for (int m = 0; m < Show.MEN; m++) {
                if (t < show.snapAt() + 0.3 || kick && t < down || Math.hypot(f.x[m] - f.ballX, f.z[m] - f.ballZ) < MATTERS) {
                    near = Math.max(near, f.z[m]);
                }
            }
            a[i] = Math.max(ACROSS * 0.93, Math.min(STEEPEST, ACROSS * 2 * HALF / (HALF + near + 2)));
        }
        for (int i = 0; i < n; i++) {
            boolean point = i >= next;
            double t = time(i);
            double from = ball[i];
            double to = ball[i];
            for (int k = Math.max(point ? next : 0, i - (int) (PAST_TIME / STEP)); k < Math.min(point ? n : next, i + AHEAD / STEP); k++) {
                from = Math.min(from, ball[k]);
                to = Math.max(to, ball[k]);
            }
            int way = play.offense().way();
            // a little more room ahead than behind; at a kick all of the way it will fly
            x[i] = kick && t < down && !point ? ball[i] : (from + to) / 2 + (point ? 6 * play.td().way() : 2.5 * way);
            s[i] = kick && !point && t < down + 0.4 ? KICKED
                    : Math.max(WHOLE, Math.min(point ? POINT : play.kind() == Play.Kind.FIELD_GOAL ? GOAL : NEAR_BY, WIDE / (to - from + 2 * SEEN)));
            if (kick && t < show.snapAt() + 1.2) {
                x[i] = ball[i] + way * (play.kind() == Play.Kind.PUNT ? 12 : 17);
            }
        }
        for (int i = 0; i < next && play.kind() == Play.Kind.PUNT && time(i) < show.snapAt(); i++) {
            x[i] = ball[i] + play.offense().way() * 5; // while they line up the punter is to be seen too
        }
        middle = new double[n];
        yard = new double[n];
        across = new double[n];
        for (int part = 0; part < 2; part++) {
            int from = part == 0 ? 0 : next;
            int to = part == 0 ? next : n;
            smooth(s, yard, from, to, 0.9);
            for (int i = from; i < to; i++) {
                double half = WIDE / 2 / yard[i];
                x[i] += x[i] < 50 ? -more(half - x[i] - 10) : more(x[i] + half - 110);
            }
            smooth(x, middle, from, to, 0.75);
            smooth(a, across, from, to, 0.9);
        }
        for (int i = 0; i < n; i++) {
            double half = WIDE / 2 / yard[i];
            double past = i >= next || play.kind() == Play.Kind.FIELD_GOAL ? BEHIND : PAST;
            middle[i] = Math.max(half - past, Math.min(100 + past - half, middle[i]));
        }
        for (int i = 0; last != null && i < (play.kind().acted() ? Math.min(next, OVER / STEP) : n); i++) {
            double part = play.kind().acted() ? i * STEP / OVER : 0; // in a break it stands still too
            part = part * part * (3 - 2 * part);
            middle[i] = last[0] + (middle[i] - last[0]) * part;
            yard[i] = last[1] + (yard[i] - last[1]) * part;
            across[i] = last[2] + (across[i] - last[2]) * part;
        }
    }

    /**
     * How much farther to look when so many yards are seen past an end line: where that line is in the picture, all of its goal is too.
     * The ball lies on whole yards, and the line then a sixth of a yard outside the picture or a whole one more: the step is between.
     */
    private static double more(double past) {
        return Math.max(0, Math.min((past + 1) * 3, 1) * (POSTS - past));
    }

    /** When a step is; the first of the extra point's scene is exactly at its beginning. */
    private double time(int i) {
        return i >= next ? Math.max(i * STEP, nextAt) : i * STEP;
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
        return new double[]{middle[middle.length - 1], yard[yard.length - 1], across[across.length - 1]};
    }

    /** The yard line in the middle of the screen. */
    double middle(double t) {
        return at(middle, t);
    }

    /** Blocks to a yard along the field. */
    double yard(double t) {
        return at(yard, t);
    }

    /** Blocks up the screen to a yard across it. */
    double across(double t) {
        return at(across, t);
    }
}
