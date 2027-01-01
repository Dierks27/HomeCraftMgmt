package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.sound.Hank;
import com.dierks.homecraft.football.tv.Deck.By;

/** Which plays of a game are the big ones, what they are called in a few words, and where the buttons of {@link Deck} lead. Pure. */
final class Marks {

    /** From so many yards on it is a big play; a kickoff, brought back some twenty yards every time, only from so many. */
    private static final double FAR = 20;
    private static final double VERY_FAR = 40;
    /** A stop on fourth down is shown again only in the last minutes, and when one score can still turn it. */
    private static final int LATE = 5 * 60;
    private static final int CLOSE = 8;

    private Marks() {
    }

    /** Did it bring points? */
    static boolean scores(Play p) {
        return p.kind().acted() && (p.td() != Side.NONE || p.safety() || p.kind() == Kind.FIELD_GOAL && p.good());
    }

    /** Points, the ball lost, a blocked kick, a stop on fourth down, a long way. */
    static boolean big(Tape t, int i) {
        Play p = t.plays().get(i);
        return p.kind().acted() && (scores(p) || turns(p) || p.facts().blocked() || Hank.downs(p)
                || Hank.gain(p) >= (p.kind() == Kind.KICKOFF ? VERY_FAR : FAR) && !Hank.flagged(t, p));
    }

    /** Is it so big that they would show it once more by themselves? Seldom. */
    static boolean huge(Tape t, int i) {
        Play p = t.plays().get(i);
        return p.kind().acted() && (p.td() != Side.NONE || p.safety() || turns(p) || p.facts().blocked()
                || Hank.downs(p) && (p.quarter() > 4 || p.quarter() == 4 && Hank.seconds(p) <= LATE) && Hank.gap(p) <= CLOSE
                || Hank.gain(p) >= VERY_FAR && !Hank.flagged(t, p));
    }

    private static boolean turns(Play p) {
        return p.turnover() && !Hank.downs(p) || p.kind() == Kind.INTERCEPTION;
    }

    static Mark mark(Tape t, int i, boolean seen) {
        Play p = t.plays().get(i);
        return new Mark(p.id(), p.quarter(), p.clock(), p.kind(), p.offense(), words(p), scores(p), seen);
    }

    /** "touchdown, Chase 13 yards": what it was, who had the ball at the end, how far. */
    static String words(Play p) {
        String who = p.who().isEmpty() ? "" : p.who().getLast();
        int beyond = (int) Math.round(Math.max(0, Math.max(-p.x1(), p.x1() - 100)));
        int yards = (int) Math.round(Hank.gain(p)) - (p.td() != Side.NONE ? beyond : 0);
        if (p.safety()) {
            return "safety";
        }
        if (p.td() != Side.NONE) {
            String how = p.kind() == Kind.INTERCEPTION ? " after an interception" : p.facts().blocked() ? " after a blocked kick"
                    : p.kind() == Kind.FUMBLE ? " after a fumble" : p.kind() == Kind.KICKOFF ? " on a kickoff" : p.kind() == Kind.PUNT ? " on a punt" : "";
            return "touchdown" + how + far(who, yards);
        }
        if (p.facts().blocked()) {
            return p.kind() == Kind.FIELD_GOAL ? "field goal blocked" : "punt blocked";
        }
        return switch (p.kind()) {
            case FIELD_GOAL -> {
                int from = (int) Math.round((p.offense() == Side.AWAY ? p.x0() : 100 - p.x0()) + 18); // the end zone, and eight back to the holder
                yield (p.good() ? "field goal, " : "missed field goal, ") + from + " yards";
            }
            case INTERCEPTION -> "interception" + (p.who().size() < 2 ? "" : ", " + who);
            case FUMBLE -> p.turnover() ? "fumble lost" : "fumble";
            case KICKOFF -> p.turnover() ? "kickoff lost" : yards > 0 ? "kickoff brought back" + far(who, yards) : "kickoff";
            case PUNT -> p.turnover() ? "punt lost" : yards > 0 ? "punt brought back" + far(who, yards) : "punt";
            case RUN, PASS, KNEEL -> (Hank.downs(p) ? "stopped on fourth down" : p.kind() == Kind.PASS ? "pass" : p.kind() == Kind.RUN ? "run" : "kneel") + far(who, yards);
            case INCOMPLETE -> Hank.downs(p) ? "stopped on fourth down" : "incomplete pass";
            case SACK -> Hank.downs(p) ? "stopped on fourth down" : "sack";
            case SPIKE -> "spike";
            case PENALTY -> "flag";
            case TIMEOUT -> "timeout";
            case PERIOD -> "end of the quarter";
            case END, NOTE -> "";
        };
    }

