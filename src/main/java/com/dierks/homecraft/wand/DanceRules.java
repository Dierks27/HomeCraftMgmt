package com.dierks.homecraft.wand;

import java.util.Set;

/**
 * The rules of the Dance spell as plain facts in and answers out (no server): who dances, for how long, how big its
 * steps are, and when a dance is over early. {@link Dance} has the dances, {@link DanceFloor} the animals.
 */
final class DanceRules {

    private DanceRules() {
    }

    // ---- who ---------------------------------------------------------------------------------------------------------

    /**
     * The animals the server's own types don't call one ({@code Animals}, {@code WaterMob}, {@code Ambient}): the allay
     * and the sulfur cube, both as gentle as a sheep.
     */
    static final Set<String> ALSO = Set.of("ALLAY", "SULFUR_CUBE");

    /**
     * Whether something of this kind is an animal the spell is for. Any animal at all, tame or wild, also one the game
     * gets later. Never a player, a villager, a golem or a monster.
     *
     * @param type    its {@code EntityType} name
     * @param animal  the server calls it an animal, a creature of the water, or a bat's kin
     */
    static boolean animal(String type, boolean animal) {
        return animal || ALSO.contains(type);
    }

    /**
     * Whether one that is after somebody is left alone: no spell of the wand helps in a fight. A cat after a rabbit
     * forgets it for a dance.
     *
     * @param after     it has somebody it is after
     * @param aPlayer   that is a player
     * @param aMonster  that is a monster
     */
    static boolean fighting(boolean after, boolean aPlayer, boolean aMonster) {
        return after && (aPlayer || aMonster);
    }

    /**
     * How far a small animal may be from the line she looks along and still be the one she means (blocks): a chick is
     * hard to hit for a small hand. Only when she points at nobody else.
     */
    static final double NEAR = 1.1;

    /**
     * Whether an animal of this kind looks right making this gesture. The game draws some of them for the grown ones
     * only: a polar bear cub that stands up has its head floating over it, a panda cub that sits down hangs in the air,
     * and the foal of a donkey grazes with its nose under the ground. A little one goes on with its steps instead.
     */
    static boolean looksRight(String type, DanceFigure.Act act, boolean baby) {
        return !baby || !(type.equals("POLAR_BEAR") && act == DanceFigure.Act.REAR
                || type.equals("PANDA") && act == DanceFigure.Act.SIT
                || type.equals("SNIFFER") && act == DanceFigure.Act.DIG // only a grown one digs
                || (type.equals("DONKEY") || type.equals("MULE")) && act == DanceFigure.Act.GRAZE);
    }

    /** The kinds the game draws with a head that never moves. */
    private static final Set<String> STIFF = Set.of("FROG", "TADPOLE", "BEE", "BAT", "HAPPY_GHAST", "SQUID", "GLOW_SQUID",
            "COD", "SALMON", "TROPICAL_FISH", "PUFFERFISH", "SULFUR_CUBE");

    /** Whether one sees it nod: not a chick (only the hen has a head of its own), a fish or a bee. */
    static boolean nods(String type, boolean baby) {
        return turnsHead(type, baby) && !type.equals("HOGLIN");
    }

    /** Whether one sees it shake its head while it stands still. */
    static boolean turnsHead(String type, boolean baby) {
        return !STIFF.contains(type) && !(baby && (type.equals("CHICKEN") || type.equals("AXOLOTL")));
    }

    // ---- how long ----------------------------------------------------------------------------------------------------

    /** The tick a dance of {@code seconds} is over that begins with the bar at {@code begins}: at the end of a bar. */
    static long until(long begins, int seconds) {
        // never less than one bar and the last one
        return begins + Math.max(2, Math.round(seconds * 20.0 / DanceFigure.BAR)) * DanceFigure.BAR;
    }

    /** The first bar of the music that begins at {@code from} or after it. */
    static long nextBar(long from) {
        return Math.ceilDiv(from, (long) DanceFigure.BAR) * DanceFigure.BAR;
    }

    /** The tick one that is asked to stop at {@code now} has bowed: its bow, which is a bar long, begins with the next beat. */
    static long bowed(long now) {
        return Math.ceilDiv(now, (long) DanceFigure.BEAT) * DanceFigure.BEAT + DanceFigure.BAR;
    }

    // ---- which way ---------------------------------------------------------------------------------------------------

    /** How fast it turns to whoever wanded it (degrees a tick). */
    static final double TO_HER = 12;

    /**
     * How far from the way it stands ({@code yaw}) it turns to have its front to somebody {@code dx, dz} away: a joke is
     * told to her face. Somebody right over it is on every side of it, so there it stays.
     */
    static double front(String type, float yaw, double dx, double dz) {
        if (Math.hypot(dx, dz) < 0.3) {
            return 0;
        }
        return turned(0, Math.toDegrees(Math.atan2(-dx, dz)) - yaw + nose(type), 180);
    }

