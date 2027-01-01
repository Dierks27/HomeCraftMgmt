package com.dierks.homecraft.config;

import com.dierks.homecraft.wand.Spell;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reads {@code wand:}, the Magic Wand's settings, the way {@link KitchenConfig} reads the Kitchen's: it never throws, and
 * gives one WARN naming the key for each problem. A missing key reads as the shipped value, so a config.yml without the
 * section (or with the bundled one) parses to {@link Wand#DEFAULTS} without a WARN. The section comes into an older
 * config.yml through the backfill.
 */
public final class WandConfig {

    /** Where the section lives in config.yml. */
    public static final String PATH = "wand";

    /** A spell's cooldown is kept within this (seconds): never so short a held button floods, never a day. */
    public static final double MIN_COOLDOWN = 0.5;
    public static final double MAX_COOLDOWN = 3600;
    /** Grow is a treat, not a farm: its cooldown never goes below this (seconds). */
    public static final double MIN_GROW_COOLDOWN = 5;
    /** The durations' ranges (seconds). */
    static final int MIN_SECONDS = 3;
    static final int MAX_BLOOM = 60;
    static final int MAX_SHEEP = 300;
    static final int MAX_SIZE = 120;
    static final int MAX_FLOAT = 15;
    static final int MAX_DANCE = 60;

    private WandConfig() {
    }

    /**
     * One spell's switch and cooldown.
     *
     * @param enabled         off: the spell is left out of the wheel and the Spell School skips it
     * @param cooldownSeconds how long before it can be cast again
     */
    public record SpellSetting(boolean enabled, double cooldownSeconds) {
    }

    /**
     * The wand's settings.
     *
     * @param enabled      the switch: off, a wand does nothing and its recipe is not registered
     * @param worlds       the worlds the wand works in; empty: the economy's worlds ({@code worlds.economy_enabled}).
     *                     Never a Games world, whatever is named here
     * @param bloomSeconds how long Bloom's flowers stand
     * @param sheepSeconds how long a sheep is a rainbow
     * @param sizeSeconds  how long Tiny and Giant last
     * @param floatSeconds how long Float's slow fall lasts
     * @param danceSeconds how long an animal dances (to the end of the tune's bar)
     * @param bubblesWash  whether Bubbles wash other spells off
     * @param sneakScroll  whether sneaking and turning the hotbar with the wand in hand dials through the spells
     * @param spells       each spell's switch and cooldown
     */
    public record Wand(boolean enabled, List<String> worlds, int bloomSeconds, int sheepSeconds, int sizeSeconds,
                       int floatSeconds, int danceSeconds, boolean bubblesWash, boolean sneakScroll, Map<Spell, SpellSetting> spells) {

        /** The shipped settings. */
        public static final Wand DEFAULTS = new Wand(true, List.of(), 12, 60, 30, 6, 16, true, true, shipped());
        /** Until config.yml has been read: switched off. */
        public static final Wand OFF = new Wand(false, List.of(), 12, 60, 30, 6, 16, true, true, shipped());

        public Wand {
            worlds = worlds == null ? List.of() : List.copyOf(worlds);
            Map<Spell, SpellSetting> all = new EnumMap<>(Spell.class);
            for (Spell s : Spell.values()) {
                SpellSetting given = spells == null ? null : spells.get(s);
                all.put(s, given != null ? given : new SpellSetting(true, s.cooldown()));
            }
            spells = Collections.unmodifiableMap(all);
        }

        /** Whether {@code spell} can be cast and learned (the wand on and the spell not switched off). */
        public boolean on(Spell spell) {
            return enabled && spell != null && spells.get(spell).enabled();
        }

        /** {@code spell}'s cooldown in milliseconds. */
        public long cooldownMs(Spell spell) {
            return Math.round(spells.get(spell).cooldownSeconds() * 1000);
        }

        /**
         * Whether the wand works in {@code world} by name: one of {@link #worlds}, or with none named one of
         * {@code economyWorlds}, or with nothing named anywhere every world. (A Games world is refused before this is
         * asked: {@code wand.WandRules#cast}.)
         */
        public boolean inWorld(String world, List<String> economyWorlds) {
            if (world == null) {
                return false;
            }
            List<String> list = worlds.isEmpty() ? (economyWorlds == null ? List.of() : economyWorlds) : worlds;
            if (list.isEmpty()) {
                return true;
            }
            for (String w : list) {
                if (w != null && w.equalsIgnoreCase(world)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static Map<Spell, SpellSetting> shipped() {
        Map<Spell, SpellSetting> out = new EnumMap<>(Spell.class);
        for (Spell s : Spell.values()) {
            out.put(s, new SpellSetting(true, s.cooldown()));
        }
        return out;
    }

    /** The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null). */
    public static Wand parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        Wand d = Wand.DEFAULTS;
        if (root == null) {
            return d;
        }
        boolean enabled = bool(root, PATH + ".enabled", d.enabled(), w);
        List<String> worlds = new ArrayList<>();
        Object list = root.get(PATH + ".worlds");
        if (list != null && !(list instanceof List<?>)) {
            w.accept(PATH + ".worlds should be a list of world names, e.g. [world]; using the economy's worlds.");
        } else {
            for (String s : root.getStringList(PATH + ".worlds")) {
                if (s != null && !s.isBlank()) {
                    worlds.add(s.trim());
                }
            }
        }
        int bloom = seconds(root, PATH + ".bloom_seconds", d.bloomSeconds(), MAX_BLOOM, w);
        int sheep = seconds(root, PATH + ".rainbow_sheep_seconds", d.sheepSeconds(), MAX_SHEEP, w);
        int size = seconds(root, PATH + ".size_seconds", d.sizeSeconds(), MAX_SIZE, w);
        int floaty = seconds(root, PATH + ".float_seconds", d.floatSeconds(), MAX_FLOAT, w);
        int dance = seconds(root, PATH + ".dance_seconds", d.danceSeconds(), MAX_DANCE, w);
        boolean wash = bool(root, PATH + ".bubbles_wash", d.bubblesWash(), w);
        boolean sneakScroll = bool(root, PATH + ".sneak_scroll", d.sneakScroll(), w);
        Map<Spell, SpellSetting> spells = new EnumMap<>(Spell.class);
        for (Spell s : Spell.values()) {
            String at = PATH + ".spells." + s.id();
            boolean on = bool(root, at + ".enabled", true, w);
            double min = s == Spell.GROW ? MIN_GROW_COOLDOWN : MIN_COOLDOWN;
            double cooldown = s.cooldown();
            Object raw = root.get(at + ".cooldown_seconds");
            if (raw instanceof Number n) {
                cooldown = n.doubleValue();
            } else if (raw != null) {
                try {
                    cooldown = Double.parseDouble(String.valueOf(raw).trim());
                } catch (NumberFormatException e) {
                    w.accept(at + ".cooldown_seconds '" + raw + "' is not a number; using " + trim(s.cooldown())
                            + ".");
                }
            }
            if (Double.isNaN(cooldown) || cooldown < min || cooldown > MAX_COOLDOWN) {
                double clamped = Double.isNaN(cooldown) ? s.cooldown() : Math.max(min, Math.min(MAX_COOLDOWN, cooldown));
                w.accept(at + ".cooldown_seconds " + trim(cooldown) + " is outside " + trim(min) + "-"
                        + trim(MAX_COOLDOWN) + "; using " + trim(clamped) + ".");
                cooldown = clamped;
            }
            spells.put(s, new SpellSetting(on, cooldown));
        }
        ConfigurationSection named = root.getConfigurationSection(PATH + ".spells");
        if (named != null) {
            List<String> unknown = new ArrayList<>();
            for (String key : named.getKeys(false)) {
                if (Spell.byId(key) == null) {
                    unknown.add(key.toLowerCase(Locale.ROOT));
                }
            }
            if (!unknown.isEmpty()) {
                w.accept(PATH + ".spells names no such spell: " + String.join(", ", unknown) + " (the spells are "
                        + String.join(", ", Spell.ids()) + ").");
            }
        }
        return new Wand(enabled, worlds, bloom, sheep, size, floaty, dance, wash, sneakScroll, spells);
    }

    private static boolean bool(ConfigurationSection root, String path, boolean fallback, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return fallback;
        }
        if (raw instanceof Boolean b) {
            return b;
        }
        String word = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (word.equals("true") || word.equals("false")) {
            return word.equals("true");
        }
        w.accept(path + " '" + raw + "' is not true or false; using " + fallback + ".");
        return fallback;
    }

    private static int seconds(ConfigurationSection root, String path, int fallback, int max, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return fallback;
        }
        int value;
        if (raw instanceof Number n) {
            value = n.intValue();
        } else {
            try {
                value = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                w.accept(path + " '" + raw + "' is not a whole number; using " + fallback + ".");
                return fallback;
            }
        }
        if (value < MIN_SECONDS || value > max) {
            int clamped = Math.max(MIN_SECONDS, Math.min(max, value));
            w.accept(path + " " + value + " is outside " + MIN_SECONDS + "-" + max + "; using " + clamped + ".");
            return clamped;
        }
        return value;
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
