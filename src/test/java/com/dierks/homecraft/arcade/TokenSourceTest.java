package com.dierks.homecraft.arcade;

import com.dierks.homecraft.storage.GamesDao;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The token ledger's sources. Every ledger line is stored under a source's NAME, so a constant is
 * appended and never renamed or moved: a renamed one would orphan every line written under its old
 * name ({@code /hcm tokens audit} would stop adding them up). Pinned here: the whole list in order,
 * the six this batch appends (EVENTS-DROPPER-SPEC C1, EVENTS-RECONCILED "Packages"), and that the
 * Weekly Cup's are not games of chance; the Candy Apple shower's, appended after them (HALLOWEEN-SPEC D16); and
 * Thanksgiving's three (0.38.6), each its own line in the token history and its own daily cap.
 */
class TokenSourceTest {

    @Test
    void sourcesAreAppendedAndNoneIsRenamedOrMoved() {
        assertEquals(List.of("LOGIN_STREAK", "PLAYTIME", "QUEST", "ACHIEVEMENT", "CRATE", "LOTTO", "PRIZE", "PITY",
                        "PACK", "TRADE_IN", "HUNT", "ADMIN", "REFUND", "ARCADE_SLOTS", "ARCADE_TWENTY_ONE",
                        "ARCADE_WHEEL", "ARCADE_HILO", "ARCADE_COIN_FLIP", "GAMES_SWEEPER", "GAMES_MERGE",
                        "GAMES_SNAKE", "GAMES_MATCH", "GAMES_SIMON", "GAMES_WHACK", "GAMES_CONNECT", "GAMES_TICTACTOE",
                        "GAMES_PARKOUR", "GAMES_ELYTRA", "GAMES_BOAT", "GAMES_GOLF", "GAMES_DAILY",
                        "GAMES_DROPPER", "GAMES_RACE_NIGHT", "GAMES_FLOORS",
                        "GAMES_CUP_ENTRY", "GAMES_CUP_PRIZE", "GAMES_CUP_REFUND", "EVENT_CANDY",
                        "EVENT_HARVEST", "EVENT_TURKEY", "EVENT_FEAST",
                        "ARCADE_NETHER_SLOTS", "ARCADE_MOTHERLODE", "ARCADE_FARM_SLOTS",
                        "ARCADE_DEEP_MINE", "ARCADE_MOB_SLOTS", "ARCADE_MOB_RACES", "GAMES_KID_RACES",
                        "ARCADE_SPORTSBOOK", "ARCADE_HOLDEM", "ARCADE_BINGO", "GAMES_KID_BINGO",
                        "ARCADE_VIDEO_POKER", "ARCADE_CREEPER_FUSE", "EVENT_CHRISTMAS", "GAMES_SNOWBALL",
                        "GAMES_CASTLE"),
                Arrays.stream(TokenService.Source.values()).map(Enum::name).toList(),
                "a new source goes at the end; an old one is never renamed or moved");
    }

    @Test
    void theNewSourcesReadByNameWithTheirLabels() {
        assertSame(TokenService.Source.GAMES_DROPPER, TokenService.Source.of("GAMES_DROPPER"), "stored by name");
        assertEquals("Dropper", TokenService.Source.GAMES_DROPPER.label(), "what the token history says");
        assertEquals("Race Night", TokenService.Source.GAMES_RACE_NIGHT.label(), "Race Night's prizes");
        assertEquals("Falling Floors", TokenService.Source.GAMES_FLOORS.label(), "Falling Floors' rewards");
        assertEquals("Weekly Cup entry", TokenService.Source.GAMES_CUP_ENTRY.label(), "an entry");
        assertEquals("Weekly Cup prize", TokenService.Source.GAMES_CUP_PRIZE.label(), "a share of the pool");
        assertEquals("Weekly Cup refund", TokenService.Source.GAMES_CUP_REFUND.label(), "an entry given back");
        assertSame(TokenService.Source.EVENT_CANDY, TokenService.Source.of("EVENT_CANDY"), "the Candy Apple shower's");
        assertEquals("Candy Apples", TokenService.Source.EVENT_CANDY.label(), "its own line in the token history");
        for (String banned : List.of("bet", "wager", "gamble", "casino", "lucky", "jackpot")) {
            assertFalse(TokenService.Source.EVENT_CANDY.label().toLowerCase(java.util.Locale.ROOT).contains(banned),
                    "Candy Apples' label must not say '" + banned + "'");
        }
        assertFalse(GamesDao.CHANCE_SOURCES.contains("EVENT_CANDY"), "nothing is staked: not a game of chance");
        for (TokenService.Source s : TokenService.Source.values()) {
            String label = s.label().toLowerCase(java.util.Locale.ROOT);
            for (String banned : List.of("bet", "wager", "gamble", "casino", "lucky", "jackpot")) {
                assertFalse(s.name().startsWith("GAMES_") && label.contains(banned),
                        s + "'s label must not say '" + banned + "'");
            }
            assertTrue(s.label().chars().allMatch(c -> c < 0x80), s + "'s label is plain text");
        }
    }

