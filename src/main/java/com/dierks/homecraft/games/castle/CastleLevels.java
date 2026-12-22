package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * How hard each player has each activity: the turtle, the rabbit or the fox.
 *
 * <p>Nobody chooses to begin with. <b>The first go at each thing is the turtle's</b>, so it can't be failed and shows how
 * it goes; from the second on it is the rabbit's, which takes a little thought. Whoever taps another picture (a
 * {@link LevelStand} stands beside every activity) has that one until they tap again.
 *
 * <p>Within a round, {@link Easing} helps somebody who is stuck.
 *
 * <p>Kept in {@code player_counters}: {@code castle.level.<activity>} (1 to 3, or nothing chosen) and
 * {@code castle.done.<activity>} (how often it was finished), and {@code castle.note.<what>}, a room's own small notes
 * ({@link #note}). A store that can't be read costs nobody their game: they
 * have the turtle for now.
 */
final class CastleLevels {

    /** Where it is kept. */
    interface Store {
        Map<String, Long> load(UUID player) throws Exception;

        void set(UUID player, String key, long value) throws Exception;
    }

    static final String PREFIX = "castle.";
    private static final String LEVEL = PREFIX + "level.";
    private static final String DONE = PREFIX + "done.";
    private static final String NOTE = PREFIX + "note.";

    private final Store store;
    private final Map<UUID, Map<String, Long>> known = new HashMap<>();

    CastleLevels(Store store) {
        this.store = store;
    }

    /** What {@code player} plays {@code activity} at now. */
    SkillLevel level(UUID player, CastleActivity activity) {
        long chosen = of(player).getOrDefault(LEVEL + activity.id(), 0L);
        if (chosen >= 1 && chosen <= SkillLevel.values().length) {
            return SkillLevel.values()[(int) chosen - 1];
        }
        return times(player, activity) == 0 ? SkillLevel.EASY : SkillLevel.NORMAL;
    }

    /** They tapped a picture: from the next round on. */
    void choose(UUID player, CastleActivity activity, SkillLevel level) {
        put(player, LEVEL + activity.id(), level.number());
    }

    /** How often they finished it, ever. */
    int times(UUID player, CastleActivity activity) {
        return (int) Math.min(Integer.MAX_VALUE, of(player).getOrDefault(DONE + activity.id(), 0L));
    }

    /** They finished it once more ({@link CastleEvening#finished} says so; nobody else needs to). */
    void done(UUID player, CastleActivity activity) {
        put(player, DONE + activity.id(), times(player, activity) + 1L);
    }

    /** Something a room must still know when they come back another day; 0 when nothing was noted. */
    long noted(UUID player, String what) {
        return of(player).getOrDefault(NOTE + what, 0L);
    }

    /** {@link #noted} from now on, a restart in between or not. */
    void note(UUID player, String what, long value) {
        put(player, NOTE + what, value);
    }

    /** They are gone: read again when they come back. */
    void forget(UUID player) {
        known.remove(player);
    }

    private Map<String, Long> of(UUID player) {
        return known.computeIfAbsent(player, id -> {
            try {
                return new HashMap<>(store.load(id));
            } catch (Exception e) {
                return new HashMap<>();
            }
        });
    }

    private void put(UUID player, String key, long value) {
        of(player).put(key, value);
        try {
            store.set(player, key, value);
        } catch (Exception ignored) {
            // kept until they leave; the next one is written again
        }
    }

    /** Help for whoever is stuck: after {@value #TRIES} wrong tries in a row, the rest of the round is easier. */
    static final class Easing {

        static final int TRIES = 3;

        private int wrong;
        private boolean on;

        /** A wrong try. @return whether the help begins now */
        boolean wrong() {
            wrong++;
            if (!on && wrong >= TRIES) {
                on = true;
                return true;
            }
            return false;
        }

        /** A right one: the count begins again (help that is on stays on). */
        void right() {
            wrong = 0;
        }

        /** Whether the help is on. */
        boolean on() {
            return on;
        }

        /** A new round. */
        void reset() {
            wrong = 0;
            on = false;
        }
    }
}
