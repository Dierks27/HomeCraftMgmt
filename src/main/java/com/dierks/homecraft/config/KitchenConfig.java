package com.dierks.homecraft.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Reads {@code kitchen:}, the Kitchen's settings (0.63), the way {@link ChristmasConfig} reads Christmas's: it never
 * throws, and gives one WARN naming the key for each problem. A missing key reads as the shipped value, so a config.yml
 * without the section (or with the bundled one) parses to {@link Kitchen#DEFAULTS} without a WARN. The section comes
 * into an older config.yml through the backfill.
 */
public final class KitchenConfig {

    /** Where the section lives in config.yml. */
    public static final String PATH = "kitchen";

    /** A treat's length when {@code effect_seconds} sets it for every food (0 keeps each food's own). */
    static final int MIN_SECONDS = 5;
    static final int MAX_SECONDS = 60;

    private KitchenConfig() {
    }

    /**
     * The Kitchen's settings.
     *
     * @param enabled       the switch: off, no Kitchen recipe is registered and no food gives its treat (foods already
     *                      made can still be eaten; they fill you up as before)
     * @param effects       whether the foods with a treat give it (a short Speed, Jump Boost, Night Vision ...)
     * @param effectSeconds 0: each treat lasts its food's own time (10-60 s); 5-60: every treat lasts this long
     * @param disabled      dish ids left out: no recipe makes them and they give no treat
     * @param bookPictures  0.64.0: whether the Kitchen's recipes carry the foods' pack pictures (their results, and the
     *                      Kitchen ingredients they take), so the recipe book and JEI show a pizza and not a pumpkin
     *                      pie. Only while HCM's models are in the pack; a player without the pack sees the
     *                      missing-model cube in the recipe book when it is on
     */
    public record Kitchen(boolean enabled, boolean effects, int effectSeconds, Set<String> disabled,
                          boolean bookPictures) {

        /** The shipped settings. */
        public static final Kitchen DEFAULTS = new Kitchen(true, true, 0, Set.of(), true);
        /** Until config.yml has been read: switched off. */
        public static final Kitchen OFF = new Kitchen(false, true, 0, Set.of(), true);

        /** The settings with the shipped {@code book_pictures} (on). */
        public Kitchen(boolean enabled, boolean effects, int effectSeconds, Set<String> disabled) {
            this(enabled, effects, effectSeconds, disabled, true);
        }

        public Kitchen {
            disabled = disabled == null ? Set.of() : Collections.unmodifiableSet(new TreeSet<>(disabled));
        }

        /** Whether {@code id} is made and gives its treat (the Kitchen on and the dish not left out). */
        public boolean on(String id) {
            return enabled && !disabled.contains(id);
        }
    }

    /**
     * The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null).
     * {@code known} says which ids are dishes, so a misspelt id in {@code disabled} gets a WARN.
     */
    public static Kitchen parse(ConfigurationSection root, Predicate<String> known, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        Kitchen d = Kitchen.DEFAULTS;
        if (root == null) {
            return d;
        }
        boolean enabled = root.getBoolean(PATH + ".enabled", d.enabled());
        boolean effects = root.getBoolean(PATH + ".effects", d.effects());
        int seconds = d.effectSeconds();
        Object raw = root.get(PATH + ".effect_seconds");
        if (raw instanceof Number n) {
            seconds = n.intValue();
        } else if (raw != null) {
            try {
                seconds = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                w.accept(PATH + ".effect_seconds '" + raw + "' is not a whole number; using " + d.effectSeconds()
                        + " (each food's own).");
                seconds = d.effectSeconds();
            }
        }
        if (seconds != 0 && (seconds < MIN_SECONDS || seconds > MAX_SECONDS)) {
            int clamped = seconds < 0 ? 0 : Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
            w.accept(PATH + ".effect_seconds " + seconds + " is outside " + MIN_SECONDS + "-" + MAX_SECONDS
                    + " (or 0 for each food's own); using " + clamped + ".");
            seconds = clamped;
        }
        Set<String> disabled = new TreeSet<>();
        List<String> unknown = new ArrayList<>();
        Object list = root.get(PATH + ".disabled");
        if (list != null && !(list instanceof List<?>)) {
            w.accept(PATH + ".disabled should be a list of food ids, e.g. [taco, sushi_roll]; nothing left out.");
        } else {
            for (String s : root.getStringList(PATH + ".disabled")) {
                String id = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
                if (id.isEmpty()) {
                    continue;
                }
                if (known != null && !known.test(id)) {
                    unknown.add(id);
                }
                disabled.add(id);
            }
        }
        if (!unknown.isEmpty()) {
            w.accept(PATH + ".disabled names no such food: " + String.join(", ", unknown)
                    + " (/hcm food list shows the ids).");
        }
        boolean bookPictures = d.bookPictures();
        Object pictures = root.get(PATH + ".book_pictures");
        if (pictures instanceof Boolean b) {
            bookPictures = b;
        } else if (pictures != null) {
            String word = String.valueOf(pictures).trim().toLowerCase(Locale.ROOT);
            if (word.equals("true") || word.equals("false")) {
                bookPictures = word.equals("true");
            } else {
                w.accept(PATH + ".book_pictures '" + pictures + "' is not true or false; using " + d.bookPictures()
                        + ".");
            }
        }
        return new Kitchen(enabled, effects, seconds, disabled, bookPictures);
    }
}
