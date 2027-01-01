package com.dierks.homecraft.games.group;

import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.castle.Castle;
import com.dierks.homecraft.games.clubhouse.HideAndSeek;
import com.dierks.homecraft.games.golf.MiniGolf;
import com.dierks.homecraft.games.lava.FloorIsLava;
import com.dierks.homecraft.games.lava.rules.LavaMode;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.games.trial.Tier;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.trial.TrialKind;
import com.dierks.homecraft.gui.games.group.GroupAskMenu;
import com.dierks.homecraft.gui.games.group.PlayTogetherMenu;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Play together catalog (0.68.0): every together-game that is switched on has its picture, one that is switched
 * off has none, and one that is on but can't be played this minute keeps its picture with the reason in its name.
 * And the screen's own grid: Play again first, a member's tap asks the leader, a grey name on the Ask screen says why.
 */
class GroupCatalogTest {

    /** A source with everything on. */
    private static final class Fake implements GroupCatalog.Source {
        List<GroupCatalog.Course> courses = List.of(new GroupCatalog.Course("fresh_parkour_easy", "Parkour: Easy", false,
                "FEATHER"), new GroupCatalog.Course("fresh_dropper_easy", "Dropper: Easy", true, "WATER_BUCKET"),
                new GroupCatalog.Course("sky_rings", "Sky Rings", false, "ELYTRA"),
                new GroupCatalog.Course("fresh_dropper", "The Dropper", true, "WATER_BUCKET"));
        List<GroupCatalog.Course> golf = List.of(new GroupCatalog.Course("meadow", "Mini Golf: Meadow", false, "SNOWBALL"));
        GroupCatalog.Room hide = GroupCatalog.Room.READY;
        GroupCatalog.Room out = GroupCatalog.Room.READY;
        GroupCatalog.Room snow = GroupCatalog.Room.READY;
        GroupCatalog.Room lava = GroupCatalog.Room.READY;
        GroupCatalog.Room floors = GroupCatalog.Room.READY;
        GroupCatalog.Room castle = GroupCatalog.Room.READY;

        @Override
        public List<GroupCatalog.Course> courses() {
            return courses;
        }

        @Override
        public List<GroupCatalog.Course> golf() {
            return golf;
        }

        @Override
        public GroupCatalog.Room hideSeek() {
            return hide;
        }

        @Override
        public GroupCatalog.Room hideOutside() {
            return out;
        }

        @Override
        public GroupCatalog.Room snowball() {
            return snow;
        }

        @Override
        public GroupCatalog.Room lava() {
            return lava;
        }

        @Override
        public GroupCatalog.Room floors() {
            return floors;
        }

        @Override
        public GroupCatalog.Room castle() {
            return castle;
        }
    }

    private static Set<GroupCatalog.Kind> kinds(List<GroupCatalog.Entry> entries) {
        Set<GroupCatalog.Kind> out = EnumSet.noneOf(GroupCatalog.Kind.class);
        for (GroupCatalog.Entry e : entries) {
            out.add(e.kind());
        }
        return out;
    }

    @Test
    void everyTogetherGameThatIsOnHasItsPicture() {
        List<GroupCatalog.Entry> all = GroupCatalog.build(new Fake(), 8, 4, 8);
        assertEquals(EnumSet.allOf(GroupCatalog.Kind.class), kinds(all), "every kind of together-game is on it");
        assertEquals(11, all.size(), "2 races, 2 droppers, 1 golf course, 6 rooms");
        List<String> names = new ArrayList<>();
        for (GroupCatalog.Entry e : all) {
            names.add(e.name());
            assertTrue(e.ready(), e.name() + " can be played");
            assertNotNull(Material.matchMaterial(e.icon()), e.name() + " has a picture: " + e.icon());
            assertEquals(1, e.min(), e.name() + " can also be picked alone");
        }
        assertEquals(List.of("Parkour: Easy", "Sky Rings", "Dropper: Easy", "The Dropper", "Mini Golf: Meadow",
                "Hide and Seek", "Hide and Seek Outside", "Snowball Fight", "The Floor Is Lava", "Falling Floors",
                "Rosebell Castle"), names,
                "the races, then the Droppers, then golf, then the games with a room of their own");
        assertEquals(4, all.get(4).max(), "golf fits 4");
        assertEquals(8, all.get(0).max(), "a race fits the grid");
    }

