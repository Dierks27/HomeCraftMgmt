package com.dierks.homecraft.games.trial;

import java.util.ArrayList;
import java.util.List;

/**
 * One player's Endless Dropper run: which level they are on, the hearts of the go they are having, and their records.
 * Pure; {@link DropperRun} moves the player and {@link DropperHooks} keeps what {@link Book} is told.
 *
 * <p><b>Levels.</b> Level 1, 2, 3... with no last one. The first time down, level {@code n} is shaft {@code n}; past
 * the last shaft it goes round the last {@value #LAP} ({@link #shaft}), the harder ones.
 *
 * <p><b>A go</b> has {@value #HEARTS} hearts. A bonk takes one and the player is back on the same ledge at once.
 * Every fifth level landed is a flag; up to level {@value #LAST_HEART} it gives a heart back, never above
 * {@value #HEARTS}. When the hearts are gone the go is over and its number stands, but nothing else changes: the
 * player keeps falling from the same ledge for fun, for as long as they like, and their deepest still rises. Nobody
 * ever goes back a level or is told they lost.
 *
 * <p><b>One number everywhere.</b> How deep somebody got is the level they got TO: whoever landed level 8 reads "Level
 * 9!" on the next ledge, falls there under "Level 9", and it is 9 that stands when the hearts go there, on the boards
 * and on the tile. So the number a small child sees never drops by one at the end.
 *
 * <p><b>Flags.</b> A new go starts from the top, or from one of the player's flags ({@link #flags}): 6, 11, 16... up to
 * the last one no deeper than they got to by themselves. Only a go from the top counts for {@code best}.
 *
 * <p>In a group ({@link DropTogether}) the hearts, the level and the go are the group's; this keeps the player's own
 * level and their {@code deep} and {@code team} rows, and never writes a solo record. {@code deep} rises only while
 * the player lands every level by themselves: a level they were carried past stops it, so their own flag never stands
 * past anything they haven't landed.
 */
final class EndlessDrop {

    /** The hearts a go starts with, and the most it ever has. */
    static final int HEARTS = 3;
    /** Every so many levels is a flag. */
    static final int FLAG_EVERY = 5;
    /** The last level that gives a heart back. */
    static final int LAST_HEART = 25;
    /** Past the last shaft, this many of the last shafts go round and round. */
    static final int LAP = 15;
    /** The most flags to choose from: the deepest ones. */
    static final int FLAGS = 3;

    /** Where the records are read and written ({@code game_scores}, or a test's map). */
    interface Book {

        /** The number on {@code board}, or 0 for none. */
        long read(String board);

        /** {@code board} has risen to {@code level}. */
        void write(String board, int level);
    }

    /**
     * What a landing did.
     *
     * @param level the level landed
     * @param flag  it is a flag level
     */
    record Landing(int level, boolean flag) {
    }

    private final int shafts;
    private final Book book;
    private final String bestSet;
    private final String teamSet;
    private long bestSetIs;
    private long bestAllIs;
    private long deepIs;
    private long teamSetIs;
    private long teamAllIs;

    private int level = 1;
    private int start = 1;
    private int landed;
    private int hearts = HEARTS;
    private boolean over;
    private boolean newBest;

    /**
     * @param shafts  how many shafts the course has
     * @param edition the set's edition key ({@code 7:38}), which its own boards are named by
     * @param book    the player's records ({@code null}: a run that keeps none, a test's)
     */
    EndlessDrop(int shafts, String edition, Book book) {
        this.shafts = Math.max(1, shafts);
        this.book = book;
        this.bestSet = EndlessScores.BEST + edition;
        this.teamSet = EndlessScores.TEAM + edition;
        if (book != null) {
            bestSetIs = book.read(bestSet);
            bestAllIs = book.read(EndlessScores.BEST_ALL);
            deepIs = book.read(EndlessScores.DEEP);
            teamSetIs = book.read(teamSet);
            teamAllIs = book.read(EndlessScores.TEAM_ALL);
        }
    }

    // ---- where a level is ------------------------------------------------------------------------------------

    /**
     * The shaft (0-based) {@code level} is in, on a course of {@code shafts}: its own the first time down, then round
     * the last {@value #LAP} (levels 26 to 40 of a 25-shaft course are shafts 11 to 25, and 41 is shaft 11 again).
     */
    static int shaft(int level, int shafts) {
        if (level <= shafts) {
            return Math.max(0, level - 1);
        }
        int lap = Math.min(LAP, shafts);
        return shafts - lap + (level - shafts - 1) % lap;
    }

