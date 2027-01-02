package com.dierks.homecraft.football.sound;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.sound.Evenings.Game;
import com.dierks.homecraft.football.tv.TvStage;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who is sent what, and when it stops. */
class SpeakerTest {

    private record Sent(long at, String name, SoundCategory slider, float volume, long seed, Location from, Object on) {
    }

    /** A player who writes down what he hears. */
    private final class Somebody {
        final UUID id = UUID.randomUUID();
        final List<Sent> heard = new ArrayList<>();
        final List<String> stopped = new ArrayList<>();
        final Player player = (Player) Proxy.newProxyInstance(SpeakerTest.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> switch (m.getName()) {
            case "getUniqueId" -> id;
            case "playSound" -> {
                heard.add(new Sent(now, ((String) a[1]).substring(Speaker.NAME.length()), (SoundCategory) a[2], (float) a[3], (long) a[5], a[0] instanceof Location l ? l : null, a[0]));
                yield null;
            }
            case "stopSound" -> {
                stopped.add(((String) a[0]).substring(Speaker.NAME.length()));
                yield null;
            }
            case "hashCode" -> id.hashCode();
            case "equals" -> p == a[0];
            default -> null;
        });

        List<Sent> of(String name) {
            return heard.stream().filter(s -> s.name.startsWith(name)).toList();
        }
    }

    private static final TvStage.Wall WALL = new TvStage.Wall(null, 100, 60, 200, 90f, 11, 6);

    private long now = Evenings.NOON;
    private boolean pack = true;
    private final List<String> kept = new ArrayList<>();
    private final Speaker speaker = new Speaker(() -> now, p -> pack, Clips.written(), kept::add);
    private final Somebody dad = new Somebody();
    private final Somebody mum = new Somebody();

    private void ticks(int n, Somebody... in) {
        for (int i = 0; i < n; i++) {
            now += 50;
            speaker.hear(java.util.Arrays.stream(in).map(s -> s.player).toList(), WALL);
        }
    }

    /** A whole showing as the television goes through it. */
    private double showing(Game g, int i, int round, Somebody... in) {
        ticks(1, in);
        double t = speaker.begins(g.tape(), i, g.shows().get(i), g.play(i).kind().acted() ? Math.max(0, g.shows().get(i).breaksAt()) : -1.2, round);
        double from = t;
        for (; t < g.shows().get(i).length() + 4; t += 0.1) {
            speaker.at(t);
            ticks(2, in);
        }
        return from;
    }

    @Test
    void theMurmurHasNoGap() {
        ticks(20 * 60, dad);
        List<Sent> bed = dad.of("bed");
        assertEquals(6, bed.size());
        for (int i = 1; i < bed.size(); i++) {
            assertEquals(Speaker.BED_EVERY, bed.get(i).at - bed.get(i - 1).at, 50);
        }
        ticks(1, dad, mum);
        assertEquals(1, mum.of("bed").size(), "whoever comes in hears it at once");
        assertEquals(99, bed.getFirst().from.getX(), 1e-9, "a step before the wall, which looks west");
        assertEquals(SoundCategory.RECORDS, bed.getFirst().slider);
        assertEquals(0.7f, bed.getFirst().volume, 1e-6);
    }

    /** In the stands he has the sound with him: nothing breaks off or begins twice as he changes his seat, and it is silent as he leaves. */
    @Test
    void whoIsElsewhereHasItWithHim() {
        boolean[] out = {true};
        speaker.out(p -> out[0] && p == dad.player);
        ticks(20 * 30, dad, mum);
        assertEquals(3, dad.of("bed").size());
        assertTrue(dad.heard.stream().allMatch(s -> s.on == dad.player));
        assertTrue(mum.heard.stream().allMatch(s -> s.from != null), "she sits before the screen");
        assertEquals(mum.of("bed").getFirst().volume, dad.of("bed").getFirst().volume);
        speaker.whoosh(0.5);
        assertEquals(1, dad.of("whoosh").size());
        out[0] = false; // back to the bar: what sounds goes on with him, the next comes from the screen again
        ticks(20 * 10, dad, mum);
        assertTrue(dad.stopped.isEmpty());
        assertEquals(mum.of("bed").size(), dad.of("bed").size());
        assertTrue(dad.of("bed").getLast().from != null);
        ticks(1, mum);
        assertTrue(dad.stopped.contains("bed"), "and gone is gone");
    }

