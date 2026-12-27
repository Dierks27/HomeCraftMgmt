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
 * ({@link Frame#role}) changes. First they jog to the line (or are there at once, after a {@link Cue.What#CUT}), then comes
 * the play, and after a touchdown the extra point as a second little scene ({@link #extraAt()}).
 */
public final class Show {

    public static final int MEN = 22;
    /** A body's width in yards: nobody's middle is ever closer to somebody else's. */
    public static final double BODY = 1.0;
    /** The edge of what anybody or the ball ever reaches: yards past the goal lines and from the middle of the field. */
    public static final double BEYOND = 13.5;
    public static final double ASIDE = 29;

    /** One scene: rows of all men, one every {@link Drill#DT} seconds, by man and not by place in the line-up. */
    record Act(double from, int steps, float[] x, float[] z, float[] heading, byte[] body, Role[] role, Drill.Balls ball) {

        double length() {
            return (steps - 1) * Drill.DT;
        }
    }

    private static final Body[] BODIES = Body.values();

    private final List<Act> acts;
    private final List<Cue> cues;
    private final double snapAt;
    private final double overAt;
    private final double extraAt;
    private final Side offense;

    Show(List<Act> acts, List<Cue> cues, double snapAt, double extraAt, Side offense) {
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
        int a = k * MEN;
        int b = n * MEN;
        for (int i = 0; i < MEN; i++) {
            into.x[i] = act.x[a + i] + (act.x[b + i] - act.x[a + i]) * s;
            into.z[i] = act.z[a + i] + (act.z[b + i] - act.z[a + i]) * s;
            into.heading[i] = act.heading[a + i] + (act.heading[b + i] - act.heading[a + i]) * s;
            into.body[i] = BODIES[act.body[a + i]];
            into.role[i] = act.role[i];
        }
        Drill.Balls o = act.ball;
        into.ballX = o.u()[k] + (o.u()[n] - o.u()[k]) * s;
        into.ballZ = o.r()[k] + (o.r()[n] - o.r()[k]) * s;
        into.ballY = o.h()[k] + (o.h()[n] - o.h()[k]) * s;
        into.holder = o.holder()[k];
        into.name = o.name()[k];
    }

    /** Where everybody is left standing: the next play begins there. */
    public Stance end() {
        Frame f = new Frame();
        at(length(), f);
        Stance s = new Stance();
        for (int i = 0; i < MEN; i++) {
            s.x[i] = f.x[i];
            s.z[i] = f.z[i];
            s.heading[i] = f.heading[i];
            s.role[i] = f.role[i];
        }
        s.ballX = f.ballX;
        s.ballZ = f.ballZ;
        s.ballY = f.ballY;
        s.offense = offense;
        return s;
    }
}
