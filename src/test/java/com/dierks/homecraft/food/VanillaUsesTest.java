package com.dierks.homecraft.food;

import com.dierks.homecraft.food.farm.Crop;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner, of JEI: "since we use a honey jar for the jam, all the recipes that show the honey jar also show you can
 * use the jam." JEI matches every variant of an item against a vanilla recipe that names the item, and gives every item
 * in its list a composting, fuel or anvil entry by what the item is made of; its plugin API can leave none out. So a
 * Kitchen or farm item may only be built on an item vanilla does nothing with.
 *
 * <p><b>The list</b> ({@code food/vanilla-uses-26.2.tsv}) is what vanilla 26.2 does with each item, read from the real
 * Paper 26.2 server: every recipe's inputs out of the server jar's {@code data/minecraft/recipe} (item tags resolved,
 * and cross-checked against {@code Bukkit.recipeIterator()} on the running server), and from a one-off plugin on that
 * server the fuels ({@code FuelValues}), the compostables ({@code ComposterBlock.COMPOSTABLES}), what a brewing stand
 * takes ({@code PotionBrewing}, the stand's slots), the anvil's repair materials (each item's {@code repairable}
 * component), every item's class, default components and stack size; and from the jar's data again what villagers buy
 * and every item tag. The plugin and the script that make it are beside it in the test resources
 * ({@code food/vanilla-uses-tools}: {@code VanillaUsesDump.java}, {@code make_list.py}, each saying how it is run).
 * When the server moves to a new Minecraft, make the list again from that server and run this test: a base vanilla
 * has started to use fails here.
 */
class VanillaUsesTest {

    /** One thing vanilla does with an item. */
    record Use(String kind, String detail) {
        @Override
        public String toString() {
            return kind + " (" + detail + ")";
        }
    }

    static final String LIST = "/food/vanilla-uses-26.2.tsv";

    /** What JEI shows for an item by what it is made of: a base may have none of these. */
    static final Set<String> SHOWN = Set.of("recipe", "fuel", "compost", "brewing", "repair", "enchantable");
    /** What an item does by itself however it is tagged: a base may have none of these either. */
    static final Set<String> DOES = Set.of("trade", "block", "use");

    /**
     * The item tags a base may be in, and why each is harmless. Anything else (a villager's wanted items, an animal's
     * food, a piglin's loves, the dyes) is a way for the game to treat a pizza as something else.
     */
    static final Map<String, String> HARMLESS_TAGS = Map.of(
            "meat", "names no behaviour of its own (it is part of wolf_food)",
            "wolf_food", "a wolf looks up at it; KitchenGuard.onFeed refuses the feeding, and no wolf picks food up",
            "loom_patterns", "the loom's pattern slot holds it; without its component (Bases.inert) it prints nothing",
            "creeper_drop_music_discs", "a loot table's list: what a creeper drops, nothing an item does");

    /**
     * The default components of a base that do something, and what becomes of each: replaced or taken off by the item
     * builders ({@code KitchenItems.make}, {@code CropItems}), or taken off by {@link Bases#inert}.
     */
    static final Map<String, String> HANDLED_COMPONENTS = Map.of(
            "food", "KitchenItems.make / CropItems: the food's own, or taken off",
            "consumable", "KitchenItems.make / CropItems: the food's own (no effects), or taken off",
            "use_remainder", "KitchenItems.make: the bowl or the bottle, or taken off",
            "jukebox_playable", "Bases.inert",
            "provides_banner_patterns", "Bases.inert",
            "ominous_bottle_amplifier", "Bases.inert",
            "suspicious_stew_effects", "Bases.inert");

    /** What every Kitchen and farm item was built on from 0.63 to 0.65.1, by id. */
    static final Map<String, Material> OLD = old();

    private static Map<String, Material> old() {
        Map<String, Material> m = new LinkedHashMap<>();
        for (String id : List.of("pizza", "strawberry_shortcake", "carrot_cake", "raw_pizza")) {
            m.put(id, Material.PUMPKIN_PIE);
        }
        for (String id : List.of("taco", "grilled_cheese", "pancakes", "toast_with_jam")) {
            m.put(id, Material.BREAD);
        }
        for (String id : List.of("waffles", "donut", "toast", "glow_cupcake", "brownie", "smores")) {
            m.put(id, Material.COOKIE);
        }
        for (String id : List.of("hot_dog", "bacon_and_eggs")) {
            m.put(id, Material.COOKED_PORKCHOP);
        }
        for (String id : List.of("chicken_noodle_soup", "fried_rice", "cereal")) {
            m.put(id, Material.MUSHROOM_STEW);
        }
        for (String id : List.of("ice_cream_cone", "strawberry_ice_cream")) {
            m.put(id, Material.GOLDEN_CARROT);
        }
        for (String id : List.of("hot_chocolate", "berry_lemonade", "strawberry_smoothie", "apple_juice",
                "chocolate_milk", "milkshake")) {
            m.put(id, Material.POTION);
        }
        m.put("cheeseburger", Material.COOKED_BEEF);
        m.put("spaghetti", Material.BEETROOT_SOUP);
        m.put("sushi_roll", Material.DRIED_KELP);
        m.put("fried_chicken", Material.COOKED_CHICKEN);
        m.put("fries", Material.BAKED_POTATO);
        m.put("mac_and_cheese", Material.RABBIT_STEW);
        m.put("popcorn", Material.POPPED_CHORUS_FRUIT);
        m.put("dough", Material.CLAY_BALL);
        m.put("cheese", Material.HONEYCOMB);
        m.put("noodles", Material.STRING);
        m.put("tomato_sauce", Material.RED_DYE);
        m.put("bacon", Material.LEATHER);
        m.put("chocolate", Material.BRICK);
        m.put("cone", Material.BROWN_DYE);
        m.put("tortilla", Material.PAPER);
        m.put("jam", Material.HONEY_BOTTLE);
        m.put("marshmallow", Material.FEATHER);
        m.put("toasted_marshmallow", Material.MAGMA_CREAM);
        m.put("batter", Material.BONE_MEAL);
        m.put("breaded_chicken", Material.RABBIT_HIDE);
        m.put("fried_egg", Material.FIREWORK_STAR);
        m.put("tomato", Material.BEETROOT);
        m.put("lettuce", Material.BIG_DRIPLEAF);
        m.put("corn", Material.YELLOW_DYE);
        m.put("rice", Material.WHITE_DYE);
        m.put("strawberry", Material.NETHER_WART);
        m.put("chili_pepper", Material.ORANGE_DYE);
        m.put("tomato_seeds", Material.BEETROOT_SEEDS);
        m.put("lettuce_seeds", Material.WHEAT_SEEDS);
        m.put("corn_seeds", Material.PUMPKIN_SEEDS);
        m.put("rice_seeds", Material.MELON_SEEDS);
        m.put("strawberry_seeds", Material.PITCHER_POD);
        m.put("chili_pepper_seeds", Material.TORCHFLOWER_SEEDS);
        m.put(CookbookItem.ID, Material.BOOK);
        return m;
    }

    /** Every Kitchen and farm item's base today, by id: the dishes, the produce, the seed packets and the Cookbook. */
    static Map<String, Material> bases() {
        Map<String, Material> out = new LinkedHashMap<>();
        for (Dish d : FoodCatalog.ALL) {
            out.put(d.id(), d.base());
        }
        for (Crop c : Crop.values()) {
            out.put(c.id(), c.produceBase());
            out.put(c.seedsId(), c.seedsBase());
        }
        out.put(CookbookItem.ID, CookbookItem.BASE);
        return out;
    }

    /** The list, by material name. */
    static Map<String, List<Use>> uses() {
        Map<String, List<Use>> out = new TreeMap<>();
        try (InputStream in = VanillaUsesTest.class.getResourceAsStream(LIST)) {
            assertNotNull(in, LIST + " is in the test resources");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\t", 3);
                assertEquals(3, f.length, line);
                out.computeIfAbsent(f[1], k -> new ArrayList<>()).add(new Use(f[0], f[2]));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }

    private static List<Use> of(Map<String, List<Use>> uses, Material m, Set<String> kinds) {
        List<Use> out = new ArrayList<>();
        for (Use u : uses.getOrDefault(m.name(), List.of())) {
            if (kinds.contains(u.kind())) {
                out.add(u);
            }
        }
        return out;
    }

    // ---- the list itself -------------------------------------------------------------------------------------------

    @Test
    void theListIsTheRealServers() throws IOException {
        String head;
        try (InputStream in = VanillaUsesTest.class.getResourceAsStream(LIST)) {
            assertNotNull(in);
            head = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(head.contains("Minecraft 26.2 (world version 4903"), "it says which Minecraft it was read from");
        assertTrue(head.contains("Paper 26.2 build 135"), "and from which server");
        Map<String, List<Use>> uses = uses();
        Map<String, Integer> kinds = new TreeMap<>();
        for (List<Use> l : uses.values()) {
            for (Use u : l) {
                kinds.merge(u.kind(), 1, Integer::sum);
            }
        }
        assertEquals(725, kinds.get("recipe"), "every item some recipe takes: " + kinds);
        assertEquals(280, kinds.get("fuel"), kinds.toString());
        assertEquals(115, kinds.get("compost"), kinds.toString());
        assertEquals(25, kinds.get("brewing"), kinds.toString());
        assertEquals(25, kinds.get("repair"), kinds.toString());
        // it knows the things the owner saw, and the kinds of recipe a JSON reader could miss
        assertTrue(text(uses, Material.HONEY_BOTTLE).contains("crafting_shaped:honey_block"), "the honey block");
        assertTrue(text(uses, Material.HONEY_BOTTLE).contains("crafting_shapeless:sugar_from_honey_bottle"), "sugar");
        assertTrue(text(uses, Material.BRICK).contains("flower_pot"), "the flower pot");
        assertTrue(text(uses, Material.BRICK).contains("crafting_decorated_pot:decorated_pot"), "a special recipe");
        assertTrue(text(uses, Material.FIREWORK_STAR).contains("crafting_special_firework_rocket"), "a special recipe");
        assertTrue(text(uses, Material.WHITE_DYE).contains("crafting_dye:"), "dyeing leather armour");
        assertTrue(text(uses, Material.WHITE_DYE).contains("crafting_transmute:"), "dyeing a shulker box");
        assertTrue(text(uses, Material.CLAY_BALL).contains("smelting:brick"), "smelting");
        assertTrue(text(uses, Material.STONE).contains("stonecutting:"), "stonecutting");
        assertTrue(text(uses, Material.NETHERITE_INGOT).contains("smithing_transform:"), "smithing");
        assertTrue(text(uses, Material.LINGERING_POTION).contains("crafting_imbue:tipped_arrow"), "tipped arrows");
        assertTrue(text(uses, Material.PUMPKIN_PIE).contains("compost (1.0)"), "the composter");
        assertTrue(text(uses, Material.POTION).contains("brewing (bottle)"), "a brewing stand's bottles");
        assertTrue(text(uses, Material.GOLDEN_CARROT).contains("brewing (ingredient)"), "a brewing ingredient");
        assertTrue(text(uses, Material.COAL).contains("fuel (1600 ticks)"), "fuel");
        assertTrue(text(uses, Material.LEATHER).contains("repair ("), "an anvil's repair material");
        assertTrue(text(uses, Material.BOOK).contains("enchantable"), "an enchantable item");
        assertTrue(text(uses, Material.PAPER).contains("librarian/1/paper_emerald"), "what a villager buys");
        assertTrue(text(uses, Material.BREAD).contains("villager_picks_up"), "what a villager picks up");
        assertTrue(text(uses, Material.BEETROOT).contains("pig_food"), "what an animal eats");
        assertTrue(text(uses, Material.BIG_DRIPLEAF).contains("block (places a block)"), "what places a block");
        assertTrue(text(uses, Material.BONE_MEAL).contains("use (BoneMealItem"), "what has a right-click of its own");
        assertTrue(text(uses, Material.MUSIC_DISC_CAT).contains("component (jukebox_playable)"), "what a disc does");
    }

    private static String text(Map<String, List<Use>> uses, Material m) {
        return String.valueOf(uses.get(m.name()));
    }

    // ---- the bases ---------------------------------------------------------------------------------------------------

    /** The one this is all for: nothing of the Kitchen or the farm shows under a vanilla recipe or use in JEI. */
    @Test
    void noBaseIsInAVanillaRecipeOrAnyOtherUseJeiLists() {
        Map<String, List<Use>> uses = uses();
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, Material> e : bases().entrySet()) {
            List<Use> shown = of(uses, e.getValue(), SHOWN);
            if (!shown.isEmpty()) {
                wrong.add(e.getKey() + " is a " + e.getValue() + ": " + shown);
            }
        }
        assertEquals(List.of(), wrong, "a Kitchen or farm item on a base vanilla uses (JEI would list the item there)");
    }

    /** The Magic Wand is tagged as the foods are: its base is no Kitchen item's, and vanilla uses it for nothing. */
    @Test
    void theMagicWandsBaseIsItsOwn() {
        Material wand = com.dierks.homecraft.wand.WandItem.BASE;
        assertFalse(bases().containsValue(wand), "a Kitchen item sits on " + wand);
        assertEquals(List.of(), of(uses(), wand, SHOWN), "JEI would list the wand there");
        assertEquals(List.of(), of(uses(), wand, DOES));
    }

    /** And the base does nothing by itself: no villager buys it, it places no block, it has no right-click. */
    @Test
    void noBaseDoesAnythingByItself() {
        Map<String, List<Use>> uses = uses();
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, Material> e : bases().entrySet()) {
            String what = e.getKey() + " is a " + e.getValue() + ": ";
            for (Use u : of(uses, e.getValue(), DOES)) {
                wrong.add(what + u);
            }
            for (Use u : of(uses, e.getValue(), Set.of("tag"))) {
                for (String tag : u.detail().split(",")) {
                    if (!HARMLESS_TAGS.containsKey(tag)) {
                        wrong.add(what + "in #" + tag);
                    }
                }
            }
            for (Use u : of(uses, e.getValue(), Set.of("component"))) {
                for (String c : u.detail().split(",")) {
                    if (!HANDLED_COMPONENTS.containsKey(c)) {
                        wrong.add(what + "has " + c);
                    }
                }
            }
        }
        assertEquals(List.of(), wrong, "a base that does something by itself");
    }

    /** What {@link #HANDLED_COMPONENTS} says is taken off really is. */
    @Test
    void whatABaseWouldDoIsTakenOff() throws IOException {
        String bases = source("Bases.java");
        for (String c : List.of("JUKEBOX_PLAYABLE", "PROVIDES_BANNER_PATTERNS", "OMINOUS_BOTTLE_AMPLIFIER",
                "SUSPICIOUS_STEW_EFFECTS")) {
            assertTrue(bases.contains("item.unsetData(DataComponentTypes." + c + ");"), c + " comes off");
            assertTrue(HANDLED_COMPONENTS.containsKey(c.toLowerCase(java.util.Locale.ROOT)), c);
        }
        // every builder ends with it, after the meta (setting an item's meta can put a base's components back)
        String items = source("KitchenItems.java");
        assertTrue(items.indexOf("Bases.inert(item);") > items.indexOf("item.setItemMeta(meta);"), "dishes");
        assertTrue(items.contains("Bases.stack(item, stack(d));"), "a dish's stack size is the Kitchen's");
        assertTrue(source("farm/CropItems.java").contains("Bases.inert(item);"), "produce and seeds");
        String book = source("CookbookItem.java");
        assertTrue(book.indexOf("Bases.inert(item);") > book.indexOf("FoodTag.tag(item, ID);"), "the Cookbook");
        // a food's eating is its own, whole: the poisonous potato's poison and the ominous bottle's omen never ride along
        assertTrue(items.contains("item.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable()"), "replaced");
        assertFalse(items.contains("POTION_CONTENTS"), "no drink is a potion any more");
        // the plant's display items are only pictures
        String views = source("farm/PlantViews.java");
        assertEquals(2, views.split("Bases\\.inert\\(it\\)", -1).length - 1, "the plant's picture and its label");
    }

    /**
     * The items players already hold were made on the old bases. Each is the same food by its id, and becomes the item
     * of the day (its material too) wherever the look-over reaches it.
     */
    @Test
    void anItemOnAnOldBaseIsSettledWhereTheLookOverReachesIt() throws IOException {
        String items = source("KitchenItems.java");
        // settled() hands back the item of the day itself, as many as there were: never the old stack with a new model
        assertTrue(items.contains("ItemStack want = kept(id, on && packModel(id) != null);"));
        assertTrue(items.contains(": FoodArt.draws(id) ? FoodArt.modelId(id) : null;")
                && items.contains("MirrorItem.MODEL : RainbowDye.ID.equals(id) ? RainbowDye.MODEL"),
                "a food's own picture (and the house mirror's and the Rainbow Dye's, which are looked after with them)");
        assertTrue(items.contains("if (item.isSimilar(want)) {"), "an item of another material is not similar");
        assertTrue(items.contains("ItemStack out = want.clone();\n        out.setAmount(item.getAmount());"),
                "the item of the day, as many as went in");
        String service = source("KitchenService.java");
        assertTrue(service.contains("settle(p.getInventory(), draws(p));"), "a player's inventory, every two seconds");
        assertTrue(service.contains("InventoryType.DROPPER, InventoryType.CRAFTER);"), "storage opened, a crafter too");
        assertTrue(service.contains("ItemStack fixed = KitchenItems.settled(s, pictured);"), "what lands on the ground");
        assertTrue(service.contains("KitchenItems.settled(out, pictured);"), "a furnace's output when it is opened");
        assertTrue(service.contains("KitchenItems.settledAsItIs(in);"), "and what is waiting in it to cook");
        // and until then it is recognised by its id alone: the cooking check never asks what it is made of
        String guard = source("KitchenGuard.java");
        assertTrue(guard.contains("return KitchenRecipes.refusedCooking(at, item.getType(), KitchenItems.idOf(item),"));
        assertFalse(guard.contains("KitchenRecipes.cookedFrom(at, item.getType())"), "by material: an old base was"
                + " refused the furnace");
    }

    private static String source(String file) throws IOException {
        return Files.readString(Path.of("src/main/java/com/dierks/homecraft/food/" + file));
    }

    // ---- what it was ---------------------------------------------------------------------------------------------------

    /**
     * The record of what was wrong: of the 61 items, the ones whose old base JEI listed somewhere, each with at least
     * one place, and that every one of those has moved. (An old base that was clean but for a mob's or a villager's
     * interest may have moved too; that is {@link #noBaseDoesAnythingByItself}'s business.)
     */
    @Test
    void whatTheOldBasesCollidedWith() {
        Map<String, List<Use>> uses = uses();
        Map<String, Material> now = bases();
        assertEquals(now.keySet(), OLD.keySet(), "every item had a base before");
        Set<String> collided = new TreeSet<>();
        for (Map.Entry<String, Material> e : OLD.entrySet()) {
            if (!of(uses, e.getValue(), SHOWN).isEmpty()) {
                collided.add(e.getKey());
                assertFalse(now.get(e.getKey()) == e.getValue(), e.getKey() + " still is a " + e.getValue());
            }
        }
        // the ones the owner named, and one of each kind
        assertTrue(collided.contains("jam"), "the honey jar");
        assertTrue(collided.contains("chocolate"), "a brick");
        assertTrue(collided.contains("batter"), "bone meal");
        assertTrue(collided.contains("pizza"), "a pumpkin pie composts");
        assertTrue(collided.contains("ice_cream_cone"), "a golden carrot brews");
        assertTrue(collided.contains("hot_chocolate"), "a potion is a brewing stand's bottle");
        assertTrue(collided.contains("bacon"), "leather repairs armour on an anvil");
        assertTrue(collided.contains("tomato"), "a beetroot makes soup and dye");
        assertTrue(collided.contains("corn_seeds"), "seeds compost");
        assertTrue(collided.contains(CookbookItem.ID), "a book makes a bookshelf");
        assertEquals(52, collided.size(), "of " + OLD.size() + ": " + collided);
        Set<String> clean = new TreeSet<>(OLD.keySet());
        clean.removeAll(collided);
        assertEquals(Set.of("cheeseburger", "spaghetti", "fried_chicken", "chicken_noodle_soup", "fried_rice", "cereal",
                "mac_and_cheese", "hot_dog", "bacon_and_eggs"), clean, "the nine JEI never listed anywhere");
        // two of those moved all the same: a piglin eats a cooked porkchop it finds
        assertEquals(Material.COOKED_MUTTON, now.get("hot_dog"));
        assertEquals(Material.COOKED_MUTTON, now.get("bacon_and_eggs"));
        assertTrue(text(uses, Material.COOKED_PORKCHOP).contains("piglin_food"));
        // what stayed where it was had nothing to answer for
        int stayed = 0;
        for (Map.Entry<String, Material> e : OLD.entrySet()) {
            if (now.get(e.getKey()) == e.getValue()) {
                stayed++;
                assertTrue(of(uses, e.getValue(), SHOWN).isEmpty(), e.getKey());
                assertFalse(collided.contains(e.getKey()));
            }
        }
        assertEquals(7, stayed, "the burger, the chicken and the five bowls are what they were");
    }

    /** The bases that must each be one item's alone, counted: no two seed packets, crops or ingredients alike. */
    @Test
    void theBasesInNumbers() {
        Map<String, Material> now = bases();
        assertEquals(61, now.size(), "48 dishes and ingredients, 6 crops, 6 seed packets and the Cookbook");
        Map<Material, List<String>> by = new TreeMap<>();
        now.forEach((id, m) -> by.computeIfAbsent(m, k -> new ArrayList<>()).add(id));
        for (Map.Entry<Material, List<String>> e : by.entrySet()) {
            String n = e.getKey().name();
            if (n.startsWith("MUSIC_DISC_") || n.endsWith("_BANNER_PATTERN") || n.equals("SUSPICIOUS_STEW")) {
                assertEquals(1, e.getValue().size(), n + " is one item's alone: " + e.getValue());
            }
        }
        assertEquals(Set.of("hot_chocolate", "berry_lemonade", "strawberry_smoothie", "apple_juice", "chocolate_milk",
                "milkshake"), Set.copyOf(by.get(Material.OMINOUS_BOTTLE)), "the drinks, and only they, are bottles");
        assertTrue(by.get(Material.POISONOUS_POTATO).size() >= 15, "the foods with no look-alike left");
        for (String id : by.get(Material.POISONOUS_POTATO)) {
            assertTrue(FoodCatalog.get(id).edible() && !KitchenRecipes.inputs().contains(id),
                    id + ": only a food nothing is cooked from shares the potato");
        }
    }
}
