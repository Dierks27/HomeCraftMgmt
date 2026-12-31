package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.show.Drill.Move;

import java.util.Arrays;
import java.util.Random;

/**
 * What happens around a man who has room to run: who goes after him, who blocks for him, and why nobody has him before the tape
 * says so. His way is known beforehand, so each of the others can be told his part at once: whoever could reach him is blocked
 * by somebody, or goes for him and misses where one can see it (dives past, or has him and is shaken off), or set out too late
 * because he was on the wrong foot. Two are kept for the end: they get in front of him or come from behind and bring him down.
 *
 * <p>Whatever a man was told, whoever is suddenly within reach tries, and nobody runs along beside him ({@link #hunt}).
 */
final class Pursuit {

    /** So near a man is within reach of the runner: then he tries. */
    private static final double REACH = 1.9;
    /** Nobody who has nothing to do there comes nearer to the runner's side or front than this. */
    private static final double OFF = 4.7;
    /** The two who bring him down get to work so long before it, seconds. */
    static final double LAST = 1.2;
    /** And only so long before it when they are near him already: until then they are held. */
    static final double NEAR = 0.75;

    private final Drill d;
    private final Role[] role;
    private final Random rng;
    private final int man;
    private final int theirs;
    private final int our;
    private Path way;
    private final double from;
    private final double when;
    /** Whether somebody brings him down at the end. */
    private final boolean falls;
    /** Nobody may be at him at the end: he runs over the side line by himself. */
    private final boolean alone;

    private final double[] meets = new double[Drill.MEN];
    /** Until then he runs on the way he ran, or gets his balance back. */
    private final double[] starts = new double[Drill.MEN];
    /** When he goes for the runner and misses, or NaN; and whether he has hold of him for a moment. */
    private final double[] tries = new double[Drill.MEN];
    private final boolean[] grabs = new boolean[Drill.MEN];
    private final double[] grabbed = new double[Drill.MEN];
    private final boolean[] last = new boolean[Drill.MEN];
    /** Whom this man blocks, or -1; until when. */
    private final int[] target = new int[Drill.MEN];
    private final double[] until = new double[Drill.MEN];
    private final boolean[] missed = new boolean[Drill.MEN];
    private final double[] near = new double[Drill.MEN];
    private final double[] along = new double[Drill.MEN];
    private final double[] heels = new double[Drill.MEN];
    private final boolean[] jogs = new boolean[Drill.MEN];

    Pursuit(Drill d, Role[] role, Random rng, int man, Path way, double when, boolean falls, boolean alone) {
        this.d = d;
        this.role = role;
        this.rng = rng;
        this.man = man;
        this.theirs = man < 11 ? 11 : 0;
        this.our = 11 - theirs;
        this.way = way;
        this.from = d.t;
        this.when = when;
        this.falls = falls;
        this.alone = alone;
        Arrays.fill(tries, Double.NaN);
        Arrays.fill(grabbed, Double.NaN);
        Arrays.fill(target, -1);
    }

    // ---- before he runs ----

    /** How fast a man of that build goes after somebody. */
    private static double quick(Role what) {
        return switch (what) {
            case CORNERBACK, SAFETY, RECEIVER, GUNNER, RETURNER, RUNNING_BACK -> 8.8;
            case LINEBACKER, TIGHT_END, COVER -> 8.1;
            case QUARTERBACK, PUNTER, KICKER, HOLDER -> 6.6;
            default -> 6.4;
        };
    }

    /** When this man can have the runner at the earliest, or 99: he runs straight to where the two meet. */
    private static double meets(Drill d, Path way, int e, double at, double late, double speed, double end) {
        double s = at + 0.1;
        while (s <= end) {
            double short_ = Math.hypot(way.u(s) - d.u[e], way.r(s) - d.r[e]) - speed * Math.max(0, s - at - late) - 1.6;
            if (short_ <= 0) {
                return s;
            }
            s += Math.max(0.12, short_ / (speed + 9.5)); // sooner than that the two can't close it
        }
        return 99;
    }

