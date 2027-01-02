package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.pack.StadiumArt;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stadium is as secret as the Parlor one goes to it from, and it holds nothing of a game of chance, nor anybody's name or sign. */
class StadiumSecretTest {

    private static final Path MAIN = Path.of("src/main/java/com/dierks/homecraft");

    private static Player player() {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> switch (m.getName()) {
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == a[0];
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    /** {@link ParlorGuard} looks after the stands as after the Parlor: in and walled, so who may not be there is put out. */
    @Test
    void theGuardCountsTheStandsAsTheParlor() {
        Player dad = player();
        ParlorGuard.Where where = ParlorGuard.Where.of(null, p -> p == dad);
        assertTrue(where.in(dad));
        assertTrue(where.walled(dad));
    }

    /** But whoever sits there is not handed to the games as somebody in the Parlor: that would open the games of chance. */
    @Test
    void nobodyPlaysForMoneyInTheStands() throws IOException {
        String s = Files.readString(MAIN.resolve("games/clubhouse/SideRooms.java"));
        int told = s.indexOf("club.games().parlorGuests(in);");
        assertTrue(told > 0 && s.lastIndexOf("in.removeIf(", told) > s.lastIndexOf("List<UUID> in =", told), "the stands are taken out first");
        assertEquals(1, s.split("parlorGuests\\(in", -1).length - 1);
    }

    /** Whatever is put up there is hidden first and shown to those who may see it only. */
    @Test
    void nobodyIsToldOfAnythingInIt() throws IOException {
        for (String name : List.of("StadiumDress", "BarBall")) {
            String s = Files.readString(MAIN.resolve("games/clubhouse/" + name + ".java"));
            assertTrue(s.contains("e.setVisibleByDefault(false); // first"), name);
            assertFalse(s.contains("world.playSound") || s.contains("w.playSound") || s.contains("broadcast"), name);
        }
        String s = Files.readString(MAIN.resolve("games/clubhouse/Stadium.java"));
        assertFalse(s.contains("w.playSound") || s.contains("broadcast") || s.contains("w.spawnParticle") || s.contains("sendPlayerListHeader"));
    }

    private static final Pattern SAID = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern BAD = Pattern.compile("\\b(nfl|bet|bets|betting|odds|chips?|stakes?|casino|jackpot|wager|espn|sportsbook|super bowl)\\b");

    @Test
    void itsWordsAndPicturesSayNothingOfGamesOfChanceOrBrands() throws IOException {
        for (String name : List.of("games/clubhouse/Stadium", "games/clubhouse/StadiumPlan", "games/clubhouse/StadiumRoom", "games/clubhouse/StadiumDress", "games/clubhouse/StadiumCrowd",
                "games/clubhouse/BarBall", "pack/StadiumArt", "football/tv/Board")) {
            Matcher m = SAID.matcher(Files.readString(MAIN.resolve(name + ".java")));
            while (m.find()) {
                assertFalse(BAD.matcher(m.group(1).toLowerCase(Locale.ROOT)).find(), name + " says " + m.group(1));
            }
        }
        for (String path : StadiumArt.files(null, null).keySet()) {
            assertFalse(BAD.matcher(path.replace('_', ' ').replace('/', ' ')).find(), path);
        }
    }
}
