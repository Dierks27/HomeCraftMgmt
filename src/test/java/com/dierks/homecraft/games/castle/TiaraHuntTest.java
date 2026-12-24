package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.PeekPlace;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Shown;
import com.dierks.homecraft.games.castle.HuntRules.Phase;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whole hunts for the lost tiara in the castle, tick by tick and tap by tap: alone and for two, hidden by the castle and by
 * one of them, left in the middle. And {@link #nothingGivesAJewelAway}: the same hunt with the jewels in other places
 * looks and sounds exactly the same until one of those places is tapped.
 */
class TiaraHuntTest {

    private static final List<PeekPlace> PLACES = FakeStage.SITE.peeks();

    private final FakeStage stage = new FakeStage();
    private final TiaraHunt hunt = stage.add(new TiaraHunt(stage.kit));

    private Player inHall(String name) {
        Player p = stage.join(name, true);
        stage.walk(p, 40.5, 16, 41);
        stage.run(20);
        return p;
    }

    /** For whoever never finished one: the big tiara, the hand, a box over both, the perch, the parrot and its box. */
    private static final int INVITATION = 6;

    /** Somebody in the hall who hunted before. */
    private Player again(String name, SkillLevel level) {
        java.util.UUID id = FakeStage.player(name).getUniqueId();
        stage.counters.computeIfAbsent(id, k -> new HashMap<>()).put("castle.done.tiara", 1L);
        stage.counters.get(id).put("castle.usual.tiara", (long) level.number());
        return inHall(name);
    }

    private void go(Player p, int place) {
        PeekPlace at = PLACES.get(place);
        stage.where.put(p, new Spot(at.at().x() + 0.5, at.at().y(), at.at().z() + (at.at().z() % 2 == 0 ? 2.5 : -1.5), 0, 0));
    }

    private void look(Player p, int place) {
        go(p, place);
        stage.tap(p, CastleSite.PEEK + place);
    }

    private void toHall(Player p) {
        stage.walk(p, 40.5, 16, 41);
    }

    private boolean stands(EntityType type) {
        return stage.standing.values().stream().anyMatch(s -> s.body != null && s.body.type() == type);
    }

    private long clouds(Player p) {
        return stage.sees(p).stream().filter("castle_wish"::equals).count();
    }

    /** The kinds of thing that are to be seen in the clouds. */
    private long kinds() {
        return java.util.stream.IntStream.range(0, 3).filter(j -> hunt.props().has("clue." + j + ".thing")).count();
    }

    @Test
    void aWholeHuntForOne() {
        Player lilah = inHall("Lilah");
        List<String> sees = stage.sees(lilah);
        assertTrue(sees.containsAll(List.of("castle_velvet", "castle_lost_tiara_rose", "castle_jewel_red", "castle_jewel_green",
                "castle_jewel_blue", "castle_level_stand_easy", "castle_level_easy")), sees.toString());
        assertFalse(sees.contains("castle_jewelbox"), "nobody to hide them for");
        int before = stage.standing.size();

        stage.tap(lilah, CastleSite.PEDESTAL);
        assertEquals(Phase.HUNTING, hunt.rules().phase());
        assertEquals(SkillLevel.EASY, hunt.rules().level(), "her first is the turtle's");
        assertTrue(stands(EntityType.PARROT));
        stage.run(60);
        sees = stage.sees(lilah);
        assertTrue(sees.containsAll(List.of("castle_lost_tiara_rose_dark", "castle_jewel_red_dark", "castle_jewel_green_dark",
                "castle_jewel_blue_dark")), "the dark shape and its three places: " + sees);
        assertFalse(sees.contains("castle_jewel_red"), "the jewels are gone");
        stage.run(60);
        assertFalse(stands(EntityType.PARROT), "and so is the parrot");
        assertEquals(3, clouds(lilah), "three clouds");

        int n = 0;
        for (int place : hunt.rules().places()) {
            assertTrue(HuntRules.NEAR.contains(PLACES.get(place).area()));
            look(lilah, place);
            assertTrue(stage.sees(lilah).contains("castle_jewel_red") || n > 0, "out it comes");
            stage.walk(lilah, 40.5, 16, 80); // out in the garden
            stage.run(120);
            n++;
            assertEquals(3 - n, clouds(lilah));
        }
        assertEquals(Phase.FOUND, hunt.rules().phase());
        assertEquals(1, stage.tiaras.get(lilah.getUniqueId()), "written down at once");
        assertTrue(stage.kit.evening().lit(CastleActivity.TIARA), "it counts with the last find, before the show");
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        assertFalse(stands(EntityType.PARROT), "she isn't there to see it");
        toHall(lilah);
        stage.run(100);
        assertTrue(stands(EntityType.PARROT), "it brings the tiara back");
        assertTrue(stage.sees(lilah).contains("castle_lost_tiara_rose"));

        stage.tap(lilah, CastleSite.PEDESTAL);
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        assertNull(stage.crowns.get(lilah.getUniqueId()));
        stage.run(TiaraHunt.CROWNING + 4);
        assertEquals("tiara_rose", stage.crowns.get(lilah.getUniqueId()));
        assertTrue(stage.kept.isEmpty(), "for as long as she is here");
        assertEquals(2, stage.sees(lilah).stream().filter("castle_lost_tiara_rose_dark"::equals).count(), "two more to go");
        stage.run(200);
        assertFalse(stage.sees(lilah).contains("castle_perch") || stands(EntityType.PARROT), "she knows it now");
        assertEquals(before - INVITATION + FakeStage.FLOWER, stage.standing.size(), "everything else is as it was: " + stage.sees(lilah));
        assertEquals("tiara_rose", stage.crowns.get(lilah.getUniqueId()));
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty() && stage.crowns.isEmpty());
    }

    /** One hunt, the way a player does it who looks only at the pictures. @return how many places were looked into */
    private int play(Player p, long seed) {
        toHall(p);
        stage.tap(p, CastleSite.PEDESTAL);
        assertEquals(Phase.HUNTING, hunt.rules().phase());
        stage.run(120);
        Random r = new Random(seed);
        Set<Integer> looked = new HashSet<>();
        while (hunt.rules().phase() == Phase.HUNTING) {
            Set<String> kinds = new HashSet<>();
            for (FakeStage.Standing s : stage.standing.values()) {
                if (s.thing instanceof Shown d && d.model() == null && s.seenBy.isEmpty() && d.light() == 15) {
                    kinds.add(d.material().name().toLowerCase(Locale.ROOT));
                }
            }
            List<Integer> those = new ArrayList<>();
            for (int i = 0; i < PLACES.size(); i++) {
                if ((kinds.contains(PLACES.get(i).kind().block()) || hunt.rules().level() == SkillLevel.HARD) // look everywhere
                        && !looked.contains(i)) {
                    those.add(i);
                }
            }
            assertFalse(those.isEmpty(), "the pictures say where to look: " + kinds);
            int place = those.get(r.nextInt(those.size()));
            looked.add(place);
            int left = hunt.rules().left();
            look(p, place);
            if (hunt.rules().left() < left) {
                looked.clear();
                stage.run(70);
            }
        }
        toHall(p);
        stage.run(20);
        stage.tap(p, CastleSite.PEDESTAL); // at once, the parrot on its way or not
        assertEquals(Phase.IDLE, hunt.rules().phase());
        stage.run(200);
        return looked.size();
    }

    @Test
    void threeHuntsAndTheRoseTiaraIsHers() {
        Player lilah = inHall("Lilah");
        for (int i = 1; i <= 3; i++) {
            assertTrue(stage.sees(lilah).contains("castle_lost_tiara_rose"));
            play(lilah, i);
            assertEquals(i, stage.tiaras.get(lilah.getUniqueId()));
            assertEquals(i == 3 ? List.of(lilah.getUniqueId()) : List.of(), stage.kept);
        }
        Set<String> days = new HashSet<>();
        for (int d = 0; d < 5; d++) { // now it is another one each day
            stage.day++;
            stage.run(20);
            days.add(stage.sees(lilah).stream().filter(m -> m.startsWith("castle_lost_")).findFirst().orElseThrow());
        }
        assertEquals(5, days.size(), days + "");
        play(lilah, 9);
        assertEquals(1, stage.kept.size(), "she keeps it once");
        assertEquals(3, stage.tiaras.get(lilah.getUniqueId()));
        inHall("Dad");
        stage.run(20);
        assertTrue(stage.sees(lilah).contains("castle_lost_tiara_rose"), "Dad hasn't got it yet");
    }

    @Test
    void everyLevelCanBePlayedByThePicturesAlone() {
        Player lilah = inHall("Lilah");
        for (SkillLevel level : SkillLevel.values()) {
            stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TIARA, level);
            for (int i = 0; i < 15; i++) {
                toHall(lilah);
                play(lilah, i);
            }
        }
        assertEquals(45, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void theFoxIsToldNothingUntilSomebodyGentlerPlays() {
        Player lilah = again("Lilah", SkillLevel.HARD);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(130);
        assertEquals(3, clouds(lilah), "a cloud for each jewel that is gone");
        assertEquals(0, kinds(), "and nobody knows where to");
        look(lilah, hunt.rules().places()[0]);
        stage.run(80);
        assertEquals(2, clouds(lilah));
        assertEquals(0, kinds());
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TIARA, SkillLevel.NORMAL);
        stage.run(20);
        assertEquals(2, clouds(lilah));
        assertEquals(2, kinds(), "told from now on");
    }

    @Test
    void withoutTheHostessTheVaseShowsByItselfWhatItDoes() {
        int lesson = HuntRules.lesson(PLACES);
        Spot there = middle(PLACES.get(lesson));
        for (long seed = 0; seed < 40; seed++) {
            FakeStage s = new FakeStage(seed);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            Player p = s.join("Lilah", true);
            s.walk(p, 40.5, 16, 41);
            s.tap(p, CastleSite.PEDESTAL);
            assertFalse(Arrays.stream(h.rules().places()).anyMatch(n -> n == lesson), "it holds none");
            s.run(80);
            assertTrue(s.heard.stream().noneMatch(x -> x.at() != null && x.at().from(there) < 1.5));
            s.run(130);
            assertTrue(s.heard.stream().anyMatch(x -> x.at() != null && x.at().from(there) < 1.5), "the hall's vase wobbles");
            assertEquals(-1, h.rules().look(p.getUniqueId(), lesson));
        }
        Player lilah = again("Lilah", SkillLevel.EASY);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(300);
        assertTrue(stage.heard.stream().noneMatch(x -> x.at() != null && x.at().from(there) < 1.5), "not after the first");
    }

    // ---- nothing gives a jewel away ----------------------------------------------------------------------------------------------

    private static Spot middle(PeekPlace p) {
        return new Spot(p.at().x() + 0.5, p.at().y(), p.at().z() + 0.5, 0, 0);
    }

    /** Everything there is to see and hear in this moment, whoever sees it. */
    private static String moment(FakeStage s) {
        List<String> out = new ArrayList<>();
        for (FakeStage.Standing x : s.standing.values()) {
            Set<String> by = new TreeSet<>();
            x.seenBy.forEach(p -> by.add(p.getName()));
            String what = x.body == null ? x.thing.toString() : x.body.type() + " " + x.body.scale() + " " + x.body.baby() + " "
                    + x.body.outfit() + " " + x.pose;
            out.add(what + " at " + x.at + (x.everyone ? " for all" : " for " + by));
        }
        out.sort(null);
        s.lids.stream().map(c -> "lid " + c).sorted().forEach(out::add);
        out.add("hands " + new java.util.TreeMap<>(s.hands) + " hats " + new java.util.TreeMap<>(s.hats));
        return String.join("\n", out);
    }

    /**
     * A hunt in the whole castle (the hostess, the tea room and all) with the jewels in {@code three}: two visitors walk
     * past every place and tap whatever is not in {@code not}, for minutes. @return every tick, seen and heard
     */
    private static List<String> film(long seed, SkillLevel level, int[] three, Set<Integer> not, boolean first,
                                     int patience, Consumer<FakeStage> then) {
        FakeStage s = new FakeStage(seed);
        s.rooms.clear();
        s.rooms.addAll(Castle.rooms(s.kit, () -> s.now));
        s.kit.levels().littles(seed % 2 == 0); // somebody's very first is for one jewel
        TiaraHunt h = (TiaraHunt) s.rooms.stream().filter(x -> x instanceof TiaraHunt).findFirst().orElseThrow();
        List<String> out = new ArrayList<>();
        for (String name : List.of("Lilah", "Dad")) {
            if (!first) {
                s.counters.computeIfAbsent(FakeStage.player(name).getUniqueId(), k -> new HashMap<>()).put("castle.done.tiara", 1L);
            }
            Player p = s.join(name, name.equals("Lilah"));
            if (!first) {
                s.kit.levels().choose(p.getUniqueId(), CastleActivity.TIARA, level);
            }
            s.walk(p, 40.5, 16, 41);
        }
        Player lilah = s.players.get(0);
        Player dad = s.players.get(1);
        s.tap(lilah, CastleSite.PEDESTAL);
        h.rules().put(three);
        h.rules().patience(patience);
        s.heard.clear();
        Random r = new Random(seed);
        List<String> others = List.of(CastleSite.PEDESTAL, "hostess", "parrot", CastleSite.TABLE, "unicorn", "jewelbox",
                CastleSite.SEAT + 2, CastleSite.FOOD + 3, "level.tea:1");
        for (int i = 0; i < 90; i++) {
            Player who = r.nextInt(3) == 0 ? dad : lilah;
            int by = r.nextInt(PLACES.size());
            Spot past = middle(PLACES.get(by)).plus(r.nextDouble() * 3 - 1.5, 0, r.nextDouble() * 3 - 1.5);
            s.where.put(who, past); // right past it, or up to it: near or far must make no difference
            for (int t = r.nextInt(25); t >= 0; t--) {
                s.run(1);
                out.add(moment(s) + "\n" + s.heard);
                s.heard.clear();
            }
            int n = r.nextInt(PLACES.size());
            if (r.nextInt(4) == 0) {
                s.taps.press(who, others.get(r.nextInt(others.size())), s.where(who), null, s.now);
            } else if (!not.contains(n)) {
                s.taps.press(who, CastleSite.PEEK + n, s.where(who), null, s.now);
            }
            out.add(s.heard.toString());
            s.heard.clear();
        }
        assertTrue(h.rules().left() == h.rules().hidden() || patience < 30, "nobody found one");
        then.accept(s);
        s.run(1);
        out.add(moment(s) + "\n" + s.heard);
        return out;
    }

    /** Three places of the same kinds as {@code three}, none of them the same. */
    private static int[] elsewhere(int[] three, Random r) {
        int[] out = new int[3];
        for (int j = 0; j < 3; j++) {
            do {
                out[j] = r.nextInt(PLACES.size());
            } while (out[j] == three[j] || PLACES.get(out[j]).kind() != PLACES.get(three[j]).kind());
        }
        return out;
    }

    private static Set<Integer> both(int[] a, int[] b) {
        Set<Integer> out = new HashSet<>();
        Arrays.stream(a).forEach(out::add);
        Arrays.stream(b).forEach(out::add);
        return out;
    }

    @Test
    void nothingGivesAJewelAway() {
        // The same players do the same things in the same castle, and only the jewels are in other vases, bushes, chests...
        // Every thing that stands and who sees it, every light, place and look of it, every person's and animal's step, every
        // sound, sparkle, lid and wobble: the same in every tick, however near anybody comes, until one of them is tapped.
        for (long seed = 0; seed < 45; seed++) {
            Random r = new Random(seed * 31 + 7);
            SkillLevel level = SkillLevel.values()[(int) (seed % 3)];
            boolean first = seed % 9 == 0;
            int[] here = HuntRules.choose(PLACES, level, Set.of(), first, r);
            int[] there = elsewhere(here, r);
            Set<Integer> not = both(here, there);
            int one = here[(int) (seed % 3)];
            Consumer<FakeStage> tapped = s -> {
                s.run(11);
                s.taps.press(s.players.get(0), CastleSite.PEEK + one, s.where(s.players.get(0)), null, s.now);
            };
            List<String> a = film(seed, level, here, not, first, 99, tapped);
            List<String> b = film(seed, level, there, not, first, 99, tapped);
            assertEquals(a.size(), b.size());
            for (int i = 0; i < a.size() - 1; i++) {
                assertEquals(a.get(i), b.get(i), "seed " + seed + ", moment " + i + ": something differs with the jewels in "
                        + Arrays.toString(here) + " and in " + Arrays.toString(there));
            }
            assertNotEquals(a.get(a.size() - 1), b.get(b.size() - 1), "and a tap on the right place shows it (so this test sees)");
            // and with the help for whoever looks and looks in vain: it is the same wherever they are
            if (seed % 3 == 0) {
                Consumer<FakeStage> nothing = s -> {
                };
                assertEquals(film(seed, level, here, not, first, HuntRules.PATIENCE, nothing),
                        film(seed, level, there, not, first, HuntRules.PATIENCE, nothing), "seed " + seed);
            }
        }
    }

    private static List<String> boxes(FakeStage s, int place) {
        Spot m = middle(PLACES.get(place));
        return s.standing.values().stream().filter(x -> x.thing instanceof CastleStage.TapBox && x.at.from(m) < 1.3
                && Math.abs(x.at.y() - m.y()) < 1.5).map(x -> x.thing + " at " + x.at).sorted().toList();
    }

    /** What is out of a place can be tapped itself, for as long as it is out; the same whether a jewel was there or not. */
    @Test
    void whatPopsOutIsThatPlaceToATapAndSaysNothing() {
        for (int n = 0; n < PLACES.size(); n++) {
            List<List<String>> ways = new ArrayList<>();
            for (int with = 0; with < 2; with++) {
                FakeStage s = new FakeStage(3);
                TiaraHunt h = s.add(new TiaraHunt(s.kit));
                Player lilah = s.join("Lilah", true);
                s.kit.levels().done(lilah.getUniqueId(), CastleActivity.TIARA); // or the hall's vase shows her what vases do
                s.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TIARA, SkillLevel.NORMAL);
                Spot m = middle(PLACES.get(n));
                s.where.put(lilah, m.plus(0.5, 0, 1.6));
                s.run(20);
                int else1 = (n + 7) % 30;
                s.tap(lilah, CastleSite.PEDESTAL);
                h.rules().put(with == 0 ? n : (n + 15) % 30, else1, (n + 11) % 30);
                s.run(130);
                List<String> calm = boxes(s, n);
                s.tap(lilah, CastleSite.PEEK + n);
                List<String> out = new ArrayList<>(boxes(s, n));
                assertTrue(out.size() > calm.size(), "a box over what comes out of " + PLACES.get(n));
                ways.add(out);
                s.heard.clear();
                s.run(20);
                assertEquals(out, boxes(s, n), "as long as it is out");
                s.run(200);
                assertEquals(calm, boxes(s, n), "and gone with it");
            }
            assertEquals(ways.get(0), ways.get(1), "a jewel or none: the same boxes at " + PLACES.get(n));
        }
    }

    /** What {@code p} sees and hears in this moment, wherever they are. */
    private static String forOne(FakeStage s, Player p) {
        List<String> out = new ArrayList<>();
        for (FakeStage.Standing x : s.standing.values()) {
            if (x.body != null || x.everyone || x.seenBy.contains(p)) {
                out.add((x.body == null ? x.thing.toString() : x.body.type() + " " + x.pose) + " at " + x.at);
            }
        }
        out.sort(null);
        s.lids.stream().map(c -> "lid " + c).sorted().forEach(out::add);
        s.heard.stream().filter(h -> h.at() != null).forEach(h -> out.add(h.toString()));
        s.heard.clear();
        return String.join("\n", out) + s.hats;
    }

    /** She hides them in {@code three}, tapping each more than once, and goes and looks at them again while Dad hunts. */
    private static List<String> hidden(long seed, int[] three, Set<Integer> not) {
        FakeStage s = new FakeStage(seed);
        TiaraHunt h = s.add(new TiaraHunt(s.kit));
        Player lilah = s.join("Lilah", true);
        Player dad = s.join("Dad", true);
        s.kit.levels().choose(dad.getUniqueId(), CastleActivity.TIARA, SkillLevel.NORMAL);
        s.run(20);
        s.tap(lilah, "jewelbox");
        List<String> out = new ArrayList<>();
        Random r = new Random(seed);
        for (int place : three) {
            for (int k = 0; k < 3; k++) { // a small hand taps three times
                s.taps.press(lilah, CastleSite.PEEK + place, s.where(lilah), null, s.now);
                for (int t = 0; t < 12; t++) {
                    s.run(1);
                    out.add(forOne(s, dad));
                }
            }
        }
        assertEquals(Phase.HUNTING, h.rules().phase());
        assertEquals(3, h.rules().left(), "nobody has found one");
        for (int i = 0; i < 60; i++) {
            int n = r.nextInt(PLACES.size());
            if (i % 5 == 0) { // one of her own
                s.taps.press(lilah, CastleSite.PEEK + three[i / 5 % 3], s.where(lilah), null, s.now);
            } else if (!not.contains(n)) {
                s.taps.press(i % 2 == 0 ? dad : lilah, CastleSite.PEEK + n, s.where(dad), null, s.now);
            }
            for (int t = r.nextInt(25) + 11; t >= 0; t--) {
                s.run(1);
                out.add(forOne(s, dad));
            }
        }
        assertEquals(3, h.rules().left(), "they are for Dad to find");
        return out;
    }

    @Test
    void nothingGivesAwayWhatSomebodyHid() {
        // what Dad sees and hears is the same wherever she hides them, however often she taps there, then and later
        for (long seed = 0; seed < 12; seed++) {
            Random r = new Random(seed);
            int[] here = HuntRules.choose(PLACES, SkillLevel.NORMAL, Set.of(), false, r);
            int[] there = elsewhere(here, r);
            List<String> a = hidden(seed, here, both(here, there));
            List<String> b = hidden(seed, there, both(here, there));
            assertEquals(a.size(), b.size());
            for (int i = 0; i < a.size(); i++) {
                assertEquals(a.get(i), b.get(i), "seed " + seed + ", moment " + i);
            }
        }
    }

    @Test
    void onlyTheThreePicturesTellTheKind() {
        // other kinds of thing altogether: then the pictures over the cushion differ, and still nothing else does
        Set<String> blocks = new HashSet<>();
        for (Peek k : Peek.values()) {
            blocks.add("material=" + k.block().toUpperCase(Locale.ROOT) + ",");
        }
        for (long seed = 100; seed < 115; seed++) {
            Random r = new Random(seed);
            int[] here = HuntRules.choose(PLACES, SkillLevel.NORMAL, Set.of(), false, r);
            int[] there = HuntRules.choose(PLACES, SkillLevel.NORMAL, both(here, here), false, r);
            List<String> a = film(seed, SkillLevel.NORMAL, here, both(here, there), false, 99, s -> {
            });
            List<String> b = film(seed, SkillLevel.NORMAL, there, both(here, there), false, 99, s -> {
            });
            for (int i = 0; i < a.size(); i++) {
                assertEquals(without(a.get(i), blocks), without(b.get(i), blocks), "seed " + seed + ", moment " + i);
            }
        }
    }

    /** Without the vanilla blocks shown over the cushion. */
    private static String without(String moment, Set<String> blocks) {
        CastleSite.Cell c = FakeStage.SITE.cell("pedestal");
        String at = "at Spot[x=" + (c.x() + 0.5);
        StringBuilder out = new StringBuilder();
        for (String line : moment.split("\n")) {
            if (!(line.contains("model=null") && line.contains(at) && blocks.stream().anyMatch(line::contains))) {
                out.append(line).append('\n');
            }
        }
        return out.toString();
    }

    @Test
    void anUntouchedPlaceDoesNothingAtAll() {
        for (long seed = 0; seed < 20; seed++) {
            FakeStage s = new FakeStage(seed);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            s.counters.computeIfAbsent(FakeStage.player("Lilah").getUniqueId(), k -> new HashMap<>()).put("castle.done.tiara", 1L);
            Player p = s.join("Lilah", true);
            s.walk(p, 40.5, 16, 41);
            s.tap(p, CastleSite.PEDESTAL);
            for (int i = 0; i < PLACES.size(); i++) {
                s.where.put(p, middle(PLACES.get(i)).plus(0, 0, 1));
                s.run(30);
            }
            for (PeekPlace place : PLACES) {
                Spot m = middle(place);
                assertTrue(s.heard.stream().noneMatch(x -> x.at() != null && x.at().from(m) < 2.5
                        && Math.abs(x.at().y() - m.y()) < 4), "a sound or a sparkle at " + place);
                assertTrue(s.standing.values().stream().noneMatch(x -> x.at.from(m) < 2.5 && Math.abs(x.at.y() - m.y()) < 4),
                        "something stands at " + place);
            }
            assertTrue(s.lids.isEmpty());
            assertEquals(3, h.rules().left());
        }
    }

    // ---- the places ------------------------------------------------------------------------------------------------------------------

    @Test
    void everyPlaceAlwaysAnswersHuntOrNot() {
        Player lilah = again("Lilah", SkillLevel.EASY); // or she would be shown what to do meanwhile
        int calm = stage.standing.size() - 3; // the three roses have their boxes while somebody is there
        for (boolean on : new boolean[]{false, true}) {
            if (on) {
                toHall(lilah);
                stage.tap(lilah, CastleSite.PEDESTAL);
                stage.run(260); // the parrot gone
                hunt.rules().patience(99); // or she would find them all on the way
                calm = stage.standing.size() - 3;
            }
            Set<Integer> not = both(hunt.rules().places(), hunt.rules().places());
            for (int n = 0; n < PLACES.size(); n++) {
                Set<String> ways = new HashSet<>();
                for (int k = 0; k < 3; k++) {
                    if (on && not.contains(n)) {
                        continue;
                    }
                    go(lilah, n);
                    stage.run(20);
                    stage.heard.clear();
                    stage.tap(lilah, CastleSite.PEEK + n);
                    Spot m = middle(PLACES.get(n));
                    assertTrue(stage.heard.stream().anyMatch(x -> x.at() != null && x.at().from(m) < 1), "silent: " + PLACES.get(n));
                    stage.run(30);
                    ways.add(new TreeSet<>(stage.sounds()).toString());
                    if (PLACES.get(n).kind() == Peek.HAT_BOX) {
                        assertTrue(stage.hats.containsKey(lilah.getUniqueId()), "a hat on her head");
                    }
                    if (k == 1) {
                        stage.tap(lilah, CastleSite.PEEK + n); // again in the middle of it
                    }
                    stage.run(240);
                    long bell = stage.kit.visitors(Area.TOWER_ROOM).size(); // up there it has its box to tap, in the hall the roses
                    long roses = stage.kit.visitors(Area.HALL).isEmpty() ? 0 : 3;
                    assertEquals(calm + bell + roses, stage.standing.size(), "something is left at " + PLACES.get(n) + ": " + stage.sees(lilah));
                    assertTrue(stage.lids.isEmpty() && stage.hats.isEmpty(), PLACES.get(n) + "");
                }
                Peek kind = PLACES.get(n).kind();
                assertTrue(ways.isEmpty() || kind == Peek.HAT_BOX || ways.size() >= 2, "not the same each time: " + PLACES.get(n));
            }
        }
    }

    @Test
    void aNewHatStaysItsOwnTenSeconds() {
        Player lilah = inHall("Lilah");
        int[] boxes = {3, 9};
        look(lilah, boxes[0]);
        stage.run(150);
        Object first = stage.hats.get(lilah.getUniqueId());
        look(lilah, boxes[1]);
        stage.run(40);
        Object second = stage.hats.get(lilah.getUniqueId());
        assertNotEquals(first, second);
        stage.run(120);
        assertEquals(second, stage.hats.get(lilah.getUniqueId()), "the first one's time is up, not this one's");
        stage.run(80);
        assertTrue(stage.hats.isEmpty());
        look(lilah, boxes[0]);
        stage.run(40);
        stage.leave(lilah);
        assertTrue(stage.hats.isEmpty() && stage.lids.isEmpty() && stage.standing.isEmpty());
    }

    // ---- for two ------------------------------------------------------------------------------------------------------------------------

    @Test
    void twoHuntTogetherAndBothAreCrowned() {
        Player lilah = inHall("Lilah");
        Player dad = again("Dad", SkillLevel.HARD);
        assertTrue(stage.sees(dad).contains("castle_jewelbox"));
        stage.tap(dad, CastleSite.PEDESTAL);
        assertEquals(SkillLevel.EASY, hunt.rules().level(), "her first, whoever begins");
        stage.run(130);
        int[] at = hunt.rules().places();
        look(dad, at[0]);
        look(lilah, at[1]);
        stage.tap(dad, CastleSite.PEEK + at[1]);
        assertEquals(1, hunt.rules().left(), "two at one place find one");
        look(lilah, at[2]);
        assertEquals(1, stage.tiaras.get(lilah.getUniqueId()));
        assertEquals(1, stage.tiaras.get(dad.getUniqueId()));
        toHall(lilah);
        stage.walk(dad, 18.5, 38, 26.5); // up in the tower
        stage.run(200);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(TiaraHunt.CROWNING + 4);
        assertEquals(Set.of(lilah.getUniqueId(), dad.getUniqueId()), stage.crowns.keySet());
        assertEquals(1, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        assertEquals(2, stage.kit.levels().times(dad.getUniqueId(), CastleActivity.TIARA));
        stage.leave(dad);
        assertEquals(Set.of(lilah.getUniqueId()), stage.crowns.keySet());
        stage.leave(lilah);
        assertTrue(stage.standing.isEmpty());
    }

    @Test
    void oneHidesForTheOtherBehindTheCurtain() {
        Player lilah = again("Lilah", SkillLevel.NORMAL);
        Player dad = again("Dad", SkillLevel.NORMAL);
        stage.tap(lilah, "jewelbox");
        assertEquals(Phase.HIDING, hunt.rules().phase());
        stage.run(30);
        assertTrue(stage.sees(dad).contains("castle_curtain"));
        assertFalse(stage.sees(dad).contains("castle_wish") || stage.sees(dad).contains("BOOKSHELF"));
        List<String> how = stage.sees(lilah);
        assertFalse(how.contains("castle_curtain"), "she isn't the one who must not look");
        assertTrue(how.containsAll(List.of("FLOWERING_AZALEA", "BOOKSHELF", "DECORATED_POT", "PINK_SHULKER_BOX", "CHEST",
                "castle_jewel_red")), "where one can hide it, and it drops in: " + how);
        stage.heard.clear();
        stage.tap(lilah, CastleSite.PEDESTAL);
        assertFalse(stage.heard.isEmpty(), "and they hop when she asks");
        assertEquals("castle_jewel_red", stage.hands.get(lilah.getUniqueId()));
        stage.tap(dad, CastleSite.PEDESTAL);
        stage.tap(dad, "jewelbox");
        assertEquals(lilah.getUniqueId(), hunt.rules().hider(), "one at a time");
        int[] hers = {0, 12, 21};
        for (int j = 0; j < 3; j++) {
            go(lilah, hers[j]);
            stage.run(20);
            stage.heard.clear();
            stage.tap(lilah, CastleSite.PEEK + hers[j]);
            Spot m = middle(PLACES.get(hers[j]));
            for (int t = 0; t < 40; t++) {
                assertTrue(stage.standing.values().stream().noneMatch(x -> x.at.from(m) < 2 && (x.everyone || x.seenBy.contains(dad))),
                        "Dad sees nothing of it");
                assertTrue(stage.standing.values().stream().noneMatch(x -> x.body != null && x.at.from(m) < 2));
                assertTrue(stage.heard.stream().noneMatch(x -> x.at() != null && x.at().from(m) < 2), "and hears nothing");
                stage.run(1);
            }
            assertTrue(stage.lids.isEmpty());
            stage.tap(lilah, CastleSite.PEEK + hers[j]); // the same place again: no
            assertEquals(j == 0 ? "castle_jewel_green" : j == 1 ? "castle_jewel_blue" : null, stage.hands.get(lilah.getUniqueId()));
            assertEquals(3, hunt.rules().left());
            assertTrue(stage.sees(lilah).stream().anyMatch(x -> x.startsWith("castle_jewel_") && !x.endsWith("dark")),
                    "but she sees that there is one in there");
        }
        assertEquals(Phase.HUNTING, hunt.rules().phase());
        assertNull(stage.hands.get(lilah.getUniqueId()));
        toHall(dad);
        stage.run(60);
        List<String> sees = stage.sees(dad);
        assertFalse(sees.contains("castle_curtain"));
        assertTrue(sees.containsAll(List.of("DECORATED_POT", "CHEST")), "what she put them in: " + sees);
        for (int p : hers) {
            look(dad, p);
        }
        stage.run(80);
        toHall(dad);
        stage.run(40);
        assertFalse(stands(EntityType.PARROT), "it had nothing to do with this one");
        stage.tap(dad, CastleSite.PEDESTAL);
        stage.run(TiaraHunt.REST + 40);
        assertEquals(2, stage.crowns.size(), "both have a crown");
        long red = stage.sees(lilah).stream().filter("castle_jewel_red"::equals).count();
        assertEquals(red + 1, stage.sees(dad).stream().filter("castle_jewel_red"::equals).count(), "his turn at the jewel box");
        stage.tap(dad, "jewelbox");
        assertEquals(dad.getUniqueId(), hunt.rules().hider());
    }

    @Test
    void whoeverHidThemMayFetchThemOnlyWhenNobodyElseLooks() {
        for (boolean goes : new boolean[]{true, false}) {
            FakeStage s = new FakeStage(4);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            Player lilah = s.join("Lilah", true);
            Player dad = s.join("Dad", true);
            s.run(20);
            s.tap(lilah, "jewelbox");
            int[] hers = {0, 12, 21};
            for (int p : hers) {
                s.tap(lilah, CastleSite.PEEK + p);
            }
            for (int p : hers) {
                s.tap(lilah, CastleSite.PEEK + p);
            }
            assertEquals(3, h.rules().left());
            if (goes) {
                s.leave(dad);
            } else { // he is there, and has forgotten all about it
                s.run(20 * (TiaraHunt.HIDING_SECONDS + 2));
            }
            for (int p : hers) {
                s.tap(lilah, CastleSite.PEEK + p);
            }
            assertEquals(Phase.FOUND, h.rules().phase());
        }
    }

    @Test
    void aJewelAndAFoodNeverShareAHand() {
        TeaParty tea = stage.add(new TeaParty(stage.kit, () -> stage.now));
        Player lilah = inHall("Lilah");
        Player dad = inHall("Dad");
        java.util.UUID id = lilah.getUniqueId();
        stage.walk(lilah, 23, 16, 46);
        for (int i = 0; i < TeaRules.LAYING; i++) {
            stage.tap(lilah, CastleSite.TABLE);
        }
        stage.run(20 * 12); // they come, and the lid lifts by itself
        List<TeaRules.Food> board = tea.rules().board();
        stage.tap(lilah, CastleSite.FOOD + 2);
        assertEquals(board.get(2), tea.hand(id));
        stage.tap(lilah, "jewelbox");
        assertNull(tea.hand(id), "the food is on the sideboard again");
        assertEquals("castle_jewel_red", stage.hands.get(id));
        stage.heard.clear();
        stage.tap(lilah, CastleSite.FOOD + 3);
        assertFalse(stage.heard.isEmpty());
        assertEquals("castle_jewel_red", stage.hands.get(id), "first the jewels");
        assertNull(tea.hand(id));
        for (int p : new int[]{0, 12, 21}) {
            stage.tap(lilah, CastleSite.PEEK + p);
        }
        assertNull(stage.hands.get(id));
        stage.tap(lilah, CastleSite.FOOD + 3);
        assertEquals(board.get(3).art(), stage.hands.get(id), "and now the tea");
        assertEquals(board.get(3), tea.hand(id));
        stage.tap(dad, CastleSite.PEEK + 0);
        assertEquals(board.get(3).art(), stage.hands.get(id), "nobody takes it away from her");
        stage.leave(lilah);
        stage.tap(dad, CastleSite.FOOD + 2);
        lilah = stage.join("Lilah", true);
        stage.tap(lilah, CastleSite.FOOD + 2);
        assertEquals(board.get(2), tea.hand(id), "nothing of last time is in her way");
    }

    /** The picture that was tapped is what is hunted, and stands before the pedestal for everybody. */
    @Test
    void theChosenLevelIsHunted() {
        Player lilah = inHall("Lilah");
        Player dad = inHall("Dad");
        stage.choose(dad, "level.tiara:2");
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(130);
        assertEquals(SkillLevel.HARD, hunt.rules().level(), "though she has never hunted");
        assertEquals(0, kinds());
        assertEquals(2, stage.sees(lilah).stream().filter("castle_level_hard"::equals).count(), "on its stand and on the floor");
        stage.choose(lilah, "level.tiara:0");
        stage.run(20);
        assertEquals(SkillLevel.HARD, hunt.rules().level(), "his hunt: hers is the next");
        stage.leave(dad);
        stage.run(20);
        assertEquals(SkillLevel.EASY, hunt.rules().level(), "he has gone, so it is hers now");
        assertEquals(3, clouds(lilah));
        for (int p : hunt.rules().places()) {
            assertTrue(HuntRules.NEAR.contains(PLACES.get(p).area()));
        }
    }

    // ---- nobody gets stuck, and nobody loses anything --------------------------------------------------------------------------------

    @Test
    void theTurtleBringsTheRestNearInTheMiddleOfAHunt() {
        Player lilah = again("Lilah", SkillLevel.NORMAL);
        stage.tap(lilah, CastleSite.PEDESTAL);
        int garden = 27;
        int tower = 20;
        hunt.rules().put(garden, 14, 24); // two vases or bushes a long way off, and a bookcase in the ballroom
        stage.run(130);
        List<String> pictures = stage.sees(lilah);
        assertEquals(Peek.VASE, PLACES.get(garden).kind());
        assertEquals(Peek.VASE, PLACES.get(tower).kind());
        look(lilah, 0); // the hall's vase: empty
        stage.kit.levels().choose(lilah.getUniqueId(), CastleActivity.TIARA, SkillLevel.EASY);
        stage.run(100);
        int[] now = hunt.rules().places();
        for (int p : now) {
            assertTrue(HuntRules.NEAR.contains(PLACES.get(p).area()), "near by: " + PLACES.get(p));
        }
        assertEquals(14, now[1], "that one was near already");
        assertEquals(Peek.VASE, PLACES.get(now[0]).kind());
        assertNotEquals(0, now[0], "not where she has looked");
        toHall(lilah);
        stage.run(80);
        Set<String> later = new TreeSet<>(stage.sees(lilah));
        assertEquals(new TreeSet<>(pictures), later, "and the pictures are as true as before");
        for (int p : now) {
            look(lilah, p);
        }
        assertEquals(Phase.FOUND, hunt.rules().phase());
    }

    @Test
    void theThirdOneIsTheRoseTiaraWhateverLayThere() {
        Player lilah = FakeStage.player("Lilah");
        stage.tiaras.put(lilah.getUniqueId(), 3);
        stage.tiaras.put(FakeStage.player("Dad").getUniqueId(), 2);
        lilah = again("Lilah", SkillLevel.NORMAL);
        while (stage.sees(lilah).contains("castle_lost_tiara_rose")) {
            stage.day++;
            stage.run(20);
        }
        stage.tap(lilah, CastleSite.PEDESTAL);
        Player dad = again("Dad", SkillLevel.NORMAL);
        for (int p : hunt.rules().places()) {
            look(dad, p);
        }
        toHall(dad);
        stage.run(100);
        stage.tap(dad, CastleSite.PEDESTAL);
        stage.run(20);
        assertTrue(stage.sees(lilah).contains("castle_lost_tiara_rose"), "his is on its way");
        stage.run(TiaraHunt.CROWNING);
        assertEquals("tiara_rose", stage.crowns.get(dad.getUniqueId()));
        assertNotEquals("tiara_rose", stage.crowns.get(lilah.getUniqueId()));
        assertEquals(List.of(dad.getUniqueId()), stage.kept);
    }

    @Test
    void whoeverGoesHomeBeforeTheCrowningHasItTheNextTime() {
        for (boolean alone : new boolean[]{true, false}) {
            FakeStage s = new FakeStage(8);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            Player lilah = s.join("Lilah", true);
            java.util.UUID id = lilah.getUniqueId();
            s.tiaras.put(id, 2);
            Player dad = alone ? null : s.join("Dad", true);
            s.run(20);
            s.tap(lilah, CastleSite.PEDESTAL);
            for (int p : h.rules().places()) {
                s.tap(lilah, CastleSite.PEEK + p);
            }
            assertEquals(1, s.kit.levels().times(id, CastleActivity.TIARA), "the hunt is done, whatever comes");
            s.leave(lilah); // bedtime
            assertTrue(s.kept.isEmpty());
            if (dad != null) {
                s.run(100);
                s.tap(dad, CastleSite.PEDESTAL);
                s.run(300);
                assertTrue(s.kept.isEmpty());
            }
            s.kit.levels().forget(id); // another day: only what was written down is known
            lilah = s.join("Lilah", true);
            s.run(20);
            assertTrue(s.kept.isEmpty());
            s.run(60);
            assertEquals(List.of(id), s.kept, "here it is");
            assertEquals("tiara_rose", s.crowns.get(id));
            s.leave(lilah);
            s.kit.levels().forget(id);
            s.join("Lilah", true);
            s.run(100);
            assertEquals(1, s.kept.size(), "told once");
        }
    }

    @Test
    void oneHuntCountsOnceForWhoeverHunted() {
        Player lilah = again("Lilah", SkillLevel.NORMAL);
        Player dad = again("Dad", SkillLevel.NORMAL);
        stage.tap(lilah, CastleSite.PEDESTAL);
        for (int p : hunt.rules().places()) {
            look(lilah, p);
        }
        assertEquals(1, stage.tiaras.get(lilah.getUniqueId()));
        stage.leave(lilah);
        lilah = inHall("Lilah"); // back at once, and it shines still
        toHall(dad);
        stage.run(100);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(300);
        assertEquals(1, stage.tiaras.get(lilah.getUniqueId()), "one hunt is one hunt");
        assertEquals(2, stage.kit.levels().times(lilah.getUniqueId(), CastleActivity.TIARA));
        assertFalse(stage.tiaras.containsKey(dad.getUniqueId()), "he looked for nothing");
        assertEquals("tiara_rose", stage.crowns.get(lilah.getUniqueId()), "a crown she has all the same");
    }

    @Test
    void aSillyHatMakesWayForTheCrown() { // the stage says no to a crown under a hat
        Player lilah = again("Lilah", SkillLevel.NORMAL);
        stage.tap(lilah, CastleSite.PEDESTAL);
        hunt.rules().put(0, 1, 3);
        stage.run(130);
        look(lilah, 0);
        look(lilah, 1);
        look(lilah, 3); // the hat box
        stage.run(60);
        assertEquals(1, stage.hats.size());
        toHall(lilah);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(TiaraHunt.CROWNING + 4);
        assertTrue(stage.hats.isEmpty() && stage.crowns.size() == 1);
    }

    @Test
    void whoeverTapsAndTapsSeesItAllTheSame() {
        Player lilah = inHall("Lilah");
        for (int n : new int[]{3, 0, 1, 2, 4}) { // the hall's five
            go(lilah, n);
            int hat = 0;
            Set<String> out = new HashSet<>();
            Set<EntityType> who = new HashSet<>();
            for (int k = 0; k < 40; k++) {
                stage.heard.clear();
                stage.tap(lilah, CastleSite.PEEK + n);
                Spot m = middle(PLACES.get(n));
                assertTrue(stage.heard.stream().anyMatch(x -> x.at() != null && x.at().from(m) < 1), "every tap is answered");
                stage.run(3);
                hat += stage.hats.isEmpty() ? 0 : 1;
                stage.standing.values().stream().filter(x -> x.at.from(m) < 1.6).forEach(x -> {
                    if (x.body != null) {
                        who.add(x.body.type());
                    } else if (x.thing instanceof Shown d && d.model() != null) {
                        out.add(d.model());
                    }
                });
            }
            switch (PLACES.get(n).kind()) {
                case HAT_BOX -> assertTrue(hat > 30, "a hat on her head nearly all the time: " + hat);
                case VASE -> assertTrue(out.contains("hcm:castle_daisy") && who.contains(EntityType.CHICKEN), out + " " + who);
                case CASE -> assertTrue(out.contains("hcm:castle_book") && who.contains(EntityType.CAT), out + " " + who);
                case CHEST -> assertEquals(3, out.size(), out + "");
                case BUSH -> assertTrue(out.size() == 3 && who.size() == 2, out + " " + who);
            }
            stage.run(260);
            assertTrue(stage.lids.isEmpty() && stage.hats.isEmpty());
        }
    }

    @Test
    void whoeverLeavesWhileTheyAreHiddenTheHuntGoesOn() {
        for (int j = 0; j < 3; j++) {
            FakeStage s = new FakeStage(j);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            Player lilah = s.join("Lilah", true);
            Player dad = s.join("Dad", false);
            s.run(20);
            s.tap(dad, "jewelbox");
            for (int i = 0; i < j; i++) {
                s.tap(dad, CastleSite.PEEK + (20 + i));
            }
            s.leave(dad);
            assertEquals(Phase.HUNTING, h.rules().phase(), "the castle hides the rest");
            for (int p : h.rules().places()) {
                s.tap(lilah, CastleSite.PEEK + p);
            }
            assertEquals(Phase.FOUND, h.rules().phase());
            s.leave(lilah);
            assertTrue(s.standing.isEmpty());
        }
        Player lilah = inHall("Lilah");
        Player dad = inHall("Dad");
        stage.tap(lilah, "jewelbox");
        stage.tap(lilah, CastleSite.PEEK + 4);
        stage.leave(dad);
        assertEquals(Phase.IDLE, hunt.rules().phase(), "nobody to hide them for");
        assertTrue(stage.hands.isEmpty());
        assertTrue(stage.sees(lilah).containsAll(List.of("castle_lost_tiara_rose", "castle_jewel_red")));
        stage.tap(lilah, CastleSite.PEDESTAL);
        assertEquals(Phase.HUNTING, hunt.rules().phase());
    }

    @Test
    void whoeverHidesForeverIsHelped() {
        Player lilah = inHall("Lilah");
        inHall("Dad");
        stage.tap(lilah, "jewelbox");
        stage.run(20 * (TiaraHunt.HIDING_SECONDS + 2));
        assertEquals(Phase.HUNTING, hunt.rules().phase());
        assertTrue(stage.hands.isEmpty());
        for (int p : hunt.rules().places()) {
            assertTrue(HuntRules.NEAR.contains(PLACES.get(p).area()), "for somebody's first, near by");
        }
    }

    // ---- all the rest ----------------------------------------------------------------------------------------------------------------------

    @Test
    void everyTapIsAnswered() {
        for (long seed = 0; seed < 25; seed++) {
            FakeStage s = new FakeStage(seed);
            s.add(new TiaraHunt(s.kit));
            Player lilah = s.join("Lilah", true);
            Player dad = s.join("Dad", true);
            s.run(20);
            Random r = new Random(seed);
            for (int i = 0; i < 300; i++) {
                Player p = r.nextInt(4) == 0 ? dad : lilah;
                String key = switch (r.nextInt(8)) {
                    case 0 -> CastleSite.PEDESTAL;
                    case 1 -> "jewelbox";
                    default -> CastleSite.PEEK + r.nextInt(30);
                };
                if (r.nextInt(6) == 0) {
                    s.walk(p, 40.5, 16, 42);
                }
                s.run(r.nextInt(60));
                s.run(11);
                s.heard.clear();
                s.taps.press(p, key, s.where(p), null, s.now);
                s.run(6);
                assertFalse(s.heard.isEmpty(), "seed " + seed + ": nothing happened at " + key);
            }
            assertTrue(s.most < 120, s.most + " things at once");
        }
    }

    @Test
    void whereverItIsLeftNothingStands() {
        for (long seed = 0; seed < 120; seed++) {
            FakeStage s = new FakeStage(seed);
            TiaraHunt h = s.add(new TiaraHunt(s.kit));
            Random r = new Random(seed);
            Player lilah = s.join("Lilah", r.nextBoolean());
            if (r.nextBoolean()) {
                s.join("Dad", r.nextBoolean());
            }
            s.walk(lilah, 40.5, 16, 41);
            s.run(20);
            s.tap(lilah, seed % 4 == 0 ? "jewelbox" : CastleSite.PEDESTAL);
            int steps = r.nextInt(5);
            for (int i = 0; i < steps && i < 3; i++) {
                s.tap(lilah, CastleSite.PEEK + (h.rules().phase() == Phase.HUNTING ? h.rules().places()[i] : 7 + i));
                s.run(r.nextInt(70));
            }
            if (steps == 4) {
                s.run(r.nextInt(150));
                s.tap(lilah, CastleSite.PEDESTAL);
            }
            s.run(r.nextInt(100));
            if (seed % 3 == 0) {
                s.castleStops();
            } else {
                List.copyOf(s.players).forEach(s::leave);
            }
            assertTrue(s.standing.isEmpty() && s.crowns.isEmpty() && s.lids.isEmpty() && s.hands.isEmpty(), "seed " + seed);
            assertEquals(Phase.IDLE, h.rules().phase());
            Player again = s.join("Gran", true); // and the next one finds it whole
            s.run(20);
            assertTrue(s.sees(again).containsAll(List.of("castle_lost_tiara_rose", "castle_jewel_red", "castle_jewel_green",
                    "castle_jewel_blue")), s.sees(again).toString());
        }
    }

    @Test
    void withoutThePicturesThereAreNone() {
        CastleSettings d = CastleSettings.defaults();
        stage.kit.settings(() -> new CastleSettings(true, d.origin(), d.maxPlayers(), d.idleMinutes(), true, false, 2, 6));
        Player lilah = again("Lilah", SkillLevel.NORMAL);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(200);
        assertEquals(0, clouds(lilah));
        assertTrue(stage.sees(lilah).contains("castle_jewel_red_dark"));
    }

    @Test
    void everySoundIsOneOfTheGames() {
        Set<String> known = new HashSet<>();
        for (Field f : Sound.class.getDeclaredFields()) { // their names, without asking a server for them
            known.add(f.getName());
        }
        Player lilah = inHall("Lilah");
        inHall("Dad");
        stage.tap(lilah, "jewelbox");
        for (int n = 0; n < 30; n++) {
            for (int k = 0; k < 4; k++) {
                look(lilah, n);
                stage.run(70);
            }
        }
        toHall(lilah);
        stage.run(200);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(300);
        stage.tap(lilah, CastleSite.PEDESTAL);
        stage.run(200);
        stage.tap(lilah, "parrot");
        for (String s : stage.sounds()) {
            if (s.contains(".") && !s.startsWith("lid.")) {
                assertTrue(known.contains(s.replace('.', '_').toUpperCase(Locale.ROOT)), "no such sound: " + s);
            }
        }
        assertTrue(stage.count(Body.class) <= 3);
    }
}
