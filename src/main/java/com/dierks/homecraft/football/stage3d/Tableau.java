package com.dierks.homecraft.football.stage3d;

import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.tv.Kit;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.Arrays;

/**
 * Everything there is to see of a game at one moment, in yards on the field: for a stage one can walk round. Made once by
 * whoever draws, filled again and again by the television's picture, so that no stage ever shows something else than the big
 * screen does. Pure: no room, no size, no entity.
 *
 * <p>x is yards along the field from the home team's goal line (-10 to 110), z across it from the middle, positive on the
 * camera's side; a heading is an angle in radians, 0 toward 100, growing toward positive z, as in the show's own frames.
 */
public final class Tableau {

    /** 0 to 10 the hosts, 11 to 21 the visitors. */
    public static final int PLAYERS = Show.MEN;
    public static final int JUDGES = 7;
    /** He who runs with the hosts' flag after their touchdown. */
    public static final int BEARER = PLAYERS + JUDGES;
    public static final int ALL = BEARER + 1;

    public Team home;
    public Team away;
    /** What the hosts wear, and the visitors on the road. */
    public Kit homeKit;
    public Kit awayKit;
    public Sky sky = Sky.DAY;

    // ---- the men: players, then the seven in stripes, then the one with the flag ---------------------------------------

    public final boolean[] on = new boolean[ALL];
    public final double[] x = new double[ALL];
    public final double[] z = new double[ALL];
    /** So many yards off the grass: he jumps for joy. */
    public final double[] up = new double[ALL];
    public final double[] heading = new double[ALL];
    /** How far his head is turned to his right from his heading, radians. */
    public final double[] head = new double[ALL];
    /** With the ball in it when he has the ball. */
    public final Pose[] pose = new Pose[ALL];
    /** How many yards his legs have gone, as {@link Pose#run} counts them: a swing there and back is 4.4 of them. */
    public final double[] stride = new double[ALL];
    /** How much broader and taller than others he is, about 0.9 to 1.26. */
    public final double[] wide = new double[ALL];
    public final double[] tall = new double[ALL];
    /** On his shirt, or "". */
    public final String[] number = new String[ALL];

    // ---- the ball --------------------------------------------------------------------------------------------------------

    /** Who has it, or danced with it a moment ago and still has the name over him; -1: nobody. */
    public int holder = -1;
    /** What may be written over him: "11 Smith", or "". */
    public String name = "";
    /** Is it seen by itself: in the air, on the grass, in an official's hands? */
    public boolean ball;
    public double ballX;
    public double ballZ;
    public double ballY;
    /** Which way its point goes, and how far up, radians; a kicked one turns over and over. */
    public double ballHeading;
    public double ballPitch;
    /** In the air, so that a tail is drawn behind it. */
    public boolean flies;

    // ---- the field ------------------------------------------------------------------------------------------------------

    /** The yard line of the blue line and of the yellow one; NaN: not there. */
    public double scrimmage = Double.NaN;
    public double first = Double.NaN;
    /** How far the flag is unrolled, 0 to 1. */
    public double flag;
    /** The score, for whoever jumps: the hosts' people and bench, the visitors' bench. */
    public boolean homeCheers;
    public boolean awayCheers;
    /** Where the wave in the stands is just now, a yard line that runs on for ever; NaN: none. */
    public double wave = Double.NaN;
    /** Nobody is on the field: before the game, in the long break, after it. */
    public boolean empty;

    public Tableau() {
        Arrays.fill(pose, Pose.STAND);
        Arrays.fill(number, "");
        Arrays.fill(wide, 1);
        Arrays.fill(tall, 1);
    }

    /** Is he one of the hosts (their flag's man too)? Nobody asks about a man in stripes. */
    public static boolean host(int man) {
        return man < PLAYERS / 2 || man == BEARER;
    }

    public static boolean judge(int man) {
        return man >= PLAYERS && man < BEARER;
    }
}
