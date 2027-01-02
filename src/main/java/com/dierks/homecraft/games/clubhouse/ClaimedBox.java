package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.BuildBudget;
import com.dierks.homecraft.games.gen.engine.BuildJob;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.WorldPort;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Level;

/**
 * A box of blocks that belongs to the Clubhouse but is no part of the house: claimed, built and checked on its own, as each part
 * of the house was ({@link ClubhouseRoom}), once the house stands: Mouse Town ({@link MouseTownRoom}), the stadium
 * ({@link StadiumRoom}). It must be clear of every other games area and inside the world's height; it is counted first and
 * claimed only when it is empty. Anything in its way and there is none: the console says why once, nothing of anyone's is
 * touched, and the house is the same without it. Every start checks it again and puts back what is missing.
 *
 * <p>Main thread only; pure apart from the {@link RoomHost}.
 */
abstract class ClaimedBox {

    private enum Phase { WAITING, SCANNING, BUILDING, READY, OUT }

    private final RoomHost host;
    private Box box;
    private final BuildBudget budget;
    private ClubhouseSite site;
    private Phase phase = Phase.WAITING;
    private String out;
    private String world = "";
    private BuildJob job;
    /** {@code rebuild confirm} claims it with blocks in it, as the rest of the house. */
    private boolean confirm;
    private Predicate<UUID> visitor = id -> false;
    /** Whether the claim in the database is for this very box ({@code null}: not read yet). */
    private Boolean claimed;

    /** What the log calls it, and where its claim is kept, as the house's ({@link ClubhouseRoom#claimText(String, Box)}). */
    private final String name;
    private final String key;

    ClaimedBox(RoomHost host, Box box, String name, String key) {
        this.host = host;
        this.box = box;
        this.name = name;
        this.key = key;
        this.budget = new BuildBudget(host::nanoTime);
    }

    /** Whether {@code room} is a house that has one. */
    abstract boolean belongs(ClubhouseRoom room);

    /** Whether it may be begun now: one thing is built after the other. */
    boolean turn(ClubhouseRoom room) {
        return true;
    }

    /** Where it stands with that house. */
    abstract Box where(ClubhouseRoom room);

    abstract ClubhouseSite plan(Box box);

    /** Whether it stands, as the admin reads it. */
    abstract String ready();

    void visitors(Predicate<UUID> isVisitor) {
        visitor = isVisitor;
    }

    Box box() {
        return box;
    }

    /** Its plan while it stands and was checked, else {@code null}. */
    ClubhouseSite site() {
        return phase == Phase.READY ? site : null;
    }

    boolean open() {
        return phase == Phase.READY;
    }

    /** Whether it is done with: it stands, or there is none. */
    boolean settled() {
        return phase == Phase.READY || phase == Phase.OUT;
    }

    /** Whether its blocks are HCM's to look after (being built, or standing). */
    boolean guards(String w, int x, int y, int z) {
        return (phase == Phase.READY || phase == Phase.BUILDING) && w != null && w.equalsIgnoreCase(world) && box.contains(x, y, z);
    }

    /**
     * When it is to stand somewhere else ({@code /hcm reload} with another origin) it goes there and starts from nothing: what
     * stands at the old place is neither written to nor guarded any more, as the old house's blocks aren't.
     */
    private void at(Box now) {
        if (!now.equals(box)) {
            cancel();
            box = now;
            site = null;
            out = null;
            confirm = false;
            claimed = null;
            phase = Phase.WAITING;
        }
    }

    /**
     * Its box while its blocks are HCM's, for the other games' areas to keep clear of ({@link ClubhouseRegions}): built, being
     * built, or claimed at some earlier start; {@code null} when it was never built here (nothing is kept free for it).
     */
    Box held() {
        if (phase == Phase.READY || phase == Phase.BUILDING) {
            return box;
        }
        if (claimed == null) {
            try {
                String claim = host.meta(key);
                claimed = claim != null && claim.endsWith(ClubhouseRoom.claimText("", box));
            } catch (Exception e) {
                return null; // the database isn't there yet: asked again
            }
        }
        return claimed ? box : null;
    }

    /** What {@code rebuild} says it will do to this box. */
    String rebuildLine() {
        return "&7" + name + " goes there too (" + box.describe() + "): anything else in that box is cleared."
                + (phase == Phase.OUT ? " &eThere is none now: " + out : "");
    }

    /** {@code /hcm games clubhouse rebuild confirm}: from the start again, and claim it whatever is in it. */
    void again() {
        cancel();
        confirm = true;
        out = null;
        phase = Phase.WAITING;
    }

