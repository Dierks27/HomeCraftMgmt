package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Team;

import java.util.List;

/**
 * Everything the Snowball Fight says (0.62.0). Short and friendly, and never needed: a child who can't read follows
 * the pictures, the sounds and the big numbers. Kept here so the copy checks read it all in one place.
 */
public final class SnowText {

    public static final String NAME = "Snowball Fight";
    public static final List<String> RULES = List.of("Throw soft snowballs: a hit is a point.",
            "Nobody gets hurt. Hide behind the snow forts!", "More snowballs come by themselves.",
            "Everyone who plays gets a little prize.");

    public static final String NOT_NOW = "&7The Snowball Fight comes out at Christmas.";
    public static final String NO_ARENA = "&7The snowy place isn't ready yet - try again in a moment.";
    public static final String GOING = "&bTaking you to the Hub for the Snowball Fight...";
    public static final String STARTED = "&7A round is on - you're in the next one!";
    public static final String POST_LABEL = "&f❄ &bSnowball Fight! &f❄\n&7Tap me to play";
    public static final String KIT_NAME = "&fSnowballs &7- throw!";
    public static final String KIT_LORE_1 = "&7Click to throw. A hit is a point.";
    public static final String KIT_LORE_2 = "&7More come by themselves.";
    public static final String GO_BIG = "&b&l❄ GO! ❄";
    public static final String GO_SMALL = "&fThrow snowballs!";
    public static final String PUT_BACK = "&bBack into the snow!";
    public static final String NO_SNOW = "&7❄ More snowballs coming...";
    public static final String STOPPED = "&7The Snowball Fight stopped.";
    public static final String PLAYED = "&fYou played! &b❄";
    public static final String YOU_WON = "&6&l⭐ You won! ⭐";
    public static final String TIE = "&6&l⭐ Everybody wins! ⭐";
    public static final String GREAT = "&b&lGreat throwing!";

    private SnowText() {
    }

    /** A side's name, coloured. */
    public static String team(Team t) {
        return t == Team.RED ? "&cRed" : "&aGreen";
    }

    /** A side's colour code. */
    public static String colour(Team t) {
        return t == null ? "&f" : t == Team.RED ? "&c" : "&a";
    }

    /** The winners' line: "Red wins!", or one name, or a few. */
    public static String winners(Team team, List<String> names) {
        if (team != null) {
            return "&6&l⭐ " + team(team) + " &6&lwins! ⭐";
        }
        if (names.isEmpty()) {
            return TIE;
        }
        if (names.size() == 1) {
            return "&6&l⭐ " + names.get(0) + " wins! ⭐";
        }
        return "&6&l⭐ " + String.join(" & ", names) + " win! ⭐";
    }

    /** The time left as m:ss. */
    public static String clock(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    /** The boss bar while throwing. */
    public static String bar(long ms) {
        return "&f❄ &bSnowball Fight &f" + clock(ms) + " ❄";
    }

    /** The thrower's line after a point. */
    public static String point(int score) {
        return "&b❄ +1! &f" + score;
    }
}
