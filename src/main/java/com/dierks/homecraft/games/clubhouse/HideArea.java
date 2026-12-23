package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a round of Hide and Seek is played (0.61.0; pure): the Kids' Party Room alone, the Party Room and the Arcade
 * Room (with the Foyer between their two archways, the only way from one to the other), or the whole Clubhouse:
 * the great house's galleries and skywalk too (plan 20), and the hiding places in each area's walls. Never the rooms over
 * them: the Game Parlor has the money games, and the secret room is a secret. A hider who leaves
 * the area (through an archway, up the secret door, into the Parlor's nook) is put gently back inside it.
 *
 * <p>Every box comes from the planner ({@link ClubhousePlanner}), so the area follows the plan: the rooms' air, the
 * archways' air and the main room's air, floor to ceiling.
 */
public enum HideArea {

    /** The Kids' Party Room: the party floor, the trampoline, the Mini World (plan 17: to its back wall). */
    PARTY,
    /** The Party Room, the Arcade Room and the Foyer between them. */
    KIDS,
    /** The main room, the Arcade Room and the Party Room (plan 20: with the galleries and the skywalk). */
    CLUBHOUSE,
    /** Mouse Town under the floor ({@link MouseTown}): everybody who plays there is a mouse. Its box is its own. */
    TOWN;

    /** The areas of the house, the smallest first. */
    static final List<HideArea> HOUSE = List.of(PARTY, KIDS, CLUBHOUSE);

    /** Whether a hiding place of {@code other}'s is in this one too: the house's grow, the town is by itself. */
    boolean holds(HideArea other) {
        return this == TOWN || other == TOWN ? this == other : other.ordinal() <= ordinal();
    }

    /** How many rooms it is (a bigger number: a bigger area), the screen's count on its picture. */
    public int size() {
        return ordinal() + 1;
    }

    /** The boxes of air this area is, in the generated Clubhouse's box {@code box} (with its grown wing). */
    public List<Box> boxes(Box box) {
        if (this == TOWN) {
            return MouseTown.is(box) ? List.of(MouseTown.inside(box)) : List.of();
        }
        List<Box> out = new ArrayList<>(rooms(box));
        if (ClubhousePlanner.high(box)) { // plan 20
            if (this == CLUBHOUSE) {
                out.add(ClubhousePlanner.mainInside(box)); // up the stairs too: the galleries, the bridge
                out.addAll(GrandHall.upperWays(box, ClubhousePlanner.Rooms.BOTH)); // and the skywalk
            }
            out.addAll(MouseHoles.air(box)); // the mouse holes in its wall
            for (HidePlace p : HidePlaces.ALL) { // and the hiding places in its walls
                if (holds(p.room().area)) {
                    out.addAll(HidePlaces.boxes(box, p));
                }
            }
        }
        return out;
    }

    private List<Box> rooms(Box box) {
        List<Box> out = new ArrayList<>(ClubhousePlanner.trophyBoxes(box));
        if (this == PARTY) {
            return out;
        }
        out.addAll(ClubhousePlanner.arcadeBoxes(box));
        out.add(ClubhousePlanner.arch(box, true));
        out.add(ClubhousePlanner.arch(box, false));
        if (this == KIDS) {
            out.add(foyer(box));
        } else {
            out.add(mainInside(box));
        }
        return out;
    }

    /**
     * The Foyer's air: the main room's rows from the Foyer's first to its last, wall to wall (plan 20: the hall's south
     * end, under the bridge).
     */
    static Box foyer(Box box) {
        boolean tall = ClubhousePlanner.high(box);
        return new Box(box.minX() + 1, box.minY() + 1, box.minZ() + (tall ? GrandHall.SOUTH_END_Z0
                : ClubhousePlanner.FOYER_Z0), box.maxX() - 1, box.minY() + (tall ? GrandHall.DECK - 1
                : ClubhousePlanner.SIDE_TOP), box.minZ() + ClubhousePlanner.MAIN_Z - 2);
    }

    /**
     * The main room's air downstairs, wall to wall: floor to its ceiling, or (plan 20) to the galleries over it.
     */
    static Box mainInside(Box box) {
        return new Box(box.minX() + 1, box.minY() + 1, box.minZ() + 1, box.maxX() - 1, box.minY()
                + (ClubhousePlanner.high(box) ? GrandHall.DECK - 1 : ClubhousePlanner.WALL_TOP), box.minZ() + ClubhousePlanner.MAIN_Z - 2);
    }

    /** Whether feet at (x, y, z) are inside any of {@code boxes}. */
    public static boolean contains(List<Box> boxes, double x, double y, double z) {
        if (boxes == null) {
            return false;
        }
        for (Box b : boxes) {
            if (b.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    /** The area after this one on the screen (round and round). */
    public HideArea next() {
        return ordinal() + 1 < HOUSE.size() ? HOUSE.get(ordinal() + 1) : PARTY;
    }
}
