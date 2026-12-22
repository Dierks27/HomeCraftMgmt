package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.wand.Spell;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The Magic Wand stays in her hand. Nothing the Clubhouse shows (its decorations, the ball pit, the claw machines, the
 * display case, the prize counter) is the wand or one of its pictures, by pack model or by name, and none of the
 * Clubhouse's own models has a wand's name: a wand on a shelf she can't take down, or one that does nothing in the
 * claw machine, is a promise the Clubhouse can't keep (the wand never works in an HCM game), as with the Kitchen's
 * foods ({@link KitchenNotOnShowTest}, {@link ArcadeNoFoodTest}).
 */
class WandNotOnShowTest {

    @Test
    void noWandIsOnShow() {
        List<String> shown = new ArrayList<>();
        for (ClubhousePlanner.Prop p : ClubhousePlanner.decor(ClubhouseSettings.defaults().box(),
                ClubhousePlanner.Rooms.BOTH)) {
            shown.add(p.what());
        }
        shown.addAll(List.of(ClubhousePlanner.PLUSH_LOW));
        shown.addAll(List.of(ClubhousePlanner.PLUSH_HIGH));
        shown.addAll(List.of(ClubhousePlanner.ARCADE_PRIZES));
        shown.addAll(List.of(ClubhousePlanner.CLAW_PLUSH));
        shown.addAll(List.of(ClubhousePlanner.BALLS));
        for (String what : shown) {
            String w = what == null ? "" : what.toLowerCase(Locale.ROOT);
            assertFalse(w.contains("magic_wand"), "a wand on show: " + what);
            for (String name : WandArt.names()) {
                assertFalse(w.equals(WandArt.modelId(name)) || w.equals(name), "the wand's art on show: " + what);
            }
            for (Spell s : Spell.values()) {
                assertFalse(w.equals("wand_" + s.id()), "a spell on show: " + what);
            }
        }
    }

    @Test
    void noClubhouseModelHasAWandsName() {
        for (ClubModels.Model m : ClubModels.all()) {
            assertFalse(WandArt.draws(m.name()), "the Clubhouse's " + m.name() + " is one of the wand's pictures");
            assertFalse(m.name().startsWith("magic_wand") || m.name().startsWith("wand_"),
                    "the Clubhouse's " + m.name() + " looks like the wand's");
        }
    }
}
