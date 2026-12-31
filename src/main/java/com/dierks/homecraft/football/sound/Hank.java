package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * When Hank "Whistle" Dugan opens his mouth, and what comes out. Seldom: he takes breathers, says nothing twice an evening, and
 * never tells what the picture has not shown. Pure.
 */
public final class Hank {

    /** How talkative he is: so many quiet plays before an ordinary remark, at the beginning of an evening. */
    public enum Talk {
        LESS(7), NORMAL(3), MORE(2);

        final int breather;

        Talk(int breather) {
            this.breather = breather;
        }

        public Talk more() {
            return this == LESS ? NORMAL : MORE;
        }

        public Talk less() {
            return this == MORE ? NORMAL : LESS;
        }
    }

    /**
     * One thing said in a play.
     *
     * @param at      seconds of the show when it begins; with the whistle first when there is one
     * @param whistle the low whistle comes before it
     */
    public record Say(Clip clip, double at, boolean whistle) {
        /** When his mouth opens. */
        public double speaks() {
            return at + (whistle ? WHISTLE : 0);
        }

        public double end() {
            return speaks() + clip.seconds();
        }
    }

    /** From the beginning of the whistle to the first word. */
    static final double WHISTLE = 1.35;
    /** After the end of a play one sees for a moment what it came to. */
    static final double AFTER = 0.7;
    /** So long the house is louder than he is. */
    static final double ROAR = 2.4;
    /** Before he opens a play, and after his last word before a snap. */
    static final double OPENS = 0.4;
    static final double BREATH = 0.6;
    /** The call comes with the ball over the line. */
    static final double CALL = 0.15;
    /** A whistle is for the really big ones, and not again for so many plays. */
    private static final int WHISTLES_APART = 12;
    /** From so far on it is worth a whistle, and a remark. */
    static final double BIG = 40;
    static final double NICE = 25;
    static final double WELL = 12;

    /** The same line not again in one evening, however long it is. */
    private static final int TONIGHT = Integer.MAX_VALUE;

    /** How much something is worth a word. */
    private enum Worth { SMALL, FAIR, STRONG, HUGE }

    private record Idea(Clip.Kind kind, Worth worth, boolean whistle) {
    }

    private final Map<Clip.Kind, List<Clip>> clips = new EnumMap<>(Clip.Kind.class);

    public Hank(List<Clip> all) {
        for (Clip.Kind k : Clip.Kind.values()) {
            clips.put(k, all.stream().filter(c -> c.kind() == k).toList());
        }
    }

    /**
     * A play goes on the screen: what will he say in it? Asked once each time it begins anew after another; nothing for a play
     * that was on tonight already. Whatever comes back is only remembered when it is really said ({@link Evening#spoke}).
     *
     * @param from the second of the show it begins at
     */
    public List<Say> says(Evening e, Talk talk, Tape t, int i, Show show, double from) {
        Play p = t.plays().get(i);
        boolean other = !e.game().isEmpty() && !e.game().equals(t.gameId());
        boolean first = e.shows(t.gameId(), p.id());
        e.game(t.gameId());
        List<Say> out = new ArrayList<>();
        if (!first) {
            return out;
        }
        int quiet = e.quiet();
        int breather = talk.breather + Math.min(5, e.plays() / 60) + e.dice(p.id(), "breather", 2);
        if (e.fresh()) {
            open(out, signOn(e, p), p, show, from);
        } else if (other && e.sinceGreeting() >= 25 && e.dice(p.id(), "greets", 2) == 0) {
            open(out, e.pick(clips.get(Clip.Kind.NEW_GAME), p.id(), TONIGHT), p, show, from);
        } else if (bigDown(t, i) && quiet >= Math.max(3, breather / 2) && show.snapAt() - from > 4.4) {
            add(out, e.pick(clips.get(Clip.Kind.BIG_DOWN), p.id(), TONIGHT), from + 0.6, false);
        }
        boolean opened = !out.isEmpty();
        double line = cue(show, Cue.What.TOUCHDOWN);
        if (p.td() != Side.NONE && !Double.isNaN(line)) {
            String team = t.team(p.td()).code();
            int n = e.touchdown(team);
            if (quiet >= 1 || opened || huge(t, i)) {
                add(out, call(e, p, team, n), line + CALL, false);
            }
        }
        Idea idea = p.facts().hurt() || i > 0 && t.plays().get(i - 1).facts().hurt() ? null : idea(t, i, show); // somebody lies on the grass: nobody jokes
        if (idea != null && !(opened && idea.worth.ordinal() < Worth.STRONG.ordinal())) {
            boolean may = switch (idea.worth) {
                case HUGE -> true;
                case STRONG -> quiet >= (talk == Talk.LESS ? 4 : 2);
                case FAIR -> quiet >= breather && !better(t, i);
                case SMALL -> talk != Talk.LESS && quiet >= breather && !better(t, i) && e.dice(p.id(), "dry", talk == Talk.MORE ? 4 : 3) > 0;
            };
            if (may) {
                boolean whistle = idea.whistle && e.sinceWhistle() >= WHISTLES_APART;
                double over = p.kind().acted() ? over(show) + AFTER : from + 0.6;
                double roar = last(t, i) && p.homeScore() > p.awayScore() ? over(show) + Crowd.WON : p.td() != Side.NONE ? Double.NaN : Crowd.roarAt(t, i, show);
                over = Double.isNaN(roar) ? over : Math.max(over, roar + ROAR);
                add(out, e.pick(kind(idea, p, e), p.id(), TONIGHT), over, whistle);
            }
        }
        return out;
    }

