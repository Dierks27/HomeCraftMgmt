package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Facts.Out;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Extra;
import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a sentence tells beyond the numbers, and above all what it does not: the words of a flag, a try or a review are not the
 * play's. Real sentences of the 2026 season unless said otherwise, played by Colts (home, toward 100) and Texans.
 */
class FootballFactsTest {

    private static Play one(int type, Side ball, int at, String text) {
        return FootballTapeTest.one(type, ball, at, 1, 10, text, 0, 0);
    }

    private static Named home(String name) {
        return new Named(name, Side.HOME);
    }

    private static Named away(String name) {
        return new Named(name, Side.AWAY);
    }

    // ---- a flag's name is no part of the play ----

    @Test
    void anIllegalBlockIsNoBlockedPunt() {
        Play p = one(52, Side.AWAY, 60, "J.Way punts 48 yards to IND 12, Center-T.Ott, fair catch by R.Davis. PENALTY on HST, Illegal Block Above the Waist, 10 yards,"
                + " enforced at IND 12."); // the owner's own example, the rest of the sentence made up
        assertEquals(Kind.PUNT, p.kind());
        assertFalse(p.facts().blocked());
        assertEquals("Way punts 48 yards to the IND 12, fair catch by Davis.", p.facts().action());
        assertTrue(p.text().contains("illegal block above the waist"), p.text()); // it is told all the same
        Play real = one(52, Side.HOME, 3, "D.Whelan punts 60 yards to HST 37, Center-M.Orzech. I.Williams to HST 45 for 8 yards (L.Van Ness).PENALTY on HST-Q.Stiggers,"
                + " Illegal Block Above the Waist, 10 yards, enforced at HST 39.");
        assertFalse(real.facts().blocked());
        assertEquals(List.of(home("L.Van Ness")), real.facts().stoppers());
        assertEquals(List.of(home("D.Whelan"), away("I.Williams")), real.facts().men());
        assertEquals(home("M.Orzech"), real.facts().snapper());
        assertEquals(63, real.xc());
        assertEquals(55, real.x1());
    }

    @Test
    void otherTrapsInTheNamesOfFlags() {
        Play fair = one(52, Side.HOME, 54, "J.Stout punts 38 yards to HST 8, Center-B.Mann, fair catch by C.Dike.PENALTY on IND-E.Campbell, Fair Catch Interference, 15 yards,"
                + " enforced at HST 8.");
        assertEquals("Stout punts 38 yards to the HOU 8, fair catch by Dike.", fair.facts().action());
        Play caught = one(52, Side.HOME, 25, "J.Browning punts 51 yards to HST 24, Center-T.Addington. I.Davis to HST 43 for 19 yards (J.Woodard).PENALTY on IND-K.Louis,"
                + " Player Out of Bounds on Kick, 5 yards, enforced at HST 43.");
        assertEquals(Out.NO, caught.facts().out());
        assertFalse(caught.facts().action().toLowerCase().contains("bounds"));
        assertEquals(List.of(home("J.Woodard")), caught.facts().stoppers());
        Play kick = one(53, Side.HOME, 35, "A.McNamara kicks 64 yards from IND 35 to HST 1, out of bounds.PENALTY on IND-A.McNamara, Kickoff Out of Bounds, placed at HST 40.");
        assertEquals(Out.BALL, kick.facts().out()); // this one did
        Play pass = one(24, Side.HOME, 40, "(Shotgun) B.Young pass short middle to J.Coker to IND 48 for 8 yards (K.McKinstry). PENALTY on HST-K.McKinstry,"
                + " Defensive Pass Interference, declined."); // the ending is ours
        assertEquals(Kind.PASS, pass.kind());
        assertEquals("(Shotgun) Young pass short middle to Coker to the IND 48 for 8 yards.", pass.facts().action());
        Play run = one(5, Side.HOME, 40, "J.Cook up the middle to HST 26 for 34 yards (C.Woods). Penalty on HST-C.Woods, Defensive Pass Interference, declined.");
        assertEquals(Kind.RUN, run.kind());
        assertFalse(run.facts().action().contains("nterference"));
        Play down = one(5, Side.HOME, 40, "J.Cook up the middle to HST 26 for 34 yards (C.Woods). PENALTY on HST-C.Woods, Horse Collar Tackle, 13 yards, enforced at HST 26.");
        assertEquals(74, down.x1());
        assertEquals(List.of(away("C.Woods")), down.facts().stoppers());
    }

