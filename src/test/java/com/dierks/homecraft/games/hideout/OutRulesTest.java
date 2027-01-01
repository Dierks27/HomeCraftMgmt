package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.hideout.OutRules.Sight;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a round outside allows, and when the night sight comes and goes. */
class OutRulesTest {

    @Test
    void nothingHurtsButTheVoidAndKill() {
        EnumSet<DamageCause> hurts = EnumSet.allOf(DamageCause.class);
        hurts.removeIf(OutRules::spares);
        assertEquals(EnumSet.of(DamageCause.VOID, DamageCause.KILL), hurts);
    }

    @Test
    void doorsWorkAndNothingThatChangesTheHomeDoes() {
        for (String yes : List.of("OAK_DOOR", "IRON_DOOR", "CHERRY_TRAPDOOR", "BIRCH_FENCE_GATE", "LEVER", "STONE_BUTTON")) {
            assertTrue(OutRules.usable(yes), yes);
        }
        for (String no : List.of("CHEST", "RED_BED", "FLOWER_POT", "CAKE", "ITEM_FRAME", "NOTE_BLOCK", "CANDLE", "DRAGON_EGG", "")) {
            assertFalse(OutRules.usable(no), no);
        }
    }

    @Test
    void aCommandTakesOneOutAndAPearlDoesNot() {
        assertTrue(OutRules.away(TeleportCause.COMMAND));
        assertTrue(OutRules.away(TeleportCause.PLUGIN));
        assertFalse(OutRules.away(TeleportCause.ENDER_PEARL));
        assertFalse(OutRules.away(TeleportCause.DISMOUNT));
    }

    @Test
    void nobodyIsEverPutBackOntoAnythingButGoodGround() {
        assertTrue(OutRules.standsWell(true, false, false, "SHORT_GRASS", "GRASS_BLOCK", true));
        assertFalse(OutRules.standsWell(false, false, false, "AIR", "GRASS_BLOCK", true), "in the air");
        assertFalse(OutRules.standsWell(true, true, false, "WATER", "SAND", true), "in the water");
        assertFalse(OutRules.standsWell(true, false, true, "AIR", "STONE", true), "burning");
        assertFalse(OutRules.standsWell(true, false, false, "AIR", "OAK_FENCE", false), "on a fence");
        for (String hot : List.of("MAGMA_BLOCK", "CACTUS", "LAVA", "POWDER_SNOW")) {
            assertFalse(OutRules.standsWell(true, false, false, "AIR", hot, true), hot);
        }
        assertFalse(OutRules.standsWell(true, false, false, "SWEET_BERRY_BUSH", "DIRT", true));
        assertFalse(OutRules.standsWell(true, false, false, "SOUL_FIRE", "SOUL_SAND", true));
    }

    @Test
    void whoeverIsStillBesideTheLookerAtTheEndOfTheCountCanRun() {
        assertFalse(OutRules.setOff(0, 0), "never found before the looker has gone a step");
        assertFalse(OutRules.setOff(2.9, 4_900));
        assertTrue(OutRules.setOff(3, 0));
        assertTrue(OutRules.setOff(0, 5_000));
        assertFalse(OutRules.run(7, 23, 2), "they have a moment first");
        assertTrue(OutRules.run(8, 22, 2));
        assertFalse(OutRules.run(9, 21, 2), "not every second");
        assertTrue(OutRules.run(14, 16, 7.9));
        assertFalse(OutRules.run(14, 16, 8), "far enough");
        assertFalse(OutRules.run(26, 3, 2), "too late to run");
    }

    @Test
    void theEndIsSeenBeforeTheScreenComes() {
        assertFalse(OutRules.seenTheEnd(true, 7_999, 8_000, true));
        assertTrue(OutRules.seenTheEnd(true, 8_000, 8_000, true), "everybody found: a cheer");
        assertFalse(OutRules.seenTheEnd(false, 8_000, 8_000, false), "they are still on their way to each other");
        assertTrue(OutRules.seenTheEnd(false, 8_000, 8_000, true), "they have met");
        assertTrue(OutRules.seenTheEnd(false, 15_000, 8_000, false));
        assertFalse(OutRules.seenTheEnd(false, 15_000, 20_000, false), "as long as the owner wants it");
    }

    @Test
    void theNightSightComesInTheDarkAndTheirOwnIsLetBe() {
        int all = OutRules.SIGHT_TICKS;
        assertEquals(Sight.GIVE, OutRules.sight(true, false, 0, 3));
        assertEquals(Sight.LEAVE, OutRules.sight(true, true, all - 20, 3), "a moment ago");
        assertEquals(Sight.GIVE, OutRules.sight(true, true, all - 80, 3), "again long before it flickers");
        assertEquals(Sight.LEAVE, OutRules.sight(true, false, 0, 14), "broad daylight");
        assertEquals(Sight.GIVE, OutRules.sight(true, true, 200, 9), "by a torch: it stays");
        assertEquals(Sight.TAKE, OutRules.sight(true, true, 200, 14), "out in the light: off");
        assertEquals(Sight.LEAVE, OutRules.sight(false, false, 0, 0), "switched off");
        assertEquals(Sight.LEAVE, OutRules.sight(true, false, 100, 0), "their own, short as it is");
        assertEquals(Sight.LEAVE, OutRules.sight(true, true, 3600, 14), "a potion drunk in the round");
        assertEquals(Sight.LEAVE, OutRules.sight(true, true, -1, 14), "for ever: a beacon of their own");
        assertTrue(OutRules.takesSight(true, 120));
        assertFalse(OutRules.takesSight(true, 3600));
        assertFalse(OutRules.takesSight(true, -1));
        assertFalse(OutRules.takesSight(false, 120));
    }
}
