package com.dierks.homecraft.games.clubhouse;

import java.util.List;

/**
 * Hide and Seek's words (0.61.0). Short and kind: a four-year-old hears the sounds and sees the sparkles, and a grown-up
 * reads these. Nothing here is a game of chance's, and nobody is ever told they lost: the hiders "win", the seeker
 * "found everyone".
 */
final class HideText {

    static final String NAME = "Hide and Seek";

    static final List<String> RULES = List.of("One looks, everyone else hides.",
            "The looker counts with eyes covered.", "Tap a curtain or a door: it opens.",
            "Tap someone (or get close) to find them.",
            "Found? Help look, or sit and watch.");

    // ---- the count ----
    static final String COVER = "&eCover your eyes!";
    static final String COUNTING = "&7Counting...";
    static final String HIDE = "&aHide!";
    static final String HIDE_SMALL = "&7Quick, find a spot!";
    static final String READY = "&6Ready or not!";
    static final String READY_SMALL = "&7Here I come!";
    static final String GO_FIND = "&aGo find them!";

    // ---- the seeking ----
    static final String FOUND_YOU = "&dFound you!";
    static final String HELP_NOW = "&7Now help find the others!";
    static final String WATCH_NOW = "&7Now sit and watch!";
    static final String WATCH_TITLE = "&dYou were found!";
    static final String WATCH_HERE = "&eWatch from here!";
    static final String NEW_SEEKER = "&eYou look now!";
    static final String PUT_BACK = "&eThe game is in here!";

    // ---- the end ----
    static final String ALL_FOUND = "&6Everyone found!";
    static final String HIDERS_WIN = "&aThe hiders win!";
    static final String HIDERS_WIN_SMALL = "&7Look where they hid!";
    /** For someone found who sat out: nobody hidden is found any more, and they didn't win. */
    static final String ROUND_OVER = "&eAll done!";
    static final String STOPPED = "&7Hide and Seek stopped.";

    // ---- the post and the screen ----
    static final String NOT_HERE = "Hide and Seek is played in the Clubhouse's Party Room.";
    static final String NO_ROOM = "Hide and Seek needs the Clubhouse's Party Room.";
    static final String POST_LABEL = "&dHide and Seek";

    private HideText() {
    }

    /** "Lilah found Pip!" (an NPC's name already tagged). */
    static String found(String finder, String hider) {
        return "&a" + finder + " &7found &a" + hider + "&7!";
    }

    /** "You found Pip!" */
    static String youFound(String hider) {
        return "&dYou found " + hider + "!";
    }

    /** "Well done, Lilah!" */
    static String wellDone(String seeker) {
        return "&7Well done, " + seeker + "!";
    }

    /** The action bar while the hiders hide: "Hide! 12". */
    static String hideBar(int seconds) {
        return "&aHide! &f" + seconds;
    }

    /** The action bar while looking: a little face for everybody who hid, green once found, and the time left. */
    static String seekBar(int found, int all, String left) {
        return "&a" + "\u263a ".repeat(found) + "&8" + "\u263a ".repeat(Math.max(0, all - found)) + "&7" + left;
    }

    static final String CALLED = "&dCome out, come out!";
    static final String HERE_I_AM = "&dHere I am!";
    /** The Clubhouse kit's horn (for whoever looks) and bell (for whoever hides from a helper), once the looking may end. */
    static final String KIT_CALL = "&dCome out, come out!";
    static final String KIT_HERE = "&dHere I am!";

    /** "Pip is looking!" for an NPC seeker. */
    static String npcLooks(String npc) {
        return "&e" + npc + " &7is the looker!";
    }

    /** "Lilah is the looker!" */
    static String looks(String who) {
        return "&e" + who + " &7is the looker!";
    }
}