    /** What he loses first: whoever has to turn round, or has somebody's hands on him, or lies there. */
    private static double late(Drill d, int e, double toU, double toR) {
        double du = toU - d.u[e];
        double dr = toR - d.r[e];
        double far = Math.max(0.1, Math.hypot(du, dr));
        double wrong = Math.max(0, -(d.vu[e] * du + d.vr[e] * dr) / far);
        return 0.2 + wrong * 0.07 + d.turning(e, toU, toR) + (d.blockedBy[e] >= 0 ? 0.7 : 0) + Math.max(0, d.downUntil[e] + Drill.RISES - d.t);
    }

    /** How many are in his way: the fewer, the better the way for him. */
    static double trouble(Drill d, Role[] role, int man, Path way) {
        double all = 0;
        double end = way.end();
        for (int e = man < 11 ? 11 : 0, stop = e + 11; e < stop; e++) {
            double m = meets(d, way, e, d.t, late(d, e, way.u(d.t + 0.8), way.r(d.t + 0.8)), quick(role[e]), end - 0.8);
            if (m < 99) {
                all += 0.3 + (end - m) / Math.max(1, end - d.t);
            }
        }
        // Rather not where a crowd is: nobody would see him go down.
        double u = way.u(end);
        double r = way.r(end);
        for (int i = 0; i < Drill.MEN; i++) {
            double far = Math.hypot(d.u[i] - u, d.r[i] - r);
            all += i != man && far < 8 ? (8 - far) * 0.11 : 0;
            // Nor through the middle of them all on the way there.
            for (double part = 0.3; part < 0.9 && i != man; part += 0.2) {
                double s = d.t + (end - d.t) * part;
                far = Math.hypot(d.u[i] - way.u(s), d.r[i] - way.r(s));
                all += far < 5 ? (5 - far) * 0.05 : 0;
            }
        }
        return all;
    }

    // ---- the plan ----

    /**
     * Tells everybody his part.
     *
     * @param early somebody who is there at once and misses, or -1
     * @param first those who should have him in the end, if they can
     */
    void plan(int early, int... first) {
        boolean[] threat = new boolean[Drill.MEN];
        for (int e = theirs; e < theirs + 11; e++) {
            starts[e] = from + 0.1 + rng.nextDouble() * 0.2;
            meets[e] = meets(d, way, e, from, late(d, e, way.u(from + 0.8), way.r(from + 0.8)), quick(role[e]), when);
        }
        if (falls) {
            choose(early, first);
        }
        int[] order = byTime();
        // Those who come first are blocked first, by whoever gets between them and him in time.
        boolean[] busy = new boolean[Drill.MEN];
        for (int e : order) {
            if (meets[e] > when - (last[e] ? LAST + 0.6 : 0.3)) {
                continue;
            }
            int f = e == early && !last[e] ? -1 : blocker(e, busy);
            if (f >= 0) {
                busy[f] = true;
                target[f] = e;
                // The two for the end get rid of him in time.
                until[f] = last[e] ? when - LAST - 0.2 - Math.max(0, Math.hypot(d.u[e] - way.u(when), d.r[e] - way.r(when)) - 8) / 8 : 99;
            } else {
                threat[e] = !last[e];
            }
        }
        // Whoever is left over takes the nearest one who is left over, a man for a man.
        for (int e : order) {
            if (threat[e] || last[e] || e == early || blocked(e)) {
                continue;
            }
            int f = -1;
            for (int k = our; k < our + 11; k++) {
                if (k != man && !busy[k] && d.downUntil[k] <= from && d.apart(k, e) < 13 && (f < 0 || d.apart(k, e) < d.apart(f, e))) {
                    f = k;
                }
            }
            if (f >= 0) {
                busy[f] = true;
                target[f] = e;
                until[f] = 99;
            }
        }
        misses(order, threat);
        for (int e = theirs; e < theirs + 11; e++) {
            d.shy[e] = true;
            d.move[e] = this::hunt;
        }
        help(busy);
    }

