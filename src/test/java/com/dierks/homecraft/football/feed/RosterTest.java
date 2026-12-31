package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Facts;
import com.dierks.homecraft.football.Facts.Named;
import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.show.Role;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.dierks.homecraft.football.show.Role.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Names and numbers: five real rosters as they were at the end of December 2026. */
class RosterTest {

    private static final Roster BENGALS = roster("bengals");
    private static final Roster COLTS = roster("colts");
    private static final Roster PATRIOTS = roster("patriots");
    private static final Roster CARDINALS = roster("cardinals");
    private static final Roster EAGLES = roster("eagles");
    private static final Tape GAME = GameReader.game(FootballFiles.read(FootballFiles.CLOSE));

    private static final Role[] OFFENSE = {CENTER, GUARD, GUARD, TACKLE, TACKLE, TIGHT_END, QUARTERBACK, RUNNING_BACK, RECEIVER, RECEIVER, RECEIVER};
    private static final Role[] DEFENSE = {DEFENSIVE_TACKLE, DEFENSIVE_TACKLE, DEFENSIVE_END, DEFENSIVE_END, LINEBACKER, LINEBACKER, LINEBACKER, CORNERBACK, CORNERBACK,
            SAFETY, SAFETY};
    private static final Role[] KICK = {CENTER, GUARD, GUARD, TACKLE, TACKLE, TIGHT_END, TIGHT_END, TIGHT_END, TIGHT_END, HOLDER, KICKER};
    private static final Role[] PUNT = {CENTER, GUARD, GUARD, TACKLE, TACKLE, COVER, COVER, COVER, PUNTER, GUNNER, GUNNER};

    private static Roster roster(String team) {
        return GameReader.roster(FootballFiles.read("roster_" + team));
    }

    // ---- reading ----

    @Test
    void aRealRoster() {
        Man m = BENGALS.find("J.Burrow", null);
        assertEquals("Joe", m.first());
        assertEquals("Burrow", m.last());
        assertEquals(9, m.jersey());
        assertEquals("9", m.number());
        assertEquals("QB", m.position());
        assertTrue(m.known() && m.inches() > 70 && m.pounds() > 180, m::toString);
        assertTrue(BENGALS.men().size() > 53);
    }

    @Test
    void somebodyWithoutANumber() {
        Man m = COLTS.find("S.Toure", null);
        assertTrue(m.known());
        assertEquals(Man.NO_NUMBER, m.jersey());
        assertEquals("", m.number());
    }

    @Test
    void somebodyNobodyKnows() {
        Man m = COLTS.find("X.Nobody-Knows", RECEIVER);
        assertFalse(m.known());
        assertEquals("Nobody-Knows", m.last());
        assertEquals("X", m.first());
        assertEquals("", m.number());
        assertEquals("Burrow", Roster.NOBODY.find("J.Burrow", null).last());
        assertEquals("", Roster.NOBODY.find("", null).last());
    }

    @Test
    void answersThatAreNoRoster() {
        assertThrows(IllegalArgumentException.class, () -> GameReader.roster("<html>"));
        assertThrows(IllegalArgumentException.class, () -> GameReader.roster("{}"));
        assertThrows(IllegalArgumentException.class, () -> GameReader.roster("{\"athletes\":[]}"));
        Roster odd = GameReader.roster("{\"athletes\":[7,{\"position\":\"offense\",\"items\":[null,{\"id\":\"1\"},{\"id\":\"2\",\"lastName\":\"Odd\",\"jersey\":\"abc\"},"
                + "{\"id\":\"3\",\"lastName\":\"Zero\",\"firstName\":\"Al\",\"jersey\":\"0\",\"position\":\"QB\",\"height\":\"?\"}]}]}");
        assertEquals(2, odd.men().size());
        assertEquals("", odd.find("Odd", null).number());
        assertEquals("0", odd.find("A.Zero", null).number());
        assertEquals(0, odd.find("A.Zero", null).inches());
    }

    // ---- who is meant ----

    @Test
    void namesAsTheyAreWritten() {
        assertEquals("5", COLTS.find("A.Richardson", null).number()); // "Richardson Sr." on the roster
        assertEquals("27", COLTS.find("J.Walley", null).number());
        assertEquals("63", COLTS.find("S.Van Pran-Granger", null).number());
        assertEquals("12", COLTS.find("N.Westbrook-Ikhine", null).number());
        assertEquals("25", COLTS.find("A.Haulcy", null).number()); // A.J.
        assertEquals("1", BENGALS.find("J.Chase", null).number()); // Ja'Marr
        assertEquals("1", BENGALS.find("Ja.Chase", null).number());
        assertEquals("30", BENGALS.find("Brown", null).number()); // the last name alone
        assertEquals("1", COLTS.find("A.Gardner", CORNERBACK).number()); // Ahmad, whom everybody calls Sauce
    }

