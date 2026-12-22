package com.dierks.homecraft.gui.games.golf;

import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.golf.GolfGroup;
import com.dierks.homecraft.games.golf.GolfRun;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Golf together's two screens (EVENTS-OWNER-DECISIONS D4), with no server: the party and the shared
 * scorecard. Pinned here: every build paints every slot once; the party shows who's in, who hosts
 * and who's ready in the NAMES, only the host can start (with 2 or more), a full party can't invite;
 * the shared card has a row per player with their holes, where they are in the NAME, the group
 * ranking at the end, page arrows only at 45 and 53 for 18 holes and the way out at 49; and every
 * line uses glyphs Bedrock can draw and none of the words the games never say.
 */
class GolfTogetherScreensTest {

    private static final UUID SAM = new UUID(0, 1);
    private static final UUID AVA = new UUID(0, 2);

    // ---- the party ------------------------------------------------------------------------------

    private static GolfPartyMenu.View party(boolean youHost, String startBlock, int members, boolean open) {
        List<GolfPartyMenu.Member> m = new ArrayList<>();
        m.add(new GolfPartyMenu.Member("Sam", true, true, youHost));
        if (members > 1) {
            m.add(new GolfPartyMenu.Member("Ava", false, false, !youHost));
        }
        for (int i = 2; i < members; i++) {
            m.add(new GolfPartyMenu.Member("P" + i, false, false, false));
        }
        return new GolfPartyMenu.View("Meadow", 9, 27, m, 4, youHost, open, startBlock);
    }

    @Test
    void theLineUpShowsWhosComingWhoLeadsAndOneBigGo() {
        List<GolfPartyMenu.Tile> t = GolfPartyMenu.tiles(party(true, null, 2, true), false);
        assertEquals(GolfPartyMenu.SIZE, t.size(), "27 slots");
        for (int i = 0; i < t.size(); i++) {
            assertEquals(i, t.get(i).slot(), "every slot, in order");
        }
        assertEquals("&dGolf together &7- Meadow, 2 coming", t.get(GolfPartyMenu.HEADER).name(), "the course, who comes");
        assertEquals("&aSam &7(you) &7- leader", t.get(GolfPartyMenu.FIRST_MEMBER).name(), "the leader");
        assertEquals("&fAva", t.get(GolfPartyMenu.FIRST_MEMBER + 1).name(), "a friend: coming, nothing to tap");
        assertEquals(Material.LIGHT_GRAY_STAINED_GLASS_PANE, t.get(GolfPartyMenu.FIRST_MEMBER + 2).material(),
                "a free spot");
        for (int slot = GolfPartyMenu.START - 1; slot <= GolfPartyMenu.START + 1; slot++) {
            assertEquals("&a&l▶ Go! &7- everyone to hole 1", t.get(slot).name(), "one big green Go, three slots wide");
            assertEquals(Material.LIME_CONCRETE, t.get(slot).material());
        }
        assertEquals("&a&l+ Ask a friend", t.get(GolfPartyMenu.INVITE).name(), "room to ask (into the GROUP)");
        assertEquals("&dPick another game", t.get(GolfPartyMenu.LEAVE).name(),
                "0.68.0: no Leave the party - a line-up holds nobody; this goes back to Play together");
        assertEquals(Material.BARRIER, t.get(GolfPartyMenu.EXIT).material(), "the way out at 22");
        for (GolfPartyMenu.Tile tile : t) {
            assertFalse(tile.name().toLowerCase(java.util.Locale.ROOT).contains("ready"), "no Ready to tap: " + tile.name());
            assertFalse(tile.name().toLowerCase(java.util.Locale.ROOT).contains("leave the party"), tile.name());
        }
    }

    @Test
    void onlyTheLeaderGoesAndEveryGreyButtonSaysWhy() {
        List<GolfPartyMenu.Tile> guest = GolfPartyMenu.tiles(party(false, "Only the group's leader can start.", 2, true),
                true);
        assertEquals("&7Waiting for Sam's Go", guest.get(GolfPartyMenu.START).name(), "a member waits for the leader");
        List<GolfPartyMenu.Tile> alone = GolfPartyMenu.tiles(party(true, "It needs 2 players - ask a friend to play"
                + " together.", 1, true), true);
        assertEquals("&7Go &8- It needs 2 players - ask a friend to play together.", alone.get(GolfPartyMenu.START).name(),
                "alone: the reason is in the NAME");
        List<GolfPartyMenu.Tile> full = GolfPartyMenu.tiles(party(true, null, 4, true), true);
        assertEquals("&7The round is full &8(4)", full.get(GolfPartyMenu.INVITE).name(), "4 of 4: full");
        List<GolfPartyMenu.Tile> playing = GolfPartyMenu.tiles(party(true, "It has already started.", 2, false),
                true);
        assertEquals("&7Playing now", playing.get(GolfPartyMenu.INVITE).name(), "nobody is asked in mid-round");
        assertEquals("&c&lEnd the round", playing.get(GolfPartyMenu.LEAVE).name(), "the leader's clear way to end it");
    }

