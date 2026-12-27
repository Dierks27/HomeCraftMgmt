package com.dierks.homecraft.angel;

import com.dierks.homecraft.angel.SnowPatch.Cell;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** One of the wand's patches of snow in a world ({@link SnowPatch}): a display for each cell, never saved. */
final class LyingSnow {

    final World world;
    /** Whose spell it was (null: kept with an angel over a restart). */
    final UUID by;
    /** As it was laid: what an angel in it is kept with. */
    final String words;
    long until;
    private final List<Cell> cells;
    /** Its outermost cells: the snow is thinner there. */
    private final Set<Cell> rim;
    private final Map<Cell, BlockDisplay> shown = new LinkedHashMap<>();
    private final Consumer<Entity> tag;

    LyingSnow(World world, UUID by, String words, long until, Consumer<Entity> tag) {
        this.world = world;
        this.by = by;
        this.words = words;
        this.until = until;
        this.cells = new ArrayList<>(SnowPatch.read(words));
        this.rim = SnowPatch.rim(cells);
        this.tag = tag;
    }

    List<Cell> cells() {
        return cells;
    }

    /** Whether a cell of it lies on this ground. */
    boolean lies(int x, double ground, int z) {
        for (Cell c : cells) {
            if (c.x() == x && c.z() == z && Math.abs(c.y() - ground) < 0.05) {
                return true;
            }
        }
        return false;
    }

    /** Whether this block carries a cell, or stands in one (grass, a flower). */
    boolean at(Block b) {
        for (Cell c : cells) {
            if (c.x() == b.getX() && c.z() == b.getZ() && (int) Math.ceil(c.y()) - b.getY() >= 0
                    && (int) Math.ceil(c.y()) - b.getY() <= 1) {
                return b.getWorld().equals(world);
            }
        }
        return false;
    }

    Location middle() {
        double[] m = SnowPatch.middle(cells);
        return new Location(world, m[0], cells.getFirst().y(), m[1]);
    }

    /** Cells whose ground has changed are gone. @return whether anything is left */
    boolean check() {
        for (Cell c : List.copyOf(cells)) {
            if (world.isChunkLoaded(c.x() >> 4, c.z() >> 4)) {
                double now = SnowGround.floor(world, c.x(), c.z(), (int) Math.ceil(c.y()) - 1);
                if (Double.isNaN(now) || Math.abs(now - c.y()) > 0.05) {
                    cells.remove(c);
                    BlockDisplay d = shown.remove(c);
                    if (d != null) {
                        d.remove();
                    }
                }
            }
        }
        return cells.size() >= SnowPatch.FEWEST;
    }

    /** Every cell is there. {@code soft}: it comes up from nothing. */
    void raise(boolean soft) {
        for (Cell c : cells) {
            BlockDisplay d = shown.get(c);
            if (d != null && d.isValid() || !world.isChunkLoaded(c.x() >> 4, c.z() >> 4)) {
                continue;
            }
            shown.put(c, world.spawn(new Location(world, c.x(), c.y() + SnowPatch.THICK - 0.125, c.z()), BlockDisplay.class,
                    e -> {
                        tag.accept(e);
                        e.setPersistent(false);
                        e.setBlock(Material.SNOW.createBlockData());
                        e.setTransformation(high(c, soft ? 0.02f : 1));
                    }));
        }
    }

    /** It grows to its full height, or melts away, in so many ticks. */
    void grow(boolean up, int ticks) {
        shown.forEach((c, d) -> {
            if (d.isValid()) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(ticks);
                d.setTransformation(high(c, up ? 1 : 0.02f));
            }
        });
    }

    private Transformation high(Cell c, float h) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1, rim.contains(c) ? h * 0.5f : h, 1),
                new Quaternionf());
    }

    void puff() {
        for (Cell c : cells) {
            world.spawnParticle(Particle.SNOWFLAKE, c.x() + 0.5, c.y() + 0.2, c.z() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
        }
    }

    void remove() {
        shown.values().forEach(Entity::remove);
        shown.clear();
    }
}
