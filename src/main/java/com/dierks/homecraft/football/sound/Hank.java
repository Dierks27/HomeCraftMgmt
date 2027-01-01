package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * When Hank "Whistle" Dugan opens his mouth, and what comes out. Only on big plays, when they come into the red zone, on
 * touchdowns and turnovers, and now and then a thought of his own when nothing happens. He takes breathers, never repeats
 * himself so that one would notice, and never tells what the picture has not shown. Pure.
 */
public final class Hank {

    /**
     * How talkative he is: so many quiet plays before a word on a big play, so many before a thought at the beginning of an
     * evening, and from how many yards on a play is big.
     */
    public enum Talk {
        LESS(5, 15, 25), NORMAL(2, 6, 15), MORE(1, 4, 15);

        final int breather;
        final int stretch;
        final double big;

        Talk(int breather, int stretch, double big) {
            this.breather = breather;
            this.stretch = stretch;
            this.big = big;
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
    /** And so long after it there may be a word about the long way: the roar has come down, and they walk up for the try. */
    static final double WAY = 4.45;
    /** A whistle is for the really big ones, and not again for so many plays. */
    private static final int WHISTLES_APART = 12;
    /** From so far on it is worth a whistle; a kickoff brought back is only then worth a word at all. */
    static final double HUGE = 40;
    /** Inside so many yards of the goal line they are in the red zone. */
    static final double RED = 20;

    /** Nothing but the short calls is said twice in an evening, however long that is. */
    private static final int TONIGHT = Integer.MAX_VALUE;
    private static final int CALLS_APART = 100;

    /** How much something is worth a word: a thought when it is quiet, a big play, and what he may not miss. */
    private enum Worth { THOUGHT, BIG, ALWAYS }

    private record Idea(Clip.Kind kind, Worth worth, boolean whistle, boolean far) {
    }

    private static final Idea THOUGHT = new Idea(Clip.Kind.DRY_ANY, Worth.THOUGHT, false, false);
    /** Seconds they have waited at least before one comes to him. */
    private static final double MUSES = 10;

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
        boolean first = e.shows(t.gameId(), p.id());
        List<Say> out = new ArrayList<>();
        if (!first) {
            return out;
        }
        int quiet = e.quiet();
        if (e.fresh()) {
            open(out, signOn(e, p), p, show, from);
        }
        boolean opened = !out.isEmpty();
        double line = cue(show, Cue.What.TOUCHDOWN);
        if (p.td() != Side.NONE && !Double.isNaN(line)) {
            String team = t.team(p.td()).code();
            add(out, call(e, p, team, e.touchdown(team)), line + CALL, false);
        }
        Idea idea = hurt(t, i, 1) ? null : idea(t, i, talk);
        if (idea != null && !(opened && idea.worth != Worth.ALWAYS)) {
            boolean may = switch (idea.worth) {
                case ALWAYS -> true;
                case BIG -> quiet >= talk.breather;
                case THOUGHT -> quiet >= stretch(e, talk) + e.dice(p.id(), "thought", 5) && !better(t, i, talk);
            };
            if (may) {
                boolean whistle = idea.whistle && e.sinceWhistle() >= WHISTLES_APART;
                double over = p.kind().acted() ? over(show) + AFTER : from + 0.6;
                double roar = last(t, i) && p.homeScore() > p.awayScore() ? over(show) + Crowd.WON : p.td() != Side.NONE ? Double.NaN : Crowd.roarAt(t, i, show);
                over = Double.isNaN(roar) ? over : Math.max(over, roar + ROAR);
                Clip word = word(e, idea, p);
                if (idea.kind == Clip.Kind.TD_BIG && word != null && !Double.isNaN(line)) {
                    over = Math.min(line + WAY, tries(show) - word.seconds()) - (whistle ? WHISTLE : 0);
                }
                add(out, word, over, whistle);
            }
        }
        return out;
    }

