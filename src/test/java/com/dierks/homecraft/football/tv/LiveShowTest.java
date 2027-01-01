package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An evening in front of the television in a few seconds: a real game comes in as the test wants it, and nobody presses anything. */
class LiveShowTest {

    private static final String ID = "401873104";
    private static final long KICKOFF = Instant.parse("2026-12-06T21:05:00Z").toEpochMilli();

    /** What the feed answers now. */
    private int rows;
    private String state = "pre";
    private String detail = "";
    private String name = "";
    private boolean away;
    private boolean blank;
    private final Set<Integer> gone = new HashSet<>();
    private final Map<Integer, String> words = new HashMap<>();
    /** A row whose score is put right by a point. */
    private int point = -1;

    private long now = KICKOFF - 60 * 60_000;
    private boolean watched = true;
    private final List<String> log = new ArrayList<>();
    private final List<String> played = new ArrayList<>();
    private LiveShow show = follow(false);
    /** How long each play was on, seconds. */
    private final Map<String, Double> lasted = new HashMap<>();
    private Object scene;

    private static final JsonObject GAME = game();

    private static JsonObject game() {
        try (InputStream in = new GZIPInputStream(LiveShowTest.class.getResourceAsStream("/football/eagles_cardinals.json.gz"))) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private String answer() throws IOException {
        if (away) {
            throw new IOException("no internet");
        }
        JsonObject root = GAME.deepCopy();
        JsonArray left = new JsonArray();
        JsonObject last = null;
        int n = 0;
        for (JsonElement d : root.getAsJsonObject("drives").getAsJsonArray("previous")) {
            JsonArray plays = new JsonArray();
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                if (n < rows && !gone.contains(n) && !blank) {
                    if (words.containsKey(n)) {
                        p.getAsJsonObject().addProperty("text", words.get(n));
                        for (String side : List.of("homeScore", "awayScore")) { // six, and not seven yet
                            int points = p.getAsJsonObject().get(side).getAsInt();
                            p.getAsJsonObject().addProperty(side, points > (last == null ? 0 : last.get(side).getAsInt()) ? points - 1 : points);
                        }
                    }
                    if (n == point) {
                        p.getAsJsonObject().addProperty("homeScore", p.getAsJsonObject().get("homeScore").getAsInt() + 1);
                    }
                    plays.add(p);
                    last = p.getAsJsonObject();
                }
                n++;
            }
            d.getAsJsonObject().add("plays", plays);
            if (!plays.isEmpty()) {
                left.add(d);
            }
        }
        root.getAsJsonObject("drives").add("previous", left);
        JsonObject game = root.getAsJsonObject("header").getAsJsonArray("competitions").get(0).getAsJsonObject();
        JsonObject type = game.getAsJsonObject("status").getAsJsonObject("type");
        type.addProperty("state", state);
        type.addProperty("name", name);
        type.addProperty("detail", detail);
        for (JsonElement c : game.getAsJsonArray("competitors")) {
            String side = c.getAsJsonObject().get("homeAway").getAsString();
            c.getAsJsonObject().addProperty("score", last == null ? "0" : last.get(side + "Score").getAsString());
        }
        return root.toString();
    }

    private Play on() {
        return show.tape().plays().get(show.index());
    }

    /** So long until something new is on, and not longer than a play. */
    private void untilAnother() {
        int n = played.size();
        for (int i = 0; i < 80 && played.size() == n; i++) {
            aWhile(1);
        }
        assertEquals(n + 1, played.size());
    }

    private LiveShow follow(boolean again) {
        FootballFeed feed = new FootballFeed(path -> answer(), Runnable::run, () -> now);
        return new LiveShow(new LiveShow.News() {
            @Override
            public FootballFeed.Answer<Tape> game() {
                return feed.game(ID);
            }

            @Override
            public long read() {
                return feed.read(ID);
            }

            @Override
            public Roster roster(Team team) {
                return Roster.NOBODY;
            }

            @Override
            public List<Game> games() {
                return List.of();
            }

            @Override
            public long now() {
                return now;
            }
        }, Runnable::run, ZoneId.of("America/Chicago"), again, line -> log.add(line));
    }

