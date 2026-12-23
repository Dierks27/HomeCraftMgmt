package com.dierks.homecraft.gui.games.hideseek;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.clubhouse.HideArea;
import com.dierks.homecraft.games.clubhouse.HideLobby;
import com.dierks.homecraft.gui.MenuStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Where Hide and Seek's setup screen puts its pictures, and what each one says (0.61.0; pure, so the tests read it with
 * no server: the screen itself makes items when it is drawn). 54 slots, a row a choice:
 *
 * <pre>
 *  row 0   4 the game's own picture (the big eye); 0.68.0: 0-2 how clever the helpers are (a turtle, two rabbits,
 *          three foxes), 6-7 what someone found does (a spyglass: help look; a chair: sit out and watch)
 *  row 1   who looks:   10 the spyglass, 12 me (your head), 14 someone else, 16 a helper (an NPC)
 *  row 2   who plays:   18 heads, 19-22 everyone in (tap your own to leave), 23-26 the helpers (tap + for one more)
 *  row 3   where:       27 the map, 29 the Party Room (a cake), 31 and the Arcade (a jukebox), 33 everywhere (a door),
 *          35 Mouse Town (the pink potion: everybody tiny), while it is open
 *  row 4   36-44 one big button: Join (your head in its middle), or Go (green), or waiting (yellow)
 *  row 5   48 How to play, 49 All done
 * </pre>
 *
 * Every choice is a picture; the chosen one glints. A grown-up reads the names; a child sees the faces, the cake, the
 * door, and the big green button.
 */
public final class HideSeekLayout {

    public static final int SIZE = 54;
    public static final int HEADER = 4;
    /** 0.68.0: how clever the NPC helpers are, Easy to Hard, left of the header. */
    public static final int[] SKILLS = {0, 1, 2};
    /** 0.68.0: what someone found does, right of the header: help look, or sit out and watch. */
    public static final int FOUND_HELPS = 6;
    public static final int FOUND_WATCHES = 7;
    public static final int SEEK_LABEL = 10;
    public static final int ME = 12;
    public static final int SOMEONE = 14;
    public static final int HELPER = 16;
    public static final int PLAYERS_LABEL = 18;
    /** The players' heads: the first four in. */
    public static final int[] PLAYERS = {19, 20, 21, 22};
    /** The helpers' places. */
    public static final int[] HELPERS = {23, 24, 25, 26};
    public static final int AREA_LABEL = 27;
    public static final int[] AREAS = {29, 31, 33, 35};
    /** The big button's row. */
    public static final int BIG_FROM = 36;
    public static final int BIG_TO = 44;
    public static final int BIG_MIDDLE = 40;
    /** While a round is on: the looker's head, the hiders' heads and the clock. */
    public static final int LOOKER = 13;
    public static final int CLOCK = 31;

    /** Plan 20: the looker's big button once they have looked a good while. */
    public static final String CALL_OUT = "&d&lCome out, come out!";
    /** And the button of whoever has hidden from a helper a good while. */
    public static final String HERE_I_AM = "&d&lHere I am!";

    private HideSeekLayout() {
    }

    /** The slot of who-looks choice {@code s}. */
    public static int seekerSlot(HideLobby.Seeker s) {
        return switch (s) {
            case ME -> ME;
            case SOMEONE -> SOMEONE;
            case HELPER -> HELPER;
        };
    }

    /** The slot of skill level {@code s}. */
    public static int skillSlot(SkillLevel s) {
        return SKILLS[s.ordinal()];
    }

    /** The slot of the choice for someone found: {@code helps} look, or sits out and watches. */
    public static int foundSlot(boolean helps) {
        return helps ? FOUND_HELPS : FOUND_WATCHES;
    }

    /** The picture of that choice (an item's name): a spyglass to help look, a chair to sit out. */
    public static String foundPicture(boolean helps) {
        return helps ? "SPYGLASS" : "OAK_STAIRS";
    }

    /** That choice's name. */
    public static String foundName(boolean helps) {
        return helps ? "&aFound? &7Help look!" : "&bFound? &7Sit and watch";
    }

    /** What a level does in Hide and Seek, for the grown-up who hovers (short lines). */
    public static java.util.List<String> skillLore(SkillLevel s) {
        return switch (s) {
            case EASY -> java.util.List.of("&7Helpers wander and stay put.", "&7They hide in easy places.");
            case NORMAL -> java.util.List.of("&7Helpers search room by room", "&7and may sneak off once.",
                    "&7Better hiding places.");
            case HARD -> java.util.List.of("&7Fast helpers who listen,", "&7hiders who sneak away,", "&7the hardest places.");
        };
    }

    /** The slot of area {@code a}. */
    public static int areaSlot(HideArea a) {
        return AREAS[a.ordinal()];
    }

    /** The screen's title, in the house style. */
    public static String title() {
        return MenuStyle.title("Hide and Seek");
    }

    /** A who-looks choice's name. */
    public static String seekerName(HideLobby.Seeker s) {
        return switch (s) {
            case ME -> "&aMe! &7- I look";
            case SOMEONE -> "&bSomeone else &7looks";
            case HELPER -> "&eA helper &7looks";
        };
    }

    /** An area's name. */
    public static String areaName(HideArea a) {
        return switch (a) {
            case PARTY -> "&dParty Room";
            case KIDS -> "&dParty Room &7+ &bArcade";
            case CLUBHOUSE -> "&6The whole Clubhouse";
            case TOWN -> "&dMouse Town &7- everybody tiny!";
        };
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