    /** Once a second. */
    void second(ClubhouseRoom room) {
        if (!belongs(room)) {
            if (phase != Phase.WAITING) {
                cancel();
                phase = Phase.WAITING;
                out = null;
            }
            if (room != null && room.open()) {
                confirm = false; // a house that has none: the word was for this rebuild, not for one weeks from now
            }
            return;
        }
        at(where(room));
        if (phase != Phase.WAITING || job != null || !turn(room)) {
            return;
        }
        world = room.world();
        WorldPort port = host.world(world);
        if (port == null) {
            return;
        }
        List<String> problems = host.regionProblems(box, world);
        if (problems != null && !problems.isEmpty()) {
            confirm = false;
            leaveOut("its box (" + box.describe() + ") can't be used: " + problems.get(0));
            return;
        }
        String claim;
        try {
            claim = host.meta(key);
        } catch (Exception e) {
            return; // the database isn't there: asked again in a second
        }
        boolean ours = ClubhouseRoom.claimText(world, box).equals(claim);
        if (!ours && confirm) {
            ours = claim();
        }
        confirm = false;
        if (ours) {
            build(port);
        } else if (phase == Phase.WAITING) {
            job = new BuildJob(port, box, null, BuildJob.Mode.SCAN);
            phase = Phase.SCANNING;
        }
    }

    private boolean claim() {
        try {
            host.meta(key, ClubhouseRoom.claimText(world, box));
            claimed = true;
            return true;
        } catch (Exception e) {
            host.logger().log(Level.WARNING, "Clubhouse: could not record the claim of " + name, e);
            leaveOut("its claim can't be written to the database");
            return false;
        }
    }

    private void build(WorldPort port) {
        for (Person p : host.people()) {
            if (p.in(world, box) && !visitor.test(p.id())) {
                host.toSafety(p.id(), world);
            }
        }
        if (site == null) {
            site = plan(box);
        }
        job = new BuildJob(port, box, site.plan(), BuildJob.Mode.CONVERGE);
        phase = Phase.BUILDING;
    }

    private void leaveOut(String why) {
        phase = Phase.OUT;
        if (!why.equals(out)) {
            host.logger().warning("Clubhouse: no " + name.replaceFirst("^the ", "") + " - " + why);
        }
        out = why;
    }

    /** One tick: its share of the build. */
    void tick() {
        if (job == null) {
            return;
        }
        WorldPort port = host.world(world);
        if (port == null) {
            cancel();
            phase = Phase.WAITING;
            return;
        }
        budget.begin(new DailySettings.Budget(ClubhouseRoom.BLOCKS_PER_TICK, ClubhouseRoom.BLOCKS_PER_TICK,
                ClubhouseRoom.BUILD_MS, ClubhouseRoom.BUILD_SNAPSHOTS, ClubhouseRoom.BUILD_LOADS, ClubhouseRoom.PAUSE_MSPT),
                host.anyoneOnline(), host.mspt());
        try {
            List<Person> here = new ArrayList<>();
            for (Person p : host.people()) {
                if (p.world() != null && p.world().equalsIgnoreCase(world)) {
                    here.add(p);
                }
            }
            job.tick(budget, ClubhouseRoom.BUILD_LOADS, here, host.now());
        } finally {
            budget.end();
        }
        if (job.done()) {
            BuildJob done = job;
            job = null;
            done.release();
            if (phase == Phase.BUILDING) {
                phase = Phase.READY;
                out = null;
                host.logger().info("Clubhouse: " + name + " is built and checked (" + box.describe() + ", " + done.writes()
                        + " blocks written)");
            } else if (done.found() > 0) {
                leaveOut("its box has " + done.found() + " block" + (done.found() == 1 ? "" : "s") + " that aren't the"
                        + " Clubhouse's" + (done.firstFound().isEmpty() ? "" : " (first at " + String.join(" ", done.firstFound())
                        + ")") + " - /hcm games clubhouse rebuild confirm clears them");
            } else if (claim()) {
                host.logger().info("Clubhouse: claimed the empty box (" + box.describe() + ") for " + name);
                build(port);
            }
        } else if (job.failed()) {
            String why = job.error();
            cancel();
            leaveOut("its check failed: " + why);
        }
    }

    private void cancel() {
        if (job != null) {
            job.release();
            job = null;
        }
    }

    void stop() {
        cancel();
        phase = Phase.WAITING;
    }

    String statusLine() {
        return name + ": " + switch (phase) {
            case WAITING -> "waiting for the house";
            case SCANNING -> "looking whether its box is empty";
            case BUILDING -> "being built and checked";
            case READY -> ready();
            case OUT -> "none - " + out;
        };
    }
}