    @Test
    void twoMenOfOneName() {
        // DaQuan Jones 99, Dre'Mont Jones 5, both in the line; Marcus Jones 25
        assertEquals("99", PATRIOTS.find("Da.Jones", null).number());
        assertEquals("5", PATRIOTS.find("Dr.Jones", null).number());
        assertEquals("25", PATRIOTS.find("M.Jones", null).number());
        assertEquals("99", PATRIOTS.find("D.Jones", DEFENSIVE_TACKLE).number(), "what he plays decides");
        assertEquals("5", PATRIOTS.find("D.Jones", DEFENSIVE_END).number());
        // Kalen King plays, Kobe King is on the practice squad
        assertEquals("35", CARDINALS.find("K.King", null).number());
        assertEquals("45", CARDINALS.find("K.King", LINEBACKER).number());
        // three of the name and none of them an X: nobody can tell
        assertFalse(PATRIOTS.find("X.Jones", null).known());
    }

    @Test
    void accentsAndMarks() {
        assertEquals("smithnjigba", Roster.plain("Smith-Njigba"));
        assertEquals("stbrown", Roster.plain("St. Brown"));
        assertEquals("pena", Roster.plain("Pe\u00f1a Jr."));
        assertEquals("oneal", Roster.plain("O\u2019Neal III"));
        assertEquals("ivy", Roster.plain("Ivy"));
    }

    // ---- quarterbacks ----

    @Test
    void whoIsAQuarterback() {
        assertTrue(BENGALS.quarterback("J.Burrow"));
        assertTrue(COLTS.quarterback("A.Richardson"));
        assertFalse(COLTS.quarterback("J.Taylor"));
        assertFalse(BENGALS.quarterback("J.Chase"));
        assertFalse(BENGALS.quarterback("X.Nobody"));
    }

    private static Play run(String text) {
        return FootballTapeTest.one(5, Side.HOME, 40, 1, 10, text, 0, 0);
    }

    @Test
    void theRosterKnowsBetterThanTheTape() {
        Play first = run("R.Leonard up the middle to IND 41 for 1 yard (B.Carter)."); // his first play: he has not thrown yet
        assertFalse(first.keeper());
        assertTrue(Roster.sure(first, COLTS, BENGALS).keeper());
        assertSame(first, Roster.sure(first, Roster.NOBODY, Roster.NOBODY), "no roster, nothing changes");
        Play back = run("J.Taylor up the middle to IND 41 for 1 yard (B.Carter).");
        assertSame(back, Roster.sure(back, COLTS, BENGALS));
        Play wrong = back.with(back.facts().keeping(true));
        assertFalse(Roster.sure(wrong, COLTS, BENGALS).keeper());
        Play scramble = run("J.Taylor scrambles up the middle to IND 41 for 1 yard (B.Carter).");
        assertTrue(Roster.sure(scramble, COLTS, BENGALS).keeper(), "the scorers saw it");
        Play sack = run("R.Leonard sacked at IND 36 for -4 yards (J.Carter). FUMBLES (J.Carter), recovered by IND-T.Bortolini at IND 30.");
        assertSame(sack, Roster.sure(sack, COLTS, BENGALS));
        Play two = FootballTapeTest.one(68, Side.HOME, 98, 1, 1, "J.Taylor up the middle for 2 yards, TOUCHDOWN. TWO-POINT CONVERSION ATTEMPT. R.Leonard rushes left end."
                + " ATTEMPT SUCCEEDS.", 8, 0);
        assertFalse(two.facts().trying().keeps());
        assertTrue(Roster.sure(two, COLTS, BENGALS).facts().trying().keeps());
        assertFalse(Roster.sure(two, COLTS, BENGALS).keeper());
    }

    // ---- the game's own lists ----

    @Test
    void whoPlayedThatDayComesFirst() {
        assertEquals("Slovis", GAME.homeMen().getFirst().last(), "the one who threw most");
        assertEquals("QB", GAME.homeMen().getFirst().position());
        assertEquals("", GAME.homeMen().get(1).position(), "one pass makes no quarterback of anybody");
        assertTrue(GAME.awayMen().size() > 25);
        Roster r = CARDINALS.playing(GAME.homeMen());
        assertEquals("15", r.find("K.Slovis", null).number());
        assertEquals(new HashSet<>(CARDINALS.men().stream().map(Man::id).toList()).size() + GAME.homeMen().stream().filter(m -> CARDINALS.men().stream().noneMatch(m::same)).count(),
                r.men().size(), "nobody twice, nobody lost");
        assertEquals("QB", r.find("J.Johnson", QUARTERBACK).position(), "the roster has what the list does not tell");
        // Joe Milton was the Eagles' quarterback that day whatever happened to him since
        assertEquals("14", Roster.NOBODY.playing(GAME.awayMen()).find("J.Milton", null).number());
        assertSame(EAGLES, EAGLES.playing(List.of()));
        // the number he wore then
        Man was = new Man(BENGALS.find("J.Burrow", null).id(), "Joe", "Burrow", 8, "", 0, 0);
        assertEquals("8", BENGALS.playing(List.of(was)).find("J.Burrow", null).number());
        assertEquals("QB", BENGALS.playing(List.of(was)).find("J.Burrow", null).position());
    }

