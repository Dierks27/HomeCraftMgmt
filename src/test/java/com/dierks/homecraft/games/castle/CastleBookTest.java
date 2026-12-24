package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.dressup.Goal;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleBook.Chapter;
import com.dierks.homecraft.games.castle.CastleBook.Facts;
import com.dierks.homecraft.games.castle.CastleBook.Page;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Seat;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.TapBox;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The castle's book: every page fits, its list leads where it says, its numbers are the rules', it gives nothing away and
 * uses none of the words the games never use; and the four stands are where a hand gets to them and to nothing else.
 */
class CastleBookTest {

    private static final List<Facts> FACTS = List.of(Facts.shipped(), new Facts(false, 1), new Facts(true, 25));

    // ---- the pages ---------------------------------------------------------------------------------------------------------------

    /** The lines the game breaks a page into, if every letter were as wide as most are. */
    private static List<String> lines(String page) {
        List<String> out = new ArrayList<>();
        for (String part : page.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : part.split(" ")) {
                assertTrue(word.length() <= CastleBook.LETTERS, "too long for a line: " + word);
                if (line.length() + 1 + word.length() > CastleBook.LETTERS && !line.isEmpty()) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                line.append(line.isEmpty() ? "" : " ").append(word);
            }
            out.add(line.toString());
        }
        return out;
    }

    private static String text(Component c) {
        StringBuilder s = new StringBuilder(c instanceof TextComponent t ? t.content() : "");
        c.children().forEach(k -> s.append(text(k)));
        return s.toString();
    }

    private static List<String> pages(Chapter first, Facts f) {
        return CastleBook.book(first, f).pages().stream().map(CastleBookTest::text).toList();
    }

    private static List<Chapter> books() {
        List<Chapter> out = new ArrayList<>(List.of(Chapter.values()));
        out.add(null);
        return out;
    }

    @Test
    void everyPageFits() {
        Set<String> over = new TreeSet<>();
        for (Facts f : FACTS) {
            for (String page : pages(null, f)) {
                List<String> lines = lines(page);
                if (lines.size() > CastleBook.LINES) {
                    over.add(lines.size() + " lines:\n" + String.join("\n", lines) + "\n");
                }
                assertTrue(page.length() <= 250, "a Bedrock page holds 256 letters: " + page);
                assertTrue(page.chars().allMatch(c -> c == '\n' || c >= ' ' && c < 127), "plain letters only: " + page);
                assertTrue(lines.get(0).length() <= 16, "a bold title is wider: " + lines.get(0));
            }
        }
        assertEquals(Set.of(), over);
    }

    /** What a letter of the game's own font takes of a page's 114, bold a dot more: none of ours is wider than a letter counted here. */
    @Test
    void theWidestLettersFitAsWell() {
        assertTrue(CastleBook.LETTERS * 6 <= 114 && 16 * 7 <= 114);
        for (Facts f : FACTS) {
            for (String page : pages(null, f)) {
                assertTrue(page.indexOf('@') < 0 && page.indexOf('~') < 0, "those two are wider: " + page);
            }
        }
    }

    /** What it tells to type is refused in a game (the castle is one) or not: it says "at home" where it is. */
    @Test
    void whatItTellsToTypeWorksWhereItSays() {
        for (Facts f : FACTS) {
            for (String page : pages(null, f)) {
                assertFalse(page.contains("/hcm wardrobe") && !page.contains("at home"), page);
            }
        }
        says(said(Chapter.HOME, "Come Again!"), "/hcm play castle");
        says(said(Chapter.UNICORN, "Play the Flute"), "right-click", "controller", "left trigger");
    }

    /** Few words, short sentences: for a four-year-old to listen to. */
    @Test
    void theSentencesAreShort() {
        for (Chapter c : Chapter.values()) {
            for (Page p : CastleBook.pages(c, Facts.shipped())) {
                assertTrue(p.says().size() >= 1 && p.says().size() <= 3, p.toString());
                for (String s : String.join(" ", p.says()).split("(?<=[.!?:]) ")) {
                    assertTrue(s.split(" ").length <= 15, "too long to listen to: " + s);
                }
            }
        }
    }

    @Test
    void eachBookOpensOnItsChapterAndTheListLeadsWhereItSays() {
        for (Facts f : FACTS) {
            for (Chapter first : books()) {
                Book book = CastleBook.book(first, f);
                List<String> pages = pages(first, f);
                int list = CastleBook.begins(first, null, f);
                assertTrue(pages.get(0).startsWith(first == null ? CastleBook.LIST : CastleBook.pages(first, f).get(0).title()));
                assertTrue(pages.get(list - 1).startsWith(CastleBook.LIST));
                Map<String, Integer> links = new LinkedHashMap<>();
                for (Component line : book.pages().get(list - 1).children()) {
                    if (line.clickEvent() != null) {
                        assertEquals(ClickEvent.Action.CHANGE_PAGE, line.clickEvent().action());
                        links.put(text(line), ((ClickEvent.Payload.Int) line.clickEvent().payload()).integer());
                    }
                }
                assertEquals(Chapter.values().length, links.size());
                for (Chapter c : Chapter.values()) {
                    int n = links.get(c.title());
                    assertTrue(pages.get(n - 1).startsWith(CastleBook.pages(c, f).get(0).title()), first + ": " + c + " on page " + n);
                }
                assertEquals(pages(null, f).size(), pages.size(), "everything is in every book");
            }
        }
    }

    // ---- what it says -----------------------------------------------------------------------------------------------------------------

    private static String said(Chapter c, String title) {
        List<Page> found = CastleBook.pages(c, Facts.shipped()).stream().filter(p -> p.title().equals(title)).toList();
        assertEquals(1, found.size(), title);
        return String.join(" ", found.get(0).says());
    }

    private static void says(String page, String... words) {
        for (String w : words) {
            assertTrue(page.contains(w), "\"" + w + "\" in: " + page);
        }
    }

    @Test
    void theDancesNumbersAreItsRules() {
        assertEquals("The dance is Simon Says with your feet.", CastleBook.pages(Chapter.DANCE, Facts.shipped()).get(0).says().get(0));
        says(said(Chapter.DANCE, "The Turtle"), CastleBook.count(BallRules.STEPS) + " steps", "only " + CastleBook.count(BallRules.LITTLE));
        List<Integer> rabbit = groups(SkillLevel.NORMAL);
        assertEquals(1, rabbit.stream().distinct().count(), "always as many");
        String three = CastleBook.count(rabbit.get(0));
        says(said(Chapter.DANCE, "The Rabbit"), "shows you " + three + " tiles", "come " + three + " more");
        List<Integer> fox = groups(SkillLevel.HARD);
        assertEquals(2, fox.size(), "first so many, and then so many");
        says(said(Chapter.DANCE, "The Fox"), CastleBook.count(fox.get(0)) + " tiles, and then " + CastleBook.count(fox.get(1)),
                CastleBook.count(BallRules.BELLS) + " bells");
        assertEquals(1, BallRules.size(SkillLevel.EASY, 0), "the turtle's come one by one");
    }

    private static List<Integer> groups(SkillLevel level) {
        List<Integer> out = new ArrayList<>();
        for (int at = 0; at < BallRules.STEPS; at += out.get(out.size() - 1)) {
            out.add(BallRules.size(level, at));
        }
        return out;
    }

    @Test
    void theTeaPartysNumbersAreItsRules() {
        says(said(Chapter.TEA, "How It Starts"), CastleBook.count(TeaRules.LAYING) + " times");
        says(said(Chapter.TEA, "The Turtle"), CastleBook.count(TeaRules.courses(SkillLevel.EASY).size()) + " times", "only once");
        assertEquals(1, TeaRules.LITTLE.size());
        says(said(Chapter.TEA, "The Rabbit"), CastleBook.count(TeaRules.courses(SkillLevel.NORMAL).size()) + " times");
        says(said(Chapter.TEA, "The Fox"), CastleBook.count(TeaRules.courses(SkillLevel.HARD).size()) + " times", "swap seats");
        List<TeaRules.Course> fox = TeaRules.courses(SkillLevel.HARD);
        assertTrue(fox.get(0).swaps() == 0 && fox.get(fox.size() - 1).swaps() > 0, "near the end they swap");
        for (SkillLevel l : List.of(SkillLevel.EASY, SkillLevel.NORMAL)) {
            assertTrue(TeaRules.courses(l).stream().allMatch(c -> c.swaps() == 0));
        }
        says(said(Chapter.TEA, "And Then?"), "a new lid", "want two things");
        assertTrue(TeaRules.courses(SkillLevel.NORMAL).stream().anyMatch(c -> java.util.Arrays.stream(c.wishes()).anyMatch(n -> n > 1)));
        says(said(Chapter.TEA, "The Fox's Bells"), CastleBook.count(TeaRules.BELLS) + " bells");
        says(said(Chapter.TEA, "No More Bells?"), CastleBook.count(TeaRules.SAFE) + " times");
        says(said(Chapter.TEA, "Had Enough?"), CastleBook.count(TeaRules.FOX_DONE) + " times");
        says(said(Chapter.TEA, "The End"), CastleBook.count(TeaRules.BITES) + " times");
    }

    @Test
    void theOthersNumbersAreTheirRules() {
        says(said(Chapter.CROWN, "The Crown Game"), CastleBook.count(HuntRules.JEWELS) + " jewels");
        says(said(Chapter.CROWN, "Hide Them!"), CastleBook.count(HuntRules.JEWELS) + " things");
        says(said(Chapter.CROWN, "The End"), CastleBook.count(Goal.TIARA.target()) + " times");
        says(said(Chapter.ROSES, "The Three Roses"), CastleBook.count(CastleActivity.values().length) + " roses");
        says(said(Chapter.HOME, "Going Home"), "count to " + CastleBook.count(HomeDoor.TICKS / 20));
        for (Facts f : FACTS) {
            String end = CastleBook.pages(Chapter.CROWN, f).getLast().says().getLast();
            assertTrue(end.contains(f.tiaras() == 1 ? "once" : CastleBook.count(f.tiaras()) + " times"), end);
        }
        assertEquals(List.of("no", "one", "two", "twelve", "13"), java.util.stream.IntStream.of(0, 1, 2, 12, 13)
                .mapToObj(CastleBook::count).toList());
    }

    /** The five kinds of thing are what the clouds show anyway; which of them, in which room, nobody says. */
    @Test
    void nothingHiddenIsToldAndTheEveningIsNotSpoiled() {
        for (Facts f : FACTS) {
            String crown = String.join("\n", CastleBook.pages(Chapter.CROWN, f).stream().map(p -> String.join(" ", p.says())).toList())
                    .toLowerCase(Locale.ROOT);
            for (String s : List.of("tea room", "ballroom", "gallery", "tower", "stable", "bridge", "empty", "help", "always in",
                    "never in", "under", "behind", "next to")) {
                assertFalse(crown.contains(s), s + ": " + crown);
            }
            for (String line : crown.split("(?<=[.!?:])\\s")) { // no thing is ever named together with a place
                boolean thing = Pattern.compile("bush|bookcase|vase|hat box|chest").matcher(line).find();
                assertFalse(thing && Pattern.compile("hall|garden|upstairs|outside|corner|window|door").matcher(line).find(), line);
            }
            if (!f.clues()) {
                assertFalse(crown.contains("cloud"), "there are none: " + crown);
            }
            for (String page : pages(null, f)) {
                String p = page.toLowerCase(Locale.ROOT);
                for (String s : List.of("firework", "ode to joy", "present", "gift", "balcony", "golden bush")) {
                    assertFalse(p.contains(s), "that is for them to find out: " + page);
                }
            }
        }
    }

    /** The words of {@code GamesCopyTest}: the book is said to a child, so none of them, wherever it is written. */
    @Test
    void theGamesWordsRuleHoldsHereToo() {
        Pattern never = Pattern.compile("(?i)\\b(bet|house|almost|lucky|hot|due|die|dead|lose your)\\b|wager|gambl|casino|jackpot"
                + "|so\\s+close|big\\s+win");
        for (Facts f : FACTS) {
            for (String page : pages(null, f)) {
                assertFalse(never.matcher(page).find(), page);
            }
        }
    }

    // ---- the stands ------------------------------------------------------------------------------------------------------------------------

    private static final CastleSite SITE = FakeStage.SITE;

    private static FakeStage castle(int players) {
        FakeStage stage = new FakeStage(3);
        stage.rooms.clear();
        stage.rooms.addAll(Castle.rooms(stage.kit, () -> stage.now));
        for (int i = 0; i < players; i++) {
            stage.join(List.of("Lilah", "Dad").get(i), i == 0);
        }
        stage.run(60);
        return stage;
    }

    @Test
    void aTapOpensTheBookOnThatGameAndGivesNothing() {
        FakeStage stage = castle(1);
        Player p = stage.players.get(0);
        for (int n = 0; n < CastleBooks.STANDS.size(); n++) {
            stage.screens.clear();
            assertFalse(stage.taps.marks().containsValue(CastleBooks.BOOK + n), "nobody is near");
            stage.where.put(p, SITE.spot(CastleBooks.STANDS.get(n).spot()).ahead(1.5, 0));
            stage.run(20);
            assertTrue(stage.taps.marks().containsValue(CastleBooks.BOOK + n) && stage.sees(p).contains("castle_rules")
                    && stage.sees(p).contains("castle_reading_stand"));
            stage.tap(p, CastleBooks.BOOK + n);
            Chapter c = CastleBooks.STANDS.get(n).opens();
            assertEquals(List.of("book" + (c == null ? "" : " " + c.id())), stage.screens);
            stage.where.put(p, SITE.arrival(0));
            stage.run(20);
        }
        assertEquals(List.of(), CastleBooks.STANDS.stream().map(CastleBooks.Stand::opens).filter(c -> c != null
                && java.util.Arrays.stream(CastleActivity.values()).noneMatch(a -> Chapter.of(a) == c)).toList());
        assertTrue(stage.hands.isEmpty(), "nothing in the hand");
        stage.leave(p);
        assertTrue(stage.standing.isEmpty());
    }

    private static Area area(String spot) {
        Spot s = SITE.spot(spot);
        return SITE.area(s.x(), s.y(), s.z());
    }

    @Test
    void eachLiesBesideItsGameOnTheFloorAndOutOfTheWay() {
        assertEquals(List.of(Area.HALL, Area.BALLROOM, Area.TEA_ROOM, Area.HALL), CastleBooks.STANDS.stream().map(s -> area(s.spot())).toList());
        Cell pedestal = SITE.cell("pedestal");
        assertTrue(SITE.spot("book_tiara").from(new Spot(pedestal.x() + 0.5, 0, pedestal.z() + 0.5, 0, 0)) < 6);
        assertTrue(SITE.spot("book_hall").from(SITE.spot("gate")) < 8, "just inside the gate");
        Map<Cell, String> blocks = SITE.blocks();
        for (CastleBooks.Stand s : CastleBooks.STANDS) {
            Spot at = SITE.spot(s.spot());
            double half = CastleBooks.WIDE / 2;
            for (double[] c : new double[][]{{-half, -half}, {half, -half}, {-half, half}, {half, half}}) {
                Cell foot = new Cell((int) Math.floor(at.x() + c[0]), (int) Math.floor(at.y()), (int) Math.floor(at.z() + c[1]));
                String in = blocks.get(foot);
                assertTrue(in == null || in.contains("light["), s + " stands in " + in);
                assertNotNull(blocks.get(new Cell(foot.x(), foot.y() - 1, foot.z())), s + " stands on the floor");
            }
            // whoever reads in it stands before it
            Spot reader = at.ahead(1.3, 0);
            assertFalse(SITE.floors(new Cell((int) Math.floor(reader.x()), 0, (int) Math.floor(reader.z()))).isEmpty(), s + ": " + reader);
            for (List<Spot> way : SITE.ways()) {
                for (int i = 1; i < way.size(); i++) {
                    assertTrue(off(at, way.get(i - 1), way.get(i)) > 1.4, s + " is in Lady Thimble's way");
                }
            }
            for (int n = 0; n < 9; n++) { // nor on the dance floor, nor where the couples waltz
                Cell t = SITE.tiles().get(n);
                assertTrue(at.from(new Spot(t.x() + 1.5, 0, t.z() + 1.5, 0, 0)) > 3.5);
            }
            assertTrue(at.from(SITE.spot("waltz")) > RoyalBall.RING + 1.5, s + " is among the couples");
            for (CastleSite.PeekPlace p : SITE.peeks()) {
                assertTrue(at.from(new Spot(p.at().x() + 0.5, 0, p.at().z() + 0.5, 0, 0)) > 2 || Math.abs(p.at().y() - at.y()) > 4,
                        s + " would seem to say something of " + p);
            }
            List<Seat> seats = new ArrayList<>(SITE.stools());
            seats.addAll(SITE.benches());
            for (Seat seat : seats) {
                assertTrue(at.from(new Spot(seat.at().x() + 0.5, 0, seat.at().z() + 0.5, 0, 0)) > 1.6, s + " is before a seat");
            }
        }
    }

    /** How far {@code p} is from the line between two spots, over the floor. */
    private static double off(Spot p, Spot a, Spot b) {
        double dx = b.x() - a.x();
        double dz = b.z() - a.z();
        double k = Math.max(0, Math.min(1, ((p.x() - a.x()) * dx + (p.z() - a.z()) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(p.x() - a.x() - k * dx, p.z() - a.z() - k * dz);
    }

    /** With everything in use at once no other box comes near a book's. */
    @Test
    void nothingElseThatIsTappedIsNearABook() {
        FakeStage stage = castle(2);
        Player lilah = stage.players.get(0);
        Player dad = stage.players.get(1);
        Set<String> books = new TreeSet<>();
        for (int minute = 0; minute < 6; minute++) {
            switch (minute) {
                case 0 -> stage.where.put(lilah, SITE.spot("ballroom"));
                case 1 -> {
                    stage.tap(lilah, "level.ball:2");
                    stage.tap(lilah, "frog:0");
                }
                case 2 -> {
                    stage.where.put(dad, SITE.spot("tea_room"));
                    for (int i = 0; i < TeaRules.LAYING; i++) {
                        stage.tap(dad, CastleSite.TABLE, SITE.spot("table"));
                    }
                    stage.tap(dad, "level.tea:1");
                }
                case 3 -> {
                    stage.where.put(lilah, SITE.spot("hall"));
                    stage.tap(lilah, "level.tiara:2");
                    stage.tap(lilah, CastleSite.PEDESTAL);
                }
                case 4 -> stage.where.put(dad, SITE.spot("book_ball").ahead(1.5, 0));
                default -> {
                    stage.where.put(dad, SITE.spot("book_tea").ahead(1.5, 0));
                    stage.where.put(lilah, SITE.spot("book_hall").ahead(1.5, 0));
                }
            }
            for (int second = 0; second < 40; second++) {
                stage.run(20);
                books.addAll(clear(stage));
            }
        }
        assertEquals(Set.of("book:0", "book:1", "book:2", "book:3"), books);
    }

    /** @return the books that stand now */
    private static Set<String> clear(FakeStage stage) {
        Map<UUID, String> marks = stage.taps.marks();
        Set<String> books = new TreeSet<>();
        for (Map.Entry<UUID, String> m : marks.entrySet()) {
            FakeStage.Standing b = stage.standing.get(m.getKey());
            if (!m.getValue().startsWith(CastleBooks.BOOK) || !(b.thing instanceof TapBox box)) {
                continue;
            }
            books.add(m.getValue());
            for (Map.Entry<UUID, String> o : marks.entrySet()) {
                FakeStage.Standing s = stage.standing.get(o.getKey());
                if (o.getValue().startsWith(CastleBooks.BOOK) || !(s.thing instanceof TapBox other) || s.at.y() > b.at.y() + 4) {
                    continue;
                }
                double room = Math.max(Math.abs(s.at.x() - b.at.x()), Math.abs(s.at.z() - b.at.z())) - (box.width() + other.width()) / 2;
                assertTrue(room > 0.5, o.getValue() + " is " + room + " from " + m.getValue() + " at " + b.at);
            }
        }
        return books;
    }
}
