package com.dierks.homecraft.wand;

import org.bukkit.NamespacedKey;

/**
 * The Magic Wand's own tags, under HCM's namespace like every other ({@code util.Keys}), but constants of their own so
 * the wand needs nothing from the plugin to know them (and its rules can be tested with no server).
 */
public final class WandKeys {

    /** HCM's namespace: the plugin's name in lower case, as {@code new NamespacedKey(plugin, ..)} makes it. */
    public static final String NAMESPACE = "homecraftmanagement";

    /** On a Magic Wand item (BYTE 1): what makes a stick a wand. */
    public static final NamespacedKey WAND = new NamespacedKey(NAMESPACE, "magic_wand");
    /**
     * On everything a spell puts in the world for a moment (a flower, a bubble, a butterfly, the picture of a new
     * spell): BYTE 1. Such an entity is never saved with its chunk, and one found that the wand isn't showing now is
     * removed on sight.
     */
    public static final NamespacedKey ENTITY = new NamespacedKey(NAMESPACE, "wand_entity");
    /**
     * On a sheep while it is a rainbow: its own colour (a {@code DyeColor} name), written before the first colour
     * changes, so the sheep goes back to exactly what it was whatever happens to the server in between.
     */
    public static final NamespacedKey SHEEP = new NamespacedKey(NAMESPACE, "wand_sheep");
    /** The scale modifier Tiny and Giant put on (transient: never saved), apart from the Clubhouse's own two. */
    public static final NamespacedKey SIZE = new NamespacedKey(NAMESPACE, "wand_size");
    /** The wand's recipe. */
    public static final NamespacedKey RECIPE = new NamespacedKey(NAMESPACE, "magic_wand");

    /**
     * HCM's tags an ordinary farm animal may carry (bred or spawned from an egg, hushed by a Sound Muffler): an animal
     * with any other HCM tag is one of HCM's own (a turkey to catch, a game's mob) and no spell changes it.
     */
    static final java.util.Set<String> ORDINARY = java.util.Set.of("mob_artificial", "muffler_hushed",
            SHEEP.getKey(), SIZE.getKey());

    private WandKeys() {
    }
}
