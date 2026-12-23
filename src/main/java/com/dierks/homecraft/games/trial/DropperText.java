package com.dierks.homecraft.games.trial;

import java.util.List;

/**
 * The words a Dropper run shows a player (EVENTS-DROPPER-SPEC §B.1.1, §B.1.7, §B.1.8; the practice
 * drop of EVENTS-OWNER-DECISIONS D3), in one place and tested: kid-safe, nothing Bedrock can't
 * draw (no code point above U+FFFF), the key facts in item NAMES.
 *
 * <p>A bonk is never a fail: it reads "Bonk!" and says where you go, the clock keeps running, and
 * the result counts bonks as a thing to get better at ("Bonks: 2"), with a clean run called a
 * perfect drop.
 */
public final class DropperText {

    // ---- the practice drop (owner decision D3) -------------------------------------------------

    /** The offer's title. */
    public static final String OFFER_TITLE = "&bPractice first?";
    /** ...and its subtitle. */
    public static final String OFFER_SUBTITLE = "&7Pick one in your hotbar";
    /** The offer in chat, once. */
    public static final String OFFER = "&bWant a practice drop first? &7It isn't timed. Pick &ePractice drop"
            + " &7or &eGo straight &7in your hotbar.";
    /** The action bar while the offer waits. */
    public static final String OFFER_BAR = "&ePractice drop, or go straight? &7Pick one in your hotbar";

    /** The kit item that takes the practice drop: its NAME says it isn't timed (Bedrock). */
    public static final String PRACTICE_ITEM = "&bPractice drop &7(not timed)";
    public static final List<String> PRACTICE_LORE = List.of("&7One drop to try it out.",
            "&7Nothing is timed or counted.");
    /** The kit item that skips it. */
    public static final String STRAIGHT_ITEM = "&aGo straight to the timed run";
    public static final List<String> STRAIGHT_LORE = List.of("&7The 3-2-1 starts at once.");
    /** During the practice: the kit item that ends it early. */
    public static final String TIMED_ITEM = "&aStart timed run";
    public static final List<String> TIMED_LORE = List.of("&7Ends the practice drop.", "&7Then the 3-2-1.");

    /** The practice drop's title. */
    public static final String PRACTICE_TITLE = "&bPractice drop";
    /** ...and its subtitle. */
    public static final String PRACTICE_SUBTITLE = "&7Not timed - have a go!";
    /** The action bar during the practice drop. */
    public static final String PRACTICE_BAR = "&bPractice drop - not counted";
    /** The practice drop splashed. */
    public static final String PRACTICE_SPLASH = "&aSplash! &7That was your practice drop. Now the timed run!";
    /** The practice drop bonked. */
    public static final String PRACTICE_BONK = "&eBonk! &7That was your practice drop. Now the timed run!";
    /** The practice drop ended with "Start timed run". */
    public static final String PRACTICE_SKIPPED = "&7Now the timed run!";

    // ---- the timed run ---------------------------------------------------------------------------

    /** The kit's way back up: a bonk (EVENTS-DROPPER-SPEC §B.1.7), slot 0. */
    public static final String BACK_ITEM = "&eBack to the top &7- of this level";
    public static final List<String> BACK_LORE = List.of("&7Takes you to this level's ledge.",
            "&7The clock keeps running.");
    /** The first bonk of a run adds this tip. */
    public static final String TIP = "&eSteer while you fall to go through the holes!";
    /** The course screen's extra rule. */
    public static final String CLOCK_RULE = "The clock keeps running after a bonk.";
    /** The course screen's Start lore when a practice drop is offered. */
    public static final String PRACTICE_ON_START = "&7You can have one practice drop first, or skip it.";
    /** The course screen's Start NAME when a practice drop is offered (Bedrock shows names, not lore). */
    public static final String START_WITH_PRACTICE = "&aStart &7- practice drop optional";
    /** Any other course's Start name. */
    public static final String START = "&aStart";

    private DropperText() {
    }

    /**
     * The course screen's Start NAME: a dropper's practice drop is said in it while one is offered
     * ({@code games.trials.warmup_seconds > 0}); every other course (and a dropper without one) reads
     * "Start".
     */
    public static String startName(Course course, TimeTrialsSettings settings) {
        return course != null && course.kind() == TrialKind.DROPPER && !EndlessScores.is(course) && DropperRun.offers(settings)
                ? START_WITH_PRACTICE : START;
    }

    /** "&amp;73 levels: step off, steer through the holes, land in the water. Ready..." */
    public static String ready(int levels) {
        return "&7" + TrialText.levels(levels) + ": step off, steer through the holes, land in the water. Ready...";
    }

    /** A splash that clears a level: the title "&amp;aLevel 2!" ({@code next} is the level now on, 1-based). */
    public static String levelTitle(int next) {
        return "&aLevel " + next + "!";
    }

    /** ...and its subtitle: "&amp;7of 5 - keep going!". */
    public static String levelSubtitle(int levels) {
        return "&7of " + levels + " - keep going!";
    }

