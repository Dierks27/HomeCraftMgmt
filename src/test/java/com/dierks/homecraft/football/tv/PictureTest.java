package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.sound.Clip;
import com.dierks.homecraft.football.sound.Clips;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The television picture of real plays: nothing leaves the screen, the ball stays on it, and no end is told too early. */
class PictureTest {

    private static Tape tape(String name) throws Exception {
        try (InputStream in = new GZIPInputStream(PictureTest.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
            return GameReader.game(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private static Slot slot(Picture p, String name) {
        return p.slots().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
    }

    private static String words(Picture p, String name) {
        Slot s = slot(p, name);
        return s.on() && s.look() instanceof Look.Words w ? w.text() : "";
    }

    @Test
    void awholeGameStaysOnTheScreenAndSpoilsNothing() throws Exception {
        for (String game : List.of("eagles_cardinals", "titans_bengals_overtime")) {
            Tape t = tape(game);
            Picture picture = new Picture(t.home(), t.away());
            int slots = picture.slots().size();
            int home = 0;
            int away = 0;
            long looked = 0;
            long unseen = 0;
            for (Play p : t.plays()) {
                Show show = Choreographer.show(p, null);
                picture.play(Picture.ready(p, show, home, away));
                for (double at = 0; at < show.length() + 1; at += 0.1) {
                    picture.at(at);
                    for (Slot s : picture.slots()) {
                        if (s.on()) {
                            inside(p, s);
                        }
                    }
                    if (p.kind().acted()) {
                        looked++;
                        Slot ball = slot(picture, "ball");
                        long carried = picture.slots().stream().filter(s -> s.on() && s.look() instanceof Look.Man m && m.pose().hasBall()).count();
                        unseen += ball.on() || carried == 1 ? 0 : 1;
                        assertTrue(carried + (ball.on() ? 1 : 0) <= 1, "two balls at " + at + " in " + p.text());
                        nobodyBefore(picture, at + " in " + p.text());
                        assertTrue(!ball.on() || ball.y() + 0.25 < Picture.HIGH, "the ball is over the top at " + at + " in " + p.text());
                        Slot band = slot(picture, "band");
                        assertTrue(!band.on() || band.y() == Picture.STRIP, "the sentence is at the foot");
                        assertTrue(!band.on() || !ball.on() || at < show.overAt() + 0.5 || ball.y() + 0.1 > band.y() + band.h(),
                                "the sentence hides the ball at " + at + " in " + p.text());
                        if (at < show.overAt()) {
                            assertEquals(String.valueOf(home), words(picture, "score 1"), p.text());
                            assertEquals(String.valueOf(away), words(picture, "score 0"), p.text());
                            assertEquals("", words(picture, "words"), p.text());
                        }
                    }
                }
                assertTrue(p.text().endsWith(words(picture, "words").replace('\n', ' ')) && !words(picture, "words").isEmpty(), p.text());
                assertEquals(String.valueOf(p.homeScore()), words(picture, "score 1"), p.text());
                assertEquals(String.valueOf(p.awayScore()), words(picture, "score 0"), p.text());
                home = p.homeScore();
                away = p.awayScore();
            }
            assertEquals(slots, picture.slots().size());
            assertTrue(slots <= 126, slots + " things to draw");
            assertTrue(unseen < looked / 100, "the ball is off the screen " + unseen + " of " + looked);
        }
    }

    /** The name over the one with the ball lies before every head, and its point is over him; the sentence lets one see how it ends. */
    @Test
    void theNamePointsAtHisManAndTheSentenceWaits() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        Picture picture = new Picture(t.home(), t.away());
        double head = 0.03 * 0.5; // so much nearer the game holds letters with a shadow, as heads and numbers are
        for (Play p : t.plays().subList(0, 60)) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            for (double at = show.snapAt(); at < show.length(); at += 0.2) {
                picture.at(at);
                Slot tag = slot(picture, "name");
                Slot arrow = slot(picture, "arrow");
                for (Slot s : picture.slots()) {
                    assertTrue(!tag.on() || !s.on() || !s.name().startsWith("man ") || s.deep() + head < tag.deep(), s.name() + " covers the name");
                }
                assertTrue(!arrow.on() || tag.on() && Math.abs(arrow.x() - slot(picture, "man " + arrow.which()).x()) < 1e-6);
                assertTrue(at > show.overAt() + 0.5 || !p.kind().acted() || show.length() < show.overAt() + 1.8 || !slot(picture, "words").on(), "too soon: " + p.text());
            }
        }
    }

    /** What the announcer says stands on the score strip, and on the sentence when that is there; nothing else moves for it. */
    @Test
    void theAnnouncersCaption() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        Picture with = new Picture(t.home(), t.away());
        Picture without = new Picture(t.home(), t.away());
        String longest = Clips.written().stream().map(Clip::words).max(Comparator.comparingDouble(Fonts::wide)).orElseThrow();
        int over = 0;
        for (Play p : t.plays().subList(0, 40)) {
            Show show = Choreographer.show(p, null);
            Picture.Ready r = Picture.ready(p, show, 0, 0);
            with.play(r);
            without.play(r);
            for (double at = 0; at < show.length(); at += 0.5) {
                with.caption(longest);
                with.at(at);
                without.at(at);
                Slot plate = slot(with, "caption plate");
                Slot said = slot(with, "caption");
                Slot band = slot(with, "band");
                assertTrue(plate.on() && said.on());
                assertEquals("Hank: \"" + longest + "\"", words(with, "caption").replace('\n', ' '));
                assertTrue(words(with, "caption").lines().count() <= 2);
                assertEquals(band.on() ? band.y() + band.h() : Picture.STRIP, plate.y(), 1e-9);
                assertTrue(plate.x() > 0 && plate.x() + plate.w() < Picture.WIDE);
                over += band.on() ? 1 : 0;
                for (int i = 0; i < with.slots().size(); i++) {
                    Slot a = with.slots().get(i);
                    Slot b = without.slots().get(i);
                    assertTrue(a.name().startsWith("caption") || a.on() == b.on() && a.x() == b.x() && a.y() == b.y(), a.name());
                }
                with.caption("");
                with.at(at);
                assertFalse(slot(with, "caption").on() || slot(with, "caption plate").on());
            }
        }
        assertTrue(over > 10);
    }

    /** Who has the ball is not hidden by those who stand round him or have hold of him. */
    private static void nobodyBefore(Picture picture, String when) {
        List<Slot> men = picture.slots().stream().filter(s -> s.on() && s.name().startsWith("man ")).toList();
        for (Slot him : men) {
            if (((Look.Man) him.look()).pose().hasBall()) {
                for (Slot o : men) {
                    assertTrue(o == him || him.y() - o.y() > 0.5 || o.deep() < him.deep(), o.name() + " hides the one with the ball at " + when);
                }
            }
        }
    }

    private static void inside(Play p, Slot s) {
        String what = s.name() + " in " + p.text() + ": " + s.x() + " " + s.y() + " " + s.w() + " " + s.h();
        assertTrue(Double.isFinite(s.x() + s.y() + s.w() + s.h() + s.deep()), what);
        assertTrue(s.w() > 0 && s.h() > 0 && s.w() < 100 && s.h() < 100, what);
        assertTrue(s.deep() > 0.1 && s.deep() < 0.2, what);
        if (s.look() instanceof Look.Plain) {
            assertTrue(s.x() >= -0.11 && s.x() + s.w() <= Picture.WIDE + 0.11, what);
            assertTrue(s.y() >= -0.05 && s.y() + s.h() <= Picture.HIGH + 0.05, what);
        } else if (s.name().startsWith("flag")) {
            double high = s.name().equals("flag") ? com.dierks.homecraft.pack.FootballArt.FLAG_H / 80.0 * s.h() : 0.7 * s.h() / 1.9;
            assertTrue(s.y() > 0 && s.y() + high < Picture.HIGH, what);
        } else if (s.name().equals("weather")) {
            assertTrue(s.y() > Picture.STRIP && s.y() < Picture.HIGH, what);
        } else if (s.look() instanceof Look.Man || s.name().equals("ball")) {
            assertTrue(s.x() > -0.2 && s.x() < Picture.WIDE + 0.2 && s.y() > -0.1 && s.y() < Picture.HIGH, what);
            boolean tall = s.look() instanceof Look.Man m && m.pose().name().startsWith("JOY");
            assertTrue(s.y() + (tall ? 19 : 15.5) / 40 * s.h() < Picture.HIGH + 0.12 || s.name().equals("ball"), "over the frame: " + what);
        } else if (s.name().startsWith("end zone name")) { // its letters stand from two to nine points over the foot of their row
            double way = s.turn() > 0 ? -1 : 1;
            for (int point : new int[]{2, 9}) {
                double x = s.x() + way * point / 40.0 * s.w();
                assertTrue(x > -0.25 && x < Picture.WIDE + 0.25, "seen beside the screen's frame: " + what);
            }
        } else if (s.look() instanceof Look.Words w && !w.text().isEmpty() && s.turn() == 0) {
            double half = 0;
            for (String row : w.text().split("\n")) {
                half = Math.max(half, Fonts.wide(row) / 80 * s.w());
            }
            assertTrue(s.x() - half > -0.15 && s.x() + half < Picture.WIDE + 0.15, what);
        }
    }

    /** Everybody is somewhere else at the very same moment: no referee slides there. */
    @Test
    void aCutIsACutForTheRefereesToo() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        int seen = 0;
        for (Play p : t.plays()) {
            Show show = Choreographer.show(p, null);
            Picture picture = new Picture(t.home(), t.away());
            picture.play(Picture.ready(p, show, 0, 0));
            double[] was = new double[Referees.MEN];
            for (int k = 0; k * 0.1 < show.length(); k++) {
                double at = k * 0.1;
                picture.at(at);
                boolean cut = k == 0 || show.extraAt() > at - 0.1 && show.extraAt() <= at;
                seen += k > 0 && cut ? 1 : 0;
                for (int i = 0; i < was.length; i++) {
                    Slot s = slot(picture, "referee " + i);
                    assertTrue(cut || !s.on() || Double.isNaN(was[i]) || Math.abs(s.x() - was[i]) < 1, "referee " + i + " slides at " + at + " in " + p.text());
                    was[i] = s.on() ? s.x() : Double.NaN;
                }
            }
        }
        assertTrue(seen > 3);
    }

