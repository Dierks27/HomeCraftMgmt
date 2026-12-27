package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tape of three whole real games, and the hard sentences one by one (all of them real, from games of the 2026 season,
 * unless a test says otherwise).
 */
class FootballTapeTest {

    // ---- whole games ----

    @Test
    void lastScoreIsTheFinalScore() {
        String[] names = {"Cardinals", "Bengals", "Panthers"};
        int[][] ends = {{39, 38}, {43, 36}, {13, 43}};
        for (int i = 0; i < 3; i++) {
            Tape t = GameReader.game(FootballFiles.read(FootballFiles.GAMES.get(i)));
            Play last = t.plays().getLast();
            assertEquals(names[i], t.home().name());
            assertEquals(ends[i][0], last.homeScore());
            assertEquals(ends[i][1], last.awayScore());
            assertEquals(t.homeScore(), last.homeScore());
            assertEquals(t.awayScore(), last.awayScore());
            assertEquals(Tape.State.OVER, t.state());
            assertEquals(Kind.END, last.kind());
            assertEquals(i == 1, t.plays().stream().anyMatch(p -> p.quarter() == 5));
        }
    }

    @Test
    void everyPointHasItsPlay() {
        for (String g : FootballFiles.GAMES) {
            Tape t = GameReader.game(FootballFiles.read(g));
            int h = 0;
            int a = 0;
            for (Play p : t.plays()) {
                int up = p.homeScore() - h;
                int down = p.awayScore() - a;
                assertTrue(up >= 0 && down >= 0, "blinks: " + p);
                h = p.homeScore();
                a = p.awayScore();
                int points = p.td() != Side.NONE ? 6 + (p.xp() == Extra.GOOD ? 1 : p.xp() == Extra.TWO ? 2 : 0)
                        : p.kind() == Kind.FIELD_GOAL && p.good() ? 3 : p.safety() || p.text().contains("run the try back") ? 2 : 0;
                assertEquals(points, Math.max(up, down), p::toString);
                if (p.td() != Side.NONE) {
                    assertEquals(p.td() == Side.HOME ? up : down, points, p::toString);
                    assertTrue(p.td() == Side.HOME ? p.x1() > 100 : p.x1() < 0, "wrong end zone: " + p);
                }
            }
        }
    }

