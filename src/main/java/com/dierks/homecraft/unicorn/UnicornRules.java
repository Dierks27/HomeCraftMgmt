package com.dierks.homecraft.unicorn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The unicorn's rules, as plain functions with no server: where it may be called, what a call does, when it is sent
 * away, and the one-each book. Every caller asks here, so each rule is pinned by a test in one place.
 */
public final class UnicornRules {

    /** A unicorn nearer than this just answers; further, it comes running (blocks). */
    public static final double BESIDE = 5.0;
    /** A unicorn left this far behind by a rider on foot is sent away (blocks). */
    public static final double LEFT_BEHIND = 48.0;
    /** A following unicorn further than this from its owner steps to their side instead of walking (blocks). */
    public static final double FOLLOW_JUMP = 14.0;
    /** A following unicorn starts walking when its owner is further than this (blocks). */
    public static final double FOLLOW_FROM = 5.0;

    /**
     * Ten hearts, all of them red, as a player has. The hearts of what somebody rides stand where their food was, and the
     * game gives a horse between seven and fifteen of its own: with seven full ones and room for ten, one that nothing can
     * hurt looked as if it had been.
     */
    public static final double HEALTH = 20;
    /** Played beside it, the flute says goodbye once it has stood beside its rider, off its back, for so long (ticks) ... */
    public static final int SETTLED = 20 * 5;
    /** ... nothing was played for so long (ticks): whoever calls and calls wants it to stay ... */
    public static final int QUIET = 20 * 4;
    /** ... its rider has stood still for so long (ticks): who walks about with the flute in the hand isn't leaving it ... */
    public static final int STILL = 20;
    /** ... and the picture of the waving hand has been up for so long (ticks): no goodbye without it. */
    public static final int TOLD = 12;
    /** Whoever looks further off it than this (the cosine: 45 degrees) has turned away from it. */
    static final double AWAY = 0.707;
    /** A click with the flute so near beside it still means it, as with the wand (blocks), and from so near by. */
    static final double NEARLY = 1.2;
    static final double REACH = 4.5;

    private UnicornRules() {
    }

    // ---- where -----------------------------------------------------------------------------------------------------

    /** Why a unicorn doesn't come. */
    public enum No {
        RESTING("The unicorns are resting."),
        NOT_YOURS("You don't have a unicorn yet."),
        NOT_NOW("Not right now."),
        /** In a game, the castle, the Clubhouse, or a world that isn't one of the unicorn's. */
        AT_HOME("Your unicorn is at home! Play your flute there."),
        /** In the middle of Hide and Seek, or in a game in one of the unicorn's own worlds: they are at home already. */
        PLAYING("First we play! Your unicorn waits.");

        private final String words;

        No(String words) {
            this.words = words;
        }

        public String words() {
            return words;
        }
    }

    /**
     * Why a unicorn can't be called here, or {@code null} when it can.
     *
     * @param enabled       {@code unicorn.enabled}
     * @param owns          the unicorn is theirs
     * @param dead          they are dead
     * @param spectator     they are in spectator mode
     * @param inSession     they are in a world game (a race, the Clubhouse, the Hub)
     * @param inRound       they are in a round of Hide and Seek, outside or in the Clubhouse
     * @param homeFromGames no session and nothing sending them back
     * @param gamesWorld    they stand in a Games world
     * @param worldAllowed  the world is one of the unicorn's ({@code unicorn.worlds}; empty: the economy's)
     */
    public static No refusal(boolean enabled, boolean owns, boolean dead, boolean spectator, boolean inSession,
                             boolean inRound, boolean homeFromGames, boolean gamesWorld, boolean worldAllowed) {
        if (!enabled) {
            return No.RESTING;
        }
        if (!owns) {
            return No.NOT_YOURS;
        }
        if (dead || spectator) {
            return No.NOT_NOW;
        }
        if (inRound || inSession && !gamesWorld && worldAllowed) {
            return No.PLAYING;
        }
        if (inSession || !homeFromGames || gamesWorld || !worldAllowed) {
            return No.AT_HOME;
        }
        return null;
    }

    // ---- the flute in the bag ----------------------------------------------------------------------------------------

    /** What a look at somebody's things finds to do about their flute. */
    public enum Flute {
        /** Nothing: they have it, or have no unicorn, or a game holds their things. */
        LEAVE,
        /** They should have one and don't. */
        GIVE,
        /** They have no unicorn (any more): what they carry goes. */
        TAKE
    }

