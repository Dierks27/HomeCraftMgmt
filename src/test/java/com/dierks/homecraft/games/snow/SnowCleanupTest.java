package com.dierks.homecraft.games.snow;

import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, the Snowball Fight puts everything back on every way out, and never hurts anyone. The live game needs a
 * server, so this reads how it is wired: each way out (the round's end, a player leaving the Hub or the server, the
 * season or an admin switching it off, the game, the Hub or the server stopping) reaches the code that takes the
 * snowballs out of hands, the snowballs out of the air, the boss bar, the numbers and the helpers away; the snowballs are
 * the Hub's kit items (so the session's own end strips them, and they never reach the Bag or anyone's real things); and
 * a snowball's hit is cancelled before any damage or push.
 */
class SnowCleanupTest {

    private static final Path GAME = Path.of("src/main/java/com/dierks/homecraft/games/snow/SnowballFight.java");
    private static final Path HUB = Path.of("src/main/java/com/dierks/homecraft/games/hub/Hub.java");

    /** The body of the first method called {@code name} in {@code src} (its braces matched). */
    static String body(String src, String signature) {
        int at = src.indexOf(signature);
        assertTrue(at >= 0, "no " + signature);
        int open = src.indexOf('{', at);
        int depth = 0;
        for (int i = open; i < src.length(); i++) {
            char c = src.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return src.substring(open, i + 1);
            }
        }
        throw new AssertionError("unbalanced " + signature);
    }

    private static String game() throws IOException {
        return Files.readString(GAME);
    }

    @Test
    void theHubTellsTheGameOfEveryWayOutAndHandsItTheThrows() throws IOException {
        String hub = Files.readString(HUB);
        assertTrue(body(hub, "public void onSessionEnd(").contains("SnowballFight.left("),
                "home with Leave, /hcm leave, sent home, the Hub closing, a stop: out of the round");
        assertTrue(body(hub, "public void onQuit(").contains("SnowballFight.left("), "a quit");
        assertTrue(body(hub, "public void onKitUse(").contains("SnowballFight.thrown("), "a click throws");
        assertTrue(body(hub, "private void arrived(").contains("SnowballFight.arrived("), "the tile's screen");
        String g = game();
        assertTrue(body(g, "public void onQuit(").contains("left("), "and the game hears a quit itself");
        assertTrue(body(g, "public static void left(").contains("games.guard("),
                "in its own guard: a bug here never stops a visit from ending");
        assertTrue(body(g, "public static void thrown(").contains("games.guard("), "a throw too");
    }

    @Test
    void leavingTakesTheSnowballsTheBarAndTheNumber() throws IOException {
        String left = body(game(), "void left(UUID id, Player p)");
        for (String step : List.of("takeSnowballs(", "hideBar(", "removeNumber(", "r.leave(", "lobby.leave(")) {
            assertTrue(left.contains(step), "a player leaving: " + step);
        }
    }

    @Test
    void theEndOfARoundTakesEverythingAway() throws IOException {
        String g = game();
        String celebrate = body(g, "private void celebrate()");
        assertTrue(celebrate.contains("clearShots()") && celebrate.contains("takeSnowballs("),
                "the time is up: no snowball left in a hand or the air");
        String finish = body(g, "private void finish(boolean again)");
        for (String step : List.of("round = null", "clearShots()", "takeSnowballs(", "hideBar()", "removeBoard()",
                "npcs.clear()", "ammo.clear()")) {
            assertTrue(finish.contains(step), "a round over, any way: " + step);
        }
        assertTrue(body(g, "void endNow(boolean tell)").contains("finish(false)"), "stopped: the same, no screen");
    }

    @Test
    void switchingOffTakesTheSquareDown() throws IOException {
        String g = game();
        String stopAll = body(g, "private void stopAll(boolean tell)");
        assertTrue(stopAll.contains("endNow(") && stopAll.contains("removeArena()") && stopAll.contains("npcs.clear()"),
                "the game, the games or the server stopping: the round ends and the square comes down");
        assertTrue(body(g, "public void stop()").contains("stopAll("));
        assertTrue(body(g, "public void start()").contains("WorldEntities.sweep(this)"),
                "whatever a crash left is swept at the start");
        String keep = body(g, "private void keepArena()");
        int out = keep.indexOf("if (!out())");
        assertTrue(out >= 0, "the season over, forced off, or the Hub closed");
        String whenOut = keep.substring(out, keep.indexOf("return;", out));
        assertTrue(whenOut.contains("endNow(") && whenOut.contains("removeArena()"), "the round ends, the square goes");
        assertTrue(body(g, "String setForce(").contains("removeArena()"), "an admin's off, at once");
    }

    @Test
    void theSnowballsAreTheHubsKitItemsAndNeverAnyonesOwn() throws IOException {
        String g = game();
        String show = body(g, "private void showSnowballs(");
        assertTrue(show.contains("KitItems.item(hub, KIT") && show.contains("KitItems.put("),
                "a kit item of the Hub's visit: the session strips it, the Bag never banks it");
        assertTrue(show.contains("KitItems.clear("), "emptied only through the kit rules");
        String take = body(g, "private void takeSnowballs(");
        assertTrue(take.contains("KitItems.clear(") && take.contains("KIT.equals(KitItems.action("),
                "only the game's own snowballs are taken");
        assertFalse(g.contains(".addItem("), "never a plain snowball handed to anyone to keep");
    }

    @Test
    void aHitNeverHurtsOrPushesAndAnOutsideSnowballDoesNothing() throws IOException {
        String g = game();
        String hit = body(g, "private void projectileHit(ProjectileHitEvent e)");
        assertTrue(hit.indexOf("e.setCancelled(true)") >= 0, "the hit is cancelled before the server acts on it");
        assertTrue(hit.indexOf("e.setCancelled(true); // a snowball from outside") >= 0
                || hit.contains("a snowball from outside the game does nothing"),
                "a snowball from outside the game does nothing to anyone in it");
        assertTrue(hit.contains("pr.remove()"), "and is gone");
        String start = body(g, "public void start()");
        assertTrue(start.contains("EntityDamageByEntityEvent.class") && start.contains("e.setCancelled(true)"),
                "no damage from a game snowball, ever (the session guard cancels the rest)");
        String landed = body(g, "private void landed(Shot s, UUID target)");
        for (String never : List.of("damage(", "setVelocity(", "addPotionEffect(", "setFreezeTicks(", "knockback")) {
            assertFalse(landed.contains(never), "a hit only scores and sparkles: no " + never);
        }
    }

    @Test
    void theScoreboardReadsTheRound() {
        UUID dad = UUID.randomUUID();
        UUID lilah = UUID.randomUUID();
        SnowRound r = new SnowRound(Mode.TEAMS, List.of(new SnowRound.Member(dad, "Dad", false, Team.RED),
                new SnowRound.Member(lilah, "Lilah", false, Team.GREEN)), 0, 60_000, 5_000);
        r.tick(3_000);
        r.hit(lilah, dad, 4_000);
        String board = SnowballFight.boardText(r);
        assertTrue(board.contains("Red 0") && board.contains("Green 1"), board);
        SnowRound e = new SnowRound(Mode.EVERYONE, List.of(new SnowRound.Member(dad, "Dad", false, null),
                new SnowRound.Member(lilah, "Lilah", false, null)), 0, 60_000, 5_000);
        e.tick(3_000);
        e.hit(lilah, dad, 4_000);
        String b2 = SnowballFight.boardText(e);
        assertTrue(b2.indexOf("Lilah") < b2.indexOf("Dad"), "the leader first: " + b2);
        assertTrue(SnowballFight.startable(Mode.EVERYONE, e.members()));
        assertFalse(SnowballFight.startable(Mode.TEAMS, List.of(new SnowRound.Member(dad, "Dad", false, Team.RED),
                new SnowRound.Member(lilah, "Lilah", false, Team.RED))), "both on red: no");
        assertFalse(SnowballFight.startable(Mode.EVERYONE, List.of(new SnowRound.Member(dad, "Dad", false, null))));
    }
}
