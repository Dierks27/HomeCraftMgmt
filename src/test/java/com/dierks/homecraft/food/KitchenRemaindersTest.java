package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRemainders.Back;
import com.dierks.homecraft.food.KitchenRemainders.Cell;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Orientation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner: "if you have to use a bottle to make the jam, you should get your bottle back after you use it." One empty
 * glass bottle for each jam a recipe uses up, however the craft was clicked, and none for a craft that didn't happen.
 *
 * <p>The count is made from a crafting grid read before the craft and after it, so each way of taking a result is a
 * pair of grids here: what the server leaves in the grid after that click.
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

    /** How many bottles a craft from {@code before} to {@code after} hands back in all. */
    private static int bottles(List<Cell> before, List<Cell> after) {
        int n = 0;
        for (Back b : KitchenRemainders.back(before, after)) {
            assertEquals(Material.GLASS_BOTTLE, b.item());
            n += b.amount();
        }
        return n;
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
    void aClickMakesOneAndTheBottleGoesWhereTheJamWas() {
        List<Cell> before = table(toast(1), toast(1), jam(1));
        List<Cell> after = table();
        assertEquals(List.of(new Back(2, Material.GLASS_BOTTLE, 1, true)), KitchenRemainders.back(before, after),
                "the jam's slot is empty: the bottle is left there, as vanilla leaves a bucket");
    }

    @Test
    void aClickOnStacksMakesOneAndTheBottleGoesToTheInventory() {
        List<Cell> before = table(toast(16), toast(16), jam(5));
        List<Cell> after = table(toast(15), toast(15), jam(4));
        assertEquals(List.of(new Back(2, Material.GLASS_BOTTLE, 1, false)), KitchenRemainders.back(before, after),
                "jam is still in the slot: the bottle goes to the inventory");
    }

    @Test
    void aShiftClickMakesAsManyAsTheJamAllows() {
        List<Cell> before = table(toast(64), toast(64), jam(16));
        List<Cell> after = table(toast(48), toast(48), NONE);
        assertEquals(List.of(new Back(2, Material.GLASS_BOTTLE, 16, true)), KitchenRemainders.back(before, after));
        assertEquals(16, bottles(before, after), "sixteen jam, sixteen bottles");
    }

    @Test
    void aShiftClickStopsWhenTheToastRunsOut() {
        List<Cell> before = table(toast(3), jam(16), toast(7));
        List<Cell> after = table(NONE, jam(13), toast(4));
        assertEquals(3, bottles(before, after));
        assertFalse(KitchenRemainders.back(before, after).getFirst().slotFree());
    }

    @Test
    void aShiftClickStopsWhenTheInventoryIsFull() {
        List<Cell> before = table(toast(64), toast(64), jam(16));
        List<Cell> after = table(toast(57), toast(57), jam(9));
        assertEquals(7, bottles(before, after), "seven crafts fitted: seven bottles, not sixteen");
    }

    @Test
    void aNumberKeyOrADropKeyMakesOne() {
        List<Cell> before = table(NONE, toast(2), NONE, toast(2), jam(2));
        List<Cell> after = table(NONE, toast(1), NONE, toast(1), jam(1));
        assertEquals(1, bottles(before, after));
    }

    @Test
    void aHeldDropKeyMakesThemAll() {
        List<Cell> before = table(toast(4), toast(4), jam(4));
        List<Cell> after = table();
        assertEquals(4, bottles(before, after));
    }

    @Test
    void theInventorysOwnGridCountsTheSame() {
        assertEquals(List.of(new Back(3, Material.GLASS_BOTTLE, 1, true)),
                KitchenRemainders.back(pockets(toast(1), toast(1), NONE, jam(1)), pockets()));
        assertEquals(5, bottles(pockets(toast(8), toast(5), jam(9)), pockets(toast(3), NONE, jam(4))));
    }

    @Test
    void aGridTheRecipeBookFilledCountsTheSame() {
        // the book's fill for all: as many of each as the player has, the stacks evened out
        List<Cell> before = table(toast(6), toast(6), jam(6));
        assertEquals(1, bottles(before, table(toast(5), toast(5), jam(5))), "a click");
        assertEquals(6, bottles(before, table()), "a shift-click");
    }

    // ---- no bottle from nothing ------------------------------------------------------------------------------------

    @Test
    void aCraftThatMadeNothingOwesNothing() {
        List<Cell> grid = table(toast(16), toast(16), jam(5));
        assertEquals(List.of(), KitchenRemainders.back(grid, grid),
                "a click with something else on the cursor, a full inventory, a refused craft: the grid is as it was");
        assertEquals(List.of(), KitchenRemainders.back(table(), table()));
    }

    @Test
    void aGridWithoutJamOwesNothing() {
        List<Cell> before = table(toast(2), toast(2), new Cell("cheese", 2));
        assertFalse(KitchenRemainders.any(before));
        assertEquals(List.of(), KitchenRemainders.back(before, table(toast(1), toast(1), new Cell("cheese", 1))));
        assertEquals(List.of(), KitchenRemainders.back(table(plain(3), plain(1)), table(plain(2), NONE)),
                "a vanilla craft");
        assertTrue(KitchenRemainders.any(table(toast(1), toast(1), jam(1))));
    }

    /** A jam that is still a honey bottle leaves its bottle by vanilla's own rule: it never counts here, so never two. */
    @Test
    void aJamOnABaseThatLeavesItsOwnBottleIsVanillas() {
        assertEquals(new Cell(null, 3), KitchenRemainders.cell("jam", 3, true));
        assertEquals(jam(3), KitchenRemainders.cell("jam", 3, false));
        assertEquals(plain(2), KitchenRemainders.cell(null, 2, false));
        List<Cell> before = table(toast(2), toast(2), KitchenRemainders.cell("jam", 1, true));
        List<Cell> after = table(toast(1), toast(1), plain(1)); // vanilla left the glass bottle in the slot
        assertFalse(KitchenRemainders.any(before));
        assertEquals(List.of(), KitchenRemainders.back(before, after));
        // one of each in a grid: only the jam of the day is the Kitchen's
        before = table(KitchenRemainders.cell("jam", 1, true), jam(1));
        assertEquals(1, bottles(before, table(plain(1), NONE)));
    }

    @Test
    void whatReplacedTheJamOrAddedToItIsNoCraft() {
        List<Cell> before = table(toast(2), toast(2), jam(2));
        assertEquals(List.of(), KitchenRemainders.back(before, table(toast(2), toast(2), toast(2))),
                "something else is in the jam's slot");
        assertEquals(List.of(), KitchenRemainders.back(before, table(toast(2), toast(2), jam(9))), "more jam than before");
        assertEquals(List.of(), KitchenRemainders.back(before, table(toast(2), toast(2), plain(2))));
        assertEquals(List.of(), KitchenRemainders.back(before, pockets(toast(1), toast(1), jam(1))), "another grid");
    }

    /** A craft takes one from every slot, so a grid emptied some other way never counts for more than it could make. */
    @Test
    void neverMoreThanTheGridCouldHaveMade() {
        List<Cell> before = table(toast(1), toast(1), jam(64));
        assertEquals(1, KitchenRemainders.most(before));
        assertEquals(1, bottles(before, table()), "one toast each: one craft at most, whatever became of the jam");
        assertEquals(1, bottles(before, table(NONE, NONE, jam(63))));
        assertEquals(0, KitchenRemainders.most(table()));
        assertEquals(3, KitchenRemainders.most(table(plain(5), jam(3), toast(64))));
        assertArrayEquals(new int[]{0, 2, 2, 0, 0, 0, 0, 0, 0},
                KitchenRemainders.used(table(toast(2), jam(8), jam(2)), table()));
    }

    @Test
    void twoSlotsOfJamEachCount() {
        // no recipe takes two jam today; one that did would hand back two bottles a craft
        List<Cell> before = table(jam(3), toast(3), jam(1));
        List<Cell> after = table(jam(2), toast(2), NONE);
        assertEquals(List.of(new Back(0, Material.GLASS_BOTTLE, 1, false), new Back(2, Material.GLASS_BOTTLE, 1, true)),
                KitchenRemainders.back(before, after));
    }

    @Test
    void aCellIsNeverLessThanEmpty() {
        assertEquals(Cell.EMPTY, new Cell("jam", 0));
        assertEquals(Cell.EMPTY, new Cell("jam", -4));
        assertTrue(Cell.EMPTY.empty());
        assertFalse(jam(1).empty());
    }

    // ---- a crafter ---------------------------------------------------------------------------------------------------

    @Test
    void aCrafterOwesOneForEachSlotOfJam() {
        assertEquals(Map.of(Material.GLASS_BOTTLE, 1), KitchenRemainders.crafter(table(toast(1), toast(1), jam(1))));
        assertEquals(Map.of(Material.GLASS_BOTTLE, 1), KitchenRemainders.crafter(table(toast(9), toast(9), jam(16))),
                "a crafter makes one each time, whatever the stacks");
        assertEquals(Map.of(Material.GLASS_BOTTLE, 2), KitchenRemainders.crafter(table(jam(4), toast(1), jam(1))));
        assertEquals(Map.of(), KitchenRemainders.crafter(table(toast(1), toast(1), plain(1))));
        assertEquals(Map.of(), KitchenRemainders.crafter(table(toast(1), KitchenRemainders.cell("jam", 1, true))),
                "a jam that is still a honey bottle: vanilla's crafter puts its bottle out itself");
        assertEquals(Map.of(), KitchenRemainders.crafter(table()));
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
