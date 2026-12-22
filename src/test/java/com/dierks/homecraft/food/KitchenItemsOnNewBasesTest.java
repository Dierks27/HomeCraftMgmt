package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.farm.Crop;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the new bases (0.65.1: every Kitchen and farm item on a vanilla item no vanilla recipe names) must not change
 * for the rest of the plugin, which used to read an item's material: an item stacks no higher than it did (jam was a
 * honey bottle: sixteen), it is named by its food and never by the item underneath, a cooked food is known as one
 * though its base is not eaten in vanilla, and HCM's own screens are not looked over as if they were chests.
 */
class KitchenItemsOnNewBasesTest {

    // ---- stack sizes -----------------------------------------------------------------------------------------------

    /** What the old bases that didn't stack to sixty-four stacked to in vanilla. */
    private static final Map<Material, Integer> OLD_VANILLA = Map.of(Material.HONEY_BOTTLE, 16,
            Material.MUSHROOM_STEW, 1, Material.RABBIT_STEW, 1, Material.BEETROOT_SOUP, 1, Material.POTION, 1);

    /** What a dish stacked to on its old base: the base's own, a bowl food and a drink raised to sixteen. */
    private static int oldStack(Dish d) {
        int vanilla = OLD_VANILLA.getOrDefault(VanillaUsesTest.OLD.get(d.id()), 64);
        return KitchenItems.remainder(d.style()) != null && vanilla < KitchenItems.STACK ? KitchenItems.STACK : vanilla;
    }

    @Test
    void jamStillStacksToSixteen() {
        assertEquals(Material.HONEY_BOTTLE, VanillaUsesTest.OLD.get("jam"), "jam was a honey bottle");
        assertEquals(16, KitchenItems.stack(FoodCatalog.get("jam")), "and still stacks as one");
        assertEquals(Set.of("jam"), KitchenItems.JARS);
    }

    @Test
    void noDishStacksHigherOrLowerThanItDidOnItsOldBase() {
        // so a stack made before the bases changed fits the item of the day, and a stack made today fits the old item
        // again should the server ever go back to an older version of the plugin
        for (Dish d : FoodCatalog.ALL) {
            assertEquals(oldStack(d), KitchenItems.stack(d), d.id());
        }
        assertEquals(16, KitchenItems.stack(FoodCatalog.get("spaghetti")), "a bowl");
        assertEquals(16, KitchenItems.stack(FoodCatalog.get("milkshake")), "a bottle");
        assertEquals(64, KitchenItems.stack(FoodCatalog.get("pizza")));
        assertEquals(64, KitchenItems.stack(FoodCatalog.get("tomato_sauce")), "an ingredient on a soup's base");
        assertEquals(64, KitchenItems.stack(FoodCatalog.get("batter")), "and on a stew's");
    }

    @Test
    void noConversionMakesAStackLargerThanTheItemAllows() throws IOException {
        assertTrue(KitchenItems.fits(16, 16));
        assertTrue(KitchenItems.fits(1, 64));
        assertFalse(KitchenItems.fits(17, 16), "seventeen jams are no stack of jam");
        assertFalse(KitchenItems.fits(64, 16));
        assertFalse(KitchenItems.fits(2, 1), "the Cookbook stacks by ones");
        assertTrue(KitchenItems.fits(1, 0), "an item always holds one");
        // settled() is the one place an item becomes the item of the day (a look-over, a pickup, a drop, a furnace):
        // it asks before it sets the amount, and leaves a stack that doesn't fit exactly as it is
        String items = source("food/KitchenItems.java");
        String settled = between(items, "public static ItemStack settled(ItemStack item, boolean on) {", "\n    }\n");
        int guard = settled.indexOf("if (!fits(item.getAmount(), want.getMaxStackSize())) {\n            return null;");
        assertTrue(guard > 0, settled);
        assertTrue(guard < settled.indexOf("out.setAmount(item.getAmount());"), "asked before the amount is set");
        assertEquals(1, count(items, ".setAmount("), "and nothing else in KitchenItems sets an amount");
    }

