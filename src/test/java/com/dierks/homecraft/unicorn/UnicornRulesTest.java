package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornRules.Book;
import com.dierks.homecraft.unicorn.UnicornRules.Call;
import com.dierks.homecraft.unicorn.UnicornRules.Follow;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The unicorn's rules with no server: where it may be called (never in a game, the Clubhouse or the Hub), what a call
 * does, when it is sent away, and that a player has at most one out.
 */
class UnicornRulesTest {

    @Test
    void whereAUnicornMayBeCalled() {
        assertNull(UnicornRules.refusal(true, true, false, false, false, true, false, true), "at home, hers");
        assertNotNull(UnicornRules.refusal(false, true, false, false, false, true, false, true), "switched off");
        assertNotNull(UnicornRules.refusal(true, false, false, false, false, true, false, true), "not hers yet");
        assertNotNull(UnicornRules.refusal(true, true, true, false, false, true, false, true), "dead");
        assertNotNull(UnicornRules.refusal(true, true, false, true, false, true, false, true), "spectating");
        String game = UnicornRules.refusal(true, true, false, false, true, false, true, true);
        assertNotNull(game, "in a running HCM game");
        assertTrue(game.contains("games"), game);
        assertNotNull(UnicornRules.refusal(true, true, false, false, false, false, false, true),
                "on the way back from a game");
        assertNotNull(UnicornRules.refusal(true, true, false, false, false, true, true, true),
                "standing in a Games world with no session");
        assertNotNull(UnicornRules.refusal(true, true, false, false, false, true, false, false),
                "not one of the unicorn's worlds");
        // the first reason that applies is the one she is told
        assertEquals(UnicornRules.refusal(false, false, true, true, true, false, true, false),
                UnicornRules.refusal(false, true, false, false, false, true, false, true));
    }

    @Test
    void whatACallDoes() {
        assertEquals(Call.APPEAR, UnicornRules.call(false, false, true, 0, 24), "none out: one appears");
        assertEquals(Call.RIDING, UnicornRules.call(true, true, true, 0, 24), "she is on it");
        assertEquals(Call.GREET, UnicornRules.call(true, false, true, 3, 24), "it is right here");
        assertEquals(Call.GREET, UnicornRules.call(true, false, true, UnicornRules.BESIDE, 24));
        assertEquals(Call.COME, UnicornRules.call(true, false, true, 12, 24), "in sight: it comes when called");
        assertEquals(Call.COME, UnicornRules.call(true, false, true, 24, 24));
        assertEquals(Call.AGAIN, UnicornRules.call(true, false, true, 24.5, 24), "far away: away, and here again");
        assertEquals(Call.AGAIN, UnicornRules.call(true, false, false, 2, 24), "in another world");
    }

    @Test
    void whenAUnicornIsSentAway() {
        assertNull(UnicornRules.sentAway(true, true, false, false, true, true, 0, true), "ridden");
        assertNull(UnicornRules.sentAway(true, true, false, false, true, false, 10, true), "waiting nearby");
        assertNull(UnicornRules.sentAway(true, true, false, false, true, false, UnicornRules.LEFT_BEHIND, true));
        assertNotNull(UnicornRules.sentAway(true, true, false, false, true, false, UnicornRules.LEFT_BEHIND + 1, true),
                "left far behind on foot");
        assertNull(UnicornRules.sentAway(true, true, false, false, true, true, 500, true),
                "a rider is never 'far' from what she rides");
        assertNotNull(UnicornRules.sentAway(true, false, false, false, true, false, 1, true), "she logged off");
        assertNotNull(UnicornRules.sentAway(true, true, false, false, false, false, 1, true), "she changed world");
        assertNotNull(UnicornRules.sentAway(true, true, false, true, true, false, 1, true), "she went to a game");
        assertNotNull(UnicornRules.sentAway(true, true, true, false, true, false, 1, true), "she died");
        assertNotNull(UnicornRules.sentAway(false, true, false, false, true, true, 0, true), "switched off");
        assertNotNull(UnicornRules.sentAway(true, true, false, false, true, true, 0, false),
                "the world was taken off the list");
        assertTrue(UnicornRules.LEFT_BEHIND > UnicornRules.FOLLOW_JUMP, "it steps to her side long before it is gone");
    }

