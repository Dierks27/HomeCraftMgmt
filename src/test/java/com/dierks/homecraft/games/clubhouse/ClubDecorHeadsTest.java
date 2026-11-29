package com.dierks.homecraft.games.clubhouse;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, the owner: the heads in the kids' room's display case face the wrong way. A billboarded item display shows
 * its back to whoever looks, and a head's face is on its other side, so every head shown as a "face" is turned round.
 */
class ClubDecorHeadsTest {

    @Test
    void headsAndSkullsAreTurnedRoundAndNothingElseIs() {
        for (String head : List.of("CREEPER_HEAD", "PIGLIN_HEAD", "ZOMBIE_HEAD", "DRAGON_HEAD", "SKELETON_SKULL",
                "WITHER_SKELETON_SKULL", "PLAYER_HEAD")) {
            assertTrue(ClubDecor.isHead(head), head);
        }
        for (String other : List.of("PUFFERFISH", "COOKIE", "GLASS_BOTTLE", "RED_DYE", "APPLE", "TURTLE_EGG")) {
            assertFalse(ClubDecor.isHead(other), other);
        }
        assertFalse(ClubDecor.isHead(null));
    }

    @Test
    void everyHeadInTheDisplayCaseIsOne() {
        List<String> heads = new ArrayList<>();
        for (String s : ClubhousePlanner.PLUSH_LOW) {
            if (s.endsWith("_HEAD") || s.endsWith("_SKULL")) {
                heads.add(s);
            }
        }
        assertTrue(heads.size() >= 5, "the case's low shelf is heads");
        heads.forEach(h -> assertTrue(ClubDecor.isHead(h), h));
    }
}
