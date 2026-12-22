package com.dierks.homecraft.gui.food;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.Cookbook;
import com.dierks.homecraft.food.Cookbook.Cell;
import com.dierks.homecraft.food.Cookbook.Page;
import com.dierks.homecraft.food.Cookbook.Place;
import com.dierks.homecraft.food.Cookbook.Reading;
import com.dierks.homecraft.food.Cookbook.Section;
import com.dierks.homecraft.food.Cookbook.Sheet;
import com.dierks.homecraft.food.CookbookItem;
import com.dierks.homecraft.food.Dish;
import com.dierks.homecraft.food.FoodCatalog;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.food.KitchenService;
import com.dierks.homecraft.food.farm.Crop;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.pack.CropArt;
import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * 0.64.0, the Cookbook: every food, ingredient and crop by its picture, and how each is made, in pictures. Opened by
 * {@code /hcm cookbook}, by right-clicking the Cookbook item ({@link CookbookItem}) and from the PC. What stands where is
 * {@link Cookbook} (pure); this draws it.
 *
 * <p>Read like a book: a contents page with the six sections, pages turned with the arrows in the bottom corners, and
 * each food's recipe on a page of its own (a tap on a food opens it; a tap on an ingredient that is made in the Kitchen,
 * or grown, opens that one's page; Back goes to the screen you came from, also after turning pages: {@link Reading}).
 * Written for a four-year-old who can't read: every tile is the thing itself, drawn by the pack for a viewer whose pack loaded and as its vanilla stand-in otherwise, and
 * the only words are the things' own names when the mouse is on them.
 *
 * <p>Nothing leaves it: like every {@link Menu}, each click and drag is cancelled ({@code gui.MenuListener}).
 */
public final class CookbookMenu extends Menu {

    /** The contents page. */
    private static final int CONTENTS = Cookbook.CONTENTS_PAGE;

    private final Player player;
    /** The screen shown and the screens the reader came through: what Back goes by ({@link Reading}). */
    private final Reading reading;
    /** The page of tiles shown ({@link #CONTENTS} for the contents page), when {@link #sheetId} is null. */
    private final int page;
    /** The food whose own page is shown, or null. */
    private final String sheetId;
    private final int way;
    /** Where Back on the contents page goes: wherever the book was opened from (the PC), or null to close. */
    private final Runnable leave;
    private final Predicate<String> on;
    private final List<Page> pages;
    private final boolean draws;

    private CookbookMenu(HomeCraftManagement plugin, Player player, Reading reading, Runnable leave) {
        super(plugin);
        this.player = player;
        this.reading = reading;
        this.leave = leave;
        this.on = id -> plugin.config().kitchen().on(id);
        this.pages = Cookbook.pages(on);
        Place here = reading.here();
        this.sheetId = here.sheet() == null ? null : Cookbook.sheetId(here.sheet());
        this.page = sheetId != null ? CONTENTS : Math.max(CONTENTS, Math.min(pages.size() - 1, here.page()));
        this.way = here.way();
        KitchenService kitchen = plugin.kitchen();
        this.draws = kitchen != null && kitchen.draws(player);
        init(Cookbook.SIZE, Text.of(title()));
    }

    /**
     * Open the Cookbook at its contents page. {@code back} is where its Back goes (the PC), or {@code null} to close.
     * Says so and opens nothing while the Kitchen is off.
     */
    public static boolean open(HomeCraftManagement plugin, Player player, Runnable back) {
        if (!plugin.config().kitchen().enabled()) {
            player.sendMessage(Text.of("&7The Kitchen is closed."));
            return false;
        }
        new CookbookMenu(plugin, player, Reading.start(), back).open(player);
        return true;
    }

    /** Whether {@code player} is reading the Cookbook now. */
    public static boolean reading(Player player) {
        return player.getOpenInventory().getTopInventory().getHolder(false) instanceof CookbookMenu;
    }

    private String title() {
        if (sheetId != null) {
            return MenuStyle.title("Cookbook", name(sheetId));
        }
        if (page == CONTENTS) {
            return MenuStyle.title("Cookbook");
        }
        Page p = pages.get(page);
        return MenuStyle.title("Cookbook", p.section().title() + (p.parts() > 1 ? " " + (p.part() + 1) : ""));
    }

