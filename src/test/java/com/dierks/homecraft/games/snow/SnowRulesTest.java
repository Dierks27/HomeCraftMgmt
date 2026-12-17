package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import com.dierks.homecraft.games.snow.SnowRound.Event;
import com.dierks.homecraft.games.snow.SnowRound.Hit;
import com.dierks.homecraft.games.snow.SnowRound.Member;
import com.dierks.homecraft.games.snow.SnowRound.Phase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, the Snowball Fight's rules with no server: the season window, a round's phases and scoring (frosty, friends,
 * winners, leaving), the snowballs coming back, and the setup's sides.
 */
class SnowRulesTest {

    static final UUID DAD = UUID.nameUUIDFromBytes("dad".getBytes());
    static final UUID LILAH = UUID.nameUUIDFromBytes("lilah".getBytes());
    static final UUID PIP = UUID.nameUUIDFromBytes("pip".getBytes());
    static final UUID MOSS = UUID.nameUUIDFromBytes("moss".getBytes());

    // ---- the season ------------------------------------------------------------------------------------------------

    @Test
    void theSeasonRunsOverNewYear() {
        MonthDay from = MonthDay.of(12, 1);
        MonthDay to = MonthDay.of(1, 6);
        assertTrue(SnowSeason.inWindow(LocalDate.of(2026, 12, 17), from, to), "today, 8 days before Christmas");
        assertTrue(SnowSeason.inWindow(LocalDate.of(2026, 12, 1), from, to), "the first day is in");
        assertTrue(SnowSeason.inWindow(LocalDate.of(2026, 12, 31), from, to));
        assertTrue(SnowSeason.inWindow(LocalDate.of(2027, 1, 1), from, to), "over New Year");
        assertTrue(SnowSeason.inWindow(LocalDate.of(2027, 1, 6), from, to), "the last day is in");
        assertFalse(SnowSeason.inWindow(LocalDate.of(2027, 1, 7), from, to));
        assertFalse(SnowSeason.inWindow(LocalDate.of(2026, 11, 30), from, to));
        assertFalse(SnowSeason.inWindow(LocalDate.of(2026, 7, 4), from, to));
        // a window inside one year
        assertTrue(SnowSeason.inWindow(LocalDate.of(2026, 12, 10), MonthDay.of(12, 5), MonthDay.of(12, 26)));
        assertFalse(SnowSeason.inWindow(LocalDate.of(2026, 12, 27), MonthDay.of(12, 5), MonthDay.of(12, 26)));
        assertFalse(SnowSeason.inWindow(LocalDate.of(2027, 1, 1), MonthDay.of(12, 5), MonthDay.of(12, 26)));
    }

    @Test
    void anAdminForcesItOnOrOff() {
        MonthDay from = MonthDay.of(12, 1);
        MonthDay to = MonthDay.of(1, 6);
        LocalDate july = LocalDate.of(2026, 7, 1);
        LocalDate christmas = LocalDate.of(2026, 12, 25);
        assertTrue(SnowSeason.open(july, from, to, SnowSeason.Force.ON), "on to try it out in July");
        assertFalse(SnowSeason.open(christmas, from, to, SnowSeason.Force.OFF), "off at Christmas");
        assertTrue(SnowSeason.open(christmas, from, to, SnowSeason.Force.AUTO));
        assertFalse(SnowSeason.open(july, from, to, SnowSeason.Force.AUTO));
        assertEquals(SnowSeason.Force.AUTO, SnowSeason.Force.of(null));
        assertEquals(SnowSeason.Force.AUTO, SnowSeason.Force.of("junk"));
        assertEquals(SnowSeason.Force.ON, SnowSeason.Force.of(" ON "));
        assertEquals("off", SnowSeason.Force.OFF.word());
        assertEquals(MonthDay.of(12, 1), SnowSeason.parse("12-01"));
        assertEquals(MonthDay.of(1, 6), SnowSeason.parse("1/6"));
        assertNull(SnowSeason.parse("13-01"));
        assertNull(SnowSeason.parse("Christmas"));
        assertEquals("01-06", SnowSeason.text(MonthDay.of(1, 6)));
        assertEquals("1 Dec - 6 Jan", SnowSeason.windowText(from, to));
    }

    // ---- a round ---------------------------------------------------------------------------------------------------

    private static SnowRound everyone(long now) {
        return new SnowRound(Mode.EVERYONE, List.of(new Member(DAD, "Dad", false, null),
                new Member(LILAH, "Lilah", false, null), new Member(PIP, "Pip", true, null)), now, 120_000, 8_000);
    }

