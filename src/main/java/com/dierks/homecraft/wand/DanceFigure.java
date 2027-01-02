package com.dierks.homecraft.wand;

/**
 * One bar of a dance: what an animal does for two seconds, as numbers about the spot it stands on. Pure (no server);
 * {@link DanceMoves} has every kind's box of them, {@link DanceMix} draws a dance from it and {@link DanceFloor} makes a
 * real animal do it.
 *
 * <p><b>What a client shows smoothly</b> decides what is in here. A game client turns a standing animal's <i>head</i>
 * the way it is told, but the <i>body</i> only follows while the animal moves, however little. So a turn or a wiggle
 * always comes with small steps on the spot (a few hundredths of a block are enough), and a figure that turns without
 * a step is a shake of the head. It is told how an animal is turned only every third tick: anything to and fro takes at
 * least a whole beat, a quicker one arrives as a head that hangs still. And some have a head that never nods, or never
 * moves at all ({@link DanceRules#nods}): their bars need more than that.
 *
 * <p>Every figure begins and ends on the animal's own spot, and every wiggle begins and ends at the middle: any figure
 * can follow any other.
 */
@FunctionalInterface
public interface DanceFigure {

    /** A beat is half a second, a bar four of them. */
    int BEAT = 10;
    int BAR = 4 * BEAT;

    /** The gestures the kinds have of their own. {@link DanceActs} knows who can do which, and undoes every one. */
    enum Act {
        SIT, LIE, HEAD_UP, SNEAK, TILT, SHAKE_DRY, POUNCE, ROLL, SNEEZE, ON_BACK, REAR, GRAZE, BRAY, HEAD_DOWN,
        CROAK, TONGUE, LEAP, BALL, SCENT, SNIFF, HAPPY, BARREL, PUFF, PLAY_DEAD, FAIRY, FACEPLANT, NAP, DIG,
        /** A camel's gallop: only while it is off the ground, so it goes with hops. */
        DASH,
        /** A hoglin tosses its tusks. */
        TOSS,
        /** A panda that won't: it shakes its head and waves its paws. */
        POUT
    }

    /** What is seen and heard beside an animal, the animal itself is not touched by it ({@link DanceShow}). */
    enum Show {
        /** Its own call. */
        CALL,
        /** A thump of the drum: something heavy stamps. */
        STOMP,
        BOING, BURP, TOOT, SNORE, PURR, WHOOSH, TADA, RATTLE,
        /** Pah, as a llama does. It hits nobody. */
        SPIT,
        /** Another animal's word, by mistake. */
        MOO, MEOW, WOOF, CLUCK, PEEP, OINK, BAA, NEIGH, RIBBIT, BUZZ,
        /** Something to see all about it. */
        RAINBOW, HEART, PETALS, SNOW, CONFETTI, STARS, BUBBLES, SAND,
        /** The wand's magic lifts it gently off the ground: only then an animal without wings goes up. */
        FLOAT
    }

    /**
     * One tick of a dance.
     *
     * @param x      to the side of the animal's spot (blocks, for an animal about as wide as a cow)
     * @param y      up from it: only for one that flies or swims
     * @param z      forward from it
     * @param yaw    turned from the way it stood (degrees; a whole turn is 360)
     * @param pitch  the head: down is above 0
     * @param squash how much smaller, for a breath (0.05: a twentieth) or to hide (0.35: a third)
     * @param hop    how fast it leaves the ground this very tick; 0: it doesn't
     * @param act    the gesture it is making, or null
     * @param show   what is seen and heard with it, or null
     */
    record Step(double x, double y, double z, double yaw, double pitch, double squash, double hop, Act act, Show show) {
        static final Step STILL = new Step(0, 0, 0, 0, 0, 0, 0, null);

        Step(double x, double y, double z, double yaw, double pitch, double squash, double hop, Act act) {
            this(x, y, z, yaw, pitch, squash, hop, act, null);
        }
    }

    /** What the animal does in tick {@code t} of the bar (0 to {@link #BAR} - 1). */
    Step at(int t);

