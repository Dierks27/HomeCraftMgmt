package com.dierks.homecraft.games.hideout;

import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What a round has done to each player, and how it is given back (pure but for the players it hands on). One list, one
 * order, for every way out of a round; twice is once, and a step that fails never keeps the next from being done.
 */
final class OutBack {

    /** The things to give back, in the order they are. */
    enum What {
        EYES, SIGHT, BORDER, PETS, NAME, MAPS
    }

    private final Map<UUID, Map<What, Consumer<Player>>> book = new HashMap<>();
    private final Consumer<Throwable> trouble;

    OutBack(Consumer<Throwable> trouble) {
        this.trouble = trouble;
    }

    /** {@code undo} gives {@code what} back to {@code id} (its player may be gone: {@code null}). The first one counts. */
    void owe(UUID id, What what, Consumer<Player> undo) {
        book.computeIfAbsent(id, k -> new EnumMap<>(What.class)).putIfAbsent(what, undo);
    }

    /** Everything back to {@code id}. */
    void release(UUID id, Player p) {
        Map<What, Consumer<Player>> mine = book.remove(id);
        if (mine == null) {
            return;
        }
        for (Consumer<Player> undo : mine.values()) {
            try {
                undo.accept(p);
            } catch (RuntimeException | LinkageError e) {
                trouble.accept(e);
            }
        }
    }

    /** Everything back to everybody. */
    void all(Function<UUID, Player> online) {
        for (UUID id : List.copyOf(book.keySet())) {
            release(id, online.apply(id));
        }
    }

    Set<UUID> owed() {
        return Set.copyOf(book.keySet());
    }
}
