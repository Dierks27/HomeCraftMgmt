package com.dierks.homecraft.food;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.config.KitchenConfig;
import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Kitchen (0.63): its recipes registered with the server and unlocked in everyone's recipe book, the treat a food
 * gives when eaten, and the pack's pictures put on and taken off the Kitchen's items (and the crops') by each holder's
 * pack status. The recipe checks and guards are {@link KitchenGuard}; the recipe book's click-to-fill is
 * {@link KitchenBook}.
 *
 * <p><b>Recipes.</b> Each {@link KitchenRecipes} recipe is a vanilla shapeless, furnace, smoker or campfire recipe under
 * HCM's namespace ({@code homecraftmanagement:food_<id>[_<station>]}), its tagged parts registered as their base
 * material, so it shows in the vanilla recipe book with pictures and the server finds it; {@link KitchenGuard} then
 * checks every item by its food id. Each has its own book group ({@code homecraft_<id>}), so the book shows every food on
 * its own button rather than one button cycling through them all. Re-registered on {@code /hcm reload}, and unlocked for
 * every player on join (as {@code RecipeManager}'s blocks are).
 *
 * <p><b>The pack.</b> The model ({@code hcm:<id>}) is on an item only while its holder draws HCM's pack
 * ({@link PackModels#drawsFor}): on join, when the pack's status changes, on pickup, on a crafted result, when a chest is
 * opened, and every two seconds for anything else (a furnace's output taken, a trade). An item on the ground or in a
 * furnace has none: whoever looks sees the plain base, never a missing model.
 */
public final class KitchenService implements Listener {

    /** How often (ticks) everyone's inventory gets the look their pack draws. */
    static final long SWEEP_TICKS = 40L;
    /** The book group each food's recipes share. */
    static final String GROUP = "homecraft_";

    private final HomeCraftManagement plugin;
    /** The keys registered now, and their recipe. */
    private final Map<NamespacedKey, KitchenRecipe> registered = new LinkedHashMap<>();
    private BukkitTask sweep;

    public KitchenService(HomeCraftManagement plugin) {
        this.plugin = plugin;
    }

    /** The settings of the day. */
    public KitchenConfig.Kitchen settings() {
        return plugin.config().kitchen();
    }

    HomeCraftManagement plugin() {
        return plugin;
    }

    // ---- lifecycle ---------------------------------------------------------------------------------------------------

    /** On enable and {@code /hcm reload}: the recipes under the new settings, and the sweep. */
    public void start() {
        registerRecipes();
        if (sweep == null) {
            sweep = Bukkit.getScheduler().runTaskTimer(plugin, this::drawEveryone, SWEEP_TICKS, SWEEP_TICKS);
        }
    }

    /** On disable: the recipes out, the sweep stopped. */
    public void stop() {
        unregister();
        if (sweep != null) {
            sweep.cancel();
            sweep = null;
        }
    }

    // ---- recipes -----------------------------------------------------------------------------------------------------

    /** The Kitchen recipe registered under {@code key} now, or {@code null} (another's, or one left out). */
    public KitchenRecipe recipe(NamespacedKey key) {
        return key == null ? null : registered.get(key);
    }

    /** The Kitchen recipe of a server recipe, or {@code null}. */
    public KitchenRecipe recipe(Recipe r) {
        return r instanceof Keyed k ? recipe(k.getKey()) : null;
    }

    /** Whether {@code key} is one of the crops' own recipes ({@code food.farm}): theirs to check. */
    public boolean farm(NamespacedKey key) {
        return key != null && key.getNamespace().equals(namespace()) && KitchenRecipes.farmKey(key.getKey());
    }

    /** The keys registered now. */
    public List<NamespacedKey> keys() {
        return List.copyOf(registered.keySet());
    }

    private String namespace() {
        return new NamespacedKey(plugin, "x").getNamespace();
    }

    void registerRecipes() {
        unregister();
        KitchenConfig.Kitchen k = settings();
        if (!k.enabled()) {
            plugin.getLogger().info("Kitchen: off (kitchen.enabled) - no Kitchen recipes.");
            return;
        }
        int added = 0;
        List<String> skipped = new ArrayList<>();
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            if (!k.on(r.result())) {
                skipped.add(r.result());
                continue;
            }
            try {
                added += register(r);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Kitchen: the recipe for " + r.result() + " could not be added: "
                        + e.getMessage());
            }
        }
        plugin.getLogger().info("Kitchen: " + added + " recipe(s) in the recipe book"
                + (skipped.isEmpty() ? "" : " (left out: " + String.join(", ", skipped) + ")") + ".");
        selfCheck();
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            try {
                Bukkit.updateRecipes();
            } catch (Throwable ignored) {
                // an older server: players see the recipes on their next join
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                unlockFor(p);
            }
        }
    }

    private int register(KitchenRecipe r) {
        ItemStack result = KitchenItems.make(r.result(), r.amount());
        if (result == null) {
            throw new IllegalStateException("no item " + r.result());
        }
        int added = 0;
        if (r.kind() == Kind.CRAFT) {
            NamespacedKey key = new NamespacedKey(plugin, r.key(null));
            ShapelessRecipe s = new ShapelessRecipe(key, result);
            for (Part p : r.parts()) {
                s.addIngredient(choice(p));
            }
            s.setGroup(GROUP + r.result());
            s.setCategory(org.bukkit.inventory.recipe.CraftingBookCategory.MISC);
            if (Bukkit.addRecipe(s)) {
                registered.put(key, r);
                added++;
            }
            return added;
        }
        for (Station at : r.stations()) {
            NamespacedKey key = new NamespacedKey(plugin, r.key(at));
            RecipeChoice in = choice(r.input());
            CookingRecipe<?> c = switch (at) {
                case FURNACE -> new FurnaceRecipe(key, result, in, 0.35f, at.ticks);
                case SMOKER -> new SmokingRecipe(key, result, in, 0.35f, at.ticks);
                case CAMPFIRE -> new CampfireRecipe(key, result, in, 0.35f, at.ticks);
            };
            c.setGroup(GROUP + r.result());
            c.setCategory(org.bukkit.inventory.recipe.CookingBookCategory.FOOD);
            if (Bukkit.addRecipe(c)) {
                registered.put(key, r);
                added++;
            }
        }
        return added;
    }

    private static RecipeChoice choice(Part p) {
        List<Material> m = KitchenRecipes.materials(p);
        if (m.isEmpty()) {
            throw new IllegalStateException("no material for " + p);
        }
        return new RecipeChoice.MaterialChoice(m);
    }

    private void unregister() {
        for (NamespacedKey key : registered.keySet()) {
            Bukkit.removeRecipe(key);
        }
        registered.clear();
    }

    /**
     * After registering: a WARN for any Kitchen recipe another recipe would be found before (the same items making
     * something else), so a clash with vanilla's or another plugin's recipe is said once at start-up rather than found by
     * a child at a crafting table.
     */
    private void selfCheck() {
        World w = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().getFirst();
        List<String> clashes = new ArrayList<>();
        for (Map.Entry<NamespacedKey, KitchenRecipe> e : registered.entrySet()) {
            KitchenRecipe r = e.getValue();
            if (r.kind() != Kind.CRAFT || w == null) {
                continue;
            }
            ItemStack[] grid = new ItemStack[9];
            for (int i = 0; i < r.parts().size(); i++) {
                grid[i] = new ItemStack(KitchenRecipes.materials(r.parts().get(i)).getFirst());
            }
            try {
                Recipe found = Bukkit.getCraftingRecipe(grid, w);
                if (!(found instanceof Keyed k) || !k.getKey().equals(e.getKey())) {
                    clashes.add(r.result() + " (found " + (found instanceof Keyed k2 ? k2.getKey() : "nothing") + ")");
                }
            } catch (RuntimeException ignored) {
                // the check is a courtesy
            }
        }
        try {
            for (Iterator<Recipe> it = Bukkit.recipeIterator(); it.hasNext(); ) {
                Recipe other = it.next();
                if (!(other instanceof CookingRecipe<?> c) || registered.containsKey(c.getKey())) {
                    continue;
                }
                for (Map.Entry<NamespacedKey, KitchenRecipe> e : registered.entrySet()) {
                    KitchenRecipe r = e.getValue();
                    if (r.kind() != Kind.COOK || !sameStation(c, e.getKey().getKey())) {
                        continue;
                    }
                    for (Material m : KitchenRecipes.materials(r.input())) {
                        if (c.getInputChoice() != null && c.getInputChoice().test(new ItemStack(m))) {
                            clashes.add(e.getKey().getKey() + " (also " + c.getKey() + ")");
                        }
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // the check is a courtesy
        }
        if (!clashes.isEmpty()) {
            plugin.getLogger().warning("Kitchen: another recipe takes the same things as " + String.join(", ", clashes)
                    + " - the server may make that instead.");
        }
    }

    private static boolean sameStation(CookingRecipe<?> c, String keyPath) {
        return (c instanceof SmokingRecipe && keyPath.endsWith("_smoker"))
                || (c instanceof CampfireRecipe && keyPath.endsWith("_campfire"))
                || (c instanceof FurnaceRecipe && keyPath.endsWith("_furnace"));
    }

    /** Every Kitchen recipe in {@code p}'s recipe book (a known recipe is a no-op). */
    public void unlockFor(Player p) {
        if (registered.isEmpty()) {
            return;
        }
        try {
            p.discoverRecipes(new ArrayList<>(registered.keySet()));
        } catch (Throwable t) {
            plugin.getLogger().fine("Kitchen: could not unlock recipes for " + p.getName() + ": " + t.getMessage());
        }
    }

    // ---- eating --------------------------------------------------------------------------------------------------

    /** Whether {@code p} is in an HCM game (a race, a round, a visit): outside food is refused there. */
    boolean inGame(Player p) {
        GamesService games = plugin.games();
        if (games == null) {
            return false;
        }
        try {
            return games.sessions().session(p) != null;
        } catch (RuntimeException e) {
            return true; // not knowing is "no treat"
        }
    }

    /** A food with a treat: its effect, short and harmless, never in a game. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        Dish d = FoodCatalog.get(KitchenItems.idOf(event.getItem()));
        if (d == null || d.treat() == null) {
            return;
        }
        Player p = event.getPlayer();
        int seconds = KitchenRules.treatSeconds(settings(), d, inGame(p));
        if (seconds <= 0) {
            return;
        }
        PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(d.treat().effect()));
        if (type == null) {
            return;
        }
        p.addPotionEffect(new PotionEffect(type, seconds * 20, 0, false, true, true));
        try {
            p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, p.getEyeLocation().add(0, 0.3, 0), 6, 0.3, 0.2, 0.3,
                    0);
        } catch (RuntimeException ignored) {
            // cosmetic
        }
    }

    // ---- the pack's pictures -----------------------------------------------------------------------------------------

    /** Whether {@code p} is drawn HCM's pack models now. */
    public boolean draws(Player p) {
        PackModels pack = plugin.packModels();
        return pack != null && pack.drawsFor(p);
    }

    /** {@code item} (changed in place) with the look {@code p} draws, and returned. */
    public ItemStack lookFor(Player p, ItemStack item) {
        if (item != null) {
            KitchenItems.withModel(item, p != null && draws(p));
        }
        return item;
    }

    /** Everything {@code p} carries with the look their pack draws. */
    void draw(Player p) {
        if (p == null || !p.isOnline()) {
            return;
        }
        try {
            boolean on = draws(p);
            Inventory inv = p.getInventory();
            ItemStack[] all = inv.getContents();
            for (int i = 0; i < all.length; i++) {
                ItemStack it = all[i];
                if (it != null && KitchenItems.idOf(it) != null && KitchenItems.withModel(it, on)) {
                    inv.setItem(i, it);
                }
            }
        } catch (RuntimeException ignored) {
            // the items keep the look they had until the next sweep
        }
    }

    private void drawEveryone() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            draw(p);
        }
    }

    private void drawSoon(Player p) {
        Bukkit.getScheduler().runTask(plugin, () -> draw(p));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        unlockFor(p);
        draw(p);
    }

    /** Their pack loaded (the foods get their pictures) or won't (back to the plain bases): a tick later. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPack(PlayerResourcePackStatusEvent event) {
        PlayerResourcePackStatusEvent.Status s = event.getStatus();
        if (s == PlayerResourcePackStatusEvent.Status.ACCEPTED || s == PlayerResourcePackStatusEvent.Status.DOWNLOADED) {
            return; // on its way: the answer comes next
        }
        drawSoon(event.getPlayer());
    }

    /** Picked up: the look of whoever picked it up. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && KitchenItems.idOf(event.getItem().getItemStack()) != null) {
            ItemStack s = event.getItem().getItemStack();
            if (KitchenItems.withModel(s, draws(p))) {
                event.getItem().setItemStack(s);
            }
            drawSoon(p);
        }
    }

    /** On the ground, everyone sees it: the plain base. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        Item item = event.getEntity();
        ItemStack s = item.getItemStack();
        if (KitchenItems.idOf(s) != null && KitchenItems.withModel(s, false)) {
            item.setItemStack(s);
        }
    }

    /** The storage types a chest-like look-over covers (never a furnace's: its output must stack with what it makes). */
    private static final Set<InventoryType> STORAGE = Set.of(InventoryType.CHEST, InventoryType.ENDER_CHEST,
            InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.HOPPER, InventoryType.DISPENSER,
            InventoryType.DROPPER);

    /** A chest opened: what is in it gets the opener's look. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player p) || !STORAGE.contains(event.getInventory().getType())) {
            return;
        }
        try {
            boolean on = draws(p);
            Inventory inv = event.getInventory();
            ItemStack[] all = inv.getContents();
            for (int i = 0; i < all.length; i++) {
                ItemStack it = all[i];
                if (it != null && KitchenItems.idOf(it) != null && KitchenItems.withModel(it, on)) {
                    inv.setItem(i, it);
                }
            }
        } catch (RuntimeException ignored) {
            // the look is cosmetic
        }
    }
}
