package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;

import java.util.List;

/**
 * One real game as the feed last read it: who plays, where it stands, and every play so far in order. Two tapes read from
 * the same answer are equal.
 *
 * @param kickoff   when it starts, milliseconds, 0 when that was not told
 * @param detail    the feed's own words for where it is: "7:51 - 4th Quarter", "Final/OT"
 * @param quarter   0 before the kickoff
 * @param homeMen   who of the home team has done something in this game by the page's own lists, with the number he wears, the
 *                  one who threw most first; positions only where the list tells. May be empty
 * @param homeScore as the game's page says it stands; in a replay this gives the end away, use the plays' own scores there
 */
public record Tape(String gameId, Team home, Team away, State state, long kickoff, String detail, int quarter, String clock,
                   int homeScore, int awayScore, List<Play> plays, List<Man> homeMen, List<Man> awayMen) {

    public enum State {
        /** Before the kickoff. */
        BEFORE,
        ON,
        OVER,
        /** Put off or called off: nothing to wait for. */
        OFF;

        /** @param unfinished the feed says in so many words that it is not completed: then "post" is no result */
        static State of(String state, String name, boolean unfinished) {
            String n = name == null ? "" : name;
            if (n.contains("POSTPONED") || n.contains("CANCELED") || n.contains("CANCELLED")
                    || "post".equals(state) && unfinished && (n.contains("SUSPENDED") || n.contains("ABANDONED"))) {
                return OFF;
            }
            if ("post".equals(state) && unfinished) {
                return ON;
            }
            return "in".equals(state) ? ON : "post".equals(state) ? OVER : BEFORE;
        }
    }

    public Tape {
        plays = List.copyOf(plays);
        homeMen = List.copyOf(homeMen);
        awayMen = List.copyOf(awayMen);
    }

    public Team team(Play.Side side) {
        return side == Play.Side.HOME ? home : side == Play.Side.AWAY ? away : null;
    }
}
