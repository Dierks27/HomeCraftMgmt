package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Show;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The banner round an instant replay, on a screen that glides as a player's computer does: a real game comes in as it did that evening. */
class WipeTest {

    private static final String ID = "401873104";
    private static final long KICKOFF = Instant.parse("2026-12-06T21:05:00Z").toEpochMilli();

    /** One thing as it is seen: on the way from where it was to where it was sent. */
    private static final class Seen {
        boolean on;
        int which;
        double[] from = new double[4];
        double[] to = new double[4];
        int since;
        int glide;

        double[] at(double tick) {
            double part = glide <= 0 ? 1 : Math.min(1, (tick - since) / glide);
            double[] out = new double[4];
            for (int i = 0; i < 4; i++) {
                out[i] = from[i] + (to[i] - from[i]) * part;
            }
            return out;
        }
    }

    private final Map<String, Seen> seen = new HashMap<>();
    private Picture picture;
    private int ticks;
    private boolean up;

    private final Screen screen = new Screen() {
        @Override
        public TvStage.Wall wall() {
            return new TvStage.Wall(null, 0, 0, 0, 90f, 11, 6);
        }

        @Override
        public boolean alive() {
            return true;
        }

        @Override
        public void raise(Picture now) {
            up = true;
            seen.clear();
        }

        @Override
        public void viewers(Collection<? extends Player> now) {
        }

        @Override
        public void draw(Picture now, int glide) {
            picture = now;
            for (Slot s : now.slots()) {
                if (!s.name().startsWith("wipe")) {
                    continue;
                }
                Seen u = seen.computeIfAbsent(s.name(), n -> new Seen());
                if (s.on()) {
                    boolean jump = glide <= 0 || !u.on || u.which != s.which();
                    double[] to = {s.x(), s.y(), s.w(), s.h()};
                    if (jump || !Arrays.equals(to, u.to)) { // what stays is not sent again
                        u.from = jump ? to : u.at(ticks);
                        u.to = to;
                        u.since = ticks;
                        u.glide = jump ? 0 : glide;
                    }
                    u.which = s.which();
                }
                u.on = s.on();
            }
        }

        @Override
        public void remove() {
            up = false;
            seen.clear();
        }
    };

    @TempDir
    Path folder;
    private long now = KICKOFF + 86_400_000L * 20;
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private final List<Double> whooshes = new ArrayList<>();
    private int silences;
    private FootballTv tv;
    private static final Player DAD = (Player) Proxy.newProxyInstance(WipeTest.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> null);

    @BeforeEach
    void theTelevision() {
        tv = new FootballTv(waiting::add, Logger.getLogger("football test"), folder, new Sounds() {
            @Override
            public void hear(Collection<? extends Player> now, TvStage.Wall wall) {
                silences += now.isEmpty() ? 1 : 0;
            }

            @Override
            public double begins(Tape tape, int index, Show show, double from, int round) {
                return from;
            }

            @Override
            public void at(double t) {
            }

            @Override
            public void whoosh(double loud) {
                whooshes.add(loud);
            }

            @Override
            public void cut() {
            }

            @Override
            public String words() {
                return "";
            }
        }, (feed, team) -> new FootballFeed.Answer<>(Roster.NOBODY, FootballFeed.Mood.GOOD, "", 0));
        tv.clock = () -> now;
    }

    private void live(int from) throws IOException {
        Files.createDirectories(folder.resolve("live"));
        try (InputStream in = WipeTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz")) {
            Files.write(folder.resolve("live/" + ID + ".json.gz"), in.readAllBytes());
        }
        Files.writeString(folder.resolve("live/begin.txt"), "" + from);
        tv.watch(ID, ZoneId.of("America/Chicago"), false, "", s -> {
        });
    }

    private void tick(boolean there) {
        now += 50;
        ticks++;
        tv.tick(there ? List.of(DAD) : List.of(), () -> screen);
        while (!waiting.isEmpty()) {
            waiting.poll().run();
        }
    }

    private boolean piece() {
        return seen.values().stream().anyMatch(s -> s.on);
    }

    /** Is there nothing to be seen of the picture, gliding and all? The frame hides its outermost seven hundredths. */
    private boolean covered() {
        Seen s = seen.get("wipe 2");
        if (s == null || !s.on) {
            return false;
        }
        double[] a = s.at(ticks);
        return a[0] <= 0.075 && a[1] <= 0.055 && a[0] + a[2] >= Lens.WIDE - 0.08 && a[1] + a[3] >= Lens.HIGH - 0.055;
    }

