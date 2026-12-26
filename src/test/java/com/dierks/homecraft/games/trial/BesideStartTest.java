package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.cpu.NpcCrowd;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** NPC racers wait beside the start: out of everybody's head and view, on the ground if there is any, and never ahead. */
class BesideStartTest {

    private static final int N = NpcCrowd.MAX_IN_GAME;
    private static final RaceGrid.Surface FIELD = (x, y, z) -> y < 65 ? RaceGrid.Cell.SOLID : RaceGrid.Cell.AIR;

    private static Course.Spot start(float yaw) {
        return new Course.Spot(10.5, 65, -3.5, yaw, 0);
    }

    /** {ahead, to the side} of the start, as whoever stands on it sees it. */
    private static double[] seen(Course.Spot start, Course.Spot s) {
        double yaw = Math.toRadians(start.yaw());
        double dx = s.x() - start.x();
        double dz = s.z() - start.z();
        return new double[]{-dx * Math.sin(yaw) + dz * Math.cos(yaw), -dx * Math.cos(yaw) - dz * Math.sin(yaw)};
    }

    private static void fair(Course.Spot start, List<Course.Spot> spots) {
        assertEquals(N, spots.size());
        for (Course.Spot s : spots) {
            double[] at = seen(start, s);
            assertTrue(at[0] < 0, "nobody ahead of the start: " + s);
            assertTrue(Math.hypot(at[0], at[1]) > 1.2, "nobody inside whoever starts there: " + s);
            assertEquals(start.yaw(), s.yaw(), "looking where the others look");
            assertEquals(start.y(), s.y(), 1e-9);
            for (Course.Spot o : spots) {
                assertTrue(o == s || o.point().distance(s.point()) > 1, "nor inside each other");
            }
        }
    }

    @Test
    void besideTheStartWhicheverWayItFaces() {
        for (float yaw : new float[]{0, 90, 180, -90, 37, -143.5f}) {
            Course.Spot start = start(yaw);
            List<Course.Spot> spots = BesideStart.places(start, FIELD, N);
            fair(start, spots);
            assertTrue(seen(start, spots.get(0))[1] * seen(start, spots.get(1))[1] < 0, "one on each side first");
        }
    }

    /** A platform as wide as three blocks, an edge on one side of the start: on it, not over the edge. */
    @Test
    void onTheGroundWhileThereIsAny() {
        Course.Spot start = start(0);
        RaceGrid.Surface ledge = (x, y, z) -> y == 64 && x >= 10 && x <= 13 && z >= -8 && z <= -3 ? RaceGrid.Cell.SOLID : RaceGrid.Cell.AIR;
        List<Course.Spot> spots = BesideStart.places(start, ledge, N);
        fair(start, spots);
        for (Course.Spot s : spots) {
            assertEquals(RaceGrid.Cell.SOLID, ledge.at((int) Math.floor(s.x()), 64, (int) Math.floor(s.z())), s.toString());
        }
    }

    /** One block in the sky, or a flyer's perch: in the free air beside it. */
    @Test
    void inTheAirBesideALonelyBlock() {
        Course.Spot start = start(90);
        fair(start, BesideStart.places(start, (x, y, z) -> x == 10 && y == 64 && z == -4 ? RaceGrid.Cell.SOLID : RaceGrid.Cell.AIR, N));
    }

    /** A wall on the right, a low roof on the left: neither in them nor behind them. */
    @Test
    void neverInAWallNorBehindOne() {
        Course.Spot start = start(0); // the right is -x
        RaceGrid.Surface walled = (x, y, z) -> y < 65 || x == 9 && y < 68 || x == 12 && y == 66 ? RaceGrid.Cell.SOLID : RaceGrid.Cell.AIR;
        List<Course.Spot> spots = BesideStart.places(start, walled, 2);
        for (Course.Spot s : spots) {
            assertTrue(s.x() > 10.3 && s.x() < 11.7, s.toString());
            assertTrue(s.point().distance(start.point()) > 1.2, s.toString());
        }
        assertEquals(List.of(start), BesideStart.places(start, (x, y, z) -> x == 10 && z == -4 && y >= 65 ? RaceGrid.Cell.AIR
                : RaceGrid.Cell.SOLID, 1), "walled in on every side: the start, as before");
    }

    /** From beside the start over to the path: all of it at Go, less with every block, nothing at the first target. */
    @Test
    void overToThePathInTheFirstBlocks() {
        Course.Spot start = start(0);
        Course.Mark first = new Course.Mark(10.5, 65, 11.5, 3);
        assertEquals(1, BesideStart.aside(start, first, 10.5, -3.5), 1e-9);
        double last = 1;
        for (double z = -3.3; z < 1.4; z += 0.2) {
            double now = BesideStart.aside(start, first, 10.5, z);
            assertTrue(now < last && last - now < 0.1, "a little at a time");
            last = now;
        }
        assertEquals(0, BesideStart.aside(start, first, 10.5, 1.6), 1e-9);
        assertEquals(0, BesideStart.aside(start, new Course.Mark(10.5, 65, 0.5, 2), 10.5, -1.5), 1e-9, "a near target: by then");
    }
}
