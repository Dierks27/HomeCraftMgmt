package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt.Pose;

import java.util.ArrayList;
import java.util.List;

/**
 * What happens on the field and beside it when somebody has scored: the one with the ball spikes it and dances, his bench jumps,
 * the home crowd too, and somebody runs along the end line with the home team's flag. Pure, worked out once for a show.
 */
final class Party {

    /** The flag's yard line: past the end zone where the home team scores. */
    static final double FLAG_AT = 111.6;
    private static final double FLAG_FAST = 9;
    /** Where he comes in, just behind the score, and how far up he runs: the flag must not stick out over the picture. */
    private static final double FLAG_IN = 30;
    private static final double FLAG_UP = -15;
    /** How long he holds it up before he throws it down, and how long it takes to the ground. */
    private static final double HOLDS = 0.45;
    private static final double DOWN = 0.16;
    /** How long a bench is on its feet. */
    private static final double JUMPS = 4.5;

    private record Score(double at, Side side) {
    }

    private final List<Score> scores = new ArrayList<>();
    private int hero = -1;
    /** When he throws the ball down, and where. */
    private double spiked = Double.NaN;
    private double until = Double.NaN;
    private double x;
    private double z;
    private double away;
    private double flagFrom = Double.NaN;

    Party(Play play, Show show) {
        for (Cue c : show.cues()) {
            boolean point = show.extraAt() >= 0 && c.t() >= show.extraAt();
            switch (c.what()) {
                case TOUCHDOWN -> {
                    scores.add(new Score(c.t(), play.td()));
                    // the ball must not be somewhere else when the next play begins there: only before a new scene
                    if (show.extraAt() > 0 && c.man() >= 0) {
                        spike(show, c);
                    }
                    if (play.td() == Side.HOME) {
                        flagFrom = c.t() + 0.5;
                    }
                }
                case GOOD -> scores.add(new Score(c.t(), point ? play.td() : play.offense()));
                case SAFETY -> scores.add(new Score(c.t(), play.offense().other()));
                default -> {
                }
            }
        }
    }

    private void spike(Show show, Cue c) {
        Frame f = new Frame();
        Frame was = new Frame();
        double t = c.t() + 0.5;
        boolean stands = false;
        for (; !stands && t < c.t() + 2; t += 0.05) { // as soon as he has stopped
            show.at(t, f);
            show.at(t - 0.1, was);
            if (f.holder != c.man()) {
                return;
            }
            if (Math.hypot(f.x[c.man()] - was.x[c.man()], f.z[c.man()] - was.z[c.man()]) < 0.04) {
                stands = true;
            }
        }
        if (!stands) {
            return;
        }
        t += HOLDS;
        show.at(t, f);
        if (f.holder != c.man() || t + 1 > show.extraAt()) {
            return;
        }
        hero = c.man();
        spiked = t;
        until = show.extraAt();
        x = f.x[hero];
        z = f.z[hero];
        away = f.x[hero] > 50 ? 1 : -1;
    }

    /** Has that side just scored? */
    boolean cheers(Side side, double t) {
        for (Score s : scores) {
            if (s.side == side && t >= s.at && t < s.at + JUMPS) {
                return true;
            }
        }
        return false;
    }

    /** Who dances just now with the name still over him, or -1. */
    int dancer(double t) {
        return t >= spiked && t < until ? hero : -1;
    }

    /** What he does instead of what the show has him do, or null. */
    Pose pose(int man, double t) {
        if (man != hero || !(t >= spiked - HOLDS && t < until)) {
            return null;
        }
        double since = t - spiked;
        return since < -0.05 ? Pose.AIM : since < 0.4 ? Pose.THROW : (int) (since * 3.4) % 2 == 0 ? Pose.DANCE0 : Pose.DANCE1;
    }

    /** The ball after he has thrown it down: it hits the grass before him, jumps up high and comes to lie a little way off. */
    void spike(double t, Frame f) {
        if (!(t >= spiked && t < until)) {
            return;
        }
        double since = t - spiked;
        f.holder = -1;
        double go;
        double high;
        if (since < DOWN) {
            go = 0.3 + 0.7 * since / DOWN;
            high = 2.3 * (1 - since / DOWN);
        } else {
            double one = Math.min(1, (since - DOWN) / 1.3);
            double two = Math.max(0, Math.min(1, (since - DOWN - 1.3) / 0.5));
            go = 1 + 2.6 * one + 0.8 * two;
            high = 0.15 + 4 * 4.4 * one * (1 - one) + 4 * 0.6 * two * (1 - two);
        }
        f.ballX = x + away * go * 0.5;
        f.ballZ = z + go * 0.85;
        f.ballY = high;
    }

    /** Where across the field the flag is, or NaN: in from our side, up to the stands and back again, then it is gone. */
    double flag(double t) {
        double gone = (t - flagFrom) * FLAG_FAST;
        double all = 2 * (FLAG_IN - FLAG_UP);
        return !(gone >= 0 && gone < all) ? Double.NaN : gone < all / 2 ? FLAG_IN - gone : FLAG_IN - all + gone;
    }

    /** Does he run toward the stands? */
    boolean flagUp(double t) {
        return (t - flagFrom) * FLAG_FAST < FLAG_IN - FLAG_UP;
    }

    /** How far it is unrolled, 0 to 1. */
    double unrolled(double t) {
        double all = 2 * (FLAG_IN - FLAG_UP) / FLAG_FAST;
        return Math.max(0.05, Math.min(1, Math.min(t - flagFrom, flagFrom + all - t) / 0.6));
    }
}
