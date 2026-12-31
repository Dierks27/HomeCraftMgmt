package com.dierks.homecraft.emote;

/** What HCM's own people do when somebody does a move in front of them. Pure. */
final class AnswerRules {

    /** They answer whoever is this near (blocks) and in front of them within so many degrees of where they look. */
    static final double NEAR = 6;
    static final double ASIDE = 60;
    /** One of them answers at most this often (ticks); those who always answer, every time. */
    static final int EACH = 120;
    /** How far one steps up for a high five or a hug (blocks). */
    static final double STEPS = 3;
    /** The heart of a kiss is there after so many ticks of the move; a catching hand is up a little later than it begins. */
    static final int HEART_THERE = 42;

    /** Whoever asks while another is answered comes next; but not after so many ticks, and a kiss that has long flown by is waved at. */
    static final int NEXT = 100;
    static final int CAUGHT = 20;

    private AnswerRules() {
    }

    /** Whether this one answers: Pip and Lady Thimble always do, the others two times in three. {@code dice} is 0 to 1. */
    static boolean answers(boolean always, double dice) {
        return always || dice < 2 / 3.0;
    }

    /**
     * What they do back.
     *
     * @param curtsies whether they curtsy instead of bowing
     * @param sits     from a chair nobody steps up, bows or dances: they wave, or clap
     */
    static Emote answer(Emote asked, boolean curtsies, boolean sits, double dice) {
        return switch (asked) {
            case WAVE -> Emote.WAVE;
            case FLEX -> !sits && dice > 2 / 3.0 ? Emote.FLEX : Emote.CLAP;
            case CHEER -> Emote.CHEER;
            case KISS, CATCH -> Emote.CATCH;
            case CLAP -> sits ? Emote.WAVE : bow(curtsies);
            case BOW, CURTSY -> sits ? Emote.WAVE : bow(curtsies);
            case TWIRL -> Emote.CLAP;
            case DANCE -> sits ? Emote.CLAP : Emote.DANCE;
            case LAUGH -> Emote.LAUGH;
            case FIVE, HUG, SNUG -> sits ? Emote.WAVE : asked;
        };
    }

    private static Emote bow(boolean curtsies) {
        return curtsies ? Emote.CURTSY : Emote.BOW;
    }

    /** How many ticks after the other's move began they begin theirs: they have seen what it is, and turn. */
    static int after(Emote asked) {
        return asked == Emote.KISS ? HEART_THERE - 6 : asked.two() ? 8 : 14;
    }
}
