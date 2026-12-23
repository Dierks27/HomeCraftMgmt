package com.dierks.homecraft.dressup;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Somebody spinning on the spot in front of the mirror: once round one way within a moment is a twirl, and a twirl
 * sparkles. Fed the way they look every time it is looked at; looking left and right is no twirl. Pure.
 */
final class Twirl {

    /** Once round, near enough (degrees). */
    static final double ROUND = 330;
    /** ... within this long, and the next one no sooner than this after it (ms). */
    static final long WITHIN = 2_500;
    static final long REST = 3_000;

    private record Turn(long at, double by) {
    }

    private final Deque<Turn> turns = new ArrayDeque<>();
    private Float last;
    private long restUntil = Long.MIN_VALUE;

    /** They look along {@code yaw} now. @return whether that finished a twirl */
    boolean look(float yaw, long now) {
        if (last == null) {
            last = yaw;
            return false;
        }
        double by = MirrorPlace.wrap(yaw - last);
        last = yaw;
        if (now < restUntil) {
            return false;
        }
        if (by != 0) {
            turns.addLast(new Turn(now, by));
        }
        while (!turns.isEmpty() && now - turns.getFirst().at() > WITHIN) {
            turns.removeFirst();
        }
        double sum = 0;
        for (Turn t : turns) {
            sum += t.by();
        }
        if (Math.abs(sum) < ROUND) {
            return false;
        }
        turns.clear();
        restUntil = now + REST;
        return true;
    }
}
