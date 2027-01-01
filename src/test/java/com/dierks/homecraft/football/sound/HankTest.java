package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.sound.Clip.Kind;
import com.dierks.homecraft.football.sound.Evenings.Game;
import com.dierks.homecraft.football.sound.Evenings.Heard;
import com.dierks.homecraft.football.sound.Hank.Talk;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hank speaks seldom, never twice the same, and never of what one has not seen. */
class HankTest {

    /** These he always says, also right after another: touchdowns and turnovers, hello and goodbye. */
    private static final Set<Kind> ALWAYS = EnumSet.of(Kind.TEAM, Kind.TD_ANY, Kind.SIGN_ON, Kind.TD_BIG, Kind.PICK, Kind.FUMBLE, Kind.DOWNS, Kind.BLOCKED,
            Kind.SAFETY, Kind.FINAL, Kind.FINAL_CLOSE, Kind.FINAL_ROUT);
    private static final Set<Kind> GOODBYE = EnumSet.of(Kind.FINAL, Kind.FINAL_CLOSE, Kind.FINAL_ROUT);

    private static List<List<Heard>> evenings(Talk talk) {
        List<List<Heard>> out = new ArrayList<>();
        for (int k = 0; k < 12; k++) {
            List<Game> games = new ArrayList<>(Evenings.GAMES);
            Collections.shuffle(games, new Random(k));
            out.add(Evenings.whole(Evenings.evening(Evenings.NOON + k * 86_400_000L), talk, games));
        }
        return out;
    }

    @Test
    void heTakesBreathers() {
        Map<Talk, Double> often = new HashMap<>();
        for (Talk talk : Talk.values()) {
            int plays = 0;
            int spoken = 0;
            for (List<Heard> evening : evenings(talk)) {
                int quiet = 9;
                for (Heard h : evening) {
                    plays++;
                    spoken += h.says().isEmpty() ? 0 : 1;
                    if (quiet < (talk == Talk.MORE ? 1 : 2)) {
                        assertTrue(h.says().stream().allMatch(s -> ALWAYS.contains(s.clip().kind())), h.says() + " so soon");
                    }
                    assertTrue(h.says().size() <= 2);
                    quiet = h.says().isEmpty() ? quiet + 1 : 0;
                }
            }
            often.put(talk, (double) plays / spoken);
        }
        assertTrue(often.get(Talk.NORMAL) > 5 && often.get(Talk.NORMAL) < 9, often.toString());
        assertTrue(often.get(Talk.LESS) > often.get(Talk.NORMAL) * 1.2 && often.get(Talk.MORE) < often.get(Talk.NORMAL), often.toString());
    }

    /** What the owner asked for: big plays, the red zone, turnovers, a funny thought when it is quiet, and nothing else. */
    @Test
    void heSpeaksOnlyOnWhatIsWorthIt() {
        Map<Kind, Integer> n = new EnumMap<>(Kind.class);
        int missed = 0;
        for (List<Heard> evening : evenings(Talk.NORMAL)) {
            int quiet = 0;
            for (Heard h : evening) {
                Play p = h.play();
                double gain = Hank.gain(p);
                for (Hank.Say s : h.says()) {
                    n.merge(s.clip().kind(), 1, Integer::sum);
                    assertTrue(switch (s.clip().kind()) {
                        case SIGN_ON -> h == evening.getFirst();
                        case TEAM, TD_ANY -> p.td() != Play.Side.NONE;
                        case TD_BIG -> p.td() != Play.Side.NONE && gain >= 40;
                        case LONG -> gain >= 40;
                        case GAIN -> gain >= 15 && p.kind() != Play.Kind.KICKOFF;
                        case RED_ZONE -> Hank.redZone(h.game().tape(), h.i()) && p.td() == Play.Side.NONE;
                        case PICK -> p.kind() == Play.Kind.INTERCEPTION;
                        case FUMBLE, DOWNS -> p.turnover() || p.text().contains("downs");
                        case BLOCKED -> p.facts().blocked();
                        case SAFETY -> p.safety();
                        case DRY_ANY -> quiet >= 6 && (gain < 15 || p.kind() == Play.Kind.KICKOFF) && !p.turnover() && p.td() == Play.Side.NONE && p.kind() != Play.Kind.PERIOD;
                        case FINAL_CLOSE, FINAL, FINAL_ROUT -> Hank.last(h.game().tape(), h.i());
                    }, s + " in " + p.text());
                }
                boolean wanted = gain >= 15 && (p.kind() == Play.Kind.RUN || p.kind() == Play.Kind.PASS) || p.turnover();
                missed += wanted && h.says().isEmpty() && quiet >= 2 && !hurt(h) && !Hank.flagged(h.game().tape(), p) && evening.indexOf(h) < 200 ? 1 : 0; // later on the lines run out
                quiet = h.says().isEmpty() ? quiet + 1 : 0;
            }
        }
        assertTrue(n.keySet().containsAll(Set.of(Kind.TD_BIG, Kind.GAIN, Kind.RED_ZONE, Kind.PICK, Kind.FUMBLE, Kind.DOWNS, Kind.DRY_ANY)), n.toString());
        assertTrue(n.get(Kind.DRY_ANY) >= 24 && n.get(Kind.DRY_ANY) <= 12 * 25, n.toString());
        assertTrue(missed < 12, "big plays without a word after two quiet ones: " + missed);
    }

