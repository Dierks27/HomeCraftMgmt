package com.dierks.homecraft.pack;

import com.dierks.homecraft.people.CastlePeople;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.Person;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The eight who dance, the same in the mirror's clothes, and the Elf. */
class CastlePeopleArtTest {

    /** How far a head's middle is from the partner's in the waltz: {@code RoyalBall}'s 0.86 blocks in the player's pixels. */
    private static final double PARTNER = 0.86 * 16 / 0.9375;

    /** A box's corners as they stand on the head. */
    private static double[][] corners(Sculpt.Box b) {
        double[] m = Sculpt.turns(b.rx(), b.ry(), b.rz());
        double[][] out = new double[8][];
        for (int i = 0; i < 8; i++) {
            double x = ((i & 1) == 0 ? b.x0() : b.x1()) - b.px();
            double y = ((i & 2) == 0 ? b.y0() : b.y1()) - b.py();
            double z = ((i & 4) == 0 ? b.z0() : b.z1()) - b.pz();
            out[i] = new double[]{m[0] * x + m[1] * y + m[2] * z + b.px(), m[3] * x + m[4] * y + m[5] * z + b.py(),
                    m[6] * x + m[7] * y + m[8] * z + b.pz()};
        }
        return out;
    }

    @Test
    void nobodyPokesTheirPartner() {
        for (Person p : CastlePeople.DANCERS) {
            for (Sculpt.Box b : PeopleArt.made(p).head().boxes()) {
                for (double[] c : corners(b)) {
                    assertTrue(-c[2] < PARTNER / 2, p.id() + " reaches further forward than half the way: " + b);
                    assertTrue(c[1] > -1.6 || c[2] > 0, p.id() + ": nothing hangs down between them: " + b);
                }
            }
        }
    }

    @Test
    void eachHasAFaceOfTheirOwn() {
        Set<Integer> faces = new HashSet<>();
        Set<Integer> tones = new HashSet<>();
        for (Person p : CastlePeople.DANCERS) {
            int[] face = FaceArt.front(PeopleArt.made(p).skin());
            assertTrue(faces.add(Arrays.hashCode(face)), p.id());
            tones.add(face[8 * 16 + 7] >> 4 & 0x0F0F0F);
        }
        assertEquals(CastlePeople.DANCERS.size(), tones.size(), "eight tones of skin");
    }

    /** Her thought floats just over her tiara ({@code LadyThimble}), and long hair on her head would sink into her in a curtsey. */
    @Test
    void thePrincessTiaraIsSmallAndHerLongHairHangsOnHerBody() {
        double top = 0;
        for (Sculpt.Box b : PeopleArt.made(People.THIMBLE).head().boxes()) {
            for (double[] c : corners(b)) {
                top = Math.max(top, c[1]);
                assertTrue(c[1] > -4 && Math.hypot(c[0], c[2]) < 9, "close to her head: " + b);
            }
        }
        assertTrue(top > 10.5 && top <= 11.5, "her tiara ends at " + top);
        assertTrue(PeopleArt.made(People.THIMBLE).more().containsKey(ThimbleArt.SKIRT + SkirtArt.BAND + Sculpt.Light.BACK.tail),
                "the rest of it is her waistband's");
    }

    /** What the owner's daughter found odd before: eyes that were no pair. Now they are the same, dot for dot, and dark on fair. */
    @Test
    void thePrincessHasAPairOfEyes() {
        int[] face = FaceArt.front(PeopleArt.made(People.THIMBLE).skin());
        for (int y = 8; y < 11; y++) {
            for (int x = 2; x < 6; x++) {
                assertEquals(face[y * 16 + x], face[y * 16 + x + 8], "dot " + x + ", " + y);
            }
        }
        long white = Arrays.stream(face, 6 * 16, 11 * 16).filter(c -> (c & 0xFFFFFF) == 0xFFFFFF).count();
        assertEquals(2, white, "one light in each, and no white beside them");
    }

    /** The owner: it is meant to be hard to find. It is no brighter than the room, and hardly higher than it was. */
    @Test
    void theElfIsAsHardToFindAsItWas() {
        PeopleArt.Made elf = PeopleArt.made(CastlePeople.ELF);
        assertFalse(elf.head().json("x").contains("light_emission") || elf.head().json("x", true).contains("light_emission"));
        assertFalse(elf.body().json("x").contains("light_emission"));
        for (Sculpt.Box b : elf.head().boxes()) {
            for (double[] c : corners(b)) {
                assertTrue(24 + c[1] < 38.5 && Math.abs(c[0]) < 10, "a cap that falls over, not one that stands up: " + b);
            }
        }
    }
}
