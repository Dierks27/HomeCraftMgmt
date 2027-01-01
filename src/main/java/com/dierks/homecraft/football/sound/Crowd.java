package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * What one hears of the stadium in a play: the home crowd is for the home team, a few came with the guests. Worked out once for a
 * showing, in order of time; the murmur under it all goes by the clock and not by the play ({@link Speaker}). Pure.
 */
public final class Crowd {

    /** From one STIR piece to the next: they overlap by a second. */
    static final double STIR_EVERY = 4;
    /** Quiet before the snap, when it matters and the home team has the ball. */
    static final double HUSH = 3.2;
    /** Beyond so many yards somebody is getting away, and they come up from their seats. */
    private static final double UP = 9;
    /** Such a throw brings them up by itself. */
    private static final double DEEP = 18;
    /** After the last whistle the winners' house comes down. */
    static final double WON = 0.3;
    /** BUILD is at its loudest after so long; so long it takes until it is down again and leaves room for his call. */
    private static final double PEAK = 2.6;
    private static final double DOWN = 4.1;

    /** A stop on fourth down brings the house down when that much hangs on it. */
    static final double STAND = 0.5;

    private Crowd() {
    }

    /** How much everybody cares, 0 to 1: a close score and a late clock. */
    public static double stake(Tape t, int i) {
        Play p = t.plays().get(i);
        int gap = i == 0 ? 0 : Hank.gap(t.plays().get(i - 1));
        double close = Math.max(0, 1 - gap / 17.0);
        double late = p.quarter() > 4 ? 1 : p.quarter() == 4 ? 0.6 + 0.4 * (1 - Math.min(600, Hank.seconds(p)) / 600.0) : p.quarter() == 3 ? 0.5 : 0.35;
        return close * late;
    }

    /** It hangs on this one: a third or fourth down that matters, a goal line stand, a kick that decides. */
    public static boolean big(Tape t, int i) {
        Play p = t.plays().get(i);
        if (!p.kind().acted() || p.kind() == Kind.PUNT || p.kind() == Kind.KICKOFF || p.kind() == Kind.KNEEL || p.kind() == Kind.SPIKE) {
            return false;
        }
        double left = p.offense() == Side.AWAY ? p.x0() : 100 - p.x0();
        double stake = stake(t, i);
        return p.down() == 4 && p.kind() != Kind.FIELD_GOAL || p.down() == 3 && (stake >= 0.5 || left <= 5) || p.kind() == Kind.FIELD_GOAL && stake >= 0.6;
    }

    /** When the whole house roars for the home team, or NaN: Hank waits until the worst of it is over. */
    static double roarAt(Tape t, int i, Show show) {
        Play p = t.plays().get(i);
        if (p.td() != Side.NONE) {
            return p.td() == Side.HOME ? Hank.cue(show, Cue.What.TOUCHDOWN) : Double.NaN;
        }
        if (p.turnover() && p.offense() == Side.AWAY && (p.kind() == Kind.INTERCEPTION || p.kind() == Kind.FUMBLE)) {
            double at = Hank.cue(show, p.kind() == Kind.INTERCEPTION ? Cue.What.INTERCEPTION : Cue.What.RECOVERY);
            return Double.isNaN(at) ? show.overAt() : at + 0.15;
        }
        if (p.kind() == Kind.FIELD_GOAL && p.good() && p.offense() == Side.HOME && stake(t, i) >= 0.6) {
            return Hank.cue(show, Cue.What.GOOD);
        }
        if (p.offense() == Side.AWAY && (p.safety() || Hank.downs(p) && stake(t, i) >= STAND)) {
            return show.overAt() + 0.15;
        }
        return Double.NaN;
    }

