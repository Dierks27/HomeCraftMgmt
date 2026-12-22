package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.BuildBudget;
import com.dierks.homecraft.games.gen.engine.BuildJob;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;
import com.dierks.homecraft.games.lava.LavaService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Rosebell Castle's building life and its door: the claim, the build and its check, who is visiting, and whether anyone
 * may come in now. Modelled on the Floor Is Lava's {@code LavaService} (the same converge-and-verify, {@link BuildJob}),
 * without the parts that belong to a round.
 *
 * <p><b>The gate.</b> Nobody comes in until the box has been checked equal to the plan in this run, so what a crash or
 * another plugin did to the castle is put right at the next start before anyone sees it.
 *
 * <p><b>The claim.</b> The first time the box is used it must be empty: it is only counted; empty, it is claimed
 * ({@value #CLAIM_KEY}) and built; with anything in it the castle stays closed and nothing is touched, until an admin's
 * {@code /hcm games castle claim confirm}. Before that the box must be clear of every other place the plugin builds
 * ({@link CastleHost#regionProblems}).
 *
 * <p><b>The check never happens round a visitor.</b> A rebuild asked for while someone is in waits until the castle is
 * empty.
 *
 * <p>Everything runs on the main thread, inside the game's guard, but the planning ({@link CastleHost#offThread}).
 */
public final class CastleService {

    /** The world session's ref (and the game's id). */
    public static final String REF = "castle";
    /** Where the claim is kept in {@code hcm_meta}. */
    public static final String CLAIM_KEY = "gen.castle.claim";
    /** The build's time budget a tick, its blocks, and the snapshots and chunk loads it may use. */
    static final int BUILD_MS = 3;
    static final int BUILD_BLOCKS = 600;
    static final int BUILD_SNAPSHOTS = 3;
    static final int BUILD_LOADS = 4;
    static final int PAUSE_MSPT = 40;
    /** A build that fails is tried this many times before the castle closes. */
    static final int BUILD_TRIES = 3;

    private final CastleHost host;
    private final Box box;
    private final String world;
    private final BuildBudget budget;
    private CompletableFuture<CastleSite> planning;
    private CastleSite site;
    private String planProblem;

    private BuildJob job;
    private boolean jobScan;
    private boolean pending;
    private String waitingFor;
    private boolean verified;
    private String closed;
    private String closedNote;
    private int tries;
    private int builds;
    private long lastWrites;
    private String lastError;

    private final Set<UUID> visitors = new LinkedHashSet<>();
    private int nextSpot;

    /** A castle with the settings as they are now: the box is fixed until it stops. */
    public CastleService(CastleHost host) {
        this.host = host;
        this.box = host.settings().box();
        String w = host.worldName();
        this.world = w == null ? "" : w.trim();
        this.budget = new BuildBudget(host::nanoTime);
    }

    // ---- life ---------------------------------------------------------------------------------------------

    /** Plan the castle (off the main thread); its build and check follow. */
    public void start() {
        planning = host.offThread(() -> CastlePlanner.plan(box));
        planned();
    }

    private void planned() {
        CompletableFuture<CastleSite> f = planning;
        if (f == null || !f.isDone()) {
            return;
        }
        planning = null;
        try {
            site = f.join();
            planProblem = null;
            pending = true;
        } catch (RuntimeException e) {
            Throwable why = e.getCause() == null ? e : e.getCause();
            planProblem = "the castle could not be planned: " + why.getMessage();
            host.logger().log(Level.WARNING, "Rosebell Castle: " + planProblem, why);
        }
    }

    /** Stop: no build left running, nobody counted as in. Their sessions are the framework's (or the caller's) to end. */
    public void stop() {
        planning = null;
        cancelJob();
        visitors.clear();
    }

    /** One tick: the build's share of work. */
    public void tick() {
        driveBuild();
    }

    /** Once a second: the plan when it is ready, and a build waiting for its world or an empty castle. */
    public void check() {
        planned();
        if (site != null) {
            tryStartBuild();
        }
    }

    // ---- visitors ------------------------------------------------------------------------------------------------

    /** Why {@code player} can't come in now ({@code &}-coded, for chat), or {@code null}. */
    public String joinRefusal(UUID player) {
        if (closed != null) {
            return CastleText.CLOSED;
        }
        if (site == null || !verified) {
            return CastleText.FIXING;
        }
        if (visitors.contains(player)) {
            return CastleText.ALREADY_IN;
        }
        int most = host.settings().maxPlayers();
        return visitors.size() >= most ? CastleText.full(most) : null;
    }

    /** Where the next visitor arrives, or {@code null} while there is no castle. */
    public CastleSite.Spot arrival() {
        return site == null ? null : site.arrival(nextSpot++);
    }

    /** A visitor's session is ready and they stand on the plaza: {@code null}, or why they must go back after all. */
    public String joined(UUID player) {
        String why = joinRefusal(player);
        if (why == null) {
            cancelJob(); // a check that had just begun: it is done again when the castle is empty
            visitors.add(player);
        }
        return why;
    }

    /** A visitor is gone, whatever way. */
    public void left(UUID player) {
        if (visitors.remove(player) && visitors.isEmpty()) {
            nextSpot = 0; // the first to come next has the best view
        }
    }

    /** Who is in, in the order they came. */
    public List<UUID> visitors() {
        return List.copyOf(visitors);
    }

    public boolean visiting(UUID player) {
        return visitors.contains(player);
    }

    // ---- the build --------------------------------------------------------------------------------------------------

    /** Start the build that is waiting, once the world is there, the box may be used and nobody is in. */
    private void tryStartBuild() {
        if (!pending || job != null || closed != null || !visitors.isEmpty()) {
            return;
        }
        if (world.isEmpty()) {
            waitingFor = "there is no Games world (games.worlds, or games.fresh.world)";
            return;
        }
        WorldPort port = host.world(world);
        if (port == null) {
            waitingFor = "the world " + world + " isn't loaded";
            return;
        }
        List<String> problems = host.regionProblems(box, world);
        if (problems != null && !problems.isEmpty()) {
            close("its box can't be used: " + problems.get(0) + " - move it with games.castle.origin");
            return;
        }
        String claim;
        try {
            claim = host.claim();
        } catch (Exception e) {
            waitingFor = "its claim can't be read from the database";
            return;
        }
        waitingFor = null;
        pending = false;
        boolean claimed = claimText().equals(claim);
        if (!claimed && claim != null) {
            host.logger().info("Rosebell Castle: the box moved from " + claim + " - the old one's blocks are left where"
                    + " they are");
        }
        if (!verified) {
            for (Person p : host.people()) { // a first build: nobody stands where the castle goes
                if (p.in(world, box)) {
                    host.toSafety(p.id(), world);
                }
            }
        }
        startJob(port, !claimed);
    }

    private void startJob(WorldPort port, boolean scan) {
        job = new BuildJob(port, box, scan ? null : site.plan(), scan ? BuildJob.Mode.SCAN : BuildJob.Mode.CONVERGE);
        jobScan = scan;
    }

    private void driveBuild() {
        if (job == null) {
            return;
        }
        if (host.world(world) == null) {
            host.logger().warning("Rosebell Castle: the world " + world + " went away during its build");
            cancelJob();
            verified = false;
            return;
        }
        budget.begin(new DailySettings.Budget(BUILD_BLOCKS, BUILD_BLOCKS, BUILD_MS, BUILD_SNAPSHOTS, BUILD_LOADS,
                PAUSE_MSPT), host.anyoneOnline(), host.mspt());
        try {
            job.tick(budget, BUILD_LOADS, peopleHere(), host.now());
        } finally {
            budget.end();
        }
        for (UUID stuck : job.stuckPeople()) {
            host.toSafety(stuck, world);
            host.logger().info("Rosebell Castle: moved someone who was in the build's way for 30 s");
        }
        if (job.done()) {
            BuildJob done = job;
            job = null;
            done.release();
            if (jobScan) {
                claimScanned(done);
                return;
            }
            builds++;
            lastWrites = done.writes();
            tries = 0;
            closedNote = null;
            if (!verified) {
                host.logger().info("Rosebell Castle: the castle is built and checked (" + box.describe() + ", plan "
                        + site.plan().hash() + ", " + lastWrites + " blocks written)");
            }
            verified = true;
        } else if (job.failed()) {
            BuildJob failed = job;
            job = null;
            failed.release();
            tries++;
            verified = false; // nobody new comes in until a check passes again
            lastError = failed.error();
            closedNote = failed.firstFound().isEmpty() ? null : "first at " + String.join(" ", failed.firstFound());
            host.logger().warning("Rosebell Castle: its build failed (try " + tries + " of " + BUILD_TRIES + "): "
                    + lastError);
            if (tries >= BUILD_TRIES) {
                close("it couldn't be built: " + lastError);
            } else {
                pending = true;
            }
        }
    }

    /** The claim's count is in: an empty box is claimed and built; anything in it closes the castle, untouched. */
    private void claimScanned(BuildJob scan) {
        if (scan.found() > 0) {
            closedNote = scan.firstFound().isEmpty() ? null : "first at " + String.join(" ", scan.firstFound());
            close("its box has " + scan.found() + " block" + (scan.found() == 1 ? "" : "s") + " that aren't the castle's"
                    + " - /hcm games castle claim confirm clears them, or move it with games.castle.origin");
            return;
        }
        try {
            host.claim(claimText());
        } catch (Exception e) {
            host.logger().log(Level.WARNING, "Rosebell Castle: could not record its claim", e);
            pending = true;
            waitingFor = "its claim can't be written to the database";
            return;
        }
        host.logger().info("Rosebell Castle: claimed its empty box (" + box.describe() + ")");
        WorldPort port = host.world(world);
        if (port == null) {
            pending = true;
            return;
        }
        startJob(port, false);
    }

    private void cancelJob() {
        if (job != null) {
            job.release();
            job = null;
            pending = closed == null;
        }
    }

    private void close(String reason) {
        closed = reason;
        cancelJob();
        pending = false;
        verified = false;
        host.logger().warning("Rosebell Castle closed: " + reason + (closedNote == null ? "" : " (" + closedNote + ")"));
        for (UUID p : visitors()) {
            host.tell(p, CastleText.CLOSED);
            host.sendBack(p);
        }
        visitors.clear();
    }

    /** Everyone in the castle's world (the build waits for a write next to one of them). */
    private List<Person> peopleHere() {
        List<Person> out = new ArrayList<>();
        for (Person p : host.people()) {
            if (p.world() != null && p.world().equalsIgnoreCase(world)) {
                out.add(p);
            }
        }
        return out;
    }

    /** What {@value #CLAIM_KEY} holds for this box: the world, the corner and the size. */
    String claimText() {
        return claimText(world, box);
    }

    public static String claimText(String world, Box box) {
        return LavaService.claimText(world, box); // one spelling for every claim
    }

    // ---- admin ------------------------------------------------------------------------------------------------------------

    /**
     * {@code /hcm games castle rebuild}: check the castle against its plan and put back anything that differs, once it is
     * empty. A closed castle opens again, starting with a build like a boot's.
     */
    public String requestRebuild() {
        if (site == null) {
            return "&cThe castle isn't planned: " + (planProblem == null ? "starting" : planProblem);
        }
        if (closed != null) {
            closed = null;
            closedNote = null;
            tries = 0;
            verified = false;
            pending = true;
            return "&aRosebell Castle opens again: it is being built and checked.";
        }
        pending = true;
        return visitors.isEmpty() ? "&aThe castle is being checked against its plan."
                : "&eSomeone is visiting: the castle is checked when it is empty.";
    }

    /**
     * {@code /hcm games castle claim [confirm]}: say whether the box is claimed; with {@code confirm}, claim it (the next
     * build empties everything else in it) and open again.
     */
    public List<String> claim(boolean confirm) {
        List<String> out = new ArrayList<>();
        String claim;
        try {
            claim = host.claim();
        } catch (Exception e) {
            out.add("&cThe claim can't be read from the database right now.");
            return out;
        }
        boolean claimed = claimText().equals(claim);
        if (!confirm) {
            out.add(claimed ? "&aThe castle's box is claimed (" + box.describe() + ")."
                    : "&eThe castle's box isn't claimed yet (" + box.describe() + "): it is claimed at its first build"
                    + " when it is empty.");
            if (!claimed) {
                out.add("&7/hcm games castle claim confirm claims it now: the next build clears anything in it.");
            }
            return out;
        }
        List<String> problems = world.isEmpty() ? List.of("there is no Games world") : host.regionProblems(box, world);
        if (problems != null && !problems.isEmpty()) {
            out.add("&cThe box can't be claimed: " + problems.get(0));
            return out;
        }
        if (!claimed) {
            try {
                host.claim(claimText());
            } catch (Exception e) {
                out.add("&cThe claim can't be written to the database right now.");
                return out;
            }
            host.logger().warning("Rosebell Castle: an admin claimed its box (" + box.describe() + "); the next build"
                    + " clears anything in it");
        }
        out.add("&aClaimed.");
        out.add(requestRebuild());
        return out;
    }

    /** The lines under the game in {@code /hcm games status} (and {@code castle status}). */
    public List<String> statusLines() {
        List<String> out = new ArrayList<>();
        out.add("box " + box.describe() + " in " + (world.isEmpty() ? "(no world)" : world));
        if (site == null) {
            out.add("not started: " + (planProblem == null ? "planning the castle" : planProblem));
            return out;
        }
        out.add("plan " + CastlePlanner.ALGO + " " + site.plan().hash() + ": " + site.plan().ops().size() + " blocks, "
                + site.reach().size() + " places to stand");
        out.add(visitors.size() + "/" + host.settings().maxPlayers() + " visiting" + (verified ? "" : ", not checked yet"));
        if (job != null) {
            out.add((jobScan ? "claim scan" : "build") + ": pass " + job.pass() + ", " + job.waiting() + " to write"
                    + (budget.paused() ? " (paused: the server is busy)" : ""));
        } else if (waitingFor != null) {
            out.add("build waiting: " + waitingFor);
        } else if (pending && !visitors.isEmpty()) {
            out.add("build waiting: for the castle to be empty");
        }
        out.add("builds: " + builds + " done; last " + lastWrites + " blocks"
                + (lastError == null ? "" : "; last failure: " + lastError));
        if (closed != null) {
            out.add("closed: " + closedWhy() + " - /hcm games castle rebuild opens it again");
        }
        return out;
    }

    // ---- reading it --------------------------------------------------------------------------------------------------------

    /** The castle's plan and places, or {@code null} while it is being planned. */
    public CastleSite site() {
        return site;
    }

    public Box box() {
        return box;
    }

    /** The castle's world ({@code ""} for none). */
    public String world() {
        return world;
    }

    /** Whether a check has passed in this run. */
    public boolean verified() {
        return verified;
    }

    /** Whether visitors may come in now: built and checked, and not closed. */
    public boolean open() {
        return verified && closed == null && site != null;
    }

    /** Why the castle closed itself (with where a build found its first differences), or {@code null}. */
    public String closedWhy() {
        return closed == null ? null : closed + (closedNote == null ? "" : " (" + closedNote + ")");
    }

    /** Whether (x, y, z) in {@code world} is inside the castle's box. */
    public boolean holds(String world, double x, double y, double z) {
        return world != null && world.equalsIgnoreCase(this.world) && box.contains(x, y, z);
    }

    /** Whether this castle was made for these settings: the same box and world. */
    public boolean builtWith(CastleSettings s, String worldName) {
        return s != null && box.equals(s.box()) && world.equals(worldName == null ? "" : worldName.trim());
    }

    /** The build running now, or {@code null}. */
    BuildJob job() {
        return job;
    }
}