    private static String far(String who, int yards) {
        return who.isEmpty() && yards <= 0 ? "" : "," + (who.isEmpty() ? "" : " " + who) + (yards <= 0 ? "" : " " + yards + (yards == 1 ? " yard" : " yards"));
    }

    // ---- where the buttons lead --------------------------------------------------------------------------------------

    /** Seconds of the game's clock since the kickoff. */
    static int elapsed(Play p) {
        int long_ = p.quarter() <= 4 ? 900 : 600;
        int before = p.quarter() <= 4 ? (p.quarter() - 1) * 900 : 3600 + (p.quarter() - 5) * 600;
        return before + Math.max(0, long_ - Hank.seconds(p));
    }

    /**
     * The play to go back to.
     *
     * @param at   the play that is on, or was on last
     * @param done it was seen to its end: that one itself may be meant
     * @param went he went to this big play last, now he means the one before it; -1 for none
     * @return its place on the tape, or -1
     */
    static int back(Tape t, int at, boolean done, int went, By by, int minutes) {
        int from = Math.min(at, t.plays().size() - 1);
        int last = done ? from : from - 1;
        return switch (by) {
            case START -> next(t, 0, from, by);
            case PLAY -> before(t, last, by, -1);
            case SCORE, BIG -> before(t, last, by, went);
            case MINUTES -> {
                if (from < 0) {
                    yield -1;
                }
                int to = elapsed(t.plays().get(from)) - minutes * 60;
                int i = 0;
                while (i < from && (!t.plays().get(i).kind().acted() || elapsed(t.plays().get(i)) < to)) {
                    i++;
                }
                yield i < from ? i : before(t, last, By.PLAY, -1);
            }
            case QUARTER -> {
                int first = first(t, from);
                int now = before(t, from, By.PLAY, -1);
                // its first play is on: the quarter before is meant
                yield first < 0 ? -1 : first < now || first == now && done ? first : first(t, before(t, first - 1, By.PLAY, -1));
            }
        };
    }

    /** The play to go on to, later than the one that is on; -1 when there is none yet. */
    static int forward(Tape t, int at, By by, int minutes) {
        int size = t.plays().size();
        return switch (by) {
            case PLAY, SCORE, BIG -> next(t, at + 1, size - 1, by);
            case START -> -1;
            case MINUTES -> {
                int to = at < 0 ? minutes * 60 : elapsed(t.plays().get(at)) + minutes * 60;
                int i = at + 1;
                while (i < size && (!t.plays().get(i).kind().acted() || elapsed(t.plays().get(i)) < to)) {
                    i++;
                }
                yield i < size ? i : -1;
            }
            case QUARTER -> {
                int i = Math.max(0, at);
                int q = size == 0 ? 0 : t.plays().get(i).quarter();
                while (i < size && (!t.plays().get(i).kind().acted() || t.plays().get(i).quarter() == q)) {
                    i++;
                }
                yield i < size ? i : -1;
            }
        };
    }

    /** The first play with players in it of the quarter that one is in. */
    private static int first(Tape t, int i) {
        for (int j = 0; i >= 0 && j <= i; j++) {
            if (t.plays().get(j).kind().acted() && t.plays().get(j).quarter() == t.plays().get(i).quarter()) {
                return j;
            }
        }
        return -1;
    }

    private static boolean is(Tape t, int i, By by) {
        return by == By.BIG ? big(t, i) : by == By.SCORE ? scores(t.plays().get(i)) : t.plays().get(i).kind().acted();
    }

    private static int before(Tape t, int last, By by, int went) {
        for (int i = last; i >= 0; i--) {
            if (is(t, i, by) && i != went) {
                return i;
            }
        }
        return -1;
    }

    private static int next(Tape t, int first, int last, By by) {
        for (int i = first; i <= last; i++) {
            if (is(t, i, by)) {
                return i;
            }
        }
        return -1;
    }
}
