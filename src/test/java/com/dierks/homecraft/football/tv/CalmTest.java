package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Body;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Role;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.show.Stance;
import com.dierks.homecraft.pack.FootballArt.Pose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner: "They'd calmly put it down. There'd be a broken huddle. They'd come to the line, and then the play would happen."
 * One thing after the other before every snap, and then a moment in which nobody moves; and three plays that must look like
 * what they are: a spike, a kneel, and a pass out of a pocket.
 */
class CalmTest {

    private record Scene(Play play, Show show) {
    }

    private static final double STEP = 0.05;
    private static final List<Scene> ALL = new ArrayList<>();
    private static Tape tape;

    @BeforeAll
    static void playThemAll() throws IOException {
        for (String game : List.of("eagles_cardinals", "titans_bengals_overtime")) {
            try (InputStream in = new GZIPInputStream(CalmTest.class.getResourceAsStream("/football/" + game + ".json.gz"))) {
                tape = GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                Stance before = null;
                for (Play p : tape.plays()) {
                    Show s = Choreographer.show(p, before);
                    before = s.end();
                    if (p.kind().acted()) {
                        ALL.add(new Scene(p, s));
                    }
                }
            }
        }
        assertTrue(ALL.size() > 250);
    }

    private static String at(Scene s) {
        return "Q" + s.play.quarter() + " " + s.play.clock() + " " + s.play.text();
    }

    private static double far(Frame a, Frame b, int man) {
        return Math.hypot(a.x[man] - b.x[man], a.z[man] - b.z[man]);
    }

    /** He may go in motion, and his corner with him; the kicker takes his steps. */
    private static boolean mayMove(Frame f, int man) {
        return f.role[man] == Role.RECEIVER && f.place[man] == 8 || f.role[man] == Role.CORNERBACK && f.place[man] == 6 || f.role[man] == Role.KICKER;
    }

    @Test
    void theBallLiesThereThenTheyLineUpThenNobodyMoves() {
        Frame f = new Frame();
        Frame g = new Frame();
        int huddles = 0;
        double sum = 0;
        int calm = 0;
        for (Scene s : ALL) {
            double snap = s.show.snapAt();
            boolean hurry = snap - s.show.breaksAt() < 5 && s.play.kind() != Kind.PUNT && s.play.kind() != Kind.KICKOFF && s.play.kind() != Kind.FIELD_GOAL;
            s.show.at(snap - 0.02, f);
            double ballX = f.ballX;
            double ballZ = f.ballZ;
            // Nobody but a man in motion moves in the last moment before the snap.
            for (double t = snap - (hurry ? 0.75 : 1.15); t < snap - 0.02; t += STEP) {
                s.show.at(t, f);
                s.show.at(Math.min(snap - 0.02, t + STEP), g);
                for (int i = 0; i < Show.MEN; i++) {
                    assertTrue(mayMove(f, i) || far(f, g, i) < 0.4 * STEP, "somebody moves " + (snap - t) + " before the snap: " + at(s));
                }
            }
            // The ball is at rest before anybody goes down into his stance, and from where the short show begins.
            boolean set = false;
            boolean clap = false;
            for (double t = 0; t < snap - 0.02; t += STEP) {
                s.show.at(t, f);
                for (int i = 0; i < Show.MEN; i++) {
                    set |= f.body[i] == Body.SET;
                    clap |= f.body[i] == Body.CLAPPING;
                }
                assertTrue(!set && t < s.show.breaksAt() || Math.hypot(f.ballX - ballX, f.ballZ - ballZ) < 0.05 && f.ballY < 0.2 && f.officialBall < 0,
                        "the ball is not there yet at " + t + " " + at(s));
            }
            huddles += clap ? 1 : 0;
            if (clap) {
                sum += snap - s.show.breaksAt();
                calm++;
            }
        }
        assertTrue(huddles > ALL.size() * 0.55, huddles + " huddles in " + ALL.size());
        assertTrue(sum / calm > 5 && sum / calm < 7, "from the huddle to the snap: " + sum / calm);
    }

