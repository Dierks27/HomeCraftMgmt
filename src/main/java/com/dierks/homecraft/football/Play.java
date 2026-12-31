package com.dierks.homecraft.football;

import java.util.List;

/**
 * One play of a real football game on the tape: what the feed makes of the internet's answer, and all the choreographer
 * ever sees. Pure: no Minecraft, no network.
 *
 * <p>Places along the field are yards from the <b>home</b> team's goal line, 0 to 100; the end zones are -10 to 0 and 100 to
 * 110. The home team always attacks toward 100, the away team toward 0.
 *
 * <p>A play without players in it (a timeout, the end of a quarter) lies where the ball lay before it, with the team that had
 * it: NaN and NONE only when nothing was played yet.
 *
 * <p>What the feed puts in, where it could be read in two ways:
 * <ul>
 *   <li>A touchdown ends inside the end zone (x1 past 100 or below 0), a safety inside the offense's own; so does a kick
 *       that is a touchback.</li>
 *   <li>FUMBLE is a play from the line of scrimmage whose ball came loose, whoever got it: xc is where it came loose, x1
 *       where it ended after the recovery and any run with it. {@code who} is runner or passer, then the catcher when there
 *       was one, and last who picked it up (only when {@link #recovered} is known). The text says "sacked" or " pass ".</li>
 *   <li>INTERCEPTION: xc is where it was picked off, x1 where that run ended; {@code who} is passer, who caught it.</li>
 *   <li>PUNT and KICKOFF: xc is where it came down, x1 the end of the return; the text says fair catch, downed, out of
 *       bounds, muffs, onside, BLOCKED, touchback. {@code recovered} is who had it at the end, usually the receivers. A
 *       BLOCKED punt has no xc.</li>
 *   <li>FIELD_GOAL: x0 is the line of scrimmage, xc NaN, x1 the goal posts (100 or 0 and 10 more), or for a blocked one
 *       where it was picked up.</li>
 *   <li>A flag after the play is not in x1: the runner is stopped where he was stopped, the next play starts elsewhere.
 *       PENALTY is a play that did not count: only the walk from x0 to x1.</li>
 * </ul>
 *
 * @param id        the feed's own, the only way to find a play again (never by its place in the list)
 * @param quarter   1 to 4, 5 and more in overtime
 * @param clock     what the clock says, "12:34"
 * @param offense   who has the ball; on kicks the kicking team
 * @param x0        where it was snapped or kicked from
 * @param xc        where a pass was caught, picked off or fell, where a kick came down; {@link Double#NaN} when nothing did
 * @param x1        where the ball ended up
 * @param side      -1 left, 0 middle, 1 right, as the offense sees it
 * @param down      1 to 4, or 0 when there is none to show
 * @param togo      yards to the first down, 0 when there is none
 * @param good      a field goal made (true) or missed
 * @param td        the team that scored a touchdown, or {@link Side#NONE}
 * @param recovered who had a loose or kicked ball at the end when that is known, or {@link Side#NONE}
 * @param who       short names in the order they touch the ball: passer, catcher; or the runner; or the kicker, the returner
 * @param text      one readable line
 * @param homeScore after the play
 * @param awayScore after the play
 * @param facts     what the sentence tells beyond all this, never null
 */
public record Play(String id, int quarter, String clock, Side offense, Kind kind, double x0, double xc, double x1, int side,
                   int down, int togo, boolean good, Side td, boolean safety, boolean turnover, Side recovered, Extra xp,
                   List<String> who, String text, int homeScore, int awayScore, Facts facts) {

    public enum Side {
        HOME, AWAY, NONE;

        public Side other() {
            return this == HOME ? AWAY : this == AWAY ? HOME : NONE;
        }

        /** The way it attacks along the field: 1 toward 100, -1 toward 0. */
        public int way() {
            return this == AWAY ? -1 : 1;
        }
    }

    public enum Kind {
        RUN, PASS, INCOMPLETE, SACK, INTERCEPTION, FUMBLE, PUNT, KICKOFF, FIELD_GOAL, KNEEL, SPIKE, PENALTY, TIMEOUT, PERIOD,
        END, NOTE;

        /** Do the players line up and move for it? The others are a line of text. */
        public boolean acted() {
            return ordinal() <= SPIKE.ordinal();
        }
    }

    /** What followed a touchdown, shown as a little scene of its own. */
    public enum Extra {
        GOOD, MISS, TWO, TWO_MISS, NONE
    }

    public Play {
        who = List.copyOf(who);
        facts = facts == null ? Facts.NONE : facts;
    }

    /** A play nobody read out of a sentence. */
    public Play(String id, int quarter, String clock, Side offense, Kind kind, double x0, double xc, double x1, int side, int down,
                int togo, boolean good, Side td, boolean safety, boolean turnover, Side recovered, Extra xp, List<String> who,
                String text, int homeScore, int awayScore) {
        this(id, quarter, clock, offense, kind, x0, xc, x1, side, down, togo, good, td, safety, turnover, recovered, xp, who, text,
                homeScore, awayScore, Facts.NONE);
    }

    public Play with(Facts other) {
        return new Play(id, quarter, clock, offense, kind, x0, xc, x1, side, down, togo, good, td, safety, turnover, recovered, xp, who,
                text, homeScore, awayScore, other);
    }

    /** Whoever runs with it is the quarterback: nobody hands him the ball. */
    public boolean keeper() {
        return facts.keeps();
    }

    /** A defender shoved the last man with the ball over the side line; otherwise he ran out by himself. */
    public boolean pushed() {
        return facts.out() == Facts.Out.PUSHED;
    }
}