    // ---- putting figures together ------------------------------------------------------------------------------------

    /** Both at once: the steps add up, the higher hop counts, and the first gesture there is. */
    default DanceFigure and(DanceFigure other) {
        return t -> {
            Step a = at(t);
            Step b = other.at(t);
            return new Step(a.x + b.x, a.y + b.y, a.z + b.z, a.yaw + b.yaw, a.pitch + b.pitch, a.squash + b.squash,
                    Math.max(a.hop, b.hop), a.act != null ? a.act : b.act, a.show != null ? a.show : b.show);
        };
    }

    /** The first half of the bar this, twice as fast, the second half {@code other}, twice as fast. */
    default DanceFigure then(DanceFigure other) {
        return t -> {
            int in = t % (BAR / 2) * 2;
            Step a = (t < BAR / 2 ? this : other).at(in);
            if (a.hop > 0 || t >= BAR / 2 && a.yaw == 0) {
                return a;
            }
            // a hop on a tick this half steps over is not lost
            Step b = (t < BAR / 2 ? this : other).at(in + 1);
            return b.hop > 0 ? new Step(a.x, a.y, a.z, a.yaw, a.pitch, a.squash, b.hop, a.act, a.show) : a;
        };
    }

    /** With this gesture from beat {@code from} up to beat {@code to}. */
    default DanceFigure with(Act act, double from, double to) {
        return t -> {
            Step a = at(t);
            boolean on = t >= from * BEAT && t < to * BEAT;
            return on ? new Step(a.x, a.y, a.z, a.yaw, a.pitch, a.squash, a.hop, act, a.show) : a;
        };
    }

    /** With this gesture the whole bar. */
    default DanceFigure with(Act act) {
        return with(act, 0, 4);
    }

    /** With this to see or hear from beat {@code from} up to beat {@code to}. */
    default DanceFigure show(Show show, double from, double to) {
        return t -> {
            Step a = at(t);
            boolean on = t >= from * BEAT && t < to * BEAT;
            return on ? new Step(a.x, a.y, a.z, a.yaw, a.pitch, a.squash, a.hop, a.act, show) : a;
        };
    }

    /** With this to see or hear the whole bar. */
    default DanceFigure show(Show show) {
        return show(show, 0, 4);
    }

    // ---- the figures -------------------------------------------------------------------------------------------------

    private static Step step(double x, double y, double z, double yaw, double pitch) {
        return new Step(x, y, z, yaw, pitch, 0, 0, null);
    }

    /** 0 at the ends of the bar, 1 in between, soft at both. */
    private static double inside(int t) {
        return smooth(Math.min(1, Math.min(t, BAR - t) / 8.0));
    }

    private static double smooth(double f) {
        double c = Math.max(0, Math.min(1, f));
        return c * c * (3 - 2 * c);
    }

    /** Nothing: a breath between two figures (or a gesture does it all). */
    static DanceFigure still() {
        return t -> Step.STILL;
    }

    /** The funny walk: the whole body swings from side to side, a swing to a beat, {@code times} as fast. */
    static DanceFigure waddle(double degrees, double side, int times) {
        return t -> {
            double s = Math.sin(Math.PI * times * t / BEAT);
            return step(side * s, 0, 0, degrees * s, 0);
        };
    }

    /** Little steps round in a ring, {@code turns} times about (below 0: the other way). */
    static DanceFigure ring(int turns, double radius) {
        return t -> {
            double a = 2 * Math.PI * turns * t / BAR;
            double r = radius * inside(t) * Math.signum(turns);
            return step(r * Math.cos(a), 0, r * Math.sin(a), 360.0 * turns * t / BAR, 0);
        };
    }

    /** A spin on the spot, soft at both ends. */
    static DanceFigure spin(int turns) {
        return turn(0, 360 * turns);
    }

