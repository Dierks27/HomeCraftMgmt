package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

/** Between two plays: who takes which place in the next line-up, and the jog there. */
final class Gather {

    /** Yards a second, when there is time. */
    private static final double JOG = 5.0;
    private static final double LONGEST = 5.5;

    private Gather() {
    }

    static double x(Side ours, double u) {
        return ours == Side.AWAY ? 100 - u : u;
    }

    static double z(Side ours, double r) {
        return ours == Side.AWAY ? -r : r;
    }

    /**
     * Which man takes each place (0 to 10 the team with the ball): whoever is near and played something of the kind, so that
     * the big men stay in the line and nobody runs across the whole field for nothing.
     */
    static int[] places(Director to, Side ours, Stance before) {
        int[] man = new int[Show.MEN];
        for (int team = 0; team < 2; team++) {
            boolean home = team == 0 == (ours != Side.AWAY);
            for (int k = 0; k < 11; k++) {
                man[team * 11 + k] = (home ? 0 : 11) + k;
            }
            if (before == null) {
                continue;
            }
            for (int round = 0, better = 1; round < 40 && better > 0; round++) {
                better = 0;
                for (int a = team * 11; a < team * 11 + 11; a++) {
                    for (int b = a + 1; b < team * 11 + 11; b++) {
                        double now = cost(to, ours, before, a, man[a]) + cost(to, ours, before, b, man[b]);
                        double swapped = cost(to, ours, before, a, man[b]) + cost(to, ours, before, b, man[a]);
                        if (swapped < now - 1e-6) {
                            int m = man[a];
                            man[a] = man[b];
                            man[b] = m;
                            better++;
                        }
                    }
                }
            }
        }
        return man;
    }

    private static double cost(Director to, Side ours, Stance before, int place, int man) {
        double dx = before.x[man] - x(ours, to.d.us[place]);
        double dz = before.z[man] - z(ours, to.d.rs[place]);
        double far = dx * dx + dz * dz;
        Role was = before.role[man];
        return was == null || was == to.role[place] ? far : far + (was.build == to.role[place].build ? 15 : 60);
    }

    /** Everybody jogs to his place around everybody else; null when somebody can't find his way in time. */
    static Show.Act jog(Stance before, Director to, int[] man, Side ours, double farthest) {
        Drill d = new Drill();
        double time = Math.max(1.0, Math.min(LONGEST, farthest / JOG + 0.6));
        for (int i = 0; i < Show.MEN; i++) {
            int m = man[i];
            d.u[i] = x(ours, before.x[m]);
            d.r[i] = z(ours, before.z[m]);
            d.face[i] = before.heading[m] - (ours == Side.AWAY ? Math.PI : 0);
            double gu = to.d.us[i];
            double gr = to.d.rs[i];
            double last = to.d.faces[i];
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            double speed = Math.min(8.5, Math.max(2.4, far / Math.max(0.5, time - 0.9)));
            double wait = Math.min(0.35, (i * 7 % 11) * 0.05);
            d.move[i] = (dr, k, t) -> {
                if (t < wait) {
                    dr.stop(k);
                    return;
                }
                dr.run(k, gu, gr, speed);
                if (Math.hypot(gu - dr.u[k], gr - dr.r[k]) < 1) {
                    dr.look(k, dr.u[k] + 5 * Math.cos(last), dr.r[k] + 5 * Math.sin(last));
                }
            };
        }
        Drill.Balls ball = to.ballTrack();
        d.leg(Drill.Ball.STILL, -1, x(ours, before.ballX), z(ours, before.ballZ), before.ballY, 0, "");
        d.at(0.1, () -> d.leg(Drill.Ball.SLIDE, -1, ball.u()[0], ball.r()[0], 0.15, 0, ""));
        d.over = LONGEST + 1;
        // Over as soon as all are there.
        d.at(time, () -> done(d, to));
        d.play();
        int n = d.steps;
        int last = (n - 1) * Show.MEN;
        double worst = 0;
        for (int i = 0; i < Show.MEN; i++) {
            worst = Math.max(worst, Math.hypot(d.us[last + i] - to.d.us[i], d.rs[last + i] - to.d.rs[i]));
        }
        if (worst > 0.3) {
            return null;
        }
        // The last bit exactly onto their places.
        int ease = Math.min(n - 1, 12);
        float[] offU = new float[Show.MEN];
        float[] offR = new float[Show.MEN];
        for (int i = 0; i < Show.MEN; i++) {
            offU[i] = to.d.us[i] - d.us[last + i];
            offR[i] = to.d.rs[i] - d.rs[last + i];
        }
        float[] px = new float[n * Show.MEN];
        float[] pz = new float[n * Show.MEN];
        float[] heading = new float[n * Show.MEN];
        byte[] body = new byte[n * Show.MEN];
        Role[] role = new Role[Show.MEN];
        for (int i = 0; i < Show.MEN; i++) {
            int m = man[i];
            role[m] = to.role[i];
            // The same turn the act after it begins with, so that nobody spins round between the two.
            double turns = Math.rint((to.d.faces[i] - d.faces[last + i]) / (2 * Math.PI)) * 2 * Math.PI;
            for (int k = 0; k < n; k++) {
                int at = k * Show.MEN;
                float s = Math.max(0, (k - (n - 1 - ease)) / (float) ease);
                px[at + m] = (float) x(ours, d.us[at + i] + offU[i] * s);
                pz[at + m] = (float) z(ours, d.rs[at + i] + offR[i] * s);
                heading[at + m] = (float) (d.faces[at + i] + turns + (ours == Side.AWAY ? Math.PI : 0));
                body[at + m] = d.bodies[at + i];
            }
        }
        for (int k = n - 1 - ease; k < n; k++) { // pushed into each other by that last bit? Then rather a cut
            for (int i = 0; i < Show.MEN; i++) {
                for (int j = 0; j < i; j++) {
                    if (Math.hypot(px[k * Show.MEN + i] - px[k * Show.MEN + j], pz[k * Show.MEN + i] - pz[k * Show.MEN + j]) < Show.BODY + 0.01) {
                        return null;
                    }
                }
            }
        }
        Drill.Balls seen = d.ball();
        float[] bx = new float[n];
        float[] bz = new float[n];
        for (int k = 0; k < n; k++) {
            bx[k] = (float) x(ours, seen.u()[k]);
            bz[k] = (float) z(ours, seen.r()[k]);
        }
        return new Show.Act(0, n, px, pz, heading, body, role, new Drill.Balls(bx, bz, seen.h(), seen.holder(), seen.name()));
    }

    private static void done(Drill d, Director to) {
        double worst = 0;
        for (int i = 0; i < Show.MEN; i++) {
            worst = Math.max(worst, Math.hypot(d.u[i] - to.d.us[i], d.r[i] - to.d.rs[i]));
        }
        if (worst < 0.12) {
            d.over = d.t;
        } else {
            d.at(d.t + Drill.DT, () -> done(d, to));
        }
    }
}
