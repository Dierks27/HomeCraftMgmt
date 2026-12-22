package com.dierks.homecraft.wand;

import com.dierks.homecraft.food.farm.FarmListener;
import com.dierks.homecraft.wand.WandTaps.Clicked;
import com.dierks.homecraft.wand.WandTaps.EntityTap;
import com.dierks.homecraft.wand.WandTaps.When;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whose click it is: if the thing clicked has a use of its own, that use happens and nothing is cast; everything else
 * is the wand's. Whether a block answers a right-click at all is the game's own word ({@code Material.isInteractable()},
 * a fact handed in here, since there is no server in a test); these are the few corrections on top of it.
 */
class WandTapsTest {

    /** A block the game says answers a right-click, and that answers now. */
    private static boolean theirs(String block) {
        return WandTaps.answers(block, true, true);
    }

    @Test
    void whatHasAUseOfItsOwnIsUsedAndNothingIsCast() {
        // what the wand used to eat the click of: all of these answer themselves now
        for (String block : List.of("CHEST", "COPPER_CHEST", "OXIDIZED_COPPER_CHEST", "WAXED_EXPOSED_COPPER_CHEST",
                "BARREL", "CAKE", "CANDLE_CAKE", "PINK_CANDLE_CAKE", "LEVER", "STONE_BUTTON", "OAK_DOOR",
                "OAK_TRAPDOOR", "OAK_FENCE_GATE", "CRAFTING_TABLE", "FURNACE", "NOTE_BLOCK", "JUKEBOX", "BELL",
                "RED_BED", "LECTERN", "CHISELED_BOOKSHELF", "POTTED_DANDELION", "OAK_SIGN", "OAK_HANGING_SIGN",
                "ENDER_CHEST", "SHULKER_BOX", "REPEATER", "COMPARATOR", "DAYLIGHT_DETECTOR", "DRAGON_EGG", "ANVIL",
                "A_BLOCK_A_LATER_VERSION_ADDS")) {
            assertTrue(theirs(block), block);
        }
        // and a block the game says does nothing on a click is the wand's
        for (String block : List.of("STONE", "GRASS_BLOCK", "FARMLAND", "OAK_STAIRS", "WHEAT", "DANDELION", "WATER",
                "BOOKSHELF")) {
            assertFalse(WandTaps.answers(block, false, true), block);
        }
        assertFalse(WandTaps.answers(null, true, true));
    }

    @Test
    void headsAreHcmsOwnToAnswer() {
        // a grave, a wild Mini, a placed trophy: whatever the game says about a skull
        for (String block : List.of("PLAYER_HEAD", "PLAYER_WALL_HEAD", "SKELETON_SKULL", "WITHER_SKELETON_WALL_SKULL",
                "DRAGON_HEAD")) {
            assertTrue(WandTaps.answers(block, false, true), block);
            assertTrue(WandTaps.answers(block, true, false), block);
        }
    }

    @Test
    void nothingEverTakesTheWand() {
        for (String block : List.of("DECORATED_POT", "OAK_SHELF", "ACACIA_SHELF", "WARPED_SHELF", "PALE_OAK_SHELF")) {
            assertTrue(WandTaps.takes(block), block);
            assertFalse(theirs(block), block + " would take the wand: the click is the wand's, and is cancelled");
            assertNotNull(Material.getMaterial(block), block + " is a real block");
        }
        // a bookshelf is not a shelf, and holds only books anyway
        assertFalse(WandTaps.takes("CHISELED_BOOKSHELF"));
        assertFalse(WandTaps.takes("BOOKSHELF"));
        assertFalse(WandTaps.takes("CHEST"));
        assertFalse(WandTaps.takes(null));
        // every shelf the game has is covered by the name rule
        int shelves = 0;
        for (Material m : Material.values()) {
            if (m.name().endsWith("_SHELF") && !m.name().startsWith("LEGACY_")) {
                assertTrue(WandTaps.takes(m.name()), m.name());
                shelves++;
            }
        }
        assertTrue(shelves >= 10, "the shelves are there: " + shelves);
    }

    @Test
    void aBlockOnlyAnotherItemWorksIsTheWands() {
        // the game marks these because of shears, a bucket, flint, food, a key: a wand does nothing to them
        for (String block : List.of("PUMPKIN", "TNT", "BEEHIVE", "BEE_NEST", "CAMPFIRE", "SOUL_CAMPFIRE",
                "REDSTONE_ORE", "DEEPSLATE_REDSTONE_ORE", "VAULT", "FLOWER_POT", "IRON_DOOR", "IRON_TRAPDOOR",
                "RESPAWN_ANCHOR", "CAULDRON", "WATER_CAULDRON", "LAVA_CAULDRON", "POWDER_SNOW_CAULDRON", "CANDLE",
                "RED_CANDLE")) {
            assertTrue(WandTaps.otherItems(block), block);
            assertFalse(theirs(block), block);
            assertNotNull(Material.getMaterial(block), block + " is a real block");
        }
        // a cake with a candle on it is still cake
        assertFalse(WandTaps.otherItems("CANDLE_CAKE"));
        assertFalse(WandTaps.otherItems("RED_CANDLE_CAKE"));
        assertFalse(WandTaps.otherItems("CHEST"));
        assertFalse(WandTaps.otherItems(null));
    }

