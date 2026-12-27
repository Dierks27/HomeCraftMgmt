package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The one readable line of a play: the scorers' own sentence with last names only, without the men who made the tackle, the
 * reviews and the injuries, the flags told plainly. What happened keeps its usual words (" pass ", "sacked", "up the middle",
 * "fair catch", "out of bounds", "muffs", "fumbles", "onside", "BLOCKED", "touchback"): the choreographer looks for them.
 */
final class Wording {

    private static final Pattern NAME = Pattern.compile("(?:[A-Z]{2,3}-)?" + Sentence.NAME.substring("(?<![A-Za-z.])".length()));
    private static final Pattern PLACE = Pattern.compile("\\b(to|at|from)(?: the)? ([A-Z]{2,3}) (-?\\d{1,3})\\b");

    private static final int LONG = 240;

    private Wording() {
    }

    static String line(Sentence s, Kind kind, Side td, Extra x, boolean downs, TapeMaker tape, String raw) {
        StringBuilder out = new StringBuilder();
        if (kind == Kind.PENALTY) {
            for (Sentence.Flag f : s.flags) {
                add(out, flag(f, tape));
            }
            if (s.flags.isEmpty()) {
                add(out, plain(raw));
            }
            if (s.noPlay) {
                add(out, s.action.contains("TOUCHDOWN") ? "The touchdown does not count." : "No play.");
            }
            return out.toString();
        }
        add(out, told(s.action, kind, tape));
        if (s.reversed) {
            add(out, "(The call was changed after a review.)");
        }
        for (Sentence.Flag f : s.flags) {
            add(out, flag(f, tape));
        }
        if (downs) {
            add(out, "Turnover on downs.");
        }
        if (td != Side.NONE) {
            add(out, extra(s, x));
            if (s.runBack) {
                add(out, runBack(tape.team(td.other())));
            }
        }
        return out.toString();
    }

    static String runBack(Team by) {
        return "The " + by.name() + " run the try back the other way: 2 points!";
    }

    /** The scorers' words, made readable. */
    static String told(String action, Kind kind, TapeMaker tape) {
        Matcher brief = Pattern.compile("^(.+) Safety\\.?$").matcher(action);
        if (brief.find()) {
            return "SAFETY (" + Sentence.shortName(brief.group(1)) + ").";
        }
        String t = action.replaceAll(Sentence.NAME + " Aborted\\. ?", "").replaceAll(", touched at " + Sentence.SPOT, "")
                .replace("in End Zone", "in the end zone").replace("to landing zone to end zone", "to end zone")
                .replace("to end zone", "into the end zone").replace(", Touchback", ", touchback");
        t = t.replaceAll("(" + Sentence.NAME + ") \\(didn't try to advance\\) to (" + Sentence.SPOT + ")(?: for no gain)?", "$1 falls on it at $2");
        // "X to GB 14 for no gain" after he picked it off there says nothing new
        t = t.replaceAll("(?<=\\.) " + Sentence.NAME + " to " + Sentence.SPOT + " for no gain(?: \\([^)]*\\))?\\.?", "");
        t = t.replaceAll("(?<=\\. )(" + Sentence.NAME + ") for (-?\\d+) yards?, TOUCHDOWN", "$1 runs it back $2 yards, TOUCHDOWN");
        // who broke up the pass or sacked him is worth a word, who made the tackle is not
        if (kind == Kind.INCOMPLETE) {
            t = t.replaceFirst(" \\((" + Sentence.NAME + ")(?:[;,][^)]*)?\\)", ", broken up by $1");
        }
        if (t.contains("sacked")) {
            t = t.replaceFirst("sacked( [^(]*?)? \\((?:sack split by )?(" + Sentence.NAME + ")[^)]*\\)", "sacked by $2$1");
        }
        t = t.replaceAll(" ?\\((?!Shotgun|No Huddle)[^)]*\\)", "").replaceAll(" ?\\[[^\\]]*\\]", "");
        t = t.replaceAll(",? (?:Center|Holder)-" + Sentence.NAME, "");
        t = t.replaceAll("pushed ob at (" + Sentence.SPOT + ")( for (?:-?\\d+ yards?|no gain))?", "to $1$2, pushed out of bounds")
                .replaceAll("ran ob at (" + Sentence.SPOT + ")( for (?:-?\\d+ yards?|no gain))?", "to $1$2, out of bounds")
                .replaceAll("sacked( by [^ ]+)? ob at (" + Sentence.SPOT + ")( for (?:-?\\d+ yards?|no gain))?", "sacked$1 at $2$3, out of bounds")
                .replaceAll("\\bob\\b", "out of bounds");
        t = t.replace("ball out of bounds", "the ball goes out of bounds");
        t = t.replace("RECOVERED", "recovered").replaceAll("(?<=\\. )FUMBLES", "Fumbles").replace("FUMBLES", "fumbles")
                .replace("MUFFS catch", "muffs the catch").replace("(Aborted) ", "")
                .replace("and recovers at", "and gets it back at");
        t = t.replace("TOUCHDOWN NULLIFIED by Penalty", "but the touchdown does not count");
        t = t.replaceAll("for -(\\d+) yards?", "for a loss of $1").replace("intended for", "for");
        t = t.replaceAll("(" + Sentence.NAME + ") (left|right) (end|tackle|guard)", "$1 runs $2 $3")
                .replaceAll("(" + Sentence.NAME + ") up the middle", "$1 runs up the middle")
                .replaceAll("(?<=[.,)] |^)(" + Sentence.NAME + ") to (?=[A-Z]{2,3} |50)", "$1 goes to ");
        t = places(t);
        t = names(t, tape);
        t = t.replaceAll(" ,", ",").replaceAll("\\s+", " ").replaceAll("\\.( ?\\.)+", ".").trim();
        if (t.length() > LONG) { // the last play's pile of laterals
            int stop = t.lastIndexOf(". ", LONG);
            t = t.substring(0, stop > 0 ? stop : LONG) + " ...";
        }
        return t.endsWith(".") || t.isEmpty() ? t : t + ".";
    }

