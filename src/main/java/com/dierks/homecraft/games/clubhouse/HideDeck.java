package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Which of the great house's hiding places the helpers take, dealt like a deck of cards (plan 20; pure): a place that was
 * used comes back only when three quarters of its deck have been, so no round is like the one before and nobody learns
 * where to look first. A level has its own deck: Easy the easy places, Normal the normal ones, Hard the hard ones first
 * and now and then a normal one. While there are rooms with nobody in, two helpers never share one.
 */
final class HideDeck {

    /** How much of a deck is dealt before a place comes back. */
    static final double RESTS = 0.75;
    /** Of ten Hard helpers, this many take a hard place. */
    static final int HARD_OF_TEN = 7;

    private final ArrayDeque<String> dealt = new ArrayDeque<>();

    /** The places of {@code pool} at {@code level}. */
    static List<HideNooks.Nook> deck(List<HideNooks.Nook> pool, SkillLevel level) {
        return pool.stream().filter(n -> n.place() != null && n.place().level() == level).toList();
    }

    /**
     * The next helper's place, or {@code null} when none is free.
     *
     * @param pool  the area's places
     * @param taken the ones others have already
     */
    HideNooks.Nook next(List<HideNooks.Nook> pool, Collection<HideNooks.Nook> taken, SkillLevel level, RandomGenerator rng) {
        SkillLevel first = level == SkillLevel.HARD && rng.nextInt(10) >= HARD_OF_TEN ? SkillLevel.NORMAL
                : level == null ? SkillLevel.EASY : level;
        List<SkillLevel> order = new ArrayList<>(List.of(first));
        for (SkillLevel other : new SkillLevel[]{SkillLevel.NORMAL, SkillLevel.EASY, SkillLevel.HARD}) {
            if (!order.contains(other)) {
                order.add(other);
            }
        }
        Set<HideRoom> rooms = new HashSet<>();
        for (HideNooks.Nook t : taken) {
            if (t.place() != null) {
                rooms.add(t.place().room());
            }
        }
        for (SkillLevel l : order) {
            List<HideNooks.Nook> deck = deck(pool, l);
            List<HideNooks.Nook> free = new ArrayList<>();
            for (HideNooks.Nook n : deck) {
                boolean ok = true;
                for (HideNooks.Nook t : taken) {
                    ok &= t.key() != n.key() && HideNooks.dist(t.cell(), n.cell()) >= HideNooks.APART;
                }
                if (ok) {
                    free.add(n);
                }
            }
            if (free.isEmpty()) {
                continue;
            }
            Set<String> resting = resting(deck);
            List<HideNooks.Nook> fresh = free.stream().filter(n -> !resting.contains(n.place().key())).toList();
            List<HideNooks.Nook> from = fresh.isEmpty() ? free : fresh;
            List<HideNooks.Nook> alone = from.stream().filter(n -> !rooms.contains(n.place().room())).toList();
            from = alone.isEmpty() ? from : alone;
            HideNooks.Nook pick = from.get(rng.nextInt(from.size()));
            used(pick);
            return pick;
        }
        return null;
    }

    /** The places of {@code deck} that rest: the last ones dealt, up to three quarters of it. */
    private Set<String> resting(List<HideNooks.Nook> deck) {
        Set<String> keys = new HashSet<>();
        deck.forEach(n -> keys.add(n.place().key()));
        int most = (int) Math.floor(deck.size() * RESTS);
        Set<String> out = new HashSet<>();
        for (var it = dealt.descendingIterator(); it.hasNext() && out.size() < most; ) {
            String k = it.next();
            if (keys.contains(k)) {
                out.add(k);
            }
        }
        return out;
    }

    /** Somebody hid in {@code n}: it rests now. */
    void used(HideNooks.Nook n) {
        if (n != null && n.place() != null) {
            dealt.remove(n.place().key());
            dealt.addLast(n.place().key());
        }
    }

    void clear() {
        dealt.clear();
    }
}
