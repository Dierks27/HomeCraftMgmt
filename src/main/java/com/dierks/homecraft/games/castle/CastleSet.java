package com.dierks.homecraft.games.castle;

import java.util.ArrayList;
import java.util.List;

/**
 * What one part of the castle has standing, and what it means to do in a moment: its {@link CastleProps}, its
 * {@link CastleFigures}, and {@link #after}. Each {@link CastleRoom} gets one of its own from {@link CastleKit#set} and
 * keeps it; the kit ticks it, and clears it whatever happens when the last visitor is gone or the castle stops.
 */
final class CastleSet {

    private record Later(long at, Runnable what) {
    }

    private final CastleProps props;
    private final CastleFigures figures;
    private final List<Later> later = new ArrayList<>();
    private long now;

    CastleSet(CastleStage stage, CastleTaps taps) {
        this.props = new CastleProps(stage, taps, this);
        this.figures = new CastleFigures(stage, taps, this);
    }

    CastleProps props() {
        return props;
    }

    CastleFigures figures() {
        return figures;
    }

    /** Do {@code what} in so many ticks, unless this set was cleared before. */
    void after(int ticks, Runnable what) {
        later.add(new Later(now + Math.max(1, ticks), what));
    }

    void tick() {
        now++;
        for (Later l : List.copyOf(later)) {
            if (l.at() <= now && later.remove(l)) {
                l.what().run();
            }
        }
        figures.tick();
    }

    void second() {
        props.second();
        figures.second();
    }

    /** Everything away and nothing meant any more. */
    void clear() {
        later.clear();
        figures.clear();
        props.clear();
    }
}