    @Test
    void everyPlayFitsTheNext() {
        for (String g : FootballFiles.GAMES) {
            List<Play> ps = GameReader.game(FootballFiles.read(g)).plays();
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < ps.size(); i++) {
                Play p = ps.get(i);
                assertTrue(ids.add(p.id()));
                assertFalse(p.text().isBlank());
                if (!p.kind().acted()) {
                    continue;
                }
                assertNotEquals(Side.NONE, p.offense(), p::toString);
                assertTrue(p.x0() >= 0 && p.x0() <= 100 && p.x1() >= -10 && p.x1() <= 110, p::toString);
                if (p.kind() == Kind.PASS) {
                    assertTrue((p.x1() - p.xc()) * p.offense().way() >= 0, "caught past the end of the gain: " + p);
                }
                if (p.td() != Side.NONE || p.safety() || p.text().contains("enalty") || p.text().contains("ouchback") || p.kind() == Kind.FIELD_GOAL) {
                    continue;
                }
                for (int j = i + 1; j < ps.size(); j++) {
                    Play n = ps.get(j);
                    if (n.kind() == Kind.TIMEOUT || n.kind() == Kind.PERIOD && n.text().startsWith("End of quarter") && !n.text().contains("Overtime")) {
                        continue;
                    }
                    if (n.down() > 0) {
                        assertEquals(n.x0(), p.x1(), 2.01, () -> p + "\n" + n);
                    }
                    break;
                }
            }
        }
    }

    @Test
    void onlyTheOddTryIsANote() {
        assertEquals(0, notes(FootballFiles.CLOSE));
        assertEquals(0, notes(FootballFiles.OVERTIME));
        assertEquals(1, notes(FootballFiles.ODD)); // "Zyon McCollum Defensive PAT Conversion"
    }

    private static long notes(String game) {
        return GameReader.game(FootballFiles.read(game)).plays().stream().filter(p -> p.kind() == Kind.NOTE).count();
    }

    @Test
    void theDriveInBothListsIsTakenOnceAndNewest() {
        JsonObject root = FootballFiles.until(FootballFiles.CLOSE, 30, "in");
        String twice = root.toString();
        Tape t = GameReader.game(twice);
        assertEquals(t.plays().size(), t.plays().stream().map(Play::id).distinct().count());
        // the copy changed last wins, whichever list it is in
        JsonObject last = FootballFiles.rows(root).getLast();
        String id = last.get("id").getAsString();
        String was = "\"modified\":" + last.get("modified");
        int first = twice.indexOf("\"id\":\"" + id + "\"");
        String older = twice.substring(0, first) + twice.substring(first).replaceFirst(java.util.regex.Pattern.quote(was), "\"modified\":\"2020-01-01T00:00Z\"")
                .replaceFirst("\"text\":\"", "\"text\":\"OLD ");
        assertEquals(t, GameReader.game(older));
    }

    @Test
    void answersThatAreNoGame() {
        assertThrows(IllegalArgumentException.class, () -> GameReader.game("<html>busy</html>"));
        assertThrows(IllegalArgumentException.class, () -> GameReader.game("{}"));
        assertThrows(IllegalArgumentException.class, () -> GameReader.game(null));
        assertThrows(IllegalArgumentException.class, () -> GameReader.games("{}"));
    }

    @Test
    void oneStrangeRowDoesNotBreakTheRest() {
        JsonObject root = FootballFiles.until(FootballFiles.CLOSE, 30, "in");
        List<JsonObject> rows = FootballFiles.rows(root);
        int n = GameReader.game(root.toString()).plays().size();
        rows.get(3).addProperty("text", "Something nobody ever wrote before");
        rows.get(4).add("start", null);
        rows.get(5).addProperty("clock", 7);
        rows.get(6).remove("text");
        rows.get(7).addProperty("text", "J.Allen kicks 99999999999999 yards from XX 35 to QQ 3");
        Tape t = GameReader.game(root.toString());
        assertEquals(n, t.plays().size());
        assertEquals(Kind.NOTE, t.plays().get(3).kind());
        assertEquals("Something nobody ever wrote before", t.plays().get(3).text());
    }

    @Test
    void theList() {
        List<Game> games = GameReader.games(FootballFiles.read("scoreboard"));
        assertEquals(16, games.size());
        Game g = games.getFirst();
        assertEquals("401873145", g.id());
        assertEquals("Bengals at Colts", g.title());
        assertEquals(Tape.State.ON, g.state());
        assertEquals(0x003B75, g.home().colour());
        assertEquals(Tape.State.BEFORE, games.get(1).state());
        assertEquals(java.time.Instant.parse("2026-12-27T01:00:00Z").toEpochMilli(), games.get(1).kickoff());
        assertTrue(games.stream().anyMatch(x -> x.state() == Tape.State.OVER));
    }

    // ---- scores ----

    @Test
    void aScoreThatBlinksIsHeld() {
        assertArrayEquals(new int[]{0, 7, 7, 7}, TapeMaker.steady(new int[]{0, 7, 0, 7}, 7));
        assertArrayEquals(new int[]{0, 7, 7}, TapeMaker.steady(new int[]{0, 7, 0}, 7)); // the newest row, the page knows
        assertArrayEquals(new int[]{0, 0, 0}, TapeMaker.steady(new int[]{0, 7, 0}, 0)); // taken back for good
        assertArrayEquals(new int[0], TapeMaker.steady(new int[0], 0));
    }

    // ---- sentences: Colts at home (toward 100), Bengals away ----

    private static final Team COLTS = new Team("11", "IND", "Colts", "Indianapolis Colts", 0, 0);
    private static final Team TEXANS = new Team("34", "HOU", "Texans", "Houston Texans", 0, 0);

    private static TapeMaker.Row row(int type, Side ball, int at, int down, int togo, String text, int home, int away) {
        return new TapeMaker.Row("id" + text.hashCode(), type, "", text, 2, "5:00", home, away, down, togo, at, ball == Side.HOME ? "11" : "34",
                -1, -1, "", text.contains("TOUCHDOWN") && !text.contains("NULLIFIED") ? "touchdown" : "");
    }

    private static Play one(int type, Side ball, int at, int down, int togo, String text, int home, int away) {
        return TapeMaker.make(COLTS, TEXANS, List.of(row(type, ball, at, down, togo, text, home, away)), home, away).getFirst();
    }

    @Test
    void afterReversedOnlyTheRestCounts() {
        Play p = one(3, Side.HOME, 40, 1, 10, "(Shotgun) A.Richardson sacked at IND 33 for -7 yards (M.Murphy). FUMBLES (M.Murphy), RECOVERED by HST-M.Murphy"
                + " at IND 33. M.Murphy to IND 1 for 32 yards (A.Dulin). The Replay Official reviewed the fumble ruling, and the play was REVERSED."
                + " (Shotgun) A.Richardson pass incomplete short left to A.Dulin (M.Murphy) [J.Allen].", 0, 0);
        assertEquals(Kind.INCOMPLETE, p.kind());
        assertEquals(List.of("Richardson", "Dulin"), p.who());
        assertEquals(-1, p.side());
        assertFalse(p.turnover());
        assertEquals("(Shotgun) Richardson pass incomplete short left to Dulin, broken up by Murphy. (The call was changed after a review.)", p.text());
    }

    @Test
    void aTryThatWasReversedLeavesTheTouchdown() { // put together from two real sentences
        Play p = one(67, Side.HOME, 90, 1, 10, "A.Richardson pass short left to A.Dulin for 10 yards, TOUCHDOWN. TWO-POINT CONVERSION ATTEMPT. A.Richardson pass"
                + " to T.Warren is incomplete. ATTEMPT FAILS. The Replay Official reviewed the pass completion ruling, and the play was REVERSED."
                + " TWO-POINT CONVERSION ATTEMPT. A.Richardson pass to T.Warren is complete. ATTEMPT SUCCEEDS.", 8, 0);
        assertEquals(Side.HOME, p.td());
        assertEquals(Extra.TWO, p.xp());
        assertEquals(List.of("Richardson", "Dulin"), p.who());
        assertTrue(p.text().endsWith("TOUCHDOWN. (The call was changed after a review.) Two-point try by a pass: good!"), p.text());
    }

    @Test
    void otherSpellingsOfATeam() {
        Play p = one(80, Side.AWAY, 66, 3, 12, "(Shotgun) C.Stroud sacked at HST 29 for -5 yards (G.Rousseau). FUMBLES (G.Rousseau) [G.Rousseau], RECOVERED by"
                + " IND-E.Oliver at HST 32.", 0, 0);
        assertEquals(Kind.FUMBLE, p.kind());
        assertEquals(71, p.xc());
        assertEquals(68, p.x1());
        assertEquals(Side.HOME, p.recovered());
        assertTrue(p.turnover());
        assertEquals(List.of("Stroud", "Oliver"), p.who());
        assertEquals("(Shotgun) Stroud sacked by Rousseau at the HOU 29 for a loss of 5. Fumbles, recovered by the Colts' Oliver at the HOU 32.", p.text());
        for (String[] s : new String[][]{{"HST", "HOU"}, {"BLT", "BAL"}, {"CLV", "CLE"}, {"ARZ", "ARI"}, {"LA", "LAR"}, {"WAS", "WSH"}, {"KC", "KC"}}) {
            assertEquals(s[1], Team.code(s[0]));
        }
    }

    @Test
    void aBallCaughtThenLostNamesAllThree() {
        Play p = one(29, Side.AWAY, 77, 2, 7, "(Shotgun) C.Williams pass short right to L.Burden to HST 30 for 7 yards (D.Lloyd, B.Okereke). FUMBLES (B.Okereke),"
                + " touched at HST 33, RECOVERED by IND-W.Lee at HST 42.", 0, 0);
        assertEquals(Kind.FUMBLE, p.kind());
        assertEquals(List.of("Williams", "Burden", "Lee"), p.who());
        assertEquals(70, p.xc());
        assertEquals(58, p.x1());
        assertEquals(1, p.side());
    }

    @Test
    void aDroppedSnapFollowedByAPassIsAPass() {
        Play p = one(9, Side.HOME, 44, 1, 10, "D.Maye to IND 43 for -1 yards. FUMBLES, and recovers at IND 43. D.Maye pass short left to H.Henry pushed ob at"
                + " HST 36 for 20 yards (C.Gardner-Johnson).", 0, 0);
        assertEquals(Kind.PASS, p.kind());
        assertEquals(64, p.x1());
        assertEquals(List.of("Maye", "Henry"), p.who());
    }

    @Test
    void whoGotTheMuffedPunt() {
        Play p = one(30, Side.AWAY, 70, 4, 5, "T.Taylor punts 48 yards to IND 22, Center-B.Gardner. Ji.Horn MUFFS catch, RECOVERED by HST-K.Davis at IND 28.", 0, 0);
        assertEquals(Kind.PUNT, p.kind());
        assertEquals(Side.AWAY, p.offense());
        assertEquals(Side.AWAY, p.recovered());
        assertTrue(p.turnover());
        assertEquals(List.of("Taylor", "Horn", "Davis"), p.who());
        assertEquals(22, p.xc());
        assertEquals(28, p.x1());
        Play own = one(52, Side.AWAY, 57, 4, 5, "D.Whelan punts 60 yards to IND 8, Center-M.Orzech. I.Williams MUFFS catch, recovered by IND-Q.Stiggers at IND 2."
                + " Q.Stiggers to IND 5 for 3 yards (J.Sturdivant; T.Hopper).", 0, 0);
        assertEquals(Side.HOME, own.recovered());
        assertFalse(own.turnover());
        assertEquals(5, own.x1());
    }

    @Test
    void kicksThatAreBlocked() {
        Play p = one(18, Side.HOME, 77, 4, 3, "R.Patterson 41 yard field goal is BLOCKED (D.Robinson), Center-N.Moore, Holder-R.Eckley, RECOVERED by HST-T.Smith"
                + " at HST 32. T.Smith to HST 35 for 3 yards (E.Burke; R.Eckley).", 0, 0);
        assertEquals(Kind.FIELD_GOAL, p.kind());
        assertFalse(p.good());
        assertEquals(Side.AWAY, p.recovered());
        assertEquals(65, p.x1());
        Play back = one(17, Side.HOME, 47, 4, 15, "J.Stout punt is BLOCKED by I.Charles, Center-B.Mann, RECOVERED by HST-I.Charles at IND 32. I.Charles pushed ob at"
                + " IND 29 for 3 yards (T.Nubin).", 0, 0);
        assertEquals(Kind.PUNT, back.kind());
        assertTrue(Double.isNaN(back.xc()));
        assertEquals(29, back.x1());
        assertEquals(List.of("Stout", "Charles"), back.who());
        assertEquals("Stout punt is BLOCKED by Charles, recovered by the Texans' Charles at the IND 32. Charles goes to the IND 29 for 3 yards, out of bounds.", back.text());
        // the same one, had he run on
        Play punt = one(37, Side.HOME, 47, 4, 15, "J.Stout punt is BLOCKED by I.Charles, Center-B.Mann, RECOVERED by HST-I.Charles at IND 32. I.Charles for 32 yards, TOUCHDOWN.", 0, 6);
        assertEquals(Kind.PUNT, punt.kind());
        assertEquals(Side.AWAY, punt.td());
        assertEquals(Side.AWAY, punt.recovered());
        assertTrue(punt.x1() < 0);
        Play free = one(60, Side.HOME, 39, 0, 0, "W.Reichard 71 yard fair catch free kick field goal is No Good, Short, Holder-B.Thorson.", 0, 0);
        assertEquals(Kind.FIELD_GOAL, free.kind());
        assertFalse(free.good());
    }

    @Test
    void kickoffs() {
        Play back = one(53, Side.HOME, 35, 0, 0, "S.Shrader kicks 65 yards from IND 35 to landing zone to end zone, Touchback to the HST 20.", 0, 0);
        assertTrue(back.xc() > 100 && back.x1() == back.xc());
        assertEquals(Side.AWAY, back.recovered());
        assertEquals(0, back.down());
        assertEquals("Shrader kicks 65 yards from the IND 35 into the end zone, touchback to the HOU 20.", back.text());
        Play deep = one(53, Side.HOME, 35, 0, 0, "S.Shrader kicks 66 yards from IND 35 to HST -1. D.Meyers to HST 26 for 27 yards (W.Weeks).", 0, 0);
        assertEquals(101, deep.xc());
        assertEquals(74, deep.x1());
        assertEquals(List.of("Shrader", "Meyers"), deep.who());
        Play side = one(53, Side.HOME, 35, 0, 0, "D.Carlson kicks onside 9 yards from IND 35 to IND 44. A.Mitchell (didn't try to advance) to IND 42 for 2 yards.", 0, 0);
        assertEquals(44, side.xc());
        assertEquals(42, side.x1());
        assertTrue(side.text().contains("onside"));
        assertFalse(side.turnover());
        Play lost = one(53, Side.HOME, 30, 0, 0, "R.Fitzgerald kicks 66 yards from IND 30 to HST 4. M.Corley to HST 27 for 23 yards (M.Njongmeta). FUMBLES (M.Njongmeta),"
                + " RECOVERED by IND-T.Incoom at HST 30.", 0, 0);
        assertEquals(Side.HOME, lost.recovered());
        assertTrue(lost.turnover());
        assertEquals(70, lost.x1());
    }

    @Test
    void flags() {
        Play off = one(8, Side.HOME, 35, 3, 4, "(Shotgun) A.Richardson pass short right to L.Treadwell to IND 44 for 9 yards (B.Carter). PENALTY on IND-J.Travis,"
                + " Illegal Formation, 5 yards, enforced at IND 35 - No Play.", 0, 0);
        assertEquals(Kind.PENALTY, off.kind());
        assertEquals("Penalty on the Colts (Travis): illegal formation, 5 yards. No play.", off.text());
        Play stands = one(5, Side.HOME, 54, 2, 4, "(Shotgun) S.McGowan right tackle to HST 42 for 4 yards (B.Mafe; D.Hill). PENALTY on HST-B.Mafe, Face Mask, 15 yards,"
                + " enforced at HST 42.", 0, 0);
        assertEquals(Kind.RUN, stands.kind());
        assertEquals(58, stands.x1()); // stopped there; the fifteen yards are walked afterwards
        assertEquals("(Shotgun) McGowan runs right tackle to the HOU 42 for 4 yards. Penalty on the Texans (Mafe): face mask, 15 yards.", stands.text());
        Play gone = one(5, Side.HOME, 90, 2, 6, "D.Henry left guard for 10 yards, TOUCHDOWN NULLIFIED by Penalty.PENALTY on IND-R.Stanley, Offensive Holding, 10 yards,"
                + " enforced at HST 4.", 0, 0);
        assertEquals(Side.NONE, gone.td());
        assertEquals(96, gone.x1());
        Play late = one(68, Side.HOME, 99, 1, 1, "K.Cousins up the middle for 1 yard, TOUCHDOWN.Penalty on HST-K.Enagbare, Defensive Offside, declined. M.Gay extra point"
                + " is GOOD, Center-A.Ward, Holder-A.Cole.", 7, 0);
        assertEquals(Side.HOME, late.td());
        assertEquals(Extra.GOOD, late.xp());
        assertEquals("Cousins runs up the middle for 1 yard, TOUCHDOWN. Penalty on the Texans (Enagbare): defensive offside, declined. The extra point is good.",
                late.text());
    }

    /** After it the feed has no down, and says 0 for where the ball is. */
    @Test
    void aFlagOnAnExtraPointIsAFewYardsAndNotTheWholeField() {
        Play p = TapeMaker.make(COLTS, TEXANS, List.of(new TapeMaker.Row("9", 8, "Penalty", "PENALTY on HST, Defensive Too Many Men on Field, 1 yard, enforced at HST 15 - No Play.",
                1, "2:09", 6, 0, 0, 0, 85, "11", -1, 0, "11", "")), 6, 0).getFirst();
        assertEquals(Kind.PENALTY, p.kind());
        assertEquals(86, p.x1());
        assertEquals("Penalty on the Texans: defensive too many men on field, 1 yard. No play.", p.text());
    }

    @Test
    void aRunoffLeavesNoWordBehind() {
        for (String how : List.of(".", " avoided.", " declined.")) {
            Play p = one(3, Side.HOME, 20, 2, 10, "(Shotgun) B.Purdy pass incomplete short left. 10-second runoff" + how, 0, 0);
            assertEquals("(Shotgun) Purdy pass incomplete short left.", p.text());
        }
    }

    @Test
    void theTryThatIsRunBack() {
        Play p = one(67, Side.HOME, 95, 3, 5, "(Shotgun) B.Mayfield pass short left to T.Hurst for 5 yards, TOUCHDOWN. C.McLaughlin extra point is Blocked (E.Burke),"
                + " Center-E.Deckers, Holder-R.Dixon. DEFENSIVE TWO-POINT ATTEMPT. E.Burke recovered the blocked kick. ATTEMPT SUCCEEDS.", 6, 2);
        assertEquals(Side.HOME, p.td());
        assertEquals(Extra.MISS, p.xp());
        assertEquals("(Shotgun) Mayfield pass short left to Hurst for 5 yards, TOUCHDOWN. The extra point is no good. The Texans run the try back the other way:"
                + " 2 points!", p.text());
    }

    @Test
    void aTryInItsOwnRowJoinsTheTouchdown() {
        TapeMaker.Row td = row(68, Side.HOME, 99, 1, 1, "J.Taylor left guard for 1 yard, TOUCHDOWN.", 6, 0);
        TapeMaker.Row kick = row(61, Side.HOME, 85, 0, 0, "S.Shrader extra point is GOOD, Center-L.Rhodes, Holder-R.Sanchez.", 7, 0);
        List<Play> ps = TapeMaker.make(COLTS, TEXANS, List.of(td, kick), 7, 0);
        assertEquals(1, ps.size());
        assertEquals(Extra.GOOD, ps.getFirst().xp());
        assertEquals(7, ps.getFirst().homeScore());
    }

    @Test
    void theShortWordsOnAScore() {
        TapeMaker.Row r = row(9, Side.AWAY, 13, 1, 10, "Eric Saubert 13 Yd pass from Sam Darnold (Jason Myers Kick)", 0, 7);
        Play p = TapeMaker.make(COLTS, TEXANS, List.of(r), 0, 7).getFirst();
        assertEquals(Kind.PASS, p.kind());
        assertEquals(Side.AWAY, p.td());
        assertEquals(Extra.GOOD, p.xp());
        assertEquals(List.of("Darnold", "Saubert"), p.who());
        Play missed = TapeMaker.make(COLTS, TEXANS, List.of(row(67, Side.HOME, 50, 2, 10, "Darren Waller 50 Yd pass from Bryce Young (Ryan Fitzgerald PAT blocked)",
                6, 0)), 6, 0).getFirst();
        assertEquals(Extra.MISS, missed.xp());
        Play safety = TapeMaker.make(COLTS, TEXANS, List.of(row(20, Side.AWAY, 97, 2, 12, "Demetrius Knight Jr. Safety", 2, 0)), 2, 0).getFirst();
        assertTrue(safety.safety());
        assertEquals("SAFETY (Knight).", safety.text());
        assertEquals(Kind.SACK, safety.kind());
        assertTrue(safety.x1() > 100);
    }

    @Test
    void rowsSomebodyWroteByHand() {
        Play p = one(24, Side.AWAY, 65, 1, 10, "Daniel Jones Pass Complete for 48 Yds to Laquon Treadwell", 0, 0);
        assertEquals(Kind.PASS, p.kind());
        assertEquals(17, p.x1());
        assertEquals(List.of("Jones", "Treadwell"), p.who());
        Play f = one(29, Side.HOME, 38, 1, 10, "Bryce Young Pass Complete for 21 Yds to Tetairoa McMillan Tetairoa McMillan Fumble Devin Bush 0 Yd Fumble Recovery", 0, 0);
        assertEquals(Kind.FUMBLE, f.kind());
        assertEquals(Side.AWAY, f.recovered());
        assertEquals(List.of("Young", "McMillan", "Bush"), f.who());
        Play i = one(3, Side.HOME, 32, 3, 8, "J.Goff sacked at IND 23 for -9 yards. FUMBLES. RECOVERED by HST-J.Sanker at IND 7. J.Sanker for 7 yards, TOUCHDOWN. The Replay"
                + " Official reviewed the ruling, and the play was REVERSED.Goff Incomplete Pass, Intended For Sam LaPorta", 0, 0);
        assertEquals(Kind.INCOMPLETE, i.kind());
        assertEquals(List.of("Goff", "LaPorta"), i.who());
        assertEquals(Side.NONE, i.td());
    }

    @Test
    void theSameRowIsAlwaysTheSamePlay() {
        String s = FootballFiles.read(FootballFiles.OVERTIME);
        assertEquals(GameReader.game(s), GameReader.game(s));
    }
}