    /** Turned on the spot from {@code from} to {@code to} degrees in this bar: a slow one takes several bars. */
    static DanceFigure turn(double from, double to) {
        return t -> {
            double a = 2 * Math.PI * t / BEAT / 2;
            double f = Math.abs(to - from) < 360 ? (double) t / BAR : smooth((double) t / BAR);
            double r = 0.03 * inside(t);
            return step(r * Math.cos(a), 0, r * Math.sin(a), from + (to - from) * f, 0);
        };
    }

    /** Stays turned this way, after a {@link #turn} that stopped there. */
    static DanceFigure facing(double degrees) {
        return t -> step(0, 0, 0, degrees, 0);
    }

    /** A quarter turn to every beat, quick, and a rest: a square. */
    static DanceFigure square() {
        return t -> {
            double f = smooth(t % BEAT / 6.0);
            double r = 0.03 * inside(t);
            double a = Math.PI * t / 4;
            return step(r * Math.cos(a), 0, r * Math.sin(a), 90 * (t / BEAT + f), 0);
        };
    }

    /** Hops, one every {@code every} ticks. A hop is down again well before the next one for a speed up to 0.3. */
    static DanceFigure hops(double speed, int every) {
        return t -> new Step(0, 0, 0, 0, 0, 0, t % every == 0 ? speed : 0, null);
    }

    /** Hops, one at each of these ticks. */
    static DanceFigure hopsAt(double speed, int... ticks) {
        return t -> {
            for (int at : ticks) {
                if (at == t) {
                    return new Step(0, 0, 0, 0, 0, 0, speed, null);
                }
            }
            return Step.STILL;
        };
    }

    /** The head goes down and up (below 0: up and down), {@code times} to a beat (more than one is not to be seen). */
    static DanceFigure nod(double degrees, int times) {
        return t -> step(0, 0, 0, 0, degrees * (0.5 - 0.5 * Math.cos(2 * Math.PI * times * t / BEAT)));
    }

    /** The head shakes from side to side and the body stands still. */
    static DanceFigure shake(double degrees, int times) {
        return t -> step(0, 0, 0, degrees * Math.sin(Math.PI * times * t / BEAT), 0);
    }

    /** One deep bow (below 0: the nose up to the sky), and up again. */
    static DanceFigure bow(double degrees) {
        return t -> step(0, 0, 0, 0, degrees * smooth(Math.min(t, BAR - t) / 15.0));
    }

    /** Sideways and back, nose to the front all the while. */
    static DanceFigure slide(double side) {
        return t -> step(side * Math.sin(2 * Math.PI * t / BAR), 0, 0, 0, 0);
    }

    /** A little lunge forward and back to every beat: pecking, for one whose head can't. */
    static DanceFigure peck(double far) {
        return t -> step(0, 0, far * (0.5 - 0.5 * Math.cos(2 * Math.PI * t / BEAT)), 0, 0);
    }

    /** One step back, and stop. Another step back, and stop. And all the way to the front again. */
    static DanceFigure backOff(double far) {
        return t -> {
            double f = t < BEAT ? smooth(t / 7.0) / 2 : t < 22 ? 0.5 + smooth((t - BEAT) / 7.0) / 2
                    : 1 - smooth((t - 22) / 16.0);
            return step(0, 0, -far * f, 0, 0);
        };
    }

    /** Backwards and forward again, nose to the front: the moonwalk (below 0: forward first). */
    static DanceFigure back(double far) {
        return t -> step(0, 0, -far * (0.5 - 0.5 * Math.cos(2 * Math.PI * t / BAR)), 0, 0);
    }

    /** A breath to every beat: a hair smaller and its own size again. */
    static DanceFigure breathe(double much) {
        return t -> new Step(0, 0, 0, 0, 0, much * (0.5 - 0.5 * Math.cos(2 * Math.PI * t / BEAT)), 0, null);
    }

    /** Up in the air (or the water) and down again, {@code times} to a bar; below 0: down first. */
    static DanceFigure bob(double high, int times) {
        return t -> step(0, high * (0.5 - 0.5 * Math.cos(2 * Math.PI * times * t / BAR)), 0, 0, 0);
    }

