package com.dierks.homecraft.football.show;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The practice field: twenty-two men and two officials who each want to be somewhere, moved in small steps, and never two in
 * one place. Seen as the team that snaps or kicks sees it: u yards from its own goal line, always toward 100, and r yards to
 * its right of the middle of the field. Men 0 to 10 are that team, 11 to 21 the other, 22 stands behind the first and 23
 * behind the second in stripes.
 *
 * <p>Who carries the ball is on rails ({@link #rail}): he is exactly where the tape needs him, and everybody else makes room.
 * The ball's own way is a list of legs, worked out when all the men have moved ({@link #ball}).
 *
 * <p>A man has one {@link #move} at a time, and it knows its whole plan ({@link Moves#then}): with a new one nothing of the old
 * one is left over.
 */
final class Drill {

    static final int MEN = Show.MEN;
    /** The players and the two officials: so many are in every row of the steps. */
    static final int ALL = MEN + Show.OFFICIALS;
    /** One step, seconds. */
    static final double DT = 0.05;
    /** What the steps keep between two men's middles. */
    static final double GAP = 1.5;
    /** Between two of the big men, and between a blocker and his man: chest to chest. */
    static final double CHEST = 1.7;
    /** Between two who pass each other on the way to the next line-up. */
    static final double PASSING = 1.3;
    /** Between the man with the ball and those who take hold of him. */
    static final double GRIP = 1.22;
    /** Between a man who must go exactly his way and one who lies beside it. */
    private static final double OVER = 1.14;
    /** Yards a second: nobody is quicker, but for the man with the ball and those who bring him down. */
    static final double FAST = 9.4;
    static final double FASTEST = 13;
    /** Everybody who has no part in a tackle stops this far from it. */
    static final double AWAY = 3;
    /** No scene lasts longer, whatever the tape says. */
    static final double LONGEST = 32;
    static final double SIDE = 28.6;
    static final double BACK = -11.5;
    static final double FRONT = 111.5;

    /** What a man wants just now. */
    interface Move {
        void steer(Drill d, int man, double t);
    }

    enum Ball {
        /** Lies or waits at a place. */
        STILL,
        /** In somebody's hands. */
        HELD,
        /** Held by a man on the ground, exactly on the spot. */
        PINNED,
        /** In the air, to a man's hands or a place. */
        FLY,
        /** Kicked at the goal: over the end line at that height and after {@code top} seconds, and down at a place behind it. */
        KICKED,
        /** Bounces along the grass to a place. */
        LOOSE,
        /** Put down at a place. */
        DOWN
    }

    private record Leg(Ball kind, double t, int man, double u, double r, double h, double top, String name) {
    }

    record Mark(double t, Cue.What what, int man, double u, double r) {
    }

    private record Later(double t, Runnable what) {
    }

    final double[] u = new double[ALL];
    final double[] r = new double[ALL];
    final double[] vu = new double[ALL];
    final double[] vr = new double[ALL];
    /** The way his body looks: where he goes, as soon as he goes anywhere (see {@link #turn}). */
    final double[] face = new double[ALL];
    /** How far his head is turned from his body, to the right when more than nothing. */
    final double[] neck = new double[ALL];
    final Move[] move = new Move[ALL];
    final Body[] body = new Body[ALL];
    /** One of the big men in the line. */
    final boolean[] big = new boolean[ALL];
    /** Hands off the runner: everybody but the men who bring him down. */
    final boolean[] shy = new boolean[ALL];
    /** After him on a long way, and nobody holds these two up any more. */
    final boolean[] hunts = new boolean[ALL];
    final double[] downUntil = new double[ALL];
    private final double[] downFrom = new double[ALL];
    /** How hard he stops then: he flies on a little, and lies still when he lies. */
    private final double[] brakes = new double[ALL];
    /** He dived for somebody, and didn't fall. */
    private final boolean[] dived = new boolean[ALL];
    /** Nobody starts in the same moment as everybody else: until then he is still in his stance. */
    final double[] wakes = new double[ALL];
    /** When there is something for the officials to tell with their arms, or NaN. */
    double told = Double.NaN;
    /** When the ball is snapped. */
    double snap;
    /** On which side of the field we sit, who look on: 1 to the right of the team that snaps, -1 to its left. */
    double ours = 1;
    /** Who blocked this man in the last step, or -1. */
    final int[] blockedBy = new int[ALL];
    private final int[] blocking = new int[ALL];
    private final Path[] rail = new Path[ALL];
    private final double[] wantU = new double[ALL];
    private final double[] wantR = new double[ALL];
    private final double[] look = new double[ALL];
    private final double[] push = new double[ALL];
    private final double[] give = new double[ALL];
    /** Where his eyes are, or NaN: straight ahead. */
    private final double[] eyes = new double[ALL];
    /** Up to that speed he may go backwards or sideways with his face to what he watches; 0: he faces where he goes. */
    private final double[] square = new double[ALL];
    /** He reaches for somebody beside him: half turned to him. */
    private final boolean[] reach = new boolean[ALL];
    /** Where a man goes down, and from when on the others keep away from it; NaN when nowhere. */
    private double clearU = Double.NaN;
    private double clearR;
    private double clearFrom;

    /** Who has the ball, or -1. */
    int carrier = -1;
    double t;
    double over = LONGEST;

    private final List<Leg> legs = new ArrayList<>();
    final List<Mark> marks = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();

    int steps;
    float[] us = new float[ALL * 256];
    float[] rs = new float[ALL * 256];
    float[] faces = new float[ALL * 256];
    float[] heads = new float[ALL * 256];
    byte[] bodies = new byte[ALL * 256];

    // ---- what the director says ----

    /** Do this at that time (or at once, when it has passed). */
    void at(double when, Runnable what) {
        later.add(new Later(when, what));
    }

    void mark(Cue.What what, int man, double atU, double atR) {
        marks.add(new Mark(t, what, man, atU, atR));
    }

    void leg(Ball kind, int man, double toU, double toR, double toH, double top, String name) {
        legs.add(new Leg(kind, t, man, toU, toR, toH, top, name));
        carrier = kind == Ball.HELD || kind == Ball.PINNED ? man : -1;
        goalMan = man;
        goalU = toU;
        goalR = toR;
    }

    private int goalMan = -1;
    private double goalU;
    private double goalR;

    /** Where everybody's eyes are: at the ball, or where it is flying to. */
    double ballU() {
        return goalMan >= 0 ? u[goalMan] : goalU;
    }

    double ballR() {
        return goalMan >= 0 ? r[goalMan] : goalR;
    }

    /** From that time on nobody but those who bring him down is near this place. */
    void clear(double atU, double atR, double from) {
        clearU = atU;
        clearR = atR;
        clearFrom = from;
    }

    void clearNothing() {
        clearU = Double.NaN;
    }

    /** From now on this man goes exactly this way. */
    void rail(int man, Path way) {
        rail[man] = way;
        double du = way.u(t + 0.6) - u[man];
        double dr = way.r(t + 0.6) - r[man];
        if (Math.hypot(du, dr) > 0.3) {
            look[man] = Math.atan2(dr, du);
        }
        downUntil[man] = 0;
        downFrom[man] = 0;
    }

    /** From now on he is on the ground, until then. */
    void down(int man, double until) {
        downUntil[man] = until;
        downFrom[man] = t;
        brakes[man] = Math.max(16, speed(man) / FALLS);
        dived[man] = false;
    }

    /** He throws himself at somebody and misses him. */
    void dive(int man, double until) {
        down(man, until);
        brakes[man] = Math.max(16, speed(man) / DIVES);
        dived[man] = true;
    }

    void offRail(int man) {
        rail[man] = null;
    }

    Path way(int man) {
        return rail[man];
    }

    /** So long a man who stands (or nearly) needs to turn that way before he can run there. */
    double turning(int man, double toU, double toR) {
        double off = Math.abs(Math.IEEEremainder(Math.atan2(toR - r[man], toU - u[man]) - face[man], 2 * Math.PI));
        return speed(man) > 2.5 ? 0 : Math.max(0, off - 0.7) * 0.14;
    }

    // ---- what a man's move says ----

    void run(int man, double toU, double toR, double speed) {
        double du = toU - u[man];
        double dr = toR - r[man];
        double far = far(du, dr);
        double v = Math.min(speed, far * 3.2);
        eyes[man] = Double.NaN;
        if (far < 1e-6) {
            wantU[man] = 0;
            wantR[man] = 0;
            return;
        }
        wantU[man] = du / far * v;
        wantR[man] = dr / far * v;
        if (v > 1.6) {
            look[man] = Math.atan2(dr, du);
        }
    }

    void stop(int man) {
        wantU[man] = 0;
        wantR[man] = 0;
    }

    /** A bit more this way, on top of what he wants. */
    void lean(int man, double du, double dr) {
        wantU[man] += du;
        wantR[man] += dr;
    }

    /** On his way he goes around whoever stands before him: past him on the nearer side, on the right when two meet head on. */
    void around(int man) {
        double v = far(wantU[man], wantR[man]);
        if (v < 1) {
            return;
        }
        double du = wantU[man] / v;
        double dr = wantR[man] / v;
        double aside = 0;
        for (int i = 0; i < ALL; i++) {
            double ahead = (u[i] - u[man]) * du + (r[i] - r[man]) * dr;
            double right = (r[i] - r[man]) * du - (u[i] - u[man]) * dr;
            if (i == man || ahead < 0.1 || ahead > 3.4 || Math.abs(right) > 1.45 || vu[i] * du + vr[i] * dr > v * 0.8) {
                continue;
            }
            aside += (right > 0.15 ? -1 : 1) * (1.6 - Math.abs(right)) * (1 - ahead / 4);
        }
        aside = Math.max(-1.1, Math.min(1.1, aside)) * v;
        lean(man, -dr * aside, du * aside);
    }

    /** What he watches: his eyes always, his body only when he stands (or may go {@link #facing} it). */
    void look(int man, double atU, double atR) {
        if (far(atU - u[man], atR - r[man]) > 0.3) {
            look[man] = Math.atan2(atR - r[man], atU - u[man]);
            eyes[man] = look[man];
        }
    }

    /** He turns that way and stays so. */
    void face(int man, double angle) {
        look[man] = angle;
    }

    /** Only his head turns there, as far as it goes. */
    void glance(int man, double atU, double atR) {
        if (far(atU - u[man], atR - r[man]) > 0.3) {
            eyes[man] = Math.atan2(atR - r[man], atU - u[man]);
        }
    }

    /**
     * One of the few who don't turn round to go: a blocker giving ground, a corner's first steps back, a passer. Never faster
     * than {@code most}: whoever must be quicker turns and runs.
     */
    void facing(int man, double most) {
        square[man] = most;
    }

    /** Runs beside somebody and reaches for him: his shoulders are half turned to what he looks at. */
    void reaches(int man) {
        reach[man] = true;
    }

    /** How quickly he gets up to speed, yards a second each second. */
    void pushOff(int man, double a) {
        push[man] = a;
    }

    /** How easily he is shoved: 1 like everybody, less for a man who must get somewhere. */
    void give(int man, double easy) {
        give[man] = easy;
    }

    /** Whom he has hold of just now, or -1. */
    int blocking(int man) {
        for (int e = 0; e < MEN; e++) {
            if (blockedBy[e] == man) {
                return e;
            }
        }
        return -1;
    }

    void blocks(int man, int other) {
        blocking[other] = man;
    }

    /** Does this official stand now to tell something? Who is far from it runs up first, but not for long. */
    boolean tells(int man) {
        return t >= told && t < told + 4 && (Math.hypot(u[man] - ballU(), r[man] - ballR()) < 15 || t > told + 1.1);
    }

    double apart(int a, int b) {
        return far(u[a] - u[b], r[a] - r[b]);
    }

    /** The same as Math.hypot for yards, and many times quicker: it is asked a thousand times in every step. */
    private static double far(double du, double dr) {
        return Math.sqrt(du * du + dr * dr);
    }

    double speed(int man) {
        return far(vu[man], vr[man]);
    }

    // ---- the steps ----

    /** Between two plays: they stand where the last scene left them, and go past each other a little closer. */
    private boolean walking;

    /** Nobody inside anybody where they stand now. */
    void spread() {
        settle(400, 0.01, null, null);
    }

    /** Plays it out until it is over. */
    void play(boolean betweenPlays) {
        walking = betweenPlays;
        Arrays.fill(blockedBy, -1);
        if (!walking) {
            spread();
        }
        Arrays.fill(vu, 0);
        Arrays.fill(vr, 0);
        for (int i = 0; i < ALL; i++) {
            look[i] = face[i];
            eyes[i] = Double.NaN;
        }
        for (int k = 0; ; k++) {
            t = k * DT;
            due();
            think();
            save(k);
            steps = k + 1;
            if (t >= over || t >= LONGEST) {
                return;
            }
            step();
        }
    }

    private void due() {
        for (int guard = 0; guard < 200; guard++) {
            Later next = null;
            for (Later l : later) {
                if (l.t <= t + 1e-9 && (next == null || l.t < next.t)) {
                    next = l;
                }
            }
            if (next == null) {
                return;
            }
            later.remove(next);
            next.what.run();
        }
    }

    private void think() {
        Arrays.fill(blocking, -1);
        for (int i = 0; i < ALL; i++) {
            push[i] = 13;
            give[i] = 1;
            body[i] = null;
            eyes[i] = Double.NaN;
            square[i] = 0;
            reach[i] = false;
            if (t < wakes[i]) {
                stop(i);
                body[i] = Body.SET;
                continue;
            }
            if (move[i] != null) {
                move[i].steer(this, i, t);
            } else {
                stop(i);
            }
            if (t < downUntil[i]) {
                body[i] = t - downFrom[i] > (dived[i] ? DIVES : FALLS) ? Body.DOWN : dived[i] ? Body.DIVING : Body.FALLING;
                stop(i);
                push[i] = brakes[i];
                give[i] = 0.15;
                look[i] = face[i];
                square[i] = FASTEST;
            } else if (downUntil[i] > 0 && t < downUntil[i] + RISES) {
                body[i] = Body.RISING;
                stop(i);
                look[i] = face[i];
            }
        }
        together();
        System.arraycopy(blocking, 0, blockedBy, 0, ALL);
        keepAway();
        makeRoom();
        for (int i = 0; i < ALL; i++) {
            turnFirst(i);
        }
    }

    /** So long it takes to go down, and to get up. */
    static final double FALLS = 0.2;
    static final double DIVES = 0.4;
    static final double RISES = 0.5;
    /** Nobody goes faster than this but the way he looks. */
    private static final double SIDEWAYS = 3;

    /** Whoever wants to go another way than he looks turns before he runs. */
    private void turnFirst(int i) {
        double v = far(wantU[i], wantR[i]);
        double most = square[i];
        if (rail[i] != null) {
            return;
        }
        if (most <= 0) {
            double off = Math.abs(Math.IEEEremainder(Math.atan2(wantR[i], wantU[i]) - face[i], 2 * Math.PI));
            most = off < 0.7 ? FASTEST : SIDEWAYS + Math.max(0, 1.05 - off) / 0.35 * (FAST - SIDEWAYS);
        }
        if (v > most) {
            wantU[i] *= most / v;
            wantR[i] *= most / v;
        }
    }

    /** Radians a second: half a turn takes a good third of a second. */
    private static final double TURNS = 8;

    /**
     * Which way he looks after this step. He faces where he runs, a little ahead into his curve, and turns there in a moment,
     * never at once. His head goes to what he watches, as far as a neck turns.
     */
    private void turn(int i) {
        double to = look[i];
        double v = far(vu[i], vr[i]);
        if (rail[i] != null) {
            double du = rail[i].u(t + DT + 0.15) - u[i];
            double dr = rail[i].r(t + DT + 0.15) - r[i];
            if (far(du, dr) > 0.15 * Math.max(1, square[i]) && !(t < downUntil[i])) {
                to = Math.atan2(dr, du);
            }
        } else if (v > square[i] + (square[i] > 0 ? 1.2 : 0)) { // still too quick to stop facing his way
            // Whoever is run over can want what he likes: he turns and goes along.
            double much = v < 2.5 ? 0.4 : Math.min(0.4, 0.5 * v / Math.max(0.1, far(wantU[i], wantR[i])));
            double du = vu[i] + much * wantU[i];
            double dr = vr[i] + much * wantR[i];
            if (v > 2.8 || far(du, dr) > 1.5) {
                to = Math.atan2(dr, du);
                if (reach[i]) {
                    to += Math.max(-0.8, Math.min(0.8, Math.IEEEremainder(look[i] - to, 2 * Math.PI)));
                }
            }
        }
        double most = TURNS * DT;
        face[i] += Math.max(-most, Math.min(most, Math.IEEEremainder(to - face[i], 2 * Math.PI) * 0.5));
        double head = Double.isNaN(eyes[i]) ? 0 : Math.IEEEremainder(eyes[i] - face[i], 2 * Math.PI);
        if (Math.abs(head) > 2.5) {
            // Right behind him: over the shoulder he looks over already.
            head = Math.abs(head) * (neck[i] < 0 ? -1 : 1);
        }
        head = Math.max(-NECK, Math.min(NECK, head));
        neck[i] += Math.max(-1.3 * most, Math.min(1.3 * most, (head - neck[i]) * 0.4));
    }

    /** As far as a head turns in a helmet. */
    private static final double NECK = 1.3;

    /** Two who push each other never go faster than this. */
    static final double PUSH = 2.5;

    /** A blocker and his man are one thing: they go the same way at the same speed, chest to chest, and turn slowly. */
    private void together() {
        for (int e = 0; e < MEN; e++) {
            int b = blocking[e];
            if (b < 0 || t < downUntil[e] || t < downUntil[b] || rail[e] != null || rail[b] != null) {
                continue;
            }
            double du = u[e] - u[b];
            double dr = r[e] - r[b];
            double far = Math.max(0.01, far(du, dr));
            du /= far;
            dr /= far;
            double mu = (wantU[b] + wantU[e]) / 2;
            double mr = (wantR[b] + wantR[e]) / 2;
            // Two who push each other hardly get anywhere: the big men stay about where they met, they don't travel after the ball.
            double much = Math.hypot(mu, mr);
            double most = big[b] || big[e] ? 1.7 : 3.8;
            if (much > most) {
                mu *= most / much;
                mr *= most / much;
            }
            double round = (wantU[b] - wantU[e]) * -dr + (wantR[b] - wantR[e]) * du;
            round = Math.max(-1.6, Math.min(1.6, round)) / 2;
            double near = Math.max(-1.5, Math.min(1.5, (far - CHEST - 0.02) * 4));
            wantU[b] = mu - dr * round + du * near;
            wantR[b] = mr + du * round + dr * near;
            wantU[e] = mu + dr * round - du * near;
            wantR[e] = mr - du * round - dr * near;
            look(b, u[e], r[e]);
            look(e, u[b], r[b]);
            facing(b, PUSH);
            facing(e, PUSH);
            body[e] = Body.BLOCKING;
        }
    }

    /** Two men make a tackle, the others stop a little way off. */
    private void keepAway() {
        if (Double.isNaN(clearU) || t < clearFrom) {
            return;
        }
        for (int i = 0; i < MEN; i++) {
            if (i == carrier || !shy[i] || rail[i] != null || t < downUntil[i]) {
                continue;
            }
            double du = u[i] - clearU;
            double dr = r[i] - clearR;
            double far = Math.max(0.05, far(du, dr));
            if (far < AWAY + 0.4) {
                du /= far;
                dr /= far;
                double in = wantU[i] * du + wantR[i] * dr;
                double out = Math.max(0, Math.min(3.4, (AWAY - far) * 3));
                if (in < out) {
                    lean(i, du * (out - in), dr * (out - in));
                }
            }
        }
    }

    /** Everybody who isn't tackling him leaves the runner's next steps free. */
    private void makeRoom() {
        if (carrier < 0 || rail[carrier] == null) {
            return;
        }
        Path way = rail[carrier];
        double wide = GAP + 0.35;
        for (int i = 0; i < ALL; i++) {
            if (i == carrier || !shy[i] || rail[i] != null) {
                continue;
            }
            for (double ahead = 0.1; ahead < 0.95; ahead += 0.12) {
                double pu = way.u(t + ahead);
                double pr = way.r(t + ahead);
                double du = u[i] - pu;
                double dr = r[i] - pr;
                double far = Math.abs(du) > wide || Math.abs(dr) > wide ? 9 : Math.hypot(du, dr);
                if (far < wide) {
                    double mu = way.u(t + ahead + 0.1) - way.u(t + ahead - 0.1);
                    double mr = way.r(t + ahead + 0.1) - way.r(t + ahead - 0.1);
                    double len = Math.hypot(mu, mr);
                    if (len < 0.05) {
                        break;
                    }
                    // Aside, to the side he is on already.
                    double aside = (-mr * du + mu * dr) >= 0 ? 1 : -1;
                    double much = 5.5 * (wide - far) / wide + 1.8;
                    lean(i, -mr / len * aside * much, mu / len * aside * much);
                    push[i] = Math.max(push[i], 24);
                    break;
                }
            }
        }
    }

    /** How near these two may come to each other just now. */
    private double gap(int a, int b) {
        if (rail[a] != null && t < downUntil[b] || rail[b] != null && t < downUntil[a]) {
            return OVER; // past him by a hair, or he would be shoved along the grass
        }
        if (a == carrier || b == carrier) {
            return shy[a] && shy[b] ? GAP - 0.1 : GRIP;
        }
        if (!shy[a] && a < MEN && !shy[b] && b < MEN) {
            return GAP - 0.1;
        }
        return walking ? PASSING : big[a] && big[b] ? CHEST : GAP;
    }

    private double limit(int i) {
        return i == carrier || i < MEN && !shy[i] ? FASTEST : FAST;
    }

    /** How much of a shove this man takes from that one. Whoever lies there is not pushed along the grass by one who runs past. */
    private double share(int i, int from) {
        return rail[i] != null ? 0 : t < downUntil[i] && rail[from] == null && !(t < downUntil[from]) ? 0.01 : Math.max(0.02, give[i]);
    }

    private void step() {
        double[] fromU = u.clone();
        double[] fromR = r.clone();
        for (int i = 0; i < ALL; i++) {
            if (rail[i] != null) {
                vu[i] = (rail[i].u(t + DT) - u[i]) / DT;
                vr[i] = (rail[i].r(t + DT) - r[i]) / DT;
                continue;
            }
            double du = wantU[i] - vu[i];
            double dr = wantR[i] - vr[i];
            double change = far(du, dr);
            double most = push[i] * DT;
            double part = change > most ? most / change : 1;
            vu[i] += du * part;
            vr[i] += dr * part;
        }
        lookAround(CHEST + 1.7);
        slowDown();
        for (int i = 0; i < ALL; i++) {
            double v = far(vu[i], vr[i]);
            double most = rail[i] == null && v > limit(i) ? limit(i) / v : 1;
            u[i] += vu[i] * most * DT;
            r[i] += vr[i] * most * DT;
        }
        settle(32, 0.03, fromU, fromR);
        for (int k = 0; k < nears; k += 2) {
            double far = Math.abs(u[near[k]] - u[near[k + 1]]) > 1.1 ? 9 : apart(near[k], near[k + 1]);
            wrong += far < 0.8 ? 1 : far < 1.1 ? 0.02 : 0;
        }
        for (int i = 0; i < ALL; i++) {
            vu[i] = (u[i] - fromU[i]) / DT;
            vr[i] = (r[i] - fromR[i]) / DT;
            turn(i);
        }
    }

    /** Those who are near enough to each other to matter in this step, two and two. */
    private final int[] near = new int[ALL * ALL];
    private int nears;

    private void lookAround(double within) {
        nears = 0;
        for (int a = 0; a < ALL; a++) {
            for (int b = a + 1; b < ALL; b++) {
                double du = u[b] - u[a];
                double dr = r[b] - r[a];
                if (du * du + dr * dr < within * within) {
                    near[nears++] = a;
                    near[nears++] = b;
                }
            }
        }
    }

    /** Two who come near each other slow down before they touch, so that nobody has to be shoved hard. */
    private void slowDown() {
        for (int round = 0; round < 3; round++) {
            for (int k = 0; k < nears; k += 2) {
                int a = near[k];
                int b = near[k + 1];
                double du = u[b] - u[a];
                double dr = r[b] - r[a];
                double gap = gap(a, b);
                double far = Math.sqrt(du * du + dr * dr);
                if (far > gap + 1.6 || far < 1e-4) {
                    continue;
                }
                du /= far;
                dr /= far;
                double closing = (vu[a] - vu[b]) * du + (vr[a] - vr[b]) * dr;
                double may = Math.max(0, far - gap) / 0.16;
                double ga = share(a, b);
                double gb = share(b, a);
                if (closing > may && ga + gb > 0) {
                    double much = (closing - may) / (ga + gb);
                    vu[a] -= du * much * ga;
                    vr[a] -= dr * much * ga;
                    vu[b] += du * much * gb;
                    vr[b] += dr * much * gb;
                }
            }
        }
    }

    /**
     * Nobody inside anybody: moves pairs apart until all have their room. From one step to the next nobody is moved farther
     * than he can run ({@code fromU} null: before the beginning, when nobody sees it).
     */
    private void settle(int rounds, double slack, double[] fromU, double[] fromR) {
        for (int round = 0; round < rounds; round++) {
            double worst = 0;
            if (fromU == null || round % 8 == 0) {
                lookAround(CHEST + 1);
            }
            for (int k = 0; k < nears; k += 2) {
                int a = near[k];
                int b = near[k + 1];
                double du = u[b] - u[a];
                double dr = r[b] - r[a];
                double far = Math.sqrt(du * du + dr * dr);
                double gap = gap(a, b);
                if (far >= gap) {
                    continue;
                }
                worst = Math.max(worst, gap - far);
                double ga = share(a, b);
                double gb = share(b, a);
                if (ga + gb <= 0) {
                    ga = 1;
                    gb = 1;
                }
                if (far < 1e-4) {
                    du = (a % 2 == 0 ? 1 : -1) * 1e-3;
                    dr = 1e-3 * (1 + b);
                    far = Math.hypot(du, dr);
                }
                // A gap that grew (he has no part in the play any more) is made up for in a few steps, not in one.
                double wants = fromU == null ? gap - far : Math.min(gap - far, far < 1.3 ? 0.35 : 0.12);
                double much = (wants + 0.002) / far / (ga + gb);
                u[a] -= du * much * ga;
                r[a] -= dr * much * ga;
                u[b] += du * much * gb;
                r[b] += dr * much * gb;
            }
            for (int i = 0; i < ALL; i++) {
                u[i] = Math.max(BACK, Math.min(FRONT, u[i]));
                r[i] = Math.max(-SIDE, Math.min(SIDE, r[i]));
                if (fromU != null && rail[i] == null) {
                    double du = u[i] - fromU[i];
                    double dr = r[i] - fromR[i];
                    double far = far(du, dr);
                    double most = limit(i) * DT;
                    if (far > most) {
                        u[i] = fromU[i] + du / far * most;
                        r[i] = fromR[i] + dr / far * most;
                    }
                }
            }
            if (worst < slack) {
                return;
            }
        }
    }

    /** Whether the man who goes over the side line is shoved (1) or does it alone (-1); 0: nobody goes. */
    int shoved;
    /** Moments with somebody too close to somebody else. */
    private double wrong;

    /** How much went wrong in the scene, 0 when nothing did: men too close to each other, too quick, a tackle without a man. */
    double wrong() {
        double all = wrong;
        for (Mark m : marks) {
            if (m.what == Cue.What.OUT_OF_BOUNDS && m.man >= 0 && shoved != 0) {
                double near = 99;
                for (int k = Math.max(0, (int) (m.t / DT) - 12); k < m.t / DT && k < steps; k++) {
                    for (int e = m.man < 11 ? 11 : 0, last = e + 11; e < last; e++) {
                        near = Math.min(near, Math.hypot(us[k * ALL + e] - us[k * ALL + m.man], rs[k * ALL + e] - rs[k * ALL + m.man]));
                    }
                }
                all += shoved > 0 ? near > 1.65 ? near : 0 : near < 2.2 ? 1 : 0;
            }
        }
        for (Mark m : marks) {
            if ((m.what == Cue.What.TACKLE || m.what == Cue.What.SACK) && m.man >= 0) {
                int k = Math.min(steps - 1, (int) Math.round(m.t / DT)) * ALL;
                double near = 99;
                double second = 99;
                for (int e = m.man < 11 ? 11 : 0, last = e + 11; e < last; e++) {
                    double far = Math.hypot(us[k + e] - us[k + m.man], rs[k + e] - rs[k + m.man]);
                    if (far < near) {
                        second = near;
                        near = far;
                    } else {
                        second = Math.min(second, far);
                    }
                }
                all += near > 1.9 ? 10 + near : second > 2.2 ? 0.4 : 0;
            }
        }
        return all;
    }

    private void save(int k) {
        int at = k * ALL;
        if (at + ALL > us.length) {
            us = Arrays.copyOf(us, us.length * 2);
            rs = Arrays.copyOf(rs, rs.length * 2);
            faces = Arrays.copyOf(faces, faces.length * 2);
            heads = Arrays.copyOf(heads, heads.length * 2);
            bodies = Arrays.copyOf(bodies, bodies.length * 2);
        }
        for (int i = 0; i < ALL; i++) {
            us[at + i] = (float) u[i];
            rs[at + i] = (float) r[i];
            faces[at + i] = (float) face[i];
            heads[at + i] = (float) (face[i] + neck[i]);
            Body b = body[i];
            if (b == null) {
                boolean back = vu[i] * Math.cos(face[i]) + vr[i] * Math.sin(face[i]) < -0.2 * speed(i);
                b = speed(i) <= 0.5 ? Body.STANDING : back ? Body.BACKING : Body.RUNNING;
            }
            bodies[at + i] = (byte) b.ordinal();
        }
    }

    // ---- the ball ----

    /** The ball in every step: place, height, who holds it and his name. */
    record Balls(float[] u, float[] r, float[] h, byte[] holder, String[] name) {
    }

    Balls ball() {
        Balls b = new Balls(new float[steps], new float[steps], new float[steps], new byte[steps], new String[steps]);
        double bu = 0;
        double br = 0;
        double bh = 0;
        double startU = 0;
        double startR = 0;
        double startH = 0;
        int on = -1;
        for (int k = 0; k < steps; k++) {
            double now = k * DT;
            while (on + 1 < legs.size() && legs.get(on + 1).t <= now + 1e-9) {
                on++;
                Leg l = legs.get(on);
                if (on == 0) {
                    bu = l.kind == Ball.HELD ? handU(l.man, k) : l.u;
                    br = l.kind == Ball.HELD ? handR(l.man, k) : l.r;
                    bh = l.kind == Ball.HELD ? handH(l.man, k) : l.h;
                }
                Leg last = on == 0 ? l : legs.get(on - 1);
                if (l.kind == Ball.FLY && last.kind == Ball.FLY && last.man < 0) { // off a post: it has to be seen to get there
                    bu = last.u;
                    br = last.r;
                    bh = last.h;
                }
                startU = bu;
                startR = br;
                startH = bh;
                if (l.kind == Ball.HELD) {
                    // From where it was into his hands in a moment, never with a jump.
                    startU = bu - handU(l.man, k);
                    startR = br - handR(l.man, k);
                }
            }
            Leg l = legs.get(on);
            double since = now - l.t;
            double end = on + 1 < legs.size() ? legs.get(on + 1).t : steps * DT;
            double part = Math.min(1, Math.max(0, since / Math.max(DT, end - l.t)));
            switch (l.kind) {
                case STILL -> {
                    double s = Math.min(1, since / 0.3);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (l.r - startR) * s;
                    bh = startH + (l.h - startH) * s;
                }
                case HELD -> {
                    double far = Math.hypot(startU, startR);
                    double s = Math.max(0, 1 - since / Math.max(0.22, far / 14));
                    bu = handU(l.man, k) + startU * s;
                    br = handR(l.man, k) + startR * s;
                    bh += Math.max(-0.3, Math.min(0.3, handH(l.man, k) - bh));
                }
                case PINNED -> {
                    double s = Math.min(1, since / 0.3);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (rs[k * ALL + l.man] - startR) * s;
                    bh = startH + (l.h - startH) * s;
                }
                case FLY -> {
                    int last = Math.min(steps - 1, (int) Math.round(end / DT));
                    double toU = l.man >= 0 ? handU(l.man, last) : l.u;
                    double toR = l.man >= 0 ? handR(l.man, last) : l.r;
                    double toH = l.man >= 0 ? handH(l.man, last) : l.h;
                    bu = startU + (toU - startU) * part;
                    br = startR + (toR - startR) * part;
                    bh = startH + (toH - startH) * part + 4 * l.top * part * (1 - part);
                }
                case KICKED -> {
                    double at = Math.min(since, airborne(l.h, l.top));
                    double mean = (POSTS - startU) / l.top;
                    // The air slows it down, so that it is over the line and on the grass when it should be.
                    double slows = 2 * (mean - (l.u - startU) / airborne(l.h, l.top)) / (airborne(l.h, l.top) - l.top);
                    bu = startU + (mean + slows * (l.top - at) / 2) * at;
                    br = startR + (l.r - startR) * (bu - startU) / (POSTS - startU);
                    bh = Math.max(0.15, 0.15 + (upward(l.h, l.top) - PULLS * at / 2) * at);
                }
                case LOOSE -> {
                    double s = 1 - (1 - part) * (1 - part);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (l.r - startR) * s;
                    double hop = Math.abs(Math.sin(part * Math.PI * 3)) * l.top * (1 - part) * (1 - part);
                    bh = Math.max(0.15, startH + (0.15 - startH) * Math.min(1, since / 0.25)) + hop;
                }
                case DOWN -> {
                    double s = Math.min(1, since / 0.35);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (l.r - startR) * s;
                    bh = startH + (0.15 - startH) * s * s;
                }
            }
            b.u[k] = (float) bu;
            b.r[k] = (float) br;
            b.h[k] = (float) bh;
            b.holder[k] = (byte) (l.kind == Ball.HELD || l.kind == Ball.PINNED ? l.man : -1);
            b.name[k] = l.name;
        }
        return b;
    }

    /** Where the posts stand. */
    static final double POSTS = 110;
    /** What everything falls with, yards: the sum of it all in a real kick too. */
    private static final double PULLS = 10.7;

    private static double upward(double high, double time) {
        return (high - 0.15) / time + PULLS * time / 2;
    }

    /** How long a kick from the grass is in the air that is so high over the end line after that time. */
    static double airborne(double high, double time) {
        return 2 * upward(high, time) / PULLS;
    }

    private double handU(int man, int k) {
        return us[k * ALL + man] + 0.35 * Math.cos(faces[k * ALL + man]);
    }

    private double handR(int man, int k) {
        return rs[k * ALL + man] + 0.35 * Math.sin(faces[k * ALL + man]);
    }

    private double handH(int man, int k) {
        return switch (Body.values()[bodies[k * ALL + man]]) {
            case THROWING -> 1.9;
            case CATCHING -> 1.6;
            case JOY -> 2.0;
            case FALLING, DIVING -> 0.8;
            case DOWN, RISING -> 0.35;
            default -> 1.15;
        };
    }
}
