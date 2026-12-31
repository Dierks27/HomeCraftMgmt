package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Facts.Out;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Makes the tape: the clean list of plays out of the feed's rows, which come merged and in order. Always the whole list from
 * the newest answer. A row that cannot be read becomes a line of text, never an error.
 */
final class TapeMaker {

    /** One row of the feed as it came. Places and downs that were not told are -1. */
    record Row(String id, int type, String typeName, String text, int quarter, String clock, int home, int away, int down,
               int togo, int start, String startTeam, int endDown, int end, String endTeam, String scoring) {
    }

    /** How far into the end zone a touchdown is carried, a touchback comes down. */
    static final double IN = 3;
    static final double DEEP = 5;
    /** Nobody is likely to have thrown it farther than this, yards: the rest of the gain he ran. */
    private static final double FARTHEST = 55;

    private static final int COMMERCIAL = 74;
    private static final int TWO_MINUTES = 75;
    private static final int TIME_OUT = 21;
    private static final int QUARTER = 2;
    private static final int HALF = 65;
    private static final int OVER = 66;
    private static final int REGULATION = 79;
    private static final int SAFETY = 20;
    private static final int RUN_BACK = 57;
    /** The kinds of row whose ball went to the other side: a fumble, one after a sack, one carried in. */
    private static final Set<Integer> LOST = Set.of(29, 80, 39);

    static final String N = "(" + Sentence.NAME + ")";
    static final Pattern PASS = Pattern.compile(N + " pass(?: (incomplete))?(?: (short|deep))?(?: (left|right|middle))?"
            + "(?: intended for " + N + ")?(?: to " + N + ")?");
    static final Pattern SACK = Pattern.compile(N + " (?:is |was )?sacked");
    static final Pattern RUN = Pattern.compile(N + " (scrambles |rushes )?(?:(left|right) (end|tackle|guard)|(up the middle))");
    private static final Pattern PLAIN_RUN = Pattern.compile(N + " (?:scrambles |rushes )?(?:to |pushed ob |ran ob |for )");
    static final Pattern KNEEL = Pattern.compile(N + " (?:kneels|takes a knee)");
    static final Pattern SPIKE = Pattern.compile(N + " spiked the ball");
    private static final Pattern KICK = Pattern.compile(N + " kicks (onside )?(-?\\d+) yards?(?: from (" + Sentence.SPOT + "))?");
    private static final Pattern PUNT = Pattern.compile(N + " punts (-?\\d+) yards?");
    private static final Pattern BLOCKED_PUNT = Pattern.compile("(?:" + N + " )?punt is BLOCKED");
    private static final Pattern GOAL = Pattern.compile(N + " (\\d+) yard (?:fair catch free kick )?field goal is ([A-Za-z ]+)");
    private static final Pattern LATERAL = Pattern.compile("Lateral to " + N);
    static final Pattern PICKED = Pattern.compile("INTERCEPTED by " + N + ".*? at (" + Sentence.SPOT + ")");
    private static final Pattern PICKER = Pattern.compile("INTERCEPTED by " + N);
    /** Where the ball changed hands or came loose, in the order it is told. */
    private static final Pattern HANDS = Pattern.compile("INTERCEPTED by|(?:RECOVERED|recovered) by (?:([A-Z]{2,3})-)?" + N
            + "|(?:and )?recovers\\b|FUMBLES|MUFFS|BLOCKED");
    private static final Pattern PLACE = Pattern.compile("(?<!touched )(?:\\bat|\\bto) (" + Sentence.SPOT + ")");
    private static final Pattern YARDS = Pattern.compile("for (-?\\d+) yards?|for (no gain)");
    /** What stands in place of a sentence for a while, or for good: "Mike Gesicki 11 Yd pass from Joe Burrow (Evan McPherson Kick)". */
    private static final Pattern SHORT = Pattern.compile(
            "^(.+?) (-?\\d+) (?:Yd|Yard|Yrd)s? (?i:(pass from (.+?)|run|rush|field goal|interception return|fumble (?:recovery|return)|punt return"
                    + "|kickoff return|(?:return of )?blocked (?:punt|kick|field goal).*?))(?: \\((.*)\\))?\\.?$");

    private final Team home;
    private final Team away;
    private final List<Row> rows;
    private final Sentence[] read;
    private final Passers passers = new Passers();
    private final int[] homes;
    private final int[] aways;

