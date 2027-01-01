package com.dierks.homecraft.games.clubhouse;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Name, dot and map go for a round and come back once the last game lets go, whatever TAB, a map or a player does meanwhile. */
class VeilTest {

    private static final UUID DAD = UUID.nameUUIDFromBytes("Dad".getBytes());
    private static final UUID KID = UUID.nameUUIDFromBytes("Kid".getBytes());

    private static Player player(UUID id, String name) {
        return (Player) Proxy.newProxyInstance(VeilTest.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, m, a) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName", "toString" -> name;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private final Player dad = player(DAD, "Dad");
    private final Player kid = player(KID, "Kid");

    private static final class Board implements HideTags.Board {
        final Map<String, String> teamOf = new HashMap<>();
        final Set<String> teams = new HashSet<>();

        @Override
        public String teamOf(String entry) {
            return teamOf.get(entry);
        }

        @Override
        public void ensureHidden(String team) {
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
    }

    /** A TAB: what its API hides, whom it knows, and whether it answers. */
    private static final class Tab implements Veil.Tab {
        final Set<UUID> hidden = new HashSet<>();
        boolean knows = true;
        boolean works = true;
        int asked;

        @Override
        public Boolean hidden(UUID id) {
            return knows ? hidden.contains(id) : null;
        }

        @Override
        public boolean hide(UUID id) {
            asked++;
            return knows && works && (hidden.add(id) || true);
        }

        @Override
        public boolean show(UUID id) {
            return works && (hidden.remove(id) || true);
        }
    }

    /** The maps: where each is, and what it was told, in order. */
    private static final class Charts implements Veil.Charts {
        final Map<UUID, Object> place = new HashMap<>(Map.of(DAD, "house", KID, "house"));
        final List<String> said = new ArrayList<>();

        @Override
        public Object place(UUID id) {
            return place.get(id);
        }

        @Override
        public void say(UUID id, Veil.Maps how) {
            said.add((id.equals(DAD) ? "Dad " : "Kid ") + (how == null ? "ON" : how.name()));
        }

        List<String> heard() {
            List<String> out = List.copyOf(said);
            said.clear();
            return out;
        }
    }

    private final Board board = new Board();
    private final Tab tab = new Tab();
    private final Charts charts = new Charts();
    private final Set<String> offBar = new HashSet<>();
    private long now;
    private final Veil.Book book = new Veil.Book(tab, charts, () -> now);
    private final Veil round = veil(HideTags.TEAM, "hiding");
    private final Veil outside = veil(Veil.OUTSIDE, "outside");

    private Veil veil(String team, String why) {
        return new Veil(new HideTags(() -> board, team), why, book, new Veil.Skin() {
            @Override
            public Player online(UUID id) {
                return id.equals(DAD) ? dad : kid;
            }

            @Override
            public void unseen(Player p, String why) {
                offBar.add(p.getName() + " " + why);
            }

            @Override
            public void seen(Player p, String why) {
                offBar.remove(p.getName() + " " + why);
            }
        });
    }

    private void nothingLeft() {
        assertEquals(Set.of(), tab.hidden);
        assertEquals(Set.of(), offBar);
        assertEquals(Set.of(), board.entries(HideTags.TEAM));
        assertEquals(Set.of(), board.entries(Veil.OUTSIDE));
        assertFalse(round.hides(DAD) || outside.hides(DAD));
    }

    @Test
    void hiddenInEveryWayAndAllOfItBack() {
        board.teams.add("family");
        board.add("family", "Dad");
        round.hide(dad);
        round.hide(dad); // as often as you like
        assertEquals(HideTags.TEAM, board.teamOf("Dad"));
        assertEquals(Set.of(DAD), tab.hidden);
        assertEquals(Set.of("Dad hiding"), offBar);
        assertEquals(1, tab.asked);
        round.show(DAD, dad, team -> true);
        assertEquals("family", board.teamOf("Dad"));
        nothingLeft();
        round.show(DAD, dad, team -> true);
        assertEquals("family", board.teamOf("Dad"), "twice is once");
    }

    @Test
    void shownAgainOnlyWhenTheLastGameLetsGo() {
        round.hide(dad);
        outside.hide(dad);
        round.show(DAD, dad, null);
        assertEquals(Set.of(DAD), tab.hidden, "the other one hides him still");
        assertEquals(Set.of("Dad outside"), offBar);
        outside.show(DAD, dad, null);
        nothingLeft();
        assertEquals(null, board.teamOf("Dad"), "and never back on a team that hides names");
    }

    @Test
    void aTagAnotherPluginHidesStaysHidden() {
        tab.hidden.add(DAD);
        round.hide(dad);
        round.second();
        round.show(DAD, dad, null);
        assertEquals(Set.of(DAD), tab.hidden);
        // but if that one lets go (or TAB forgets it) in the middle, it was ours from there on
        round.hide(dad);
        tab.hidden.clear();
        round.second();
        assertEquals(Set.of(DAD), tab.hidden);
        round.show(DAD, dad, null);
        nothingLeft();
    }

    @Test
    void whateverTabForgetsOrCantDoIsAskedAgain() {
        tab.knows = false;
        round.hide(dad); // just joined
        tab.knows = true;
        round.second();
        assertEquals(Set.of(DAD), tab.hidden);
        tab.hidden.clear(); // /tab reload
        round.second();
        assertEquals(Set.of(DAD), tab.hidden);
        tab.works = false;
        round.show(DAD, dad, null);
        round.second();
        assertEquals(Set.of(DAD), tab.hidden, "it can't just now");
        tab.works = true;
        outside.second(); // any game's second
        assertEquals(Set.of(), tab.hidden, "nobody stays nameless");
        // the same, and hidden anew before it could
        round.hide(dad);
        tab.works = false;
        round.show(DAD, dad, null);
        round.hide(dad);
        tab.works = true;
        round.second();
        assertEquals(Set.of(DAD), tab.hidden);
        round.show(DAD, dad, null);
        nothingLeft();
    }

    @Test
    void somebodyWhoIsGoneOrTheGameStoppingLeavesNothing() {
        round.hide(dad);
        round.maps(dad, Veil.Maps.OFF);
        charts.place.remove(DAD);
        round.show(DAD, null, null); // lost connection
        round.mapsBack(DAD);
        assertEquals(null, board.teamOf("Dad"));
        assertEquals(Set.of(), tab.hidden);
        assertEquals(List.of("Dad OFF"), charts.heard(), "nobody there to tell");
        charts.place.put(DAD, "house, again");
        now += 60_000;
        round.second();
        assertEquals(List.of(), charts.heard(), "nothing waits for him");
        offBar.clear(); // (it was never saved with him)
        round.hide(kid);
        round.maps(kid, Veil.Maps.OFF);
        outside.maps(kid, Veil.Maps.NO_PLAYERS);
        round.stop();
        assertEquals(List.of("Kid OFF", "Kid NO_PLAYERS"), charts.heard(), "the other game's wish holds");
        outside.stop();
        assertEquals(List.of("Kid ON"), charts.heard());
        nothingLeft();
    }

    @Test
    void aCrashsTeamIsEmptiedAtTheStart() {
        board.ensureHidden(HideTags.TEAM);
        board.add(HideTags.TEAM, "Dad");
        assertEquals(1, round.start());
        nothingLeft();
    }

    @Test
    void theStrongerWishWinsAndBothEnd() {
        outside.maps(dad, Veil.Maps.NO_PLAYERS);
        round.maps(dad, Veil.Maps.OFF);
        outside.maps(dad, Veil.Maps.NO_PLAYERS);
        assertEquals(List.of("Dad NO_PLAYERS", "Dad OFF"), charts.heard(), "said when it changes, not every time");
        round.mapsBack(DAD);
        outside.mapsBack(DAD);
        round.mapsBack(DAD);
        assertEquals(List.of("Dad NO_PLAYERS", "Dad ON"), charts.heard());
    }

    /** JourneyMap forgets with a new world, some moments after it: it is told again at once, twice soon, then now and then. */
    @Test
    void aMapIsToldAgain() {
        round.maps(dad, Veil.Maps.OFF);
        List<Long> at = new ArrayList<>();
        charts.heard();
        for (now = 0; now <= 40_000; now += 1_000) {
            round.second();
            outside.second(); // two games' seconds are no reason to say it twice
            charts.heard().forEach(s -> at.add(now));
        }
        assertEquals(List.of(2_000L, 5_000L, 20_000L, 35_000L), at);
        at.clear();
        charts.place.put(DAD, "meadow");
        long moved = now;
        for (; now <= moved + 6_000; now += 1_000) {
            round.second();
            charts.heard().forEach(s -> at.add(now - moved));
        }
        assertEquals(List.of(0L, 2_000L, 5_000L), at, "another world: from the start");
        round.worldChanged(DAD);
        round.worldChanged(KID);
        assertEquals(List.of("Dad OFF"), charts.heard(), "or when told of it; nobody else's map");
        charts.place.remove(DAD); // a map that isn't there yet
        round.worldChanged(DAD);
        assertEquals(List.of(), charts.heard());
        charts.place.put(DAD, "meadow");
        round.second();
        assertEquals(List.of("Dad OFF"), charts.heard());
        round.mapsBack(DAD);
        assertEquals(List.of("Dad ON"), charts.heard());
        assertTrue(!round.hides(DAD));
    }
}
