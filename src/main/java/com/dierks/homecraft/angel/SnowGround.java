package com.dierks.homecraft.angel;

import com.dierks.homecraft.games.snow.SnowballFight;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Snow;

import java.util.List;

/**
 * The snow of a world as {@link AngelRules} asks about it, near one height: real layers and blocks, the wand's patches, and
 * the snowy square in the Hub. Made for one look and thrown away.
 */
final class SnowGround implements AngelRules.Snow {

    private final World world;
    private final double near;
    private final List<LyingSnow> patches;
    private final SnowballFight square;

    /** @param square the Snowball Fight whose square may be lain in, or null */
    SnowGround(World world, double near, List<LyingSnow> patches, SnowballFight square) {
        this.world = world;
        this.near = near;
        this.patches = patches;
        this.square = square;
    }

    static boolean snow(Material m) {
        return m == Material.SNOW || m == Material.SNOW_BLOCK;
    }

    @Override
    public double top(double x, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return Double.NaN;
        }
        if (square != null) {
            double t = square.snowTop(world, x, z);
            if (!Double.isNaN(t)) {
                return t;
            }
        }
        for (int y = (int) Math.floor(near + 1.4); y >= (int) Math.floor(near - 1.6); y--) {
            Block b = world.getBlockAt(bx, y, bz);
            Material m = b.getType();
            if (m == Material.SNOW && b.getBlockData() instanceof Snow s) {
                return y + s.getLayers() / 8.0;
            }
            if (m == Material.SNOW_BLOCK) {
                return y + 1;
            }
            if (m == Material.POWDER_SNOW || b.isLiquid()) {
                return Double.NaN;
            }
            if (!b.isPassable()) {
                double ground = ground(b);
                for (LyingSnow p : patches) {
                    if (p.lies(bx, ground, bz)) {
                        return ground + SnowPatch.THICK;
                    }
                }
                return Double.NaN;
            }
        }
        return Double.NaN;
    }

    @Override
    public boolean clear(double x, double z, double top) {
        for (double up : new double[]{0.05, 0.6}) {
            Block b = world.getBlockAt((int) Math.floor(x), (int) Math.floor(top + up), (int) Math.floor(z));
            if (b.isLiquid() || !b.isPassable() && !snow(b.getType())) {
                return false;
            }
        }
        return true;
    }

    /** The top of a block that carries something. */
    private static double ground(Block b) {
        return b.getY() + (b.getType() == Material.FARMLAND || b.getType() == Material.DIRT_PATH ? 0.9375 : 1);
    }

    /** The top of the ground in a column near a height, where the wand's snow would lie: open to the sky, and no crop on it. */
    static double floor(World w, int x, int z, int near) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            return Double.NaN;
        }
        for (int y = near + 2; y >= near - 3; y--) {
            Block b = w.getBlockAt(x, y, z);
            if (snow(b.getType()) || b.isLiquid()) {
                return Double.NaN; // there is snow already, or water
            }
            if (b.isPassable()) {
                continue;
            }
            Block over = b.getRelative(0, 1, 0);
            boolean carries = b.getType().isOccluding() || b.getType() == Material.DIRT_PATH;
            boolean free = over.isPassable() && !over.isLiquid() && !(over.getBlockData() instanceof Ageable)
                    && (over.isReplaceable() || over.isEmpty() || Tag.FLOWERS.isTagged(over.getType()));
            return carries && free && over.getLightFromSky() >= 8 ? ground(b) : Double.NaN;
        }
        return Double.NaN;
    }
}