    /** A bonk's title. */
    // ---- 0.68.0: dropping together --------------------------------------------------------------------

    /** The start of a drop together. */
    public static final String TOGETHER_TITLE = "&bDrop together!";
    public static final String TOGETHER_SUBTITLE = "&7Everyone jumps on Go";
    /** On the first ledge, before everyone is there. */
    public static final String WAIT_START_BAR = "&7Waiting for everyone to get here...";
    /** Splashed: in the pool until the others land. */
    public static final String WAIT_SUBTITLE = "&7Wait here for the others";
    /** Carried along to the next level with the others. */
    public static final String CARRY_TITLE = "&bOn we go!";
    public static final String CARRY_SUBTITLE = "&7Down to the next level together";
    /** The end, for someone carried past a level: never "didn't count" in red. */
    public static final String HELPED_TITLE = "&aYou made it!";
    public static final String HELPED_SUBTITLE = "&7Great dropping together";
    public static final String HELPED = "&aYou made it to the bottom! &7(With a little help from the group, so no time"
            + " for you this drop.)";
    /** The same when it is a finish all the same ({@link DropperRun#helpedFinish}): its star is on its way. */
    public static final String HELPED_STAR = "&aYou made it to the bottom! &7(With a little help from the group: a star,"
            + " and no time this drop.)";

    // ---- the Endless Dropper ----------------------------------------------------------------------------

    /** A flag, before the first go: where does it start? */
    public static final String WHERE_TITLE = "&bWhere from?";
    public static final String WHERE_BAR = "&eFrom a flag, or from the top? &7Pick one in your hotbar";
    /** A new go from the top. */
    public static final String NEW_GO_ITEM = "&aNew go!";
    public static final List<String> NEW_GO_LORE = List.of("&7From the top, with 3 hearts.");
    /** Every flag's lore: what a go from the top has that one from a flag hasn't. */
    public static final List<String> FLAG_LORE = List.of("&7Start here, with 3 hearts.",
            "&7The way from the top has the tokens for", "&7landing levels 5, 10 and 15, and your best.");
    /** The kit's way back up while a go is on. */
    public static final String LEDGE_ITEM = "&eBack to the ledge";
    public static final List<String> LEDGE_LORE = List.of("&7Costs a heart once you have jumped.");
    /** ...and once the hearts are gone. */
    public static final List<String> LEDGE_FREE_LORE = List.of("&7It costs nothing now: fall as long as you like.");
    /** The go is over: under how deep it was. */
    public static final String NEW_BEST = "&6New best!";
    public static final String OVER_SUBTITLE = "&7Great falling!";
    /** The course screen's rules. */
    public static final List<String> ENDLESS_RULES = List.of("Fall through the holes into the water.",
            "It never ends: how deep can you get?", "You have 3 hearts, and a bonk takes one.",
            "Every 5th level is a flag, and gives a heart back.");

    /** A flag to start from, its level in the NAME (and on the picture): "&amp;eFrom the flag at level 6". */
    public static String flagItem(int level) {
        return "&eFrom the flag at " + TrialText.level(level);
    }

    /** What the others read while the leader is asked where from. */
    public static String whereBar(String leader) {
        return "&7" + (leader == null || leader.isEmpty() ? "The leader" : "&f" + leader + "&7") + " picks where you start...";
    }

    /** A share of the first finish held back by the day's token limit: nothing of it is used up. */
    public static final String SHARE_LIMIT = "&7You've reached today's token limit - land this level again another day"
            + " for its tokens.";

    /** The hearts as they are shown, never a word: "&amp;c❤❤&amp;8❤". */
    public static String hearts(int left) {
        int n = Math.max(0, Math.min(EndlessDrop.HEARTS, left));
        return (n > 0 ? "&c" + "❤".repeat(n) : "") + (n < EndlessDrop.HEARTS ? "&8" + "❤".repeat(EndlessDrop.HEARTS - n) : "");
    }

    /** The action bar: the hearts and the level, nothing to read. */
    public static String endlessBar(int hearts, int level, boolean test, boolean voided) {
        return (test ? "&dTest " : "") + hearts(hearts) + " &fLevel " + level + (voided ? " &8(won't count)" : "");
    }

    /** The go is over: "&amp;bLevel 11!". */
    public static String overTitle(int level) {
        return "&bLevel " + level + "!";
    }

    /** ...and in chat, for whoever reads ({@code again}: they can start the new go themselves). */
    public static String over(int level, boolean best, boolean again) {
        return "&bYou got to level " + level + "! " + (best ? "&6That's a new best! " : "")
                + (again ? "&7Keep falling, or start a new go in your hotbar." : "&7Keep falling as long as you like.");
    }

    /** "&amp;7Endless Dropper: how deep can you get? 3 hearts. Ready..." */
    public static final String ENDLESS_READY = "&7It never ends: how deep can you get? You have 3 hearts. Ready...";

