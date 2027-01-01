package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.tv.TvStage;
import com.dierks.homecraft.games.chance.sportsbook.ScoreScreens;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Football on the big screen is the Parlor's secret: only its owner hears of it. */
class ParlorFootballTest {

    private static CommandSender who(Class<? extends CommandSender> type, Set<String> has) {
        return (CommandSender) Proxy.newProxyInstance(ParlorFootballTest.class.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> switch (m.getName()) {
            case "hasPermission" -> has.contains((String) a[0]);
            case "toString" -> "somebody";
            default -> null;
        });
    }

    @Test
    void onlyWhoHasItsPermissionAndMayGoIntoTheParlor() {
        String chance = "hcm.games.chance";
        assertTrue(ParlorFootball.may(who(Player.class, Set.of(ParlorFootball.PERMISSION, SideRooms.PARLOR_PERMISSION, chance))));
        assertFalse(ParlorFootball.may(who(Player.class, Set.of(SideRooms.PARLOR_PERMISSION, chance, "hcm.games.admin"))));
        assertFalse(ParlorFootball.may(who(Player.class, Set.of(ParlorFootball.PERMISSION, chance))), "not allowed into the Parlor");
        assertTrue(ParlorFootball.may(who(CommandSender.class, Set.of(ParlorFootball.PERMISSION))), "the console");
    }

    @Test
    void anAdminWithoutItNeverSeesTheWord() {
        CommandSender helper = who(Player.class, Set.of("hcm.games.admin", SideRooms.PARLOR_PERMISSION, "hcm.games.chance"));
        ClubhouseAdmin admin = new ClubhouseAdmin(null);
        for (String[] typed : new String[][]{{""}, {"f"}, {"foot"}, {"football", ""}, {"football", "show", ""}}) {
            assertFalse(String.join(" ", admin.tab(helper, typed)).contains("foot"), String.join(" ", typed));
        }
        assertEquals(List.of(), admin.tab(helper, new String[]{"football", ""}));
        CommandSender owner = who(Player.class, Set.of("hcm.games.admin", ParlorFootball.PERMISSION, SideRooms.PARLOR_PERMISSION, "hcm.games.chance"));
        assertTrue(admin.tab(owner, new String[]{"foot"}).contains(ParlorFootball.WORD));
        assertFalse(admin.tab(owner, new String[]{""}).contains(ParlorFootball.WORD), "not even he, before he types it: somebody may look over his shoulder");
        assertFalse(String.join(" ", ClubhouseAdmin.HELP).toLowerCase().contains("football"));
        assertFalse(ClubhouseAdmin.SUBS.contains(ParlorFootball.WORD));
    }

    /** The help knows every word; how the television is set is kept in the games' own table, under the Clubhouse's keys. */
    @Test
    void everyWordIsInTheUsage() {
        String usage = String.join("\n", ParlorFootball.USAGE);
        for (String verb : ParlorFootball.VERBS) {
            assertTrue(usage.contains(verb), verb);
        }
        assertTrue(ParlorFootball.VERBS.containsAll(List.of("sound", "hank")));
        assertTrue(ParlorFootball.SOUND_KEY.startsWith(ClubhouseRoom.META_PREFIX) && ParlorFootball.EVENING_KEY.startsWith(ClubhouseRoom.META_PREFIX));
    }

    /** The commands' help is told to everybody: no word of it there. */
    @Test
    void theHelpOfTheCommandSaysNothing() throws IOException {
        String yml = Files.readString(Path.of("src/main/resources/plugin.yml"));
        String commands = yml.substring(yml.indexOf("\ncommands:"), yml.indexOf("\npermissions:"));
        assertFalse(commands.toLowerCase().contains("football"));
        assertTrue(yml.contains("  " + ParlorFootball.PERMISSION + ":"));
    }

