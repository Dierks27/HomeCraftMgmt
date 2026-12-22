package com.dierks.homecraft.arcade;

import com.dierks.homecraft.food.KitchenRecipes;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * "Cook 16 food" counts the Kitchen's cooked foods. Toast, a fried egg and hot chocolate are built on vanilla items
 * that are not eaten (two music discs and an ominous bottle), so the quest can't go by {@code Material.isEdible()}
 * alone: it asks the Kitchen first, by the food id on what was taken out and by what its recipes cook into, and only
 * then vanilla. {@code isEdible()} itself needs a running server, so the vanilla half is pinned by the source.
 */
class QuestCookedFoodTest {

    @Test
    void theKitchensCookedFoodsCountWhateverTheyAreBuiltOn() {
        for (String id : new String[] {"toast", "fried_egg", "hot_chocolate", "pizza", "fried_chicken", "pancakes",
                "popcorn"}) {
            Material base = KitchenRecipes.baseOf(id);
            assertTrue(QuestListener.cookedFood(base, id), id + " by its food id");
            assertTrue(QuestListener.cookedFood(base, null), id + " by its base, where only the material is known");
        }
        // one cooked before the bases changed and still in the furnace: its id says what it is
        assertTrue(QuestListener.cookedFood(Material.FIREWORK_STAR, "fried_egg"), "an egg that was a firework star");
        assertTrue(QuestListener.cookedFood(Material.POTION, "hot_chocolate"), "hot chocolate that was a potion");
    }

    @Test
    void aKitchenItemThatIsNotCookedFoodDoesNotCount() {
        // never asked of vanilla: a food id decides by itself
        assertFalse(QuestListener.cookedFood(Material.MUSIC_DISC_STAL, "raw_pizza"));
        assertFalse(QuestListener.cookedFood(Material.COOKED_MUTTON, "bacon"), "crafted, though on cooked meat");
        assertFalse(QuestListener.cookedFood(Material.POISONOUS_POTATO, "nope"));
    }

    @Test
    void vanillaSmeltingIsAskedOfVanillaAsBefore() throws IOException {
        String src = Files.readString(Path.of("src/main/java/com/dierks/homecraft/arcade/QuestListener.java"));
        assertTrue(src.contains("return KitchenRecipes.cooksInto(type) || type.isEdible();"),
                "anything that is no Kitchen food: edible in vanilla, or not food");
        assertTrue(src.contains("if (cookedFood(type, foodId(event))) {\n"
                + "            plugin.quests().record(event.getPlayer(), QuestType.COOK_FOOD, event.getItemAmount());\n"
                + "        } else if (ORE_PRODUCTS.contains(type)) {"), "food first, then ore, as it was");
        // and the Kitchen says yes to nothing vanilla smelts that isn't food (ingots, glass, charcoal ...)
        for (Material smelted : new Material[] {Material.IRON_INGOT, Material.GOLD_INGOT, Material.COPPER_INGOT,
                Material.NETHERITE_SCRAP, Material.GLASS, Material.STONE, Material.SMOOTH_STONE, Material.CHARCOAL,
                Material.BRICK, Material.TERRACOTTA, Material.GREEN_DYE, Material.SPONGE, Material.QUARTZ}) {
            assertFalse(KitchenRecipes.cooksInto(smelted), smelted.name());
        }
    }
}