    /** Whether somebody has him for his man already. */
    private boolean blocked(int e) {
        for (int f = our; f < our + 11; f++) {
            if (target[f] == e) {
                return true;
            }
        }
        return false;
    }

    private int[] byTime() {
        int[] order = new int[11];
        for (int k = 0; k < 11; k++) {
            int e = theirs + k;
            int at = k;
            while (at > 0 && meets[order[at - 1]] > meets[e]) {
                order[at] = order[at - 1];
                at--;
            }
            order[at] = e;
        }
        return order;
    }

    /** The two who have him in the end: whoever can just be there, one from before him when there is one. */
    private void choose(int early, int... first) {
        double u = way.u(when);
        double r = way.r(when);
        double toU = u - way.u(when - 0.5);
        double toR = r - way.r(when - 0.5);
        for (int round = 0; round < 2; round++) {
            int best = -1;
            double least = 1e9;
            for (int e = theirs; e < theirs + 11; e++) {
                if (last[e] || e == early) {
                    continue;
                }
                double far = Math.hypot(d.u[e] - u, d.r[e] - r);
                double needs = far / quick(role[e]) + late(d, e, u, r);
                double spare = when - from - needs;
                // Too late is bad, much too early means waiting for him.
                double cost = spare < 0 ? 2 - spare * 6 : spare * 0.7;
                boolean before = (d.u[e] - u) * toU + (d.r[e] - r) * toR > 0;
                cost += round == 0 == before ? 0 : 0.8;
                cost += role[e].big() ? 0.8 : 0;
                // Whom the runner comes past long before that has his try there, and doesn't run along with him.
                for (double s = from + 0.2; s < when - 1.1; s += 0.3) {
                    if (Math.hypot(d.u[e] - way.u(s), d.r[e] - way.r(s)) < 4.5) {
                        cost += 2.5;
                        break;
                    }
                }
                for (int k = 0; k < first.length; k++) {
                    cost -= first[k] == e ? 1.6 : 0;
                }
                if (cost < least) {
                    least = cost;
                    best = e;
                }
            }
            last[best] = true;
        }
    }

    /** Whoever of the runner's side is between that one and him first, or -1. */
    private int blocker(int e, boolean[] busy) {
        int best = -1;
        double soon = 1e9;
        double mu = way.u(meets[e]);
        double mr = way.r(meets[e]);
        double lasts = Math.max(0.1, meets[e] - from);
        for (int f = our; f < our + 11; f++) {
            if (f == man || busy[f] || d.downUntil[f] > from) {
                continue;
            }
            double v = role[f].big() ? 6.4 : 8.2;
            for (double s = from + 0.15; s < meets[e] - 0.15; s += 0.2) {
                double part = Math.max(0, (s - from - 0.2) / lasts);
                double eu = d.u[e] + (mu - d.u[e]) * part;
                double er = d.r[e] + (mr - d.r[e]) * part;
                double far = Math.hypot(eu - d.u[f], er - d.r[f]) - 1.9;
                if (far <= v * Math.max(0, s - from - 0.15)) {
                    double cost = s + (d.blockedBy[e] == f ? -1 : 0);
                    if (cost < soon) {
                        soon = cost;
                        best = f;
                    }
                    break;
                }
            }
        }
        return best;
    }

