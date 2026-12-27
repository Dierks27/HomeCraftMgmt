package com.dierks.homecraft.football.show;

/**
 * Something that happens at a moment of a {@link Show}: for sounds, titles and sparks later.
 *
 * @param t    seconds from the beginning of the show
 * @param man  whose doing it is, 0 to 21, or -1
 * @param x    where, along the field
 * @param z    where, across it
 */
public record Cue(double t, What what, int man, double x, double z) {

    public enum What {
        /** Everybody is somewhere else from this moment on: put them there, don't glide. */
        CUT,
        /** An official throws the ball to where the next play begins. */
        TOSS,
        SNAP, HANDOFF, THROW, CATCH, INCOMPLETE, INTERCEPTION, KICK, BLOCKED, FUMBLE, RECOVERY, TACKLE, SACK, OUT_OF_BOUNDS,
        TOUCHBACK, FAIR_CATCH,
        /** The ball is over the goal line in the right hands. */
        TOUCHDOWN,
        SAFETY,
        /** A kick between the posts, or two extra points made. */
        GOOD,
        /** A kick past them, or two extra points missed. */
        NO_GOOD,
        /** The play is over: now the score may change. */
        WHISTLE
    }
}
