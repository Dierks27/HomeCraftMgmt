package com.dierks.homecraft.food.farm;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 0.63.0: the farm's settings, {@code food.farm} in config.yml, read the way {@code ChristmasConfig} reads Christmas's:
 * never throws, a missing key is the shipped value without a word, and a value that can't be used gives one WARN naming
 * the key and is squeezed into its range (or the shipped value is kept).
 *
 * @param enabled             the switch: off, no seeds drop and nothing new is planted (plants already growing stay
 *                            and can be broken; nothing is lost)
 * @param worlds              the worlds the farm is in; empty: the economy's worlds ({@code worlds.economy_enabled})
 * @param growMinutes         about how long a plant takes from sprout to ripe
 * @param grassChance         the chance breaking short grass or a fern drops a seed
 * @param tallGrassChance     the chance breaking tall grass or a large fern drops one
 * @param villageChestChance  the chance a village house's chest has a few seeds in it
 * @param riceNeedsWater      whether rice is only planted with water within 4 blocks (as farmland is kept wet)
 * @param rightClickHarvest   whether right-clicking a ripe plant picks it
 * @param maxPlantsPerChunk   the most plants one chunk holds (each is a few display entities)
 */
public record FarmSettings(boolean enabled, List<String> worlds, double growMinutes, double grassChance,
                           double tallGrassChance, double villageChestChance, boolean riceNeedsWater,
                           boolean rightClickHarvest, int maxPlantsPerChunk) {

    /** Where the section lives in config.yml. */
    public static final String PATH = "food.farm";

    /** The ranges. */
    static final double MIN_GROW = 1;
    static final double MAX_GROW = 24 * 60;
    static final int MIN_PER_CHUNK = 1;
    static final int MAX_PER_CHUNK = 1024;

    /** The shipped settings. */
    public static final FarmSettings DEFAULTS = new FarmSettings(true, List.of(), 20, 0.06, 0.08, 0.5, true, true,
            128);
    /** Until config.yml is read: the shipped settings, switched off. */
    public static final FarmSettings OFF = DEFAULTS.withEnabled(false);

    public FarmSettings {
        worlds = List.copyOf(worlds);
    }

    /** The same, switched on or off. */
    public FarmSettings withEnabled(boolean on) {
        return new FarmSettings(on, worlds, growMinutes, grassChance, tallGrassChance, villageChestChance,
                riceNeedsWater, rightClickHarvest, maxPlantsPerChunk);
    }

    /** The worlds that decide where the farm is: its own list, or the economy's when that is empty. */
    public List<String> deciding(List<String> economyWorlds) {
        return worlds.isEmpty() ? (economyWorlds == null ? List.of() : List.copyOf(economyWorlds)) : worlds;
    }

    /**
     * What a player is told when their seeds won't grow in the world they stand in (pure): where they do grow, by the
     * names of the worlds that are on this server; and when none of the worlds named in the config is, that it is the
     * settings that are wrong and who can put them right. A fresh server whose world was not called "world" refused
     * every seed with "Nothing grows from these seeds in this world." and nothing to go by.
     *
     * @param serverWorlds the names of the worlds on the server
     */
    public String notHere(List<String> economyWorlds, java.util.Collection<String> serverWorlds) {
        List<String> real = new ArrayList<>();
        for (String w : deciding(economyWorlds)) {
            for (String s : serverWorlds) {
                if (w != null && w.equalsIgnoreCase(s) && !real.contains(s)) {
                    real.add(s);
                }
            }
        }
        if (real.isEmpty()) {
            return "Seeds can't grow here yet: the farm isn't set up for this world. Ask an admin.";
        }
        return "Seeds don't grow in this world. They grow in: " + String.join(", ", real) + ".";
    }

    /**
     * What an admin is told on top of {@link #notHere}: the world's name, the setting that leaves it out and what it
     * says now, and how to put it in.
     */
    public String adminHint(String world, List<String> economyWorlds) {
        boolean own = !worlds.isEmpty();
        String key = own ? PATH + ".worlds" : "worlds.economy_enabled";
        return "The farm is not on in the world '" + world + "': " + key + " in config.yml is ["
                + String.join(", ", deciding(economyWorlds)) + "]. Add " + world + " to it"
                + (own ? "" : " (or name the farm's own worlds in " + PATH + ".worlds)") + ", then /hcm reload.";
    }

    /** Whether the farm is in {@code world}, the economy's worlds being {@code economyWorlds}. */
    public boolean inWorld(String world, List<String> economyWorlds) {
        if (world == null) {
            return false;
        }
        List<String> list = worlds.isEmpty() ? (economyWorlds == null ? List.of() : economyWorlds) : worlds;
        if (list.isEmpty()) {
            return true; // nothing named anywhere: every world
        }
        for (String w : list) {
            if (w != null && w.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    /** The settings from {@code root} (the whole config.yml), WARNs to {@code warn} (may be null). */
    public static FarmSettings parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        FarmSettings d = DEFAULTS;
        if (root == null) {
            return d;
        }
        boolean enabled = root.getBoolean(PATH + ".enabled", d.enabled());
        List<String> worlds = new ArrayList<>();
        Object rawWorlds = root.get(PATH + ".worlds");
        if (rawWorlds instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    worlds.add(String.valueOf(o).trim());
                }
            }
        } else if (rawWorlds instanceof String s && !s.isBlank()) {
            worlds.add(s.trim());
        } else if (rawWorlds != null) {
            w.accept(PATH + ".worlds should be a list of world names - using the economy's worlds.");
        }
        double grow = number(root, "grow_minutes", d.growMinutes(), MIN_GROW, MAX_GROW, w);
        double grass = number(root, "grass_seed_chance", d.grassChance(), 0, 1, w);
        double tall = number(root, "tall_grass_seed_chance", d.tallGrassChance(), 0, 1, w);
        double village = number(root, "village_chest_chance", d.villageChestChance(), 0, 1, w);
        boolean rice = root.getBoolean(PATH + ".rice_needs_water", d.riceNeedsWater());
        boolean pick = root.getBoolean(PATH + ".right_click_harvest", d.rightClickHarvest());
        int perChunk = (int) Math.round(number(root, "max_plants_per_chunk", d.maxPlantsPerChunk(), MIN_PER_CHUNK,
                MAX_PER_CHUNK, w));
        return new FarmSettings(enabled, worlds, grow, grass, tall, village, rice, pick, perChunk);
    }

    /** A number in [min, max]; missing is {@code def}, not a number is {@code def} with a WARN, out of range squeezed. */
    static double number(ConfigurationSection root, String key, double def, double min, double max,
                         Consumer<String> warn) {
        Object raw = root.get(PATH + "." + key);
        if (raw == null) {
            return def;
        }
        double v;
        if (raw instanceof Number n) {
            v = n.doubleValue();
        } else {
            try {
                v = Double.parseDouble(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                warn.accept(PATH + "." + key + " '" + raw + "' is not a number - using " + fmt(def) + ".");
                return def;
            }
        }
        if (Double.isNaN(v)) {
            warn.accept(PATH + "." + key + " is not a number - using " + fmt(def) + ".");
            return def;
        }
        if (v < min || v > max) {
            double c = Math.max(min, Math.min(max, v));
            warn.accept(PATH + "." + key + " " + fmt(v) + " is outside " + fmt(min) + "-" + fmt(max) + " - using "
                    + fmt(c) + ".");
            return c;
        }
        return v;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : String.format(Locale.ROOT, "%s", v);
    }
}
