package com.dierks.homecraft.angel;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Nobody is ever left looking through something that isn't theirs. */
class AwayCameraTest {

    private static final UUID LILAH = new UUID(1, 1);
    private static final UUID DAD = new UUID(2, 2);

    /** Clients as they really are: a camera that is taken away without a word leaves its viewer stuck. */
    private static final class Clients implements AwayCamera.Client<String> {
        final List<String> said = new ArrayList<>();
        final Set<UUID> gone = new HashSet<>();
        final java.util.Map<UUID, String> looks = new java.util.HashMap<>();
        final Set<String> world = new HashSet<>(Set.of("a", "b", "c"));
        boolean breaks;
        boolean handBreaks;

        @Override
        public boolean here(UUID p) {
            return !gone.contains(p);
        }

        @Override
        public void look(UUID p, String camera) throws ReflectiveOperationException {
            if (breaks) {
                throw new NoSuchMethodException("another game");
            }
            said.add(camera == null ? "own" : camera);
            if (camera == null) {
                looks.remove(p);
            } else {
                assertTrue(world.contains(camera));
                looks.put(p, camera);
            }
        }

        @Override
        public void hand(UUID p, boolean shown) throws ReflectiveOperationException {
            if (handBreaks) {
                throw new NoSuchMethodException("another hand");
            }
            said.add(shown ? "hand" : "no hand");
        }

        @Override
        public void remove(String camera) {
            assertFalse(looks.containsValue(camera), "taken away under somebody's eyes: " + camera);
            world.remove(camera);
        }
    }

    private final Clients clients = new Clients();
    private final List<String> warned = new ArrayList<>();
    private final AwayCamera<String> away = new AwayCamera<>(clients, warned::add);

    private void ticks(int n) {
        for (int i = 0; i < n; i++) {
            away.tick();
        }
    }

    @Test
    void homeFirstAndTheCameraAfterwards() {
        assertTrue(away.go(LILAH, "a"));
        assertTrue(away.isAway(LILAH));
        ticks(50);
        assertTrue(away.home(LILAH));
        assertFalse(clients.looks.containsKey(LILAH));
        assertTrue(clients.world.contains("a"), "not in the same breath");
        ticks(AwayCamera.LINGER);
        assertFalse(clients.world.contains("a"));
        ticks(30);
        assertEquals(List.of("a", "no hand", "own", "hand", "own", "hand", "own", "hand"), clients.said, "told three times");
        assertTrue(away.idle());
        assertFalse(away.home(LILAH), "twice is nothing");
        assertFalse(away.home(DAD), "and so is somebody who never was away");
    }

    @Test
    void nobodyStaysAwayForLong() {
        away.go(LILAH, "a");
        ticks(AwayCamera.LONGEST);
        assertTrue(away.isAway(LILAH));
        assertEquals(List.of(LILAH), away.tick(), "brought home, whatever anybody forgot");
        assertFalse(clients.looks.containsKey(LILAH));
        ticks(AwayCamera.LINGER);
        assertFalse(clients.world.contains("a"));
    }

    @Test
    void awayAgainRightAfterIsNotPulledBack() {
        away.go(LILAH, "a");
        ticks(5);
        away.home(LILAH);
        ticks(2);
        away.go(LILAH, "b");
        ticks(30);
        assertEquals("b", clients.looks.get(LILAH), "the last word of the first time doesn't reach into the second");
        away.go(LILAH, "c");
        ticks(5);
        assertEquals(Set.of("c"), clients.world, "one camera each");
    }

    @Test
    void whoLeavesTakesNothingAlong() {
        away.go(LILAH, "a");
        away.go(DAD, "b");
        clients.gone.add(LILAH);
        clients.looks.remove(LILAH); // their client is closed
        away.left(LILAH);
        ticks(30);
        assertEquals(Set.of("b", "c"), clients.world);
        assertEquals("b", clients.looks.get(DAD));
        assertFalse(away.go(LILAH, "c"), "nor does anybody who isn't here go away");
        assertEquals(Set.of("b"), clients.world);
    }

    @Test
    void aStopBringsEverybodyHomeAtOnce() {
        away.go(LILAH, "a");
        away.go(DAD, "b");
        away.stop();
        assertTrue(clients.looks.isEmpty());
        assertEquals(Set.of("c"), clients.world);
        assertTrue(away.idle());
    }

    @Test
    void anotherVersionOfTheGameIsSaidOnceAndHurtsNobody() {
        clients.breaks = true;
        assertFalse(away.go(LILAH, "a"));
        assertFalse(away.works());
        assertFalse(away.isAway(LILAH));
        ticks(30);
        assertFalse(away.go(LILAH, "b"));
        assertEquals(Set.of("c"), clients.world);
        assertEquals(1, warned.size());
    }

    @Test
    void halfAWayIsNoWay() {
        clients.handBreaks = true;
        assertFalse(away.go(LILAH, "a"), "looked away, but the hand stayed");
        assertFalse(clients.looks.containsKey(LILAH), "so home again");
        ticks(30);
        assertFalse(clients.world.contains("a"));
        assertEquals(1, warned.size());
    }

    /** An emote draws somebody's own two arms before their own eyes: the game's hand doesn't come back with the eyes. */
    @Test
    void whoeverHasOtherArmsKeepsTheirHandAway() {
        Clients c = new Clients();
        AwayCamera<String> away = new AwayCamera<>(c, w -> {
        });
        Set<UUID> other = new HashSet<>(Set.of(LILAH));
        away.handless(other::contains);
        away.go(LILAH, "a");
        c.said.clear();
        away.home(LILAH);
        assertEquals(List.of("own", "no hand"), c.said);
        other.clear();
        for (int i = 0; i < 30; i++) {
            away.tick();
        }
        assertEquals("hand", c.said.getLast(), "and when that is over it is there");
    }
}
