package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Play;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the play's sentence tells beyond the numbers: hints only, every play can be shown without them. */
final class Words {

    final boolean scramble;
    final boolean direct;
    final boolean shotgun;
    final boolean touchback;
    final boolean fairCatch;
    final boolean downed;
    /** It went over the side line somehow; {@link #over}: in the hands of a man; {@link #rolls}: the ball alone. */
    final boolean out;
    final boolean over;
    final boolean rolls;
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
    /** It came back off a post. */
    final boolean upright;
    final boolean crossbar;
    final boolean kickShort;
    final boolean deep;
    /** How far the returner of a kick came before he lost it, yards; NaN when he did not or nobody says. */
    final double beforeTheFumble;
    /** How far a play had come when the ball was given on to somebody else, yards; NaN when it was not or nobody says. */
    final double beforeTheLateral;
    final boolean lateral;
    /** Which gap a run goes to: 0 the middle, 1 guard, 2 tackle, 3 end; -1 not said. */
    final int gap;

    Words(Play play) {
        String text = play.text() == null ? "" : play.text().toLowerCase(Locale.ROOT);
        Facts facts = play.facts();
        boolean told = !facts.action().isEmpty();
        twoByPass = facts.trying() != null ? facts.trying().pass() : text.contains("two-point") && text.indexOf("pass", text.indexOf("two-point")) > 0;
        String s = told ? facts.action().toLowerCase(Locale.ROOT) : only(text, play.td() != Play.Side.NONE);
        scramble = facts.scrambles() || s.contains("scrambl");
        direct = s.contains("direct snap");
        shotgun = s.contains("shotgun");
        touchback = s.contains("touchback");
        fairCatch = s.contains("fair catch");
        downed = s.contains("downed");
        out = facts.out() != Facts.Out.NO || !told && (s.contains(" ob ") || s.contains("out of bounds"));
        over = told ? facts.out() == Facts.Out.RAN || facts.out() == Facts.Out.PUSHED : out;
        rolls = told ? facts.out() == Facts.Out.BALL : out;
        blocked = facts.blocked() || !told && s.contains("blocked");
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
        upright = s.contains("upright") || s.contains("crossbar");
        crossbar = s.contains("crossbar");
        wideLeft = s.contains("wide left") || s.contains("left upright");
        wideRight = s.contains("wide right") || s.contains("right upright");
        kickShort = s.contains("no good, short") || s.contains("is short");
        deep = s.contains(" deep ");
        lateral = s.contains("lateral to ");
        beforeTheFumble = punt || kickoff ? yards(s, "fumble") : Double.NaN;
        beforeTheLateral = yards(s, "lateral to ");
        gap = s.contains("up the middle") ? 0 : s.contains(" guard") ? 1 : s.contains(" tackle") ? 2 : s.contains(" end ") ? 3 : -1;
    }

    /**
     * What a play made up by hand says about itself. A flag, the try after a touchdown and a review are other stories: "blocked"
     * and "out of bounds" in them mean nothing here. (The feed cuts its own sentences: {@link Facts#action}.)
     */
    private static String only(String all, boolean score) {
        int back = all.lastIndexOf("reversed");
        if (back >= 0 && back + 9 < all.length()) {
            all = all.substring(back + 8);
        }
        String s = until(until(until(until(all, "two-point"), "extra point"), "penalty on"), "the replay official");
        int touchdown = s.indexOf("touchdown");
        return touchdown > 0 && score ? s.substring(0, touchdown + 9) : s;
    }

    private static final Pattern YARDS = Pattern.compile("for (?:(a loss of )?(\\d+)(?: yards?)?|(no gain))[.,;]");

    /** The last "for 34 yards" before that word. */
    private static double yards(String s, String word) {
        int at = s.indexOf(word);
        double far = Double.NaN;
        if (at > 0) {
            Matcher m = YARDS.matcher(s.substring(0, at));
            while (m.find()) {
                far = m.group(3) != null ? 0 : (m.group(1) != null ? -1 : 1) * Double.parseDouble(m.group(2));
            }
        }
        return far;
    }

    private static String until(String s, String word) {
        int at = s.indexOf(word);
        return at > 0 ? s.substring(0, at) : s;
    }
}
