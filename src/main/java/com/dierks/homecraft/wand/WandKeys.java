package com.dierks.homecraft.wand;

import org.bukkit.NamespacedKey;

/**
 * The Magic Wand's own tags, under HCM's namespace like every other ({@code util.Keys}), but constants of their own so
 * the wand needs nothing from the plugin to know them (and its rules can be tested with no server).
 */
public final class WandKeys {

    /** HCM's namespace: the plugin's name in lower case, as {@code new NamespacedKey(plugin, ..)} makes it. */
    public static final String NAMESPACE = "homecraftmanagement";

    /** On a Magic Wand item (BYTE 1): what makes the item a wand ({@link WandItem}). */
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
    /**
     * The scale modifier Tiny and Giant put on, apart from the Clubhouse's own two. On a player it is transient (never
     * saved); on an animal it is saved with the animal, together with {@link #SIZED}.
     */
    public static final NamespacedKey SIZE = new NamespacedKey(NAMESPACE, "wand_size");
    /**
     * On an animal for as long as it carries the wand's size: the spell's id ({@code tiny} or {@code giant}). It is
     * saved with the animal, as the modifier is, so an animal that was made tiny stays tiny through an unloaded chunk,
     * a reload, a stop and a crash, and is found again the next time it loads ({@link WandEffects#sweep}); both come
     * off together, and only where the animal fits at its own size.
     */
    public static final NamespacedKey SIZED = new NamespacedKey(NAMESPACE, "wand_sized");
    /**
     * On an animal while it dances: how it was before (sitting, asleep: {@link DanceActs#before}), written before the
     * dance changes a thing. The game saves a sleeping mind with an animal, so one that carries this and isn't dancing
     * (a crash) is woken the moment it loads ({@link DanceFloor#wake}).
     */
    public static final NamespacedKey DANCE = new NamespacedKey(NAMESPACE, "wand_dance");
    /** The breath of a dance: a scale modifier of its own, never saved. */
    public static final NamespacedKey DANCE_SIZE = new NamespacedKey(NAMESPACE, "wand_dance_size");
    /** The wand's recipe. */
    public static final NamespacedKey RECIPE = new NamespacedKey(NAMESPACE, "magic_wand");

    /**
     * HCM's tags an ordinary farm animal may carry (bred or spawned from an egg, hushed by a Sound Muffler): an animal
     * with any other HCM tag is one of HCM's own (a turkey to catch, a game's mob) and no spell changes it.
     */
    static final java.util.Set<String> ORDINARY = java.util.Set.of("mob_artificial", "muffler_hushed",
            SHEEP.getKey(), SIZE.getKey(), SIZED.getKey(), DANCE.getKey());

    private WandKeys() {
    }
}
