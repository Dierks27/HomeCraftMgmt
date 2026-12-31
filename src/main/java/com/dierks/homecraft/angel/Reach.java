package com.dierks.homecraft.angel;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * While somebody's eyes are away, their hand reaches nothing.
 *
 * <p>A client clicks on what its camera looks at, and that may be its own player, standing there: the server takes a click on
 * oneself for a broken client and throws it out. So for these seconds the reach is nought, which the client is told in time,
 * and a click meets only air. It is a transient modifier: never saved, so a crash or a leave takes it along.
 */
public final class Reach {

    static final NamespacedKey KEY = new NamespacedKey("homecraftmanagement", "snow_angel_reach");
    private static final List<Attribute> REACH = List.of(Attribute.ENTITY_INTERACTION_RANGE, Attribute.BLOCK_INTERACTION_RANGE);

    private Reach() {
    }

    public static void none(Player p) {
        for (Attribute a : REACH) {
            AttributeInstance i = p.getAttribute(a);
            if (i != null && i.getModifier(KEY) == null) {
                i.addTransientModifier(new AttributeModifier(KEY, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
            }
        }
    }

    /** Their own reach again. As often as you like. */
    public static void own(Player p) {
        for (Attribute a : REACH) {
            AttributeInstance i = p.getAttribute(a);
            if (i != null && i.getModifier(KEY) != null) {
                i.removeModifier(KEY);
            }
        }
    }
}
