package com.dierks.homecraft.food;

import com.dierks.homecraft.food.Cookbook.Cell;
import com.dierks.homecraft.food.Cookbook.Page;
import com.dierks.homecraft.food.Cookbook.Section;
import com.dierks.homecraft.food.Cookbook.Sheet;
import com.dierks.homecraft.food.Cookbook.What;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.pack.FoodArt;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.64.0, the picture Cookbook's pages: every food, ingredient, crop and seed packet is on a page; each has a page of its
 * own that shows how it is made (a crafted one in a grid beside a crafting table, a cooked one beside its furnace, smoker
 * and campfire, a crop from grass to produce); an ingredient made in the Kitchen opens its own page; and nothing stands
 * on the header's or the bottom row's buttons.
 */
class CookbookTest {

    private static final Predicate<String> ALL = id -> true;

    private static boolean inside(int slot) {
        return slot >= 9 && slot < Cookbook.SIZE - 9;
    }

    @Test
    void everyFoodIsOnAPage() {
        Set<String> listed = Cookbook.listed(ALL);
        for (String id : FoodCatalog.ids()) {
            assertTrue(listed.contains(id), id + " is in the Cookbook");
        }
        for (String produce : FoodTag.PRODUCE) {
            assertTrue(listed.contains(produce), produce);
            assertTrue(listed.contains(FoodTag.seedsOf(produce)), produce + "'s seed packet");
        }
        assertEquals(FoodCatalog.ids().size() + 2 * FoodTag.PRODUCE.size(), listed.size(), "and nothing else");
        for (String id : listed) {
            assertTrue(FoodArt.draws(id), id + " has a picture");
        }
    }

