package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleLevels.Easing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The castle's dinner, and nothing of the server: who sits where, who wants what, what a tap does, when it is over.
 * {@link TeaParty} shows it.
 *
 * <ol>
 *   <li><b>Laying.</b> Five taps on the table lay it. With the fifth the level is settled and the guests are drawn; the same
 *       ones stay for the whole meal.</li>
 *   <li><b>Courses</b> ({@link #COURSES}: how many, of what, and for how many guests). Each begins under a silver lid
 *       ({@link #lift}); then the guests tell what they would like, and are served.
 *       <ul>
 *         <li><b>The turtle's</b> wishes stay to be seen.</li>
 *         <li><b>The rabbit's</b> close after {@value #RABBIT_MS} ms, or as soon as whoever looks goes to the sideboard; a
 *             tap on the guest shows it again to whoever tapped, as often as they like. While nobody taps anything they all
 *             open again by themselves. The second time that happens, and after three different wrong dishes in a row, they
 *             stay open for the rest of the course.</li>
 *         <li><b>The fox's</b> are told once, one guest after another, and shut again, and then it is all by heart. In the
 *             last courses two guests change seats before anybody may serve: a wish belongs to the guest, not to the
 *             seat. When nobody at the table taps anything for long they tell them once more by themselves, once a course,
 *             for no bell.</li>
 *       </ul></li>
 *   <li><b>Cake.</b> Three bites each for whoever has been playing.</li>
 *   <li><b>Cheers.</b> Each of them taps their cup, in any order.</li>
 * </ol>
 *
 * <p><b>The fox's three bells.</b> A ring ({@link #ring}) has every wish still open told once more, and costs one. So does a
 * wrong dish, and that guest alone shows its wish again. A course with neither gives one back. With no bell left the first
 * {@value #SAFE} courses simply open every wish; after those the next wrong dish ends the meal, which goes straight on to
 * the cake. So everybody has their cake, and how far one came is the only thing there is to win. Once {@value #FOX_DONE}
 * courses are done, which is what counts as having finished the fox's, the cake may be had instead of the next one.
 *
 * <p><b>A helper</b> ({@link CastleLevels#helper}) can serve, but can cost nobody anything.
 *
 * <p>A player may sit down as a guest too (not on the fox), at a stool no animal has or will have, and wish for one dish of
 * the course; when the animals are all served and nobody brings it, they may fetch it themselves. Nobody who has left is
 * waited for, nor somebody who does nothing while the others are done, and somebody who only watches never is. Every party
 * can be finished by whoever is there, and it is everybody's who served something, was a guest or had their cake.
 */
final class TeaRules {

    /** What kind of dish it is, and so in which course it comes. */
    enum Kind {
        STARTER, MAIN, DRINK, SWEET
    }

    /** One course: of which kind ({@code null}: a feast, two dishes of each), one number of wishes for each guest who has any. */
    record Course(Kind kind, int[] wishes, int swaps) {

        int guests() {
            return wishes.length;
        }
    }

    // ---- everything there is to tune ------------------------------------------------------------------------------------

    /** The courses of the turtle, the rabbit and the fox. */
    private static final List<List<Course>> COURSES = List.of(
            List.of(course(Kind.MAIN, 0, 1, 1), course(Kind.SWEET, 0, 1, 1)),
            List.of(course(Kind.STARTER, 0, 1, 1), course(Kind.MAIN, 0, 1, 1, 1), course(Kind.SWEET, 0, 2, 1, 1)),
            List.of(course(Kind.STARTER, 0, 1, 1, 1), course(Kind.MAIN, 0, 1, 1, 1, 1), course(Kind.DRINK, 0, 2, 2, 1, 1),
                    course(Kind.SWEET, 0, 2, 2, 2, 2), course(null, 1, 3, 2, 2, 2), course(null, 1, 3, 3, 2, 2),
                    course(null, 2, 3, 3, 3, 3)));
    /** Somebody's first dinner on the turtle: one small course, and then there is cake. */
    static final List<Course> LITTLE = List.of(course(Kind.SWEET, 0, 1, 1));
    /** So many dishes stand on the sideboard: on the turtle, on the other two, and at a feast. */
    private static final int[] DISHES = {4, 6, 8};
    /** The fox's telling: each guest's cloud is open so long, and so much longer for each dish; and between two of them. */
    static final long TELL_MS = 800;
    static final long DISH_MS = 1000;
    static final long PAUSE_MS = 300;
    /** From the lid (or a ring) to the first guest's turn: time to look up. */
    static final long LOOK_MS = 1000;
    /** Looked after only so long later or more, the telling and the changing of seats wait instead: the server stood still. */
    static final long LATE_MS = 250;
    /** Two guests changing seats take so long. */
    static final long SWAP_MS = 1900;
    static final int BELLS = 3;
    /** The fox's first courses, which can't be lost and in which no two want the same; after them the cake comes by itself
     * when nobody goes on. */
    static final int SAFE = 2;
    /** The fox's course that makes it count as finished; after it the cake may be had. */
    static final int FOX_DONE = 4;
    /** The cake that may be had is asked for twice: a second tap no sooner and no later than this after the first. */
    static final long SURE_MS = 500;
    static final long ASKED_MS = 4000;
    /** A cloud closes by itself after so long (the rabbit). */
    static final long RABBIT_MS = 5000;

    /** Nobody has tapped anything since the clouds closed, for so long: they open again (the rabbit); and so often until they stay. */
    static final long OPEN_AGAIN_MS = 7000;
    static final int OPENED_AGAIN = 2;
    /** Nobody at the table has tapped anything for so long: the bells say that they can be rung, and then it is told again (the fox). */
    static final long HINT_MS = 8000;
    static final long TELL_AGAIN_MS = 20_000;

    static final int LAYING = 5;
    static final int SEATS = 6;
    static final int BITES = 3;
    /** Between two courses everybody is happy for so long. */
    static final long CLEAR_MS = 3000;
    /** The lid lifts by itself after so long (not on the fox). */
    static final long LID_MS = 8000;
    /** On the fox the cake comes by itself after the first {@value #SAFE} courses, when nobody taps anything for so long. */
    static final long CAKE_MS = 90_000;
    /** A guest left alone with their wish gets up after so long, so the party can go on. */
    static final long ALONE_MS = 20_000;
    /** With only players' wishes left and nobody tapping anything for so long, they get up as well. */
    static final long QUIET_MS = 45_000;
    /** Whoever does nothing for so long is not waited for with cake or cups once somebody else is done. */
    static final long IDLE_MS = 20_000;
    /** The same wrong dish for the same guest again within so long is the same mistake (a small hand taps three times). */
    static final long SAME_MS = 3000;
    /** The cups are there so long before they can clink, so nobody taps past them. */
    static final long CUPS_MS = 1500;
    /** The stools the animals take, in the order they are taken, leaving out where a player has sat down. */
    private static final int[] ANIMAL_SEATS = {2, 3, 0, 1, 4, 5};
    private static final int[] PLAYER_SEATS = {4, 5, 1, 0, 3, 2};
    /** Until the guests are drawn so many players have a place at most, so there is always room for four animals. */
    private static final int EARLY = 2;

    private static Course course(Kind kind, int swaps, int... wishes) {
        return new Course(kind, wishes, swaps);
    }

    /** What is served at this dinner. */
    List<Course> courses() {
        return little && level == SkillLevel.EASY ? LITTLE : courses(level);
    }

    /** What is served at this level, course by course. */
    static List<Course> courses(SkillLevel level) {
        return COURSES.get(level.ordinal());
    }

    // ---- dishes and guests ------------------------------------------------------------------------------------------------

    /** Everything the kitchen can do. */
    enum Food {
        TOMATO_SOUP("Tomato soup", Kind.STARTER), CHEESE("Cheese", Kind.STARTER), EGG("Boiled egg", Kind.STARTER),
        MELON("Melon", Kind.STARTER), CARROTS("Carrot sticks", Kind.STARTER), SALAD("Green salad", Kind.STARTER),
        PIZZA("Pizza", Kind.MAIN), BURGER("Burger", Kind.MAIN), SPAGHETTI("Spaghetti", Kind.MAIN), FISH("Fish", Kind.MAIN),
        DRUMSTICK("Drumstick", Kind.MAIN), PANCAKES("Pancakes", Kind.MAIN),
        HOT_CHOCOLATE("Hot chocolate", Kind.DRINK), LEMONADE("Berry lemonade", Kind.DRINK), MILK("Milk", Kind.DRINK),
        ORANGE_JUICE("Orange juice", Kind.DRINK), BLUEBERRY_SHAKE("Blueberry shake", Kind.DRINK),
        MINT_TEA("Mint tea", Kind.DRINK),
        DONUT("Donut", Kind.SWEET), CUPCAKE("Glow cupcake", Kind.SWEET), SHORTCAKE("Strawberry shortcake", Kind.SWEET),
        ICE_CREAM("Ice cream", Kind.SWEET), TOAST("Toast with jam", Kind.SWEET), WAFFLES("Waffles", Kind.SWEET);

        private final String label;
        private final Kind kind;

        Food(String label, Kind kind) {
            this.label = label;
            this.kind = kind;
        }

        /** Its name, for whoever reads. */
        String label() {
            return label;
        }

        Kind kind() {
            return kind;
        }

        /** Whether it is drunk, or spooned up: it sounds so. */
        boolean drink() {
            return kind == Kind.DRINK || this == TOMATO_SOUP;
        }

        /** Its model. */
        String art() {
            return "castle_food_" + name().toLowerCase(java.util.Locale.ROOT);
        }

        /** All of a kind, in order. */
        static List<Food> of(Kind kind) {
            List<Food> out = new ArrayList<>();
            for (Food f : values()) {
                if (f.kind == kind) {
                    out.add(f);
                }
            }
            return out;
        }
    }

    /** Who may come to dinner. */
    enum Guest {
        PIG, CAT, LAMB, PANDA, FROG, PARROT, CHICK, AXOLOTL
    }

    /** Where a party is. */
    enum Phase {
        /** Nothing laid: a teapot on a bare table. */
        BARE,
        LAYING,
        /** A course waits under its lid. */
        LID,
        /** The fox's guests say what they would like, one after another; then two may change seats. */
        TELLING, SWAP,
        SERVING,
        /** A course is done, or the last bell was spent: a moment's joy. */
        CLEARING,
        CAKE, CHEERS,
        /** Done: the animals say goodbye, then the table is cleared. */
        OVER
    }

    /** What a tap did. */
    enum Answer {
        /** That was it: it is eaten, and the hand is empty. */
        RIGHT,
        /** Not that one: a shake of the head; the dish stays in the hand. */
        WRONG,
        /** Not that one, and there was no bell left: now there is cake. */
        ENDED,
        /** The wish is shown (again). */
        SHOWN,
        /** The fox's guests say nothing more by themselves; or there is no bell left to ring. */
        HUSH,
        /** They have what they wanted already, nobody sits there who wants anything, or it isn't the time. */
        NOTHING
    }

    private static final class Seat {
        Guest animal;
        /** They are drawn, and come when the course needs them. */
        boolean comes;
        UUID player;
        final List<Food> wants = new ArrayList<>();
        final List<Food> got = new ArrayList<>();
        /** Until when the wish is to be seen: by everybody, and by those who have a time of their own. */
        long openUntil;
        final Map<UUID, Long> theirs = new HashMap<>();

        boolean waiting() {
            return got.size() < wants.size();
        }

        void serveNew() {
            wants.clear();
            got.clear();
            theirs.clear();
            openUntil = 0;
        }
    }

    /** One guest's turn to tell. */
    private record Turn(int seat, long from, long to) {
        Turn later(long ms) {
            return new Turn(seat, from + ms, to + ms);
        }
    }

    /** Somebody's last wrong try. */
    private record Wrong(int seat, Food food, long at) {
    }

    private final Random random;
    private final Seat[] seats = new Seat[SEATS];
    private final Easing easing = new Easing();
    private Phase phase = Phase.BARE;
    private SkillLevel level = SkillLevel.EASY;
    /** A gentler level that waits for the telling to be over. */
    private SkillLevel soon;
    private int laid;
    /** Whether it is somebody's first, and so a little one. */
    private boolean little;
    /** The course that is on, and how many were finished. */
    private int course;
    private int finished;
    private final Food[] board = new Food[8];
    private final List<Turn> turns = new ArrayList<>();
    private int swaps;
    private final Set<Set<Integer>> swapped = new HashSet<>();
    private int bells;
    /** Whether nobody rang, did anything wrong or was told again in this course; whether every wish is open for the rest of it. */
    private boolean clean = true;
    private boolean open;
    /** How often the wishes were shown again in this course because nobody did anything. */
    private int byItself;
    private boolean ended;
    /** Whether so much of the fox's is done that it counts. */
    private boolean fox;
    /** Everybody who has tapped something of this party, in order, and the stool that is theirs (-1: none was free). */
    private final Map<UUID, Integer> places = new LinkedHashMap<>();
    private final Set<UUID> earned = new LinkedHashSet<>();
    private final Map<UUID, Integer> bites = new LinkedHashMap<>();
    private final Set<UUID> clinked = new LinkedHashSet<>();
    private final Set<UUID> gone = new LinkedHashSet<>();
    /** When each last tapped anything of the party, and whoever isn't waited for until they do again. */
    private final Map<UUID, Long> tapped = new HashMap<>();
    private final Set<UUID> resting = new HashSet<>();
    private final Map<UUID, Wrong> wrong = new HashMap<>();
    private long lastTap;
    /** When this step began, and when {@link #tick} last looked. */
    private long since;
    private long looked;
    /** Who tapped the cake that may be had instead of another course, and when. */
    private UUID asked;
    private long askedAt;
    private Set<Guest> last = Set.of();
    /** Since when there has been only one at the party. */
    private long alone;

    TeaRules(Random random) {
        this.random = random;
        clearSeats();
    }

    private void clearSeats() {
        for (int i = 0; i < SEATS; i++) {
            seats[i] = new Seat();
        }
    }

    // ---- laying the table ------------------------------------------------------------------------------------------------

    /**
     * A tap on the table while it is laid; the first begins a party.
     *
     * @param level how hard it is to be, as chosen now: with the last tap it is settled
     * @return how much is laid now (1 to {@value #LAYING}), or 0 when there is nothing to lay
     */
    int lay(UUID who, SkillLevel level, long now) {
        return lay(who, level, false, now);
    }

    /** {@link #lay(UUID, SkillLevel, long)}; {@code little}: on the turtle one small course will do. */
    int lay(UUID who, SkillLevel level, boolean little, long now) {
        if (phase == Phase.BARE) {
            phase = Phase.LAYING;
        }
        if (phase != Phase.LAYING) {
            return 0;
        }
        this.level = level;
        join(who, now);
        if (++laid >= LAYING) {
            bells = level == SkillLevel.HARD ? BELLS : 0;
            this.little = little && level == SkillLevel.EASY;
            invite();
            begin(0, now);
        }
        return laid;
    }

    /** Who comes, and where they will sit: never the same animals twice running, and none where a player is. */
    private void invite() {
        int n = most(level);
        List<Guest> all = new ArrayList<>(Arrays.asList(Guest.values()));
        Set<Guest> come;
        do {
            Collections.shuffle(all, random);
            come = EnumSet.copyOf(all.subList(0, n));
        } while (come.equals(last));
        last = come;
        List<Integer> theirs = animalSeats();
        for (int i = 0; i < n; i++) {
            Seat s = seats[theirs.get(i)];
            s.animal = all.get(i);
            s.comes = true;
        }
    }

    /** The stools for the animals, the first first: none where a player has their place. */
    private List<Integer> animalSeats() {
        List<Integer> out = new ArrayList<>();
        for (int s : ANIMAL_SEATS) {
            if (!places.containsValue(s) || seats[s].animal != null) {
                out.add(s);
            }
        }
        return out;
    }

    private static int most(SkillLevel level) {
        return courses(level).stream().mapToInt(Course::guests).max().orElse(0);
    }

    /** Whether this place is laid for an animal: {@code next} is what the level would be, as long as that isn't settled. */
    boolean forGuest(int seat, SkillLevel next) {
        if (phase != Phase.LAYING) {
            return seats[seat].animal != null;
        }
        return animalSeats().subList(0, most(next)).contains(seat);
    }

    // ---- a course -----------------------------------------------------------------------------------------------------------

    /** Course {@code n} waits under its lid; when there is none, it is time for the cake. */
    private void begin(int n, long now) {
        since = now;
        course = n;
        for (Seat s : seats) {
            s.serveNew();
            s.player = null; // a wish is for one course
        }
        Arrays.fill(board, null);
        turns.clear();
        swapped.clear();
        wrong.clear();
        easing.reset();
        clean = true;
        open = false;
        byItself = 0;
        asked = null;
        if (n >= courses().size()) {
            phase = Phase.CAKE;
            for (UUID id : List.copyOf(tapped.keySet())) { // nobody who tapped anything goes without
                if (place(id) < 0 && !gone.contains(id)) {
                    places.put(id, giveUp());
                }
            }
            settle(now);
            return;
        }
        phase = Phase.LID;
        Course c = courses().get(n);
        swaps = c.swaps();
        List<Seat> here = new ArrayList<>();
        long there = Arrays.stream(seats).filter(s -> s.animal != null && !s.comes).count();
        for (int i : ANIMAL_SEATS) { // whoever has come stays, and as many more as it takes
            Seat s = seats[i];
            if (s.animal != null && s.comes && there < c.guests()) {
                s.comes = false;
                there++;
            }
            if (s.animal != null && !s.comes) {
                here.add(s);
            }
        }
        List<Food> dishes = cook(c);
        Collections.shuffle(here, random); // who gets how much, and there may be more of them than wishes
        List<Food> left = new ArrayList<>(dishes);
        Collections.shuffle(left, random);
        boolean apart = level != SkillLevel.HARD || n < SAFE;
        for (int i = 0; i < Math.min(here.size(), c.guests()); i++) {
            List<Food> from = left;
            if (!apart) {
                from = new ArrayList<>(dishes);
                Collections.shuffle(from, random);
            }
            for (int k = 0; k < c.wishes()[i]; k++) {
                here.get(i).wants.add(from.remove(0));
            }
        }
        lay(dishes, here);
    }

    /** The dishes this course is chosen from: all six of a kind, or two of each. */
    private List<Food> cook(Course c) {
        List<Food> out = new ArrayList<>();
        for (Kind k : c.kind() == null ? Kind.values() : new Kind[]{c.kind()}) {
            List<Food> all = Food.of(k);
            Collections.shuffle(all, random);
            out.addAll(c.kind() == null ? all.subList(0, 2) : all);
        }
        return out;
    }

    /** Everything somebody wants stands on the sideboard, and others beside it, in the middle of its eight places. */
    private void lay(List<Food> dishes, List<Seat> here) {
        int n = dishes.size() == 8 ? DISHES[2] : level == SkillLevel.EASY ? DISHES[0] : DISHES[1];
        Set<Food> on = new LinkedHashSet<>();
        here.forEach(s -> on.addAll(s.wants));
        for (Food f : dishes) {
            if (on.size() < n) {
                on.add(f);
            }
        }
        List<Food> row = new ArrayList<>(on);
        Collections.shuffle(row, random);
        for (int i = 0; i < row.size(); i++) {
            board[(board.length - row.size()) / 2 + i] = row.get(i);
        }
    }

    /** The sideboard's eight places, {@code null} where nothing stands. */
    List<Food> board() {
        return Collections.unmodifiableList(Arrays.asList(board));
    }

    /** The lid comes off. @return whether there was one */
    boolean lift(long now) {
        if (phase != Phase.LID) {
            return false;
        }
        lastTap = now;
        if (level == SkillLevel.HARD) {
            tell(now);
        } else {
            serve(now);
        }
        return true;
    }

    /** Every guest who still waits tells what for, once, in an order nobody knows. */
    private void tell(long now) {
        phase = Phase.TELLING;
        since = now;
        looked = now;
        turns.clear();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < SEATS; i++) {
            if (seats[i].waiting()) {
                order.add(i);
                seats[i].openUntil = 0;
                seats[i].theirs.clear();
            }
        }
        Collections.shuffle(order, random);
        long at = now + LOOK_MS;
        for (int seat : order) {
            long to = at + telling(seats[seat]);
            turns.add(new Turn(seat, at, to));
            at = to + PAUSE_MS;
        }
    }

    private static long telling(Seat s) {
        return TELL_MS + DISH_MS * (s.wants.size() - s.got.size());
    }

    private void serve(long now) {
        phase = Phase.SERVING;
        since = now;
        if (soon != null) {
            level = soon;
            soon = null;
            bells = 0;
        }
        if (level != SkillLevel.HARD) {
            for (int i = 0; i < SEATS; i++) {
                showAll(i, now);
            }
        }
        settle(now);
    }

    /** {@link #tick(long, boolean, boolean)} with whoever is there at the table. */
    int[] tick(long now, boolean somebody) {
        return tick(now, somebody, somebody);
    }

    /**
     * Whatever goes on by itself: the telling, the guests who change seats, the next lid, the cake.
     *
     * @param somebody whether anybody is in the room, and every guest on its stool
     * @param table    whether somebody who plays is where they see all the guests
     * @return the two stools whose guests have just changed places, else {@code null}
     */
    int[] tick(long now, boolean somebody, boolean table) {
        long late = now - looked;
        looked = now;
        if (late > LATE_MS && phase == Phase.TELLING) { // nobody saw anything meanwhile: whoever tells it once is still at it
            turns.replaceAll(t -> t.to() > now - late ? t.later(late - LATE_MS) : t);
        }
        switch (phase) {
            case LID -> {
                if (level != SkillLevel.HARD && somebody && now - since >= LID_MS) {
                    lift(now);
                }
            }
            case TELLING -> {
                if (now >= (turns.isEmpty() ? now : turns.get(turns.size() - 1).to() + PAUSE_MS)) {
                    return swap(now);
                }
            }
            case SWAP -> {
                if (now - since >= SWAP_MS && somebody) {
                    return swap(now);
                }
            }
            case SERVING -> {
                if (somebody) {
                    remind(now, table);
                }
            }
            case CLEARING -> {
                if (now - since >= CLEAR_MS) {
                    begin(ended ? courses().size() : course + 1, now);
                }
            }
            default -> {
            }
        }
        if ((phase == Phase.LID || phase == Phase.SERVING) && level == SkillLevel.HARD && finished >= SAFE && somebody
                && now - lastTap >= CAKE_MS) {
            cake(now);
        }
        return null;
    }

    /** Nobody does anything: perhaps they don't know any more what was wished for. */
    private void remind(long now, boolean table) {
        if (level == SkillLevel.EASY || helped() || !animalsWait()) {
            return;
        }
        if (level == SkillLevel.HARD) {
            if (table && byItself == 0 && idle(now) >= TELL_AGAIN_MS) {
                once(now);
            }
        } else if (idle(now) >= OPEN_AGAIN_MS) {
            byItself++;
            for (int i = 0; i < SEATS; i++) {
                showAll(i, now);
            }
            if (byItself >= OPENED_AGAIN) {
                easing.help();
            }
        }
    }

    /**
     * Whoever had run off is back, and the guests sit again: what there was to be seen is shown once more (the fox's only if
     * it wasn't told again in this course already; then there are the bells).
     */
    void back(long now) {
        lastTap = now;
        if (phase == Phase.TELLING) {
            tell(now);
        } else if (phase == Phase.SERVING && level != SkillLevel.HARD) {
            for (int i = 0; i < SEATS; i++) {
                showAll(i, now);
            }
        } else if (phase == Phase.SERVING && byItself == 0 && !open) {
            once(now);
        }
    }

    /** The fox's guests tell it once more: it costs no bell, but by heart (which gives one back) it isn't any more. */
    private void once(long now) {
        byItself++;
        clean = false;
        swaps = 0;
        tell(now);
    }

    /** For how long nobody has tapped anything, since there was last something to be seen. */
    private long idle(long now) {
        long seen = Math.max(since, lastTap + (level == SkillLevel.NORMAL ? RABBIT_MS : 0)); // a tap may have shown a wish
        for (Seat s : seats) {
            seen = Math.max(seen, s.openUntil);
        }
        return now - seen;
    }

    /** How often the wishes were shown again by themselves in this course. */
    int byItself() {
        return byItself;
    }

    /** Whether the fox's bells should say that they can be rung: there is one left, and nobody seems to know what to do. */
    boolean hints(long now) {
        return phase == Phase.SERVING && level == SkillLevel.HARD && bells > 0 && !open && animalsWait() && idle(now) >= HINT_MS;
    }

    /** The next two change seats, or the sideboard opens. */
    private int[] swap(long now) {
        List<Integer> who = new ArrayList<>();
        for (int i = 0; i < SEATS; i++) {
            if (seats[i].animal != null && !seats[i].comes && seats[i].waiting()) {
                who.add(i);
            }
        }
        if (swaps <= 0 || who.size() < 2) {
            serve(now);
            return null;
        }
        swaps--;
        phase = Phase.SWAP;
        since = now;
        do {
            Collections.shuffle(who, random);
        } while (who.size() > 2 && swapped.contains(Set.of(who.get(0), who.get(1))));
        int a = who.get(0);
        int b = who.get(1);
        swapped.add(Set.of(a, b));
        Seat s = seats[a];
        seats[a] = seats[b];
        seats[b] = s;
        return new int[]{a, b};
    }

    /**
     * Whether there is still something to serve: until then a gentler level may be chosen for this meal. After that the meal
     * was what it was.
     */
    boolean playing() {
        return switch (phase) {
            case LID, TELLING, SWAP, SERVING -> true;
            case CLEARING -> !ended && course + 1 < courses().size();
            default -> false;
        };
    }

    /**
     * A gentler level was chosen, for the meal that is on. This course: its wishes are as that level shows them, and the
     * bells are gone (while the wishes are being told: after that). Afterwards that level's own courses go on from the next
     * one, or there is cake when it has none.
     */
    void gentler(SkillLevel now, long at) {
        if (!playing() || now.ordinal() >= (soon == null ? level : soon).ordinal()) {
            return;
        }
        switch (phase) {
            case TELLING, SWAP -> soon = now;
            case LID -> { // nobody has seen anything of this one
                level = now;
                bells = 0;
                begin(course, at);
            }
            case SERVING -> {
                level = now;
                bells = 0;
                for (int i = 0; i < SEATS; i++) {
                    showAll(i, at);
                }
            }
            default -> { // between two courses
                level = now;
                bells = 0;
            }
        }
    }

    // ---- the fox's bells and its cake ---------------------------------------------------------------------------------------

    /**
     * {@code who} rings a bell. {@link Answer#SHOWN}: they all tell it once more; {@link Answer#HUSH}: nothing but a sound (a
     * helper's ring, or none is left); {@link Answer#NOTHING}: not now.
     */
    Answer ring(UUID who, boolean helper, long now) {
        stirred(who, now);
        if (phase != Phase.SERVING || level != SkillLevel.HARD) {
            return Answer.NOTHING;
        }
        if (helper || open) {
            return Answer.HUSH;
        }
        if (bells == 0 && course >= SAFE) {
            return Answer.HUSH;
        }
        clean = false;
        if (bells == 0) {
            open = true;
            return Answer.SHOWN;
        }
        bells--;
        swaps = 0;
        tell(now);
        return Answer.SHOWN;
    }

    /** How many bells still stand. */
    int bells() {
        return bells;
    }

    /** Whether the cake may be had now instead of another course. */
    boolean cakeWaits() {
        return level == SkillLevel.HARD && finished >= FOX_DONE;
    }

    /**
     * {@code who} taps the cake that ends the courses. One naturally taps a cake, so they are asked first: only a second tap
     * soon after means it.
     *
     * @return whether it comes
     */
    boolean cakeNow(UUID who, boolean helper, long now) {
        stirred(who, now);
        if (phase != Phase.LID || !cakeWaits() || helper) {
            return false;
        }
        if (!who.equals(asked) || now - askedAt > ASKED_MS) {
            asked = who;
            askedAt = now;
            return false;
        }
        if (now - askedAt < SURE_MS) {
            return false;
        }
        cake(now);
        return true;
    }

    private void cake(long now) {
        begin(courses().size(), now);
    }

    /**
     * What this meal counts as, or {@code null}: too little of the fox's. Whoever has done enough of that has done it, whatever
     * was chosen after.
     */
    SkillLevel counts() {
        return fox ? SkillLevel.HARD : level == SkillLevel.HARD ? null : level;
    }

    /** Whether the last bell was spent, and that ended the courses. */
    boolean ended() {
        return ended;
    }

    // ---- who plays -------------------------------------------------------------------------------------------------------------

    /** Somebody tapped something of the party, whatever it was: they are awake. */
    void stirred(UUID who, long now) {
        tapped.put(who, now);
        lastTap = now;
        resting.remove(who);
    }

    /** Somebody does something at the party: they have a place from now on, if one is free. */
    private void join(UUID who, long now) {
        stirred(who, now);
        gone.remove(who);
        if (place(who) >= 0) {
            return;
        }
        int free = -1;
        for (int s : PLAYER_SEATS) {
            if (free < 0 && free(s)) {
                free = s;
            }
        }
        for (UUID away : gone) { // none free: the place of somebody who went off is theirs now
            if (free < 0 && place(away) >= 0 && (phase == Phase.CAKE || phase == Phase.CHEERS
                    || !seats[place(away)].waiting())) {
                free = place(away);
                seats[free] = new Seat();
                places.put(away, -1);
            }
        }
        if (free < 0 && (phase == Phase.CAKE || phase == Phase.CHEERS)) {
            free = giveUp();
        }
        places.put(who, free);
    }

    /** With the cake on the table an animal hops off its stool for whoever has none. @return which, or -1 */
    private int giveUp() {
        for (int i = ANIMAL_SEATS.length - 1; i >= 0; i--) {
            int seat = ANIMAL_SEATS[i];
            if (free(seat)) {
                return seat;
            }
        }
        for (int i = ANIMAL_SEATS.length - 1; i >= 0; i--) {
            int seat = ANIMAL_SEATS[i];
            if (seats[seat].animal != null) {
                seats[seat] = new Seat();
                return seat;
            }
        }
        return -1;
    }

    /** Whether nobody has this stool, or will have: until the guests are drawn only two are sure to stay free. */
    boolean free(int seat) {
        return mayRest(null, seat);
    }

    /**
     * Whether {@code who} may sit down on this stool, whatever is going on: it is theirs, or nobody has it or will have.
     */
    boolean mayRest(UUID who, int seat) {
        if (seat < 0 || seat >= SEATS || seats[seat].animal != null) {
            return false;
        }
        int others = 0;
        for (Map.Entry<UUID, Integer> e : places.entrySet()) {
            if (!e.getKey().equals(who) && e.getValue() >= 0) {
                others++;
                if (e.getValue() == seat) {
                    return false;
                }
            }
        }
        return phase != Phase.BARE && phase != Phase.LAYING || others < EARLY;
    }

    /**
     * {@code who} sits down here: from now on this is their place, and what is theirs comes along, a wish too.
     *
     * @return whether they may
     */
    boolean sit(UUID who, int seat, long now) {
        if (!mayRest(who, seat)) {
            return false;
        }
        stirred(who, now);
        gone.remove(who);
        int was = place(who);
        if (was >= 0 && was != seat) {
            if (who.equals(seats[was].player)) {
                seats[seat] = seats[was];
            }
            seats[was] = new Seat();
        }
        places.put(who, seat);
        return true;
    }

    /** They got up from their stool. It stays theirs while there is a party; before one it is anybody's again. */
    void stood(UUID who) {
        if (phase == Phase.BARE) {
            places.remove(who);
            tapped.remove(who);
        }
    }

    /** Whether {@code who} may sit down here as a guest: a free stool, or their own, while this course is still to be served. */
    boolean maySit(UUID who, int seat) {
        return (phase == Phase.LID || phase == Phase.SERVING) && level != SkillLevel.HARD && seat >= 0 && seat < SEATS
                && (free(seat) || place(who) == seat) && seats[seat].got.isEmpty()
                && !(place(who) >= 0 && !seats[place(who)].got.isEmpty());
    }

    /** {@code who} sits down here and wishes for {@code food} (again: the wish changes). @return whether they may */
    boolean wish(UUID who, int seat, Food food, long now) {
        if (!maySit(who, seat) || !board().contains(food)) {
            return false;
        }
        stirred(who, now);
        standUp(who);
        gone.remove(who);
        int was = place(who);
        if (was >= 0 && was != seat) {
            seats[was] = new Seat();
        }
        places.put(who, seat);
        Seat s = seats[seat];
        s.player = who;
        s.wants.clear();
        s.wants.add(food);
        earned.add(who);
        return true;
    }

    private void standUp(UUID who) {
        for (Seat s : seats) {
            if (who.equals(s.player) && s.waiting()) {
                s.player = null;
                s.wants.clear();
            }
        }
    }

    /** They left the castle: nothing of theirs is waited for, and their stool is free. */
    void left(UUID who, long now) {
        standUp(who);
        for (Seat s : seats) {
            if (who.equals(s.player)) {
                s.player = null;
                s.wants.clear();
                s.got.clear();
            }
        }
        places.remove(who);
        earned.remove(who);
        bites.remove(who);
        clinked.remove(who);
        gone.remove(who);
        tapped.remove(who);
        resting.remove(who);
        wrong.remove(who);
        for (Seat s : seats) {
            s.theirs.remove(who);
        }
        settle(now);
    }

    /** Who is at the party now: whoever else took part went off somewhere in the castle, and isn't waited for. */
    void present(Collection<UUID> here, long now) {
        gone.clear();
        for (UUID id : tapped.keySet()) { // everybody with a place has tapped something
            if (!here.contains(id)) {
                gone.add(id);
            }
        }
        if (here.size() != 1) {
            alone = now;
        } else if (now - alone > ALONE_MS) { // sitting there with a wish, and nobody left to bring it
            here.forEach(this::standUp);
        }
        if (phase == Phase.SERVING && !animalsWait() && now - lastTap > QUIET_MS) { // a wish, and nobody knows whose turn
            for (Seat s : seats) {
                if (s.player != null) {
                    standUp(s.player);
                }
            }
        }
        settle(now);
    }

    // ---- serving ---------------------------------------------------------------------------------------------------------------------

    /**
     * {@code who} offers {@code food} ({@code null}: an empty hand) to whoever sits here.
     *
     * @param helper they only help: whatever they do wrong is a giggle
     */
    Answer offer(UUID who, int seat, Food food, boolean helper, long now) {
        stirred(who, now);
        if (phase != Phase.SERVING || seat < 0 || seat >= SEATS || !seats[seat].waiting()) {
            return Answer.NOTHING;
        }
        Seat s = seats[seat];
        boolean fox = level == SkillLevel.HARD;
        if (food == null || who.equals(s.player) && animalsWait()) { // nobody serves themselves before the animals
            if (fox) {
                return open ? Answer.SHOWN : Answer.HUSH;
            }
            show(seat, who, now);
            return Answer.SHOWN;
        }
        join(who, now);
        if (!left(s).contains(food)) {
            return wrong(who, seat, food, helper, now);
        }
        s.got.add(food);
        earned.add(who);
        easing.right();
        wrong.remove(who);
        settle(now);
        return Answer.RIGHT;
    }

    private Answer wrong(UUID who, int seat, Food food, boolean helper, long now) {
        Wrong was = wrong.put(who, new Wrong(seat, food, now));
        boolean again = was != null && was.seat() == seat && was.food() == food && now - was.at() < SAME_MS;
        if (level != SkillLevel.HARD) {
            if (!again) {
                easing.wrong();
            }
            show(seat, who, now); // and the wish to look at again
            return Answer.WRONG;
        }
        if (helper || again || open) {
            return Answer.WRONG;
        }
        clean = false;
        if (bells == 0 && course >= SAFE) {
            ended = true;
            phase = Phase.CLEARING;
            since = now;
            return Answer.ENDED;
        }
        if (bells == 0) {
            open = true;
        } else {
            bells--;
            seats[seat].openUntil = now + telling(seats[seat]); // that one alone, for everybody
        }
        return Answer.WRONG;
    }

    /** Whether an animal still waits for something. */
    private boolean animalsWait() {
        for (Seat s : seats) {
            if (s.animal != null && s.waiting()) {
                return true;
            }
        }
        return false;
    }

    private static List<Food> left(Seat s) {
        List<Food> out = new ArrayList<>(s.wants);
        s.got.forEach(out::remove);
        return out;
    }

    /** What whoever sits here still waits for (that they wait for something shows from the lid on). */
    List<Food> wants(int seat) {
        return switch (phase) {
            case LID, TELLING, SWAP, SERVING -> left(seats[seat]);
            default -> List.of();
        };
    }

    /** The wish here is open for a while to {@code who}, who asked. */
    void show(int seat, UUID who, long now) {
        seats[seat].theirs.put(who, now + RABBIT_MS);
    }

    /** The wish here is open for a while to everybody. */
    private void showAll(int seat, long now) {
        seats[seat].openUntil = now + RABBIT_MS;
        seats[seat].theirs.clear();
    }

    /** Whether {@code who} sees the wish here now. */
    boolean open(int seat, UUID who, long now) {
        Seat s = seats[seat];
        if (!s.waiting()) {
            return false;
        }
        if (phase == Phase.TELLING) {
            return telling(now) == seat;
        }
        return s.player != null && (phase == Phase.LID || phase == Phase.SERVING) || phase == Phase.SERVING
                && (level == SkillLevel.EASY || helped() || now < s.theirs.getOrDefault(who, s.openUntil));
    }

    /** Whose turn it is to tell, or -1 between two of them. */
    int telling(long now) {
        for (Turn t : turns) {
            if (phase == Phase.TELLING && now >= t.from() && now < t.to()) {
                return t.seat();
            }
        }
        return -1;
    }

    /**
     * {@code who} comes to the sideboard: on the rabbit the animals' wishes close to them, to be remembered. Whoever else is
     * looking at one goes on looking.
     */
    void atSideboard(UUID who) {
        if (level == SkillLevel.NORMAL) {
            for (Seat s : seats) {
                s.theirs.put(who, 0L);
            }
        }
    }

    /** Whether every wish stays open for the rest of this course, since somebody was stuck. */
    boolean helped() {
        return level == SkillLevel.HARD ? open : easing.on();
    }

    // ---- cake and cheers ------------------------------------------------------------------------------------------------------------------

    /** Those with a place who haven't gone off, nor dozed off. */
    private List<UUID> hosts() {
        List<UUID> out = new ArrayList<>();
        places.forEach((id, seat) -> {
            if (seat >= 0 && !gone.contains(id) && !resting.contains(id)) {
                out.add(id);
            }
        });
        return out;
    }

    /** A bite of their own cake. @return how many are left (0 to 2), or -1 when there is nothing to bite */
    int bite(UUID who, long now) {
        if (phase != Phase.CAKE) {
            return -1;
        }
        join(who, now);
        if (place(who) < 0 || bites.getOrDefault(who, 0) >= BITES) {
            return -1;
        }
        int left = BITES - bites.merge(who, 1, Integer::sum);
        if (left == 0) {
            earned.add(who); // they were at the party, whether they served anything or not
        }
        settle(now);
        return left;
    }

    /** How much of somebody's cake is left (0 to {@value #BITES}). */
    int cake(UUID who) {
        return phase == Phase.CAKE ? BITES - bites.getOrDefault(who, 0) : 0;
    }

    /** They lift their cup. @return whether it counted (once each, and not in the moment the cups come) */
    boolean clink(UUID who, long now) {
        if (phase != Phase.CHEERS || now - since < CUPS_MS) {
            return false;
        }
        join(who, now);
        boolean first = clinked.add(who);
        earned.add(who);
        settle(now);
        return first;
    }

    boolean clinked(UUID who) {
        return clinked.contains(who);
    }

    /** On to the next step, when nobody who is here has anything left to do in this one. */
    private void settle(long now) {
        if (phase == Phase.SERVING) {
            for (Seat s : seats) {
                if (s.waiting() && !(s.player != null && gone.contains(s.player))) {
                    return;
                }
            }
            phase = Phase.CLEARING;
            since = now;
            finished++;
            fox |= level == SkillLevel.HARD && finished >= FOX_DONE;
            if (level == SkillLevel.HARD && clean) {
                bells = Math.min(BELLS, bells + 1);
            }
        }
        if (phase == Phase.CAKE && done(now)) {
            phase = Phase.CHEERS;
            since = now;
        }
        if (phase == Phase.CHEERS && done(now)) {
            phase = Phase.OVER;
        }
    }

    /** Whether this step is over: somebody is done with it, and whoever isn't has done nothing for a long while. */
    private boolean done(long now) {
        List<UUID> slow = waitedFor();
        if (slow.size() == hosts().size()) {
            return false; // nobody is done, or nobody is there: the next tap decides
        }
        for (UUID id : slow) {
            if (now - Math.max(since, tapped.getOrDefault(id, 0L)) < IDLE_MS) {
                return false;
            }
        }
        resting.addAll(slow); // nor waited for in the next step, until they tap something
        return true;
    }

    /** Whose cake, or whose cup, the others are waiting for. */
    List<UUID> waitedFor() {
        List<UUID> out = hosts();
        out.removeIf(id -> phase == Phase.CAKE ? bites.getOrDefault(id, 0) >= BITES
                : phase != Phase.CHEERS || clinked.contains(id));
        return out;
    }

    // ---- what is so ------------------------------------------------------------------------------------------------------------------------------

    Phase phase() {
        return phase;
    }

    SkillLevel level() {
        return level;
    }

    int laid() {
        return laid;
    }

    /** Which course it is, or was last (from 0); as many as there are when the cake has come. */
    int course() {
        return course;
    }

    /** How many courses were finished. */
    int finishedCourses() {
        return finished;
    }

    /** Whether nobody rang or did anything wrong in this course. */
    boolean clean() {
        return clean;
    }

    /** The animal on this stool, or {@code null}. */
    Guest animal(int seat) {
        return seats[seat].comes ? null : seats[seat].animal;
    }

    /** The player who sits here as a guest, or {@code null}. */
    UUID guest(int seat) {
        return seats[seat].player;
    }

    /** Everybody taking part, in the order they began: the first's things are pink, the second's blue. */
    List<UUID> players() {
        return new ArrayList<>(places.keySet());
    }

    /** Everybody who has done anything for this dinner and hasn't left the castle, with a place or without. */
    Set<UUID> part() {
        return Set.copyOf(tapped.keySet());
    }

    /** Somebody's stool, or -1. */
    int place(UUID who) {
        return places.getOrDefault(who, -1);
    }

    /** Whoever served somebody, sat down as a guest or had their cake, and is still in the castle: this party is theirs. */
    Set<UUID> earned() {
        return new LinkedHashSet<>(earned);
    }

    /** The table is bare again, for a new party. */
    void clear() {
        phase = Phase.BARE;
        level = SkillLevel.EASY;
        soon = null;
        little = false;
        laid = 0;
        course = 0;
        finished = 0;
        swaps = 0;
        bells = 0;
        ended = false;
        fox = false;
        open = false;
        byItself = 0;
        clean = true;
        asked = null;
        Arrays.fill(board, null);
        turns.clear();
        swapped.clear();
        places.clear();
        earned.clear();
        bites.clear();
        clinked.clear();
        gone.clear();
        tapped.clear();
        resting.clear();
        wrong.clear();
        easing.reset();
        clearSeats();
    }
}
