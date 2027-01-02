package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.pack.StadiumArt;
import com.dierks.homecraft.pack.StadiumArt.Mood;

import java.util.ArrayList;
import java.util.List;

/**
 * The people in the stands of the stadium: where they sit, and who is on his feet at a moment. They jump up when the hosts
 * score, each block of them at its own beat, and the wave goes round while the teams rest. Pure: no entity.
 */
final class StadiumCrowd {

    /** Yards the wave is long, and yards from one to the next. */
    private static final double WAVE_WIDE = 13;
    private static final double WAVE_LONG = 125;
    /** So many moments (two ticks each) from one jump to the next while they cheer. */
    private static final int BEAT = 5;

    /** Four rows of people, as offsets from the box's corner: the middle of the first row's front edge. {@code along}: which yard line they sit at.
     * {@code box}: they fill the gap of that box of seats, for everybody but those who sit in it; null: it is no gap. */
    record Piece(double x, double y, double z, float yaw, int wide, int kind, double along, StadiumPlan.Stand box) {
        Piece of(StadiumPlan.Stand gap) {
            return new Piece(x, y, z, yaw, wide, kind, along, gap);
        }

        /** Do their first two rows sit right before a box behind a goal? Whoever sits in it has them there, in the round and from behind. */
        boolean before() {
            return box != null && box != StadiumPlan.Stand.LOW && y == StadiumPlan.FIRST;
        }
    }

    private final List<Piece> pieces = pieces();
    private final Mood[] mood = new Mood[pieces.size()];
    private final boolean[] up = new boolean[pieces.size()];
    private int beat;

    List<Piece> all() {
        return pieces;
    }

    Mood mood(int i) {
        return mood[i];
    }

    /** Is he just now in the air? */
    boolean up(int i) {
        return up[i];
    }

    /** What one piece does next has changed: its picture, or whether it is in the air. */
    interface Changes {
        void mood(int piece);

        void jump(int piece);
    }

    /** Nobody is there any more, or all of them come: everybody sits. */
    void all(Mood now, Changes told) {
        for (int i = 0; i < mood.length; i++) {
            mood[i] = now;
            told.mood(i);
            if (up[i]) {
                up[i] = false;
                told.jump(i);
            }
        }
    }

    /** So many moments after the game the first of them gets up to go, and so many from one to the next. */
    private static final int LINGER = 10 * 20;
    private static final int LEAVES = 6;
    /** For how many moments the game has been over. */
    private int over;

    void next(Tableau now, Changes told) {
        next(now, false, told);
    }

    /** Every second tick of a game. @param over it is, and the field is empty: now they go home, a block of them after the other */
    void next(Tableau now, boolean over, Changes told) {
        beat++;
        this.over = over ? this.over + 1 : 0;
        int gone = (this.over - LINGER) / LEAVES;
        for (int i = 0; i < mood.length; i++) {
            if (i * 37 % mood.length < gone) {
                if (mood[i] != Mood.AWAY) {
                    mood[i] = Mood.AWAY;
                    told.mood(i);
                }
                if (up[i]) {
                    up[i] = false;
                    told.jump(i);
                }
                continue;
            }
            boolean wave = !Double.isNaN(now.wave) && mod(now.wave - pieces.get(i).along, WAVE_LONG) < WAVE_WIDE;
            boolean stands = now.homeCheers || wave;
            Mood to = stands ? Mood.UP : Mood.SIT;
            boolean air = stands && (wave && to != mood[i] || up[i]); // for a score each jumps at his own beat, not all in the same tick
            if (to != mood[i]) {
                mood[i] = to;
                told.mood(i);
            } else if (now.homeCheers && (beat + i * 3) % BEAT == 0) {
                air = !up[i];
            }
            if (air != up[i]) {
                up[i] = air;
                told.jump(i);
            }
        }
    }

    private static double mod(double a, double b) {
        return a - b * Math.floor(a / b);
    }

    static List<Piece> pieces() {
        List<Piece> out = new ArrayList<>();
        int[][] groups = {{1, StadiumPlan.FIRST}, {1 + StadiumArt.ROWS, StadiumPlan.FIRST + StadiumArt.ROWS}, {StadiumPlan.STEP + 1, StadiumPlan.SECOND}};
        int kind = 0;
        for (int g = 0; g < groups.length; g++) {
            double d = groups[g][0] + 0.35;
            int y = groups[g][1];
            for (int k = 0; k < 9; k++) { // the far side
                out.add(piece(39.5 + 12 * k, y, 17 - d, 0f, 11, kind++));
            }
            for (int k = 0; k < 4; k++) { // the near side, left and right of the box
                out.add(piece(39.5 + 12 * k, y, 80 + d, 180f, 11, kind++));
                out.add(piece(100.5 + 12 * k, y, 80 + d, 180f, 11, kind++));
            }
            // in the middle too; from the field the box there is full of people, on its own floor
            out.add(new Piece(88, g == 0 ? StadiumPlan.LOW : y, 80 + d, 180f, 11, kind++ * 7 % 11, 50, g == 2 ? null : StadiumPlan.Stand.LOW));
            for (int k = 0; k < 3; k++) { // behind the goals
                boolean gap = k == 1 && g < 2;
                out.add(piece(20 - d, y, 36.8 + 11.7 * k, -90f, 11, kind++).of(gap ? StadiumPlan.Stand.LEFT : null));
                out.add(piece(156 + d, y, 36.8 + 11.7 * k, 90f, 11, kind++).of(gap ? StadiumPlan.Stand.RIGHT : null));
            }
            for (int c = 0; c < 4; c++) { // and round the corners
                double mx = c % 2 == 0 ? 20 + StadiumPlan.ROUND : 156 - StadiumPlan.ROUND;
                double mz = c < 2 ? 17 + StadiumPlan.ROUND : 80 - StadiumPlan.ROUND;
                for (int a = 15; a < 90; a += 30) {
                    double turn = Math.toRadians(a);
                    double ox = Math.cos(turn) * (c % 2 == 0 ? -1 : 1);
                    double oz = Math.sin(turn) * (c < 2 ? -1 : 1);
                    float yaw = (float) Math.toDegrees(Math.atan2(ox, -oz)); // looking inward: (-ox, -oz)
                    out.add(piece(mx + ox * (StadiumPlan.ROUND + d), y, mz + oz * (StadiumPlan.ROUND + d), yaw, g == 0 ? 7 : g == 1 ? 9 : 11, kind++));
                }
            }
        }
        return out;
    }

    private static Piece piece(double x, double y, double z, float yaw, int wide, int kind) {
        return new Piece(x, y, z, yaw, wide, kind * 7 % 11, x - StadiumPlan.FIELD[0] + 50, null);
    }
}
