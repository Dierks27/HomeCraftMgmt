package com.dierks.homecraft.gui.games.hideout;

import com.dierks.homecraft.games.hideout.OutSettings;
import com.dierks.homecraft.wand.WandScreens;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The screen of Hide and Seek outside: no slot twice, and right as it opens. */
class HideOutLayoutTest {

    @Test
    void noSlotIsUsedTwice() {
        List<Integer> slots = new ArrayList<>(List.of(HideOutLayout.HEADER, HideOutLayout.LOOK_LABEL,
                HideOutLayout.SIZE_LABEL, HideOutLayout.HELPERS_LABEL, 48, 49));
        for (int[] row : List.of(HideOutLayout.HEADS, HideOutLayout.SIZES, HideOutLayout.HELPERS)) {
            for (int s : row) {
                slots.add(s);
            }
        }
        for (int s = HideOutLayout.BIG_FROM; s <= HideOutLayout.BIG_TO; s++) {
            slots.add(s);
        }
        assertEquals(slots.size(), new HashSet<>(slots).size());
        List<Integer> round = new ArrayList<>(List.of(HideOutLayout.HEADER, HideOutLayout.LOOK_LABEL, HideOutLayout.CLOCK,
                HideOutLayout.BACK, HideOutLayout.WAY_OUT, 48, 49));
        for (int s : HideOutLayout.HEADS) {
            round.add(s);
        }
        for (int s = HideOutLayout.BIG_FROM; s <= HideOutLayout.BIG_TO; s++) {
            round.add(s);
        }
        assertEquals(round.size(), new HashSet<>(round).size(), "nor in a round");
        assertTrue(HideOutLayout.BIG_MIDDLE > HideOutLayout.BIG_FROM && HideOutLayout.BIG_MIDDLE < HideOutLayout.BIG_TO);
        for (OutSettings.Size s : OutSettings.Size.values()) {
            assertNotNull(Material.matchMaterial(HideOutLayout.sizePicture(s)));
        }
    }

    @Test
    void whoeverIsAloneHasAHelperSoGoIsRightAtOnce() {
        assertEquals(1, HideOutLayout.helpers(0, 3, 1));
        assertEquals(0, HideOutLayout.helpers(0, 3, 2), "two of them need none");
        assertEquals(0, HideOutLayout.helpers(0, 0, 1), "no good place: none is offered");
        assertEquals(2, HideOutLayout.helpers(3, 2, 2), "never more than there are places for");
    }

    @Test
    void theHelpersPlaces() {
        assertEquals(List.of("npc", "add", ""), HideOutLayout.helperPlaces(1, 3));
        assertEquals(List.of("add", "", ""), HideOutLayout.helperPlaces(0, 1));
        assertEquals(List.of("npc", "npc", ""), HideOutLayout.helperPlaces(2, 2));
        assertEquals(List.of("", "", ""), HideOutLayout.helperPlaces(2, 0));
    }

    @Test
    void theWheelsEyeHasACornerOfItsOwn() {
        Set<Integer> taken = new HashSet<>(List.of(WandScreens.EMOTES, WandScreens.EXIT, WandScreens.HEAD, WandScreens.WAND,
                WandScreens.CHOSEN));
        for (int s : WandScreens.RING) {
            taken.add(s);
        }
        assertFalse(taken.contains(WandScreens.HIDE));
    }
}
