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
    /** The way his head looks, an angle like his heading: never far round from it. */
    public final double[] head = new double[Show.MEN];
    public final Body[] body = new Body[Show.MEN];
    /** What each plays. Changes only when he sets out for his place in another line-up, or at a cut. */
    public final Role[] role = new Role[Show.MEN];
    /** Which place of his team's line-up is his, 0 to 10: tells two men of the same role apart when a line-up is put there. */
    public final int[] place = new int[Show.MEN];
    /**
     * The name of each man as the scorers write it, or empty when they don't mention him. Known from the line-up on and his until
     * he sets out for a place where he is somebody else: for the number on his shirt. Whoever writes it anywhere before he has
     * the ball tells what comes; what may be written is {@link #name}.
     */
    public final String[] named = new String[Show.MEN];

    /** The two men in stripes: behind the offense, behind the defense. */
    public final double[] officialX = new double[Show.OFFICIALS];
    public final double[] officialZ = new double[Show.OFFICIALS];
    public final double[] officialHeading = new double[Show.OFFICIALS];
    public final Body[] officialBody = new Body[Show.OFFICIALS];
    /** Which of them has the ball just now, between two plays, or -1. */
    public int officialBall = -1;

    public double ballX;
    public double ballZ;
    /** Yards over the grass. */
    public double ballY;
    /** Who has the ball, or -1 while it flies, bounces or lies. */
    public int holder = -1;
    /** The name of who has it, never known before he has it; empty when nobody does or the tape doesn't say. */
    public String name = "";
}
