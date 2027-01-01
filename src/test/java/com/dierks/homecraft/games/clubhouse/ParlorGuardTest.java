package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.NoPush;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The owner's fixed rule while the server runs ("The casino stuff has to stay in a secret space though - I dont want
 * kids in there"): nobody without both permissions stays in the Game Parlor, however they came in; whoever is in there
 * has no name tag; and nothing in there makes a sound the whole world hears. (What the blocks do is
 * {@link ParlorLeakTest}'s and {@link GreatHouseTest}'s.)
 */
class ParlorGuardTest {

    private static final String PARLOR = "hcm.clubhouse.parlor";
    private static final String CHANCE = "hcm.games.chance";

    /** A player with a place and permissions that change. */
    private static final class Who {
        final UUID id;
        final String name;
        final Set<String> has = new HashSet<>(Set.of(PARLOR, CHANCE));
        boolean in;
        boolean walled = true;
        boolean glows;

        Who(String name) {
            this.name = name;
            this.id = UUID.nameUUIDFromBytes(name.getBytes());
            this.player = seen(this);
        }

        final Player player;

        private static Player seen(Who who) {
            return (Player) Proxy.newProxyInstance(ParlorGuardTest.class.getClassLoader(),
                new Class<?>[]{Player.class}, (proxy, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> who.id;
                    case "getName", "toString" -> who.name;
                    case "hasPermission" -> who.has.contains((String) a[0]);
                    case "hashCode" -> who.id.hashCode();
                    case "equals" -> proxy == a[0];
                    default -> throw new UnsupportedOperationException(m.getName());
                });
        }
    }

    /** A scoreboard's teams, as a map. */
    private static final class Board implements HideTags.Board, NoPush.Board {
        final Map<String, String> teamOf = new HashMap<>();
        final Set<String> teams = new HashSet<>();
        final Set<String> hidden = new HashSet<>();

        @Override
        public String teamOf(String entry) {
            return teamOf.get(entry);
        }

        @Override
        public void ensureHidden(String team) {
            teams.add(team);
            hidden.add(team);
        }

        @Override
        public void ensureNoCollision(String team) {
            teams.add(team);
        }

        @Override
        public boolean exists(String team) {
            return teams.contains(team);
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

        boolean tagShows(String entry) {
            return !hidden.contains(teamOf.get(entry));
        }
    }

    private final Who dad = new Who("Dad");
    private final Who child = new Who("Child");
    private final Board board = new Board();
    /** Whose dot is on nobody's locator bar. */
    private final Set<String> offBar = new HashSet<>();
    private final NoPush push = new NoPush(() -> board);
    private final ParlorGuard guard = new ParlorGuard(new HideTags(() -> board, ParlorGuard.TEAM), push::isOn,
            p -> {
                glowEnds(p.getName());
                offBar.add(p.getName());
            }, id -> offBar.remove(id.equals(dad.id) ? "Dad" : "Child"));
    private final List<String> out = new ArrayList<>();

    private void glowEnds(String name) {
        (name.equals("Dad") ? dad : child).glows = false;
    }

    private List<UUID> second() {
        List<Who> all = List.of(dad, child);
        ParlorGuard.Where where = new ParlorGuard.Where() {
            private Who of(Player p) {
                return all.stream().filter(w -> w.id.equals(p.getUniqueId())).findFirst().orElseThrow();
            }

            @Override
            public boolean in(Player p) {
                return of(p).in;
            }

            @Override
            public boolean walled(Player p) {
                return of(p).walled;
            }
        };
        return guard.second(all.stream().map(w -> w.player).toList(), where, p -> {
            out.add(p.getName());
            for (Who w : all) {
                if (w.id.equals(p.getUniqueId())) {
                    w.in = false;
                }
            }
        });
    }

