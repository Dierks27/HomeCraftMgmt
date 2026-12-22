package com.dierks.homecraft.games.clubhouse;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * A helper hiding sneaks to another spot (0.68.0; pure): on Normal once a round and on Hard twice (config), when a
 * looker has come close but has no line to it ({@link HideRules#sneakNow}), to a spot it can reach without anyone
 * seeing it go.
 *
 * <p><b>Where to</b> ({@link #where}): a hiding spot nobody has, {@value #FAR} blocks or more from where it is and from
 * every looker, further from the nearest looker than it is now, and with a walk there that no looker has a line to at
 * any point ({@link #unseen}: every half block of the way, from where each looker stands now, whichever way they face).
 * The best such spot of the first few it tries; none: it stays where it is.
 *
 * <p><b>On the way</b> the live game looks again before every step ({@link #mayStep}): a looker with a line to where it
 * is or to where the step would take it, and it freezes, crouched, until they have none. So nobody ever sees it move.
 */
final class HideSneak {

    /** A new spot is at least this far from the old one and from every looker (blocks). */
    static final double FAR = 5.0;
    /** How many spots it tries to find a way to, best first (each a whole route over the Clubhouse: few, on purpose). */
    static final int TRIES = 3;
    /** How far apart the points of a way are looked at (blocks). */
    static final double SAMPLE = 0.5;

    private HideSneak() {
    }

    /** Whether any of {@code lookers} (their feet) has a line to a crouched body with feet at {@code at}. */
    static boolean seen(HideSight sight, WalkGrid.Point at, Collection<WalkGrid.Point> lookers) {
        for (WalkGrid.Point l : lookers) {
            if (sight.sees(l, at)) {
                return true;
            }
        }
        return false;
    }

    /** Whether no looker has a line to any point of {@code route}, every {@value #SAMPLE} blocks of it. */
    static boolean unseen(HideSight sight, List<RegularWalk.Leg> route, Collection<WalkGrid.Point> lookers) {
        if (route == null) {
            return false;
        }
        for (RegularWalk.Leg leg : route) {
            List<WalkGrid.Point> ps = leg.points();
            for (int i = 0; i < ps.size(); i++) {
                WalkGrid.Point a = ps.get(i);
                if (seen(sight, a, lookers)) {
                    return false;
                }
                if (i + 1 == ps.size()) {
                    break;
                }
                WalkGrid.Point b = ps.get(i + 1);
                double len = Math.hypot(b.x() - a.x(), b.z() - a.z());
                int n = (int) Math.ceil(len / SAMPLE);
                for (int s = 1; s < n; s++) {
                    double f = s / (double) n;
                    WalkGrid.Point p = new WalkGrid.Point(a.x() + (b.x() - a.x()) * f, a.y() + (b.y() - a.y()) * f,
                            a.z() + (b.z() - a.z()) * f);
                    if (seen(sight, p, lookers)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** A spot to sneak to and the way there. */
    record Plan(HideNooks.Nook to, List<RegularWalk.Leg> route) {
    }

    /**
     * Where a helper at {@code at} sneaks to, or {@code null}: stay.
     *
     * @param pool    the area's spots, best first
     * @param taken   the spots the other helpers have (or are going to)
     * @param lookers where everyone who may find stands now (their feet)
     */
    static Plan where(List<HideNooks.Nook> pool, WalkGrid.Point at, Collection<HideNooks.Nook> taken,
                      List<WalkGrid.Point> lookers, RegularWays ways, HideSight sight) {
        if (lookers.isEmpty()) {
            return null;
        }
        double nearest = nearest(at, lookers);
        List<HideNooks.Nook> ok = new ArrayList<>();
        for (HideNooks.Nook n : pool) {
            WalkGrid.Point p = n.point();
            if (flat(p, at) < FAR || nearest(p, lookers) < Math.max(FAR, nearest + 1)) {
                continue;
            }
            boolean free = true;
            for (HideNooks.Nook t : taken) {
                free &= t.key() != n.key() && flat(t.point(), p) >= HideNooks.APART;
            }
            if (free) {
                ok.add(n);
            }
        }
        for (int i = 0; i < ok.size() && i < TRIES; i++) {
            HideNooks.Nook n = ok.get(i);
            List<RegularWalk.Leg> route = ways.route(at, n.point(), null);
            if (route != null && unseen(sight, route, lookers)) {
                return new Plan(n, route);
            }
        }
        return null;
    }

    /**
     * Whether a sneaking helper takes its next step, from {@code at} to {@code next} (pure): only when no looker has a
     * line to either.
     */
    static boolean mayStep(HideSight sight, WalkGrid.Point at, WalkGrid.Point next, Collection<WalkGrid.Point> lookers) {
        return !seen(sight, at, lookers) && !seen(sight, next, lookers);
    }

    /** A sneaking helper frozen this long (ticks) gives up and hides where it is. */
    static final int FROZEN_MAX = 100;

    /**
     * A helper on its way to another spot (pure): a step a tick at a sneak's pace, and none at all while a looker has a
     * line to where it is or to where the step would take it ({@link #mayStep}; the live game adds what the real world's
     * own ray says). Frozen {@value #FROZEN_MAX} ticks on end, it gives up and hides where it stands.
     */
    static final class Walk {

        /** What a tick did. */
        enum Did {
            STEPPED, FROZE, ARRIVED, GAVE_UP
        }

        private final RegularWalk walk;
        private final HideSight sight;
        private WalkGrid.Point at;
        private float yaw;
        private int frozen;

        Walk(List<RegularWalk.Leg> route, float yaw, HideSight sight) {
            this.walk = new RegularWalk(route, yaw, HideRules.perTick(HideRules.SNEAK_SPEED, HideRules.SWEEP_MAX));
            this.sight = sight;
            this.at = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
            this.yaw = walk.yaw();
        }

        WalkGrid.Point at() {
            return at;
        }

        float yaw() {
            return yaw;
        }

        /**
         * One tick, with the lookers where they stand now (their feet); {@code watched}: the live world says someone
         * has a line to its body (always false in a test).
         */
        Did tick(Collection<WalkGrid.Point> lookers, boolean watched) {
            if (walk.done()) {
                return Did.ARRIVED;
            }
            if (watched || !mayStep(sight, at, walk.peek(), lookers)) {
                return ++frozen > FROZEN_MAX ? Did.GAVE_UP : Did.FROZE;
            }
            frozen = 0;
            walk.step();
            at = new WalkGrid.Point(walk.x(), walk.y(), walk.z());
            yaw = walk.yaw();
            return walk.done() ? Did.ARRIVED : Did.STEPPED;
        }
    }

    /** How far the nearest of {@code lookers} is from {@code p} along the floor. */
    static double nearest(WalkGrid.Point p, Collection<WalkGrid.Point> lookers) {
        double best = Double.MAX_VALUE;
        for (WalkGrid.Point l : lookers) {
            best = Math.min(best, flat(p, l));
        }
        return best;
    }

    private static double flat(WalkGrid.Point a, WalkGrid.Point b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }
}
