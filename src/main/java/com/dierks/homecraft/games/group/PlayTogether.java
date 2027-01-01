package com.dierks.homecraft.games.group;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.Parlor;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.lava.rules.LavaMode;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.group.GroupPromptMenu;
import com.dierks.homecraft.gui.games.group.PlayTogetherMenu;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Playing together (0.68.0): the groups ({@link Groups}, the rules), the Play together screen, and the one way a
 * group is taken to ANY game. Like the Clubhouse and the NPC players it is in the catalog for what that gives it: its
 * settings ({@code games.group}, backfilled like every game's), its switch, its tasks and its own failure isolation.
 * It moves no tokens: every game a group plays pays (or doesn't) exactly as it does for one player.
 *
 * <p><b>What it replaced.</b> Until 0.68.0 a "party" was made for ONE course, never ended by itself, hid its members
 * from every invite list and could only be left from its own screen; every other together-game gathered people its
 * own way. Now there is one group, tied to no game; the leader taps a picture on one screen and everyone is taken
 * there from wherever they are ({@link Taker}); afterwards they are still a group, back on the same screen.
 *
 * <p><b>A game, start to end</b> ({@link Launch}): the leader's tap picks it and opens its own setup where it has one
 * (a race's line-up, Hide and Seek's pictures); Go gives friends {@code go_seconds} and "Not this one", family
 * nothing to do; then everyone coming is made free for it (out of the Hub or another game, into the Clubhouse or the
 * Hub where the game lives) and the game's own start takes them. When the game is over the leader's screen opens
 * again with a big Play again. A player with no group uses the very same screen and path, alone.
 *
 * <p>Everything a player can be refused says why ({@link #refuse}); nothing here is ever silent.
 */
public final class PlayTogether implements Game {

    public static final GameSpec<GroupSettings> SPEC = new GameSpec<>(GroupSettings.ID, GameKind.TRIAL,
            GroupSettings.KEYS, GroupSettings.defaults(), GroupSettings::parse, PlayTogether::new, null);

    /** Who may set who follows whom ({@code /hcm group family}, a tap on a member's picture). */
    public static final String PERMISSION_FAMILY = "hcm.group.family";
    /** Where the family links are kept ({@code hcm_meta}). */
    static final String FAMILY_KEY = "gen.group.family";
    /** The tick's period (ticks). */
    static final long EVERY = 10;
    /** Everyone coming has this long to be free for the game before it starts without the stragglers. */
    static final long GATHER_MS = 10_000L;
    /** A game just started isn't asked whether it is over for this long (its seats are still landing). */
    static final long SETTLE_MS = 6_000L;
    /** After a game, the leader's screen opens this long after it ended (the results are seen first). */
    static final long AFTER_MS = 4_000L;
    /** ...and is tried for this long while their hands aren't free. */
    static final long AFTER_TRY_MS = 45_000L;
    /** Someone waited for is shown (and hears) that the game is waiting this often. */
    static final long CUE_EVERY_MS = 2_500L;
    /** An entry into the Clubhouse or the Hub that was refused is tried again after this long... */
    static final long TRY_EVERY_MS = 2_000L;
    /** ...this many times in all. */
    static final int TRIES = 3;

    /** Where everyone coming must be before a game's own start can take them. */
    public enum Place {
        /** At home (no game) or hanging out in the Clubhouse: the courses, golf and the Floor Is Lava take both. */
        FREE,
        /** At home: a game with a world session of its own from there (Falling Floors). */
        HOME,
        /** In the Clubhouse (Hide and Seek's Party Room). */
        CLUBHOUSE,
        /** In the Hub (the Snowball Fight's square). */
        HUB
    }

    /** How one kind of game takes a group. Each runs inside this game's guard. */
    public interface Taker {

        Place place();

        /**
         * The leader picked it: open its setup screen (whose Go calls {@link PlayTogether#go}), or go at once.
         *
         * @param members everyone in the group (the leader alone, for a player with no group)
         */
        void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back);

        /**
         * Everyone in {@code ready} is where {@link #place} says: start it. {@code null} when it started (or its own
         * setup screen is up); else why not (an empty string: the game already told the leader).
         */
        String start(Player leader, Groups.Pick pick, List<Player> ready);

        /** Whether it is still going for any of {@code coming}. */
        boolean running(Groups.Pick pick, List<UUID> coming, Launch launch);

        /** The leader's "End the game". False when it has no such thing (it ends by itself soon). */
        default boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            return false;
        }

        /** Whether the leader's Play together screen opens when it is over. */
        default boolean screenAfter() {
            return true;
        }

        /** Who it is still waiting for, for the leader's screen (names), or an empty list. */
        default List<String> still(Groups.Pick pick, List<UUID> coming) {
            return List.of();
        }
    }

    /** One Go, from the countdown to the game's end. */
    public static final class Launch {
        /** Whose Go it is: the leader who tapped it, or whoever leads the group since ({@link Groups.NewLeader}). */
        UUID leader;
        /** The group's id, or 0 for a player alone. */
        final long group;
        final Groups.Pick pick;
        final List<UUID> coming;
        final long deadline;
        /** Who was already taken out of the game they were in (so nobody is sent twice). */
        final Set<UUID> sent = new HashSet<>();
        /** Who was sent into the place the game lives: how often, and when last (an entry can be refused). */
        final Map<UUID, long[]> tries = new HashMap<>();
        /** Who left the group (or couldn't come) since the Go: never taken along, never waited for. */
        final Set<UUID> left = new HashSet<>();
        /** When each straggler was last told what the game is waiting for. */
        final Map<UUID, Long> cued = new HashMap<>();
        boolean started;
        long startedAt;
        int idle;
        /** A game with rounds (Hide and Seek, the Snowball Fight): a round was seen going. */
        public boolean sawRound;

        Launch(UUID leader, long group, Groups.Pick pick, List<UUID> coming, long deadline) {
            this.leader = leader;
            this.group = group;
            this.pick = pick;
            this.coming = List.copyOf(coming);
            this.deadline = deadline;
        }

        public Groups.Pick pick() {
            return pick;
        }

        public List<UUID> coming() {
            return coming;
        }

        /** Everyone coming who is still in the group: who the game is played by, and waits for. */
        public List<UUID> here() {
            List<UUID> out = new ArrayList<>(coming);
            out.removeAll(left);
            return out;
        }

        /** What {@link #launches} keeps it under: its group, whoever leads that now; the player, for one alone. */
        Object key() {
            return group != 0 ? (Object) group : leader;
        }
    }

    /** A prompt waiting to be shown to a player whose hands aren't free yet. */
    private record Waiting(GroupPromptMenu.Kind kind, UUID about, Groups.Pick pick, long until) {
    }

    private final GameContext ctx;
    private final Family family = new Family();
    private final Groups groups = new Groups(family);
    final Takers takers;
    /** How each kind of game takes a group, and every game one can play now (the tests bring their own). */
    java.util.function.Function<Groups.Pick, Taker> taking;
    java.util.function.Supplier<List<GroupCatalog.Entry>> listing;
    /** A player with no group: what they picked, and what they last played. */
    private final Map<UUID, Groups.Pick> soloPick = new HashMap<>();
    private final Map<UUID, Groups.Pick> soloLast = new HashMap<>();
    /** The Go under way of each group (by its id) and of each player alone (by their own): {@link Launch#key}. */
    private final Map<Object, Launch> launches = new LinkedHashMap<>();
    /** Leader to when their screen opens after a game, and the game it was. */
    private final Map<UUID, long[]> after = new HashMap<>();
    private final Map<UUID, Launch> afterOf = new HashMap<>();
    private final Map<UUID, Waiting> waiting = new HashMap<>();
    /** Whose waiting prompt has opened once (never opened again by itself). */
    private final Set<UUID> shown = new HashSet<>();

    public PlayTogether(GameContext ctx) {
        this.ctx = ctx;
        this.takers = new Takers(this);
        this.taking = takers::of;
        this.listing = takers::catalog;
    }

    // ---- what others ask --------------------------------------------------------------------------------

    /** Playing together, while it is on; else {@code null}. */
    public static PlayTogether of(GamesService games) {
        return games != null && games.game(SPEC.id()) instanceof PlayTogether t && games.enabled(t) ? t : null;
    }

    public GamesService games() {
        return ctx.games();
    }

    public HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    public GroupSettings settings() {
        return games().settings(SPEC);
    }

    public Groups groups() {
        return groups;
    }

    long now() {
        return games().clock().nowMillis();
    }

    /** The group {@code player} is in, or {@code null}. */
    public Groups.Group group(UUID player) {
        return groups.of(player);
    }

    /** Whether {@code player} may tap Go for whatever they picked: a group's leader, or a player with no group. */
    public boolean leads(UUID player) {
        Groups.Group g = groups.of(player);
        return g == null || g.isLeader(player);
    }

    /** Everyone who plays what {@code player} picks: their group, or just them. */
    public List<UUID> members(UUID player) {
        Groups.Group g = groups.of(player);
        return g == null ? List.of(player) : g.members();
    }

    /** What {@code player} (a leader, or alone) has picked or is playing, or {@code null}. */
    public Groups.Pick pick(UUID player) {
        Groups.Group g = groups.of(player);
        return g == null ? soloPick.get(player) : g.pick();
    }

    /** What "Play again" would play for {@code player}, or {@code null}. */
    public Groups.Pick last(UUID player) {
        Groups.Group g = groups.of(player);
        return g == null ? soloLast.get(player) : g.last();
    }

    /** The Go under way for {@code player}'s group (or for them alone), or {@code null}. */
    public Launch launch(UUID player) {
        Groups.Group g = groups.of(player);
        return launches.get(g == null ? player : (Object) g.id());
    }

    /** Whether a game is on its way or on for {@code player}'s group (or for them alone). */
    public boolean busy(UUID player) {
        Groups.Group g = groups.of(player);
        return g != null ? g.stage() != Groups.Stage.IDLE : launches.containsKey(player);
    }

    /** Who the game going on is still waiting for (names), for the leader's screen. */
    public List<String> still(UUID player) {
        Launch l = launch(player);
        if (l == null || !l.started) {
            return List.of();
        }
        Taker t = taking.apply(l.pick);
        return t == null ? List.of() : t.still(l.pick, l.here());
    }

    /** Who was told "you sit this one out" when they tapped it (their followers hear it when the others set off). */
    private final Set<UUID> toldSitting = new HashSet<>();

    /** Names of the players seen this run, so a line can name someone who has just gone offline. */
    private static final Map<UUID, String> SEEN = new java.util.concurrent.ConcurrentHashMap<>();

    private static void seen(Player p) {
        if (p != null && p.getName() != null) {
            SEEN.put(p.getUniqueId(), p.getName());
        }
    }

    /** A player's name, online or not; "someone" when unknown. */
    public static String name(UUID id) {
        String known = id == null ? null : SEEN.get(id);
        if (known != null) {
            return known;
        }
        try {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                return p.getName();
            }
            OfflinePlayer o = Bukkit.getOfflinePlayer(id);
            return o.getName() == null ? "someone" : o.getName();
        } catch (RuntimeException | LinkageError e) {
            return "someone";
        }
    }

    // ---- the Game ---------------------------------------------------------------------------------------

    @Override
    public String id() {
        return SPEC.id();
    }

    @Override
    public GameKind kind() {
        return SPEC.kind();
    }

    @Override
    public String name() {
        return GroupText.NAME;
    }

    /** Never used: playing together moves no tokens. */
    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_RACE_NIGHT;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled();
    }

    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> aliases() {
        return List.of("together", "play_together");
    }

    @Override
    public List<String> rules() {
        return GroupText.RULES;
    }

    @Override
    public ItemStack tile(Player viewer) {
        Groups.Group g = viewer == null ? null : groups.of(viewer.getUniqueId());
        List<String> lore = new ArrayList<>();
        for (String line : rules()) {
            lore.add("&7" + line);
        }
        lore.add("&eClick to open");
        return Menus.glint(Menus.icon(Material.CAKE, GroupText.tile(g == null ? 0 : g.size()),
                lore.toArray(new String[0])), g != null);
    }

    /** The Together tab's first tile. */
    @Override
    public List<GameTile> tiles(Player viewer) {
        return List.of(new GameTile(Tab.TOGETHER, tile(viewer), id(), -1));
    }

    /** {@code /hcm together}, {@code /hcm group}, the tile, the Clubhouse kit: the Play together screen. */
    @Override
    public void open(Player player, Runnable back) {
        if (plugin() == null) {
            return; // the framework's own tests: no screens
        }
        new PlayTogetherMenu(plugin(), this, player, 0, back).open(player);
    }

    @Override
    public void start() {
        groups.max(settings().maxPlayers());
        loadFamily();
        games().every(this, EVERY, EVERY, this::tick);
        try {
            for (Player p : Bukkit.getOnlinePlayers()) {
                seen(p);
                handle(groups.online(p.getUniqueId())); // a reload: whoever is here is a group again
            }
        } catch (RuntimeException | LinkageError e) {
            // no server (the framework's tests)
        }
    }

    @Override
    public void stop() {
        for (UUID id : new ArrayList<>(waiting.keySet())) {
            closePrompt(id);
        }
        waiting.clear();
        replays.clear();
        toldSitting.clear();
        launches.clear();
        after.clear();
        afterOf.clear();
        soloPick.clear();
        soloLast.clear();
        groups.reset();
    }

    @Override
    public void onJoin(Player player) {
        groups.max(settings().maxPlayers());
        seen(player);
        handle(groups.online(player.getUniqueId()));
    }

    @Override
    public void onQuit(Player player) {
        UUID id = player.getUniqueId();
        waiting.remove(id);
        replays.remove(id);
        toldSitting.remove(id);
        soloPick.remove(id);
        soloLast.remove(id);
        after.remove(id);
        afterOf.remove(id);
        Launch solo = launches.get(id);
        if (solo != null && solo.group == 0) {
            launches.remove(id);
        }
        handle(groups.offline(id));
    }

    @Override
    public List<String> statusLines() {
        List<String> out = new ArrayList<>();
        out.add(groups.all().size() + " group(s), " + family.all().size() + " family link(s)");
        for (Groups.Group g : groups.all()) {
            StringBuilder b = new StringBuilder("group " + g.id() + ": ");
            for (UUID m : g.members()) {
                b.append(name(m)).append(g.isLeader(m) ? "* " : " ");
            }
            b.append("- ").append(g.stage()).append(g.pick() == null ? "" : " " + g.pick().name());
            out.add(b.toString());
        }
        return out;
    }

    // ---- family -----------------------------------------------------------------------------------------

    private void loadFamily() {
        Parlor.Store store = games().metaStore();
        if (store == null) {
            return;
        }
        try {
            family.decode(store.get(FAMILY_KEY));
        } catch (SQLException e) {
            games().logger().log(Level.WARNING, "Playing together: could not read who follows whom", e);
        }
    }

    private void saveFamily() {
        Parlor.Store store = games().metaStore();
        if (store == null) {
            return;
        }
        try {
            store.set(FAMILY_KEY, family.encode());
        } catch (SQLException e) {
            games().logger().log(Level.WARNING, "Playing together: could not save who follows whom", e);
        }
    }

    /**
     * {@code follower} follows {@code followed} from now on (an admin's setup, kept for good). If both are online
     * they are a group at once.
     *
     * @return why not, or {@code null}
     */
    public String follow(UUID follower, UUID followed) {
        Family.No no = family.follow(follower, followed);
        if (no != null) {
            return no.message();
        }
        saveFamily();
        handle(groups.linked(follower, followed));
        return null;
    }

    /** {@code follower} follows nobody from now on. Returns whether they did. */
    public boolean unfollow(UUID follower) {
        boolean did = family.unfollow(follower);
        if (did) {
            saveFamily();
        }
        return did;
    }

    public Family family() {
        return family;
    }

    // ---- asking -----------------------------------------------------------------------------------------

    /** Why {@code from} can't ask {@code to} now, or {@code null}. */
    public Groups.Why whyNot(Player from, Player to) {
        return groups.whyNot(from.getUniqueId(), to.getUniqueId(), this::asksOff, this::mayPlay);
    }

    private boolean asksOff(UUID id) {
        return !games().invites().accepts(id, SPEC.id());
    }

    private boolean mayPlay(UUID id) {
        Player p = games().online(id);
        return p != null && p.hasPermission(com.dierks.homecraft.games.PlayGate.PERMISSION_PLAY);
    }

    /** {@code from} asks {@code to} into their group. Refused with the reason, never silently. */
    public boolean ask(Player from, Player to) {
        seen(from);
        seen(to);
        if (to == null) {
            refuse(from, "That player isn't online.");
            return false;
        }
        Groups.AskResult r = groups.ask(from.getUniqueId(), to.getUniqueId(), now(), settings().askSeconds() * 1000L,
                this::asksOff, this::mayPlay);
        if (!r.sent()) {
            refuse(from, to.getName() + ": " + r.why().words() + ".");
            return false;
        }
        handle(r.events());
        return true;
    }

    /** {@code to} answers the ask waiting for them (the prompt, {@code /hcm group yes|no}). */
    public void answer(Player to, boolean yes) {
        if (groups.askFor(to.getUniqueId()) == null) {
            refuse(to, "Nobody is asking you right now.");
            return;
        }
        handle(groups.answer(to.getUniqueId(), yes));
    }

    /** {@code from} takes back the ask they sent {@code to}. */
    public void cancelAsk(Player from, UUID to) {
        handle(groups.cancelAsk(from.getUniqueId(), to));
    }

    /** The Leave button, {@code /hcm group leave}. */
    public void leave(Player p) {
        if (groups.of(p.getUniqueId()) == null) {
            refuse(p, "You're not in a group.");
            return;
        }
        handle(groups.leave(p.getUniqueId()));
    }

    // ---- picking and going ------------------------------------------------------------------------------

    /** The catalog now. */
    public List<GroupCatalog.Entry> catalog() {
        return listing.get();
    }

    /**
     * {@code p} tapped a game's picture. A leader (or a player alone) picks it: its setup opens, or it goes at once.
     * Anyone else in a group asks the leader, who answers with one tap.
     */
    public void tap(Player p, GroupCatalog.Entry e, Runnable back) {
        UUID id = p.getUniqueId();
        replays.remove(id); // a fresh pick is never a "Play again"
        Groups.Group g = groups.of(id);
        Groups.Pick pick = e.pick();
        if (g != null && !g.isLeader(id)) {
            suggest(p, g, pick);
            return;
        }
        if (busy(id)) {
            Groups.Pick on = pick(id);
            refuse(p, "Your " + (g == null ? "game" : "group") + " is still playing" + (on == null ? "" : " " + on.name())
                    + ". Wait for it to end" + (g == null ? "." : ", or tap End the game."));
            return;
        }
        String problem = GroupCatalog.problem(e, members(id).size());
        if (problem == null) {
            Refusal hold = games().restartRefusal();
            problem = hold == null ? null : hold.message();
        }
        if (problem != null) {
            refuse(p, problem);
            return;
        }
        Taker taker = taking.apply(pick);
        if (taker == null) {
            refuse(p, "That one is closed right now.");
            return;
        }
        setPick(id, pick);
        tellPicking(g, p, pick);
        taker.setup(p, pick, members(id), back);
    }

    /** Replace what {@code leader} picked (a setup screen chose a mode: the same game, a new ref). */
    public void setPick(UUID leader, Groups.Pick pick) {
        Groups.Group g = groups.of(leader);
        if (g == null) {
            soloPick.put(leader, pick);
        } else {
            groups.pick(leader, pick);
        }
    }

    /** "Play again": the last game, straight to Go with what it was set up with. */
    public void again(Player p, Runnable back) {
        UUID id = p.getUniqueId();
        Groups.Pick last = last(id);
        GroupCatalog.Entry e = GroupCatalog.find(catalog(), last);
        if (last == null || e == null) {
            refuse(p, "That one is closed right now - pick another.");
            return;
        }
        Groups.Group g = groups.of(id);
        if (g != null && !g.isLeader(id)) {
            suggest(p, g, last);
            return;
        }
        if (busy(id)) {
            refuse(p, "Your game is still going.");
            return;
        }
        String problem = GroupCatalog.problem(e, members(id).size());
        if (problem != null) {
            refuse(p, problem);
            return;
        }
        setPick(id, last);
        replays.add(id);
        go(p);
        if (!busy(id)) {
            replays.remove(id); // it didn't go
        }
    }

    /** Whether {@code leader}'s Go is a "Play again" (asked once: a game with a setup of its own skips it). */
    boolean replay(UUID leader) {
        return replays.remove(leader);
    }

    private final Set<UUID> replays = new HashSet<>();

    private void suggest(Player p, Groups.Group g, Groups.Pick pick) {
        Player leader = games().online(g.leader());
        if (leader == null || !groups.suggest(p.getUniqueId(), pick, now())) {
            refuse(p, "Your leader isn't here to say Go.");
            return;
        }
        p.sendMessage(Text.of("&d" + leader.getName() + " &7has been asked: &f" + pick.name() + "&7. They tap Go."));
        chime(p, 1.4f);
        title(p, "&d" + pick.name() + "?", "&7Asking " + leader.getName() + "...", 40);
        prompt(leader, GroupPromptMenu.Kind.SUGGEST, p.getUniqueId(), pick, now() + Groups.SUGGEST_MS);
        leader.sendMessage(line("&d" + p.getName() + " &7wants to play &f" + pick.name() + "&7.", "&a[Go]",
                "/hcm group go", "&c[Not now]", "/hcm group no"));
    }

    /** The leader's one tap on a member's suggestion: it is picked and goes, as if they had tapped it. */
    public void acceptSuggestion(Player leader) {
        Groups.Suggestion s = groups.takeSuggestion(leader.getUniqueId());
        closePrompt(leader.getUniqueId());
        if (s == null) {
            refuse(leader, "Nobody is asking for a game right now.");
            return;
        }
        if (busy(leader.getUniqueId())) {
            refuse(leader, "Your group is still playing.");
            return;
        }
        GroupCatalog.Entry e = GroupCatalog.find(catalog(), s.pick());
        String problem = GroupCatalog.problem(e, members(leader.getUniqueId()).size());
        if (problem != null) {
            refuse(leader, problem);
            return;
        }
        setPick(leader.getUniqueId(), s.pick());
        Taker taker = taking.apply(s.pick());
        if (taker != null && needsChoice(s.pick())) {
            taker.setup(leader, s.pick(), members(leader.getUniqueId()), null); // their pictures, then Go
            return;
        }
        if (GroupCatalog.HIDE_OUT.equals(s.pick().gameId())) {
            replays.add(leader.getUniqueId()); // one Go is enough: whoever asked sees nothing of a second screen
        }
        go(leader);
        if (!busy(leader.getUniqueId())) {
            replays.remove(leader.getUniqueId()); // it didn't go
        }
    }

    /**
     * Whether {@code pick} can't go yet: The Floor Is Lava with no way to play it chosen (its tile on the screen,
     * which a member's tap suggests as it is). Every other game's pick is all its Go needs.
     */
    static boolean needsChoice(Groups.Pick pick) {
        return pick != null && GroupCatalog.Kind.LAVA.name().equals(pick.kind()) && LavaMode.of(pick.ref()) == null;
    }

    /**
     * The Go on a line-up's own screen (a race's, a drop's, golf's): the game that screen shows, whatever the group
     * has played since. A leader's goes; a member's asks the leader, as their tap on its picture would (also from a
     * race's results screen, while the race is still being tidied away).
     */
    public void goLineUp(Player p, String gameId, String ref) {
        UUID id = p.getUniqueId();
        GroupCatalog.Entry e = GroupCatalog.find(catalog(), new Groups.Pick("", gameId, ref, ref));
        Groups.Group g = groups.of(id);
        boolean asks = g != null && !g.isLeader(id);
        if (!asks && busy(id)) {
            refuse(p, "Your game is already on its way.");
            return;
        }
        String problem = GroupCatalog.problem(e, members(id).size());
        if (problem != null) {
            refuse(p, problem);
            return;
        }
        if (asks) {
            suggest(p, g, e.pick());
            return;
        }
        replays.remove(id);
        setPick(id, e.pick());
        go(p);
    }

    /** The leader turns a suggestion down. */
    public void declineSuggestion(Player leader) {
        Groups.Suggestion s = groups.takeSuggestion(leader.getUniqueId());
        closePrompt(leader.getUniqueId());
        Player from = s == null ? null : games().online(s.from());
        if (from != null) {
            from.sendMessage(Text.of("&7" + leader.getName() + " said not now."));
        }
    }

    /**
     * Go, for whatever {@code leader} picked: friends get the countdown, then everyone coming is gathered and the
     * game's own start takes them. A player alone goes at once.
     */
    public void go(Player leader) {
        UUID id = leader.getUniqueId();
        Groups.Group g = groups.of(id);
        Groups.Pick pick = pick(id);
        if (pick == null) {
            refuse(leader, "Pick a game first.");
            return;
        }
        if (g != null && !g.isLeader(id)) {
            refuse(leader, "Only " + name(g.leader()) + " (your group's leader) can tap Go.");
            return;
        }
        if (busy(id)) {
            refuse(leader, "Your game is already on its way.");
            return;
        }
        Refusal hold = games().restartRefusal();
        if (hold != null) {
            games().tell(leader, hold);
            return;
        }
        if (g == null) {
            gather(id, 0, pick, List.of(id));
            return;
        }
        List<Groups.Event> events = new ArrayList<>();
        List<UUID> prompt = groups.go(id, now(), settings().goSeconds() * 1000L, events);
        if (prompt == null) {
            refuse(leader, "Pick a game first.");
            return;
        }
        for (UUID m : g.members()) {
            Player p = games().online(m);
            if (p == null || m.equals(id)) {
                continue;
            }
            title(p, "&d" + pick.name() + "!", "&7with " + leader.getName(), 50);
            chime(p, 1.6f);
            if (prompt.contains(m)) {
                prompt(p, GroupPromptMenu.Kind.GO, id, pick, g.goAt());
                p.sendMessage(line("&d" + leader.getName() + " &7picked &f" + pick.name() + "&7. You go along in "
                        + settings().goSeconds() + " s.", "&c[Not this one]", "/hcm group notthis", null, null));
            }
        }
        if (!prompt.isEmpty()) {
            leader.sendMessage(Text.of("&7Going in " + settings().goSeconds() + " seconds..."));
        }
        handle(events);
    }

    /** "Not this one": {@code p} sits this game out, and stays in the group. */
    public void notThisOne(Player p) {
        Groups.Group g = groups.of(p.getUniqueId());
        if (g == null || !groups.notThisOne(p.getUniqueId())) {
            refuse(p, "There's no game starting for you to sit out.");
            return;
        }
        closePrompt(p.getUniqueId());
        toldSitting.add(p.getUniqueId()); // said here, at once: not again when the others set off
        p.sendMessage(Text.of("&7You sit this one out. You're still in the group, and in the next game."));
        Player leader = games().online(g.leader());
        if (leader != null) {
            leader.sendMessage(Text.of("&7" + p.getName() + " sits this one out."));
        }
    }

    /** The leader's "End the game". */
    public void end(Player leader) {
        UUID id = leader.getUniqueId();
        Launch l = launch(id);
        Groups.Group g = groups.of(id);
        if (l == null || !l.started) {
            refuse(leader, "No game is going right now.");
            return;
        }
        if (g != null && !g.isLeader(id)) {
            refuse(leader, "Only " + name(g.leader()) + " (your group's leader) can end the game.");
            return;
        }
        Taker t = taking.apply(l.pick);
        if (t == null || !t.end(leader, l.pick, l.here())) {
            refuse(leader, l.pick.name() + " ends by itself in a moment.");
        }
    }

    // ---- gathering and the game's life ------------------------------------------------------------------

    private void gather(UUID leader, long group, Groups.Pick pick, List<UUID> coming) {
        Launch l = new Launch(leader, group, pick, coming, now() + GATHER_MS);
        launches.put(l.key(), l);
        for (UUID id : coming) {
            closePrompt(id);
            if (group != 0) {
                launches.remove(id); // a game they had started alone before they joined: this Go is theirs now
            }
            Player p = games().online(id);
            if (p != null) {
                closeScreens(p);
                Clubhouse.joinIn(games(), p, course(pick)); // a Watch from an earlier race is over
            }
        }
        step(l);
    }

    /** The course a race or a drop is on: what a Watch tapped before it was for; {@code null} for any other game. */
    private static String course(Groups.Pick pick) {
        return GroupCatalog.TRIALS.equals(pick.gameId()) ? pick.ref() : null;
    }

    /** One look at a Go that is gathering: everyone free yet? Then the game's start. */
    private void step(Launch l) {
        Taker taker = taking.apply(l.pick);
        Player leader = games().online(l.leader);
        if (taker == null || leader == null) {
            abandon(l, null);
            return;
        }
        boolean all = true;
        for (UUID id : l.here()) {
            Player p = games().online(id);
            if (p == null) {
                continue;
            }
            if (!ready(p, taker.place())) {
                all = false;
                move(p, taker.place(), l);
            }
        }
        if (!all && now() < l.deadline) {
            return;
        }
        List<Player> ready = new ArrayList<>();
        for (UUID id : l.here()) {
            Player p = games().online(id);
            if (p == null) {
                continue;
            }
            if (ready(p, taker.place())) {
                ready.add(p);
            } else {
                String why = holdUp(p);
                l.left.add(id);
                p.sendMessage(Text.of("&7You couldn't get to " + l.pick.name() + " in time. You're in the next game."));
                if (!id.equals(l.leader)) {
                    leader.sendMessage(Text.of("&7" + p.getName() + " couldn't come this time (" + why + ")."));
                }
            }
        }
        if (!ready.contains(leader)) {
            abandon(l, "You're not free to play right now - finish what you're doing, then tap Go again.");
            return;
        }
        String problem = taker.start(leader, l.pick, ready);
        replays.remove(l.leader); // "Play again" was for this start only (a game that has no setup never asks)
        if (problem != null) {
            abandon(l, problem);
            return;
        }
        l.started = true;
        l.startedAt = now();
        for (UUID id : l.coming) {
            Clubhouse.watchUsed(games(), id); // whoever watches this one is in the next
        }
        if (l.group != 0) {
            groups.playing(l.group);
        }
    }

    /** A Go that came to nothing: said why, and the group is between games again. */
    private void abandon(Launch l, String why) {
        launches.remove(l.key(), l);
        if (l.group != 0) {
            groups.over(l.group, false);
        }
        Player leader = games().online(l.leader);
        if (leader != null && why != null && !why.isEmpty()) {
            refuse(leader, why);
        }
    }

    /**
     * Whether {@code p} is where {@code place} says, ready for the game's own start: at home, that means standing so
     * that a game may take them ({@link com.dierks.homecraft.games.world.WorldSessions#standingRefusal}: not in
     * water, not riding, no chest open, not just hurt), or the game would refuse them and they'd be left behind.
     */
    boolean ready(Player p, Place place) {
        Session s = games().sessions().session(p);
        boolean inClub = Clubhouse.hangingOut(games(), p.getUniqueId()) && s != null
                && s.phase() == Session.Phase.ACTIVE;
        return switch (place) {
            case FREE -> inClub || atHome(p, s);
            case HOME -> atHome(p, s);
            case CLUBHOUSE -> inClub;
            case HUB -> inHub(p) && s != null && s.phase() == Session.Phase.ACTIVE;
        };
    }

    private boolean atHome(Player p, Session s) {
        return s == null && games().sessions().home(p) && games().sessions().standingRefusal(p) == null;
    }

    private boolean inHub(Player p) {
        Hub hub = Hub.running(games());
        return hub != null && hub.inside(p);
    }

    /** Send {@code p} on their way to {@code place}: out of whatever they are in, then into where the game lives. */
    private void move(Player p, Place place, Launch l) {
        UUID id = p.getUniqueId();
        Session s = games().sessions().session(p);
        boolean inClub = Clubhouse.inside(games(), id);
        boolean stay = (place == Place.FREE && inClub) || (place == Place.CLUBHOUSE && inClub)
                || (place == Place.HUB && inHub(p));
        if (s != null && !stay) {
            if (s.phase() == Session.Phase.ACTIVE && l.sent.add(id)) {
                p.sendMessage(Text.of("&7Off to " + l.pick.name() + " with your group!"));
                games().sessions().leave(p, EndReason.COMMAND);
            }
            return;
        }
        if (s != null || !games().sessions().home(p)) {
            return; // on their way
        }
        if (games().sessions().standingRefusal(p) != null) {
            free(p, l);
            return;
        }
        if ((place != Place.CLUBHOUSE && place != Place.HUB) || !mayTry(l, id)) {
            return;
        }
        if (place == Place.CLUBHOUSE) {
            Clubhouse.go(games(), p);
        } else {
            Hub hub = Hub.running(games());
            if (hub != null) {
                games().guard(hub, () -> hub.visit(p));
            }
        }
    }

    /** Whether to send {@code id} in (again): an entry refused at the last moment is tried again, a few times. */
    private boolean mayTry(Launch l, UUID id) {
        long now = now();
        long[] tries = l.tries.computeIfAbsent(id, k -> new long[]{0, 0});
        if (tries[0] >= TRIES || (tries[0] > 0 && now - tries[1] < TRY_EVERY_MS)) {
            return false;
        }
        tries[0]++;
        tries[1] = now;
        return true;
    }

    /**
     * Someone coming who is at home but can't be taken as they stand: what can be done for them is done (a chest
     * closed, off the horse, out of bed), and for the rest (in water, just hurt) they see and hear that the game is
     * waiting, and the leader reads who for.
     */
    private void free(Player p, Launch l) {
        closeScreens(p);
        try {
            if (p.isInsideVehicle()) {
                p.leaveVehicle();
            }
            if (p.isSleeping()) {
                p.wakeup(false);
            }
        } catch (RuntimeException | LinkageError e) {
            // they get up themselves
        }
        if (games().sessions().standingRefusal(p) == null) {
            return; // the next look takes them
        }
        long now = now();
        Long last = l.cued.get(p.getUniqueId());
        if (last != null && now - last < CUE_EVERY_MS) {
            return;
        }
        l.cued.put(p.getUniqueId(), now);
        boolean wet = wet(p);
        title(p, "&d" + l.pick.name() + "!", wet ? "&bOut of the water!" : climbing(p) ? "&eDown to the ground!"
                : "&eStand still a moment!", 40);
        chime(p, 1.6f);
        Player leader = games().online(l.leader);
        if (last == null && leader != null && !leader.equals(p)) {
            leader.sendMessage(Text.of("&7Waiting for " + p.getName() + " (" + holdUp(p) + ")..."));
        }
    }

    private static boolean wet(Player p) {
        try {
            return p.isInWater();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** On a ladder, a vine or scaffolding: they won't land by waiting. */
    private static boolean climbing(Player p) {
        try {
            return p.isClimbing();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** What keeps {@code p} from coming, in a few words for the leader. */
    private String holdUp(Player p) {
        if (games().sessions().session(p) != null || !games().sessions().home(p)
                || games().sessions().standingRefusal(p) == null) {
            return "still busy";
        }
        return wet(p) ? "in the water" : climbing(p) ? "climbing" : "not standing still";
    }

    void tick() {
        long now = now();
        handle(groups.tick(now));
        for (Launch l : new ArrayList<>(launches.values())) {
            if (!l.started) {
                step(l);
                continue;
            }
            if (now - l.startedAt < SETTLE_MS) {
                continue;
            }
            Taker t = taking.apply(l.pick);
            boolean running = t != null && games().guard(this, () -> t.running(l.pick, l.here(), l), false);
            l.idle = running ? 0 : l.idle + 1;
            if (l.idle >= 2) {
                finished(l);
            }
        }
        for (UUID id : new ArrayList<>(after.keySet())) {
            afterGame(id, now);
        }
        for (UUID id : new ArrayList<>(waiting.keySet())) {
            showWaiting(id, now);
        }
    }

    /** The game is over: between games again, and the leader's screen is on its way. */
    private void finished(Launch l) {
        launches.remove(l.key(), l);
        UUID leader = l.leader;
        boolean played = l.sawRound || !rounds(l.pick);
        if (l.group != 0) {
            groups.over(l.group, played);
            Groups.Group g = groups.get(l.group);
            if (g != null) {
                leader = g.leader();
            }
        } else {
            if (played) {
                soloLast.put(leader, l.pick);
            }
            soloPick.remove(leader);
        }
        Taker t = taking.apply(l.pick);
        if (t != null && !t.screenAfter()) {
            return;
        }
        after.put(leader, new long[]{now() + AFTER_MS, now() + AFTER_TRY_MS});
        afterOf.put(leader, l);
    }

    /** Whether {@code pick} is played in rounds from a setup screen, which may be closed with no round played. */
    private static boolean rounds(Groups.Pick pick) {
        return GroupCatalog.HIDE_SEEK.equals(pick.gameId()) || GroupCatalog.HIDE_OUT.equals(pick.gameId())
                || GroupCatalog.SNOWBALL.equals(pick.gameId());
    }

    /** After a game: the leader's Play together screen, once their hands are free (their results screen is replaced). */
    private void afterGame(UUID id, long now) {
        long[] when = after.get(id);
        Player p = games().online(id);
        if (when == null || p == null || now > when[1]) {
            after.remove(id);
            afterOf.remove(id);
            return;
        }
        if (now < when[0]) {
            return;
        }
        Launch l = afterOf.get(id);
        Taker t = l == null ? null : taking.apply(l.pick);
        if (t != null && !busy(id) && games().guard(this, () -> t.running(l.pick, l.here(), l), false)) {
            // they tapped the game's own Play again meanwhile: it is on again, and this screen waits for its end
            after.remove(id);
            afterOf.remove(id);
            l.idle = 0;
            l.startedAt = now;
            launches.put(l.key(), l);
            if (l.group != 0 && groups.get(l.group) != null) {
                groups.pick(groups.get(l.group).leader(), l.pick);
                List<Groups.Event> none = new ArrayList<>();
                groups.go(groups.get(l.group).leader(), now, 0, none);
                groups.playing(l.group);
            }
            return;
        }
        if (busy(id) || promptOpen(p) || !handsFree(p, true)) {
            return; // a prompt they are looking at is answered first: never swapped under their finger
        }
        Waiting w = waiting.get(id);
        if (w != null && w.kind() == GroupPromptMenu.Kind.SUGGEST && now < w.until() && plugin() != null
                && !shown.contains(id) && stillAsked(id, w)) {
            open(id, p, w); // a member asked for a game from the results: that first, then the games
            return;
        }
        after.remove(id);
        afterOf.remove(id);
        if (plugin() != null) {
            new PlayTogetherMenu(plugin(), this, p, 0, null).open(p);
        }
    }

    /**
     * Whether a screen may open on {@code p} now: nothing but their own inventory open (or, {@code overGames}, a
     * games screen such as a results page, which it replaces), nothing on the cursor, and somewhere a screen is
     * wanted (at home, or hanging out in the Clubhouse or the Hub; never in the middle of a game).
     */
    public boolean handsFree(Player p, boolean overGames) {
        try {
            InventoryType open = p.getOpenInventory().getType();
            boolean none = open == InventoryType.CRAFTING || open == InventoryType.CREATIVE;
            boolean ours = overGames && p.getOpenInventory().getTopInventory().getHolder(false) instanceof GameMenu;
            ItemStack cursor = p.getItemOnCursor();
            boolean empty = cursor == null || cursor.getType().isAir();
            Session s = games().sessions().session(p);
            boolean place = s == null ? games().sessions().home(p)
                    : s.phase() == Session.Phase.ACTIVE && (Clubhouse.hangingOut(games(), p.getUniqueId()) || inHub(p));
            return (none || ours) && empty && place;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    // ---- prompts ----------------------------------------------------------------------------------------

    /** Show {@code p} a picture prompt now if their hands are free, else as soon as they are (until {@code until}). */
    private void prompt(Player p, GroupPromptMenu.Kind kind, UUID about, Groups.Pick pick, long until) {
        waiting.put(p.getUniqueId(), new Waiting(kind, about, pick, until));
        shown.remove(p.getUniqueId());
        showWaiting(p.getUniqueId(), now());
    }

    private void showWaiting(UUID id, long now) {
        Waiting w = waiting.get(id);
        Player p = games().online(id);
        if (w == null || p == null || now >= w.until() || !stillAsked(id, w)) {
            closePrompt(id);
            return;
        }
        if (plugin() == null || shown.contains(id) || promptOpen(p) || !handsFree(p, false)) {
            return; // shown once: an Esc is not an answer, and a screen that came back every second would loop
        }
        open(id, p, w);
    }

    private void open(UUID id, Player p, Waiting w) {
        shown.add(id);
        new GroupPromptMenu(plugin(), this, p, w.kind(), w.about(), w.pick(), w.until()).open(p);
    }

    /** Whether the thing a prompt asks about is still waiting for {@code id}'s answer. */
    private boolean stillAsked(UUID id, Waiting w) {
        Groups.Group g = groups.of(id);
        return switch (w.kind()) {
            case ASK -> groups.askFor(id) != null && groups.askFor(id).from().equals(w.about());
            case GO -> g != null && g.stage() == Groups.Stage.COUNTDOWN && !g.sitting(id);
            case SUGGEST -> g != null && g.isLeader(id) && g.suggestion() != null;
        };
    }

    private static boolean promptOpen(Player p) {
        try {
            return p.getOpenInventory().getTopInventory().getHolder(false) instanceof GroupPromptMenu;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** The prompt for {@code id} is over: forgotten, and closed if they are looking at it. */
    private void closePrompt(UUID id) {
        waiting.remove(id);
        shown.remove(id);
        Player p = games().online(id);
        if (p != null && promptOpen(p)) {
            p.closeInventory();
        }
    }

    /**
     * Close what a player has open before they are taken to a game: a games screen, or a chest (they can't be taken
     * with one open). Never while something is on their cursor or lies in the open screen's slots of their own (a
     * crafting table, an anvil): closing those could drop it, so they put it down themselves.
     */
    private void closeScreens(Player p) {
        try {
            org.bukkit.inventory.InventoryView view = p.getOpenInventory();
            InventoryType type = view.getType();
            if (type == InventoryType.CRAFTING || type == InventoryType.CREATIVE) {
                return; // nothing but their own things
            }
            if (view.getTopInventory().getHolder(false) instanceof GameMenu) {
                p.closeInventory();
                return;
            }
            ItemStack cursor = p.getItemOnCursor();
            boolean hand = cursor != null && !cursor.getType().isAir();
            if (!hand && (KEEPS.contains(type.name()) || view.getTopInventory().isEmpty())) {
                p.closeInventory();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // nothing open
        }
    }

    /**
     * The screens whose things stay in their block when they close. By name: a switch on the type itself would load
     * the server's registries with this class, which the tests don't have.
     */
    private static final Set<String> KEEPS = Set.of("CHEST", "ENDER_CHEST", "BARREL", "SHULKER_BOX", "HOPPER",
            "DISPENSER", "DROPPER", "FURNACE", "BLAST_FURNACE", "SMOKER", "BREWING", "LECTERN");

    // ---- what happened ----------------------------------------------------------------------------------

    /** Do and say what {@code events} are. */
    void handle(List<Groups.Event> events) {
        Set<Long> changed = new HashSet<>();
        for (Groups.Event e : events) {
            if (e instanceof Groups.Formed f) {
                changed.add(f.group());
                Groups.Pick had = soloPick.get(f.leader());
                if (had != null) {
                    groups.pick(f.leader(), had); // they were setting a game up: a friend who joined is in it now
                }
                for (UUID m : f.members()) {
                    soloPick.remove(m);
                    Player p = games().online(m);
                    if (p == null) {
                        continue;
                    }
                    String others = others(f.members(), m);
                    p.sendMessage(Text.of("&dYou and " + others + " are a group now! &7" + (m.equals(f.leader())
                            ? "Pick a game on the Play together screen (/hcm together)."
                            : name(f.leader()) + " picks the games; you go along.")));
                    title(p, "&dPlaying together!", "&7with " + others, 50);
                    chime(p, 1.8f);
                }
            } else if (e instanceof Groups.Joined j) {
                changed.add(j.group());
                soloPick.remove(j.player());
                Groups.Group g = groups.get(j.group());
                if (g != null) {
                    say(g, "&a" + name(j.player()) + " joined the group. &7(" + g.size() + " of " + groups.max() + ")");
                    Player p = games().online(j.player());
                    if (p != null) {
                        title(p, "&dPlaying together!", "&7with " + others(g.members(), j.player()), 50);
                        chime(p, 1.8f);
                    }
                }
            } else if (e instanceof Groups.Left l) {
                changed.add(l.group());
                left(l);
            } else if (e instanceof Groups.NewLeader n) {
                changed.add(n.group());
                Groups.Group g = groups.get(n.group());
                Player p = games().online(n.leader());
                Launch on = launches.get((Object) n.group());
                if (on != null) {
                    on.leader = n.leader(); // the game going on is theirs to end, and to follow with the next one
                }
                if (g != null) {
                    say(g, "&6" + name(n.leader()) + " leads the group now.");
                }
                if (p != null) {
                    title(p, "&6★ You're the leader now", "&7You pick the games", 60);
                    chime(p, 1.2f);
                    after.putIfAbsent(n.leader(), new long[]{now() + 1_000L, now() + AFTER_TRY_MS});
                }
            } else if (e instanceof Groups.Ended x) {
                Player p = games().online(x.last());
                if (p != null) {
                    p.sendMessage(Text.of("&7Your group has ended. &8(Ask someone on the Play together screen any time.)"));
                }
                launches.remove((Object) x.group()); // a game going on plays to its end on its own
            } else if (e instanceof Groups.NoRoom n) {
                Player p = games().online(n.player());
                Groups.Group g = groups.get(n.group());
                if (p != null) {
                    refuse(p, "That group is full (" + groups.max() + "), so you couldn't join it.");
                }
                Player leader = g == null ? null : games().online(g.leader());
                if (leader != null) {
                    leader.sendMessage(Text.of("&7" + name(n.player()) + " couldn't join: your group is full."));
                }
            } else if (e instanceof Groups.Asked a) {
                asked(a.ask());
            } else if (e instanceof Groups.AskOver o) {
                askOver(o);
            } else if (e instanceof Groups.Gather g) {
                Groups.Group group = groups.get(g.group());
                if (group != null && group.pick() != null) {
                    for (UUID m : group.members()) {
                        Player p = games().online(m);
                        if (p != null && group.sitting(m) && !m.equals(group.leader()) && !toldSitting.remove(m)) {
                            p.sendMessage(Text.of("&7You sit " + group.pick().name() + " out. You're in the next game."));
                        }
                    }
                    gather(group.leader(), group.id(), group.pick(), group.coming());
                }
            } else if (e instanceof Groups.LaunchOff off) {
                Launch l = launches.get((Object) off.group());
                if (l != null && !l.started) {
                    launches.remove(l.key(), l);
                }
                Groups.Group g = groups.get(off.group());
                if (g != null) {
                    say(g, "&7That game was called off: the group has a new leader.");
                }
            }
        }
        for (long id : changed) {
            Groups.Group g = groups.get(id);
            if (g != null) {
                takers.lineUp(g);
            }
        }
    }

    private void left(Groups.Left l) {
        UUID id = l.player();
        waiting.remove(id);
        Player p = games().online(id);
        Groups.Group g = groups.get(l.group());
        if (l.why() != Groups.Leave.OFFLINE) {
            takers.leftGroup(id); // out of a line-up; never out of a game that is on
        }
        if (p != null) {
            switch (l.why()) {
                case BUTTON -> p.sendMessage(Text.of("&7You left the group." + backAgain(id)));
                case WITH -> p.sendMessage(Text.of(groups.of(id) == null ? "&7Your group has ended."
                        : "&7You left the group too, with the one you follow."));
                default -> {
                    // joining another group says so itself
                }
            }
        }
        if (g != null) {
            say(g, "&7" + name(id) + (l.why() == Groups.Leave.OFFLINE ? " went offline and" : "") + " left the group.");
        }
        for (Launch launch : launches.values()) {
            if (launch.group == l.group()) {
                launch.left.add(id);
            }
        }
    }

    /** For someone followed who left with nobody but their followers: how to be a group again. */
    private String backAgain(UUID id) {
        if (groups.of(id) != null) {
            return "";
        }
        for (UUID f : family.followers(id)) {
            if (groups.isOnline(f) && groups.of(f) == null) {
                return " Tap " + name(f) + " on Ask a friend to play together again.";
            }
        }
        return "";
    }

    private void asked(Groups.Ask a) {
        Player from = games().online(a.from());
        Player to = games().online(a.to());
        if (from == null || to == null) {
            return;
        }
        from.sendMessage(Text.of("&aAsked " + to.getName() + " to play together. &7Waiting for their answer..."));
        to.sendMessage(line("&d" + from.getName() + " &7asks: &fplay together?", "&a[Join]", "/hcm group yes",
                "&c[No thanks]", "/hcm group no"));
        try {
            Sounds.received(to);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
        prompt(to, GroupPromptMenu.Kind.ASK, a.from(), null, a.expiresAt());
    }

    private void askOver(Groups.AskOver o) {
        Groups.Ask a = o.ask();
        Player from = games().online(a.from());
        Player to = games().online(a.to());
        closePrompt(a.to());
        switch (o.end()) {
            case NO -> {
                if (from != null) {
                    from.sendMessage(Text.of("&7" + name(a.to()) + " said no thanks."));
                }
                if (to != null) {
                    to.sendMessage(Text.of("&7You said no thanks."));
                }
            }
            case EXPIRED -> {
                if (from != null) {
                    from.sendMessage(Text.of("&7" + name(a.to()) + " didn't answer. You can ask again any time."));
                }
                if (to != null) {
                    to.sendMessage(Text.of("&7" + name(a.from()) + "'s ask has run out."));
                }
            }
            case CANCELLED, OFFLINE -> {
                if (to != null) {
                    to.sendMessage(Text.of("&7" + name(a.from()) + "'s ask was called off."));
                }
                if (from != null && o.end() == Groups.AskEnd.OFFLINE) {
                    from.sendMessage(Text.of("&7" + name(a.to()) + " went offline."));
                }
            }
            case FULL -> {
                if (to != null) {
                    refuse(to, name(a.from()) + "'s group is full now.");
                }
                if (from != null) {
                    from.sendMessage(Text.of("&7" + name(a.to()) + " said yes, but your group is full."));
                }
            }
            default -> {
                // yes: the join says so
            }
        }
    }

    private void tellPicking(Groups.Group g, Player leader, Groups.Pick pick) {
        if (g == null) {
            return;
        }
        for (UUID m : g.members()) {
            Player p = games().online(m);
            if (p != null && !m.equals(leader.getUniqueId())) {
                p.sendActionBar(Text.of("&d" + leader.getName() + " &7is picking: &f" + pick.name()));
            }
        }
    }

    // ---- saying things ----------------------------------------------------------------------------------

    /** Tell {@code p} why not: a red line, the refused sound, and the console's copy ({@link GamesService#tell}). */
    public void refuse(Player p, String why) {
        games().tell(p, Refusal.of(why));
    }

    void say(Groups.Group g, String line) {
        for (UUID m : g.members()) {
            Player p = games().online(m);
            if (p != null) {
                p.sendMessage(Text.of(line));
            }
        }
    }

    private static String others(List<UUID> members, UUID me) {
        List<String> out = new ArrayList<>();
        for (UUID m : members) {
            if (!m.equals(me)) {
                out.add(name(m));
            }
        }
        return out.isEmpty() ? "your group" : String.join(", ", out);
    }

    /** A chat line with up to two buttons (Java clicks them; Bedrock reads the command). */
    private static Component line(String text, String yes, String yesCommand, String no, String noCommand) {
        Component c = Text.of(text + " ");
        c = c.append(button(yes, yesCommand));
        if (no != null) {
            c = c.append(Text.of(" ")).append(button(no, noCommand));
        }
        return c;
    }

    private static Component button(String label, String command) {
        return Text.of(label).clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(Text.of("&7" + command)));
    }

    /** What a Bedrock player (who can't click chat) types for a prompt. */
    public static String typed(Player p, String command) {
        return Bedrock.is(p) ? " &8(type " + command + ")" : "";
    }

    static void title(Player p, String big, String small, int stayTicks) {
        try {
            p.showTitle(Title.title(Text.of(big), Text.of(small), Title.Times.times(Duration.ofMillis(200),
                    Duration.ofMillis(stayTicks * 50L), Duration.ofMillis(400))));
        } catch (RuntimeException | LinkageError ignored) {
            // a title is decoration
        }
    }

    static void chime(Player p, float pitch) {
        try {
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    /** The line-up a group's leader hosts (a race's or golf's), or {@code null}. */
    PartyLobby lineUpOf(UUID leader) {
        return games().parties().of(leader);
    }
}
