package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Facts.Out;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the sentence of a play that has been read tells besides: who stopped him, how it went over the sideline ({@link Facts}). */
final class Telling {

    private static final String N = TapeMaker.N;
    /** How the ball left the field: the man with it, shoved or not, or the ball alone. */
    private static final Pattern OVER_THE_LINE = Pattern.compile("(?:(pushed|shoved|knocked|forced)|(ran|runs|steps|stepped)|(sacked)) (?:ob|out of bounds)\\b"
            + "|\\bout of bounds");
    /** Whoever made the tackle: "(J.Smith; B.Jones)", "(sack split by J.Smith and B.Jones)". */
    private static final Pattern BY = Pattern.compile("\\((?!Shotgun|No Huddle|Aborted)[^)]*\\)");
    private static final Pattern MAN = Pattern.compile(N);
    private static final Pattern STOPPED_KICK = Pattern.compile("BLOCKED (?:by " + N + "|\\(" + N + ")");
    private static final Pattern TRY_RUN = Pattern.compile("^" + N + " (?!pass)");

    private final TapeMaker tape;
    private final Passers passers;
    private final Sentence s;
    private final String a;
    private final Kind kind;
    private final Side offense;
    private final Side recovered;
    private final Side td;
    private final boolean good;
    /** As they were written. */
    private final List<String> who;

    Telling(TapeMaker tape, Passers passers, Sentence s, Kind kind, Side offense, Side recovered, Side td, boolean good, List<String> who) {
        this.tape = tape;
        this.passers = passers;
        this.s = s;
        this.a = s.action;
        this.kind = kind;
        this.offense = offense;
        this.recovered = recovered;
        this.td = td;
        this.good = good;
        this.who = who;
    }

    Facts facts() {
        List<Named> men = new ArrayList<>();
        for (int k = 0; k < who.size(); k++) {
            men.add(new Named(who.get(k), whose(k)));
        }
        boolean scrambles = a.contains(" scrambles ");
        boolean threw = a.contains(" pass ") || a.contains("sacked");
        boolean ran = kind == Kind.RUN || kind == Kind.FUMBLE && !threw;
        boolean keeps = kind == Kind.KNEEL || scrambles && ran || ran && !men.isEmpty() && passers.has(men.getFirst());
        boolean blocked = (kind == Kind.PUNT || kind == Kind.FIELD_GOAL) && a.contains("BLOCKED");
        Out out = out();
        return new Facts(Wording.told(a, kind, tape), out, blocked, keeps, scrambles, men, stoppers(out, blocked),
                one(SNAPPER, a, offense), one(HOLDER, a, offense), td == Side.NONE ? null : tried(s, td, passers), false);
    }

    /** Whose man that is: as it is written before his name, or as it follows from the play. */
    Side whose(int k) {
        if (k == 0) {
            return offense;
        }
        Matcher m = Pattern.compile("\\b([A-Z]{2,3})-" + Pattern.quote(who.get(k)) + "(?![A-Za-z'-])").matcher(a);
        Side told = m.find() ? tape.side(m.group(1)) : Side.NONE;
        if (told != Side.NONE) {
            return told;
        }
        return switch (kind) {
            case PUNT, KICKOFF, FIELD_GOAL -> k == who.size() - 1 && k > 1 && recovered != Side.NONE ? recovered : offense.other();
            case INTERCEPTION -> offense.other();
            case FUMBLE -> k == who.size() - 1 && recovered != Side.NONE ? recovered : offense;
            default -> offense;
        };
    }

    Out out() {
        if (td != Side.NONE || kind == Kind.INCOMPLETE || kind == Kind.FIELD_GOAL && good) {
            return Out.NO;
        }
        Out o = Out.NO;
        int at = 0;
        Matcher m = OVER_THE_LINE.matcher(a);
        while (m.find()) {
            o = m.group(1) != null ? Out.PUSHED : m.group(2) != null ? Out.RAN : m.group(3) != null ? sackedOut(m.end()) : Out.BALL;
            at = m.end();
        }
        // whatever is told after it went on in the field
        return o != Out.NO && Pattern.compile("FUMBLES|MUFFS|RECOVERED|recovered|(?<!\\bob) (?:to|at) " + Sentence.SPOT + " for").matcher(a).find(at)
                ? Out.NO : o;
    }

