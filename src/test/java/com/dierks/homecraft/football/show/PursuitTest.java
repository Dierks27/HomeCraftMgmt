package com.dierks.homecraft.football.show;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.show.Cue.What;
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
 * Around a man who gets away, as the owner wants it: whoever has him within reach tries to get him, nobody runs along with him,
 * and on a punt the two outside men are fought all the way down the field.
 */
class PursuitTest {

    private record Scene(Play play, Show show) {
    }

    private static final double STEP = 0.05;
    private static final List<Scene> GAMES = new ArrayList<>();

    @BeforeAll
    static void playThemAll() throws IOException {
        for (String name : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers")) {
            try (InputStream in = new GZIPInputStream(PursuitTest.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
                for (Play p : GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8)).plays()) {
                    if (p.kind().acted()) {
                        GAMES.add(new Scene(p, Choreographer.show(p, null)));
                    }
                }
            }
        }
        assertTrue(GAMES.size() > 400);
    }

    /** Both rules: within reach no longer than half a second without a try; beside or before him no longer than a second. */
    @Test
    void whoeverCouldHaveHimTriesAndNobodyRunsAlong() {
        int plays = 0;
        int bad = 0;
        List<String> which = new ArrayList<>();
        for (Scene s : GAMES) {
            Reach r = new Reach().watch(s.show);
            if (r.ran > 0) {
                plays++;
                bad += r.idle.isEmpty() ? 0 : 1;
                r.idle.forEach(i -> which.add(s.play.id() + " " + s.play.kind() + " " + i));
                for (Reach.Idle i : r.idle) {
                    assertTrue(i.time() < 2, s.play.id() + " " + i); // never for long
                }
            }
        }
        assertTrue(plays > 280, "plays with a run: " + plays);
        assertTrue(bad <= plays * 0.02, bad + " of " + plays + ": " + which);
    }

    /** As one sees it on the TV: nobody runs along beside him, at his heels or away before him, and only looks on. */
    @Test
    void nobodyEscortsHimOnTheTv() {
        int plays = 0;
        List<String> bad = new ArrayList<>();
        for (Scene s : GAMES) {
            Play p = s.play;
            boolean carried = switch (p.kind()) {
                case RUN, PASS, PUNT, KICKOFF, INTERCEPTION, FUMBLE -> true;
                default -> false;
            };
            double from = p.kind() == Kind.RUN || Double.isNaN(p.xc()) ? p.x0() : p.xc();
            if (carried && Math.abs(p.x1() - from) >= 12) {
                plays++;
                new Escort().watch(s.show).found.forEach(x -> bad.add(p.id() + " " + p.kind() + " " + x));
            }
        }
        for (Play p : longOnes()) {
            plays++;
            new Escort().watch(Choreographer.show(p, null)).found.forEach(x -> bad.add(p.id() + " " + x));
        }
        assertTrue(plays > 90, "long plays: " + plays);
        assertTrue(bad.size() <= plays * 0.03, bad.size() + " of " + plays + ": " + bad);
    }

    private static List<Play> longOnes() {
        List<Play> out = new ArrayList<>();
        for (int k = 0; k < 14; k++) {
            Side us = k % 2 == 0 ? Side.HOME : Side.AWAY;
            Side them = us.other();
            boolean td = k % 3 == 0;
            String text = td ? "Passer pass INTERCEPTED by Thief, TOUCHDOWN." : "Passer pass INTERCEPTED by Thief.";
            out.add(SomePlays.play("long-pick" + k, us, Kind.INTERCEPTION, 45, 48 + k, td ? 0 : 20 - k, k % 3 - 1, td ? them : Side.NONE, them,
                    true, false, false, td ? Extra.GOOD : Extra.NONE, text, "Passer", "Thief"));
            out.add(SomePlays.play("long-pass" + k, us, Kind.PASS, 25, 34 + k, td ? 100 : 70 + k, k % 3 - 1, td ? us : Side.NONE, Side.NONE,
                    false, false, false, td ? Extra.GOOD : Extra.NONE, "Passer pass short to End.", "Passer", "End"));
            out.add(SomePlays.play("long-run" + k, us, Kind.RUN, 25, SomePlays.NO, td ? 100 : 55 + 2 * k, k % 3 - 1, td ? us : Side.NONE, Side.NONE,
                    false, false, false, td ? Extra.GOOD : Extra.NONE, "Back right tackle.", "Back"));
            out.add(punt("long-punt" + k, us, 30, 78, td ? 0 : 52 - 2 * k, td));
            out.add(SomePlays.play("long-kick" + k, us, Kind.KICKOFF, 35, 97, td ? 0 : 60 - k, 0, td ? them : Side.NONE, them, false, false, false,
                    td ? Extra.GOOD : Extra.NONE, "Kicker kicks 62 yards. Returner for many yards.", "Kicker", "Returner"));
        }
        return out;
    }

    private static Play punt(String id, Side us, double from, double lands, double to, boolean td) {
        return SomePlays.play(id, us, Kind.PUNT, from, lands, to, 0, td ? us.other() : Side.NONE, us.other(), false, false, false, td ? Extra.GOOD : Extra.NONE,
                "Punter punts 48 yards. Returner for some yards" + (td ? ", TOUCHDOWN." : "."), "Punter", "Returner");
    }

    /** On a long way somebody goes for him and misses, and one can see it; and the rules hold there too. */
    @Test
    void whoGetsFarHasShakenSomebodyOff() {
        int missed = 0;
        int idle = 0;
        List<Play> plays = longOnes();
        for (Play p : plays) {
            Show s = Choreographer.show(p, null);
            assertEquals(List.of(), new Umpire().watch(p, s));
            Reach r = new Reach().watch(s);
            missed += r.misses.stream().anyMatch(m -> m.t() < s.overAt() - 0.5) ? 1 : 0;
            idle += r.idle.isEmpty() ? 0 : 1;
        }
        assertTrue(missed > plays.size() * 0.55, missed + " of " + plays.size());
        assertTrue(idle <= plays.size() * 0.08, idle + " of " + plays.size());
    }

    /**
     * The two outside men of a punt: the shorter the way back, the sooner one of them is there; on a long one both have somebody
     * on them. Each is fought at the line and again on the way.
     */
    @Test
    void theOutsideMenAreFoughtAllTheWayAndComeAsLateAsTheReturnIsLong() {
        double[] nearest = new double[4];
        double[] backs = {1, 7, 16, 45};
        int n = 16;
        for (int b = 0; b < backs.length; b++) {
            for (int k = 0; k < n; k++) {
                Show s = Choreographer.show(punt("gunners" + b + "-" + k, k % 2 == 0 ? Side.HOME : Side.AWAY, 30, 74, 74 - backs[b], false), null);
                double down = s.cues().stream().filter(c -> c.what() == What.CATCH).findFirst().orElseThrow().t();
                Frame f = new Frame();
                int fought = 0;
                int near = 0;
                int moments = 0;
                double least = 99;
                for (double t = s.snapAt() + 0.3; t < down; t += STEP) {
                    s.at(t, f);
                    for (int g = 0; g < Show.MEN; g++) {
                        if (f.role[g] == Role.GUNNER) {
                            fought += f.body[g] == Body.BLOCKING ? 1 : 0;
                            moments++;
                            for (int e = g < 11 ? 11 : 0, end = e + 11; e < end; e++) {
                                if (Math.hypot(f.x[e] - f.x[g], f.z[e] - f.z[g]) < 3.6) {
                                    near++;
                                    break;
                                }
                            }
                        }
                    }
                }
                s.at(down, f);
                for (int g = 0; g < Show.MEN; g++) {
                    least = f.role[g] == Role.GUNNER ? Math.min(least, Math.hypot(f.x[g] - f.ballX, f.z[g] - f.ballZ)) : least;
                }
                nearest[b] += least / n;
                assertTrue(fought * STEP > 0.3, "nobody holds them up: " + fought * STEP + " s, back " + backs[b]);
                assertTrue(near > moments * 0.75, "alone for most of the way: " + near + " of " + moments);
            }
        }
        assertTrue(nearest[0] < 7.5 && nearest[2] < 8 && nearest[3] > nearest[0] + 5, java.util.Arrays.toString(nearest));
    }

    /** The first seconds he has it: men of his own side find somebody to block. */
    @Test
    void hisOwnSideBlocksForHim() {
        int seen = 0;
        List<Play> plays = longOnes();
        for (Play p : plays) {
            Show s = Choreographer.show(p, null);
            Frame f = new Frame();
            boolean[] who = new boolean[Show.MEN];
            double has = s.cues().stream().filter(c -> c.what() == What.CATCH || c.what() == What.INTERCEPTION || c.what() == What.HANDOFF).findFirst().orElseThrow().t();
            for (double t = has + 0.3; t < Math.min(has + 4, s.overAt() - 0.3); t += STEP) {
                s.at(t, f);
                for (int i = 0; i < Show.MEN && f.holder >= 0; i++) {
                    who[i] |= i != f.holder && i / 11 == f.holder / 11 && f.body[i] == Body.BLOCKING;
                }
            }
            int blocks = 0;
            for (boolean b : who) {
                blocks += b ? 1 : 0;
            }
            seen += blocks >= 3 ? 1 : 0;
        }
        assertTrue(seen > plays.size() * 0.7, seen + " of " + plays.size());
    }
}
