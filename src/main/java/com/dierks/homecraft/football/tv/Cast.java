package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.Man;
import com.dierks.homecraft.football.show.Role;
import com.dierks.homecraft.football.show.Show;

import java.util.Arrays;

/**
 * Who the twenty-two are: in the play before (until each sets out for his next place), in the play, and in the try after its
 * touchdown.
 */
record Cast(Man[] was, Man[] now, Man[] point) {

    static final Cast NOBODY = of(new Man[Show.MEN]);

    static Cast of(Man[] same) {
        Man[] men = same.clone();
        for (int i = 0; i < men.length; i++) {
            men[i] = men[i] == null ? Man.SOMEBODY : men[i];
        }
        return new Cast(men, men, men);
    }

    /** What a man of each role weighs and measures when nobody says: pounds, inches. */
    private static int[] usual(Role role) {
        return switch (role) {
            case CENTER, GUARD, TACKLE, DEFENSIVE_TACKLE -> new int[]{312, 76};
            case DEFENSIVE_END -> new int[]{275, 76};
            case TIGHT_END, LINEBACKER, COVER, RUSHER -> new int[]{245, 75};
            case RUNNING_BACK -> new int[]{218, 70};
            case RECEIVER, CORNERBACK, GUNNER, RETURNER, SAFETY -> new int[]{195, 72};
            default -> new int[]{215, 75};
        };
    }

    /**
     * How much wider and how much taller than the usual picture he is drawn. A lineman is broad and big, a receiver lean, a
     * running back short and stocky; a little more than in life, for they are small up there.
     */
    static double[] build(Man man, Role role) {
        int[] usual = usual(role == null ? Role.QUARTERBACK : role);
        double pounds = man.pounds() > 0 ? man.pounds() : usual[0];
        double inches = man.inches() > 0 ? man.inches() : usual[1];
        return new double[]{within(1 + (pounds / inches - 2.95) * 0.2, 0.9, 1.26), within(1 + (inches - 74) * 0.018, 0.9, 1.08)};
    }

    private static double within(double v, double from, double to) {
        return Math.max(from, Math.min(to, v));
    }

    @Override
    public String toString() {
        return Arrays.toString(now);
    }
}
