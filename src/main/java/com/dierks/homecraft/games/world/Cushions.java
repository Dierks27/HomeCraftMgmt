package com.dierks.homecraft.games.world;

import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.material.Colorable;

import java.util.function.Consumer;

/**
 * The cushion of 26.3 ({@code minecraft:cushion}, an entity a block wide and a quarter high), for whoever puts one somewhere:
 * the Clubhouse's chairs, the castle's seats. It is looked up by its key, so the jar runs on 26.2 too, where there is none.
 */
public final class Cushions {

    private Cushions() {
    }

    /** The cushion's entity type on this server, or {@code null} (26.2: no cushions). */
    public static EntityType type() {
        try {
            EntityType t = Registry.ENTITY_TYPE.get(NamespacedKey.minecraft("cushion"));
            return t != null && t.isSpawnable() && t.getEntityClass() != null ? t : null;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The dye of this name, white for one this server doesn't know. */
    public static DyeColor dye(String name) {
        try {
            return DyeColor.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            return DyeColor.WHITE;
        }
    }

    /** A cushion there, in that colour: never saved, and nothing can break it. {@code setUp} says whose it is. */
    @SuppressWarnings("unchecked")
    public static <T extends Entity> Entity spawn(World w, Location at, EntityType type, DyeColor colour, Consumer<Entity> setUp) {
        Class<T> cls = (Class<T>) type.getEntityClass();
        return w.spawn(at, cls, c -> {
            c.setPersistent(false);
            c.setInvulnerable(true);
            if (c instanceof Colorable col) {
                col.setColor(colour);
            }
            setUp.accept(c);
        });
    }
}
