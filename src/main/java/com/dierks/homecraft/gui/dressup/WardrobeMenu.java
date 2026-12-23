package com.dierks.homecraft.gui.dressup;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.DressCatalog;
import com.dierks.homecraft.dressup.DressRules;
import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.dressup.Outfit;
import com.dierks.homecraft.dressup.Piece;
import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.dressup.WardrobeLayout;
import com.dierks.homecraft.dressup.WardrobePage;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameScreen;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.unicorn.UnicornService;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.UUID;

/**
 * The Wardrobe's screen: everything there is to wear as big pictures, a row for each kind. What is yours is bright (and
 * shimmers while it is on); what isn't yet is a dark silhouette. One tap puts a piece on, one more takes it off; the
 * picture at the left end of a row is what you have on there (tap it to take it off); the hanger at the top right takes
 * everything off. A tap on a silhouette shows how it is got: a page that asks "buy it?" with its price in tokens and a
 * green and a red button, or the picture of its goal with how many are left. The unicorn is under the rows.
 *
 * <p>There are two pages with the same rows ({@link WardrobePage}): the princess's, pink, and the gentleman's, blue. The
 * picture at the bottom right (a top hat, a moustache and a bow tie; or a crown over a pink dress) turns to the other one,
 * and the Wardrobe opens at the page somebody used last.
 *
 * <p>Opened by {@code /hcm wardrobe} and by tapping a mirror: the Clubhouse's, or one in a house. A games screen ({@link GameScreen}), so
 * it opens in the Clubhouse and the Hub too: it never hands anyone an item (a piece worn at home goes into an armour
 * slot by {@link DressService}, not from here), and like every {@link Menu} each click and drag is cancelled.
 */
public final class WardrobeMenu extends Menu implements GameScreen {

    private final Player player;
    private final Runnable back;
    /** The piece whose "buy it?" or goal page is shown, or null on the wardrobe itself. */
    private final Piece asking;
    /** Whether the unicorn's "buy it?" page is shown. */
    private final boolean askingUnicorn;
    private final boolean draws;
    /** The page shown, and the one a piece's own page goes back to. */
    private final WardrobePage page;

    private WardrobeMenu(HomeCraftManagement plugin, Player player, Runnable back, Piece asking, boolean askingUnicorn) {
        super(plugin);
        this.page = plugin.wardrobe() == null ? WardrobePage.PRINCESS : plugin.wardrobe().page(player.getUniqueId());
        this.player = player;
        this.back = back;
        this.asking = asking;
        this.askingUnicorn = askingUnicorn;
        DressService service = plugin.wardrobe();
        this.draws = service != null && service.draws(player);
        init(WardrobeLayout.SIZE, Text.of(title(service)));
    }

    /** The title says the numbers a stack can't: what they have, or what this costs. */
    private String title(DressService service) {
        if (askingUnicorn) {
            int price = plugin.unicorns() == null || service == null || service.ownsUnicorn(player.getUniqueId()) ? 0
                    : plugin.unicorns().settings().price();
            return price > 0 ? MenuStyle.title("Unicorn", price + " tokens") : MenuStyle.title("Wardrobe", "Unicorn");
        }
        if (asking != null) {
            int price = service == null || service.owns(player.getUniqueId(), asking) ? 0 : service.settings().price(asking);
            return price > 0 ? MenuStyle.title(asking.name(), price + " tokens")
                    : MenuStyle.title("Wardrobe", asking.name());
        }
        return MenuStyle.title("Wardrobe", plugin.tokens().balance(player.getUniqueId()) + " tokens");
    }

    /**
     * Open the Wardrobe (the command, a mirror). {@code back} is where its way out goes, or {@code null}
     * to close. Says so and opens nothing while dress-up is off, the player hasn't {@code hcm.wardrobe.use}, or their
     * wardrobe couldn't be read.
     */
    public static boolean open(HomeCraftManagement plugin, Player player, Runnable back) {
        DressService service = plugin.wardrobe();
        if (service == null || !service.on(player)) { // off, or off for this player (hcm.wardrobe.use)
            player.sendMessage(Text.of("&7The Wardrobe is closed."));
            return false;
        }
        if (!service.ready(player.getUniqueId())) {
            player.sendMessage(Text.of("&7Your wardrobe isn't ready yet. Try again in a moment."));
            return false;
        }
        new WardrobeMenu(plugin, player, back, null, false).open(player);
        return true;
    }