    /** Until a banner sets out. */
    private void untilItSweeps(boolean into) {
        for (int i = 0; i < 20 * 60 * 40; i++) {
            Wipe was = tv.live().wipe();
            tick(true);
            if (was == null && tv.live().wipe() != null && tv.live().again() != into) {
                return;
            }
        }
        throw new AssertionError("no replay in all that time");
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) {
            tick(true);
        }
    }

    @Test
    void theSceneChangesBehindItAndNobodySeesIt() throws IOException {
        live(-30);
        Object scene = null;
        boolean was = false;
        int changes = 0;
        int others = 0;
        int covering = 0;
        int sweeps = 0;
        int whole = 0;
        int wait = -1;
        Wipe last = null;
        double at = 0;
        Show before = null;
        for (int i = 0; i < 20 * 60 * 100; i++) {
            tick(true);
            LiveShow show = tv.live();
            if (show.wipe() != null && show.wipe() != last) {
                sweeps++;
                last = show.wipe();
            }
            covering = covered() ? covering + 1 : 0;
            if (wait >= 0 && wait++ < 3) { // the new scene is drawn by then, and nothing of it has been seen
                assertTrue(covered(), "uncovered too soon");
            }
            if (show.ready() != null && show.ready().show() != scene) {
                boolean is = show.again();
                if (is != was) {
                    changes++;
                    assertTrue(covering >= 4, "the change is seen: covered for " + covering + " ticks");
                    wait = 0;
                    if (was) { // as long as ever
                        double end = Math.min(before.overAt() + 3, before.extraAt() > 0 ? before.extraAt() : before.length() + 1);
                        assertEquals(end, at, 0.11, "a replay's end");
                    }
                } else if (scene != null) {
                    others++;
                    assertFalse(piece(), "a banner for an ordinary play");
                }
                scene = show.ready().show();
                was = is;
            }
            at = show.at();
            before = show.ready() == null ? null : show.ready().show();
            whole = piece() ? whole + 1 : 0;
            assertTrue(whole < 20 * 2.3, "it hangs there");
            for (Map.Entry<String, Seen> e : seen.entrySet()) {
                if (e.getValue().on && e.getKey().matches("wipe \\d")) {
                    double[] a = e.getValue().at(ticks + 0.5);
                    assertTrue(a[0] >= 0.06 && a[0] + a[2] <= Lens.WIDE - 0.06 && a[2] >= 0, e.getKey() + " sticks out");
                }
                if (e.getValue().on && e.getKey().startsWith("wipe edge")) {
                    double[] a = e.getValue().at(ticks + 0.5);
                    double half = a[2] * com.dierks.homecraft.pack.FootballArt.WIPE_W / 80;
                    assertTrue(a[0] - half >= 0.05 && a[0] + half <= Lens.WIDE - 0.05, e.getKey() + " sticks out");
                }
            }
            for (int third = 0; third < 3; third++) {
                written(ticks + third / 3.0);
            }
        }
        assertTrue(changes >= 6 && changes == sweeps, changes + " changes, " + sweeps + " banners");
        assertTrue(others > 100, "scenes " + others);
        assertEquals(2 * sweeps, whooshes.size(), "heard as it comes and as it goes");
    }

    @Test
    void whatItSays() throws IOException {
        live(-30);
        untilItSweeps(true);
        ticks(18);
        assertTrue(covered());
        assertEquals("INSTANT\nREPLAY", says());
        assertEquals("HOMECRAFT FOOTBALL", ((Look.Words) slot("wipe title").look()).text());
        untilItSweeps(false);
        ticks(13);
        assertTrue(covered());
        assertEquals("LIVE", says());
        for (int i = 0; i < 20 * 60 * 90 && (tv.live().card() == null || !tv.live().card().title().equals("Halftime")); i++) {
            tick(true);
        }
        untilItSweeps(true);
        ticks(18);
        assertEquals("FIRST\nHALF", says());
        untilItSweeps(false);
        ticks(13);
        assertEquals("HALFTIME", says());
    }

    /** What is written on the banner never lies on the picture before it or behind it, and the small title is whole or not there. */
    private void written(double tick) {
        Seen edge = seen.get("wipe edge 2");
        if (edge == null || !edge.on) {
            return;
        }
        double[] e = edge.at(tick);
        double lean = e[2] * com.dierks.homecraft.pack.FootballArt.WIPE_W / 80;
        for (String name : List.of("wipe helmet", "wipe words", "wipe title")) {
            Seen s = seen.get(name);
            if (!s.on) {
                continue;
            }
            double[] a = s.at(tick);
            double half = a[2] / 80 * (slot(name).look() instanceof Look.Words w ? w.text().lines().mapToDouble(Fonts::wide).max().orElse(0)
                    : com.dierks.homecraft.pack.FootballArt.EMBLEM_W / 4.0);
            if (half > 0.01) {
                assertTrue(edge.which == 0 ? a[0] + half <= e[0] - lean : a[0] - half >= e[0] + lean, name + " runs out of the banner");
            }
            if (name.endsWith("words")) {
                Seen helmet = seen.get("wipe helmet");
                double[] h = helmet.at(tick);
                assertTrue(half < 0.01 || !helmet.on || h[0] + h[2] / 80 * com.dierks.homecraft.pack.FootballArt.EMBLEM_W / 4.0 <= a[0] - half, "over the helmet");
            }
            if (edge.which == 0 && name.endsWith("title")) {
                assertEquals(a[3], a[2], 1e-6, "squeezed");
            }
        }
    }

    private Slot slot(String name) {
        return picture.slots().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
    }

    private String says() {
        Slot s = slot("wipe words");
        return s.on() ? ((Look.Words) s.look()).text() : "";
    }

    /** At any moment of it, coming or going: he stops it, goes back, asks for live, leaves, or switches it off. */
    @Test
    void nothingOfItIsLeftBehind() throws IOException {
        for (boolean into : new boolean[]{true, false}) {
            for (int moment : new int[]{1, 6, 14, 20, 24, 30}) {
                for (int what = 0; what < 5; what++) {
                    String about = "case " + what + " at " + moment + (into ? " into" : " back");
                    live(900);
                    untilItSweeps(into);
                    ticks(moment);
                    switch (what) {
                        case 0 -> {
                            assertTrue(tv.pause(true));
                            ticks(2);
                            assertFalse(piece(), about);
                            assertEquals(into, tv.live().again(), about + ": what was to come is there");
                            ticks(40);
                            assertEquals("PAUSED", tv.live().badge().text());
                            tv.pause(false);
                        }
                        case 1 -> {
                            assertTrue(tv.back(Deck.By.PLAY, 0));
                            ticks(3);
                            assertFalse(piece() || tv.live().again(), about);
                            assertEquals("the", tv.live().heading().split(" ")[0]);
                        }
                        case 2 -> {
                            tv.back(Deck.By.SCORE, 0);
                            ticks(1);
                            assertTrue(tv.goLive());
                            ticks(3);
                            assertFalse(piece(), about);
                        }
                        case 3 -> {
                            tick(false);
                            assertFalse(up || piece(), about);
                            for (int i = 0; i < 20 * 40; i++) { // nobody there for longer than it goes on
                                tick(false);
                            }
                            ticks(3);
                            assertTrue(up && !piece(), about);
                            assertNull(tv.live().wipe());
                        }
                        default -> {
                            tv.stop();
                            assertFalse(up || piece(), about);
                            assertTrue(silences > 0);
                            tv.show(ID, 5, "", s -> {
                            });
                            continue;
                        }
                    }
                    int was = tv.live().index();
                    for (int i = 0; i < 20 * 60 * 6 && tv.live().index() <= was; i++) {
                        tick(true);
                    }
                    assertTrue(tv.live().index() > was, about + ": and it goes on");
                }
            }
        }
    }

    /** Before it sets out there is nothing of it, not even a thin line at the screen's edge. */
    @Test
    void nothingFlickersBeforeIt() {
        List<Slot> slots = new ArrayList<>();
        Wipe.Pieces pieces = new Wipe.Pieces(n -> {
            slots.add(new Slot(n));
            return slots.getLast();
        });
        Wipe w = Wipe.into(Kit.home(new Team("1", "CIN", "Bengals", "Cincinnati Bengals", 0, 0)), "INSTANT REPLAY");
        w.tick(0.05);
        pieces.at(w);
        for (Slot s : slots) {
            assertTrue(!s.on() || Math.abs(s.w()) < 1e-9, s.name());
        }
    }

    /** It can't stay longer than a few seconds, whatever becomes of the scene behind it. */
    @Test
    void withNothingToChangeToItGoesAway() {
        Wipe w = Wipe.into(Kit.home(new Team("1", "CIN", "Bengals", "Cincinnati Bengals", 0, 0)), "INSTANT REPLAY");
        int n = 0;
        while (!w.over() && n < 200) {
            w.tick(0.05);
            n++;
            if (w.shut() && w.late()) {
                w.changed();
            }
        }
        assertTrue(n < 20 * 5, n + " ticks");
        assertNotNull(w);
    }
}
