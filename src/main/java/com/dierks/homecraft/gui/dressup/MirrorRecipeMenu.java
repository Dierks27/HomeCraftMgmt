package com.dierks.homecraft.gui.dressup;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.config.PluginConfig;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.dressup.MirrorItem;
import com.dierks.homecraft.dressup.WardrobeLayout;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameScreen;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * How to make a mirror for your house, as a picture: the crafting grid with what goes in each square (read from
 * {@code recipes.mirror}, so it is always the recipe of the day), an arrow, and the mirror; under it, what to do with it.
 * Opened from the Wardrobe, the guide ({@code /hcm guide}) and {@code /hcm wardrobe mirror}. It hands nothing out.
 */
public final class MirrorRecipeMenu extends Menu implements GameScreen {

    private static final ItemStack PANE = Menus.icon(Material.PINK_STAINED_GLASS_PANE, " ");
    private final Player player;
    private final Runnable back;

    private MirrorRecipeMenu(HomeCraftManagement plugin, Player player, Runnable back) {
        super(plugin);
        this.player = player;
        this.back = back;
        init(WardrobeLayout.SIZE, Text.of(MenuStyle.title("Wardrobe", "Make a Mirror")));
    }

    /** Whether there is a mirror to make now: its switch is on and its recipe isn't empty. */
    public static boolean on(HomeCraftManagement plugin) {
        PluginConfig.BlockRecipe r = plugin.config().recipes().get(MirrorItem.RECIPE);
        return plugin.wardrobe() != null && plugin.wardrobe().settings().makesMirrors() && r != null && !r.isEmpty();
    }

    /** Open it; {@code back} is where its way out goes, or null to close. */
    public static boolean open(HomeCraftManagement plugin, Player player, Runnable back) {
        if (!on(plugin)) {
            player.sendMessage(Text.of("&7Mirrors can't be made right now."));
            return false;
        }
        new MirrorRecipeMenu(plugin, player, back).open(player);
        return true;
    }

    /** The mirror's tile: its picture for whoever draws the pack, a pane of glass for anybody else. */
    public static ItemStack tile(HomeCraftManagement plugin, Player player, String name, String... lore) {
        DressService service = plugin.wardrobe();
        ItemStack look = KitchenItems.look(MirrorItem.ID, 1, service != null && service.draws(player));
        ItemStack icon = Menus.icon(MirrorItem.BASE, name, lore);
        icon.setData(DataComponentTypes.ITEM_MODEL,
                look.getData(DataComponentTypes.ITEM_MODEL));
        return icon;
    }

    @Override
    protected void build() {
        for (int i = 0; i < WardrobeLayout.SIZE; i++) {
            set(i, PANE, null);
        }
        PluginConfig.BlockRecipe r = plugin.config().recipes().get(MirrorItem.RECIPE);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                String line = r != null && row < r.shape().size() ? r.shape().get(row) : "";
                char c = col < line.length() ? line.charAt(col) : ' ';
                RecipeChoice in = c == ' ' ? null : r.ingredients().get(c);
                set(WardrobeLayout.RECIPE_GRID + row * 9 + col, in == null
                        ? Menus.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, " ") : part(in), null);
            }
        }
        set(WardrobeLayout.RECIPE_ARROW, Menus.icon(Material.ARROW, "&f→"), null);
        set(WardrobeLayout.RECIPE_MADE, Menus.glint(tile(plugin, player, "&d&lWardrobe Mirror",
                "&7Make it at a crafting table"), true), null);
        set(WardrobeLayout.RECIPE_HOW, Menus.icon(Material.OAK_DOOR, "&dPut it up in your house",
                "&7It is three blocks tall.", "&7Leave a little room beside it."), null);
        set(WardrobeLayout.RECIPE_HOW + 1, Menus.icon(Material.ARMOR_STAND, "&dTap it: the Wardrobe opens",
                "&7Stand before it to see yourself."), null);
        set(WardrobeLayout.RECIPE_HOW + 2, Menus.icon(Material.IRON_PICKAXE, "&dCrouch and hit it: take it down",
                "&7Then put it up somewhere else."), null);
        set(WardrobeLayout.EXIT, Menus.exit(plugin, player, back != null), e -> {
            if (back != null) {
                back.run();
            } else {
                e.getWhoClicked().closeInventory();
            }
        });
    }

    /** One square of the grid: the thing itself, and "or any like it" where the recipe takes more than one. */
    private static ItemStack part(RecipeChoice in) {
        if (in instanceof RecipeChoice.MaterialChoice m && !m.getChoices().isEmpty()) {
            Material first = m.getChoices().contains(Material.POPPY) ? Material.POPPY : m.getChoices().get(0);
            ItemStack it = new ItemStack(first);
            if (m.getChoices().size() > 1) {
                var meta = it.getItemMeta();
                meta.lore(Menus.lore(first == Material.POPPY ? "&7Any small flower" : "&7Or any other like it"));
                it.setItemMeta(meta);
            }
            return it;
        }
        return new ItemStack(Material.BARRIER);
    }
}
