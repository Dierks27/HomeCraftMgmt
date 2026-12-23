package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.gen.dropper.DropMarks;
import com.dierks.homecraft.games.gen.dropper.DropSim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One group's drop together (0.68.0, the Dropper's group mode). Pure: ticks come from the caller, so every rule is
 * tested without a server; {@link DropperRun} asks it what to do and {@link DropsTogether} starts and ends it.
 *
 * <p><b>What "together" means in a shaft made for one.</b> Everyone is in the same shaft at the same time (fallers
 * can't push or block each other: the Dropper's own no-push team), each with their own run, and the group goes down
 * the levels TOGETHER:
 * <ul>
 *   <li>one 3-2-1 for everyone, begun when all of them stand on the first ledge ({@link #go});</li>
 *   <li>whoever splashes waits in the pool; the level is done when everyone has landed, or its wait after the first
 *       splash is over ({@link #released}; the longer the fall, the longer the wait: {@link #waits}), and then all of
 *       them go to the next ledge on the same tick;</li>
 *   <li>someone who hasn't landed by then is simply carried along with the others ({@link #carried}): a small child
 *       who keeps bonking is never left behind on level 1 and never holds the others for long. A level they were
 *       carried past means their own run has no time; when they landed at least half of the levels by themselves it is
 *       still a finish, with its star and its first-finish tokens ({@link DropperRun#helpedFinish});</li>
 *   <li>the last pool ends it for each as they land (or are carried), and the group reads who made it.</li>
 * </ul>
 * A run that landed every level by itself is a normal counted run (its clock ran through the waits, so it is never
 * faster than the same drops alone), once, under Time Trials' own rules and caps.
 *
 * <p><b>The Endless Dropper together</b> ({@link #endless}). The levels are counted by their number, never by shaft
 * ({@link #ENDLESS_LEVELS} of them, more than anyone falls in an evening), and the group has {@value EndlessDrop#HEARTS}
 * hearts between them. A level costs one only when it is done and NOBODY landed it without a bonk, so one player's bonks
 * can't end the go for the others, and anybody can save a level somebody else bonked. A level nobody lands at all costs
 * one each time EVERYBODY has bonked {@value #STUCK} more times on it, so a group can't be stuck on a hard one for ever
 * with all its hearts. The flags give a heart back as they do alone. When the hearts are gone the group's number stands
 * and everyone keeps falling for fun, until the leader starts a new go ({@link #newGo}): every run sees its number has
 * changed on the same tick and goes to the level it starts on. Someone who leaves drops out; the others keep the hearts.
 *
 * <p><b>Where it starts.</b> When the group has a flag ({@link #flag}) the leader is asked on the first ledge, before
 * the shared 3-2-1, as somebody alone is ({@link #asking}, {@link #pick}); after {@link #ASK_TICKS} with no answer it is
 * the top, where everybody has been and the week's tokens are.
 */
final class DropTogether {

    /** How many levels an endless drop counts. Past the last one nobody waits for anybody, and all goes on. */
    static final int ENDLESS_LEVELS = 1_000;

    /** After the first one stands on the ledge, the 3-2-1 waits this long for the rest (ticks). */
    static final long ARRIVE_TICKS = 200;
    /** Endless: once everyone is there, the leader has this long to say where from (ticks); then it is the top. */
    static final long ASK_TICKS = 600;
    /** Endless: a level nobody has landed costs a heart each time everybody has bonked this many more times on it. */
    static final int STUCK = 3;
    /** The wait gives this many falls, as {@link #waits} works it out, at the wait an owner has set. */
    static final int WAIT_FALLS = 7;
    /** What a try takes besides its fall: a look, and the step off the ledge (ticks). */
    static final int STEP_OFF = 20;
    /** The shipped wait ({@code drop_wait_seconds: 20}) in ticks: a longer or shorter one scales every level's. */
    static final long SHIPPED_WAIT = 400;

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
        /** Endless: the deepest level they got to by themselves, and the deepest a group they were in did (0: none). */
        long own;
        long team;
        long ms = -1;
        final boolean[] splashed;
        /** Endless: how often they bonked on each level before landing it. */
        final int[] bonks;

        Member(String name, int levels) {
            this.name = name;
            this.splashed = new boolean[levels];
            this.bonks = new int[levels];
        }

        boolean dropping() {
            return arrived && !left && !done;
        }
    }

    private final long lobbyId;
    private final String courseId;
    private final String courseName;
    private final int levels;
    /** How long the others have to land once the first one has, for each shaft (one for all of them). */
    private final long[] waits;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final long[] firstSplash;
    private final boolean[] released;
    /** Endless: the hearts each level has cost while nobody could land it. */
    private final int[] stuck;
    private long firstArrival = -1;
    private long goTick = -1;
    private boolean endedEarly;

    /** Whether the levels go on for ever, and there are hearts. */
    private final boolean endless;
    /** Which go this is, from 1; a run on an older one goes to {@link #startLevel}. */
    private int go = 1;
    private int startLevel = 1;
    /** Whether the leader is still to say where the first go starts, and the tick everybody was there to hear it. */
    private boolean asking;
    private long askedAt = -1;
    private int hearts = EndlessDrop.HEARTS;
    private boolean over;
    /** The last level done with hearts left in this go (0: none yet). */
    private int done;

    /**
     * @param levels    how many levels the Dropper has
     * @param names     who drops, in line-up order
     * @param waitTicks how long the others have to land once the first one has splashed
     */
    DropTogether(long lobbyId, String courseId, String courseName, int levels, Map<UUID, String> names, long waitTicks) {
        this(lobbyId, courseId, courseName, levels, names, new long[]{waitTicks});
    }

    /** {@link #DropTogether(long, String, String, int, Map, long)} with each level's own wait ({@link #waits}). */
    DropTogether(long lobbyId, String courseId, String courseName, int levels, Map<UUID, String> names, long[] waits) {
        this(lobbyId, courseId, courseName, levels, names, waits, false);
    }

    /**
     * An endless drop, from the top unless the leader is asked where from ({@link #ask}).
     *
     * @param waits each SHAFT's wait ({@link #waits}); a level waits as long as the shaft it is in
     */
    static DropTogether endless(long lobbyId, String courseId, String courseName, Map<UUID, String> names, long[] waits) {
        return new DropTogether(lobbyId, courseId, courseName, ENDLESS_LEVELS, names, waits, true);
    }

    private DropTogether(long lobbyId, String courseId, String courseName, int levels, Map<UUID, String> names,
                         long[] waits, boolean endless) {
        this.endless = endless;
        this.lobbyId = lobbyId;
        this.courseId = courseId;
        this.courseName = courseName;
        this.levels = Math.max(1, levels);
        this.waits = waits.clone();
        this.stuck = new int[this.levels];
        for (Map.Entry<UUID, String> e : names.entrySet()) {
            members.put(e.getKey(), new Member(e.getValue(), this.levels));
        }
        this.firstSplash = new long[this.levels];
        java.util.Arrays.fill(firstSplash, -1);
        this.released = new boolean[this.levels];
    }

    /**
     * How long the others have to land in each shaft of {@code c} once the first one has, in ticks: {@code base} ({@code
     * drop_wait_seconds}), and longer in a deep one, so that it is always about {@value #WAIT_FALLS} falls and never five
     * tries at a level that takes four seconds to fall.
     */
    static long[] waits(Course c, long base) {
        long[] out = new long[DropperLayout.levels(c)];
        for (int i = 0; i < out.length; i++) {
            double drop = DropperLayout.ledgeOf(c, i).y() - DropMarks.surface(DropperLayout.poolOf(c, i));
            long falls = WAIT_FALLS * (long) (DropSim.fallTicks(Math.max(1, (int) Math.rint(drop))) + STEP_OFF);
            out[i] = Math.max(base, base * falls / SHIPPED_WAIT);
        }
        return out;
    }

    /** {@code level}'s (0-based) wait, in ticks. */
    long waitTicks(int level) {
        int at = endless ? EndlessDrop.shaft(level + 1, waits.length) : Math.min(level, waits.length - 1);
        return Math.max(20, waits[at]);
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
     * they get there). While the leader is asked where from it doesn't begin: {@link #ASK_TICKS} with no answer means
     * the top.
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
        boolean here = allArrived() || tick - firstArrival >= ARRIVE_TICKS;
        if (asking) {
            if (here && askedAt < 0) {
                askedAt = tick;
            }
            if (askedAt >= 0 && tick - askedAt >= ASK_TICKS) {
                from(1);
            }
            return false;
        }
        if (goTick < 0 && here) {
            goTick = tick;
        }
        return goTick >= 0 && tick >= goTick;
    }

    /** Endless: the leader is to say where the first go starts, when the group has a flag; from the top when it hasn't. */
    void ask() {
        asking = endless && goTick < 0 && flag() > 1;
    }

    /** Whether the leader is still to say where the go starts. */
    boolean asking() {
        return asking;
    }

    /** Endless: the leader says the first go starts on level {@code from} (1-based). False when it isn't theirs to say. */
    boolean pick(UUID by, int from) {
        if (!asking || !leads(by)) {
            return false;
        }
        from(from);
        return true;
    }

    /** The first go starts on level {@code from}: everybody goes to its ledge, and the 3-2-1 waits for them there again. */
    private void from(int from) {
        asking = false;
        startLevel = Math.max(1, from);
        firstArrival = -1;
        for (Member m : members.values()) {
            m.arrived = false;
        }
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
        if (all || endedEarly || tick - firstSplash[level] >= waitTicks(level)) {
            released[level] = true;
            if (endless) {
                settle(level);
            }
        }
        return released[level];
    }

    // ---- endless: the group's hearts ------------------------------------------------------------------------

    /**
     * Endless: {@code id} bonked on {@code level} (0-based) before landing it. It costs nothing by itself: whether the
     * level costs a heart is known once it is done ({@link #settle}), or once everybody has bonked {@link #STUCK} times
     * more on it with nobody down.
     */
    void bonked(UUID id, int level) {
        Member m = members.get(id);
        if (m == null || level < 0 || level >= levels || m.splashed[level]) {
            return;
        }
        m.bonks[level]++;
        if (!endless || over || firstSplash[level] >= 0) {
            return;
        }
        int least = Integer.MAX_VALUE;
        for (Member one : members.values()) {
            if (one.dropping()) {
                least = Math.min(least, one.bonks[level]);
            }
        }
        if (least != Integer.MAX_VALUE && least / STUCK > stuck[level]) {
            stuck[level]++;
            over = --hearts <= 0;
        }
    }

    /**
     * {@code level} is done, once: a heart when nobody landed it clean (unless it has cost one already), a heart back on
     * a flag, the group's number.
     */
    private void settle(int level) {
        if (over) {
            return;
        }
        boolean clean = false;
        for (Member m : members.values()) {
            clean |= m.splashed[level] && m.bonks[level] == 0;
        }
        if (!clean && stuck[level] == 0 && --hearts <= 0) {
            over = true;
            return;
        }
        done = level + 1;
        if (EndlessDrop.givesHeart(done) && hearts < EndlessDrop.HEARTS) {
            hearts++;
        }
    }

    boolean endless() {
        return endless;
    }

    /** The hearts the group has left. */
    int hearts() {
        return hearts;
    }

    /** Whether the go is over (the hearts are gone); everyone falls on for fun. */
    boolean goOver() {
        return over;
    }

    /** The last level the group did in this go with hearts left (1-based), 0 before its first. */
    int done() {
        return done;
    }

    /** How deep the go got: the level the group was on when its hearts went (or is on now). */
    int reached() {
        return done > 0 ? done + 1 : startLevel;
    }

    /** {@link #reached} once the group has done a level in this go, else 0: what stands on the boards. */
    int depth() {
        return done > 0 ? done + 1 : 0;
    }

    /** Which go it is, from 1. */
    int goNumber() {
        return go;
    }

    /** The level (1-based) this go started on. */
    int startLevel() {
        return startLevel;
    }

    /** Whether {@code id} leads now: the first in the line-up who is still dropping. */
    boolean leads(UUID id) {
        for (Map.Entry<UUID, Member> e : members.entrySet()) {
            if (!e.getValue().left && !e.getValue().done) {
                return e.getKey().equals(id);
            }
        }
        return false;
    }

    /** The name of whoever leads now, or "" for nobody. */
    String leaderName() {
        for (Map.Entry<UUID, Member> e : members.entrySet()) {
            if (leads(e.getKey())) {
                return e.getValue().name;
            }
        }
        return "";
    }

    /** How deep {@code id} has been: {@code own} by themselves, {@code team} in a group (levels, 0 for none). */
    void deepest(UUID id, long own, long team) {
        Member m = members.get(id);
        if (m != null) {
            m.own = Math.max(m.own, own);
            m.team = Math.max(m.team, team);
        }
    }

    /**
     * The level the group's deepest flag starts a go on (1: the top): as deep as every one of those still dropping has
     * been, by themselves or, all of them, with a group.
     */
    int flag() {
        long own = Long.MAX_VALUE;
        long team = Long.MAX_VALUE;
        for (Member m : members.values()) {
            if (!m.left && !m.done) {
                own = Math.min(own, m.own);
                team = Math.min(team, m.team);
            }
        }
        return own == Long.MAX_VALUE ? 1 : EndlessDrop.flag(Math.max(own, team));
    }

    /**
     * Endless: {@code by} starts a new go from level {@code from} (1-based), every heart back: only the leader, and
     * only once this go is over. False when they can't.
     */
    boolean newGo(UUID by, int from) {
        if (!endless || !over || !leads(by)) {
            return false;
        }
        go++;
        startLevel = Math.max(1, from);
        hearts = EndlessDrop.HEARTS;
        over = false;
        done = 0;
        java.util.Arrays.fill(firstSplash, -1);
        java.util.Arrays.fill(released, false);
        for (Member m : members.values()) {
            java.util.Arrays.fill(m.splashed, false);
            java.util.Arrays.fill(m.bonks, 0);
        }
        java.util.Arrays.fill(stuck, 0);
        return true;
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
        return (int) Math.max(0, (waitTicks(level) - (tick - firstSplash[level]) + 19) / 20);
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
