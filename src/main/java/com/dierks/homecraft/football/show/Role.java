package com.dierks.homecraft.football.show;

/** What a player is on the field for in one play. */
public enum Role {
    CENTER(1), GUARD(1), TACKLE(1), TIGHT_END(2), QUARTERBACK(3), RUNNING_BACK(4), RECEIVER(5),
    DEFENSIVE_TACKLE(1), DEFENSIVE_END(1), LINEBACKER(2), CORNERBACK(5), SAFETY(4),
    KICKER(3), PUNTER(3), HOLDER(4), GUNNER(5), RETURNER(4), COVER(2), RUSHER(1);

    /** Men of the same build: whoever played one role of a group plays the next one of it, when he is near. */
    final int build;

    Role(int build) {
        this.build = build;
    }

    /** Which of his team's three crews he belongs to: 0 has the ball, 1 is against it, 2 kicks. */
    int crew() {
        return ordinal() <= RECEIVER.ordinal() ? 0 : ordinal() <= SAFETY.ordinal() ? 1 : 2;
    }

    /** One of the big men in the line. */
    boolean big() {
        return build == 1;
    }
}
