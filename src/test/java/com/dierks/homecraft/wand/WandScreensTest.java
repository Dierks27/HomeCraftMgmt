package com.dierks.homecraft.wand;

import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.wand.Spell.Quest;
import com.dierks.homecraft.wand.WandScreens.Pic;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The spell wheel and the Spell School as plain numbers: every spell has one tile of its own on each, nothing sits on
 * anything else, and every quest is two pictures that exist.
 */
class WandScreensTest {

    private static boolean inside(int slot) {
        return slot >= 0 && slot < WandScreens.SIZE;
    }

    @Test
    void theWheelIsARingRoundTheChosenSpell() {
        Set<Integer> used = new HashSet<>();
        for (Spell s : Spell.values()) {
            int slot = WandScreens.ringSlot(s);
            assertTrue(inside(slot), s.id());
            assertTrue(used.add(slot), s.id() + " has a tile of its own");
        }
        for (int extra : new int[]{WandScreens.schoolSlot(), WandScreens.CHOSEN, WandScreens.WAND,
                WandScreens.EXIT, WandScreens.EMOTES}) {
            assertTrue(inside(extra));
            assertTrue(used.add(extra), "nothing sits on anything else: " + extra);
        }
        assertEquals(WandScreens.RING.length, new HashSet<>(List.of(box(WandScreens.RING))).size());
        assertEquals(Spell.values().length, WandScreens.RING.length, "the ring is full of spells");
        assertEquals(WandScreens.HEAD, WandScreens.schoolSlot(), "and the School's door is where its picture is");
        assertEquals(11, WandScreens.ringSlot(Spell.SPARKLE), "the first spell is top left, where she looks first");
        assertEquals(12, WandScreens.ringSlot(Spell.BUBBLES));
        // a ring: each tile is next to the one before (clockwise), and the last is next to the first
        for (int i = 0; i < WandScreens.RING.length; i++) {
            int a = WandScreens.RING[i];
            int b = WandScreens.RING[(i + 1) % WandScreens.RING.length];
            int step = Math.abs(a % 9 - b % 9) + Math.abs(a / 9 - b / 9);
            assertEquals(1, step, a + " and " + b + " are neighbours");
        }
        // and the chosen spell and the wand are inside it
        for (int in : new int[]{WandScreens.CHOSEN, WandScreens.WAND}) {
            assertTrue(in % 9 > 2 && in % 9 < 6 && in / 9 > 1 && in / 9 < 4, "inside the ring: " + in);
        }
        assertEquals(49, WandScreens.EXIT, "the way out is where it is on every HomeCraft screen");
    }

    private static Integer[] box(int[] in) {
        Integer[] out = new Integer[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i];
        }
        return out;
    }

    @Test
    void theSchoolsShelfQuestAndBar() {
        Set<Integer> used = new HashSet<>();
        assertTrue(used.add(WandScreens.HEAD));
        assertTrue(used.add(WandScreens.EXIT));
        int before = -1;
        for (Spell s : Spell.values()) {
            int slot = WandScreens.shelfSlot(s);
            assertTrue(inside(slot) && used.add(slot), s.id() + " has a place of its own on the shelf");
            assertTrue(slot > before, "in order, left to right and top to bottom");
            before = slot;
        }
        assertTrue(WandScreens.SHELF.length >= Spell.values().length);
        for (int quest : new int[]{WandScreens.QUEST_WITH, WandScreens.QUEST_WHAT, WandScreens.QUEST_ARROW,
                WandScreens.QUEST_PRIZE}) {
            assertTrue(inside(quest) && used.add(quest), "the quest row is its own: " + quest);
            assertEquals(3, quest / 9, "one row, read left to right");
        }
        assertTrue(WandScreens.QUEST_WITH < WandScreens.QUEST_WHAT && WandScreens.QUEST_WHAT
                < WandScreens.QUEST_ARROW && WandScreens.QUEST_ARROW < WandScreens.QUEST_PRIZE);
        for (int goal = 1; goal <= 25; goal++) {
            int[] bar = WandScreens.bar(goal);
            assertEquals(WandRules.barLength(goal), bar.length);
            for (int i = 0; i < bar.length; i++) {
                assertEquals(4, bar[i] / 9, "the bar is the fifth row");
                assertFalse(used.contains(bar[i]), "and its own: " + bar[i]);
                if (i > 0) {
                    assertEquals(bar[i - 1] + 1, bar[i], "side by side");
                }
            }
            // in the middle of the row
            int left = bar[0] % 9;
            int right = 8 - bar[bar.length - 1] % 9;
            assertTrue(Math.abs(left - right) <= 1, goal + ": " + left + " and " + right);
        }
    }

    @Test
    void everyQuestIsTwoPicturesThatExist() {
        for (Spell s : Spell.values()) {
            Quest q = s.quest();
            if (q == null) {
                continue;
            }
            List<Pic> pics = WandScreens.questPics(q);
            assertEquals(2, pics.size(), s.id());
            assertEquals(1, pics.get(0).amount(), s.id() + ": what you do it with, once");
            assertEquals(q.goal(), pics.get(1).amount(), s.id() + ": what you do, as many as its goal");
            for (Pic p : pics) {
                assertNotNull(p.plain(), s.id() + " has a stand-in without the pack");
                assertFalse(p.plain() == org.bukkit.Material.AIR, s.id() + ": " + p.plain());
                assertTrue(p.amount() >= 1 && p.amount() <= 64);
                if (p.model() != null) {
                    assertTrue(WandArt.draws(p.model()), s.id() + ": the pack draws " + p.model());
                }
            }
            if (q.kind() == Quest.Kind.CAST) {
                Spell cast = Spell.byId(q.spell());
                assertEquals(cast.wandPicture(), pics.get(0).model(), "the wand with that spell on");
                assertEquals(cast.picture(), pics.get(1).model(), "and the spell");
                assertEquals(cast.plain(), pics.get(1).plain());
            }
        }
        // a quest for a spell nobody knows still draws (a barrier), never throws
        List<Pic> odd = WandScreens.questPics(new Quest(Quest.Kind.CAST, "abracadabra", 3));
        assertEquals(WandArt.WAND, odd.get(0).model());
        assertEquals(3, odd.get(1).amount());
        assertEquals(64, WandScreens.questPics(new Quest(Quest.Kind.JUMP, null, 500)).get(1).amount(),
                "never more than a tile holds");
        assertTrue(FoodArt.draws(FoodArt.ARROW), "the School's arrow is the Cookbook's");
    }

    @Test
    void theActionBarsStars() {
        assertEquals("&d\u273F &6&8\u2606\u2606\u2606\u2606\u2606\u2606\u2606\u2606\u2606",
                WandService.progressLine(Spell.BLOOM, 0));
        assertEquals("&d\u273F &6\u2605\u2605\u2605\u2605\u2605&8\u2606\u2606\u2606\u2606",
                WandService.progressLine(Spell.BLOOM, 5), "five casts, five stars: every step shows");
        assertEquals("&a\u2601 &6\u2605&8\u2606", WandService.progressLine(Spell.RAINBOW_SHEEP, 1));
        assertEquals("&a\u2601 &6\u2605\u2605&8", WandService.progressLine(Spell.RAINBOW_SHEEP, 2));
        for (Spell s : Spell.values()) {
            for (char c : WandService.progressLine(s, 1).toCharArray()) {
                assertFalse(Character.isSurrogate(c), "Bedrock draws every symbol");
            }
        }
    }
}
