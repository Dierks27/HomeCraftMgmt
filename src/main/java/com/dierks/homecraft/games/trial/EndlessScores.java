package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.SkillRewards;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.Slots;

/**
 * The Endless Dropper's records: levels, never times, so they stand apart from Time Trials' boards, in
 * {@code game_scores} under a game of their own ({@link #GAME}), higher is better. A level is always the one somebody
 * got TO, as their screen says it while they fall there ({@link EndlessDrop#reached}): landing level 8 is level 9.
 * <ul>
 *   <li>{@code best:<editionKey>} and {@code best:all}: how deep one go from the top got, alone, in one set and
 *       ever;</li>
 *   <li>{@code deep}: the deepest the player ever got by landing every level on the way themselves, from any start,
 *       also after the hearts were gone and also in a group (but never past a level they were carried along). It is
 *       what their flags are read from ({@link EndlessDrop#flag}), so it lasts across the weeks;</li>
 *   <li>{@code team:<editionKey>} and {@code team:all}: how deep a group got with hearts left, a row for each
 *       member; what a group's flags are read from, besides.</li>
 * </ul>
 * A row is written when its number rises, at the landing, so a crash loses nothing.
 */
public final class EndlessScores {

    /** The {@code game_scores} game its rows are kept under: the course's own id. */
    public static final String GAME = Slots.ENDLESS_DROPPER.id();
    /** What the boards count, for a screen, a display and the website: "14 levels". */
    public static final String UNIT = "levels";

    public static final String BEST = "best:";
    public static final String TEAM = "team:";
    /** The deepest go from the top, ever. */
    public static final String BEST_ALL = BEST + "all";
    /** The deepest a group ever got. */
    public static final String TEAM_ALL = TEAM + "all";
    /** The deepest the player ever got by themselves, from any start. */
    public static final String DEEP = "deep";

    /** The levels whose first landing in a set pays a share of the course's first finish. */
    private static final int[] PAID = {5, 10, 15};

    private EndlessScores() {
    }

    /** Whether {@code c} is the Endless Dropper (its live course, or one an admin tries out in its slot). */
    public static boolean is(Course c) {
        return c != null && c.gen() != null && GAME.equals(c.gen().slot());
    }

    /** Whether {@code game} is the one its records are kept under. */
    public static boolean is(String game) {
        return GAME.equals(game);
    }

    /** The set's own board: the deepest go from the top on the layout {@code tag} names. */
    public static String best(GenTag tag) {
        return BEST + tag.editionKey();
    }

    /** The set's own group board. */
    public static String team(GenTag tag) {
        return TEAM + tag.editionKey();
    }

    /** A record as everyone reads it: "level 14". */
    public static String level(long level) {
        return TrialText.level((int) Math.max(0, Math.min(Integer.MAX_VALUE, level)));
    }

    /** How many shares the first finish's tokens are paid in. */
    public static int shares() {
        return PAID.length;
    }

    /** The level of share {@code i} (0-based): 5, 10 or 15. */
    public static int paidLevel(int i) {
        return PAID[i];
    }

    /**
     * What the first landing of {@code level} in a set pays, out of the course's {@code total} first-finish tokens: a
     * third each at levels 5, 10 and 15, the odd tokens in the later ones, so together they are exactly {@code total}
     * (15 is 5, 5 and 5; 8 is 2, 3 and 3). 0 for any other level.
     */
    public static int share(int level, int total) {
        int t = Math.max(0, total);
        for (int i = 0; i < PAID.length; i++) {
            if (PAID[i] == level) {
                return (i + 1) * t / PAID.length - i * t / PAID.length;
            }
        }
        return 0;
    }

    /** The once-only ref of {@code level}'s share in the set {@code tag} is in (a reroll pays no second one). */
    public static String shareRef(GenTag tag, int level) {
        return SkillRewards.freshClearRef(tag.slot(), tag.edition()) + ":" + level;
    }
}
