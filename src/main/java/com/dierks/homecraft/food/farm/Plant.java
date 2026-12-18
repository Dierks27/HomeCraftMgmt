package com.dierks.homecraft.food.farm;

import java.util.UUID;

/**
 * 0.63.0: one plant on the farm: where it stands (the block over its farmland), what it is, its stage and since when
 * (the moment it reached that stage, or was picked or fed bone meal), who planted it and when. What a plant is now is
 * always worked out from these and the clock ({@link Growth}), so a plant in a chunk nobody is near, or on a server that
 * was off, has grown by the time anyone looks.
 *
 * @param world     the world's name
 * @param x         the plant's block (the farmland is under it)
 * @param y         the plant's block
 * @param z         the plant's block
 * @param crop      what it is
 * @param stage     its stage at {@code since}, 0 (a sprout) to {@link Crop#RIPE}
 * @param since     epoch millis it has been at {@code stage}
 * @param planter   who planted it (null when not known)
 * @param plantedAt epoch millis it was planted
 */
public record Plant(String world, int x, int y, int z, Crop crop, int stage, long since, UUID planter,
                    long plantedAt) {

    public Plant {
        stage = Math.max(0, Math.min(Crop.RIPE, stage));
    }

    /** A sprout planted now. */
    public static Plant planted(String world, int x, int y, int z, Crop crop, UUID planter, long now) {
        return new Plant(world, x, y, z, crop, 0, now, planter, now);
    }

    /** Where it stands. */
    public Pos pos() {
        return new Pos(world, x, y, z);
    }

    /** The same plant at another stage, since {@code since}. */
    public Plant at(int stage, long since) {
        return new Plant(world, x, y, z, crop, stage, since, planter, plantedAt);
    }

    /** Whether it is ripe (as stored; {@link Growth#now} says what it is now). */
    public boolean ripe() {
        return stage >= Crop.RIPE;
    }

    /**
     * A plant's place: the block over its farmland.
     */
    public record Pos(String world, int x, int y, int z) {

        /** The chunk it is in. */
        public Chunk chunk() {
            return new Chunk(world, x >> 4, z >> 4);
        }

        @Override
        public String toString() {
            return world + ":" + x + ":" + y + ":" + z;
        }

        /** {@link #toString()} read back, or null. */
        public static Pos parse(String s) {
            if (s == null) {
                return null;
            }
            int c3 = s.lastIndexOf(':');
            int c2 = c3 <= 0 ? -1 : s.lastIndexOf(':', c3 - 1);
            int c1 = c2 <= 0 ? -1 : s.lastIndexOf(':', c2 - 1);
            if (c1 <= 0) {
                return null;
            }
            try {
                return new Pos(s.substring(0, c1), Integer.parseInt(s.substring(c1 + 1, c2)),
                        Integer.parseInt(s.substring(c2 + 1, c3)), Integer.parseInt(s.substring(c3 + 1)));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /** A chunk of a world. */
    public record Chunk(String world, int cx, int cz) {
    }
}
