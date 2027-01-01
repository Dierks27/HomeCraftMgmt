package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Tape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Something to read in a long break: how far they came on this drive, and who has thrown, run and caught the most. Counted from
 * the plays that were shown, never from the feed's own tables, which are ahead of the picture.
 */
final class SoFar {

    /** What one man has done. */
    private static final class Man {
        int tries;
        int caught;
        int yards;
        int touchdowns;
        int picked;

        String touchdowns() {
            return touchdowns == 0 ? "" : ", " + many(touchdowns, "touchdown");
        }
    }

    private static final Pattern FLAG = Pattern.compile("Penalty on the (.+?) \\([^)]*\\): [^.,]+, (\\d+) yards?");

    private SoFar() {
    }

    /**
     * @param shown the place on the tape of the last play that was shown
     * @param on    the game goes on: the drive is told too
     */
    static List<String> lines(Tape t, int shown, boolean on) {
        List<String> out = new ArrayList<>();
        String drive = on ? drive(t, shown) : "";
        if (!drive.isEmpty()) {
            out.add(drive);
        }
        for (Side side : new Side[]{Side.AWAY, Side.HOME}) {
            Map<String, Man> threw = new HashMap<>();
            Map<String, Man> ran = new HashMap<>();
            Map<String, Man> caught = new HashMap<>();
            for (int i = 0; i <= shown && i < t.plays().size(); i++) {
                Play p = t.plays().get(i);
                if (p.offense() == side && !p.who().isEmpty()) {
                    count(p, i + 1 < t.plays().size() ? t.plays().get(i + 1) : null, name(t, side), threw, ran, caught);
                }
            }
            String team = " (" + name(t, side) + ")";
            String one = best(threw);
            if (one != null && threw.get(one).tries >= 3) {
                Man m = threw.get(one);
                out.add(one + team + ": " + m.caught + " of " + m.tries + " passes for " + many(m.yards, "yard") + m.touchdowns()
                        + (m.picked == 0 ? "" : ", " + many(m.picked, "interception")));
            }
            one = best(ran);
            if (one != null && ran.get(one).tries >= 2 && ran.get(one).yards > 0) {
                Man m = ran.get(one);
                out.add(one + team + ": " + many(m.tries, "run") + " for " + many(m.yards, "yard") + m.touchdowns());
            }
            one = best(caught);
            if (one != null && caught.get(one).tries >= 2 && caught.get(one).yards > 0) {
                Man m = caught.get(one);
                out.add(one + team + ": " + m.tries + " catches for " + many(m.yards, "yard") + m.touchdowns());
            }
        }
        return out;
    }

    private static void count(Play p, Play next, String team, Map<String, Man> threw, Map<String, Man> ran, Map<String, Man> caught) {
        boolean lost = p.kind() == Kind.FUMBLE;
        boolean pass = p.kind() == Kind.PASS || lost && p.text().contains(" pass ") && p.who().size() > 1;
        if (lost && p.text().contains("sacked")) {
            return;
        }
        // not into the end zone, and with the ball lost only as far as he had it
        double to = Math.max(0, Math.min(100, lost && !Double.isNaN(p.xc()) ? p.xc() : p.x1()));
        int yards = (int) Math.round((to - p.x0()) * p.offense().way());
        Matcher flag = FLAG.matcher(p.text());
        if (!lost && p.td() == Side.NONE && next != null && next.offense() == p.offense() && flag.find() && flag.group(1).equals(team)) { // it counts only as far as where his own side broke the rules
            yards = Math.min(yards, (int) Math.round((next.x0() - p.x0()) * p.offense().way()) + Integer.parseInt(flag.group(2)));
        }
        boolean in = p.td() == p.offense() && !lost;
        if (pass || p.kind() == Kind.INCOMPLETE || p.kind() == Kind.INTERCEPTION || p.kind() == Kind.SPIKE) {
            Man m = threw.computeIfAbsent(p.who().getFirst(), n -> new Man());
            m.tries++;
            m.picked += p.kind() == Kind.INTERCEPTION ? 1 : 0;
            if (pass) {
                add(m, yards, in);
                m.caught++;
                if (p.who().size() > 1) {
                    Man c = caught.computeIfAbsent(p.who().get(1), n -> new Man());
                    c.tries++;
                    add(c, yards, in);
                }
            }
        } else if (p.kind() == Kind.RUN || p.kind() == Kind.KNEEL || lost) {
            Man m = ran.computeIfAbsent(p.who().getFirst(), n -> new Man());
            m.tries++;
            add(m, yards, in);
        }
    }

    private static void add(Man m, int yards, boolean touchdown) {
        m.yards += yards;
        m.touchdowns += touchdown ? 1 : 0;
    }

    private static String best(Map<String, Man> of) {
        return of.entrySet().stream().max((a, b) -> a.getValue().yards != b.getValue().yards ? a.getValue().yards - b.getValue().yards
                : a.getValue().tries != b.getValue().tries ? a.getValue().tries - b.getValue().tries : b.getKey().compareTo(a.getKey()))
                .map(Map.Entry::getKey).orElse(null);
    }

    /** The drive that is on, or the one that is just over. */
    private static String drive(Tape t, int shown) {
        Side who = Side.NONE;
        boolean over = false;
        int n = 0;
        double from = 0;
        double to = Double.NaN;
        for (int i = Math.min(shown, t.plays().size() - 1); i >= 0; i--) {
            Play p = t.plays().get(i);
            if (p.kind() == Kind.PERIOD && p.quarter() % 2 == 0) {
                break;
            }
            if (!p.kind().acted()) {
                from = p.kind() == Kind.PENALTY && p.offense() == who ? p.x0() : from;
                continue;
            }
            boolean line = p.kind() != Kind.PUNT && p.kind() != Kind.KICKOFF && p.kind() != Kind.FIELD_GOAL;
            if (who == Side.NONE) {
                if (p.kind() == Kind.KICKOFF) {
                    return ""; // nothing yet
                }
                who = p.offense();
                over = !line || p.turnover() || p.td() != Side.NONE || p.kind() == Kind.INTERCEPTION;
                to = line && !p.turnover() && p.kind() != Kind.FUMBLE && p.kind() != Kind.INTERCEPTION ? p.x1() : p.x0();
            }
            if (p.offense() != who || p.kind() == Kind.KICKOFF) {
                break;
            }
            n += line ? 1 : 0;
            from = p.x0();
        }
        int yards = (int) Math.round((Math.max(0, Math.min(100, to)) - from) * who.way());
        return n < 3 || yards < 10 ? "" : name(t, who) + ": " + n + " plays and " + yards + " yards on " + (over ? "that" : "this") + " drive";
    }

    private static String name(Tape t, Side side) {
        return (side == Side.HOME ? t.home() : t.away()).name();
    }

    private static String many(int n, String what) {
        return n + " " + what + (n == 1 ? "" : "s");
    }
}
