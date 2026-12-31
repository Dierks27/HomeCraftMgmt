package com.dierks.homecraft.emote;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Who doesn't see the real one now, because a figure stands in their place. The real one stays where they are: each viewer's
 * client alone is told that they wear and hold nothing, and then that they are invisible; and at the end the same the other
 * way round. In this order: whoever is told "invisible" first sees a dress stand there empty, and whoever is told "seen
 * again" first sees somebody bare.
 */
final class Unseen {

    /** What is told to one viewer. */
    interface Told {
        /** Whether they are here to be told. */
        boolean here(UUID viewer);

        /** The real one wears and holds what they do, or nothing. */
        void clothes(UUID viewer, boolean on);

        /** The real one is seen, or not. */
        void seen(UUID viewer, boolean seen);

        /**
         * They aren't here to be told, but whatever the server itself keeps from them ends all the same: somebody hidden from
         * them altogether would stay so, in whatever world they come back from.
         */
        void free(UUID viewer);
    }

    private final Told told;
    private final Set<UUID> gone = new HashSet<>();

    Unseen(Told told) {
        this.told = told;
    }

    /** The real one is gone for this viewer. As often as you like. */
    void gone(UUID viewer) {
        if (told.here(viewer) && gone.add(viewer)) {
            told.clothes(viewer, false);
            told.seen(viewer, false);
        }
    }

    boolean isGone(UUID viewer) {
        return gone.contains(viewer);
    }

    /** They came in sight of the real one anew, and were told how they are: it is done once more. */
    void anew(UUID viewer) {
        gone.remove(viewer);
    }

    /** What the real one wears or holds has changed, and the server has told everybody: for whom they are gone it is nothing. */
    void bare() {
        for (UUID viewer : Set.copyOf(gone)) {
            if (told.here(viewer)) {
                told.clothes(viewer, false);
            }
        }
    }

    /** This viewer is out of it: they left, or went to another world. */
    void left(UUID viewer) {
        gone.remove(viewer);
        told.free(viewer);
    }

    /** Everybody sees the real one again. As often as you like. If it goes wrong for one viewer, the others are told all the same. */
    void back() {
        RuntimeException wrong = null;
        for (UUID viewer : Set.copyOf(gone)) {
            gone.remove(viewer);
            try {
                if (told.here(viewer)) {
                    told.clothes(viewer, true);
                    told.seen(viewer, true);
                }
            } catch (RuntimeException e) {
                wrong = e;
            }
            try {
                told.free(viewer);
            } catch (RuntimeException e) {
                wrong = e;
            }
        }
        if (wrong != null) {
            throw wrong;
        }
    }
}
