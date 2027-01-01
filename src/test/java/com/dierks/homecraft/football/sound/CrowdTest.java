package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.sound.Evenings.Game;
import com.dierks.homecraft.football.sound.Evenings.Heard;
import com.dierks.homecraft.football.sound.Noise.What;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The house is for the home team, knows no more than one sees, and holds its breath when it matters. */
class CrowdTest {

    private static final List<Heard> EVENING = Evenings.whole(Evenings.evening(Evenings.NOON), Hank.Talk.NORMAL, Evenings.GAMES);

    private static boolean has(Heard h, What... any) {
        return h.noises().stream().anyMatch(n -> List.of(any).contains(n.what()));
    }

    @Test
    void theHouseIsForTheHomeTeam() {
        int home = 0;
        int away = 0;
        for (Heard h : EVENING) {
            if (h.play().td() == Side.HOME) {
                home++;
                assertTrue(has(h, What.ROAR, What.ROAR_CALL) && !has(h, What.GROAN), h.play().text());
            } else if (h.play().td() == Side.AWAY) {
                away++;
                assertTrue(has(h, What.GROAN) && !has(h, What.ROAR_CALL), h.play().text());
            }
        }
        assertTrue(home > 3 && away > 3);
    }

    /** With the gap at the roar's beginning when he calls it, and only then. */
    @Test
    void theRoarLeavesRoomForHisCall() {
        for (Heard h : EVENING) {
            boolean call = h.play().td() == Side.HOME && h.says().stream().anyMatch(s -> s.clip().kind() == Clip.Kind.TEAM || s.clip().kind() == Clip.Kind.TD_ANY);
            assertEquals(call, has(h, What.ROAR_CALL), h.play().text());
        }
    }

    /** They come up early enough, or softly: nothing at its loudest under "Touchdown, Bengals!". */
    @Test
    void hisCallIsNotDrowned() {
        int built = 0;
        for (Heard h : EVENING) {
            for (Noise n : h.noises()) {
                if (n.what() == What.BUILD && has(h, What.ROAR_CALL)) {
                    built++;
                    double before = Evenings.cue(h.show(), Cue.What.TOUCHDOWN) - n.t();
                    assertTrue(before > 2.59 && before < 4.11 && (before > 4.09 || n.loud() < 0.4 + 0.45 * (before - 2.6)), before + " " + n);
                }
            }
        }
        assertTrue(built > 0, "long home touchdowns " + built);
    }

    /** Stopped on fourth down late in a close game: as loud as an interception, and he waits for it. */
    @Test
    void theHouseRoarsForAStopThatMatters() {
        int roared = 0;
        int calm = 0;
        for (Heard h : EVENING) {
            Play p = h.play();
            if (p.offense() == Side.AWAY && Hank.downs(p)) {
                boolean matters = Crowd.stake(h.game().tape(), h.i()) >= Crowd.STAND;
                assertEquals(matters, has(h, What.ROAR), p.text());
                assertTrue(!matters || h.says().stream().allMatch(w -> w.at() >= h.show().overAt() + Hank.ROAR), h.says().toString());
                roared += matters ? 1 : 0;
                calm += matters ? 0 : 1;
            }
        }
        assertTrue(roared + calm > 0, roared + " " + calm);
    }

    @Test
    void nothingIsHeardBeforeItIsSeen() {
        for (Heard h : EVENING) {
            Show show = h.show();
            double line = Evenings.cue(show, Cue.What.TOUCHDOWN);
            double before = h.from();
            for (Noise n : h.noises()) {
                assertTrue(n.t() >= before, "in order, and none before it begins");
                before = n.t();
                assertTrue(n.loud() > 0 && n.loud() <= 1 && n.pitch() > 0.9 && n.pitch() < 1.1, n.toString());
                if (!h.play().kind().acted() || n.t() < show.snapAt()) {
                    continue;
                }
                switch (n.what()) {
                    case ROAR_CALL -> assertEquals(line, n.t(), 0.01);
                    case ROAR, GROAN, FEW, CLAP -> {
                        double told = h.play().td() != Side.NONE && !h.play().turnover() ? line : told(h);
                        assertTrue(n.t() >= told - 0.06, n + " before " + told + " in " + h.play().text());
                    }
                    case CATCH -> assertTrue(show.cues().stream().anyMatch(c -> (c.what() == Cue.What.CATCH || c.what() == Cue.What.FAIR_CATCH) && c.t() == n.t()));
                    case REF -> assertTrue(n.t() >= show.overAt());
                    default -> {
                    }
                }
            }
        }
    }

