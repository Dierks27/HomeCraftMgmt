package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.sound.Evenings.Game;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hank's memory outlives a restart, and how the television is set does too. */
class EveningTest {

    @Test
    void afterARestartHeGoesOnWhereHeWas() {
        Evening e = Evenings.evening(Evenings.NOON);
        Game g = Evenings.GAMES.get(1);
        Evenings.whole(e, Hank.Talk.NORMAL, List.of(Evenings.GAMES.getFirst()));
        String text = e.text();
        assertTrue(text.length() > 100 && text.length() < 2500 && !text.contains("\n"), text.length() + "");
        Evening back = Evening.parse(text);
        assertEquals(text, back.text());
        assertFalse(back.watched(Evenings.NOON + 60_000), "it is the same evening");
        assertTrue(Evenings.watch(back, Hank.Talk.NORMAL, g, 0).says().stream().noneMatch(s -> s.clip().kind() == Clip.Kind.SIGN_ON), "no second good evening");
    }

    /** A game that is taken up again after a restart begins two plays back: those are not new to him. */
    @Test
    void theLastPlaysAreRemembered() {
        Evening e = Evenings.evening(Evenings.NOON);
        for (int i = 0; i < 30; i++) {
            assertTrue(e.shows("7", "p" + i));
        }
        Evening back = Evening.parse(e.text());
        assertFalse(back.watched(Evenings.NOON + 60_000));
        assertFalse(back.shows("7", "p28") || back.shows("7", "p29"));
        assertTrue(back.shows("7", "p30"));
    }

    /** One may go back a whole game after a restart: what he told then is not new to him. */
    @Test
    void aWholeGameIsRemembered() {
        Evening e = Evenings.evening(Evenings.NOON);
        for (int i = 0; i < 180; i++) {
            e.shows("401873104", "401873104" + i * 21);
        }
        e.shows("7", "p0");
        assertTrue(e.text().length() < 2000, e.text());
        Evening back = Evening.parse(e.text());
        assertEquals(e.text(), back.text());
        assertFalse(back.shows("401873104", "401873104" + 21) || back.shows("7", "p0"));
        assertTrue(back.shows("401873104", "4018731045"));
    }

    @Test
    void rubbishIsAManWithoutAPast() {
        for (String s : new String[]{"", "junk", "1;2;3", "2;0;0;0;0;0;0;0;", "1;a;0;0;0;0;0;0;", "1;0;0;0;0;0;0;0;pick_1", "1;0;0;0;0;0;0;0;pick_1:x,"}) {
            assertEquals(new Evening().text(), Evening.parse(s).text(), s);
        }
    }

    @Test
    void anEveningEndsWhenNobodyWatchedForThreeHours() {
        Evening e = new Evening();
        assertTrue(e.watched(Evenings.NOON));
        assertFalse(e.watched(Evenings.NOON + Evening.APART));
        assertFalse(e.watched(Evenings.NOON + 2 * Evening.APART));
        assertTrue(e.watched(Evenings.NOON + 3 * Evening.APART + 1));
    }

    /** Cut off before one could hear it: he still has to say good evening, and all the rest is as it was. */
    @Test
    void whatWasCutOffIsNotSaid() {
        Clip hello = new Clip("hello", Clip.Kind.SIGN_ON, "hello", 4);
        Evening e = Evenings.evening(Evenings.NOON);
        e.spoke(clip("a"), false);
        for (int i = 0; i < 5; i++) {
            e.shows("g", "p" + i);
        }
        String was = e.text();
        assertTrue(e.fresh());
        e.spoke(hello, true);
        assertFalse(e.fresh());
        e.unspoke();
        assertEquals(was, e.text());
        e.unspoke();
        assertEquals(was, e.text(), "only once");
        e.spoke(clip("a"), false);
        e.shows("g", "p9");
        e.unspoke();
        assertEquals(6, e.silent());
        assertTrue(e.text().contains("a:0,"), e.text());
    }

    /** What he never said comes first, then what he said longest ago; over all evenings. */
    @Test
    void theLinesGoRound() {
        List<Clip> three = List.of(clip("a"), clip("b"), clip("c"));
        Evening e = Evenings.evening(Evenings.NOON);
        StringBuilder said = new StringBuilder();
        for (int day = 0; day < 6; day++) {
            e.watched(Evenings.NOON + day * 86_400_000L);
            e.shows("g", "p" + day);
            Clip c = e.pick(three, "p" + day, Integer.MAX_VALUE);
            e.spoke(c, false);
            said.append(c.id());
        }
        assertEquals(3, said.substring(0, 3).chars().distinct().count());
        assertEquals(said.substring(0, 3), said.substring(3), "in the same order again");
        assertEquals(null, e.pick(List.of(clip(said.substring(5))), "p", Integer.MAX_VALUE), "not twice tonight");
    }

    private static Clip clip(String id) {
        return new Clip(id, Clip.Kind.DRY_ANY, id, 1);
    }

    @Test
    void theKnobs() {
        for (String s : new String[]{null, "", "junk", "on;70;on", "on;x;on;NORMAL", "yes;70;on;NORMAL", "on;70;on;LOUD"}) {
            assertEquals(Knobs.AS_NEW, Knobs.parse(s));
        }
        assertEquals("on;70;on;NORMAL", Knobs.AS_NEW.text());
        Knobs k = Knobs.AS_NEW.volume(35).talk(Hank.Talk.LESS).hank(false).sound(false);
        assertEquals("off;35;off;LESS", k.text());
        assertEquals(k, Knobs.parse(k.text()));
        assertEquals(100, Knobs.parse("on;900;on;MORE").volume());
        assertTrue(k.volume(50).on(), "whoever sets the volume wants to hear it");
        assertEquals("off;25;off;LESS", k.softer(10).text(), "and softer never makes a noise");
        assertTrue(k.talk(Hank.Talk.MORE).hank());
        assertEquals(Hank.Talk.MORE, Hank.Talk.MORE.more());
        assertEquals(Hank.Talk.LESS, Hank.Talk.LESS.less());
        assertTrue(Knobs.AS_NEW.talks().contains("1 play of 6"));
    }
}
