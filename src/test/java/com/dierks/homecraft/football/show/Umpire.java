package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.List;

/** Watches a whole show, moment by moment, and says what is wrong with it. */
final class Umpire {

    /** Not the step the shows are made of, so that the moments between the steps are looked at too. */
    static final double LOOK = 0.021;

    double closest = 99;
    double quickest;
    double quickestMan;

    List<String> watch(Play p, Show s) {
        List<String> wrong = new ArrayList<>();
        Frame f = new Frame();
        Frame last = new Frame();
        double fast = 0;
        for (double t = 0; t <= s.length() + LOOK; t += LOOK) {
            s.at(t, f);
            boolean cut = t == 0 || s.extraAt() >= 0 && t >= s.extraAt() && t - LOOK < s.extraAt();
            for (int i = 0; i < Show.MEN; i++) {
                if (!(f.x[i] >= -Show.BEYOND && f.x[i] <= 100 + Show.BEYOND && Math.abs(f.z[i]) <= Show.ASIDE)) {
                    say(wrong, p, t, "man " + i + " is outside: " + f.x[i] + " " + f.z[i]);
                }
                if (f.body[i] == null || f.role[i] == null) {
                    say(wrong, p, t, "man " + i + " has no body or role");
                }
                for (int j = 0; j < i; j++) {
                    double far = Math.hypot(f.x[i] - f.x[j], f.z[i] - f.z[j]);
                    closest = Math.min(closest, far);
                    if (far < Show.BODY) {
                        say(wrong, p, t, "men " + i + " " + f.role[i] + " and " + j + " " + f.role[j] + " are inside each other: " + far);
                    }
                }
                if (!cut) {
                    double v = Math.hypot(f.x[i] - last.x[i], f.z[i] - last.z[i]) / LOOK;
                    quickestMan = Math.max(quickestMan, v);
                    // The man with the ball and those who bring him down are the quickest.
                    if (v > 13.5) {
                        say(wrong, p, t, "man " + i + " " + f.role[i] + " jumps: " + v);
                    }
                }
            }
            double beyond = p.kind() == Play.Kind.FIELD_GOAL || s.extraAt() >= 0 && t > s.extraAt() ? Show.KICKED : Show.BEYOND;
            if (!(f.ballX >= -beyond && f.ballX <= 100 + beyond && Math.abs(f.ballZ) <= Show.ASIDE && f.ballY >= 0 && f.ballY < 25)) {
                say(wrong, p, t, "the ball is outside: " + f.ballX + " " + f.ballZ + " " + f.ballY);
            }
            if (!cut) {
                double v = Math.hypot(Math.hypot(f.ballX - last.ballX, f.ballZ - last.ballZ), f.ballY - last.ballY) / LOOK;
                quickest = Math.max(quickest, v);
                if (v > 40) {
                    say(wrong, p, t, "the ball jumps: " + v);
                }
            }
            if (f.holder >= 0 && Math.hypot(f.ballX - f.x[f.holder], f.ballZ - f.z[f.holder]) > 2.2) {
                say(wrong, p, t, "the ball is not in his hands: " + Math.hypot(f.ballX - f.x[f.holder], f.ballZ - f.z[f.holder]));
            }
            s.at(t, last);
        }
        for (Cue c : s.cues()) {
            if (c.what() == Cue.What.INTERCEPTION && c.t() > s.snapAt() && !Double.isNaN(p.xc())) {
                s.at(c.t(), f);
                if (Math.abs(f.ballX - Math.max(-8, Math.min(108, p.xc()))) > 1.5) {
                    say(wrong, p, c.t(), "picked off at " + f.ballX + " and not at " + p.xc());
                }
            }
        }
        if (s.extraAt() >= 0) {
            List<Cue.What> point = s.cues().stream().filter(c -> c.t() > s.extraAt()).map(Cue::what)
                    .filter(w -> w == Cue.What.GOOD || w == Cue.What.NO_GOOD).toList();
            if (!point.equals(List.of(p.xp() == Play.Extra.GOOD || p.xp() == Play.Extra.TWO ? Cue.What.GOOD : Cue.What.NO_GOOD))) {
                say(wrong, p, s.extraAt(), "the extra point " + p.xp() + " is called " + point);
            }
        }
        double end = s.extraAt() >= 0 ? s.extraAt() - 0.01 : s.length();
        s.at(end, f);
        if (p.td() != Side.NONE) {
            boolean right = p.td() == Side.HOME ? f.ballX > 100 && f.ballX <= 110 : f.ballX < 0 && f.ballX >= -10;
            if (!right || f.holder < 0 || f.holder < 11 != (p.td() == Side.HOME)) {
                say(wrong, p, end, "a touchdown for " + p.td() + " ends at " + f.ballX + " with " + f.holder);
            }
            if (s.cues().stream().filter(c -> c.what() == Cue.What.TOUCHDOWN).count() != 1) {
                say(wrong, p, end, "not one touchdown is called");
            }
        } else if (told(p)) {
            // Who kneels goes down right where he has got the ball, a little behind the spot they give him.
            double off = p.kind() == Play.Kind.KNEEL ? 4 : p.safety() ? 1.2 : 0.35;
            if (Math.abs(f.ballX - p.x1()) > off) {
                say(wrong, p, end, "the ball ends at " + f.ballX + " and not at " + p.x1());
            }
        }
        if (p.td() == Side.NONE && s.cues().stream().anyMatch(c -> c.what() == Cue.What.TOUCHDOWN)) {
            say(wrong, p, end, "a touchdown is called that is none");
        }
        return wrong;
    }

    /** Whether the ball's last place in the show is the tape's: not when it flew away or is carried out again. */
    static boolean told(Play p) {
        String s = p.text().toLowerCase();
        return switch (p.kind()) {
            case RUN, PASS, SACK, INTERCEPTION, FUMBLE, PUNT, KICKOFF, KNEEL -> !s.contains("touchback");
            case FIELD_GOAL -> s.contains("blocked");
            default -> false;
        };
    }

    private static void say(List<String> wrong, Play p, double t, String what) {
        if (wrong.size() < 4) {
            wrong.add(String.format("%s %s %.2f: %s   [%s]", p.id(), p.kind(), t, what, p.text()));
        }
    }
}
