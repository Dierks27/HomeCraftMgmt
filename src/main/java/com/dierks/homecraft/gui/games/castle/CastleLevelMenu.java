package com.dierks.homecraft.gui.games.castle;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.gui.games.SkillTiles;
import com.dierks.homecraft.util.Text;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * How hard one of the castle's games is for you: a turtle, two rabbits, three foxes, the one you have glinting
 * ({@link SkillTiles}). One tap chooses and closes; closing it changes nothing.
 */
public final class CastleLevelMenu extends GameMenu {

    static final int SIZE = 27;
    /** The three pictures' slots, easiest first. */
    static final int[] SLOTS = {11, 13, 15};

    private final SkillLevel now;
    private final Consumer<SkillLevel> then;

    public CastleLevelMenu(HomeCraftManagement plugin, Game game, Player viewer, SkillLevel now,
                           Consumer<SkillLevel> then) {
        super(plugin, game, viewer, null);
        this.now = now;
        this.then = then;
        init(SIZE, Text.of(MenuStyle.title("How hard?")));
    }

    @Override
    protected void build() {
        fill();
        for (SkillLevel l : SkillLevel.values()) {
            set(SLOTS[l.ordinal()], SkillTiles.tile(l, l == now), e -> {
                viewer.closeInventory();
                then.accept(l);
            });
        }
    }
}