    @Test
    void aRoundCountsDownThrowsAndCelebrates() {
        long t = 1_000_000;
        SnowRound r = everyone(t);
        assertEquals(Phase.COUNTDOWN, r.phase());
        assertFalse(r.canThrow(LILAH), "not before Go");
        assertEquals(Hit.NONE, r.hit(DAD, LILAH, t + 10), "nothing counts in the countdown");
        assertEquals(List.of(), r.tick(t + 2_999));
        assertEquals(List.of(new Event(Event.Kind.GO)), r.tick(t + 3_000));
        assertEquals(Phase.PLAY, r.phase());
        assertTrue(r.canThrow(LILAH));
        assertEquals(120_000, r.left(t + 3_000));
        assertEquals(0.5, r.played(t + 63_000), 1e-9);
        assertEquals(List.of(new Event(Event.Kind.ENDED)), r.tick(t + 123_000));
        assertEquals(Phase.END, r.phase());
        assertEquals(SnowRound.Outcome.FINISHED, r.outcome());
        assertFalse(r.canThrow(LILAH), "no throwing in the celebration");
        assertEquals(List.of(new Event(Event.Kind.DONE)), r.tick(t + 131_000));
        assertEquals(Phase.DONE, r.phase());
        assertEquals(List.of(), r.tick(t + 200_000), "done is done");
    }

    @Test
    void aHitIsAPointAndAFrostyMomentKeepsALittleOneFromBeingBuried() {
        long t = 0;
        SnowRound r = everyone(t);
        r.tick(3_000);
        assertEquals(Hit.POINT, r.hit(LILAH, DAD, 5_000), "Lilah gets Dad");
        assertEquals(1, r.score(LILAH));
        assertTrue(r.frosty(DAD, 5_500), "Dad sparkles for a moment");
        assertEquals(Hit.FROSTY, r.hit(PIP, DAD, 5_500), "a second snowball on him then is only a puff");
        assertEquals(0, r.score(PIP));
        assertEquals(Hit.POINT, r.hit(PIP, DAD, 6_000), "a second later he can be hit again");
        assertEquals(3, r.hitsTaken(DAD), "three reached him, the frosty one included");
        assertEquals(Hit.FRIEND, r.hit(LILAH, LILAH, 7_000), "nobody scores on themselves");
        assertEquals(Hit.NONE, r.hit(LILAH, UUID.randomUUID(), 7_000), "someone not in the round: nothing");
        assertEquals(Set.of(LILAH, PIP), r.winners(), "a tie at the top: both win");
        assertEquals(Hit.POINT, r.hit(LILAH, PIP, 8_000));
        assertEquals(Set.of(LILAH), r.winners());
        assertNull(r.winningTeam(), "no sides");
    }

    @Test
    void nothingScoredMeansEveryoneWins() {
        SnowRound r = everyone(0);
        r.tick(3_000);
        assertEquals(Set.of(DAD, LILAH, PIP), r.winners());
    }

    @Test
    void redAgainstGreenScoresForTheSideAndNeverOnAFriend() {
        SnowRound r = new SnowRound(Mode.TEAMS, List.of(new Member(DAD, "Dad", false, Team.RED),
                new Member(LILAH, "Lilah", false, Team.RED), new Member(PIP, "Pip", true, Team.GREEN),
                new Member(MOSS, "Moss", true, Team.GREEN)), 0, 60_000, 5_000);
        r.tick(3_000);
        assertEquals(Hit.FRIEND, r.hit(DAD, LILAH, 4_000), "Dad's snowball on Lilah is nothing");
        assertEquals(0, r.hitsTaken(LILAH));
        assertEquals(Hit.POINT, r.hit(LILAH, PIP, 4_000));
        assertEquals(Hit.POINT, r.hit(DAD, MOSS, 4_100));
        assertEquals(Hit.POINT, r.hit(PIP, DAD, 4_200));
        assertEquals(2, r.teamScore(Team.RED));
        assertEquals(1, r.teamScore(Team.GREEN));
        assertEquals(Team.RED, r.winningTeam());
        assertEquals(Set.of(DAD, LILAH), r.winners(), "the whole side wins, Lilah too");
        assertEquals(Hit.POINT, r.hit(MOSS, LILAH, 5_000));
        assertNull(r.winningTeam(), "a tie");
        assertEquals(Set.of(DAD, LILAH, PIP, MOSS), r.winners(), "both sides win a tie");
        assertTrue(r.friends(PIP, MOSS));
        assertFalse(r.friends(PIP, DAD));
    }

