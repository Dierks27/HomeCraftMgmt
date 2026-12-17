package com.dierks.homecraft.config;

import org.bukkit.configuration.ConfigurationSection;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Reads {@code arcade.events.christmas}, Christmas's settings (0.62.0), the way {@link FeastConfig} reads the Feast's: it
 * never throws, and gives one WARN naming the key for each problem.
 *
 * <p><b>Days and times.</b> Every day is a local day of the year ({@code clock.time_zone}), {@code "MM-DD"}, so the
 * same settings work every Christmas; a window whose {@code from} is after its {@code to} runs over New Year (the
 * decorations' 1 December to 6 January). A time is {@code "HH:mm"}. One that can't be read keeps the shipped value,
 * with one WARN.
 *
 * <p><b>Numbers.</b> Each is squeezed into its range, with one WARN when it had to change. A missing key reads as the
 * shipped value, so a config.yml without the section (or with the bundled one) parses to {@link Christmas#DEFAULTS}
 * without a single WARN. Pinned by {@code ChristmasConfigTest}.
 */
public final class ChristmasConfig {

    /** Where the section lives in config.yml. */
    public static final String PATH = "arcade.events.christmas";

    private static final Pattern DAY = Pattern.compile("\\d\\d-\\d\\d");
    private static final Pattern TIME = Pattern.compile("\\d{1,2}:\\d\\d");

    /** The ranges. */
    static final int MAX_PRESENT_TOKENS = 500;
    static final int MAX_KEEPSAKE_TOKENS = 100;
    static final int MAX_CANES = 20;
    static final int MIN_SPEED = 1;
    static final int MAX_SPEED = 300;
    static final int MIN_RECENT = 1;
    static final int MAX_RECENT = 365;
    /** The most presents (and stockings) the tree and the mantel have room for. */
    public static final int MAX_PLAYERS = 16;

    private ChristmasConfig() {
    }

    /**
     * Christmas's settings.
     *
     * @param enabled          the switch: off, nothing of Christmas is anywhere (the firework colours are
     *                         {@code arcade.holiday_shows}'s own)
     * @param decorFrom        the first day the Clubhouse is decorated (the tree, the stockings, the lights, the snow)
     * @param decorTo          its last day
     * @param presentsFrom     the presents are under the tree from this day's midnight ...
     * @param presentsTo       ... to the end of this one
     * @param presentTokens    the tokens in each present, once a Christmas
     * @param santaDay         the day Santa visits
     * @param santaFrom        when he comes ...
     * @param santaTo          ... and when he goes, local
     * @param keepsakeTokens   the tokens with a player's first candy cane (the keepsake), once a Christmas
     * @param canesPerDay      the candy canes Santa gives a player in a local day after the keepsake
     * @param caneSpeedSeconds how long a candy cane's Speed I lasts
     * @param recentDays       stockings and presents for players seen in this many days
     * @param maxPlayers       at most this many presents (and stockings, as many as the mantel holds)
     * @param announceFromHour the Christmas morning and Santa lines come no earlier than this local hour
     */
    public record Christmas(boolean enabled, MonthDay decorFrom, MonthDay decorTo, MonthDay presentsFrom,
                            MonthDay presentsTo, int presentTokens, MonthDay santaDay, LocalTime santaFrom,
                            LocalTime santaTo, int keepsakeTokens, int canesPerDay, int caneSpeedSeconds,
                            int recentDays, int maxPlayers, int announceFromHour) {

        /** The shipped settings. */
        public static final Christmas DEFAULTS = new Christmas(true, MonthDay.of(12, 1), MonthDay.of(1, 6),
                MonthDay.of(12, 25), MonthDay.of(1, 1), 100, MonthDay.of(12, 24), LocalTime.of(9, 0),
                LocalTime.of(21, 0), 10, 3, 30, 30, MAX_PLAYERS, 7);
        /** Until config.yml has been read: the shipped settings, switched off. */
        public static final Christmas OFF = DEFAULTS.withEnabled(false);

        /** The same settings, switched on or off. */
        public Christmas withEnabled(boolean on) {
            return new Christmas(on, decorFrom, decorTo, presentsFrom, presentsTo, presentTokens, santaDay, santaFrom,
                    santaTo, keepsakeTokens, canesPerDay, caneSpeedSeconds, recentDays, maxPlayers, announceFromHour);
        }
    }

    /** The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null). */
    public static Christmas parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        Christmas d = Christmas.DEFAULTS;
        if (root == null) {
            return d;
        }
        boolean enabled = root.getBoolean(PATH + ".enabled", d.enabled());
        MonthDay decorFrom = day(root, "decorations_from", d.decorFrom(), w);
        MonthDay decorTo = day(root, "decorations_to", d.decorTo(), w);
        MonthDay presentsFrom = day(root, "presents_from", d.presentsFrom(), w);
        MonthDay presentsTo = day(root, "presents_to", d.presentsTo(), w);
        int presentTokens = number(root, "present_tokens", d.presentTokens(), 0, MAX_PRESENT_TOKENS, w);
        MonthDay santaDay = day(root, "santa_day", d.santaDay(), w);
        LocalTime santaFrom = time(root, "santa_from", d.santaFrom(), w);
        LocalTime santaTo = time(root, "santa_to", d.santaTo(), w);
        if (!santaFrom.isBefore(santaTo)) {
            w.accept(PATH + ".santa_from (" + santaFrom + ") is not before santa_to (" + santaTo + ") - using "
                    + d.santaFrom() + " to " + d.santaTo() + ".");
            santaFrom = d.santaFrom();
            santaTo = d.santaTo();
        }
        int keepsakeTokens = number(root, "keepsake_tokens", d.keepsakeTokens(), 0, MAX_KEEPSAKE_TOKENS, w);
        int canes = number(root, "canes_per_day", d.canesPerDay(), 0, MAX_CANES, w);
        int speed = number(root, "cane_speed_seconds", d.caneSpeedSeconds(), MIN_SPEED, MAX_SPEED, w);
        int recent = number(root, "recent_days", d.recentDays(), MIN_RECENT, MAX_RECENT, w);
        int max = number(root, "max_players", d.maxPlayers(), 1, MAX_PLAYERS, w);
        int hour = number(root, "announce_from_hour", d.announceFromHour(), 0, 23, w);
        return new Christmas(enabled, decorFrom, decorTo, presentsFrom, presentsTo, presentTokens, santaDay, santaFrom,
                santaTo, keepsakeTokens, canes, speed, recent, max, hour);
    }

    /** "MM-DD" as a day of the year; missing reads as {@code def}, anything else is {@code def} with one WARN. */
    static MonthDay day(ConfigurationSection root, String key, MonthDay def, Consumer<String> warn) {
        Object raw = root.get(PATH + "." + key);
        if (raw == null) {
            return def;
        }
        MonthDay d = parseDay(String.valueOf(raw));
        if (d != null) {
            return d;
        }
        warn.accept(PATH + "." + key + " '" + raw + "' is not a day as \"MM-DD\" (keep the quotes) - using \""
                + dayText(def) + "\".");
        return def;
    }

    /** "MM-DD" as a day of the year ("02-29" is one, "02-30" is not), or null. */
    public static MonthDay parseDay(String s) {
        String t = s == null ? "" : s.trim();
        if (!DAY.matcher(t).matches()) {
            return null;
        }
        try {
            return MonthDay.parse("--" + t);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** A day as the config writes it: "12-25". */
    public static String dayText(MonthDay d) {
        return String.format(java.util.Locale.ROOT, "%02d-%02d", d.getMonthValue(), d.getDayOfMonth());
    }

    /** "HH:mm" (or "H:mm"); missing reads as {@code def}, anything else is {@code def} with one WARN. */
    static LocalTime time(ConfigurationSection root, String key, LocalTime def, Consumer<String> warn) {
        Object raw = root.get(PATH + "." + key);
        if (raw == null) {
            return def;
        }
        LocalTime t = parseTime(String.valueOf(raw));
        if (t != null) {
            return t;
        }
        warn.accept(PATH + "." + key + " '" + raw + "' is not a time as \"HH:mm\" (keep the quotes) - using \""
                + def + "\".");
        return def;
    }

    /** "HH:mm" or "H:mm" as a local time, or null. */
    public static LocalTime parseTime(String s) {
        String t = s == null ? "" : s.trim();
        if (!TIME.matcher(t).matches()) {
            return null;
        }
        String[] hm = t.split(":");
        try {
            return LocalTime.of(Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
        } catch (DateTimeException | NumberFormatException e) {
            return null;
        }
    }

    /** A whole number squeezed into {@code [min, max]}, with one WARN when it had to change. */
    private static int number(ConfigurationSection root, String key, int def, int min, int max, Consumer<String> warn) {
        Object raw = root.get(PATH + "." + key);
        int n = def;
        if (raw instanceof Number num) {
            n = num.intValue();
        } else if (raw != null) {
            try {
                n = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                warn.accept(PATH + "." + key + " '" + raw + "' is not a whole number; using " + def + ".");
                n = def;
            }
        }
        int clamped = Math.max(min, Math.min(max, n));
        if (clamped != n) {
            warn.accept(PATH + "." + key + " " + n + " is outside " + min + "-" + max + "; using " + clamped + ".");
        }
        return clamped;
    }
}
