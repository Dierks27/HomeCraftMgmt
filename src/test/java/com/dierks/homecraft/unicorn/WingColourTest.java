package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.WingArt;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The colours of the wings: every dye of the game's has one, and nobody takes one for another. */
class WingColourTest {

    @Test
    void everyDyeHasItsColour() {
        Set<Integer> numbers = new HashSet<>();
        for (DyeColor d : DyeColor.values()) {
            WingColour c = WingColour.ofDye(d.name() + "_DYE");
            assertEquals(d.name(), c.name());
            assertTrue(c.dyed());
            assertTrue(numbers.add(c.number()));
        }
        assertEquals(16, numbers.size());
        assertNull(WingColour.ofDye("RED_WOOL"));
        assertNull(WingColour.ofDye("PEARL_DYE"));
        assertNull(WingColour.ofDye("RAINBOW_DYE"), "ours is known by its tag, not by a name");
        assertNull(WingColour.ofDye("STONE"));
        assertNull(WingColour.ofDye(null));
    }

    /** What stands in the database: never another colour after an update. */
    @Test
    void theNumbersStay() {
        for (WingColour c : WingColour.values()) {
            assertEquals(c, WingColour.of(c.number()));
        }
        assertEquals(WingColour.PEARL, WingColour.of(0));
        assertEquals(WingColour.WHITE, WingColour.of(1));
        assertEquals(WingColour.RED, WingColour.of(15));
        assertEquals(WingColour.RAINBOW, WingColour.of(17));
        assertEquals(WingColour.PEARL, WingColour.of(99), "a colour from a later version: white, never an error");
    }

    /** Not one flat paint: darker where the feathers grow out, light at their tips. */
    @Test
    void eachIsShaded() {
        for (WingColour c : WingColour.values()) {
            if (!c.dyed()) {
                continue;
            }
            int[] s = c.shades();
            assertEquals(WingArt.SHADES, s.length);
            for (int i = 1; i < s.length; i++) {
                assertTrue(light(s[i]) > light(s[i - 1]), c + " row " + i);
            }
        }
    }

    /** Told apart at a glance: the long feathers' colour of any two is well apart. */
    @Test
    void noTwoLookAlike() {
        for (WingColour a : WingColour.values()) {
            for (WingColour b : WingColour.values()) {
                if (a.ordinal() < b.ordinal() && a.dyed() && b.dyed()) {
                    double d = apart(a.shades()[3], b.shades()[3]) + 0.5 * apart(a.shades()[0], b.shades()[0]);
                    assertTrue(d > 75, a + " and " + b + ": " + d);
                }
            }
        }
    }

    private static double light(int rgb) {
        return 0.3 * (rgb >> 16 & 255) + 0.59 * (rgb >> 8 & 255) + 0.11 * (rgb & 255);
    }

    private static double apart(int a, int b) {
        return Math.sqrt(Math.pow((a >> 16 & 255) - (b >> 16 & 255), 2) + Math.pow((a >> 8 & 255) - (b >> 8 & 255), 2)
                + Math.pow((a & 255) - (b & 255), 2));
    }
}
