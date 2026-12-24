package com.dierks.homecraft.unicorn;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The horn against the head it stands on, on a client written out here by its own rules (26.3's
 * {@code SteppedInterpolationHandler}, {@code LinearInterpolationHandler} and {@code BodyRotationControl}).
 */
class HornTurnTest {

    /** An entity's direction on a client: told of, it turns there in {@code steps} even steps. */
    private static final class Shown {
        double yaw;
        double target;
        int left;

        Shown(double yaw) {
            this.yaw = yaw;
            this.target = yaw;
        }

        void told(double to, int steps) {
            if (to != target || left > 0) {
                target = to;
                left = steps;
            }
        }

        void tick() {
            if (left > 0) {
                yaw += (target - yaw) / left--;
            }
        }
    }

    /** The widest gap between horn and body when a unicorn on foot turns as {@code yaw} says (degrees at tick). */
    private static double widestOnFoot(IntToDoubleFunction yaw, int firstTick, boolean asBefore) {
        Shown horse = new Shown(yaw.applyAsDouble(0));
        Shown horn = new Shown(yaw.applyAsDouble(0));
        double lastSent = yaw.applyAsDouble(0);
        double widest = 0;
        for (int t = 1; t < 80; t++) {
            int lived = firstTick + t;
            double now = yaw.applyAsDouble(t);
            // both are told of at once, where the horse has got to
            if (asBefore) {
                horn.told(now, 2);
            } else if (HornTurn.toldNow(lived)) {
                horn.told(now, HornTurn.HORSE_SENDS_EVERY);
            }
            if (lived % 3 == 0 && now != lastSent) {
                horse.told(now, 3);
                lastSent = now;
            }
            horse.tick();
            horn.tick();
            widest = Math.max(widest, Math.abs(horse.yaw - horn.yaw));
        }
        return widest;
    }

    @Test
    void onFootTheHornTurnsWithTheBodyHoweverSharpTheTurn() {
        List<IntToDoubleFunction> turns = List.of(
                t -> t < 10 ? 0 : 90, // a quarter turn in one tick, as a mob takes a corner
                t -> t < 10 ? 0 : t < 11 ? 90 : 180, // right round
                t -> t < 10 ? 0 : Math.min(180, (t - 9) * 7.0), // a slow bend
                t -> 60 * Math.sin(t / 5.0)); // to and fro
        for (IntToDoubleFunction turn : turns) {
            for (int phase = 0; phase < 3; phase++) {
                assertEquals(0.0, widestOnFoot(turn, phase, false), 1e-9);
            }
        }
        double before = 0;
        for (int phase = 0; phase < 3; phase++) {
            before = Math.max(before, widestOnFoot(turns.get(1), phase, true));
        }
        // more than 60 degrees at 1.1 blocks from the seat: the block's width the real check saw it hang away
        assertTrue(before > 60, "this client shows what the real check saw before: " + before);
    }

    /** The widest gap for the rider and for a watcher when the rider looks as {@code yaw} says. */
    private static double[] widestRidden(IntToDoubleFunction yaw) {
        HornTurn turn = new HornTurn();
        Shown riders = new Shown(yaw.applyAsDouble(0));
        Shown watched = new Shown(yaw.applyAsDouble(0));
        Shown riderSeen = new Shown(yaw.applyAsDouble(0));
        double horseSeen = yaw.applyAsDouble(0);
        Deque<Double> own = new ArrayDeque<>();
        double[] widest = new double[2];
        for (int t = 1; t < 80; t++) {
            double look = yaw.applyAsDouble(t); // what the rider's client told the server for this tick
            turn.look((float) look, 0f);
            riders.told(turn.yaw(true), 1);
            watched.told(turn.yaw(false), 1);
            if (t % 2 == 0) {
                riderSeen.told(look, 2);
            }
            horseSeen = riderSeen.yaw; // a client ticks the horse before its rider
            riderSeen.tick();
            riders.tick();
            watched.tick();
            // the rider's own client is a tick further by the time this one's horn comes back to it
            widest[0] = Math.max(widest[0], Math.abs(yaw.applyAsDouble(t + 1) - riders.yaw));
            widest[1] = Math.max(widest[1], Math.abs(horseSeen - watched.yaw));
        }
        return widest;
    }

