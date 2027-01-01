package com.dierks.homecraft.games.clubhouse;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The round's line over the hot bar, and an answer that isn't the round's standing on it for a moment. */
class HideShowLineTest {

    private final UUID id = new UUID(0, 4);
    private final HideShow show = new HideShow(null, null);
    private String reads = "";
    private final Player p = (Player) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Player.class},
            (pr, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> id;
                case "sendActionBar" -> {
                    reads = PlainTextComponentSerializer.plainText().serialize((Component) a[0]);
                    yield null;
                }
                case "hasPotionEffect" -> false;
                default -> null;
            });

    private static void server(Object s) throws Exception {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, s);
    }

    @BeforeEach
    void up() throws Exception {
        server(Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Server.class},
                (pr, m, a) -> m.getName().equals("getPlayer") ? p : null));
    }

    @AfterEach
    void down() throws Exception {
        server(null);
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) {
            show.tick();
        }
    }

    private boolean plays() {
        return show.aside(p, line -> Component.text(line + "|waits"));
    }

    @Test
    void theCountGoesOnUnderAnAnswerAndTheAnswerGoes() {
        show.bar(p, "&aHide! &f12");
        assertEquals("Hide! 12", reads);
        assertTrue(plays());
        assertEquals("&aHide! &f12|waits", reads);
        ticks(20);
        show.bar(p, "&aHide! &f11");
        assertEquals("&aHide! &f11|waits", reads);
        assertFalse(plays(), "once until it is gone, however often the flute is played");
        ticks(20);
        show.bar(p, "&aHide! &f10");
        ticks(20);
        assertEquals("Hide! 10", reads, "after three seconds the round's line is bare again");
        assertTrue(plays());
    }

    @Test
    void whoCountsHasNoLineAndAnOldOneIsntToldAgain() {
        assertTrue(plays());
        assertEquals("|waits", reads);
        ticks(60);
        assertEquals("", reads);
        show.bar(p, "&f0:03");
        ticks(40); // the cheering: no line any more
        assertTrue(plays());
        assertEquals("|waits", reads);
    }

    @Test
    void theRoundTakesItBackWithEverythingElse() {
        show.bar(p, "&aHide! &f12");
        plays();
        show.release(id, p);
        show.bar(p, "&aHide! &f30");
        assertEquals("Hide! 30", reads);
    }
}