    /**
     * Up softly and down in one go, {@code times} in the bar: an umbrella that opens. A squid points where it is going,
     * and slowly, so this keeps it upright.
     */
    static DanceFigure pump(double high, int times) {
        int all = BAR / times;
        int down = (int) Math.ceil(high * 14); // never quicker than it looks well
        int up = all - down;
        return t -> {
            int in = t % all;
            double f = in < up ? smooth((double) in / up) : 1 - smooth((double) (in - up) / down);
            return step(0, high * f, 0, 0, 0);
        };
    }

    /** Off to one side like an arrow, and stop; to the other, and stop: how a little fish gets about. */
    static DanceFigure flit(double side) {
        double[] spots = {0, side, -side, side, 0};
        return t -> {
            double f = smooth(t % BEAT / 6.0);
            double a = spots[t / BEAT];
            double at = a + (spots[t / BEAT + 1] - a) * f;
            return step(at, 0, 0, 45 * at / side, 0);
        };
    }

    /** A lying eight, once round in the bar, nose along the way: how a bee tells the others where the flowers are. */
    static DanceFigure eight(double wide) {
        return t -> {
            double a = 2 * Math.PI * t / BAR;
            return step(wide * Math.sin(a), 0, wide * 0.6 * Math.sin(2 * a), 70 * Math.sin(2 * a), 0);
        };
    }

    /** A ring that also rises and sinks. */
    static DanceFigure spiral(int turns, double radius, double high) {
        return ring(turns, radius).and(bob(high, 1));
    }

    // ---- figures with a joke in them ---------------------------------------------------------------------------------

    /** A spot of {@link #moves}: to the side, forward, turned, and the head. */
    static double[] to(double x, double z, double yaw, double pitch) {
        return new double[]{x, z, yaw, pitch};
    }

    /**
     * From spot to spot, as many in the bar as there are (2, 4, 5 or 8), each quick (in {@code quick} ticks) and then a
     * rest: what makes a step a joke is the stop after it. The last spot is home.
     */
    static DanceFigure moves(int quick, double[]... spots) {
        int slot = BAR / spots.length;
        return t -> {
            int i = t / slot;
            double[] a = i == 0 ? new double[4] : spots[i - 1];
            double[] b = spots[i];
            double f = smooth((double) (t % slot) / quick);
            return step(a[0] + (b[0] - a[0]) * f, 0, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f,
                    a[3] + (b[3] - a[3]) * f);
        };
    }

    /** A step to one side, and wait; and to the other, and wait. */
    static DanceFigure stepTouch(double side) {
        return moves(5, to(side, 0, 24, 0), to(0, 0, 0, 0), to(-side, 0, -24, 0), to(0, 0, 0, 0));
    }

    /** Right, left, and one, two, three: cha-cha-cha. */
    static DanceFigure chacha(double side) {
        double s = side / 2;
        return moves(5, to(side, 0, 28, 0), to(side, 0, 28, 0), to(-side, 0, -28, 0), to(-side, 0, -28, 0),
                to(s, 0, 40, 0), to(-s, 0, -40, 0), to(s, 0, 40, 0), to(0, 0, 0, 0));
    }

    /** Round a little box, a look round every corner. */
    static DanceFigure boxStep(double side) {
        return moves(6, to(side, 0, -35, 0), to(side, side, 0, 0), to(0, side, 35, 0), to(0, 0, 0, 0));
    }

    /** A stiff jerk to every half beat, this way and that: tick, tock, as a clock. */
    static DanceFigure ticktock(double degrees, double side) {
        double[] tick = to(side, 0, degrees, 0);
        double[] tock = to(-side, 0, -degrees, 0);
        return moves(3, tick, tock, tick, tock, tick, tock, tick, to(0, 0, 0, 0));
    }

    /** Looks somewhere, all of a sudden, and keeps looking. */
    static DanceFigure look(double yaw, double pitch) {
        double[] there = to(yaw / 1000, 0, yaw, pitch);
        return moves(6, there, there, there, to(0, 0, 0, 0));
    }

