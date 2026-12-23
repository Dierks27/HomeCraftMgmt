package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Plan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The castle as the game reads it: the plan its box is built and checked to, and the name of every place in it that
 * somebody arrives at, taps, sits on, dances on, walks along or looks in. All of it is made by {@link CastlePlanner}
 * together with the blocks, in world coordinates, so a place and its blocks can never drift apart.
 *
 * <p>The activities read their places from here (the table and stools, the dance tiles, the thirty peek
 * places, the flower beds, the gifts' places, the hostess's ways); nothing about them is worked out twice.
 */
public final class CastleSite {

    /** A block. */
    public record Cell(int x, int y, int z) {
    }

    /** A place to put someone: their feet, and which way they face (yaw 180 is north). */
    public record Spot(double x, double y, double z, float yaw, float pitch) {

        /** So far from here, facing the same way. */
        public Spot plus(double dx, double dy, double dz) {
            return new Spot(x + dx, y + dy, z + dz, yaw, pitch);
        }

        /** Here, facing {@code yaw}, looking straight ahead. */
        public Spot turned(double yaw) {
            return new Spot(x, y, z, (float) yaw, 0);
        }

        /** Here, turned to {@code other} (as it was, when that is right here). */
        public Spot facing(Spot other) {
            double dx = other.x() - x;
            double dz = other.z() - z;
            return dx * dx + dz * dz < 1e-6 ? this : turned(Math.toDegrees(Math.atan2(-dx, dz)));
        }

        /** {@code ahead} blocks the way it faces, and {@code side} to its left. */
        public Spot ahead(double ahead, double side) {
            double a = Math.toRadians(yaw);
            return plus(-Math.sin(a) * ahead + Math.cos(a) * side, 0, Math.cos(a) * ahead + Math.sin(a) * side);
        }

        /** How far {@code other} is over the floor, up and down left out. */
        public double from(Spot other) {
            return Math.hypot(other.x() - x, other.z() - z);
        }
    }

    /** What a peek place looks like: six of each in the castle, and none of these blocks stands anywhere else. */
    public enum Peek {
        BUSH("flowering_azalea"), CASE("bookshelf"), VASE("decorated_pot"), HAT_BOX("pink_shulker_box"), CHEST("chest");

        private final String block;

        Peek(String block) {
            this.block = block;
        }

        /** The block's id, without {@code minecraft:}. */
        public String block() {
            return block;
        }
    }

    /** The castle's parts, for a clue that must be in two of them and for light indoors and out. */
    public enum Area {
        GARDEN, HALL, TEA_ROOM, BALLROOM, GALLERY, STAIR, TOWER_ROOM
    }

    /** One of the thirty places to look in. */
    public record PeekPlace(Peek kind, Area area, Cell at) {
    }

    /** Somewhere to sit: a slab with a cushion on it, and the way whoever sits there looks. */
    public record Seat(Cell at, float yaw) {
    }

    /** What a tap on a cell means: the keys {@link #tap} answers with, before their number. */
    public static final String HOME = "home";
    public static final String BED = "bed";
    public static final String BELL = "bell";
    public static final String PEDESTAL = "pedestal";
    public static final String TABLE = "table";
    public static final String FOOD = "food:";
    /** A stool at the tea table, numbered as {@link #stools}. */
    public static final String SEAT = "seat:";
    /** Any other seat, numbered as {@link #benches}. */
    public static final String BENCH = "bench:";
    public static final String PEEK = "peek:";
    /** A flower bed, numbered as {@link #flowers}. */
    public static final String FLOWER = "flower:";
    /** The moss, the stones and the corner bushes round the flower beds: a tap there is meant for the bed beside it. */
    public static final String GARDEN = "garden";

    /** The named places, in one bag for the planner to fill. */
    static final class Places {
        final List<Spot> arrivals = new ArrayList<>();
        final Map<Cell, String> taps = new LinkedHashMap<>();
        final List<PeekPlace> peeks = new ArrayList<>();
        final List<Seat> stools = new ArrayList<>();
        final List<Seat> benches = new ArrayList<>();
        final List<Cell> foods = new ArrayList<>();
        final List<Cell> tiles = new ArrayList<>();
        final List<Cell> frogs = new ArrayList<>();
        final List<Cell> flowers = new ArrayList<>();
        final List<Cell> gifts = new ArrayList<>();
        final List<Spot> bushes = new ArrayList<>();
        final List<Spot> friends = new ArrayList<>();
        final List<Spot> roses = new ArrayList<>();
        final List<List<Spot>> ways = new ArrayList<>();
        final List<Spot> tips = new ArrayList<>();
        final Map<String, Spot> spots = new LinkedHashMap<>();
        final Map<String, Cell> cells = new LinkedHashMap<>();
    }

    private final Plan plan;
    private final Box box;
    private final Places places;
    private final CastleWalk walk;

    CastleSite(Plan plan, Places places, CastleWalk walk) {
        this.plan = plan;
        this.box = plan.half();
        this.places = places;
        this.walk = walk;
    }

    public Plan plan() {
        return plan;
    }

    public Box box() {
        return box;
    }

    /** Where visitors arrive: on the plaza, looking up at the castle. */
    public Spot arrival(int n) {
        return places.arrivals.get(Math.floorMod(n, places.arrivals.size()));
    }

