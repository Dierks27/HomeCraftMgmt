package com.dierks.homecraft.unicorn;

import org.joml.Vector3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * One unicorn's band as it is laid, as plain sums with no server: told tick by tick where the unicorn is, it remembers the
 * way, evens it out and cuts it into the sheets of {@link TrailRules}.
 *
 * <p>The server hears of a ridden horse by fits and starts, twice in a tick or not at all, and small hands pull hard at the
 * mouse: so the band goes along the mean of a few places, and a spin on the spot becomes a round loop.
 */
final class TrailLine {

    /** Where it has been and the band hasn't yet, the oldest first. */
    private final Deque<Vector3d> ahead = new ArrayDeque<>();
    /** The last ones the band has gone by. */
    private final Deque<Vector3d> passed = new ArrayDeque<>();
    /** Where the band ends, the way its last piece went, what is to its right, and how it leans. */
    private Vector3d end;
    private Vector3d way;
    private Vector3d right = new Vector3d(1, 0, 0);
    private double leans = Double.NaN;
    /**
     * Time in which it may have flown on without a word of it (seconds). After it has stood still a server often runs a whole
     * tick before it hears what her game did meanwhile, and then of some of it and of the rest: so this is kept, runs out by
     * itself, and is used up by the steps that come.
     */
    private double unheard;

    /**
     * It is at {@code now}, {@code seconds} after it was last told of.
     *
     * @param flies it is in a flight: a long step may be a hitch of the server, and the way between is filled in
     * @return false if it can't have come there by itself, and no band leads there
     */
    boolean goesTo(Vector3d now, double seconds, boolean flies) {
        unheard = Math.min(TrailRules.FURTHEST / TrailRules.FASTEST, unheard * TrailRules.RUNS_OUT + seconds);
        Vector3d last = ahead.isEmpty() ? passed.peekLast() : ahead.peekLast();
        if (last == null) {
            ahead.addLast(new Vector3d(now));
            return true;
        }
        double step = last.distance(now);
        if (step > TrailRules.JUMPS && !(flies && TrailRules.flown(step, unheard))) {
            return false;
        }
        if (step < TrailRules.STILL) {
            return true; // it hangs in a web, or stands
        }
        unheard = Math.max(0, unheard - step / TrailRules.FASTEST);
        int parts = (int) Math.ceil(step / TrailRules.STEP);
        for (int i = 1; i < parts; i++) {
            ahead.addLast(new Vector3d(last).lerp(now, i / (double) parts));
        }
        ahead.addLast(new Vector3d(now));
        return true;
    }

    /** Only the last {@code places} are remembered. */
    void keeps(int places) {
        while (ahead.size() > places) {
            ahead.removeFirst();
        }
    }

    /** How many places the band goes on by in one tick: one, or more while it catches up with the unicorn. */
    int steps() {
        return Math.min(4, 1 + ahead.size() / 6);
    }

    /** The next place of the band, or null while that would be under the saddle of the unicorn at {@code now}. */
    Vector3d next(Vector3d now) {
        if (ahead.isEmpty() || ahead.peekFirst().distance(now) <= TrailRules.BEHIND) {
            return null;
        }
        Vector3d at = ahead.removeFirst();
        List<Vector3d> before = new ArrayList<>(passed);
        List<Vector3d> after = new ArrayList<>(TrailRules.EVENS);
        for (Vector3d p : ahead) {
            if (after.size() == TrailRules.EVENS) {
                break;
            }
            after.add(p);
        }
        Vector3d even = TrailRules.mean(before, at, after);
        passed.addLast(at);
        if (passed.size() > TrailRules.EVENS) {
            passed.removeFirst();
        }
        return even;
    }

    /** Whether a piece is cut here, at {@code to}. The first place of all is where the band begins. */
    boolean cuts(Vector3d to) {
        if (end == null) {
            end = to;
            return false;
        }
        Vector3d on = new Vector3d(to).sub(end);
        return TrailRules.cuts(on.length(), TrailRules.turned(way, on));
    }

    /** Whether the band has begun. */
    boolean begun() {
        return end != null;
    }

    /** The piece from the band's end to {@code to}: its two sides. {@code sights}: {@link TrailRules#lean}. */
    TrailRules.Sheet[] lay(Vector3d to, List<Vector3d> sights) {
        Vector3d on = new Vector3d(to).sub(end);
        double bends = TrailRules.turned(way, on) / Math.max(on.length(), TrailRules.SHORT);
        right = TrailRules.right(new Vector3d(on).normalize(), right);
        leans = TrailRules.lean(leans, on, right, sights, bends);
        TrailRules.Sheet[] sides = {TrailRules.sheet(end, to, way, right, leans, true),
                TrailRules.sheet(end, to, way, right, leans, false)};
        way = on;
        end = to;
        return sides;
    }
}
