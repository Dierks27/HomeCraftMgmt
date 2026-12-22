package com.dierks.homecraft.games.group;

import com.dierks.homecraft.config.GamesConfig;

import java.util.List;

/**
 * {@code games.group}: playing together (0.67.0). {@link #defaults()} is the single source of the shipped values: the
 * bundled config.yml block parses to exactly it without a WARN.
 *
 * @param enabled         groups and the Play together screen (they also need {@code games.enabled})
 * @param maxPlayers      the most players in one group (2-12)
 * @param goSeconds       after the leader's Go, how long friends see "Not this one" before they go along (0-30;
 *                        0 = at once). Family followers never wait.
 * @param askSeconds      how long an ask waits for its answer (15-600)
 * @param raceMinutes     a group race ends this long after Go at the latest (5-60); before that it waits for every
 *                        racer, and the leader can end it
 * @param dropWaitSeconds a group drop: once the first one splashes, the others have this long to land before
 *                        everyone goes to the next level together (5-120)
 */
public record GroupSettings(boolean enabled, int maxPlayers, int goSeconds, int askSeconds, int raceMinutes,
                            int dropWaitSeconds) {

    public static final String ID = "group";
    /** The leaves under {@code games.group}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "max_players", "go_seconds", "ask_seconds",
            "race_minutes", "drop_wait_seconds");

    public static GroupSettings defaults() {
        return new GroupSettings(true, 8, 5, 120, 20, 20);
    }

    /** Read {@code games.group} over {@code d}; never throws. */
    public static GroupSettings parse(GamesConfig.Node n, GroupSettings d) {
        boolean enabled = n.enabled(d.enabled());
        int max = n.whole("max_players", d.maxPlayers(), Groups.MIN, Groups.LIMIT);
        int go = n.whole("go_seconds", d.goSeconds(), 0, 30);
        int ask = n.whole("ask_seconds", d.askSeconds(), 15, 600);
        int race = n.whole("race_minutes", d.raceMinutes(), 5, 60);
        int drop = n.whole("drop_wait_seconds", d.dropWaitSeconds(), 5, 120);
        return new GroupSettings(enabled, max, go, ask, race, drop);
    }
}
