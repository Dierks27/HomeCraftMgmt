package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.FootballArt;

import java.util.function.Function;

/**
 * The banner that sweeps over the picture into an instant replay and out of it again: a spinning ball pulls it across, it covers
 * everything for a moment while the scene behind it is changed, and goes off after the ball the same way. In the colours of whoever made the play,
 * with his team's helmet and words that say what comes.
 *
 * <p>{@link LiveShow} says when it begins and changes the scene when {@link #covers()}; {@link Pieces} are what is seen of it.
 * Its slanted edge has one and the same slope from corner to corner and is cut off by the screen's sides ({@link Pieces.Stripe}).
 * Nothing is ever sent to a place outside the screen, and all of it glides alike on the players' computers: nothing runs out in
 * front of the banner, and a late tick only makes it wait. Pure.
 */
public final class Wipe {

    /** So long the scene stays covered before it is changed, and after it: what glides is a little behind. */
    private static final double SURE = 0.25;
    /** From its beginning until the scene may be changed, seconds: into a replay, and out of it. */
    static final double INTO = 1.15;
    static final double BACK = 0.75;
    /** It is drawn every other tick, and what is sent is reached after three: so long, seconds, and so much farther it is sent. */
    private static final double EVERY = 0.1;
    private static final double LAG = 0.15;
    private static final double LEAD = LAG / EVERY;
    /** From the look at which it sets out to the last one that sends it on: all of it is there, or gone, a little later. */
    private static final double SWEEP = 0.4;
    private static final double GONE = 0.05;

    private final int first;
    private final int second;
    private final int rim;
    private final Look.Emblem helmet;
    private final Look.Words words;
    private final Look.Words title;
    /** When the screen is covered, when the scene may be changed, and how long it takes to go off. */
    private final double over;
    private final double change;
    private final double off;

    /** It sets out from the screen's edge: at the first moment there is hardly anything of it yet. */
    private double t = -0.1;
    /** When it begins to go off; not before the scene was changed. */
    private double leaves = Double.NaN;

    private Wipe(Kit kit, String says, double over, double change, double off) {
        this.first = kit.shirt();
        this.second = Kit.apart(kit.second(), first) < Kit.ALIKE ? Kit.WHITE : kit.second();
        this.rim = Kit.apart(second, Kit.WHITE) < 60 ? Kit.ink(Kit.WHITE) : Kit.WHITE;
        this.helmet = Picture.emblem(kit, 0xFFFFFF, false);
        int ink = Kit.ink(first);
        this.words = new Look.Words(says, ink, 0, false);
        this.title = new Look.Words(TITLE, ink, 0, false);
        this.over = over;
        this.change = change;
        this.off = off;
    }

    private static final String TITLE = "HOMECRAFT FOOTBALL";

    /** Into something shown once more: the words can be read for about a second. */
    static Wipe into(Kit kit, String says) {
        return new Wipe(kit, says.replace(' ', '\n'), 0.5, INTO, 0.5);
    }

    /** And back, quicker. @param says what comes now, or "" */
    static Wipe back(Kit kit, String says) {
        return new Wipe(kit, says.isEmpty() ? TITLE.replace(' ', '\n') : says, 0.4, BACK, 0.4);
    }

    void tick(double dt) {
        t += dt;
    }

    /** Is nothing to be seen of the picture, and has it not begun to go off? Then the scene may be changed. */
    boolean covers() {
        return t >= change - 1e-6 && Double.isNaN(leaves);
    }

    /** The scene behind it is another one. */
    void changed() {
        leaves = t + SURE;
    }

    /** Is it still coming or covering everything? */
    boolean shut() {
        return Double.isNaN(leaves);
    }

    /** Is it over the screen longer than it should be, with nothing to change to? */
    boolean late() {
        return t > change + 2;
    }

    boolean going() {
        return t >= leaves;
    }

    boolean over() {
        return t >= leaves + off + GONE;
    }

