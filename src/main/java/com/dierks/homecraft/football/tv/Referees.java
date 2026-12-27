package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;

/**
 * Four men in stripes, only to look at: one behind the offense, one on each side line, one deep down the field. They look at
 * the ball, walk after it, keep out of everybody's way, and put both arms up when it is a touchdown or a good kick. Pure,
 * worked out once for a show.
 */
final class Referees {

    static final int MEN = 4;
    private static final double STEP = 0.05;
    private static final double FAST = 6.5;
    /** Nobody comes nearer than this, yards. */
    private static final double ROOM = 2.2;

    private final float[][] x;
    private final float[][] z;
    private final byte[][] dir;
    private final byte[][] pose;
    /** The first step of the extra point's scene, and when that begins. */
    private final int next;
    private final double nextAt;

    Referees(Play play, Show show) {
        int n = (int) Math.ceil(show.length() / STEP) + 1;
        x = new float[MEN][n];
        z = new float[MEN][n];
        dir = new byte[MEN][n];
        pose = new byte[MEN][n];
        Frame f = new Frame();
        double[] run = new double[MEN];
        nextAt = show.extraAt() >= 0 ? show.extraAt() : Double.MAX_VALUE;
        next = show.extraAt() >= 0 ? (int) Math.ceil(show.extraAt() / STEP - 1e-6) : n;
        for (int k = 0; k < n; k++) {
            double t = k * STEP;
            show.at(k == next ? Math.max(t, nextAt) : t, f);
            boolean point = k >= next;
            boolean cut = k == 0 || k == next;
            boolean up = arms(show, t);
            for (int i = 0; i < MEN; i++) {
                double[] to = post(play, i, point, t < show.snapAt() ? play.x0() : f.ballX);
                double px = cut ? to[0] : x[i][k - 1];
                double pz = cut ? to[1] : z[i][k - 1];
                double dx = to[0] - px;
                double dz = to[1] - pz;
                double far = Math.hypot(dx, dz);
                double go = cut ? 0 : Math.min(far > 1 ? FAST * STEP * Math.min(1, far / 4) : 0, far);
                double nx = px + (far > 0 ? dx / far * go : 0);
                double nz = pz + (far > 0 ? dz / far * go : 0);
                for (int m = 0; m < Show.MEN; m++) { // out of everybody's way
                    double ax = nx - f.x[m];
                    double az = nz - f.z[m];
                    double near = Math.hypot(ax, az);
                    if (near < ROOM) {
                        nz += (az < 0 ? -1 : 1) * (ROOM - near) * (cut ? 1 : 0.25);
                    }
                }
                double speed = cut ? 0 : Math.hypot(nx - px, nz - pz) / STEP;
                run[i] += speed * STEP;
                x[i][k] = (float) nx;
                z[i][k] = (float) nz;
                boolean runs = speed > 1.6;
                double way = runs ? Math.atan2(nz - pz, nx - px) : Math.atan2(f.ballZ - nz, f.ballX - nx);
                dir[i][k] = (byte) Math.floorMod((int) Math.round(way / (2 * Math.PI) * FootballArt.DIRS), FootballArt.DIRS);
                boolean sees = up && Math.abs(nx - f.ballX) < 22;
                pose[i][k] = (byte) (sees ? Pose.JOY0 : runs ? Pose.values()[Pose.RUN0.ordinal() + Math.floorMod((int) (run[i] / 0.9), 4)] : Pose.STAND).ordinal();
            }
        }
    }

    /** Where one of them belongs, with the ball at {@code ball}. */
    private static double[] post(Play play, int man, boolean point, double ball) {
        int way = point ? play.td().way() : play.offense().way();
        double goal = way > 0 ? 100 : 0;
        boolean kick = play.kind() == Play.Kind.KICKOFF && !point;
        boolean posts = point || play.kind() == Play.Kind.FIELD_GOAL;
        double at = point ? goal - 15 * way : ball;
        double px = switch (man) {
            case 0 -> posts ? goal + 11.5 * way : kick ? play.x0() + 57 * way : at - 12 * way;
            case 3 -> posts ? goal + 11.5 * way : kick ? play.x0() - 6 * way : at + 24 * way;
            default -> kick ? play.x0() + (man == 1 ? 20 : 32) * way : at;
        };
        if (kick && way * (ball - play.x0()) < 45) { // the ball comes back: all go along
            px = man == 0 ? Math.max(Math.min(px, ball + 14), ball - 14) : px;
        }
        double pz = switch (man) {
            case 0 -> posts ? -6 : -14;
            case 1 -> -28.4;
            case 2 -> 27;
            default -> posts ? 6 : 15;
        };
        return new double[]{Math.max(-12, Math.min(112, px)), pz};
    }

    private static boolean arms(Show show, double t) {
        for (Cue c : show.cues()) {
            if ((c.what() == Cue.What.TOUCHDOWN || c.what() == Cue.What.GOOD) && t >= c.t() + 0.2 && t < c.t() + 4) {
                return true;
            }
        }
        return false;
    }

    /** Never a step into the extra point's scene before everybody else is there, nor one back. */
    private int step(double t) {
        int k = (int) Math.max(0, Math.min(x[0].length - 1, Math.floor(t / STEP + 1e-6)));
        return t >= nextAt ? Math.max(k, next) : Math.min(k, next - 1);
    }

    double x(int man, double t) {
        return x[man][step(t)];
    }

    double z(int man, double t) {
        return z[man][step(t)];
    }

    int dir(int man, double t) {
        return dir[man][step(t)];
    }

    Pose pose(int man, double t) {
        return Pose.values()[pose[man][step(t)]];
    }
}
