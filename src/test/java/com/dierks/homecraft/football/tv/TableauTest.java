package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.pack.FootballArt.Pose;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the big screen tells the other stages is what it shows itself. */
public class TableauTest {

    private static String read(String name) {
        try (InputStream in = new GZIPInputStream(TableauTest.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Every moment that is drawn of every play of a real game, from walking up to a second after it. */
    public static void game(String game, String home, String away, int every, BiConsumer<Picture, Boolean> moment) {
        Tape t = GameReader.game(read(game));
        Roster h = GameReader.roster(read(home));
        Roster a = GameReader.roster(read(away));
        Reel reel = new Reel();
        Picture p = new Picture(t.home(), t.away());
        int n = 0;
        for (int i = 0; i < t.plays().size(); i++) {
            Play play = t.plays().get(i);
            if (!play.kind().acted() && !FootballTv.isBreak(play) || n++ % every != 0) {
                continue;
            }
            Picture.Ready r = reel.at(t, i, h, a);
            p.play(r);
            boolean cut = true;
            for (double at = play.kind().acted() ? -0.4 : -1.2; at < r.show().length() + (play.kind().acted() ? 1 : 10); at += 0.1) {
                p.at(at);
                moment.accept(p, cut);
                cut = false;
            }
        }
    }

    public static void games(int every, BiConsumer<Picture, Boolean> moment) {
        game("eagles_cardinals", "roster_cardinals", "roster_eagles", every, moment);
        game("titans_bengals_overtime", "roster_bengals", "roster_colts", every, moment);
    }

    private static Slot slot(Picture p, String name) {
        return p.slots().stream().filter(s -> s.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    void everyManStandsWhereTheScreenHasHimAndHoldsHimselfTheSame() {
        Tableau t = new Tableau();
        int[] seen = new int[3];
        games(4, (p, cut) -> {
            p.tableau(t);
            List<Slot> slots = p.slots();
            int first = slots.indexOf(slot(p, "man 0"));
            for (int i = 0; i < Show.MEN; i++) {
                assertTrue(t.on[i]);
                if (slots.get(first + i).on && slots.get(first + i).look instanceof Look.Man m) {
                    assertEquals(m.pose(), t.pose[i], "man " + i);
                    assertEquals(m.number(), t.number[i]);
                    seen[0]++;
                }
                assertTrue(Math.abs(t.head[i]) < Math.toRadians(51));
                assertTrue(t.wide[i] > 0.85 && t.wide[i] < 1.3 && t.tall[i] > 0.85 && t.tall[i] < 1.1);
            }
            int tag = slots.indexOf(slot(p, "name"));
            if (slots.get(tag).on) {
                assertEquals(((Look.Words) slots.get(tag).look).text(), t.name);
                seen[1]++;
            }
            int ball = slots.indexOf(slot(p, "ball"));
            assertTrue(!slots.get(ball).on || t.ball, "a ball on the screen is on the field");
            assertEquals(slots.get(slots.indexOf(slot(p, "first down"))).on && !t.empty, slots.get(slots.indexOf(slot(p, "first down"))).on);
            if (t.holder >= 0) {
                assertTrue(t.pose[t.holder].hasBall() || t.pose[t.holder].name().startsWith("DANCE") || t.pose[t.holder] == Pose.THROW || t.ball, t.pose[t.holder] + "");
                seen[2]++;
            }
        });
        assertTrue(seen[0] > 50_000 && seen[1] > 1000 && seen[2] > 1000, seen[0] + " " + seen[1] + " " + seen[2]);
    }

    /** The places are the show's own, to the thousandth of a yard; only a center is moved so that his hand is on the ball. */
    @Test
    void theYardsAreTheShowsOwn() {
        Tape tape = GameReader.game(read("eagles_cardinals"));
        Roster none = Roster.NOBODY;
        Reel reel = new Reel();
        Picture p = new Picture(tape.home(), tape.away());
        Tableau t = new Tableau();
        Frame f = new Frame();
        int snaps = 0;
        for (int i = 0; i < tape.plays().size(); i += 5) {
            if (!tape.plays().get(i).kind().acted()) {
                continue;
            }
            Picture.Ready r = reel.at(tape, i, none, none);
            p.play(r);
            for (double at = 0; at < r.show().length(); at += 0.35) {
                p.at(at);
                p.tableau(t);
                r.show().at(at, f);
                for (int m = 0; m < Show.MEN; m++) {
                    if (t.pose[m] == Pose.SNAP) {
                        assertTrue(Math.abs(f.x[m] - t.x[m]) < 1);
                        snaps++;
                    } else {
                        assertEquals(f.x[m], t.x[m], 0.001);
                    }
                    assertEquals(f.z[m], t.z[m], 0.001);
                    assertEquals(f.heading[m], t.heading[m], 0.001);
                }
            }
        }
        assertTrue(snaps > 0);
    }

    @Test
    void nobodyIsOnTheFieldWhileItIsEmpty() {
        Tableau t = new Tableau();
        boolean[] told = new boolean[1];
        game("eagles_cardinals", "roster_cardinals", "roster_eagles", 30, (p, cut) -> {
            p.empty(true);
            p.at(5);
            p.tableau(t);
            for (boolean on : t.on) {
                assertFalse(on);
            }
            assertFalse(t.ball);
            assertEquals(-1, t.holder);
            told[0] = true;
        });
        assertTrue(told[0]);
    }
}
