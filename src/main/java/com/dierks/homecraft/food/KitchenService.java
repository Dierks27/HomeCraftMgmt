package com.dierks.homecraft.food;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.config.KitchenConfig;
import com.dierks.homecraft.crafting.BukkitRecipes;
import com.dierks.homecraft.crafting.RecipeLedger;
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
 * its own button rather than one button cycling through them all. On {@code /hcm reload} only the ones that changed are
 * registered again ({@code crafting.RecipeLedger}), and all are unlocked for every player on join (as
 * {@code RecipeManager}'s blocks are).
 *
 * <p><b>0.64.0, pictures in the recipe book and JEI</b> ({@code kitchen.book_pictures}, while HCM's models are in the
 * pack: {@link #pictured}). The owner looked for the foods in JEI and found cookies, bread and pumpkin pies: CraftBridge
 * builds JEI's list from every recipe's result, and a result had no model. Now a recipe's result is the food's drawn
 * look ({@link KitchenItems#look}: {@code hcm:<id>}), and each Kitchen ingredient it takes is registered as an exact
 * choice that shows the drawn item and takes the Kitchen's own item in either look ({@link #choice}: by food id where
 * Paper can, else an exact choice of the two looks), so the book's ingredient slots show the tomato and the cheese. The
 * server then finds a recipe only for the Kitchen's own items (a plain beetroot is no longer even a candidate);
 * {@link KitchenGuard} still checks every item by its food id. Off, or without the pack, the recipes are registered as
 * before: plain results, ingredients by their base material.
 *
 * <p><b>0.64.0, the Cookbook</b> ({@link CookbookItem}): its recipe is registered and unlocked with the Kitchen's.
 * <b>JEI</b> ({@link KitchenJei}): after each registration CraftBridge's client mod is told the Kitchen's items and what
 * each recipe really takes.
 *
 * <p><b>The pack.</b> The model ({@code hcm:<id>}) is on an item only while its holder draws HCM's pack
 * ({@link PackModels#drawsFor}): on join, when the pack's status changes, on pickup, on a crafted result, when a chest is
 * opened, and every two seconds for anything else (a furnace's output taken, a trade). An item on the ground or in a
 * furnace has none: whoever looks sees the plain base, never a missing model. (0.64.0: with the recipe book's pictures
 * on, a furnace's output is the recipe's own result, drawn; it has to be, or the furnace would stop after one.)
 * 0.64.0: the look-over settles each item on the one exact item of its id ({@link KitchenItems#settled}).
 *
 * <p><b>An item made on an older base</b> (the bases changed so that no vanilla recipe names one, {@link Bases}) is
 * the same food by its id: the recipes that match by food id take it as it is, {@link KitchenGuard} lets it craft and
 * cook, and it becomes the item of the day, material and all, where the look-over reaches it: a player's inventory
 * (every two seconds, on join, on pickup), a chest, barrel, shulker box, hopper, dropper, dispenser or crafter when it
 * is opened, a furnace's input and output when it is opened, and anything that lands on the ground. What nobody has
 * touched yet (a hopper line, an item frame, a shulker box inside a chest) keeps its old base until somebody does.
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
    /** 0.64.0: whether the recipes registered now carry the pack's pictures ({@link KitchenRules#bookPictures}). */
    private boolean pictured;
    /** This owner's name in the plugin's {@code crafting.RecipeLedger}. */
    static final String OWNER = "kitchen";
    /** While {@link #registerRecipes} builds them: each recipe wanted on the server, and whose it is. */
    private Map<NamespacedKey, RecipeLedger.Want<Recipe>> wanted = new LinkedHashMap<>();
    private Map<NamespacedKey, KitchenRecipe> wantedOf = new LinkedHashMap<>();

    /** 0.64.0: the Kitchen in JEI, through CraftBridge's client mod. */
    private final KitchenJei jei;

    public KitchenService(HomeCraftManagement plugin) {
        this.plugin = plugin;
        this.jei = new KitchenJei(plugin, this);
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
        plugin.recipes().release(OWNER);
        registered.clear();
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

    /** 0.64.0: whether the recipes registered now carry the pack's pictures. */
    public boolean pictured() {
        return pictured;
    }

    /** Whether HCM's models are in the pack now. */
    private boolean packActive() {
        PackModels pack = plugin.packModels();
        return pack != null && pack.active();
    }

    /**
     * The recipes under the settings of the day. After 0.65.1 they go through the plugin's {@code RecipeLedger}: each
     * is built, with a print of what it is made of, and only one that is new, changed or gone touches the server (a
     * reload that changes nothing sends players nothing). {@link #recipesSet} hears what became of them: at once, or
     * at the end of the reload's batch.
     */
    void registerRecipes() {
        KitchenConfig.Kitchen k = settings();
        pictured = KitchenRules.bookPictures(k, packActive());
        wanted = new LinkedHashMap<>();
        wantedOf = new LinkedHashMap<>();
        byFoodId = 0;
        byExactLook = 0;
        List<String> skipped = new ArrayList<>();
        if (!k.enabled()) {
            plugin.getLogger().info("Kitchen: off (kitchen.enabled) - no Kitchen recipes.");
        } else {
            int added = 0;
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
            try {
                added += register(CookbookItem.RECIPE); // 0.64.0: the Cookbook you hold
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Kitchen: the Cookbook's recipe could not be added: " + e.getMessage());
            }
        }
        Map<NamespacedKey, KitchenRecipe> of = wantedOf;
        boolean on = k.enabled();
        int exact = byExactLook;
        plugin.recipes().sync(OWNER, wanted, done -> recipesSet(done, of, skipped, on, exact));
    }

    /** The ledger has put the recipes on the server (or left them): what is registered now, and who is told. */
    private void recipesSet(RecipeLedger.Outcome done, Map<NamespacedKey, KitchenRecipe> of, List<String> skipped,
                            boolean on, int exact) {
        registered.clear();
        for (NamespacedKey key : done.held()) {
            KitchenRecipe r = of.get(key);
            if (r != null) {
                registered.put(key, r);
            }
        }
        for (Map.Entry<NamespacedKey, String> no : done.failed().entrySet()) {
            plugin.getLogger().warning("Kitchen: the recipe " + no.getKey().getKey() + " could not be added: "
                    + no.getValue());
        }
        if (on) {
            plugin.getLogger().info("Kitchen: " + registered.size() + " recipe(s) in the recipe book"
                    + (pictured ? ", with their pictures" + (exact > 0 ? " (Kitchen ingredients are matched as"
                    + " exact items: this Paper build has no predicateChoice, a later 26.2 build matches them by food id)"
                    : "") : "")
                    + (skipped.isEmpty() ? "" : " (left out: " + String.join(", ", skipped) + ")") + ".");
        }
        if (done.changed()) {
            selfCheck();
        }
        // 0.64.0: JEI's list and its recipes' real parts; sent to players again when either or the recipes changed
        jei.sync(registered, !Bukkit.getOnlinePlayers().isEmpty(), done.changed());
        if (done.changed()) {
            // the server sent the changed recipes to everyone itself; what is new is unlocked in their books
            for (Player p : Bukkit.getOnlinePlayers()) {
                unlockFor(p);
            }
        }
    }

    /** {@code r}'s recipes (one, or one for each station) into {@link #wanted}; how many. */
    private int register(KitchenRecipe r) {
        ItemStack result = KitchenItems.look(r.result(), r.amount(), pictured);
        if (result == null) {
            throw new IllegalStateException("no item " + r.result());
        }
        int added = 0;
        if (r.kind() == Kind.CRAFT) {
            NamespacedKey key = new NamespacedKey(plugin, r.key(null));
            ShapelessRecipe s = new ShapelessRecipe(key, result);
            List<Object> print = print(r, "craft", result);
            for (Part p : r.parts()) {
                s.addIngredient(choice(p, print));
            }
            s.setGroup(GROUP + r.result());
            s.setCategory(org.bukkit.inventory.recipe.CraftingBookCategory.MISC);
            want(key, print, s, r);
            return 1;
        }
        for (Station at : r.stations()) {
            NamespacedKey key = new NamespacedKey(plugin, r.key(at));
            List<Object> print = print(r, at, result);
            RecipeChoice in = choice(r.input(), print);
            CookingRecipe<?> c = switch (at) {
                case FURNACE -> new FurnaceRecipe(key, result, in, 0.35f, at.ticks);
                case SMOKER -> new SmokingRecipe(key, result, in, 0.35f, at.ticks);
                case CAMPFIRE -> new CampfireRecipe(key, result, in, 0.35f, at.ticks);
            };
            c.setGroup(GROUP + r.result());
            c.setCategory(org.bukkit.inventory.recipe.CookingBookCategory.FOOD);
            want(key, print, c, r);
            added++;
        }
        return added;
    }

    private void want(NamespacedKey key, List<Object> print, Recipe recipe, KitchenRecipe of) {
        wanted.put(key, new RecipeLedger.Want<>(List.copyOf(print), recipe));
        wantedOf.put(key, of);
    }

    /**
     * The start of a recipe's print for the ledger: the recipe, where it is made, whether it carries pictures and how
     * its parts are matched, the time it takes, and its result. {@link #choice} adds what each part is registered as.
     * A recipe is put on the server again only when one of these differs from what is there.
     */
    private List<Object> print(KitchenRecipe r, Object where, ItemStack result) {
        List<Object> print = new ArrayList<>();
        print.add(r);
        print.add(where);
        print.add(pictured);
        print.add(matchesByFoodId());
        print.add(where instanceof Station at ? at.ticks : 0);
        print.add(BukkitRecipes.print(result));
        return print;
    }

    /**
     * What a part is registered as. A plain part, and every part while the recipes carry no pictures: its materials. A
     * Kitchen item or produce with the pictures on, so the recipe book shows its picture:
     * <ul>
     *   <li>where this Paper build has it ({@link #BY_ID}: {@code RecipeChoice.predicateChoice}, 26.2's later builds), a
     *       choice that matches by the item's food id and shows the drawn item. Any copy of the food is taken, whatever
     *       its look, and the book shows one steady picture;</li>
     *   <li>otherwise an exact choice of its two looks ({@link KitchenRules#looks}), the drawn one first: the server
     *       takes whichever look the item in the grid has, and the book's slot alternates between the two.</li>
     * </ul>
     * Whatever goes wrong building either leaves the part registered by its materials, as before 0.64.0.
     */
    private RecipeChoice choice(Part p, List<Object> print) {
        List<Material> m = KitchenRecipes.materials(p);
        if (m.isEmpty()) {
            throw new IllegalStateException("no material for " + p);
        }
        List<Boolean> looks = KitchenRules.looks(p, pictured);
        if (!looks.isEmpty()) {
            try {
                List<ItemStack> exact = new ArrayList<>();
                for (boolean on : looks) {
                    ItemStack it = KitchenItems.look(p.food(), 1, on);
                    if (it != null) {
                        exact.add(it);
                    }
                }
                if (exact.size() == looks.size()) {
                    RecipeChoice byId = byId(p.food(), exact.getFirst());
                    List<Object> looked = new ArrayList<>();
                    for (ItemStack it : exact) {
                        looked.add(BukkitRecipes.print(it));
                    }
                    if (byId != null) {
                        byFoodId++;
                        print.add(List.of("by food id", p.food(), looked));
                        return byId;
                    }
                    RecipeChoice either = new RecipeChoice.ExactChoice(exact);
                    byExactLook++;
                    print.add(List.of("exact", looked));
                    return either;
                }
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().fine("Kitchen: " + p + " is registered by its material: " + e);
            }
        }
        print.add(List.of("material", List.copyOf(m)));
        return new RecipeChoice.MaterialChoice(m);
    }

    /** How many parts the recipes registered now match by food id, and how many as an exact item of either look. */
    private int byFoodId;
    private int byExactLook;

    /**
     * Paper's {@code RecipeChoice#predicateChoice} (a predicate and the item to show), or {@code null} on a build without it. Found by
     * name: HCM compiles against 26.2 build 107, which hasn't got it; a server on a later build has.
     */
    private static final java.lang.invoke.MethodHandle BY_ID = findPredicateChoice();

    private static java.lang.invoke.MethodHandle findPredicateChoice() {
        try {
            return java.lang.invoke.MethodHandles.publicLookup().findStatic(RecipeChoice.class, "predicateChoice",
                    java.lang.invoke.MethodType.methodType(
                            Class.forName("org.bukkit.inventory.RecipeChoice$PredicateChoice"),
                            java.util.function.Predicate.class, ItemStack.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Whether this server's Paper build can match a recipe's part by food id and still show its picture. */
    static boolean matchesByFoodId() {
        return BY_ID != null;
    }

    /** A choice that takes any item carrying food id {@code id} and shows {@code drawn}, or {@code null}. */
    private static RecipeChoice byId(String id, ItemStack drawn) {
        if (BY_ID == null) {
            return null;
        }
        try {
            java.util.function.Predicate<ItemStack> is = stack -> id.equals(KitchenItems.idOf(stack));
            return (RecipeChoice) BY_ID.invoke(is, drawn.clone());
        } catch (Throwable t) {
            return null; // the exact choice instead
        }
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
                Part part = r.parts().get(i);
                // 0.64.0: a Kitchen part as the item itself (plain), which an exact choice takes and a material one too
                ItemStack own = part.tagged() ? KitchenItems.make(part.food(), 1) : null;
                grid[i] = own != null ? own : new ItemStack(KitchenRecipes.materials(part).getFirst());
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

    /**
     * Everything {@code p} carries with the look their pack draws. 0.64.0: each settled on the one exact item of its id
     * in that look ({@link KitchenItems#settled}), so what a player holds is what the recipes take and JEI knows.
     */
    void draw(Player p) {
        if (p == null || !p.isOnline()) {
            return;
        }
        try {
            settle(p.getInventory(), draws(p));
        } catch (RuntimeException ignored) {
            // the items keep the look they had until the next sweep
        }
    }

    /** Every Kitchen item in {@code inv} settled on its look ({@code on}: drawn). */
    private static void settle(Inventory inv, boolean on) {
        ItemStack[] all = inv.getContents();
        for (int i = 0; i < all.length; i++) {
            ItemStack it = all[i];
            if (it == null || it.getType().isAir()) {
                continue;
            }
            ItemStack fixed = KitchenItems.settled(it, on);
            if (fixed != null) {
                inv.setItem(i, fixed);
            }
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

    /**
     * Picked up: the look of whoever picked it up, and the item of the day ({@link KitchenItems#settled}): one that lay
     * there since an older version, on another base, joins the stack they already carry instead of taking a slot of its
     * own.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && KitchenItems.idOf(event.getItem().getItemStack()) != null) {
            ItemStack fixed = KitchenItems.settled(event.getItem().getItemStack(), draws(p));
            if (fixed != null) {
                event.getItem().setItemStack(fixed);
            }
            drawSoon(p);
        }
    }

    /**
     * On the ground, everyone sees the same item. 0.64.2: with the recipes' pictures on ({@link #pictured}) that is the
     * drawn look, as a recipe's result is; the owner broke ripe lettuce and saw "a vine of some sort" (the big dripleaf
     * it is made on) until they picked it up. With the pictures off it is the plain base, as before, so a player
     * without the pack never sees a missing model on the ground.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        Item item = event.getEntity();
        ItemStack s = item.getItemStack();
        if (KitchenItems.idOf(s) == null) {
            return;
        }
        // settled, not only its model: one made on an older base (spilled from a broken chest, thrown out of a pocket
        // the look-over hasn't reached) lands as the item of the day, as many as it was
        ItemStack fixed = KitchenItems.settled(s, pictured);
        if (fixed != null) {
            item.setItemStack(fixed);
        }
    }

    /** The storage types a chest-like look-over covers (never a furnace's: its output must stack with what it makes). */
    private static final Set<InventoryType> STORAGE = Set.of(InventoryType.CHEST, InventoryType.ENDER_CHEST,
            InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.HOPPER, InventoryType.DISPENSER,
            InventoryType.DROPPER, InventoryType.CRAFTER);

    /**
     * A chest opened: what is in it gets the opener's look. Only a real container's: one of HCM's own screens (a
     * {@code gui.Menu}, itself a chest-shaped inventory) draws its tiles fresh each time, and a tile is a picture of an
     * item with lines of its own under it (a Marketplace listing's price and seller) that settling would wipe.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player p) || !STORAGE.contains(event.getInventory().getType())) {
            return;
        }
        if (event.getInventory().getHolder(false) instanceof com.dierks.homecraft.gui.Menu) {
            return; // our own screens: never a container of real items
        }
        try {
            settle(event.getInventory(), draws(p));
        } catch (RuntimeException ignored) {
            // the look is cosmetic
        }
    }

    /** The cookers whose output slot holds what a recipe made. */
    private static final Set<InventoryType> COOKERS = Set.of(InventoryType.FURNACE, InventoryType.SMOKER,
            InventoryType.BLAST_FURNACE);

    /**
     * 0.64.0, a furnace or smoker opened: what is in its output gets the look the recipes make now (drawn with the
     * book's pictures on, plain without). A furnace only cooks on while its output is exactly its recipe's result, so a
     * pizza cooked before the pictures were switched on (or off), or before pizzas changed their base, would hold it
     * up until somebody took it out.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpenCooker(InventoryOpenEvent event) {
        if (!COOKERS.contains(event.getInventory().getType())
                || !(event.getInventory() instanceof org.bukkit.inventory.FurnaceInventory furnace)) {
            return;
        }
        try {
            ItemStack out = furnace.getResult();
            ItemStack fixed = out == null || out.getType().isAir() ? null : KitchenItems.settled(out, pictured);
            if (fixed != null) {
                furnace.setResult(fixed);
            }
            // What is waiting to cook keeps its look (changing an input starts its cooking over, so it is only
            // touched when it has to be): one made on an older base becomes the item of the day.
            ItemStack in = furnace.getSmelting();
            ItemStack inFixed = in == null || in.getType().isAir() ? null : KitchenItems.settledAsItIs(in);
            if (inFixed != null) {
                furnace.setSmelting(inFixed);
            }
        } catch (RuntimeException ignored) {
            // the output stays as it is until somebody takes it
        }
    }

    /** Taken out of a furnace: the taker's look, a tick later (not the two seconds of the look-over). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onExtract(org.bukkit.event.inventory.FurnaceExtractEvent event) {
        drawSoon(event.getPlayer());
    }
}
