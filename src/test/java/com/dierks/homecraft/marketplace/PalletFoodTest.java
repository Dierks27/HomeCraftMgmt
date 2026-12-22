package com.dierks.homecraft.marketplace;

import com.dierks.homecraft.food.KitchenItems;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A Kitchen or farm item on a Pallet is known by its food id, never by the vanilla item it is built on (which changed
 * in 0.65.1): it is filed under Food, a Pallet stocked with it on its old base takes it on the new one, and a letter
 * about it calls it by its own name.
 */
class PalletFoodTest {

    private static String source() throws IOException {
        return Files.readString(Path.of("src/main/java/com/dierks/homecraft/marketplace/PalletService.java"));
    }

    @Test
    void theSameFoodIsTheSameItemWhateverItIsBuiltOn() {
        assertTrue(PalletService.sameFood("jam", "jam"), "jam that was a honey bottle, and jam today");
        assertFalse(PalletService.sameFood("jam", "cheese"), "two foods that share nothing");
        assertFalse(PalletService.sameFood("pizza", "taco"), "two foods on the same base are still two items");
        assertFalse(PalletService.sameFood(null, null), "no food id: compared whole, as before");
        assertFalse(PalletService.sameFood("jam", null), "a plain item is never a food");
        assertFalse(PalletService.sameFood(null, "jam"), "and a food never a plain item");
    }

    @Test
    void aRestockOfTheSameFoodIsTakenAndTheListingBecomesTheItemOfToday() throws IOException {
        String src = source();
        assertTrue(src.contains("boolean sameFood = current != null\n"
                + "                        && sameFood(KitchenItems.idOf(current), KitchenItems.idOf(template));"));
        assertTrue(src.contains("if (current == null || !(sameFood || current.isSimilar(template))) {\n"
                + "                    return Result.fail(\"This Pallet already holds a different item"),
                "refused only when it is neither the same food nor the same item");
        assertTrue(src.contains("sameFood ? Items.toBase64(template) : existing.get().itemB64(), newPrice,"),
                "the same food: the new item's bytes; anything else: the listing's own, as before");
        assertTrue(src.contains("existing.get().stock() + amount,"), "the stock is added to, never replaced");
        assertTrue(src.contains("dao.upsert(loc, existing.get().owner(),"), "and the listing stays its owner's");
    }

    @Test
    void aFoodIsFiledUnderFoodThroughTheCategorizer() throws IOException {
        String src = source();
        assertTrue(src.contains("String dept = categorizer.department(held);"), "a new listing: by the item itself");
        assertTrue(src.contains("sameFood ? categorizer.department(held) : existing.get().department(),"),
                "a restocked food is filed again; anything else keeps its department");
        assertFalse(src.contains("categorizer.department(held.getType())"), "never by the material alone");
        String cat = Files.readString(Path.of("src/main/java/com/dierks/homecraft/marketplace/Categorizer.java"));
        assertTrue(cat.contains("String food = ofFood(com.dierks.homecraft.food.KitchenItems.idOf(item));"));
        assertTrue(cat.contains("return canonical(food, plugin.config().marketplace().departments());"),
                "resolved against the configured departments");
        assertTrue(cat.contains("return department(item.getType());"), "no food id: by its material, as before");
    }

    @Test
    void aLetterCallsAFoodByItsOwnName() throws IOException {
        assertEquals("Strawberry Jam", PalletService.label("MUSIC_DISC_MALL", KitchenItems.plainName("jam")));
        assertEquals("Pizza", PalletService.label("POISONOUS_POTATO", KitchenItems.plainName("pizza")));
        assertEquals("Corn Seeds", PalletService.label("GLOBE_BANNER_PATTERN", KitchenItems.plainName("corn_seeds")));
        // anything with no food id: its material, as before
        assertEquals("Music disc mall", PalletService.label("MUSIC_DISC_MALL", null), "a real disc is a disc");
        assertEquals("Oak log", PalletService.label("OAK_LOG", null));
        assertEquals("Diamond", PalletService.label("DIAMOND", " "));
        String src = source();
        assertTrue(src.contains("return label(item.getType().name(), KitchenItems.plainNameOf(item));"));
        assertTrue(src.indexOf("item.getItemMeta().hasDisplayName()")
                < src.indexOf("return label(item.getType().name(),"), "a name the owner gave it still comes first");
    }
}
