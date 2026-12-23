package com.dierks.homecraft.games.gen.dropper;

import java.util.List;

/**
 * A player who knows the way: the robustness half of the proof for the line kinds ({@link
 * DropRules.Level#line}), as {@link DropPilot} is for E, M, H and X.
 *
 * <p><b>Why another pilot.</b> On a line kind the holes lie too far apart for someone who only turns
 * toward the next hole once the last is behind: whoever falls there reads the line a few plates ahead and
 * is already on the way. So this pilot follows the path the witness flew, starting anywhere along the
 * ledge, a little late and a little off.
 *
 * <p><b>How it steers.</b> Each tick it works out how high its feet will be {@value #AHEAD} ticks on,
 * finds the point of the path at that height (or, when it is late, the point that many ticks before it),
 * and pushes toward it, allowing for where its own drift will have carried it by then. Within
 * {@value #BAND} blocks it lets go. The first tick is the walk-off itself, as for every pilot. Walking
 * acceleration only.
 */
public final class LinePilot implements DropRun.Controller {

    /** How many ticks ahead it looks. */
    static final int AHEAD = 5;
    /** It lets go when it would drift this close to the line. */
    static final double BAND = 0.09;
    /** How far a body drifts in {@link #AHEAD} ticks per unit of speed once it lets go. */
    static final double REACH = reach();

    private final List<double[]> path;
    private final int late;
    private final double cos;
    private final double sin;
    private double[] held;

    /**
     * A pilot that walked off heading (fx, fz) and follows {@code path} (the feet after every sub-step,
     * {x, y, z, tick}, as {@link DropRun.Result#path} gives it), {@code late} ticks behind, holding every
     * key {@code aimDegrees} off.
     */
    public LinePilot(List<double[]> path, int late, double aimDegrees, double fx, double fz) {
        this.path = path;
        this.late = Math.max(0, late);
        double a = StrictMath.toRadians(aimDegrees);
        this.cos = StrictMath.cos(a);
        this.sin = StrictMath.sin(a);
        this.held = new double[]{fx, fz};
    }

    private static double reach() {
        double sum = 0;
        double keeps = 1;
        for (int i = 0; i < AHEAD; i++) {
            sum += keeps;
            keeps *= DropSim.AIR_DRAG;
        }
        return sum;
    }

    /** The point of {@code path} a body aims for: at the height it will have {@link #AHEAD} ticks on, less {@code late} ticks. */
    static double[] at(List<double[]> path, DropSim.Body b, int late) {
        double y = b.y();
        double vy = b.vy();
        for (int i = 0; i < AHEAD; i++) {
            y += vy;
            vy = (vy - DropSim.GRAVITY) * DropSim.VERTICAL_DRAG;
        }
        // the path only ever goes down: the first point no higher than that
        int lo = 0;
        int hi = path.size() - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (path.get(mid)[1] > y) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return path.get(Math.max(0, lo - DropRun.SUB_STEPS * late));
    }

    @Override
    public double[] input(int tick, DropSim.Body body) {
        if (tick == 0) {
            return held; // the walk-off itself
        }
        double[] goal = at(path, body, late);
        double ex = goal[0] - body.x() - body.vx() * REACH;
        double ez = goal[2] - body.z() - body.vz() * REACH;
        double len = Math.sqrt(ex * ex + ez * ez);
        if (len < BAND) {
            held = new double[]{0, 0};
        } else {
            held = new double[]{(ex * cos - ez * sin) / len, (ex * sin + ez * cos) / len};
        }
        return held;
    }
}
