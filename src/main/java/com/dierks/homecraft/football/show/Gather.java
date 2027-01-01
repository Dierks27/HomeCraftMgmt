package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play.Side;

import java.util.Arrays;
import java.util.List;

/**
 * Between two plays, one thing after the other: an official fetches the ball and puts it down where the next play begins, while
 * the team that has it comes together in its huddle and the other one waits on its own side. They clap, break the huddle and
 * walk to the line; and when the last man is set nobody moves for a while before the ball is snapped. Also who takes which
 * place in the next line-up.
 */
final class Gather {

    /** Yards a second, when there is time, and the most anybody has to run. */
    private static final double JOG = 6.8;
    private static final double HURRY = 8.6;
    private static final double LONGEST = 14;
    /** So long they take to come together at the most when the next play is not known yet, seconds. */
    private static final double STROLL = 10;
    /** So far from his place an official may still be at the snap: he goes on while the play begins. */
    static final double LATE = 5;
    /** The big men stand back so far until the ball is down before them, when there is no huddle; and who comes on for a kick. */
    private static final double BACK = 1.9;
    private static final double COMES_ON = 2.8;
    /** So far behind the ball the huddle is, and so wide: from its middle to each man's. */
    private static final double HUDDLE = 8.4;
    private static final double RING = 2.65;
    /** So long an official kneels over the ball to put it down, and so long they clap before they break. */
    private static final double KNEELS = 0.55;
    private static final double CLAPS = 0.5;
    /** The huddle is to be seen for a moment before that, seconds. */
    private static final double SEEN = 0.35;
    /** Yards a second to the line: a big man, and one who has it far. */
    private static final double WALK = 3.2;
    private static final double TROT = 7;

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
        private double kneels = Double.NaN;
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
            spots = carry < CARRIES ? fetches : first ? b : a;
        }

        /** It lies there already. */
        void lies() {
            picked = 0;
            down = 0;
        }

        /** So far one carries it himself: nobody throws a ball about when he can put it down. */
        private static final double CARRIES = 13;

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
                d.run(i, ballU, ballR, 7.4);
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
                d.run(i, spotU + side * 0.9, spotR, fetches == spots ? 6.2 : HURRY);
                if (fetches != spots && (!Double.isNaN(picked) || far(d, i, spotU, spotR) < 2.5)) {
                    d.look(i, d.ballU(), d.ballR());
                }
                boolean near = far(d, i, spotU, spotR) < 1.3;
                boolean has = fetches == spots ? !Double.isNaN(picked) && t > picked + 0.25 : !Double.isNaN(there) && t > there + 0.15;
                if (has && (near || t > 8)) {
                    // Down on one knee with it, and not a hurried drop.
                    d.stop(i);
                    d.pushOff(i, 22);
                    d.look(i, spotU, spotR);
                    if (d.speed(i) < 0.5 && Double.isNaN(kneels)) {
                        kneels = t;
                    }
                    if (t > kneels) {
                        d.body[i] = Body.RISING;
                    }
                    if (t > kneels + 0.3) {
                        down = t;
                        d.leg(Drill.Ball.DOWN, -1, spotU, spotR, 0.15, 0, "");
                    }
                }
                return;
            }
            if (i == spots && t < down + KNEELS - 0.3) {
                d.stop(i);
                d.look(i, spotU, spotR);
                d.body[i] = Body.RISING;
                return;
            }
            if (i == spots && t < down + 1.3) {
                // Two steps back from it, and only then he turns and goes.
                d.run(i, to.d.us[i], to.d.rs[i], 2);
                d.look(i, spotU, spotR);
                d.facing(i, 2.4);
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
            d.run(i, to.d.us[i], to.d.rs[i], 6.4);
            jam.loosen(d, i, Math.max(0.1, far(d, i, to.d.us[i], to.d.rs[i])), to.d.us[i], to.d.rs[i], t);
            if (far(d, i, to.d.us[i], to.d.rs[i]) < 1.5) {
                d.look(i, spotU, spotR);
            }
        }
    }

    /** How they come to the line. */
    enum Way {
        /** Out of a huddle. */
        HUDDLE,
        /** For a kick or an extra point: from the side, each to his own place. */
        ON,
        /** No time for a huddle. */
        HURRY,
        /** To the huddle, and there they wait for a play that nobody knows yet. */
        WAIT
    }

    /**
     * What was made of it: the scene, and when they break the huddle in it. From there on the ball lies at its spot; whoever
     * shows a play alone, or once more, begins there.
     */
    record Walk(Show.Act act, double breaks) {
    }

    /** Where everybody is while the ball is brought; the men of the huddle stand in it in the order they go out of it. */
    private static void meet(Director to, Way way, double spotU, double spotR, double[] gu, double[] gr) {
        Drill l = to.d;
        for (int i = 0; i < Show.MEN; i++) {
            boolean ours = i < 11;
            double back = switch (way) {
                case ON -> COMES_ON;
                case HURRY -> Math.hypot(l.us[i] - spotU, l.rs[i] - spotR) < 5 ? BACK : 0;
                default -> l.big[i] ? BACK : 1;
            };
            gu[i] = Math.max(Drill.BACK, Math.min(Drill.FRONT, l.us[i] + (ours ? -back : back)));
            gr[i] = l.rs[i];
        }
        if (way == Way.ON || way == Way.HURRY) {
            return;
        }
        double hu = Math.max(-7, spotU - HUDDLE);
        Integer[] order = new Integer[11];
        double[] angle = new double[11];
        for (int i = 0; i < 11; i++) {
            order[i] = i;
            angle[i] = Math.atan2(l.rs[i] - spotR, l.us[i] - hu);
        }
        Arrays.sort(order, (a, b) -> Double.compare(angle[a], angle[b]));
        double turn = 0;
        for (int k = 0; k < 11; k++) {
            turn += angle[order[k]] - (k - 5) * 2 * Math.PI / 11;
        }
        for (int k = 0; k < 11; k++) {
            double at = turn / 11 + (k - 5) * 2 * Math.PI / 11;
            gu[order[k]] = hu + RING * Math.cos(at);
            gr[order[k]] = spotR + RING * Math.sin(at);
        }
    }

    /**
     * To the line-up around everybody else; null when somebody can't find his way in time.
     *
     * @param before where they stood, or null: then the picture is cut, the ball lies there already and they are in their
     *               huddle (or a few steps from the line)
     * @param still  so long nobody moves in the end, when all are set
     */
    static Walk walk(Stance before, Director to, int[] man, Side ours, Way way, double still, String[] named, List<Cue> cues) {
        Drill d = new Drill();
        Arrays.fill(d.shy, true);
        Drill.Balls ball = to.ballTrack();
        double spotU = ball.u()[0];
        double spotR = ball.r()[0];
        double[] mu = new double[Show.MEN];
        double[] mr = new double[Show.MEN];
        meet(to, way, spotU, spotR, mu, mr);
        double hu = Math.max(-7, spotU - HUDDLE);
        boolean huddle = way == Way.HUDDLE || way == Way.WAIT;
        double farthest = 0;
        for (int i = 0; i < Drill.ALL; i++) {
            if (before == null) {
                d.u[i] = i < Show.MEN ? mu[i] : to.d.us[i];
                d.r[i] = i < Show.MEN ? mr[i] : to.d.rs[i];
                d.face[i] = huddle && i < 11 ? Math.atan2(spotR - d.r[i], hu - d.u[i]) : to.d.faces[i];
                continue;
            }
            int m = man[i];
            d.u[i] = x(ours, before.x[m]);
            d.r[i] = z(ours, before.z[m]);
            d.face[i] = before.heading[m] - (ours == Side.AWAY ? Math.PI : 0);
            farthest = i < Show.MEN ? Math.max(farthest, Math.hypot(mu[i] - d.u[i], mr[i] - d.r[i])) : farthest;
        }
        // Nobody waits for them yet: they walk.
        double time = way == Way.WAIT ? Math.max(3, Math.min(STROLL, farthest / WALK + 1)) : Math.max(2.2, Math.min(7, farthest / JOG + 0.6));
        Toss toss = new Toss(d, to, before == null ? spotU : x(ours, before.ballX), before == null ? spotR : z(ours, before.ballZ));
        if (before == null) {
            toss.lies();
            d.spread();
        } else if (before.holder < 0 && before.ballY < 0.4 && Math.hypot(toss.ballU - spotU, toss.ballR - spotR) < 0.3) {
            toss.lies(); // they have waited for this play: it was put down there already
            double off = 0;
            for (int i = 0; i < Show.MEN; i++) {
                off = Math.max(off, Math.hypot(to.d.us[i] - d.u[i], to.d.rs[i] - d.r[i]));
            }
            for (int i = 0; i < Show.MEN && way == Way.ON && off < 4; i++) { // and lined up for the kick
                mu[i] = to.d.us[i];
                mr[i] = to.d.rs[i];
            }
        }
        for (int i = Show.MEN; i < Drill.ALL; i++) {
            d.move[i] = toss::steer;
        }
        double[] breaks = {Double.NaN};
        Jam jam = new Jam();
        for (int i = 0; i < Show.MEN; i++) {
            double gu = to.d.us[i];
            double gr = to.d.rs[i];
            double hereU = mu[i];
            double hereR = mr[i];
            double last = to.d.faces[i];
            double far = Math.hypot(hereU - d.u[i], hereR - d.r[i]);
            double speed = Math.min(HURRY, Math.max(2.4, far / Math.max(0.5, time - 0.7)));
            double out = Math.hypot(gu - hereU, gr - hereR);
            // The big men walk; who has it far leaves the huddle first, and trots; the others only take a step or two when those come.
            double goes = way == Way.HURRY ? 5 : out > 9 ? Math.min(TROT, out / 2.4) : WALK;
            double wait = Math.min(0.45, (i * 7 % 11) * 0.06);
            double later = way != Way.HUDDLE ? wait * 0.5 : i >= 11 ? CLAPS + 0.6 + wait * 1.5 : out > 9 ? wait * 0.4 - SEEN : CLAPS + wait * 0.5;
            boolean ring = huddle && i < 11;
            d.move[i] = (dr, k, t) -> {
                boolean on = t > breaks[0] + later;
                if (t < wait && !on && before != null) {
                    dr.stop(k);
                    return;
                }
                double toU = on ? gu : hereU;
                double toR = on ? gr : hereR;
                double left = Math.hypot(toU - dr.u[k], toR - dr.r[k]);
                dr.run(k, toU, toR, on ? goes : speed);
                jam.loosen(dr, k, Math.max(0.1, left), toU, toR, t);
                if (left >= 1.2) {
                    dr.around(k);
                    dr.give(k, 0.5);
                } else if (!on) {
                    dr.look(k, ring ? hu : spotU, spotR);
                    if (ring && t > breaks[0]) {
                        dr.body[k] = dr.speed(k) < 0.5 ? Body.CLAPPING : null;
                    }
                } else {
                    dr.look(k, dr.u[k] + 5 * Math.cos(last), dr.r[k] + 5 * Math.sin(last));
                    if (left < 0.12 && t > toss.down + 0.2 && to.d.bodies[k] == Body.SET.ordinal()) {
                        dr.body[k] = Body.SET; // the ball is there: down into his stance
                    }
                }
            };
        }
        d.leg(Drill.Ball.STILL, -1, toss.ballU, toss.ballR, before == null ? 0.15 : before.ballY, 0, "");
        d.over = LONGEST + 1;
        d.at(before == null ? 0 : 1, () -> met(d, to, mu, mr, way, toss, breaks));
        // Over as soon as all are there.
        d.at(1, () -> done(d, to, toss, breaks, way));
        d.play(true);
        int n = d.steps;
        int last = (n - 1) * Drill.ALL;
        double worst = 0;
        boolean waits = way == Way.WAIT;
        for (int i = 0; i < Drill.ALL && !waits; i++) {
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
        for (int i = 0; i < Show.MEN && !waits; i++) {
            offU[i] = to.d.us[i] - d.us[last + i];
            offR[i] = to.d.rs[i] - d.rs[last + i];
        }
        int all = n + (int) Math.round(still / Drill.DT);
        float[] px = new float[all * Drill.ALL];
        float[] pz = new float[all * Drill.ALL];
        float[] heading = new float[all * Drill.ALL];
        float[] head = new float[all * Drill.ALL];
        byte[] body = new byte[all * Drill.ALL];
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
            float faces = (float) (to.d.faces[i] + (ours == Side.AWAY ? Math.PI : 0));
            for (int k = n; k < all; k++) { // and there they are; only who hadn't quite turned to his place goes on turning
                int at = k * Drill.ALL + m;
                px[at] = px[at - Drill.ALL];
                pz[at] = pz[at - Drill.ALL];
                heading[at] = waits ? heading[at - Drill.ALL] : heading[at - Drill.ALL] + (faces - heading[at - Drill.ALL]) * 0.25f;
                head[at] = waits ? head[at - Drill.ALL] : head[at - Drill.ALL] + (faces - head[at - Drill.ALL]) * 0.25f;
                Body was = Body.values()[body[at - Drill.ALL]];
                body[at] = (byte) (was == Body.SET ? was : Body.STANDING).ordinal();
            }
        }
        for (Drill.Mark m : d.marks) {
            cues.add(new Cue(m.t(), m.what(), -1, x(ours, m.u()), z(ours, m.r())));
        }
        Drill.Balls seen = d.ball();
        float[] bx = new float[all];
        float[] bz = new float[all];
        float[] by = Arrays.copyOf(seen.h(), all);
        byte[] holder = new byte[all];
        String[] name = Arrays.copyOf(seen.name(), all);
        for (int k = 0; k < all; k++) {
            int at = Math.min(k, n - 1);
            bx[k] = (float) x(ours, seen.u()[at]);
            bz[k] = (float) z(ours, seen.r()[at]);
            by[k] = seen.h()[at];
            holder[k] = seen.holder()[at] < 0 ? -1 : (byte) man[seen.holder()[at]];
            name[k] = seen.name()[at];
        }
        return new Walk(new Show.Act(0, all, px, pz, heading, head, body, role, place, named, new Drill.Balls(bx, bz, by, holder, name)),
                waits ? d.over : breaks[0] - SEEN);
    }

    /**
     * The ball lies there and the team is together (whoever comes late goes right to the line): now they break. For a kick
     * everybody must be on the field first, and the officials nearly under the posts.
     */
    private static void met(Drill d, Director to, double[] mu, double[] mr, Way way, Toss toss, double[] breaks) {
        if (!Double.isNaN(toss.down) && (d.t >= toss.down + SEEN || toss.down == 0)) {
            int there = 0;
            for (int i = 0; i < (way == Way.ON ? Drill.ALL : 11); i++) {
                there += i < Show.MEN ? Math.hypot(d.u[i] - mu[i], d.r[i] - mr[i]) < (way == Way.ON ? 2.5 : 0.6) ? 1 : 0
                        : Math.hypot(d.u[i] - to.d.us[i], d.r[i] - to.d.rs[i]) < 16 ? 1 : 0;
            }
            boolean together = switch (way) {
                case HURRY -> true;
                case WAIT -> there == 11;
                case HUDDLE -> there > 9 || d.t > toss.down + 2.5;
                case ON -> there == Drill.ALL || d.t > toss.down + 6;
            };
            if (together) {
                breaks[0] = d.t + SEEN;
                return;
            }
        }
        d.at(d.t + Drill.DT, () -> met(d, to, mu, mr, way, toss, breaks));
    }

    private static void done(Drill d, Director to, Toss toss, double[] breaks, Way way) {
        double worst = Double.isNaN(toss.down) || Double.isNaN(breaks[0]) ? 9 : 0;
        for (int i = 0; i < Drill.ALL && way != Way.WAIT; i++) {
            double off = Math.hypot(d.u[i] - to.d.us[i], d.r[i] - to.d.rs[i]);
            worst = Math.max(worst, i < Show.MEN ? off : off - LATE);
        }
        if (worst < 0.12) {
            d.over = d.t;
        } else {
            d.at(d.t + Drill.DT, () -> done(d, to, toss, breaks, way));
        }
    }
}
