package com.dierks.homecraft.dressup;

/**
 * The room inside a mirror's closed case, and how big the figure in it may be so that nothing of it ever comes out: not
 * the hem of a wide skirt, not an arm, the wings, the tip of a hat (the owner: "so you don't see a random person standing
 * behind the mirror"). Both mirrors stand on these numbers, {@link MirrorFrame}'s case, {@code pack.MirrorArt}'s and the
 * figure alike. Blocks unless it says otherwise; "out" is out from the wall behind the mirror. Pure numbers, so a test can
 * turn the figure right round and measure.
 */
public final class MirrorRoom {

    /** One pixel of a player's skin on the player as the game draws one (a sixteenth of a block, drawn at 15/16). */
    public static final double PX = 0.9375 / 16;

    /** The case inside: the silver of its back, the glass, half its width, and the floor to the top of the arch. */
    public static final double BACK = 0.056;
    public static final double GLASS = 1.0125;
    public static final double HALF_WIDE = 0.67;
    public static final double HIGH = 2.42;
    /** The figure stands on a little round stage this high, in the middle between the back and the glass. */
    public static final double STAGE = 0.21;
    public static final double FIGURE_OUT = (BACK + GLASS) / 2;
    /** How far anything of the figure may be from its middle, to the back or to the glass: a finger is left free. */
    public static final double REACH = (GLASS - BACK) / 2 - 0.01;

    /**
     * How far a figure reaches from its middle whichever way it turns, in pixels: the hem of the widest skirt, its layers
     * and its sway included (it is all but round), more than the arms, and more than anything on a head that is held as
     * {@link #pitch} allows.
     */
    public static final double WIDEST_PX = 10.55;
    /** The same for a real elytra, which the game folds behind the back. */
    public static final double ELYTRA_PX = 15.3;
    /** The same for a hat with a brim ({@link #brimmed}). */
    public static final double BRIM_PX = 12.1;
    /** How far a skirt's hem reaches to the front and the back of somebody who looks straight out of the glass. */
    public static final double HEM_PX = 9.75;
    /** From the soles to the tip of the tallest hat, tilted as far as {@link #pitch} lets it. */
    public static final double TALLEST_PX = 42.9;

    /** How big the figure is in a mirror it turns round in, with an elytra on, and in one it only looks out of. */
    public static final double SCALE = 0.755;
    public static final double ELYTRA = 0.52;
    /** And under a hat with a brim: a little smaller, so that all of the brim is behind the glass. */
    public static final double BRIM = 0.655;
    public static final double SHOP_SCALE = 0.8;
    /** How far a reflection hops with its player, and how deep it curtsies when they crouch in a skirt or with wings. */
    public static final double HOP = 0.26;
    public static final double CURTSY = 0.09;

    /** The wings in a mirror: how far each spreads, how far behind the figure's middle they are, and half their thickness. */
    public static final double WING = 0.59;
    public static final double WING_BACK = 0.155;
    public static final double WING_THICK = 0.02;
    /** What is held (a flower) is only in the mirror while the figure looks this straight out of it (degrees). */
    public static final double STRAIGHT = 20;

    /** How far a body is left behind by a head that turns: what the game allows (degrees). */
    private static final float NECK = 50;

    private MirrorRoom() {
    }

    /** The hats with a brim that is wider than a skirt. */
    private static final java.util.Set<String> BRIMS = java.util.Set.of("hat_top", "hat_bowler", "hat_straw");

    /** Whether this head piece (an id, or null) has a brim that needs {@link #BRIM}. */
    public static boolean brimmed(String piece) {
        return piece != null && BRIMS.contains(piece);
    }

    /** A head's tilt in the mirror: a hat as tall as a child is wide leans out of a case sooner than its wearer sees it. */
    public static float pitch(float pitch) {
        return Math.max(-20, Math.min(28, pitch));
    }

    /**
     * Where a figure's body points when its head turns to {@code head}: the game leaves the body as it is until the head
     * is {@value #NECK} degrees off it, and then takes it along. Every viewer's game does this by itself.
     */
    public static float body(float body, float head) {
        float off = MirrorPlace.wrap(head - body);
        return Math.abs(off) <= NECK ? body : MirrorPlace.wrap(head - Math.copySign(NECK, off));
    }

    /**
     * How far each wing spreads for a body turned {@code turned} degrees from looking straight out of the glass: all the
     * way when it looks out of it or away from it, folded a little as it turns, so that neither tip meets the glass or
     * the back.
     */
    public static double wing(double turned) {
        double a = Math.toRadians(turned);
        double deep = Math.abs(Math.sin(a));
        double room = REACH - (WING_BACK + WING_THICK) * Math.abs(Math.cos(a));
        return deep < 1e-6 ? WING : Math.min(WING, room / deep);
    }

    /** Whether a body turned {@code turned} degrees looks out of the glass. */
    public static boolean straight(double turned) {
        return Math.abs(MirrorPlace.wrap((float) turned)) <= STRAIGHT;
    }

    /** Taps begin to count this long after the button that put a mirror up was let go, and in any case after this long (ms). */
    public static final long LET_GO = 300;
    public static final long AT_LAST = 2_000;

    /**
     * Whether a tap is only the button that put the mirror up, still held down (each few ticks of it are a tap).
     *
     * @param up   how long ago the mirror was put up (ms)
     * @param last how long ago the last such tap was
     */
    public static boolean stillHeld(long up, long last) {
        return up < AT_LAST && last < LET_GO;
    }
}