    /** The first one of the list is the one they love: every other evening it is that. */
    private Clip signOn(Evening e, Play p) {
        List<Clip> all = clips.get(Clip.Kind.SIGN_ON);
        return all.isEmpty() || !all.getFirst().equals(e.latest(all)) ? all.stream().findFirst().orElse(null) : e.pick(all, p.id(), 0);
    }

    /** Before the snap he must have done: when that is too short he begins earlier, and the picture with him ({@link #begins}). */
    private static void open(List<Say> out, Clip clip, Play p, Show show, double from) {
        if (clip != null) {
            add(out, clip, p.kind().acted() ? Math.min(from + OPENS, show.snapAt() - clip.seconds() - BREATH) : from + OPENS, false);
        }
    }

    /**
     * The second of the show to begin it at, so that nobody talks over the snap, and he not over himself.
     *
     * @param from where it would begin
     * @param busy so many seconds he goes on with what he said to the play before; 0 when he is quiet
     */
    public static double begins(double from, List<Say> says, Show show, double busy) {
        double at = says.isEmpty() ? from : Math.min(from, says.getFirst().at() - OPENS);
        return busy <= 0 ? at : Math.min(says.isEmpty() ? at : Math.min(at, says.getFirst().at() - busy - BREATH), show.snapAt() - busy - BREATH);
    }

    private static void add(List<Say> out, Clip clip, double at, boolean whistle) {
        if (clip != null && (out.isEmpty() || out.getLast().end() + 0.3 <= at)) { // never two at once
            out.add(new Say(clip, at, whistle));
        }
    }

    /** By the team's name the first time, then every other one: so he hardly ever says the same twice running. */
    private Clip call(Evening e, Play p, String team, int n) {
        String id = "td_" + team.toLowerCase(Locale.ROOT);
        Clip named = clips.get(Clip.Kind.TEAM).stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
        Clip any = n % 2 == 1 && named != null ? null : e.pick(clips.get(Clip.Kind.TD_ANY), p.id(), 100);
        return any != null ? any : named;
    }

    /** A dry one is about what was seen, or now and then about nothing at all. */
    private List<Clip> kind(Idea idea, Play p, Evening e) {
        return clips.get(idea.worth == Worth.SMALL && idea.kind != Clip.Kind.TIMEOUT && idea.kind != Clip.Kind.NICE && e.dice(p.id(), "any", 4) == 0 ? Clip.Kind.DRY_ANY : idea.kind);
    }

    // ---- what is worth a word ----------------------------------------------------------------------------------------

