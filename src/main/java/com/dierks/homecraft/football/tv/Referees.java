package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Body;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;

/**
 * The seven men in stripes. The first two are the show's own, who fetch the ball between two plays and stand under the posts at a
 * kick; the others are only to look at: two on each side line, where the play begins and farther down, and one deep in the
 * middle. They look at the ball, walk after it, keep out of everybody's way, and tell with their arms what it was: both up for a
 * touchdown or a good kick, crossed over the head for out of bounds, straight out for a pass that fell or a kick that missed. But
 * first they stop: nobody tells anything with his arms while he runs.
 * Pure, worked out once for a show.
 */
final class Referees {

    static final int MEN = 7;
    private static final double STEP = 0.05;
    private static final double FAST = 7.2;
    /** Radians a second. */
    private static final double TURNS = 8;
    /** Nobody comes nearer than this, yards. */
    private static final double ROOM = 2.2;
    /** So far from it one still tells what he saw. */
    private static final double SEES = 26;
    /** Who is farther than this from it when it happens runs up first, so long at most, seconds. */
    private static final double RUNS_UP = 14;
    private static final double IN_TIME = 1.1;
    /** Slower than this a man stands, yards a second. */
    static final double STANDS = 0.5;

    private final float[][] x;
    private final float[][] z;
    private final Ways ways;
    /** While his arms tell something: the way he is drawn, for then he turns to us; else -1. */
    private final byte[][] tells;
    private final byte[][] pose;
    /** The first step of the extra point's scene, and when that begins. */
    private final int next;
    private final double nextAt;