    // ---- names -----------------------------------------------------------------------------------------------------

    @Test
    void anItemIsNamedByItsFoodNeverByWhatItIsBuiltOn() {
        assertEquals("Pizza", KitchenItems.plainName("pizza"));
        assertEquals("Strawberry Jam", KitchenItems.plainName("jam"));
        assertEquals("S'mores", KitchenItems.plainName("smores"));
        assertEquals("Tomato", KitchenItems.plainName("tomato"));
        assertEquals("Chili Pepper Seeds", KitchenItems.plainName("chili_pepper_seeds"));
        assertEquals("Cookbook", KitchenItems.plainName(CookbookItem.ID), "no colour code");
        assertEquals("Old pie", KitchenItems.plainName("old_pie"), "an id nobody makes any more: its own words");
        assertNull(KitchenItems.plainName(null), "no food id: the caller names it by its material");
        assertNull(KitchenItems.plainName(" "));
        // every item there is has a name, in plain text, and it is never the base's
        Set<String> ids = new TreeSet<>(VanillaUsesTest.bases().keySet());
        assertEquals(VanillaUsesTest.OLD.keySet(), ids, "the dishes, the produce, the seed packets and the Cookbook");
        for (String id : ids) {
            String name = KitchenItems.plainName(id);
            assertNotNull(name, id);
            assertFalse(name.isBlank() || name.contains("&") || name.contains("\u00a7"), id + ": " + name);
            String base = VanillaUsesTest.bases().get(id).name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
            assertFalse(name.equalsIgnoreCase(base), id + " is named after its base: " + name);
        }
        for (Dish d : FoodCatalog.ALL) {
            assertEquals(d.name(), KitchenItems.plainName(d.id()));
        }
        for (Crop c : Crop.values()) {
            assertEquals(c.displayName(), KitchenItems.plainName(c.id()));
            assertEquals(c.seedsName(), KitchenItems.plainName(c.seedsId()));
        }
    }

    // ---- cooked food -----------------------------------------------------------------------------------------------