    /** Whatever a flag is called: every one of them from sixty games. */
    @Test
    void noFlagEverChangesThePlay() {
        String run = "J.Cook right tackle to IND 48 for 8 yards (C.Woods; T.Diggs).";
        String punt = "M.Dickson punts 42 yards to HST 22, Center-C.Stoll. D.Duvernay to HST 30 for 8 yards (H.Luepke).";
        Play plainRun = one(5, Side.HOME, 40, run);
        Play plainPunt = one(52, Side.HOME, 36, punt);
        for (String foul : List.of("Offensive Holding", "False Start", "Defensive Pass Interference", "Defensive Holding", "Defensive Offside", "Unnecessary Roughness",
                "Delay of Game", "Roughing the Passer", "Illegal Formation", "Illegal Shift", "Neutral Zone Infraction", "Face Mask", "Illegal Contact",
                "Illegal Block Above the Waist", "Kickoff Short of Landing Zone", "Offensive Pass Interference", "Intentional Grounding", "Unsportsmanlike Conduct",
                "Ineligible Downfield Pass", "Illegal Use of Hands", "Encroachment", "Kickoff Out of Bounds", "Illegal Blindside Block",
                "Defensive Too Many Men on Field", "Taunting", "Chop Block", "Fair Catch Interference", "Horse Collar Tackle", "Illegal Touch Kick", "Tripping",
                "Illegal Double-Team Block", "Low Block", "Illegal Touch Pass", "Illegal Motion", "Invalid Fair Catch Signal",
                "Lowering the Head to Make Forcible Contact", "Player Out of Bounds on Kick", "Illegal Forward Pass", "Disqualification", "Illegal Crackback",
                "Roughing the Kicker")) {
            for (String how : List.of(" PENALTY on HST-Q.Stiggers, " + foul + ", 5 yards, enforced at HST 30.", "Penalty on HST-Q.Stiggers, " + foul + ", declined.")) {
                Play p = one(5, Side.HOME, 40, run + how);
                assertEquals(plainRun.kind(), p.kind(), how);
                assertEquals(plainRun.facts(), p.facts(), how);
                assertEquals(plainRun.x1(), p.x1(), how);
                p = one(52, Side.HOME, 36, punt + how);
                assertEquals(plainPunt.kind(), p.kind(), how);
                assertEquals(plainPunt.facts(), p.facts(), how);
                assertEquals(plainPunt.xc(), p.xc(), how);
                assertEquals(plainPunt.x1(), p.x1(), how);
            }
        }
    }

    @Test
    void afterTheTouchdownNothingIsAboutThePlay() {
        Play p = FootballTapeTest.one(68, Side.HOME, 99, 1, 1, "J.Croskey-Merritt left guard for 1 yard, TOUCHDOWN. D.Stevens extra point is Blocked (J.Carter), Center-T.Ott,"
                + " Holder-T.Way.", 6, 0);
        assertFalse(p.facts().blocked(), "the try was blocked, not the run");
        assertEquals("Croskey-Merritt runs left guard for 1 yard, TOUCHDOWN.", p.facts().action());
        assertTrue(p.facts().trying().blocked());
        assertEquals(List.of(home("D.Stevens")), p.facts().trying().men());
        assertEquals(home("T.Ott"), p.facts().trying().snapper());
        assertEquals(home("T.Way"), p.facts().trying().holder());
        assertNull(p.facts().snapper());
        Play two = FootballTapeTest.one(68, Side.HOME, 98, 1, 1, "J.Taylor up the middle for 2 yards, TOUCHDOWN. TWO-POINT CONVERSION ATTEMPT. D.Watson pass to D.Boston is complete."
                + " ATTEMPT SUCCEEDS.", 8, 0);
        assertEquals(Kind.RUN, two.kind());
        assertEquals(List.of("Taylor"), two.who());
        assertFalse(two.facts().action().contains("pass"));
        assertEquals(new Facts.Try(List.of(home("D.Watson"), home("D.Boston")), true, false, false, null, null), two.facts().trying());
        // a flag between the touchdown and the try hides neither
        Play flag = FootballTapeTest.one(68, Side.HOME, 99, 1, 1, "K.Cousins up the middle for 1 yard, TOUCHDOWN.Penalty on HST-K.Enagbare, Illegal Block Above the Waist, declined."
                + " M.Gay extra point is GOOD, Center-A.Ward, Holder-A.Cole.", 7, 0);
        assertEquals(Extra.GOOD, flag.xp());
        assertEquals(home("A.Cole"), flag.facts().trying().holder());
        assertEquals("Cousins runs up the middle for 1 yard, TOUCHDOWN.", flag.facts().action());
    }

