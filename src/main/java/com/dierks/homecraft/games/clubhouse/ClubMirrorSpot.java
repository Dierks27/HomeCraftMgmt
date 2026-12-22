package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the Wardrobe's mirror stands in the generated Clubhouse ({@code dressup.ClubMirror} puts it there, as display
 * entities: nothing here is a block, so the plan and its pinned hash are untouched).
 *
 * <p><b>The spot</b> is worked out from the plan's own numbers and then checked against the room as it is built. First
 * choice: the Foyer's south wall, the two blocks just west of the flower tub that stands beside the archway to the
 * Arcade Room ({@link ClubhousePlanner#ARCH_ARCADE_X0}), where everyone walking to the side rooms passes it. Then its
 * twin east of the other archway's tub ({@link ClubhousePlanner#ARCH_TROPHY_X0}), the wall between the two archways
 * (where the Christmas wreath hangs in December, which is why it is not the first choice), and the two south corners.
 * If anything is in the way (a later plan, or something the owner built and saved) the next one is tried. A spot is
 * taken only when it is clear ({@link #blocked}): two blocks of wall behind it three high, air in front of them two
 * deep, a floor under it, and no arrival spot, seat or decoration in it. With no clear spot there is no mirror, and one
 * line in the log says why.
 * Pure but for {@link #place}.
 */
public final class ClubMirrorSpot {

    /** The mirror is this wide along its wall and this high (blocks); it stands in the one row of air at the wall. */
    public static final int WIDE = 2;
    public static final int HIGH = 3;
    /** How near an arrival spot or a seat may be to its middle (blocks, on the floor). */
    static final double KEEP_CLEAR = 1.2;

    private ClubMirrorSpot() {
    }

    /**
     * A place for the mirror.
     *
     * @param x    the middle of the wall's face (world coordinates)
     * @param y    the floor's top
     * @param z    the middle of the wall's face
     * @param outX the way into the room from the wall: one of (0, -1), (1, 0), (-1, 0), (0, 1)
     * @param outZ see {@code outX}
     */
    public record Spot(double x, double y, double z, int outX, int outZ) {

        /** The Minecraft yaw of something at the wall looking into the room. */
        public float yaw() {
            return outZ < 0 ? 180f : outZ > 0 ? 0f : outX > 0 ? -90f : 90f;
        }
    }

    /** The mirror's place in a running Clubhouse. */
    public record Place(String world, Spot spot) {
    }

    /**
     * The spots tried, in order: on the Foyer's south wall beside each archway's flower tub (the tub stands two blocks
     * out from its archway, the mirror in the two blocks beyond it), between the archways, then the two south corners.
     */
    static List<Spot> candidates(Box box) {
        double floor = box.minY() + 1.0;
        double south = box.minZ() + ClubhousePlanner.MAIN_Z - 1; // the south wall's inner face
        double west = box.minX() + ClubhousePlanner.ARCH_ARCADE_X0 - 3.0;
        double east = box.minX() + ClubhousePlanner.ARCH_TROPHY_X0 + ClubhousePlanner.ARCH_W + 3.0;
        double mid = box.minX() + (ClubhousePlanner.ARCH_ARCADE_X0 + ClubhousePlanner.ARCH_W
                + ClubhousePlanner.ARCH_TROPHY_X0) / 2.0;
        return List.of(new Spot(west, floor, south, 0, -1),
                new Spot(east, floor, south, 0, -1),
                new Spot(mid, floor, south, 0, -1),
                new Spot(box.minX() + 1.0, floor, south - 1.0, 1, 0),
                new Spot(box.minX() + 31.0, floor, south - 1.0, -1, 0));
    }

    /** The blocks of a plan by place, air left out. */
    static Map<Long, String> blocks(Plan plan) {
        Map<Long, String> out = new HashMap<>();
        for (BlockOp op : plan.ops()) {
            String b = plan.blockOf(op);
            if (!ClubhousePlanner.AIR.equals(b)) {
                out.put(key(op.x(), op.y(), op.z()), b);
            }
        }
        return out;
    }

    /** A block's place as one number (the key of {@link #blocks}). */
    static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | ((long) y & 0xFFF);
    }

    /** Whether a block is a wall to stand a mirror against: a whole block, not a window. */
    static boolean wall(String block) {
        return block != null && !block.contains("pane") && !block.contains("glass") && !block.contains("carpet")
                && !block.contains("slab") && !block.contains("stairs") && !block.contains("fence")
                && !block.contains("lantern") && !block.contains("trapdoor") && !block.contains("sign")
                && !block.contains("banner") && !block.contains("candle") && !block.contains("door");
    }

    /**
     * Why the mirror can't stand at {@code s} in this room, or {@code null} when the spot is clear.
     *
     * @param blocks the room's blocks ({@link #blocks})
     * @param spawns the arrival spots
     * @param seats  every seat's middle
     * @param props  the room's decoration
     */
    static String blocked(Spot s, Map<Long, String> blocks, List<ClubhouseSite.Spot> spawns,
                          List<ClubhousePlanner.Seat> seats, List<ClubhousePlanner.Prop> props) {
        int y0 = (int) Math.floor(s.y());
        boolean acrossX = s.outX() == 0; // the wall runs along x
        for (int i = -1; i <= 0; i++) { // the two blocks either side of the middle
            int wx;
            int wz;
            if (acrossX) {
                wx = (int) Math.floor(s.x()) + i;
                wz = s.outZ() < 0 ? (int) Math.floor(s.z()) : (int) Math.floor(s.z()) - 1;
            } else {
                wz = (int) Math.floor(s.z()) + i;
                wx = s.outX() < 0 ? (int) Math.floor(s.x()) : (int) Math.floor(s.x()) - 1;
            }
            for (int h = 0; h < HIGH; h++) {
                if (!wall(blocks.get(key(wx, y0 + h, wz)))) {
                    return "no wall behind it at " + wx + "," + (y0 + h) + "," + wz;
                }
                for (int d = 1; d <= 2; d++) { // the cell at the wall (three high), and the one to stand in (two)
                    int cx = wx + d * s.outX();
                    int cz = wz + d * s.outZ();
                    String there = blocks.get(key(cx, y0 + h, cz));
                    boolean rug = h == 0 && there != null && there.contains("carpet");
                    if ((d == 1 || h < 2) && there != null && !rug) {
                        return "a block in it at " + cx + "," + (y0 + h) + "," + cz + " (" + there + ")";
                    }
                }
            }
            for (int d = 1; d <= 2; d++) {
                if (!blocks.containsKey(key(wx + d * s.outX(), y0 - 1, wz + d * s.outZ()))) {
                    return "no floor under it at " + (wx + d * s.outX()) + "," + (y0 - 1) + "," + (wz + d * s.outZ());
                }
            }
        }
        // the middle of its footprint, half a block out from the wall
        double mx = s.x() + 0.5 * s.outX();
        double mz = s.z() + 0.5 * s.outZ();
        if (spawns != null) {
            for (ClubhouseSite.Spot sp : spawns) {
                if (Math.hypot(sp.x() - mx, sp.z() - mz) < KEEP_CLEAR && Math.abs(sp.y() - s.y()) < 2) {
                    return "an arrival spot at " + sp.x() + "," + sp.z();
                }
            }
        }
        if (seats != null) {
            for (ClubhousePlanner.Seat seat : seats) {
                if (Math.hypot(seat.x() - mx, seat.z() - mz) < KEEP_CLEAR && Math.abs(seat.y() - s.y()) < 2) {
                    return "a seat at " + seat.x() + "," + seat.z();
                }
            }
        }
        if (props != null) {
            for (ClubhousePlanner.Prop p : props) {
                boolean inAlong = Math.abs(acrossX ? p.x() - s.x() : p.z() - s.z()) < WIDE / 2.0 + 0.3;
                double out = (p.x() - s.x()) * s.outX() + (p.z() - s.z()) * s.outZ();
                if (inAlong && out > -0.1 && out < 1.3 && p.y() >= s.y() - 0.1 && p.y() < s.y() + HIGH) {
                    return "decoration in it (" + p.key() + ")";
                }
            }
        }
        return null;
    }

    /** The first clear spot in {@code site} with {@code rooms} built, or {@code null}; {@code why} gets each refusal. */
    static Spot pick(ClubhouseSite site, ClubhousePlanner.Rooms rooms, List<String> why) {
        if (site == null) {
            return null;
        }
        Box box = site.box();
        Map<Long, String> blocks = blocks(site.plan());
        List<ClubhousePlanner.Seat> seats = new ArrayList<>();
        List<ClubhousePlanner.Prop> props = new ArrayList<>();
        try {
            seats.addAll(ClubhousePlanner.seats(box));
            props.addAll(ClubhousePlanner.decor(box, rooms == null ? ClubhousePlanner.Rooms.NONE : rooms));
        } catch (RuntimeException e) {
            // a box the planner doesn't lay out: the blocks and the arrival spots decide
        }
        for (Spot s : candidates(box)) {
            String no = blocked(s, blocks, site.spawns(), seats, props);
            if (no == null) {
                return s;
            }
            if (why != null) {
                why.add(no);
            }
        }
        return null;
    }

    private static Plan pickedFor;
    private static Spot picked;

    /**
     * Where the mirror stands in the running Clubhouse: {@code null} when the Clubhouse isn't open, was built by hand
     * (no plan to work a spot out from), or has no clear spot ({@code why} then says what is in the way).
     */
    public static Place place(GamesService games, List<String> why) {
        Clubhouse club = Clubhouse.running(games);
        ClubhouseRoom room = club == null ? null : club.liveRoom();
        if (room == null || !room.open() || room.hand() || room.site() == null) {
            return null;
        }
        ClubhouseSite site = room.site();
        if (site.plan() != pickedFor) { // the same room: the same answer, not worked out again every second
            picked = pick(site, room.builtRooms(), why);
            pickedFor = site.plan();
        }
        return picked == null ? null : new Place(room.world(), picked);
    }

    /** Whether {@code gameId} is the Clubhouse's. */
    public static boolean isClubhouse(String gameId) {
        return Clubhouse.SPEC.id().equals(gameId);
    }
}
