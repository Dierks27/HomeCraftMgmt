package com.dierks.homecraft.games;

import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.GamesKit.Fake;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.snow.SnowLobby.Mode;
import com.dierks.homecraft.games.snow.SnowLobby.Team;
import com.dierks.homecraft.games.snow.SnowRewards;
import com.dierks.homecraft.games.snow.SnowRound;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.games.snow.SnowballSettings;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.62.0, the Hub's Snowball Fight over the framework's gate, rewards and database: it is free and never a game of
 * chance; everyone who plays a round to its end gets the play prize and the winners the win prize, once per round
 * each; the prizes stop at the game's daily cap; NPC helpers are never paid; a stopped round pays nothing.
 */
class SnowballFightTest {

    private Host host;
    private GamesService games;
    private SnowballFight snow;
    private final Map<UUID, Player> online = new HashMap<>();

    @BeforeEach
    void setUp() {
        host = new Host(GamesKit.at(2026, 12, 20, 17, 0));
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, 60), "snowball", SnowballSettings.defaults());
        games = GamesKit.service(host, List.of(SnowballFight.SPEC));
        snow = (SnowballFight) games.game("snowball");
    }

    @AfterEach
    void tearDown() throws Exception {
        host.connection.close();
    }

    private Fake player(String name) {
        Fake f = new Fake(name);
        host.online.put(f.id, f.player);
        online.put(f.id, f.player);
        host.give(f.id, 50);
        return f;
    }

    private int count(String sql) throws Exception {
        try (PreparedStatement ps = host.connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : -1;
        }
    }

    /** A round of {@code members} played to the end with {@code hits} (thrower, target) in it. */
    private SnowRound played(Mode mode, List<SnowRound.Member> members, long start, UUID[]... hits) {
        SnowRound r = new SnowRound(mode, members, start, 120_000, 8_000);
        r.tick(start + 3_000);
        long t = start + 4_000;
        for (UUID[] h : hits) {
            r.hit(h[0], h[1], t);
            t += 2_000;
        }
        r.tick(start + 123_000);
        assertEquals(SnowRound.Phase.END, r.phase());
        return r;
    }

    @Test
    void itIsFreeAndNeverAGameOfChance() throws Exception {
        assertFalse(snow.kind().chance());
        assertEquals(GameKind.TRIAL, snow.kind());
        assertFalse(snow.featurable(), "a season's game, never today's pick");
        assertEquals(TokenService.Source.GAMES_SNOWBALL, snow.source());
        assertFalse(com.dierks.homecraft.storage.GamesDao.CHANCE_SOURCES.contains(snow.source().name()));
        Fake lilah = player("Lilah");
        lilah.denied.add(PlayGate.PERMISSION_CHANCE);
        assertNull(games.canOpen(lilah.player, snow), "never behind hcm.games.chance");
        assertEquals(0, count("SELECT COUNT(*) FROM game_rounds"), "no round of chance, ever");
    }

    @Test
    void everyoneWhoPlaysGetsSomethingAndTheWinnersMore() throws Exception {
        Fake dad = player("Dad");
        Fake lilah = player("Lilah");
        UUID pip = com.dierks.homecraft.games.cpu.CpuRoster.ALL.get(0).id();
        SnowRound r = played(Mode.EVERYONE, List.of(new SnowRound.Member(dad.id, "Dad", false, null),
                new SnowRound.Member(lilah.id, "Lilah", false, null), new SnowRound.Member(pip, "Pip", true, null)),
                host.time.now, new UUID[] {dad.id, pip}, new UUID[] {pip, dad.id}, new UUID[] {dad.id, lilah.id});
        Map<UUID, Integer> paid = SnowRewards.pay(games, snow, snow.settings(), r, online::get);
        assertEquals(4, paid.get(dad.id), "Dad won: 2 for playing and 2 for winning");
        assertEquals(2, paid.get(lilah.id), "Lilah lost, and still gets her 2 for playing");
        assertFalse(paid.containsKey(pip), "an NPC is never paid");
        assertEquals(54, host.balanceOf(dad.id));
        assertEquals(52, host.balanceOf(lilah.id));
        assertTrue(lilah.heard().contains("+2 tokens"), lilah.heard());
        assertEquals(3, count("SELECT COUNT(*) FROM game_rewards WHERE kind = 'ROUND_PRIZE'"));
        assertEquals(0, count("SELECT COUNT(*) FROM game_rewards WHERE player = '" + pip + "'"));

        Map<UUID, Integer> again = SnowRewards.pay(games, snow, snow.settings(), r, online::get);
        assertEquals(0, again.get(dad.id), "the same round never pays twice");
        assertEquals(54, host.balanceOf(dad.id));
    }

    @Test
    void aWholeSideWinsTogether() {
        Fake dad = player("Dad");
        Fake lilah = player("Lilah");
        UUID pip = com.dierks.homecraft.games.cpu.CpuRoster.ALL.get(0).id();
        SnowRound r = played(Mode.TEAMS, List.of(new SnowRound.Member(dad.id, "Dad", false, Team.RED),
                new SnowRound.Member(lilah.id, "Lilah", false, Team.RED), new SnowRound.Member(pip, "Pip", true,
                        Team.GREEN)), host.time.now, new UUID[] {dad.id, pip});
        Map<UUID, Integer> paid = SnowRewards.pay(games, snow, snow.settings(), r, online::get);
        assertEquals(4, paid.get(dad.id));
        assertEquals(4, paid.get(lilah.id), "Lilah threw nothing, and her side won");
    }

    @Test
    void thePrizesStopAtTheDailyCap() {
        Fake lilah = player("Lilah");
        UUID pip = com.dierks.homecraft.games.cpu.CpuRoster.ALL.get(0).id();
        assertEquals(12, SnowballSettings.defaults().dailyCap(), "ships 12 a day");
        int total = 0;
        for (int round = 0; round < 6; round++) {
            SnowRound r = played(Mode.EVERYONE, List.of(new SnowRound.Member(lilah.id, "Lilah", false, null),
                    new SnowRound.Member(pip, "Pip", true, null)), host.time.now + round * 200_000L,
                    new UUID[] {lilah.id, pip});
            total += SnowRewards.pay(games, snow, snow.settings(), r, online::get).get(lilah.id);
        }
        assertEquals(12, total, "four a round, twelve a day at most");
        assertEquals(62, host.balanceOf(lilah.id));
        assertTrue(lilah.heard().contains("You've won all the game tokens you can today"), lilah.heard());
    }

    @Test
    void aStoppedRoundPaysNothingAndSomeoneWhoLeftIsNotPaid() throws Exception {
        Fake dad = player("Dad");
        Fake lilah = player("Lilah");
        SnowRound r = new SnowRound(Mode.EVERYONE, List.of(new SnowRound.Member(dad.id, "Dad", false, null),
                new SnowRound.Member(lilah.id, "Lilah", false, null)), host.time.now, 120_000, 8_000);
        r.tick(host.time.now + 3_000);
        r.abandon(host.time.now + 5_000);
        assertTrue(SnowRewards.pay(games, snow, snow.settings(), r, online::get).isEmpty(), "stopped: nothing");

        SnowRound r2 = new SnowRound(Mode.EVERYONE, List.of(new SnowRound.Member(dad.id, "Dad", false, null),
                new SnowRound.Member(lilah.id, "Lilah", false, null)), host.time.now + 10_000, 120_000, 8_000);
        r2.tick(host.time.now + 13_000);
        r2.leave(dad.id, host.time.now + 20_000);
        r2.tick(host.time.now + 133_000);
        Map<UUID, Integer> paid = SnowRewards.pay(games, snow, snow.settings(), r2, online::get);
        assertFalse(paid.containsKey(dad.id), "Dad went home before the end");
        assertEquals(4, paid.get(lilah.id), "Lilah played to the end, alone at the top");
        Map<UUID, Integer> none = SnowRewards.pay(games, snow, snow.settings(), r2, id -> null);
        assertTrue(none.isEmpty() || none.values().stream().allMatch(v -> v == 0), "nobody here: nobody paid");
    }

    @Test
    void outsideTheHubTheTilesAreHiddenAndThereIsNoArena() {
        Fake lilah = player("Lilah");
        assertTrue(snow.tiles(lilah.player).isEmpty(), "no Hub here: no tile");
        assertNull(snow.arena(), "nothing drawn");
        assertEquals(snow.settings().enabled(), snow.configEnabled());
    }
}
