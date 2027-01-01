package com.dierks.homecraft.wand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bubbles wash spells off: who is meant, whose animals are left alone, and the foam's little show in the right order. */
class WashRulesTest {

    @Test
    void aSmallHandFindsItsSheep() {
        assertTrue(WashRules.near(0) > DanceRules.NEAR, "a cloud of bubbles is wider than a dance's stars");
        assertTrue(WashRules.near(10) > WashRules.near(3), "and the further off, the more room there is");
        assertTrue(WashRules.near(100) <= 2.5, "but never half the meadow");
    }

    @Test
    void otherPeoplesAnimalsAreAsSafeAsFromTheSpellsThemselves() {
        for (boolean build : new boolean[]{true, false}) {
            assertEquals(WandRules.mayTouch(Spell.RAINBOW_SHEEP.touch(), false, build, true), WashRules.may(false, build, true));
            assertEquals(WandRules.mayTouch(Spell.TINY.touch(), false, build, true), WashRules.may(false, build, true));
        }
        assertTrue(WashRules.may(true, false, false), "somebody else in the bubbles is their own size again anywhere");
    }

    @Test
    void sheWashesHerselfWhenShePointsAtNobody() {
        assertTrue(WashRules.herself(true, false, false));
        assertFalse(WashRules.herself(true, true, false), "the cow before her is meant");
        assertFalse(WashRules.herself(false, false, false), "nothing on her: bubbles in the air, as ever");
        assertFalse(WashRules.herself(true, false, true), "the flowers were meant, or the sheep that is clean by now");
    }

    @Test
    void aHeldButtonGoesOnWithWhatItWashed() {
        assertFalse(WashRules.goesOn(null, 5_000));
        assertTrue(WashRules.goesOn(5_000L, 5_000 + 2 * WandRules.SAME_PRESS_MS), "a click may come late");
        assertFalse(WashRules.goesOn(5_000L, 7_000), "a new press, when the bubbles are ready again");
    }

    @Test
    void theSpellsComeOffUnderTheFoam() {
        assertTrue(WashRules.RUNS < WashRules.OFF && WashRules.OFF < WashRules.SLIDES, "nobody sees the switch");
        assertTrue(WashRules.SHAKE_FROM > WashRules.SLIDES && WashRules.SHAKE_FROM <= WashRules.SLIDES + WashRules.SLIDE);
        assertTrue(WashRules.LATEST > WashRules.SHAKE_FROM + DanceFigure.BAR + DanceFigure.BEAT, "a bow is waited for");
    }

    @Test
    void theColoursRunDownOneAfterTheOther() {
        assertEquals(-1, WashRules.runs(0, 0), "first there is foam");
        assertEquals(1, WashRules.runs(WashRules.RUNS, 0), 1e-9);
        for (int beat = WashRules.RUNS + 4; beat < WashRules.RUNS + 14; beat++) {
            assertTrue(WashRules.runs(beat, 0) < WashRules.runs(beat - 1, 0), "down and never up");
            assertTrue(WashRules.runs(beat, 1) > WashRules.runs(beat, 0), "the next one is over it");
        }
        for (int i = 0; i < WandRules.RAINBOW.size() - 1; i++) {
            assertTrue(WashRules.runs(WashRules.RUN_DRY + 15, i) < 0, "and at the end they are all gone");
        }
    }

    @Test
    void itShakesItselfToBothSidesAndStandsAsItStood() {
        double most = 0;
        double least = 0;
        for (int t = 0; t < WashRules.SHAKES; t++) {
            most = Math.max(most, WashRules.wag(t));
            least = Math.min(least, WashRules.wag(t));
        }
        assertTrue(most > 15 && least < -15);
        assertEquals(0, WashRules.wag(WashRules.SHAKES - 1));
        assertEquals(0, WashRules.wag(-1));
    }

    @Test
    void aFloatEndsOnlyNearTheGround() {
        assertTrue(WashRules.letsGo(0.5));
        assertTrue(WashRules.letsGo(3));
        assertFalse(WashRules.letsGo(12), "from up there the feather carries her down first");
    }

    @Test
    void aDancerBowsWithTheNextBeat() {
        for (long now = 80; now <= 120; now++) {
            long over = DanceRules.bowed(now);
            assertEquals(0, over % DanceFigure.BEAT, "on the beat");
            long bow = over - DanceFigure.BAR;
            assertTrue(bow >= now && bow < now + DanceFigure.BEAT, "a whole bow, and soon");
        }
        // wanded again in the middle of its bow, its next dance begins with a bar of the music
        assertEquals(0, DanceRules.nextBar(DanceRules.bowed(91)) % DanceFigure.BAR);
    }
}
