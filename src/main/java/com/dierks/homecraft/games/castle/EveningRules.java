package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * What an evening in the castle leaves behind, shared by everybody who visits: the three roses, which levels were
 * ever finished, whether the bell was rung,
 * the flowers in the garden and the golden bushes by its path, the gifts in the tower room, the boxes still to be opened,
 * and the flowers somebody still has to plant.
 *
 * <p><b>One line holds all of it</b> ({@link #write}, {@link #read}), so whatever one tap changes is written in one go: a
 * rose and its flower, a flower and its bed, a box and what was in it. {@link CastleEvening} writes it down before anything
 * is shown; a server that stops in between has neither lost nor doubled anything. Reading is forgiving: a word it doesn't
 * know is left out, never the rest.
 *
 * <p>Pure.
 */
final class EveningRules {

    /** Flower beds, gifts there are, and the most golden bushes. */
    static final int BEDS = 30;
    static final int GIFTS = 5;
    static final int GOLD = 8;
    /** The flowers, each a letter in its bed. */
    static final String FLOWERS = "abcdefg";
    /** A bed with nothing in it. */
    static final char BARE = '.';

    /** What a box had in it. */
    enum Inside {
        /** One of the five gifts: it is the last of {@link #gifts}. */
        GIFT,
        /** All five are there: a golden bush for the garden. */
        BUSH,
        /** And no place for another bush either: a flower for everybody there. */
        FLOWERS
    }

    private final Set<CastleActivity> roses = EnumSet.noneOf(CastleActivity.class);
    /** Which levels were ever finished of each activity: 1 the turtle, 2 the rabbit, 4 the fox. Everybody's, for ever. */
    private final Map<CastleActivity, Integer> beaten = new EnumMap<>(CastleActivity.class);
    private boolean rung;
    /** The day the last box came ({@code Long.MIN_VALUE}: none yet), and how many wait to be opened. */
    private long day = Long.MIN_VALUE;
    private int boxes;
    private int gifts;
    private int gold;
    private final char[] beds = new char[BEDS];
    private final Map<UUID, String> owed = new LinkedHashMap<>();

    EveningRules() {
        Arrays.fill(beds, BARE);
    }

    // ---- the roses and the bell ------------------------------------------------------------------------------------

    boolean lit(CastleActivity a) {
        return roses.contains(a);
    }

    Set<CastleActivity> roses() {
        return roses.isEmpty() ? EnumSet.noneOf(CastleActivity.class) : EnumSet.copyOf(roses);
    }

    /**
     * These finished {@code activity}: its rose is lit, and each has a flower to plant, never two of a kind in a row.
     *
     * @return whether the rose is new
     */
    boolean finished(Collection<UUID> players, CastleActivity activity, Random random) {
        for (UUID p : players) {
            owe(p, random);
        }
        return roses.add(activity);
    }

    /** {@code activity} was finished at {@code level}. @return whether that is new */
    boolean beat(CastleActivity activity, SkillLevel level) {
        int was = beaten.getOrDefault(activity, 0);
        int now = was | 1 << level.ordinal();
        beaten.put(activity, now);
        return now != was;
    }

    /** The levels {@code activity} was ever finished at. */
    Set<SkillLevel> beaten(CastleActivity activity) {
        Set<SkillLevel> out = EnumSet.noneOf(SkillLevel.class);
        for (SkillLevel l : SkillLevel.values()) {
            if ((beaten.getOrDefault(activity, 0) & 1 << l.ordinal()) != 0) {
                out.add(l);
            }
        }
        return out;
    }

    private void owe(UUID player, Random random) {
        String has = owed.getOrDefault(player, "");
        char not = has.isEmpty() ? BARE : has.charAt(has.length() - 1);
        char f;
        do {
            f = FLOWERS.charAt(random.nextInt(FLOWERS.length()));
        } while (f == not);
        owed.put(player, has + f);
    }

    /** All three are lit and nobody has rung the bell yet. */
    boolean ready() {
        return roses.size() == CastleActivity.values().length && !rung;
    }

    boolean rung() {
        return rung;
    }

    /** Whether the bell, rung on {@code today}, brings a box: once a day. */
    boolean brings(long today) {
        return day != today;
    }

    /**
     * Somebody rings the bell: with all three roses lit it is the evening's finale, once, and the first of the day brings a box.
     *
     * @return whether it is
     */
    boolean ring(long today) {
        if (!ready()) {
            return false;
        }
        rung = true;
        if (brings(today)) {
            day = today;
            boxes++;
        }
        return true;
    }

    /** Everybody has gone home, or somebody has come back: after a finale the roses go to sleep. @return whether the next evening begins */
    boolean nextEvening() {
        if (!rung) {
            return false;
        }
        rung = false;
        roses.clear();
        return true;
    }

    // ---- the gifts ----------------------------------------------------------------------------------------------------

    /** How many boxes wait in the tower room. */
    int boxes() {
        return boxes;
    }

    /** How many of the five gifts stand there. */
    int gifts() {
        return gifts;
    }

    /** A box is opened, by one of {@code there}. @return what was in it, or {@code null} when there is none */
    Inside open(Collection<UUID> there, Random random) {
        if (boxes <= 0) {
            return null;
        }
        boxes--;
        if (gifts < GIFTS) {
            gifts++;
            return Inside.GIFT;
        }
        if (gold < GOLD) {
            gold++;
            return Inside.BUSH;
        }
        there.forEach(p -> owe(p, random));
        return Inside.FLOWERS;
    }

    /** An admin's word: so many gifts stand there, and the next finale brings a box again, today too. */
    void gifts(int n) {
        gifts = Math.max(0, Math.min(GIFTS, n));
        day = Long.MIN_VALUE;
    }

    // ---- the garden ------------------------------------------------------------------------------------------------------

    /** What grows in a bed, or {@link #BARE}. */
    char bed(int n) {
        return beds[n];
    }

    int planted() {
        int n = 0;
        for (char c : beds) {
            n += c == BARE ? 0 : 1;
        }
        return n;
    }

    int gold() {
        return gold;
    }

    /** The flower {@code player} has to plant next, or {@link #BARE}. */
    char flower(UUID player) {
        String has = owed.get(player);
        return has == null ? BARE : has.charAt(0);
    }

    /** How many flowers they have to plant. */
    int flowers(UUID player) {
        return owed.getOrDefault(player, "").length();
    }

    /** Their next flower into this bed. @return whether it grows there now */
    boolean plant(UUID player, int bed) {
        char f = flower(player);
        if (f == BARE || bed < 0 || bed >= BEDS || beds[bed] != BARE) {
            return false;
        }
        beds[bed] = f;
        String rest = owed.get(player).substring(1);
        if (rest.isEmpty()) {
            owed.remove(player);
        } else {
            owed.put(player, rest);
        }
        return true;
    }

    /** They go home: whatever they still carry is planted for them, as long as there are beds. @return which beds */
    List<Integer> plantAll(UUID player) {
        List<Integer> out = new ArrayList<>();
        for (int n = 0; n < BEDS && flower(player) != BARE; n++) {
            if (plant(player, n)) {
                out.add(n);
            }
        }
        return out;
    }

    /** Whether a flower grows in every bed. */
    boolean full() {
        return planted() == BEDS;
    }

    /**
     * Every bed is full: a golden bush for ever (up to {@value #GOLD}), and the beds begin again.
     *
     * @return whether the garden blooms
     */
    boolean bloom() {
        if (!full()) {
            return false;
        }
        gold = Math.min(GOLD, gold + 1);
        Arrays.fill(beds, BARE);
        return true;
    }

    // ---- kept ----------------------------------------------------------------------------------------------------------------

    /** All of it in one line. */
    String write() {
        List<String> r = new ArrayList<>();
        roses.forEach(a -> r.add(a.id()));
        List<String> o = new ArrayList<>();
        owed.forEach((p, f) -> o.add(p + ":" + f));
        return "roses=" + String.join(",", r) + ";rung=" + (rung ? 1 : 0) + ";day=" + (day == Long.MIN_VALUE ? "" : day) + ";boxes="
                + boxes + ";gifts=" + gifts + ";gold=" + gold + ";beds=" + new String(beds) + ";owed=" + String.join(",", o)
                + (beaten.isEmpty() ? "" : ";beaten=" + masks());
    }

    /** {@code tea:1,ball:0,tiara:0}. */
    private String masks() {
        List<String> out = new ArrayList<>();
        for (CastleActivity a : CastleActivity.values()) {
            out.add(a.id() + ":" + beaten.getOrDefault(a, 0));
        }
        return String.join(",", out);
    }

    /** What {@link #write} wrote; {@code null} or nothing is a castle nobody has finished anything in. */
    static EveningRules read(String line) {
        EveningRules e = new EveningRules();
        for (String part : line == null ? new String[0] : line.split(";")) {
            int at = part.indexOf('=');
            if (at > 0) {
                e.word(part.substring(0, at).trim(), part.substring(at + 1).trim());
            }
        }
        return e;
    }

    private void word(String key, String value) {
        switch (key) {
            case "roses" -> {
                for (String s : value.split(",")) {
                    CastleActivity a = CastleActivity.of(s.trim());
                    if (a != null) {
                        roses.add(a);
                    }
                }
            }
            case "rung" -> rung = value.equals("1");
            case "day" -> day = number(value, Long.MIN_VALUE, Long.MIN_VALUE, Long.MAX_VALUE);
            case "boxes" -> boxes = (int) number(value, 0, 0, 1000);
            case "gifts" -> gifts = (int) number(value, 0, 0, GIFTS);
            case "gold" -> gold = (int) number(value, 0, 0, GOLD);
            case "beds" -> {
                for (int i = 0; i < Math.min(BEDS, value.length()); i++) {
                    beds[i] = FLOWERS.indexOf(value.charAt(i)) < 0 ? BARE : value.charAt(i);
                }
            }
            case "beaten" -> {
                for (String s : value.split(",")) {
                    int at = s.indexOf(':');
                    CastleActivity a = at < 0 ? null : CastleActivity.of(s.substring(0, at).trim());
                    if (a != null) {
                        long n = number(s.substring(at + 1).trim(), 0, Long.MIN_VALUE, Long.MAX_VALUE);
                        if (n > 0 && n <= 7) {
                            beaten.put(a, (int) n);
                        }
                    }
                }
            }
            case "owed" -> {
                for (String s : value.split(",")) {
                    int at = s.indexOf(':');
                    String f = at < 0 ? "" : s.substring(at + 1).toLowerCase(Locale.ROOT).replaceAll("[^" + FLOWERS + "]", "");
                    try {
                        if (!f.isEmpty()) {
                            owed.put(UUID.fromString(s.substring(0, at)), f);
                        }
                    } catch (IllegalArgumentException ignored) {
                        // nobody's
                    }
                }
            }
            default -> {
            }
        }
    }

    private static long number(String s, long none, long least, long most) {
        try {
            return Math.max(least, Math.min(most, Long.parseLong(s)));
        } catch (NumberFormatException e) {
            return none;
        }
    }

    /**
     * What happened while the kept line couldn't be read ({@code since}, begun with nothing) comes on top of it: nothing of
     * either is lost.
     */
    void add(EveningRules since) {
        boolean finale = rung || since.rung;
        roses.addAll(since.roses);
        since.beaten.forEach((a, n) -> beaten.merge(a, n, (x, y) -> x | y));
        rung = finale;
        day = Math.max(day, since.day);
        boxes += since.boxes;
        int all = gifts + since.gifts;
        gold = Math.min(GOLD, gold + since.gold + Math.max(0, all - GIFTS));
        gifts = Math.min(GIFTS, all);
        since.owed.forEach((p, f) -> owed.merge(p, f, String::concat));
        int free = 0;
        for (char c : since.beds) { // a bed both have used: the next free one
            while (c != BARE && free < BEDS && beds[free] != BARE) {
                free++;
            }
            if (c != BARE && free < BEDS) {
                beds[free] = c;
            }
        }
    }

    /** For {@code /hcm games castle status}. */
    String words() {
        List<String> r = new ArrayList<>();
        roses.forEach(a -> r.add(a.id()));
        int hands = owed.values().stream().mapToInt(String::length).sum();
        return "evening: roses lit " + (r.isEmpty() ? "none" : String.join(", ", r)) + (rung ? " (the bell was rung)" : ready()
                ? " (the bell waits)" : "") + "; garden " + planted() + "/" + BEDS + " flowers" + (hands > 0 ? " and " + hands
                + " to plant" : "") + ", " + gold + "/" + GOLD + " golden bushes; tower room " + gifts + "/" + GIFTS + " gifts"
                + (boxes > 0 ? ", " + boxes + " box" + (boxes == 1 ? "" : "es") + " to open" : "")
                + (beaten.isEmpty() ? "" : "; finished (1 turtle, 2 rabbit, 4 fox) " + masks());
    }
}