    /** Who was that? A look to one side, one to the other, and to the front again. */
    static DanceFigure doubleTake(double yaw) {
        double[] here = to(0.04, 0, yaw, 0);
        double[] there = to(-0.04, 0, -yaw, 0);
        return moves(5, here, here, here, there, there, there, to(0, 0, 0, -20), to(0, 0, 0, 0));
    }

    /** One slow, wide swing to either side, leaning into it. */
    static DanceFigure sway(double side, double degrees) {
        return t -> {
            double s = Math.sin(2 * Math.PI * t / BAR);
            return step(side * s, 0, 0, degrees * s, 0);
        };
    }

    /** Back and forth as a rocking horse: nose up going back, nose down coming forward, {@code times} to a bar. */
    static DanceFigure rock(double far, double degrees, int times) {
        return t -> {
            double s = Math.sin(2 * Math.PI * times * t / BAR);
            return step(0, 0, far * s, 0, degrees * s);
        };
    }

    /** The head goes round in a ring, {@code times} to a bar, and the feet stay where they are. */
    static DanceFigure headRoll(double yaw, double pitch, int times) {
        return t -> {
            double a = 2 * Math.PI * times * t / BAR;
            return step(0, 0, 0, yaw * Math.sin(a), pitch * (1 - Math.cos(a)) / 2);
        };
    }

    /** Three careful steps forward, a stop after each, and back in a hurry. */
    static DanceFigure creep(double far) {
        return moves(7, to(0.03, far / 3, 14, 12), to(-0.03, far * 2 / 3, -14, 12), to(0, far, 0, -15), to(0, 0, 0, 0));
    }

    /** To and fro in sharp corners, a little forward and back again. */
    static DanceFigure zigzag(double side, double far) {
        return moves(5, to(side, far / 3, 35, 0), to(-side, far * 2 / 3, -35, 0), to(side, far, 35, 0),
                to(-side, far, -35, 0), to(side, far * 2 / 3, 35, 0), to(-side, far / 3, -35, 0), to(side / 2, 0, 20, 0),
                to(0, 0, 0, 0));
    }

    /** Four leaves of a clover, nose to the front. */
    static DanceFigure clover(double radius) {
        return t -> {
            double a = 2 * Math.PI * t / BAR;
            double r = radius * Math.sin(2 * a);
            return step(r * Math.cos(a), 0, r * Math.sin(a), 0, 0);
        };
    }

    /** Turns its tail to everybody, wiggles it, and turns back as if nothing had been. */
    static DanceFigure behind(double degrees, double side) {
        return t -> {
            double about = 180 * smooth(Math.min(t, BAR - t) / 9.0);
            double s = t < 10 || t > 30 ? 0 : Math.sin(Math.PI * (t - 10) / 5);
            return step(side * s + 0.02 * inside(t), 0, 0, about + degrees * s, 0);
        };
    }

    /** Turned away as if it were not there, quite still, and round again with a hop: peekaboo. */
    static DanceFigure peekaboo(double hop) {
        return t -> {
            double about = t < 24 ? smooth(t / 9.0) : smooth((33 - t) / 9.0);
            return new Step(0.02 * inside(t), 0, 0, 180 * about, 0, 0, t == 27 ? hop : 0, null);
        };
    }

    /** A wiggle that starts tiny and grows and grows, and then a hop. */
    static DanceFigure windUp(double degrees, double side, double hop) {
        return t -> {
            double grow = t > 30 ? 0 : 0.3 + 0.7 * t / 30;
            double s = Math.sin(Math.PI * t / 5) * grow;
            return new Step(side * s, 0, 0, degrees * s, 0, 0, t == 30 ? hop : 0, null);
        };
    }

    /** The moonwalk, seen from the side: it turns its side to everybody and glides backwards, very elegant. */
    static DanceFigure moonwalk(double far) {
        return moves(8, to(-far / 2, 0, 80, 0), to(0, 0, 80, 0), to(far, 0, 80, 0), to(0, 0, 0, 0));
    }

