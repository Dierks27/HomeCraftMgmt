package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.clubhouse.HideSight;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Where a regular can hide in a real piece of world (pure): a place one can walk to from the middle and back again, with something on two
 * sides of it, which is seen from few of the other places. A bare lawn has none, and then no helper is offered.
 */
final class OutNooks {

    /** A block somebody's feet are in. */
    record Cell(int x, int y, int z) {

        double away(Cell o) {
            return Math.hypot(x - o.x, z - o.z);
        }
    }

    /** A hiding place, and from how much of the ground near it it is seen (0 to 1). */
    record Nook(Cell at, double seen) {
    }

    /** Not so near the middle, where everybody starts, nor so near the edge (blocks). */
    static final double FROM_MIDDLE = 8;
    static final int FROM_EDGE = 2;
    /** Never two so near each other. */
    static final double APART = 5;
    /** Seen from more than this, it is no hiding place. */
    static final double SEEN = 0.3;
    /** One climbs a block and jumps down three. */
    private static final int UP = 1;
    private static final int DOWN = 3;
    /** So many places are looked at, from so many others, and so many kept: enough for a few rounds, and soon done. */
    private static final int TRIED = 500;
    private static final int LOOKS = 240;
    private static final int KEPT = 24;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private OutNooks() {
    }

    /** The good places round {@code middle}, the best first, no two near each other. */
    static List<Nook> of(OutGround g, Cell middle, int reach, Random rng) {
        List<Cell> ground = new ArrayList<>(walk(g, middle, reach));
        List<Cell> maybe = new ArrayList<>();
        Set<Cell> back = back(g, middle, ground);
        for (Cell c : ground) {
            if (back.contains(c) && fits(c, middle, reach) && g.is(c.x(), c.y() - 1, c.z(), OutGround.WHOLE) && !g.is(c.x(), c.y(), c.z(), OutGround.LOOK)
                    && sides(g, c) >= 2) {
                maybe.add(c);
            }
        }
        if (maybe.isEmpty()) {
            return List.of();
        }
        Collections.shuffle(maybe, rng);
        Collections.shuffle(ground, rng);
        List<Cell> from = ground.subList(0, Math.min(LOOKS, ground.size()));
        HideSight sight = g.sight();
        List<Nook> good = new ArrayList<>();
        for (Cell c : maybe.subList(0, Math.min(TRIED, maybe.size()))) {
            int seen = 0;
            for (Cell f : from) {
                seen += g.sees(sight, f, c) ? 1 : 0;
            }
            double part = seen / (double) from.size();
            if (part <= SEEN) {
                good.add(new Nook(c, part));
            }
        }
        good.sort(Comparator.comparingDouble(Nook::seen));
        List<Nook> out = new ArrayList<>();
        for (Nook n : good) {
            if (out.size() < KEPT && out.stream().noneMatch(o -> o.at().away(n.at()) < APART)) {
                out.add(n);
            }
        }
        return out;
    }

    /** Whether {@code c} is far enough from the middle and from the edge of a playground that goes {@code reach} each way. */
    static boolean fits(Cell c, Cell middle, int reach) {
        return c.away(middle) >= FROM_MIDDLE
                && Math.max(Math.abs(c.x() - middle.x()), Math.abs(c.z() - middle.z())) <= reach - FROM_EDGE;
    }

    /** On how many of its four sides something stands that nobody looks through. */
    private static int sides(OutGround g, Cell c) {
        int n = 0;
        for (int[] s : SIDES) {
            n += g.is(c.x() + s[0], c.y(), c.z() + s[1], OutGround.LOOK) ? 1 : 0;
        }
        return n;
    }

    /** Everywhere one can walk to from {@code middle} without leaving the playground. */
    static Set<Cell> walk(OutGround g, Cell middle, int reach) {
        Set<Cell> seen = new LinkedHashSet<>();
        ArrayDeque<Cell> next = new ArrayDeque<>();
        Cell start = start(g, middle);
        if (start != null) {
            seen.add(start);
            next.add(start);
        }
        while (!next.isEmpty()) {
            Cell c = next.poll();
            for (int[] s : SIDES) {
                Cell to = step(g, c, c.x() + s[0], c.z() + s[1]);
                if (to != null && Math.abs(to.x() - middle.x()) <= reach && Math.abs(to.z() - middle.z()) <= reach && seen.add(to)) {
                    next.add(to);
                }
            }
        }
        return seen;
    }

    /** Those of {@code ground} ({@link #walk}) from where one can walk to the middle: not down a hole, where a child would sit. */
    static Set<Cell> back(OutGround g, Cell middle, Collection<Cell> ground) {
        Map<Cell, List<Cell>> from = new HashMap<>();
        for (Cell c : ground) {
            for (int[] s : SIDES) {
                Cell to = step(g, c, c.x() + s[0], c.z() + s[1]);
                if (to != null) {
                    from.computeIfAbsent(to, k -> new ArrayList<>(4)).add(c);
                }
            }
        }
        Set<Cell> seen = new HashSet<>();
        ArrayDeque<Cell> next = new ArrayDeque<>();
        Cell start = start(g, middle);
        if (start != null && seen.add(start)) {
            next.add(start);
        }
        while (!next.isEmpty()) {
            for (Cell c : from.getOrDefault(next.poll(), List.of())) {
                if (seen.add(c)) {
                    next.add(c);
                }
            }
        }
        return seen;
    }

    /** The middle itself, or the ground right under or beside it (the leader may be on a step, or in the air). */
    private static Cell start(OutGround g, Cell m) {
        for (int down = -1; down <= DOWN + 1; down++) {
            if (g.stands(m.x(), m.y() - down, m.z())) {
                return new Cell(m.x(), m.y() - down, m.z());
            }
            for (int[] s : SIDES) {
                if (g.stands(m.x() + s[0], m.y() - down, m.z() + s[1])) {
                    return new Cell(m.x() + s[0], m.y() - down, m.z() + s[1]);
                }
            }
        }
        return null;
    }

    /** Where a step from {@code c} to the column (x, z) ends, or {@code null}. */
    private static Cell step(OutGround g, Cell c, int x, int z) {
        if (g.stands(x, c.y(), z)) {
            return new Cell(x, c.y(), z);
        }
        if (g.stands(x, c.y() + UP, z) && !g.is(c.x(), c.y() + 2, c.z(), OutGround.BODY | OutGround.BAD)) {
            return new Cell(x, c.y() + UP, z);
        }
        for (int down = 1; down <= DOWN && g.fits(x, c.y() - down + 1, z); down++) {
            if (g.stands(x, c.y() - down, z)) {
                return new Cell(x, c.y() - down, z);
            }
        }
        return null;
    }

    /**
     * {@code n} of {@code nooks} for the next round, one of the better ones each, and none of {@code last} while there are
     * others.
     */
    static List<Nook> pick(List<Nook> nooks, int n, Set<Cell> last, Random rng) {
        List<Nook> fresh = new ArrayList<>(nooks);
        List<Nook> again = new ArrayList<>();
        fresh.removeIf(k -> last.contains(k.at()) && again.add(k));
        List<Nook> out = new ArrayList<>();
        while (out.size() < n && !(fresh.isEmpty() && again.isEmpty())) {
            List<Nook> from = fresh.isEmpty() ? again : fresh;
            out.add(from.remove(rng.nextInt(Math.max(1, Math.min(from.size(), Math.max(n * 2, 6))))));
        }
        return out;
    }
}
