package com.dierks.homecraft.food;

import org.bukkit.Material;

/**
 * One thing the Kitchen (0.63) makes: a food to eat, or an ingredient to cook with. Pure data: the item is built from it by
 * {@link KitchenItems}, its recipes are in {@link KitchenRecipes}, its picture in {@code pack.FoodArt}.
 *
 * @param id         the catalog id: lowercase snake case, {@link FoodTag}'s id and the pack model's name ({@code hcm:<id>})
 * @param name       its short English name, '&amp;'-coded
 * @param group      meal, breakfast, treat, drink or ingredient
 * @param base       the vanilla item underneath: what a player without HCM's pack sees, so it looks like the food
 * @param style      how it is eaten (or {@link Style#NONE}: an ingredient that isn't eaten)
 * @param nutrition  hunger points it gives back (0 for {@link Style#NONE})
 * @param saturation saturation it gives
 * @param seconds    how long eating (or drinking) it takes
 * @param treat      the little effect eating it gives, or {@code null}
 * @param tint       a drink's colour (0xRRGGBB), or -1 (0.64.1: no longer shown in the bottle, see
 *                   {@code KitchenItems.make}: a potion with contents is named after them, not after the drink)
 * @param lore       one short line, or {@code null}: Lilah can't read, the picture carries it
 */
public record Dish(String id, String name, Group group, Material base, Style style, int nutrition, float saturation,
                   float seconds, Treat treat, int tint, String lore) {

    /** What kind of thing it is. Append new groups at the end. */
    public enum Group {
        MEAL, BREAKFAST, TREAT, DRINK, INGREDIENT
    }

    /** How it is eaten. Append new styles at the end. */
    public enum Style {
        /** Not eaten: an ingredient (it can't be eaten, used on a block or fed to an animal). */
        NONE,
        /** Eaten. */
        EAT,
        /** Eaten from a bowl: the bowl comes back. */
        BOWL,
        /** Drunk from a bottle: the drinking animation and sound, and the glass bottle comes back. */
        DRINK
    }

    /**
     * A little effect for eating it: short (10-60 s), harmless, level I ({@link KitchenRules#SAFE_EFFECTS}).
     *
     * @param effect  the vanilla effect's key ({@code speed}, {@code jump_boost}, ...)
     * @param seconds how long it lasts
     */
    public record Treat(String effect, int seconds) {
    }

    /** Whether it is eaten or drunk at all. */
    public boolean edible() {
        return style != Style.NONE;
    }

    /** The model a player with HCM's pack sees it as: {@code hcm:<id>}. */
    public String modelId() {
        return "hcm:" + id;
    }
}
