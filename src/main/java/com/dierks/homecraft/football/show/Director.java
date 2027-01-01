package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Cue.What;
import com.dierks.homecraft.football.show.Drill.Ball;
import com.dierks.homecraft.football.show.Drill.Move;

import java.util.Arrays;
import java.util.Random;

/**
 * Turns one play of the tape into a scene on the {@link Drill}: who lines up where, who runs which way, when the ball changes
 * hands. Only the ball's places are real (where it was snapped, caught and stopped); everything else is acted, as a real play
 * of that kind looks.
 *
 * <p>Everything here is seen from the team that snaps or kicks ("ours", men 0 to 10): u yards from its own goal line, toward
 * 100; r to its right.
 */
final class Director {

    /** How a man's way with the ball ends. */
    private enum End {
        DOWN, SACK, OUT, SCORE, FUMBLE, KNEE, STAND,
        /** He lies on a loose ball: nobody has to bring him down. */
        FALL
    }

    private static final int QB = 9;
    private static final int RB = 10;
    /** Half the way between the hash marks: the ball is always snapped on them or between. */
    private static final double HASH = 3.08;
    private static final double RUN = 8.0;

    /** So long every scene begins with everybody at the line, seconds. */
    static final double LINED_UP = 0.8;

    final Drill d = new Drill();
    final Role[] role = new Role[Drill.MEN];
    /** When the ball is snapped or kicked off, from the scene's beginning. */
    double snap = LINED_UP;

    private final Play p;
    private final Words w;
    private final Random rng;
    private final Kind kind;
    /** Where it began, where it was caught or came down, where it ended. */
    private final double los;
    private final double xc;
    private final double x1;
    private final double hash;
    /** Whether the scene is an extra point: then it is good or not, never a touchdown. */
    private final boolean extra;
    private final Side ours;
    /** Whether the ball's last holder is one of ours; and whether he scores. */
    private final boolean oursLast;
    private final boolean score;
    private Drill.Balls balls;
    private boolean looseDone;
    private int touched;
    private int lastDowned = -1;
    /** The name of who has the ball. */
    private String nameNow = "";
    /** The names the tape has for the men of this play, by place in the line-up; empty for all others. */
    final String[] cast = new String[Drill.MEN];
    /** When the play was dead, for the officials. */
    private final double[] dead = {Double.NaN};

    Director(Play p, long seed, boolean extra) {
        this.p = p;
        this.extra = extra;
        this.w = new Words(p);
        this.rng = new Random(seed);
        this.kind = p.kind();
        this.ours = p.offense() == Side.NONE ? Side.HOME : p.offense();
        d.ours = ours.way();
        double start = u(p.x0());
        this.los = Double.isNaN(start) ? 50 : clamp(start, 1, 99.5);
        double[] marks = {-HASH, -1.2, 0, 1.2, HASH};
        this.hash = kind == Kind.KICKOFF ? 0 : marks[rng.nextInt(marks.length)];
        this.score = p.td() != Side.NONE;
        boolean theirs = kind == Kind.INTERCEPTION || kind == Kind.PUNT || kind == Kind.KICKOFF;
        if (score) {
            oursLast = p.td() == ours;
        } else if (p.recovered() != Side.NONE) {
            oursLast = p.recovered() == ours;
        } else {
            oursLast = kind == Kind.FUMBLE || !theirs && w.fumbled ? !p.turnover() : !theirs;
        }
        double end = u(p.x1());
        end = Double.isNaN(end) ? los : clamp(end, -9, 109);
        if (score) {
            end = oursLast ? 100 : 0;
        } else if (p.safety()) {
            end = Math.min(end, -1);
        }
        this.x1 = end;
        double c = u(p.xc());
        this.xc = Double.isNaN(c) ? c : clamp(c, -8, 109);
        Arrays.fill(d.shy, true);
        Arrays.fill(cast, "");
    }

    /** The ball's way, once the scene has been played. */
    Drill.Balls ballTrack() {
        if (balls == null) {
            balls = d.ball();
        }
        return balls;
    }

    private double u(double x) {
        return ours.way() == 1 ? x : 100 - x;
    }

    /** Sets the scene and says what happens; then {@code d.play()} runs it. */
    void direct() {
        switch (kind) {
            case RUN, FUMBLE -> {
                if (kind == Kind.FUMBLE && w.punt || w.muffed && w.punt) {
                    punt();
                } else if (kind == Kind.FUMBLE && w.kickoff) {
                    kickoff();
                } else if (kind == Kind.FUMBLE && w.pass) {
                    pass(Kind.PASS);
                } else if (kind == Kind.FUMBLE && (w.sacked || !w.run && !w.scramble && xc < los + 0.5)) {
                    // The passer himself lost it.
                    sack();
                } else {
                    run();
                }
            }
            case PASS, INCOMPLETE, INTERCEPTION -> pass(kind);
            case SACK -> sack();
            case KNEEL -> kneel();
            case SPIKE -> spike();
            case PUNT -> punt();
            case KICKOFF -> kickoff();
            case FIELD_GOAL -> fieldGoal();
            default -> {
                scrimmage(true, false, 1);
                ballAt(los, hash);
                d.over = 2;
            }
        }
    }

    /** Only the line-up, and wait. */
    void lineUp() {
        switch (kind) {
            case PUNT -> puntLine(85);
            case KICKOFF -> kickLine(false);
            case FIELD_GOAL -> goalLine();
            default -> scrimmage(true, false, 1);
        }
        ballAt(los, hash);
        d.over = 0.5;
    }

    // ---- line-ups ----

    private void put(int man, double ahead, double right, Role what) {
        d.u[man] = clamp(los + ahead, -9, 109);
        d.r[man] = clamp(hash + right, -25, 25);
        d.face[man] = man < 11 ? 0 : Math.PI;
        role[man] = what;
        d.big[man] = what.big();
        d.move[man] = Moves.SET;
    }

    private void wide(int man, double ahead, double r, Role what) {
        put(man, ahead, 0, what);
        d.r[man] = clamp(r, -24.5, 24.5);
    }

    /** The two in stripes: so far behind and beyond the ball, and beside it. */
    private void stripes(double behind, double aside, double beyond, double other) {
        double[][] all = {{behind, aside}, {beyond, other}};
        for (int k = 0; k < Show.OFFICIALS; k++) {
            int i = Drill.MEN + k;
            d.u[i] = clamp(los + all[k][0], -11, 110.5);
            d.r[i] = clamp(hash * 0.5 + all[k][1], -25, 25);
            d.face[i] = k == 0 ? 0 : Math.PI;
            d.move[i] = Moves.watch(all[k][0], all[k][1], dead);
        }
    }

    /** Two of the same line stand this far apart. */
    private static final double BESIDE = 2;
    /**
     * The two lines are this far from the ball: nobody's helmet, as he is drawn, comes nearer than about three quarters of a
     * yard, so that before the snap one sees a strip of grass between them with the ball in it.
     */
    static final double LINE = 2.1;
    /** So far behind his center a passer stands who takes the ball out of his hands, and so long it is on its way to him. */
    private static final double UNDER = LINE + 1.6;
    private static final double HANDED = 0.17;

    /** The usual eleven against eleven. {@code strong}: the side of the tight end, 1 right, -1 left. */
    private void scrimmage(boolean gun, boolean heavy, int strong) {
        put(0, -LINE, 0, Role.CENTER);
        put(1, -LINE, -BESIDE, Role.GUARD);
        put(2, -LINE, BESIDE, Role.GUARD);
        put(3, -LINE - 0.15, -2 * BESIDE, Role.TACKLE);
        put(4, -LINE - 0.15, 2 * BESIDE, Role.TACKLE);
        put(5, -LINE - 0.1, strong * 3 * BESIDE, Role.TIGHT_END);
        double far = 19 + rng.nextDouble() * 3;
        if (heavy) {
            put(6, -LINE - 0.1, -strong * 3 * BESIDE, Role.TIGHT_END);
            wide(7, -LINE - 0.4, strong * (far - 4), Role.RECEIVER);
            put(8, -5, 0, Role.RUNNING_BACK);
        } else {
            wide(6, -LINE, -strong * far, Role.RECEIVER);
            wide(7, -LINE - 0.7, strong * far, Role.RECEIVER);
            wide(8, -LINE - 0.8, hash + (rng.nextInt(3) == 0 ? strong * 10.5 : -strong * 9), Role.RECEIVER);
        }
        put(QB, gun ? -5.5 : -UNDER, 0, Role.QUARTERBACK);
        put(RB, gun ? -5.6 : -7.6, gun ? (rng.nextBoolean() ? 2 : -2) : 0, Role.RUNNING_BACK);

        double shade = rng.nextDouble() * 0.6 - 0.3;
        put(11, LINE, -5 + shade, Role.DEFENSIVE_END);
        put(12, LINE, -1.6 + shade, Role.DEFENSIVE_TACKLE);
        put(13, LINE, 1.8 + shade, Role.DEFENSIVE_TACKLE);
        put(14, LINE, 5 + shade, Role.DEFENSIVE_END);
        double room = 108.5 - los;
        put(15, Math.min(5.3, room * 0.55), -2.8, Role.LINEBACKER);
        put(16, Math.min(5.3, room * 0.55), 2.8, Role.LINEBACKER);
        if (heavy) {
            put(17, LINE + 0.1, strong * 7.4, Role.LINEBACKER);
        } else {
            wide(17, Math.min(4.2, room * 0.5), d.r[8] * 0.94, Role.CORNERBACK);
        }
        double off = Math.min(rng.nextInt(3) == 0 ? LINE : 5.5 + rng.nextDouble() * 1.8, room * 0.6);
        wide(18, heavy ? 4 : off, heavy ? hash - strong * 7.8 : d.r[6] * 0.97, Role.CORNERBACK);
        wide(19, off, d.r[7] * 0.97, Role.CORNERBACK);
        if (gun && !heavy && !extra && rng.nextInt(4) == 0) {
            inMotion();
        }
        double depth = heavy ? 7 : 11.5;
        wide(20, Math.min(depth, room * 0.8), hash - 6.5, Role.SAFETY);
        wide(21, Math.min(depth + 1, room * 0.85), hash + 7, Role.SAFETY);
        stripes(-12, 4, 15.5, -1);
    }

    /** Where the third receiver runs from before the snap, or null: now and then one is in motion. */
    private Path motion;

    /**
     * He comes in from outside, his corner along with him; or he runs all the way over from the other side, between the line and
     * the passer. The ball waits for him.
     */
    private void inMotion() {
        double u = d.u[8];
        double r = d.r[8];
        double side = Math.signum(r - hash);
        boolean over = rng.nextInt(3) == 0;
        double begins = 0.4;
        if (over) {
            double from = hash - side * 10;
            double ends = begins + Math.abs(r - from) / 5.6 + 0.3;
            double gap = los - LINE - 1.8;
            motion = new Path(new double[]{0, begins, begins + (ends - begins) * 0.3, begins + (ends - begins) * 0.7, ends},
                    new double[]{u, u, gap, gap, u}, new double[]{from, from, hash - side * 4, hash + side * 4, r}, 5, 0, 0);
        } else {
            double from = r + side * 5.5;
            motion = new Path(new double[]{0, begins, begins + 1.4}, new double[]{u - 0.8, u - 0.8, u}, new double[]{from, from, r}, 3, 0, 0);
        }
        snap = motion.end() + 0.45;
        comesWith = over ? 0 : 5.2 * side;
    }

    private double comesWith;

    private void setInMotion() {
        d.u[8] = motion.u(0);
        d.r[8] = motion.r(0);
        double set = motion.end();
        d.move[8] = Moves.then(Moves.SET, 0.4, Moves.then(Moves.follow(motion, null, 0), set + 0.15, Moves.SET));
        d.at(set + 0.15, () -> d.face(8, 0));
        if (comesWith != 0) {
            double u = d.u[17];
            double r = d.r[17];
            d.r[17] = r + comesWith;
            d.move[17] = Moves.then(Moves.SET, 0.65, Moves.then(Moves.arrive(u, r, set + 0.25, 6, null), set + 0.25, Moves.SET));
            d.at(set + 0.25, () -> d.face(17, Math.PI));
        }
    }

    private void ballAt(double u, double r) {
        d.leg(Ball.STILL, -1, u, r, 0.15, 0, "");
    }