    /** Whoever could have him and isn't blocked: a few go for him and miss, one after the other; the others were on the wrong foot. */
    private void misses(int[] order, boolean[] threat) {
        double long_ = when - from;
        int most = 1 + (int) (long_ / 1.9);
        double end = falls ? when - LAST - 0.35 : alone ? when - 1.7 : when - 0.5;
        // Who can't be too late goes for him anyway: first those.
        double[] slow = new double[Drill.MEN];
        for (int e : order) {
            if (!threat[e]) {
                continue;
            }
            double l = late(d, e, way.u(from + 0.8), way.r(from + 0.8));
            double more = 0;
            while (more < 1.05 && meets(d, way, e, from, l + more, quick(role[e]), when) < 99) {
                more += 0.15;
            }
            slow[e] = more;
        }
        double before = from - 0.2;
        int done = 0;
        for (int round = 0; round < 2; round++) {
            for (int e : order) {
                boolean must = slow[e] > 1;
                if (!threat[e] || must != (round == 0) || done >= most + (must ? 1 : 0)) {
                    continue;
                }
                double at = Math.max(meets[e], from + 0.3);
                for (int k = 0; k < Drill.MEN; k++) {
                    if (Math.abs(tries[k] - at) < 0.75) {
                        at = tries[k] + 0.8;
                    }
                }
                if (at > end || !must && at > meets[e] + 0.5) {
                    continue;
                }
                threat[e] = false;
                tries[e] = at;
                done++;
                double side = side(e, at);
                grabs[e] = rng.nextInt(5) < 2 && at > from + 0.5;
                Path next = way.aside(grabs[e] ? at + 0.42 : at + 0.02, -side * (grabs[e] ? 0.8 : 1 + rng.nextDouble() * 0.4), 0.34, from, when);
                way = tooQuick(next, at) ? way : next;
            }
        }
        for (int e : order) {
            if (threat[e]) {
                starts[e] = from + Math.min(1, 0.25 + slow[e]);
            }
        }
        d.rail(man, way);
    }

    /** Whether a step aside there would take more than legs can do. */
    private static boolean tooQuick(Path way, double at) {
        for (double s = at - 0.5; s < at + 0.9; s += 0.05) {
            if (Math.hypot(way.u(s + 0.05) - way.u(s), way.r(s + 0.05) - way.r(s)) > 11.5 * 0.05) {
                return true;
            }
        }
        return false;
    }

    /** On which side of the runner that one comes: 1 on his right, -1 on his left. */
    private double side(int e, double at) {
        double du = way.u(at + 0.1) - way.u(at - 0.1);
        double dr = way.r(at + 0.1) - way.r(at - 0.1);
        return (d.r[e] - way.r(at)) * du - (d.u[e] - way.u(at)) * dr >= 0 ? 1 : -1;
    }

    /** Those of his own side: each at his man, two or three in front and beside him, the others after it at a jog. */
    private void help(boolean[] busy) {
        double[][] beside = {{4.5, -2.8}, {3.2, 3.6}, {-2, -4.6}};
        int near = 0;
        for (int f = our; f < our + 11; f++) {
            if (f == man) {
                continue;
            }
            until[f] = busy[f] ? until[f] : 0;
        }
        for (int k = 0; k < beside.length && when - from > 1.6; k++) {
            int best = -1;
            for (int f = our; f < our + 11; f++) {
                if (f != man && !busy[f] && !role[f].big() && d.downUntil[f] <= from && d.apart(f, man) < 14
                        && (best < 0 || d.apart(f, man) < d.apart(best, man))) {
                    best = f;
                }
            }
            if (best >= 0) {
                busy[best] = true;
                Move with = Moves.escort(beside[near][0], beside[near][1]);
                near++;
                d.move[best] = (dr, i, t) -> guard(with, i, t);
            }
        }
        boolean[] glad = new boolean[Drill.MEN];
        for (int k = 0; k < 2 && !falls && !alone && when - from > 2.5; k++) {
            // All the way to the end zone: two of the quick ones come along when they have done their part, to be glad with him.
            int best = -1;
            for (int f = our; f < our + 11; f++) {
                if (f != man && !glad[f] && !role[f].big() && (target[f] >= 0 || !busy[f]) && (best < 0 || comes(f) < comes(best))) {
                    best = f;
                }
            }
            if (best >= 0) {
                glad[best] = true;
                Move with = Moves.escort(-3.5 - k * 2.5, k == 0 ? -4.2 : 4.6);
                d.move[best] = (dr, i, t) -> guard(with, i, t);
            }
        }
        for (int f = our; f < our + 11; f++) {
            if (f != man && !glad[f] && (target[f] >= 0 || !busy[f])) {
                d.move[f] = (dr, i, t) -> guard(null, i, t);
            }
        }
    }

