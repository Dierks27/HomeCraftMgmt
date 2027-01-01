package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.sound.Clip;
import com.dierks.homecraft.football.sound.Clips;
import com.dierks.homecraft.football.sound.Noise;
import com.dierks.homecraft.football.sound.Speaker;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stadium and Hank in a game that goes on by itself: a real game comes in as it did that evening, and somebody writes down what he hears. */
class LiveSoundTest {

    private static final String ID = "401873104";
    private static final long KICKOFF = Instant.parse("2026-12-06T21:05:00Z").toEpochMilli();

    /** One sound, and what was on the screen when it came. */
    record Heard(long now, String name, float volume, Play play, Show show, double at, boolean waits) {
        boolean bed() {
            return name.equals("bed");
        }

        /** What sweeps over the screen round a replay: WipeTest knows more of it. */
        boolean banner() {
            return name.equals("whoosh");
        }

        boolean word() {
            return name.startsWith("hank.");
        }
    }

    @TempDir
    Path folder;
    private long now = KICKOFF + 86_400_000L * 20;
    private final Deque<Runnable> waiting = new ArrayDeque<>();
    private final List<Heard> heard = new ArrayList<>();
    /** What sounds now, and until when. */
    private final Map<String, Long> sounding = new HashMap<>();
    private final Speaker speaker = new Speaker(() -> now, p -> true, Clips.written(), s -> {
    });
    private FootballTv tv;
    /** How long a scene was held back, the most. */
    private double held;
    private final UUID id = UUID.randomUUID();
    private final Player dad = (Player) Proxy.newProxyInstance(LiveSoundTest.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> switch (m.getName()) {
        case "getUniqueId" -> id;
        case "playSound" -> {
            String name = ((String) a[1]).substring(Speaker.NAME.length());
            LiveShow live = tv.live();
            Play on = live == null || live.index() < 0 ? null : live.tape().plays().get(live.index());
            heard.add(new Heard(now, name, (float) a[3], on, live == null ? null : live.ready().show(), live == null ? 0 : live.at(), live == null || live.waits()));
            sounding.put(name, now + (long) (1000 * length(name)));
            yield null;
        }
        case "stopSound" -> sounding.remove(((String) a[0]).substring(Speaker.NAME.length())) == null ? null : null;
        default -> null;
    });

    private static double length(String name) {
        for (Noise.What w : Noise.What.values()) {
            if (w.name.equals(name)) {
                return w.seconds;
            }
        }
        return Clips.written().stream().filter(c -> name.equals("hank." + c.id())).mapToDouble(Clip::seconds).findFirst().orElse(1);
    }

    private static final Screen NOTHING = new Screen() {
        @Override
        public TvStage.Wall wall() {
            return new TvStage.Wall(null, 0, 0, 0, 90f, 11, 6);
        }

        @Override
        public boolean alive() {
            return true;
        }

        @Override
        public void raise(Picture picture) {
        }

        @Override
        public void viewers(Collection<? extends Player> now) {
        }

        @Override
        public void draw(Picture picture, int glide) {
        }

        @Override
        public void remove() {
        }
    };

    @BeforeEach
    void theTelevision() {
        tv = new FootballTv(waiting::add, Logger.getLogger("football test"), folder, speaker, (feed, team) -> new FootballFeed.Answer<>(Roster.NOBODY, FootballFeed.Mood.GOOD, "", 0));
        tv.clock = () -> now;
    }

    private static byte[] game() throws IOException {
        try (InputStream in = LiveSoundTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz")) {
            return in.readAllBytes();
        }
    }

    /** That evening once more, from so many seconds after the kickoff on. */
    private void live(int from) throws IOException {
        Files.createDirectories(folder.resolve("live"));
        Files.write(folder.resolve("live/" + ID + ".json.gz"), game());
        Files.writeString(folder.resolve("live/begin.txt"), "" + from);
        watch();
    }

