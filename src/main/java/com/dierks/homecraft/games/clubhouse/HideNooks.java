package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Hide and Seek's hiding spots, worked out from the room as it really is (0.68.0; pure. The owner: "we need much better
 * finders and much better hiders"): every place on the walk grid a helper could tuck itself into, found by reading the
 * plan's own blocks, with the hand-written ones ({@link HideSpots#ALL}) among them.
 *
 * <p><b>A nook</b> is a place a body stands (a walk-grid cell on the party floor's floor, no seat, in the round's area,
 * walked to from the start post) that is
 * <ul>
 *   <li><b>a corner</b>: something to hide behind on two sides or more, two of them side by side (so a doorway or a
 *   hedge-lined path, with cover only to its left and right, is none);</li>
 *   <li><b>out of sight of the start</b>: no straight line to it from where the looker counts, nor from the post;</li>
 *   <li><b>not in the open</b>: at most {@value #SEEN_MAX} places within {@value #SEEN_RADIUS} blocks can see into it
 *   (or, behind furniture in an open room, at most three quarters of the places round it);</li>
 *   <li><b>away from home</b>: {@value #HOME_CLEAR} blocks or more from the dance floor where someone found sits out
 *   ({@link HideSpots#watch}), so nobody watching ever stands by a hider.</li>
 * </ul>
 * Its <b>score</b> says how good it is: more sides covered, behind furniture (something low, or with floor on its far
 * side, not just the room's wall), seen from few places, far from the count. The best are kept, {@value #SPACING}
 * blocks or more apart, so one hedge corner is one spot.
 *
 * <p><b>Choosing</b> ({@link #pick}): never a spot another helper has this round, nor one right beside it; not one this
 * helper hid in lately, nor one anybody used last round, while there are others. Easy picks from them all, Normal from
 * the better two thirds, Hard from the best third.
 */
final class HideNooks {

    /** Two nooks are at least this far apart (blocks), and two helpers hide at least {@value #APART} apart. */
    static final double SPACING = 2.0;
    static final double APART = 2.5;
    /** How far round a place is looked from, and the most places that may see into a nook. */
    static final double SEEN_RADIUS = 8.0;
    static final int SEEN_MAX = 40;
    /**
     * In an open room nothing is hidden that well: a corner behind furniture counts there when at most this share of
     * the places round it see into it (it scores low, so the better levels' helpers seldom take it).
     */
    static final double SEEN_SHARE = 0.75;
    /** How far a nook is from the dance floor's edge, the post and the count, at least. */
    static final double HOME_CLEAR = 3.0;
    /** The most worked-out nooks kept for an area (the hand-written ones come on top). */
    static final int MAX = 60;
    /** The fewest spots a level picks among (when the area has them). */
    static final int CHOICE_MIN = 6;

    /**
     * One hiding spot.
     *
     * @param name      its short name (the status line): a hand-written spot's, or its room and block
     * @param cell      where a body stands
     * @param room      the smallest area it is in
     * @param cover     how many of its four sides have something to hide behind
     * @param furniture whether any of that is furniture (low, or with floor behind it), not just a wall
     * @param seenFrom  how many places within {@value #SEEN_RADIUS} blocks see into it
     * @param named     a hand-written spot
     * @param place     plan 20: the great house's hiding place it is, or {@code null}
     */
    record Nook(String name, WalkGrid.Cell cell, HideArea room, int cover, boolean furniture, int seenFrom,
                double score, boolean named, HidePlace place) {

        Nook(String name, WalkGrid.Cell cell, HideArea room, int cover, boolean furniture, int seenFrom, double score,
             boolean named) {
            this(name, cell, room, cover, furniture, seenFrom, score, named, null);
        }

        WalkGrid.Point point() {
            return RegularWays.centre(cell);
        }

        long key() {
            return cell.key();
        }

        /** Whether it is a mouse hole of the great house: somebody big needs the potion to get in. */
        boolean potion() {
            return place != null && place.low() && place.room() != HideRoom.MINI && place.room().area != HideArea.TOWN;
        }
    }

    /**
     * What a helper may be dealt of {@code pool} in a round at {@code level} (pure): on Easy never a mouse hole, and on the
     * other levels one helper at most in one, whoever deals and however often.
     */
    static List<Nook> dealt(List<Nook> pool, Collection<Nook> taken, SkillLevel level) {
        return level == SkillLevel.EASY || taken.stream().anyMatch(Nook::potion) ? big(pool) : pool;
    }

    /** {@code pool} without the great house's mouse holes. */
    static List<Nook> big(List<Nook> pool) {
        return pool.stream().filter(n -> !n.potion()).toList();
    }

    private static final Map<String, List<Nook>> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<Nook>> eldest) {
                    return size() > 12;
                }
            });

    private HideNooks() {
    }

    /** The hiding spots of {@code site} for a round in {@code area}, best first (worked out once per plan and area). */
    static List<Nook> of(ClubhouseSite site, HideArea area) {
        String key = site.plan().hash() + "@" + site.plan().half() + "-" + area;
        List<Nook> out = CACHE.get(key);
        if (out == null) {
            Box box = site.box();
            out = ClubhousePlanner.high(box) || MouseTown.is(box) ? written(site, area) : find(WalkGrid.of(site.plan(), List.of()), HideSight.of(site.plan(), ClubhousePlanner.grown(box)
                    ? ClubhousePlanner.miniWorld(box) : null), box, area);
            CACHE.put(key, out);
        }
        return out;
    }

    /**
     * Plan 20: the great house's own hiding places in {@code area}, each a nook at its best block. They are all as good to
     * a looker ({@value #WRITTEN}): which ones helpers take is their level's deck's business ({@link HideDeck}).
     */
    static List<Nook> written(ClubhouseSite site, HideArea area) {
        WalkGrid grid = HidePlaces.grid(site);
        List<Nook> out = new ArrayList<>();
        for (HidePlace p : HidePlaces.of(site)) {
            WalkGrid.Cell cell = grid.at(p.at(site.box(), 0));
            if (area.holds(p.room().area) && cell != null) {
                out.add(new Nook(p.name(), cell, p.room().area, 0, true, 0, WRITTEN, true, p));
            }
        }
        return List.copyOf(out);
    }

    /** Every written place's score. */
    static final double WRITTEN = 8;

    /** {@link #of} from the grid and the sight themselves. */
    static List<Nook> find(WalkGrid grid, HideSight sight, Box box, HideArea area) {
        List<Box> boxes = area.boxes(box);
        List<WalkGrid.Cell> cells = HideNpcs.areaCells(grid, box, boxes);
        WalkGrid.Point post = point(HideSpots.post(box));
        ClubhouseSite.Spot c = HideSpots.count(box);
        WalkGrid.Point count = new WalkGrid.Point(c.x(), c.y(), c.z());
        Box watch = HideSpots.watch(box);
        RegularWays ways = new RegularWays(grid, null, null, null);
        int floor = cells.isEmpty() ? -1 : grid.floor(cells.get(0));
        List<Nook> out = new ArrayList<>();
        // the hand-written spots first: places a child hides, kept whatever they score
        for (HideSpots.Spot s : HideSpots.of(box, area)) {
            WalkGrid.Cell cell = grid.at(HideSpots.point(box, s));
            if (cell == null || cell.seat() || grid.floor(cell) != floor) {
                continue;
            }
            int[] cover = cover(sight, grid, cell);
            int seen = seenFrom(sight, cells, cell);
            out.add(new Nook(s.name(), cell, s.room(), cover[0], cover[2] > 0, seen,
                    score(cover[0], cover[2] > 0, seen, flat(cell, count)), true));
        }
        List<Nook> found = new ArrayList<>();
        for (WalkGrid.Cell cell : cells) {
            if (cell.furniture()) {
                continue; // an armchair's arm: no place to hide in
            }
            int[] cover = cover(sight, grid, cell);
            if (cover[0] < 2 || cover[1] == 0) {
                continue; // cover on two sides side by side: a corner
            }
            WalkGrid.Point p = RegularWays.centre(cell);
            if (flat(cell, post) < HOME_CLEAR || flat(cell, count) < HOME_CLEAR || near(watch, p, HOME_CLEAR)) {
                continue;
            }
            if (ClubhousePlanner.high(box) && near(GrandHall.toyNiche(box), p, 2)) {
                continue; // the toy castle's own place: a tap there is its
            }
            if (sight.sees(count, p) || sight.sees(post, p)) {
                continue; // in sight of the start
            }
            int seen = seenFrom(sight, cells, cell);
            if (seen > SEEN_MAX && !(cover[2] > 0 && seen <= SEEN_SHARE * around(cells, cell))) {
                continue; // in the open
            }
            found.add(new Nook(name(box, cell), cell, room(box, cell), cover[0], cover[2] > 0, seen,
                    score(cover[0], cover[2] > 0, seen, flat(cell, count)), false));
        }
        found.sort(BEST);
        int kept = 0;
        for (Nook n : found) {
            if (kept >= MAX) {
                break;
            }
            boolean crowded = false;
            for (Nook o : out) {
                crowded |= dist(o.cell(), n.cell()) < SPACING;
            }
            if (crowded || ways.route(post, n.point(), null) == null) {
                continue;
            }
            out.add(n);
            kept++;
        }
        out.sort(BEST);
        return List.copyOf(out);
    }

    /** Best first; the same order every time. */
    static final Comparator<Nook> BEST = Comparator.comparingDouble((Nook n) -> -n.score())
            .thenComparingInt(n -> n.cell().x()).thenComparingInt(n -> n.cell().z())
            .thenComparingInt(n -> n.cell().y());

    private static WalkGrid.Point point(ClubhousePlanner.Place3 p) {
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    /**
     * What a body in {@code cell} hides behind: how many of its four sides are covered (a block in the way at its
     * feet's height there), how many pairs of covered sides are side by side (a corner), and how many covered sides
     * are furniture (nothing in the way over it, or a place to stand on its far side: not the room's own wall).
     */
    static int[] cover(HideSight sight, WalkGrid grid, WalkGrid.Cell cell) {
        int[][] dirs = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        boolean[] covered = new boolean[4];
        int sides = 0;
        int furniture = 0;
        for (int d = 0; d < 4; d++) {
            int x = cell.x() + dirs[d][0];
            int z = cell.z() + dirs[d][1];
            if (!sight.solid(x, cell.y(), z)) {
                continue;
            }
            covered[d] = true;
            sides++;
            boolean low = !sight.solid(x, cell.y() + 1, z);
            boolean thin = grid.at(x + dirs[d][0] + 0.5, cell.h(), z + dirs[d][1] + 0.5) != null;
            if (low || thin) {
                furniture++;
            }
        }
        int corners = 0;
        for (int d = 0; d < 4; d++) {
            if (covered[d] && covered[(d + 1) % 4]) {
                corners++;
            }
        }
        return new int[]{sides, corners, furniture};
    }

    /** How many of {@code cells} are within {@value #SEEN_RADIUS} blocks of {@code cell}. */
    static int around(List<WalkGrid.Cell> cells, WalkGrid.Cell cell) {
        int n = 0;
        for (WalkGrid.Cell o : cells) {
            if (!o.equals(cell) && dist(o, cell) <= SEEN_RADIUS) {
                n++;
            }
        }
        return n;
    }

    /** How many of {@code cells} within {@value #SEEN_RADIUS} blocks of {@code cell} see a body crouched in it. */
    static int seenFrom(HideSight sight, List<WalkGrid.Cell> cells, WalkGrid.Cell cell) {
        WalkGrid.Point p = RegularWays.centre(cell);
        int n = 0;
        for (WalkGrid.Cell o : cells) {
            if (o.equals(cell) || dist(o, cell) > SEEN_RADIUS) {
                continue;
            }
            if (sight.sees(RegularWays.centre(o), p)) {
                n++;
            }
        }
        return n;
    }

    /**
     * How good a spot is (pure): three for each covered side, two more behind furniture, a quarter off for every place
     * that sees into it, and a quarter for each block from the count, up to sixteen.
     */
    static double score(int cover, boolean furniture, int seenFrom, double fromCount) {
        return 3.0 * cover + (furniture ? 2.0 : 0.0) - 0.25 * seenFrom + 0.25 * Math.min(16.0, Math.max(0, fromCount));
    }

    private static double flat(WalkGrid.Cell c, WalkGrid.Point p) {
        return Math.hypot(c.cx() - p.x(), c.cz() - p.z());
    }

    static double dist(WalkGrid.Cell a, WalkGrid.Cell b) {
        return Math.hypot(a.cx() - b.cx(), a.cz() - b.cz()) + Math.abs(a.h() - b.h());
    }

    /** Whether {@code p} is within {@code d} blocks (along the floor) of {@code box}. */
    static boolean near(Box box, WalkGrid.Point p, double d) {
        if (box == null) {
            return false;
        }
        double dx = Math.max(0, Math.max(box.minX() - p.x(), p.x() - (box.maxX() + 1)));
        double dz = Math.max(0, Math.max(box.minZ() - p.z(), p.z() - (box.maxZ() + 1)));
        return Math.hypot(dx, dz) < d;
    }

    /** The smallest area {@code cell} is in. */
    static HideArea room(Box box, WalkGrid.Cell cell) {
        for (HideArea a : HideArea.values()) {
            if (HideArea.contains(a.boxes(box), cell.cx(), cell.h(), cell.cz())) {
                return a;
            }
        }
        return HideArea.CLUBHOUSE;
    }

    /** A worked-out nook's name: its room and its block (the box's own offsets), for the status line. */
    static String name(Box box, WalkGrid.Cell cell) {
        boolean small = ClubhousePlanner.grown(box) && ClubhousePlanner.miniWorld(box).contains(cell.cx(), cell.h() + 0.1,
                cell.cz());
        String room = small ? "Mini World" : switch (room(box, cell)) {
            case PARTY -> "Party Room";
            case KIDS -> ClubhousePlanner.inArcade(box, cell.cx(), cell.h(), cell.cz()) ? "Arcade"
                    : "Foyer";
            case CLUBHOUSE -> "main room";
            case TOWN -> "Mouse Town";
        };
        return room + " nook " + (cell.x() - box.minX()) + "," + (cell.z() - box.minZ());
    }

    // ---- choosing -----------------------------------------------------------------------------------------------

    /** How many of {@code n} spots (best first) a level picks among: all, the better two thirds, the best third. */
    static int choice(SkillLevel level, int n) {
        int share = switch (level == null ? SkillLevel.EASY : level) {
            case EASY -> n;
            case NORMAL -> (n * 2 + 2) / 3;
            case HARD -> (n + 2) / 3;
        };
        return Math.min(n, Math.max(CHOICE_MIN, share));
    }

    /**
     * A helper's spot for this round (pure but for {@code rng}), or {@code null} when none is left.
     *
     * @param pool   the area's spots, best first ({@link #of})
     * @param taken  the spots other helpers have this round (never theirs, nor one within {@value #APART} blocks)
     * @param mine   the spots this helper hid in lately (not again while there is another)
     * @param lately the spots anyone used last round (not again while there is another)
     */
    static Nook pick(List<Nook> pool, Collection<Nook> taken, Collection<Long> mine, Collection<Long> lately,
                     SkillLevel level, RandomGenerator rng) {
        List<Nook> free = new ArrayList<>();
        for (Nook n : pool) {
            boolean ok = true;
            for (Nook t : taken) {
                ok &= t.key() != n.key() && dist(t.cell(), n.cell()) >= APART;
            }
            if (ok) {
                free.add(n);
            }
        }
        if (free.isEmpty()) {
            return null;
        }
        Set<Long> not = new HashSet<>();
        if (mine != null) {
            not.addAll(mine);
        }
        if (lately != null) {
            not.addAll(lately);
        }
        List<Nook> fresh = without(free, not);
        if (fresh.isEmpty() && mine != null) {
            fresh = without(free, new HashSet<>(mine)); // everything was used last round: at least not its own again
        }
        if (fresh.isEmpty()) {
            fresh = free;
        }
        // the level's share is of the whole pool's ranking, so a Hard helper never settles for a poor spot while a
        // good one is free; when its share is used up it takes the best that is left
        int share = choice(level, pool.size());
        double worst = pool.get(share - 1).score();
        List<Nook> good = new ArrayList<>();
        for (Nook n : fresh) {
            if (n.score() >= worst) {
                good.add(n);
            }
        }
        if (good.isEmpty()) {
            good = fresh.subList(0, Math.min(fresh.size(), CHOICE_MIN));
        }
        return good.get(rng == null ? 0 : rng.nextInt(good.size()));
    }

    private static List<Nook> without(List<Nook> from, Set<Long> keys) {
        List<Nook> out = new ArrayList<>();
        for (Nook n : from) {
            if (!keys.contains(n.key())) {
                out.add(n);
            }
        }
        return out;
    }
}
