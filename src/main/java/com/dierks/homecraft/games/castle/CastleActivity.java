package com.dierks.homecraft.games.castle;

import java.util.Locale;

/**
 * The three things to do in the castle that light a rose. Each has its picture (a model of {@code CastleArt}), which
 * hangs over its door and over Lady Thimble's head when she leads somebody to it.
 */
enum CastleActivity {

    TEA("castle_teapot"),
    BALL("castle_note"),
    TIARA("castle_tiara");

    private final String art;

    CastleActivity(String art) {
        this.art = art;
    }

    /** Its word in the database and in commands: {@code tea}, {@code ball}, {@code tiara}. */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its picture's model. */
    String art() {
        return art;
    }

    /** The activity of this id, or {@code null}. */
    static CastleActivity of(String id) {
        for (CastleActivity a : values()) {
            if (a.id().equalsIgnoreCase(id)) {
                return a;
            }
        }
        return null;
    }
}