    /** Where its face is: the game draws a nautilus shell first. */
    static double nose(String type) {
        return type.endsWith("NAUTILUS") ? 180 : 0;
    }

    /** Whether it turns after somebody who is {@code dx, dz} away now: not when they are right at it, nor when they left. */
    static boolean follows(double dx, double dz) {
        double far = Math.hypot(dx, dz);
        return far > 1.2 && far < 16;
    }

    /** How many ticks it needs to turn so far, before the first bar: none for a little. */
    static int turning(double degrees) {
        return Math.abs(degrees) < 20 ? 0 : (int) Math.ceil(Math.abs(degrees) / TO_HER) + 3;
    }

    // ---- its steps ---------------------------------------------------------------------------------------------------

    /**
     * How big its steps are, by how wide it is: a figure is written for one as wide as a cow. A small one steps wide for
     * its size: its legs only swing when it really gets about, and a chick that toddles is the whole fun of it.
     */
    static double stride(double width) {
        return Math.max(0.65, Math.min(1.3, 0.5 + 0.55 * width));
    }

    /** How strongly it hops: a big one a little higher, a small one a little lower, a little one with all its might. */
    static double spring(double height, boolean baby) {
        double f = Math.max(0.85, Math.min(1.15, Math.sqrt(Math.max(0.1, height))));
        return baby ? Math.max(0.95, f) : f;
    }

    /** The most it turns in a tick (degrees). */
    static final double MOST_TURN = 40;

    /**
     * How far it is turned now, one tick after it was turned {@code from} and with the dance at {@code to}: the short
     * way round, never faster than {@link #MOST_TURN}. One that joins in the middle of a spin catches up smoothly.
     */
    static double turned(double from, double to) {
        return turned(from, to, MOST_TURN);
    }

    /** The same, never faster than {@code most} degrees. */
    static double turned(double from, double to, double most) {
        double d = (to - from) % 360;
        if (d > 180) {
            d -= 360;
        } else if (d < -180) {
            d += 360;
        }
        return (from + Math.max(-most, Math.min(most, d))) % 360;
    }

    // ---- over early --------------------------------------------------------------------------------------------------

    /**
     * How much air (ticks) is enough to dance under water for one that breathes: ten seconds, or two thirds for one that
     * never has more than that. Below it it is let go and swims up for some, long before it needs to.
     */
    static int enoughAir(int most) {
        return Math.min(200, most * 2 / 3);
    }

    /**
     * Whether something that burns or pricks (lava, fire, a berry bush) has come nearer than it was when the dance began:
     * then it needs its own mind to get away. One that stood beside it all along dances on, without a step or a hop.
     *
     * @param reach  something is now where its steps go
     * @param touch  something is now right at its side
     * @param did    how it was when it began, the same two
     */
    static boolean dangerCame(boolean reach, boolean touch, boolean didReach, boolean didTouch) {
        return touch && !didTouch || reach && !didReach;
    }

    /** With its lead stretched this far (blocks) it stops and goes along. */
    static final double LEAD = 5;

    /** Whether something took it away from its spot (a piston, a flood, the ground gone from under it). */
    static boolean carriedOff(double side, double up) {
        return side > 1.2 || up < -0.8 || up > 2.5;
    }

    /** Whether one {@code far} from its spot is put back on it: a last hair, never a jump, never through the air. */
    static boolean backHome(double far, boolean standing) {
        return standing && far > 1.0e-4 && far <= 0.8;
    }

    /**
     * How far up (or down) from {@code y} a bat {@code tall} high hangs when it sleeps: the game puts it right under the
     * top of a block, so it flies there first. The nearer one, or with {@code other} the one on the other side.
     */
    static double hang(double y, double tall, boolean other) {
        double up = Math.ceil(y + tall - 1.0e-6) - tall - y;
        return up <= 0.5 != other ? up : up - 1;
    }

    // ---- after it ----------------------------------------------------------------------------------------------------

    /** How long a shy one stands there after its bow before it is off (ticks). */
    static final int REST = 80;

    /**
     * Whether one of these takes to its heels as soon as somebody is near it: after its bow it stays a moment longer, or
     * she would think that she had frightened her dancer.
     */
    static boolean shy(String type, boolean tame) {
        return !tame && Set.of("FOX", "CAT", "OCELOT", "RABBIT").contains(type);
    }

    // ---- her click ---------------------------------------------------------------------------------------------------

    /**
     * Whether a click on an animal that has a use of its own (she would get on her horse, her dog would sit down, the
     * lead would come off) is the Dance spell's instead: with Dance on her wand every animal dances, hers too.
     *
     * @param what     what she clicked on
     * @param dancing  Dance is the spell on her wand
     * @param may      it is an animal she may have dance
     * @param sneaking she is sneaking: then the animal's own use happens after all
     */
    static boolean takesClick(WandTaps.Clicked what, boolean dancing, boolean may, boolean sneaking) {
        return dancing && may && !sneaking && switch (what) {
            case RIDE, PET, LEASHED -> true;
            default -> false;
        };
    }
}