    @Test
    void aCookedFoodIsKnownByItsRecipeNotByItsBase() {
        Set<String> cooked = new TreeSet<>();
        for (String id : VanillaUsesTest.bases().keySet()) {
            if (KitchenRecipes.cooked(id)) {
                cooked.add(id);
            }
        }
        assertEquals(Set.of("toasted_marshmallow", "fried_egg", "toast", "pizza", "fried_chicken", "pancakes",
                "popcorn", "hot_chocolate"), cooked, "what a furnace, a smoker or a campfire makes");
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            assertEquals(r.kind() == Kind.COOK, KitchenRecipes.cooked(r.result()), r.result());
        }
        assertFalse(KitchenRecipes.cooked("raw_pizza"), "what goes in is not what comes out");
        assertFalse(KitchenRecipes.cooked("cheeseburger"), "crafted");
        assertFalse(KitchenRecipes.cooked("tomato"));
        assertFalse(KitchenRecipes.cooked("nope"));
        assertFalse(KitchenRecipes.cooked(null));
    }

    @Test
    void aCookedFoodsBaseIsNothingElseAFurnaceMakes() {
        // the three the owner's quest lost: their bases are not food in vanilla
        assertTrue(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("toast")));
        assertTrue(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("fried_egg")));
        assertTrue(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("hot_chocolate")));
        assertTrue(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("pizza")));
        // Vanilla smelts no music disc and no ominous bottle, and the rest are vanilla foods: so going by the base
        // counts nothing that isn't food. A cooked food moved onto an ingot, glass or brick would fail here.
        Set<Material> vanillaFood = Set.of(Material.POISONOUS_POTATO, Material.COOKED_CHICKEN, Material.COOKED_BEEF,
                Material.COOKED_MUTTON);
        for (KitchenRecipe r : KitchenRecipes.ALL) {
            if (r.kind() != Kind.COOK) {
                continue;
            }
            Material base = KitchenRecipes.baseOf(r.result());
            assertTrue(KitchenRecipes.cooksInto(base), r.result());
            assertTrue(vanillaFood.contains(base) || base.name().startsWith("MUSIC_DISC_")
                    || base == Material.OMINOUS_BOTTLE, r.result() + " is cooked into a " + base);
        }
        for (Material not : new Material[] {Material.IRON_INGOT, Material.GOLD_INGOT, Material.GLASS, Material.STONE,
                Material.CHARCOAL, Material.BRICK, Material.SMOOTH_STONE, Material.TERRACOTTA, Material.GREEN_DYE,
                Material.LIME_DYE, Material.SPONGE, Material.NETHER_BRICK, Material.MUSIC_DISC_CAT,
                Material.BEETROOT_SOUP, Material.SUSPICIOUS_STEW}) {
            assertFalse(KitchenRecipes.cooksInto(not), not + " is no cooked Kitchen food");
        }
        // what goes into a furnace, and what never does, is not taken for what comes out
        assertFalse(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("raw_pizza")));
        assertFalse(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("batter")));
        assertFalse(KitchenRecipes.cooksInto(KitchenRecipes.baseOf("corn")));
        assertFalse(KitchenRecipes.cooksInto(null));
    }

    // ---- HCM's own screens -----------------------------------------------------------------------------------------

    @Test
    void aScreenOfOursIsNotLookedOverButEveryRealContainerStillIs() throws IOException {
        String service = source("food/KitchenService.java");
        String open = between(service, "public void onOpen(InventoryOpenEvent event) {", "\n    }\n");
        int ours = open.indexOf("if (event.getInventory().getHolder(false) instanceof com.dierks.homecraft.gui.Menu) {"
                + "\n            return;");
        int settle = open.indexOf("settle(event.getInventory(), draws(p));");
        assertTrue(ours > 0 && settle > ours, "a Menu is left before anything in it is settled: " + open);
        // as the Minis' look-over leaves them
        assertTrue(source("mini/MiniRenderListener.java").contains(
                "if (event.getInventory().getHolder() instanceof com.dierks.homecraft.gui.Menu) {"));
        // a Menu is the only thing left out: the check is by holder, and a chest's holder is its block
        assertEquals(2, count(open, "return;"), "the type check and the Menu, no other way out: " + open);
        String storage = between(service, "private static final Set<InventoryType> STORAGE = Set.of(", ");");
        for (String type : new String[] {"CHEST", "ENDER_CHEST", "BARREL", "SHULKER_BOX", "HOPPER", "DISPENSER",
                "DROPPER", "CRAFTER"}) {
            assertTrue(storage.contains("InventoryType." + type), type + " is still looked over");
        }
        // a furnace has its own look-over, with no way out for a Menu to take (a Menu is never a furnace)
        String cooker = between(service, "public void onOpenCooker(InventoryOpenEvent event) {", "\n    }\n");
        assertFalse(cooker.contains("gui.Menu"));
        assertTrue(cooker.contains("KitchenItems.settled(out, pictured);")
                && cooker.contains("KitchenItems.settledAsItIs(in);"));
        String cookers = between(service, "private static final Set<InventoryType> COOKERS = Set.of(", ");");
        assertTrue(cookers.contains("InventoryType.FURNACE") && cookers.contains("InventoryType.SMOKER"));
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------

    static String source(String file) throws IOException {
        return Files.readString(Path.of("src/main/java/com/dierks/homecraft/" + file));
    }

    static String between(String s, String from, String to) {
        int a = s.indexOf(from);
        assertTrue(a >= 0, "not found: " + from);
        int b = s.indexOf(to, a + from.length());
        assertTrue(b > a, "no end after: " + from);
        return s.substring(a, b);
    }

    private static int count(String s, String what) {
        return s.split(java.util.regex.Pattern.quote(what), -1).length - 1;
    }
}
