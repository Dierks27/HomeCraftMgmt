package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.wand.DanceFigure;
import com.dierks.homecraft.wand.DanceFigure.Act;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * How the whole troupe dances: who stands where in every tick of every part, and which of the wand's {@link DanceFigure}s they
 * all do there. Nothing of the server, and nothing that is remembered: {@link AnimalShow} brings them there and lets them hop.
 *
 * <p>Places are counted from the middle of the floor, for somebody the troupe has its front to: so far to the troupe's left,
 * so far ahead. The little ones stand before the big ones, and the chick before them all.
 */
final class ShowDance {

    /** What the show is made of, in order; a solo comes wherever somebody is asked for. */
    enum Part {
        /** Two by two from the door, once round, and to their places. */
        ENTRY(ShowMusic.ENTRY),
        /** In two rows, all in step; and the wave. */
        STEP(ShowMusic.STEP),
        /** A roll on the drum: who is coming? */
        DRUMS(ShowMusic.DRUMS),
        /** Round the guest, like a flower that opens and shuts. */
        ROUND(ShowMusic.ROUND),
        /** One alone in the middle. */
        SOLO(null),
        /** Everybody, in one long line. */
        GALOP(ShowMusic.GALOP),
        BOW(ShowMusic.BOW),
        /** And out again, two by two. */
        AWAY(null);

        final ShowMusic.Piece music;

        Part(ShowMusic.Piece music) {
            this.music = music;
        }
    }

    /** How long the way out takes at most (ticks). */
    static final int AWAY = 220;
    /** Each pair comes in so much after the one before it, and walks so far in a tick. */
    private static final int NEXT = 60;
    static final double WALK = 0.125;
    private static final double BESIDE = 0.7;

    private static final double[] FRONT = {3.9, 1.3, -1.3, -3.9};
    private static final double[] BACK = {4.7, 1.6, -1.6, -4.7};
    private static final double ROW = 1.5;
    /** From left to right in the long line, the guest in its middle: a big one beside a small one. */
    private static final double[] LINE = {6.2, 3.5, -6.2, -3.5, 4.8, -4.8, 2.1, -2.1};
    /** For the bow: each on the side where the line has left it after its half turn, so nobody crosses anybody. */
    private static final double[] LAST = {-3.9, -1.3, 3.9, 1.3, -5.6, 5.6, -2.4, 2.4};
    static final double CIRCLE = 4.5;

    private ShowDance() {
    }

    // ---- where -------------------------------------------------------------------------------------------------------------------

    /** So far to the left and ahead of {@code middle}, turned {@code by} from the front. */
    private static Spot at(Spot middle, double left, double ahead, double by) {
        Spot s = middle.ahead(ahead, left);
        return new Spot(s.x(), s.y(), s.z(), (float) (middle.yaw() + by), 0);
    }

    /** On a ring round the middle: {@code angle} 0 is before it, a quarter on its left. */
    private static Spot ring(Spot middle, double radius, double angle) {
        return middle.ahead(Math.cos(angle) * radius, Math.sin(angle) * radius);
    }

    private static double smooth(double f) {
        double c = Math.max(0, Math.min(1, f));
        return c * c * (3 - 2 * c);
    }

    /** The two rows; the chick stands before them, the guest behind. */
    static Spot rows(Spot middle, int i) {
        return i == Troupe.CHICK ? at(middle, 0, 3.1, 0) : i == Troupe.GUEST ? at(middle, 0, -3.8, 0)
                : i < 4 ? at(middle, FRONT[i], ROW, 0) : at(middle, BACK[i - 4], -ROW, 0);
    }

    /** The way in: from the door along the floor's south side. The way out is the same. */
    private static List<Spot> way(Spot floor) {
        return List.of(floor.plus(-9.8, 0, 4), floor.plus(-6.6, 0, 4.2), floor.plus(-3.6, 0, 6.6), floor.plus(1.5, 0, 7));
    }

    static Spot door(Spot floor) {
        return way(floor).get(0);
    }

