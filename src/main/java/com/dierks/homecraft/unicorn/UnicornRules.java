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

    /** A unicorn nearer than this just whinnies; further, it comes to its rider's side (blocks). */
    public static final double BESIDE = 5.0;
    /** A unicorn left this far behind by a rider on foot is sent away (blocks). */
    public static final double LEFT_BEHIND = 48.0;
    /** A following unicorn further than this from its owner steps to their side instead of walking (blocks). */
    public static final double FOLLOW_JUMP = 14.0;
    /** A following unicorn starts walking when its owner is further than this (blocks). */
    public static final double FOLLOW_FROM = 5.0;

    private UnicornRules() {
    }

    // ---- where -----------------------------------------------------------------------------------------------------

    /**
     * Why a unicorn can't be called here, or {@code null} when it can.
     *
     * @param enabled       {@code unicorn.enabled}
     * @param owns          the unicorn is theirs
     * @param dead          they are dead
     * @param spectator     they are in spectator mode
     * @param inSession     they are in a world game (a race, the Clubhouse, the Hub)
     * @param homeFromGames no session and nothing sending them back
     * @param gamesWorld    they stand in a Games world
     * @param worldAllowed  the world is one of the unicorn's ({@code unicorn.worlds}; empty: the economy's)
     */
    public static String refusal(boolean enabled, boolean owns, boolean dead, boolean spectator, boolean inSession,
                                 boolean homeFromGames, boolean gamesWorld, boolean worldAllowed) {
        if (!enabled) {
            return "The unicorns are resting.";
        }
        if (!owns) {
            return "You don't have a unicorn yet.";
        }
        if (dead || spectator) {
            return "Not right now.";
        }
        if (inSession || !homeFromGames || gamesWorld) {
            return "Your unicorn waits outside. It can't come into the games.";
        }
        if (!worldAllowed) {
            return "Your unicorn can't come to this world.";
        }
        return null;
    }

    // ---- the horn in the hand ----------------------------------------------------------------------------------------

    /** What a right-click with the Unicorn Horn does. */
    public enum HornTap {
        /** It calls the unicorn, and the click does nothing else. */
        CALL,
        /** The block's own click happens (a door opens, a chest, a bed, a button) and the horn does nothing. */
        THE_BLOCKS
    }

    /**
     * What a right-click with the horn does: it calls, except on a block that does something when clicked, which
     * keeps its click, so a child with the horn in her hand still opens doors. Sneaking calls even there, as sneaking
     * uses any item on such a block.
     *
     * @param onBlock      the click is on a block (not the air)
     * @param interactable that block does something when clicked ({@code Material.isInteractable})
     * @param sneaking     the player is sneaking
     */
    public static HornTap hornTap(boolean onBlock, boolean interactable, boolean sneaking) {
        return onBlock && interactable && !sneaking ? HornTap.THE_BLOCKS : HornTap.CALL;
    }

    /**
     * The horns in a player's things that are too many: every place in {@code things} that holds one, but the first; all
     * of them for a player who has no unicorn ({@code keepOne} false). A horn is only a way to call, and a lost one is
     * made again free, so a second one is never worth keeping and one horn is all there ever is.
     */
    public static <T> List<Integer> spareHorns(List<T> things, Predicate<T> horn, boolean keepOne) {
        List<Integer> spare = new ArrayList<>();
        boolean kept = !keepOne;
        for (int i = 0; i < things.size(); i++) {
            if (horn.test(things.get(i))) {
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
    /** With {@code unicorn.soft_landing}: no fall is far enough, and none counts. */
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

    /** Whether a rider's own fall damage is cancelled: only on a unicorn, and only with the soft landing. */
    public static boolean sparesRider(boolean softLanding, boolean fallDamage, boolean ridingUnicorn) {
        return softLanding && fallDamage && ridingUnicorn;
    }

    // ---- a call ----------------------------------------------------------------------------------------------------

    /** What a call does. */
    public enum Call {
        /** No unicorn of theirs is out: one appears beside them. */
        APPEAR,
        /** Theirs is near: it whinnies (and nothing moves). */
        GREET,
        /** Theirs is in sight but not beside them: it comes to their side. */
        COME,
        /** Theirs is far away or in another world: it is sent away and a new one appears beside them. */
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
