package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Where the toy castle stands in the generated Clubhouse: the way to Rosebell Castle for somebody who can't read
 * ({@code games.castle.CastleToy} puts it there, as displays only, so the Clubhouse's plan and its pinned hash are
 * untouched).
 *
 * <p><b>The spot</b> is found from the room as it is built: along the main room's four walls, the nearest to where people
 * arrive that is clear all year ({@link ClubMirrorSpot#blocked}, the mirror's own rule: a wall behind it, two blocks of
 * floor before it, no seat, arrival spot or decoration in it), with December's tree, presents and wreath counted as if
 * they were always there. Its tap box keeps clear of every other thing on that floor that answers a tap: the dressing
 * mirror, the Christmas Elf's and the reindeer's places, Santa's plate, a helper found in Hide and Seek. It is never in
 * the way to one either ({@link #inFront}): a client gives a tap to the first box its ray meets, and this one takes
 * whoever taps it out of the Clubhouse. With no clear spot there is no toy, and the castle is still reached from the Games
 * screen.
 */
public final class CastleToySpot {

    /** The tap box: its middle this far out from the wall, this wide and high; and the clear gap round it (blocks). */
    public static final double OUT = 1.0;
    public static final double TAP_W = 1.8;
    public static final double TAP_H = 2.1;
    static final double TAP_CLEAR = 0.4;
    /** How far a hand reaches (blocks from the eyes to the thing). */
    static final double REACH = 3.0;
    /** Somebody stands anywhere in a cell, not only in its middle: a tap this near past the toy counts as on it. */
    static final double SWAY = 0.3;
    /** Not on top of where people arrive. */
    static final double NEAREST = 3.0;

    private CastleToySpot() {
    }

    /** The toy's place: its middle on the floor, and the way it faces. */
    public record Place(String world, double x, double y, double z, float yaw) {
    }

    /** Something that answers a tap: its floor's middle from the box's corner, and how wide and high its box is. */
    record Figure(String name, double x, double y, double z, double wide, double high) {
    }

    /** (A tall box: first its own niche in the bay.) Everywhere along the main room's walls, nearest to {@code from} first (then west to east, north to south). */
    static List<ClubMirrorSpot.Spot> candidates(Box box, ClubhouseSite.Spot from) {
        double floor = box.minY() + 1.0;
        int south = ClubhousePlanner.MAIN_Z - 1;
        List<ClubMirrorSpot.Spot> out = new ArrayList<>();
        for (int i = 2; i <= 30; i++) {
            if (!archway(box, i, true) && !archway(box, i, false)) {
                out.add(new ClubMirrorSpot.Spot(box.minX() + i, floor, box.minZ() + south, 0, -1));
            }
            out.add(new ClubMirrorSpot.Spot(box.minX() + i, floor, box.minZ() + 1.0, 0, 1));
            out.add(new ClubMirrorSpot.Spot(box.minX() + 1.0, floor, box.minZ() + i, 1, 0));
            out.add(new ClubMirrorSpot.Spot(box.minX() + 31.0, floor, box.minZ() + i, -1, 0));
        }
        out.sort(Comparator.comparingDouble((ClubMirrorSpot.Spot s) -> Math.hypot(s.x() - from.x(), s.z() - from.z()))
                .thenComparingDouble(ClubMirrorSpot.Spot::x).thenComparingDouble(ClubMirrorSpot.Spot::z));
        if (ClubhousePlanner.high(box)) {
            out.add(0, GrandHall.toyWall(box)); // plan 20: the niche made for it, straight before whoever arrives
        }
        return out;
    }

    /** Whether a thing at {@code x} on the south wall would stand before a side room's archway (built or still to come). */
    private static boolean archway(Box box, int x, boolean arcade) {
        int x0 = ClubhousePlanner.archX0(box, arcade);
        return x > x0 - 2 && x < x0 + ClubhousePlanner.archW(box) + 2;
    }

    /**
     * Everything in the main room that answers a tap, whatever the season: the Elf's and the reindeer's places, Santa's
     * plate, the mirror, and wherever a helper hides in a round of Hide and Seek.
     */
    static List<Figure> others(ClubhouseSite site, ClubMirrorSpot.Spot mirror) {
        Box box = site.box();
        List<Figure> out = new ArrayList<>();
        for (ChristmasFunDecor.Place p : ChristmasFunDecor.elves(box)) {
            out.add(new Figure("the Elf " + p.name(), p.x(), p.y(), p.z(), ClubElf.TAP_W, ClubElf.TAP_H));
        }
        Set<ChristmasFunDecor.Place> deer = new LinkedHashSet<>(ChristmasFunDecor.deerOwn(box));
        deer.addAll(ChristmasFunDecor.deerSpare(box));
        for (ChristmasFunDecor.Place p : deer) {
            out.add(new Figure("a reindeer " + p.name(), p.x(), p.y(), p.z(), ChristmasFunDecor.DEER_TAP_W,
                    ChristmasFunDecor.DEER_TAP_H));
        }
        ChristmasFunDecor.Place plate = ChristmasFunDecor.plateAt(box);
        out.add(new Figure("Santa's plate", plate.x(), plate.y(), plate.z(), ChristmasFunDecor.PLATE_TAP_W,
                ChristmasFunDecor.PLATE_TAP_H));
        if (mirror != null) {
            out.add(new Figure("the mirror", ClubMirrorSpot.tapX(mirror) - box.minX(), 1, ClubMirrorSpot.tapZ(mirror)
                    - box.minZ(), ClubMirrorSpot.TAP_W, ClubMirrorSpot.TAP_H));
        }
        for (HideArea area : new HideArea[]{HideArea.KIDS, HideArea.CLUBHOUSE}) {
            List<HideNooks.Nook> nooks;
            try {
                nooks = HideNooks.of(site, area);
            } catch (IllegalArgumentException e) {
                continue; // the main room alone: no such area, and no round in it
            }
            for (HideNooks.Nook n : nooks) {
                WalkGrid.Point p = n.point();
                out.add(new Figure("a helper in " + n.name(), p.x() - box.minX(), p.y() - box.minY(), p.z() - box.minZ(),
                        0.6, 1.8));
            }
        }
        out.removeIf(f -> f.z() >= ClubhousePlanner.MAIN_Z || f.y() > 5); // the toy is on the hall's own floor
        return out;
    }

    /** Why a tap box at {@code s} would be too near one of {@code others}, or {@code null}. */
    static String crowded(ClubMirrorSpot.Spot s, Box box, List<Figure> others) {
        double x = s.x() + OUT * s.outX() - box.minX();
        double z = s.z() + OUT * s.outZ() - box.minZ();
        for (Figure o : others) {
            double reach = (TAP_W + o.wide()) / 2.0 + TAP_CLEAR;
            if (Math.abs(x - o.x()) < reach && Math.abs(z - o.z()) < reach) {
                return "its tap box would cover " + o.name();
            }
        }
        return null;
    }

    /**
     * Whose tap a toy at {@code s} would take, or {@code null}: somewhere among {@code stands} (feet, in the world) one can
     * reach and see one of {@code others}, and the line from the eyes to it goes through the toy's box, or begins in it
     * (nothing keeps anybody from standing in the toy).
     */
    static String inFront(ClubMirrorSpot.Spot s, Box box, List<Figure> others, List<WalkGrid.Point> stands, HideSight sight) {
        double x = s.x() + OUT * s.outX();
        double z = s.z() + OUT * s.outZ();
        double half = TAP_W / 2 + SWAY;
        double[] low = {x - half, s.y() - SWAY, z - half};
        double[] high = {x + half, s.y() + TAP_H + SWAY, z + half};
        for (Figure o : others) {
            double ox = box.minX() + o.x();
            double oy = box.minY() + o.y();
            double oz = box.minZ() + o.z();
            if (Math.max(Math.abs(ox - x), Math.abs(oz - z)) > REACH + TAP_W + o.wide()) {
                continue;
            }
            for (WalkGrid.Point p : stands) {
                double[] eye = {p.x(), p.y() + HideSight.EYE, p.z()};
                double dx = Math.max(0, Math.abs(ox - eye[0]) - o.wide() / 2);
                double dy = Math.max(0, Math.max(oy - eye[1], eye[1] - oy - o.high()));
                double dz = Math.max(0, Math.abs(oz - eye[2]) - o.wide() / 2);
                if (Math.sqrt(dx * dx + dy * dy + dz * dz) > REACH || !sight.sees(p, new WalkGrid.Point(ox, oy, oz))) {
                    continue;
                }
                for (double up : new double[]{0.2, 0.5, 0.85}) {
                    if (meets(eye, new double[]{ox, oy + up * o.high(), oz}, low, high)) {
                        return "it would be in front of " + o.name();
                    }
                }
            }
        }
        return null;
    }

    /** Whether the line from {@code a} to {@code b} touches the box from {@code low} to {@code high}. */
    static boolean meets(double[] a, double[] b, double[] low, double[] high) {
        double from = 0;
        double to = 1;
        for (int i = 0; i < 3; i++) {
            double d = b[i] - a[i];
            if (Math.abs(d) < 1e-9) {
                if (a[i] < low[i] || a[i] > high[i]) {
                    return false;
                }
                continue;
            }
            double t0 = (low[i] - a[i]) / d;
            double t1 = (high[i] - a[i]) / d;
            from = Math.max(from, Math.min(t0, t1));
            to = Math.min(to, Math.max(t0, t1));
        }
        return from <= to;
    }

    /** What can be seen from where in this room: the one Hide and Seek has worked out already. */
    static HideSight sight(ClubhouseSite site) {
        return HideSight.of(site.plan(), ClubhousePlanner.grown(site.box()) ? ClubhousePlanner.miniWorld(site.box()) : null);
    }

    /** Everywhere on the main room's floor somebody can stand. */
    static List<WalkGrid.Point> stands(ClubhouseSite site) {
        WalkGrid grid = WalkGrid.of(site.plan(), List.of());
        ClubhouseSite.Spot from = site.spawns().get(0);
        Box main = HideArea.mainInside(site.box());
        return grid.cellsOf(grid.floor(grid.at(from.x(), from.y(), from.z()))).stream()
                .filter(c -> !c.seat() && main.contains(c.cx(), c.h(), c.cz())).map(RegularWays::centre).toList();
    }

    /** The first clear spot in {@code site} with {@code rooms} built, or {@code null}. */
    static ClubMirrorSpot.Spot pick(ClubhouseSite site, ClubhousePlanner.Rooms rooms) {
        if (site == null || site.spawns().isEmpty()) {
            return null;
        }
        Box box = site.box();
        ClubhousePlanner.Rooms built = rooms == null ? ClubhousePlanner.Rooms.NONE : rooms;
        Map<Long, String> blocks = ClubMirrorSpot.blocks(site.plan());
        List<ClubhousePlanner.Seat> seats = new ArrayList<>();
        List<ClubhousePlanner.Prop> props = new ArrayList<>();
        try {
            seats.addAll(ClubhousePlanner.seats(box));
            props.addAll(ClubhousePlanner.decor(box, built));
            props.addAll(ChristmasDecor.props(box, true, List.of(), List.of(), Set.of()));
        } catch (RuntimeException e) {
            // a box the planner doesn't lay out: the blocks and the arrival spots decide
        }
        List<Figure> others = others(site, ClubMirrorSpot.pick(site, built, null));
        List<WalkGrid.Point> stands = stands(site);
        HideSight sight = sight(site);
        ClubhouseSite.Spot from = site.spawns().get(0);
        for (ClubMirrorSpot.Spot s : candidates(box, from)) {
            if (Math.hypot(s.x() - from.x(), s.z() - from.z()) >= NEAREST
                    && ClubMirrorSpot.blocked(s, blocks, site.spawns(), seats, props) == null
                    && crowded(s, box, others) == null && inFront(s, box, others, stands, sight) == null) {
                return s;
            }
        }
        return null;
    }

    private static Plan pickedFor;
    private static CompletableFuture<ClubMirrorSpot.Spot> picked;

    /**
     * Where the toy stands in the running Clubhouse; {@code null}: it isn't open, was built by hand, or has no room. It is
     * worked out once for each room, beside the server's own thread (looking from everywhere at everything takes a moment;
     * it reads plan data only), and until then there is none.
     */
    public static Place place(GamesService games) {
        Clubhouse club = Clubhouse.running(games);
        ClubhouseRoom room = club == null ? null : club.liveRoom();
        if (room == null || !room.open() || room.hand() || room.site() == null) {
            return null;
        }
        if (room.site().plan() != pickedFor) { // the same room: the same answer, not worked out again every second
            ClubhouseSite site = room.site();
            ClubhousePlanner.Rooms built = room.builtRooms();
            picked = CompletableFuture.supplyAsync(() -> pick(site, built)).exceptionally(e -> {
                Logger.getLogger("HomeCraftMgmt").log(Level.WARNING, "No place for the toy castle in the Clubhouse", e);
                return null;
            });
            pickedFor = site.plan();
        }
        ClubMirrorSpot.Spot s = picked.getNow(null);
        return s == null ? null : new Place(room.world(), s.x() + OUT * s.outX(), s.y(), s.z() + OUT * s.outZ(), s.yaw());
    }
}
