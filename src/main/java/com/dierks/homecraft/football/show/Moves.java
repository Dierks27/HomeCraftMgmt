package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.show.Drill.Move;

/** What men on a football field do: each a small rule asked every step where to go and where to look. */
final class Moves {

    private Moves() {
    }

    /** How fast a man goes back with his face to the play: a corner at his quickest, a passer, and the big men. */
    private static final double BACKPEDAL = 4.3;
    private static final double DROP = 4.2;
    private static final double SET_BACK = 2.4;

    /** In his stance until the snap. */
    static final Move SET = (d, i, t) -> {
        d.stop(i);
        d.body[i] = Body.SET;
    };

    /** Stands where he is and looks at the ball's place. */
    static Move hold() {
        return (d, i, t) -> d.stop(i);
    }

    /**
     * The play is over: out of the sprint, each in his own time, then he turns and walks to his own side of the next spot, where
     * his team comes together; who has it far jogs. Some look on for a while first.
     *
     * @param nextU where the ball goes next
     */
    static Move rest(double ballU, double ballR, double nextU, double spread) {
        double[] began = {-1};
        return (d, i, t) -> {
            if (began[0] < 0) {
                began[0] = t;
            }
            d.stop(i);
            d.pushOff(i, 7);
            double after = t - began[0];
            double looks = 0.35 + (i * 7 % 11) * 0.12;
            double before = (d.r[i] - ballR) * d.ours;
            if (i < Drill.MEN && d.carrier >= 0 && t < d.downUntil[d.carrier] && Math.abs(d.u[i] - ballU) < 2.4 && before > 0.5 && before < 8) {
                // Between us and him who lies there: out of the picture.
                d.run(i, d.u[i] + (d.u[i] >= ballU ? 4 : -4), d.r[i], 3);
                d.around(i);
                return;
            }
            if (after > looks) {
                double gu = Math.max(-9, Math.min(109, nextU + (i < Drill.MEN / 2 ? -6 : 5) + ((i * 5 % 11) - 5) * 0.28 * spread));
                double gr = Math.max(-24, Math.min(24, ballR * 0.7 + ((i * 7 % 11) - 5) * 0.5 * spread));
                double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
                if (far > 1.5) {
                    d.run(i, gu, gr, far > 16 ? 4.6 + (i % 3) * 0.5 : 1.7 + (i * 3 % 7) * 0.2);
                    d.around(i);
                    return;
                }
            }
            if (d.speed(i) < 1) {
                d.look(i, ballU, ballR);
            } else {
                d.glance(i, ballU, ballR);
            }
        };
    }

    /** Stands and looks after the ball. */
    static Move watchIt(double ballU, double ballR) {
        return (d, i, t) -> {
            d.stop(i);
            d.look(i, ballU, ballR);
            d.pushOff(i, 7);
        };
    }

    static Move go(double u, double r, double speed) {
        return (d, i, t) -> d.run(i, u, r, speed);
    }

    /** First this, from then on that: his whole plan in one piece, gone in one piece when he gets something else to do. */
    static Move then(Move first, double when, Move second) {
        return (d, i, t) -> (t < when ? first : second).steer(d, i, t);
    }

    /** Along a timed way, but with elbows: he can be bumped off it and finds back. */
    static Move follow(Path way, Body last, double from) {
        return (d, i, t) -> {
            double du = way.u(t + Drill.DT) - d.u[i];
            double dr = way.r(t + Drill.DT) - d.r[i];
            double v = Math.hypot(du, dr) / Drill.DT;
            double most = v > 9.8 ? 9.8 / v : 1;
            d.stop(i);
            d.lean(i, du / Drill.DT * most, dr / Drill.DT * most);
            d.pushOff(i, 45);
            d.give(i, 0.12);
            if (last != null && t >= from) {
                d.body[i] = last;
            }
        };
    }

