package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TAB's API found by reflection: as its jars spell it, as its wiki does, and as neither. */
class TabTagsTest {

    private static final UUID DAD = UUID.nameUUIDFromBytes("dad".getBytes());
    private static final Set<UUID> HIDDEN = new HashSet<>();
    private static boolean loaded;
    private static RuntimeException trouble;

    public record Who(UUID id) {
    }

    public interface Jar {
        void hideNameTag(Who w);

        void showNameTag(Who w);

        boolean hasHiddenNameTag(Who w);
    }

    public interface Wiki {
        void hideNametag(Who w);

        void showNametag(Who w);

        boolean hasHiddenNametag(Who w);
    }

    /** What both do (not public, as TAB's own class needn't be: the methods are the interface's). */
    private static final class Tags implements Jar, Wiki {
        @Override
        public void hideNameTag(Who w) {
            if (trouble != null) {
                throw trouble;
            }
            HIDDEN.add(w.id());
        }

        @Override
        public void showNameTag(Who w) {
            if (trouble != null) {
                throw trouble;
            }
            HIDDEN.remove(w.id());
        }

        @Override
        public boolean hasHiddenNameTag(Who w) {
            return HIDDEN.contains(w.id());
        }

        @Override
        public void hideNametag(Who w) {
            hideNameTag(w);
        }

        @Override
        public void showNametag(Who w) {
            showNameTag(w);
        }

        @Override
        public boolean hasHiddenNametag(Who w) {
            return hasHiddenNameTag(w);
        }
    }

    public static class JarApi {
        public static JarApi getInstance() {
            return new JarApi();
        }

        public Who getPlayer(UUID id) {
            return loaded ? new Who(id) : null;
        }

        public Jar getNameTagManager() {
            return new Tags();
        }
    }

    public static class WikiApi {
        public static WikiApi getInstance() {
            return new WikiApi();
        }

        public Who getPlayer(UUID id) {
            return new Who(id);
        }

        public Wiki getNameTagManager() {
            return new Tags();
        }
    }

    /** Its name tags are switched off in its config. */
    public static class NoTags extends JarApi {
        public static NoTags getInstance() {
            return new NoTags();
        }

        @Override
        public Jar getNameTagManager() {
            return null;
        }
    }

    private final List<String> warned = new ArrayList<>();

    @BeforeEach
    void fresh() {
        HIDDEN.clear();
        loaded = true;
        trouble = null;
    }

    private TabTags over(Class<?> api) {
        return new TabTags(() -> api, warned::add);
    }

    @Test
    void bothSpellingsWork() {
        for (Class<?> api : List.of(JarApi.class, WikiApi.class)) {
            TabTags t = over(api);
            assertEquals(false, t.hidden(DAD));
            assertTrue(t.hide(DAD));
            assertEquals(Set.of(DAD), HIDDEN, api.getSimpleName());
            assertEquals(true, t.hidden(DAD));
            assertTrue(t.show(DAD));
            assertEquals(Set.of(), HIDDEN);
        }
        assertEquals(List.of(), warned);
    }

    @Test
    void somebodyItDoesntKnowYetIsAskedAboutAgain() {
        loaded = false;
        TabTags t = over(JarApi.class);
        assertNull(t.hidden(DAD));
        assertFalse(t.hide(DAD));
        assertTrue(t.show(DAD), "gone from TAB: nothing of theirs is hidden");
        assertNull(over(NoTags.class).hidden(DAD));
    }

    @Test
    void anotherApiOrNoneChangesNothingAndSaysSoOnce() {
        TabTags none = over(null);
        assertNull(none.hidden(DAD));
        assertFalse(none.hide(DAD));
        assertEquals(List.of(), warned, "no TAB is no trouble");
        TabTags other = over(String.class);
        for (int i = 0; i < 3; i++) {
            assertNull(other.hidden(DAD));
            assertFalse(other.hide(DAD));
        }
        assertEquals(1, warned.size(), warned.toString());
    }

    @Test
    void oneThatThrowsIsAskedAgain() {
        TabTags t = over(JarApi.class);
        trouble = new IllegalStateException("reloading");
        assertFalse(t.hide(DAD));
        assertFalse(t.show(DAD));
        assertEquals(List.of(), warned, "it says so while it reloads: no line");
        trouble = new UnsupportedOperationException("?");
        assertFalse(t.hide(DAD));
        assertEquals(1, warned.size());
        trouble = null;
        assertTrue(t.hide(DAD));
    }
}
