package com.dierks.homecraft.command;

import com.dierks.homecraft.command.GamesCheck.Line;

import java.util.List;

/**
 * Rosebell Castle's rows in {@code /hcm games check}: whether it is on, whether its box may stand where it is (Fresh
 * Courses' areas, the kept courses, the Clubhouse, the arena, the playroom, hand-built courses, the world), whether the
 * box is claimed, and whether the castle closed itself.
 *
 * <p>Pure, like {@link LavaCheck}: the facts come in ({@link GamesCheckLive}), and only the rules and the words are here.
 * Read-only.
 */
final class CastleCheck {

    /**
     * The castle as the check reads it.
     *
     * @param enabled     {@code games.enabled} and {@code games.castle.enabled}
     * @param world       its world ({@code games.fresh.world}, or the first Games world); {@code ""} for none
     * @param worldLoaded that world is loaded
     * @param box         where the box is, for admins
     * @param problems    why the box can't be used there, empty when it can
     * @param claim       the claim's state ({@code gen.castle.claim})
     * @param closed      why the running castle closed itself, or {@code null}
     * @param ready       it is built and checked (visitors may come in)
     */
    record Facts(boolean enabled, String world, boolean worldLoaded, String box, List<String> problems,
                 ArenaCheck.Claim claim, String closed, boolean ready) {

        Facts {
            world = world == null ? "" : world;
            problems = List.copyOf(problems == null ? List.of() : problems);
        }
    }

    private static final String ORIGIN = "move it with games.castle.origin";

    private CastleCheck() {
    }

    /** The castle's lines, in order. */
    static void rows(Facts f, List<Line> out) {
        if (f == null || !f.enabled()) {
            out.add(Line.ok("Rosebell Castle is off - nothing to check (it needs games.enabled and games.castle.enabled)"));
            return;
        }
        if (f.world().isBlank()) {
            out.add(Line.fail("Rosebell Castle has no world", "list a Games world in games.worlds, or set"
                    + " games.fresh.world"));
            return;
        }
        if (!f.worldLoaded()) {
            out.add(Line.fail("Rosebell Castle's world '" + f.world() + "' isn't loaded",
                    "make it with Multiverse, or fix games.fresh.world"));
            return;
        }
        int before = out.size();
        for (String p : f.problems()) {
            out.add(Line.fail("Rosebell Castle's box (" + f.box() + "): " + p, ORIGIN));
        }
        if (f.claim() == ArenaCheck.Claim.MOVED) {
            out.add(Line.warn("Rosebell Castle's box was claimed at another place",
                    "those old blocks are left as they are: clear them by hand. The new box is checked before it is used"));
        } else if (f.claim() == ArenaCheck.Claim.UNKNOWN) {
            out.add(Line.warn("Couldn't read Rosebell Castle's claim", "see the console, then run the check again"));
        }
        if (f.closed() != null && f.problems().isEmpty()) {
            boolean foreign = f.closed().contains("claim confirm");
            out.add(Line.fail("Rosebell Castle is closed: " + f.closed(), foreign
                    ? "/hcm games castle claim confirm clears them (or " + ORIGIN + ")"
                    : "see /hcm games castle status; /hcm games castle rebuild opens it again"));
        }
        if (out.size() == before) {
            out.add(Line.ok("Rosebell Castle: box fits (" + f.box() + "), "
                    + (f.claim() == ArenaCheck.Claim.CLAIMED ? "claimed" : "empty (claimed at its first build)")
                    + (f.ready() ? ", castle ready" : ", castle being built")));
        }
    }
}