    /** The same, and from {@code from} on he looks back for the ball, or for him who throws it. */
    static Move looksBack(Move way, double from, int at) {
        return (d, i, t) -> {
            way.steer(d, i, t);
            if (t >= from) {
                if (d.speed(i) < 1.2) {
                    d.look(i, d.u[at], d.r[at]);
                } else {
                    d.glance(i, d.u[at], d.r[at]);
                }
            }
        };
    }

    /**
     * Gets under a kick and waits for it there: runs to the place as he runs anywhere, then small steps with his face up the
     * field to those who come.
     */
    static Move under(double u, double r, double when, double upField) {
        return (d, i, t) -> {
            double far = Math.hypot(u - d.u[i], r - d.r[i]);
            double left = when - t;
            d.stop(i);
            if (far > 0.05 && left > 0.04) {
                double v = Math.min(8.4, far / Math.max(0.05, far > 1.6 ? left - 1 : left));
                v = Math.max(v, Math.min(far * 2.5, 2.2));
                d.lean(i, (u - d.u[i]) / far * v, (r - d.r[i]) / far * v);
            }
            if (far < 1.6) {
                d.look(i, d.u[i] + upField * 9, d.r[i]);
                d.facing(i, 2.6);
            }
            d.pushOff(i, 18);
            d.give(i, 0.3);
            if (left < 0.5) {
                d.body[i] = Body.CATCHING;
            }
        };
    }

    /**
     * The passer goes back from the line, his chest half open to his throwing side and his eyes down the field.
     */
    static Move drop(double u, double r, double speed) {
        return (d, i, t) -> {
            d.run(i, u, r, Math.min(DROP, speed));
            d.look(i, d.u[i] + 9, d.r[i] + 3);
            d.glance(i, d.u[i] + 9, d.r[i]);
            d.facing(i, DROP);
            if (d.speed(i) < 1) {
                d.body[i] = Body.SET; // on his toes, the ball before his chest, until he throws
            }
        };
    }

    /** Runs up to a ball that lies there, plants his foot beside it, and only then swings: he stands when he kicks. */
    static Move kick(double u, double r, double when, double most) {
        return (d, i, t) -> {
            double far = Math.hypot(u - d.u[i], r - d.r[i]);
            double left = when - 0.16 - t;
            double brakes = Math.sqrt(2 * 24 * far);
            d.stop(i);
            if (far > 0.05) {
                double v = Math.min(Math.min(most, brakes), left > 0.04 ? far / left : 3);
                d.lean(i, (u - d.u[i]) / far * v, (r - d.r[i]) / far * v);
            }
            d.look(i, d.u[i] + 9, d.r[i]);
            d.pushOff(i, 30);
            d.give(i, 0.3);
            if (t > when - 0.25) {
                d.body[i] = Body.KICKING;
            }
        };
    }

    /** Be there at that time, neither early nor late, looking at the ball's place. */
    static Move arrive(double u, double r, double when, double most, Body last) {
        return (d, i, t) -> {
            double far = Math.hypot(u - d.u[i], r - d.r[i]);
            double left = when - t;
            d.run(i, u, r, 3);
            if (left > 0.04 && far > 0.05) {
                double v = Math.min(most, far / left);
                if (last == Body.GIVING) {
                    v = Math.min(v, Math.sqrt(2 * 13 * far)); // he comes to a stand there
                }
                d.stop(i);
                d.lean(i, (u - d.u[i]) / far * v, (r - d.r[i]) / far * v);
            }
            d.pushOff(i, 18);
            d.give(i, 0.3);
            if (last != null && t > when - 0.3) {
                d.body[i] = last;
            }
        };
    }

