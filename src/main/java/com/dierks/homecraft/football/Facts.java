package com.dierks.homecraft.football;

import com.dierks.homecraft.football.Play.Side;

import java.util.List;

/**
 * What the scorers' sentence says about a play beyond its numbers, read once by the feed from the part that is about the play
 * itself: up to a flag, up to the word touchdown, up to the try. Pure.
 *
 * @param action    that part, readable; empty when nobody read a sentence ({@link #NONE}, a play made up by hand)
 * @param out       how it went over the sideline at the very end, if it did
 * @param blocked   a kick that was blocked (not a flag with "block" in its name)
 * @param keeps     the quarterback runs with it himself: nobody is handed the ball
 * @param scrambles he wanted to throw first
 * @param men       the men of {@link Play#who} in the same order, as they were written, and whose they are
 * @param stoppers  who made the tackle or the sack, broke up the pass, pushed him out; the first did most of it. May be empty
 * @param snapper   who snapped a kick, or null
 * @param holder    who held it, or null
 */
public record Facts(String action, Out out, boolean blocked, boolean keeps, boolean scrambles, List<Named> men, List<Named> stoppers,
                    Named snapper, Named holder) {

    public static final Facts NONE = new Facts("", Out.NO, false, false, false, List.of(), List.of(), null, null);

    public enum Out {
        NO,
        /** He stepped over the line by himself. */
        RAN,
        /** A defender shoved him over it. */
        PUSHED,
        /** Nobody had it: a kick or a loose ball that rolled out. */
        BALL
    }

    /** A man as the scorers write him, "J.Burrow", and his team. */
    public record Named(String name, Side side) {
    }

    public Facts {
        men = List.copyOf(men);
        stoppers = List.copyOf(stoppers);
    }

    /** With only what a play made up by hand may want to say. */
    public static Facts of(Out out, boolean keeps) {
        return new Facts("", out, false, keeps, false, List.of(), List.of(), null, null);
    }

    public Facts keeping(boolean himself) {
        return himself == keeps ? this : new Facts(action, out, blocked, himself, scrambles, men, stoppers, snapper, holder);
    }
}