    /** {@code far} along the way in, or {@code null} past its end; {@code side} of it. */
    private static Spot along(Spot floor, double far, double side) {
        List<Spot> way = way(floor);
        double left = Math.max(0, far);
        for (int k = 1; k < way.size(); k++) {
            Spot a = way.get(k - 1);
            Spot b = way.get(k);
            double leg = a.from(b);
            if (left <= leg) {
                return a.facing(b).ahead(left, side);
            }
            left -= leg;
        }
        return null;
    }

    /** When {@code i} steps through the door (ticks of the entry): the chick last, and alone. */
    static int enters(int i) {
        return i == Troupe.CHICK ? Troupe.PAIRS * NEXT - 30 : i / 2 * NEXT;
    }

    /** When {@code i} sets out for the door at the end: the big ones first, the chick long after everybody. */
    static int leaves(int i) {
        return i == Troupe.GUEST ? 0 : i == Troupe.CHICK ? 76 : 14 + (Troupe.PAIRS - 1 - i / 2) * 14;
    }

    private static double side(int i) {
        return i >= Troupe.CHICK ? 0 : i % 2 == 0 ? BESIDE : -BESIDE;
    }

    /**
     * Where {@code i} is to be in tick {@code t} of a part, and which way it looks there.
     *
     * @param middle the middle of the floor, its yaw the way the troupe has its front
     * @param floor  the same, not turned: the door is always where it is
     * @param alone  who has the solo, or -1
     */
    static Spot goal(int i, Part part, int t, Spot middle, Spot floor, int alone) {
        return switch (part) {
            case ENTRY -> {
                Spot on = along(floor, (t - enters(i)) * WALK, side(i));
                yield on == null ? rows(middle, i) : on;
            }
            case STEP -> rows(middle, i);
            case DRUMS -> { // they make way for whoever comes, and look where from
                if (i == Troupe.GUEST) {
                    yield middle;
                }
                Spot to = i == Troupe.CHICK ? rows(middle, i) : at(middle, (i < 4 ? FRONT[i] : BACK[i - 4]) * 1.2, i < 4 ? ROW + 1 : -ROW - 1, 0);
                yield to.facing(floor.plus(0, 0, -9));
            }
            case ROUND -> round(i, t, middle);
            case SOLO -> solo(i, middle, alone);
            case GALOP -> line(i, t, middle);
            case BOW -> i == Troupe.GUEST ? at(middle, 0, -0.9, 0) : i == Troupe.CHICK ? at(middle, 0, 3.1, 0)
                    : at(middle, LAST[i], i < 4 ? 1.7 : -0.6, 0);
            case AWAY -> {
                double far = (t - leaves(i)) * WALK * (i == Troupe.CHICK ? 1.5 : 1.25);
                if (far < 0) {
                    yield goal(i, Part.BOW, 0, middle, floor, alone);
                }
                double all = length(floor);
                Spot on = along(floor, Math.max(0, all - 2.6 - far), -side(i));
                yield on.turned(on.yaw() + 180);
            }
        };
    }

    private static double length(Spot floor) {
        List<Spot> way = way(floor);
        double all = 0;
        for (int k = 1; k < way.size(); k++) {
            all += way.get(k - 1).from(way.get(k));
        }
        return all;
    }

    /** Whether the way out is behind it. */
    static boolean gone(int i, int t, Spot floor) {
        return (t - leaves(i)) * WALK * (i == Troupe.CHICK ? 1.5 : 1.25) > length(floor) - 2.6;
    }

    /** Bars of the round in which they walk, in which they run in and out, and the rest is danced on the spot. */
    private static final List<Integer> THERE = List.of(0, 1, 2);
    private static final List<Integer> BACK_AGAIN = List.of(6, 7, 8);
    private static final List<Integer> FLOWER = List.of(3, 4, 9);

    /** How far the ring has turned after so many bars (parts of a circle). */
    private static double turned(double bars) {
        double there = Math.min(3, bars);
        double back = Math.max(0, Math.min(3, bars - 6));
        return (there - back) / 6;
    }