    /** How far this one is from the runner's way. */
    private double comes(int f) {
        return d.apart(f, man) + Math.hypot(d.u[f] - way.u(when), d.r[f] - way.r(when)) + (role[f].build < 4 ? 8 : 0);
    }

    // ---- what they do ----

    /** One of the runner's side: gets between his man and the runner and stays there, chest to chest. */
    private void guard(Move with, int i, double t) {
        if (d.carrier != man) {
            d.stop(i);
            d.look(i, d.ballU(), d.ballR());
            return;
        }
        int e = target[i];
        boolean free = e < 0 || t > until[i] && (t > when - NEAR || d.apart(e, man) > 4.5) || t < d.downUntil[e] || !d.shy[e] || t > grabbed[e];
        if (!free) {
            double back = behind(e);
            free = back > 6 && d.apart(e, man) > 7;
        }
        if (free) {
            if (e >= 0 && t > until[i] + 0.2) {
                target[i] = -1;
            }
            look(i, t);
            if (with == null && behind(i) < -3 && !role[i].big()) {
                leads(i, t);
            } else if (with == null) {
                jog(i, 4.6);
            } else {
                with.steer(d, i, t);
            }
            return;
        }
        double ku = way.u(t + 0.5);
        double kr = way.r(t + 0.5);
        double nu = ku - d.u[e];
        double nr = kr - d.r[e];
        double far = Math.max(0.01, Math.hypot(nu, nr));
        nu /= far;
        nr /= far;
        double apart = d.apart(i, e);
        double lead = Math.min(0.5, Math.max(0, apart - 2) / 9);
        double gu = d.u[e] + d.vu[e] * lead + nu * Drill.CHEST;
        double gr = d.r[e] + d.vr[e] * lead + nr * Drill.CHEST;
        d.run(i, gu, gr, role[i].big() ? 6.6 : 8.6);
        d.pushOff(i, 18);
        if (apart < 2.3) {
            d.lean(i, -nu * 0.4, -nr * 0.4);
            d.look(i, d.u[e], d.r[e]);
            d.facing(i, Drill.PUSH);
            d.body[i] = Body.BLOCKING;
            d.blocks(i, e);
        } else {
            d.glance(i, d.u[e], d.r[e]);
        }
    }

    /** Nobody to block yet, and the runner comes from behind: he goes before him, a little to one side, his eyes up the field. */
    private void leads(int i, double t) {
        double side = (i % 2 == 0 ? 1 : -1) * (2.2 + i % 3 * 1.6);
        double at = Math.min(when, t + 1.1);
        double du = way.u(at) - way.u(at - 0.3);
        double dr = way.r(at) - way.r(at - 0.3);
        double len = Math.max(0.05, Math.hypot(du, dr));
        double gu = way.u(at) - dr / len * side;
        double gr = Math.max(-25, Math.min(25, way.r(at) + du / len * side));
        boolean early = (gu - d.u[i]) * du + (gr - d.r[i]) * dr < 0; // he waits for him, and comes over to his way
        d.run(i, early ? d.u[i] + du / len * 2 : gu, gr, early ? 3.8 : 8.2);
        d.pushOff(i, 14);
    }

    /** Looks for somebody to block: whoever comes from before and has nobody on him. */
    private void look(int i, double t) {
        int best = -1;
        for (int e = theirs; e < theirs + 11; e++) {
            if (d.shy[e] && !last[e] && t >= d.downUntil[e] && d.blockedBy[e] < 0 && behind(e) < -1 && Double.isNaN(tries[e]) && !blocked(e)
                    && d.apart(i, e) < 11 && d.apart(e, man) < 24 && (best < 0 || d.apart(i, e) < d.apart(i, best))) {
                best = e;
            }
        }
        if (best >= 0) {
            target[i] = best;
            until[i] = 99;
        }
    }

    /** How far that one is behind the runner; less than nothing: before him. */
    private double behind(int e) {
        double v = Math.max(0.5, d.speed(man));
        return -((d.u[e] - d.u[man]) * d.vu[man] + (d.r[e] - d.r[man]) * d.vr[man]) / v;
    }

