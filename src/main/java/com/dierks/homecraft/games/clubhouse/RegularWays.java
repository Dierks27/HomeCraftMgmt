package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The regulars' ways about the generated Clubhouse (pure): the {@link WalkGrid} of its plan, its front door (the
 * Foyer's arrival spot a regular walks in at and out by), and the Game Parlor's way up (the nook's spot by the secret
 * book downstairs and the Parlor's arrival spot upstairs: a regular going up walks into the nook and comes out
 * upstairs, as a player does). Every place comes from the planner; nothing here knows a coordinate.
 *
 * <p>A walk the grid can't make (a place off the grid, another floor with no way up) is {@code null}: the regular
 * steps there as it always has.
 */
final class RegularWays {

    private final WalkGrid grid;
    private final WalkGrid.Cell door;
    /** The Parlor's way up: the cell downstairs and the cell upstairs ({@code null}: no Parlor). */
    private final WalkGrid.Cell upFrom;
    private final WalkGrid.Cell upTo;

    /** Plan 20, for Hide and Seek: a stair from one floor of the grid to another, walked over these points either way. */
    record Stair(WalkGrid.Cell low, WalkGrid.Cell high, List<WalkGrid.Point> points) {
    }

    private List<Stair> stairs = List.of();
    /** Plan 20: the blocks behind each closed cover, by the place they are in: no way leads through one to elsewhere. */
    private Map<Long, String> behind = Map.of();
    /** A place that is left into another one, and that one. */
    private Map<String, String> through = Map.of();

    /**
     * Plan 20: Hide and Seek's ways about the house: up and down its two stairs, and never through a hiding place's
     * curtain on the way to somewhere else.
     */
    static RegularWays seek(ClubhouseSite site) {
        WalkGrid g = HidePlaces.grid(site);
        RegularWays out = new RegularWays(g, null, null, null);
        Box box = site.box();
        boolean town = MouseTown.is(box); // (its stairs are steps of its one floor)
        if (!ClubhousePlanner.high(box) && !town) {
            return out;
        }
        List<Stair> stairs = new ArrayList<>();
        for (double x : town ? new double[0] : new double[]{GrandHall.STAIR_X0 + 1.5, 31 - GrandHall.STAIR_X0 - 0.5}) {
            double wx = box.minX() + x;
            double y = box.minY();
            double z = box.minZ();
            WalkGrid.Cell low = g.at(wx, y + 1, z + GrandHall.STAIR_Z0 - 0.5);
            WalkGrid.Cell high = g.at(wx, y + GrandHall.DECK + 1, z + GrandHall.STAIR_Z0 + 5.5);
            if (low != null && high != null && g.floor(low) >= 0 && g.floor(high) >= 0 && g.floor(low) != g.floor(high)) {
                stairs.add(new Stair(low, high, List.of(centre(low), new WalkGrid.Point(wx, y + 1, z + GrandHall.STAIR_Z0),
                        new WalkGrid.Point(wx, y + GrandHall.DECK + 1, z + GrandHall.STAIR_Z0 + 5), centre(high))));
            }
        }
        if (!town) { // up the doll's staircase, to her bedroom
            double sx = box.minX() + ClubhousePlanner.PORCH_X + 0.5;
            double y = box.minY() + 1;
            double z = box.minZ() + ClubhousePlanner.STEP_Z[0];
            WalkGrid.Cell low = g.at(sx, y, z + 1.5);
            WalkGrid.Cell high = g.at(sx + 1, y + ClubhousePlanner.HOUSE_UP, z - 2.5);
            if (low != null && high != null && g.floor(low) >= 0 && g.floor(high) >= 0 && g.floor(low) != g.floor(high)) {
                stairs.add(new Stair(low, high, List.of(centre(low), new WalkGrid.Point(sx, y, z + 1), new WalkGrid.Point(sx,
                        y + ClubhousePlanner.HOUSE_UP, z - 2.5), centre(high))));
            }
        }
        out.stairs = List.copyOf(stairs);
        Map<Long, String> behind = new HashMap<>();
        for (HidePlace p : HidePlaces.of(site)) {
            for (int n = 0; p.closed() && n < p.cells().size(); n++) {
                WalkGrid.Cell c = g.at(p.at(box, n));
                if (c != null) {
                    behind.put(c.key(), p.key());
                }
            }
        }
        out.behind = Map.copyOf(behind);
        Map<String, String> through = new HashMap<>();
        for (HidePlace p : HidePlaces.of(site)) {
            WalkGrid.Cell c = g.at(p.outside(box));
            if (c != null && behind.containsKey(c.key()) && !behind.get(c.key()).equals(p.key())) {
                through.put(p.key(), behind.get(c.key()));
            }
        }
        out.through = Map.copyOf(through);
        return out;
    }

