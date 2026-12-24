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
 * <p><b>Who decides.</b> Whoever chooses an animal at the {@link LevelStand} beside an activity chooses for everybody
 * ({@link #choose}); the last tap before a round begins counts. The choice holds, round after round, while the one who made
 * it is in the castle, and goes when they go; it is of everybody who tapped the same. While nobody has chosen, the gentlest
 * <b>usual</b> level of everybody visiting is offered: the last one each of them tapped themselves <i>and</i> finished.
 * Without one that is the turtle, the second and the tenth time too: nobody is moved up behind their back.
 *
 * <p><b>A round</b> is what {@link #begin} says at that moment. It belongs to everybody who chose it, before or while it is
 * played; one that was only offered belongs to those whose usual level it is. While it lasts only a gentler tap changes it
 * ({@link #now}), and only when none of them who is still there holds on to it. Every other tap is for the next
 * round; and so is every tap once there is nothing left to play ({@link #over}).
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

    /** What was tapped, for everybody, and by whom: all who tapped the same since. */
    private record Choice(SkillLevel level, Set<UUID> by) {
    }

    /** One round of an activity. */
    static final class Round {
        private final CastleActivity activity;
        /** Whose it is: they want it as it is now. */
        private final Set<UUID> owners;
        private SkillLevel level;
        private boolean over;

        private Round(CastleActivity activity, SkillLevel level, Collection<UUID> owners) {
            this.activity = activity;
            this.level = level;
            this.owners = new HashSet<>(owners);
        }

        /** How hard it is, as last looked ({@link CastleLevels#now}). */
        SkillLevel level() {
            return level;
        }
    }

    private final Store store;
    private boolean littles = true;
    private final Map<UUID, Map<String, Long>> known = new HashMap<>();
    private final Map<CastleActivity, Choice> choices = new EnumMap<>(CastleActivity.class);
    /** Each activity's last round. */
    private final Map<CastleActivity, Round> rounds = new EnumMap<>(CastleActivity.class);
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

    /** {@code who} tapped a picture: from the next round on, for everybody; and it says what they think of the one that is on. */
    void choose(UUID who, CastleActivity activity, SkillLevel level) {
        Choice c = choices.get(activity);
        if (c != null && c.level() == level) {
            c.by().add(who);
        } else {
            choices.put(activity, new Choice(level, new HashSet<>(Set.of(who))));
        }
        Round r = rounds.get(activity);
        if (r != null && !r.over) {
            if (level == r.level) {
                r.owners.add(who);
            } else if (level.ordinal() < r.level.ordinal()) {
                r.owners.remove(who);
            }
        }
    }

    /** Whether what is chosen now is {@code level}, and {@code who} is one of those who tapped it. */
    boolean chose(UUID who, CastleActivity activity, SkillLevel level) {
        Choice c = choices.get(activity);
        return c != null && c.level() == level && c.by().contains(who);
    }

    /** A round begins now. */
    Round begin(CastleActivity activity) {
        Choice c = choices.get(activity);
        SkillLevel level = next(activity);
        Round r = new Round(activity, level, c != null ? c.by()
                : visitors.get().stream().filter(id -> usual(id, activity) == level).toList());
        rounds.put(activity, r);
        return r;
    }

    /** How hard {@code r} is now: gentler, when somebody tapped a gentler picture since and nobody it belongs to minds. */
    SkillLevel now(Round r) {
        return now(r, visitors.get());
    }

    /** The same, when only {@code here} still have a say in it: whoever has been off elsewhere for long hasn't. */
    SkillLevel now(Round r, Collection<UUID> here) {
        Choice c = choices.get(r.activity);
        if (!r.over && c != null && c.level().ordinal() < r.level.ordinal()
                && here.stream().noneMatch(r.owners::contains)) {
            r.level = c.level();
            r.owners.addAll(c.by());
        }
        return r.level;
    }

    /** There is nothing left to play in {@code r}: whatever is tapped from now on is for the next one. */
    void over(Round r) {
        r.over = true;
    }

    /** Whether {@code who} has said themselves that this is how hard {@code r} should be. */
    boolean tapped(UUID who, Round r) {
        return r.owners.contains(who);
    }

    /**
     * Whether {@code who} only helps in this round of the fox's: they never asked for it, the fox is no usual level of
     * theirs, and one of {@code here} plays in earnest. Nothing they do wrong costs anything.
     */
    boolean helper(UUID who, Round r, Collection<UUID> here) {
        return r.level == SkillLevel.HARD && !plays(who, r) && here.stream().anyMatch(id -> plays(id, r));
    }

    private boolean plays(UUID who, Round r) {
        return tapped(who, r) || usual(who, r.activity) == SkillLevel.HARD;
    }

    /** {@code who} finished {@code r} at {@code level}: when they had tapped it themselves, that is their usual one now. */
    void finished(UUID who, Round r, SkillLevel level) {
        if (tapped(who, r)) {
            usual(who, r.activity, level);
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
        rounds.clear();
    }

    // ---- what is known of each ------------------------------------------------------------------------------------------

    /** How often they finished it, ever. */
    int times(UUID player, CastleActivity activity) {
        return (int) Math.min(Integer.MAX_VALUE, of(player).getOrDefault(DONE + activity.id(), 0L));
    }

    /**
     * Whether a round that begins now with these is a little one, so a small child comes to its happy end soon: on the
     * turtle, and none of them ever finished one.
     */
    boolean little(CastleActivity activity, SkillLevel level, Collection<UUID> who) {
        return littles && level == SkillLevel.EASY && !who.isEmpty() && who.stream().allMatch(id -> times(id, activity) == 0);
    }

    /** For the tests: whether there are any. */
    void littles(boolean any) {
        littles = any;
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
        choices.values().forEach(c -> c.by().remove(player));
        choices.values().removeIf(c -> c.by().isEmpty()); // whoever tapped the same keeps it
        rounds.values().forEach(r -> r.owners.remove(player));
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

        /** The help is on from now on, whatever was tried. */
        void help() {
            on = true;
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
