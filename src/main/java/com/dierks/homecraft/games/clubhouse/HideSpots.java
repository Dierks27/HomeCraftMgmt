package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Hide and Seek's places in the generated Clubhouse (0.61.0; pure): where the game's start post stands on the party
 * floor, where the seeker counts (facing the party floor's north wall), where a hider who strays is put back, and the
 * NPC helpers' hiding spots. Every one is worked out from the planner's own numbers, so it follows the plan; the tests
 * check that each is a place a body stands on the walk grid ({@link WalkGrid}): reachable on foot from the party floor,
 * not a seat, with room over it, and inside its area.
 *
 * <p>The spots are the kinds of place a child hides: in the hedge maze (its dead end, its far corner), in the doll's
 * house (the kitchen behind the table, the living room), at the far end of the Mini World's lane; in the Arcade Room the ball pit, behind the toy counter, behind
 * the bean bags and between two cabinets; in the main room behind the bar, behind the armchair by the books, by the
 * fireplace, in the putting green's corner and behind the card table. Plan 17 (the Mini World's meadow): in the cave,
 * by the castle's slide, under the toadstool and behind the Mouse House.
 */
final class HideSpots {

    /** One hiding spot: its short name (the status line, the tests), the block (x, z offsets) and which area it is in. */
    record Spot(String name, int i, int k, HideArea room) {
    }

    /**
     * Every NPC hiding spot, by the smallest area it is in. A spot in the Party Room is in every area; one in the Arcade
     * Room in the two bigger ones; one in the main room only in the whole Clubhouse.
     */
    static final List<Spot> ALL = List.of(
            // the Party Room: the Mini World's maze, the doll's house and the lane, the meadow
            new Spot("maze dead end", ClubhousePlanner.MINI_X0 + 3, ClubhousePlanner.MINI_Z0 + 1, HideArea.PARTY),
            new Spot("maze corner", ClubhousePlanner.MINI_X0 + 1, ClubhousePlanner.MAZE_Z1 - 1, HideArea.PARTY),
            new Spot("doll's kitchen", ClubhousePlanner.HOUSE_X0 + 2, ClubhousePlanner.HOUSE_MID_Z - 1, HideArea.PARTY),
            new Spot("doll's living room", ClubhousePlanner.HOUSE_X0 + 2, ClubhousePlanner.HOUSE_MID_Z + 2,
                    HideArea.PARTY),
            new Spot("lane end", ClubhousePlanner.MINI_X1, ClubhousePlanner.LANE_Z1, HideArea.PARTY),
            // plan 17: the Mini World's meadow
            new Spot("in the cave", ClubhousePlanner.CAVE_X0 + 1, ClubhousePlanner.CAVE_Z, HideArea.PARTY),
            new Spot("by the slide", ClubhousePlanner.CASTLE_X0 - 2, ClubhousePlanner.CAVE_Z, HideArea.PARTY),
            new Spot("under the toadstool", ClubhousePlanner.TOADSTOOL[0] - 1, ClubhousePlanner.TOADSTOOL[1],
                    HideArea.PARTY),
            new Spot("behind the mouse house", ClubhousePlanner.MOUSE_X0 + 1, ClubhousePlanner.MOUSE_Z1 + 1,
                    HideArea.PARTY),
            // the Arcade Room: the ball pit, the toy counter, the bean bags, the cabinets
            new Spot("ball pit", ClubhousePlanner.ARCADE_X0 + ClubhousePlanner.PIT_X1 - 1,
                    ClubhousePlanner.PIT_Z1 - 1, HideArea.KIDS),
            new Spot("behind the toy counter", ClubhousePlanner.ARCADE_X0 + ClubhousePlanner.PLUSH_COUNTER_X[1],
                    ClubhousePlanner.PLUSH_COUNTER_Z + 1, HideArea.KIDS),
            new Spot("behind the bean bags", ClubhousePlanner.ARCADE_X0 + ClubhousePlanner.NOOK_X0, -1, HideArea.KIDS),
            new Spot("between the cabinets", ClubhousePlanner.ARCADE_X0 + 1, ClubhousePlanner.MAIN_Z + 15,
                    HideArea.KIDS),
            // the main room: the bar, the reading nook, the fireplace, the putting green, the gallery
            new Spot("behind the bar", 2, 5, HideArea.CLUBHOUSE),
            new Spot("behind the reading chair", 2, 18, HideArea.CLUBHOUSE),
            new Spot("by the fireplace", 3, ClubhousePlanner.CHIMNEY_Z0 + 2, HideArea.KIDS),
            new Spot("putting green corner", 30, 1, HideArea.CLUBHOUSE),
            new Spot("behind the card table", 30, 28, HideArea.KIDS));

    /** Those that stand elsewhere in the tall house (plan 20), by name; the others are the same. */
    private static final List<Spot> TALL = List.of(
            new Spot("maze dead end", 20, ClubhousePlanner.MINI_Z0 + 1, HideArea.PARTY), // west of the front door now
            new Spot("ball pit", ClubhousePlanner.ARCADE_X0 + KidsWing.PIT_X1 - 1, ClubhousePlanner.PIT_Z1 - 1,
                    HideArea.KIDS),
            new Spot("behind the reading chair", 3, 18, HideArea.CLUBHOUSE), // the fireside's: the corner past it
            new Spot("by the fireplace", 3, GrandHall.CHIMNEY_Z0 + 2, HideArea.CLUBHOUSE),
            new Spot("putting green corner", 1, 28, HideArea.KIDS),
            new Spot("behind the card table", 14, 30, HideArea.KIDS)); // the den under the tree

    /** The tall house's Mini World spots: nine corners of its maze, its doll's house, its lane and its meadow. */
    static final List<Spot> TALL_MINI = miniSpots();

