package com.dierks.homecraft.games.clubhouse;

/** What an NPC looker decides by: where it goes to look next, and what it has looked into already. */
interface LookerBrain {

    /** The next place to walk to from {@code from}, or {@code null} when there is none. */
    WalkGrid.Cell next(WalkGrid.Point from);

    /** It looks, from {@code at} facing {@code yaw} ({@code allRound}: standing, all about it). */
    int seen(WalkGrid.Point at, float yaw, boolean allRound);

    /** Whether it has looked into {@code cell} already. */
    boolean cleared(WalkGrid.Cell cell);

    /** {@code cell} can't be walked to: not again for now. */
    void skip(WalkGrid.Cell cell);

    /** It heard somebody at {@code where}. */
    void heard(WalkGrid.Point where);

    /** How long it looks about once it is there (ticks). */
    int lookTicks();

    /** How long it stands before a curtain and thinks before it lifts it (ticks). */
    int liftTicks();
}
