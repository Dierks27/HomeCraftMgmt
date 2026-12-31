package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Cue.What;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What somebody who watches football every Sunday would shout at the screen for. */
class FanTest {

    private static List<Play> scores() {
        List<Play> l = new ArrayList<>();
        for (Side us : new Side[]{Side.HOME, Side.AWAY}) {
            for (int k = 0; k < 12; k++) {
                l.add(SomePlays.play("dive" + k, us, Kind.RUN, 96 + k % 3, SomePlays.NO, 100, k % 3 - 1, us, Side.NONE, false, false, false, Extra.GOOD, "Back up the middle for 2 yards, TOUCHDOWN.", "Back"));
                l.add(SomePlays.play("throw" + k, us, Kind.PASS, 85 - k, 100, 100, k % 3 - 1, us, Side.NONE, false, false, false, Extra.GOOD, "Passer pass deep left to End for 20 yards, TOUCHDOWN.", "Passer", "End"));
                l.add(SomePlays.play("away" + k, us, Kind.PASS, 40, 52 + k, 100, 1, us, Side.NONE, false, false, false, Extra.GOOD, "Passer pass short right to End for 60 yards, TOUCHDOWN.", "Passer", "End"));
            }
        }
        return l;
    }

    private static double when(Show s, What what) {
        return s.cues().stream().filter(c -> c.what() == what).findFirst().orElseThrow().t();
    }

    /** It is his party: soon after the score those he beat have left him, and his own come to him. */
    @Test
    void theBeatenTeamLeavesTheParty() {
        Frame f = new Frame();
        double near = 0;
        double friends = 0;
        List<Play> all = scores();
        for (Play p : all) {
            Show s = Choreographer.show(p, null);
            Cue score = s.cues().stream().filter(c -> c.what() == What.TOUCHDOWN).findFirst().orElseThrow();
            s.at(score.t() + 3, f);
            for (int i = 0; i < Show.MEN; i++) {
                double far = Math.hypot(f.x[i] - f.x[score.man()], f.z[i] - f.z[score.man()]);
                if (i < 11 != score.man() < 11) {
                    near += far < 4 ? 1 : 0;
                } else if (i != score.man()) {
                    friends += far < 7 ? 1 : 0;
                }
            }
        }
        assertTrue(near / all.size() < 0.35, near / all.size() + " of the others beside him");
        assertTrue(friends / all.size() > 1.5, "only " + friends / all.size() + " of his own come");
    }

    /** Whoever runs a route never stands about before the ball is thrown. */
    @Test
    void nobodyStandsAboutOnHisRoute() {
        Frame f = new Frame();
        Frame g = new Frame();
        int stood = 0;
        int men = 0;
        for (int k = 0; k < 40; k++) {
            Show s = Choreographer.show(SomePlays.play("route" + k, k % 2 == 0 ? Side.HOME : Side.AWAY, Kind.INCOMPLETE, 40, 70, 40, k % 3 - 1, Side.NONE, Side.NONE, false, false, false,
                    Extra.NONE, "Passer pass incomplete deep left to End.", "Passer", "End"), null);
            double thrown = when(s, What.THROW);
            for (int i = 0; i < Show.MEN; i++) {
                double still = 0;
                s.at(s.snapAt(), f);
                if (f.role[i] != Role.RECEIVER) {
                    continue;
                }
                men++;
                double longest = 0;
                for (double t = s.snapAt() + 0.6; t < thrown; t += 0.1) {
                    s.at(t, f);
                    s.at(t + 0.1, g);
                    still = Math.hypot(g.x[i] - f.x[i], g.z[i] - f.z[i]) < 0.05 ? still + 0.1 : 0;
                    longest = Math.max(longest, still);
                }
                stood += longest > 0.7 ? 1 : 0;
            }
        }
        assertTrue(stood < men * 0.05, stood + " of " + men + " stood about");
    }

    /** "Fumbles, and gets it back": then it is he who has it, and nobody else under his name. */
    @Test
    void whoLostItPicksItUpHimself() {
        Frame f = new Frame();
        for (int k = 0; k < 12; k++) {
            Side us = k % 2 == 0 ? Side.HOME : Side.AWAY;
            Play p = k % 3 == 0 ? SomePlays.play("back" + k, us, Kind.PUNT, 30, 75, 73, 0, Side.NONE, us.other(), false, false, false, Extra.NONE, "Punter punts 45 yards. Returner muffs the catch, and gets it back.", "Punter", "Returner")
                    : SomePlays.play("back" + k, us, Kind.FUMBLE, 40, 35, 33 + k % 4, 0, Side.NONE, us, false, false, false, Extra.NONE, "Passer fumbles, and gets it back.", "Passer", "Passer");
            Show s = Choreographer.show(p, null);
            int lost = s.cues().stream().filter(c -> c.what() == What.FUMBLE).findFirst().orElseThrow().man();
            Cue has = s.cues().stream().filter(c -> c.what() == What.RECOVERY).findFirst().orElseThrow();
            assertEquals(lost, has.man(), p.text() + " " + k);
            s.at(has.t() + 0.1, f);
            assertEquals(lost, f.holder);
            assertEquals(p.who().getLast(), f.name);
        }
    }

    /** A kick that misses never looks as if it went between the posts; one that hits a post comes back from it. */
    @Test
    void aMissIsSeenToMiss() {
        Frame f = new Frame();
        Random r = new Random(4);
        for (String how : new String[]{"Wide Left", "Wide Right", "Hit Left Upright", "Hit Right Upright"}) {
            for (int k = 0; k < 6; k++) {
                Side us = k % 2 == 0 ? Side.HOME : Side.AWAY;
                Show s = Choreographer.show(SomePlays.play(how + k, us, Kind.FIELD_GOAL, 60 + r.nextInt(25), SomePlays.NO, 55, 0, Side.NONE, Side.NONE, false, false, false,
                        Extra.NONE, "Kicker 45 yard field goal is No Good, " + how + ".", "Kicker"), null);
                double right = us == Side.HOME ? 1 : -1; // the kicker's right on the field
                double side = how.contains("Right") ? right : -right;
                s.at(when(s, What.NO_GOOD), f);
                assertTrue(f.ballZ * side > 0, how + " is on the other side");
                if (how.startsWith("Wide")) {
                    assertTrue(Math.abs(f.ballZ) > 10, how + ": only " + f.ballZ);
                } else {
                    assertEquals(3.08, Math.abs(f.ballZ), 0.3, how);
                    double at = Math.abs(f.ballX - 50);
                    s.at(when(s, What.NO_GOOD) + 1, f);
                    assertTrue(Math.abs(f.ballX - 50) < at - 2, how + ": it comes back");
                }
            }
        }
    }
}