    private void replay() throws IOException {
        Files.write(folder.resolve(ID + ".json.gz"), game());
        watch();
    }

    private void watch() {
        tv.watch(ID, ZoneId.of("America/Chicago"), false, "", s -> {
        });
    }

    private void aWhile(double seconds, boolean there) {
        for (int i = 0; i < seconds * 20; i++) {
            now += 50;
            tv.tick(there ? List.of(dad) : List.of(), () -> NOTHING);
            if (tv.live() != null) {
                held = Math.min(held, tv.live().at());
            }
            while (!waiting.isEmpty()) {
                waiting.poll().run();
            }
        }
    }

    private void aWhile(double seconds) {
        aWhile(seconds, true);
    }

    private List<Heard> of(String name) {
        return heard.stream().filter(h -> h.name.startsWith(name)).toList();
    }

    private Set<String> still() {
        Set<String> out = new HashSet<>();
        sounding.forEach((name, until) -> {
            if (until > now) {
                out.add(name);
            }
        });
        return out;
    }

    private static double cue(Show show, Cue.What what) {
        return show.cues().stream().filter(c -> c.what() == what).mapToDouble(Cue::t).findFirst().orElse(Double.NaN);
    }

    /** Whatever is heard was seen, no play is heard twice, he never repeats himself, and the murmur has no gap. */
    private void allIsWell() {
        Map<String, Show> plays = new HashMap<>();
        Set<String> once = new HashSet<>();
        Set<String> said = new HashSet<>();
        long talks = 0;
        for (Heard h : heard) {
            if (h.bed() || h.banner()) {
                continue;
            }
            String about = h.name + " at " + h.at + " in " + (h.play == null ? "nothing" : h.play.text());
            assertTrue(h.play != null, about);
            if (h.name.startsWith("hank.dry") || h.name.startsWith("hank.final")) {
                assertTrue(h.waits || !h.play.kind().acted() || h.at >= h.show.overAt(), about);
            } else if (h.name.startsWith("hank.sign_on")) {
                assertTrue(h.at < 1, about);
            } else if (!h.waits) {
                if (h.name.startsWith("hank.td_") && !h.name.startsWith("hank.td_big") || h.name.startsWith("roar_call")) {
                    assertTrue(h.play.td() != Play.Side.NONE && h.at >= cue(h.show, Cue.What.TOUCHDOWN) - 0.01, about);
                } else if (h.word()) {
                    assertTrue(h.at >= h.show.overAt(), about);
                } else if (h.name.equals("roar") || h.name.equals("groan") || h.name.equals("few")) {
                    assertTrue(h.at > h.show.snapAt(), about);
                } else if (h.name.equals("kick")) {
                    assertTrue(h.show.cues().stream().anyMatch(c -> c.what() == Cue.What.KICK && Math.abs(c.t() - h.at) < 0.16), about);
                }
                if (h.play.kind().acted()) { // the same play is on once, and its extra point once
                    Show was = plays.put(h.play.id(), h.show);
                    assertTrue(was == null || was == h.show || h.at >= h.show.extraAt() && h.show.extraAt() > 0, about);
                    assertTrue(once.add(h.play.id() + h.name + Math.round(h.at * 5)), "twice: " + about);
                }
            } else {
                assertTrue(h.play.kind() == Play.Kind.PERIOD, about); // while they wait nothing but the murmur and a thought
            }
            if (h.word()) {
                assertTrue(h.now >= talks, "over himself: " + about);
                assertTrue(said.add(h.name) || h.name.startsWith("hank.td_"), "again: " + about);
                talks = h.now + (long) (1000 * length(h.name));
            }
        }
        List<Heard> beds = of("bed");
        for (int i = 1; i < beds.size(); i++) {
            assertTrue(beds.get(i).now - beds.get(i - 1).now <= 10_050, "a gap in the murmur");
        }
        assertTrue(held >= -LiveShow.HOLDS - 0.01, "held back " + held);
    }

