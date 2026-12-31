package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Play.Side;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Who is a quarterback, by what everybody did in this one game: a tape must tell without waiting for the teams' rosters, which
 * know better (Roster.sure).
 */
final class Passers {

    private static final int THROWS = 0;
    private static final int RUNS = 1;
    private static final int CATCHES = 2;

    private final Map<Named, int[]> hands = new HashMap<>();

    /** One play more, in the scorers' words. */
    void count(String action, Side side) {
        if (side == Side.NONE) {
            return;
        }
        Matcher m = TapeMaker.PASS.matcher(action);
        if (m.find()) {
            hand(m.group(1), side, THROWS);
            String to = m.group(6) != null ? m.group(6) : m.group(5);
            if (to != null && m.group(2) == null) {
                hand(to, side, CATCHES);
            }
            return;
        }
        for (Pattern p : List.of(TapeMaker.SACK, TapeMaker.SPIKE, TapeMaker.KNEEL, TapeMaker.RUN)) {
            m = p.matcher(action);
            if (m.find()) {
                hand(m.group(1), side, p == TapeMaker.RUN ? RUNS : THROWS);
                return;
            }
        }
    }

    private void hand(String man, Side side, int what) {
        hands.computeIfAbsent(new Named(man, side), n -> new int[3])[what]++;
    }

    /** He throws, and not only once for fun. */
    boolean has(Named man) {
        int[] n = hands.get(man);
        return n != null && n[CATCHES] == 0 && (n[THROWS] >= 3 || n[THROWS] > 0 && n[RUNS] <= 3 * n[THROWS]) || n != null && n[THROWS] > 5;
    }
}
