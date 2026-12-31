package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Plays made up for the tests: one of every kind by hand, and as many plausible ones as anybody wants. */
final class SomePlays {

    private SomePlays() {
    }

    /** A play as the team with the ball sees it: yards from its own goal line. */
    static Play play(String id, Side ours, Kind kind, double from, double caught, double to, int side, Side td, Side recovered,
                     boolean turnover, boolean safety, boolean good, Extra xp, String text, String... who) {
        boolean away = ours == Side.AWAY;
        return new Play(id, 1, "10:00", ours, kind, away ? 100 - from : from, away ? 100 - caught : caught, away ? 100 - to : to, side, 1, 10,
                good, td, safety, turnover, recovered, xp, List.of(who), text, 0, 0);
    }

    static final double NO = Double.NaN;

    /** One of every kind, by name. */
    static List<Play> byHand(Side us) {
        Side them = us.other();
        Side none = Side.NONE;
        List<Play> l = new ArrayList<>();
        l.add(play("run-middle", us, Kind.RUN, 30, NO, 34, 0, none, none, false, false, false, Extra.NONE, "Back up the middle to 34 for 4 yards.", "Back"));
        l.add(play("run-end", us, Kind.RUN, 42, NO, 61, 1, none, none, false, false, false, Extra.NONE, "Back right end to 39 for 19 yards.", "Back"));
        l.add(play("run-loss", us, Kind.RUN, 42, NO, 39, -1, none, none, false, false, false, Extra.NONE, "Back left tackle for -3 yards.", "Back"));
        l.add(play("run-out", us, Kind.RUN, 42, NO, 52, -1, none, none, false, false, false, Extra.NONE, "Back left end pushed ob at 48 for 10 yards.", "Back"));
        l.add(play("run-goal", us, Kind.RUN, 98, NO, 100, 0, us, none, false, false, false, Extra.GOOD, "Back up the middle for 2 yards, TOUCHDOWN. K extra point is GOOD", "Back"));
        l.add(play("run-long-score", us, Kind.RUN, 35, NO, 100, 1, us, none, false, false, false, Extra.MISS, "Back right tackle for 65 yards, TOUCHDOWN.", "Back"));
        l.add(play("scramble", us, Kind.RUN, 45, NO, 56, -1, none, none, false, false, false, Extra.NONE, "(Shotgun) Passer scrambles left end to 44 for 11 yards.", "Passer"));
        l.add(play("pass-short", us, Kind.PASS, 25, 31, 37, -1, none, none, false, false, false, Extra.NONE, "Passer pass short left to End for 12 yards.", "Passer", "End"));
        l.add(play("pass-screen", us, Kind.PASS, 25, 23, 32, 1, none, none, false, false, false, Extra.NONE, "Passer pass short right to Back for 7 yards.", "Passer", "Back"));
        l.add(play("pass-deep", us, Kind.PASS, 30, 62, 70, 1, none, none, false, false, false, Extra.NONE, "Passer pass deep right to End for 40 yards.", "Passer", "End"));
        l.add(play("pass-middle", us, Kind.PASS, 30, 44, 44, 0, none, none, false, false, false, Extra.NONE, "Passer pass short middle to End for 14 yards.", "Passer", "End"));
        l.add(play("pass-score", us, Kind.PASS, 80, 100, 100, -1, us, none, false, false, false, Extra.TWO, "Passer pass deep left to End for 20 yards, TOUCHDOWN. TWO-POINT CONVERSION ATTEMPT. Passer pass to Back is complete.", "Passer", "End"));
        l.add(play("pass-run-score", us, Kind.PASS, 40, 52, 100, 0, us, none, false, false, false, Extra.TWO_MISS, "Passer pass short middle to End for 60 yards, TOUCHDOWN.", "Passer", "End"));
        l.add(play("incomplete", us, Kind.INCOMPLETE, 40, 52, 40, 1, none, none, false, false, false, Extra.NONE, "Passer pass incomplete short right to End.", "Passer", "End"));
        l.add(play("incomplete-defended", us, Kind.INCOMPLETE, 40, 60, 40, -1, none, none, false, false, false, Extra.NONE, "Passer pass incomplete deep left to End (Corner).", "Passer", "End"));
        l.add(play("incomplete-away", us, Kind.INCOMPLETE, 40, 50, 40, -1, none, none, false, false, false, Extra.NONE, "Passer pass incomplete short left.", "Passer"));
        l.add(play("sack", us, Kind.SACK, 40, NO, 33, 0, none, none, false, false, false, Extra.NONE, "Passer sacked at 33 for -7 yards.", "Passer"));
        l.add(play("sack-safety", us, Kind.SACK, 6, NO, 0, 0, none, none, false, true, false, Extra.NONE, "Passer sacked in End Zone for -6 yards, SAFETY.", "Passer"));
        l.add(play("pick", us, Kind.INTERCEPTION, 40, 55, 43, 1, none, them, true, false, false, Extra.NONE, "Passer pass short right INTERCEPTED by Thief at 45.", "Passer", "Thief"));
        l.add(play("pick-score", us, Kind.INTERCEPTION, 40, 52, 0, -1, them, them, true, false, false, Extra.GOOD, "Passer pass short left INTERCEPTED by Thief, TOUCHDOWN.", "Passer", "Thief"));
        l.add(play("fumble-own", us, Kind.FUMBLE, 40, NO, 45, 1, none, us, false, false, false, Extra.NONE, "Back right guard to 45. FUMBLES, recovered.", "Back"));
        l.add(play("fumble-lost", us, Kind.FUMBLE, 40, 47, 41, 1, none, them, true, false, false, Extra.NONE, "Back right guard to 47. FUMBLES, RECOVERED by them.", "Back", "Finder"));
        l.add(play("fumble-score", us, Kind.FUMBLE, 40, NO, 0, 0, them, them, true, false, false, Extra.GOOD, "Passer sacked at 33. FUMBLES, RECOVERED by them. TOUCHDOWN.", "Passer", "Finder"));
        l.add(play("fumble-pass", us, Kind.FUMBLE, 40, 58, 61, 1, none, them, true, false, false, Extra.NONE, "Passer pass short right to End to 42 for 18 yards. Fumbles, recovered by them.", "Passer", "End", "Finder"));
        l.add(play("fumble-out", us, Kind.FUMBLE, 40, 50, 50, 1, none, none, false, false, false, Extra.NONE, "Back runs right end to 50 for 10 yards. Fumbles, the ball goes out of bounds at 48.", "Back"));
        l.add(play("fumble-snap", us, Kind.FUMBLE, 40, 35, 33, 0, none, us, false, false, false, Extra.NONE, "Passer fumbles at 35, and gets it back at 33.", "Passer", "Passer"));
        l.add(play("kickoff-short", us, Kind.KICKOFF, 35, 78, 78, 0, none, them, false, false, false, Extra.NONE, "Kicker kicks 43 yards, short of landing zone.", "Kicker"));
        l.add(play("punt-return", us, Kind.PUNT, 30, 78, 67, 0, none, them, false, false, false, Extra.NONE, "Punter punts 48 yards. Returner for 11 yards.", "Punter", "Returner"));
        l.add(play("punt-fair", us, Kind.PUNT, 44, 86, 86, 1, none, them, false, false, false, Extra.NONE, "Punter punts 42 yards, fair catch by Returner.", "Punter", "Returner"));
        l.add(play("punt-downed", us, Kind.PUNT, 44, 88, 95, 1, none, them, false, false, false, Extra.NONE, "Punter punts 51 yards, downed by Gunner.", "Punter"));
        l.add(play("punt-touchback", us, Kind.PUNT, 50, 100, 80, 0, none, them, false, false, false, Extra.NONE, "Punter punts 50 yards to end zone, Touchback.", "Punter"));
        l.add(play("punt-out", us, Kind.PUNT, 50, 88, 88, 1, none, them, false, false, false, Extra.NONE, "Punter punts 38 yards, out of bounds.", "Punter"));
        l.add(play("punt-blocked", us, Kind.PUNT, 30, NO, 12, 0, none, them, true, false, false, Extra.NONE, "Punter punt is BLOCKED by Rusher, RECOVERED by them.", "Punter", "Rusher"));
        l.add(play("punt-muffed", us, Kind.PUNT, 30, 75, 76, 0, none, us, true, false, false, Extra.NONE, "Punter punts 45 yards. Returner MUFFS catch, RECOVERED by us.", "Punter", "Returner"));
        l.add(play("punt-score", us, Kind.PUNT, 30, 80, 0, 0, them, them, false, false, false, Extra.GOOD, "Punter punts 50 yards. Returner for 80 yards, TOUCHDOWN.", "Punter", "Returner"));
        l.add(play("kickoff", us, Kind.KICKOFF, 35, 98, 71, 0, none, them, false, false, false, Extra.NONE, "Kicker kicks 63 yards. Returner to 29 for 27 yards.", "Kicker", "Returner"));
        l.add(play("kickoff-touchback", us, Kind.KICKOFF, 35, 104, 65, 0, none, them, false, false, false, Extra.NONE, "Kicker kicks 65 yards to end zone, Touchback.", "Kicker"));
        l.add(play("kickoff-score", us, Kind.KICKOFF, 35, 99, 0, 0, them, them, false, false, false, Extra.GOOD, "Kicker kicks 64 yards. Returner for 99 yards, TOUCHDOWN.", "Kicker", "Returner"));
        l.add(play("kickoff-onside", us, Kind.KICKOFF, 35, 46, 47, 1, none, us, false, false, false, Extra.NONE, "Kicker kicks onside 11 yards, RECOVERED by us.", "Kicker", "Finder"));
        l.add(play("kickoff-lost", us, Kind.KICKOFF, 35, 98, 63, 0, none, us, true, false, false, Extra.NONE, "Kicker kicks 63 yards to the THE 2. Returner goes to the THE 36 for 34 yards. Fumbles, recovered by our Finder at the THE 37.", "Kicker", "Returner", "Finder"));
        l.add(play("kickoff-kept", us, Kind.KICKOFF, 35, 99, 37, 0, none, them, false, false, false, Extra.NONE, "Kicker kicks 64 yards to the THE 1. Returner goes to the THE 28 for 27 yards. Fumbles, recovered by their Finder at the THE 26. Finder goes to the US 37 for 37 yards, out of bounds.", "Kicker", "Returner", "Finder"));
        l.add(play("punt-lost", us, Kind.PUNT, 20, 77, 81, 0, none, us, true, false, false, Extra.NONE, "Punter punts 57 yards to the THE 23. Returner goes to the THE 20 for a loss of 3. Fumbles, recovered by our Finder at the THE 19.", "Punter", "Returner", "Finder"));
        l.add(play("pick-deep", us, Kind.INTERCEPTION, 40, 97, 97, 1, none, them, true, false, false, Extra.NONE, "Passer pass deep right INTERCEPTED by Thief at the THE 3.", "Passer", "Thief"));
        l.add(play("pass-lateral", us, Kind.PASS, 40, 44, 60, 0, none, none, false, false, false, Extra.NONE, "Passer pass short middle to End to 45 for 5 yards. Lateral to Back to the THE 40 for 15 yards.", "Passer", "End", "Back"));
        l.add(play("field-goal", us, Kind.FIELD_GOAL, 72, NO, 100, 0, none, none, false, false, true, Extra.NONE, "Kicker 45 yard field goal is GOOD.", "Kicker"));
        l.add(play("field-goal-miss", us, Kind.FIELD_GOAL, 66, NO, 59, 0, none, none, false, false, false, Extra.NONE, "Kicker 51 yard field goal is No Good, Wide Right.", "Kicker"));
        l.add(play("field-goal-blocked", us, Kind.FIELD_GOAL, 75, NO, 70, 0, none, them, true, false, false, Extra.NONE, "Kicker 42 yard field goal is BLOCKED by Rusher, RECOVERED by them.", "Kicker", "Finder"));
        l.add(play("kneel", us, Kind.KNEEL, 60, NO, 59, 0, none, none, false, false, false, Extra.NONE, "Passer kneels for -1 yards.", "Passer"));
        l.add(play("spike", us, Kind.SPIKE, 60, NO, 60, 0, none, none, false, false, false, Extra.NONE, "Passer spiked the ball to stop the clock.", "Passer"));
        l.add(play("timeout", none, Kind.TIMEOUT, 60, NO, 60, 0, none, none, false, false, false, Extra.NONE, "Timeout #1.", new String[0]));
        return l;
    }

