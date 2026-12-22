package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.config.ChristmasConfig;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Christmas's rules (0.62.0), pure: when the Clubhouse is decorated, when the presents are under the tree, when Santa
 * visits, who gets a stocking and a present, what Santa's candy cane is, the marks each is kept under, and what an
 * admin's preview means. Every day here is a local date ({@code clock.time_zone}); the caller passes it.
 *
 * <p><b>A Christmas</b> is named by its year, the year its December is in: 1 January 2027 is still Christmas 2026
 * ({@link #season}). Everything given once a Christmas (a present, the keepsake candy cane) is marked under that name,
 * its <b>edition</b>; an admin's preview uses the edition {@value #TEST} instead, and so do the candy canes of a Santa
 * called early, so trying it out never spends anyone's real present or keepsake.
 */
public final class ChristmasRules {

    /** The edition an admin's preview (or an early Santa) marks things under. */
    public static final String TEST = "test";
    /** A day in milliseconds. */
    static final long DAY_MS = 86_400_000L;
    /** What a preview starts at when no time is given. */
    static final LocalTime PREVIEW_TIME = LocalTime.of(10, 0);

    private ChristmasRules() {
    }

    // ---- when ---------------------------------------------------------------------------------------------------

    /** Whether {@code d} is in the window {@code from} to {@code to}, both in; {@code from} after {@code to} runs over New Year. */
    public static boolean in(MonthDay d, MonthDay from, MonthDay to) {
        if (d == null || from == null || to == null) {
            return false;
        }
        return from.compareTo(to) <= 0 ? !d.isBefore(from) && !d.isAfter(to) : !d.isBefore(from) || !d.isAfter(to);
    }

    /** The Christmas {@code d} belongs to: its year from July on, the year before until then (1 Jan 2027 is 2026's). */
    public static int season(LocalDate d) {
        return d.getMonthValue() >= 7 ? d.getYear() : d.getYear() - 1;
    }

    /** Whether the Clubhouse is decorated on local day {@code d}. */
    public static boolean decorations(Christmas c, LocalDate d) {
        return c.enabled() && d != null && in(MonthDay.from(d), c.decorFrom(), c.decorTo());
    }

    /** Whether the presents are under the tree on local day {@code d} (only while it is decorated: they need the tree). */
    public static boolean presents(Christmas c, LocalDate d) {
        return decorations(c, d) && in(MonthDay.from(d), c.presentsFrom(), c.presentsTo());
    }

    /** Whether Santa visits at local time {@code t}: his day, from {@code santa_from} up to (not at) {@code santa_to}. */
    public static boolean santa(Christmas c, LocalDateTime t) {
        if (!c.enabled() || t == null || !MonthDay.from(t).equals(c.santaDay())) {
            return false;
        }
        LocalTime clock = t.toLocalTime();
        return !clock.isBefore(c.santaFrom()) && clock.isBefore(c.santaTo());
    }

    /** The edition things are marked under at local day {@code d}: {@value #TEST} while testing, else its Christmas's year. */
    public static String edition(boolean testing, LocalDate d) {
        return testing ? TEST : String.valueOf(season(d));
    }

    // ---- the marks (player_counters) ----------------------------------------------------------------------------

    /** A player opened their present this Christmas. */
    public static String presentKey(String edition) {
        return "xmas_present_" + edition;
    }

    /** A player has had their keepsake candy cane this Christmas. */
    public static String keepsakeKey(String edition) {
        return "xmas_keepsake_" + edition;
    }

    /** The candy canes a player had from Santa on local epoch day {@code day}. */
    public static String canesKey(String edition, long day) {
        return canesPrefix(edition) + day;
    }

    /** What every day's candy cane count of a Christmas starts with (an admin's reset forgets them all). */
    public static String canesPrefix(String edition) {
        return "xmas_canes_" + edition + "_";
    }

    /** The one-time token reward's ref for a present (the database refuses a second row). */
    public static String presentRef(String edition) {
        return "christmas:present:" + edition;
    }

    /** The one-time token reward's ref for the keepsake candy cane. */
    public static String keepsakeRef(String edition) {
        return "christmas:keepsake:" + edition;
    }

    // ---- Santa's candy canes ------------------------------------------------------------------------------------

    /** What a tap on Santa gives. */
    public enum Cane {
        /** The first candy cane of a Christmas: kept, never eaten. */
        KEEPSAKE,
        /** A candy cane to eat. */
        CANDY,
        /** Today's candy canes are all given: a wave and a jingle. */
        ENOUGH
    }

    /** The cane for a player who has ({@code hadKeepsake}) the keepsake and had {@code today} candy canes today. */
    public static Cane cane(boolean hadKeepsake, long today, int perDay) {
        if (!hadKeepsake) {
            return Cane.KEEPSAKE;
        }
        return today < perDay ? Cane.CANDY : Cane.ENOUGH;
    }

    /** A candy cane's treat: Speed I (amplifier 0) for the configured seconds, and nothing else. */
    public record Treat(String effect, int amplifier, int ticks) {
    }

    /** The edible candy cane's treat under {@code c}. */
    public static Treat treat(Christmas c) {
        return new Treat("speed", 0, c.caneSpeedSeconds() * 20);
    }

    // ---- who has a stocking and a present -----------------------------------------------------------------------

    /** A player the server has seen: when last ({@code lastSeen} epoch millis), and whether they are on now. */
    public record Seen(UUID id, String name, long lastSeen, boolean online) {
    }

    /**
     * Who has a stocking and a present: everyone on now, and everyone else seen in the last {@code days} days, with a
     * name; at most {@code max}, the ones on now first, then the most recently seen. In name order (A to Z), so each
     * keeps its place by the tree as others come and go.
     */
    public static List<Seen> recent(Collection<Seen> all, long now, int days, int max) {
        List<Seen> in = new ArrayList<>();
        java.util.Set<UUID> ids = new java.util.HashSet<>();
        for (Seen s : all) {
            if (s == null || s.id() == null || s.name() == null || s.name().isBlank() || !ids.add(s.id())) {
                continue;
            }
            if (s.online() || (s.lastSeen() > 0 && now - s.lastSeen() <= days * DAY_MS)) {
                in.add(s);
            }
        }
        in.sort(Comparator.comparing(Seen::online).reversed().thenComparing(Comparator.comparingLong(Seen::lastSeen)
                .reversed()).thenComparing(Seen::id));
        List<Seen> out = new ArrayList<>(in.subList(0, Math.min(Math.max(0, max), in.size())));
        out.sort(Comparator.comparing((Seen s) -> s.name().toLowerCase(Locale.ROOT)).thenComparing(Seen::id));
        return out;
    }

    /** Whether a player's present is under the tree: presents are out, they are on the list, and it isn't opened. */
    public static boolean presentShown(boolean presentsOn, boolean listed, boolean opened) {
        return presentsOn && listed && !opened;
    }

    // ---- the lines in chat ----------------------------------------------------------------------------------------

    /** Whether the Christmas morning line may be said at {@code t}: the presents' first day, from the announce hour. */
    public static boolean morningLine(Christmas c, LocalDateTime t) {
        return t != null && presents(c, t.toLocalDate()) && MonthDay.from(t).equals(c.presentsFrom())
                && t.getHour() >= c.announceFromHour();
    }

    /** Whether a player who comes on at {@code t} with a present waiting is told so: any present day, from the hour. */
    public static boolean presentNudge(Christmas c, LocalDateTime t) {
        return t != null && presents(c, t.toLocalDate()) && t.getHour() >= c.announceFromHour();
    }

    /** Whether Santa's arrival may be said at {@code t}: he is there, and it is the announce hour or later. */
    public static boolean santaLine(Christmas c, LocalDateTime t) {
        return santa(c, t) && t.getHour() >= c.announceFromHour();
    }

    // ---- an admin's preview ---------------------------------------------------------------------------------------

    /**
     * The local time {@code /hcm christmas preview <day> [time]} goes to, seen from {@code now}: {@code day} is
     * {@code "MM-DD"} (the next one from about half a year ago, so "12-25" in December is this Christmas and "01-01" the
     * coming New Year) or {@code "YYYY-MM-DD"}; {@code time} is {@code "HH:mm"}, or 10:00 when not given. Null
     * when either can't be read.
     */
    public static LocalDateTime previewTarget(String day, String time, LocalDateTime now) {
        if (day == null || now == null) {
            return null;
        }
        LocalTime at = time == null || time.isBlank() ? PREVIEW_TIME : ChristmasConfig.parseTime(time);
        if (at == null) {
            return null;
        }
        String d = day.trim();
        LocalDate date;
        if (d.matches("\\d{4}-\\d\\d-\\d\\d")) {
            try {
                date = LocalDate.parse(d);
            } catch (java.time.format.DateTimeParseException e) {
                return null;
            }
        } else {
            MonthDay md = ChristmasConfig.parseDay(d);
            if (md == null || (md.getMonthValue() == 2 && md.getDayOfMonth() == 29)) {
                return null;
            }
            LocalDate from = now.toLocalDate().minusDays(180);
            date = md.atYear(now.getYear() - 1);
            while (date.isBefore(from)) {
                date = date.plusYears(1);
            }
        }
        return LocalDateTime.of(date, at);
    }
}