    /** The snap: through the air to a man behind, and everybody goes. */
    private void snapTo(int man, double fly, Runnable then) {
        ballAt(los, hash);
        if (motion != null) {
            setInMotion();
        }
        d.at(snap, () -> {
            d.mark(What.SNAP, 0, los, hash);
            d.leg(Ball.FLY, man, 0, 0, 0, fly > 0.5 ? 0.5 : 0.15, "");
            d.snap = snap;
            then.run();
            for (int i = 0; i < Drill.MEN; i++) {
                if (i != man && i != RB) {
                    d.wakes[i] = snap + wait(role[i]) * (0.4 + 0.6 * rng.nextDouble());
                }
            }
        });
    }

    /** So long a man at most needs to see that the ball is gone: the line knows the count, the others watch. */
    private static double wait(Role what) {
        return switch (what) {
            case CENTER -> 0;
            case GUARD, TACKLE, TIGHT_END, COVER, HOLDER -> 0.1;
            case RECEIVER, GUNNER, DEFENSIVE_END, DEFENSIVE_TACKLE, RUSHER -> 0.18;
            case CORNERBACK -> 0.32;
            default -> 0.5;
        };
    }

    private void named(int man, String name) {
        if (cast[man].isEmpty() && name != null && called(name, man < 11 ? 0 : 11) < 0) {
            cast[man] = name;
        }
    }

