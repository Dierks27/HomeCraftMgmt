package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Step;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One move out of a kind's box ({@link DanceMoves}): a bar, or a few that belong together and stay in order. Pure. What
 * it looks like is read off its own numbers ({@link #looks}), so nobody has to write it down twice.
 *
 * @param name for a grown-up, and to tell two moves apart
 * @param part what it is good for in a dance
 * @param bars its bars in order
 */
record DancePhrase(String name, Part part, List<DanceFigure> bars) {

    /** What a move is good for in a dance. */
    enum Part {
        /** One of those it is known by: a dance opens with one. */
        OPEN,
        /** For anywhere between. */
        MOVE,
        /** A funny big one, for just before the bow. */
        BIG,
        /** A surprise that hardly ever comes. */
        RARE
    }

    /** What the eye sees first in a move. Two moves after one another never have the same. */
    enum Look {
        ROUND, BEHIND, SMALL, HOPS, WADDLE, SHAKE, STEPS, BOB, NOD, BREATH, STILL,
        /** One gesture of its own: which one is in {@link DancePhrase#acts}. */
        ACT
    }

    DancePhrase {
        bars = List.copyOf(bars);
    }

    /** How many bars it takes. */
    int length() {
        return bars.size();
    }

    /** What to do in tick {@code t} of the whole move. */
    Step at(int t) {
        return bars.get(t / DanceFigure.BAR).at(t % DanceFigure.BAR);
    }

    /** The gestures in it. */
    Set<Act> acts() {
        Set<Act> out = EnumSet.noneOf(Act.class);
        for (int t = 0; t < length() * DanceFigure.BAR; t++) {
            Act act = at(t).act();
            if (act != null) {
                out.add(act);
            }
        }
        return out;
    }

    /** How far its numbers go apart, over the whole move or over one bar. */
    private record Reach(double wide, double turned, double high, double nod, double breath, int hops) {
    }

    private Reach reach(int from, int to) {
        double[] least = new double[6];
        double[] most = new double[6];
        int hops = 0;
        for (int t = from; t < to; t++) {
            Step s = at(t);
            double[] now = {s.x(), s.z(), s.yaw(), s.y(), s.pitch(), s.squash()};
            for (int i = 0; i < now.length; i++) {
                least[i] = Math.min(least[i], now[i]);
                most[i] = Math.max(most[i], now[i]);
            }
            hops += s.hop() > 0 ? 1 : 0;
        }
        return new Reach(Math.max(most[0] - least[0], most[1] - least[1]), most[2] - least[2], most[3] - least[3],
                most[4] - least[4], most[5] - least[5], hops);
    }

    /** What one sees first. */
    Look look() {
        Reach r = reach(0, length() * DanceFigure.BAR);
        if (!acts().isEmpty()) {
            return Look.ACT;
        }
        if (r.turned >= 270) {
            return Look.ROUND;
        }
        if (r.turned >= 150) {
            return Look.BEHIND;
        }
        if (r.breath >= 0.15) {
            return Look.SMALL;
        }
        if (r.hops >= 2) {
            return Look.HOPS;
        }
        if (r.turned >= 15) {
            return r.wide >= 0.05 ? Look.WADDLE : Look.SHAKE;
        }
        return r.wide >= 0.1 ? Look.STEPS : r.high >= 0.1 ? Look.BOB : r.nod >= 8 ? Look.NOD
                : r.breath >= 0.02 ? Look.BREATH : Look.STILL;
    }

    /** Everything in it that must not come twice in a row, a spin with hops is both. */
    Set<Look> looks() {
        Set<Look> out = EnumSet.of(look());
        Reach r = reach(0, length() * DanceFigure.BAR);
        if (r.turned >= 270) {
            out.add(Look.ROUND);
        }
        if (r.hops >= 2 * length()) {
            out.add(Look.HOPS);
        }
        return out;
    }

    /** How much goes on in it: more for hops and spins, little for a nod. */
    double lively() {
        double much = 0;
        Step before = Step.STILL;
        for (int t = 0; t < length() * DanceFigure.BAR; t++) {
            Step s = at(t);
            much += Math.hypot(s.x() - before.x(), s.z() - before.z()) + Math.abs(s.y() - before.y())
                    + Math.abs(s.yaw() - before.yaw()) / 300 + Math.abs(s.pitch() - before.pitch()) / 400
                    + (s.hop() > 0 ? 0.6 : 0);
            before = s;
        }
        return much / length();
    }

    /**
     * Whether an animal of this kind can do it and one sees it: a gesture that looks right on a little one, and more
     * than a nod for one whose head never moves ({@link DanceRules#nods}).
     */
    boolean suits(String kind, boolean baby) {
        for (Act act : acts()) {
            if (!DanceRules.looksRight(kind, act, baby)) {
                return false;
            }
        }
        Look look = look();
        if (look == Look.NOD && !DanceRules.nods(kind, baby) || look == Look.SHAKE && !DanceRules.turnsHead(kind, baby)) {
            return false; // all of it would be lost
        }
        for (int bar = 0; bar < length(); bar++) {
            int from = bar * DanceFigure.BAR;
            Reach r = reach(from, from + DanceFigure.BAR);
            boolean act = false;
            for (int t = from; t < from + DanceFigure.BAR; t++) {
                act |= at(t).act() != null;
            }
            if (act || r.wide >= 0.03 || r.high >= 0.1 || r.hops > 0 || r.breath >= 0.02
                    || r.nod >= 8 && DanceRules.nods(kind, baby) || r.turned >= 15 && DanceRules.turnsHead(kind, baby)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the two may come one after the other: they don't look alike. */
    boolean differs(DancePhrase other) {
        Set<Look> both = looks();
        both.retainAll(other.looks());
        both.remove(Look.ACT);
        Set<Act> acts = acts();
        acts.retainAll(other.acts());
        return both.isEmpty() && acts.isEmpty();
    }
}