    private void aWhile(double seconds) {
        for (int i = 0; i < seconds * 10; i++) {
            now += 100;
            show.tick(0.1, watched);
            if (show.begun(scene)) {
                played.add(show.place());
            }
            if (show.ready() != null) {
                scene = show.ready().show();
                if (show.playing()) {
                    lasted.merge(show.place(), 0.1, Double::sum);
                }
            }
        }
    }

    /** Until every play that is there was shown; not longer than it can last. */
    private void allOfIt() {
        for (int i = 0; i < 2000 && !(show.badge() != null && says().contains("Waiting for")); i++) {
            aWhile(1);
        }
        assertTrue(says().contains("Waiting for"), says());
    }

    private String says() {
        return show.ready() == null ? "" : show.ready().play().text();
    }

    private String card() {
        return show.card() == null ? "" : show.card().title() + " " + String.join(" ", show.card().rows());
    }

    private List<String> acted() {
        return show.tape().plays().stream().filter(p -> p.kind().acted()).map(Play::id).toList();
    }

    @Test
    void openedLongBeforeItWaitsForTheKickoffAndGoesOnByItself() {
        aWhile(60);
        assertTrue(card().contains("Eagles at Cardinals") && card().contains("Kickoff at 3:05 PM, in 59 minutes"), card());
        assertEquals("COMING UP", show.badge().text());
        assertTrue(show.empty(), "nobody is on the field yet");
        assertTrue(played.isEmpty());
        aWhile(60 * 60);
        assertTrue(card().contains("any moment"), card());
        state = "in";
        rows = 1;
        aWhile(75);
        assertEquals(1, played.size(), "the kickoff begins by itself");
        assertNull(show.card());
        assertEquals("LIVE", show.badge().text());
        aWhile(300);
        assertEquals(1, played.size(), "and is not shown again and again");
        assertTrue(says().contains("Waiting for the next play"), says());
        rows = 2;
        aWhile(12);
        assertEquals(acted().size(), played.size());
    }

    /** The owner's rule: when it falls behind nothing is left out and nothing hurried. */
    @Test
    void aHeapOfPlaysAtOnceIsShownWholeOneAfterTheOther() {
        state = "in";
        rows = 1;
        aWhile(120);
        rows = 14;
        allOfIt();
        assertEquals(acted(), played);
        for (String id : played.subList(1, played.size())) {
            assertTrue(lasted.get(id) > 9, "in full, with what belongs before it: " + lasted.get(id));
        }
        double all = played.stream().mapToDouble(lasted::get).sum();
        assertTrue(all / played.size() > 13, "seconds a play: " + all / played.size());
    }

    @Test
    void openedInTheMiddleItBeginsTwoPlaysBack() {
        state = "in";
        rows = 40;
        allOfIt();
        assertEquals(acted().subList(acted().size() - 2, acted().size()), played);
    }

    @Test
    void theScoreIsNeverAheadOfThePicture() {
        state = "in";
        rows = 1;
        aWhile(40);
        int touchdown = 0;
        rows = 60;
        for (int i = 0; i < 60; i++) {
            aWhile(20);
            Play p = show.ready().play();
            Follow last = new Follow(show.tape(), show.place());
            assertTrue(p.homeScore() <= last.home && p.awayScore() <= last.away, "the strip knows more than was shown");
            touchdown = Math.max(touchdown, last.home + last.away);
        }
        assertTrue(touchdown > 0, "there was something to be told too early");
    }

    /** The score after the play with that id. */
    private static final class Follow {
        private int home;
        private int away;

        Follow(Tape t, String id) {
            for (Play p : t.plays()) {
                home = p.homeScore();
                away = p.awayScore();
                if (p.id().equals(id)) {
                    return;
                }
            }
        }
    }

