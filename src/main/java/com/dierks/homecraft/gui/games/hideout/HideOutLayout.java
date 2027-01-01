package com.dierks.homecraft.gui.games.hideout;

import com.dierks.homecraft.games.hideout.OutSettings;
import com.dierks.homecraft.gui.MenuStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the screen of Hide and Seek outside puts its pictures (pure). 54 slots, a row a choice, and everything is chosen
 * already when it opens, so the green Go at once is right:
 *
 * <pre>
 *  row 0   4 the game's own picture
 *  row 1   9 the spyglass (who looks?), 10-17 everybody's head: a tap, it glints, that one looks
 *  row 2   18 the map (how big?), 21 a poppy, 23 an azalea, 25 an oak sapling
 *  row 3   27 an armour stand (helpers?), 29-31 up to three of them
 *  row 4   36-44 one big button: Go, or whom it waits for (their head in its middle)
 *  row 5   48 how to play, 49 close
 * </pre>
 *
 * In a round: the heads (who is found), 22 the clock, 31 back to where one began, 36-44 the looker's horn (grey until it
 * may be blown), 45 the door out of the round or, for the leader, the end of it; the last two want a second tap.
 */
public final class HideOutLayout {

    public static final int SIZE = 54;
    public static final int HEADER = 4;
    public static final int LOOK_LABEL = 9;
    public static final int[] HEADS = {10, 11, 12, 13, 14, 15, 16, 17};
    public static final int SIZE_LABEL = 18;
    public static final int[] SIZES = {21, 23, 25};
    public static final int HELPERS_LABEL = 27;
    public static final int[] HELPERS = {29, 30, 31};
    public static final int BIG_FROM = 36;
    public static final int BIG_TO = 44;
    /** In a round: the clock, where the sizes are before it. */
    public static final int CLOCK = 22;
    public static final int BACK = 31;
    public static final int WAY_OUT = 45;
    /** The middle of the big button: the head of whom it waits for, or the horn that is coming. */
    public static final int BIG_MIDDLE = 40;

    public static final String CALL_OUT = "&d&lCome out, come out!";

    private HideOutLayout() {
    }

    public static String title() {
        return MenuStyle.title("Hide and Seek", "Outside");
    }

    public static int sizeSlot(OutSettings.Size s) {
        return SIZES[s.ordinal()];
    }

    /** A playground's picture: a flower, a bush, a tree (material names). */
    public static String sizePicture(OutSettings.Size s) {
        return switch (s) {
            case SMALL -> "POPPY";
            case MIDDLE -> "AZALEA";
            case LARGE -> "OAK_SAPLING";
        };
    }

    public static String sizeName(OutSettings.Size s, int reach) {
        return switch (s) {
            case SMALL -> "&aSmall";
            case MIDDLE -> "&eMiddle";
            case LARGE -> "&6Big";
        } + " &7- " + reach + " blocks to every side";
    }

    /**
     * What each helper place shows: {@code npc} (a tap: one fewer), {@code add} (one more), or nothing.
     *
     * @param fit how many there is a good place for
     */
    public static List<String> helperPlaces(int chosen, int fit) {
        List<String> out = new ArrayList<>();
        for (int n = 0; n < HELPERS.length; n++) {
            out.add(n < Math.min(chosen, fit) ? "npc" : n == chosen && n < fit ? "add" : "");
        }
        return out;
    }

    /**
     * How many helpers hide: as many as were chosen and fit, and whoever is alone always has one, for somebody has to hide.
     */
    public static int helpers(int chosen, int fit, int players) {
        int n = Math.max(0, Math.min(chosen, fit));
        return n == 0 && players < 2 && fit > 0 ? 1 : n;
    }
}
