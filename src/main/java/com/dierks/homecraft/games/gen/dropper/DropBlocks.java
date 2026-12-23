package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.Palette;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The blocks a Dropper is built of (EVENTS-DROPPER-SPEC §B.1.3, §B.1.9) and what each does to a
 * falling player ({@link DropWorld}).
 *
 * <p><b>Colours mean what they always mean:</b> lime is the start (every ledge), light blue a
 * checkpoint (the floor round a pool), gold the finish (the floor round the last pool). So obstacles
 * never use lime, light blue concrete or gold.
 *
 * <p><b>Shades.</b> A shaft's plates are all of one colour family, and each is a clearly different shade
 * from the one over it: four shades from dark to light, then dark again, and the last plate is always the
 * lightest ({@link #shade}). Looking down, a plate and what shows through its hole are never the same tone,
 * so the holes and the depth read at a glance, and the last hole stands out from the plain, darker water
 * under it. {@code DropBlocksTest} pins how light each block is and how far apart neighbours are. Shafts side by side never share a family ({@link #family}).
 *
 * <p><b>Light.</b> The Games world's sky lights the top of a deep shaft and not its bottom, so invisible
 * lamps ({@link #LAMP}) stand over every plate and over the water, and the shades look the same all the way
 * down, by day and by night. The walls between shafts are plain white, the outer ones clear glass
 * ({@link DropperGeometry#inner}).
 *
 * <p><b>Before planner version 2</b> each level's walls were stained glass and its plates concrete of the
 * same colour (red, orange, yellow, blue, purple). Kept and recalled courses still hold those blocks, so
 * they stay readable here.
 *
 * <p><b>From C1.</b> Glass, stained glass and sea lanterns are in {@link Palette#ALLOWED}
 * ({@link Palette#GLASS_AND_LIGHTS}), and water has its own {@link Palette#POOL_WATER}; the two sets
 * here are those, under the names this package already used. Water is never in {@code ALLOWED}:
 * only the dropper validator's sealed-pool rule admits it. The shades and the lamp are
 * {@link Palette#DROPPER_BLOCKS}: a Dropper's alone.
 */
public final class DropBlocks {

    /**
     * One shaft's colours: a name for the admin line, and its four shades from dark to light.
     *
     * @param name   "sea"
     * @param shades block ids, dark first
     */
    public record Family(String name, List<String> shades) {
    }

    /** The colour families, in {@link #family}'s order. */
    public static final List<Family> FAMILIES = List.of(
            new Family("sea", List.of("minecraft:blue_concrete", "minecraft:cyan_concrete",
                    "minecraft:light_blue_wool", "minecraft:diamond_block")),
            new Family("rose", List.of("minecraft:nether_wart_block", "minecraft:pink_terracotta",
                    "minecraft:pink_wool", "minecraft:pale_oak_planks")),
            new Family("honey", List.of("minecraft:dark_oak_planks", "minecraft:spruce_planks",
                    "minecraft:oak_planks", "minecraft:smooth_sandstone")),
            new Family("violet", List.of("minecraft:obsidian", "minecraft:purple_concrete",
                    "minecraft:magenta_wool", "minecraft:pink_wool")),
            new Family("ember", List.of("minecraft:brown_concrete", "minecraft:orange_terracotta",
                    "minecraft:orange_wool", "minecraft:smooth_sandstone")));
    /** Shades in a family. */
    public static final int SHADES = 4;

    /** An outside wall. */
    public static final String GLASS = Palette.GLASS;
    /** A wall toward another shaft's cell. No course made before planner version 2 holds it. */
    public static final String WHITE_WALL = Palette.PATH_EASY;
    /** An invisible lamp: nothing to touch, nothing to see but its light. */
    public static final String LAMP = Palette.LAMP;

    /** The ledge: the start colour. */
    public static final String LEDGE = Palette.START;
    /** The floor round a pool: a checkpoint... */
    public static final String RIM = Palette.CHECKPOINT;
    /** ...or, round the last pool, the finish. */
    public static final String RIM_LAST = Palette.FINISH;
    /** Guide lights round a path opening, and the floor under an Easy pool. */
    public static final String LIGHT = "minecraft:sea_lantern";
    /** A still water source: the only fluid a plan may place. */
    public static final String WATER = "minecraft:water[level=0]";

    /** The blocks C1 added to {@link Palette#ALLOWED} for the Dropper: {@link Palette#GLASS_AND_LIGHTS}. */
    public static final Set<String> PENDING_C1 = Palette.GLASS_AND_LIGHTS;
    /** Water sources only, and only in sealed pools: {@link Palette#POOL_WATER}. */
    public static final Set<String> POOL_WATER = Palette.POOL_WATER;

    private DropBlocks() {
    }

    /**
     * The family (an index into {@link #FAMILIES}) of level {@code level}'s (0-based) shaft: one step on
     * along a row, two from row to row, so no two cells that share a side have the same one.
     */
    public static int family(int level) {
        return (DropperGeometry.column(level) + 2 * DropperGeometry.row(level)) % FAMILIES.size();
    }

    /**
     * The block of plate {@code plate} (0-based, top first) of level {@code level} (0-based), which has
     * {@code plates} of them. Counted from the water up, so that the last one is the lightest whatever their
     * number: 4, 8 and 12 plates begin with the darkest shade, the Swirl's 6 with the third.
     */
    public static String shade(int level, int plate, int plates) {
        return FAMILIES.get(family(level)).shades().get(Math.floorMod(plate - plates, SHADES));
    }

    /** Whether a block-data text is glass of any colour. */
    public static boolean isGlass(String blockData) {
        String id = Palette.id(blockData);
        return id.equals("minecraft:glass") || id.endsWith("_stained_glass");
    }

    /** Whether a block-data text is water (of any level: the lint refuses anything but a source). */
    public static boolean isWater(String blockData) {
        return Palette.id(blockData).equals("minecraft:water");
    }

    /**
     * What a block does to a falling player: a lamp nothing at all (as {@link DropWorld#AIR}), glass and
     * white concrete are a {@link DropWorld#WALL}, lime concrete the {@link DropWorld#LEDGE}, water
     * {@link DropWorld#WATER}, anything else solid.
     */
    public static byte kind(String blockData) {
        if (LAMP.equals(blockData)) {
            return DropWorld.AIR;
        }
        if (isWater(blockData)) {
            return DropWorld.WATER;
        }
        if (isGlass(blockData) || WHITE_WALL.equals(blockData)) {
            return DropWorld.WALL;
        }
        if (Palette.id(blockData).equals(LEDGE)) {
            return DropWorld.LEDGE;
        }
        return DropWorld.SOLID;
    }

    /**
     * Whether a Dropper may place this block (§B.1.6 rule 8): a full cube from {@link Palette#ALLOWED},
     * {@link #PENDING_C1} or {@link Palette#DROPPER_BLOCKS}, exactly a water source, or exactly the
     * {@link #LAMP}. Signs are placed as signs, never as ops; slabs, arrows and the other non-cubes of the
     * palette aren't a Dropper's.
     */
    public static boolean allowed(String blockData) {
        if (isWater(blockData)) {
            return POOL_WATER.contains(blockData.trim().toLowerCase(Locale.ROOT));
        }
        if (LAMP.equals(blockData)) {
            return true;
        }
        String id = Palette.id(blockData);
        if (blockData.indexOf('[') >= 0) {
            return false; // every Dropper cube is plain: no states
        }
        if (PENDING_C1.contains(id)) {
            return true;
        }
        return CUBES.contains(id) && (Palette.ALLOWED.contains(id) || Palette.DROPPER_BLOCKS.contains(id));
    }

    /**
     * The full cubes a Dropper uses: the ledge's and the rims', the white wall, the concrete plates of the
     * courses made before planner version 2, and every shade.
     */
    static final Set<String> CUBES = cubes();

    private static Set<String> cubes() {
        Set<String> out = new HashSet<>(Set.of(LEDGE, RIM, RIM_LAST, WHITE_WALL, "minecraft:red_concrete",
                "minecraft:orange_concrete", "minecraft:yellow_concrete", "minecraft:blue_concrete",
                "minecraft:purple_concrete"));
        for (Family f : FAMILIES) {
            out.addAll(f.shades());
        }
        return Set.copyOf(out);
    }
}
