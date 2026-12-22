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
        /** {@code wand.enabled} is off: the wand does nothing. */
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

    /** What happens to a right-click ({@link Click}) in the end. */
    public enum Press {
        /** Not touched: the block's own business. */
        LEAVE,
        /** The wand's click, so the block never gets it, but nothing is cast this time. */
        KEEP,
        /** The wand's click, and a cast. */
        CAST
    }

    /**
     * What to do with a right-click. A click that is the wand's is taken away from the block <b>every time</b>, also
     * when nothing may be cast: while the wand rests after a spell the server already says "this item can't be used"
     * and still offers the block the click, and a decorated pot, a shelf or a charged respawn anchor would act on it.
     *
     * @param click  whose click it is
     * @param denied the item's own use is refused already (the wand is resting, or another plugin said no)
     * @param held   the button is still down from a click that something else answered ({@link #samePress})
     */
    public static Press press(Click click, boolean denied, boolean held) {
        if (click != Click.CAST) {
            return Press.LEAVE;
        }
        return denied || held ? Press.KEEP : Press.CAST;
    }

    /** A held button clicks about every 200 ms: a click this soon after the last one is still the same press. */
    public static final long SAME_PRESS_MS = 300;

    /**
     * Whether a click at {@code now} still belongs to the press that something else answered at {@code answeredAt}
     * (null: none). A ripe plant or a bush of berries is picked by the first click of a press and is an ordinary plant
     * for the next one a moment later, so without this a finger that stays on the button picks and casts.
     */
    public static boolean samePress(Long answeredAt, long now) {
        return answeredAt != null && now >= answeredAt && now - answeredAt <= SAME_PRESS_MS;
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

    /** How far round the bar one turn of the wheel can go (a fast wheel sends two slots in one go). */
    public static final int WHEEL_REACH = 2;

    /**
     * Which way the hotbar was turned from slot {@code from} to slot {@code to} (0-8, round and round): 1 forward, -1
     * back, 0 for no turn of the dial. Only a step of the wheel counts (one slot, or two for a fast wheel, the shorter
     * way round): a jump to a slot further off is a number key, which is not a turn of the dial but her choosing
     * another slot, so she can always leave the wand's slot while sneaking.
     */
    public static int scroll(int from, int to) {
        int d = Math.floorMod(to - from, 9);
        if (d == 0) {
            return 0;
        }
        if (d <= WHEEL_REACH) {
            return 1;
        }
        return d >= 9 - WHEEL_REACH ? -1 : 0;
    }

    // ---- swapping hands (F), and a wand in the off hand ----------------------------------------------------------------

    /** What swapping hands with the wand in the main hand does. */
    public enum Swap {
        /** An ordinary swap: the wand is switched off, or an HCM game's guard has its own say. */
        NONE,
        /** The spell wheel opens, and the wand stays in her hand. */
        WHEEL,
        /** The wand isn't hers to use here (another world, no permission): nothing opens, but it stays in her hand. */
        STAY
    }

    /**
     * What swapping hands (F) with the wand in the main hand does. The wand only casts from the main hand, so the swap
     * never moves it to the off hand where it would do nothing at all: where the wand works the wheel opens, and where
     * it doesn't (the Nether, say) it just stays put.
     *
     * @param enabled    {@code wand.enabled}
     * @param inGame     she is in an HCM game or a Games world
     * @param usableHere the wand is hers to use here ({@code WandService.refusal} is null)
     */
    public static Swap swap(boolean enabled, boolean inGame, boolean usableHere) {
        if (!enabled || inGame) {
            return Swap.NONE;
        }
        return usableHere ? Swap.WHEEL : Swap.STAY;
    }

    /** What a right-click does with a wand that sits in the off hand. */
    public enum OffHand {
        /** Nothing: the main hand holds a wand too, and that one has answered the click. */
        NOTHING,
        /** The main hand is empty: the wand moves over to it, ready for the next click. */
        TO_MAIN,
        /** The main hand holds something else: a soft puff, so the wand isn't silently dead. */
        HINT
    }

    /** {@link OffHand} for a main hand that is empty, or holds a wand itself. */
    public static OffHand offHand(boolean mainEmpty, boolean mainIsWand) {
        if (mainIsWand) {
            return OffHand.NOTHING;
        }
        return mainEmpty ? OffHand.TO_MAIN : OffHand.HINT;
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

    /**
     * The animals Tiny and Giant may be cast on: the gentle ones, which never go for anybody or anything, whatever is
     * done to them. An allow-list on purpose: an animal that isn't named here (a new one, a mod's) is simply never
     * resized. Left out because they can turn on someone or hunt: hoglin, polar bear, bee, goat, llama, panda, fox,
     * ocelot, axolotl, frog. Left out because they leave the world in ways a size can't follow (a shoulder, a
     * bucket), swim or fly: parrot, strider, happy ghast, nautilus.
     */
    public static final java.util.Set<String> GENTLE = java.util.Set.of("COW", "MOOSHROOM", "SHEEP", "PIG", "CHICKEN",
            "RABBIT", "HORSE", "DONKEY", "MULE", "CAMEL", "TURTLE", "SNIFFER", "ARMADILLO");
    /** Gentle only as somebody's pet: a wild wolf hunts sheep, a stray cat rabbits. */
    public static final java.util.Set<String> GENTLE_PETS = java.util.Set.of("WOLF", "CAT");

    /**
     * Whether a size spell may be cast on an animal of this kind (its {@code EntityType} name).
     *
     * @param type   the kind of animal
     * @param tamed  it is somebody's pet
     * @param fierce it is after somebody right now (a pet wolf with a target), or is the one rabbit that bites
     */
    public static boolean gentle(String type, boolean tamed, boolean fierce) {
        if (type == null || fierce) {
            return false;
        }
        return GENTLE.contains(type) || (tamed && GENTLE_PETS.contains(type));
    }

    // ---- Happy Hop -----------------------------------------------------------------------------------------------------

    /** For this long after a hop nothing the hopping animal lands on is trampled or changed (ms). */
    public static final long HOP_GUARD_MS = 4_000;

    /**
     * Whether landing on this block (its {@code Material} name) would break it or hurt the one landing: farmland is
     * trampled to dirt (and the Kitchen's plant on it pops), turtle eggs crack, a dripstone tip stabs, a big dripleaf
     * tips over. An animal standing on or beside one of these doesn't leave the ground.
     */
    public static boolean fragile(String block) {
        return block != null && (block.equals("FARMLAND") || block.equals("TURTLE_EGG")
                || block.equals("POINTED_DRIPSTONE") || block.equals("BIG_DRIPLEAF") || block.equals("SNIFFER_EGG"));
    }

    /** Whether an animal Happy Hop reaches really hops: only from the ground, and never where a landing breaks things. */
    public static boolean hops(boolean onGround, boolean fragileBelow) {
        return onGround && !fragileBelow;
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
     * Whether a size that is over ({@code why}) comes off now. Getting smaller always can. Growing back from Tiny
     * needs room to be full size (not under a slab, not in a mouse hole, not into a fire):
     *
     * <p><b>An animal</b> waits for that room whatever ended the size (the timer, the wand switched off, a reload,
     * another world). It can't crouch, so growing in a one-block gap would put its head in the ceiling and smother
     * it; it stays tiny, for as long as it takes, and its size is saved with it ({@link WandKeys#SIZED}). Only its
     * death ends the wait.
     *
     * <p><b>A player</b> waits when the timer runs out or the spell is cast again, as the Clubhouse's shrinking drink
     * does. On every other way out (a quit, a death, another world, a game, the wand switched off) the size comes off
     * at once: the game itself lays a player flat in a gap too low to stand in, so nothing is hurt.
     */
    public static boolean comesOffNow(SizeEnd why, Spell size, boolean roomToBeFullSize, boolean animal) {
        if (why == null) {
            return false;
        }
        if (size != Spell.TINY || roomToBeFullSize || why == SizeEnd.DEATH) {
            return true;
        }
        if (animal) {
            return false;
        }
        return why != SizeEnd.TIMEOUT && why != SizeEnd.RECAST;
    }

    /** A Giant keeps this far from anything in {@link #hurtsWithoutTouching}; nearer, the spell fizzles or ends. */
    public static final double GIANT_CLEARANCE = 0.75;
    /** Growing back to its own size, a tiny thing keeps this far from them. */
    public static final double OWN_CLEARANCE = 0.1;

    /**
     * Whether this block (its {@code Material} name) hurts whatever reaches into it without being bumped into first:
     * it has no walls to stop a growing body, so "is there room" has to ask for it by name. Being bigger must never
     * be the reason something burns or is pricked.
     */
    public static boolean hurtsWithoutTouching(String block) {
        if (block == null) {
            return false;
        }
        return switch (block) {
            case "LAVA", "FIRE", "SOUL_FIRE", "CACTUS", "SWEET_BERRY_BUSH", "WITHER_ROSE", "POWDER_SNOW",
                 "MAGMA_BLOCK", "CAMPFIRE", "SOUL_CAMPFIRE", "POINTED_DRIPSTONE", "LAVA_CAULDRON" -> true;
            default -> false;
        };
    }

    /**
     * Whether drowning damage is only Tiny's doing and is spared: the wand made this one smaller ({@code scale} below
     * 1) and at its own size its eyes would be out of the water (a pond one block deep, which she wades through with
     * her head out). In water deep enough to drown in at her own size nothing is spared, so Tiny is never a way to
     * breathe under water.
     */
    public static boolean sparedDrowning(double wandScale, boolean ownEyesInWater) {
        return wandScale < 1.0 && !ownEyesInWater;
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
     * A lamb's colour when one of its parents was a rainbow sheep: one of the two parents' <b>own</b> colours (each
     * already given back), never the colour a parent happened to show and never a mix of it. {@code first} picks
     * which parent it takes after.
     */
    public static DyeColor lambColour(DyeColor mothersOwn, DyeColor fathersOwn, boolean first) {
        if (mothersOwn == null && fathersOwn == null) {
            return DyeColor.WHITE;
        }
        if (mothersOwn == null) {
            return fathersOwn;
        }
        if (fathersOwn == null) {
            return mothersOwn;
        }
        return first ? mothersOwn : fathersOwn;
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

    // ---- the Rainbow spell's budget ------------------------------------------------------------------------------------

    /** The bow's bands. */
    public static final int RAINBOW_BANDS = 6;
    /** The bow is redrawn every this many ticks (a dust mote lives at least that long). */
    public static final int RAINBOW_EVERY = 8;
    /** How long the bow stands (ticks). */
    public static final int RAINBOW_TICKS = 110;
    /** The most points along one band, however long the bow. */
    public static final int RAINBOW_MAX_POINTS = 20;
    /** The most particle packets one bow may send a viewer in a second. */
    public static final int RAINBOW_BUDGET = 320;

    /** How many points one band of a bow {@code length} blocks long is drawn with: about one every 0.75 blocks. */
    public static int rainbowPoints(double length) {
        return (int) Math.max(8, Math.min(RAINBOW_MAX_POINTS, Math.ceil(length / 0.75)));
    }

    /** The particle packets a second a bow drawn with {@code points} points a band sends each viewer. */
    public static int rainbowPacketsPerSecond(int points) {
        return RAINBOW_BANDS * (points + 1) * 20 / RAINBOW_EVERY;
    }

    // ---- where the Rainbow stands (0.68.1) -----------------------------------------------------------------------------

    /** How far in front of her the bow stands where nothing is in the way (blocks). */
    public static final double BOW_AWAY = 7.5;
    /** How far in front of a wall it stands, at the most; closer up a quarter of the way to it (blocks). */
    static final double BOW_WALL = 0.6;
    /** How far apart the bow's bands are, for a bow of the full size (blocks). */
    public static final double BOW_BAND = 0.3;

    /**
     * A rainbow standing ACROSS the caster's view, so that she sees a bow and not its edge: a half circle whose feet
     * stand to her left and right.
     *
     * @param away   how far in front of her it stands
     * @param half   half its width, which is its height too
     * @param lift   how far over her own feet it stands (looking up at the sky lifts it into view)
     * @param band   how far apart its bands are
     */
    public record Bow(double away, double half, double lift, double band) {

        /** The point {@code t} (0 her left foot of it, 1 her right) of band {@code b}: {to her right, up}. */
        public double[] at(int b, double t) {
            double r = half - b * band;
            double a = Math.PI * t;
            return new double[]{-r * Math.cos(a), lift + r * Math.sin(a)};
        }
    }

    /**
     * The bow for a caster with {@code ahead} blocks free in front of her (up to {@link #BOW_AWAY}), {@code aside} to
     * the nearer side of where it would stand and {@code above} over the floor there, looking {@code up} degrees up
     * from {@code eye} blocks over her feet. In the open it is wide enough to fill a good part of her view and small
     * enough to be seen whole; in a room it is smaller and nearer. It is always on her side of the wall in front of
     * her, however near that is: a bow close by is small and floats up before her eyes, so it looks the same to her.
     */
    public static Bow bow(double ahead, double aside, double above, double up, double eye) {
        double away = Math.min(BOW_AWAY, ahead - Math.min(BOW_WALL, ahead * 0.25));
        double half = away * 0.56;
        // a tree beside it may hide a foot of it, rather than leave a bow too small to see
        half = Math.max(Math.min(1.6, away * 0.3), Math.min(half, Math.min(aside, above) - 0.25));
        // its feet about 24 degrees under the middle of her view, but on the ground where that is higher
        double look = Math.tan(Math.toRadians(Math.max(0, Math.min(45, up))));
        double lift = Math.max(0, Math.min(eye + away * (look - 0.45), above - half - 0.25));
        return new Bow(away, half, lift, BOW_BAND * half / (BOW_AWAY * 0.56));
    }

    /** The size of the motes a bow {@code half} as wide is drawn with: fat from afar, fine close by (no smudge). */
    public static float bowMote(double half) {
        return (float) (half < 1.6 ? 1.54 * half / 1.6 : 1.2 + 0.9 * half / 4.2);
    }

    // ---- giving a wand ------------------------------------------------------------------------------------------------

    /**
     * Whether {@code /hcm wand give} may put a wand into an inventory whose first free slot is {@code firstEmpty}
     * (-1: none). With no free slot nothing is given: a wand is never dropped on the ground for her.
     */
    public static boolean givesInto(int firstEmpty) {
        return firstEmpty >= 0;
    }

    // ---- the recipe, and the wand's look where nobody in particular holds it -------------------------------------------

    /**
     * Whether a wand nobody in particular is holding (the recipe's result in the recipe book, a wand on the ground)
     * carries the pack's picture: HCM's models are in the pack <b>and</b> {@code kitchen.book_pictures} is on, the
     * same switch the Kitchen's foods follow, which an owner turns off when somebody plays without the pack and
     * would see a missing model. A wand somebody holds, or sees in a chest they open, follows that player's own pack.
     */
    public static boolean bookPictured(boolean packActive, boolean bookPictures) {
        return packActive && bookPictures;
    }
}
