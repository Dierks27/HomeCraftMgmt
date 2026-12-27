package com.dierks.homecraft.football.show;

/**
 * One moment of a {@link Show}: made once by whoever looks, filled again and again by {@link Show#at}.
 *
 * <p>x is yards along the field from the home team's goal line (-10 to 110), z yards across it from the middle (positive on
 * the right of somebody looking toward 100). A heading is an angle in radians, 0 toward 100, growing toward positive z; for
 * a Minecraft yaw where x and z run along the world's own: {@code Math.toDegrees(heading) - 90}.
 */
public final class Frame {

    public final double[] x = new double[Show.MEN];
    public final double[] z = new double[Show.MEN];
    public final double[] heading = new double[Show.MEN];
    public final Body[] body = new Body[Show.MEN];
    public final Role[] role = new Role[Show.MEN];

    public double ballX;
    public double ballZ;
    /** Yards over the grass. */
    public double ballY;
    /** Who has the ball, or -1 while it flies, bounces or lies. */
    public int holder = -1;
    /** The name of who has it, never known before he has it; empty when nobody does or the tape doesn't say. */
    public String name = "";
}
