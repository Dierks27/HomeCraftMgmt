package com.dierks.homecraft.games.group;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Every group of players who play together (0.67.0, the owner: "It just felt very convoluted... Lilah kept getting
 * trapped in my party and I couldn't ask her into different kinds of games"), and every rule about them. Pure: no
 * Bukkit, no clock of its own (the caller passes "now"), so each rule is tested without a server. {@link PlayTogether}
 * does what the {@link Event}s say.
 *
 * <p><b>One group, tied to no game.</b> A group has a leader and members, up to {@link #max()}. It is made the moment
 * a second player joins and is gone the moment it would hold one: nobody is ever the host of a leftover group of one.
 * Being in a group hides a player from nothing; the only reasons someone can't be asked are in {@link Why}, and every
 * one of them is shown.
 *
 * <p><b>Family</b> ({@link Family}): "Lilah follows Dad", set up once and kept. While both are online they are a group
 * with no action from either ({@link #online}), led by the one who is followed. A follower does what the one they
 * follow does: no ask to answer, no countdown, no "Not this one" of their own; where that member goes, they go, and
 * where that member sits out, they sit out. It runs one way only: a follower's pick is a {@link Suggestion} the leader
 * answers with one tap, never something that moves the leader.
 *
 * <p>Someone who follows is in a group with strangers to her only through the one she follows: when that member goes
 * offline while friends are in the group, she comes out of it too, on her own until they are back ({@link #offline}).
 *
 * <p><b>Friends</b> are asked ({@link #ask}), answer once, and from then on live by the same rules, except that the
 * leader's Go gives them a short countdown in which they may tap "Not this one" ({@link #go}, {@link #notThisOne}). A
 * member who sits a game out stays in the group and is in the next game again.
 *
 * <p><b>Leaving.</b> {@link #leave} (the button, the command) takes a member out, with anyone who follows them; a
 * member who goes offline ({@link #offline}) is out too. A leader who goes passes the group to the next member who
 * follows nobody at all, else to the next who follows nobody in it ({@link NewLeader}): a small follower leads only
 * when everyone left is one. A group left with one member ends ({@link Ended}).
 *
 * <p><b>Nobody leads the one they follow</b>, however the two came to be in one group (either of them online, linked,
 * asked, or fetched): the lead is handed up at once ({@link #crown}).
 */
public final class Groups {

    /** The fewest members a group ever has. */
    public static final int MIN = 2;
    /** The most a group may ever hold, whatever the settings say (a race's grid). */
    public static final int LIMIT = 12;
    /** A suggestion nobody answered is forgotten after this long. */
    public static final long SUGGEST_MS = 60_000L;

    /** Where a group is with the game it picked. */
    public enum Stage {
        /** Between games (the leader may be on a game's setup screen). */
        IDLE,
        /** The leader tapped Go: friends see the countdown and "Not this one". */
        COUNTDOWN,
        /** Everyone coming is being brought to the game. */
        GATHERING,
        /** The game is on. */
        PLAYING
    }

    /** How a member came to leave. */
    public enum Leave {
        /** The Leave button or {@code /hcm group leave}. */
        BUTTON,
        /** They logged off. */
        OFFLINE,
        /** They joined another group. */
        MOVED,
        /** The one they follow left, and they went too. */
        WITH
    }

    /** Why someone can't be asked, in a few plain words; never silence. */
    public enum Why {
        SELF("that's you"),
        OFFLINE("not online"),
        IN_YOUR_GROUP("already in your group"),
        FULL("your group is full"),
        ASKED("asked - waiting for their answer"),
        BEING_ASKED("someone else is asking them right now"),
        ASKS_OFF("has asks switched off"),
        NO_GAMES("can't play games"),
        GONE("that ask has ended"),
        THEIR_FULL("that group is full now");

        private final String words;

        Why(String words) {
            this.words = words;
        }

        /** What the screen says under the name. */
        public String words() {
            return words;
        }
    }

    /** How an ask ended. */
    public enum AskEnd {
        YES, NO, EXPIRED, CANCELLED, OFFLINE, FULL
    }

    /**
     * What a group plays: a course, a round, a room.
     *
     * @param kind   what sort of game ({@link GroupCatalog.Kind}'s name)
     * @param gameId the game that runs it
     * @param ref    the course inside it, or {@code ""}
     * @param name   what players read ("Parkour: Easy")
     */
    public record Pick(String kind, String gameId, String ref, String name) {

        public Pick {
            kind = kind == null ? "" : kind;
            gameId = gameId == null ? "" : gameId;
            ref = ref == null ? "" : ref;
            name = name == null || name.isBlank() ? gameId : name;
        }

        /** Whether {@code other} is the same game and course (whatever it is called now). */
        public boolean same(Pick other) {
            return other != null && gameId.equals(other.gameId) && ref.equalsIgnoreCase(other.ref);
        }
    }

    /** One player asking another into their group. */
    public record Ask(long id, UUID from, UUID to, long at, long expiresAt) {
    }

    /** A member who isn't the leader tapped a game: the leader answers with one tap. */
    public record Suggestion(UUID from, Pick pick, long at) {
    }

    /** What happened, for {@link PlayTogether} to show and do. */
    public sealed interface Event {
    }

    /** A new group: {@code family} when following made it (nobody was asked). */
    public record Formed(long group, UUID leader, List<UUID> members, boolean family) implements Event {
    }

    /** {@code player} joined: {@code family} when following brought them (nobody was asked). */
    public record Joined(long group, UUID player, boolean family) implements Event {
    }

    public record Left(long group, UUID player, Leave why) implements Event {
    }

    public record NewLeader(long group, UUID leader) implements Event {
    }

    /** The group ended; {@code last} was its last member, or {@code null}. */
    public record Ended(long group, UUID last) implements Event {
    }

    /** {@code player} would have joined by following, but the group is full. */
    public record NoRoom(long group, UUID player) implements Event {
    }

    public record Asked(Ask ask) implements Event {
    }

    public record AskOver(Ask ask, AskEnd end) implements Event {
    }

    /** The countdown is over (or there was none): bring everyone in {@link Group#coming()} to the game. */
    public record Gather(long group) implements Event {
    }

    /** A Go that was counting down or gathering was called off (the leader left, or the lead went to another). */
    public record LaunchOff(long group) implements Event {
    }

    /** One group. Read-only outside {@link Groups}. */
    public static final class Group {

        private final long id;
        private UUID leader;
        private final LinkedHashSet<UUID> members = new LinkedHashSet<>();
        private final Set<UUID> sitting = new LinkedHashSet<>();
        private Stage stage = Stage.IDLE;
        private Pick pick;
        private Pick last;
        private long goAt;
        private Suggestion suggestion;

        private Group(long id, UUID leader) {
            this.id = id;
            this.leader = leader;
            members.add(leader);
        }

        public long id() {
            return id;
        }

        public UUID leader() {
            return leader;
        }

        public boolean isLeader(UUID player) {
            return player != null && player.equals(leader);
        }

        /** Everyone in it, the leader first, then in the order they joined. */
        public List<UUID> members() {
            List<UUID> out = new ArrayList<>(members.size());
            out.add(leader);
            for (UUID m : members) {
                if (!m.equals(leader)) {
                    out.add(m);
                }
            }
            return Collections.unmodifiableList(out);
        }

        public boolean has(UUID player) {
            return player != null && members.contains(player);
        }

        public int size() {
            return members.size();
        }

        public Stage stage() {
            return stage;
        }

        /** The game picked (being set up, counted down to, or played), or {@code null}. */
        public Pick pick() {
            return pick;
        }

        /** The last game played to its end, for "Play again", or {@code null}. */
        public Pick last() {
            return last;
        }

        /** When the countdown ends (the caller's clock), while {@link Stage#COUNTDOWN}. */
        public long goAt() {
            return goAt;
        }

        /** The suggestion waiting for the leader, or {@code null}. */
        public Suggestion suggestion() {
            return suggestion;
        }

        /** Whether {@code player} sits this game out (they tapped "Not this one", or the one they follow did). */
        public boolean sitting(UUID player) {
            return sitting.contains(player);
        }

        /** Who is coming to this game: every member not sitting it out, the leader first. */
        public List<UUID> coming() {
            List<UUID> out = new ArrayList<>();
            for (UUID m : members()) {
                if (!sitting.contains(m)) {
                    out.add(m);
                }
            }
            return out;
        }
    }

    private final Family family;
    private final Map<Long, Group> byId = new LinkedHashMap<>();
    private final Map<UUID, Long> byPlayer = new HashMap<>();
    private final Set<UUID> online = new LinkedHashSet<>();
    /** Invitee → the ask waiting for them (one at a time, so one prompt). */
    private final Map<UUID, Ask> asks = new LinkedHashMap<>();
    private long nextId = 1;
    private long nextAsk = 1;
    private int max = 8;

    public Groups(Family family) {
        this.family = family == null ? new Family() : family;
    }

    public Family family() {
        return family;
    }

    /** The most members a group holds ({@link #MIN} to {@link #LIMIT}). A smaller number never throws anyone out. */
    public void max(int max) {
        this.max = Math.max(MIN, Math.min(LIMIT, max));
    }

    public int max() {
        return max;
    }

    // ---- reading ------------------------------------------------------------------------------------------

    /** The group the player is in, or {@code null}. */
    public Group of(UUID player) {
        Long id = player == null ? null : byPlayer.get(player);
        return id == null ? null : byId.get(id);
    }

    public Group get(long id) {
        return byId.get(id);
    }

    public List<Group> all() {
        return List.copyOf(byId.values());
    }

    public boolean isOnline(UUID player) {
        return player != null && online.contains(player);
    }

    /** The ask waiting for {@code to}, or {@code null}. */
    public Ask askFor(UUID to) {
        return to == null ? null : asks.get(to);
    }

    /** Every ask {@code from} has out. */
    public List<Ask> asksFrom(UUID from) {
        List<Ask> out = new ArrayList<>();
        for (Ask a : asks.values()) {
            if (a.from().equals(from)) {
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Whether {@code member} goes along with no question in {@code g}: the leader, and anyone who follows someone
     * in the group (their answer is that member's).
     */
    public boolean auto(Group g, UUID member) {
        if (g == null || member == null) {
            return false;
        }
        return g.isLeader(member) || followedIn(g, member) != null;
    }

    /** The member of {@code g} that {@code member} follows, or {@code null}. */
    public UUID followedIn(Group g, UUID member) {
        UUID f = family.followed(member);
        return f != null && g != null && g.has(f) ? f : null;
    }

    // ---- coming and going online -----------------------------------------------------------------------------

    /**
     * {@code player} came online: with the one they follow, and with everyone who follows them, they are a group at
     * once, with nothing for anyone to tap.
     */
    public List<Event> online(UUID player) {
        List<Event> out = new ArrayList<>();
        if (player == null || !online.add(player)) {
            return out;
        }
        UUID followed = family.followed(player);
        if (followed != null && online.contains(followed)) {
            unite(player, followed, out);
        }
        for (UUID f : family.followers(player)) {
            if (online.contains(f)) {
                unite(f, player, out);
            }
        }
        return out;
    }

    /**
     * A family link was just made while both may be online ({@code follower} now follows {@code followed}): they
     * are a group now, as if one of them had just come online.
     */
    public List<Event> linked(UUID follower, UUID followed) {
        List<Event> out = new ArrayList<>();
        if (online.contains(follower) && online.contains(followed) && followed.equals(family.followed(follower))) {
            unite(follower, followed, out);
        }
        return out;
    }

    /**
     * {@code player} went offline: out of their group, their asks over. Whoever follows them comes out too when a
     * friend is left in the group: a follower never answered that friend's ask, so the friend must not end up
     * picking her games. They are a group again, by themselves, the moment {@code player} is back ({@link #online}).
     * With only followers left (a brother and a sister) those stay together.
     */
    public List<Event> offline(UUID player) {
        List<Event> out = new ArrayList<>();
        if (player == null || !online.remove(player)) {
            return out;
        }
        for (Ask a : new ArrayList<>(asks.values())) {
            if (a.from().equals(player) || a.to().equals(player)) {
                asks.remove(a.to());
                out.add(new AskOver(a, AskEnd.OFFLINE));
            }
        }
        Group g = of(player);
        if (g != null) {
            List<UUID> along = followersIn(g, player);
            take(g, player, Leave.OFFLINE, out);
            if (!along.containsAll(g.members)) {
                for (UUID f : along) {
                    take(g, f, Leave.WITH, out);
                }
            }
            settle(g, out);
        }
        return out;
    }

    /** The follower and the one they follow are both online: one group, led by nobody who follows another in it. */
    private void unite(UUID follower, UUID followed, List<Event> out) {
        Group gf = of(follower);
        Group gl = of(followed);
        if (gf != null && gf == gl) {
            crown(gf, out); // together already, but perhaps the follower asked and leads
            return;
        }
        if (gl != null) {
            if (gl.size() >= max) {
                out.add(new NoRoom(gl.id(), follower));
                return;
            }
            move(follower, gl, true, out);
            return;
        }
        if (gf != null) {
            if (gf.size() >= max) {
                out.add(new NoRoom(gf.id(), followed));
                return;
            }
            put(gf, followed, true, out);
            crown(gf, out);
            return;
        }
        Group g = create(followed);
        put(g, follower, true, null);
        out.add(new Formed(g.id(), followed, g.members(), true));
    }

    // ---- asking ---------------------------------------------------------------------------------------------

    /**
     * Why {@code from} can't ask {@code to} now, or {@code null} when they can. Being in a group, in a game, in the
     * Clubhouse or the Hub is never a reason.
     *
     * @param asksOff  whether a player switched asks off ({@code /hcm play invites off})
     * @param mayPlay  whether a player may play the games at all
     */
    public Why whyNot(UUID from, UUID to, Predicate<UUID> asksOff, Predicate<UUID> mayPlay) {
        if (from == null || to == null || from.equals(to)) {
            return Why.SELF;
        }
        if (!online.contains(to)) {
            return Why.OFFLINE;
        }
        Group g = of(from);
        if (g != null && g.has(to)) {
            return Why.IN_YOUR_GROUP;
        }
        if (g != null && g.size() >= max) {
            return Why.FULL;
        }
        if (mayPlay != null && !mayPlay.test(to)) {
            return Why.NO_GAMES;
        }
        Ask waiting = asks.get(to);
        if (waiting != null) {
            return waiting.from().equals(from) ? Why.ASKED : Why.BEING_ASKED;
        }
        boolean follows = from.equals(family.followed(to));
        if (!follows && asksOff != null && asksOff.test(to)) {
            return Why.ASKS_OFF; // the one they follow may always fetch them
        }
        return null;
    }

    /** What an {@link #ask} did: {@code why} when nothing was sent; else the events (an ask, or a join at once). */
    public record AskResult(Why why, List<Event> events) {

        public boolean sent() {
            return why == null;
        }
    }

    /**
     * {@code from} asks {@code to} into their group. Someone who follows {@code from} joins at once, with no prompt
     * (family); anyone else gets the one prompt, for {@code lifeMs}. No cooldown: an ask that ended may be sent again
     * at once.
     */
    public AskResult ask(UUID from, UUID to, long now, long lifeMs, Predicate<UUID> asksOff, Predicate<UUID> mayPlay) {
        Why why = whyNot(from, to, asksOff, mayPlay);
        if (why != null) {
            return new AskResult(why, List.of());
        }
        List<Event> out = new ArrayList<>();
        Ask ask = new Ask(nextAsk++, from, to, now, now + Math.max(1_000L, lifeMs));
        if (from.equals(family.followed(to))) {
            join(ask, out);
            return new AskResult(null, out);
        }
        asks.put(to, ask);
        out.add(new Asked(ask));
        return new AskResult(null, out);
    }

    /** {@code to} answers the ask waiting for them. Nothing (an empty list) when there is none. */
    public List<Event> answer(UUID to, boolean yes) {
        List<Event> out = new ArrayList<>();
        Ask ask = to == null ? null : asks.remove(to);
        if (ask == null) {
            return out;
        }
        if (!yes) {
            out.add(new AskOver(ask, AskEnd.NO));
            return out;
        }
        join(ask, out);
        return out;
    }

    /** {@code from} takes back the ask they sent {@code to}. */
    public List<Event> cancelAsk(UUID from, UUID to) {
        List<Event> out = new ArrayList<>();
        Ask ask = to == null ? null : asks.get(to);
        if (ask != null && ask.from().equals(from)) {
            asks.remove(to);
            out.add(new AskOver(ask, AskEnd.CANCELLED));
        }
        return out;
    }

    private void join(Ask ask, List<Event> out) {
        UUID from = ask.from();
        UUID to = ask.to();
        Group g = of(from);
        if (g != null && g.has(to)) {
            out.add(new AskOver(ask, AskEnd.YES));
            return;
        }
        if (g != null && g.size() >= max) {
            out.add(new AskOver(ask, AskEnd.FULL));
            return;
        }
        if (g == null && to.equals(family.followed(from))) {
            // she asked the one she follows, and the answer is yes: the same group as if one of them had just come
            // online, theirs to lead (and she goes into the group they are in, rather than taking them out of it)
            out.add(new AskOver(ask, AskEnd.YES));
            unite(from, to, out);
            return;
        }
        boolean viaFamily = from.equals(family.followed(to));
        if (g == null) {
            Group old = of(to);
            List<UUID> along = old == null ? List.of() : followersIn(old, to);
            if (old != null) {
                take(old, to, Leave.MOVED, out);
                for (UUID f : along) {
                    take(old, f, Leave.WITH, out);
                }
                settle(old, out);
            }
            g = create(from);
            put(g, to, viaFamily, null);
            for (UUID f : along) {
                if (g.size() < max) {
                    put(g, f, true, null);
                }
            }
            out.add(new AskOver(ask, AskEnd.YES));
            crown(g, null);
            out.add(new Formed(g.id(), g.leader(), g.members(), viaFamily));
            return;
        }
        out.add(new AskOver(ask, AskEnd.YES));
        move(to, g, viaFamily, out);
        crown(g, out);
    }

    // ---- leaving --------------------------------------------------------------------------------------------

    /**
     * {@code player} leaves their group (the button, the command), and whoever follows them goes too: they stay a
     * group of their own, led by {@code player}. When there was nobody else in it, that would only be the same group
     * again and the button would have done nothing: it ends instead, and each of them is on their own until
     * {@code player} asks them again (one tap, no prompt) or one of them logs in. Nothing when they are in no group.
     */
    public List<Event> leave(UUID player) {
        List<Event> out = new ArrayList<>();
        Group g = of(player);
        if (g == null) {
            return out;
        }
        List<UUID> along = followersIn(g, player);
        take(g, player, Leave.BUTTON, out);
        for (UUID f : along) {
            take(g, f, Leave.WITH, out);
        }
        boolean others = !g.members.isEmpty();
        settle(g, out);
        if (!along.isEmpty() && others) {
            Group mine = create(player);
            for (UUID f : along) {
                put(mine, f, true, null);
            }
            out.add(new Formed(mine.id(), player, mine.members(), true));
        }
        return out;
    }

    /** Close every group (the games are stopping). Nothing is said. */
    public void clear() {
        byId.clear();
        byPlayer.clear();
        asks.clear();
    }

    /** Forget who is online too (a stop). */
    public void reset() {
        clear();
        online.clear();
    }

    // ---- picking and going ----------------------------------------------------------------------------------

    /**
     * The leader picks a game (its setup screen opens, or Go follows at once). False when {@code leader} doesn't
     * lead a group that is between games.
     */
    public boolean pick(UUID leader, Pick pick) {
        Group g = of(leader);
        if (g == null || !g.isLeader(leader) || g.stage != Stage.IDLE || pick == null) {
            return false;
        }
        g.pick = pick;
        g.suggestion = null;
        return true;
    }

    /** A member who isn't the leader tapped a game: kept for the leader's one tap. False when they lead, or have no group. */
    public boolean suggest(UUID member, Pick pick, long now) {
        Group g = of(member);
        if (g == null || g.isLeader(member) || pick == null) {
            return false;
        }
        g.suggestion = new Suggestion(member, pick, now);
        return true;
    }

    /** The leader answered (or it ran out): the suggestion is taken off, and returned. */
    public Suggestion takeSuggestion(UUID leader) {
        Group g = of(leader);
        if (g == null || !g.isLeader(leader)) {
            return null;
        }
        Suggestion s = g.suggestion;
        g.suggestion = null;
        return s;
    }

    /**
     * The leader's Go on the game picked: friends get {@code countdownMs} to tap "Not this one"; with nobody to ask
     * (family only, or no countdown) everyone is gathered at once.
     *
     * @return who sees the countdown (empty: gathered at once, the {@link Gather} is in {@code out}); {@code null}
     *         when there is nothing to go to (not the leader, nothing picked, or a game already going)
     */
    public List<UUID> go(UUID leader, long now, long countdownMs, List<Event> out) {
        Group g = of(leader);
        if (g == null || !g.isLeader(leader) || g.pick == null || g.stage != Stage.IDLE) {
            return null;
        }
        g.sitting.clear();
        List<UUID> prompt = new ArrayList<>();
        for (UUID m : g.members()) {
            if (!auto(g, m)) {
                prompt.add(m);
            }
        }
        if (prompt.isEmpty() || countdownMs <= 0) {
            g.stage = Stage.GATHERING;
            out.add(new Gather(g.id()));
            return List.of();
        }
        g.stage = Stage.COUNTDOWN;
        g.goAt = now + countdownMs;
        return prompt;
    }

    /**
     * "Not this one": {@code member} sits this game out, and so does anyone who follows them. They stay in the
     * group. False when there is no countdown for them to answer (the leader, a follower, no Go).
     */
    public boolean notThisOne(UUID member) {
        Group g = of(member);
        if (g == null || g.stage != Stage.COUNTDOWN || auto(g, member)) {
            return false;
        }
        g.sitting.add(member);
        g.sitting.addAll(followersIn(g, member));
        return true;
    }

    /** The clock: countdowns that are over gather, asks that ran out end, old suggestions go. */
    public List<Event> tick(long now) {
        List<Event> out = new ArrayList<>();
        for (Group g : byId.values()) {
            if (g.stage == Stage.COUNTDOWN && now >= g.goAt) {
                g.stage = Stage.GATHERING;
                out.add(new Gather(g.id()));
            }
            if (g.suggestion != null && now - g.suggestion.at() >= SUGGEST_MS) {
                g.suggestion = null;
            }
        }
        for (Ask a : new ArrayList<>(asks.values())) {
            if (now >= a.expiresAt()) {
                asks.remove(a.to());
                out.add(new AskOver(a, AskEnd.EXPIRED));
            }
        }
        return out;
    }

    /** Everyone coming is at the game: it is on. */
    public void playing(long group) {
        Group g = byId.get(group);
        if (g != null && g.stage == Stage.GATHERING) {
            g.stage = Stage.PLAYING;
        }
    }

    /**
     * The game is over (or the Go came to nothing): between games again, everyone back in for the next one.
     *
     * @param played whether a game was played to its end (it becomes "Play again")
     */
    public void over(long group, boolean played) {
        Group g = byId.get(group);
        if (g == null) {
            return;
        }
        if (played && g.pick != null) {
            g.last = g.pick;
        }
        g.stage = Stage.IDLE;
        g.sitting.clear();
        g.goAt = 0;
    }

    // ---- internals ------------------------------------------------------------------------------------------

    private Group create(UUID leader) {
        Group g = new Group(nextId++, leader);
        byId.put(g.id(), g);
        byPlayer.put(leader, g.id());
        return g;
    }

    /** {@code player} into {@code g} ({@code out} null: the caller announces the whole group). */
    private void put(Group g, UUID player, boolean viaFamily, List<Event> out) {
        g.members.add(player);
        byPlayer.put(player, g.id());
        if (g.stage != Stage.IDLE) {
            g.sitting.add(player); // a game is on its way or on: they are in the next one
        }
        if (out != null) {
            out.add(new Joined(g.id(), player, viaFamily));
        }
    }

    /** {@code player}, and whoever follows them in their old group, into {@code to} (as far as there is room). */
    private void move(UUID player, Group to, boolean viaFamily, List<Event> out) {
        Group old = of(player);
        List<UUID> along = old == null ? List.of() : followersIn(old, player);
        if (old != null) {
            take(old, player, Leave.MOVED, out);
            for (UUID f : along) {
                take(old, f, Leave.WITH, out);
            }
            settle(old, out);
        }
        put(to, player, viaFamily, out);
        for (UUID f : along) {
            if (to.size() < max) {
                put(to, f, true, out);
            } else {
                out.add(new NoRoom(to.id(), f));
            }
        }
    }

    private void take(Group g, UUID player, Leave why, List<Event> out) {
        if (!g.members.remove(player)) {
            return;
        }
        byPlayer.remove(player);
        g.sitting.remove(player);
        if (g.suggestion != null && g.suggestion.from().equals(player)) {
            g.suggestion = null;
        }
        out.add(new Left(g.id(), player, why));
    }

    /** After someone left {@code g}: it ends with one member; a leader who went passes it on. */
    private void settle(Group g, List<Event> out) {
        if (!byId.containsKey(g.id())) {
            return;
        }
        if (g.members.size() < MIN) {
            UUID last = g.members.isEmpty() ? null : g.members.iterator().next();
            if (last != null) {
                byPlayer.remove(last);
            }
            if (g.stage == Stage.COUNTDOWN || g.stage == Stage.GATHERING) {
                out.add(new LaunchOff(g.id()));
            }
            byId.remove(g.id());
            g.members.clear();
            g.stage = Stage.IDLE;
            out.add(new Ended(g.id(), last));
            return;
        }
        if (!g.members.contains(g.leader)) {
            UUID next = null;
            for (UUID m : g.members) { // first, someone who follows nobody at all: a little follower doesn't lead
                if (family.followed(m) == null) {
                    next = m;
                    break;
                }
            }
            for (UUID m : g.members) { // else someone whose own grown-up isn't here
                if (next == null && followedIn(g, m) == null) {
                    next = m;
                }
            }
            g.leader = next != null ? next : g.members.iterator().next();
            g.suggestion = null;
            callOff(g, out);
            out.add(new NewLeader(g.id(), g.leader));
        }
    }

    /**
     * Someone who follows another member never leads them: the lead goes up to the one followed (and on to whoever
     * that one follows here). A Go the old leader had on its way is called off: the new leader chose no game.
     * {@code out} null: the caller announces the whole group.
     */
    private void crown(Group g, List<Event> out) {
        UUID up = g.leader;
        for (UUID f = followedIn(g, up); f != null; f = followedIn(g, f)) {
            up = f; // never round in a circle: Family refuses one
        }
        if (up.equals(g.leader)) {
            return;
        }
        g.leader = up;
        g.suggestion = null;
        callOff(g, out);
        if (out != null) {
            out.add(new NewLeader(g.id(), up));
        }
    }

    /** The Go on its way was the old leader's: called off, never a game nobody chose. A game already on goes on. */
    private static void callOff(Group g, List<Event> out) {
        if (g.stage != Stage.COUNTDOWN && g.stage != Stage.GATHERING) {
            return;
        }
        g.stage = Stage.IDLE;
        g.sitting.clear();
        if (out != null) {
            out.add(new LaunchOff(g.id()));
        }
    }

    /** Everyone in {@code g} who follows {@code player}, directly or through another follower. */
    private List<UUID> followersIn(Group g, UUID player) {
        List<UUID> out = new ArrayList<>();
        List<UUID> todo = new ArrayList<>(List.of(player));
        while (!todo.isEmpty()) {
            UUID next = todo.remove(0);
            for (UUID f : family.followers(next)) {
                if (g.has(f) && !f.equals(player) && !out.contains(f)) {
                    out.add(f);
                    todo.add(f);
                }
            }
        }
        return out;
    }
}
