package com.dierks.homecraft.angel;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * The {@code snow_angels:} section of config.yml. A value that can't be read is said once and the shipped one is used.
 *
 * @param enabled   whether there are any
 * @param tap       lying down by a tap on snow (false: only by {@code /hcm angel})
 * @param wandSnow  the wand's Snow spell leaves a little snow to lie in
 * @param days      how long an angel stays at most
 * @param perPlayer how many one player has at most, the oldest going first
 * @param perChunk  how many lie in one chunk at most
 */
public record AngelSettings(boolean enabled, boolean tap, boolean wandSnow, int days, int perPlayer, int perChunk) {

    static final String PATH = "snow_angels";
    public static final AngelSettings DEFAULTS = new AngelSettings(true, true, true, 7, 12, 6);

    /** The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null). */
    public static AngelSettings parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        AngelSettings d = DEFAULTS;
        if (root == null) {
            return d;
        }
        return new AngelSettings(
                bool(root, PATH + ".enabled", d.enabled, w),
                bool(root, PATH + ".tap", d.tap, w),
                bool(root, PATH + ".wand_snow", d.wandSnow, w),
                whole(root, PATH + ".days", d.days, 1, 60, w),
                whole(root, PATH + ".per_player", d.perPlayer, 1, 100, w),
                whole(root, PATH + ".per_chunk", d.perChunk, 1, 40, w));
    }

    private static boolean bool(ConfigurationSection root, String path, boolean shipped, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        String word = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
        if (word.equals("true") || word.equals("false")) {
            return word.equals("true");
        }
        w.accept(path + " '" + raw + "' is not true or false; using " + shipped + ".");
        return shipped;
    }

    private static int whole(ConfigurationSection root, String path, int shipped, int min, int max, Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        int n;
        try {
            n = raw instanceof Number num ? num.intValue() : Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            w.accept(path + " '" + raw + "' is not a whole number; using " + shipped + ".");
            return shipped;
        }
        if (n < min || n > max) {
            int clamped = Math.max(min, Math.min(max, n));
            w.accept(path + " " + n + " is outside " + min + "-" + max + "; using " + clamped + ".");
            return clamped;
        }
        return n;
    }
}