    private Out sackedOut(int from) {
        return BY.matcher(a).find(from) ? Out.PUSHED : Out.RAN;
    }

    List<Named> stoppers(Out out, boolean blocked) {
        List<Named> by = new ArrayList<>();
        if (blocked) {
            Matcher m = STOPPED_KICK.matcher(a);
            if (m.find()) {
                by.add(new Named(m.group(1) != null ? m.group(1) : m.group(2), offense.other()));
            }
            return by;
        }
        int loose = a.indexOf("FUMBLES");
        if (td != Side.NONE && loose < 0 || out == Out.RAN && loose < 0 || kind == Kind.KNEEL || kind == Kind.SPIKE || kind == Kind.FIELD_GOAL) {
            return by;
        }
        String until = loose < 0 ? a : a.substring(0, loose);
        int from = switch (kind) {
            case INCOMPLETE -> Math.max(0, until.indexOf("incomplete"));
            case INTERCEPTION -> after(TapeMaker.PICKED, until);
            default -> 0;
        };
        if (loose >= 0) { // who knocked it out of his hands did the most
            Matcher m = Pattern.compile("^FUMBLES (?:\\(Aborted\\) )?(?:at " + Sentence.SPOT + " )?\\(" + N).matcher(a.substring(loose));
            if (m.find()) {
                by.add(new Named(m.group(1), hitters()));
            }
        }
        String last = "";
        Matcher g = BY.matcher(until);
        for (int at = from; g.find(at); at = g.end()) {
            if (MAN.matcher(g.group()).find()) {
                last = g.group();
                if (kind == Kind.INCOMPLETE) {
                    break;
                }
            }
        }
        Matcher m = MAN.matcher(last);
        while (m.find()) {
            Named man = new Named(m.group(1), hitters());
            if (!by.contains(man)) {
                by.add(man);
            }
        }
        return by;
    }

    private int after(Pattern p, String in) {
        Matcher m = p.matcher(in);
        return m.find() ? m.end() : 0;
    }

    /** Who tackles whoever has it after a kick or a pick, or before a fumble from the line. */
    private Side hitters() {
        return kind == Kind.PUNT || kind == Kind.KICKOFF || kind == Kind.INTERCEPTION ? offense : offense.other();
    }

    // ---- the try after a touchdown ----

    /** Who made the try, or null when nobody says. */
    static Facts.Try tried(Sentence s, Side by, Passers passers) {
        if (s.wholeTry.isEmpty()) {
            return null;
        }
        if (s.twoTry.isEmpty()) {
            return new Facts.Try(named(KICKED_TRY, s.wholeTry, by), false, false, s.wholeTry.toLowerCase(java.util.Locale.ROOT).contains("is blocked"),
                    one(SNAPPER, s.wholeTry, by), one(HOLDER, s.wholeTry, by));
        }
        Matcher m = TapeMaker.PASS.matcher(s.twoTry);
        if (m.find()) {
            List<Named> men = new ArrayList<>(List.of(new Named(m.group(1), by)));
            if (m.group(6) != null) {
                men.add(new Named(m.group(6), by));
            }
            return new Facts.Try(men, true, false, false, null, null);
        }
        List<Named> men = named(TRY_RUN, s.twoTry.replaceFirst("^(?:\\([^)]*\\) ?)+", ""), by);
        return new Facts.Try(men, false, !men.isEmpty() && passers.has(men.getFirst()), false, null, null);
    }

    private static final Pattern KICKED_TRY = Pattern.compile("^" + N);
    private static final Pattern SNAPPER = Pattern.compile("Center-" + N);
    private static final Pattern HOLDER = Pattern.compile("Holder-" + N);

    private static List<Named> named(Pattern p, String in, Side by) {
        Named man = one(p, in, by);
        return man == null ? List.of() : List.of(man);
    }

    /** SNAPPER and HOLDER come right after a hyphen, where a name otherwise never begins. */
    private static Named one(Pattern p, String in, Side by) {
        Matcher m = p.matcher(in);
        return m.find() ? new Named(m.group(1), by) : null;
    }
}
