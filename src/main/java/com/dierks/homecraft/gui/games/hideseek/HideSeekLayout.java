package com.dierks.homecraft.gui.games.hideseek;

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
 *  row 0   4 the game's own picture (the big eye)
 *  row 1   who looks:   10 the spyglass, 12 me (your head), 14 someone else, 16 a helper (an NPC)
 *  row 2   who plays:   18 heads, 19-23 everyone in (tap your own to leave), 24-26 the helpers (tap + for one more)
 *  row 3   where:       27 the map, 29 the Party Room (a cake), 31 and the Arcade (a jukebox), 33 everywhere (a door)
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
    public static final int SEEK_LABEL = 10;
    public static final int ME = 12;
    public static final int SOMEONE = 14;
    public static final int HELPER = 16;
    public static final int PLAYERS_LABEL = 18;
    /** The players' heads: the first five in. */
    public static final int[] PLAYERS = {19, 20, 21, 22, 23};
    /** The helpers' places. */
    public static final int[] HELPERS = {24, 25, 26};
    public static final int AREA_LABEL = 27;
    public static final int[] AREAS = {29, 31, 33};
    /** The big button's row. */
    public static final int BIG_FROM = 36;
    public static final int BIG_TO = 44;
    public static final int BIG_MIDDLE = 40;
    /** While a round is on: the looker's head, the hiders' heads and the clock. */
    public static final int LOOKER = 13;
    public static final int CLOCK = 31;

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