    /**
     * Between his man and whoever is to be kept whole, chest to chest; what the two do together says {@link Drill}.
     * {@code drive}: how hard he shoves his man away (blocking for a run) instead of giving ground (for a pass).
     */
    static Move block(int other, int keep, double aheadU, double drive, double speed) {
        return (d, i, t) -> {
            double ku = d.u[keep] + aheadU;
            double kr = d.r[keep];
            double nu = ku - d.u[other];
            double nr = kr - d.r[other];
            double far = Math.max(0.01, Math.hypot(nu, nr));
            if (far > 9 + i % 4 && d.carrier == keep && Math.abs(d.vu[keep]) > 3) {
                // The runner is long gone: nothing left to block here.
                trot(d, i, ku, kr);
                return;
            }
            if (!d.shy[other] || d.hunts[other] || t < d.downUntil[other]) {
                // His man got away from him, or lies there: he looks after him, or goes after the play when that is somewhere else.
                if (d.carrier == keep && d.apart(i, keep) > 6 && Math.abs(d.vu[keep]) > 3) {
                    trot(d, i, ku, kr);
                    return;
                }
                d.stop(i);
                d.look(i, ku, kr);
                return;
            }
            nu /= far;
            nr /= far;
            if (drive < 1 && d.big[i] && t < d.snap + 0.9 && d.u[other] - d.u[i] > 2.5) {
                // To keep somebody whole he doesn't run at them: up, a short step or two back, and there they are.
                d.run(i, d.u[i] - 2, d.r[i] + (d.r[other] - d.r[i]) * 0.5, speed > 5 ? 2.3 : speed > 4 ? 1.2 : 0.4);
                d.look(i, d.u[other], d.r[other]);
                d.facing(i, SET_BACK);
                d.body[i] = d.speed(i) < 0.5 ? Body.BLOCKING : null;
                return;
            }
            double close = Drill.CHEST;
            if (far > 20 && d.carrier == keep && d.apart(i, other) > 2.8) {
                // The runner is still far off, after a kick: he turns and runs back before him, and only then sets up.
                d.run(i, d.u[i] + nu * 6, d.r[i] + nr * 6 + (d.r[other] - d.r[i]) * 0.5, 7);
                d.glance(i, d.u[other], d.r[other]);
                return;
            }
            double gu = d.u[other] + nu * Math.min(close, far * 0.7);
            double gr = d.r[other] + nr * Math.min(close, far * 0.7);
            d.run(i, gu, gr, speed);
            double apart = d.apart(i, other);
            if (apart < 2.3) {
                d.lean(i, -nu * drive, -nr * drive);
                d.look(i, d.u[other], d.r[other]);
                d.facing(i, Drill.PUSH);
                d.body[i] = Body.BLOCKING;
                d.blocks(i, other);
            }
        };
    }

    /** The big man nobody comes at: he stays a step behind his line, looks who needs him, and touches nobody. */
    static Move help(double back, double r, int watch) {
        return (d, i, t) -> {
            d.run(i, back, r, SET_BACK);
            d.look(i, d.u[watch], d.r[watch]);
            d.facing(i, SET_BACK);
            d.give(i, 1);
        };
    }

    /** The second man on somebody of the rush: on the inner side of him who has him already, between him and whom they keep whole. */
    static Move second(int other, int keep) {
        return (d, i, t) -> {
            double nu = d.u[keep] - d.u[other];
            double nr = d.r[keep] - d.r[other];
            double far = Math.max(0.1, Math.hypot(nu, nr));
            double off = Math.min(2.2, far * 0.5);
            double inside = d.r[keep] > d.r[other] ? 1 : -1;
            if (!d.big[i] && t < d.snap + 0.4) {
                d.stop(i); // first he looks who comes
                d.look(i, d.u[other], d.r[other]);
                return;
            }
            double gu = d.u[other] + nu / far * off;
            double gr = d.r[other] + nr / far * off + inside * 0.9;
            d.run(i, gu, gr, d.big[i] ? SET_BACK : 3.4);
            d.look(i, d.u[other], d.r[other]);
            d.facing(i, SET_BACK);
            d.give(i, 1);
            if (d.apart(i, other) < 2.7) {
                d.body[i] = Body.BLOCKING;
            }
        };
    }

