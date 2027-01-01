package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.sound.Clip;
import com.dierks.homecraft.football.sound.Clips;
import com.dierks.homecraft.pack.FootballArt;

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
            long over = 0;
            long hidden = 0;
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
                        assertTrue(!band.on() || band.y() > Picture.STRIP && band.y() + band.h() < Lens.FAR, "the sentence is over the grass");
                        assertTrue(!band.on() || words(picture, "words").lines().count() <= 2, p.text());
                        over += band.on() ? 1 : 0;
                        hidden += band.on() && ball.on() && ball.x() > band.x() && ball.x() < band.x() + band.w()
                                && ball.y() > band.y() && ball.y() < band.y() + band.h() ? 1 : 0;
                        if (at < show.overAt()) {
                            assertEquals(String.valueOf(home), words(picture, "score 1"), p.text());
                            assertEquals(String.valueOf(away), words(picture, "score 0"), p.text());
                            assertEquals("", words(picture, "words"), p.text());
                        }
                    }
                }
                String said = words(picture, "words").replace('\n', ' ');
                assertTrue(!said.isEmpty() && (p.text().endsWith(said) || Brief.of(p.text(), 378).endsWith(said)), p.text());
                assertEquals(String.valueOf(p.homeScore()), words(picture, "score 1"), p.text());
                assertEquals(String.valueOf(p.awayScore()), words(picture, "score 0"), p.text());
                home = p.homeScore();
                away = p.awayScore();
            }
            assertEquals(slots, picture.slots().size());
            assertTrue(slots <= 148, slots + " things to draw"); // twenty of them only while a banner sweeps over it
            assertTrue(hidden < over / 50, "the sentence lies over the ball " + hidden + " of " + over);
            assertTrue(unseen < looked / 100, "the ball is off the screen " + unseen + " of " + looked);
        }
    }

    /** Where the end line is seen its goal is too, but for a moment while the camera comes by, and nothing of it hangs over the frame. */
    @Test
    void theGoalStandsWhereTheEndLineIsSeen() throws Exception {
        for (String game : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers")) {
            Tape t = tape(game);
            Picture picture = new Picture(t.home(), t.away());
            Picture.End last = null;
            for (Play p : t.plays()) {
                Show show = Choreographer.show(p, null);
                Picture.Ready ready = Picture.ready(p, show, 0, 0, false, Cast.NOBODY, last);
                Lens lens = ready.lens();
                picture.play(ready);
                double[] gone = new double[2];
                for (double at = 0; at < show.length(); at += 0.1) {
                    picture.at(at);
                    for (int e = 0; e < 2; e++) {
                        double in = Picture.WIDE / 2 - Math.abs((e == 0 ? -10 : 110) - lens.middle(at)) * lens.yard(at);
                        boolean on = slot(picture, "goal " + e).on();
                        gone[e] = in > 0.12 && !on ? gone[e] + 0.1 : 0;
                        assertTrue(!on || in + Picture.UNDER > Lens.POSTS * lens.yard(at) - 1e-6, p.text() + ": the goal hangs over the frame at " + at);
                        assertTrue(gone[e] < 2.5, p.text() + ": no goal until " + at);
                    }
                }
                last = Picture.End.of(p, show, last);
            }
        }
    }

    /** Every kick at the goal in the recorded games: a good one is seen to go through the posts as they are drawn, no other one is. */
    @Test
    void aGoodKickIsSeenToGoThroughTheUprights() throws Exception {
        int good = 0;
        int missed = 0;
        for (String game : List.of("eagles_cardinals", "titans_bengals_overtime", "buccaneers_panthers")) {
            Tape t = tape(game);
            Picture picture = new Picture(t.home(), t.away());
            Picture.End last = null;
            for (Play p : t.plays()) {
                Show show = Choreographer.show(p, null);
                if (p.kind() == Play.Kind.FIELD_GOAL || p.xp() == Play.Extra.GOOD || p.xp() == Play.Extra.MISS) {
                    boolean through = p.kind() == Play.Kind.FIELD_GOAL ? p.good() : p.xp() == Play.Extra.GOOD;
                    picture.play(Picture.ready(p, show, 0, 0, false, Cast.NOBODY, last));
                    assertEquals(through, goesThrough(picture, show, p.text()), p.text());
                    good += through ? 1 : 0;
                    missed += through ? 0 : 1;
                }
                last = Picture.End.of(p, show, last);
            }
        }
        assertTrue(good > 25 && missed > 0, good + " good and " + missed + " missed");
    }

    /** And at both ends, from everywhere, and however one misses. */
    @Test
    void fromEverywhereAGoodKickIsSeenToBeGoodAndAMissToMiss() throws Exception {
        Tape t = tape("eagles_cardinals");
        Picture picture = new Picture(t.home(), t.away());
        for (String how : List.of("GOOD", "No Good, Wide Left", "No Good, Wide Right", "No Good, Hit Left Upright", "No Good, Hit Right Upright", "No Good, Hit Crossbar",
                "No Good, Short", "BLOCKED by Somebody")) {
            for (int far = 18; far <= 66; far += how.equals("GOOD") ? 2 : 8) {
                for (Side us : List.of(Side.HOME, Side.AWAY)) {
                    boolean good = how.equals("GOOD");
                    double goal = us == Side.HOME ? 100 : 0;
                    double line = goal - (far - 17) * us.way();
                    String text = "Kicker " + far + " yard field goal is " + how + ".";
                    Play p = new Play(text + us, 2, "5:00", us, Play.Kind.FIELD_GOAL, line, Double.NaN, good ? goal : line - 7 * us.way(), 4, 5, 0, good, Side.NONE, false, false,
                            Side.NONE, Play.Extra.NONE, List.of("Kicker"), text, 0, 0);
                    Show show = Choreographer.show(p, null);
                    picture.play(Picture.ready(p, show, 0, 0));
                    assertEquals(good, goesThrough(picture, show, text + us), text + us);
                    if (how.contains("Hit")) {
                        hits(picture, show, how.contains("Crossbar") ? 0 : how.contains("Right") == (us == Side.HOME) ? 1 : -1, text + us);
                    }
                }
            }
        }
    }

    /** In points of the goal's picture, from its far post's side: where that is now. */
    private static double along(Slot goal, Slot o) {
        int way = goal.look() instanceof Look.Drawn d && d.letters().equals(String.valueOf(FootballArt.GOAL_RIGHT)) ? 1 : -1;
        return (o.x() - goal.x()) * way * 80 / goal.w() + FootballArt.GOAL_W / 2.0;
    }

    /** How far up the posts: 0 is the bar there, 1 their tops. */
    private static double up(Slot goal, Slot ball) {
        double part = (along(goal, ball) - FootballArt.GOAL_FAR) / (FootballArt.GOAL_NEAR - FootballArt.GOAL_FAR);
        double bar = FootballArt.GOAL_FAR_BAR + part * (FootballArt.GOAL_NEAR_BAR - FootballArt.GOAL_FAR_BAR);
        return ((ball.y() + ball.h() / 20 - goal.y()) * 80 / goal.h() - bar) / (FootballArt.GOAL_H - bar);
    }

    private static Slot goal(Picture picture) {
        return picture.slots().stream().filter(s -> s.name().startsWith("goal") && s.on()).findFirst().orElse(null);
    }

    /**
     * Does the ball fly before the far post and behind the near one, half way up, and come out on the other side, and is that when
     * the officials see it? Any other ball never lies between the two where it is over the near one.
     */
    private static boolean goesThrough(Picture picture, Show show, String what) {
        double kick = show.cues().stream().filter(c -> c.what() == Cue.What.KICK).mapToDouble(Cue::t).max().orElseThrow();
        double told = show.cues().stream().filter(c -> c.t() > kick && (c.what() == Cue.What.GOOD || c.what() == Cue.What.NO_GOOD)).mapToDouble(Cue::t).findFirst().orElse(-1);
        Slot ball = slot(picture, "ball");
        Slot near = slot(picture, "near post");
        double half = FootballArt.BALL * 0.3; // of its picture, and a post's, in points of the goal's
        int over = 0;
        int dots = 0;
        boolean farSeen = false;
        boolean line = false;
        boolean out = false;
        int turned = -1;
        for (double at = kick; at < show.length(); at += 0.01) {
            picture.at(at);
            if (at > kick + 0.1 && ball.on() && !out && ball.look() instanceof Look.Drawn d) {
                int turn = d.letters().charAt(0) - FootballArt.ball(0);
                assertTrue(turned < 0 || at > told || Math.floorMod(turn - turned, FootballArt.BALLS) < 2, what + ": it turns evenly, no jump on its way");
                turned = turn;
            }
            Slot goal = goal(picture);
            if (goal == null || !ball.on()) {
                continue;
            }
            assertTrue(near.on() && near.x() == goal.x() && near.y() == goal.y() && near.w() == goal.w() && near.h() == goal.h(), what + ": the near post stands on the goal");
            double x = along(goal, ball);
            double high = up(goal, ball);
            if (high < 0) {
                continue;
            }
            boolean between = ball.deep() > goal.deep() + 1e-3 && ball.deep() < near.deep() - 1e-3;
            if (Math.abs(x - FootballArt.GOAL_FAR) < half) {
                assertTrue(ball.deep() > goal.deep() + 1e-3, what + ": the far post is behind the ball");
                farSeen |= between && high > 0.3 && high < 0.75;
            }
            if (Math.abs(x - FootballArt.GOAL_NEAR) < 1 && between) {
                over++;
                assertTrue(farSeen && line, what + ": it came in before the far post");
                picture.at(at + 0.1); // a player sees a place a little late, but what is drawn there at once
                Look seen = ball.look();
                picture.at(at);
                assertTrue(seen instanceof Look.Drawn d && List.of(FootballArt.ball(-1), FootballArt.ball(0), FootballArt.ball(1)).contains(d.letters().charAt(0)),
                        what + ": level, or the post would hide it");
                assertTrue(high > 0.25 && high < 0.7, what + ": " + high + " of the way up the near post");
            }
            if (!line && x > FootballArt.GOAL_W / 2.0 && between) {
                line = true;
                assertTrue(high > 0.33 && high < 0.67, what + ": " + high + " of the way up the posts");
                assertEquals(told, at, 0.12, what + ": told when it is over the line");
            }
            if (over > 0 && !out) {
                assertTrue(between, what + ": behind the near post until it is past it");
                out = x > FootballArt.GOAL_NEAR + half;
            }
            for (int i = 0; over > 0 && i < 4; i++) { // the trail after it, the same way
                Slot dot = slot(picture, "trail " + i);
                if (dot.on() && Math.abs(along(goal, dot) - FootballArt.GOAL_NEAR) < 4) {
                    dots++;
                    assertTrue(dot.deep() > goal.deep() + 2e-4 && dot.deep() < near.deep() - 1e-3, what + ": the trail goes behind the near post too");
                }
            }
        }
        assertTrue(over == 0 || out && dots > 10, what + ": it comes out on the other side, and its trail after it");
        assertTrue(over == 0 || ball.on() && Math.abs(ball.x() - Picture.WIDE / 2) < Picture.WIDE / 2 - 0.1, what + ": it lies behind the goal");
        return over > 0;
    }

    /** Off the far post (-1), the bar (0) or the near post (1): it is at it just when they see it, before it, and then it comes back. */
    private static void hits(Picture picture, Show show, int post, String what) {
        double told = show.cues().stream().filter(c -> c.what() == Cue.What.NO_GOOD).mapToDouble(Cue::t).findFirst().orElseThrow();
        Slot ball = slot(picture, "ball");
        double when = told;
        double x = 0;
        for (double at = told - 0.05; at < told + 0.06; at += 0.01) {
            picture.at(at);
            double there = along(goal(picture), ball);
            when = there > x ? at : when;
            x = Math.max(x, there);
        }
        picture.at(when);
        Slot goal = goal(picture);
        assertEquals(post < 0 ? FootballArt.GOAL_FAR : post == 0 ? FootballArt.GOAL_W / 2.0 : FootballArt.GOAL_NEAR, x, 2, what);
        double high = up(goal, ball);
        assertTrue(post == 0 ? Math.abs(high) < 0.12 : high > 0.25 && high < 0.7, what + ": " + high);
        assertTrue(ball.deep() > (post > 0 ? slot(picture, "near post") : goal).deep() + 1e-3, what + ": seen before what it hits");
        picture.at(told + 0.4);
        assertTrue(along(goal(picture), ball) < x - 8, what + ": and back it comes");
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

    /** Nothing of the picture moves or changes its size for what is written over it. */
    @Test
    void thePictureStaysAsItIsUnderTheWords() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        Picture with = new Picture(t.home(), t.away());
        Picture without = new Picture(t.home(), t.away());
        for (Play p : t.plays().subList(0, 60)) {
            Show show = Choreographer.show(p, null);
            Picture.Ready r = Picture.ready(p, show, 0, 0);
            with.play(r);
            without.play(r.telling(new Play(p.id(), p.quarter(), p.clock(), p.offense(), p.kind(), p.x0(), p.xc(), p.x1(), p.down(), p.togo(), 0, false, p.td(), false, false,
                    Side.NONE, p.xp(), p.who(), "", p.homeScore(), p.awayScore())));
            for (double at = 0; at < show.length() + 1; at += 0.5) {
                with.at(at);
                without.at(at);
                for (String name : List.of("grass", "near edge", "near line", "far line", "stand", "scrimmage", "ten yards 1", "crowd 1", "man 3", "man 14", "referee 2", "ball")) {
                    Slot a = slot(with, name);
                    Slot b = slot(without, name);
                    assertTrue(a.on() == b.on() && a.x() == b.x() && a.y() == b.y() && a.w() == b.w() && a.h() == b.h(), name + " moves for " + p.text());
                }
                assertFalse(slot(without, "words").on() || slot(without, "band").on());
            }
        }
    }

    /** What the announcer says stands over the picture too, and never on the sentence; nothing else moves for it. */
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
                assertTrue(!band.on() || plate.y() >= band.y() + band.h() || plate.y() + plate.h() <= band.y(), "one on the other");
                assertTrue(plate.x() > 0 && plate.x() + plate.w() < Picture.WIDE && plate.y() > Picture.STRIP && plate.y() + plate.h() < Lens.FAR);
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

    /** While he talks his words stay where they are, unless the sentence comes there. */
    @Test
    void theCaptionDoesNotHop() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        Picture picture = new Picture(t.home(), t.away());
        for (Play p : t.plays().subList(0, 60)) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            picture.caption("");
            picture.caption("Oh my, what a play that was, right down the middle of the field!");
            double foot = Double.NaN;
            for (double at = Math.max(0, show.overAt() - 2); p.kind().acted() && at < show.length() && (show.extraAt() < 0 || at < show.extraAt()); at += 0.1) {
                picture.at(at);
                double now = slot(picture, "caption plate").y();
                assertTrue(Double.isNaN(foot) || foot == now, "it hops in " + p.text());
                foot = now;
            }
        }
    }

    /** After a big play one sees who has the ball, whatever Hank says about it, and what is written has letters one can read. */
    @Test
    void hankDoesNotStandBeforeTheHero() throws Exception {
        Tape t = tape("titans_bengals_overtime");
        Picture picture = new Picture(t.home(), t.away());
        int big = 0;
        int hidden = 0;
        for (Play p : t.plays()) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            if (!p.kind().acted()) {
                continue;
            }
            picture.at(show.overAt() + 0.7);
            assertTrue(slot(picture, "words").w() >= 1, p.text());
            if (Math.abs(p.x1() - p.x0()) < 15) {
                continue;
            }
            big++;
            picture.caption("");
            picture.caption("And that, folks, is why you never leave your seat to get another hot dog in the fourth quarter of a close game.");
            picture.at(show.overAt());
            picture.at(show.overAt() + 1);
            Slot glass = slot(picture, "caption plate");
            Slot ring = slot(picture, "ring");
            hidden += ring.on() && Math.abs(ring.x() - Picture.WIDE / 2) < glass.w() / 2 && ring.y() + 0.1 > glass.y() && ring.y() + 0.4 < glass.y() + glass.h() ? 1 : 0;
        }
        assertTrue(big > 30 && hidden <= big / 20, hidden + " of " + big);
    }

    /** Too long for two rows: what matters least is left out, and nothing of a sentence that fits. */
    @Test
    void aLongSentenceGetsShorterAndNotSmaller() {
        String kick = "McPherson kicks 64 yards from the CIN 35 to the TEN 1. Dike goes to the TEN 41 for 40 yards. Penalty on the Titans (Oladejo): offensive holding, 10 yards.";
        assertEquals(kick, Brief.of(kick, 2000));
        assertEquals(kick, Brief.of(kick + " Penalty on the Titans (Gray): offensive holding, declined.", Fonts.wide(kick) / 2 + 40));
        assertEquals(kick.replace(" from the CIN 35", ""), Brief.of(kick + " Penalty on the Titans (Gray): offensive holding, declined.", 378));
        assertEquals("Brissett pass short right for Bateman INTERCEPTED by Brisker, who goes to the BAL 33 for 13 yards. Penalty on the Steelers: illegal blindside block, 15 yards.",
                Brief.of("Brissett pass short right for Bateman INTERCEPTED by Brisker at the BAL 46. Brisker goes to the BAL 33 for 13 yards, pushed out of bounds."
                        + " Penalty on the Steelers (Black): illegal blindside block, 15 yards.", 440));
        String flags = "Penalty on the Ravens (Simpson): offensive holding, offsetting.";
        assertEquals(flags + " No play.", Brief.of(flags + " Penalty on the Jets (Smith): illegal contact, offsetting. No play.", 200), "one of them is told");
    }

    /** A man on the bench is as big as one on the field, wherever the camera is. */
    @Test
    void theBenchIsNoDollhouse() throws Exception {
        Tape t = tape("eagles_cardinals");
        Picture picture = new Picture(t.home(), t.away());
        int seen = 0;
        for (Play p : t.plays().subList(0, 80)) {
            Show show = Choreographer.show(p, null);
            picture.play(Picture.ready(p, show, 0, 0));
            for (double at = 0; at < show.length(); at++) {
                picture.at(at);
                for (int i = 0; i < 4; i++) {
                    Slot bench = slot(picture, "bench " + i);
                    Slot referee = slot(picture, "referee 2");
                    if (bench.on() && referee.on()) {
                        seen++;
                        assertEquals(1, bench.h() / referee.h(), 0.02); // letters of as many pixels to a point and to a man
                        assertEquals(1, bench.w() / referee.w(), 0.02);
                        assertTrue(bench.deep() + 4e-4 < referee.deep(), "the bench is behind him");
                        assertTrue(bench.y() + com.dierks.homecraft.pack.FootballArt.BENCH_UP / 160.0 * bench.h() < Picture.HIGH + 0.09, "over the frame");
                    }
                }
            }
        }
        assertTrue(seen > 100);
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
        if (s.look() instanceof Look.Plain || s.look() instanceof Look.Glass) {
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
                    boolean bench = s.look() instanceof Look.Bench;
                    if (!s.on() || !bench && !(s.look() instanceof Look.Drawn) || !s.name().startsWith("ten yards") && !s.name().startsWith("crowd") && !s.name().startsWith("bench")) {
                        was.remove(s.name());
                        continue;
                    }
                    double[] old = was.get(s.name());
                    boolean glides = old != null && old[1] == s.which() && Math.abs(old[0] - s.x()) < 1.4;
                    double x = glides ? old[0] : s.x();
                    char none = bench ? com.dierks.homecraft.pack.FootballArt.BENCH_EMPTY : com.dierks.homecraft.pack.FootballArt.EMPTY_YARD;
                    char close = bench ? com.dierks.homecraft.pack.FootballArt.BENCH_CLOSE : com.dierks.homecraft.pack.FootballArt.CLOSE;
                    String yards = (bench ? ((Look.Bench) s.look()).strokes().getFirst().letters() : ((Look.Drawn) s.look()).letters()).replace(String.valueOf(close), "");
                    assertEquals(10, yards.length());
                    double yard = s.w() * (bench ? com.dierks.homecraft.pack.FootballArt.BENCH_YARD : com.dierks.homecraft.pack.FootballArt.YARD / 2.0) / 40;
                    for (int i = 0; i < yards.length(); i++) {
                        if (yards.charAt(i) != none) {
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

    private static double[] reach(Slot s) {
        double half = (s.look() instanceof Look.Words w ? Fonts.wide(w.text()) - 1 : s.look() instanceof Look.Emblem ? FootballArt.EMBLEM_W / 4.0 : FootballArt.LIGHTS_W / 2.0) * s.w() / 80;
        return new double[]{s.x() - half, s.x() + half};
    }

    private static Play one(Play.Kind kind, Side has, int quarter, String clock, int down, int togo, String text, int home, int away) {
        return new Play("p", quarter, clock, has, kind, 30, Double.NaN, 34, 0, down, togo, false, Side.NONE, false, false, Side.NONE, Play.Extra.NONE, List.of("Allen"), text, home, away);
    }

    private static Picture strip(Team home, Team away, Play p, int[] timeouts) {
        Picture picture = new Picture(home, away);
        picture.timeouts(timeouts);
        picture.play(Picture.ready(p, Choreographer.show(p, null), p.homeScore(), p.awayScore()));
        picture.at(0.2);
        return picture;
    }

    /** As on TV: the visitors left, the hosts right, each thing beside the next, whoever plays; the longest names and scores too. */
    @Test
    void theScoreStripIsLaidOutAsOnTv() {
        Map<String, String> names = Map.of("WSH", "Commanders", "TB", "Buccaneers", "ARI", "Cardinals", "SF", "49ers");
        List<String> codes = Kit.all().keySet().stream().sorted().toList();
        for (int i = 0; i < codes.size(); i++) {
            String a = codes.get(i);
            String h = codes.get((i + 1) % codes.size());
            Team away = new Team("1", a, names.getOrDefault(a, "Seahawks"), a, 0, 0);
            Team home = new Team("2", h, names.getOrDefault(h, "Commanders"), h, 0, 0);
            Picture picture = strip(home, away, one(Play.Kind.RUN, i % 2 == 0 ? Side.HOME : Side.AWAY, 2, "13:28", 3, 12, "Allen up the middle.", 40, 38), new int[]{1, 3});
            assertEquals("38", words(picture, "score 0"));
            assertEquals("40", words(picture, "score 1"));
            assertEquals(away.name().toUpperCase(java.util.Locale.ROOT), words(picture, "side name 0"));
            assertEquals("Q2  13:28", words(picture, "clock"));
            assertEquals("3rd & 12", words(picture, "down"));
            assertEquals(h + " 30", words(picture, "spot"));
            double was = 0;
            for (String name : List.of("helmet 0", "side name 0", "score 0", "down", "spot", "score 1", "side name 1", "helmet 1")) {
                double[] at = reach(slot(picture, name));
                assertTrue(at[0] > was + 0.03, name + " lies on what is beside it: " + a + " at " + h);
                was = at[1];
            }
            assertTrue(was < Picture.WIDE - 0.03);
            assertEquals(Picture.WIDE / 2, slot(picture, "clock").x(), 1e-9);
            assertEquals(Picture.WIDE, slot(picture, "score 0").x() + slot(picture, "score 1").x(), 1e-9, "one is the other's mirror");
            assertFalse(((Look.Emblem) slot(picture, "helmet 0").look()).left());
            assertTrue(((Look.Emblem) slot(picture, "helmet 1").look()).left(), "face to face");
            assertEquals(String.valueOf(FootballArt.timeouts(3, 3)), ((Look.Drawn) slot(picture, "timeouts left 0").look()).letters());
            assertEquals(String.valueOf(FootballArt.timeouts(1, 3)), ((Look.Drawn) slot(picture, "timeouts left 1").look()).letters());
            Slot ball = slot(picture, "has the ball");
            assertTrue(ball.on() && ball.x() > Picture.WIDE / 2 == (i % 2 == 0), "the ball is on the side of who has it");
        }
    }

    @Test
    void theStripSaysWhatIsGoingOnWhenNobodyPlays() {
        Team home = new Team("2", "CIN", "Bengals", "Cincinnati Bengals", 0, 0);
        Team away = new Team("1", "BAL", "Ravens", "Baltimore Ravens", 0, 0);
        Picture soon = strip(home, away, one(Play.Kind.NOTE, Side.HOME, 0, "Soon", 0, 0, "", 0, 0), null);
        assertEquals("Soon", words(soon, "clock"));
        for (String none : List.of("down", "spot", "down plate", "has the ball", "timeouts left 0", "timeouts left 1")) {
            assertFalse(slot(soon, none).on(), none);
        }
        assertEquals("Halftime", words(strip(home, away, one(Play.Kind.PERIOD, Side.NONE, 2, "0:00", 0, 0, "Halftime.", 10, 17), null), "down"));
        assertEquals("Halftime", words(strip(home, away, one(Play.Kind.PERIOD, Side.NONE, 2, "0:00", 0, 0, "Ravens' drive (so far): 5 plays", 10, 17), null), "down"),
                "whatever there is to read");
        assertEquals("End of quarter 3", words(strip(home, away, one(Play.Kind.PERIOD, Side.NONE, 3, "0:00", 0, 0, "", 10, 17), null), "down"));
        Picture waits = strip(home, away, one(Play.Kind.NOTE, Side.AWAY, 3, "8:01", 0, 0, "Waiting for the next play...", 10, 17), new int[]{3, 3});
        assertEquals("3rd quarter", words(waits, "down"));
        assertTrue(slot(waits, "has the ball").x() < Picture.WIDE / 2, "whose turn it is stays on the strip");
        Picture extra = strip(home, away, one(Play.Kind.TIMEOUT, Side.HOME, 5, "4:10", 0, 0, "Timeout, Bengals (number 1).", 17, 17), new int[]{1, 2});
        assertEquals("OT  4:10", words(extra, "clock"));
        assertEquals("Timeout", words(extra, "down"));
        assertEquals(String.valueOf(FootballArt.timeouts(1, 2)), ((Look.Drawn) slot(extra, "timeouts left 1").look()).letters(), "two in an overtime");
    }

    /** Whatever its ground, each team's helmet stands out from it by its rim, and its stripe and its bars from what they lie on. */
    @Test
    void everyHelmetIsSeenOnItsGround() {
        for (Map.Entry<String, Kit> away : Kit.all().entrySet()) {
            Kit k = away.getValue();
            assertTrue(Kit.apart(k.stripe(), k.helmet()) >= Kit.ALIKE, away.getKey() + "'s stripe");
            for (Map.Entry<String, Kit> home : Kit.all().entrySet()) {
                int ground = Kit.strip(k, home.getValue());
                Look.Emblem e = Picture.emblem(k, Kit.ink(ground), false);
                String who = away.getKey() + " at " + home.getKey();
                assertTrue(Kit.contrast(e.rim(), ground) > 2.3, who + ": " + Kit.contrast(e.rim(), ground));
                assertTrue(e.rim() == 0xFFFFFF || Kit.apart(e.bars(), e.rim()) >= 100, who + "'s bars");
            }
        }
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