    /** Both permissions, or out: whichever is missing, however they got in, and as soon as one is taken away. */
    @Test
    void nobodyWithoutBothPermissionsStaysIn() {
        for (Set<String> some : List.of(Set.<String>of(), Set.of(PARLOR), Set.of(CHANCE))) {
            child.has.clear();
            child.has.addAll(some);
            child.in = true; // a teleport, a way back after a restart: it doesn't matter
            out.clear();
            assertEquals(List.of(), second(), "not counted as in there, so no game of chance opens: " + some);
            assertEquals(List.of("Child"), out, "put out: " + some);
            assertFalse(child.in);
            out.clear();
            second();
            assertEquals(List.of(), out, "once");
        }
        dad.in = true;
        assertEquals(List.of(dad.id), second());
        assertEquals(List.of(), out, "a player with both is left alone");
        dad.has.remove(CHANCE); // taken away while he plays
        assertEquals(List.of(), second());
        assertEquals(List.of("Dad"), out);
        assertTrue(board.tagShows("Dad"), "and his name tag is back");
    }

    /** An owner-built room's Parlor is only a spot: nobody is moved there, but nobody without both counts as in it. */
    @Test
    void anOwnersOwnRoomPutsNobodyOut() {
        child.has.clear();
        child.in = true;
        child.walled = false;
        assertEquals(List.of(), second());
        assertEquals(List.of(), out);
    }

    /** In there: no name tag, no glow. Out again: back on the team they came from. */
    @Test
    void nameTagsAndTheGlowingDrinkEndAtTheDoor() {
        push.on(dad.id, "Dad");
        dad.in = true;
        dad.glows = true;
        second();
        assertFalse(board.tagShows("Dad"), "no name tag through the floor");
        assertFalse(dad.glows, "nor an outline");
        assertTrue(guard.holds(dad.id));
        assertEquals(Set.of("Dad"), offBar, "nor a dot on the locator bar of whoever is under him");
        dad.in = false;
        second();
        assertEquals(Set.of(), offBar, "on it again downstairs");
        assertEquals(NoPush.TEAM, board.teamOf("Dad"), "back downstairs: the Clubhouse's team again");
        // leaving the Clubhouse from in there: the name-tag team first, then the no-push team (Clubhouse.gone)
        board.teams.add("family");
        board.add("family", "Child");
        push.on(child.id, "Child");
        child.in = true;
        second();
        guard.left(child.id);
        push.off(child.id, "Child");
        assertEquals("family", board.teamOf("Child"), "their own team back");
        // the Clubhouse stops with somebody in there
        dad.in = true;
        second();
        guard.stop();
        assertEquals(Set.of(), offBar);
        push.off(dad.id, "Dad");
        assertNull(board.teamOf("Dad"));
    }

    /** Hide and Seek's team hides name tags too: whoever is on it stays on it, and it is never put back by this one. */
    @Test
    void hideAndSeeksTeamIsLeftAlone() {
        HideTags hide = new HideTags(() -> board);
        push.on(dad.id, "Dad");
        hide.on("Dad");
        dad.in = true;
        second();
        assertEquals(HideTags.TEAM, board.teamOf("Dad"));
        assertFalse(guard.holds(dad.id));
        hide.off("Dad", team -> true); // the round is over
        second();
        assertFalse(board.tagShows("Dad"), "now the Parlor's");
        dad.in = false;
        second();
        assertEquals(NoPush.TEAM, board.teamOf("Dad"));
    }

    @Test
    void aCrashsLeftoversComeOffAtTheStart() {
        board.ensureHidden(ParlorGuard.TEAM);
        board.add(ParlorGuard.TEAM, "Dad");
        board.add(HideTags.TEAM, "Child");
        assertEquals(1, guard.start());
        assertNull(board.teamOf("Dad"));
        assertEquals(HideTags.TEAM, board.teamOf("Child"), "the other team is its own game's");
    }

