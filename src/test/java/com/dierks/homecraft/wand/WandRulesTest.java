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
        assertEquals(1, WandRules.scroll(7, 0), "a fast wheel, two slots in one go, still one way");
        assertEquals(-1, WandRules.scroll(0, 7));
        for (int from = 0; from < 9; from++) {
            for (int to = 0; to < 9; to++) {
                assertEquals(-WandRules.scroll(from, to), WandRules.scroll(to, from), from + " and " + to);
            }
        }
    }

    @Test
    void aNumberKeyToAFarSlotIsNotATurnOfTheDial() {
        // sneaking with the wand in slot 1, she presses 5 (or 4, 6, 7): she gets that slot, the dial stays put
        for (int far : new int[]{3, 4, 5, 6}) {
            assertEquals(0, WandRules.scroll(0, far), "slot 1 to slot " + (far + 1));
        }
        assertEquals(0, WandRules.scroll(4, 8));
        assertEquals(0, WandRules.scroll(4, 0));
        assertEquals(0, WandRules.scroll(8, 4));
        // so from any slot there are slots she can always reach while sneaking: the wand's slot is never a trap
        for (int from = 0; from < 9; from++) {
            int turns = 0;
            int free = 0;
            for (int to = 0; to < 9; to++) {
                if (to == from) {
                    continue;
                }
                if (WandRules.scroll(from, to) == 0) {
                    free++;
                } else {
                    turns++;
                }
            }
            assertEquals(2 * WandRules.WHEEL_REACH, turns, "only the wheel's own steps turn the dial, from " + from);
            assertEquals(8 - 2 * WandRules.WHEEL_REACH, free, "the rest are hers to choose, from " + from);
        }
    }

    // ---- swapping hands, and the off hand ----------------------------------------------------------------------------

    @Test
    void swappingHandsNeverPutsTheWandInTheOffHand() {
        assertSame(WandRules.Swap.WHEEL, WandRules.swap(true, false, true), "where it works: the wheel");
        assertSame(WandRules.Swap.STAY, WandRules.swap(true, false, false),
                "in the Nether, or without permission: nothing opens, but it stays in her hand");
        assertSame(WandRules.Swap.NONE, WandRules.swap(false, false, true), "switched off: just an item");
        assertSame(WandRules.Swap.NONE, WandRules.swap(true, true, true), "a game: its own guard decides");
        assertSame(WandRules.Swap.NONE, WandRules.swap(true, true, false));
    }

    @Test
    void aWandInTheOffHandIsNeverSilentlyDead() {
        assertSame(WandRules.OffHand.TO_MAIN, WandRules.offHand(true, false), "an empty main hand: it moves over");
        assertSame(WandRules.OffHand.HINT, WandRules.offHand(false, false), "something else there: a soft puff");
        assertSame(WandRules.OffHand.NOTHING, WandRules.offHand(false, true), "two wands: the main one answered");
        assertSame(Click.NONE, WandRules.click(true, false, true, false, false, false), "and it still never casts");
    }

    // ---- giving ------------------------------------------------------------------------------------------------------

    @Test
    void aWandIsNeverGivenOntoTheGround() {
        assertTrue(WandRules.givesInto(0));
        assertTrue(WandRules.givesInto(35));
        assertFalse(WandRules.givesInto(-1), "no free slot: nothing is given, nothing is dropped");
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
        assertTrue(WandKeys.ORDINARY.contains(WandKeys.SIZED.getKey()));
        assertFalse(WandRules.hcmOwned(List.of("homecraftmanagement:wand_sized", "homecraftmanagement:wand_size")),
                "an animal still tiny after a restart is not one of HCM's: the wand can still be cast on it");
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
    void aSizeComesOffOnlyWhereThereIsRoom() {
        for (boolean animal : new boolean[]{true, false}) {
            for (SizeEnd why : SizeEnd.values()) {
                for (Spell size : new Spell[]{Spell.TINY, Spell.GIANT}) {
                    assertTrue(WandRules.comesOffNow(why, size, true, animal), why + " " + size + " with room");
                }
                assertTrue(WandRules.comesOffNow(why, Spell.GIANT, false, animal),
                        "getting smaller never needs room: " + why);
            }
            // Tiny, under a slab: the timer and a recast wait for room, so growing never pushes into a wall
            assertFalse(WandRules.comesOffNow(SizeEnd.TIMEOUT, Spell.TINY, false, animal));
            assertFalse(WandRules.comesOffNow(SizeEnd.RECAST, Spell.TINY, false, animal));
            assertFalse(WandRules.comesOffNow(null, Spell.TINY, true, animal), "not over: nothing comes off");
        }
    }

    @Test
    void aTinyAnimalWaitsForRoomWhateverEndedItsSize() {
        // a tiny cow under a one-block overhang: no reload, stop, unload or other world grows it into the ceiling
        for (SizeEnd why : SizeEnd.values()) {
            if (why == SizeEnd.DEATH) {
                continue;
            }
            assertFalse(WandRules.comesOffNow(why, Spell.TINY, false, true), "an animal waits: " + why);
        }
        assertTrue(WandRules.comesOffNow(SizeEnd.DEATH, Spell.TINY, false, true), "a dead one has nothing to wait for");
        // a player is laid flat by the game itself in a low gap, so every hard way out still puts her back at once
        for (SizeEnd why : List.of(SizeEnd.GONE, SizeEnd.DEATH, SizeEnd.WORLD_CHANGE, SizeEnd.IN_GAME,
                SizeEnd.STOPPED)) {
            assertTrue(WandRules.comesOffNow(why, Spell.TINY, false, false), why.name());
        }
    }

    @Test
    void onlyGentleAnimalsAreResized() {
        for (String kind : List.of("COW", "MOOSHROOM", "SHEEP", "PIG", "CHICKEN", "RABBIT", "HORSE", "DONKEY", "MULE",
                "CAMEL", "TURTLE", "SNIFFER", "ARMADILLO")) {
            assertTrue(WandRules.gentle(kind, false, false), kind);
            assertFalse(WandRules.gentle(kind, false, true), kind + " that is after somebody (the killer rabbit)");
        }
        // the ones that can turn on someone, hunt, or leave the world in ways a size can't follow
        for (String kind : List.of("HOGLIN", "POLAR_BEAR", "BEE", "GOAT", "LLAMA", "TRADER_LLAMA", "PANDA", "FOX",
                "OCELOT", "AXOLOTL", "FROG", "PARROT", "STRIDER", "HAPPY_GHAST", "ZOMBIE", "VILLAGER", "PLAYER",
                "IRON_GOLEM", "SOMETHING_NEW")) {
            assertFalse(WandRules.gentle(kind, false, false), kind);
            assertFalse(WandRules.gentle(kind, true, false), kind + ", even tamed");
        }
        assertFalse(WandRules.gentle("WOLF", false, false), "a wild wolf hunts sheep: twice the reach as a giant");
        assertTrue(WandRules.gentle("WOLF", true, false), "her dog");
        assertFalse(WandRules.gentle("WOLF", true, true), "her dog while it is fighting");
        assertFalse(WandRules.gentle("CAT", false, false));
        assertTrue(WandRules.gentle("CAT", true, false));
        assertFalse(WandRules.gentle(null, true, false));
        for (String kind : WandRules.GENTLE) {
            assertFalse(WandRules.GENTLE_PETS.contains(kind), kind);
        }
    }

    @Test
    void beingADifferentSizeIsNeverWhySomethingIsHurt() {
        for (String block : List.of("LAVA", "FIRE", "SOUL_FIRE", "CACTUS", "SWEET_BERRY_BUSH", "WITHER_ROSE",
                "POWDER_SNOW", "MAGMA_BLOCK", "CAMPFIRE", "SOUL_CAMPFIRE", "POINTED_DRIPSTONE", "LAVA_CAULDRON")) {
            assertTrue(WandRules.hurtsWithoutTouching(block), block);
            assertNotNull(org.bukkit.Material.getMaterial(block), block + " is a real block");
        }
        for (String block : List.of("AIR", "STONE", "WATER", "GRASS_BLOCK", "TORCH", "CAULDRON")) {
            assertFalse(WandRules.hurtsWithoutTouching(block), block);
        }
        assertFalse(WandRules.hurtsWithoutTouching(null));
        assertTrue(WandRules.GIANT_CLEARANCE > WandRules.OWN_CLEARANCE, "a giant keeps well away");
        assertTrue(WandRules.GIANT_CLEARANCE >= 0.5 && WandRules.OWN_CLEARANCE > 0);

        // tiny in a pond one block deep: her own head would be out of it, so she doesn't drown
        assertTrue(WandRules.sparedDrowning(WandRules.TINY_SCALE, false));
        // in deep water she would drown at her own size too: Tiny is no way to breathe under water
        assertFalse(WandRules.sparedDrowning(WandRules.TINY_SCALE, true));
        // nobody the wand didn't shrink is spared anything
        assertFalse(WandRules.sparedDrowning(1.0, false));
        assertFalse(WandRules.sparedDrowning(WandRules.GIANT_SELF_SCALE, false));
        assertFalse(WandRules.sparedDrowning(WandRules.GIANT_ANIMAL_SCALE, false));
    }

    // ---- Happy Hop ---------------------------------------------------------------------------------------------------

    @Test
    void aHopNeverTramplesAnything() {
        for (String block : List.of("FARMLAND", "TURTLE_EGG", "POINTED_DRIPSTONE", "BIG_DRIPLEAF", "SNIFFER_EGG")) {
            assertTrue(WandRules.fragile(block), block);
            assertNotNull(org.bukkit.Material.getMaterial(block), block + " is a real block");
            assertFalse(WandRules.hops(true, WandRules.fragile(block)), "on or beside " + block + ": it stays down");
        }
        for (String block : List.of("GRASS_BLOCK", "DIRT", "STONE", "AIR", "WHEAT")) {
            assertFalse(WandRules.fragile(block), block);
        }
        assertFalse(WandRules.fragile(null));
        assertTrue(WandRules.hops(true, false), "on plain ground it hops");
        assertFalse(WandRules.hops(false, false), "never from mid-air (no hop on top of a hop)");
        assertFalse(WandRules.hops(false, true));
        assertTrue(WandRules.HOP_GUARD_MS >= 3_000, "longer than any hop is in the air");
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

    @Test
    void aLambNeverTakesAfterARainbow() {
        // each parent's own colour, already given back: the lamb is one of the two, never anything else
        for (DyeColor mum : DyeColor.values()) {
            for (DyeColor dad : DyeColor.values()) {
                assertSame(mum, WandRules.lambColour(mum, dad, true));
                assertSame(dad, WandRules.lambColour(mum, dad, false));
            }
        }
        assertSame(DyeColor.BROWN, WandRules.lambColour(null, DyeColor.BROWN, true));
        assertSame(DyeColor.BROWN, WandRules.lambColour(DyeColor.BROWN, null, false));
        assertSame(DyeColor.WHITE, WandRules.lambColour(null, null, true), "nothing known: an ordinary white lamb");
        // two white sheep, one of them showing purple from the wand: a white lamb, either way round
        assertSame(DyeColor.WHITE, WandRules.lambColour(DyeColor.WHITE, DyeColor.WHITE, true));
        assertSame(DyeColor.WHITE, WandRules.lambColour(DyeColor.WHITE, DyeColor.WHITE, false));
    }

    // ---- the Rainbow spell's budget ----------------------------------------------------------------------------------

    @Test
    void aRainbowStaysWithinItsBudgetHoweverLong() {
        for (double length = 0; length <= 40; length += 0.5) {
            int points = WandRules.rainbowPoints(length);
            assertTrue(points >= 8 && points <= WandRules.RAINBOW_MAX_POINTS, length + ": " + points);
            assertTrue(WandRules.rainbowPacketsPerSecond(points) <= WandRules.RAINBOW_BUDGET,
                    length + " blocks: " + WandRules.rainbowPacketsPerSecond(points) + " packets a second");
        }
        assertEquals(WandRules.RAINBOW_MAX_POINTS, WandRules.rainbowPoints(15), "the longest bow is the dearest");
        assertTrue(WandRules.rainbowPacketsPerSecond(WandRules.RAINBOW_MAX_POINTS) <= 320,
                "a third of what it was (6 bands x 36 points every 4 ticks was about 1,100 a second)");
        assertEquals(WandRules.rainbowPoints(15), WandRules.rainbowPoints(40), "longer costs no more");
        assertTrue(WandRules.rainbowPoints(6) < WandRules.rainbowPoints(14), "and a short bow costs less");
        assertTrue(WandRules.RAINBOW_EVERY <= 10, "redrawn before a dust mote fades, so the bow never flickers out");
        assertEquals(6, WandRules.RAINBOW_BANDS);
    }

    @Test
    void theRainbowStandsAcrossHerViewWholeAndNeverInAWall() {
        double eye = 1.62;
        WandRules.Bow open = WandRules.bow(8.5, 7.5, 15, 0, eye);
        double top = Math.toDegrees(Math.atan2(open.at(0, 0.5)[1] - eye, open.away()));
        double side = Math.toDegrees(Math.atan2(open.at(0, 1)[0], open.away()));
        assertTrue(top > 12 && top < 30, "its top is well up in a view 35 degrees high: " + top);
        assertTrue(side > 24 && side < 42, "its feet are to both sides, inside the view: " + side);
        assertEquals(-open.at(0, 0)[0], open.at(0, 1)[0], 1e-9, "as far to her left as to her right");
        assertEquals(0, open.at(0, 0)[1], 1e-9, "its feet are on the ground");
        for (int b = 1; b < WandRules.RAINBOW_BANDS; b++) {
            assertTrue(open.at(b, 0.5)[1] < open.at(b - 1, 0.5)[1] - 0.2, "each colour its own band inside the last");
        }
        assertTrue(open.at(WandRules.RAINBOW_BANDS - 1, 0.5)[1] > 2, "and a bow is left under them");
        WandRules.Bow room = WandRules.bow(4.6, 2.5, 3.5, 0, eye);
        assertEquals(4.0, room.away(), 1e-9, "in front of the wall");
        assertTrue(room.half() < 2.5, "between the side walls");
        assertTrue(room.at(0, 0.5)[1] < 3.5, "under the ceiling");
        assertTrue(room.at(WandRules.RAINBOW_BANDS - 1, 0.5)[1] > 0.5, "still a bow");
        WandRules.Bow sky = WandRules.bow(8.5, 7.5, 15, 40, eye);
        double mid = Math.toDegrees(Math.atan2(sky.at(0, 0.5)[1] - eye, sky.away()));
        assertTrue(mid > 40 - 30 && mid < 40 + 30, "she looks up and it is up there: " + mid);
        assertEquals(0, WandRules.bow(8.5, 7.5, 15, -60, eye).lift(), 1e-9, "never into the ground");
    }

    @Test
    void theRainbowIsOnHerSideOfAWallHoweverNear() {
        for (double eye : new double[]{1.62, 0.8}) { // and made tiny by the wand
            for (int up : new int[]{0, 20, 40}) {
                for (double ahead = 0.3; ahead <= 8.5; ahead += 0.1) {
                    WandRules.Bow bow = WandRules.bow(ahead, 7.5, 15, up, eye);
                    String at = "a wall " + ahead + " ahead, looking " + up + " up: " + bow;
                    assertTrue(bow.away() > 0.2 && bow.away() <= ahead - 0.07, "in front of the wall; " + at);
                    double top = Math.toDegrees(Math.atan2(bow.at(0, 0.5)[1] - eye, bow.away()));
                    double foot = Math.toDegrees(Math.atan2(bow.at(0, 0)[1] - eye, bow.away()));
                    double side = Math.toDegrees(Math.atan2(bow.half(), bow.away()));
                    assertTrue(top < up + 33 && top > up, "its top is in her view; " + at + " top " + top);
                    assertTrue(foot > up - 33, "and its feet are; " + at + " feet " + foot);
                    assertTrue(side > 25 && side < 35, "wide enough to see and seen whole; " + at);
                }
            }
        }
        WandRules.Bow low = WandRules.bow(2, 1, 2, 30, 1.62);
        assertTrue(low.at(0, 0.5)[1] < 2, "under a low ceiling");
        assertTrue(low.half() < 1, "and between the walls of a narrow room");
        assertTrue(WandRules.bow(0.5, 0.2, 2, 0, 1.62).half() > 0.1, "her nose in a corner: small, not nothing");
        assertTrue(WandRules.bow(8.5, 0.5, 15, 0, 1.62).half() >= 1.6, "a tree beside it does not make it tiny");
        assertEquals(1.54, WandRules.bowMote(1.6), 0.01, "the motes grow evenly with it");
        assertTrue(WandRules.bowMote(0.4) < 0.4, "fine ones for a small bow");
    }

    // ---- the recipe and the wand's look ------------------------------------------------------------------------------

    @Test
    void aWandNobodyHoldsFollowsTheKitchensPictureSwitch() {
        assertTrue(WandRules.bookPictured(true, true));
        assertFalse(WandRules.bookPictured(true, false),
                "kitchen.book_pictures off (somebody plays without the pack): no pack picture in the recipe book");
        assertFalse(WandRules.bookPictured(false, true), "no models in the pack");
        assertFalse(WandRules.bookPictured(false, false));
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
            // she can't read "7 of 20": every single step lights one more star, so every step is seen
            assertTrue(goal <= WandRules.BAR_MAX, s.id() + ": the quest fits the bar, a star a step (" + goal + ")");
            for (int p = 0; p <= goal; p++) {
                assertEquals(p, WandRules.barLit(p, goal), s.id() + ": step " + p + " is star " + p);
            }
        }
        assertEquals(0, WandRules.barLit(-3, 5));
        assertEquals(5, WandRules.barLit(99, 5));
    }
}
