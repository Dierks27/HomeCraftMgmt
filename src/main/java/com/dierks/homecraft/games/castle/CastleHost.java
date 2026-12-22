package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Everything {@link CastleService} needs from the running server, in one place (the playroom's {@code LavaHost}, for the
 * castle), so its building life and its open door run for real in tests with a fake clock, world and visitors. The live
 * host is {@link LiveCastleHost}. Nothing here is asked off the main thread, and nothing throws on purpose but the
 * claim's reads and writes.
 */
public interface CastleHost {

    /** Now (epoch ms): the plugin's clock. */
    long now();

    /** A monotonic clock for the build's time budget. */
    long nanoTime();

    /** Work out something pure (the plan: about a fifth of a second) off the main thread; the tests do it at once. */
    default <T> CompletableFuture<T> offThread(Supplier<T> work) {
        CompletableFuture<T> f = new CompletableFuture<>();
        try {
            f.complete(work.get());
        } catch (RuntimeException e) {
            f.completeExceptionally(e);
        }
        return f;
    }

    Logger logger();

    /** The live {@code games.castle} settings. */
    CastleSettings settings();

    /** The world the castle is in ({@code games.fresh.world}, or the first Games world), or {@code ""}. */
    String worldName();

    /** The world by name, or {@code null} when it isn't loaded. */
    WorldPort world(String name);

    /** The castle's claim ({@code gen.castle.claim}), or {@code null}. Throws when it can't be read. */
    String claim() throws Exception;

    /** Record the castle's claim. Throws when it can't be written. */
    void claim(String value) throws Exception;

    /** Why the box can't stand in {@code world} ({@link CastleRegions#problems}); empty when it can. */
    List<String> regionProblems(Box box, String world);

    /** Everyone online, with where their feet are and which world session they are in. */
    List<Person> people();

    boolean anyoneOnline();

    /** Paper's average tick time, in milliseconds. */
    double mspt();

    /** Move someone who isn't visiting out of the box: the safe spot, or the spawn. */
    void toSafety(UUID player, String world);

    /** A visit is over: back to the Clubhouse if they came from it, else home with their things. */
    void sendBack(UUID player);

    void tell(UUID player, String line);
}
