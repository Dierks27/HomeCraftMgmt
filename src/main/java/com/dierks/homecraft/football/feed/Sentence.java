package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play.Extra;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The scorers' sentence about one play, taken apart: what happened, the flags, the try after a touchdown. The part about
 * reviews and injuries is dropped, and when a call was REVERSED only what comes after that word counts.
 *
 * <p>The play itself ends where the first flag or the try begins, and with the word touchdown: a flag may be called "Illegal
 * Block", "Fair Catch Interference" or "Player Out of Bounds on Kick" without anything of the kind in the play.
 */
final class Sentence {

    /** "J.Burrow", "A.St. Brown", "L.Van Ness", "Ji.Horn", "J.Smith-Njigba". */
    static final String NAME = "(?<![A-Za-z.])[A-Z][A-Za-z']{0,3}\\.(?:St\\. ?|Van |Vander |Von |De |La |van (?:den |der )?|de |da )?[A-Z][A-Za-z'\u2019]*(?:-[A-Z][A-Za-z'\u2019]*)*";
    /** "IND 35", "KC -1" or just "50". */
    static final String SPOT = "(?:[A-Z]{2,3} -?\\d{1,3}|50\\b)";

    private static final Pattern FLAG = Pattern.compile("(?:PENALTY|Penalty) on ");
    private static final Pattern STOP = Pattern.compile("(?<!St)\\.(?= |$)");
    private static final Pattern INJURY = Pattern.compile("[A-Z]{2,3}-" + NAME + " was injured during the play\\.");
    private static final Pattern REPORTED = Pattern.compile("(?:^|(?<=[.)] )|(?<=\\) ))[^.]*(?:" + NAME + "[^.]*)+ reported in as eligible\\.");
    private static final Pattern REVIEW = Pattern.compile(
            "(?:The Replay Official|The replay official|[A-Z][A-Za-z]+(?: [A-Z][A-Za-z]+){0,2}(?= challenged)|Upon further review)"
                    + "[^.]*(?:reviewed|challenged)[^.]*\\.(?: ?The ruling on the field (?:stands|was confirmed|is confirmed)\\.)?"
                    + "(?: ?\\(Timeout #\\d\\.?\\)\\.?)?");
    private static final Pattern KICK_TRY = Pattern.compile("(" + NAME + ") extra point is ([A-Za-z ]+)"
            + "(?:\\([^)]*\\)|(?:Center|Holder)-" + NAME + "|[^.(])*+\\.?");
    /** The other side got hold of the try and may run it back for two points of its own. */
    private static final Pattern OTHER_WAY = Pattern.compile("DEFENSIVE TWO-POINT ATTEMPT\\.?(.*?)(?:ATTEMPT (SUCCEEDS|FAILS)\\.?|$)");
    private static final Pattern TWO_TRY = Pattern.compile("TWO-POINT CONVERSION ATTEMPT\\.?(.*?)(?:ATTEMPT (SUCCEEDS|FAILS)\\.?|$)", Pattern.DOTALL);

    /** One flag. */
    record Flag(String team, String player, String foul, int yards, String from, boolean declined, boolean offsetting, boolean noPlay) {
    }

    /** What happened, names and places as they were written, and no word of flags or the try; empty when only a flag was. */
    final String action;
    final List<Flag> flags = new ArrayList<>();
    /** The play does not count. */
    final boolean noPlay;
    final boolean reversed;
    final Extra extra;
    /** The two-point try in the scorers' words, or empty. */
    final String twoTry;
    /** All that is said about the try, a kick or not. */
    final String wholeTry;
    /** The try was run back for two points the other way. */
    final boolean runBack;

