package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

import java.util.Arrays;
import java.util.List;

/**
 * Between two plays: who takes which place in the next line-up, the walk there, and the ball's way. It lies where the play
 * ended until one official has fetched it; he tosses it to the other one, who puts it down where the next play begins.
 */
final class Gather {

    /** Yards a second, when there is time, and the most anybody has to run. */
    private static final double JOG = 6.8;
    private static final double HURRY = 8.6;
    private static final double LONGEST = 9;
    /** So far from his place an official may still be at the snap: he goes on while the play begins. */
    static final double LATE = 5;
    /** The big men stand back so far until the ball is down before them. */
    private static final double BACK = 1.2;

    private Gather() {
    }

    static double x(Side ours, double u) {
        return ours == Side.AWAY ? 100 - u : u;
    }

    static double z(Side ours, double r) {
        return ours == Side.AWAY ? -r : r;
    }

    /**
     * Which man takes each place (0 to 10 the team with the ball). A man stays who he was: he takes a place of his own role
     * again, and the one the play calls by his name when it calls him. Only when his team changes over between having the ball,
     * defending and kicking somebody else comes on, and then whoever is near is taken. The two officials are the last two, and
     * each goes to the side he is nearer to.
     */
    static int[] places(Director to, Side ours, Stance before) {
        int[] man = new int[Drill.ALL];
        int one = Show.MEN;
        int two = one + 1;
        boolean turned = before != null && way(to, ours, before, one, two) + way(to, ours, before, two, one)
                < way(to, ours, before, one, one) + way(to, ours, before, two, two);
        man[one] = turned ? two : one;
        man[two] = turned ? one : two;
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

    private static double way(Director to, Side ours, Stance before, int place, int man) {
        return Math.hypot(before.x[man] - x(ours, to.d.us[place]), before.z[man] - z(ours, to.d.rs[place]));
    }

    private static double cost(Director to, Side ours, Stance before, int place, int man) {
        double dx = before.x[man] - x(ours, to.d.us[place]);
        double dz = before.z[man] - z(ours, to.d.rs[place]);
        double far = dx * dx + dz * dz;
        Role was = before.role[man];
        Role is = to.role[place];
        if (was == null || was.crew() != is.crew()) {
            return far;
        }
        String name = to.cast[place];
        String had = before.named[man];
        double known = name.isEmpty() || had.isEmpty() ? 0 : name.equals(had) ? -4000 : 1500;
        return far + known + (was == is ? 0 : was.build == is.build ? 400 : 3000);
    }

    /** Is he still the same person in his next place? */
    private static boolean same(Role was, Role is) {
        return was == is || was != null && is != null && was.crew() == is.crew() && was.build == is.build;
    }

    /** The names of the men from now on: what this play calls them, else what they were called before. */
    static String[] named(Director to, int[] man, Stance before) {
        String[] out = new String[Show.MEN];
        Arrays.fill(out, "");
        for (int i = 0; i < Show.MEN; i++) {
            out[man[i]] = to.cast[i];
        }
        if (before != null) {
            for (int i = 0; i < Show.MEN; i++) {
                int m = man[i];
                String had = before.named[m];
                if (out[m].isEmpty() && !had.isEmpty() && same(before.role[m], to.role[i])) {
                    boolean another = false; // the play gives that name to somebody else of his team
                    for (int k = i / 11 * 11; k < i / 11 * 11 + 11; k++) {
                        another |= to.cast[k].equals(had);
                    }
                    out[m] = another ? "" : had;
                }
            }
        }
        return out;
    }

    /** Two who stand in each other's way: whoever wants to go on and can't takes a few steps aside, then he tries again. */
    private static final class Jam {
        private final double[] stuck = new double[Drill.ALL];
        private final double[] until = new double[Drill.ALL];
        private final int[] tries = new int[Drill.ALL];

        /** When he has told where he goes, with {@code left} yards to it. */
        void loosen(Drill d, int i, double left, double toU, double toR, double t) {
            if (t < until[i]) {
                int side = (i + tries[i]) % 2 == 0 ? 1 : -1;
                double du = toU - d.u[i];
                double dr = toR - d.r[i];
                d.run(i, d.u[i] - side * dr / left * 6 + du / left * 2, d.r[i] + side * du / left * 6 + dr / left * 2, 5);
                return;
            }
            stuck[i] = left > 1.5 && t > 1 && d.speed(i) < 1 ? stuck[i] + Drill.DT : 0;
            if (stuck[i] > 0.4) {
                stuck[i] = 0;
                tries[i]++;
                until[i] = t + 0.5 + 0.2 * tries[i];
            }
        }
    }

    /** What the two officials do with the ball. */
    private static final class Toss {
        final Director to;
        final double ballU;
        final double ballR;
        final double spotU;
        final double spotR;
        /** The one who fetches it, and the one who puts it down (the same one when it is not far). */
        final int fetches;
        final int spots;
        double picked = Double.NaN;
        double thrown = Double.NaN;
        double there = Double.NaN;
        double down = Double.NaN;
        private final Jam jam = new Jam();

        Toss(Drill d, Director to, double ballU, double ballR) {
            this.to = to;
            this.ballU = ballU;
            this.ballR = ballR;
            Drill.Balls ball = to.ballTrack();
            this.spotU = ball.u()[0];
            this.spotR = ball.r()[0];
            int a = Drill.MEN;
            int b = a + 1;
            double carry = Math.hypot(ballU - spotU, ballR - spotR);
            boolean first = far(d, a, ballU, ballR) + 0.6 * far(d, b, spotU, spotR) < far(d, b, ballU, ballR) + 0.6 * far(d, a, spotU, spotR);
            fetches = first ? a : b;
            spots = carry < 3.5 ? fetches : first ? b : a;
        }

        private static double far(Drill d, int i, double u, double r) {
            return Math.hypot(d.u[i] - u, d.r[i] - r);
        }

        void steer(Drill d, int i, double t) {
            go(d, i, t);
            d.around(i);
        }

        private void go(Drill d, int i, double t) {
            d.give(i, 0.5);
            if (i == fetches && Double.isNaN(picked)) {
                d.run(i, ballU, ballR, HURRY);
                d.look(i, ballU, ballR);
                if (far(d, i, ballU, ballR) < 1.7) {
                    picked = t;
                    d.leg(Drill.Ball.HELD, i, 0, 0, 0, 0, "");
                }
                return;
            }
            if (i == spots && Double.isNaN(down)) {
                // Beside the spot, on the side he comes from.
                double side = d.u[i] < spotU ? -1 : 1;
                d.run(i, spotU + side * 0.9, spotR, HURRY);
                if (fetches != spots && (!Double.isNaN(picked) || far(d, i, spotU, spotR) < 2.5)) {
                    d.look(i, d.ballU(), d.ballR());
                }
                boolean near = far(d, i, spotU, spotR) < 1.7;
                boolean has = fetches == spots ? !Double.isNaN(picked) && t > picked + 0.25 : !Double.isNaN(there) && t > there + 0.15;
                if (has && (near || t > 6)) {
                    down = t;
                    d.leg(Drill.Ball.DOWN, -1, spotU, spotR, 0.15, 0, "");
                }
                return;
            }
            if (i == fetches && Double.isNaN(thrown) && fetches != spots) {
                d.stop(i);
                d.look(i, d.u[spots], d.r[spots]);
                boolean stands = d.speed(i) < 0.5;
                d.pushOff(i, 22);
                d.body[i] = stands ? Body.THROWING : null;
                double fly = Math.max(0.4, Math.max(far(d, i, spotU, spotR), d.apart(i, spots)) / 19);
                // Not before the other one can be there when it comes down.
                if (stands && t > picked + 0.45 && (far(d, spots, spotU, spotR) - 1.2) / 7.5 < fly || t > picked + 2.5) {
                    thrown = t;
                    d.mark(Cue.What.TOSS, i, d.u[i], d.r[i]);
                    d.leg(Drill.Ball.FLY, spots, 0, 0, 0, Math.max(0.6, 2.2 * fly * fly), "");
                    d.at(t + fly, () -> {
                        there = d.t;
                        d.leg(Drill.Ball.HELD, spots, 0, 0, 0, 0, "");
                    });
                }
                return;
            }
            // Done: to where he stands in the next play.
            d.run(i, to.d.us[i], to.d.rs[i], 7.6);
            jam.loosen(d, i, Math.max(0.1, far(d, i, to.d.us[i], to.d.rs[i])), to.d.us[i], to.d.rs[i], t);
            if (far(d, i, to.d.us[i], to.d.rs[i]) < 1.5) {
                d.look(i, spotU, spotR);
            }
        }
    }

    /** Everybody goes to his place around everybody else; null when somebody can't find his way in time. */
    static Show.Act jog(Stance before, Director to, int[] man, Side ours, double farthest, String[] named, List<Cue> cues) {
        Drill d = new Drill();
        Arrays.fill(d.shy, true);
        double time = Math.max(2.6, Math.min(LONGEST - 2, farthest / JOG + 0.6));
        for (int i = 0; i < Drill.ALL; i++) {
            int m = man[i];
            d.u[i] = x(ours, before.x[m]);
            d.r[i] = z(ours, before.z[m]);
            d.face[i] = before.heading[m] - (ours == Side.AWAY ? Math.PI : 0);
        }
        Toss toss = new Toss(d, to, x(ours, before.ballX), z(ours, before.ballZ));
        for (int i = Show.MEN; i < Drill.ALL; i++) {
            d.move[i] = toss::steer;
        }
        Jam jam = new Jam();
        for (int i = 0; i < Show.MEN; i++) {
            double gu = to.d.us[i];
            double gr = to.d.rs[i];
            double last = to.d.faces[i];
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            double speed = Math.min(HURRY, Math.max(2.4, far / Math.max(0.5, time - 0.9)));
            double wait = Math.min(0.45, (i * 7 % 11) * 0.06);
            boolean close = Math.hypot(gu - toss.spotU, gr - toss.spotR) < 3.2;
            double back = !close ? 0 : gu < toss.spotU ? -BACK : BACK;
            d.move[i] = (dr, k, t) -> {
                if (t < wait) {
                    dr.stop(k);
                    return;
                }
                double off = Double.isNaN(toss.down) ? back : 0;
                double left = Math.hypot(gu + off - dr.u[k], gr - dr.r[k]);
                dr.run(k, gu + off, gr, speed);
                jam.loosen(dr, k, Math.max(0.1, left), gu + off, gr, t);
                if (left < 1.2) {
                    dr.look(k, dr.u[k] + 5 * Math.cos(last), dr.r[k] + 5 * Math.sin(last));
                    if (left < 0.12 && t > toss.down + 0.2 + wait && to.d.bodies[k] == Body.SET.ordinal()) {
                        dr.body[k] = Body.SET; // the ball is there: down into his stance
                    }
                } else {
                    dr.around(k);
                    dr.give(k, 0.5);
                }
            };
        }
        Drill.Balls ball = to.ballTrack();
        d.leg(Drill.Ball.STILL, -1, toss.ballU, toss.ballR, before.ballY, 0, "");
        d.over = LONGEST + 1;
        // Over as soon as all are there.
        d.at(1, () -> done(d, to, toss));
        d.play(true);
        int n = d.steps;
        int last = (n - 1) * Drill.ALL;
        double worst = 0;
        for (int i = 0; i < Drill.ALL; i++) {
            double off = Math.hypot(d.us[last + i] - to.d.us[i], d.rs[last + i] - to.d.rs[i]);
            worst = Math.max(worst, i < Show.MEN ? off : off - LATE);
        }
        if (worst > 0.3 || Double.isNaN(toss.down)) {
            return null;
        }
        // The last bit exactly onto their places.
        int ease = Math.min(n - 1, 12);
        float[] offU = new float[Drill.ALL];
        float[] offR = new float[Drill.ALL];
        for (int i = 0; i < Show.MEN; i++) {
            offU[i] = to.d.us[i] - d.us[last + i];
            offR[i] = to.d.rs[i] - d.rs[last + i];
        }
        float[] px = new float[n * Drill.ALL];
        float[] pz = new float[n * Drill.ALL];
        float[] heading = new float[n * Drill.ALL];
        float[] head = new float[n * Drill.ALL];
        byte[] body = new byte[n * Drill.ALL];
        Role[] role = new Role[Show.MEN];
        int[] place = new int[Show.MEN];
        for (int i = 0; i < Drill.ALL; i++) {
            int m = man[i];
            if (i < Show.MEN) {
                role[m] = to.role[i];
                place[m] = i % 11;
            }
            // The same turn the act after it begins with, so that nobody spins round between the two.
            double turns = Math.rint((to.d.faces[i] - d.faces[last + i]) / (2 * Math.PI)) * 2 * Math.PI;
            for (int k = 0; k < n; k++) {
                int at = k * Drill.ALL;
                float s = Math.max(0, (k - (n - 1 - ease)) / (float) ease);
                px[at + m] = (float) x(ours, d.us[at + i] + offU[i] * s);
                pz[at + m] = (float) z(ours, d.rs[at + i] + offR[i] * s);
                heading[at + m] = (float) (d.faces[at + i] + turns + (ours == Side.AWAY ? Math.PI : 0));
                head[at + m] = (float) (d.heads[at + i] + turns + (ours == Side.AWAY ? Math.PI : 0));
                body[at + m] = d.bodies[at + i];
            }
        }
        for (Drill.Mark m : d.marks) {
            cues.add(new Cue(m.t(), m.what(), -1, x(ours, m.u()), z(ours, m.r())));
        }
        Drill.Balls seen = d.ball();
        float[] bx = new float[n];
        float[] bz = new float[n];
        byte[] holder = new byte[n];
        for (int k = 0; k < n; k++) {
            bx[k] = (float) x(ours, seen.u()[k]);
            bz[k] = (float) z(ours, seen.r()[k]);
            holder[k] = seen.holder()[k] < 0 ? -1 : (byte) man[seen.holder()[k]];
        }
        return new Show.Act(0, n, px, pz, heading, head, body, role, place, named, new Drill.Balls(bx, bz, seen.h(), holder, seen.name()));
    }

    private static void done(Drill d, Director to, Toss toss) {
        double worst = Double.isNaN(toss.down) || d.t < toss.down + 0.4 ? 9 : 0;
        for (int i = 0; i < Drill.ALL; i++) {
            double off = Math.hypot(d.u[i] - to.d.us[i], d.r[i] - to.d.rs[i]);
            worst = Math.max(worst, i < Show.MEN ? off : off - LATE);
        }
        if (worst < 0.12) {
            d.over = d.t;
        } else {
            d.at(d.t + Drill.DT, () -> done(d, to, toss));
        }
    }
}