    /**
     * What is seen of it: always there, and on only while it sweeps.
     *
     * <p>Between two looks everything glides along a straight line, so no piece can go round a corner of the screen on its way. Therefore
     * the edge passes the corners exactly at a look ({@link #PARTS}), and there other pieces take over, which have been waiting for it
     * in their places, unseen: that it is a little farther on then is no more than it moves in a few hundredths of a second.
     */
    static final class Pieces {
        /** Just over the frame's inner edge, before everything else, each layer before the other. */
        private static final double EDGE = 0.07;
        private static final double LOW = 0.05;
        private static final double LEFT = EDGE;
        private static final double RIGHT = Lens.WIDE - EDGE;
        private static final double TALL = Lens.HIGH - 2 * LOW;
        private static final double ACROSS = RIGHT - LEFT;
        private static final double DEEP = 0.219;
        private static final double LAYER = 0.0025;
        /** So far its upper edge is ahead of the lower one, at every moment. */
        static final double LEAN = 2.6;
        private static final int COLOURS = 3;
        /** When an edge's upper end has come so far, its lower end is at the other side too. */
        private static final double PAST = ACROSS + LEAN;

        /** A corner it comes out of, the way between, the corner it goes into: only there its pieces are others. */
        private enum Part {
            FIRST, MIDDLE, LAST
        }

        /**
         * From one look to the next: how far the upper end of the foremost colour's edge is at its beginning and at its end, and how far each
         * colour is behind the one before it. In the corners they are closer together, since all of them go round at once.
         */
        private record Leg(Part part, double from, double apart, double to, double then) {

            double from(int rank) {
                return from - rank * apart;
            }

            double to(int rank) {
                return to - rank * then;
            }

            /** What is sent is never past the corner, also if a tick comes late. */
            double min() {
                return part == Part.FIRST ? 0 : part == Part.MIDDLE ? LEAN : ACROSS;
            }

            double max() {
                return part == Part.FIRST ? LEAN : part == Part.MIDDLE ? ACROSS : PAST;
            }
        }

        private static final Leg[] PARTS = {
                new Leg(Part.FIRST, 1.3, 0.3, 2.166, 0.26),
                new Leg(Part.MIDDLE, LEAN + 2 * 0.26, 0.26, 5.95, 0.55),
                new Leg(Part.MIDDLE, 5.95, 0.55, 8.7, 0.55),
                new Leg(Part.MIDDLE, 8.7, 0.55, 10.14, 0.25),
                new Leg(Part.LAST, ACROSS + 2 * 0.25, 0.25, 12.76, 0.15)};
        /** How far the ball is at the end of each: evenly, but not before the edge has come out of its corner. */
        private static final double[] FLOWN = {0.14, 0.38, 0.61, 0.81, 1};
        /** Half the ball, blocks, and degrees a second. */
        private static final double BALL = 1.55;
        private static final double SPIN = 560;

        private final Stripe[] stripes = new Stripe[COLOURS];
        private final Slot helmet;
        private final Slot words;
        private final Slot title;
        private final Slot ball;
        /** All of the screen in the last colour. */
        private final Slot whole;
        private final Glide flown = new Glide();
        private final Glide folds = new Glide();
        /** Whose it is, and is it on its way out. */
        private Wipe of;
        private boolean going;
        /** Looks since it was put there, unseen, to set out at the next one; -1: not yet. */
        private int look;
        /** When it was looked at last. */
        private double last;

        Pieces(Function<String, Slot> slots) {
            for (int i = 0; i < COLOURS; i++) {
                stripes[i] = new Stripe(i, slots);
            }
            whole = slots.apply("wipe whole");
            helmet = slots.apply("wipe helmet");
            words = slots.apply("wipe words");
            title = slots.apply("wipe title");
            ball = slots.apply("wipe ball");
        }

