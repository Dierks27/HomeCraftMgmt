package com.dierks.homecraft.emote;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * The {@code emotes:} section of config.yml. A value that can't be read is said once and the shipped one is used.
 *
 * @param enabled whether there are any
 * @param view    what one sees of one's own
 * @param answers whether Pip and the others answer
 */
public record EmoteSettings(boolean enabled, View view, boolean answers) {

    /** What somebody sees of their own move. */
    public enum View {
        /** Their own two arms while somebody is in front of them, else themselves from the front. */
        AUTO,
        /** Always from their own eyes. */
        EYES,
        /** Always themselves from the front, but for a high five. */
        FRONT
    }

    static final String PATH = "emotes";
    public static final EmoteSettings DEFAULTS = new EmoteSettings(true, View.AUTO, true);

    /** The section's settings from {@code root} (the whole config.yml), its WARNs to {@code warn} (may be null). */
    public static EmoteSettings parse(ConfigurationSection root, Consumer<String> warn) {
        Consumer<String> w = warn == null ? s -> {
        } : warn;
        if (root == null) {
            return DEFAULTS;
        }
        return new EmoteSettings(bool(root, PATH + ".enabled", DEFAULTS.enabled, w), view(root, w),
                bool(root, PATH + ".answers", DEFAULTS.answers, w));
    }

    private static View view(ConfigurationSection root, Consumer<String> w) {
        Object raw = root.get(PATH + ".own_view");
        if (raw == null) {
            return DEFAULTS.view;
        }
        try {
            return View.valueOf(String.valueOf(raw).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            w.accept(PATH + ".own_view '" + raw + "' is not auto, eyes or front; using auto.");
            return DEFAULTS.view;
        }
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
}