    /** From when on one knows how it went. */
    private static double told(Heard h) {
        double at = h.show().overAt();
        for (Cue c : h.show().cues()) {
            if (c.what() == Cue.What.INTERCEPTION || c.what() == Cue.What.RECOVERY || c.what() == Cue.What.GOOD || c.what() == Cue.What.NO_GOOD) {
                at = Math.min(at, c.t());
            }
        }
        return at;
    }

    /** Hushed for the home team's big ones, as loud as they can for the guests'. */
    @Test
    void aHushForTheHomeTeamAndNoiseForTheGuests() {
        int hushed = 0;
        int loud = 0;
        for (Heard h : EVENING) {
            if (!Crowd.big(h.game().tape(), h.i())) {
                continue;
            }
            double snap = h.show().snapAt();
            double calm = snap - Crowd.HUSH + 1e-6;
            if (h.play().offense() == Side.HOME) {
                hushed++;
                assertTrue(h.noises().stream().noneMatch(n -> n.t() < snap && n.end() - 1 > calm), h.noises() + " in " + h.play().text());
            } else {
                loud++;
                assertTrue(h.noises().stream().anyMatch(n -> n.what() == What.SWELL && n.t() > snap - 3.1 && n.t() < snap) || !h.says().isEmpty(), h.play().text());
            }
        }
        assertTrue(hushed > 4 && loud > 4, hushed + " " + loud);
    }

    /** A play that is shown again is not news. */
    @Test
    void everyRepeatIsSmaller() {
        for (Game g : Evenings.GAMES) {
            for (int i = 0; i < g.shows().size(); i++) {
                if (!Evenings.seen(g.play(i))) {
                    continue;
                }
                List<Noise> last = null;
                for (int round = 1; round <= 5; round++) {
                    List<Noise> now = Crowd.of(g.tape(), i, g.shows().get(i), List.of(), round, 0);
                    for (int k = 0; last != null && k < now.size(); k++) {
                        assertEquals(last.get(k).what(), now.get(k).what());
                        assertTrue(round == 5 ? now.get(k).loud() == last.get(k).loud() : now.get(k).loud() < last.get(k).loud());
                    }
                    last = now;
                }
            }
        }
    }

    @Test
    void nobodyShoutsOverHankAndNeverTooManyAtOnce() {
        for (Heard h : EVENING) {
            for (Hank.Say s : h.says()) {
                for (Noise n : h.noises()) {
                    boolean comesUp = switch (n.what()) {
                        case SWELL, BUILD, ROAR, FEW, OHH, CLAP -> true;
                        default -> false;
                    };
                    assertTrue(!comesUp || n.t() < s.at() - 0.39 || n.t() >= s.end(), n + " over " + s);
                }
            }
            for (Noise n : h.noises()) {
                assertTrue(h.noises().stream().filter(o -> o.t() <= n.t() && o.end() > n.t()).count() <= 6, h.play().text());
            }
        }
    }

    @Test
    void theLastWhistleAndTheBreaks() {
        for (Heard h : EVENING) {
            if (Hank.last(h.game().tape(), h.i()) && h.play().homeScore() > h.play().awayScore() && h.play().kind().acted()) {
                assertTrue(has(h, What.ROAR) || !h.says().isEmpty(), h.play().text());
            }
            if (h.play().kind() == Kind.PERIOD) {
                assertTrue(has(h, What.REF));
            }
            if (h.play().kind() == Kind.TIMEOUT) {
                long wave = h.noises().stream().filter(n -> n.what() == What.SWELL).count();
                assertTrue(wave == 3 || wave == 2 && !h.says().isEmpty(), "the wave, once he has said his thought: " + h.play().text());
            }
        }
        Play p = Evenings.GAMES.getFirst().play(0);
        assertTrue(Crowd.stake(Evenings.GAMES.getFirst().tape(), 0) > 0 && p.quarter() == 1);
    }
}