    private static List<Spot> miniSpots() {
        List<Spot> out = new ArrayList<>(ALL.stream().filter(s -> s.room() == HideArea.PARTY).toList());
        for (Spot t : TALL) {
            out.replaceAll(s -> s.name().equals(t.name()) ? t : s);
        }
        return List.copyOf(out);
    }

    /** How hard a Mini World spot is to find. */
    static com.dierks.homecraft.games.SkillLevel miniLevel(String name) {
        return switch (name) {
            case "in the cave", "maze corner" -> com.dierks.homecraft.games.SkillLevel.HARD;
            case "maze dead end", "lane end", "under the toadstool", "doll's kitchen", "by the slide" ->
                    com.dierks.homecraft.games.SkillLevel.EASY;
            default -> com.dierks.homecraft.games.SkillLevel.NORMAL;
        };
    }

    private HideSpots() {
    }

    /** Every NPC hiding spot of the house in {@code box}, in the same order. */
    static List<Spot> all(Box box) {
        if (!ClubhousePlanner.high(box)) {
            return ALL;
        }
        List<Spot> out = new ArrayList<>(ALL);
        for (Spot t : TALL) {
            out.replaceAll(s -> s.name().equals(t.name()) ? t : s);
        }
        return out;
    }

    /** The NPC hiding spots a round in {@code area} may use. */
    static List<Spot> of(Box box, HideArea area) {
        List<Spot> out = new ArrayList<>();
        for (Spot s : all(box)) {
            if (s.room().ordinal() <= area.ordinal()) {
                out.add(s);
            }
        }
        return out;
    }

    /** The block (x, z) of {@code s} in {@code box}: a {@code k} of -1 is the room's last row (its back wall's row). */
    static int[] block(Box box, Spot s) {
        int k = s.k() < 0 ? ClubhousePlanner.z1(box) : s.k();
        return new int[]{box.minX() + s.i(), box.minZ() + k};
    }

    /** Where {@code s} is in {@code box}: its block's middle, on the floor (its feet; a carpet's top is near enough). */
    static WalkGrid.Point point(Box box, Spot s) {
        int[] b = block(box, s);
        return new WalkGrid.Point(b[0] + 0.5, box.minY() + 1, b[1] + 0.5);
    }

    // ---- the party floor ----------------------------------------------------------------------------------------

    /**
     * The start post (x, z offsets): on the party floor's east edge, between the dance floor and the trampoline's rim,
     * clear of the way to the trampoline and of the balloons; facing the dance floor (west).
     */
    static final int POST_X = ClubhousePlanner.PARTY_X1;
    static final int POST_Z = ClubhousePlanner.MAIN_Z + 7;
    static final float POST_YAW = 90f;
    /** Where the seeker counts: against the party floor's north wall, facing it. */
    static final int COUNT_X = 22;
    static final int TALL_COUNT_X = 17; // beside the wider archway
    static final int COUNT_Z = ClubhousePlanner.MAIN_Z;
    static final float COUNT_YAW = 180f;
    /** Where someone outside the area is put at the start (and a stray with nowhere better): the dance floor's middle. */
    static final int START_X = 21;
    static final int START_Z = ClubhousePlanner.MAIN_Z + 5;

    /** The start post in {@code box}: its block's middle on the floor, facing the dance floor. */
    static ClubhousePlanner.Place3 post(Box box) {
        if (MouseTown.is(box)) {
            return MouseTown.post(box);
        }
        return new ClubhousePlanner.Place3(box.minX() + POST_X + 0.5, box.minY() + 1, box.minZ() + POST_Z + 0.5,
                POST_YAW);
    }

    /** Where the seeker counts in {@code box}: facing the wall. */
    static ClubhouseSite.Spot count(Box box) {
        if (MouseTown.is(box)) {
            return MouseTown.count(box);
        }
        return new ClubhouseSite.Spot(box.minX() + (ClubhousePlanner.high(box) ? TALL_COUNT_X : COUNT_X) + 0.5, box.minY() + 1, box.minZ() + COUNT_Z + 0.5,
                COUNT_YAW);
    }

    /**
     * 0.68.0, home: where someone who is found sits out and watches when the found don't help look (the setup screen's
     * choice): the party floor's dance floor, the open middle of the Party Room, where the looker counted. Its air, floor
     * to three blocks up. Nobody hides on it (it is all open floor), no worked-out hiding spot is within
     * {@value HideNooks#HOME_CLEAR} blocks of it ({@link HideNooks}), and whoever sits out is kept on it, so they can
     * never give a hider away by standing next to them.
     */
    static Box watch(Box box) {
        if (MouseTown.is(box)) {
            return MouseTown.home(box);
        }
        return new Box(box.minX() + ClubhousePlanner.DANCE_X0, box.minY() + 1, box.minZ() + ClubhousePlanner.DANCE_Z0,
                box.minX() + ClubhousePlanner.DANCE_X1, box.minY() + 4, box.minZ() + ClubhousePlanner.DANCE_Z1);
    }

    /** Where someone found is put to watch from: the dance floor's middle (as {@link #start}), facing the room. */
    static ClubhouseSite.Spot watchSpot(Box box) {
        if (MouseTown.is(box)) {
            return MouseTown.start(box);
        }
        return new ClubhouseSite.Spot(box.minX() + START_X + 0.5, box.minY() + 1, box.minZ() + START_Z + 0.5, 0f);
    }

    /** Where a player outside the area is put at the start, and where a stray goes with nowhere better. */
    static ClubhouseSite.Spot start(Box box) {
        if (MouseTown.is(box)) {
            return MouseTown.start(box);
        }
        return new ClubhouseSite.Spot(box.minX() + START_X + 0.5, box.minY() + 1, box.minZ() + START_Z + 0.5, 90f);
    }
}