    private static Spot round(int i, int t, Spot middle) {
        int bar = t / Part.ROUND.music.bar();
        double in = (double) (t % Part.ROUND.music.bar()) / Part.ROUND.music.bar();
        if (i == Troupe.GUEST) {
            return middle;
        }
        double turn = Math.PI * 2 * turned(bar + in);
        boolean chick = i == Troupe.CHICK; // inside, and always the other way
        double angle = chick ? -turn * 1.5 + 0.4 : turn + Math.PI * 2 * i / Troupe.DANCERS;
        double radius = chick ? 2.5 : FLOWER.contains(bar) ? CIRCLE - 1.5 * Math.sin(Math.PI * in) : CIRCLE;
        Spot at = ring(middle, radius, angle);
        boolean walks = THERE.contains(bar) || BACK_AGAIN.contains(bar);
        double way = THERE.contains(bar) == chick ? 90 : -90;
        Spot inward = at.facing(middle);
        return bar == Part.ROUND.music.bars() - 1 && !chick ? at.turned(middle.yaw()) : walks ? inward.turned(inward.yaw() + way) : inward;
    }

    /** One in the middle; the others in a half moon behind, looking on. */
    private static Spot solo(int i, Spot middle, int alone) {
        if (i == alone) {
            return at(middle, 0, 0.9, 0);
        }
        if (i == Troupe.GUEST) {
            return at(middle, 0, -6.3, 0).facing(at(middle, 0, 0.9, 0));
        }
        List<Integer> round = new ArrayList<>(Arrays.asList(0, 4, 2, 6, 7, 3, 5, 1)); // the small ones at the ends, in front
        round.remove((Integer) alone);
        int k = i == Troupe.CHICK ? -1 : round.indexOf(i);
        double angle = i == Troupe.CHICK ? 0.6 : Math.toRadians(80 + 200.0 * k / (round.size() - 1));
        return ring(middle, i == Troupe.CHICK ? 3.4 : 4.6, angle).facing(at(middle, 0, 0.9, 0));
    }

    /** The bar in which the long line begins to turn about its middle, and how many bars that takes. */
    private static final int WHEEL = 9;
    private static final int WHEELS = 3;

    /** Whether the long line turns just now. */
    static boolean wheels(int t) {
        return t >= WHEEL * ShowMusic.GALOP_BAR && t < (WHEEL + WHEELS) * ShowMusic.GALOP_BAR;
    }

    /** The long line: it comes near and goes back again, and in the second half it turns about its middle like a windmill. */
    private static Spot line(int i, int t, Spot middle) {
        double bars = (double) t / ShowMusic.GALOP_BAR;
        double ahead = 0;
        for (int from : new int[]{2, 12}) {
            ahead += 1.9 * (smooth(bars - from) - smooth(bars - from - 1));
        }
        if (i >= Troupe.CHICK) {
            return at(middle, 0, i == Troupe.CHICK ? 2.8 + ahead : ahead, 0);
        }
        double turn = Math.PI * smooth((bars - WHEEL) / WHEELS);
        return at(middle, LINE[i] * Math.cos(turn), ahead + LINE[i] * Math.sin(turn), 0);
    }

    // ---- what --------------------------------------------------------------------------------------------------------------------

    private static final DanceFigure STILL = DanceFigure.still();
    /** A small hop on every one of a waltz. */
    private static final DanceFigure ONES = DanceFigure.hopsAt(0.2, 0, 20);

    private static final List<DanceFigure> STEPS = List.of(
            DanceFigure.stepTouch(0.32).and(ONES),
            DanceFigure.hopSide(0.3, 0.27),
            DanceFigure.spin(1).and(ONES),
            DanceFigure.behind(28, 0.1),
            DanceFigure.hopsAt(0.38, 0).and(DanceFigure.nod(-16, 1)),
            DanceFigure.hopsAt(0.38, 0).and(DanceFigure.spin(-1)),
            DanceFigure.boxStep(0.32).and(ONES),
            DanceFigure.windUp(28, 0.12, 0.36));

    private static final List<DanceFigure> ROUNDS = List.of(
            ONES, ONES, ONES,
            DanceFigure.hopsAt(0.3, 20), DanceFigure.hopsAt(0.3, 20).and(DanceFigure.nod(18, 1)),
            DanceFigure.spin(1).and(ONES),
            ONES, ONES, ONES,
            DanceFigure.hopsAt(0.34, 20),
            DanceFigure.spin(-1).and(ONES),
            DanceFigure.windUp(24, 0.1, 0.38));

