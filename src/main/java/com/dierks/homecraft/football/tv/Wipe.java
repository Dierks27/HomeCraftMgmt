package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.pack.FootballArt;

import java.util.function.Function;

/**
 * The banner that sweeps over the picture into an instant replay and out of it again: a spinning ball pulls it across, it covers
 * everything for a moment while the scene behind it is changed, and goes off after the ball the same way. In the colours of whoever made the play,
 * with his team's helmet and words that say what comes.
 *
 * <p>{@link LiveShow} says when it begins and changes the scene when {@link #covers()}; {@link Pieces} are what is seen of it.
 * Everything that moves ends at the screen's edges at every moment, and is always the same few things, there from the first
 * moment on even while it has no width yet: so the players' computers glide all of it alike, nothing runs out in front of the
 * banner, and a late tick only makes it wait. Pure.
 */
public final class Wipe {

    /** So long the scene stays covered before it is changed, and after it: what glides is a little behind. */
    private static final double SURE = 0.25;
    /** From its beginning until the scene may be changed, seconds: into a replay, and out of it. */
    static final double INTO = 1.15;
    static final double BACK = 0.75;
    /** So far behind what was sent is what is seen, at most: drawn every other tick, and gliding for three. */
    private static final double LAG = 0.15;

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
        return t >= leaves + off + 0.05;
    }

    /** What is seen of it: always there, and on only while it sweeps. */
    static final class Pieces {
        /** Just over the frame's inner edge, before everything else, each layer before the other. */
        private static final double EDGE = 0.07;
        private static final double LOW = 0.05;
        private static final double LEFT = EDGE;
        private static final double RIGHT = Lens.WIDE - EDGE;
        private static final double TALL = Lens.HIGH - 2 * LOW;
        private static final double DEEP = 0.219;
        private static final double LAYER = 0.0025;
        /** So far its upper edge is ahead of the lower one, and one colour of the other. */
        private static final double LEAN = 2.6;
        private static final double STRIPE = 0.55;
        private static final int COLOURS = 3;
        /** Half the ball, blocks, and degrees a second. */
        private static final double BALL = 1.55;
        private static final double SPIN = 560;

        private final Slot[] bands = new Slot[COLOURS];
        private final Slot[] edges = new Slot[COLOURS];
        private final Slot helmet;
        private final Slot words;
        private final Slot title;
        private final Slot ball;

        Pieces(Function<String, Slot> slots) {
            for (int i = 0; i < COLOURS; i++) {
                bands[i] = slots.apply("wipe " + i);
                edges[i] = slots.apply("wipe edge " + i);
            }
            helmet = slots.apply("wipe helmet");
            words = slots.apply("wipe words");
            title = slots.apply("wipe title");
            ball = slots.apply("wipe ball");
        }

        /** @param w null: nothing of it */
        void at(Wipe w) {
            if (w == null || w.over()) {
                for (int i = 0; i < COLOURS; i++) {
                    bands[i].off();
                    edges[i].off();
                }
                helmet.off();
                words.off();
                title.off();
                ball.off();
                return;
            }
            boolean going = !w.shut(); // its end waits at the near edge a moment before it sets out: so all of it glides alike
            double part = Math.max(0, Math.min(1, 1e-9 + (going ? (w.t - w.leaves) / w.off : w.t / w.over)));
            int[] rgb = {w.rim, w.second, w.first};
            double line = 0;
            for (int i = 0; i < COLOURS; i++) { // the first colour comes last and goes first
                double ahead = (going ? i : COLOURS - 1 - i) * STRIPE;
                line = Math.min(RIGHT, LEFT + Math.max(0, part * (RIGHT - LEFT + (COLOURS - 1) * STRIPE) - (COLOURS - 1) * STRIPE + ahead));
                band(i, line, going, rgb[i]);
            }
            double head = going ? RIGHT : Math.max(LEFT, line - LEAN / 2 - 0.1);
            double tail = going ? Math.min(RIGHT, line + Math.min(LEAN / 2 + 0.1, line - LEFT)) : LEFT;
            head = part >= 1 && !going ? RIGHT : head;
            lay(w, head, tail);
            ball(w, part);
        }

        private void band(int i, double line, boolean going, int rgb) {
            double room = Math.max(0, Math.min(line - LEFT, RIGHT - line));
            double lean = Math.min(LEAN, 2 * room);
            double lap = Math.min(0.02, room); // a little under its edge: no gap between the two
            double a = line - lean / 2;
            double b = line + lean / 2;
            Slot o = bands[i];
            o.on = true;
            o.which = 0;
            o.x = going ? b - lap : LEFT;
            o.w = (going ? RIGHT : a + lap) - o.x;
            o.y = LOW;
            o.h = TALL;
            o.deep = DEEP + 2 * i * LAYER;
            if (!(o.look instanceof Look.Plain p) || p.rgb() != rgb) {
                o.look = new Look.Plain(rgb);
            }
            Slot e = edges[i];
            e.on = true;
            e.which = going ? 1 : 0;
            e.x = line;
            e.w = lean * 40 / FootballArt.WIPE_W;
            e.y = LOW;
            e.h = TALL * 40 / FootballArt.WIPE_H;
            e.deep = o.deep + LAYER / 2;
            e.look = new Look.Drawn(String.valueOf(going ? FootballArt.WIPE_END : FootballArt.WIPE_FRONT), rgb, FootballArt.WIPE_W, "", 0);
        }

        /**
         * What is on the banner unrolls behind its front, and is folded up before its end. The words wait in their place until the
         * front is seen to be past it, so they never lie on the helmet; the small title, until it is there as a whole.
         */
        private void lay(Wipe w, double head, double tail) {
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
            double stripes = (COLOURS - 1) * STRIPE;
            double seen = LEFT + (w.t - LAG) / w.over * (RIGHT - LEFT + stripes) - stripes - LEAN / 2 - 0.1;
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
            if (part >= 1) {
                ball.off();
                return;
            }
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
