package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Role;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.show.Stance;
import com.dierks.homecraft.pack.FootballArt.Pose;
import com.dierks.homecraft.pack.FootballEdges;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two things the owner saw at once: somebody sliding over the grass with his legs still, and two lines without a strip of grass
 * between them. Both are measured on what is drawn, over a whole game, each play beginning where the last one ended.
 */
class LineTest {

    private record Scene(Play play, Show show, Picture picture, Picture.Ready ready) {
    }

    private static final double STEP = 0.05;
    private static final List<Scene> ALL = new ArrayList<>();

    @BeforeAll
    static void playThemAll() throws IOException {
        try (InputStream in = new GZIPInputStream(LineTest.class.getResourceAsStream("/football/titans_bengals_overtime.json.gz"))) {
            Tape t = GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Stance before = null;
            Picture.End end = null;
            for (Play p : t.plays()) {
                Show s = Choreographer.show(p, before);
                before = s.end();
                Picture.Ready r = Picture.ready(p, s, 0, 0, false, Cast.NOBODY, end);
                end = new Picture.End(r.lens().end(), r.referees().end());
                ALL.add(new Scene(p, s, new Picture(t.home(), t.away()), r));
            }
        }
    }

    private static List<Slot> men(Picture p) {
        return p.slots().stream().filter(s -> s.name().startsWith("man ")).toList();
    }

    private static boolean cut(Show s, double t) {
        return s.cues().stream().anyMatch(c -> c.what() == Cue.What.CUT && Math.abs(c.t() - t) < 0.12);
    }

    /** Whoever moves over the grass, before the snap, in the play, after the whistle and at the extra point, moves his legs. */
    @Test
    void nobodySlides() {
        Frame a = new Frame();
        Frame b = new Frame();
        Map<Pose, Integer> slid = new HashMap<>();
        double lying = 0;
        int legs = 0;
        String where = "";
        for (Scene s : ALL) {
            s.picture.play(s.ready);
            List<Slot> men = men(s.picture);
            Referees judges = s.ready.referees();
            for (double t = 0.1; t < s.show.length() + 1; t += STEP) {
                if (cut(s.show, t) || Math.abs(t - s.show.length()) < 0.12) { // there everybody stops at once
                    continue;
                }
                s.show.at(t - 0.1, a);
                s.show.at(t + 0.1, b);
                s.picture.at(t);
                for (int i = 0; i < Show.MEN + Referees.MEN; i++) {
                    int o = i - Show.MEN;
                    Pose pose = o >= 0 ? judges.pose(o, t) : men.get(i).on() ? ((Look.Man) men.get(i).look()).pose() : null;
                    double v = (o < 0 ? Math.hypot(b.x[i] - a.x[i], b.z[i] - a.z[i])
                            : Math.hypot(judges.x(o, t + 0.1) - judges.x(o, t - 0.1), judges.z(o, t + 0.1) - judges.z(o, t - 0.1))) / 0.2;
                    if (pose == null || v < 0.55) {
                        continue;
                    }
                    if (pose.legs()) {
                        legs++;
                    } else if (pose == Pose.DOWN || pose == Pose.DOWN_BALL) {
                        lying += v * STEP; // the last bit of a fall, or somebody runs into him
                    } else if (pose != Pose.FALL && pose != Pose.FALL_BALL && pose != Pose.DIVE) { // those fly
                        slid.merge(pose, 1, Integer::sum);
                        where = (o < 0 ? "man " + i : "official " + o) + " " + pose + " at " + t + " in " + s.play.id() + " " + s.play.text();
                    }
                }
            }
        }
        assertEquals(Map.of(), slid, where);
        assertTrue(legs > 100_000, "ran: " + legs);
        assertTrue(lying < 12, "yards slid lying: " + lying);
    }

    /** When the officials tell a touchdown with both arms they stand, and they do it soon and long enough to be seen. */
    @Test
    void theOfficialsStandAndThenRaiseTheirArms() {
        int scores = 0;
        for (Scene s : ALL) {
            for (Cue c : s.show.cues()) {
                if (c.what() != Cue.What.TOUCHDOWN) {
                    continue;
                }
                scores++;
                double most = 0;
                int up = 0;
                for (int i = 0; i < Referees.MEN; i++) {
                    double shown = 0;
                    for (double t = c.t(); t < s.show.extraAt() - 0.1; t += STEP) {
                        shown += s.ready.referees().pose(i, t) == Pose.JOY0 ? STEP : 0;
                    }
                    most = Math.max(most, shown);
                    up += shown > 1 ? 1 : 0;
                }
                assertTrue(most > 2 && up >= 2, s.play.text() + ": " + up + " officials, " + most + " s");
            }
        }
        assertTrue(scores > 5);
    }