    /**
     * They wait for the next play: now and then a good moment for a thought, when he has said nothing for as long as before any.
     *
     * @param i    the play shown last
     * @param from the second they wait since
     */
    List<Say> muses(Evening e, Talk talk, Tape t, int i, double from) {
        List<Say> out = new ArrayList<>();
        Play p = t.plays().get(i);
        Idea idea = p.kind() == Kind.PERIOD && p.quarter() == 2 && !hurt(t, i, 4) ? THOUGHT : idea(t, i, talk);
        if (!e.fresh() && idea == THOUGHT && e.silent() > stretch(e, talk) + e.dice(p.id(), "wait", 5)) {
            add(out, word(e, idea, p), from + MUSES + e.dice(p.id(), "when", 6), false);
        }
        return out;
    }

    /** Goodbye, when the last play was over before anybody knew that it was the last. */
    List<Say> farewell(Evening e, Tape t, double busy) {
        List<Say> out = new ArrayList<>();
        int i = t.plays().size() - 1;
        if (i >= 0 && !hurt(t, i, 1)) {
            Play p = t.plays().get(i);
            add(out, word(e, goodbye(Math.abs(t.homeScore() - t.awayScore())), p), Math.max(busy + BREATH, t.homeScore() > t.awayScore() ? Crowd.WON + ROAR : 1), false);
        }
        return out;
    }

    private static Idea goodbye(int gap) {
        return always(gap <= 8 ? Clip.Kind.FINAL_CLOSE : gap >= 21 ? Clip.Kind.FINAL_ROUT : Clip.Kind.FINAL);
    }

    private static int stretch(Evening e, Talk talk) {
        return talk.stretch + Math.min(3, e.plays() / 100);
    }

    /** So close to the goal there are few lines: when they are used up, a long way there is a big play all the same. */
    private Clip word(Evening e, Idea idea, Play p) {
        Clip c = e.pick(clips.get(idea.kind), p.id(), TONIGHT);
        return c == null && idea.far ? e.pick(clips.get(Clip.Kind.GAIN), p.id(), TONIGHT) : c;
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
        Clip any = n % 2 == 1 && named != null ? null : e.pick(clips.get(Clip.Kind.TD_ANY), p.id(), CALLS_APART);
        return any != null ? any : named;
    }

    // ---- what is worth a word ----------------------------------------------------------------------------------------

    /** What there is to say about it, or the chance for a thought; null when nothing fits. */
    private static Idea idea(Tape t, int i, Talk talk) {
        Play p = t.plays().get(i);
        if (last(t, i)) {
            return goodbye(gap(p));
        }
        Idea big = p.kind().acted() ? big(t, i, talk) : null;
        if (big != null) {
            return big;
        }
        boolean tense = p.quarter() > 4 || p.quarter() == 4 && seconds(p) <= 120 && gap(p) <= 8;
        return p.td() != Side.NONE || tense || p.kind() == Kind.PERIOD || Crowd.big(t, i) || flagged(t, p) || hurt(t, i, 4) ? null : THOUGHT;
    }

    /** Somebody lies on the grass, or did so a moment ago: nobody jokes. */
    private static boolean hurt(Tape t, int i, int back) {
        for (int j = i; j >= Math.max(0, i - back); j--) {
            if (t.plays().get(j).facts().hurt()) {
                return true;
            }
        }
        return false;
    }

    private static Idea always(Clip.Kind kind) {
        return new Idea(kind, Worth.ALWAYS, false, false);
    }

    /** Turnovers and such, a long way, and into the red zone. */
    private static Idea big(Tape t, int i, Talk talk) {
        Play p = t.plays().get(i);
        double gain = gain(p);
        if (p.td() != Side.NONE) {
            double beyond = Math.max(0, Math.max(-p.x1(), p.x1() - 100)); // the scorers count to the goal line
            return gain - beyond >= HUGE ? new Idea(Clip.Kind.TD_BIG, Worth.ALWAYS, true, false) : null; // he called it
        }
        if (p.safety()) {
            return always(Clip.Kind.SAFETY);
        }
        if (p.facts().blocked()) {
            return always(Clip.Kind.BLOCKED);
        }
        if (p.turnover() && p.kind() == Kind.INTERCEPTION) {
            return always(Clip.Kind.PICK);
        }
        String text = p.text().toLowerCase(Locale.ROOT);
        if (p.turnover() && (text.contains("fumble") || text.contains("muff"))) {
            return always(Clip.Kind.FUMBLE);
        }
        if (downs(p)) {
            return always(Clip.Kind.DOWNS);
        }
        if (p.kind() == Kind.FUMBLE) {
            return null; // lost for a moment, and got it back
        }
        if (flagged(t, p)) {
            return null; // it may not have been worth a yard in the end
        }
        if (gain >= HUGE) {
            return new Idea(Clip.Kind.LONG, Worth.BIG, true, false);
        }
        boolean far = gain >= talk.big && p.kind() != Kind.KICKOFF; // every kickoff is brought back some twenty yards
        return redZone(t, i) ? new Idea(Clip.Kind.RED_ZONE, Worth.BIG, false, far) : far ? new Idea(Clip.Kind.GAIN, Worth.BIG, false, false) : null;
    }