    private TapeMaker(Team home, Team away, List<Row> all, int homeScore, int awayScore) {
        this.home = home;
        this.away = away;
        rows = all.stream().filter(r -> r.type != COMMERCIAL).toList();
        read = new Sentence[rows.size()];
        homes = steady(rows.stream().mapToInt(Row::home).toArray(), homeScore);
        aways = steady(rows.stream().mapToInt(Row::away).toArray(), awayScore);
    }

    /** @param homeScore what the page says it stands now (it knows what a drop of the last play means) */
    static List<Play> make(Team home, Team away, List<Row> rows, int homeScore, int awayScore) {
        return new TapeMaker(home, away, rows, homeScore, awayScore).all();
    }

    /**
     * Scores that never blink: a drop that comes back is ignored; a drop that stays was a call taken back, and then the
     * plays before it never had the points either.
     */
    static int[] steady(int[] told, int now) {
        int[] s = told.clone();
        for (int i = 1; i < s.length; i++) {
            if (s[i] >= s[i - 1]) {
                continue;
            }
            boolean back = now >= s[i - 1];
            for (int j = i + 1; j < s.length && !back; j++) {
                back = told[j] >= s[i - 1];
            }
            if (back) {
                s[i] = s[i - 1];
            }
        }
        for (int i = s.length - 2; i >= 0; i--) {
            s[i] = Math.min(s[i], s[i + 1]);
        }
        return s;
    }

    private List<Play> all() {
        List<Play> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            try {
                passers.count(sentence(i).action, byId(rows.get(i).startTeam));
            } catch (RuntimeException strange) {
                // it is told below
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            try {
                if (ownTry(r) && scoredLast(out)) {
                    int at = lastScore(out);
                    out.set(at, withTry(out.get(at), r, i));
                    continue;
                }
                Play p = play(r, i);
                out.add(r.text.contains("was injured during the play") ? p.with(p.facts().hurting()) : p);
            } catch (RuntimeException e) {
                out.add(note(r, i)); // one strange play must never break the show
            }
        }
        lie(out);
        return out;
    }

    /** During a timeout the ball lies where it lay, and the team that had it has it. */
    private static void lie(List<Play> out) {
        for (int i = 1; i < out.size(); i++) {
            Play p = out.get(i);
            Play was = out.get(i - 1);
            if (p.kind().acted() || p.kind() == Kind.PENALTY || !Double.isNaN(p.x0()) && p.offense() != Side.NONE) {
                continue;
            }
            double x = Double.isNaN(p.x0()) ? was.x1() : p.x0();
            Side has = p.offense() != Side.NONE ? p.offense() : was.recovered() != Side.NONE ? was.recovered() : was.offense();
            out.set(i, new Play(p.id(), p.quarter(), p.clock(), has, p.kind(), x, Double.NaN, x, 0, p.down(), p.togo(), p.good(), p.td(), p.safety(),
                    p.turnover(), p.recovered(), p.xp(), p.who(), p.text(), p.homeScore(), p.awayScore(), p.facts()));
        }
    }

    private Sentence sentence(int i) {
        if (read[i] == null) {
            read[i] = new Sentence(byHand(rows.get(i).text));
        }
        return read[i];
    }

    // ---- the try after a touchdown, when it comes as a row of its own ----

    private static boolean ownTry(Row r) {
        String t = r.text;
        return !t.contains("TOUCHDOWN") && !"touchdown".equals(r.scoring)
                && (t.contains("extra point is") || t.contains("TWO-POINT CONVERSION ATTEMPT")) && !t.contains("DEFENSIVE");
    }

    private static int lastScore(List<Play> out) {
        for (int i = out.size() - 1; i >= 0; i--) {
            Play p = out.get(i);
            if (p.td() != Side.NONE) {
                return i;
            }
            if (p.kind().acted()) {
                return -1;
            }
        }
        return -1;
    }

    private static boolean scoredLast(List<Play> out) {
        int i = lastScore(out);
        return i >= 0 && out.get(i).xp() == Extra.NONE;
    }

    private Play withTry(Play p, Row r, int i) {
        Sentence s = sentence(i);
        if (s.extra == Extra.NONE) {
            return p;
        }
        return new Play(p.id(), p.quarter(), p.clock(), p.offense(), p.kind(), p.x0(), p.xc(), p.x1(), p.side(), p.down(), p.togo(),
                p.good(), p.td(), p.safety(), p.turnover(), p.recovered(), s.extra, p.who(),
                p.text() + " " + Wording.extra(s, s.extra), homes[i], aways[i], p.facts().trying(Telling.tried(s, p.td(), passers)));
    }

    // ---- one play ----

