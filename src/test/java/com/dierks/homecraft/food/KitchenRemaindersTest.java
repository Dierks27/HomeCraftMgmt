package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRemainders.Cell;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Orientation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner: "if you have to use a bottle to make the jam, you should get your bottle back after you use it." One empty
 * glass bottle for each jam a recipe uses up, however the craft was clicked, and none for a craft that didn't happen.
 *
 * <p>The server reports each craft with the grid as it was before that craft took from it, so a click is a run of
 * grids here: the ones the server shows for that click.
 */
class KitchenRemaindersTest {

    private static final Cell NONE = Cell.EMPTY;

    private static Cell toast(int n) {
        return new Cell("toast", n);
    }

    private static Cell jam(int n) {
        return new Cell("jam", n);
    }

    private static Cell plain(int n) {
        return new Cell(null, n);
    }

    /** A crafting table's grid (nine slots) holding {@code cells} from the top left. */
    private static List<Cell> table(Cell... cells) {
        return grid(9, cells);
    }

    /** The inventory's own grid (four slots). */
    private static List<Cell> pockets(Cell... cells) {
        return grid(4, cells);
    }

    private static List<Cell> grid(int size, Cell... cells) {
        List<Cell> out = new ArrayList<>(List.of(cells));
        while (out.size() < size) {
            out.add(NONE);
        }
        return out;
    }

    /** How many bottles one click hands back that the server reports with {@code reports}. */
    @SafeVarargs
    private static int bottles(KitchenRemainders.Click click, List<Cell>... reports) {
        click.begin();
        int n = 0;
        for (List<Cell> grid : reports) {
            for (Map.Entry<Material, Integer> e : click.crafted(grid).entrySet()) {
                assertEquals(Material.GLASS_BOTTLE, e.getKey());
                n += e.getValue();
            }
        }
        return n;
    }

    @SafeVarargs
    private static int bottles(List<Cell>... reports) {
        return bottles(new KitchenRemainders.Click(), reports);
    }

    // ---- the table ---------------------------------------------------------------------------------------------------

    @Test
    void theJamHandsBackItsBottle() {
        assertEquals(Material.GLASS_BOTTLE, KitchenRemainders.back("jam"));
        assertNull(KitchenRemainders.back("toast"));
        assertNull(KitchenRemainders.back("strawberry"));
        assertNull(KitchenRemainders.back("no_such_food"));
        assertNull(KitchenRemainders.back(null));
        assertEquals(Map.of("jam", Material.GLASS_BOTTLE), KitchenRemainders.BACK, "the jam's bottle is the only one");
    }

    /** Nothing comes out of the Kitchen that didn't go in: what a food hands back went into every recipe that makes it. */
    @Test
    void whatComesBackWentIn() {
        for (Map.Entry<String, Material> e : KitchenRemainders.BACK.entrySet()) {
            String id = e.getKey();
            Dish d = FoodCatalog.get(id);
            assertNotNull(d, id + " is a food");
            assertFalse(d.edible(), id + " is an ingredient: a food that is eaten hands back what its style says");
            assertFalse(e.getValue() == Material.AIR, id);
            List<KitchenRecipe> making = KitchenRecipes.making(id);
            assertFalse(making.isEmpty(), id + " is made by a recipe");
            for (KitchenRecipe r : making) {
                int in = 0;
                for (Part p : r.parts()) {
                    if (!p.tagged() && p.plain().equals(List.of(e.getValue()))) {
                        in++;
                    }
                }
                assertTrue(in >= r.amount(),
                        id + ": " + r.amount() + " made from " + in + " " + e.getValue() + ", one comes back for each");
            }
            boolean used = false;
            for (KitchenRecipe r : KitchenRecipes.ALL) {
                for (Part p : r.parts()) {
                    used |= id.equals(p.food());
                }
            }
            assertTrue(used, id + " is used in a recipe");
        }
    }

    /** The one recipe that uses jam today, so the grids below are the real thing. */
    @Test
    void toastWithJamIsTwoToastAndOneJam() {
        KitchenRecipe r = KitchenRecipes.byKey("food_toast_with_jam");
        assertNotNull(r);
        List<String> parts = new ArrayList<>();
        for (Part p : r.parts()) {
            parts.add(p.toString());
        }
        assertEquals(List.of("toast", "toast", "jam"), parts);
    }

    // ---- a player's craft, click by click ---------------------------------------------------------------------------

    @Test
    void oneCraftIsOneBottleWhateverTheStacks() {
        assertEquals(1, bottles(table(toast(1), toast(1), jam(1))));
        assertEquals(1, bottles(table(toast(16), toast(16), jam(5))), "one report is one craft, not five");
        assertEquals(1, bottles(table(toast(1), toast(1), jam(64))));
        assertEquals(1, bottles(pockets(toast(1), toast(1), NONE, jam(1))), "the inventory's own grid");
    }

