package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every Kitchen recipe (0.63), and how one is matched (pure, no server).
 *
 * <p>All crafted recipes are shapeless (the parts go anywhere in the grid; four parts or fewer also fit the inventory's
 * own 2 x 2 grid). Most take only vanilla things, so most foods can be made before anyone has farmed; the crops'
 * produce goes where it makes sense (tomato in sauce and burgers, lettuce in burgers and tacos, corn in popcorn and
 * tortillas, rice in sushi and fried rice, strawberry in jam, ice cream, shortcake and smoothies, chili in tacos).
 *
 * <p><b>How a recipe is matched.</b> Each is registered with the server as a vanilla recipe whose parts are vanilla
 * materials (a Kitchen item's or produce's base), so it is in the recipe book and the server finds it. The server
 * matches by material only, so {@link #accepts} then checks every item by its {@link FoodTag} id: a tagged part needs
 * an item with exactly that id (whatever it is made of: a tomato grown when tomatoes were beetroots is a tomato), a
 * plain part needs an item with no food id at all. A plain item of a tomato's base is never a tomato, and a pizza is
 * never the plain item it is built on.
 *
 * <p>0.64.0: with the recipe book's pictures on ({@code kitchen.book_pictures}) a tagged part is registered as an exact
 * choice of the item's two looks instead of its base material ({@link KitchenRules#looks}), so the book draws the
 * tomato and the server itself already refuses a plain beetroot. The check by food id here is the same either way.
 */
public final class KitchenRecipes {

    /** Every recipe, in the order they are registered. */
    public static final List<KitchenRecipe> ALL = List.of(
            // ---- ingredients ----
            craft("dough", 3, plain(Material.WHEAT), plain(Material.WHEAT), plain(Material.WHEAT),
                    plain(Material.WATER_BUCKET)),
            craft("cheese", 4, plain(Material.MILK_BUCKET)),
            craft("noodles", 3, food("dough"), food("dough")),
            craft("tomato_sauce", 2, food("tomato"), food("tomato")),
            craft("bacon", 3, plain(Material.COOKED_PORKCHOP)),
            craft("chocolate", 3, plain(Material.COCOA_BEANS), plain(Material.SUGAR), plain(Material.MILK_BUCKET)),
            craft("cone", 3, plain(Material.WHEAT), plain(Material.SUGAR)),
            craft("tortilla", 3, food("corn"), food("corn")),
            craft("jam", 1, food("strawberry"), food("strawberry"), plain(Material.SUGAR),
                    plain(Material.GLASS_BOTTLE)),
            craft("marshmallow", 3, plain(Material.SUGAR), plain(Material.SUGAR), plain(Material.EGG)),
            cook("toasted_marshmallow", 1, food("marshmallow"), Station.CAMPFIRE),
            craft("batter", 3, plain(Material.WHEAT), plain(Material.EGG), plain(Material.MILK_BUCKET),
                    plain(Material.SUGAR)),
            craft("raw_pizza", 1, food("dough"), food("tomato_sauce"), food("cheese")),
            craft("breaded_chicken", 1, plain(Material.CHICKEN), plain(Material.WHEAT), plain(Material.EGG)),
            cook("fried_egg", 1, plain(Material.EGG), Station.FURNACE, Station.SMOKER, Station.CAMPFIRE),
            cook("toast", 1, plain(Material.BREAD), Station.FURNACE, Station.SMOKER, Station.CAMPFIRE),
            // ---- meals ----
            cook("pizza", 1, food("raw_pizza"), Station.FURNACE, Station.SMOKER),
            craft("cheeseburger", 1, plain(Material.BREAD), plain(Material.COOKED_BEEF), food("cheese"),
                    food("lettuce"), food("tomato")),
            craft("taco", 2, food("tortilla"), plain(Material.COOKED_BEEF), food("lettuce"), food("chili_pepper"),
                    food("cheese")),
            craft("spaghetti", 1, food("noodles"), food("tomato_sauce"), plain(Material.COOKED_BEEF),
                    plain(Material.BOWL)),
            craft("sushi_roll", 2, food("rice"), food("rice"), plain(Material.DRIED_KELP),
                    plain(Material.SALMON, Material.COD)),
            cook("fried_chicken", 1, food("breaded_chicken"), Station.FURNACE, Station.SMOKER),
            craft("chicken_noodle_soup", 1, plain(Material.COOKED_CHICKEN), food("noodles"), plain(Material.CARROT),
                    plain(Material.BOWL)),
            craft("grilled_cheese", 1, food("toast"), food("toast"), food("cheese")),
            craft("hot_dog", 1, plain(Material.BREAD), plain(Material.COOKED_PORKCHOP)),
            craft("fries", 3, plain(Material.BAKED_POTATO), plain(Material.BAKED_POTATO)),
            craft("mac_and_cheese", 1, food("noodles"), food("cheese"), food("cheese"), plain(Material.BOWL)),
            craft("fried_rice", 1, food("rice"), food("rice"), plain(Material.EGG), plain(Material.CARROT),
                    plain(Material.BOWL)),
            // ---- breakfast ----
            cook("pancakes", 1, food("batter"), Station.FURNACE, Station.SMOKER, Station.CAMPFIRE),
            craft("waffles", 2, food("batter"), food("batter"), plain(Material.SUGAR)),
            craft("bacon_and_eggs", 1, food("bacon"), food("bacon"), food("fried_egg"), food("fried_egg")),
            craft("cereal", 1, plain(Material.WHEAT), plain(Material.SUGAR), plain(Material.MILK_BUCKET),
                    plain(Material.BOWL)),
            craft("donut", 2, food("dough"), plain(Material.SUGAR), plain(Material.SWEET_BERRIES)),
            craft("toast_with_jam", 2, food("toast"), food("toast"), food("jam")),
            // ---- treats ----
            craft("ice_cream_cone", 2, food("cone"), food("cone"), plain(Material.SNOWBALL), plain(Material.SUGAR),
                    plain(Material.MILK_BUCKET)),
            craft("strawberry_ice_cream", 2, food("cone"), food("cone"), plain(Material.SNOWBALL),
                    food("strawberry"), plain(Material.MILK_BUCKET)),
            craft("glow_cupcake", 2, food("batter"), plain(Material.SUGAR), plain(Material.GLOW_BERRIES)),
            craft("brownie", 2, food("batter"), food("chocolate"), food("chocolate")),
            craft("strawberry_shortcake", 2, food("batter"), food("strawberry"), food("strawberry"),
                    plain(Material.SUGAR), plain(Material.MILK_BUCKET)),
            cook("popcorn", 2, food("corn"), Station.FURNACE, Station.SMOKER, Station.CAMPFIRE),
            craft("smores", 2, food("toasted_marshmallow"), food("chocolate"), plain(Material.WHEAT)),
            craft("carrot_cake", 2, food("batter"), plain(Material.CARROT), plain(Material.CARROT),
                    plain(Material.SUGAR)),
            // ---- drinks ----
            craft("chocolate_milk", 2, food("chocolate"), plain(Material.MILK_BUCKET), plain(Material.GLASS_BOTTLE),
                    plain(Material.GLASS_BOTTLE)),
            cook("hot_chocolate", 1, food("chocolate_milk"), Station.FURNACE, Station.SMOKER, Station.CAMPFIRE),
            craft("berry_lemonade", 1, plain(Material.SWEET_BERRIES), plain(Material.SWEET_BERRIES),
                    plain(Material.SUGAR), plain(Material.GLASS_BOTTLE)),
            craft("strawberry_smoothie", 1, food("strawberry"), food("strawberry"), plain(Material.SNOWBALL),
                    plain(Material.GLASS_BOTTLE)),
            craft("apple_juice", 1, plain(Material.APPLE), plain(Material.APPLE), plain(Material.GLASS_BOTTLE)),
            craft("milkshake", 1, plain(Material.MILK_BUCKET), plain(Material.SNOWBALL), plain(Material.SUGAR),
                    plain(Material.GLASS_BOTTLE)));

    private static final Map<String, KitchenRecipe> BY_KEY;

    static {
        Map<String, KitchenRecipe> m = new LinkedHashMap<>();
        for (KitchenRecipe r : ALL) {
            for (String k : r.keys()) {
                if (m.put(k, r) != null) {
                    throw new IllegalStateException("two recipes with the key " + k);
                }
            }
        }
        BY_KEY = m;
    }

    private KitchenRecipes() {
    }

    /** The recipe registered under {@code keyPath} (the key without its namespace), or {@code null}. */
    public static KitchenRecipe byKey(String keyPath) {
        return keyPath == null ? null : BY_KEY.get(keyPath);
    }

    /** Every recipe that makes {@code id}. */
    public static List<KitchenRecipe> making(String id) {
        List<KitchenRecipe> out = new ArrayList<>();
        for (KitchenRecipe r : ALL) {
            if (r.result().equals(id)) {
                out.add(r);
            }
        }
        return out;
    }

    /** The cooked recipe at {@code at} whose input is made of {@code type}, or {@code null}. */
    public static KitchenRecipe cookedFrom(Station at, Material type) {
        for (KitchenRecipe r : ALL) {
            if (r.kind() == Kind.COOK && r.stations().contains(at) && materials(r.input()).contains(type)) {
                return r;
            }
        }
        return null;
    }

    /**
     * The cooked recipe at {@code at} that takes an item of {@code type} carrying food id {@code id} (null: none), or
     * {@code null}: a Kitchen item by its id, whatever it is made of (one made on an older base is still that food),
     * a plain vanilla item by its material.
     */
    public static KitchenRecipe cooking(Station at, Material type, String id) {
        for (KitchenRecipe r : ALL) {
            if (r.kind() == Kind.COOK && r.stations().contains(at) && r.input().takes(type, id)) {
                return r;
            }
        }
        return null;
    }

    /**
     * Whether an item of {@code type} carrying food id {@code id} (null: none) is refused cooking at {@code at} (pure;
     * {@code on}: the recipe is registered there now). Not refused: what a registered Kitchen recipe there takes, and
     * any plain vanilla item that isn't the stand-in for one. Refused: a Kitchen item with no recipe there (a pizza
     * can't be cooked again, a marshmallow only toasts on a campfire), and a plain item of the material a Kitchen
     * input is registered as (the server would find that recipe for it, and the check by id would then say no).
     */
    public static boolean refusedCooking(Station at, Material type, String id,
                                         java.util.function.Predicate<KitchenRecipe> on) {
        if (at != null) {
            KitchenRecipe takes = cooking(at, type, id);
            if (takes != null && on.test(takes)) {
                return false;
            }
            if (id == null) {
                KitchenRecipe standIn = cookedFrom(at, type);
                return standIn != null && on.test(standIn);
            }
        }
        return id != null;
    }

    /**
     * Whether {@code id} is a food the Kitchen cooks (pure): the result of a recipe of kind {@link Kind#COOK} that is
     * eaten (toast, a fried egg, a pizza, hot chocolate). {@code null} and everything crafted are not.
     */
    public static boolean cooked(String id) {
        Dish d = FoodCatalog.get(id);
        if (d == null || !d.edible()) {
            return false;
        }
        for (KitchenRecipe r : ALL) {
            if (r.kind() == Kind.COOK && r.result().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether an item of {@code type} is what a cooked Kitchen food is made on today (pure): for where only the
     * material that came out of a furnace is known. A cooked food's base is a vanilla food or an item no vanilla
     * smelting makes (a music disc, an ominous bottle), so nothing vanilla smelts that isn't food is ever taken for one
     * ({@code KitchenItemsOnNewBasesTest} holds the bases to that).
     */
    public static boolean cooksInto(Material type) {
        if (type == null) {
            return false;
        }
        for (KitchenRecipe r : ALL) {
            if (r.kind() == Kind.COOK && cooked(r.result()) && baseOf(r.result()) == type) {
                return true;
            }
        }
        return false;
    }

    /** Every id some recipe takes as a part (the ingredients, and a few foods: toast, chocolate milk). */
    public static Set<String> inputs() {
        Set<String> out = new java.util.TreeSet<>();
        for (KitchenRecipe r : ALL) {
            for (Part p : r.parts()) {
                if (p.tagged()) {
                    out.add(p.food());
                }
            }
        }
        return out;
    }

    // ---- matching (pure) -----------------------------------------------------------------------------------------

    /** The base material of a Kitchen item or produce, or {@code null} for an unknown id. */
    public static Material baseOf(String id) {
        Dish d = FoodCatalog.get(id);
        if (d != null) {
            return d.base();
        }
        return Produce.base(id);
    }

    /** The vanilla materials a part is registered with: a tagged part's base, or its plain materials. */
    public static List<Material> materials(Part p) {
        if (p.tagged()) {
            Material m = baseOf(p.food());
            return m == null ? List.of() : List.of(m);
        }
        return p.plain();
    }

    /** One non-empty grid slot, as the check sees it: the item's material and its food id (null: none). */
    public record Slot(Material type, String food) {
    }

    /**
     * Whether {@code items} (the non-empty slots of a grid, or a furnace's one input) make {@code recipe}: every part
     * gets exactly one item, every item is used, and each item is its part ({@link Part#takes}: a tagged part by food id,
     * a plain part only by an item with no food id). Amounts are the server's business; one of each is used per craft.
     */
    public static boolean accepts(KitchenRecipe recipe, List<Slot> items) {
        if (recipe == null || items == null || items.size() != recipe.parts().size()) {
            return false;
        }
        return assign(recipe.parts(), items, 0, new boolean[items.size()]);
    }

    private static boolean assign(List<Part> parts, List<Slot> items, int i, boolean[] used) {
        if (i == parts.size()) {
            return true;
        }
        Part p = parts.get(i);
        for (int j = 0; j < items.size(); j++) {
            Slot s = items.get(j);
            if (!used[j] && s != null && p.takes(s.type(), s.food())) {
                used[j] = true;
                if (assign(parts, items, i + 1, used)) {
                    return true;
                }
                used[j] = false;
            }
        }
        return false;
    }

    /**
     * Whether a recipe that is not the Kitchen's (vanilla's or another plugin's) may use these items: never when one
     * carries a food id. A tomato is never crafted into a golden apple, nor cheese into a honeycomb block. The crops'
     * own recipes ({@link #farmKey}) are theirs to check.
     */
    public static boolean foreignAllowed(List<Slot> items) {
        for (Slot s : items) {
            if (s != null && s.food() != null) {
                return false;
            }
        }
        return true;
    }

    /** The crops' recipes ({@code food.farm}): keys in HCM's namespace starting {@code farm_}. */
    public static boolean farmKey(String keyPath) {
        return keyPath != null && keyPath.startsWith("farm_");
    }

    // ---- builders ------------------------------------------------------------------------------------------------

    private static Part food(String id) {
        return Part.food(id);
    }

    private static Part plain(Material... m) {
        return Part.plain(m);
    }

    private static KitchenRecipe craft(String result, int amount, Part... parts) {
        return new KitchenRecipe(result, amount, Kind.CRAFT, Set.of(), Arrays.asList(parts));
    }

    private static KitchenRecipe cook(String result, int amount, Part in, Station... at) {
        return new KitchenRecipe(result, amount, Kind.COOK, EnumSet.copyOf(Arrays.asList(at)), List.of(in));
    }
}