    /** @param last where they stood when the play before was over ({x, z} of each), or null */
    Referees(Play play, Show show, double[][] last) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        x = new float[MEN][n];
        z = new float[MEN][n];
        ways = new Ways(MEN, n);
        tells = new byte[MEN][n];
        pose = new byte[MEN][n];
        Frame f = new Frame();
        double[] run = new double[MEN];
        float[][] legs = new float[MEN][n];
        double[] quick = new double[MEN];
        double[] face = new double[MEN];
        nextAt = show.extraAt() >= 0 ? show.extraAt() : Double.MAX_VALUE;
        next = show.extraAt() >= 0 ? (int) Math.ceil(show.extraAt() / STEP - 1e-6) : n;
        boolean acted = play.kind().acted();
        double[] teller = new double[show.cues().size()];
        java.util.Arrays.fill(teller, -1);
        for (int k = 0; k < n; k++) {
            double t = k * STEP;
            show.at(k == next ? Math.max(t, nextAt) : t, f);
            boolean point = k >= next;
            boolean cut = k == 0 && last == null || k == next;
            int[] says = new int[MEN];
            java.util.Arrays.fill(says, -1);
            for (int c = 0; k > 0 && !cut && c < teller.length; c++) {
                tell(show.cues().get(c), c, k, t, teller, says);
            }
            for (int i = 0; i < MEN; i++) {
                boolean ours = i < Show.OFFICIALS;
                double px = k == 0 && last != null ? last[i][0] : cut ? 0 : x[i][k - 1];
                double pz = k == 0 && last != null ? last[i][1] : cut ? 0 : z[i][k - 1];
                double nx;
                double nz;
                if (ours) {
                    nx = f.officialX[i];
                    nz = f.officialZ[i];
                } else {
                    double[] to = acted ? post(play, i, point, t < show.snapAt() ? play.x0() : f.ballX, f.ballZ) : cut
                            ? post(play, i, false, f.ballX, 0) : new double[]{px, pz};
                    px = cut ? to[0] : px;
                    pz = cut ? to[1] : pz;
                    if (says[i] == Pose.JOY0.ordinal() && acted && t > show.snapAt() && f.holder >= 0 && Math.abs(px - f.x[f.holder]) < 2.8 && Math.abs(pz - f.z[f.holder] - 2) < 11) {
                        says[i] = -1; // he stands before the man of the hour, or right behind him: first out of the picture, then the arms
                    }
                    double dx = to[0] - px;
                    double dz = to[1] - pz;
                    double far = Math.hypot(dx, dz);
                    // He sets out when it is worth it, gets up to speed and slows down again.
                    double fast = cut || says[i] >= 0 || far < (quick[i] > 1 ? 0.6 : 2.2) ? 0 : FAST * Math.min(1, far / 4);
                    quick[i] = cut ? 0 : quick[i] + Math.max(-14 * STEP, Math.min(10 * STEP, fast - quick[i]));
                    double go = Math.min(quick[i] * STEP, far);
                    nx = px + (far > 0 ? dx / far * go : 0);
                    nz = pz + (far > 0 ? dz / far * go : 0);
                    for (int m = 0; acted && m < Show.MEN; m++) { // out of everybody's way
                        double ax = nx - f.x[m];
                        double az = nz - f.z[m];
                        double near = Math.hypot(ax, az);
                        if (m == f.holder && t > show.snapAt() && !cut && Math.abs(ax) < 2.8 && Math.abs(az - 2) < 11 && !(says[i] >= 0 && tells[i][k - 1] >= 0)) {
                            // Seen from the side line he would stand inside the one with the ball: a step along the field.
                            nx += (ax < 0 ? -1 : 1) * Math.min(0.3, (2.8 - Math.abs(ax)) * 0.3);
                            continue;
                        }
                        double room = says[i] >= 0 && tells[i][k - 1] >= 0 ? 1.2 : ROOM; // whose arms are up stands his ground
                        double aside = cut ? room - near : Math.min(0.3, (room - near) * 0.25);
                        if (near < room && i < 6) { // along his side line
                            nx += (ax < 0 ? -1 : 1) * aside;
                        } else if (near < room) {
                            nz += (az < 0 ? -1 : 1) * aside;
                        }
                    }
                }
                double most = FAST * 1.2 * STEP;
                double went = Math.hypot(nx - px, nz - pz);
                if (!ours && !cut && went > most) { // whoever comes at him from everywhere: he is no quicker than a man
                    nx = px + (nx - px) / went * most;
                    nz = pz + (nz - pz) / went * most;
                }
                double speed = cut || k == 0 ? 0 : Math.hypot(nx - px, nz - pz) / STEP;
                run[i] += speed * STEP * Picture.pace(speed);
                legs[i][k] = (float) run[i];
                x[i][k] = (float) nx;
                z[i][k] = (float) nz;
                boolean runs = speed > STANDS;
                double way = ours ? f.officialHeading[i] : runs ? Math.atan2(nz - pz, nx - px) : Math.atan2(f.ballZ - nz, f.ballX - nx);
                // He runs facing his way and turns back to the play when he is there, never at once.
                double turn = Math.IEEEremainder(way - face[i], 2 * Math.PI);
                face[i] += ours || cut || k == 0 ? turn : Math.max(-TURNS * STEP, Math.min(TURNS * STEP, turn * 0.5));
                ways.put(i, k, face[i], face[i]);
                tells[i][k] = -1;
                boolean back = runs && ours && Math.cos(way - Math.atan2(nz - pz, nx - px)) < -0.2; // away from the ball he has put down
                pose[i][k] = (byte) (back ? Pose.back(run[i]) : runs ? Pose.run(run[i]) : !ours ? Pose.STAND : f.officialBody[i] == Body.THROWING ? Pose.THROW
                        : f.officialBody[i] == Body.RISING ? Pose.KNEE : Pose.STAND).ordinal();
                if (says[i] >= 0 && !runs) {
                    arms(i, k, Pose.values()[says[i]]);
                }
            }
        }
        for (int i = 0; i < MEN; i++) {
            for (int k = 0; k < n; k++) { // and in the moment before he sets out his legs move already
                int from = Math.max(k < next ? 0 : next, k - 2);
                int to = Math.min(k < next ? next - 1 : n - 1, k + 2);
                double went = 0;
                for (int s = from + 1; s <= to; s++) {
                    went += Math.hypot(x[i][s] - x[i][s - 1], z[i][s] - z[i][s - 1]);
                }
                if (went > STANDS * STEP * Math.max(1, to - from) && !Pose.values()[pose[i][k]].legs()) {
                    pose[i][k] = (byte) Pose.run(legs[i][k]).ordinal();
                    tells[i][k] = -1;
                }
            }
        }
    }

    /** What their arms shall say about something that happened a moment ago, as soon as they stand; by where they were a step before. */
    private void tell(Cue c, int which, int k, double t, double[] teller, int[] says) {
        double since = t - c.t() - 0.2;
        if (since < 0 || c.t() < nextAt == k >= next) {
            return;
        }
        switch (c.what()) {
            case TOUCHDOWN, GOOD -> {
                for (int i = 0; since < 3.8 && i < MEN; i++) {
                    double far = Math.abs(x[i][k - 1] - c.x());
                    if (far < RUNS_UP || far < SEES && since > IN_TIME) {
                        says[i] = Pose.JOY0.ordinal();
                    }
                }
            }
            case NO_GOOD -> {
                for (int i = 0; since < 2.4 && i < Show.OFFICIALS; i++) {
                    says[i] = Pose.WIDE.ordinal();
                }
            }
            case OUT_OF_BOUNDS, INCOMPLETE -> {
                boolean out = c.what() == Cue.What.OUT_OF_BOUNDS;
                if (teller[which] < 0) { // the nearest one, at the line the one who stands at it
                    double best = Double.MAX_VALUE;
                    for (int i = Show.OFFICIALS; i < MEN; i++) {
                        double far = Math.hypot(x[i][k - 1] - c.x(), z[i][k - 1] - c.z()) + (out && z[i][k - 1] * c.z() < 0 ? 60 : 0);
                        if (far < best) {
                            best = far;
                            teller[which] = i;
                        }
                    }
                }
                if (since < (out ? 3 : 2)) {
                    says[(int) teller[which]] = (out && (int) (since / 0.45) % 2 == 0 ? Pose.CROSS : Pose.WIDE).ordinal();
                }
            }
            default -> {
            }
        }
    }

    /** Arms out are only seen from the front or from behind. */
    private void arms(int man, int k, Pose p) {
        pose[man][k] = (byte) p.ordinal();
        tells[man][k] = (byte) (z[man][k] > 20 ? FootballArt.DIRS * 3 / 4 : FootballArt.DIRS / 4);
    }

    /** Where one of the last five belongs, with the ball at {@code ball}. */
    private static double[] post(Play play, int man, boolean point, double ball, double aside) {
        int way = point ? play.td().way() : play.offense().way();
        double goal = way > 0 ? 100 : 0;
        boolean kick = play.kind() == Play.Kind.KICKOFF && !point;
        boolean posts = point || play.kind() == Play.Kind.FIELD_GOAL;
        double at = point ? goal - 15 * way : ball;
        if (man < 4 && !point && (man == 2 ? -aside : aside) > 14) {
            at -= 5 * way; // who comes along his line has the way free, and he sees where the foot goes out
        }
        double px = switch (man) {
            case 2, 3 -> kick ? play.x0() + (man == 2 ? 20 : 32) * way : at;
            case 4, 5 -> kick ? goal : before(goal, at + (play.kind() == Play.Kind.PUNT ? 36 : man == 4 ? 21 : 18) * way, way);
            default -> kick ? goal + 5 * way : posts ? at - 14 * way : before(goal + 9 * way, at + (play.kind() == Play.Kind.PUNT ? 50 : 28) * way, way);
        };
        if (kick && way * (ball - play.x0()) < 45 && man > 3) { // the ball comes back: they go along
            px = Math.max(Math.min(px, ball + 16), ball - 16);
        }
        double pz = switch (man) {
            case 2, 4 -> -28.4;
            case 3, 5 -> 27;
            default -> posts ? 11 : 6;
        };
        return new double[]{Math.max(-12, Math.min(112, px)), pz};
    }

    /** No farther that way than {@code end}. */
    private static double before(double end, double at, int way) {
        return way > 0 ? Math.min(end, at) : Math.max(end, at);
    }

    /** Never a step into the extra point's scene before everybody else is there, nor one back. */
    private int step(double t) {
        int k = (int) Math.max(0, Math.min(x[0].length - 1, Math.floor(t / STEP + 1e-6)));
        return t >= nextAt ? Math.max(k, next) : Math.min(k, next - 1);
    }

    /** Where they stand when it is over. */
    double[][] end() {
        double[][] out = new double[MEN][];
        for (int i = 0; i < MEN; i++) {
            out[i] = new double[]{x[i][x[i].length - 1], z[i][z[i].length - 1]};
        }
        return out;
    }

    double x(int man, double t) {
        return x[man][step(t)];
    }

    double z(int man, double t) {
        return z[man][step(t)];
    }

    int dir(int man, double t) {
        int k = step(t);
        return tells[man][k] >= 0 ? tells[man][k] : ways.dir(man, k);
    }

    Pose pose(int man, double t) {
        Pose p = Pose.values()[pose[man][step(t)]];
        return p.legs() && t > (pose[man].length - 1) * STEP ? Pose.STAND : p; // it is over: not in the middle of a step
    }
}
