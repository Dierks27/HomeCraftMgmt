package com.dierks.homecraft.games.trial;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One group's drop together (0.67.0, the Dropper's group mode). Pure: ticks come from the caller, so every rule is
 * tested without a server; {@link DropperRun} asks it what to do and {@link DropsTogether} starts and ends it.
 *
 * <p><b>What "together" means in a shaft made for one.</b> Everyone is in the same shaft at the same time (fallers
 * can't push or block each other: the Dropper's own no-push team), each with their own run, and the group goes down
 * the levels TOGETHER:
 * <ul>
 *   <li>one 3-2-1 for everyone, begun when all of them stand on the first ledge ({@link #go});</li>
 *   <li>whoever splashes waits in the pool; the level is done when everyone has landed, or {@code waitTicks} after
 *       the first splash ({@link #released}), and then all of them go to the next ledge on the same tick;</li>
 *   <li>someone who hasn't landed by then is simply carried along with the others ({@link #carried}): a small child
 *       who keeps bonking is never left behind on level 1 and never holds the others for long. A level they were
 *       carried past means their own run isn't timed or counted; nothing else changes for them;</li>
 *   <li>the last pool ends it for each as they land (or are carried), and the group reads who made it.</li>
 * </ul>
 * A run that landed every level by itself is a normal counted run (its clock ran through the waits, so it is never
 * faster than the same drops alone), once, under Time Trials' own rules and caps.
 */
final class DropTogether {

    /** After the first one stands on the ledge, the 3-2-1 waits this long for the rest (ticks). */
    static final long ARRIVE_TICKS = 200;

    /** One line of what the group reads at the end. */
    record Line(UUID id, String name, long ms, boolean counted, boolean carried, boolean left) {
    }

    private static final class Member {
        final String name;
        boolean arrived;
        boolean left;
        boolean done;
        boolean carried;
        boolean counted;
        long ms = -1;
        final boolean[] splashed;

        Member(String name, int levels) {
            this.name = name;
            this.splashed = new boolean[levels];
        }

        boolean dropping() {
            return arrived && !left && !done;
        }
    }

    private final long lobbyId;
    private final String courseId;
    private final String courseName;
    private final int levels;
    private final long waitTicks;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final long[] firstSplash;
    private final boolean[] released;
    private long firstArrival = -1;
    private long goTick = -1;
    private boolean endedEarly;

    /**
     * @param levels    how many levels the Dropper has
     * @param names     who drops, in line-up order
     * @param waitTicks how long the others have to land once the first one has splashed
     */
    DropTogether(long lobbyId, String courseId, String courseName, int levels, Map<UUID, String> names, long waitTicks) {
        this.lobbyId = lobbyId;
        this.courseId = courseId;
        this.courseName = courseName;
        this.levels = Math.max(1, levels);
        this.waitTicks = Math.max(20, waitTicks);
        for (Map.Entry<UUID, String> e : names.entrySet()) {
            members.put(e.getKey(), new Member(e.getValue(), this.levels));
        }
        this.firstSplash = new long[this.levels];
        java.util.Arrays.fill(firstSplash, -1);
        this.released = new boolean[this.levels];
    }

    long lobbyId() {
        return lobbyId;
    }

    String courseId() {
        return courseId;
    }

    String courseName() {
        return courseName;
    }

    boolean has(UUID id) {
        return members.containsKey(id);
    }

    // ---- the start ----------------------------------------------------------------------------------------

    /**
     * {@code id} stands on the first ledge at {@code tick}: whether their 3-2-1 may count now. It begins for everyone
     * on the tick the last of them arrives, or {@link #ARRIVE_TICKS} after the first (a straggler then starts when
     * they get there).
     */
    boolean go(UUID id, long tick) {
        Member m = members.get(id);
        if (m == null || m.left) {
            return true; // not one of ours: nothing to wait for
        }
        if (!m.arrived) {
            m.arrived = true;
            if (firstArrival < 0) {
                firstArrival = tick;
            }
        }
        if (goTick < 0 && (allArrived() || tick - firstArrival >= ARRIVE_TICKS)) {
            goTick = tick;
        }
        return goTick >= 0 && tick >= goTick;
    }

    private boolean allArrived() {
        for (Member m : members.values()) {
            if (!m.left && !m.arrived) {
                return false;
            }
        }
        return true;
    }

    // ---- level by level -----------------------------------------------------------------------------------

    /** {@code id} landed in {@code level}'s pool (0-based) at {@code tick}. */
    void splashed(UUID id, int level, long tick) {
        Member m = members.get(id);
        if (m == null || level < 0 || level >= levels) {
            return;
        }
        m.splashed[level] = true;
        if (firstSplash[level] < 0) {
            firstSplash[level] = tick;
        }
    }

    /** Whether {@code id} has landed in {@code level}'s pool (or was carried past it). */
    boolean landed(UUID id, int level) {
        Member m = members.get(id);
        return m == null || level < 0 || level >= levels || m.splashed[level];
    }

    /**
     * Whether {@code level} is done for the group at {@code tick}: everyone still dropping has landed in its pool, or
     * the wait since its first splash is over (or the leader ended the drop). Once done it stays done.
     */
    boolean released(int level, long tick) {
        if (level < 0 || level >= levels) {
            return true;
        }
        if (released[level]) {
            return true;
        }
        if (firstSplash[level] < 0 && !endedEarly) {
            return false;
        }
        boolean all = true;
        for (Member m : members.values()) {
            if (m.dropping() && !m.splashed[level]) {
                all = false;
                break;
            }
        }
        if (all || endedEarly || tick - firstSplash[level] >= waitTicks) {
            released[level] = true;
        }
        return released[level];
    }

    /** {@code id} was carried past {@code level} with the others: it counts as landed; their run isn't counted. */
    void carried(UUID id, int level) {
        Member m = members.get(id);
        if (m != null && level >= 0 && level < levels) {
            m.splashed[level] = true;
            m.carried = true;
        }
    }

    /** Seconds left before the group moves on from {@code level} without waiting any longer (0: any moment). */
    int secondsLeft(int level, long tick) {
        if (level < 0 || level >= levels || firstSplash[level] < 0) {
            return -1;
        }
        return (int) Math.max(0, (waitTicks - (tick - firstSplash[level]) + 19) / 20);
    }

    /** The names of everyone still dropping who hasn't landed in {@code level}'s pool. */
    List<String> waitingFor(int level) {
        List<String> out = new ArrayList<>();
        if (level < 0 || level >= levels) {
            return out;
        }
        for (Member m : members.values()) {
            if (m.dropping() && !m.splashed[level]) {
                out.add(m.name);
            }
        }
        return out;
    }

    // ---- the end ------------------------------------------------------------------------------------------

    /** {@code id}'s run finished: its time, and whether it counted. */
    void finished(UUID id, long ms, boolean counted) {
        Member m = members.get(id);
        if (m != null && !m.done) {
            m.done = true;
            m.ms = ms;
            m.counted = counted;
        }
    }

    /** {@code id} is gone (left the game, the server, or never got there). */
    void left(UUID id) {
        Member m = members.get(id);
        if (m != null && !m.done) {
            m.left = true;
        }
    }

    /** The leader ended it: every level is done at once, so everyone is carried to the end. */
    void endNow() {
        endedEarly = true;
    }

    boolean endedEarly() {
        return endedEarly;
    }

    /** Whether it is over: nobody is dropping (or on their way) any more. */
    boolean over() {
        for (Member m : members.values()) {
            if (!m.done && !m.left) {
                return false;
            }
        }
        return true;
    }

    /** The names of everyone still dropping (or on their way). */
    List<String> still() {
        List<String> out = new ArrayList<>();
        for (Member m : members.values()) {
            if (!m.done && !m.left) {
                out.add(m.name);
            }
        }
        return out;
    }

    /** Whether {@code id} was carried past a level. */
    boolean wasCarried(UUID id) {
        Member m = members.get(id);
        return m != null && m.carried;
    }

    /** What the group reads at the end: those who landed every level by time, then those carried, then who left. */
    List<Line> lines() {
        List<Line> out = new ArrayList<>();
        for (Map.Entry<UUID, Member> e : members.entrySet()) {
            Member m = e.getValue();
            out.add(new Line(e.getKey(), m.name, m.ms, m.done && m.counted, m.carried, !m.done));
        }
        out.sort(java.util.Comparator.comparingInt((Line l) -> l.left() ? 2 : l.carried() || !l.counted() ? 1 : 0)
                .thenComparingLong(l -> l.ms() < 0 ? Long.MAX_VALUE : l.ms()));
        return out;
    }

    /** One line for chat. */
    static String chatLine(Line l) {
        if (l.left()) {
            return "&f" + l.name() + " &7- left";
        }
        if (l.carried()) {
            return "&f" + l.name() + " &a- made it, with a little help";
        }
        return "&f" + l.name() + " &7" + TrialText.time(l.ms()) + (l.counted() ? "" : " &8(not counted)");
    }
}
