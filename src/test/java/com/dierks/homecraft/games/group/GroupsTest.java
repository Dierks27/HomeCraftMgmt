package com.dierks.homecraft.games.group;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules of playing together (0.68.0), with no server: how a group forms and ends, family following and the one
 * way it runs, asking a friend, the countdown and sitting out, a leader who goes, leaving from every state, and the
 * two promises the old parties broke: nobody is ever left in a group of one, and nobody is ever hidden from an ask.
 */
class GroupsTest {

    private static final UUID DAD = new UUID(0, 1);
    private static final UUID LILAH = new UUID(0, 2);
    private static final UUID FRIEND = new UUID(0, 3);
    private static final UUID OTHER = new UUID(0, 4);
    private static final Groups.Pick PARKOUR = new Groups.Pick("RACE", "trials", "easy", "Parkour: Easy");
    private static final Groups.Pick GOLF = new Groups.Pick("GOLF", "golf", "meadow", "Mini Golf: Meadow");

    private final Family family = new Family();
    private final Groups groups = new Groups(family);

    private void online(UUID... ids) {
        for (UUID id : ids) {
            groups.online(id);
        }
    }

    private List<Groups.Event> ask(UUID from, UUID to) {
        Groups.AskResult r = groups.ask(from, to, 0, 60_000, null, null);
        assertTrue(r.sent(), "the ask went: " + r.why());
        return r.events();
    }

    private void befriend(UUID from, UUID to) {
        ask(from, to);
        groups.answer(to, true);
    }

    private static <T> T first(List<Groups.Event> events, Class<T> type) {
        for (Groups.Event e : events) {
            if (type.isInstance(e)) {
                return type.cast(e);
            }
        }
        return null;
    }

    /** No path may ever leave a group holding one player. */
    private void noGroupOfOne() {
        for (Groups.Group g : groups.all()) {
            assertTrue(g.size() >= Groups.MIN, "a group of " + g.size() + " was left standing");
            assertTrue(g.has(g.leader()), "its leader is in it");
        }
        for (UUID id : List.of(DAD, LILAH, FRIEND, OTHER)) {
            Groups.Group g = groups.of(id);
            assertTrue(g == null || g.has(id), "of() names a group they are in");
        }
    }

    // ---- forming, and ending by itself ----------------------------------------------------------------

    @Test
    void aGroupIsMadeWhenASecondPlayerJoinsAndNeverBefore() {
        online(DAD, FRIEND);
        assertNull(groups.of(DAD), "nobody has a group of one to start with");
        List<Groups.Event> asked = ask(DAD, FRIEND);
        assertNotNull(first(asked, Groups.Asked.class), "the friend gets one prompt");
        assertNull(groups.of(DAD), "asking makes no group: an unanswered ask leaves no host of a party of one");
        List<Groups.Event> yes = groups.answer(FRIEND, true);
        Groups.Formed formed = first(yes, Groups.Formed.class);
        assertNotNull(formed, "the yes makes the group");
        assertEquals(DAD, formed.leader(), "led by the one who asked");
        assertFalse(formed.family(), "a friend was asked: not family");
        assertEquals(List.of(DAD, FRIEND), groups.of(DAD).members());
        assertSame(groups.of(DAD), groups.of(FRIEND));
        noGroupOfOne();
    }

    @Test
    void anAskThatIsDeclinedExpiredOrTakenBackLeavesNothingBehindAndCanBeSentAgainAtOnce() {
        online(DAD, FRIEND);
        ask(DAD, FRIEND);
        assertEquals(Groups.AskEnd.NO, first(groups.answer(FRIEND, false), Groups.AskOver.class).end());
        assertNull(groups.of(DAD));
        assertNull(groups.whyNot(DAD, FRIEND, null, null), "no cooldown: they can be asked again at once");

        ask(DAD, FRIEND);
        assertEquals(Groups.Why.ASKED, groups.whyNot(DAD, FRIEND, null, null), "while it waits, the screen says so");
        assertEquals(Groups.AskEnd.EXPIRED, first(groups.tick(60_000), Groups.AskOver.class).end(), "it runs out");
        assertNull(groups.whyNot(DAD, FRIEND, null, null), "and again");

        ask(DAD, FRIEND);
        assertEquals(Groups.AskEnd.CANCELLED, first(groups.cancelAsk(DAD, FRIEND), Groups.AskOver.class).end());
        assertNull(groups.askFor(FRIEND));
        assertTrue(groups.all().isEmpty(), "no group was ever made");
    }

