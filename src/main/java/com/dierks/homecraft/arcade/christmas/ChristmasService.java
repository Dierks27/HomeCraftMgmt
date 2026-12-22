package com.dierks.homecraft.arcade.christmas;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.arcade.christmas.ChristmasRules.Seen;
import com.dierks.homecraft.config.ChristmasConfig.Christmas;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.PlayGate;
import com.dierks.homecraft.games.RewardKind;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.event.Announcer;
import com.dierks.homecraft.games.gen.NewCoursesNudge;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.storage.AchievementDao;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Christmas (0.62.0; the owner: "I don't know if something was supposed to happen for Christmas, but nothing has
 * happened for events or anything like that on the server"): the dates, the presents, Santa's candy canes and the lines
 * in chat. The Clubhouse draws it all ({@code ClubChristmas}: the tree, the stockings, the presents, Santa, the snow) and
 * asks here what is up now ({@link #view}), and hands its taps here.
 *
 * <ul>
 *   <li><b>A present each.</b> From Christmas morning (local midnight) to {@code presents_to}, a present under the tree
 *   for each player seen in the last {@code recent_days} days (at most {@code max_players}, more as people come on).
 *   Tapping yours opens it, once a Christmas, kept in {@code player_counters} so a restart can't give it twice: a
 *   Christmas Star to keep and {@code present_tokens} tokens (a one-time reward row: never paid twice).</li>
 *   <li><b>Santa's candy canes.</b> The first a player gets each Christmas is the Candy Cane Keepsake (with
 *   {@code keepsake_tokens}, once); after that up to {@code canes_per_day} Candy Canes a day to eat. Eating one gives
 *   Speed I for {@code cane_speed_seconds}, and nothing else ({@link #onEat}).</li>
 *   <li><b>The lines in chat.</b> One on Christmas morning and one when Santa comes, each with a clickable "Go to the
 *   Clubhouse", to whoever Race Night's lines would reach ({@link Announcer#hears}: news on, allowed to play, in a
 *   world games are played in, not in a game); never before {@code announce_from_hour}.</li>
 *   <li><b>Trying it early.</b> An admin's preview ({@code /hcm christmas preview 12-25}) moves Christmas's clock (only
 *   Christmas's) to that day; Santa can be called or sent away ({@code santa now|stop}). Anything given in a
 *   preview, and Santa's candy canes when he is called outside his visit, is marked under the edition
 *   {@value ChristmasRules#TEST} and pays no tokens. A present opened while Santa is only called is a real one.</li>
 * </ul>
 * Main thread only.
 */
public final class ChristmasService implements Listener {

    /** What a tap on your present did. */
    public enum Open { OPENED, ALREADY, NO_ROOM, NOT_NOW, NOT_LISTED, TROUBLE }

    /** What a tap on Santa did. */
    public enum Gift { KEEPSAKE, CANE, ENOUGH, NO_ROOM, NOT_NOW, TROUBLE }

    /**
     * Christmas as the Clubhouse draws it now.
     *
     * @param decorations the Clubhouse is decorated
     * @param presents    the presents are under the tree
     * @param santa       Santa is visiting
     * @param edition     what the presents are marked under now ({@link #presentEdition})
     * @param year        the Christmas's year (on its items)
     * @param listed      who has a stocking and a present, in name order
     * @param unopened    whose present is still under the tree
     */
    public record View(boolean decorations, boolean presents, boolean santa, String edition, int year,
                       List<Seen> listed, Set<UUID> unopened) {
        /** Nothing of Christmas. */
        public static final View NONE = new View(false, false, false, "", 0, List.of(), Set.of());

        /** The name on a player's stocking and present, or {@code null}. */
        public String nameOf(UUID id) {
            for (Seen s : listed) {
                if (s.id().equals(id)) {
                    return s.name();
                }
            }
            return null;
        }
    }

    /** The lines in chat, and the link they carry. */
    static final String MORNING_LINE = "&c&lMerry Christmas! &fThere's a present for everyone under the Clubhouse tree. ";
    static final String SANTA_LINE = "&c&lHo ho ho! &fSanta is at the Clubhouse with candy canes! ";
    static final String PRESENT_NUDGE = "&fThere's a present with your name on it under the Clubhouse tree! ";
    static final String LINK = "&a&l[Go to the Clubhouse]";
    static final String LINK_HOVER = "&7Click to go to the Clubhouse";
    static final String CLUBHOUSE = "/hcm play clubhouse";
    /** The list of who has a present is read again this often (and at once when someone new comes on). */
    static final long RECENT_MS = 60_000;

    private final HomeCraftManagement plugin;
    private final AchievementDao counters;
    private BukkitTask task;
    /** Whether the item frames loaded at the start have been looked at ({@link #drawFrames}). */
    private boolean framesSeen;
    /** The preview: Christmas's clock this far from the real one, while {@link #previewing}. */
    private long offsetMs;
    private boolean previewing;
    /** {@code null}: Santa by the clock; true: called early; false: sent away. */
    private Boolean santaOverride;
    private List<Seen> recent = List.of();
    private long recentAt;
    /** Whose present is opened, under {@link #openedEdition}. */
    private final Set<UUID> opened = new HashSet<>();
    private String openedEdition;
    private View view;
    private long viewAt = Long.MIN_VALUE;
    private long morningSaid = Long.MIN_VALUE;
    private long santaSaid = Long.MIN_VALUE;
    /** Each player's own lines said (on joining): "present:day", "santa:day". */
    private final Map<UUID, Set<String>> told = new HashMap<>();

    public ChristmasService(HomeCraftManagement plugin, AchievementDao counters) {
        this.plugin = plugin;
        this.counters = counters;
    }

    // ---- start and stop ---------------------------------------------------------------------------------------------

    /** The once-a-second check for the lines in chat (and a fresh view). */
    public void start() {
        stop();
        view = null;
        recentAt = 0;
        framesSeen = false;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::second, 40L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public Christmas settings() {
        return plugin.config().christmas();
    }

    // ---- the clock ----------------------------------------------------------------------------------------------

    /** Christmas's local time now: the real clock, or the preview's. */
    public LocalDateTime now() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(plugin.clock().nowMillis() + (previewing ? offsetMs : 0)),
                plugin.clock().zone());
    }

    LocalDateTime realNow() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(plugin.clock().nowMillis()), plugin.clock().zone());
    }

    /**
     * Whether Santa's candy canes are a try-out now: a preview, or Santa called outside his real visit. Not for the
     * presents or the little events: only a preview ({@link #previewing}) is a try-out there.
     */
    public boolean testing() {
        return previewing || (Boolean.TRUE.equals(santaOverride) && !ChristmasRules.santa(settings(), realNow()));
    }

    /** Whether Santa is visiting now (by the clock, or as an admin said). */
    public boolean santaOn() {
        if (!settings().enabled()) {
            return false;
        }
        return santaOverride != null ? santaOverride : ChristmasRules.santa(settings(), now());
    }

    /** The edition Santa's candy canes are marked under now. */
    public String edition() {
        return ChristmasRules.edition(testing(), now().toLocalDate());
    }

    /**
     * The edition the presents are marked under now: a try-out's only in a preview, never because Santa was called
     * (left on overnight, he would make Christmas morning's presents a test with no tokens).
     */
    public String presentEdition() {
        return ChristmasRules.edition(previewing, now().toLocalDate());
    }

    /** Move Christmas's clock to {@code to} (local). */
    public void preview(LocalDateTime to) {
        long target = to.atZone(plugin.clock().zone()).toInstant().toEpochMilli();
        offsetMs = target - plugin.clock().nowMillis();
        previewing = true;
        changed();
    }

    /** Christmas's clock back to the real one. */
    public void previewOff() {
        previewing = false;
        offsetMs = 0;
        changed();
    }

    public boolean previewing() {
        return previewing;
    }

    /** Santa called ({@code true}), sent away ({@code false}), or by the clock again ({@code null}). */
    public void santa(Boolean override) {
        santaOverride = override;
        changed();
    }

    public Boolean santaOverride() {
        return santaOverride;
    }

    private void changed() {
        view = null;
        openedEdition = null;
        morningSaid = Long.MIN_VALUE;
        santaSaid = Long.MIN_VALUE;
        told.clear();
    }

    // ---- what the Clubhouse draws -------------------------------------------------------------------------------

    /** Christmas now, worked out at most once a second. */
    public View view() {
        long ms = plugin.clock().nowMillis();
        View v = view;
        if (v != null && ms - viewAt < 1000 && ms >= viewAt) {
            return v;
        }
        v = compute();
        view = v;
        viewAt = ms;
        return v;
    }

    private View compute() {
        Christmas c = settings();
        LocalDateTime t = now();
        LocalDate d = t.toLocalDate();
        boolean decor = ChristmasRules.decorations(c, d);
        boolean santa = santaOn();
        if (!decor && !santa) {
            return View.NONE;
        }
        String ed = presentEdition();
        List<Seen> list = recent(c);
        boolean presents = ChristmasRules.presents(c, d);
        Set<UUID> unopened = new LinkedHashSet<>();
        if (presents) {
            readOpened(list, ed);
            for (Seen s : list) {
                if (ChristmasRules.presentShown(true, true, opened.contains(s.id()))) {
                    unopened.add(s.id());
                }
            }
        }
        return new View(decor, presents, santa, ed, ChristmasRules.season(d), list, Set.copyOf(unopened));
    }

    /** Who has a stocking and a present, read again each minute, or at once when someone not on it is on. */
    private List<Seen> recent(Christmas c) {
        long ms = plugin.clock().nowMillis();
        boolean fresh = ms - recentAt < RECENT_MS && ms >= recentAt;
        if (fresh) {
            Set<UUID> have = new HashSet<>();
            for (Seen s : recent) {
                have.add(s.id());
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!have.contains(p.getUniqueId()) && recent.size() < c.maxPlayers()) {
                    fresh = false; // someone new came on: their present appears now
                    break;
                }
            }
        }
        if (fresh) {
            return recent;
        }
        List<Seen> all = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            all.add(new Seen(p.getUniqueId(), p.getName(), ms, true));
        }
        try {
            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                if (op.getName() != null && !op.isBanned()) {
                    all.add(new Seen(op.getUniqueId(), op.getName(), op.getLastSeen(), false));
                }
            }
        } catch (RuntimeException e) {
            // the ones on now still have theirs
        }
        recent = List.copyOf(ChristmasRules.recent(all, ms, c.recentDays(), c.maxPlayers()));
        recentAt = ms;
        openedEdition = null; // read again for the new list
        return recent;
    }

    private void readOpened(List<Seen> list, String edition) {
        if (edition.equals(openedEdition)) {
            return;
        }
        opened.clear();
        for (Seen s : list) {
            try {
                if (counters.counter(s.id(), ChristmasRules.presentKey(edition)) > 0) {
                    opened.add(s.id());
                }
            } catch (SQLException e) {
                opened.add(s.id()); // can't tell: no present shown, never one given twice
            }
        }
        openedEdition = edition;
    }

    // ---- the present ----------------------------------------------------------------------------------------------

    /** {@code p} tapped their own present: open it, once a Christmas. */
    public Open openPresent(Player p) {
        View v = view();
        if (!v.presents()) {
            return Open.NOT_NOW;
        }
        if (v.nameOf(p.getUniqueId()) == null) {
            return Open.NOT_LISTED;
        }
        return give(p, v.edition(), v.year(), previewing);
    }

    /**
     * {@code /hcm christmas present give}: {@code p}'s present now, wherever they are. Outside the real presents' days
     * (or in a preview) it is a try-out, marked under {@value ChristmasRules#TEST} with no tokens.
     */
    public Open givePresent(Player p) {
        boolean real = !previewing && ChristmasRules.presents(settings(), realNow().toLocalDate());
        LocalDate d = (real ? realNow() : now()).toLocalDate();
        return give(p, real ? ChristmasRules.edition(false, d) : ChristmasRules.TEST, ChristmasRules.season(d), !real);
    }

    private Open give(Player p, String edition, int year, boolean test) {
        UUID id = p.getUniqueId();
        String key = ChristmasRules.presentKey(edition);
        try {
            if (counters.counter(id, key) > 0) {
                opened.add(id);
                return Open.ALREADY;
            }
            ItemStack star = ChristmasItems.star(year);
            if (!fits(p.getInventory(), star)) {
                return Open.NO_ROOM;
            }
            if (counters.addCounter(id, key, 1) != 1) { // marked first: a crash never gives it twice
                opened.add(id);
                return Open.ALREADY;
            }
            opened.add(id);
            view = null;
            p.getInventory().addItem(star);
            int tokens = settings().presentTokens();
            if (!test && tokens > 0) {
                pay(p, tokens, ChristmasRules.presentRef(edition), "Christmas present");
            }
            plugin.getLogger().info(p.getName() + " opened their Christmas present (" + edition + ")"
                    + (test ? " - a try-out, no tokens" : ""));
            merryChristmas(p);
            return Open.OPENED;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: could not open " + p.getName() + "'s present: " + e.getMessage());
            return Open.TROUBLE;
        }
    }

    /** The moment for the one who opened it: a title, a jingle and sparkles in view. */
    private void merryChristmas(Player p) {
        try {
            p.showTitle(Title.title(Text.of("&c&lMerry Christmas!"), Text.of("&fA present just for you!"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))));
            jingle(p, p.getLocation());
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
            Fireworks.burstInView(p);
            p.sendMessage(Text.of("&c&lMerry Christmas! &fYou got a &6Christmas Star&f!"));
        } catch (RuntimeException ignored) {
            // cosmetic
        }
    }

    // ---- Santa's candy canes ------------------------------------------------------------------------------------

    /** {@code p} tapped Santa: the keepsake first, then candy canes to eat, a few a day. */
    public Gift santaGives(Player p) {
        if (!santaOn()) {
            return Gift.NOT_NOW;
        }
        Christmas c = settings();
        String edition = edition();
        LocalDate d = now().toLocalDate();
        int year = ChristmasRules.season(d);
        UUID id = p.getUniqueId();
        boolean model = draws(p);
        try {
            boolean had = counters.counter(id, ChristmasRules.keepsakeKey(edition)) > 0;
            String canes = ChristmasRules.canesKey(edition, d.toEpochDay());
            long today = counters.counter(id, canes);
            ChristmasRules.Cane cane = ChristmasRules.cane(had, today, c.canesPerDay());
            if (cane == ChristmasRules.Cane.KEEPSAKE) {
                ItemStack keep = ChristmasItems.keepsake(year, model);
                if (!fits(p.getInventory(), keep)) {
                    return Gift.NO_ROOM;
                }
                if (counters.addCounter(id, ChristmasRules.keepsakeKey(edition), 1) == 1) {
                    p.getInventory().addItem(keep);
                    if (!testing() && c.keepsakeTokens() > 0) {
                        pay(p, c.keepsakeTokens(), ChristmasRules.keepsakeRef(edition), "Santa's candy cane");
                    }
                    p.sendMessage(Text.of("&fSanta gave you a &cCandy Cane Keepsake&f! It's yours to keep."));
                    return Gift.KEEPSAKE;
                }
                cane = ChristmasRules.cane(true, today, c.canesPerDay()); // had it after all (two taps at once)
            }
            if (cane == ChristmasRules.Cane.ENOUGH) {
                p.sendMessage(Text.of("&fSanta waves! &7That's all the candy canes for today. Come back tomorrow!"));
                return Gift.ENOUGH;
            }
            ItemStack sweet = ChristmasItems.cane(year, model);
            if (!fits(p.getInventory(), sweet)) {
                return Gift.NO_ROOM;
            }
            counters.addCounter(id, canes, 1);
            p.getInventory().addItem(sweet);
            p.sendMessage(Text.of("&fSanta gave you a &cCandy Cane&f! Eat it to zoom!"));
            return Gift.CANE;
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: Santa could not give " + p.getName() + " a candy cane: "
                    + e.getMessage());
            return Gift.TROUBLE;
        }
    }

    /** Eating a candy cane: Speed I for a little while, and nothing else (a burst of hearts, a happy sound). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        if (!ChristmasItems.isCane(event.getItem())) {
            return;
        }
        Player p = event.getPlayer();
        ChristmasRules.Treat t = ChristmasRules.treat(settings());
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, t.ticks(), t.amplifier(), false, true, true));
        try {
            Location head = p.getEyeLocation().add(0, 0.4, 0);
            p.getWorld().spawnParticle(Particle.HEART, head, 5, 0.3, 0.2, 0.3, 0);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_BURP, 0.6f, 1.3f);
            p.sendMessage(Text.of("&cYum! &7You feel zoomy!"));
        } catch (RuntimeException ignored) {
            // cosmetic: the speed is what counts
        }
    }

    // ---- the pack: a candy cane is drawn only for a holder who draws it -------------------------------------------

    /** Whether {@code p} is drawn HCM's pack models now. */
    boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    /**
     * Their pack loaded (the canes get their pictures) or won't (the canes go back to their plain items): looked at a
     * tick later, by the status the player has then ({@link PackModels#drawsFor}).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPack(PlayerResourcePackStatusEvent event) {
        PlayerResourcePackStatusEvent.Status s = event.getStatus();
        if (s == PlayerResourcePackStatusEvent.Status.ACCEPTED || s == PlayerResourcePackStatusEvent.Status.DOWNLOADED) {
            return; // on its way: the answer comes next
        }
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (p.isOnline()) {
                drawCanes(p, draws(p));
            }
        });
    }

    /** 0.68.1: one taken out of a chest it lay in since before its look changed gets it as the chest closes. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player p && event.getReason() != InventoryCloseEvent.Reason.DISCONNECT) {
            drawCanes(p, draws(p));
        }
    }

    /** What a player keeps their things in: these are looked over as they are opened. */
    private static final Set<InventoryType> STORAGE = Set.of(InventoryType.CHEST, InventoryType.ENDER_CHEST,
            InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.HOPPER, InventoryType.DISPENSER,
            InventoryType.DROPPER);

    /**
     * 0.68.1, a chest opened: the canes and noses in it get the opener's look, so a nose put away before its picture
     * was painted shows it at once. Never one of HCM's own screens, whose tiles are pictures and no items.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player p && STORAGE.contains(event.getInventory().getType())
                && !(event.getInventory().getHolder(false) instanceof Menu)) {
            draw(event.getInventory(), draws(p));
        }
    }

    /** 0.68.1: item frames load with their chunk: a nose that hangs in one gets its picture. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onFramesLoad(EntitiesLoadEvent event) {
        drawFrames(event.getEntities());
    }

    /**
     * Each of Rudolph's noses that hangs in one of these frames with the look it has when nobody in particular holds it
     * (the magic wand's rule, {@code WandService#pictured}: everybody sees the same frame).
     */
    private void drawFrames(Collection<? extends Entity> entities) {
        for (Entity e : entities) {
            if (!(e instanceof ItemFrame frame)) {
                continue;
            }
            try {
                ItemStack it = frame.getItem();
                if (!ChristmasItems.isNose(it)) {
                    continue;
                }
                ItemStack was = it.clone();
                ChristmasItems.withModel(it, plugin.wand() != null && plugin.wand().pictured());
                if (!it.equals(was)) {
                    frame.setItem(it, false);
                }
            } catch (RuntimeException ignored) {
                // it keeps the look it had
            }
        }
    }

    /** Every candy cane (and Rudolph's nose) {@code p} carries drawn by the pack ({@code on}) or as its plain item. */
    void drawCanes(Player p, boolean on) {
        draw(p.getInventory(), on);
    }

    private static void draw(Inventory inv, boolean on) {
        try {
            ItemStack[] all = inv.getContents();
            for (int i = 0; i < all.length; i++) {
                ItemStack it = all[i];
                if (it != null && ChristmasItems.isDrawn(it)) {
                    ItemStack was = it.clone();
                    ChristmasItems.withModel(it, on);
                    if (!it.equals(was)) {
                        inv.setItem(i, it);
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // the canes keep the look they had
        }
    }

    // ---- the lines in chat ----------------------------------------------------------------------------------------

    private void second() {
        if (!framesSeen) { // the first time, for the pack is ready by now: the frames that were loaded before
            framesSeen = true;
            for (World w : Bukkit.getWorlds()) {
                drawFrames(w.getEntitiesByClass(ItemFrame.class));
            }
        }
        Christmas c = settings();
        if (!c.enabled()) {
            return;
        }
        LocalDateTime t = now();
        long day = t.toLocalDate().toEpochDay();
        if (ChristmasRules.morningLine(c, t) && morningSaid != day) {
            morningSaid = day;
            shout(MORNING_LINE, "present:" + day, previewing);
        }
        boolean santa = santaOn();
        boolean santaSay = Boolean.TRUE.equals(santaOverride) || ChristmasRules.santaLine(c, t);
        if (santa && santaSay && santaSaid != day) {
            santaSaid = day;
            shout(SANTA_LINE, "santa:" + day, previewing || santaOverride != null);
        }
    }

    /** Everyone the line may reach reads it, with the link (in a try-out, only the admins). */
    private void shout(String line, String mark, boolean tryOut) {
        if (Clubhouse.door(plugin.games()) == null) {
            return; // no Clubhouse open to go to
        }
        for (Player p : List.copyOf(Bukkit.getOnlinePlayers())) {
            if (mayHear(p) && (!tryOut || p.hasPermission("hcm.admin"))) {
                told.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>()).add(mark);
                p.sendMessage(withLink(line));
            }
        }
    }

    /** The line and its "Go to the Clubhouse" link. */
    static Component withLink(String line) {
        return Text.of(line).append(Text.of(LINK).clickEvent(ClickEvent.runCommand(CLUBHOUSE))
                .hoverEvent(HoverEvent.showText(Text.of(LINK_HOVER))));
    }

    /** Whether {@code p} may hear a Christmas line: as Race Night's ({@link Announcer#hears}). */
    private boolean mayHear(Player p) {
        GamesService games = plugin.games();
        if (games == null) {
            return false;
        }
        try {
            Announcer.Who who = new Announcer.Who(newsOn(games, p.getUniqueId()),
                    p.hasPermission(PlayGate.PERMISSION_PLAY), games.gate().worldAllowed(p.getWorld()),
                    games.sessions().session(p) != null, false);
            return Announcer.hears(Announcer.Line.HEADS_UP, who, 0);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean newsOn(GamesService games, UUID player) {
        try {
            return !"off".equalsIgnoreCase(games.dao().pref(player, NewCoursesNudge.PREF_NEWS));
        } catch (SQLException | RuntimeException e) {
            return false;
        }
    }

    /** A player who comes on hears what is going on, once a day: their present waiting, Santa visiting. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        drawCanes(p, draws(p));
        Bukkit.getScheduler().runTaskLater(plugin, () -> nudge(p), 100L);
    }

    private void nudge(Player p) {
        if (!p.isOnline() || !settings().enabled() || Clubhouse.door(plugin.games()) == null || !mayHear(p)
                || (previewing && !p.hasPermission("hcm.admin"))) {
            return;
        }
        LocalDateTime t = now();
        long day = t.toLocalDate().toEpochDay();
        Set<String> mine = told.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
        View v = view();
        if (ChristmasRules.presentNudge(settings(), t) && v.unopened().contains(p.getUniqueId())
                && mine.add("present:" + day)) {
            p.sendMessage(withLink(PRESENT_NUDGE));
        }
        if (santaOn() && (santaOverride == null || p.hasPermission("hcm.admin")) && mine.add("santa:" + day)) {
            p.sendMessage(withLink(SANTA_LINE));
        }
    }

    // ---- admin --------------------------------------------------------------------------------------------------

    /**
     * {@code /hcm christmas reset <player>}: their present, keepsake and candy canes (every day's), this Christmas's (by
     * Christmas's clock and by the real one) and the try-out's.
     */
    public int reset(UUID player) throws SQLException {
        Set<String> editions = new LinkedHashSet<>(List.of(String.valueOf(ChristmasRules.season(now().toLocalDate())),
                String.valueOf(ChristmasRules.season(realNow().toLocalDate())), ChristmasRules.TEST));
        int n = 0;
        for (String ed : editions) {
            n += counters.clearCounter(player, ChristmasRules.presentKey(ed)) ? 1 : 0;
            n += counters.clearCounter(player, ChristmasRules.keepsakeKey(ed)) ? 1 : 0;
            n += counters.clearCounters(player, ChristmasRules.canesPrefix(ed));
        }
        opened.remove(player);
        openedEdition = null;
        view = null;
        return n;
    }

    /** What {@code player} has had this Christmas (under the editions now): present opened, keepsake, canes today. */
    public long[] marks(UUID player) throws SQLException {
        String ed = edition();
        long day = now().toLocalDate().toEpochDay();
        return new long[]{counters.counter(player, ChristmasRules.presentKey(presentEdition())),
                counters.counter(player, ChristmasRules.keepsakeKey(ed)),
                counters.counter(player, ChristmasRules.canesKey(ed, day))};
    }

    // ---- helpers --------------------------------------------------------------------------------------------------

    /** Pay a one-time reward (a row of its own: the database never pays it twice), and say so. */
    void pay(Player p, int tokens, String ref, String detail) {
        GamesService games = plugin.games();
        if (games == null || plugin.tokens() == null || !plugin.config().arcade().enabled()) {
            return;
        }
        try {
            long now = plugin.clock().nowMillis();
            int paid = games.dao().payReward(p.getUniqueId(), "christmas", TokenService.Source.EVENT_CHRISTMAS,
                    plugin.clock().dayKey(), RewardKind.EVENT_PRIZE, ref, tokens, -1, -1, true, detail, now);
            if (paid > 0) {
                p.sendMessage(Text.of("&e+" + paid + " token" + (paid == 1 ? "" : "s") + " &7(Christmas)"));
                p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
            }
        } catch (SQLException | RuntimeException e) {
            plugin.getLogger().warning("Christmas: could not pay " + p.getName() + " " + tokens + " tokens: "
                    + e.getMessage());
        }
    }

    /** Whether {@code item} goes into the inventory whole: an empty place, or a stack of the same with room. */
    static boolean fits(PlayerInventory inv, ItemStack item) {
        for (ItemStack have : inv.getStorageContents()) {
            if (have == null || have.getType().isAir()) {
                return true;
            }
            if (have.isSimilar(item) && have.getAmount() + item.getAmount() <= have.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    /** A little jingle: three bells, up. */
    public static void jingle(Player p, Location at) {
        p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.0f);
        p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.26f);
        p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.5f);
    }
}
