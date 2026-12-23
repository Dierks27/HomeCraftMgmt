package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * How hard each activity is: the turtle, the rabbit or the fox. <b>One choice for everybody</b>, and what is chosen is what
 * is played.
 *
 * <p><b>Who decides.</b> Whoever taps an animal on the {@link LevelStand} beside an activity chooses for everybody
 * ({@link #choose}); the last tap before a round begins counts. The choice holds, round after round, while the one who made
 * it is in the castle, and goes when they go. While nobody has chosen, the gentlest <b>usual</b> level of everybody visiting
 * is offered: the last one each of them tapped themselves <i>and</i> finished. Without one that is the turtle, the second
 * and the tenth time too: nobody is moved up behind their back.
 *
 * <p><b>A round</b> is what {@link #begin} says at that moment. While it lasts only a gentler tap changes it ({@link #now}),
 * by the one whose round it is; when that one has left, or nobody had chosen, by anybody. Every other tap is for the next
 * round.
 *
 * <p>Within a round, {@link Easing} helps somebody who is stuck.
 *
 * <p>Kept in {@code player_counters}: {@code castle.usual.<activity>} (1 to 3), {@code castle.done.<activity>} (how often it
 * was finished), and {@code castle.note.<what>}, a room's own small notes ({@link #note}). (What {@code castle.level.*} once
 * held was each player's own choice; it is no longer read.) A store that can't be read costs nobody their game: they have
 * the turtle for now.
 */
final class CastleLevels {

    /** Where it is kept. */
    interface Store {
        Map<String, Long> load(UUID player) throws Exception;

        void set(UUID player, String key, long value) throws Exception;
    }

    static final String PREFIX = "castle.";
    private static final String USUAL = PREFIX + "usual.";
    private static final String DONE = PREFIX + "done.";
    private static final String NOTE = PREFIX + "note.";

    /** What somebody tapped, for everybody: who first, and all who tapped the same since. */
    private record Choice(UUID by, SkillLevel level, Set<UUID> with) {
    }

    /**
     * One round of an activity, as it began.
     *
     * @param by whose it is: who had chosen; {@code null}: nobody had
     */
    record Round(CastleActivity activity, SkillLevel level, UUID by) {
    }

    private final Store store;
    private final Map<UUID, Map<String, Long>> known = new HashMap<>();
    private final Map<CastleActivity, Choice> choices = new EnumMap<>(CastleActivity.class);
    /** The level of each activity's last round, and everybody who has tapped it for that round, before it or since. */
    private final Map<CastleActivity, SkillLevel> playing = new EnumMap<>(CastleActivity.class);
    private final Map<CastleActivity, Set<UUID>> earnest = new EnumMap<>(CastleActivity.class);
    /** Everybody in the castle now. */
    private Supplier<? extends Collection<UUID>> visitors = List::of;

    CastleLevels(Store store) {
        this.store = store;
    }

    /** {@code here} says who is in the castle ({@link CastleKit} does this). */
    void visitors(Supplier<? extends Collection<UUID>> here) {
        this.visitors = here;
    }

    // ---- one level for everybody ---------------------------------------------------------------------------------------

    /** What the next round will be, for everybody: what the stand shows. */
    SkillLevel next(CastleActivity activity) {
        Choice c = choices.get(activity);
        if (c != null) {
            return c.level();
        }
        SkillLevel least = null;
        for (UUID id : visitors.get()) {
            SkillLevel theirs = usual(id, activity);
            theirs = theirs == null ? SkillLevel.EASY : theirs;
            least = least == null || theirs.ordinal() < least.ordinal() ? theirs : least;
        }
        return least == null ? SkillLevel.EASY : least;
    }

    /** {@code who} tapped a picture: from the next round on, for everybody. */
    void choose(UUID who, CastleActivity activity, SkillLevel level) {
        Choice c = choices.get(activity);
        if (c != null && c.level() == level) {
            c.with().add(who);
        } else {
            choices.put(activity, new Choice(who, level, new HashSet<>(Set.of(who))));
        }
        Set<UUID> now = earnest.computeIfAbsent(activity, a -> new HashSet<>());
        if (level == playing.get(activity)) {
            now.add(who);
        } else {
            now.remove(who);
        }
    }

    /** A round begins now. */
    Round begin(CastleActivity activity) {
        Choice c = choices.get(activity);
        Round r = new Round(activity, next(activity), c == null ? null : c.by());
        playing.put(activity, r.level());
        earnest.put(activity, c == null ? new HashSet<>() : new HashSet<>(c.with()));
        return r;
    }

    /** How hard {@code r} is now: gentler, when somebody who may say so has tapped a gentler picture since. */
    SkillLevel now(Round r) {
        Choice c = choices.get(r.activity());
        boolean gentler = c != null && c.level().ordinal() < r.level().ordinal();
        return gentler && (r.by() == null || c.with().contains(r.by()) || !visitors.get().contains(r.by())) ? c.level()
                : r.level();
    }

    /** Whether {@code who} has said themselves that this is how hard {@code r} should be. */
    boolean tapped(UUID who, Round r) {
        Choice c = choices.get(r.activity());
        return who.equals(r.by()) || earnest.getOrDefault(r.activity(), Set.of()).contains(who)
                || c != null && c.with().contains(who) && c.level() == now(r);
    }

    /**
     * Whether {@code who} only helps in this round of the fox's: they never asked for it, it is no usual level of theirs, and
     * one of {@code here} plays in earnest. Nothing they do wrong costs anything.
     */
    boolean helper(UUID who, Round r, Collection<UUID> here) {
        return r.level() == SkillLevel.HARD && !plays(who, r) && here.stream().anyMatch(id -> plays(id, r));
    }

    private boolean plays(UUID who, Round r) {
        SkillLevel usual = usual(who, r.activity());
        return tapped(who, r) || usual != null && usual != SkillLevel.EASY;
    }

    /** {@code who} finished {@code r} at {@code level}: when they had tapped it themselves, that is their usual one now. */
    void finished(UUID who, Round r, SkillLevel level) {
        if (tapped(who, r)) {
            usual(who, r.activity(), level);
        }
    }

    /** The level they last tapped themselves and finished, or {@code null}. */
    SkillLevel usual(UUID player, CastleActivity activity) {
        long n = of(player).getOrDefault(USUAL + activity.id(), 0L);
        return n >= 1 && n <= SkillLevel.values().length ? SkillLevel.values()[(int) n - 1] : null;
    }

    /** It is this one from now on (an admin's word). */
    void usual(UUID player, CastleActivity activity, SkillLevel level) {
        put(player, USUAL + activity.id(), level.number());
    }

    /** The castle is empty, or stops: nobody has chosen anything. */
    void clear() {
        choices.clear();
        playing.clear();
        earnest.clear();
    }

    // ---- what is known of each ------------------------------------------------------------------------------------------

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

    /** They are gone, and what they chose with them: read again when they come back. */
    void forget(UUID player) {
        known.remove(player);
        choices.values().removeIf(c -> c.by().equals(player));
        choices.values().forEach(c -> c.with().remove(player));
        earnest.values().forEach(all -> all.remove(player));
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
