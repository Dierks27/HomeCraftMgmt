package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.unicorn.UnicornRules.Book;
import com.dierks.homecraft.unicorn.UnicornRules.Call;
import com.dierks.homecraft.unicorn.UnicornRules.Flute;
import com.dierks.homecraft.unicorn.UnicornRules.FluteTap;
import com.dierks.homecraft.unicorn.UnicornRules.Follow;
import com.dierks.homecraft.unicorn.UnicornRules.Hint;
import com.dierks.homecraft.unicorn.UnicornRules.Look;
import com.dierks.homecraft.unicorn.UnicornRules.No;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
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

    /**
     * In a game, the castle or the Clubhouse she is told where her unicorn is and what to do. It used to say that it
     * "waits outside" (0.68 to 0.75): she went out of the castle and home, looked all over the town and didn't find it.
     */
    @Test
    void whereAUnicornMayBeCalled() {
        assertNull(UnicornRules.refusal(true, true, false, false, false, false, true, false, true), "at home, hers");
        assertNotNull(UnicornRules.refusal(false, true, false, false, false, false, true, false, true), "switched off");
        assertNotNull(UnicornRules.refusal(true, false, false, false, false, false, true, false, true), "not hers yet");
        assertNotNull(UnicornRules.refusal(true, true, true, false, false, false, true, false, true), "dead");
        assertNotNull(UnicornRules.refusal(true, true, false, true, false, false, true, false, true), "spectating");
        assertEquals(No.AT_HOME, UnicornRules.refusal(true, true, false, false, true, false, false, true, true),
                "in a running HCM game");
        assertEquals(No.AT_HOME, UnicornRules.refusal(true, true, false, false, false, false, false, false, true),
                "on the way back from a game");
        assertEquals(No.AT_HOME, UnicornRules.refusal(true, true, false, false, false, false, true, true, true),
                "standing in a Games world with no session");
        assertEquals(No.AT_HOME, UnicornRules.refusal(true, true, false, false, false, false, true, false, false),
                "not one of the unicorn's worlds");
        assertEquals("Your unicorn is at home! Play your flute there.", No.AT_HOME.words());
        // in Hide and Seek outside she is at home already, and in the Clubhouse the round comes first too
        assertEquals(No.PLAYING, UnicornRules.refusal(true, true, false, false, false, true, true, false, true),
                "in a round outside");
        assertEquals(No.PLAYING, UnicornRules.refusal(true, true, false, false, true, true, false, true, true),
                "in a round in the Clubhouse");
        assertEquals(No.PLAYING, UnicornRules.refusal(true, true, false, false, true, false, false, false, true),
                "on a race track in her own world");
        assertFalse(No.PLAYING.words().contains("home"));
        // the first reason that applies is the one she is told
        assertEquals(UnicornRules.refusal(false, false, true, true, true, false, false, true, false),
                UnicornRules.refusal(false, true, false, false, false, false, true, false, true));
    }

    /** A new horse has seven to fifteen hearts of its own: with seven, one that nothing hurts looked hurt to its rider. */
    @Test
    void itHasARowOfTenHeartsAsItsRiderHas() {
        assertEquals(20, UnicornRules.HEALTH);
    }

    @Test
    void theFluteSaysGoodbyeOnlyToOneThatStandsThereWithNobodyOnIt() {
        int ages = 20 * 60;
        assertTrue(UnicornRules.farewell(Call.GREET, false, false, Look.AWAY, ages, ages, ages));
        assertFalse(UnicornRules.farewell(Call.GREET, true, false, Look.AWAY, ages, ages, ages), "it is still on its way, or going");
        assertFalse(UnicornRules.farewell(Call.GREET, false, true, Look.AWAY, ages, ages, ages), "somebody sits on it");
        assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.AWAY, 60, ages, ages), "it has only just come, or she got off");
        assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.AWAY, ages, 30, ages), "she plays and plays: it stays");
        assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.AWAY, ages, ages, 5), "she walks about with it");
        assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.AT_IT, ages, ages, ages), "she wants to get on");
        assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.NEAR_IT, ages, ages, ages), "she missed it");
        for (Call c : Call.values()) {
            assertEquals(c == Call.GREET, UnicornRules.farewell(c, false, false, Look.AWAY, ages, ages, ages), c.toString());
        }
    }

    /** A click beside it gets on as one at it does, and whoever has it before them never sends it off. */
    @Test
    void aSmallHandThatMissesItGetsOn() {
        double wide = 0.7;
        assertEquals(Look.AT_IT, UnicornRules.look(3, 1, wide));
        assertEquals(Look.AT_IT, UnicornRules.look(3.1, Math.cos(Math.toRadians(36)), wide), "two blocks beside its middle");
        assertEquals(Look.NEAR_IT, UnicornRules.look(3.3, Math.cos(Math.toRadians(44)), wide));
        assertEquals(Look.NEAR_IT, UnicornRules.look(UnicornRules.BESIDE, 1, wide), "out of reach: it only answers");
        assertEquals(Look.AWAY, UnicornRules.look(3, Math.cos(Math.toRadians(50)), wide));
        assertEquals(Look.AWAY, UnicornRules.look(1, -1, wide), "it stands behind her");
    }

    /** However she hammers on the flute, from before it came until long after, it never goes by that. */
    @Test
    void aChildWhoPlaysAllTheTimeNeverSendsItAway() {
        for (int here = 0; here < 20 * 60; here += FluteTune.TICKS) {
            assertFalse(UnicornRules.farewell(Call.GREET, false, false, Look.AWAY, here, FluteTune.TICKS, here));
        }
    }

    @Test
    void thePictureSaysWhichOfTheTwoItWillBe() {
        assertEquals(Hint.COMES, UnicornRules.hint(true, false, false));
        assertEquals(Hint.GOODBYE, UnicornRules.hint(true, true, true));
        assertEquals(Hint.NONE, UnicornRules.hint(true, true, false), "it only answers now");
        assertEquals(Hint.NONE, UnicornRules.hint(false, false, false), "no flute in the hand");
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

    /**
     * With the flute in her hand she still opens doors. Before, every right-click with it was cancelled and called the
     * unicorn, so a door, a chest, a bed or a button did nothing until she changed slot, which nobody can tell a child
     * who can't read.
     */
    @Test
    void theFluteLeavesADoorsClickToTheDoor() {
        assertEquals(FluteTap.CALL, UnicornRules.fluteTap(false, false, false), "into the air");
        assertEquals(FluteTap.CALL, UnicornRules.fluteTap(true, false, false), "on grass, on a wall");
        assertEquals(FluteTap.THE_BLOCKS, UnicornRules.fluteTap(true, true, false), "a door, a chest, a bed, a button");
        assertEquals(FluteTap.CALL, UnicornRules.fluteTap(true, true, true), "sneaking uses the item, as for any item");
        assertEquals(FluteTap.CALL, UnicornRules.fluteTap(false, true, false), "no block, whatever else is said");
    }

    /**
     * The fault of 0.68 to 0.78, seen in the real game: ridden off a mountain of 48 blocks the unicorn, which nothing
     * hurts, landed well and its rider died. The server passes a horse's fall on to its rider whenever the horse's own damage
     * would be above nothing, whether or not that damage then reaches the horse. So both go together: a horse that takes
     * none by its attributes, and a rider who is spared.
     */
    @Test
    void noFallHurtsHerNorWhatTheWorldDoes() {
        assertTrue(UnicornRules.fall(true)[0] >= 1024.0);
        assertEquals(0.0, UnicornRules.fall(true)[1]);
        for (String cause : List.of("FALL", "FIRE", "FIRE_TICK", "LAVA", "HOT_FLOOR", "CAMPFIRE", "CONTACT", "FREEZE",
                "SUFFOCATION")) {
            assertTrue(UnicornRules.spares(true, false, cause, true, false), cause);
            assertFalse(UnicornRules.spares(true, false, cause, false, false), "on foot, or on another horse: " + cause);
        }
        assertTrue(UnicornRules.spares(true, false, "FALL", false, true), "nor who has just left it in the air");
        assertFalse(UnicornRules.spares(true, false, "LAVA", false, true), "but it carries them nowhere any more");
        for (String cause : List.of("ENTITY_ATTACK", "PROJECTILE", "ENTITY_EXPLOSION", "VOID", "KILL", "STARVATION", "MAGIC")) {
            assertFalse(UnicornRules.spares(true, true, cause, true, true), "no armour against anybody: " + cause);
        }
        for (String cause : UnicornRules.WORLD) { // (a cause by another name would spare nobody)
            assertEquals(cause, org.bukkit.event.entity.EntityDamageEvent.DamageCause.valueOf(cause).name());
        }
    }

    /**
     * With the glide off it is a vanilla horse to its rider (the values of {@code AbstractHorse.createBaseHorseAttributes} in
     * the 26.2 server): a long fall hurts as on any horse, unless {@code unicorn.soft_landing} is on.
     */
    @Test
    void withTheGlideOffARiderFallsAsOnAnyHorse() {
        assertEquals(6.0, UnicornRules.fall(false)[0]);
        assertEquals(0.5, UnicornRules.fall(false)[1]);
        assertFalse(UnicornRules.spares(false, false, "FALL", true, true), "riding it off a cliff hurts");
        assertTrue(UnicornRules.spares(false, true, "FALL", true, false));
        assertFalse(UnicornRules.spares(false, true, "FALL", false, false), "on foot, or on another horse");
        assertFalse(UnicornRules.spares(false, true, "LAVA", true, false), "only a fall");
    }

    /** Without her permission the unicorns are off for her: no call, no ride, and one that is out goes. */
    @Test
    void aPlayerWithoutThePermissionIsAsIfTheUnicornsWereOff() {
        // UnicornService hands "the switch and her permission" to both rules as their first word
        assertNotNull(UnicornRules.refusal(false, true, false, false, false, false, true, false, true));
        assertNotNull(UnicornRules.sentAway(false, true, false, false, true, true, 0, true), "even while ridden");
    }

    /**
     * Flutes never pile up: one in her things is all there is. The guard keeps it out of chests and off the ground
     * ({@code GuardRulesTest} has its table); this is what clears a second one, and the flute of someone whose unicorn
     * was taken back.
     */
    @Test
    void oneFluteIsAllThereEverIs() {
        List<String> bag = Arrays.asList("flute", null, "bread", "flute", "flute");
        assertEquals(List.of(3, 4), UnicornRules.spareFlutes(bag, "flute"::equals, true), "the first stays");
        assertEquals(List.of(0, 3, 4), UnicornRules.spareFlutes(bag, "flute"::equals, false), "no unicorn, no flute");
        assertEquals(List.of(), UnicornRules.spareFlutes(Arrays.asList(null, "bread", "flute"), "flute"::equals, true));
        assertEquals(List.of(), UnicornRules.spareFlutes(List.<String>of(), "flute"::equals, false));
    }

    /**
     * Whoever has a unicorn has the flute whenever they are at home. She bought hers in the castle, where nothing is
     * given, and nothing gave it to her afterwards.
     */
    @Test
    void theFluteIsThereWheneverSheIsAtHome() {
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, true, true, false, true, false), "in the castle: not yet");
        assertEquals(Flute.GIVE, UnicornRules.flute(true, true, true, true, true, false), "home: there it is");
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, true, true, true, true, true), "one is enough");
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, true, true, true, false, false), "dead: when she is back");
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, true, false, true, true, false), "the unicorns are off");
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, true, false, true, true, true), "off takes nothing away");
        assertEquals(Flute.LEAVE, UnicornRules.flute(false, false, true, true, true, true),
                "not read yet: hers is never taken because the database was slow");
        assertEquals(Flute.TAKE, UnicornRules.flute(true, false, true, true, true, true), "an admin took it back");
        assertEquals(Flute.LEAVE, UnicornRules.flute(true, false, true, true, true, false), "never had one");
    }

    private static UnicornRules.Place place(int held, int[] free, int[] stuck) {
        boolean[] f = new boolean[36];
        boolean[] may = new boolean[36];
        Arrays.fill(may, true);
        for (int i : free) {
            f[i] = true;
            may[i] = false;
        }
        for (int i : stuck) {
            may[i] = false;
        }
        return UnicornRules.place(f, may, held);
    }

    /**
     * A new flute is in the hot bar, where she sees it: one deep in the bag is one she doesn't have. Something of hers
     * steps into the bag for it only when it must, never what she holds, nor her wand.
     */
    @Test
    void aNewFluteIsWhereSheSeesIt() {
        assertEquals(new UnicornRules.Place(3, -1), place(0, new int[]{3, 5, 20}, new int[0]));
        assertEquals(new UnicornRules.Place(8, 20), place(0, new int[]{20, 30}, new int[0]), "the hot bar is full");
        assertEquals(new UnicornRules.Place(7, 20), place(8, new int[]{20}, new int[0]), "not what she holds");
        assertEquals(new UnicornRules.Place(6, 20), place(8, new int[]{20}, new int[]{7}), "nor her wand");
        assertEquals(new UnicornRules.Place(20, -1), place(8, new int[]{20}, new int[]{0, 1, 2, 3, 4, 5, 6, 7}));
        assertNull(place(0, new int[0], new int[0]), "every place is taken: nothing of hers is ever lost for it");
    }

    /** A click on a fence with the flute used to do nothing at all. */
    @Test
    void aFenceIsNoDoor() {
        assertTrue(UnicornRules.idle("OAK_FENCE"));
        assertTrue(UnicornRules.idle("NETHER_BRICK_FENCE"));
        assertFalse(UnicornRules.idle("OAK_FENCE_GATE"));
        assertFalse(UnicornRules.idle("OAK_DOOR"));
        assertFalse(UnicornRules.idle("CHEST"));
    }

    /** A hop never hurts: even the highest the config allows (jump 1.0) is under what a horse falls unhurt. */
    @Test
    void aHopIsNoFall() {
        assertTrue(hop(UnicornSettings.DEFAULTS.jump()) < 2.5, "shipped, and without its wings: about two blocks");
        assertTrue(hop(1.0) < UnicornRules.fall(false)[0], "the most the config allows: " + hop(1.0));
        assertTrue(hop(UnicornSettings.DEFAULTS.jump()) + 3 < UnicornRules.fall(false)[0], "off a roof with a hop on top");
    }

    /** How high a jump of this strength goes (blocks): gravity 0.08 a tick, drag 0.98. */
    private static double hop(double strength) {
        double height = 0;
        for (double v = strength; v > 0; v = (v - 0.08) * 0.98) {
            height += v;
        }
        return height;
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
