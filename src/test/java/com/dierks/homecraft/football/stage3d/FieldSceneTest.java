package com.dierks.homecraft.football.stage3d;

import com.dierks.homecraft.football.tv.Picture;
import com.dierks.homecraft.football.tv.TableauTest;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The field on the table: what it costs, that nothing leaves it, and that a place turns as it says. */
class FieldSceneTest {

    /** The scoreboard over the table and the three tap targets, beside what the scene has. */
    private static final int BOARD = 18 + 7 + 3;

    /** Counts what one player's computer is told in a second, at ten moments a second. */
    private static final class Count {
        final FieldScene scene;
        final double still;
        final List<Seen> seen;
        final Tableau t = new Tableau();
        int second;
        int ticks;
        int most;
        long all;
        long seconds;

        Count(Place place) {
            scene = new FieldScene(place, false, place.yard() == 1);
            still = FieldStage.still(place);
            seen = scene.props().stream().map(p -> new Seen()).toList();
        }

        void draw(Picture p, boolean cut) {
            p.tableau(t);
            scene.fill(t, cut);
            for (int i = 0; i < seen.size(); i++) {
                Prop prop = scene.props().get(i);
                int what = seen.get(i).next(prop, cut ? 0 : 3, still);
                // all that is set in one tick goes out in one packet; only letters that turn are moved with one of their own
                second += what == 0 ? 0 : prop.written && (what & Seen.MOVED) != 0 && what != Seen.MOVED ? 2 : 1;
            }
            if (++ticks == 10) {
                most = Math.max(most, second);
                all += second;
                seconds++;
                second = ticks = 0;
            }
        }
    }

    @Test
    void theTableCostsNoMoreThanItMay() {
        Count c = new Count(new Place(0, 0, 0, 180, Place.TABLE));
        assertTrue(c.seen.size() + BOARD <= 95, c.seen.size() + " things");
        TableauTest.games(1, c::draw);
        System.out.println("table: " + c.seen.size() + " things, packets a second " + c.all / c.seconds + ", at most " + c.most + ", over " + c.seconds + " s");
        assertTrue(c.most <= 330, c.most + " packets in one second");
        assertTrue(c.all / c.seconds < 200);
    }

    /** The men of the stadium, without the crowd round them (300 in a second more): there are 2,000 packets in a second for all of it, 900 on average. */
    @Test
    void menOfPartsCostNoMoreThanTheyMay() {
        Count c = new Count(new Place(0, 0, 0, 0, 1));
        assertTrue(c.seen.size() <= 250, c.seen.size() + " things");
        TableauTest.games(1, c::draw);
        System.out.println("stadium: " + c.seen.size() + " things, packets a second " + c.all / c.seconds + ", at most " + c.most + ", over " + c.seconds + " s");
        assertTrue(c.most <= 1700, c.most + " packets in one second");
        assertTrue(c.all / c.seconds < 900);
    }

    /** With nothing on the grass, its wood and the two goals are all there is. */
    @Test
    void anEmptyFieldIsOnlyAField() {
        FieldScene scene = new FieldScene(new Place(0, 0, 0, 180, Place.TABLE), false, false);
        scene.bare(com.dierks.homecraft.football.tv.Sky.DAY);
        Set<String> there = new HashSet<>();
        for (Prop p : scene.props()) {
            if (p.on) {
                there.add(p.name);
                assertTrue(p.figure != null && p.sx > 0, p.name);
            }
        }
        assertEquals(Set.of("frame", "field", "goal 0", "goal 1"), there);
    }

    @Test
    void nobodyRunsOverTheTablesEdge() {
        Count c = new Count(new Place(0, 0, 0, 180, Place.TABLE));
        Set<String> off = new HashSet<>();
        TableauTest.games(5, (p, cut) -> {
            c.draw(p, cut);
            for (Prop o : c.scene.props()) {
                if (o.on && (o.name.startsWith("man") || o.name.startsWith("judge") || o.name.equals("bearer")) && (Math.abs(o.x) > 4.6 || Math.abs(o.z) > 2.06)) {
                    off.add(o.name + " " + o.x + " " + o.z);
                }
                assertTrue(!o.on || o.figure != null || o.words != null, o.name + " is something");
            }
        });
        assertEquals(Set.of(), off);
    }

    @Test
    void aPlaceIsTheSameBothWaysRound() {
        Place stadium = new Place(100, 4, 50, 0, 1);
        assertEquals(150, stadium.atX(100, 0), 1e-9, "the visitors' goal line is east");
        assertEquals(76, stadium.atZ(50, 26), 1e-9, "the camera's side is south");
        assertEquals(-90, stadium.yaw(0), 1e-4, "looking toward it is looking east");
        Place table = new Place(0, 0, 0, 180, Place.TABLE);
        assertEquals(-50 / 14.0, table.atX(100, 0), 1e-9, "from the north it is on the right");
        assertEquals(-1, table.atZ(50, 14), 1e-9);
        assertEquals(90, table.yaw(0), 1e-4);
        assertEquals(180, Math.abs(table.yaw(Math.PI / 2)), 1e-3, "toward the camera's side is north");
        for (int turn = 0; turn < 360; turn += 90) { // a yaw's way is the way the spots go
            Place p = new Place(3, 0, 7, turn, 0.5);
            for (double h = 0; h < 6; h += 0.7) {
                double yaw = Math.toRadians(p.yaw(h));
                double x = p.atX(50 + Math.cos(h), Math.sin(h)) - p.atX(50, 0);
                double z = p.atZ(50 + Math.cos(h), Math.sin(h)) - p.atZ(50, 0);
                assertEquals(-Math.sin(yaw) * 0.5, x, 1e-4);
                assertEquals(Math.cos(yaw) * 0.5, z, 1e-4);
            }
        }
    }
}
