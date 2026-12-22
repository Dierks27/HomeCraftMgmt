package com.dierks.homecraft.gui.games.snow;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.snow.SnowLobby;
import com.dierks.homecraft.gui.MenuStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the Snowball Fight's setup screen puts its pictures, and what each one says (0.62.0; pure, so the tests read it
 * with no server: the screen itself makes items when it is drawn). 54 slots, a row a choice:
 *
 * <pre>
 *  row 0   4 the game's own picture (a snowball); 0.66.0: 0-2 how clever the helpers are (a turtle, two rabbits,
 *          three foxes: the same pictures as Hide and Seek's)
 *  row 1   how:       9 the label, 11 everyone for themselves (snowballs), 13 red against green (a banner),
 *                     15 my side red (red wool), 16 my side green (green wool) - the sides only for red against green
 *  row 2   how long: 18 the clock, 20 two minutes, 22 three, 24 five (the clock's number is the minutes)
 *  row 3   who:      27 the label, 28-32 everyone in (tap your own to leave), 33-35 the helpers (tap + for one more)
 *  row 4   36-44 one big button: Join (your head in its middle), or Go (green), or not yet (yellow)
 *  row 5   48 How to play, 49 All done
 * </pre>
 *
 * Every choice is a picture; the chosen one glints. A grown-up reads the names; a child sees the snowballs, the red and
 * green, the clock's number, the faces, and the big green button.
 */
public final class SnowLayout {

    public static final int SIZE = 54;
    public static final int HEADER = 4;
    /** 0.66.0: how clever the NPC helpers are, Easy to Hard, left of the header (as on Hide and Seek's screen). */
    public static final int[] SKILLS = {0, 1, 2};
    public static final int HOW_LABEL = 9;
    public static final int EVERYONE = 11;
    public static final int TEAMS = 13;
    public static final int MY_RED = 15;
    public static final int MY_GREEN = 16;
    public static final int TIME_LABEL = 18;
    /** The lengths' slots, in the order of {@link SnowLobby#MINUTES}. */
    public static final int[] TIMES = {20, 22, 24};
    public static final int WHO_LABEL = 27;
    public static final int[] PLAYERS = {28, 29, 30, 31, 32};
    public static final int[] HELPERS = {33, 34, 35};
    public static final int BIG_FROM = 36;
    public static final int BIG_TO = 44;
    public static final int BIG_MIDDLE = 40;
    /** While a round is on: the scores and the clock. */
    public static final int SCORES = 13;
    public static final int CLOCK = 22;

    private SnowLayout() {
    }

    /** The screen's title, in the house style. */
    public static String title() {
        return MenuStyle.title("Snowball Fight");
    }

    /** The slot of skill level {@code s}. */
    public static int skillSlot(SkillLevel s) {
        return SKILLS[s.ordinal()];
    }

    /** What a level does in the Snowball Fight, for the grown-up who hovers (short lines). */
    public static List<String> skillLore(SkillLevel s) {
        return switch (s) {
            case EASY -> List.of("&7Helpers throw now and then", "&7and often miss.");
            case NORMAL -> List.of("&7Helpers aim better, throw", "&7on the run and keep moving.");
            case HARD -> List.of("&7Helpers lead their throws,", "&7dodge yours and rarely miss.");
        };
    }

    /** The slot of length {@code minutes}, or -1. */
    public static int timeSlot(int minutes) {
        int i = SnowLobby.MINUTES.indexOf(minutes);
        return i < 0 ? -1 : TIMES[i];
    }

    /** A way to play's name. */
    public static String modeName(SnowLobby.Mode m) {
        return switch (m) {
            case EVERYONE -> "&bEveryone for themselves";
            case TEAMS -> "&cRed &7against &aGreen";
        };
    }

    /** A length's name. */
    public static String timeName(int minutes) {
        return "&e" + minutes + " minutes";
    }

    /**
     * What each helper place shows (pure): {@code "npc"} for a helper who is in (tap: one fewer), {@code "add"} for the
     * first empty place (tap: one more), {@code ""} for the rest; none at all when helpers can't play.
     */
    public static List<String> helperPlaces(int helpers, int max, boolean welcome) {
        List<String> out = new ArrayList<>();
        int places = Math.min(HELPERS.length, Math.max(0, max));
        for (int n = 0; n < HELPERS.length; n++) {
            if (!welcome || n >= places) {
                out.add("");
            } else if (n < helpers) {
                out.add("npc");
            } else if (n == helpers) {
                out.add("add");
            } else {
                out.add("");
            }
        }
        return out;
    }
}