    @Test
    void aGroupOfTwoEndsWhenOneLeavesAndNobodyIsLeftAsItsHost() {
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        List<Groups.Event> left = groups.leave(FRIEND);
        assertEquals(Groups.Leave.BUTTON, first(left, Groups.Left.class).why());
        Groups.Ended ended = first(left, Groups.Ended.class);
        assertNotNull(ended, "it ended by itself");
        assertEquals(DAD, ended.last(), "Dad is told; he hosts nothing");
        assertNull(groups.of(DAD), "nobody is the host of a leftover group of one");
        assertNull(groups.of(FRIEND));
        assertTrue(groups.all().isEmpty());
    }

    @Test
    void theHostLeavingATwoPlayerGroupEndsItTooRatherThanHandingAGuestAPartyOfOne() {
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        List<Groups.Event> left = groups.leave(DAD);
        assertNull(first(left, Groups.NewLeader.class), "the role isn't passed to a group of one");
        assertEquals(FRIEND, first(left, Groups.Ended.class).last());
        assertNull(groups.of(FRIEND), "the old bug: the guest ended up host of a party of one");
    }

    // ---- family ------------------------------------------------------------------------------------------

    @Test
    void aFollowerAndTheOneTheyFollowAreAGroupAsSoonAsBothAreOnlineWithNothingToTap() {
        family.follow(LILAH, DAD);
        assertTrue(groups.online(LILAH).isEmpty(), "alone online: nothing yet");
        Groups.Formed formed = first(groups.online(DAD), Groups.Formed.class);
        assertNotNull(formed, "Dad came online: they are a group at once");
        assertTrue(formed.family(), "made by following: nobody was asked");
        assertEquals(DAD, formed.leader(), "led by the one who is followed");
        assertNull(groups.askFor(LILAH), "no ask, no prompt, no timer");
        noGroupOfOne();
    }

    @Test
    void itWorksWhicheverOfThemComesOnlineFirst() {
        family.follow(LILAH, DAD);
        groups.online(DAD);
        Groups.Formed formed = first(groups.online(LILAH), Groups.Formed.class);
        assertNotNull(formed);
        assertEquals(DAD, formed.leader());
        assertEquals(List.of(DAD, LILAH), groups.of(LILAH).members());
    }

    @Test
    void aFollowerJoinsTheGroupTheOneTheyFollowIsAlreadyIn() {
        family.follow(LILAH, DAD);
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        Groups.Joined joined = first(groups.online(LILAH), Groups.Joined.class);
        assertNotNull(joined);
        assertTrue(joined.family());
        assertEquals(List.of(DAD, FRIEND, LILAH), groups.of(DAD).members());
    }

    @Test
    void theOneWhoIsFollowedJoinsTheirFollowersGroupAndLeadsItNeverTheOtherWayRound() {
        family.follow(LILAH, DAD);
        online(LILAH, FRIEND);
        befriend(LILAH, FRIEND); // she asked a friend while Dad was away: she leads
        assertEquals(LILAH, groups.of(LILAH).leader());
        List<Groups.Event> on = groups.online(DAD);
        assertNotNull(first(on, Groups.Joined.class), "Dad joins the group she is in: nobody loses their group");
        assertEquals(DAD, first(on, Groups.NewLeader.class).leader(), "and leads it: a follower never leads the one"
                + " they follow");
        assertEquals(3, groups.of(DAD).size());
    }