    @Test
    void aFirstDownIsToldWhenThePlayIsOver() throws Exception {
        Tape t = tape("eagles_cardinals");
        int won = 0;
        for (int i = 0; i < t.plays().size(); i++) {
            Play p = t.plays().get(i);
            if (!FootballTv.firstDown(t, i)) {
                continue;
            }
            won++;
            Show show = Choreographer.show(p, null);
            Picture picture = new Picture(t.home(), t.away());
            picture.play(Picture.ready(p, show, 0, 0, true));
            picture.at(show.overAt() - 0.1);
            assertTrue(words(picture, "down").contains("&"), p.text());
            picture.at(show.length());
            assertEquals("First down!", words(picture, "down"));
            boolean far = (p.x1() - p.x0()) * p.offense().way() >= p.togo() - 0.6;
            assertTrue(far || p.text().contains("Penalty"), p.text());
        }
        assertTrue(won > 25 && won < 70, won + " first downs");
    }

    @Test
    void theExtraPointIsNotToldBeforeItIsKicked() throws Exception {
        assertEquals("Burrow pass deep middle to Chase for 30 yards, TOUCHDOWN.",
                Picture.beforeThePoint("Burrow pass deep middle to Chase for 30 yards, TOUCHDOWN. The extra point is good."));
        assertEquals("Ward, TOUCHDOWN.", Picture.beforeThePoint("Ward, TOUCHDOWN. Two-point try by a pass: good!"));
        assertEquals("Ward, TOUCHDOWN. Penalty on the Bengals.",
                Picture.beforeThePoint("Ward, TOUCHDOWN. Two-point try by a run: no good. Penalty on the Bengals."));
        int seen = 0;
        Tape t = tape("eagles_cardinals");
        for (Play p : t.plays()) {
            Show show = Choreographer.show(p, null);
            if (show.extraAt() < 0) {
                continue;
            }
            seen++;
            Picture picture = new Picture(t.home(), t.away());
            boolean home = p.td() == Side.HOME;
            picture.play(Picture.ready(p, show, p.homeScore() - (home ? 7 : 0), p.awayScore() - (home ? 0 : 7)));
            picture.at(show.extraAt() - 0.1);
            assertFalse(words(picture, "words").contains("extra point"), p.text());
            if (p.xp() == Play.Extra.GOOD) {
                assertEquals(String.valueOf((home ? p.homeScore() : p.awayScore()) - 1), words(picture, home ? "score 1" : "score 0"));
            }
        }
        assertTrue(seen > 5);
    }

