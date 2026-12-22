package com.dierks.homecraft.gui.food;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.Cookbook;
import com.dierks.homecraft.food.Cookbook.Cell;
import com.dierks.homecraft.food.Cookbook.Page;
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
 * or grown, opens that one's page; Back goes to where you came from). Written for a four-year-old who can't read: every
 * tile is the thing itself, drawn by the pack for a viewer whose pack loaded and as its vanilla stand-in otherwise, and
 * the only words are the things' own names when the mouse is on them.
 *
 * <p>Nothing leaves it: like every {@link Menu}, each click and drag is cancelled ({@code gui.MenuListener}).
 */
public final class CookbookMenu extends Menu {

    /** The contents page. */
    private static final int CONTENTS = -1;

    private final Player player;
    /** The page of tiles shown ({@link #CONTENTS} for the contents page), when {@link #sheetId} is null. */
    private final int page;
    /** The food whose own page is shown, or null. */
    private final String sheetId;
    private final int way;
    /** Where Back goes from here: the screen before, or (the contents page only) wherever the book was opened from. */
    private final Runnable back;
    private final Predicate<String> on;
    private final List<Page> pages;
    private final boolean draws;

    private CookbookMenu(HomeCraftManagement plugin, Player player, int page, String sheetId, int way, Runnable back) {
        super(plugin);
        this.player = player;
        this.back = back;
        this.on = id -> plugin.config().kitchen().on(id);
        this.pages = Cookbook.pages(on);
        this.page = sheetId != null ? CONTENTS : Math.max(CONTENTS, Math.min(pages.size() - 1, page));
        this.sheetId = sheetId == null ? null : Cookbook.sheetId(sheetId);
        this.way = way;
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
        new CookbookMenu(plugin, player, CONTENTS, null, 0, back).open(player);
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

    private CookbookMenu at(int page) {
        return new CookbookMenu(plugin, player, page, null, 0, back);
    }

    /** {@code id}'s own page, its Back coming here. */
    private void openSheet(String id) {
        new CookbookMenu(plugin, player, CONTENTS, id, 0, () -> reopen().open(player)).open(player);
    }

    /** This screen again (for the Back of a page opened from it). */
    private CookbookMenu reopen() {
        return new CookbookMenu(plugin, player, page, sheetId, way, back);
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
                set(Cookbook.CONTENTS[i], sectionTile(sections[i], false), e -> at(first).open(player));
            }
        }
        if (!pages.isEmpty()) {
            set(MenuStyle.NEXT, Menus.nextPage(1, pages.size()), e -> at(0).open(player));
        }
        set(MenuStyle.EXIT, Menus.exit(back != null), e -> {
            if (back != null) {
                back.run();
            } else {
                e.getWhoClicked().closeInventory();
            }
        });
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
            set(MenuStyle.PREV, Menus.prevPage(page, pages.size()), e -> at(page - 1).open(player));
        } else {
            set(MenuStyle.PREV, Menus.icon(Material.ARROW, "&f◀ Cookbook"), e -> at(CONTENTS).open(player));
        }
        if (page < pages.size() - 1) {
            set(MenuStyle.NEXT, Menus.nextPage(page + 2, pages.size()), e -> at(page + 1).open(player));
        }
        set(MenuStyle.EXIT, Menus.exit(true), e -> at(CONTENTS).open(player));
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
            set(Cookbook.TABS[i], sectionTile(s, s == here), s == here ? null : e -> at(first).open(player));
        }
        set(Cookbook.HOME, food(CookbookItem.ID, 1), e -> at(CONTENTS).open(player));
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
                    e -> new CookbookMenu(plugin, player, CONTENTS, sheetId, sheet.way() + 1, back).open(player));
        }
        // the page before and the page after, in the book's order: the same Back as this page
        List<String> order = Cookbook.order(on);
        int i = order.indexOf(sheetId);
        if (i > 0) {
            String prev = order.get(i - 1);
            set(MenuStyle.PREV, Menus.icon(Material.ARROW, "&f◀ " + name(prev)),
                    e -> new CookbookMenu(plugin, player, CONTENTS, prev, 0, back).open(player));
        }
        if (i >= 0 && i < order.size() - 1) {
            String next = order.get(i + 1);
            set(MenuStyle.NEXT, Menus.icon(Material.ARROW, "&f" + name(next) + " ▶"),
                    e -> new CookbookMenu(plugin, player, CONTENTS, next, 0, back).open(player));
        }
        set(MenuStyle.EXIT, Menus.exit(true), e -> {
            if (back != null) {
                back.run();
            } else {
                at(CONTENTS).open(player);
            }
        });
    }
}