    private static Idea idea(Tape t, int i, Show show) {
        Play p = t.plays().get(i);
        boolean q4 = p.quarter() >= 4;
        int gap = gap(p);
        int home = i == 0 ? 0 : t.plays().get(i - 1).homeScore();
        int away = i == 0 ? 0 : t.plays().get(i - 1).awayScore();
        if (last(t, i)) {
            return new Idea(gap <= 8 ? Clip.Kind.FINAL_CLOSE : gap >= 21 ? Clip.Kind.FINAL_ROUT : Clip.Kind.FINAL, Worth.HUGE, false);
        }
        if (!p.kind().acted()) {
            return pause(p, gap);
        }
        double gain = gain(p, show);
        if (p.td() != Side.NONE && gain >= BIG) {
            return new Idea(Clip.Kind.TD_BIG, Worth.HUGE, true);
        }
        if (p.safety()) {
            return new Idea(Clip.Kind.SAFETY, Worth.HUGE, false);
        }
        if (p.facts().blocked()) {
            return new Idea(Clip.Kind.BLOCKED, Worth.HUGE, false);
        }
        int was = Integer.signum(home - away);
        int is = Integer.signum(p.homeScore() - p.awayScore());
        if (was != 0 && was != is && p.quarter() >= 2) {
            boolean late = q4 && seconds(p) <= 300 || p.quarter() > 4;
            return new Idea(is == 0 ? Clip.Kind.TIE : Clip.Kind.LEAD, late ? Worth.HUGE : q4 ? Worth.STRONG : Worth.FAIR, false);
        }
        if (p.td() != Side.NONE) {
            return null; // he called it
        }
        if (p.turnover() && p.kind() == Kind.INTERCEPTION) {
            return new Idea(Clip.Kind.PICK, Worth.STRONG, false);
        }
        if (p.turnover() && p.text().toLowerCase(Locale.ROOT).contains("fumble")) {
            return new Idea(Clip.Kind.FUMBLE, Worth.STRONG, false);
        }
        if (p.text().contains("Turnover on downs")) {
            return new Idea(Clip.Kind.DOWNS, Worth.STRONG, false);
        }
        if (gain >= (p.kind() == Kind.KICKOFF ? 50 : BIG)) {
            return new Idea(Clip.Kind.LONG, Worth.STRONG, true);
        }
        if (p.kind() == Kind.FIELD_GOAL) {
            return !p.good() ? new Idea(Clip.Kind.MISSED, q4 && gap <= 8 ? Worth.STRONG : Worth.FAIR, false)
                    : 100 - ahead(p, p.x0()) >= 34 ? new Idea(Clip.Kind.LONG_KICK, Worth.FAIR, false) : null; // 34 and 18 more: 52 yards
        }
        if (gain >= NICE && p.kind() != Kind.KICKOFF && p.kind() != Kind.PUNT) {
            return new Idea(Clip.Kind.GAIN, Worth.FAIR, false);
        }
        if (p.kind() == Kind.SACK && (gain <= -9 || p.down() >= 3)) {
            return new Idea(Clip.Kind.SACK, Worth.FAIR, false);
        }
        if (p.kind() == Kind.RUN && p.down() >= 3 && p.togo() <= 2 && gain <= 0) {
            return new Idea(Clip.Kind.STUFF, Worth.FAIR, false);
        }
        if (gain >= WELL && (p.kind() == Kind.RUN || p.kind() == Kind.PASS)) {
            return new Idea(Clip.Kind.NICE, Worth.SMALL, false);
        }
        return switch (p.kind()) {
            case RUN -> gain <= 1 ? new Idea(Clip.Kind.DRY_RUN, Worth.SMALL, false) : null;
            case INCOMPLETE -> new Idea(Clip.Kind.DRY_MISS, Worth.SMALL, false);
            case PUNT -> new Idea(Clip.Kind.DRY_PUNT, Worth.SMALL, false);
            default -> null;
        };
    }

    private static Idea pause(Play p, int gap) {
        String s = p.text();
        if (p.kind() == Kind.PERIOD) {
            return new Idea(s.contains("Overtime") ? Clip.Kind.OVERTIME : s.startsWith("Half") ? Clip.Kind.HALF : p.quarter() == 1 ? Clip.Kind.QUARTER_1
                    : Clip.Kind.QUARTER_3, s.contains("Overtime") ? Worth.HUGE : Worth.FAIR, false);
        }
        return s.startsWith("Two-minute") ? p.quarter() >= 4 && gap <= 8 ? new Idea(Clip.Kind.TWO_MINUTES, Worth.STRONG, false) : null
                : p.quarter() % 2 == 0 && p.quarter() < 5 && seconds(p) < 60 ? null : new Idea(Clip.Kind.TIMEOUT, Worth.SMALL, false);
    }