    @Test
    void thanksgivingsSourcesReadByNameWithPlainLabels() {
        assertSame(TokenService.Source.EVENT_HARVEST, TokenService.Source.of("EVENT_HARVEST"));
        assertSame(TokenService.Source.EVENT_TURKEY, TokenService.Source.of("EVENT_TURKEY"));
        assertSame(TokenService.Source.EVENT_FEAST, TokenService.Source.of("EVENT_FEAST"));
        assertEquals("Harvest Basket", TokenService.Source.EVENT_HARVEST.label());
        assertEquals("Catch the Turkey", TokenService.Source.EVENT_TURKEY.label());
        assertEquals("Family Feast", TokenService.Source.EVENT_FEAST.label());
        for (TokenService.Source s : List.of(TokenService.Source.EVENT_HARVEST, TokenService.Source.EVENT_TURKEY,
                TokenService.Source.EVENT_FEAST)) {
            for (String banned : List.of("bet", "wager", "gamble", "casino", "lucky", "jackpot")) {
                assertFalse(s.label().toLowerCase(java.util.Locale.ROOT).contains(banned),
                        s + "'s label must not say '" + banned + "'");
            }
            assertFalse(GamesDao.CHANCE_SOURCES.contains(s.name()), s + ": nothing is staked");
            assertTrue(s.label().chars().allMatch(c -> c < 0x80), s + "'s label is plain text");
        }
    }

    @Test
    void theSnowballFightsSourceIsAPlainSkillGamesLine() {
        assertSame(TokenService.Source.GAMES_SNOWBALL, TokenService.Source.of("GAMES_SNOWBALL"), "stored by name");
        assertEquals("Snowball Fight", TokenService.Source.GAMES_SNOWBALL.label());
        assertFalse(GamesDao.CHANCE_SOURCES.contains("GAMES_SNOWBALL"), "nothing is put in: not a game of chance");
        assertEquals(TokenService.Source.EVENT_CHRISTMAS.ordinal() + 1, TokenService.Source.GAMES_SNOWBALL.ordinal(),
                "appended after Christmas's");
    }

    @Test
    void theCastlesSourceIsAPlainSkillGamesLine() {
        assertSame(TokenService.Source.GAMES_CASTLE, TokenService.Source.of("GAMES_CASTLE"), "stored by name");
        assertEquals("Rosebell Castle", TokenService.Source.GAMES_CASTLE.label());
        assertFalse(GamesDao.CHANCE_SOURCES.contains("GAMES_CASTLE"), "nothing is put in: not a game of chance");
    }

    @Test
    void christmasIsItsOwnPlainLineAndNotAGameOfChance() {
        assertSame(TokenService.Source.EVENT_CHRISTMAS, TokenService.Source.of("EVENT_CHRISTMAS"), "stored by name");
        assertEquals("Christmas", TokenService.Source.EVENT_CHRISTMAS.label());
        assertFalse(GamesDao.CHANCE_SOURCES.contains("EVENT_CHRISTMAS"), "nothing is staked");
    }

    @Test
    void theCupsSourcesMatchThePureRulesAndAreNotGamesOfChance() {
        for (com.dierks.homecraft.games.cup.CupSource c : com.dierks.homecraft.games.cup.CupSource.values()) {
            assertSame(TokenService.Source.valueOf(c.name()), TokenService.Source.of(c.name()),
                    c + " maps to the token service's constant by name");
            assertFalse(GamesDao.CHANCE_SOURCES.contains(c.name()),
                    c + " is a skill contest's pool, never counted as tokens put into games of chance");
        }
        for (String s : List.of("GAMES_DROPPER", "GAMES_RACE_NIGHT", "GAMES_FLOORS")) {
            assertFalse(GamesDao.CHANCE_SOURCES.contains(s), s + " is a skill game's");
        }
    }
}
