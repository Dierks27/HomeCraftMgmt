package com.dierks.homecraft.football;

import java.util.List;

/**
 * One play of a real football game on the tape: what the feed makes of the internet's answer, and all the choreographer
 * ever sees. Pure: no Minecraft, no network.
 *
 * <p>Places along the field are yards from the <b>home</b> team's goal line, 0 to 100; the end zones are -10 to 0 and 100 to
 * 110. The home team always attacks toward 100, the away team toward 0.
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
 */
public record Play(String id, int quarter, String clock, Side offense, Kind kind, double x0, double xc, double x1, int side,
                   int down, int togo, boolean good, Side td, boolean safety, boolean turnover, Side recovered, Extra xp,
                   List<String> who, String text, int homeScore, int awayScore) {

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
    }
}
