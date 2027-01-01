package com.dierks.homecraft.games;

import com.dierks.homecraft.games.GamesKit.Fake;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.group.GroupSettings;
import com.dierks.homecraft.games.group.Groups;
import com.dierks.homecraft.games.group.PlayTogether;
import com.dierks.homecraft.games.hideout.HideOutside;
import com.dierks.homecraft.games.hideout.OutGroup;
import com.dierks.homecraft.games.hideout.OutSettings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who of a group is in a round outside: whoever tapped "Not this one" is in none, and whoever is far away is waited for. */
class HideOutsideGroupTest {

    private Host host;
    private GamesService games;
    private PlayTogether together;
    private HideOutside out;
    private final Map<UUID, Player> online = new HashMap<>();
    private final Map<UUID, Double> at = new HashMap<>();
    private final World home = GamesKit.world("world");

    private Player standing(Fake f, double x) {
        at.put(f.id, x);
        Player p = (Player) Proxy.newProxyInstance(GamesKit.class.getClassLoader(), new Class<?>[]{Player.class},
                (pr, m, a) -> switch (m.getName()) {
                    case "getLocation" -> new Location(home, at.get(f.id), 64, 0);
                    case "getWorld" -> home;
                    case "isOnline" -> true;
                    case "equals" -> a[0] instanceof Player q && q.getUniqueId().equals(f.id);
                    case "hashCode" -> f.id.hashCode();
                    default -> f.invoke(pr, m, a);
                });
        online.put(f.id, p);
        host.online.put(f.id, p);
        together.onJoin(p);
        return p;
    }

    private static void server(Object s) throws Exception {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, s);
    }

    @BeforeEach
    void up() throws Exception {
        host = new Host(GamesKit.at(2026, 12, 22, 17, 0));
        host.parlorKept = new HashMap<>();
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, 60), "group", GroupSettings.defaults(),
                "hide_outside", OutSettings.defaults());
        games = GamesKit.service(host, List.of(PlayTogether.SPEC, HideOutside.SPEC));
        together = (PlayTogether) games.game("group");
        out = (HideOutside) games.game("hide_outside");
        server(Proxy.newProxyInstance(GamesKit.class.getClassLoader(), new Class<?>[]{Server.class},
                (pr, m, a) -> m.getName().equals("getPlayer") && a[0] instanceof UUID id ? online.get(id) : null));
    }

    @AfterEach
    void down() throws Exception {
        server(null);
        host.connection.close();
    }

    private static List<String> names(List<Player> all) {
        return all.stream().map(Player::getName).toList();
    }

    @Test
    void whoSitsItOutIsInNoneOfItsRounds() {
        Fake dadF = new Fake("Dad");
        Fake samF = new Fake("Sam");
        Fake calF = new Fake("Cal");
        Player dad = standing(dadF, 0);
        Player sam = standing(samF, 5);
        Player cal = standing(calF, 3);
        together.ask(dad, sam);
        together.answer(sam, true);
        together.ask(dad, cal);
        together.answer(cal, true);
        together.setPick(dadF.id, new Groups.Pick("HIDE_OUT", "hide_outside", "", "Hide and Seek Outside"));
        together.go(dad);
        together.notThisOne(sam);
        List<UUID> coming = together.group(dadF.id).coming();
        assertFalse(coming.contains(samF.id));
        List<UUID> sitOut = new java.util.ArrayList<>(together.members(dadF.id));
        sitOut.removeAll(coming);
        OutGroup.again(games, dad, sitOut); // no server world here to play in; who sits out is kept all the same
        assertEquals(List.of("Dad", "Cal"), names(out.everybody(dad)));
        assertEquals(List.of(), names(out.awaited(dad)), "nor is he waited for");
    }

    @Test
    void whoIsFarAwayIsWaitedForUntilTheLeaderSaysOtherwise() {
        Fake dadF = new Fake("Dad");
        Fake annaF = new Fake("Anna");
        Player dad = standing(dadF, 0);
        Player anna = standing(annaF, 27);
        together.ask(dad, anna);
        together.answer(anna, true);
        assertTrue(out.near(dad, anna), "anywhere in the playground is near enough");
        assertEquals(List.of(), names(out.awaited(dad)));
        at.put(annaF.id, 42.0);
        assertEquals(List.of("Anna"), names(out.awaited(dad)));
        out.waitFor(dad, anna);
        assertEquals(List.of(), names(out.awaited(dad)), "the leader said: without her");
        at.put(annaF.id, 10.0);
        assertEquals(List.of(), names(out.awaited(dad)));
        at.put(annaF.id, 42.0);
        assertEquals(List.of("Anna"), names(out.awaited(dad)), "she was here since: waited for again");
    }

    private Object call(String name, Object... args) throws Exception {
        for (java.lang.reflect.Method m : HideOutside.class.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(out, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    @Test
    void whoHitsAfterARoundCanBeHitAgain() throws Exception {
        UUID anna = new UUID(0, 9);
        assertEquals(false, call("spared", anna));
        call("release", anna, null); // her round is over
        assertEquals(true, call("spared", anna));
        call("hits", anna);
        assertEquals(false, call("spared", anna), "no shield for whoever hits");
    }
}
