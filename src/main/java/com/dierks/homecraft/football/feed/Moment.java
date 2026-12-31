package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A moment of a game as anybody would write it down from the score board, "q3 7:42": quarter (5 and more in overtime) and how
 * many seconds are left on the clock.
 */
public record Moment(int quarter, int seconds) {

    /** A quarter; the regular season's overtime is shorter. */
    private static final int LONGEST = 15 * 60;
    private static final Pattern WRITTEN = Pattern.compile("(?:q(?:uarter)?\\s*)?(\\d)(?:st|nd|rd|th)?(?:\\s*q(?:uarter|tr)?)?[\\s,@-]+(\\d{1,2})?:(\\d{2})");
    private static final Pattern OVERTIME = Pattern.compile("(?:ot|overtime)\\s*(\\d?)[\\s,@-]+(\\d{1,2})?:(\\d{2})");

    /** "q3 7:42", "3 7:42", "3rd 7:42", "Q3, 0:09", "ot 5:00"; null when it is nothing of the kind. */
    public static Moment parse(String written) {
        String w = written == null ? "" : written.trim().toLowerCase(Locale.ROOT);
        Matcher m = WRITTEN.matcher(w);
        int quarter;
        if (m.matches()) {
            quarter = Integer.parseInt(m.group(1));
        } else {
            m = OVERTIME.matcher(w);
            if (!m.matches()) {
                return null;
            }
            quarter = m.group(1).isEmpty() ? 5 : 4 + Integer.parseInt(m.group(1));
        }
        int minutes = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        int seconds = Integer.parseInt(m.group(3));
        return quarter < 1 || seconds > 59 || minutes * 60 + seconds > LONGEST ? null : new Moment(quarter, minutes * 60 + seconds);
    }

    /** "7:42" as seconds, or -1. */
    static int clock(String told) {
        Matcher m = Pattern.compile("(\\d{1,2})?:(\\d{2})(?:\\.\\d+)?").matcher(told == null ? "" : told.trim());
        return m.matches() ? (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 60) + Integer.parseInt(m.group(2)) : -1;
    }

    /**
     * The play with players in it that is nearest to this moment of the game, by the clock at its snap: its place on the tape,
     * -1 when that quarter has none. Of two that are as near the earlier one.
     */
    public int nearest(Tape t) {
        List<Play> plays = t.plays();
        int best = -1;
        int far = Integer.MAX_VALUE;
        for (int i = 0; i < plays.size(); i++) {
            Play p = plays.get(i);
            int at = clock(p.clock());
            if (p.quarter() == quarter && p.kind().acted() && at >= 0 && Math.abs(at - seconds) < far) {
                far = Math.abs(at - seconds);
                best = i;
            }
        }
        return best;
    }
}
