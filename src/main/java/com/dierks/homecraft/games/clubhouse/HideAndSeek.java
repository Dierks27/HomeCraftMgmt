package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.NoPush;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcCrowd;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.world.KitGuardListener;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Hide and Seek in the Clubhouse (0.61.0; the owner: "The kids play room area was a hit with Lilah!!! She did ask if
 * there was a way to play hide and seek"). Made for a four-year-old who can't read and plays with a controller, fun
 * with two (a grown-up and a child), and playable alone with NPC helpers.
 *
 * <p><b>Starting.</b> A post on the Party Room's party floor (a toy box with a big eye over it: entities, so the plan is
 * unchanged) and a tile on the Games screen's Little ones tab open the setup screen, all pictures: who looks (me,
 * someone else, an NPC helper), who plays (the Clubhouse players who tapped Join, and up to four NPC helpers who hide),
 * and where (the Party Room, the Party Room and the Arcade Room, or the whole Clubhouse; never the Parlor or the secret
 * room). The first to open it is in at once; a big green Go starts the round ({@link HideLobby}).
 *
 * <p><b>A round</b> ({@link HideRound}): the looker faces the party floor's wall, kept still (the session's own hold)
 * with their eyes covered (blindness), a big number counting down on their screen with a tick each second, while
 * everyone else hides anywhere in the area; anyone who strays out of it is put gently back in. Then the looker looks: a
 * tap on a hider (either click, no harm) finds them, and so does getting near one you can see ({@link HideRules#near}).
 * A hider who is found gets hearts and a happy sound, and helps look for the rest. Everyone found, or the time up (the
 * hiders win: they glow and their spots sparkle), a short celebration, then the setup screen again: Play again is one tap.
 *
 * <p><b>Plan 20, the great house's hiding places</b> ({@link HidePlaces}): curtains, cupboards, a clock, a cake. Nobody is
 * seen or found through a closed one ({@link HideCovers}); a tap on it opens it ({@link ClubHides}), and it flies open when
 * somebody in it is found. No sound and no sign says where anybody is, at any level (the owner: "This makes the hide and
 * seek too easy"). A looker who can't find the last one taps the post once they have looked a good while: "Come out, come
 * out!" ({@link #callOut}), and only then does everybody still hidden show where.
 *
 * <p><b>0.68.0, two more picture choices</b> on the setup screen, each kept for the next round's screen. <b>How clever
 * the NPC helpers are</b> ({@link SkillLevel}: Easy, Normal the default, Hard; {@link HideNpcs}), how they look and where
 * they hide. And <b>what someone found does</b>: helps look (as above), or sits out: they are taken home to the dance
 * floor ({@link HideSpots#watch}) and kept on it until the round ends, so they can watch and can't give anyone away by
 * standing next to them; a found helper walks there too. They are in the next round like everyone else. What they do now
 * they see as well as read: the screen's own spyglass or chair floats in front of them for a moment ({@link #picture}).
 * Both choices are kept when everyone leaves, until the game starts again.
 *
 * <p><b>Name tags</b> show through walls, and so do the dots on the locator bar and on a player's own JourneyMap, so while
 * a round is on everyone in it has none of them ({@link Veil}); everything is put back after. <b>Always put back</b>: the
 * blindness, the hold, the name, the map and the glow come back when the round ends, when a player leaves the Clubhouse or
 * the server (the Clubhouse tells this game first, {@link #left(GamesService, UUID, Player)}), and when the Clubhouse, this
 * game or the server stops; the blindness is never put on for more than three seconds at a time, and the team is emptied
 * at every start. The Mini World's shrink is the Party Room's, and keeps working: hiding small is a fine trick.
 *
 * <p><b>Free.</b> No tokens, no money, no prize: nothing here touches either, and the NPC helpers ({@link HideNpcs})
 * never do. Its tile and post show only inside the Clubhouse, with HCM's generated Party Room.
 */
public final class HideAndSeek implements Game, WorldNpcs.Host {

    public static final GameSpec<HideSeekSettings> SPEC = new GameSpec<>(HideSeekSettings.ID, GameKind.TRIAL,
            HideSeekSettings.KEYS, HideSeekSettings.defaults(), HideSeekSettings::parse, HideAndSeek::new, null);

    /** The Games screen's tab its tile is on. */
    public static final Tab TAB = Tab.LITTLE;
    /** Two taps of the post closer than this are one (a right click sends two packets). */
    static final long TAP_MS = 700;
    /** How often (ticks) a stray is looked for, and a seeker's near-enough check runs. */
    static final int KEEP_EVERY = 5;
    static final int SEE_EVERY = 4;
    /** The post's look: the box, the eye over it, the label over that. */
    static final double EYE_UP = 1.45;
    static final double LABEL_UP = 2.25;

    static final Refusal NOT_HERE = Refusal.of(HideText.NOT_HERE);
    static final Refusal NO_ROOM = Refusal.of(HideText.NO_ROOM);

    private final GameContext ctx;
    private final Veil veil = Veil.live(HideTags.TEAM, LocatorBar.HIDING);
    private final HideShow show;
    private final HideNpcs npcs = new HideNpcs(this);
    private final SplittableRandom rng = new SplittableRandom();
    private HideLobby lobby;
    private HideRound round;
    /** The last level and found choice picked on the screen ({@code null}: none since the game started, so config's). */
    private SkillLevel lastSkill;
    private Boolean lastFound;
    /** Each open screen's repaint, by viewer. */
    private final Map<UUID, Runnable> screens = new LinkedHashMap<>();
    /** Each real member's last place in the area with their feet on the ground (a stray goes back there). */
    private final Map<UUID, ClubhouseSite.Spot> lastGood = new HashMap<>();
    private final Map<UUID, Long> tapAt = new HashMap<>();
    /** The plan (its hash) whose hiding spots have been worked out ahead ({@link #workOutSpots}). */
    private String workedOut;
    private long ticks;
    /** 0.68.0: when each player found in a round where the found sit out is taken home (ms), and who has been. */
    private final Map<UUID, Long> homeAt = new HashMap<>();
    private final Set<UUID> atHome = new HashSet<>();
    /** Who has been shown that the looking may end ({@link #mayEndNow}), this round. */
    private final Set<UUID> shown = new HashSet<>();
    /** The spots each NPC helper hid in lately (by its key, newest last), and the ones anybody used last round. */
    private final Map<String, java.util.ArrayDeque<Long>> hidIn = new HashMap<>();
    private Set<Long> lastSpots = new HashSet<>();
    /** Plan 20: the great house's hiding places as the helpers are dealt them, round after round. */
    private final HideDeck deck = new HideDeck();
    /** This round's NPC hiders' keys, by id. */
    private final Map<UUID, String> npcKeys = new HashMap<>();
    /** How many rounds back a helper won't hide in the same spot. */
    static final int SPOT_MEMORY = 4;
    /** How long after "Found you!" someone sitting out is taken home (ms): the hearts are seen first. */
    static final long HOME_AFTER_MS = 1_500;
    /** The start posts: on the party floor, and by the clock in Mouse Town. */
    private final Post housePost = new Post();
    private final Post townPost = new Post();

    public HideAndSeek(GameContext ctx) {
        this.ctx = ctx;
        this.show = new HideShow(this, ctx == null ? null : ctx.games());
    }

    public GamesService games() {
        return ctx.games();
    }

    long now() {
        return games().clock().nowMillis();
    }

    /** The live settings (read on every use). */
    public HideSeekSettings settings() {
        return games().settings(SPEC);
    }

    Veil veil() {
        return veil;
    }

    // ---- the Game -----------------------------------------------------------------------------------------------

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
        return HideText.NAME;
    }

    /** Never used: Hide and Seek moves no tokens. A source is only the ledger's label. */
    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_KID_RACES;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled();
    }

    /** Never today's featured game: there is nothing to win. */
    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> aliases() {
        return List.of("hide_and_seek", "hideandseek");
    }

    @Override
    public List<String> rules() {
        return HideText.RULES;
    }

    @Override
    public ItemStack tile(Player viewer) {
        List<String> lore = new ArrayList<>();
        for (String line : rules()) {
            lore.add("&7" + line);
        }
        lore.add("&7Tap the post in the Party Room.");
        return Menus.icon(Material.ENDER_EYE, MenuStyle.named("&d", HideText.NAME, "free"),
                lore.toArray(new String[0]));
    }

    /** Its tile is on the Little ones tab, shown where it can be played: to someone in the Clubhouse. */
    @Override
    public List<GameTile> tiles(Player viewer) {
        if (viewer == null || box() == null || !Clubhouse.inside(games(), viewer.getUniqueId())) {
            return List.of();
        }
        return List.of(new GameTile(TAB, tile(viewer), id(), 0));
    }

    /** The post's tap, the tile, or {@code /hcm play hide_seek}: the setup screen, in the Clubhouse. */
    @Override
    public void open(Player player, Runnable back) {
        UUID id = player.getUniqueId();
        if (!Clubhouse.inside(games(), id)) {
            games().tell(player, NOT_HERE);
            return;
        }
        if (box() == null) {
            games().tell(player, NO_ROOM);
            return;
        }
        if (lobby == null) {
            lobby = newLobby(id);
        }
        if (lobby.empty() && (round == null || !round.in(id))) {
            lobby.join(id, player.getName()); // the first one in: tap the post, then Go
            changed();
        }
        if (ctx.plugin() == null) {
            return; // the framework's own tests: no screens
        }
        workOutSpots();
        new com.dierks.homecraft.gui.games.hideseek.HideSeekMenu(ctx.plugin(), this, player, back).open(player);
    }

    /**
     * The hiding spots of every area worked out off the main thread, once per plan, when the screen opens (a tenth of a
     * second or two of work, which would otherwise be the first Go's). Plan data only; a Go that comes first works its
     * own area out itself.
     */
    private void workOutSpots() {
        Clubhouse c = club();
        ClubhouseSite site = c == null || c.room() == null ? null : c.room().site();
        if (site == null || site.plan().hash().equals(workedOut)) {
            return;
        }
        workedOut = site.plan().hash();
        Bukkit.getScheduler().runTaskAsynchronously(ctx.plugin(), () -> {
            for (HideArea a : HideArea.HOUSE) {
                HideNooks.of(site, a);
            }
        });
    }

    @Override
    public void start() {
        stopAll(false);
        if (ctx.plugin() == null) {
            return;
        }
        WorldEntities.sweep(this); // a post a crash or a reload left
        int left = veil.start();
        if (left > 0) {
            games().logger().warning("Hide and Seek: " + left + " name(s) were still on the " + HideTags.TEAM
                    + " team (a crash) - taken off it");
        }
        GamesService g = games();
        g.on(this, PlayerMoveEvent.class, EventPriority.NORMAL, true, this::moved);
        g.on(this, io.papermc.paper.event.player.PrePlayerAttackEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (tapped(e.getPlayer(), e.getAttacked())) {
                e.setCancelled(true);
            }
        });
        g.on(this, PlayerInteractEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (ours(e.getRightClicked())) {
                e.setCancelled(true);
                if (e.getHand() == EquipmentSlot.HAND) {
                    tapped(e.getPlayer(), e.getRightClicked());
                }
            }
        });
        g.on(this, EntityDamageByEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (e.getDamager() instanceof Player p && ours(e.getEntity())) {
                e.setCancelled(true);
                tapped(p, e.getEntity()); // the same tap as the attack event's: once
            }
        });
        g.every(this, 1, 1, this::tick);
        g.every(this, 20, 20, this::second);
    }

    @Override
    public void stop() {
        stopAll(true);
    }

    /** Everything put back: the round (if one is on) ends at once, the post comes down, the setup is forgotten. */
    private void stopAll(boolean tell) {
        endNow(tell);
        removePosts();
        lobby = null;
        areaPicked = false;
        lastHouse = HideArea.PARTY;
        lastSkill = null; // a reload starts on config's again
        lastFound = null;
        show.stop();
        veil.stop();
        screens.clear();
        tapAt.clear();
        npcs.clear();
        hidIn.clear();
        lastSpots = new HashSet<>();
        deck.clear();
    }

    @Override
    public void onQuit(Player player) {
        left(player.getUniqueId(), player);
    }

    @Override
    public WorldNpcs npcs() {
        return npcs;
    }

    @Override
    public List<String> statusLines() {
        List<String> out = new ArrayList<>();
        HideRound r = round;
        out.add(r == null ? "Hide and Seek: no round" + (lobby == null ? "" : " (the setup: " + lobby.skill().id()
                + ", the found " + (lobby.foundHelps() ? "help look" : "sit out") + ")") : "Hide and Seek: "
                + r.phase().name().toLowerCase(java.util.Locale.ROOT) + " in "
                + r.area().name().toLowerCase(java.util.Locale.ROOT) + ", " + r.hidden().size() + " hidden, "
                + r.skill().id() + ", the found " + (r.foundHelps() ? "help look" : "sit out"));
        out.add(npcs.statusLine());
        return out;
    }

    // ---- the Clubhouse -----------------------------------------------------------------------------------------

    /**
     * Someone left the Clubhouse (any way: home, a quit, sent home, the Clubhouse closing): out of the setup and the
     * round, with everything this game did to them put back. The Clubhouse calls this before it takes them off its
     * no-push team, so the name-tag team never crosses it.
     */
    static void left(GamesService games, UUID id, Player p) {
        try {
            if (games != null && games.game(SPEC.id()) instanceof HideAndSeek h) {
                games.guard(h, () -> h.left(id, p));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the Clubhouse's own going out never stops for this game
        }
    }

    /** The Clubhouse is stopping: the round ends now and everything is put back, before it lets everyone go. */
    static void clubhouseStops(GamesService games) {
        try {
            if (games != null && games.game(SPEC.id()) instanceof HideAndSeek h) {
                games.guard(h, () -> {
                    h.endNow(true);
                    h.lobby = null;
                    h.changed();
                });
            }
        } catch (RuntimeException | LinkageError ignored) {
            // as above
        }
    }

    void left(UUID id, Player p) {
        if (id == null) {
            return;
        }
        if (lobby != null && lobby.leave(id)) {
            if (lobby.empty() && round == null) {
                lobby = null;
            }
            changed();
        }
        HideRound r = round;
        if (r != null && r.member(id) != null) {
            List<HideRound.Event> ev = r.leave(id, now());
            release(id, p);
            handle(ev);
        }
        screens.remove(id);
        tapAt.remove(id);
    }

    /** The running Clubhouse, or {@code null}. */
    private Clubhouse club() {
        return Clubhouse.running(games());
    }

    /** The generated Clubhouse's box while its Party Room is built (the game's home), else {@code null}. */
    Box box() {
        Clubhouse c = club();
        ClubhouseRoom r = c == null ? null : c.room();
        return r == null || r.hand() || r.miniWorld() == null || r.site() == null ? null : r.site().box();
    }

    /** The house or the town a round in {@code area} is played in, or {@code null} while it isn't there. */
    ClubhouseSite site(HideArea area) {
        Clubhouse c = club();
        return box() == null ? null : area == HideArea.TOWN ? c.town() : c.room().site();
    }

    /** Where rounds may be played now: everywhere, but Mouse Town only while it is open. */
    public boolean offered(HideArea area) {
        return area != HideArea.TOWN || site(area) != null;
    }

    /** The box of the round that is on, else the house's. */
    private Box field() {
        ClubhouseSite s = round == null ? null : site(round.area());
        return s == null ? round != null && round.area() == HideArea.TOWN ? null : box() : s.box();
    }

    /** Whether the round that is on is played in Mouse Town. */
    private boolean inTown() {
        return round != null && round.area() == HideArea.TOWN;
    }

    /** Everybody is a mouse there, and a mouse is found from nearer by: this much of a big one's reach. */
    static final double MOUSE_REACH = 0.7;

    /** Whether {@code id} is in a round that is on. */
    public static boolean plays(GamesService games, UUID id) {
        return roundOn(games) && games.game(SPEC.id()) instanceof HideAndSeek h && h.round.in(id);
    }

    /** What shows {@code id} the round they are in, or {@code null}. */
    public static HideShow showOf(GamesService games, UUID id) {
        return plays(games, id) && games.game(SPEC.id()) instanceof HideAndSeek h ? h.show : null;
    }

    /** The Clubhouse's world, or {@code null}. */
    World world() {
        Clubhouse c = club();
        ClubhouseRoom r = c == null ? null : c.room();
        return r == null ? null : Bukkit.getWorld(r.world());
    }

    /** The Mini World's box (where a body is small), or {@code null}. */
    Box miniWorld() {
        if (inTown()) {
            Box town = field();
            return town == null ? null : MouseTown.inside(town);
        }
        Clubhouse c = club();
        ClubhouseRoom r = c == null ? null : c.room();
        return r == null ? null : r.miniWorld();
    }

    /** Whether {@code id} is a Clubhouse visitor who can play now (online, in it, not watching a race). */
    private boolean here(UUID id) {
        Player p = Bukkit.getPlayer(id);
        return p != null && p.isOnline() && Clubhouse.hangingOut(games(), id) && p.getGameMode() != GameMode.SPECTATOR;
    }

    // ---- the setup (the screen's calls) -------------------------------------------------------------------------

    /** The setup, or {@code null} while nobody has opened the screen. */
    public HideLobby lobby() {
        return lobby;
    }

    /** The round, or {@code null} while none is on. */
    public HideRound round() {
        return round;
    }

    /** The most NPC helpers that may hide. */
    public int maxHelpers() {
        return Math.min(settings().maxHelpers(), HideSeekSettings.HELPERS_MAX);
    }

    /** Whether NPC helpers may play with {@code players}: the NPC players are on and every one of them wants NPCs. */
    public boolean npcsWelcome(List<UUID> players) {
        CpuPlayers c = CpuPlayers.of(games());
        return c != null && !players.isEmpty() && NpcCrowd.welcome(players, c::wants);
    }

    /** Whether NPC helpers may play with everyone in the setup now. */
    public boolean npcsWelcome() {
        return lobby != null && npcsWelcome(lobby.players());
    }

    /** {@code p} taps Join. */
    public void join(Player p) {
        if (lobby == null) {
            lobby = newLobby(p.getUniqueId());
        }
        if (lobby.join(p.getUniqueId(), p.getName())) {
            chime(p, 1.4f);
            changed();
        }
    }

    /** A new setup for {@code first}, on the choices picked last ({@link #skill()}, {@link #foundHelps()}). */
    private HideLobby newLobby(UUID first) {
        HideLobby l = new HideLobby(npcsWelcome(List.of(first)), skill(), foundHelps());
        Player p = Bukkit.getServer() == null ? null : Bukkit.getPlayer(first);
        ClubhouseSite town = p == null ? null : site(HideArea.TOWN);
        if (town != null && MouseTown.inside(town.box()).contains(p.getX(), p.getY(), p.getZ())) {
            l.area(HideArea.TOWN); // whoever asks for it down there plays down there
        }
        return l;
    }

    /**
     * How clever the NPC helpers are now: the setup's choice; with no setup the last one picked (so everyone leaving the
     * Clubhouse and coming back finds it as it was), and config's until someone picks.
     */
    public SkillLevel skill() {
        return lobby != null ? lobby.skill() : lastSkill != null ? lastSkill : settings().skill();
    }

    /** Whether someone found helps look (else they sit out), kept the same way. */
    public boolean foundHelps() {
        return lobby != null ? lobby.foundHelps() : lastFound != null ? lastFound : settings().foundHelps();
    }

    /** {@code p} taps their own picture: out of the setup. */
    public void unjoin(Player p) {
        if (lobby != null && lobby.leave(p.getUniqueId())) {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
            changed();
        }
    }

    /** {@code p} picks who looks. */
    public void seeker(Player p, HideLobby.Seeker s) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.seeker(s, p.getUniqueId());
            chime(p, 1.2f);
            changed();
        }
    }

    /** {@code p} sets how many NPC helpers hide. */
    public void helpers(Player p, int n) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.helpers(n, maxHelpers());
            chime(p, 1.6f);
            changed();
        }
    }

    /** {@code p} picks where. */
    public void area(Player p, HideArea a) {
        if (lobby != null && lobby.in(p.getUniqueId()) && offered(a)) {
            lobby.area(a);
            areaPicked = true;
            chime(p, 1.0f);
            changed();
        }
    }

    /** {@code p} picks how clever the NPC helpers are (0.68.0). */
    public void skill(Player p, SkillLevel level) {
        if (lobby != null && lobby.in(p.getUniqueId()) && level != null) {
            lobby.skill(level);
            lastSkill = level;
            chime(p, 0.9f + 0.3f * level.number());
            changed();
        }
    }

    /** {@code p} picks what someone found does (0.68.0): help look, or sit out and watch. */
    public void foundHelps(Player p, boolean helps) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.foundHelps(helps);
            lastFound = helps;
            chime(p, helps ? 1.5f : 1.1f);
            changed();
        }
    }

    /** Whether somebody chose where on the screen since the last round: a post doesn't change that. */
    private boolean areaPicked;
    /** Where in the house the last round upstairs was. */
    private HideArea lastHouse = HideArea.PARTY;

    /**
     * Whoever taps the post down in Mouse Town plays down there, and whoever taps the house's plays in the house, where they
     * last did: the big green Go never takes anybody somewhere else by surprise. A choice made on the screen since stands.
     */
    private void postSays(Player p, boolean town) {
        if (round != null && round.phase() != HideRound.Phase.DONE) {
            return;
        }
        if (lobby == null) {
            lobby = newLobby(p.getUniqueId());
        }
        HideArea now = postArea(lobby.area(), town, areaPicked, lastHouse);
        if (now != lobby.area() && offered(now)) {
            lobby.area(now);
            changed();
        }
    }

    /** Where the setup is after a tap on a post (pure): {@code town}'s or the house's. */
    static HideArea postArea(HideArea area, boolean town, boolean picked, HideArea lastHouse) {
        return picked || town == (area == HideArea.TOWN) ? area : town ? HideArea.TOWN : lastHouse;
    }

    /** {@code p}'s screen repaints when the setup or the round changes, until {@link #unwatch}. */
    public void watch(UUID id, Runnable refresh) {
        screens.put(id, refresh);
    }

    public void unwatch(UUID id) {
        screens.remove(id);
    }

    private void changed() {
        for (Runnable r : List.copyOf(screens.values())) {
            r.run();
        }
    }

    private static void chime(Player p, float pitch) {
        try {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    /** What a grown-up reads when Go can't start a round: the reason, short. */
    public static String whyText(HideLobby.Why why) {
        return switch (why) {
            case NOBODY -> "&7Tap Join first.";
            case NO_HIDER -> "&7Someone needs to hide: add a helper, or ask a friend to join.";
        };
    }

    /**
     * {@code p} taps Go: the round starts now (who looks and who hides settled, the NPC helpers picked, everyone in
     * place). False when it can't (they hear the refused sound and read why).
     */
    public boolean go(Player p) {
        Clubhouse c = club();
        if (lobby != null && !offered(lobby.area())) {
            lobby.area(HideArea.CLUBHOUSE); // Mouse Town closed meanwhile
        }
        ClubhouseSite site = site(lobby == null ? HideArea.PARTY : lobby.area());
        Box box = site == null ? null : site.box();
        World w = world();
        if (c == null || box == null || w == null || (round != null && round.phase() != HideRound.Phase.DONE)) {
            refuse(p, null);
            return false;
        }
        if (lobby == null || !lobby.in(p.getUniqueId())) {
            join(p);
        }
        for (UUID id : lobby.players()) {
            if (!here(id)) {
                lobby.leave(id); // gone meanwhile, or watching a race
            }
        }
        boolean welcome = npcsWelcome(lobby.players());
        CpuPlayers cpu = welcome ? CpuPlayers.of(games()) : null;
        HideLobby.Plan plan = lobby.cast(p.getUniqueId(), cpu != null, maxHelpers(), new java.util.Random(rng.nextLong()));
        if (plan.why() != null) {
            refuse(p, whyText(plan.why()));
            changed();
            return false;
        }
        HideLobby.Cast cast = plan.cast();
        HideSeekSettings s = settings();
        // the NPC helpers: claimed now, so no other game takes them while they play here
        List<CpuPlayer> picked = new ArrayList<>();
        int need = (cast.npcSeeker() ? 1 : 0) + cast.npcHiders();
        if (need > 0 && cpu != null) {
            for (CpuPlayer n : NpcCrowd.pick(cpu.roster(), new HashSet<>(cpu.busy()), need, cpu.rng())) {
                if (cpu.claim(n, HideNpcs.WHERE)) {
                    picked.add(n);
                }
            }
        }
        if (cast.npcSeeker() && picked.isEmpty()) {
            refuse(p, "&7The helpers are busy right now.");
            return false;
        }
        CpuPlayer npcSeeker = cast.npcSeeker() ? picked.remove(0) : null;
        HideArea area = lobby.area();
        lastHouse = area == HideArea.TOWN ? lastHouse : area;
        SkillLevel skill = lobby.skill();
        // 0.68.0: the hiding spots are worked out from the room; no two helpers share one, and none hides where it
        // did lately while there is somewhere else
        List<HideNooks.Nook> pool = HideNooks.of(site, area);
        boolean town = area == HideArea.TOWN;
        boolean great = ClubhousePlanner.high(box) || town;
        Map<CpuPlayer, HideNooks.Nook> npcHiders = new LinkedHashMap<>();
        for (CpuPlayer n : picked) {
            HideNooks.Nook nook = great ? deck.next(HideNooks.dealt(pool, npcHiders.values(), skill), npcHiders.values(), skill,
                    new java.util.Random(rng.nextLong()))
                    : HideNooks.pick(pool, npcHiders.values(), hidIn.get(n.key()), lastSpots, skill,
                    new java.util.Random(rng.nextLong()));
            if (nook == null) {
                cpu.release(n, HideNpcs.WHERE);
                continue;
            }
            npcHiders.put(n, nook);
        }
        List<HideRound.Cast> hiders = new ArrayList<>();
        for (UUID h : cast.hiders()) {
            hiders.add(new HideRound.Cast(h, lobby.name(h), false));
        }
        for (CpuPlayer n : npcHiders.keySet()) {
            hiders.add(new HideRound.Cast(n.id(), CpuRoster.tagged(cpu.name(n)), true));
        }
        if (hiders.isEmpty()) {
            if (npcSeeker != null) {
                cpu.release(npcSeeker, HideNpcs.WHERE);
            }
            refuse(p, whyText(HideLobby.Why.NO_HIDER));
            return false;
        }
        HideRound.Cast seeker = npcSeeker != null
                ? new HideRound.Cast(npcSeeker.id(), CpuRoster.tagged(cpu.name(npcSeeker)), true)
                : new HideRound.Cast(cast.seeker(), lobby.name(cast.seeker()), false);
        long now = now();
        HideRound r = new HideRound(area, seeker, hiders, now, s.countMs(area, great),
                npcSeeker != null ? s.npcSeekMs(area, great, skill) : s.seekMs(area, great), s.endMs(),
                lobby.foundHelps(),
                skill);
        round = r;
        homeAt.clear();
        atHome.clear();
        shown.clear();
        areaPicked = false;
        npcKeys.clear();
        if (!npcHiders.isEmpty()) {
            lastSpots = new HashSet<>();
            for (Map.Entry<CpuPlayer, HideNooks.Nook> e : npcHiders.entrySet()) {
                npcKeys.put(e.getKey().id(), e.getKey().key());
                remember(e.getKey().key(), e.getValue());
            }
        }
        lobby.started(npcSeeker != null ? null : cast.seeker());
        if (town) {
            c.wakeTown();
        }
        lastGood.clear();
        if (npcSeeker != null || !npcHiders.isEmpty()) {
            npcs.begin(r, cpu, npcSeeker, npcHiders, site, area.boxes(box), town ? s.level(skill).great().mice() : great ? s.level(skill).great() : s.level(skill), pool);
        }
        String looker = seeker.name();
        for (HideRound.Member m : r.members()) {
            Player mp = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (mp == null) {
                continue;
            }
            veil.hide(mp); // no name, no dot, no glowy drink
            if (s.mapsOff()) {
                veil.maps(mp, Veil.Maps.OFF);
            }
            mp.closeInventory();
            if (games().plugin() != null && games().plugin().unicorns() != null) {
                games().plugin().unicorns().hush(mp); // the line over the hot bar is the round's
            }
            mp.sendMessage(Text.of(HideText.looks(looker)));
            if (m.id().equals(r.seeker())) {
                c.moveTo(mp, HideSpots.count(box));
                show.blind(mp);
                show.title(mp, HideText.COVER, HideText.COUNTING, 0, 40, 10);
            } else {
                if (!HideArea.contains(area.boxes(box), mp.getX(), mp.getY(), mp.getZ())) {
                    c.moveTo(mp, HideSpots.start(box));
                }
                show.title(mp, HideText.HIDE, HideText.HIDE_SMALL, 0, 40, 10);
            }
            mp.playSound(mp.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.2f);
            if (town) { // everybody drinks, and is a mouse
                mp.playSound(mp.getLocation(), Sound.ENTITY_GENERIC_DRINK, 0.9f, 1.3f);
            }
        }
        changed();
        return true;
    }

    /** NPC {@code key} hid in {@code nook}: not there again for a few rounds, and nobody there next round. */
    private void remember(String key, HideNooks.Nook nook) {
        if (key == null || nook == null) {
            return;
        }
        java.util.ArrayDeque<Long> mine = hidIn.computeIfAbsent(key, k -> new java.util.ArrayDeque<>());
        mine.remove(nook.key());
        mine.addLast(nook.key());
        while (mine.size() > SPOT_MEMORY) {
            mine.removeFirst();
        }
        lastSpots.add(nook.key());
    }

    /** Whether a hider is sneaking (quiet): a player holding sneak; an NPC helper always creeps. */
    boolean sneaking(HideRound.Member m) {
        if (m.npc()) {
            return true;
        }
        Player p = Bukkit.getPlayer(m.id());
        return p != null && p.isSneaking();
    }

    private void refuse(Player p, String why) {
        try {
            Sounds.refused(p);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
        if (why != null) {
            p.sendActionBar(Text.of(why));
        }
    }

    // ---- the round, every tick ----------------------------------------------------------------------------------

    private void tick() {
        ticks++;
        show.tick();
        HideRound r = round;
        if (r == null) {
            return;
        }
        long now = now();
        handle(r.tick(now));
        if (round == null || r.phase() == HideRound.Phase.DONE) {
            return;
        }
        Clubhouse c = club();
        Box box = box() == null ? null : field();
        if (c == null || box == null) {
            endNow(true); // the Clubhouse closed under the round
            return;
        }
        if (r.playing() && ticks % KEEP_EVERY == 0) {
            keepIn(c, r, r.area().boxes(box), box);
        }
        if (r.phase() == HideRound.Phase.SEEK) {
            if (ticks % SEE_EVERY == 0) {
                look(r, now);
            }
        }
    }

    /** Anyone in the round outside its area goes back in: where they last stood in it, else the dance floor. */
    private void keepIn(Clubhouse c, HideRound r, List<Box> area, Box box) {
        for (HideRound.Member m : r.members()) {
            if (m.npc() || m.role() == HideRound.Role.OUT || r.counting(m.id())) {
                continue;
            }
            Player p = Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            if (r.watching(m.id())) {
                keepHome(c, p, box); // found, and the found sit out: on the dance floor
                continue;
            }
            if (HideArea.contains(area, p.getX(), p.getY(), p.getZ())) {
                if (p.isOnGround()) {
                    lastGood.put(m.id(), new ClubhouseSite.Spot(p.getX(), p.getY(), p.getZ(), p.getYaw()));
                }
                continue;
            }
            ClubhouseSite.Spot back = lastGood.getOrDefault(m.id(), HideSpots.start(box));
            c.moveTo(p, back);
            p.playSound(p.getLocation(), Sound.ENTITY_CHICKEN_EGG, 0.8f, 1.2f);
            p.sendActionBar(Text.of(HideText.PUT_BACK));
        }
    }

    /**
     * 0.68.0: someone found in a round where the found sit out. A moment after "Found you!" they are taken home to the
     * dance floor, and kept on it (put gently back, as a stray is) until the round ends: a clear place to watch from,
     * where they can't give a hider away by standing next to them.
     */
    private void keepHome(Clubhouse c, Player p, Box box) {
        UUID id = p.getUniqueId();
        Long at = homeAt.get(id);
        if (at == null) {
            homeAt.put(id, now() + HOME_AFTER_MS); // found some other way: the same moment's grace
            return;
        }
        if (now() < at) {
            return;
        }
        Box home = HideSpots.watch(box);
        boolean first = atHome.add(id);
        if (!first && home.contains(p.getX(), p.getY(), p.getZ())) {
            if (p.isOnGround()) {
                lastGood.put(id, new ClubhouseSite.Spot(p.getX(), p.getY(), p.getZ(), p.getYaw()));
            }
            return;
        }
        if (first) {
            lastGood.remove(id);
            if (home.contains(p.getX(), p.getY(), p.getZ())) {
                return; // found on the dance floor: they are home
            }
        }
        c.moveTo(p, first ? HideSpots.watchSpot(box) : lastGood.getOrDefault(id, HideSpots.watchSpot(box)));
        p.playSound(p.getLocation(), first ? Sound.BLOCK_NOTE_BLOCK_CHIME : Sound.ENTITY_CHICKEN_EGG, 0.8f, 1.2f);
        if (first) {
            p.spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, 1, 0), 12, 0.4, 0.5, 0.4, 0.0);
            show.title(p, HideText.WATCH_TITLE, HideText.WATCH_HERE, 0, 40, 10);
        } else {
            p.sendActionBar(Text.of(HideText.WATCH_HERE));
        }
    }

    /** Every real finder near a hider they can see finds them. */
    private void look(HideRound r, long now) {
        World w = world();
        if (w == null) {
            return;
        }
        double reach = settings().findReach() * (inTown() ? MOUSE_REACH : 1);
        HideCovers covers = covers();
        for (HideRound.Member f : r.finders()) {
            Player p = f.npc() ? null : Bukkit.getPlayer(f.id());
            if (p == null) {
                continue;
            }
            for (HideRound.Member h : r.hidden()) {
                WalkGrid.Point feet = feet(h);
                BoundingBox bb = boxOf(h);
                if (feet != null && bb != null
                        && HideRules.near(p.getX(), p.getY(), p.getZ(), feet.x(), feet.y(), feet.z(), reach, HideRules.UP)
                        && HideNpcs.seen(w, p.getEyeLocation(), bb, p, covers)) {
                    handle(r.find(h.id(), f.id(), now));
                    return; // one at a time: a cheer each
                }
            }
        }
    }

    /** An NPC seeker found {@code hider} (from the NPC players' tick, run in this game's guard). */
    void npcFound(UUID hider, UUID npc) {
        HideRound r = round;
        if (r != null) {
            games().guard(this, () -> handle(r.find(hider, npc, now())));
        }
    }

    // ---- the hiding places (plan 20) ----------------------------------------------------------------------------

    /** Whether a round is being played in the Clubhouse now (from its count to its end). */
    static boolean roundOn(GamesService games) {
        return games != null && games.game(SPEC.id()) instanceof HideAndSeek h && h.round != null
                && h.round.phase() != HideRound.Phase.DONE;
    }

    /** {@code p} opened {@code place} in the middle of a round ({@link #lookedInto}). */
    static void lifted(GamesService games, Player p, HidePlace place, Box box) {
        if (games != null && games.game(SPEC.id()) instanceof HideAndSeek h) {
            games.guard(h, () -> h.lookedInto(p, place, box));
        }
    }

    private ClubHides hides() {
        Clubhouse c = club();
        return c == null ? null : inTown() ? c.townHides() : c.hides();
    }

    /** What the hiding places' curtains and doors hide just now. */
    HideCovers covers() {
        ClubHides h = hides();
        return h == null ? HideCovers.NONE : h.covers();
    }

    /** {@code p}'s curtain opens for {@code howLong} ticks ({@code null}: nothing). */
    void open(HidePlace p, int howLong) {
        ClubHides h = p == null ? null : hides();
        if (h != null) {
            h.open(p.key(), howLong);
        }
    }

    /**
     * {@code p} tapped {@code place}'s cloth or board and it is up now. A big person's eyes don't get under a table or into a
     * hole one block high, so whoever lifts it has bent down and looked: somebody hiding in there is found.
     */
    void lookedInto(Player p, HidePlace place, Box in) {
        HideRound r = round;
        if (r == null || !r.canFind(p.getUniqueId())) {
            return;
        }
        HideRound.Member there = inside(r, place, in, this::feet);
        if (there != null) {
            handle(r.find(there.id(), p.getUniqueId(), now()));
        }
    }

    /** Who hides in {@code place}, a hole one block high ({@code null}: nobody, or it is a place one sees into) (pure). */
    static HideRound.Member inside(HideRound r, HidePlace place, Box box, java.util.function.Function<HideRound.Member, WalkGrid.Point> feet) {
        for (HideRound.Member h : place.low() ? r.hidden() : List.<HideRound.Member>of()) {
            WalkGrid.Point at = feet.apply(h);
            if (at != null && place.holds(box, at.x(), at.y(), at.z())) {
                return h;
            }
        }
        return null;
    }

    /** Another place for a helper whose own a child has taken, dealt like the first. */
    HideNooks.Nook another(List<HideNooks.Nook> pool, java.util.Collection<HideNooks.Nook> taken) {
        SkillLevel level = round == null ? skill() : round.skill();
        return deck.next(HideNooks.dealt(pool, taken, level), taken, level, new java.util.Random(rng.nextLong()));
    }

    /** Whether {@code p}'s screen has the button that ends the looking. */
    public boolean mayCallOut(Player p) {
        return round != null && round.mayCallOut(p.getUniqueId(), now());
    }

    /**
     * What {@code id}'s hotbar has while the looking may be ended ({@link Clubhouse}'s kit): the horn for whoever looks, the
     * bell for whoever hides from a helper, {@code null} for nobody else. Either opens this game's screen with its one big button.
     */
    static Material callItem(GamesService games, UUID id) {
        if (!plays(games, id) || !(games.game(SPEC.id()) instanceof HideAndSeek h) || !h.round.mayCallOut(id, h.now())) {
            return null;
        }
        return h.round.hidesFromNpc(id) ? Material.BELL : Material.GOAT_HORN;
    }

    /**
     * The moment the looking may be ended: whoever may end it sees the horn (or the bell) float before them and hears it,
     * alone, once a round. It says nothing about where anybody is.
     */
    private void mayEndNow(HideRound r, long now) {
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() || shown.contains(m.id()) || !r.mayCallOut(m.id(), now) ? null : Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            shown.add(m.id());
            boolean hides = r.hidesFromNpc(m.id());
            show.picture(p, hides ? Material.BELL : Material.GOAT_HORN, hides ? Sound.BLOCK_NOTE_BLOCK_CHIME : Sound.ITEM_GOAT_HORN_SOUND_0,
                    1.5f, true);
            Clubhouse c = club();
            if (c != null) {
                c.kitAgain(p);
            }
        }
    }

    /** {@code p} taps "Come out, come out!": nobody is looked for any more, and everybody still hidden comes out. */
    public void callOut(Player p) {
        HideRound r = round;
        if (r == null || !r.mayCallOut(p.getUniqueId(), now())) {
            return;
        }
        boolean here = r.hidesFromNpc(p.getUniqueId());
        for (HideRound.Member m : r.members()) {
            Player to = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
            if (to != null) {
                to.closeInventory();
                to.sendMessage(Text.of(here ? HideText.HERE_I_AM : HideText.CALLED));
                to.playSound(to.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_0, 0.7f, 1.4f);
            }
        }
        handle(r.callOut(p.getUniqueId(), now()));
    }

    /** Where a member's feet are now: a player's, or an NPC helper's body's. */
    WalkGrid.Point feet(HideRound.Member m) {
        if (m.npc()) {
            return npcs.where(m.id());
        }
        Player p = Bukkit.getPlayer(m.id());
        return p == null ? null : new WalkGrid.Point(p.getX(), p.getY(), p.getZ());
    }

    /** A member's body's box (a player's own, scaled when small; an NPC's mannequin's). */
    BoundingBox boxOf(HideRound.Member m) {
        if (m.npc()) {
            Mannequin b = npcs.body(m.id());
            if (b != null) {
                return b.getBoundingBox();
            }
            WalkGrid.Point at = npcs.where(m.id());
            return at == null ? null : new BoundingBox(at.x() - 0.3, at.y(), at.z() - 0.3, at.x() + 0.3,
                    at.y() + 1.5, at.z() + 0.3);
        }
        Player p = Bukkit.getPlayer(m.id());
        return p == null ? null : p.getBoundingBox();
    }

    // ---- a tap ------------------------------------------------------------------------------------------------

    /** Whether {@code e} is the post, or a body in the round (a player's or an NPC helper's). */
    private boolean ours(Entity e) {
        if (e == null) {
            return false;
        }
        if (e instanceof Interaction && id().equals(WorldEntities.gameId(e))) {
            return true;
        }
        HideRound r = round;
        if (r == null || !r.playing()) {
            return false;
        }
        UUID target = e instanceof Player tp ? tp.getUniqueId() : npcs.npcOf(e);
        return target != null && r.in(target);
    }

    /**
     * A tap (either click) by {@code p} on {@code e}: the post opens the setup screen; a hider tapped by someone who may
     * find finds them. Returns whether it was ours (the click does nothing else).
     */
    private boolean tapped(Player p, Entity e) {
        if (p == null || !ours(e)) {
            return false;
        }
        long now = now();
        Long last = tapAt.get(p.getUniqueId());
        KitGuardListener.tappedEntity(p.getUniqueId()); // the held kit item doesn't act on it too
        if (last != null && now - last < TAP_MS) {
            return true;
        }
        tapAt.put(p.getUniqueId(), now);
        if (e instanceof Interaction) {
            Location at = e.getLocation().add(0, 1.2, 0);
            p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
            p.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, 0.4, 0.6, 0.4, 0.0);
            HideRound r = round;
            if (r != null && r.in(p.getUniqueId()) && r.phase() != HideRound.Phase.DONE
                    && !r.mayCallOut(p.getUniqueId(), now)) {
                return true; // in a round: the post just chimes, until its looker may call everybody out
            }
            postSays(p, townPost.tap != null && e.getUniqueId().equals(townPost.tap.getUniqueId()));
            games().open(p, id(), null);
            return true;
        }
        HideRound r = round;
        UUID target = e instanceof Player tp ? tp.getUniqueId() : npcs.npcOf(e);
        if (r != null && target != null && r.canFind(p.getUniqueId())) {
            handle(r.find(target, p.getUniqueId(), now));
        }
        return true;
    }

    /** The counting seeker stays where they are (free to look about): the session's own hold. */
    private void moved(PlayerMoveEvent e) {
        HideRound r = round;
        if (r != null && r.counting(e.getPlayer().getUniqueId())) {
            games().sessions().hold(e);
        }
    }

    // ---- what happened ----------------------------------------------------------------------------------------

    private void handle(List<HideRound.Event> events) {
        for (HideRound.Event ev : events) {
            switch (ev.kind()) {
                case SEEKING -> seeking();
                case FOUND -> found(ev.who(), ev.by());
                case NEW_SEEKER -> {
                    Player p = Bukkit.getPlayer(ev.who());
                    if (p != null) {
                        show.title(p, HideText.NEW_SEEKER, "", 0, 40, 10);
                        show.looksNow(p);
                    }
                }
                case ENDED -> ended();
                case DONE -> finish(true);
            }
        }
    }

    /** The count is over: eyes open, "Ready or not!". */
    private void seeking() {
        HideRound r = round;
        if (r == null) {
            return;
        }
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (p == null || m.role() == HideRound.Role.OUT) {
                continue;
            }
            show.unblind(p);
            boolean seeker = m.id().equals(r.seeker());
            show.title(p, HideText.READY, seeker ? HideText.GO_FIND : HideText.READY_SMALL, 0, 30, 10);
            p.playSound(p.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_0, 0.7f, 1.2f);
        }
    }

    /** {@code who} was found by {@code by}: hearts, a happy sound, a title each. */
    private void found(UUID who, UUID by) {
        HideRound r = round;
        World w = world();
        if (r == null || w == null) {
            return;
        }
        HideRound.Member h = r.member(who);
        HideRound.Member f = r.member(by);
        WalkGrid.Point at = h == null ? null : feet(h);
        if (at != null) {
            show.found(w, at.x(), at.y(), at.z());
        }
        if (at != null && covers().any()) {
            open(covers().behind(at), HideNpcs.FLUNG_TICKS); // the curtain flies open
        }
        if (h != null && h.npc()) {
            npcs.found(who);
        }
        Player hp = Bukkit.getPlayer(who);
        if (hp != null) {
            show.title(hp, HideText.FOUND_YOU, r.foundHelps() ? HideText.HELP_NOW : HideText.WATCH_NOW, 0, 40, 10);
            if (!r.foundHelps()) {
                homeAt.put(who, now() + HOME_AFTER_MS); // sits out: taken home to the dance floor in a moment
            }
            if (r.phase() == HideRound.Phase.SEEK) {
                picture(hp, r.foundHelps()); // what happens now, without a word
            }
        }
        Player fp = by == null ? null : Bukkit.getPlayer(by);
        if (fp != null && h != null) {
            show.title(fp, HideText.youFound(h.name()), "", 0, 30, 10);
        }
        String line = HideText.found(f == null ? "?" : f.name(), h == null ? "?" : h.name());
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
            if (p != null) {
                p.sendMessage(Text.of(line));
            }
        }
    }

    /** The round is over: everyone found (a cheer for the looker), or the hiders win (they glow where they hid). */
    private void ended() {
        HideRound r = round;
        World w = world();
        if (r == null) {
            return;
        }
        show.noPictures();
        boolean allFound = r.outcome() == HideRound.Outcome.ALL_FOUND;
        boolean timeUp = r.outcome() == HideRound.Outcome.TIME_UP;
        if (!allFound && !timeUp) {
            // too few left to play: nothing to cheer, so everything is put back at once
            for (HideRound.Member m : r.members()) {
                Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
                if (p != null) {
                    p.sendActionBar(Text.of(HideText.STOPPED));
                }
            }
            r.abandon(now());
            finish(true);
            return;
        }
        HideRound.Member seeker = r.member(r.seeker());
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            show.unblind(p);
            if (allFound) {
                show.title(p, HideText.ALL_FOUND, HideText.wellDone(seeker == null ? "" : seeker.name()), 0, 50, 15);
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.2f);
            } else if (r.satOut(m.id())) {
                // found: not one of the winners, so no winners' title or fireworks, just a gentle end
                show.title(p, HideText.ROUND_OVER, HideText.HIDERS_WIN_SMALL, 0, 50, 15);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.0f);
            } else if (timeUp) {
                show.title(p, HideText.HIDERS_WIN, HideText.HIDERS_WIN_SMALL, 0, 50, 15);
                p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.9f, 1.0f);
            } else {
                p.sendActionBar(Text.of(HideText.STOPPED));
            }
        }
        if (timeUp) {
            int ticksLong = (int) Math.min(Integer.MAX_VALUE, settings().endMs() / 50 + 20);
            for (HideRound.Member h : r.hidden()) {
                Player p = h.npc() ? null : Bukkit.getPlayer(h.id());
                if (p != null) {
                    show.glow(p, ticksLong);
                }
            }
            for (HideRound.Member h : r.hidden()) { // every curtain somebody is still behind flies open
                WalkGrid.Point at = covers().any() ? feet(h) : null;
                if (at != null) {
                    open(covers().behind(at), ticksLong);
                }
            }
            npcs.reveal();
        }
        if (allFound && w != null && seeker != null) {
            WalkGrid.Point at = feet(seeker);
            if (at != null) {
                show.everybodyFound(w, at.x(), at.y(), at.z());
            }
        }
        changed();
    }

    /**
     * The round is done: everything put back for everyone in it (the team, the blindness, the glow), the NPC helpers
     * home, and ({@code again}) the setup screen for everyone still here, so Play again is one tap.
     */
    private void finish(boolean again) {
        HideRound r = round;
        if (r == null) {
            return;
        }
        round = null;
        List<Player> back = new ArrayList<>();
        for (HideRound.Member m : r.members()) {
            if (m.npc()) {
                continue;
            }
            Player p = Bukkit.getPlayer(m.id());
            release(m.id(), p);
            if (again && p != null && m.role() != HideRound.Role.OUT && here(m.id())) {
                back.add(p);
            }
        }
        for (Map.Entry<UUID, String> e : npcKeys.entrySet()) {
            remember(e.getValue(), npcs.nook(e.getKey())); // where it ended up, if it sneaked off
        }
        npcKeys.clear();
        npcs.clear();
        lastGood.clear();
        homeAt.clear();
        atHome.clear();
        if (lobby != null) {
            for (Player p : back) {
                lobby.join(p.getUniqueId(), p.getName());
            }
            for (UUID id : lobby.players()) { // and whoever joined for this round meanwhile
                Player p = Bukkit.getPlayer(id);
                if (again && p != null && !back.contains(p) && here(id)) {
                    back.add(p);
                }
            }
        }
        changed();
        if (again && ctx.plugin() != null) {
            for (Player p : back) {
                new com.dierks.homecraft.gui.games.hideseek.HideSeekMenu(ctx.plugin(), this, p, null).ended().open(p);
            }
        }
    }

    /** The round (if any) ends now, nothing to celebrate (the game or the Clubhouse stopping). */
    void endNow(boolean tell) {
        HideRound r = round;
        if (r == null) {
            return;
        }
        r.abandon(now());
        if (tell) {
            for (HideRound.Member m : r.members()) {
                Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
                if (p != null) {
                    p.sendActionBar(Text.of(HideText.STOPPED));
                }
            }
        }
        finish(false);
    }

    /** Everything this game did to {@code id} undone: name, dot and map back, no blindness, no glow. */
    private void release(UUID id, Player p) {
        show.release(id, p);
        NoPush np = games().noPush();
        veil.show(id, p, team -> !NoPush.TEAM.equals(team) || (np != null && np.isOn(id)));
        veil.mapsBack(id);
        lastGood.remove(id);
        homeAt.remove(id);
        atHome.remove(id);
    }

    // ---- "you look now" and "you sit out", for someone who can't read ------------------------------------------

    /**
     * Show {@code p} what they do now as the setup screen's own picture, floating in front of them for a moment: the
     * spyglass with the looking's horn (you look too), or the chair with a soft note (you sit and watch).
     */
    private void picture(Player p, boolean looks) {
        Material m = Material.matchMaterial(com.dierks.homecraft.gui.games.hideseek.HideSeekLayout.foundPicture(looks));
        show.picture(p, m == null ? Material.SPYGLASS : m, looks ? Sound.ITEM_GOAT_HORN_SOUND_0 : Sound.BLOCK_NOTE_BLOCK_CHIME,
                looks ? 1.2f : 0.8f, false);
    }

    // ---- once a second ----------------------------------------------------------------------------------------

    private void second() {
        veil.second();
        drawPosts();
        if (lobby != null) {
            boolean dropped = false;
            for (UUID id : lobby.players()) {
                if (!here(id) && (round == null || !round.in(id))) {
                    dropped |= lobby.leave(id);
                }
            }
            if (lobby.empty() && round == null) {
                lobby = null;
            }
            if (dropped) {
                changed();
            }
        }
        HideRound r = round;
        if (r == null) {
            return;
        }
        long now = now();
        for (HideRound.Member m : r.members()) {
            if (m.role() == HideRound.Role.OUT) {
                continue;
            }
            boolean gone = m.npc() ? !npcs.present(m.id()) : !here(m.id());
            if (gone) {
                Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
                List<HideRound.Event> ev = r.leave(m.id(), now);
                if (!m.npc()) {
                    release(m.id(), p);
                }
                handle(ev);
                if (round != r) {
                    return;
                }
            }
        }
        switch (r.phase()) {
            case COUNT -> counting(r, now);
            case SEEK -> {
                seekingBar(r, now);
                mayEndNow(r, now);
            }
            case END -> sparkles(r);
            default -> {
            }
        }
        if (r.playing()) {
            for (HideRound.Member h : r.hidden()) {
                Player p = h.npc() ? null : Bukkit.getPlayer(h.id());
                if (p != null) {
                    show.noGlow(p);
                }
            }
        }
    }

    /** While counting: the looker's big number and a tick; the hiders' count on the action bar. */
    private void counting(HideRound r, long now) {
        int n = HideRules.shown(r.left(now));
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            boolean seeker = m.id().equals(r.seeker());
            if (seeker) {
                show.blind(p);
                show.title(p, "&e&l" + n, HideText.COUNTING, 0, 25, 0);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, n <= 3 ? 1.6f : 1.0f);
            } else {
                show.bar(p, HideText.hideBar(n));
                if (n <= 3) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, 1.6f);
                }
            }
        }
    }

    /** While looking: how many are still hiding and the time left, on everyone's action bar. */
    private void seekingBar(HideRound r, long now) {
        int[] faces = r.faces();
        String line = HideText.seekBar(faces[0], faces[1], HideRules.clock(r.left(now)));
        for (HideRound.Member m : r.members()) {
            Player p = m.npc() || m.role() == HideRound.Role.OUT ? null : Bukkit.getPlayer(m.id());
            if (p != null) {
                show.bar(p, line);
            }
        }
    }

    /** The hiders won: their spots sparkle. */
    private void sparkles(HideRound r) {
        World w = world();
        if (w == null || r.outcome() != HideRound.Outcome.TIME_UP) {
            return;
        }
        for (HideRound.Member h : r.hidden()) {
            WalkGrid.Point at = feet(h);
            if (at != null) {
                show.sparkles(w, at.x(), at.y(), at.z());
            }
        }
    }

    // ---- the start post ---------------------------------------------------------------------------------------

    /** A start post: its entities, where it stands, and what is tapped. */
    private static final class Post {
        final List<UUID> parts = new ArrayList<>();
        ClubhousePlanner.Place3 at;
        Interaction tap;
    }

    /** The posts stand while the Party Room does, and Mouse Town's while somebody is there. */
    private void drawPosts() {
        drawPost(housePost, box());
        Clubhouse c = club();
        ClubhouseSite town = box() == null || !c.townAwake() ? null : c.town();
        drawPost(townPost, town == null ? null : town.box());
    }

    /** One of them (made again where it changed or a chunk unloaded it). */
    private void drawPost(Post post, Box box) {
        World w = world();
        ClubhousePlanner.Place3 at = box == null ? null : HideSpots.post(box);
        if (at == null || w == null || !w.isChunkLoaded((int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4)) {
            removePost(post);
            return;
        }
        boolean whole = at.equals(post.at) && !post.parts.isEmpty();
        for (UUID id : post.parts) {
            Entity e = Bukkit.getEntity(id);
            whole &= e != null && e.isValid();
        }
        if (!whole) {
            removePost(post);
            makePost(post, w, at);
        }
        Location eye = new Location(w, at.x(), at.y() + EYE_UP, at.z());
        boolean near = false;
        for (Player p : w.getPlayers()) {
            near |= p.getLocation().distanceSquared(eye) < 100;
        }
        if (near) {
            w.spawnParticle(Particle.END_ROD, eye, 2, 0.3, 0.3, 0.3, 0.01);
        }
    }

    private void makePost(Post post, World w, ClubhousePlanner.Place3 at) {
        post.at = at;
        post.tap = w.spawn(new Location(w, at.x(), at.y(), at.z()), Interaction.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setInteractionWidth(1.0f);
            e.setInteractionHeight(2.0f);
            e.setResponsive(true);
        });
        post.parts.add(post.tap.getUniqueId());
        post.parts.add(w.spawn(new Location(w, at.x() - 0.4, at.y(), at.z() - 0.4), BlockDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setBlock(Material.PINK_SHULKER_BOX.createBlockData());
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.8f, 0.8f, 0.8f),
                    new Quaternionf()));
        }).getUniqueId());
        post.parts.add(w.spawn(new Location(w, at.x(), at.y() + EYE_UP, at.z()), ItemDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setItemStack(new ItemStack(Material.ENDER_EYE));
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.9f, 0.9f, 0.9f),
                    new Quaternionf()));
            e.setBrightness(new Display.Brightness(15, 15));
        }).getUniqueId());
        post.parts.add(w.spawn(new Location(w, at.x(), at.y() + LABEL_UP, at.z()), TextDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.5f, 0.5f, 0.5f),
                    new Quaternionf()));
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.text(Text.of(HideText.POST_LABEL));
        }).getUniqueId());
    }

    private void removePosts() {
        removePost(housePost);
        removePost(townPost);
    }

    private static void removePost(Post post) {
        for (UUID id : post.parts) {
            Entity e = Bukkit.getServer() == null ? null : Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
        post.parts.clear();
        post.at = null;
        post.tap = null;
    }

    /** Whether the post stands now (the status, the live check). */
    boolean postUp() {
        return housePost.tap != null && housePost.tap.isValid();
    }
}