    /** His route is over and nobody has thrown yet: he goes on, deep or across to where it is open, never standing. */
    static Move open(Path way, double middle) {
        double end = way.end();
        double du = way.u(end) - way.u(end - 0.3);
        double dr = way.r(end) - way.r(end - 0.3);
        double far = Math.max(0.05, Math.hypot(du, dr));
        double[] to = {du / far, dr / far};
        return (d, i, t) -> {
            if (d.r[i] > 23.5 && to[1] > -0.5 || d.r[i] < -23.5 && to[1] < 0.5) {
                to[1] = d.r[i] > 0 ? -1 : 1; // back in from the side line
                to[0] = 0.35;
            }
            if (d.u[i] > 106 && to[0] > 0) {
                to[0] = 0; // along the end line
                to[1] = d.r[i] > middle ? -1 : 1;
            }
            d.run(i, d.u[i] + to[0] * 6, d.r[i] + to[1] * 6, 4.8);
        };
    }

    /** The ball is in the air, and not for him: he turns and runs there, and stops a few yards from it. */
    static Move toward(double u, double r, double near) {
        return (d, i, t) -> {
            double far = Math.hypot(u - d.u[i], r - d.r[i]);
            if (far > near) {
                d.run(i, u, r, Math.min(6.2, 2.4 + (far - near) * 0.8));
                d.around(i);
            } else {
                d.stop(i);
            }
            d.pushOff(i, 11);
            if (d.speed(i) < 1.5) {
                d.look(i, u, r);
            }
        };
    }

    /** After the play at half speed, each at his own. */
    private static void trot(Drill d, int i, double u, double r) {
        d.run(i, u, Math.max(-24, Math.min(24, r + (i * 7 % 11 - 5) * 3.2)), 2.2 + (i * 5 % 7) * 0.45);
    }

    /** After whoever has the ball, through the man in front: slow while he is blocked, quick when he is free. */
    static Move rush(int at, double free, double held, double stop, double arc) {
        return (d, i, t) -> {
            double du = d.u[at] - d.u[i];
            double dr = d.r[at] + (Math.abs(d.u[at] - d.u[i]) > 3 ? arc : 0) - d.r[i];
            double far = Math.max(0.01, Math.hypot(du, dr));
            du /= far;
            dr /= far;
            int b = d.blockedBy[i];
            if (b >= 0 && d.shy[i] && d.apart(i, b) < 2.2 && ((d.u[b] - d.u[i]) * du + (d.r[b] - d.r[i]) * dr) > 0.2) {
                // Hand fighting: a slow push, and a try to one side, then the other.
                double side = Math.sin(t * 2.2 + i * 1.7) * 0.8;
                d.stop(i);
                d.lean(i, du * held - dr * side, dr * held + du * side);
                d.look(i, d.u[b], d.r[b]);
                d.facing(i, Drill.PUSH);
                d.body[i] = Body.BLOCKING;
                return;
            }
            double real = d.apart(i, at);
            if (real > 9 + i % 4 && Math.abs(d.vu[at]) > 3) {
                trot(d, i, d.u[at], d.r[at]);
            } else if (real < stop) {
                d.stop(i);
                d.lean(i, -du * (stop - real) * 2, -dr * (stop - real) * 2);
                d.look(i, d.u[at], d.r[at]);
            } else {
                d.run(i, d.u[at], d.r[at] + (real > 4 ? arc : 0), free);
            }
        };
    }

