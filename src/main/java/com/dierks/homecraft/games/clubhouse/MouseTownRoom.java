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
 * Mouse Town's box under the great house ({@link MouseTown}): claimed, built and checked on its own, as each part of the
 * house was ({@link ClubhouseRoom}), once the house over it stands. It must be clear of every other games area and inside
 * the world's height; it is counted first and claimed only when it is empty. Anything in its way and there is no town: the
 * console says why once, nothing of anyone's is touched, and the house is the same without it. Every start checks it
 * again and puts back what is missing. An owner-built Clubhouse, a lower one and one without its Party Room have none.
 *
 * <p>Main thread only; pure apart from the {@link RoomHost}.
 */
final class MouseTownRoom {

    /** Where its claim is kept, as the house's ({@link ClubhouseRoom#claimText(String, Box)}). */
    static final String CLAIM_KEY = ClubhouseRoom.META_PREFIX + "mice.claim";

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

    MouseTownRoom(RoomHost host, ClubhouseSettings settings) {
        this.host = host;
        this.box = settings.miceBox();
        this.budget = new BuildBudget(host::nanoTime);
    }

    void visitors(Predicate<UUID> isVisitor) {
        visitor = isVisitor;
    }

    Box box() {
        return box;
    }

    /** The town while it stands and was checked, else {@code null}. */
    ClubhouseSite site() {
        return phase == Phase.READY ? site : null;
    }

    boolean open() {
        return phase == Phase.READY;
    }

    /** Whether its blocks are HCM's to look after (being built, or standing). */
    boolean guards(String w, int x, int y, int z) {
        return (phase == Phase.READY || phase == Phase.BUILDING) && w != null && w.equalsIgnoreCase(world) && box.contains(x, y, z);
    }

    /** Whether {@code room} is a house that has a town: the great one, HCM's own, its Party Room built. */
    static boolean wanted(ClubhouseRoom room) {
        return room != null && room.open() && !room.hand() && room.site() != null && ClubhousePlanner.high(room.site().box())
                && room.miniWorld() != null;
    }

    /**
     * The town lies under the house, so when the house is built somewhere else ({@code /hcm reload} with another origin) it
     * goes with it and starts from nothing: what stood under the old place is neither written to nor guarded any more, as
     * the old house's blocks aren't.
     */
    private void under(Box house) {
        Box now = MouseTown.under(house);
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
                String claim = host.meta(CLAIM_KEY);
                claimed = claim != null && claim.endsWith(ClubhouseRoom.claimText("", box));
            } catch (Exception e) {
                return null; // the database isn't there yet: asked again
            }
        }
        return claimed ? box : null;
    }

    /** What {@code rebuild} says it will do to the box below, when the house has a town (or would have one). */
    String rebuildLine() {
        return "&7Mouse Town goes under it (" + box.describe() + "): anything else in that box is cleared too."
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
        if (!wanted(room)) {
            if (phase != Phase.WAITING) {
                cancel();
                phase = Phase.WAITING;
                out = null;
            }
            if (room != null && room.open()) {
                confirm = false; // a house that has no town: the word was for this rebuild, not for one weeks from now
            }
            return;
        }
        under(room.site().box());
        if (phase != Phase.WAITING || job != null) {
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
            claim = host.meta(CLAIM_KEY);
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
            host.meta(CLAIM_KEY, ClubhouseRoom.claimText(world, box));
            claimed = true;
            return true;
        } catch (Exception e) {
            host.logger().log(Level.WARNING, "Clubhouse: could not record Mouse Town's claim", e);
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
            site = MouseTown.plan(box);
        }
        job = new BuildJob(port, box, site.plan(), BuildJob.Mode.CONVERGE);
        phase = Phase.BUILDING;
    }

    private void leaveOut(String why) {
        phase = Phase.OUT;
        if (!why.equals(out)) {
            host.logger().warning("Clubhouse: no Mouse Town under it - " + why);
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
                host.logger().info("Clubhouse: Mouse Town is built and checked (" + box.describe() + ", " + done.writes()
                        + " blocks written)");
            } else if (done.found() > 0) {
                leaveOut("its box has " + done.found() + " block" + (done.found() == 1 ? "" : "s") + " that aren't the"
                        + " Clubhouse's" + (done.firstFound().isEmpty() ? "" : " (first at " + String.join(" ", done.firstFound())
                        + ")") + " - /hcm games clubhouse rebuild confirm clears them");
            } else if (claim()) {
                host.logger().info("Clubhouse: claimed the empty box under it (" + box.describe() + ") for Mouse Town");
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
        return switch (phase) {
            case WAITING -> "Mouse Town: waiting for the house";
            case SCANNING -> "Mouse Town: looking whether its box is empty";
            case BUILDING -> "Mouse Town: being built and checked";
            case READY -> "Mouse Town: open (" + box.describe() + ", " + TownPlaces.PLACES.size() + " hiding places)";
            case OUT -> "Mouse Town: none - " + out;
        };
    }
}