    /**
     * What to do about somebody's flute: whoever has a unicorn has it whenever they are at home.
     *
     * @param known  their rows are read (nothing is done about somebody not known yet)
     * @param owns   the unicorn is theirs
     * @param on     the unicorns are on for them
     * @param home   home from every game and not in a Games world, long enough for their own things to be back
     * @param alive  alive, and no spectator
     * @param has    they carry one
     */
    public static Flute flute(boolean known, boolean owns, boolean on, boolean home, boolean alive, boolean has) {
        if (!known) {
            return Flute.LEAVE;
        }
        if (!owns) {
            return has ? Flute.TAKE : Flute.LEAVE;
        }
        return on && home && alive && !has ? Flute.GIVE : Flute.LEAVE;
    }

    /** Where a new flute goes, and where what lies there goes first ({@code -1}: nothing does). */
    public record Place(int slot, int moved) {
    }

    /**
     * Where a new flute goes among the 36 places of a bag (0 to 8 the hot bar): the first free one of the hot bar. With
     * the hot bar full it still goes there, as somebody of four finds nothing in her bag: the last thing that isn't in
     * her hand and may move steps into the bag. With nothing there that may move, the flute goes into the bag itself.
     *
     * @param free which places are empty
     * @param may  which things may be moved (no wand, no prize of HCM's)
     * @param held the place in the hand
     * @return null when every place is taken
     */
    public static Place place(boolean[] free, boolean[] may, int held) {
        int bag = -1;
        for (int i = 0; i < free.length; i++) {
            if (free[i]) {
                if (i < 9) {
                    return new Place(i, -1);
                }
                bag = i;
                break;
            }
        }
        if (bag < 0) {
            return null;
        }
        for (int i = 8; i >= 0; i--) {
            if (i != held && may[i]) {
                return new Place(i, bag);
            }
        }
        return new Place(bag, -1);
    }

    // ---- the flute in the hand ----------------------------------------------------------------------------------------

    /** What a right-click with the Unicorn Flute does. */
    public enum FluteTap {
        /** It calls the unicorn, and the click does nothing else. */
        CALL,
        /** The block's own click happens (a door opens, a chest, a bed, a button) and the flute does nothing. */
        THE_BLOCKS
    }

    /**
     * What a right-click with the flute does: it calls, except on a block that does something when clicked, which
     * keeps its click, so a child with the flute in her hand still opens doors. Sneaking calls even there, as sneaking
     * uses any item on such a block.
     *
     * @param onBlock      the click is on a block (not the air)
     * @param interactable that block does something when clicked ({@code Material.isInteractable})
     * @param sneaking     the player is sneaking
     */
    public static FluteTap fluteTap(boolean onBlock, boolean interactable, boolean sneaking) {
        return onBlock && interactable && !sneaking ? FluteTap.THE_BLOCKS : FluteTap.CALL;
    }

    /**
     * Whether a block that counts as one that does something when clicked does nothing for a flute, by its name: a fence
     * only takes a lead, a pumpkin shears, TNT a flame. A click there would be answered by nothing at all, so it calls.
     */
    public static boolean idle(String material) {
        return material.endsWith("_FENCE") || material.equals("PUMPKIN") || material.equals("TNT");
    }

    /**
     * The flutes in a player's things that are too many: every place in {@code things} that holds one, but the first; all
     * of them for a player who has no unicorn ({@code keepOne} false). A flute is only a way to call, and a lost
     * one is made again free, so a second one is never worth keeping and one is all there ever is.
     */
    public static <T> List<Integer> spareFlutes(List<T> things, Predicate<T> flute, boolean keepOne) {
        List<Integer> spare = new ArrayList<>();
        boolean kept = !keepOne;
        for (int i = 0; i < things.size(); i++) {
            if (flute.test(things.get(i))) {
                if (kept) {
                    spare.add(i);
                }
                kept = true;
            }
        }
        return spare;
    }

    // ---- falling -----------------------------------------------------------------------------------------------------

    /** A vanilla horse's own fall attributes: it falls this far unhurt, and takes this share of the rest. */
    public static final double HORSE_SAFE_FALL = 6.0;
    public static final double HORSE_FALL_MULTIPLIER = 0.5;
    /** With {@code unicorn.glide} or {@code unicorn.soft_landing}: no fall is far enough, and none counts. */
    public static final double SOFT_SAFE_FALL = 1024.0;

