package com.dierks.homecraft.wand;

import org.bukkit.DyeColor;

import java.util.Collection;
import java.util.List;

/**
 * The Magic Wand's rules, as plain facts in and answers out (no server): when a click casts and why it doesn't, the
 * cooldown and its "not yet", the spell dial, what a spell may touch, and how the two spells that change something
 * (a sheep's colour, a size) always put it back.
 */
public final class WandRules {

    private WandRules() {
    }

    // ---- may this cast? ----------------------------------------------------------------------------------------------

    /** Why a click with the wand casts nothing, in the order a player would be told. */
    public enum Refusal {
        /** {@code wand.enabled} is off: the wand is a stick. */
        OFF,
        /** In an HCM game (a race, Hide and Seek, golf, the Clubhouse, the Hub) or a Games world: never there. */
        IN_GAME,
        /** Not one of the wand's worlds. */
        WORLD,
        /** No {@code hcm.wand.use}. */
        NO_PERMISSION,
        /** Nothing to cast: every learned spell is switched off. */
        NO_SPELL,
        /** The spell is switched off ({@code wand.spells.<id>.enabled}). */
        SPELL_OFF,
        /** The spell isn't learned yet. */
        NOT_LEARNED,
        /** Cast a moment ago: not yet. */
        COOLDOWN
    }

    /**
     * Whether a cast may go, or why not (null: go ahead). A game always comes first: in a session or a Games world
     * nothing of the wand happens, whatever else is true.
     *
     * @param enabled        {@code wand.enabled}
     * @param inGame         the caster is in an HCM game session
     * @param gamesWorld     the caster is in a Games world
     * @param worldAllowed   the caster's world is one of the wand's
     * @param permitted      the caster has {@code hcm.wand.use}
     * @param spell          the spell chosen, or null for none
     * @param spellOn        the spell is switched on
     * @param learned        the caster has learned it
     * @param cooldownLeftMs how long until it can be cast again (0 or less: now)
     */
    public static Refusal cast(boolean enabled, boolean inGame, boolean gamesWorld, boolean worldAllowed,
                               boolean permitted, Spell spell, boolean spellOn, boolean learned,
                               long cooldownLeftMs) {
        if (!enabled) {
            return Refusal.OFF;
        }
        if (inGame || gamesWorld) {
            return Refusal.IN_GAME;
        }
        if (!worldAllowed) {
            return Refusal.WORLD;
        }
        if (!permitted) {
            return Refusal.NO_PERMISSION;
        }
        if (spell == null) {
            return Refusal.NO_SPELL;
        }
        if (!spellOn) {
            return Refusal.SPELL_OFF;
        }
        if (!learned) {
            return Refusal.NOT_LEARNED;
        }
        return cooldownLeftMs > 0 ? Refusal.COOLDOWN : null;
    }

    /** What a right-click with something in the main hand is, for the wand. */
    public enum Click {
        /** Not the wand's business. */
        NONE,
        /** The block's own business (a chest, a door, one of HCM's blocks): it answers, the wand does nothing. */
        BLOCK,
        /** A cast: the click is cancelled, so the wand is never put on, in or into anything. */
        CAST
    }

    /**
     * What a right-click is. The wand casts from the main hand only. A block that answers a tap itself still does
     * (you open a chest with the wand in your hand) unless the player sneaks, as vanilla uses the held item then;
     * anything else that would take the wand (a shelf, a decorated pot, an item frame) never gets it.
     *
     * @param wand        the item used is a wand
     * @param mainHand    it is in the main hand
     * @param onBlock     a block was clicked (not the air)
     * @param answersTap  that block answers a tap itself (a screen, a door, a switch)
     * @param sneaking    the player is sneaking
     * @param hcmBlock    that block is one of HCM's own (the PC, a printer)
     */
    public static Click click(boolean wand, boolean mainHand, boolean onBlock, boolean answersTap, boolean sneaking,
                              boolean hcmBlock) {
        if (!wand || !mainHand) {
            return Click.NONE;
        }
        if (onBlock && (hcmBlock || (answersTap && !sneaking))) {
            return Click.BLOCK;
        }
        return Click.CAST;
    }

    // ---- the cooldown ------------------------------------------------------------------------------------------------

    /** A click that comes this soon after a refused one says nothing (a held button clicks five times a second). */
    public static final long NOT_YET_GAP_MS = 1_500;
    /** Only a cooldown at least this long gets a "not yet" sound: a short one is over before it matters. */
    public static final long NOT_YET_FROM_MS = 3_000;
    /** After a spell that found nothing to do (no sheep, no crop, no room): this long before the next try. */
    public static final long FIZZLE_MS = 800;

    /** How long until a spell last ready at {@code readyAt} (null: never cast) can be cast, from {@code now}. */
    public static long left(Long readyAt, long now) {
        return readyAt == null ? 0 : Math.max(0, readyAt - now);
    }

