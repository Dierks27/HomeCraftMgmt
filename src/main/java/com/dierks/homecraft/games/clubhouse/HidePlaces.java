package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which hiding places a Clubhouse has (plan 20; pure): the great house's own list ({@link HideFurniture}), with the rooms
 * that are switched on, and in a room its owner saved only those whose air and floor are still there. Every other house
 * has none here: Hide and Seek works its corners out from the room, as it always has ({@link HideNooks}).
 */
final class HidePlaces {

    /** Every place of the great house, in the order of the walk through it. */
    static final List<HidePlace> ALL = HideFurniture.ALL.stream().map(HidePiece::place).toList();

    private static final Map<String, List<HidePlace>> CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(4, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<HidePlace>> eldest) {
                    return size() > 6;
                }
            });

    private HidePlaces() {
    }

    /** Whether {@code p} belongs to a house with {@code rooms}. */
    static boolean stands(HidePlace p, ClubhousePlanner.Rooms rooms) {
        boolean arcade = rooms != null && rooms.arcade();
        boolean party = rooms != null && rooms.trophy();
        return switch (p.room()) {
            // (what is dug into the wall between the two rooms needs the other's wall behind it)
            case ARCADE, TOYS -> arcade && (party || !p.key().equals("passage") && !p.key().equals("under_slide")
                    && !p.key().startsWith("panel"));
            case GARDEN -> party && (arcade || !p.key().endsWith("_door"));
            case PARTY, MINI -> party;
            case MICE -> arcade && party; // (behind the wall of the one is the wall of the other)
            case SKYWALK -> arcade && party;
            case BRIDGE -> !p.key().startsWith("sunrise") || arcade && party;
            case GREEN -> arcade || !p.key().equals("ticket_booth");
            default -> true;
        };
    }

    /** The places of the house {@code site}, or none when it isn't a great house. */
    static List<HidePlace> of(ClubhouseSite site) {
        if (site != null && MouseTown.is(site.box())) {
            return TownPlaces.PLACES; // the town is always HCM's own, whole
        }
        if (site == null || !ClubhousePlanner.high(site.box())) {
            return List.of();
        }
        String key = site.plan().hash() + "@" + site.box();
        return CACHE.computeIfAbsent(key, k -> {
            Box box = site.box();
            WalkGrid grid = grid(site);
            boolean arcade = site.in(box.minX() + 12.5, box.minY() + 1, box.minZ() + 40.5);
            boolean party = site.in(box.minX() + 21.5, box.minY() + 1, box.minZ() + 37.5);
            ClubhousePlanner.Rooms rooms = new ClubhousePlanner.Rooms(arcade, party, false, false);
            List<HidePlace> out = new ArrayList<>();
            for (HidePlace p : ALL) {
                if (stands(p, rooms) && whole(grid, box, p)) {
                    out.add(p);
                }
            }
            return List.copyOf(out);
        });
    }

    /**
     * The ground Hide and Seek is played on in {@code site}: where a body stands, and the holes one block high that are
     * hiding places for somebody small; all of Mouse Town.
     */
    static WalkGrid grid(ClubhouseSite site) {
        if (MouseTown.is(site.box())) {
            return WalkGrid.mice(site.plan());
        }
        if (!ClubhousePlanner.high(site.box())) {
            return WalkGrid.of(site.plan(), List.of());
        }
        Box box = site.box();
        Set<Long> low = new HashSet<>();
        for (HidePlace p : ALL) {
            if (p.low()) {
                p.cells().forEach(c -> low.add(RegularSpots.key(box.minX() + c[0], box.minY() + c[1], box.minZ() + c[2])));
            }
        }
        if (!low.isEmpty()) {
            MouseHoles.ways().forEach(c -> low.add(RegularSpots.key(box.minX() + c[0], box.minY() + c[1], box.minZ() + c[2])));
        }
        return low.isEmpty() ? WalkGrid.of(site.plan(), List.of()) : WalkGrid.small(site.plan(), low);
    }

    /** Whether every block of {@code p}, and the one it is left by, can be stood in. */
    private static boolean whole(WalkGrid grid, Box box, HidePlace p) {
        for (int n = 0; n < p.cells().size(); n++) {
            WalkGrid.Cell c = grid.at(p.at(box, n));
            if (c == null || c.seat()) {
                return false;
            }
        }
        return grid.at(p.outside(box)) != null;
    }

    /** The pictures of the places a house with {@code rooms} has, in {@code box}. */
    static List<ClubhousePlanner.Prop> decor(Box box, ClubhousePlanner.Rooms rooms) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        if (!ClubhousePlanner.high(box)) {
            return out;
        }
        for (HidePiece piece : HideFurniture.ALL) {
            if (!stands(piece.place(), rooms)) {
                continue;
            }
            for (ClubhousePlanner.Prop p : piece.props) {
                out.add(new ClubhousePlanner.Prop(p.key(), p.what(), p.block(), box.minX() + p.x(), box.minY() + p.y(),
                        box.minZ() + p.z(), p.yaw(), p.sx(), p.sy(), p.sz(), p.look()));
            }
        }
        return out;
    }

    /** Take from {@code props} the pictures of places {@code site} hasn't (an owner's save that is built otherwise). */
    static void keepStanding(List<ClubhousePlanner.Prop> props, ClubhouseSite site) {
        Set<String> have = new HashSet<>();
        for (HidePlace p : of(site)) {
            have.add(p.key());
        }
        props.removeIf(p -> p.key().startsWith(HidePlace.PREFIX) && !have.contains(keyOf(p.key())));
    }

    /** The place a picture's key is of ({@code hide.<place>.…}), or {@code null}. */
    static String keyOf(String prop) {
        if (prop == null || !prop.startsWith(HidePlace.PREFIX)) {
            return null;
        }
        int end = prop.indexOf('.', HidePlace.PREFIX.length());
        return end < 0 ? null : prop.substring(HidePlace.PREFIX.length(), end);
    }

    /** The blocks of {@code places} behind something closed, for whoever is not playing to keep out of (the regulars). */
    static List<Box> closedBoxes(Box box, List<HidePlace> places) {
        List<Box> out = new ArrayList<>();
        for (HidePlace p : places) {
            if (p.closed()) {
                out.addAll(boxes(box, p));
            }
        }
        return out;
    }

    /** The air of {@code p}, block by block, two high. */
    static List<Box> boxes(Box box, HidePlace p) {
        List<Box> out = new ArrayList<>();
        for (int[] c : p.cells()) {
            out.add(new Box(box.minX() + c[0], box.minY() + c[1], box.minZ() + c[2], box.minX() + c[0], box.minY() + c[1]
                    + (p.low() ? 0 : 1), box.minZ() + c[2]));
        }
        return out;
    }

    /** The air behind everything closed in a house with {@code rooms}: some of it is in the walls between its rooms. */
    static List<Box> dugOut(Box box, ClubhousePlanner.Rooms rooms) {
        return closedBoxes(box, ALL.stream().filter(p -> stands(p, rooms)).toList());
    }

    /** The place feet at (x, y, z) are in, or {@code null}. */
    static HidePlace at(Box box, List<HidePlace> places, double x, double y, double z) {
        for (HidePlace p : places) {
            if (p.holds(box, x, y, z)) {
                return p;
            }
        }
        return null;
    }
}