    Sentence(String text) {
        String all = tidy(text);
        int turn = all.lastIndexOf("REVERSED");
        boolean changed = false;
        String tryOnly = "";
        if (turn >= 0) {
            String before = all.substring(0, turn) + "."; // the end of the sentence about the review
            String after = tidy(all.substring(turn + 8).replaceFirst("^[ .)]+", "").replaceFirst("^\\(Timeout #\\d\\.?\\)\\.?", ""));
            if (before.contains("TOUCHDOWN") && !after.contains("TOUCHDOWN") && isTry(after)) {
                tryOnly = after; // only the try after the touchdown was looked at again
                all = before;
            } else {
                all = after.length() < 8 ? before : after;
            }
            changed = true;
        }
        reversed = changed;
        all = all.replaceAll("\\*\\* Injury Update:.*?(?:returned to the game|return to the game|return is [a-z]+|out for the game)\\.?", " ");
        all = INJURY.matcher(all).replaceAll(" ");
        all = REVIEW.matcher(all).replaceAll(" ");
        all = REPORTED.matcher(all).replaceAll(" ");
        all = all.replaceAll("Fumble Forced by \\d+-" + NAME + "\\.?", " ").replaceAll("\\d+-second runoff(?: avoided| declined)?\\.?", " ")
                .replaceAll("[A-Z][a-z ]* was assisted by replay\\.?", " ").replaceAll(", impetus ends at " + SPOT, "");

        // the try first: a flag may stand before or after it
        String tries = tryOnly.isEmpty() ? all : tryOnly;
        Extra x = Extra.NONE;
        String two = "";
        String whole = "";
        Matcher other = OTHER_WAY.matcher(tries);
        runBack = other.find() && "SUCCEEDS".equals(other.group(2));
        tries = OTHER_WAY.matcher(tries).replaceAll(" ");
        all = OTHER_WAY.matcher(all).replaceAll(" ");
        Matcher m = TWO_TRY.matcher(tries);
        if (m.find()) {
            two = m.group(1).trim();
            whole = m.group();
            boolean done = "SUCCEEDS".equals(m.group(2)) || m.group(2) == null && two.contains(" is complete");
            x = done ? Extra.TWO : m.group(2) == null && two.isEmpty() ? Extra.NONE : Extra.TWO_MISS;
        } else {
            m = KICK_TRY.matcher(tries);
            if (m.find()) {
                x = m.group(2).trim().toUpperCase(Locale.ROOT).startsWith("GOOD") ? Extra.GOOD : Extra.MISS;
                whole = m.group();
            }
        }
        extra = x;
        twoTry = two;
        wholeTry = whole;
        all = KICK_TRY.matcher(TWO_TRY.matcher(all).replaceAll(" ")).replaceAll(" ");

        StringBuilder rest = new StringBuilder();
        boolean off = false;
        Matcher f = FLAG.matcher(all);
        int at = 0;
        int first = -1;
        while (f.find(at)) {
            first = first < 0 ? f.start() : first;
            rest.append(all, at, f.start()).append(' ');
            Matcher stop = STOP.matcher(all).region(f.end(), all.length()); // a flag is one sentence
            int end = stop.find() ? stop.end() : all.length();
            Flag flag = flag(all.substring(f.end(), end));
            flags.add(flag);
            off |= flag.noPlay;
            at = end;
        }
        rest.append(all.substring(at));
        noPlay = off;
        String play = flags.isEmpty() ? all : all.substring(0, first);
        if (play.replaceAll("\\([^)]*\\)", "").isBlank()) {
            play = rest.toString(); // told after its flag
        }
        action = tidy(TO_THE_TOUCHDOWN.matcher(play).replaceFirst("$1"));
    }

    private static final Pattern TO_THE_TOUCHDOWN = Pattern.compile("(TOUCHDOWN(?: NULLIFIED(?: by Penalty)?)?\\.?).*", Pattern.DOTALL);

    private static boolean isTry(String s) {
        return s.contains("TWO-POINT") || s.contains("extra point") || s.contains("ATTEMPT SUCCEEDS") || s.contains("ATTEMPT FAILS");
    }

    private static final Pattern FLAG_WHO = Pattern.compile("^([A-Z]{2,3})(?:-(" + NAME.substring("(?<![A-Za-z.])".length()) + "))?");

    private static Flag flag(String s) {
        Matcher w = FLAG_WHO.matcher(s);
        String team = "";
        String player = "";
        String rest = s;
        if (w.find()) {
            team = w.group(1);
            player = w.group(2) == null ? "" : w.group(2);
            rest = s.substring(w.end());
        }
        String[] parts = rest.replaceFirst("^[ ,]+", "").split(",");
        Matcher y = Pattern.compile("(\\d+) yards?").matcher(rest);
        Matcher spot = Pattern.compile("(?:enforced|placed) at (" + SPOT + ")").matcher(rest);
        String low = rest.toLowerCase(Locale.ROOT);
        return new Flag(team, player, parts[0].replaceAll("[ .]+$", "").trim(), y.find() ? Integer.parseInt(y.group(1)) : 0, spot.find() ? spot.group(1) : null,
                low.contains("declined"), low.contains("offsetting"), rest.contains("No Play"));
    }

    static String tidy(String s) {
        return s == null ? "" : s.replace('\u00a0', ' ').replaceAll("\\s+", " ")
                .replaceAll("(?<=[a-z\\d)\\]]\\.|[A-Z]{4}\\.)(?<!(?:^|[ (\\[-])[A-Z][a-z']{1,3}\\.)(?=[A-Z(])", " ").trim();
    }

    /** "St. Brown" out of "A.St. Brown"; a full name ("Joe Burrow") gives its last part. */
    static String shortName(String n) {
        String s = n.trim().replaceFirst("^[A-Z]{2,3}-(?=[A-Z])", "");
        int dot = s.indexOf('.');
        if (dot > 0 && dot <= 4 && dot + 1 < s.length() && s.charAt(dot + 1) != ' ') {
            return s.substring(dot + 1).trim();
        }
        s = s.replaceFirst(" (?:Jr\\.?|Sr\\.?|I{2,3}|IV|V)$", "");
        int gap = s.indexOf(' ');
        return gap < 0 ? s : s.substring(gap + 1).trim();
    }
}
