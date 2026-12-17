package com.dierks.homecraft.games.snow;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * When the Snowball Fight is out (0.62.0): the Christmas season, from {@code season_from} to {@code season_to} each
 * year (shipped 1 Dec to 6 Jan, so it runs over New Year), unless an admin forced it on or off. Pure: the dates come
 * in as values.
 */
public final class SnowSeason {

    /** What an admin set: the season decides ({@link #AUTO}), or it is on or off whatever the date. */
    public enum Force {
        AUTO, ON, OFF;

        /** The stored word, or {@link #AUTO} for anything else. */
        public static Force of(String word) {
            if (word == null) {
                return AUTO;
            }
            return switch (word.trim().toLowerCase(Locale.ROOT)) {
                case "on" -> ON;
                case "off" -> OFF;
                default -> AUTO;
            };
        }

        /** The word kept in the store. */
        public String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private SnowSeason() {
    }

    /** {@code "MM-dd"} (or {@code "M-d"}) as a day of the year, or {@code null} when it isn't one. */
    public static MonthDay parse(String text) {
        if (text == null) {
            return null;
        }
        String[] p = text.trim().split("[-/]");
        if (p.length != 2) {
            return null;
        }
        try {
            return MonthDay.of(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** {@code day} as {@code "MM-dd"}. */
    public static String text(MonthDay day) {
        return String.format(Locale.ROOT, "%02d-%02d", day.getMonthValue(), day.getDayOfMonth());
    }

    /**
     * Whether {@code day} is inside the window, both ends in. A window whose end comes before its start in the year
     * ({@code 12-01} to {@code 01-06}) runs over New Year.
     */
    public static boolean inWindow(LocalDate day, MonthDay from, MonthDay to) {
        if (day == null || from == null || to == null) {
            return false;
        }
        MonthDay d = MonthDay.from(day);
        if (!to.isBefore(from)) {
            return !d.isBefore(from) && !d.isAfter(to);
        }
        return !d.isBefore(from) || !d.isAfter(to);
    }

    /** Whether the Snowball Fight is out on {@code day}: forced on, forced off, or the window. */
    public static boolean open(LocalDate day, MonthDay from, MonthDay to, Force force) {
        if (force == Force.ON) {
            return true;
        }
        if (force == Force.OFF) {
            return false;
        }
        return inWindow(day, from, to);
    }

    /** The window as a person reads it: "1 Dec - 6 Jan". */
    public static String windowText(MonthDay from, MonthDay to) {
        return from.getDayOfMonth() + " " + from.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " - "
                + to.getDayOfMonth() + " " + to.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }
}
