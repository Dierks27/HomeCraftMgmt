package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;

/**
 * Everything the castle says. It is made for a child who can't read yet, so nothing here is needed: every moment has its
 * picture and its sound, and these words are the grown-ups' extra.
 */
public final class CastleText {

    /** The castle's name (invented for this server). */
    public static final String NAME = "Rosebell Castle";

    public static final String CLOSED = "&cRosebell Castle isn't open right now.";
    public static final String FIXING = "&7The castle is being polished - try again in a moment!";
    public static final String ALREADY_IN = "&7You're in the castle already.";
    public static final String NO_ROOM = "&cCouldn't take you to the castle right now.";
    public static final String GUARDED = "&7The castle builds itself - nothing here can be changed.";
    public static final String MOVED = "&7A castle is being built there, so we moved you somewhere safe.";

    public static final String WELCOME = "&dWelcome to Rosebell Castle! &7A pink door, the bed in the tower or the door in"
            + " your last pocket takes you home. The open books tell how to play (or /hcm castle rules).";
    /** The arrival's title: a picture, and the name for whoever reads. */
    public static final String WELCOME_BIG = "&d❀";
    public static final String WELCOME_SMALL = "&fRosebell Castle";

    public static final String KIT_HOME = "&d&l⌂ Home &7- one tap";
    /** The petals have begun: a house, and that walking away stops it. */
    public static final String GOING = "&d⌂ &7Going home... &8(walk away to stay)";
    public static final String STAYING = "&a❀ &7Staying!";
    public static final String IDLE_SOON = "&eStill there? &7Take a step, or you go home in a minute.";
    public static final String IDLE_HOME = "&7You were quiet for a while, so the castle sent you home.";
    public static final String RESTART_HOME = "&7The server restarts in a minute, so the castle sent you home.";
    public static final String BACK_IN_CLUB = "&7Back in the Clubhouse!";

    /** Over the open books, for a grown-up who stands before one. */
    public static final String BOOK = "&f&lHow to play";

    /** Beside the mirror that is there for whoever came in plain clothes. */
    public static final String DRESS_UP = "&d❀ &7Tap the mirror to dress up!";

    private CastleText() {
    }

    /** How hard an animal's game is, over its stand. */
    static String level(SkillLevel level) {
        return switch (level) {
            case EASY -> "&a&lEasy";
            case NORMAL -> "&e&lMedium";
            case HARD -> "&c&lHard";
        };
    }

    /** The animal a level is, for a grown-up's list. */
    static String animal(SkillLevel level) {
        return switch (level) {
            case EASY -> "turtle";
            case NORMAL -> "rabbit";
            case HARD -> "fox";
        };
    }

    /** What the grown-ups call it. */
    static String game(CastleActivity a) {
        return switch (a) {
            case TEA -> "tea party";
            case BALL -> "ball";
            case TIARA -> "crown game";
        };
    }

    /** What a token line says it was for. */
    static String reward(CastleActivity a) {
        return NAME + ": " + switch (a) {
            case TEA -> "tea party";
            case BALL -> "ball";
            case TIARA -> "lost tiara";
        };
    }

    public static String full(int most) {
        return "&7The castle is full (" + most + " visitors). Try again soon!";
    }

    /** The tile's name: the key fact first, for Bedrock. */
    public static String tile(int visiting, boolean open) {
        return "&d" + NAME + " &7- " + (!open ? "back soon" : visiting == 0 ? "come in!" : visiting + " inside");
    }
}
