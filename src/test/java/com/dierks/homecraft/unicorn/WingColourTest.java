package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.pack.WingArt;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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

    /**
     * What hangs in the air behind it as it walks, by how long and how large the game draws each: about four fifths in the
     * wings' own colours, whichever they are, the feathers' most of all, and some white that it still glitters.
     */
    @Test
    void mostOfTheSparklesAreTheWings() {
        // the game's own numbers: dots of the picture on average, how wide a dot is, ticks it lasts
        double grain = 11 * Math.pow(0.028 * WingColour.GRAIN, 2) * 16 * WingColour.GRAIN;
        double glint = Math.pow(0.065, 2) * WingColour.GLINT_TICKS;
        double white = 15 * Math.pow(0.028, 2) * 65;
        for (WingColour c : WingColour.values()) {
            if (c == WingColour.PEARL) {
                continue; // soft and mixed as ever
            }
            Map<Integer, Double> seen = new HashMap<>();
            Map<Integer, Integer> dust = new HashMap<>();
            double whites = 0;
            for (int step = 0; step < 60; step++) {
                seen.merge(c.grain(step), WingColour.GRAINS * grain, Double::sum);
                for (int i = 0; i < WingColour.GLINTS; i++) {
                    seen.merge(c.glint(step * WingColour.GLINTS + i), glint, Double::sum);
                }
                dust.merge(c.grain(step), 1, Integer::sum);
                whites += step % WingColour.WHITE_EVERY == 0 ? white : 0;
            }
            double own = seen.values().stream().mapToDouble(d -> d).sum();
            double share = own / (own + whites);
            assertTrue(share > 0.78 && share < 0.92, c + ": " + share);
            if (c == WingColour.RAINBOW) {
                assertEquals(6, seen.size(), "every colour of it");
                seen.values().forEach(d -> assertEquals(own / 6, d, 1e-9));
                continue;
            }
            int[] shades = c.shades();
            assertEquals(3, seen.size(), c.name());
            assertTrue(seen.keySet().containsAll(Set.of(shades[3], shades[4])), c + ": its own shades");
            for (int rgb : seen.keySet()) { // the third is the shoulder's, or for dark wings a lighter one of theirs
                assertTrue(rgb == shades[0] || light(rgb) >= light(shades[3]) && light(rgb) <= light(shades[4]), c.name());
            }
            assertEquals(Collections.max(dust.values()), dust.get(shades[3]), c + ": the feathers' most of all");
        }
    }

    /** Seen by night too: no glint is darker than a dark dye's tips. */
    @Test
    void theGlintsShine() {
        for (WingColour c : WingColour.values()) {
            for (int step = 0; step < 12; step++) {
                assertTrue(light(c.glint(step)) > 64, c + " step " + step);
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
