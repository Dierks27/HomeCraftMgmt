package com.dierks.homecraft.football.show;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The practice field: twenty-two men who each want to be somewhere, moved in small steps, and never two in one place. Seen
 * as the team that snaps or kicks sees it: u yards from its own goal line, always toward 100, and r yards to its right of the
 * middle of the field. Men 0 to 10 are that team, 11 to 21 the other.
 *
 * <p>Who carries the ball is on rails ({@link #rail}): he is exactly where the tape needs him, and everybody else makes room.
 * The ball's own way is a list of legs, worked out when all the men have moved ({@link #ball}).
 */
final class Drill {

    static final int MEN = Show.MEN;
    /** One step, seconds. */
    static final double DT = 0.05;
    /** What the steps keep between two men's middles; a little more than {@link Show#BODY}, for the moments between steps. */
    static final double GAP = 1.15;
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
        /** Bounces along the grass to a place. */
        LOOSE,
        /** Carried back for the next play. */
        SLIDE
    }

    private record Leg(Ball kind, double t, int man, double u, double r, double h, double top, String name) {
    }

    record Mark(double t, Cue.What what, int man, double u, double r) {
    }

    private record Later(double t, Runnable what) {
    }

    final double[] u = new double[MEN];
    final double[] r = new double[MEN];
    final double[] vu = new double[MEN];
    final double[] vr = new double[MEN];
    final double[] face = new double[MEN];
    final Move[] move = new Move[MEN];
    final Body[] body = new Body[MEN];
    /** Hands off the runner: everybody but the men who bring him down. */
    final boolean[] shy = new boolean[MEN];
    final double[] downUntil = new double[MEN];
    /** Who blocked this man in the last step, or -1. */
    final int[] blockedBy = new int[MEN];
    private final int[] blocking = new int[MEN];
    private final Path[] rail = new Path[MEN];
    private final double[] wantU = new double[MEN];
    private final double[] wantR = new double[MEN];
    private final double[] look = new double[MEN];
    private final double[] push = new double[MEN];
    private final double[] give = new double[MEN];

    /** Who has the ball, or -1. */
    int carrier = -1;
    double t;
    double over = LONGEST;
    /** The roughest the men were ever pushed together (for the tests): the smallest gap a step ended with. */
    double tightest = Double.MAX_VALUE;

    private final List<Leg> legs = new ArrayList<>();
    final List<Mark> marks = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();

    int steps;
    float[] us = new float[MEN * 256];
    float[] rs = new float[MEN * 256];
    float[] faces = new float[MEN * 256];
    byte[] bodies = new byte[MEN * 256];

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
    }

    /** From now on this man goes exactly this way. */
    void rail(int man, Path way) {
        rail[man] = way;
        downUntil[man] = 0;
    }

    void offRail(int man) {
        rail[man] = null;
    }

    Path way(int man) {
        return rail[man];
    }

    // ---- what a man's move says ----

    void run(int man, double toU, double toR, double speed) {
        double du = toU - u[man];
        double dr = toR - r[man];
        double far = Math.hypot(du, dr);
        double v = Math.min(speed, far * 3.2);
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

    void look(int man, double atU, double atR) {
        if (Math.hypot(atU - u[man], atR - r[man]) > 0.3) {
            look[man] = Math.atan2(atR - r[man], atU - u[man]);
        }
    }

    /** How quickly he gets up to speed, yards a second each second. */
    void pushOff(int man, double a) {
        push[man] = a;
    }

    /** How easily he is shoved: 1 like everybody, less for a man who must get somewhere. */
    void give(int man, double easy) {
        give[man] = easy;
    }

    void blocks(int man, int other) {
        blocking[other] = man;
    }

    double apart(int a, int b) {
        return Math.hypot(u[a] - u[b], r[a] - r[b]);
    }

    double speed(int man) {
        return Math.hypot(vu[man], vr[man]);
    }

    // ---- the steps ----

    /** Plays it out until it is over. */
    void play() {
        Arrays.fill(blockedBy, -1);
        settle(400, 0.02);
        Arrays.fill(vu, 0);
        Arrays.fill(vr, 0);
        for (int i = 0; i < MEN; i++) {
            look[i] = face[i];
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
        for (int i = 0; i < MEN; i++) {
            push[i] = 13;
            give[i] = 1;
            body[i] = null;
            if (move[i] != null) {
                move[i].steer(this, i, t);
            } else {
                stop(i);
            }
            if (t < downUntil[i]) {
                body[i] = Body.DOWN;
                stop(i);
                push[i] = 16;
                look[i] = face[i];
            }
        }
        System.arraycopy(blocking, 0, blockedBy, 0, MEN);
        makeRoom();
    }

    /** Everybody who isn't tackling him leaves the runner's next steps free. */
    private void makeRoom() {
        if (carrier < 0 || rail[carrier] == null) {
            return;
        }
        Path way = rail[carrier];
        for (int i = 0; i < MEN; i++) {
            if (i == carrier || !shy[i] || rail[i] != null) {
                continue;
            }
            for (double ahead = 0.1; ahead < 0.75; ahead += 0.15) {
                double pu = way.u(t + ahead);
                double pr = way.r(t + ahead);
                double du = u[i] - pu;
                double dr = r[i] - pr;
                double far = Math.hypot(du, dr);
                if (far < 1.7) {
                    double mu = way.u(t + ahead + 0.1) - way.u(t + ahead - 0.1);
                    double mr = way.r(t + ahead + 0.1) - way.r(t + ahead - 0.1);
                    double len = Math.hypot(mu, mr);
                    if (len < 0.05) {
                        break;
                    }
                    // Aside, to the side he is on already.
                    double aside = (-mr * du + mu * dr) >= 0 ? 1 : -1;
                    double much = 5.5 * (1.7 - far) / 1.7 + 1.5;
                    lean(i, -mr / len * aside * much, mu / len * aside * much);
                    push[i] = Math.max(push[i], 20);
                    break;
                }
            }
        }
    }

    private void step() {
        double[] fromU = u.clone();
        double[] fromR = r.clone();
        for (int i = 0; i < MEN; i++) {
            if (rail[i] != null) {
                u[i] = rail[i].u(t + DT);
                r[i] = rail[i].r(t + DT);
                give[i] = 0;
                continue;
            }
            double du = wantU[i] - vu[i];
            double dr = wantR[i] - vr[i];
            double change = Math.hypot(du, dr);
            double most = push[i] * DT;
            double part = change > most ? most / change : 1;
            vu[i] += du * part;
            vr[i] += dr * part;
            u[i] += vu[i] * DT;
            r[i] += vr[i] * DT;
        }
        tightest = Math.min(tightest, settle(120, 0.03));
        for (int i = 0; i < MEN; i++) {
            vu[i] = (u[i] - fromU[i]) / DT;
            vr[i] = (r[i] - fromR[i]) / DT;
            double v = Math.hypot(vu[i], vr[i]);
            if (v > 9.5) {
                vu[i] *= 9.5 / v;
                vr[i] *= 9.5 / v;
            }
            if (rail[i] != null && v > 0.8 && !(t < downUntil[i])) {
                look[i] = Math.atan2(vr[i], vu[i]);
            }
            double turn = Math.IEEEremainder(look[i] - face[i], 2 * Math.PI);
            double most = 9.0 * DT;
            face[i] += Math.max(-most, Math.min(most, turn * 0.45));
        }
    }

    /** Nobody inside anybody: shoves pairs apart until all have their room; the smallest room left. */
    private double settle(int rounds, double slack) {
        double least = 0;
        for (int round = 0; round < rounds; round++) {
            least = Double.MAX_VALUE;
            for (int a = 0; a < MEN; a++) {
                for (int b = a + 1; b < MEN; b++) {
                    double du = u[b] - u[a];
                    double dr = r[b] - r[a];
                    if (du > GAP || du < -GAP || dr > GAP || dr < -GAP) {
                        continue;
                    }
                    double far = Math.hypot(du, dr);
                    if (far >= GAP) {
                        continue;
                    }
                    least = Math.min(least, far);
                    double ga = rail[a] != null ? 0 : give[a] <= 0 ? 1 : give[a];
                    double gb = rail[b] != null ? 0 : give[b] <= 0 ? 1 : give[b];
                    if (ga + gb <= 0) {
                        ga = 1;
                        gb = 1;
                    }
                    if (far < 1e-4) {
                        du = (a % 2 == 0 ? 1 : -1) * 1e-3;
                        dr = 1e-3 * (1 + b);
                        far = Math.hypot(du, dr);
                    }
                    double much = (GAP + 0.004 - far) / far / (ga + gb);
                    u[a] -= du * much * ga;
                    r[a] -= dr * much * ga;
                    u[b] += du * much * gb;
                    r[b] += dr * much * gb;
                }
            }
            for (int i = 0; i < MEN; i++) {
                u[i] = Math.max(BACK, Math.min(FRONT, u[i]));
                r[i] = Math.max(-SIDE, Math.min(SIDE, r[i]));
            }
            if (least > GAP - slack) {
                break;
            }
        }
        return least;
    }

    private void save(int k) {
        int at = k * MEN;
        if (at + MEN > us.length) {
            us = Arrays.copyOf(us, us.length * 2);
            rs = Arrays.copyOf(rs, rs.length * 2);
            faces = Arrays.copyOf(faces, faces.length * 2);
            bodies = Arrays.copyOf(bodies, bodies.length * 2);
        }
        for (int i = 0; i < MEN; i++) {
            us[at + i] = (float) u[i];
            rs[at + i] = (float) r[i];
            faces[at + i] = (float) face[i];
            Body b = body[i];
            if (b == null) {
                b = speed(i) > 0.9 ? Body.RUNNING : Body.STANDING;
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
                    br = startR + (rs[k * MEN + l.man] - startR) * s;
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
                case LOOSE -> {
                    double s = 1 - (1 - part) * (1 - part);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (l.r - startR) * s;
                    double hop = Math.abs(Math.sin(part * Math.PI * 3)) * l.top * (1 - part) * (1 - part);
                    bh = Math.max(0.15, startH + (0.15 - startH) * Math.min(1, since / 0.25)) + hop;
                }
                case SLIDE -> {
                    double s = part * part * (3 - 2 * part);
                    bu = startU + (l.u - startU) * s;
                    br = startR + (l.r - startR) * s;
                    double up = Math.min(1, Math.min(since / 0.4, (end - now) / 0.4));
                    bh = 0.15 + 0.85 * Math.max(0, up) * Math.min(1, Math.hypot(l.u - startU, l.r - startR));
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

    private double handU(int man, int k) {
        return us[k * MEN + man] + 0.35 * Math.cos(faces[k * MEN + man]);
    }

    private double handR(int man, int k) {
        return rs[k * MEN + man] + 0.35 * Math.sin(faces[k * MEN + man]);
    }

    private double handH(int man, int k) {
        return switch (Body.values()[bodies[k * MEN + man]]) {
            case THROWING -> 1.9;
            case CATCHING -> 1.6;
            case JOY -> 2.0;
            case DOWN -> 0.35;
            default -> 1.15;
        };
    }
}