    @Test
    void fromBeforeTheKickoffOn() throws IOException {
        live(-90);
        aWhile(120);
        assertTrue(heard.size() >= 12 && heard.stream().allMatch(Heard::bed), "before the kickoff there is only the murmur");
        assertEquals(0.35f, heard.getLast().volume, 1e-5, "and half of it");
        aWhile(35 * 60);
        allIsWell();
        assertEquals(1, of("hank.sign_on").size());
        assertTrue(of("hank.").getFirst().name.startsWith("hank.sign_on"), "that comes first");
        assertTrue(of("bed").getLast().volume > 0.6);
        int words = (int) heard.stream().filter(Heard::word).count();
        assertTrue(words >= 3 && words <= 25, "words " + words);
        tv.stop();
        assertEquals(Set.of(), still(), "silent at once");
        int all = heard.size();
        aWhile(60);
        assertEquals(all, heard.size());
    }

    /** The end, as one sees it who came in the last quarter: goodbye once, they go home, and it is quiet. */
    @Test
    void toTheEndAndHome() throws IOException {
        live(9600);
        for (int i = 0; i < 90 && (tv.live().badge() == null || !tv.live().badge().text().equals("FINAL")); i++) {
            aWhile(60);
        }
        assertEquals("FINAL", tv.live().badge().text());
        aWhile(20);
        assertEquals(1, of("hank.final").size());
        aWhile(5 * 60);
        allIsWellButTheMurmur();
        long last = of("bed").getLast().now;
        assertTrue(now - last > 120_000, "they went home");
        assertTrue(of("bed").getLast().volume < 0.2);
        assertEquals(1, of("hank.final").size());
        assertEquals(Set.of(), still());
    }

    private void allIsWellButTheMurmur() {
        List<Heard> all = List.copyOf(heard);
        allIsWell();
        assertEquals(all, heard);
    }

    /** For minutes nothing comes: a thought at the most, then only the murmur. When it goes on he finishes his sentence. */
    @Test
    void theLongBreak() throws IOException {
        live(4200);
        boolean half = false;
        for (int i = 0; i < 60 && !half; i++) {
            aWhile(30);
            half = tv.live().card() != null && tv.live().card().title().equals("Halftime");
        }
        assertTrue(half);
        aWhile(25);
        int all = heard.stream().filter(h -> !h.bed() && !h.banner()).toList().size();
        aWhile(3 * 60);
        List<Heard> since = heard.stream().filter(h -> !h.bed() && !h.banner()).skip(all).toList();
        assertTrue(since.size() <= 1 && since.stream().allMatch(h -> h.name.startsWith("hank.dry")), since.toString());
        assertEquals(0.42f, of("bed").getLast().volume, 1e-5);
        allIsWell();
    }

    @Test
    void whoLeavesAndComesBack() throws IOException {
        live(1500);
        aWhile(100);
        int all = heard.size();
        aWhile(5, false);
        assertEquals(Set.of(), still());
        assertEquals(all, heard.size());
        aWhile(3);
        assertTrue(heard.get(all).bed(), "the murmur at once");
        aWhile(300, false);
        assertEquals(Set.of(), still());
        aWhile(400);
        assertEquals(1, of("hank.sign_on").size(), "one good evening");
        Set<String> once = new HashSet<>();
        for (Heard h : heard) {
            assertTrue(h.bed() || once.add(h.play.id() + h.name + Math.round(h.at * 5)), "twice: " + h);
        }
        watch(); // the same game asked for once more
        aWhile(200);
        assertEquals(1, of("hank.sign_on").size());
        List<String> lines = heard.stream().filter(h -> h.word() && !h.name.startsWith("hank.td_")).map(Heard::name).toList();
        assertEquals(new HashSet<>(lines).size(), lines.size(), lines.toString());
    }

