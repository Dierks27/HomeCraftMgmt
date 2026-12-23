package com.dierks.homecraft.games.gen.dropper;

import com.dierks.homecraft.games.gen.api.Slots;

import java.util.List;

/**
 * The Dropper's slots (EVENTS-DROPPER-SPEC §B.1.2) under the names this package used before the
 * wiring (WP-D) moved them into {@link Slots}: generator {@code dropper}, row game {@code trials},
 * kind {@code dropper}, and the mix as the slot's difficulty ({@code plots} levels at most).
 * Every constant here IS the {@link Slots} one, so there is one definition.
 */
public final class DropperSlots {

    /** The generator id ({@link DropperPlanner#id()}): {@link Slots#DROPPER}. */
    public static final String DROPPER = Slots.DROPPER;

    /** Easy Dropper: 3 easy levels, the path holes lit ("follow the light"). Retired. */
    public static final Slots.Def EASY = Slots.EASY_DROPPER;
    /** Dropper: 8 levels that get harder, the last the Long Drop. */
    public static final Slots.Def DROPPER_SLOT = Slots.FRESH_DROPPER;
    /** Deep Dropper: 10 harder levels. */
    public static final Slots.Def DEEP = Slots.DEEP_DROPPER;
    /** Endless Dropper: 25 levels, then round the last 15. */
    public static final Slots.Def ENDLESS = Slots.ENDLESS_DROPPER;
    /** Classic Dropper: holds a recalled dropper of any mix. */
    public static final Slots.Def CLASSIC = Slots.CLASSIC_DROPPER;

    /** Every dropper slot that is built, in display order. */
    public static final List<Slots.Def> ALL = List.of(DROPPER_SLOT, DEEP, ENDLESS, CLASSIC);

    private DropperSlots() {
    }
}