    @Test
    void aShiftClickOwesOneForEachCraftReported() {
        assertEquals(3, bottles(table(toast(3), jam(16), toast(7)), table(toast(2), jam(15), toast(6)),
                table(toast(1), jam(14), toast(5))));
    }

    /** The last craft of a shift-click only partly fits: the server reports it for what fits, then for the rest. */
    @Test
    void aCraftReportedTwiceCountsOnce() {
        List<Cell> last = table(toast(1), toast(1), jam(1));
        assertEquals(1, bottles(last, last));
        assertEquals(2, bottles(table(toast(5), toast(5), jam(5)), table(toast(4), toast(4), jam(4)),
                table(toast(4), toast(4), jam(4))));
    }

    /** JEI's [+] or the recipe book fills the grid again between two clicks: the next craft is a craft like any other. */
    @Test
    void aGridFilledAgainAsItWasCountsInTheNextClick() {
        KitchenRemainders.Click click = new KitchenRemainders.Click();
        List<Cell> grid = table(toast(1), toast(1), jam(1));
        assertEquals(1, bottles(click, grid));
        assertEquals(1, bottles(click, grid));
    }

    // ---- no bottle from nothing ------------------------------------------------------------------------------------

    @Test
    void aClickThatMadeNothingOwesNothing() {
        assertEquals(0, bottles(), "a refused craft, a full inventory: the server reports nothing");
        assertEquals(0, bottles(table()));
    }

    @Test
    void aGridWithoutJamOwesNothing() {
        assertEquals(0, bottles(table(toast(2), toast(2), new Cell("cheese", 2))));
        assertEquals(0, bottles(table(plain(3), plain(1))), "a vanilla craft");
    }

    /** A jam that is still a honey bottle leaves its bottle by vanilla's own rule: it never counts here, so never two. */
    @Test
    void aJamOnABaseThatLeavesItsOwnBottleIsVanillas() {
        assertEquals(new Cell(null, 3), KitchenRemainders.cell("jam", 3, true));
        assertEquals(jam(3), KitchenRemainders.cell("jam", 3, false));
        assertEquals(plain(2), KitchenRemainders.cell(null, 2, false));
        assertEquals(0, bottles(table(toast(2), toast(2), KitchenRemainders.cell("jam", 1, true))));
        // one of each in a grid: only the jam of the day is the Kitchen's
        assertEquals(1, bottles(table(KitchenRemainders.cell("jam", 1, true), jam(1))));
    }

    @Test
    void twoSlotsOfJamEachCount() {
        // no recipe takes two jam today; one that did would hand back two bottles a craft
        assertEquals(2, bottles(table(jam(3), toast(3), jam(1))));
    }

    @Test
    void aCellIsNeverLessThanEmpty() {
        assertEquals(Cell.EMPTY, new Cell("jam", 0));
        assertEquals(Cell.EMPTY, new Cell("jam", -4));
        assertEquals(1, jam(1).amount());
    }

    // ---- a crafter ---------------------------------------------------------------------------------------------------

    @Test
    void aCrafterOwesOneForEachSlotOfJam() {
        assertEquals(Map.of(Material.GLASS_BOTTLE, 1), KitchenRemainders.owed(table(toast(1), toast(1), jam(1))));
        assertEquals(Map.of(Material.GLASS_BOTTLE, 1), KitchenRemainders.owed(table(toast(9), toast(9), jam(16))),
                "a crafter makes one each time, whatever the stacks");
        assertEquals(Map.of(Material.GLASS_BOTTLE, 2), KitchenRemainders.owed(table(jam(4), toast(1), jam(1))));
        assertEquals(Map.of(), KitchenRemainders.owed(table(toast(1), toast(1), plain(1))));
        assertEquals(Map.of(), KitchenRemainders.owed(table(toast(1), KitchenRemainders.cell("jam", 1, true))),
                "a jam that is still a honey bottle: vanilla's crafter puts its bottle out itself");
        assertEquals(Map.of(), KitchenRemainders.owed(table()));
    }

    @Test
    void aCraftersFrontIsTheFirstWordOfItsOrientation() {
        for (Orientation o : Orientation.values()) {
            BlockFace front = KitchenRemainders.front(o.name());
            assertNotNull(front, o.name());
            assertTrue(o.name().startsWith(front.name() + "_"), o.name() + " -> " + front);
        }
        assertEquals(12, Orientation.values().length);
        assertEquals(BlockFace.NORTH, KitchenRemainders.front("north_up"));
        assertEquals(BlockFace.DOWN, KitchenRemainders.front("DOWN_EAST"));
        assertEquals(BlockFace.UP, KitchenRemainders.front("UP_WEST"));
        assertNull(KitchenRemainders.front("sideways_up"));
        assertNull(KitchenRemainders.front(null));
    }
}
