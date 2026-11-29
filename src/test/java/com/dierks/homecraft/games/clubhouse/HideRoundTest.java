package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, Hide and Seek's round (the owner's daughter: "is there a way to play hide and seek"): counting, then looking,
 * then the end; who may find whom; and a player who leaves, at every point, only being out of it.
 */
class HideRoundTest {

    private static final UUID DAD = UUID.nameUUIDFromBytes("dad".getBytes());
    private static final UUID LILAH = UUID.nameUUIDFromBytes("lilah".getBytes());
    private static final UUID MUM = UUID.nameUUIDFromBytes("mum".getBytes());
    private static final UUID PIP = UUID.nameUUIDFromBytes("pip".getBytes());
    private static final long COUNT = 30_000;
    private static final long SEEK = 180_000;
    private static final long END = 8_000;

    private static HideRound.Cast real(UUID id, String name) {
        return new HideRound.Cast(id, name, false);
    }

    private static HideRound round(UUID seeker, UUID... hiders) {
        List<HideRound.Cast> hs = new java.util.ArrayList<>();
        for (UUID h : hiders) {
            hs.add(new HideRound.Cast(h, h.equals(PIP) ? "Pip" : "x", h.equals(PIP)));
        }
        return new HideRound(HideArea.PARTY, new HideRound.Cast(seeker, "s", seeker.equals(PIP)), hs, 0, COUNT, SEEK,
                END, true);
    }

    private static List<HideRound.Event.Kind> kinds(List<HideRound.Event> ev) {
        return ev.stream().map(HideRound.Event::kind).toList();
    }

    @Test
    void itCountsThenLooksThenEndsWhenEveryoneIsFound() {
        HideRound r = round(DAD, LILAH);
        assertEquals(HideRound.Phase.COUNT, r.phase());
        assertTrue(r.counting(DAD), "the looker is kept still with eyes covered while counting");
        assertFalse(r.counting(LILAH));
        assertTrue(r.playing());
        assertTrue(r.find(LILAH, DAD, 1_000).isEmpty(), "nobody is found while counting");
        assertEquals(29_000, r.left(1_000));
        assertTrue(r.tick(29_999).isEmpty());

        assertEquals(List.of(HideRound.Event.Kind.SEEKING), kinds(r.tick(COUNT)));
        assertEquals(HideRound.Phase.SEEK, r.phase());
        assertFalse(r.counting(DAD), "eyes open");
        assertTrue(r.canFind(DAD));
        assertFalse(r.canFind(LILAH), "a hider can't find anyone");
        assertTrue(r.find(LILAH, LILAH, COUNT + 1).isEmpty());

        List<HideRound.Event> ev = r.find(LILAH, DAD, COUNT + 5_000);
        assertEquals(List.of(HideRound.Event.Kind.FOUND, HideRound.Event.Kind.ENDED), kinds(ev));
        assertEquals(LILAH, ev.get(0).who());
        assertEquals(DAD, ev.get(0).by());
        assertEquals(HideRound.Outcome.ALL_FOUND, r.outcome());
        assertEquals(HideRound.Phase.END, r.phase());
        assertFalse(r.playing(), "nobody is kept in the area while cheering");
        assertTrue(r.find(LILAH, DAD, COUNT + 5_001).isEmpty(), "found once");
        assertEquals(List.of(HideRound.Event.Kind.DONE), kinds(r.tick(COUNT + 5_000 + END)));
        assertEquals(HideRound.Phase.DONE, r.phase());
    }

    @Test
    void theTimeRunningOutIsAWinForTheHidersStillHidden() {
        HideRound r = round(DAD, LILAH, MUM);
        r.tick(COUNT);
        r.find(MUM, DAD, COUNT + 1_000);
        assertEquals(1, r.hidden().size());
        assertEquals(List.of(HideRound.Event.Kind.ENDED), kinds(r.tick(COUNT + SEEK)));
        assertEquals(HideRound.Outcome.TIME_UP, r.outcome());
        assertEquals(List.of(r.member(LILAH)), r.hidden(), "Lilah won: she is the one still hidden");
    }

    @Test
    void theFoundHelpLookAndOnlyWhileLooking() {
        HideRound r = round(DAD, LILAH, MUM);
        r.tick(COUNT);
        r.find(LILAH, DAD, COUNT + 1);
        assertTrue(r.canFind(LILAH), "found, she helps look");
        assertEquals(2, r.finders().size());
        List<HideRound.Event> ev = r.find(MUM, LILAH, COUNT + 2);
        assertEquals(HideRound.Event.Kind.FOUND, ev.get(0).kind());
        assertEquals(HideRound.Outcome.ALL_FOUND, r.outcome());
        assertTrue(r.finders().isEmpty(), "nobody finds anybody once it's over");

        HideRound watching = new HideRound(HideArea.PARTY, real(DAD, "Dad"), List.of(real(LILAH, "Lilah"),
                real(MUM, "Mum")), 0, COUNT, SEEK, END, false);
        watching.tick(COUNT);
        watching.find(LILAH, DAD, COUNT + 1);
        assertFalse(watching.canFind(LILAH), "with found_helps off, the found watch");
    }

