package com.dierks.homecraft.football.feed;

/** One line of the list of games. The scores are only for a game that is on: naming a finished one's would spoil it. */
public record Game(String id, long kickoff, Tape.State state, String detail, Team home, Team away, int quarter, String clock,
                   int homeScore, int awayScore) {

    /** "Bengals at Colts" */
    public String title() {
        return away.name() + " at " + home.name();
    }
}
