package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Where an Easy NPC looker goes to look (0.61.0; pure but for the random numbers it is given): it wanders, this way and
 * that, and never knows where anybody is. More often than not it goes and looks at a hiding place, mostly an easy one, now
 * and then a normal one, never a hard one; else somewhere at random at least {@value #WANDER_MIN} blocks off. It goes to
 * what is near of what it thinks of, and all but the last few places it soon forgets: it may come by again.
 *
 * <p>(It used to go to look near somebody still hidden, more and more often as the time went. No longer: a looker finds
 * what it sees, or it isn't fair.)
 */
final class NpcSeeker implements LookerBrain {

    /** How often it goes to a hiding place, of a hundred; the rest it wanders. */
    static final int SPOT_PCT = 75;
    /** Of this many places it might go to it takes the nearest: it ambles from one thing to the next, not to and fro. */
    static final int THINKS_OF = 4;
    /** How many times as likely an easy place is as a normal one. */
    static final int EASY_TIMES = 3;
    /** A wander goes at least this far from where it is (when the area has such a place). */
    static final double WANDER_MIN = 4.0;
    /** How long it looks about at each place (ticks), and how much longer at most. */
    static final int LOOK_TICKS = 30;
    static final int LOOK_MORE = 20;
    static final int LIFT_TICKS = 24;

    private final List<WalkGrid.Cell> cells;
    private final List<WalkGrid.Cell> spots = new ArrayList<>();
    private final RandomGenerator rng;
    /** The last few places it went to: not there again at once. */
    private final java.util.ArrayDeque<Long> lately = new java.util.ArrayDeque<>();
    static final int REMEMBERS = 6;
    /** In the great house and in Mouse Town there is more to look into, so it wanders less and forgets later. */
    static final int SPOT_PCT_GREAT = 85;
    static final int REMEMBERS_GREAT = 16;
    /** Nor does it dawdle there: it looks about for less than half as long, so a hider hears somebody come by now and then. */
    static final int LOOK_GREAT = 12;
    static final int LOOK_MORE_GREAT = 8;
    static final int LIFT_GREAT = 14;
    /** And of more places it takes the nearest: less of its time goes in walking from one end to the other. */
    static final int THINKS_OF_GREAT = 12;
    private boolean great;

    /**
     * @param cells where it may go: the walk grid's cells inside the area, no seats
     * @param nooks the area's hiding spots
     */
    NpcSeeker(List<WalkGrid.Cell> cells, List<HideNooks.Nook> nooks, RandomGenerator rng) {
        this.cells = List.copyOf(cells);
        this.rng = rng;
        for (HideNooks.Nook n : nooks) {
            great |= n.place() != null;
            SkillLevel level = n.place() == null ? SkillLevel.NORMAL : n.place().level();
            for (int m = 0; m < (level == SkillLevel.EASY ? EASY_TIMES : level == SkillLevel.NORMAL ? 1 : 0); m++) {
                if (!n.potion() && this.cells.contains(n.cell())) { // (it never drinks to look in a mouse hole)
                    spots.add(n.cell());
                }
            }
        }
    }

    List<WalkGrid.Cell> cells() {
        return cells;
    }

    /** The next place to look, from {@code from}; {@code null} only when the area has no place at all. */
    @Override
    public WalkGrid.Cell next(WalkGrid.Point from) {
        if (cells.isEmpty()) {
            return null;
        }
        List<WalkGrid.Cell> among = !spots.isEmpty() && rng.nextInt(100) < (great ? SPOT_PCT_GREAT : SPOT_PCT) ? spots : cells;
        WalkGrid.Cell best = null;
        int thought = 0;
        int thinks = from == null ? 1 : great ? THINKS_OF_GREAT : THINKS_OF;
        for (int tries = 0; tries < 4 * thinks && thought < thinks; tries++) {
            WalkGrid.Cell c = among.get(rng.nextInt(among.size()));
            if (!lately.contains(c.key()) && (from == null || flat(c, from) >= WANDER_MIN)) {
                thought++;
                best = best == null || SweepSeeker.walk(c, from) < SweepSeeker.walk(best, from) ? c : best;
            }
        }
        best = best == null ? cells.get(rng.nextInt(cells.size())) : best;
        lately.addLast(best.key());
        if (lately.size() > (great ? REMEMBERS_GREAT : REMEMBERS)) {
            lately.removeFirst();
        }
        return best;
    }

    /** It keeps no list of what it has seen. */
    @Override
    public int seen(WalkGrid.Point at, float yaw, boolean allRound) {
        return 0;
    }

    @Override
    public boolean cleared(WalkGrid.Cell cell) {
        return false;
    }

    @Override
    public void skip(WalkGrid.Cell cell) {
        // it just goes somewhere else
    }

    @Override
    public void heard(WalkGrid.Point where) {
        // it never listens
    }

    @Override
    public int lookTicks() {
        return great ? LOOK_GREAT + rng.nextInt(LOOK_MORE_GREAT + 1) : LOOK_TICKS + rng.nextInt(LOOK_MORE + 1);
    }

    @Override
    public int liftTicks() {
        return great ? LIFT_GREAT : LIFT_TICKS;
    }

    private static double flat(WalkGrid.Cell c, WalkGrid.Point p) {
        return Math.hypot(c.cx() - p.x(), c.cz() - p.z());
    }
}