    @Test
    void aPlayerWhoLeavesIsJustOut() {
        HideRound r = round(DAD, LILAH, MUM);
        assertTrue(r.leave(MUM, 1_000).isEmpty(), "a hider leaving while counting: the round goes on");
        assertFalse(r.in(MUM));
        assertEquals(HideRound.Role.OUT, r.member(MUM).role());
        assertTrue(r.leave(MUM, 1_001).isEmpty(), "out once");
        r.tick(COUNT);
        assertEquals(HideRound.Phase.SEEK, r.phase());
        assertEquals(1, r.hidden().size());
        List<HideRound.Event> ev = r.leave(LILAH, COUNT + 1);
        assertEquals(List.of(HideRound.Event.Kind.ENDED), kinds(ev), "the last hider gone: nobody left to find");
        assertEquals(HideRound.Outcome.TOO_FEW, r.outcome(), "nobody was found, so nobody is cheered for finding");
    }

    @Test
    void aLookerWhoLeavesHandsOverToSomeoneFoundOrTheRoundEnds() {
        HideRound r = round(DAD, LILAH, MUM);
        r.tick(COUNT);
        r.find(LILAH, DAD, COUNT + 1);
        List<HideRound.Event> ev = r.leave(DAD, COUNT + 2);
        assertEquals(List.of(HideRound.Event.Kind.NEW_SEEKER), kinds(ev));
        assertEquals(LILAH, r.seeker(), "Lilah was found first: she looks now");
        assertEquals(HideRound.Role.SEEKER, r.member(LILAH).role());
        assertTrue(r.canFind(LILAH));
        r.find(MUM, LILAH, COUNT + 3);
        assertEquals(HideRound.Outcome.ALL_FOUND, r.outcome());

        HideRound early = round(DAD, LILAH);
        assertEquals(List.of(HideRound.Event.Kind.ENDED), kinds(early.leave(DAD, 1_000)),
                "the looker gone while counting, nobody found yet: the round ends");
        assertEquals(HideRound.Outcome.TOO_FEW, early.outcome());
    }

    @Test
    void aRoundWithOnlyNpcHelpersLeftEndsAtOnce() {
        HideRound r = round(PIP, LILAH);
        assertTrue(r.npcSeeker());
        r.tick(COUNT);
        assertEquals(List.of(HideRound.Event.Kind.ENDED), kinds(r.leave(LILAH, COUNT + 1)));
        assertEquals(HideRound.Outcome.TOO_FEW, r.outcome());
        assertFalse(r.anyReal());

        HideRound helpers = round(DAD, PIP);
        helpers.tick(COUNT);
        assertEquals(List.of(HideRound.Event.Kind.ENDED), kinds(helpers.leave(DAD, COUNT + 1)),
                "Dad looked for an NPC helper and went home: nobody real is left");
        helpers.tick(COUNT + 1);
        assertEquals(HideRound.Phase.END, helpers.phase());
        assertEquals(List.of(HideRound.Event.Kind.DONE), kinds(helpers.tick(COUNT + 1 + END)));
    }

    @Test
    void anNpcLookerFindsAndAnNpcHiderIsFound() {
        HideRound r = round(PIP, LILAH);
        r.tick(COUNT);
        assertTrue(r.canFind(PIP), "the NPC looker finds as a player does");
        List<HideRound.Event> ev = r.find(LILAH, PIP, COUNT + 40_000);
        assertEquals(HideRound.Event.Kind.FOUND, ev.get(0).kind());
        assertEquals(COUNT + 40_000, r.member(LILAH).foundAt());
        assertEquals(PIP, r.member(LILAH).foundBy());

        HideRound mine = round(LILAH, PIP);
        mine.tick(COUNT);
        assertFalse(mine.find(PIP, LILAH, COUNT + 1).isEmpty(), "Lilah finds the helper");
    }

    @Test
    void abandoningGoesStraightToDoneAndTheClockAndProgressRead() {
        HideRound r = round(DAD, LILAH);
        r.tick(COUNT);
        assertEquals(0.5, r.progress(COUNT + SEEK / 2), 1e-9);
        assertEquals(SEEK / 2, r.seeking(COUNT + SEEK / 2));
        r.abandon(COUNT + 10);
        assertEquals(HideRound.Phase.DONE, r.phase());
        assertEquals(HideRound.Outcome.TOO_FEW, r.outcome());
        assertTrue(r.tick(COUNT + SEEK * 2).isEmpty(), "nothing more ever happens");
        assertNotNull(r.member(DAD));
    }

    @Test
    void aRoundNeedsALookerAndSomeoneElse() {
        assertThrows(IllegalArgumentException.class, () -> round(DAD));
        assertThrows(IllegalArgumentException.class, () -> round(DAD, DAD));
    }
}
