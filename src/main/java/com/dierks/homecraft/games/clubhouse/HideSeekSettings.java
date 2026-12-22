package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.SkillLevel;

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
 * @param foundHelps       what a new setup screen starts on: a hider who is found helps look for the others (else
 *                         they go back to the dance floor and watch); the screen's own choice is the round's
 * @param skill            what a new setup screen starts on: how clever the NPC helpers are ({@link SkillLevel})
 * @param npcSpeed         Easy: how fast an NPC seeker walks while it looks (blocks a second; a person walks 4.3)
 * @param npcReach         how near an NPC seeker must get to a hider it can see to find them, whichever way it faces
 * @param maxHelpers       the most NPC helpers that may hide in one round
 * @param normalSpeed      Normal: how fast an NPC seeker walks
 * @param hardSpeed        Hard: how fast (never faster than {@link HideRules#SWEEP_MAX}, under a person's walk)
 * @param normalView       Normal: how far an NPC seeker spots a hider in front of it with nothing in the way
 * @param hardView         Hard: how far
 * @param hardHearing      Hard: how near a hider who walks or runs is heard (half that for one who sneaks); 0: never
 * @param normalMoves      Normal: the most times a helper hiding sneaks to another spot in a round
 * @param hardMoves        Hard: the most times
 */
public record HideSeekSettings(boolean enabled, int countSeconds, int seekSeconds, int endSeconds,
                               int hintAfterSeconds, int hintEverySeconds, boolean warmerColder, double findReach,
                               boolean foundHelps, SkillLevel skill, double npcSpeed, double npcReach,
                               int maxHelpers, double normalSpeed, double hardSpeed, double normalView,
                               double hardView, double hardHearing, int normalMoves, int hardMoves) {

    public static final String ID = "hide_seek";
    /** The leaves under {@code games.hide_seek}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "count_seconds", "seek_seconds", "end_seconds",
            "hint_after_seconds", "hint_every_seconds", "warmer_colder", "find_reach", "found_helps", "skill",
            "npc_speed", "npc_reach", "max_helpers", "normal_speed", "hard_speed", "normal_view", "hard_view",
            "hard_hearing", "normal_moves", "hard_moves");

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
    /** 0.68.0: a Normal or Hard looker's pace (blocks a second; a person walks 4.3), view and hearing, and the sneaks. */
    public static final double SWEEP_SPEED_MIN = 1.0;
    public static final double SWEEP_SPEED_MAX = HideRules.SWEEP_MAX;
    public static final double VIEW_MIN = 2.0;
    public static final double VIEW_MAX = 10.0;
    public static final double HEARING_MAX = 16.0;
    public static final int MOVES_MAX = 4;

    /**
     * What one level's NPC helpers do (0.68.0).
     *
     * @param sweep   the looker searches room by room, hiding spots first ({@link SweepSeeker}); else it wanders, as
     *                it always did ({@link NpcSeeker})
     * @param speed   the looker's pace, blocks a second
     * @param reach   how near it finds a hider it can see, whichever way it faces
     * @param view    how far it spots one in front of it (no further than {@code reach} when it has no wider view)
     * @param hearing how near it hears a hider who walks (0: never)
     * @param moves   the most times a helper hiding sneaks to another spot in a round
     */
    public record Level(boolean sweep, double speed, double reach, double view, double hearing, int moves) {
    }

    /**
     * The shipped settings: on; 30 seconds to hide, three minutes to seek, eight to celebrate; on Easy a giggle from
     * 45 seconds into the seeking, every 15, and warmer and colder; found within 2.5 blocks when seen; the found help;
     * a new screen on Normal; an Easy seeker at 1.6 blocks a second (well under half a person's walk) that finds within
     * 2 blocks; up to three helpers; a Normal seeker at 3.0 that sees 3.5 blocks ahead, a Hard one at 3.6 that sees 5.5
     * and hears a walker 8 blocks off; a Normal helper sneaks off once a round, a Hard one twice.
     */
    public static HideSeekSettings defaults() {
        return new HideSeekSettings(true, 30, 180, 8, 45, 15, true, 2.5, true, SkillLevel.DEFAULT, 1.6, 2.0,
                HELPERS_MAX, 3.0, 3.6, 3.5, 5.5, 8.0, 1, 2);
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
        SkillLevel skill = SkillLevel.read(n, "skill", d.skill());
        double speed = n.num("npc_speed", d.npcSpeed(), SPEED_MIN, SPEED_MAX);
        double npcReach = n.num("npc_reach", d.npcReach(), REACH_MIN, REACH_MAX);
        int helpers = n.whole("max_helpers", d.maxHelpers(), 0, HELPERS_MAX, true);
        double normalSpeed = n.num("normal_speed", d.normalSpeed(), SWEEP_SPEED_MIN, SWEEP_SPEED_MAX);
        double hardSpeed = n.num("hard_speed", d.hardSpeed(), SWEEP_SPEED_MIN, SWEEP_SPEED_MAX);
        double normalView = n.num("normal_view", d.normalView(), VIEW_MIN, VIEW_MAX);
        double hardView = n.num("hard_view", d.hardView(), VIEW_MIN, VIEW_MAX);
        double hearing = n.num("hard_hearing", d.hardHearing(), 0, HEARING_MAX);
        int normalMoves = n.whole("normal_moves", d.normalMoves(), 0, MOVES_MAX);
        int hardMoves = n.whole("hard_moves", d.hardMoves(), 0, MOVES_MAX);
        return new HideSeekSettings(enabled, count, seek, end, hintAfter, hintEvery, warmer, reach, helps, skill,
                speed, npcReach, helpers, normalSpeed, hardSpeed, normalView, hardView, hearing, normalMoves,
                hardMoves);
    }

    /** What {@code level}'s NPC helpers do. */
    public Level level(SkillLevel level) {
        return switch (level == null ? SkillLevel.EASY : level) {
            case EASY -> new Level(false, npcSpeed, npcReach, npcReach, 0, 0);
            case NORMAL -> new Level(true, normalSpeed, npcReach, Math.max(npcReach, normalView), 0, normalMoves);
            case HARD -> new Level(true, hardSpeed, npcReach, Math.max(npcReach, hardView), hardHearing, hardMoves);
        };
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