    // ---- the shared card --------------------------------------------------------------------------

    private static GolfGroup group(int holes) {
        Map<UUID, String> names = new LinkedHashMap<>();
        names.put(SAM, "Sam");
        names.put(AVA, "Ava");
        List<Integer> pars = new ArrayList<>();
        for (int i = 0; i < holes; i++) {
            pars.add(3);
        }
        return new GolfGroup(1, "meadow", "Meadow", pars, names);
    }

    @Test
    void theSharedCardHasARowPerPlayerWithWhereTheyAre() {
        GolfGroup g = group(9);
        g.holeDone(SAM, new GolfRun.HoleScore(3, 1, false));
        g.strokes(AVA, 2);
        List<GolfGroupCardMenu.Tile> t = GolfGroupCardMenu.tiles(g.card(), 0, false);
        assertEquals(GolfGroupCardMenu.SIZE, t.size(), "54 slots");
        assertEquals("&dGolf together &8· &fMeadow &7- hole 1 of 9", t.get(GolfGroupCardMenu.HEADER).name(), "the hole");
        assertEquals("&fSam &7- done with hole 1", t.get(9).name(), "Sam's row: done with the hole");
        assertEquals(Material.NETHER_STAR, t.get(10).material(), "Sam's hole-in-one shines");
        assertTrue(t.get(10).glint(), "with a glint");
        assertEquals(1, t.get(10).amount(), "the stack count is the hole number");
        assertEquals("&fAva &7- hole 1: 2 strokes so far", t.get(18).name(), "Ava's row: playing");
        assertEquals(Material.LIGHT_BLUE_CONCRETE, t.get(19).material(), "Ava's hole 1 is being played");
        assertEquals(Material.GRAY_CONCRETE, t.get(20).material(), "hole 2 not played yet");
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, t.get(27).material(), "no third player");
        assertEquals("&7Still playing: Ava &8- &epicked up in 2:00", t.get(GolfGroupCardMenu.STATUS).name(),
                "who is still out, and when the hole clock picks their ball up, in the NAME for Bedrock");
        assertEquals(Material.BARRIER, t.get(GolfGroupCardMenu.EXIT).material(), "the way out at 49");
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, t.get(GolfGroupCardMenu.PREV).material(), "9 holes: one page");
        assertEquals(Material.ARROW, t.get(GolfGroupCardMenu.NEXT).material(), "hole 9 is on the next page");
    }

    /**
     * Audit GOLF00: the card's own words about the hole clock say the clock THIS hole gives, as the chat line
     * and the action bar do: 3:00 on a Golf v4 par 5 ({@link GolfGroup#holeClock(int)}), 2:00 on a par 3 and on
     * every older or hand-built course, never a fixed 2:00.
     */
    @Test
    void theCardSaysTheClockThisHoleGives() {
        Map<UUID, String> names = new LinkedHashMap<>();
        names.put(SAM, "Sam");
        names.put(AVA, "Ava");
        List<Integer> pars = List.of(5, 3);
        GolfGroup g = new GolfGroup(1, "week", "Golf of the Week", pars,
                List.of(GolfGroup.holeClock(5), GolfGroup.holeClock(3)), names);
        g.holeDone(SAM, new GolfRun.HoleScore(5, 4, false));
        GolfGroup.Card card = g.card();
        assertEquals(180, card.holeClock(), "a v4 par 5 gives 3:00");
        List<GolfGroupCardMenu.Tile> t = GolfGroupCardMenu.tiles(card, 0, false);
        assertEquals("&7Still playing: Ava &8- &epicked up in 3:00", t.get(GolfGroupCardMenu.STATUS).name(),
                "the running clock");
        assertTrue(t.get(GolfGroupCardMenu.STATUS).lore().contains("&7The first ball in starts a 3:00"),
                "and the words about it say the same 3:00: " + t.get(GolfGroupCardMenu.STATUS).lore());
        assertFalse(String.join(" ", t.get(GolfGroupCardMenu.STATUS).lore()).contains("2:00"), "never a fixed 2:00");

        g.holeDone(AVA, new GolfRun.HoleScore(5, 6, false));
        assertTrue(g.advance(), "everyone in: on to the par 3");
        g.holeDone(SAM, new GolfRun.HoleScore(3, 3, false));
        List<GolfGroupCardMenu.Tile> next = GolfGroupCardMenu.tiles(g.card(), 0, false);
        assertTrue(next.get(GolfGroupCardMenu.STATUS).lore().contains("&7The first ball in starts a 2:00"),
                "a par 3 gives 2:00: " + next.get(GolfGroupCardMenu.STATUS).lore());

        GolfGroup old = group(9); // a hand-built course, or an Adventure Golf layout: 2:00 on every hole
        old.holeDone(SAM, new GolfRun.HoleScore(3, 2, false));
        assertTrue(GolfGroupCardMenu.tiles(old.card(), 0, false).get(GolfGroupCardMenu.STATUS).lore()
                .contains("&7The first ball in starts a 2:00"), "an older course keeps 2:00");
    }

    @Test
    void eighteenHolesPageWithArrowsOnlyAt45And53() {
        GolfGroup g = group(18);
        assertEquals(3, GolfGroupCardMenu.pages(g.card()), "8 holes a page");
        List<GolfGroupCardMenu.Tile> middle = GolfGroupCardMenu.tiles(g.card(), 1, false);
        assertEquals(Material.ARROW, middle.get(GolfGroupCardMenu.PREV).material(), "back");
        assertEquals(Material.ARROW, middle.get(GolfGroupCardMenu.NEXT).material(), "on");
        assertEquals(9, middle.get(10).amount(), "page 2 starts at hole 9");
        for (GolfGroupCardMenu.Tile tile : middle) {
            if (tile.material() == Material.ARROW) {
                assertTrue(tile.slot() == 45 || tile.slot() == 53, "arrows only at 45 and 53: " + tile.slot());
            }
            if (tile.material() == Material.BARRIER) {
                assertEquals(49, tile.slot(), "the way out only at 49");
            }
        }
        List<GolfGroupCardMenu.Tile> last = GolfGroupCardMenu.tiles(g.card(), 2, false);
        assertEquals(17, last.get(10).amount(), "the last page: holes 17 and 18");
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, last.get(12).material(), "nothing past hole 18");
    }

    @Test
    void theEndRanksTheGroupAndOffersPlayingAgain() {
        GolfGroup g = group(2);
        g.holeDone(SAM, new GolfRun.HoleScore(3, 2, false));
        g.holeDone(AVA, new GolfRun.HoleScore(3, 3, false));
        g.advance();
        g.holeDone(SAM, new GolfRun.HoleScore(3, 3, false));
        g.holeDone(AVA, new GolfRun.HoleScore(3, 3, false));
        g.advance();
        List<GolfGroupCardMenu.Tile> t = GolfGroupCardMenu.tiles(g.card(), 0, true);
        assertTrue(t.get(GolfGroupCardMenu.HEADER).name().endsWith("final"), "final");
        assertEquals("&61st Sam &7- 5 strokes (1 under par)", t.get(9).name(), "Sam 1st, his total in the name");
        assertEquals("&f2nd Ava &7- 6 strokes (par)", t.get(18).name(), "Ava 2nd");
        assertEquals("&6Fewest strokes: Sam", t.get(GolfGroupCardMenu.STATUS).name(), "the winner");
        assertEquals("&aPlay again together", t.get(GolfGroupCardMenu.AGAIN).name(), "play again");
        assertEquals(Material.GRAY_STAINED_GLASS_PANE,
                GolfGroupCardMenu.tiles(g.card(), 0, false).get(GolfGroupCardMenu.AGAIN).material(),
                "not while away or out of the party");
    }

    @Test
    void everyLineIsKidSafeAndDrawable() {
        List<String> lines = new ArrayList<>();
        for (GolfPartyMenu.Tile t : GolfPartyMenu.tiles(party(true, null, 2, true), true)) {
            lines.add(t.name());
            lines.addAll(t.lore());
        }
        GolfGroup g = group(3);
        g.holeDone(SAM, new GolfRun.HoleScore(3, 6, true));
        g.left(AVA);
        for (GolfGroupCardMenu.Tile t : GolfGroupCardMenu.tiles(g.card(), 0, true)) {
            lines.add(t.name());
            lines.addAll(t.lore());
        }
        for (String l : lines) {
            assertEquals(List.of(), GenCopy.copyProblems(l), l);
            assertFalse(l.toLowerCase().matches(".*\\b(bet|wager|gamble|casino|lucky|almost|sink)\\b.*"), "never: " + l);
        }
    }
}
