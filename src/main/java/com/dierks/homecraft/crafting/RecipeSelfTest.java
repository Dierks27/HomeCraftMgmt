package com.dierks.homecraft.crafting;

import com.dierks.homecraft.HomeCraftManagement;

import java.util.function.Supplier;
import java.util.logging.Filter;
import java.util.logging.Logger;

/**
 * Start-up self-test for the recipes on the live API, on the pattern of {@code mini.ItemSelfTest}: every owner builds
 * its recipes a second time and each must come out with a print equal to the first ({@link RecipeLedger#rehearse}).
 *
 * <p>The ledger leaves a recipe alone at {@code /hcm reload} only while that holds. A recipe whose result or
 * ingredient carries something made new at each build (a head's random profile id, a random modifier id) is taken off
 * and put on again at every reload, the server sends every player its recipes each time, and a client with JEI starts
 * JEI over at each one. That is how the owner's game froze for 45 seconds. Only real items show it, and no unit test
 * has a server to build them on, so it is checked here, where they are real, and said as a WARN at every start-up
 * rather than found at a reload. Nothing is put on the server or taken off it, and no player is sent anything.
 */
public final class RecipeSelfTest {

    /** How many recipes a failed check names. */
    static final int NAMED = 12;

    private RecipeSelfTest() {
    }

    /** After every owner has registered its recipes (the Kitchen last, once the pack is known). */
    public static void run(HomeCraftManagement plugin) {
        Logger log = plugin.getLogger();
        try {
            // quietly: the owners said what they had to say at the first build
            RecipeLedger.Rehearsal found = quietly(log, () -> plugin.recipes().rehearse(() -> again(plugin)));
            if (found.clean()) {
                log.info("Self-test: " + found.line(NAMED));
            } else {
                log.warning("Self-test FAILED: " + found.line(NAMED) + " Report this with the server version.");
            }
        } catch (Throwable t) {
            log.warning("Self-test: the recipes could not be built a second time: " + t);
        }
    }

    /**
     * Every owner of recipes asks for them again, as {@code HomeCraftManagement#reloadAll} has them do, without the
     * rest of a reload. An owner missing here is named by the check ({@link RecipeLedger.Rehearsal#notAsked}).
     */
    private static void again(HomeCraftManagement plugin) {
        plugin.recipeManager().registerRecipes();
        if (plugin.kitchen() != null) {
            plugin.kitchen().start();
        }
        if (plugin.wand() != null) {
            plugin.wand().recipeAgain();
        }
        if (plugin.golems() != null) {
            plugin.golems().recipeAgain();
        }
        if (plugin.unicorns() != null) {
            plugin.unicorns().registerRecipe();
        }
    }

    /**
     * Run {@code work} with nothing this thread logs through {@code log} written (pure but for the logger). Other
     * threads' lines are written as ever, and the logger's own filter is put back afterwards, whatever happens.
     */
    static <T> T quietly(Logger log, Supplier<T> work) {
        Filter before = log.getFilter();
        Thread me = Thread.currentThread();
        log.setFilter(record -> Thread.currentThread() != me && (before == null || before.isLoggable(record)));
        try {
            return work.get();
        } finally {
            log.setFilter(before);
        }
    }
}
