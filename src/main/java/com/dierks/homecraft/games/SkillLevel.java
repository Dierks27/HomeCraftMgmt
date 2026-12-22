package com.dierks.homecraft.games;

import com.dierks.homecraft.config.GamesConfig;

import java.util.Locale;

/**
 * How clever a game's NPC helpers are (0.68.0; the owner, of a four-year-old six months into Minecraft: "She does need
 * things a bit tougher than we have been building"): a choice on a game's setup screen, three pictures, the chosen one
 * glinting ({@code SkillTiles}). Hide and Seek and the Snowball Fight have it.
 *
 * <ul>
 *   <li>{@link #EASY}: the helpers as they were before 0.68.0, built for a brand-new player.</li>
 *   <li>{@link #NORMAL}: a clear step up, and what a new setup screen starts on.</li>
 *   <li>{@link #HARD}: helpers a grown-up has to work to beat.</li>
 * </ul>
 * Each game says what its levels do; nothing here ever touches tokens or money.
 */
public enum SkillLevel {

    EASY, NORMAL, HARD;

    /** What a new setup screen starts on, where config says nothing. */
    public static final SkillLevel DEFAULT = NORMAL;

    /** Its word in config and commands: {@code easy}, {@code normal}, {@code hard}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its number, 1 to 3 (the count on its picture). */
    public int number() {
        return ordinal() + 1;
    }

    /** The level one easier (Easy stays Easy): how a helper treats a player it is to be gentle with. */
    public SkillLevel easier() {
        return this == EASY ? EASY : values()[ordinal() - 1];
    }

    /** The level {@code text} names (any case, spaces round it ignored), or {@code null}. */
    public static SkillLevel of(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim().toLowerCase(Locale.ROOT);
        for (SkillLevel s : values()) {
            if (s.id().equals(t)) {
                return s;
            }
        }
        return null;
    }

    /**
     * The level at {@code key} of a game's settings ({@code easy}, {@code normal} or {@code hard}); unset: {@code d};
     * anything else: {@code d}, with one WARN.
     */
    public static SkillLevel read(GamesConfig.Node n, String key, SkillLevel d) {
        String text = n.text(key, d.id());
        SkillLevel s = of(text);
        if (s == null) {
            n.warn(n.key(key) + " is '" + text + "' - it is easy, normal or hard; using " + d.id());
            return d;
        }
        return s;
    }
}
