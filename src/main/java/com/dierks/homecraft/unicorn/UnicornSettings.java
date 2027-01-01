package com.dierks.homecraft.unicorn;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * {@code unicorn:}, the unicorn's settings, read like {@code dressup.DressSettings}: never throws, one WARN naming the key
 * for each problem, a missing key is the shipped value. The section comes into an older config.yml through the backfill.
 *
 * @param enabled      the switch: off, nobody can call one and any that are out are sent away
 * @param price        its price in tokens in the Wardrobe (0: only an admin gives it)
 * @param worlds       the worlds it comes to (lower case); empty: the economy's worlds. Never a Games world.
 * @param speed        its movement speed (a vanilla horse's is 0.1125 to 0.3375)
 * @param jump         its jump strength (a vanilla horse's is 0.4 to 1.0)
 * @param horn         whether the horn (a display entity that rides along) is shown
 * @param hornForward  how far in front of the saddle the horn stands (blocks)
 * @param hornUp       how far over the saddle (blocks)
 * @param trail        sparkles behind it when it moves, and the long band behind a glide ({@link UnicornTrail})
 * @param flowers      flowers that bloom behind it for a moment (display entities, never blocks)
 * @param follow       whether it walks after its owner on foot
 * @param comeDistance called from further away than this it is sent away and appears beside its rider again (blocks)
 * @param glide        whether it floats down on its wings and no fall, fire or lava hurts its rider
 * @param glideDown    how fast it comes down in a glide (blocks a second)
 * @param glideForward how fast it goes forward in one (blocks a second)
 * @param climb        how high a step it just walks up (blocks)
 * @param wings        whether its wings (display entities that ride along) are shown
 * @param rainbowDye   whether the Rainbow Dye can be crafted
 * @param softLanding  with {@code glide} off: whether a rider on it takes no fall damage at all (false: what a rider on any
 *                     horse takes)
 * @param goodbye      whether its flute, played beside it, sends it away
 * @param needs        whether it now and then needs its doctor ({@link UnicornNeeds})
 */
public record UnicornSettings(boolean enabled, int price, Set<String> worlds, double speed, double jump, boolean horn,
                              double hornForward, double hornUp, boolean trail, boolean flowers, boolean follow,
                              int comeDistance, boolean glide, double glideDown, double glideForward,
                              double climb, boolean wings, boolean rainbowDye, boolean softLanding,
                              boolean goodbye, boolean needs) {

    /** Where the section lives in config.yml. */
    public static final String PATH = "unicorn";

    /**
     * The shipped settings: a gentle trot (a slow vanilla horse), a high soft jump, two blocks up in a step, and down
     * from anywhere on its wings (no slower than 3.2 blocks a second: {@link GlideRules#LEAST}).
     */
    public static final UnicornSettings DEFAULTS = new UnicornSettings(true, 150, Set.of(), 0.2, 0.6, true, 1.1, 0.64,
            true, true, true, 24, true, 3.2, 9.5, 2.0, true, true, false, true, true);
    /** Until config.yml has been read: switched off. */
    public static final UnicornSettings OFF = new UnicornSettings(false, 0, Set.of(), 0.2, 0.6, true, 1.1, 0.64, true,
            true, true, 24, false, 3.2, 9.5, 2.0, true, false, false, true, false);

    public UnicornSettings {
        worlds = Collections.unmodifiableSet(new TreeSet<>(worlds == null ? Set.of() : worlds));
    }

    /** The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null). */
    public static UnicornSettings parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        UnicornSettings d = DEFAULTS;
        if (root == null) {
            return d;
        }
        return new UnicornSettings(
                bool(root, PATH + ".enabled", d.enabled(), w),
                whole(root, PATH + ".price", d.price(), 0, 100_000, w),
                names(root, PATH + ".worlds", d.worlds(), w),
                decimal(root, PATH + ".speed", d.speed(), 0.05, 0.4, w),
                decimal(root, PATH + ".jump", d.jump(), 0.3, 1.0, w),
                bool(root, PATH + ".horn", d.horn(), w),
                decimal(root, PATH + ".horn_forward", d.hornForward(), -2.0, 3.0, w),
                decimal(root, PATH + ".horn_up", d.hornUp(), -2.0, 3.0, w),
                bool(root, PATH + ".trail", d.trail(), w),
                bool(root, PATH + ".flowers", d.flowers(), w),
                bool(root, PATH + ".follow", d.follow(), w),
                whole(root, PATH + ".come_distance", d.comeDistance(), 6, 128, w),
                bool(root, PATH + ".glide", d.glide(), w),
                decimal(root, PATH + ".glide_down", d.glideDown(), 3.2, 10.0, w),
                decimal(root, PATH + ".glide_forward", d.glideForward(), 2.0, 14.0, w),
                decimal(root, PATH + ".climb", d.climb(), 1.0, 3.0, w),
                bool(root, PATH + ".wings", d.wings(), w),
                bool(root, PATH + ".rainbow_dye", d.rainbowDye(), w),
                bool(root, PATH + ".soft_landing", d.softLanding(), w),
                bool(root, PATH + ".goodbye", d.goodbye(), w),
                bool(root, PATH + ".needs", d.needs(), w));
    }

    private static boolean bool(ConfigurationSection root, String path, boolean shipped, Consumer<String> w) {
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

    private static int whole(ConfigurationSection root, String path, int shipped, int min, int max,
                             Consumer<String> w) {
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

    private static double decimal(ConfigurationSection root, String path, double shipped, double min, double max,
                                  Consumer<String> w) {
        Object raw = root.get(path);
        if (raw == null) {
            return shipped;
        }
        double n;
        if (raw instanceof Number num) {
            n = num.doubleValue();
        } else {
            try {
                n = Double.parseDouble(String.valueOf(raw).trim());
            } catch (NumberFormatException e) {
                w.accept(path + " '" + raw + "' is not a number; using " + shipped + ".");
                return shipped;
            }
        }
        if (Double.isNaN(n) || n < min || n > max) {
            double clamped = Double.isNaN(n) ? shipped : Math.max(min, Math.min(max, n));
            w.accept(path + " " + raw + " is outside " + min + "-" + max + "; using " + clamped + ".");
            return clamped;
        }
        return n;
    }

    private static Set<String> names(ConfigurationSection root, String path, Set<String> shipped, Consumer<String> w) {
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