    private Play play(Row r, int i) {
        switch (r.type) {
            case QUARTER -> {
                return line(r, i, Kind.PERIOD, "End of quarter " + r.quarter + ".");
            }
            case HALF -> {
                return line(r, i, Kind.PERIOD, r.quarter == 2 ? "Halftime." : "End of the half.");
            }
            case REGULATION -> {
                return line(r, i, Kind.PERIOD, "End of quarter " + r.quarter + ". Overtime!");
            }
            case OVER -> {
                return line(r, i, Kind.END, "End of the game.");
            }
            case TWO_MINUTES -> {
                return line(r, i, Kind.TIMEOUT, "Two-minute warning.");
            }
            case TIME_OUT -> {
                return line(r, i, Kind.TIMEOUT, Wording.timeout(r.text, this));
            }
            case RUN_BACK -> {
                Side by = gained(homes, i) == 2 ? Side.HOME : gained(aways, i) == 2 ? Side.AWAY : Side.NONE;
                return by == Side.NONE ? note(r, i) : line(r, i, Kind.NOTE, Wording.runBack(team(by)));
            }
            default -> {
            }
        }
        if (r.text.isBlank()) {
            return note(r, i);
        }
        Sentence s = sentence(i);
        Matcher brief = SHORT.matcher(s.action);
        if (brief.find() && (scorer(i) != Side.NONE || !r.scoring.isEmpty())) {
            return brief(r, i, s, brief);
        }
        return new Reading(r, i, s).play();
    }

    /**
     * Now and then somebody at the feed writes the row himself: "Daniel Jones Pass Complete for 5 Yds to Keenan Allen". The same
     * in the scorers' words.
     */
    static String byHand(String text) {
        String man = "([A-Z][\\w'.-]+(?: [A-Z][\\w'.-]+){1,3}?)";
        String t = text.replaceFirst("^[A-Z][\\w' .-]+? \\d+ Yds? Pnlty (?=[A-Z])", "");
        Matcher m = Pattern.compile("^" + man + " Pass Complete for (-?\\d+) Yds? to " + man
                + "(?:$| (?:\\3 )?Fumble " + man + " (-?\\d+) Yds? Fumble Recovery)").matcher(t);
        if (m.find()) {
            return initial(m.group(1)) + " pass to " + initial(m.group(3)) + " for " + m.group(2) + " yards."
                    + (m.group(4) == null ? "" : " FUMBLES, recovered by " + initial(m.group(4)) + ".");
        }
        m = Pattern.compile("^" + man + "(?: (-?\\d+) Yds? (?:Rush|Run)| (?:Rush|Run) for (-?\\d+) Yds?)$").matcher(t);
        if (m.find()) {
            return initial(m.group(1)) + " rushes for " + (m.group(2) == null ? m.group(3) : m.group(2)) + " yards.";
        }
        m = Pattern.compile("^(?:" + man + "|([A-Z][\\w'-]+)) Incomplete Pass(?:,? Intended [Ff]or " + man + ")?").matcher(
                text.contains("REVERSED") ? Sentence.tidy(text.substring(text.lastIndexOf("REVERSED") + 9)) : t);
        if (m.find()) {
            return (text.contains("REVERSED") ? "REVERSED. " : "") + initial(m.group(1) == null ? m.group(2) : m.group(1)) + " pass incomplete"
                    + (m.group(3) == null ? "." : " to " + initial(m.group(3)) + ".");
        }
        return text;
    }

    private static String initial(String man) {
        return man.charAt(0) + "." + Sentence.shortName(man);
    }

    Side side(String code) {
        return home.is(code) ? Side.HOME : away.is(code) ? Side.AWAY : Side.NONE;
    }

    Team team(Side s) {
        return s == Side.HOME ? home : s == Side.AWAY ? away : null;
    }

    private Side byId(String id) {
        return id == null || id.isEmpty() ? Side.NONE : id.equals(home.id()) ? Side.HOME : id.equals(away.id()) ? Side.AWAY : Side.NONE;
    }

    /** "IND 35", "KC -1", "50": yards from the home goal line, or NaN. */
    double place(String spot) {
        if (spot == null) {
            return Double.NaN;
        }
        if (spot.equals("50")) {
            return 50;
        }
        int gap = spot.indexOf(' ');
        Side s = gap < 0 ? Side.NONE : side(spot.substring(0, gap));
        if (s == Side.NONE) {
            return Double.NaN;
        }
        int n = Integer.parseInt(spot.substring(gap + 1));
        return within(s == Side.HOME ? n : 100 - n);
    }

