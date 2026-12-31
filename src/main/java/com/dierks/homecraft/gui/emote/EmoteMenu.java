package com.dierks.homecraft.gui.emote;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.emote.Emote;
import com.dierks.homecraft.emote.EmoteLayout;
import com.dierks.homecraft.gui.Menu;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameScreen;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.EmoteArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The emotes: eleven big pictures of Pip doing each, and no word to read. A tap on one closes the screen, and off you go.
 * What stands where is {@link EmoteLayout} (pure); the slot under the mouse as the screen opens is the last one again, so the
 * key that opened it does it, pressed once more (any click on a slot counts here, the swap key's as well).
 */
public final class EmoteMenu extends Menu implements GameScreen {

    private final Player player;
    private final boolean draws;

    private EmoteMenu(HomeCraftManagement plugin, Player player) {
        super(plugin);
        this.player = player;
        this.draws = Menus.draws(plugin, player);
        init(EmoteLayout.SIZE, Text.of(MenuStyle.title("Emotes", "What shall we do?")));
    }

    /** Open it for whoever may ({@code emote.Emotes#open} asks that). */
    public static void open(HomeCraftManagement plugin, Player player) {
        new EmoteMenu(plugin, player).open(player);
    }

    /** A picture; no tooltip, which would lie over the one beside it. Without the pack a plain thing with its name. */
    public static ItemStack picture(Emote e, String model, boolean draws) {
        ItemStack it = Menus.icon(e.plain(), "&e" + e.title());
        if (draws) {
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
            it.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        }
        return it;
    }

    @Override
    protected void build() {
        for (int slot : EmoteLayout.gap()) {
            set(slot, Menus.FILLER, null);
        }
        // in a skirt a bow is a curtsy, on its picture as well
        boolean skirt = plugin.wardrobe() != null && plugin.wardrobe().worn(player).dressed();
        for (Emote e : Emote.all()) {
            int[] slots = EmoteLayout.slots(e);
            for (int i = 0; i < slots.length; i++) {
                ItemStack it = i == 0 ? picture(e, EmoteArt.tile(e.dressed(skirt)), draws)
                        : draws ? picture(e, EmoteArt.NONE, true) : null;
                set(slots[i], it, x -> plugin.emotes().picked(player, e));
            }
        }
        Emote again = plugin.emotes().again(player);
        set(EmoteLayout.AGAIN, picture(again, EmoteArt.small(again.dressed(skirt)), draws), x -> plugin.emotes().picked(player, again));
        set(EmoteLayout.EXIT, Menus.exit(plugin, player, false), x -> x.getWhoClicked().closeInventory());
    }
}
