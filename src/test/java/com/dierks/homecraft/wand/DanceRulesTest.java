package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.WandTaps.Clicked;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who dances, for how long, how big the steps are, when it is over early, and whose click it is. */
class DanceRulesTest {

    @Test
    void aDanceEndsWithABar() {
        assertEquals(320, DanceRules.until(0, 16), "the whole dance, once");
        assertEquals(0, DanceRules.nextBar(-37));
        assertEquals(0, DanceRules.nextBar(0));
        assertEquals(40, DanceRules.nextBar(1));
        // somebody joining at any moment has the shipped sixteen seconds too, from its first bar on
        for (long now = 0; now < 1000; now++) {
            long begins = DanceRules.nextBar(now);
            assertTrue(begins >= now && begins < now + DanceFigure.BAR && begins % DanceFigure.BAR == 0);
            assertEquals(begins + 320, DanceRules.until(begins, 16));
            for (int seconds = 3; seconds <= 60; seconds++) {
                long until = DanceRules.until(begins, seconds);
                assertEquals(0, until % DanceFigure.BAR);
                assertTrue(until - begins >= 2 * DanceFigure.BAR, "never only a bow: " + seconds);
                assertTrue(Math.abs(until - begins - seconds * 20) <= DanceFigure.BAR / 2, seconds + " seconds");
            }
        }
    }

    @Test
    void itTurnsToWhoeverWandedIt() {
        // yaw 0 looks south (z up), 90 west (x down)
        assertEquals(0, DanceRules.front("PANDA", 0, 0, 3), 1e-6, "she stands before it");
        assertEquals(180, Math.abs(DanceRules.front("PANDA", 0, 0, -3)), 1e-6, "she stands behind it");
        assertEquals(90, DanceRules.front("PANDA", 0, -3, 0), 1e-4);
        assertEquals(-90, DanceRules.front("PANDA", 180, -3, 0), 1e-4, "the short way");
        assertEquals(180, Math.abs(DanceRules.front("NAUTILUS", 0, 0, 3)), 1e-6, "its face is at the other end");
        assertEquals(0, DanceRules.front("PANDA", 77, 0.1, 0.1), 1e-9, "she flies right over it");
        assertEquals(0, DanceRules.turning(10), "no wait for a little");
        for (double far = 20; far <= 180; far += 5) {
            double at = 0;
            for (int t = 0; t < DanceRules.turning(far); t++) {
                at = DanceRules.turned(at, far, DanceRules.TO_HER);
            }
            assertEquals(far, at, 1e-6, "it looks at her before its first bar");
            assertTrue(DanceRules.turning(far) <= 20, "and she never waits a second for it");
        }
        assertTrue(DanceRules.follows(3, 2) && !DanceRules.follows(0.5, 0.5) && !DanceRules.follows(20, 0));
    }

    @Test
    void aBatFliesToWhereItWillHang() {
        double tall = 0.9f;
        for (double y = -61; y < 5; y += 0.0137) {
            double to = y + DanceRules.hang(y, tall, false);
            assertTrue(Math.abs(to - y) <= 0.5 + 1e-6, "never far: " + y + " -> " + to);
            // the game's own sum, every tick while it sleeps
            assertEquals(to, Math.floor(to) + 1 - tall, 1e-4, "and there it stays");
            assertEquals(1, Math.abs(y + DanceRules.hang(y, tall, true) - to), 1e-6, "or one block on");
        }
    }

    @Test
    void turningIsSmoothAndTheShortWayRound() {
        assertEquals(10, DanceRules.turned(0, 10), 1e-9);
        assertEquals(DanceRules.MOST_TURN, DanceRules.turned(0, 170), 1e-9);
        assertEquals(-DanceRules.MOST_TURN, DanceRules.turned(0, 190), 1e-9);
        assertEquals(355 + 10 - 360, DanceRules.turned(355, 365), 1e-9, "over the top");
        assertEquals(0, DanceRules.turned(0, 720), 1e-9, "two whole turns are none");
        double at = 0;
        for (int i = 0; i < 6; i++) {
            at = DanceRules.turned(at, 175);
        }
        assertEquals(175, at, 1e-6, "one that joins in a spin has caught up in a moment");
    }

    @Test
    void stepsFitTheAnimal() {
        assertEquals(1, DanceRules.stride(0.9), 0.01, "a cow");
        assertTrue(DanceRules.stride(0.2) >= 0.65 && DanceRules.stride(0.4) < 1, "a chick toddles");
        assertEquals(1.3, DanceRules.stride(4), 1e-9, "a happy ghast doesn't sweep the yard");
        // (0.3 is the highest hop: a block and a quarter would be over a fence's foot, this is well under one)
        for (double tall : new double[]{0.3, 0.7, 1.4, 2.4, 4}) {
            for (boolean baby : new boolean[]{true, false}) {
                double v = 0.3 * DanceRules.spring(tall, baby);
                double high = 0;
                while (v > 0) {
                    high += v;
                    v = (v - 0.08) * 0.98;
                }
                assertTrue(high < 1.0, "never as high as a block, so never over a wall or a fence: " + high);
            }
        }
    }

