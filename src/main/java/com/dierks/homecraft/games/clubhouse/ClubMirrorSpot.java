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
 * <p><b>The spot</b> is worked out from the plan's own numbers and then checked against the room as it is built. The
 * choices, in order: the Foyer's south wall, the two blocks just west of the flower tub that stands beside the archway
 * to the Arcade Room ({@link ClubhousePlanner#ARCH_ARCADE_X0}), where everyone walking to the side rooms passes it; its
 * twin east of the other archway's tub ({@link ClubhousePlanner#ARCH_TROPHY_X0}); two blocks further east along that
 * wall; the wall between the two archways (where the Christmas wreath hangs in December, which is why it comes late);
 * and the two south corners. If anything is in the way (a later plan, or something the owner built and saved) the next
 * one is tried. A spot is taken only when it is clear: two blocks of wall behind it three high, air in front of them
 * two deep, a floor under it, no arrival spot, seat or decoration in it ({@link #blocked}), and its tap box well clear
 * of every other little thing in the room that answers a tap ({@link #crowded}). With no clear spot there is no
 * mirror, and one line in the log says why.
 *
 * <p><b>The mirror yields.</b> Its tap box is the biggest in the room (it covers the whole frame), and a client gives a
 * click to the first box its ray meets, so a small figure standing inside it could never be tapped. December's Elf and
 * a reindeer each have a hiding place "in the corner by the planter", which is exactly the first and the second choice
 * ({@link #FIGURES}); so with those kept clear the mirror stands at the third, all year, and never moves when December
 * comes.
 * Pure but for {@link #place}.
 */
public final class ClubMirrorSpot {

    /** The mirror is this wide along its wall and this high (blocks); it stands in the one row of air at the wall. */
    public static final int WIDE = 2;
    public static final int HIGH = 3;
    /** How near an arrival spot or a seat may be to its middle (blocks, on the floor). */
    static final double KEEP_CLEAR = 1.2;
    /**
     * The mirror's tap box, which {@code dressup.ClubMirror} makes from these: its middle this far out from the wall,
     * this wide (along the wall and out from it: an interaction's box is square) and this high from the floor.
     */
    public static final double TAP_OUT = 0.6;
    public static final double TAP_W = 1.8;
    public static final double TAP_H = 2.7;
    /** The clear gap (blocks) the mirror's tap box keeps from every other tap box on its floor. */
    public static final double TAP_CLEAR = 0.4;

    /**
     * Something else in the main room that answers a tap with a box of its own.
     *
     * @param name what the log calls it
     * @param x    its middle, blocks from the box's west side
     * @param z    its middle, blocks from the box's north side
     * @param wide its box's width
     */
    public record Other(String name, double x, double z, double wide) {
    }

    /**
     * The little figures of December that stand on the main room's floor near its south wall, where the mirror's
     * choices are: the Elf's hiding places and the reindeer's (the Christmas little events; the numbers are theirs,
     * {@code ChristmasFunDecor.ELF_SPOTS}, {@code DEER_PLACES} and {@code DEER_SPARE}, 0.8 and 0.9 wide). They are
     * kept here as numbers so the mirror keeps clear of them whether or not that release is in the build, and all
     * year, so it does not move in December. Where that class exists, its own lists belong here instead.
     */
    static final List<Other> FIGURES = List.of(
            new Other("the Elf's place in the corner by the planter", 8.5, 30.5, 0.8),
            new Other("the Elf's place beside the fireplace", 1.6, 29.6, 0.8),
            new Other("the Elf's place on the little round table", 27.5, 28.5, 0.8),
            new Other("a reindeer's place in the corner by the planter", 23.5, 30.5, 0.9));

    /** The same in the tall house (plan 20): what stands near its south wall. */
    static final List<Other> TALL_FIGURES = List.of(
            new Other("the Elf's place in the corner behind the putting green", 1.5, 29.5, 0.8),
            new Other("a reindeer's place in the Rose Corner", 24.5, 26.2, 0.9),
            new Other("the Elf's place in the Rose Corner", 24.1, 28.9, 0.8));

    static List<Other> figures(Box box) {
        return ClubhousePlanner.high(box) ? TALL_FIGURES : FIGURES;
    }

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
     * The spots tried, in order (a tall box: the Rose Corner's own wall first): on the Foyer's south wall beside each archway's flower tub (the tub stands two blocks
     * out from its archway, the mirror in the two blocks beyond it), two blocks further along the wall from the east
     * tub (clear of the corner by that planter), between the archways, then the two south corners.
     */
    static List<Spot> candidates(Box box) {
        double floor = box.minY() + 1.0;
        double south = box.minZ() + ClubhousePlanner.MAIN_Z - 1; // the south wall's inner face
        int archWest = ClubhousePlanner.archX0(box, true);
        int archEast = ClubhousePlanner.archX0(box, false);
        int wide = ClubhousePlanner.archW(box);
        double west = box.minX() + archWest - 3.0;
        double east = box.minX() + archEast + wide + 3.0;
        double mid = box.minX() + (archWest + wide + archEast) / 2.0;
        if (ClubhousePlanner.high(box)) { // plan 20: the Rose Corner's wall, made for it; the far corners if ever not
            return List.of(GrandHall.mirrorWall(box), new Spot(box.minX() + 31.0, floor, south - 2.0, -1, 0),
                    new Spot(box.minX() + 1.0, floor, south - 2.0, 1, 0));
        }
        return List.of(new Spot(west, floor, south, 0, -1),
                new Spot(east, floor, south, 0, -1),
                new Spot(east + 2.0, floor, south, 0, -1),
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

    /** The middle of the mirror's tap box at {@code s}, on the floor: {@link #TAP_OUT} out from the wall. */
    public static double tapX(Spot s) {
        return s.x() + TAP_OUT * s.outX();
    }

    /** See {@link #tapX}. */
    public static double tapZ(Spot s) {
        return s.z() + TAP_OUT * s.outZ();
    }

    /**
     * Why the mirror's tap box at {@code s} is too near another tap target, or {@code null} when it keeps
     * {@link #TAP_CLEAR} from every one of {@code others} (their places counted from {@code box}'s corner). Both boxes
     * stand on the same floor, so only the gap along the floor counts.
     */
    static String crowded(Spot s, Box box, List<Other> others) {
        if (others == null || box == null) {
            return null;
        }
        for (Other o : others) {
            double reach = (TAP_W + o.wide()) / 2.0;
            double gx = Math.abs(tapX(s) - (box.minX() + o.x())) - reach;
            double gz = Math.abs(tapZ(s) - (box.minZ() + o.z())) - reach;
            if (Math.max(gx, gz) < TAP_CLEAR) {
                return "its tap box would cover " + o.name();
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
                no = crowded(s, box, figures(box));
            }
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
            List<String> refused = new ArrayList<>();
            picked = pick(site, room.builtRooms(), refused);
            pickedFor = site.plan();
            if (picked == null && why != null) {
                why.addAll(refused); // only when there is no mirror: a choice passed over for the next is no news
            }
        }
        return picked == null ? null : new Place(room.world(), picked);
    }

    /** Whether {@code gameId} is the Clubhouse's. */
    public static boolean isClubhouse(String gameId) {
        return Clubhouse.SPEC.id().equals(gameId);
    }
}