    /** They had to do it on fourth down, and did not. */
    public static boolean downs(Play p) {
        return p.text().toLowerCase(Locale.ROOT).contains("turnover on downs");
    }

    /** A flag on those who ran with it that counts: nobody cheers for yards they may have to give back. */
    public static boolean flagged(Tape t, Play p) {
        Team ran = p.offense() == Side.NONE ? null : t.team(p.kind() == Kind.KICKOFF || p.kind() == Kind.PUNT ? p.offense().other() : p.offense());
        if (ran == null || !p.text().contains("Penalty on ")) {
            return false;
        }
        Matcher m = Pattern.compile("Penalty on the " + Pattern.quote(ran.name()) + "\\b[^:]*:([^:]*)").matcher(p.text());
        while (m.find()) {
            String how = m.group(1).split("\\.")[0];
            if (!how.contains("declined") && !how.contains("offsetting")) {
                return true;
            }
        }
        return p.text().contains("does not count");
    }

    /** With this play they come inside the other side's twenty, for the first time since they have the ball. */
    static boolean redZone(Tape t, int i) {
        Play p = t.plays().get(i);
        if (p.kind() != Kind.RUN && p.kind() != Kind.PASS || p.turnover() || left(p, p.x0()) < RED || left(p, p.x1()) >= RED) {
            return false;
        }
        for (int j = i - 1; j >= 0; j--) {
            Play b = t.plays().get(j);
            if (b.offense() == p.offense().other() || b.kind() == Kind.KICKOFF || b.kind() == Kind.PUNT || b.kind() == Kind.FIELD_GOAL || b.kind() == Kind.PERIOD && b.quarter() % 2 == 0) {
                return true;
            }
            if (b.kind().acted() && left(b, b.x0()) < RED) {
                return false;
            }
        }
        return true;
    }

    /** Yards from there to the goal line they want to cross. */
    private static double left(Play p, double x) {
        return p.offense() == Side.AWAY ? x : 100 - x;
    }

    /** Something better comes right after it: he keeps the thought to himself. (Only of a game that is over does anybody know.) */
    private static boolean better(Tape t, int i, Talk talk) {
        if (t.state() != Tape.State.OVER) {
            return false;
        }
        for (int j = i + 1; j < t.plays().size(); j++) {
            Play n = t.plays().get(j);
            if (n.kind().acted()) {
                return n.td() != Side.NONE || last(t, j) || big(t, j, talk) != null;
            }
        }
        return false;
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
    public static double gain(Play p) {
        return switch (p.kind()) {
            case RUN, PASS, SACK -> (p.x1() - p.x0()) * p.offense().way();
            case KICKOFF, PUNT, INTERCEPTION -> Double.isNaN(p.xc()) || p.recovered() == p.offense() ? 0 : (p.x1() - p.xc()) * -p.offense().way();
            case FUMBLE -> p.turnover() ? (p.x1() - (Double.isNaN(p.xc()) ? p.x0() : p.xc())) * -p.offense().way() : (p.x1() - p.x0()) * p.offense().way();
            default -> 0;
        };
    }

    public static int gap(Play p) {
        return Math.abs(p.homeScore() - p.awayScore());
    }

    /** Left on the clock. */
    public static int seconds(Play p) {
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

    /** When the ball is snapped for the try; never, when there is none to see. */
    private static double tries(Show show) {
        return show.extraAt() < 0 ? Double.POSITIVE_INFINITY : show.cues().stream().filter(c -> c.what() == Cue.What.SNAP && c.t() > show.extraAt())
                .mapToDouble(Cue::t).findFirst().orElse(Double.POSITIVE_INFINITY);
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