    @Test
    void overEarly() {
        assertFalse(DanceRules.carriedOff(0.4, 0.7), "a hop");
        assertTrue(DanceRules.carriedOff(1.5, 0), "a piston");
        assertTrue(DanceRules.carriedOff(0, -1), "the ground went");
        assertTrue(DanceRules.carriedOff(0, 3));
        assertTrue(DanceRules.backHome(0.2, true));
        assertFalse(DanceRules.backHome(0.2, false), "never put down out of the air");
        assertFalse(DanceRules.backHome(2, true), "never a jump");
        assertFalse(DanceRules.backHome(0, true), "already there");
    }

    @Test
    void noHelpInAFight() {
        assertTrue(DanceRules.fighting(true, true, false), "a bear after somebody");
        assertTrue(DanceRules.fighting(true, false, true), "a dog after a zombie");
        assertFalse(DanceRules.fighting(true, false, false), "a cat after a rabbit forgets it");
        assertFalse(DanceRules.fighting(false, false, false));
    }

    @Test
    void herHorseAndHerDogDanceToo() {
        for (Clicked what : Clicked.values()) {
            boolean animal = List.of(Clicked.RIDE, Clicked.PET, Clicked.LEASHED).contains(what);
            assertEquals(animal, DanceRules.takesClick(what, true, true, false), what.name());
            assertFalse(DanceRules.takesClick(what, false, true, false), "another spell on the wand: she gets on");
            assertFalse(DanceRules.takesClick(what, true, false, false), "not hers to have dance: its own business");
            assertFalse(DanceRules.takesClick(what, true, true, true), "sneaking: its own use after all");
        }
    }

    @Test
    void aBearCubKeepsItsHeadOn() {
        assertFalse(DanceRules.looksRight("POLAR_BEAR", DanceFigure.Act.REAR, true));
        assertTrue(DanceRules.looksRight("POLAR_BEAR", DanceFigure.Act.REAR, false));
        assertFalse(DanceRules.looksRight("PANDA", DanceFigure.Act.SIT, true), "nor does a panda cub hang in the air");
        assertTrue(DanceRules.looksRight("PANDA", DanceFigure.Act.SIT, false));
        assertTrue(DanceRules.looksRight("PANDA", DanceFigure.Act.ROLL, true));
        assertTrue(DanceRules.looksRight("HORSE", DanceFigure.Act.REAR, true), "a foal rears as it should");
    }

    @Test
    void whoseHeadMoves() {
        assertTrue(DanceRules.nods("CHICKEN", false));
        assertFalse(DanceRules.nods("CHICKEN", true), "a chick is one piece");
        assertFalse(DanceRules.nods("HOGLIN", false));
        assertTrue(DanceRules.turnsHead("HOGLIN", false));
        assertFalse(DanceRules.turnsHead("COD", false));
        assertTrue(DanceRules.nods("PIG", true));
        assertFalse(DanceRules.looksRight("MULE", DanceFigure.Act.GRAZE, true), "no nose under the ground");
        assertTrue(DanceRules.looksRight("MULE", DanceFigure.Act.GRAZE, false));
    }

    @Test
    void nobodyDancesIntoTheFire() {
        assertFalse(DanceRules.dangerCame(false, false, false, false));
        assertTrue(DanceRules.dangerCame(true, false, false, false), "lava comes flowing");
        assertFalse(DanceRules.dangerCame(true, false, true, false), "it stood by the fireplace all along");
        assertTrue(DanceRules.dangerCame(true, true, true, false), "and now it is at its side");
        assertFalse(DanceRules.dangerCame(true, true, true, true));
    }

    @Test
    void enoughAirForADance() {
        assertEquals(200, DanceRules.enoughAir(300), "a cow has ten seconds left to swim up");
        assertEquals(200, DanceRules.enoughAir(4800), "a dolphin that has been down for a minute dances");
        assertEquals(100, DanceRules.enoughAir(150));
    }

    @Test
    void aShyOneStaysAMoment() {
        assertTrue(DanceRules.shy("FOX", false));
        assertTrue(DanceRules.shy("CAT", false));
        assertFalse(DanceRules.shy("CAT", true), "her own cat isn't afraid of her");
        assertFalse(DanceRules.shy("COW", false));
        assertTrue(DanceRules.REST >= 40 && DanceRules.REST <= 100);
    }

    @Test
    void aDancingAnimalIsStillAnOrdinaryOne() {
        assertFalse(WandRules.hcmOwned(List.of(WandKeys.DANCE.toString(), WandKeys.SHEEP.toString())),
                "a rainbow sheep may dance, a dancing one may be a rainbow");
        assertTrue(WandRules.hcmOwned(List.of(WandKeys.DANCE.toString(), "homecraftmanagement:unicorn")));
    }
}
