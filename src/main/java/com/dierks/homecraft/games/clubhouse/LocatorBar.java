package com.dierks.homecraft.games.clubhouse;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/**
 * The game's own locator bar: where the experience bar is, every player sees a dot for every other one in their world, with
 * an arrow when that one is above or below them. So it gives away whoever is in the Game Parlor over the children's rooms
 * ({@link ParlorGuard}) and whoever hides in Hide and Seek ({@link HideAndSeek}), as a name tag through a wall does.
 *
 * <p>Whoever is {@link #off} it is sent to nobody: their transmit range is nought while one of the {@code why}s holds. The
 * modifier is never saved with the player, so nothing of it is left after they quit, a restart or a crash.
 */
final class LocatorBar {

    static final String PARLOR = "parlor";
    static final String HIDING = "hiding";

    private LocatorBar() {
    }

    static NamespacedKey key(String why) {
        return new NamespacedKey("hcm", "off_locator_bar_" + why);
    }

    /** {@code p} is on nobody's locator bar from here on, because of {@code why}. */
    static void off(Player p, String why) {
        AttributeInstance range = range(p);
        if (range != null && range.getModifier(key(why)) == null) {
            range.addTransientModifier(new AttributeModifier(key(why), -1.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    /** {@code why} is over: {@code p} is on the bar again, unless another reason still holds. */
    static void on(Player p, String why) {
        AttributeInstance range = range(p);
        if (range != null && range.getModifier(key(why)) != null) {
            range.removeModifier(key(why));
        }
    }

    private static AttributeInstance range(Player p) {
        return p == null ? null : p.getAttribute(Attribute.WAYPOINT_TRANSMIT_RANGE);
    }
}
