package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.show.Drill.Move;

/** What men on a football field do: each a small rule asked every step where to go and where to look. */
final class Moves {

    private Moves() {
    }

    /** In his stance until the snap. */
    static final Move SET = (d, i, t) -> {
        d.stop(i);
        d.body[i] = Body.SET;
    };

    /** Stands where he is and looks at the ball's place. */
    static Move hold() {
        return (d, i, t) -> d.stop(i);
    }

    /** The play is over: out of the sprint, a few steps toward the ball, and stand. */
    static Move rest(double ballU, double ballR, double ring) {
        return (d, i, t) -> {
            double far = Math.hypot(ballU - d.u[i], ballR - d.r[i]);
            if (far > ring) {
                d.run(i, ballU, ballR, 1.7);
            } else {
                d.stop(i);
            }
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
            if (v > 1.2) {
                d.look(i, way.u(t + 0.2), way.r(t + 0.2));
            }
            d.pushOff(i, 45);
            d.give(i, 0.12);
            if (last != null && t >= from) {
                d.body[i] = last;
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
                // His man got away from him, or lies there: he looks after him.
                d.stop(i);
                d.look(i, ku, kr);
                return;
            }
            nu /= far;
            nr /= far;
            double close = Drill.CHEST;
            double gu = d.u[other] + nu * Math.min(close, far * 0.7);
            double gr = d.r[other] + nr * Math.min(close, far * 0.7);
            d.run(i, gu, gr, speed);
            double apart = d.apart(i, other);
            if (apart < 2.3) {
                d.lean(i, -nu * drive, -nr * drive);
                if (far > 12 && d.carrier != keep) {
                    // The kick is still in the air: both run back under it.
                    d.stop(i);
                    d.lean(i, nu * 6, nr * 6);
                }
                d.look(i, d.u[other], d.r[other]);
                d.body[i] = Body.BLOCKING;
                d.blocks(i, other);
            }
        };
    }

    /** The big man nobody comes at: he stays a step behind his line, looks who needs him, and touches nobody. */
    static Move help(double back, double r, int watch) {
        return (d, i, t) -> {
            d.run(i, back, r, 3);
            d.look(i, d.u[watch], d.r[watch]);
            d.give(i, 1);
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
            double gu = d.u[man] - d.vu[man] * lag + c;
            double gr = d.r[man] - d.vr[man] * lag + (Math.abs(c) < 1.3 ? inside * 1.3 : inside * 0.6);
            d.run(i, Math.min(gu, 109), gr, 8.6);
            if (d.vu[i] > 0.5 && d.u[i] > d.u[man] + 2.5) {
                // Backing up: his eyes stay on his man.
                d.look(i, d.u[man], d.r[man]);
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
            d.run(i, gu, lane, 6.2);
            d.look(i, far - 5, lane * 0.5);
        };
    }

    /** Drops back to his zone and waits there, watching the thrower. */
    static Move zone(double u, double r, int watch) {
        return (d, i, t) -> {
            d.run(i, u, r, 4.8);
            d.look(i, d.u[watch], d.r[watch]);
        };
    }

    /**
     * Runs after whoever has the ball, but is not the man who brings him down: comes near, never quite there. One of them
     * may come nearer, dive past him once, and miss.
     */
    static Move chase(double near, double speed, double wait, boolean[] mayDive) {
        double[] began = {-1};
        boolean[] gone = new boolean[1];
        return (d, i, t) -> {
            if (began[0] < 0) {
                began[0] = t;
            }
            int c = d.carrier;
            if (c < 0 || t - began[0] < wait) {
                d.stop(i);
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
            double ahead = Math.min(0.9, far / 14);
            double gu = d.u[c] + d.vu[c] * ahead;
            double gr = d.r[c] + d.vr[c] * ahead;
            boolean tries = mayDive != null && mayDive[0];
            if (far < (tries ? 2.1 : near) + 0.4) {
                double nu = (d.u[i] - d.u[c]) / Math.max(0.1, far);
                double nr = (d.r[i] - d.r[c]) / Math.max(0.1, far);
                boolean past = nu * d.vu[c] + nr * d.vr[c] > 0;
                if (tries && far < 2.4 && past && d.speed(c) > 5 && d.shy[i]) {
                    mayDive[0] = false;
                    d.downUntil[i] = t + 1.3;
                    return;
                }
                d.stop(i);
                d.lean(i, d.vu[c] * 0.8 + nu * (near + 0.4 - far) * 3, d.vr[c] * 0.8 + nr * (near + 0.4 - far) * 3);
                d.look(i, d.u[c], d.r[c]);
                return;
            }
            // Each on his own line, not in a row behind him.
            double lane = ((i * 37) % 11 - 5) * 1.5 * Math.min(1, (far - near) / 4);
            double c1 = Math.max(0.5, d.speed(c));
            d.run(i, gu - d.vr[c] / c1 * lane, gr + d.vu[c] / c1 * lane, held ? speed * 0.4 : speed);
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
            }
            d.look(i, d.u[at], d.r[at]);
            d.pushOff(i, 30);
            d.give(i, 0.12);
            if (left < 0.25 && d.apart(i, at) < 1.8 && t < when + down) {
                d.body[i] = left > 0 ? Body.BLOCKING : Body.DOWN;
            }
        };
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
            }
            d.look(i, d.u[at], d.r[at]);
            d.pushOff(i, 30);
            d.give(i, 0.12);
            if (left < 0.3 && left > -0.5) {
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
                d.body[i] = Body.JOY;
            }
        };
    }

    static Move joy(double u, double r) {
        return (d, i, t) -> {
            d.stop(i);
            d.look(i, u, r);
            d.body[i] = Body.JOY;
        };
    }

    /**
     * An official between his duties: so far behind ({@code off} less than nothing) or beyond the ball and so far to one side of
     * it, never in anybody's way. When the play is dead he comes nearer.
     */
    static Move watch(double off, double aside, double[] dead) {
        return (d, i, t) -> {
            double bu = d.ballU();
            double br = d.ballR();
            boolean over = !Double.isNaN(dead[0]) && t > dead[0];
            double gu = Math.max(-11, Math.min(110.5, bu + (over ? Math.signum(off) * 4.6 : off)));
            double gr = Math.max(-25, Math.min(25, br * (over ? 0.8 : 0.5) + aside));
            double far = Math.hypot(gu - d.u[i], gr - d.r[i]);
            if (far > (d.speed(i) > 1 ? 0.6 : 2.2)) {
                d.run(i, gu, gr, Math.min(7.4, 1.5 + far * 0.6));
            } else {
                d.stop(i);
            }
            if (d.speed(i) < 1.5 || far < 6) {
                d.look(i, bu, br);
            }
            d.give(i, 6);
        };
    }
}