        /** @param w null: nothing of it */
        void at(Wipe w) {
            if (w != of || w != null && going == w.shut()) {
                of = w;
                going = w != null && !w.shut();
                look = -1;
            }
            if (w == null || w.over()) {
                off();
                return;
            }
            double sets = (going ? w.leaves + w.off + GONE - EVERY - SWEEP : w.over - SWEEP) - EVERY;
            if (look >= 0) {
                look++;
            } else if (w.t >= sets - 1e-6) { // who comes in the middle of it sees it where it ends
                look = w.t < sets + 1.5 * EVERY ? 0 : PARTS.length + 1;
            }
            double part = Math.min(1, (w.t - last) / LAG); // of the way to where all of it was sent at the last look
            last = w.t;
            int[] rgb = {w.rim, w.second, w.first};
            if (look <= 0) {
                off();
                if (look == 0) {
                    for (int i = 0; i < COLOURS; i++) {
                        stripes[i].waits(0, going, rgb[i]);
                    }
                    flown.set(0);
                    ball(w, 0);
                }
                if (going) {
                    whole(w);
                } else if (look == 0) {
                    lay(w, LEFT, LEFT, LEFT);
                }
                return;
            }
            if (look > PARTS.length) {
                if (going) {
                    off();
                    return;
                }
                if (look > PARTS.length + 1) { // till now under it: nothing is uncovered, whichever comes first
                    for (Stripe s : stripes) {
                        s.off();
                    }
                }
                gone(ball);
                whole(w);
                return;
            }
            whole.look = new Look.Plain(w.first); // either not yet or no more
            nowhere(whole);
            Leg leg = PARTS[look - 1];
            for (int i = 0; i < COLOURS; i++) { // the first colour comes last and goes first
                stripes[i].go(look - 1, part, going, rgb[i]);
            }
            if (look == 1) {
                folds.set(leg.from);
            }
            flown.go(FLOWN[look - 1], part, 0, 1);
            // what is written keeps away from the edge: from its lower end, and then from its upper one, wherever that is at the next look
            folds.go(look < PARTS.length ? PARTS[look].from : PAST, part, 0, PAST);
            Glide front = stripes[COLOURS - 1].tip;
            if (going) {
                lay(w, RIGHT, Math.min(RIGHT, LEFT + folds.to + 0.1), RIGHT);
            } else {
                lay(w, LEFT + Math.max(0, front.to - LEAN - 0.1), LEFT, LEFT + front.from - LEAN - 0.1);
            }
            ball(w, flown.to);
        }

        private void off() {
            for (Stripe s : stripes) {
                s.off();
            }
            for (Slot o : new Slot[]{whole, helmet, words, title, ball}) {
                gone(o);
            }
        }

        /**
         * Away at once, and really off at the next look: a player's computer stops showing a thing, or begins to, a moment before it puts it
         * somewhere else or writes something else on it. So whatever comes or goes while it is on or off has no width.
         */
        private static void gone(Slot o) {
            if (o.on && o.which != NOWHERE) {
                nowhere(o);
            } else {
                o.off();
            }
        }

        private static final int NOWHERE = -1;

        private static void nowhere(Slot o) {
            o.on = true;
            o.which = NOWHERE;
            o.w = 0;
        }

        private void whole(Wipe w) {
            whole.on = true;
            whole.which = 0;
            whole.x = LEFT;
            whole.w = ACROSS;
            whole.y = LOW;
            whole.h = TALL;
            whole.deep = DEEP + (2 * COLOURS - 1) * LAYER;
            whole.look = new Look.Plain(w.first);
            lay(w, RIGHT, LEFT, RIGHT);
        }

        /** One measure of the banner, as it is seen gliding. */
        private static final class Glide {
            /** Where it is at this look, and where it is sent. */
            double from;
            double to;

            void set(double now) {
                from = now;
                to = now;
            }

            /**
             * Sent so far that at the next look it is where it should be, but never past a limit.
             *
             * @param part of the last way it has gone meanwhile
             */
            void go(double next, double part, double min, double max) {
                from += (to - from) * part;
                to = Math.max(min, Math.min(max, from + LEAD * (next - from)));
            }
        }

        /**
         * One colour of the banner. Nothing can be cut off at the screen's sides, so what is seen of it is put together: a letter, the
         * slanted edge, as big as the part of the edge that is on the screen; a rectangle behind it; and one over it when its upper end
         * has left the screen.
         *
         * <p>Here it always lies to the left of its edge, the upper end ahead, and {@link #tip} is how far that has come: for the
         * banner's end the whole is turned round by half a turn and runs backwards. Heights are measured as the edge's lean, from 0
         * to {@link #LEAN}: so a letter as wide as it is high has always the same slope.
         */
        private static final class Stripe {