    @Test
    void theInternetIsAwayForMinutesAndThePlaysOfThatTimeComeAfterIt() {
        state = "in";
        rows = 5;
        allOfIt();
        away = true;
        rows = 11;
        aWhile(240);
        int before = played.size();
        assertTrue(says().contains("No news"), says());
        away = false;
        aWhile(70);
        assertTrue(played.size() > before, "it goes on by itself");
        allOfIt();
        assertEquals(acted().subList(acted().indexOf(played.getFirst()), acted().size()), played, "none is missing and none twice");
    }

    @Test
    void anAnswerWithoutPlaysIsNoAnswer() {
        state = "in";
        rows = 6;
        allOfIt();
        blank = true;
        aWhile(60);
        blank = false;
        rows = 7;
        aWhile(60);
        assertEquals(new HashSet<>(played).size(), played.size(), "nothing twice");
        assertEquals(acted().getLast(), played.getLast());
    }

    @Test
    void aPlayTakenAwayAndOnePutInBetween() {
        state = "in";
        rows = 9;
        gone.add(6);
        allOfIt();
        int was = played.size();
        gone.clear();
        gone.add(8); // the one shown last
        aWhile(60);
        assertTrue(log.stream().anyMatch(l -> l.startsWith("CORRECTED")), log.toString());
        gone.clear();
        rows = 11;
        aWhile(120);
        assertEquals(new HashSet<>(played).size(), played.size(), "nothing twice");
        assertTrue(played.size() > was);
        assertEquals(acted().getLast(), played.getLast());
    }

