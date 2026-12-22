package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.SkillLevel;

import java.time.MonthDay;
import java.util.List;
import java.util.Locale;

/**
 * The Snowball Fight's settings (0.62.0): {@code games.snowball}. Soft snowballs, points, no damage: a hit is a point
 * for the thrower and a puff of snow on the target, nothing more.
 *
 * @param enabled         the game's own switch
 * @param seasonFrom      the first day of the season each year ({@code MM-dd})
 * @param seasonTo        its last day ({@code MM-dd}; before the first means it runs over New Year)
 * @param arenaSize       how far the snowy square reaches from its middle each way (blocks)
 * @param startSnowballs  the snowballs each player starts a round with
 * @param maxSnowballs    the most a player holds (one stack of snowballs is 16)
 * @param refillSeconds   one more snowball every this many seconds, up to the most
 * @param maxHelpers      the most NPC helpers in one round
 * @param gentle          NPC helpers throw at players less, and miss them more, than at each other
 * @param gentlePlayers   names the helpers are extra gentle with (a little one): they aim at them least and miss
 * @param npcThrowSeconds about how long an NPC helper waits between throws
 * @param npcAccuracy     how often (out of 100) an NPC helper's throw is aimed well; the rest miss on purpose
 * @param aimHelp         a player's throw this close (degrees) to someone goes to them: a little help for a child
 * @param hitReach        how near (blocks) a player's snowball must pass someone to count as a hit
 * @param endSeconds      how long the celebration lasts before the setup screen comes back
 * @param playTokens      what everyone still in at the end gets (0 = nothing)
 * @param winTokens       what the winners get on top (0 = nothing)
 * @param dailyCap        the most a player gets from snowball fights a day
 * @param snowfall        snow falls over the arena
 * @param skill           what a new setup screen starts on: how clever the NPC helpers are ({@link SkillLevel});
 *                        {@code npcThrowSeconds}, {@code npcAccuracy} and {@code gentle} are Easy's
 * @param normalThrowSeconds Normal: about how long a helper waits between throws
 * @param normalAccuracy  Normal: how often (out of 100) a helper's throw is aimed well
 * @param hardThrowSeconds Hard: about how long a helper waits between throws
 * @param hardAccuracy    Hard: how often (out of 100) a helper's throw is aimed well
 */
