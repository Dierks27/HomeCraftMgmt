package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.config.GamesConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hide and Seek outside: {@code games.hide_outside}. Free, like the Clubhouse's: nothing here is paid in or out.
 *
 * @param worlds        the worlds it may be played in, lower case (empty: every normal world but the Games')
 * @param small         how far the small playground reaches from its middle (blocks); middle and large as well
 * @param smallSeconds  how long the looking lasts in the small one; the other two as well
 * @param findReach     how near a looker who sees a hider must get to find them without a tap
 * @param comeTogether  how near the leader a friend must be to be in the round
 * @param nightSight    whoever plays sees in the dark
 * @param mapsOff       the players' own JourneyMap is off while a round lasts
 */
public record OutSettings(boolean enabled, List<String> worlds, int small, int middle, int large, int countSeconds,
                          int smallSeconds, int middleSeconds, int largeSeconds, int endSeconds, double findReach,
                          int comeTogether, int maxHelpers, boolean nightSight, boolean mapsOff) {

    public static final String ID = "hide_outside";
    /** The leaves under {@code games.hide_outside}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "worlds", "small", "middle", "large", "count_seconds",
            "small_seconds", "middle_seconds", "large_seconds", "end_seconds", "find_reach", "come_together",
            "max_helpers", "night_sight", "maps_off");

    public static final int REACH_MIN = 8;
    public static final int REACH_MAX = 64;
    public static final int HELPERS_MAX = 3;

    /** The three playgrounds, as the screen's three plants show them. */
    public enum Size {
        SMALL, MIDDLE, LARGE
    }

    public OutSettings {
        worlds = List.copyOf(worlds);
    }

    public static OutSettings defaults() {
        return new OutSettings(true, List.of(), 16, 28, 44, 30, 120, 240, 360, 8, 3.0, 24, HELPERS_MAX, true, true);
    }

    /** Read {@code games.hide_outside} over {@code d}; never throws. */
    public static OutSettings parse(GamesConfig.Node n, OutSettings d) {
        return new OutSettings(n.enabled(d.enabled()), names(n, d.worlds()),
                n.whole("small", d.small(), REACH_MIN, REACH_MAX),
                n.whole("middle", d.middle(), REACH_MIN, REACH_MAX),
                n.whole("large", d.large(), REACH_MIN, REACH_MAX),
                n.whole("count_seconds", d.countSeconds(), 5, 90),
                n.whole("small_seconds", d.smallSeconds(), 30, 900),
                n.whole("middle_seconds", d.middleSeconds(), 30, 900),
                n.whole("large_seconds", d.largeSeconds(), 30, 900),
                n.whole("end_seconds", d.endSeconds(), 3, 30),
                n.num("find_reach", d.findReach(), 1, 6),
                n.whole("come_together", d.comeTogether(), 8, 64),
                n.whole("max_helpers", d.maxHelpers(), 0, HELPERS_MAX, true),
                n.bool("night_sight", d.nightSight()), n.bool("maps_off", d.mapsOff()));
    }

    private static List<String> names(GamesConfig.Node n, List<String> d) {
        Object raw = n.raw("worlds");
        if (raw == null) {
            return d;
        }
        List<String> out = new ArrayList<>();
        for (Object o : raw instanceof List<?> l ? l : List.of(raw)) {
            String name = o == null ? "" : String.valueOf(o).trim().toLowerCase(Locale.ROOT);
            if (!name.isEmpty()) {
                out.add(name);
            }
        }
        return out;
    }

    /** How far the playground reaches from its middle. */
    public int reach(Size size) {
        return switch (size) {
            case SMALL -> small;
            case MIDDLE -> middle;
            case LARGE -> large;
        };
    }

    public long seekMs(Size size) {
        return 1000L * switch (size) {
            case SMALL -> smallSeconds;
            case MIDDLE -> middleSeconds;
            case LARGE -> largeSeconds;
        };
    }

    public long countMs() {
        return countSeconds * 1000L;
    }

    public long endMs() {
        return endSeconds * 1000L;
    }
}
