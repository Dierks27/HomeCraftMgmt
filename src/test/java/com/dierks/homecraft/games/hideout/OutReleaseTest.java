package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.games.hideout.OutBack.What;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Whoever goes out of a round, and however, gets everything back: all of it, in one order, once. */
class OutReleaseTest {

    private final UUID a = new UUID(0, 1);
    private final UUID b = new UUID(0, 2);
    private final List<String> done = new ArrayList<>();
    private final List<Throwable> trouble = new ArrayList<>();
    private final OutBack back = new OutBack(trouble::add);

    private void owe(UUID id) {
        for (What w : List.of(What.MAPS, What.NAME, What.PETS, What.BORDER, What.SIGHT, What.EYES)) {
            back.owe(id, w, p -> done.add(id.getLeastSignificantBits() + " " + w));
        }
    }

    private static List<String> all(int who) {
        List<String> out = new ArrayList<>();
        for (What w : What.values()) {
            out.add(who + " " + w);
        }
        return out;
    }

    @Test
    void everythingInOneOrderAndTwiceIsOnce() {
        owe(a);
        owe(b);
        back.release(a, null);
        back.release(a, null);
        assertEquals(all(1), done);
        assertEquals(Set.of(b), back.owed());
        done.clear();
        back.all(id -> null);
        assertEquals(all(2), done);
        assertEquals(Set.of(), back.owed());
    }

    @Test
    void whatFailsKeepsNothingElseBack() {
        back.owe(a, What.EYES, p -> {
            throw new IllegalStateException("gone");
        });
        back.owe(a, What.MAPS, p -> done.add("maps"));
        back.release(a, null);
        assertEquals(List.of("maps"), done);
        assertEquals(1, trouble.size());
    }

    @Test
    void theFirstWordCountsSoWhatWasThereBeforeIsNeverForgotten() {
        back.owe(a, What.BORDER, p -> done.add("their own"));
        back.owe(a, What.BORDER, p -> done.add("ours"));
        back.release(a, null);
        assertEquals(List.of("their own"), done);
    }
}
