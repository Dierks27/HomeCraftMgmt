package com.dierks.homecraft.wand;

import java.util.Set;

/**
 * Whose click it is: the wand's, or the thing she clicked on. Plain facts in, an answer out (no server).
 *
 * <p><b>The rule.</b> If the thing clicked has a use of its own, that use happens and nothing is cast: a chest opens,
 * berries are picked, cake is eaten, a ripe plant of the farm is harvested, her dog sits, she gets on her horse.
 * Everything else is the wand's, and a cast cancels the click, so the wand is never put on or into anything.
 *
 * <p><b>A block</b> has a use of its own when the game itself says so: {@code Material.isInteractable()}, which the
 * server works out from the block's own code for the version it runs (does it answer a right-click at all), so a block
 * a later version adds is right from the day it arrives and no list here goes stale. Three short corrections sit on
 * top of that, each of them only ever making the wand do <i>less</i> with a block than the game would:
 * <ul>
 * <li>{@link #takes}: the blocks that would take the wand out of her hand (a decorated pot, a shelf). Never theirs.</li>
 * <li>{@link #otherItems}: the blocks the game marks only because some <i>other</i> item does something to them
 * (shears on a pumpkin, a bucket on a cauldron, flint on TNT). With a wand they do nothing, so the wand casts.</li>
 * <li>{@link #when}: the blocks that answer only some of the time (a berry bush with berries on it, a full
 * composter, a fence when she is leading an animal).</li>
 * </ul>
 *
 * <p><b>An animal or other entity</b> has no such flag in the game, so its use is told from what kind of thing it is
 * ({@link Clicked}), by the server's own types (anything she can ride, anything that sits for its owner) rather than
 * by name.
 */
public final class WandTaps {

    private WandTaps() {
    }

    // ---- blocks ------------------------------------------------------------------------------------------------------

    /**
     * Whether this block (its {@code Material} name) would take whatever is in her hand: a decorated pot swallows any
     * item, a shelf swaps it for what lies on it. A click on one with the wand is always the wand's (and so cancelled).
     */
    public static boolean takes(String block) {
        return block != null && (block.equals("DECORATED_POT") || block.endsWith("_SHELF"));
    }

    /** Marked by the game for another item's sake, or not worked by hand at all. */
    private static final Set<String> OTHER_ITEMS = Set.of(
            "PUMPKIN",                              // shears carve it
            "TNT",                                  // flint and steel light it
            "BEEHIVE", "BEE_NEST",                  // shears and bottles
            "CAMPFIRE", "SOUL_CAMPFIRE",            // raw food
            "REDSTONE_ORE", "DEEPSLATE_REDSTONE_ORE", // only lights up
            "VAULT",                                // a trial key
            "FLOWER_POT",                           // an empty pot wants a flower
            "IRON_DOOR", "IRON_TRAPDOOR",           // redstone only
            "RESPAWN_ANCHOR");                      // glowstone charges it; a charged one would blow up in the overworld

    /**
     * Whether the game marks this block as having a use only because of what some other item does to it, or it can't
     * be worked by hand: nothing happens for a wand, so the wand casts. (The respawn anchor is here for a second
     * reason: clicked in the overworld while charged it explodes, and with the wand in her hand it never does.)
     */
    public static boolean otherItems(String block) {
        if (block == null) {
            return false;
        }
        return OTHER_ITEMS.contains(block) || block.endsWith("CAULDRON")
                || (block.endsWith("CANDLE") && !block.endsWith("CANDLE_CAKE"));
    }

    /** When a block with a use of its own answers. */
    public enum When {
        /** Whenever it is clicked. */
        ALWAYS,
        /** Only with berries on it (a sweet berry bush, glow berry vines): until then Grow can be cast on it. */
        RIPE,
        /** Only when full (a composter with its bone meal ready). */
        FULL,
        /** Only while she is leading an animal (a fence ties its lead). */
        LEADING
    }

    /** When this block answers a click by itself. */
    public static When when(String block) {
        if (block == null) {
            return When.ALWAYS;
        }
        if (block.equals("SWEET_BERRY_BUSH") || block.equals("CAVE_VINES") || block.equals("CAVE_VINES_PLANT")) {
            return When.RIPE;
        }
        if (block.equals("COMPOSTER")) {
            return When.FULL;
        }
        return block.endsWith("_FENCE") ? When.LEADING : When.ALWAYS;
    }

    /**
     * Whether a right-click on this block is the block's own business, so that it answers and the wand does nothing.
     *
     * @param block        its {@code Material} name
     * @param interactable the game says it answers a right-click ({@code Material.isInteractable()})
     * @param ready        for a block that answers only some of the time ({@link #when}), whether it does now
     */
    public static boolean answers(String block, boolean interactable, boolean ready) {
        if (block == null) {
            return false;
        }
        if (block.endsWith("_HEAD") || block.endsWith("_SKULL")) {
            return true; // a grave, a wild Mini, a placed trophy: HCM's own to answer
        }
        if (takes(block) || !interactable || otherItems(block)) {
            return false;
        }
        return when(block) == When.ALWAYS || ready;
    }

    // ---- animals and other entities ------------------------------------------------------------------------------------

    /** What she clicked on, as far as the click goes. */
    public enum Clicked {
        /** One of the farm's plants, ripe: the click picks it. */
        PLANT_RIPE,
        /** One of the farm's plants, still growing: the farm does nothing with a click, and Grow is meant for it. */
        PLANT_GROWING,
        /** Any other click box somebody put in the world (an interaction entity): whoever put it there answers. */
        CLICK_BOX,
        /** Something that would take the wand out of her hand: an empty item frame, an allay. */
        TAKER,
        /** An item frame with something in it: the click turns it. */
        FRAME_FULL,
        /** A villager or a wandering trader: a trade. */
        TRADER,
        /** A boat, a minecart: she gets in. */
        VEHICLE,
        /** An animal she can get on now: a grown horse, donkey or camel, a saddled pig. */
        RIDE,
        /** Her own pet that sits and stands when she clicks it: her dog, her cat. */
        PET,
        /** An animal she is leading: the click lets it off the lead. */
        LEASHED,
        /** Anything else: a sheep, a cow, a chicken, a monster, another player, an armour stand. */
        OTHER
    }

    /** What a right-click on an entity is. */
    public enum EntityTap {
        /** The thing's own business: it happens, and nothing is cast. */
        THEIRS,
        /** It would take the wand: the click is cancelled, and the wand casts. */
        GUARD_AND_CAST,
        /** The wand's: a cast at it. */
        CAST
    }

    /**
     * {@link EntityTap} for what she clicked on. (With Dance on her wand her horse, her pet and an animal on her lead
     * dance instead: {@link DanceRules#takesClick}.)
     */
    public static EntityTap entity(Clicked what) {
        return switch (what) {
            case PLANT_RIPE, CLICK_BOX, FRAME_FULL, TRADER, VEHICLE, RIDE, PET, LEASHED -> EntityTap.THEIRS;
            case TAKER -> EntityTap.GUARD_AND_CAST;
            case PLANT_GROWING, OTHER -> EntityTap.CAST;
        };
    }
}