    static double within(double x) {
        return Math.max(-9, Math.min(109, x));
    }

    /** That many yards past the goal line that side attacks. */
    static double past(Side s, double yards) {
        return s == Side.AWAY ? -yards : 100 + yards;
    }

    private int gained(int[] scores, int i) {
        return scores[i] - (i == 0 ? 0 : scores[i - 1]);
    }

    /** Who scored a touchdown here by the score, or NONE when it does not tell. */
    private Side scorer(int i) {
        return gained(homes, i) >= 6 ? Side.HOME : gained(aways, i) >= 6 ? Side.AWAY : Side.NONE;
    }

    /** What the score says about the try, when no words do. */
    private Extra tried(Side td, int i) {
        int n = td == Side.HOME ? gained(homes, i) : gained(aways, i);
        return n == 7 ? Extra.GOOD : n == 8 ? Extra.TWO : Extra.NONE;
    }

    private Play note(Row r, int i) {
        String t = r.text.isBlank() ? r.typeName : Wording.plain(r.text);
        return line(r, i, Kind.NOTE, t.isBlank() ? "..." : t);
    }

    private Play line(Row r, int i, Kind kind, String text) {
        double x = r.start >= 0 && r.start <= 100 ? r.start : Double.NaN;
        int down = r.down >= 1 && r.down <= 4 && kind != Kind.END ? r.down : 0;
        return new Play(r.id, r.quarter, r.clock, byId(r.startTeam), kind, x, Double.NaN, x, 0, down, down == 0 ? 0 : Math.max(0, r.togo),
                false, Side.NONE, false, false, Side.NONE, Extra.NONE, List.of(), text, homes[i], aways[i]);
    }

    /** Where the next play starts, the best word on where this one ended; NaN after a score, before a half or a kickoff. */
    private double next(int i) {
        if (gained(homes, i) != 0 || gained(aways, i) != 0) {
            return Double.NaN;
        }
        for (int j = i + 1; j < rows.size(); j++) {
            Row n = rows.get(j);
            if (n.type == HALF || n.type == OVER || n.type == REGULATION || n.type == 53) {
                return Double.NaN;
            }
            if (n.type == QUARTER || n.type == TIME_OUT || n.type == TWO_MINUTES) {
                continue;
            }
            return n.down >= 1 && n.start >= 0 && n.start <= 100 ? n.start : Double.NaN;
        }
        return Double.NaN;
    }

    /** One sentence being read. */
    private final class Reading {
        final Row r;
        final int i;
        final Sentence s;
        final String a;
        Side offense;
        Kind kind;
        double x0;
        double xc = Double.NaN;
        double x1 = Double.NaN;
        int side;
        boolean good;
        boolean loose;
        /** Who has it at the end of the sentence. */
        Side holds;
        Side recovered = Side.NONE;
        Side td = Side.NONE;
        boolean safety;
        final List<String> who = new ArrayList<>();

        Reading(Row r, int i, Sentence s) {
            this.r = r;
            this.i = i;
            this.s = s;
            this.a = s.action;
            offense = byId(r.startTeam);
            x0 = r.start >= 0 && r.start <= 100 ? r.start : Double.NaN;
        }

        Play play() {
            if (s.noPlay || a.isBlank() || r.type == 8 && !happened()) {
                return s.flags.isEmpty() && !s.noPlay ? note(r, i) : flagged();
            }
            if (r.type == SAFETY && !happened()) {
                kind = Kind.SACK; // "Demetrius Knight Jr. Safety" is all it says: somebody was brought down in his end zone
            } else if (!kicks() && !scrimmage()) {
                return note(r, i);
            }
            if (Double.isNaN(x0) || offense == Side.NONE) {
                return note(r, i);
            }
            safety = r.type == SAFETY || a.contains("SAFETY") || "safety".equals(r.scoring);
            if (a.contains("TOUCHDOWN") && !a.contains("NULLIFIED") || "touchdown".equals(r.scoring) && !s.reversed) {
                td = scorer(i) != Side.NONE ? scorer(i) : holds;
            }
            end();
            return done();
        }

        boolean happened() {
            return PASS.matcher(a).find() || SACK.matcher(a).find() || RUN.matcher(a).find() || KICK.matcher(a).find()
                    || PUNT.matcher(a).find() || GOAL.matcher(a).find() || BLOCKED_PUNT.matcher(a).find() || a.contains("FUMBLES")
                    || KNEEL.matcher(a).find() || SPIKE.matcher(a).find() || PLAIN_RUN.matcher(a).find();
        }

