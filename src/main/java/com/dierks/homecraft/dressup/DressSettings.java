package com.dierks.homecraft.dressup;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * {@code dressup:}, the Wardrobe's settings, read the way {@code config.KitchenConfig} reads the Kitchen's: it never
 * throws, and gives one WARN naming the key for each problem. A missing key reads as the shipped value, so a config.yml
 * without the section (or with the bundled one) parses to {@link #DEFAULTS} without a WARN. The section comes into an
 * older config.yml through the backfill.
 *
 * @param enabled the switch: off, nobody is dressed and the Wardrobe says it is closed (what is owned is kept)
 * @param worlds  the worlds an outfit is worn in (lower case); empty: the economy's worlds
 * @param showIn  the world games an outfit is shown in, by equipment packets only ({@code clubhouse}, {@code hub},
 *                {@code castle})
 * @param mirror  whether the mirror stands in the Clubhouse
 * @param houseMirror whether the Wardrobe Mirror for a house can be crafted and put up (the ones that stand stay)
 * @param prices  each sold piece's price in tokens (0: not sold)
 * @param goals   how many each picture goal takes
 */
public record DressSettings(boolean enabled, Set<String> worlds, Set<String> showIn, boolean mirror,
                            boolean houseMirror, Map<String, Integer> prices, Map<Goal, Integer> goals) {

    /** Where the section lives in config.yml. */
    public static final String PATH = "dressup";
    /** The most a piece costs, and a goal takes. */
    static final int MAX_PRICE = 10_000;
    static final int MAX_GOAL = 10_000;

    /** The shipped settings. */
    public static final DressSettings DEFAULTS = new DressSettings(true, Set.of(), Set.of("clubhouse", "hub", "castle"), true,
            true, shippedPrices(), shippedGoals());
    /** Until config.yml has been read: switched off. */
    public static final DressSettings OFF = new DressSettings(false, Set.of(), Set.of(), false, false,
            shippedPrices(), shippedGoals());

    public DressSettings {
        worlds = Collections.unmodifiableSet(new TreeSet<>(worlds == null ? Set.of() : worlds));
        showIn = Collections.unmodifiableSet(new TreeSet<>(showIn == null ? Set.of() : showIn));
        prices = Collections.unmodifiableMap(new LinkedHashMap<>(prices == null ? Map.of() : prices));
        goals = Collections.unmodifiableMap(new EnumMap<>(goals == null || goals.isEmpty() ? shippedGoals() : goals));
    }

    /** The catalog's own prices: every piece that is sold. */
    static Map<String, Integer> shippedPrices() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Piece p : DressCatalog.ALL) {
            if (p.sold()) {
                out.put(p.id(), p.price());
            }
        }
        return out;
    }

    /** The goals' own targets (the mirror's is always 1). */
    static Map<Goal, Integer> shippedGoals() {
        Map<Goal, Integer> out = new EnumMap<>(Goal.class);
        for (Goal g : Goal.values()) {
            out.put(g, g.target());
        }
        return out;
    }

    /** Whether the Wardrobe Mirror can be crafted and put up: dress-up is on, and so is its own switch. */
    public boolean makesMirrors() {
        return enabled && houseMirror;
    }

    /** What {@code piece} costs in tokens now: 0 for a starter or a piece that is not sold. */
    public int price(Piece piece) {
        if (piece == null || piece.starter()) {
            return 0;
        }
        return Math.max(0, prices.getOrDefault(piece.id(), piece.price()));
    }

    /** How many {@code goal} takes now. */
    public int target(Goal goal) {
        return goal == Goal.MIRROR ? 1 : Math.max(1, goals.getOrDefault(goal, goal.target()));
    }

    /**
     * The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null).
     */
    public static DressSettings parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        DressSettings d = DEFAULTS;
        if (root == null) {
            return d;
        }
        boolean enabled = bool(root, PATH + ".enabled", d.enabled(), w);
        boolean mirror = bool(root, PATH + ".mirror", d.mirror(), w);
        boolean houseMirror = bool(root, PATH + ".house_mirror", d.houseMirror(), w);
        Set<String> worlds = names(root, PATH + ".worlds", d.worlds(), w);
        Set<String> showIn = names(root, PATH + ".show_in", d.showIn(), w);
        Map<String, Integer> prices = new LinkedHashMap<>(d.prices());
        ConfigurationSection ps = root.getConfigurationSection(PATH + ".prices");
        if (ps != null) {
            for (String key : ps.getKeys(false)) {
                String id = key.trim().toLowerCase(Locale.ROOT);
                Piece piece = DressCatalog.get(id);
                if (piece == null) {
                    w.accept(PATH + ".prices names no such piece: " + key + " (/hcm wardrobe list shows the ids).");
                    continue;
                }
                if (piece.starter()) {
                    w.accept(PATH + ".prices." + key + ": everyone starts with the " + piece.name() + "; it has no"
                            + " price.");
                    continue;
                }
                prices.put(id, number(root, PATH + ".prices." + key, piece.price(), 0, MAX_PRICE, w));
            }
        } else if (root.contains(PATH + ".prices")) {
            w.accept(PATH + ".prices should be a list of piece: price lines; using the shipped prices.");
        }
        Map<Goal, Integer> goals = new EnumMap<>(d.goals());
        ConfigurationSection gs = root.getConfigurationSection(PATH + ".goals");
        if (gs != null) {
            for (String key : gs.getKeys(false)) {
                Goal goal = Goal.of(key.trim());
                if (goal == null || goal == Goal.MIRROR) {
                    w.accept(PATH + ".goals names no such goal: " + key + " (flowers, animals, jumps, tiara, teas, dances,"
                            + " fish).");
                    continue;
                }
                goals.put(goal, number(root, PATH + ".goals." + key, goal.target(), 1, MAX_GOAL, w));
            }
        } else if (root.contains(PATH + ".goals")) {
            w.accept(PATH + ".goals should be a list of goal: number lines; using the shipped numbers.");
        }
        return new DressSettings(enabled, worlds, showIn, mirror, houseMirror, prices, goals);
    }

    static boolean bool(ConfigurationSection root, String path, boolean shipped, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        if (raw instanceof Boolean b) {
            return b;
        }
        String word = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (word.equals("true") || word.equals("false")) {
            return word.equals("true");
        }
        w.accept(path + " '" + raw + "' is not true or false; using " + shipped + ".");
        return shipped;
    }

    static int number(ConfigurationSection root, String path, int shipped, int min, int max, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        int n;
        if (raw instanceof Number num) {
            n = num.intValue();
        } else {
            try {
                n = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                w.accept(path + " '" + raw + "' is not a whole number; using " + shipped + ".");
                return shipped;
            }
        }
        if (n < min || n > max) {
            int clamped = Math.max(min, Math.min(max, n));
            w.accept(path + " " + n + " is outside " + min + "-" + max + "; using " + clamped + ".");
            return clamped;
        }
        return n;
    }

    static Set<String> names(ConfigurationSection root, String path, Set<String> shipped, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        if (!(raw instanceof List<?>)) {
            w.accept(path + " should be a list, e.g. [world, world_nether]; using " + shipped + ".");
            return shipped;
        }
        Set<String> out = new TreeSet<>();
        for (String s : root.getStringList(path)) {
            if (s != null && !s.isBlank()) {
                out.add(s.trim().toLowerCase(Locale.ROOT));
            }
        }
        return out;
    }
}
