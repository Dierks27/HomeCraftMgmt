package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.arcade.feast.FeastRules;
import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.NoPush;
import com.dierks.homecraft.games.RestartHold;
import com.dierks.homecraft.games.event.NightRunner;
import com.dierks.homecraft.games.event.RaceNight;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.GenRegionGuard;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The Clubhouse (CLUBHOUSE-SPEC; the owner: "a waiting room ... and the same room after the race so
 * folks can hang out and joke around and talk about what happened"): one room in the Games world
 * where racers wait before a race and hang out after it.
 *
 * <p><b>A place, not a new engine.</b> Everyone in the Clubhouse is in a world session: the
 * Clubhouse's own ({@code /hcm play clubhouse}, "Go to the Clubhouse" on the party screen, "Wait in
 * the Clubhouse" for Race Night, a Watch button), or a race's or a round of golf's handed to it in
 * place when it ends ({@link ClubDoor#takeIn}). Being seated for a race from here hands the session
 * the other way ({@link ClubDoor#handOut}): one session all along, so a player's things are saved
 * once and come back once, on every way out (Leave game, a quit, a kick, the restart hold, the
 * Clubhouse or the games switched off, a reload, a failure; a crash too, at the next join).
 *
 * <p><b>Off means off.</b> The other games only ever reach the Clubhouse through {@link #door}, which
 * is there only while {@code games.clubhouse.enabled} is on and the room is built and checked (or an
 * owner-built room is set): otherwise every flow does exactly what it did before.
 *
 * <p><b>In the room</b>: nobody is hurt or pushed (the world session and {@link NoPush}), nobody
 * changes a block (the box is guarded, like the Falling Floors arena's), chat is the server's. The
 * kit: Party (while in a party race's lobby), Results (the last results screen), Go now and Stay here
 * (while on the way to a course or a round), Watch live (while a race is going), Games and Leave game.
 * Anyone here longer than {@code max_minutes} with no race or party going is sent home, with a
 * warning a minute before; the restart hold sends everyone home a minute after it starts or after
 * they arrive from a race or golf already going (and always before the restart's own minute), and
 * from a little over a minute before the restart, when an arrival could not get that minute, nobody
 * is taken in at all ({@link #closingForRestart}).
 *
 * <p><b>The board</b> shows the last event's result (a party race's times and gaps, Race Night's
 * points, golf's strokes), drawn only on a new result. At the end of Race Night its top three stand
 * on the podium for "Photo time!", with a firework over 1st.
 *
 * <p><b>Through the Clubhouse</b> (0.38.3, the owner: "Can you make it so we go to the clubhouse when
 * click into a game? I just feel like the clubhouse isnt really used"). A Start on a course or a mini
 * golf course comes here first ({@code solo_first}, {@link #lobby}): "Off to Sky Rings!", a countdown of
 * {@code first_seconds} on the action bar, then the session is handed out to the start ({@link
 * #goNext}); "Go now" skips the wait and "Stay here" calls it off. A solo run's finish or a round
 * alone's end comes back here ({@code solo_after}) with that player's own results ({@link
 * #soloResult}: never the board or the shared Results), and Play again hands them straight out again.
 * The Games item opens the Games screen here: courses and golf start by hand-out, cabinets play on
 * their screens right here, and games of luck, Falling Floors and Race Night stay outside (the play
 * gate's step 0). {@link ClubRoute} holds every fallback: with the Clubhouse off, a course in another
 * world, the restart hold, a rider or a test run, everything is exactly as before.
 *
 * <p>The Family Feast's tables (0.38.6) show the family's food as it goes in at the Feast Pot in the home world, and
 * a helper who hasn't seen the full table gets the room's ceremony when they come in ({@link #feast}); the Feast's
 * own service, on the Arcade side, does the counting and the paying.
 *
 * <p>Nothing here moves a token, and nothing counts toward a board, quest, achievement or the Cup.
 * It runs inside the framework's guard: a bug switches the Clubhouse off, never a race.
 */
public final class Clubhouse implements Game, ClubDoor, com.dierks.homecraft.games.GamesService.ParlorHost {

    /** Built: it follows its config switch (shipped on). */
    static final boolean IMPLEMENTED = true;

    public static final GameSpec<ClubhouseSettings> SPEC = new GameSpec<>("clubhouse", GameKind.TRIAL,
            ClubhouseSettings.KEYS, ClubhouseSettings.defaults(), ClubhouseSettings::parse, Clubhouse::new, null);

    /** The Clubhouse's own sessions' ref. */
    public static final String REF = "clubhouse";
    /** The kit's actions ({@code leave} is the kit guard's own: two clicks end the session). */
    static final String PARTY = "party";
    static final String RESULTS = "results";
    static final String WATCH = "watch";
    /** 0.38.3: "Go now: Sky Rings", "Stay here - hang out" and "Games - pick a game". */
    static final String GO_NOW = "go_now";
    static final String STAY = "stay";
    static final String GAMES = "games";
    /** Plan 20: Hide and Seek's horn or bell ({@link HideAndSeek#callItem}). */
    static final String CALL = "hide_call";
    /** 0.68.0: "Play together" (slot 1; the action keeps 0.38.4's name, when it was "Challenge"). */
    static final String CHALLENGE = "challenge";
    static final String LEAVE = "leave";
    /**
     * A solo player's own results open once they are seen in the room: looked for this often (ticks), this many
     * times (15 s, past {@link ClubVisits#ARRIVAL_MS}: by then an arrival never seen has been sent home).
     */
    static final long RESULT_TICKS = 10;
    static final int RESULT_TRIES = 30;
    /** "Photo time!" stays up this long (ticks), and waits at most this long for the podium (ms). */
    static final int PHOTO_TICKS = 200;
    static final long PHOTO_WAIT_MS = 5_000L;

    private final GameContext ctx;
    private final ClubhouseAdmin admin;
    private ClubhouseRoom room;
    private LiveRoomHost host;
    private BoardDisplay display;
    /** The walls' boards (0.38.3): this week's best, now playing, my stats; null with no server. */
    private ClubBoards boards;
    private final ClubVisits visits = new ClubVisits();
    private final ClubBoard board = new ClubBoard();
    private final Map<UUID, Arrival> arriving = new HashMap<>();
    private final Map<UUID, String> kits = new HashMap<>();
    private final Map<UUID, Long> toldGuarded = new HashMap<>();
    private int nextSpot;
    private Results last;
    private Photo photo;
    private WatchLive watch;
    /** 0.38.4: the jukebox corner and the family week; null with no server. */
    private JukeboxCorner jukebox;
    private FamilyWeek familyWeek;
    /** 0.38.6: the Family Feast's tables; null with no server. When the room's ceremony last played, and its end. */
    private FeastTable feastTable;
    /** 0.40.0 (26.3): a cushion on every chair of the generated room. */
    private ClubCushions cushions;
    /** 0.41.0: the Arcade Room's cabinets, the Trophy Room's cups and the door signs; null with no server. */
    private SideRooms sideRooms;
    /** Plan 20: who may be in the Game Parlor, and nothing of them showing outside it. */
    private final ParlorGuard parlorGuard = ParlorGuard.live(id -> {
        NoPush np = noPush();
        return np != null && np.isOn(id);
    });
    /** 0.60.0: the sports corner's TVs and score ticker, and the owner's own score TVs. */
    private SportsBar sportsBar;
    /** Real football games on the Parlor's big screen. */
    private ParlorFootball football;
    /** 0.42.0: the decoration that isn't blocks (the Feast Pot, the bar, the jukebox's records, the green, prizes). */
    private ClubDecor decor;
    /** Plan 20: the hiding places' curtains and doors. */
    private ClubHides hides;
    /** Mob Races in the Game Parlor: the model racetrack on its table and the tiny mobs that run on it. */
    private RaceShow raceShow;
    /** Plan 11: the Arcade Room's track, for the free kid race. */
    private RaceShow kidShow;
    /** 0.50.0: the back bar's bottles, to drink. */
    private BarDrinks drinks;
    /** Plan 20: everybody's size; the small ones' ways; Mouse Town under the house, and its curtains. */
    private ClubSizes sizes;
    private MouseWays mice;
    private MouseTownRoom town;
    /** The box of the stadium one goes to from the Parlor's bar. */
    private StadiumRoom stadiumRoom;
    private ClubHides townHides;
    /** 0.59.0: the Party Room's trampoline, Mini World and maze prize, and the Arcade Room's moving balls. */
    private PartyRoom party;
    private BallPit ballPit;

    /** 0.51.1: the blocks a click is a tap on (the jukebox, the bar's bottles), so no held kit item acts on it. */
    private final java.util.function.Predicate<org.bukkit.block.Block> tapBlock = b -> {
        ClubhouseRoom r = room;
        if (r == null || r.hand() || !r.open()) {
            return false;
        }
        int[] jb = r.jukeboxBlock();
        if (jb != null && b.getX() == jb[0] && b.getY() == jb[1] && b.getZ() == jb[2]
                && b.getWorld().getName().equalsIgnoreCase(r.world())) {
            return true;
        }
        return b.getWorld().getName().equalsIgnoreCase(r.world()) && (barShelf(r, b) || standShelf(r, b));
    };
    /** The NPC regulars (NPC players as mannequins while someone is visiting). */
    private ClubRegulars regulars;
    /** 0.62.0: Christmas in the room: the snow, the sparkles, Santa and the taps (its decoration is {@link #decor}'s). */
    private ClubChristmas christmas;

    /** 0.61.0: whether {@code b} is the shrink-bottle stand's shelf by the Mini World. */
    private static boolean standShelf(ClubhouseRoom r, org.bukkit.block.Block b) {
        int[] at = r.stand();
        return at != null && at[0] == b.getX() && at[1] == b.getY() && at[2] == b.getZ();
    }

    /** Whether {@code b} is one of the back bar's shelves (the drinks), not any other shelf in the room. */
    private static boolean barShelf(ClubhouseRoom r, org.bukkit.block.Block b) {
        for (int[] at : r.barShelves()) {
            if (at[0] == b.getX() && at[1] == b.getY() && at[2] == b.getZ()) {
                return true;
            }
        }
        return false;
    }

    /** The shelf place a click aimed at, or -1. */
    private static int shelfSlot(org.bukkit.block.Block b, org.bukkit.util.Vector hit) {
        if (hit == null || !(b.getBlockData() instanceof org.bukkit.block.data.Directional d)) {
            return -1;
        }
        return BarDrinks.slotAt(d.getFacing().name().toLowerCase(java.util.Locale.ROOT), hit.getX(), hit.getZ());
    }
    /** 0.41.0: what tells the side rooms a cabinet game was won (registered with the games while running). */
    private final java.util.function.Consumer<GamesService.Cheer> cheerListener = c -> {
        SideRooms sr = sideRooms;
        if (sr != null) {
            games().guard(this, () -> sr.cheered(c, now()));
        }
    };
    private long feastCeremonyAt = Long.MIN_VALUE / 2;
    private long feastShowUntil;
    private final Cheers cheers = new Cheers();
    private final Map<UUID, Boolean> cheersOn = new HashMap<>();
    /** 0.38.3: who is on their way to a course or a round from here, and their countdowns. */
    private final ClubLobby lobby = new ClubLobby();
    /** Each solo player's own last results here (0.38.3): what their Results opens while newer than {@link #last}. */
    private final Map<UUID, Mine> mine = new HashMap<>();
    /** When {@link #last} was set (the clock's ms), so the newer of a player's own and the shared one opens. */
    private long lastAt;
    /** Whether the room was open at the last second (0.38.4: the jukebox is swept when it opens). */
    private boolean wasOpen;

    /**
     * Someone on their way into the Clubhouse's own session: why they come, whether to watch live at once,
     * (0.38.3) the course or round they go on to after the countdown, or {@code null}, and (0.68.0) the course
     * whose next race they asked to watch, or {@code null}.
     */
    private record Arrival(ClubVisits.Kind kind, boolean spectator, boolean watch, ClubNext next, String watchNext) {

        Arrival(ClubVisits.Kind kind, boolean spectator, boolean watch, ClubNext next) {
            this(kind, spectator, watch, next, null);
        }

        Arrival(ClubVisits.Kind kind, boolean spectator) {
            this(kind, spectator, false);
        }

        Arrival(ClubVisits.Kind kind, boolean spectator, boolean watch) {
            this(kind, spectator, watch, null);
        }
    }

    /** The last event's result: the board's sheet, and what "Results" opens. */
    private record Results(ClubBoard.Sheet sheet, Consumer<Player> opener) {
    }

    /**
     * A solo player's own last results (0.38.3): their results screen, and when it came; and (0.38.4) the chat line
     * for a run or round that set the course's all-time record, or {@code null} for none.
     */
    private record Mine(Consumer<Player> opener, long at, String recordLine) {
        Mine(Consumer<Player> opener, long at) {
            this(opener, at, null);
        }
    }

    /** Race Night's podium, waiting for its three to arrive. */
    private static final class Photo {
        final List<UUID> top;
        final long until;
        final Set<UUID> placed = new LinkedHashSet<>();

        Photo(List<UUID> top, long until) {
            this.top = List.copyOf(top);
            this.until = until;
        }
    }

    public Clubhouse(GameContext ctx) {
        this.ctx = ctx;
        this.admin = new ClubhouseAdmin(this);
    }

    // ---- the Game -------------------------------------------------------------------------------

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
        return ClubhouseText.NAME;
    }

    /** Never used: the Clubhouse moves no tokens. A source is only the ledger's label. */
    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_RACE_NIGHT;
    }

    @Override
    public boolean configEnabled() {
        return IMPLEMENTED && settings().enabled();
    }

    /** A place to hang out is never "today's pick". */
    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> rules() {
        return List.of("A room to hang out in before and after your games.", "Chat, cheer, see the boards"
                + " and pick a game.", "Leave game takes you home, with your things.");
    }

    @Override
    public ItemStack tile(Player viewer) {
        boolean open = room != null && room.open();
        // 0.59.0: its door, as on the Arcade hub (the cake is the Together tab's own picture)
        return Menus.icon(Material.BIRCH_DOOR, open ? "&6The Clubhouse &7- " + visits.size() + " here · visit!"
                : "&7The Clubhouse &8- closed right now", "&7Hang out with friends,", "&7before and after your games.",
                "&7/hcm play clubhouse");
    }

    /**
     * Its tile on the Games screen's Together tab while it is open (0.38.3: "The Clubhouse - 2 here · visit!");
     * a click comes in ({@link #open}). Closed, no tile at all. It is also reached from the party and Race
     * Night screens, the Arcade's door and {@code /hcm play clubhouse}.
     */
    @Override
    public List<GameTile> tiles(Player viewer) {
        ClubhouseRoom r = room;
        if (r == null || !r.open()) {
            return List.of();
        }
        List<GameTile> out = new ArrayList<>();
        out.add(new GameTile(Tab.TOGETHER, tile(viewer), id(), 0));
        if (viewer != null && visits.in(viewer.getUniqueId()) && jukebox != null && jukebox.block() != null) {
            out.add(new GameTile(Tab.TOGETHER, songsTile(), SONGS, 1)); // 0.38.4: Songs, while inside
        }
        return out;
    }

    /** 0.38.4: the Songs playable ({@code /hcm play club_songs}, the Together tab's tile while inside). */
    static final String SONGS = "club_songs";

    private static ItemStack songsTile() {
        return Menus.icon(Material.JUKEBOX, ClubBoardText.SONGS_TILE, "&7Tap a record: it plays", "&7for everyone in"
                + " the room.");
    }

    @Override
    public Collection<Playable> playables() {
        return List.of(new Playable(SONGS, "Songs", this, source(), ""));
    }

    /** Songs: the jukebox corner's screen, for a visitor; anyone else is told to come in first. */
    @Override
    public boolean play(Player player, String playableId, Runnable back) {
        if (!SONGS.equals(playableId)) {
            return false;
        }
        if (jukebox == null || !visits.in(player.getUniqueId())) {
            refuse(player, ClubBoardText.SONGS_ELSEWHERE);
        } else {
            jukebox.openSongs(player);
        }
        return true;
    }

    /** {@code /hcm play clubhouse}: come in (or, from Watch live, come back). */
    @Override
    public void open(Player player, Runnable back) {
        if (watch != null && watch.watching(player.getUniqueId())) {
            watch.stop(player, WatchLive.BACK);
            return;
        }
        visit(player);
    }

    @Override
    public GameAdmin admin() {
        return admin;
    }

    /** {@code "clubhouse":{"open":true}} on the website's feed, only while visitors may come in. */
    @Override
    public void feed(com.dierks.homecraft.games.FeedWriter out) {
        if (ready()) {
            out.clubhouse(true);
        }
    }

    @Override
    public List<String> statusLines() {
        ClubhouseRoom r = room;
        if (r == null) {
            return List.of("not running");
        }
        List<String> out = new ArrayList<>(r.statusLines());
        out.add(visits.size() + " in the Clubhouse (" + (watch == null ? 0 : watch.count()) + " watching live), "
                + arriving.size() + " on the way");
        if (!r.seats().isEmpty()) {
            out.add(ClubCushions.type() == null ? "cushions: none on this server (26.3 adds them)"
                    : "cushions: " + (cushions == null ? 0 : cushions.count()) + " of " + r.seats().size());
        }
        if (sideRooms != null) {
            out.add("side rooms up: " + sideRooms.statusLine()); // 0.41.0
        }
        if (sportsBar != null) {
            out.add("score TVs and ticker up: " + sportsBar.count()); // 0.60.0
        }
        if (raceShow != null) {
            out.add(raceShow.statusLine());
        }
        if (kidShow != null) {
            out.add(kidShow.statusLine());
        }
        if (regulars != null) {
            out.add(regulars.statusLine());
        }
        if (christmas != null) {
            out.add(christmas.statusLine()); // 0.62.0
        }
        if (town != null) {
            out.add(town.statusLine()); // plan 20
        }
        if (stadiumRoom != null && settings().stadium()) {
            out.add(stadiumRoom.statusLine());
        }
        return out;
    }

    /**
     * Start: the room (its boot build), the box guard, and the tick and once-a-second tasks. Every
     * board and firework a crash or a reload left is swept first.
     */
    @Override
    public void start() {
        stopRoom();
        if (ctx.plugin() == null) {
            return; // the framework's own tests: no server
        }
        GamesService g = games();
        WorldEntities.sweep(this);
        ClubCushions.sweep(); // 0.40.0: cushions a crash or a reload left
        host = new LiveRoomHost(this);
        display = new BoardDisplay(this);
        boards = new ClubBoards(this);
        jukebox = new JukeboxCorner(this);
        familyWeek = new FamilyWeek(this);
        feastTable = new FeastTable(this);
        cushions = new ClubCushions(log());
        sideRooms = new SideRooms(this);
        int stillHidden = parlorGuard.start();
        if (stillHidden > 0) {
            log().warning("Clubhouse: " + stillHidden + " name(s) were still on the " + ParlorGuard.TEAM
                    + " team (a crash) - taken off it");
        }
        sportsBar = new SportsBar(this);
        football = new ParlorFootball(this);
        decor = new ClubDecor(this);
        hides = new ClubHides(this, decor);
        christmas = new ClubChristmas(this, decor); // 0.62.0
        mice = new MouseWays(this);
        townHides = new ClubHides(this, decor);
        decor.extra(r -> {
            List<ClubhousePlanner.Prop> more = new ArrayList<>(christmas.props(r));
            more.addAll(mice.props(r));
            return more;
        });
        sizes = new ClubSizes(new org.bukkit.NamespacedKey(plugin(), "clubhouse_mini"), (p, to) -> {
            boolean there = inOurSession(p) ? games().sessions().teleport(p, to) : p.teleport(to);
            if (there) {
                p.setFallDistance(0f);
            }
            return there;
        });
        drinks = new BarDrinks(this);
        party = new PartyRoom();
        ballPit = new BallPit(decor);
        com.dierks.homecraft.games.world.KitGuardListener.tapBlocks(tapBlock); // 0.51.1
        raceShow = new RaceShow(this);
        kidShow = new RaceShow(this, RaceShow.ARCADE);
        regulars = new ClubRegulars(this);
        g.onCheer(cheerListener); // 0.41.0
        watch = new WatchLive(this, new WatchVisibility(WatchLive.viewers(plugin())));
        room = newRoom();
        town = newTown();
        stadiumRoom = newStadium();
        GenRegionGuard.register(g, this, () -> (world, x, y, z) -> guardedAt(world, x, y, z), log());
        guardEdits(g);
        g.on(this, EntityDamageByEntityEvent.class, EventPriority.LOWEST, false, e -> {
            if (BoardDisplay.ours(e.getDamager(), this)) {
                e.setCancelled(true); // the podium's firework never hurts anyone
            }
        });
        // 0.40.0: a cushion is furniture: nobody breaks it, and it never becomes an item
        g.on(this, org.bukkit.event.entity.EntityDamageEvent.class, EventPriority.LOWEST, false, e -> {
            if (ClubCushions.ours(e.getEntity())) {
                e.setCancelled(true);
            }
        });
        g.on(this, org.bukkit.event.entity.EntityDropItemEvent.class, EventPriority.LOWEST, false, e -> {
            if (ClubCushions.ours(e.getEntity())) {
                e.setCancelled(true);
            }
        });
        g.on(this, org.bukkit.event.player.PlayerMoveEvent.class, EventPriority.HIGH, true, e -> watch.moved(e));
        g.on(this, org.bukkit.event.player.PlayerTeleportEvent.class, EventPriority.LOW, true,
                e -> watch.teleported(e));
        // plan 20: no teleport leads into the Game Parlor but for a player with both its permissions
        g.on(this, org.bukkit.event.player.PlayerTeleportEvent.class, EventPriority.HIGH, true, e -> {
            org.bukkit.Location to = e.getTo();
            if (to.getWorld() != null && (ParlorGuard.keptOut(room, e.getPlayer(), to.getWorld().getName(), to.getX(),
                    to.getY(), to.getZ()) || inStadium(to.getWorld().getName(), to.getX(), to.getY(), to.getZ()) && !ParlorGuard.may(e.getPlayer()))) {
                e.setCancelled(true);
            }
        });
        g.on(this, com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent.class, EventPriority.NORMAL,
                true, e -> watch.spectating(e));
        g.on(this, org.bukkit.event.player.PlayerChangedWorldEvent.class, EventPriority.MONITOR, false,
                e -> watch.arrived(e.getPlayer()));
        g.on(this, org.bukkit.event.player.PlayerInteractEvent.class, EventPriority.LOWEST, false,
                e -> jukebox.tapped(e)); // 0.38.4: a tap on the jukebox opens Songs, and never pops the disc
        // a tap on the wall with the football is the remote, whatever is in the hand
        g.on(this, org.bukkit.event.player.PlayerInteractEvent.class, EventPriority.LOWEST, false, e -> {
            ClubhouseRoom r = room;
            if (football == null || r == null || e.getClickedBlock() == null || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND
                    || !ParlorRemote.onWall(r.videoWall(), r.world(), e.getClickedBlock()) || !football.remote().has(e.getPlayer())
                    || !visits.in(e.getPlayer().getUniqueId())) {
                return;
            }
            com.dierks.homecraft.games.world.KitGuardListener.tapOnly(e);
            football.remote().open(e.getPlayer());
        });
        // 0.44.2: the room's shelves (the bar's bottles) are decoration: nobody takes from or puts on them, but an admin
        // in edit mode
        g.on(this, org.bukkit.event.player.PlayerInteractEvent.class, EventPriority.LOWEST, false, e -> {
            org.bukkit.block.Block b = e.getClickedBlock();
            ClubhouseRoom r = room;
            boolean right = e.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK;
            boolean left = e.getAction() == org.bukkit.event.block.Action.LEFT_CLICK_BLOCK;
            if (b == null || r == null || !(right || left) || !b.getType().name().endsWith("_SHELF")) {
                return;
            }
            if (r.hand() || !r.open()
                    || !r.contains(b.getWorld().getName(), b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5)) {
                return; // 0.45.0: HCM's own room only (an owner-built room's shelves are the owner's)
            }
            if (r.editing() && e.getPlayer().hasPermission("hcm.games.admin")) {
                return;
            }
            if (right) {
                e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
            }
            boolean stand = standShelf(r, b); // 0.61.0: the shrink-bottle stand by the Mini World
            if (barShelf(r, b) || stand) { // 0.51.1: a tap on a bottle is only that (the kit item in hand does nothing)
                e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
                com.dierks.homecraft.games.world.KitGuardListener.tapOnly(e);
            }
            if (drinks != null && stand && (left || e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND)) {
                drinks.drinkTiny(e.getPlayer(), b, shelfSlot(b, e.getClickedPosition()), now());
                return;
            }
            // 0.50.0: a bottle on the back bar is a drink (either click: a controller's tap too), once per tap
            if (drinks != null && (left || e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND)
                    && barShelf(r, b)) {
                drinks.drink(e.getPlayer(), b, shelfSlot(b, e.getClickedPosition()), now());
            }
        });
        // 0.41.0: a cabinet in the Arcade Room answers either click (a controller's too). The games' guard cancels
        // any touch of a game entity first, so these read cancelled events as well, and cancel them themselves.
        g.on(this, org.bukkit.event.player.PlayerInteractEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (christmas != null && christmas.tapped(e.getPlayer(), e.getRightClicked(),
                    e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND, now())) { // 0.62.0: Santa, a present
                e.setCancelled(true);
                return;
            }
            if (tappedHere(e.getPlayer(), e.getRightClicked(),
                    e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND)) { // plan 20: a curtain, a door, a bottle
                e.setCancelled(true);
                return;
            }
            if (decor != null && decor.isPot(e.getRightClicked())) { // 0.42.0: the real Feast Pot
                e.setCancelled(true);
                if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
                    feastPot(e.getPlayer());
                }
                return;
            }
            if (SideRooms.cabinetGame(e.getRightClicked()) != null) {
                e.setCancelled(true);
                if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
                    sideRooms.tapped(e.getPlayer(), e.getRightClicked(), now());
                }
            } else if (SideRooms.tapOf(e.getRightClicked()) != null) {
                e.setCancelled(true);
                if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
                    sideRooms.tappedUp(e.getPlayer(), e.getRightClicked(), now());
                }
            }
        });
        g.on(this, io.papermc.paper.event.player.PrePlayerAttackEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (christmas != null && christmas.tapped(e.getPlayer(), e.getAttacked(), true, now())) {
                e.setCancelled(true);
                return;
            }
            if (tappedHere(e.getPlayer(), e.getAttacked(), true)) {
                e.setCancelled(true);
                return;
            }
            if (decor != null && decor.isPot(e.getAttacked())) {
                e.setCancelled(true);
                feastPot(e.getPlayer());
                return;
            }
            if (SideRooms.cabinetGame(e.getAttacked()) != null) {
                e.setCancelled(true);
                sideRooms.tapped(e.getPlayer(), e.getAttacked(), now());
            } else if (SideRooms.tapOf(e.getAttacked()) != null) {
                e.setCancelled(true);
                sideRooms.tappedUp(e.getPlayer(), e.getAttacked(), now()); // 0.43.0: the star, the doors, machines
            }
        });
        g.on(this, EntityDamageByEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (christmas != null && e.getDamager() instanceof Player tapper
                    && christmas.tapped(tapper, e.getEntity(), true, now())) {
                e.setCancelled(true);
                return;
            }
            if (e.getDamager() instanceof Player tapper && tappedHere(tapper, e.getEntity(), true)) {
                e.setCancelled(true);
                return;
            }
            if (decor != null && decor.isPot(e.getEntity())) {
                e.setCancelled(true);
                if (e.getDamager() instanceof Player p) {
                    feastPot(p);
                }
                return;
            }
            if (SideRooms.cabinetGame(e.getEntity()) != null && e.getDamager() instanceof Player p) {
                e.setCancelled(true);
                sideRooms.tapped(p, e.getEntity(), now()); // the same tap as the attack event's: once
            } else if (SideRooms.tapOf(e.getEntity()) != null && e.getDamager() instanceof Player p) {
                e.setCancelled(true);
                sideRooms.tappedUp(p, e.getEntity(), now());
            }
        });
        g.every(this, 1, 1, this::tick);
        g.every(this, 20, 20, this::second);
        room.start();
    }

    /** 0.46.1: whether there is a Scratch Ticket to sell (the Arcade is there and the ticket is set up and open). */
    boolean ticketOpen() {
        if (plugin() == null || plugin().arcade() == null) {
            return false;
        }
        var lotto = plugin().config().arcade().lotto();
        return !lotto.payouts().isEmpty() && !com.dierks.homecraft.arcade.ArcadeService.ticketClosed(lotto);
    }

    /** 0.46.1: a tap on the Parlor's ticket booth: its screen (what a ticket costs, the top prize, Buy one). */
    void ticketBooth(Player p) {
        if (!ticketOpen()) {
            return;
        }
        new com.dierks.homecraft.gui.games.clubhouse.TicketBoothMenu(plugin(), this, p).open(p);
    }

    /** When each player last opened the Feast Pot (an attack and its damage event are one tap). */
    private final java.util.Map<UUID, Long> potTaps = new java.util.HashMap<>();

    /**
     * A tap on the Clubhouse's Feast Pot (0.42.0; 0.44.0: the way to the real one): while the Feast is open, its
     * screen ({@link com.dierks.homecraft.gui.games.clubhouse.FeastPotMenu}: the family's total and "Take me to the
     * Feast Pot"); otherwise a bubble and nothing.
     */
    private void feastPot(Player p) {
        long now = now();
        Long last = potTaps.get(p.getUniqueId());
        if (last != null && now - last < 400) {
            return;
        }
        potTaps.put(p.getUniqueId(), now);
        com.dierks.homecraft.arcade.feast.FeastService f = plugin() == null ? null : plugin().feast();
        if (f == null || !f.open()) {
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, 0.8f, 1.0f);
            return;
        }
        new com.dierks.homecraft.gui.games.clubhouse.FeastPotMenu(plugin(), this, p, f).open(p);
    }

    /** A tap on the little football field: the remote for whoever has it, and nothing for anybody else. */
    void fieldTapped(Player p) {
        if (football != null && football.remote().has(p)) {
            football.remote().open(p);
        }
    }

    /**
     * With the remote in the hand a click over the race table means the remote: the table's tap targets are high, and he stands
     * right in front of them when he walks in. A click on the table itself is the race's.
     *
     * @return whether it was the remote's
     */
    boolean remoteOverTable(Player p) {
        if (football == null || raceShow == null || !football.remote().has(p) || raceShow.looksAt(p) || !ParlorRemote.ACTION.equals(
                com.dierks.homecraft.games.world.KitItems.action(p.getInventory().getItemInMainHand()))) {
            return false;
        }
        football.remote().open(p);
        return true;
    }

    /** Plan 20: a tap on a hiding place's curtain (the house's or Mouse Town's), or on a toadstool table's bottle or cake. */
    private boolean tappedHere(Player p, org.bukkit.entity.Entity e, boolean hand) {
        return mice != null && mice.tapped(p, e, hand, now()) || hides != null && hides.tapped(p, e, hand, now())
                || townHides != null && townHides.tapped(p, e, hand, now());
    }

    private MouseTownRoom newTown() {
        MouseTownRoom t = new MouseTownRoom(host, settings());
        t.visitors(visits::in);
        return t;
    }

    private StadiumRoom newStadium() {
        StadiumRoom r = new StadiumRoom(host, settings(), () -> town == null || town.settled() || !MouseTownRoom.wanted(room));
        r.visitors(visits::in);
        return r;
    }

    StadiumRoom stadiumRoom() {
        return stadiumRoom;
    }

    /** Is that spot in the stadium? */
    boolean inStadium(String world, double x, double y, double z) {
        return football != null && football.stadium().in(world, x, y, z);
    }

    /** {@code rebuild confirm} said so: Mouse Town and the stadium are claimed, built and checked again too. */
    void townAgain() {
        if (town != null) {
            town.again();
        }
        if (stadiumRoom != null) {
            stadiumRoom.again();
        }
    }

    /** What {@code rebuild} does to the box under the house, for whoever is about to say {@code confirm}. */
    List<String> townWarning() {
        List<String> out = new ArrayList<>();
        if (town != null) {
            out.add(town.rebuildLine());
        }
        if (stadiumRoom != null && settings().stadium()) {
            out.add(stadiumRoom.rebuildLine());
        }
        return out;
    }

    /**
     * Mouse Town's box and the stadium's while their blocks are HCM's, for the other games' areas to keep clear of (none before it was ever
     * built: an area that is there first is never closed by it).
     */
    public static List<com.dierks.homecraft.games.gen.engine.Regions.Extra> townExtra(GamesService games) {
        try {
            List<com.dierks.homecraft.games.gen.engine.Regions.Extra> out = new ArrayList<>();
            if (games != null && games.game(SPEC.id()) instanceof Clubhouse c) {
                if (c.town != null && c.town.held() != null) {
                    out.add(new com.dierks.homecraft.games.gen.engine.Regions.Extra(ClubhouseRegions.TOWN, c.town.held()));
                }
                if (c.stadiumRoom != null && c.stadiumRoom.held() != null) {
                    out.add(new com.dierks.homecraft.games.gen.engine.Regions.Extra(ClubhouseRegions.STADIUM, c.stadiumRoom.held()));
                }
            }
            return out;
        } catch (RuntimeException | LinkageError e) {
            // nothing to keep apart from
        }
        return List.of();
    }

    /** Mouse Town while it is open, or {@code null}. */
    ClubhouseSite town() {
        return town == null ? null : town.site();
    }

    /** How big everybody is. */
    ClubSizes sizes() {
        return sizes;
    }

    /** The key of the decoration {@code e} is, or {@code null}. */
    String decorKey(org.bukkit.entity.Entity e) {
        return decor == null ? null : decor.keyOf(e);
    }

    /** What stands about is drawn now, not at the next second (somebody is on the way down to Mouse Town). */
    void drawNow() {
        if (decor != null && room != null && room.open()) {
            decor.second(room, true);
        }
    }

    void sip(Player p, long now) {
        if (drinks != null) {
            drinks.sip(p, now);
        }
    }

    void cake(Player p) {
        if (drinks != null) {
            drinks.cake(p);
        }
    }

    /** {@code p} is where everything is made for people (the trophy hall, or out of a small place): the tiny potion is over. */
    void ownSize(Player p) {
        if (drinks != null) {
            drinks.notTiny(p);
        }
    }

    /** Mouse Town's hiding places' curtains and doors. */
    ClubHides townHides() {
        return townHides;
    }

    /** Mouse Town's things are to stand: somebody goes there. */
    void wakeTown() {
        if (mice != null) {
            mice.awake();
            drawNow();
            townHides.second(town());
        }
    }

    /** Whether Mouse Town's things stand now: somebody is there, or was a moment ago. */
    boolean townAwake() {
        return mice != null && mice.isAwake();
    }

    /** Plan 20: the hiding places' curtains and doors, or {@code null} before the start. */
    ClubHides hides() {
        return hides;
    }

    private ClubhouseRoom newRoom() {
        ClubhouseRoom r = new ClubhouseRoom(host, settings());
        r.visitors(visits::in);
        return r;
    }

    /** Stop: no build left running, the board gone, everyone off the no-push team. Sessions are the framework's. */
    @Override
    public void stop() {
        stopRoom();
    }

    private void stopRoom() {
        if (ctx.plugin() != null) {
            HideAndSeek.clubhouseStops(games()); // 0.61.0: a round going ends, everything put back, before we let go
            for (ClubVisits.Visit v : visits.all()) {
                outOfMouseHouse(online(v.id())); // 0.61.0: nobody grows back in the mouse hole
            }
        }
        com.dierks.homecraft.games.world.KitGuardListener.noTapBlocks(tapBlock);
        if (drinks != null) {
            drinks.stop();
        }
        if (party != null) {
            party.stop();
        }
        if (sizes != null) {
            sizes.stop(); // 0.59.0: nobody stays small
        }
        if (mice != null) {
            mice.stop();
        }
        if (town != null) {
            town.stop();
            town = null;
        }
        if (stadiumRoom != null) {
            stadiumRoom.stop();
        }
        if (ballPit != null) {
            ballPit.clear();
        }
        if (sideRooms != null) {
            sideRooms.remove();
        }
        if (sportsBar != null) {
            sportsBar.remove(); // 0.60.0
        }
        if (football != null) {
            football.close();
        }
        if (decor != null) {
            hides.remove();
            townHides.remove();
            decor.remove();
        }
        if (raceShow != null) {
            raceShow.remove();
        }
        if (kidShow != null) {
            kidShow.remove();
        }
        if (regulars != null) {
            regulars.remove();
        }
        if (christmas != null) {
            christmas.remove(); // 0.62.0: Santa goes
        }
        if (ctx.plugin() != null) {
            games().noCheers(cheerListener);
        }
        if (jukebox != null) {
            jukebox.stop(); // the music off and our disc cleared while the world is up, before the room goes
        }
        if (feastTable != null) {
            feastTable.remove();
        }
        if (cushions != null) {
            cushions.remove();
        }
        if (room != null) {
            room.stop();
            room = null;
        }
        if (display != null) {
            display.remove();
        }
        if (boards != null) {
            boards.stop();
        }
        if (watch != null) {
            watch.clear(); // every watcher seen again
        }
        for (ClubVisits.Visit v : visits.all()) {
            noPushOff(v.id(), online(v.id()));
        }
        visits.clear();
        arriving.clear();
        kits.clear();
        lobby.clear();
        mine.clear();
        photo = null;
        board.forget();
    }

    @Override
    public void onQuit(Player player) {
        gone(player.getUniqueId(), player);
        if (sideRooms != null) {
            sideRooms.forget(player.getUniqueId());
        }
        if (regulars != null) {
            regulars.forget(player.getUniqueId());
        }
        cheers.forget(player.getUniqueId());
        cheersOn.remove(player.getUniqueId());
    }

    /** Someone joined: everyone sees them again (a crash boot, a quit while watching), and they don't see watchers. */
    @Override
    public void onJoin(Player player) {
        if (watch != null) {
            watch.joined(player);
        }
        if (party != null) {
            sizes.gone(player.getUniqueId(), player); // 0.59.0: never small after a crash (the size is never saved anyway)
        }
        ClubhouseRoom r = room;
        if (r != null && r.planChanged() && player.hasPermission("hcm.games.admin")
                && toldPlanChanged.add(player.getUniqueId())) {
            player.sendMessage(Text.of(PLAN_CHANGED)); // 0.42.0: once a run, to each admin
        }
    }

    /** 0.42.0: what an admin reads when HCM's room changed in an update and their saved room is kept. */
    static final String PLAN_CHANGED = "&6The Clubhouse plan changed in this update - your saved room is kept."
            + " &e/hcm games clubhouse generated &7to see the new one.";
    private final Set<UUID> toldPlanChanged = new java.util.HashSet<>();

    /** Their Clubhouse session ended (any way at all): out of the Clubhouse, off the no-push team. */
    @Override
    public void onSessionEnd(Player player, EndReason reason) {
        gone(player.getUniqueId(), player);
    }

    /**
     * Fell out of the world (or was nudged): back to an arrival spot. A watcher is never sent to the
     * Clubhouse from here (they are still watching, in spectator mode): they are put back inside the
     * area they watch, by the session's own teleport (review #1).
     *
     * <p>0.57.1 (the owner: "when you stand up, it auto warps you to the location you come into the clubhouse. Even if
     * you are in the parlor"): standing up from a chair's cushion (26.3) is a small DISMOUNT teleport, which the
     * session hands here the next tick as a "nudge". A visitor still in the room stays exactly where they stood up;
     * only one who is out of it (fallen through, or moved out) goes back to an arrival spot.
     */
    @Override
    public void onVoid(Player player) {
        if (watch != null && watch.watching(player.getUniqueId())) {
            watch.putBack(player);
            return;
        }
        if (visits.in(player.getUniqueId()) && sendBackAfterNudge(room, player.getWorld().getName(), player.getX(),
                player.getY(), player.getZ())) {
            toSpawn(player);
        }
    }

    /** Whether a visitor nudged (or fallen) to feet at (x, y, z) goes back to an arrival spot: only out of the room. */
    static boolean sendBackAfterNudge(ClubhouseRoom room, String world, double x, double y, double z) {
        return room == null || !room.contains(world, x, y, z);
    }

    @Override
    public void onKitUse(Player player, String action, boolean leftClick) {
        if (action == null || !visits.in(player.getUniqueId())) {
            return;
        }
        switch (action) {
            case ClubBoards.STATS -> {
                if (boards != null) {
                    boards.openStats(player);
                }
            }
            case PARTY -> openParty(player);
            case RESULTS -> openResults(player);
            case WATCH -> watchNow(player, null);
            case GO_NOW -> goNext(player);
            case STAY -> stay(player);
            case GAMES -> games().openGamesScreen(player, null);
            case CALL -> games().open(player, HideSeekSettings.ID, null); // the screen with the one big button
            case CHALLENGE -> openTogether(player); // 0.68.0: Play together (it was "Challenge")
            case ParlorRemote.ACTION -> {
                if (football != null) {
                    football.remote().open(player);
                }
            }
            case Stadium.ACTION -> {
                if (football != null) {
                    football.stadium().back(player);
                }
            }
            case Stadium.ANOTHER -> {
                if (football != null) {
                    football.stadium().another(player);
                }
            }
            default -> {
                // "leave" is the kit guard's
            }
        }
    }

    // ---- coming in ------------------------------------------------------------------------------

    /**
     * {@code /hcm play clubhouse}, "Go to the Clubhouse" and "Wait in the Clubhouse": into the
     * Clubhouse as a party racer (in a party race's lobby), a Race Night racer (on tonight's list) or
     * a visitor. Refused, with a plain reason, while it is closed or not built, during the restart
     * hold, or while they are in another game.
     */
    public void visit(Player p) {
        UUID id = p.getUniqueId();
        if (visits.in(id)) {
            ClubVisits.Visit v = visits.get(id);
            if (v.spectator() && kindFor(id) != ClubVisits.Kind.VISIT) {
                visits.spectator(id, false);
                p.sendMessage(Text.of(ClubhouseText.NOT_SPECTATOR));
            } else {
                p.sendMessage(Text.of(ClubhouseText.ALREADY));
            }
            return;
        }
        enter(p, kindFor(id), false);
    }

    /** A Watch button: into the Clubhouse as a spectator (never seated), or one already here stops racing. */
    public void spectate(Player p) {
        spectate(p, null, null);
    }

    /**
     * {@link #spectate(Player)}; 0.68.0: with a {@code course}, for the next race (or drop) on it, which hasn't
     * started: they watch that one, and are in the game after it.
     */
    private void spectate(Player p, String course, String courseName) {
        UUID id = p.getUniqueId();
        if (visits.in(id)) {
            if (course == null) {
                visits.spectator(id, true);
            } else {
                visits.watchNext(id, course);
            }
            p.sendMessage(Text.of(course == null ? ClubhouseText.SPECTATING : ClubhouseText.watchingNext(courseName)));
            if (raceFor(id) != null) {
                watchNow(p, null); // a race is going: Watch live starts at once
            }
            return;
        }
        if (enter(p, kindFor(id), true, raceFor(id) != null) && course != null) {
            arriving.computeIfPresent(id, (k, a) -> new Arrival(a.kind(), true, a.watch(), a.next(), course));
            p.sendMessage(Text.of(ClubhouseText.watchingNext(courseName)));
        }
    }

    /**
     * 0.68.0, a group's Go on {@code course} ({@code null}: a game that isn't a race or a drop): {@code p} plays it,
     * unless they tapped Watch for this very one before it started. A Watch for an earlier race is over (they were
     * left out of every later race and drop until they went home). Watching live is over either way: it was some
     * other race. Nothing for anyone who isn't in the Clubhouse or on their way in.
     */
    public static void joinIn(GamesService games, Player p, String course) {
        Clubhouse c = running(games);
        if (c == null || p == null) {
            return;
        }
        games.guard(c, () -> c.goingTo(p, course));
    }

    private void goingTo(Player p, String course) {
        UUID id = p.getUniqueId();
        arriving.computeIfPresent(id, (k, a) -> !a.spectator() || ClubVisits.watchesIt(a.watchNext(), course) ? a
                : new Arrival(a.kind(), false, false, a.next()));
        if (!visits.in(id)) {
            return;
        }
        visits.go(id, course);
        if (watch != null && watch.watching(id)) {
            watch.stop(p, null);
        }
    }

    /** 0.68.0: the race {@code player} asked to watch has started: the next Go takes them along again. */
    public static void watchUsed(GamesService games, UUID player) {
        Clubhouse c = running(games);
        if (c != null && player != null) {
            c.visits.watchUsed(player);
            c.arriving.computeIfPresent(player, (k, a) -> new Arrival(a.kind(), a.spectator(), a.watch(), a.next()));
        }
    }

    /** 0.68.0: whether {@code player} tapped Watch for the next race (or drop) on {@code course}. */
    public static boolean watchesNext(GamesService games, UUID player, String course) {
        Clubhouse c = running(games);
        if (c == null || player == null) {
            return false;
        }
        Arrival a = c.arriving.get(player);
        return ClubVisits.watchesIt(a != null ? a.watchNext() : c.visits.watchNext(player), course);
    }

    private boolean enter(Player p, ClubVisits.Kind kind, boolean spectator) {
        return enter(p, kind, spectator, false);
    }

    private boolean enter(Player p, ClubVisits.Kind kind, boolean spectator, boolean watchLive) {
        return enter(p, kind, spectator, watchLive, null);
    }

    /**
     * Into the Clubhouse's own session. {@code next} (0.38.3): the course or round they go on to after the
     * countdown, or {@code null} for a stay.
     *
     * @return whether the entry started (false: refused, and they were told why; nothing taken or moved)
     */
    private boolean enter(Player p, ClubVisits.Kind kind, boolean spectator, boolean watchLive, ClubNext next) {
        ClubhouseRoom r = room;
        if (r == null || !r.open()) {
            refuse(p, ClubhouseText.CLOSED);
            return false;
        }
        // Final gate, group B (#2): every way in from outside (/hcm play watch, Watch, Go to / Wait in the
        // Clubhouse) runs the play gate, as /hcm play clubhouse does: hcm.games.play, a world games are
        // played in. Before anything is taken or moved.
        com.dierks.homecraft.games.Refusal gate = games().canOpen(p, this);
        if (gate != null) {
            games().tell(p, gate);
            return false;
        }
        World w = Bukkit.getWorld(r.world());
        ClubhouseSite.Spot s = r.spawn(nextSpot++);
        if (w == null || s == null) {
            refuse(p, ClubhouseText.CLOSED);
            return false;
        }
        UUID id = p.getUniqueId();
        arriving.put(id, new Arrival(kind, spectator, watchLive, next));
        Location at = new Location(w, s.x(), s.y(), s.z(), s.yaw(), 0f);
        if (!games().sessions().enter(p, this, REF, at, this::arrived)) {
            arriving.remove(id); // refused (they were told why): nothing was taken or moved
            return false;
        }
        return true;
    }

    /** In, saved and cleared: into the Clubhouse, or home again if it closed meanwhile. */
    private void arrived(Player p) {
        Arrival a = arriving.remove(p.getUniqueId());
        ClubhouseRoom r = room;
        if (a == null || r == null || !r.open()) {
            p.sendMessage(Text.of(ClubhouseText.CLOSED_NOW));
            games().sessions().leave(p, EndReason.FINISH);
            return;
        }
        String line = a.watchNext() != null ? null : a.spectator() ? ClubhouseText.SPECTATING : switch (a.kind()) {
            case PARTY -> ClubhouseText.WAIT_PARTY;
            case NIGHT -> ClubhouseText.WAIT_NIGHT;
            default -> ClubhouseText.WELCOME;
        };
        if (a.next() != null) {
            // 0.38.3: on their way to a course or a round: the countdown, Go now and Stay here in the kit
            lobby.start(p.getUniqueId(), a.next(), now(), settings().firstSeconds());
            line = ClubhouseText.offToLine(a.next().name());
        }
        welcome(p, a.kind(), a.spectator(), line);
        if (a.watchNext() != null) {
            visits.watchNext(p.getUniqueId(), a.watchNext()); // they were told what they'll watch when they tapped it
        }
        if (a.next() != null) {
            title(p, ClubhouseText.offTo(a.next().name()), ClubhouseText.OFF_TO_SMALL);
        }
        if (a.watch()) {
            watchNow(p, null); // a Watch button while the race is going: straight on to Watch live
        }
    }

    /** They are in the Clubhouse now: a visitor, on the no-push team, with the kit and a line. */
    private void welcome(Player p, ClubVisits.Kind kind, boolean spectator, String line) {
        UUID id = p.getUniqueId();
        admit(id, p.getName(), kind, spectator);
        if (room != null && room.contains(p.getWorld().getName(), p.getX(), p.getY(), p.getZ())) {
            visits.seen(id);
        }
        kits.remove(id);
        giveKit(p);
        if (boards != null) {
            boards.arrived(p);
        }
        if (line != null && !line.isBlank()) {
            p.sendMessage(Text.of(line));
        }
        Photo ph = photo;
        if (ph != null && ph.top.contains(id)) {
            placeOnPodium(p, ph);
        }
    }

    /** In the Clubhouse: a visitor, and on the no-push team (nobody pushes anybody in here). */
    void admit(UUID id, String name, ClubVisits.Kind kind, boolean spectator) {
        visits.enter(id, name, kind, now());
        visits.spectator(id, spectator);
        NoPush np = noPush();
        if (np != null) {
            np.on(id, name);
        }
    }

    /**
     * Anyone on the way into a Clubhouse session who is offline or no longer entering one is
     * forgotten, so nothing ever waits on a ghost (race mode's arriving sweep): an entry dropped on
     * the way (hands not free, hurt, the start couldn't be reached) never arrives, and nothing else
     * tells the Clubhouse.
     */
    private void sweepArrivals() {
        if (!arriving.isEmpty()) {
            sweepArrivals(this::stillComing);
        }
    }

    /** {@link #sweepArrivals()} with who is still on the way decided by {@code stillComing}. */
    void sweepArrivals(java.util.function.Predicate<UUID> stillComing) {
        arriving.keySet().removeIf(id -> !stillComing.test(id));
    }

    private boolean stillComing(UUID id) {
        Player p = online(id);
        Session s = p == null ? null : games().sessions().session(p);
        return p != null && s != null && id().equals(s.gameId()) && s.phase() == Session.Phase.ENTERING;
    }

    /** Someone on the way in (a test's own, as {@link #enter} records one). */
    void expect(UUID id, ClubVisits.Kind kind) {
        arriving.put(id, new Arrival(kind, false));
    }

    /** Whether someone is on the way in. */
    boolean arriving(UUID id) {
        return arriving.containsKey(id);
    }

    /** Why someone coming in comes: a party racer, a Race Night racer, or a visitor. */
    ClubVisits.Kind kindFor(UUID id) {
        PartyLobby l = games().parties().of(id);
        if (l != null && l.kind() == PartyLobby.Kind.RACE) {
            return ClubVisits.Kind.PARTY;
        }
        NightRunner n = night();
        return n != null && !n.phase().over() && n.in(id) ? ClubVisits.Kind.NIGHT : ClubVisits.Kind.VISIT;
    }

    // ---- going out ------------------------------------------------------------------------------

    /** Out of the Clubhouse, however it happened: forgotten, off the no-push team. Never throws. */
    private void gone(UUID id, Player p) {
        if (ctx.plugin() != null) {
            HideAndSeek.left(games(), id, p); // 0.61.0: out of Hide and Seek first, its name-tag team before ours
            outOfMouseHouse(p); // 0.61.0: out of the Mouse House before growing back
        }
        if (drinks != null) {
            drinks.gone(id, p); // nobody leaves tiny
        }
        if (party != null) {
            party.gone(id);
        }
        if (sizes != null) {
            sizes.gone(id, p); // nor small from anywhere
        }
        if (mice != null) {
            mice.gone(id);
        }
        if (christmas != null) {
            christmas.gone(id); // 0.62.0
        }
        arriving.remove(id);
        kits.remove(id);
        toldGuarded.remove(id);
        lobby.forget(id); // a trip waiting: no more
        mine.remove(id);
        if (watch != null) {
            watch.gone(id); // seen by everyone again; the session's end puts their game mode back
        }
        if (boards != null) {
            boards.gone(id);
        }
        if (football != null) {
            football.stadium().gone(id, p); // his own light and weather again
        }
        parlorGuard.left(id); // its name-tag team before the no-push team, as Hide and Seek's
        if (visits.leave(id) != null) {
            noPushOff(id, p);
        }
    }

    /** Home with their things, reading {@code line}. */
    private void sendHome(Player p, String line) {
        if (line != null) {
            p.sendMessage(Text.of(line));
        }
        games().sessions().leave(p, EndReason.FINISH);
    }

    // ---- the tick and the second ----------------------------------------------------------------

    private void tick() {
        if (hides != null) {
            hides.tick();
            townHides.tick();
        }
        ClubhouseRoom r = room;
        if (r != null) {
            r.tick();
        }
        if (drinks != null) {
            drinks.tick(); // 0.50.0: the bar's drinks: the gulps, then something silly for a while
        }
        if (party != null) {
            party.tick(r, visits::in, now()); // 0.59.0: the trampoline's bounce, the maze's prize
        }
        if (town != null) {
            town.tick();
        }
        if (stadiumRoom != null) {
            stadiumRoom.tick();
        }
        if (sizes != null && r != null) { // plan 20: everybody's size, then the small ones' ways
            List<com.dierks.homecraft.games.gen.api.Box> small = new ArrayList<>(2);
            if (party != null && party.smallHere() != null) {
                small.add(party.smallHere());
            }
            if (town() != null) {
                small.add(MouseTown.inside(town().box()));
            }
            sizes.tick(Bukkit.getWorld(r.world()), small, visits::in, id -> HideAndSeek.plays(games(), id), this::ownSize);
            mice.tick(r, visits::in, now());
        }
        if (ballPit != null) {
            ballPit.tick(r); // 0.59.0: the ball pit's balls scatter and jiggle
        }
        if (sportsBar != null && r != null && r.open()) {
            sportsBar.tick(); // 0.60.0: the score ticker moves along
        }
        if (football != null) {
            football.tick(r);
            remotes();
        }
        sweepArrivals();
        if (raceShow != null) {
            raceShow.tick(); // Mob Races' racers move every tick
        }
        if (kidShow != null) {
            kidShow.tick(); // and the Arcade Room's
        }
        if (regulars != null) {
            regulars.tick(); // the NPC regulars walk a step a tick
        }
        if (christmas != null && r != null && r.open()) {
            christmas.tick(r, now(), visitorsHere()); // 0.62.0: Santa's steps and the snow
        }
    }

    /** The football's remote is in the bar from the moment somebody walks into the Parlor, and gone as he walks out. */
    private void remotes() {
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            String had = kits.get(v.id());
            if (p != null && had != null && (had.contains(REMOTE_SIG) != football.remote().has(p) || had.contains(STADIUM_SIG) != football.stadium().in(p))) {
                giveKit(p);
            }
        }
    }

    /** In a kit's signature: the remote is in it. */
    private static final String REMOTE_SIG = "|tv";
    /** And the stool that takes him back to the bar. */
    private static final String STADIUM_SIG = "|stadium";

    /** 0.62.0: the real players visiting now (online). */
    private List<Player> visitorsHere() {
        List<Player> here = new ArrayList<>();
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p != null) {
                here.add(p);
            }
        }
        return here;
    }

    /** 0.62.0: the room now, or {@code null}. */
    ClubhouseRoom liveRoom() {
        return room;
    }

    /** 0.62.0: where no regular walks in {@code r} besides the plan's own: the Christmas tree while it stands. */
    List<com.dierks.homecraft.games.gen.api.Box> christmasKeepOut(ClubhouseRoom r) {
        return christmas == null ? List.of() : christmas.keepOut(r);
    }

    /**
     * Once a second: the room (a build waiting for its world), a moved box, the Clubhouse closing,
     * the arrival checks, the timeouts and the restart hold, the podium, the kits and the board.
     */
    private void second() {
        ClubhouseRoom r = room;
        if (r == null) {
            return;
        }
        if (moved(r)) {
            return;
        }
        r.second();
        if (town != null) {
            town.second(r);
            r.under(town() == null ? null : MouseTown.inside(town().box()));
        }
        if (stadiumRoom != null) {
            stadiumRoom.second(r);
            r.beyond(stadiumRoom.open() ? stadiumRoom.box() : null);
        }
        long now = now();
        if (!r.open()) {
            for (ClubVisits.Visit v : visits.all()) {
                Player p = online(v.id());
                if (p == null) {
                    gone(v.id(), null);
                } else {
                    sendHome(p, ClubhouseText.CLOSED_NOW);
                }
            }
            display.remove();
            board.forget();
            if (boards != null) {
                boards.clear();
            }
            if (jukebox != null) {
                jukebox.stop();
            }
            if (feastTable != null) {
                feastTable.remove();
            }
            if (cushions != null) {
                cushions.remove();
            }
            if (sideRooms != null) {
                sideRooms.remove();
            }
            if (sportsBar != null) {
                sportsBar.remove(); // 0.60.0
            }
            if (decor != null) {
                hides.remove();
                decor.remove();
            }
            if (raceShow != null) {
                raceShow.remove();
            }
            if (kidShow != null) {
                kidShow.remove();
            }
            if (regulars != null) {
                regulars.remove();
            }
            if (christmas != null) {
                christmas.remove(); // 0.62.0
            }
            wasOpen = false;
            return;
        }
        if (!wasOpen && jukebox != null) {
            jukebox.sweep(); // the room just opened: a disc left by a crash comes out
        }
        wasOpen = true;
        watch.refresh(liveRaces());
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p == null || !inOurSession(p)) {
                gone(v.id(), p);
                continue;
            }
            if (!watch.watching(v.id())) {
                arrivalCheck(p, v, now); // a watcher is on the course: the keeper holds them in its area
            }
        }
        watch.second();
        RestartHold hold = games().restartHold();
        boolean holding = hold.holding(now);
        // home a minute after the warning, and always before the restart's own minute (its start: next())
        for (ClubVisits.Act a : visits.second(now, settings().maxMinutes(), this::busy, holding, hold.next(now))) {
            Player p = online(a.player());
            if (p == null) {
                gone(a.player(), null);
                continue;
            }
            switch (a.what()) {
                case WARN_IDLE -> p.sendMessage(Text.of(ClubhouseText.IDLE_WARN));
                case HOME_IDLE -> sendHome(p, ClubhouseText.IDLE_HOME);
                case WARN_HOLD -> p.sendMessage(Text.of(ClubhouseText.holdWarn(games().restartHeld())));
                case HOME_HOLD -> sendHome(p, ClubhouseText.HOLD_HOME);
            }
        }
        countdowns(now);
        podium(now);
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p != null) {
                giveKit(p);
            }
        }
        drawBoard(now);
        if (boards != null) {
            boards.second(now);
        }
        if (jukebox != null) {
            jukebox.second(now);
        }
        if (familyWeek != null) {
            familyWeek.second(now);
        }
        if (cushions != null) {
            cushions.second(r);
        }
        if (sideRooms != null) {
            sideRooms.second(r, now); // 0.41.0
        }
        if (sportsBar != null) {
            sportsBar.second(r, now); // 0.60.0: the sports corner's TVs and score ticker
        }
        if (christmas != null) {
            christmas.second(r, now, visitorsHere()); // 0.62.0: first, so the decoration below is today's
        }
        if (decor != null) {
            decor.second(r, visits.size() > 0); // 0.42.0
            hides.second(r);
            townHides.second(mice.isAwake() ? town() : null);
        }
        if (raceShow != null) {
            raceShow.second(r);
        }
        if (kidShow != null) {
            kidShow.second(r);
        }
        if (regulars != null) {
            List<Player> here = new ArrayList<>();
            for (ClubVisits.Visit v : visits.all()) {
                Player p = online(v.id());
                if (p != null) {
                    here.add(p);
                }
            }
            regulars.second(r, now, here); // only while someone is visiting
        }
        feast(now);
    }

    /**
     * 0.38.6, once a second while the room is open: the Family Feast's tables (while anyone is in), the room
     * ceremony's bursts, and the ceremony itself when a helper who hasn't seen the full table is in. Its gate is the
     * family week's: not while closing for a restart or while a photo waits, and a minute between two. The helpers
     * inside are marked first, then the title for the room, the Thankful line, and 20 seconds of bursts.
     */
    private void feast(long now) {
        if (feastTable == null) {
            return;
        }
        com.dierks.homecraft.arcade.feast.FeastService f = plugin().feast();
        if (f == null) {
            feastTable.remove();
            return;
        }
        FeastRules.FeastView v = f.view();
        if (visits.size() > 0) {
            feastTable.redraw(room, v);
        }
        if (now < feastShowUntil) {
            feastTable.burst(room, f.colours());
        }
        if (!v.open() || !v.done() || visits.size() == 0) {
            return;
        }
        List<UUID> unseen = new ArrayList<>();
        for (ClubVisits.Visit visit : visits.all()) {
            if (f.unseenHelper(visit.id())) {
                unseen.add(visit.id());
            }
        }
        if (!FeastRules.roomCeremonyTurn(room.open(), !unseen.isEmpty(), closingForRestart(), photoPending(),
                now - feastCeremonyAt >= FeastRules.ROOM_COOL_DOWN_MS)) {
            return;
        }
        for (UUID id : unseen) {
            f.markRoomSeen(id); // first: a crash never plays it twice
        }
        feastCeremonyAt = now;
        feastShowUntil = now + FeastRules.ROOM_SHOW_MS;
        feastCeremony(f.thankfulLine());
    }

    /** The room's Feast ceremony: the title for everyone in the room and the Thankful line (the bursts follow). */
    private void feastCeremony(String line) {
        for (ClubVisits.Visit visit : visits.all()) {
            Player p = online(visit.id());
            if (p != null) {
                title(p, com.dierks.homecraft.arcade.feast.FeastService.READY,
                        com.dierks.homecraft.arcade.feast.FeastService.THANKS);
                p.sendMessage(Text.of(line));
            }
        }
    }

    /**
     * {@code /hcm feast test} (0.38.6): the room's Feast ceremony now, when {@code p} is in the Clubhouse, with no
     * marker. @return whether it played
     */
    public static boolean feastTest(GamesService games, Player p) {
        Clubhouse c = running(games);
        if (c == null || p == null || !c.visits.in(p.getUniqueId())) {
            return false;
        }
        games.guard(c, () -> {
            var f = c.plugin().feast();
            c.feastShowUntil = c.now() + FeastRules.ROOM_SHOW_MS;
            c.feastCeremony(f == null ? FeastRules.thankfulLine(List.of(p.getName())) : f.thankfulLine());
        });
        return true;
    }

    /**
     * Whether the settings moved the box or the Games world ({@code /hcm reload}): everyone in the
     * old Clubhouse goes home with their things, and a new one starts with its own build.
     */
    private boolean moved(ClubhouseRoom r) {
        if (r.builtWith(settings(), host.worldName())) {
            return false;
        }
        log().info("Clubhouse: its box or world changed - starting it again");
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p != null) {
                sendHome(p, ClubhouseText.CLOSED_NOW);
            }
            gone(v.id(), p);
        }
        r.stop();
        display.remove();
        board.forget();
        if (boards != null) {
            boards.clear();
        }
        if (jukebox != null) {
            jukebox.stop();
        }
        if (feastTable != null) {
            feastTable.remove();
        }
        if (cushions != null) {
            cushions.remove();
        }
        if (sideRooms != null) {
            sideRooms.remove();
        }
        if (sportsBar != null) {
            sportsBar.remove(); // 0.60.0
        }
        if (football != null) {
            football.stop();
        }
        if (decor != null) {
            hides.remove();
            townHides.remove();
            decor.remove();
        }
        if (christmas != null) {
            christmas.remove(); // 0.62.0
        }
        if (mice != null) {
            mice.stop();
        }
        if (town != null) {
            town.stop(); // the new house's town lies under the new house
        }
        if (stadiumRoom != null) {
            stadiumRoom.stop();
        }
        town = newTown();
        stadiumRoom = newStadium();
        room = newRoom();
        room.start();
        return true;
    }

    /**
     * A visitor put in the room must be seen there within {@value ClubVisits#ARRIVAL_MS} ms (a
     * teleport that never landed sends them home, never leaves them a ghost); one seen who is out of
     * the room some other way is put back.
     */
    private void arrivalCheck(Player p, ClubVisits.Visit v, long now) {
        boolean inRoom = room.contains(p.getWorld().getName(), p.getX(), p.getY(), p.getZ());
        if (inRoom) {
            visits.seen(v.id());
            return;
        }
        if (!v.seen()) {
            if (visits.lost(v.id(), now)) {
                sendHome(p, ClubhouseText.LOST);
            }
            return;
        }
        toSpawn(p); // out of the room some other way: back in it
    }

    /**
     * Whether a race or a party is going for the visitor (their idle clock stands still); 0.38.3: also while
     * a trip to a course or a round is pending, or a cabinet's screen is open for them (a game of Snake in
     * the Clubhouse never times them out).
     */
    private boolean busy(UUID id) {
        if (lobby.waiting(id)) {
            return true; // a pending Go
        }
        Game on = com.dierks.homecraft.gui.games.GameMenu.gameOnScreen(online(id));
        if (on != null && (on.kind() == GameKind.CABINET || on.kind().chance()
                || KidSet.cabinet(on.id(), on.kind()))) { // 0.57.0: Picture Bingo's screen too
            return true; // 0.45.0: a hand in the Game Parlor too (it sent a visitor home mid-hand)
        }
        if (games().parties().of(id) != null || (watch != null && watch.watching(id))) {
            return true;
        }
        com.dierks.homecraft.games.group.PlayTogether together =
                com.dierks.homecraft.games.group.PlayTogether.of(games());
        if (together != null && together.busy(id)) {
            return true; // 0.68.0: a group's game on its way (the countdown, the gathering) is not sitting idle
        }
        if (football != null && online(id) != null && football.stadium().in(online(id))) {
            return true; // nor in the stands
        }
        if (games().inParlor(id)) {
            return true; // 0.85.1: a football game takes three hours, and nobody in there is ever sent home for sitting
        }
        if (games().game(com.dierks.homecraft.games.kidrace.KidRaces.SPEC.id())
                instanceof com.dierks.homecraft.games.kidrace.KidRaces kid && kid.inRoom(id)
                && kid.phase() != com.dierks.homecraft.games.chance.mobraces.MobRaces.Phase.IDLE) {
            return true; // nor is watching the Arcade Room's
        }
        NightRunner n = night();
        return n != null && !n.phase().over() && n.in(id);
    }

    // ---- the kit --------------------------------------------------------------------------------

    /**
     * The kit, key facts in the NAMES: 0 Go! (their race's screen, for its leader only: nobody else's tap there
     * does anything), 1 Play together, 2 Results, 3 Go now (0.38.3,
     * while on the way to a course or a round), 4 Watch live (while a race is going) or, in Hide and Seek, the horn or the
     * bell that ends the looking once it may be ended (plan 20), 5 Stay here (with Go
     * now), 6 Games (0.38.3: pick a game), 7 My stats (0.38.3, the boards'), 8 Leave game (two clicks, the
     * kit guard's). In the Parlor, for whoever may use the football, its remote ({@link ParlorRemote#slot}). Given again
     * only when it changes.
     */
    private void giveKit(Player p) {
        UUID id = p.getUniqueId();
        if (watch != null && watch.watching(id)) {
            return; // spectator mode can't use items: the action bar says how to come back
        }
        PartyLobby line = raceLobby(id);
        boolean party = line != null && line.isHost(id);
        boolean together = com.dierks.homecraft.games.group.PlayTogether.of(games()) != null;
        LiveRace live = followed();
        ClubNext next = lobby.next(id);
        boolean own = ownNewer(id);
        Material call = HideAndSeek.callItem(games(), id); // plan 20: the looking may be ended, from wherever they are
        String sig = (party ? "P" : "C") + (together ? "T" : "") + (own ? "M" : "R") + (live != null ? "W" + live.key() : "")
                + (next != null ? "N" + next.gameId() + ":" + next.ref() : "") + "G"
                + (settings().boards() ? "S" : "") + (call == null ? "" : "H" + call);
        boolean remote = football != null && football.remote().has(p);
        boolean had = kits.getOrDefault(id, "").contains(REMOTE_SIG);
        sig += remote ? REMOTE_SIG : "";
        boolean away = football != null && football.stadium().in(p);
        sig += away ? STADIUM_SIG : "";
        if (sig.equals(kits.get(id)) || !inOurSession(p)) {
            return;
        }
        kits.put(id, sig);
        games().sessions().stripKit(p); // the kit only: anything delivered mid-session stays, banked at the end (#3)
        PlayerInventory inv = p.getInventory();
        int held = inv.getHeldItemSlot();
        if (party) {
            KitItems.put(inv, 0, KitItems.item(this, PARTY, Material.LIME_CONCRETE, ClubhouseText.KIT_PARTY,
                    "&7Who's coming, and the", "&7leader's big green Go."));
        }
        if (together) { // 0.68.0: one screen for every game a group can play (it was "Challenge")
            KitItems.put(inv, 1, KitItems.item(this, CHALLENGE, Material.CAKE, ClubhouseText.KIT_CHALLENGE,
                    "&7Pick a picture, and everyone", "&7in your group goes there."));
        }
        KitItems.put(inv, 2, own
                ? KitItems.item(this, RESULTS, Material.BOOK, ClubhouseText.KIT_RESULTS_MINE, "&7Your time, and Play again.")
                : KitItems.item(this, RESULTS, Material.BOOK, ClubhouseText.KIT_RESULTS, "&7The last race's results."));
        if (settings().boards()) {
            KitItems.put(inv, 7, ClubBoards.kitItem(this)); // My stats (0.38.3)
        }
        if (call != null) {
            KitItems.put(inv, 4, KitItems.item(this, CALL, call, call == Material.BELL ? HideText.KIT_HERE : HideText.KIT_CALL,
                    "&7Hide and Seek: enough", "&7looking or hiding?"));
        } else if (live != null) {
            KitItems.put(inv, 4, KitItems.item(this, WATCH, Material.SPYGLASS, ClubhouseText.KIT_WATCH,
                    "&7" + Text.plain(live.title()), "&7Fly round and see who leads.",
                    "&7/hcm play clubhouse brings you back."));
        }
        if (next != null) {
            KitItems.put(inv, 3, KitItems.item(this, GO_NOW, Material.LIME_CONCRETE, ClubhouseText.goNow(next.name()),
                    "&7Skip the wait.", "&7Off you go!"));
            KitItems.put(inv, 5, KitItems.item(this, STAY, Material.ORANGE_DYE, ClubhouseText.KIT_STAY,
                    "&7Stay in the Clubhouse.", "&7Pick a game when you're ready."));
        }
        KitItems.put(inv, 6, KitItems.item(this, GAMES, Material.BOOKSHELF, ClubhouseText.KIT_GAMES,
                "&7Courses, mini golf and cabinets.", "&7Luck games are outside."));
        KitItems.put(inv, 8, KitItems.item(this, LEAVE, Material.OAK_DOOR, ClubhouseText.KIT_LEAVE,
                "&7Click twice to go home.", "&7Your things come back."));
        int at = remote ? ParlorRemote.slot(party, next != null, call != null || live != null) : -1;
        if (at >= 0) {
            KitItems.put(inv, at, football.remote().item(p));
        }
        if (away) { // both in the first slots that are free
            List<Integer> free = Stadium.slots(at, call != null || live != null, next != null);
            KitItems.put(inv, free.get(0), football.stadium().item(p));
            KitItems.put(inv, free.get(1), football.stadium().cushion(p));
        }
        // it comes into the hand as he walks in; whatever else changes in there, the hand stays where it is
        inv.setHeldItemSlot(next != null ? 3 : at < 0 ? 2 : had ? held : at);
    }

    /** The kit's line-up item: the race's (or the drop's) setup screen. */
    private void openParty(Player p) {
        TimeTrials t = trials();
        if (t == null || raceLobby(p.getUniqueId()) == null) {
            openTogether(p);
            return;
        }
        games().guard(t, () -> t.party().openLobby(p, null));
    }

    /** The kit's Play together (0.68.0): the one screen a group picks its games on. */
    private void openTogether(Player p) {
        com.dierks.homecraft.games.group.PlayTogether t = com.dierks.homecraft.games.group.PlayTogether.of(games());
        if (t == null) {
            p.sendMessage(Text.of("&7Playing together is switched off right now."));
            return;
        }
        games().guard(t, () -> t.open(p, null));
    }

    /**
     * The kit's Results: the last results screen, or the board's lines in chat; 0.38.3: the player's own
     * results from a solo run or a round alone here, while they are newer than the shared ones.
     */
    private void openResults(Player p) {
        Mine m = mine.get(p.getUniqueId());
        Results r = last;
        if (ownNewer(p.getUniqueId())) {
            m.opener().accept(p);
            return;
        }
        if (r == null) {
            p.sendMessage(Text.of(ClubhouseText.NO_RESULTS));
            return;
        }
        if (r.opener() != null) {
            r.opener().accept(p);
            return;
        }
        p.sendMessage(Text.of(r.sheet().title()));
        for (String row : r.sheet().rows()) {
            p.sendMessage(Text.of("  " + row));
        }
    }

    private PartyLobby raceLobby(UUID id) {
        PartyLobby l = games().parties().of(id);
        return l != null && l.kind() == PartyLobby.Kind.RACE ? l : null;
    }

    // ---- the board and the podium ----------------------------------------------------------------

    /** The board's sheet now: a race going on (live, at most once a second), else the last result, or the idle board. */
    ClubBoard.Sheet sheet() {
        LiveRace live = followed();
        if (live != null) {
            return live.sheet();
        }
        Results r = last;
        return r == null ? ClubBoard.idle() : r.sheet();
    }

    // ---- races going on: the live board, Watch live and cheers ------------------------------------

    /** Every race and golf group going on now, read-only. */
    private List<LiveRace> liveRaces() {
        List<LiveRace> out = new ArrayList<>();
        out.addAll(com.dierks.homecraft.games.event.ClubNight.live(games()));
        out.addAll(com.dierks.homecraft.games.trial.ClubRaces.live(games()));
        out.addAll(com.dierks.homecraft.games.golf.ClubGolf.live(games()));
        return out;
    }

    /**
     * The race the Clubhouse follows (the board, the kit's Watch live): Race Night, else a party race
     * or golf group whose players come back here, else any in the Clubhouse's world; {@code null} for none.
     */
    LiveRace followed() {
        return follow(watch == null ? List.of() : watch.live(), world());
    }

    /** {@link #followed()} over {@code live} in {@code world}. */
    static LiveRace follow(List<LiveRace> live, String world) {
        LiveRace linked = null;
        LiveRace any = null;
        for (LiveRace r : live) {
            if (world == null || !world.equalsIgnoreCase(r.world())) {
                continue;
            }
            if (r.key().startsWith("night:")) {
                return r;
            }
            if (r.linked() && linked == null) {
                linked = r;
            }
            if (any == null) {
                any = r;
            }
        }
        return linked != null ? linked : any;
    }

    /** The race for someone who taps Watch: their party's, Race Night, or the one the Clubhouse follows. */
    private LiveRace raceFor(UUID id) {
        if (watch == null) {
            return null;
        }
        PartyLobby l = raceLobby(id);
        if (l != null && watch.race("party:" + l.id()) != null) {
            return watch.race("party:" + l.id());
        }
        return followed();
    }

    /** Watch live: the race {@code target} is in, or the one followed. */
    void watchNow(Player p, UUID target) {
        LiveRace r = target != null ? watch.raceOf(target) : raceFor(p.getUniqueId());
        String why = watch.start(p, r);
        if (why != null) {
            p.sendMessage(Text.of(why));
        } else {
            kits.remove(p.getUniqueId());
        }
    }

    /**
     * Whether the player's own results (a solo run or a round alone here) are what their Results opens: kept,
     * and newer than the shared ones (the last race's). The kit's Results is named for it (R383-J3).
     */
    private boolean ownNewer(UUID id) {
        Mine m = mine.get(id);
        return m != null && (last == null || m.at() >= lastAt);
    }

    /** Give the kit again (back from Watch live, or the Results item's name changed). */
    void kitAgain(Player p) {
        kits.remove(p.getUniqueId());
        giveKit(p);
    }

    /**
     * {@code /hcm play watch [<player>]}: in the Clubhouse, watch the race that player is in (or the one
     * it follows), or come back from watching; from outside, in as a spectator who watches at once.
     */
    public static void watchCommand(GamesService games, Player p, String targetName) {
        Clubhouse c = running(games);
        if (c == null) {
            refuse(p, ClubhouseText.CLOSED);
            return;
        }
        games.guard(c, () -> c.watchCommand(p, targetName));
    }

    private void watchCommand(Player p, String targetName) {
        UUID id = p.getUniqueId();
        UUID target = null;
        if (targetName != null && !targetName.isBlank()) {
            Player t = Bukkit.getPlayerExact(targetName);
            if (t == null) {
                refuse(p, "&c" + targetName + " isn't online.");
                return;
            }
            target = t.getUniqueId();
            if (watch.raceOf(target) == null) {
                refuse(p, "&7" + t.getName() + " isn't racing right now.");
                return;
            }
        }
        if (watch.watching(id) && target == null) {
            watch.stop(p, WatchLive.BACK);
            return;
        }
        if (!visits.in(id)) {
            if (games().sessions().session(p) != null) {
                refuse(p, "&cFinish or leave your game first - /hcm leave");
                return;
            }
            enter(p, kindFor(id), true, true);
            return;
        }
        if (watch.watching(id)) {
            watch.stop(p, null);
        }
        watchNow(p, target);
    }

    /** {@code /hcm play cheer}: a cheer for the racers of the race being watched (once every 10 s). */
    public static void cheerCommand(GamesService games, Player p) {
        Clubhouse c = running(games);
        if (c == null) {
            refuse(p, ClubhouseText.CLOSED);
            return;
        }
        games.guard(c, () -> c.cheer(p));
    }

    private void cheer(Player p) {
        UUID id = p.getUniqueId();
        if (!visits.in(id)) {
            refuse(p, "&7Cheer from the Clubhouse, or while you watch live - /hcm play clubhouse");
            return;
        }
        LiveRace r = watch.watching(id) ? watch.watched(id) : followed();
        // 0.38.3 (R383-J1): no race going, the cheer reaches everyone on a solo run or a round alone, as Now
        // playing shows them ("Cheer them on")
        Collection<UUID> racers = r != null ? r.racers() : Cheers.solo(
                com.dierks.homecraft.games.trial.TrialsNow.runs(games()),
                com.dierks.homecraft.games.golf.GolfNow.rounds(games()), id);
        if (racers.isEmpty()) {
            p.sendMessage(Text.of(Cheers.NOBODY));
            return;
        }
        long now = now();
        if (!cheers.allow(id, now)) {
            p.sendActionBar(Text.of("&7You can cheer again in " + cheers.waitSeconds(id, now) + " s."));
            return;
        }
        int heard = 0;
        for (UUID racer : racers) {
            Player q = online(racer);
            if (q != null && !racer.equals(id) && cheersOn(racer)) {
                q.sendActionBar(Text.of(Cheers.line(p.getName())));
                heard++;
            }
        }
        if (heard > 0 && familyWeek != null) {
            familyWeek.scored(id, FamilyWeekRules.CHEER); // 0.38.4: the family week
        }
        p.sendMessage(Text.of(heard > 0 ? "&dYou cheered for the racers!" : "&7Nobody racing has cheers on."));
    }

    /** Whether a racer sees cheers ({@code /hcm play cheers off} turns them off). */
    boolean cheersOn(UUID racer) {
        return cheersOn.computeIfAbsent(racer, r -> {
            try {
                return !"off".equalsIgnoreCase(games().dao().pref(r, Cheers.PREF));
            } catch (java.sql.SQLException | RuntimeException e) {
                return true;
            }
        });
    }

    /** {@code /hcm play cheers [on|off]}: show, or switch the cheers a racer sees. */
    public static void cheersCommand(GamesService games, Player p, String[] args) {
        UUID id = p.getUniqueId();
        try {
            if (args != null && args.length >= 3 && (args[2].equalsIgnoreCase("on") || args[2].equalsIgnoreCase("off"))) {
                boolean on = args[2].equalsIgnoreCase("on");
                games.dao().setPref(id, Cheers.PREF, on ? null : "off");
                Clubhouse c = games.game(SPEC.id()) instanceof Clubhouse cc ? cc : null;
                if (c != null) {
                    c.cheersOn.put(id, on);
                }
                p.sendMessage(Text.of(on ? "&aYou'll see cheers while you race." : "&7No more cheers while you race."
                        + " &8(/hcm play cheers on)"));
                return;
            }
            boolean on = !"off".equalsIgnoreCase(games.dao().pref(id, Cheers.PREF));
            p.sendMessage(Text.of("&eCheers while you race: " + (on ? "&aon" : "&7off") + " &7- /hcm play cheers on|off"));
        } catch (java.sql.SQLException | RuntimeException e) {
            p.sendMessage(Text.of("&cThat can't be done right now."));
        }
    }

    /** Draw the board when its text changed (a new result), or when it had to be made again. */
    private void drawBoard(long now) {
        WallBoards.Wall at = room.wall(WallBoards.RESULTS); // 0.38.3: locked in place on its wall
        if (at == null) {
            return;
        }
        ClubBoard.Sheet s = sheet();
        if (!display.standing(room.world(), at)) {
            board.forget();
        }
        if (board.offer(s, now) && !display.show(room.world(), at, WallBoards.pad(s.text()))) {
            board.forget(); // its chunk isn't loaded: drawn once it is
        }
    }

    /** Place a top-three racer on their pedestal. */
    private void placeOnPodium(Player p, Photo ph) {
        int n = ph.top.indexOf(p.getUniqueId()) + 1;
        ClubhouseSite.Spot s = room == null ? null : room.podium(n);
        World w = room == null ? null : Bukkit.getWorld(room.world());
        if (s == null || w == null || ph.placed.contains(p.getUniqueId())) {
            return;
        }
        if (games().sessions().teleport(p, new Location(w, s.x(), s.y(), s.z(), s.yaw(), 0f))) {
            ph.placed.add(p.getUniqueId());
            visits.recheck(p.getUniqueId(), now());
        }
    }

    /** The podium: place whoever of the three is here, then "Photo time!" once they all are (or in 5 s). */
    private void podium(long now) {
        Photo ph = photo;
        if (ph == null) {
            return;
        }
        List<UUID> coming = new ArrayList<>();
        for (UUID id : ph.top) {
            Player p = online(id);
            if (p != null && visits.in(id)) {
                placeOnPodium(p, ph);
            }
            if (p != null && !ph.placed.contains(id) && (visits.in(id) || arrivingFrom(p))) {
                coming.add(id);
            }
        }
        if (!coming.isEmpty() && now < ph.until) {
            return;
        }
        photo = null;
        photoUntil = now + PHOTO_TICKS * 50L;
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p != null) {
                try {
                    p.showTitle(Title.title(Text.of(ClubhouseText.PHOTO), Text.of(familyWeek != null
                                    && familyWeek.showing() ? ClubBoardText.PHOTO_FAMILY : ClubhouseText.PHOTO_SMALL),
                            Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(PHOTO_TICKS * 50L),
                                    Duration.ofMillis(400))));
                } catch (RuntimeException | LinkageError ignored) {
                    // a title is decoration
                }
            }
        }
        if (!ph.placed.isEmpty() && ph.placed.contains(ph.top.get(0))) {
            display.firework(room.world(), room.podium(1), 3.0);
        }
    }

    /** Whether the player is still in another game's session that is on its way here (a race's end). */
    private boolean arrivingFrom(Player p) {
        Session s = games().sessions().session(p);
        return s != null && s.phase() == Session.Phase.ACTIVE && !id().equals(s.gameId());
    }

    // ---- the door (the other games' only way in) --------------------------------------------------

    /**
     * The Clubhouse's door for the races and golf, or {@code null} while it is off, closed or not
     * built: then every flow does exactly what it did before. Every call through it runs inside the
     * Clubhouse's own guard, so a bug here switches the Clubhouse off and never stops a race.
     */
    public static ClubDoor door(GamesService games) {
        Clubhouse c = running(games);
        return c == null ? null : c.guarded();
    }

    /** 0.62.0, for {@code /hcm christmas status}: Christmas in the Clubhouse now, or {@code null} when it isn't open. */
    public static String christmasLine(GamesService games) {
        Clubhouse c = running(games);
        return c == null || c.christmas == null ? null : c.christmas.statusLine();
    }

    /**
     * 0.66.0, for {@code /hcm christmas status} and {@code elf where}: the Elf, the reindeer and Santa's plate in the
     * Clubhouse now (empty when it isn't running).
     */
    public static List<String> christmasFunLines(GamesService games) {
        Clubhouse c = running(games);
        return c == null || c.christmas == null ? List.of() : c.christmas.funLines(c.room);
    }

    /** 0.66.0, for {@code /hcm christmas reindeer where}: where each reindeer is (empty when it isn't running). */
    public static List<String> christmasDeerLines(GamesService games) {
        Clubhouse c = running(games);
        return c == null || c.christmas == null ? List.of() : c.christmas.deerLines(c.room);
    }

    /** The Clubhouse when it is on and its room open, or {@code null}. */
    static Clubhouse running(GamesService games) {
        try {
            if (games != null && games.game(SPEC.id()) instanceof Clubhouse c && games.enabled(c) && c.room != null
                    && c.room.open()) {
                return c;
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }

    private ClubDoor guarded() {
        GamesService g = games();
        Clubhouse self = this;
        return new ClubDoor() {
            private <T> T call(Supplier<T> s, T fallback) {
                return g.guard(self, s, fallback);
            }

            @Override
            public String world() {
                return call(self::world, "");
            }

            @Override
            public boolean seatable(UUID player) {
                return call(() -> self.seatable(player), false);
            }

            @Override
            public boolean spectator(UUID player) {
                return call(() -> self.spectator(player), false);
            }

            @Override
            public boolean handOut(Player p, Game to, String ref) {
                return call(() -> self.handOut(p, to, ref), false);
            }

            @Override
            public void handBack(Player p, ClubVisits.Kind kind) {
                g.guard(self, () -> self.handBack(p, kind));
            }

            @Override
            public boolean takeIn(Player p, ClubVisits.Kind kind, String line) {
                return call(() -> self.takeIn(p, kind, line), false);
            }

            @Override
            public void toArcade(Player p) {
                g.guard(self, () -> self.toArcade(p));
            }

            @Override
            public boolean closingForRestart() {
                return call(self::closingForRestart, true); // unsure: home, as with no Clubhouse
            }

            @Override
            public boolean partyAfter() {
                return call(self::partyAfter, false);
            }

            @Override
            public boolean nightAfter() {
                return call(self::nightAfter, false);
            }

            @Override
            public boolean golfAfter() {
                return call(self::golfAfter, false);
            }

            @Override
            public boolean soloFirst() {
                return call(self::soloFirst, false);
            }

            @Override
            public boolean soloAfter() {
                return call(self::soloAfter, false);
            }

            @Override
            public void soloResult(Player p, Consumer<Player> opener) {
                g.guard(self, () -> self.soloResult(p, opener));
            }

            @Override
            public void soloResult(Player p, Consumer<Player> opener, String recordLine) {
                g.guard(self, () -> self.soloResult(p, opener, recordLine));
            }

            @Override
            public void result(ClubBoard.Sheet sheet, Consumer<Player> opener) {
                g.guard(self, () -> self.result(sheet, opener));
            }

            @Override
            public void podium(List<UUID> topThree) {
                g.guard(self, () -> self.podium(topThree));
            }
        };
    }

    @Override
    public String world() {
        ClubhouseRoom r = room;
        return r == null ? "" : r.world();
    }

    @Override
    public boolean seatable(UUID player) {
        Player p = online(player);
        return p != null && visits.in(player) && inOurSession(p);
    }

    @Override
    public boolean spectator(UUID player) {
        ClubVisits.Visit v = visits.get(player);
        return v != null && v.spectator();
    }

    @Override
    public boolean handOut(Player p, Game to, String ref) {
        UUID id = p.getUniqueId();
        if (!visits.in(id) || !inOurSession(p) || to == null) {
            return false;
        }
        if (watch != null && watch.watching(id)) {
            watch.stop(p, null); // off the course and back in adventure mode, then to the grid
        }
        return handOut(() -> games().sessions().bankExtras(p), () -> games().sessions().passTo(p, to, ref),
                () -> kitAgain(p), () -> gone(id, p));
    }

    /**
     * The hand-out's order. The Clubhouse's kit goes and the next game gives its own, in its own slots:
     * anything else (an auction win, a Mini that arrived here) is banked in the session's carry FIRST
     * and comes home (#3). If that can't be done (the database is failing) nobody is handed out, since
     * the next kit would go over it (final gate #16): they stay, with their things, and the race or
     * round says it couldn't take them. A hand-over that fails after the bank gives the Clubhouse's
     * kit back (the bank took it with the rest).
     *
     * @return whether they were handed out
     */
    static boolean handOut(BooleanSupplier bank, BooleanSupplier pass, Runnable kitBack, Runnable gone) {
        if (!bank.getAsBoolean()) {
            return false;
        }
        if (!pass.getAsBoolean()) {
            kitBack.run();
            return false;
        }
        gone.run();
        return true;
    }

    @Override
    public void handBack(Player p, ClubVisits.Kind kind) {
        if (games().sessions().passTo(p, this, REF)) {
            games().sessions().stripKit(p); // the race's kit only (#3)
            toSpawn(p);
            welcome(p, kind, false, ClubhouseText.NO_GRID);
        } else {
            games().sessions().leave(p, EndReason.FINISH);
        }
    }

    @Override
    public boolean takeIn(Player p, ClubVisits.Kind kind, String line) {
        ClubhouseRoom r = room;
        if (r == null || !r.open() || p == null || !p.isOnline()) {
            return false;
        }
        if (closingForRestart()) {
            // Nobody comes in from a little over a minute before the restart, not even from a race or a round
            // that ends then: one taken in during its last minute was still here when it came, and ClubVisits
            // promises nobody ever is. The caller sends them home, as with no Clubhouse. Earlier in the hold a
            // race's end still comes in (CLUBHOUSE-SPEC §7), warned and home a minute later with everyone.
            return false;
        }
        World w = Bukkit.getWorld(r.world());
        ClubhouseSite.Spot s = r.spawn(nextSpot++);
        Session sess = games().sessions().session(p);
        if (w == null || s == null || sess == null || sess.phase() != Session.Phase.ACTIVE
                || !w.getName().equals(sess.world())) {
            return false; // not in a session in the Clubhouse's world: the caller sends them home
        }
        if (!games().sessions().teleport(p, new Location(w, s.x(), s.y(), s.z(), s.yaw(), 0f))) {
            return false;
        }
        if (!games().sessions().passTo(p, this, REF)) {
            return false;
        }
        games().sessions().stripKit(p); // the race's kit only (#3)
        p.setFallDistance(0f);
        welcome(p, kind, false, line);
        visits.recheck(p.getUniqueId(), now());
        return true;
    }

    /** Back from The Floor Is Lava: in front of its cabinet in the Arcade Room, facing it (nothing without one). */
    @Override
    public void toArcade(Player p) {
        SideRooms rooms = sideRooms;
        ClubhouseSite.Spot at = rooms == null ? null : rooms.lavaSpot();
        if (at != null && p != null && inOurSession(p)) {
            moveTo(p, at);
        }
    }

    @Override
    public boolean closingForRestart() {
        RestartHold hold = games().restartHold();
        long now = now();
        return ClubVisits.closedForRestart(now, hold.holding(now), hold.next(now));
    }

    @Override
    public boolean partyAfter() {
        return settings().partyAfter();
    }

    @Override
    public boolean nightAfter() {
        return settings().raceNightAfter();
    }

    @Override
    public boolean golfAfter() {
        return settings().golfAfter();
    }

    @Override
    public boolean soloFirst() {
        return settings().soloFirst();
    }

    @Override
    public boolean soloAfter() {
        return settings().soloAfter();
    }

    /**
     * A solo run's or a round alone's results, for that player only (0.38.3): kept as what their Results
     * opens (the kit's Results is named for it), and opened for them once they have landed in the room (the
     * move back is usually async, into an unloaded chunk, and a landing closes any screen open: R383-S2),
     * unless they are looking at another screen or watching live by then. The board and the shared Results
     * are never touched.
     */
    @Override
    public void soloResult(Player p, Consumer<Player> opener) {
        soloResult(p, opener, null);
    }

    /**
     * {@link #soloResult(Player, Consumer)} with (0.38.4) the record line for a run or round that set the course's
     * all-time record: once they have landed, "NEW RECORD!" for everyone in the room, the burst over the podium and
     * the line in chat ({@link #newRecord}); {@code null} for no record.
     */
    @Override
    public void soloResult(Player p, Consumer<Player> opener, String recordLine) {
        if (p == null || opener == null) {
            return;
        }
        UUID id = p.getUniqueId();
        Mine m = new Mine(opener, now(), recordLine);
        mine.put(id, m);
        if (ctx.plugin() == null) {
            return; // the framework's own tests: no server to open a screen on
        }
        if (visits.in(id)) {
            kitAgain(p); // takeIn's kit came before these results existed: Results reads "your last run" now
        }
        games().later(this, RESULT_TICKS, () -> soloOpen(id, m, RESULT_TRIES));
    }

    /** Open {@code m} once its player is seen in the room, looking at no other screen; {@code tries} more looks. */
    private void soloOpen(UUID id, Mine m, int tries) {
        Player q = online(id);
        if (q == null || !visits.in(id) || mine.get(id) != m || (watch != null && watch.watching(id))) {
            return; // gone, or a newer result of theirs took over
        }
        ClubhouseRoom r = room;
        if (r == null || !r.contains(q.getWorld().getName(), q.getX(), q.getY(), q.getZ())) {
            if (tries > 0) {
                games().later(this, RESULT_TICKS, () -> soloOpen(id, m, tries - 1));
            }
            return; // not landed yet
        }
        visits.seen(id); // the arrival check's, done
        if (m.recordLine() != null) {
            newRecord(m.recordLine()); // 0.38.4
        }
        InventoryType open = q.getOpenInventory().getType();
        if (open == InventoryType.CRAFTING || open == InventoryType.CREATIVE) {
            m.opener().accept(q);
        }
    }

    /**
     * 0.38.4: a solo run or a round alone that set the course's all-time record has landed here: "NEW RECORD!" for
     * everyone in the room (the podium title's shape), {@code line} in chat, and the kid-safe burst over the podium.
     */
    private void newRecord(String line) {
        for (ClubVisits.Visit v : visits.all()) {
            Player p = online(v.id());
            if (p == null) {
                continue;
            }
            try {
                p.showTitle(Title.title(Text.of(ClubhouseText.NEW_RECORD), Text.of(ClubhouseText.newRecordSmall(line)),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(PHOTO_TICKS * 50L),
                                Duration.ofMillis(400))));
            } catch (RuntimeException | LinkageError ignored) {
                // a title is decoration
            }
            p.sendMessage(Text.of(line));
        }
        if (room != null && room.podium(1) != null) {
            display.firework(room.world(), room.podium(1), 3.0);
        }
    }

    @Override
    public void result(ClubBoard.Sheet sheet, Consumer<Player> opener) {
        if (sheet != null) {
            last = new Results(sheet, opener);
            lastAt = now();
            for (UUID id : new ArrayList<>(mine.keySet())) {
                Player q = online(id);
                if (q != null && visits.in(id)) {
                    kitAgain(q); // their Results opens the race now: named for it again
                }
            }
        }
    }

    @Override
    public void podium(List<UUID> topThree) {
        List<UUID> top = topThree == null ? List.of() : topThree.subList(0, Math.min(3, topThree.size()));
        Photo ph = photo;
        if (ph != null && ph.top.equals(top)) {
            return; // 0.42.0: the same three again (each golfer's arrival tells it): the one photo waits on
        }
        if (!top.isEmpty() && room != null && room.podium(1) != null) {
            photo = new Photo(top, now() + PHOTO_WAIT_MS);
        }
    }

    /**
     * 0.42.0: whether "Photo time!" holds the podium now (waiting for its three, or the photo showing): the Trophy
     * Room's podium cups and heads step down meanwhile.
     */
    boolean photoOnPodium() {
        return photo != null || now() < photoUntil;
    }

    /** When the last photo's title is over. */
    private long photoUntil;

    // ---- the box guard --------------------------------------------------------------------------

    /** Whether (x, y, z) of {@code world} is in the generated Clubhouse's box while it is guarded. */
    private boolean guardedAt(String world, int x, int y, int z) {
        ClubhouseRoom r = room;
        return r != null && r.guarded() && world != null && world.equalsIgnoreCase(r.world()) && r.box().contains(x, y, z)
                || town != null && town.guards(world, x, y, z) || stadiumRoom != null && stadiumRoom.guards(world, x, y, z);
    }

    /**
     * A player's edit inside the box (admins too) is refused here, before Fresh Courses' own area
     * guard, so the line names the Clubhouse. Everything else changing the box (flowing, pistons,
     * explosions) is the area guard's ({@link GenRegionGuard}).
     */
    private void guardEdits(GamesService g) {
        EventPriority p = EventPriority.LOWEST;
        g.on(this, BlockPlaceEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, BlockBreakEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, PlayerBucketEmptyEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, PlayerBucketFillEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, SignChangeEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, HangingPlaceEvent.class, p, true,
                e -> refuseEdit(e, e.getPlayer(), e.getEntity().getLocation().getBlock()));
        g.on(this, EntityPlaceEvent.class, p, true,
                e -> refuseEdit(e, e.getPlayer(), e.getEntity().getLocation().getBlock()));
    }

    /** What an admin reads when they try to change the Clubhouse. */
    static final String GUARDED = "&cThat's the Clubhouse - it can't be changed. &7Use /hcm games clubhouse to"
            + " look after it.";

    private void refuseEdit(Cancellable e, Player player, Block block) {
        ClubhouseRoom r = room;
        boolean below = block != null && (town != null && town.guards(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())
                || stadiumRoom != null && stadiumRoom.guards(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()));
        // Mouse Town and the stadium are always HCM's own, whatever is done to the house
        if (block == null || r == null || !below && (!r.refuses(player != null && player.hasPermission("hcm.games.admin"))
                || !block.getWorld().getName().equalsIgnoreCase(r.world())
                || !r.box().contains(block.getX(), block.getY(), block.getZ()))) {
            return; // 0.42.0: in edit mode an admin's edit goes through
        }
        e.setCancelled(true);
        if (player != null) {
            long now = System.currentTimeMillis();
            Long last = toldGuarded.get(player.getUniqueId());
            if (last == null || now - last >= 2_000L) {
                toldGuarded.put(player.getUniqueId(), now);
                player.sendActionBar(Text.of(GUARDED));
            }
        }
    }

    // ---- helpers --------------------------------------------------------------------------------

    /** Back to an arrival spot (a session teleport). */
    void toSpawn(Player p) {
        ClubhouseRoom r = room;
        World w = r == null ? null : Bukkit.getWorld(r.world());
        ClubhouseSite.Spot s = r == null ? null : r.spawn(nextSpot++);
        if (w != null && s != null && games().sessions().teleport(p, new Location(w, s.x(), s.y(), s.z(), s.yaw(), 0f))) {
            p.setFallDistance(0f);
            visits.recheck(p.getUniqueId(), now());
        }
    }

    /** Whether the player is in an ACTIVE Clubhouse session. */
    private boolean inOurSession(Player p) {
        Session s = games().sessions().session(p);
        return s != null && id().equals(s.gameId()) && s.phase() == Session.Phase.ACTIVE;
    }

    private void noPushOff(UUID id, Player p) {
        NoPush np = noPush();
        if (np != null) {
            np.off(id, p == null ? null : p.getName());
        }
    }

    /** The no-push team a test passes; {@code null}: the games' own. */
    private NoPush pushes;

    /** The games' no-push team (or the one a test passed). */
    private NoPush noPush() {
        return pushes != null ? pushes : games().noPush();
    }

    /** A test's own no-push team (over a fake scoreboard). */
    void pushes(NoPush team) {
        this.pushes = team;
    }

    /** A test's own Watch live (over fake viewers). */
    void watch(WatchLive w) {
        this.watch = w;
    }

    /** Watch live (for the tests). */
    WatchLive watchLive() {
        return watch;
    }

    /** A test's own room (over a fake world), so the ways in can be walked with no server. Final gate, group B. */
    void room(ClubhouseRoom r) {
        this.room = r;
    }

    private static void refuse(Player p, String line) {
        p.sendMessage(Text.of(line));
        try {
            Sounds.refused(p);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    private static Player online(UUID id) {
        try {
            return id == null ? null : Bukkit.getPlayer(id);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private NightRunner night() {
        Game g = games().game(RaceNight.SPEC.id());
        return g instanceof RaceNight r && games().enabled(r) ? r.night() : null;
    }

    private TimeTrials trials() {
        Game g = games().game(TimeTrials.SPEC.id());
        return g instanceof TimeTrials t && games().enabled(t) ? t : null;
    }

    /**
     * The music off and the disc out (0.38.4), before an admin command changes the room's phase or its spots
     * ({@code off}, {@code rebuild confirm}, {@code generated}, {@code here}, {@code jukebox}): the corner
     * remembers where its disc is either way, but the music shouldn't play on past the switch.
     */
    void quietMusic() {
        if (jukebox != null) {
            jukebox.stop();
        }
    }

    long now() {
        return games().clock().nowMillis();
    }

    GamesService games() {
        return ctx.games();
    }

    HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    Logger log() {
        return plugin() == null ? Logger.getLogger("HomeCraftMgmt") : plugin().getLogger();
    }

    /** The live settings (read on every use, never cached across a reload). */
    ClubhouseSettings settings() {
        return ctx.games().settings(SPEC);
    }

    /** The running room, or {@code null} while the Clubhouse is off. */
    /** Football on the Parlor's big screen, or {@code null} before the start. */
    ParlorFootball football() {
        return football;
    }

    /** 0.60.0: the score TVs and ticker, or {@code null} before the start. */
    SportsBar sportsBar() {
        return sportsBar;
    }

        ClubhouseRoom room() {
        return room;
    }

    /**
     * 0.46.0: whether the Game Parlor is there to walk into (its way in, somewhere to arrive, and a machine): while
     * it is, the games of chance can be kept to it.
     */
    @Override
    public boolean parlorOpen() {
        ClubhouseRoom r = room;
        return r != null && r.parlorStar() != null && r.parlorArrival() != null && !r.parlorMachines().isEmpty();
    }

    /** The visitors (for the admin tool and the tests). */
    ClubVisits visits() {
        return visits;
    }

    /** Whether a podium photo is waiting (the family week's ceremony waits for it). */
    boolean photoPending() {
        return photo != null;
    }

    /** 0.38.4: the family week, or {@code null} with no server. */
    FamilyWeek familyWeek() {
        return familyWeek;
    }

    /** The walls' boards, or {@code null} with no server. */
    ClubBoards boards() {
        return boards;
    }

    // ---- for the party and Race Night screens (their buttons show only while this is open) --------

    /** Whether the Clubhouse's buttons show: it is on, and its room built and checked. */
    public static boolean offered(GamesService games) {
        return running(games) != null;
    }

    /** "Go to the Clubhouse" / "Wait in the Clubhouse": in as a racer who waits (inside the Clubhouse's guard). */
    public static void go(GamesService games, Player p) {
        Clubhouse c = running(games);
        if (c == null) {
            refuse(p, ClubhouseText.CLOSED);
            return;
        }
        games.guard(c, () -> c.visit(p));
    }

    /** "Watch": in as a spectator, never seated (inside the Clubhouse's guard). */
    public static void watch(GamesService games, Player p) {
        Clubhouse c = running(games);
        if (c == null) {
            refuse(p, ClubhouseText.CLOSED);
            return;
        }
        games.guard(c, () -> c.spectate(p));
    }

    /**
     * 0.68.0: Watch on a race's (or a drop's) own screen before it starts: they watch that one, and only that one.
     * Tapped again it is taken back, and they are in it after all.
     */
    public static void watchNext(GamesService games, Player p, String course, String courseName) {
        Clubhouse c = running(games);
        if (c == null) {
            refuse(p, ClubhouseText.CLOSED);
            return;
        }
        games.guard(c, () -> {
            if (watchesNext(games, p.getUniqueId(), course)) {
                c.goingTo(p, null);
                p.sendMessage(Text.of(ClubhouseText.NOT_SPECTATOR));
            } else {
                c.spectate(p, course, courseName);
            }
        });
    }

    /**
     * Whether {@code body} is one of the regulars and stands or sits in its place now, with nothing to walk to; and if so it
     * stays there for so many ticks more: somebody waves at it, and it waves back ({@code emote.Emotes}).
     */
    public static boolean holdRegular(GamesService games, UUID body, int ticks) {
        Clubhouse c = games == null ? null : running(games);
        return c != null && c.regulars != null && c.regulars.hold(body, ticks);
    }

    /** Whether the player is in the Clubhouse now (any reason). */
    public static boolean inside(GamesService games, UUID player) {
        Clubhouse c = running(games);
        return c != null && c.visits.in(player);
    }

    // ---- 0.38.3: through the Clubhouse (courses and mini golf) --------------------------------------

    /**
     * 0.38.3 (design C1, the owner: "go to the clubhouse when click into a game"): a course's or a round's
     * Start goes through the Clubhouse first: in as a visitor, "Off to Sky Rings!" and a countdown, then on to
     * it ({@link #goNext}). {@code null} when the Clubhouse isn't open (the caller starts it straight away, as
     * before); false when the entry was refused (they were told why, as a direct start would tell them).
     */
    public static Boolean lobby(GamesService games, Player p, ClubNext next) {
        Clubhouse c = running(games);
        if (c == null || p == null || next == null) {
            return null;
        }
        return games.guard(c, () -> c.enter(p, c.kindFor(p.getUniqueId()), false, false, next), null);
    }

    /**
     * Whether the player is hanging out in the Clubhouse (in it, not watching live): a friend game's invite
     * reaches them there, and its screen opens where they stand.
     */
    public static boolean hangingOut(GamesService games, UUID player) {
        Clubhouse c = running(games);
        return c != null && c.visits.in(player) && (c.watch == null || !c.watch.watching(player));
    }

    /** Once a second: the countdowns on the action bar ("Sky Rings in 3"), and the trips that are due. */
    private void countdowns(long now) {
        for (ClubLobby.Tick t : lobby.second(now)) {
            Player p = online(t.player());
            if (p == null || !visits.in(t.player())) {
                lobby.forget(t.player());
            } else if (t.left() <= 0) {
                goNext(p);
            } else {
                p.sendActionBar(Text.of(ClubhouseText.countdown(t.next().name(), t.left())));
            }
        }
    }

    /**
     * "Go now", or the countdown ran out: the trip is handed to its game, which hands the player out from
     * here to the start (its gate, the warm-up choice carried across, its own teleport). Refused (the
     * restart hold began, the course closed meanwhile), they stay here, told why, and the kit loses Go now.
     */
    private void goNext(Player p) {
        ClubNext n = lobby.take(p.getUniqueId());
        if (n == null) {
            return;
        }
        kits.remove(p.getUniqueId());
        Game g = games().game(n.gameId());
        if (g instanceof TimeTrials t && games().enabled(t)) {
            games().guard(t, () -> t.fromLobby(p, n.ref(), n.warmUp()));
        } else if (g instanceof com.dierks.homecraft.games.golf.MiniGolf m && games().enabled(m)) {
            games().guard(m, () -> m.fromLobby(p, n.ref()));
        } else {
            p.sendMessage(Text.of(ClubhouseText.NEXT_CLOSED));
        }
        if (visits.in(p.getUniqueId())) {
            giveKit(p); // still here (refused, and told why): the kit without Go now
        }
    }

    /** "Stay here": the trip is called off and they hang out (the Games item starts one again). */
    private void stay(Player p) {
        if (lobby.stay(p.getUniqueId()) == null) {
            return;
        }
        p.sendMessage(Text.of(ClubhouseText.STAYING));
        p.sendActionBar(Text.of(""));
        kitAgain(p);
    }

    /** A title for one player ("Off to Sky Rings!"); a title is decoration. */
    private static void title(Player p, String big, String small) {
        try {
            p.showTitle(Title.title(Text.of(big), Text.of(small), Title.Times.times(Duration.ofMillis(200),
                    Duration.ofMillis(2_500), Duration.ofMillis(400))));
        } catch (RuntimeException | LinkageError ignored) {
            // a title is decoration
        }
    }

    /** Someone on the way in for a trip on to {@code next} (a test's own, as {@link #lobby} records one). */
    void expect(UUID id, ClubVisits.Kind kind, ClubNext next) {
        arriving.put(id, new Arrival(kind, false, false, next));
    }

    /** The trip the next arrival of {@code id} carries on to, or {@code null} (none, or not on the way). */
    ClubNext arrivingFor(UUID id) {
        Arrival a = arriving.get(id);
        return a == null ? null : a.next();
    }

    /** The lobby's countdowns (for the tests). */
    ClubLobby lobby() {
        return lobby;
    }

    // ---- for /hcm games check --------------------------------------------------------------------

    /** Whether the Clubhouse is running (on and started). */
    public boolean running() {
        return room != null;
    }

    /** Whether visitors may come in now. */
    public boolean ready() {
        ClubhouseRoom r = room;
        return r != null && r.open();
    }

    /**
     * 0.43.0: take a player to {@code to} in the room (the secret room, the Game Parlor and back): a session teleport
     * for a visitor (their things stay safe), a plain one for anyone else (an admin looking round).
     */
    void moveTo(Player p, ClubhouseSite.Spot to) {
        moveTo(p, to, 0f);
    }

    /** @param pitch how far down he looks there */
    void moveTo(Player p, ClubhouseSite.Spot to, float pitch) {
        ClubhouseRoom r = room;
        World w = r == null ? null : Bukkit.getWorld(r.world());
        if (to == null || w == null) {
            return;
        }
        Location at = new Location(w, to.x(), to.y(), to.z(), to.yaw(), pitch);
        boolean ok = inOurSession(p) ? games().sessions().teleport(p, at) : p.teleport(at);
        if (ok) {
            p.setFallDistance(0f);
            visits.recheck(p.getUniqueId(), now());
        }
    }

    ParlorGuard parlorGuard() {
        return parlorGuard;
    }

    /** {@code id} went out of the Game Parlor: their name tag back, and nothing from in there is heard. */
    void parlorLeft(UUID id) {
        parlorGuard.left(id);
        games().parlorLeft(id);
    }

    /** Somebody in the Game Parlor who may not be: whatever is on their screen closed, and at an arrival spot. */
    void outOfParlor(Player p) {
        ClubhouseRoom r = room;
        if (r == null) {
            return;
        }
        p.closeInventory();
        p.leaveVehicle();
        moveTo(p, r.spawn(nextSpot++));
    }

    /**
     * 0.61.0: {@code p}, small where nobody has room for their own size (the Mouse House, a mouse hole, anywhere in Mouse
     * Town) as they leave the Clubhouse or it stops, is put at an arrival spot first, so whatever makes them grow back next
     * does it out in the open. Nobody elsewhere (one already at home after their visit ended) is moved.
     */
    void outOfMouseHouse(Player p) {
        ClubhouseRoom r = room;
        if (p == null || r == null || sizes == null || !p.isOnline() || !sizes.small(p.getUniqueId())
                || !r.contains(p.getWorld().getName(), p.getX(), p.getY(), p.getZ())) {
            return;
        }
        if (town() != null && MouseTown.inside(town().box()).contains(p.getX(), p.getY(), p.getZ()) || !ClubSizes.fits(p)) {
            moveTo(p, r.spawn(nextSpot++));
        }
    }

    /** 0.41.0, for the check: the generated room's side rooms in a line, or {@code null} for none to report. */
    public String sideRooms() {
        ClubhouseRoom r = room;
        return r == null || r.hand() ? null : r.sideRoomsLine();
    }

    /** 0.41.0: an admin set or cleared a side-room spot: everything there is drawn again at the next second. */
    void sideRoomsChanged() {
        // the next second's redraw compares each slot's place and contents; nothing to do now
    }

    /** The Fame board's snapshot (the trophy case's and the Trophy Room's feed), or {@code null} before a read. */
    FameBoard.Fame fame() {
        return boards == null ? null : boards.fame();
    }

    /** Why its room closed itself, or {@code null}. */
    public String closedWhy() {
        ClubhouseRoom r = room;
        return r == null ? null : r.closedWhy();
    }

    /** Whether its generated room has been built and checked in this run. */
    public boolean verified() {
        ClubhouseRoom r = room;
        return r != null && r.verified();
    }

    /** Whether the owner-built room is on, and its spots. */
    public boolean handBuilt() {
        ClubhouseRoom r = room;
        return r != null && r.hand();
    }

    /** The owner-built room's world, or {@code null} while the generated room is the Clubhouse. */
    public String handWorld() {
        ClubhouseRoom r = room;
        return r == null || !r.hand() ? null : r.world();
    }

    /** The owner-built room's spots ("arrival not set", ...), for the check. */
    public List<String> handSpots() {
        ClubhouseRoom r = room;
        return r == null ? List.of() : r.handSpots();
    }

    /** Whether every owner-built spot is set. */
    public boolean handComplete() {
        ClubhouseRoom r = room;
        return r != null && r.handComplete();
    }
}
