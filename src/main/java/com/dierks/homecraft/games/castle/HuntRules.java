package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.PeekPlace;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The lost tiara's rules, with no server in them: where the three jewels are, who found which, and who hides them.
 *
 * <p><b>The castle hides</b> ({@link #start}): three different kinds of thing, in at least two parts of the castle, none
 * where one lay in the last hunt. The turtle has only the hall, the tea room and the ballroom, with one of each kind in
 * each; the rabbit has all thirty places; the fox too, in three different parts, and isn't told the kinds either.
 *
 * <p><b>Somebody's first hunt</b> on the turtle is a little one: one jewel only, in the hall, and the other two are on the
 * cushion already. And while anybody hunts who never finished one, the hall's vase is empty: Lady Thimble looks into it
 * herself, to show how it is done ({@link #lesson}).
 *
 * <p><b>Somebody hides</b> ({@link #hiding}): one jewel after the other in any place that is empty, while the others look
 * away. Whatever they leave, because they went away or time is up, the castle hides for them.
 *
 * <p><b>Nobody gets stuck</b> in a hunt the castle hid, and nobody is told that they were helped: when the
 * turtle is chosen meanwhile ({@link #gentler}), whatever isn't found yet is near by from then on ({@link #nearer}); and after
 * {@value #PATIENCE} places in a row without a find, the next one of the right kind has it. The pictures stay true, and no
 * place anybody has looked into fills up behind their back, unless there is no other.
 *
 * <p><b>What anybody is ever told</b> is {@link #clues}: the kind of thing a jewel is in, and never more; on the fox nothing. The place itself
 * leaves this class only as the answer to a tap on it ({@link #look}). Any find counts for everybody.
 */
final class HuntRules {

    static final int JEWELS = 3;
    /** So many different places looked into in vain, and the next of the right kind has a jewel in it. */
    static final int PATIENCE = 12;

    enum Phase {
        /** The tiara lies on its cushion. */
        IDLE,
        /** Somebody is hiding the jewels. */
        HIDING,
        /** They are hidden. */
        HUNTING,
        /** All three are found: somebody is to be crowned. */
        FOUND
    }

    enum Hid {
        /** It is in there now. */
        IN,
        /** There is one in there already. */
        TAKEN,
        /** It isn't theirs to hide. */
        NO
    }

    /** The parts of the castle the turtle's hunt is in. */
    static final Set<Area> NEAR = Collections.unmodifiableSet(EnumSet.of(Area.HALL, Area.TEA_ROOM, Area.BALLROOM));

    private final List<PeekPlace> places;
    private final Random random;
    private Phase phase = Phase.IDLE;
    private SkillLevel level = SkillLevel.EASY;
    /** Each jewel's place, or -1 while it is in nobody's keeping yet. */
    private final int[] at = {-1, -1, -1};
    private final boolean[] found = new boolean[JEWELS];
    /** Where they lay last time. */
    private final Set<Integer> last = new HashSet<>();
    private final Set<UUID> hunters = new LinkedHashSet<>();
    private UUID hider;
    /** The places looked into in this hunt, the longest ago first; and those since the last find. */
    private final Set<Integer> looked = new LinkedHashSet<>();
    private final Set<Integer> vain = new HashSet<>();
    private int patience = PATIENCE;
    private boolean lesson;
    private boolean little;

    HuntRules(List<PeekPlace> places, Random random) {
        this.places = List.copyOf(places);
        this.random = random;
    }

    Phase phase() {
        return phase;
    }

    SkillLevel level() {
        return level;
    }

    /** Who hides them, or hid them for this hunt; {@code null}: the castle did. */
    UUID hider() {
        return hider;
    }

    // ---- hiding --------------------------------------------------------------------------------------------------------------

    /** {@link #start(UUID, SkillLevel, boolean, boolean)}, all three. */
    boolean start(UUID by, SkillLevel level, boolean lesson) {
        return start(by, level, lesson, false);
    }

    /**
     * The castle hides the jewels.
     *
     * @param lesson somebody hunts who never finished one: the hall's vase has none in it ({@link #lesson}), for it is about
     *               to be shown what vases do
     * @param little only the first one is hidden, in the hall; the others are there
     */
    boolean start(UUID by, SkillLevel level, boolean lesson, boolean little) {
        if (phase != Phase.IDLE) {
            return false;
        }
        begin(level);
        hunters.add(by);
        this.lesson = lesson;
        this.little = little;
        if (little) {
            at[0] = nearby(places, last, random);
            found[1] = true;
            found[2] = true;
        } else {
            System.arraycopy(choose(places, level, last, lesson, random), 0, at, 0, JEWELS);
        }
        phase = Phase.HUNTING;
        return true;
    }

    /** {@code by} would like to hide them, for others who play at {@code level}. */
    boolean hiding(UUID by, SkillLevel level) {
        if (phase != Phase.IDLE) {
            return false;
        }
        begin(level);
        hider = by;
        phase = Phase.HIDING;
        return true;
    }

    private void begin(SkillLevel level) {
        Arrays.fill(at, -1);
        Arrays.fill(found, false);
        hunters.clear();
        looked.clear();
        vain.clear();
        hider = null;
        lesson = false;
        little = false;
        this.level = level;
    }

    /** Whether the hall's vase is empty in this hunt, whatever else is where. */
    boolean lesson() {
        return lesson;
    }

    /** How many were hidden: one in a little hunt. */
    int hidden() {
        return little ? 1 : JEWELS;
    }

    /** Whether anybody has looked into anything yet. */
    boolean looked() {
        return !looked.isEmpty();
    }

    /** The jewel the hider holds, or -1 when they are all hidden. */
    int holding() {
        for (int j = 0; j < JEWELS && phase == Phase.HIDING; j++) {
            if (at[j] < 0) {
                return j;
            }
        }
        return -1;
    }

    /** The hider puts the one they hold into {@code place}. After the third the hunt is on. */
    Hid hide(UUID by, int place) {
        int j = holding();
        if (j < 0 || !by.equals(hider) || place < 0 || place >= places.size()) {
            return Hid.NO;
        }
        if (jewel(place) >= 0) {
            return Hid.TAKEN;
        }
        at[j] = place;
        if (holding() < 0) {
            phase = Phase.HUNTING;
        }
        return Hid.IN;
    }

    /** The castle hides whatever the hider didn't, no further away than {@code level} goes. */
    void hideRest(SkillLevel level) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            if (!last.contains(i) && (level != SkillLevel.EASY || NEAR.contains(places.get(i).area()))) {
                all.add(i);
            }
        }
        Collections.shuffle(all, random);
        for (int i : all) {
            if (holding() >= 0 && jewel(i) < 0) {
                at[holding()] = i;
            }
        }
        if (phase == Phase.HIDING) {
            phase = Phase.HUNTING;
        }
    }

    /** One of the hall's own things, but not its vase. */
    private static int nearby(List<PeekPlace> places, Set<Integer> not, Random random) {
        List<Integer> in = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            if (places.get(i).area() == Area.HALL && i != lesson(places) && !not.contains(i)) {
                in.add(i);
            }
        }
        return in.get(random.nextInt(in.size()));
    }

    /** The hall's vase, a few steps from the pedestal: Lady Thimble looks into it when somebody hunts for the first time. */
    static int lesson(List<PeekPlace> places) {
        for (int i = 0; i < places.size(); i++) {
            if (places.get(i).kind() == Peek.VASE && places.get(i).area() == Area.HALL) {
                return i;
            }
        }
        return -1;
    }

    /** Three places: all of different kinds, in two parts of the castle or more (the fox's in three), none of {@code not}. */
    static int[] choose(List<PeekPlace> places, SkillLevel level, Set<Integer> not, boolean lesson, Random random) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            if (!not.contains(i) && (level != SkillLevel.EASY || NEAR.contains(places.get(i).area()))
                    && !(lesson && i == lesson(places))) {
                free.add(i);
            }
        }
        boolean vase = lesson && level != SkillLevel.HARD && free.stream().anyMatch(i -> places.get(i).kind() == Peek.VASE); // what is shown is in a cloud too (the fox's tell nothing)
        while (true) {
            Collections.shuffle(free, random);
            int[] three = {free.get(0), free.get(1), free.get(2)};
            Set<Peek> kinds = EnumSet.noneOf(Peek.class);
            Set<Area> areas = EnumSet.noneOf(Area.class);
            for (int p : three) {
                kinds.add(places.get(p).kind());
                areas.add(places.get(p).area());
            }
            if (kinds.size() == JEWELS && areas.size() >= (level == SkillLevel.HARD ? 3 : 2)
                    && (!vase || kinds.contains(Peek.VASE))) {
                return three;
            }
        }
    }

    // ---- hunting ---------------------------------------------------------------------------------------------------------------

    /** The jewel that is in {@code place} now, or -1. Only hiding another one there, {@link #look} and {@link #mine} ask. */
    private int jewel(int place) {
        for (int j = 0; j < JEWELS; j++) {
            if (at[j] == place && !found[j]) {
                return j;
            }
        }
        return -1;
    }

    /**
     * {@code by} tapped {@code place}: the jewel that was in it, theirs from this moment on so nobody finds it twice, or -1.
     * Whoever looks into anything while the hunt is on is one of the hunters.
     */
    int look(UUID by, int place) {
        if (phase != Phase.HUNTING) {
            return -1;
        }
        hunters.add(by);
        int j = jewel(place);
        if (j < 0 && hider == null && vain.size() >= patience && !looked.contains(place) && !(lesson && place == lesson(places))) {
            j = missing(place);
        }
        looked.remove(place);
        looked.add(place);
        vain.add(place);
        if (j >= 0) {
            at[j] = place;
            found[j] = true;
            vain.clear();
            if (left() == 0) {
                phase = Phase.FOUND;
            }
        }
        return j;
    }

    /** A jewel still missing that is in {@code place}'s kind of thing, or -1. */
    private int missing(int place) {
        for (int j = 0; j < JEWELS && place >= 0 && place < places.size(); j++) {
            if (!found[j] && places.get(at[j]).kind() == places.get(place).kind()) {
                return j;
            }
        }
        return -1;
    }

    /** Whether there is still something to find. */
    boolean playing() {
        return phase == Phase.HIDING || phase == Phase.HUNTING;
    }

    /** A gentler level was chosen: it is that one from now on, and the turtle's jewels are {@link #nearer}. */
    void gentler(SkillLevel now) {
        if (playing() && now.ordinal() < level.ordinal()) {
            if (now == SkillLevel.EASY) {
                nearer();
            }
            level = now;
        }
    }

    /**
     * The turtle's from now on: each jewel the castle hid further away is in the same kind of thing in the hall, the tea
     * room or the ballroom instead, in one nobody has looked into yet, if there is one; else where that was longest ago.
     */
    void nearer() {
        if (phase != Phase.HUNTING || hider != null) {
            return;
        }
        level = SkillLevel.EASY;
        List<Integer> order = new ArrayList<>(looked);
        for (int j = 0; j < JEWELS; j++) {
            if (found[j] || NEAR.contains(places.get(at[j]).area())) {
                continue;
            }
            PeekPlace was = places.get(at[j]);
            List<Integer> near = new ArrayList<>();
            for (int i = 0; i < places.size(); i++) {
                if (places.get(i).kind() == was.kind() && NEAR.contains(places.get(i).area()) && jewel(i) < 0
                        && !(lesson && i == lesson(places))) {
                    near.add(i);
                }
            }
            Collections.shuffle(near, random);
            near.sort(java.util.Comparator.comparingInt(order::indexOf)); // -1, never looked into, comes first
            at[j] = near.get(0);
        }
    }

    /** The jewel {@code by} hid in {@code place} themselves and nobody has found yet, or -1. */
    int mine(UUID by, int place) {
        return phase == Phase.HUNTING && by.equals(hider) ? jewel(place) : -1;
    }

    boolean found(int jewel) {
        return found[jewel];
    }

    /** How many are still hidden. */
    int left() {
        int n = 0;
        for (boolean f : found) {
            n += f ? 0 : 1;
        }
        return n;
    }

    /** The kind of thing each jewel is in, or {@code null}: found already, or not to be told (the fox's). */
    Peek[] clues() {
        Peek[] out = new Peek[JEWELS];
        for (int j = 0; j < JEWELS && phase == Phase.HUNTING && level != SkillLevel.HARD; j++) {
            if (!found[j] && at[j] >= 0) {
                out[j] = places.get(at[j]).kind();
            }
        }
        return out;
    }

    /** Everybody this hunt counts for: whoever looked into anything, and whoever hid the jewels. */
    Collection<UUID> players() {
        Set<UUID> out = new LinkedHashSet<>(hunters);
        if (hider != null) {
            out.add(hider);
        }
        return out;
    }

    /** {@code by} is one of them too. @return whether they weren't */
    boolean join(UUID by) {
        return !by.equals(hider) && hunters.add(by);
    }

    /** Somebody is crowned: this one is over, and the tiara lies on its cushion again. */
    void finish() {
        if (phase == Phase.FOUND) {
            last.clear();
            for (int p : at) {
                last.add(p);
            }
            forget();
        }
    }

    /** Somebody went home. The hunt goes on without them; what a hider had not hidden yet the castle hides. */
    void left(UUID player) {
        hunters.remove(player);
        if (player.equals(hider)) {
            hideRest(level);
            hider = null;
        }
    }

    /** Nobody hunts any more. Where they lay last time is remembered. */
    void forget() {
        begin(SkillLevel.EASY);
        phase = Phase.IDLE;
    }

    /** For the tests: another {@link #PATIENCE}. */
    void patience(int patience) {
        this.patience = patience;
    }

    /** For the tests: these three places, whatever was chosen. */
    void put(int... three) {
        System.arraycopy(three, 0, at, 0, JEWELS);
    }

    /** For the tests: where they are. */
    int[] places() {
        return at.clone();
    }
}
