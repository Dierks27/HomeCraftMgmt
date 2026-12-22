package com.dierks.homecraft.dressup;

import org.bukkit.Material;

/**
 * A small picture goal of the Wardrobe: something a four-year-old does anyway, counted, that earns a piece when it
 * is done. Shown in the Wardrobe as its picture with how many are left. Append new goals at the end.
 */
public enum Goal {
    /** Pick flowers (break a small or a tall flower). */
    FLOWERS("flowers", "Pick flowers", Material.POPPY, 10),
    /** Feed animals (a fed animal that goes into love mode). */
    ANIMALS("animals", "Feed animals", Material.WHEAT, 6),
    /** Jump. */
    JUMPS("jumps", "Jump", Material.RABBIT_FOOT, 100),
    /** Find the mirror in the Clubhouse and tap it. */
    MIRROR("mirror", "Find the mirror in the Clubhouse", Material.GLASS_PANE, 1),
    /** Find the lost tiara in Rosebell Castle: once for each hunt that is finished. */
    TIARA("tiara", "Find the lost tiara in the castle", Material.GOLDEN_HELMET, 3);

    private final String id;
    private final String words;
    private final Material picture;
    private final int target;

    Goal(String id, String words, Material picture, int target) {
        this.id = id;
        this.words = words;
        this.picture = picture;
        this.target = target;
    }

    /** Its id in the config ({@code dressup.goals.<id>}) and in its counter's name. */
    public String id() {
        return id;
    }

    /** What to do, in a few words (for whoever reads to her). */
    public String words() {
        return words;
    }

    /** The vanilla thing that pictures it. */
    public Material picture() {
        return picture;
    }

    /** How many it takes, as shipped. */
    public int target() {
        return target;
    }

    /** The goal with this id, or {@code null}. */
    public static Goal of(String id) {
        for (Goal g : values()) {
            if (g.id.equalsIgnoreCase(id)) {
                return g;
            }
        }
        return null;
    }
}