    /** The edges of the strip of grass between the two teams, yards from the ball's middle: ours less than nothing, and theirs. */
    private static double[] strip(Scene s, double t, int way) {
        s.picture.play(s.ready);
        s.picture.at(t);
        Frame f = new Frame();
        s.show.at(t, f);
        double yard = s.ready.lens().yard(t);
        double ours = -99;
        double theirs = 99;
        List<Slot> men = men(s.picture);
        for (int i = 0; i < Show.MEN; i++) {
            boolean attacks = i < 11 == way > 0;
            if (!men.get(i).on() || f.role[i] == Role.CENTER && attacks) {
                continue; // his hand is on the ball
            }
            Look.Man m = (Look.Man) men.get(i).look();
            double[] edges = FootballEdges.of(m.pose(), m.dir());
            // as wide as anybody is ever drawn
            double size = Math.max(men.get(i).w(), 7.2 * yard * (f.role[i].ordinal() == Role.CORNERBACK.ordinal() ? 1 : 1.26)) / 40 / yard;
            double x = (f.x[i] - f.ballX) * way;
            boolean right = attacks == way > 0; // the edge toward the other team is his right one
            double reach = (right ? edges[1] : -edges[0]) * size;
            if (attacks) {
                ours = Math.max(ours, x + reach);
            } else {
                theirs = Math.min(theirs, x - reach);
            }
        }
        return new double[]{ours, theirs};
    }

    /** Before the snap one sees the grass between them, wider than the ball is long, and nobody is over it: in every line-up, both ways. */
    @Test
    void aStripOfGrassLiesBetweenTheLines() {
        Map<String, Integer> seen = new HashMap<>();
        for (Scene s : ALL) {
            if (!s.play.kind().acted() || s.play.kind() == Kind.KICKOFF) {
                continue;
            }
            for (Cue c : s.show.cues()) {
                if (c.what() != Cue.What.SNAP) {
                    continue;
                }
                boolean extra = s.show.extraAt() >= 0 && c.t() > s.show.extraAt();
                int way = (extra ? s.play.td() : s.play.offense()).way();
                for (double t : new double[]{c.t() - 0.3, c.t() - 0.05}) {
                    double[] strip = strip(s, t, way);
                    String at = s.play.id() + " " + s.play.kind() + (extra ? " extra " : " ") + strip[0] + " " + strip[1];
                    assertTrue(strip[0] < -0.5 && strip[1] > 0.5, at);
                    assertTrue(strip[1] - strip[0] > 1.15, at);
                }
                Frame f = new Frame();
                s.show.at(c.t() - 0.05, f);
                s.picture.at(c.t() - 0.05);
                boolean hand = false;
                for (Slot o : men(s.picture)) {
                    if (o.on() && ((Look.Man) o.look()).pose() == Pose.SNAP) {
                        Look.Man m = (Look.Man) o.look();
                        double[] e = FootballEdges.of(Pose.SNAP, m.dir());
                        double tip = o.x() + (way > 0 ? e[1] : e[0]) / 40 * o.w();
                        double ball = 5.5 + (f.ballX - s.ready.lens().middle(c.t() - 0.05)) * s.ready.lens().yard(c.t() - 0.05);
                        hand = Math.abs(tip - ball) / s.ready.lens().yard(c.t() - 0.05) < 0.4;
                    }
                }
                assertTrue(hand, "nobody's hand is on the ball: " + s.play.id());
                seen.merge(s.play.kind() + (extra ? "+" : "") + way, 1, Integer::sum);
            }
        }
        for (String line : new String[]{"RUN1", "RUN-1", "PASS1", "PASS-1", "PUNT1", "PUNT-1", "FIELD_GOAL-1", "PASS+1", "PASS+-1"}) {
            assertTrue(seen.getOrDefault(line, 0) > 0, line + " " + seen);
        }
    }

    /** At a kickoff each team waits behind its own line. */
    @Test
    void atAKickoffEachWaitsBehindItsLine() {
        int kicks = 0;
        Frame f = new Frame();
        for (Scene s : ALL) {
            if (s.play.kind() != Kind.KICKOFF || s.play.text().contains("onside")) {
                continue;
            }
            kicks++;
            int way = s.play.offense().way();
            double line = way > 0 ? Math.max(60, s.play.x0() + 8) : Math.min(40, s.play.x0() - 8);
            s.show.at(s.show.snapAt(), f);
            for (int i = 0; i < Show.MEN; i++) {
                double over = (f.x[i] - line) * way;
                double reach = 1.35; // a helmet before a man who waits on his feet
                assertTrue(i < 11 == way > 0 ? over < -reach : over > 5 + reach, s.play.id() + " " + f.role[i] + " " + over);
            }
        }
        assertTrue(kicks > 5);
    }

    /** They come together only when the ball is gone, no quicker than men run, and in about a second. */
    @Test
    void theLinesMeetAfterTheSnap() {
        Frame f = new Frame();
        int met = 0;
        int all = 0;
        for (Scene s : ALL) {
            if (s.play.kind() != Kind.RUN && s.play.kind() != Kind.PASS) {
                continue;
            }
            all++;
            double first = 9;
            for (double t = 0; t < 1.5 && first > 8; t += STEP) {
                s.show.at(s.show.snapAt() + t, f);
                for (int i = 0; i < 11; i++) {
                    for (int j = 11; j < Show.MEN; j++) {
                        if (f.role[i].name().matches("GUARD|TACKLE|DEFENSIVE_.*") && f.role[j].name().matches("GUARD|TACKLE|DEFENSIVE_.*")
                                && Math.hypot(f.x[i] - f.x[j], f.z[i] - f.z[j]) < 2.2) {
                            first = Math.min(first, t);
                        }
                    }
                }
            }
            assertTrue(first > 0.2, s.play.id() + ": they meet after " + first);
            met += first < 1.2 ? 1 : 0;
        }
        assertTrue(met > all * 0.95, met + " of " + all);
    }
}
