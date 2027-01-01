package com.dierks.homecraft.games.hideout;

import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

/** What a round outside does and doesn't allow (pure, over names and numbers). {@link OutGuard} asks it. */
final class OutRules {

    /** Nobody is hurt this long after a round either: they may still be in the air, or beside a monster. */
    static final long GRACE_MS = 10_000;
    /** In fire, lava, a wall or without air longer than this: back to where they last stood well. */
    static final long TROUBLE_MS = 1_000;
    /** One kind word a minute to whoever tries to break or place something. */
    static final long WORD_MS = 60_000;
    /** The night sight lasts this long at a time (ticks): all that a crash could leave. */
    static final int SIGHT_TICKS = 300;
    /** Darker than this it comes, brighter than that it goes (light levels). */
    static final int DARK = 8;
    static final int BRIGHT = 12;

    /** A looker finds by being near only once they have gone so far (blocks) or looked so long (ms): whoever is still beside them runs. */
    static final double SET_OFF = 3;
    static final long SET_OFF_MS = 5_000;
    /** A click towards a hider one sees finds them from so far (blocks), and may miss them by so much. */
    static final double POINT = 8;
    static final double POINT_MISS = 0.6;
    /** Whoever hides so near the looker (blocks) is shown to run: first so long (s) into the count, then every so often. */
    static final double TOO_NEAR = 8;
    static final int RUN_AFTER = 8;
    static final int RUN_EVERY = 6;
    /** After "Come out!" (or the time) everybody has so long (ms) to go and look where the hiders are. */
    static final long MEET_MS = 15_000;
    /** ...or less: a looker has come so near (blocks) each of them. */
    static final double MET = 4;
    /** Between two rounds nobody is hurt and everybody sees, while the leader chooses: no longer than this. */
    static final long REST_MS = 60_000;
    /** Between two jumps back to where one began. */
    static final long BACK_MS = 10_000;

    private OutRules() {
    }

    /** Whether a looker who has gone {@code gone} blocks since the looking began finds by being near. */
    static boolean setOff(double gone, long lookingMs) {
        return gone >= SET_OFF || lookingMs >= SET_OFF_MS;
    }

    /** Whether somebody hiding {@code away} blocks from the looker is shown to run, {@code s} seconds into the count. */
    static boolean run(int s, int left, double away) {
        return left > 3 && s >= RUN_AFTER && (s - RUN_AFTER) % RUN_EVERY == 0 && away < TOO_NEAR;
    }

    /**
     * Whether the end has been seen, {@code ms} after it came: a cheer when everybody was found; else when the hiders
     * were gone to ({@code met}), or the time for that is over.
     */
    static boolean seenTheEnd(boolean allFound, long ms, long cheerMs, boolean met) {
        return ms >= (allFound || met ? cheerMs : Math.max(cheerMs, MEET_MS));
    }

    /** Whether a hurt is taken off somebody who plays: all but the void and {@code /kill}. */
    static boolean spares(DamageCause cause) {
        return cause != DamageCause.VOID && cause != DamageCause.KILL;
    }

    /**
     * Whether a hand may use the block {@code name} (a material's name) in a round: what one hides behind, and nothing that
     * would change the home.
     */
    static boolean usable(String name) {
        return name.endsWith("_DOOR") || name.endsWith("_TRAPDOOR") || name.endsWith("_FENCE_GATE")
                || name.endsWith("_BUTTON") || name.equals("LEVER");
    }

    /** Whether a way of being moved is one that takes somebody out of the round when it ends outside the playground. */
    static boolean away(TeleportCause cause) {
        return cause == TeleportCause.COMMAND || cause == TeleportCause.PLUGIN || cause == TeleportCause.UNKNOWN
                || cause == TeleportCause.SPECTATE;
    }

    /**
     * Whether somebody stands well, so that they may be put back here.
     *
     * @param feet  the block their feet are in
     * @param under the block they stand on
     * @param full  whether that one is a whole block
     */
    static boolean standsWell(boolean ground, boolean wet, boolean burns, String feet, String under, boolean full) {
        return ground && !wet && !burns && full && !hot(feet) && !hot(under);
    }

    private static boolean hot(String name) {
        return name.contains("LAVA") || name.contains("FIRE") || name.equals("MAGMA_BLOCK") || name.equals("CACTUS")
                || name.equals("SWEET_BERRY_BUSH") || name.equals("POWDER_SNOW") || name.equals("WITHER_ROSE")
                || name.equals("POINTED_DRIPSTONE");
    }

    /** What to do about somebody's sight now. */
    enum Sight {
        GIVE, TAKE, LEAVE
    }

    /**
     * The night sight of somebody who plays.
     *
     * @param ours whether the last one came from us
     * @param left how long the night sight they have lasts (ticks; 0: none, below 0: for ever)
     * @param light how light it is where they are, the hour counted in
     */
    static Sight sight(boolean on, boolean ours, int left, int light) {
        boolean own = left < 0 || left > SIGHT_TICKS || left > 0 && !ours;
        if (own) {
            return Sight.LEAVE; // they drank it themselves
        }
        if (on && (light < DARK || ours && left > 0 && light < BRIGHT)) {
            return left < SIGHT_TICKS - 60 ? Sight.GIVE : Sight.LEAVE; // never so short that it flickers
        }
        return ours && left > 0 ? Sight.TAKE : Sight.LEAVE;
    }

    /** Whether the night sight somebody has is ours to take: the one we gave, not a longer one they drank since. */
    static boolean takesSight(boolean ours, int left) {
        return ours && left > 0 && left <= SIGHT_TICKS;
    }
}