    /** The level a go from the deepest flag starts on: 6, 11, 16..., the last no deeper than {@code deepest}; 1 for none. */
    static int flag(long deepest) {
        return (int) Math.min(1_000_000, Math.max(0, deepest - 1) / FLAG_EVERY * FLAG_EVERY) + 1;
    }

    /** The flags to choose from when {@code top} is the deepest: it and the ones before it, never level 1, at most {@value #FLAGS}. */
    static List<Integer> flags(int top) {
        List<Integer> out = new ArrayList<>();
        for (int at = flag(top); at > 1 && out.size() < FLAGS; at -= FLAG_EVERY) {
            out.add(at);
        }
        return List.copyOf(out);
    }

    /** Whether landing {@code level} is a flag. */
    static boolean isFlag(int level) {
        return level > 0 && level % FLAG_EVERY == 0;
    }

    /** Whether landing {@code level} gives a heart back. */
    static boolean givesHeart(int level) {
        return isFlag(level) && level <= LAST_HEART;
    }

    /** The level it is on now (1-based). */
    int level() {
        return level;
    }

    /** The shaft that level is in (0-based). */
    int shaft() {
        return shaft(level, shafts);
    }

    // ---- a go ------------------------------------------------------------------------------------------------

    /** A new go from {@code from} (1: the top): every heart back, nothing landed yet. */
    void go(int from) {
        start = Math.max(1, from);
        level = start;
        landed = 0;
        hearts = HEARTS;
        over = false;
        newBest = false;
    }

    int hearts() {
        return hearts;
    }

    /** Whether the go is over: the hearts are gone, and it is all for fun now. */
    boolean over() {
        return over;
    }

    /** How deep the go got: the level it was on when it ended (or is on now). */
    int reached() {
        return landed > 0 ? landed + 1 : start;
    }

    /** Whether the go beat the player's best from the top, or their deepest, since it began. */
    boolean newBest() {
        return newBest;
    }

    /** The level the player's own flag starts a go on (1: no flag yet). */
    int flag() {
        return flag(deepIs);
    }

    /** The deepest level the player ever got to by themselves, 0 for none. */
    long deepest() {
        return deepIs;
    }

    /**
     * Landed in this level's pool by themselves, alone: the next level is on. While the go is on a flag may give a
     * heart back, and from the top the bests rise; the deepest rises either way. Nothing is written when the run
     * isn't {@code counted} (a test, or a run that broke a rule).
     */
    Landing landed(boolean counted) {
        int at = level++;
        if (!over) {
            landed = at;
            if (givesHeart(at) && hearts < HEARTS) {
                hearts++;
            }
            if (start == 1 && counted) {
                bestSetIs = rise(bestSet, bestSetIs, at + 1);
                if (at + 1 > bestAllIs) {
                    newBest = true;
                    bestAllIs = rise(EndlessScores.BEST_ALL, bestAllIs, at + 1);
                }
            }
        }
        deeper(at, counted);
        return new Landing(at, isFlag(at));
    }

    /**
     * A bonk alone, back on the same ledge: a heart is gone.
     *
     * @return whether it was the last one, just now
     */
    boolean bonked() {
        if (over) {
            return false;
        }
        hearts--;
        over = hearts <= 0;
        return over;
    }

    // ---- in a group -------------------------------------------------------------------------------------------

    /**
     * In a group: this level is done for the player, whatever the hearts are.
     *
     * @param own they landed it by themselves (false: they were carried along)
     */
    Landing passed(boolean own, boolean counted) {
        int at = level++;
        landed = at;
        if (own) {
            deeper(at, counted);
        }
        return new Landing(at, isFlag(at));
    }

    /** In a group: the group got to level {@code reached} with hearts left (0: it has landed none yet). */
    void team(int reached, boolean counted) {
        if (!counted || reached <= 0) {
            return;
        }
        teamSetIs = rise(teamSet, teamSetIs, reached);
        if (reached > teamAllIs) {
            newBest = true;
            teamAllIs = rise(EndlessScores.TEAM_ALL, teamAllIs, reached);
        }
    }

    // ---- the records -------------------------------------------------------------------------------------------

    /** Landed level {@code at}: one level deeper, when it is the very level they had got to (never over a gap). */
    private void deeper(int at, boolean counted) {
        if (counted && at == Math.max(1, deepIs)) {
            newBest |= !over;
            deepIs = rise(EndlessScores.DEEP, deepIs, at + 1);
        }
    }

    private long rise(String board, long was, int to) {
        if (to <= was) {
            return was;
        }
        if (book != null) {
            book.write(board, to);
        }
        return to;
    }
}