    @Test
    void aPlayAloneBeginsInTheHuddle() {
        Frame f = new Frame();
        for (Scene s : ALL) {
            Show alone = Choreographer.show(s.play, null);
            assertEquals(0, alone.breaksAt(), 1e-6, at(s));
            assertTrue(alone.snapAt() > 2.2 && alone.snapAt() < 11, alone.snapAt() + " " + at(s));
            alone.at(0, f);
            assertEquals(-1, f.officialBall);
            assertTrue(f.ballY < 0.2);
        }
    }

    /** Down on a knee where he has got the ball, and his line doesn't run into the others. */
    @Test
    void theKneelStaysWhereItIs() {
        Frame f = new Frame();
        Frame g = new Frame();
        int kneels = 0;
        for (Scene s : ALL) {
            if (s.play.kind() != Kind.KNEEL) {
                continue;
            }
            kneels++;
            s.show.at(s.show.snapAt(), f);
            int way = s.play.offense().way();
            for (double t = 0; t < s.show.overAt() - s.show.snapAt(); t += 0.05) { // after the whistle they walk about
                s.show.at(s.show.snapAt() + t, g);
                for (int i = 0; i < Show.MEN; i++) {
                    double ahead = (g.x[i] - f.x[i]) * (i < 11 == way > 0 ? way : -way);
                    assertTrue(ahead < 0.3, f.role[i] + " goes " + ahead + " toward the others " + at(s));
                }
            }
            s.show.at(s.show.snapAt() + 0.8, g);
            assertEquals(Body.RISING, g.body[g.holder]);
        }
        assertTrue(kneels > 0);
    }

    /** The arm is up, comes down, and the ball hits the grass before him. */
    @Test
    void theSpikeIsThrownDown() {
        Play spike = new Play("spike", 2, "0:11", Play.Side.HOME, Kind.SPIKE, 60, Double.NaN, 60, 0, 1, 10, false, Play.Side.NONE, false, false,
                Play.Side.NONE, Play.Extra.NONE, List.of("Passer"), "Passer spiked the ball to stop the clock.", 0, 0);
        Show s = Choreographer.show(spike, null);
        Picture picture = new Picture(tape.home(), tape.away());
        picture.play(Picture.ready(spike, s, 0, 0));
        Frame f = new Frame();
        s.at(s.snapAt() + 0.5, f);
        int passer = f.holder;
        int up = 0;
        int down = 0;
        double lowest = 9;
        for (double t = s.snapAt(); t < s.snapAt() + 2; t += STEP) {
            picture.at(t);
            Pose p = picture.slots().stream().filter(o -> o.name().equals("man " + passer)).map(o -> ((Look.Man) o.look()).pose()).findFirst().orElseThrow();
            up += p == Pose.AIM ? 1 : 0;
            down += p == Pose.THROW ? 1 : 0;
            s.at(t, f);
            if (down > 0) {
                lowest = Math.min(lowest, f.ballY);
                assertTrue(f.holder < 0 && f.ballX < 59 && f.ballX > f.x[passer] - 0.1, "it flies among his line: " + f.ballX);
            }
        }
        assertTrue(up >= 6 && down >= 6, up + " " + down);
        assertTrue(lowest < 0.3);
    }

    /** Whoever throws has his line before him. */
    @Test
    void thePasserStandsBehindHisLine() {
        Frame f = new Frame();
        int passes = 0;
        for (Scene s : ALL) {
            if (s.play.kind() == Kind.SPIKE) {
                continue;
            }
            for (Cue c : s.show.cues()) {
                if (c.what() == Cue.What.THROW && c.t() > s.show.snapAt() && (s.show.extraAt() < 0 || c.t() < s.show.extraAt())) {
                    s.show.at(c.t() - 0.1, f);
                    int before = 0;
                    for (int i = 0; i < Show.MEN; i++) {
                        boolean line = f.role[i] == Role.CENTER || f.role[i] == Role.GUARD || f.role[i] == Role.TACKLE;
                        before += line && (f.x[i] - f.x[c.man()]) * s.play.offense().way() > 0 ? 1 : 0;
                    }
                    assertTrue(before >= 4, "only " + before + " of his line are before him: " + at(s));
                    passes++;
                }
            }
        }
        assertTrue(passes > 100);
    }
}