    /** The pool's action bar: "&7Waiting for Lilah &8(12)". */
    public static String waitingFor(java.util.List<String> names, int seconds) {
        if (names == null || names.isEmpty()) {
            return "&7Here we go...";
        }
        return "&7Waiting for &f" + String.join("&7, &f", names) + (seconds >= 0 ? " &8(" + seconds + ")" : "");
    }

    public static final String BONK_TITLE = "&eBonk!";

    /** ...and its subtitle: "&amp;7Back to the top of level 2." ({@code level} 1-based). */
    public static String bonkSubtitle(int level) {
        return "&7Back to the top of " + TrialText.level(level) + ".";
    }

    /** The last splash's title. */
    public static final String SPLASH_TITLE = "&6Splash!";

    /** ...and its subtitle: "&amp;f0:21.4 &amp;7· ★★★" (no stars: just the time). */
    public static String splashSubtitle(long ms, int stars) {
        String time = "&f" + TrialText.time(ms);
        return stars > 0 ? time + " &7· " + com.dierks.homecraft.games.gen.api.Stars.text(stars) : time;
    }

    /** The result's bonk line: "&amp;aNo bonks - perfect drop!", or "&amp;eBonks: 2". */
    public static String bonks(int bonks) {
        return bonks <= 0 ? "&aNo bonks - perfect drop!" : "&eBonks: " + bonks;
    }

    /** After the bonk line when a gold time earned 2 stars: on a Hard dropper the third star needs a clean run. */
    public static final String GOLD_BUT_BONK = "&7Gold time, but a bonk: 3 stars on a Hard dropper need a clean run.";

    /** "1 bonk", "2 bonks". */
    public static String bonkCount(int n) {
        return n + (n == 1 ? " bonk" : " bonks");
    }

    /**
     * The clock line: "&amp;e0:12.4 &amp;7· level 2 of 5 · 1 bonk" (no bonks: none said), a test run's in
     * pink, a voided one's red and marked.
     *
     * @param level the level on, 1-based
     */
    public static String clock(long ms, int level, int levels, int bonks, boolean test, boolean voided) {
        String head = test ? "&dTest &e" : voided ? "&c" : "&e";
        return head + TrialText.time(ms) + " &7· " + TrialText.level(level, levels)
                + (bonks > 0 ? " · " + bonkCount(bonks) : "") + (voided ? " &8(won't count)" : "");
    }

    /** Every line and name above, with sample values, for the copy test. */
    public static List<String> everyLine() {
        java.util.List<String> out = new java.util.ArrayList<>(List.of(OFFER_TITLE, OFFER_SUBTITLE, OFFER, OFFER_BAR,
                PRACTICE_ITEM, STRAIGHT_ITEM, TIMED_ITEM, PRACTICE_TITLE, PRACTICE_SUBTITLE, PRACTICE_BAR,
                PRACTICE_SPLASH, PRACTICE_BONK, PRACTICE_SKIPPED, BACK_ITEM, TIP, CLOCK_RULE, PRACTICE_ON_START,
                START_WITH_PRACTICE, BONK_TITLE, SPLASH_TITLE, GOLD_BUT_BONK, DropperLayout.GEOMETRY_REFUSED,
                TOGETHER_TITLE, TOGETHER_SUBTITLE, WAIT_START_BAR, WAIT_SUBTITLE, CARRY_TITLE, CARRY_SUBTITLE,
                WHERE_TITLE, WHERE_BAR, NEW_GO_ITEM, LEDGE_ITEM, NEW_BEST, OVER_SUBTITLE, ENDLESS_READY,
                SHARE_LIMIT, HELPED, HELPED_STAR, HELPED_TITLE, HELPED_SUBTITLE, flagItem(6), flagItem(116), whereBar("Dad"),
                whereBar("")));
        out.addAll(LEDGE_FREE_LORE);
        out.addAll(NEW_GO_LORE);
        out.addAll(FLAG_LORE);
        out.addAll(LEDGE_LORE);
        out.addAll(ENDLESS_RULES);
        for (int level : new int[]{1, 9, 10, 25, 26, 999}) {
            out.add(overTitle(level));
            out.add(over(level, true, true));
            out.add(over(level, false, false));
            for (int h = 0; h <= EndlessDrop.HEARTS; h++) {
                out.add(hearts(h));
                out.add(endlessBar(h, level, h == 1, h == 2));
            }
        }
        out.addAll(PRACTICE_LORE);
        out.addAll(STRAIGHT_LORE);
        out.addAll(TIMED_LORE);
        out.addAll(BACK_LORE);
        for (int n = 1; n <= 10; n++) {
            out.add(ready(n));
            out.add(levelTitle(n));
            out.add(levelSubtitle(n));
            out.add(bonkSubtitle(n));
            out.add(bonks(n - 1));
            out.add(splashSubtitle(21_400, Math.min(3, n - 1)));
            out.add(clock(12_400, n, 10, n - 1, false, false));
            out.add(clock(12_400, n, 10, n - 1, true, false));
            out.add(clock(12_400, n, 10, n - 1, false, true));
        }
        return out;
    }
}