    /**
     * Stays with his receiver: first off him, then closer, a step late in his cuts.
     *
     * @param deeper how far beyond him at the snap
     * @param close  how far beyond him in the end (less than nothing: beaten, trailing him)
     */
    static Move cover(int man, double deeper, double close, double inside, double quick) {
        return (d, i, t) -> {
            double c = Math.max(close, deeper - quick * t);
            double lag = 0.18;
            if (d.vu[man] > 3 && d.apart(i, man) < 3 && d.u[i] > d.u[man] - 0.4 && c < 1.5) {
                // Level with him: shoulder to shoulder down the field, never in his way.
                double side = d.r[i] >= d.r[man] ? 1 : -1;
                d.run(i, d.u[i] + 5, d.r[man] + d.vr[man] * 0.5 + side * 1.7, Math.max(3, d.vu[man] * 0.92 + close * 0.3));
                d.glance(i, d.u[man], d.r[man]);
                return;
            }
            double gu = d.u[man] - d.vu[man] * lag + c;
            double gr = d.r[man] - d.vr[man] * lag + (Math.abs(c) < 1.3 ? inside * 1.3 : inside * 0.6);
            d.run(i, Math.min(gu, 109), gr, 8.6);
            if (t < d.snap + 1.3 && d.u[i] > d.u[man] + 2.4 + Math.max(0, d.vu[man] - d.vu[i]) * 0.45 && gu > d.u[i] - 0.5) {
                // His first yards go backwards, his face to his man; when that one is near him he turns and runs with him.
                d.look(i, d.u[man], d.r[man]);
                d.facing(i, BACKPEDAL);
            } else if (d.speed(i) < 1.5) {
                d.look(i, d.u[man], d.r[man]);
            } else {
                d.glance(i, d.u[man], d.r[man]);
            }
        };
    }

    /** Keeps everything in front of him: as deep as the deepest man on his side. */
    static Move deep(double lane, int... men) {
        return (d, i, t) -> {
            double u = d.u[i];
            double far = -20;
            for (int m : men) {
                far = Math.max(far, d.u[m]);
            }
            double gu = Math.min(107, Math.max(u, far + 5));
            boolean first = t < d.snap + 1.3;
            d.run(i, first ? Math.max(gu, u + 2) : gu, lane, first ? 4 : 7.8);
            d.look(i, far - 5, lane * 0.5);
            if (first || Math.hypot(gu - u, lane - d.r[i]) < 1.5) {
                // Backwards at first, everything before him; whoever gets deep makes him turn and run.
                d.facing(i, first ? 4 : 2.4);
            }
        };
    }

    /** Drops back to his zone and waits there, watching the thrower. */
    static Move zone(double u, double r, int watch) {
        return (d, i, t) -> {
            double far = Math.hypot(u - d.u[i], r - d.r[i]);
            boolean first = t < d.snap + 0.9;
            d.run(i, u, r, first ? 3.4 : 6);
            d.look(i, d.u[watch], d.r[watch]);
            if (first || far < 1.5) {
                // A few steps back, his eyes on the passer; then he turns and runs there.
                d.facing(i, 3.4);
            }
        };
    }

