package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One round of Hide and Seek (0.61.0; pure: the clock comes in): who seeks, who hides, who has been found, and where the
 * round is.
 *
 * <ol>
 *   <li><b>Counting</b> ({@link Phase#COUNT}): the seeker is kept still with their eyes covered while everyone hides.</li>
 *   <li><b>Seeking</b> ({@link Phase#SEEK}): the seeker looks. A hider who is found ({@link #find}) helps look for the
 *   others (with {@code foundHelps}; else they watch).</li>
 *   <li><b>The end</b> ({@link Phase#END}): everyone found ({@link Outcome#ALL_FOUND}), the time up (or, three seconds after
 *   the last player was found, an NPC looking for NPCs only while they all sit out) and the hiders still hidden win ({@link Outcome#TIME_UP}), or too few left to play ({@link Outcome#TOO_FEW}); a short celebration, then
 *   {@link Phase#DONE}.</li>
 * </ol>
 *
 * <p>A player who leaves ({@link #leave}) is just out: the round goes on without them. A seeker who leaves hands the
 * seeking to the first real player found, or the round ends when there is none; when no hider is left hidden it ends
 * as if they were all found; when no real player is left (only NPC helpers) it ends at once.
 */
public final class HideRound {

    /** Where the round is. */
    public enum Phase {
        COUNT, SEEK, END, DONE
    }

    /** What a member is now. */
    public enum Role {
        SEEKER, HIDER, FOUND, OUT
    }

    /** How the round ended ({@link #NONE} while it hasn't). */
    public enum Outcome {
        NONE, ALL_FOUND, TIME_UP, TOO_FEW
    }

    /** Something that happened, for the live game to show (sounds, titles, sparkles). */
    public record Event(Kind kind, UUID who, UUID by) {

        /** What happened. */
        public enum Kind {
            /** The count is over: the seeker looks. */
            SEEKING,
            /** {@code who} was found by {@code by}. */
            FOUND,
            /** {@code who} seeks now (the seeker left). */
            NEW_SEEKER,
            /** The round ended ({@link #outcome()} says how). */
            ENDED,
            /** The celebration is over: everything is put back. */
            DONE
        }
    }

    /** One member: a real player or an NPC helper. */
    public static final class Member {
        private final UUID id;
        private final String name;
        private final boolean npc;
        private Role role;
        private UUID foundBy;
        private long foundAt = -1;

        Member(UUID id, String name, boolean npc, Role role) {
            this.id = id;
            this.name = name;
            this.npc = npc;
            this.role = role;
        }

        public UUID id() {
            return id;
        }

        public String name() {
            return name;
        }

        public boolean npc() {
            return npc;
        }

        public Role role() {
            return role;
        }

        /** Who found them, or {@code null}. */
        public UUID foundBy() {
            return foundBy;
        }

        /** When they were found (the clock's ms), or -1. */
        public long foundAt() {
            return foundAt;
        }
    }

    /** Someone in the round, as it starts. */
    public record Cast(UUID id, String name, boolean npc) {
    }

    /**
     * How long someone just found sees what happens now (ms), {@link HideAndSeek}'s picture and "Found you!": a round
     * with only NPCs left playing ends no sooner.
     */
    static final long FOUND_SHOW_MS = 3_000;

    private final HideArea area;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final long countMs;
    private final long seekMs;
    private final long endMs;
    private final boolean foundHelps;
    private final SkillLevel skill;
    private UUID seeker;
    private Phase phase = Phase.COUNT;
    private long phaseAt;
    private long seekStartedAt = -1;
    private Outcome outcome = Outcome.NONE;

    /**
     * A round starting now, counting.
     *
     * @param seeker who seeks
     * @param hiders who hide (at least one)
     */
    public HideRound(HideArea area, Cast seeker, List<Cast> hiders, long now, long countMs, long seekMs, long endMs,
                     boolean foundHelps) {
        this(area, seeker, hiders, now, countMs, seekMs, endMs, foundHelps, SkillLevel.EASY);
    }

    /** {@link #HideRound(HideArea, Cast, List, long, long, long, long, boolean)} at a skill level (0.68.0). */
    public HideRound(HideArea area, Cast seeker, List<Cast> hiders, long now, long countMs, long seekMs, long endMs,
                     boolean foundHelps, SkillLevel skill) {
        this.skill = skill == null ? SkillLevel.EASY : skill;
        if (seeker == null || hiders == null || hiders.isEmpty()) {
            throw new IllegalArgumentException("a round needs a seeker and a hider");
        }
        this.area = area == null ? HideArea.PARTY : area;
        this.countMs = Math.max(0, countMs);
        this.seekMs = Math.max(1, seekMs);
        this.endMs = Math.max(0, endMs);
        this.foundHelps = foundHelps;
        this.seeker = seeker.id();
        members.put(seeker.id(), new Member(seeker.id(), seeker.name(), seeker.npc(), Role.SEEKER));
        for (Cast h : hiders) {
            if (h != null && !members.containsKey(h.id())) {
                members.put(h.id(), new Member(h.id(), h.name(), h.npc(), Role.HIDER));
            }
        }
        if (members.size() < 2) {
            throw new IllegalArgumentException("a round needs a hider who isn't the seeker");
        }
        this.phaseAt = now;
    }

    // ---- reading it -------------------------------------------------------------------------------------------

    public HideArea area() {
        return area;
    }

    public Phase phase() {
        return phase;
    }

    /** Whether someone found helps look for the others in this round (else they sit out and watch). */
    public boolean foundHelps() {
        return foundHelps;
    }

    /** How clever this round's NPC helpers are, and how much the game hints. */
    public SkillLevel skill() {
        return skill;
    }

    /** Whether {@code id} was found and is sitting out: watching from home, not looking (never with {@code foundHelps}). */
    public boolean watching(UUID id) {
        return satOut(id) && playing();
    }

    /** Whether {@code id} was found and sat out, the round still going or over: not one of the hiders who won. */
    public boolean satOut(UUID id) {
        Member m = member(id);
        return m != null && m.role == Role.FOUND && !foundHelps;
    }

    public Outcome outcome() {
        return outcome;
    }

    /** Who seeks now. */
    public UUID seeker() {
        return seeker;
    }

    public Member member(UUID id) {
        return id == null ? null : members.get(id);
    }

    /** Whether {@code id} is in the round and not out. */
    public boolean in(UUID id) {
        Member m = member(id);
        return m != null && m.role != Role.OUT;
    }

    /** Everyone who was ever in it, in order (the seeker first). */
    public List<Member> members() {
        return List.copyOf(members.values());
    }

    /** Whether the seeker is an NPC. */
    public boolean npcSeeker() {
        Member m = members.get(seeker);
        return m != null && m.npc;
    }

    /** The hiders still hidden. */
    public List<Member> hidden() {
        List<Member> out = new ArrayList<>();
        for (Member m : members.values()) {
            if (m.role == Role.HIDER) {
                out.add(m);
            }
        }
        return out;
    }

    /** Who may find a hider now: the seeker and, with {@code foundHelps}, everyone found (none outside the seeking). */
    public List<Member> finders() {
        List<Member> out = new ArrayList<>();
        if (phase != Phase.SEEK) {
            return out;
        }
        for (Member m : members.values()) {
            if (canFind(m.id)) {
                out.add(m);
            }
        }
        return out;
    }

    /** Whether {@code id} may find a hider now. */
    public boolean canFind(UUID id) {
        Member m = member(id);
        if (phase != Phase.SEEK || m == null) {
            return false;
        }
        return m.role == Role.SEEKER || (foundHelps && m.role == Role.FOUND);
    }

    /** Whether {@code id} is kept still with their eyes covered now: the seeker, while counting. */
    public boolean counting(UUID id) {
        return phase == Phase.COUNT && id != null && id.equals(seeker);
    }

    /** Whether the round is going (counting or seeking): everyone in it is kept in its area. */
    public boolean playing() {
        return phase == Phase.COUNT || phase == Phase.SEEK;
    }

    /** How long the phase has left (ms; 0 once over). */
    public long left(long now) {
        long len = switch (phase) {
            case COUNT -> countMs;
            case SEEK -> seekMs;
            case END -> endMs;
            case DONE -> 0;
        };
        return Math.max(0, phaseAt + len - now);
    }

    /** How long the seeking has gone on (ms; 0 before it starts). */
    public long seeking(long now) {
        return seekStartedAt < 0 ? 0 : Math.max(0, now - seekStartedAt);
    }

    /** How far the seeking has gone, 0 to 1 (0 before it starts). */
    public double progress(long now) {
        return Math.min(1.0, seeking(now) / (double) seekMs);
    }

    public long seekMs() {
        return seekMs;
    }

    /** Whether any real player is still in it. */
    public boolean anyReal() {
        for (Member m : members.values()) {
            if (!m.npc && m.role != Role.OUT) {
                return true;
            }
        }
        return false;
    }

    // ---- moving on --------------------------------------------------------------------------------------------

    /** The clock moved on to {@code now}: what happened. */
    public List<Event> tick(long now) {
        List<Event> out = new ArrayList<>();
        if (phase == Phase.COUNT && now >= phaseAt + countMs) {
            phase = Phase.SEEK;
            phaseAt = now;
            seekStartedAt = now;
            out.add(new Event(Event.Kind.SEEKING, seeker, null));
        }
        if (phase == Phase.SEEK) {
            if (hidden().isEmpty()) {
                end(Outcome.ALL_FOUND, now, out);
            } else if (now >= phaseAt + seekMs || onlyNpcsLeft(now)) {
                end(Outcome.TIME_UP, now, out);
            }
        }
        if (phase == Phase.END && now >= phaseAt + endMs) {
            phase = Phase.DONE;
            phaseAt = now;
            out.add(new Event(Event.Kind.DONE, null, null));
        }
        return out;
    }

    /**
     * Whether nobody real is playing any more: an NPC looks, only NPCs still hide, and the found sit out. The round ends
     * then (those still hidden show where they were), so no child is kept on the dance floor while helpers look for
     * helpers; but not before whoever was found last has seen that they were ({@link #FOUND_SHOW_MS}).
     */
    private boolean onlyNpcsLeft(long now) {
        if (foundHelps || !npcSeeker() || !hidden().stream().allMatch(Member::npc)) {
            return false;
        }
        for (Member m : members.values()) {
            if (!m.npc && m.role == Role.FOUND && now < m.foundAt + FOUND_SHOW_MS) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@code finder} found {@code hider} (a tap, or near enough and seen): only while seeking, only someone who may find,
     * only a hider still hidden. The last one found ends the round.
     */
    public List<Event> find(UUID hider, UUID finder, long now) {
        List<Event> out = new ArrayList<>();
        Member h = member(hider);
        if (!canFind(finder) || h == null || h.role != Role.HIDER || hider.equals(finder)) {
            return out;
        }
        h.role = Role.FOUND;
        h.foundBy = finder;
        h.foundAt = now;
        out.add(new Event(Event.Kind.FOUND, hider, finder));
        if (hidden().isEmpty()) {
            end(Outcome.ALL_FOUND, now, out);
        }
        return out;
    }

    /**
     * Plan 20, "Come out, come out!": {@code who} gives up looking {@value HideRules#CALL_AFTER_MS} ms or more into the
     * seeking; or "Here I am!": a child has hidden from a helper long enough. The round ends as if the time were up: the
     * hiders win, and only then does anybody still hidden show where.
     */
    public List<Event> callOut(UUID who, long now) {
        List<Event> out = new ArrayList<>();
        if (mayCallOut(who, now)) {
            end(Outcome.TIME_UP, now, out);
        }
        return out;
    }

    /**
     * Whether {@code id} may end the looking now: whoever looks, and, while a helper looks, a player still hidden (nobody
     * real is robbed of the finding, and no child has to stand in a cupboard till the clock runs out).
     */
    public boolean mayCallOut(UUID id, long now) {
        return (canFind(id) || hidesFromNpc(id)) && !hidden().isEmpty() && seeking(now) >= HideRules.CALL_AFTER_MS;
    }

    /** Whether {@code id} is a player still hidden while a helper looks. */
    public boolean hidesFromNpc(UUID id) {
        Member m = member(id);
        return phase == Phase.SEEK && npcSeeker() && m != null && !m.npc && m.role == Role.HIDER;
    }

    /** How many came to hide and how many of them were found. */
    public int[] faces() {
        int all = 0;
        int found = 0;
        for (Member m : members.values()) {
            if (m.foundAt >= 0 || m.role == Role.HIDER) {
                all++;
                found += m.foundAt >= 0 ? 1 : 0;
            }
        }
        return new int[]{found, all};
    }

    /** {@code id} left (the Clubhouse, the server, or an NPC went home): out of the round, which goes on if it can. */
    public List<Event> leave(UUID id, long now) {
        List<Event> out = new ArrayList<>();
        Member m = member(id);
        if (m == null || m.role == Role.OUT) {
            return out;
        }
        boolean wasSeeker = m.role == Role.SEEKER;
        m.role = Role.OUT;
        if (!playing()) {
            if (!anyReal() && phase == Phase.END) {
                phase = Phase.DONE;
                phaseAt = now;
                out.add(new Event(Event.Kind.DONE, null, null));
            }
            return out;
        }
        if (!anyReal()) {
            end(Outcome.TOO_FEW, now, out);
            return out;
        }
        if (wasSeeker) {
            Member next = null;
            for (Member f : members.values()) {
                if (f.role == Role.FOUND && (next == null || (!f.npc && next.npc))) {
                    next = f;
                }
            }
            if (next == null || next.npc) { // a helper who came to hide never looks: nobody real to look
                end(Outcome.TOO_FEW, now, out);
                return out;
            }
            next.role = Role.SEEKER;
            seeker = next.id;
            out.add(new Event(Event.Kind.NEW_SEEKER, next.id, null));
        }
        if (hidden().isEmpty()) {
            boolean anyFound = false;
            for (Member f : members.values()) {
                anyFound |= f.foundAt >= 0;
            }
            end(anyFound ? Outcome.ALL_FOUND : Outcome.TOO_FEW, now, out);
        }
        return out;
    }

    /** Stop it now (the Clubhouse or the game stopping): straight to done, nothing to celebrate. */
    public void abandon(long now) {
        if (phase != Phase.DONE) {
            if (outcome == Outcome.NONE) {
                outcome = Outcome.TOO_FEW;
            }
            phase = Phase.DONE;
            phaseAt = now;
        }
    }

    private void end(Outcome how, long now, List<Event> out) {
        if (phase == Phase.END || phase == Phase.DONE) {
            return;
        }
        outcome = how;
        phase = Phase.END;
        phaseAt = now;
        out.add(new Event(Event.Kind.ENDED, null, null));
    }
}