    /** Its extra point comes half a minute later: only that is shown then, and a point nobody saw is not on the strip. */
    @Test
    void theExtraPointComesLate() {
        state = "in";
        int td = -1;
        String full = "";
        int n = 0;
        for (JsonElement d : GAME.getAsJsonObject("drives").getAsJsonArray("previous")) {
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                String t = p.getAsJsonObject().get("text").getAsString();
                if (td < 0 && t.contains("TOUCHDOWN.") && t.contains("extra point is GOOD")) {
                    td = n;
                    full = t;
                }
                n++;
            }
        }
        rows = td + 1;
        words.put(td, full.substring(0, full.indexOf("TOUCHDOWN.") + 10));
        boolean said = false;
        for (int i = 0; i < 80; i++) {
            aWhile(1);
            said |= says().equals("Waiting for the extra point...");
        }
        assertTrue(said, says());
        int before = played.size();
        words.clear();
        aWhile(25);
        assertEquals(before, played.size(), "not the touchdown once more");
        assertTrue(log.stream().anyMatch(l -> l.startsWith("POINT")), log.toString());
    }

    @Test
    void theLongBreakTellsWhatItIs() {
        state = "in";
        int n = 0;
        for (JsonElement d : GAME.getAsJsonObject("drives").getAsJsonArray("previous")) {
            for (JsonElement p : d.getAsJsonObject().getAsJsonArray("plays")) {
                n++;
                if (p.getAsJsonObject().getAsJsonObject("type").get("text").getAsString().equals("End of Half")) {
                    rows = n;
                }
            }
        }
        rows--;
        aWhile(60);
        rows++;
        for (int i = 0; i < 180 && !card().startsWith("Halftime"); i++) {
            aWhile(1);
        }
        aWhile(20);
        assertTrue(card().startsWith("Halftime") && card().contains("minutes"), card());
        assertTrue(show.empty());
        assertTrue(says().isEmpty() || says().contains("): "), says());
        assertEquals("PERIOD 2", show.ready().play().kind() + " " + show.ready().play().quarter(), "by this the strip knows it");
        List<String> best = show.tape().plays().stream().filter(p -> p.kind() == Play.Kind.FIELD_GOAL && p.good() || Marks.huge(show.tape(), show.tape().plays().indexOf(p))).map(Play::id).toList();
        aWhile(700);
        for (int i = 0; i < 40 && show.card() == null; i++) {
            aWhile(1);
        }
        assertEquals(best, log.stream().skip(log.indexOf(log.stream().filter(l -> l.contains(" PERIOD Q2")).findFirst().orElseThrow()))
                .filter(l -> l.startsWith("AGAIN")).map(l -> l.split(" ")[1]).toList(), "the best of the first half, each once");
        assertFalse(best.isEmpty());
        assertTrue(card().startsWith("Halftime"), card());
        assertTrue(show.empty(), "nobody comes back for the card");
        int before = played.size();
        rows += 2;
        aWhile(15);
        assertEquals(before + 1, played.size());
        assertNull(show.card());
        assertFalse(show.empty());
        assertArrayEquals(new int[]{3, 3}, show.timeouts(), "new ones for the second half");
        rows = 177;
        for (int i = 0; i < 9000 && !show.ready().play().text().startsWith("Timeout, "); i++) {
            aWhile(1);
        }
        assertEquals(5, show.timeouts()[0] + show.timeouts()[1], says());
    }

    /** The half's last extra point is told only in the break: the card stays, with the right score. */
    @Test
    void theScoreIsPutRightAtHalftime() {
        state = "in";
        rows = 400;
        aWhile(5);
        int i = 0;
        while (show.tape().plays().get(i).kind() != Play.Kind.PERIOD || show.tape().plays().get(i).quarter() != 2) {
            i++;
        }
        int home = show.tape().plays().get(i).homeScore();
        show = follow(false);
        rows = i;
        aWhile(5);
        int row = rows; // not every row of the feed is on the tape
        while (show.tape().plays().getLast().kind() != Play.Kind.PERIOD || show.tape().plays().getLast().quarter() != 2) {
            row = ++rows;
            aWhile(10);
        }
        for (int k = 0; k < 120 && !card().startsWith("Halftime"); k++) {
            aWhile(1);
        }
        aWhile(25);
        assertTrue(card().startsWith("Halftime") && card().contains(" " + home), card());
        point = row - 1;
        for (int k = 0; k < 200; k++) {
            aWhile(1);
            assertTrue(show.empty() || show.again());
            assertFalse(says().contains("officials"), says());
            assertTrue(show.again() || card().startsWith("Halftime"), card());
            assertTrue(k < 12 || show.again() || card().contains(show.tape().home().name() + " " + (home + 1)) && show.ready().play().homeScore() == home + 1, card());
        }
    }

    @Test
    void aLongBreakShowsATouchdownOnceMoreAndNobodyStandsStill() {
        state = "in";
        int td = 0;
        aWhile(5);
        rows = 400;
        aWhile(10); // all of them, only to look
        List<Play> all = show.tape().plays();
        while (all.get(td).td() == Play.Side.NONE) {
            td++;
        }
        rows = td + 1;
        now += 1000;
        show = follow(false);
        log.clear();
        aWhile(40);
        String id = show.place();
        assertEquals(all.get(td).id(), id);
        aWhile(15);
        assertEquals("REPLAY", log.stream().anyMatch(l -> l.startsWith("AGAIN " + id)) ? "REPLAY" : log.toString());
        int score = show.ready().play().homeScore() + show.ready().play().awayScore();
        aWhile(300);
        assertEquals(1, log.stream().filter(l -> l.startsWith("AGAIN " + id)).count(), "once, and never again");
        assertTrue(log.stream().filter(l -> l.startsWith("WAIT")).count() >= 3, "they go on strolling: " + log);
        assertEquals(score, show.ready().play().homeScore() + show.ready().play().awayScore());
        assertEquals("LIVE", show.badge().text());
        int before = played.size();
        for (int i = 0; i < 6 && played.size() == before; i++) { // a row or two that isn't a play
            rows++;
            aWhile(15);
        }
        assertEquals(before + 1, played.size(), "and the next play begins as ever");
        assertFalse(played.getLast().equals(id));
    }

    /** However long the break is and whenever the next play comes: nothing flashes up, and the last play is not told again. */
    @Test
    void whatIsToBeReadStaysForAWhile() {
        state = "in";
        rows = 9;
        allOfIt();
        List<String> said = new ArrayList<>(List.of(says()));
        long since = now;
        for (int i = 0; i < 20 * 400; i++) { // four scenes of waiting, every tick of them
            now += 50;
            show.tick(0.05, true);
            if (!says().equals(said.getLast())) {
                assertTrue(now - since >= 1000, said.getLast() + " for " + (now - since) + " ms, then " + says());
                since = now;
                said.add(says());
            }
        }
        assertTrue(log.stream().filter(l -> l.startsWith("WAIT")).count() > 3);
        assertTrue(said.size() > 20, "something to read all the while");
        String last = show.tape().plays().getLast().text();
        assertFalse(said.contains(last), "the last play again: " + said);
        since = now;
        for (int i = 0; i < 20 * 600 && rows < 40; i++) { // and plays, as they come in
            rows += i % 900 == 0 ? 1 : 0;
            now += 50;
            String was = says();
            boolean played = show.playing();
            show.tick(0.05, true);
            if (!says().equals(was)) {
                assertTrue(played || was.isEmpty() || now - since >= 1000, was + " for " + (now - since) + " ms, then " + says());
                since = now;
            }
        }
    }

    @Test
    void lightningOverTheStadium() {
        detail = "Delayed";
        now = KICKOFF + 60_000;
        aWhile(60);
        assertTrue(card().contains("The start is delayed"), card());
        state = "in";
        detail = "12:40 - 1st Quarter";
        rows = 6;
        allOfIt();
        detail = "Delayed";
        aWhile(20 * 60);
        assertEquals("The game is delayed. It goes on by itself here.", says());
        int before = played.size();
        detail = "12:40 - 1st Quarter";
        rows = 7;
        aWhile(30);
        assertEquals(before + 1, played.size());
    }

    /** Whoever waits stands where it goes on: counted over a whole game, against the play that came then. */
    @Test
    void theyComeTogetherWhereItGoesOn() {
        state = "in";
        rows = 400;
        aWhile(5);
        List<Play> all = show.tape().plays();
        int n = 0;
        int right = 0;
        for (int i = 0; i + 1 < all.size(); i++) {
            Play p = all.get(i);
            Play next = all.get(i + 1);
            if (p.kind().acted() && next.kind().acted()) {
                Play told = LiveShow.waits(p, p, show.tape().home().name(), show.tape().away().name());
                assertEquals(next.offense(), told.offense(), p.text());
                n++;
                right += Math.abs(next.x0() - told.x0()) < 1.5 ? 1 : 0;
            }
        }
        assertTrue(right > 0.94 * n, right + " of " + n);
    }

    @Test
    void whoComesBackAfterAWhileJoinsTheGameAsItIsThen() {
        state = "in";
        rows = 4;
        allOfIt();
        watched = false;
        aWhile(600);
        rows = 40;
        aWhile(600);
        int before = played.size();
        watched = true;
        aWhile(10);
        allOfIt();
        assertEquals(acted().subList(acted().size() - 2, acted().size()), played.subList(before, played.size()));
    }

    /** The very first read after he came back fails, or is slow: the picture goes on, and he joins as soon as there is an answer. */
    @Test
    void whoComesBackJoinsEvenWhenTheFirstReadFails() {
        state = "in";
        rows = 4;
        allOfIt();
        watched = false;
        aWhile(600);
        rows = 60;
        aWhile(600);
        int before = played.size();
        away = true;
        watched = true;
        aWhile(20);
        assertNotNull(show.ready());
        away = false;
        aWhile(40);
        allOfIt();
        assertEquals(acted().subList(acted().size() - 2, acted().size()), played.subList(before, played.size()));
        away = true; // and who stays misses nothing, as ever
        aWhile(120);
        rows = 66;
        away = false;
        aWhile(70);
        allOfIt();
        assertEquals(acted().subList(acted().indexOf(played.get(before)), acted().size()), played.subList(before, played.size()));
    }

    @Test
    void afterARestartItGoesOnByItself() {
        state = "in";
        rows = 20;
        show = follow(true);
        allOfIt();
        assertEquals(2, played.size());
        state = "post";
        show = follow(true);
        aWhile(30);
        assertTrue(card().startsWith("Final"), "a game that ended meanwhile is told, not played: " + card());
    }

    @Test
    void theEnd() {
        state = "in";
        rows = 177;
        aWhile(5);
        state = "post";
        for (int i = 0; i < 300 && !card().startsWith("Final"); i++) {
            assertEquals("LIVE", show.badge().text(), "the whistle is not told before the last play is over");
            aWhile(1);
        }
        assertEquals("FINAL", show.badge().text());
        Tape t = show.tape();
        assertTrue(card().contains(t.home().name() + " " + t.homeScore()) && card().contains(t.away().name() + " " + t.awayScore()), card());
        assertFalse(show.over());
        aWhile(11 * 60);
        assertTrue(show.over());
        assertNotNull(show.ready(), "no blank wall");
    }

    /** A last play after the whistle: it is seen on the field, and only then it is over again. */
    @Test
    void aPlayThatComesAfterTheWhistle() {
        state = "in";
        rows = 400;
        aWhile(5);
        int last = show.tape().plays().size();
        while (!show.tape().plays().get(last - 1).kind().acted()) {
            last--;
        }
        show = follow(false);
        rows = last - 1;
        aWhile(60);
        state = "post";
        for (int i = 0; i < 300 && !card().startsWith("Final"); i++) {
            aWhile(1);
        }
        aWhile(20);
        assertTrue(show.empty() && show.ended());
        rows = last;
        int before = played.size();
        for (int i = 0; i < 100 && played.size() == before; i++) {
            aWhile(1);
        }
        aWhile(3);
        assertTrue(show.playing());
        assertNull(show.card());
        assertFalse(show.empty() || show.ended());
        assertEquals("LIVE", show.badge().text());
        aWhile(120);
        assertTrue(card().startsWith("Final"), card());
        aWhile(700);
        assertTrue(show.over());
    }

    @Test
    void theWhistleWasAMistake() {
        state = "in";
        rows = 120;
        allOfIt();
        for (int more : new int[]{0, 8}) {
            state = "post";
            for (int i = 0; i < 300 && !card().startsWith("Final"); i++) {
                aWhile(1);
            }
            assertEquals("FINAL", show.badge().text());
            state = "in";
            rows += more;
            aWhile(70); // over: it is read only once a minute
            assertNull(show.card());
            assertFalse(show.empty());
            assertEquals("LIVE", show.badge().text());
            allOfIt();
            assertFalse(show.over());
        }
        assertEquals(acted().subList(acted().indexOf(played.getFirst()), acted().size()), played);
    }

    @Test
    void postponedIsNoResult() {
        state = "post";
        detail = "Postponed";
        name = "STATUS_POSTPONED";
        aWhile(20);
        assertTrue(card().contains("Postponed") && !card().startsWith("Final"), card());
        assertNull(show.badge(), "nor is it final");
        assertFalse(show.ended());
    }

    @Test
    void aFinishedGameIsPlayedFromItsKickoffAndCanBeStopped() {
        state = "post";
        rows = 177;
        aWhile(60);
        assertTrue(show.replay());
        assertEquals("REPLAY", show.badge().text());
        assertEquals(acted().subList(0, played.size()), played);
        show.pause(true);
        double at = show.at();
        aWhile(30);
        assertEquals(at, show.at());
        show.pause(false);
        show.skip();
        int n = played.size();
        aWhile(3);
        assertEquals(n + 1, played.size());
        watched = false;
        at = show.at();
        aWhile(600);
        assertEquals(at, show.at(), "a replay waits for him");
        watched = true;
        String place = show.place();
        show = follow(true); // the server was started anew
        show.place(place);
        aWhile(3);
        assertEquals(acted().get(acted().indexOf(place) + 1), played.getLast());
    }

    /** He picks the 1st quarter and wants to go on again before the first play was on. */
    @Test
    void goOnBeforeTheFirstPlayIsTheKickoff() {
        state = "post";
        rows = 177;
        show.start(Deck.Start.KICKOFF, "");
        show.tick(0.05, true);
        assertEquals(-1, show.furthest(), "nothing was on yet");
        assertTrue(show.from(acted().getFirst()), "the 1st quarter");
        assertEquals(-1, show.furthest());
        assertTrue(show.live());
        aWhile(5);
        assertEquals(acted().getFirst(), show.place());
        aWhile(60);
        assertFalse(show.rewound(), "and the button goes when that play is over");
    }

    // ---- going back ----

    /** He was away for half an hour and wants to see how they scored: back, and from there on all of it, until it is live again. */
    @Test
    void goingBackPlaysOnFromThereAndCatchesUp() {
        state = "in";
        rows = 60;
        allOfIt();
        Tape t = show.tape();
        Play newest = on();
        assertFalse(show.rewound());
        assertTrue(show.back(Deck.By.MINUTES, 5));
        assertEquals(1, log.stream().filter(l -> l.startsWith("goes to")).count());
        played.clear();
        untilAnother();
        Play first = on();
        int gap = Marks.elapsed(newest) - Marks.elapsed(first);
        assertTrue(gap <= 300 && gap > 200, "five minutes of the game's clock: " + gap);
        assertEquals(gap / 60, show.behind());
        assertEquals(gap / 60 + " MIN BEHIND", show.badge().text());
        for (int i = 0; i < 3000 && show.rewound(); i++) {
            aWhile(1);
            Follow shown = new Follow(t, show.place());
            Play p = show.ready().play();
            assertTrue(p.homeScore() <= shown.home && p.awayScore() <= shown.away, "the strip knows more than was shown");
            assertFalse(says().contains("Waiting for"), says());
        }
        assertEquals("LIVE", show.badge().text());
        allOfIt();
        assertEquals(acted().subList(acted().indexOf(first.id()), acted().size()), played, "all of it, and nothing twice");
        for (String id : played) {
            assertTrue(lasted.get(id) > 9, "in full: " + lasted.get(id));
        }
    }

    @Test
    void scoreByScoreAndQuarterByQuarter() {
        state = "in";
        rows = 120;
        allOfIt();
        Tape t = show.tape();
        List<String> scores = new ArrayList<>(t.plays().stream().limit(show.index() + 1).filter(Marks::scores).map(Play::id).toList());
        assertTrue(scores.size() >= 3, scores.toString());
        while (!scores.isEmpty()) {
            assertTrue(show.back(Deck.By.SCORE, 0));
            assertEquals(scores.removeLast(), goingTo(), "each time the one before");
            if (scores.size() % 2 == 0) {
                aWhile(4); // whether it is on already or not
            }
        }
        assertFalse(show.back(Deck.By.SCORE, 0), "that was the first");
        assertTrue(show.forward(Deck.By.QUARTER, 0));
        aWhile(3);
        assertEquals(2, on().quarter());
        int q = t.plays().get(acted().indexOf(goingTo()) < 0 ? 0 : show.index()).quarter();
        assertEquals(2, q);
        assertTrue(show.back(Deck.By.QUARTER, 0), "at its beginning the quarter before is meant");
        assertEquals(acted().getFirst(), goingTo());
        assertTrue(show.back(Deck.By.START, 0));
        aWhile(3);
        assertEquals(acted().getFirst(), show.place());
        assertTrue(show.forward(Deck.By.MINUTES, 10));
        aWhile(3);
        assertTrue(Marks.elapsed(on()) >= 600 && Marks.elapsed(on()) < 720, on().quarter() + " " + on().clock());
        assertTrue(show.live());
        assertFalse(show.rewound());
        played.clear();
        allOfIt();
        assertEquals(acted().subList(acted().size() - 2, acted().size()), played, "live is two plays back, as always");
        assertFalse(show.live(), "it is");
        assertFalse(show.forward(Deck.By.PLAY, 0), "nothing newer");
    }

    private String goingTo() {
        return log.stream().filter(l -> l.startsWith("goes to")).toList().getLast().split(" ")[2];
    }

    /** In the middle of a play its beginning is meant, before the snap the play before. */
    @Test
    void aPlayBack() {
        state = "in";
        rows = 20;
        allOfIt();
        String last = on().id();
        assertTrue(show.back(Deck.By.PLAY, 0));
        assertEquals(last, goingTo(), "what was just to be seen");
        aWhile(2);
        assertTrue(show.back(Deck.By.PLAY, 0));
        assertEquals(acted().get(acted().indexOf(last) - 1), goingTo());
    }

    @Test
    void whoWentBackFindsItWhereHeLeftAndAfterARestartToo() {
        state = "in";
        rows = 60;
        allOfIt();
        show.back(Deck.By.QUARTER, 0);
        aWhile(40);
        String place = show.place();
        watched = false;
        double at = show.at();
        rows = 80;
        aWhile(900);
        assertEquals(at, show.at(), "it waits for him");
        watched = true;
        int n = show.furthest();
        aWhile(2);
        assertEquals(place, show.place());
        String kept = show.kept();
        assertEquals(2, kept.split(" ").length, kept);
        show = follow(true);
        show.place(kept);
        aWhile(3);
        assertTrue(show.rewound());
        assertEquals(acted().get(acted().indexOf(place) + 1), show.place());
        assertEquals(n, show.furthest(), "and nothing later is told");
        show.live();
        aWhile(2);
        assertEquals("", show.kept());
    }

    /** What he has missed is offered once, without saying who; then it is shown score by score, and then live. */
    @Test
    void whatHeMissed() {
        state = "in";
        rows = 4;
        aWhile(5);
        assertEquals(0, show.offer());
        allOfIt();
        int was = show.index();
        watched = false;
        aWhile(120);
        rows = 100;
        aWhile(600);
        watched = true;
        aWhile(10);
        List<String> scores = show.tape().plays().subList(was + 1, show.index()).stream().filter(Marks::scores).map(Play::id).toList();
        assertTrue(scores.size() >= 2);
        assertEquals(scores.size(), show.offer());
        assertEquals(0, show.offer(), "only once");
        played.clear();
        assertTrue(show.seeMissed());
        allOfIt();
        assertEquals(scores, played.subList(0, scores.size()));
        assertEquals(acted().subList(acted().size() - 2, acted().size()), played.subList(scores.size(), played.size()));
        assertEquals("LIVE", show.badge().text());
    }

    @Test
    void aGameThatIsOnFromItsKickoffOrFromAPlay() {
        state = "in";
        rows = 60;
        show.start(Deck.Start.KICKOFF, "");
        aWhile(5);
        assertEquals(acted().getFirst(), show.place());
        assertTrue(show.rewound());
        assertEquals(show.index(), show.furthest(), "nothing was seen yet");
        String id = acted().get(20);
        show = follow(false);
        show.start(Deck.Start.PLAY, id);
        aWhile(5);
        assertEquals(id, show.place());
    }

    /** The real game ends while he is far behind: nobody tells him. */
    @Test
    void theEndIsNotToldToWhoIsBehind() {
        state = "in";
        rows = 170;
        allOfIt();
        show.back(Deck.By.MINUTES, 10);
        rows = 177;
        state = "post";
        for (int i = 0; i < 4000 && show.rewound(); i++) {
            aWhile(1);
            assertFalse(show.ended());
            assertTrue(show.badge().text().matches("\\d+ MIN BEHIND|REWOUND|LIVE"), show.badge().text());
        }
        aWhile(120);
        assertTrue(card().startsWith("Final"), card());
        assertTrue(show.back(Deck.By.BIG, 0), "and after it one may go back just the same");
        aWhile(3);
        assertNull(show.card());
        assertTrue(show.rewound() && !show.ended() && !show.empty());
    }

    /** He stops a game that is on: it stands, and is behind by choice afterwards. */
    @Test
    void aLiveGameStandsStillWhenHeSaysSo() {
        state = "in";
        rows = 20;
        allOfIt();
        show.pause(true);
        rows = 40;
        double at = show.at();
        aWhile(300);
        assertEquals(at, show.at());
        assertEquals("PAUSED", show.badge().text());
        show.pause(false);
        int n = played.size();
        aWhile(5);
        allOfIt();
        assertEquals(acted().subList(acted().indexOf(played.get(n - 1)), acted().size()), played.subList(n - 1, played.size()));
    }
}
