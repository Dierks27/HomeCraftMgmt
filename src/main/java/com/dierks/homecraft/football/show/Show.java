package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One play, ready to be shown: where each of the twenty-two and the ball are at any moment from 0 to {@link #length()}. All
 * worked out beforehand by the {@link Choreographer}, so asking costs next to nothing. Pure, and never changed once made: any
 * thread may look.
 *
 * <p>Men 0 to 10 are the home team, 11 to 21 the away team, the same men from play to play; what each of them plays
 * ({@link Frame#role}) changes. First they come together while the ball is brought (or are together at once, after a
 * {@link Cue.What#CUT}), walk to the line and wait there; then comes the play, and after a touchdown the extra point as a second little scene ({@link #extraAt()}).
 */
public final class Show {

    public static final int MEN = 22;
    /** Men in stripes: one behind the offense, one behind the defense. They fetch the ball between two plays. */
    public static final int OFFICIALS = 2;
    /** A body's width in yards: nobody's middle is closer to somebody else's, but for a moment now and then. */
    public static final double BODY = 1.1;
    /** The edge of what anybody or the ball ever reaches: yards past the goal lines and from the middle of the field. */
    public static final double BEYOND = 13.5;
    /** Only a kick at the goal comes down farther behind it. */
    public static final double KICKED = 17;
    public static final double ASIDE = 29;

    /**
     * One scene: rows of all men and the officials after them, one every {@link Drill#DT} seconds, by man and not by place in the
     * line-up. {@code place}: which place each man has there; {@code named}: his name, as far as it is known.
     */
    record Act(double from, int steps, float[] x, float[] z, float[] heading, float[] head, byte[] body, Role[] role, int[] place, String[] named, Drill.Balls ball) {

        double length() {
            return (steps - 1) * Drill.DT;
        }

        /** The same, beginning at that time. */
        Act at(double when) {
            return new Act(when, steps, x, z, heading, head, body, role, place, named, ball);
        }
    }

    private static final Body[] BODIES = Body.values();
    private static final int ROW = Drill.ALL;

    private final List<Act> acts;
    private final List<Cue> cues;
    private final double snapAt;
    private final double overAt;
    private final double extraAt;
    private final double breaksAt;
    private final Side offense;
    /** Whether the clock of the game goes on after it. */
    private final boolean clockRuns;

    Show(List<Act> acts, List<Cue> cues, double snapAt, double extraAt, Side offense) {
        this(acts, cues, 0, snapAt, extraAt, offense, false);
    }

    Show(List<Act> acts, List<Cue> cues, double breaksAt, double snapAt, double extraAt, Side offense, boolean clockRuns) {
        this.clockRuns = clockRuns;
        this.breaksAt = breaksAt;
        this.acts = List.copyOf(acts);
        List<Cue> sorted = new ArrayList<>(cues);
        sorted.sort((a, b) -> Double.compare(a.t(), b.t()));
        this.cues = Collections.unmodifiableList(sorted);
        this.snapAt = snapAt;
        this.extraAt = extraAt;
        this.offense = offense;
        double over = length();
        for (Cue c : this.cues) {
            if (c.what() == Cue.What.WHISTLE) {
                over = c.t();
                break;
            }
        }
        this.overAt = over;
    }

    /** Seconds, all in all. */
    public double length() {
        Act last = acts.get(acts.size() - 1);
        return last.from + last.length();
    }

    /**
     * When they break the huddle, or come on for a kick: from here on the ball lies at its spot, and it is five or six seconds to
     * the snap. Who shows a play alone, or once more, begins here; before it they only come together while the ball is brought.
     * 0 when the show begins with it.
     */
    public double breaksAt() {
        return breaksAt;
    }

    /** When the ball is snapped or the kicker starts to run; before it they line up. */
    public double snapAt() {
        return snapAt;
    }

    /** When the play is over (not yet its extra point): only now may its end be told. */
    public double overAt() {
        return overAt;
    }

    /** When the extra point's own little scene begins, or -1. */
    public double extraAt() {
        return extraAt;
    }

    /** What happens when, in order. */
    public List<Cue> cues() {
        return cues;
    }

    /** Fills the frame with the moment {@code t}; before the beginning the first one, after the end the last. */
    public void at(double t, Frame into) {
        Act act = acts.get(0);
        for (int i = 1; i < acts.size(); i++) {
            if (t >= acts.get(i).from) {
                act = acts.get(i);
            }
        }
        double at = Math.max(0, Math.min(act.steps - 1, (t - act.from) / Drill.DT));
        if (Double.isNaN(at)) {
            at = 0;
        }
        int k = Math.min(act.steps - 1, (int) at);
        int n = Math.min(act.steps - 1, k + 1);
        double s = at - k;
        int a = k * ROW;
        int b = n * ROW;
        for (int i = 0; i < MEN; i++) {
            into.x[i] = act.x[a + i] + (act.x[b + i] - act.x[a + i]) * s;
            into.z[i] = act.z[a + i] + (act.z[b + i] - act.z[a + i]) * s;
            into.heading[i] = act.heading[a + i] + (act.heading[b + i] - act.heading[a + i]) * s;
            into.head[i] = act.head[a + i] + (act.head[b + i] - act.head[a + i]) * s;
            into.body[i] = BODIES[act.body[a + i]];
            into.role[i] = act.role[i];
            into.place[i] = act.place[i];
            into.named[i] = act.named[i];
        }
        for (int i = 0; i < OFFICIALS; i++) {
            int m = MEN + i;
            into.officialX[i] = act.x[a + m] + (act.x[b + m] - act.x[a + m]) * s;
            into.officialZ[i] = act.z[a + m] + (act.z[b + m] - act.z[a + m]) * s;
            into.officialHeading[i] = act.heading[a + m] + (act.heading[b + m] - act.heading[a + m]) * s;
            into.officialBody[i] = BODIES[act.body[a + m]];
        }
        Drill.Balls o = act.ball;
        into.ballX = o.u()[k] + (o.u()[n] - o.u()[k]) * s;
        into.ballZ = o.r()[k] + (o.r()[n] - o.r()[k]) * s;
        into.ballY = o.h()[k] + (o.h()[n] - o.h()[k]) * s;
        int has = o.holder()[k];
        into.holder = has < MEN ? has : -1;
        into.officialBall = has < MEN ? -1 : has - MEN;
        into.name = o.name()[k];
    }

    /** Where everybody is left standing: the next play begins there. */
    public Stance end() {
        return stance(length());
    }

    /** Where everybody is at that moment: the next play may begin there too. */
    public Stance stance(double t) {
        Frame f = new Frame();
        at(t, f);
        Stance s = new Stance();
        for (int i = 0; i < MEN; i++) {
            s.x[i] = f.x[i];
            s.z[i] = f.z[i];
            s.heading[i] = f.heading[i];
            s.body[i] = f.body[i];
            s.role[i] = f.role[i];
            s.place[i] = f.place[i];
            s.named[i] = f.named[i];
        }
        for (int i = 0; i < OFFICIALS; i++) {
            s.x[MEN + i] = f.officialX[i];
            s.z[MEN + i] = f.officialZ[i];
            s.heading[MEN + i] = f.officialHeading[i];
            s.body[MEN + i] = Body.STANDING;
        }
        s.ballX = f.ballX;
        s.ballZ = f.ballZ;
        s.ballY = f.ballY;
        s.holder = f.holder;
        s.name = f.name;
        s.offense = offense;
        s.clockRuns = clockRuns;
        return s;
    }
}
