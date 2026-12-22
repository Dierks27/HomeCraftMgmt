package com.dierks.homecraft.food;

import com.dierks.homecraft.food.KitchenRecipe.Kind;
import com.dierks.homecraft.food.KitchenRecipe.Part;
import com.dierks.homecraft.food.KitchenRecipe.Station;
import com.dierks.homecraft.food.farm.Crop;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 0.64.0, the Cookbook's pages (pure, no server): what is on each page of the picture Cookbook and where. The screen
 * that draws them is {@code gui.food.CookbookMenu}; the item you hold is {@link CookbookItem}.
 *
 * <p><b>Why.</b> Lilah is four and can't read. JEI's list shows the foods only where a recipe makes them, and its
 * ingredient slots show the plain vanilla stand-ins; the crops and their seeds are in no recipe at all. The Cookbook
 * shows every food, ingredient, crop and seed packet by its picture, and how each is made, in pictures.
 *
 * <p><b>The book.</b> A contents page with the six {@link Section}s ({@link #CONTENTS}); then the pages, in order
 * ({@link #pages}): meals, breakfast, treats, drinks, ingredients and the garden, each food a tile. A tile opens the
 * food's own page ({@link #sheet}): what goes in laid out as in a crafting grid, an arrow, where it is made (a crafting
 * table; a furnace, a smoker, a campfire), an arrow and what comes out. A crop's page is the way from grass to plate:
 * grass, its seed packet, farmland (rice: with water under it), the ripe plant and the produce. An ingredient that has
 * a page of its own opens it ({@link Cell#opens}). Back goes to the screen the reader came from ({@link Reading}).
 *
 * <p>Every screen is {@link #SIZE} slots. Row 0 is the header ({@link #TABS}, {@link #HOME}), the bottom row the way
 * around, as {@code gui.MenuStyle} has it for every HCM screen.
 */
public final class Cookbook {

    /** Every Cookbook screen's size. */
    public static final int SIZE = 54;
    /** The most tiles on one page: four rows of seven. */
    public static final int PER_PAGE = 28;

    /** The book's sections, in the order of its pages. Append new ones at the end. */
    public enum Section {
        MEALS("Meals", "&6", "pizza", Dish.Group.MEAL),
        BREAKFAST("Breakfast", "&e", "pancakes", Dish.Group.BREAKFAST),
        TREATS("Treats", "&d", "ice_cream_cone", Dish.Group.TREAT),
        DRINKS("Drinks", "&b", "apple_juice", Dish.Group.DRINK),
        INGREDIENTS("Ingredients", "&f", "cheese", Dish.Group.INGREDIENT),
        /** The crops' produce and their seed packets. */
        GARDEN("Garden", "&a", "tomato", null);

        private final String title;
        private final String colour;
        private final String icon;
        private final Dish.Group group;

        Section(String title, String colour, String icon, Dish.Group group) {
            this.title = title;
            this.colour = colour;
            this.icon = icon;
            this.group = group;
        }

        /** Its one word. */
        public String title() {
            return title;
        }

        /** Its name's colour code. */
        public String colour() {
            return colour;
        }

        /** The food whose picture stands for it on the contents page and the tabs. */
        public String icon() {
            return icon;
        }

        /** The catalog group it shows, or {@code null} for the garden. */
        public Dish.Group group() {
            return group;
        }
    }

    /** Where the six sections stand on the contents page: two rows of three, well apart. */
    public static final int[] CONTENTS = {11, 13, 15, 29, 31, 33};
    /** Where the six sections stand in a page's header. */
    public static final int[] TABS = {1, 2, 3, 5, 6, 7};
    /** The header's middle: the Cookbook itself (on a page: back to the contents). */
    public static final int HOME = 4;

    private static final int[] ROWS_ALL = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32,
            33, 34, 37, 38, 39, 40, 41, 42, 43};
    /** The garden: the produce in a row, each crop's seed packet under it. */
    private static final int GARDEN_PRODUCE = 19;
    private static final int GARDEN_SEEDS = 28;

    /** A food's page: the crafting grid (three by three), reading order. */
    public static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    /** A food's page: the picture of what the page is about, in the header. */
    public static final int TITLE = 4;
    /** A food's page: the arrow from what goes in. */
    public static final int ARROW_IN = 22;
    /** A food's page: where it is made (a second and third station stand above and below). */
    public static final int STATION = 23;
    /** A food's page: the arrow to what comes out. */
    public static final int ARROW_OUT = 24;
    /** A food's page: what comes out. */
    public static final int RESULT = 25;
    /** A crop's page: grass, its seed packet, farmland, the ripe plant and the produce, an arrow between each. */
    public static final int[] CROP_ROW = {18, 20, 22, 24, 26};
    /** A crop's page: the water under the farmland (rice). */
    public static final int CROP_WATER = 31;

    private Cookbook() {
    }

    // ---- the pages -------------------------------------------------------------------------------------------------

    /**
     * One page of tiles.
     *
     * @param section its section
     * @param part    which page of the section this is, from 0
     * @param parts   how many pages the section has
     * @param ids     the ids on it, in order
     * @param slots   where each stands
     */
    public record Page(Section section, int part, int parts, List<String> ids, List<Integer> slots) {

        /** The id at {@code slot}, or {@code null}. */
        public String at(int slot) {
            int i = slots.indexOf(slot);
            return i < 0 ? null : ids.get(i);
        }
    }

    /**
     * What a section lists, in order: its group's dishes that are made ({@code on}: the Kitchen's switch for an id); the
     * garden's six produce and then their six seed packets.
     */
    public static List<String> ids(Section s, Predicate<String> on) {
        List<String> out = new ArrayList<>();
        if (s.group() == null) {
            out.addAll(FoodTag.PRODUCE);
            for (String produce : FoodTag.PRODUCE) {
                out.add(FoodTag.seedsOf(produce));
            }
            return out;
        }
        for (Dish d : FoodCatalog.of(s.group())) {
            if (on == null || on.test(d.id())) {
                out.add(d.id());
            }
        }
        return out;
    }

    /** The book's pages after the contents, in order: each section's, a section with nothing in it left out. */
    public static List<Page> pages(Predicate<String> on) {
        List<Page> out = new ArrayList<>();
        for (Section s : Section.values()) {
            List<String> ids = ids(s, on);
            if (ids.isEmpty()) {
                continue;
            }
            if (s.group() == null) {
                List<Integer> slots = new ArrayList<>();
                int n = FoodTag.PRODUCE.size();
                for (int i = 0; i < ids.size(); i++) {
                    slots.add(i < n ? GARDEN_PRODUCE + i : GARDEN_SEEDS + i - n);
                }
                out.add(new Page(s, 0, 1, List.copyOf(ids), List.copyOf(slots)));
                continue;
            }
            int parts = (ids.size() + PER_PAGE - 1) / PER_PAGE;
            for (int p = 0; p < parts; p++) {
                List<String> here = ids.subList(p * PER_PAGE, Math.min(ids.size(), (p + 1) * PER_PAGE));
                out.add(new Page(s, p, parts, List.copyOf(here), tiles(here.size())));
            }
        }
        return out;
    }

    /** Where {@code n} tiles stand: seven to a row, the two middle rows first, all four for a full page. */
    static List<Integer> tiles(int n) {
        List<Integer> out = new ArrayList<>();
        int skip = n <= 14 ? 7 : 0; // a short page starts on the second row, so it sits in the middle
        for (int i = 0; i < n; i++) {
            out.add(ROWS_ALL[skip + i]);
        }
        return out;
    }

    /** The first page of {@code section} in {@code pages}, or -1. */
    public static int pageOf(List<Page> pages, Section section) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).section() == section) {
                return i;
            }
        }
        return -1;
    }

    /** The page {@code id} is on in {@code pages} (a seed packet's or a dish's own), or -1. */
    public static int pageOf(List<Page> pages, String id) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).ids().contains(id)) {
                return i;
            }
        }
        return -1;
    }

    // ---- a food's own page -----------------------------------------------------------------------------------------

    /** What stands in a slot of a food's page. Append new kinds at the end. */
    public enum What {
        /** The picture of what the page is about. */
        TITLE,
        /** Something that goes in: a Kitchen item ({@link Cell#food}) or a plain vanilla one ({@link Cell#plain}). */
        PART,
        /** An arrow to the right. */
        ARROW,
        /** Where it is made: a crafting table, a furnace, a smoker, a campfire; farmland. */
        STATION,
        /** Something beside the station: the water rice grows by. */
        EXTRA,
        /** The ripe plant of the crop {@link Cell#food}. */
        PLANT,
        /** What comes out, {@link Cell#amount} of it. */
        RESULT
    }

    /**
     * One slot of a food's page.
     *
     * @param slot   where
     * @param what   what stands there
     * @param food   the Kitchen id (a dish, produce, seeds; a plant's crop), or {@code null} for a plain vanilla item
     * @param plain  the plain vanilla item or items (any one of them does; the first is shown), or empty
     * @param amount how many (1 but for a result)
     * @param opens  the id whose page a tap opens, or {@code null}
     */
    public record Cell(int slot, What what, String food, List<Material> plain, int amount, String opens) {
    }

    /**
     * A food's own page.
     *
     * @param id    what it is about (a dish, or a crop's produce)
     * @param way   which of its ways this is, from 0
     * @param ways  how many ways there are to make it
     * @param grid  whether what goes in is laid out in a crafting grid ({@link #GRID}: its other slots are left empty)
     * @param cells what stands where
     */
    public record Sheet(String id, int way, int ways, boolean grid, List<Cell> cells) {

        /** The cell at {@code slot}, or {@code null}. */
        public Cell at(int slot) {
            for (Cell c : cells) {
                if (c.slot() == slot) {
                    return c;
                }
            }
            return null;
        }

        /** The cells of one kind, in slot order. */
        public List<Cell> of(What what) {
            List<Cell> out = new ArrayList<>();
            for (Cell c : cells) {
                if (c.what() == what) {
                    out.add(c);
                }
            }
            out.sort(java.util.Comparator.comparingInt(Cell::slot));
            return out;
        }
    }

    /** The id whose page shows {@code id}: a seed packet's is its crop's ({@code tomato_seeds}: {@code tomato}). */
    public static String sheetId(String id) {
        Crop seeds = Crop.bySeeds(id);
        return seeds != null ? seeds.id() : id;
    }

    /** How many ways there are to get {@code id}: its recipes; one for a crop (grow it); 0 for anything else. */
    public static int ways(String id) {
        String of = sheetId(id);
        if (Crop.byProduce(of) != null) {
            return 1;
        }
        return FoodCatalog.get(of) == null ? 0 : KitchenRecipes.making(of).size();
    }

    /** Whether {@code id} has a page of its own: something made (and not left out), or a crop. */
    public static boolean has(String id, Predicate<String> on) {
        if (id == null || ways(id) == 0) {
            return false;
        }
        String of = sheetId(id);
        return Crop.byProduce(of) != null || on == null || on.test(of);
    }

    /**
     * The page of {@code id} (a seed packet's is its crop's), its {@code way}-th way round, or {@code null} when it has
     * none ({@link #has}).
     */
    public static Sheet sheet(String id, int way, Predicate<String> on) {
        if (!has(id, on)) {
            return null;
        }
        String of = sheetId(id);
        Crop crop = Crop.byProduce(of);
        if (crop != null) {
            return cropSheet(crop);
        }
        List<KitchenRecipe> making = KitchenRecipes.making(of);
        int w = Math.floorMod(way, making.size());
        KitchenRecipe r = making.get(w);
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(TITLE, What.TITLE, of, List.of(), 1, null));
        boolean craft = r.kind() == Kind.CRAFT;
        int[] at = craft ? partSlots(r.parts().size()) : new int[]{GRID[4]};
        for (int i = 0; i < r.parts().size() && i < at.length; i++) {
            Part p = r.parts().get(i);
            if (p.tagged()) {
                cells.add(new Cell(at[i], What.PART, p.food(), List.of(), 1, has(p.food(), on) ? sheetId(p.food())
                        : null));
            } else {
                cells.add(new Cell(at[i], What.PART, null, p.plain(), 1, null));
            }
        }
        cells.add(new Cell(ARROW_IN, What.ARROW, null, List.of(), 1, null));
        if (craft) {
            cells.add(new Cell(STATION, What.STATION, null, List.of(Material.CRAFTING_TABLE), 1, null));
        } else {
            List<Material> blocks = new ArrayList<>();
            for (Station s : Station.values()) {
                if (r.stations().contains(s)) {
                    blocks.add(block(s));
                }
            }
            int[] where = stationSlots(blocks.size());
            for (int i = 0; i < blocks.size() && i < where.length; i++) {
                cells.add(new Cell(where[i], What.STATION, null, List.of(blocks.get(i)), 1, null));
            }
        }
        cells.add(new Cell(ARROW_OUT, What.ARROW, null, List.of(), 1, null));
        cells.add(new Cell(RESULT, What.RESULT, of, List.of(), r.amount(), null));
        return new Sheet(of, w, making.size(), craft, List.copyOf(cells));
    }

    /** Grass, the seed packet, farmland (rice: water under it), the ripe plant, the produce; an arrow between each. */
    private static Sheet cropSheet(Crop crop) {
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(TITLE, What.TITLE, crop.id(), List.of(), 1, null));
        cells.add(new Cell(CROP_ROW[0], What.PART, null, List.of(Material.SHORT_GRASS, Material.FERN), 1, null));
        cells.add(new Cell(CROP_ROW[1], What.PART, crop.seedsId(), List.of(), 1, null));
        cells.add(new Cell(CROP_ROW[2], What.STATION, null, List.of(Material.FARMLAND), 1, null));
        cells.add(new Cell(CROP_ROW[3], What.PLANT, crop.id(), List.of(), 1, null));
        cells.add(new Cell(CROP_ROW[4], What.RESULT, crop.id(), List.of(), 1, null));
        for (int i = 0; i + 1 < CROP_ROW.length; i++) {
            cells.add(new Cell(CROP_ROW[i] + 1, What.ARROW, null, List.of(), 1, null));
        }
        if (crop.wantsWater()) {
            cells.add(new Cell(CROP_WATER, What.EXTRA, null, List.of(Material.WATER_BUCKET), 1, null));
        }
        return new Sheet(crop.id(), 0, 1, false, List.copyOf(cells));
    }

    /** The block a station is. */
    public static Material block(Station s) {
        return switch (s) {
            case FURNACE -> Material.FURNACE;
            case SMOKER -> Material.SMOKER;
            case CAMPFIRE -> Material.CAMPFIRE;
        };
    }

    /**
     * Where {@code n} parts lie in the grid: up to three in the middle row, four as a square (it fits the inventory's own
     * grid), more from the top row on.
     */
    static int[] partSlots(int n) {
        return switch (Math.max(0, Math.min(9, n))) {
            case 0 -> new int[0];
            case 1 -> new int[]{GRID[4]};
            case 2 -> new int[]{GRID[3], GRID[4]};
            case 3 -> new int[]{GRID[3], GRID[4], GRID[5]};
            case 4 -> new int[]{GRID[0], GRID[1], GRID[3], GRID[4]};
            default -> java.util.Arrays.copyOf(GRID, Math.min(9, n));
        };
    }

    /** Where {@code n} stations stand: the first beside the arrows, a second below, a third above. */
    static int[] stationSlots(int n) {
        return switch (n) {
            case 1 -> new int[]{STATION};
            case 2 -> new int[]{STATION, STATION + 9};
            default -> new int[]{STATION - 9, STATION, STATION + 9};
        };
    }

    /** Every id with a page of its own, in the book's order (a crop once: its seed packet's page is the crop's). */
    public static List<String> order(Predicate<String> on) {
        Set<String> out = new LinkedHashSet<>();
        for (Page p : pages(on)) {
            for (String id : p.ids()) {
                if (has(id, on)) {
                    out.add(sheetId(id));
                }
            }
        }
        return List.copyOf(out);
    }

    // ---- the way back ------------------------------------------------------------------------------------------------

    /** The page number that means the contents page. */
    public static final int CONTENTS_PAGE = -1;
    /** The most screens Back remembers; older ones are forgotten. */
    public static final int TRAIL_MAX = 32;

    /**
     * One screen of the book.
     *
     * @param page  the page of tiles ({@link #CONTENTS_PAGE}: the contents page), when {@code sheet} is null
     * @param sheet the id whose own page it is ({@link #sheetId}), or {@code null}
     * @param way   which of that food's ways is shown (0 on a page of tiles)
     */
    public record Place(int page, String sheet, int way) {

        /** The contents page. */
        public static final Place CONTENTS = new Place(CONTENTS_PAGE, null, 0);

        /** The {@code n}-th page of tiles, from 0. */
        public static Place page(int n) {
            return n < 0 ? CONTENTS : new Place(n, null, 0);
        }

        /** {@code id}'s own page (a seed packet's is its crop's), its first way. */
        public static Place sheet(String id) {
            return new Place(CONTENTS_PAGE, sheetId(id), 0);
        }

        /** Whether this is the contents page. */
        public boolean contents() {
            return sheet == null && page < 0;
        }
    }

    /**
     * Where a reader is, and the screens they came through to get there (pure): the Cookbook's Back.
     *
     * <p><b>The rule.</b>
     * <ol>
     *   <li>The book opens at the contents page with an empty trail.</li>
     *   <li>Every move to another screen puts the screen being left on the end of the trail: a tap on a section, on a
     *       food, on an ingredient or a seed packet, and every turn of a page with an arrow, on the pages of tiles and
     *       on a food's own page alike ({@link #to}).</li>
     *   <li>Back shows the last screen on the trail and takes it off ({@link #back}). So Back always shows the screen
     *       the reader was looking at just before this one, however they got here.</li>
     *   <li>Going to the contents page (the Cookbook in the header, the first page's "back to the Cookbook" arrow)
     *       empties the trail: it is the front of the book, and Back there leaves the book.</li>
     *   <li>"Another way" shows the same food made another way without adding to the trail ({@link #way}): Back still
     *       goes to where the reader came to this food from.</li>
     *   <li>The trail keeps the last {@link #TRAIL_MAX} screens. With nothing on it, Back shows the contents page, and
     *       from the contents page it leaves the book.</li>
     * </ol>
     *
     * <p>Before this the previous and next arrows of a food's page handed the new page the old page's Back, so the page
     * turned from was never remembered: from Brownie to Batter (a tap), on to Toasted Marshmallow (the left arrow), Back
     * showed Brownie.
     *
     * @param here  the screen shown
     * @param trail the screens before it, oldest first
     */
    public record Reading(Place here, List<Place> trail) {

        public Reading {
            here = here == null ? Place.CONTENTS : here;
            trail = List.copyOf(trail);
        }

        /** A book just opened. */
        public static Reading start() {
            return new Reading(Place.CONTENTS, List.of());
        }

        /** After moving to {@code next} (rules 2 and 4); the same screen again changes nothing. */
        public Reading to(Place next) {
            if (next == null || next.equals(here)) {
                return this;
            }
            if (next.contents()) {
                return start();
            }
            List<Place> longer = new ArrayList<>(trail);
            longer.add(here);
            while (longer.size() > TRAIL_MAX) {
                longer.removeFirst();
            }
            return new Reading(next, longer);
        }

        /** The same food made another way (rule 5); on a page of tiles nothing changes. */
        public Reading way(int way) {
            return here.sheet() == null ? this : new Reading(new Place(here.page(), here.sheet(), way), trail);
        }

        /** After Back (rules 3 and 6), or {@code null} when Back leaves the book. */
        public Reading back() {
            if (!trail.isEmpty()) {
                return new Reading(trail.getLast(), trail.subList(0, trail.size() - 1));
            }
            return here.contents() ? null : start();
        }
    }

    /** Every id the book shows anywhere on its pages of tiles. */
    public static Set<String> listed(Predicate<String> on) {
        Set<String> out = new LinkedHashSet<>();
        for (Page p : pages(on)) {
            out.addAll(p.ids());
        }
        return out;
    }
}
