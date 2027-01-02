package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.RestartHold;
import com.dierks.homecraft.games.clubhouse.CastleToySpot;
import com.dierks.homecraft.games.clubhouse.ClubDoor;
import com.dierks.homecraft.games.clubhouse.ClubVisits;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.gen.engine.GenRegionGuard;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.pack.CastleArt;
import com.dierks.homecraft.storage.GenMetaDao;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Rosebell Castle: a real castle on an island of its own in the Games world, for a four-year-old who can't read and plays
 * by pictures and single taps, and for whoever comes with her. She arrives in the garden, looking up at it.
 *
 * <p>Id {@code castle}; kind {@link GameKind#TRIAL} (a free place, as the Floor Is Lava is). This class is the place
 * itself, and each thing to do is a {@link CastleRoom} in {@link #rooms}, made with the {@link CastleKit}: a tea party, a
 * ball, a hunt for the lost tiara, and the evening that comes of them ({@link CastleEvening}).
 *
 * <p><b>Coming in.</b> The toy castle in the Clubhouse ({@link CastleToy}), the Games screen's Little ones tab, the Arcade's button, {@code /hcm play castle}, or a group's
 * Play together. From home that is a world session of its own (her things are kept safe and come back); from the Clubhouse
 * her session is handed over in place, as the Floor Is Lava does it.
 *
 * <p><b>Going home</b> ({@link HomeDoor}): one tap on a pink door, on the bed in the tower or on the Home item in the last
 * pocket, three seconds of petals, and she is back where she came from: the Clubhouse, or home. Walking away stops it, and
 * so does a tap on anything else after a door or the bed.
 * {@code /hcm leave} always goes home. An hour without a step or a tap ({@link CastleIdle}), or a restart a minute away,
 * sends a visitor home too.
 *
 * <p><b>Nothing here can hurt or trap anyone.</b> The world session refuses every hurt, hunger and flame; a long drop
 * becomes a slow float ({@link SafeFall}); a roof or a ledge nobody can climb to, the clouds below, or anywhere outside
 * the box puts her back on the plaza. The box is guarded like the playroom's: nobody changes a block, admins too, and
 * nothing wild spawns in it ({@link #stray}).
 */
public final class Castle implements Game {

    public static final GameSpec<CastleSettings> SPEC = new GameSpec<>("castle", GameKind.TRIAL, CastleSettings.KEYS,
            CastleSettings.defaults(), CastleSettings::parse, Castle::new, null);

    /** Where the roses, the garden and the gifts are kept in {@code hcm_meta}: nothing of them is in the castle's blocks. */
    static final String EVENING_KEY = "gen.castle.evening";
    /** Where the last visits are kept, for {@code /hcm games castle story}. */
    static final String STORY_KEY = "gen.castle.story";
    /** The kit's one action: its own, with one tap (the shared {@code leave} needs two). */
    static final String HOME = "home";
    /** The pocket the Home item is in: the last. */
    static final int HOME_SLOT = 8;
    /** The picture of the castle in the menus: a crown. */
    public static final Material ICON = Material.GOLDEN_HELMET;

    private final GameContext ctx;
    private final CastleAdmin admin;
    private final CastleTaps taps;
    private final HomeDoor doors = new HomeDoor();
    private final SafeFall falls = new SafeFall();
    private final CastleIdle idle = new CastleIdle();
    /** What there is to do, in the order they are ticked ({@link #rooms(CastleKit, LongSupplier)}). */
    private final List<CastleRoom> rooms = new ArrayList<>();
    private final LiveCastleStage stage = new LiveCastleStage(this);
    private final CastleKit kit;
    private final CastleToy toy;
    /** Who comes in and how they go back: home, or to the Clubhouse they came from. */
    private CastleVisits visits = new CastleVisits(this, this::service, rooms, new LiveVisits(), this::putAway);
    private CastleService service;
    private LiveCastleHost host;
    private final Map<UUID, Long> toldGuarded = new HashMap<>();
    private int ticks;

    public Castle(GameContext ctx) {
        this.ctx = ctx;
        this.admin = new CastleAdmin(this);
        this.taps = new CastleTaps(this);
        taps.answer(CastleSite.HOME, tap -> goHome(tap.player(), HomeDoor.From.DOOR));
        taps.answer(CastleSite.BED, tap -> goHome(tap.player(), HomeDoor.From.BED));
        taps.other(p -> {
            if (doors.stay(p.getUniqueId())) {
                stays(p);
            }
        });
        this.kit = new CastleKit(this::site, this::visitors, stage, taps, new CastleLevels(new CastleLevels.Store() {
            @Override
            public Map<String, Long> load(UUID player) throws Exception {
                return new CastleDao(plugin().database()).load(player);
            }

            @Override
            public void set(UUID player, String key, long value) throws Exception {
                new CastleDao(plugin().database()).set(player, key, value);
            }
        }), new LiveCastleScreens(this, stage), new Random());
        this.toy = new CastleToy(stage, taps, () -> ready() ? CastleToySpot.place(games()) : null, this::fromToy);
        kit.settings(this::settings);
        kit.evening().keep(line(EVENING_KEY), () -> games().clock().dayKey(), this::log);
        kit.story().keep(line(STORY_KEY), () -> games().clock().nowMillis(), this::log);
        rooms.addAll(rooms(kit, System::currentTimeMillis));
    }

    /** One line of {@code hcm_meta}. */
    private CastleEvening.Store line(String key) {
        return new CastleEvening.Store() {
            @Override
            public String load() throws Exception {
                return new GenMetaDao(plugin().database()).get(key);
            }

            @Override
            public void save(String line) throws Exception {
                new GenMetaDao(plugin().database()).set(key, line);
            }
        };
    }

    /**
     * Everything there is in the castle, each part made with {@code kit}, in the order they are ticked (the tests make the
     * same on a stage of theirs, so what one part does to another is seen).
     */
    static List<CastleRoom> rooms(CastleKit kit, LongSupplier clock) {
        List<CastleRoom> all = new ArrayList<>();
        all.add(kit.story());
        all.add(kit.evening());
        all.add(kit.seats());
        all.add(new CastleScenery(kit, () -> offered(all)));
        all.add(new CastleBooks(kit));
        all.add(new TeaParty(kit, clock));
        RoyalBall ball = new RoyalBall(kit);
        all.add(ball);
        all.add(new AnimalShow(kit, ball));
        all.add(new TiaraHunt(kit));
        all.add(new CastleWelcome(kit));
        all.add(new LadyThimble(kit, () -> offered(all), clock));
        kit.evening().after(a -> all.stream().anyMatch(r -> r.busy() && (a == null || r.activity() == a)));
        return all;
    }

    private CastleSite site() {
        CastleService s = service;
        return s == null ? null : s.site();
    }

    /** Everybody visiting, in the order they came. */
    private List<Player> visitors() {
        List<Player> out = new ArrayList<>();
        CastleService s = service;
        for (UUID id : s == null ? List.<UUID>of() : s.visitors()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /** What there is to do now, in the order it is done in an evening. */
    private static List<CastleActivity> offered(List<CastleRoom> rooms) {
        List<CastleActivity> out = new ArrayList<>();
        for (CastleRoom room : rooms) {
            if (room.activity() != null) {
                out.add(room.activity());
            }
        }
        return out;
    }

    /** A tap on the toy castle in the Clubhouse: through the same gate as every other way in. */
    private void fromToy(Player p) {
        if (!visiting(p.getUniqueId())) {
            groupPlay(p);
        }
    }

    /** The roses, the garden and the gifts, for the admin's command. */
    CastleEvening evening() {
        return kit.evening();
    }

    /** What was begun and finished, for the admin's command. */
    CastleStory story() {
        return kit.story();
    }

    /** How hard each activity is, for the admin's command. */
    CastleLevels levels() {
        return kit.levels();
    }

    // ---- the Game ----------------------------------------------------------------------------------------------------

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
        return CastleText.NAME;
    }

    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_CASTLE;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled();
    }

    /** Never today's featured game: it is a place, not a score. */
    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public List<String> rules() {
        return List.of("A real castle on its own island,", "with a garden, a ballroom and a tower to climb.",
                "One tap on a pink door takes you home.");
    }

    /** "&amp;dRosebell Castle &amp;7- come in!": the key fact in the NAME, for Bedrock. */
    @Override
    public ItemStack tile(Player viewer) {
        CastleService s = service;
        boolean open = s != null && s.open();
        List<String> lore = new ArrayList<>();
        for (String line : rules()) {
            lore.add("&7" + line);
        }
        lore.add(open ? "&eClick to go" : "&7It is being polished - back soon!");
        return picture(viewer, CastleText.tile(open ? s.visitors().size() : 0, open), lore.toArray(new String[0]));
    }

    /** The castle's picture in a menu: the toy castle for whoever has the pack, else {@link #ICON}. */
    public ItemStack picture(Player viewer, String name, String... lore) {
        boolean toy = plugin() != null && viewer != null && stage.draws(viewer);
        ItemStack icon = Menus.icon(toy ? Material.PAPER : ICON, name, lore);
        if (toy) {
            var meta = icon.getItemMeta();
            meta.setItemModel(org.bukkit.NamespacedKey.fromString(CastleArt.modelId("castle_toy")));
            icon.setItemMeta(meta);
        }
        return icon;
    }

    @Override
    public List<GameTile> tiles(Player viewer) {
        return List.of(new GameTile(Tab.LITTLE, tile(viewer), id(), 0));
    }

    /** The tile, {@code /hcm play castle} and the Arcade's button: straight in, no screen between. */
    @Override
    public void open(Player player, Runnable back) {
        visit(player);
    }

    @Override
    public List<String> statusLines() {
        CastleService s = service;
        return s == null ? List.of("not running") : s.statusLines();
    }

    @Override
    public GameAdmin admin() {
        return admin;
    }

    /**
     * Start the castle: its plan, build and check, the guard over its box, the taps, the tick and the second. Each reads
     * the castle running now, so a settings change can start a new one without registering anything twice.
     */
    @Override
    public void start() {
        stopCastle();
        kit.evening().wake();
        if (ctx.plugin() == null) {
            return; // the framework's own tests: no server
        }
        GamesService g = games();
        WorldEntities.sweep(this); // anything a crash or a reload left
        host = new LiveCastleHost(this);
        service = new CastleService(host);
        GenRegionGuard.register(g, this, () -> (world, x, y, z) -> inBox(world, x, y, z), log());
        guardEdits(g);
        g.on(this, CreatureSpawnEvent.class, EventPriority.LOWEST, true, e -> {
            Location l = e.getLocation();
            if (stray(e.getSpawnReason()) && l.getWorld() != null
                    && inBox(l.getWorld().getName(), l.getBlockX(), l.getBlockY(), l.getBlockZ())) {
                e.setCancelled(true);
            }
        });
        g.on(this, EntityDismountEvent.class, EventPriority.HIGH, false, e -> {
            if (stage.seat(e.getDismounted())) {
                e.setCancelled(false); // the games' guard keeps a racer in the boat; from a rocking horse one may get down
            }
        });
        taps.start(g);
        g.every(this, 1, 1, this::tick);
        g.every(this, 20, 20, this::second);
        service.start();
    }

    @Override
    public void stop() {
        stopCastle();
    }

    private void stopCastle() {
        CastleService s = service;
        if (s != null) { // while there still is a castle: a room's stop() may ask where things are and who is in
            putAway();
        }
        service = null;
        host = null;
        toy.clear();
        if (s != null) {
            for (UUID id : s.visitors()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) {
                    calm(p);
                    stage.reach(p, false);
                }
            }
            s.stop();
            taps.stop();
        }
        doors.clear();
        falls.clear();
        idle.clear();
        visits.clear();
        toldGuarded.clear();
    }

    /** The last one is out, or the castle stops: every room ends, and whatever stood goes, whatever a room did. */
    private void putAway() {
        for (CastleRoom room : rooms) {
            try {
                room.stop();
            } catch (RuntimeException | LinkageError e) { // the others and the rest of the stop still have their turn
                log().log(Level.WARNING, "Rosebell Castle: " + room.getClass().getSimpleName() + " didn't stop cleanly", e);
            }
        }
        kit.clear();
    }

    // ---- every tick, every second --------------------------------------------------------------------------------------------

    private void tick() {
        CastleService s = service;
        if (s == null) {
            return;
        }
        s.tick();
        toy.tick();
        tick(s, p -> {
            fall(s, p);
            home(p);
        });
        if (++ticks % 5 == 0) {
            stage.dressed();
        }
    }

    /** One tick for everybody who is in ({@code each}, which may send them home), then for the rooms. */
    void tick(CastleService s, Consumer<Player> each) {
        visits.here().forEach(each);
        alive(s, kit::tick, CastleRoom::tick);
    }

    /**
     * The kit's turn and each room's, while anybody is in: whoever goes back to the Clubhouse is out at once, in the middle
     * of a tick, and with the last one everything was put away. Nothing may be stood up again after that.
     */
    private void alive(CastleService s, Runnable kits, Consumer<CastleRoom> turn) {
        if (!s.visitors().isEmpty()) {
            kits.run();
        }
        for (CastleRoom room : rooms) {
            if (!s.visitors().isEmpty()) {
                turn.accept(room);
            }
        }
    }

    private void fall(CastleService s, Player p) {
        Location l = p.getLocation();
        boolean ground = p.isOnGround() || p.isInsideVehicle() || p.isInWater() || p.isClimbing();
        switch (falls.tick(s.site(), p.getUniqueId(), l.getX(), l.getY(), l.getZ(), ground)) {
            case FLOAT -> {
                p.setFallDistance(0f);
                if (!p.hasPotionEffect(PotionEffectType.SLOW_FALLING)) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, PotionEffect.INFINITE_DURATION, 0,
                            true, false, false));
                    sound(p, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.4f);
                }
            }
            case LANDED -> p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            case FETCH -> toPlaza(p);
            case NOTHING -> {
            }
        }
    }

    /** Set a visitor down on the plaza, still, with a little sparkle. */
    private void toPlaza(Player p) {
        CastleService s = service;
        CastleSite.Spot at = s == null || s.site() == null ? null : s.site().arrival(0);
        World w = s == null ? null : Bukkit.getWorld(s.world());
        if (at == null || w == null) {
            return;
        }
        doors.forget(p.getUniqueId());
        falls.forget(p.getUniqueId());
        kit.seats().up(p.getUniqueId());
        calm(p);
        if (games().sessions().teleport(p, new Location(w, at.x(), at.y(), at.z(), at.yaw(), at.pitch()))) {
            p.setFallDistance(0f);
            sound(p, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.1f);
        }
    }

    /** The ring of petals, and home when it closes. */
    private void home(Player p) {
        UUID id = p.getUniqueId();
        HomeDoor.From from = doors.from(id);
        if (from == null) {
            return;
        }
        double done = doors.progress(id);
        Location l = p.getLocation();
        switch (doors.tick(id, l.getX(), l.getY(), l.getZ())) {
            case PETALS -> petals(p, l, done, from);
            case STAYED -> stays(p);
            case GO -> sendBack(p);
            case NOTHING -> {
            }
        }
    }

    /** The petals are gone: she is still here. */
    private static void stays(Player p) {
        p.sendActionBar(Text.of(CastleText.STAYING));
        sound(p, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.4f, 0.8f);
    }

    /** One tick of the ring: petals that circle up round them, a chime every half second, a lullaby from the bed. */
    private void petals(Player p, Location at, double done, HomeDoor.From from) {
        try {
            World w = at.getWorld();
            double a = done * Math.PI * 6;
            for (int k = 0; k < 3; k++) {
                double b = a + k * Math.PI * 2 / 3;
                w.spawnParticle(from == HomeDoor.From.BED ? Particle.END_ROD : Particle.CHERRY_LEAVES,
                        at.getX() + Math.cos(b) * 0.9, at.getY() + 0.2 + done * 2, at.getZ() + Math.sin(b) * 0.9, 1, 0, 0,
                        0, 0);
            }
            int t = (int) Math.round(done * HomeDoor.TICKS);
            if (t % 10 == 0) {
                sound(p, from == HomeDoor.From.BED ? Sound.BLOCK_NOTE_BLOCK_BELL : Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f,
                        note(from, t / 10));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // petals are decoration
        }
    }

    /** The going-home tune's {@code n}th note: up the scale by the doors, how Brahms's lullaby begins by the bed. */
    static float note(HomeDoor.From from, int n) {
        int[] steps = from == HomeDoor.From.BED ? new int[]{4, 4, 7, 4, 4, 7} : new int[]{0, 4, 7, 12, 7, 12};
        return (float) Math.pow(2, (steps[Math.floorMod(n, steps.length)] - 6) / 12.0);
    }

    private void second() {
        CastleService s = service;
        if (s == null || settingsChanged(s)) {
            return;
        }
        s.check();
        long now = games().clock().nowMillis();
        RestartHold hold = games().restartHold();
        for (Player p : visits.second(ClubVisits.closedForRestart(now, hold.holding(now), hold.next(now)))) {
            stage.reach(p, true); // should anything have taken it from them
            Location l = p.getLocation();
            switch (idle.second(p.getUniqueId(), l.getX(), l.getY(), l.getZ(), now, settings().idleMinutes())) {
                case WARN -> {
                    p.sendMessage(Text.of(CastleText.IDLE_SOON));
                    sound(p, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1f);
                }
                case HOME -> {
                    p.sendMessage(Text.of(CastleText.IDLE_HOME));
                    sendBack(p);
                }
                case NOTHING -> {
                }
            }
        }
        toy.second();
        if (s.visitors().isEmpty()) {
            kit.evening().retry(); // nothing, but for an evening the database didn't take
        }
        alive(s, kit::second, CastleRoom::second);
    }

    /**
     * {@code /hcm reload} changed where the castle is ({@code origin}, {@code games.fresh.world}): every visitor goes back
     * with their things first, then a new castle starts with its own build and check.
     *
     * @return whether a new castle was started
     */
    private boolean settingsChanged(CastleService s) {
        LiveCastleHost h = host;
        if (h == null || s.builtWith(settings(), h.worldName())) {
            return false;
        }
        log().info("Rosebell Castle: its settings changed - starting it again");
        visits.allOut();
        putAway();
        toy.clear();
        s.stop();
        service = new CastleService(h);
        service.start();
        return true;
    }

    // ---- coming in --------------------------------------------------------------------------------------------------------------

    /**
     * Into the castle, by whichever way is theirs: a Clubhouse visitor's session is handed over in place and moved here;
     * anyone else gets a world session of their own.
     *
     * @return whether they are on their way (told why when not)
     */
    public boolean visit(Player p) {
        return visits.visit(p);
    }

    /** One of a group on its way to play together: the gate, then in as anyone comes in. */
    public boolean groupPlay(Player p) {
        Refusal refusal = games().canOpen(p, this);
        if (refusal != null) {
            games().tell(p, refusal);
            return false;
        }
        return visit(p);
    }

    /** On the plaza and counted in: the kit, a bell and a few petals. */
    private void welcome(Player p, boolean fromClub) {
        p.setFallDistance(0f);
        stage.reach(p, true);
        idle.stirred(p.getUniqueId(), games().clock().nowMillis());
        giveKit(p, fromClub);
        p.sendMessage(Text.of(CastleText.WELCOME));
        try {
            p.showTitle(Title.title(Text.of(CastleText.WELCOME_BIG), Text.of(CastleText.WELCOME_SMALL),
                    Title.Times.times(Duration.ofMillis(400), Duration.ofMillis(1800), Duration.ofMillis(700))));
            sound(p, Sound.BLOCK_BELL_USE, 0.7f, 1.2f);
            p.spawnParticle(Particle.CHERRY_LEAVES, p.getLocation().add(0, 2.5, 0), 25, 1.5, 0.6, 1.5, 0);
        } catch (RuntimeException | LinkageError ignored) {
            // decoration
        }
    }

    /** The kit: Home in the last pocket, and an empty hand to tap with. */
    private void giveKit(Player p, boolean fromClub) {
        games().sessions().stripKit(p);
        PlayerInventory inv = p.getInventory();
        KitItems.put(inv, HOME_SLOT, KitItems.item(this, HOME, Material.CHERRY_DOOR, CastleText.KIT_HOME,
                fromClub ? "&7Back to the Clubhouse." : "&7Home, with your things."));
        inv.setHeldItemSlot(0);
    }

    // ---- going home ------------------------------------------------------------------------------------------------------------------

    @Override
    public void onKitUse(Player player, String action, boolean leftClick) {
        if (HOME.equals(action) && visiting(player.getUniqueId())) {
            stirred(player);
            goHome(player, HomeDoor.From.ITEM);
        }
    }

    /** One tap: the petals begin. */
    private void goHome(Player p, HomeDoor.From from) {
        kit.seats().up(p.getUniqueId()); // the petals go round somebody who stands
        Location l = p.getLocation();
        if (doors.tap(p.getUniqueId(), from, l.getX(), l.getY(), l.getZ())) {
            p.sendActionBar(Text.of(CastleText.GOING));
        }
    }

    /** A visit is over: back to the Clubhouse if they came from it, else home with their things. */
    public void sendBack(Player p) {
        visits.sendBack(p);
    }

    /** {@link #sendBack}, and out of the castle at once: it is closing, and waits for nobody's trip. */
    void sendOut(UUID id) {
        visits.sendOut(id);
    }

    @Override
    public void onQuit(Player player) {
        visits.gone(player.getUniqueId());
    }

    @Override
    public void onSessionEnd(Player player, EndReason reason) {
        visits.gone(player.getUniqueId());
    }

    /** Nothing of theirs is waited for any more. */
    private void forget(UUID id) {
        toldGuarded.remove(id);
        doors.forget(id);
        falls.forget(id);
        idle.forget(id);
        kit.levels().forget(id);
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            stage.reach(p, false);
        }
    }

    /** What the castle put on them comes off, while they are still in its session. */
    private static void calm(Player p) {
        try {
            p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            p.setFallDistance(0f);
        } catch (RuntimeException | LinkageError ignored) {
            // nothing of it can hurt
        }
    }

    /**
     * The session's void. It also calls this a tick after a harmless nudge (getting up from a seat), so someone still
     * inside the castle's box stays exactly where they are.
     */
    @Override
    public void onVoid(Player player) {
        CastleService s = service;
        Location l = player.getLocation();
        if (s != null && !(s.holds(l.getWorld().getName(), l.getX(), l.getY(), l.getZ())
                && l.getY() >= s.box().minY() + SafeFall.UNDER)) {
            toPlaza(player);
        }
    }

    // ---- the box's own words for an edit ------------------------------------------------------------------------------------------------

    boolean inBox(String world, int x, int y, int z) {
        CastleService s = service;
        return s != null && s.holds(world, x, y, z);
    }

    /**
     * A player's edit inside the box (admins too) is refused here, before the area guard ({@link GenRegionGuard}, which
     * skips an edit already refused), so the line is the castle's own. Everything else changing the box is the area
     * guard's.
     */
    private void guardEdits(GamesService g) {
        EventPriority p = EventPriority.LOWEST;
        g.on(this, BlockPlaceEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, BlockBreakEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, PlayerBucketEmptyEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, PlayerBucketFillEvent.class, p, true, e -> refuseEdit(e, e.getPlayer(), e.getBlock()));
        g.on(this, HangingPlaceEvent.class, p, true,
                e -> refuseEdit(e, e.getPlayer(), e.getEntity().getLocation().getBlock()));
        g.on(this, EntityPlaceEvent.class, p, true,
                e -> refuseEdit(e, e.getPlayer(), e.getEntity().getLocation().getBlock()));
    }

    /**
     * Whether a creature comes by itself: nothing wild lives on the island (a world whose mobs are on would put sheep on
     * its lawns and bats in its hollow). What the castle or an admin puts there stays.
     */
    static boolean stray(CreatureSpawnEvent.SpawnReason why) {
        return why != CreatureSpawnEvent.SpawnReason.CUSTOM && why != CreatureSpawnEvent.SpawnReason.COMMAND;
    }

    private void refuseEdit(Cancellable e, Player player, Block block) {
        if (block == null || !inBox(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())) {
            return;
        }
        e.setCancelled(true);
        if (player != null) {
            guarded(player);
        }
    }

    /** "Nothing here can be changed", at most every other second. */
    void guarded(Player player) {
        long now = System.currentTimeMillis();
        Long last = toldGuarded.get(player.getUniqueId());
        if (last == null || now - last >= 2_000L) {
            toldGuarded.put(player.getUniqueId(), now);
            player.sendActionBar(Text.of(CastleText.GUARDED));
        }
    }

    // ---- what others ask ---------------------------------------------------------------------------------------------------------------------

    /** The castle if it is running, else {@code null}. */
    public static Castle running(GamesService games) {
        Game g = games == null ? null : games.game(SPEC.id());
        return g instanceof Castle c && games.enabled(c) ? c : null;
    }

    /**
     * {@code /hcm castle rules}: the castle's book on their screen, wherever they are and whether the castle is open or not.
     *
     * @param chapter where it opens ({@link CastleBook.Chapter#id}); {@code null}: on the list of them all
     * @return whether there is such a chapter
     */
    public static boolean rules(HomeCraftManagement plugin, Player player, String chapter) {
        CastleBook.Chapter c = chapter == null ? null : CastleBook.Chapter.of(chapter);
        if (chapter != null && c == null) {
            return false;
        }
        read(plugin, player, c);
        return true;
    }

    /** The words {@link #rules} knows. */
    public static List<String> chapters() {
        return Arrays.stream(CastleBook.Chapter.values()).map(CastleBook.Chapter::id).toList();
    }

    /** The book itself: the client shows it, and nothing comes into anybody's hands. */
    static void read(HomeCraftManagement plugin, Player player, CastleBook.Chapter chapter) {
        Castle c = running(plugin.games());
        CastleBook.Facts f = CastleBook.Facts.shipped();
        player.openBook(CastleBook.book(chapter, new CastleBook.Facts(c == null ? f.clues() : c.settings().cluePictures(),
                plugin.wardrobe() == null ? f.tiaras() : plugin.wardrobe().settings().target(Goal.TIARA))));
    }

    /** Whether it can be visited now: on, built and checked (the Arcade's button). */
    public static boolean offered(GamesService games) {
        Castle c = running(games);
        return c != null && c.ready();
    }

    /** How many are in now. */
    public int here() {
        CastleService s = service;
        return s == null ? 0 : s.visitors().size();
    }

    boolean visiting(UUID player) {
        CastleService s = service;
        return s != null && s.visiting(player);
    }

    /**
     * Whether {@code body} is Lady Thimble; and if so she stays where she is for so many ticks, also in the middle of a walk:
     * somebody waves at her, and she waves back ({@code emote.Emotes}).
     */
    public static boolean holdHostess(GamesService games, UUID body, int ticks) {
        Castle c = running(games);
        LadyThimble lady = c == null ? null : c.kit.hostess();
        return lady != null && lady.hold(body, ticks);
    }

    /** A step or a tap: their time starts again. */
    void stirred(Player p) {
        idle.stirred(p.getUniqueId(), games().clock().nowMillis());
    }

    /** The server as the visits see it. */
    private final class LiveVisits implements CastleVisits.Live {

        private static Location location(String world, CastleSite.Spot at) {
            return new Location(Bukkit.getWorld(world), at.x(), at.y(), at.z(), at.yaw(), at.pitch());
        }

        @Override
        public ClubDoor club() {
            return Clubhouse.door(games());
        }

        @Override
        public Player player(UUID id) {
            return Bukkit.getPlayer(id);
        }

        @Override
        public boolean world(String name) {
            return Bukkit.getWorld(name) != null;
        }

        @Override
        public Refusal closed() {
            return games().sessions().entryRefusal(Castle.this);
        }

        @Override
        public boolean enter(Player p, String world, CastleSite.Spot at, Consumer<Player> in) {
            return games().sessions().enter(p, Castle.this, CastleService.REF, location(world, at), in);
        }

        @Override
        public boolean move(Player p, String world, CastleSite.Spot at, Consumer<Boolean> there) {
            return games().sessions().teleport(p, location(world, at), there);
        }

        @Override
        public Session session(Player p) {
            return games().sessions().session(p);
        }

        @Override
        public void leave(Player p, EndReason why) {
            games().sessions().leave(p, why);
        }

        @Override
        public void tell(Player p, String line) {
            p.sendMessage(Text.of(line));
        }

        @Override
        public void refuse(Player p, String line) {
            tell(p, line);
            try {
                Sounds.refused(p);
            } catch (RuntimeException | LinkageError ignored) {
                // a sound is decoration
            }
        }

        @Override
        public void refuse(Player p, Refusal why) {
            games().tell(p, why);
        }

        @Override
        public void welcome(Player p, boolean fromClub) {
            Castle.this.welcome(p, fromClub);
        }

        @Override
        public void rise(Player p) {
            kit.seats().up(p.getUniqueId());
        }

        @Override
        public void calm(Player p) {
            Castle.calm(p);
        }

        @Override
        public void forget(UUID id) {
            Castle.this.forget(id);
        }
    }

    /**
     * For the tests: a castle that stands ({@code running}), with a server of theirs and one thing to do in it, theirs
     * too (its own need the running server). The framework calls it as it always does.
     */
    CastleVisits bench(CastleService running, CastleVisits.Live live, CastleRoom... room) {
        service = running;
        rooms.clear();
        rooms.addAll(List.of(room));
        visits = new CastleVisits(this, this::service, rooms, live, this::putAway);
        return visits;
    }

    private static void sound(Player p, Sound sound, float volume, float pitch) {
        try {
            p.playSound(p.getLocation(), sound, volume, pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    public GamesService games() {
        return ctx.games();
    }

    HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    Logger log() {
        return plugin() == null ? Logger.getLogger("HomeCraftMgmt") : plugin().getLogger();
    }

    /** The running castle, or {@code null} while the game is off. */
    CastleService service() {
        return service;
    }

    /** The live settings (read on every use, never cached across a reload). */
    CastleSettings settings() {
        return ctx.games().settings(SPEC);
    }

    // ---- for /hcm games check --------------------------------------------------------------------------------------------------------------------

    public boolean running() {
        return service != null;
    }

    /** Whether visitors may come in now: it has been built and checked and it isn't closed. */
    public boolean ready() {
        CastleService s = service;
        return s != null && s.open();
    }

    /** Why it closed itself, or {@code null}. */
    public String closedWhy() {
        CastleService s = service;
        return s == null ? null : s.closedWhy();
    }
}
