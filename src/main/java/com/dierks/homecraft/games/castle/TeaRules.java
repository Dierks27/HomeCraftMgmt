package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleLevels.Easing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The tea party's rules, and nothing of the server: who sits where, who wants what, what a tap does, when it is over.
 * {@link TeaParty} shows it.
 *
 * <ol>
 *   <li><b>Laying.</b> Five taps on the table lay the cloth, the plates, the cups, the cake stand and the candles.</li>
 *   <li><b>Serving.</b> Animals sit down, each with a wish. On the turtle two of them, and their wishes stay to be seen. On
 *       the rabbit three, and a wish closes after {@value #RABBIT_MS} ms, or as soon as somebody goes to the sideboard, so
 *       it has to be remembered on the way; a tap on the guest shows it again. On the fox four, with a treat and a drink
 *       each, closing sooner. A wrong food changes nothing but the count: after three in a row every wish stays open.</li>
 *   <li><b>Cake.</b> Three bites each for whoever has been playing.</li>
 *   <li><b>Cheers.</b> Each of them taps their cup, in any order.</li>
 * </ol>
 * A player may sit down as a guest too, at a stool no animal has, and wish for something. Nobody who has left is waited
 * for, and somebody who only watches never is. No step can be lost or gone back on, so every party can be finished by
 * whoever is there.
 */
final class TeaRules {

    /** What stands on the sideboard, in this order. */
    enum Food {
        DONUT("Donut", false), CUPCAKE("Glow cupcake", false), SHORTCAKE("Strawberry shortcake", false),
        ICE_CREAM("Ice cream", false), TOAST("Toast with jam", false), WAFFLES("Waffles", false),
        HOT_CHOCOLATE("Hot chocolate", true), LEMONADE("Berry lemonade", true);

        private final String label;
        private final boolean drink;

        Food(String label, boolean drink) {
            this.label = label;
            this.drink = drink;
        }

        /** Its name, for whoever reads. */
        String label() {
            return label;
        }

        boolean drink() {
            return drink;
        }

        /** Its model. */
        String art() {
            return "castle_food_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Who may come to tea. */
    enum Guest {
        FOX, CAT, RABBIT, PANDA, FROG, PARROT, CHICK, AXOLOTL
    }

    /** Where a party is. */
    enum Phase {
        /** Nothing laid: a teapot on a bare table. */
        BARE,
        LAYING, SERVING, CAKE, CHEERS,
        /** Done: the animals say goodbye, then the table is cleared. */
        OVER
    }

    /** What offering a food did. */
    enum Answer {
        /** That was it: it is eaten, and the hand is empty. */
        RIGHT,
        /** Not that one: a shake of the head; the food stays in the hand. */
        WRONG,
        /** Nothing in the hand: the wish is shown (again). */
        SHOWN,
        /** They have what they wanted already, or nobody sits there who wants anything. */
        NOTHING
    }

    static final int LAYING = 5;
    static final int SEATS = 6;
    static final int BITES = 3;
    static final long RABBIT_MS = 5000;
    static final long FOX_MS = 4000;
    /** A guest left alone with their wish gets up after so long, so the party can go on. */
    static final long ALONE_MS = 20_000;
    /** The stools the animals take, and the players' places, in the order they are taken. */
    private static final int[] ANIMAL_SEATS = {2, 3, 0, 1};
    private static final int[] PLAYER_SEATS = {4, 5, 1, 0, 3, 2};

    private static final class Seat {
        Guest animal;
        UUID player;
        final List<Food> wants = new ArrayList<>();
        final List<Food> got = new ArrayList<>();
        long openUntil;

        boolean waiting() {
            return got.size() < wants.size();
        }
    }

    private final Random random;
    private final Seat[] seats = new Seat[SEATS];
    private final Easing easing = new Easing();
    private Phase phase = Phase.BARE;
    private SkillLevel level = SkillLevel.EASY;
    private int laid;
    /** Everybody who has tapped something of this party, in order, and the stool that is theirs (-1: none was free). */
    private final Map<UUID, Integer> places = new LinkedHashMap<>();
    private final Set<UUID> earned = new LinkedHashSet<>();
    private final Map<UUID, Integer> bites = new LinkedHashMap<>();
    private final Set<UUID> clinked = new LinkedHashSet<>();
    private final Set<UUID> gone = new LinkedHashSet<>();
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
     * A tap on the table while it is laid; the first begins a party at {@code theirs}, the tapper's own level.
     *
     * @return how much is laid now (1 to {@value #LAYING}), or 0 when there is nothing to lay
     */
    int lay(UUID who, SkillLevel theirs, long now) {
        if (phase == Phase.BARE) {
            level = theirs;
            phase = Phase.LAYING;
            invite();
        }
        if (phase != Phase.LAYING) {
            return 0;
        }
        join(who);
        if (++laid >= LAYING) {
            phase = Phase.SERVING;
            for (int i = 0; i < SEATS; i++) {
                show(i, now + 2000); // they are still sitting down
            }
        }
        return laid;
    }

    /** Who comes, where they sit and what they want: never the same animals twice running. */
    private void invite() {
        int n = level == SkillLevel.EASY ? 2 : level == SkillLevel.NORMAL ? 3 : 4;
        List<Guest> all = new ArrayList<>(Arrays.asList(Guest.values()));
        Set<Guest> come;
        do {
            Collections.shuffle(all, random);
            come = EnumSet.copyOf(all.subList(0, n));
        } while (come.equals(last));
        last = come;
        List<Food> treats = new ArrayList<>();
        List<Food> drinks = new ArrayList<>();
        for (Food f : Food.values()) {
            (f.drink() ? drinks : treats).add(f);
        }
        List<Food> foods = new ArrayList<>(Arrays.asList(Food.values()));
        Collections.shuffle(foods, random);
        Collections.shuffle(treats, random);
        for (int i = 0; i < n; i++) {
            Seat s = seats[ANIMAL_SEATS[i]];
            s.animal = all.get(i);
            if (level == SkillLevel.HARD) {
                s.wants.add(treats.get(i));
                s.wants.add(drinks.get(random.nextInt(drinks.size())));
            } else {
                s.wants.add(foods.get(i)); // no two want the same
            }
        }
    }

    // ---- who plays -------------------------------------------------------------------------------------------------------------

    /** Somebody does something at the party: they have a place from now on, if one is free. */
    private void join(UUID who) {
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
        places.put(who, free);
    }

    /** Whether nobody has this stool. */
    boolean free(int seat) {
        return seat >= 0 && seat < SEATS && seats[seat].animal == null && !places.containsValue(seat);
    }

    /** Whether {@code who} may sit down here as a guest: a free stool, or their own, while there is still tea to serve. */
    boolean maySit(UUID who, int seat) {
        return (phase == Phase.LAYING || phase == Phase.SERVING) && seat >= 0 && seat < SEATS
                && (free(seat) || place(who) == seat) && seats[seat].got.isEmpty();
    }

    /** {@code who} sits down here and wishes for {@code food} (again: the wish changes). @return whether they may */
    boolean wish(UUID who, int seat, Food food) {
        if (!maySit(who, seat)) {
            return false;
        }
        standUp(who);
        gone.remove(who);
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
        settle(now);
    }

    /** Who is at the party now: whoever else took part went off somewhere in the castle, and isn't waited for. */
    void present(Collection<UUID> here, long now) {
        gone.clear();
        for (UUID id : places.keySet()) {
            if (!here.contains(id)) {
                gone.add(id);
            }
        }
        if (here.size() != 1) {
            alone = now;
        } else if (now - alone > ALONE_MS) { // sitting there with a wish, and nobody left to bring it
            here.forEach(this::standUp);
        }
        settle(now);
    }

    // ---- serving ---------------------------------------------------------------------------------------------------------------------

    /** {@code who} offers {@code food} ({@code null}: an empty hand) to whoever sits here. */
    Answer offer(UUID who, int seat, Food food, long now) {
        if (phase != Phase.SERVING || seat < 0 || seat >= SEATS || !seats[seat].waiting()) {
            return Answer.NOTHING;
        }
        Seat s = seats[seat];
        if (food == null || who.equals(s.player)) { // nobody serves themselves
            show(seat, now);
            return Answer.SHOWN;
        }
        join(who);
        if (!left(s).contains(food)) {
            easing.wrong();
            show(seat, now); // and the wish to look at again
            return Answer.WRONG;
        }
        s.got.add(food);
        earned.add(who);
        easing.right();
        settle(now);
        return Answer.RIGHT;
    }

    private static List<Food> left(Seat s) {
        List<Food> out = new ArrayList<>(s.wants);
        s.got.forEach(out::remove);
        return out;
    }

    /** What whoever sits here still waits for. */
    List<Food> wants(int seat) {
        return phase == Phase.SERVING || phase == Phase.LAYING ? left(seats[seat]) : List.of();
    }

    /** The wish here is open for a while. */
    void show(int seat, long now) {
        seats[seat].openUntil = now + (level == SkillLevel.HARD ? FOX_MS : RABBIT_MS);
    }

    /** Whether the wish here is to be seen now. */
    boolean open(int seat, long now) {
        Seat s = seats[seat];
        return phase == Phase.SERVING && s.waiting()
                && (level == SkillLevel.EASY || easing.on() || s.player != null || now < s.openUntil);
    }

    /** Somebody comes to the sideboard: the animals' wishes close, to be remembered (not on the turtle, nor with help). */
    void atSideboard() {
        for (Seat s : seats) {
            s.openUntil = 0;
        }
    }

    /** Whether every wish stays open since somebody was stuck. */
    boolean helped() {
        return easing.on();
    }

    // ---- cake and cheers ------------------------------------------------------------------------------------------------------------------

    /** Those with a place who haven't gone off. */
    private List<UUID> hosts() {
        List<UUID> out = new ArrayList<>();
        places.forEach((id, seat) -> {
            if (seat >= 0 && !gone.contains(id)) {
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
        join(who);
        if (place(who) < 0 || bites.getOrDefault(who, 0) >= BITES) {
            return -1;
        }
        int left = BITES - bites.merge(who, 1, Integer::sum);
        settle(now);
        return left;
    }

    /** How much of somebody's cake is left (0 to {@value #BITES}). */
    int cake(UUID who) {
        return phase == Phase.CAKE ? BITES - bites.getOrDefault(who, 0) : 0;
    }

    /** They lift their cup. @return whether it counted (once each) */
    boolean clink(UUID who, long now) {
        if (phase != Phase.CHEERS) {
            return false;
        }
        join(who);
        boolean first = clinked.add(who);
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
            phase = Phase.CAKE;
        }
        List<UUID> hosts = hosts();
        if (hosts.isEmpty()) {
            return; // nobody to wait for, and nobody to go on for: the next tap decides
        }
        if (phase == Phase.CAKE && hosts.stream().allMatch(id -> bites.getOrDefault(id, 0) >= BITES)) {
            phase = Phase.CHEERS;
        }
        if (phase == Phase.CHEERS && clinked.containsAll(hosts)) {
            phase = Phase.OVER;
        }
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

    /** The animal on this stool, or {@code null}. */
    Guest animal(int seat) {
        return seats[seat].animal;
    }

    /** The player who sits here as a guest, or {@code null}. */
    UUID guest(int seat) {
        return seats[seat].player;
    }

    /** Everybody taking part, in the order they began: the first's things are pink, the second's blue. */
    List<UUID> players() {
        return new ArrayList<>(places.keySet());
    }

    /** Somebody's stool, or -1. */
    int place(UUID who) {
        return places.getOrDefault(who, -1);
    }

    /** Whoever served somebody or sat down as a guest, and is still in the castle: this party is theirs. */
    Set<UUID> earned() {
        return new LinkedHashSet<>(earned);
    }

    /** The table is bare again, for a new party. */
    void clear() {
        phase = Phase.BARE;
        laid = 0;
        places.clear();
        earned.clear();
        bites.clear();
        clinked.clear();
        gone.clear();
        easing.reset();
        clearSeats();
    }
}