    /** A replay stands still: silent. It runs: the crowd, and not a word. */
    @Test
    void standingStillAndRunning() throws IOException {
        replay();
        aWhile(13);
        assertEquals(1, of("hank.sign_on").size());
        tv.live().pause(true);
        aWhile(1);
        assertEquals(Set.of(), still());
        int all = heard.size();
        aWhile(60);
        assertEquals(all, heard.size());
        tv.live().pause(false);
        aWhile(0.2);
        assertTrue(heard.get(all).bed());
        tv.live().pace(true);
        aWhile(600);
        assertEquals(1, heard.stream().filter(Heard::word).count());
        assertEquals(List.of(), heard.stream().skip(all + 5).filter(h -> h.name.equals("stir")).toList());
        assertTrue(of("tackle").size() > 10);
        tv.live().pace(false);
        aWhile(900);
        assertTrue(heard.stream().filter(Heard::word).count() > 1, "he is back");
        tv.live().skip();
        aWhile(30);
        assertFalse(still().isEmpty());
        tv.close();
        assertEquals(Set.of(), still());
    }

    /** He goes back: the stadium is there as the first time, Hank only for what he has not told yet; the old play is silent at once. */
    @Test
    void goingBackAndWhatIsHeardThen() throws IOException {
        live(2400);
        aWhile(600);
        int first = tv.live().tape().plays().indexOf(heard.stream().filter(h -> h.play != null && !h.bed() && !h.banner()).findFirst().orElseThrow().play);
        String from = tv.live().tape().plays().get(first).id();
        int all = heard.size();
        assertTrue(tv.from(from));
        assertTrue(Set.of("bed").containsAll(still()), still().toString());
        aWhile(150);
        List<Heard> again = heard.subList(all, heard.size());
        assertEquals(List.of(), again.stream().filter(Heard::word).toList(), "he has told that");
        assertTrue(again.stream().anyMatch(h -> h.name.equals("tackle")), "but the stadium is there");
        assertTrue(again.stream().allMatch(h -> h.volume <= 1));
        all = heard.size();
        assertTrue(tv.back(Deck.By.START, 0)); // he came in later: all that is new to him
        aWhile(400);
        assertTrue(heard.stream().skip(all).anyMatch(Heard::word), "here he has something to tell");
        List<String> lines = heard.stream().filter(h -> h.word() && !h.name.startsWith("hank.td_")).map(Heard::name).toList();
        assertEquals(new HashSet<>(lines).size(), lines.size(), lines.toString());
        assertTrue(held >= -LiveShow.HOLDS - 0.01);
    }

    /** What a remote control has to work with. */
    @Test
    void theButtons() throws IOException {
        assertFalse(tv.back(Deck.By.PLAY, 0) || tv.forward(Deck.By.BIG, 0) || tv.goLive() || tv.pause(true) || tv.from("1") || tv.seeMissed());
        assertEquals("", tv.status().game());
        live(4000);
        aWhile(60);
        assertTrue(tv.status().live() && tv.status().game().equals(ID) && !tv.status().rewound(), tv.status().toString());
        List<Mark> big = tv.big();
        assertTrue(big.size() > 3 && big.stream().allMatch(Mark::seen), big.toString());
        assertEquals(big.reversed(), tv.rundown(ID).value().subList(0, big.size()), "the page that spoils has them in order");
        Mark wanted = big.getLast();
        tv.start(ID, Deck.Start.PLAY, wanted.play(), ZoneId.of("America/Chicago"), s -> {
        });
        aWhile(5);
        assertEquals(wanted.clock(), tv.status().clock());
        assertTrue(tv.status().rewound() && tv.status().behind() > 0 && !tv.status().live(), tv.status().toString());
        assertEquals(wanted, tv.big().getFirst(), "nothing later is told");
        assertEquals(wanted.play(), tv.plays(wanted.quarter()).getLast().play());
        String second = tv.opening(ID, 2);
        assertEquals(tv.live().tape().plays().stream().filter(p -> p.quarter() == 2 && p.kind().acted()).findFirst().orElseThrow().id(), second);
        assertEquals("", tv.opening(ID, 7), "never played");
        assertTrue(tv.goLive());
        aWhile(5);
        assertTrue(tv.status().live());
        assertTrue(tv.pause(true) && tv.status().paused());
        assertTrue(tv.pause(false) && !tv.status().paused());
    }

