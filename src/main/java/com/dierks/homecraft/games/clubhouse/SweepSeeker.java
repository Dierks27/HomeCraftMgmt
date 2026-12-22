package com.dierks.homecraft.games.clubhouse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Where a Normal or Hard NPC seeker looks next in Hide and Seek (0.66.0; pure but for its random numbers. The owner:
 * "we need much better finders"): a methodical search of the round's area, where Easy's seeker ({@link NpcSeeker})
 * wanders.
 *
 * <p><b>What it has looked into.</b> Every place a hider could stand (the walk grid's cells in the area) starts
 * <i>open</i>. A place is <i>cleared</i> when the looker has seen into it: within its view, nothing in the way
 * ({@link HideSight}), and in front of it while it walks ({@link HideRules#VIEW_HALF} degrees either side) or anywhere
 * round it when it stops and looks about ({@link #seen}). It never goes back to a cleared place.
 *
 * <p><b>Where it goes</b> ({@link #next}): room by room. The area is cut into squares of {@value #SECTOR} blocks; it
 * finishes the one it is in before the next, and takes the nearest one after. In a square it goes to the hiding spots
 * first ({@link HideNooks}: the nearer, and the better the spot the sooner), then to whatever is still open. Each
 * round it fancies some spots a little more than others ({@value #SPOT_TASTE} blocks' worth at most, drawn once when
 * the round starts), so it does not walk the same way round after round and nobody can learn where it looks last.
 * Normal now and then goes to look somewhere else instead ({@code wander}), so it is less sure than Hard.
 *
 * <p><b>Unless a hider could have moved there.</b> When a hider still hidden has moved to a new place
 * ({@link #moved}), every cleared place within {@value #REOPEN} blocks of where they are now is open again; when the
 * looker heard them ({@link #heard}: Hard only), it goes to look there next. When nothing is left open and someone is
 * still hidden, everything it cannot see from where it stands is open again and it starts over.
 *
 * <p>It only ever decides where to walk and look. Finding someone is the live game's: near enough, in view, and a
 * clear line to them through the real blocks; never through a wall.
 */
final class SweepSeeker {

    /** The side of a square of the area (blocks): the Clubhouse's rooms are two of them wide. */
    static final int SECTOR = 8;
    /** How far round a hider's new place the cleared places are open again. */
    static final double REOPEN = 7.0;
    /** How much sooner a better hiding spot is gone to: this many blocks nearer for each point of its score. */
    static final double SPOT_PULL = 0.5;
    /** How much later (blocks, at most) a spot it fancies less this round is gone to. */
    static final double SPOT_TASTE = 4.0;
    /** How long it looks about at a place (ticks), how much longer at most, and a glance on the way. */
    static final int LOOK_TICKS = 14;
    static final int LOOK_MORE = 10;
    static final int GLANCE = 6;

    private final List<WalkGrid.Cell> cells;
    private final Map<Long, WalkGrid.Cell> byKey = new HashMap<>();
    private final Map<Long, Double> spots = new HashMap<>();
    private final Set<Long> open = new HashSet<>();
    private final HideSight sight;
    private final double view;
    private final double wander;
    private final RandomGenerator rng;
    private final int ox;
    private final int oz;
    private WalkGrid.Point heard;
    private int sweeps;

    /**
     * @param cells  where a hider could be: the walk grid's cells on the party floor's floor inside the area, no seats
     * @param nooks  the area's hiding spots ({@link HideNooks#of})
     * @param view   how far it sees into a place (blocks)
     * @param wander how often (0 to 1) it goes somewhere at random instead of the next place in order
     */
    SweepSeeker(List<WalkGrid.Cell> cells, List<HideNooks.Nook> nooks, HideSight sight, double view, double wander,
                RandomGenerator rng) {
        this.cells = List.copyOf(cells);
        this.sight = sight;
        this.view = view;
        this.wander = wander;
        this.rng = rng;
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        for (WalkGrid.Cell c : cells) {
            byKey.put(c.key(), c);
            open.add(c.key());
            minX = Math.min(minX, c.x());
            minZ = Math.min(minZ, c.z());
        }
        this.ox = cells.isEmpty() ? 0 : Math.floorDiv(minX, SECTOR) * SECTOR;
        this.oz = cells.isEmpty() ? 0 : Math.floorDiv(minZ, SECTOR) * SECTOR;
        for (HideNooks.Nook n : nooks) {
            if (byKey.containsKey(n.key())) {
                // how many blocks nearer this spot counts as, this round
                spots.put(n.key(), SPOT_PULL * n.score() - rng.nextDouble() * SPOT_TASTE);
            }
        }
    }

    /** How many places are still open. */
    int left() {
        return open.size();
    }

    /** Whether {@code cell} has been looked into (and not opened again since). */
    boolean cleared(WalkGrid.Cell cell) {
        return cell != null && byKey.containsKey(cell.key()) && !open.contains(cell.key());
    }

    /** How many times it has been through everything and started over. */
    int sweeps() {
        return sweeps;
    }

    /** The square of the area a place is in. */
    long sector(double x, double z) {
        return ((long) Math.floorDiv((int) Math.floor(x) - ox, SECTOR) << 32)
                ^ (Math.floorDiv((int) Math.floor(z) - oz, SECTOR) & 0xFFFFFFFFL);
    }

    private long sector(WalkGrid.Cell c) {
        return sector(c.cx(), c.cz());
    }

    /**
     * The looker, with feet at {@code at} facing {@code yaw}, looks: every open place within its view that it has a
     * clear line to is cleared ({@code allRound}: it is standing and looking about; else only what is in front of it).
     * Returns how many were.
     */
    int seen(WalkGrid.Point at, float yaw, boolean allRound) {
        int n = 0;
        for (Iterator<Long> it = open.iterator(); it.hasNext(); ) {
            WalkGrid.Cell c = byKey.get(it.next());
            double d = Math.hypot(c.cx() - at.x(), c.cz() - at.z());
            if (d > view || Math.abs(c.h() - at.y()) > HideRules.NPC_UP) {
                continue;
            }
            WalkGrid.Point p = RegularWays.centre(c);
            if (!allRound && !HideSight.inFront(at, yaw, p, HideRules.VIEW_HALF)) {
                continue;
            }
            if (d < 0.75 || sight.sees(at, p)) {
                it.remove();
                n++;
            }
        }
        return n;
    }

    /** A place it could not walk to: never tried again this sweep. */
    void skip(WalkGrid.Cell cell) {
        if (cell != null) {
            open.remove(cell.key());
        }
    }

    /** A hider still hidden is at {@code where} now, having moved: the cleared places round there are open again. */
    void moved(WalkGrid.Point where) {
        if (where == null) {
            return;
        }
        for (WalkGrid.Cell c : cells) {
            if (Math.hypot(c.cx() - where.x(), c.cz() - where.z()) <= REOPEN) {
                open.add(c.key());
            }
        }
    }

    /** It heard a hider at {@code where}: it goes to look there next ({@link #moved} too). */
    void heard(WalkGrid.Point where) {
        if (where != null) {
            heard = where;
            moved(where);
        }
    }

    /** Whether it is about to go and look where it heard something. */
    boolean listening() {
        return heard != null;
    }

    /**
     * The next place to walk to from {@code from}, or {@code null} only when the area has no place at all. Call
     * {@link #seen} when it gets there (and on the way).
     */
    WalkGrid.Cell next(WalkGrid.Point from) {
        if (cells.isEmpty()) {
            return null;
        }
        if (heard != null) {
            WalkGrid.Cell c = nearest(heard, null);
            heard = null;
            if (c != null) {
                return c;
            }
        }
        if (open.isEmpty()) {
            // everything looked into and someone still hidden: they moved behind its back; start over
            sweeps++;
            for (WalkGrid.Cell c : cells) {
                open.add(c.key());
            }
            seen(from, 0f, true);
            if (open.isEmpty()) {
                return cells.get(rng.nextInt(cells.size()));
            }
        }
        if (wander > 0 && rng.nextDouble() < wander) {
            int pick = rng.nextInt(open.size());
            for (long k : sorted(open)) {
                if (pick-- == 0) {
                    return byKey.get(k);
                }
            }
        }
        long here = sector(from.x(), from.z());
        WalkGrid.Cell spot = best(from, here, true);
        if (spot != null) {
            return spot; // a hiding spot in this square
        }
        WalkGrid.Cell rest = best(from, here, false);
        if (rest != null) {
            return rest; // what is left of this square
        }
        // the nearest square with anything open: its hiding spots first
        WalkGrid.Cell near = best(from, null, true);
        WalkGrid.Cell any = best(from, null, false);
        if (near == null) {
            return any;
        }
        return any != null && sector(any) != sector(near) && flat(any, from) + SECTOR < flat(near, from) ? any : near;
    }

    /**
     * The open place to go to from {@code from}: in the square {@code in} ({@code null}: anywhere); {@code spotsOnly}:
     * a hiding spot, the nearest counting a better one as nearer; else any open place, the nearest.
     */
    private WalkGrid.Cell best(WalkGrid.Point from, Long in, boolean spotsOnly) {
        WalkGrid.Cell best = null;
        double bestCost = Double.MAX_VALUE;
        for (long k : open) {
            Double pull = spots.get(k);
            if (spotsOnly && pull == null) {
                continue;
            }
            WalkGrid.Cell c = byKey.get(k);
            if (in != null && sector(c) != in) {
                continue;
            }
            double cost = flat(c, from) + Math.abs(c.h() - from.y()) - (spotsOnly ? pull : 0);
            if (cost < bestCost - 1e-9 || (Math.abs(cost - bestCost) <= 1e-9 && best != null && k < best.key())) {
                best = c;
                bestCost = cost;
            }
        }
        return best;
    }

    /** The place nearest {@code p} (not {@code not}). */
    private WalkGrid.Cell nearest(WalkGrid.Point p, WalkGrid.Cell not) {
        WalkGrid.Cell best = null;
        double d = Double.MAX_VALUE;
        for (WalkGrid.Cell c : cells) {
            double dc = flat(c, p) + Math.abs(c.h() - p.y());
            if (!c.equals(not) && dc < d) {
                d = dc;
                best = c;
            }
        }
        return best;
    }

    private static List<Long> sorted(Set<Long> keys) {
        List<Long> out = new ArrayList<>(keys);
        java.util.Collections.sort(out);
        return out;
    }

    /** How many ticks it looks about once it gets somewhere. */
    int lookTicks() {
        return LOOK_TICKS + rng.nextInt(LOOK_MORE + 1);
    }

    private static double flat(WalkGrid.Cell c, WalkGrid.Point p) {
        return Math.hypot(c.cx() - p.x(), c.cz() - p.z());
    }
}
