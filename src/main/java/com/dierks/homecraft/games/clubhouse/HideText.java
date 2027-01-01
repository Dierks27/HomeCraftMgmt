package com.dierks.homecraft.games.clubhouse;

import java.util.List;

/**
 * Hide and Seek's words (0.61.0). Short and kind: a four-year-old hears the sounds and sees the sparkles, and a grown-up
 * reads these. Nothing here is a game of chance's, and nobody is ever told they lost: the hiders "win", the seeker
 * "found everyone".
 */
public final class HideText {

    public static final String NAME = "Hide and Seek";

    public static final List<String> RULES = List.of("One looks, everyone else hides.",
            "The looker counts with eyes covered.", "Tap a curtain or a door: it opens.",
            "Tap someone (or get close) to find them.",
            "Found? Help look, or sit and watch.");

    // ---- the count ----
    public static final String COVER = "&eCover your eyes!";
    public static final String COUNTING = "&7Counting...";
    public static final String HIDE = "&aHide!";
    public static final String HIDE_SMALL = "&7Quick, find a spot!";
    public static final String READY = "&6Ready or not!";
    public static final String READY_SMALL = "&7Here I come!";
    public static final String GO_FIND = "&aGo find them!";

    // ---- the seeking ----
    public static final String FOUND_YOU = "&dFound you!";
    public static final String HELP_NOW = "&7Now help find the others!";
    public static final String WATCH_NOW = "&7Now sit and watch!";
    public static final String WATCH_TITLE = "&dYou were found!";
    public static final String WATCH_HERE = "&eWatch from here!";
    public static final String NEW_SEEKER = "&eYou look now!";
    public static final String PUT_BACK = "&eThe game is in here!";

    // ---- the end ----
    public static final String ALL_FOUND = "&6Everyone found!";
    public static final String HIDERS_WIN = "&aThe hiders win!";
    public static final String HIDERS_WIN_SMALL = "&7Look where they hid!";
    /** For someone found who sat out: nobody hidden is found any more, and they didn't win. */
    public static final String ROUND_OVER = "&eAll done!";
    public static final String STOPPED = "&7Hide and Seek stopped.";

    // ---- the post and the screen ----
    public static final String NOT_HERE = "Hide and Seek is played in the Clubhouse's Party Room.";
    public static final String NO_ROOM = "Hide and Seek needs the Clubhouse's Party Room.";
    public static final String POST_LABEL = "&dHide and Seek";

    private HideText() {
    }

    /** "Anna found Pip!" (an NPC's name already tagged). */
    public static String found(String finder, String hider) {
        return "&a" + finder + " &7found &a" + hider + "&7!";
    }

    /** "You found Pip!" */
    public static String youFound(String hider) {
        return "&dYou found " + hider + "!";
    }

    /** "Well done, Anna!" */
    public static String wellDone(String seeker) {
        return "&7Well done, " + seeker + "!";
    }

    /** The action bar while the hiders hide: "Hide! 12". */
    public static String hideBar(int seconds) {
        return "&aHide! &f" + seconds;
    }

    /** The action bar while looking: a bright face for everybody who hid, green and full once found, and the time left. */
    public static String seekBar(int found, int all, String left) {
        return "&a&l" + "\u263b ".repeat(found) + "&e&l" + "\u263a ".repeat(Math.max(0, all - found)) + "&f" + left;
    }

    public static final String CALLED = "&dCome out, come out!";
    public static final String HERE_I_AM = "&dHere I am!";
    /** The Clubhouse kit's horn (for whoever looks) and bell (for whoever hides from a helper), once the looking may end. */
    public static final String KIT_CALL = "&dCome out, come out!";
    public static final String KIT_HERE = "&dHere I am!";

    /** "Pip is looking!" for an NPC seeker. */
    public static String npcLooks(String npc) {
        return "&e" + npc + " &7is the looker!";
    }

    /** "Anna is the looker!" */
    public static String looks(String who) {
        return "&e" + who + " &7is the looker!";
    }
}
