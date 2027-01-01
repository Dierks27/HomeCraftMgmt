package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.NoPush;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, everything Hide and Seek (and the Mouse House) changes is put back on every way out: the name-tag team
 * ({@link HideTags}) round the Clubhouse's no-push team ({@link NoPush}) whatever the order, a crash's leftovers at the
 * start, and the order the Clubhouse lets a player go in (Hide and Seek and the Mouse House first, then their size, then
 * the no-push team).
 */
class HideCleanupTest {

    /** A scoreboard's teams, as a map. */
    private static final class Board implements HideTags.Board, NoPush.Board {
        final Map<String, String> teamOf = new HashMap<>();
        final Map<String, Set<String>> options = new HashMap<>();

        @Override
        public String teamOf(String entry) {
            return teamOf.get(entry);
        }

        @Override
        public void ensureHidden(String team) {
            options.computeIfAbsent(team, k -> new HashSet<>()).addAll(Set.of("nametag:never", "collision:never"));
        }

        @Override
        public void ensureNoCollision(String team) {
            options.computeIfAbsent(team, k -> new HashSet<>()).add("collision:never");
        }

        @Override
        public boolean exists(String team) {
            return options.containsKey(team);
        }

        @Override
        public void add(String team, String entry) {
            teamOf.put(entry, team);
        }

        @Override
        public void remove(String team, String entry) {
            teamOf.remove(entry, team);
        }

        @Override
        public Set<String> entries(String team) {
            Set<String> out = new HashSet<>();
            teamOf.forEach((e, t) -> {
                if (t.equals(team)) {
                    out.add(e);
                }
            });
            return out;
        }
    }

    private static final UUID LILAH = UUID.nameUUIDFromBytes("lilah".getBytes());

    @Test
    void aRoundHidesNameTagsAndPutsTheNoPushTeamBack() {
        Board b = new Board();
        NoPush np = new NoPush(() -> b);
        HideTags tags = new HideTags(() -> b);
        assertTrue(np.on(LILAH, "Lilah"), "in the Clubhouse: no pushing");
        assertEquals(NoPush.TEAM, b.teamOf("Lilah"));
        assertTrue(tags.on("Lilah"));
        assertEquals(HideTags.TEAM, b.teamOf("Lilah"), "a round: her name tag hidden");
        assertTrue(b.options.get(HideTags.TEAM).containsAll(Set.of("nametag:never", "collision:never")),
                "never shown, and still nobody pushes");
        assertTrue(tags.on("Lilah"), "on once");
        tags.off("Lilah", team -> !NoPush.TEAM.equals(team) || np.isOn(LILAH));
        assertEquals(NoPush.TEAM, b.teamOf("Lilah"), "the round over: back on the no-push team");
        assertFalse(tags.isOn("Lilah"));
        np.off(LILAH, "Lilah");
        assertNull(b.teamOf("Lilah"), "out of the Clubhouse: on no team");
    }

    @Test
    void leavingTheClubhouseMidRoundLeavesNoTeamBehind() {
        Board b = new Board();
        b.options.put("family", new HashSet<>());
        b.add("family", "Lilah"); // another plugin's team, before the Clubhouse
        NoPush np = new NoPush(() -> b);
        HideTags tags = new HideTags(() -> b);
        np.on(LILAH, "Lilah");
        tags.on("Lilah");
        // the Clubhouse's order: Hide and Seek first (back to no-push), then off the no-push team (back to her own)
        tags.off("Lilah", team -> !NoPush.TEAM.equals(team) || np.isOn(LILAH));
        np.off(LILAH, "Lilah");
        assertEquals("family", b.teamOf("Lilah"), "her own team back");
        // the other order (the no-push team let go first): she is not put back on a team the Clubhouse let go of
        Board c = new Board();
        NoPush np2 = new NoPush(() -> c);
        HideTags tags2 = new HideTags(() -> c);
        np2.on(LILAH, "Lilah");
        tags2.on("Lilah");
        np2.off(LILAH, "Lilah");
        tags2.off("Lilah", team -> !NoPush.TEAM.equals(team) || np2.isOn(LILAH));
        assertNull(c.teamOf("Lilah"), "on no team, not left on the no-push or the hide team");
    }