    /** After the play at half speed, each in his own lane. */
    private void jog(int i, double most) {
        double far = d.apart(i, man);
        double lane = ((i * 7) % 11 - 5) * 3.2;
        double gu = d.u[man] - Math.signum(d.vu[man]) * (6 + i % 5);
        if (Math.abs(gu - d.u[i]) < 2 && far < 12) {
            d.stop(i);
            d.look(i, d.u[man], d.r[man]);
            return;
        }
        d.run(i, gu, Math.max(-24, Math.min(24, d.r[man] * 0.7 + lane)), Math.min(most, 2.6 + (i * 5 % 7) * 0.35 + (far > 25 ? 0.8 : 0)));
        d.glance(i, d.u[man], d.r[man]);
    }

    /** One of those who want the runner. */
    private void hunt(Drill same, int i, double t) {
        if (d.carrier != man) {
            d.stop(i);
            d.look(i, d.ballU(), d.ballR());
            return;
        }
        double far = d.apart(i, man);
        double back = behind(i);
        double v = d.speed(man);
        if (t < d.downUntil[i] + Drill.RISES && d.downUntil[i] > 0) {
            d.shy[i] = true;
            near[i] = 0;
            along[i] = 0;
            return;
        }
        if (!Double.isNaN(grabbed[i])) {
            holds(i, t);
            return;
        }
        int b = d.blockedBy[i];
        if (b >= 0 && d.shy[i] && d.apart(i, b) < 2.3) {
            // Hand fighting: a slow push, and a try to one side, then the other.
            double du = (d.u[man] - d.u[i]) / Math.max(0.1, far);
            double dr = (d.r[man] - d.r[i]) / Math.max(0.1, far);
            double side = Math.sin(t * 2.2 + i * 1.7) * 0.8;
            d.stop(i);
            d.lean(i, du * 1.6 - dr * side, dr * 1.6 + du * side);
            d.look(i, d.u[b], d.r[b]);
            d.facing(i, Drill.PUSH);
            d.body[i] = Body.BLOCKING;
            near[i] = 0;
            along[i] = 0;
            return;
        }
        if (!falls && !alone && !missed[i] && t > when - 0.95 && back > 0 && far < 4.4 && v > 5) {
            // The last one after him: a step short, he throws himself at his heels.
            throwsHimself(i, t);
            return;
        }
        boolean open = v > 3 && !(alone && t > when - 1.5) && !(falls && t > when - 0.55);
        near[i] = open && far < REACH ? near[i] + Drill.DT : 0;
        along[i] = open && far < 4.1 && back < 0.6 ? along[i] + Drill.DT : 0;
        heels[i] = open && far < 3.5 && back >= 0.6 && !last[i] ? heels[i] + Drill.DT : 0;
        if (open && (near[i] > 0.12 || heels[i] > 0.9 || along[i] > 0.4 && far < 3.2) && !missed[i]) {
            throwsHimself(i, t);
            return;
        }
        if (t < starts[i] && far > 2.4) {
            wrongFoot(i);
            return;
        }
        if (!Double.isNaN(tries[i]) && !missed[i]) {
            goesFor(i, t, far);
            return;
        }
        if (last[i]) {
            stalks(i, t, far, back);
            return;
        }
        // Not after him, but to where he will be when they meet; without hope he slows down.
        if (!missed[i] && (int) Math.round(t / Drill.DT) % 3 == i % 3 || meets[i] < t) {
            meets[i] = missed[i] ? 99 : meets(d, way, i, t, 0, quick(role[i]) + 0.4, when);
        }
        double m = missed[i] ? 99 : meets[i];
        if (m > 90 && (back > 5 && t > from + 0.9 + (i * 5) % 7 * 0.15 || missed[i])) {
            jogs[i] = true;
        }
        if (jogs[i]) {
            jog(i, back > 0 ? 5 : 3);
            return;
        }
        if (m > 90 && back > 0) {
            trails(i, t, far);
            return;
        }
        double ahead = m < 90 ? m : t + Math.min(1.5, far / 9);
        double gu = way.u(ahead);
        double gr = way.r(ahead);
        if (along[i] > 0.15 && !missed[i]) {
            // He is nearly there: at him, not along with him.
            d.shy[i] = false;
            d.run(i, way.u(t + 0.25), way.r(t + 0.25), 9.4);
            d.pushOff(i, 26);
            d.look(i, d.u[man], d.r[man]);
            d.reaches(i);
            return;
        }
        d.shy[i] = true;
        double lane = ((i * 37) % 11 - 5) * 0.9 * Math.max(0, Math.min(1, (far - 6) / 6));
        d.run(i, gu, Math.max(-25.5, Math.min(25.5, gr + lane)), quick(role[i]) + 0.2);
        d.pushOff(i, 16);
        d.glance(i, d.u[man], d.r[man]);
    }