    /** A touchdown nobody would forgive him for missing. */
    private static boolean huge(Tape t, int i) {
        Play p = t.plays().get(i);
        return p.quarter() >= 4 && gap(p) <= 8 || p.turnover() || p.kind() == Kind.PUNT || p.kind() == Kind.KICKOFF || Math.abs(p.x1() - p.x0()) >= BIG;
    }

    /** Something better comes right after it: he saves his breath. (Only of a game that is over does anybody know.) */
    private static boolean better(Tape t, int i) {
        if (t.state() != Tape.State.OVER) {
            return false;
        }
        for (int j = i + 1; j < t.plays().size(); j++) {
            Play n = t.plays().get(j);
            if (n.kind().acted()) {
                return n.td() != Side.NONE || n.turnover() || n.safety() || last(t, j);
            }
        }
        return false;
    }

    /** One that everybody holds his breath for: late, close, and the fourth down is played, or the kick decides. */
    static boolean bigDown(Tape t, int i) {
        Play p = t.plays().get(i);
        if (p.quarter() < 4 || !p.kind().acted() || p.kind() == Kind.PUNT || p.kind() == Kind.KICKOFF || p.kind() == Kind.KNEEL || p.kind() == Kind.SPIKE) {
            return false;
        }
        int ahead = i == 0 ? 0 : (t.plays().get(i - 1).homeScore() - t.plays().get(i - 1).awayScore()) * p.offense().way();
        boolean clock = p.quarter() > 4 || seconds(p) <= 300;
        return clock && ahead <= 0 && ahead >= -8 && (p.kind() == Kind.FIELD_GOAL ? ahead >= -3 : p.down() == 4);
    }

    /** The last one there is to see of a game that is over. */
    static boolean last(Tape t, int i) {
        if (t.state() != Tape.State.OVER) {
            return false;
        }
        for (int j = i + 1; j < t.plays().size(); j++) {
            Kind k = t.plays().get(j).kind();
            if (k.acted() || k == Kind.TIMEOUT || k == Kind.PERIOD) {
                return false;
            }
        }
        return true;
    }

    /** Yards won by whoever ran with it at the end, as far as one saw him run: from the snap, the catch of a kick or the pick. */
    static double gain(Play p, Show show) {
        return switch (p.kind()) {
            case RUN, PASS, SACK -> (p.x1() - p.x0()) * p.offense().way();
            case KICKOFF, PUNT, INTERCEPTION -> Double.isNaN(p.xc()) || p.recovered() == p.offense() ? 0 : (p.x1() - p.xc()) * -p.offense().way();
            case FUMBLE -> p.turnover() ? (p.x1() - (Double.isNaN(p.xc()) ? p.x0() : p.xc())) * -p.offense().way() : (p.x1() - p.x0()) * p.offense().way();
            default -> 0;
        };
    }

    private static double ahead(Play p, double x) {
        return p.offense() == Side.AWAY ? 100 - x : x;
    }

    static int gap(Play p) {
        return Math.abs(p.homeScore() - p.awayScore());
    }

    /** Left on the clock. */
    static int seconds(Play p) {
        String[] c = p.clock().split(":");
        try {
            return c.length < 2 ? 900 : (c[0].isEmpty() ? 0 : Integer.parseInt(c[0]) * 60) + (int) Double.parseDouble(c[1]);
        } catch (NumberFormatException e) {
            return 900;
        }
    }

    static double cue(Show show, Cue.What what) {
        for (Cue c : show.cues()) {
            if (c.what() == what) {
                return c.t();
            }
        }
        return Double.NaN;
    }

    /** When all of it has been seen, the extra point too. */
    static double over(Show show) {
        double at = show.overAt();
        for (Cue c : show.cues()) {
            if (show.extraAt() >= 0 && c.t() > show.extraAt() && (c.what() == Cue.What.GOOD || c.what() == Cue.What.NO_GOOD || c.what() == Cue.What.WHISTLE)) {
                at = Math.max(at, c.t());
            }
        }
        return at;
    }
}