    /** Scratches the ground to one side, scratch, scratch, looks what is there, and to the other. */
    static DanceFigure scratch(double far, double down) {
        double back = -far / 2;
        return moves(5, to(far, 0, 65, 0), to(back, 0, 65, down), to(far, 0, 65, 0), to(back, 0, 65, down),
                to(-far, 0, -50, 0), to(-back, 0, -50, down), to(-far, 0, -50, 0), to(0, 0, 0, 0));
    }

    /** One quick spin, and then it is dizzy and staggers till it stands straight again. */
    static DanceFigure dizzy() {
        return t -> {
            double left = Math.max(0, (BAR - t) / 24.0);
            double s = t < 16 ? 0 : Math.sin(Math.PI * (t - 16) / 6) * left;
            return step(0.16 * s, 0, t < 16 ? 0 : 0.08 * Math.sin(Math.PI * (t - 16) / 12) * left,
                    360 * smooth(t / 16.0) + 24 * s, 0);
        };
    }

    /** A hop to the right, one back, one to the left, one back. */
    static DanceFigure hopSide(double side, double speed) {
        return moves(8, to(side, 0, 10, 0), to(0, 0, 0, 0), to(-side, 0, -10, 0), to(0, 0, 0, 0)).and(hops(speed, 10));
    }

    /** Three hops forward, and one long one back. */
    static DanceFigure hopForward(double far, double speed) {
        return moves(8, to(0, far / 3, 0, 0), to(0, far * 2 / 3, 0, 0), to(0, far, 0, -15), to(0, 0, 0, 0))
                .and(hops(speed, 10));
    }

    /** Up in three steps with a rest on each, and down in one go (below 0: the other way about). */
    static DanceFigure stairs(double high) {
        return t -> {
            double f = t >= 30 ? 1 - smooth((t - 30) / 9.0) : (t / 10 + smooth(t % 10 / 6.0)) / 3;
            return step(0, high * f, 0, 0, 0);
        };
    }

    /** Like an arrow to one side and to the other, with a stop between: how a little fish gets about. */
    static DanceFigure dart(double side) {
        return moves(5, to(side, 0, 40, 0), to(side, 0, 40, 0), to(-side, 0, -40, 0), to(-side, 0, -40, 0),
                to(side, 0, 40, 0), to(-side, 0, -40, 0), to(0, 0, 0, 0), to(0, 0, 0, 0));
    }

    /** Makes itself quite small, stays so for a moment, and pop, it is as big as ever. */
    static DanceFigure shrink(double much) {
        return t -> new Step(0, 0, 0, 0, 0, much * (t < 28 ? smooth(t / 12.0) : 1 - smooth((t - 28) / 7.0)), 0, null);
    }

    /** Over and round and under and back, nose to the front: a loop as a pilot flies it. */
    static DanceFigure loop(double far, double high) {
        return bob(high, 1).and(t -> step(0, 0, far * Math.sin(2 * Math.PI * t / BAR), 0, 0));
    }

    /** Turns itself slowly the wrong way round, stops short, and hurries back with a hop. */
    static DanceFigure wrongWay(double hop) {
        return t -> {
            double about = t < 28 ? smooth(t / 18.0) : 1 - smooth((t - 28) / 9.0);
            return new Step(0.02 * inside(t), 0, 0, 180 * about, 0, 0, t == 28 ? hop : 0, null);
        };
    }

    /** A look to one side and to the other, each with a rest at the front after it. */
    static DanceFigure sides(double yaw, double pitch) {
        return moves(6, to(0.05, 0, yaw, pitch), to(0, 0, 0, 0), to(-0.05, 0, -yaw, pitch), to(0, 0, 0, 0));
    }

    /** Rises softly to {@code high} in this bar; {@link #sink} is the bar after it. */
    static DanceFigure rise(double high) {
        return t -> step(0, high * smooth((double) t / BAR), 0, 0, 0);
    }

    /** Down again after {@link #rise}. */
    static DanceFigure sink(double high) {
        return t -> step(0, high * (1 - smooth((double) t / BAR)), 0, 0, 0);
    }
}
