package com.dierks.homecraft.games.gen.api;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The only blocks a generated course may be built of (GEN-SPEC §4.0), and the names the planners
 * share for them.
 *
 * <p>Why an allowlist: a course is rebuilt from its plan every day and verified block for block,
 * so every block must stay exactly where it was put. That rules out anything that falls (sand,
 * gravel, concrete powder), flows (water, lava), ticks or decays (crops, grass, plain ICE, which
 * melts), carries power (redstone), holds things (chests, hoppers) or is an entity. Soul SOIL, not
 * soul sand, whose top is 0.875 and would not match the golf model. The list is pinned by a test,
 * so adding a block is a decision, not an accident; air is never in a plan (empty space is air).
 *
 * <p><b>Course Variety (§1.1).</b> Smooth sandstone (the "sand" that never falls), its bottom slab,
 * moss, and oak, birch and cherry logs and leaves join the list. Leaves would decay and logs could
 * lie on their side, so for those the block's states matter too: {@link #stateProblems} wants every
 * leaf persistent, dry and at the exact {@code distance} vanilla gives it (so a neighbour update
 * never changes it and the daily verify pass never churns), every log upright and every slab a
 * bottom slab. The planners write them through {@link #log} and {@link #leaves}.
 *
 * <p><b>Mountain Run v2 (MOUNTAIN-V2-SPEC §8).</b> The snow block and stone (a mountain's tops and
 * faces), and spruce logs and leaves (the same state rules as every wood; {@link #TREE_WOODS}) join
 * the list. Snow is the full block only: never powder snow, which traps players, nor the thin snow
 * layer, which melts.
 *
 * <p>Plans carry blocks as block-data text ({@code minecraft:smooth_stone_slab[type=bottom]}), so
 * nothing here needs a server; the builder parses each entry once on the main thread.
 */
public final class Palette {

    // ---- the colour language (§7): the same everywhere ----------------------------------------

    /** Green: where a course starts. */
    public static final String START = "minecraft:lime_concrete";
    /** Light blue: a checkpoint ("you'll come back here"). */
    public static final String CHECKPOINT = "minecraft:light_blue_concrete";
    /** Gold: the finish (pads, the last ring). */
    public static final String FINISH = "minecraft:gold_block";
    /** Parkour path pads by tier. */
    public static final String PATH_EASY = "minecraft:white_concrete";
    public static final String PATH_MEDIUM = "minecraft:yellow_concrete";
    public static final String PATH_HARD = "minecraft:orange_concrete";
    /** Magenta arrows point the way ({@link #arrow}). */
    public static final String ARROW = "minecraft:magenta_glazed_terracotta";
    /** Signs: standing ({@link #sign}) or on a wall ({@link #wallSign}). */
    public static final String SIGN = "minecraft:oak_sign";
    public static final String WALL_SIGN = "minecraft:oak_wall_sign";

    // ---- Sky Rings --------------------------------------------------------------------------------

    /** The start tower's platform and diving board. */
    public static final String TOWER = "minecraft:white_concrete";
    /** The tower's pillar down to the half's floor ({@code [axis=y]}). */
    public static final String PILLAR = "minecraft:quartz_pillar";
    /** The rings, in rainbow order along the course, then round again; the last ring is {@link #FINISH}. */
    public static final List<String> RAINBOW = List.of("minecraft:red_concrete", "minecraft:orange_concrete",
            "minecraft:yellow_concrete", "minecraft:lime_concrete", "minecraft:light_blue_concrete",
            "minecraft:blue_concrete", "minecraft:purple_concrete", "minecraft:magenta_concrete");

    // ---- golf (§4.3: full blocks and bottom slabs only, so the model matches LiveBlocks) --------

    public static final String TURF_LIGHT = "minecraft:lime_concrete";
    public static final String TURF_DARK = "minecraft:green_concrete";
    public static final String GOLF_WALL = "minecraft:stripped_spruce_wood";
    /** In walls only, never in the floor. */
    public static final String BUMPER = "minecraft:slime_block";
    public static final String GOLF_ICE = "minecraft:packed_ice";
    public static final String BRAKE = "minecraft:soul_soil";
    public static final String RAMP = "minecraft:smooth_stone_slab[type=bottom]";
    /** The sunken cup's floor. */
    public static final String CUP = "minecraft:black_concrete";
    public static final String CUP_RING = "minecraft:white_concrete";
    public static final String TEE = "minecraft:white_concrete";
    /** Floats over the cup, above any ball or player. */
    public static final String FLAG = "minecraft:red_wool";

    // ---- the ice boat ---------------------------------------------------------------------------

    public static final String TRACK = "minecraft:packed_ice";
    public static final String TRACK_FAST = "minecraft:blue_ice";
    public static final String TRACK_WALL = "minecraft:stripped_spruce_wood";

    // ---- Course Variety (§1.1): sand, moss and trees ----------------------------------------------

    /**
     * The sand that never falls: a full block of smooth sandstone. A boat's sand (a drive floor,
     * slow), a golf flush bunker (SLOW to the ball on a generated lane of algo 3 or later).
     */
    public static final String SAND = "minecraft:smooth_sandstone";
    /** A golf sunken bunker: its top is half a block below the turf. Bottom slabs only. */
    public static final String SAND_SLAB = "minecraft:smooth_sandstone_slab[type=bottom]";
    /** Grass that never spreads or ticks: terraces, the summit cone, island tops, planters. */
    public static final String MOSS = "minecraft:moss_block";
    /**
     * The woods the Course Variety planners pick a tree from, in their order. Frozen at these three:
     * those planners pick {@code WOODS.get(r.nextInt(WOODS.size()))}, so another wood here would
     * change every layout they make for a seed (their golden hashes, every rederive). A wood a newer
     * planner adds goes in {@link #TREE_WOODS}.
     */
    public static final List<String> WOODS = List.of("oak", "birch", "cherry");
    /**
     * Every wood a plan may grow ({@link #log}, {@link #leaves}): {@link #WOODS}, then Mountain Run
     * v2's spruce (MOUNTAIN-V2-SPEC §8: spruce above the middle of the mountain).
     */
    public static final List<String> TREE_WOODS = List.of("oak", "birch", "cherry", "spruce");
    /** The farthest a leaf may be from a log ({@code distance=7} is vanilla's cap). */
    public static final int MAX_LEAF_DISTANCE = 7;

    // ---- existing blocks, their Course Variety jobs (§1.1.3) ---------------------------------------

    // ---- Mountain Run v2 (MOUNTAIN-V2-SPEC §8): the mountain's rock and snow, its gate fences ------

    /**
     * Snow that never melts or falls: the full block, on tops above the snowline, and from boat planner
     * algo 5 (0.37.1) a Mountain Run's slow ground (its run-offs, snow drifts and paddock; as slow as
     * {@link #SAND}). Never {@code powder_snow} (it traps players) and never the thin {@code snow} layer
     * (it melts and breaks).
     */
    public static final String SNOW = "minecraft:snow_block";
    /** Plain stone: cliff faces, outcrops, the summit, a tunnel's roof. */
    public static final String STONE = "minecraft:stone";
    /** The slalom's gate fences: red where the opening is against the left wall, blue the right (§5.4). */
    public static final String GATE_LEFT = "minecraft:red_concrete";
    public static final String GATE_RIGHT = "minecraft:blue_concrete";

    /** Yellow drop-ahead caps in both walls at a boat track's lip. */
    public static final String LIP_CAP = "minecraft:yellow_concrete";
    /** The Ice Cave's see-through roof, and the golf "glass waterfall" under a terrace's edge. */
    public static final String BLUE_GLASS = "minecraft:light_blue_stained_glass";

    // ---- glass and lights (EVENTS-DROPPER-SPEC C1: the Dropper's shafts, Falling Floors' floors) ----

    /** Clear glass: Falling Floors' gallery rails. */
    public static final String GLASS = "minecraft:glass";
    /** A glowing guide light ("go here"): round a Dropper's path openings, and under an Easy pool. */
    public static final String SEA_LANTERN = "minecraft:sea_lantern";
    /**
     * The stained glass colours a plan may use: each Dropper level's walls in rainbow order (red,
     * orange, yellow, blue, purple), and Falling Floors' floors (yellow, pink, light blue) with its
     * "about to fall" red. Glass is see-through, lets the sky light in and changes no light when it
     * goes, and it never falls, flows, melts or ticks.
     */
    public static final List<String> GLASS_COLOURS = List.of("red", "orange", "yellow", "blue", "purple", "pink",
            "light_blue");
    /** Glass, the stained glass of {@link #GLASS_COLOURS} and the sea lantern: what C1 adds to {@link #ALLOWED}. */
    public static final Set<String> GLASS_AND_LIGHTS = Set.of(GLASS, "minecraft:red_stained_glass",
            "minecraft:orange_stained_glass", "minecraft:yellow_stained_glass", "minecraft:blue_stained_glass",
            "minecraft:purple_stained_glass", "minecraft:pink_stained_glass", "minecraft:light_blue_stained_glass",
            SEA_LANTERN);

    /**
     * Still water sources, as block-data text: the ONE fluid a plan may place, and only in sealed
     * pools: a Dropper's (EVENTS-DROPPER-SPEC §B.1.9) and golf's ponds (Course Variety §1.2, the
     * slots whose {@code Slots.Def.mayHoldWater()}). A separate set, never in {@link #ALLOWED}: every
     * other generator's lint still refuses water (the ice boat stays dry), and only a sealed-pool
     * rule ({@link Pools}, the Dropper's own) admits it.
     */
    public static final Set<String> POOL_WATER = Set.of("minecraft:water[level=0]");

    // ---- the Dropper's own: shades and lamps ----------------------------------------------------------

    /**
     * An invisible lamp of the strongest light: it stands in the open air of a Dropper's shafts, so the
     * plates' shades read the same at the bottom of a deep one as at the top, and at night. Nothing collides
     * with it and nothing but another light source ever changes it.
     */
    public static final String LAMP = "minecraft:light[level=15]";
    /**
     * What a Dropper may use besides {@link #ALLOWED}: the shades of its plates (full cubes that never fall,
     * flow, melt, tick or burn on their own), and the light of {@link #LAMP}. Block ids, without states. A
     * separate set, never in {@code ALLOWED}, so every other generator's lint still refuses them; the
     * Dropper's validator says how each may stand. Pinned by a test.
     */
    public static final Set<String> DROPPER_BLOCKS = Set.of("minecraft:cyan_concrete", "minecraft:light_blue_wool",
            "minecraft:diamond_block", "minecraft:nether_wart_block", "minecraft:pink_terracotta",
            "minecraft:pink_wool", "minecraft:pale_oak_planks", "minecraft:dark_oak_planks",
            "minecraft:spruce_planks", "minecraft:oak_planks", "minecraft:obsidian", "minecraft:magenta_wool",
            "minecraft:brown_concrete", "minecraft:orange_terracotta", "minecraft:orange_wool", "minecraft:light");

    /** Every block id a plan may use, without block states. Pinned by a test. */
    public static final Set<String> ALLOWED = union(Set.of(
            "minecraft:lime_concrete", "minecraft:green_concrete", "minecraft:light_blue_concrete",
            "minecraft:white_concrete", "minecraft:yellow_concrete", "minecraft:orange_concrete",
            "minecraft:red_concrete", "minecraft:blue_concrete", "minecraft:purple_concrete",
            "minecraft:magenta_concrete", "minecraft:black_concrete", "minecraft:gold_block",
            "minecraft:magenta_glazed_terracotta", "minecraft:oak_sign", "minecraft:oak_wall_sign",
            "minecraft:quartz_pillar", "minecraft:stripped_spruce_wood", "minecraft:slime_block",
            "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:soul_soil", "minecraft:smooth_stone_slab",
            "minecraft:red_wool",
            // Course Variety (§1.1): the sand that never falls, moss, and trees (states: stateProblems)
            "minecraft:smooth_sandstone", "minecraft:smooth_sandstone_slab", "minecraft:moss_block",
            "minecraft:oak_log", "minecraft:birch_log", "minecraft:cherry_log", "minecraft:oak_leaves",
            "minecraft:birch_leaves", "minecraft:cherry_leaves",
            // Mountain Run v2 (§8): snow and stone, and spruce (its states: stateProblems, like every wood)
            "minecraft:snow_block", "minecraft:stone", "minecraft:spruce_log", "minecraft:spruce_leaves"),
            GLASS_AND_LIGHTS);

    private Palette() {
    }

    /**
     * The block id of a block-data text, lower-case and namespaced, without its states:
     * {@code "Smooth_Stone_Slab[type=bottom]"} is {@code minecraft:smooth_stone_slab}.
     */
    public static String id(String blockData) {
        if (blockData == null) {
            return "";
        }
        String s = blockData.trim().toLowerCase(Locale.ROOT);
        int bracket = s.indexOf('[');
        if (bracket >= 0) {
            s = s.substring(0, bracket);
        }
        return s.indexOf(':') < 0 ? "minecraft:" + s : s;
    }

    /** Whether a plan may use this block. Water never: see {@link #poolWater}. */
    public static boolean allowed(String blockData) {
        return ALLOWED.contains(id(blockData));
    }

    /**
     * Whether a Dropper's plan may use this block though no other may ({@link #DROPPER_BLOCKS}): one of its
     * shades, plain, or exactly {@link #LAMP}.
     */
    public static boolean dropperBlock(String blockData) {
        String id = id(blockData);
        return DROPPER_BLOCKS.contains(id) && (id.equals(id(LAMP)) ? LAMP.equals(blockData) : id.equals(blockData));
    }

    /**
     * Whether a block-data text is exactly a still water source of {@link #POOL_WATER} (any case,
     * trimmed). Only the sealed-pool rules ask this (the Dropper's validator, {@link Pools}).
     */
    public static boolean poolWater(String blockData) {
        return blockData != null && POOL_WATER.contains(blockData.trim().toLowerCase(Locale.ROOT));
    }

    /** The stained glass of one of {@link #GLASS_COLOURS} ({@code minecraft:blue_stained_glass}). */
    public static String stainedGlass(String colour) {
        String c = colour == null ? "" : colour.trim().toLowerCase(Locale.ROOT);
        if (!GLASS_COLOURS.contains(c)) {
            throw new IllegalArgumentException("not a glass colour of the palette: " + colour);
        }
        return "minecraft:" + c + "_stained_glass";
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> out = new HashSet<>(a);
        out.addAll(b);
        return Set.copyOf(out);
    }

    /** The palette entries a plan may not use, in order; empty when every one is allowed. */
    public static List<String> problems(List<String> palette) {
        List<String> out = new ArrayList<>();
        if (palette != null) {
            for (String p : palette) {
                if (!allowed(p)) {
                    out.add(String.valueOf(p));
                }
            }
        }
        return out;
    }

    /**
     * What is wrong with the STATES of a plan's palette entries (§1.1.1), in order; empty when
     * nothing is. {@link #problems} says which blocks a plan may use; this says how some of them
     * must stand, so they never change on their own:
     * <ul>
     *   <li>every {@code *_leaves} says {@code persistent=true} (it never decays) and
     *       {@code waterlogged=false}, with a {@code distance} of 1 to {@value #MAX_LEAF_DISTANCE}
     *       (the validators check it is the one vanilla would give it: {@link #leafProblems});</li>
     *   <li>every {@code *_slab} says {@code type=bottom} (the golf model's half block);</li>
     *   <li>every {@code *_log} says {@code axis=y} (a trunk);</li>
     *   <li>nothing says {@code waterlogged=true}, and no state is given twice or can't be read.</li>
     * </ul>
     * Pure; entries that aren't on the list at all are {@link #problems}' to report.
     */
    public static List<String> stateProblems(List<String> palette) {
        List<String> out = new ArrayList<>();
        if (palette == null) {
            return out;
        }
        for (String p : palette) {
            if (p == null) {
                continue;
            }
            String why = stateProblem(p);
            if (why != null) {
                out.add("'" + p + "' " + why);
            }
        }
        return out;
    }

    /** Why one entry's states break {@link #stateProblems}' rules, or {@code null}. */
    private static String stateProblem(String blockData) {
        Map<String, String> states = states(blockData);
        if (states == null) {
            return "has states that can't be read";
        }
        if ("true".equals(states.get("waterlogged"))) {
            return "holds water (waterlogged=true)";
        }
        String id = id(blockData);
        if (id.endsWith("_leaves")) {
            if (!"true".equals(states.get("persistent"))) {
                return "would decay: leaves must say persistent=true";
            }
            if (!"false".equals(states.get("waterlogged"))) {
                return "must say waterlogged=false";
            }
            int d = leafDistance(states.get("distance"));
            if (d < 1 || d > MAX_LEAF_DISTANCE) {
                return "needs a distance of 1 to " + MAX_LEAF_DISTANCE;
            }
            if (states.size() != 3) {
                return "has states leaves don't have";
            }
        } else if (id.endsWith("_slab")) {
            if (!"bottom".equals(states.get("type"))) {
                return "isn't a bottom slab (type=bottom)";
            }
        } else if (id.endsWith("_log")) {
            if (!"y".equals(states.get("axis"))) {
                return "isn't upright (axis=y)";
            }
        }
        return null;
    }

    private static int leafDistance(String text) {
        if (text == null || text.length() != 1 || !Character.isDigit(text.charAt(0))) {
            return -1;
        }
        return text.charAt(0) - '0';
    }

    /**
     * The states of a block-data text, lower-case ({@code [distance=2,persistent=true]} is
     * {distance=2, persistent=true}); empty with none, {@code null} when they can't be read (a
     * missing bracket, a state without a value, one given twice).
     */
    public static Map<String, String> states(String blockData) {
        Map<String, String> out = new TreeMap<>();
        if (blockData == null) {
            return out;
        }
        String s = blockData.trim().toLowerCase(Locale.ROOT);
        int open = s.indexOf('[');
        if (open < 0) {
            return s.indexOf(']') < 0 ? out : null;
        }
        if (!s.endsWith("]") || s.indexOf('[', open + 1) >= 0) {
            return null;
        }
        String body = s.substring(open + 1, s.length() - 1).trim();
        if (body.isEmpty()) {
            return out;
        }
        for (String part : body.split(",", -1)) {
            int eq = part.indexOf('=');
            if (eq <= 0 || eq == part.length() - 1) {
                return null;
            }
            String k = part.substring(0, eq).trim();
            String v = part.substring(eq + 1).trim();
            if (k.isEmpty() || v.isEmpty() || out.put(k, v) != null) {
                return null;
            }
        }
        return out;
    }

    /**
     * An upright log of {@code wood} (one of {@link #TREE_WOODS}): {@code minecraft:oak_log[axis=y]}.
     *
     * @throws IllegalArgumentException for a wood the palette doesn't have
     */
    public static String log(String wood) {
        return "minecraft:" + wood(wood) + "_log[axis=y]";
    }

    /**
     * A persistent, dry leaf of {@code wood} at {@code distance} from its nearest log, as the game
     * itself spells it (states in alphabetical order), so the builder's parse gives back the same
     * text: {@code minecraft:oak_leaves[distance=2,persistent=true,waterlogged=false]}.
     *
     * @throws IllegalArgumentException for a wood the palette doesn't have, or a distance outside 1-7
     */
    public static String leaves(String wood, int distance) {
        if (distance < 1 || distance > MAX_LEAF_DISTANCE) {
            throw new IllegalArgumentException("a leaf's distance is 1 to " + MAX_LEAF_DISTANCE + ": " + distance);
        }
        return "minecraft:" + wood(wood) + "_leaves[distance=" + distance + ",persistent=true,waterlogged=false]";
    }

    private static String wood(String wood) {
        String w = wood == null ? "" : wood.trim().toLowerCase(Locale.ROOT);
        if (!TREE_WOODS.contains(w)) {
            throw new IllegalArgumentException("not a wood of the palette: " + wood);
        }
        return w;
    }

    // ---- leaf distance (§1.1.2): vanilla's own rule, one copy for every planner and validator ------------

    /**
     * Whether a block holds leaves up, as vanilla's {@code #logs} tag says: any log or wood, stripped
     * too (so a {@link #GOLF_WALL}/{@link #TRACK_WALL} of stripped spruce wood counts), and the nether
     * stems. A leaf beside one is at {@code distance=1}.
     */
    public static boolean holdsLeaves(String blockData) {
        String id = id(blockData);
        return id.endsWith("_log") || id.endsWith("_wood") || id.endsWith("_stem") || id.endsWith("_hyphae");
    }

    /** Whether a block is leaves (any wood): a leaf passes its distance on to the next. */
    public static boolean isLeaves(String blockData) {
        return id(blockData).endsWith("_leaves");
    }

    /**
     * A block position as one number, for {@link #leafDistances}: x and z in 26 bits, y in 12 (any
     * block of a world).
     */
    public static long blockKey(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    /**
     * The {@code distance} vanilla gives each leaf, keyed by {@link #blockKey}: 1 + the least distance
     * of its six face neighbours, where anything that {@link #holdsLeaves holds leaves} counts 0 and
     * anything else (air, stone, a block that isn't the plan's) counts 7, capped at
     * {@value #MAX_LEAF_DISTANCE}. That is the shortest path from any log through leaves, found
     * breadth first. The rule has one answer, so a plan that writes it never changes when a
     * neighbour updates. Only the given blocks count: a canopy must stand clear of anything that isn't
     * the plan's (two columns, §1.1.2).
     *
     * @param logs   {x, y, z} of every block that holds leaves
     * @param leaves {x, y, z} of every leaf
     */
    public static Map<Long, Integer> leafDistances(List<int[]> logs, List<int[]> leaves) {
        Map<Long, Integer> out = new HashMap<>();
        if (leaves == null || leaves.isEmpty()) {
            return out;
        }
        Set<Long> anchor = new HashSet<>();
        if (logs != null) {
            for (int[] l : logs) {
                anchor.add(blockKey(l[0], l[1], l[2]));
            }
        }
        Map<Long, int[]> leaf = new HashMap<>();
        for (int[] l : leaves) {
            leaf.put(blockKey(l[0], l[1], l[2]), l);
        }
        int[][] faces = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int[] l : leaves) {
            long k = blockKey(l[0], l[1], l[2]);
            if (out.containsKey(k)) {
                continue;
            }
            for (int[] f : faces) {
                if (anchor.contains(blockKey(l[0] + f[0], l[1] + f[1], l[2] + f[2]))) {
                    out.put(k, 1);
                    queue.add(l);
                    break;
                }
            }
        }
        while (!queue.isEmpty()) {
            int[] l = queue.poll();
            int d = out.get(blockKey(l[0], l[1], l[2]));
            if (d >= MAX_LEAF_DISTANCE) {
                continue;
            }
            for (int[] f : faces) {
                long n = blockKey(l[0] + f[0], l[1] + f[1], l[2] + f[2]);
                int[] next = leaf.get(n);
                if (next != null && !out.containsKey(n)) {
                    out.put(n, d + 1);
                    queue.add(next);
                }
            }
        }
        for (long k : leaf.keySet()) {
            out.putIfAbsent(k, MAX_LEAF_DISTANCE);
        }
        return out;
    }

    /**
     * Every leaf of a plan whose stored {@code distance} isn't the one vanilla gives it
     * ({@link #leafDistances} over the plan's own blocks), said once with how many and the first;
     * empty when all are right (or there are none). What both boat and golf validators ask.
     */
    public static List<String> leafProblems(List<String> palette, List<BlockOp> ops) {
        List<String> out = new ArrayList<>();
        if (palette == null || ops == null) {
            return out;
        }
        List<int[]> logs = new ArrayList<>();
        List<int[]> leaves = new ArrayList<>();
        List<BlockOp> leafOps = new ArrayList<>();
        for (BlockOp op : ops) {
            if (op.state() < 0 || op.state() >= palette.size()) {
                continue;
            }
            String b = palette.get(op.state());
            if (holdsLeaves(b)) {
                logs.add(new int[]{op.x(), op.y(), op.z()});
            } else if (isLeaves(b)) {
                leaves.add(new int[]{op.x(), op.y(), op.z()});
                leafOps.add(op);
            }
        }
        if (leafOps.isEmpty()) {
            return out;
        }
        Map<Long, Integer> want = leafDistances(logs, leaves);
        int wrong = 0;
        String first = null;
        for (BlockOp op : leafOps) {
            Map<String, String> states = states(palette.get(op.state()));
            int said = leafDistance(states == null ? null : states.get("distance"));
            int is = want.get(blockKey(op.x(), op.y(), op.z()));
            if (said != is) {
                wrong++;
                if (first == null) {
                    first = op.x() + " " + op.y() + " " + op.z() + ": it says " + (said < 0 ? "none" : said)
                            + ", vanilla gives " + is;
                }
            }
        }
        if (wrong > 0) {
            out.add(wrong + " lea" + (wrong == 1 ? "f says" : "ves say") + " the wrong distance (first at " + first
                    + "): the game would change " + (wrong == 1 ? "it" : "them"));
        }
        return out;
    }

    /** A magenta arrow pointing {@code facing} ({@code north}, {@code south}, {@code east}, {@code west}). */
    public static String arrow(String facing) {
        return ARROW + "[facing=" + facing + "]";
    }

    /** A standing sign turned {@code rotation} sixteenths (0 faces south). */
    public static String sign(int rotation) {
        return SIGN + "[rotation=" + Math.floorMod(rotation, 16) + "]";
    }

    /** A sign on the wall behind it, facing {@code facing}. */
    public static String wallSign(String facing) {
        return WALL_SIGN + "[facing=" + facing + "]";
    }
}
