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
}