    /** Who of those eleven has that name already, or -1. */
    private int called(String name, int from) {
        for (int i = from; i < from + 11; i++) {
            if (!name.isEmpty() && cast[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** That one of the names the play has, as the scorers write it when they do, or nothing. */
    private String who(int k) {
        return k < 0 || k >= p.who().size() ? "" : p.facts().men().size() == p.who().size() ? p.facts().men().get(k).name() : p.who().get(k);
    }

    private String nextName() {
        return touched < p.who().size() ? p.who().get(touched++) : "";
    }

    /** The next one of those who have the ball in turn has it, his name over him and on him. */
    private void next(int man) {
        if (touched < p.facts().men().size() && p.facts().men().get(touched).side() == (man < 11 ? ours.other() : ours)) {
            // That name belongs to somebody of the other team.
            touched++;
            give(man, "");
            return;
        }
        named(man, who(touched));
        give(man, nextName());
    }

    /** He is one of those the scorers name for the tackle, the push or the pass that was broken up. */
    private void stopper(int man, int k) {
        if (k < p.facts().stoppers().size() && p.facts().stoppers().get(k).side() == (man < 11 ? ours : ours.other())) {
            named(man, p.facts().stoppers().get(k).name());
        }
    }

    private void give(int man, String name) {
        nameNow = name;
        d.leg(Ball.HELD, man, 0, 0, 0, 0, name);
    }

    // ---- from scrimmage ----

    /** The line against the rush while somebody drops back. */
    private void protect(int at, boolean collapse) {
        int[] rush = {11, 12, 13, 14};
        int[] block = {3, 1, 2, 4};
        for (int k = 0; k < 4; k++) {
            boolean end = k == 0 || k == 3;
            // Step by step they push the pocket back, the ends round its outside quicker than the big two in the middle.
            double held = collapse ? 1.9 : (end ? 1.7 : 1.1) + rng.nextDouble() * 0.5;
            d.move[block[k]] = Moves.block(rush[k], at, 0, 0.1, 5.2);
            d.move[rush[k]] = Moves.rush(at, 5.6, held, 2.5, k == 0 ? -2.2 : k == 3 ? 2.2 : 0);
        }
        d.move[0] = Moves.second(rng.nextBoolean() ? 12 : 13, at);
    }

    private void run() {
        int side = p.side() != 0 ? p.side() : 0;
        int gap = w.gap >= 0 ? w.gap : side == 0 ? 0 : 1 + rng.nextInt(3);
        if (gap > 0 && side == 0) {
            side = rng.nextBoolean() ? 1 : -1;
        }
        double gain = x1 - los;
        boolean heavy = !w.shotgun && !w.scramble && (p.togo() > 0 && p.togo() <= 1 || los > 96 || rng.nextInt(4) == 0);
        boolean gun = w.shotgun || w.scramble || w.direct || !heavy && rng.nextInt(3) > 0;
        scrimmage(gun, heavy, side != 0 && rng.nextInt(3) > 0 ? side : rng.nextBoolean() ? 1 : -1);
        int way = side != 0 ? side : rng.nextBoolean() ? 1 : -1;
        // Between two of the line, or around its end.
        double hole = switch (gap) {
            case 0 -> way * 0.5 * BESIDE;
            case 1 -> side * 1.5 * BESIDE;
            case 2 -> side * 2.5 * BESIDE;
            default -> side * (8.6 + rng.nextDouble() * 2);
        };
        double[] fumble = fumbleSpot(x1);
        double toU = fumble != null ? fumble[0] : x1;
        double toR = clamp(hash + hole + side * Math.min(9, Math.max(0, gain) * 0.35) + (rng.nextDouble() - 0.5) * Math.min(8, Math.abs(gain) * 0.6), -23, 23);

        if (w.scramble) {
            double away = way * (5 + rng.nextDouble() * 2);
            snapTo(QB, 0.35, () -> {
                protect(QB, true);
                routes(-1, null, 0);
                d.move[QB] = Moves.drop(Math.max(-8.5, los - 7.6), hash, 5);
            });
            d.at(snap + 0.35, () -> next(QB));
            d.at(snap + 1.7, () -> carry(QB, toU, clamp(toR + away, -24, 24), w.over && fumble == null,
                    new double[][]{{los - 6.5, hash + way * 4.5}, {los - 0.5, hash + way * (11 + gap)}}, false, 7.4));
            return;
        }

        // A quarterback who runs has it from the snap on and keeps it: nobody hands it to a man of his own name.
        boolean keeps = w.direct || p.keeper();
        int runner = keeps ? QB : RB;
        double hand = gun ? 0.75 : 1.05;
        double meshU = gun ? los - 4.6 : los - 5.6;
        double meshR = hash + way * 0.55;
        double[][] via = gain < -1 ? new double[0][] : new double[][]{{los - 0.4, hash + hole}, {los + Math.min(2.4, Math.max(0.3, gain * 0.6)), hash + hole * 1.05}};
        if (keeps) {
            boolean sneak = !gun && gap == 0 && gain < 4;
            double go = sneak ? 0.24 : gun ? 0.75 : 0.95;
            int fake = -way;
            snapTo(QB, gun ? 0.3 : HANDED, () -> {
                runBlocks(QB, way, gap);
                if (sneak) {
                    d.move[RB] = Moves.go(los - 5, hash, 3);
                } else {
                    // He holds it out to the back, who runs into the line with nothing; or the back goes before him.
                    d.move[QB] = Moves.go(gun ? los - 5.2 : los - 5, hash + way * 0.6, 4);
                    d.move[RB] = rng.nextBoolean() ? Moves.block(way > 0 ? 16 : 15, QB, 3.5, 1.2, 6.5)
                            : Moves.then(Moves.arrive(los - 4.2, hash + fake * 1.2, snap + go, 7.5, null), snap + go, Moves.go(los + 2, hash + fake * 3.4, 5));
                }
            });
            d.at(snap + (gun ? 0.3 : HANDED), () -> next(QB));
            d.at(snap + go, () -> carry(QB, toU, toR, w.over && fumble == null, via, true, sneak ? 4.2 : 7.6));
            return;
        }
        snapTo(QB, gun ? 0.3 : HANDED, () -> {
            runBlocks(runner, way, gap);
            d.move[QB] = Moves.arrive(gun ? los - 5 : los - 5.2, meshR - way * 1.75, snap + hand - (gun ? 0.35 : 0.45), 4.8, Body.GIVING); // there, his feet still, and holds it out
            d.move[RB] = Moves.arrive(meshU, meshR, snap + hand - 0.05, 7.5, null);
        });
        d.at(snap + (gun ? 0.3 : HANDED), () -> give(QB, ""));
        d.at(snap + hand, () -> {
            d.mark(What.HANDOFF, RB, d.u[RB], d.r[RB]);
            next(RB);
            carry(RB, toU, toR, w.over && fumble == null, via, true, RUN);
            // Carries out his fake, away from it all.
            d.move[QB] = Moves.go(los - 8, hash - way * 5, 3.5);
        });
    }

    private void runBlocks(int runner, int way, int gap) {
        double ahead = 3.5;
        int[] rush = {11, 12, 13, 14};
        int[] block = {3, 1, 2, 4};
        for (int k = 0; k < 4; k++) {
            d.move[block[k]] = Moves.block(rush[k], runner, ahead, 1.7, 5);
            d.move[rush[k]] = Moves.rush(runner, 4.6, 1.0, 1.9, 0);
        }
        // The center and the ends go on to the linebackers; the men outside keep their corners busy.
        d.move[0] = Moves.block(way > 0 ? 16 : 15, runner, ahead, 1.0, 5.5);
        d.move[5] = Moves.block(d.r[5] > hash ? 16 : 15, runner, ahead, 1.0, 5.5);
        boolean heavy = role[17] == Role.LINEBACKER;
        if (heavy) {
            d.move[5] = Moves.block(17, runner, ahead, 1.0, 5);
            d.move[6] = Moves.block(18, runner, ahead, 0.8, 5);
            d.move[8] = Moves.block(way > 0 ? 15 : 16, runner, ahead, 1.2, 6);
        } else {
            d.move[6] = Moves.block(18, runner, ahead, 0.6, 5.5);
            d.move[8] = Moves.block(17, runner, ahead, 0.6, 5.5);
        }
        d.move[7] = Moves.block(19, runner, ahead, 0.6, 5.5);
        for (int e = 15; e < 22; e++) {
            d.move[e] = Moves.chase(Drill.AWAY + rng.nextDouble(), e < 18 ? 5.2 : 4.2, 0.35 + rng.nextDouble() * 0.3, new boolean[1]);
        }
    }

    /**
     * Everybody but the target runs a route (or stays in to help), each with somebody on him.
     *
     * @param off the place they are to be away from at that time, or null
     */
    private void routes(int target, double[] off, double when) {
        int stay = target == RB ? 5 : rng.nextInt(3) == 0 ? 5 : RB;
        for (int m : new int[]{5, 6, 7, 8, RB}) {
            if (m == target) {
                continue;
            }
            if (m == stay) {
                // Stays in and helps, but every man of the rush has his blocker already.
                d.move[m] = Moves.second(d.r[m] > hash ? 14 : 11, QB);
                continue;
            }
            Path way = route(m);
            for (int again = 0; off != null && again < 5 && Math.hypot(way.u(when) - off[0], way.r(when) - off[1]) < 10; again++) {
                way = route(m);
            }
            // Nobody stops when his route is over: he works himself free until the ball is thrown.
            d.move[m] = Moves.looksBack(Moves.then(Moves.follow(way, null, 0), way.end() - 0.1, Moves.open(way, hash)), way.end() - 0.2, QB);
        }
        coverage(target, false);
    }

    /** One of the routes everybody knows, from where he stands. */
    private Path route(int m) {
        double in = d.r[m] > hash ? -1 : 1;
        // Steps ahead and toward the inside (outside when less than nothing).
        double[][] all = {
                {18, 0, 34, 0}, {11, 0, 24, 6}, {11, 0, 21, -5}, {9, 0, 9.5, -5}, {10, 0, 10.5, 9}, {11, 0, 8.5, 1.5},
                {3, 0, 10, 7}, {2.5, 1, 4.5, 14}, {5, 0, 5.5, -4}
        };
        double[] a = all[rng.nextInt(all.length)];
        if (m == RB) {
            a = new double[]{4, -4, 6, -10};
        }
        double u0 = d.u[m];
        double r0 = d.r[m];
        double most = 108.5;
        double bu = Math.min(most - 1, u0 + a[0]);
        double br = clamp(r0 + in * a[1], -25, 25);
        double eu = Math.min(most, u0 + a[2]);
        double er = clamp(r0 + in * a[3], -25, 25);
        double v = 6.6 + rng.nextDouble();
        double t1 = snap + 0.35 + Math.hypot(bu - u0, br - r0) / v;
        double t2 = t1 + 0.1 + Math.hypot(eu - bu, er - br) / v;
        return new Path(new double[]{snap + 0.05, t1, t2}, new double[]{u0, bu, eu}, new double[]{r0, br, er}, 3, 0, 0);
    }

    private void coverage(int target, boolean beaten) {
        int[][] pairs = {{18, 6}, {19, 7}, {17, 8}};
        for (int[] c : pairs) {
            if (role[c[0]] == Role.LINEBACKER) {
                d.move[c[0]] = Moves.zone(los + 5, hash + Math.signum(d.r[c[0]] - hash) * 7, QB);
                continue;
            }
            boolean late = beaten && c[1] == target;
            double in = d.r[c[1]] > 0 ? -1 : 1;
            d.move[c[0]] = Moves.cover(c[1], d.u[c[0]] - d.u[c[1]], late ? -1.9 : 1.2 + rng.nextDouble(), in, late ? 3.2 : 1.9);
        }
        int near = d.r[5] > hash ? 16 : 15;
        int other = near == 16 ? 15 : 16;
        d.move[near] = target == 5 ? Moves.cover(5, 4.5, beaten ? -1.8 : 1.3, 1, 1.8) : Moves.zone(los + 6, hash + (near == 16 ? 5 : -5), QB);
        d.move[other] = target == RB ? Moves.cover(RB, 8, 1.8, 0, 1.6) : Moves.zone(los + 6.5, hash + (other == 16 ? 4 : -4), QB);
        d.move[20] = Moves.deep(-9, 6, 8, 5);
        d.move[21] = Moves.deep(9, 7, 8, 5);
    }

    private void pass(Kind how) {
        boolean lost = kind == Kind.FUMBLE;
        double gain = (lost && !Double.isNaN(xc) ? xc : x1) - los;
        double cu = lost ? Double.NaN : xc;
        if (Double.isNaN(cu)) {
            cu = how == Kind.PASS ? los + (gain > 0 ? gain * (0.35 + 0.5 * rng.nextDouble()) : Math.min(0, gain) - 1)
                    : los + (w.deep ? 17 + rng.nextDouble() * 14 : 4 + rng.nextDouble() * 9);
            cu = clamp(cu, -7, 107);
        }
        double depth = cu - los;
        boolean gun = w.shotgun || rng.nextInt(4) > 0;
        scrimmage(gun, false, rng.nextBoolean() ? 1 : -1);
        boolean away = how == Kind.INCOMPLETE && w.toNobody;
        int target = target(depth, p.side());
        named(QB, who(0));
        if (!away && how != Kind.INTERCEPTION) {
            named(target, who(1));
        }
        double cr = catchAcross(target, p.side());
        if (w.over && how == Kind.PASS && x1 - cu < 7 && p.side() != 0) {
            cr = p.side() * (20 + rng.nextDouble() * 3.5);
        }
        if (depth < 3.5 && depth > -4 && Math.abs(cr - hash) < 8.5) {
            // Not into the heap at the line, where nobody would see it: out beside it.
            int to = p.side() != 0 ? p.side() : d.r[target] >= hash ? 1 : -1;
            cr = hash + to * (8.5 + rng.nextDouble() * 3);
        }
        double throwAt = clamp(1.35 + Math.max(0, depth) * 0.045 + rng.nextDouble() * 0.35, 1.4, 2.9);
        double pocket = clamp(los - 7.2, -8.5, 109);
        // The route decides whether he can be there: a little later, or a little nearer to where he lined up.
        double lined = d.r[target];
        double fly = 0;
        for (int tries = 0; tries < 14; tries++) {
            double far = Math.hypot(cu - pocket, cr - hash);
            fly = Math.max(0.28, far / (depth > 30 ? 20.5 : 23));
            if (away) {
                fly = Math.max(fly, Math.hypot(cu - pocket, 27.9 + Math.abs(hash)) / 23);
            }
            double time = throwAt + fly - 0.25;
            if (Math.hypot(cu - d.u[target], cr - lined) / time <= 7.9) {
                break;
            }
            if (throwAt < (depth > 30 ? 3.6 : 2.9)) {
                throwAt += 0.12;
            } else {
                cr += (lined - cr) * 0.25;
            }
        }
        double caught = snap + throwAt + fly;
        boolean beaten = how == Kind.PASS && (Math.abs(x1 - cu) > 6 || score) || how == Kind.INCOMPLETE && !w.defended;
        double[] point = {cu, cr};
        // He gets away with it: then the others are a step farther off when he has it, as far as their routes allow.
        boolean gone = how == Kind.INTERCEPTION && !oursLast && !w.touchback && (score || cu - x1 > 8)
                || how == Kind.PASS && (score ? 100 - cu > 8 : x1 - cu > 10);
        // Who picks it off knows it from the snap: he drops back to the spot and is there when the ball is.
        int thief = how == Kind.INTERCEPTION ? thief(cu, cr) : -1;
        if (thief >= 0) {
            back(thief, cu, cr, caught - snap - 0.4);
        }
        int line = p.side() != 0 ? p.side() : d.r[target] >= 0 ? 1 : -1;
        double top = arc(fly);
        double fly_ = fly;
        // Now and then he has all day; mostly the pocket gets narrow and he steps up and aside, and now and then one nearly has him.
        int heat = rng.nextInt(10);
        double leaves = throwAt;
        int rusher = rng.nextBoolean() ? 11 : 14;
        double slides = heat < 3 ? 0 : (rusher == 11 ? 1 : -1) * (1.3 + rng.nextDouble() * 0.9);
        double stands = hash + slides;

        snapTo(QB, gun ? 0.32 : HANDED, () -> {
            protect(QB, false);
            routes(target, gone ? point : null, caught);
            coverage(target, beaten);
            d.move[QB] = Moves.then(Moves.drop(pocket, hash, gun ? 3.4 : 5), snap + 1.15, Moves.drop(pocket + (slides == 0 ? 0.3 : 1), stands, 2.6));
            double short_ = how == Kind.INTERCEPTION ? 1.7 : 0;
            d.move[target] = Moves.looksBack(Moves.follow(routeTo(target, point[0] - short_, point[1], caught), Body.CATCHING, away ? 1e9 : caught - 0.3),
                    caught - Math.min(0.8, fly_), QB);
            if (thief >= 0) {
                breaksOnIt(thief, point, caught, () -> {
                    d.rail(thief, new Path(new double[]{d.t, caught}, new double[]{d.u[thief], point[0]}, new double[]{d.r[thief], point[1]}, 2,
                            d.vu[thief], d.vr[thief]));
                    d.move[thief] = new Busy((dr, i, t) -> {
                        dr.look(i, pocket, hash);
                        dr.body[i] = t > caught - 0.3 ? Body.CATCHING : null;
                    });
                });
            }
        });
        d.at(snap + (gun ? 0.32 : HANDED), () -> next(QB));
        if (heat > 6 && throwAt > 1.6) {
            // This one gets past his man and is a step too late: he throws himself at the passer when the ball is gone.
            d.at(snap + throwAt - 0.8, () -> {
                d.hunts[rusher] = true;
                double beside = rusher == 11 ? -1 : 1;
                Move comes = Moves.arrive(pocket + 2.4, stands + beside * 1.5, snap + leaves + 0.12, 7.6, Body.CATCHING);
                d.move[rusher] = new Busy(Moves.then(comes, snap + leaves + 0.12, Moves.hold()));
                d.at(snap + leaves + 0.14, () -> {
                    if (d.apart(rusher, QB) < 3.4) {
                        d.dive(rusher, d.t + 1.2);
                    }
                });
            });
        }
        d.at(snap + throwAt - 0.55, () -> {
            // One step up, his eyes on his man, and the arm; then he looks after it.
            double from = d.t;
            d.move[QB] = Moves.then((dr, i, t) -> {
                if (t < from + 0.2) {
                    dr.run(i, pocket + 1.3, stands, 2);
                } else {
                    dr.stop(i); // his feet are down when he throws
                }
                dr.look(i, point[0], point[1]);
                dr.facing(i, 3);
                if (t > from + 0.3) {
                    dr.body[i] = Body.THROWING;
                }
            }, from + 0.9, Moves.watchIt(point[0], point[1]));
        });
        d.at(snap + throwAt, () -> {
            d.mark(What.THROW, QB, d.u[QB], d.r[QB]);
            if (away) {
                d.leg(Ball.FLY, -1, point[0], line * 27.9, 0.15, top, "");
            } else if (how == Kind.INCOMPLETE && !w.defended) {
                double long_ = rng.nextInt(4) == 0 ? -1.6 : 2.2;
                d.leg(Ball.FLY, -1, clamp(point[0] + long_, -10, 110), clamp(point[1] + (rng.nextDouble() - 0.5) * 2.4, -27, 27), 0.15, top, "");
            } else if (how == Kind.INCOMPLETE) {
                d.leg(Ball.FLY, -1, point[0], point[1], 1.4, top, "");
            } else if (how == Kind.PASS) {
                d.leg(Ball.FLY, target, 0, 0, 0, top, "");
            } else {
                d.leg(Ball.FLY, thief, 0, 0, 0, top, "");
                d.at(caught, () -> {
                    if (gone && d.apart(target, thief) < 3.4) {
                        // He threw himself at it too, and lies there.
                        d.dive(target, d.t + 1.3);
                    }
                    picked(thief);
                });
            }
            if (how == Kind.INCOMPLETE && w.defended && !away) {
                int hand = thief(point[0], point[1]);
                stopper(hand, 0);
                d.move[hand] = Moves.arrive(point[0] + 0.3, point[1] + (d.r[hand] > point[1] ? 1.5 : -1.5), caught, 9.2, Body.CATCHING);
            }
            // The others see it fly. (Not when it is there already: then they have something else to do.)
            d.at(d.t + 0.3, () -> {
                if (d.t > caught - 0.02) {
                    return;
                }
                for (int e : new int[]{15, 16, 20, 21}) {
                    if (e != busy(target) && !(d.move[e] instanceof Busy)) {
                        double far = gone && how == Kind.PASS ? 2.2 : 1;
                        d.move[e] = Moves.arrive(point[0] + (d.u[e] > point[0] ? 3 : -3) * far, point[1] + (d.r[e] > point[1] ? 2.5 : -2.5) * far, caught + 0.7, 7.2, null);
                    }
                }
                // Those it isn't for turn round and run there too: a block, a loose ball, or only to see.
                for (int m : new int[]{5, 6, 7, 8, RB}) {
                    if (m != target && d.blocking(m) < 0) {
                        double after = d.t + 0.25 * rng.nextDouble();
                        Move was = d.move[m];
                        d.move[m] = Moves.then(was, after, Moves.toward(point[0], point[1], gone ? 9 : 6.5));
                    }
                }
            });
            if (how == Kind.PASS && !score && Math.abs(x1 - point[0]) < 7) {
                // Caught, but not for long: the nearest one is on his way already.
                int near = thief(x1, point[1]);
                d.move[near] = new Busy(Moves.arrive(x1 + 2, point[1] + (d.r[near] > point[1] ? 1.4 : -1.4), caught + 0.3, 9, null));
            }
        });
        if (how == Kind.PASS) {
            d.at(caught, () -> {
                d.mark(What.CATCH, target, d.u[target], d.r[target]);
                next(target);
                int cover = busy(target);
                if (gone && cover >= 0 && d.apart(cover, target) < 3.4) {
                    // He went for the ball and not for the man, and lies there.
                    d.dive(cover, d.t + 1.3);
                }
                double[] fumble = fumbleSpot(Math.max(x1, d.u[target] + 2));
                double toU = fumble != null ? fumble[0] : x1;
                double toR = clamp(d.r[target] + d.vr[target] * 0.5 + (rng.nextDouble() - 0.5) * Math.min(14, Math.abs(toU - d.u[target])), -24, 24);
                carry(target, toU, toR, w.over && fumble == null, null, false, RUN);
            });
        } else if (how == Kind.INCOMPLETE) {
            d.at(caught, () -> {
                double bu = away ? point[0] : point[0] + (w.defended ? 0 : 1.6);
                double br = away ? line * 27.9 : point[1];
                d.mark(What.INCOMPLETE, target, bu, br);
                if (extra) {
                    d.told = d.t;
                    d.mark(What.NO_GOOD, target, bu, br);
                }
                double[] last = {bu + 2.6 + rng.nextDouble(), br + (rng.nextDouble() - 0.5) * 4};
                if (away) {
                    last[1] = line * 28.4;
                }
                d.leg(Ball.LOOSE, -1, clamp(last[0], -11, 111), clamp(last[1], -28.4, 28.4), 0.15, 0.7, "");
                whistle(last[0], last[1], 1.7);
            });
        }
    }

    /** Whoever picks it off does what his place asks for until he must set out to be there with the ball. */
    private void breaksOnIt(int thief, double[] point, double caught, Runnable go) {
        double needs = Math.hypot(d.u[thief] - point[0], d.r[thief] - point[1]) / 5.6 + 0.5;
        if (caught - d.t <= needs + 0.05) {
            go.run();
        } else {
            d.at(d.t + Drill.DT, () -> breaksOnIt(thief, point, caught, go)); // he may be farther from it by then than he is now
        }
    }

    /** Marks a move that nobody else may take over. */
    private record Busy(Move move) implements Move {
        @Override
        public void steer(Drill d, int man, double t) {
            move.steer(d, man, t);
        }
    }

    private int busy(int target) {
        return switch (target) {
            case 6 -> 18;
            case 7 -> 19;
            case 8 -> 17;
            case 5 -> d.r[5] > hash ? 16 : 15;
            default -> -1;
        };
    }

    /** How high a throw or kick rises that is so long in the air. */
    private static double arc(double seconds) {
        return Math.min(18, 10.7 * seconds * seconds / 8);
    }

    /** Whom the ball is thrown to: somebody who lines up on that side, the quick men deep, the back when it is short. */
    private int target(double depth, int side) {
        int best = 7;
        double least = 1e9;
        for (int m : new int[]{5, 6, 7, 8, RB}) {
            double right = d.r[m] - hash;
            double cost = rng.nextDouble() * 7;
            cost += side == 0 ? Math.abs(right) * 0.45 : right * side > 0 ? 0 : 6 + Math.abs(right) * 0.8;
            if (m == RB) {
                cost += depth > 7 ? 30 : depth < 1 ? -6 : 3;
            } else if (m == 5) {
                cost += depth > 18 ? 9 : 1;
            } else if (depth < 0 && m != 8) {
                cost += 4;
            }
            if (cost < least) {
                least = cost;
                best = m;
            }
        }
        return best;
    }

    private double catchAcross(int target, int side) {
        double from = d.r[target];
        if (side == 0) {
            return hash + (rng.nextDouble() - 0.5) * 8;
        }
        double out = Math.abs(from - hash);
        double far = (from - hash) * side > 0 ? out * (0.6 + rng.nextDouble() * 0.45) : 5 + rng.nextDouble() * 6;
        return clamp(hash + side * clamp(far, 5.5, 22), -24.5, 24.5);
    }

    /** The target's route: a stem, a cut, and there in the very moment the ball is; longer when he has time to spare. */
    private Path routeTo(int m, double cu, double cr, double when) {
        double u0 = d.u[m];
        double r0 = d.r[m];
        double time = when - snap - 0.25;
        double deep = cu - u0;
        double side = cr - r0;
        double bu = u0 + deep * (0.62 + rng.nextDouble() * 0.2);
        double br = r0 + side * 0.12;
        if (Math.abs(side) > Math.abs(deep) * 0.8 && deep > 2) {
            bu = cu - Math.min(1.5, deep * 0.2);
        }
        double len = Math.hypot(bu - u0, br - r0) + Math.hypot(cu - bu, cr - br);
        if (len < 5.2 * time && deep > 1) {
            // He goes past it and comes back to the ball.
            bu = Math.min(107.5, cu + Math.min(4.5, (5.4 * time - Math.abs(deep) - Math.abs(side)) * 0.5));
            bu = Math.max(bu, u0 + 1);
            br = r0 + side * 0.35;
            len = Math.hypot(bu - u0, br - r0) + Math.hypot(cu - bu, cr - br);
        }
        if (m == RB && Math.abs(r0 - hash) < 1) {
            return aroundHim(u0, r0, bu, br, cu, cr, when);
        }
        double wait = clamp(time - len / 5.0, 0, 1.3);
        double t0 = snap + 0.05 + wait;
        double t1 = t0 + (when - t0) * clamp((Math.hypot(bu - u0, br - r0) + 1) / (len + 1), 0.12, 0.9);
        // A step beyond, so that he runs through the ball.
        double fu = cu - bu;
        double fr = cr - br;
        double f = Math.max(0.5, Math.hypot(fu, fr));
        double on = Math.min(3, f * 0.6);
        return new Path(new double[]{t0, t1, when, when + 0.45}, new double[]{u0, bu, cu, clamp(cu + fu / f * on, -9, 109)},
                new double[]{r0, br, cr, clamp(cr + fr / f * on, -26, 26)}, 4, 0, 0);
    }

    /** The back stands right behind a passer who comes back from his center: first aside, or he would run him down. */
    private Path aroundHim(double u0, double r0, double bu, double br, double cu, double cr, double when) {
        double side = cr >= hash ? 1 : -1;
        double au = u0 + 1.4;
        double ar = r0 + side * 2.6;
        double[] us = {u0, au, Math.max(bu, los - 2), cu};
        double[] rs = {r0, ar, Math.abs(br - hash) < 3 ? hash + side * 3 : br, cr};
        double[] ts = {snap + 0.05, 0, 0, when};
        double len = 0;
        for (int k = 1; k < 4; k++) {
            len += Math.hypot(us[k] - us[k - 1], rs[k] - rs[k - 1]);
            ts[k] = len;
        }
        for (int k = 1; k < 4; k++) {
            ts[k] = ts[0] + (when - ts[0]) * ts[k] / len;
        }
        return new Path(ts, us, rs, 4, 0, 0);
    }

    /** Lines him up so deep that he can be at that spot in so many seconds, and the other safety not far from as deep. */
    private void back(int man, double u, double r, double time) {
        double can = 6.8 * Math.max(1, time);
        double across = Math.min(can * 0.8, Math.abs(d.r[man] - r));
        d.r[man] = r + Math.signum(d.r[man] - r) * across;
        double least = Math.min(107, u - Math.sqrt(can * can - across * across));
        if (d.u[man] < least) {
            d.u[man] = least;
            int other = man == 20 ? 21 : 20;
            d.u[other] = Math.max(d.u[other], least - 4);
        }
    }

    /** The defender who is nearest to that spot. */
    private int thief(double u, double r) {
        int best = 20;
        double least = 1e9;
        for (int e = 15; e < 22; e++) {
            double far = Math.hypot(d.u[e] - u, d.r[e] - r);
            if (far < least) {
                least = far;
                best = e;
            }
        }
        return best;
    }

    private void picked(int thief) {
        d.mark(What.INTERCEPTION, thief, d.u[thief], d.r[thief]);
        touched = Math.max(touched, p.who().size() - 1);
        next(thief);
        if (w.touchback) {
            carry(thief, clamp(d.u[thief] + 0.8, 100.6, 108.5), d.r[thief], End.KNEE, null, false, 5);
            return;
        }
        if (oursLast) {
            // He loses it again.
            double[] f = {clamp(d.u[thief] - 5, 3, 97)};
            carry(thief, f[0], d.r[thief] * 0.7, End.FUMBLE, null, false, RUN);
            return;
        }
        // Nothing gained: he goes down where he has it, and doesn't run across the field first.
        double across = 2.5 + Math.abs(x1 - d.u[thief]) * 1.6;
        carry(thief, x1, clamp(clamp(d.r[thief] * 0.6 + (rng.nextDouble() - 0.5) * 16, d.r[thief] - across, d.r[thief] + across), -23, 23), w.over, null, false, RUN);
    }

    private void sack() {
        boolean gun = w.shotgun || rng.nextInt(4) > 0;
        scrimmage(gun, false, rng.nextBoolean() ? 1 : -1);
        double when = 2.3 + rng.nextDouble() * 0.9;
        double drop = clamp(Math.min(los - 6.8, x1 + 0.5), -8.5, 109);
        double[] fumble = fumbleSpot(Math.min(x1, los - 5.3));
        double toU = fumble != null ? fumble[0] : x1;
        double toR = hash + (rng.nextDouble() - 0.5) * 6;
        snapTo(QB, gun ? 0.32 : HANDED, () -> {
            protect(QB, true);
            routes(-1, null, 0);
            d.move[QB] = Moves.drop(drop, hash, gun ? 3.4 : 5);
        });
        d.at(snap + (gun ? 0.32 : HANDED), () -> next(QB));
        if (w.over && fumble == null) {
            // Chased over the side line behind his own line.
            d.at(snap + 1.3, () -> carry(QB, toU, 0, true, null, false, 7.4));
            return;
        }
        d.at(snap + when - 1.35, () -> {
            double far = Math.hypot(toU - d.u[QB], toR - d.r[QB]);
            Path way = new Path(new double[]{d.t, d.t + Math.max(1.35, far / 5.5)}, new double[]{d.u[QB], toU + 0.2},
                    new double[]{d.r[QB], toR}, 2, d.vu[QB], d.vr[QB]);
            d.rail(QB, way);
            d.move[QB] = (dr, i, t) -> {
                // Still looking for somebody to throw to.
                dr.stop(i);
                dr.look(i, dr.u[i] + 9, dr.r[i] + 3);
                dr.facing(i, 3.4);
            };
            tacklers(QB, toU, toR, way.end(), 11, 17);
            d.at(way.end(), () -> arrived(QB, toU, toR, fumble != null ? End.FUMBLE : End.SACK));
        });
    }

    private void kneel() {
        scrimmage(false, true, 1);
        // Two backs beside him, one far behind: nobody wants to play any more.
        put(8, -UNDER - 0.9, -2, Role.RUNNING_BACK);
        put(RB, -UNDER - 0.9, 2, Role.RUNNING_BACK);
        wide(7, -11, hash, Role.RECEIVER);
        // Down right there, where he has got it, and nobody runs at anybody. (Only before his own goal line he goes to the spot,
        // or it would look like a safety.)
        double spot = d.u[QB] < 1 ? Math.min(x1, los - 0.6) : d.u[QB];
        snapTo(QB, HANDED, () -> {
            for (int i = 0; i < 22; i++) {
                d.move[i] = Moves.hold();
            }
        });
        d.at(snap + HANDED + 0.03, () -> {
            next(QB);
            carry(QB, spot, hash, End.KNEE, null, true, 1.9);
        });
    }

    private void spike() {
        scrimmage(false, false, 1);
        // One quick step back, he stands, the arm goes up, and down with it before his feet. His line stays where it is, up from
        // its stance, and nobody comes near him.
        double feet = los - 5.1;
        double up = snap + 0.55;
        double down = snap + 1;
        Move him = (dr, i, t) -> {
            if (t < up) {
                dr.run(i, feet, hash, 4);
            } else {
                dr.stop(i);
            }
            dr.look(i, los, hash);
            dr.facing(i, 4);
            dr.pushOff(i, 26);
            dr.give(i, 0.03);
            dr.body[i] = t > up - 0.05 && t < down + 0.55 ? Body.THROWING : null;
        };
        snapTo(QB, HANDED, () -> {
            routes(-1, null, 0);
            int[] rush = {11, 12, 13, 14};
            int[] block = {3, 1, 2, 4};
            for (int k = 0; k < 4; k++) {
                d.move[block[k]] = Moves.block(rush[k], QB, 0, 0.8, 1.5);
                d.move[rush[k]] = Moves.rush(QB, 3, 0.4, 3.5, 0);
            }
            d.move[0] = Moves.hold();
            d.move[RB] = Moves.hold();
            d.move[QB] = him;
        });
        d.at(snap + HANDED, () -> next(QB));
        d.at(down, () -> {
            d.mark(What.THROW, QB, d.u[QB], d.r[QB]);
            d.leg(Ball.FLY, -1, los - 4.1, hash, 0.15, 0, "");
        });
        d.at(down + 0.15, () -> {
            d.mark(What.INCOMPLETE, QB, los - 4.1, hash);
            d.leg(Ball.LOOSE, -1, los - 3.7, hash + 1.9, 0.15, 2.2, "");
            whistle(los - 3.7, hash, 1.5);
            d.move[QB] = Moves.then(him, down + 0.55, d.move[QB]);
        });
    }

    // ---- with the ball ----

    /** The side line, and where a man stands who is over it with both feet. */
    private static final double EDGE = 26.67;
    private static final double OVER = 28;

    private void carry(int man, double toU, double toR, boolean out, double[][] via, boolean line, double speed) {
        boolean mine = man < 11;
        End end = !looseDone && loose(mine) ? End.FUMBLE : score && mine == oursLast ? End.SCORE : out ? End.OUT
                : kind == Kind.SACK && man == QB ? End.SACK : End.DOWN;
        if (end == End.OUT) {
            toR = (Math.abs(toR) > 6 ? Math.signum(toR) : d.r[man] >= 0 ? 1 : -1) * OVER;
        }
        carry(man, toU, toR, end, via, line, speed);
    }

    /** From where he is to that place with the ball, everybody else after him or for him. */
    private void carry(int man, double toU, double toR, End end, double[][] via, boolean line, double speed) {
        boolean mine = man < 11;
        if (end == End.SCORE) {
            double inside = 3.2 + rng.nextDouble() * 3;
            if (line && Math.abs(goalOf(mine) - los) < 12) {
                // Out of the heap at the goal line to where he has room, or nobody would see him being glad.
                double side = Math.abs(toR - hash) > 1 ? Math.signum(toR - hash) : rng.nextBoolean() ? 1 : -1;
                inside = 6 + rng.nextDouble() * 1.4;
                toR = clamp(hash + side * (9.5 + rng.nextDouble() * 3), -22, 22);
                double over = hash + (via != null && via.length > 0 ? via[via.length - 1][1] - hash : side * 2);
                via = new double[][]{{los - 0.4, over}, {goalOf(mine) + (mine ? 1 : -1) * 1.6, over + side * 1.2}};
            }
            toU = mine ? clamp(Math.max(100, d.u[man]) + inside, 101.5, 107.5) : clamp(Math.min(0, d.u[man]) - inside, -7.5, -1.5);
        }
        // With the line in front of him he goes where the play is meant to go; in the open field where the fewest are.
        boolean open = !line && end != End.KNEE;
        Path way = way(man, toU, toR, via, speed, end != End.SCORE);
        if (open && Math.abs(toU - d.u[man]) > 8) {
            double least = Pursuit.trouble(d, role, man, way);
            double wide = Math.min(11, Math.abs(toU - d.u[man]) * 0.45);
            double middle = toR;
            for (int k = 0; k < 5; k++) {
                double other = end == End.OUT ? toR : clamp(middle + wide * (k - 2) * 0.6, -23, 23);
                Path next = way(man, toU, other, via, speed, end != End.SCORE);
                double trouble = Pursuit.trouble(d, role, man, next);
                if (trouble < least) {
                    least = trouble;
                    way = next;
                    toR = other;
                }
            }
            for (int k = -1; k < 2 && via == null && Math.abs(toU - d.u[man]) > 14; k += 2) {
                // Or in a bow around them.
                double[][] bow = {{(d.u[man] + toU) / 2, clamp((d.r[man] + toR) / 2 + k * Math.min(12, Math.abs(toU - d.u[man]) * 0.35), -24, 24)}};
                Path next = way(man, toU, toR, bow, speed, end != End.SCORE);
                double trouble = Pursuit.trouble(d, role, man, next) + 0.3;
                if (trouble < least) {
                    least = trouble;
                    way = next;
                    via = bow;
                }
            }
        }
        if (end == End.DOWN || end == End.FUMBLE || end == End.OUT && p.pushed()) {
            // Two must be able to be there, or at least one: he runs no faster than that.
            double one = 9;
            double two = 9;
            for (int e = mine ? 11 : 0, last = e + 11; e < last; e++) {
                if (d.downUntil[e] > d.t + 0.3) {
                    continue;
                }
                double need = (Math.hypot(d.u[e] - toU, d.r[e] - toR) - 1) / 8 + 0.2 + (d.blockedBy[e] >= 0 ? 0.15 : 0);
                if (need < one) {
                    two = one;
                    one = need;
                } else {
                    two = Math.min(two, need);
                }
            }
            double need = two - one < 0.9 ? two : one;
            double has = way.end() - d.t;
            if (has < need) {
                way = way(man, toU, toR, via, speed * Math.max(0.5, has / need), true);
                if (way.end() < d.t + need && need - has < 1.4) {
                    way = way.slower((need) / (way.end() - d.t));
                }
            }
        }
        d.rail(man, way);
        d.move[man] = Moves.hold();
        double when = way.end();
        if (w.lateral && (mine ? kind == Kind.RUN || kind == Kind.PASS : kind == Kind.PUNT || kind == Kind.KICKOFF)) {
            // Somebody else has it from there on. That is not acted, but then no wrong name stands over it either.
            double spot = Double.isNaN(w.beforeTheLateral) ? (d.u[man] + toU) / 2 : mine ? los + w.beforeTheLateral : d.u[man] - w.beforeTheLateral;
            double s = d.t;
            while (s < when && (mine ? way.u(s) < spot : way.u(s) > spot)) {
                s += Drill.DT;
            }
            d.at(s, () -> give(man, ""));
        }
        double u = toU;
        double r = toR;
        boolean falls = end == End.DOWN || end == End.FUMBLE || end == End.SACK || end == End.OUT && p.pushed();
        boolean alone = end == End.OUT && !p.pushed();
        int first = mine ? 11 : 0;
        // Through the line and still a long way to go: from there on it is a race too.
        double through = d.t;
        while (line && through < when && way.u(through) < los + 4) {
            through += Drill.DT;
        }
        boolean race = line && end != End.KNEE && when - through > RACE && toU - los > 12;
        if (open || race) {
            d.at(through, () -> {
                chase = new Pursuit(d, role, rng, man, d.way(man), when, falls, alone);
                chase.plan(early, after);
            });
        }
        if (line && end != End.KNEE) {
            flow(man, when, race);
        }
        if (line && !race && when - d.t > 2.2 && falls) {
            // Two of them set out at once for where they will catch him.
            double back = Math.signum(d.u[man] - toU) * 3;
            int one = soonest(u, r, first, first + 11, -1);
            int two = soonest(u, r, first, first + 11, one);
            for (int e : new int[]{one, two}) {
                if (e >= 0) {
                    d.hunts[e] = true;
                    d.move[e] = new Busy(Moves.arrive(u - back, clamp(r + (d.r[e] > r ? 3 : -3), -25, 25), when - 1, Drill.FAST, null));
                }
            }
        }
        if (end == End.DOWN || end == End.FUMBLE || end == End.SACK) {
            d.at(Math.max(race ? through : d.t, when - (open || race ? Pursuit.LAST : 2.0)), () -> tacklers(man, u, r, when, first, first + 11));
        } else if (end == End.OUT) {
            double edge = Math.signum(toR) * EDGE;
            double over = when;
            for (double s = when; s > d.t && Math.abs(way.r(s)) > EDGE - 0.4; s -= Drill.DT) {
                over = s;
            }
            // Pushed: one runs beside him and shoves him over the line. By himself: nobody comes near.
            double at = over;
            double crosses = way.u(over);
            d.clear(u, edge, over - 0.7);
            d.shoved = p.pushed() ? 1 : -1;
            if (p.pushed()) {
                d.at(Math.max(race ? through : d.t, over - (open || race ? Pursuit.LAST : 1.7)), () -> {
                    int by = soonest(u, edge * 0.94, first, first + 11, -1);
                    if (by >= 0) {
                        d.shy[by] = false;
                        stopper(by, 0);
                        d.move[by] = Moves.shove(man, crosses, edge, at);
                    }
                });
            }
        }
        if (end == End.SCORE) {
            double goal = mine ? 100 : 0;
            double at = when;
            for (double s = d.t; s < when; s += Drill.DT) {
                if (mine ? way.u(s) + 0.3 >= goal : way.u(s) - 0.3 <= goal) {
                    at = Math.max(s, d.t + 0.1);
                    break;
                }
            }
            d.at(at, () -> {
                d.told = d.t;
                d.mark(extra ? What.GOOD : What.TOUCHDOWN, man, d.u[man], d.r[man]);
                d.mark(What.WHISTLE, -1, d.u[man], d.r[man]);
                beaten(man);
            });
        }
        d.at(when, () -> arrived(man, u, r, end));
    }

    /** Where that team wants to go with the ball. */
    private static double goalOf(boolean mine) {
        return mine ? 100 : 0;
    }

    /** The timed way of a man with the ball: up to speed, a swerve now and then, never faster than he can. */
    private Path way(int man, double toU, double toR, double[][] via, double speed, boolean stop) {
        double[] us = new double[24];
        double[] rs = new double[24];
        double[] ts = new double[24];
        int n = 0;
        us[n] = d.u[man];
        rs[n++] = d.r[man];
        if (via != null) {
            for (double[] v : via) {
                if ((toU - v[0]) * Math.signum(toU - us[0]) > 0.6) {
                    us[n] = v[0];
                    rs[n++] = v[1];
                }
            }
        }
        double fu = us[n - 1];
        double fr = rs[n - 1];
        double far = Math.hypot(toU - fu, toR - fr);
        int cuts = Math.min(14, (int) (far / 8.5));
        double swing = rng.nextBoolean() ? 1 : -1;
        for (int k = 1; k <= cuts; k++) {
            double s = k / (cuts + 1.0);
            us[n] = fu + (toU - fu) * s;
            rs[n++] = clamp(fr + (toR - fr) * s + swing * (0.7 + rng.nextDouble() * 1.5), -25, 25);
            swing = -swing;
        }
        us[n] = toU;
        rs[n++] = toR;
        double v = Math.max(Math.min(3.5, speed), Math.min(speed, d.speed(man)));
        // Turning round costs a moment.
        double turn = d.vu[man] * (us[1] - us[0]) + d.vr[man] * (rs[1] - rs[0]);
        if (turn < 0) {
            v = 2;
        }
        ts[0] = d.t + d.turning(man, us[1], rs[1]);
        for (int k = 1; k < n; k++) {
            double len = Math.hypot(us[k] - us[k - 1], rs[k] - rs[k - 1]);
            double next = Math.min(speed, Math.sqrt(v * v + 2 * 10 * len));
            ts[k] = ts[k - 1] + len / Math.max(0.5, (v + next) / 2);
            v = next;
        }
        ts[n - 1] += stop ? 0.15 : 0.25;
        ts[n - 1] = Math.max(ts[n - 1], d.t + 0.4);
        return new Path(ts, us, rs, n, d.vu[man], d.vr[man]);
    }

    /** So many seconds of open field before a man who came through the line: then it is no ordinary run any more. */
    private static final double RACE = 1.05;
    /** Who runs after a man in the open field, and who for him; null as long as nobody is there. */
    private Pursuit chase;
    /** Those of the kicking team who should have the returner in the end, and one who is at him too soon and misses, or -1. */
    private int[] after = {};
    private int early = -1;
    /** The side on which a returner's men open the way for him. */
    private double lane;

    /** Behind the line he is blocked for man by man; when nobody holds the two safeties they run after him to the end. */
    private void flow(int man, double when, boolean race) {
        if (!race && when - d.t > 2.5 && score && man < 11 == oursLast) {
            // On a long way some run along, so that nobody has to be glad alone.
            double[][] beside = {{3.5, -2.6}, {2, 3.4}, {-1.5, -4.5}, {-3, 5.5}};
            for (double[] place : beside) {
                int best = -1;
                for (int f = 0; f < 11; f++) {
                    if (f != man && !(d.move[f] instanceof Busy) && role[f].build > 1 && (best < 0 || d.apart(f, man) < d.apart(best, man))) {
                        best = f;
                    }
                }
                if (best >= 0) {
                    d.move[best] = new Busy(Moves.escort(place[0], place[1]));
                }
            }
        }
        if (score && man < 11 == oursLast) {
            d.move[20] = Moves.chase(3, 7.4, 0.3, null);
            d.move[21] = Moves.chase(4, 7.4, 0.3, null);
        }
    }

    /**
     * Two of them bring him down, one from before him and one from behind, each a little from the side: from right beside him a
     * man would lie hidden behind him, seen from the side line. The others stop a little way off.
     */
    private void tacklers(int man, double u, double r, double when, int from, int to) {
        double left = Math.max(0.05, when - d.t);
        d.clear(u, r, when - 0.6);
        int one = soonest(u, r, from, to, -1);
        if (one < 0) {
            return;
        }
        double side = nearest(Math.atan2(d.r[one] - r, d.u[one] - u), ASLANT, -ASLANT, Math.PI - ASLANT, ASLANT - Math.PI);
        stopper(one, 0);
        goesAt(one, man, when, Moves.tackle(man, u, r, when, 0.9 + rng.nextDouble() * 0.5, side));
        int two = soonest(u, r, from, to, one);
        if (two < 0 || (Math.hypot(d.u[two] - u, d.r[two] - r) - Drill.GRIP) / left > (chase == null ? 9.4 : 11.8)) {
            return;
        }
        double other = nearest(Math.atan2(d.r[two] - r, d.u[two] - u), Math.PI - side, Math.PI + side);
        stopper(two, 1);
        goesAt(two, man, when, Moves.tackle(man, u, r, when, 0.9 + rng.nextDouble() * 0.5, other));
    }

    /** Now he sets out to bring him down; when somebody still holds him right beside the runner, only at the last moment. */
    private void goesAt(int e, int man, double when, Move tackle) {
        boolean held = chase != null && d.blockedBy[e] >= 0 && d.apart(e, man) < 4.2;
        d.at(held ? Math.max(d.t, when - Pursuit.NEAR) : d.t, () -> {
            d.shy[e] = false;
            d.move[e] = tackle;
        });
    }

    /** How far from straight along the field a tackler comes, radians. */
    private static final double ASLANT = Math.toRadians(30);

    /** The one of these directions that is nearest to the first. */
    private static double nearest(double to, double... all) {
        double best = all[0];
        for (double a : all) {
            if (Math.abs(Math.IEEEremainder(a - to, 2 * Math.PI)) < Math.abs(Math.IEEEremainder(best - to, 2 * Math.PI))) {
                best = a;
            }
        }
        return best;
    }

    /** Who of them can be there first: a man with a blocker on him needs a moment more. */
    private int soonest(double u, double r, int from, int to, int not) {
        int best = -1;
        double least = 1e9;
        for (int e = from; e < to; e++) {
            double far = Math.hypot(d.u[e] - u, d.r[e] - r) + (d.blockedBy[e] >= 0 ? 1.2 : 0) + (chase == null ? 0 : chase.spare(e));
            if (e != not && t(e) && far < least) {
                least = far;
                best = e;
            }
        }
        return best;
    }

    private boolean t(int man) {
        return d.downUntil[man] <= d.t;
    }

    private void arrived(int man, double u, double r, End end) {
        switch (end) {
            case SCORE -> {
                double spotU = d.u[man];
                double spotR = d.r[man];
                stay(man);
                d.move[man] = Moves.joy(man < 11 ? 90 : 10, spotR);
                celebrate(man, extra ? 3 : 5);
                d.over = d.t + (extra ? 1.6 : 3.0);
            }
            case FUMBLE -> {
                looseDone = true;
                d.mark(What.FUMBLE, man, u, r);
                d.clearNothing();
                d.down(man, d.t + 1.6);
                lastDowned = man;
                looseBall(u, r);
            }
            case STAND -> {
                stay(man);
                pin(man, u, r, 0.9);
                whistle(u, r, 1.4);
            }
            case OUT -> {
                d.mark(What.OUT_OF_BOUNDS, man, u, r);
                stay(man);
                pin(man, u, r, 1);
                whistle(u, r, 1.4);
            }
            case FALL -> {
                stay(man);
                pin(man, u, r, 0.3);
                d.down(man, d.t + 1.35);
                if (p.safety()) {
                    d.mark(What.SAFETY, man, u, r);
                }
                if (extra) {
                    d.told = d.t;
                    d.mark(What.NO_GOOD, man, u, r);
                }
                whistle(u, r, 1.7);
            }
            default -> {
                boolean knee = end == End.KNEE;
                if (knee && w.touchback) {
                    d.mark(What.TOUCHBACK, man, u, r);
                } else if (!knee) {
                    d.mark(end == End.SACK ? What.SACK : What.TACKLE, man, u, r);
                }
                stay(man);
                pin(man, u, r, 0.3);
                if (knee) {
                    double up = d.t + 1;
                    d.move[man] = (dr, i, t) -> {
                        dr.stop(i);
                        dr.body[i] = t < up ? Body.RISING : null;
                    };
                } else {
                    d.down(man, d.t + 1.35);
                }
                if (p.safety()) {
                    d.mark(What.SAFETY, man, u, r);
                }
                if (extra) {
                    d.told = d.t;
                    d.mark(What.NO_GOOD, man, u, r);
                }
                whistle(u, r, 1.7);
            }
        }
    }

    /** He stays where he is, and nobody shoves him: the ball lies exactly there. */
    private void stay(int man) {
        double u = d.u[man];
        double r = d.r[man];
        d.rail(man, new Path(new double[]{d.t, d.t + 1}, new double[]{u, u}, new double[]{r, r}, 2, 0, 0));
        d.move[man] = Moves.hold();
    }

    private void pin(int man, double u, double r, double high) {
        d.leg(Ball.PINNED, man, u, r, high, 0, nameNow);
    }

    private void whistle(double u, double r, double after) {
        d.mark(What.WHISTLE, -1, u, r);
        dead[0] = d.t;
        boolean pile = d.carrier >= 0;
        // A pass that fell: they play from the same spot again.
        boolean again = kind == Kind.INCOMPLETE || kind == Kind.SPIKE;
        for (int i = 0; i < Drill.MEN; i++) {
            if (i == d.carrier || !d.shy[i] && pile) {
                continue;
            }
            d.move[i] = Moves.rest(u, r, again ? los : u, 2 + rng.nextDouble() * 1.4);
        }
        d.over = d.t + after;
    }

    /**
     * His own come to him, but give him room for his dance: beside him and behind him as we see it, nobody between him and us,
     * the first three near him, the others a few steps off.
     */
    private void celebrate(int hero, int many) {
        int our = hero < 11 ? 0 : 11;
        double[][] places = {{2.7, -0.7}, {-2.7, -1}, {0.5, -3}, {5, -2.8}, {-5, -3.2}, {2.8, -5.6}, {-2.9, -6}, {7.4, -0.6}, {-7.4, -1}, {6.6, -6}};
        boolean[] in = new boolean[Drill.MEN];
        for (int k = 0; k < places.length; k++) {
            double gu = d.u[hero] + places[k][0];
            double gr = d.r[hero] + places[k][1] * d.ours;
            int best = -1;
            double least = 1e9;
            for (int f = our; f < our + 11; f++) {
                double far = Math.hypot(d.u[f] - gu, d.r[f] - gr);
                if (f != hero && !in[f] && far < least) {
                    least = far;
                    best = f;
                }
            }
            in[best] = true;
            // The big men who opened the way for him are glad where they are.
            d.move[best] = k < many ? Moves.glad(hero, places[k][0], places[k][1] * d.ours, k < 3 ? 7 : 5.6, true)
                    : Moves.then(Moves.go(d.u[best] + 1.5 * (d.u[best] > d.u[hero] ? 1 : -1), d.r[best], 2), d.t + 0.8 + 0.1 * k, Moves.joy(d.u[hero], d.r[hero]));
        }
        beaten(hero);
    }

    /** Those who let him in turn away from it at once and walk off, everyone for himself: it is not their party. */
    private void beaten(int hero) {
        boolean mine = hero < 11;
        for (int e = mine ? 11 : 0, last = e + 11; e < last; e++) {
            if (!(d.move[e] instanceof Beaten)) {
                double lane = ((e * 7) % 11 - 5) * 4.4;
                d.shy[e] = true;
                d.move[e] = new Beaten(Moves.walksOff(hero, goalOf(mine) - (mine ? 1 : -1) * (7 + e % 4 * 2.5), lane));
            }
        }
    }

    private record Beaten(Move move) implements Move {
        @Override
        public void steer(Drill d, int man, double t) {
            move.steer(d, man, t);
        }
    }

    // ---- loose balls ----

    /** Whether somebody of that side, who has it, must lose it. */
    private boolean loose(boolean mine) {
        return mine != oursLast || kind == Kind.FUMBLE || w.fumbled;
    }

    /** Where it comes loose, or null when it never does. {@code natural}: how far he would have come. */
    private double[] fumbleSpot(double natural) {
        if (!loose(true)) {
            return null;
        }
        if (kind == Kind.FUMBLE && !Double.isNaN(xc)) {
            return new double[]{clamp(xc, -6, 106)};
        }
        double at;
        if (score) {
            at = oursLast ? clamp(98, los - 3, 99) : Math.max(los - 4, natural);
        } else if (!oursLast && x1 < los - 9) {
            // Taken the other way: it was lost near the line.
            at = los - 5;
        } else {
            at = x1 + (oursLast ? -1.4 : 1.4);
        }
        return new double[]{clamp(at, -6, 106)};
    }

    /** It bounces; men of both teams go for it, and the right one has it. */
    private void looseBall(double u, double r) {
        if (w.rolls && p.recovered() == Side.NONE && !score) {
            double line = r >= 0 ? 28.2 : -28.2;
            double time = clamp(Math.abs(line - r) / 12, 0.6, 2.2);
            d.leg(Ball.LOOSE, -1, x1, line, 0.15, 0.9, "");
            for (int i = 0; i < Drill.MEN; i++) {
                if (i != lastDowned && Math.hypot(d.u[i] - u, d.r[i] - r) < 10) {
                    d.move[i] = Moves.go(x1 + (i % 5 - 2), line * 0.92, 6 + i % 3);
                }
            }
            d.at(d.t + time, () -> {
                d.mark(What.OUT_OF_BOUNDS, -1, x1, line);
                d.leg(Ball.STILL, -1, x1, line, 0.15, 0, "");
                whistle(x1, line, 1.4);
            });
            return;
        }
        boolean mine = oursLast;
        double way = mine ? 1 : -1;
        boolean stays = !score && !w.over && Math.abs(x1 - u) < 4.5;
        double gu = stays ? x1 : u + way * (1.5 + rng.nextDouble() * 1.5);
        if (score && mine && u > 95 || score && !mine && u < 5) {
            gu = mine ? 101.5 : -1.5;
        }
        double gr = clamp(r + (rng.nextDouble() - 0.5) * 6, -25, 25);
        if (lastDowned >= 0) { // beside him who lost it, not on him, or he would be shoved over the grass
            double lies = d.r[lastDowned];
            double off = Math.abs(gu - d.u[lastDowned]);
            double least = off < BESIDE_HIM ? Math.sqrt(BESIDE_HIM * BESIDE_HIM - off * off) : 0;
            if (Math.abs(gr - lies) < least) {
                gr = lies + (gr < lies && lies - least > -25 || lies + least > 25 ? -least : least);
            }
        }
        int from = mine ? 0 : 11;
        int best = -1;
        double least = 1e9;
        for (int f = from; f < from + 11; f++) {
            double far = Math.hypot(d.u[f] - gu, d.r[f] - gr);
            if (f != lastDowned && t(f) && far < least) {
                least = far;
                best = f;
            }
        }
        // The scorers say who has it: he who lost it himself, or he who made it come loose. Else it is somebody without a name yet.
        String has = p.who().size() > 1 || w.muffed ? who(p.who().size() - 1) : "";
        int known = called(has, from);
        boolean himself = known >= 0 && known == lastDowned;
        if (known < 0 && !has.isEmpty()) {
            for (int f = from; f < from + 11; f++) {
                double far = Math.hypot(d.u[f] - gu, d.r[f] - gr);
                if (f != lastDowned && t(f) && cast[f].isEmpty() && (!cast[best].isEmpty() || far < least)) {
                    least = far;
                    best = f;
                }
            }
        }
        if (known >= 0) {
            best = known;
            if (himself) {
                // It rolls only a step from him, and he throws himself on it before the others are there.
                gu = stays ? x1 : d.u[known] + way * 1.6;
                gr = clamp(d.r[known] + (rng.nextBoolean() ? 1.4 : -1.4), -25, 25);
            }
            least = Math.hypot(d.u[known] - gu, d.r[known] - gr);
        }
        int man = best;
        double turns = himself ? 0.4 : Math.max(d.turning(man, gu, gr), d.downUntil[man] > d.t ? 0.6 : 0);
        double across = gr;
        double time = clamp(least / 7.6, himself ? 0.5 : 0.9, 7) + turns;
        Path to = roundHim(man, gu, gr, d.t + turns, d.t + time);
        double when = to.end();
        d.leg(Ball.LOOSE, -1, gu, gr, 0.15, 0.9, "");
        if (!himself) {
            d.offRail(lastDowned);
            d.move[lastDowned] = Moves.watchIt(gu, gr);
        }
        d.rail(man, to);
        d.move[man] = Moves.hold(); // and what he was about before is over: the one who made the tackle would throw himself down
        double finalU = gu;
        // Three or four throw themselves at it with him, the others come and look.
        boolean[] divers = new boolean[Drill.MEN];
        for (int k = 0; k < 4; k++) {
            int next = -1;
            for (int i = 0; i < Drill.MEN; i++) {
                double far = Math.hypot(d.u[i] - gu, d.r[i] - gr);
                if (i != man && i != lastDowned && !divers[i] && far < 8
                        && (next < 0 || far < Math.hypot(d.u[next] - gu, d.r[next] - gr))) {
                    next = i;
                }
            }
            if (next >= 0) {
                divers[next] = true;
            }
        }
        for (int i = 0; i < Drill.MEN; i++) {
            if (i != man && i != lastDowned) {
                double far = Math.hypot(d.u[i] - gu, d.r[i] - gr);
                boolean goes = divers[i] && !himself;
                double ring = goes ? 1.65 : 3.5 + rng.nextDouble() * 2;
                double a = Math.atan2(d.r[i] - gr, d.u[i] - gu);
                d.shy[i] = true;
                d.move[i] = far < 16 ? Moves.go(gu + Math.cos(a) * ring, gr + Math.sin(a) * ring, goes ? 5.5 : 4.5) : Moves.go(gu + Math.cos(a) * 9, gr + Math.sin(a) * 9, 3.4);
            }
        }
        d.at(when, () -> {
            d.mark(What.RECOVERY, man, finalU, across);
            touched = Math.max(touched, p.who().size() - 1);
            if (touched > 0 && p.who().size() > 1) {
                next(man);
            } else {
                give(man, "");
            }
            if (score && (mine ? finalU >= 100 : finalU <= 0)) {
                carry(man, finalU, across, End.SCORE, null, false, 5);
            } else if (stays && !score) {
                int next = nearest(11 - from, 22 - from, x1, across);
                if (w.muffed && !p.facts().stoppers().isEmpty() && Math.hypot(d.u[next] - x1, d.r[next] - across) < 7) {
                    // He has it again, and they are on him.
                    carry(man, x1, clamp(across * 0.95, -24, 24), false, null, false, 5);
                } else {
                    arrived(man, finalU, across, End.FALL);
                }
            } else {
                carry(man, x1, clamp(across * 0.8 + (rng.nextDouble() - 0.5) * 12, -23, 23), w.over, null, false, RUN);
            }
        });
    }

    private static final double BESIDE_HIM = 1.75;

    /** Straight there, or in a bend round whoever lies in the way: nobody runs a man on the ground before him. */
    private Path roundHim(int man, double gu, double gr, double from, double when) {
        double u = d.u[man];
        double r = d.r[man];
        double far = Math.max(0.01, Math.hypot(gu - u, gr - r));
        double best = lies(man, u, r, gu, gr);
        double mu = Double.NaN;
        double mr = 0;
        for (int k = 0; k < 24 && best < 1.5 && far > 1; k++) {
            double part = 0.3 + 0.2 * (k % 3);
            double off = (k / 3 / 2 + 1) * 0.9 * (k / 3 % 2 == 0 ? 1 : -1);
            double vu = u + (gu - u) * part - (gr - r) / far * off;
            double vr = clamp(r + (gr - r) * part + (gu - u) / far * off, -25, 25);
            double room = Math.min(lies(man, u, r, vu, vr), lies(man, vu, vr, gu, gr));
            if (room > best + 0.05) {
                best = room;
                mu = vu;
                mr = vr;
            }
        }
        if (Double.isNaN(mu)) {
            return new Path(new double[]{from, when}, new double[]{u, gu}, new double[]{r, gr}, 2, d.vu[man], d.vr[man]);
        }
        double first = Math.hypot(mu - u, mr - r);
        double all = first + Math.hypot(gu - mu, gr - mr);
        double part = first / all;
        when = Math.max(when, from + all / 6.6); // round a bend takes longer
        return new Path(new double[]{from, from + (when - from) * part, when}, new double[]{u, mu, gu}, new double[]{r, mr, gr}, 3, d.vu[man], d.vr[man]);
    }

    /** How near that line comes to anybody who lies on the ground. */
    private double lies(int not, double u, double r, double toU, double toR) {
        double near = 99;
        double du = toU - u;
        double dr = toR - r;
        double all = Math.max(1e-6, du * du + dr * dr);
        for (int i = 0; i < Drill.MEN; i++) {
            if (i != not && d.downUntil[i] > d.t) {
                double part = clamp(((d.u[i] - u) * du + (d.r[i] - r) * dr) / all, 0, 1);
                near = Math.min(near, Math.hypot(u + du * part - d.u[i], r + dr * part - d.r[i]));
            }
        }
        return near;
    }

    // ---- kicks ----

    private void puntLine(double lands) {
        put(0, -LINE, 0, Role.CENTER);
        put(1, -LINE, -BESIDE, Role.GUARD);
        put(2, -LINE, BESIDE, Role.GUARD);
        put(3, -LINE - 0.15, -2 * BESIDE, Role.TACKLE);
        put(4, -LINE - 0.15, 2 * BESIDE, Role.TACKLE);
        put(5, -LINE - 1, -3 * BESIDE, Role.COVER);
        put(6, -LINE - 1, 3 * BESIDE, Role.COVER);
        wide(7, -LINE, -21.5, Role.GUNNER);
        wide(8, -LINE, 21.5, Role.GUNNER);
        put(QB, -14, 0, Role.PUNTER);
        put(RB, -6.5, 2, Role.COVER);
        for (int k = 0; k < 6; k++) {
            put(11 + k, LINE, -5.5 + 2.2 * k, Role.RUSHER);
        }
        wide(17, LINE, -21.2, Role.CORNERBACK);
        wide(18, LINE, 21.2, Role.CORNERBACK);
        put(19, 5.5, -4, Role.LINEBACKER);
        put(20, 5.5, 4, Role.LINEBACKER);
        wide(21, 0, 0, Role.RETURNER);
        d.u[21] = clamp(lands, 20, 104);
        stripes(-17, 7, 0, 15);
        d.u[23] = clamp(Math.min(lands + 3, los + 22), 24, 108);
        d.move[23] = Moves.watch(4, 12, dead);
    }

    private void punt() {
        double from = Math.max(los - 12, -7);
        boolean nobody = p.who().size() < 2 && !w.muffed && !score && Math.abs(x1 - (Double.isNaN(xc) ? x1 : xc)) < 1;
        boolean caught = !(w.touchback || w.downed || nobody || w.rolls && Math.abs(x1 - (Double.isNaN(xc) ? x1 : xc)) < 4) || w.fairCatch;
        double lands = !Double.isNaN(xc) ? xc : w.touchback ? 99 : caught && !w.fairCatch ? x1 + 7 : x1;
        if (score && Double.isNaN(xc)) {
            lands = oursLast ? 88 : clamp(los + 45, 40, 90);
        }
        boolean block = w.blocked;
        double landU = clamp(lands, from + 15, 108);
        if (p.facts().snapper() != null) {
            named(0, p.facts().snapper().name());
        }
        puntLine(w.touchback ? landU - 8 : landU + 1);
        double landR = p.side() != 0 ? p.side() * (6 + rng.nextDouble() * 12) : (rng.nextDouble() - 0.5) * 24;
        boolean outKick = w.rolls && !caught;
        double kick = block ? 2.35 : 2.0;
        // It hangs so long that the two outside men can be there when it comes down.
        double fly = clamp((landU - from) / 14.5, 0.9, 4.3);
        double up = Math.max(fly, Math.hypot(landU - from, outKick ? 28 + Math.abs(hash) : landR - hash) / 24); // a short one far to the side
        named(QB, who(0));
        double back = !caught || w.fairCatch || w.muffed ? 0 : score && !oursLast ? 99 : Math.max(0.6, landU - x1);
        lane = p.side() != 0 ? -p.side() : rng.nextBoolean() ? 1 : -1;
        Gunners outside = new Gunners(d, rng, landU, outKick ? landR * 0.7 : landR, snap, snap + kick + up, back, lane);
        after = outside.first;
        early = outside.early;
        snapTo(QB, 0.7, () -> {
            for (int k = 0; k < 6; k++) {
                d.move[11 + k] = Moves.rush(QB, 5.4, block ? 1.8 : 1.0, block ? 2.0 : 3.6, k == 0 ? -2 : k == 5 ? 2 : 0);
            }
            int[] line = {5, 3, 1, 2, 4, 6};
            for (int k = 0; k < 6; k++) {
                d.move[line[k]] = Moves.block(11 + k, QB, 0, 0.3, 4.5);
            }
            d.move[0] = Moves.help(los - 3, hash, 13);
            d.move[RB] = Moves.hold();
            outside.go();
        });
        d.at(snap + 0.7, () -> {
            next(QB);
            d.move[QB] = (dr, i, t) -> {
                dr.run(i, from - 0.3, hash, 2.6);
                dr.look(i, 100, landR);
                if (t > snap + kick - 0.3) {
                    dr.body[i] = Body.KICKING;
                }
            };
        });
        if (block) {
            d.at(snap + 0.1, () -> {
                // One comes around the end, untouched.
                int b = rng.nextBoolean() ? 11 : 16;
                double turn = b == 11 ? -1 : 1;
                d.shy[b] = false;
                d.move[b] = Moves.go(los - 2.5, d.r[b] + turn * 2.4, 8.6);
                d.move[b == 11 ? 5 : 6] = Moves.help(los - 2.8, d.r[b == 11 ? 5 : 6], QB);
                d.at(snap + 0.75, () -> d.move[b] = Moves.arrive(from + 1.7, hash + turn * 0.3, snap + kick, 9.3, Body.CATCHING));
                d.at(snap + kick, () -> {
                    d.mark(What.KICK, QB, d.u[QB], d.r[QB]);
                    d.mark(What.BLOCKED, b, d.u[b], d.r[b]);
                    looseDone = true;
                    lastDowned = QB;
                    d.leg(Ball.LOOSE, -1, d.u[QB], d.r[QB], 0.15, 1.6, "");
                    looseBall(d.u[QB] + 1.2, d.r[QB]);
                });
            });
            return;
        }
        d.at(snap + kick, () -> {
            d.mark(What.KICK, QB, d.u[QB], d.r[QB]);
            double r = outKick ? (landR >= 0 ? 27.8 : -27.8) : landR;
            boolean hands = caught;
            d.leg(Ball.FLY, hands ? 21 : -1, landU, r, 0.15, arc(up) - 0.5, "");
            double when = d.t + up;
            d.move[21] = hands ? Moves.under(landU, r, when, -1) : Moves.go(clamp(landU - 2, 0, 104), r * 0.7 + 5, 4);
            d.move[QB] = Moves.then(d.move[QB], d.t + 0.35, Moves.go(los + 12, hash, 3.5));
            if (hands && w.fairCatch) {
                d.clear(landU, r, when - 1);
            }
            for (int c = 0; c < 11; c++) {
                if (c == QB || c == 7 || c == 8) {
                    continue;
                }
                double lane = (d.r[c] - hash) * 3.4; // each in his own lane, across the whole field
                double pace = 6.6 + rng.nextDouble() * 1.3;
                // First they fan out, then down the field.
                d.move[c] = Moves.then(Moves.go(d.u[c] + 10, clamp(landR * 0.4 + lane, -24, 24), pace), d.t + 2.4,
                        Moves.go(landU - 9 - rng.nextDouble() * 5, clamp(landR + lane, -24, 24), pace));
            }
            // The others turn and run back before them, each a moment later or sooner.
            int[] with = {5, 3, 1, 2, 4, 6};
            for (int k = 0; k < 6; k++) {
                int e = 11 + k;
                Move set = outside.setUp(with[k], 0, 0);
                d.at(d.t + rng.nextDouble() * 0.35, () -> d.move[e] = set);
            }
            outside.kicked();
            d.at(when, () -> landed(21, landU, r, hands, outKick));
        });
    }

    /** A kick comes down: into somebody's hands, or it bounces on until it is dead. */
    private void landed(int man, double u, double r, boolean hands, boolean out) {
        if (hands) {
            if (w.muffed || oursLast && (w.onside || !w.fumbled)) {
                looseDone = true;
                if (!w.onside) {
                    d.mark(What.FUMBLE, man, u, r);
                }
                lastDowned = man;
                if (w.muffed && p.facts().men().isEmpty()) {
                    named(man, who(1));
                } else if (w.muffed) { // who dropped it is the first of his team the scorers name
                    for (var one : p.facts().men()) {
                        if (one.side() == ours.other()) {
                            named(man, one.name());
                            break;
                        }
                    }
                }
                d.down(man, d.t + 0.8);
                looseBall(d.u[man], d.r[man]);
                return;
            }
            d.mark(What.CATCH, man, d.u[man], d.r[man]);
            touched = Math.max(touched, 1);
            next(man);
            if (w.fairCatch) {
                d.mark(What.FAIR_CATCH, man, d.u[man], d.r[man]);
                carry(man, x1, d.r[man], End.STAND, null, true, 3);
            } else if (w.touchback) {
                carry(man, clamp(d.u[man], 101, 108), d.r[man], End.KNEE, null, true, 3);
            } else {
                // Run back and then lost: he has it as far as the sentence says, and only there it comes loose.
                double to = !w.fumbled ? x1 : Double.isNaN(w.beforeTheFumble) ? x1 + (oursLast ? 1.5 : -1.5) : u - w.beforeTheFumble;
                carry(man, clamp(to, -8, 108), clamp(d.r[man] * 0.8 + lane * 7 + (rng.nextDouble() - 0.5) * 9, -23, 23), w.over && !w.fumbled, null, false, RUN);
            }
            return;
        }
        double toU = w.touchback ? clamp(Math.max(u + 3, 103), 0, 109) : x1;
        double toR = out ? Math.signum(r) * 28.2 : clamp(r + (rng.nextDouble() - 0.5) * 5, -25, 25);
        double time = out ? Math.max(0.6, Math.abs(toU - u) / 12) : clamp(Math.abs(toU - u) / 7, 0.9, 1.8);
        d.leg(Ball.LOOSE, -1, toU, toR, 0.15, 1.8, "");
        int near = nearest(0, 9, toU, toR);
        if (!out && !w.touchback) {
            d.move[near] = Moves.arrive(toU, clamp(toR + (d.r[near] > toR ? 1 : -1), -25, 25), d.t + time, 8.6, null);
        }
        d.at(d.t + time, () -> {
            if (w.touchback || out) {
                d.mark(w.touchback ? What.TOUCHBACK : What.OUT_OF_BOUNDS, -1, toU, toR);
            }
            d.leg(Ball.STILL, -1, toU, toR, 0.15, 0, "");
            whistle(toU, toR, 1.5);
        });
    }

    private int nearest(int from, int to, double u, double r) {
        int best = from;
        for (int i = from; i < to; i++) {
            if (Math.hypot(d.u[i] - u, d.r[i] - r) < Math.hypot(d.u[best] - u, d.r[best] - r)) {
                best = i;
            }
        }
        return best;
    }

    /** So far a man who waits on his feet is behind a line he may not cross. */
    static final double BEHIND = 1.5;

    /** Today's kickoff: only the kicker is back, the others wait five yards apart until the ball comes down. */
    private void kickLine(boolean old) {
        put(RB, -8, -3, Role.KICKER);
        d.move[RB] = Moves.hold();
        double front = Math.max(60, los + 8);
        for (int k = 0; k < 10; k++) {
            double r = old ? (k < 5 ? -21 + 3.6 * k : 21 - 3.6 * (k - 5)) : -23.4 + 5.2 * k;
            wide(k, 0, r, Role.COVER);
            d.u[k] = old ? los - BEHIND : front - BEHIND; // his toes, and his helmet too, behind his line
        }
        for (int k = 0; k < 7; k++) {
            wide(11 + k, 0, -21 + 7 * k, Role.LINEBACKER);
            d.u[11 + k] = old ? los + 10 + BEHIND + (k % 2) * 2 : front + 5 + BEHIND;
        }
        wide(18, 0, -9, Role.TIGHT_END);
        wide(19, 0, 9, Role.TIGHT_END);
        d.u[18] = d.u[19] = old ? los + 17 : front + 10.5;
        wide(20, 0, -8, Role.RETURNER);
        wide(21, 0, 8, Role.RETURNER);
        d.u[20] = d.u[21] = old ? Math.min(100, los + 48) : 97;
        stripes(-9, 14, 0, 16);
        d.u[23] = old ? los + 30 : 78;
        d.move[23] = Moves.watch(3, 12, dead);
    }

    private void kickoff() {
        boolean old = w.onside || !Double.isNaN(xc) && xc - los < 22;
        double lands = !Double.isNaN(xc) ? xc : w.touchback ? 104 : old ? los + 12 : 97;
        if (w.touchback && lands < 100.5 && Double.isNaN(xc)) {
            lands = 104;
        }
        kickLine(old);
        double landU = lands;
        double landR = old ? (rng.nextBoolean() ? 1 : -1) * (6 + rng.nextDouble() * 7)
                : p.side() != 0 ? p.side() * (3 + rng.nextDouble() * 10) : (rng.nextDouble() - 0.5) * 26;
        boolean out = w.rolls && !w.returned && p.who().size() < 2 && !score;
        double r = out ? Math.signum(landR) * 27.8 : landR;
        ballAt(los, 0);
        double run = 1.25;
        named(RB, who(0));
        double fly = clamp((landU - los) / 20, 0.8, 3.2);
        d.at(snap - 0.1, () -> d.move[RB] = Moves.kick(los - 0.75, -0.6, snap + run, 8));
        d.at(snap + run, () -> {
            d.mark(What.KICK, RB, los, 0);
            touched = Math.max(touched, 1);
            int man = old ? nearest(11, 20, landU, r) : landR < 0 ? 20 : 21;
            boolean nobody = p.who().size() < 2 && !w.touchback && !score && Math.abs(x1 - landU) < 1;
            boolean hands = !out && !nobody && (!w.touchback || landU < 106 && rng.nextInt(3) > 0) && !(old && oursLast);
            double when = d.t + fly;
            d.leg(Ball.FLY, hands || old && oursLast ? man : -1, landU, r, 0.15, old ? 2 : arc(fly) - 0.4, "");
            d.move[man] = Moves.under(landU, r, when, -1);
            if (!old) {
                d.move[man == 20 ? 21 : 20] = Moves.go(landU - 7, r * 0.4, 5);
            }
            d.move[RB] = Moves.then(d.move[RB], d.t + 0.4, Moves.go(los + 11, 0, 3.5));
            if (old) {
                for (int k = 0; k < 10; k++) {
                    d.move[k] = Moves.go(landU + (k % 2) * 2 - 1, d.r[k] + (r - d.r[k]) * 0.6, 7.5);
                }
            }
            d.at(when, () -> landed(man, landU, r, hands || old && oursLast, out));
        });
    }

    private void goalLine() {
        put(0, -LINE, 0, Role.CENTER);
        for (int k = 1; k <= 3; k++) {
            Role what = k == 1 ? Role.GUARD : k == 2 ? Role.TACKLE : Role.TIGHT_END;
            put(2 * k - 1, -LINE - 0.05 * k, -1.9 * k, what);
            put(2 * k, -LINE - 0.05 * k, 1.9 * k, what);
        }
        put(7, -LINE - 1.1, -7.3, Role.TIGHT_END);
        put(8, -LINE - 1.1, 7.3, Role.TIGHT_END);
        put(QB, -7, 0.75, Role.HOLDER);
        d.face[QB] = -0.4;
        put(RB, -9.8, -2.3, Role.KICKER);
        d.move[RB] = Moves.hold();
        for (int k = 0; k < 9; k++) {
            put(11 + k, LINE, -7.6 + 1.9 * k, Role.RUSHER);
        }
        wide(20, Math.min(6, 106 - los), -6, Role.LINEBACKER);
        wide(21, Math.min(p.good() ? 6 : 200, 106 - los), p.good() ? 6 : 0, p.good() ? Role.LINEBACKER : Role.RETURNER);
        // One under each post.
        stripes(111 - los, -5.5, 111 - los, 5.5);
        d.face[Drill.MEN] = Math.PI;
        for (int i = Drill.MEN; i < Drill.ALL; i++) {
            Move still = Moves.hold();
            Move after = d.move[i];
            d.move[i] = (dr, m, t) -> (t > dead[0] && !p.good() ? after : still).steer(dr, m, t);
        }
    }

    private void fieldGoal() {
        goalLine();
        named(RB, who(0));
        if (p.facts().snapper() != null) {
            named(0, p.facts().snapper().name());
        }
        if (p.facts().holder() != null) {
            named(QB, p.facts().holder().name());
        }
        double tee = los - 7;
        double kick = 1.35;
        boolean block = w.blocked && !p.good();
        snapTo(QB, 0.45, () -> {
            int[] line = {7, 5, 3, 1, 0, 2, 4, 6, 8};
            for (int k = 0; k < 9; k++) {
                double held = block && k == 4 ? 2.6 : 0.6;
                d.move[11 + k] = Moves.rush(QB, 5, held, 3.2, k == 0 ? -3 : k == 8 ? 3 : 0);
                d.move[line[k]] = Moves.block(11 + k, QB, 0, 0.55, 3);
            }
            d.move[QB] = (dr, i, t) -> {
                dr.run(i, tee, hash + 0.75, 1);
                dr.look(i, tee, hash - 0.3);
                dr.body[i] = Body.SET;
            };
            d.move[RB] = Moves.hold();
        });
        d.at(snap + 0.45, () -> give(QB, ""));
        d.at(snap + 0.65, () -> d.leg(Ball.STILL, -1, tee, hash, 0.15, 0, ""));
        d.at(snap + 0.55, () -> d.move[RB] = Moves.kick(tee - 0.6, hash - 0.75, snap + kick, 7));
        // A little longer than a real one: between the posts it has to be seen.
        double fly = clamp(0.8 + (Drill.POSTS - tee) / 29, 1.1, 3.4);
        double miss = (w.wideLeft ? -1 : w.wideRight ? 1 : rng.nextBoolean() ? 1 : -1) * (13 + rng.nextDouble() * 3);
        boolean post = !p.good() && !block && w.upright;
        boolean short_ = w.kickShort && !p.good();
        boolean back = !p.good() && !block && (score && !oursLast || w.returned);
        double toR = p.good() ? (rng.nextDouble() - 0.5) * 3 : short_ ? rng.nextDouble() * 3 : back ? 1 : w.crossbar ? 0 : post ? Math.signum(miss) * 3.08 : miss;
        // Seen from the side: past the far post it would fly through the picture of the goal, so it comes down before it, near
        // the corner; past the near one it goes by this side of it, low and out of the end zone.
        boolean wide = !p.good() && !short_ && !post && !back;
        boolean near = toR * p.offense().way() > 0;
        boolean past = p.good() || wide && near;
        // The far post is drawn a little before the end line and the near one behind it.
        double toU = p.good() ? 115.5 : past ? 113 : short_ ? 105.5 : wide ? 106.5 : w.crossbar ? 110 : near ? 111.6 : 108.5;
        // Half way up the posts, and when it hits one; the bar is at three and a half.
        double high = p.good() ? 9 : past ? 3 : short_ || wide ? 0.15 : w.crossbar ? 3.8 : 7.5;
        d.at(snap + kick, () -> {
            d.mark(What.KICK, RB, tee, hash);
            if (block) {
                int b = nearest(11, 20, tee, hash);
                d.mark(What.BLOCKED, b, d.u[b], d.r[b]);
                looseDone = true;
                lastDowned = QB;
                d.leg(Ball.LOOSE, -1, tee, hash, 0.15, 1.6, "");
                looseBall(clamp(los - 2.5, -5, 105), hash + 1.4);
                return;
            }
            for (int e = 11; e < 20; e++) {
                // Hands up, as high as they can.
                Move was = d.move[e];
                double until = d.t + 0.6;
                d.move[e] = (dr, i, t) -> {
                    was.steer(dr, i, t);
                    if (t < until) {
                        dr.body[i] = Body.CATCHING;
                    }
                };
            }
            for (int e : new int[]{20, 21}) {
                // They turn and look after it.
                d.at(d.t + 0.35 + 0.3 * (e - 20), () -> {
                    if (e == 20 || !back) {
                        d.move[e] = Moves.watchIt(toU, toR);
                    }
                });
            }
            if (back) {
                d.leg(Ball.FLY, 21, 0, 0, 0, arc(fly), "");
                d.move[21] = Moves.under(107, toR, d.t + fly, -1);
                d.at(d.t + fly, () -> {
                    d.mark(What.NO_GOOD, RB, 107, toR);
                    d.mark(What.CATCH, 21, d.u[21], d.r[21]);
                    touched = Math.max(touched, 1);
                    next(21);
                    carry(21, x1, rng.nextDouble() * 24 - 12, w.over, null, false, RUN);
                });
                return;
            }
            d.leg(past ? Ball.KICKED : Ball.FLY, -1, toU, toR, high, past ? fly : arc(fly), "");
            d.at(d.t + fly, () -> {
                d.told = d.t;
                d.mark(p.good() ? What.GOOD : What.NO_GOOD, RB, past ? Drill.POSTS : toU, toR);
                if (past) { // it flies on, and bounces behind the end zone
                    d.at(d.t + Drill.airborne(high, fly) - fly, () -> d.leg(Ball.LOOSE, -1, toU + 1.2, toR * 1.1, 0.15, 0.9, ""));
                } else if (post) { // off it, and back onto the field
                    double falls = Math.sqrt(high / 5.3);
                    double side = Math.signum(miss);
                    d.leg(Ball.FLY, -1, toU - 4.5, toR + side * 2.5, 0.15, high / 4, "");
                    d.at(d.t + falls, () -> d.leg(Ball.LOOSE, -1, toU - 6, toR + side * 4, 0.15, 1, ""));
                } else {
                    d.leg(Ball.LOOSE, -1, wide ? 105.5 : 106.5, wide ? toR * 1.45 : toR, 0.15, wide ? 1.4 : 0.8, "");
                }
                whistle(los, hash, 1.7);
                if (p.good()) {
                    double u = d.u[QB];
                    double r = d.r[QB];
                    d.move[RB] = Moves.joy(u, r);
                    d.move[QB] = Moves.joy(d.u[RB], d.r[RB]);
                    d.move[8] = Moves.party(RB, 0, 1.6, 5);
                    d.move[7] = Moves.party(RB, 2.6, 1.7, 5);
                }
            });
        });
    }

    private static double clamp(double v, double least, double most) {
        return Math.max(least, Math.min(most, v));
    }
}