    @Test
    void anNpcsBodyAndACrashsLeftoversComeOff() {
        Board b = new Board();
        HideTags tags = new HideTags(() -> b);
        tags.on("1b3a-mannequin");
        tags.off("1b3a-mannequin", null);
        assertNull(b.teamOf("1b3a-mannequin"));
        tags.on("Dad");
        tags.on("Lilah");
        assertEquals(2, tags.offAll(null), "the game stopping: everyone");
        assertTrue(b.entries(HideTags.TEAM).isEmpty());
        // a crash: still on the team (saved with the world), nothing remembered; the start empties it
        b.add(HideTags.TEAM, "Dad");
        HideTags fresh = new HideTags(() -> b);
        assertEquals(1, fresh.clearAll());
        assertNull(b.teamOf("Dad"));
        assertEquals(0, new HideTags(() -> null).clearAll(), "no scoreboard: nothing, no throw");
        assertFalse(new HideTags(() -> null).on("Dad"));
    }

    /** Every way out of a round goes through one place, and that one gives all of it back. */
    @Test
    void everyWayOutGivesNameAndMapBack() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "com", "dierks", "homecraft", "games", "clubhouse",
                "HideAndSeek.java"));
        String release = src.substring(src.indexOf("private void release(UUID id, Player p) {"));
        release = release.substring(0, release.indexOf("\n    }\n"));
        assertTrue(release.contains("show.release(id, p)") && release.contains("veil.show(id, p,")
                && release.contains("veil.mapsBack(id)"), release);
        assertEquals(1, src.split("veil\\.hide\\(", -1).length - 1, "hidden in one place, at Go");
        for (String way : new String[]{"void left(UUID id, Player p) {", "private void finish(boolean again) {",
                "private void second() {"}) {
            String body = src.substring(src.indexOf(way));
            assertTrue(body.substring(0, body.indexOf("\n    }\n")).contains("release("), way);
        }
        String stop = src.substring(src.indexOf("private void stopAll(boolean tell) {"));
        stop = stop.substring(0, stop.indexOf("\n    }\n"));
        assertTrue(stop.contains("show.stop()") && stop.contains("veil.stop()"));
    }

    /**
     * The Clubhouse lets a player go in the right order on every way out (home, a quit, sent home, the Clubhouse
     * stopping): out of Hide and Seek (its team back to the no-push one), out of the Mouse House, then their size back
     * (the drink's, the Mini World's), then off the no-push team.
     */
    @Test
    void theClubhouseLetsGoInTheRightOrder() throws IOException {
        String src = Files.readString(Path.of("src", "main", "java", "com", "dierks", "homecraft", "games", "clubhouse",
                "Clubhouse.java"));
        String gone = src.substring(src.indexOf("private void gone(UUID id, Player p) {"));
        gone = gone.substring(0, gone.indexOf("\n    }\n"));
        int hide = gone.indexOf("HideAndSeek.left(");
        int mouse = gone.indexOf("outOfMouseHouse(p)");
        int drinks = gone.indexOf("drinks.gone(");
        int party = gone.indexOf("party.gone(");
        int push = gone.indexOf("noPushOff(");
        assertTrue(hide >= 0 && mouse > hide && drinks > mouse && party > drinks && push > party,
                "gone: Hide and Seek, the Mouse House, the sizes, then the no-push team");
        String stop = src.substring(src.indexOf("private void stopRoom() {"));
        stop = stop.substring(0, stop.indexOf("\n    }\n"));
        int stopHide = stop.indexOf("HideAndSeek.clubhouseStops(");
        int stopMouse = stop.indexOf("outOfMouseHouse(");
        assertTrue(stopHide >= 0 && stopMouse > stopHide && stop.indexOf("drinks.stop()") > stopMouse
                && stop.indexOf("party.stop()") > stopMouse && stop.indexOf("noPushOff(") > stopMouse,
                "stopping: the same order");
    }
}
