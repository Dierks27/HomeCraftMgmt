package com.dierks.homecraft.unicorn;

/**
 * Caring for a unicorn, as plain rules: what it likes, what of that is used up, and when it has had enough. Nothing ever
 * hurts it, so nothing here heals it either; it is as well as it looks ({@link UnicornRules#HEALTH}), and thanks whoever is
 * kind to it with hearts, a happy whinny and its nose.
 */
final class UnicornCare {

    /** It chews this long on a bite, and drinks this long (ticks). */
    static final int CHEWS = 30;
    /**
     * It thanks whoever was kind to it for so long (ticks), and they don't get on meanwhile: with the last apple gone, and it
     * stepping nearer and hopping for joy, the finger may still be on the button.
     */
    static final int THANKS = 50;
    /** So much in so many ticks is enough for it: more isn't taken, and a click gets on it again. */
    static final int ENOUGH = 4;
    static final int LATELY = 20 * 60;

    private UnicornCare() {
    }

    /** What is held out to it. */
    enum Treat {
        /** A potion of healing or regeneration, splash, lingering or to drink. */
        POTION,
        /** Anything a horse eats. */
        FOOD,
        /** The same made with gold. */
        GOLD,
        /** An enchanted golden apple: nobody can make another one, so it is only licked. */
        TOO_GOOD
    }

    /**
     * What {@code material} is to a unicorn, or null when it is nothing to it.
     *
     * @param plain one of the game's own things (a dish of the Kitchen's or a prize made on one is not)
     * @param heals it is a potion that heals or regenerates
     */
    static Treat treat(String material, boolean plain, boolean heals) {
        return switch (material) {
            case "POTION", "SPLASH_POTION", "LINGERING_POTION" -> plain && heals ? Treat.POTION : null;
            case "APPLE", "CARROT", "SUGAR", "WHEAT", "HAY_BLOCK" -> plain ? Treat.FOOD : null;
            case "GOLDEN_APPLE", "GOLDEN_CARROT" -> plain ? Treat.GOLD : null;
            case "ENCHANTED_GOLDEN_APPLE" -> plain ? Treat.TOO_GOOD : null;
            default -> null;
        };
    }

    /** What it does with what is held out. */
    enum Bite {
        TAKES,
        /** It licks it and is as happy, and nothing is used. */
        LICKS,
        /** It has its mouth full: nothing happens, and nothing is used. */
        CHEWS,
        /** It has had enough: nothing is used, and the click is one like any other. */
        FULL
    }

    /**
     * What it does with {@code treat}. While it needs its doctor it takes whatever helps. One that is well takes one costly
     * thing in a while, and only licks the next.
     *
     * @param needs it needs something
     * @param since how long ago it was last given something (ticks)
     * @param had   how often it was, in the last {@link #LATELY}
     * @param dear  it took a potion or something of gold in that time
     */
    static Bite bite(Treat treat, boolean needs, int since, int had, boolean dear) {
        if (since < CHEWS) {
            return Bite.CHEWS;
        }
        if (!needs && had >= ENOUGH) {
            return Bite.FULL;
        }
        return treat == Treat.TOO_GOOD || !needs && dear && costly(treat) ? Bite.LICKS : Bite.TAKES;
    }

    static boolean costly(Treat treat) {
        return treat != Treat.FOOD;
    }

    /**
     * Whether a click with nothing for it in the hand strokes it: anybody else's does, and its rider's when they sneak (one
     * without sneaking gets on).
     */
    static boolean strokes(boolean theirs, boolean emptyHand, boolean sneaking) {
        return emptyHand && (!theirs || sneaking);
    }
}
