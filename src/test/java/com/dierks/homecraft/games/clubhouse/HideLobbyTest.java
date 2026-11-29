package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, Hide and Seek's setup: who is in, and who looks when Go is tapped. Usually Dad and Lilah, sometimes a few
 * more, and Lilah on her own with NPC helpers.
 */
class HideLobbyTest {

    private static final UUID DAD = UUID.nameUUIDFromBytes("dad".getBytes());
    private static final UUID LILAH = UUID.nameUUIDFromBytes("lilah".getBytes());
    private static final UUID MUM = UUID.nameUUIDFromBytes("mum".getBytes());

    @Test
    void lilahAloneHidesFromAHelperOrLooksForHelpers() {
        HideLobby l = new HideLobby(true);
        assertEquals(HideLobby.Seeker.HELPER, l.seeker(), "with NPCs welcome, a helper looks by default");
        assertTrue(l.join(LILAH, "Lilah"));
        assertFalse(l.join(LILAH, "Lilah"), "in once");
        HideLobby.Plan p = l.cast(LILAH, true, 3, new Random(1));
        assertNull(p.why());
        assertTrue(p.cast().npcSeeker());
        assertEquals(List.of(LILAH), p.cast().hiders());

        l.seeker(HideLobby.Seeker.ME, LILAH);
        assertEquals(HideLobby.Why.NO_HIDER, l.cast(LILAH, true, 3, new Random(1)).why(),
                "she looks, and nobody hides yet");
        l.helpers(2, 3);
        p = l.cast(LILAH, true, 3, new Random(1));
        assertEquals(LILAH, p.cast().seeker());
        assertEquals(2, p.cast().npcHiders());
        assertTrue(p.cast().hiders().isEmpty());

        l.helpers(9, 3);
        assertEquals(3, l.helpers(), "three helpers at most");
        assertEquals(HideLobby.Why.NO_HIDER, l.cast(LILAH, false, 3, new Random(1)).why(),
                "NPCs not welcome: no helper hides, so Lilah has nobody to look for");
    }

    @Test
    void dadAndLilahTakeTurnsWithSomeoneElse() {
        HideLobby l = new HideLobby(false);
        assertEquals(HideLobby.Seeker.SOMEONE, l.seeker(), "no NPCs: someone else looks by default");
        l.join(DAD, "Dad");
        l.join(LILAH, "Lilah");
        assertEquals(DAD, l.chooser(), "the first one in chose");
        HideLobby.Plan p = l.cast(DAD, false, 3, new Random(1));
        assertEquals(LILAH, p.cast().seeker(), "someone else than Dad: Lilah");
        assertEquals(List.of(DAD), p.cast().hiders());
        l.started(LILAH);

        l.seeker(HideLobby.Seeker.SOMEONE, LILAH);
        assertEquals(DAD, l.cast(LILAH, false, 3, new Random(1)).cast().seeker(), "Lilah tapped someone else: Dad");

        l.seeker(HideLobby.Seeker.ME, LILAH);
        assertEquals(LILAH, l.cast(DAD, false, 3, new Random(1)).cast().seeker(),
                "\"me\" is whoever tapped it, whoever taps Go");
    }

    @Test
    void someoneElseIsNotTheLastLookerWhenThereIsAChoice() {
        HideLobby l = new HideLobby(false);
        l.join(DAD, "Dad");
        l.join(LILAH, "Lilah");
        l.join(MUM, "Mum");
        l.started(LILAH);
        for (int seed = 0; seed < 20; seed++) {
            assertEquals(MUM, l.cast(DAD, false, 3, new Random(seed)).cast().seeker(),
                    "Lilah looked last time: Mum looks now");
        }
    }

    @Test
    void someoneElseWithNobodyElseInIsAHelperOrMe() {
        HideLobby l = new HideLobby(true);
        l.join(DAD, "Dad");
        l.seeker(HideLobby.Seeker.SOMEONE, DAD);
        l.helpers(1, 3);
        assertTrue(l.cast(DAD, true, 3, new Random(1)).cast().npcSeeker(), "nobody else: a helper looks");
        HideLobby.Cast me = l.cast(DAD, false, 3, new Random(1)).cast();
        assertNull(me, "no helpers welcome and nobody else: nobody can hide");
        l.seeker(HideLobby.Seeker.HELPER, DAD);
        assertEquals(HideLobby.Why.NO_HIDER, l.cast(DAD, false, 3, new Random(1)).why(),
                "a helper chosen while NPCs aren't welcome is someone else, and Dad alone can't play that");
    }

    @Test
    void leavingHandsTheChoiceOnAndAnEmptySetupCantStart() {
        HideLobby l = new HideLobby(true);
        assertEquals(HideLobby.Why.NOBODY, l.cast(DAD, true, 3, new Random(1)).why());
        l.join(DAD, "Dad");
        l.join(LILAH, "Lilah");
        assertTrue(l.leave(DAD));
        assertFalse(l.leave(DAD));
        assertEquals(LILAH, l.chooser());
        assertEquals(List.of(LILAH), l.players());
        l.area(HideArea.CLUBHOUSE);
        assertEquals(HideArea.CLUBHOUSE, l.area());
        l.area(null);
        assertEquals(HideArea.CLUBHOUSE, l.area(), "kept");
        assertTrue(l.leave(LILAH));
        assertTrue(l.empty());
    }
}
