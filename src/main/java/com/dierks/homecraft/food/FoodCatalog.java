package com.dierks.homecraft.food;

import com.dierks.homecraft.food.Dish.Group;
import com.dierks.homecraft.food.Dish.Style;
import com.dierks.homecraft.food.Dish.Treat;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Kitchen's catalog (0.63, the owner: "I think we need to add a bunch of food to minecraft - These foods are getting
 * pretty boring"): 33 foods in four groups (meals, breakfast, treats and drinks) and the ingredients they are cooked
 * from. Every recipe is in {@link KitchenRecipes}; the crops' produce (tomato, lettuce, corn, rice, strawberry, chili
 * pepper) is grown by {@code food.farm} and is not listed here.
 *
 * <p><b>The numbers.</b> A big meal beats a vanilla steak a little (8 hunger, 12.8 saturation): 9-10 and 12-14. A
 * snack gives 2-4 and is quick to eat (0.6-0.8 s against vanilla's 1.6 s). A drink takes vanilla's 1.6 s.
 *
 * <p><b>The bases</b> (the vanilla item underneath: what a player without HCM's pack sees). The owner, of JEI: "since
 * we use a honey jar for the jam, all the recipes that show the honey jar also show you can use the jam." JEI matches
 * every variant of an item against a vanilla recipe that names the item, and lists a composting or fuel entry for
 * each item in its list by what the item is made of, so a base has to be an item vanilla does nothing with: no recipe
 * of any kind takes it, it is no fuel, compost, brewing ingredient or bottle, anvil material or enchantable item, no
 * villager buys or picks it up, it places no block and has no right-click of its own. {@code VanillaUsesTest} holds
 * every base to that, against a list read from the real 26.2 server. Few vanilla items are left, and fewer look like
 * food:
 * <ul>
 *   <li>a meat dish is cooked beef, chicken or mutton (a wolf looks up at it, no more: {@link KitchenGuard} refuses the
 *       feeding), a bowl is a stew or a soup, a drink an ominous bottle (a bottle that brews nothing; its omen is
 *       taken off, {@link Bases#inert});</li>
 *   <li>every other food is a poisonous potato, the one vanilla food nothing else wants (its poison is replaced with
 *       the food's own eating);</li>
 *   <li>an ingredient is a music disc or a banner pattern with what they do taken off (they play nothing and print
 *       nothing), the tomato sauce and the batter a soup and a stew. Each ingredient and each crop has its own.</li>
 * </ul>
 * An ingredient's base is never a vanilla item the Kitchen's recipes also take plain, and no two ingredients share one
 * (pinned by {@code FoodCatalogTest}), so the server's material match never mixes them up where the recipes are
 * registered by material. Every player on the owner's server has the pack and sees the food's own picture; the base
 * only shows to a player without it.
 *
 * <p><b>Changing a base</b> is safe for the items players already hold: an item is recognised by its food id alone,
 * and {@link KitchenItems#settled} makes it the item of the day, material and all, wherever the look-over reaches it.
 *
 * <p>Pure: no server. Append new foods at the end of their group.
 */
public final class FoodCatalog {

    private static final float SNACK = 0.8f;
    private static final float MEAL = 1.6f;
    private static final float DRINK = 1.6f;

    /**
     * What a food is built on when no vanilla food that looks like it is free: the poisonous potato. Nothing in vanilla
     * takes one (no recipe, no composter, no villager, no animal).
     */
    static final Material PLAIN = Material.POISONOUS_POTATO;
    /** What every drink is built on: a bottle no brewing stand takes. */
    static final Material BOTTLE = Material.OMINOUS_BOTTLE;

    /** Every dish, in the order {@code /hcm food list} shows them. */
    public static final List<Dish> ALL = List.of(
            // ---- meals ----
            eat("pizza", "Pizza", Group.MEAL, PLAIN, 9, 13.0f, MEAL, null, null),
            eat("cheeseburger", "Cheeseburger", Group.MEAL, Material.COOKED_BEEF, 10, 14.0f, 1.8f, null, null),
            eat("taco", "Taco", Group.MEAL, PLAIN, 7, 9.0f, 1.2f, new Treat("fire_resistance", 30), "&7Spicy!"),
            bowl("spaghetti", "Spaghetti", Group.MEAL, Material.BEETROOT_SOUP, 10, 13.5f, 1.8f, null, null),
            eat("sushi_roll", "Sushi Roll", Group.MEAL, PLAIN, 5, 7.0f, 1.0f,
                    new Treat("water_breathing", 60), "&7Breathe underwater!"),
            eat("fried_chicken", "Fried Chicken", Group.MEAL, Material.COOKED_CHICKEN, 9, 13.0f, MEAL, null, null),
            bowl("chicken_noodle_soup", "Chicken Noodle Soup", Group.MEAL, Material.MUSHROOM_STEW, 9, 12.0f, MEAL,
                    new Treat("absorption", 30), "&7Cozy!"),
            eat("grilled_cheese", "Grilled Cheese", Group.MEAL, PLAIN, 8, 10.0f, 1.4f, null, null),
            eat("hot_dog", "Hot Dog", Group.MEAL, Material.COOKED_MUTTON, 9, 12.0f, 1.4f, null, null),
            eat("fries", "Fries", Group.MEAL, PLAIN, 4, 4.0f, SNACK, null, null),
            bowl("mac_and_cheese", "Mac and Cheese", Group.MEAL, Material.RABBIT_STEW, 9, 12.0f, MEAL, null, null),
            bowl("fried_rice", "Fried Rice", Group.MEAL, Material.MUSHROOM_STEW, 9, 12.0f, MEAL, null, null),
            // ---- breakfast ----
            eat("pancakes", "Pancakes", Group.BREAKFAST, PLAIN, 7, 8.4f, 1.2f, null, null),
            eat("waffles", "Waffles", Group.BREAKFAST, PLAIN, 7, 8.4f, 1.2f, null, null),
            eat("bacon_and_eggs", "Bacon and Eggs", Group.BREAKFAST, Material.COOKED_MUTTON, 10, 14.0f, MEAL,
                    null, null),
            bowl("cereal", "Cereal", Group.BREAKFAST, Material.MUSHROOM_STEW, 7, 8.0f, 1.2f, new Treat("haste", 30),
                    "&7Dig faster!"),
            eat("donut", "Donut", Group.BREAKFAST, PLAIN, 4, 3.0f, SNACK, null, null),
            eat("toast_with_jam", "Toast with Jam", Group.BREAKFAST, PLAIN, 6, 7.2f, 1.0f, null, null),
            eat("toast", "Toast", Group.BREAKFAST, Material.MUSIC_DISC_11, 4, 4.8f, SNACK, null, null),
            // ---- treats ----
            eat("ice_cream_cone", "Ice Cream Cone", Group.TREAT, PLAIN, 4, 2.4f, SNACK, null, null),
            eat("strawberry_ice_cream", "Strawberry Ice Cream", Group.TREAT, PLAIN, 4, 2.4f, SNACK,
                    null, null),
            eat("glow_cupcake", "Glow Cupcake", Group.TREAT, PLAIN, 3, 2.0f, SNACK, new Treat("glowing", 30),
                    "&7Glow!"),
            eat("brownie", "Brownie", Group.TREAT, PLAIN, 4, 3.0f, SNACK, null, null),
            eat("strawberry_shortcake", "Strawberry Shortcake", Group.TREAT, PLAIN, 6, 6.0f, 1.2f, null,
                    null),
            eat("popcorn", "Popcorn", Group.TREAT, PLAIN, 3, 1.8f, SNACK,
                    new Treat("jump_boost", 20), "&7Boing!"),
            eat("smores", "S'mores", Group.TREAT, PLAIN, 4, 3.2f, SNACK, null, null),
            eat("carrot_cake", "Carrot Cake", Group.TREAT, PLAIN, 5, 5.0f, 1.0f,
                    new Treat("night_vision", 60), "&7See in the dark!"),
            // ---- drinks ----
            drink("hot_chocolate", "Hot Chocolate", 0x6B3A1E, 4, 4.8f, new Treat("regeneration", 10), "&7Warm!"),
            drink("berry_lemonade", "Berry Lemonade", 0xF06292, 3, 2.4f, new Treat("dolphins_grace", 30),
                    "&7Swim fast!"),
            drink("strawberry_smoothie", "Strawberry Smoothie", 0xFF5C7A, 5, 6.0f, new Treat("speed", 30), "&7Zoom!"),
            drink("apple_juice", "Apple Juice", 0xF2B233, 4, 4.8f, null, null),
            drink("chocolate_milk", "Chocolate Milk", 0xA0673E, 4, 3.6f, null, null),
            drink("milkshake", "Milkshake", 0xF8E8D8, 5, 5.0f, null, null),
            // ---- ingredients (cooked with, a few eaten as snacks) ----
            part("dough", "Dough", Material.BORDURE_INDENTED_BANNER_PATTERN),
            part("cheese", "Cheese", Material.MUSIC_DISC_BOUNCE),
            part("noodles", "Noodles", Material.MUSIC_DISC_WARD),
            part("tomato_sauce", "Tomato Sauce", Material.BEETROOT_SOUP),
            eat("bacon", "Bacon", Group.INGREDIENT, Material.COOKED_MUTTON, 3, 3.6f, SNACK, null, null),
            eat("chocolate", "Chocolate", Group.INGREDIENT, Material.MUSIC_DISC_RELIC, 3, 1.8f, SNACK, null, null),
            part("cone", "Waffle Cone", Material.MUSIC_DISC_CREATOR_MUSIC_BOX),
            part("tortilla", "Tortilla", Material.FIELD_MASONED_BANNER_PATTERN),
            part("jam", "Strawberry Jam", Material.MUSIC_DISC_MALL),
            part("marshmallow", "Marshmallow", Material.MUSIC_DISC_TEARS),
            eat("toasted_marshmallow", "Toasted Marshmallow", Group.INGREDIENT, Material.MUSIC_DISC_PRECIPICE, 2,
                    1.2f, 0.6f, null, null),
            part("batter", "Batter", Material.SUSPICIOUS_STEW),
            part("raw_pizza", "Raw Pizza", Material.MUSIC_DISC_STAL),
            part("breaded_chicken", "Breaded Chicken", Material.MUSIC_DISC_5),
            eat("fried_egg", "Fried Egg", Group.INGREDIENT, Material.MUSIC_DISC_WAIT, 3, 3.6f, SNACK, null, null));

    private static final Map<String, Dish> BY_ID;

    static {
        Map<String, Dish> m = new LinkedHashMap<>();
        for (Dish d : ALL) {
            if (m.put(d.id(), d) != null) {
                throw new IllegalStateException("two dishes with the id " + d.id());
            }
        }
        BY_ID = Collections.unmodifiableMap(m);
    }

    private FoodCatalog() {
    }

    /** The dish with this id, or {@code null}. */
    public static Dish get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    /** Every dish's id, in catalog order. */
    public static List<String> ids() {
        return List.copyOf(BY_ID.keySet());
    }

    /** The dishes of one group, in catalog order. */
    public static List<Dish> of(Group group) {
        List<Dish> out = new ArrayList<>();
        for (Dish d : ALL) {
            if (d.group() == group) {
                out.add(d);
            }
        }
        return out;
    }

    /** The foods: everything but the ingredients. */
    public static List<Dish> foods() {
        List<Dish> out = new ArrayList<>();
        for (Dish d : ALL) {
            if (d.group() != Group.INGREDIENT) {
                out.add(d);
            }
        }
        return out;
    }

    /** The name's colour, by group. */
    static String colour(Group g) {
        return switch (g) {
            case MEAL -> "&6";
            case BREAKFAST -> "&e";
            case TREAT -> "&d";
            case DRINK -> "&b";
            case INGREDIENT -> "&f";
        };
    }

    // ---- builders ------------------------------------------------------------------------------------------------

    private static Dish eat(String id, String name, Group g, Material base, int nutrition, float saturation,
                            float seconds, Treat treat, String lore) {
        return new Dish(id, name, g, base, Style.EAT, nutrition, saturation, seconds, treat, -1, lore);
    }

    private static Dish bowl(String id, String name, Group g, Material base, int nutrition, float saturation,
                             float seconds, Treat treat, String lore) {
        return new Dish(id, name, g, base, Style.BOWL, nutrition, saturation, seconds, treat, -1, lore);
    }

    private static Dish drink(String id, String name, int tint, int nutrition, float saturation, Treat treat,
                              String lore) {
        return new Dish(id, name, Group.DRINK, BOTTLE, Style.DRINK, nutrition, saturation, DRINK, treat, tint,
                lore);
    }

    private static Dish part(String id, String name, Material base) {
        return new Dish(id, name, Group.INGREDIENT, base, Style.NONE, 0, 0f, 0f, null, -1, null);
    }
}
