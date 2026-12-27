package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;

import java.util.Locale;

/**
 * What the play's sentence tells beyond the numbers: hints only, every play can be shown without them. After REVERSED only
 * the rest counts, and what a flag or a review says is no part of the play.
 */
final class Words {

    final boolean scramble;
    final boolean direct;
    final boolean shotgun;
    final boolean touchback;
    final boolean fairCatch;
    final boolean downed;
    final boolean out;
    final boolean blocked;
    final boolean muffed;
    final boolean fumbled;
    final boolean onside;
    final boolean sacked;
    final boolean pass;
    final boolean run;
    final boolean punt;
    final boolean kickoff;
    final boolean defended;
    final boolean toNobody;
    final boolean twoByPass;
    final boolean returned;
    final boolean wideLeft;
    final boolean wideRight;
    final boolean kickShort;
    final boolean deep;
    /** Which gap a run goes to: 0 the middle, 1 guard, 2 tackle, 3 end; -1 not said. */
    final int gap;

    Words(Play play) {
        String all = play.text() == null ? "" : play.text().toLowerCase(Locale.ROOT);
        int back = all.lastIndexOf("reversed");
        if (back >= 0 && back + 9 < all.length()) {
            all = all.substring(back + 8);
        }
        int two = all.indexOf("two-point");
        twoByPass = two >= 0 && all.indexOf("pass", two) > 0;
        String s = until(until(until(until(all, "two-point"), "extra point"), "penalty on"), "the replay official");
        scramble = s.contains("scrambl");
        direct = s.contains("direct snap");
        shotgun = s.contains("shotgun");
        touchback = s.contains("touchback");
        fairCatch = s.contains("fair catch");
        downed = s.contains("downed");
        out = s.contains(" ob ") || s.contains("out of bounds");
        blocked = s.contains("blocked");
        muffed = s.contains("muff");
        fumbled = s.contains("fumble");
        onside = s.contains("onside");
        sacked = s.contains("sacked");
        pass = s.contains(" pass ");
        run = s.contains(" runs ") || s.contains(" rushes ") || s.contains(" up the middle") || s.contains(" guard ")
                || s.contains(" tackle ") || s.contains(" end ");
        punt = s.contains(" punts ");
        kickoff = s.contains(" kicks ") && !s.contains("field goal");
        int miss = s.indexOf("incomplete");
        String rest = miss < 0 ? "" : s.substring(miss);
        defended = rest.contains("(") || rest.contains("broken up");
        toNobody = miss >= 0 && !rest.contains(" to ") && !rest.contains("intended") && play.who().size() < 2;
        returned = s.contains("return");
        wideLeft = s.contains("wide left");
        wideRight = s.contains("wide right");
        kickShort = s.contains("no good, short") || s.contains("is short");
        deep = s.contains(" deep ");
        gap = s.contains("up the middle") ? 0 : s.contains(" guard") ? 1 : s.contains(" tackle") ? 2 : s.contains(" end ") ? 3 : -1;
    }

    private static String until(String s, String word) {
        int at = s.indexOf(word);
        return at > 0 ? s.substring(0, at) : s;
    }
}
