package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;

/**
 * A play one may want to go to, as a line or a button.
 *
 * @param play    its id, for {@link Deck#from}
 * @param offense who had the ball
 * @param td      the team that scored a touchdown, or {@link Play.Side#NONE}
 * @param words   "touchdown, Chase 13 yards": no team, no score
 * @param score   it brought points
 * @param seen    it was on the screen, or is behind what is on; what is not may spoil something
 */
public record Mark(String play, int quarter, String clock, Play.Kind kind, Play.Side offense, Play.Side td, String words, boolean score, boolean seen) {

    /** "Q2 7:56 field goal, 31 yards" */
    public String line() {
        return when() + " " + words;
    }

    /** "Q2 7:56" */
    public String when() {
        return (quarter <= 4 ? "Q" + quarter : quarter == 5 ? "OT" : "OT" + (quarter - 4)) + " " + clock;
    }
}
