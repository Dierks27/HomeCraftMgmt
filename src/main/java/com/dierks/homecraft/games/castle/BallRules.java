package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleLevels.Easing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The ball's rules, and nothing of the server: which tile is next, for whom, and what a step does. {@link RoyalBall} shows
 * it and plays the music.
 *
 * <p>The floor is nine tiles, numbered as they are read: 0 to 2 in the row before the stage, 6 to 8 in the row furthest
 * from it, {@value #MIDDLE} in the middle.
 *
 * <ol>
 *   <li><b>Calling.</b> A frog was tapped: a place to begin glows ({@link #start}), and with two in the room one more
 *       opposite it. Whoever stands on them are the dancers.</li>
 *   <li><b>Dancing.</b> {@value #STEPS} steps, each to a tile beside the last (corner to corner counts), in groups. On the
 *       turtle a group is one step and its tile glows until it is stepped on. On the rabbit three are shown and then danced
 *       from memory; on the fox three, four and five.</li>
 *   <li><b>Gold.</b> After the last step the middle glows gold: whoever danced steps on it and that is the finale.</li>
 * </ol>
 *
 * <p><b>For two</b> the second dancer's steps are the first one's turned about the middle of the floor: up here is down
 * there, left is right. They never meet on a tile until the golden one, and a step is done when both stand where they
 * should at the same moment, in any order. On the fox each is shown only every other step ({@link #shownTo}) and has to
 * look what the other does.
 *
 * <p><b>Nothing is timed.</b> A tile somebody only crosses means nothing; one they stay on for a moment that isn't theirs
 * is a wrong step, which costs nothing: what is left of the group is shown again, and after three wrong ones in a row the
 * rest of it glows one tile at a time. No step is ever undone.
 *
 * <p><b>Nobody can hold it up.</b> A dancer who walks off while the other waits, or stands about for {@value #IDLE} ticks,
 * is danced on without; somebody else on the floor takes the place of one who is gone; a second one who comes onto the
 * floor dances from the next group on. The ball is as hard as it is for the gentlest who is there.
 */
final class BallRules {

    static final int STEPS = 12;
    static final int TILES = 9;
    static final int MIDDLE = 4;
    /** Where the first dancer begins: at the back, with the whole floor and the stage before her. */
    static final int START = 7;
    /** Stay so long on a tile that isn't yours and it is a wrong step (ticks); a walk across one is shorter. */
    static final int SETTLE = 16;
    /** On the turtle even longer: she may well be looking about. */
    static final int SETTLE_EASY = 30;
    /** Somebody who may dance as well is waited for so long at the start; later they can still come in. */
    static final int CALLING = 160;
    /** Nobody has stepped right for so long: what was to be remembered is shown again (rabbit, fox). */
    static final int AGAIN = 200;
    static final int AGAIN_HARD = 400;
    /** A partner off the floor for so long is danced on without. */
    static final int AWAY = 160;
    /** So long, and somebody else on the floor takes the place. */
    static final int TAKEN = 60;
    /** A partner who hasn't moved for so long, while they are waited for, is danced on without. */
    static final int IDLE = 600;
    /** On the floor for so long and there is a place: they dance along. */
    static final int JOIN = 20;
    /** Nobody in the room for so long: the ball is over. */
    static final int EMPTY = 1200;
    /** The same wrong tile again within so long is the same mistake. */
    static final int SAME = 60;

    enum Phase {
        /** No ball. */
        REST,
        /** A frog was tapped: somebody is to stand on the place to begin. */
        CALL,
        /** What comes next is being shown; nothing counts until {@link #shown}. */
        SHOW,
        DANCE,
        /** Twelve lamps are lit: the middle is gold. */
        GOLD,
        /** It is done; {@link #rest} ends it. */
        FINALE
    }

    /** The two dancers' colours. */
    enum Colour {
        PINK, BLUE
    }

    enum What {
        /** The dance begins: they stand where they should. */
        BEGIN,
        /** One of two is where they should be, and waits. */
        THERE,
        /** A step: a phrase, a lamp. */
        STEP,
        /** Not that tile. */
        WRONG,
        /** From here on the rest of the group glows. */
        HELP,
        /** What is left is to be shown (again). */
        SHOW,
        JOINED, GONE,
        /** The middle is gold now. */
        GOLD,
        /** Everybody who danced is on it. */
        FINISHED,
        /** They all went away. */
        ENDED
    }

    /** Something that happened: to whom ({@code null}: to all) and where (a tile, or -1). */
    record Event(What what, UUID who, int tile) {
    }

    private static final class Dancer {
        final UUID id;
        int tile = -1;
        /** Ticks on that tile, and off the floor. */
        int stay;
        int off;
        /** Where they stood when this step began: that never counts as wrong, until they leave it. */
        int free = -1;
        boolean there;
        /** Ticks the other has waited for them. */
        int waited;
        int wrongTile = -1;
        int wrongAt = -SAME;

        Dancer(UUID id) {
            this.id = id;
        }
    }

    private final Random random;
    private final EnumMap<Colour, Dancer> dancers = new EnumMap<>(Colour.class);
    /** How long everybody else has been on the floor, and those who were given up on: until they move again. */
    private final Map<UUID, Integer> onFloor = new HashMap<>();
    private final Map<UUID, Integer> gaveUp = new HashMap<>();
    private final Set<UUID> danced = new LinkedHashSet<>();
    private final Easing easing = new Easing();
    private Phase phase = Phase.REST;
    private SkillLevel level = SkillLevel.EASY;
    private int step;
    /** This group's tiles, the first dancer's, and which step its first one is. */
    private List<Integer> group = List.of();
    private int groupAt;
    /** The first dancer's last tile. */
    private int last = START;
    private int before = -1;
    private int calling;
    /** Who stands on a place to begin, waiting for the other. */
    private final EnumMap<Colour, UUID> ready = new EnumMap<>(Colour.class);
    private int inRoom;
    private int quiet;
    private int empty;
    private int now;

    BallRules(Random random) {
        this.random = random;
    }

    // ---- beginning and ending --------------------------------------------------------------------------------------------------

    /** A frog was tapped. @param level how hard it is for the gentlest in the room */
    void call(SkillLevel level) {
        rest();
        this.level = level;
        phase = Phase.CALL;
    }

    /** No ball any more. */
    void rest() {
        phase = Phase.REST;
        dancers.clear();
        onFloor.clear();
        gaveUp.clear();
        danced.clear();
        easing.reset();
        step = 0;
        group = List.of();
        groupAt = 0;
        last = START;
        before = -1;
        calling = 0;
        ready.clear();
        inRoom = 0;
        quiet = 0;
        empty = 0;
    }

    /** Somebody gentler is here as well: from the next group on it is as hard as it is for them. */
    void gentler(SkillLevel theirs) {
        if (theirs.ordinal() < level.ordinal()) {
            level = theirs;
        }
    }

    // ---- questions ----------------------------------------------------------------------------------------------------------------

    Phase phase() {
        return phase;
    }

    SkillLevel level() {
        return level;
    }

    /** Steps danced: lamps lit. */
    int step() {
        return step;
    }

    /** Who dances in this colour, or {@code null}. */
    UUID dancer(Colour c) {
        Dancer d = dancers.get(c);
        return d == null ? null : d.id;
    }

    /** The colour somebody dances in, or {@code null}. */
    Colour colour(UUID id) {
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            if (e.getValue().id.equals(id)) {
                return e.getKey();
            }
        }
        return null;
    }

    boolean two() {
        return dancers.size() == 2;
    }

    /** Whoever danced at least one step (and hasn't left the castle). */
    Collection<UUID> danced() {
        return List.copyOf(danced);
    }

    /** The place to begin for a colour, or -1 when nobody is wanted there. */
    int start(Colour c) {
        return phase != Phase.CALL ? -1 : c == Colour.PINK ? START : inRoom >= 2 ? turned(START) : -1;
    }

    /** The other end of the floor: where the second dancer goes when the first goes to {@code tile}. */
    static int turned(int tile) {
        return TILES - 1 - tile;
    }

    /** The steps of this group that are still to be danced, by their number (0 to 11). */
    List<Integer> todo() {
        List<Integer> out = new ArrayList<>();
        for (int s = step; s < groupAt + group.size(); s++) {
            out.add(s);
        }
        return out;
    }

    /** The tile of a step of this group for a colour. */
    int tile(int s, Colour c) {
        int t = group.get(s - groupAt);
        return c == Colour.PINK ? t : turned(t);
    }

    /** Where a dancer of this colour should be now (dancing, and on gold), or -1. */
    int target(Colour c) {
        return !dancers.containsKey(c) ? -1 : phase == Phase.GOLD ? MIDDLE
                : (phase == Phase.DANCE || phase == Phase.SHOW) && step < groupAt + group.size() ? tile(step, c) : -1;
    }

    /** Whether the steps come one by one, with nothing to remember. */
    boolean single() {
        return group.size() == 1;
    }

    /** Whether the next tile glows until it is stepped on: on the turtle, and once somebody was helped. */
    boolean glows() {
        return phase == Phase.DANCE && (single() || easing.on());
    }

    /** Whether this one stands where they should and waits for the other. */
    boolean there(Colour c) {
        Dancer d = dancers.get(c);
        return phase == Phase.CALL ? ready.containsKey(c) : d != null && d.there;
    }

    /** Whether a step is shown to somebody: always, but on the fox for two each dancer sees only every other one. */
    boolean shownTo(int s, UUID who) {
        Colour c = colour(who);
        return level != SkillLevel.HARD || !two() || c == null || easing.on() || s % 2 == c.ordinal();
    }

    /** Whether the way from one tile to another is one step: beside it, or corner to corner. */
    static boolean beside(int a, int b) {
        return a != b && Math.abs(a / 3 - b / 3) <= 1 && Math.abs(a % 3 - b % 3) <= 1;
    }

    // ---- the pattern -----------------------------------------------------------------------------------------------------------------

    /** How many steps the next group has. */
    static int size(SkillLevel level, int step) {
        int most = switch (level) {
            case EASY -> 1;
            case NORMAL -> 3;
            case HARD -> step < 3 ? 3 : step < 7 ? 4 : 5;
        };
        return Math.min(most, STEPS - step);
    }

    private void nextGroup(List<Event> out) {
        join(out);
        groupAt = step;
        List<Integer> tiles = new ArrayList<>();
        for (int i = size(level, step); i > 0; i--) {
            int t = next(last, before);
            tiles.add(t);
            before = last;
            last = t;
        }
        group = tiles;
        easing.reset();
        show(out);
    }

    /** A tile beside {@code from}: seldom the one before it, and never the middle for two (they would meet there). */
    private int next(int from, int back) {
        List<Integer> to = new ArrayList<>();
        for (int t = 0; t < TILES; t++) {
            if (beside(from, t) && !(two() && t == MIDDLE)) {
                int often = t == back ? level == SkillLevel.HARD ? 1 : 0 : straight(from, t) ? 4 : 2;
                for (int i = 0; i < often; i++) {
                    to.add(t);
                }
            }
        }
        return to.get(random.nextInt(to.size()));
    }

    private static boolean straight(int a, int b) {
        return a / 3 == b / 3 || a % 3 == b % 3;
    }

    private void show(List<Event> out) {
        phase = Phase.SHOW;
        quiet = 0;
        out.add(new Event(What.SHOW, null, -1));
    }

    /** It has been shown: now they dance. */
    void shown() {
        if (phase == Phase.SHOW) {
            phase = Phase.DANCE;
            quiet = 0;
            dancers.values().forEach(d -> d.free = d.tile); // whoever followed the lights did nothing wrong
        }
    }

    /** Somebody asks to see it again. @return whether there is anything to show */
    boolean again() {
        if (phase == Phase.DANCE && !glows()) {
            phase = Phase.SHOW;
            quiet = 0;
            return true;
        }
        return false;
    }

    // ---- every tick ---------------------------------------------------------------------------------------------------------------------

    /**
     * A twentieth of a second goes by.
     *
     * @param room everybody in the ballroom, each with the tile they stand on, or -1
     * @return what happened, in order
     */
    List<Event> tick(Map<UUID, Integer> room) {
        List<Event> out = new ArrayList<>();
        now++;
        if (phase == Phase.REST) {
            return out;
        }
        inRoom = room.size();
        empty = room.isEmpty() ? empty + 1 : 0;
        if (empty >= EMPTY) {
            rest();
            out.add(new Event(What.ENDED, null, -1));
            return out;
        }
        for (Dancer d : dancers.values()) {
            int t = room.getOrDefault(d.id, -1);
            d.stay = t == d.tile ? d.stay + 1 : 0;
            d.off = t < 0 ? d.off + 1 : 0;
            d.tile = t;
            if (t != d.free) {
                d.free = -1;
            }
        }
        onFloor.keySet().retainAll(room.keySet());
        room.forEach((id, t) -> {
            Integer stuck = gaveUp.get(id);
            if (stuck != null && stuck != t) {
                gaveUp.remove(id);
            }
            onFloor.merge(id, 1, (a, b) -> t < 0 || gaveUp.containsKey(id) ? 0 : a + b);
        });
        switch (phase) {
            case CALL -> calling(room, out);
            case DANCE -> {
                if (replace(room, out) && !glows()) {
                    show(out); // whoever is new here has seen none of it
                } else {
                    dancing(out);
                }
            }
            case GOLD -> {
                replace(room, out);
                gold(out);
            }
            default -> {
            }
        }
        return out;
    }

    private void calling(Map<UUID, Integer> room, List<Event> out) {
        EnumMap<Colour, UUID> on = new EnumMap<>(Colour.class);
        for (Colour c : Colour.values()) {
            int at = start(c);
            room.forEach((id, t) -> {
                if (at >= 0 && t == at) {
                    on.putIfAbsent(c, id);
                }
            });
        }
        calling = on.isEmpty() ? 0 : calling + 1;
        if (on.isEmpty() || on.size() < Math.min(2, room.size()) && calling < CALLING) {
            on.forEach((c, id) -> {
                if (!id.equals(ready.get(c))) {
                    out.add(new Event(What.THERE, id, start(c)));
                }
            });
            ready.clear();
            ready.putAll(on);
            return;
        }
        ready.clear();
        on.forEach((c, id) -> dancers.put(c, dancer(id, room.get(id))));
        for (Dancer d : dancers.values()) {
            out.add(new Event(What.BEGIN, d.id, d.tile));
        }
        nextGroup(out);
    }

    private static Dancer dancer(UUID id, int tile) {
        Dancer d = new Dancer(id);
        d.tile = tile;
        d.free = tile;
        return d;
    }

    /** Somebody on the floor who isn't dancing, or {@code null}. */
    private UUID waiting(int ticks) {
        UUID best = null;
        for (Map.Entry<UUID, Integer> e : onFloor.entrySet()) {
            if (e.getValue() >= ticks && colour(e.getKey()) == null
                    && (best == null || e.getValue() > onFloor.get(best))) {
                best = e.getKey();
            }
        }
        return best;
    }

    /** Between two groups there is room for a partner. */
    private void join(List<Event> out) {
        UUID who = dancers.size() == 1 ? waiting(JOIN) : null;
        if (who != null) {
            Colour free = dancers.containsKey(Colour.PINK) ? Colour.BLUE : Colour.PINK;
            dancers.put(free, new Dancer(who));
            out.add(new Event(What.JOINED, who, -1));
        }
    }

    /** Whoever is off the floor a while gives their place to somebody who is on it. @return whether anybody did */
    private boolean replace(Map<UUID, Integer> room, List<Event> out) {
        boolean any = false;
        for (Colour c : Colour.values()) {
            Dancer d = dancers.get(c);
            UUID who = d == null || d.off < TAKEN ? null : waiting(JOIN);
            if (who != null) {
                out.add(new Event(What.GONE, d.id, -1));
                dancers.put(c, dancer(who, room.get(who)));
                out.add(new Event(What.JOINED, who, -1));
                any = true;
            }
        }
        return any;
    }

    private void dancing(List<Event> out) {
        int settle = level == SkillLevel.EASY ? SETTLE_EASY : SETTLE;
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            Dancer d = e.getValue();
            int target = tile(step, e.getKey());
            if (d.tile == target) {
                if (!d.there && dancers.size() > 1) {
                    out.add(new Event(What.THERE, d.id, target));
                }
                d.there = true;
            } else if (d.tile >= 0 && d.tile != d.free && !d.there && d.stay >= settle) {
                wrong(d, out);
                if (phase != Phase.DANCE) {
                    return;
                }
            }
        }
        if (all(c -> tile(step, c), out)) {
            dancers.values().forEach(d -> danced.add(d.id));
            int first = dancers.containsKey(Colour.PINK) ? tile(step, Colour.PINK) : tile(step, Colour.BLUE);
            step++;
            quiet = 0;
            easing.right();
            for (Dancer d : dancers.values()) {
                d.there = false;
                d.free = d.tile;
                d.waited = 0;
            }
            out.add(new Event(What.STEP, null, first));
            if (step == STEPS) {
                phase = Phase.GOLD;
                out.add(new Event(What.GOLD, null, MIDDLE));
            } else if (step == groupAt + group.size()) {
                nextGroup(out);
            }
        } else if (!glows() && ++quiet >= (level == SkillLevel.HARD ? AGAIN_HARD : AGAIN)) {
            show(out);
        }
    }

    private void wrong(Dancer d, List<Event> out) {
        d.free = d.tile;
        out.add(new Event(What.WRONG, d.id, d.tile));
        boolean same = d.wrongTile == d.tile && now - d.wrongAt < SAME;
        d.wrongTile = d.tile;
        d.wrongAt = now;
        if (!same && group.size() > 1 && easing.wrong()) {
            out.add(new Event(What.HELP, null, -1));
        }
        if (!glows()) {
            show(out);
        }
    }

    private void gold(List<Event> out) {
        for (Dancer d : dancers.values()) {
            if (d.tile == MIDDLE && !d.there) {
                d.there = true;
                if (dancers.size() > 1) {
                    out.add(new Event(What.THERE, d.id, MIDDLE));
                }
            }
        }
        if (all(c -> MIDDLE, out)) {
            phase = Phase.FINALE;
            dancers.values().forEach(d -> danced.add(d.id));
            out.add(new Event(What.FINISHED, null, MIDDLE));
        }
    }

    /** Whether every dancer is on their tile; whoever keeps one who is waiting too long is danced on without. */
    private boolean all(java.util.function.ToIntFunction<Colour> to, List<Event> out) {
        boolean somebody = false;
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            somebody |= e.getValue().tile == to.applyAsInt(e.getKey());
        }
        boolean all = !dancers.isEmpty();
        for (Colour c : List.copyOf(dancers.keySet())) {
            Dancer d = dancers.get(c);
            if (d.tile == to.applyAsInt(c)) {
                d.waited = 0;
                continue;
            }
            if (somebody) {
                d.waited++;
                if (d.off >= AWAY && d.waited >= AWAY || d.waited >= IDLE && d.stay >= IDLE) {
                    dancers.remove(c);
                    gaveUp.put(d.id, d.tile);
                    onFloor.put(d.id, 0);
                    out.add(new Event(What.GONE, d.id, -1));
                    continue;
                }
            }
            all = false;
        }
        return all;
    }

    /** They left the castle: nobody waits for them, and the other dances on from the same step. */
    void left(UUID id) {
        danced.remove(id);
        onFloor.remove(id);
        gaveUp.remove(id);
        Colour c = colour(id);
        if (c != null && (dancers.size() > 1 || phase == Phase.FINALE)) {
            dancers.remove(c);
        } else if (c != null) {
            dancers.get(c).off = TAKEN; // whoever comes onto the floor next has the place
        }
    }
}