    @Test
    void theRoundGoesOnWhileAPlayerIsInAndStopsWithTheLast() {
        SnowRound r = everyone(0);
        r.tick(3_000);
        r.hit(DAD, PIP, 4_000);
        assertEquals(List.of(), r.leave(DAD, 5_000), "Dad goes home: Lilah plays on with Pip");
        assertFalse(r.in(DAD));
        assertEquals(Phase.PLAY, r.phase());
        assertEquals(Hit.NONE, r.hit(PIP, DAD, 6_000), "nobody can hit someone who left");
        assertEquals(Set.of(LILAH, PIP), r.winners(), "only those still in can win");
        assertEquals(List.of(), r.leave(DAD, 6_000), "leaving twice is nothing");
        assertEquals(List.of(new Event(Event.Kind.DONE)), r.leave(LILAH, 7_000), "the last player gone: it stops");
        assertEquals(Phase.DONE, r.phase());
        assertEquals(SnowRound.Outcome.STOPPED, r.outcome(), "nothing to celebrate");
        assertEquals(List.of(), r.abandon(8_000));
    }

    @Test
    void anAbandonedRoundIsDoneAtOnce() {
        SnowRound r = everyone(0);
        assertEquals(List.of(new Event(Event.Kind.DONE)), r.abandon(100));
        assertEquals(Phase.DONE, r.phase());
        assertEquals(SnowRound.Outcome.STOPPED, r.outcome());
    }

    // ---- snowballs -------------------------------------------------------------------------------------------------

    @Test
    void snowballsComeBackOneEveryTwoSecondsUpToSixteen() {
        SnowAmmo a = new SnowAmmo(8, 16, 2_000, 0);
        assertEquals(8, a.count());
        assertTrue(a.take(0));
        assertFalse(a.take(100), "not two in the same breath");
        assertTrue(a.take(300), "a steady stream while the button is held");
        assertEquals(6, a.count());
        a.refill(1_999);
        assertEquals(6, a.count());
        a.refill(2_000);
        assertEquals(7, a.count(), "+1 after two seconds");
        a.refill(9_000);
        assertEquals(10, a.count(), "+1 every two seconds");
        a.refill(60_000);
        assertEquals(16, a.count(), "never more than the most");
        a.refill(600_000);
        assertEquals(16, a.count());
        assertEquals(0, a.untilNext(600_000));
        assertTrue(a.take(600_000));
        assertEquals(2_000, a.untilNext(600_000), "a full hand starts filling from the first throw, not before");
        a.refill(601_999);
        assertEquals(15, a.count());
        a.refill(602_000);
        assertEquals(16, a.count());
    }

    @Test
    void anEmptyHandWaitsForTheNextSnowball() {
        SnowAmmo a = new SnowAmmo(1, 16, 2_000, 0);
        assertTrue(a.take(0));
        assertFalse(a.ready(500), "none left");
        assertFalse(a.take(1_000));
        assertTrue(a.take(2_000), "the next one came");
        assertEquals(0, new SnowAmmo(0, 16, 2_000, 0).count());
        assertEquals(16, new SnowAmmo(40, 16, 2_000, 0).count(), "never more than the most");
    }

    // ---- the setup -------------------------------------------------------------------------------------------------

    @Test
    void theSetupStartsWithAHelperAndFillsTheEmptierSide() {
        SnowLobby l = new SnowLobby(true);
        assertEquals(1, l.helpers(), "a child alone has someone to throw at");
        assertEquals(SnowLobby.Why.NOBODY, l.plan(true, 3).why());
        l.join(LILAH, "Lilah");
        assertFalse(l.join(LILAH, "Lilah"), "once");
        assertNull(l.plan(true, 3).why(), "Lilah and a helper: go");
        assertEquals(SnowLobby.Why.NEED_TWO, l.plan(false, 3).why(), "alone with the helpers off: not yet");
        l.join(DAD, "Dad");
        assertEquals(Mode.EVERYONE, l.mode());
        l.mode(Mode.TEAMS);
        l.helpers(3, 3);
        SnowLobby.Plan p = l.plan(true, 3);
        assertNull(p.why());
        assertEquals(List.of(Team.GREEN, Team.GREEN, Team.GREEN), p.helpers(),
                "Lilah and Dad on red against three helpers on green");
        l.team(DAD, Team.GREEN);
        assertEquals(List.of(Team.GREEN, Team.RED, Team.GREEN), l.plan(true, 3).helpers(),
                "each helper to the emptier side");
        l.helpers(0, 3);
        l.team(DAD, Team.RED);
        assertEquals(SnowLobby.Why.NEED_OTHER_SIDE, l.plan(true, 3).why(), "both on red and no helpers: not yet");
        l.helpers(9, 3);
        assertEquals(3, l.helpers(), "three at most");
        l.helpers(-2, 3);
        assertEquals(0, l.helpers());
        assertEquals(SnowLobby.DEFAULT_MINUTES, l.minutes());
        l.minutes(5);
        assertEquals(5, l.minutes());
        l.minutes(4);
        assertEquals(5, l.minutes(), "only 2, 3 or 5");
        assertTrue(l.leave(DAD));
        assertFalse(l.leave(DAD));
        assertEquals(List.of(LILAH), l.players());
        assertEquals(0, new SnowLobby(false).helpers(), "no helper when they can't play");
    }
}
