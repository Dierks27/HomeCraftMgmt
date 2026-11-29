package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.config.GamesConfig;

import java.util.List;

/**
 * Hide and Seek's settings (0.61.0): {@code games.hide_seek}. Nothing here is ever put in or paid out: a round is free,
 * and nobody wins anything but the fun of it.
 *
 * @param enabled          the game's own switch
 * @param countSeconds     how long the seeker counts with their eyes covered (kept still) while everyone hides
 * @param seekSeconds      how long the seeker has to find everyone before the hiders win
 * @param endSeconds       how long the celebration lasts before the setup screen comes back
 * @param hintAfterSeconds seconds into the seeking before a hider still hidden giggles now and then (a sound and a
 *                         puff of notes where they are)
 * @param hintEverySeconds seconds between two giggles of one hider (half that in the last third of the seeking)
 * @param warmerColder     a seeker hears a soft note every two seconds once the giggles start: higher the nearer
 *                         they are to someone still hidden
 * @param findReach        how near (blocks, along the floor) a seeker who can see a hider must get to find them
 *                         without a tap; a tap always finds
 * @param foundHelps       a hider who is found helps look for the others (else they just watch)
 * @param npcSpeed         how fast an NPC seeker walks while it looks (blocks a second; a person walks 4.3)
 * @param npcReach         how near an NPC seeker must get to a hider it can see to find them
 * @param maxHelpers       the most NPC helpers that may hide in one round
 */
public record HideSeekSettings(boolean enabled, int countSeconds, int seekSeconds, int endSeconds,
                               int hintAfterSeconds, int hintEverySeconds, boolean warmerColder, double findReach,
                               boolean foundHelps, double npcSpeed, double npcReach, int maxHelpers) {

    public static final String ID = "hide_seek";
    /** The leaves under {@code games.hide_seek}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "count_seconds", "seek_seconds", "end_seconds",
            "hint_after_seconds", "hint_every_seconds", "warmer_colder", "find_reach", "found_helps", "npc_speed",
            "npc_reach", "max_helpers");

    public static final int COUNT_MIN = 5;
    public static final int COUNT_MAX = 90;
    public static final int SEEK_MIN = 30;
    public static final int SEEK_MAX = 600;
    public static final int END_MIN = 3;
    public static final int END_MAX = 30;
    public static final int HINT_EVERY_MIN = 5;
    public static final int HINT_EVERY_MAX = 120;
    public static final double REACH_MIN = 1.0;
    public static final double REACH_MAX = 5.0;
    public static final double SPEED_MIN = 0.8;
    public static final double SPEED_MAX = 2.0;
    /** The most NPC helpers hiding in one round, whatever config says (the NPC players' own limit). */
    public static final int HELPERS_MAX = 3;

    /**
     * The shipped settings: on; 30 seconds to hide, three minutes to seek, eight to celebrate; a giggle from 45
     * seconds into the seeking, every 15; warmer and colder on; found within 2.5 blocks when seen; the found help;
     * an NPC seeker at 1.6 blocks a second (well under half a person's walk) that finds within 2 blocks; up to three
     * helpers.
     */
    public static HideSeekSettings defaults() {
        return new HideSeekSettings(true, 30, 180, 8, 45, 15, true, 2.5, true, 1.6, 2.0, HELPERS_MAX);
    }

    /** Read {@code games.hide_seek} over {@code d}; never throws. */
    public static HideSeekSettings parse(GamesConfig.Node n, HideSeekSettings d) {
        boolean enabled = n.enabled(d.enabled());
        int count = n.whole("count_seconds", d.countSeconds(), COUNT_MIN, COUNT_MAX);
        int seek = n.whole("seek_seconds", d.seekSeconds(), SEEK_MIN, SEEK_MAX);
        int end = n.whole("end_seconds", d.endSeconds(), END_MIN, END_MAX);
        int hintAfter = n.whole("hint_after_seconds", d.hintAfterSeconds(), 0, SEEK_MAX);
        int hintEvery = n.whole("hint_every_seconds", d.hintEverySeconds(), HINT_EVERY_MIN, HINT_EVERY_MAX);
        boolean warmer = n.bool("warmer_colder", d.warmerColder());
        double reach = n.num("find_reach", d.findReach(), REACH_MIN, REACH_MAX);
        boolean helps = n.bool("found_helps", d.foundHelps());
        double speed = n.num("npc_speed", d.npcSpeed(), SPEED_MIN, SPEED_MAX);
        double npcReach = n.num("npc_reach", d.npcReach(), REACH_MIN, REACH_MAX);
        int helpers = n.whole("max_helpers", d.maxHelpers(), 0, HELPERS_MAX, true);
        return new HideSeekSettings(enabled, count, seek, end, hintAfter, hintEvery, warmer, reach, helps, speed,
                npcReach, helpers);
    }

    public long countMs() {
        return countSeconds * 1000L;
    }

    public long seekMs() {
        return seekSeconds * 1000L;
    }

    public long endMs() {
        return endSeconds * 1000L;
    }

    public long hintAfterMs() {
        return hintAfterSeconds * 1000L;
    }

    public long hintEveryMs() {
        return hintEverySeconds * 1000L;
    }
}
