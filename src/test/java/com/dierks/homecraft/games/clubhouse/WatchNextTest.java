package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.GamesBench;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.group.GroupBench;
import com.dierks.homecraft.games.group.GroupCatalog;
import com.dierks.homecraft.games.group.GroupSettings;
import com.dierks.homecraft.games.group.PlayTogether;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Watch on a race's own screen before it starts (0.67.0), over the real Clubhouse and the group's real Go: the race it
 * was tapped for leaves them out, whoever they are, and the one after it doesn't.
 */
class WatchNextTest {

    private static final GroupCatalog.Entry LOOP = new GroupCatalog.Entry(GroupCatalog.Kind.RACE, GroupCatalog.TRIALS,
            "loop", "The Loop", "LIME_WOOL", 1, 8, null);
    private static final GroupCatalog.Entry RIVER = new GroupCatalog.Entry(GroupCatalog.Kind.RACE, GroupCatalog.TRIALS,
            "river", "River Run", "YELLOW_WOOL", 1, 8, null);

    private GamesBench bench;
    private GamesService games;
    private Clubhouse club;
    private PlayTogether together;
    private GroupBench play;
    private Player dad;
    private Player sam;

    @BeforeEach
    void setUp() {
        bench = new GamesBench(GamesBench.at(2026, 12, 22, 17, 0), List.of(Clubhouse.SPEC, PlayTogether.SPEC),
                "clubhouse", ClubhouseSettings.defaults(), "group", GroupSettings.defaults());
        games = bench.games();
        club = (Clubhouse) games.game("clubhouse");
        Map<UUID, Player> online = new HashMap<>();
        club.watch(new WatchLive(club, new WatchVisibility(new WatchVisibilityTest.Viewers()), online::get));
        ClubhouseRoom room = new ClubhouseRoom(new ClubhouseRoomTest.Host(), ClubhouseSettings.defaults());
        room.start();
        room.here(new ClubhouseRoom.Place("games", 100.5, 70, -20.5, 90f));
        club.room(room);
        together = (PlayTogether) games.game("group");
        play = new GroupBench(together, List.of(LOOP, RIVER));
        dad = bench.player("Dad");
        sam = bench.player("Sam");
        for (Player p : List.of(dad, sam)) {
            together.onJoin(p);
            club.admit(p.getUniqueId(), p.getName(), ClubVisits.Kind.PARTY, false);
        }
        assertTrue(together.ask(dad, sam));
        together.answer(sam, true);
    }

    @AfterEach
    void tearDown() throws Exception {
        bench.close();
    }

    /** Dad picks {@code e}, the countdown runs out, and it starts; it is over by the end. */
    private void raced(GroupCatalog.Entry e, boolean dadWatches, boolean samWatches) {
        int before = play.starts.size();
        together.setPick(dad.getUniqueId(), e.pick());
        together.go(dad);
        bench.move(6_000);
        play.tick();
        assertEquals(before + 1, play.starts.size(), "it started");
        assertEquals(dadWatches, club.spectator(dad.getUniqueId()), "whether Dad is kept off the grid");
        assertEquals(samWatches, club.spectator(sam.getUniqueId()), "whether Sam is kept off the grid");
        play.on.clear();
        bench.move(7_000);
        for (int i = 0; i < 3; i++) {
            play.tick();
        }
    }

    @Test
    void aFriendWatchesTheRaceTheyTappedItForAndIsInTheNext() {
        Clubhouse.watchNext(games, sam, "loop", "The Loop");
        assertTrue(bench.heard(sam.getUniqueId()).contains("You'll watch The Loop from the Clubhouse"),
                bench.heard(sam.getUniqueId()));
        assertTrue(Clubhouse.watchesNext(games, sam.getUniqueId(), "loop"), "the race's screen shows it");
        raced(LOOP, false, true);
        assertFalse(Clubhouse.watchesNext(games, sam.getUniqueId(), "loop"));
        raced(LOOP, false, false);
    }

    @Test
    void theLeaderCanWatchTheOthersRaceToo() {
        Clubhouse.watchNext(games, dad, "loop", "The Loop");
        raced(LOOP, true, false);
        raced(RIVER, false, false);
    }

    @Test
    void aSecondTapTakesItBackAndAnotherCourseIsAnotherRace() {
        Clubhouse.watchNext(games, sam, "loop", "The Loop");
        Clubhouse.watchNext(games, sam, "loop", "The Loop");
        assertFalse(club.spectator(sam.getUniqueId()), "one slip never costs a race");
        raced(LOOP, false, false);
        Clubhouse.watchNext(games, sam, "loop", "The Loop");
        raced(RIVER, false, false);
    }

    @Test
    void aWatchFromARaceThatIsOverNeverKeepsAnyoneOutOfTheNext() {
        club.visits().spectator(sam.getUniqueId(), true);
        raced(LOOP, false, false);
    }
}
