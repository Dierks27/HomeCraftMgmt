package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleLevels.Easing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
 *       from memory; on the fox five, and then seven.</li>
 *   <li><b>Gold.</b> After the last step the middle glows gold: whoever danced steps on it and that is the finale.</li>
 * </ol>
 *
 * <p><b>Somebody's first ball</b> on the turtle has only {@value #LITTLE} steps, so a small child soon stands on the gold.
 *
 * <p><b>Whoever runs off</b> finds it as it was: with nobody in the room for {@value #EMPTY} ticks a ball that has begun
 * goes to sleep ({@link #asleep}), and when somebody comes in again what is next is shown once more.
 *
 * <p><b>For two</b> the second dancer's steps are the first one's turned about the middle of the floor: up here is down
 * there, left is right. They never meet on a tile until the golden one, and a step is done when both stand where they
 * should at the same moment, in any order. On the fox each is shown only every other step ({@link #shownTo}) and has to
 * look what the other does.
 *
 * <p><b>Nothing is timed.</b> A tile somebody only crosses means nothing; one they stop on that isn't theirs is a wrong step,
 * which costs nothing but the fox's bells: what is left of the group is shown again. No step is ever undone.
 *
 * <p><b>Nobody stays stuck.</b> On the rabbit a wrong step is a try, and so is a pattern that had to be shown again, and one that
 * somebody hopped after while it was being shown: they take the lights for the turtle's, which wait for them. After three
 * tries without a right step the rest of the group does wait for them, glowing one tile at a time. Whoever takes no step at
 * all is shown it again after a little while, by itself; after the second time it waits for them too, and in the groups after
 * that they wait no longer than once.
 *
 * <p><b>The fox's three bells.</b> On the fox nobody is helped like that, and seeing it again is not for nothing: every
 * mistake and every time it is asked for costs one of {@value #BELLS} bells, for the whole ball. With none left there is
 * nothing more to ask for, and the next mistake makes it the rabbit's ball, for everybody to see: the rest of the group
 * glows, and it goes on in threes to the same gold. While nobody takes a step it is shown again by itself as well: once in
 * each group for nothing.
 *
 * <p><b>A small partner on the fox</b> ({@link #helpers}) has nothing to remember and does nothing wrong: when the other
 * stands on the right tile, theirs begins to glow.
 *
 * <p><b>Nobody can hold it up.</b> A dancer who walks off while the other waits, or stands about for {@value #IDLE} ticks,
 * is danced on without. Whoever comes to the right tile while a lone dancer isn't there takes the step and the place with
 * it, so a grown-up who only wanted to help never keeps it. Somebody who moves about on the floor takes the place of one
 * who is long gone, and a second one dances along from the next group on. The gold is for whoever danced a step. The ball
 * is as hard as it was chosen, for everybody; a gentler choice counts from the next group on.
 */
final class BallRules {

    static final int STEPS = 12;
    static final int LITTLE = 6;
    static final int BELLS = 3;
    static final int TILES = 9;
    static final int MIDDLE = 4;
    /** Where the first dancer begins: at the back, with the whole floor and the stage before her. */
    static final int START = 7;
    /** Stand still so long on a tile that isn't yours and it is a wrong step (ticks). */
    static final int SETTLE = 14;
    /** On the turtle even longer: she may well be looking about. */
    static final int SETTLE_EASY = 30;
    /** Or stay on it so long, still or not. */
    static final int LINGER = 80;
    /** Somebody who may dance as well is waited for so long at the start; later they can still come in. */
    static final int CALLING = 50;
    /** Whoever is off the place to begin for less than this hasn't gone away. */
    static final int WANDER = 60;
    /** Nobody has stepped right for so long: what was to be remembered is shown again (rabbit, fox). */
    static final int AGAIN = 120;
    static final int AGAIN_HARD = 400;
    /** Shown again so often because nobody took a step, and it glows (rabbit). */
    static final int SHOWN_AGAIN = 2;
    /** But not while they are on their way: they have stood still for so long, or it is twice as late. */
    static final int PAUSE = 30;
    /** A partner off the floor for so long is danced on without. */
    static final int AWAY = 160;
    /** So long, and somebody else who moves about on the floor takes the place: there is time to walk to a frog and back. */
    static final int TAKEN = 240;
    /** A partner who hasn't moved for so long, while they are waited for, is danced on without. */
    static final int IDLE = 600;
    /** Nobody who danced is in the room: somebody else who came to the gold and stays so long may have it. */
    static final int INVITED = 60;
    /** On the floor for so long and there is a place: they dance along, if they moved within {@link #ACTIVE}. */
    static final int JOIN = 20;
    static final int ACTIVE = 100;
    /** One of two who has been off the floor, or stood still, for so long has their step taken by a third on that tile. */
    static final int OFF = 20;
    static final int LAZY = 100;
    /** Nobody in the room for so long: the ball goes to sleep; one that nobody has begun to dance is over. */
    static final int EMPTY = 300;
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
        /** Somebody is where they should be, and waits for the other. */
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
        /** They all went away, and nobody had danced yet. */
        ENDED,
        /** They all went away in the middle; and somebody is there again. */
        ASLEEP, AWAKE
    }

    /** Something that happened: to whom ({@code null}: to all) and where (a tile, or -1). */
    record Event(What what, UUID who, int tile) {
    }

    /** Somebody in the ballroom, or a dancer wherever they are. */
    private static final class Person {
        final UUID id;
        boolean here = true;
        int tile = -1;
        /** Ticks on that tile, without moving, on the floor, and off it. */
        int stay;
        int still;
        int on;
        int off;
        /** Where they stood when this step began: that never counts as wrong, until they leave it. */
        int free = -1;
        /** They were waited for in vain: until they move again nobody asks them. */
        boolean tired;

        Person(UUID id) {
            this.id = id;
        }

        void now(int t, boolean moved) {
            boolean m = moved || t != tile;
            stay = t == tile ? stay + 1 : 0;
            still = m ? 0 : still + 1;
            on = t < 0 ? 0 : on + 1;
            off = t < 0 ? off + 1 : 0;
            tired &= !m;
            tile = t;
            if (t != free) {
                free = -1;
            }
        }
    }

    private static final class Dancer {
        final Person who;
        boolean there;
        /** Ticks the other has waited for them. */
        int waited;
        int wrongTile = -1;
        int wrongAt = -SAME;
        /** Steps they danced after what was being shown, one after the other. */
        int followed;

        Dancer(Person who) {
            this.who = who;
        }
    }

    private final Random random;
    private final EnumMap<Colour, Dancer> dancers = new EnumMap<>(Colour.class);
    private final Map<UUID, Person> people = new LinkedHashMap<>();
    private final Set<UUID> danced = new LinkedHashSet<>();
    private final Easing easing = new Easing();
    /** Those who only help on the fox. */
    private Set<UUID> helpers = Set.of();
    private int bells;
    private Phase phase = Phase.REST;
    private SkillLevel level = SkillLevel.EASY;
    private int step;
    /** How many steps this ball has. */
    private int steps = STEPS;
    private boolean asleep;
    /** This group's tiles, the first dancer's, and which step its first one is. */
    private List<Integer> group = List.of();
    private int groupAt;
    /** The first dancer's last tile. */
    private int last = START;
    private int before = -1;
    /** Ticks somebody stood ready to begin, and nobody did. */
    private int calling;
    private int nobody;
    /** Who stands on a place to begin, waiting for the other. */
    private final EnumMap<Colour, UUID> ready = new EnumMap<>(Colour.class);
    private int inRoom;
    private int quiet;
    /** How often it was shown again by itself since the last right step (on the fox: in this group). */
    private int byItself;
    /** Somebody took no step at all until it glowed: from now on it does so sooner. */
    private boolean lost;
    /** The step that is being shown, or -1. */
    private int shown = -1;
    /** Somebody hasn't seen all of it, and dances it alone now. */
    private boolean half;
    /** The help began, and nobody was told yet. */
    private boolean helps;
    private int empty;
    private int now;

    BallRules(Random random) {
        this.random = random;
    }

    // ---- beginning and ending --------------------------------------------------------------------------------------------------

    /**
     * A frog was tapped. Whoever stands ready already goes on standing ready.
     *
     * @param level how hard it is, for everybody
     * @param room  how many are in it
     */
    void call(SkillLevel level, int room) {
        call(level, room, false);
    }

    /** {@link #call(SkillLevel, int)}; {@code little}: half as long, for somebody's first. */
    void call(SkillLevel level, int room, boolean little) {
        if (phase != Phase.CALL) {
            rest();
        }
        this.level = level;
        bells = level == SkillLevel.HARD ? BELLS : 0;
        steps = little ? LITTLE : STEPS;
        phase = Phase.CALL;
        inRoom = room;
    }

    /** No ball any more. */
    void rest() {
        phase = Phase.REST;
        dancers.clear();
        people.clear();
        danced.clear();
        easing.reset();
        bells = 0;
        step = 0;
        steps = STEPS;
        asleep = false;
        group = List.of();
        groupAt = 0;
        last = START;
        before = -1;
        calling = 0;
        nobody = 0;
        ready.clear();
        inRoom = 0;
        quiet = 0;
        byItself = 0;
        lost = false;
        shown = -1;
        half = false;
        helps = false;
        empty = 0;
    }

    /** A gentler level was chosen: from the next group on it is that one (once all is danced, for the next ball). */
    void gentler(SkillLevel theirs) {
        if (playing() && theirs.ordinal() < level.ordinal()) {
            level = theirs;
            bells = 0;
        }
    }

    /** Whether there is still something to dance. */
    boolean playing() {
        return phase == Phase.CALL || phase == Phase.SHOW || phase == Phase.DANCE;
    }

    /** Who only helps on the fox, as it is now. */
    void helpers(Set<UUID> who) {
        helpers = Set.copyOf(who);
    }

    /** How many of the fox's bells are left. */
    int bells() {
        return bells;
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

    /** How many steps this ball has, and whether nobody is there to dance it. */
    int steps() {
        return steps;
    }

    boolean asleep() {
        return asleep;
    }

    /** Who dances in this colour, or {@code null}. */
    UUID dancer(Colour c) {
        Dancer d = dancers.get(c);
        return d == null ? null : d.who.id;
    }

    /** The colour somebody dances in, or {@code null}. */
    Colour colour(UUID id) {
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            if (e.getValue().who.id.equals(id)) {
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

    /**
     * The place to begin for a colour, or -1 when nobody is wanted there. When one has begun alone and another is in the
     * room, theirs stays open until the first step.
     */
    int start(Colour c) {
        int at = c == Colour.PINK ? START : turned(START);
        boolean open = switch (phase) {
            case CALL -> c == Colour.PINK || inRoom >= 2;
            case SHOW, DANCE -> step == 0 && inRoom >= 2 && !dancers.containsKey(c);
            default -> false;
        };
        return open ? at : -1;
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

    /** Whether they dance by heart now, and could see it again. */
    boolean asks() {
        return phase == Phase.DANCE && !glows() && (level != SkillLevel.HARD || bells > 0);
    }

    /** Whether the next tile glows for this colour: for a small partner on the fox too, as soon as the other has found theirs. */
    boolean glows(Colour c) {
        return glows() || phase == Phase.DANCE && helps(c) && dancers.entrySet().stream().anyMatch(e -> e.getKey() != c
                && e.getValue().there);
    }

    /** Whether whoever dances in this colour only helps the other. */
    private boolean helps(Colour c) {
        return level == SkillLevel.HARD && two() && helpers.contains(dancers.get(c).who.id)
                && dancers.values().stream().anyMatch(d -> !helpers.contains(d.who.id));
    }

    private boolean withHelper() {
        return two() && (helps(Colour.PINK) || helps(Colour.BLUE));
    }

    /** Whether this one stands where they should and waits for the other. */
    boolean there(Colour c) {
        Dancer d = dancers.get(c);
        return phase == Phase.CALL ? ready.containsKey(c) : d != null && d.there;
    }

    /**
     * Whether a step is shown to somebody: always, but on the fox for two each dancer sees only every other one (unless one of
     * them only helps).
     */
    boolean shownTo(int s, UUID who) {
        Colour c = colour(who);
        return level != SkillLevel.HARD || !two() || c == null || withHelper() || s % 2 == c.ordinal();
    }

    /** Whether the way from one tile to another is one step: beside it, or corner to corner. */
    static boolean beside(int a, int b) {
        return a != b && Math.abs(a / 3 - b / 3) <= 1 && Math.abs(a % 3 - b % 3) <= 1;
    }

    // ---- the pattern -----------------------------------------------------------------------------------------------------------------

    /** How many steps the next group has. */
    static int size(SkillLevel level, int step) {
        return size(level, step, STEPS);
    }

    private static int size(SkillLevel level, int step, int steps) {
        int most = switch (level) {
            case EASY -> 1;
            case NORMAL -> 3;
            case HARD -> step < 5 ? 5 : 7;
        };
        return Math.min(most, steps - step);
    }

    private void nextGroup(List<Event> out) {
        join(out);
        groupAt = step;
        List<Integer> tiles = new ArrayList<>();
        for (int i = 0; i < size(level, step, steps); i++) {
            int t = next(last, before, two() || step + i == steps - 1);
            tiles.add(t);
            before = last;
            last = t;
        }
        group = tiles;
        easing.reset();
        helps = false;
        byItself = 0;
        show(out);
    }

    /**
     * A tile beside {@code from}, seldom the one before it.
     *
     * @param round not the middle: two would meet there, and after the last step it turns to gold, for somebody to go to
     */
    private int next(int from, int back, boolean round) {
        List<Integer> to = new ArrayList<>();
        for (int t = 0; t < TILES; t++) {
            if (beside(from, t) && !(round && t == MIDDLE)) {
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
        shows();
        out.add(new Event(What.SHOW, null, -1));
    }

    private void shows() {
        phase = Phase.SHOW;
        quiet = 0;
        shown = -1;
        half = false;
        dancers.values().forEach(d -> d.followed = 0);
    }

    /** This step is being shown now. */
    void showing(int s) {
        shown = s;
    }

    /** It has been shown: now they dance. */
    void shown() {
        if (phase == Phase.SHOW) {
            phase = Phase.DANCE;
            quiet = 0;
            for (Dancer d : dancers.values()) {
                d.who.free = d.who.tile; // whoever followed the lights did nothing wrong
            }
            if (level != SkillLevel.HARD && !glows()) {
                helps = dancers.values().stream().anyMatch(d -> d.followed >= 2) && easing.wrong();
                if (!helps && byItself >= SHOWN_AGAIN) {
                    waits();
                    helps = true;
                }
            }
        }
    }

    /**
     * Somebody asks to see it again, which is a try as well.
     *
     * @return {@link What#SHOW}: it is to be shown; {@link What#HELP}: from now on it glows; {@code null}: it does already,
     *         or nothing is to be remembered
     */
    What again() {
        if (!asks()) {
            return null;
        }
        if (mistake()) {
            helped();
            return What.HELP;
        }
        shows();
        return What.SHOW;
    }

    /** Something went wrong, or was asked for: on the fox a bell. @return whether from now on the rest of the group glows */
    private boolean mistake() {
        if (level != SkillLevel.HARD) {
            return easing.wrong();
        }
        if (bells > 0) {
            bells--;
            return false;
        }
        level = SkillLevel.NORMAL; // that was the fox's
        easing.help();
        return true;
    }

    /** They have seen it often enough and do nothing: it glows and waits for them, and sooner the next time. */
    private void waits() {
        easing.help();
        lost = true;
    }

    /** Now that it glows, whoever is waited for has a while again. */
    private void helped() {
        quiet = 0;
        dancers.values().forEach(d -> d.waited = Math.min(d.waited, IDLE / 2));
    }

    // ---- every tick ---------------------------------------------------------------------------------------------------------------------

    /** {@link #tick(Map, Set)} with everybody standing still who stays on their tile. */
    List<Event> tick(Map<UUID, Integer> room) {
        return tick(room, Set.of());
    }

    /**
     * A twentieth of a second goes by.
     *
     * @param room   everybody in the ballroom, each with the tile they stand on, or -1
     * @param moving those of them who are on the move
     * @return what happened, in order
     */
    List<Event> tick(Map<UUID, Integer> room, Set<UUID> moving) {
        List<Event> out = new ArrayList<>();
        now++;
        if (phase == Phase.REST) {
            return out;
        }
        inRoom = room.size();
        empty = room.isEmpty() ? empty + 1 : 0;
        if (asleep && !room.isEmpty()) {
            wake(out);
        } else if (empty >= EMPTY && phase != Phase.FINALE) {
            if (phase == Phase.CALL) {
                rest();
                out.add(new Event(What.ENDED, null, -1));
            } else if (!asleep) {
                asleep = true;
                out.add(new Event(What.ASLEEP, null, -1));
            }
            return out;
        }
        room.keySet().forEach(id -> people.computeIfAbsent(id, Person::new));
        people.values().removeIf(p -> !room.containsKey(p.id) && colour(p.id) == null);
        for (Person p : people.values()) {
            p.here = room.containsKey(p.id);
            p.now(room.getOrDefault(p.id, -1), moving.contains(p.id));
        }
        switch (phase) {
            case CALL -> calling(out);
            case SHOW -> {
                if (!late(out)) {
                    follow();
                }
            }
            case DANCE -> {
                if (late(out)) {
                    break;
                }
                if (helps) {
                    helps = false;
                    helped();
                    out.add(new Event(What.HELP, null, -1));
                }
                if (replace(out) && !glows()) {
                    show(out); // whoever is new here has seen none of it
                } else {
                    dancing(out);
                }
            }
            case GOLD -> gold(out);
            default -> {
            }
        }
        return out;
    }

    /** Somebody is there again: everything is where it was, and what is next is shown once more. */
    private void wake(List<Event> out) {
        asleep = false;
        out.add(new Event(What.AWAKE, null, -1));
        for (Dancer d : dancers.values()) {
            d.there = false;
            d.waited = 0;
        }
        if (phase != Phase.GOLD) {
            show(out);
        }
    }

    private void calling(List<Event> out) {
        EnumMap<Colour, Person> on = new EnumMap<>(Colour.class);
        for (Colour c : Colour.values()) {
            int at = start(c);
            for (Person p : people.values()) {
                if (at >= 0 && p.tile == at) {
                    on.putIfAbsent(c, p);
                }
            }
        }
        nobody = on.isEmpty() ? nobody + 1 : 0;
        calling = nobody >= WANDER ? 0 : on.isEmpty() ? calling : calling + 1;
        if (on.isEmpty() || on.size() < Math.min(2, inRoom) && calling < CALLING) {
            on.forEach((c, p) -> {
                if (!p.id.equals(ready.get(c))) {
                    out.add(new Event(What.THERE, p.id, start(c)));
                }
            });
            ready.clear();
            on.forEach((c, p) -> ready.put(c, p.id));
            return;
        }
        ready.clear();
        on.forEach((c, p) -> {
            dancers.put(c, new Dancer(p));
            out.add(new Event(What.BEGIN, p.id, p.tile));
        });
        nextGroup(out);
    }

    /**
     * One has begun alone, and before the first step another stands on the other place: what was to be remembered begins
     * anew for two. (The turtle's next tile stays where it is, and they dance along from the step after.)
     */
    private boolean late(List<Event> out) {
        if (step > 0 || single() || dancers.size() != 1) {
            return false;
        }
        for (Colour c : Colour.values()) {
            int at = start(c);
            for (Person p : people.values()) {
                if (at >= 0 && p.tile == at && p.stay >= JOIN / 2 && colour(p.id) == null) {
                    dancers.put(c, new Dancer(p));
                    out.add(new Event(What.JOINED, p.id, at));
                    last = START;
                    before = -1;
                    nextGroup(out);
                    return true;
                }
            }
        }
        return false;
    }

    /** Who dances after the lights while they are shown? It is no mistake, but they may have taken "look" for "step". */
    private void follow() {
        if (single() || shown < 0) {
            return;
        }
        dancers.forEach((c, d) -> {
            int next = step + d.followed;
            if (next <= shown && d.who.tile == tile(next, c)) {
                d.followed++;
            }
        });
    }

    /** Somebody on the floor who isn't dancing but could, or {@code null}. @param idle also one who only stands there */
    private Person waiting(boolean idle) {
        Person best = null;
        for (Person p : people.values()) {
            if (p.on >= JOIN && colour(p.id) == null && !p.tired && (idle || p.still < ACTIVE)
                    && (best == null || p.on > best.on)) {
                best = p;
            }
        }
        return best;
    }

    /** Between two groups there is room for a partner. */
    private void join(List<Event> out) {
        Person p = dancers.size() == 1 ? waiting(false) : null;
        if (p != null) {
            dancers.put(dancers.containsKey(Colour.PINK) ? Colour.BLUE : Colour.PINK, new Dancer(p));
            out.add(new Event(What.JOINED, p.id, -1));
        }
    }

    /** Whoever is long off the floor gives their place to somebody who is on it. @return whether anybody did */
    private boolean replace(List<Event> out) {
        boolean any = false;
        for (Colour c : Colour.values()) {
            Dancer d = dancers.get(c);
            Person p = d == null || d.who.off < TAKEN ? null : waiting(!d.who.here);
            if (p != null) {
                instead(c, p, out);
                p.free = p.tile;
                any = true;
            }
        }
        return any;
    }

    private void instead(Colour c, Person p, List<Event> out) {
        out.add(new Event(What.GONE, dancers.get(c).who.id, -1));
        dancers.put(c, new Dancer(p));
        out.add(new Event(What.JOINED, p.id, -1));
    }

    /**
     * Somebody else is on the right tile and the dancer isn't: it is theirs now, and the place with it. Beside a lone dancer
     * that is whoever came there since the last step; one of two, or whoever stood there already, takes the place only of a
     * dancer who isn't dancing.
     */
    private void takeOver(List<Event> out) {
        for (Colour c : Colour.values()) {
            Dancer d = dancers.get(c);
            int target = d == null ? -1 : tile(step, c);
            if (d == null || d.who.tile == target) {
                continue;
            }
            boolean away = d.who.off >= OFF || d.who.still >= LAZY;
            for (Person p : people.values()) {
                if (p.tile == target && colour(p.id) == null && p.stay >= JOIN / 4
                        && (dancers.size() == 1 && p.tile != p.free || away && p.still <= d.who.still)) {
                    instead(c, p, out);
                    break;
                }
            }
        }
    }

    private void dancing(List<Event> out) {
        takeOver(out);
        int settle = level == SkillLevel.EASY ? SETTLE_EASY : SETTLE;
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            Dancer d = e.getValue();
            Person p = d.who;
            int target = tile(step, e.getKey());
            if (p.tile == target) {
                if (!d.there && dancers.size() > 1) {
                    out.add(new Event(What.THERE, p.id, target));
                }
                d.there = true;
            } else if (p.tile >= 0 && p.tile != p.free && !d.there && !helps(e.getKey()) && (p.still >= settle || p.stay >= LINGER)) {
                wrong(d, out);
                if (phase != Phase.DANCE) {
                    return;
                }
            }
        }
        if (all(c -> tile(step, c), out)) {
            dancers.values().forEach(d -> danced.add(d.who.id));
            int first = dancers.containsKey(Colour.PINK) ? tile(step, Colour.PINK) : tile(step, Colour.BLUE);
            step++;
            quiet = 0;
            byItself = level == SkillLevel.HARD ? byItself : 0;
            easing.right();
            people.values().forEach(p -> p.free = p.tile);
            for (Dancer d : dancers.values()) {
                d.there = false;
                d.waited = 0;
            }
            out.add(new Event(What.STEP, null, first));
            if (step == steps) {
                phase = Phase.GOLD;
                out.add(new Event(What.GOLD, null, MIDDLE));
            } else if (step == groupAt + group.size()) {
                nextGroup(out);
            }
        }
        if (phase != Phase.DANCE || glows()) {
            return;
        }
        if (half) {
            show(out);
        } else if (tooLong()) {
            byItself++;
            if (lost && level != SkillLevel.HARD) {
                waits();
            }
            if (level == SkillLevel.HARD && byItself == 1 || !glows() && !mistake()) {
                show(out);
            } else {
                helped();
                out.add(new Event(What.HELP, null, -1));
            }
        }
    }

    /** Nobody has stepped right for a while, and nobody is just going to. */
    private boolean tooLong() {
        if (withHelper() && dancers.values().stream().anyMatch(d -> d.there)) {
            return false; // it is a small one they wait for
        }
        int again = level == SkillLevel.HARD ? AGAIN_HARD : AGAIN;
        return ++quiet >= again && (quiet >= 2 * again
                || dancers.values().stream().allMatch(d -> d.who.tile < 0 || d.who.still >= PAUSE));
    }

    private void wrong(Dancer d, List<Event> out) {
        int at = d.who.tile;
        d.who.free = at;
        out.add(new Event(What.WRONG, d.who.id, at));
        boolean same = d.wrongTile == at && now - d.wrongAt < SAME;
        d.wrongTile = at;
        d.wrongAt = now;
        if (!same && group.size() > 1 && mistake()) {
            helped();
            out.add(new Event(What.HELP, null, -1));
        }
        if (!glows()) {
            show(out);
        }
    }

    /** The gold is for whoever danced a step. When none of them is there any more, it is for whoever comes to it. */
    private void gold(List<Event> out) {
        for (Dancer d : dancers.values()) {
            if (d.who.tile == MIDDLE && !d.there) {
                d.there = true;
                if (dancers.size() > 1) {
                    out.add(new Event(What.THERE, d.who.id, MIDDLE));
                }
            }
        }
        boolean here = people.values().stream().anyMatch(p -> p.here && danced.contains(p.id));
        List<Person> on = new ArrayList<>();
        for (Person p : people.values()) {
            if (p.tile == MIDDLE && (danced.contains(p.id) || colour(p.id) != null || danced.isEmpty()
                    || !here && p.free != MIDDLE && p.stay >= INVITED)) {
                on.add(p);
            }
        }
        if (all(c -> MIDDLE, out) || !on.isEmpty() && (on.size() >= dancers.size() || !here)) {
            phase = Phase.FINALE;
            on.forEach(p -> danced.add(p.id));
            out.add(new Event(What.FINISHED, null, MIDDLE));
        }
    }

    /** Whether every dancer is on their tile; whoever keeps one who is waiting too long is danced on without. */
    private boolean all(java.util.function.ToIntFunction<Colour> to, List<Event> out) {
        boolean somebody = false;
        for (Map.Entry<Colour, Dancer> e : dancers.entrySet()) {
            somebody |= e.getValue().who.tile == to.applyAsInt(e.getKey());
        }
        boolean all = !dancers.isEmpty();
        for (Colour c : List.copyOf(dancers.keySet())) {
            Dancer d = dancers.get(c);
            if (d.who.tile == to.applyAsInt(c)) {
                d.waited = 0;
                continue;
            }
            if (somebody) {
                d.waited++;
                if (d.who.off >= AWAY && d.waited >= AWAY || d.waited >= IDLE && d.who.still >= IDLE) {
                    gone(c);
                    d.who.tired = true;
                    out.add(new Event(What.GONE, d.who.id, -1));
                    continue;
                }
            }
            all = false;
        }
        return all;
    }

    /** One of two dances no more: the other may have seen only every other step of what has been shown. */
    private void gone(Colour c) {
        if (two() && level == SkillLevel.HARD && !withHelper() && !single()) {
            for (int s = step; s < (phase == Phase.SHOW ? shown + 1 : groupAt + group.size()); s++) {
                half |= s % 2 == c.ordinal();
            }
        }
        dancers.remove(c);
    }

    /** They left the castle: nobody waits for them, and the other dances on from the same step. */
    void left(UUID id) {
        danced.remove(id);
        Colour c = colour(id);
        if (c == null) {
            people.remove(id);
        } else if (dancers.size() > 1 || phase == Phase.FINALE) {
            gone(c);
            people.remove(id);
        } else {
            dancers.get(c).who.off = TAKEN; // whoever is on the floor next has the place
        }
    }
}