        /** A play that does not count: only the walk to where they play it again. */
        Play flagged() {
            kind = Kind.PENALTY;
            if (Double.isNaN(x0)) {
                return note(r, i);
            }
            double n = next(i);
            // without a down after it (a flag on an extra point) the feed's own end is only a 0
            x1 = !Double.isNaN(n) ? n : r.end >= 0 && r.end <= 100 && r.endDown > 0 ? r.end : walked();
            safety = "safety".equals(r.scoring);
            return done();
        }

        /** Where the flags alone would put the ball. */
        double walked() {
            double x = x0;
            for (Sentence.Flag f : s.flags) {
                if (!f.declined() && !f.offsetting()) {
                    x += f.yards() * (side(f.team()) == offense ? -offense.way() : offense.way());
                }
            }
            return Math.max(1, Math.min(99, x));
        }

        boolean kicks() {
            Matcher m = KICK.matcher(a);
            if (m.find()) {
                kind = Kind.KICKOFF;
                who.add(m.group(1));
                double from = place(m.group(4));
                if (!Double.isNaN(from)) {
                    x0 = from;
                    offense = from == 50 ? offense : side(m.group(4).substring(0, m.group(4).indexOf(' ')));
                }
                double to = place(first(PLACE, a, m.end()));
                boolean back = a.contains("end zone") && a.contains("Touchback");
                xc = back ? past(offense, DEEP) : !Double.isNaN(to) ? to : within(x0 + offense.way() * Integer.parseInt(m.group(3)));
                kicked(m.end());
                if (back) {
                    x1 = xc;
                }
                return true;
            }
            m = PUNT.matcher(a);
            if (m.find()) {
                kind = Kind.PUNT;
                who.add(m.group(1));
                double to = place(first(PLACE, a, m.end()));
                boolean back = a.contains("Touchback");
                xc = back && Double.isNaN(to) ? past(offense, DEEP) : !Double.isNaN(to) ? to
                        : within(x0 + offense.way() * Integer.parseInt(m.group(2)));
                kicked(m.end());
                if (back && !a.contains("MUFFS")) {
                    x1 = past(offense, DEEP);
                }
                return true;
            }
            m = BLOCKED_PUNT.matcher(a);
            if (m.find()) {
                kind = Kind.PUNT;
                if (m.group(1) != null) {
                    who.add(m.group(1));
                }
                holds = offense.other();
                hands(m.end());
                recovered = holds;
                String by = holder(m.end());
                if (!by.isEmpty()) {
                    who.add(by);
                }
                return true;
            }
            m = GOAL.matcher(a);
            if (m.find()) {
                kind = Kind.FIELD_GOAL;
                who.add(m.group(1));
                good = m.group(3).trim().startsWith("GOOD");
                String low = a.toLowerCase(java.util.Locale.ROOT);
                side = good ? 0 : low.contains("left") ? -1 : low.contains("right") ? 1 : 0;
                holds = offense;
                if (a.contains("BLOCKED")) {
                    holds = Side.NONE;
                    hands(m.end());
                    recovered = holds;
                    String by = holder(m.end());
                    if (!by.isEmpty()) {
                        who.add(by);
                    }
                } else {
                    x1 = past(offense, 9);
                }
                return true;
            }
            return false;
        }

        /** What came after a kick: caught, dropped, run back. */
        void kicked(int from) {
            holds = offense.other();
            String rest = a.substring(from);
            Matcher m = Pattern.compile(N).matcher(rest.replaceAll("(?:Center-|Holder-|(?:downed|touched) by [A-Z]{2,3}-)" + Sentence.NAME, "")
                    .replaceAll("\\([^)]*\\)", ""));
            if (m.find()) {
                who.add(m.group(1));
            }
            hands(from);
            recovered = holds;
            String by = holder(from);
            if (!by.isEmpty() && !by.equals(who.get(who.size() - 1))) {
                who.add(by);
            }
        }