            /** The same pieces twice: one is seen, the other waits for the next corner. Only in a corner there is one over the edge. */
            private static final class Set {
                private final Slot body;
                private final Slot edge;
                private final Slot over;

                Set(String name, boolean corner, Function<String, Slot> slots) {
                    body = slots.apply("wipe body " + name);
                    edge = slots.apply("wipe edge " + name);
                    over = corner ? slots.apply("wipe over " + name) : null;
                }

                void off() {
                    gone(body);
                    gone(edge);
                    if (over != null) {
                        gone(over);
                    }
                }
            }

            private final int layer;
            private final Set corners;
            private final Set middle;
            private final Glide tip = new Glide();

            Stripe(int i, Function<String, Slot> slots) {
                layer = i;
                corners = new Set(i + " a", true, slots);
                middle = new Set(i + " b", false, slots);
            }

            private Set set(Part part) {
                return part == Part.MIDDLE ? middle : corners;
            }

            /** For the banner's end the last colour goes ahead. */
            private int rank(boolean round) {
                return round ? COLOURS - 1 - layer : layer;
            }

            /** Put where a part of the way begins, with nothing to be seen: what is new somewhere stands still until the next look. */
            void waits(int leg, boolean round, int rgb) {
                show(PARTS[leg].part, PARTS[leg].from(rank(round)), round, rgb, false);
            }

            void go(int i, double part, boolean round, int rgb) {
                Leg leg = PARTS[i];
                boolean begins = i == 0 || PARTS[i - 1].part != leg.part;
                if (begins) {
                    tip.set(leg.from(rank(round)));
                }
                tip.go(leg.to(rank(round)), part, leg.min(), leg.max());
                show(leg.part, tip.to, round, rgb, true);
                int next = i + 1;
                while (next < PARTS.length && PARTS[next].part == leg.part) {
                    next++;
                }
                if (begins && i > 0) {
                    if (round) {
                        set(PARTS[i - 1].part).off();
                    } // else it is under the others now, and may stay there for a look: nothing is uncovered, whichever comes first
                } else if (next < PARTS.length) {
                    waits(next, round, rgb);
                }
            }

            /** @param far how far the edge's upper end has come from the side where it sets out */
            private void show(Part part, double far, boolean round, int rgb, boolean seen) {
                Set set = set(part);
                double t = round ? PAST - far : far;
                boolean low = part == (round ? Part.LAST : Part.FIRST); // the lower end is not on the screen
                boolean high = part == (round ? Part.FIRST : Part.LAST); // the upper end is not
                double foot = low ? LEAN - t : 0;
                double top = high ? PAST - t : LEAN;
                int which = part.ordinal() + (round ? 3 : 0);
                letter(set.edge, t, foot, top, round, which, rgb, seen);
                if (low) {
                    gone(set.body);
                } else {
                    plain(set.body, t - LEAN, 0, round, which, rgb, seen);
                }
                if (high) {
                    plain(set.over, ACROSS, top, round, which, rgb, seen);
                } else if (set.over != null) {
                    gone(set.over);
                }
            }

            /** The edge between these two heights. */
            private void letter(Slot o, double tip, double foot, double top, boolean round, int which, int rgb, boolean seen) {
                double size = top - foot;
                double middle = tip - LEAN + foot + size / 2;
                o.on = true;
                o.which = which;
                o.x = round ? RIGHT - middle : LEFT + middle;
                o.w = size * 40 / FootballArt.WIPE_W;
                o.y = LOW + (round ? LEAN - top : foot) * TALL / LEAN;
                o.h = size * TALL / LEAN * 40 / FootballArt.WIPE_H;
                o.deep = DEEP + 2 * layer * LAYER + LAYER / 2;
                o.look = new Look.Drawn(!seen ? "" : String.valueOf(round ? FootballArt.WIPE_END : FootballArt.WIPE_FRONT), rgb, FootballArt.WIPE_W, "", 0);
            }

