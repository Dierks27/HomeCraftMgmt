package com.dierks.homecraft.wand;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.config.WandConfig;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.Whereabouts;
import com.dierks.homecraft.wand.Spell.Quest;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The Magic Wand (the owner's daughter Lilah is four, can't read, and "takes her little magic wand everywhere"): the
 * item and its recipe, casting and choosing, each player's spell book and the Spell School's quests.
 *
 * <p><b>Casting.</b> A right-click with the wand in the main hand casts the chosen spell ({@link #cast}): whether it
 * may is {@link WandRules#cast} (never in an HCM game, only in the wand's worlds, only a learned spell that is switched
 * on, and not during its cooldown). A held button clicks five times a second, so each spell has its own cooldown, shown
 * as the item's cooldown sweep, with a soft "not yet" for a click in a long one ({@link WandRules#saysNotYet}). What a
 * spell does is {@link WandSpells}; what lasts and what must be put back is {@link WandEffects}.
 *
 * <p><b>Choosing.</b> Swap hands (F) with the wand in the main hand opens the spell wheel ({@code gui.wand}): one
 * press, no second button to hold, and the swap itself is refused so the wand never leaves the hand. Sneaking and
 * turning the hotbar dials through the learned spells without opening anything ({@link #dial}). The spell chosen is
 * the wand's picture and, for a moment, a symbol on the action bar.
 *
 * <p><b>The Spell School.</b> A player starts with two spells and learns the others one at a time
 * ({@link WandBook}); each learned spell is kept in the database ({@link WandDao}) the moment it is learned, and each
 * step of a quest as it happens. A book is only held in memory for a player with a wand, so the things a quest counts
 * (a jump, a fed animal, a picked flower) cost nothing for anyone else.
 *
 * <p><b>Nothing runs when nobody plays.</b> There is no task while no spell is going on, and no loop over the players
 * ever: a wand's look is put right when it is picked up, selected, used or its holder's pack changes.
 */
public final class WandService {

    /** The permission to use a wand (everyone has it). */
    public static final String USE = "hcm.wand.use";
    /** The book group of the wand's recipe. */
    static final String GROUP = "homecraft_magic_wand";

    private final HomeCraftManagement plugin;
    private final WandDao dao;
    private final WandEffects effects;
    private final WandSpells spells;
    /** The books of the players who have a wand, read once each. */
    private final Map<UUID, WandBook> books = new HashMap<>();
    /** When each player's each spell is ready again (ms). */
    private final Map<UUID, EnumMap<Spell, Long>> ready = new HashMap<>();
    /** When each player last heard "not yet" or a fizzle (ms). */
    private final Map<UUID, Long> said = new HashMap<>();
    /** The server tick of each player's last click with the wand: one click can arrive as two events. */
    private final Map<UUID, Integer> clickTick = new HashMap<>();
    private boolean recipeOn;
    /** Whether the recipe registered now shows the wand's picture (HCM's models are in the pack). */
    private boolean pictured;

    public WandService(HomeCraftManagement plugin, WandDao dao) {
        this.plugin = plugin;
        this.dao = dao;
        this.effects = new WandEffects(plugin);
        this.spells = new WandSpells(plugin, this, effects);
    }

    /** The settings of the day. */
    public WandConfig.Wand settings() {
        return plugin.config().wand();
    }

    WandEffects effects() {
        return effects;
    }

    private Predicate<Spell> on() {
        WandConfig.Wand s = settings();
        return s::on;
    }

    // ---- lifecycle ---------------------------------------------------------------------------------------------------

    /**
     * On enable and {@code /hcm reload}: everything a spell was showing or had changed is put back, leftovers in the
     * loaded worlds are tidied, and the recipe is registered under the new settings.
     */
    public void start() {
        effects.stopAll();
        spells.clear();
        int tidied = 0;
        for (World w : Bukkit.getWorlds()) {
            try {
                tidied += effects.sweep(w.getEntitiesByClass(Display.class));
                tidied += effects.sweep(w.getEntitiesByClass(org.bukkit.entity.Sheep.class));
            } catch (RuntimeException ignored) {
                // a world that can't be read now is looked at as its chunks load
            }
        }
        if (tidied > 0) {
            plugin.getLogger().info("Wand: tidied " + tidied + " leftover(s) of spells (flowers, bubbles, a sheep's"
                    + " colour).");
        }
        registerRecipe();
        for (Player p : Bukkit.getOnlinePlayers()) {
            WandEffects.unscale(p); // nobody keeps a size from before a reload
            if (holds(p)) {
                settle(p);
            }
        }
    }

    /** On disable: everything put back, the recipe out, the books dropped (they are in the database). */
    public void stop() {
        effects.stopAll();
        spells.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            WandEffects.unscale(p);
        }
        unregisterRecipe();
        books.clear();
        ready.clear();
        said.clear();
        clickTick.clear();
    }

    // ---- the recipe --------------------------------------------------------------------------------------------------

    /** What the wand is made of: a stick, an amethyst shard and glow berries, anywhere in a grid. */
    public static final List<Material> RECIPE = List.of(Material.STICK, Material.AMETHYST_SHARD,
            Material.GLOW_BERRIES);

    private boolean packActive() {
        PackModels pack = plugin.packModels();
        return pack != null && pack.active();
    }

    /** HCM's models went into the pack (or didn't) after the recipe was registered: it shows the picture from now. */
    public void packChanged() {
        if (recipeOn && packActive() != pictured) {
            registerRecipe();
        }
    }

    private void registerRecipe() {
        unregisterRecipe();
        if (!settings().enabled()) {
            plugin.getLogger().info("Wand: off (wand.enabled) - no recipe, and a wand does nothing.");
            return;
        }
        pictured = packActive();
        try {
            ShapelessRecipe r = new ShapelessRecipe(WandKeys.RECIPE, WandItem.look(null, pictured));
            for (Material m : RECIPE) {
                r.addIngredient(m);
            }
            r.setGroup(GROUP);
            r.setCategory(org.bukkit.inventory.recipe.CraftingBookCategory.EQUIPMENT);
            recipeOn = Bukkit.addRecipe(r);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Wand: the Magic Wand's recipe could not be added: " + e.getMessage());
            return;
        }
        if (!recipeOn) {
            plugin.getLogger().warning("Wand: the server refused the Magic Wand's recipe.");
            return;
        }
        selfCheck();
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            try {
                Bukkit.updateRecipes();
            } catch (Throwable ignored) {
                // an older server: players see the recipe on their next join
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                unlockFor(p);
            }
        }
        plugin.getLogger().info("Wand: the Magic Wand's recipe is in the recipe book (a stick, an amethyst shard and"
                + " glow berries)" + (pictured ? ", with its picture." : "."));
    }

    private void unregisterRecipe() {
        if (recipeOn) {
            Bukkit.removeRecipe(WandKeys.RECIPE);
            recipeOn = false;
        }
    }

    /** A WARN at start-up when the same three things would make something else first. */
    private void selfCheck() {
        World w = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().getFirst();
        if (w == null) {
            return;
        }
        try {
            ItemStack[] grid = new ItemStack[9];
            for (int i = 0; i < RECIPE.size(); i++) {
                grid[i] = new ItemStack(RECIPE.get(i));
            }
            Recipe found = Bukkit.getCraftingRecipe(grid, w);
            if (!(found instanceof Keyed k) || !k.getKey().equals(WandKeys.RECIPE)) {
                plugin.getLogger().warning("Wand: another recipe takes a stick, an amethyst shard and glow berries ("
                        + (found instanceof Keyed k2 ? k2.getKey() : "nothing found") + ") - the server may make that"
                        + " instead of the Magic Wand.");
            }
        } catch (RuntimeException ignored) {
            // the check is a courtesy
        }
    }

    /** Whether {@code recipe} is the wand's. */
    public boolean isRecipe(Recipe recipe) {
        return recipeOn && recipe instanceof Keyed k && k.getKey().equals(WandKeys.RECIPE);
    }

    /** The wand's recipe in {@code p}'s recipe book (a known recipe is a no-op). */
    public void unlockFor(Player p) {
        if (!recipeOn) {
            return;
        }
        try {
            p.discoverRecipe(WandKeys.RECIPE);
        } catch (Throwable t) {
            plugin.getLogger().fine("Wand: could not unlock the recipe for " + p.getName() + ": " + t.getMessage());
        }
    }

    // ---- who and where -----------------------------------------------------------------------------------------------

    /** Whether {@code p} is drawn HCM's pack models now. */
    public boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    /** In an HCM game or a Games world: nothing of the wand happens there. */
    public boolean inGame(Player p) {
        try {
            return Whereabouts.inGameSession(plugin, p) || Whereabouts.gamesWorld(plugin, p.getWorld());
        } catch (RuntimeException e) {
            return true; // not knowing is "no spell"
        }
    }

    private boolean worldAllowed(World w) {
        List<String> economy = List.of();
        try {
            economy = plugin.config().worlds().economyEnabled();
        } catch (RuntimeException ignored) {
            // no economy settings: every world
        }
        return w != null && settings().inWorld(w.getName(), economy);
    }

    /** Whether {@code p} could build at {@code at} (Towny, WorldGuard: {@code integration.ProtectionService}). */
    boolean canBuild(Player p, Location at) {
        try {
            return !plugin.config().respectTownPerms() || plugin.protection() == null
                    || plugin.protection().canBuild(p, at);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Whether the wand is {@code p}'s to use here at all (before any spell is looked at): why not, or null. The same
     * answer decides a cast, the wheel and the dial.
     */
    public WandRules.Refusal refusal(Player p) {
        WandRules.Refusal r = WandRules.cast(settings().enabled(), inGame(p), false, worldAllowed(p.getWorld()),
                p.hasPermission(USE), Spell.SPARKLE, true, true, 0);
        return r;
    }

    // ---- the books ---------------------------------------------------------------------------------------------------

    /** {@code p}'s spell book, read from the database the first time. */
    public WandBook book(Player p) {
        return book(p.getUniqueId());
    }

    private WandBook book(UUID id) {
        WandBook book = books.get(id);
        if (book == null) {
            try {
                book = dao.book(id);
            } catch (SQLException e) {
                plugin.getLogger().warning("Wand: could not read the spell book of " + id + ": " + e.getMessage());
                book = new WandBook();
            }
            for (Spell free : book.settle(on())) {
                keepLearned(id, free);
            }
            books.put(id, book);
        }
        return book;
    }

    /** {@code player}'s book as the database has it now (also for a player who is offline). */
    public WandBook stored(UUID player) {
        WandBook open = books.get(player);
        if (open != null) {
            return open;
        }
        try {
            return dao.book(player);
        } catch (SQLException e) {
            return new WandBook();
        }
    }

    private void keepLearned(UUID id, Spell spell) {
        try {
            dao.learned(id, spell);
        } catch (SQLException e) {
            plugin.getLogger().warning("Wand: could not save " + spell.id() + " for " + id + ": " + e.getMessage());
        }
    }

    private void keep(UUID id, String key, long value) {
        try {
            dao.set(id, key, value);
        } catch (SQLException e) {
            plugin.getLogger().warning("Wand: could not save " + key + " for " + id + ": " + e.getMessage());
        }
    }

    /** Whether {@code p} has a book open (a wand in their things this session): only then does a quest count. */
    public boolean learning(Player p) {
        return books.containsKey(p.getUniqueId());
    }

    /** Whether the wand's recipe (and a wand on the ground) shows its picture: HCM's models are in the pack. */
    public boolean pictured() {
        return pictured;
    }

    /** The spell {@code p}'s wand casts now, or null. */
    public Spell selected(Player p) {
        return book(p).selected(on());
    }

    /** A player left: their book, cooldowns and effects go (the book is in the database). */
    void left(Player p) {
        UUID id = p.getUniqueId();
        effects.unsize(p);
        effects.forget(id);
        books.remove(id);
        ready.remove(id);
        said.remove(id);
        clickTick.remove(id);
    }

    // ---- the wand's look ---------------------------------------------------------------------------------------------

    /** Whether {@code p} carries a wand anywhere. */
    public boolean holds(Player p) {
        for (ItemStack it : p.getInventory().getContents()) {
            if (WandItem.is(it)) {
                return true;
            }
        }
        return false;
    }

    /** A wand as {@code p} should see it now. */
    public ItemStack wandFor(Player p) {
        return WandItem.look(settings().enabled() ? selected(p) : null, draws(p));
    }

    /** Every wand {@code p} carries in the look they should see: their pack's, with their chosen spell. */
    public void settle(Player p) {
        if (p == null || !p.isOnline()) {
            return;
        }
        try {
            PlayerInventory inv = p.getInventory();
            ItemStack[] all = inv.getContents();
            Spell spell = null;
            boolean looked = false;
            boolean draws = false;
            for (int i = 0; i < all.length; i++) {
                if (!WandItem.is(all[i])) {
                    continue;
                }
                if (!looked) {
                    looked = true;
                    draws = draws(p);
                    spell = settings().enabled() ? selected(p) : null;
                }
                ItemStack fixed = WandItem.settled(all[i], spell, draws);
                if (fixed != null) {
                    inv.setItem(i, fixed);
                }
            }
        } catch (RuntimeException ignored) {
            // the wand keeps the look it had
        }
    }

    /** {@link #settle} a tick from now (after a pickup, a click, a pack answer has landed). */
    public void settleSoon(Player p) {
        Bukkit.getScheduler().runTask(plugin, () -> settle(p));
    }

    // ---- casting -----------------------------------------------------------------------------------------------------

    private long readyAt(UUID id, Spell spell, long now) {
        EnumMap<Spell, Long> mine = ready.get(id);
        return WandRules.left(mine == null ? null : mine.get(spell), now);
    }

    private void rest(Player p, Spell spell, long now, long ms) {
        ready.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Spell.class)).put(spell, now + ms);
        sweep(p, ms);
    }

    private static void sweep(Player p, long leftMs) {
        try {
            p.setCooldown(WandItem.GROUP, WandRules.sweepTicks(leftMs));
        } catch (RuntimeException | LinkageError ignored) {
            // no sweep: the cooldown still holds
        }
    }

    /**
     * {@code p} clicked with the wand: cast the chosen spell, or say why not. {@code hint} is the entity the click was
     * on, if any (an animal, one of the farm's plants).
     */
    public void cast(Player p, Entity hint) {
        UUID id = p.getUniqueId();
        int tick = Bukkit.getCurrentTick();
        Integer last = clickTick.put(id, tick);
        if (last != null && last == tick) {
            return; // the same click, arriving a second time (a block, then the air)
        }
        WandConfig.Wand s = settings();
        long now = System.currentTimeMillis();
        boolean inGame = inGame(p);
        Spell spell = s.enabled() && !inGame ? selected(p) : null;
        long left = spell == null ? 0 : readyAt(id, spell, now);
        WandRules.Refusal no = WandRules.cast(s.enabled(), inGame, false, worldAllowed(p.getWorld()),
                p.hasPermission(USE), spell, spell != null && s.on(spell), spell != null && book(p).knows(spell),
                left);
        if (no != null) {
            refused(p, no, spell, left, now);
            return;
        }
        settle(p);
        WandSpells.Outcome out;
        try {
            out = spells.cast(p, spell, hint);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Wand: " + spell.id() + " could not be cast for " + p.getName() + ": " + e);
            out = WandSpells.Outcome.FIZZLE;
        }
        if (out == WandSpells.Outcome.FIZZLE) {
            rest(p, spell, now, WandRules.FIZZLE_MS);
            fizzle(p, now);
            return;
        }
        rest(p, spell, now, s.cooldownMs(spell));
        if (out == WandSpells.Outcome.DONE) {
            count(p, Quest.Kind.CAST, spell, 1);
        }
    }

    private void fizzle(Player p, long now) {
        Long before = said.get(p.getUniqueId());
        if (before == null || now - before >= WandRules.FIZZLE_MS) {
            said.put(p.getUniqueId(), now);
            spells.fizzle(p);
        }
    }

    private void refused(Player p, WandRules.Refusal why, Spell spell, long left, long now) {
        switch (why) {
            case OFF, IN_GAME -> {
                // a stick, or a game: nothing at all
            }
            case COOLDOWN -> {
                Long before = said.get(p.getUniqueId());
                if (WandRules.saysNotYet(left, settings().cooldownMs(spell), before == null ? Long.MAX_VALUE
                        : now - before)) {
                    said.put(p.getUniqueId(), now);
                    p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 0.5f, 0.6f);
                }
            }
            default -> fizzle(p, now);
        }
    }

    // ---- choosing ----------------------------------------------------------------------------------------------------

    /** Choose {@code spell} for {@code p} (from the wheel or the dial); false when it isn't theirs to choose. */
    public boolean choose(Player p, Spell spell) {
        WandBook book = book(p);
        if (spell == null || !settings().on(spell) || !book.select(spell)) {
            return false;
        }
        keep(p.getUniqueId(), WandBook.SELECTED, spell.number());
        settle(p);
        sweep(p, readyAt(p.getUniqueId(), spell, System.currentTimeMillis()));
        p.sendActionBar(Text.of(spell.banner()));
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 0.9f + 0.08f * spell.number());
        return true;
    }

    /** Turn the spell dial one step for {@code p} ({@code dir} below 0: back). */
    public void dial(Player p, int dir) {
        Spell next = book(p).cycle(dir, on());
        if (next != null) {
            choose(p, next);
        }
    }

    // ---- the Spell School --------------------------------------------------------------------------------------------

    /**
     * Something a quest could count happened to {@code p}. Nothing for a player without a book open (no wand), in a
     * game or where the wand isn't theirs to use.
     */
    public void count(Player p, Quest.Kind kind, Spell cast, int by) {
        WandBook book = books.get(p.getUniqueId());
        if (book == null || refusal(p) != null) {
            return;
        }
        WandBook.Credit credit = book.credit(kind, cast, by, on());
        if (credit == null) {
            return;
        }
        if (!credit.learned()) {
            keep(p.getUniqueId(), WandBook.questKey(credit.spell()), credit.progress());
            p.sendActionBar(Text.of(progressLine(credit.spell(), credit.progress())));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.35f, 1.4f);
            return;
        }
        learned(p, book, credit.spell());
    }

    /** A quest's progress as stars for the action bar: the spell's symbol, gold stars done, grey ones to go. */
    static String progressLine(Spell spell, int progress) {
        int goal = spell.quest() == null ? 1 : spell.quest().goal();
        int len = WandRules.barLength(goal);
        int lit = WandRules.barLit(progress, goal);
        return spell.colour() + spell.glyph() + " &6" + "\u2605".repeat(lit) + "&8" + "\u2606".repeat(len - lit);
    }

    private void learned(Player p, WandBook book, Spell spell) {
        UUID id = p.getUniqueId();
        keepLearned(id, spell);
        for (Spell free : book.settle(on())) {
            keepLearned(id, free);
        }
        book.select(spell);
        keep(id, WandBook.SELECTED, spell.number());
        settle(p);
        fanfare(p, spell);
    }

    /**
     * An admin teaches {@code player} a spell ({@code /hcm wand unlock}); true when it was new. Works for a player who
     * is offline too.
     */
    public boolean teach(UUID player, Spell spell) {
        WandBook open = books.get(player);
        WandBook book = open != null ? open : stored(player);
        if (!book.learn(spell)) {
            return false;
        }
        keepLearned(player, spell);
        Player online = Bukkit.getPlayer(player);
        if (online != null && open != null) {
            settle(online);
            fanfare(online, spell);
        }
        return true;
    }

    /** An admin's reset ({@code /hcm wand reset}): back to the starting spells; how many rows were forgotten. */
    public int reset(UUID player) {
        int rows = 0;
        try {
            rows = dao.reset(player);
        } catch (SQLException e) {
            plugin.getLogger().warning("Wand: could not reset " + player + ": " + e.getMessage());
        }
        books.remove(player);
        ready.remove(player);
        Player online = Bukkit.getPlayer(player);
        if (online != null && holds(online)) {
            settle(online);
        }
        return rows;
    }

    /** A new spell: a little fanfare, the spell shown big in front of them, and its symbol across the screen. */
    void fanfare(Player p, Spell spell) {
        try {
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.5f);
            p.showTitle(Title.title(Text.of(spell.colour() + spell.glyph()), Text.of(spell.colour() + spell.display()),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(2500), Duration.ofMillis(700))));
            Fireworks.burstInView(p);
            reveal(p, spell);
        } catch (RuntimeException e) {
            plugin.getLogger().fine("Wand: the fanfare for " + spell.id() + " tripped: " + e);
        }
    }

    /** The new spell's picture, big, turning in front of {@code p} for a few seconds (for their eyes only). */
    private void reveal(Player p, Spell spell) {
        Location eye = p.getEyeLocation();
        Vector flat = new Vector(eye.getDirection().getX(), 0, eye.getDirection().getZ());
        if (flat.lengthSquared() < 1.0e-4) {
            flat = new Vector(0, 0, 1);
        }
        Location at = eye.clone().add(flat.normalize().multiply(2.6)).add(0, 0.2, 0);
        ItemStack picture = icon(spell.picture(), spell.plain(), draws(p));
        ItemDisplay shown = effects.showTo(List.of(p), at, ItemDisplay.class, d -> {
            d.setItemStack(picture);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));
            d.setTransformation(sized(0.05f));
        });
        World w = p.getWorld();
        effects.add(new WandEffects.Running() {
            @Override
            public boolean tick(int beat) {
                if (shown != null && (beat == 2 || beat == 78)) {
                    shown.setInterpolationDelay(0);
                    shown.setInterpolationDuration(beat == 2 ? 12 : 10);
                    shown.setTransformation(sized(beat == 2 ? 1.9f : 0.05f));
                }
                if (beat % 6 == 0) {
                    p.spawnParticle(Particle.END_ROD, at, 4, 0.7, 0.7, 0.7, 0.02);
                    p.spawnParticle(Particle.WAX_ON, at, 3, 0.8, 0.8, 0.8, 0.0);
                }
                return beat < 90 && p.isOnline() && p.getWorld().equals(w);
            }

            @Override
            public void end() {
                effects.remove(shown);
            }
        });
    }

    private static Transformation sized(float s) {
        return new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f());
    }

    /**
     * A picture for a screen or a display: the pack's {@code hcm:<name>} for eyes that draw it, else the vanilla
     * stand-in as it is.
     */
    public static ItemStack icon(String name, Material plain, boolean draws) {
        ItemStack item = new ItemStack(plain);
        if (draws && WandArt.draws(name)) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(WandArt.modelId(name)));
        }
        return item;
    }

    // ---- for the commands --------------------------------------------------------------------------------------------

    /** The wand in a few lines ({@code /hcm wand status}). */
    public List<Component> status() {
        WandConfig.Wand s = settings();
        int[] c = effects.counts();
        List<String> off = new ArrayList<>();
        for (Spell spell : Spell.values()) {
            if (!s.spells().get(spell).enabled()) {
                off.add(spell.id());
            }
        }
        List<Component> out = new ArrayList<>();
        out.add(Text.of("&dThe Magic Wand &7- " + (s.enabled() ? "&aon" : "&coff &7(wand.enabled)") + "&7, recipe "
                + (recipeOn ? "&ain the book" + (pictured ? " &7(with its picture)" : "") : "&cnot registered")
                + "&7, worlds " + (s.worlds().isEmpty() ? "the economy's" : String.join(", ", s.worlds())) + "."));
        out.add(Text.of("&7Spells: " + Spell.values().length + (off.isEmpty() ? "" : " &7(off: " + String.join(", ", off)
                + ")") + "&7. Now: " + c[0] + " effect(s), " + c[1] + " thing(s) shown, " + c[2] + " size(s), " + c[3]
                + " rainbow sheep; " + books.size() + " book(s) open."));
        return out;
    }

    /** One player's book in a few lines ({@code /hcm wand status <player>}). */
    public List<Component> status(UUID player, String name) {
        WandBook book = stored(player);
        Predicate<Spell> on = on();
        List<String> known = new ArrayList<>();
        for (Spell spell : book.learned()) {
            known.add(spell.id());
        }
        List<Component> out = new ArrayList<>();
        Spell chosen = book.selected(on);
        out.add(Text.of("&d" + name + " &7knows " + known.size() + " of " + Spell.values().length + ": &f"
                + String.join(", ", known) + "&7. Chosen: &f" + (chosen == null ? "none" : chosen.id()) + "&7."));
        Spell next = book.next(on);
        out.add(Text.of(next == null ? "&7Every spell is learned." : "&7Learning &f" + next.id() + "&7: "
                + next.quest().words() + " &f" + book.progress(next) + "/" + next.quest().goal() + "&7."));
        return out;
    }
}
