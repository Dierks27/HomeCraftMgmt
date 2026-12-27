package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.GameReader;
import com.dierks.homecraft.football.feed.Man;
import com.dierks.homecraft.football.feed.Roster;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Body;
import com.dierks.homecraft.football.show.Cue;
import com.dierks.homecraft.football.show.Frame;
import com.dierks.homecraft.football.show.Role;
import com.dierks.homecraft.football.show.Show;
import com.dierks.homecraft.pack.FootballArt;
import com.dierks.homecraft.pack.FootballArt.Pose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A real game's plays one after the other as the screen shows them: with names and numbers, and nothing jumps in between. */
class ReelTest {

    private static Tape tape;
    private static Roster home;
    private static Roster away;
    private static final List<Picture.Ready> PLAYS = new ArrayList<>();

    private static String read(String name) throws Exception {
        try (InputStream in = new GZIPInputStream(ReelTest.class.getResourceAsStream("/football/" + name + ".json.gz"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @BeforeAll
    static void theFirstHalf() throws Exception {
        tape = GameReader.game(read("eagles_cardinals"));
        home = GameReader.roster(read("roster_" + tape.home().name().toLowerCase()));
        away = GameReader.roster(read("roster_" + tape.away().name().toLowerCase()));
        Reel reel = new Reel();
        for (int i = 0; tape.plays().get(i).quarter() <= 2; i++) {
            PLAYS.add(reel.at(tape, i, home, away));
        }
        assertTrue(PLAYS.size() > 60);
    }

    private static Picture picture(Picture.Ready r) {
        Picture p = new Picture(tape.home(), tape.away());
        p.play(r);
        return p;
    }

    private static Slot slot(Picture p, String name) {
        return p.slots().stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
    }

    private static String number(Picture p, int man) {
        Slot s = slot(p, "man " + man);
        return s.on() && s.look() instanceof Look.Man m ? m.number() : null;
    }

    @Test
    void nearlyEverybodyHasANumberAndHardlyAnybodyTheSameAsAnother() {
        int with = 0;
        int twice = 0; // some rosters have two men with one number
        int all = 0;
        for (Picture.Ready r : PLAYS) {
            for (int team = 0; team < 2; team++) {
                List<String> seen = new ArrayList<>();
                for (int i = 0; i < 11; i++) {
                    String n = r.cast().now()[team * 11 + i].number();
                    all++;
                    with += n.isEmpty() ? 0 : 1;
                    twice += !n.isEmpty() && seen.contains(n) ? 1 : 0;
                    seen.add(n);
                }
            }
        }
        assertTrue(with > all * 0.97, with + " of " + all);
        assertTrue(twice < all * 0.01, twice + " of " + all);
    }

    /** Whoever has the ball in a play the scorers tell of wears his own number, and it stands before his name. */
    @Test
    void theNameWearsItsOwnNumber() {
        int seen = 0;
        for (Picture.Ready r : PLAYS) {
            Picture p = picture(r);
            for (double t = r.show().snapAt(); t < r.show().length(); t += 0.5) {
                p.at(t);
                if (slot(p, "name").on() && slot(p, "name").look() instanceof Look.Words w && w.text().matches("\\d+ .*")) {
                    String[] told = w.text().split(" ", 2);
                    Man m = java.util.stream.Stream.concat(home.men().stream(), away.men().stream()).filter(x -> x.number().equals(told[0])
                            && x.last().endsWith(told[1].replaceFirst(".*\\. ?", ""))).findFirst().orElse(null);
                    assertTrue(m != null || java.util.stream.Stream.concat(tape.homeMen().stream(), tape.awayMen().stream()).anyMatch(x -> x.number().equals(told[0])), w.text());
                    seen++;
                }
            }
        }
        assertTrue(seen > 300, seen + "");
    }

    /** Where the ball is on the screen: by itself, or in the picture of who has it. */
    private static double ball(Picture p) {
        return p.slots().stream().filter(s -> s.on() && (s.name().equals("ball") || s.look() instanceof Look.Man m && m.pose().hasBall()))
                .mapToDouble(Slot::x).findFirst().orElse(-1);
    }

    /** Between two plays: the men, their numbers, the ball and the camera are where they were, unless there is a cut. */
    @Test
    void aPlayBeginsWhereTheLastOneEnded() {
        int walks = 0;
        for (int i = 1; i < PLAYS.size(); i++) {
            Picture.Ready was = PLAYS.get(i - 1);
            Picture.Ready is = PLAYS.get(i);
            if (!is.walks()) {
                continue;
            }
            walks++;
            Picture a = picture(was);
            Picture b = picture(is);
            a.at(was.show().length());
            b.at(0);
            for (int m = 0; m < Show.MEN; m++) {
                assertEquals(number(a, m), number(b, m), "man " + m + " is somebody else at once in " + is.play().text());
            }
            assertEquals(ball(a), ball(b), 0.45, "the ball jumps in " + is.play().text());
            for (String name : List.of("man 3", "man 17", "referee 0", "referee 4", "line 2")) {
                Slot x = slot(a, name);
                Slot y = slot(b, name);
                assertEquals(x.on(), y.on(), name);
                assertTrue(!x.on() || Math.abs(x.x() - y.x()) < 0.12, name + " jumps from " + x.x() + " to " + y.x() + " in " + is.play().text());
            }
        }
        assertTrue(walks > PLAYS.size() * 0.8, walks + " of " + PLAYS.size());
    }

    /** Nobody becomes somebody else while he lies there or before he has set out. */
    @Test
    void theNumberChangesOnTheWay() {
        int changes = 0;
        Frame f = new Frame();
        Frame first = new Frame();
        for (Picture.Ready r : PLAYS) {
            Picture p = picture(r);
            String[] last = new String[Show.MEN];
            r.show().at(0, first);
            for (double t = 0; t < (r.show().extraAt() > 0 ? r.show().extraAt() - 0.1 : r.show().length()); t += 0.1) {
                p.at(t);
                r.show().at(t, f);
                for (int m = 0; m < Show.MEN; m++) {
                    String n = number(p, m);
                    if (n != null && last[m] != null && !n.equals(last[m])) {
                        changes++;
                        assertTrue(r.walks() && t <= r.show().snapAt() + 0.1, "in the middle of " + r.play().text());
                        assertTrue(f.body[m] != Body.DOWN, "on the ground");
                    }
                    last[m] = n; // whoever is off the screen may be anybody
                }
            }
        }
        assertTrue(changes > 50, changes + "");
    }

    @Test
    void inATimeoutNobodyMovesAndTheWaveGoesRound() {
        int seen = 0;
        for (Picture.Ready r : PLAYS) {
            if (r.play().kind() != Play.Kind.TIMEOUT) {
                continue;
            }
            seen++;
            Picture p = picture(r);
            p.at(0);
            List<String> then = still(p);
            java.util.Set<Look> crowds = new java.util.HashSet<>();
            for (double t = 0; t < 9; t += 0.1) {
                p.at(t);
                List<String> now = still(p);
                for (int i = 0; i < then.size(); i++) {
                    assertEquals(then.get(i), now.get(i), r.play().text() + " at " + t);
                }
                p.slots().stream().filter(s -> s.name().startsWith("crowd") && s.on()).forEach(s -> crowds.add(s.look()));
            }
            assertTrue(crowds.size() > 40, "no wave: " + crowds.size());
        }
        assertTrue(seen > 2);
    }

    private static List<String> still(Picture p) {
        return p.slots().stream().filter(s -> s.name().startsWith("man") || s.name().startsWith("referee") || s.name().equals("ball"))
                .map(s -> s.name() + s.on() + Math.round(s.x() * 1000) + " " + Math.round(s.y() * 1000) + s.look()).toList();
    }

    /** Asked for alone, or as the one after another: the same people in it. */
    @Test
    void howOneComesToAPlayMakesNoDifference() {
        int i = 37;
        Reel reel = new Reel();
        assertEquals(PLAYS.get(i).cast().toString(), reel.at(tape, i, home, away).cast().toString());
        assertEquals(PLAYS.get(i - 6).cast().toString(), reel.at(tape, i - 6, home, away).cast().toString());
        assertEquals(PLAYS.get(i + 5).cast().toString(), reel.at(tape, i + 5, home, away).cast().toString());
        Picture a = picture(PLAYS.get(i));
        Picture b = picture(reel.at(tape, i, home, away));
        a.at(1);
        b.at(1);
        assertEquals(slot(a, "referee 4").x(), slot(b, "referee 4").x(), 1.5);
        assertEquals(slot(a, "man 4").x(), slot(b, "man 4").x(), 1e-6);
    }

    @Test
    void aLinemanIsBroadAReceiverLeanARunnerStocky() {
        double[] big = Cast.build(Man.SOMEBODY, Role.GUARD);
        double[] lean = Cast.build(Man.SOMEBODY, Role.RECEIVER);
        double[] stocky = Cast.build(Man.SOMEBODY, Role.RUNNING_BACK);
        assertTrue(big[0] > 1.15 && lean[0] < 0.97 && stocky[0] > lean[0] + 0.05 && stocky[1] < 0.95 && big[1] > 1);
        double[] kelce = Cast.build(new Man("1", "A", "B", 1, "TE", 77, 250), Role.TIGHT_END);
        assertTrue(kelce[1] > 1.04, "as tall as he is");
    }

    /** After a touchdown: he holds it up, throws it down, dances; his bench jumps and nobody else's; for the hosts the flag runs. */
    @Test
    void aTouchdownIsCelebrated() {
        int spikes = 0;
        int flags = 0;
        for (Picture.Ready r : PLAYS) {
            Side td = r.play().td();
            Picture p = picture(r);
            Cue c = r.show().cues().stream().filter(x -> x.what() == Cue.What.TOUCHDOWN).findFirst().orElse(null);
            boolean flew = false;
            boolean danced = false;
            for (double t = 0; t < r.show().length() + 3; t += 0.1) {
                p.at(t);
                flew |= slot(p, "flag").on();
                assertFalse(slot(p, "flag").on() && (c == null || t < c.t()), "too early");
                for (int m = 0; m < Show.MEN; m++) {
                    boolean dances = slot(p, "man " + m).look() instanceof Look.Man l && (l.pose() == Pose.DANCE0 || l.pose() == Pose.DANCE1) && slot(p, "man " + m).on();
                    assertFalse(dances && (c == null || m != c.man()), r.play().text());
                    danced |= dances;
                }
            }
            flags += flew ? 1 : 0;
            assertEquals(td == Side.HOME, flew, r.play().text());
            spikes += danced ? 1 : 0;
            if (c != null) {
                assertTrue(r.party().cheers(td, c.t() + 1) && !r.party().cheers(td.other(), c.t() + 1) && !r.party().cheers(td, c.t() - 0.1));
            }
        }
        assertTrue(spikes > 0 && flags > 0, spikes + " " + flags);
    }

    /** Seven, and they tell it with their arms: the one at that side line crosses them when somebody has gone out. */
    @Test
    void theRefereesTellWhatItWas() {
        assertEquals(7, Referees.MEN);
        int out = 0;
        int told = 0;
        for (Picture.Ready r : PLAYS) {
            for (Cue c : r.show().cues()) {
                java.util.Set<Pose> seen = java.util.EnumSet.noneOf(Pose.class);
                for (double t = c.t() + 0.25; t < Math.min(r.show().length(), c.t() + 1.6); t += 0.05) {
                    for (int i = 0; i < Referees.MEN; i++) {
                        seen.add(r.referees().pose(i, t));
                    }
                }
                switch (c.what()) {
                    case TOUCHDOWN, GOOD -> assertTrue(seen.contains(Pose.JOY0), r.play().text());
                    case INCOMPLETE -> assertTrue(seen.contains(Pose.WIDE) && !seen.contains(Pose.CROSS), r.play().text());
                    case OUT_OF_BOUNDS -> {
                        out++;
                        told += seen.contains(Pose.CROSS) ? 1 : 0;
                    }
                    default -> {
                    }
                }
            }
        }
        assertTrue(out > 5 && told == out, told + " of " + out);
    }

    @Test
    void theLightIsThatOfTheKickoff() {
        assertEquals(Sky.DAY, Sky.at(0));
        assertEquals(Sky.DAY, Sky.at(Instant.parse("2026-12-27T18:00:00Z").toEpochMilli()), "one o'clock in New York");
        assertEquals(Sky.SUNSET, Sky.at(Instant.parse("2026-12-27T21:25:00Z").toEpochMilli()));
        assertEquals(Sky.NIGHT, Sky.at(Instant.parse("2026-12-28T01:20:00Z").toEpochMilli()));
        assertEquals(Sky.NIGHT, Sky.at(Instant.parse("2026-09-21T00:20:00Z").toEpochMilli()));
    }

    /** The rain is one letter thing that never moves; without rain it is not there. */
    @Test
    void rainAndSnowCostOneThing() {
        Picture p = picture(PLAYS.get(3));
        p.at(1);
        assertFalse(slot(p, "weather").on());
        p.sky(Sky.SNOW);
        p.at(1);
        Look one = slot(p, "weather").look();
        assertTrue(slot(p, "weather").on());
        p.at(1.1);
        assertFalse(one.equals(slot(p, "weather").look()));
        assertTrue(one instanceof Look.Drawn d && d.letters().indexOf(FootballArt.BACK_SKY) > 0);
    }
}
