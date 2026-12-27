package com.dierks.homecraft.angel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The little snow the wand's Snow spell leaves on a lawn: a round patch of cells, each a thin layer of snow lying on its own
 * ground, big enough for two angels side by side. It is only a picture; no block is changed. Pure: where the cells lie, and
 * how a patch is written down (an angel keeps the snow it lies in).
 */
public final class SnowPatch {

    /** One cell: a column of blocks, and the top of the ground there. */
    public record Cell(int x, double y, int z) {
    }

    /** The ground, as it is asked for a patch: the top of it in a column, near a height; NaN where no snow would lie. */
    interface Floor {
        double top(int x, int z);
    }

    /** How far it reaches from its middle (cells). */
    static final int REACH = 3;
    private static final int ROUND = 11;
    /** Fewer cells than this are no snow to lie in. */
    static final int FEWEST = 8;
    /** How thick it lies: one layer, a hair over the ground. */
    static final double THICK = 0.127;
    /** How long it lies: a while when nobody lies down in it, and three days with an angel in it. */
    static final long MELTS_MS = 3 * 60_000L;
    static final long WITH_ANGEL_MS = 3 * AngelRules.DAY_MS;

    private SnowPatch() {
    }

    /** The cells of a patch about a column, or none when there is too little ground for one. */
    static List<Cell> lay(int x, int z, Floor floor) {
        List<Cell> out = new ArrayList<>();
        double middle = floor.top(x, z);
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                if (dx * dx + dz * dz > ROUND) {
                    continue;
                }
                double top = floor.top(x + dx, z + dz);
                if (!Double.isNaN(top) && (Double.isNaN(middle) || Math.abs(top - middle) <= 1)) {
                    out.add(new Cell(x + dx, top, z + dz));
                }
            }
        }
        return out.size() < FEWEST ? List.of() : out;
    }

    /** The cells at its edge: they lack a neighbour. */
    static Set<Cell> rim(List<Cell> cells) {
        Set<Long> all = new HashSet<>();
        cells.forEach(c -> all.add(key(c.x(), c.z())));
        Set<Cell> out = new HashSet<>();
        for (Cell c : cells) {
            if (!all.contains(key(c.x() + 1, c.z())) || !all.contains(key(c.x() - 1, c.z()))
                    || !all.contains(key(c.x(), c.z() + 1)) || !all.contains(key(c.x(), c.z() - 1))) {
                out.add(c);
            }
        }
        return out;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    /** {@code x,y,z;x,y,z;...} */
    static String write(List<Cell> cells) {
        StringBuilder b = new StringBuilder();
        for (Cell c : cells) {
            b.append(b.isEmpty() ? "" : ";").append(c.x()).append(',').append(String.format(Locale.ROOT, "%.4f", c.y()))
                    .append(',').append(c.z());
        }
        return b.toString();
    }

    /** What {@link #write} wrote; anything that isn't a cell is left out. */
    static List<Cell> read(String words) {
        List<Cell> out = new ArrayList<>();
        for (String w : words == null ? new String[0] : words.split(";")) {
            String[] p = w.split(",");
            try {
                if (p.length == 3) {
                    out.add(new Cell(Integer.parseInt(p[0].trim()), Double.parseDouble(p[1].trim()),
                            Integer.parseInt(p[2].trim())));
                }
            } catch (NumberFormatException e) {
                // no cell
            }
        }
        return out;
    }

    /** The middle of a patch: {x, z}. */
    static double[] middle(List<Cell> cells) {
        double x = 0;
        double z = 0;
        for (Cell c : cells) {
            x += c.x() + 0.5;
            z += c.z() + 0.5;
        }
        return new double[]{x / cells.size(), z / cells.size()};
    }

    /**
     * The best places in a patch, before all others: a little to one side of its middle, so that a friend fits beside.
     *
     * @param x where whoever lies down stands (the nearer side comes first)
     */
    static List<AngelRules.Spot> ways(List<Cell> cells, double x, double y, double z, float yaw, double size) {
        double[] m = middle(cells);
        List<AngelRules.Spot> out = new ArrayList<>();
        for (double up : new double[]{0, 0.5, -0.5, 0.9, -0.9}) {
            for (float t : new float[]{0, 20, -20, 45, -45, 90, -90}) {
                AngelRules.Spot mid = new AngelRules.Spot(m[0], y, m[1], yaw + t, size);
                AngelRules.Spot a = mid.moved(AngelRules.BESIDE / 2, up);
                AngelRules.Spot b = mid.moved(-AngelRules.BESIDE / 2, up);
                boolean first = Math.hypot(a.x() - x, a.z() - z) <= Math.hypot(b.x() - x, b.z() - z);
                out.add(first ? a : b);
                out.add(first ? b : a);
            }
        }
        return out;
    }
}
