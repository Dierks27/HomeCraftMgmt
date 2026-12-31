package com.dierks.homecraft.emote;

/** Who may do a move now, and what the swap-hands key opens. Pure. */
public final class EmoteRules {

    /** So long after one ended the next may begin (ms): enough that nobody hammers it, too short to notice. */
    public static final long PAUSE_MS = 1_000;

    /** Why not. */
    public enum No {
        OFF("Emotes are switched off here."),
        MAY_NOT("You may not do that."),
        /** Dead, asleep, a spectator, on somebody's back: nothing to say. */
        NOT_NOW(""),
        GAME("Not in the middle of a game."),
        RIDING("Get off first."),
        WATER("Not in the water."),
        FLYING("Not in the air."),
        MONSTER("Not with a monster so near."),
        /** One is going on, or ended a moment ago. */
        BUSY("");

        private final String words;

        No(String words) {
            this.words = words;
        }

        /** What to tell somebody who asked for it by the command, or nothing. */
        public String words() {
            return words;
        }
    }

    /**
     * How somebody is now.
     *
     * @param here     alive, awake, in the world, not a spectator
     * @param game     in a game, or on the way in or out of one; a visit to the Clubhouse, the castle or the Hub is none
     * @param hides    in a round of Hide and Seek, or of the Snowball Fight: a move would give them away
     * @param riding   sitting, riding, carrying somebody
     * @param window   a chest or another screen is open
     * @param busy     lying in the snow, or doing a move already
     * @param sinceEnd how long ago the last one ended (ms)
     */
    record Now(boolean here, boolean game, boolean hides, boolean riding, boolean wet, boolean flying, boolean ground,
               boolean window, boolean monster, boolean busy, long sinceEnd) {
    }

    private EmoteRules() {
    }

    /** Why this one can't do a move now, or null when they can. */
    static No refusal(Now n) {
        if (n.game() || n.hides()) {
            return No.GAME;
        }
        if (!n.here() || n.window()) {
            return No.NOT_NOW;
        }
        if (n.busy() || n.sinceEnd() < PAUSE_MS) {
            return No.BUSY;
        }
        if (n.riding()) {
            return No.RIDING;
        }
        if (n.wet()) {
            return No.WATER;
        }
        if (n.flying() || !n.ground()) {
            return No.FLYING;
        }
        return n.monster() ? No.MONSTER : null;
    }

    /**
     * Whether the swap-hands key opens the pictures. At home it does with nothing in either hand, or while crouching with
     * anything in them; otherwise it swaps, as it always did, and with the wand it opens the spells. On a visit to the
     * Clubhouse, the castle or the Hub it swaps nothing anyway: there it always does.
     */
    static boolean opens(boolean emptyHands, boolean sneaking, boolean visit) {
        return visit || sneaking || emptyHands;
    }
}