    @Test
    void aKickThatReallyWasBlocked() {
        Play p = one(17, Side.HOME, 20, "J.Scott punt is BLOCKED by S.Fehoko, Center-J.Harris, recovered by IND-A.Ingold at IND 3.");
        assertTrue(p.facts().blocked());
        assertEquals(List.of(away("S.Fehoko")), p.facts().stoppers());
        assertEquals(List.of(home("J.Scott"), home("A.Ingold")), p.facts().men()); // picked up by one of his own
        assertEquals(home("J.Harris"), p.facts().snapper());
        Play goal = one(18, Side.HOME, 77, "R.Patterson 41 yard field goal is BLOCKED (D.Robinson), Center-N.Moore, Holder-R.Eckley, RECOVERED by HST-T.Smith"
                + " at HST 32. T.Smith to HST 35 for 3 yards (E.Burke; R.Eckley).");
        assertTrue(goal.facts().blocked());
        assertEquals(List.of(away("D.Robinson")), goal.facts().stoppers());
        assertEquals(List.of(home("R.Patterson"), away("T.Smith")), goal.facts().men());
        assertEquals(home("R.Eckley"), goal.facts().holder());
    }

    @Test
    void aPlayToldAfterItsFlagIsStillRead() { // never seen so far
        Play p = one(5, Side.HOME, 40, "(Shotgun) PENALTY on HST-C.Woods, Defensive Offside, declined. J.Cook right tackle to IND 48 for 8 yards (T.Diggs).");
        assertEquals(Kind.RUN, p.kind());
        assertEquals(48, p.x1());
    }

    // ---- over the sideline ----

    @Test
    void ranOutOrPushedOut() {
        Play pushed = one(24, Side.HOME, 44, "D.Maye pass short left to H.Henry pushed ob at HST 36 for 20 yards (C.Gardner-Johnson).");
        assertEquals(Out.PUSHED, pushed.facts().out());
        assertTrue(pushed.pushed());
        assertEquals(List.of(away("C.Gardner-Johnson")), pushed.facts().stoppers());
        assertEquals("Maye pass short left to Henry to the HOU 36 for 20 yards, pushed out of bounds.", pushed.text());
        Play ran = one(24, Side.HOME, 30, "(Shotgun) K.McCord pass short left to J.Wright ran ob at IND 36 for 6 yards (M.Muhammad).");
        assertEquals(Out.RAN, ran.facts().out());
        assertFalse(ran.pushed());
        assertTrue(ran.facts().stoppers().isEmpty(), "nobody touches him");
        assertEquals("(Shotgun) McCord pass short left to Wright to the IND 36 for 6 yards, out of bounds.", ran.text());
        Play tackled = one(24, Side.HOME, 30, "(Shotgun) K.McCord pass short left to J.Wright to IND 36 for 6 yards (M.Muhammad).");
        assertEquals(Out.NO, tackled.facts().out());
        assertEquals(List.of(away("M.Muhammad")), tackled.facts().stoppers());
        Play sacked = one(7, Side.HOME, 81, "(Shotgun) B.Mayfield sacked ob at HST 20 for -1 yards (E.Wilson).");
        assertEquals(Out.PUSHED, sacked.facts().out());
        assertEquals("(Shotgun) Mayfield sacked by Wilson at the HOU 20 for a loss of 1, out of bounds.", sacked.text());
    }