    /**
     * @param says  what Hank says in it: nothing else comes up while he talks
     * @param round 1 the first time, 2 when the play is shown again, and so on
     * @param from  the second of the show it begins at
     */
    public static List<Noise> of(Tape t, int i, Show show, List<Hank.Say> says, int round, double from) {
        Play p = t.plays().get(i);
        boolean home = p.offense() == Side.HOME;
        double stake = stake(t, i);
        double left = p.quarter() >= 4 && i > 0 && Hank.gap(t.plays().get(i - 1)) >= 21 ? 0.6 : 1; // half of them are on their way home
        double again = round <= 1 ? 1 : round == 2 ? 0.6 : round == 3 ? 0.4 : 0.25;
        double heat = (0.7 + 0.3 * stake) * left;
        List<Noise> out = new ArrayList<>();
        if (!p.kind().acted()) {
            pause(out, t, i, from, heat);
        } else {
            before(out, t, i, show, from, stake);
            for (Cue c : show.cues()) {
                boolean point = show.extraAt() >= 0 && c.t() >= show.extraAt();
                switch (c.what()) {
                    case KICK -> put(out, c.t(), Noise.What.KICK, 0.55); // kicks and tackles stay under the crowd: louder they stuck out of it
                    case CATCH, FAIR_CATCH -> put(out, c.t(), Noise.What.CATCH, 0.8);
                    case TACKLE -> put(out, c.t(), Noise.What.TACKLE, 0.4);
                    case SACK, BLOCKED -> put(out, c.t(), Noise.What.TACKLE, 0.55);
                    case FUMBLE -> put(out, c.t() + 0.1, Noise.What.OHH, 0.8);
                    case WHISTLE -> {
                        if (p.td() == Side.NONE) {
                            put(out, c.t() + 0.15, Noise.What.REF, 0.7);
                        }
                    }
                    case GOOD, NO_GOOD -> {
                        if (point) {
                            put(out, c.t() + 0.2, c.what() == Cue.What.GOOD == (p.td() == Side.HOME) ? Noise.What.CLAP : Noise.What.FEW, 0.7);
                        }
                    }
                    default -> {
                    }
                }
            }
            runs(out, t, i, show, says, home, heat);
            ends(out, t, i, show, says, home, heat);
            if (Hank.last(t, i)) {
                boolean won = p.homeScore() > p.awayScore();
                put(out, Hank.over(show) + WON, won ? Noise.What.ROAR : Noise.What.CLAP, won ? 0.9 * left : 0.5);
            }
        }
        List<Noise> kept = new ArrayList<>();
        for (Noise n : out) {
            boolean twice = kept.stream().anyMatch(k -> k.what() == n.what() && Math.abs(k.t() - n.t()) < 0.2); // a fair catch is a catch too
            if (n.t() >= from && !twice && !(comesUp(n.what()) && says.stream().anyMatch(s -> n.t() > s.at() - 0.4 && n.t() < s.end()))) {
                kept.add(new Noise(n.t(), n.what(), Math.min(1, n.loud() * again), n.pitch()));
            }
        }
        kept.sort(Comparator.comparingDouble(Noise::t));
        return kept;
    }

    /** After the last whistle, when nobody knew during the last play that it was the last. */
    static List<Noise> ends(Tape t) {
        boolean won = t.homeScore() > t.awayScore();
        return List.of(new Noise(WON, won ? Noise.What.ROAR : Noise.What.CLAP, won ? 0.9 : 0.5, 1));
    }

    private static boolean comesUp(Noise.What w) {
        return switch (w) {
            case SWELL, BUILD, ROAR, FEW, OHH, CLAP -> true;
            default -> false;
        };
    }

