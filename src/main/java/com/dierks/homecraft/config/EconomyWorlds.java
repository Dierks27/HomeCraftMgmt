package com.dierks.homecraft.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code worlds.economy_enabled} on a server whose main world is not called "world" (pure: no server).
 *
 * <p><b>Why.</b> The shipped config.yml says {@code economy_enabled: [world]}, and its comment promises "on first run the
 * server's main world is written here automatically". It never was: the migration that writes the main world only runs
 * when the key is missing, and a fresh install copies the shipped file, key included, before the migration looks. On a
 * server whose world is called {@code sandbox} the economy ran nowhere, and the farm (which follows it) answered
 * "Nothing grows from these seeds in this world."
 *
 * <p>Two things mend it: {@link #firstRun} puts the real main world into a config.yml HCM has just written for the first
 * time (an existing file is never touched), and {@link #unknownWarning} says so in the log, with the line to write,
 * when the list names no world this server has (which also reaches servers that already have the wrong name).
 */
public final class EconomyWorlds {

    /** The world the shipped config.yml names. */
    public static final String SHIPPED = "world";
    /** The shipped line, as config.yml has it (a line of its own, nothing but spaces after it). */
    private static final Pattern SHIPPED_LINE = Pattern.compile("(?m)^([ \\t]+economy_enabled:[ \\t]*)\\[world\\][ \\t]*(?=\\r?$)");
    /** A world name YAML reads as a plain word. */
    private static final Pattern PLAIN = Pattern.compile("[A-Za-z_][A-Za-z0-9_-]*");
    private static final List<String> NOT_WORDS = List.of("true", "false", "yes", "no", "on", "off", "null", "y", "n");

    private EconomyWorlds() {
    }

    /**
     * The text of a config.yml written for the first time, with {@code mainWorld} in {@code worlds.economy_enabled}; or
     * {@code null} when there is nothing to change: the main world is "world" (or unknown), or the file doesn't have the
     * shipped line exactly once. Only that one line changes; every comment and every other line stays as it was.
     */
    public static String firstRun(String text, String mainWorld) {
        if (text == null || mainWorld == null || mainWorld.isBlank() || mainWorld.equals(SHIPPED)) {
            return null;
        }
        Matcher m = SHIPPED_LINE.matcher(text);
        if (!m.find()) {
            return null;
        }
        int start = m.start();
        int end = m.end();
        String lead = m.group(1);
        if (m.find()) {
            return null; // two such lines: not the shipped file, left alone
        }
        return text.substring(0, start) + lead + "[" + yaml(mainWorld) + "]" + text.substring(end);
    }

    /** A world's name as YAML takes it inside a list: as it is when it is a plain word, in double quotes otherwise. */
    static String yaml(String name) {
        if (PLAIN.matcher(name).matches() && !NOT_WORDS.contains(name.toLowerCase(Locale.ROOT))) {
            return name;
        }
        return "\"" + name.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * One WARN for the log when {@code listed} ({@code worlds.economy_enabled}) names no world this server has, or
     * {@code null}: the list is empty (the economy runs everywhere), a listed world is there, or the server's worlds are
     * not known. Names are compared without regard to case, as the economy compares them.
     */
    public static String unknownWarning(List<String> listed, Collection<String> serverWorlds) {
        if (listed == null || listed.isEmpty() || serverWorlds == null || serverWorlds.isEmpty()) {
            return null;
        }
        for (String name : listed) {
            for (String world : serverWorlds) {
                if (name != null && name.equalsIgnoreCase(world)) {
                    return null;
                }
            }
        }
        List<String> have = new ArrayList<>(serverWorlds);
        return "Config: worlds.economy_enabled lists " + listed + ", but this server has no world of that name (its"
                + " worlds: " + String.join(", ", have) + "). The market, the shops and the farm run nowhere until it"
                + " names one. In config.yml write  worlds.economy_enabled: [" + yaml(have.getFirst()) + "]  and run"
                + " /hcm reload.";
    }
}