    @Test
    void theBallAloneRollsOut() {
        Play punt = one(52, Side.HOME, 30, "M.Dickson punts 42 yards to HST 28, Center-C.Stoll, out of bounds.");
        assertEquals(Out.BALL, punt.facts().out());
        assertEquals(List.of(home("M.Dickson")), punt.facts().men());
        Play fumble = one(5, Side.HOME, 38, "B.Hall right end to HST 54 for 8 yards (J.Barron). FUMBLES (J.Barron), ball out of bounds at HST 45."); // places ours
        assertEquals(Out.BALL, fumble.facts().out());
        assertEquals(Kind.FUMBLE, fumble.kind());
        Play returned = one(5, Side.HOME, 57, "B.Irving left tackle to HST 37 for 6 yards (W.Lee; D.Lloyd). FUMBLES (W.Lee), recovered by IND-D.Sills at HST 37. D.Sills ran ob at"
                + " HST 37 for no gain.");
        assertEquals(Out.RAN, returned.facts().out());
        assertEquals(List.of(away("W.Lee"), away("D.Lloyd")), returned.facts().stoppers());
        assertTrue(returned.text().endsWith("out of bounds."), returned.text());
    }

    @Test
    void onlyTheEndCounts() { // made up from real halves
        Play p = one(5, Side.HOME, 40, "J.Cook right end pushed ob at IND 48 for 8 yards (C.Woods). Lateral to K.Shakir to HST 40 for 12 yards (R.Blankenship).");
        assertEquals(Out.NO, p.facts().out());
        assertEquals(List.of(away("R.Blankenship")), p.facts().stoppers());
        Play turned = one(24, Side.HOME, 40, "D.Maye pass short left to H.Henry pushed ob at HST 36 for 24 yards (C.Gardner-Johnson). The Replay Official reviewed the pass"
                + " completion ruling, and the play was REVERSED. D.Maye pass incomplete short left to H.Henry (C.Gardner-Johnson).");
        assertEquals(Kind.INCOMPLETE, turned.kind());
        assertEquals(Out.NO, turned.facts().out());
        assertEquals(List.of(away("C.Gardner-Johnson")), turned.facts().stoppers(), "he broke it up");
    }

    // ---- who keeps the ball ----

    private static List<Play> tape(String... sentences) {
        return TapeMaker.make(FootballTapeTest.COLTS, FootballTapeTest.TEXANS,
                java.util.Arrays.stream(sentences).map(s -> FootballTapeTest.row(5, Side.HOME, 40, 1, 10, s, 0, 0)).toList(), 0, 0);
    }

    @Test
    void theQuarterbacksOwnRuns() {
        List<Play> ps = tape("(Shotgun) A.Richardson pass short right to L.Treadwell to IND 44 for 4 yards (B.Carter).",
                "(Shotgun) A.Richardson left end to IND 47 for 7 yards (Q.Mitchell).",
                "J.Taylor up the middle to IND 43 for 3 yards (B.Carter).",
                "(Shotgun) J.Daniels scrambles right end ran ob at IND 48 for 8 yards (D.Hellams; X.Watts).",
                "A.Richardson kneels to IND 39 for -1 yards.",
                "A.Richardson FUMBLES (Aborted) at IND 38, and recovers at IND 38.",
                "A.Richardson sacked at IND 36 for -4 yards (J.Carter). FUMBLES (J.Carter) [J.Carter], recovered by IND-T.Bortolini at IND 30.");
        assertFalse(ps.get(0).facts().keeps(), "a pass is no run");
        assertTrue(ps.get(1).facts().keeps());
        assertFalse(ps.get(1).facts().scrambles());
        assertFalse(ps.get(2).facts().keeps());
        assertTrue(ps.get(3).facts().keeps() && ps.get(3).facts().scrambles(), "the word is enough");
        assertEquals(Out.RAN, ps.get(3).facts().out());
        assertTrue(ps.get(4).facts().keeps());
        assertTrue(ps.get(5).facts().keeps());
        assertFalse(ps.get(6).facts().keeps(), "sacked");
    }