    /** The banner round a replay: as loud as the room is set, to everybody the same, and with the sound off nothing. */
    @Test
    void theWhoosh() {
        ticks(1, dad, mum);
        speaker.whoosh(0.5);
        assertEquals(0.35f, dad.of("whoosh").getFirst().volume, 1e-6);
        assertEquals(SoundCategory.RECORDS, dad.of("whoosh").getFirst().slider);
        assertEquals(dad.of("whoosh").getFirst().seed, mum.of("whoosh").getFirst().seed);
        speaker.cut();
        assertTrue(dad.stopped.contains("whoosh") && !dad.stopped.contains("bed"), dad.stopped.toString());
        speaker.turn(speaker.knobs().sound(false));
        ticks(1, dad, mum);
        speaker.whoosh(1);
        assertEquals(1, dad.of("whoosh").size());
    }

    @Test
    void whoLeavesHearsNothingMoreAndNobodyElseEverDoes() {
        Game g = Evenings.GAMES.getFirst();
        ticks(1, dad, mum);
        double from = speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1);
        speaker.at(from + 1);
        assertEquals("hank.sign_on_1", dad.of("hank").getFirst().name);
        assertFalse(speaker.words().isEmpty());
        assertEquals(dad.of("hank").getFirst().seed, mum.of("hank").getFirst().seed, "both hear the same");
        int before = mum.heard.size();
        ticks(1, dad);
        assertTrue(mum.stopped.containsAll(List.of("bed", "hank.sign_on_1")), mum.stopped.toString());
        speaker.at(100);
        ticks(300, dad);
        assertEquals(before, mum.heard.size());
        assertEquals(List.of(), dad.stopped);
        ticks(1);
        assertTrue(dad.stopped.contains("bed"));
        assertEquals("", speaker.words());
        int all = dad.heard.size();
        speaker.at(200);
        ticks(300);
        assertEquals(all, dad.heard.size());
        assertTrue(kept.getLast().contains("sign_on_1:"));
    }

    @Test
    void heSpeaksOnlyTheFirstTime() {
        Game g = Evenings.GAMES.getFirst();
        double from = showing(g, 0, 1, dad);
        assertEquals(1, dad.of("hank").size());
        assertEquals(SoundCategory.VOICE, dad.of("hank").getFirst().slider);
        float kick = dad.of("kick").getFirst().volume;
        assertTrue(from <= 0);
        dad.heard.clear();
        showing(g, 0, 2, dad);
        assertEquals(List.of(), dad.of("hank"));
        assertEquals(kick * 0.6f, dad.of("kick").getFirst().volume, 1e-5);
    }

    /** The caption is there while he speaks and a moment longer. */
    @Test
    void theCaptionGoesWithHisVoice() {
        Game g = Evenings.GAMES.getFirst();
        ticks(1, dad);
        speaker.at(speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1) + 0.5);
        Clip clip = Clips.written().stream().filter(c -> c.id().equals("sign_on_1")).findFirst().orElseThrow();
        assertEquals(clip.words(), speaker.words());
        now += (long) (clip.seconds() * 1000) + Speaker.READ - 1;
        assertEquals(clip.words(), speaker.words());
        now += 1;
        assertEquals("", speaker.words());
    }

    @Test
    void anotherPlayCutsTheOldOneButNotTheMurmur() {
        Game g = Evenings.GAMES.getFirst();
        ticks(1, dad);
        speaker.at(speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1) + 0.5);
        speaker.cut();
        assertTrue(dad.stopped.contains("hank.sign_on_1") && !dad.stopped.contains("bed"), dad.stopped.toString());
        assertEquals("", speaker.words());
        int n = dad.heard.size();
        speaker.at(50);
        assertEquals(n, dad.heard.size());
    }

    /** Typed the wrong play, or out of the door and back: good evening is still to come. Heard nearly to its end it is said. */
    @Test
    void aSignOnThatWasCutOffComesAgain() {
        Game g = Evenings.GAMES.getFirst();
        for (int way = 0; way < 4; way++) {
            dad.heard.clear();
            now += Evening.APART + 1;
            ticks(1, dad);
            speaker.at(speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1) + 0.5);
            assertEquals(1, dad.of("hank.sign_on").size());
            ticks(way == 3 ? 80 : 20, dad);
            if (way == 1) {
                ticks(1);
            } else if (way == 2) {
                speaker.test();
            } else {
                speaker.cut();
            }
            ticks(300, dad);
            speaker.at(speaker.begins(g.tape(), 1, g.shows().get(1), 0, 1) + 0.5);
            assertEquals(way == 3 ? 1 : 2, dad.of("hank.sign_on").size(), "way " + way);
            speaker.cut();
        }
    }

    /** Whoever tries the volume in the middle of a play hears the rest of it afterwards. */
    @Test
    void thePlayGoesOnAfterTheTest() {
        Game g = Evenings.GAMES.getFirst();
        Show show = g.shows().get(1);
        ticks(1, dad);
        double from = speaker.begins(g.tape(), 1, show, 0, 2);
        speaker.at(from);
        speaker.test();
        dad.heard.clear();
        for (double t = from; t < from + 12; t += 0.1) { // the picture stands still for it here, as it were
            ticks(2, dad);
        }
        assertFalse(speaker.testing());
        dad.heard.clear();
        speaker.at(show.length());
        assertTrue(dad.heard.stream().anyMatch(s -> !s.name.equals("bed")), dad.heard.toString());
    }

    @Test
    void theKnobsAreHeardAtOnce() {
        Game g = Evenings.GAMES.getFirst();
        ticks(1, dad);
        speaker.at(speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1) + 0.5);
        speaker.turn(speaker.knobs().hank(false));
        assertEquals(List.of("hank.sign_on_1"), dad.stopped);
        speaker.turn(speaker.knobs().volume(20));
        ticks(1, dad);
        assertEquals(0.2f, dad.of("bed").getLast().volume, 1e-6);
        assertEquals(2, dad.of("bed").size());
        speaker.turn(speaker.knobs().sound(false));
        ticks(300, dad);
        assertEquals(2, dad.of("bed").size());
        speaker.turn(speaker.knobs().sound(true));
        ticks(1, dad);
        assertEquals(3, dad.of("bed").size());
        showing(g, 1, 1, dad);
        assertEquals(1, dad.of("hank").size(), "he is still off");
    }

    /** Without the pack there is nothing to hear, but the words are there; once it is loaded the murmur comes. */
    @Test
    void withoutThePackOnlyTheCaption() {
        pack = false;
        Game g = Evenings.GAMES.getFirst();
        ticks(1, dad);
        speaker.at(speaker.begins(g.tape(), 0, g.shows().getFirst(), 0, 1) + 0.5);
        assertEquals(List.of(), dad.heard);
        assertFalse(speaker.words().isEmpty());
        pack = true;
        ticks(21, dad);
        assertEquals(1, dad.of("bed").size());
    }

    @Test
    void theTestNeedsNoPicture() {
        String words = speaker.test();
        assertEquals("Touchdown, Bengals!", words);
        assertTrue(speaker.testing());
        ticks(59, dad);
        assertEquals(1, dad.heard.size());
        ticks(5, dad);
        assertEquals(List.of("bed", "roar_call", "hank.td_cin"), dad.heard.stream().map(s -> s.name).toList());
        assertEquals(words, speaker.words());
        ticks(200, dad);
        assertFalse(speaker.testing());
        assertEquals(List.of(), kept, "that was no evening");
    }

    /** After a restart he does not say good evening again. */
    @Test
    void theEveningIsWrittenDown() {
        Game g = Evenings.GAMES.getFirst();
        showing(g, 0, 1, dad);
        Speaker after = new Speaker(() -> now, p -> true, Clips.written(), kept::add);
        after.remember("on;40;on;LESS", kept.getLast());
        assertEquals(new Knobs(true, 40, true, Hank.Talk.LESS), after.knobs());
        after.hear(List.of(dad.player), WALL);
        dad.heard.clear();
        after.at(after.begins(g.tape(), 1, g.shows().get(1), 0, 1) + 1);
        assertEquals(List.of(), dad.of("hank"));
    }

    private boolean talking() {
        List<Sent> all = dad.of("hank.");
        return !all.isEmpty() && now < all.getLast().at + 1000 * Clips.written().stream().filter(c -> c.id().equals(all.getLast().name.substring(5))).findFirst().orElseThrow().seconds();
    }

    /** A whole game: he is never cut off by himself, and never talks over a snap. */
    @Test
    void aWholeGameWithNext() {
        Game g = Evenings.GAMES.get(1);
        for (int i = 0; i < g.shows().size(); i++) {
            Play p = g.play(i);
            if (!p.kind().acted()) {
                continue;
            }
            ticks(1, dad);
            double t = speaker.begins(g.tape(), i, g.shows().get(i), Math.max(0, g.shows().get(i).breaksAt()), 1);
            for (; t < g.shows().get(i).overAt() + 1.2; t += 0.1) {
                int n = dad.of("hank.").size();
                boolean busy = talking();
                speaker.at(t);
                boolean begins = dad.of("hank.").size() > n;
                assertFalse(begins && busy, "over himself: " + p.text());
                assertTrue(Math.abs(t - g.shows().get(i).snapAt()) > 0.06 || !talking(), "over the snap: " + speaker.words());
                ticks(2, dad);
            }
        }
        assertTrue(dad.of("hank.").size() > 10);
        assertEquals(List.of(), dad.stopped, "nobody was cut off");
    }
}
