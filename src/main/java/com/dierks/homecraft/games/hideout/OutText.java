package com.dierks.homecraft.games.hideout;

import java.util.List;

/** Hide and Seek outside's own words, short and kind; the round's are the Clubhouse's (HideText). */
public final class OutText {

    public static final String NAME = "Hide and Seek Outside";

    static final List<String> RULES = List.of("One looks, everybody else hides.",
            "The looker counts with eyes covered.", "The shimmering wall is the edge.",
            "Click on somebody (or get close) to find them.", "Found? Then help look!",
            "F shows who is found, and the way back.");

    static final String PUT_BACK = "&eThe game is in here!";
    static final String NOT_NOW = "&eFirst we play!";
    static final String OUT = "&eYou're out of this round. You're in the next one!";
    static final String SAFE = "&aBack to a good spot!";
    static final String ONE_AT_A_TIME = "somebody is playing - you're next";
    static final String WRONG_WORLD = "Hide and Seek Outside is played at home, in the normal world.";
    static final String NOT_YOURS = "This is somebody else's land. Play where you may build.";
    static final String ALONE = "&7Somebody needs to hide: take a helper, or ask a friend to come.";
    static final String FAR = "&eHide and Seek begins: &fcome to ";

    static final String COME = "&eCome and play!";
    static final String CHOOSING = "&dHide and Seek&7, in a moment...";
    static final String STILL = "&eStand still a moment!";
    static final String BACK = "&aBack where you began!";
    static final String SOON = "&7Look a little longer first!";
    static final String RUN = "&eRun and hide!";
    /** For whoever looked, when somebody is still hidden at the end. */
    static final String LOOK_THERE = "&dLook where they hid!";
    static final String FOLLOW = "&7Follow the sparkles!";

    /** Behind the clock, once the looking may end: the key that opens the screen with the horn. */
    static final String KEY = "  &d[F] Come out!";

    private OutText() {
    }

    /** On the big button, while somebody of the group isn't near. */
    public static String waiting(String who) {
        return "&eWaiting for " + who;
    }
}