    /** The home team's big ones: they hold their breath. The guests': as loud as they can, to the snap. */
    private static void before(List<Noise> out, Tape t, int i, Show show, double from, double stake) {
        Play p = t.plays().get(i);
        boolean big = big(t, i);
        boolean guests = p.offense() == Side.AWAY;
        double until = show.snapAt() - (big && !guests ? HUSH : 0.4);
        double loud = big && guests ? 0.6 + 0.4 * stake : 0.2 + 0.5 * stake;
        for (double at = Math.max(from, show.breaksAt()); at + Noise.What.STIR.seconds - 1 <= until + (big ? 0 : 1); at += STIR_EVERY) { // its last second is a fade
            put(out, at, Noise.What.STIR, loud);
        }
        if (big && guests) {
            put(out, show.snapAt() - 3, Noise.What.SWELL, 0.5 + 0.3 * stake);
        }
        if (p.kind() == Kind.KICKOFF) {
            put(out, show.snapAt() - 1.2, Noise.What.SWELL, 0.45); // up it goes with the kicker's run
        }
    }

    /** Somebody gets away: up with every yard. */
    private static void runs(List<Noise> out, Tape t, int i, Show show, List<Hank.Say> says, boolean home, double heat) {
        Play p = t.plays().get(i);
        if (home && Math.abs(p.xc() - p.x0()) >= DEEP && (p.kind() == Kind.PASS || p.kind() == Kind.INCOMPLETE || p.kind() == Kind.INTERCEPTION)) {
            put(out, Hank.cue(show, Cue.What.THROW) + 0.4, Noise.What.SWELL, 0.6 * heat); // up with the ball, whatever comes of it
        }
        double gain = Hank.gain(p);
        boolean ours = switch (p.kind()) {
            case KICKOFF, PUNT, INTERCEPTION -> !home;
            case FUMBLE -> p.turnover() != home;
            default -> home;
        };
        double td = Hank.cue(show, Cue.What.TOUCHDOWN);
        double up = !ours ? 20 : p.kind() == Kind.KICKOFF ? 22 : UP; // told when he is that far, not before
        if (gain <= up) {
            return;
        }
        double free = passes(show, gain - up);
        if (Double.isNaN(free)) {
            return;
        }
        if (p.kind() == Kind.PASS) { // not before one has seen that he has it
            free = Math.max(free, Hank.cue(show, Cue.What.CATCH) + 0.1);
        }
        double loud = Math.min(1, 0.45 + gain / 90) * heat;
        if (ours && p.td() != Side.NONE && td - PEAK > free - 0.5) {
            boolean call = called(says, td);
            double at = call ? Math.max(td - DOWN, Math.min(free, td - PEAK)) : td - PEAK;
            double room = call ? 0.35 + 0.65 * (td - PEAK - at) / (DOWN - PEAK) : 1; // the later, the softer: he must be heard
            put(out, at, Noise.What.BUILD, loud * room);
        } else if (ours) {
            if (p.td() == Side.NONE || td - free > 1) { // else the roar is there at once, and his call must be heard
                put(out, free, Noise.What.SWELL, loud);
            }
        } else {
            put(out, free, Noise.What.OHH, loud * 0.6);
        }
    }

    /** When he has only so many yards left to go. */
    private static double passes(Show show, double left) {
        Frame f = new Frame();
        double end = show.overAt();
        show.at(end, f);
        double x = f.ballX;
        for (double at = end; at > show.snapAt(); at -= 0.1) {
            show.at(at, f);
            if (Math.abs(f.ballX - x) > left) {
                return at + 0.1;
            }
        }
        return Double.NaN;
    }

    private static boolean called(List<Hank.Say> says, double td) {
        return says.stream().anyMatch(s -> Math.abs(s.at() - td - Hank.CALL) < 0.01);
    }