    /** While somebody is in there, a map outside shows no player; nobody is left like that, whichever way it ends. */
    @Test
    void theOthersMapsShowNoPlayersWhileSomebodyIsInThere() {
        Set<UUID> without = new HashSet<>();
        ParlorGuard g = new ParlorGuard(new HideTags(() -> board, ParlorGuard.TEAM), push::isOn, p -> { }, id -> { },
                new ParlorGuard.Others() {
                    @Override
                    public void noPlayers(Player p) {
                        without.add(p.getUniqueId());
                    }

                    @Override
                    public void back(UUID id) {
                        without.remove(id);
                    }
                });
        ParlorGuard.Where where = new ParlorGuard.Where() {
            @Override
            public boolean in(Player p) {
                return p.getUniqueId().equals(dad.id) ? dad.in : child.in;
            }

            @Override
            public boolean walled(Player p) {
                return true;
            }
        };
        List<Player> both = List.of(dad.player, child.player);
        g.second(both, where, p -> { });
        assertEquals(Set.of(), without, "nobody in there: every map as it is");
        dad.in = true;
        g.second(both, where, p -> { });
        assertEquals(Set.of(child.id), without);
        child.in = true;
        g.second(both, where, p -> { });
        assertEquals(Set.of(), without, "both in there: nobody outside to see it");
        child.in = false;
        g.second(both, where, p -> { });
        g.second(List.of(dad.player), where, p -> { });
        assertEquals(Set.of(), without, "another world: her map is her own again");
        g.second(both, where, p -> { });
        dad.in = false;
        g.second(both, where, p -> { });
        assertEquals(Set.of(), without, "he came out");
        dad.in = true;
        g.second(both, where, p -> { });
        assertEquals(Set.of(child.id), without);
        g.stop();
        assertEquals(Set.of(), without, "the Clubhouse stopped");
    }

    /** All of the room HCM built counts as in there, also when the owner moved its arrival spot to a corner. */
    @Test
    void theWholeRoomIsInThere() throws IOException {
        String s = Files.readString(MAIN.resolve("clubhouse/ParlorGuard.java"));
        assertTrue(s.contains("return walled(p) || room.inParlor("));
    }

    /** The admins read once, ever, about each player who can open the Parlor and is no admin, with the way to lock them out. */
    @Test
    void theAdminsReadOnceWhoCanOpenIt() {
        Set<UUID> told = new HashSet<>();
        List<String> read = new ArrayList<>();
        java.util.function.Supplier<List<String>> look = () -> ParlorKeys.tell(List.of(dad.player, child.player),
                told::contains, told::add, (a, line) -> read.add(a.getName() + ": " + line));
        assertTrue(ParlorKeys.TOLD.startsWith(com.dierks.homecraft.storage.GenMetaDao.PREFIX), "a key the store takes");
        assertEquals(List.of(), look.get(), "no admin is on: it waits");
        assertEquals(Set.of(), told);
        dad.has.add(ParlorKeys.ADMIN);
        assertEquals(List.of("Child"), look.get());
        assertEquals(1, read.size());
        assertTrue(read.get(0).startsWith("Dad: ") && read.get(0).contains("/lp user Child permission set hcm.clubhouse.parlor"
                + " false"), read.toString());
        assertEquals(List.of(), look.get(), "once");
        told.clear();
        child.has.remove(PARLOR);
        assertEquals(List.of(), look.get(), "locked out already: nothing to say");
    }

    // ---- nothing in there is heard or seen outside -------------------------------------------------------------------

    private static final Path MAIN = Path.of("src/main/java/com/dierks/homecraft/games");

    /**
     * A world's own sound is heard sixteen blocks round, through every floor. So the games of chance never make one: a
     * sound there goes to one player, or to those in the Parlor ({@code GamesService#parlorSound}). The race tables and
     * the NPC regulars, which are upstairs and downstairs, make theirs in one place that asks where they are.
     */
    @Test
    void nothingInTheParlorIsHeardOutside() throws IOException {
        Pattern world = Pattern.compile("(\\w+|\\))\\.playSound\\(");
        List<String> loud = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN.resolve("chance"))) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                Matcher m = world.matcher(Files.readString(f));
                while (m.find()) {
                    if (!Set.of("p", "player").contains(m.group(1))) {
                        loud.add(f.getFileName() + ": " + m.group());
                    }
                }
            }
        }
        assertEquals(List.of(), loud, "a sound the world hears");
        for (String name : List.of("RaceShow.java", "ClubRegulars.java")) {
            String s = Files.readString(MAIN.resolve("clubhouse").resolve(name));
            assertEquals(1, s.split("w\\.playSound\\(", -1).length - 1, name + ": one, behind the question");
            assertEquals(1, s.split("w\\.spawnParticle\\(", -1).length - 1, name);
            assertTrue(s.contains("parlorSound("), name);
        }
        String fuse = Files.readString(MAIN.resolve("chance/fuse/FuseShow.java"));
        assertTrue(fuse.contains("setVisibleByDefault(false)"), "its head's glowing outline shows through floors");
    }
}