    @Test
    void aFinishedGamesScoreIsNotToldInTheList() {
        Team colts = new Team("11", "IND", "Colts", "Indianapolis Colts", 1, 2);
        Team bengals = new Team("4", "CIN", "Bengals", "Cincinnati Bengals", 1, 2);
        String over = ParlorFootball.line(1, new Game("401", 0, Tape.State.OVER, "Final", colts, bengals, 4, "0:00", 31, 17), false, CHICAGO);
        assertTrue(over.contains("Bengals at Colts") && over.contains("401"));
        assertFalse(over.contains("31") || over.contains("17"), over);
        assertTrue(ParlorFootball.line(1, new Game("401", 0, Tape.State.ON, "", colts, bengals, 4, "2:00", 31, 17), false, CHICAGO).contains("IND 31"));
    }

    @Test
    void aGameIsFoundByEitherTeam() {
        Team colts = new Team("11", "IND", "Colts", "Indianapolis Colts", 1, 2);
        Team commanders = new Team("28", "WSH", "Commanders", "Washington Commanders", 1, 2);
        List<Game> games = List.of(new Game("401", 0, Tape.State.OVER, "Final", colts, commanders, 4, "0:00", 31, 17));
        for (String team : List.of("ind", "colts", "wsh", "was", "commanders")) {
            assertEquals("401", ParlorFootball.of(games, team).id());
        }
        assertEquals(null, ParlorFootball.of(games, "bengals"));
    }

    /** "watch bengals" means this week's game, whatever list was looked at last; "watch" the one that is on. */
    @Test
    void thisWeeksGameComesBeforeTheOneOnAnOldList() {
        Team colts = new Team("11", "IND", "Colts", "Indianapolis Colts", 1, 2);
        Team bengals = new Team("4", "CIN", "Bengals", "Cincinnati Bengals", 1, 2);
        Game last = new Game("401", 1000, Tape.State.OVER, "Final", colts, bengals, 4, "0:00", 31, 17);
        Game now = new Game("402", 9000, Tape.State.ON, "", bengals, colts, 1, "9:00", 0, 0);
        assertEquals("402", ParlorFootball.pick("bengals", List.of(now), List.of(last), 10_000).id());
        assertEquals("402", ParlorFootball.pick("", List.of(last, now), List.of(last), 10_000).id());
        assertEquals("401", ParlorFootball.pick("colts", List.of(), List.of(last), 10_000).id(), "off this week");
        assertEquals(null, ParlorFootball.pick("", List.of(last), List.of(last), 10_000), "what is over is not on now");
    }

    private static final ZoneId CHICAGO = ZoneId.of("America/Chicago");

    @Test
    void theKickoffIsToldInTheFamilysTime() {
        Team colts = new Team("11", "IND", "Colts", "Indianapolis Colts", 1, 2);
        long noon = Instant.parse("2026-12-27T18:00:00Z").toEpochMilli();
        String line = ParlorFootball.line(2, new Game("402", noon, Tape.State.BEFORE, "", colts, colts, 0, "", 0, 0), false, CHICAGO);
        assertTrue(line.contains("starts Sun 12:00 PM"), line);
    }

    /** Commanders at Vikings on the big screen: their final score may not run along right under it. */
    @Test
    void theOtherScreensDoNotTellHowTheGameThatIsOnEnded() {
        List<ScoreScreens.Item> all = List.of(new ScoreScreens.Item("NFL", "WAS", "MIN", null), new ScoreScreens.Item("NBA", "WAS", "MIN", null),
                new ScoreScreens.Item("NFL", "LA", "SEA", null));
        Team vikings = new Team("16", "MIN", "Vikings", "", 1, 2);
        Team commanders = new Team("28", "WSH", "Commanders", "", 1, 2);
        assertEquals(all.subList(1, 3), ParlorFootball.without(all, (away, home) -> commanders.is(away) && vikings.is(home)));
        assertEquals(all, ParlorFootball.without(all, (away, home) -> false));
    }

    @Test
    void theScreenIsTheVideoWall() {
        TvStage.Wall w = ParlorFootball.wall(null, new int[]{7966, 160, 8589, 7966, 165, 8599});
        assertEquals(SecretParlor.VIDEO_W, w.wide());
        assertEquals(SecretParlor.VIDEO_H, w.high());
        assertEquals(163, w.y());
        assertEquals(8594.5, w.z());
        assertEquals(7966, w.x(), "the wall's face, looking west");
    }
}