    @Test
    void aBerryBushAnswersWhenItHasBerries() {
        for (String block : List.of("SWEET_BERRY_BUSH", "CAVE_VINES", "CAVE_VINES_PLANT")) {
            assertSame(When.RIPE, WandTaps.when(block));
            assertTrue(WandTaps.answers(block, true, true), block + " with berries: she picks them");
            assertFalse(WandTaps.answers(block, true, false), block + " without: Grow can be cast on it");
        }
        assertSame(When.FULL, WandTaps.when("COMPOSTER"));
        assertTrue(WandTaps.answers("COMPOSTER", true, true), "full: the bone meal comes out");
        assertFalse(WandTaps.answers("COMPOSTER", true, false), "not full: a wand is not compost");
        assertSame(When.LEADING, WandTaps.when("OAK_FENCE"));
        assertSame(When.LEADING, WandTaps.when("NETHER_BRICK_FENCE"));
        assertTrue(WandTaps.answers("OAK_FENCE", true, true), "leading an animal: the lead is tied");
        assertFalse(WandTaps.answers("OAK_FENCE", true, false), "otherwise a fence is just a fence");
        assertSame(When.ALWAYS, WandTaps.when("OAK_FENCE_GATE"));
        assertSame(When.ALWAYS, WandTaps.when("CHEST"));
        assertSame(When.ALWAYS, WandTaps.when(null));
    }

    @Test
    void theClickRuleWithABlocksAnswer() {
        // the pieces together, as the listener uses them
        assertSame(WandRules.Click.BLOCK, WandRules.click(true, true, true, theirs("COPPER_CHEST"), false, false));
        assertSame(WandRules.Click.BLOCK, WandRules.click(true, true, true, theirs("CAKE"), false, false));
        assertSame(WandRules.Click.CAST, WandRules.click(true, true, true, theirs("DECORATED_POT"), false, false));
        assertSame(WandRules.Click.CAST, WandRules.click(true, true, true, WandTaps.answers("STONE", false, true),
                false, false));
        assertSame(WandRules.Click.CAST, WandRules.click(true, true, true,
                WandTaps.answers("SWEET_BERRY_BUSH", true, false), false, false));
    }

    @Test
    void anAnimalsOwnUseHappensAndNothingIsCast() {
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.PLANT_RIPE), "a ripe farm plant is picked, once");
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.RIDE), "she gets on her horse, and no spell hits it");
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.PET), "her dog sits");
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.LEASHED));
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.TRADER));
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.VEHICLE));
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.FRAME_FULL));
        assertSame(EntityTap.THEIRS, WandTaps.entity(Clicked.CLICK_BOX), "somebody else's click box");
        // nothing takes the wand
        assertSame(EntityTap.GUARD_AND_CAST, WandTaps.entity(Clicked.TAKER), "an empty frame, an allay");
        // and what has no use of its own is the wand's
        assertSame(EntityTap.CAST, WandTaps.entity(Clicked.OTHER), "a sheep, a cow, a chicken");
        assertSame(EntityTap.CAST, WandTaps.entity(Clicked.PLANT_GROWING), "a growing plant: Grow is for it");
        // nothing is ever both: every kind has exactly one answer
        for (Clicked what : Clicked.values()) {
            assertNotNull(WandTaps.entity(what), what.name());
        }
        assertEquals(1, java.util.Arrays.stream(Clicked.values())
                .filter(c -> WandTaps.entity(c) == EntityTap.GUARD_AND_CAST).count());
    }

    /** What a click with the wand on {@code block} comes to while the wand rests ({@code denied}) or not. */
    private static WandRules.Press press(String block, boolean denied, boolean held) {
        return WandRules.press(WandRules.click(true, true, true, theirs(block), false, false), denied, held);
    }

    @Test
    void aRestingWandIsKeptOutOfEveryBlockToo() {
        // after a cast the server says "this item can't be used" and still offers the block the click
        for (String block : List.of("DECORATED_POT", "OAK_SHELF", "RESPAWN_ANCHOR")) {
            assertSame(WandRules.Press.CAST, press(block, false, false), block);
            assertSame(WandRules.Press.KEEP, press(block, true, false), block + ": taken from the block, nothing cast");
        }
        // and a chest still opens with a resting wand in the hand
        assertSame(WandRules.Press.LEAVE, press("CHEST", true, false));
        assertSame(WandRules.Press.LEAVE, press("CHEST", false, true));
        assertSame(WandRules.Press.LEAVE, WandRules.press(WandRules.Click.NONE, true, true));
    }

    @Test
    void aPressSomethingElseAnsweredStaysThatThings() {
        // she picks the berries and her finger stays down: the bare bush is not cast at a moment later
        assertSame(WandRules.Press.KEEP, WandRules.press(WandRules.Click.CAST, false, true));
        assertTrue(WandRules.samePress(1_000L, 1_000));
        assertTrue(WandRules.samePress(1_000L, 1_200), "a held button clicks every 200 ms");
        assertTrue(WandRules.samePress(1_000L, 1_000 + WandRules.SAME_PRESS_MS));
        assertFalse(WandRules.samePress(1_000L, 1_001 + WandRules.SAME_PRESS_MS), "a new click is a cast");
        assertFalse(WandRules.samePress(1_000L, 900), "a clock set back never holds a cast up");
        assertFalse(WandRules.samePress(null, 1_000));
    }

    @Test
    void theWandLooksAtAPlantBeforeTheFarmPicksIt() throws NoSuchMethodException {
        // the farm picks in this same event, and the plant is a growing one again afterwards: ask first, act last
        EventPriority asks = priority(WandListener.class, "onAskEntity");
        EventPriority picks = priority(FarmListener.class, "onUse");
        EventPriority casts = priority(WandListener.class, "onUseEntity");
        assertTrue(asks.getSlot() < picks.getSlot(), "the wand asks what it is before the farm picks");
        assertTrue(casts.getSlot() >= picks.getSlot(), "and casts no sooner than the farm has acted");
    }

    private static EventPriority priority(Class<?> listener, String method) throws NoSuchMethodException {
        return listener.getMethod(method, PlayerInteractEntityEvent.class).getAnnotation(EventHandler.class).priority();
    }
}
