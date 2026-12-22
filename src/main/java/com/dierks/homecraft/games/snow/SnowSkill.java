package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.SkillLevel;

/**
 * What the Snowball Fight's NPC helpers do at a skill level (0.68.0; pure. The owner, of a round where the helpers
 * finished about 25 hits behind two players: "it's so easy ... You have to up the level"): every number a helper's
 * tick uses ({@link SnowBrain}), made from the settings ({@link SnowballSettings}).
 *
 * <ul>
 *   <li><b>Easy</b>: the helpers as they were before 0.68.0. A throw about every {@code npc_throw_seconds}, aimed
 *   well {@code npc_accuracy} times in 100; with {@code gentle}, at players less than at each other, at a player
 *   behind less again, and missing players more; one to three throws from behind a fort, then a run to another.</li>
 *   <li><b>Normal</b> (what a new screen starts on): better aim, a quicker and less regular rhythm; they throw on the
 *   run between forts and stay less long behind one; they throw at players as readily as at each other, at whoever is
 *   in the open rather than behind a fort, seldom at the same one twice running, and less at someone still frosty
 *   from a hit (a second snowball then earns nothing). {@code gentle}'s "easier on whoever is behind" stays, at half
 *   its strength.</li>
 *   <li><b>Hard</b>: steady, quick and accurate. They lead a moving target, throw harder, pick whoever is ahead and
 *   whoever is in the open, duck after a throw and step out of the way of a snowball they see coming (not every time).
 *   {@code gentle} is off.</li>
 * </ul>
 * A player named in {@code gentle_players} is always treated one level easier ({@link #forLittle}); on Easy, as before,
 * they are thrown at least and missed most.
 *
 * <p>Nothing else about the game changes with the level: a hit is a point and a puff of snow, nobody is hurt, slowed or
 * pushed, and helpers never get tokens.
 *
 * @param level         the level this is
 * @param throwSeconds  about how long between two throws
 * @param gapLow        the shortest wait, as a share of {@code throwSeconds}; {@code gapHigh} the longest
 * @param accuracy      how often (out of 100) a throw is aimed well
 * @param playerAim     that, times this, at a player (gentleness)
 * @param playerWeight  how readily a player is thrown at, next to 1
 * @param behindEase    how much less a player far behind the leader is thrown at (0: no less; 0.6: Easy's)
 * @param aheadBias     how much more the leader is thrown at (0: no more)
 * @param npcWeight     how readily another helper is thrown at
 * @param openBias      someone with no fort between is thrown at this many times as readily, someone behind one as
 *                      many times less (1: it makes no difference)
 * @param repeat        how readily the one it threw at last is thrown at again (1: as anyone)
 * @param lead          a moving target is thrown at where they will be
 * @param dodge         how often (0 to 1) it steps out of the way of a snowball coming at it
 * @param onTheRun      it throws while running between forts too
 * @param step          how far it runs a tick
 * @param ballSpeed     how fast its snowball leaves the hand (a player's is {@link SnowAim#PLAYER_SPEED})
 * @param crouchArrive  how long it crouches when it gets behind a fort (ms), and up to {@code crouchArriveMore} longer
 * @param crouchBetween how long it ducks between two throws (ms), and up to {@code crouchBetweenMore} longer
 * @param throwsLow     the fewest throws from one fort before it moves on; {@code throwsHigh} the most
 * @param frosty        how readily someone still frosty from a hit is thrown at (1: as anyone; a snowball that
 *                      reaches them then is a puff and no point, so a helper that thinks waits or picks another)
 */
public record SnowSkill(SkillLevel level, double throwSeconds, double gapLow, double gapHigh, int accuracy,
                        double playerAim, double playerWeight, double behindEase, double aheadBias, double npcWeight,
                        double openBias, double repeat, boolean lead, double dodge, boolean onTheRun, double step,
                        double ballSpeed, long crouchArrive, long crouchArriveMore, long crouchBetween,
                        long crouchBetweenMore, int throwsLow, int throwsHigh, double frosty) {

    /** Easy's run (about 3 blocks a second: a child runs faster), Normal's and Hard's (a person sprints 5.6). */
    public static final double EASY_STEP = 0.15;
    public static final double NORMAL_STEP = 0.18;
    public static final double HARD_STEP = 0.21;
    /** How often a Hard helper steps out of the way of a snowball it could have seen coming. */
    public static final double HARD_DODGE = 0.4;

    /** {@code level}'s helpers under {@code s}. */
    public static SnowSkill of(SnowballSettings s, SkillLevel level) {
        boolean gentle = s.gentle();
        return switch (level == null ? SkillLevel.EASY : level) {
            case EASY -> new SnowSkill(SkillLevel.EASY, s.npcThrowSeconds(), 0.6, 1.4, s.npcAccuracy(),
                    gentle ? 0.75 : 1.0, gentle ? 0.7 : 1.0, gentle ? 0.6 : 0.0, 0.0, 1.0, 1.0, 1.0, false, 0.0, false,
                    EASY_STEP, SnowAim.NPC_SPEED, 700, 1_100, 500, 900, 1, 3, 1.0);
            case NORMAL -> new SnowSkill(SkillLevel.NORMAL, s.normalThrowSeconds(), 0.4, 1.6, s.normalAccuracy(),
                    gentle ? 0.9 : 1.0, 1.0, gentle ? 0.3 : 0.0, 0.0, 0.6, 1.5, 0.5, false, 0.0, true, NORMAL_STEP,
                    1.25, 300, 500, 200, 500, 1, 2, 0.4);
            case HARD -> new SnowSkill(SkillLevel.HARD, s.hardThrowSeconds(), 0.75, 1.25, s.hardAccuracy(), 1.0, 1.0,
                    0.0, 1.0, 0.6, 2.0, 0.8, true, HARD_DODGE, true, HARD_STEP, 1.4, 200, 300, 300, 400, 2, 3, 0.2);
        };
    }

    /**
     * How this level's helpers treat a player named in {@code gentle_players}: as the level one easier treats anyone
     * (Hard as Normal, Normal as Easy); Easy stays Easy, where a little one is thrown at least and missed most, as
     * before.
     */
    public SnowSkill forLittle(SnowballSettings s) {
        return level == SkillLevel.EASY ? this : of(s, level.easier());
    }

    /** The wait before the next throw (ms): {@code r} in [0, 1) picks between the shortest and the longest. */
    public long nextGap(double r) {
        double f = gapLow + (gapHigh - gapLow) * Math.max(0.0, Math.min(1.0, r));
        return Math.round(throwSeconds * 1000.0 * f);
    }
}