    @Test
    void aReceiverWhoThrowsOnceIsNoQuarterback() {
        List<Play> ps = tape("J.Jefferson pass deep right to T.Hockenson to HST 30 for 30 yards (B.Carter).",
                "K.Cousins pass short right to J.Jefferson to IND 44 for 4 yards (B.Carter).",
                "J.Jefferson right end to IND 44 for 4 yards (B.Carter).",
                "D.Henry pass short middle to M.Andrews for 5 yards (B.Carter).",
                "D.Henry left guard to IND 44 for 4 yards (B.Carter).", "D.Henry left guard to IND 45 for 5 yards (B.Carter).",
                "D.Henry left guard to IND 46 for 6 yards (B.Carter).", "D.Henry left guard to IND 42 for 2 yards (B.Carter).");
        assertTrue(ps.stream().noneMatch(p -> p.facts().keeps()));
    }

    /** The scorers' tackles, a sack for two, a pick run back. */
    @Test
    void whoStoppedHim() {
        assertEquals(List.of(away("M.Edwards"), away("W.Anderson")),
                one(7, Side.HOME, 23, "(Shotgun) J.Allen sacked at IND 18 for -5 yards (sack split by M.Edwards and W.Anderson).").facts().stoppers());
        assertEquals(List.of(away("M.Moehrig"), away("T.Smith-Wade")),
                one(5, Side.HOME, 23, "(No Huddle, Shotgun) J.Taylor left end to IND 28 for 5 yards (M.Moehrig; T.Smith-Wade) [X.Nobody].").facts().stoppers()); // put together
        Play pick = one(26, Side.HOME, 32, "(Shotgun) J.Daniels pass short left intended for E.Egbuka INTERCEPTED by D.Everette (B.Fiske) [L.Jackson] at IND 45. D.Everette to IND 40"
                + " for 5 yards (E.Egbuka)."); // names real, put together
        assertEquals(List.of(home("J.Daniels"), away("D.Everette")), pick.facts().men());
        assertEquals(List.of(home("E.Egbuka")), pick.facts().stoppers());
        assertTrue(one(5, Side.HOME, 23, "J.Taylor left end to IND 28 for 5 yards.").facts().stoppers().isEmpty());
    }

    @Test
    void aNameWithSmallLettersInTheMiddle() {
        Play p = one(5, Side.HOME, 23, "J.Taylor left end to IND 28 for 5 yards (R.Cisse; J.van den Berg).");
        assertEquals(away("J.van den Berg"), p.facts().stoppers().get(1));
    }

    @Test
    void theShortWordsNameTheirMenToo() {
        Play p = FootballTapeTest.one(9, Side.AWAY, 13, 1, 10, "Eric Saubert 13 Yd pass from Sam Darnold (Jason Myers Kick)", 0, 7);
        assertEquals(List.of(away("S.Darnold"), away("E.Saubert")), p.facts().men());
        assertEquals("Darnold pass to Saubert for 13 yards, TOUCHDOWN.", p.facts().action());
    }

    // ---- when nobody plays ----

