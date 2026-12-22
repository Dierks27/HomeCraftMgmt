package com.dierks.homecraft.crafting;

import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The plugin's recipes on the server (after 0.65.1), changed in as few steps as the server allows (pure: the server is
 * {@link Server}, so a test drives it with a fake one).
 *
 * <p><b>Why.</b> On Paper 26.2 and 26.3 every recipe added to or taken off the server makes the server take stock of all
 * its recipes and send them, with the tags and the recipe book, to every player online. {@code /hcm reload} used to take
 * all 94 of HCM's recipes off and put them back one at a time, whether or not anything had changed: about 190 sends to
 * each player. A client with JEI restarts JEI on each one, and the owner's game froze for 45 seconds.
 *
 * <p><b>What it does.</b> Each owner of recipes (the block recipes, the Kitchen, the Copper Golem Brush) says what it
 * wants now ({@link #sync}): each recipe under its key with a <i>print</i>, a value that {@code equals} the print of the
 * same recipe built again. The ledger remembers what it put on the server and:
 * <ul>
 *   <li>leaves alone every recipe whose print is the same and that is still on the server;</li>
 *   <li>takes off the ones no longer wanted, and the changed ones (a key can't be added twice);</li>
 *   <li>puts on the new ones, the changed ones, and the ones that are wanted but gone from the server (vanilla's
 *       {@code /reload} drops every plugin's recipes);</li>
 *   <li>does not try again a recipe the server refused while its print stays the same.</li>
 * </ul>
 * All of it in one step off and one step on where the server can ({@link Server#bulk}: Paper 26.3), whoever the owners
 * are: several owners' wishes made inside one {@link #batch} are carried out together. A reload that changes nothing
 * touches the server not at all.
 *
 * <p><b>What it rests on.</b> All of this holds only while the same recipe built twice gives equal prints. One whose
 * print differs at each build (a head with a new random profile id in it, a random modifier id) goes off and on again
 * at every reload, and the storm is back for it. {@link #rehearse} finds those without touching the server: the
 * plugin runs it once at start-up ({@code RecipeSelfTest}) and says which recipes they are.
 *
 * @param <R> the server's recipe type ({@code org.bukkit.inventory.Recipe}; anything in a test)
 */
public final class RecipeLedger<R> {

    /**
     * The server's recipes, as the ledger uses them. Each successful call is one <i>step</i>: the server takes stock of
     * its recipes and sends them to every player.
     *
     * @param <R> the recipe type
     */
    public interface Server<R> {

        /** Whether a recipe is registered under {@code key} now. */
        boolean present(NamespacedKey key);

        /** One recipe on, in a step of its own. False, or a throw: the server refused it and nothing changed. */
        boolean add(R recipe);

        /** One recipe off, in a step of its own. False: it was not there and nothing changed. */
        boolean remove(NamespacedKey key);

        /** Whether {@link #addAll} and {@link #removeAll} are there to use. */
        boolean bulk();

        /**
         * All of them on, in one step. A throw: the recipe it stopped at is not on the server; the ones before it may
         * be, without the server having taken stock of them (the next successful step does).
         */
        void addAll(List<R> recipes);

        /** All of them off, in one step. */
        void removeAll(List<NamespacedKey> keys);

        /** Whether the server is shutting down (its recipes go with it: nothing is taken off). */
        boolean stopping();
    }

    /**
     * One recipe an owner wants on the server.
     *
     * @param print  what makes it this recipe: equal to the print of the same recipe built again, and to nothing else
     * @param recipe the recipe itself, used only when it has to be put on the server
     * @param <R>    the recipe type
     */
    public record Want<R>(Object print, R recipe) {
    }

    /**
     * What became of one owner's wishes.
     *
     * @param held    its keys on the server now, in the order it asked
     * @param added   the keys put on the server just now (new, changed, or put back)
     * @param removed the keys taken off and not put back
     * @param failed  the keys the server would not take, each with why
     * @param kept    how many were left exactly as they were
     */
    public record Outcome(List<NamespacedKey> held, List<NamespacedKey> added, List<NamespacedKey> removed,
                          Map<NamespacedKey, String> failed, int kept) {

        /** Whether the server's recipes changed for this owner. */
        public boolean changed() {
            return !added.isEmpty() || !removed.isEmpty();
        }
    }

    /**
     * What a {@link #batch} did, all owners together.
     *
     * @param added   recipes put on the server
     * @param removed recipes taken off and not put back
     * @param kept    recipes left exactly as they were
     * @param failed  recipes the server would not take
     * @param steps   how many times the server took stock and sent its recipes to the players
     */
    public record Summary(int added, int removed, int kept, int failed, int steps) {

        /** Nothing asked, nothing done. */
        public static final Summary NONE = new Summary(0, 0, 0, 0, 0);

        /** Whether the server's recipes changed at all (and so were sent to the players). */
        public boolean changed() {
            return steps > 0;
        }

        /** One line for the log. */
        public String line() {
            if (!changed()) {
                return "Recipes: all " + kept + " left as they were" + (failed > 0 ? " (" + failed + " the server"
                        + " refused before are not tried again)" : "") + "; nothing was sent to players.";
            }
            return "Recipes: " + added + " put on the server (new or changed), " + removed + " taken off, " + kept
                    + " left as they were"
                    + (failed > 0 ? ", " + failed + " refused" : "") + ", in " + steps + " step" + (steps == 1 ? "" : "s")
                    + ".";
        }
    }

    /**
     * What a {@link #rehearse} found.
     *
     * @param unsteady the recipes a reload that changes nothing would put on the server again: the print of this
     *                 build is not equal to the print the ledger has, or the recipe was wanted one time and not the
     *                 other
     * @param steady   how many gave an equal print again
     * @param notAsked the owners that have recipes with the ledger and did not ask for any in the rehearsal: their
     *                 recipes were not looked at
     */
    public record Rehearsal(List<NamespacedKey> unsteady, int steady, List<String> notAsked) {

        /** Whether every recipe looked at built the same again, and every owner was looked at. */
        public boolean clean() {
            return unsteady.isEmpty() && notAsked.isEmpty();
        }

        /** One line for the log ({@code shown}: how many keys are named at most). */
        public String line(int shown) {
            if (clean()) {
                return "all " + steady + " recipes build the same twice: a /hcm reload that changes none of them sends"
                        + " players nothing.";
            }
            StringBuilder out = new StringBuilder();
            if (!unsteady.isEmpty()) {
                out.append(unsteady.size()).append(" of ").append(unsteady.size() + steady)
                        .append(" recipes do not build the same twice (");
                for (int i = 0; i < unsteady.size() && i < shown; i++) {
                    out.append(i == 0 ? "" : ", ").append(unsteady.get(i).getKey());
                }
                if (unsteady.size() > shown) {
                    out.append(", and ").append(unsteady.size() - shown).append(" more");
                }
                out.append("). Every /hcm reload takes these off the server and puts them on again, and the server"
                        + " sends every player its recipes each time, although nothing changed.");
            }
            if (!notAsked.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append("Not looked at: the recipes of ")
                        .append(String.join(", ", notAsked)).append(".");
            }
            return out.toString();
        }
    }

    private record Staged<R>(Map<NamespacedKey, Want<R>> wants, Consumer<Outcome> after) {
    }

    private record Pending<R>(String owner, NamespacedKey key, Want<R> want) {
    }

    private final Server<R> server;
    /** Per owner: the print of each recipe the ledger put on the server. */
    private final Map<String, Map<NamespacedKey, Object>> held = new LinkedHashMap<>();
    /** Per owner: the print of each recipe the server refused. */
    private final Map<String, Map<NamespacedKey, Object>> refused = new LinkedHashMap<>();
    private Map<String, Staged<R>> staged = new LinkedHashMap<>();
    /** While {@link #rehearse} runs: what each owner asks for, written down here and not carried out. */
    private Map<String, Map<NamespacedKey, Want<R>>> rehearsed;
    private int depth;
    private Summary last = Summary.NONE;

    public RecipeLedger(Server<R> server) {
        this.server = server;
    }

    /**
     * {@code owner} wants exactly {@code wants} on the server (an empty map: nothing). Carried out now, or at the end
     * of the {@link #batch} this is called in, and then {@code after} (may be null) is told what became of it. Asked
     * twice in one batch, the later wish counts and only its {@code after} is told.
     */
    public void sync(String owner, Map<NamespacedKey, Want<R>> wants, Consumer<Outcome> after) {
        if (rehearsed != null) {
            rehearsed.put(owner, new LinkedHashMap<>(wants));
            return;
        }
        batch(() -> staged.put(owner, new Staged<>(new LinkedHashMap<>(wants), after)));
    }

    /**
     * Run {@code work}; every {@link #sync} in it is carried out together when it ends: one step off and one step on
     * for all the owners, where the server can.
     *
     * @return what was done (of the outermost batch; an inner one returns {@link Summary#NONE})
     */
    public Summary batch(Runnable work) {
        depth++;
        try {
            work.run();
        } finally {
            depth--;
            if (depth == 0) {
                last = commit();
            }
        }
        return depth == 0 ? last : Summary.NONE;
    }

    /**
     * {@code owner}'s recipes off the server, and forgotten. While the server shuts down they are only forgotten: they
     * go with the server, and taking them off would send every player the recipes once more on their way out.
     */
    public void release(String owner) {
        if (rehearsed != null) {
            rehearsed.put(owner, Map.of());
            return;
        }
        if (server.stopping()) {
            held.remove(owner);
            refused.remove(owner);
            return;
        }
        sync(owner, Map.of(), null);
    }

    /** The keys the ledger holds on the server for {@code owner}, in the order it asked. */
    public List<NamespacedKey> held(String owner) {
        Map<NamespacedKey, Object> have = held.get(owner);
        return have == null ? List.of() : List.copyOf(have.keySet());
    }

    /**
     * The owners build their recipes once more, as a reload makes them ({@code work}: every {@link #sync} and
     * {@link #release} in it is only written down), and each print is compared with the one the ledger has from the
     * build before. Nothing is carried out: the server is not asked or touched, no owner hears an outcome, and what the
     * ledger holds stays as it was.
     *
     * @return what a reload that changes nothing would do to the recipes (see {@link Rehearsal})
     * @throws IllegalStateException inside a {@link #batch}, or inside another rehearsal
     */
    public Rehearsal rehearse(Runnable work) {
        if (depth > 0 || rehearsed != null) {
            throw new IllegalStateException("a rehearsal is not made inside a batch or another rehearsal");
        }
        Map<String, Map<NamespacedKey, Want<R>>> asked = new LinkedHashMap<>();
        rehearsed = asked;
        try {
            work.run();
        } finally {
            rehearsed = null;
        }
        List<NamespacedKey> unsteady = new ArrayList<>();
        int steady = 0;
        for (Map.Entry<String, Map<NamespacedKey, Want<R>>> e : asked.entrySet()) {
            Map<NamespacedKey, Object> before = known(e.getKey());
            for (Map.Entry<NamespacedKey, Want<R>> w : e.getValue().entrySet()) {
                Object print = w.getValue().print();
                if (print != null && print.equals(before.get(w.getKey()))) {
                    steady++;
                } else {
                    unsteady.add(w.getKey()); // another print, or not wanted the first time
                }
            }
            for (NamespacedKey key : before.keySet()) {
                if (!e.getValue().containsKey(key)) {
                    unsteady.add(key); // wanted the first time and not now
                }
            }
        }
        List<String> notAsked = new ArrayList<>();
        for (String owner : owners()) {
            if (!asked.containsKey(owner) && !known(owner).isEmpty()) {
                notAsked.add(owner);
            }
        }
        return new Rehearsal(List.copyOf(unsteady), steady, List.copyOf(notAsked));
    }

    /** Every recipe {@code owner} last asked for, with its print: the ones on the server and the ones it refused. */
    private Map<NamespacedKey, Object> known(String owner) {
        Map<NamespacedKey, Object> out = new LinkedHashMap<>(held.getOrDefault(owner, Map.of()));
        out.putAll(refused.getOrDefault(owner, Map.of()));
        return out;
    }

    private List<String> owners() {
        List<String> out = new ArrayList<>(held.keySet());
        for (String owner : refused.keySet()) {
            if (!out.contains(owner)) {
                out.add(owner);
            }
        }
        return out;
    }

    // ---- carrying it out ---------------------------------------------------------------------------------------------

    private Summary commit() {
        Map<String, Staged<R>> work = staged;
        staged = new LinkedHashMap<>();
        if (work.isEmpty()) {
            return Summary.NONE;
        }
        // the plan
        List<NamespacedKey> off = new ArrayList<>();
        List<Pending<R>> on = new ArrayList<>();
        Map<String, List<NamespacedKey>> gone = new LinkedHashMap<>();
        Map<String, List<NamespacedKey>> same = new LinkedHashMap<>();
        Map<String, Map<NamespacedKey, String>> failed = new LinkedHashMap<>();
        for (Map.Entry<String, Staged<R>> e : work.entrySet()) {
            String owner = e.getKey();
            Map<NamespacedKey, Want<R>> wants = e.getValue().wants();
            Map<NamespacedKey, Object> have = held.getOrDefault(owner, Map.of());
            Map<NamespacedKey, Object> bad = refused.getOrDefault(owner, Map.of());
            List<NamespacedKey> ownGone = new ArrayList<>();
            List<NamespacedKey> ownSame = new ArrayList<>();
            Map<NamespacedKey, String> ownFailed = new LinkedHashMap<>();
            for (NamespacedKey key : have.keySet()) {
                if (!wants.containsKey(key)) {
                    ownGone.add(key);
                    if (server.present(key)) {
                        off.add(key);
                    }
                }
            }
            for (Map.Entry<NamespacedKey, Want<R>> w : wants.entrySet()) {
                NamespacedKey key = w.getKey();
                Object print = w.getValue().print();
                boolean there = server.present(key);
                Object before = have.get(key);
                if (there && before != null && before.equals(print)) {
                    ownSame.add(key);
                    continue;
                }
                if (!there && before == null && print != null && print.equals(bad.get(key))) {
                    ownFailed.put(key, "the server refused it before, and it has not changed");
                    continue;
                }
                if (there) {
                    off.add(key); // changed, or a leftover under our key: a key can't be added twice
                }
                on.add(new Pending<>(owner, key, w.getValue()));
            }
            gone.put(owner, ownGone);
            same.put(owner, ownSame);
            failed.put(owner, ownFailed);
        }
        // the server
        int steps = takeOff(off);
        Map<NamespacedKey, String> notTaken = new LinkedHashMap<>();
        steps += putOn(on, notTaken);
        // what became of it
        int added = 0;
        int removed = 0;
        int kept = 0;
        int refusedNow = 0;
        for (Map.Entry<String, Staged<R>> e : work.entrySet()) {
            String owner = e.getKey();
            Map<NamespacedKey, Want<R>> wants = e.getValue().wants();
            Map<NamespacedKey, String> ownFailed = failed.get(owner);
            Map<NamespacedKey, Object> nowHeld = new LinkedHashMap<>();
            Map<NamespacedKey, Object> nowRefused = new LinkedHashMap<>();
            List<NamespacedKey> ownAdded = new ArrayList<>();
            for (Map.Entry<NamespacedKey, Want<R>> w : wants.entrySet()) {
                NamespacedKey key = w.getKey();
                if (same.get(owner).contains(key)) {
                    nowHeld.put(key, w.getValue().print());
                } else if (ownFailed.containsKey(key)) {
                    nowRefused.put(key, w.getValue().print());
                } else if (notTaken.containsKey(key)) {
                    ownFailed.put(key, notTaken.get(key));
                    nowRefused.put(key, w.getValue().print());
                } else {
                    nowHeld.put(key, w.getValue().print());
                    ownAdded.add(key);
                }
            }
            held.put(owner, nowHeld);
            refused.put(owner, nowRefused);
            added += ownAdded.size();
            removed += gone.get(owner).size();
            kept += same.get(owner).size();
            refusedNow += ownFailed.size();
            Consumer<Outcome> after = e.getValue().after();
            if (after != null) {
                after.accept(new Outcome(List.copyOf(nowHeld.keySet()), List.copyOf(ownAdded),
                        List.copyOf(gone.get(owner)), Map.copyOf(ownFailed), same.get(owner).size()));
            }
        }
        return new Summary(added, removed, kept, refusedNow, steps);
    }

    /** {@code keys} off the server; how many steps it took. */
    private int takeOff(List<NamespacedKey> keys) {
        if (keys.isEmpty()) {
            return 0;
        }
        int steps = 0;
        if (server.bulk() && keys.size() > 1) {
            try {
                server.removeAll(List.copyOf(keys));
                return 1;
            } catch (RuntimeException e) {
                steps = 1; // whatever it took off before it stopped; the rest one by one
            }
        }
        for (NamespacedKey key : keys) {
            try {
                if (server.remove(key)) {
                    steps++;
                }
            } catch (RuntimeException ignored) {
                // not there to take off
            }
        }
        return steps;
    }

    /**
     * {@code list} on the server; how many steps it took. A recipe the server refuses goes into {@code notTaken} with
     * why, and the others still go on: a bulk call that stops at one is taken up again after it, so one bad recipe
     * costs a step or two and never one step for each of the others.
     */
    private int putOn(List<Pending<R>> list, Map<NamespacedKey, String> notTaken) {
        int steps = 0;
        List<Pending<R>> todo = new ArrayList<>(list);
        // on the server from a bulk call that stopped part-way, the server not having taken stock of them yet
        List<Pending<R>> loose = new ArrayList<>();
        while (server.bulk() && todo.size() > 1) {
            try {
                server.addAll(recipes(todo));
                steps++;
                loose.clear();
                List<Pending<R>> leftOut = new ArrayList<>();
                for (Pending<R> p : todo) {
                    if (!server.present(p.key())) {
                        leftOut.add(p); // left out without a word: asked for on its own below, so it is said why
                    }
                }
                todo = leftOut;
                break;
            } catch (RuntimeException stopped) {
                Pending<R> culprit = null;
                List<Pending<R>> rest = new ArrayList<>();
                for (Pending<R> p : todo) {
                    if (server.present(p.key())) {
                        loose.add(p);
                    } else if (culprit == null) {
                        culprit = p;
                    } else {
                        rest.add(p);
                    }
                }
                if (culprit != null && one(culprit, notTaken)) {
                    steps++; // on its own it went on after all, and the server took stock of the loose ones with it
                    loose.clear();
                }
                todo = rest;
            }
        }
        for (Pending<R> p : todo) {
            if (one(p, notTaken)) {
                steps++;
                loose.clear();
            }
        }
        if (!loose.isEmpty()) {
            // nothing went on after them: one of them off and on again, so the server takes stock of them all
            Pending<R> last = loose.getLast();
            try {
                if (server.remove(last.key())) {
                    steps++;
                }
            } catch (RuntimeException ignored) {
                // then the add below says so
            }
            if (one(last, notTaken)) {
                steps++;
            }
        }
        return steps;
    }

    private boolean one(Pending<R> p, Map<NamespacedKey, String> notTaken) {
        try {
            if (server.add(p.want().recipe())) {
                return true;
            }
            notTaken.put(p.key(), "the server refused it");
        } catch (RuntimeException e) {
            notTaken.put(p.key(), e.getMessage() == null ? e.toString() : e.getMessage());
        }
        return false;
    }

    private List<R> recipes(List<Pending<R>> list) {
        List<R> out = new ArrayList<>(list.size());
        for (Pending<R> p : list) {
            out.add(p.want().recipe());
        }
        return out;
    }
}
