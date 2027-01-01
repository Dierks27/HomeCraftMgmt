package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.feed.Team;

/**
 * All that a game's button on the remote may know: who plays, when, and how far it was watched. No score, no winner, and not
 * the feed's own words either, for "Final/OT" tells that it was close.
 *
 * @param quarter of a game that is on: how many quarters have begun, 4 at most; an overtime is not told
 * @param seen    how far it was watched
 */
public record Tile(String id, Team away, Team home, long kickoff, When when, int quarter, Seen.Stop seen) {

    public enum When {
        LIVE, SOON, REPLAY,
        /** Put off or called off. */
        OFF
    }

    /** "Bengals at Colts" */
    public String title() {
        return away.name() + " at " + home.name();
    }

    /** Was some of it watched, and not all? */
    public boolean begun() {
        return !seen.play().isEmpty();
    }
}
