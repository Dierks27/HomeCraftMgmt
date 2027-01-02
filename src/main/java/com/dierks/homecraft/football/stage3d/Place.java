package com.dierks.homecraft.football.stage3d;

/**
 * Where a field lies in a world, and how big it is: yards to blocks. Pure.
 *
 * @param x    the middle of the fifty yard line
 * @param y    the top of the grass
 * @param turn 0: the 100 yard line is east and the camera's side south; 180 the other way round. Degrees, as a yaw grows
 * @param yard blocks to a yard: 1 in the stadium, {@link #TABLE} on the table
 */
public record Place(double x, double y, double z, double turn, double yard) {

    public static final double TABLE = 1 / 14.0;
    /** A man is drawn a good third bigger than life on every stage, as on the television: so many yards from foot to crown. */
    public static final double MAN = 2.8;

    private double east(double x, double z) {
        double a = Math.toRadians(turn);
        return (x - 50) * Math.cos(a) - z * Math.sin(a);
    }

    private double south(double x, double z) {
        double a = Math.toRadians(turn);
        return (x - 50) * Math.sin(a) + z * Math.cos(a);
    }

    /** Blocks east of the field's middle for a spot on it. */
    public double dx(double x, double z) {
        return east(x, z) * yard;
    }

    public double dz(double x, double z) {
        return south(x, z) * yard;
    }

    /** The world's x for a spot on the field. */
    public double atX(double x, double z) {
        return this.x + dx(x, z);
    }

    public double atZ(double x, double z) {
        return this.z + dz(x, z);
    }

    public double atY(double up) {
        return y + up * yard;
    }

    /** The yaw of somebody with that heading. */
    public float yaw(double heading) {
        double yaw = Math.toDegrees(heading) + turn - 90;
        return (float) (yaw - 360 * Math.floor((yaw + 180) / 360));
    }

    /** How big an item of {@code FootballFigures} is drawn: its men are a block high. */
    public float man() {
        return (float) (MAN * yard);
    }
}
