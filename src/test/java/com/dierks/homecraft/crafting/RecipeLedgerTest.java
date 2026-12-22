package com.dierks.homecraft.crafting;

import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The recipe ledger: HCM's recipes are put on the server in as few steps as it allows, and a reload that changes none
 * touches it not at all.
 *
 * <p>A real client restarted JEI 192 times in 45 seconds after {@code /hcm reload}: the reload took all 94 recipes off
 * and put them back one at a time, and Paper sends every player the recipes at each one. The server here is a fake that
 * counts those sends ({@link Fake#sends}), in both of Paper's shapes: 26.3 (many recipes in one step) and 26.2 (one at a
 * time).
 */
class RecipeLedgerTest {

    /** A recipe as the fake server holds it. */
    private record Rec(NamespacedKey key, String body) {
    }

    /** A server that counts what a real one sends. */
    private static final class Fake implements RecipeLedger.Server<Rec> {
        final Map<NamespacedKey, Rec> on = new LinkedHashMap<>();
        final List<String> calls = new ArrayList<>();
        /** Bodies it will not take. */
        final Set<String> bad = new HashSet<>();
        boolean bulk;
        boolean stopping;
        /** How many times it took stock of its recipes and sent them to every player. */
        int sends;
        /** Whether a recipe went on that it has not taken stock of (a bulk call that stopped part-way). */
        boolean loose;
        /** How many times it was asked whether a recipe is there. */
        int looks;

        Fake(boolean bulk) {
            this.bulk = bulk;
        }

        private void put(Rec r) {
            if (bad.contains(r.body())) {
                throw new IllegalArgumentException("bad recipe " + r.key().getKey());
            }
            if (on.containsKey(r.key())) {
                throw new IllegalStateException("Duplicate recipe ignored with ID " + r.key());
            }
            on.put(r.key(), r);
            loose = true;
        }

        private void stock() {
            sends++;
            loose = false;
        }

        @Override
        public boolean present(NamespacedKey key) {
            looks++;
            return on.containsKey(key);
        }

        @Override
        public boolean add(Rec recipe) {
            calls.add("add " + recipe.key().getKey());
            boolean was = loose;
            try {
                put(recipe);
            } catch (RuntimeException e) {
                loose = was;
                throw e;
            }
            stock();
            return true;
        }

        @Override
        public boolean remove(NamespacedKey key) {
            calls.add("remove " + key.getKey());
            if (on.remove(key) == null) {
                return false;
            }
            stock();
            return true;
        }

        @Override
        public boolean bulk() {
            return bulk;
        }

        @Override
        public void addAll(List<Rec> recipes) {
            assertTrue(bulk, "only asked of a server that has it");
            calls.add("addAll " + recipes.size());
            for (Rec r : recipes) {
                put(r); // a throw leaves the ones before it on, not taken stock of: as Paper 26.3 does
            }
            stock();
        }

        @Override
        public void removeAll(List<NamespacedKey> keys) {
            assertTrue(bulk, "only asked of a server that has it");
            calls.add("removeAll " + keys.size());
            boolean any = false;
            for (NamespacedKey key : keys) {
                any |= on.remove(key) != null;
            }
            if (any) {
                stock();
            }
        }

        @Override
        public boolean stopping() {
            return stopping;
        }
    }

    private static NamespacedKey key(String name) {
        return new NamespacedKey("homecraftmanagement", name);
    }

    /** {@code n} recipes named {@code prefix0..}, each with body {@code body}. */
    private static Map<NamespacedKey, RecipeLedger.Want<Rec>> wants(String prefix, int n, String body) {
        Map<NamespacedKey, RecipeLedger.Want<Rec>> out = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            NamespacedKey key = key(prefix + i);
            out.put(key, new RecipeLedger.Want<>(body, new Rec(key, body)));
        }
        return out;
    }

    private static void change(Map<NamespacedKey, RecipeLedger.Want<Rec>> wants, String name, String body) {
        wants.put(key(name), new RecipeLedger.Want<>(body, new Rec(key(name), body)));
    }

    // ---- the storm -----------------------------------------------------------------------------------------------------

    @Test
    void aReloadThatChangesNothingSendsNothing() {
        for (boolean bulk : new boolean[]{true, false}) {
            Fake server = new Fake(bulk);
            RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
            ledger.sync("kitchen", wants("food_", 94, "v1"), null);
            assertEquals(94, server.on.size());
            int sends = server.sends;
            int calls = server.calls.size();
            List<RecipeLedger.Outcome> seen = new ArrayList<>();
            // /hcm reload, nothing edited: the same 94 recipes built again
            RecipeLedger.Summary done = ledger.batch(() -> ledger.sync("kitchen", wants("food_", 94, "v1"), seen::add));
            assertEquals(sends, server.sends, "no player is sent the recipes again (bulk " + bulk + ")");
            assertEquals(calls, server.calls.size(), "the server is not touched at all");
            assertFalse(done.changed());
            assertEquals(new RecipeLedger.Summary(0, 0, 94, 0, 0), done);
            assertTrue(done.line().contains("all 94 left as they were"), done.line());
            assertEquals(1, seen.size(), "the owner is still told");
            assertFalse(seen.getFirst().changed());
            assertEquals(94, seen.getFirst().held().size());
            assertEquals(94, seen.getFirst().kept());
        }
    }

    @Test
    void theFirstRegistrationIsOneStepWhereTheServerCan() {
        Fake paper263 = new Fake(true);
        new RecipeLedger<>(paper263).sync("kitchen", wants("food_", 61, "v1"), null);
        assertEquals(List.of("addAll 61"), paper263.calls);
        assertEquals(1, paper263.sends, "61 recipes, the players sent them once");

        Fake paper262 = new Fake(false);
        new RecipeLedger<>(paper262).sync("kitchen", wants("food_", 61, "v1"), null);
        assertEquals(61, paper262.calls.size(), "26.2 has no way to add many at once: one call each");
        assertEquals(61, paper262.on.size());
    }

    @Test
    void oneChangedRecipeIsOneOffAndOneOn() {
        for (boolean bulk : new boolean[]{true, false}) {
            Fake server = new Fake(bulk);
            RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
            ledger.sync("kitchen", wants("food_", 94, "v1"), null);
            server.calls.clear();
            int sends = server.sends;
            Map<NamespacedKey, RecipeLedger.Want<Rec>> now = wants("food_", 94, "v1");
            change(now, "food_40", "v2");
            List<RecipeLedger.Outcome> seen = new ArrayList<>();
            ledger.sync("kitchen", now, seen::add);
            assertEquals(List.of("remove food_40", "add food_40"), server.calls, "only the changed one (bulk " + bulk + ")");
            assertEquals(sends + 2, server.sends, "where the old reload sent 188");
            assertEquals("v2", server.on.get(key("food_40")).body());
            assertEquals(List.of(key("food_40")), seen.getFirst().added());
            assertEquals(List.of(), seen.getFirst().removed());
            assertEquals(93, seen.getFirst().kept());
            assertEquals(94, seen.getFirst().held().size());
            assertEquals(key("food_40"), seen.getFirst().held().get(40), "held in the order asked");
        }
    }

    @Test
    void manyChangedRecipesAreTwoStepsWhereTheServerCan() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 61, "plain"), null);
        server.calls.clear();
        int sends = server.sends;
        // kitchen.book_pictures switched on: every Kitchen recipe changes
        RecipeLedger.Summary done = ledger.batch(() -> ledger.sync("kitchen", wants("food_", 61, "pictured"), null));
        assertEquals(List.of("removeAll 61", "addAll 61"), server.calls);
        assertEquals(sends + 2, server.sends);
        assertEquals(new RecipeLedger.Summary(61, 0, 0, 0, 2), done);
        assertTrue(done.changed());
        assertTrue(done.line().contains("61 put on the server") && done.line().contains("in 2 steps"), done.line());
    }

    @Test
    void aRecipeNoLongerWantedIsOnlyTakenOff() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 10, "v1"), null);
        server.calls.clear();
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", wants("food_", 9, "v1"), seen::add); // food_9 switched off
        assertEquals(List.of("remove food_9"), server.calls);
        assertFalse(server.on.containsKey(key("food_9")));
        assertEquals(List.of(key("food_9")), seen.getFirst().removed());
        assertEquals(List.of(), seen.getFirst().added());
        assertTrue(seen.getFirst().changed());
    }

    @Test
    void recipesTheServerLostArePutBack() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 94, "v1"), null);
        server.on.clear(); // vanilla's /reload: every plugin's recipes are gone
        server.calls.clear();
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", wants("food_", 94, "v1"), seen::add);
        assertEquals(List.of("addAll 94"), server.calls, "nothing to take off, all of them on in one step");
        assertEquals(94, server.on.size());
        assertEquals(94, seen.getFirst().added().size());
    }

    @Test
    void aLeftoverUnderOurKeyIsTakenOffFirst() {
        Fake server = new Fake(true);
        server.on.put(key("food_0"), new Rec(key("food_0"), "from an earlier life"));
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", wants("food_", 3, "v1"), seen::add);
        assertEquals(List.of("remove food_0", "addAll 3"), server.calls, "a key can't be added twice");
        assertEquals("v1", server.on.get(key("food_0")).body());
        assertEquals(Map.of(), seen.getFirst().failed());
    }

    // ---- several owners ------------------------------------------------------------------------------------------------

    @Test
    void theOwnersOfOneReloadAreCarriedOutTogether() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("blocks", wants("block_", 32, "v1"), null);
        ledger.sync("kitchen", wants("food_", 61, "v1"), null);
        ledger.sync("golem brush", wants("brush_", 1, "v1"), null);
        assertEquals(94, server.on.size());
        server.calls.clear();
        int sends = server.sends;
        Map<String, RecipeLedger.Outcome> seen = new LinkedHashMap<>();
        List<String> order = new ArrayList<>();
        RecipeLedger.Summary done = ledger.batch(() -> {
            ledger.sync("blocks", wants("block_", 32, "v2"), o -> {
                seen.put("blocks", o);
                order.add("blocks told, " + server.calls.size() + " calls made");
            });
            order.add("kitchen asks, " + server.calls.size() + " calls made");
            ledger.sync("kitchen", wants("food_", 61, "v2"), o -> seen.put("kitchen", o));
            ledger.sync("golem brush", wants("brush_", 1, "v1"), o -> seen.put("brush", o));
        });
        assertEquals(List.of("removeAll 93", "addAll 93"), server.calls, "one step off and one on, for all of them");
        assertEquals(sends + 2, server.sends);
        assertEquals(List.of("kitchen asks, 0 calls made", "blocks told, 2 calls made"), order,
                "nothing touches the server until the batch ends, and each owner is told after");
        assertEquals(32, seen.get("blocks").added().size());
        assertEquals(61, seen.get("kitchen").added().size());
        assertFalse(seen.get("brush").changed());
        assertEquals(new RecipeLedger.Summary(93, 0, 1, 0, 2), done);
        assertEquals(32, ledger.held("blocks").size());
        assertEquals(List.of(key("brush_0")), ledger.held("golem brush"));
        assertEquals(List.of(), ledger.held("nobody"));
    }

    @Test
    void askedTwiceInOneBatchTheLaterWishCounts() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        List<String> told = new ArrayList<>();
        ledger.batch(() -> {
            ledger.sync("kitchen", wants("food_", 5, "plain"), o -> told.add("first"));
            ledger.sync("kitchen", wants("food_", 5, "pictured"), o -> told.add("second"));
        });
        assertEquals(List.of("addAll 5"), server.calls, "registered once, in its final form");
        assertEquals("pictured", server.on.get(key("food_0")).body());
        assertEquals(List.of("second"), told);
    }

    // ---- a recipe the server will not take ----------------------------------------------------------------------------

    @Test
    void oneBadRecipeDoesNotCostAStepForEachOfTheOthers() {
        Fake server = new Fake(true);
        server.bad.add("broken");
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> now = wants("food_", 94, "v1");
        change(now, "food_40", "broken");
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        RecipeLedger.Summary done = ledger.batch(() -> ledger.sync("kitchen", now, seen::add));
        assertEquals(93, server.on.size(), "every other recipe is on");
        assertFalse(server.loose, "and the server has taken stock of them all");
        assertEquals(List.of("addAll 94", "add food_40", "addAll 53"), server.calls,
                "taken up again after the bad one, not one by one");
        assertEquals(1, server.sends);
        assertEquals(Set.of(key("food_40")), seen.getFirst().failed().keySet());
        assertTrue(seen.getFirst().failed().get(key("food_40")).contains("bad recipe food_40"), "with the server's why");
        assertEquals(93, seen.getFirst().held().size());
        assertFalse(seen.getFirst().held().contains(key("food_40")));
        assertEquals(new RecipeLedger.Summary(93, 0, 0, 1, 1), done);

        // the next reload: the bad one has not changed, so it is not tried again and nothing is sent
        server.calls.clear();
        List<RecipeLedger.Outcome> again = new ArrayList<>();
        Map<NamespacedKey, RecipeLedger.Want<Rec>> same = wants("food_", 94, "v1");
        change(same, "food_40", "broken");
        RecipeLedger.Summary second = ledger.batch(() -> ledger.sync("kitchen", same, again::add));
        assertEquals(List.of(), server.calls);
        assertFalse(second.changed());
        assertEquals(1, second.failed());
        assertTrue(second.line().contains("not tried again"), second.line());
        assertEquals(Set.of(key("food_40")), again.getFirst().failed().keySet(), "the owner still hears it is not on");

        // the admin mends it: tried again
        server.calls.clear();
        Map<NamespacedKey, RecipeLedger.Want<Rec>> mended = wants("food_", 94, "v1");
        ledger.sync("kitchen", mended, null);
        assertEquals(List.of("add food_40"), server.calls);
        assertEquals(94, server.on.size());
    }

    @Test
    void aBadRecipeAtTheEndStillLeavesTheServerInOrder() {
        Fake server = new Fake(true);
        server.bad.add("broken");
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> now = wants("food_", 5, "v1");
        change(now, "food_4", "broken");
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", now, seen::add);
        assertEquals(4, server.on.size());
        assertFalse(server.loose, "the four that went on before the bulk call stopped are taken stock of");
        assertEquals(List.of("addAll 5", "add food_4", "remove food_3", "add food_3"), server.calls);
        assertEquals(Set.of(key("food_4")), seen.getFirst().failed().keySet());
        assertEquals(4, seen.getFirst().held().size());
    }

    @Test
    void twoBadRecipes() {
        Fake server = new Fake(true);
        server.bad.add("broken");
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> now = wants("food_", 20, "v1");
        change(now, "food_0", "broken");
        change(now, "food_10", "broken");
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", now, seen::add);
        assertEquals(18, server.on.size());
        assertFalse(server.loose);
        assertEquals(Set.of(key("food_0"), key("food_10")), seen.getFirst().failed().keySet());
        assertTrue(server.sends <= 3, "a step or two for each bad one, never one for each good one: " + server.calls);
    }

    @Test
    void withoutBulkABadRecipeIsJustSkipped() {
        Fake server = new Fake(false);
        server.bad.add("broken");
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> now = wants("food_", 5, "v1");
        change(now, "food_2", "broken");
        List<RecipeLedger.Outcome> seen = new ArrayList<>();
        ledger.sync("kitchen", now, seen::add);
        assertEquals(4, server.on.size());
        assertEquals(5, server.calls.size());
        assertEquals(Set.of(key("food_2")), seen.getFirst().failed().keySet());
    }

    // ---- letting go ----------------------------------------------------------------------------------------------------

    @Test
    void releasedInOneStep() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 61, "v1"), null);
        ledger.sync("blocks", wants("block_", 32, "v1"), null);
        server.calls.clear();
        ledger.release("kitchen");
        assertEquals(List.of("removeAll 61"), server.calls);
        assertEquals(32, server.on.size(), "another owner's stay");
        assertEquals(List.of(), ledger.held("kitchen"));
        // and back again: all of them are new
        server.calls.clear();
        ledger.sync("kitchen", wants("food_", 61, "v1"), null);
        assertEquals(List.of("addAll 61"), server.calls);
    }

    @Test
    void releasedInsideABatchTheRecipesStillGo() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("golem brush", wants("brush_", 1, "v1"), null);
        // /hcm reload with golem.enabled switched off
        ledger.batch(() -> ledger.release("golem brush"));
        assertEquals(0, server.on.size());
    }

    @Test
    void whileTheServerStopsNothingIsTakenOff() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 61, "v1"), null);
        server.calls.clear();
        int sends = server.sends;
        server.stopping = true;
        ledger.release("kitchen");
        assertEquals(List.of(), server.calls, "they go with the server");
        assertEquals(sends, server.sends, "and no player is sent the recipes on their way out");
        assertEquals(List.of(), ledger.held("kitchen"));
    }

    @Test
    void anEmptyBatchDoesNothing() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        RecipeLedger.Summary done = ledger.batch(() -> {
        });
        assertEquals(RecipeLedger.Summary.NONE, done);
        assertEquals(List.of(), server.calls);
    }

    // ---- the rehearsal: does every recipe build the same twice? ------------------------------------------------------

    /** Recipes whose print is made new at each build, as an item with a random id in it is. */
    private static Map<NamespacedKey, RecipeLedger.Want<Rec>> unsteadyWants(String prefix, int n) {
        Map<NamespacedKey, RecipeLedger.Want<Rec>> out = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            NamespacedKey key = key(prefix + i);
            out.put(key, new RecipeLedger.Want<>(List.of("head", java.util.UUID.randomUUID()), new Rec(key, "head")));
        }
        return out;
    }

    @Test
    void aRehearsalOfSteadyRecipesIsCleanAndTouchesNothing() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("blocks", wants("block_", 32, "v1"), null);
        ledger.sync("kitchen", wants("food_", 61, "v1"), null);
        ledger.sync("golem brush", wants("brush_", 1, "v1"), null);
        int sends = server.sends;
        int calls = server.calls.size();
        int looks = server.looks;
        List<RecipeLedger.Outcome> told = new ArrayList<>();
        RecipeLedger.Rehearsal found = ledger.rehearse(() -> {
            ledger.sync("blocks", wants("block_", 32, "v1"), told::add);
            ledger.sync("kitchen", wants("food_", 61, "v1"), told::add);
            ledger.sync("golem brush", wants("brush_", 1, "v1"), told::add);
        });
        assertTrue(found.clean());
        assertEquals(new RecipeLedger.Rehearsal(List.of(), 94, List.of()), found);
        assertTrue(found.line(12).startsWith("all 94 recipes build the same twice"), found.line(12));
        assertEquals(sends, server.sends, "no player is sent anything");
        assertEquals(calls, server.calls.size(), "the server is not touched");
        assertEquals(looks, server.looks, "nor asked");
        assertTrue(told.isEmpty(), "no owner hears an outcome: nothing was carried out");
        // and the ledger is as it was: the reload after it still leaves everything alone, and still sees a change
        assertEquals(new RecipeLedger.Summary(0, 0, 94, 0, 0), ledger.batch(() -> {
            ledger.sync("blocks", wants("block_", 32, "v1"), null);
            ledger.sync("kitchen", wants("food_", 61, "v1"), null);
            ledger.sync("golem brush", wants("brush_", 1, "v1"), null);
        }));
        Map<NamespacedKey, RecipeLedger.Want<Rec>> edited = wants("food_", 61, "v1");
        change(edited, "food_7", "v2");
        assertEquals(new RecipeLedger.Summary(1, 0, 60, 0, 2), ledger.batch(() -> ledger.sync("kitchen", edited, null)));
    }

    @Test
    void aRecipeThatBuildsDifferentlyEachTimeIsNamed() {
        for (boolean bulk : new boolean[]{true, false}) {
            Fake server = new Fake(bulk);
            RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
            ledger.batch(() -> {
                ledger.sync("blocks", unsteadyWants("pc_", 3), null);
                ledger.sync("kitchen", wants("food_", 61, "v1"), null);
            });
            int sends = server.sends;
            RecipeLedger.Rehearsal found = ledger.rehearse(() -> {
                ledger.sync("blocks", unsteadyWants("pc_", 3), null);
                ledger.sync("kitchen", wants("food_", 61, "v1"), null);
            });
            assertFalse(found.clean());
            assertEquals(List.of(key("pc_0"), key("pc_1"), key("pc_2")), found.unsteady());
            assertEquals(61, found.steady());
            assertEquals(sends, server.sends, "finding out cost nothing");
            String line = found.line(2);
            assertTrue(line.startsWith("3 of 64 recipes do not build the same twice (pc_0, pc_1, and 1 more)"), line);
            assertTrue(line.contains("Every /hcm reload takes these off the server and puts them on again"), line);
            // what the rehearsal foretells: the reload that changes nothing does send them, every time
            for (int reload = 0; reload < 2; reload++) {
                int before = server.sends;
                RecipeLedger.Summary done = ledger.batch(() -> {
                    ledger.sync("blocks", unsteadyWants("pc_", 3), null);
                    ledger.sync("kitchen", wants("food_", 61, "v1"), null);
                });
                assertEquals(new RecipeLedger.Summary(3, 0, 61, 0, bulk ? 2 : 6), done);
                assertEquals(bulk ? 2 : 6, server.sends - before, "the storm, for exactly the recipes it named");
            }
        }
    }

    @Test
    void aRecipeWantedOneTimeAndNotTheOtherIsNamed() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("kitchen", wants("food_", 3, "v1"), null);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> other = wants("food_", 2, "v1");
        change(other, "food_new", "v1");
        RecipeLedger.Rehearsal found = ledger.rehearse(() -> ledger.sync("kitchen", other, null));
        assertEquals(List.of(key("food_new"), key("food_2")), found.unsteady(), "the one more, then the one fewer");
        assertEquals(2, found.steady());
        // an owner that lets go of its recipes in the rehearsal wanted them the first time and not now
        RecipeLedger.Rehearsal let = ledger.rehearse(() -> ledger.release("kitchen"));
        assertEquals(3, let.unsteady().size());
        assertEquals(3, server.on.size(), "and they are still on the server: a rehearsal carries nothing out");
        assertEquals(3, ledger.held("kitchen").size());
    }

    @Test
    void aRecipeTheServerRefusedIsComparedToo() {
        Fake server = new Fake(true);
        server.bad.add("bad");
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        Map<NamespacedKey, RecipeLedger.Want<Rec>> wants = wants("food_", 3, "v1");
        change(wants, "food_bad", "bad");
        ledger.sync("kitchen", wants, null);
        assertEquals(3, server.on.size());
        Map<NamespacedKey, RecipeLedger.Want<Rec>> again = wants("food_", 3, "v1");
        change(again, "food_bad", "bad");
        assertEquals(new RecipeLedger.Rehearsal(List.of(), 4, List.of()), ledger.rehearse(
                () -> ledger.sync("kitchen", again, null)), "refused with the same print: steady, and not tried again");
    }

    @Test
    void anOwnerTheRehearsalForgotIsNamed() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.sync("blocks", wants("block_", 2, "v1"), null);
        ledger.sync("wand", wants("wand_", 1, "v1"), null);
        ledger.sync("golem brush", Map.of(), null); // switched off: it holds nothing, so there is nothing to forget
        RecipeLedger.Rehearsal found = ledger.rehearse(() -> ledger.sync("blocks", wants("block_", 2, "v1"), null));
        assertFalse(found.clean(), "a clean answer would be about two recipes of three");
        assertEquals(List.of("wand"), found.notAsked());
        assertEquals(List.of(), found.unsteady());
        assertEquals("Not looked at: the recipes of wand.", found.line(12));
    }

    @Test
    void aRehearsalIsNotMadeInsideABatchOrAnother() {
        Fake server = new Fake(true);
        RecipeLedger<Rec> ledger = new RecipeLedger<>(server);
        ledger.batch(() -> assertThrows(IllegalStateException.class, () -> ledger.rehearse(() -> {
        })));
        ledger.rehearse(() -> assertThrows(IllegalStateException.class, () -> ledger.rehearse(() -> {
        })));
        // work that throws ends the rehearsal all the same: the next wish is carried out
        assertThrows(IllegalArgumentException.class, () -> ledger.rehearse(() -> {
            throw new IllegalArgumentException("an owner fell over");
        }));
        ledger.sync("kitchen", wants("food_", 2, "v1"), null);
        assertEquals(2, server.on.size());
        // a batch inside a rehearsal carries nothing out either
        RecipeLedger.Rehearsal found = ledger.rehearse(() -> assertEquals(RecipeLedger.Summary.NONE,
                ledger.batch(() -> ledger.sync("kitchen", wants("food_", 2, "v2"), null))));
        assertEquals(2, found.unsteady().size());
        assertEquals("v1", server.on.get(key("food_0")).body());
    }

    // ---- CraftBridge's JEI recipe sync, asked by name --------------------------------------------------------------------

    // ---- the plugin goes through the ledger ------------------------------------------------------------------------------

    private static String source(String file) throws Exception {
        return java.nio.file.Files.readString(java.nio.file.Path.of("src/main/java/com/dierks/homecraft/" + file));
    }

    @Test
    void noRecipeOwnerTouchesTheServerItself() throws Exception {
        // the owners of the recipes: each took its own off and put them back, one call a recipe
        for (String owner : List.of("food/KitchenService.java", "golem/GolemBrush.java", "golem/GolemService.java",
                "wand/WandService.java")) {
            String src = source(owner);
            for (String call : List.of("Bukkit.addRecipe(", "Bukkit.removeRecipe(", "Bukkit.updateRecipes(",
                    ".resetRecipes(")) {
                assertFalse(src.contains(call), owner + " leaves " + call + ") to the ledger");
            }
        }
        String blocks = source("crafting/RecipeManager.java");
        assertFalse(blocks.contains("Bukkit.addRecipe(") || blocks.contains("Bukkit.updateRecipes("),
                "the block recipes go through the ledger too");
        assertTrue(source("food/KitchenService.java").contains("plugin.recipes().sync(OWNER, wanted,"));
        assertTrue(source("golem/GolemBrush.java").contains("ledger.sync(OWNER, wants,"));
        assertTrue(blocks.contains("plugin.recipes().sync(OWNER, wants,"));
        assertTrue(source("wand/WandService.java").contains("plugin.recipes().sync(OWNER, wants,"));
        // the one explicit send to players is RecipeResend's, and the plugin makes it only after a reload that changed
        // a recipe, with someone online to send it to
        assertEquals(1, source("crafting/RecipeResend.java").split("Bukkit\\.updateRecipes\\(\\);", -1).length - 1);
        String plugin = source("HomeCraftManagement.java");
        assertFalse(plugin.contains("updateRecipes("));
        int reload = plugin.indexOf("recipesDone = recipes.batch(() -> {");
        assertTrue(reload > 0, "a reload's recipes are carried out together");
        String after = plugin.substring(reload, reload + 900);
        assertTrue(after.indexOf("recipeManager.registerRecipes();") > 0 && after.indexOf("kitchen.start();") > 0
                && after.indexOf("wand.start();") > 0 && after.indexOf("golems.reload();") > 0,
                "every owner inside the one batch");
        assertTrue(after.contains("if (recipesDone.changed() && !getServer().getOnlinePlayers().isEmpty()) {"));
    }

    @Test
    void theKitchenRegistersOnceAtStartUp() throws Exception {
        // it started before the pack and registered all its recipes a second time once the pack was known
        String plugin = source("HomeCraftManagement.java");
        int enable = plugin.indexOf("public void onEnable()");
        int reload = plugin.indexOf("recipesDone = recipes.batch(() -> {");
        String startUp = plugin.substring(enable, reload);
        assertEquals(1, startUp.split("kitchen\\.start\\(\\);", -1).length - 1, "started once on enable");
        assertTrue(startUp.indexOf("packModels.enable();") < startUp.indexOf("kitchen.start();"),
                "after the pack: whether the recipes carry pictures is known");
        assertFalse(plugin.contains("packChanged"), "no second registration");
        assertFalse(source("food/KitchenService.java").contains("packChanged"));
    }

    @Test
    void theSelfTestRunsAtStartUpAfterEveryOwner() throws Exception {
        // wiring that needs a server to run: the rehearsal compares with what the owners registered, so it comes last
        String plugin = source("HomeCraftManagement.java");
        String startUp = plugin.substring(plugin.indexOf("public void onEnable()"),
                plugin.indexOf("recipesDone = recipes.batch(() -> {"));
        int selfTest = startUp.indexOf("RecipeSelfTest.run(this);");
        assertTrue(selfTest > 0, "run at start-up");
        for (String owner : List.of("this.recipeManager.registerRecipes();", "this.golems.start();", "kitchen.start();",
                "wand.start();")) {
            int at = startUp.indexOf(owner);
            assertTrue(at > 0 && at < selfTest, "after " + owner);
        }
    }

    @Test
    void craftBridgeIsAskedToSendItsRecipesAgain() throws Exception {
        // the test tree has a stand-in under CraftBridge's own class name, as it has for CraftBridgeJei
        com.dierks.craftbridge.jei.RecipeSyncFeature sync = new com.dierks.craftbridge.jei.RecipeSyncFeature();
        ClassLoader here = getClass().getClassLoader();
        assertEquals(2, RecipeResend.resync(here, type -> type == sync.getClass() ? sync : null));
        assertEquals(1, sync.asked);
        assertNull(RecipeResend.resync(here, type -> null), "the feature is off: nothing to ask");
        try (java.net.URLClassLoader old = new java.net.URLClassLoader(new java.net.URL[0], null)) {
            assertNull(RecipeResend.resync(old, type -> sync), "a CraftBridge without the class: nothing to ask");
        }
        assertEquals(1, sync.asked);
        assertEquals("com.dierks.craftbridge.jei.RecipeSyncFeature", RecipeResend.SYNC);
        assertEquals("CraftBridge", RecipeResend.CRAFTBRIDGE);
    }
}