public record SnowballSettings(boolean enabled, String seasonFrom, String seasonTo, int arenaSize, int startSnowballs,
                               int maxSnowballs, int refillSeconds, int maxHelpers, boolean gentle,
                               List<String> gentlePlayers, double npcThrowSeconds, int npcAccuracy, double aimHelp,
                               double hitReach, int endSeconds, int playTokens, int winTokens, int dailyCap,
                               boolean snowfall, SkillLevel skill, double normalThrowSeconds,
                               int normalAccuracy, double hardThrowSeconds, int hardAccuracy) {

    public static final String ID = "snowball";
    /** The leaves under {@code games.snowball}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "season_from", "season_to", "arena_size",
            "start_snowballs", "max_snowballs", "refill_seconds", "max_helpers", "gentle", "gentle_players",
            "npc_throw_seconds", "npc_accuracy", "aim_help", "hit_reach", "end_seconds", "play_tokens", "win_tokens",
            "daily_cap", "snowfall", "skill", "normal_throw_seconds", "normal_accuracy", "hard_throw_seconds",
            "hard_accuracy");

    public static final int SIZE_MIN = 6;
    public static final int SIZE_MAX = 16;
    /** A stack of snowballs. */
    public static final int SNOWBALLS_MAX = 16;
    public static final int REFILL_MIN = 1;
    public static final int REFILL_MAX = 10;
    /** The NPC players' own limit on helpers in one game. */
    public static final int HELPERS_MAX = 3;
    public static final double THROW_MIN = 1.0;
    public static final double THROW_MAX = 8.0;
    /** 0.68.0: a Normal or Hard helper may throw a little oftener than Easy's quickest. */
    public static final double SKILL_THROW_MIN = 0.6;
    public static final double AIM_HELP_MAX = 20.0;
    public static final double REACH_MAX = 1.5;
    public static final int END_MIN = 3;
    public static final int END_MAX = 30;
    public static final int TOKENS_MAX = 20;
    public static final int CAP_MAX = 100;

    /**
     * The shipped settings: on from 1 Dec to 6 Jan; a square 9 blocks each way; 8 snowballs to start, 16 at most, one
     * more every 2 seconds; up to three helpers, gentle; a helper throws about every 2.5 seconds and aims well 35 times
     * in 100; 8 degrees of aim help and 0.6 blocks of reach for players; 8 seconds of cheering; 2 tokens for playing and
     * 2 more for winning, 12 a day at most; snow falling. 0.68.0: those helpers are Easy's; a new screen starts on
     * Normal, whose helpers throw about every 1.4 seconds and aim well 60 times in 100; Hard's about every 1.3, 80.
     */
    public static SnowballSettings defaults() {
        return new SnowballSettings(true, "12-01", "01-06", 9, 8, 16, 2, HELPERS_MAX, true, List.of(), 2.5, 35, 8.0,
                0.6, 8, 2, 2, 12, true, SkillLevel.DEFAULT, 1.4, 60, 1.3, 80);
    }

    /** Read {@code games.snowball} over {@code d}; never throws. */
    public static SnowballSettings parse(GamesConfig.Node n, SnowballSettings d) {
        boolean enabled = n.enabled(d.enabled());
        String from = day(n, "season_from", d.seasonFrom());
        String to = day(n, "season_to", d.seasonTo());
        int size = n.whole("arena_size", d.arenaSize(), SIZE_MIN, SIZE_MAX);
        int max = n.whole("max_snowballs", d.maxSnowballs(), 1, SNOWBALLS_MAX, true);
        int start = n.whole("start_snowballs", d.startSnowballs(), 0, SNOWBALLS_MAX, true);
        if (start > max) {
            n.warn(n.key("start_snowballs") + " is more than max_snowballs - using " + max);
            start = max;
        }
        int refill = n.whole("refill_seconds", d.refillSeconds(), REFILL_MIN, REFILL_MAX);
        int helpers = n.whole("max_helpers", d.maxHelpers(), 0, HELPERS_MAX, true);
        boolean gentle = n.bool("gentle", d.gentle());
        List<String> gentlePlayers = n.stringList("gentle_players", d.gentlePlayers());
        double throwSeconds = n.num("npc_throw_seconds", d.npcThrowSeconds(), THROW_MIN, THROW_MAX);
        int accuracy = n.whole("npc_accuracy", d.npcAccuracy(), 0, 100);
        double aim = n.num("aim_help", d.aimHelp(), 0.0, AIM_HELP_MAX);
        double reach = n.num("hit_reach", d.hitReach(), 0.0, REACH_MAX);
        int end = n.whole("end_seconds", d.endSeconds(), END_MIN, END_MAX);
        int play = n.whole("play_tokens", d.playTokens(), 0, TOKENS_MAX);
        int win = n.whole("win_tokens", d.winTokens(), 0, TOKENS_MAX);
        int cap = n.whole("daily_cap", d.dailyCap(), 0, CAP_MAX);
        boolean snowfall = n.bool("snowfall", d.snowfall());
        SkillLevel skill = SkillLevel.read(n, "skill", d.skill());
        double normalThrow = n.num("normal_throw_seconds", d.normalThrowSeconds(), SKILL_THROW_MIN, THROW_MAX);
        int normalAccuracy = n.whole("normal_accuracy", d.normalAccuracy(), 0, 100);
        double hardThrow = n.num("hard_throw_seconds", d.hardThrowSeconds(), SKILL_THROW_MIN, THROW_MAX);
        int hardAccuracy = n.whole("hard_accuracy", d.hardAccuracy(), 0, 100);
        return new SnowballSettings(enabled, from, to, size, start, max, refill, helpers, gentle, gentlePlayers,
                throwSeconds, accuracy, aim, reach, end, play, win, cap, snowfall, skill, normalThrow, normalAccuracy,
                hardThrow, hardAccuracy);
    }

    /** A day of the year ({@code MM-dd}), or the default with a WARN. */
    private static String day(GamesConfig.Node n, String k, String d) {
        String raw = n.text(k, d);
        MonthDay md = SnowSeason.parse(raw);
        if (md == null) {
            n.warn(n.key(k) + " should be a day like \"12-01\", not \"" + raw + "\" - using " + d);
            return d;
        }
        return SnowSeason.text(md);
    }

    public MonthDay from() {
        MonthDay md = SnowSeason.parse(seasonFrom);
        return md == null ? MonthDay.of(12, 1) : md;
    }

    public MonthDay to() {
        MonthDay md = SnowSeason.parse(seasonTo);
        return md == null ? MonthDay.of(1, 6) : md;
    }

    public long refillMs() {
        return refillSeconds * 1000L;
    }

    public long endMs() {
        return endSeconds * 1000L;
    }

    /** Whether {@code name} is one the helpers are extra gentle with. */
    public boolean gentleWith(String name) {
        if (name == null) {
            return false;
        }
        for (String g : gentlePlayers) {
            if (g.toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