            /**
             * From the side where the banner comes from up to there, above that height; a little under the letter: no gap between the two.
             * It is a letter too, the game's own full block, eight points wide and high: a display's ground would only slowly become visible.
             */
            private void plain(Slot o, double reach, double foot, boolean round, int which, int rgb, boolean seen) {
                double lap = 0.02;
                double b = Math.min(ACROSS, reach + Math.min(lap, reach));
                double y = Math.max(0, foot - Math.min(lap, LEAN - foot));
                double high = (LEAN - y) * TALL / LEAN;
                o.on = true;
                o.which = which;
                o.x = round ? RIGHT - b / 2 : LEFT + b / 2;
                o.w = b * 40 / 8;
                o.h = high * 40 / 8;
                o.y = LOW + (round ? 0 : y) * TALL / LEAN - o.h / 40; // it stands a point over the foot of its row
                o.deep = DEEP + 2 * layer * LAYER;
                o.look = new Look.Words(seen ? "\u2588" : "", rgb, 0, false);
            }

            void off() {
                corners.off();
                middle.off();
            }
        }

        /**
         * What is on the banner unrolls behind its front, and is folded up before its end. The words wait in their place until the
         * front is seen to be past it, so they never lie on the helmet; the small title, until it is there as a whole.
         *
         * @param seen where the front is just now
         */
        private void lay(Wipe w, double head, double tail, double seen) {
            int rows = w.words.text().indexOf('\n') < 0 ? 1 : 2;
            double wide = w.words.text().lines().mapToDouble(Fonts::wide).max().orElse(1);
            double size = rows == 2 ? Math.min(5.4, 6.2 * 40 / wide) : Math.min(7.5, 6 * 40 / wide);
            wide *= size / 40;
            double high = ((rows - 1) * Fonts.ROW + 7) / 40 * size;
            double shell = 2.9;
            double from = (Lens.WIDE - shell - 0.45 - wide) / 2;
            double middle = 3.35;
            helmet.look = w.helmet;
            double points = shell * 40 / (FootballArt.EMBLEM_W / 4.0);
            put(helmet, from, from + shell, middle - FootballArt.EMBLEM_H / 4.0 / 80 * points, points, head, tail);
            double next = from + shell + 0.45;
            words.look = w.words;
            put(words, next, next + wide, middle - high / 2 - 2 / 40.0 * size, size, seen < next ? next : head, tail);
            title.look = w.title;
            double small = 2;
            double half = Fonts.wide(TITLE) / 80 * small;
            put(title, Lens.WIDE / 2 - half, Lens.WIDE / 2 + half, 0.95, small, head, tail);
            if (w.words.text().startsWith("HOMECRAFT") || seen < Lens.WIDE / 2 + half) {
                title.off();
            }
        }

        /**
         * What the front has hardly reached rides along with it, with no width: so it unrolls as far behind as all the rest. What
         * the end has nearly passed folds up, and is gone at the next look.
         */
        private static void put(Slot o, double from, double to, double foot, double size, double head, double tail) {
            double a = Math.max(from, tail);
            double b = Math.min(to, head);
            if (b - a < (to - from) / 5) { // a mere sliver
                if (tail > LEFT && (!o.on || o.w == 0)) {
                    o.off();
                    return;
                }
                a = b = tail > LEFT ? a : b;
            }
            o.on = true;
            o.which = 0;
            o.x = (a + b) / 2;
            o.y = foot;
            o.w = size * (b - a) / (to - from);
            o.h = size;
            o.deep = DEEP + 2 * COLOURS * LAYER;
        }

        /** It flies in an arc at the banner's edge; near the screen's edges it is small, as if it came from afar. */
        private void ball(Wipe w, double part) {
            double x = LEFT + 0.35 + part * (RIGHT - LEFT - 0.7);
            double half = Math.min(BALL, Math.min(x - LEFT, RIGHT - x) - 0.35);
            ball.on = true;
            ball.which = 0;
            ball.x = x;
            ball.y = 2.1 + 1.9 * Math.sin(Math.PI * part);
            ball.w = ball.h = half * 80 / FootballArt.WIPE_BALL_W;
            ball.turn = -Math.round(w.t * SPIN) % 360;
            ball.deep = DEEP + (2 * COLOURS + 2) * LAYER;
            if (ball.look == null) {
                ball.look = new Look.Drawn(String.valueOf(FootballArt.WIPE_BALL), 0xFFFFFF, FootballArt.WIPE_BALL_W, "\u25CF", 0x8A4620);
            }
        }
    }
}