    /**
     * The fall attributes a unicorn has: {@code {safe fall distance, fall damage multiplier}}. The server passes a
     * mount's fall on to its rider only when the mount's own fall damage is above zero, so a unicorn with a soft
     * landing spares its rider everything, and one without is a vanilla horse to its rider (unhurt up to six blocks,
     * then hurt as on any horse), though nothing ever hurts the unicorn itself.
     */
    public static double[] fall(boolean softLanding) {
        return softLanding ? new double[]{SOFT_SAFE_FALL, 0.0} : new double[]{HORSE_SAFE_FALL, HORSE_FALL_MULTIPLIER};
    }

    /** What the world itself does to somebody: none of it reaches them on a unicorn that glides. What bites or shoots does. */
    static final Set<String> WORLD = Set.of("FALL", "FIRE", "FIRE_TICK", "LAVA", "HOT_FLOOR", "CAMPFIRE", "CONTACT",
            "FREEZE", "SUFFOCATION", "FLY_INTO_WALL");

    /**
     * Whether a damage to a player is spared them.
     *
     * @param glide       {@code unicorn.glide}
     * @param softLanding {@code unicorn.soft_landing}: with the glide off, a rider's falls
     * @param cause       the damage's cause, by its name
     * @param riding      they sit on a unicorn
     * @param floating    they have just left one in the air
     */
    public static boolean spares(boolean glide, boolean softLanding, String cause, boolean riding, boolean floating) {
        boolean fall = cause.equals("FALL");
        return riding && (glide && WORLD.contains(cause) || softLanding && fall) || floating && glide && fall;
    }

    // ---- a call ----------------------------------------------------------------------------------------------------

    /** What a call does. */
    public enum Call {
        /** No unicorn of theirs is out: one comes running from some way off. */
        APPEAR,
        /** Theirs is near: it answers with a whinny and a hop. */
        GREET,
        /** Theirs is in sight but not beside them: it comes running. */
        COME,
        /** Theirs is far away or in another world: it is sent away there and comes running here. */
        AGAIN,
        /** They are riding it: nothing to do. */
        RIDING
    }

    /**
     * What a call does.
     *
     * @param out       a unicorn of theirs is out (alive, loaded)
     * @param riding    they are sitting on it
     * @param sameWorld it is in their world
     * @param distance  how far it is (blocks; ignored in another world)
     * @param far       {@code unicorn.come_distance}: further than this it is sent away and appears again
     */
    public static Call call(boolean out, boolean riding, boolean sameWorld, double distance, double far) {
        if (!out) {
            return Call.APPEAR;
        }
        if (riding) {
            return Call.RIDING;
        }
        if (!sameWorld || distance > far) {
            return Call.AGAIN;
        }
        return distance <= BESIDE ? Call.GREET : Call.COME;
    }

    /** Where somebody looks who has their unicorn beside them. */
    public enum Look {
        /** At it, or so nearly that a click means to get on. */
        AT_IT,
        /** It is before them: a click there is never a goodbye. */
        NEAR_IT,
        AWAY
    }

    /**
     * @param far    how far it is from their eyes (blocks)
     * @param cosine of the angle between where they look and where it is
     * @param wide   half its width (blocks)
     */
    public static Look look(double far, double cosine, double wide) {
        if (cosine < AWAY) {
            return Look.AWAY;
        }
        double beside = far * Math.sqrt(Math.max(0, 1 - cosine * cosine)) - wide;
        return far <= REACH && beside <= NEARLY ? Look.AT_IT : Look.NEAR_IT;
    }

    /**
     * Whether the flute says goodbye: theirs stands beside them with nobody on it, has done so for a while, and they stand
     * still and look away from it.
     *
     * @param what   what a call would do
     * @param coming it is still on its way, waits for them outside, or is going already
     * @param ridden somebody sits on it
     * @param look   where they look
     * @param beside how long it has stood beside them with nobody on it (ticks)
     * @param quiet  how long ago the flute was played before this (ticks)
     * @param still  how long they have stood still (ticks)
     */
    public static boolean farewell(Call what, boolean coming, boolean ridden, Look look, int beside, int quiet, int still) {
        return what == Call.GREET && !coming && !ridden && look == Look.AWAY && beside >= SETTLED && quiet >= QUIET
                && still >= STILL;
    }

    /** What the flute would do now, as the picture over the hot bar shows it to whoever holds it. */
    public enum Hint {
        NONE, COMES, GOODBYE
    }