    /** What the guest does in the middle: most of it on its hind legs, when it has such. */
    private static final List<DanceFigure> GUESTS = List.of(
            DanceFigure.turn(0, 180).with(Act.REAR), DanceFigure.turn(180, 360).with(Act.REAR), DanceFigure.sway(0.3, 26).with(Act.REAR, 0, 3),
            DanceFigure.stepTouch(0.3).and(DanceFigure.nod(18, 1)), DanceFigure.hopsAt(0.3, 0, 20),
            DanceFigure.spin(1).with(Act.REAR),
            DanceFigure.turn(0, -180).with(Act.REAR), DanceFigure.turn(-180, -360).with(Act.REAR), DanceFigure.sway(0.3, 26).with(Act.REAR, 0, 3),
            DanceFigure.hopSide(0.3, 0.26), DanceFigure.spin(-1).with(Act.REAR),
            DanceFigure.hopsAt(0.34, 30).with(Act.REAR));

    private static final DanceFigure KICK = DanceFigure.hops(0.2, 10).and(DanceFigure.waddle(14, 0.06, 1));
    private static final List<DanceFigure> GALOPS = List.of(
            KICK, DanceFigure.hopSide(0.3, 0.24), KICK, KICK,
            DanceFigure.hopsAt(0.34, 0), DanceFigure.hopsAt(0.34, 0),
            DanceFigure.behind(30, 0.1), DanceFigure.spin(1).and(DanceFigure.hops(0.22, 20)),
            KICK, DanceFigure.hopSide(0.3, 0.26), ONES, ONES,
            KICK, KICK, DanceFigure.hopsAt(0.36, 0), DanceFigure.spin(2).and(DanceFigure.hopsAt(0.38, 30)));

    private static final List<DanceFigure> BOWS = List.of(STILL, DanceFigure.bow(48), DanceFigure.hopsAt(0.3, 2, 22), DanceFigure.bow(48));

    /** Those who look on sway, and jump for joy. */
    private static final List<DanceFigure> LOOK_ON = List.of(DanceFigure.sway(0.12, 12), DanceFigure.sway(0.12, 12).and(DanceFigure.hopsAt(0.2, 20)),
            DanceFigure.sway(0.12, 12), DanceFigure.hops(0.24, 20));

    /** What {@code i} does in this bar. */
    static DanceFigure figure(int i, Part part, int bar) {
        boolean guest = i == Troupe.GUEST;
        List<DanceFigure> all = switch (part) {
            case STEP -> STEPS;
            case ROUND -> guest ? GUESTS : ROUNDS;
            case SOLO -> LOOK_ON;
            case GALOP -> guest && bar % 4 == 3 ? List.of(KICK.with(Act.REAR)) : GALOPS;
            case BOW -> guest && bar == 2 ? List.of(DanceFigure.sway(0.05, 14).with(Act.REAR, 0, 3)) : BOWS;
            case DRUMS -> List.of(STILL, guest ? STILL.with(Act.REAR, 1, 4) : DanceFigure.hopsAt(0.36, 20));
            case ENTRY, AWAY -> List.of(i < 2 || i == Troupe.CHICK ? DanceFigure.hopsAt(0.22, 0, 20) : STILL);
        };
        return all.get(bar % all.size());
    }

    /** How much later than the music {@code i} does it (ticks): in step, in a wave down the line; and a chick is always late. */
    static int late(int i, Part part, int bar) {
        if (i == Troupe.CHICK) {
            return part == Part.BOW || part == Part.SOLO ? 14 : 10;
        }
        if (part == Part.STEP && (bar == 4 || bar == 5)) {
            int place = i < 4 ? 2 * i : 2 * (i - 4) + 1;
            return 4 * (bar == 4 ? place : Troupe.DANCERS - 1 - place);
        }
        if (part == Part.GALOP && (bar == 4 || bar == 5 || bar == 14) && i < Troupe.CHICK) {
            double out = Math.abs(LINE[i]);
            return (int) Math.round(bar == 5 ? (6.2 - out) * 3 : out * 3);
        }
        return 0;
    }
}