    private static void ends(List<Noise> out, Tape t, int i, Show show, List<Hank.Say> says, boolean home, double heat) {
        Play p = t.plays().get(i);
        double over = show.overAt();
        double roar = roarAt(t, i, show);
        if (p.td() != Side.NONE) {
            double at = Hank.cue(show, Cue.What.TOUCHDOWN);
            if (p.td() == Side.HOME) {
                put(out, at, called(says, at) ? Noise.What.ROAR_CALL : Noise.What.ROAR, Math.min(1, heat + 0.15));
            } else {
                put(out, at + 0.1, Noise.What.GROAN, says.isEmpty() ? heat : 0.5 * heat); // under his call
                put(out, says.isEmpty() ? at + 0.4 : says.size() == 1 ? at + 2.4 : says.getFirst().end() + 0.05, Noise.What.FEW, 0.9); // before his next word
            }
            return;
        }
        if (p.safety() && home) {
            put(out, over + 0.1, Noise.What.GROAN, heat);
            return;
        }
        if (!Double.isNaN(roar)) {
            put(out, roar, Noise.What.ROAR, heat * 0.9);
            return;
        }
        if (p.turnover() && home) {
            put(out, (p.kind() == Kind.INTERCEPTION ? Hank.cue(show, Cue.What.INTERCEPTION) : over) + 0.1, Noise.What.GROAN, heat);
            put(out, over + 0.4, Noise.What.FEW, 0.7);
            return;
        }
        boolean reached = p.down() > 0 && Hank.gain(p) >= p.togo();
        boolean first = reached && !Hank.flagged(t, p);
        boolean stopped = p.down() >= 3 && !reached && p.kind() != Kind.FIELD_GOAL && p.kind() != Kind.PUNT && p.kind() != Kind.KNEEL && p.kind() != Kind.SPIKE;
        switch (p.kind()) {
            case FIELD_GOAL -> {
                double at = over + 0.1;
                if (home) {
                    put(out, at, p.good() ? Noise.What.SWELL : Noise.What.GROAN, 0.8 * heat);
                } else {
                    put(out, at, p.good() ? Noise.What.FEW : Noise.What.SWELL, 0.9 * heat);
                }
            }
            case SACK -> put(out, over + 0.1, home ? Noise.What.GROAN : Noise.What.SWELL, 0.9 * heat);
            case INCOMPLETE -> {
                if (!home && stopped) {
                    put(out, over + 0.1, Noise.What.SWELL, 0.8 * heat);
                } else if (home && (stopped || Math.abs(p.xc() - p.x0()) >= DEEP)) {
                    put(out, Hank.cue(show, Cue.What.INCOMPLETE) - 0.05, Noise.What.OHH, 0.8 * heat);
                }
            }
            case RUN, PASS, FUMBLE -> {
                if (!home && stopped) {
                    put(out, over + 0.15, Noise.What.SWELL, 0.9 * heat);
                } else if (home && stopped) {
                    put(out, over + 0.15, Noise.What.OHH, 0.7 * heat);
                } else if (home && first && Hank.gain(p) >= 4) {
                    put(out, over + 0.3, Noise.What.CLAP, 0.6 * heat);
                }
            }
            case PUNT -> {
                if (!home) {
                    put(out, show.snapAt() - 2.2, Noise.What.CLAP, 0.5);
                }
            }
            default -> {
            }
        }
    }

    private static void pause(List<Noise> out, Tape t, int i, double from, double heat) {
        Play p = t.plays().get(i);
        if (p.kind() == Kind.PERIOD) {
            put(out, from + 0.1, Noise.What.REF, 0.8);
            put(out, from + 5.2, Noise.What.CLAP, 0.6 * heat);
        } else { // the wave goes round
            Random dice = new Random(p.id().hashCode()); // no two timeouts alike
            double at = from + 4.9 + 0.9 * dice.nextDouble();
            for (int k = 0; k < 3; k++) {
                put(out, at, Noise.What.SWELL, (0.35 + 0.15 * dice.nextDouble()) * heat);
                at += 2 + 0.9 * dice.nextDouble();
            }
        }
    }

    private static void put(List<Noise> out, double at, Noise.What what, double loud) {
        if (!Double.isNaN(at)) {
            double pitch = switch (what) { // no two hits alike
                case TACKLE, KICK, CATCH -> 0.92 + 0.16 * Math.abs(Math.sin(at * 7.3));
                default -> 1;
            };
            out.add(new Noise(at, what, Math.max(0, Math.min(1, loud)), pitch));
        }
    }
}
