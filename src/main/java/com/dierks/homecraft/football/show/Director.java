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
        DOWN, SACK, OUT, SCORE, FUMBLE, KNEE, STAND
    }

    private static final int QB = 9;
    private static final int RB = 10;
    /** Half the way between the hash marks: the ball is always snapped on them or between. */
    private static final double HASH = 3.08;
    private static final double RUN = 8.0;

    final Drill d = new Drill();
    final Role[] role = new Role[Drill.MEN];
    /** When the ball is snapped or kicked off, from the scene's beginning. */
    double snap = 0.8;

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

    Director(Play p, long seed, boolean extra) {
        this.p = p;
        this.extra = extra;
        this.w = new Words(p);
        this.rng = new Random(seed);
        this.kind = p.kind();
        this.ours = p.offense() == Side.NONE ? Side.HOME : p.offense();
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
        d.move[man] = Moves.SET;
    }

    private void wide(int man, double ahead, double r, Role what) {
        put(man, ahead, 0, what);
        d.r[man] = clamp(r, -24.5, 24.5);
        d.move[man] = Moves.hold();
    }

    /** The usual eleven against eleven. {@code strong}: the side of the tight end, 1 right, -1 left. */
    private void scrimmage(boolean gun, boolean heavy, int strong) {
        put(0, -0.85, 0, Role.CENTER);
        put(1, -0.95, -1.5, Role.GUARD);
        put(2, -0.95, 1.5, Role.GUARD);
        put(3, -1.15, -3.05, Role.TACKLE);
        put(4, -1.15, 3.05, Role.TACKLE);
        put(5, -1.1, strong * 4.7, Role.TIGHT_END);
        double far = 19 + rng.nextDouble() * 3;
        if (heavy) {
            put(6, -1.2, -strong * 4.7, Role.TIGHT_END);
            wide(7, -1.5, strong * (far - 4), Role.RECEIVER);
            put(8, -4.6, 0, Role.RUNNING_BACK);
        } else {
            wide(6, -0.9, -strong * far, Role.RECEIVER);
            wide(7, -1.6, strong * far, Role.RECEIVER);
            wide(8, -1.7, hash + (rng.nextInt(3) == 0 ? strong * 9.5 : -strong * 8.5), Role.RECEIVER);
        }
        put(QB, gun ? -5 : -2.05, 0, Role.QUARTERBACK);
        d.move[QB] = Moves.hold();
        put(RB, gun ? -5.3 : -7.2, gun ? (rng.nextBoolean() ? 1.7 : -1.7) : 0, Role.RUNNING_BACK);
        d.move[RB] = Moves.hold();

        double shade = rng.nextDouble() * 0.6 - 0.3;
        put(11, 0.95, -4.5 + shade, Role.DEFENSIVE_END);
        put(12, 0.9, -1.4 + shade, Role.DEFENSIVE_TACKLE);
        put(13, 0.9, 1.6 + shade, Role.DEFENSIVE_TACKLE);
        put(14, 0.95, 4.5 + shade, Role.DEFENSIVE_END);
        double room = 108.5 - los;
        put(15, Math.min(4.4, room * 0.5), -2.6, Role.LINEBACKER);
        put(16, Math.min(4.4, room * 0.5), 2.6, Role.LINEBACKER);
        if (heavy) {
            put(17, 1.1, strong * 6.2, Role.LINEBACKER);
        } else {
            wide(17, Math.min(4.2, room * 0.5), d.r[8] * 0.94, Role.CORNERBACK);
        }
        for (int i = 15; i <= 17; i++) {
            d.move[i] = Moves.hold();
        }
        double off = Math.min(rng.nextInt(3) == 0 ? 1.6 : 5.5 + rng.nextDouble() * 1.8, room * 0.6);
        wide(18, heavy ? 4 : off, heavy ? hash - strong * 7.5 : d.r[6] * 0.97, Role.CORNERBACK);
        wide(19, off, d.r[7] * 0.97, Role.CORNERBACK);
        double depth = heavy ? 7 : 11.5;
        wide(20, Math.min(depth, room * 0.8), hash - 6.5, Role.SAFETY);
        wide(21, Math.min(depth + 1, room * 0.85), hash + 7, Role.SAFETY);
    }

    private void ballAt(double u, double r) {
        d.leg(Ball.STILL, -1, u, r, 0.15, 0, "");
    }

    /** The snap: through the air to a man behind, and everybody goes. */
    private void snapTo(int man, double fly, Runnable then) {
        ballAt(los, hash);
        d.at(snap, () -> {
            d.mark(What.SNAP, 0, los, hash);
            d.leg(Ball.FLY, man, 0, 0, 0, fly > 0.5 ? 0.5 : 0.15, "");
            then.run();
        });
    }

    private String nextName() {
        return touched < p.who().size() ? p.who().get(touched++) : "";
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
        double held = collapse ? 1.5 : 0.85;
        for (int k = 0; k < 4; k++) {
            d.move[block[k]] = Moves.block(rush[k], at, 0, 0.1, 5.2);
            d.move[rush[k]] = Moves.rush(at, 5.6, held, 2.5, k == 0 ? -2.2 : k == 3 ? 2.2 : 0);
        }
        d.move[0] = Moves.block(rng.nextBoolean() ? 12 : 13, at, 0, 0.1, 4.5);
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
        double hole = switch (gap) {
            case 0 -> way * 0.75;
            case 1 -> side * 2.3;
            case 2 -> side * 4.0;
            default -> side * (7.8 + rng.nextDouble() * 2);
        };
        double[] fumble = fumbleSpot(x1);
        double toU = fumble != null ? fumble[0] : x1;
        double toR = clamp(hash + hole + side * Math.min(9, Math.max(0, gain) * 0.35) + (rng.nextDouble() - 0.5) * Math.min(8, Math.abs(gain) * 0.6), -23, 23);

        if (w.scramble) {
            double away = way * (5 + rng.nextDouble() * 2);
            snapTo(QB, 0.35, () -> {
                protect(QB, true);
                routes(-1);
                d.move[QB] = Moves.go(los - 7.4, hash, 5);
            });
            d.at(snap + 0.35, () -> give(QB, nextName()));
            d.at(snap + 1.7, () -> carry(QB, toU, clamp(toR + away, -24, 24), w.out && fumble == null,
                    new double[][]{{los - 6.5, hash + way * 4}, {los - 0.5, hash + way * (6 + gap)}}, false, 7.4));
            return;
        }

        int runner = w.direct ? QB : RB;
        double hand = gun ? 0.75 : 1.05;
        double meshU = gun ? los - 4.3 : los - 4.9;
        double meshR = hash + way * 0.55;
        double[][] via = gain < -1 ? new double[0][] : new double[][]{{los - 0.4, hash + hole}, {los + Math.min(2.4, Math.max(0.3, gain * 0.6)), hash + hole * 1.05}};
        snapTo(QB, gun ? 0.3 : 0.12, () -> {
            runBlocks(runner, way, gap);
            if (runner == RB) {
                d.move[QB] = Moves.arrive(gun ? los - 4.7 : los - 4.6, meshR - way * 1.35, snap + hand - 0.05, 4.5, null);
                d.move[RB] = Moves.arrive(meshU, meshR, snap + hand - 0.05, 7.5, null);
            }
        });
        if (runner == QB) {
            d.at(snap + 0.3, () -> give(QB, nextName()));
            d.at(snap + 0.4, () -> carry(QB, toU, toR, w.out && fumble == null, via, true, 7.6));
            return;
        }
        d.at(snap + (gun ? 0.3 : 0.12), () -> give(QB, ""));
        d.at(snap + hand, () -> {
            d.mark(What.HANDOFF, RB, d.u[RB], d.r[RB]);
            give(RB, nextName());
            carry(RB, toU, toR, w.out && fumble == null, via, true, RUN);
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
            d.move[e] = Moves.chase(2.2 + rng.nextDouble(), e < 18 ? 5.2 : 4.2, 0.35 + rng.nextDouble() * 0.3, new boolean[1]);
        }
    }

    /** Everybody but the target runs a route (or stays in to help), each with somebody on him. */
    private void routes(int target) {
        int stay = target == RB ? 5 : rng.nextInt(3) == 0 ? 5 : RB;
        for (int m : new int[]{5, 6, 7, 8, RB}) {
            if (m == target) {
                continue;
            }
            if (m == stay) {
                d.move[m] = Moves.block(m == 5 ? (d.r[5] > hash ? 14 : 11) : d.r[RB] > hash ? 13 : 12, QB, 0, 0, 5);
                continue;
            }
            d.move[m] = Moves.follow(route(m), null, 0);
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
            d.move[c[0]] = Moves.cover(c[1], d.u[c[0]] - d.u[c[1]], late ? -1.6 : 0.4 + rng.nextDouble(), in, late ? 3.2 : 1.9);
        }
        int near = d.r[5] > hash ? 16 : 15;
        int other = near == 16 ? 15 : 16;
        d.move[near] = target == 5 ? Moves.cover(5, 4.5, beaten ? -1.4 : 0.8, 1, 1.8) : Moves.zone(los + 6, hash + (near == 16 ? 5 : -5), QB);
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
        double cr = catchAcross(target, p.side());
        if (w.out && how == Kind.PASS && x1 - cu < 7 && p.side() != 0) {
            cr = p.side() * (20 + rng.nextDouble() * 3.5);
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
        // Who picks it off knows it from the snap: he drops back to the spot and is there when the ball is.
        int thief = how == Kind.INTERCEPTION ? thief(cu, cr) : -1;
        if (thief >= 0) {
            back(thief, cu, cr, caught - snap - 0.4);
        }
        int line = p.side() != 0 ? p.side() : d.r[target] >= 0 ? 1 : -1;
        double top = arc(fly);

        snapTo(QB, gun ? 0.32 : 0.12, () -> {
            protect(QB, false);
            routes(target);
            coverage(target, beaten);
            d.move[QB] = Moves.go(pocket, hash, gun ? 3.6 : 5.6);
            double short_ = how == Kind.INTERCEPTION ? 1.7 : 0;
            d.move[target] = Moves.follow(routeTo(target, point[0] - short_, point[1], caught), Body.CATCHING, away ? 1e9 : caught - 0.3);
            if (thief >= 0) {
                double needs = Math.hypot(d.u[thief] - point[0], d.r[thief] - point[1]) / 5.6 + 0.5;
                d.at(Math.max(d.t, caught - needs), () -> {
                    d.rail(thief, new Path(new double[]{d.t, caught}, new double[]{d.u[thief], point[0]}, new double[]{d.r[thief], point[1]}, 2,
                            d.vu[thief], d.vr[thief]));
                    d.move[thief] = new Busy((dr, i, t) -> {
                        dr.look(i, pocket, hash);
                        dr.body[i] = t > caught - 0.3 ? Body.CATCHING : null;
                    });
                });
            }
        });
        d.at(snap + (gun ? 0.32 : 0.12), () -> give(QB, nextName()));
        d.at(snap + throwAt - 0.55, () -> {
            // One step up, his eyes on his man, and the arm.
            double from = d.t;
            d.move[QB] = (dr, i, t) -> {
                dr.run(i, pocket + 0.7, hash, 2);
                dr.look(i, point[0], point[1]);
                if (t > from + 0.25) {
                    dr.body[i] = Body.THROWING;
                }
            };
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
                d.at(caught, () -> picked(thief));
            }
            if (how == Kind.INCOMPLETE && w.defended && !away) {
                int hand = thief(point[0], point[1]);
                d.move[hand] = Moves.arrive(point[0] + 0.3, point[1] + (d.r[hand] > point[1] ? 1.2 : -1.2), caught, 9.2, Body.CATCHING);
            }
            // The others see it fly.
            d.at(d.t + 0.3, () -> {
                for (int e : new int[]{15, 16, 20, 21}) {
                    if (e != busy(target) && !(d.move[e] instanceof Busy)) {
                        d.move[e] = Moves.arrive(point[0] + (d.u[e] > point[0] ? 3 : -3), point[1] + (d.r[e] > point[1] ? 2.5 : -2.5), caught + 0.7, 7.2, null);
                    }
                }
            });
            if (how == Kind.PASS && !score && Math.abs(x1 - point[0]) < 7) {
                // Caught, but not for long: the nearest one is on his way already.
                int near = thief(x1, point[1]);
                d.move[near] = new Busy(Moves.arrive(x1 + 1.5, point[1] + (d.r[near] > point[1] ? 0.9 : -0.9), caught + 0.35, 9, null));
            }
            d.at(d.t + 0.35, () -> d.move[QB] = Moves.rest(point[0], point[1], 99));
        });
        if (how == Kind.PASS) {
            d.at(caught, () -> {
                d.mark(What.CATCH, target, d.u[target], d.r[target]);
                give(target, nextName());
                double[] fumble = fumbleSpot(Math.max(x1, d.u[target] + 2));
                double toU = fumble != null ? fumble[0] : x1;
                double toR = clamp(d.r[target] + d.vr[target] * 0.5 + (rng.nextDouble() - 0.5) * Math.min(14, Math.abs(toU - d.u[target])), -24, 24);
                carry(target, toU, toR, w.out && fumble == null, null, false, RUN);
            });
        } else if (how == Kind.INCOMPLETE) {
            d.at(caught, () -> {
                double bu = away ? point[0] : point[0] + (w.defended ? 0 : 1.6);
                double br = away ? line * 27.9 : point[1];
                d.mark(What.INCOMPLETE, target, bu, br);
                if (extra) {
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
        give(thief, nextName());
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
        carry(thief, x1, clamp(d.r[thief] * 0.6 + (rng.nextDouble() - 0.5) * 16, -23, 23), w.out, null, false, RUN);
    }

    private void sack() {
        boolean gun = w.shotgun || rng.nextInt(4) > 0;
        scrimmage(gun, false, rng.nextBoolean() ? 1 : -1);
        double when = 2.3 + rng.nextDouble() * 0.9;
        double drop = clamp(Math.min(los - 6.8, x1 + 0.5), -8.5, 109);
        double[] fumble = fumbleSpot(Math.min(x1, los - 5));
        double toU = fumble != null ? fumble[0] : x1;
        double toR = hash + (rng.nextDouble() - 0.5) * 6;
        snapTo(QB, gun ? 0.32 : 0.12, () -> {
            protect(QB, true);
            routes(-1);
            d.move[QB] = Moves.go(drop, hash, gun ? 3.4 : 5.2);
        });
        d.at(snap + (gun ? 0.32 : 0.12), () -> give(QB, nextName()));
        d.at(snap + when - 1.35, () -> {
            double far = Math.hypot(toU - d.u[QB], toR - d.r[QB]);
            Path way = new Path(new double[]{d.t, d.t + Math.max(1.35, far / 5.5)}, new double[]{d.u[QB], toU + 0.2},
                    new double[]{d.r[QB], toR}, 2, d.vu[QB], d.vr[QB]);
            d.rail(QB, way);
            tacklers(QB, toU, toR, way.end(), 1 + rng.nextInt(2), 11, 17);
            d.at(way.end(), () -> arrived(QB, toU, toR, fumble != null ? End.FUMBLE : End.SACK));
        });
    }

    private void kneel() {
        scrimmage(false, true, 1);
        // Two backs beside him, one far behind: nobody wants to play any more.
        put(8, -3.4, -1.6, Role.RUNNING_BACK);
        put(RB, -3.4, 1.6, Role.RUNNING_BACK);
        wide(7, -11, hash, Role.RECEIVER);
        double spot = Math.min(x1, los - 0.6);
        snapTo(QB, 0.12, () -> {
            for (int i = 0; i < 22; i++) {
                d.move[i] = Moves.hold();
            }
            for (int i = 0; i < 5; i++) {
                d.move[i] = Moves.go(los - 0.4, d.r[i], 1);
            }
        });
        d.at(snap + 0.15, () -> {
            give(QB, nextName());
            carry(QB, spot, hash, End.KNEE, null, true, 1.1);
        });
    }

    private void spike() {
        scrimmage(false, false, 1);
        snapTo(QB, 0.12, () -> {
            protect(QB, false);
            routes(-1);
            d.move[QB] = (dr, i, t) -> {
                dr.run(i, los - 3.4, hash, 3);
                dr.look(i, los, hash);
                dr.body[i] = t > snap + 0.35 ? Body.THROWING : null;
            };
        });
        d.at(snap + 0.12, () -> give(QB, nextName()));
        d.at(snap + 0.75, () -> {
            d.mark(What.THROW, QB, d.u[QB], d.r[QB]);
            d.leg(Ball.FLY, -1, d.u[QB] + 1, hash, 0.15, 0, "");
        });
        d.at(snap + 0.95, () -> {
            d.mark(What.INCOMPLETE, QB, los - 2.4, hash);
            d.leg(Ball.LOOSE, -1, los - 1.6, hash + 1.2, 0.15, 1.1, "");
            whistle(los - 2, hash, 1.5);
        });
    }

    // ---- with the ball ----

    private void carry(int man, double toU, double toR, boolean out, double[][] via, boolean line, double speed) {
        boolean mine = man < 11;
        End end = !looseDone && loose(mine) ? End.FUMBLE : score && mine == oursLast ? End.SCORE : out ? End.OUT
                : kind == Kind.SACK && man == QB ? End.SACK : End.DOWN;
        if (end == End.OUT) {
            toR = (Math.abs(toR) > 6 ? Math.signum(toR) : d.r[man] >= 0 ? 1 : -1) * 27.5;
        }
        carry(man, toU, toR, end, via, line, speed);
    }

    /** From where he is to that place with the ball, everybody else after him or for him. */
    private void carry(int man, double toU, double toR, End end, double[][] via, boolean line, double speed) {
        boolean mine = man < 11;
        if (end == End.SCORE) {
            double inside = 3.2 + rng.nextDouble() * 3;
            toU = mine ? clamp(Math.max(100, d.u[man]) + inside, 101.5, 107.5) : clamp(Math.min(0, d.u[man]) - inside, -7.5, -1.5);
        }
        Path way = way(man, toU, toR, via, speed, end != End.SCORE);
        if (end == End.DOWN || end == End.FUMBLE) {
            // Somebody must be able to be there: he runs no faster than that.
            double need = 9;
            for (int e = mine ? 11 : 0, last = e + 11; e < last; e++) {
                need = Math.min(need, (Math.hypot(d.u[e] - toU, d.r[e] - toR) - 1.2) / 7.8 + 0.15);
            }
            double has = way.end() - d.t;
            if (has < need) {
                way = way(man, toU, toR, via, speed * Math.max(0.5, has / need), true);
                if (way.end() < d.t + need && need - has < 1) {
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
        if (end != End.KNEE) {
            flow(man, line, when);
        }
        boolean far = when - d.t > 2.5;
        boolean glad = end == End.SCORE || end == End.FUMBLE && mine == oursLast;
        if (far && (glad || !line && end != End.KNEE)) {
            // On a long way some run along, so that nobody has to be glad (or pick it up) alone.
            int our = mine ? 0 : 11;
            double[][] beside = {{3.5, -2.6}, {2, 3.4}, {-1.5, -4.5}, {-3, 5.5}};
            for (int k = 0; k < (glad ? 4 : 2); k++) {
                int best = -1;
                for (int f = our; f < our + 11; f++) {
                    if (f != man && !(d.move[f] instanceof Busy) && role[f].build > 1
                            && (best < 0 || Math.abs(d.u[f] - u) + d.apart(f, man) < Math.abs(d.u[best] - u) + d.apart(best, man))) {
                        best = f;
                    }
                }
                if (best >= 0) {
                    d.move[best] = new Busy(Moves.escort(beside[k][0], beside[k][1]));
                }
            }
        }
        int hunters = switch (end) {
            case DOWN, FUMBLE -> Math.abs(toU - los) < 9 && line ? 2 + rng.nextInt(2) : 1 + rng.nextInt(3);
            case OUT -> rng.nextInt(3) > 0 || far ? 1 : 0; // after a long run somebody pushes him out
            case SACK -> 2;
            default -> 0;
        };
        if (hunters > 0) {
            int first = mine ? 11 : 0;
            d.at(when - 2.0, () -> tacklers(man, u, r, when, hunters, first, first + 11));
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
                d.mark(extra ? What.GOOD : What.TOUCHDOWN, man, d.u[man], d.r[man]);
                d.mark(What.WHISTLE, -1, d.u[man], d.r[man]);
            });
        }
        d.at(when, () -> arrived(man, u, r, end));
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
        ts[0] = d.t;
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

    /** Around a man with the ball: his team blocks for him, the other one hunts him. */
    private void flow(int man, boolean line, double when) {
        boolean mine = man < 11;
        int theirs = mine ? 11 : 0;
        int our = mine ? 0 : 11;
        boolean[] dive = {when - d.t > 1.6};
        if (line && score && mine == oursLast) {
            // The two safeties run after him to the end.
            d.move[20] = Moves.chase(2.6, 7.4, 0.3, null);
            d.move[21] = Moves.chase(3.4, 7.4, 0.3, null);
        }
        if (!line) {
            boolean[] taken = new boolean[Drill.MEN];
            for (int k = 0; k < 3 && when - d.t > 2.5; k++) {
                // Three of the quicker ones never give up, and nobody holds them.
                int best = -1;
                for (int e = theirs; e < theirs + 11; e++) {
                    if (!taken[e] && (best < 0 || d.apart(e, man) - role[e].build * 6 < d.apart(best, man) - role[best].build * 6)) {
                        best = e;
                    }
                }
                taken[best] = true;
                d.move[best] = Moves.chase(2.9 + k * 1.3, 8.1, 0.1, null);
            }
            for (int e = theirs; e < theirs + 11; e++) {
                if (taken[e]) {
                    continue;
                }
                double quick = role[e].build == 1 ? 5.6 : 7.3;
                d.move[e] = Moves.chase(1.9 + rng.nextDouble() * 1.4, quick + rng.nextDouble() * 0.8, rng.nextDouble() * 0.3, dive);
            }
            for (int f = our; f < our + 11; f++) {
                if (f == man) {
                    continue;
                }
                int best = -1;
                double least = 16;
                for (int e = theirs; e < theirs + 11; e++) {
                    double cost = d.apart(f, e) + d.apart(e, man) * 0.25;
                    if (!taken[e] && cost < least) {
                        least = cost;
                        best = e;
                    }
                }
                if (best >= 0) {
                    taken[best] = true;
                    d.move[f] = Moves.block(best, man, 0, 0.3, 6.4);
                } else {
                    d.move[f] = Moves.chase(5 + rng.nextDouble() * 3, 4.6, 0.3, null);
                }
            }
        }
    }

    /** The nearest of them who can still be there in time bring him down. */
    private void tacklers(int man, double u, double r, double when, int many, int from, int to) {
        double left = Math.max(0.05, when - d.t);
        boolean[] in = new boolean[Drill.MEN];
        for (int k = 0; k < many; k++) {
            int best = -1;
            double least = 1e9;
            for (int e = from; e < to; e++) {
                double far = Math.hypot(d.u[e] - u, d.r[e] - r);
                if (!in[e] && t(e) && far < least) {
                    least = far;
                    best = e;
                }
            }
            if (best < 0 || k > 0 && least / left > 7.5) {
                return;
            }
            in[best] = true;
            d.shy[best] = false;
            d.move[best] = Moves.tackle(man, u, r, when, 0.9 + rng.nextDouble() * 0.5);
        }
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
                celebrate(man, extra ? 3 : 6);
                d.over = d.t + (extra ? 1.6 : 3.0);
            }
            case FUMBLE -> {
                looseDone = true;
                d.mark(What.FUMBLE, man, u, r);
                d.downUntil[man] = d.t + 1.6;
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
            default -> {
                boolean knee = end == End.KNEE;
                if (knee && w.touchback) {
                    d.mark(What.TOUCHBACK, man, u, r);
                } else if (!knee) {
                    d.mark(end == End.SACK ? What.SACK : What.TACKLE, man, u, r);
                }
                stay(man);
                pin(man, u, r, 0.3);
                d.downUntil[man] = d.t + (knee ? 1.0 : 1.35);
                if (p.safety()) {
                    d.mark(What.SAFETY, man, u, r);
                }
                if (extra) {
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
        boolean pile = d.carrier >= 0;
        for (int i = 0; i < Drill.MEN; i++) {
            if (i == d.carrier || !d.shy[i] && pile) {
                continue;
            }
            d.move[i] = Moves.rest(u, r, 5 + rng.nextDouble() * 9);
        }
        d.over = d.t + after;
    }

    private void celebrate(int hero, int many) {
        boolean mine = hero < 11;
        int our = mine ? 0 : 11;
        double turn = rng.nextDouble() * 6;
        boolean[] in = new boolean[Drill.MEN];
        for (int k = 0; k < 10; k++) {
            int best = -1;
            double least = 1e9;
            for (int f = our; f < our + 11; f++) {
                if (f != hero && !in[f] && d.apart(f, hero) < least) {
                    least = d.apart(f, hero);
                    best = f;
                }
            }
            in[best] = true;
            d.move[best] = k < many ? Moves.party(hero, turn + k * 2 * Math.PI / many, many > 5 ? 1.75 : 1.6, 7.6)
                    : least < 25 ? Moves.party(hero, turn + k * 1.6, 3.6 + rng.nextDouble() * 2, 5) : Moves.rest(d.u[hero], d.r[hero], 6);
        }
        int other = mine ? 11 : 0;
        for (int e = other; e < other + 11; e++) {
            // Hands on their hips, away from it.
            double du = d.u[e] - d.u[hero];
            double dr = d.r[e] - d.r[hero];
            double far = Math.max(1, Math.hypot(du, dr));
            d.move[e] = far < 7 ? Moves.go(d.u[e] - (mine ? 4 : -4), d.r[e] + dr / far * 3, 1.8) : Moves.rest(d.u[hero], d.r[hero], 99);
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
        if (w.out && p.recovered() == Side.NONE && !score) {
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
        boolean stays = !score && Math.abs(x1 - u) < 4.5;
        double gu = stays ? x1 : u + way * (1.5 + rng.nextDouble() * 1.5);
        if (score && mine && u > 95 || score && !mine && u < 5) {
            gu = mine ? 101.5 : -1.5;
        }
        double gr = clamp(r + (rng.nextDouble() - 0.5) * 6, -25, 25);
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
        int man = best;
        double time = clamp(least / 7.6, 0.9, 7);
        double when = d.t + time;
        d.leg(Ball.LOOSE, -1, gu, gr, 0.15, 0.9, "");
        d.offRail(lastDowned);
        d.move[lastDowned] = Moves.rest(gu, gr, 3);
        Path to = new Path(new double[]{d.t, when}, new double[]{d.u[man], gu}, new double[]{d.r[man], gr}, 2, d.vu[man], d.vr[man]);
        d.rail(man, to);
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
                boolean goes = divers[i];
                double ring = goes ? 1.3 : 3.5 + rng.nextDouble() * 2;
                double a = Math.atan2(d.r[i] - gr, d.u[i] - gu);
                d.shy[i] = true;
                d.move[i] = far < 16 ? Moves.go(gu + Math.cos(a) * ring, gr + Math.sin(a) * ring, goes ? 5.5 : 4.5) : Moves.rest(gu, gr, 12);
            }
        }
        d.at(when, () -> {
            d.mark(What.RECOVERY, man, finalU, gr);
            touched = Math.max(touched, p.who().size() - 1);
            give(man, touched > 0 && p.who().size() > 1 ? nextName() : "");
            if (score && (mine ? finalU >= 100 : finalU <= 0)) {
                carry(man, finalU, gr, End.SCORE, null, false, 5);
            } else if (stays && !score) {
                arrived(man, finalU, gr, End.DOWN);
            } else {
                carry(man, x1, clamp(gr * 0.8 + (rng.nextDouble() - 0.5) * 12, -23, 23), w.out, null, false, RUN);
            }
        });
    }

    // ---- kicks ----

    private void puntLine(double lands) {
        put(0, -0.85, 0, Role.CENTER);
        put(1, -0.95, -1.6, Role.GUARD);
        put(2, -0.95, 1.6, Role.GUARD);
        put(3, -1.1, -3.3, Role.TACKLE);
        put(4, -1.1, 3.3, Role.TACKLE);
        put(5, -2.3, -4.9, Role.COVER);
        put(6, -2.3, 4.9, Role.COVER);
        wide(7, -0.9, -21.5, Role.GUNNER);
        wide(8, -0.9, 21.5, Role.GUNNER);
        put(QB, -14, 0, Role.PUNTER);
        put(RB, -6, 1.7, Role.COVER);
        d.move[QB] = Moves.hold();
        for (int k = 0; k < 6; k++) {
            put(11 + k, 0.95, -5.5 + 2.2 * k, Role.RUSHER);
        }
        wide(17, 1.4, -21.2, Role.CORNERBACK);
        wide(18, 1.4, 21.2, Role.CORNERBACK);
        put(19, 5.5, -4, Role.LINEBACKER);
        put(20, 5.5, 4, Role.LINEBACKER);
        d.move[19] = Moves.hold();
        d.move[20] = Moves.hold();
        wide(21, 0, 0, Role.RETURNER);
        d.u[21] = clamp(lands, 20, 104);
    }

    private void punt() {
        double from = Math.max(los - 12, -7);
        boolean nobody = p.who().size() < 2 && !w.muffed && !score && Math.abs(x1 - (Double.isNaN(xc) ? x1 : xc)) < 1;
        boolean caught = !(w.touchback || w.downed || nobody || w.out && Math.abs(x1 - (Double.isNaN(xc) ? x1 : xc)) < 4) || w.fairCatch;
        double lands = !Double.isNaN(xc) ? xc : w.touchback ? 99 : caught && !w.fairCatch ? x1 + 7 : x1;
        if (score && Double.isNaN(xc)) {
            lands = oursLast ? 88 : clamp(los + 45, 40, 90);
        }
        boolean block = w.blocked;
        double landU = clamp(lands, from + 15, 108);
        puntLine(w.touchback ? landU - 8 : landU + 1);
        double landR = p.side() != 0 ? p.side() * (6 + rng.nextDouble() * 12) : (rng.nextDouble() - 0.5) * 24;
        boolean outKick = w.out && !caught;
        double kick = block ? 2.35 : 2.0;
        // Hangs a little longer when they are on him at once.
        boolean soon = caught && !w.fairCatch && !score && Math.abs(x1 - landU) < 7;
        double fly = clamp((landU - from) / (soon ? 16.5 : 20), 0.8, soon ? 3.9 : 3.2);
        double up = Math.max(fly, Math.hypot(landU - from, outKick ? 28 + Math.abs(hash) : landR - hash) / 28); // a short one far to the side
        snapTo(QB, 0.7, () -> {
            for (int k = 0; k < 6; k++) {
                d.move[11 + k] = Moves.rush(QB, 5.4, block ? 1.8 : 1.0, block ? 2.0 : 3.6, k == 0 ? -2 : k == 5 ? 2 : 0);
            }
            int[] line = {3, 1, 0, 2, 4, 6};
            for (int k = 0; k < 6; k++) {
                d.move[line[k]] = Moves.block(11 + k, QB, 0, 0.3, 4.5);
            }
            d.move[5] = Moves.block(11, QB, 0, 0.2, 4);
            d.move[RB] = Moves.hold();
            for (int g : new int[]{7, 8}) {
                d.move[g] = Moves.go(landU - (soon ? 1.8 : 4), landR + (g == 7 ? -2.5 : 2.5), 9);
                d.move[g + 10] = Moves.cover(g, 0.5, 0.6, g == 7 ? 1 : -1, 1);
            }
        });
        d.at(snap + 0.7, () -> {
            give(QB, nextName());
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
                d.move[b == 11 ? 3 : 6] = Moves.block(b == 11 ? 12 : 15, QB, 0, 0.3, 4.5);
                d.at(snap + 0.75, () -> d.move[b] = Moves.arrive(from + 1.5, hash + turn * 0.3, snap + kick, 9.3, Body.CATCHING));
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
            d.move[21] = hands ? Moves.arrive(landU, r, when, 8, Body.CATCHING) : Moves.go(clamp(landU - 2, 0, 104), r * 0.7 + 5, 4);
            d.at(d.t + 0.35, () -> d.move[QB] = Moves.go(los + 12, hash, 3.5));
            for (int c = 0; c < 11; c++) {
                if (c == QB || c == 7 || c == 8) {
                    continue;
                }
                double lane = (d.r[c] - hash) * 2.2;
                d.move[c] = Moves.go(landU - 9 - rng.nextDouble() * 4, clamp(landR + lane, -24, 24), 6.8);
            }
            // The others turn and run back with them.
            int[] with = {3, 1, 0, 2, 4, 6};
            for (int k = 0; k < 6; k++) {
                d.move[11 + k] = Moves.block(with[k], 21, 0, 0, 6.4);
            }
            d.move[19] = Moves.block(5, 21, 0, 0, 6.4);
            d.move[20] = Moves.block(RB, 21, 0, 0, 6.4);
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
                d.downUntil[man] = d.t + 0.8;
                looseBall(d.u[man], d.r[man]);
                return;
            }
            d.mark(What.CATCH, man, d.u[man], d.r[man]);
            touched = Math.max(touched, 1);
            give(man, nextName());
            if (w.fairCatch) {
                d.mark(What.FAIR_CATCH, man, d.u[man], d.r[man]);
                carry(man, x1, d.r[man], End.STAND, null, true, 3);
            } else if (w.touchback) {
                carry(man, clamp(d.u[man], 101, 108), d.r[man], End.KNEE, null, true, 3);
            } else {
                // Run back and then lost: he has it as far as the sentence says, and only there it comes loose.
                double to = !w.fumbled ? x1 : Double.isNaN(w.beforeTheFumble) ? x1 + (oursLast ? 1.5 : -1.5) : u - w.beforeTheFumble;
                carry(man, clamp(to, -8, 108), clamp(d.r[man] * 0.7 + (rng.nextDouble() - 0.5) * 22, -23, 23), w.out && !w.fumbled, null, false, RUN);
            }
            return;
        }
        double toU = w.touchback ? clamp(Math.max(u + 3, 103), 0, 109) : x1;
        double toR = out ? Math.signum(r) * 28.2 : clamp(r + (rng.nextDouble() - 0.5) * 5, -25, 25);
        double time = out ? Math.max(0.6, Math.abs(toU - u) / 12) : clamp(Math.abs(toU - u) / 7, 0.9, 1.8);
        d.leg(Ball.LOOSE, -1, toU, toR, 0.15, 1.8, "");
        int near = nearest(0, 9, toU, toR);
        if (!out && !w.touchback) {
            d.move[near] = Moves.arrive(toU, clamp(toR + (d.r[near] > toR ? 1.2 : -1.2), -25, 25), d.t + time, 8.6, null);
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

    /** Today's kickoff: only the kicker is back, the others wait five yards apart until the ball comes down. */
    private void kickLine(boolean old) {
        put(RB, -8, -3, Role.KICKER);
        d.move[RB] = Moves.hold();
        double front = Math.max(60, los + 8);
        for (int k = 0; k < 10; k++) {
            double r = old ? (k < 5 ? -21 + 3.6 * k : 21 - 3.6 * (k - 5)) : -23.4 + 5.2 * k;
            wide(k, 0, r, Role.COVER);
            d.u[k] = old ? los - 1 : front;
        }
        for (int k = 0; k < 7; k++) {
            wide(11 + k, 0, -21 + 7 * k, Role.LINEBACKER);
            d.u[11 + k] = old ? los + 10.5 + (k % 2) * 2 : front + 5;
        }
        wide(18, 0, -9, Role.TIGHT_END);
        wide(19, 0, 9, Role.TIGHT_END);
        d.u[18] = d.u[19] = old ? los + 17 : front + 9.5;
        wide(20, 0, -8, Role.RETURNER);
        wide(21, 0, 8, Role.RETURNER);
        d.u[20] = d.u[21] = old ? Math.min(100, los + 48) : 97;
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
        boolean out = w.out && !w.returned && p.who().size() < 2 && !score;
        double r = out ? Math.signum(landR) * 27.8 : landR;
        ballAt(los, 0);
        double run = 1.25;
        double fly = clamp((landU - los) / 20, 0.8, 3.2);
        d.at(snap - 0.1, () -> d.move[RB] = Moves.arrive(los - 0.75, -0.6, snap + run, 7.5, Body.KICKING));
        d.at(snap + run, () -> {
            d.mark(What.KICK, RB, los, 0);
            touched = Math.max(touched, 1);
            int man = old ? nearest(11, 20, landU, r) : landR < 0 ? 20 : 21;
            boolean nobody = p.who().size() < 2 && !w.touchback && !score && Math.abs(x1 - landU) < 1;
            boolean hands = !out && !nobody && (!w.touchback || landU < 106 && rng.nextInt(3) > 0) && !(old && oursLast);
            double when = d.t + fly;
            d.leg(Ball.FLY, hands || old && oursLast ? man : -1, landU, r, 0.15, old ? 2 : arc(fly) - 0.4, "");
            d.move[man] = Moves.arrive(landU, r, when, 8.2, Body.CATCHING);
            if (!old) {
                d.move[man == 20 ? 21 : 20] = Moves.go(landU - 7, r * 0.4, 5);
            }
            d.at(d.t + 0.4, () -> d.move[RB] = Moves.go(los + 11, 0, 3.5));
            if (old) {
                for (int k = 0; k < 10; k++) {
                    d.move[k] = Moves.go(landU + (k % 2) * 2 - 1, d.r[k] + (r - d.r[k]) * 0.6, 7.5);
                }
            }
            d.at(when, () -> landed(man, landU, r, hands || old && oursLast, out));
        });
    }

    private void goalLine() {
        put(0, -0.85, 0, Role.CENTER);
        for (int k = 1; k <= 3; k++) {
            Role what = k == 1 ? Role.GUARD : k == 2 ? Role.TACKLE : Role.TIGHT_END;
            put(2 * k - 1, -0.9 - 0.1 * k, -1.35 * k, what);
            put(2 * k, -0.9 - 0.1 * k, 1.35 * k, what);
        }
        put(7, -2.2, -5.1, Role.TIGHT_END);
        put(8, -2.2, 5.1, Role.TIGHT_END);
        put(QB, -7, 0.75, Role.HOLDER);
        d.face[QB] = -0.4;
        put(RB, -9.8, -2.3, Role.KICKER);
        d.move[RB] = Moves.hold();
        for (int k = 0; k < 9; k++) {
            put(11 + k, 0.95, -5.4 + 1.35 * k, Role.RUSHER);
        }
        wide(20, Math.min(6, 106 - los), -6, Role.LINEBACKER);
        wide(21, Math.min(p.good() ? 6 : 200, 106 - los), p.good() ? 6 : 0, p.good() ? Role.LINEBACKER : Role.RETURNER);
    }

    private void fieldGoal() {
        goalLine();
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
        d.at(snap + 0.7, () -> d.move[RB] = Moves.arrive(tee - 0.6, hash - 0.75, snap + kick, 7, Body.KICKING));
        double fly = clamp((111 - tee) / 24, 0.9, 3);
        double miss = (w.wideLeft ? -1 : w.wideRight ? 1 : rng.nextBoolean() ? 1 : -1) * (4.6 + rng.nextDouble() * 2.5);
        boolean short_ = w.kickShort && !p.good();
        boolean back = !p.good() && !block && (score && !oursLast || w.returned);
        double toR = p.good() ? (rng.nextDouble() - 0.5) * 3 : short_ ? rng.nextDouble() * 3 : back ? 1 : miss;
        double toU = short_ ? 107 : 111.2;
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
            if (back) {
                d.leg(Ball.FLY, 21, 0, 0, 0, arc(fly), "");
                d.move[21] = Moves.arrive(107, toR, d.t + fly, 7, Body.CATCHING);
                d.at(d.t + fly, () -> {
                    d.mark(What.NO_GOOD, RB, 107, toR);
                    d.mark(What.CATCH, 21, d.u[21], d.r[21]);
                    touched = Math.max(touched, 1);
                    give(21, nextName());
                    carry(21, x1, rng.nextDouble() * 24 - 12, w.out, null, false, RUN);
                });
                return;
            }
            d.leg(Ball.FLY, -1, toU, toR, short_ ? 0.15 : 4.4, arc(fly) - (short_ ? 0 : 0.6), "");
            d.at(d.t + fly, () -> {
                d.mark(p.good() ? What.GOOD : What.NO_GOOD, RB, toU, toR);
                d.leg(Ball.LOOSE, -1, Math.min(112.8, toU + 1.5), toR, 0.15, 0.8, "");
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