    @Test
    void theSectionsInOrderOneFoodASlot() {
        List<Page> pages = Cookbook.pages(ALL);
        List<Section> order = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Page p : pages) {
            if (p.part() == 0) {
                order.add(p.section());
            }
            assertEquals(p.ids().size(), p.slots().size());
            assertEquals(p.ids().size(), new HashSet<>(p.slots()).size(), p.section() + ": one tile a slot");
            assertTrue(p.ids().size() <= Cookbook.PER_PAGE);
            for (int i = 0; i < p.ids().size(); i++) {
                int slot = p.slots().get(i);
                assertTrue(inside(slot), p.ids().get(i) + " at " + slot + " is clear of the header and the bottom row");
                int col = slot % 9;
                assertTrue(col >= 1 && col <= 7, p.ids().get(i) + " is clear of the sides");
                assertEquals(p.ids().get(i), p.at(slot));
                assertTrue(seen.add(p.ids().get(i)), p.ids().get(i) + " is on one page only");
            }
            assertNull(p.at(0));
        }
        assertEquals(List.of(Section.values()), order, "meals, breakfast, treats, drinks, ingredients, the garden");
        assertEquals(Section.values().length, Cookbook.CONTENTS.length, "a place for each on the contents page");
        assertEquals(Section.values().length, Cookbook.TABS.length, "and in a page's header");
        for (Section s : Section.values()) {
            assertNotNull(FoodCatalog.get(s.icon()) != null ? s.icon() : Produce.is(s.icon()) ? s.icon() : null,
                    s + "'s picture is a food");
            assertTrue(Cookbook.listed(ALL).contains(s.icon()), s + "'s picture is one of its own");
            assertTrue(Cookbook.ids(s, ALL).contains(s.icon()), s + " is drawn by one of its own foods");
            assertEquals(Cookbook.pageOf(pages, s), Cookbook.pageOf(pages, s.icon()));
        }
        Set<Integer> header = new HashSet<>();
        for (int t : Cookbook.TABS) {
            assertTrue(t >= 0 && t < 9 && t != Cookbook.HOME && header.add(t), "tab " + t);
        }
        Set<Integer> contents = new HashSet<>();
        for (int c : Cookbook.CONTENTS) {
            assertTrue(inside(c) && contents.add(c), "contents " + c);
        }
        // the meals are twelve: the short pages sit in the two middle rows
        Page meals = pages.get(Cookbook.pageOf(pages, Section.MEALS));
        assertEquals(12, meals.ids().size());
        assertEquals("pizza", meals.at(19));
        assertEquals(28, (int) meals.slots().get(7), "the eighth starts the next row");
        // the ingredients are fifteen: all four rows
        Page parts = pages.get(Cookbook.pageOf(pages, Section.INGREDIENTS));
        assertEquals("dough", parts.at(10));
    }

    @Test
    void theGardenShowsEachCropOverItsSeeds() {
        List<Page> pages = Cookbook.pages(ALL);
        Page garden = pages.get(Cookbook.pageOf(pages, Section.GARDEN));
        assertEquals(12, garden.ids().size());
        for (int i = 0; i < FoodTag.PRODUCE.size(); i++) {
            String produce = FoodTag.PRODUCE.get(i);
            int slot = garden.slots().get(garden.ids().indexOf(produce));
            assertEquals(FoodTag.seedsOf(produce), garden.at(slot + 9), produce + "'s seed packet is right under it");
            assertEquals(produce, Cookbook.sheetId(FoodTag.seedsOf(produce)), "and opens the crop's own page");
            assertTrue(Cookbook.has(FoodTag.seedsOf(produce), ALL));
        }
        assertEquals(pages.size() - 1, Cookbook.pageOf(pages, Section.GARDEN), "the last page");
    }

    @Test
    void aFoodLeftOutIsNotInTheBook() {
        Predicate<String> noTaco = id -> !id.equals("taco") && !id.equals("cheese");
        assertFalse(Cookbook.listed(noTaco).contains("taco"));
        assertTrue(Cookbook.listed(noTaco).contains("pizza"));
        assertFalse(Cookbook.has("taco", noTaco));
        assertNull(Cookbook.sheet("taco", 0, noTaco));
        assertFalse(Cookbook.order(noTaco).contains("taco"));
        // an ingredient left out is still drawn where it goes in, but opens nothing
        Sheet burger = Cookbook.sheet("cheeseburger", 0, noTaco);
        Cell cheese = burger.of(What.PART).stream().filter(c -> "cheese".equals(c.food())).findFirst().orElseThrow();
        assertNull(cheese.opens());
        assertTrue(Cookbook.listed(noTaco).contains("tomato"), "the garden is always there");
        assertNull(Cookbook.sheet("nope", 0, ALL));
        assertNull(Cookbook.sheet(null, 0, ALL));
        assertEquals(0, Cookbook.ways("cookbook"));
    }

    /** A crafted food: the hot dog. Bread and a cooked porkchop in the grid, a crafting table, one hot dog. */
    @Test
    void aCraftedFoodsPage() {
        Sheet s = Cookbook.sheet("hot_dog", 0, ALL);
        assertNotNull(s);
        assertEquals("hot_dog", s.id());
        assertTrue(s.grid(), "laid out in a crafting grid");
        assertEquals(1, s.ways());
        List<Cell> parts = s.of(What.PART);
        assertEquals(2, parts.size());
        assertEquals(List.of(Material.BREAD), parts.get(0).plain());
        assertEquals(List.of(Material.COOKED_PORKCHOP), parts.get(1).plain());
        for (Cell c : parts) {
            assertNull(c.food());
            assertNull(c.opens(), "a plain vanilla thing has no page");
            assertTrue(contains(Cookbook.GRID, c.slot()), "in the grid");
        }
        assertEquals(List.of(Cookbook.GRID[3], Cookbook.GRID[4]), List.of(parts.get(0).slot(), parts.get(1).slot()));
        List<Cell> stations = s.of(What.STATION);
        assertEquals(1, stations.size());
        assertEquals(Cookbook.STATION, stations.getFirst().slot());
        assertEquals(List.of(Material.CRAFTING_TABLE), stations.getFirst().plain());
        Cell out = s.at(Cookbook.RESULT);
        assertEquals(What.RESULT, out.what());
        assertEquals("hot_dog", out.food());
        assertEquals(1, out.amount());
        assertEquals(What.ARROW, s.at(Cookbook.ARROW_IN).what());
        assertEquals(What.ARROW, s.at(Cookbook.ARROW_OUT).what());
        assertEquals("hot_dog", s.at(Cookbook.TITLE).food());
        // in a row: the grid, an arrow, the station, an arrow, the result
        assertTrue(parts.get(1).slot() < Cookbook.ARROW_IN && Cookbook.ARROW_IN < Cookbook.STATION
                && Cookbook.STATION < Cookbook.ARROW_OUT && Cookbook.ARROW_OUT < Cookbook.RESULT);
        assertEquals(Cookbook.RESULT / 9, parts.get(1).slot() / 9, "all on the middle row");
    }

    /** A cooked food: the pizza. A raw pizza (which opens its own page), a furnace or a smoker, one pizza. */
    @Test
    void aCookedFoodsPage() {
        Sheet s = Cookbook.sheet("pizza", 0, ALL);
        assertNotNull(s);
        assertFalse(s.grid(), "nothing is crafted");
        List<Cell> parts = s.of(What.PART);
        assertEquals(1, parts.size());
        Cell raw = parts.getFirst();
        assertEquals("raw_pizza", raw.food());
        assertEquals(Cookbook.GRID[4], raw.slot());
        assertEquals("raw_pizza", raw.opens(), "the raw pizza is made in the Kitchen: a tap opens its page");
        List<Material> stations = new ArrayList<>();
        for (Cell c : s.of(What.STATION)) {
            stations.add(c.plain().getFirst());
            assertEquals(Cookbook.STATION % 9, c.slot() % 9, "one under the other");
        }
        assertEquals(List.of(Material.FURNACE, Material.SMOKER), stations);
        assertEquals("pizza", s.at(Cookbook.RESULT).food());
        // and on from there: the raw pizza is dough, tomato sauce and cheese, each with a page of its own
        Sheet rawPizza = Cookbook.sheet(raw.opens(), 0, ALL);
        assertTrue(rawPizza.grid());
        List<String> in = new ArrayList<>();
        for (Cell c : rawPizza.of(What.PART)) {
            in.add(c.food());
            assertEquals(c.food(), c.opens());
        }
        assertEquals(List.of("dough", "tomato_sauce", "cheese"), in);
        // the sauce is two tomatoes, and a tomato opens the garden's page for it
        Sheet sauce = Cookbook.sheet("tomato_sauce", 0, ALL);
        assertEquals("tomato", sauce.of(What.PART).getFirst().opens());
        assertEquals(2, sauce.at(Cookbook.RESULT).amount(), "two jars");
        // three stations: a toast is made in a furnace, a smoker or on a campfire
        List<Material> toast = new ArrayList<>();
        for (Cell c : Cookbook.sheet("toast", 0, ALL).of(What.STATION)) {
            toast.add(c.plain().getFirst());
        }
        assertEquals(List.of(Material.FURNACE, Material.SMOKER, Material.CAMPFIRE), toast);
        assertEquals(List.of(Material.SALMON, Material.COD), Cookbook.sheet("sushi_roll", 0, ALL).of(What.PART).stream()
                .filter(c -> c.food() == null && c.plain().size() > 1).findFirst().orElseThrow().plain(),
                "salmon or cod: the first is shown");
    }

    /** A crop's page: grass, its seed packet, farmland, the ripe plant, the produce; rice with water under the farmland. */
    @Test
    void aCropsPage() {
        Sheet tomato = Cookbook.sheet("tomato", 0, ALL);
        assertNotNull(tomato);
        assertFalse(tomato.grid());
        assertEquals(List.of(Material.SHORT_GRASS, Material.FERN), tomato.at(Cookbook.CROP_ROW[0]).plain());
        assertEquals("tomato_seeds", tomato.at(Cookbook.CROP_ROW[1]).food());
        assertEquals(List.of(Material.FARMLAND), tomato.at(Cookbook.CROP_ROW[2]).plain());
        assertEquals(What.STATION, tomato.at(Cookbook.CROP_ROW[2]).what());
        assertEquals(What.PLANT, tomato.at(Cookbook.CROP_ROW[3]).what());
        assertEquals("tomato", tomato.at(Cookbook.CROP_ROW[3]).food());
        assertEquals(What.RESULT, tomato.at(Cookbook.CROP_ROW[4]).what());
        assertEquals("tomato", tomato.at(Cookbook.CROP_ROW[4]).food());
        assertEquals(4, tomato.of(What.ARROW).size(), "an arrow between each");
        for (int i = 0; i + 1 < Cookbook.CROP_ROW.length; i++) {
            assertEquals(What.ARROW, tomato.at(Cookbook.CROP_ROW[i] + 1).what());
        }
        assertNull(tomato.at(Cookbook.CROP_WATER), "a tomato needs no water beside it");
        Sheet rice = Cookbook.sheet("rice_seeds", 0, ALL);
        assertEquals("rice", rice.id(), "a seed packet's page is its crop's");
        assertEquals(List.of(Material.WATER_BUCKET), rice.at(Cookbook.CROP_WATER).plain());
        assertEquals(Cookbook.CROP_ROW[2] + 9, Cookbook.CROP_WATER, "right under the farmland");
    }

    @Test
    void everyPageIsSound() {
        List<String> order = Cookbook.order(ALL);
        assertEquals(new HashSet<>(order).size(), order.size(), "each page once");
        assertEquals(FoodCatalog.ids().size() + FoodTag.PRODUCE.size(), order.size(),
                "every dish is made somehow, and every crop is grown");
        Set<Integer> buttons = Set.of(MenuStyle.PREV, MenuStyle.NEXT, MenuStyle.EXIT);
        for (String id : order) {
            Sheet s = Cookbook.sheet(id, 0, ALL);
            assertNotNull(s, id);
            assertEquals(id, s.id());
            Set<Integer> used = new HashSet<>();
            for (Cell c : s.cells()) {
                assertTrue(c.slot() >= 0 && c.slot() < Cookbook.SIZE, id + " " + c);
                assertFalse(buttons.contains(c.slot()), id + ": " + c + " is on a button");
                assertTrue(c.slot() == Cookbook.TITLE || inside(c.slot()), id + ": " + c + " is on the page");
                assertTrue(used.add(c.slot()), id + ": two things at " + c.slot());
                assertTrue(c.food() != null || !c.plain().isEmpty() || c.what() == What.ARROW, id + ": " + c);
                if (c.opens() != null) {
                    assertNotNull(Cookbook.sheet(c.opens(), 0, ALL), id + " opens " + c.opens());
                    assertTrue(order.contains(c.opens()));
                }
            }
            assertEquals(1, s.of(What.RESULT).size(), id);
            assertEquals(1, s.of(What.TITLE).size(), id);
            assertFalse(s.of(What.STATION).isEmpty(), id + " is made somewhere");
            assertFalse(s.of(What.PART).isEmpty(), id + " is made of something");
            if (s.grid()) {
                KitchenRecipe r = KitchenRecipes.making(id).get(s.way());
                assertEquals(r.parts().size(), s.of(What.PART).size(), id + ": every part is drawn");
                assertEquals(r.amount(), s.of(What.RESULT).getFirst().amount());
            }
        }
        // five parts fill the top row and two of the next; nine the whole grid
        assertEquals(5, Cookbook.partSlots(5).length);
        assertEquals(9, Cookbook.partSlots(9).length);
        assertEquals(9, Cookbook.partSlots(12).length);
    }

    private static boolean contains(int[] all, int one) {
        for (int a : all) {
            if (a == one) {
                return true;
            }
        }
        return false;
    }
}