    /**
     * Runs after whoever has the ball, but is not the man who brings him down: comes near, never quite there. One of them
     * may come nearer, dive past him once, and miss.
     */
    static Move chase(double near, double speed, double wait, boolean[] mayDive) {
        double[] began = {-1};
        boolean[] gone = new boolean[1];
        double[] beside = new double[1];
        return (d, i, t) -> {
            if (began[0] < 0) {
                began[0] = t;
            }
            int c = d.carrier;
            if (c < 0 || t - began[0] < wait) {
                d.stop(i);
                if (t < d.snap + 1.2 && !d.big[i]) {
                    d.body[i] = Body.SET; // still reading the play, on his toes
                }
                return;
            }
            int b = d.blockedBy[i];
            boolean held = b >= 0 && d.apart(i, b) < 2.1;
            double far = d.apart(i, c);
            // Somebody he will never catch: he slows down, each a little sooner or later, and the runner is alone with a few.
            gone[0] |= mayDive != null && d.shy[i] && t - began[0] > 1.5 + (i * 5) % 7 * 0.3 && d.speed(c) > 6 && far > 2
                    && (d.u[i] - d.u[c]) * d.vu[c] < 0;
            if (gone[0]) {
                trot(d, i, d.u[c], d.r[c]);
                return;
            }
            // Not after him, but to where he will be when they meet.
            double ahead = Math.min(1.7, far / 9);
            double gu = Math.max(-9, Math.min(109, d.u[c] + d.vu[c] * ahead));
            double gr = Math.max(-25.5, Math.min(25.5, d.r[c] + d.vr[c] * ahead));
            // From far off he runs down the field in his own lane; only near him they all come together.
            gr = d.r[i] + (gr - d.r[i]) * Math.max(0.12, Math.min(1, 1.25 - far / 26));
            boolean tries = mayDive != null && mayDive[0];
            // Nobody just runs along: beside or before him for a while, he throws himself at him, near enough or not.
            boolean along = d.shy[i] && !held && far < 4.1 && d.speed(c) > 3 && (d.u[i] - d.u[c]) * d.vu[c] + (d.r[i] - d.r[c]) * d.vr[c] > -0.6 * d.speed(c);
            beside[0] = along ? beside[0] + Drill.DT : 0;
            if (beside[0] > 0.7 && far < 3.4 && d.way(c) != null && d.way(c).end() > t + 0.7) {
                beside[0] = 0;
                d.dive(i, t + 1.3);
                return;
            }
            if (far < (tries ? 2.1 : near) + 0.4) {
                double nu = (d.u[i] - d.u[c]) / Math.max(0.1, far);
                double nr = (d.r[i] - d.r[c]) / Math.max(0.1, far);
                boolean past = nu * d.vu[c] + nr * d.vr[c] > 0;
                if (tries && far < 2.4 && past && d.speed(c) > 5 && d.shy[i]) {
                    mayDive[0] = false;
                    d.dive(i, t + 1.3);
                    return;
                }
                d.stop(i);
                d.lean(i, d.vu[c] * 0.8 + nu * (near + 0.4 - far) * 3, d.vr[c] * 0.8 + nr * (near + 0.4 - far) * 3);
                d.look(i, d.u[c], d.r[c]);
                d.reaches(i);
                return;
            }
            // Each on his own line, not in a row behind him.
            double lane = ((i * 37) % 11 - 5) * 1.5 * Math.min(1, (far - near) / 4);
            double c1 = Math.max(0.5, d.speed(c));
            d.run(i, gu - d.vr[c] / c1 * lane, gr + d.vu[c] / c1 * lane, held ? speed * 0.4 : speed);
            d.glance(i, d.u[c], d.r[c]);
        };
    }

    /** Runs along with the man who has the ball, on one side of him, before him when he can: to block, and to be glad with him. */
    static Move escort(double ahead, double side) {
        return (d, i, t) -> {
            int c = d.carrier;
            double v = c < 0 ? 0 : d.speed(c);
            if (v < 1) {
                d.stop(i);
                return;
            }
            double nu = d.vu[c] / v;
            double nr = d.vr[c] / v;
            d.run(i, d.u[c] + d.vu[c] * 0.4 + nu * ahead - nr * side, d.r[c] + d.vr[c] * 0.4 + nr * ahead + nu * side, 9);
        };
    }

    /**
     * One of the two who bring him down: at his side in the very moment, on the side {@code angle} says (seen from the spot
     * where he goes down).
     */
    static Move tackle(int at, double u, double r, double when, double down, double angle) {
        boolean[] lies = new boolean[1];
        double gu = u + Math.cos(angle) * (Drill.GRIP + 0.02);
        double gr = r + Math.sin(angle) * (Drill.GRIP + 0.02);
        return (d, i, t) -> {
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            double left = when - 0.05 - t;
            // Not into the runner's back on the way there, but beside him.
            double v = left > 0.05 ? Math.min(12.5, Math.max(far / left, 1)) : 6;
            d.run(i, gu, gr, v);
            if (left > 0.05 && far > 0.3) {
                d.stop(i);
                d.lean(i, (gu - d.u[i]) / far * v, (gr - d.r[i]) / far * v);
                keepsOff(d, i, at, left);
            }
            d.look(i, d.u[at], d.r[at]);
            d.reaches(i);
            d.pushOff(i, 30);
            d.give(i, 0.12);
            if (left < 0.25 && d.apart(i, at) < 1.8 && !lies[0]) {
                d.body[i] = Body.WRAPPING;
                if (left <= 0) {
                    lies[0] = true;
                    d.down(i, when + down);
                }
            }
            if (lies[0]) {
                d.stop(i);
            }
        };
    }