    /** A room with a number of its own says so on its picture, so nobody is left behind at home when the others go. */
    @Test
    void aRoomThatTakesFewerThanTheGroupSaysSo() {
        Fake f = new Fake();
        f.castle = new GroupCatalog.Room(true, null, 6);
        f.lava = new GroupCatalog.Room(true, null, 12);
        List<GroupCatalog.Entry> all = GroupCatalog.build(f, 8, 4, 8);
        GroupCatalog.Entry castle = GroupCatalog.find(all, new Groups.Pick("CASTLE", GroupCatalog.CASTLE, "", ""));
        assertEquals(6, castle.max());
        assertNull(GroupCatalog.problem(castle, 6));
        assertEquals("Rosebell Castle fits 6 players - you are 7.", GroupCatalog.problem(castle, 7));
        GroupCatalog.Entry lava = GroupCatalog.find(all, new Groups.Pick("LAVA", GroupCatalog.LAVA, "", ""));
        assertEquals(8, lava.max(), "never more than a group may be");
        f.castle = new GroupCatalog.Room(true, null, 1);
        assertNotNull(GroupCatalog.problem(GroupCatalog.find(GroupCatalog.build(f, 8, 4, 8), castle.pick()), 2));
    }

    @Test
    void aGameThatIsSwitchedOffHasNoPictureAtAll() {
        Fake off = new Fake();
        off.courses = List.of();
        off.golf = List.of();
        off.hide = GroupCatalog.Room.OFF;
        off.out = GroupCatalog.Room.OFF;
        off.snow = GroupCatalog.Room.OFF; // also: out of season
        off.lava = GroupCatalog.Room.OFF;
        off.floors = GroupCatalog.Room.OFF;
        off.castle = GroupCatalog.Room.OFF;
        assertTrue(GroupCatalog.build(off, 8, 4, 8).isEmpty(), "nothing on: nothing listed");
        for (GroupCatalog.Kind one : List.of(GroupCatalog.Kind.HIDE_SEEK, GroupCatalog.Kind.HIDE_OUT, GroupCatalog.Kind.SNOWBALL,
                GroupCatalog.Kind.LAVA, GroupCatalog.Kind.FLOORS, GroupCatalog.Kind.CASTLE)) {
            Fake f = new Fake();
            switch (one) {
                case HIDE_SEEK -> f.hide = GroupCatalog.Room.OFF;
                case HIDE_OUT -> f.out = GroupCatalog.Room.OFF;
                case SNOWBALL -> f.snow = GroupCatalog.Room.OFF;
                case LAVA -> f.lava = GroupCatalog.Room.OFF;
                case CASTLE -> f.castle = GroupCatalog.Room.OFF;
                default -> f.floors = GroupCatalog.Room.OFF;
            }
            Set<GroupCatalog.Kind> shown = kinds(GroupCatalog.build(f, 8, 4, 8));
            assertFalse(shown.contains(one), one + " is off: no tile");
            assertEquals(GroupCatalog.Kind.values().length - 1, shown.size(), "and only that one is missing");
        }
    }

    @Test
    void aGameThatIsOnButCantBePlayedRightNowKeepsItsPictureAndSaysWhy() {
        Fake f = new Fake();
        f.hide = new GroupCatalog.Room(true, "its Party Room isn't built yet");
        GroupCatalog.Entry hide = null;
        for (GroupCatalog.Entry e : GroupCatalog.build(f, 8, 4, 8)) {
            if (e.kind() == GroupCatalog.Kind.HIDE_SEEK) {
                hide = e;
            }
        }
        assertNotNull(hide, "still listed");
        assertFalse(hide.ready());
        assertEquals("&7Hide and Seek &8- its Party Room isn't built yet", GroupText.entryName(hide), "why, in its NAME");
        assertEquals("its Party Room isn't built yet", GroupCatalog.problem(hide, 2), "and told on a tap");
    }

