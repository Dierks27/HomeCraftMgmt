package com.dierks.homecraft.unicorn;

/**
 * Now and then a unicorn needs its doctor: a few of its hearts are down and a small bubble over it shows what it would like.
 * Plain rules: when, and for how long. It is never more than that: nothing else about it changes, it comes and carries its
 * rider as ever, it can't get worse, and with nobody to help it is well again by itself after a while.
 */
final class UnicornNeeds {

    /** What it needs. Anything kind helps against either ({@link UnicornCare.Treat}). */
    enum Need {
        /** It has carried somebody for a good while. */
        HUNGRY,
        /** It went through something hot, or came down a little hard. */
        OUCH
    }

    /** It is hungry after so much riding (ticks: a quarter of an hour), and hurts itself no sooner than after so much. */
    static final int HUNGRY_AFTER = 20 * 60 * 15;
    static final int OUCH_AFTER = 20 * 60 * 5;
    /** So long between two needs at the least (ticks: an hour): a few times an evening, never a chore. */
    static final int BETWEEN = 20 * 60 * 60;
    /** With nobody to help it is well again after so long (ticks). */
    static final int BY_ITSELF = 20 * 60 * 10;
    /** So much of its health is gone meanwhile: three of its ten hearts. */
    static final double DOWN = 6;

    private UnicornNeeds() {
    }

    /**
     * What it needs from now on, or null.
     *
     * @param ridden how long its rider has sat on it since it last needed something (ticks)
     * @param since  how long ago that was (ticks)
     * @param bump   it has just come down hard, or is in the fire
     */
    static Need need(int ridden, int since, boolean bump) {
        if (since < BETWEEN) {
            return null;
        }
        return bump && ridden >= OUCH_AFTER ? Need.OUCH : ridden >= HUNGRY_AFTER ? Need.HUNGRY : null;
    }

    /** Whether it is well again by itself, {@code since} ticks after it began. */
    static boolean passes(int since) {
        return since >= BY_ITSELF;
    }

    /** Its health while it needs {@code need} (null: nothing). */
    static double health(Need need) {
        return need == null ? UnicornRules.HEALTH : UnicornRules.HEALTH - DOWN;
    }
}
