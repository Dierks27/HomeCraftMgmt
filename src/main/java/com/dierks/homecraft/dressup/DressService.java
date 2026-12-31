package com.dierks.homecraft.dressup;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.dressup.DressRules.Facts;
import com.dierks.homecraft.dressup.DressRules.Look;
import com.dierks.homecraft.dressup.DressRules.Mode;
import com.dierks.homecraft.dressup.DressRules.State;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.unicorn.WingColour;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.Whereabouts;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.tag.DamageTypeTags;

import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The Wardrobe (the owner: "She is going into her princess phase"): crowns, dresses, shoes and wings to own and wear, and
 * on its other page hats, suits, shoes and capes for a gentleman.
 * What is owned, what is on and how far each picture goal is live in {@link DressDao}; what stands where on the body is
 * {@link DressRules}; this is the part with a server in it.
 *
 * <ul>
 *   <li><b>The cache</b>: each online player's rows, read at join and changed by every write made here. A player whose
 *   rows couldn't be read is "not loaded": they are not dressed this visit, and anything of dress-up's found on them
 *   at home (after a crash) is only taken out again.</li>
 *   <li><b>Wearing at home</b> ({@link Mode#WORN}): {@link DressRules#reconcile} makes the four armour slots match the
 *   outfit, a tick after anything that could have changed them (a join, a respawn, a change of world or of game mode, any
 *   click, a drop, armour put on by hand) and once a second besides. Real armour is never moved: see
 *   {@link DressRules}.</li>
 *   <li><b>Off with a click</b>: at home a piece that is on comes off as armour does, by a click, a shift-click, a number
 *   key or the drop key in the armour slot, in creative mode too; it is taken off as in the Wardrobe, so it is written
 *   down and never comes back by itself. Armour put on by hand sends what would hide it back to the Wardrobe.</li>
 *   <li><b>Showing in the Clubhouse and the Hub</b> ({@link Mode#SHOWN}): a session's inventory is the game's, so
 *   nothing is put in it. The outfit is sent as equipment packets, twice a second, for the armour slots the game leaves
 *   empty, to everyone who sees the wearer and to the wearer.</li>
 *   <li><b>A viewer without the pack</b> (or on Bedrock) is sent the vanilla stand-ins in place of the pack's look; a
 *   wearer without the pack wears the stand-ins, and viewers with the pack are sent the pack's look. A viewer who was
 *   sent the other look and now draws as the wearer does is sent the real slots again ({@link DressRules#showAtHome}).
 *   At home the server's own equipment packet (a slot that changed, a viewer coming into range) goes out before ours
 *   can, so a viewer without the pack holds the wearer's pack item for one tick before the stand-in: a missing-model
 *   cube on the head for a frame or two, nothing for a dress. No send from a plugin can come earlier.</li>
 *   <li><b>Leaving clean</b>: at a quit, when the plugin stops, and just before Multiverse-Inventories saves everyone
 *   as it disables (it disables before this plugin), placeholders are taken out and restyled armour gets its own look
 *   back, whatever the player was doing: by then a game has put their own things back. So the inventory a clean quit
 *   or stop saves holds nothing of dress-up's, and the outfit goes on again at the next join. What can still hold
 *   them is a copy taken while she was dressed and never put back cleanly: a game session's snapshot in the database
 *   (taken as she walked into the Clubhouse) or the player file, after a crash. Both heal at the next join's
 *   look-over, which keeps a placeholder that is hers and right, and replaces or deletes any other. A death's drops
 *   are cleaned the same way before anything else reads them.</li>
 *   <li><b>One player's switch</b>: without {@link #USE} a player is treated as if dress-up were off: not dressed,
 *   not shown, no Wardrobe, no goals. What they own is kept.</li>
 *   <li><b>Goals</b>: flowers picked, animals fed, jumps, fish caught and the first tap on the Clubhouse's mirror, counted
 *   at home and written every few seconds, and lost tiaras, tea parties and balls in Rosebell Castle, written at
 *   once; a goal reached gives its piece, and puts it on where it belongs ({@link DressRules#goesOn}).</li>
 * </ul>
 * Main thread only.
 */
public final class DressService implements Listener {

    /** How often the outfits are shown again by packets, the inventories looked over, and the goals written (ticks). */
    static final long VIEW_TICKS = 10L;
    static final long SWEEP_TICKS = 20L;
    static final long FLUSH_TICKS = 100L;
    /** A join's first look-over waits for the session recovery and Multiverse-Inventories; a second follows. */
    static final long JOIN_DELAY = 3L;
    static final long JOIN_AGAIN = 40L;
    /** In creative the two halves of a swap come this close together; armour swapped out may be carried this long (ticks). */
    private static final int SWAP_TICKS = 5;
    private static final int CARRY_TICKS = 1200;
    /** The permission to open the Wardrobe (everyone has it). */
    public static final String USE = "hcm.wardrobe.use";

    /** One loaded player. */
    private static final class Loaded {
        final Set<String> owned = new TreeSet<>();
        final Map<Goal, Long> goals = new EnumMap<>(Goal.class);
        final Map<Goal, Long> unsaved = new EnumMap<>(Goal.class);
        Outfit outfit = Outfit.NONE;
        /** A head piece lent for a visit ({@link #lend}), or {@code null}: shown over their own, never written. */
        Piece lent;
        boolean unicorn;
        /** Whether it has come to them once. */
        boolean met;
        /** The colour of its wings. */
        WingColour wings = WingColour.PEARL;
        /** The Wardrobe's page they used last. */
        WardrobePage page = WardrobePage.PRINCESS;
        /** Whether packets of ours stand in for this player's real equipment for someone. */
        boolean overridden;
        /** Real armour a click or a use is putting on, by its slot, until the next tick says whether it went on. */
        final Map<EquipmentSlot, ItemStack> coming = new EnumMap<>(EquipmentSlot.class);
        /** In creative: the armour that went on by the last swap, and the restyled armour it swapped out, with their ticks. */
        ItemStack swappedIn;
        ItemStack swappedOut;
        int swapped;
        /** At home: the viewers who were sent the other look at the last pass ({@link DressRules#showAtHome}). */
        final Set<UUID> sentTo = new HashSet<>();
    }

    private final HomeCraftManagement plugin;
    private final DressDao dao;
    private final Map<UUID, Loaded> players = new HashMap<>();
    private final Set<UUID> pending = new HashSet<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private DressSettings settings = DressSettings.OFF;
    private ClubMirror mirror;
    private HouseMirrors houses;

    public DressService(HomeCraftManagement plugin, DressDao dao) {
        this.plugin = plugin;
        this.dao = dao;
    }

    // ---- life ----------------------------------------------------------------------------------------------------

    /** On enable: the settings, the timers, the leftovers of a crash swept, everyone online loaded. */
    public void start() {
        readSettings();
        mirror = new ClubMirror(plugin, this);
        houses = new HouseMirrors(plugin, this);
        sweepLeftovers();
        plugin.getServer().getPluginManager().registerEvents(houses, plugin);
        houses.start();
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::mirrors, HouseMirrors.MOVE_TICKS,
                HouseMirrors.MOVE_TICKS));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::viewAll, VIEW_TICKS, VIEW_TICKS));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::sweepAll, SWEEP_TICKS, SWEEP_TICKS));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::flushAll, FLUSH_TICKS, FLUSH_TICKS));
        for (Player p : Bukkit.getOnlinePlayers()) {
            load(p);
            later(p, JOIN_DELAY);
        }
    }

    /** {@code /hcm reload}: the settings read again, everyone looked over under them. */
    public void reload() {
        readSettings();
        for (Player p : Bukkit.getOnlinePlayers()) {
            apply(p);
        }
    }

    private void readSettings() {
        settings = DressSettings.parse(plugin.getConfig(), s -> plugin.getLogger().warning("Wardrobe: " + s));
    }

    /** On disable: every inventory left clean, the goals written, the mirror taken down. */
    public void stop() {
        for (BukkitTask t : tasks) {
            t.cancel();
        }
        tasks.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                flush(p.getUniqueId());
                leaveClean(p);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't tidy " + p.getName() + " at the stop", e);
            }
        }
        if (mirror != null) {
            mirror.remove();
        }
        if (houses != null) {
            houses.stop();
        }
        players.clear();
        pending.clear();
    }

    public DressSettings settings() {
        return settings;
    }

    /** The Clubhouse's mirror. */
    public ClubMirror mirror() {
        return mirror;
    }

    /** The mirrors in people's houses. */
    public HouseMirrors houseMirrors() {
        return houses;
    }

    // ---- reading -------------------------------------------------------------------------------------------------

    /** Whether {@code p} is drawn HCM's pack (the pack's look) or the vanilla stand-ins. */
    public boolean draws(Player p) {
        var pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    private Loaded loaded(UUID id) {
        return players.get(id);
    }

    /** Whether {@code id}'s rows are in memory (they are online and the read worked). */
    public boolean ready(UUID id) {
        return players.containsKey(id);
    }

    /** The piece rows of an online player (never the starters); empty when not loaded. */
    public Set<String> owned(UUID id) {
        Loaded l = loaded(id);
        return l == null ? Set.of() : java.util.Collections.unmodifiableSet(l.owned);
    }

    /** Whether an online player has {@code piece}. */
    public boolean owns(UUID id, Piece piece) {
        Loaded l = loaded(id);
        return l != null && DressRules.owns(piece, l.owned);
    }

    /** What an online player has on (nothing when not loaded). */
    public Outfit outfit(UUID id) {
        Loaded l = loaded(id);
        return l == null ? Outfit.NONE : l.outfit;
    }

    /** {@link #outfit}, with the head piece they were lent in place of their own: what a games lobby shows of them. */
    public Outfit shown(UUID id) {
        Loaded l = loaded(id);
        return l == null ? Outfit.NONE : shown(l);
    }

    private static Outfit shown(Loaded l) {
        return l.lent == null ? l.outfit : l.outfit.with(l.lent);
    }

    /** How far an online player's goal is. */
    public long goal(UUID id, Goal goal) {
        Loaded l = loaded(id);
        return l == null ? 0 : l.goals.getOrDefault(goal, 0L);
    }

    /** Whether an online player has the unicorn. */
    public boolean ownsUnicorn(UUID id) {
        Loaded l = loaded(id);
        return l != null && l.unicorn;
    }

    /** Whether an online player's unicorn has never come to them yet. */
    public boolean unicornIsNew(UUID id) {
        Loaded l = loaded(id);
        return l != null && l.unicorn && !l.met;
    }

    /** {@code p}'s unicorn has come to them: from now on it comes when it is called. */
    public void metUnicorn(Player p) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null || l.met) {
            return;
        }
        l.met = true;
        try {
            dao.met(p.getUniqueId());
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Unicorn: couldn't remember that " + p.getName() + "'s has come: "
                    + e.getMessage());
        }
    }

    /** The colour of an online player's unicorn's wings. */
    public WingColour wings(UUID id) {
        Loaded l = loaded(id);
        return l == null ? WingColour.PEARL : l.wings;
    }

    /** {@code p}'s unicorn's wings are {@code colour} from now on. @return whether that is written (nothing changes if not) */
    public boolean dyeWings(Player p, WingColour colour) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null || !l.unicorn) {
            return false;
        }
        try {
            dao.wings(p.getUniqueId(), colour.number());
            l.wings = colour;
            return true;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Unicorn: couldn't write the colour of " + p.getName() + "'s unicorn's wings: "
                    + e.getMessage());
            return false;
        }
    }

    /** The Wardrobe's page an online player used last. */
    public WardrobePage page(UUID id) {
        Loaded l = loaded(id);
        return l == null ? WardrobePage.PRINCESS : l.page;
    }

    /** They turned to {@code page}: it is the one the Wardrobe opens at from now on. */
    public void turnPage(Player p, WardrobePage page) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null || l.page == page) {
            return;
        }
        l.page = page;
        try {
            dao.page(p.getUniqueId(), page);
        } catch (SQLException e) {
            plugin.getLogger().warning("Wardrobe: couldn't remember " + p.getName() + "'s page: " + e.getMessage());
        }
    }

    /** Whether dress-up is on for {@code p}: the switch, and their own permission. */
    public boolean on(Player p) {
        return settings.enabled() && p.hasPermission(USE);
    }

    /** What dress-up does for {@code p} where they are now. */
    public Mode mode(Player p) {
        String game = null;
        boolean home = true;
        boolean gamesWorld = false;
        try {
            var games = plugin.games();
            if (games != null) {
                Session s = games.sessions().session(p);
                game = s == null ? null : s.gameId();
            }
            home = Whereabouts.homeFromGames(plugin, p);
            gamesWorld = Whereabouts.gamesWorld(plugin, p.getWorld());
        } catch (RuntimeException e) {
            return Mode.HANDS_OFF; // the Games can't say: touch nothing
        }
        boolean allowed = settings.worlds().isEmpty() ? plugin.sandbox().allowed(p.getWorld())
                : settings.worlds().contains(p.getWorld().getName().toLowerCase(java.util.Locale.ROOT));
        return DressRules.mode(on(p), p.isDead(), game, home, gamesWorld, allowed, settings.showIn());
    }

    // ---- loading -------------------------------------------------------------------------------------------------

    private void load(Player p) {
        try {
            DressDao.Rows rows = dao.load(p.getUniqueId());
            Loaded l = new Loaded();
            l.owned.addAll(rows.owned());
            l.goals.putAll(rows.goals());
            l.unicorn = rows.unicorn();
            l.met = rows.met();
            l.wings = WingColour.of(rows.wings());
            l.page = rows.page();
            Set<String> worn = new TreeSet<>();
            for (String id : rows.worn()) { // only what is still theirs is on
                if (DressRules.owns(DressCatalog.get(id), l.owned)) {
                    worn.add(id);
                }
            }
            l.outfit = Outfit.of(worn);
            players.put(p.getUniqueId(), l);
        } catch (SQLException | RuntimeException e) {
            players.remove(p.getUniqueId());
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't read " + p.getName() + "'s wardrobe; they are"
                    + " not dressed this visit", e);
        }
    }

    // ---- wearing -------------------------------------------------------------------------------------------------

    /** The player's things, as {@link DressRules#reconcile} sees them. */
    private static final class Bag implements DressRules.Things<ItemStack> {
        /** The other places: the 36 bag and hot bar slots, the off hand, the cursor. */
        static final int OFF_HAND = 36;
        static final int CURSOR = 37;
        private final Player player;
        private final PlayerInventory inv;

        Bag(Player player) {
            this.player = player;
            this.inv = player.getInventory();
        }

        @Override
        public ItemStack armour(EquipmentSlot slot) {
            return inv.getItem(slot);
        }

        @Override
        public void armour(EquipmentSlot slot, ItemStack item) {
            inv.setItem(slot, item);
        }

        @Override
        public int others() {
            return CURSOR + 1;
        }

        @Override
        public ItemStack other(int index) {
            return index == CURSOR ? player.getItemOnCursor() : index == OFF_HAND ? inv.getItemInOffHand()
                    : inv.getItem(index);
        }

        @Override
        public void other(int index, ItemStack item) {
            if (index == CURSOR) {
                player.setItemOnCursor(item);
            } else if (index == OFF_HAND) {
                inv.setItemInOffHand(item);
            } else {
                inv.setItem(index, item);
            }
        }

        @Override
        public Facts facts(EquipmentSlot slot, ItemStack item) {
            return DressItems.facts(slot, item, player.getUniqueId());
        }

        @Override
        public ItemStack placeholder(Look look, boolean draws) {
            return DressItems.placeholder(look, draws, player.getUniqueId());
        }

        @Override
        public ItemStack skinned(ItemStack real, Look look, String key) {
            return DressItems.skinned(real, look, key);
        }

        @Override
        public ItemStack unskinned(ItemStack item) {
            return DressItems.unskinned(item);
        }
    }

    /**
     * Look a player over now: at home their armour slots are made to match their outfit, where dress-up isn't on its
     * things are taken out, and in a game nothing is touched. Then they are shown ({@link #view}).
     */
    public void apply(Player p) {
        Loaded l = loaded(p.getUniqueId());
        if (!p.isOnline()) {
            return;
        }
        Mode mode = mode(p);
        if (l == null) { // their wardrobe couldn't be read: not dressed, and a crash's leftovers don't stay on them
            try {
                if (mode == Mode.WORN || mode == Mode.CLEAN) {
                    DressRules.reconcile(new Bag(p), Map.of(), false);
                }
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't tidy " + p.getName(), e);
            }
            return;
        }
        try {
            if (mode == Mode.WORN) {
                DressRules.reconcile(new Bag(p), DressRules.looks(l.outfit), draws(p));
            } else if (mode == Mode.CLEAN) {
                DressRules.reconcile(new Bag(p), Map.of(), false);
            }
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't dress " + p.getName(), e);
        }
        view(p, l, mode);
    }

    /** Look {@code p} over in a tick (one task however many clicks asked). */
    public void later(Player p) {
        later(p, 1L);
    }

    private void later(Player p, long ticks) {
        UUID id = p.getUniqueId();
        if (ticks <= 1L && !pending.add(id)) {
            return;
        }
        try {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                pending.remove(id);
                Player now = Bukkit.getPlayer(id);
                if (now != null) {
                    Loaded l = loaded(id);
                    if (l != null) {
                        armourPutOn(now, l);
                    }
                    apply(now);
                }
            }, Math.max(1L, ticks));
        } catch (RuntimeException e) {
            pending.remove(id); // the plugin is stopping: stop() tidies everyone
        }
    }

    /**
     * Take everything of dress-up's out of {@code p}'s inventory, wherever they are (a quit, the stop, just before
     * Multiverse-Inventories saves). With nothing wanted, {@link DressRules#reconcile} only deletes placeholders and
     * gives restyled armour its own look back, so it is safe on any inventory: a game's kit holds neither, and a
     * player who was in a game has their own things back by the time this runs (the session's quit and stop handling
     * come first), which is exactly the inventory that is about to be saved.
     */
    private void leaveClean(Player p) {
        DressRules.reconcile(new Bag(p), Map.of(), false);
    }

    /**
     * Multiverse-Inventories is about to disable, and saves every online player's things as it does: they are left
     * clean first, so what it saves holds nothing of dress-up's. The Games end their sessions for the same reason at
     * LOWEST, so by now everyone's own things are back. While the server stays up (a reload of that plugin alone) the
     * next look-over dresses everyone again.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPluginDisable(PluginDisableEvent e) {
        if (!DressRules.savesInventories(e.getPlugin().getName())) {
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                leaveClean(p);
            } catch (RuntimeException ex) {
                plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't tidy " + p.getName() + " before "
                        + e.getPlugin().getName() + " saved their things", ex);
            }
        }
    }

    private void sweepAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Loaded l = loaded(p.getUniqueId());
            if (l == null) {
                continue;
            }
            Mode mode = mode(p);
            try {
                if (mode == Mode.WORN) {
                    DressRules.reconcile(new Bag(p), DressRules.looks(l.outfit), draws(p));
                } else if (mode == Mode.CLEAN) {
                    DressRules.reconcile(new Bag(p), Map.of(), false);
                }
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't look over " + p.getName(), e);
            }
        }
        if (mirror != null) {
            mirror.second();
        }
        if (houses != null) {
            houses.second();
        }
    }

    /** Every other tick: what moves in the mirrors. */
    private void mirrors() {
        houses.tick();
        mirror.tick();
    }

    /**
     * Put {@code piece} on. @return null when it is on, else why not
     */
    public String wear(Player p, Piece piece) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return "Your wardrobe isn't ready yet. Try again in a moment.";
        }
        if (!on(p)) {
            return "The Wardrobe is closed.";
        }
        String no = DressRules.wearRefusal(piece, l.owned);
        if (no != null) {
            return no;
        }
        if (piece.kind() == Kind.HEAD && mode(p) == Mode.WORN) {
            takeOffPrizeHat(p); // a Prize Counter hat on the head makes way (it stays in My Looks)
        }
        if (piece.kind() == Kind.HEAD) {
            unlend(p.getUniqueId()); // her own choice shows
        }
        return change(p, l, l.outfit.with(piece));
    }

    /**
     * Show {@code head} on {@code p} for the rest of a visit, in place of whatever is on their head: only where an outfit is
     * shown by packets ({@link Mode#SHOWN}), never at home, and nothing is written. It ends with {@link #unlend}, when they
     * put a crown on or take one off in the Wardrobe, and when they log off. @return whether it shows here
     */
    public boolean lend(Player p, Piece head) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null || head == null || head.kind() != Kind.HEAD || mode(p) != Mode.SHOWN) {
            return false;
        }
        l.lent = head;
        view(p, l, Mode.SHOWN);
        return true;
    }

    /** What was lent goes back: their own crown (or none) shows again. */
    public void unlend(UUID id) {
        Loaded l = loaded(id);
        if (l == null || l.lent == null) {
            return;
        }
        l.lent = null;
        Player p = Bukkit.getPlayer(id);
        if (p != null) {
            view(p, l, mode(p));
        }
    }

    /** Take the piece of {@code kind} off. @return null when done, else why not */
    public String takeOff(Player p, Kind kind) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return "Your wardrobe isn't ready yet. Try again in a moment.";
        }
        if (kind == Kind.HEAD) {
            unlend(p.getUniqueId());
        }
        return change(p, l, l.outfit.without(kind));
    }

    /** Take everything off. @return null when done, else why not */
    public String takeOffAll(Player p) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return "Your wardrobe isn't ready yet. Try again in a moment.";
        }
        unlend(p.getUniqueId());
        return change(p, l, Outfit.NONE);
    }

    private String change(Player p, Loaded l, Outfit next) {
        if (next.equals(l.outfit)) {
            return null;
        }
        try {
            dao.wear(p.getUniqueId(), next);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't save " + p.getName() + "'s outfit", e);
            return "That couldn't be saved. Tell an admin.";
        }
        l.outfit = next;
        apply(p);
        if (mirror != null) {
            mirror.changed(p);
        }
        return null;
    }

    /** A Prize Counter hat (a bound key) on the head comes off the way My Looks takes it off. */
    private void takeOffPrizeHat(Player p) {
        try {
            ItemStack head = p.getInventory().getHelmet();
            if (head == null || head.getType().isAir() || Keys.BOUND_TO == null || Keys.TOKEN_PRIZE == null) {
                return;
            }
            var pdc = head.getPersistentDataContainer();
            String id = pdc.has(Keys.BOUND_TO, PersistentDataType.STRING)
                    ? pdc.get(Keys.TOKEN_PRIZE, PersistentDataType.STRING) : null;
            if (id != null && plugin.looks() != null) {
                plugin.looks().takeOff(p, id);
            }
        } catch (RuntimeException e) {
            // it stays on: the crown shows when the head is free
        }
    }

    // ---- getting -------------------------------------------------------------------------------------------------

    /** Buy {@code piece} with tokens: one charge, the row with it. */
    public Buy buy(Player p, Piece piece) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null || !on(p)) {
            return Buy.FAILED;
        }
        int price = settings.price(piece);
        Buy pre = DressRules.buyCheck(piece, price, l.owned);
        if (pre != null) {
            return pre;
        }
        try {
            Buy b = dao.buy(p.getUniqueId(), piece.id(), price, "Wardrobe: " + piece.name(),
                    plugin.clock().nowMillis());
            if (b == Buy.BOUGHT || b == Buy.OWNED) {
                l.owned.add(piece.id());
            }
            return b;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: " + p.getName() + "'s buy of " + piece.id()
                    + " couldn't be written; nothing charged", e);
            return Buy.FAILED;
        }
    }

    /** Buy the unicorn with tokens ({@code price} from {@code unicorn.price}): one charge, the row with it. */
    public Buy buyUnicorn(Player p, int price) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return Buy.FAILED;
        }
        if (l.unicorn) {
            return Buy.OWNED;
        }
        if (price <= 0) {
            return Buy.NOT_SOLD;
        }
        try {
            Buy b = dao.buyUnicorn(p.getUniqueId(), price, plugin.clock().nowMillis());
            if (b == Buy.BOUGHT || b == Buy.OWNED) {
                l.unicorn = true;
            }
            return b;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Unicorn: " + p.getName() + "'s buy couldn't be written; nothing"
                    + " charged", e);
            return Buy.FAILED;
        }
    }

    /**
     * An admin's give or take of a piece, for a player online or not. @return whether anything changed
     */
    public boolean give(UUID id, Piece piece, boolean owned) throws SQLException {
        if (piece.starter()) {
            return false; // everyone's, always
        }
        boolean changed = dao.own(id, piece.id(), owned);
        Loaded l = loaded(id);
        if (l != null) {
            if (owned) {
                l.owned.add(piece.id());
            } else {
                l.owned.remove(piece.id());
                if (l.outfit.has(piece)) {
                    l.outfit = l.outfit.without(piece.kind());
                }
            }
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                apply(p);
            }
        }
        return changed;
    }

    /** An admin's give or take of the unicorn. @return whether anything changed */
    public boolean giveUnicorn(UUID id, boolean owned) throws SQLException {
        boolean changed = dao.unicorn(id, owned);
        Loaded l = loaded(id);
        if (l != null) {
            l.unicorn = owned;
            l.met &= owned;
            if (!owned) {
                l.wings = WingColour.PEARL;
            }
        }
        return changed;
    }

    /** What an offline (or any) player's rows say, straight from the database (for the admin's status). */
    public DressDao.Rows rows(UUID id) throws SQLException {
        return dao.load(id);
    }

    // ---- goals ---------------------------------------------------------------------------------------------------

    /** Count {@code by} towards {@code goal} for {@code p}: only while its piece isn't theirs yet. */
    public void count(Player p, Goal goal, int by) {
        if (tally(p, goal, by)) {
            earned(p, DressCatalog.earnedBy(goal));
        }
    }

    /**
     * {@link #count} without the fuss: a piece that is earned with this is theirs and written down, but nobody is told and
     * it isn't put on until {@link #earned} says so (a moment later, when a crowning is over). @return whether it was earned
     */
    public boolean tally(Player p, Goal goal, int by) {
        Loaded l = loaded(p.getUniqueId());
        Piece prize = DressCatalog.earnedBy(goal);
        if (l == null || prize == null || !on(p) || DressRules.owns(prize, l.owned)) {
            return false;
        }
        long now = l.goals.merge(goal, (long) by, Long::sum);
        l.unsaved.merge(goal, (long) by, Long::sum);
        if (!DressRules.reached(now, settings.target(goal))) {
            if (goal.rare()) {
                flush(p.getUniqueId()); // a whole hunt, party or ball each: written down at once
            }
            return false;
        }
        flush(p.getUniqueId());
        try {
            dao.own(p.getUniqueId(), prize.id(), true);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't give " + p.getName() + " the " + prize.name()
                    + " (earned); it is given at the next count", e);
            return false;
        }
        l.owned.add(prize.id());
        return true;
    }

    /** The moment a goal's piece is earned: a title, a jingle, sparkles, and it goes on where it belongs. */
    public void earned(Player p, Piece prize) {
        earned(p, prize, DressRules.goesOn(prize, outfit(p.getUniqueId())));
    }

    /** {@link #earned(Player, Piece)}, and whether it goes on by itself is said. */
    public void earned(Player p, Piece prize, boolean on) {
        p.showTitle(Title.title(Text.of("&d✦ " + prize.name() + " ✦"), Text.of("&fIt's yours!"),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))));
        p.sendMessage(Text.of("&dYou earned the " + prize.name() + "! &7It is in your wardrobe (/hcm wardrobe)."));
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        sparkle(p);
        if (on) {
            wear(p, prize);
        }
    }

    /** A puff of sparkles round a player (a piece put on, a piece earned). */
    public static void sparkle(Player p) {
        try {
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1.1, 0), 14, 0.35, 0.6, 0.35, 0.02);
            p.getWorld().spawnParticle(Particle.WAX_OFF, p.getLocation().add(0, 1.3, 0), 10, 0.4, 0.6, 0.4, 0);
        } catch (RuntimeException e) {
            // no sparkles
        }
    }

    private void flush(UUID id) {
        Loaded l = loaded(id);
        if (l == null || l.unsaved.isEmpty()) {
            return;
        }
        for (Map.Entry<Goal, Long> e : new ArrayList<>(l.unsaved.entrySet())) {
            try {
                dao.addGoal(id, e.getKey(), e.getValue());
                l.unsaved.remove(e.getKey());
            } catch (SQLException ex) {
                plugin.getLogger().warning("Wardrobe: couldn't write a goal's count: " + ex.getMessage());
            }
        }
    }

    private void flushAll() {
        for (UUID id : new ArrayList<>(players.keySet())) {
            flush(id);
        }
    }

    // ---- showing (equipment packets) -----------------------------------------------------------------------------

    private void viewAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Loaded l = loaded(p.getUniqueId());
            if (l != null && (l.overridden || !shown(l).empty())) {
                view(p, l, mode(p));
            }
        }
        if (mirror != null) {
            mirror.view();
        }
    }

    /**
     * Show {@code p}'s outfit to whoever should see something other than what is in the armour slots: in a games lobby
     * everyone (the slots are the game's), at home only a viewer whose pack look differs from the wearer's.
     */
    private void view(Player p, Loaded l, Mode mode) {
        if (plugin.emotes() != null && plugin.emotes().acts(p.getUniqueId())) {
            return; // a figure stands in their place: clothes sent now would stand there empty
        }
        Map<EquipmentSlot, Look> looks = DressRules.looks(mode == Mode.SHOWN ? shown(l) : l.outfit);
        boolean hidden = p.getGameMode() == GameMode.SPECTATOR || p.isInvisible()
                || p.hasPotionEffect(PotionEffectType.INVISIBILITY);
        boolean sent = false;
        Set<UUID> sentNow = new HashSet<>();
        if (mode == Mode.SHOWN && !hidden && !looks.isEmpty()) {
            for (Player viewer : p.getTrackedBy()) {
                sent |= send(viewer, p, shownTo(p, looks, draws(viewer)));
            }
            if (p.getGameMode() != GameMode.CREATIVE) { // a creative client would make its picture of the slot real
                sent |= send(p, p, shownTo(p, looks, draws(p)));
            }
        } else if (mode == Mode.WORN && !looks.isEmpty()) {
            boolean mine = draws(p);
            Map<EquipmentSlot, ItemStack> real = null;
            for (Player viewer : p.getTrackedBy()) {
                boolean theirs = draws(viewer);
                switch (DressRules.showAtHome(mine, theirs, l.sentTo.contains(viewer.getUniqueId()))) {
                    case LOOK -> {
                        if (send(viewer, p, seenBy(p, looks, theirs))) {
                            sentNow.add(viewer.getUniqueId());
                            sent = true;
                        }
                    }
                    case REAL -> {
                        // their pack came (or went) since: while anyone else is still sent the other look, the
                        // all-or-nothing restore below never runs, so this viewer gets the real slots themselves
                        if (real == null) {
                            real = real(p);
                        }
                        send(viewer, p, real);
                    }
                    default -> {
                    }
                }
            }
        }
        if (!sent && l.overridden) {
            restore(p);
        }
        l.overridden = sent;
        l.sentTo.clear();
        l.sentTo.addAll(sentNow);
    }

    /** In a games lobby: a look for every armour slot the game leaves empty. */
    private static Map<EquipmentSlot, ItemStack> shownTo(Player wearer, Map<EquipmentSlot, Look> looks,
                                                         boolean viewerDraws) {
        Map<EquipmentSlot, ItemStack> out = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : DressRules.SLOTS) {
            ItemStack real = wearer.getInventory().getItem(slot);
            if (real != null && !real.getType().isAir()) {
                continue; // the game's own gear shows
            }
            Look look = looks.get(slot);
            ItemStack shown = look == null ? null : DressItems.placeholder(look, viewerDraws, wearer.getUniqueId());
            // an empty slot with nothing to show is sent empty: it may have shown a piece that was just taken off
            out.put(slot, shown == null ? new ItemStack(Material.AIR) : shown);
        }
        return out;
    }

    /** At home: what a viewer whose pack look differs from the wearer's sees in each armour slot dress-up dressed. */
    private static Map<EquipmentSlot, ItemStack> seenBy(Player wearer, Map<EquipmentSlot, Look> looks,
                                                        boolean viewerDraws) {
        Map<EquipmentSlot, ItemStack> out = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : DressRules.SLOTS) {
            ItemStack real = wearer.getInventory().getItem(slot);
            Facts f = DressItems.facts(slot, real, wearer.getUniqueId());
            Look look = looks.get(slot);
            if (f.state() == State.PLACEHOLDER) {
                ItemStack shown = look == null ? null
                        : DressItems.placeholder(look, viewerDraws, wearer.getUniqueId());
                out.put(slot, shown == null ? new ItemStack(Material.AIR) : shown);
            } else if (f.state() == State.SKINNED && !viewerDraws) {
                out.put(slot, DressItems.unskinned(real));
            } else if (f.state() == State.ARMOUR && viewerDraws && look != null
                    && look.skinKey(f.trimmed()) != null) {
                out.put(slot, DressItems.skinned(real, look, look.skinKey(f.trimmed())));
            } else if (f.state() == State.EMPTY && viewerDraws) {
                // wings alone: nothing is in the slot of a wearer without the pack, and a viewer with it sees them;
                // any other empty slot is sent empty (it may have shown wings that were just taken off)
                ItemStack shown = look == null || look.standIn() ? null
                        : DressItems.placeholder(look, true, wearer.getUniqueId());
                out.put(slot, shown == null ? new ItemStack(Material.AIR) : shown);
            }
        }
        return out;
    }

    /**
     * What is on {@code p}'s four armour slots as a viewer who draws the pack ({@code viewerDraws}) or doesn't sees it: a
     * reflection's clothes. At home that is what is really there, in the viewer's look; where an outfit is only shown by
     * packets, that outfit over the slots that are empty. An empty slot is air, never left out.
     */
    public Map<EquipmentSlot, ItemStack> asSeen(Player p, boolean viewerDraws) {
        Map<EquipmentSlot, ItemStack> out = real(p);
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return out;
        }
        Mode mode = mode(p);
        if (mode == Mode.SHOWN) {
            out.putAll(shownTo(p, DressRules.looks(shown(l)), viewerDraws));
        } else if (mode == Mode.WORN && viewerDraws != draws(p)) {
            out.putAll(seenBy(p, DressRules.looks(l.outfit), viewerDraws));
        }
        return out;
    }

    /** What {@code p} has on as whoever draws the pack sees it, for a figure made like them (a snow angel's). */
    public Worn worn(Player p) {
        return Worn.of(asSeen(p, true));
    }

    /** Send {@code viewer} what {@code subject} wears in these slots. @return whether anything was sent */
    static boolean send(Player viewer, LivingEntity subject, Map<EquipmentSlot, ItemStack> items) {
        if (items.isEmpty() || !viewer.isOnline()) {
            return false;
        }
        try {
            viewer.sendEquipmentChange(subject, items);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** What is really in {@code p}'s four armour slots (an empty one as air). */
    private static Map<EquipmentSlot, ItemStack> real(Player p) {
        Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : DressRules.SLOTS) {
            ItemStack it = p.getInventory().getItem(slot);
            real.put(slot, it == null ? new ItemStack(Material.AIR) : it);
        }
        return real;
    }

    /** Everyone is shown what is really in {@code p}'s armour slots again. */
    private void restore(Player p) {
        Map<EquipmentSlot, ItemStack> real = real(p);
        for (Player viewer : p.getTrackedBy()) {
            send(viewer, p, real);
        }
        p.updateInventory();
    }

    // ---- events: coming and going ----------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        load(e.getPlayer());
        later(e.getPlayer(), JOIN_DELAY);
        later(e.getPlayer(), JOIN_AGAIN);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        try {
            flush(p.getUniqueId());
            leaveClean(p); // loaded or not, in a game or not: by MONITOR a game has put their own things back
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't tidy " + p.getName() + " at their quit", ex);
        }
        players.remove(p.getUniqueId());
        pending.remove(p.getUniqueId());
        if (mirror != null) {
            mirror.gone(p.getUniqueId());
        }
    }

    /**
     * A death, before anything else reads it: no placeholder is ever dropped, and restyled armour drops (or stays, or
     * goes into a grave) with its own look. The outfit goes on again at the respawn.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent e) {
        try {
            ListIterator<ItemStack> it = e.getDrops().listIterator();
            while (it.hasNext()) {
                ItemStack drop = it.next();
                Facts f = DressItems.facts(null, drop, null);
                if (f.state() == State.PLACEHOLDER) {
                    it.remove();
                } else if (f.state() == State.SKINNED) {
                    it.set(DressItems.unskinned(drop));
                }
            }
            // the inventory too: a death that keeps it (or a grave made from it) must find nothing of dress-up's
            DressRules.reconcile(new Bag(e.getEntity()), Map.of(), false);
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't tidy " + e.getEntity().getName()
                    + "'s things at their death", ex);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        later(e.getPlayer(), 2L);
        later(e.getPlayer(), JOIN_AGAIN);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        later(e.getPlayer(), JOIN_DELAY);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameMode(PlayerGameModeChangeEvent e) {
        later(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmour(PlayerArmorChangeEvent e) {
        if (loaded(e.getPlayer().getUniqueId()) != null) {
            later(e.getPlayer());
        }
    }

    /** Someone starts to see a dressed player (or the mirror's figure): they are shown the right look a tick later. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent e) {
        Entity seen = e.getEntity();
        if (seen instanceof Player p) {
            Loaded l = loaded(p.getUniqueId());
            if (l != null && !shown(l).empty()) {
                later(p);
            }
        } else if (mirror != null && mirror.is(seen)) {
            mirror.viewSoon();
        }
    }

    // ---- events: the armour slots ----------------------------------------------------------------------------------

    private static EquipmentSlot armourSlotOf(int slot) {
        return switch (slot) {
            case 39 -> EquipmentSlot.HEAD;
            case 38 -> EquipmentSlot.CHEST;
            case 37 -> EquipmentSlot.LEGS;
            case 36 -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    /**
     * A click, before the game acts on it. On a piece that is on at home it takes the piece off ({@link DressRules#click}):
     * nothing is picked up, the piece is back in the Wardrobe, and real armour that was under it shows. Real armour on its
     * way into the slot (from the cursor, by a number key or the off-hand key, by a shift-click) finds the slot empty, or
     * the armour there with its own look back, and the game does the rest; what it would have been hidden by comes off a
     * tick later ({@link #armourPutOn}).
     *
     * <p>In creative mode the client moves things about by itself and only says what is in a slot now, so a piece it took
     * away arrives as "this slot is empty", and the picture of it on its cursor goes a tick later ({@link #clearPicture}).
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        PlayerInventory inv = p.getInventory();
        try {
            EquipmentSlot slot = e.getClickedInventory() == inv ? armourSlotOf(e.getSlot()) : null;
            if (slot != null) {
                onArmourClick(e, p, slot);
            } else if (e.getClick() == ClickType.SHIFT_LEFT || e.getClick() == ClickType.SHIFT_RIGHT) {
                // a shift-click on armour in the player's own inventory screen puts it on
                ItemStack moving = e.getCurrentItem();
                EquipmentSlot to = DressItems.wornOn(moving);
                if (to != null && e.getView().getTopInventory().getType() == InventoryType.CRAFTING
                        && !DressItems.isPlaceholder(moving) && DressItems.free(inv.getItem(to))) {
                    if (DressItems.isPlaceholder(inv.getItem(to))) {
                        inv.setItem(to, null);
                    }
                    coming(p, to, moving);
                }
            }
            // a placeholder anywhere it shouldn't be is never moved by hand; the look-over deletes it
            if (slot == null && DressItems.isPlaceholder(e.getCurrentItem())) {
                e.setCancelled(true);
                clearPicture(e, p);
            } else if (slot == null && e instanceof InventoryCreativeEvent) {
                onReport(e, p);
            }
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: a click by " + p.getName() + " couldn't be read", ex);
        }
        if (loaded(p.getUniqueId()) != null) {
            later(p);
        }
    }

    /** A creative client says that something is in the bag now, or dropped: {@link DressRules#report}. */
    private void onReport(InventoryClickEvent e, Player p) {
        ItemStack said = e.getCursor();
        State what = DressItems.facts(null, said, p.getUniqueId()).state();
        if (what != State.PLACEHOLDER && what != State.SKINNED) {
            return;
        }
        Loaded l = loaded(p.getUniqueId());
        int age = l == null ? Integer.MAX_VALUE : Bukkit.getCurrentTick() - l.swapped;
        ItemStack there = e.getClickedInventory() == p.getInventory() ? e.getCurrentItem() : null;
        boolean cameFrom = age <= SWAP_TICKS && l.swappedIn != null && there != null && there.isSimilar(l.swappedIn)
                && there.getAmount() == l.swappedIn.getAmount();
        boolean out = age <= CARRY_TICKS && l.swappedOut != null && said.isSimilar(l.swappedOut);
        switch (DressRules.report(what, cameFrom, out)) {
            case LEAVE -> l.swappedOut = null; // once
            case EMPTY -> {
                e.setCancelled(true);
                p.getInventory().setItem(e.getSlot(), null);
                l.swappedIn = null;
                clearPicture(e, p);
            }
            default -> {
                e.setCancelled(true);
                clearPicture(e, p);
            }
        }
    }

    /**
     * A creative client picks a piece up on its own cursor before it asks, and a refusal alone leaves the picture there:
     * its whole inventory is sent again, cursor and all, once the click is over.
     */
    private void clearPicture(InventoryClickEvent e, Player p) {
        if (e instanceof InventoryCreativeEvent) {
            Bukkit.getScheduler().runTask(plugin, p::updateInventory);
        }
    }

    /** A click on one of the four armour slots. */
    private void onArmourClick(InventoryClickEvent e, Player p, EquipmentSlot slot) {
        PlayerInventory inv = p.getInventory();
        ItemStack there = inv.getItem(slot);
        ItemStack with = switch (e.getClick()) {
            case NUMBER_KEY -> e.getHotbarButton() >= 0 ? inv.getItem(e.getHotbarButton()) : null;
            case SWAP_OFFHAND -> inv.getItemInOffHand();
            case LEFT, RIGHT, CREATIVE, MIDDLE, DOUBLE_CLICK -> e.getCursor();
            default -> null; // a shift-click and the drop key bring nothing
        };
        boolean bringing = with != null && !with.getType().isAir() && with.getAmount() > 0;
        if (e instanceof InventoryCreativeEvent && bringing && there != null && with.isSimilar(there)) {
            // the creative screen saying what is in the slot already: nobody moved anything
            if (DressItems.isPlaceholder(there)) {
                e.setCancelled(true);
            }
            return;
        }
        boolean fits = bringing && !DressItems.isPlaceholder(with) && DressItems.wornOn(with) == slot;
        State have = DressItems.facts(slot, there, p.getUniqueId()).state();
        switch (DressRules.click(have, bringing, fits)) {
            case MAKE_WAY -> {
                Loaded l = loaded(p.getUniqueId());
                if (e instanceof InventoryCreativeEvent && l != null) { // it reports the other half of the swap by itself
                    l.swappedIn = with.clone();
                    l.swappedOut = have == State.SKINNED ? there.clone() : null;
                    l.swapped = Bukkit.getCurrentTick();
                }
                inv.setItem(slot, have == State.PLACEHOLDER ? null : DressItems.unskinned(there));
                if (have == State.PLACEHOLDER) { // the client swapped by itself: the piece is on its cursor now
                    clearPicture(e, p);
                }
            }
            case REFUSE -> e.setCancelled(true);
            case TAKE_OFF -> {
                e.setCancelled(true);
                takeOffByHand(p, slot);
                clearPicture(e, p);
            }
            default -> {
            }
        }
        if (fits) {
            coming(p, slot, with);
        }
    }

    /**
     * The piece that shows in {@code slot} was clicked at home: it goes back to the Wardrobe with a soft sound, and stays
     * there until it is put on again. (Anywhere but at home a placeholder is a crash's leftover: the look-over's.)
     */
    private void takeOffByHand(Player p, EquipmentSlot slot) {
        Loaded l = loaded(p.getUniqueId());
        Kind kind = l == null ? null : DressRules.offAt(slot, l.outfit);
        if (kind == null || mode(p) != Mode.WORN) {
            return;
        }
        Piece piece = l.outfit.get(kind);
        String no = takeOff(p, kind);
        if (no != null) {
            p.sendActionBar(Text.of("&d" + no));
            return;
        }
        chime(p, false);
        p.sendActionBar(Text.of("&dBack in your Wardrobe: " + piece.name()));
    }

    /** {@code item}, real armour, is about to be put on in {@code slot} by hand: looked at again in a tick. */
    private void coming(Player p, EquipmentSlot slot, ItemStack item) {
        Loaded l = loaded(p.getUniqueId());
        if (l != null && DressRules.offAt(slot, l.outfit) != null) {
            ItemStack one = DressItems.unskinned(item);
            one.setAmount(1);
            l.coming.put(slot, one);
        }
    }

    /**
     * What was put on last is what shows: real armour (or an elytra, a pumpkin) that really went on by hand since the last
     * tick sends the pieces it would be hidden by back to the Wardrobe. Armour that comes any other way (a grave handing
     * it back) leaves the outfit as it was.
     */
    private void armourPutOn(Player p, Loaded l) {
        if (l.coming.isEmpty()) {
            return;
        }
        Map<EquipmentSlot, ItemStack> coming = new EnumMap<>(l.coming);
        l.coming.clear();
        if (mode(p) != Mode.WORN) {
            return;
        }
        List<String> off = new ArrayList<>();
        Outfit next = l.outfit;
        for (Map.Entry<EquipmentSlot, ItemStack> c : coming.entrySet()) {
            ItemStack now = p.getInventory().getItem(c.getKey());
            if (now == null || now.getType().isAir() || DressItems.isPlaceholder(now)
                    || !DressItems.unskinned(now).isSimilar(c.getValue())) {
                continue; // it never went on
            }
            for (Kind kind : DressRules.hiding(c.getKey())) {
                if (next.get(kind) != null) {
                    off.add(next.get(kind).name());
                    next = next.without(kind);
                }
            }
        }
        if (!off.isEmpty() && change(p, l, next) == null) {
            p.sendActionBar(Text.of("&dBack in your Wardrobe: " + String.join(", ", off)));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrag(InventoryDragEvent e) {
        if (e.getWhoClicked() instanceof Player p && loaded(p.getUniqueId()) != null) {
            later(p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        if (e.getPlayer() instanceof Player p && loaded(p.getUniqueId()) != null) {
            later(p);
        }
    }

    /**
     * Armour put on from the hand (a right-click swaps it with what is on): a placeholder makes way first, and what the
     * armour would be hidden by comes off a tick later if it really went on (a tap on a chest only opens the chest).
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player p = e.getPlayer();
        try {
            EquipmentSlot slot = DressItems.wornOn(e.getItem());
            if (slot == null || DressItems.isPlaceholder(e.getItem())) {
                return;
            }
            ItemStack there = p.getInventory().getItem(slot);
            Facts f = DressItems.facts(slot, there, p.getUniqueId());
            if (f.state() == State.SKINNED && DressItems.unskinned(there).isSimilar(e.getItem())) {
                return; // the same armour as is on already: the game swaps nothing, and nothing comes off
            }
            if (f.state() == State.PLACEHOLDER) {
                p.getInventory().setItem(slot, null);
            } else if (f.state() == State.SKINNED) {
                p.getInventory().setItem(slot, DressItems.unskinned(there));
            }
            coming(p, slot, e.getItem());
            if (loaded(p.getUniqueId()) != null) {
                later(p);
            }
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: " + p.getName() + "'s use couldn't be read", ex);
        }
    }

    /** Nothing of dress-up's is ever a dropped item. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(PlayerDropItemEvent e) {
        try {
            ItemStack stack = e.getItemDrop().getItemStack();
            Facts f = DressItems.facts(null, stack, null);
            if (f.state() == State.PLACEHOLDER) {
                e.getItemDrop().remove();
            } else if (f.state() == State.SKINNED) {
                e.getItemDrop().setItemStack(DressItems.unskinned(stack));
            }
        } catch (RuntimeException ex) {
            // the drop goes as it is; the next look-over of whoever picks it up cleans it
        }
    }

    /**
     * A paper crown is no hard hat: the quarter the game takes off a falling anvil, block or dripstone for anything on
     * the head is put back when that is only a placeholder. A real helmet restyled as a crown keeps what it gives. LOW,
     * so whoever changes or refuses the damage after this sees the true number.
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFallingBlock(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !DamageTypeTags.DAMAGES_HELMET.isTagged(
                e.getDamageSource().getDamageType()) || !DressItems.isPlaceholder(p.getInventory().getHelmet())) {
            return;
        }
        // the first half of the moment after a hit, the game counts only what the new one adds to the last
        boolean again = p.getNoDamageTicks() > p.getMaximumNoDamageTicks() / 2.0f;
        e.setDamage(DressRules.asBareHeaded(e.getDamage(), again ? p.getLastDamage() : 0));
    }

    // ---- events: the goals -----------------------------------------------------------------------------------------

    /** The tall flowers (the small ones are a tag). */
    private static final Set<Material> TALL = Set.of(Material.SUNFLOWER, Material.LILAC, Material.ROSE_BUSH,
            Material.PEONY);

    private boolean countsHere(Player p) {
        return loaded(p.getUniqueId()) != null && mode(p) == Mode.WORN;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPick(BlockBreakEvent e) {
        Material type = e.getBlock().getType();
        if ((Tag.SMALL_FLOWERS.isTagged(type) || TALL.contains(type)) && countsHere(e.getPlayer())) {
            count(e.getPlayer(), Goal.FLOWERS, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFeed(EntityEnterLoveModeEvent e) {
        if (e.getHumanEntity() instanceof Player p && countsHere(p)) {
            count(p, Goal.ANIMALS, 1);
        }
    }

    /** A fish on the line (no treasure and no old boot). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() == PlayerFishEvent.State.CAUGHT_FISH && e.getCaught() instanceof Item caught
                && Tag.ITEMS_FISHES.isTagged(caught.getItemStack().getType()) && countsHere(e.getPlayer())) {
            count(e.getPlayer(), Goal.FISH, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJump(PlayerJumpEvent e) {
        Loaded l = loaded(e.getPlayer().getUniqueId());
        if (l != null && !DressRules.owns(DressCatalog.earnedBy(Goal.JUMPS), l.owned) && countsHere(e.getPlayer())) {
            count(e.getPlayer(), Goal.JUMPS, 1);
        }
    }

    // ---- events: the mirror's parts --------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onTap(PlayerInteractEntityEvent e) {
        if (houses != null && houses.is(e.getRightClicked())) {
            e.setCancelled(true);
            if (e.getHand() == EquipmentSlot.HAND) {
                houses.tapped(e.getRightClicked(), e.getPlayer());
            }
            return;
        }
        if (mirror != null && mirror.is(e.getRightClicked())) {
            e.setCancelled(true);
            if (e.getHand() == EquipmentSlot.HAND) {
                mirror.tapped(e.getPlayer());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onHit(EntityDamageByEntityEvent e) {
        if (houses != null && houses.hit(e.getEntity(), e.getDamager() instanceof Player p ? p : null)) {
            e.setCancelled(true);
            return;
        }
        if (mirror != null && mirror.is(e.getEntity())) {
            e.setCancelled(true);
            if (e.getDamager() instanceof Player p) {
                mirror.tapped(p);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onHurt(EntityDamageEvent e) {
        if (ClubMirror.ours(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    /** One of the mirror's parts that loads with a chunk is a leftover (they are never saved): removed. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) {
            if (ClubMirror.ours(en) && (mirror == null || !mirror.is(en)) && (houses == null || !houses.is(en))) {
                en.remove();
            }
        }
    }

    private void sweepLeftovers() {
        int n = 0;
        for (var w : Bukkit.getWorlds()) {
            for (Entity en : w.getEntities()) {
                if (ClubMirror.ours(en)) {
                    en.remove();
                    n++;
                }
            }
        }
        if (n > 0) {
            plugin.getLogger().info("Wardrobe: removed " + n + " leftover part(s) of a mirror.");
        }
    }

    /** One line for an admin: what {@code p} has on and how dress-up treats them here. */
    public String statusLine(Player p) {
        Loaded l = loaded(p.getUniqueId());
        if (l == null) {
            return p.getName() + ": not loaded";
        }
        return p.getName() + ": " + (l.outfit.empty() ? "nothing on" : "wearing " + String.join(", ", l.outfit.ids()))
                + "; here: " + mode(p).name().toLowerCase(java.util.Locale.ROOT) + (draws(p) ? ", the pack's look"
                : ", the vanilla stand-ins");
    }

    /** Sounds for the Wardrobe's screen. */
    public static void chime(Player p, boolean on) {
        p.playSound(p.getLocation(), on ? Sound.BLOCK_AMETHYST_BLOCK_CHIME : Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.8f,
                on ? 1.3f : 1f);
    }
}