    /** Whether two others are nearer to the runner's heels already: then he needn't run any more. */
    private boolean crowded(int i, double far) {
        int nearer = 0;
        for (int e = theirs; e < theirs + 11; e++) {
            nearer += e != i && !jogs[e] && !missed[e] && t(e) && d.blockedBy[e] < 0 && d.apart(e, man) < far ? 1 : 0;
        }
        return nearer > 1;
    }

    private boolean t(int e) {
        return d.downUntil[e] <= d.t;
    }

    /** Behind him, and too late: he gains on him until the end, but never enough. */
    private void trails(int i, double t, double far) {
        if (crowded(i, far)) {
            jogs[i] = true;
            jog(i, 5);
            return;
        }
        behindHim(i, t, far, 3.2 + (when - t) * 0.9);
    }

    /** So far behind him: as fast as it takes, not in his footsteps. */
    private void behindHim(int i, double t, double far, double want) {
        double side = i % 2 == 0 ? 1 : -1;
        double du = way.u(t + 0.3) - way.u(t);
        double dr = way.r(t + 0.3) - way.r(t);
        double len = Math.max(0.05, Math.hypot(du, dr));
        double off = Math.min(2.6, 1 + far * 0.2) * side;
        d.shy[i] = true;
        double v = Math.max(3.5, Math.min(9.2, d.speed(man) + (far - want) * 1.6));
        d.run(i, d.u[man] + du - dr / len * off, d.r[man] + dr + du / len * off, v);
        d.pushOff(i, 14);
        d.glance(i, d.u[man], d.r[man]);
    }

    /** The first moment: he goes on the way he went, and has to stop and turn round first. */
    private void wrongFoot(int i) {
        double v = d.speed(i);
        if (v > 1.5) {
            d.run(i, d.u[i] + d.vu[i], d.r[i] + d.vr[i], v * 0.8);
            d.pushOff(i, 9);
        } else {
            d.stop(i);
        }
        d.glance(i, d.u[man], d.r[man]);
    }

    /** To the place where they meet, there with him, and then he throws himself at him or takes hold of him. */
    private void goesFor(int i, double t, double far) {
        double at = tries[i];
        double left = at - t;
        double side = side(i, at);
        double du = way.u(at + 0.1) - way.u(at - 0.1);
        double dr = way.r(at + 0.1) - way.r(at - 0.1);
        double len = Math.max(0.01, Math.hypot(du, dr));
        double off = grabs[i] ? Drill.GRIP : 1.3;
        double gu = way.u(at) - dr / len * side * off;
        double gr = way.r(at) + du / len * side * off;
        double way_ = Math.hypot(gu - d.u[i], gr - d.r[i]);
        double v = Math.max(left > 1 ? 2.2 : 4, Math.min(9.3, way_ / Math.max(0.1, left)));
        if (left > 0.75 && far < OFF && behind(i) < 0.5) {
            v = Math.min(v, 3); // not yet: he lets him come
        }
        d.run(i, gu, gr, v);
        if (left < 0.6) {
            d.shy[i] = false;
            d.stop(i);
            d.lean(i, (gu - d.u[i]) / Math.max(0.05, way_) * v, (gr - d.r[i]) / Math.max(0.05, way_) * v);
            d.pushOff(i, 26);
            d.reaches(i);
        } else {
            d.pushOff(i, 17);
        }
        d.look(i, d.u[man], d.r[man]);
        if (grabs[i] ? left < 0.1 && far < 1.75 : left < 0.2 && far < 3.2) {
            if (grabs[i]) {
                grabbed[i] = t;
                holds(i, t);
            } else {
                throwsHimself(i, t);
            }
        } else if (left < -0.35) {
            tries[i] = Double.NaN;
            if (far < 3) {
                throwsHimself(i, t);
            }
        }
    }