    /** Any plausible play. */
    static Play any(Random r, String id) {
        Side us = r.nextBoolean() ? Side.HOME : Side.AWAY;
        Side them = us.other();
        Side none = Side.NONE;
        int side = r.nextInt(3) - 1;
        double los = 1 + r.nextInt(98);
        int roll = r.nextInt(100);
        String where = side < 0 ? " left" : side > 0 ? " right" : " middle";
        Extra xp = Extra.values()[r.nextInt(5)];
        if (roll < 25) {
            double to = los + Math.rint(r.nextInt(12) == 0 ? r.nextInt(80) : r.nextGaussian() * 4 + 4);
            boolean td = to >= 100;
            boolean safety = to <= 0;
            to = Math.max(0, Math.min(100, to));
            String gap = side == 0 ? " up the middle" : where + new String[]{" guard", " tackle", " end"}[r.nextInt(3)];
            String how = r.nextInt(6) == 0 ? "(Shotgun) P scrambles" : r.nextBoolean() ? "(Shotgun) B" : "B";
            return play(id, us, Kind.RUN, los, NO, to, side, td ? us : none, none, false, safety, false, td ? xp : Extra.NONE,
                    how + gap + (r.nextInt(6) == 0 && !td ? " pushed ob at 5" : ""), "B");
        }
        if (roll < 50) {
            double caught = Math.min(108, los + Math.rint(r.nextInt(6) == 0 ? 15 + r.nextInt(45) : r.nextGaussian() * 6 + 6));
            double to = Math.max(-1, caught + Math.rint(r.nextInt(8) == 0 ? r.nextInt(70) : r.nextInt(9) - 1));
            boolean td = to >= 100;
            boolean safety = to <= 0;
            to = Math.max(0, Math.min(100, to));
            return play(id, us, Kind.PASS, los, r.nextInt(10) == 0 ? NO : Math.max(-5, td ? caught : Math.min(caught, 99)), to, side, td ? us : none, none, false, safety, false,
                    td ? xp : Extra.NONE, (r.nextBoolean() ? "(Shotgun) " : "") + "P pass short" + where + (r.nextInt(6) == 0 && !td ? " pushed ob at 5" : ""), "P", "E");
        }
        if (roll < 62) {
            boolean named = r.nextInt(4) > 0;
            return play(id, us, Kind.INCOMPLETE, los, r.nextInt(3) == 0 ? NO : Math.min(109, los + r.nextInt(40) - 3), los, side, none, none, false, false, false, Extra.NONE,
                    "P pass incomplete" + (r.nextInt(3) == 0 ? " deep" : " short") + where + (named ? " to E" : "") + (r.nextBoolean() ? " (C)." : "."),
                    named ? new String[]{"P", "E"} : new String[]{"P"});
        }
        if (roll < 67) {
            double to = Math.max(0, los - 1 - r.nextInt(13));
            return play(id, us, Kind.SACK, los, NO, to, 0, none, none, false, to <= 0, false, Extra.NONE, "P sacked", "P");
        }
        if (roll < 73) {
            double caught = Math.min(108, los + r.nextInt(45) - 1);
            boolean td = r.nextInt(5) == 0;
            double to = td ? 0 : Math.max(1, Math.min(99, caught - r.nextInt(40) + 4));
            return play(id, us, Kind.INTERCEPTION, los, caught, to, side, td ? them : none, them, true, false, false, td ? xp : Extra.NONE,
                    "P pass" + where + " INTERCEPTED by T", "P", "T");
        }
        if (roll < 79) {
            boolean lost = r.nextBoolean();
            boolean td = r.nextInt(5) == 0;
            double to = td ? lost ? 0 : 100 : Math.max(1, Math.min(99, los + r.nextInt(30) - 15));
            Side f = lost ? them : us;
            String[] how = {"P sacked", "B right guard", "P pass short left to E", "P pass deep right to E"};
            return play(id, us, Kind.FUMBLE, los, r.nextInt(3) == 0 ? Math.max(1, Math.min(99, los + r.nextInt(20) - 6)) : NO, to, side, td ? f : none, f, lost, false, false, td ? xp : Extra.NONE,
                    how[r.nextInt(4)] + ". FUMBLES, RECOVERED", "B", "F");
        }
        if (roll < 87) {
            los = Math.min(los, 70);
            double down = Math.min(100, los + 30 + r.nextInt(30));
            int what = r.nextInt(8);
            boolean td = what == 0;
            String[] text = {" R for many yards, TOUCHDOWN", " R for 8 yards", ", fair catch by R", ", downed by G", ", Touchback", ", out of bounds", " BLOCKED by X, RECOVERED", ". R MUFFS catch, RECOVERED"};
            double to = switch (what) {
                case 0 -> 0;
                case 1 -> Math.max(1, Math.min(99, down - r.nextInt(25) + 3));
                case 3 -> Math.max(1, Math.min(99, down + r.nextInt(8) - 2));
                case 4 -> 80;
                case 6 -> Math.max(1, los - r.nextInt(20));
                default -> Math.min(down, 99);
            };
            Side has = what == 7 && r.nextBoolean() ? us : them;
            return play(id, us, Kind.PUNT, los, what == 6 ? NO : what == 4 ? 100 : Math.min(down, 99), to, 0, td ? them : none, has, what == 6, false, false, td ? xp : Extra.NONE,
                    "K punts 45 yards" + text[what], what == 1 || what == 0 || what == 7 ? new String[]{"K", "R"} : new String[]{"K"});
        }
        if (roll < 94) {
            int what = r.nextInt(6);
            double from = what == 5 ? 20 : 35;
            boolean td = what == 0;
            double down = 90 + r.nextInt(16);
            return play(id, us, Kind.KICKOFF, from, what == 1 ? 46 : down, td ? 0 : what == 1 ? 47 : what == 2 ? 65 : Math.max(20, Math.min(99, down - r.nextInt(50))), 0,
                    td ? them : none, what == 1 && r.nextBoolean() ? us : them, false, false, false, td ? xp : Extra.NONE,
                    what == 1 ? "K kicks onside" : what == 2 ? "K kicks 65 yards to end zone, Touchback" : "K kicks 60 yards. R for 25 yards", what == 2 ? new String[]{"K"} : new String[]{"K", "R"});
        }
        if (roll < 98) {
            los = Math.max(los, 55);
            int what = r.nextInt(4);
            return play(id, us, Kind.FIELD_GOAL, los, NO, what < 2 ? 100 : Math.max(20, los - 7), 0, none, what == 3 ? them : none, what == 3, false, what < 2, Extra.NONE,
                    what < 2 ? "K field goal is GOOD" : what == 2 ? "K field goal is No Good, Wide Left" : "K field goal is BLOCKED by X, RECOVERED by them", "K");
        }
        return roll == 98 ? play(id, us, Kind.KNEEL, los, NO, Math.max(0.5, los - 1), 0, none, none, false, false, false, Extra.NONE, "P kneels", "P")
                : play(id, us, Kind.SPIKE, los, NO, los, 0, none, none, false, false, false, Extra.NONE, "P spiked the ball", "P");
    }
}