    @Test
    void followingRunsOneWayOnlyAFollowersPickIsASuggestionTheLeaderAnswers() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH);
        assertFalse(groups.pick(LILAH, PARKOUR), "her tap picks nothing for the group");
        assertTrue(groups.suggest(LILAH, PARKOUR, 0), "it asks Dad instead");
        Groups.Group g = groups.of(DAD);
        assertNull(g.pick(), "nothing is picked");
        assertEquals(Groups.Stage.IDLE, g.stage(), "and Dad goes nowhere until he taps");
        List<Groups.Event> out = new ArrayList<>();
        assertNull(groups.go(LILAH, 0, 5_000, out), "she can't tap Go either");
        assertTrue(out.isEmpty());

        Groups.Suggestion s = groups.takeSuggestion(DAD);
        assertEquals(LILAH, s.from());
        assertTrue(groups.pick(DAD, s.pick()), "Dad's one tap picks it");
        assertEquals(List.of(), groups.go(DAD, 0, 5_000, out), "and they go: nobody to count down for");
        assertNotNull(first(out, Groups.Gather.class), "at once");
    }

    @Test
    void aFollowerGoesAlongAtOnceWithNoCountdownAndFriendsGetOne() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH);
        groups.pick(DAD, PARKOUR);
        List<Groups.Event> out = new ArrayList<>();
        assertEquals(List.of(), groups.go(DAD, 1_000, 5_000, out), "family only: no countdown at all");
        assertEquals(Groups.Stage.GATHERING, groups.of(DAD).stage());
        assertEquals(List.of(DAD, LILAH), groups.of(DAD).coming());
        groups.over(groups.of(DAD).id(), true);

        online(FRIEND);
        befriend(DAD, FRIEND);
        groups.pick(DAD, GOLF);
        out.clear();
        assertEquals(List.of(FRIEND), groups.go(DAD, 10_000, 5_000, out), "only the friend sees the countdown");
        assertTrue(out.isEmpty(), "nobody is gathered yet");
        assertEquals(Groups.Stage.COUNTDOWN, groups.of(DAD).stage());
        assertFalse(groups.notThisOne(LILAH), "a follower has no countdown to answer: she goes where Dad goes");
        assertTrue(groups.tick(14_999).isEmpty(), "not yet");
        assertNotNull(first(groups.tick(15_000), Groups.Gather.class), "5 seconds on: everyone goes");
        assertEquals(List.of(DAD, LILAH, FRIEND), groups.of(DAD).coming(), "the friend did nothing: they go along");
    }

    @Test
    void aFriendWhoTapsNotThisOneSitsOutStaysInTheGroupAndIsBackForTheNextGame() {
        family.follow(LILAH, FRIEND); // a friend's own little one, to see that she sits with them
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        online(LILAH);
        Groups.Group g = groups.of(DAD);
        assertEquals(3, g.size());
        groups.pick(DAD, PARKOUR);
        List<Groups.Event> out = new ArrayList<>();
        assertEquals(List.of(FRIEND), groups.go(DAD, 0, 5_000, out));
        assertTrue(groups.notThisOne(FRIEND));
        assertTrue(g.sitting(FRIEND));
        assertTrue(g.sitting(LILAH), "whoever follows them sits out with them");
        groups.tick(5_000);
        assertEquals(List.of(DAD), g.coming(), "only Dad goes");
        assertEquals(3, g.size(), "they are still in the group");
        groups.playing(g.id());
        groups.over(g.id(), true);
        assertEquals(PARKOUR, g.last(), "Play again knows the game");
        assertFalse(g.sitting(FRIEND), "and they are in the next game again");
        groups.pick(DAD, GOLF);
        assertEquals(List.of(FRIEND), groups.go(DAD, 10_000, 5_000, out));
        groups.tick(15_000);
        assertEquals(List.of(DAD, FRIEND, LILAH), g.coming(), "brought back for the next one");
    }

    @Test
    void theLeaderMayNotSitOutAndNothingStartsWithoutAPick() {
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        List<Groups.Event> out = new ArrayList<>();
        assertNull(groups.go(DAD, 0, 5_000, out), "nothing picked: nothing to go to");
        groups.pick(DAD, PARKOUR);
        groups.go(DAD, 0, 5_000, out);
        assertFalse(groups.notThisOne(DAD), "the leader chose it");
        assertFalse(groups.pick(DAD, GOLF), "and can't pick another while this one is on its way");
        assertNull(groups.go(DAD, 0, 5_000, out), "nor go twice");
    }

    @Test
    void theOneTheyFollowCanAlwaysFetchAFollowerWithNoPrompt() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH);
        groups.leave(LILAH); // she tapped the red button: nobody is ever trapped
        assertNull(groups.of(LILAH));
        assertNull(groups.of(DAD), "and Dad hosts nothing");
        Groups.AskResult r = groups.ask(DAD, LILAH, 0, 60_000, id -> true, null);
        assertTrue(r.sent(), "asks switched off never keeps a child from the one she follows");
        assertNotNull(first(r.events(), Groups.Formed.class), "she is back at once");
        assertNull(groups.askFor(LILAH), "with no prompt to answer");
        // the other way round is an ordinary ask: the grown-up taps
        groups.leave(LILAH);
        Groups.AskResult up = groups.ask(LILAH, DAD, 0, 60_000, null, null);
        assertNotNull(first(up.events(), Groups.Asked.class), "her ask is one Dad answers");
        assertNull(groups.of(DAD), "it never pulls him in");
    }

    @Test
    void aFollowerWhoAsksTheOneSheFollowsNeverLeadsThem() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH, FRIEND, OTHER);
        groups.leave(DAD); // the two of them, each on their own
        ask(LILAH, DAD);
        List<Groups.Event> yes = groups.answer(DAD, true);
        assertEquals(Groups.AskEnd.YES, first(yes, Groups.AskOver.class).end());
        assertEquals(DAD, first(yes, Groups.Formed.class).leader(), "her ask, his group");
        assertEquals(DAD, groups.of(LILAH).leader());
        assertTrue(groups.pick(DAD, PARKOUR), "his tap picks");
        assertFalse(groups.pick(LILAH, PARKOUR), "hers asks him, as ever");

        // he is in a group with a friend: she comes into it, and he isn't taken out of it
        groups.leave(DAD);
        befriend(FRIEND, DAD);
        ask(LILAH, DAD);
        groups.answer(DAD, true);
        assertEquals(List.of(FRIEND, DAD, LILAH), groups.of(DAD).members());
        noGroupOfOne();
    }

    @Test
    void theLeadGoesUpToTheOneFollowedWhoeverAskedThem() {
        family.follow(LILAH, DAD);
        online(LILAH, FRIEND, DAD, OTHER);
        groups.leave(DAD);
        befriend(LILAH, FRIEND); // she leads a friend
        assertEquals(LILAH, groups.of(FRIEND).leader());
        ask(LILAH, DAD);
        List<Groups.Event> yes = groups.answer(DAD, true);
        assertEquals(DAD, first(yes, Groups.NewLeader.class).leader(), "asked by her into her own group: his now");
        assertEquals(List.of(DAD, LILAH, FRIEND), groups.of(DAD).members(), "and nobody lost it");

        groups.leave(DAD);
        groups.leave(DAD);
        assertNull(groups.of(LILAH));
        befriend(LILAH, OTHER);
        ask(OTHER, DAD); // her friend asks him in
        assertEquals(DAD, first(groups.answer(DAD, true), Groups.NewLeader.class).leader());
        noGroupOfOne();
    }

    @Test
    void linkingTwoWhoAreAGroupAlreadyPutsTheLeadRight() {
        online(DAD, LILAH);
        befriend(LILAH, DAD); // before any link: she asked, so she leads
        assertEquals(LILAH, groups.of(DAD).leader());
        family.follow(LILAH, DAD);
        List<Groups.Event> out = groups.linked(LILAH, DAD);
        assertEquals(DAD, first(out, Groups.NewLeader.class).leader());
        assertEquals(DAD, groups.of(LILAH).leader());
        assertTrue(groups.linked(LILAH, DAD).isEmpty(), "right already: nothing to say");
    }

    @Test
    void aGoOfHersOnItsWayIsCalledOffWhenTheLeadGoesToTheOneSheFollows() {
        family.follow(LILAH, DAD);
        online(LILAH, FRIEND);
        befriend(LILAH, FRIEND);
        groups.pick(LILAH, PARKOUR);
        groups.go(LILAH, 0, 5_000, new ArrayList<>());
        List<Groups.Event> on = groups.online(DAD);
        assertNotNull(first(on, Groups.LaunchOff.class), "he chose no game, and would have been left out of it");
        Groups.Group g = groups.of(DAD);
        assertEquals(Groups.Stage.IDLE, g.stage());
        assertFalse(g.sitting(DAD));
        assertTrue(groups.pick(DAD, GOLF), "he can pick at once");

        groups.go(DAD, 0, 0, new ArrayList<>());
        groups.playing(g.id());
        assertNull(first(groups.linked(LILAH, DAD), Groups.LaunchOff.class), "a game that is on goes on");
        assertEquals(Groups.Stage.PLAYING, g.stage());
    }

    @Test
    void aLinkMadeWhileBothAreOnlineGroupsThemAtOnce() {
        online(DAD, LILAH);
        assertNull(family.follow(LILAH, DAD));
        assertNotNull(first(groups.linked(LILAH, DAD), Groups.Formed.class));
        assertEquals(Family.No.CIRCLE, family.follow(DAD, LILAH), "following never runs in a circle");
        assertEquals(Family.No.SELF, family.follow(DAD, DAD));
    }

    @Test
    void whoFollowsWhomSurvivesBeingWrittenAndReadBack() {
        family.follow(LILAH, DAD);
        family.follow(OTHER, FRIEND);
        Family read = new Family();
        read.decode(family.encode());
        assertEquals(DAD, read.followed(LILAH));
        assertEquals(List.of(OTHER), read.followers(FRIEND));
        read.decode("junk;" + LILAH + ">" + DAD + ";x>y");
        assertEquals(1, read.all().size(), "what can't be read is skipped, the rest is kept");
        assertTrue(read.unfollow(LILAH));
        assertEquals("", read.encode());
    }

    // ---- a leader who goes ---------------------------------------------------------------------------------

    @Test
    void aLeaderWhoLeavesAGroupOfThreePassesItOnWithAnEvent() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        List<Groups.Event> left = groups.leave(DAD);
        assertEquals(FRIEND, first(left, Groups.NewLeader.class).leader(), "the next who joined leads, and is told");
        assertNull(first(left, Groups.Ended.class));
        assertEquals(List.of(FRIEND, OTHER), groups.of(FRIEND).members());
        assertNull(groups.of(DAD));
        noGroupOfOne();
    }

    @Test
    void aSmallFollowerIsNeverMadeLeaderOverTheOneSheFollows() {
        family.follow(LILAH, FRIEND);
        online(DAD, LILAH, FRIEND);
        befriend(DAD, LILAH); // Dad asked her first: she joined before the one she follows
        befriend(DAD, FRIEND);
        assertEquals(List.of(DAD, LILAH, FRIEND), groups.of(DAD).members());
        List<Groups.Event> off = groups.offline(DAD);
        assertEquals(FRIEND, first(off, Groups.NewLeader.class).leader(), "not Lilah, though she joined first");
    }

    @Test
    void whenHerOwnGrownUpGoesTheLittleFollowerIsNeverLeftWithAFriendSheDidNotSayYesTo() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH, FRIEND); // a family group at once: Dad, Lilah
        befriend(DAD, FRIEND);
        assertEquals(List.of(DAD, LILAH, FRIEND), groups.of(DAD).members());
        List<Groups.Event> off = groups.offline(DAD);
        assertNull(first(off, Groups.NewLeader.class), "the friend never gets to pick her games");
        assertNull(groups.of(LILAH), "she was there only with Dad: she is on her own until he is back");
        assertNull(groups.of(FRIEND), "and a friend left alone has no group of one");
        noGroupOfOne();
        List<Groups.Event> back = groups.online(DAD);
        assertEquals(DAD, first(back, Groups.Formed.class).leader(), "Dad back: a group at once, and his to lead");
        assertEquals(List.of(DAD, LILAH), groups.of(LILAH).members());
        // with more friends in it, theirs goes on without her
        online(OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        off = groups.offline(DAD);
        assertEquals(FRIEND, first(off, Groups.NewLeader.class).leader());
        assertEquals(List.of(FRIEND, OTHER), groups.of(FRIEND).members());
        assertNull(groups.of(LILAH));
        // only followers left: then one of them does lead, rather than nobody
        groups.reset();
        family.follow(FRIEND, DAD);
        online(DAD, LILAH, FRIEND);
        assertEquals(List.of(DAD, LILAH, FRIEND), groups.of(DAD).members());
        off = groups.offline(DAD);
        assertEquals(LILAH, first(off, Groups.NewLeader.class).leader(), "everyone left is a follower: the first leads");
    }

    @Test
    void aLeaderWhoLeavesTakesTheirFollowersAlongAsAGroupOfTheirOwn() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        List<Groups.Event> left = groups.leave(DAD);
        assertEquals(List.of(DAD, LILAH), groups.of(DAD).members(), "Dad and Lilah stay together");
        assertEquals(List.of(FRIEND, OTHER), groups.of(FRIEND).members(), "the friends carry on");
        assertNotNull(first(left, Groups.Formed.class));
        noGroupOfOne();
    }

    @Test
    void leavingAGroupOfOnlyYourselfAndYourFollowersReallyEndsIt() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH);
        assertNotNull(groups.of(DAD));
        List<Groups.Event> left = groups.leave(DAD);
        assertNull(first(left, Groups.Formed.class), "not the very same group again: the button does what it says");
        assertNotNull(first(left, Groups.Ended.class));
        assertNull(groups.of(DAD), "Dad plays on his own now");
        assertNull(groups.of(LILAH), "and Lilah stays where she is");
        Groups.AskResult r = groups.ask(DAD, LILAH, 0, 60_000, null, null);
        assertNotNull(first(r.events(), Groups.Formed.class), "one tap on her picture and they are a group again");
        assertNull(groups.askFor(LILAH), "with nothing for her to answer");
    }

    // ---- offline, mid-game and between games ---------------------------------------------------------------

    @Test
    void theOneSheFollowsLoggingOffBetweenGamesNeverLeavesAFollowerHostingOrHidden() {
        family.follow(LILAH, DAD);
        online(DAD, LILAH, FRIEND);
        List<Groups.Event> off = groups.offline(DAD);
        assertEquals(LILAH, first(off, Groups.Ended.class).last(), "the group of two ended");
        assertNull(groups.of(LILAH), "she hosts nothing");
        assertNull(groups.whyNot(FRIEND, LILAH, null, null), "and anyone can ask her");
        assertNotNull(first(groups.online(DAD), Groups.Formed.class), "Dad back: a group again, by itself");
    }

    @Test
    void aMemberGoingOfflineMidGameLeavesTheOthersPlayingInTheSameGroup() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        Groups.Group g = groups.of(DAD);
        groups.pick(DAD, PARKOUR);
        groups.go(DAD, 0, 0, new ArrayList<>());
        groups.playing(g.id());
        List<Groups.Event> off = groups.offline(OTHER);
        assertEquals(Groups.Leave.OFFLINE, first(off, Groups.Left.class).why());
        assertEquals(Groups.Stage.PLAYING, g.stage(), "the game goes on");
        assertEquals(List.of(DAD, FRIEND), g.members());
        assertNull(first(off, Groups.LaunchOff.class), "nothing is called off");
    }

    @Test
    void theLeaderGoingOfflineMidGameLeavesTheRestAGroupWithANewLeaderAndTheGameOn() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        Groups.Group g = groups.of(DAD);
        groups.pick(DAD, PARKOUR);
        groups.go(DAD, 0, 0, new ArrayList<>());
        groups.playing(g.id());
        List<Groups.Event> off = groups.offline(DAD);
        assertEquals(FRIEND, first(off, Groups.NewLeader.class).leader());
        assertEquals(Groups.Stage.PLAYING, g.stage(), "a game already on plays to its end");
        groups.over(g.id(), true);
        assertTrue(groups.pick(FRIEND, GOLF), "and the new leader picks the next");
    }

    @Test
    void theLeaderGoingDuringTheCountdownCallsThatGoOff() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        befriend(DAD, OTHER);
        Groups.Group g = groups.of(DAD);
        groups.pick(DAD, PARKOUR);
        groups.go(DAD, 0, 5_000, new ArrayList<>());
        List<Groups.Event> off = groups.offline(DAD);
        assertNotNull(first(off, Groups.LaunchOff.class), "nobody is taken to a game nobody chose");
        assertEquals(Groups.Stage.IDLE, g.stage());
        assertTrue(groups.tick(10_000).isEmpty(), "and the countdown is dead");
    }

    @Test
    void leavingWorksFromEveryStateAndNeverLeavesAGroupOfOne() {
        for (Groups.Stage stage : Groups.Stage.values()) {
            Groups fresh = new Groups(new Family());
            for (UUID id : List.of(DAD, FRIEND, OTHER)) {
                fresh.online(id);
            }
            fresh.ask(DAD, FRIEND, 0, 60_000, null, null);
            fresh.answer(FRIEND, true);
            fresh.ask(DAD, OTHER, 0, 60_000, null, null);
            fresh.answer(OTHER, true);
            Groups.Group g = fresh.of(DAD);
            fresh.pick(DAD, PARKOUR);
            if (stage != Groups.Stage.IDLE) {
                fresh.go(DAD, 0, stage == Groups.Stage.COUNTDOWN ? 5_000 : 0, new ArrayList<>());
            }
            if (stage == Groups.Stage.PLAYING) {
                fresh.playing(g.id());
            }
            assertEquals(stage, g.stage(), "the fixture");
            assertNotNull(first(fresh.leave(OTHER), Groups.Left.class), "a member leaves while " + stage);
            assertNull(fresh.of(OTHER));
            assertEquals(2, g.size());
            List<Groups.Event> last = fresh.leave(FRIEND);
            assertNotNull(first(last, Groups.Ended.class), "the second leaves while " + stage + ": it ends");
            assertNull(fresh.of(DAD), "nobody hosts a group of one after leaving while " + stage);
            assertTrue(fresh.all().isEmpty());
        }
    }

    // ---- nobody is hidden; every refusal has a reason -------------------------------------------------------

    @Test
    void beingInAGroupNeverHidesAPlayerFromAnAsk() {
        online(DAD, LILAH, FRIEND, OTHER);
        befriend(DAD, LILAH); // "Lilah kept getting trapped in my party"
        assertNull(groups.whyNot(FRIEND, LILAH, null, null), "someone in a group can still be asked");
        assertNull(groups.whyNot(FRIEND, DAD, null, null), "its leader too");
        ask(FRIEND, LILAH);
        List<Groups.Event> yes = groups.answer(LILAH, true);
        assertEquals(Groups.Leave.MOVED, first(yes, Groups.Left.class).why(), "her yes moves her");
        assertEquals(List.of(FRIEND, LILAH), groups.of(LILAH).members());
        assertNull(groups.of(DAD), "and the group she left, now of one, is gone");
        noGroupOfOne();
    }

    @Test
    void aGroupMidGameCanStillBeAskedAndJoinedForTheNextGame() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        Groups.Group g = groups.of(DAD);
        groups.pick(DAD, PARKOUR);
        groups.go(DAD, 0, 0, new ArrayList<>());
        groups.playing(g.id());
        assertNull(groups.whyNot(OTHER, DAD, null, null), "in a game is no reason");
        assertNull(groups.whyNot(DAD, OTHER, null, null));
        befriend(DAD, OTHER);
        assertTrue(g.has(OTHER), "they join the group at once");
        assertTrue(g.sitting(OTHER), "and are in the next game (this one is already going)");
        groups.over(g.id(), true);
        assertFalse(g.sitting(OTHER));
    }

    @Test
    void everyReasonSomeoneCantBeAskedHasWordsAndTheyAreTheOnlyReasons() {
        groups.max(2);
        online(DAD, FRIEND, OTHER);
        assertEquals(Groups.Why.SELF, groups.whyNot(DAD, DAD, null, null));
        assertEquals(Groups.Why.OFFLINE, groups.whyNot(DAD, LILAH, null, null));
        assertEquals(Groups.Why.ASKS_OFF, groups.whyNot(DAD, FRIEND, id -> true, null));
        assertEquals(Groups.Why.NO_GAMES, groups.whyNot(DAD, FRIEND, null, id -> false));
        ask(OTHER, FRIEND);
        assertEquals(Groups.Why.BEING_ASKED, groups.whyNot(DAD, FRIEND, null, null), "one prompt at a time, and why");
        groups.answer(FRIEND, true);
        assertEquals(Groups.Why.IN_YOUR_GROUP, groups.whyNot(OTHER, FRIEND, null, null));
        groups.online(LILAH);
        assertEquals(Groups.Why.FULL, groups.whyNot(OTHER, LILAH, null, null), "their own group is full (2)");
        for (Groups.Why why : Groups.Why.values()) {
            assertFalse(why.words().isBlank(), why + " says why");
            assertFalse(why.words().contains("party"), why + ": there are no parties any more");
        }
        Groups.AskResult refused = groups.ask(OTHER, LILAH, 0, 60_000, null, null);
        assertFalse(refused.sent());
        assertEquals(Groups.Why.FULL, refused.why(), "a refused ask carries its reason back");
    }

    @Test
    void aYesToAGroupThatFilledUpMeanwhileSaysSo() {
        groups.max(2);
        online(DAD, FRIEND, OTHER);
        ask(DAD, FRIEND);
        Groups.AskResult second = groups.ask(DAD, OTHER, 0, 60_000, null, null);
        assertTrue(second.sent(), "several friends may be asked at once");
        groups.answer(FRIEND, true);
        assertEquals(Groups.AskEnd.FULL, first(groups.answer(OTHER, true), Groups.AskOver.class).end());
        assertNull(groups.of(OTHER));
    }

    @Test
    void aFollowerIsToldWhenTheGroupSheWouldJoinIsFull() {
        groups.max(2);
        family.follow(LILAH, DAD);
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        assertEquals(LILAH, first(groups.online(LILAH), Groups.NoRoom.class).player(), "said, never silent");
        assertNull(groups.of(LILAH));
    }

    @Test
    void aSuggestionNobodyAnswersIsForgotten() {
        online(DAD, FRIEND);
        befriend(DAD, FRIEND);
        assertTrue(groups.suggest(FRIEND, GOLF, 0));
        assertFalse(groups.suggest(DAD, GOLF, 0), "the leader picks; they don't ask themselves");
        groups.tick(Groups.SUGGEST_MS);
        assertNull(groups.takeSuggestion(DAD));
    }

    @Test
    void stoppingForgetsEveryGroupAndEveryAsk() {
        online(DAD, FRIEND, OTHER);
        befriend(DAD, FRIEND);
        ask(DAD, OTHER);
        groups.reset();
        assertTrue(groups.all().isEmpty());
        assertNull(groups.of(DAD));
        assertNull(groups.askFor(OTHER));
        assertFalse(groups.isOnline(DAD), "a restart or a reload leaves nothing behind");
    }
}
