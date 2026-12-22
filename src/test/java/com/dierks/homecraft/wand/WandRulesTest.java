package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.WandRules.Click;
import com.dierks.homecraft.wand.WandRules.Refusal;
import com.dierks.homecraft.wand.WandRules.SizeEnd;
import com.dierks.homecraft.wand.WandRules.SizeStep;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Magic Wand's rules as pure logic: nothing in an HCM game, nothing where she couldn't build, a held button never
 * spams, and the two spells that change something (a size, a sheep's colour) put it back on every way out.
 */
class WandRulesTest {

    // ---- may this cast? ----------------------------------------------------------------------------------------------

    private static Refusal cast(boolean enabled, boolean inGame, boolean gamesWorld, boolean world, boolean perm,
                                Spell spell, boolean on, boolean learned, long left) {
        return WandRules.cast(enabled, inGame, gamesWorld, world, perm, spell, on, learned, left);
    }

    @Test
    void aCastGoesWhenEverythingIsRight() {
        assertNull(cast(true, false, false, true, true, Spell.SPARKLE, true, true, 0));
        assertNull(cast(true, false, false, true, true, Spell.SPARKLE, true, true, -5));
    }

    @Test
    void neverInAnHcmGame() {
        // whatever else is true: in a session, or in a Games world, nothing of the wand happens
        for (Spell s : Spell.values()) {
            assertSame(Refusal.IN_GAME, cast(true, true, false, true, true, s, true, true, 0), s.id());
            assertSame(Refusal.IN_GAME, cast(true, false, true, true, true, s, true, true, 0), s.id());
            assertSame(Refusal.IN_GAME, cast(true, true, true, false, false, s, false, false, 9_000), s.id());
        }
        assertSame(Refusal.IN_GAME, cast(true, true, false, true, true, null, false, false, 0));
    }

    @Test
    void theRefusalsInOrder() {
        assertSame(Refusal.OFF, cast(false, true, true, false, false, null, false, false, 100), "off comes first");
        assertSame(Refusal.WORLD, cast(true, false, false, false, false, null, false, false, 100));
        assertSame(Refusal.NO_PERMISSION, cast(true, false, false, true, false, null, false, false, 100));
        assertSame(Refusal.NO_SPELL, cast(true, false, false, true, true, null, true, true, 0));
        assertSame(Refusal.SPELL_OFF, cast(true, false, false, true, true, Spell.GROW, false, true, 0));
        assertSame(Refusal.NOT_LEARNED, cast(true, false, false, true, true, Spell.GROW, true, false, 0));
        assertSame(Refusal.COOLDOWN, cast(true, false, false, true, true, Spell.GROW, true, true, 1));
    }

    // ---- what a click is ---------------------------------------------------------------------------------------------

    @Test
    void theWandCastsFromTheMainHandOnly() {
        assertSame(Click.NONE, WandRules.click(false, true, false, false, false, false), "not a wand");
        assertSame(Click.NONE, WandRules.click(true, false, false, false, false, false), "the off hand never casts");
        assertSame(Click.CAST, WandRules.click(true, true, false, false, false, false), "in the air");
        assertSame(Click.CAST, WandRules.click(true, true, true, false, false, false), "at a plain block");
        assertSame(Click.CAST, WandRules.click(true, true, false, false, true, false), "sneaking");
    }

    @Test
    void aChestStillOpensAndNothingEverTakesTheWand() {
        assertSame(Click.BLOCK, WandRules.click(true, true, true, true, false, false), "a chest, a door: it answers");
        assertSame(Click.CAST, WandRules.click(true, true, true, true, true, false),
                "sneaking, vanilla would use the wand on it: a cast instead");
        assertSame(Click.BLOCK, WandRules.click(true, true, true, false, false, true), "one of HCM's blocks");
        assertSame(Click.BLOCK, WandRules.click(true, true, true, false, true, true), "sneaking or not");
        // anything else that could take the item (a shelf, a pot, a frame) is not a block that answers: a cast,
        // and a cast cancels the click
        assertSame(Click.CAST, WandRules.click(true, true, true, false, false, false));
    }

    // ---- the cooldown ------------------------------------------------------------------------------------------------

    @Test
    void theCooldownCountsDown() {
        assertEquals(0, WandRules.left(null, 1_000), "never cast: ready");
        assertEquals(500, WandRules.left(1_500L, 1_000));
        assertEquals(0, WandRules.left(1_000L, 1_000));
        assertEquals(0, WandRules.left(900L, 1_000));
        assertEquals(0, WandRules.sweepTicks(0));
        assertEquals(1, WandRules.sweepTicks(1), "any wait shows");
        assertEquals(20, WandRules.sweepTicks(1_000));
        assertEquals(21, WandRules.sweepTicks(1_001), "rounded up: the sweep is never over before the wait");
        assertEquals(600, WandRules.sweepTicks(30_000));
    }

    @Test
    void aHeldButtonNeverTicksAtHer() {
        // a held right button clicks five times a second: one soft "not yet", then quiet
        long cooldown = 30_000;
        assertTrue(WandRules.saysNotYet(20_000, cooldown, Long.MAX_VALUE), "the first click in the wait says so");
        assertFalse(WandRules.saysNotYet(19_800, cooldown, 200), "the next, a moment later, doesn't");
        assertFalse(WandRules.saysNotYet(19_000, cooldown, WandRules.NOT_YET_GAP_MS - 1));
        assertTrue(WandRules.saysNotYet(18_000, cooldown, WandRules.NOT_YET_GAP_MS));
        assertFalse(WandRules.saysNotYet(400, cooldown, Long.MAX_VALUE), "nearly ready: nothing to tell");
        // a short spell (Sparkle, a second) never says it at all: holding the button just casts again and again
        assertFalse(WandRules.saysNotYet(900, 1_000, Long.MAX_VALUE));
        assertFalse(WandRules.saysNotYet(1_900, 2_000, Long.MAX_VALUE));
        assertTrue(WandRules.saysNotYet(2_900, WandRules.NOT_YET_FROM_MS, Long.MAX_VALUE));
        assertTrue(WandRules.FIZZLE_MS >= 500, "a spell that found nothing still waits a little");
    }

    // ---- the dial ----------------------------------------------------------------------------------------------------

    @Test
    void theDialTurnsTheWayTheWheelDoes() {
        assertEquals(0, WandRules.scroll(4, 4));
        assertEquals(1, WandRules.scroll(4, 5));
        assertEquals(-1, WandRules.scroll(4, 3));
        assertEquals(1, WandRules.scroll(8, 0), "round the end");
        assertEquals(-1, WandRules.scroll(0, 8));
        assertEquals(1, WandRules.scroll(7, 1), "a fast wheel, two slots in one go, still one way");
        assertEquals(-1, WandRules.scroll(1, 7));
        for (int from = 0; from < 9; from++) {
            for (int to = 0; to < 9; to++) {
                assertEquals(-WandRules.scroll(from, to), WandRules.scroll(to, from), from + " and " + to);
            }
        }
    }

    // ---- protection --------------------------------------------------------------------------------------------------

    @Test
    void nothingChangesWhereSheCouldNotBuild() {
        for (boolean builder : new boolean[]{true, false}) {
            // a picture in the air asks nothing, anywhere
            assertTrue(WandRules.mayTouch(Spell.Touch.NOTHING, false, false, builder));
            assertTrue(WandRules.mayTouch(Spell.Touch.SELF, true, false, builder));
            // someone else's sheep, on someone else's land: never
            assertFalse(WandRules.mayTouch(Spell.Touch.ANIMAL, false, false, builder));
            assertTrue(WandRules.mayTouch(Spell.Touch.ANIMAL, false, true, builder));
            // her own size is hers anywhere; an animal's only where she could build
            assertTrue(WandRules.mayTouch(Spell.Touch.SIZE, true, false, builder));
            assertFalse(WandRules.mayTouch(Spell.Touch.SIZE, false, false, builder));
            assertTrue(WandRules.mayTouch(Spell.Touch.SIZE, false, true, builder));
            // a crop: never in a protected spot
            assertFalse(WandRules.mayTouch(Spell.Touch.WORLD, false, false, builder));
        }
        assertTrue(WandRules.mayTouch(Spell.Touch.WORLD, false, true, true));
        assertFalse(WandRules.mayTouch(Spell.Touch.WORLD, false, true, false), "adventure mode grows nothing");
        for (Spell s : Spell.values()) {
            if (s.touch() == Spell.Touch.WORLD || s.touch() == Spell.Touch.ANIMAL) {
                assertFalse(WandRules.mayTouch(s.touch(), false, false, true), s.id() + " respects protection");
            }
        }
    }

    @Test
    void hcmsOwnMobsAreLeftAlone() {
        assertFalse(WandRules.hcmOwned(null));
        assertFalse(WandRules.hcmOwned(List.of()));
        assertFalse(WandRules.hcmOwned(List.of("minecraft:something", "otherplugin:pet")));
        assertFalse(WandRules.hcmOwned(List.of("homecraftmanagement:mob_artificial")), "bred on the farm");
        assertFalse(WandRules.hcmOwned(List.of("homecraftmanagement:muffler_hushed")));
        assertFalse(WandRules.hcmOwned(List.of("homecraftmanagement:wand_sheep", "homecraftmanagement:wand_size")),
                "the wand's own marks");
        assertTrue(WandRules.hcmOwned(List.of("homecraftmanagement:turkey_hunt")), "a turkey to catch");
        assertTrue(WandRules.hcmOwned(Arrays.asList(null, "homecraftmanagement:mob_artificial",
                "homecraftmanagement:game_mob")));
        assertTrue(WandKeys.ORDINARY.contains(WandKeys.SHEEP.getKey()));
        assertTrue(WandKeys.ORDINARY.contains(WandKeys.SIZE.getKey()));
        assertEquals("homecraftmanagement", WandKeys.WAND.getNamespace());

        assertTrue(WandRules.ordinaryAnimal(true, true, true, false, false));
        assertFalse(WandRules.ordinaryAnimal(false, true, true, false, false), "a player, a monster, a villager");
        assertFalse(WandRules.ordinaryAnimal(true, false, true, false, false), "dead");
        assertFalse(WandRules.ordinaryAnimal(true, true, false, false, false), "a showpiece with no mind of its own");
        assertFalse(WandRules.ordinaryAnimal(true, true, true, true, false), "one of HCM's");
        assertFalse(WandRules.ordinaryAnimal(true, true, true, false, true), "someone's ride");
    }

    // ---- sizes -------------------------------------------------------------------------------------------------------

    @Test
    void tinyAndGiant() {
        assertEquals(0.5, WandRules.scale(Spell.TINY, true));
        assertEquals(0.5, WandRules.scale(Spell.TINY, false));
        assertEquals(1.5, WandRules.scale(Spell.GIANT, true), "she has ceilings to mind");
        assertEquals(1.75, WandRules.scale(Spell.GIANT, false));
        assertEquals(1, WandRules.scale(Spell.SPARKLE, true));
        // a modifier multiplied on, never the base value: the Clubhouse's own shrinking stacks and comes off on its own
        assertEquals(-0.5, WandRules.modifier(0.5));
        assertEquals(0.75, WandRules.modifier(1.75));
        assertEquals(0, WandRules.modifier(1));
        assertSame(SizeStep.APPLY, WandRules.sizeStep(null, Spell.TINY));
        assertSame(SizeStep.UNDO, WandRules.sizeStep(Spell.TINY, Spell.TINY), "the same spell again puts it back");
        assertSame(SizeStep.APPLY, WandRules.sizeStep(Spell.TINY, Spell.GIANT), "the other one swaps");
        assertSame(SizeStep.UNDO, WandRules.sizeStep(Spell.GIANT, Spell.GIANT));
    }

    @Test
    void aSizeEndsOnEveryWayOut() {
        long until = 30_000;
        assertNull(WandRules.sizeEnds(1_000, until, true, false, true, false, true), "it goes on");
        assertSame(SizeEnd.TIMEOUT, WandRules.sizeEnds(30_000, until, true, false, true, false, true));
        assertSame(SizeEnd.TIMEOUT, WandRules.sizeEnds(99_000, until, true, false, true, false, true));
        assertSame(SizeEnd.GONE, WandRules.sizeEnds(1_000, until, false, false, true, false, true), "a quit");
        assertSame(SizeEnd.DEATH, WandRules.sizeEnds(1_000, until, true, true, true, false, true));
        assertSame(SizeEnd.WORLD_CHANGE, WandRules.sizeEnds(1_000, until, true, false, false, false, true));
        assertSame(SizeEnd.IN_GAME, WandRules.sizeEnds(1_000, until, true, false, true, true, true),
                "never tiny or a giant in a game");
        assertSame(SizeEnd.STOPPED, WandRules.sizeEnds(1_000, until, true, false, true, false, false));
        assertSame(SizeEnd.GONE, WandRules.sizeEnds(99_000, until, false, true, false, true, false),
                "gone comes first: there is nothing left to ask");
        // every reason there is has a way to happen
        assertEquals(new HashSet<>(List.of(SizeEnd.values())), new HashSet<>(List.of(SizeEnd.TIMEOUT, SizeEnd.RECAST,
                SizeEnd.GONE, SizeEnd.DEATH, SizeEnd.WORLD_CHANGE, SizeEnd.IN_GAME, SizeEnd.STOPPED)));
    }

    @Test
    void aSizeAlwaysComesOffButTinyWaitsForRoom() {
        for (SizeEnd why : SizeEnd.values()) {
            for (Spell size : new Spell[]{Spell.TINY, Spell.GIANT}) {
                assertTrue(WandRules.comesOffNow(why, size, true), why + " " + size + " with room");
            }
            assertTrue(WandRules.comesOffNow(why, Spell.GIANT, false), "getting smaller never needs room: " + why);
        }
        // Tiny, under a slab: the timer and a recast wait for room, so growing never pushes her into a wall
        assertFalse(WandRules.comesOffNow(SizeEnd.TIMEOUT, Spell.TINY, false));
        assertFalse(WandRules.comesOffNow(SizeEnd.RECAST, Spell.TINY, false));
        // but nothing else ever waits: a quit, a death, a game, a reload always put it back at once
        for (SizeEnd why : List.of(SizeEnd.GONE, SizeEnd.DEATH, SizeEnd.WORLD_CHANGE, SizeEnd.IN_GAME,
                SizeEnd.STOPPED)) {
            assertTrue(WandRules.comesOffNow(why, Spell.TINY, false), why.name());
        }
        assertFalse(WandRules.comesOffNow(null, Spell.TINY, true), "not over: nothing comes off");
    }

    // ---- the rainbow sheep -------------------------------------------------------------------------------------------

    @Test
    void aRainbowSheepGoesBackToExactlyItsOwnColour() {
        for (DyeColor own : DyeColor.values()) {
            String kept = WandRules.sheepKeeps(null, own);
            assertSame(own, WandRules.sheepColour(kept), "a " + own + " sheep is " + own + " again");
            // cast on again while it is a rainbow (it is some passing colour now): its own colour is still the one kept
            for (int step = 0; step < WandRules.RAINBOW.size(); step++) {
                assertEquals(kept, WandRules.sheepKeeps(kept, WandRules.rainbow(step)));
            }
        }
        assertSame(DyeColor.WHITE, WandRules.sheepColour(WandRules.sheepKeeps(null, null)), "a sheep with none is white");
        assertSame(DyeColor.BROWN, WandRules.sheepColour(WandRules.sheepKeeps("", DyeColor.BROWN)));
        assertSame(DyeColor.BROWN, WandRules.sheepColour(WandRules.sheepKeeps("NOT_A_COLOUR", DyeColor.BROWN)));
        assertNull(WandRules.sheepColour(null));
        assertNull(WandRules.sheepColour("  "));
        assertNull(WandRules.sheepColour("RAINBOW"), "an unreadable mark changes nothing");
        assertSame(DyeColor.LIGHT_GRAY, WandRules.sheepColour(" LIGHT_GRAY "));
    }

    @Test
    void shearsTakeTheSheepsOwnWool() {
        // the game picked the wool of the colour the sheep happened to show
        assertEquals("BLUE_WOOL", WandRules.ownWool("MAGENTA_WOOL", DyeColor.BLUE));
        assertEquals("LIGHT_BLUE_WOOL", WandRules.ownWool("RED_WOOL", DyeColor.LIGHT_BLUE));
        assertEquals("WHITE_WOOL", WandRules.ownWool("WHITE_WOOL", DyeColor.WHITE));
        // anything else among the drops is nobody's business
        assertEquals("STRING", WandRules.ownWool("STRING", DyeColor.BLUE));
        assertEquals("WOOL_CARPET", WandRules.ownWool("WOOL_CARPET", DyeColor.BLUE));
        assertEquals("RED_WOOL", WandRules.ownWool("RED_WOOL", null));
        assertNull(WandRules.ownWool(null, DyeColor.BLUE));
        for (DyeColor c : DyeColor.values()) {
            assertNotNull(org.bukkit.Material.getMaterial(WandRules.ownWool("WHITE_WOOL", c)), c.name());
        }
    }

    @Test
    void theRainbowGoesRoundAndEndsOnEveryWayOut() {
        assertEquals(WandRules.RAINBOW.size(), new HashSet<>(WandRules.RAINBOW).size(), "each colour once");
        assertTrue(WandRules.RAINBOW.size() >= 6);
        assertSame(WandRules.rainbow(0), WandRules.rainbow(WandRules.RAINBOW.size()));
        assertSame(WandRules.RAINBOW.getLast(), WandRules.rainbow(-1));
        for (int i = 0; i < 30; i++) {
            assertFalse(WandRules.rainbow(i) == WandRules.rainbow(i + 1), "it changes every step");
        }
        long until = 60_000;
        assertFalse(WandRules.rainbowEnds(59_999, until, true, false, true), "its minute isn't up");
        assertTrue(WandRules.rainbowEnds(60_000, until, true, false, true), "time");
        assertTrue(WandRules.rainbowEnds(1_000, until, false, false, true), "its chunk unloaded");
        assertTrue(WandRules.rainbowEnds(1_000, until, true, true, true), "it died");
        assertTrue(WandRules.rainbowEnds(1_000, until, true, false, false), "the wand was switched off");
    }

    // ---- the progress bar --------------------------------------------------------------------------------------------

    @Test
    void theProgressBar() {
        assertEquals(2, WandRules.barLength(2));
        assertEquals(5, WandRules.barLength(5));
        assertEquals(9, WandRules.barLength(10));
        assertEquals(9, WandRules.barLength(20));
        assertEquals(1, WandRules.barLength(0));
        for (Spell s : Spell.values()) {
            if (s.quest() == null) {
                continue;
            }
            int goal = s.quest().goal();
            int len = WandRules.barLength(goal);
            assertEquals(0, WandRules.barLit(0, goal), s.id() + ": nothing done, nothing gold");
            assertTrue(WandRules.barLit(1, goal) >= 1, s.id() + ": the first step shows at once");
            assertEquals(len, WandRules.barLit(goal, goal), s.id() + ": all gold when done");
            int before = 0;
            for (int p = 1; p < goal; p++) {
                int lit = WandRules.barLit(p, goal);
                assertTrue(lit >= before, s.id() + ": the bar never goes back");
                assertTrue(lit < len, s.id() + ": never full before the quest is done (" + p + " of " + goal + ")");
                before = lit;
            }
        }
        assertEquals(0, WandRules.barLit(-3, 5));
        assertEquals(5, WandRules.barLit(99, 5));
    }
}