    private static boolean hurt(Heard h) {
        return h.play().facts().hurt() || h.i() > 0 && h.game().play(h.i() - 1).facts().hurt();
    }

    private static Play pass(double x0, double x1, String text) {
        return new Play("1", 1, "9:00", Play.Side.HOME, Play.Kind.PASS, x0, x0 + 5, x1, 1, 10, 0, false, Play.Side.NONE, false, false, Play.Side.NONE,
                Play.Extra.NONE, List.of(), text, 0, 0);
    }

    /** A flag on those who ran takes the yards back, or some of them: no word and no clapping for them. */
    @Test
    void aFlagThatCountsIsNothingToCheer() {
        Tape t = Evenings.GAMES.get(1).tape(); // the Titans at the Bengals
        String said = "Burrow pass short right to Chase to the TEN 9 for 20 yards. ";
        for (String flag : List.of("", "Penalty on the Bengals (Ford): offensive holding, declined.", "Penalty on the Titans (Gray): defensive holding, 5 yards.",
                "Penalty on the Bengals (Ford): offensive holding, offsetting. Penalty on the Titans (Gray): illegal contact, offsetting.")) {
            assertFalse(Hank.flagged(t, pass(71, 91, said + flag)), flag);
        }
        for (String flag : List.of("Penalty on the Bengals (Ford): offensive holding, 10 yards.", "Penalty on the Bengals: taunting, 15 yards.",
                "Penalty on the Titans (Gray): illegal contact, declined. Penalty on the Bengals (Ford): offensive holding, 10 yards.")) {
            assertTrue(Hank.flagged(t, pass(71, 91, said + flag)), flag);
        }
        int flagged = 0;
        for (List<Heard> evening : evenings(Talk.MORE)) {
            for (Heard h : evening) {
                if (Hank.flagged(h.game().tape(), h.play())) {
                    flagged++;
                    assertTrue(h.says().stream().noneMatch(s -> Set.of(Kind.RED_ZONE, Kind.GAIN, Kind.LONG, Kind.DRY_ANY).contains(s.clip().kind())), h.play().text());
                }
            }
        }
        assertTrue(flagged > 12, "flags " + flagged);
    }

    /** Once a drive, and only the play that brings them there. */
    @Test
    void theRedZoneIsReachedOnceADrive() {
        int n = 0;
        for (Game g : Evenings.GAMES) {
            int before = -1;
            for (int i = 0; i < g.shows().size(); i++) {
                if (!Hank.redZone(g.tape(), i)) {
                    continue;
                }
                Play p = g.play(i);
                double to = p.offense() == Play.Side.HOME ? 100 - p.x1() : p.x1();
                assertTrue(to < 20 && Math.abs(p.x1() - p.x0()) > 0, p.text());
                if (before >= 0) {
                    boolean other = false;
                    for (int j = before; j <= i; j++) {
                        other |= g.play(j).offense() != p.offense() || !Set.of(Play.Kind.RUN, Play.Kind.PASS, Play.Kind.INCOMPLETE).contains(g.play(j).kind());
                    }
                    assertTrue(other, "twice in one drive: " + p.text());
                }
                before = i;
                n++;
            }
        }
        assertTrue(n >= 12 && n <= 40, "into the red zone " + n);
    }