    /** "to CIN 41" is the 41 yard line of the Bengals: "to the CIN 41", in the scoreboard's codes. */
    private static String places(String t) {
        Matcher m = PLACE.matcher(t);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            int n = Integer.parseInt(m.group(3));
            m.appendReplacement(out, n <= 0 ? m.group(1).equals("to") ? "into the end zone" : "in the end zone"
                    : m.group(1) + " the " + Team.code(m.group(2)) + " " + n);
        }
        m.appendTail(out);
        return out.toString().replaceAll("\\b(to|at|from) 50\\b", "$1 midfield");
    }

    private static String names(String t, TapeMaker tape) {
        Matcher m = NAME.matcher(t);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String n = m.group();
            String of = "";
            Matcher c = Pattern.compile("^([A-Z]{2,3})-").matcher(n);
            if (c.find()) {
                Team team = tape.team(tape.side(c.group(1)));
                of = team == null ? "" : "the " + team.name() + "' ";
                n = n.substring(c.end());
            }
            m.appendReplacement(out, Matcher.quoteReplacement(of + Sentence.shortName(n)));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String flag(Sentence.Flag f, TapeMaker tape) {
        Team t = tape.team(tape.side(f.team()));
        String out = "Penalty on " + (t == null ? f.team() : "the " + t.name())
                + (f.player().isEmpty() ? "" : " (" + Sentence.shortName(f.player()) + ")") + ": " + f.foul().toLowerCase(Locale.ROOT);
        return out + (f.declined() ? ", declined." : f.offsetting() ? ", offsetting." : f.yards() > 0 ? ", " + f.yards() + (f.yards() == 1 ? " yard." : " yards.") : ".");
    }

    static String extra(Sentence s, Extra x) {
        String how = s.twoTry.isEmpty() ? "" : s.twoTry.contains(" pass") ? " by a pass" : s.twoTry.contains("sacked") ? "" : " by a run";
        return switch (x) {
            case GOOD -> "The extra point is good.";
            case MISS -> "The extra point is no good.";
            case TWO -> "Two-point try" + how + ": good!";
            case TWO_MISS -> "Two-point try" + how + ": no good.";
            case NONE -> "";
        };
    }

    static String timeout(String text, TapeMaker tape) {
        Matcher m = Pattern.compile("(?i)timeout #?(\\d)? ?by ([A-Z]{2,3})").matcher(text);
        if (m.find()) {
            Team t = tape.team(tape.side(m.group(2)));
            if (t != null) {
                return "Timeout, " + t.name() + (m.group(1) == null ? "." : " (number " + m.group(1) + ").");
            }
        }
        return "Timeout.";
    }

    /** A sentence nobody understood, tidied. */
    static String plain(String raw) {
        Sentence s = new Sentence(raw);
        String t = s.action.isBlank() ? Sentence.tidy(raw) : s.action;
        return t.replaceAll(" ?\\[[^\\]]*\\]", "").trim();
    }

    // ---- the short words that stand in for a sentence ----

    static Extra briefTry(String words, Extra fallback) {
        if (words == null) {
            return fallback;
        }
        String w = words.toLowerCase(Locale.ROOT);
        boolean miss = w.contains("fail") || w.contains("block") || w.contains("miss") || w.contains("no good");
        if (w.contains("two-point") || w.contains("two point") || w.contains("2pt") || w.contains("2-point")) {
            return miss ? Extra.TWO_MISS : Extra.TWO;
        }
        return miss ? Extra.MISS : w.contains("kick") || w.contains("pat") ? Extra.GOOD : fallback;
    }

    static String brief(List<String> who, Kind kind, int yards, Side td, Extra x) {
        String a = who.get(0);
        String b = who.get(who.size() - 1);
        String n = yards + (yards == 1 ? " yard" : " yards");
        String t = switch (kind) {
            case PASS -> a + " pass to " + b + " for " + n;
            case INTERCEPTION -> "INTERCEPTED by " + b + ", back " + n;
            case FUMBLE -> "A fumble, recovered by " + b + (yards > 0 ? ", back " + n : "");
            case PUNT -> b + " returns the punt " + n;
            case KICKOFF -> b + " returns the kickoff " + n;
            case FIELD_GOAL -> td == Side.NONE ? a + " " + yards + " yard field goal is GOOD" : "The field goal is BLOCKED, " + b + " back " + n;
            default -> a + " runs for " + n;
        };
        String e = extra(new Sentence(""), x);
        return t + (td == Side.NONE ? "." : ", TOUCHDOWN.") + (e.isEmpty() ? "" : " " + e);
    }

    private static void add(StringBuilder out, String s) {
        if (!s.isEmpty()) {
            out.append(out.isEmpty() ? "" : " ").append(s);
        }
    }
}