    private WardrobeMenu main() {
        return new WardrobeMenu(plugin, player, back, null, false);
    }

    // ---- the pictures ------------------------------------------------------------------------------------------------

    /** What a viewer without the pack sees for a piece: something vanilla of its kind, in its colour. */
    private static Material standIn(Piece piece) {
        return switch (piece.kind()) {
            case HEAD -> piece.plain();
            case DRESS -> Material.LEATHER_CHESTPLATE;
            case SHOES -> Material.LEATHER_BOOTS;
            case WINGS -> DressCatalog.cape(piece) ? Material.ELYTRA : Material.FEATHER;
        };
    }

    /** A picture tile: the pack's model {@code hcm:<model>} on paper, or the vanilla stand-in. */
    private ItemStack picture(String model, Material plain, int dye, String name, String... lore) {
        ItemStack item = Menus.icon(draws ? Material.PAPER : plain, name, lore);
        if (draws) {
            item.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
        } else if (plain.name().startsWith("LEATHER_") && dye >= 0) {
            item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(Color.fromRGB(dye)));
        }
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                DataComponentTypes.DYED_COLOR, DataComponentTypes.ATTRIBUTE_MODIFIERS, DataComponentTypes.TRIM)
                .build());
        return item;
    }

    /** A piece, bright (theirs) or as its silhouette (not yet; without the pack: a grey dye). */
    private ItemStack piece(Piece piece, boolean bright, String name, String... lore) {
        if (bright) {
            return picture(piece.id(), standIn(piece), piece.colour(), name, lore);
        }
        return picture(piece.id() + "_shadow", Material.GRAY_DYE, -1, name, lore);
    }

    private static ItemStack glint(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
        }
        return item;
    }

    /** The panes between the pictures: pink on the princess's page, blue on the gentleman's. */
    private static final ItemStack PANE = Menus.icon(Material.PINK_STAINED_GLASS_PANE, " ");
    private static final ItemStack BLUE_PANE = Menus.icon(Material.LIGHT_BLUE_STAINED_GLASS_PANE, " ");

    // ---- the screens -------------------------------------------------------------------------------------------------

    @Override
    protected void build() {
        for (int i = 0; i < WardrobeLayout.SIZE; i++) {
            set(i, page == WardrobePage.GENTLEMAN ? BLUE_PANE : PANE, null);
        }
        if (askingUnicorn) {
            buildAskUnicorn();
        } else if (asking != null) {
            buildAsk();
        } else {
            buildWardrobe();
        }
    }

    private void buildWardrobe() {
        DressService service = plugin.wardrobe();
        UUID id = player.getUniqueId();
        Outfit outfit = service.outfit(id);
        // each row's left end: what is on there now (tap: take it off), or an empty stand
        for (Kind kind : Kind.values()) {
            Piece on = outfit.get(kind);
            if (on == null) {
                set(WardrobeLayout.row(kind), Menus.icon(Material.ARMOR_STAND, "&7" + page.title(kind)), null);
            } else {
                set(WardrobeLayout.row(kind), glint(piece(on, true, "&d&l" + on.name() + " &a✔", "&7Tap: take it off")),
                        e -> act(service.takeOff(player, kind), false));
            }
        }
        for (Map.Entry<Piece, Integer> at : WardrobeLayout.slots(page).entrySet()) {
            Piece p = at.getKey();
            boolean mine = service.owns(id, p);
            if (mine && outfit.has(p)) {
                set(at.getValue(), glint(piece(p, true, "&d&l" + p.name() + " &a✔", "&7Tap: take it off")),
                        e -> act(service.takeOff(player, p.kind()), false));
            } else if (mine) {
                set(at.getValue(), piece(p, true, "&d" + p.name(), "&7Tap: put it on"),
                        e -> act(service.wear(player, p), true));
            } else {
                set(at.getValue(), piece(p, false, "&8" + p.name() + how(service, p)),
                        e -> new WardrobeMenu(plugin, player, back, p, false).open(player));
            }
        }
        set(WardrobeLayout.OFF, picture(DressArt.OFF, Material.ARMOR_STAND, -1, "&fTake everything off"),
                e -> act(service.takeOffAll(player), false));
        unicornTile();
        pageTile();
        if (MirrorRecipeMenu.on(plugin)) {
            set(WardrobeLayout.MAKE_MIRROR, MirrorRecipeMenu.tile(plugin, player, "&dA mirror for your house",
                    "&7Tap: how to make it"), e -> MirrorRecipeMenu.open(plugin, player, () -> main().open(player)));
        }
        set(WardrobeLayout.TOKENS, Menus.exact(Menus.icon(Material.SUNFLOWER, "&6Your tokens: &e"
                + plugin.tokens().balance(id)), plugin.tokens().balance(id)), null);
        set(WardrobeLayout.EXIT, Menus.exit(plugin, player, back != null), e -> {
            if (back != null) {
                back.run();
            } else {
                e.getWhoClicked().closeInventory();
            }
        });
    }

    /** The other page's picture: one tap turns to it. */
    private void pageTile() {
        WardrobePage to = page.other();
        ItemStack tile = to == WardrobePage.GENTLEMAN
                ? picture(DressArt.GENTLEMAN, Material.LEATHER_CHESTPLATE, 0x1C1D26, "&b&lSuits", "&7Tap: hats, suits, capes")
                : picture(DressArt.PRINCESS, Material.GOLDEN_HELMET, -1, "&d&lDresses", "&7Tap: crowns, dresses, wings");
        set(WardrobeLayout.PAGE, tile, e -> {
            plugin.wardrobe().turnPage(player, to);
            player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.7f, 1.2f);
            main().open(player);
        });
    }

    /** How a piece that isn't theirs is got, as the end of its name (Bedrock shows lore only on a long press). */
    private String how(DressService service, Piece p) {
        int price = service.settings().price(p);
        if (p.goal() != null) {
            int target = service.settings().target(p.goal());
            return " &7- " + p.goal().words() + " &e" + DressRules.progress(service.goal(player.getUniqueId(), p.goal()),
                    target) + "/" + target;
        }
        return price > 0 ? " &7- &6" + price + " tokens" : " &7- a present";
    }

    /** After a tap: a chime and sparkles for something put on, a soft sound for something taken off, a "no" otherwise. */
    private void act(String refused, boolean on) {
        if (refused != null) {
            player.sendMessage(Text.of("&d" + refused));
            Sounds.refused(player);
        } else {
            DressService.chime(player, on);
            if (on) {
                DressService.sparkle(player);
            }
        }
        refresh();
    }

    private void unicornTile() {
        UnicornService unicorns = plugin.unicorns();
        DressService service = plugin.wardrobe();
        if (unicorns == null || !unicorns.on(player)) { // off, or off for this player (hcm.unicorn.use)
            return;
        }
        if (service.ownsUnicorn(player.getUniqueId())) {
            set(WardrobeLayout.UNICORN, picture(DressArt.CALL, Material.GOAT_HORN, -1, "&d&lYour unicorn",
                    "&7Tap: call it!"), e -> {
                player.closeInventory();
                unicorns.giveHorn(player);
                unicorns.call(player, true);
            });
        } else {
            int price = unicorns.settings().price();
            set(WardrobeLayout.UNICORN, picture(DressArt.CALL + "_shadow", Material.GRAY_DYE, -1, "&8A unicorn"
                    + (price > 0 ? " &7- &6" + price + " tokens" : " &7- a present")), price <= 0 ? null
                    : e -> new WardrobeMenu(plugin, player, back, null, true).open(player));
        }
    }

    /** A piece's own page: "buy it?" with its price, or its goal with how many are left. */
    private void buildAsk() {
        DressService service = plugin.wardrobe();
        UUID id = player.getUniqueId();
        Piece p = asking;
        set(WardrobeLayout.EXIT, Menus.exit(plugin, player, true), e -> main().open(player));
        if (service.owns(id, p)) { // theirs since the page was opened (a goal reached, an admin's give)
            set(WardrobeLayout.ASK_PIECE, piece(p, true, "&d&l" + p.name() + " &a✔", "&7It's yours!"),
                    e -> main().open(player));
            return;
        }
        int price = service.settings().price(p);
        Goal goal = p.goal();
        if (goal != null) {
            int target = service.settings().target(goal);
            int done = DressRules.progress(service.goal(id, goal), target);
            set(WardrobeLayout.GOAL_DO, Menus.exact(Menus.icon(goal.picture(), "&e" + goal.words(),
                    "&f" + done + " &7of &f" + target), Math.max(1, target - done)), null);
            set(WardrobeLayout.GOAL_ARROW, Menus.icon(Material.ARROW, "&f→"), null);
            set(WardrobeLayout.GOAL_PIECE, piece(p, true, "&d" + p.name(), "&7Yours when it's done!"), null);
        }
        if (price > 0) {
            int have = plugin.tokens().balance(id);
            set(WardrobeLayout.ASK_PIECE, piece(p, true, "&d&l" + p.name()), null);
            set(WardrobeLayout.ASK_PRICE, Menus.exact(Menus.icon(Material.SUNFLOWER, "&6" + price + " tokens",
                    "&7You have &e" + have), price), null);
            if (have >= price) {
                set(WardrobeLayout.ASK_YES, Menus.icon(Material.LIME_CONCRETE, "&a&lYes!", "&7Buy the " + p.name()),
                        e -> buy(p));
            } else {
                set(WardrobeLayout.ASK_YES, Menus.icon(Material.GRAY_CONCRETE, "&7Not enough tokens yet",
                        "&7" + (price - have) + " more to go"), e -> Sounds.refused(player));
            }
            set(WardrobeLayout.ASK_NO, Menus.icon(Material.RED_CONCRETE, "&c&lNo"), e -> main().open(player));
        } else if (goal == null) {
            set(WardrobeLayout.ASK_PIECE, piece(p, false, "&8" + p.name(), "&7A present: an admin gives it."), null);
        }
    }

    private void buy(Piece p) {
        DressService service = plugin.wardrobe();
        Buy b = service.buy(player, p);
        switch (b) {
            case BOUGHT -> {
                Sounds.paid(player);
                player.sendMessage(Text.of("&dThe " + p.name() + " is yours!"));
                service.wear(player, p);
                DressService.chime(player, true);
                DressService.sparkle(player);
            }
            case OWNED -> player.sendMessage(Text.of("&dThe " + p.name() + " is yours already."));
            case SHORT -> {
                player.sendMessage(Text.of("&dNot enough tokens yet."));
                Sounds.refused(player);
            }
            case NOT_SOLD -> {
                player.sendMessage(Text.of("&dThat one isn't for sale."));
                Sounds.refused(player);
            }
            default -> {
                player.sendMessage(Text.of("&cThat couldn't be saved - nothing charged. Tell an admin."));
                Sounds.refused(player);
            }
        }
        main().open(player);
    }

    /** The unicorn's "buy it?" page. */
    private void buildAskUnicorn() {
        UnicornService unicorns = plugin.unicorns();
        DressService service = plugin.wardrobe();
        UUID id = player.getUniqueId();
        set(WardrobeLayout.EXIT, Menus.exit(plugin, player, true), e -> main().open(player));
        if (unicorns == null || service.ownsUnicorn(id)) {
            set(WardrobeLayout.ASK_PIECE, picture(DressArt.CALL, Material.GOAT_HORN, -1, "&d&lYour unicorn &a✔"),
                    e -> main().open(player));
            return;
        }
        int price = unicorns.settings().price();
        int have = plugin.tokens().balance(id);
        set(WardrobeLayout.ASK_PIECE, picture(DressArt.CALL, Material.GOAT_HORN, -1, "&d&lA unicorn",
                "&7To call and to ride."), null);
        set(WardrobeLayout.ASK_PRICE, Menus.exact(Menus.icon(Material.SUNFLOWER, "&6" + price + " tokens",
                "&7You have &e" + have), price), null);
        if (price > 0 && have >= price) {
            set(WardrobeLayout.ASK_YES, Menus.icon(Material.LIME_CONCRETE, "&a&lYes!", "&7Buy a unicorn"), e -> {
                Buy b = unicorns.buy(player);
                if (b == Buy.BOUGHT) {
                    Sounds.paid(player);
                    player.sendMessage(Text.of("&dA unicorn is yours! &7Right-click the Unicorn Horn to call it."));
                    DressService.sparkle(player);
                } else if (b == Buy.SHORT) {
                    player.sendMessage(Text.of("&dNot enough tokens yet."));
                    Sounds.refused(player);
                } else if (b != Buy.OWNED) {
                    player.sendMessage(Text.of("&cThat couldn't be saved - nothing charged. Tell an admin."));
                    Sounds.refused(player);
                }
                main().open(player);
            });
        } else {
            set(WardrobeLayout.ASK_YES, Menus.icon(Material.GRAY_CONCRETE, "&7Not enough tokens yet",
                    "&7" + Math.max(0, price - have) + " more to go"), e -> Sounds.refused(player));
        }
        set(WardrobeLayout.ASK_NO, Menus.icon(Material.RED_CONCRETE, "&c&lNo"), e -> main().open(player));
    }
}