    @Test
    void oneGoodbyeAGame() {
        for (List<Heard> evening : evenings(Talk.NORMAL)) {
            Map<String, Long> n = evening.stream().filter(h -> h.says().stream().anyMatch(s -> GOODBYE.contains(s.clip().kind())))
                    .collect(Collectors.groupingBy(h -> h.game().tape().gameId(), Collectors.counting()));
            assertTrue(n.size() >= 2 && n.values().stream().allMatch(k -> k == 1), n.toString());
        }
    }

    @Test
    void nothingButTheShortCallsTwiceInAnEvening() {
        for (List<Heard> evening : evenings(Talk.MORE)) {
            Map<String, Integer> when = new HashMap<>();
            for (int i = 0; i < evening.size(); i++) {
                for (Hank.Say s : evening.get(i).says()) {
                    Integer before = when.put(s.clip().id(), i);
                    if (before != null) {
                        assertTrue(switch (s.clip().kind()) {
                            case TEAM -> true;
                            case TD_ANY -> i - before >= 100;
                            default -> false;
                        }, s.clip().id());
                        assertTrue(i - before > 8, s.clip().id() + " after " + (i - before));
                    }
                }
            }
        }
    }

    @Test
    void neverOverTheSnapNeverTooEarlyNeverTwoAtOnce() {
        for (Talk talk : Talk.values()) {
            for (Heard h : evenings(talk).get(0)) {
                double free = h.from();
                for (Hank.Say s : h.says()) {
                    assertTrue(s.at() >= free, "over himself: " + h.play().text());
                    free = s.end() + 0.29;
                    if (!h.play().kind().acted()) {
                        continue;
                    }
                    Kind k = s.clip().kind();
                    if (s.at() < h.show().snapAt()) {
                        assertTrue(s.end() <= h.show().snapAt() - 0.59, "over the snap: " + s);
                        assertEquals(Kind.SIGN_ON, k);
                    } else if (k == Kind.TEAM || k == Kind.TD_ANY) {
                        assertEquals(Evenings.cue(h.show(), Cue.What.TOUCHDOWN) + 0.15, s.at(), 1e-9);
                    } else if (k == Kind.TD_BIG) {
                        double line = Evenings.cue(h.show(), Cue.What.TOUCHDOWN);
                        double snap = h.show().cues().stream().filter(c -> c.what() == Cue.What.SNAP && c.t() > line).mapToDouble(Cue::t).findFirst().orElse(1000);
                        assertTrue(s.speaks() > line + 3.5 && s.speaks() < line + 4.5 && s.end() < snap + 0.01, "before they kick, and nothing after it: " + s);
                    } else {
                        assertTrue(s.at() >= Hank.over(h.show()) + 0.69, "before one has seen it: " + s + " in " + h.play().text());
                    }
                }
            }
        }
    }

    @Test
    void theRightTeamIsCalled() {
        int called = 0;
        int all = 0;
        for (Heard h : evenings(Talk.NORMAL).get(0)) {
            if (h.play().td() == Play.Side.NONE) {
                assertTrue(h.says().stream().noneMatch(s -> s.clip().kind() == Kind.TEAM || s.clip().kind() == Kind.TD_ANY || s.clip().kind() == Kind.TD_BIG));
                continue;
            }
            all++;
            called += h.says().isEmpty() ? 0 : 1;
            for (Hank.Say s : h.says()) {
                assertTrue(s.clip().kind() != Kind.TEAM || s.clip().words().contains(h.game().tape().team(h.play().td()).name()), s + " " + h.play().text());
            }
        }
        assertTrue(called >= all - 1 && all > 8, called + " of " + all);
    }