    /**
     * Whoever will have him in a moment doesn't run beside him until then: he comes at him from outside, and is within reach
     * only in the last half second.
     */
    private static void keepsOff(Drill d, int i, int at, double left) {
        double du = d.u[i] - d.u[at];
        double dr = d.r[i] - d.r[at];
        double apart = Math.max(0.1, Math.hypot(du, dr));
        boolean behind = du * d.vu[at] + dr * d.vr[at] < -0.4 * d.speed(at);
        double most = left < 0.4 ? 0 : Math.min(behind ? 2.3 : 4.4, 1.75 + (left - 0.4) * 4.6);
        if (apart < most) {
            double out = Math.min(4.5, (most - apart) * 5);
            d.stop(i);
            d.lean(i, d.vu[at] + du / apart * out, d.vr[at] + dr / apart * out);
        }
    }

    /**
     * Shoves him over the side line at the place ({@code u}, {@code r}) where he crosses it, from the inside, and stops before it
     * himself.
     */
    static Move shove(int at, double u, double r, double when) {
        double gr = r - Math.signum(r) * (Drill.GRIP + 0.1);
        return (d, i, t) -> {
            double gu = u - 0.3 * Math.signum(d.vu[at]);
            double left = when - t;
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            d.stop(i);
            if (left > 0.04 && far > 0.05) {
                double v = Math.min(12.5, far / left);
                d.lean(i, (gu - d.u[i]) / far * v, (gr - d.r[i]) / far * v);
                keepsOff(d, i, at, left);
            }
            if (left < 0.55 && left > -0.45) {
                // Beside him now, on the inside, going the way he goes, and nearer and nearer.
                double off = Drill.GRIP + 0.08 + Math.max(0, left - 0.2) * 2;
                double to = Math.max(-26.4, Math.min(26.4, d.r[at] + d.vr[at] * 0.05 - Math.signum(r) * off)); // no farther than the line himself
                d.stop(i);
                d.lean(i, d.vu[at] + (d.u[at] - d.u[i]) * 6, d.vr[at] * (Math.abs(to) > 26.3 ? 0 : 1) + (to - d.r[i]) * 6);
                far = 0;
            }
            d.look(i, d.u[at], d.r[at]);
            d.reaches(i);
            d.pushOff(i, far > 0 ? 30 : 45);
            d.give(i, 0.12);
            if (t > when - 0.3 && t < when + 0.5) {
                d.body[i] = Body.BLOCKING;
            }
        };
    }

    /** Runs over to jump around the man of the hour. */
    static Move party(int hero, double angle, double ring, double speed) {
        return (d, i, t) -> {
            double gu = d.u[hero] + Math.cos(angle) * ring;
            double gr = d.r[hero] + Math.sin(angle) * ring;
            d.run(i, Math.min(gu, 110.5), gr, speed);
            if (Math.hypot(gu - d.u[i], gr - d.r[i]) < 0.9) {
                d.look(i, d.u[hero], d.r[hero]);
                d.stop(i);
                d.body[i] = d.speed(i) < 0.5 ? Body.JOY : null; // he is there first, and then he jumps
            }
        };
    }

    /** To his place in the ring round the man of the hour, so far along the field and across it from him; the first ones jump there. */
    static Move glad(int hero, double du, double dr, double speed, boolean jumps) {
        return (d, i, t) -> {
            double gu = Math.max(-10.5, Math.min(110.5, d.u[hero] + du));
            double gr = Math.max(-26, Math.min(26, d.r[hero] + dr));
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            if (far < 0.9) {
                d.stop(i);
                d.look(i, d.u[hero], d.r[hero]);
                d.body[i] = jumps && d.speed(i) < 0.5 ? Body.JOY : null; // he is there first, and then he jumps
                return;
            }
            d.run(i, gu, gr, speed);
            d.around(i);
            d.glance(i, d.u[hero], d.r[hero]);
        };
    }

