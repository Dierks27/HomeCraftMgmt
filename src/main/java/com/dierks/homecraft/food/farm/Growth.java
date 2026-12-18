package com.dierks.homecraft.food.farm;

/**
 * 0.63.0: how a plant grows, by the clock (pure). A plant goes up one stage every {@link #step} of time, sprout to ripe in
 * about {@code grow_minutes} (longer or shorter by its crop, {@link Crop#growFactor}, and a little either way by where it
 * stands, so a field doesn't ripen all in the same second). The stage is never ticked: it is worked out from the stage a
 * plant was at and since when, so a plant whose chunk wasn't loaded, or a server that was off, catches up the moment the
 * plant is looked at. Vanilla's wheat grows only in loaded chunks; this one keeps growing wherever it is, which is the
 * kinder rule for a small farmer who walks away.
 *
 * <p>Bone meal pushes a plant up one stage (vanilla's pushes wheat two to five of its eight; one of four is about the
 * same) and starts the new stage's clock. Picking puts a plant back to {@link Crop#pickBackTo} from now.
 */
public final class Growth {

    /** The most a plant's step is lengthened or shortened by where it stands (15 %). */
    static final double JITTER = 0.15;

    private Growth() {
    }

    /** How long one stage takes for {@code crop} at {@code pos}, with {@code growMinutes} sprout to ripe. */
    public static long step(double growMinutes, Crop crop, Plant.Pos pos) {
        double base = growMinutes * 60_000.0 * crop.growFactor() / Crop.RIPE;
        double jitter = 1.0 + JITTER * (2 * spread(pos) - 1);
        return Math.max(1_000L, Math.round(base * jitter));
    }

    /** A number in [0, 1) from a place: the same place, the same number, every time. */
    static double spread(Plant.Pos pos) {
        if (pos == null) {
            return 0.5;
        }
        long h = pos.x() * 73_856_093L ^ pos.y() * 19_349_663L ^ pos.z() * 83_492_791L ^ pos.world().hashCode();
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** The stage {@code p} is at {@code now}, each stage taking {@code step}. */
    public static int stageAt(Plant p, long now, long step) {
        if (p.stage() >= Crop.RIPE) {
            return Crop.RIPE;
        }
        long elapsed = now - p.since();
        if (elapsed <= 0 || step <= 0) {
            return p.stage();
        }
        long up = elapsed / step;
        return (int) Math.min(Crop.RIPE, p.stage() + up);
    }

    /**
     * {@code p} as it is at {@code now}: its stage caught up, and since when it has been at it (the moment it got there,
     * not now, so the time it has spent toward the next stage is kept). Unchanged when it hasn't grown.
     */
    public static Plant now(Plant p, long now, long step) {
        int at = stageAt(p, now, step);
        if (at == p.stage()) {
            return p;
        }
        return p.at(at, p.since() + (long) (at - p.stage()) * step);
    }

    /** When {@code p} (as {@link #now}) goes up its next stage, or {@link Long#MAX_VALUE} when it is ripe. */
    public static long nextAt(Plant p, long step) {
        if (p.stage() >= Crop.RIPE) {
            return Long.MAX_VALUE;
        }
        return p.since() + step;
    }

    /** {@code p} fed bone meal at {@code now}: one stage up, its clock started again; null when it is ripe already. */
    public static Plant boneMeal(Plant p, long now, long step) {
        Plant was = now(p, now, step);
        if (was.stage() >= Crop.RIPE) {
            return null;
        }
        return was.at(was.stage() + 1, now);
    }

    /** {@code p} picked at {@code now}: back to its crop's {@link Crop#pickBackTo}, growing again from now. */
    public static Plant picked(Plant p, long now) {
        return p.at(p.crop().pickBackTo(), now);
    }

    /** {@code p} pushed up one stage by an admin ({@code /hcm farm grow}): as bone meal, null when it is ripe. */
    public static Plant grown(Plant p, long now, long step) {
        return boneMeal(p, now, step);
    }
}