    @Test
    void aGroupTooBigForAGameIsToldHowManyFit() {
        List<GroupCatalog.Entry> all = GroupCatalog.build(new Fake(), 8, 4, 8);
        GroupCatalog.Entry golf = all.get(4);
        assertNull(GroupCatalog.problem(golf, 4));
        assertEquals("Mini Golf: Meadow fits 4 players - you are 5.", GroupCatalog.problem(golf, 5));
        assertEquals("That one is closed right now.", GroupCatalog.problem(null, 2), "a game that closed meanwhile");
    }

    @Test
    void theCatalogNamesTheGamesByTheirOwnIds() {
        assertEquals(TimeTrials.SPEC.id(), GroupCatalog.TRIALS);
        assertEquals(MiniGolf.SPEC.id(), GroupCatalog.GOLF);
        assertEquals(HideAndSeek.SPEC.id(), GroupCatalog.HIDE_SEEK);
        assertEquals(com.dierks.homecraft.games.hideout.HideOutside.SPEC.id(), GroupCatalog.HIDE_OUT);
        assertEquals(SnowballFight.SPEC.id(), GroupCatalog.SNOWBALL);
        assertEquals(FloorIsLava.SPEC.id(), GroupCatalog.LAVA);
        assertEquals(FallingFloors.SPEC.id(), GroupCatalog.FLOORS);
        assertEquals(Castle.SPEC.id(), GroupCatalog.CASTLE);
        assertEquals(List.of(GroupCatalog.HIDE_SEEK, GroupCatalog.HIDE_OUT, GroupCatalog.SNOWBALL, GroupCatalog.LAVA, GroupCatalog.FLOORS,
                GroupCatalog.CASTLE),
                GroupCatalog.ROOM_GAMES);
    }

    @Test
    void aPickFindsItsEntryAgainForPlayAgain() {
        List<GroupCatalog.Entry> all = GroupCatalog.build(new Fake(), 8, 4, 8);
        Groups.Pick parkour = all.get(0).pick();
        assertEquals("RACE", parkour.kind());
        assertEquals(all.get(0), GroupCatalog.find(all, parkour));
        assertNull(GroupCatalog.find(all, new Groups.Pick("RACE", "trials", "gone", "Gone")), "a course that closed");
        assertNull(GroupCatalog.find(all, null));
        List<GroupCatalog.Entry> drop = List.of(new GroupCatalog.Entry(GroupCatalog.Kind.DROPPER, "trials",
                "fresh_dropper", "Dropper", "POWDER_SNOW_BUCKET", 1, 8, null));
        assertEquals(drop.get(0), GroupCatalog.find(drop, new Groups.Pick("DROPPER", "trials", "fresh_dropper_easy",
                "Easy Dropper")), "what they played last was retired: Play again takes them to its successor");
        Groups.Pick little = new Groups.Pick("LAVA", GroupCatalog.LAVA, "little", "The Floor Is Lava: Little");
        assertEquals(GroupCatalog.Kind.LAVA, GroupCatalog.find(all, little).kind(),
                "a room game's pick keeps the mode chosen there, and still finds its one tile (Play again)");
    }

