package com.dierks.homecraft.games.hideout;

/**
 * The playground (pure): a square round the middle of the block the leader stood on, as high and as deep as the world.
 * A square and not a circle, for its edge is the player's own world border, the game's own shimmering wall.
 *
 * @param reach how many whole blocks it goes from that block to every side
 */
public record OutField(double midX, double midZ, int reach) {

    /** Where somebody is. */
    public enum At {
        IN,
        /** Past the edge but near: a pearl, a push. They are put back. */
        OVER,
        /** Far off: they went somewhere else, and are out of the round. */
        GONE
    }

    /** How far past the edge somebody is still put back (blocks). */
    public static final double NEAR = 24;

    /** The playground of a leader standing at (x, z). */
    public static OutField round(double x, double z, int reach) {
        return new OutField(Math.floor(x) + 0.5, Math.floor(z) + 0.5, reach);
    }

    private double half() {
        return reach + 0.5;
    }

    /** The world border's size: whole blocks from edge to edge. */
    public double size() {
        return 2 * half();
    }

    /** How far (x, z) is past the edge (blocks; 0 or less: inside). */
    public double past(double x, double z) {
        return Math.max(Math.abs(x - midX), Math.abs(z - midZ)) - half();
    }

    public At at(double x, double z) {
        double past = past(x, z);
        return past <= 0 ? At.IN : past <= NEAR ? At.OVER : At.GONE;
    }
}
