package com.dierks.homecraft.games.snow;

/**
 * Finds the Snowball Fight a flat, open place near the Hub's arrival spot (0.62.0), when an admin hasn't stood on one
 * ({@code /hcm games snowball here}). Pure: the ground comes in as a {@link Ground}, read once per column.
 *
 * <p>A place is good when every column of the square has its floor at the same height, with room to stand over it
 * (the caller's {@link Ground#floor}: a solid block, no water, open air above), and the arrival spot itself is not on
 * it. The nearest good place wins, looked for ring by ring, so the same ground always gives the same place.
 */
public final class ArenaFinder {

    /** The ground: the height a player's feet would be at in column {@code (x, z)}, or {@link #NONE}. */
    @FunctionalInterface
    public interface Ground {
        int NONE = Integer.MIN_VALUE;

        int floor(int x, int z);
    }

    /** The nearest and the furthest a place's middle may be from the arrival spot (blocks). */
    public static final int NEAREST_EXTRA = 3;
    public static final int FURTHEST = 48;
    /** Candidates are this far apart. */
    public static final int STEP = 2;

    private ArenaFinder() {
    }

    /**
     * The middle of the nearest good square reaching {@code r} each way, around {@code (ax, az)} (the arrival spot,
     * whose own column is never on it), as {@code {x, y, z}} (block numbers; {@code y} the floor), or {@code null}.
     * Heights within {@code upDown} of {@code ay} only, so it is the floor the players arrive on, not a roof.
     */
    public static int[] find(Ground ground, int ax, int ay, int az, int r, int upDown) {
        int span = FURTHEST + r + 1;
        int size = span * 2 + 1;
        return find(ground, ax, ay, az, r, upDown, span, new int[size * size], new boolean[size * size]);
    }

    /**
     * {@link #find} at {@code r}, else at a smaller size, two blocks at a time down to {@code smallest}: a Hub
     * without room for the whole square still gets a smaller one. {@code {x, y, z, r}}, or {@code null}. The ground
     * is read once for every size.
     */
    public static int[] findAny(Ground ground, int ax, int ay, int az, int r, int smallest, int upDown) {
        int span = FURTHEST + r + 1;
        int size = span * 2 + 1;
        int[] heights = new int[size * size];
        boolean[] read = new boolean[size * size];
        for (int rr = r; rr >= Math.min(r, smallest); rr -= 2) {
            int[] f = find(ground, ax, ay, az, rr, upDown, span, heights, read);
            if (f != null) {
                return new int[] {f[0], f[1], f[2], rr};
            }
        }
        return null;
    }

    private static int[] find(Ground ground, int ax, int ay, int az, int r, int upDown, int span, int[] heights,
                              boolean[] read) {
        int size = span * 2 + 1;
        int nearest = r + NEAREST_EXTRA;
        for (int ring = nearest; ring <= FURTHEST; ring += STEP) {
            for (int dx = -ring; dx <= ring; dx += STEP) {
                for (int dz = -ring; dz <= ring; dz += STEP) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) < ring || Math.max(Math.abs(dx), Math.abs(dz)) >= ring + STEP) {
                        continue; // only this ring's edge
                    }
                    int cx = ax + dx;
                    int cz = az + dz;
                    int y = flat(ground, heights, read, ax, az, span, size, cx, cz, r, ay, upDown);
                    if (y != Ground.NONE) {
                        return new int[] {cx, y, cz};
                    }
                }
            }
        }
        return null;
    }

    /** The floor height when the square at {@code (cx, cz)} is flat and open, else {@link Ground#NONE}. */
    private static int flat(Ground ground, int[] heights, boolean[] read, int ax, int az, int span, int size, int cx,
                            int cz, int r, int ay, int upDown) {
        if (Math.abs(ax - cx) <= r + 1 && Math.abs(az - cz) <= r + 1) {
            return Ground.NONE; // the arrival spot would be on it
        }
        int want = Ground.NONE;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                int i = (x - ax + span) * size + (z - az + span);
                if (i < 0 || i >= heights.length) {
                    return Ground.NONE;
                }
                if (!read[i]) {
                    heights[i] = ground.floor(x, z);
                    read[i] = true;
                }
                int h = heights[i];
                if (h == Ground.NONE || Math.abs(h - ay) > upDown) {
                    return Ground.NONE;
                }
                if (want == Ground.NONE) {
                    want = h;
                } else if (h != want) {
                    return Ground.NONE;
                }
            }
        }
        return want;
    }
}
