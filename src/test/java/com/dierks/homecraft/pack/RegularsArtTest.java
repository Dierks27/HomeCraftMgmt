package com.dierks.homecraft.pack;

import com.dierks.homecraft.people.Person;
import com.dierks.homecraft.people.Regulars;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegularsArtTest {

    /** They hide behind curtains and under tables: nobody's hair or bird gives them away from two rooms off. */
    @Test
    void theirHairStaysCloseToTheHead() {
        for (Person p : Regulars.ALL) {
            for (Sculpt.Box b : PeopleArt.made(p).head().boxes()) {
                double[] m = Sculpt.turns(b.rx(), b.ry(), b.rz());
                for (int i = 0; i < 8; i++) {
                    double x = ((i & 1) == 0 ? b.x0() : b.x1()) - b.px();
                    double y = ((i & 2) == 0 ? b.y0() : b.y1()) - b.py();
                    double z = ((i & 4) == 0 ? b.z0() : b.z1()) - b.pz();
                    double wide = m[0] * x + m[1] * y + m[2] * z + b.px();
                    double high = m[3] * x + m[4] * y + m[5] * z + b.py();
                    double deep = m[6] * x + m[7] * y + m[8] * z + b.pz();
                    assertTrue(Math.abs(wide) <= 9 && Math.abs(deep) <= 9.5, p.id() + ": " + wide + ", " + deep + " of " + b);
                    assertTrue(high <= 15.5 && high >= -8.5, p.id() + ": " + high + " of " + b);
                }
            }
        }
    }

    /** A home computer draws six of them in one room. */
    @Test
    void theyStayModest() {
        for (Person p : Regulars.ALL) {
            int boxes = PeopleArt.made(p).head().boxes().size();
            assertTrue(boxes <= 260, p.id() + ": " + boxes);
        }
    }

    /** Somebody who can't read knows them by a colour: no two wear the same. */
    @Test
    void everybodyHasAColourOfTheirOwn() {
        Set<Integer> shirts = new HashSet<>();
        for (Person p : Regulars.ALL) {
            SkinCanvas c = PeopleArt.made(p).skin();
            shirts.add(coarse(c.panel(SkinCanvas.Part.RIGHT_ARM, SkinCanvas.Side.RIGHT).seen(3, 3)));
        }
        assertEquals(Regulars.ALL.size(), shirts.size());
    }

    private static int coarse(int rgb) {
        return (rgb >> 16 & 255) / 40 * 100 + (rgb >> 8 & 255) / 40 * 10 + (rgb & 255) / 40;
    }

    @Test
    void aStampIsNothingAroundItself() {
        Stamp s = new Stamp("ab", new int[]{1, 2}, "a b", " a ");
        assertEquals(1, s.at(3.25, 3.75, 4, 4)); // its rows are a pixel high together, its middle is asked for
        assertEquals(SkinCanvas.KEEP, s.at(0, 0, 4, 4));
        assertEquals(9, s.on(0, 0, 4, 4, 9));
    }
}
