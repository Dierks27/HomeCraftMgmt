package com.dierks.homecraft.angel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Whose eyes are away from their head, and the one way home. A client can be told to look through another entity; the
 * server's own player is never told, so nothing about them is changed: not their place, their game mode or their things.
 *
 * <p><b>The rule that matters:</b> a client whose camera entity goes away without a word keeps the picture it had, for good.
 * So the eyes are always sent home first, and the entity goes {@link #LINGER} ticks later; the word is sent twice more in
 * case it met something else on its way; and whoever is away longer than {@link #LONGEST} is brought home whatever anybody
 * else thinks. This has a clock of its own for that ({@link #tick}).
 *
 * <p>If a word can't be sent (another version of the game), it is said once, {@link #works} is false from then on, and
 * nobody's eyes go anywhere. No server in here: {@code E} is its entity, {@link Client} what is sent.
 */
public final class AwayCamera<E> {

    /** What reaches a player's client. */
    interface Client<E> {
        /** Whether they are here and may be sent anything (a spectator's camera is the game's own business). */
        boolean here(UUID player);

        /** Look through {@code camera}; null: through their own eyes. */
        void look(UUID player, E camera) throws ReflectiveOperationException;

        /** Their own hand in the picture, or not. */
        void hand(UUID player, boolean shown) throws ReflectiveOperationException;

        /** Take the camera entity out of the world. */
        void remove(E camera);
    }

    /** The camera entity goes this many ticks after the eyes went home. */
    static final int LINGER = 3;
    /** Nobody is away longer than this (ticks): 8 seconds. */
    static final int LONGEST = 160;
    /** Ticks after coming home when the word is sent again. */
    static final int[] AGAIN = {1, 20};

    private static final class Away<E> {
        final E camera;
        int ticks;

        Away(E camera) {
            this.camera = camera;
        }
    }

    private static final class Left<E> {
        final E camera;
        int ticks;

        Left(E camera) {
            this.camera = camera;
        }
    }

    private final Client<E> client;
    private final Consumer<String> warn;
    private final Map<UUID, Away<E>> away = new HashMap<>();
    /** Who came home a moment ago, and for how many ticks. */
    private final Map<UUID, Integer> back = new HashMap<>();
    private final List<Left<E>> leaving = new ArrayList<>();
    private boolean broken;
    /** Whose own hand stays out of the picture though their eyes are at home. */
    private Predicate<UUID> handless = p -> false;

    AwayCamera(Client<E> client, Consumer<String> warn) {
        this.client = client;
        this.warn = warn;
    }

    /** Whoever this names has no hand of their own in the picture at home either: something else is drawn there (an emote). */
    public void handless(Predicate<UUID> who) {
        handless = who;
    }

    /** Whether eyes can be sent away on this server. */
    public boolean works() {
        return !broken;
    }

    public boolean isAway(UUID p) {
        return away.containsKey(p);
    }

    Collection<UUID> who() {
        return List.copyOf(away.keySet());
    }

    /**
     * {@code p}'s eyes go to {@code camera}, which this looks after from now on. @return whether they did; if not, the
     * camera is gone again and nothing has happened to them
     */
    public boolean go(UUID p, E camera) {
        home(p);
        back.remove(p);
        if (broken || !client.here(p)) {
            client.remove(camera);
            return false;
        }
        away.put(p, new Away<>(camera));
        try {
            client.look(p, camera);
            client.hand(p, false);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
            home(p);
            return false;
        }
    }

    /** {@code p} sees through their own eyes. As often as you like, and for anybody. @return whether they were away */
    public boolean home(UUID p) {
        Away<E> a = away.remove(p);
        if (a == null) {
            return false;
        }
        word(p);
        back.put(p, 0);
        leaving.add(new Left<>(a.camera));
        return true;
    }

    /** They left the server: there is nobody to tell. */
    void left(UUID p) {
        Away<E> a = away.remove(p);
        back.remove(p);
        if (a != null) {
            client.remove(a.camera);
        }
    }

    /** The plugin stops: everybody home, now, and nothing is left behind. */
    void stop() {
        who().forEach(this::home);
        for (Left<E> l : leaving) {
            client.remove(l.camera); // after the word, which the client reads first
        }
        leaving.clear();
        back.clear();
    }

    /** Whether there is anything to do. */
    boolean idle() {
        return away.isEmpty() && back.isEmpty() && leaving.isEmpty();
    }

    /** Every tick. @return who was brought home because they were away too long */
    List<UUID> tick() {
        List<UUID> late = new ArrayList<>();
        for (Map.Entry<UUID, Away<E>> e : away.entrySet()) {
            if (++e.getValue().ticks > LONGEST) {
                late.add(e.getKey());
            }
        }
        for (Iterator<Map.Entry<UUID, Integer>> it = back.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            int t = e.getValue() + 1;
            e.setValue(t);
            for (int again : AGAIN) {
                if (t == again) {
                    word(e.getKey());
                }
            }
            if (t >= AGAIN[AGAIN.length - 1]) {
                it.remove();
            }
        }
        for (Iterator<Left<E>> it = leaving.iterator(); it.hasNext(); ) {
            Left<E> l = it.next();
            if (++l.ticks >= LINGER) {
                client.remove(l.camera);
                it.remove();
            }
        }
        late.forEach(this::home);
        return late;
    }

    /** Tell a client that its eyes and its hand are its own. */
    private void word(UUID p) {
        if (!client.here(p)) {
            return;
        }
        try {
            client.look(p, null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
        }
        try {
            client.hand(p, !handless.test(p));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
        }
    }

    private void broken(Throwable e) {
        if (!broken) {
            broken = true;
            warn.accept("Snow angels and emotes: this server can't show anybody themselves from outside (" + e + "): they see it"
                    + " from their own eyes");
        }
    }
}