    /** Every name in a whole game is a real man of the right team with a number. */
    @Test
    void everybodyInAGameIsFound() {
        Roster h = CARDINALS.playing(GAME.homeMen());
        Roster a = EAGLES.playing(GAME.awayMen());
        int n = 0;
        for (Play p : GAME.plays()) {
            List<Named> all = new ArrayList<>(p.facts().men());
            all.addAll(p.facts().stoppers());
            for (Named m : all) {
                Man who = (m.side() == Side.HOME ? h : a).find(m.name(), null);
                assertTrue(who.known() && who.jersey() >= 0, m + " in " + p.text());
                n++;
            }
        }
        assertTrue(n > 300);
    }

    // ---- eleven men ----

    private static void eleven(Role[] roles, Man[] men, boolean kick) {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < roles.length; i++) {
            assertTrue(men[i].known(), roles[i] + " in " + Arrays.toString(men));
            assertTrue(ids.add(men[i].id()), "twice: " + men[i]);
            assertTrue(Lineup.fit(roles[i], men[i].position(), kick) <= 1, roles[i] + " " + men[i]);
        }
    }

    @Test
    void everyPlaceHasSomebodyWhoPlaysThere() {
        for (Roster r : List.of(BENGALS, COLTS, PATRIOTS, CARDINALS, EAGLES)) {
            eleven(OFFENSE, Lineup.fill(r, OFFENSE, null, null), false);
            eleven(DEFENSE, Lineup.fill(r, DEFENSE, null, null), false);
            eleven(PUNT, Lineup.fill(r, PUNT, null, null), true);
            Man[] kick = Lineup.fill(r, KICK, null, null);
            assertEquals("LS", kick[0].position(), "a man of his own snaps the kicks");
            assertEquals("P", kick[9].position());
            assertEquals("PK", kick[10].position());
        }
    }

    @Test
    void theNamedAreInTheirPlaces() {
        String[] named = new String[11];
        named[6] = "J.Burrow";
        named[8] = "T.Higgins";
        named[10] = "X.Nobody";
        Man[] men = Lineup.fill(BENGALS, OFFENSE, named, null);
        assertEquals("9", men[6].number());
        assertEquals("5", men[8].number());
        assertEquals("Nobody", men[10].last());
        assertEquals("", men[10].number());
        named[9] = "T.Higgins"; // told twice: he can't be there twice
        men = Lineup.fill(BENGALS, OFFENSE, named, null);
        assertEquals("5", men[8].number());
        assertFalse(men[9].known());
    }

    @Test
    void nobodyTurnsIntoSomebodyElse() {
        Man[] one = Lineup.fill(BENGALS, OFFENSE, null, null);
        assertArrayEquals(one, Lineup.fill(BENGALS, OFFENSE, null, one));
        // a run by the third running back: only he is new
        String[] named = new String[11];
        Man third = BENGALS.men().stream().filter(m -> m.position().equals("RB") && !m.equals(one[7])).skip(1).findFirst().orElseThrow();
        named[7] = third.first().charAt(0) + "." + third.last();
        Man[] two = Lineup.fill(BENGALS, OFFENSE, named, one);
        assertEquals(third, two[7]);
        for (int i = 0; i < 11; i++) {
            assertEquals(i == 7, !one[i].equals(two[i]));
        }
        assertTrue(Lineup.changed(one, two));
        assertFalse(Lineup.changed(one, one.clone()));
        assertTrue(Lineup.changed(null, one));
        // a named man who stood in another place is not there twice
        named = new String[11];
        named[8] = one[9].last();
        Man[] three = Lineup.fill(BENGALS, OFFENSE, named, one);
        eleven(OFFENSE, three, false);
        assertEquals(one[9], three[8]);
    }

    @Test
    void withoutARosterNobodyHasANumberAndNothingFails() {
        Man[] men = Lineup.fill(Roster.NOBODY, OFFENSE, null, null);
        assertTrue(Arrays.stream(men).allMatch(m -> m == Man.SOMEBODY));
        Man[] later = Lineup.fill(BENGALS, OFFENSE, null, men); // the roster has come
        eleven(OFFENSE, later, false);
        Roster three = GameReader.roster("{\"athletes\":[{\"position\":\"offense\",\"items\":[{\"id\":\"1\",\"lastName\":\"A\",\"position\":{\"abbreviation\":\"WR\"}},"
                + "{\"id\":\"2\",\"lastName\":\"B\"},{\"id\":\"3\",\"lastName\":\"C\",\"position\":{\"abbreviation\":\"QB\"}}]}]}");
        men = Lineup.fill(three, OFFENSE, null, null);
        assertEquals("C", men[6].last());
        assertEquals(2, Arrays.stream(men).filter(Man::known).count());
    }

    // ---- a whole game ----

    private static Role[] roles(Play p) {
        Role[] ours = switch (p.kind()) {
            case PUNT -> PUNT;
            case FIELD_GOAL -> KICK;
            default -> OFFENSE;
        };
        Role[] all = new Role[22];
        System.arraycopy(p.offense() == Side.HOME ? ours : DEFENSE, 0, all, 0, 11);
        System.arraycopy(p.offense() == Side.HOME ? DEFENSE : ours, 0, all, 11, 11);
        return all;
    }

    @Test
    void aWholeGameOfNames() {
        Man[] was = null;
        int changes = 0;
        int plays = 0;
        Side ball = Side.NONE;
        boolean kicked = false;
        for (int i = 0; i < GAME.plays().size(); i++) {
            Play p = GAME.plays().get(i);
            if (!p.kind().acted() || p.kind() == Play.Kind.KICKOFF) {
                continue;
            }
            Role[] roles = roles(p);
            boolean kick = p.kind() == Play.Kind.PUNT || p.kind() == Play.Kind.FIELD_GOAL;
            Man[] now = Lineup.of(GAME, i, false, CARDINALS, EAGLES, roles, null, was);
            Set<String> ids = new HashSet<>();
            for (Man m : now) {
                assertTrue(m.known() && ids.add(m.id()), Arrays.toString(now));
            }
            int o = p.offense() == Side.HOME ? 0 : 11;
            if (!kick) {
                String passer = p.kind() == Play.Kind.PASS ? p.who().getFirst() : p.offense() == Side.HOME ? "Slovis" : "Milton";
                if (!passer.equals("Johnson")) { // once for him
                    assertEquals(passer, now[o + 6].last(), p::text);
                }
            } else {
                assertEquals("LS", now[o].position());
                assertEquals(p.who().getFirst(), now[o + (p.kind() == Play.Kind.PUNT ? 8 : 10)].last());
            }
            if (was != null && ball == p.offense() && !kick && !kicked) {
                for (int k = 0; k < 22; k++) {
                    changes += now[k].equals(was[k]) ? 0 : 1;
                }
                plays++;
            }
            was = now;
            ball = p.offense();
            kicked = kick;
        }
        assertTrue(plays > 80 && changes <= 6, "in " + plays + " plays of the same drives " + changes + " men turned into others");
    }

    @Test
    void theShowsNamesAreEnough() {
        int i = 0;
        while (GAME.plays().get(i).kind() != Play.Kind.PASS) {
            i++;
        }
        Play p = GAME.plays().get(i);
        Named caught = p.facts().men().get(1);
        Named stopped = p.facts().stoppers().getFirst();
        String[] called = new String[22];
        int o = p.offense() == Side.HOME ? 0 : 11;
        called[o + 9] = p.who().get(1); // the last name will do
        called[11 - o + 5] = stopped.name();
        Man[] men = Lineup.of(GAME, i, false, CARDINALS, EAGLES, roles(p), called, null);
        assertEquals((o == 0 ? CARDINALS.playing(GAME.homeMen()) : EAGLES.playing(GAME.awayMen())).find(caught.name(), RECEIVER), men[o + 9]);
        assertEquals(Sentence.shortName(stopped.name()), men[11 - o + 5].last());
    }

    @Test
    void theTryHasItsOwnMen() {
        int i = 0;
        while (GAME.plays().get(i).xp() != Play.Extra.GOOD || GAME.plays().get(i).facts().trying() == null) {
            i++;
        }
        Facts.Try t = GAME.plays().get(i).facts().trying();
        boolean home = GAME.plays().get(i).td() == Side.HOME;
        Role[] roles = new Role[22];
        System.arraycopy(home ? KICK : DEFENSE, 0, roles, 0, 11);
        System.arraycopy(home ? DEFENSE : KICK, 0, roles, 11, 11);
        Man[] men = Lineup.of(GAME, i, true, CARDINALS, EAGLES, roles, null, null);
        int o = home ? 0 : 11;
        assertEquals(Sentence.shortName(t.men().getFirst().name()), men[o + 10].last());
        assertEquals(Sentence.shortName(t.holder().name()), men[o + 9].last());
        assertEquals(Sentence.shortName(t.snapper().name()), men[o].last());
        assertNotEquals(Man.NO_NUMBER, men[o + 10].jersey());
    }
}
