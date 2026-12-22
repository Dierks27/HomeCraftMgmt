package com.dierks.homecraft.gui.games;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.gui.Menus;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The skill choice's three pictures (0.66.0), the same on every setup screen that has it (Hide and Seek, the Snowball
 * Fight), made for someone who can't read yet: a turtle (slow and gentle), a rabbit (quick) and a fox (clever), one, two
 * and three of them, the chosen one glinting. A grown-up reads the names.
 */
public final class SkillTiles {

    private SkillTiles() {
    }

    /** The name of the item a level's picture is ({@link Material}'s; pure, for the tests). */
    public static String picture(SkillLevel level) {
        return switch (level) {
            case EASY -> "TURTLE_SPAWN_EGG";
            case NORMAL -> "RABBIT_SPAWN_EGG";
            case HARD -> "FOX_SPAWN_EGG";
        };
    }

    /** A level's name on its picture: "Easy - gentle helpers". */
    public static String name(SkillLevel level) {
        return switch (level) {
            case EASY -> "&aEasy &7- gentle helpers";
            case NORMAL -> "&eNormal &7- helpers who try";
            case HARD -> "&cHard &7- clever helpers";
        };
    }

    /** The picture of {@code level}: its animal, as many as its number, glinting when it is {@code chosen}. */
    public static ItemStack tile(SkillLevel level, boolean chosen, String... lore) {
        Material m = Material.matchMaterial(picture(level));
        ItemStack icon = Menus.icon(m == null ? Material.EGG : m, name(level), lore);
        return Menus.count(Menus.glint(icon, chosen), level.number());
    }
}