    @Test
    void aTimeoutLeavesTheBallWhereItIs() {
        TapeMaker.Row run = FootballTapeTest.row(5, Side.AWAY, 40, 1, 10, "J.Mixon left end to IND 33 for 7 yards (B.Carter).", 0, 0);
        TapeMaker.Row stop = new TapeMaker.Row("t", 21, "Timeout", "Timeout #1 by IND at 01:13.", 2, "1:13", 0, 0, -1, 0, -1, "", -1, -1, "", "");
        TapeMaker.Row warning = new TapeMaker.Row("w", 75, "Two-minute warning", "Two-Minute Warning", 2, "2:00", 0, 0, -1, 0, -1, "", -1, -1, "", "");
        List<Play> ps = TapeMaker.make(FootballTapeTest.COLTS, FootballTapeTest.TEXANS, List.of(run, warning, stop), 0, 0);
        for (Play p : ps.subList(1, 3)) {
            assertEquals(Kind.TIMEOUT, p.kind());
            assertEquals(33, p.x0(), "not midfield");
            assertEquals(33, p.x1());
            assertEquals(Side.AWAY, p.offense(), "the visitors still have it");
        }
        Play first = TapeMaker.make(FootballTapeTest.COLTS, FootballTapeTest.TEXANS, List.of(stop), 0, 0).getFirst();
        assertTrue(Double.isNaN(first.x0()), "nobody knows, and it says so");
    }

    // ---- three whole games ----

    /** The rule once more, straight from the raw sentences and written differently. */
    @Test
    void wholeGames() {
        int out = 0;
        int keeps = 0;
        for (String g : FootballFiles.GAMES) {
            JsonObject root = com.google.gson.JsonParser.parseString(FootballFiles.read(g)).getAsJsonObject();
            Map<String, String> raw = new HashMap<>();
            FootballFiles.rows(root).forEach(r -> raw.put(r.get("id").getAsString(), r.has("text") ? r.get("text").getAsString() : ""));
            for (Play p : GameReader.game(root.toString()).plays()) {
                Facts f = p.facts();
                assertFalse(f.action().toLowerCase().matches(".*(penalty on|extra point|two-point|interference|illegal|\\bob\\b).*"), f::action);
                assertEquals(p.who().size(), f.men().size(), p::toString);
                f.men().forEach(m -> assertTrue(p.who().contains(Sentence.shortName(m.name())) && m.side() != Side.NONE, p::toString));
                if (!p.kind().acted()) {
                    continue;
                }
                String t = raw.get(p.id());
                t = t.contains("REVERSED") ? t.substring(t.lastIndexOf("REVERSED")) : t;
                t = t.split("(?i:penalty) on |TOUCHDOWN")[0];
                Out want = t.contains("pushed ob") ? Out.PUSHED : t.contains("ran ob") ? Out.RAN : t.contains("out of bounds") ? Out.BALL : Out.NO;
                assertEquals(want, f.out(), p::toString);
                assertEquals(t.contains("is BLOCKED"), f.blocked(), p::toString);
                out += f.out() == Out.NO ? 0 : 1;
                keeps += f.keeps() ? 1 : 0;
                if (p.kind() == Kind.SACK && !p.safety()) {
                    assertFalse(f.stoppers().isEmpty(), p::toString);
                }
            }
        }
        assertTrue(out > 30 && keeps > 15, out + " " + keeps);
    }

    @Test
    void aPlayMadeUpByHandHasNoFacts() {
        Play p = new Play("x", 1, "1:00", Side.HOME, Kind.RUN, 20, Double.NaN, 25, 0, 1, 10, false, Side.NONE, false, false, Side.NONE, Extra.NONE, List.of("A"), "", 0, 0);
        assertSame(Facts.NONE, p.facts());
        assertTrue(p.with(Facts.of(Out.PUSHED, true)).pushed());
        assertTrue(p.with(Facts.of(Out.PUSHED, true)).keeper());
    }

    /** Somebody lies on the grass: it is not told on the screen, but nobody may joke then. "Injury Update" is about an older play. */
    @Test
    void somebodyIsHurt() {
        String run = "(Shotgun) J.Taylor right tackle to IND 45 for 5 yards (K.Smith).";
        assertFalse(one(5, Side.HOME, 40, run).facts().hurt());
        Play p = one(5, Side.HOME, 40, run + " HST-K.Smith was injured during the play.");
        assertTrue(p.facts().hurt());
        assertFalse(p.text().contains("injured"), p.text());
        assertTrue(p.facts().keeping(true).trying(null).hurt());
        assertFalse(one(5, Side.HOME, 40, run + " ** Injury Update: HST-K.Smith has returned to the game.").facts().hurt());
    }
}