        boolean scrimmage() {
            Matcher m = PASS.matcher(a);
            holds = offense;
            if (m.find()) {
                who.add(m.group(1));
                String to = m.group(6) != null ? m.group(6) : m.group(5);
                if (to != null) {
                    who.add(to);
                }
                side = "left".equals(m.group(4)) ? -1 : "right".equals(m.group(4)) ? 1 : 0;
                boolean deep = "deep".equals(m.group(3));
                if (a.contains("INTERCEPTED")) {
                    kind = Kind.INTERCEPTION;
                    who.subList(1, who.size()).clear();
                    Matcher p = PICKER.matcher(a);
                    if (p.find()) {
                        who.add(p.group(1));
                    }
                    xc = place(first(PICKED, a, 0, 2));
                    if (Double.isNaN(xc)) {
                        xc = thrown(deep);
                    }
                    hands(0);
                    recovered = holds;
                    return true;
                }
                Matcher l = LATERAL.matcher(a);
                while (l.find()) {
                    who.add(l.group(1));
                }
                if (m.group(2) != null || a.contains("incomplete")) {
                    kind = Kind.INCOMPLETE;
                    xc = thrown(deep);
                    x1 = x0;
                    return true;
                }
                kind = Kind.PASS;
                loose(m.end());
                return true;
            }
            m = SPIKE.matcher(a);
            if (m.find()) {
                kind = Kind.SPIKE;
                who.add(m.group(1));
                x1 = x0;
                return true;
            }
            m = KNEEL.matcher(a);
            if (m.find()) {
                kind = Kind.KNEEL;
                who.add(m.group(1));
                loose(m.end());
                return true;
            }
            m = SACK.matcher(a);
            if (m.find()) {
                kind = Kind.SACK;
                who.add(m.group(1));
                loose(m.end());
                return true;
            }
            m = RUN.matcher(a);
            boolean run = m.find();
            int fumble = a.indexOf("FUMBLES");
            if (run && (fumble < 0 || m.start() < fumble)) {
                kind = Kind.RUN;
                who.add(m.group(1));
                side = "left".equals(m.group(3)) ? -1 : "right".equals(m.group(3)) ? 1 : 0;
                Matcher l = LATERAL.matcher(a);
                while (l.find()) {
                    who.add(l.group(1));
                }
                loose(m.end());
                return true;
            }
            m = Pattern.compile(N + " FUMBLES").matcher(a);
            if (m.find()) { // the snap itself went wrong
                kind = Kind.RUN;
                who.add(m.group(1));
                loose(m.start());
                return true;
            }
            m = PLAIN_RUN.matcher(a);
            if (m.find()) {
                kind = Kind.RUN;
                who.add(m.group(1));
                loose(m.end());
                return true;
            }
            return false;
        }

        /** A ball that came loose makes it a fumble. */
        void loose(int from) {
            int f = a.indexOf("FUMBLES", from);
            if (f < 0) {
                return;
            }
            kind = Kind.FUMBLE;
            loose = true;
            Matcher at = Pattern.compile("^FUMBLES (?:\\(Aborted\\) )?at (" + Sentence.SPOT + ")").matcher(a.substring(f));
            xc = at.find() ? place(at.group(1)) : last(a.substring(0, f));
            if (Double.isNaN(xc)) {
                xc = gain(a.substring(0, f), x0);
            }
            while (who.size() > (a.indexOf(" pass ") >= 0 && a.indexOf(" pass ") < f ? 2 : 1)) {
                who.remove(who.size() - 1); // laterals: too many hands to tell
            }
            boolean known = hands(f);
            if (known) {
                recovered = holds;
                String by = holder(f);
                who.add(by.isEmpty() ? who.get(who.size() - 1) : by);
            }
        }

        /** Follows the ball from hand to hand. @return was it said who picked it up? */
        boolean hands(int from) {
            boolean known = false;
            Matcher m = HANDS.matcher(a);
            for (int at = from; m.find(at); at = m.end()) {
                String w = m.group();
                if (w.startsWith("INTERCEPTED")) {
                    holds = offense.other();
                } else if (m.group(2) != null) {
                    Side by = m.group(1) == null ? Side.NONE : side(m.group(1));
                    holds = by != Side.NONE ? by : LOST.contains(r.type) ? offense.other() : holds;
                    known = true;
                } else if (w.endsWith("recovers")) {
                    known = true;
                } else if (w.equals("FUMBLES")) {
                    known = false;
                }
            }
            return known;
        }

        /** The last man said to have picked it up. */
        String holder(int from) {
            String by = "";
            Matcher m = HANDS.matcher(a);
            for (int at = from; m.find(at); at = m.end()) {
                if (m.group(2) != null) {
                    by = m.group(2);
                } else if (m.group().equals("FUMBLES")) {
                    by = "";
                }
            }
            return by;
        }

        // ---- places ----

        String first(Pattern p, String in, int from) {
            return first(p, in, from, 1);
        }

        String first(Pattern p, String in, int from, int group) {
            Matcher m = p.matcher(in);
            return m.find(from) ? m.group(group) : null;
        }