    /** He was beaten: he slows down, turns away from the man who scored, and walks off to a place in front of the goal. */
    static Move walksOff(int hero, double u, double r) {
        return (d, i, t) -> {
            double du = d.u[i] - d.u[hero];
            double dr = d.r[i] - d.r[hero];
            double far = Math.max(0.1, Math.hypot(du, dr));
            double gu = u - d.u[i];
            double gr = r - d.r[i];
            double left = Math.max(0.1, Math.hypot(gu, gr));
            // First of all away from him, the more the nearer he is; then in a bend round him.
            double away = Math.max(0, Math.min(1.6, (9.5 - far) / 4));
            double toU = gu / left + du / far * away;
            double toR = gr / left + dr / far * away;
            d.pushOff(i, 9);
            if (left < 1.5 && away == 0) {
                d.stop(i);
                d.look(i, u, r + 9);
                return;
            }
            d.run(i, d.u[i] + toU * 5, d.r[i] + toR * 5, far < 6 ? 4.4 : far < 10 ? 3.4 : 2 + (i % 3) * 0.25);
            d.around(i);
        };
    }

    static Move joy(double u, double r) {
        return (d, i, t) -> {
            d.stop(i);
            d.look(i, u, r);
            d.body[i] = d.speed(i) < 0.5 ? Body.JOY : null;
        };
    }

    /**
     * An official between his duties: so far behind ({@code off} less than nothing) or beyond the ball and so far to one side of
     * it, never in anybody's way. When the play is dead he comes nearer. When there is something to tell with his arms he runs up
     * and then stands: nobody signals on the run.
     */
    static Move watch(double off, double aside, double[] dead) {
        return (d, i, t) -> {
            double bu = d.ballU();
            double br = d.ballR();
            boolean over = !Double.isNaN(dead[0]) && t > dead[0];
            double gu = Math.max(-11, Math.min(110.5, bu + (over ? Math.signum(off) * 4.6 : off)));
            double gr = Math.max(-25, Math.min(25, br * (over ? 0.8 : 0.5) + aside));
            int c = d.carrier;
            if (c >= 0 && Math.abs(d.vu[c]) > 5) {
                double way = Math.signum(d.vu[c]);
                double ahead = (d.u[i] - d.u[c]) * way;
                double side = d.r[i] >= d.r[c] ? 1 : -1;
                double beside = d.r[c] + side * 9.5;
                beside = Math.abs(beside) > 25.5 ? d.r[c] - side * 9.5 : beside;
                if (ahead > -1 && ahead < 14 && Math.abs(d.r[i] - d.r[c]) < 8) {
                    // The runner comes his way: out of it, to the side.
                    d.run(i, d.u[i] + d.vu[c] * 0.6, beside, 7.4);
                    d.glance(i, bu, br);
                    d.give(i, 6);
                    return;
                }
                if (ahead <= 0 && ahead > -20) {
                    // He is past him: after him, a good way behind.
                    gu = d.u[c] - way * 10;
                    gr = beside;
                }
            }
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            if (c >= 0 && !Double.isNaN(d.told) && t >= d.told && Math.abs(d.u[i] - d.u[c]) < 3.4 && (d.r[i] - d.r[c]) * d.ours > -5 && (d.r[i] - d.r[c]) * d.ours < 13) {
                // Not between us and the man of the hour: a few steps to one side, and only then his arms go up.
                double side = d.u[i] >= d.u[c] && d.u[c] < 105 || d.u[c] < -5 ? 1 : -1;
                d.run(i, d.u[c] + side * 6, d.r[i], 6);
            } else if (d.tells(i)) {
                d.stop(i);
                d.pushOff(i, 18);
            } else if (far > (d.speed(i) > 1 ? 0.6 : 2.2)) {
                d.run(i, gu, gr, Math.min(7.4, 1.5 + far * 0.6));
            } else {
                d.stop(i);
            }
            if (d.speed(i) < 1.5) {
                d.look(i, bu, br);
            } else {
                d.glance(i, bu, br);
            }
            d.give(i, 6);
        };
    }
}