    @Test
    void riddenTheHornKeepsUpForTheRiderAndForEveryoneElse() {
        double[] steady = widestRidden(t -> t * 6.0); // a third of a turn a second
        assertTrue(steady[0] <= 6.0 + 1e-3, "one tick of the turn: " + steady[0]);
        assertTrue(steady[1] <= 6.0 + 1e-3, "for the others: " + steady[1]);
        double[] sharp = widestRidden(t -> t < 10 ? 0 : Math.min(90, (t - 9) * 15.0)); // a quarter turn in 0.3 s
        assertTrue(sharp[0] <= 15.0 + 1e-3, "one tick of the turn: " + sharp[0]);
        assertTrue(sharp[1] <= 15.0 + 1e-3, "for the others: " + sharp[1]);
        assertEquals(0.0, widestRidden(t -> 30)[0], 1e-4);
    }

    @Test
    void itIsToldOfInItsFirstTickAndThenEveryThird() {
        List<Integer> told = new ArrayList<>();
        for (int lived = 0; lived < 10; lived++) {
            if (HornTurn.toldNow(lived)) {
                told.add(lived);
            }
        }
        assertEquals(List.of(0, 3, 6, 9), told);
    }

    @Test
    void aLevelHeadHasTheHornExactlyWhereTheSettingsPutIt() {
        HornTurn.Pose level = HornTurn.pose(1.1f, 0.64f, (float) Math.toRadians(30), 0f, 0f);
        assertEquals(new Vector3f(0f, 0.64f, 1.1f), level.place());
        Vector3f tip = new Vector3f(0, 1, 0).rotate(level.turn());
        assertEquals(0.5f, tip.z, 1e-5f);
        assertEquals(0.866f, tip.y, 1e-3f);
    }

    @Test
    void aBowedHeadTakesTheHornDownAndForwardAndALiftedOneBack() {
        HornTurn.Pose level = HornTurn.pose(1.1f, 0.64f, (float) Math.toRadians(30), 0f, 0f);
        HornTurn.Pose bowed = HornTurn.pose(1.1f, 0.64f, (float) Math.toRadians(30), 0f, 20f);
        HornTurn.Pose lifted = HornTurn.pose(1.1f, 0.64f, (float) Math.toRadians(30), 0f, -20f);
        assertTrue(bowed.place().z > level.place().z && bowed.place().y < level.place().y);
        assertTrue(lifted.place().z < level.place().z);
        Vector3f root = new Vector3f(0, HornTurn.NECK_UP, HornTurn.NECK_FORWARD);
        assertEquals(root.distance(level.place()), root.distance(bowed.place()), 1e-4f, "it stays on the forehead");
    }

    /** A horse that lowers its head to the grass takes the horn with it: low in front of it, pointing down and ahead. */
    @Test
    void aGrazingHeadTakesTheHornDownToTheGrass() {
        HornTurn.Pose level = HornTurn.pose(1.1f, 0.64f, (float) Math.toRadians(30), 0f, 0f);
        HornTurn.Pose low = HornTurn.grazing(1.1f, 0.64f, (float) Math.toRadians(30), 0f);
        assertTrue(low.place().y < level.place().y - 1.2f, "off the top of a lifted head: " + low.place());
        assertTrue(low.place().z > level.place().z, "and in front of its chest: " + low.place());
        Vector3f tip = new Vector3f(0, 1, 0).rotate(low.turn());
        assertTrue(tip.y < 0 && tip.z > 0, "its point ahead and down: " + tip);
    }

    @Test
    void aNewRiderStartsWithTheirOwnLook() {
        HornTurn turn = new HornTurn();
        turn.look(10f, 20f);
        assertEquals(10f, turn.yaw(false));
        assertEquals(10f, turn.bow(false));
        turn.look(20f, 0f);
        assertEquals(20f, turn.yaw(true));
        assertEquals(10f, turn.yaw(false));
        turn.look(30f, 0f);
        turn.look(40f, 0f);
        assertEquals(20f, turn.yaw(false));
        turn.forgetLook();
        turn.look(-90f, 0f);
        assertEquals(-90f, turn.yaw(false));
    }
}