        /** The last place a sentence names. */
        double last(String in) {
            double at = Double.NaN;
            Matcher m = PLACE.matcher(in);
            while (m.find()) {
                double x = place(m.group(1));
                at = Double.isNaN(x) ? at : x;
            }
            return at;
        }

        /** The "for 7 yards" of the offense. */
        double gain(String in, double from) {
            Matcher m = YARDS.matcher(in);
            return m.find() ? within(from + (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * offense.way())) : from;
        }

        void end() {
            if (td != Side.NONE) {
                x1 = past(td, IN);
                boolean flown = kind == Kind.PASS && td == offense;
                if (flown) {
                    xc = caught((x1 - x0) * offense.way());
                }
                return;
            }
            if (safety && kind != Kind.PENALTY) {
                Side down = gained(homes, i) == 2 ? Side.AWAY : gained(aways, i) == 2 ? Side.HOME : holds;
                x1 = past(down.other(), IN);
                if (kind == Kind.PASS) {
                    xc = caught((x1 - x0) * offense.way());
                }
                return;
            }
            if (Double.isNaN(x1) && a.contains("NULLIFIED")) { // into the end zone, but only the way to the flag counts
                x1 = s.flags.stream().map(f -> place(f.from())).filter(x -> !Double.isNaN(x)).findFirst().orElse(next(i));
            }
            if (Double.isNaN(x1)) {
                double said = last(a);
                double n = next(i);
                if (loose && recovered == Side.NONE && !Double.isNaN(n)) {
                    said = n; // out of bounds: it comes back to where he lost it
                }
                boolean walked = s.flags.stream().anyMatch(f -> !f.declined() && !f.offsetting());
                if (a.contains("Touchback") && !Double.isNaN(said)) {
                    x1 = said;
                } else if (!Double.isNaN(said) && (walked || Double.isNaN(n) || Math.abs(n - said) > 4)) {
                    x1 = said; // the flag's yards are walked off after the play; a far-off spot is another play's
                } else if (!Double.isNaN(n) && !walked) {
                    x1 = n;
                } else if (YARDS.matcher(a).find() && !loose && kind != Kind.PUNT && kind != Kind.KICKOFF) {
                    x1 = gain(a, x0);
                } else {
                    x1 = !Double.isNaN(xc) && (kind == Kind.PUNT || kind == Kind.KICKOFF) ? xc : r.end >= 0 && r.end <= 100 ? r.end : x0;
                }
            }
            if (kind == Kind.PASS) {
                xc = caught((x1 - x0) * offense.way());
            }
            if (kind == Kind.FIELD_GOAL || kind == Kind.KNEEL || kind == Kind.SACK || kind == Kind.RUN) {
                xc = Double.NaN;
            }
        }

        /** Nobody tells how far it flew: a guess inside what "short" and "deep" mean, never past the end of the gain. */
        double caught(double gain) {
            boolean deep = Pattern.compile("pass deep").matcher(a).find();
            double air = gain <= 1 ? gain - 1 - 2 * luck() : deep && gain > 16 ? Math.min(FARTHEST, gain - (gain - 16) * 0.5 * luck())
                    : Math.min(15, Math.max(1, gain * (0.45 + 0.5 * luck())));
            return within(x0 + offense.way() * Math.min(gain, air));
        }

        /** Where a pass that nobody caught came to. */
        double thrown(boolean deep) {
            double air = deep ? 18 + 16 * luck() : 4 + 9 * luck();
            double end = offense == Side.AWAY ? x0 : 100 - x0;
            return within(x0 + offense.way() * Math.min(air, end + 7));
        }

        /** Always the same for the same play. */
        double luck() {
            long h = r.id.hashCode() * 0x9E3779B97F4A7C15L;
            return ((h >>> 40) & 1023) / 1023.0;
        }