    /**
     * Whether a click during the cooldown gets the soft "not yet" sound: only for a spell with a real wait, only while
     * there is still a wait worth telling ({@code leftMs} over half a second), and not again within
     * {@link #NOT_YET_GAP_MS} (so a held button doesn't tick).
     */
    public static boolean saysNotYet(long leftMs, long cooldownMs, long sinceLastSaidMs) {
        return cooldownMs >= NOT_YET_FROM_MS && leftMs > 500 && sinceLastSaidMs >= NOT_YET_GAP_MS;
    }

    /** The item's cooldown sweep for a wait of {@code leftMs}, in ticks (0: none). */
    public static int sweepTicks(long leftMs) {
        return leftMs <= 0 ? 0 : (int) Math.max(1, Math.min(Integer.MAX_VALUE, (leftMs + 49) / 50));
    }

    // ---- the spell dial (sneak and scroll) ---------------------------------------------------------------------------

    /**
     * Which way the hotbar was turned from slot {@code from} to slot {@code to} (0-8, round and round): 1 forward, -1
     * back, 0 for no move. The shorter way round counts, so a fast wheel (two slots in one go) still turns one way.
     */
    public static int scroll(int from, int to) {
        int d = Math.floorMod(to - from, 9);
        if (d == 0) {
            return 0;
        }
        return d <= 4 ? 1 : -1;
    }

    // ---- what a spell may touch --------------------------------------------------------------------------------------

    /**
     * Whether a spell may change the thing it points at: nothing to ask for a spell that changes nothing or only its
     * caster; an animal only where the caster could build; the world (a crop) only where the caster could build, and
     * only for a player who may build at all (survival or creative).
     */
    public static boolean mayTouch(Spell.Touch touch, boolean targetIsCaster, boolean canBuild, boolean builder) {
        return switch (touch) {
            case NOTHING, SELF -> true;
            case ANIMAL -> canBuild;
            case SIZE -> targetIsCaster || canBuild;
            case WORLD -> canBuild && builder;
        };
    }