    /** Somebody lies on the grass: a touchdown is still called, but nothing else is said, in the next play neither. */
    @Test
    void nobodyJokesWhenSomebodyIsHurt() {
        int hurt = 0;
        for (Heard h : evenings(Talk.MORE).get(0)) {
            if (hurt(h)) {
                hurt++;
                assertTrue(h.says().stream().allMatch(s -> EnumSet.of(Kind.TEAM, Kind.TD_ANY, Kind.SIGN_ON).contains(s.clip().kind())),
                        h.says() + " in " + h.play().text());
            }
        }
        assertTrue(hurt > 3, "somebody was hurt in these games");
    }

    @Test
    void theWhistleIsForTheBigOnesOnly() {
        int last = -100;
        int n = 0;
        for (List<Heard> evening : evenings(Talk.NORMAL)) {
            last = -100;
            for (int i = 0; i < evening.size(); i++) {
                for (Hank.Say s : evening.get(i).says()) {
                    if (s.whistle()) {
                        assertTrue(s.clip().kind() == Kind.TD_BIG || s.clip().kind() == Kind.LONG);
                        assertTrue(Hank.gain(evening.get(i).play()) >= 40);
                        assertTrue(i - last >= 12);
                        assertEquals(s.at() + Hank.WHISTLE, s.speaks());
                        last = i;
                        n++;
                    }
                }
            }
        }
        assertTrue(n > 12, "whistles " + n);
    }

    @Test
    void theSignOnComesOnceAndAPlayOfTonightIsNotToldAgain() {
        Evening e = Evenings.evening(Evenings.NOON);
        Game g = Evenings.GAMES.getFirst();
        Heard first = Evenings.watch(e, Talk.NORMAL, g, 0);
        assertEquals("sign_on_1", first.says().getFirst().clip().id(), "the one they love");
        assertTrue(first.from() <= first.says().getFirst().at() - 0.39);
        assertEquals(List.of(), Evenings.watch(e, Talk.NORMAL, g, 0).says());
        assertFalse(Evenings.whole(e, Talk.NORMAL, List.of(g)).stream().flatMap(h -> h.says().stream()).anyMatch(s -> s.clip().kind() == Kind.SIGN_ON));
        e.watched(Evenings.NOON + Evening.APART + 1);
        Clip second = Evenings.watch(e, Talk.NORMAL, g, 0).says().getFirst().clip();
        assertTrue(second.kind() == Kind.SIGN_ON && !second.id().equals("sign_on_1"), second.id());
    }

    /** He was not heard: then he still has to say good evening. */
    @Test
    void aSignOnThatWasNeverSentIsKept() {
        Evening e = Evenings.evening(Evenings.NOON);
        Game g = Evenings.GAMES.getFirst();
        assertEquals(1, Evenings.HANK.says(e, Talk.NORMAL, g.tape(), 0, g.shows().getFirst(), 0).size());
        assertEquals(Kind.SIGN_ON, Evenings.watch(e, Talk.NORMAL, g, 1).says().getFirst().clip().kind());
    }

    /** What he says to the play before may not run into the next one's snap, nor into his own next word. */
    @Test
    void aShowingBeginsEarlierWhenHeIsStillTalking() {
        Game g = Evenings.GAMES.getFirst();
        double snap = g.shows().get(5).snapAt();
        assertEquals(2, Hank.begins(2, List.of(), g.shows().get(5), 0));
        assertEquals(snap - 4 - Hank.BREATH, Hank.begins(snap - 3, List.of(), g.shows().get(5), 4));
        Hank.Say big = new Hank.Say(new Clip("x", Kind.SIGN_ON, "x", 2), snap - 3, false);
        assertEquals(snap - 3 - 2 - Hank.BREATH, Hank.begins(snap - 4, List.of(big), g.shows().get(5), 2));
    }

    /** One line only: when the lines for something are used up he is quiet. */
    @Test
    void withoutLinesHeIsQuiet() {
        Hank mute = new Hank(List.of());
        for (Game g : Evenings.GAMES) {
            Evening e = Evenings.evening(1);
            for (int i = 0; i < g.shows().size(); i++) {
                assertEquals(List.of(), mute.says(e, Talk.MORE, g.tape(), i, g.shows().get(i), 0));
            }
        }
    }
}