    @Test
    void everyCourseSideBySideHasAPictureOfItsOwn() {
        Set<String> pictures = new java.util.HashSet<>();
        for (Tier tier : Tier.values()) {
            String icon = GroupCatalog.courseIcon("any", TrialKind.PARKOUR, tier);
            assertNotNull(Material.matchMaterial(icon), icon);
            assertTrue(pictures.add(icon), tier + " looks like an easier one: a child can't read which");
            assertEquals(tier.ordinal() + 1, GroupCatalog.stars("any", TrialKind.PARKOUR, tier),
                    "and its number says how hard");
        }
        assertEquals("LIME_WOOL", GroupCatalog.courseIcon("any", TrialKind.PARKOUR, Tier.EASY), "green is easy");
        assertEquals("RED_WOOL", GroupCatalog.courseIcon("any", TrialKind.PARKOUR, Tier.HARD), "red is hard");
        assertEquals(1, GroupCatalog.stars("any", TrialKind.ELYTRA, Tier.HARD), "there is one Sky Rings: no number");
        // the Droppers are all hard ones: each is known by its id, never by its tier
        assertEquals(List.of("POWDER_SNOW_BUCKET", "PUFFERFISH_BUCKET", "HEART_OF_THE_SEA", "WATER_BUCKET"),
                java.util.stream.Stream.of("fresh_dropper", "fresh_dropper_deep", "fresh_dropper_endless",
                        "fresh_classic_dropper").map(id -> GroupCatalog.courseIcon(id, TrialKind.DROPPER, Tier.HARD))
                        .toList(), "the three Droppers, and a classic one");
        assertEquals(List.of(1, 2, 1), java.util.stream.Stream.of("fresh_dropper", "fresh_dropper_deep",
                "fresh_dropper_endless").map(id -> GroupCatalog.stars(id, TrialKind.DROPPER, Tier.HARD)).toList(),
                "1, 2, and the endless one's number is the viewer's own");
        Set<String> golf = new java.util.HashSet<>();
        List<String> ids = List.of("fresh_golf", "fresh_tiny_golf", "fresh_classic_golf", "meadow", "dunes", "hills");
        for (int i = 0; i < ids.size(); i++) {
            String icon = GroupCatalog.golfIcon(ids.get(i), i);
            assertNotNull(Material.matchMaterial(icon), icon);
            assertTrue(golf.add(icon), "each golf course its own");
            assertFalse(icon.equals("SNOWBALL"), "never the Snowball Fight's");
        }
        assertNotNull(GroupCatalog.golfIcon("ninth", 9), "more courses than flags: they start again");
        assertEquals("RED_BANNER", GroupCatalog.golfIcon("fresh_golf", 3), "the week's is red wherever it stands");
        assertEquals("LIME_BANNER", GroupCatalog.golfIcon("fresh_tiny_golf", 0));
    }

    @Test
    void golfAndAClosedSnowballFightHaveThePacksPictures() {
        GroupCatalog.Entry week = new GroupCatalog.Entry(GroupCatalog.Kind.GOLF, GroupCatalog.GOLF, "fresh_golf",
                "Mini Golf: Golf of the Week", "RED_BANNER", 1, 4, null);
        GroupCatalog.Entry tiny = new GroupCatalog.Entry(GroupCatalog.Kind.GOLF, GroupCatalog.GOLF, "fresh_tiny_golf",
                "Mini Golf: Tiny Golf", "LIME_BANNER", 1, 4, null);
        GroupCatalog.Entry open = new GroupCatalog.Entry(GroupCatalog.Kind.SNOWBALL, GroupCatalog.SNOWBALL, "",
                "Snowball Fight", "SNOWBALL", 1, 8, null);
        GroupCatalog.Entry closed = new GroupCatalog.Entry(GroupCatalog.Kind.SNOWBALL, GroupCatalog.SNOWBALL, "",
                "Snowball Fight", "SNOWBALL", 1, 8, "the Hub is closed");
        GroupCatalog.Entry lava = new GroupCatalog.Entry(GroupCatalog.Kind.LAVA, GroupCatalog.LAVA, "",
                "The Floor Is Lava", "LAVA_BUCKET", 1, 8, "the room is closed");
        assertEquals("hcm:golf_week", GroupCatalog.picture(week));
        assertEquals("hcm:golf_tiny", GroupCatalog.picture(tiny));
        assertNull(GroupCatalog.picture(open), "the snowball itself");
        assertEquals("hcm:snowball_closed", GroupCatalog.picture(closed));
        assertNull(GroupCatalog.picture(null));
        assertEquals(Material.SNOWBALL, GroupCatalog.plain(closed), "still a snowball without the pack");
        assertEquals(Material.GRAY_DYE, GroupCatalog.plain(lava));
        assertEquals(Material.RED_BANNER, GroupCatalog.plain(week));
    }

    @Test
    void onlyTheLavaRoomsTileNeedsAChoiceBeforeItCanGo() {
        for (GroupCatalog.Entry e : GroupCatalog.build(new Fake(), 8, 4, 8)) {
            assertEquals(e.kind() == GroupCatalog.Kind.LAVA, PlayTogether.needsChoice(e.pick()), e.name());
        }
        for (LavaMode mode : LavaMode.values()) {
            assertFalse(PlayTogether.needsChoice(new Groups.Pick("LAVA", GroupCatalog.LAVA, mode.id(), "Lava")),
                    mode + " was chosen: Play again goes straight there");
        }
    }