    /**
     * @param holds    they hold the flute and may play it here
     * @param out      theirs is out
     * @param farewell {@link #farewell}
     */
    public static Hint hint(boolean holds, boolean out, boolean farewell) {
        if (!holds) {
            return Hint.NONE;
        }
        return !out ? Hint.COMES : farewell ? Hint.GOODBYE : Hint.NONE;
    }

    // ---- going -----------------------------------------------------------------------------------------------------

    /** Why a unicorn that is out goes away now, or {@code null} while it stays. */
    public static String sentAway(boolean enabled, boolean ownerOnline, boolean ownerDead, boolean ownerInGame,
                                  boolean sameWorld, boolean ownerRiding, double distance, boolean worldAllowed) {
        if (!enabled) {
            return "the unicorns are off";
        }
        if (!ownerOnline) {
            return "its rider left";
        }
        if (ownerInGame) {
            return "its rider went to a game";
        }
        if (!sameWorld) {
            return "its rider changed world";
        }
        if (!worldAllowed) {
            return "not a world of the unicorn's";
        }
        if (ownerDead) {
            return "its rider died";
        }
        if (!ownerRiding && distance > LEFT_BEHIND) {
            return "left behind";
        }
        return null;
    }

    /** What a following unicorn does about an owner on foot. */
    public enum Follow {
        STAY, WALK, STEP_BESIDE
    }

    /** What a unicorn with nobody on it does about its owner on foot {@code distance} away. */
    public static Follow follow(boolean followOn, boolean ownerRidingSomething, double distance) {
        if (!followOn || ownerRidingSomething || distance <= FOLLOW_FROM) {
            return Follow.STAY;
        }
        return distance > FOLLOW_JUMP ? Follow.STEP_BESIDE : Follow.WALK;
    }

    // ---- flowers --------------------------------------------------------------------------------------------------

    /**
     * The ground a flower blooms on, by its block's name. Named one by one: the {@code dirt} block tag is only the
     * three dirts on 26.2 (grass is not in it), which the live check found when no flower ever bloomed on a meadow.
     */
    static final Set<String> BLOOMS_ON = Set.of("GRASS_BLOCK", "DIRT", "COARSE_DIRT", "ROOTED_DIRT", "PODZOL",
            "MYCELIUM", "MOSS_BLOCK", "PALE_MOSS_BLOCK", "MUD", "SNOW_BLOCK");

    /** Whether a flower may bloom on a block of this material ({@code Material.name()}). */
    public static boolean bloomsOn(String material) {
        return material != null && BLOOMS_ON.contains(material);
    }

    // ---- one each --------------------------------------------------------------------------------------------------

    /**
     * Who has which unicorn out: at most one a player. Putting a second out names the first, which the caller removes.
     */
    public static final class Book {
        private final Map<UUID, UUID> byOwner = new HashMap<>();
        private final Map<UUID, UUID> byUnicorn = new HashMap<>();

        /** {@code owner}'s unicorn is now {@code unicorn}. @return the one that was out before (to remove), or null */
        public UUID put(UUID owner, UUID unicorn) {
            UUID before = byOwner.put(owner, unicorn);
            if (before != null) {
                byUnicorn.remove(before);
            }
            byUnicorn.put(unicorn, owner);
            return before != null && !before.equals(unicorn) ? before : null;
        }

        /** The unicorn {@code owner} has out, or null. */
        public UUID of(UUID owner) {
            return byOwner.get(owner);
        }

        /** Whose {@code unicorn} is, or null when it is nobody's (a leftover). */
        public UUID owner(UUID unicorn) {
            return byUnicorn.get(unicorn);
        }

        /** {@code owner}'s unicorn is gone. @return the one that was out, or null */
        public UUID remove(UUID owner) {
            UUID was = byOwner.remove(owner);
            if (was != null) {
                byUnicorn.remove(was);
            }
            return was;
        }

        /** Every owner with a unicorn out. */
        public java.util.Set<UUID> owners() {
            return new java.util.HashSet<>(byOwner.keySet());
        }

        public int size() {
            return byOwner.size();
        }

        /**
         * Whether an entity tagged as {@code tagOwner}'s unicorn is a leftover: not the one the book has for them (a
         * crash, a chunk that came back, a second one somehow). A leftover is removed when seen.
         */
        public boolean leftover(UUID tagOwner, UUID entity) {
            return tagOwner == null || !entity.equals(byOwner.get(tagOwner));
        }
    }
}