        Play done() {
            boolean scrimmage = kind != Kind.KICKOFF;
            int down = scrimmage && r.down >= 1 && r.down <= 4 ? r.down : 0;
            boolean lost = switch (kind) {
                case INTERCEPTION, FUMBLE -> holds == offense.other();
                case PUNT -> holds == offense && !a.contains("BLOCKED"); // blocked and picked up again: it is the others' on downs
                case KICKOFF -> holds == offense && !a.contains("onside");
                default -> false;
            };
            Extra x = td == Side.NONE ? Extra.NONE : s.extra != Extra.NONE ? s.extra : tried(td, i);
            boolean downs = down == 4 && !lost && td == Side.NONE && !safety && i + 1 < rows.size()
                    && (kind == Kind.RUN || kind == Kind.PASS || kind == Kind.INCOMPLETE || kind == Kind.SACK || kind == Kind.FUMBLE)
                    && byId(r.endTeam) == offense.other();
            return new Play(r.id, r.quarter, r.clock, offense, kind, x0, xc, x1, side, down, down == 0 ? 0 : Math.max(0, r.togo), good,
                    td, safety, lost, recovered, x, who.stream().map(Sentence::shortName).toList(),
                    Wording.line(s, kind, td, x, downs, TapeMaker.this, r.text), homes[i], aways[i], kind == Kind.PENALTY ? Facts.NONE
                    : new Telling(TapeMaker.this, passers, s, kind, offense, recovered, td, good, who).facts());
        }

    }

    /** The short words that stand in for a sentence on a score. */
    private Play brief(Row r, int i, Sentence s, Matcher m) {
        String what = m.group(3).toLowerCase(java.util.Locale.ROOT);
        String man = Sentence.shortName(m.group(1));
        int yards = Integer.parseInt(m.group(2));
        Side offense = byId(r.startTeam);
        Side td = what.equals("field goal") ? Side.NONE : scorer(i) != Side.NONE ? scorer(i) : byId(r.endTeam);
        if (offense == Side.NONE || r.start < 0) {
            return note(r, i);
        }
        Kind kind;
        double xc = Double.NaN;
        List<String> who = List.of(man);
        Side has = Side.NONE;
        double x1 = td == Side.NONE ? past(offense, 9) : past(td, IN);
        double from = td == Side.NONE ? x0(r) : within(td == Side.HOME ? 100 - yards : yards);
        if (what.startsWith("pass")) {
            kind = Kind.PASS;
            who = List.of(Sentence.shortName(m.group(4)), man);
            xc = yards > 15 ? within(x1 - offense.way() * (IN + 3)) : x1;
        } else if (what.startsWith("interception")) {
            kind = Kind.INTERCEPTION;
            who = List.of("", man);
            xc = from;
            has = td;
        } else if (what.startsWith("fumble")) {
            kind = Kind.FUMBLE;
            xc = from;
            has = td;
        } else if (what.startsWith("punt") || what.contains("blocked punt")) {
            kind = Kind.PUNT;
            xc = from;
            has = td;
        } else if (what.startsWith("kickoff")) {
            kind = Kind.KICKOFF;
            xc = from;
            has = td;
        } else if (what.contains("field goal") || what.contains("blocked")) {
            kind = Kind.FIELD_GOAL;
            has = td;
        } else {
            kind = Kind.RUN;
        }
        Extra x = td == Side.NONE ? Extra.NONE : s.extra != Extra.NONE ? s.extra : Wording.briefTry(m.group(5), tried(td, i));
        int down = kind != Kind.KICKOFF && r.down >= 1 && r.down <= 4 ? r.down : 0;
        return new Play(r.id, r.quarter, r.clock, offense, kind, x0(r), xc, x1, 0, down, down == 0 ? 0 : Math.max(0, r.togo),
                kind == Kind.FIELD_GOAL && td == Side.NONE, td, false,
                td == offense.other() && (kind == Kind.INTERCEPTION || kind == Kind.FUMBLE), has, x,
                who.stream().filter(w -> !w.isEmpty()).toList(), Wording.brief(who, kind, yards, td, x), homes[i], aways[i],
                briefly(m, kind, offense, has, td));
    }

    /** The short words give full names: "Joe Burrow" is J.Burrow in a sentence. */
    private Facts briefly(Matcher m, Kind kind, Side offense, Side has, Side td) {
        List<Named> men = new ArrayList<>();
        if (m.group(4) != null) {
            men.add(new Named(initial(m.group(4)), offense));
        }
        men.add(new Named(initial(m.group(1)), has == Side.NONE ? offense : has));
        boolean keeps = kind == Kind.RUN && passers.has(men.getFirst());
        String said = Wording.brief(List.of(Sentence.shortName(m.group(4) == null ? m.group(1) : m.group(4)), Sentence.shortName(m.group(1))), kind,
                Integer.parseInt(m.group(2)), td, Extra.NONE);
        return new Facts(said, Out.NO, m.group(3).toLowerCase(java.util.Locale.ROOT).contains("blocked"), keeps, false, men, List.of(), null, null, null, false);
    }

    private static double x0(Row r) {
        return Math.min(100, Math.max(0, r.start));
    }
}
