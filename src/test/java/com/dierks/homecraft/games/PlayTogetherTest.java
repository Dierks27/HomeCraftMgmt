package com.dierks.homecraft.games;

import com.dierks.homecraft.games.GamesKit.Fake;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.group.GroupSettings;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.world.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Playing together over the real framework (0.67.0): its game in the catalog, its settings, who follows whom kept
 * across a restart, and what a player is TOLD at every step, above all every refusal: none of them is silent.
 */
class PlayTogetherTest {

    private Host host;
    private GamesService games;
    private PlayTogether together;

    @BeforeEach
    void setUp() {
        host = new Host(GamesKit.at(2026, 12, 22, 17, 0));
        host.parlorKept = new HashMap<>();
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, 60), "group", GroupSettings.defaults());
        games = GamesKit.service(host, List.of(PlayTogether.SPEC));
        together = (PlayTogether) games.game("group");
    }

    @AfterEach
    void tearDown() throws Exception {
        host.connection.close();
    }

    private Fake join(String name) {
        Fake f = new Fake(name);
        host.online.put(f.id, f.player);
        together.onJoin(f.player);
        return f;
    }

    private void quit(Fake f) {
        together.onQuit(f.player);
        host.online.remove(f.id);
    }

    @Test
    void itIsAGameOfItsOwnWithItsSettingsAndNoTokens() {
        assertEquals("group", PlayTogether.SPEC.id());
        assertEquals(GroupSettings.KEYS, PlayTogether.SPEC.keys());
        assertNotNull(PlayTogether.of(games), "on as shipped");
        assertFalse(together.featurable(), "never today's pick");
        assertEquals(List.of("together", "play_together"), together.aliases(), "/hcm play together finds it");
        assertSame(together, games.game("together"));
        GroupSettings d = GroupSettings.defaults();
        assertTrue(d.enabled());
        assertEquals(8, d.maxPlayers(), "the size the old parties had");
        assertEquals(5, d.goSeconds(), "about five seconds of Not this one");
        assertEquals(20, d.raceMinutes());
        assertEquals(20, d.dropWaitSeconds());
    }

    private static void assertSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertSame(a, b);
    }

    @Test
    void aFamilyIsAGroupAsSoonAsBothAreOnlineAndIsToldSo() {
        Fake dad = join("Dad");
        Fake lilah = join("Lilah");
        assertNull(together.group(dad.id), "two players online are not a group by themselves");
        assertNull(together.follow(lilah.id, dad.id), "an admin sets it up once");
        Groups.Group g = together.group(lilah.id);
        assertNotNull(g, "both online: a group at once");
        assertEquals(dad.id, g.leader(), "led by Dad");
        assertTrue(dad.heard().contains("You and Lilah are a group now"), dad.heard());
        assertTrue(lilah.heard().contains("You and Dad are a group now"), lilah.heard());
        assertTrue(lilah.heard().contains("Dad picks the games; you go along"), lilah.heard());
        assertNull(together.groups().askFor(lilah.id), "she was asked nothing");
    }

    @Test
    void whoFollowsWhomIsKeptAcrossARestartAndGroupsAreNot() {
        Fake dad = join("Dad");
        Fake lilah = join("Lilah");
        together.follow(lilah.id, dad.id);
        assertNotNull(together.group(dad.id));

        GamesService again = GamesKit.service(host, List.of(PlayTogether.SPEC)); // a restart, or the game built anew
        PlayTogether fresh = (PlayTogether) again.game("group");
        assertNull(fresh.group(dad.id), "no group is left behind by a restart");
        fresh.onJoin(dad.player);
        assertNull(fresh.group(dad.id), "before the links are read, nothing");
        // start() reads them (it also arms the tick, which needs a server): read the same way here
        fresh.family().decode(host.parlorKept.get("gen.group.family"));
        assertEquals(dad.id, fresh.family().followed(lilah.id), "the link was saved and is read back");
        fresh.onJoin(lilah.player);
        assertNotNull(fresh.group(lilah.id), "and they are a group again by themselves");
    }

    @Test
    void aFriendIsAskedOnceAnswersOnceAndEveryoneIsTold() {
        Fake dad = join("Dad");
        Fake sam = join("Sam");
        assertTrue(together.ask(dad.player, sam.player));
        assertTrue(dad.heard().contains("Asked Sam to play together"), dad.heard());
        assertTrue(sam.heard().contains("Dad asks: play together?"), sam.heard());
        assertNull(together.group(dad.id), "asking makes no group");
        assertEquals(Groups.Why.ASKED, together.whyNot(dad.player, sam.player), "the Ask screen shows it waiting");
        together.answer(sam.player, true);
        assertEquals(List.of(dad.id, sam.id), together.group(sam.id).members());
        assertTrue(sam.heard().contains("You and Dad are a group now"), sam.heard());

        together.leave(sam.player);
        assertTrue(sam.heard().contains("You left the group."), sam.heard());
        assertTrue(dad.heard().contains("Your group has ended."), dad.heard());
        assertNull(together.group(dad.id), "Dad hosts nothing");
        assertNull(together.whyNot(dad.player, sam.player), "and Sam can be asked again at once: no cooldown");
    }

    @Test
    void everyRefusalSaysWhy() {
        Fake dad = join("Dad");
        Fake sam = join("Sam");
        Fake cal = join("Cal");

        together.leave(dad.player);
        assertTrue(dad.heard().contains("You're not in a group."), dad.heard());
        together.answer(dad.player, true);
        assertTrue(dad.heard().contains("Nobody is asking you right now."), dad.heard());
        together.go(dad.player);
        assertTrue(dad.heard().contains("Pick a game first."), dad.heard());
        together.notThisOne(dad.player);
        assertTrue(dad.heard().contains("There's no game starting for you to sit out."), dad.heard());
        together.end(dad.player);
        assertTrue(dad.heard().contains("No game is going right now."), dad.heard());
        together.acceptSuggestion(dad.player);
        assertTrue(dad.heard().contains("Nobody is asking for a game right now."), dad.heard());

        // asks switched off: the asker is told, in the person's name
        games.invites().setAllFriendGames(sam.id, false);
        assertEquals(Groups.Why.ASKS_OFF, together.whyNot(dad.player, sam.player));
        assertFalse(together.ask(dad.player, sam.player));
        assertTrue(dad.heard().contains("Sam: has asks switched off."), dad.heard());
        games.invites().setAllFriendGames(sam.id, true);
        assertNull(together.whyNot(dad.player, sam.player), "on again: askable again");

        // someone who may not play the games
        cal.denied.add(PlayGate.PERMISSION_PLAY);
        assertFalse(together.ask(dad.player, cal.player));
        assertTrue(dad.heard().contains("Cal: can't play games."), dad.heard());

        // a member taps Go: only the leader may, and it says who that is
        together.ask(dad.player, sam.player);
        together.answer(sam.player, true);
        together.setPick(dad.id, new Groups.Pick("RACE", "trials", "loop", "The Loop"));
        together.go(sam.player);
        assertTrue(sam.heard().contains("Only Dad (your group's leader) can tap Go."), sam.heard());
        together.end(sam.player);
        assertTrue(sam.heard().contains("No game is going right now."), sam.heard());
        long refusals = games.refusalsTold();
        assertTrue(refusals >= 10, "each of them went through the framework's tell (the console's copy too)");
    }

    @Test
    void aFriendGetsTheCountdownAndNotThisOneAndFamilyDoesnt() {
        Fake dad = join("Dad");
        Fake lilah = join("Lilah");
        Fake sam = join("Sam");
        together.follow(lilah.id, dad.id);
        together.ask(dad.player, sam.player);
        together.answer(sam.player, true);
        Groups.Group g = together.group(dad.id);
        assertEquals(3, g.size());

        together.setPick(dad.id, new Groups.Pick("RACE", "trials", "loop", "The Loop"));
        together.go(dad.player);
        assertEquals(Groups.Stage.COUNTDOWN, g.stage());
        assertTrue(sam.heard().contains("Dad picked The Loop. You go along in 5 s."), sam.heard());
        assertFalse(lilah.heard().contains("You go along in"), "Lilah has nothing to read or tap: " + lilah.heard());
        assertTrue(dad.heard().contains("Going in 5 seconds"), dad.heard());

        together.notThisOne(sam.player);
        assertTrue(sam.heard().contains("You sit this one out. You're still in the group"), sam.heard());
        assertTrue(dad.heard().contains("Sam sits this one out."), dad.heard());
        assertEquals(List.of(dad.id, lilah.id), g.coming(), "Lilah goes where Dad goes");
        assertEquals(3, g.size(), "Sam is still in the group");
    }

    @Test
    void theLeaderLoggingOffNeverStrandsOrHidesAFollower() {
        Fake dad = join("Dad");
        Fake lilah = join("Lilah");
        Fake sam = join("Sam");
        together.follow(lilah.id, dad.id);
        together.setPick(dad.id, new Groups.Pick("RACE", "trials", "loop", "The Loop"));
        quit(dad);
        assertNull(together.group(lilah.id), "the group of two ended: she hosts nothing");
        assertTrue(lilah.heard().contains("Your group has ended."), lilah.heard());
        assertFalse(together.busy(lilah.id), "nothing is on its way for her");
        assertNull(together.whyNot(sam.player, lilah.player), "and she is hidden from nobody");
        assertNull(together.launch(lilah.id));

        host.online.put(dad.id, dad.player);
        together.onJoin(dad.player);
        assertNotNull(together.group(lilah.id), "Dad back: they are a group again, with nothing to tap");
    }

    @Test
    void aStopLeavesNothingBehind() {
        Fake dad = join("Dad");
        Fake sam = join("Sam");
        together.ask(dad.player, sam.player);
        together.answer(sam.player, true);
        Fake cal = join("Cal");
        together.ask(dad.player, cal.player);
        together.stop(); // the plugin disabling, /hcm reload with games.group off, the game failing
        assertNull(together.group(dad.id));
        assertNull(together.group(sam.id));
        assertNull(together.groups().askFor(cal.id));
        assertTrue(together.groups().all().isEmpty());
    }

    @Test
    void theScreenOpensFromTheClubhouseAndTheHubAndNothingElseDoesThere() {
        // PlayGate step 0: the Play together screen is one of the few things a Clubhouse or Hub visitor may open
        java.util.UUID who = new java.util.UUID(0, 1);
        Session club = new Session(who, Clubhouse.SPEC.id(), "clubhouse", "s", "games", Session.Phase.ACTIVE, 0);
        Session hub = new Session(who, Hub.SPEC.id(), "hub", "s", "games", Session.Phase.ACTIVE, 0);
        assertNull(PlayGate.session(club, together), "from the Clubhouse's kit");
        assertNull(PlayGate.session(hub, together), "from the Hub's kit");
        Session run = new Session(who, "trials", "loop", "s", "games", Session.Phase.ACTIVE, 0);
        assertEquals(Refusal.IN_SESSION, PlayGate.session(run, together), "mid-run it waits, with the usual line");
    }
}
