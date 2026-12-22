package com.dierks.homecraft.gui.games.lava;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.lava.FloorIsLava;
import com.dierks.homecraft.games.lava.LavaText;
import com.dierks.homecraft.games.lava.rules.LavaMode;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * 0.67.0: a group's setup for The Floor Is Lava: the cabinet's three pictures ({@link LavaKidMenu}), picked by the
 * group's leader for everyone. A tap picks the mode and is the leader's Go: friends get their countdown, then the
 * whole group goes to the playroom for it. A mode that can't be played right now is a grey dye with the reason in its
 * name.
 */
public final class LavaGroupMenu extends GameMenu {

    private final PlayTogether together;
    private final FloorIsLava lava;

    public LavaGroupMenu(HomeCraftManagement plugin, PlayTogether together, FloorIsLava lava, Player viewer,
                         Runnable back) {
        super(plugin, lava, viewer, back);
        this.together = together;
        this.lava = lava;
        init(27, Text.of(MenuStyle.title(LavaText.NAME, "Together")));
    }

    @Override
    protected void build() {
        fill();
        LavaMode[] modes = LavaMode.values();
        for (int n = 0; n < modes.length; n++) {
            LavaMode mode = modes[n];
            String why = lava.modeRefusal(viewer, mode, false);
            ItemStack picture = why == null ? LavaKidMenu.picture(mode) : Menus.icon(Material.GRAY_DYE, "&7"
                    + mode.label() + " &8- " + Text.plain(why));
            ItemStack hard = why == null ? LavaKidMenu.difficulty(mode) : picture;
            set(LavaKidMenu.COLUMNS[n][0], picture, why == null ? e -> go(mode) : null);
            set(LavaKidMenu.COLUMNS[n][1], hard, why == null ? e -> go(mode) : null);
        }
        exitTile();
    }

    private void go(LavaMode mode) {
        viewer.closeInventory();
        Groups.Pick pick = together.pick(viewer.getUniqueId());
        together.setPick(viewer.getUniqueId(), new Groups.Pick(pick == null ? "LAVA" : pick.kind(), lava.id(), mode.id(),
                LavaText.NAME + ": " + mode.label()));
        together.go(viewer);
    }
}
