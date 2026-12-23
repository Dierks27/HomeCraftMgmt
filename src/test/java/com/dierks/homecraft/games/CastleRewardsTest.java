package com.dierks.homecraft.games;

import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.GamesKit.Fake;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.castle.Castle;
import com.dierks.homecraft.games.castle.CastleRewards;
import com.dierks.homecraft.games.castle.CastleSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rosebell Castle's tokens: two for the first tea party, ball and tiara of a day, each player their own, six a day at most. */
class CastleRewardsTest {

    private Host host;
    private GamesService games;
    private Castle castle;

    @BeforeEach
    void setUp() {
        open(CastleSettings.defaults(), 60);
    }

    private void open(CastleSettings s, int skillCap) {
        host = new Host(GamesKit.at(2026, 12, 20, 17, 0));
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, skillCap), "castle", s);
        games = GamesKit.service(host, List.of(Castle.SPEC));
        castle = (Castle) games.game("castle");
    }

    @AfterEach
    void tearDown() throws Exception {
        host.connection.close();
    }

    private Fake player(String name) {
        Fake f = new Fake(name);
        host.online.put(f.id, f.player);
        host.give(f.id, 50);
        return f;
    }

    private int pay(Fake f, String activity) {
        return CastleRewards.pay(games, castle, games.settings(Castle.SPEC), f.player, activity);
    }

    @Test
    void theFirstOfEachADayAndNoMore() {
        Fake lilah = player("Lilah");
        Fake dad = player("Dad");
        assertEquals(2, pay(lilah, "tea"));
        assertTrue(lilah.heard().contains("+2 tokens") && lilah.heard().contains("Rosebell Castle: tea party"), lilah.heard());
        String heard = lilah.heard();
        assertEquals(0, pay(lilah, "tea"), "the second tea party of the day is for fun");
        assertEquals(heard, lilah.heard(), "and nothing is said about it");
        assertEquals(2, pay(dad, "tea"), "his own first");
        assertEquals(2, pay(lilah, "ball"));
        assertEquals(2, pay(lilah, "tiara"));
        assertEquals(56, host.balanceOf(lilah.id));
        assertEquals(0, pay(lilah, "nothing"));
        host.time.now += 86_400_000L;
        assertEquals(2, pay(lilah, "tea"), "a new day");
        assertEquals(TokenService.Source.GAMES_CASTLE, castle.source());
        assertFalse(castle.kind().chance());
    }

    @Test
    void itStopsAtTheLimitsAndCanBeOff() throws Exception {
        CastleSettings d = CastleSettings.defaults();
        host.connection.close();
        open(new CastleSettings(true, d.origin(), 6, 60, true, true, 2, 3), 60);
        Fake lilah = player("Lilah");
        assertEquals(List.of(2, 1, 0), List.of(pay(lilah, "tea"), pay(lilah, "ball"), pay(lilah, "tiara")), "the castle's own");
        host.connection.close();
        open(d, 5);
        lilah = player("Lilah");
        assertEquals(List.of(2, 2, 1), List.of(pay(lilah, "tea"), pay(lilah, "ball"), pay(lilah, "tiara")), "all games' together");
        host.connection.close();
        open(new CastleSettings(true, d.origin(), 6, 60, true, true, 0, 6), 60);
        assertEquals(0, pay(player("Lilah"), "tea"));
    }
}