    /** Most of his lines may still be missing: then he keeps quiet, and everything else is as ever. */
    @Test
    void withoutHisLinesThereIsTheStadium() throws IOException {
        Speaker quiet = new Speaker(() -> now, p -> true, List.of(), s -> {
        });
        tv = new FootballTv(waiting::add, Logger.getLogger("football test"), folder, quiet, (feed, team) -> new FootballFeed.Answer<>(Roster.NOBODY, FootballFeed.Mood.GOOD, "", 0));
        tv.clock = () -> now;
        live(1500);
        aWhile(900);
        allIsWell();
        assertEquals(List.of(), of("hank."));
        assertTrue(of("tackle").size() > 5);
    }

    /** The touchdown is worded anew, and its point comes later: it is called once, and the house roars once. */
    @Test
    void aCorrectionIsNotTwoTouchdowns() throws IOException {
        JsonObject whole;
        try (InputStream in = new GZIPInputStream(LiveSoundTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz"))) {
            whole = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        Path answers = Files.createDirectories(folder.resolve("live/" + ID));
        int n = 0;
        int td = -1;
        for (JsonElement d : whole.getAsJsonObject("drives").getAsJsonArray("previous")) {
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                td = td < 0 && p.getAsJsonObject().get("text").getAsString().contains("extra point is GOOD") ? n : td;
                n++;
            }
        }
        answer(answers, KICKOFF, whole, td + 1, "TOUCHDOWN.", 1);
        answer(answers, KICKOFF + 90_000, whole, td + 1, "", 0);
        answer(answers, KICKOFF + 150_000, whole, td + 1, "TOUCHDOWN", 6); // no touchdown after all
        answer(answers, KICKOFF + 210_000, whole, td + 2, "", 0);
        Files.writeString(folder.resolve("live/begin.txt"), "1");
        watch();
        aWhile(300);
        assertEquals(1, of("hank.td_").size(), of("hank.").toString());
        assertEquals(1, of("roar_call").size() + of("groan").size());
        assertTrue(held >= -LiveShow.HOLDS - 0.01);
    }

    /** The game with so many plays, its last sentence cut off where that word ends, and so many points less. */
    private static void answer(Path to, long when, JsonObject whole, int rows, String until, int less) throws IOException {
        JsonObject root = whole.deepCopy();
        int n = 0;
        JsonObject last = null;
        JsonObject before = null;
        for (JsonElement d : root.getAsJsonObject("drives").getAsJsonArray("previous")) {
            com.google.gson.JsonArray plays = new com.google.gson.JsonArray();
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                if (n++ < rows) {
                    plays.add(p);
                    before = last;
                    last = p.getAsJsonObject();
                }
            }
            d.getAsJsonObject().add("plays", plays);
        }
        String text = last.get("text").getAsString();
        if (!until.isEmpty()) {
            last.addProperty("text", less > 1 ? "K.Murray pass short left to M.Wilson to PHI 1 for 3 yards." : text.substring(0, text.indexOf(until) + until.length()));
            for (String side : List.of("homeScore", "awayScore")) {
                int was = before == null ? 0 : before.get(side).getAsInt();
                last.addProperty(side, last.get(side).getAsInt() > was ? less > 1 ? was : last.get(side).getAsInt() - less : was);
            }
        }
        root.getAsJsonObject("header").getAsJsonArray("competitions").get(0).getAsJsonObject().getAsJsonObject("status").getAsJsonObject("type").addProperty("state", "in");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream z = new GZIPOutputStream(out)) {
            z.write(root.toString().getBytes(StandardCharsets.UTF_8));
        }
        Files.write(to.resolve(when + ".json.gz"), out.toByteArray());
    }
}