    /** A thing's plain name: a dish's, a crop's, a seed packet's. */
    static String name(String id) {
        Dish d = FoodCatalog.get(id);
        if (d != null) {
            return d.name();
        }
        Crop crop = Crop.byProduce(id);
        if (crop != null) {
            return crop.displayName();
        }
        Crop seeds = Crop.bySeeds(id);
        return seeds != null ? seeds.seedsName() : id;
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /** {@code amount} of the thing itself, in the look this viewer's pack draws. */
    private ItemStack food(String id, int amount) {
        ItemStack item = KitchenItems.look(id, amount, draws);
        return item != null ? item : Menus.icon(Material.BARRIER, "&c" + id);
    }

    /** A section's tile: its food's picture under the section's one word. */
    private ItemStack sectionTile(Section s, boolean here) {
        ItemStack item = food(s.icon(), 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.of((here ? "&l" : "") + s.colour() + (here ? "&l" : "") + s.title()));
            meta.lore(null);
            meta.setEnchantmentGlintOverride(here);
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * A button that turns the page (back or on): the pack's painted arrow ({@code hcm:cookbook_prev},
     * {@code hcm:cookbook_next}) for a viewer whose pack loaded, the plain vanilla arrow it is made of for anyone else.
     */
    private ItemStack turn(ItemStack button, boolean next) {
        if (draws) {
            button.setData(DataComponentTypes.ITEM_MODEL, Key.key(FoodArt.modelId(next ? FoodArt.NEXT : FoodArt.PREV)));
        }
        return button;
    }

    /** Back or Close: the pack's painted button ({@code hcm:cookbook_back}, {@code hcm:cookbook_close}), or the barrier. */
    private ItemStack exit(boolean back) {
        ItemStack button = Menus.exit(back);
        if (draws) {
            button.setData(DataComponentTypes.ITEM_MODEL, Key.key(FoodArt.modelId(back ? FoodArt.BACK : FoodArt.CLOSE)));
        }
        return button;
    }

    /** The arrow between the pictures: the pack's fat green one, a vanilla arrow without the pack. */
    private ItemStack arrow() {
        ItemStack item = Menus.icon(Material.ARROW, "&f→");
        if (draws) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(FoodArt.modelId(FoodArt.ARROW)));
        }
        return item;
    }

    /** A crop's ripe plant: the farm's own picture of it (its last stage), grown wheat without the pack. */
    private ItemStack plant(Crop crop) {
        ItemStack item = Menus.icon(draws ? crop.seedsBase() : Material.WHEAT, crop.colour() + crop.displayName()
                + " plant");
        if (draws) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(CropArt.modelId(crop.id(), Crop.RIPE)));
        }
        return com.dierks.homecraft.food.Bases.inert(item); // a picture only: nothing of the item underneath
    }

    /** A plain vanilla thing, as itself; when another does as well (salmon or cod), one line says so. */
    private static ItemStack plain(List<Material> any) {
        ItemStack item = new ItemStack(any.getFirst());
        if (any.size() > 1) {
            List<String> others = new ArrayList<>();
            for (Material m : any.subList(1, any.size())) {
                others.add(m.name().toLowerCase(Locale.ROOT).replace('_', ' '));
            }
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.lore(Menus.lore("&7or " + String.join(", ", others)));
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    // ---- the screens -------------------------------------------------------------------------------------------------

    /** On to another screen: this one goes on the trail (the contents page empties it), so Back comes back here. */
    private void go(Place to) {
        show(reading.to(to));
    }

    private void show(Reading next) {
        new CookbookMenu(plugin, player, next, leave).open(player);
    }

    /** {@code id}'s own page, its Back coming here. */
    private void openSheet(String id) {
        go(Place.sheet(id));
    }

    /** Back: the screen the reader came from; from the front of the book, out of it (to the PC, or closed). */
    private void back(org.bukkit.event.inventory.InventoryClickEvent e) {
        Reading before = reading.back();
        if (before != null) {
            show(before);
        } else if (leave != null) {
            leave.run();
        } else {
            e.getWhoClicked().closeInventory();
        }
    }

    @Override
    protected void build() {
        for (int i = 0; i < Cookbook.SIZE; i++) {
            set(i, Menus.FILLER, null);
        }
        if (sheetId != null) {
            buildSheet();
        } else if (page == CONTENTS) {
            buildContents();
        } else {
            buildPage();
        }
    }

    private void buildContents() {
        set(Cookbook.HOME, food(CookbookItem.ID, 1), null);
        Section[] sections = Section.values();
        for (int i = 0; i < sections.length && i < Cookbook.CONTENTS.length; i++) {
            int first = Cookbook.pageOf(pages, sections[i]);
            if (first >= 0) {
                set(Cookbook.CONTENTS[i], sectionTile(sections[i], false), e -> go(Place.page(first)));
            }
        }
        if (!pages.isEmpty()) {
            set(MenuStyle.NEXT, turn(Menus.nextPage(1, pages.size()), true), e -> go(Place.page(0)));
        }
        set(MenuStyle.EXIT, exit(leave != null), this::back); // the front of the book: Back leaves it
    }

    private void buildPage() {
        Page p = pages.get(page);
        header(p.section());
        for (int i = 0; i < p.ids().size(); i++) {
            String id = p.ids().get(i);
            boolean opens = Cookbook.has(id, on);
            set(p.slots().get(i), food(id, 1), opens ? e -> openSheet(id) : null);
        }
        if (page > 0) {
            set(MenuStyle.PREV, turn(Menus.prevPage(page, pages.size()), false), e -> go(Place.page(page - 1)));
        } else {
            set(MenuStyle.PREV, turn(Menus.icon(Material.ARROW, "&f◀ Cookbook"), false), e -> go(Place.CONTENTS));
        }
        if (page < pages.size() - 1) {
            set(MenuStyle.NEXT, turn(Menus.nextPage(page + 2, pages.size()), true), e -> go(Place.page(page + 1)));
        }
        set(MenuStyle.EXIT, exit(true), this::back);
    }

    /** A page's header: the six sections (this one lit), the Cookbook in the middle (back to the contents). */
    private void header(Section here) {
        Section[] sections = Section.values();
        for (int i = 0; i < sections.length && i < Cookbook.TABS.length; i++) {
            Section s = sections[i];
            int first = Cookbook.pageOf(pages, s);
            if (first < 0) {
                continue;
            }
            set(Cookbook.TABS[i], sectionTile(s, s == here), s == here ? null : e -> go(Place.page(first)));
        }
        set(Cookbook.HOME, food(CookbookItem.ID, 1), e -> go(Place.CONTENTS));
    }

    private void buildSheet() {
        Sheet sheet = Cookbook.sheet(sheetId, way, on);
        if (sheet == null) {
            buildContents(); // left out since the page was opened: the contents
            return;
        }
        if (sheet.grid()) {
            for (int slot : Cookbook.GRID) {
                set(slot, null, null); // the crafting grid's empty squares
            }
        }
        for (Cell c : sheet.cells()) {
            ItemStack item = switch (c.what()) {
                case TITLE, RESULT -> food(c.food(), c.amount());
                case PART -> c.food() != null ? food(c.food(), 1) : plain(c.plain());
                case ARROW -> arrow();
                case STATION, EXTRA -> new ItemStack(c.plain().getFirst());
                case PLANT -> plant(Crop.byProduce(c.food()));
            };
            String opens = c.opens();
            set(c.slot(), item, opens == null || opens.equals(sheetId) ? null : e -> openSheet(opens));
        }
        if (sheet.ways() > 1) {
            set(8, Menus.count(Menus.icon(Material.BOOK, "&fAnother way"), sheet.way() + 1),
                    e -> show(reading.way(sheet.way() + 1))); // the same food: nothing new to go back to
        }
        // the page before and the page after, in the book's order; Back from either comes back to this page
        List<String> order = Cookbook.order(on);
        int i = order.indexOf(sheetId);
        if (i > 0) {
            String prev = order.get(i - 1);
            set(MenuStyle.PREV, turn(Menus.icon(Material.ARROW, "&f◀ " + name(prev)), false),
                    e -> go(Place.sheet(prev)));
        }
        if (i >= 0 && i < order.size() - 1) {
            String next = order.get(i + 1);
            set(MenuStyle.NEXT, turn(Menus.icon(Material.ARROW, "&f" + name(next) + " ▶"), true),
                    e -> go(Place.sheet(next)));
        }
        set(MenuStyle.EXIT, exit(true), this::back);
    }
}
