package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornWays.Is;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Snow;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** A world's blocks as {@link UnicornWays} asks about them, each read once. Made for one search and thrown away. */
final class UnicornGround implements UnicornWays.Ground {

    /** What nobody is led through, though most of it stops nobody. */
    private static final Set<Material> NEVER = Set.of(Material.LAVA, Material.FIRE, Material.SOUL_FIRE, Material.COBWEB,
            Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.POWDER_SNOW, Material.NETHER_PORTAL,
            Material.END_PORTAL, Material.END_GATEWAY, Material.CACTUS, Material.MAGMA_BLOCK, Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE, Material.BUBBLE_COLUMN, Material.IRON_DOOR, Material.IRON_TRAPDOOR);
    private static final Set<Material> WET = Set.of(Material.WATER, Material.KELP, Material.KELP_PLANT,
            Material.SEAGRASS, Material.TALL_SEAGRASS);

    private final World world;
    private final boolean sky;
    private final Map<Long, Is> read = new HashMap<>();
    private final Map<Long, Integer> tops = new HashMap<>();

    UnicornGround(World world) {
        this.world = world;
        this.sky = world.getEnvironment() != World.Environment.NETHER && !world.hasCeiling();
    }

    @Override
    public Is at(int x, int y, int z) {
        return read.computeIfAbsent(Block.getBlockKey(x, y, z), k -> look(x, y, z));
    }

    @Override
    public boolean open(int x, int y, int z) {
        if (!sky) {
            return true; // under a world's stone sky everywhere with room is as open as it gets
        }
        // a carpet or a sign counts as a top of its own, so the block her feet are in may be it
        return y >= tops.computeIfAbsent(Block.getBlockKey(x, 0, z), k -> !loaded(x, z) ? Integer.MAX_VALUE
                : world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES));
    }

    private boolean loaded(int x, int z) {
        return world.isChunkLoaded(x >> 4, z >> 4);
    }

    private Is look(int x, int y, int z) {
        if (y >= world.getMaxHeight()) {
            return Is.AIR;
        }
        if (y < world.getMinHeight() || !loaded(x, z)) {
            return Is.WALL;
        }
        Block b = world.getBlockAt(x, y, z);
        Material m = b.getType();
        if (m.isAir()) {
            return Is.AIR;
        }
        if (WET.contains(m)) {
            return Is.WATER;
        }
        if (NEVER.contains(m)) {
            return Is.WALL;
        }
        if (Tag.DOORS.isTagged(m) || Tag.FENCE_GATES.isTagged(m)) {
            return Is.DOOR;
        }
        if (Tag.CLIMBABLE.isTagged(m)) {
            return Is.CLIMB;
        }
        if (b.isPassable()) {
            return b.getBlockData() instanceof Waterlogged w && w.isWaterlogged() ? Is.WATER : Is.AIR;
        }
        if (Tag.WOOL_CARPETS.isTagged(m) || m == Material.MOSS_CARPET || m == Material.PALE_MOSS_CARPET) {
            return Is.AIR;
        }
        if (b.getBlockData() instanceof Snow snow) {
            return snow.getLayers() <= 4 ? Is.AIR : Is.FLOOR;
        }
        if (Tag.STAIRS.isTagged(m) || Tag.SLABS.isTagged(m)) {
            return Is.FLOOR;
        }
        if (Tag.FENCES.isTagged(m) || Tag.WALLS.isTagged(m) || Tag.TRAPDOORS.isTagged(m) || Tag.LEAVES.isTagged(m)
                || m.name().endsWith("_PANE") || m.name().endsWith("_BARS") || m.isInteractable()) {
            return Is.WALL;
        }
        return m.isSolid() ? Is.FLOOR : Is.WALL;
    }
}