    /** The floors Hide and Seek is played on: the one {@code c} is on and those its stairs lead to. */
    Set<Integer> floorsFrom(WalkGrid.Cell c) {
        Set<Integer> out = new java.util.HashSet<>(List.of(grid.floor(c)));
        for (Stair s : stairs) {
            if (out.contains(grid.floor(s.low())) || out.contains(grid.floor(s.high()))) {
                out.add(grid.floor(s.low()));
                out.add(grid.floor(s.high()));
            }
        }
        return out;
    }

    /** {@code avoid} and every block behind a curtain but those of the two places this way starts and ends in. */
    private Set<Long> around(WalkGrid.Cell a, WalkGrid.Cell b, Set<Long> avoid) {
        if (behind.isEmpty()) {
            return avoid;
        }
        Set<String> own = new java.util.HashSet<>();
        for (WalkGrid.Cell end : List.of(a, b)) { // its own, and the one it is reached through (a nook behind a garden)
            for (String k = behind.get(end.key()); k != null && own.add(k); ) {
                k = through.get(k);
            }
        }
        Set<Long> out = new java.util.HashSet<>(avoid == null ? Set.of() : avoid);
        for (Map.Entry<Long, String> e : behind.entrySet()) {
            if (!own.contains(e.getValue())) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    RegularWays(WalkGrid grid, WalkGrid.Cell door, WalkGrid.Cell upFrom, WalkGrid.Cell upTo) {
        this.grid = grid;
        this.door = door;
        boolean way = upFrom != null && upTo != null && grid.floor(upFrom) >= 0 && grid.floor(upTo) >= 0
                && grid.floor(upFrom) != grid.floor(upTo);
        this.upFrom = way ? upFrom : null;
        this.upTo = way ? upTo : null;
    }

    /**
     * The ways of {@code site} with {@code rooms} built (the grid is the plan's, built once per plan). 0.59.0: never
     * into the Party Room's Mini World ({@link ClubhousePlanner#keepOut}): it is no way to anywhere, a regular has no
     * place in it, and a walk round a player on the garden path never goes through its maze.
     */
    static RegularWays of(ClubhouseSite site, ClubhousePlanner.Rooms rooms) {
        return of(site, rooms, List.of());
    }

    /**
     * {@link #of(ClubhouseSite, ClubhousePlanner.Rooms)} with no cell in any of {@code more} either (0.62.0: the
     * Christmas tree and its presents, while they stand).
     */
    static RegularWays of(ClubhouseSite site, ClubhousePlanner.Rooms rooms, List<Box> more) {
        Box box = site.box();
        List<Box> out = new java.util.ArrayList<>(rooms.trophy() ? ClubhousePlanner.keepOut(box) : List.of());
        if (more != null) {
            out.addAll(more);
        }
        WalkGrid g = WalkGrid.of(site.plan(), List.copyOf(out));
        WalkGrid.Cell up = null;
        WalkGrid.Cell from = null;
        if (rooms.parlor()) {
            ClubhouseSite.Spot a = ClubhousePlanner.parlorArrival(box);
            up = g.at(a.x(), a.y(), a.z());
            from = door(g, site.spawns()); // out by the front door: a regular never shows the secret way in
        }
        return new RegularWays(g, door(g, site.spawns()), from, up);
    }

    /**
     * The front door: of the arrival spots on the grid, the one at their backs nearest the middle (the southernmost row
     * where they face north, the northernmost in the tall house, where they face south), on the floor with the most cells.
     */
    static WalkGrid.Cell door(WalkGrid g, List<ClubhouseSite.Spot> spawns) {
        WalkGrid.Cell best = null;
        double mid = 0;
        for (ClubhouseSite.Spot s : spawns) {
            mid += s.x() / spawns.size();
        }
        ClubhouseSite.Spot bestSpot = null;
        for (ClubhouseSite.Spot s : spawns) {
            WalkGrid.Cell c = g.at(s.x(), s.y(), s.z());
            if (c == null || g.floor(c) < 0 || c.seat()) {
                continue;
            }
            double back = s.yaw() == 0f ? bestSpot == null ? 0 : bestSpot.z() - s.z() : bestSpot == null ? 0 : s.z() - bestSpot.z();
            if (best == null || back > 1e-9
                    || (Math.abs(s.z() - bestSpot.z()) < 1e-9 && Math.abs(s.x() - mid) < Math.abs(bestSpot.x() - mid) - 1e-9)) {
                best = c;
                bestSpot = s;
            }
        }
        return best;
    }

    WalkGrid grid() {
        return grid;
    }

    WalkGrid.Cell door() {
        return door;
    }

    /** Whether the Parlor's way up is there. */
    boolean wayUp() {
        return upFrom != null;
    }

    WalkGrid.Cell upFrom() {
        return upFrom;
    }

    WalkGrid.Cell upTo() {
        return upTo;
    }

    boolean upstairs(WalkGrid.Cell c) {
        return upTo != null && c != null && grid.floor(c) == grid.floor(upTo);
    }

    /**
     * The walk from {@code from} to the place {@code to} (its exact feet), round anyone in {@code avoid}; up or down
     * the Parlor's way when they are on its two floors. {@code null}: no walk (it steps there instead).
     */
    List<RegularWalk.Leg> route(WalkGrid.Point from, WalkGrid.Point to, Set<Long> avoid) {
        WalkGrid.Cell a = grid.at(from);
        WalkGrid.Cell b = grid.at(to);
        if (a == null || b == null || grid.floor(a) < 0 || grid.floor(b) < 0) {
            return null;
        }
        if (grid.floor(a) == grid.floor(b)) {
            RegularWalk.Leg leg = leg(from, a, to, b, avoid);
            return leg == null ? null : List.of(leg);
        }
        List<RegularWalk.Leg> best = null;
        double least = Double.MAX_VALUE;
        for (Stair s : stairs) { // plan 20: by whichever stair is the shorter way
            boolean up = grid.floor(a) == grid.floor(s.low()) && grid.floor(b) == grid.floor(s.high());
            if (!up && !(grid.floor(a) == grid.floor(s.high()) && grid.floor(b) == grid.floor(s.low()))) {
                continue;
            }
            WalkGrid.Cell foot = up ? s.low() : s.high();
            WalkGrid.Cell top = up ? s.high() : s.low();
            RegularWalk.Leg first = leg(from, a, centre(foot), foot, avoid);
            RegularWalk.Leg second = leg(centre(top), top, to, b, avoid);
            if (first == null || second == null || first.length() + second.length() >= least) {
                continue;
            }
            least = first.length() + second.length();
            List<WalkGrid.Point> all = new ArrayList<>(first.points()); // one walk, no jump between its parts
            List<WalkGrid.Point> steps = up ? s.points() : s.points().reversed();
            all.addAll(steps.subList(1, steps.size()));
            all.addAll(second.points().subList(1, second.points().size()));
            best = List.of(new RegularWalk.Leg(all, false));
        }
        if (best != null) {
            return best;
        }
        if (upFrom == null) {
            return null;
        }
        WalkGrid.Cell out;
        WalkGrid.Cell in;
        if (grid.floor(a) == grid.floor(upFrom) && grid.floor(b) == grid.floor(upTo)) {
            out = upFrom;
            in = upTo;
        } else if (grid.floor(a) == grid.floor(upTo) && grid.floor(b) == grid.floor(upFrom)) {
            out = upTo;
            in = upFrom;
        } else {
            return null;
        }
        RegularWalk.Leg first = leg(from, a, centre(out), out, avoid);
        RegularWalk.Leg second = leg(centre(in), in, to, b, avoid);
        return first == null || second == null ? null : List.of(first, second);
    }

    /** The walk in at the door (or, for a place upstairs, from the Parlor's arrival spot) to {@code to}. */
    List<RegularWalk.Leg> walkIn(WalkGrid.Point to) {
        WalkGrid.Cell b = grid.at(to);
        WalkGrid.Cell start = b != null && upstairs(b) ? upTo : door;
        return start == null ? null : route(centre(start), to, null);
    }

    /** The walk out from {@code from} to the door (upstairs: to the Parlor's way out), where it is taken down. */
    List<RegularWalk.Leg> walkOut(WalkGrid.Point from, Set<Long> avoid) {
        WalkGrid.Cell a = grid.at(from);
        WalkGrid.Cell end = a != null && upstairs(a) ? upTo : door;
        return end == null ? null : route(from, centre(end), avoid);
    }

    /** Where the walk in at {@code to} starts (for which floor's door it waits its turn at). */
    WalkGrid.Cell startFor(WalkGrid.Point to) {
        WalkGrid.Cell b = grid.at(to);
        return b != null && upstairs(b) ? upTo : door;
    }

    private RegularWalk.Leg leg(WalkGrid.Point from, WalkGrid.Cell a, WalkGrid.Point to, WalkGrid.Cell b,
                                Set<Long> taken) {
        Set<Long> avoid = around(a, b, taken);
        List<WalkGrid.Cell> cells = grid.path(a, b, avoid);
        if (cells == null) {
            return null;
        }
        List<WalkGrid.Point> pts = new ArrayList<>(grid.smooth(cells, avoid));
        pts.set(0, new WalkGrid.Point(from.x(), a.h(), from.z()));
        if (pts.size() == 1) {
            pts.add(new WalkGrid.Point(to.x(), b.h(), to.z()));
        } else {
            pts.set(pts.size() - 1, new WalkGrid.Point(to.x(), b.h(), to.z()));
        }
        return new RegularWalk.Leg(pts, upstairs(a));
    }

    static WalkGrid.Point centre(WalkGrid.Cell c) {
        return new WalkGrid.Point(c.cx(), c.h(), c.cz());
    }

    static WalkGrid.Point point(RegularSpots.Spot s) {
        return new WalkGrid.Point(s.x(), s.y(), s.z());
    }
}
