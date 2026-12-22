package com.dierks.homecraft.gui.games.castle;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.pack.CastleArt;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * The tea party's foods as pictures, for a player who sits down as a guest: one tap wishes for it. Whoever has the pack
 * sees the same models that stand on the sideboard, anybody else the vanilla things that stand in for them there.
 */
public final class CastleWishMenu extends GameMenu {

    static final int SIZE = 27;
    /** Two rows of four. */
    static final int[] SLOTS = {1, 3, 5, 7, 19, 21, 23, 25};

    /** One food: its model in the pack, and its name for whoever reads. */
    public record Choice(String art, String name) {
    }

    private final List<Choice> choices;
    private final boolean draws;
    private final IntConsumer then;

    /** @param then told the number of the food tapped */
    public CastleWishMenu(HomeCraftManagement plugin, Game game, Player viewer, List<Choice> choices, boolean draws,
                          IntConsumer then) {
        super(plugin, game, viewer, null);
        this.choices = List.copyOf(choices);
        this.draws = draws;
        this.then = then;
        init(SIZE, Text.of(MenuStyle.title("What would you like?")));
    }

    @Override
    protected void build() {
        fill();
        for (int i = 0; i < Math.min(SLOTS.length, choices.size()); i++) {
            int n = i;
            set(SLOTS[i], picture(choices.get(i), draws), e -> {
                viewer.closeInventory();
                then.accept(n);
            });
        }
    }

    /** A castle model as a menu's picture. */
    public static ItemStack picture(Choice choice, boolean draws, String... lore) {
        CastleArt.Art art = CastleArt.get(choice.art());
        ItemStack icon = Menus.icon(draws ? Material.PAPER : art.material(), "&f" + choice.name(), lore);
        if (draws) {
            ItemMeta meta = icon.getItemMeta();
            meta.setItemModel(NamespacedKey.fromString(art.modelId()));
            icon.setItemMeta(meta);
        }
        return icon;
    }
}
