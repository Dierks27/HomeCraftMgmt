package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcCrowd;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import com.dierks.homecraft.games.world.KitGuardListener;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.storage.GenMetaDao;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The Snowball Fight in the Hub (0.62.0; the owner picked "a snowball fight in the Hub" for Christmas): soft snowballs,
 * points and no damage, made for a four-year-old who can't read and plays with a controller, fun for two (a grown-up and
 * a child), and playable alone with NPC helpers.
 *
 * <p><b>Where.</b> A snowy square in the Hub, drawn only with display entities (never a block, so nothing of the owner's
 * build is touched): a carpet of snow, six low snow forts and walls to crouch behind, snow piles, red and green flags,
 * and snow falling. It stands where an admin stood ({@code /hcm games snowball here}), else on the nearest flat open
 * ground near the Hub's arrival spot ({@link ArenaFinder}). A snowman with a sign at its edge starts a game; so does the
 * tile on the Games screen's Little ones and Together tabs (it takes a player to the Hub first). It is out in the
 * Christmas season ({@code season_from} to {@code season_to}) or when an admin forces it on, and every piece of it is
 * taken away when the season ends, it is forced off, the game or the Hub is switched off, or the server stops.
 *
 * <p><b>A round</b> ({@link SnowRound}): the setup screen is pictures ({@code SnowMenu}): everyone for themselves, or red
 * against green; 2, 3 or 5 minutes; up to three NPC helpers. Go: everyone is put on the square, a big 3, 2, 1, then
 * snowballs in hand (slot 1, a kit item of the Hub's visit: it never leaves the game). A click throws one (a short gap
 * between throws); one more comes every couple of seconds up to a stack. A little aim help sends a throw that was nearly
 * on someone to them, and a snowball that passes close enough counts. A hit is a point for the thrower (a ding), a puff
 * of snow and a pop on the target, who sparkles for a second (and can't be scored on again in that second). Nothing
 * slows anyone, hurts anyone, or pushes anyone. Big floating numbers over everyone, a scoreboard over the middle, the
 * time on a boss bar. Anyone who walks off the square is popped back on.
 *
 * <p><b>The end</b>: fireworks for the winners, a firework in front of everyone, and the prizes ({@link SnowRewards}):
 * a few tokens for everyone still in and a few more for the winners, under the daily cap. Then the setup screen opens
 * again for everyone, so Play again is one big green tap.
 *
 * <p><b>Always put back</b>: the snowballs leave every hand at the end, when a player leaves the Hub or the server, and
 * when the game, the Hub or the server stops (the Hub tells this game first, {@link #left(GamesService, UUID, Player)});
 * every flying snowball, the boss bar, the numbers and the NPC helpers go. A snowball from outside the game does
 * nothing to anyone in it, and one of the game's that leaves the square is gone.
 */
public final class SnowballFight implements Game, WorldNpcs.Host {

    public static final GameSpec<SnowballSettings> SPEC = new GameSpec<>(SnowballSettings.ID, GameKind.TRIAL,
            SnowballSettings.KEYS, SnowballSettings.defaults(), SnowballSettings::parse, SnowballFight::new, null);

    /** The kit item's action (a Hub kit item: the Hub hands it to this game). */
    public static final String KIT = "snowball";
    /** The kit slot the snowballs are in (the first: what a player holds after Go). */
    public static final int KIT_SLOT = 0;
    /** Where an admin's place is kept ({@code world,x,y,z}), and an admin's on/off. */
    static final String ARENA_KEY = "gen.snowball.arena";
    static final String FORCE_KEY = "gen.snowball.force";
    /** Two taps of the snowman closer than this are one. */
    static final long TAP_MS = 700;
    /** A snowball flies at most this long. */
    static final long SHOT_MS = 4_000;
    /** How near a helper's snowball must pass someone (blocks): their own box, near enough. */
    static final double NPC_REACH = 0.15;
    /** A failed look for a place is tried again after this long. */
    static final long FIND_AGAIN_MS = 120_000;
    /** ... and after this long when some of the ground near the arrival spot wasn't loaded yet. */
    static final long FIND_SOON_MS = 10_000;
    /** How far above or below the arrival spot the square's floor may be. */
    static final int FIND_UP_DOWN = 6;
    /** How far from the square someone must be to see the snow falling and the snowman sparkle. */
    static final double NEAR = 48;

    static final Refusal NOT_NOW = Refusal.of(Text.plain(SnowText.NOT_NOW));

    /** A snowball in the air: who threw it, when, and where it was a tick ago. */
    static final class Shot {
        final UUID thrower;
        final boolean npc;
        final long at;
        double x;
        double y;
        double z;

        Shot(UUID thrower, boolean npc, long at, Location from) {
            this.thrower = thrower;
            this.npc = npc;
            this.at = at;
            this.x = from.getX();
            this.y = from.getY();
            this.z = from.getZ();
        }
    }

    private final GameContext ctx;
    private final SnowNpcs npcs = new SnowNpcs(this);
    private final SnowballAdmin admin = new SnowballAdmin(this);
    private final SplittableRandom rng = new SplittableRandom();
    private SnowLobby lobby;
    /** The last level picked on the screen ({@code null}: none since the game started, so config's). */
    private SkillLevel lastSkill;
    private SnowRound round;
    private final Map<UUID, SnowAmmo> ammo = new HashMap<>();
    private final Map<UUID, Shot> shots = new LinkedHashMap<>();
    private final Map<UUID, double[]> lastGood = new HashMap<>();
    private final Map<UUID, Runnable> screens = new LinkedHashMap<>();
    /** Players on their way to the Hub from the tile: the setup screen opens when they arrive. */
    private final Set<UUID> pending = new HashSet<>();
    private final Map<UUID, Long> tapAt = new HashMap<>();
    private SnowSeason.Force force = SnowSeason.Force.AUTO;
    /** The admin's place ({@code world,x,y,z}), or {@code null}. */
    private String kept;
    /** The place found near the arrival spot ({@code world} and {@code x,y,z}), and when a look last failed. */
    private String foundWorld;
    private int[] found;
    private long findFailedAt;
    private long findAgainMs = FIND_SOON_MS;
    /** The square as drawn now, and its entities. */
    private SnowArena arena;
    private final List<UUID> parts = new ArrayList<>();
    /** The scoreboard over the middle, and each member's number over their head. */
    private UUID board;
    private final Map<UUID, UUID> numbers = new HashMap<>();
    private BossBar bar;
    private final Set<UUID> barShown = new HashSet<>();
    private int countShown = -1;
    private long ticks;
    private final Set<String> warned = new HashSet<>();

    public SnowballFight(GameContext ctx) {
        this.ctx = ctx;
    }

    public GamesService games() {
        return ctx.games();
    }

    long now() {
        return games().clock().nowMillis();
    }

    /** The live settings (read on every use). */
    public SnowballSettings settings() {
        return games().settings(SPEC);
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
        return SnowText.NAME;
    }

    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_SNOWBALL;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled();
    }

    /** Never today's featured game: it is a season's. */
    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> aliases() {
        return List.of("snowball_fight", "snowballs", "snow");
    }

    @Override
    public List<String> rules() {
        return SnowText.RULES;
    }

    @Override
    public ItemStack tile(Player viewer) {
        List<String> lore = new ArrayList<>();
        for (String line : rules()) {
            lore.add("&7" + line);
        }
        lore.add("&7In the Hub, at Christmas.");
        return Menus.icon(Material.SNOWBALL, MenuStyle.named("&b", SnowText.NAME, "in the Hub"),
                lore.toArray(new String[0]));
    }

    /** Its tiles, on Little ones and on Together, while it is out (the season, the Hub open). */
    @Override
    public List<GameTile> tiles(Player viewer) {
        if (!out()) {
            return List.of();
        }
        return List.of(new GameTile(Tab.LITTLE, tile(viewer), id(), 0), new GameTile(Tab.TOGETHER, tile(viewer), id(),
                1));
    }

    /**
     * The snowman's tap, a tile, or {@code /hcm play snowball}: the setup screen, in the Hub. From anywhere else it takes
     * the player to the Hub first, and the screen opens when they get there.
     */
    @Override
    public void open(Player player, Runnable back) {
        UUID id = player.getUniqueId();
        if (!season()) {
            games().tell(player, NOT_NOW);
            return;
        }
        Hub hub = Hub.running(games());
        if (hub == null || !Hub.offered(games())) {
            games().tell(player, NOT_NOW);
            return;
        }
        if (!hub.inside(player)) {
            pending.add(id);
            player.sendMessage(Text.of(SnowText.GOING));
            hub.visit(player);
            if (!hub.inside(player) && games().sessions().session(player) == null) {
                pending.remove(id); // refused (the Hub said why)
            }
            return;
        }
        pending.remove(id);
        if (lobby == null) {
            lobby = new SnowLobby(npcsWelcome(List.of(id)), skill());
        }
        if (lobby.empty() && (round == null || !round.in(id))) {
            lobby.join(id, player.getName());
            changed();
        }
        if (ctx.plugin() == null) {
            return; // the framework's own tests: no screens
        }
        new com.dierks.homecraft.gui.games.snow.SnowMenu(ctx.plugin(), this, player, back).open(player);
    }

    @Override
    public GameAdmin admin() {
        return admin;
    }

    @Override
    public WorldNpcs npcs() {
        return npcs;
    }

    @Override
    public void start() {
        stopAll(false);
        if (ctx.plugin() == null) {
            return;
        }
        WorldEntities.sweep(this); // anything a crash or a reload left
        try {
            GenMetaDao meta = new GenMetaDao(ctx.plugin().database());
            force = SnowSeason.Force.of(meta.get(FORCE_KEY));
            kept = meta.get(ARENA_KEY);
        } catch (SQLException | RuntimeException e) {
            force = SnowSeason.Force.AUTO;
            kept = null;
            games().logger().log(Level.WARNING, "Snowball Fight: could not read its place and switch", e);
        }
        warned.clear();
        GamesService g = games();
        g.on(this, ProjectileHitEvent.class, EventPriority.HIGH, false, this::projectileHit);
        g.on(this, io.papermc.paper.event.player.PrePlayerAttackEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (attacked(e.getPlayer(), e.getAttacked())) {
                e.setCancelled(true);
            }
        });
        g.on(this, PlayerInteractEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (isPost(e.getRightClicked())) {
                e.setCancelled(true);
                if (e.getHand() == EquipmentSlot.HAND) {
                    tapPost(e.getPlayer());
                }
            }
        });
        g.on(this, EntityDamageByEntityEvent.class, EventPriority.HIGH, false, e -> {
            if (id().equals(WorldEntities.gameId(e.getDamager())) || isPost(e.getEntity())) {
                e.setCancelled(true); // a snowball of the game's never hurts or pushes anyone
            }
        });
        g.every(this, 1, 1, this::tick);
        g.every(this, 20, 20, this::second);
    }

    @Override
    public void stop() {
        stopAll(true);
    }

    /** Everything taken away: the round ends now, the square comes down, the setup is forgotten. */
    private void stopAll(boolean tell) {
        endNow(tell);
        removeArena();
        lobby = null;
        lastSkill = null; // a reload starts on config's again
        screens.clear();
        pending.clear();
        tapAt.clear();
        npcs.clear();
    }

    @Override
    public void onQuit(Player player) {
        left(player.getUniqueId(), player);
    }

    @Override
    public List<String> statusLines() {
        List<String> out = new ArrayList<>();
        SnowballSettings s = settings();
        out.add("Snowball Fight: " + (season() ? "out" : "away") + " (season " + SnowSeason.windowText(s.from(),
                s.to()) + ", switch " + force.word() + ")");
        SnowArena a = arena;
        out.add(a != null ? "arena: drawn at " + a.world() + " " + Math.round(a.x()) + "," + Math.round(a.y()) + ","
                + Math.round(a.z()) + " (" + parts.size() + " pieces)" : "arena: not drawn - " + whyNoArena());
        out.add("place: " + (kept != null ? "an admin's (" + kept + ")" : found != null
                ? "found near the arrival spot" : "none yet (it looks near the arrival spot while someone is there)"));
        SnowRound r = round;
        out.add(r == null ? "round: none" + (lobby == null ? "" : " (the setup: " + lobby.skill().id() + " helpers)")
                : "round: " + r.phase().name().toLowerCase(java.util.Locale.ROOT) + ", "
                + r.members().size() + " in, " + SnowText.clock(r.left(now())) + " left");
        if (r != null) {
            List<String> scores = new ArrayList<>();
            for (SnowRound.Member m : r.members()) {
                scores.add(Text.plain(m.name()) + " " + r.score(m.id()) + " (hit " + r.hitsTaken(m.id()) + ")");
            }
            out.add("scores: " + String.join(", ", scores) + "; snowballs in the air: " + shots.size());
        }
        out.add(npcs.statusLine());
        return out;
    }

    // ---- the Hub's calls ----------------------------------------------------------------------------------------

    /** The running Snowball Fight, or {@code null}. */
    public static SnowballFight running(GamesService games) {
        if (games == null) {
            return null;
        }
        Game g = games.game(SPEC.id());
        return g instanceof SnowballFight s && games.enabled(s) ? s : null;
    }

    /** A Hub visitor used the snowballs (the Hub's kit item): a throw, inside this game's guard. */
    public static void thrown(GamesService games, Player p) {
        SnowballFight s = running(games);
        if (s == null) {
            try {
                KitItems.clear(p.getInventory(), KIT_SLOT); // a stray from a game that is off
            } catch (RuntimeException | LinkageError ignored) {
                // nothing to clear
            }
            return;
        }
        games.guard(s, () -> s.throwFor(p));
    }

    /** Someone left the Hub (any way) or the server: out of the setup and the round, their snowballs gone. */
    public static void left(GamesService games, UUID id, Player p) {
        try {
            SnowballFight s = running(games);
            if (s != null) {
                games.guard(s, () -> s.left(id, p));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the Hub's own going out never stops for this game
        }
    }

    /** Someone arrived in the Hub: the setup screen opens if they came for it. */
    public static void arrived(GamesService games, Player p) {
        try {
            SnowballFight s = running(games);
            if (s != null && s.pending.remove(p.getUniqueId())) {
                games.later(s, 15, () -> {
                    Hub hub = Hub.running(games);
                    if (p.isOnline() && hub != null && hub.inside(p)) {
                        s.open(p, null);
                    }
                });
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the screen is a convenience
        }
    }

    void left(UUID id, Player p) {
        if (id == null) {
            return;
        }
        pending.remove(id);
        if (lobby != null && lobby.leave(id)) {
            if (lobby.empty() && round == null) {
                lobby = null;
            }
            changed();
        }
        SnowRound r = round;
        if (r != null && r.member(id) != null) {
            takeSnowballs(id, p);
            hideBar(id, p);
            removeNumber(id);
            lastGood.remove(id);
            handle(r.leave(id, now()));
            changed();
        }
        screens.remove(id);
        tapAt.remove(id);
    }

    // ---- the season and the place -------------------------------------------------------------------------------

    /** Whether it is the season (or an admin's on), whatever the Hub says. */
    public boolean season() {
        SnowballSettings s = settings();
        return SnowSeason.open(games().clock().today(), s.from(), s.to(), force);
    }

    /** Whether it can be played now: the season, and the Hub open. */
    public boolean out() {
        return season() && Hub.offered(games());
    }

    public SnowSeason.Force force() {
        return force;
    }

    /** The square as drawn now, or {@code null}. */
    public SnowArena arena() {
        return arena;
    }

    World world() {
        SnowArena a = arena;
        return a == null ? null : Bukkit.getWorld(a.world());
    }

    private String whyNoArena() {
        if (!season()) {
            return "not the season (" + SnowSeason.windowText(settings().from(), settings().to()) + ")";
        }
        if (!Hub.offered(games())) {
            return "the Hub isn't open (/hcm games hub status)";
        }
        if (kept == null && found == null) {
            return "no flat open place found near the arrival spot yet - stand on one and use /hcm games snowball here";
        }
        return "nobody near it (its chunks aren't loaded)";
    }

    /** Where the square goes now: the admin's place, else the one found near the arrival spot; or {@code null}. */
    private SnowArena place() {
        Location arrival = Hub.arrivalOf(games());
        if (arrival == null || arrival.getWorld() == null) {
            return null;
        }
        World w = arrival.getWorld();
        int r = settings().arenaSize();
        double[] at = SnowArena.spot(kept);
        if (at != null && w.getName().equalsIgnoreCase(SnowArena.spotWorld(kept))) {
            return new SnowArena(w.getName(), at[0], at[1], at[2], r);
        }
        if (found != null && w.getName().equalsIgnoreCase(foundWorld) && foundFor == r) {
            return new SnowArena(w.getName(), found[0] + 0.5, found[1], found[2] + 0.5, found[3]);
        }
        long now = now();
        if (now - findFailedAt < findAgainMs || Hub.visitors(games()).isEmpty()
                || !w.isChunkLoaded(arrival.getBlockX() >> 4, arrival.getBlockZ() >> 4)) {
            return null; // looked only while someone is in the Hub (its chunks are loaded then)
        }
        boolean[] unloaded = {false};
        int[] f = ArenaFinder.findAny((x, z) -> {
            if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                unloaded[0] = true;
                return ArenaFinder.Ground.NONE;
            }
            return floor(w, x, z, arrival.getBlockY());
        }, arrival.getBlockX(), arrival.getBlockY(), arrival.getBlockZ(), r, SnowballSettings.SIZE_MIN, FIND_UP_DOWN);
        if (f == null) {
            findFailedAt = now;
            // ground not loaded yet (someone just arrived): soon again; else only now and then (a look costs)
            findAgainMs = unloaded[0] ? FIND_SOON_MS : FIND_AGAIN_MS;
            if (warned.add("nofind")) {
                games().logger().info("Snowball Fight: no flat open place near the Hub's arrival spot yet - stand on"
                        + " one and use /hcm games snowball here.");
            }
            return null;
        }
        found = f;
        foundWorld = w.getName();
        foundFor = r;
        games().logger().info("Snowball Fight: its snowy place is at " + f[0] + "," + f[1] + "," + f[2] + " in "
                + w.getName() + " (" + f[3] + " blocks each way" + (f[3] < r ? ": the most room there is near the"
                + " arrival spot" : "") + ").");
        return new SnowArena(w.getName(), f[0] + 0.5, f[1], f[2] + 0.5, f[3]);
    }

    private int foundFor;

    /**
     * Where feet would stand in column {@code (x, z)} near height {@code near}: the highest spot within
     * {@link #FIND_UP_DOWN} with a solid floor (no water, no lava) and three blocks of air over it; or none. Never in a
     * chunk that isn't loaded.
     */
    private static int floor(World w, int x, int z, int near) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            return ArenaFinder.Ground.NONE;
        }
        for (int y = near + FIND_UP_DOWN; y >= near - FIND_UP_DOWN; y--) {
            if (y - 1 <= w.getMinHeight() || y + 2 >= w.getMaxHeight()) {
                continue;
            }
            Block below = w.getBlockAt(x, y - 1, z);
            if (!below.getType().isSolid() || below.isLiquid() || below.getType() == Material.MAGMA_BLOCK) {
                continue;
            }
            if (open(w.getBlockAt(x, y, z)) && open(w.getBlockAt(x, y + 1, z)) && open(w.getBlockAt(x, y + 2, z))) {
                return y;
            }
        }
        return ArenaFinder.Ground.NONE;
    }

    private static boolean open(Block b) {
        return b.getType().isAir() || (b.isPassable() && !b.isLiquid() && !b.getType().isSolid());
    }

    /** The admin's {@code here}: the square goes where they stand (in the Hub's world). */
    String setPlace(Player p) {
        Location arrival = Hub.arrivalOf(games());
        if (arrival == null || arrival.getWorld() == null) {
            return "&cThe Hub isn't open (/hcm games hub status says why).";
        }
        if (!p.getWorld().equals(arrival.getWorld())) {
            return "&cStand in the Hub's world (" + arrival.getWorld().getName() + ") first.";
        }
        Location l = p.getLocation();
        String text = p.getWorld().getName() + "," + (l.getBlockX() + 0.5) + "," + l.getY() + "," + (l.getBlockZ()
                + 0.5);
        try {
            new GenMetaDao(ctx.plugin().database()).set(ARENA_KEY, text);
        } catch (SQLException e) {
            return "&cThat can't be saved to the database right now.";
        }
        kept = text;
        rebuild();
        return "&aThe snowy square is drawn around where you stand (" + settings().arenaSize() + " blocks each way)."
                + (round != null ? " &7(after this round)" : "");
    }

    /** The admin's {@code here clear}: back to a place found near the arrival spot. */
    String clearPlace() {
        try {
            new GenMetaDao(ctx.plugin().database()).delete(ARENA_KEY);
        } catch (SQLException e) {
            return "&cThat can't be saved to the database right now.";
        }
        kept = null;
        rebuild();
        return "&aThe snowy square goes on flat ground near the Hub's arrival spot again.";
    }

    /** The admin's {@code on}, {@code off} or {@code auto}. */
    String setForce(SnowSeason.Force f) {
        try {
            new GenMetaDao(ctx.plugin().database()).set(FORCE_KEY, f.word());
        } catch (SQLException e) {
            return "&cThat can't be saved to the database right now.";
        }
        force = f;
        if (!season()) {
            endNow(true);
            removeArena();
        }
        return switch (f) {
            case ON -> "&aThe Snowball Fight is out now, whatever the date.";
            case OFF -> "&eThe Snowball Fight is away now, whatever the date: its square is taken down.";
            case AUTO -> "&aThe Snowball Fight follows its season again (" + SnowSeason.windowText(settings().from(),
                    settings().to()) + ")" + (season() ? ": out now." : ": away now.");
        };
    }

    /** Take the square down and look for its place again (drawn again within a second, if it can be). */
    void rebuild() {
        if (round == null) {
            removeArena();
        }
        found = null;
        findFailedAt = 0;
    }

    // ---- the square ---------------------------------------------------------------------------------------------

    /** Once a second: the square stands while it is out and someone is near, and comes down otherwise. */
    private void keepArena() {
        if (!out()) {
            if (round != null) {
                endNow(true);
            }
            removeArena();
            if (lobby != null) {
                lobby = null;
                changed();
            }
            return;
        }
        SnowArena want = arena != null && round != null ? arena : place(); // a round keeps its square
        if (want == null) {
            removeArena();
            return;
        }
        World w = Bukkit.getWorld(want.world());
        if (w == null || !loaded(w, want)) {
            forgetArena(); // its chunks unloaded, and its pieces with them (never saved)
            return;
        }
        if (!want.equals(arena) || !whole()) {
            removeArena();
            build(w, want);
        }
    }

    /** Whether every chunk under the square and its snowman is loaded. */
    private static boolean loaded(World w, SnowArena a) {
        int pad = a.r() + 4;
        for (int cx = ((int) Math.floor(a.x()) - pad) >> 4; cx <= ((int) Math.floor(a.x()) + pad) >> 4; cx++) {
            for (int cz = ((int) Math.floor(a.z()) - pad) >> 4; cz <= ((int) Math.floor(a.z()) + pad) >> 4; cz++) {
                if (!w.isChunkLoaded(cx, cz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean whole() {
        if (parts.isEmpty()) {
            return false;
        }
        for (UUID id : parts) {
            Entity e = Bukkit.getEntity(id);
            if (e == null || !e.isValid()) {
                return false;
            }
        }
        return true;
    }

    /** Whether the square is drawn now (the admin's status, the live check). */
    boolean drawn() {
        return arena != null && whole();
    }

    /** The square's pieces are gone with their chunk: forget them (drawn again when someone comes back). */
    private void forgetArena() {
        if (round == null) {
            arena = null;
        }
        parts.clear();
    }

    /** Every piece of the square comes down. */
    void removeArena() {
        for (UUID id : parts) {
            Entity e = Bukkit.getServer() == null ? null : Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
        parts.clear();
        arena = null;
    }

    private void build(World w, SnowArena a) {
        arena = a;
        // a carpet of snow, a tile at a time, each on its own floor
        double side = 2 * a.r() + 1;
        int n = (int) Math.ceil(side / 3.0);
        double tile = side / n;
        double x0 = a.x() - a.r() - 0.5;
        double z0 = a.z() - a.r() - 0.5;
        BlockData snow = Material.SNOW.createBlockData();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double tx = x0 + i * tile;
                double tz = z0 + j * tile;
                double fy = floorTop(w, tx + tile / 2, a.y(), tz + tile / 2);
                if (Double.isNaN(fy)) {
                    continue; // a hole or a step: no snow there
                }
                block(w, tx, fy + 0.002, tz, snow, (float) tile, 1f, (float) tile, 0f);
            }
        }
        BlockData snowBlock = Material.SNOW_BLOCK.createBlockData();
        for (SnowArena.Piece p : a.pieces()) {
            SnowArena.Box b = p.box();
            if (p.kind() == SnowArena.Kind.FORT) {
                block(w, b.minX(), b.minY(), b.minZ(), snowBlock, (float) b.sizeX(), (float) b.sizeY(),
                        (float) b.sizeZ(), 0f);
                // a few lumps along the top
                boolean alongZ = b.sizeZ() > b.sizeX();
                for (int k = 0; k < 3; k++) {
                    double f = (k + 0.5) / 3.0;
                    double lx = alongZ ? b.minX() + 0.1 : b.minX() + f * b.sizeX() - 0.3;
                    double lz = alongZ ? b.minZ() + f * b.sizeZ() - 0.3 : b.minZ() + 0.1;
                    block(w, lx, b.maxY(), lz, snowBlock, alongZ ? (float) b.sizeX() - 0.2f : 0.6f, 0.3f,
                            alongZ ? 0.6f : (float) b.sizeZ() - 0.2f, 0f);
                }
            } else {
                double cx = (b.minX() + b.maxX()) / 2;
                double cz = (b.minZ() + b.maxZ()) / 2;
                block(w, cx - 0.7, b.minY(), cz - 0.7, snowBlock, 1.4f, 0.45f, 1.4f, 0f);
                block(w, cx - 0.45, b.minY() + 0.45, cz - 0.45, snowBlock, 0.9f, 0.3f, 0.9f, 0f);
            }
        }
        // red's flag on the west, green's on the east
        flag(w, a.x() - a.r() - 0.2, a.y(), a.z(), Material.RED_BANNER, -90f);
        flag(w, a.x() + a.r() + 0.2, a.y(), a.z(), Material.LIME_BANNER, 90f);
        snowman(w, a);
    }

    /** The top of the floor under {@code (x, z)} within a block of {@code y}, or NaN for none (a hole, a step). */
    private static double floorTop(World w, double x, double y, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        for (int by = (int) Math.floor(y) + 1; by >= (int) Math.floor(y) - 2; by--) {
            Block b = w.getBlockAt(bx, by, bz);
            if (!b.isPassable() && !b.isLiquid()) {
                double top = by + b.getBoundingBox().getHeight();
                return Math.abs(top - y) <= 1.0 ? top : Double.NaN;
            }
        }
        return Double.NaN;
    }

    /**
     * The top of the square's snow at a place, for somebody who wants to lie in it (a snow angel); NaN where there is none:
     * off the square, in a hole, at a fort or a pile, or while it isn't drawn.
     */
    public double snowTop(World w, double x, double z) {
        SnowArena a = arena;
        if (a == null || !a.world().equals(w.getName()) || !a.inside(x, z, -0.2)) {
            return Double.NaN;
        }
        for (SnowArena.Piece p : a.pieces()) {
            if (p.box().grow(0.15).contains(x, p.box().minY(), z)) {
                return Double.NaN;
            }
        }
        // as build() lays it: a tile lies on the floor under its middle
        double side = 2 * a.r() + 1;
        double tile = side / (int) Math.ceil(side / 3.0);
        double x0 = a.x() - a.r() - 0.5;
        double z0 = a.z() - a.r() - 0.5;
        double fy = floorTop(w, x0 + (Math.floor((x - x0) / tile) + 0.5) * tile, a.y(),
                z0 + (Math.floor((z - z0) / tile) + 0.5) * tile);
        return Double.isNaN(fy) ? Double.NaN : fy + 0.002 + 0.125;
    }

    private BlockDisplay block(World w, double x, double y, double z, BlockData data, float sx, float sy, float sz,
                               float yaw) {
        BlockDisplay d = w.spawn(new Location(w, x, y, z, yaw, 0f), BlockDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setBlock(data);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(sx, sy, sz),
                    new Quaternionf()));
            e.setViewRange(1.5f);
        });
        parts.add(d.getUniqueId());
        return d;
    }

    private void flag(World w, double x, double y, double z, Material banner, float yaw) {
        ItemDisplay d = w.spawn(new Location(w, x, y + 1.4, z, yaw, 0f), ItemDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setItemStack(new ItemStack(banner));
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f, 1.6f, 1.6f),
                    new Quaternionf()));
        });
        parts.add(d.getUniqueId());
    }

    /** The start: a snowman with a sign over it, just off the square toward the arrival spot. Tap it to play. */
    private void snowman(World w, SnowArena a) {
        Location arrival = Hub.arrivalOf(games());
        SnowArena.Spot s = arrival == null ? a.snowman(a.x() - 100, a.z()) : a.snowman(arrival.getX(), arrival.getZ());
        double y = Double.isNaN(floorTop(w, s.x(), a.y(), s.z())) ? a.y() : floorTop(w, s.x(), a.y(), s.z());
        BlockData snowBlock = Material.SNOW_BLOCK.createBlockData();
        centred(w, s.x(), y, s.z(), s.yaw(), snowBlock, 0.95f, 0f);
        centred(w, s.x(), y, s.z(), s.yaw(), snowBlock, 0.7f, 0.95f);
        BlockData head = Material.CARVED_PUMPKIN.createBlockData();
        if (head instanceof Directional dir) {
            dir.setFacing(BlockFace.SOUTH);
        }
        centred(w, s.x(), y, s.z(), s.yaw(), head, 0.55f, 1.65f);
        Interaction tap = w.spawn(new Location(w, s.x(), y, s.z()), Interaction.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setInteractionWidth(1.3f);
            e.setInteractionHeight(2.3f);
            e.setResponsive(true);
        });
        parts.add(tap.getUniqueId());
        TextDisplay label = w.spawn(new Location(w, s.x(), y + 2.7, s.z()), TextDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.7f, 0.7f, 0.7f),
                    new Quaternionf()));
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(110, 0, 40, 80));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.text(Text.of(SnowText.POST_LABEL));
        });
        parts.add(label.getUniqueId());
        ItemDisplay ball = w.spawn(new Location(w, s.x(), y + 3.4, s.z()), ItemDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setItemStack(new ItemStack(Material.SNOWBALL));
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.8f, 0.8f, 0.8f),
                    new Quaternionf()));
            e.setBrightness(new Display.Brightness(15, 15));
        });
        parts.add(ball.getUniqueId());
    }

    /** A block of size {@code s} standing centred on {@code (x, z)}, {@code up} over the floor, turned to {@code yaw}. */
    private void centred(World w, double x, double y, double z, float yaw, BlockData data, float s, float up) {
        BlockDisplay d = w.spawn(new Location(w, x, y, z, yaw, 0f), BlockDisplay.class, e -> {
            WorldEntities.tag(e, this, null);
            e.setBlock(data);
            e.setTransformation(new Transformation(new Vector3f(-s / 2, up, -s / 2), new Quaternionf(),
                    new Vector3f(s, s, s), new Quaternionf()));
        });
        parts.add(d.getUniqueId());
    }

    /** Whether {@code e} is the snowman's tap. */
    private boolean isPost(Entity e) {
        return e instanceof Interaction && id().equals(WorldEntities.gameId(e)) && parts.contains(e.getUniqueId());
    }

    /** Snow falling over the square and a sparkle on the snowman, while someone is near enough to see it. */
    private void decorate() {
        SnowArena a = arena;
        World w = world();
        if (a == null || w == null || parts.isEmpty()) {
            return;
        }
        boolean near = false;
        Location mid = new Location(w, a.x(), a.y(), a.z());
        for (Player p : w.getPlayers()) {
            near |= p.getLocation().distanceSquared(mid) < NEAR * NEAR;
        }
        if (!near) {
            return;
        }
        if (settings().snowfall()) {
            for (int i = 0; i < 30; i++) {
                double x = a.x() + rng.nextDouble(-a.r() - 1.5, a.r() + 1.5);
                double z = a.z() + rng.nextDouble(-a.r() - 1.5, a.r() + 1.5);
                w.spawnParticle(Particle.SNOWFLAKE, x, a.y() + 5 + rng.nextDouble(3), z, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }
        for (UUID id : parts) {
            Entity e = Bukkit.getEntity(id);
            if (e instanceof Interaction) {
                w.spawnParticle(Particle.END_ROD, e.getLocation().add(0, 2.0, 0), 2, 0.4, 0.4, 0.4, 0.01);
                break;
            }
        }
    }

    // ---- taps ---------------------------------------------------------------------------------------------------

    /** The snowman tapped: the setup screen (in a round, it just chimes). */
    private void tapPost(Player p) {
        long now = now();
        Long last = tapAt.get(p.getUniqueId());
        KitGuardListener.tappedEntity(p.getUniqueId());
        if (last != null && now - last < TAP_MS) {
            return;
        }
        tapAt.put(p.getUniqueId(), now);
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
        SnowRound r = round;
        if (r != null && r.in(p.getUniqueId()) && r.phase() != SnowRound.Phase.DONE) {
            return;
        }
        games().open(p, id(), null);
    }

    /**
     * A left click on something: the snowman opens the setup; with snowballs in hand, a click on someone in the round
     * (close enough that the client sends a hit, not a throw) throws one at them. Returns whether it was ours.
     */
    private boolean attacked(Player p, Entity e) {
        if (isPost(e)) {
            tapPost(p);
            return true;
        }
        SnowRound r = round;
        if (r == null || !r.in(p.getUniqueId())) {
            return false;
        }
        UUID target = memberOf(e);
        if (target == null) {
            return false;
        }
        if (KIT.equals(KitItems.action(p.getInventory().getItemInMainHand()))) {
            throwFor(p);
        }
        return true; // no one in a snowball fight is ever hit with a hand
    }

    /** The round member {@code e} is (a player, or an NPC helper's body), or {@code null}. */
    UUID memberOf(Entity e) {
        SnowRound r = round;
        if (e == null || r == null) {
            return null;
        }
        UUID id = e instanceof Player p ? p.getUniqueId() : npcs.npcOf(e);
        return id != null && r.in(id) ? id : null;
    }

    // ---- the setup (the screen's calls) -------------------------------------------------------------------------

    public SnowLobby lobby() {
        return lobby;
    }

    public SnowRound round() {
        return round;
    }

    /** The most NPC helpers in a round. */
    public int maxHelpers() {
        return Math.min(settings().maxHelpers(), NpcCrowd.MAX_IN_GAME);
    }

    /** Whether NPC helpers may play with {@code players}: the NPC players are on and every one of them wants NPCs. */
    public boolean npcsWelcome(List<UUID> players) {
        CpuPlayers c = CpuPlayers.of(games());
        return c != null && !players.isEmpty() && NpcCrowd.welcome(players, c::wants);
    }

    public boolean npcsWelcome() {
        return lobby != null && npcsWelcome(lobby.players());
    }

    /** {@code p} taps Join. */
    public void join(Player p) {
        if (lobby == null) {
            lobby = new SnowLobby(npcsWelcome(List.of(p.getUniqueId())), skill());
        }
        if (lobby.join(p.getUniqueId(), p.getName())) {
            chime(p, 1.4f);
            changed();
        }
    }

    /** {@code p} taps their own picture: out of the setup. */
    public void unjoin(Player p) {
        if (lobby != null && lobby.leave(p.getUniqueId())) {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
            changed();
        }
    }

    public void mode(Player p, Mode m) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.mode(m);
            chime(p, 1.2f);
            changed();
        }
    }

    public void team(Player p, Team t) {
        if (lobby != null && lobby.team(p.getUniqueId(), t)) {
            chime(p, t == Team.RED ? 1.0f : 1.5f);
            changed();
        }
    }

    public void minutes(Player p, int m) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.minutes(m);
            chime(p, 0.8f + 0.1f * m);
            changed();
        }
    }

    /**
     * How clever the NPC helpers are now (0.68.0): the setup's choice; with no setup the last one picked (so everyone
     * leaving and coming back finds it as it was), and config's until someone picks.
     */
    public SkillLevel skill() {
        return lobby != null ? lobby.skill() : lastSkill != null ? lastSkill : settings().skill();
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

    public void helpers(Player p, int n) {
        if (lobby != null && lobby.in(p.getUniqueId())) {
            lobby.helpers(n, maxHelpers());
            chime(p, 1.0f + 0.15f * lobby.helpers());
            changed();
        }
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
    public static String whyText(SnowLobby.Why why) {
        return switch (why) {
            case NOBODY -> "&7Tap Join first.";
            case NEED_TWO -> "&7Add a helper, or ask someone to join.";
            case NEED_OTHER_SIDE -> "&7Someone needs to be on the other side: add a helper.";
        };
    }

    /** Whether {@code id} is a Hub visitor who can play now (online, in the Hub, not watching). */
    private boolean here(UUID id) {
        Player p = Bukkit.getPlayer(id);
        Hub hub = Hub.running(games());
        return p != null && p.isOnline() && hub != null && hub.inside(p) && p.getGameMode() != GameMode.SPECTATOR;
    }

    /**
     * {@code p} taps Go: the round starts now (everyone on the square, the helpers picked). False when it can't (they
     * hear the refused sound and read why).
     */
    public boolean go(Player p) {
        SnowArena a = arena;
        World w = world();
        if (!out() || a == null || w == null || (round != null && round.phase() != SnowRound.Phase.DONE)) {
            refuse(p, a == null ? SnowText.NO_ARENA : null);
            return false;
        }
        if (lobby == null || !lobby.in(p.getUniqueId())) {
            join(p);
        }
        for (UUID id : lobby.players()) {
            if (!here(id)) {
                lobby.leave(id); // gone meanwhile
            }
        }
        CpuPlayers cpu = npcsWelcome(lobby.players()) ? CpuPlayers.of(games()) : null;
        SnowLobby.Plan plan = lobby.plan(cpu != null, maxHelpers());
        if (plan.why() != null) {
            refuse(p, whyText(plan.why()));
            changed();
            return false;
        }
        // the helpers: claimed now, so no other game takes them while they play here
        Map<CpuPlayer, Team> helpers = new LinkedHashMap<>();
        if (cpu != null && !plan.helpers().isEmpty()) {
            List<CpuPlayer> picked = NpcCrowd.pick(cpu.roster(), new HashSet<>(cpu.busy()), plan.helpers().size(),
                    cpu.rng());
            int i = 0;
            for (CpuPlayer n : picked) {
                if (i < plan.helpers().size() && cpu.claim(n, SnowNpcs.WHERE)) {
                    helpers.put(n, plan.helpers().get(i++));
                }
            }
        }
        List<SnowRound.Member> members = new ArrayList<>();
        for (SnowLobby.Entry e : plan.players()) {
            members.add(new SnowRound.Member(e.id(), e.name(), false, e.team()));
        }
        for (Map.Entry<CpuPlayer, Team> h : helpers.entrySet()) {
            members.add(new SnowRound.Member(h.getKey().id(), CpuRoster.tagged(cpu.name(h.getKey())), true,
                    h.getValue()));
        }
        Mode mode = lobby.mode();
        if (!startable(mode, members)) {
            for (CpuPlayer n : helpers.keySet()) {
                cpu.release(n, SnowNpcs.WHERE);
            }
            refuse(p, "&7The helpers are busy right now.");
            return false;
        }
        SnowballSettings s = settings();
        long now = now();
        SnowRound r = new SnowRound(mode, members, now, lobby.minutes() * 60_000L, s.endMs());
        round = r;
        countShown = -1;
        ammo.clear();
        lastGood.clear();
        clearShots();
        // everyone on the square, each in their own spot, facing the middle
        Map<Team, Integer> next = new HashMap<>();
        Map<Team, Integer> sizes = new HashMap<>();
        for (SnowRound.Member m : r.members()) {
            sizes.merge(key(m), 1, Integer::sum);
        }
        Map<UUID, SnowArena.Spot> starts = new LinkedHashMap<>();
        int everyoneIndex = 0;
        for (SnowRound.Member m : r.members()) {
            SnowArena.Spot at = mode == Mode.TEAMS
                    ? a.start(mode, m.team(), next.merge(key(m), 1, Integer::sum) - 1, sizes.get(key(m)))
                    : a.start(mode, null, everyoneIndex++, r.members().size());
            starts.put(m.id(), at);
        }
        for (SnowRound.Member m : r.members()) {
            Player mp = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (mp == null) {
                continue;
            }
            SnowArena.Spot at = starts.get(m.id());
            mp.closeInventory();
            games().sessions().teleport(mp, new Location(w, at.x(), at.y() + 0.05, at.z(), at.yaw(), 0f));
            lastGood.put(m.id(), new double[] {at.x(), at.y() + 0.05, at.z()});
            mp.getInventory().setHeldItemSlot(KIT_SLOT);
            mp.sendMessage(Text.of(mode == Mode.TEAMS ? "&fYou're on " + SnowText.team(m.team()) + "&f!"
                    : "&fEveryone for themselves!"));
            mp.playSound(mp.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.2f);
        }
        if (!helpers.isEmpty()) {
            Map<UUID, SnowArena.Spot> npcStarts = new LinkedHashMap<>();
            for (CpuPlayer n : helpers.keySet()) {
                npcStarts.put(n.id(), starts.get(n.id()));
            }
            npcs.begin(r, cpu, new ArrayList<>(helpers.keySet()), npcStarts, lobby.skill());
        }
        lobby.helpers(lobby.helpers(), maxHelpers());
        showBar(r);
        drawBoard(r);
        changed();
        return true;
    }

    private static Team key(SnowRound.Member m) {
        return m.team() == null ? Team.RED : m.team();
    }

    /** Whether a round of {@code members} can be played (two at least; someone on each side). */
    static boolean startable(Mode mode, List<SnowRound.Member> members) {
        if (members.size() < 2) {
            return false;
        }
        if (mode != Mode.TEAMS) {
            return true;
        }
        boolean red = false;
        boolean green = false;
        for (SnowRound.Member m : members) {
            red |= m.team() == Team.RED;
            green |= m.team() == Team.GREEN;
        }
        return red && green;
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

    // ---- throwing -----------------------------------------------------------------------------------------------

    /** {@code p} used their snowballs: one flies, if they have one and the throwing is on. */
    void throwFor(Player p) {
        SnowRound r = round;
        UUID id = p.getUniqueId();
        if (r == null || !r.in(id)) {
            takeSnowballs(id, p); // not in a round: a snowball here is a stray
            return;
        }
        if (!r.canThrow(id)) {
            return; // the countdown or the celebration
        }
        SnowAmmo am = ammo.get(id);
        long now = now();
        if (am == null) {
            return;
        }
        if (!am.take(now)) {
            if (am.count() == 0) {
                p.sendActionBar(Text.of(SnowText.NO_SNOW));
            }
            return;
        }
        showSnowballs(p, am.count());
        launch(p, r);
    }

    private void launch(Player p, SnowRound r) {
        Location eye = p.getEyeLocation();
        Vector look = eye.getDirection();
        Vector v = look.clone().multiply(SnowAim.PLAYER_SPEED);
        double help = settings().aimHelp();
        if (help > 0) {
            List<double[]> spots = new ArrayList<>();
            for (SnowRound.Member m : r.members()) {
                if (r.friends(p.getUniqueId(), m.id())) {
                    continue;
                }
                BoundingBox b = boxOf(m.id());
                if (b != null) {
                    spots.add(new double[] {b.getCenterX() - eye.getX(), b.getCenterY() - eye.getY(),
                            b.getCenterZ() - eye.getZ()});
                }
            }
            int i = SnowAim.helped(new SnowAim.Vec(look.getX(), look.getY(), look.getZ()), spots, help);
            if (i >= 0) {
                double[] s = spots.get(i);
                SnowAim.Vec aimed = SnowAim.velocity(s[0], s[1], s[2], SnowAim.PLAYER_SPEED);
                v = new Vector(aimed.x(), aimed.y(), aimed.z());
            }
        }
        Snowball ball = p.launchProjectile(Snowball.class, v);
        if (ball == null || !ball.isValid()) {
            return; // another plugin stopped it
        }
        WorldEntities.tag(ball, this, p.getUniqueId());
        shots.put(ball.getUniqueId(), new Shot(p.getUniqueId(), false, now(), ball.getLocation()));
        p.getWorld().playSound(eye, Sound.ENTITY_SNOWBALL_THROW, 0.7f, 0.9f + rng.nextFloat() * 0.3f);
    }

    /** An NPC helper's throw (from its tick): a snowball of the game's from {@code from} at {@code v}. */
    void npcThrow(UUID npc, Location from, SnowAim.Vec v, LivingEntity body) {
        SnowRound r = round;
        World w = from.getWorld();
        if (r == null || !r.canThrow(npc) || w == null) {
            return;
        }
        Snowball ball = w.spawn(from, Snowball.class, e -> {
            WorldEntities.tag(e, this, null);
            if (body != null) {
                e.setShooter(body);
            }
            e.setVelocity(new Vector(v.x(), v.y(), v.z()));
        });
        if (ball.isValid()) {
            shots.put(ball.getUniqueId(), new Shot(npc, true, now(), from));
            w.playSound(from, Sound.ENTITY_SNOWBALL_THROW, 0.6f, 1.0f + rng.nextFloat() * 0.3f);
        }
    }

    /**
     * The snowballs in the air that could hit helper {@code npc} (0.68.0: a Hard helper looks out for them): every one
     * that is not its own or its side's, where it is and how it moves a tick.
     */
    List<SnowBrain.Ball> ballsAt(UUID npc, SnowRound r) {
        List<SnowBrain.Ball> out = new ArrayList<>();
        for (Map.Entry<UUID, Shot> en : shots.entrySet()) {
            Shot s = en.getValue();
            if (s.thrower.equals(npc) || r.friends(npc, s.thrower)) {
                continue;
            }
            Entity e = Bukkit.getEntity(en.getKey());
            if (e instanceof Snowball && e.isValid()) {
                Location l = e.getLocation();
                Vector v = e.getVelocity();
                out.add(new SnowBrain.Ball(en.getKey(), l.getX(), l.getY(), l.getZ(), v.getX(), v.getY(), v.getZ()));
            }
        }
        return out;
    }

    /** A snowball of the game's hit something; or another snowball hit someone in the round (it does nothing). */
    private void projectileHit(ProjectileHitEvent e) {
        Projectile pr = e.getEntity();
        Entity hit = e.getHitEntity();
        if (!id().equals(WorldEntities.gameId(pr))) {
            if (hit != null && (memberOf(hit) != null || id().equals(WorldEntities.gameId(hit)))) {
                e.setCancelled(true); // a snowball from outside the game does nothing to anyone in it
                pr.remove();
            }
            return;
        }
        e.setCancelled(true);
        Shot s = shots.remove(pr.getUniqueId());
        Location at = pr.getLocation();
        pr.remove();
        UUID target = hit == null ? null : memberOf(hit);
        if (s != null && target != null && !target.equals(s.thrower)) {
            landed(s, target);
        } else {
            puff(at, 0.6f);
        }
    }

    /** Every snowball in the air, once a tick: a fort stops it, a near pass counts, the edge of the square ends it. */
    private void flying(SnowRound r, long now) {
        SnowArena a = arena;
        if (shots.isEmpty()) {
            return;
        }
        double reach = settings().hitReach();
        List<SnowArena.Box> forts = a == null ? List.of() : a.forts();
        Iterator<Map.Entry<UUID, Shot>> it = shots.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Shot> en = it.next();
            Shot s = en.getValue();
            Entity e = Bukkit.getEntity(en.getKey());
            if (!(e instanceof Snowball) || !e.isValid()) {
                it.remove();
                continue;
            }
            Location l = e.getLocation();
            if (a == null || a.shotGone(l.getX(), l.getY(), l.getZ()) || now - s.at > SHOT_MS) {
                it.remove();
                e.remove();
                continue;
            }
            double best = 2;
            UUID target = null;
            for (SnowRound.Member m : r.members()) {
                if (m.id().equals(s.thrower) || r.friends(s.thrower, m.id())) {
                    continue;
                }
                BoundingBox b = boxOf(m.id());
                if (b == null) {
                    continue;
                }
                SnowArena.Box box = new SnowArena.Box(b.getMinX(), b.getMinY(), b.getMinZ(), b.getMaxX(), b.getMaxY(),
                        b.getMaxZ()).grow(s.npc ? NPC_REACH : reach);
                double t = box.crossedAt(s.x, s.y, s.z, l.getX(), l.getY(), l.getZ());
                if (t >= 0 && t < best) {
                    best = t;
                    target = m.id();
                }
            }
            double wall = 2;
            for (SnowArena.Box f : forts) {
                double t = f.crossedAt(s.x, s.y, s.z, l.getX(), l.getY(), l.getZ());
                if (t >= 0 && t < wall) {
                    wall = t;
                }
            }
            if (target != null && best <= wall) {
                it.remove();
                e.remove();
                landed(s, target);
                if (round != r) {
                    return;
                }
                continue;
            }
            if (wall <= 1) {
                it.remove();
                e.remove();
                puff(new Location(l.getWorld(), s.x + (l.getX() - s.x) * wall, s.y + (l.getY() - s.y) * wall,
                        s.z + (l.getZ() - s.z) * wall), 0.8f);
                continue;
            }
            s.x = l.getX();
            s.y = l.getY();
            s.z = l.getZ();
        }
    }

    /** A snowball reached {@code target}: a puff and a pop; a point (a ding for the thrower, a sparkle on them). */
    private void landed(Shot s, UUID target) {
        SnowRound r = round;
        if (r == null) {
            return;
        }
        SnowRound.Hit h = r.hit(s.thrower, target, now());
        BoundingBox b = boxOf(target);
        World w = world();
        if (b == null || w == null) {
            return;
        }
        Location at = new Location(w, b.getCenterX(), b.getMinY() + b.getHeight() * 0.65, b.getCenterZ());
        if (h == SnowRound.Hit.FRIEND || h == SnowRound.Hit.NONE) {
            puff(at, 0.5f);
            return;
        }
        w.spawnParticle(Particle.ITEM_SNOWBALL, at, 18, 0.3, 0.4, 0.3, 0.06);
        w.spawnParticle(Particle.SNOWFLAKE, at, 10, 0.3, 0.4, 0.3, 0.02);
        w.playSound(at, Sound.BLOCK_SNOW_BREAK, 1.0f, 1.3f);
        w.playSound(at, Sound.ENTITY_CHICKEN_EGG, 0.9f, 1.7f); // the pop
        if (h != SnowRound.Hit.POINT) {
            return;
        }
        Player thrower = s.npc ? null : Bukkit.getPlayer(s.thrower);
        if (thrower != null) {
            thrower.playSound(thrower.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
            thrower.sendActionBar(Text.of(SnowText.point(r.score(s.thrower))));
        }
        Player hit = Bukkit.getPlayer(target);
        if (hit != null) {
            hit.playSound(hit.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.6f); // a sparkle, never a hurt
        }
        npcs.hit(target);
        drawBoard(r);
    }

    /** A soft puff of snow where a snowball stopped. */
    private void puff(Location at, float volume) {
        World w = at.getWorld();
        if (w == null) {
            return;
        }
        w.spawnParticle(Particle.ITEM_SNOWBALL, at, 8, 0.15, 0.15, 0.15, 0.04);
        w.playSound(at, Sound.BLOCK_SNOW_HIT, volume, 1.2f);
    }

    /** The body box of member {@code id}: a player's own, or an NPC helper's. */
    BoundingBox boxOf(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            return p.isOnline() ? p.getBoundingBox() : null;
        }
        return npcs.box(id);
    }

    /** Where member {@code id} stands now, or {@code null}. */
    Location where(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            return p.getLocation();
        }
        World w = world();
        double[] at = npcs.where(id);
        return at == null || w == null ? null : new Location(w, at[0], at[1], at[2]);
    }

    private void clearShots() {
        for (UUID id : shots.keySet()) {
            Entity e = Bukkit.getServer() == null ? null : Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
        shots.clear();
    }

    // ---- snowballs in hand ---------------------------------------------------------------------------------------

    /** {@code p}'s snowballs show {@code n} (none: the slot is emptied, only ever of the game's own). */
    private void showSnowballs(Player p, int n) {
        PlayerInventory inv = p.getInventory();
        ItemStack there = inv.getItem(KIT_SLOT);
        if (n <= 0) {
            if (KIT.equals(KitItems.action(there))) {
                KitItems.clear(inv, KIT_SLOT);
            }
            return;
        }
        if (KIT.equals(KitItems.action(there)) && there.getType() == Material.SNOWBALL && there.getAmount() == n) {
            return;
        }
        Hub hub = Hub.running(games());
        if (hub == null) {
            return;
        }
        ItemStack balls = KitItems.item(hub, KIT, Material.SNOWBALL, SnowText.KIT_NAME, SnowText.KIT_LORE_1,
                SnowText.KIT_LORE_2);
        balls.setAmount(Math.min(n, balls.getMaxStackSize()));
        KitItems.put(inv, KIT_SLOT, balls);
    }

    /** {@code id}'s snowballs leave their hand (only the game's own: anything of theirs stays). */
    private void takeSnowballs(UUID id, Player p) {
        ammo.remove(id);
        if (p == null || !p.isOnline()) {
            return;
        }
        try {
            PlayerInventory inv = p.getInventory();
            for (int slot = 0; slot < inv.getSize(); slot++) {
                if (KIT.equals(KitItems.action(inv.getItem(slot))) && "hub".equals(KitItems.gameId(inv.getItem(slot)))) {
                    KitItems.clear(inv, slot);
                }
            }
        } catch (RuntimeException | LinkageError ignored) {
            // the session strips every kit item at its end anyway
        }
    }

    // ---- the round, every tick ----------------------------------------------------------------------------------

    private void tick() {
        ticks++;
        SnowRound r = round;
        if (r == null) {
            return;
        }
        long now = now();
        handle(r.tick(now));
        if (round != r || r.phase() == SnowRound.Phase.DONE) {
            return;
        }
        if (r.phase() == SnowRound.Phase.COUNTDOWN) {
            counting(r, now);
        }
        if (r.phase() == SnowRound.Phase.PLAY) {
            flying(r, now);
            if (round != r) {
                return;
            }
            if (ticks % 5 == 0) {
                refill(r, now);
                keepIn(r);
                if (round != r) {
                    return;
                }
            }
            if (ticks % 3 == 0) {
                frost(r, now);
            }
        }
        if (ticks % 2 == 0) {
            moveNumbers(r);
        }
        if (ticks % 10 == 0) {
            updateBar(r, now);
        }
    }

    /** The countdown: a big 3, 2, 1 with a tick each. */
    private void counting(SnowRound r, long now) {
        int n = (int) Math.max(1, (r.left(now) + 999) / 1000);
        if (n == countShown) {
            return;
        }
        countShown = n;
        for (SnowRound.Member m : r.members()) {
            Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (p != null) {
                title(p, "&b&l" + n, "&f❄", 0, 22, 0);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1.0f, 1.0f + 0.2f * (3 - n));
            }
        }
    }

    /** One more snowball for everyone whose time has come. */
    private void refill(SnowRound r, long now) {
        for (SnowRound.Member m : r.members()) {
            if (m.npc()) {
                continue;
            }
            SnowAmmo am = ammo.get(m.id());
            Player p = Bukkit.getPlayer(m.id());
            if (am != null && p != null && am.refill(now)) {
                showSnowballs(p, am.count());
            }
        }
    }

    /** Anyone off the square goes back on: where they last stood on it, else their start. */
    private void keepIn(SnowRound r) {
        SnowArena a = arena;
        World w = world();
        if (a == null || w == null) {
            return;
        }
        for (SnowRound.Member m : r.members()) {
            if (m.npc()) {
                continue;
            }
            Player p = Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            if (!here(m.id())) {
                left(m.id(), p);
                if (round != r) {
                    return;
                }
                continue;
            }
            Location l = p.getLocation();
            if (!l.getWorld().equals(w) || a.strayed(l.getX(), l.getY(), l.getZ())) {
                double[] back = lastGood.get(m.id());
                if (back == null) {
                    back = new double[] {a.x(), a.y() + 0.05, a.z()};
                }
                games().sessions().teleport(p, new Location(w, back[0], back[1], back[2], l.getYaw(), l.getPitch()));
                p.playSound(p.getLocation(), Sound.ENTITY_CHICKEN_EGG, 0.8f, 1.2f);
                p.sendActionBar(Text.of(SnowText.PUT_BACK));
            } else if (p.isOnGround() && a.inside(l.getX(), l.getZ(), 0)) {
                lastGood.put(m.id(), new double[] {l.getX(), l.getY(), l.getZ()});
            }
        }
    }

    /** Whoever was just hit sparkles for a moment. */
    private void frost(SnowRound r, long now) {
        World w = world();
        if (w == null) {
            return;
        }
        for (SnowRound.Member m : r.members()) {
            if (!r.frosty(m.id(), now)) {
                continue;
            }
            BoundingBox b = boxOf(m.id());
            if (b != null) {
                Location at = new Location(w, b.getCenterX(), b.getMinY() + b.getHeight() * 0.6, b.getCenterZ());
                w.spawnParticle(Particle.SNOWFLAKE, at, 4, 0.35, 0.5, 0.35, 0.0);
                w.spawnParticle(Particle.END_ROD, at, 1, 0.35, 0.5, 0.35, 0.0);
            }
        }
    }

    // ---- what happened ------------------------------------------------------------------------------------------

    private void handle(List<SnowRound.Event> events) {
        for (SnowRound.Event ev : events) {
            switch (ev.kind()) {
                case GO -> throwing();
                case ENDED -> celebrate();
                case DONE -> {
                    SnowRound r = round;
                    finish(r != null && r.outcome() == SnowRound.Outcome.FINISHED);
                }
            }
        }
    }

    /** Go: snowballs in every hand. */
    private void throwing() {
        SnowRound r = round;
        if (r == null) {
            return;
        }
        SnowballSettings s = settings();
        long now = now();
        for (SnowRound.Member m : r.members()) {
            if (m.npc()) {
                continue;
            }
            SnowAmmo am = new SnowAmmo(s.startSnowballs(), s.maxSnowballs(), s.refillMs(), now);
            ammo.put(m.id(), am);
            Player p = Bukkit.getPlayer(m.id());
            if (p != null) {
                showSnowballs(p, am.count());
                p.getInventory().setHeldItemSlot(KIT_SLOT);
                title(p, SnowText.GO_BIG, SnowText.GO_SMALL, 0, 30, 10);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
            }
        }
        changed();
    }

    /** The time is up: snowballs away, the winners cheered with fireworks, everyone's prize. */
    private void celebrate() {
        SnowRound r = round;
        World w = world();
        if (r == null) {
            return;
        }
        clearShots();
        for (SnowRound.Member m : r.members()) {
            if (!m.npc()) {
                takeSnowballs(m.id(), Bukkit.getPlayer(m.id()));
            }
        }
        Set<UUID> won = r.winners();
        Team side = r.winningTeam();
        List<String> names = new ArrayList<>();
        boolean everyone = won.size() == r.members().size() && r.members().size() > 1;
        if (side == null && !everyone) {
            for (UUID id : won) {
                SnowRound.Member m = r.member(id);
                if (m != null) {
                    names.add(m.name());
                }
            }
        }
        String headline = everyone && side == null ? SnowText.TIE : SnowText.winners(side, names);
        for (SnowRound.Member m : r.members()) {
            Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (p == null) {
                continue;
            }
            boolean winner = won.contains(m.id());
            title(p, headline, winner ? SnowText.YOU_WON : SnowText.GREAT, 0, 60, 20);
            p.playSound(p.getLocation(), winner ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP,
                    0.8f, 1.2f);
            p.sendMessage(Text.of(SnowText.PLAYED + " &7You got &f" + r.score(m.id()) + "&7."));
            Fireworks.burstInView(p);
        }
        // fireworks over the winners, a few times
        if (w != null) {
            List<Color> colours = side == Team.RED ? List.of(Color.RED, Color.WHITE)
                    : side == Team.GREEN ? List.of(Color.LIME, Color.WHITE) : List.of(Color.AQUA, Color.WHITE,
                    Color.YELLOW);
            for (int volley = 0; volley < 3; volley++) {
                List<Location> spots = new ArrayList<>();
                for (UUID id : won) {
                    Location l = where(id);
                    if (l != null) {
                        spots.add(l.clone().add(0, 1, 0));
                    }
                }
                games().later(this, volley * 25L, () -> {
                    for (Location l : spots) {
                        Fireworks.spawn(l, 0, colours, Color.WHITE, FireworkEffect.Type.BALL_LARGE, true, true);
                    }
                });
            }
        }
        npcs.cheer(won);
        SnowRewards.pay(games(), this, settings(), r, id -> here(id) ? Bukkit.getPlayer(id) : null);
        drawBoard(r);
        changed();
    }

    /**
     * The round is over: everything goes (snowballs, numbers, the bar, the helpers), and ({@code again}) the setup
     * screen opens for everyone still here, so Play again is one tap.
     */
    private void finish(boolean again) {
        SnowRound r = round;
        if (r == null) {
            return;
        }
        round = null;
        clearShots();
        List<Player> back = new ArrayList<>();
        for (SnowRound.Member m : r.members()) {
            if (m.npc()) {
                continue;
            }
            Player p = Bukkit.getPlayer(m.id());
            takeSnowballs(m.id(), p);
            if (again && p != null && here(m.id())) {
                back.add(p);
            }
        }
        hideBar();
        removeBoard();
        npcs.clear();
        ammo.clear();
        lastGood.clear();
        countShown = -1;
        if (lobby != null) {
            for (Player p : back) {
                lobby.join(p.getUniqueId(), p.getName());
            }
            for (UUID id : lobby.players()) { // and whoever joined for the next round meanwhile
                Player p = Bukkit.getPlayer(id);
                if (again && p != null && !back.contains(p) && here(id)) {
                    back.add(p);
                }
            }
        }
        changed();
        if (again && ctx.plugin() != null) {
            for (Player p : back) {
                new com.dierks.homecraft.gui.games.snow.SnowMenu(ctx.plugin(), this, p, null).ended().open(p);
            }
        }
    }

    /** The round (if any) ends now, nothing to celebrate (the season, the game, the Hub or the server stopping). */
    public void endNow(boolean tell) {
        SnowRound r = round;
        if (r == null) {
            return;
        }
        if (tell) {
            for (SnowRound.Member m : r.members()) {
                Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
                if (p != null) {
                    p.sendActionBar(Text.of(SnowText.STOPPED));
                }
            }
        }
        r.abandon(now());
        finish(false);
    }

    private static void title(Player p, String big, String small, int in, int stay, int out) {
        p.showTitle(Title.title(Text.of(big), Text.of(small), Title.Times.times(Duration.ofMillis(in * 50L),
                Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L))));
    }

    // ---- the boss bar, the numbers, the scoreboard -------------------------------------------------------------

    private void showBar(SnowRound r) {
        hideBar();
        bar = BossBar.bossBar(Text.of(SnowText.bar(r.playMs())), 1f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        for (SnowRound.Member m : r.members()) {
            Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
            if (p != null) {
                p.showBossBar(bar);
                barShown.add(m.id());
            }
        }
    }

    private void updateBar(SnowRound r, long now) {
        BossBar b = bar;
        if (b == null) {
            return;
        }
        long left = r.phase() == SnowRound.Phase.COUNTDOWN ? r.playMs() : r.phase() == SnowRound.Phase.PLAY
                ? r.left(now) : 0;
        b.name(Text.of(r.phase() == SnowRound.Phase.END ? "&6⭐ &fWell played! &6⭐" : SnowText.bar(left)));
        b.progress((float) Math.max(0.0, Math.min(1.0, 1.0 - r.played(now))));
        b.color(r.phase() == SnowRound.Phase.PLAY && left <= 10_000 ? BossBar.Color.YELLOW : BossBar.Color.BLUE);
    }

    private void hideBar(UUID id, Player p) {
        if (bar != null && barShown.remove(id) && p != null) {
            p.hideBossBar(bar);
        }
    }

    private void hideBar() {
        BossBar b = bar;
        if (b != null) {
            for (UUID id : barShown) {
                Player p = Bukkit.getServer() == null ? null : Bukkit.getPlayer(id);
                if (p != null) {
                    p.hideBossBar(b);
                }
            }
        }
        barShown.clear();
        bar = null;
    }

    /** The scoreboard over the middle: the sides' points, or everyone's, biggest first. */
    private void drawBoard(SnowRound r) {
        SnowArena a = arena;
        World w = world();
        if (a == null || w == null) {
            return;
        }
        Entity e = board == null ? null : Bukkit.getEntity(board);
        TextDisplay d;
        if (e instanceof TextDisplay td && td.isValid()) {
            d = td;
        } else {
            d = w.spawn(new Location(w, a.x(), a.y() + 4.6, a.z()), TextDisplay.class, t -> {
                WorldEntities.tag(t, this, null);
                t.setBillboard(Display.Billboard.CENTER);
                t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f, 1.6f,
                        1.6f), new Quaternionf()));
                t.setDefaultBackground(false);
                t.setBackgroundColor(Color.fromARGB(120, 0, 30, 70));
                t.setBrightness(new Display.Brightness(15, 15));
                t.setAlignment(TextDisplay.TextAlignment.CENTER);
            });
            board = d.getUniqueId();
        }
        d.text(Text.of(boardText(r)));
        for (SnowRound.Member m : r.members()) {
            TextDisplay n = number(m.id());
            if (n != null) {
                n.text(Text.of(SnowText.colour(m.team()) + "❄ " + r.score(m.id())));
            }
        }
    }

    /** The scoreboard's lines (pure). */
    static String boardText(SnowRound r) {
        StringBuilder sb = new StringBuilder("&f❄ &bSnowball Fight &f❄\n");
        if (r.mode() == Mode.TEAMS) {
            sb.append("&c&lRed ").append(r.teamScore(Team.RED)).append("  &7-  &a&lGreen ")
                    .append(r.teamScore(Team.GREEN));
            return sb.toString();
        }
        List<SnowRound.Member> in = new ArrayList<>(r.members());
        in.sort((x, y) -> Integer.compare(r.score(y.id()), r.score(x.id())));
        int n = 0;
        for (SnowRound.Member m : in) {
            if (n++ >= 6) {
                break;
            }
            sb.append("\n&f").append(m.name()).append(" &b").append(r.score(m.id()));
        }
        return sb.toString();
    }

    /** Member {@code id}'s number over their head (made the first time). */
    private TextDisplay number(UUID id) {
        UUID did = numbers.get(id);
        Entity e = did == null ? null : Bukkit.getEntity(did);
        if (e instanceof TextDisplay td && td.isValid()) {
            return td;
        }
        Location at = where(id);
        if (at == null || at.getWorld() == null) {
            return null;
        }
        TextDisplay d = at.getWorld().spawn(at.clone().add(0, 2.6, 0), TextDisplay.class, t -> {
            WorldEntities.tag(t, this, null);
            t.setBillboard(Display.Billboard.CENTER);
            t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.4f, 1.4f, 1.4f),
                    new Quaternionf()));
            t.setDefaultBackground(false);
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(true);
            t.setBrightness(new Display.Brightness(15, 15));
            t.setTeleportDuration(2);
        });
        numbers.put(id, d.getUniqueId());
        Player self = Bukkit.getPlayer(id);
        if (self != null && ctx.plugin() != null) {
            self.hideEntity(ctx.plugin(), d); // your own number would sit in your eyes
        }
        return d;
    }

    private void moveNumbers(SnowRound r) {
        for (SnowRound.Member m : r.members()) {
            TextDisplay d = number(m.id());
            Location at = where(m.id());
            if (d == null || at == null) {
                continue;
            }
            Location to = at.clone().add(0, m.npc() ? 2.75 : 2.45, 0);
            if (!to.getWorld().equals(d.getWorld())) {
                removeNumber(m.id());
                continue;
            }
            d.teleport(to);
            if (ticks % 20 == 0) {
                d.text(Text.of(SnowText.colour(m.team()) + "❄ " + r.score(m.id())));
            }
        }
    }

    private void removeNumber(UUID id) {
        UUID did = numbers.remove(id);
        Entity e = did == null || Bukkit.getServer() == null ? null : Bukkit.getEntity(did);
        if (e != null) {
            e.remove();
        }
    }

    private void removeBoard() {
        for (UUID id : new ArrayList<>(numbers.keySet())) {
            removeNumber(id);
        }
        Entity e = board == null || Bukkit.getServer() == null ? null : Bukkit.getEntity(board);
        if (e != null) {
            e.remove();
        }
        board = null;
    }

    // ---- once a second ------------------------------------------------------------------------------------------

    private void second() {
        keepArena();
        decorate();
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
        SnowRound r = round;
        if (r != null) {
            for (SnowRound.Member m : r.members()) {
                boolean gone = m.npc() ? !npcs.present(m.id()) && r.phase() != SnowRound.Phase.COUNTDOWN
                        : !here(m.id());
                if (gone) {
                    if (m.npc()) {
                        handle(r.leave(m.id(), now()));
                    } else {
                        left(m.id(), Bukkit.getPlayer(m.id()));
                    }
                    if (round != r) {
                        return;
                    }
                }
            }
            if (r.phase() == SnowRound.Phase.PLAY) {
                long left = r.left(now());
                if (left <= 10_000 && left > 0) {
                    for (SnowRound.Member m : r.members()) {
                        Player p = m.npc() ? null : Bukkit.getPlayer(m.id());
                        if (p != null) {
                            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.4f);
                        }
                    }
                }
            }
        }
    }
}
