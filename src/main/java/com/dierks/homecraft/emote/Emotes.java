package com.dierks.homecraft.emote;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.angel.AwayCamera;
import com.dierks.homecraft.angel.ClientEyes;
import com.dierks.homecraft.angel.Reach;
import com.dierks.homecraft.angel.SkinTints.Skin;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Worn;
import com.dierks.homecraft.emote.EmoteAct.Own;
import com.dierks.homecraft.emote.EmoteAct.Pair;
import com.dierks.homecraft.emote.EmoteRules.No;
import com.dierks.homecraft.emote.EmoteRules.Now;
import com.dierks.homecraft.games.castle.Castle;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.HideAndSeek;
import com.dierks.homecraft.games.hideout.HideOutside;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.gui.emote.EmoteMenu;
import com.dierks.homecraft.pack.EmoteArt;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.people.Regulars;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.Whereabouts;
import com.dierks.homecraft.wand.WandItem;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * Emotes (the owner: "if I could have flexed my muscles or raised my arms up like that, that would have been just so fun"):
 * flex, cheer, blow a kiss, wave, clap, bow, twirl, a silly dance, laugh; and for two, a high five and a hug.
 *
 * <p><b>Picking one</b>: the swap-hands key opens a screen of pictures ({@link EmoteRules#opens}, {@code gui.emote.EmoteMenu}),
 * twice with something in the hand; a tap does it. The same key once more does the last one again. Also
 * {@code /hcm emote [name]}, and a tile in the wand's wheel.
 *
 * <p><b>Doing it</b> is {@link EmoteAct}. <b>Two together:</b> a high five and a hug are held out for some seconds, and happen
 * when the other holds out the same, taps them, or stands close and face to face for a moment. Nobody is moved; whoever didn't
 * ask is free at any time.
 *
 * <p><b>HCM's own people answer</b> ({@link AnswerRules}): Pip and the others in the Clubhouse, Lady Thimble in the castle.
 *
 * <p>Never in a game. Any key to walk, jump or crouch, a hurt, a teleport, a click, a screen, leaving: each ends it at once.
 * Main thread only.
 */
public final class Emotes implements Listener {

    public static final String USE = "hcm.emote.use";
    /** On everything here that is in a world: it is ours, and never saved. */
    static final NamespacedKey MARK = new NamespacedKey("homecraftmanagement", "emote");
    /** Visits, not games. */
    private static final Set<String> VISITS = Set.of(Clubhouse.SPEC.id(), Castle.SPEC.id(), Hub.SPEC.id());
    /** No monster may be this near. */
    private static final double MONSTER = 6;
    /** A kiss flies to whoever one looks at, this far and so many degrees off at most; else this far ahead. */
    private static final double KISS_FAR = 12;
    private static final double KISS_ASIDE = 12;
    private static final double KISS_AIR = 3.2;
    /** So long two stand close and face to face before it happens by itself (ticks). */
    private static final int CLOSE = 8;

    final HomeCraftManagement plugin;
    private final ClientEyes eyes = new ClientEyes();
    private EmoteSettings settings = EmoteSettings.DEFAULTS;
    /** Whoever does one now, by their entity. */
    private final Map<UUID, EmoteAct> acts = new LinkedHashMap<>();
    /** What each did last, and when it ended (ms). */
    private final Map<UUID, Emote> last = new HashMap<>();
    private final Map<UUID, Long> ended = new HashMap<>();
    /** When each swapped hands last, and until when nobody's open arms are for them; on this clock. */
    private final Map<UUID, Long> swapped = new HashMap<>();
    private final Map<UUID, Long> letBe = new HashMap<>();
    /** Who has been told about the key. */
    private final Set<UUID> told = new HashSet<>();
    /** When each of ours answered last, on this clock. */
    private final Map<UUID, Long> answered = new HashMap<>();
    /** Who of ours is about to answer. */
    private final List<Soon> soon = new ArrayList<>();
    private final List<Heart> hearts = new ArrayList<>();
    private BukkitTask task;
    private long clock;
    private boolean broken;

    public Emotes(HomeCraftManagement plugin) {
        this.plugin = plugin;
    }

    // ---- life ----------------------------------------------------------------------------------------------------------

    public void start() {
        settings = EmoteSettings.parse(plugin.getConfig(), plugin.getLogger()::warning);
        for (World w : Bukkit.getWorlds()) {
            sweep(w.getEntitiesByClasses(Display.class, Interaction.class));
        }
        camera().handless(id -> {
            EmoteAct a = acts.get(id);
            return a != null && a.handless();
        });
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    /** After {@code /hcm reload}. */
    public void reload() {
        settings = EmoteSettings.parse(plugin.getConfig(), plugin.getLogger()::warning);
        if (!settings.enabled()) {
            endAll();
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        endAll();
    }

    private void endAll() {
        List.copyOf(acts.keySet()).forEach(this::end);
        soon.clear();
        hearts.forEach(Heart::remove);
        hearts.clear();
    }

    public EmoteSettings settings() {
        return settings;
    }

    static void mark(Entity e) {
        e.getPersistentDataContainer().set(MARK, PersistentDataType.BYTE, (byte) 1);
    }

    private static void sweep(Iterable<? extends Entity> all) {
        for (Entity e : all) {
            if (e.getPersistentDataContainer().has(MARK, PersistentDataType.BYTE)) {
                e.remove();
            }
        }
    }

    /** One of ours that comes out of a saved chunk is a leftover: none is ever saved. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        sweep(e.getEntities());
    }

    // ---- for the acts ----------------------------------------------------------------------------------------------------

    /** Whether their client has CraftBridge Client, which draws a dress a real skirt: it has told the server that it listens to it. */
    boolean skirts(Player p) {
        return p.getListeningPluginChannels().stream().anyMatch(c -> c.startsWith("craftbridge:"));
    }

    /** Whether {@code p} is drawn the pack's models now. */
    boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    AwayCamera<Entity> camera() {
        return plugin.angels().camera();
    }

    /** Their own hand in their picture, or not. */
    void hand(Player p, boolean shown) {
        try {
            eyes.hand(p.getUniqueId(), shown);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
        }
    }

    /** Tell one viewer that somebody is invisible, or not. @return whether that can be told here */
    boolean seen(Player viewer, Entity who, boolean shown) {
        if (broken) {
            return false;
        }
        try {
            eyes.seen(viewer, who, shown);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            broken(e);
            return false;
        }
    }

    private void broken(Throwable e) {
        if (!broken) {
            broken = true;
            plugin.getLogger().warning("Emotes: this server can't hide somebody from one viewer by a packet (" + e
                    + "): they are hidden the usual way, and vanish from the player list for these seconds");
        }
    }

    void reach(Player p, boolean own) {
        if (own) {
            Reach.own(p);
        } else {
            Reach.none(p);
        }
    }

    /** Whether something solid is between the two, or up to {@code more} behind the second. */
    static boolean blocked(Location from, Vector to, double more) {
        Vector way = to.clone().subtract(from.toVector());
        double far = way.length();
        if (far < 0.01) {
            return false;
        }
        RayTraceResult hit = from.getWorld().rayTraceBlocks(from, way, far + more, FluidCollisionMode.NEVER, true);
        return hit != null;
    }

    void everybody(EmoteAct a, Particle what, Location at, int n, double dx, double dy, double dz, double speed) {
        List<Player> to = new ArrayList<>(a.others());
        if (a.player != null) {
            to.add(a.player);
        }
        for (Player p : to) {
            p.spawnParticle(what, at, n, dx, dy, dz, speed);
        }
    }

    // ---- may they --------------------------------------------------------------------------------------------------------

    /** Whether somebody does one now (their clothes and their place are {@link EmoteAct}'s business then). */
    public boolean acts(UUID who) {
        return acts.containsKey(who);
    }

    /** A visit to the Clubhouse, the castle or the Hub, and nothing else going on there. */
    private boolean visits(Player p) {
        Session s = plugin.games() == null ? null : plugin.games().sessions().session(p);
        return s != null && s.phase() == Session.Phase.ACTIVE && VISITS.contains(s.gameId());
    }

    private Now now(Player p) {
        UUID id = p.getUniqueId();
        boolean game = (Whereabouts.inGameSession(plugin, p) || Whereabouts.gamesWorld(plugin, p.getWorld())) && !visits(p);
        SnowballFight snow = plugin.games() == null ? null : SnowballFight.running(plugin.games());
        boolean hides = plugin.games() != null && (HideAndSeek.plays(plugin.games(), id)
                || HideOutside.plays(plugin.games(), id))
                || snow != null && snow.round() != null && snow.round().in(id);
        InventoryType open = p.getOpenInventory().getType();
        Long end = ended.get(id);
        return new Now(!p.isDead() && p.isOnline() && !p.isSleeping() && p.getGameMode() != GameMode.SPECTATOR, game, hides,
                p.isInsideVehicle() || p.getPassengers().stream().anyMatch(e -> e instanceof LivingEntity),
                p.isInWater() || p.isInLava() || p.isSwimming(), p.isFlying() || p.isGliding(), onGround(p),
                open != InventoryType.CRAFTING && open != InventoryType.CREATIVE, monster(p),
                acts.containsKey(id) || plugin.angels() != null && plugin.angels().lies(p),
                end == null ? Long.MAX_VALUE : System.currentTimeMillis() - end);
    }

    @SuppressWarnings("deprecation") // what the client says is good enough to wave from
    private static boolean onGround(Player p) {
        return p.isOnGround();
    }

    private static boolean monster(Player p) {
        for (Entity e : p.getNearbyEntities(MONSTER, 4, MONSTER)) {
            if (e instanceof Enemy && !e.isDead() || e instanceof Mob m && p.equals(m.getTarget())) {
                return true;
            }
        }
        return false;
    }

    /** Why {@code p} can't do one now, or null when they can. */
    public No refusal(Player p) {
        if (!settings.enabled()) {
            return No.OFF;
        }
        return p.hasPermission(USE) ? EmoteRules.refusal(now(p)) : No.MAY_NOT;
    }

    // ---- picking one -----------------------------------------------------------------------------------------------------

    /** The last one {@code p} did; a wave before the first. */
    public Emote again(Player p) {
        return last.getOrDefault(p.getUniqueId(), Emote.WAVE);
    }

    /** Open the pictures. @return why not, or null when they are open */
    public No open(Player p) {
        No no = refusal(p);
        if (no == null) {
            EmoteMenu.open(plugin, p);
        }
        return no;
    }

    /** Not now: a soft low note, no words. */
    private static void no(Player p) {
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.4f, 0.8f);
    }

    /** The swap-hands key. Before the wand and the games look at it, and also when one of them has cancelled it already. */
    @EventHandler(priority = EventPriority.LOW)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (acts.containsKey(p.getUniqueId())) {
            e.setCancelled(true);
            return;
        }
        if (!settings.enabled() || !p.hasPermission(USE)) {
            return;
        }
        PlayerInventory inv = p.getInventory();
        boolean empty = inv.getItemInMainHand().isEmpty() && inv.getItemInOffHand().isEmpty();
        boolean visit = visits(p);
        if (!p.isSneaking() && !visit && WandItem.is(inv.getItemInMainHand())) {
            return;
        }
        if (!EmoteRules.opens(empty, p.isSneaking(), visit)) {
            twice(p, e.isCancelled());
            return;
        }
        Now now = now(p);
        No no = EmoteRules.refusal(now);
        if (no == No.GAME || no == No.NOT_NOW) {
            return; // the game's own key
        }
        e.setCancelled(true);
        if (no == null) {
            EmoteMenu.open(plugin, p);
        } else if (no != No.BUSY) {
            no(p);
        }
    }

    /** They swap what they hold, as always; and if it is the second time at once, everything is where it was: the pictures. */
    private void twice(Player p, boolean cancelled) {
        UUID id = p.getUniqueId();
        if (cancelled || refusal(p) != null) {
            swapped.remove(id);
            return;
        }
        if (!EmoteRules.twice(swapped.put(id, clock), clock)) {
            if (told.add(id)) { // once, for whoever reads
                p.sendActionBar(Component.text("", NamedTextColor.YELLOW).append(Component.keybind("key.swapOffhand"))
                        .append(Component.text(" twice: emotes")));
            }
            return;
        }
        swapped.remove(id);
        Bukkit.getScheduler().runTask(plugin, () -> { // when the hands have swapped back
            if (p.isOnline()) {
                open(p);
            }
        });
    }

    /** A picture was tapped: the screen closes, and off they go. */
    public void picked(Player p, Emote e) {
        p.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (p.isOnline() && ask(p, e) != null) {
                no(p);
            }
        });
    }

    /** Do one. @return why not, or null when they do */
    public No ask(Player p, Emote e) {
        No no = refusal(p);
        if (no != null) {
            return no;
        }
        last.put(p.getUniqueId(), e);
        Mannequin ours = settings.answers() ? answerer(p) : null;
        begin(p, e, ours);
        return null;
    }

    private void begin(Player p, Emote picked, Mannequin ours) {
        DressService dress = plugin.wardrobe();
        Worn worn = dress == null ? new Worn(null, null, null, null, null, null) : dress.worn(p);
        Emote e = picked.dressed(worn.dressed());
        EmoteAct a = new EmoteAct(this, p, look(p, worn), e, p.getLocation().getYaw(), view(p, ours != null));
        acts.put(p.getUniqueId(), a);
        if (ours != null) {
            UUID id = ours.getUniqueId();
            answered.put(id, clock);
            hold(id, 100);
            int after = AnswerRules.after(e);
            soon.removeIf(s -> s.body.equals(id) && s.to.equals(p.getUniqueId())); // the newest of theirs counts
            soon.add(new Soon(clock + EmoteAct.START + after, id, p.getUniqueId(), a));
        }
    }

    /** What a player's figure is made of, or null while their skin isn't known. */
    private Look look(Player p, Worn worn) {
        Skin skin = plugin.angels().skin(p);
        DressService dress = plugin.wardrobe();
        return skin == null ? null : Look.of(p, skin, worn, dress == null ? new String[3] : Worn.ids(dress.asSeen(p, true)));
    }

    /** From where they see it: with somebody in front from their own eyes, alone from the front. */
    private Own view(Player p, boolean answered) {
        if (Bedrock.is(p) || !draws(p)) {
            return Own.NONE;
        }
        return switch (settings.view()) {
            case EYES -> Own.EYES;
            case FRONT -> Own.FRONT;
            case AUTO -> answered || company(p) ? Own.EYES : Own.FRONT;
        };
    }

    /** Whether another player is in front of them, near, with nothing in between. */
    private boolean company(Player p) {
        Location l = p.getLocation();
        for (Player o : p.getWorld().getPlayers()) {
            if (o.equals(p) || o.getGameMode() == GameMode.SPECTATOR || !p.canSee(o)) {
                continue;
            }
            Location at = o.getLocation();
            if (Math.abs(at.getY() - l.getY()) < 4 && Pairs.before(l.getYaw(), at.getX() - l.getX(), at.getZ() - l.getZ(),
                    Pairs.FRONT, Pairs.FRONT_ASIDE) && !blocked(p.getEyeLocation(), o.getEyeLocation().toVector(), 0)) {
                return true;
            }
        }
        return false;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------------

    private void tick() {
        clock++;
        for (EmoteAct a : acts.isEmpty() ? List.<EmoteAct>of() : List.copyOf(acts.values())) {
            boolean on = false;
            try {
                if (acts.get(a.who.getUniqueId()) != a) {
                    continue; // ended with another one, just now
                }
                on = a.tick(clock);
                if (on && a.player != null && a.t % 10 == 0 && monster(a.player)) {
                    on = false;
                }
                if (on && a.player != null && a.waits()) {
                    company(a);
                }
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Emotes: one went wrong", e);
            }
            if (!on) {
                end(a.who.getUniqueId());
            }
        }
        for (Soon s : soon.isEmpty() ? List.<Soon>of() : List.copyOf(soon)) {
            if (clock >= s.when && (!acts.containsKey(s.body) || clock - s.when > AnswerRules.NEXT)) { // one after the other
                soon.remove(s);
                try {
                    answer(s);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Emotes: an answer went wrong", e);
                }
            }
        }
        for (Iterator<Heart> it = hearts.iterator(); it.hasNext(); ) {
            Heart h = it.next();
            if (!h.tick()) {
                h.remove();
                it.remove();
            }
        }
    }

    /** It is over for them, whatever happened; and for whoever does it with them. As often as you like, and for anybody. */
    public void end(UUID who) {
        EmoteAct a = acts.remove(who);
        if (a == null) {
            return;
        }
        if (a.t >= EmoteAct.START) { // else nobody saw anything
            ended.put(who, System.currentTimeMillis());
        }
        if (a.drawnIn) {
            letBe.put(who, clock + EmoteRules.LET_BE);
        }
        try {
            a.end();
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Emotes: ending one went wrong", e);
        }
        if (a.pair != null) {
            EmoteAct other = a.pair.not(a);
            if (other.player != null || !other.left()) { // one of ours steps back first
                end(other.who.getUniqueId());
            }
        }
    }

    // ---- two together --------------------------------------------------------------------------------------------------------

    /** Somebody holds a hand up, or their arms open: is there anybody for it? */
    private void company(EmoteAct a) {
        Player found = null;
        Location l = a.stands;
        double near = a.emote == Emote.HUG ? Pairs.HUG_NEAR : Pairs.FIVE_NEAR;
        for (Player o : l.getWorld().getPlayers()) {
            if (o.equals(a.player) || !a.player.canSee(o)) {
                continue;
            }
            Location at = o.getLocation();
            double dx = at.getX() - l.getX();
            double dy = at.getY() - l.getY();
            double dz = at.getZ() - l.getZ();
            EmoteAct theirs = acts.get(o.getUniqueId());
            if (theirs != null) {
                if (theirs.emote == a.emote && theirs.waits()
                        && Pairs.face(l.getYaw(), at.getYaw(), dx, dy, dz, Pairs.ASKED_NEAR)) {
                    both(a, theirs);
                    return;
                }
                continue;
            }
            if (Pairs.face(l.getYaw(), at.getYaw(), dx, dy, dz, near) && !busy(o) && may(o)) {
                found = o;
            }
        }
        if (found == null) {
            a.near = null;
            a.nearFor = 0;
        } else if (!found.getUniqueId().equals(a.near)) {
            a.near = found.getUniqueId();
            a.nearFor = 1;
        } else if (++a.nearFor >= CLOSE) {
            join(a, found).drawnIn = true;
        }
    }

    /** Whether somebody has their hands full, or had a hug they didn't ask for a moment ago: standing there is no yes. */
    private boolean busy(Player p) {
        return p.isHandRaised() || letBe.getOrDefault(p.getUniqueId(), 0L) > clock;
    }

    /** Whether {@code p} can be one of two now. Their own pause doesn't matter for that. */
    private boolean may(Player p) {
        return settings.enabled() && p.hasPermission(USE) && EmoteRules.refusal(now(p).rested()) == null;
    }

    /** Both hold it out already. */
    private void both(EmoteAct a, EmoteAct b) {
        Pair pair = new Pair(a, b, clock + 7 - EmoteMoves.offer(a.emote), clock);
        a.with(pair);
        b.with(pair);
        a.met();
        b.met();
    }

    /** Somebody comes to whoever holds it out, by standing there or by a tap: from their own eyes they see the other. */
    private EmoteAct join(EmoteAct a, Player o) {
        DressService dress = plugin.wardrobe();
        Worn worn = dress == null ? new Worn(null, null, null, null, null, null) : dress.worn(o);
        EmoteAct b = new EmoteAct(this, o, look(o, worn), a.emote, o.getLocation().getYaw(),
                Bedrock.is(o) || !draws(o) ? Own.NONE : Own.EYES);
        acts.put(o.getUniqueId(), b);
        together(a, b);
        return b;
    }

    private void together(EmoteAct a, EmoteAct b) {
        Pair pair = new Pair(a, b, clock + EmoteAct.START, clock + EmoteAct.START);
        a.with(pair);
        b.with(pair);
        a.met();
    }

    // ---- ours answer -----------------------------------------------------------------------------------------------------------

    /** One of ours who will answer. */
    private record Soon(long when, UUID body, UUID to, EmoteAct asked) {
    }

    private static boolean always(Person who) {
        return who == Regulars.PIP || who == People.THIMBLE;
    }

    /** Whoever of ours stands in front of {@code p}, sees them, has nothing else to do, and will answer; or null. */
    private Mannequin answerer(Player p) {
        PeopleLooks people = plugin.people();
        if (people == null || !visits(p)) {
            return null;
        }
        Location l = p.getLocation();
        Mannequin best = null;
        double least = Double.MAX_VALUE;
        for (Entity e : p.getNearbyEntities(AnswerRules.NEAR, 3, AnswerRules.NEAR)) {
            if (!(e instanceof Mannequin m) || !p.canSee(m)) {
                continue;
            }
            Person who = people.who(m.getUniqueId());
            if (who != null && acts.containsKey(m.getUniqueId()) && !always(who)) {
                continue;
            }
            Long when = answered.get(m.getUniqueId());
            double dx = m.getX() - l.getX();
            double dz = m.getZ() - l.getZ();
            if (who == null || !EmoteArt.PEOPLE.contains(who) || when != null && clock - when < AnswerRules.EACH
                    && !always(who) || Math.hypot(dx, dz) >= least || !Pairs.before(l.getYaw(), dx, dz, AnswerRules.NEAR, AnswerRules.ASIDE)
                    || blocked(p.getEyeLocation(), m.getEyeLocation().toVector(), 0)
                    || !hold(m.getUniqueId(), 0)) {
                continue;
            }
            least = Math.hypot(dx, dz);
            best = m;
        }
        return best != null && AnswerRules.answers(always(people.who(best.getUniqueId())),
                ThreadLocalRandom.current().nextDouble()) ? best : null;
    }

    /** Ask whoever looks after this one to let them stand still for so many ticks. @return whether they can now */
    private boolean hold(UUID body, int ticks) {
        return Clubhouse.holdRegular(plugin.games(), body, ticks) || Castle.holdHostess(plugin.games(), body, ticks);
    }

    private void answer(Soon s) {
        PeopleLooks people = plugin.people();
        Player to = Bukkit.getPlayer(s.to);
        if (people == null || to == null || !(Bukkit.getEntity(s.body) instanceof Mannequin m) || !m.isValid()
                || acts.containsKey(s.body) || !m.getWorld().equals(to.getWorld())) {
            return;
        }
        Person who = people.who(s.body);
        boolean on = acts.get(s.to) == s.asked;
        Emote asked = s.asked.emote;
        if (who == null || !on && asked.two() || !hold(s.body, 0)) {
            return;
        }
        Location at = m.getLocation();
        double dx = to.getX() - at.getX();
        double dz = to.getZ() - at.getZ();
        boolean sits = m.isInsideVehicle();
        Emote e = AnswerRules.answer(asked, Look.skirted(who), sits, ThreadLocalRandom.current().nextDouble());
        if (e.two() && (!s.asked.waits() || Math.hypot(dx, dz) > AnswerRules.STEPS || Math.abs(to.getY() - at.getY()) > Pairs.STEP)) {
            e = Emote.WAVE;
        }
        if (e == Emote.CATCH && clock - s.when > AnswerRules.CAUGHT) {
            e = Emote.WAVE;
        }
        EmoteAct a = new EmoteAct(this, m, Look.of(who), e, Pairs.yaw(dx, dz), Own.NONE);
        hold(s.body, a.length() + 30);
        acts.put(s.body, a);
        if (e.two()) {
            together(s.asked, a);
        }
    }

    // ---- the heart of a kiss ----------------------------------------------------------------------------------------------------

    /** Somebody has blown a kiss: a heart floats to whoever they look at. */
    void heart(EmoteAct a) {
        Location from = a.at(0.1, 1.55, a.outside() || a.player == null ? 0.5 : 0.9);
        LivingEntity to = null;
        double least = Double.MAX_VALUE;
        for (Entity e : a.who.getNearbyEntities(KISS_FAR, 5, KISS_FAR)) {
            if (!(e instanceof Player || e instanceof Mannequin) || a.player != null && !a.player.canSee(e)) {
                continue;
            }
            double dx = e.getX() - from.getX();
            double dz = e.getZ() - from.getZ();
            double yaw = Pairs.yaw(a.ahead().getX(), a.ahead().getZ());
            double wide = KISS_ASIDE + Math.toDegrees(Math.atan2(0.5, Math.max(1, Math.hypot(dx, dz)))); // near, one is broad
            if (Pairs.before(yaw, dx, dz, KISS_FAR, wide) && Math.hypot(dx, dz) < least
                    && !blocked(from, ((LivingEntity) e).getEyeLocation().toVector(), 0)) {
                least = Math.hypot(dx, dz);
                to = (LivingEntity) e;
            }
        }
        Location there;
        if (to == null) {
            there = from.clone().add(a.ahead().multiply(KISS_AIR)).add(0, 0.15, 0);
        } else { // it stops a little before their face: right before the eyes it would fill the whole picture
            Vector way = from.toVector().subtract(to.getEyeLocation().toVector());
            double stop = to instanceof Player ? 1.2 : 0.7;
            there = to.getEyeLocation().add(way.clone().normalize().multiply(Math.min(stop, way.length() / 2)));
        }
        hearts.add(new Heart(a, from, there));
    }

    private final class Heart {
        private static final int TAKES = AnswerRules.HEART_THERE - 16;
        private final ItemDisplay heart;
        private final List<Player> draw = new ArrayList<>();
        private final List<Player> plain = new ArrayList<>();
        private final Location from;
        private final Location to;
        private final Vector side;
        private int t;

        Heart(EmoteAct a, Location from, Location to) {
            this.from = from;
            this.to = to;
            this.side = new Vector(-a.ahead().getZ(), 0, a.ahead().getX());
            from.setYaw(0);
            from.setPitch(0);
            List<Player> all = new ArrayList<>(a.others());
            if (a.player != null) {
                all.add(a.player);
            }
            all.forEach(p -> (draws(p) ? draw : plain).add(p));
            heart = from.getWorld().spawn(from, ItemDisplay.class, d -> {
                mark(d);
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemStack(Look.item(EmoteArt.HEART));
                d.setBillboard(Display.Billboard.CENTER);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setTeleportDuration(3);
                d.setTransformation(shape(0.08));
            });
            draw.forEach(p -> p.showEntity(plugin, heart));
        }

        private static Transformation shape(double size) {
            return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f((float) size), new Quaternionf());
        }

        boolean tick() {
            t++;
            double k = Math.min(1, t / (double) TAKES);
            if (t % 2 == 0) {
                Location l = from.clone().add(to.toVector().subtract(from.toVector()).multiply(k));
                l.add(0, Math.sin(k * Math.PI) * 0.35, 0).add(side.clone().multiply(Math.sin(k * 9) * 0.12));
                heart.teleport(l);
                heart.setInterpolationDelay(0);
                heart.setInterpolationDuration(3);
                // it grows on its way, beats, and is small again when it is there
                heart.setTransformation(shape(0.16 + 0.24 * Math.sin(Math.min(1, k * 1.15) * Math.PI) + 0.03 * Math.sin(t) + 0.06 * k));
                if (t % 4 == 0) {
                    plain.forEach(p -> p.spawnParticle(Particle.HEART, l, 1, 0, 0, 0, 0));
                }
            }
            if (t < TAKES + 1) {
                return true;
            }
            Location over = to.clone().add(0, 0.45, 0); // over the eyes, not before them
            for (List<Player> l : List.of(draw, plain)) {
                for (Player p : l) {
                    p.spawnParticle(Particle.HEART, over, 4, 0.35, 0.15, 0.35, 0);
                    p.playSound(to, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.5f);
                }
            }
            return false;
        }

        void remove() {
            heart.remove();
        }
    }

    // ---- what ends it ------------------------------------------------------------------------------------------------------------

    private void stop(Entity e) {
        if (!acts.isEmpty()) {
            end(e.getUniqueId());
        }
    }

    /**
     * A key to walk, jump or crouch that is pressed anew; one that was down already when it began doesn't count
     * ({@link EmoteRules#SETTLED}).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onKey(PlayerInputEvent e) {
        EmoteAct a = acts.get(e.getPlayer().getUniqueId());
        if (a == null || a.t < EmoteRules.SETTLED) {
            return;
        }
        Input was = e.getPlayer().getCurrentInput();
        Input is = e.getInput();
        if (is.isForward() && !was.isForward() || is.isBackward() && !was.isBackward() || is.isLeft() && !was.isLeft()
                || is.isRight() && !was.isRight() || is.isJump() && !was.isJump() || is.isSneak() && !was.isSneak()) {
            stop(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSneak(PlayerToggleSneakEvent e) {
        EmoteAct a = acts.get(e.getPlayer().getUniqueId());
        if (a != null && e.isSneaking() && a.t >= EmoteRules.SETTLED) {
            stop(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        stop(e.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        stop(e.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        stop(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        stop(e.getPlayer());
        acts.values().forEach(a -> a.forget(e.getPlayer().getUniqueId()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMode(PlayerGameModeChangeEvent e) {
        stop(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent e) {
        stop(e.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWindow(InventoryOpenEvent e) {
        stop(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWheel(PlayerItemHeldEvent e) {
        stop(e.getPlayer());
    }

    /** With their own eyes in their head a click is a click, and the move is over. (With them away the angels stop it.) */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(PlayerInteractEvent e) {
        EmoteAct a = acts.get(e.getPlayer().getUniqueId());
        if (a != null && !a.outside() && a.t >= EmoteRules.SETTLED) {
            end(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        stop(e.getDamager());
    }

    /** A tap on somebody who holds up a hand or opens their arms: here I am. */
    @EventHandler(priority = EventPriority.LOW)
    public void onTap(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        EmoteAct a = acts.get(e.getRightClicked().getUniqueId());
        if (a == null || a.player == null || !a.waits()) {
            EmoteAct own = acts.get(p.getUniqueId());
            // one tap is told twice, for each hand: the second is not another one, which would end what the first began
            if (own != null && !own.outside() && own.t >= EmoteRules.SETTLED) {
                end(p.getUniqueId());
            }
            return;
        }
        Location l = a.stands;
        Location at = p.getLocation();
        if (may(p) && Math.abs(at.getY() - l.getY()) <= Pairs.STEP && at.distance(l) <= Pairs.ASKED_NEAR) {
            e.setCancelled(true);
            join(a, p);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrack(PlayerTrackEntityEvent e) {
        EmoteAct a = acts.isEmpty() ? null : acts.get(e.getEntity().getUniqueId());
        if (a != null) {
            a.anew(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        end(id);
        acts.values().forEach(a -> a.forget(id));
        ended.remove(id);
        swapped.remove(id);
        letBe.remove(id);
        // what they did last is kept while the server runs: it is one word
    }

    public List<String> statusLines() {
        Set<Emote> on = new HashSet<>();
        acts.values().forEach(a -> on.add(a.emote));
        return List.of("&bEmotes: " + (settings.enabled() ? "&aon" : "&coff") + "&7, one's own view: "
                        + settings.view().name().toLowerCase(java.util.Locale.ROOT) + ", answers: " + (settings.answers() ? "on" : "off"),
                "&7Now: " + acts.size() + " " + on + "; seeing oneself from the front: "
                        + (camera().works() ? "works" : "&cnot on this server"));
    }
}