    private void throwsHimself(int i, double t) {
        missed[i] = true;
        d.shy[i] = true;
        d.dive(i, t + 1.15 + (i % 4) * 0.12);
    }

    /** He has him for a moment, is dragged along, and falls off him. */
    private void holds(int i, double t) {
        double since = t - grabbed[i];
        if (since > 0.32 || d.apart(i, man) > 2.1) {
            missed[i] = true;
            grabbed[i] = Double.NaN;
            d.shy[i] = true;
            d.down(i, t + 1.2);
            return;
        }
        double du = d.u[i] - d.u[man];
        double dr = d.r[i] - d.r[man];
        double far = Math.max(0.1, Math.hypot(du, dr));
        double pull = (Drill.GRIP + 0.03 - far) * 6;
        d.shy[i] = false;
        d.stop(i);
        d.lean(i, d.vu[man] * 0.93 + du / far * pull, d.vr[man] * 0.93 + dr / far * pull);
        d.pushOff(i, 45);
        d.look(i, d.u[man], d.r[man]);
        d.reaches(i);
        d.body[i] = Body.WRAPPING;
    }

    /** One of the two for the end: gets in front of him and lets him come, or stays right behind him when he can't. */
    private void stalks(int i, double t, double far, double back) {
        double end = when - LAST;
        double du = way.u(when) - way.u(when - 0.6);
        double dr = way.r(when) - way.r(when - 0.6);
        double len = Math.max(0.01, Math.hypot(du, dr));
        du /= len;
        dr /= len;
        double u = way.u(when);
        double r = way.r(when);
        double side = (d.r[i] - r) * du - (d.u[i] - u) * dr >= 0 ? 1 : -1;
        double gu = u + du * 4 - dr * side * 2.6;
        double gr = Math.max(-25, Math.min(25, r + dr * 4 + du * side * 2.6));
        double needs = Math.hypot(gu - d.u[i], gr - d.r[i]);
        double left = Math.max(0.1, end - t);
        d.shy[i] = true;
        if (needs / left < 9.2 || back < -OFF) {
            double v = Math.min(9.2, Math.max(needs / left, 2.4));
            if (far < OFF + 1 && back < 1) {
                // Too near before it is time: he gives ground, his face to him.
                gu = d.u[i] + du * 4;
                gr = d.r[i] + dr * 4;
                v = Math.min(8.6, d.speed(man));
            }
            d.run(i, gu, gr, v);
            if (needs < 1.5) {
                d.look(i, d.u[man], d.r[man]);
                d.facing(i, 2.8);
            }
        } else {
            // Behind him, and nearer and nearer.
            behindHim(i, t, far, 3 + Math.max(0, end - t) * 1.1 + (i % 3) * 0.6);
        }
        d.pushOff(i, 17);
        d.glance(i, d.u[man], d.r[man]);
    }

    /** Rather him than another one to bring the runner down, yards: the two kept for it; not one who would run along with him until then. */
    double spare(int e) {
        boolean along = when - from > 1.25 && when - d.t > 0.85 && d.apart(e, man) < 4.3 && behind(e) < 0.6 && d.speed(man) > 3;
        return along && d.blockedBy[e] < 0 ? 6 : last[e] ? -1.5 : 0;
    }
}
