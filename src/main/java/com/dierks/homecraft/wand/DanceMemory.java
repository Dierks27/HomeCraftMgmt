package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceMix.Drawn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which dances were just seen, by whom and on which animal, so that none comes again too soon: two who stand side by
 * side and wand one chick in turn never see the last one again either. Only for as long as the server runs, and only for
 * the last few. Pure.
 */
final class DanceMemory {

    /** How many of the last dances count. */
    static final int LAST = 4;
    /** For so many animals and players it is known what they saw last. */
    static final int KNOWN = 200;

    /** One dance; the newest has the highest number. */
    static final class Seen {
        private final long number;
        private final String[] keys;
        private Drawn dance;

        private Seen(long number, String[] keys, Drawn dance) {
            this.number = number;
            this.keys = keys;
            this.dance = dance;
        }

        Drawn dance() {
            return dance;
        }
    }

    private final Map<String, List<Seen>> seen = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Seen>> eldest) {
            return size() > KNOWN;
        }
    };
    private long number;

    /** {@code dance} begins, for all of these (an animal, a player). */
    Seen begins(Drawn dance, String... keys) {
        Seen one = new Seen(++number, keys, dance);
        for (String key : keys) {
            List<Seen> list = seen.computeIfAbsent(key, k -> new ArrayList<>(LAST + 1));
            list.addFirst(one);
            if (list.size() > LAST) {
                list.removeLast();
            }
        }
        return one;
    }

    /** {@code one} went on otherwise, or was over early: this is what was really danced. Nothing at all was not seen. */
    void was(Seen one, Drawn danced) {
        one.dance = danced;
        if (danced.phrases().isEmpty()) {
            for (String key : one.keys) {
                seen.getOrDefault(key, new ArrayList<>()).remove(one);
            }
        }
    }

    /** The last dances of all of these together, the newest first. */
    List<Drawn> last(String... keys) {
        List<Seen> all = new ArrayList<>();
        for (String key : keys) {
            for (Seen one : seen.getOrDefault(key, List.of())) {
                if (!all.contains(one)) {
                    all.add(one);
                }
            }
        }
        all.sort(Comparator.comparingLong((Seen one) -> one.number).reversed());
        return all.stream().limit(LAST).map(Seen::dance).toList();
    }
}