    public List<Spot> arrivals() {
        return List.copyOf(places.arrivals);
    }

    /** What a tap on the block at (x, y, z) means, or {@code null}: no two meanings share a block. */
    public String tap(int x, int y, int z) {
        return places.taps.get(new Cell(x, y, z));
    }

    /** Every block a tap on means something. */
    public Map<Cell, String> taps() {
        return Map.copyOf(places.taps);
    }

    public List<PeekPlace> peeks() {
        return List.copyOf(places.peeks);
    }

    public List<Seat> stools() {
        return List.copyOf(places.stools);
    }

    /** Every other seat: the hall's and the garden's benches, the ballroom's chairs, the window seats. */
    public List<Seat> benches() {
        return List.copyOf(places.benches);
    }

    /** The unseen cells over the sideboard, one for each food, in order. */
    public List<Cell> foods() {
        return List.copyOf(places.foods);
    }

    /** The nine dance tiles' north-west corners (each is 3 x 3), row by row from the north-west. */
    public List<Cell> tiles() {
        return List.copyOf(places.tiles);
    }

    /** Where the three frogs sit on the stage. */
    public List<Cell> frogs() {
        return List.copyOf(places.frogs);
    }

    /** The thirty flower beds, row by row. */
    public List<Cell> flowers() {
        return List.copyOf(places.flowers);
    }

    /** Where the five gifts stand in the tower room. */
    public List<Cell> gifts() {
        return List.copyOf(places.gifts);
    }

    /** Where the golden bushes stand, along the path from the bridge to the plaza, in the order they come. */
    public List<Spot> bushes() {
        return List.copyOf(places.bushes);
    }

    /** Where the animals watch the fireworks from: in a half round before the balcony, each on a cloud of its own. */
    public List<Spot> friends() {
        return List.copyOf(places.friends);
    }

    /** Where the three rose lamps hang before the round window. */
    public List<Spot> roses() {
        return List.copyOf(places.roses);
    }

    /** The hostess's ways: straight lines on level floor, each from its first corner to its last. */
    public List<List<Spot>> ways() {
        return List.copyOf(places.ways);
    }

    /** The towers' tips, where the flags fly. */
    public List<Spot> tips() {
        return List.copyOf(places.tips);
    }

    /** A named spot ({@code mirror}, {@code unicorn}, {@code table}, {@code balcony}, a room's middle), or {@code null}. */
    public Spot spot(String name) {
        return places.spots.get(name);
    }

    public Set<String> spotNames() {
        return Set.copyOf(places.spots.keySet());
    }

    /** A named block ({@code pedestal}, {@code bell}, {@code gift_box}), or {@code null}. */
    public Cell cell(String name) {
        return places.cells.get(name);
    }

    // ---- where one can be ------------------------------------------------------------------------------------------

    /** Everywhere a visitor can walk to from where they arrive (feet, in offsets from the box). */
    Set<CastleWalk.Stand> reach() {
        return walk.reach();
    }

    /** How high the floors are that can be walked to at this block's column, in the world. */
    List<Double> floors(Cell at) {
        List<Double> out = new ArrayList<>();
        for (double y : walk.floors(at.x() - box.minX(), at.z() - box.minZ())) {
            if (walk.reach().contains(new CastleWalk.Stand(at.x() - box.minX(), at.z() - box.minZ(), y))) {
                out.add(box.minY() + y);
            }
        }
        return out;
    }

    CastleWalk walk() {
        return walk;
    }

    /** How far over a floor she can get to, and how far beside it, a place still counts as one she got to by herself. */
    private static final double OVER = 2.1;
    private static final double BESIDE = 1.3;

    /**
     * Whether feet at (x, y, z) are somewhere a visitor may stand: near a floor that can be walked or hopped to. Near, not
     * only on it: what stands on a floor (a lamp's foot, a window's sill, the rail round the stair) can be climbed or
     * stood beside, and the planner's walk knows a cell with a post in it only by the post's top. The tower room is hers
     * from wall to wall, the rail and the roses over the stair too. False on a roof or a ledge that nobody can get to by
     * themselves: none is this near a floor.
     */
    public boolean mayStand(double x, double y, double z) {
        double feet = y - box.minY();
        if (CastlePlanner.inTowerRoom((int) Math.floor(x) - box.minX(), feet, (int) Math.floor(z) - box.minZ())) {
            return true;
        }
        for (int cx = (int) Math.floor(x - BESIDE) - box.minX(); cx <= (int) Math.floor(x + BESIDE) - box.minX(); cx++) {
            for (int cz = (int) Math.floor(z - BESIDE) - box.minZ(); cz <= (int) Math.floor(z + BESIDE) - box.minZ(); cz++) {
                for (double f : walk.hopped(cx, cz)) {
                    if (feet >= f - 0.75 && feet <= f + OVER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Which part of the castle feet at (x, y, z) are in (anywhere outdoors is the garden). */
    public Area area(double x, double y, double z) {
        return CastlePlanner.area(x - box.minX(), y - box.minY(), z - box.minZ());
    }

    /** The plan's blocks by place (world coordinates), for the tests and the drawings. */
    Map<Cell, String> blocks() {
        Map<Cell, String> out = new HashMap<>();
        for (var op : plan.ops()) {
            out.put(new Cell(op.x(), op.y(), op.z()), plan.blockOf(op));
        }
        return out;
    }
}
