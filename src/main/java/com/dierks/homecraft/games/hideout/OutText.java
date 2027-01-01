package com.dierks.homecraft.games.hideout;

import java.util.List;

/** Hide and Seek outside's own words, short and kind; the round's are the Clubhouse's (HideText). */
public final class OutText {

    public static final String NAME = "Hide and Seek Outside";

    static final List<String> RULES = List.of("One looks, everybody else hides.",
            "The looker counts with eyes covered.", "The shimmering wall is the edge.",
            "Tap somebody (or get close) to find them.", "Found? Then help look!");

    static final String PUT_BACK = "&eThe game is in here!";
    static final String NOT_NOW = "&eFirst we play!";
    static final String OUT = "&7You're out of this round. You're in the next one!";
    static final String SAFE = "&aBack to a good spot!";
    static final String ONE_AT_A_TIME = "somebody is playing - you're next";
    static final String WRONG_WORLD = "Hide and Seek Outside is played at home, in the normal world.";
    static final String NOT_YOURS = "This is somebody else's land. Play where you may build.";
    static final String ALONE = "&7Somebody needs to hide: take a helper, or ask a friend to come.";
    static final String FAR = "&eToo far away for Hide and Seek: &fcome to ";

    /** Behind the clock, once the looking may end: the key that opens the screen with the horn. */
    static final String KEY = "  &d[F] Come out!";

    private OutText() {
    }

    /** "Anna is too far away." */
    static String tooFar(String who) {
        return "&7" + who + " is too far away to play this time.";
    }
}
