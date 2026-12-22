package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the toy castle stands in the generated Clubhouse: the way to Rosebell Castle for somebody who can't read
 * ({@code games.castle.CastleToy} puts it there, as displays only, so the Clubhouse's plan and its pinned hash are
 * untouched).
 *
 * <p><b>The spot</b> is found from the room as it is built: along the main room's four walls, the nearest to where people
 * arrive that is clear all year ({@link ClubMirrorSpot#blocked}, the mirror's own rule: a wall behind it, two blocks of
 * floor before it, no seat, arrival spot or decoration in it), with December's tree, presents and wreath counted as if
 * they were always there. Its tap box keeps clear of every other thing on that floor that answers a tap: the dressing
 * mirror, the Christmas Elf's and the reindeer's places, Santa. With no clear spot there is no toy, and the castle is
 * still reached from the Games screen.
 */
public final class CastleToySpot {

    /** The tap box: its middle this far out from the wall, this wide and high; and the clear gap round it (blocks). */
    public static final double OUT = 1.0;
    public static final double TAP_W = 1.8;
    public static final double TAP_H = 2.1;
    static final double TAP_CLEAR = 0.4;
    /** Not on top of where people arrive. */
    static final double NEAREST = 3.0;

    private CastleToySpot() {
    }

    /** The toy's place: its middle on the floor, and the way it faces. */
    public record Place(String world, double x, double y, double z, float yaw) {
    }

    /** Everywhere along the main room's walls, nearest to {@code from} first (then west to east, north to south). */
    static List<ClubMirrorSpot.Spot> candidates(Box box, ClubhouseSite.Spot from) {
        double floor = box.minY() + 1.0;
        int south = ClubhousePlanner.MAIN_Z - 1;
        List<ClubMirrorSpot.Spot> out = new ArrayList<>();
        for (int i = 2; i <= 30; i++) {
            if (!archway(i, ClubhousePlanner.ARCH_ARCADE_X0) && !archway(i, ClubhousePlanner.ARCH_TROPHY_X0)) {
                out.add(new ClubMirrorSpot.Spot(box.minX() + i, floor, box.minZ() + south, 0, -1));
            }
            out.add(new ClubMirrorSpot.Spot(box.minX() + i, floor, box.minZ() + 1.0, 0, 1));
            out.add(new ClubMirrorSpot.Spot(box.minX() + 1.0, floor, box.minZ() + i, 1, 0));
            out.add(new ClubMirrorSpot.Spot(box.minX() + 31.0, floor, box.minZ() + i, -1, 0));
        }
        out.sort(Comparator.comparingDouble((ClubMirrorSpot.Spot s) -> Math.hypot(s.x() - from.x(), s.z() - from.z()))
                .thenComparingDouble(ClubMirrorSpot.Spot::x).thenComparingDouble(ClubMirrorSpot.Spot::z));
        return out;
    }

    /** Whether a thing at {@code x} on the south wall would stand before a side room's archway (built or still to come). */
    private static boolean archway(int x, int x0) {
        return x > x0 - 2 && x < x0 + ClubhousePlanner.ARCH_W + 2;
    }

    /** Everything on the main room's floor that answers a tap, whatever the season, counted from the box's corner. */
    static List<ClubMirrorSpot.Other> others(Box box, ClubMirrorSpot.Spot mirror) {
        List<ClubMirrorSpot.Other> out = new ArrayList<>(ClubMirrorSpot.FIGURES);
        List<ChristmasFunDecor.Place> figures = new ArrayList<>(ChristmasFunDecor.ELF_SPOTS);
        figures.addAll(ChristmasFunDecor.DEER_PLACES);
        figures.addAll(ChristmasFunDecor.DEER_SPARE);
        for (ChristmasFunDecor.Place p : figures) {
            if (p.z() < ClubhousePlanner.MAIN_Z) {
                out.add(new ClubMirrorSpot.Other(p.name(), p.x(), p.z(), 0.9));
            }
        }
        if (mirror != null) {
            out.add(new ClubMirrorSpot.Other("the mirror", ClubMirrorSpot.tapX(mirror) - box.minX(),
                    ClubMirrorSpot.tapZ(mirror) - box.minZ(), ClubMirrorSpot.TAP_W));
        }
        return out;
    }

    /** Why a tap box at {@code s} would be too near one of {@code others}, or {@code null}. */
    static String crowded(ClubMirrorSpot.Spot s, Box box, List<ClubMirrorSpot.Other> others) {
        double x = s.x() + OUT * s.outX() - box.minX();
        double z = s.z() + OUT * s.outZ() - box.minZ();
        for (ClubMirrorSpot.Other o : others) {
            double reach = (TAP_W + o.wide()) / 2.0 + TAP_CLEAR;
            if (Math.abs(x - o.x()) < reach && Math.abs(z - o.z()) < reach) {
                return "its tap box would cover " + o.name();
            }
        }
        return null;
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
        List<ClubMirrorSpot.Other> others = others(box, ClubMirrorSpot.pick(site, built, null));
        ClubhouseSite.Spot from = site.spawns().get(0);
        for (ClubMirrorSpot.Spot s : candidates(box, from)) {
            if (Math.hypot(s.x() - from.x(), s.z() - from.z()) >= NEAREST
                    && ClubMirrorSpot.blocked(s, blocks, site.spawns(), seats, props) == null
                    && crowded(s, box, others) == null) {
                return s;
            }
        }
        return null;
    }

    private static Plan pickedFor;
    private static ClubMirrorSpot.Spot picked;

    /** Where the toy stands in the running Clubhouse; {@code null}: it isn't open, was built by hand, or has no room. */
    public static Place place(GamesService games) {
        Clubhouse club = Clubhouse.running(games);
        ClubhouseRoom room = club == null ? null : club.liveRoom();
        if (room == null || !room.open() || room.hand() || room.site() == null) {
            return null;
        }
        if (room.site().plan() != pickedFor) { // the same room: the same answer, not worked out again every second
            picked = pick(room.site(), room.builtRooms());
            pickedFor = room.site().plan();
        }
        ClubMirrorSpot.Spot s = picked;
        return s == null ? null : new Place(room.world(), s.x() + OUT * s.outX(), s.y(), s.z() + OUT * s.outZ(), s.yaw());
    }
}