    @Test
    void whoGetsTheBallIsNotNamedBeforeHeHasIt() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        int passes = 0;
        for (Play p : t.plays()) {
            if (p.kind() != Play.Kind.PASS || p.who().size() < 2) {
                continue;
            }
            passes++;
            Show show = Choreographer.show(p, null);
            double caught = show.cues().stream().filter(c -> c.what() == com.dierks.homecraft.football.show.Cue.What.CATCH && c.t() > show.snapAt() + 0.6)
                    .mapToDouble(com.dierks.homecraft.football.show.Cue::t).findFirst().orElse(0);
            Picture picture = new Picture(t.home(), t.away());
            picture.play(Picture.ready(p, show, 0, 0));
            for (double at = 0; at < caught - 0.05; at += 0.1) {
                picture.at(at);
                assertFalse(words(picture, "name").equals(p.who().get(1)) && !p.who().get(0).equals(p.who().get(1)), p.text());
            }
        }
        assertTrue(passes > 20);
    }

    /** The far side of a glide is right only when a stripe that went out on one side isn't the one coming in on the other. */
    @Test
    void whatSlidesOutIsNotWhatGlidesInOnTheOtherSide() throws Exception {
        Tape t = tape("eagles_cardinals");
        Picture picture = new Picture(t.home(), t.away());
        for (Play p : t.plays().subList(0, 60)) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            Map<String, double[]> was = new java.util.HashMap<>();
            for (double at = 0; at < show.length(); at += 0.1) {
                double now = at;
                picture.at(at);
                boolean cut = show.cues().stream().anyMatch(c -> c.what() == com.dierks.homecraft.football.show.Cue.What.CUT && c.t() > now - 0.11 && c.t() <= now + 1e-9);
                for (Slot s : picture.slots()) {
                    double[] old = was.get(s.name());
                    boolean slides = s.name().startsWith("line") || s.name().startsWith("ten yards") || s.name().startsWith("crowd") || s.name().startsWith("man");
                    if (!cut && s.on() && old != null && old[1] == s.which() && slides) {
                        assertTrue(Math.abs(s.x() - old[0]) < 1.4, s.name() + " jumps from " + old[0] + " to " + s.x() + " at " + at + " in " + p.text());
                    }
                    was.put(s.name(), s.on() ? new double[]{s.x(), s.which()} : null);
                }
            }
        }
    }

    /** New letters are there at once, but where they stand is still gliding: they must not come up outside the frame. */
    @Test
    void noYardFlashesUpOutsideTheFrame() throws Exception {
        Tape t = tape("eagles_cardinals");
        Picture picture = new Picture(t.home(), t.away());
        double worst = 0;
        String where = "";
        double gap = 0;
        for (Play p : t.plays()) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            Map<String, double[]> was = new java.util.HashMap<>();
            for (double at = 0; at < show.length(); at += 0.1) {
                double now = at;
                picture.at(at);
                if (show.cues().stream().anyMatch(c -> c.what() == com.dierks.homecraft.football.show.Cue.What.CUT && c.t() > now - 0.11 && c.t() <= now + 1e-9)) {
                    was.clear(); // everything is there at once
                }
                double from = Picture.WIDE;
                double to = 0;
                for (Slot s : picture.slots()) {
                    if (!s.on() || !(s.look() instanceof Look.Drawn d) || !s.name().startsWith("ten yards") && !s.name().startsWith("crowd") && !s.name().startsWith("bench")) {
                        was.remove(s.name());
                        continue;
                    }
                    double[] old = was.get(s.name());
                    boolean glides = old != null && old[1] == s.which() && Math.abs(old[0] - s.x()) < 1.4;
                    double x = glides ? old[0] : s.x();
                    String yards = d.letters().replace(String.valueOf(com.dierks.homecraft.pack.FootballArt.CLOSE), "");
                    double yard = s.w() * com.dierks.homecraft.pack.FootballArt.YARD / 2 / 40;
                    for (int i = 0; i < yards.length(); i++) {
                        if (yards.charAt(i) != com.dierks.homecraft.pack.FootballArt.EMPTY_YARD) {
                            double out = Math.max(-(x + (i - 5) * yard), x + (i - 4) * yard - Picture.WIDE);
                            if (out > worst) {
                                worst = out;
                                where = s.name() + " at " + at + " in " + p.text();
                            }
                            if (s.name().startsWith("crowd")) {
                                from = Math.min(from, x + (i - 5) * yard);
                                to = Math.max(to, x + (i - 4) * yard);
                            }
                        }
                    }
                    was.put(s.name(), new double[]{s.x(), s.which()});
                }
                gap = Math.max(gap, Math.max(from, Picture.WIDE - to));
            }
        }
        // the frame hides 0.44; behind a gap there is plain grass, for a tick
        assertTrue(worst < 0.43, "out by " + worst + ": " + where);
        assertTrue(gap < 0.33, "the crowd ends " + gap + " before the edge");
    }

    @Test
    void everyTeamCanBeToldFromEveryOther() {
        Map<String, Kit> all = Kit.all();
        assertEquals(32, all.size());
        List<String> alike = new ArrayList<>();
        for (Map.Entry<String, Kit> home : all.entrySet()) {
            Kit h = home.getValue();
            assertTrue(Kit.apart(h.shirt(), Kit.WHITE) > 200, home.getKey() + "'s shirt is hardly a colour beside the visitors' white");
            assertTrue(Kit.apart(h.shirt(), h.second()) > 120, home.getKey() + "'s numbers can't be seen on the shirt");
            for (Sky sky : Sky.values()) {
                assertTrue(Kit.apart(h.shirt(), sky.green) > 70 && Kit.apart(h.shirt(), sky.lightGreen) > 70, home.getKey() + "'s shirt is lost in the grass: " + sky);
            }
            assertTrue(Kit.contrast(h.shirt(), h.number()) >= 2.8, home.getKey() + "'s numbers can't be read at home");
            assertTrue(Kit.contrast(Kit.WHITE, h.visiting().number()) >= Kit.READ, home.getKey() + "'s numbers can't be read on white");
            for (Map.Entry<String, Kit> away : all.entrySet()) {
                if (!home.getKey().equals(away.getKey()) && Kit.apart(Kit.strip(away.getValue(), h), h.shirt()) < Kit.ALIKE) {
                    alike.add(away.getKey() + " at " + home.getKey());
                }
            }
        }
        assertEquals(List.of(), alike);
        Team odd = new Team("1", "XYZ", "Oddballs", "The Oddballs", 0x123456, 0x123457);
        assertEquals(0xFFFFFF, Kit.home(odd).second());
    }

    @Test
    void aPlayIsFoundByNumberOrByAWord() throws Exception {
        Tape t = tape("eagles_cardinals");
        assertTrue(t.plays().get(FootballTv.find(t, -1, "")).kind().acted());
        assertEquals(4, FootballTv.find(t, 4, ""));
        assertEquals(-1, FootballTv.find(t, t.plays().size(), ""));
        assertTrue(t.plays().get(FootballTv.find(t, -1, "touchdown")).text().contains("TOUCHDOWN"));
        assertEquals(Play.Kind.KICKOFF, t.plays().get(FootballTv.find(t, -1, "kickoff")).kind());
        assertEquals(-1, FootballTv.find(t, -1, "unicorn"));
    }
}
