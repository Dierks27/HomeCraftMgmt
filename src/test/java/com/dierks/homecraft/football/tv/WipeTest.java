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
        /** There, but nothing is written on it yet. */
        boolean blank;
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
            glides(now.slots().stream().filter(s -> s.name().startsWith("wipe")).toList(), glide);
        }

        @Override
        public void remove() {
            up = false;
            seen.clear();
        }
    };

    private void glides(List<Slot> slots, int glide) {
        for (Slot s : slots) {
            Seen u = seen.computeIfAbsent(s.name(), n -> new Seen());
            // a player's computer shows a thing, or stops it, a moment before it puts it elsewhere: then it has to be without any width
            assertTrue(s.on() || !u.on || u.to[2] == 0, s.name() + " goes out of step with the others");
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
                u.blank = s.look() instanceof Look.Drawn d && d.letters().isEmpty() || s.look() instanceof Look.Words w && w.text().isEmpty();
            }
            u.on = s.on();
        }
    }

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
        return seen.values().stream().anyMatch(s -> s.on && !s.blank && s.to[2] != 0);
    }

    /** Is there nothing to be seen of the picture, gliding and all? The frame hides its outermost seven hundredths. */
    private boolean covered() {
        Seen s = seen.get("wipe whole");
        if (s == null || !s.on || s.to[2] == 0) {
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
            inside(ticks + 0.5);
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
        double[] edge = edge(2, tick);
        if (edge == null || covered()) {
            return;
        }
        boolean in = edge[4] == 0;
        for (String name : List.of("wipe helmet", "wipe words", "wipe title")) {
            Seen s = seen.get(name);
            if (!s.on) {
                continue;
            }
            double[] a = s.at(tick);
            Look.Words w = slot(name).look() instanceof Look.Words x ? x : null;
            double half = a[2] / 80 * (w != null ? w.text().lines().mapToDouble(Fonts::wide).max().orElse(0) : com.dierks.homecraft.pack.FootballArt.EMBLEM_W / 4.0);
            double top = a[1] + a[3] / 40 * (w != null ? w.text().lines().count() * Fonts.ROW : com.dierks.homecraft.pack.FootballArt.EMBLEM_H / 4.0);
            double near = line(edge, ((in ? a[1] : top) - LOW) / TALL); // the slanted line beside its foot, or beside its top
            if (half > 0.01) {
                assertTrue(in ? a[0] + half <= near : a[0] - half >= near, () -> name + " runs out of the banner: " + a[0] + " " + half + " " + near + (in ? " in" : " out"));
            }
            if (name.endsWith("words")) {
                Seen helmet = seen.get("wipe helmet");
                double[] h = helmet.at(tick);
                assertTrue(half < 0.01 || !helmet.on || h[0] + h[2] / 80 * com.dierks.homecraft.pack.FootballArt.EMBLEM_W / 4.0 <= a[0] - half, "over the helmet");
            }
            if (in && name.endsWith("title")) {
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

    // ---- its slanted edge --------------------------------------------------------------------------------------------

    private static final double LOW = 0.05;
    private static final double TALL = Lens.HIGH - 2 * LOW;
    private static final double LEFT = 0.07;
    private static final double RIGHT = Lens.WIDE - LEFT;
    private static final int COLOURS = 3;

    private static double wide(double[] edge) {
        return edge[2] * com.dierks.homecraft.pack.FootballArt.WIPE_W / 40;
    }

    private static double high(double[] edge) {
        return edge[3] * com.dierks.homecraft.pack.FootballArt.WIPE_H / 40;
    }

    /** Where an edge's one line is at that height, 0 the screen's foot and 1 its top, also where nothing of it can be seen. */
    private static double line(double[] edge, double up) {
        return edge[0] - wide(edge) / 2 + (up - (edge[1] - LOW) / TALL) * Wipe.Pieces.LEAN;
    }

    /** The edge of a colour as it is seen, and fifth 0 for the banner's front or 1 for its end; while pieces take over from others, the foremost. */
    private double[] edge(int colour, double tick) {
        double[] out = null;
        for (String set : List.of(" a", " b")) {
            Seen s = seen.get("wipe edge " + colour + set);
            if (s != null && s.on && !s.blank && s.which >= 0) {
                double[] a = Arrays.copyOf(s.at(tick), 5);
                a[4] = s.which < 3 ? 0 : 1;
                assertEquals(Wipe.Pieces.LEAN * high(a) / TALL, wide(a), 1e-6, "its slope is always the same");
                assertTrue(out == null || a[4] == 0, "two ends of it");
                if (out == null || line(a, 0) > line(out, 0)) {
                    out = a;
                }
            }
        }
        return out;
    }

    /** A rectangle, left, foot, width and height: the full block stands a point over its row's foot. */
    private static double[] block(double[] a) {
        double w = a[2] * 8 / 40;
        return new double[]{a[0] - w / 2, a[1] + a[3] / 40, w, a[3] * 8 / 40};
    }

    /** Nothing of it is ever over the frame, not even what is not seen yet. */
    private void inside(double tick) {
        for (Map.Entry<String, Seen> e : seen.entrySet()) {
            if (!e.getValue().on || e.getValue().to[2] == 0 || !e.getKey().matches("wipe (edge|body|over|whole).*")) {
                continue;
            }
            double[] a = e.getValue().at(tick);
            double[] b = e.getKey().equals("wipe whole") ? a : e.getKey().startsWith("wipe edge") ? new double[]{a[0] - wide(a) / 2, a[1], wide(a), high(a)} : block(a);
            assertTrue(b[2] >= -1e-9 && b[3] >= -1e-9 && b[0] >= LEFT - 1e-6 && b[0] + b[2] <= RIGHT + 1e-6 && b[1] >= LOW - 1e-6 && b[1] + b[3] <= LOW + TALL + 1e-6,
                    () -> e.getKey() + " sticks out: " + Arrays.toString(b));
        }
    }

    /** From where to where one colour covers the screen at that height, as it is painted: the letter has its steps. Without a gap. */
    private double[] covered(int colour, double up, double tick) {
        List<double[]> parts = new ArrayList<>();
        double y = LOW + up * TALL;
        for (Map.Entry<String, Seen> e : seen.entrySet()) {
            Seen s = e.getValue();
            if (!s.on || s.blank || !e.getKey().matches("wipe (edge|body|over) " + colour + " [ab]")) {
                continue;
            }
            double[] a = s.at(tick);
            if (!e.getKey().startsWith("wipe edge")) {
                double[] b = block(a);
                if (y >= b[1] && y <= b[1] + b[3]) {
                    parts.add(new double[]{b[0], b[0] + b[2]});
                }
                continue;
            }
            double in = (y - a[1]) / high(a);
            if (wide(a) > 1e-6 && in >= 0 && in <= 1) {
                double row = Math.floor((1 - Math.min(in, 1 - 1e-9)) * 48);
                double step = Math.ceil(24 * (1 - (row + 0.5) / 48) - 0.5) / 24;
                double x = a[0] - wide(a) / 2;
                parts.add(s.which < 3 ? new double[]{x, x + step * wide(a)} : new double[]{x + step * wide(a), x + wide(a)});
            }
        }
        parts.removeIf(p -> p[1] - p[0] < 1e-6);
        if (parts.isEmpty()) {
            return null;
        }
        parts.sort(java.util.Comparator.comparingDouble(p -> p[0]));
        double end = parts.getFirst()[1];
        for (double[] p : parts) {
            assertTrue(p[0] <= end + 1e-6, "a gap of " + (p[0] - end) + " in colour " + colour);
            end = Math.max(end, p[1]);
        }
        return new double[]{parts.getFirst()[0], end};
    }

    /** Each colour is there from its side up to its line and no farther, at every height; the line cut off by the screen's sides. */
    private boolean edges(double tick, double[] were, int late) {
        double before = 0;
        for (int c = 0; c < COLOURS; c++) {
            double[] a = edge(c, tick);
            if (a == null) {
                return false;
            }
            boolean in = a[4] == 0;
            double now = line(a, 1);
            if (c > 0) {
                double apart = (before - now) * (in ? 1 : -1);
                assertTrue(apart > 0.05 && apart < (late == 2 ? 0.56 : 0.7), "the colours keep their order: " + apart);
            }
            before = now;
            double way = now - were[c];
            assertTrue(Double.isNaN(were[c]) || way >= -1e-6 && way < (late == 1 ? 4 : 1.6), "it moves on, and nowhere at once: " + way);
            were[c] = now;
            for (int i = 0; i < 90; i++) {
                double up = (i + 0.5) / 90;
                double line = Math.max(LEFT, Math.min(RIGHT, line(a, up)));
                double[] is = covered(c, up, tick);
                assertEquals(line, in ? is == null ? LEFT : is[1] : is == null ? RIGHT : is[0], 0.11, "not on its line at " + up); // a step of the letter
                if (is != null) {
                    assertEquals(in ? LEFT : RIGHT, in ? is[0] : is[1], 1e-6, "it reaches back to the side it comes from");
                }
            }
        }
        return true;
    }

    /**
     * One and the same slope from the first moment to the last, for each colour, into a replay and out of it, whichever of two ticks
     * it is drawn at; cut off by the screen's sides and never over them, also when a tick comes late; and no gap in it.
     */
    @Test
    void itsEdgeKeepsItsSlope() {
        Kit kit = Kit.home(new Team("1", "BAL", "Ravens", "Baltimore Ravens", 0, 0));
        for (int kind = 0; kind < 4; kind++) {
            for (int late = 1; late <= 5; late++) { // two is as it should be; one: it catches up and leaves the computers behind
                seen.clear();
                ticks = 0;
                List<Slot> slots = new ArrayList<>();
                Wipe.Pieces pieces = new Wipe.Pieces(n -> {
                    slots.add(new Slot(n));
                    return slots.getLast();
                });
                Wipe w = kind < 2 ? Wipe.into(kit, "INSTANT REPLAY") : Wipe.back(kit, "LIVE");
                if (kind % 2 == 1) {
                    w.tick(0.05);
                }
                double[] were = {Double.NaN, Double.NaN, Double.NaN};
                int[] moments = new int[2];
                int full = 0;
                int changed = -1;
                while (!w.over()) {
                    pieces.at(w);
                    glides(slots, 3);
                    assertTrue(changed < 0 || changed++ > 1 || covered(), "uncovered too soon");
                    if (covered()) {
                        Arrays.fill(were, Double.NaN);
                    }
                    for (int i = 0; i < 6 * late; i++) { // as the player's computer draws it between two ticks
                        double at = ticks + i / 6.0;
                        inside(at);
                        if (!covered() && edges(at, were, late)) {
                            moments[w.shut() ? 0 : 1]++;
                        }
                    }
                    for (int i = 0; i < 2; i++) {
                        w.tick(0.05);
                        if (w.covers()) {
                            assertTrue(full >= 1 && covered(), "covered for " + full);
                            w.changed();
                            changed = 0;
                        }
                    }
                    ticks += late; // the server takes longer now and then
                    full = covered() ? full + 1 : 0;
                }
                for (int i = 0; i < 2; i++) {
                    pieces.at(w);
                    glides(slots, 3);
                    assertFalse(piece());
                }
                for (Slot s : slots) {
                    assertFalse(s.on(), s.name());
                }
                assertEquals(5 * 6 * late, moments[0], "half a second in");
                assertEquals(5 * 6 * late, moments[1], "and half a second out");
            }
        }
    }

    /** Somebody comes in in the middle of it: all of it is there, and goes off as ever. */
    @Test
    void whoComesInTheMiddleSeesItWhole() {
        Wipe w = Wipe.into(Kit.home(new Team("1", "BAL", "Ravens", "Baltimore Ravens", 0, 0)), "INSTANT REPLAY");
        for (int i = 0; i < 18; i++) {
            w.tick(0.05);
        }
        for (boolean changed : new boolean[]{false, true}) {
            seen.clear();
            List<Slot> slots = new ArrayList<>();
            Wipe.Pieces pieces = new Wipe.Pieces(n -> {
                slots.add(new Slot(n));
                return slots.getLast();
            });
            if (changed) {
                w.changed();
            }
            pieces.at(w);
            glides(slots, 0);
            assertTrue(covered());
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
            boolean blank = s.look() instanceof Look.Drawn d && d.letters().isEmpty() || s.look() instanceof Look.Words x && x.text().isEmpty();
            assertTrue(!s.on() || blank || Math.abs(s.w()) < 1e-9, s.name());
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
