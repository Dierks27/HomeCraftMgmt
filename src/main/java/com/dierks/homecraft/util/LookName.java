package com.dierks.homecraft.util;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;

/**
 * A name for a figure that has none over its head (0.68.1): what a look-at mod (Jade) calls it when a player looks at it.
 * A mannequin without a name is "Mannequin" there, with ten hearts under it.
 *
 * <p>The game itself floats a hidden custom name in the world over whatever is looked at from close by, which would give
 * the Elf away. A figure's own {@code name_tag_distance} is how near a camera must be for that, so it is set to nothing:
 * the name is there to be asked for and is never drawn. (A farm plant's label solves the same thing for a hit box, which
 * has no such number: {@code food.farm.PlantViews}.) One heart instead of ten: nothing here can be hurt.
 */
public final class LookName {

    private LookName() {
    }

    /** {@code e} is called {@code name} by whoever asks, and no name is ever drawn over it. */
    public static void give(LivingEntity e, String name) {
        AttributeInstance near = e.getAttribute(Attribute.NAME_TAG_DISTANCE);
        if (near == null) {
            return; // without it the name would float: better none
        }
        near.setBaseValue(0);
        e.setCustomNameVisible(false);
        e.customName(Text.of(name));
        AttributeInstance most = e.getAttribute(Attribute.MAX_HEALTH);
        if (most != null) {
            most.setBaseValue(2);
            e.setHealth(2);
        }
    }
}
