package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import com.dierks.homecraft.games.gen.api.Box;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The little Christmas events in the generated room (0.66.0), pure: where the Elf hides, where the eight reindeer
 * stand, where Santa's plate is, and what each looks like, as {@link ClubhousePlanner.Prop}s that {@link ClubDecor}
 * draws (the Elf himself is {@link ClubElf}'s). Nothing here is a block: the plan and its hash are untouched.
 *
 * <p><b>Places.</b> Each is a spot worked out from the plan's own numbers, as an offset from the box's corner: on the
 * floor, on a carpet, on a table's slab or on top of a counter. A place is used only where the room really has it
 * ({@link #usable}: the block it stands on is there, the air it stands in is free), so a room without its side rooms, or
 * with its wing at the old size, simply has fewer; {@code ChristmasFunDecorTest} checks every one in every size the room
 * can have: in no block, on no seat, arrival spot, cabinet, regular's place or colour path, clear of the room's own
 * decoration and the tree, within reach of somewhere a player can stand, and a clear gap from every other thing in the
 * Clubhouse that answers a tap (the Hide and Seek start post, a cabinet, the race table, the Feast Pot, a present,
 * Santa's stops, the secret ways in, the plate and each other), so a tap meant for a figure is never another's.
 *
 * <p><b>Fair to find</b> (the owner: no sound that leads to them, "it's just too easy"): each is in plain sight from
 * the right side (behind the bar, beside the chimney, round the back of the tree, in a corner by a planter), never
 * inside anything. Nothing glints or calls.
 */
final class ChristmasFunDecor {

    /** Every key here starts with Christmas's own prefix, so it comes and goes with the rest. */
    static final String DEER = "xmas.deer.";
    static final String PLATE = "xmas.plate.";
    static final String TREAT = PLATE + "treat.";
    /** The Elf's height (a mannequin at half size), a reindeer's, and what stands on the plate. */
    static final double ELF_HEIGHT = 0.95;
    static final double DEER_HEIGHT = 1.0;
    /** The Elf's size against a player's. */
    static final double ELF_SCALE = 0.5;

    private ChristmasFunDecor() {
    }

    /**
     * A place for a little figure.
     *
     * @param name what an admin is told ("behind the bar")
     * @param x,z  its middle, blocks from the box's corner
     * @param y    its feet over the box's bottom
     * @param yaw  the way it faces
     */
    record Place(String name, double x, double y, double z, float yaw) {
    }

    private static final double CARPET = RegularSpots.CARPET;

    /**
     * Where the Elf can hide: the main room first (every room has it), then the Arcade Room, then the Party Room. The
     * order is part of the rule (the day picks by number), so new places go at the end of the list.
     */
    static final List<Place> ELF_SPOTS = List.of(
            new Place("behind the bar", 2.5, 1 + CARPET, 6.5, -90),
            new Place("on the bar", 4.5, 2, 8.0, -90),
            new Place("beside the fireplace", 1.6, 1, 29.6, -60),
            new Place("round the back of the tree", 17.5, 1 + CARPET, 2.2, -150),
            new Place("on the little round table", 27.5, 2 + CARPET, 28.5, 90),
            new Place("at the end of the trophy shelf", 30.5, 2, 8.5, 90),
            new Place("in the corner by the planter", 8.5, 1, 30.5, 180),
            new Place("on the putting green", 25.5, 1 + CARPET, 2.5, 60),
            new Place("by the bookshelves", 2.5, 1 + CARPET, 19.5, -90),
            new Place("in the corner past the bar", 1.5, 1, 1.5, -45),
            new Place("in the Arcade Room, just inside the door", 14.5, 1, 33.5, 90),
            new Place("in the Arcade Room, between two cabinets", 1.5, 1, 35.0, -90),
            new Place("on the ball pit's wall", 10.5, 2 + CARPET, 56.5, 135),
            new Place("in the Arcade Room, by the bean bags", 1.5, 1 + CARPET, 58.5, -90),
            new Place("in the Arcade Room, by the plush shelf", 14.5, 1, 56.5, 90),
            new Place("on the trampoline's corner", 30.5, 2 + CARPET, 38.5, 45),
            new Place("in the Party Room's far corner", 30.5, 1, 42.5, 90),
            new Place("in the Party Room, by the wall", 17.5, 1, 37.5, -90));

    /**
     * The same in the tall house (plan 20), number for number: a day's Elf is in the same room as before, and nearly
     * always at the same thing.
     */
    static final List<Place> TALL_ELF_SPOTS = List.of(
            new Place("behind the bar", 2.5, 1 + CARPET, 6.5, -90),
            new Place("on the bar", 4.5, 2, 8.0, -90),
            new Place("beside the wood basket by the fireplace", 1.6, 1, 19.6, -60),
            new Place("round the back of the tree", 17.0, 6 + CARPET, 29.3, -20),
            new Place("on the little tea table upstairs", 27.5, 7 + CARPET, 4.5, 90),
            new Place("at the end of the trophy shelf", 30.5, 7, 8.5, 90),
            new Place("in the corner behind the putting green", 1.5, 1 + CARPET, 29.5, -150),
            new Place("on the putting green", 4.9, 1 + CARPET, 25.0, -60),
            new Place("in the Rose Corner, by the cherry pot", 24.1, 1, 28.9, -60),
            new Place("in the corner past the bar", 3.3, 1, 1.4, -45),
            new Place("in the Arcade Room, just inside the door", 14.5, 1, 34.2, 90),
            new Place("in the Arcade Room, between two cabinets", 1.5, 1, 35.0, -90),
            new Place("on the ball pit's wall", 8.5, 2 + CARPET, 56.5, 135),
            new Place("in the Arcade Room, by the bean bags", 1.5, 1 + CARPET, 58.5, -90),
            new Place("in the Arcade Room, by the plush shelf", 13.5, 1, 57.4, 90),
            new Place("on the trampoline's wall", 25.5, 2 + CARPET, 34.4, 90),
            new Place("in the Party Room, before the puppet theatre", 26.85, 1, 41.6, 90),
            new Place("in the Party Room, by the garden path", 17.4, 1, 42.1, -110));

    /**
     * Rudolph's place (turned round in 0.68.1; he used to face the hedge). He is the star of the hunt: nobody sees him
     * from where they arrive, for the tree is in front of him, but he looks out past its west side, so whoever walks up
     * that side of the hall, or goes to look behind the tree, meets his face and his red nose.
     */
    static final Place BEHIND_THE_TREE = new Place("round the back of the tree", 14.3, 1 + CARPET, 2.2, 62);

    /**
     * Where the eight reindeer stand ({@link ChristmasFun#RUDOLPH} first), spread over the three rooms, and, for a
     * room that hasn't a reindeer's place (no side rooms, or the wing at its old size), where it stands in the main room.
     */
    static final List<Place> DEER_PLACES = List.of(
            BEHIND_THE_TREE,
            new Place("beside the fireplace", 1.6, 1, 22.6, -120),
            new Place("on the bar", 4.5, 2, 5.0, -90),
            new Place("in the corner by the planter", 23.5, 1, 30.5, 180),
            new Place("in the Arcade Room, on the ball pit's wall", 4.5, 2 + CARPET, 56.5, -135),
            new Place("in the Arcade Room, by the bean bags", 3.5, 1 + CARPET, 58.5, 0),
            new Place("in the Party Room, by the trampoline", 28.0, 1, 39.5, 90),
            new Place("in the Party Room, by the door", 17.5, 1, 33.5, -90));
    static final List<Place> DEER_SPARE = List.of(
            BEHIND_THE_TREE,
            new Place("beside the fireplace", 1.6, 1, 22.6, -120),
            new Place("on the bar", 4.5, 2, 5.0, -90),
            new Place("in the corner by the planter", 23.5, 1, 30.5, 180),
            new Place("on the putting green", 25.5, 1 + CARPET, 6.5, 120),
            new Place("at the end of the trophy shelf", 30.5, 2, 24.5, 90),
            new Place("by the jukebox", 2.5, 1 + CARPET, 13.5, -90),
            new Place("behind a pillar", 7.5, 1, 15.5, -90));

    /** The tall house's (plan 20): the same reindeer by number, each at what stands in for its old place. */
    static final Place BEHIND_THE_TALL_TREE = new Place("round the back of the tree", 14.4, 6 + CARPET, 29.0, 120);
    static final List<Place> TALL_DEER_PLACES = List.of(
            BEHIND_THE_TALL_TREE,
            new Place("beside the fireplace", 3.2, 1, 20.6, -140),
            new Place("on the bar", 4.5, 2, 5.0, -90),
            new Place("in the Rose Corner, by the way in", 24.5, 1, 26.2, -70),
            new Place("in the Arcade Room, on the ball pit's wall", 5.2, 2 + CARPET, 56.5, -170),
            new Place("in the Arcade Room, by the bean bags", 3.5, 1 + CARPET, 58.5, 0),
            new Place("in the Party Room, by the dance floor", 23.3, 1, 34.9, 60),
            new Place("in the Party Room, by the toadstool door", 23.2, 1, 42.2, 150));
    static final List<Place> TALL_DEER_SPARE = List.of(
            BEHIND_THE_TALL_TREE,
            new Place("beside the fireplace", 3.2, 1, 20.6, -140),
            new Place("on the bar", 4.5, 2, 5.0, -90),
            new Place("in the Rose Corner, by the way in", 24.5, 1, 26.2, -70),
            new Place("on the putting green", 4.9, 1 + CARPET, 28.4, 135),
            new Place("at the end of the trophy shelf", 30.5, 7, 24.5, 90),
            new Place("behind the putting green's flag", 1.5, 1 + CARPET, 27.3, -90),
            new Place("behind a pillar", 9.5, 1, 5.5, -90));

    /** Santa's plate: on the low table in front of the fire, between the armchairs; the glass stands beside it. */
    static final Place PLATE_AT = new Place("on the table by the fireplace", 4.5, 1.5, 26.42, -90);
    static final Place TALL_PLATE_AT = new Place("on the table by the fireplace", 4.5, 1.5, 14.42, -90);
    static final double GLASS_Z = 0.42;

    // ---- the places of a box's house --------------------------------------------------------------------------------

    static List<Place> elves(Box box) {
        return ClubhousePlanner.high(box) ? TALL_ELF_SPOTS : ELF_SPOTS;
    }

    static List<Place> deerOwn(Box box) {
        return ClubhousePlanner.high(box) ? TALL_DEER_PLACES : DEER_PLACES;
    }

    static List<Place> deerSpare(Box box) {
        return ClubhousePlanner.high(box) ? TALL_DEER_SPARE : DEER_SPARE;
    }

    static Place plateAt(Box box) {
        return ClubhousePlanner.high(box) ? TALL_PLATE_AT : PLATE_AT;
    }

    // ---- which places a room has ----------------------------------------------------------------------------------

    /**
     * Whether {@code p} is a real place in the room of {@code blocks}: its feet are on what stands there (a floor's or a
     * counter's top, a carpet, a table's slab) and the air up to {@code height} over them is free.
     */
    static boolean usable(Map<Long, String> blocks, Box box, Place p, double height) {
        int x = box.minX() + (int) Math.floor(p.x());
        int z = box.minZ() + (int) Math.floor(p.z());
        int cy = (int) Math.floor(p.y() + 1e-6);
        if (p.x() < 1 || p.z() < 1 || p.x() >= box.sizeX() - 1 || p.z() >= box.sizeZ() - 1) {
            return false;
        }
        double over = p.y() - cy;
        String feet = blocks.get(RegularSpots.key(x, box.minY() + cy, z));
        String under = blocks.get(RegularSpots.key(x, box.minY() + cy - 1, z));
        boolean stands;
        if (Math.abs(over) < 1e-6) {
            stands = WalkGrid.free(feet) && solid(under);
        } else if (Math.abs(over - CARPET) < 1e-6) {
            stands = WalkGrid.carpet(feet) && under != null && !WalkGrid.free(under);
        } else {
            stands = Math.abs(over - 0.5) < 1e-6 && feet != null && ClubhousePlanner.id(feet).endsWith("_slab")
                    && feet.contains("type=bottom");
        }
        if (!stands) {
            return false;
        }
        for (int y = cy + 1; y <= (int) Math.floor(p.y() + height - 1e-6); y++) {
            if (!WalkGrid.free(blocks.get(RegularSpots.key(x, box.minY() + y, z)))) {
                return false;
            }
        }
        return true;
    }

    /** A block with a top to stand a figure on: anything there but air, a carpet, glass panes, fences and the like. */
    private static boolean solid(String block) {
        return block != null && !WalkGrid.free(block) && !WalkGrid.carpet(block) && !ClubhousePlanner.noFooting(block);
    }

    /** The Elf's places this room has, in the list's order. */
    static List<Place> elfSpots(Map<Long, String> blocks, Box box) {
        List<Place> out = new ArrayList<>();
        for (Place p : elves(box)) {
            if (usable(blocks, box, p, ELF_HEIGHT)) {
                out.add(p);
            }
        }
        return out;
    }

    /** Where the Elf hides in this room on local epoch day {@code day} (moved on {@code nudge} places), or {@code null}. */
    static Place elfSpot(Map<Long, String> blocks, Box box, long day, int nudge) {
        List<Place> spots = elfSpots(blocks, box);
        int i = ChristmasFun.elfIndex(day, spots.size());
        return i < 0 ? null : spots.get(Math.floorMod(i + nudge, spots.size()));
    }

    /**
     * Where each reindeer stands in this room: its own place, or its spare one in the main room. A room the planner made
     * always has one of the two. A room the owner saved may not (something stands where the reindeer would): a reindeer
     * left with neither takes the first spare place the room has that no other reindeer uses, so the hunt can still be
     * finished; {@code null} only when no spare is left at all.
     */
    static List<Place> deerPlaces(Map<Long, String> blocks, Box box) {
        List<Place> out = new ArrayList<>();
        for (int n = 0; n < ChristmasFun.REINDEER; n++) {
            Place p = deerOwn(box).get(n);
            if (!usable(blocks, box, p, DEER_HEIGHT)) {
                p = deerSpare(box).get(n);
                if (!usable(blocks, box, p, DEER_HEIGHT)) {
                    p = null;
                }
            }
            out.add(p);
        }
        for (int n = 0; n < out.size(); n++) {
            if (out.get(n) != null) {
                continue;
            }
            for (Place spare : deerSpare(box)) {
                if (!out.contains(spare) && usable(blocks, box, spare, DEER_HEIGHT)) {
                    out.set(n, spare);
                    break;
                }
            }
        }
        return out;
    }

    /** Santa's plate's place in this room, or {@code null} where the little table isn't. */
    static Place plate(Map<Long, String> blocks, Box box) {
        return usable(blocks, box, plateAt(box), 0.6) ? plateAt(box) : null;
    }

    // ---- the reindeer ---------------------------------------------------------------------------------------------

    /** Each reindeer's coat and collar (Rudolph's collar is gold), and how big it is against the others. */
    static final String[] COATS = {"BROWN_TERRACOTTA", "BROWN_WOOL", "SPRUCE_PLANKS", "BROWN_CONCRETE",
            "OAK_PLANKS", "BROWN_MUSHROOM_BLOCK", "TERRACOTTA", "JUNGLE_PLANKS"};
    static final String[] COLLARS = {"GOLD_BLOCK", "LIME_WOOL", "LIGHT_BLUE_WOOL", "YELLOW_WOOL", "MAGENTA_WOOL",
            "ORANGE_WOOL", "WHITE_WOOL", "PURPLE_WOOL"};
    static final double[] SIZES = {1.1, 1.0, 0.92, 1.05, 0.95, 1.0, 0.9, 1.05};
    /**
     * The two that stand in the shade (0.68.1) shine as if by day: Rudolph, behind the tree, and Vixen, on the ball
     * pit's wall in the dark Arcade Room (whose coat is a light one for the same reason).
     */
    static final Set<Integer> BRIGHT = Set.of(ChristmasFun.RUDOLPH, 4);
    /** A reindeer's tap target, and how far under a figure's feet its tap target (a reindeer's, the plate's) starts. */
    static final float DEER_TAP_W = 0.9f;
    static final float DEER_TAP_H = 1.1f;
    static final double TAP_DOWN = 0.02;

    /** The reindeer the room of {@code blocks} has, each at its place: body, legs, neck, head, nose, antlers, tail, collar. */
    static List<ClubhousePlanner.Prop> deer(Map<Long, String> blocks, Box box) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        List<Place> places = deerPlaces(blocks, box);
        for (int n = 0; n < places.size(); n++) {
            if (places.get(n) != null) {
                deer(out, box, n, places.get(n));
            }
        }
        return out;
    }

    private static void deer(List<ClubhousePlanner.Prop> out, Box box, int n, Place at) {
        double s = SIZES[n];
        String k = DEER + n + ".";
        String coat = COATS[n];
        String dark = "DARK_OAK_WOOD";
        boolean lit = BRIGHT.contains(n);
        part(out, box, at, k + "body", coat, 0, 0.26, 0, 0.26, 0.24, 0.5, s, lit);
        part(out, box, at, k + "leg.0", dark, 0.085, 0, 0.19, 0.07, 0.27, 0.07, s, lit);
        part(out, box, at, k + "leg.1", dark, -0.085, 0, 0.19, 0.07, 0.27, 0.07, s, lit);
        part(out, box, at, k + "leg.2", dark, 0.085, 0, -0.19, 0.07, 0.27, 0.07, s, lit);
        part(out, box, at, k + "leg.3", dark, -0.085, 0, -0.19, 0.07, 0.27, 0.07, s, lit);
        part(out, box, at, k + "neck", coat, 0, 0.44, 0.21, 0.14, 0.26, 0.14, s, lit);
        part(out, box, at, k + "collar", COLLARS[n], 0, 0.5, 0.21, 0.17, 0.06, 0.17, s, lit);
        part(out, box, at, k + "head", coat, 0, 0.64, 0.3, 0.2, 0.18, 0.26, s, lit);
        part(out, box, at, k + "eye.0", "BLACK_CONCRETE", 0.065, 0.755, 0.43, 0.035, 0.04, 0.02, s, false);
        part(out, box, at, k + "eye.1", "BLACK_CONCRETE", -0.065, 0.755, 0.43, 0.035, 0.04, 0.02, s, false);
        boolean rudolph = n == ChristmasFun.RUDOLPH; // his nose is a good deal bigger than the others', red and glowing
        part(out, box, at, k + "nose", rudolph ? "RED_CONCRETE" : "BLACK_CONCRETE", 0, rudolph ? 0.635 : 0.67,
                rudolph ? 0.465 : 0.445, rudolph ? 0.12 : 0.07, rudolph ? 0.12 : 0.07, rudolph ? 0.1 : 0.05, s, rudolph);
        part(out, box, at, k + "antler.0", dark, 0.07, 0.82, 0.26, 0.04, 0.2, 0.04, s, lit);
        part(out, box, at, k + "antler.1", dark, -0.07, 0.82, 0.26, 0.04, 0.2, 0.04, s, lit);
        part(out, box, at, k + "tine.0", dark, 0.12, 0.94, 0.26, 0.1, 0.04, 0.04, s, lit);
        part(out, box, at, k + "tine.1", dark, -0.12, 0.94, 0.26, 0.1, 0.04, 0.04, s, lit);
        part(out, box, at, k + "tail", "WHITE_WOOL", 0, 0.42, -0.27, 0.08, 0.08, 0.06, s, lit);
        out.add(new ClubhousePlanner.Prop(k + "tap", "INTERACTION", false, box.minX() + at.x(),
                box.minY() + at.y() - TAP_DOWN, box.minZ() + at.z(), 0f, DEER_TAP_W, DEER_TAP_H, DEER_TAP_W, "tap"));
    }

    /**
     * One block of a figure at {@code at}: {@code side} to its left, {@code up} over its feet and {@code ahead} the way
     * it faces (each scaled by {@code s}), {@code w} x {@code h} x {@code l} big, turned the figure's way.
     */
    private static void part(List<ClubhousePlanner.Prop> out, Box box, Place at, String key, String what, double side,
                             double up, double ahead, double w, double h, double l, double s, boolean lit) {
        double yaw = Math.toRadians(at.yaw());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double x = box.minX() + at.x() + s * (ahead * fx + side * fz);
        double z = box.minZ() + at.z() + s * (ahead * fz - side * fx);
        out.add(ChristmasDecor.turn(key, what, x, box.minY() + at.y() + s * up, z, at.yaw(), (float) (w * s),
                (float) (h * s), (float) (l * s), lit));
    }

    /** Which reindeer a prop key is part of ({@code xmas.deer.<n>.tap}), or {@code -1}. */
    static int deerOf(String key) {
        if (key == null || !key.startsWith(DEER)) {
            return -1;
        }
        String rest = key.substring(DEER.length());
        int dot = rest.indexOf('.');
        try {
            int n = Integer.parseInt(dot < 0 ? rest : rest.substring(0, dot));
            return n >= 0 && n < ChristmasFun.REINDEER ? n : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---- Santa's plate ----------------------------------------------------------------------------------------------

    /** The plate's tap target, and how far from its middle the treats lie. */
    static final float PLATE_TAP_W = 0.95f;
    static final float PLATE_TAP_H = 0.7f;
    static final double TREAT_R = 0.15;
    /** The most treats shown on the plate (everyone's is kept; the plate is only so big). */
    static final int MAX_TREATS = 8;

    /**
     * Santa's plate in the room of {@code blocks}: the plate and a glass of milk; each treat left ({@code treats}: who,
     * and its code, in a fixed order) lying on it; on Christmas morning ({@code morning}), when anything was left, crumbs
     * and the glass empty. Nothing in a room without the little table.
     */
    static List<ClubhousePlanner.Prop> plate(Map<Long, String> blocks, Box box, boolean morning,
                                             Map<UUID, Long> treats) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        Place at = plate(blocks, box);
        if (at == null) {
            return out;
        }
        double x = box.minX() + at.x();
        double y = box.minY() + at.y();
        double z = box.minZ() + at.z();
        out.add(ChristmasDecor.turn(PLATE + "dish.0", "SMOOTH_QUARTZ", x, y, z, 0f, 0.5f, 0.03f, 0.5f, false));
        out.add(ChristmasDecor.turn(PLATE + "dish.1", "SMOOTH_QUARTZ", x, y, z, 45f, 0.5f, 0.03f, 0.5f, false));
        boolean eaten = morning && !treats.isEmpty();
        out.add(ChristmasDecor.turn(PLATE + "glass", "GLASS", x, y, z + GLASS_Z, 0f, 0.15f, 0.22f, 0.15f, false));
        if (!eaten) {
            out.add(ChristmasDecor.turn(PLATE + "milk", "WHITE_CONCRETE", x, y + 0.01, z + GLASS_Z, 0f, 0.11f, 0.17f,
                    0.11f, false));
        } else {
            for (int k = 0; k < 6; k++) {
                double a = 2 * Math.PI * k / 6 + 0.5;
                double r = 0.06 + 0.035 * (k % 3);
                out.add(ChristmasDecor.turn(PLATE + "crumb." + k, k % 2 == 0 ? "BROWN_TERRACOTTA" : "STRIPPED_OAK_WOOD",
                        x + r * Math.sin(a), y + 0.03, z + r * Math.cos(a), 30f * k, 0.035f, 0.02f, 0.035f, false));
            }
        }
        if (!morning) {
            int n = Math.min(MAX_TREATS, treats.size());
            int i = 0;
            for (Map.Entry<UUID, Long> t : treats.entrySet()) {
                if (i >= n) {
                    break;
                }
                double[] p = treatAt(i, n);
                out.add(ClubhousePlanner.Prop.item(TREAT + t.getKey(), ChristmasFun.treatLook(t.getValue()),
                        x + p[0], y + 0.05 + 0.004 * i, z + p[1], 40f * i, 0.3f, "flat"));
                i++;
            }
        }
        out.add(new ClubhousePlanner.Prop(PLATE + "tap", "INTERACTION", false, x, y - TAP_DOWN, z + GLASS_Z / 2, 0f,
                PLATE_TAP_W, PLATE_TAP_H, PLATE_TAP_W, "tap"));
        return out;
    }

    /** Where treat {@code i} of {@code n} lies from the plate's middle (x, z): one in the middle, more in a ring. */
    static double[] treatAt(int i, int n) {
        if (n <= 1) {
            return new double[]{0, 0};
        }
        double a = 2 * Math.PI * i / n;
        return new double[]{TREAT_R * Math.sin(a), TREAT_R * Math.cos(a)};
    }

    /** Where a player's own treat lies in the room (its sparkle only they see), or {@code null}. */
    static double[] treatTop(Map<Long, String> blocks, Box box, Map<UUID, Long> treats, UUID id) {
        Place at = plate(blocks, box);
        if (at == null) {
            return null;
        }
        int n = Math.min(MAX_TREATS, treats.size());
        int i = 0;
        for (UUID who : treats.keySet()) {
            if (who.equals(id)) {
                double[] p = i < n ? treatAt(i, n) : new double[]{0, 0};
                return new double[]{box.minX() + at.x() + p[0], box.minY() + at.y() + 0.3, box.minZ() + at.z() + p[1]};
            }
            i++;
        }
        return null;
    }

    /** Whether a prop key is the plate's tap target (or any part of the plate). */
    static boolean isPlate(String key) {
        return key != null && key.startsWith(PLATE);
    }
}