    @Test
    void followMe() {
        assertEquals(Follow.STAY, UnicornRules.follow(true, false, 3), "near: it stands");
        assertEquals(Follow.WALK, UnicornRules.follow(true, false, 8), "a little way off: it walks after her");
        assertEquals(Follow.STEP_BESIDE, UnicornRules.follow(true, false, 20), "too far to walk: beside her");
        assertEquals(Follow.STAY, UnicornRules.follow(false, false, 20), "unicorn.follow off");
        assertEquals(Follow.STAY, UnicornRules.follow(true, true, 20), "she is in a boat or on something else");
        assertEquals(Follow.STAY, UnicornRules.follow(true, false, UnicornRules.FOLLOW_FROM));
        assertEquals(Follow.WALK, UnicornRules.follow(true, false, UnicornRules.FOLLOW_JUMP));
    }

    @Test
    void onePerPlayer() {
        Book book = new Book();
        UUID lilah = UUID.randomUUID();
        UUID dad = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID dads = UUID.randomUUID();
        assertNull(book.put(lilah, first), "her first: nothing to remove");
        assertEquals(first, book.of(lilah));
        assertEquals(lilah, book.owner(first));
        assertEquals(first, book.put(lilah, second), "a second one out names the first, which is removed");
        assertEquals(second, book.of(lilah));
        assertNull(book.owner(first), "the first is nobody's now");
        assertEquals(1, book.size(), "never two for one player");
        assertNull(book.put(lilah, second), "the same one again is no second");
        assertNull(book.put(dad, dads));
        assertEquals(2, book.size());
        assertEquals(Set.of(lilah, dad), book.owners());
        // leftovers: anything tagged a unicorn that the book doesn't have for that owner
        assertTrue(book.leftover(lilah, first), "the one that was replaced");
        assertFalse(book.leftover(lilah, second));
        assertFalse(book.leftover(dad, dads));
        assertTrue(book.leftover(null, UUID.randomUUID()), "tagged, but with no owner that reads");
        assertTrue(book.leftover(UUID.randomUUID(), UUID.randomUUID()), "an owner with none out (after a crash)");
        assertEquals(second, book.remove(lilah));
        assertNull(book.remove(lilah));
        assertNull(book.of(lilah));
        assertNull(book.owner(second));
        assertTrue(book.leftover(lilah, second), "sent away: if it is ever seen again it is removed");
        assertEquals(1, book.size());
        assertEquals(dads, book.of(dad), "and nobody else's is touched");
    }

    /**
     * The meadow blooms. The live check found no flower ever came up behind the unicorn: the rule asked the
     * {@code dirt} block tag, and on 26.2 that tag is dirt, coarse dirt and rooted dirt only (the 26.2 jar's
     * {@code data/minecraft/tags/block/dirt.json}). The ground is named block by block instead, and every name must be
     * a material of this API.
     */
    @Test
    void flowersBloomOnGrassWhichTheDirtTagDoesNotHold() {
        for (String ground : new String[] {"GRASS_BLOCK", "DIRT", "PODZOL", "MOSS_BLOCK", "SNOW_BLOCK", "MUD"}) {
            assertTrue(UnicornRules.bloomsOn(ground), ground);
            assertNotNull(org.bukkit.Material.getMaterial(ground), ground + " is a block of this API");
        }
        for (String name : UnicornRules.BLOOMS_ON) {
            org.bukkit.Material m = org.bukkit.Material.getMaterial(name);
            assertNotNull(m, name + " is a material of this API");
        }
        for (String not : new String[] {"STONE", "WATER", "AIR", "OAK_PLANKS", "FARMLAND", "SAND", "GRASS_BLOCKS"}) {
            assertFalse(UnicornRules.bloomsOn(not), not);
        }
        assertFalse(UnicornRules.bloomsOn(null));
    }
}
