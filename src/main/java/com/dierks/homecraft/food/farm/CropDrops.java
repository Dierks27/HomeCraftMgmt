package com.dierks.homecraft.food.farm;

import java.util.random.RandomGenerator;

/**
 * 0.63.0: what a plant gives (pure), like vanilla wheat: a plant broken before it is ripe gives its seed back; a ripe one
 * broken gives its produce ({@link Crop#produceMin} to {@link Crop#produceMax}) and one or two seeds, so a field can
 * grow. Picking a ripe plant (a right-click) gives produce only ({@link Crop#pickMin} to {@link Crop#pickMax}) and the
 * plant stays. A plant that pops off (its farmland trampled, broken or washed away) gives what breaking it would.
 * Creative players get nothing, as with vanilla crops.
 */
public final class CropDrops {

    /** Seeds from a ripe plant broken, at least and at most. */
    static final int SEEDS_MIN = 1;
    static final int SEEDS_MAX = 2;

    private CropDrops() {
    }

    /** What one plant gives. */
    public record Drops(int produce, int seeds) {

        public static final Drops NONE = new Drops(0, 0);

        public boolean empty() {
            return produce <= 0 && seeds <= 0;
        }
    }

    /** Breaking (or popping) a plant of {@code crop} at {@code stage}. */
    public static Drops broken(Crop crop, int stage, RandomGenerator rnd) {
        if (stage < Crop.RIPE) {
            return new Drops(0, 1);
        }
        return new Drops(between(crop.produceMin(), crop.produceMax(), rnd), between(SEEDS_MIN, SEEDS_MAX, rnd));
    }

    /** Picking a ripe plant of {@code crop}: produce only (nothing when it isn't ripe). */
    public static Drops picked(Crop crop, int stage, RandomGenerator rnd) {
        if (stage < Crop.RIPE) {
            return Drops.NONE;
        }
        return new Drops(between(crop.pickMin(), crop.pickMax(), rnd), 0);
    }

    private static int between(int min, int max, RandomGenerator rnd) {
        return max <= min ? min : min + rnd.nextInt(max - min + 1);
    }
}
