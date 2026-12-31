package com.dierks.homecraft.football.show;

import java.util.Arrays;
import java.util.Random;

/**
 * While everybody waits for a play nobody knows yet: the huddle stays together, the others stroll about where they stand, a few
 * steps now and then, one after the other. Nobody comes too near to anybody.
 */
final class Between {

    /** Yards a second, and how far from his place one goes. */
    private static final double STROLLS = 1.7;
    private static final double AROUND = 2.6;
    /** So near to where somebody else stands or goes nobody goes. */
    private static final double ROOM = 1.9;
    /** Seconds he stands between two walks: so long at least, and up to so much more. */
    private static final double STANDS = 2.5;
    private static final double MORE = 7;

    private Between() {
    }

    /** The same scene, going on for so many seconds after its end. */
    static Show.Act linger(Show.Act walk, double seconds, long seed) {
        Random chance = new Random(seed);
        int all = Drill.ALL;
        int n = walk.steps();
        int steps = n + (int) Math.round(seconds / Drill.DT);
        float[] x = Arrays.copyOf(walk.x(), steps * all);
        float[] z = Arrays.copyOf(walk.z(), steps * all);
        float[] heading = Arrays.copyOf(walk.heading(), steps * all);
        float[] head = Arrays.copyOf(walk.head(), steps * all);
        byte[] body = Arrays.copyOf(walk.body(), steps * all);
        int last = (n - 1) * all;
        double[] toX = new double[Show.MEN];
        double[] toZ = new double[Show.MEN];
        double[] rests = new double[Show.MEN];
        boolean[] free = new boolean[Show.MEN];
        for (int i = 0; i < Show.MEN; i++) {
            toX[i] = x[last + i];
            toZ[i] = z[last + i];
            rests[i] = 0.5 + MORE * chance.nextDouble();
            double near = 99;
            for (int k = i / 11 * 11; k < i / 11 * 11 + 11; k++) {
                near = k == i ? near : Math.min(near, Math.hypot(x[last + k] - toX[i], z[last + k] - toZ[i]));
            }
            free[i] = near > 1.6; // who stands in the huddle stays in it
        }
        Drill.Balls was = walk.ball();
        double ballX = was.u()[n - 1];
        double ballZ = was.r()[n - 1];
        for (int k = n; k < steps; k++) {
            int at = k * all;
            for (int i = 0; i < all; i++) {
                int now = at + i;
                int then = now - all;
                body[now] = (byte) Body.STANDING.ordinal();
                x[now] = x[then];
                z[now] = z[then];
                double face = heading[then];
                if (i < Show.MEN && free[i]) {
                    double dx = toX[i] - x[then];
                    double dz = toZ[i] - z[then];
                    double left = Math.hypot(dx, dz);
                    if (left > STROLLS * Drill.DT) {
                        x[now] += (float) (dx / left * STROLLS * Drill.DT);
                        z[now] += (float) (dz / left * STROLLS * Drill.DT);
                        face = Math.atan2(dz, dx);
                    } else {
                        face = Math.atan2(ballZ - z[now], ballX - x[now]);
                        rests[i] -= Drill.DT;
                        if (rests[i] <= 0) {
                            rests[i] = STANDS + MORE * chance.nextDouble();
                            goes(i, walk, last, x, z, at, toX, toZ, ballX, ballZ, chance);
                        }
                    }
                }
                double turn = Math.IEEEremainder(face - heading[then], 2 * Math.PI);
                heading[now] = (float) (heading[then] + Math.max(-0.18, Math.min(0.18, turn)));
                head[now] = heading[now];
            }
        }
        float[] u = Arrays.copyOf(was.u(), steps);
        float[] r = Arrays.copyOf(was.r(), steps);
        float[] h = Arrays.copyOf(was.h(), steps);
        byte[] holder = Arrays.copyOf(was.holder(), steps);
        String[] name = Arrays.copyOf(was.name(), steps);
        Arrays.fill(u, n, steps, u[n - 1]);
        Arrays.fill(r, n, steps, r[n - 1]);
        Arrays.fill(h, n, steps, h[n - 1]);
        Arrays.fill(holder, n, steps, holder[n - 1]);
        Arrays.fill(name, n, steps, name[n - 1]);
        return new Show.Act(walk.from(), steps, x, z, heading, head, body, walk.role(), walk.place(), walk.named(), new Drill.Balls(u, r, h, holder, name));
    }

    /** Somewhere near his place, but not where somebody else is or goes, nor through him, nor over the line of the ball. */
    private static void goes(int i, Show.Act walk, int last, float[] x, float[] z, int at, double[] toX, double[] toZ, double ballX, double ballZ, Random chance) {
        for (int look = 0; look < 6; look++) {
            double angle = chance.nextDouble() * 2 * Math.PI;
            double far = AROUND * (0.4 + 0.6 * chance.nextDouble());
            double tx = walk.x()[last + i] + far * Math.cos(angle);
            double tz = walk.z()[last + i] + far * Math.sin(angle);
            if (Math.abs(tz) > 25 || (tx - ballX) * (walk.x()[last + i] - ballX) < 0 || Math.hypot(tx - ballX, tz - ballZ) < 2) {
                continue;
            }
            boolean free = true;
            for (int k = 0; k < Drill.ALL && free; k++) {
                if (k == i) {
                    continue;
                }
                double kx = k < Show.MEN ? toX[k] : x[at - Drill.ALL + k];
                double kz = k < Show.MEN ? toZ[k] : z[at - Drill.ALL + k];
                free = apart(x[at + i], z[at + i], tx, tz, kx, kz) > ROOM * 0.75 && Math.hypot(tx - kx, tz - kz) > ROOM
                        && apart(x[at + i], z[at + i], tx, tz, x[at - Drill.ALL + k], z[at - Drill.ALL + k]) > ROOM * 0.75;
            }
            if (free) {
                toX[i] = tx;
                toZ[i] = tz;
                return;
            }
        }
    }

    /** How near that way comes to a point. */
    private static double apart(double ax, double az, double bx, double bz, double px, double pz) {
        double dx = bx - ax;
        double dz = bz - az;
        double all = dx * dx + dz * dz;
        double s = all < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / all));
        return Math.hypot(ax + s * dx - px, az + s * dz - pz);
    }
}
