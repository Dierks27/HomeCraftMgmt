package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.crafting.BukkitRecipes;
import com.dierks.homecraft.crafting.RecipeLedger;
import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.FluteArt;
import com.dierks.homecraft.unicorn.UnicornRules.Call;
import com.dierks.homecraft.unicorn.UnicornRules.Follow;
import com.dierks.homecraft.unicorn.UnicornWays.Cell;
import com.dierks.homecraft.unicorn.UnicornWays.Meeting;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.Whereabouts;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The unicorn: a white horse with a rainbow mane, golden hooves and a horn, to call and ride.
 *
 * <p><b>What it is.</b> A vanilla horse (white, no markings), tamed, saddled and owned by its rider, wearing the coat
 * ({@link UnicornItems#coat}: horse armour of no value whose equipment asset paints the mane, tail and hooves), with a
 * horn: an item display that rides on it and turns as its head is seen to ({@link HornTurn}). It is tagged
 * with its owner, never saved, can't be hurt, leashed, bred, pushed through a portal or into a boat, tramples
 * nothing and drops nothing; its inventory opens (so the E key shows your own things while you ride) but nothing in it
 * moves. Only its owner rides it.
 *
 * <p><b>A call</b> ({@link #call}) is a tune on the Unicorn Flute ({@link UnicornFlutes}), and the unicorn comes running:
 * it appears some way off where there is a way for it, best where its rider looks, gallops up, whinnies and lowers its
 * head ({@link UnicornWays}). When it hasn't got there after a few seconds it is simply there. One that is beside its
 * rider answers with a whinny and a hop. To somebody in a house or a cave it comes as near as there is open sky and
 * waits, and a glittering way leads out to it; with no open place near, a picture says to go outside. The very first time
 * after it became theirs it comes by itself ({@link #surprise}).
 *
 * <p><b>Goodbye.</b> Played while it stands beside its rider, who looks away from it, the flute sends it away
 * ({@link UnicornRules#farewell}): it bows, trots off and is gone with a twinkle ({@link #leaving}), and comes back only when
 * it is called. A picture of a waving hand is up as long as the flute would do that, and without it there is no goodbye
 * ({@link #hint}). A click at it or nearly at it gets on, with the flute in the hand too.
 *
 * <p><b>It is always well</b>, and looks it: a full row of hearts ({@link UnicornRules#HEALTH}). Who feeds it, gives it a potion
 * that heals or strokes it gets hearts, a whinny and its nose ({@link UnicornCare}). Now and then, seldom, three of its hearts are
 * down and a bubble over it shows what would help ({@link UnicornNeeds}); whatever is kind makes it well.
 *
 * <p><b>One each.</b> {@link UnicornRules.Book} holds who has which out. It is sent away when you log off, change world,
 * die, go into a game, or leave it far behind ({@link UnicornRules#sentAway}), and anything tagged as a unicorn that the
 * book doesn't know (after a crash, in a chunk that loads) is removed when seen.
 *
 * <p><b>Riding</b> is gentle ({@code unicorn.speed}, {@code unicorn.jump}): it walks up two blocks, jumps high and softly,
 * swims, and nothing hurts it. <b>It floats</b> ({@link UnicornGlide}): when it falls its wings open ({@link UnicornWings})
 * and it glides down, steered as ever, and never up. No fall, fire or lava hurts whoever sits on it
 * ({@link UnicornRules#spares}), and who leaves it in the air floats the rest ({@link UnicornFloat}). With
 * {@code unicorn.glide: false} all that is gone and it is a horse again, whose long falls hurt its rider.
 *
 * <p><b>Its wings are dyed</b> with a click ({@link #paint}): any dye gives them its colour, the {@link RainbowDye} all of
 * them, water washes them white again. The colour is a row beside the unicorn's own.
 * Sparkles follow it when it moves, and little flowers bloom behind it for a moment: block displays, never blocks.
 * With nobody on it, it walks after its owner. Main thread only.
 */
public final class UnicornService implements Listener {

    /** The permission to call and ride a unicorn (everyone has it; the unicorn itself must be theirs). */
    public static final String USE = "hcm.unicorn.use";
    /** Clicks nearer together than this are one call (ticks): the tune is played to its end. */
    static final int CALL_GAP_TICKS = FluteTune.TICKS;
    /** How fast it gallops to its rider (movement speed; about eight blocks a second). */
    static final double GALLOP = 0.44;
    /** It stands there at the latest this long after setting out (ticks), and longer the longer its way is. */
    static final int COMES_IN = 60;
    static final int COMES_IN_A_STEP = 4;
    /** The glittering way to a unicorn that waits is shown this long (ticks); another call shows it again. */
    static final int WAY_SHOWN = 20 * 40;
    /** A new unicorn comes by itself this long after its rider is home (ticks), and if there is no place for it yet ... */
    static final int SURPRISE_AFTER = 60;
    /** ... it tries again this much later. */
    static final int SURPRISE_AGAIN = 20 * 20;
    /** A flower stays this long (ticks), and at most this many stand behind one unicorn. */
    static final int FLOWER_TICKS = 50;
    static final int MAX_FLOWERS = 14;
    static final float HORN_SIZE = 0.55f;
    static final float HORN_TILT = (float) Math.toRadians(30);
    static final Material[] FLOWERS = {Material.POPPY, Material.DANDELION, Material.AZURE_BLUET, Material.CORNFLOWER,
            Material.PINK_TULIP, Material.OXEYE_DAISY, Material.ALLIUM};
    /** Its wings stay open this long to show a new colour, and to say hello (ticks). */
    static final int LOOK = 70;
    static final int HELLO = 45;
    /** A step is this much higher than it says, for the snow or the carpet that lies on it (blocks). */
    static final double SNOW = 0.2;
    /** A click and another one so many ticks later at the most wash the rainbow off; a button that is held doesn't. */
    static final int ASKED = 100;
    static final int HELD_BUTTON = 8;
    /** On whoever rides through lava or fire: the last good place before it, for who comes back without their unicorn. */
    private static final NamespacedKey BACK = new NamespacedKey("homecraftmanagement", "unicorn_back");
    /** How long it bows before it goes, and how long it trots at the most (ticks). */
    static final int BOWS = 34;
    static final int TROTS = 70;
    /** Its nose is down this long for somebody kind (ticks). */
    static final int NUZZLES = 24;
    /** The bells of a glide, one after the other. */
    private static final float[] BELLS = {1.5f, 1.26f, 1.12f, 1.34f, 1.0f, 1.26f};
    static final int[] SPARKLE = {0xFF8FC8, 0xC08BFF, 0x7CC4F2, 0x8EE0A0, 0xFFE25A};

    /** One of a unicorn's horns: drawn by the pack or an end rod, and turned for its rider's eyes or everybody else's. */
    private static final class Horn {
        final UUID id;
        final boolean pack;
        final boolean riders;
        /** How far the head it stands on is bowed (degrees). */
        float bow;

        Horn(UUID id, boolean pack, boolean riders) {
            this.id = id;
            this.pack = pack;
            this.riders = riders;
        }
    }

    /** One unicorn that is out. */
    private static final class Out {
        final UUID owner;
        final UUID horse;
        /** Its horns: one is seen by each player ({@link #showHorn}). */
        final List<Horn> horns = new ArrayList<>(4);
        final HornTurn turn = new HornTurn();
        /** Who rides it, as the horns were last shown. */
        UUID rider;
        Location last;
        int sinceFlower;
        final List<UUID> flowers = new ArrayList<>();
        final Map<UUID, Integer> flowerAge = new HashMap<>();
        /** Where it is running to, since when and until when at the latest; null while it isn't. */
        Location to;
        int since;
        int by;
        /** It waits outside for its rider, who sees the way there until then. */
        boolean waits;
        List<Location> way = List.of();
        int wayUntil;
        boolean grazes;
        final UnicornGlide glide = new UnicornGlide();
        /** Its wings; null with {@code unicorn.wings} off. */
        UnicornWings wings;
        /** Whoever sat on it a tick ago, and whether it was in the air. */
        Player sat;
        /** The last place it stood on out of the fire, and whether its rider has it on them ({@link #BACK}). */
        Location safe;
        boolean noted;
        /** It is being sent away just now. */
        boolean goes;
        /** When it was last asked to wash its rainbow off. */
        int washed = -ASKED;
        /** Since when it has stood beside its rider with nobody on it. */
        int here;
        /** It says goodbye since then (0: it doesn't), from there, and trots off to there (null: no room to). */
        int bye;
        Location from;
        Location off;
        /** When it was given something lately, when it last was or was stroked, and when it last took something costly. */
        final ArrayDeque<Integer> bites = new ArrayDeque<>();
        int cared = -UnicornCare.LATELY;
        int dear = -UnicornCare.LATELY;
        /** It lifts its nose again then (0: it isn't down). */
        int nose;
        /** What it needs is in here, and this is the bubble over it: the pack's picture, and a plain thing. */
        final Rode rode;
        UUID bubble;
        UUID plain;

        Out(UUID owner, UUID horse, Rode rode) {
            this.owner = owner;
            this.horse = horse;
            this.rode = rode;
        }
    }

    private final HomeCraftManagement plugin;
    private final DressService wardrobe;
    private final UnicornFlutes flutes;
    private final UnicornRules.Book book = new UnicornRules.Book();
    private final Map<UUID, Out> out = new HashMap<>();
    private final SplittableRandom rng = new SplittableRandom();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private UnicornSettings settings = UnicornSettings.OFF;
    private int ticks;
    /** The tick of each player's last call by a click. */
    private final Map<UUID, Integer> lastCall = new HashMap<>();
    /** Who floats down without their unicorn. */
    private final UnicornFloat floats = new UnicornFloat(this::atHome);
    /** The long bands behind the ones that glide. */
    private final UnicornTrail bands;
    /** The tick of each player's last tap on a unicorn: the same click pours no water out behind it. */
    private final Map<UUID, Integer> lastTap = new HashMap<>();
    /** Whose press of the button has just fed, dyed, stroked or mounted a unicorn: when, and when it was last heard of ({@link #stillDown}). */
    private final Map<UUID, int[]> pressed = new HashMap<>();
    /**
     * How long each rider has ridden since their unicorn last needed something, and when that was (ticks); and what it needs
     * now (null: nothing) and since when. It is kept here, so that sending it away and calling it again is no cure.
     */
    private static final class Rode {
        int ridden;
        int last;
        UnicornNeeds.Need need;
        int needs;
    }

    private final Map<UUID, Rode> rode = new HashMap<>();
    /** What each player who holds their flute is shown that it would do, since when, and since when they have stood where. */
    private static final class Hinted {
        UnicornRules.Hint what = UnicornRules.Hint.NONE;
        int since;
        int still;
        Location at;
    }

    private final Map<UUID, Hinted> hinted = new HashMap<>();
    /** From which tick on somebody's new unicorn may come by itself. */
    private final Map<UUID, Integer> surpriseAt = new HashMap<>();

    public UnicornService(HomeCraftManagement plugin, DressService wardrobe) {
        this.plugin = plugin;
        this.wardrobe = wardrobe;
        this.flutes = new UnicornFlutes(plugin, wardrobe);
        this.bands = new UnicornTrail(plugin);
    }

    // ---- life ----------------------------------------------------------------------------------------------------

    public void start() {
        readSettings();
        int n = sweep();
        if (n > 0) {
            plugin.getLogger().info("Unicorn: removed " + n + " leftover unicorn part(s).");
        }
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L));
    }

    // ---- the Rainbow Dye's recipe ------------------------------------------------------------------------------------

    /** This owner's name in the plugin's {@code crafting.RecipeLedger}. */
    static final String OWNER = "unicorn";
    /** The Rainbow Dye's recipe. */
    static final NamespacedKey RECIPE = new NamespacedKey("homecraftmanagement", "rainbow_dye");
    private boolean recipeOn;

    /**
     * The Rainbow Dye's recipe as the settings want it: called once the pack has started (whether the recipe carries its
     * picture is known then) and at each reload. Through the plugin's {@code RecipeLedger}, so a reload that changes nothing about it
     * sends the players nothing.
     */
    public void registerRecipe() {
        Map<NamespacedKey, RecipeLedger.Want<Recipe>> wants = new LinkedHashMap<>();
        if (settings.enabled() && settings.rainbowDye()) {
            try {
                ItemStack result = KitchenItems.look(RainbowDye.ID, 1, plugin.wand() != null && plugin.wand().pictured());
                ShapelessRecipe r = new ShapelessRecipe(RECIPE, result);
                RainbowDye.RECIPE.forEach(r::addIngredient);
                r.setGroup("homecraft");
                r.setCategory(org.bukkit.inventory.recipe.CraftingBookCategory.MISC);
                wants.put(RECIPE, new RecipeLedger.Want<>(List.of(RainbowDye.RECIPE, BukkitRecipes.print(result)), r));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Unicorn: the Rainbow Dye's recipe could not be made: " + e.getMessage());
            }
        }
        plugin.recipes().sync(OWNER, wants, done -> {
            recipeOn = done.held().contains(RECIPE);
            for (String why : done.failed().values()) {
                plugin.getLogger().warning("Unicorn: the server refused the Rainbow Dye's recipe (" + why + ").");
            }
            if (!done.added().isEmpty()) {
                Bukkit.getOnlinePlayers().forEach(this::unlockFor);
            }
        });
    }

    /** The recipe in {@code p}'s recipe book (a known one stays as it is). */
    private void unlockFor(Player p) {
        try {
            if (recipeOn) {
                p.discoverRecipe(RECIPE);
            }
        } catch (RuntimeException e) {
            plugin.getLogger().fine("Unicorn: couldn't unlock the Rainbow Dye's recipe for " + p.getName() + ": " + e);
        }
    }

    /**
     * {@code /hcm reload}: the settings read again, and every unicorn that is out made to match them: its pace and its
     * landing, and its horn and wings taken off and put on again, so {@code unicorn.horn}, {@code horn_forward} and
     * {@code horn_up} show at once (they are there to be nudged until the horn sits right).
     */
    public void reload() {
        readSettings();
        registerRecipe();
        for (Out o : new ArrayList<>(out.values())) {
            AbstractHorse h = horse(o);
            if (h != null) {
                try {
                    tune(h);
                    well(h, o.rode.need);
                    horns(o, h);
                    wings(o, h);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Unicorn: a unicorn couldn't take the new settings; it is"
                            + " sent away", e);
                    forget(o);
                }
            }
        }
    }

    /** The horn of {@code o} as the settings have it now: any that rides is removed, and (with the horn on) made again. */
    private void horns(Out o, AbstractHorse h) {
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part != null) {
                h.removePassenger(part);
                part.remove();
            }
        }
        o.horns.clear();
        if (settings.horn()) {
            for (boolean riders : new boolean[]{false, true}) {
                o.horns.add(new Horn(hornOn(h, true), true, riders));
                o.horns.add(new Horn(hornOn(h, false), false, riders));
            }
            showHorn(o);
        }
    }

    /** The wings of {@code o}, folded, in its owner's colour; none with {@code unicorn.wings} off. */
    private void wings(Out o, AbstractHorse h) {
        if (o.wings != null) {
            o.wings.clear(h);
        }
        o.wings = settings.wings() ? new UnicornWings(plugin, wardrobe::draws, wardrobe.wings(o.owner)) : null;
        if (o.wings != null) {
            o.wings.show(h, o.rider);
        }
    }

    private void readSettings() {
        settings = UnicornSettings.parse(plugin.getConfig(), s -> plugin.getLogger().warning("Unicorn: " + s));
    }

    /** On disable: every unicorn goes, while the worlds are still up. */
    public void stop() {
        for (BukkitTask t : tasks) {
            t.cancel();
        }
        tasks.clear();
        dismissAll("the server is stopping");
        floats.clear();
        bands.clear();
        sweep();
        recipeOn = false;
        try {
            plugin.recipes().release(OWNER);
        } catch (RuntimeException e) {
            // the server is going, and its recipes with it
        }
    }

    public UnicornSettings settings() {
        return settings;
    }

    /** How many unicorns are out. */
    public int count() {
        return out.size();
    }

    // ---- where -----------------------------------------------------------------------------------------------------

    private boolean worldAllowed(World w) {
        return settings.worlds().isEmpty() ? plugin.sandbox().allowed(w)
                : settings.worlds().contains(w.getName().toLowerCase(Locale.ROOT));
    }

    /** Whether the unicorns are on for {@code p}: the switch, and their own permission ({@link #USE}). */
    public boolean on(Player p) {
        return settings.enabled() && p.hasPermission(USE);
    }

    /**
     * Why {@code p} can't call a unicorn here (or get on theirs), or null. Every way to call asks here: the flute, the
     * command, the Wardrobe's tile. Without {@link #USE} the unicorns are off for that player.
     */
    private UnicornRules.No refusal(Player p) {
        boolean inSession;
        boolean inRound;
        boolean home;
        boolean gamesWorld;
        try {
            inSession = Whereabouts.inGameSession(plugin, p);
            inRound = flutes.round(p) != null;
            home = Whereabouts.homeFromGames(plugin, p);
            gamesWorld = Whereabouts.gamesWorld(plugin, p.getWorld());
        } catch (RuntimeException e) {
            return UnicornRules.No.NOT_NOW;
        }
        return UnicornRules.refusal(on(p), wardrobe.ownsUnicorn(p.getUniqueId()), p.isDead(),
                p.getGameMode() == GameMode.SPECTATOR, inSession, inRound, home, gamesWorld, worldAllowed(p.getWorld()));
    }

    // ---- a call ----------------------------------------------------------------------------------------------------

    /**
     * {@code p} calls their unicorn: the tune is played, and when it has rung out the unicorn comes ({@link #answer}).
     * Where it can't come they are told what to do instead.
     */
    public void call(Player p) {
        play(p, false);
    }

    /** The tune; {@code flute}: on the flute itself, which also says goodbye ({@link UnicornRules#farewell}). */
    private void play(Player p, boolean flute) {
        boolean bye = flute && refusal(p) == null && told(p) && farewell(p);
        Integer last = lastCall.get(p.getUniqueId());
        if (last != null && ticks - last < CALL_GAP_TICKS) {
            return; // however fast the button is pressed
        }
        lastCall.put(p.getUniqueId(), ticks);
        UnicornRules.No no = refusal(p);
        if (no == UnicornRules.No.AT_HOME) {
            flutes.sayAtHome(p);
            return;
        }
        if (no == UnicornRules.No.PLAYING) {
            flutes.sayPlaying(p);
            return;
        }
        if (no != null) {
            p.sendMessage(Text.of("&d" + no.words()));
            p.playSound(p.getLocation(), Sound.ENTITY_HORSE_BREATHE, 0.6f, 1.2f);
            return;
        }
        flutes.play(p);
        if (bye) {
            flutes.say(p, FluteArt.Said.GOODBYE, "Goodbye, unicorn!", "Play again and it comes.");
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isConnected() && refusal(p) == null) {
                Out o = out.get(p.getUniqueId());
                if (bye && o != null && does(p, o) == Call.GREET && !ridden(horse(o))) {
                    goodbye(o, horse(o), p);
                } else {
                    answer(p);
                }
            }
        }, FluteTune.TICKS);
    }

    /** What a call of {@code p}'s would do about {@code o} (null: none is out). */
    private Call does(Player p, Out o) {
        AbstractHorse h = o == null ? null : horse(o);
        boolean sameWorld = h != null && h.getWorld().equals(p.getWorld());
        double distance = sameWorld ? h.getLocation().distance(p.getLocation()) : Double.MAX_VALUE;
        Call what = UnicornRules.call(h != null, h != null && h.equals(p.getVehicle()), sameWorld, distance,
                settings.comeDistance());
        return what == Call.GREET && !p.hasLineOfSight(h) ? Call.COME : what; // just the other side of a wall
    }

    private static boolean ridden(AbstractHorse h) {
        return h.getPassengers().stream().anyMatch(e -> e instanceof Player);
    }

    /** Where {@code p} looks, with {@code h} near them. */
    private static UnicornRules.Look look(Player p, AbstractHorse h) {
        Location eye = p.getEyeLocation();
        Vector to = h.getBoundingBox().getCenter().subtract(eye.toVector());
        double far = Math.max(1e-6, to.length());
        return UnicornRules.look(far, to.dot(eye.getDirection()) / far, h.getWidth() / 2);
    }

    /** With the flute in the hand {@code p} clicks a little beside their unicorn: they get on, as with a click at it. */
    private boolean getsOnNearly(Player p) {
        Out o = out.get(p.getUniqueId());
        AbstractHorse h = o == null || o.to != null || o.bye > 0 || p.isInsideVehicle() || refusal(p) != null ? null : horse(o);
        if (h == null || ridden(h) || does(p, o) != Call.GREET || look(p, h) != UnicornRules.Look.AT_IT) {
            return false;
        }
        getOn(p, h);
        return true;
    }

    private void getOn(Player p, AbstractHorse h) {
        h.setEatingGrass(false);
        h.getPathfinder().stopPathfinding();
        h.addPassenger(p);
        pressed.put(p.getUniqueId(), new int[]{ticks - UnicornCare.THANKS, ticks}); // up there nobody eats the apple it left
    }

    // ---- goodbye -----------------------------------------------------------------------------------------------------

    /** Whether the flute, played now by {@code p}, would say goodbye. */
    private boolean farewell(Player p) {
        Out o = settings.goodbye() ? out.get(p.getUniqueId()) : null;
        AbstractHorse h = o == null ? null : horse(o);
        Integer last = lastCall.get(p.getUniqueId());
        Hinted seen = hinted.get(p.getUniqueId());
        return h != null && seen != null && UnicornRules.farewell(does(p, o), o.to != null || o.waits || o.bye > 0, ridden(h),
                look(p, h), ticks - o.here, last == null ? Integer.MAX_VALUE : ticks - last, ticks - seen.still);
    }

    /** Whether the waving hand is up before {@code p}'s eyes, and has been long enough to be seen. */
    private boolean told(Player p) {
        Hinted seen = hinted.get(p.getUniqueId());
        return seen != null && seen.what == UnicornRules.Hint.GOODBYE && ticks - seen.since >= UnicornRules.TOLD
                && flutes.says(p, FluteArt.Said.GOODBYE);
    }

    /** It turns to its rider, whinnies and bows, with its wings open ({@link #leaving} does the rest). */
    private void goodbye(Out o, AbstractHorse h, Player owner) {
        o.bye = ticks;
        o.from = h.getLocation();
        faces(h, owner);
        h.setEatingGrass(true);
        h.getWorld().playSound(h.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 0.9f, 1.35f);
        h.getWorld().spawnParticle(Particle.HEART, h.getLocation().add(0, 2.2, 0), 3, 0.4, 0.2, 0.4, 0);
        if (o.wings != null) {
            o.wings.open(BOWS, WingBeat.From.FRONT);
        }
    }

    /** One tick of its going: up from its bow, off at a trot, and after some steps there is only a twinkle. */
    private void leaving(Out o, AbstractHorse h, Player owner) {
        int age = ticks - o.bye;
        Location at = h.getLocation();
        World w = h.getWorld();
        if (age == BOWS) {
            h.setEatingGrass(false);
            Cell to = new UnicornWays(new UnicornGround(w)).off(new Cell(at.getBlockX(), (int) Math.floor(at.getY() + 0.01),
                    at.getBlockZ()), owner.getLocation().getX(), owner.getLocation().getZ());
            o.off = to == null ? null : middle(w, to);
        } else if (age == BOWS + 6) {
            w.playSound(at, Sound.ENTITY_HORSE_AMBIENT, 0.8f, 1.6f);
        }
        if (age <= BOWS) {
            return;
        }
        double gone = Math.hypot(at.getX() - o.from.getX(), at.getZ() - o.from.getZ());
        if (age > BOWS + TROTS || o.off == null && age > BOWS + 14 || gone > UnicornWays.GOES - 1.5
                || o.off != null && at.distanceSquared(o.off) < 1.5) {
            twinkle(at.add(0, 1.2, 0));
            forget(o);
            return;
        }
        if (o.off != null && (age - BOWS) % 10 == 1) {
            h.getPathfinder().moveTo(o.off, 1.25);
        }
        if (o.off != null && age % 6 == 0) {
            w.playSound(at, Sound.ENTITY_HORSE_STEP, 0.6f, 1.25f);
        }
    }

    /** Where it was: a ring of its colours and a few bells. */
    private void twinkle(Location at) {
        World w = at.getWorld();
        puff(at, 30);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            w.spawnParticle(Particle.DUST, at.clone().add(Math.cos(a) * 1.2, Math.sin(a) * 1.2, Math.sin(a) * 0.5), 1, 0.05,
                    0.05, 0.05, 0, new Particle.DustOptions(Color.fromRGB(SPARKLE[i % SPARKLE.length]), 1.4f));
        }
        w.spawnParticle(Particle.FIREWORK, at, 12, 0.3, 0.4, 0.3, 0.06);
        for (int i = 0; i < 3; i++) {
            float pitch = BELLS[i] + 0.3f;
            Bukkit.getScheduler().runTaskLater(plugin, () -> w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, pitch),
                    i * 4L);
        }
    }

    /** It thinks better of it: called back, or got on. */
    private static void stays(Out o, AbstractHorse h) {
        o.bye = 0;
        o.off = null;
        h.setEatingGrass(false);
        h.getPathfinder().stopPathfinding();
    }

    /**
     * Whoever has their flute in the hand sees what it does now: that it comes, once, and the waving hand for as long as it
     * would say goodbye.
     */
    private void hint(Player p) {
        PlayerInventory inv = p.getInventory();
        if (!settings.goodbye() || !UnicornItems.isCall(inv.getItemInMainHand())
                && !UnicornItems.isCall(inv.getItemInOffHand()) || refusal(p) != null) {
            if (hinted.remove(p.getUniqueId()) != null) {
                unwave(p);
            }
            return;
        }
        Hinted seen = hinted.computeIfAbsent(p.getUniqueId(), k -> new Hinted());
        Location at = p.getLocation();
        if (seen.at == null || !seen.at.getWorld().equals(at.getWorld()) || seen.at.distanceSquared(at) > 0.01) {
            seen.still = ticks;
        }
        seen.at = at;
        UnicornRules.Hint now = UnicornRules.hint(true, out.containsKey(p.getUniqueId()), farewell(p));
        if (now != UnicornRules.Hint.GOODBYE) {
            unwave(p);
        }
        if (now == UnicornRules.Hint.NONE) {
            seen.what = now;
        } else if (now == seen.what && (now == UnicornRules.Hint.COMES || flutes.stays(p, FluteArt.Said.GOODBYE))) {
            return; // it is up, or has been
        } else if (!flutes.speaking(p) && !UnicornFlutes.busy(p)) {
            seen.what = now;
            seen.since = ticks;
            if (now == UnicornRules.Hint.COMES) {
                flutes.say(p, FluteArt.Said.COMES, "Play your flute:", "your unicorn comes!");
            } else {
                flutes.say(p, FluteArt.Said.GOODBYE, "Play your flute:", "your unicorn says goodbye.");
            }
        }
    }

    /** The waving hand goes from before {@code p}'s eyes: the flute doesn't say goodbye any more. */
    private void unwave(Player p) {
        if (flutes.says(p, FluteArt.Said.GOODBYE) && !waves(p)) {
            flutes.hush(p, FluteArt.Said.GOODBYE);
            p.sendActionBar(Component.empty());
        }
    }

    /** Whether {@code p}'s unicorn is just saying goodbye, or about to. */
    private boolean waves(Player p) {
        Out o = out.get(p.getUniqueId());
        Integer last = lastCall.get(p.getUniqueId());
        return o == null || o.bye > 0 || last != null && ticks - last <= FluteTune.TICKS;
    }

    /** The tune has been heard: the unicorn answers from beside its rider, or comes. */
    private void answer(Player p) {
        Out o = out.get(p.getUniqueId());
        AbstractHorse h = o == null ? null : horse(o);
        if (o != null && h == null) {
            forget(o);
            o = null;
        }
        if (o != null && o.bye > 0) { // it was just going
            stays(o, h);
            o.here = ticks;
        }
        Call what = does(p, o);
        if (what == Call.RIDING || what == Call.GREET) {
            greet(h, what == Call.GREET);
            return;
        }
        if (!come(p, what == Call.COME ? o : null)) {
            if (what == Call.COME) {
                greet(h, false); // it is in sight, and there is no place nearer
                return;
            }
            flutes.say(p, FluteArt.Said.GO_OUTSIDE, "Go outside,", "then play your flute!");
            p.playSound(p.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 0.25f, 1.5f); // it heard, far away
        }
    }

    /** It answers where it is: a whinny, sparkles, and a little hop. */
    private void greet(AbstractHorse h, boolean hop) {
        World w = h.getWorld();
        w.playSound(h.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 0.8f, 1.5f);
        w.playSound(h.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
        puff(h.getLocation().add(0, 1.2, 0), 10);
        if (hop && h.isOnGround()) {
            h.setEatingGrass(false);
            h.setVelocity(new Vector(0, 0.42, 0));
        }
    }

    /** What {@code p} is asked to walk to at the most for a unicorn: out of the house, or only a step or two. */
    private Meeting meeting(UnicornWays ways, Player p, int steps) {
        Location at = p.getLocation();
        Vector look = at.getDirection();
        return ways.meet(at.getX(), at.getY(), at.getZ(), look.getX(), look.getZ(), steps);
    }

    /**
     * {@code p}'s unicorn comes running to them, or to the nearest place outside. {@code o} is the one that is out and in
     * sight: it runs from where it is when there is a way from there, and otherwise goes and comes from somewhere else.
     *
     * @return whether there is a place for it
     */
    private boolean come(Player p, Out o) {
        World w = p.getWorld();
        UnicornWays ways = new UnicornWays(new UnicornGround(w));
        Meeting m = meeting(ways, p, UnicornWays.STEPS);
        if (m == null) {
            return false;
        }
        // out of the house, or just the other side of its wall: then the way there is shown
        boolean hidden = m.away() || !p.hasLineOfSight(middle(w, m.place()).add(0, 1.4, 0));
        // looked at from the rider, or from the place itself when they are in the house and see nothing of it
        Location eye = hidden ? middle(w, m.place()) : p.getLocation();
        eye.setDirection(p.getLocation().getDirection());
        Vector look = eye.getDirection();
        if (o != null) {
            AbstractHorse there = horse(o);
            Location at = there.getLocation();
            for (Map.Entry<Cell, Integer> e : ways.comesFrom(m.place(), eye.getX(), eye.getZ(),
                    settings.comeDistance() + 4.0).entrySet()) {
                if (middle(w, e.getKey()).distanceSquared(at) < 2.5) {
                    run(o, there, w, m, hidden, e.getValue());
                    return true;
                }
            }
        }
        List<Cell> starts = ways.starts(m.place(), eye.getX(), eye.getZ(), look.getX(), look.getZ());
        Cell from = starts.isEmpty() ? null : starts.getFirst();
        for (int i = 0; i < Math.min(16, starts.size()) && !hidden; i++) {
            if (p.hasLineOfSight(middle(w, starts.get(i)).add(0, 1.4, 0))) {
                from = starts.get(i); // the best one they can see from where they stand
                break;
            }
        }
        dismiss(p.getUniqueId());
        Location start = middle(w, from == null ? m.place() : from);
        Location to = middle(w, m.place());
        if (from != null) {
            start.setDirection(to.toVector().subtract(start.toVector()).setY(0));
        }
        Out made = appear(p, start);
        AbstractHorse h = horse(made);
        if (h == null) {
            forget(made); // something else on the server lets no animal appear there
            return false;
        }
        wardrobe.metUnicorn(p);
        run(made, h, w, m, hidden, from == null ? 0 : (int) Math.ceil(start.distance(to)));
        return true;
    }

    private static Location middle(World w, Cell c) {
        return new Location(w, c.x() + 0.5, c.y(), c.z() + 0.5);
    }

    /** {@code h} sets out for the meeting place, {@code steps} away, and waits there for a rider who doesn't see it. */
    private void run(Out o, AbstractHorse h, World w, Meeting m, boolean hidden, int steps) {
        h.setEatingGrass(false);
        int by = ticks + COMES_IN + COMES_IN_A_STEP * steps;
        o.by = o.to == null ? by : Math.min(o.by, by); // called again and again, it still gets there
        o.to = middle(w, m.place());
        o.since = ticks;
        o.waits = hidden;
        o.wayUntil = ticks + WAY_SHOWN;
        o.way = new ArrayList<>();
        if (o.waits) {
            for (Cell c : m.way()) {
                o.way.add(middle(w, c).add(0, 0.35, 0));
            }
        }
    }

    /** One tick of its running: the way found again now and then, and there in the end whatever comes between. */
    private void running(Out o, AbstractHorse h, Player owner) {
        Location at = h.getLocation();
        double left = Math.hypot(o.to.getX() - at.getX(), o.to.getZ() - at.getZ());
        if (left < 1.5 && Math.abs(o.to.getY() - at.getY()) < 1.5) {
            arrived(o, h, owner);
        } else if (ticks >= o.by) {
            h.teleport(o.to);
            puff(o.to.clone().add(0, 1, 0), 16);
            arrived(o, h, owner);
        } else {
            if ((ticks - o.since) % 10 == 0) {
                h.setEatingGrass(false); // it doesn't stop to graze
                h.getPathfinder().moveTo(o.to, GALLOP / settings.speed());
            }
            if ((ticks - o.since) % 7 == 0) {
                h.getWorld().playSound(at, Sound.ENTITY_HORSE_GALLOP, 0.7f, 1.15f);
            }
        }
    }

    /** It is there: it turns to its rider, whinnies and lowers its head to be got on. */
    private void arrived(Out o, AbstractHorse h, Player owner) {
        o.to = null;
        o.here = ticks;
        h.setVelocity(new Vector());
        faces(h, owner);
        greet(h, false);
        h.setEatingGrass(true); // it lifts it again by itself after two seconds and a half
        if (o.wings != null) {
            o.wings.open(HELLO, WingBeat.From.FRONT);
        }
    }

    /** It stops and turns to {@code p}. */
    private static void faces(AbstractHorse h, Player p) {
        h.getPathfinder().stopPathfinding();
        Vector to = p.getLocation().toVector().subtract(h.getLocation().toVector()).setY(0);
        if (to.lengthSquared() > 0.01) {
            float yaw = h.getLocation().setDirection(to).getYaw();
            h.setRotation(yaw, 0f);
            h.setBodyYaw(yaw);
        }
    }

    /** While it waits outside: the way glitters for its rider, notes first and then lights that run along it. */
    private void showWay(Out o, AbstractHorse h, Player owner) {
        if (ticks > o.wayUntil) {
            o.waits = false; // she has other things to do: it goes after her again when she comes out
            return;
        }
        if (ticks % 100 == 0) {
            h.getWorld().playSound(h.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 1.4f, 1.5f);
        }
        if (ticks % 2 != 0) {
            return;
        }
        int n = o.way.size();
        int step = (ticks - (o.wayUntil - WAY_SHOWN)) / 2;
        for (int at = step % 12; at < n; at += 12) {
            Location c = o.way.get(at);
            if (step < n + 12) {
                FluteTune.Note note = FluteTune.NOTES.get(at % FluteTune.NOTES.size());
                owner.spawnParticle(Particle.NOTE, c.clone().add(0, 0.9, 0), 0, note.colour(), 0, 0, 1);
            }
            owner.spawnParticle(Particle.END_ROD, c, 1, 0.06, 0.06, 0.06, 0.002);
            owner.spawnParticle(Particle.DUST, c, 3, 0.15, 0.12, 0.15, 0,
                    new Particle.DustOptions(Color.fromRGB(SPARKLE[at % SPARKLE.length]), 1.1f));
        }
        if (step % 5 == 0) { // and a pillar of light over the unicorn itself
            for (int y = 2; y <= 6; y++) {
                owner.spawnParticle(Particle.END_ROD, h.getLocation().add(0, y, 0), 1, 0.15, 0.3, 0.15, 0.005);
            }
        }
    }

    /**
     * The first time after it became theirs, a unicorn comes by itself: once {@code p} is at home, sees the game
     * (the pack is loaded) and has no screen open, as soon as there is a place for it. The flute is in their things by
     * then; with a bag too full for it the unicorn comes all the same.
     */
    private void surprise(Player p) {
        UUID id = p.getUniqueId();
        if (!wardrobe.unicornIsNew(id)) {
            surpriseAt.remove(id);
            return;
        }
        if (!flutes.settled(p) || !flutes.sees(p) || UnicornFlutes.busy(p)) {
            surpriseAt.put(id, ticks + SURPRISE_AFTER);
        } else if (ticks >= surpriseAt.computeIfAbsent(id, k -> ticks + SURPRISE_AFTER)
                && !out.containsKey(id) && refusal(p) == null) {
            surpriseAt.put(id, ticks + SURPRISE_AGAIN);
            come(p, null);
        }
    }

    // ---- appearing and going -----------------------------------------------------------------------------------------

    private Out appear(Player p, Location at) {
        UUID owner = p.getUniqueId();
        Horse h = at.getWorld().spawn(at, Horse.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.UNICORN, PersistentDataType.STRING, owner.toString());
            made.setColor(Horse.Color.WHITE);
            made.setStyle(Horse.Style.NONE);
            made.setAdult();
            made.setAgeLock(true);
            made.setBreed(false);
            made.setTamed(true);
            made.setOwner(p);
            made.setInvulnerable(true);
            made.setRemoveWhenFarAway(false);
            made.setCanPickupItems(false);
            made.customName(Text.of("&d" + p.getName() + "'s Unicorn"));
            made.setCustomNameVisible(false);
            made.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            made.getInventory().setArmor(UnicornItems.coat());
            tune(made);
        });
        tune(h); // (the server gives a new horse a speed and hearts of its own)
        Rode rode = this.rode.computeIfAbsent(owner, k -> new Rode());
        if (rode.need != null && (!settings.needs() || UnicornNeeds.passes(ticks - rode.needs))) {
            rode.need = null; // well again by itself, wherever it was
        }
        well(h, rode.need);
        try {
            Bukkit.getMobGoals().removeAllGoals(h); // it stands where it is left, and follows only its owner
        } catch (RuntimeException e) {
            // it keeps a horse's own habits
        }
        UUID before = book.put(owner, h.getUniqueId());
        if (before != null) {
            Entity old = Bukkit.getEntity(before);
            if (old != null) {
                old.remove();
            }
        }
        Out o = new Out(owner, h.getUniqueId(), rode);
        o.last = at.clone();
        out.put(owner, o);
        horns(o, h);
        wings(o, h);
        World w = at.getWorld();
        w.playSound(at, Sound.ENTITY_HORSE_AMBIENT, 1.6f, 1.5f); // heard from where it comes from
        w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.6f, 1.1f);
        w.playSound(at, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 0.5f, 1.6f);
        puff(at.clone().add(0, 1.0, 0), 40);
        return o;
    }

    /**
     * Its gentle legs: the speed and the jump from the config, up two blocks in a step, quick in the water, no deeper in
     * powder snow than a rabbit, and how it lands ({@link UnicornRules#fall}): as a vanilla horse, which passes a long
     * fall on to its rider, or, gliding or with {@code unicorn.soft_landing}, never at all.
     */
    private void tune(AbstractHorse h) {
        UnicornGlide.walk(h, settings);
        boolean kind = settings.glide();
        set(h, Attribute.JUMP_STRENGTH, settings.jump() * (kind ? GlideRules.SPRING : 1));
        set(h, Attribute.STEP_HEIGHT, kind ? settings.climb() + SNOW : 1.0);
        set(h, Attribute.WATER_MOVEMENT_EFFICIENCY, kind ? 1.0 : 0.0);
        h.getEquipment().setBoots(kind ? new ItemStack(Material.LEATHER_BOOTS) : null);
        set(h, Attribute.FOLLOW_RANGE, 48); // how far it finds its way
        set(h, Attribute.MAX_HEALTH, UnicornRules.HEALTH);
        double[] fall = UnicornRules.fall(settings.glide() || settings.softLanding());
        set(h, Attribute.SAFE_FALL_DISTANCE, fall[0]);
        set(h, Attribute.FALL_DAMAGE_MULTIPLIER, fall[1]);
    }

    /** All its hearts, or nearly when it needs something, and nothing on it that would make them look ill. */
    private static void well(AbstractHorse h, UnicornNeeds.Need need) {
        AttributeInstance most = h.getAttribute(Attribute.MAX_HEALTH);
        double health = most == null ? h.getHealth() : Math.min(most.getValue(), UnicornNeeds.health(need));
        if (h.getHealth() != health) {
            h.setHealth(health);
        }
        for (PotionEffect e : h.getActivePotionEffects()) {
            if (e.getType().getCategory() == PotionEffectTypeCategory.HARMFUL) {
                h.removePotionEffect(e.getType());
            }
        }
    }

    static void set(AbstractHorse h, Attribute a, double v) {
        AttributeInstance i = h.getAttribute(a);
        if (i != null && i.getBaseValue() != v) {
            i.setBaseValue(v);
        }
    }

    /** The horn: an item display that rides the horse, in front of and over the saddle, tilted forward. */
    private UUID hornOn(AbstractHorse h, boolean pack) {
        ItemDisplay d = h.getWorld().spawn(h.getLocation(), ItemDisplay.class, made -> {
            made.setPersistent(false);
            made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "horn");
            made.setItemStack(UnicornItems.horn(pack));
            made.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            made.setVisibleByDefault(false);
            made.setTeleportDuration(HornTurn.HORSE_SENDS_EVERY);
            made.setTransformation(hornAt(pack, 0f));
            made.setRotation(h.getBodyYaw(), 0f);
        });
        h.addPassenger(d);
        return d.getUniqueId();
    }

    /** Where a horn stands on a head bowed by {@code bow} degrees. */
    private Transformation hornAt(boolean pack, float bow) {
        // an end rod's own middle is half way up it: lifted so that it too stands on the forehead
        float forward = (float) settings.hornForward();
        float up = (float) settings.hornUp();
        float lift = pack ? 0f : 0.5f * HORN_SIZE;
        HornTurn.Pose at = bow == HornTurn.GRAZING ? HornTurn.grazing(forward, up, HORN_TILT, lift)
                : HornTurn.pose(forward, up, HORN_TILT, lift, bow);
        return new Transformation(at.place(), at.turn(), new Vector3f(HORN_SIZE, HORN_SIZE, HORN_SIZE),
                new Quaternionf());
    }

    /**
     * Each player near is shown one horn: the one they can draw (the pack's model, or the end rod), turned for the
     * rider's eyes when they ride it and for everybody else's otherwise ({@link HornTurn}).
     */
    private void showHorn(Out o) {
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part == null) {
                continue;
            }
            for (Player viewer : part.getWorld().getPlayers()) {
                if (horn.pack == wardrobe.draws(viewer) && horn.riders == viewer.getUniqueId().equals(o.rider)) {
                    viewer.showEntity(plugin, part);
                } else {
                    viewer.hideEntity(plugin, part);
                }
            }
        }
    }

    /**
     * One horn turned. On foot it takes as many steps as the horse does; under a rider one, and it bows with the head.
     */
    private void turn(AbstractHorse h, Horn horn, float yaw, float bow, int steps) {
        if (!(Bukkit.getEntity(horn.id) instanceof ItemDisplay part)) {
            return;
        }
        if (part.getTeleportDuration() != steps) {
            part.setTeleportDuration(steps);
        }
        part.setRotation(yaw, 0f);
        if (Math.abs(bow - horn.bow) >= 0.5f || bow == 0f && horn.bow != 0f) {
            horn.bow = bow;
            part.setInterpolationDelay(0);
            part.setInterpolationDuration(steps);
            part.setTransformation(hornAt(horn.pack, bow));
        }
        if (!h.getPassengers().contains(part)) {
            h.addPassenger(part);
        }
    }

    /** The horns turned with the head, as each player sees it ({@link HornTurn}). */
    private void turnHorns(Out o, AbstractHorse h) {
        Player rider = UnicornGlide.rider(h);
        UUID now = rider == null ? null : rider.getUniqueId();
        if (!Objects.equals(now, o.rider)) {
            o.rider = now;
            o.turn.forgetLook();
            showHorn(o);
            if (o.wings != null) {
                o.wings.show(h, o.rider);
            }
        }
        if (rider != null) {
            Location look = rider.getLocation();
            o.turn.look(look.getYaw(), look.getPitch());
            for (Horn horn : o.horns) {
                turn(h, horn, o.turn.yaw(horn.riders), o.turn.bow(horn.riders), 1);
            }
            if (o.wings != null) {
                o.wings.turn(h, o.turn.yaw(true), o.turn.yaw(false), 1);
            }
            return;
        }
        // It looks where it goes: a client draws the neck bent (away from under the horn) while the head is behind.
        // (A mob's getYaw() is its head's; its body's is the way it walks.)
        float yaw = h.getBodyYaw();
        if (h.getYaw() != yaw) {
            h.setRotation(yaw, 0f);
        }
        boolean grazes = h.isEatingGrass();
        if (HornTurn.toldNow(h.getTicksLived()) || grazes != o.grazes) {
            o.grazes = grazes;
            for (Horn horn : o.horns) {
                turn(h, horn, yaw, grazes ? HornTurn.GRAZING : 0f, HornTurn.HORSE_SENDS_EVERY);
            }
            if (o.wings != null) {
                o.wings.turn(h, yaw, yaw, HornTurn.HORSE_SENDS_EVERY);
            }
        }
    }

    private AbstractHorse horse(Out o) {
        Entity e = Bukkit.getEntity(o.horse);
        return e instanceof AbstractHorse h && h.isValid() && !h.isDead() ? h : null;
    }

    /** Send {@code owner}'s unicorn away. @return whether one was out */
    public boolean dismiss(UUID owner) {
        Out o = out.get(owner);
        if (o == null) {
            return false;
        }
        Entity e = Bukkit.getEntity(o.horse);
        if (e != null) {
            puff(e.getLocation().add(0, 1.0, 0), 16);
            e.getWorld().playSound(e.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 0.9f);
        }
        forget(o);
        return true;
    }

    /** Every unicorn goes, and anything tagged as one that the book doesn't know with them. @return how many were out */
    public int dismissAll(String why) {
        int n = 0;
        for (UUID owner : new ArrayList<>(out.keySet())) {
            n += dismiss(owner) ? 1 : 0;
        }
        sweep();
        return n;
    }

    /** The unicorn and all its parts are removed, and the book forgets it. */
    private void forget(Out o) {
        Entity e = Bukkit.getEntity(o.horse);
        Player carried = o.sat;
        o.goes = true;
        if (e != null) {
            for (Entity rider : new ArrayList<>(e.getPassengers())) {
                e.removePassenger(rider);
                if (UnicornItems.isPart(rider)) {
                    rider.remove();
                }
            }
            e.remove();
        }
        for (Horn horn : o.horns) {
            Entity part = Bukkit.getEntity(horn.id);
            if (part != null) {
                part.remove();
            }
        }
        if (o.wings != null) {
            o.wings.clear(null);
        }
        noBubble(o);
        if (carried != null && o.noted) {
            backTo(carried, o.safe);
        }
        thrown(o); // whoever sat on it, if nothing has said so yet
        for (UUID id : o.flowers) {
            Entity part = Bukkit.getEntity(id);
            if (part != null) {
                part.remove();
            }
        }
        out.remove(o.owner);
        book.remove(o.owner);
    }

    /** Remove everything tagged as a unicorn or a part that the book doesn't know, in every loaded world. */
    private int sweep() {
        int n = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (leftover(e)) {
                    e.remove();
                    n++;
                }
            }
        }
        return n;
    }

    private boolean leftover(Entity e) {
        if (UnicornItems.isUnicorn(e)) {
            return book.leftover(UnicornItems.ownerOf(e), e.getUniqueId());
        }
        if (UnicornItems.isPart(e)) {
            if (bands.has(e.getUniqueId())) {
                return false;
            }
            for (Out o : out.values()) {
                if (e.getUniqueId().equals(o.bubble) || e.getUniqueId().equals(o.plain)
                        || o.flowers.contains(e.getUniqueId()) || o.wings != null && o.wings.has(e.getUniqueId())
                        || o.horns.stream().anyMatch(horn -> horn.id.equals(e.getUniqueId()))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------

    private void tick() {
        ticks++;
        boolean second = ticks % 20 == 0;
        for (Out o : new ArrayList<>(out.values())) {
            try {
                tick(o, second);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "Unicorn: a unicorn's tick failed; it is sent away", e);
                forget(o);
            }
        }
        bands.tick();
        try {
            floats.tick();
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Unicorn: somebody floating down was lost sight of", e);
        }
        if (ticks % 5 == 0) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                try {
                    if (second) {
                        flutes.look(p, on(p));
                        surprise(p);
                    }
                    hint(p);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.FINE, "Unicorn: a look at a flute failed; the next one is in a second", e);
                }
            }
        }
    }

    private void tick(Out o, boolean second) {
        AbstractHorse h = horse(o);
        if (h == null) {
            forget(o); // its chunk unloaded, or something removed it: it is simply gone
            return;
        }
        Player owner = Bukkit.getPlayer(o.owner);
        boolean riding = owner != null && h.equals(owner.getVehicle());
        if (second) {
            boolean sameWorld = owner != null && owner.getWorld().equals(h.getWorld());
            double distance = sameWorld ? owner.getLocation().distance(h.getLocation()) : Double.MAX_VALUE;
            String why = UnicornRules.sentAway(owner == null ? settings.enabled() : on(owner), owner != null,
                    owner != null && owner.isDead(),
                    owner != null && !Whereabouts.homeFromGames(plugin, owner), sameWorld, riding, distance,
                    worldAllowed(h.getWorld()));
            if (why != null) {
                dismiss(o.owner);
                return;
            }
            keepDressed(h);
            well(h, o.rode.need);
            needs(o, h, owner, riding);
            showHorn(o);
            if (o.wings != null) {
                o.wings.show(h, o.rider);
            }
            if (o.waits && distance <= UnicornRules.BESIDE && owner.hasLineOfSight(h)) {
                o.waits = false; // found
            }
            if (o.to != null || o.waits || does(owner, o) != Call.GREET) {
                o.here = ticks; // not beside them, or not yet
            }
            if (!riding && o.to == null && !o.waits && o.bye == 0 && o.nose == 0 && !ridden(h)) {
                follow(h, owner, distance);
            }
        }
        if (ridden(h)) {
            o.here = ticks;
        }
        if (riding) {
            o.to = null;
            o.waits = false;
            o.nose = 0;
            if (o.bye > 0) {
                stays(o, h);
            }
        }
        if (o.nose > 0 && ticks >= o.nose) {
            o.nose = 0;
            if (o.bye == 0) {
                h.setEatingGrass(false);
            }
        }
        if (owner != null && owner.getWorld().equals(h.getWorld())) {
            if (o.to != null) {
                running(o, h, owner);
            }
            if (o.waits) {
                showWay(o, h, owner);
            }
            if (o.bye > 0) {
                leaving(o, h, owner);
                if (!h.isValid()) {
                    return;
                }
            }
        }
        turnHorns(o, h);
        air(o, h);
        bands.follow(h, o.glide.gliding(), wardrobe.wings(o.owner), settings.trail());
        trail(o, h);
    }

    // ---- in the air --------------------------------------------------------------------------------------------------

    /** One tick of its falling or gliding, what is seen and heard of it, and its rider kept from harm. */
    private void air(Out o, AbstractHorse h) {
        Player rider = UnicornGlide.rider(h);
        if (o.sat != null && !o.sat.equals(rider)) {
            thrown(o); // gone from it without a word
        }
        o.sat = rider;
        UnicornGlide.Now now = o.glide.tick(h, rider, settings);
        if (rider != null) {
            throughFire(o, h, rider);
            if (settings.glide() && o.glide.heldUp() && !o.glide.gliding() && h.isOnGround() && ticks % 6 == 0) {
                throughLeaves(o, h, rider);
            }
        }
        if (settings.glide()) {
            if (h.isInLava()) {
                outOfLava(h, rider);
            }
            for (Entity e : h.getPassengers()) {
                if (e instanceof Player p) {
                    p.setFallDistance(0f); // it falls for them
                    if (p.getFireTicks() > 0) {
                        p.setFireTicks(0);
                    }
                }
            }
            if (h.getFireTicks() > 0) {
                h.setFireTicks(0);
            }
        }
        boolean beats = o.wings != null && o.wings.tick(o.glide.gliding());
        World w = h.getWorld();
        Location at = h.getLocation();
        switch (now) {
            case BEGAN -> {
                w.playSound(at, Sound.ENTITY_PHANTOM_FLAP, 0.5f, 1.5f);
                w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.5f);
            }
            case GLIDES -> glitter(o, h, at, beats);
            case LANDED -> {
                landed(o, h, at);
                if (rider != null && rider.getUniqueId().equals(o.owner) && o.glide.since() > 60
                        && rng.nextInt(3) == 0) {
                    mayNeed(o, h, rider, true); // it came down a little hard
                }
            }
            default -> {
                // it walks
            }
        }
    }

    /** The glide's glitter, from the tips of the wings in their colours, with a bell now and then (its band: {@link #bands}). */
    private void glitter(Out o, AbstractHorse h, Location at, boolean beats) {
        World w = h.getWorld();
        int since = o.glide.since();
        WingColour colour = wardrobe.wings(o.owner);
        if (settings.trail() && since % 2 == 0) {
            Location seat = at.clone().add(0, h.getHeight() * 0.9, 0);
            for (boolean left : new boolean[]{true, false}) {
                Location tip = o.wings == null ? seat : o.wings.tip(seat, at.getYaw(), left);
                w.spawnParticle(Particle.DUST, tip, 2, 0.08, 0.05, 0.08, 0,
                        new Particle.DustOptions(Color.fromRGB(colour.sparkle(since / 2)), 1.3f));
            }
            w.spawnParticle(Particle.DUST, at.clone().add(0, 0.8, 0), 1, 0.35, 0.25, 0.35, 0,
                    new Particle.DustOptions(Color.fromRGB(colour.sparkle(since)), 1.0f));
            if (since % 6 == 0) {
                w.spawnParticle(Particle.END_ROD, at.clone().add(0, 0.7, 0), 1, 0.5, 0.2, 0.5, 0.005);
            }
        }
        if (beats) {
            w.playSound(at, Sound.ENTITY_PHANTOM_FLAP, 0.35f, 1.35f);
        }
        if (since % 24 == 12) {
            w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.45f, BELLS[since / 24 % BELLS.length]);
        }
    }

    /** Down again: a puff round its hooves. */
    private void landed(Out o, AbstractHorse h, Location at) {
        World w = h.getWorld();
        WingColour colour = wardrobe.wings(o.owner);
        w.playSound(at, Sound.BLOCK_WOOL_FALL, 0.8f, 0.9f);
        w.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.1f);
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            Location ring = at.clone().add(Math.cos(a) * 0.9, 0.15, Math.sin(a) * 0.9);
            w.spawnParticle(Particle.CLOUD, ring, 0, Math.cos(a) * 0.09, 0.02, Math.sin(a) * 0.09, 1);
            w.spawnParticle(Particle.DUST, ring.add(0, 0.25, 0), 1, 0.1, 0.1, 0.1, 0,
                    new Particle.DustOptions(Color.fromRGB(colour.sparkle(i)), 1.2f));
        }
    }

    /** Lava is no water: a horse sinks in it and never gets out. A unicorn hops on through it, the way its rider looks. */
    private void outOfLava(AbstractHorse h, Player rider) {
        if (ticks % 4 != 0 && !HornTurn.toldNow(h.getTicksLived()) && rider != null) {
            Vector on = rider.getLocation().getDirection().setY(0);
            on = on.lengthSquared() < 0.01 ? new Vector() : on.normalize().multiply(0.35);
            h.setVelocity(on.setY(0.32));
        }
    }

    /** Held up by a tree's leaves, it slips through to the first free place behind them ({@link LeafHop}). */
    private void throughLeaves(Out o, AbstractHorse h, Player rider) {
        World w = h.getWorld();
        Location at = h.getLocation();
        double a = Math.toRadians(rider.getLocation().getYaw());
        LeafHop.Place to = LeafHop.behind((x, y, z) -> wood(w, x, y, z), at.getX(), at.getY(), at.getZ(), -Math.sin(a),
                Math.cos(a), (int) settings.climb());
        if (to == null) {
            return;
        }
        Location there = new Location(w, to.x(), to.y(), to.z(), at.getYaw(), at.getPitch());
        if (h.teleport(there)) { // (with who sits on it)
            o.glide.letOn();
            w.playSound(there, Sound.BLOCK_AZALEA_LEAVES_BREAK, 0.8f, 1.1f);
            puff(there.add(0, 1.2, 0), 10);
        }
    }

    private static LeafHop.Is wood(World w, int x, int y, int z) {
        if (y < w.getMinHeight() || y >= w.getMaxHeight() || !w.isChunkLoaded(x >> 4, z >> 4)) {
            return LeafHop.Is.STOPS;
        }
        Block b = w.getBlockAt(x, y, z);
        if (b.getBlockData() instanceof org.bukkit.block.data.type.Leaves leaves) {
            return leaves.isPersistent() ? LeafHop.Is.STOPS : LeafHop.Is.LEAVES;
        }
        return b.isPassable() && !b.isLiquid() && !hot(b) ? LeafHop.Is.FREE : LeafHop.Is.STOPS;
    }

    /**
     * It carries its rider through lava and fire. Should they be there without it all of a sudden (the connection drops, the
     * server stops), they would come back in the middle of it: so meanwhile they have the last good place on them ({@link #BACK}).
     */
    private void throughFire(Out o, AbstractHorse h, Player rider) {
        boolean in = settings.glide() && (h.isInLava() || hot(h.getLocation().getBlock()));
        if (in && !o.noted && o.safe != null) {
            o.noted = true;
            rider.getPersistentDataContainer().set(BACK, PersistentDataType.STRING, o.safe.getWorld().getName() + ";"
                    + o.safe.getX() + ";" + o.safe.getY() + ";" + o.safe.getZ());
        } else if (!in) {
            if (o.noted) {
                o.noted = false;
                rider.getPersistentDataContainer().remove(BACK);
            }
            if (ticks % 5 == 0 && h.isOnGround() && !h.isInWater() && UnicornGlide.air(h.getLocation()) < GlideRules.DOWN
                    && !hot(h.getLocation().add(0, -0.5, 0).getBlock())) {
                o.safe = h.getLocation();
            }
        }
    }

    /** {@code p} is put back where it was good to be, out of the lava. */
    private static void backTo(Player p, Location safe) {
        if (safe != null && !p.isDead() && p.getWorld().equals(safe.getWorld()) && p.teleport(safe)) {
            p.setFireTicks(0);
            p.setFallDistance(0f);
            p.getPersistentDataContainer().remove(BACK);
        }
    }

    /** Whoever went in the middle of the lava is back: beside it. */
    private void backOnJoin(Player p) {
        String s = p.getPersistentDataContainer().get(BACK, PersistentDataType.STRING);
        if (s == null) {
            return;
        }
        p.getPersistentDataContainer().remove(BACK);
        String[] a = s.split(";");
        try {
            if (a.length == 4 && a[0].equals(p.getWorld().getName()) && atHome(p)) {
                backTo(p, new Location(p.getWorld(), Double.parseDouble(a[1]), Double.parseDouble(a[2]),
                        Double.parseDouble(a[3]), p.getYaw(), p.getPitch()));
            }
        } catch (NumberFormatException e) {
            // somebody else wrote there
        }
    }

    /** Whoever sat on {@code o} sits there no more: in the air they float down. */
    private void thrown(Out o) {
        Player p = o.sat;
        o.sat = null;
        if (p != null && p.isConnected() && !p.isDead() && !UnicornItems.isUnicorn(p.getVehicle()) && !floats.spares(p)) {
            floatDown(p, o.owner);
        }
    }

    private void floatDown(Player p, UUID owner) {
        if (atHome(p) && GlideRules.floats(settings.glide(), false, UnicornGlide.air(p.getLocation()))) {
            floats.begin(p, wardrobe.wings(owner));
        }
    }

    /** Whether {@code p} is where a unicorn may be: home from every game, in one of its worlds. */
    private boolean atHome(Player p) {
        try {
            return settings.glide() && Whereabouts.homeFromGames(plugin, p) && !Whereabouts.gamesWorld(plugin, p.getWorld())
                    && worldAllowed(p.getWorld());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Somebody gets off, or is thrown, or the unicorn goes from under them: in the air they float down. In lava and fire
     * nobody gets off by their own key: it carries them out first. Whatever else takes them off it (a teleport, a
     * command) does.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOff(EntityDismountEvent e) {
        if (!(e.getEntity() instanceof Player p) || !UnicornItems.isUnicorn(e.getDismounted()) || !settings.glide()) {
            return;
        }
        Entity h = e.getDismounted();
        Out o = out.get(UnicornItems.ownerOf(h));
        if (e.isCancellable() && p.isConnected() && !p.isDead() && h.isValid() && o != null && !o.goes
                && (p.isSneaking() || p.getCurrentInput().isSneak()) && (h.isInLava() || hot(h.getLocation().getBlock()))) {
            e.setCancelled(true);
            return;
        }
        if (o != null) {
            o.sat = null;
            if (o.noted && !o.goes) { // where they go now is where they are meant to be
                o.noted = false;
                p.getPersistentDataContainer().remove(BACK);
            }
        }
        if (p.isConnected() && !p.isDead() && !h.isOnGround()) {
            floatDown(p, UnicornItems.ownerOf(h));
        }
    }

    private static boolean hot(Block b) {
        Material m = b.getType();
        return m == Material.LAVA || m == Material.FIRE || m == Material.SOUL_FIRE;
    }

    // ---- dyeing ------------------------------------------------------------------------------------------------------

    /** What {@code item} makes of a unicorn's wings, or null when it is nothing for them. */
    private static WingColour paint(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        if (RainbowDye.is(item)) {
            return WingColour.RAINBOW;
        }
        if (washes(item)) {
            return WingColour.PEARL;
        }
        // one of the game's own dyes: a thing of ours or of somebody's else's made on one is none
        return KitchenItems.idOf(item) == null && item.getPersistentDataContainer().isEmpty()
                ? WingColour.ofDye(item.getType().name()) : null;
    }

    private static boolean washes(ItemStack item) {
        return item.getType() == Material.WATER_BUCKET || item.getType() == Material.WET_SPONGE;
    }

    /**
     * {@code p} clicks their unicorn {@code o} with {@code item} in the hand, which is {@code colour} for its wings: they
     * have that colour from now on, and open for a moment to be seen. One dye is used up, as on a sheep; none is when they
     * have the colour already, and never the water. The rainbow, which has cost six dyes, comes off only with a second click.
     */
    private void paint(Player p, Out o, AbstractHorse h, ItemStack item, WingColour colour) {
        if (o.wings == null) {
            return; // no wings to be seen, nothing used
        }
        World w = h.getWorld();
        Location at = h.getLocation().add(0, 1.3, 0);
        boolean changes = o.wings.colour() != colour;
        Vector to = p.getLocation().toVector().subtract(h.getLocation().toVector());
        double yaw = Math.toRadians(h.getBodyYaw());
        WingBeat.From from = WingBeat.From.at(to.getZ() * Math.cos(yaw) - to.getX() * Math.sin(yaw),
                to.getX() * Math.cos(yaw) + to.getZ() * Math.sin(yaw));
        if (changes && washes(item) && o.wings.colour() == WingColour.RAINBOW) {
            int since = ticks - o.washed;
            o.washed = ticks;
            if (since < HELD_BUTTON || since > ASKED) {
                p.sendActionBar(Text.of("&bClick again to wash the rainbow off."));
                w.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 0.4f, 1.4f);
                o.wings.open(LOOK, from);
                return;
            }
        }
        if (changes) {
            if (!wardrobe.dyeWings(p, colour)) {
                p.sendActionBar(Text.of("&dThat didn't work just now. Try again in a moment."));
                return;
            }
            if (!washes(item) && p.getGameMode() != GameMode.CREATIVE) {
                item.subtract();
            }
            o.wings.colour(colour);
            w.playSound(at, colour == WingColour.PEARL ? Sound.ITEM_BUCKET_EMPTY : Sound.ITEM_DYE_USE, 1f, 1.1f);
            w.playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.7f);
            w.playSound(at, Sound.ENTITY_HORSE_AMBIENT, 0.8f, 1.6f);
            for (int i = 0; i < 36; i++) {
                double a = Math.PI * 2 * i / 36;
                w.spawnParticle(Particle.DUST, at.clone().add(Math.cos(a) * 1.4, 0, Math.sin(a) * 1.4), 2, 0.25, 0.4, 0.25,
                        0, new Particle.DustOptions(Color.fromRGB(colour.sparkle(i)), 1.5f));
            }
            w.spawnParticle(colour == WingColour.PEARL ? Particle.SPLASH : Particle.END_ROD, at, 16, 0.8, 0.5, 0.8, 0.02);
        }
        w.playSound(at, Sound.ENTITY_PHANTOM_FLAP, 0.4f, 1.5f);
        o.wings.open(LOOK, from);
    }

    /**
     * With a dye in her hand on the unicorn's back she can't click it, however she tries: the game finds what is behind it. So
     * a click into the air or on the ground means it. Only a dye: with a bucket such a click would mean something else.
     */
    private boolean paintFromTheSaddle(Player p, ItemStack item) {
        WingColour colour = p.getVehicle() instanceof AbstractHorse && item != null && !washes(item) ? paint(item) : null;
        Out o = colour == null || !UnicornItems.isUnicorn(p.getVehicle()) ? null : out.get(p.getUniqueId());
        AbstractHorse h = o == null ? null : horse(o);
        if (h == null || !h.equals(p.getVehicle()) || refusal(p) != null) {
            return false;
        }
        lastTap.put(p.getUniqueId(), ticks);
        paint(p, o, h, item, colour);
        pressed.put(p.getUniqueId(), new int[]{ticks, ticks});
        return true;
    }

    /** Its saddle and its coat are what they should be (whatever a hopper, a plugin or a click tried). */
    private void keepDressed(AbstractHorse h) {
        if (h.getFireTicks() > 0) {
            h.setFireTicks(0); // nothing hurts it, so nothing should look as if it did
        }
        if (h instanceof Horse horse) {
            ItemStack saddle = horse.getInventory().getSaddle();
            if (saddle == null || saddle.getType() != Material.SADDLE) {
                horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            }
            ItemStack coat = horse.getInventory().getArmor();
            if (coat == null || coat.getType() != Material.LEATHER_HORSE_ARMOR) {
                horse.getInventory().setArmor(UnicornItems.coat());
            }
        }
    }

    /** It follows its rider about outdoors; into a house or a cave it doesn't, and waits where it is. */
    private void follow(AbstractHorse h, Player owner, double distance) {
        Follow f = UnicornRules.follow(settings.follow(), owner.isInsideVehicle(), distance);
        if (f == Follow.STAY) {
            if (distance < 3.0) {
                h.getPathfinder().stopPathfinding();
            }
            return;
        }
        Location at = owner.getLocation();
        UnicornWays ways = new UnicornWays(new UnicornGround(at.getWorld()));
        Meeting m = owner.isOnGround() ? meeting(ways, owner, UnicornWays.SHOWN_FROM) : null;
        if (m == null) {
            return;
        }
        Location to = middle(at.getWorld(), m.place());
        if (f == Follow.WALK) {
            h.setEatingGrass(false);
            h.getPathfinder().moveTo(to, 1.1);
            return;
        }
        to.setYaw(at.getYaw());
        h.getPathfinder().stopPathfinding();
        h.teleport(to);
        h.setBodyYaw(to.getYaw()); // the whole of it faces the way it was put, not its head alone
    }

    /** Sparkles where it runs, and now and then a flower behind it. */
    private void trail(Out o, AbstractHorse h) {
        Location now = h.getLocation();
        // the flowers grow, stand and go
        for (UUID id : new ArrayList<>(o.flowers)) {
            int age = o.flowerAge.merge(id, 1, Integer::sum);
            Entity e = Bukkit.getEntity(id);
            if (e == null || age > FLOWER_TICKS) {
                if (e != null) {
                    e.remove();
                }
                o.flowers.remove(id);
                o.flowerAge.remove(id);
            } else if (e instanceof BlockDisplay d && (age == 2 || age == FLOWER_TICKS - 8)) {
                float s = age == 2 ? 0.75f : 0.02f;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(6);
                d.setTransformation(new Transformation(new Vector3f(-s / 2, 0, -s / 2), new Quaternionf(),
                        new Vector3f(s, s, s), new Quaternionf()));
            }
        }
        if (o.last == null || !o.last.getWorld().equals(now.getWorld())) {
            o.last = now.clone();
            return;
        }
        if (ticks % 2 != 0) {
            return;
        }
        double moved = Math.hypot(now.getX() - o.last.getX(), now.getZ() - o.last.getZ());
        Vector back = moved > 1.0e-3 ? new Vector(o.last.getX() - now.getX(), 0, o.last.getZ() - now.getZ())
                .normalize() : null;
        o.last = now.clone();
        if (moved < 0.12 || back == null) {
            return;
        }
        World w = now.getWorld();
        if (settings.trail() && !o.glide.gliding()) { // (in the air it glitters in its wings' colours)
            Location at = now.clone().add(back.clone().multiply(0.9)).add(0, 0.5, 0);
            WingColour wings = wardrobe.wings(o.owner);
            if (wings == WingColour.PEARL) {
                pastels(w, at);
            } else {
                inItsColour(w, at, wings, ticks / 2);
            }
        }
        if (settings.flowers() && ++o.sinceFlower >= 3 && o.flowers.size() < MAX_FLOWERS) {
            o.sinceFlower = 0;
            Location at = now.clone().add(back.clone().multiply(1.3)).add((rng.nextDouble() - 0.5) * 1.2, 0,
                    (rng.nextDouble() - 0.5) * 1.2);
            Block feet = at.getBlock();
            Block under = feet.getRelative(0, -1, 0);
            if (feet.getType().isAir() && UnicornRules.bloomsOn(under.getType().name())) {
                Location spot = new Location(w, at.getX(), feet.getY(), at.getZ());
                Material flower = FLOWERS[rng.nextInt(FLOWERS.length)];
                BlockDisplay d = w.spawn(spot, BlockDisplay.class, made -> {
                    made.setPersistent(false);
                    made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "flower");
                    made.setBlock(flower.createBlockData());
                    made.setTransformation(new Transformation(new Vector3f(-0.01f, 0, -0.01f), new Quaternionf(),
                            new Vector3f(0.02f, 0.02f, 0.02f), new Quaternionf()));
                });
                o.flowers.add(d.getUniqueId());
                o.flowerAge.put(d.getUniqueId(), 0);
            }
        }
    }

    /** Behind a unicorn with its first wings: soft pastels and white. */
    private void pastels(World w, Location at) {
        int rgb = SPARKLE[rng.nextInt(SPARKLE.length)];
        w.spawnParticle(Particle.DUST, at, 3, 0.35, 0.3, 0.35, 0, new Particle.DustOptions(Color.fromRGB(rgb), 1.1f));
        w.spawnParticle(Particle.END_ROD, at, 1, 0.3, 0.25, 0.3, 0.01);
        if (rng.nextInt(3) == 0) {
            w.spawnParticle(Particle.WAX_OFF, at, 1, 0.3, 0.3, 0.3, 0);
        }
    }

    /**
     * Behind one with dyed wings: dust in their shades (all that Bedrock sees), glints of them that shine at night too, and
     * a white one now and then. White lasts longest, so it has to be seldom ({@link WingColour#WHITE_EVERY}).
     */
    private void inItsColour(World w, Location at, WingColour wings, int step) {
        w.spawnParticle(Particle.DUST, at, WingColour.GRAINS, 0.35, 0.3, 0.35, 0,
                new Particle.DustOptions(Color.fromRGB(wings.grain(step)), WingColour.GRAIN));
        for (int i = 0; i < WingColour.GLINTS; i++) { // one by one: those of one packet would all float to one point
            Location from = at.clone().add(rng.nextDouble() * 1.2 - 0.6, rng.nextDouble() - 0.4, rng.nextDouble() * 1.2 - 0.6);
            Location to = from.clone().add(rng.nextDouble() * 0.6 - 0.3, 0.3, rng.nextDouble() * 0.6 - 0.3);
            w.spawnParticle(Particle.TRAIL, from, 1, 0, 0, 0, 0, new Particle.Trail(to,
                    Color.fromRGB(wings.glint(step * WingColour.GLINTS + i)), WingColour.GLINT_TICKS - 8 + rng.nextInt(17)));
        }
        if (step % WingColour.WHITE_EVERY == 0) {
            w.spawnParticle(Particle.END_ROD, at, 1, 0.3, 0.25, 0.3, 0.01);
        }
    }

    private void puff(Location at, int n) {
        try {
            World w = at.getWorld();
            w.spawnParticle(Particle.END_ROD, at, n, 0.5, 0.6, 0.5, 0.03);
            for (int i = 0; i < Math.max(1, n / 3); i++) {
                w.spawnParticle(Particle.DUST, at, 2, 0.6, 0.6, 0.6, 0, new Particle.DustOptions(
                        Color.fromRGB(SPARKLE[i % SPARKLE.length]), 1.3f));
            }
        } catch (RuntimeException e) {
            // no sparkles
        }
    }

    // ---- giving ------------------------------------------------------------------------------------------------------

    /**
     * An admin gives {@code id} the unicorn. The flute is in their things as soon as they are at home, now or later, and
     * the unicorn itself comes to be seen; in a game they are told that it is at home.
     */
    public boolean give(UUID id) throws SQLException {
        boolean changed = wardrobe.giveUnicorn(id, true);
        Player p = Bukkit.getPlayer(id);
        if (p != null && changed) {
            theirs(p);
        }
        return changed;
    }

    /** {@code p} has just got a unicorn. */
    private void theirs(Player p) {
        p.sendMessage(Text.of("&dA unicorn is yours! &7Play your Unicorn Flute at home, and it comes."));
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        if (refusal(p) == UnicornRules.No.AT_HOME) {
            flutes.sayAtHome(p);
        }
    }

    /** Whether {@code id} is online and in a game, so that their flute waits for them at home. */
    public boolean fluteWaits(UUID id) {
        Player p = Bukkit.getPlayer(id);
        return p != null && !flutes.has(p) && inGame(p);
    }

    /** Whether {@code p} can't have their unicorn only for where they are, or what they play. */
    private boolean inGame(Player p) {
        UnicornRules.No no = refusal(p);
        return no == UnicornRules.No.AT_HOME || no == UnicornRules.No.PLAYING;
    }

    /** A round of Hide and Seek begins for {@code p}: the flute says no more ({@link UnicornFlutes#still}). */
    public void hush(Player p) {
        flutes.still(p);
    }

    /** An admin takes the unicorn back: the row, the one that is out and the flute they carry. */
    public boolean take(UUID id) throws SQLException {
        boolean changed = wardrobe.giveUnicorn(id, false);
        dismiss(id);
        Player p = Bukkit.getPlayer(id);
        if (p != null && Whereabouts.homeFromGames(plugin, p)) {
            UnicornFlutes.clear(p.getInventory());
            UnicornFlutes.clear(p.getEnderChest());
        }
        return changed;
    }

    /** Buy the unicorn in the Wardrobe: tokens once. The flute follows ({@link UnicornFlutes}), and the unicorn. */
    public Buy buy(Player p) {
        Buy b = wardrobe.buyUnicorn(p, on(p) ? settings.price() : 0);
        if (b == Buy.BOUGHT) {
            theirs(p);
        }
        return b;
    }

    /** Lines for the admin's status. */
    public List<String> statusLines() {
        List<String> lines = new ArrayList<>();
        lines.add("&dUnicorns &7- " + (settings.enabled() ? "&aon" : "&coff &7(unicorn.enabled)") + "&7, " + out.size()
                + " out, price " + (settings.price() > 0 ? settings.price() + " tokens" : "none (an admin gives it)")
                + ", speed " + settings.speed() + ", jump " + settings.jump() + ", horn " + (settings.horn() ? "on"
                : "off") + ", " + (settings.glide() ? "floats " + settings.glideDown() + " down and "
                + settings.glideForward() + " on a second, climbs " + settings.climb() : "doesn't float, soft landing "
                + (settings.softLanding() ? "on" : "off")) + ", wings " + (settings.wings() ? "on" : "off")
                + ", Rainbow Dye " + (recipeOn ? "in the recipe book" : "off"));
        for (Out o : out.values()) {
            Player owner = Bukkit.getPlayer(o.owner);
            AbstractHorse h = horse(o);
            lines.add("&7  " + (owner == null ? o.owner : owner.getName()) + ": " + (h == null ? "gone"
                    : h.getWorld().getName() + " " + h.getLocation().getBlockX() + ", " + h.getLocation().getBlockY()
                    + ", " + h.getLocation().getBlockZ() + (owner != null && h.equals(owner.getVehicle())
                    ? " (ridden)" : "") + ", wings " + wardrobe.wings(o.owner).name().toLowerCase(Locale.ROOT)
                    + (o.glide.gliding() ? ", gliding" : "")));
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (wardrobe.ownsUnicorn(p.getUniqueId())) {
                lines.add("&7  " + p.getName() + " has a unicorn: " + (flutes.has(p) ? "&aflute in their things"
                        : inGame(p) ? "&ein a game, the flute is theirs at home"
                        : "&eno flute yet (a full bag?)")
                        + (wardrobe.unicornIsNew(p.getUniqueId()) ? "&7, it hasn't come to them yet" : ""));
            }
        }
        return lines;
    }

    // ---- events ------------------------------------------------------------------------------------------------------

    /**
     * The Unicorn Flute: a right-click plays it and calls. Never used up, never anything else. A click on a block that does
     * something itself (a door, a chest, a bed, a button) is that block's: it opens, and the flute does nothing
     * ({@link UnicornRules#fluteTap}), so a child who keeps the flute in her hand can still open her door.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        Player who = e.getPlayer();
        if (e.getAction().isRightClick() && stillDown(who)) {
            e.setCancelled(true);
            return;
        }
        Integer tapped = lastTap.get(who.getUniqueId());
        if (tapped != null && ticks - tapped <= 2 && e.getAction() == Action.RIGHT_CLICK_AIR | e.getAction()
                == Action.RIGHT_CLICK_BLOCK && (paint(e.getItem()) != null || treat(e.getItem()) != null)) {
            // the click that has just washed, dyed or fed the unicorn: no water behind it, and nobody drinks its potion
            e.setCancelled(true);
            return;
        }
        Block on = e.getAction() == Action.RIGHT_CLICK_BLOCK ? e.getClickedBlock() : null;
        UnicornRules.FluteTap tap = UnicornRules.fluteTap(on != null, on != null && on.getType().isInteractable()
                && !UnicornRules.idle(on.getType().name()), who.isSneaking());
        if (e.getHand() == EquipmentSlot.HAND && e.getAction().isRightClick() && tap == UnicornRules.FluteTap.CALL
                && (paintFromTheSaddle(who, e.getItem()) || careFromTheSaddle(who, e.getItem()))) {
            e.setCancelled(true);
            return;
        }
        if (!UnicornItems.isCall(e.getItem()) || plugin.angels() != null && plugin.angels().lies(e.getPlayer())) {
            return;
        }
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return; // a left click is still a punch: she can pick a flower with the flute in her hand
        }
        if (tap == UnicornRules.FluteTap.THE_BLOCKS) {
            e.setUseItemInHand(org.bukkit.event.Event.Result.DENY); // the block's click goes on, and nothing is played
            return;
        }
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND || e.getHand() == EquipmentSlot.OFF_HAND) {
            e.getPlayer().swingHand(e.getHand());
            if (!getsOnNearly(who)) {
                play(who, true);
            }
        }
    }

    /**
     * Whether {@code p}'s click is still the press of the button that has just fed, dyed, stroked or mounted a unicorn. One
     * press does one thing: held down, it feeds it no second apple, and with the last one gone it puts nobody in the saddle.
     */
    private boolean stillDown(Player p) {
        int[] press = pressed.get(p.getUniqueId());
        if (press == null || ticks - press[1] >= HELD_BUTTON) {
            return false;
        }
        press[1] = ticks;
        return true;
    }

    /**
     * A tap on a unicorn: its owner gets on. Anybody may give it something nice ({@link #offer}) or stroke it; its owner
     * strokes it sneaking. Nothing else ever happens to it (no leash, no name tag).
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onTap(PlayerInteractEntityEvent e) {
        Entity target = e.getRightClicked();
        if (UnicornItems.isPart(target) && target.getVehicle() != null) {
            target = target.getVehicle();
        }
        if (!UnicornItems.isUnicorn(target)) {
            if (UnicornItems.isCall(e.getPlayer().getInventory().getItem(e.getHand())) && !answers(target)) {
                e.setCancelled(true); // it is no goat horn and nothing to feed or dress an animal with
                play(e.getPlayer(), true);
            }
            return;
        }
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player p = e.getPlayer();
        if (stillDown(p)) {
            return;
        }
        UUID owner = UnicornItems.ownerOf(target);
        ItemStack held = p.getInventory().getItemInMainHand();
        WingColour colour = settings.wings() ? paint(held) : null;
        UnicornCare.Treat treat = settings.enabled() ? treat(held) : null;
        if (colour != null || treat != null) {
            lastTap.put(p.getUniqueId(), ticks);
        }
        Out theirs = book.leftover(owner, target.getUniqueId()) ? null : out.get(owner);
        if (theirs != null && target instanceof AbstractHorse h) {
            if (treat != null && offer(p, theirs, h, held, treat)) {
                pressed.put(p.getUniqueId(), new int[]{ticks, ticks});
                return;
            }
            if (UnicornCare.strokes(p.getUniqueId().equals(owner), held.isEmpty(), p.isSneaking())) {
                if (ticks - theirs.cared >= UnicornCare.CHEWS) {
                    p.swingMainHand();
                    kind(theirs, h, p);
                }
                pressed.put(p.getUniqueId(), new int[]{ticks, ticks});
                return;
            }
        }
        if (!p.getUniqueId().equals(owner)) {
            p.sendActionBar(Text.of(colour != null ? "&dOnly its own rider can dye its wings. Hand them the dye!"
                    : "&dThis unicorn waits for its own rider."));
            return;
        }
        if (book.leftover(owner, target.getUniqueId()) || refusal(p) != null) {
            return;
        }
        if (colour != null && target instanceof AbstractHorse h && out.containsKey(owner)) {
            p.swingMainHand();
            paint(p, out.get(owner), h, held, colour); // and nobody gets on with a dye in the hand
            pressed.put(p.getUniqueId(), new int[]{ticks, ticks});
            return;
        }
        int[] press = pressed.get(p.getUniqueId());
        if (p.isInsideVehicle() || press != null && ticks - press[0] < UnicornCare.THANKS) {
            return;
        }
        if (target instanceof AbstractHorse h && !ridden(h)) {
            getOn(p, h);
        }
    }

    // ---- being kind to it --------------------------------------------------------------------------------------------

    /** What {@code item} is to a unicorn, or null. */
    private static UnicornCare.Treat treat(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        boolean heals = item.getItemMeta() instanceof PotionMeta m && (heals(m.getCustomEffects())
                || m.getBasePotionType() != null && heals(m.getBasePotionType().getPotionEffects()));
        return UnicornCare.treat(item.getType().name(), KitchenItems.idOf(item) == null
                && item.getPersistentDataContainer().isEmpty(), heals);
    }

    private static boolean heals(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(e -> e.getType().equals(PotionEffectType.INSTANT_HEALTH)
                || e.getType().equals(PotionEffectType.REGENERATION));
    }

    /**
     * {@code p} holds {@code item} out to {@code o}: it eats or drinks it, one at a time. @return whether the click was
     * that (with enough in its belly it is like any other, so nobody with an apple in the hand is kept from riding)
     */
    private boolean offer(Player p, Out o, AbstractHorse h, ItemStack item, UnicornCare.Treat treat) {
        o.bites.removeIf(t -> ticks - t > UnicornCare.LATELY);
        UnicornCare.Bite bite = UnicornCare.bite(treat, o.rode.need != null, ticks - o.cared, o.bites.size(),
                ticks - o.dear < UnicornCare.LATELY);
        if (bite == UnicornCare.Bite.CHEWS || bite == UnicornCare.Bite.FULL) {
            return bite == UnicornCare.Bite.CHEWS;
        }
        boolean takes = bite == UnicornCare.Bite.TAKES;
        World w = h.getWorld();
        Location mouth = h.getEyeLocation().add(h.getLocation().getDirection().setY(0).multiply(0.9));
        p.swingMainHand();
        boolean thrown = item.getType() == Material.SPLASH_POTION || item.getType() == Material.LINGERING_POTION;
        if (thrown && takes) {
            splash(h, item);
        } else if (treat == UnicornCare.Treat.POTION) {
            w.playSound(mouth, Sound.ENTITY_GENERIC_DRINK, takes ? 0.9f : 0.4f, takes ? 1.1f : 1.5f);
        } else {
            w.playSound(mouth, Sound.ENTITY_HORSE_EAT, 1f, 1.1f);
            w.spawnParticle(Particle.ITEM, mouth, 12, 0.15, 0.15, 0.15, 0.05, item.asOne());
        }
        if (takes && p.getGameMode() != GameMode.CREATIVE) {
            boolean bottle = treat == UnicornCare.Treat.POTION && !thrown;
            item.subtract();
            if (bottle) {
                p.getInventory().addItem(new ItemStack(Material.GLASS_BOTTLE)).values()
                        .forEach(left -> p.getWorld().dropItem(p.getLocation(), left));
            }
        }
        o.bites.add(ticks);
        if (takes && UnicornCare.costly(treat)) {
            o.dear = ticks;
        }
        kind(o, h, p);
        cured(o, h);
        hearts(p);
        return true;
    }

    /** A bottle breaks over it, in the potion's colour. */
    private static void splash(AbstractHorse h, ItemStack potion) {
        Color colour = potion.getItemMeta() instanceof PotionMeta m ? m.computeEffectiveColor() : Color.RED;
        Location at = h.getLocation().add(0, 1.6, 0);
        h.getWorld().playSound(at, Sound.ENTITY_SPLASH_POTION_BREAK, 0.9f, 1.1f);
        h.getWorld().spawnParticle(Particle.DUST, at, 40, 0.7, 0.5, 0.7, 0, new Particle.DustOptions(colour, 1.6f));
        h.getWorld().spawnParticle(Particle.SPLASH, at, 30, 0.6, 0.3, 0.6, 0.1);
    }

    /** Somebody is kind to it: hearts, a happy whinny, and with nobody on its back its nose to whoever it was. */
    private void kind(Out o, AbstractHorse h, Player p) {
        o.cared = ticks;
        World w = h.getWorld();
        Location over = ridden(h) ? before(h) : h.getLocation().add(0, h.getHeight() + 0.5, 0);
        w.spawnParticle(Particle.HEART, over, 7, 0.55, 0.3, 0.55, 0);
        w.spawnParticle(Particle.HAPPY_VILLAGER, h.getLocation().add(0, 1, 0), 14, 0.8, 0.6, 0.8, 0);
        puff(h.getLocation().add(0, 1.2, 0), 8);
        w.playSound(over, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (h.isValid()) {
                w.playSound(h.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 0.9f, 1.6f);
            }
        }, 10L);
        if (ridden(h) || o.to != null || o.bye > 0 || !h.isOnGround()) {
            return;
        }
        double far = p.getWorld().equals(w) ? p.getLocation().distance(h.getLocation()) : Double.MAX_VALUE;
        if (far > 8) {
            return;
        }
        faces(h, p);
        if (far > 2.2) {
            h.setVelocity(h.getLocation().getDirection().setY(0).multiply(0.22)); // a step nearer
        }
        h.setEatingGrass(true);
        o.nose = ticks + NUZZLES;
    }

    /** Over its head, a little before it: what is shown there doesn't fill its rider's eyes. */
    private static Location before(AbstractHorse h) {
        return h.getLocation().add(h.getLocation().getDirection().setY(0).multiply(2.6)).add(0, h.getHeight() + 0.2, 0);
    }

    /** How well it is, over the hot bar: every one of its hearts, red. */
    private static void hearts(Player p) {
        p.sendActionBar(Text.of("&c" + "\u2764 ".repeat((int) (UnicornRules.HEALTH / 2)).trim()));
    }

    /** A potion that heals breaks over a unicorn, also over its rider's head: that is a kindness too. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent e) {
        if (heals(e.getPotion().getEffects())) {
            for (LivingEntity hit : e.getAffectedEntities()) {
                healed(hit, e.getEntity().getShooter());
            }
        }
    }

    /** The same for a cloud of one, as often as it would heal a horse. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent e) {
        AreaEffectCloud c = e.getEntity();
        if (heals(c.getCustomEffects()) || c.getBasePotionType() != null && heals(c.getBasePotionType().getPotionEffects())) {
            for (LivingEntity hit : e.getAffectedEntities()) {
                healed(hit, c.getSource());
            }
        }
    }

    private void healed(LivingEntity unicorn, ProjectileSource by) {
        UUID owner = UnicornItems.ownerOf(unicorn); // (null: it is some other animal)
        Out o = owner == null || book.leftover(owner, unicorn.getUniqueId()) ? null : out.get(owner);
        Player p = by instanceof Player thrower ? thrower : owner == null ? null : Bukkit.getPlayer(owner);
        if (o != null && p != null && unicorn instanceof AbstractHorse h && ticks - o.cared >= UnicornCare.CHEWS) {
            kind(o, h, p);
            cured(o, h);
            hearts(p);
        }
    }

    // ---- when it needs its doctor ------------------------------------------------------------------------------------

    /** Once a second: does it need something, or is it well again by itself? */
    private void needs(Out o, AbstractHorse h, Player owner, boolean riding) {
        if (riding) {
            o.rode.ridden += 20;
        }
        if (o.rode.need != null) {
            if (!settings.needs() || UnicornNeeds.passes(ticks - o.rode.needs)) {
                wellAgain(o, h);
            } else {
                bubble(o, h);
            }
        } else if (riding && !o.glide.gliding()) {
            mayNeed(o, h, owner, h.isInLava() || hot(h.getLocation().getBlock()));
        }
    }

    private void mayNeed(Out o, AbstractHorse h, Player owner, boolean bump) {
        Rode r = o.rode;
        UnicornNeeds.Need need = settings.needs() && o.rode.need == null && owner != null
                // (the first time it takes as long as any other, from when the server began)
                ? UnicornNeeds.need(r.ridden, r.last == 0 ? ticks : ticks - r.last, bump) : null;
        if (need != null) {
            needs(o, h, owner, need);
        }
    }

    /** An admin wants to see it: {@code p}'s unicorn needs its doctor now. @return false when it isn't out or does already */
    public boolean needs(Player p, boolean hungry) {
        Out o = out.get(p.getUniqueId());
        AbstractHorse h = o == null || o.rode.need != null || !settings.needs() ? null : horse(o);
        if (h == null) {
            return false;
        }
        needs(o, h, p, hungry ? UnicornNeeds.Need.HUNGRY : UnicornNeeds.Need.OUCH);
        return true;
    }

    private void needs(Out o, AbstractHorse h, Player owner, UnicornNeeds.Need need) {
        o.rode.need = need;
        o.rode.needs = ticks;
        o.rode.ridden = 0;
        o.rode.last = ticks;
        well(h, need);
        h.getWorld().playSound(h.getLocation(), Sound.ENTITY_HORSE_BREATHE, 0.9f, 1.1f);
        h.getWorld().playSound(h.getLocation(), Sound.ENTITY_HORSE_AMBIENT, 0.45f, 1.15f);
        if (need == UnicornNeeds.Need.HUNGRY) {
            flutes.say(owner, FluteArt.Said.HUNGRY, "Your unicorn is hungry.", "A carrot? An apple?");
        } else {
            flutes.say(owner, FluteArt.Said.OUCH, "Your unicorn has an ouch.", "A potion or a snack helps.");
        }
        bubble(o, h);
    }

    /** The bubble over it: its pictures for who draws them, one thing for everybody else. Its rider sees the hearts. */
    private void bubble(Out o, AbstractHorse h) {
        boolean hungry = o.rode.need == UnicornNeeds.Need.HUNGRY;
        if (o.bubble == null || Bukkit.getEntity(o.bubble) == null) {
            TextDisplay d = h.getWorld().spawn(h.getLocation(), TextDisplay.class, made -> {
                wish(made, 0.85f, 1.7f);
                made.text(Component.text((hungry ? FluteArt.Said.HUNGRY : FluteArt.Said.OUCH).picture(), NamedTextColor.WHITE)
                        .font(Key.key(ClubModels.NS, FluteArt.FONT)));
                made.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                made.setShadowed(false);
            });
            h.addPassenger(d);
            o.bubble = d.getUniqueId();
        }
        if (o.plain == null || Bukkit.getEntity(o.plain) == null) {
            ItemDisplay d = h.getWorld().spawn(h.getLocation(), ItemDisplay.class, made -> {
                wish(made, 0.6f, 2.1f);
                made.setItemStack(new ItemStack(hungry ? Material.CARROT : Material.GLISTERING_MELON_SLICE));
                made.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            });
            h.addPassenger(d);
            o.plain = d.getUniqueId();
        }
        for (UUID id : List.of(o.bubble, o.plain)) {
            Entity part = Bukkit.getEntity(id);
            for (Player viewer : h.getWorld().getPlayers()) {
                if (!h.equals(viewer.getVehicle()) && wardrobe.draws(viewer) == id.equals(o.bubble)) {
                    viewer.showEntity(plugin, part);
                } else {
                    viewer.hideEntity(plugin, part);
                }
            }
        }
    }

    private static void wish(Display made, float size, float up) {
        made.setPersistent(false);
        made.getPersistentDataContainer().set(UnicornItems.PART, PersistentDataType.STRING, "wish");
        made.setVisibleByDefault(false);
        made.setBillboard(Display.Billboard.VERTICAL);
        made.setBrightness(new Display.Brightness(15, 15));
        made.setTransformation(new Transformation(new Vector3f(0, up, 0), new Quaternionf(), new Vector3f(size, size, size),
                new Quaternionf()));
    }

    /** Somebody has helped it: its hearts are back, and it shows how well it is. Nothing when it needed nothing. */
    private void cured(Out o, AbstractHorse h) {
        if (o.rode.need == null) {
            return;
        }
        wellAgain(o, h);
        World w = h.getWorld();
        w.playSound(h.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
        twinkle(ridden(h) ? before(h) : h.getLocation().add(0, 1.4, 0));
        Player owner = Bukkit.getPlayer(o.owner);
        if (owner != null) {
            flutes.hush(owner, FluteArt.Said.HUNGRY, FluteArt.Said.OUCH);
        }
        if (o.wings != null) {
            o.wings.open(LOOK, WingBeat.From.FRONT);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (h.isValid() && h.isOnGround() && !ridden(h)) {
                h.setVelocity(new Vector(0, 0.42, 0)); // a hop for joy
            }
        }, NUZZLES + 6L);
    }

    private static void wellAgain(Out o, AbstractHorse h) {
        o.rode.need = null;
        well(h, null);
        noBubble(o);
    }

    private static void noBubble(Out o) {
        for (UUID id : new UUID[]{o.bubble, o.plain}) {
            Entity part = id == null ? null : Bukkit.getEntity(id);
            if (part != null) {
                part.remove();
            }
        }
        o.bubble = null;
        o.plain = null;
    }

    /**
     * On its back she can't click it ({@link #paintFromTheSaddle}): while it needs something a click with something for it
     * in the hand means it, and not her own mouth.
     */
    private boolean careFromTheSaddle(Player p, ItemStack item) {
        Out o = UnicornItems.isUnicorn(p.getVehicle()) ? out.get(p.getUniqueId()) : null;
        AbstractHorse h = o == null || o.rode.need == null ? null : horse(o);
        UnicornCare.Treat treat = h == null || !h.equals(p.getVehicle()) ? null : treat(item);
        if (treat == null || !offer(p, o, h, item, treat)) {
            return false;
        }
        pressed.put(p.getUniqueId(), new int[]{ticks, ticks});
        return true;
    }

    /**
     * Whether a tap with the flute in the hand is {@code target}'s own, as a door's is: a boat or a horse is got on, a
     * villager trades, a mirror opens and a plant is picked (HCM's things in the world are tapped on their hit box).
     */
    private static boolean answers(Entity target) {
        return target instanceof Vehicle || target instanceof AbstractVillager || target instanceof Interaction;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onTapAt(PlayerInteractAtEntityEvent e) {
        if (UnicornItems.isUnicorn(e.getRightClicked()) || UnicornItems.isPart(e.getRightClicked())) {
            e.setCancelled(true);
        }
    }

    /**
     * Nothing hurts a unicorn. {@code /kill} doesn't either (it is a damage like any other, and a death would drop a
     * saddle), but it does what the admin meant: the unicorn is sent away, and one the book doesn't know is removed.
     * No fall, fire or lava hurts whoever sits on one ({@link UnicornRules#spares}), nor the fall of who has just left one.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity()) || UnicornItems.isPart(e.getEntity())) {
            e.setCancelled(true);
            if (e.getCause() == EntityDamageEvent.DamageCause.KILL && UnicornItems.isUnicorn(e.getEntity())) {
                killed(e.getEntity());
            }
        } else if (e.getEntity() instanceof Player p && UnicornRules.spares(settings.glide(), settings.softLanding(),
                e.getCause().name(), UnicornItems.isUnicorn(p.getVehicle()), floats.spares(p))) {
            e.setCancelled(true);
        }
    }

    /** {@code /kill} on a unicorn: its owner's is sent away with all its parts; a leftover is simply removed. */
    private void killed(Entity unicorn) {
        try {
            UUID owner = UnicornItems.ownerOf(unicorn);
            if (book.leftover(owner, unicorn.getUniqueId())) {
                for (Entity rider : new ArrayList<>(unicorn.getPassengers())) {
                    unicorn.removePassenger(rider);
                    if (UnicornItems.isPart(rider)) {
                        rider.remove();
                    }
                }
                unicorn.remove();
            } else {
                dismiss(owner);
            }
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Unicorn: a killed unicorn couldn't be sent away", ex);
        }
    }

    /** Should one ever die all the same, it leaves nothing. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
            UUID owner = UnicornItems.ownerOf(e.getEntity());
            Out o = owner == null ? null : out.get(owner);
            if (o != null && o.horse.equals(e.getEntity().getUniqueId())) {
                forget(o);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLeash(PlayerLeashEntityEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBreed(EntityBreedEvent e) {
        if (UnicornItems.isUnicorn(e.getMother()) || UnicornItems.isUnicorn(e.getFather())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onLove(EntityEnterLoveModeEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPortal(EntityPortalEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity()) || UnicornItems.isPart(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    /** A unicorn never gets into a boat or a minecart. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onVehicle(VehicleEnterEvent e) {
        if (UnicornItems.isUnicorn(e.getEntered())) {
            e.setCancelled(true);
        }
    }

    /** It tramples no farmland and presses no plate. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onStep(EntityInteractEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlock(EntityChangeBlockEvent e) {
        if (UnicornItems.isUnicorn(e.getEntity())) {
            e.setCancelled(true);
        }
    }

    /** Its saddle and coat stay on it: its inventory opens (your own things are under it) but nothing in it moves. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Entity holder && UnicornItems.isUnicorn(holder)
                && (e.getClickedInventory() == e.getView().getTopInventory() || e.isShiftClick()
                || e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder(false) instanceof Entity holder && UnicornItems.isUnicorn(holder)) {
            int top = e.getView().getTopInventory().getSize();
            for (int raw : e.getRawSlots()) {
                if (raw < top) {
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        lastCall.remove(e.getPlayer().getUniqueId());
        surpriseAt.remove(e.getPlayer().getUniqueId());
        hinted.remove(e.getPlayer().getUniqueId());
        flutes.forget(e.getPlayer().getUniqueId());
        lastTap.remove(e.getPlayer().getUniqueId());
        pressed.remove(e.getPlayer().getUniqueId());
        dismiss(e.getPlayer().getUniqueId());
        floats.forget(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        dismiss(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOwnerDeath(PlayerDeathEvent e) {
        dismiss(e.getEntity().getUniqueId());
    }

    /**
     * Her flute stays with her through a death: it is taken out of what drops (before a grave gathers it) and kept, so
     * she can call her unicorn the moment she is back. A second one she carried is simply gone.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onOwnerDrops(PlayerDeathEvent e) {
        if (e.getKeepInventory()) {
            return;
        }
        try {
            boolean kept = false;
            for (Iterator<ItemStack> it = e.getDrops().iterator(); it.hasNext();) {
                ItemStack item = it.next();
                if (UnicornItems.isCall(item)) {
                    it.remove();
                    if (!kept) {
                        e.getItemsToKeep().add(item);
                        kept = true;
                    }
                }
            }
        } catch (RuntimeException ex) {
            // it goes with the drops (the guard lets none land), and she is given a new one when she is back
        }
    }

    /** A join: whatever the player came back sitting on, if it is a unicorn, is a leftover. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        unlockFor(p);
        backOnJoin(p);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            upThere(p);
            Entity v = p.isOnline() ? p.getVehicle() : null;
            if (v != null && leftover(v)) {
                p.leaveVehicle();
                v.remove();
            }
        }, 2L);
    }

    /**
     * Whoever went in the middle of a glide (or the server did) comes back up there without their unicorn: they float down.
     * One who was falling by themselves goes on falling, as in vanilla.
     */
    private void upThere(Player p) {
        if (p.isOnline() && wardrobe.ownsUnicorn(p.getUniqueId()) && p.getFallDistance() < 1.5f && !p.isInsideVehicle()
                && !p.getAllowFlight() && !p.isGliding() && UnicornGlide.air(p.getLocation()) >= 3) {
            floatDown(p, p.getUniqueId());
        }
    }

    /** A unicorn or a part that loads with a chunk was never saved on purpose: a leftover, removed. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) {
            if (leftover(en)) {
                en.remove();
            }
        }
    }
}
