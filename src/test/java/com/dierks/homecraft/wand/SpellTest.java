package com.dierks.homecraft.wand;

import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.wand.Spell.Quest;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Magic Wand's spell catalog: every spell has its own id, number, symbol and colour, a picture (and a silhouette,
 * and a wand of its own) the pack draws, a cooldown and a way to be learned; three are known from the start, and each of
 * the others has a quest a four-year-old can do with what she already knows.
 */
class SpellTest {

    @Test
    void everySpellIsItsOwn() {
        Set<String> ids = new HashSet<>();
        Set<Integer> numbers = new HashSet<>();
        Set<String> glyphs = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Spell s : Spell.values()) {
            assertTrue(s.id().matches("[a-z][a-z_]*[a-z]"), "an id for the config and the pack: " + s.id());
            assertTrue(ids.add(s.id()), "two spells called " + s.id());
            assertTrue(numbers.add(s.number()), "two spells numbered " + s.number());
            assertTrue(glyphs.add(s.glyph()), "two spells with the symbol " + s.glyph());
            assertTrue(names.add(s.display()), "two spells named " + s.display());
            assertEquals(s.ordinal() + 1, s.number(), s.id() + ": numbered in order, a new spell goes at the end");
            assertSame(s, Spell.byId(s.id()));
            assertSame(s, Spell.byId(" " + s.id().toUpperCase() + " "), "any case");
            assertSame(s, Spell.byNumber(s.number()));
        }
        assertNull(Spell.byId("abracadabra"));
        assertNull(Spell.byId(null));
        assertNull(Spell.byNumber(0));
        assertNull(Spell.byNumber(Spell.values().length + 1));
        assertEquals(Spell.values().length, Spell.ids().size());
        assertTrue(Spell.values().length <= WandScreens.RING.length, "every spell has a tile on the wheel");
    }

    @Test
    void everySpellHasAPictureACooldownAndAColour() {
        for (Spell s : Spell.values()) {
            assertTrue(WandArt.draws(s.picture()), s.id() + " has a picture");
            assertTrue(WandArt.draws(s.shadow()), s.id() + " has a silhouette");
            assertTrue(WandArt.draws(s.wandPicture()), s.id() + " has its own wand");
            assertEquals("wand_" + s.id(), s.picture());
            assertEquals("magic_wand_" + s.id(), s.wandPicture());
            assertTrue(s.cooldown() >= 1, s.id() + " can't be spammed: " + s.cooldown());
            assertTrue(s.cooldown() <= 60, s.id() + " is never a long wait: " + s.cooldown());
            assertNotNull(s.plain(), s.id() + " has a stand-in without the pack");
            assertFalse(s.plain() == org.bukkit.Material.AIR || s.plain().name().startsWith("LEGACY_"),
                    s.id() + "'s stand-in is a real item: " + s.plain());
            assertTrue(s.colour().matches("&[0-9a-f]"), s.id() + " colour " + s.colour());
            assertTrue(s.rgb() > 0 && s.rgb() <= 0xFFFFFF);
            assertNotNull(s.touch());
            // one symbol, below U+FFFF (Bedrock draws nothing above it: BedrockGlyphTest)
            assertEquals(1, s.glyph().length(), s.id());
            assertFalse(Character.isSurrogate(s.glyph().charAt(0)), s.id());
            assertTrue(s.banner().contains(s.glyph()) && s.banner().contains(s.display()));
        }
        assertEquals(30, Spell.GROW.cooldown(), "Grow is a treat, not a farm");
        for (Spell s : Spell.values()) {
            if (s != Spell.GROW) {
                assertTrue(s.cooldown() < Spell.GROW.cooldown(), s.id() + " waits less than Grow");
            }
        }
    }

    @Test
    void threeSpellsFromTheStart() {
        assertEquals(List.of(Spell.SPARKLE, Spell.BUBBLES, Spell.DANCE), Spell.starters(),
                "Dance came last and is everybody's at once: nobody has to finish the School for it");
        for (Spell s : Spell.starters()) {
            assertNull(s.quest());
            assertTrue(s.starter());
            assertSame(s == Spell.DANCE ? Spell.Touch.ANIMAL : Spell.Touch.NOTHING, s.touch(),
                    "the first spells change nothing at all, and a dance asks as the Rainbow Sheep does");
        }
    }

    @Test
    void everyOtherSpellHasAQuestSheCanDo() {
        for (Spell s : Spell.values()) {
            if (s.starter()) {
                continue;
            }
            Quest q = s.quest();
            assertNotNull(q, s.id() + " has an unlock rule");
            assertTrue(q.goal() >= 2 && q.goal() <= WandRules.BAR_MAX, s.id() + ": a small quest, one star a step: "
                    + q.goal());
            assertFalse(q.words().isBlank());
            if (q.kind() == Quest.Kind.CAST) {
                Spell asked = Spell.byId(q.spell());
                assertNotNull(asked, s.id() + " asks for a real spell: " + q.spell());
                assertTrue(asked.ordinal() < s.ordinal(), s.id() + " asks for a spell learned before it: "
                        + asked.id());
                assertTrue(q.words().contains(asked.display()), q.words());
                // the quest can be finished in a couple of minutes of casting
                assertTrue(asked.cooldown() * q.goal() <= 120, s.id() + ": " + asked.cooldown() * q.goal() + "s");
            } else {
                assertNull(q.spell());
            }
        }
        assertEquals("Cast Sparkle 9 times", Spell.BLOOM.quest().words());
        assertEquals("Feed 2 animals", Spell.RAINBOW_SHEEP.quest().words());
        assertEquals("Jump 9 times", Spell.FLOAT.quest().words());
        assertEquals("Pick 5 flowers", Spell.GROW.quest().words());
        assertEquals(1, new Quest(Quest.Kind.JUMP, null, 0).goal(), "a quest is at least one step");
    }

    @Test
    void onlyGrowTouchesTheWorld() {
        for (Spell s : Spell.values()) {
            assertEquals(s == Spell.GROW, s.touch() == Spell.Touch.WORLD, s.id());
            assertEquals(s == Spell.TINY || s == Spell.GIANT, s.touch() == Spell.Touch.SIZE, s.id());
        }
        assertSame(Spell.Touch.ANIMAL, Spell.RAINBOW_SHEEP.touch());
        assertSame(Spell.Touch.SELF, Spell.FLOAT.touch());
    }
}
