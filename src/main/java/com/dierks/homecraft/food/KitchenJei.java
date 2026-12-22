package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * 0.64.0, the Kitchen in JEI, through CraftBridge 0.20.0's {@code CraftBridgeJei} service (the owner and his daughter
 * both run the CraftBridge client mod). CraftBridge already reads the server's recipes; this tells it the three things it
 * cannot read from them:
 * <ul>
 *   <li><b>what makes a stack a Kitchen item</b>: its food id ({@link Keys#FOOD}). A pizza is then the same item to
 *       JEI with or without the pack's model, so "show recipe" on the one in a player's hand finds the pizza's
 *       recipes;</li>
 *   <li><b>every Kitchen item</b>, for JEI's list: each dish and ingredient that is made, the six crops' produce, their
 *       six seed packets and the Cookbook, in the look the asking player's pack draws ({@link KitchenItems#look}). The
 *       crops and seeds are in no recipe, so this is the only way they get a tile;</li>
 *   <li><b>what each recipe's slots really take</b>: the batter and the chocolate, not the bone meal and the brick
 *       they are built on. Said for every Kitchen recipe, however its parts are registered (by material, as an exact
 *       item, or by food id: CraftBridge reads the first two itself and nothing from the third).</li>
 * </ul>
 * Display only: nothing here changes how a recipe matches. CraftBridge is never a compile dependency: the service is
 * reached by name ({@link #link}), as {@code pack.PackModels} reaches its pack API, and a server without CraftBridge, or
 * with one older than 0.20, is left exactly as it was (no line in the log).
 */
public final class KitchenJei {

    /** CraftBridge's plugin name and its JEI service's class. */
    static final String CRAFTBRIDGE = "CraftBridge";
    static final String API = "com.dierks.craftbridge.api.CraftBridgeJei";

    private final Plugin plugin;
    private final KitchenService kitchen;
    /** The recipe keys described now (one no longer registered has its description taken back). */
    private final Set<NamespacedKey> described = new LinkedHashSet<>();
    private boolean said;
    private boolean failed;
    /** What CraftBridge was last told ({@link #told}), so the same thing again is not sent to players again. */
    private final Told lastTold = new Told();

    KitchenJei(Plugin plugin, KitchenService kitchen) {
        this.plugin = plugin;
        this.kitchen = kitchen;
    }

    // ---- the service, by name (pure: no server) --------------------------------------------------------------------

    /**
     * CraftBridge's JEI service.
     *
     * @param api     its interface, loaded through CraftBridge's class loader
     * @param service the registered service
     */
    record Link(Class<?> api, Object service) {

        void registerIdentity(Plugin plugin, Collection<NamespacedKey> keys) throws ReflectiveOperationException {
            api.getMethod("registerIdentity", Plugin.class, Collection.class).invoke(service, plugin, keys);
        }

        void registerItems(Plugin plugin, Function<Player, ? extends Collection<ItemStack>> items)
                throws ReflectiveOperationException {
            api.getMethod("registerItems", Plugin.class, Function.class).invoke(service, plugin, items);
        }

        void describeRecipe(Plugin plugin, NamespacedKey recipe, List<? extends Collection<ItemStack>> slots)
                throws ReflectiveOperationException {
            api.getMethod("describeRecipe", Plugin.class, NamespacedKey.class, List.class).invoke(service, plugin,
                    recipe, slots);
        }

        void requestRefresh() throws ReflectiveOperationException {
            api.getMethod("requestRefresh").invoke(service);
        }
    }

    /**
     * The service, or {@code null} when there is none to use: no CraftBridge ({@code craftBridge} is null), a CraftBridge
     * without the class (older than 0.20), or the class there but no service registered.
     *
     * @param craftBridge CraftBridge's class loader, or null without CraftBridge
     * @param services    Bukkit's services by class ({@code ServicesManager#load})
     */
    static Link link(ClassLoader craftBridge, Function<Class<?>, Object> services) {
        if (craftBridge == null || services == null) {
            return null;
        }
        try {
            Class<?> api = Class.forName(API, true, craftBridge);
            Object service = services.apply(api);
            return service == null ? null : new Link(api, service);
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            return null;
        }
    }

    /**
     * Tell the service everything (pure but for the service): the identity keys, the items, each recipe's slots, and a
     * {@code null} description for each key in {@code gone} (described before, not registered now); then, when
     * {@code refresh}, ask for the list and recipes to be sent again.
     *
     * @return how many recipes were described
     */
    static int tell(Link link, Plugin plugin, Collection<NamespacedKey> identity,
                    Function<Player, ? extends Collection<ItemStack>> items,
                    Map<NamespacedKey, ? extends List<? extends Collection<ItemStack>>> recipes,
                    Collection<NamespacedKey> gone, boolean refresh) throws ReflectiveOperationException {
        link.registerIdentity(plugin, identity);
        link.registerItems(plugin, items);
        for (NamespacedKey key : gone) {
            if (!recipes.containsKey(key)) {
                link.describeRecipe(plugin, key, null);
            }
        }
        int n = 0;
        for (Map.Entry<NamespacedKey, ? extends List<? extends Collection<ItemStack>>> e : recipes.entrySet()) {
            link.describeRecipe(plugin, e.getKey(), e.getValue());
            n++;
        }
        if (refresh) {
            link.requestRefresh();
        }
        return n;
    }

    /** Every id in JEI's list (pure): the dishes that are made, the produce, the seed packets and the Cookbook. */
    static List<String> listed(java.util.function.Predicate<String> on) {
        List<String> out = new ArrayList<>();
        for (Dish d : FoodCatalog.ALL) {
            if (on == null || on.test(d.id())) {
                out.add(d.id());
            }
        }
        out.addAll(FoodTag.PRODUCE);
        for (String produce : FoodTag.PRODUCE) {
            out.add(FoodTag.seedsOf(produce));
        }
        out.add(CookbookItem.ID);
        return out;
    }

    // ---- the server ------------------------------------------------------------------------------------------------

    /**
     * After the Kitchen's recipes were registered (on enable, on {@code /hcm reload}): tell CraftBridge.
     *
     * @param playersOnline  someone is on to be sent the list and the recipes again
     * @param recipesChanged the ledger put a Kitchen recipe on the server or took one off just now
     */
    void sync(Map<NamespacedKey, KitchenRecipe> registered, boolean playersOnline, boolean recipesChanged) {
        if (failed) {
            return;
        }
        Plugin cb = Bukkit.getPluginManager().getPlugin(CRAFTBRIDGE);
        Link link = cb == null || !cb.isEnabled() ? null
                : link(cb.getClass().getClassLoader(), api -> Bukkit.getServicesManager().load(api));
        if (link == null) {
            return; // no CraftBridge, or one before 0.20: nothing to tell
        }
        try {
            Map<NamespacedKey, List<List<ItemStack>>> recipes = new LinkedHashMap<>();
            for (Map.Entry<NamespacedKey, KitchenRecipe> e : registered.entrySet()) {
                recipes.put(e.getKey(), slots(e.getValue()));
            }
            Set<NamespacedKey> gone = new LinkedHashSet<>(described);
            int n = tell(link, plugin, List.of(Keys.FOOD), this::itemsFor, recipes, gone,
                    lastTold.resend(playersOnline, recipesChanged, told(recipes)));
            described.clear();
            described.addAll(recipes.keySet());
            if (!said) {
                said = true;
                plugin.getLogger().info("Kitchen: JEI (through CraftBridge's client mod) lists the Kitchen's "
                        + listed(id -> kitchen.settings().on(id)).size() + " foods, ingredients, crops and seeds, and"
                        + " shows the real ingredients of its " + n + " recipes.");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            plugin.getLogger().log(Level.WARNING, "Kitchen: couldn't tell CraftBridge about the Kitchen's items for JEI"
                    + " - JEI shows them as it did before (" + e + ")");
        }
    }

    /**
     * What CraftBridge was told last, and with it whether players are sent JEI's list and recipes again (pure).
     *
     * <p>They are when someone is online and either
     * <ul>
     *   <li>what CraftBridge is told differs from last time (a food left out, another look for an item), or</li>
     *   <li>a Kitchen recipe itself went on or off the server. What is told does not show that: the described slots
     *       and the list are word for word the same with and without {@code kitchen.book_pictures}. CraftBridge
     *       builds each player's exact recipes from the server's recipes, and 0.20.1 sends them again only when
     *       asked here (a later one also notices by itself, and sends once for both).</li>
     * </ul>
     * A {@code /hcm reload} that changes nothing about the Kitchen is neither, and nobody is sent anything: it used to
     * send every player the same list again, and JEI on the client starts over at each one.
     *
     * <p>The second case is the safe side, not a difference a player sees today. Measured with CraftBridge 0.20.1 and
     * a client whose pack loaded: what it is sent for the Kitchen is byte for byte the same with the pictures on and
     * off, because CraftBridge draws a recipe's result as that player's own tile. The asking costs one catalog per
     * linked player, which the mod compares with what JEI has and then leaves JEI alone.
     */
    static final class Told {

        private Object last;

        /** Whether to ask for the resend now; {@code now} is remembered as what was told. */
        boolean resend(boolean playersOnline, boolean recipesChanged, Object now) {
            boolean differs = !java.util.Objects.equals(last, now);
            last = now;
            return playersOnline && (recipesChanged || differs);
        }
    }

    /** What CraftBridge is told now, to compare with last time: every recipe's slots, and the list both ways it is drawn. */
    private Object told(Map<NamespacedKey, List<List<ItemStack>>> recipes) {
        List<Object> out = new ArrayList<>();
        for (Map.Entry<NamespacedKey, List<List<ItemStack>>> e : recipes.entrySet()) {
            List<Object> slots = new ArrayList<>();
            for (List<ItemStack> slot : e.getValue()) {
                slots.add(prints(slot));
            }
            out.add(List.of(e.getKey(), slots));
        }
        out.add(prints(items(false)));
        out.add(prints(items(true)));
        return out;
    }

    private static List<Object> prints(Collection<ItemStack> items) {
        List<Object> out = new ArrayList<>();
        for (ItemStack it : items) {
            out.add(com.dierks.homecraft.crafting.BukkitRecipes.print(it));
        }
        return out;
    }

    /** Every Kitchen item as {@code p} sees it: drawn by the pack for a player whose pack loaded, plain otherwise. */
    Collection<ItemStack> itemsFor(Player p) {
        return items(p != null && kitchen.draws(p));
    }

    private List<ItemStack> items(boolean draws) {
        List<ItemStack> out = new ArrayList<>();
        for (String id : listed(id -> kitchen.settings().on(id))) {
            ItemStack item = KitchenItems.look(id, 1, draws);
            if (item != null) {
                out.add(item);
            }
        }
        return out;
    }

    /** What a recipe's slots really take, in its parts' order: a Kitchen item as itself, a plain part as its items. */
    static List<List<ItemStack>> slots(KitchenRecipe r) {
        List<List<ItemStack>> out = new ArrayList<>();
        for (Part p : r.parts()) {
            List<ItemStack> slot = new ArrayList<>();
            if (p.tagged()) {
                ItemStack item = KitchenItems.make(p.food(), 1);
                if (item != null) {
                    slot.add(item);
                }
            } else {
                for (Material m : p.plain()) {
                    slot.add(new ItemStack(m));
                }
            }
            out.add(slot);
        }
        return out;
    }
}