    /**
     * Whether an animal carrying these tags ({@code namespace:key}, its persistent data's keys) is one of HCM's own (a
     * turkey to catch, a game's mob, a Courier's villager): any tag in HCM's namespace but the few an ordinary farm
     * animal carries ({@link WandKeys#ORDINARY}). No spell changes one of those.
     */
    public static boolean hcmOwned(Collection<String> tags) {
        if (tags == null) {
            return false;
        }
        String ns = WandKeys.NAMESPACE + ":";
        for (String tag : tags) {
            if (tag != null && tag.startsWith(ns) && !WandKeys.ORDINARY.contains(tag.substring(ns.length()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a spell may change this animal at all: a living, ordinary animal that is nobody's ride and not a
     * plugin's puppet. (A player is never an animal: nothing of the wand changes another player.)
     *
     * @param animal     it is an animal (a cow, a sheep, a pet), never a monster, a villager or a player
     * @param alive      it is there and alive
     * @param ordinary   it has its own mind (AI), can be hurt, and is saved with its chunk: not a plugin's showpiece
     * @param hcmOwned   {@link #hcmOwned}
     * @param ridden     someone is riding it, or it is riding something
     */
    public static boolean ordinaryAnimal(boolean animal, boolean alive, boolean ordinary, boolean hcmOwned,
                                         boolean ridden) {
        return animal && alive && ordinary && !hcmOwned && !ridden;
    }

    // ---- sizes -------------------------------------------------------------------------------------------------------

    /** Tiny's size, and Giant's for an animal and for the caster (who has ceilings to mind). */
    public static final double TINY_SCALE = 0.5;
    public static final double GIANT_ANIMAL_SCALE = 1.75;
    public static final double GIANT_SELF_SCALE = 1.5;

    /** The size {@code spell} (Tiny or Giant) gives; 1 for any other spell. */
    public static double scale(Spell spell, boolean self) {
        if (spell == Spell.TINY) {
            return TINY_SCALE;
        }
        if (spell == Spell.GIANT) {
            return self ? GIANT_SELF_SCALE : GIANT_ANIMAL_SCALE;
        }
        return 1;
    }

    /**
     * The wand's scale modifier for a size: {@code size - 1}, multiplied onto whatever the scale already is (the
     * Clubhouse's Mini World and its shrinking drink do the same under their own keys, so each takes off only its own
     * and none of them ever writes the base value).
     */
    public static double modifier(double size) {
        return size - 1;
    }

    /** What casting a size spell on something does. */
    public enum SizeStep {
        /** It gets (or changes to) this spell's size. */
        APPLY,
        /** It already has this spell's size: the same spell again puts it back. */
        UNDO
    }

    /** What casting {@code cast} does to something that is {@code now} sized by the wand (null: its own size). */
    public static SizeStep sizeStep(Spell now, Spell cast) {
        return now != null && now == cast ? SizeStep.UNDO : SizeStep.APPLY;
    }

    /** Why a size ends. */
    public enum SizeEnd {
        /** Its time is up. */
        TIMEOUT,
        /** The same spell again, or the other size. */
        RECAST,
        /** The player quit, or the animal's chunk unloaded. */
        GONE,
        /** It died. */
        DEATH,
        /** It changed world. */
        WORLD_CHANGE,
        /** The player went into an HCM game. */
        IN_GAME,
        /** The wand was switched off, the plugin reloaded or the server is stopping. */
        STOPPED
    }

    /**
     * Whether a size the wand gave is over now, and why (null: it goes on). Every way out is here: the timer, leaving
     * (a quit, an unloaded chunk), dying, another world, an HCM game, the wand switched off.
     *
     * @param now       the time
     * @param until     when its time is up
     * @param present   the player is online, or the animal is loaded
     * @param dead      it is dead
     * @param sameWorld it is in the world it was sized in
     * @param inGame    it is a player in an HCM game (or a Games world)
     * @param wandOn    the wand and the spell are switched on
     */
    public static SizeEnd sizeEnds(long now, long until, boolean present, boolean dead, boolean sameWorld,
                                   boolean inGame, boolean wandOn) {
        if (!present) {
            return SizeEnd.GONE;
        }
        if (dead) {
            return SizeEnd.DEATH;
        }
        if (!sameWorld) {
            return SizeEnd.WORLD_CHANGE;
        }
        if (inGame) {
            return SizeEnd.IN_GAME;
        }
        if (!wandOn) {
            return SizeEnd.STOPPED;
        }
        return now >= until ? SizeEnd.TIMEOUT : null;
    }

    /**
     * Whether a size that is over ({@code why}) comes off now. It always does, but for one case: Tiny's time running
     * out (or being cast away) somewhere there is no room to be full size (under a slab, in a mouse hole) waits until
     * there is, as the Clubhouse's shrinking drink does, so growing never pushes anything into a wall.
     */
    public static boolean comesOffNow(SizeEnd why, Spell size, boolean roomToBeFullSize) {
        if (why == null) {
            return false;
        }
        boolean gentle = why == SizeEnd.TIMEOUT || why == SizeEnd.RECAST;
        return !(gentle && size == Spell.TINY && !roomToBeFullSize);
    }

    // ---- the rainbow sheep -------------------------------------------------------------------------------------------

    /** The colours a rainbow sheep goes through, round and round. */
    public static final List<DyeColor> RAINBOW = List.of(DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW,
            DyeColor.LIME, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA,
            DyeColor.PINK);

    /** A rainbow sheep's colour at {@code step}. */
    public static DyeColor rainbow(int step) {
        return RAINBOW.get(Math.floorMod(step, RAINBOW.size()));
    }

    /**
     * The colour to remember for a sheep about to be a rainbow: the one already remembered ({@code stored}, when the
     * sheep is a rainbow now and is cast on again, so a passing rainbow colour is never taken for its own), else the
     * colour it has ({@code current}; white for a sheep with none).
     */
    public static String sheepKeeps(String stored, DyeColor current) {
        if (sheepColour(stored) != null) {
            return stored;
        }
        return (current == null ? DyeColor.WHITE : current).name();
    }

    /** The colour remembered under {@code stored}, or null when it names none (the sheep is then left as it is). */
    public static DyeColor sheepColour(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }
        try {
            return DyeColor.valueOf(stored.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * The wool a shearing of a rainbow sheep really gives: the game has already picked the wool of the colour the sheep
     * happened to show, so every wool among the drops ({@code type} names, e.g. {@code MAGENTA_WOOL}) becomes the sheep's
     * own; anything else (a mod's extra drop) is left as it is.
     */
    public static String ownWool(String type, DyeColor own) {
        if (type == null || own == null || !type.endsWith("_WOOL")) {
            return type;
        }
        return own.name() + "_WOOL";
    }

    /**
     * Whether a rainbow is over now: its minute is up, the sheep is gone (dead or unloaded), or the wand was switched
     * off. Whenever it ends, and however, the sheep gets {@link #sheepColour} back.
     */
    public static boolean rainbowEnds(long now, long until, boolean present, boolean dead, boolean wandOn) {
        return !present || dead || !wandOn || now >= until;
    }

    // ---- the Spell School's progress bar -----------------------------------------------------------------------------

    /** The most stars the progress bar has (a row of the screen). */
    public static final int BAR_MAX = 9;

    /** How many stars the bar for a quest of {@code goal} has: one each up to nine. */
    public static int barLength(int goal) {
        return Math.max(1, Math.min(BAR_MAX, goal));
    }

    /**
     * How many of the bar's stars are gold at {@code progress} of {@code goal}: none before the first step counts for
     * one, all only when the quest is done.
     */
    public static int barLit(int progress, int goal) {
        int len = barLength(goal);
        if (progress <= 0 || goal <= 0) {
            return 0;
        }
        if (progress >= goal) {
            return len;
        }
        return Math.max(1, Math.min(len - 1, (int) Math.floor((double) progress * len / goal)));
    }
}