    // ---- the screen's grid ------------------------------------------------------------------------------

    @Test
    void playAgainIsTheFirstBigTileAfterAGameAndEveryOtherGameIsBesideIt() {
        List<GroupCatalog.Entry> all = GroupCatalog.build(new Fake(), 8, 4, 8);
        Groups.Pick last = all.get(2).pick(); // the easy Dropper
        List<PlayTogetherMenu.Tile> grid = PlayTogetherMenu.grid(all, last, true, "Dad", 0);
        assertEquals(all.size() + PlayTogetherMenu.AGAIN_WIDE, grid.size(), "Play again, and all the others");
        assertEquals(3, PlayTogetherMenu.AGAIN_WIDE, "one big button, three slots wide");
        PlayTogetherMenu.Tile again = grid.get(0);
        assertEquals(PlayTogetherMenu.FIRST_GAME, again.slot());
        assertEquals("again", again.action());
        assertEquals(Material.LIME_CONCRETE, again.material(), "big and green");
        assertEquals("&a&l▶ Play again &7- Dropper: Easy", again.name());
        for (int i = 0; i < PlayTogetherMenu.AGAIN_WIDE; i++) {
            assertEquals("again", grid.get(i).action(), "every slot of the big button plays again");
            assertEquals(PlayTogetherMenu.FIRST_GAME + i, grid.get(i).slot());
            assertEquals(again.name(), grid.get(i).name());
        }
        for (int i = PlayTogetherMenu.AGAIN_WIDE; i < grid.size(); i++) {
            assertEquals("pick", grid.get(i).action());
            assertEquals(PlayTogetherMenu.FIRST_GAME + i, grid.get(i).slot(), "side by side, no gaps");
        }
        assertEquals(all.size(), PlayTogetherMenu.grid(all, null, true, "Dad", 0).size(), "no last game: no Play again");
    }

    @Test
    void aMembersTileAsksTheLeaderAndAGreyOneDoesNothingButSayWhy() {
        Fake f = new Fake();
        f.lava = new GroupCatalog.Room(true, "the playroom is being tidied up");
        List<GroupCatalog.Entry> all = GroupCatalog.build(f, 8, 4, 8);
        List<PlayTogetherMenu.Tile> member = PlayTogetherMenu.grid(all, null, false, "Dad", 0);
        assertEquals("&aParkour: Easy &7- ask Dad", member.get(0).name(), "a member's tap asks; it never moves the leader");
        PlayTogetherMenu.Tile lava = member.get(8);
        assertEquals(Material.GRAY_DYE, lava.material());
        assertEquals("", lava.action());
        assertEquals("&7The Floor Is Lava &8- the playroom is being tidied up", lava.name());
    }

    @Test
    void moreGamesThanFitGoOnASecondPage() {
        List<GroupCatalog.Course> many = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            many.add(new GroupCatalog.Course("c" + i, "Course " + i, false, "FEATHER"));
        }
        Fake f = new Fake();
        f.courses = many;
        List<GroupCatalog.Entry> all = GroupCatalog.build(f, 8, 4, 8);
        assertEquals(2, PlayTogetherMenu.pages(all, null));
        assertEquals(PlayTogetherMenu.PER_PAGE, PlayTogetherMenu.grid(all, null, true, "", 0).size());
        assertEquals(all.size() - PlayTogetherMenu.PER_PAGE, PlayTogetherMenu.grid(all, null, true, "", 1).size());
    }

    @Test
    void theAskScreenListsEveryoneAndAGreyNameAlwaysSaysWhyWithAPicture() {
        assertEquals("&aSam &7- tap to ask", GroupAskMenu.nameFor("Sam", null));
        assertNull(GroupAskMenu.reasonIcon(null), "someone who can be asked wears their own head");
        assertEquals("&eSam &7- asked, waiting (tap to take it back)", GroupAskMenu.nameFor("Sam", Groups.Why.ASKED));
        for (Groups.Why why : Groups.Why.values()) {
            assertTrue(GroupAskMenu.nameFor("Sam", why).contains(why == Groups.Why.ASKED ? "asked" : why.words()),
                    why + " is in the NAME");
            assertNotNull(GroupAskMenu.reasonIcon(why), why + " has a picture");
        }
    }
}
