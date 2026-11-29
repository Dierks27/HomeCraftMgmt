package com.dierks.homecraft.games.clubhouse;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Where an NPC seeker looks next in Hide and Seek (0.61.0; pure but for its random numbers): a place on the walk grid
 * in the round's area, walked to slowly ({@link HideRules#npcPerTick}), then a look about before the next.
 *
 * <p><b>Fun to be found by, or not.</b> At the start it mostly wanders: a place anywhere in the area, a few blocks from
 * where it is. As the seeking goes on it more and more often goes to look near someone still hidden ({@link #warm}:
 * one look in {@value #WARM_START_PCT} hundredths at first, {@value #WARM_END_PCT} by the end), and a look near someone
 * lands within {@value #NEAR_HIDER} blocks of them, not on them. So a good hiding spot is often still a good one a
 * minute in, and the NPC usually finds a little one before the time is up, but not always; the tests run it many times
 * over the Party Room's real grid to keep it there.
 */
final class NpcSeeker {

    /** How often it goes to look near someone still hidden: at the start of the seeking and at its end (hundredths). */
    static final int WARM_START_PCT = 6;
    static final int WARM_END_PCT = 70;
    /** A look near someone lands within this many blocks of them. */
    static final double NEAR_HIDER = 3.0;
    /** A wander goes at least this far from where it is (when the area has such a place). */
    static final double WANDER_MIN = 4.0;
    /** How long it looks about at each place (ticks), and how much longer at most. */
    static final int LOOK_TICKS = 30;
    static final int LOOK_MORE = 20;

    private final List<WalkGrid.Cell> cells;
    private final RandomGenerator rng;

    /** @param cells where it may go: the walk grid's cells on the party floor's floor inside the area, no seats */
    NpcSeeker(List<WalkGrid.Cell> cells, RandomGenerator rng) {
        this.cells = List.copyOf(cells);
        this.rng = rng;
    }

    List<WalkGrid.Cell> cells() {
        return cells;
    }

    /** How often (0 to 1) a look goes near someone hidden, {@code progress} (0 to 1) into the seeking. */
    static double warm(double progress) {
        double p = Math.max(0, Math.min(1, progress));
        return (WARM_START_PCT + (WARM_END_PCT - WARM_START_PCT) * p) / 100.0;
    }

    /**
     * The next place to look, from {@code from}, {@code progress} into the seeking, with the hiders still hidden at
     * {@code hidden} (their feet). {@code null} only when the area has no place at all.
     */
    WalkGrid.Cell next(WalkGrid.Point from, double progress, List<WalkGrid.Point> hidden) {
        if (cells.isEmpty()) {
            return null;
        }
        if (hidden != null && !hidden.isEmpty() && rng.nextDouble() < warm(progress)) {
            WalkGrid.Point h = hidden.get(rng.nextInt(hidden.size()));
            WalkGrid.Cell near = nearHider(h);
            if (near != null) {
                return near;
            }
        }
        for (int tries = 0; tries < 12; tries++) {
            WalkGrid.Cell c = cells.get(rng.nextInt(cells.size()));
            if (from == null || flat(c, from) >= WANDER_MIN) {
                return c;
            }
        }
        return cells.get(rng.nextInt(cells.size()));
    }

    /** A place within {@link #NEAR_HIDER} of {@code h} (one at random), else the nearest to it. */
    WalkGrid.Cell nearHider(WalkGrid.Point h) {
        List<WalkGrid.Cell> close = new ArrayList<>();
        WalkGrid.Cell nearest = null;
        double best = Double.MAX_VALUE;
        for (WalkGrid.Cell c : cells) {
            double d = flat(c, h);
            if (d <= NEAR_HIDER && Math.abs(c.h() - h.y()) <= HideRules.NPC_UP) {
                close.add(c);
            }
            double d3 = d + Math.abs(c.h() - h.y());
            if (d3 < best) {
                best = d3;
                nearest = c;
            }
        }
        return close.isEmpty() ? nearest : close.get(rng.nextInt(close.size()));
    }

    /** How many ticks it looks about once it gets somewhere. */
    int lookTicks() {
        return LOOK_TICKS + rng.nextInt(LOOK_MORE + 1);
    }

    private static double flat(WalkGrid.Cell c, WalkGrid.Point p) {
        return Math.hypot(c.cx() - p.x(), c.cz() - p.z());
    }
}
