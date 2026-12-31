package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Step;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.dierks.homecraft.wand.DanceFigure.back;
import static com.dierks.homecraft.wand.DanceFigure.backOff;
import static com.dierks.homecraft.wand.DanceFigure.bob;
import static com.dierks.homecraft.wand.DanceFigure.bow;
import static com.dierks.homecraft.wand.DanceFigure.breathe;
import static com.dierks.homecraft.wand.DanceFigure.eight;
import static com.dierks.homecraft.wand.DanceFigure.facing;
import static com.dierks.homecraft.wand.DanceFigure.flit;
import static com.dierks.homecraft.wand.DanceFigure.hops;
import static com.dierks.homecraft.wand.DanceFigure.hopsAt;
import static com.dierks.homecraft.wand.DanceFigure.nod;
import static com.dierks.homecraft.wand.DanceFigure.peck;
import static com.dierks.homecraft.wand.DanceFigure.pump;
import static com.dierks.homecraft.wand.DanceFigure.ring;
import static com.dierks.homecraft.wand.DanceFigure.shake;
import static com.dierks.homecraft.wand.DanceFigure.slide;
import static com.dierks.homecraft.wand.DanceFigure.spin;
import static com.dierks.homecraft.wand.DanceFigure.spiral;
import static com.dierks.homecraft.wand.DanceFigure.square;
import static com.dierks.homecraft.wand.DanceFigure.still;
import static com.dierks.homecraft.wand.DanceFigure.turn;
import static com.dierks.homecraft.wand.DanceFigure.waddle;

/**
 * The dances: every kind of animal has its own (the owner's daughter "thinks they're all absolutely adorable", so none
 * is left out and none is an afterthought). Here are the eight bars of {@link DanceFigure}s each began with;
 * {@link DanceMoves} has the rest of its box of moves, and every dance is drawn anew from it ({@link DanceMix}). The
 * last bar an animal dances is always a turn and a bow ({@link #finale}). Pure: the kinds go by their
 * {@code EntityType} name. An animal the game gets one day that isn't here dances {@link #GENERAL}.
 */
final class Dance {

    /** How many bars are written here for a kind. */
    static final int BARS = 8;

    /** How an animal gets about, and so how it is held up while it dances. */
    enum Body {
        /** On its feet: it hops off the ground and comes down again by itself. */
        FEET,
        /** In the air. */
        WINGS,
        /** In the water. */
        FINS
    }

    private static final Map<String, Dance> ALL = new LinkedHashMap<>();
    /** The little ones that dance a bar or two otherwise. */
    private static final Map<String, Dance> LITTLE = new HashMap<>();

    private final String kind;
    private final String title;
    private final Body body;
    private final float voice;
    private final List<Step> steps;
    private final List<Step> last;

    private Dance(String kind, String title, Body body, double voice, DanceFigure finale, DanceFigure... bars) {
        if (bars.length != BARS) {
            throw new IllegalStateException(kind + " has " + bars.length + " bars");
        }
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.voice = (float) voice;
        List<Step> all = new ArrayList<>(BARS * DanceFigure.BAR);
        for (DanceFigure bar : bars) {
            for (int t = 0; t < DanceFigure.BAR; t++) {
                all.add(bar.at(t));
            }
        }
        this.steps = List.copyOf(all);
        List<Step> end = new ArrayList<>(DanceFigure.BAR);
        for (int t = 0; t < DanceFigure.BAR; t++) {
            end.add(finale.at(t));
        }
        this.last = List.copyOf(end);
    }

    // ---- the last bar ------------------------------------------------------------------------------------------------

    private static final DanceFigure FEET_LAST = spin(1).then(bow(45));
    private static final DanceFigure SLOW_LAST = bow(40);
    /** For those that have no head to bow with: a wiggle and a hop. */
    private static final DanceFigure FEET_WIGGLE = spin(1).then(waddle(28, 0.08, 1)).and(hopsAt(0.22, 23));
    private static final DanceFigure WINGS_WIGGLE = spin(1).and(bob(0.35, 1))
            .then(waddle(26, 0.08, 1).and(bob(0.25, 2)));
    private static final DanceFigure WINGS_LAST = spin(1).and(bob(0.35, 1)).then(bow(35));
    private static final DanceFigure FINS_LAST = spin(1).and(bob(-0.2, 1)).then(waddle(26, 0.08, 1).and(bob(0.25, 2)));
    /** A squid turns the way it goes: up, and up. */
    private static final DanceFigure SQUID_LAST = pump(0.45, 2);

    private static void feet(String kind, String title, double voice, DanceFigure... bars) {
        ALL.put(kind, new Dance(kind, title, Body.FEET, voice, DanceRules.nods(kind, false) ? FEET_LAST
                : FEET_WIGGLE, bars));
    }

    private static void slow(String kind, String title, double voice, DanceFigure... bars) {
        ALL.put(kind, new Dance(kind, title, Body.FEET, voice, SLOW_LAST, bars));
    }

    private static void wings(String kind, String title, double voice, DanceFigure... bars) {
        ALL.put(kind, new Dance(kind, title, Body.WINGS, voice, DanceRules.nods(kind, false) ? WINGS_LAST
                : WINGS_WIGGLE, bars));
    }

    private static void fins(String kind, String title, double voice, DanceFigure... bars) {
        ALL.put(kind, new Dance(kind, title, Body.FINS, voice, kind.endsWith("SQUID") ? SQUID_LAST
                : FINS_LAST, bars));
    }

    /**
     * The little ones of {@code kind} do something else in some bars ({@code at} from 1): what the grown one does there
     * can't be seen on them.
     */
    private static void little(String kind, Map<Integer, DanceFigure> at) {
        Dance big = ALL.get(kind);
        DanceFigure[] bars = new DanceFigure[BARS];
        for (int i = 0; i < BARS; i++) {
            long from = (long) i * DanceFigure.BAR;
            bars[i] = at.getOrDefault(i + 1, t -> big.step(from + t));
        }
        LITTLE.put(kind, new Dance(kind, big.title, big.body, big.voice, DanceRules.nods(kind, true) ? FEET_LAST
                : FEET_WIGGLE, bars));
    }

    static {
        // ---- the farm ------------------------------------------------------------------------------------------------
        feet("CHICKEN", "the Chick Waddle: a funny walk, little spins, pecking, and a flutter off the ground", 1.3,
                waddle(32, 0.14, 1).and(nod(12, 1)),
                spin(1),
                waddle(26, 0.09, 2),
                nod(55, 1).and(hopsAt(0.18, 30)),
                ring(1, 0.22).and(waddle(14, 0.04, 2)),
                hops(0.26, 10).and(waddle(24, 0.09, 1)),
                spin(2),
                square().and(hops(0.24, 10)));
        feet("COW", "the Moo Sway: a big slow sway, a bow, and two heavy hops", 1.0,
                slide(0.3).and(nod(32, 1)),
                waddle(20, 0.2, 1),
                bow(45),
                hops(0.2, 20).and(waddle(16, 0.12, 1)),
                spin(1),
                shake(38, 1),
                waddle(20, 0.22, 1).and(nod(15, 1)),
                back(0.2).and(hopsAt(0.22, 20)));
        feet("MOOSHROOM", "the Mushroom Bounce: springy like a mushroom, bouncing round in a square", 1.15,
                waddle(24, 0.16, 1).and(hops(0.18, 20)),
                square().and(hops(0.22, 20)),
                hops(0.24, 10),
                bow(-30).then(bow(45)),
                ring(-1, 0.22),
                peck(0.12).and(nod(24, 1)),
                hops(0.24, 10).and(turn(0, 360)),
                slide(0.3).and(hops(0.22, 10)));
        feet("PIG", "the Piggy Wiggle: a fast wiggle of the behind, and snuffling to the beat", 1.2,
                waddle(18, 0.08, 2),
                peck(0.1).and(nod(38, 1)),
                waddle(22, 0.09, 2).and(nod(16, 1)),
                spin(-1),
                hopsAt(0.22, 0, 10, 20).and(bow(20)),
                ring(1, 0.24).and(nod(25, 1)),
                waddle(24, 0.1, 1).then(spin(1)),
                hops(0.24, 20).and(shake(30, 1)));
        feet("SHEEP", "the Nibble Hop: a bite of grass, then a bounce with all that wool", 1.15,
                still().with(Act.GRAZE),
                hops(0.24, 10),
                waddle(20, 0.14, 1),
                shake(40, 2),
                spin(1).and(hopsAt(0.22, 20)),
                still().with(Act.GRAZE),
                square().and(hops(0.22, 10)),
                waddle(18, 0.09, 2).and(nod(20, 1)));
        feet("GOAT", "the Billy Bounce: head down, back up, and hop, hop, hop", 1.1,
                back(0.24).with(Act.HEAD_DOWN, 0, 2.5),
                hopsAt(0.3, 0, 10).and(waddle(14, 0.09, 1)),
                back(-0.24).with(Act.HEAD_DOWN, 1, 3),
                hops(0.28, 10).and(square()),
                nod(25, 1).with(Act.HEAD_DOWN, 0, 1).and(shake(14, 2)),
                spin(-1).and(hopsAt(0.26, 10, 30)),
                waddle(20, 0.14, 1),
                hopsAt(0.3, 0, 20).with(Act.HEAD_DOWN, 2.5, 3.5));
        feet("RABBIT", "the Happy Binky: high twisting jumps, as real rabbits do when they are glad", 1.3,
                hops(0.22, 10),
                square().and(hops(0.3, 10)),
                waddle(16, 0.06, 2).and(nod(24, 1)),
                hopsAt(0.3, 0, 20).and(turn(0, 360)),
                ring(1, 0.26).and(hops(0.18, 8)),
                shake(35, 2),
                hops(0.3, 20).and(waddle(45, 0.11, 1)),
                ring(-1, 0.26).and(hops(0.18, 8)));
        // ---- pets ----------------------------------------------------------------------------------------------------
        feet("WOLF", "the Tail Chaser: round after the tail, a tilted head, and sitting up to beg", 1.2,
                ring(2, 0.14),
                shake(14, 1).with(Act.TILT, 0, 1.6).with(Act.TILT, 2, 3.6),
                hops(0.24, 10).and(waddle(18, 0.09, 1)),
                still().with(Act.SIT).and(nod(-25, 1)),
                ring(-2, 0.14),
                bow(-40),
                waddle(24, 0.09, 2).with(Act.TILT, 2, 4),
                still().with(Act.SHAKE_DRY));
        feet("CAT", "the Cat Nap Tango: it sits, it sways, it flops down purring, and up it springs", 1.15,
                waddle(16, 0.14, 1).with(Act.SNEAK),
                still().with(Act.SIT).and(shake(35, 1)),
                spin(1),
                still().with(Act.LIE, 0, 3.5),
                hopsAt(0.3, 0).and(waddle(14, 0.06, 2)),
                shake(26, 1).with(Act.HEAD_UP, 0, 3.5),
                ring(2, 0.12),
                slide(0.3).with(Act.SNEAK, 0, 2).and(hopsAt(0.26, 25)));
        feet("OCELOT", "the Jungle Sneak: low to the ground, slowly, slowly, and hop!", 1.2,
                waddle(14, 0.2, 1).with(Act.SNEAK),
                hopsAt(0.3, 5, 25).and(turn(0, 180)),
                turn(180, 360).with(Act.SNEAK),
                waddle(24, 0.13, 1).with(Act.SNEAK, 0, 2),
                back(0.22).with(Act.SNEAK, 0, 2.5),
                ring(-1, 0.24),
                shake(30, 1).with(Act.SNEAK),
                hops(0.28, 20).and(spin(-1)));
        feet("PARROT", "the Party Bird: a bobbing head, a hop from foot to foot, and wings out", 1.3,
                waddle(12, 0.05, 2).and(nod(40, 1)),
                waddle(28, 0.13, 1).and(hops(0.16, 10)),
                nod(-30, 1).and(shake(20, 1)),
                hops(0.3, 20).and(square()),
                nod(-34, 1).and(waddle(22, 0.08, 2)),
                spin(2),
                slide(0.3).and(nod(30, 1)).and(hopsAt(0.18, 9, 29)),
                hops(0.28, 10).and(shake(24, 1)));
        // ---- horses and those one rides ------------------------------------------------------------------------------
        feet("HORSE", "the Grand Prance: up on the hind legs, proud little steps in a ring, and a bow", 1.05,
                ring(1, 0.26).and(nod(16, 1)),
                nod(16, 1).with(Act.REAR, 0, 2.5),
                waddle(12, 0.12, 2),
                bow(30).with(Act.GRAZE, 0.5, 3),
                ring(-1, 0.26).and(nod(16, 1)),
                shake(26, 2).with(Act.BRAY, 1, 2),
                waddle(14, 0.1, 2).with(Act.REAR, 0, 1.5),
                hops(0.22, 20).and(turn(0, 360)));
        feet("DONKEY", "the Hee-Haw Hop: nose up to sing, then a kick from side to side", 1.1,
                nod(-35, 1).with(Act.BRAY).and(waddle(18, 0.12, 1)),
                hops(0.24, 20).and(waddle(24, 0.14, 1)),
                back(0.22).and(nod(20, 1)),
                nod(-35, 1).with(Act.BRAY).and(shake(20, 1)).and(hops(0.2, 20)),
                spin(1),
                waddle(26, 0.14, 1).and(hopsAt(0.22, 5, 25)),
                waddle(18, 0.09, 2).with(Act.GRAZE, 0, 2.5),
                hops(0.24, 10).and(slide(0.12)));
        feet("MULE", "the Stubborn Shuffle: two steps back, no, no, no, and then it can't help it", 1.0,
                backOff(0.34).and(shake(20, 1)),
                shake(42, 1).with(Act.BRAY, 1, 2).with(Act.BRAY, 3, 4),
                waddle(22, 0.14, 1).and(hopsAt(0.22, 20)),
                shake(38, 2).and(hopsAt(0.24, 25)),
                waddle(12, 0.08, 2).with(Act.REAR, 0, 2),
                hops(0.24, 10).and(waddle(20, 0.13, 1)),
                spin(-1).and(hops(0.2, 20)),
                waddle(18, 0.11, 2).and(nod(-20, 1)));
        feet("SKELETON_HORSE", "the Rattle Trot: a quick rattle of all its bones, to and fro, like a xylophone", 1.5,
                waddle(26, 0.1, 2),
                ring(1, 0.24).and(waddle(14, 0.04, 2)),
                nod(30, 1).and(hops(0.16, 10)),
                waddle(12, 0.08, 2).with(Act.REAR, 0, 2),
                waddle(24, 0.1, 2).and(nod(-20, 1)),
                square().and(hops(0.18, 20)),
                back(0.3).and(shake(24, 2)).with(Act.BRAY),
                spin(1).then(waddle(26, 0.1, 1)));
        feet("ZOMBIE_HORSE", "the Wobbly Waltz: one, two, three, oops, always a little late", 1.6,
                waddle(26, 0.22, 1).and(nod(28, 1)),
                turn(0, 180),
                bow(40).and(facing(180)),
                turn(180, 360).and(nod(20, 1)),
                slide(0.24).and(shake(18, 1)),
                hopsAt(0.22, 7, 27).and(waddle(14, 0.12, 1)),
                waddle(12, 0.1, 1).with(Act.REAR, 1, 2.5),
                waddle(30, 0.22, 1));
        slow("CAMEL", "the Desert Curtsy: down on its knees like a lady, up again, and a long-legged sway", 1.1,
                waddle(18, 0.24, 1).and(nod(14, 1)),
                still().with(Act.SIT).and(shake(18, 1)),
                still().with(Act.SIT).and(nod(-20, 1)),
                still(),
                waddle(20, 0.26, 1).and(nod(24, 1)),
                ring(1, 0.24),
                slide(0.3).and(nod(-20, 1)),
                turn(0, 360).and(nod(16, 1)));
        slow("CAMEL_HUSK", "the Sand Shuffle: back through the sand with a nod for every step", 1.5,
                back(0.26).and(nod(22, 1)),
                waddle(22, 0.22, 1),
                back(0.3).and(shake(26, 1)),
                still().with(Act.SIT).and(nod(18, 1)),
                still().with(Act.SIT, 0, 1),
                nod(-18, 1),
                back(-0.24).and(waddle(12, 0.06, 2)),
                spin(1));
        feet("LLAMA", "the Long Neck Groove: that neck goes up, down and round, the feet hardly move", 1.1,
                nod(40, 1),
                shake(50, 1),
                waddle(16, 0.14, 1).and(nod(-28, 1)),
                hops(0.22, 20).and(shake(26, 1)),
                shake(36, 1).and(nod(36, 1)),
                spin(1),
                shake(50, 2).and(nod(15, 1)),
                slide(0.3).and(nod(-30, 1)));
        feet("TRADER_LLAMA", "the Caravan Step: side to side in its fine blanket, showing off", 1.2,
                slide(0.3).and(hops(0.18, 10)),
                turn(0, 90).and(nod(24, 1)),
                turn(90, 180).and(nod(24, 1)),
                turn(180, 270).and(nod(24, 1)),
                turn(270, 360).and(nod(24, 1)),
                waddle(24, 0.18, 1).and(nod(-20, 1)),
                hops(0.24, 10).and(nod(18, 1)),
                bow(-35).then(bow(40)));
        // ---- the woods, the snow and the wild ------------------------------------------------------------------------
        feet("FOX", "the Foxy Pounce: crouch, wiggle, wiggle, and leap", 1.2,
                waddle(12, 0.06, 2).with(Act.SNEAK),
                hopsAt(0.3, 0).with(Act.POUNCE, 0, 1).and(shake(20, 1)),
                ring(1, 0.2),
                shake(12, 1).with(Act.TILT, 0, 1.6).with(Act.TILT, 2, 3.6),
                still().with(Act.SIT).and(nod(-20, 1)),
                waddle(14, 0.06, 2).with(Act.SNEAK, 0, 3),
                hops(0.3, 20).with(Act.POUNCE),
                spin(2));
        feet("PANDA", "the Roly-Poly: a roll, a sit, a sneeze that surprises itself, and feet in the air", 1.0,
                waddle(20, 0.18, 1),
                hopsAt(0.2, 1, 8, 16, 24).with(Act.ROLL, 0, 3.5),
                still().with(Act.SIT).and(shake(30, 1)),
                hopsAt(0.26, 23).with(Act.SNEEZE, 0, 2.2),
                spin(1),
                still().with(Act.ON_BACK, 0, 3.5),
                hopsAt(0.2, 1, 8, 16, 24).with(Act.ROLL, 0, 3.5),
                waddle(24, 0.18, 1).and(nod(18, 1)));
        feet("POLAR_BEAR", "the Big Bear Hug: up on two legs to sway, down with a bump", 1.3,
                waddle(18, 0.18, 1),
                waddle(20, 0.14, 1).with(Act.REAR, 0, 3.5),
                bow(40),
                slide(0.3).and(shake(20, 1)).with(Act.REAR, 0.5, 3.5),
                spin(1),
                hopsAt(0.22, 0, 20).and(nod(18, 1)),
                ring(1, 0.1).with(Act.REAR, 0, 3.5),
                shake(34, 1));
        feet("ARMADILLO", "the Bouncing Ball: it curls up, bounces like a ball, and peeks out again", 1.2,
                waddle(26, 0.13, 1),
                hopsAt(0.24, 15, 25).with(Act.BALL),
                hops(0.26, 10).with(Act.BALL),
                hopsAt(0.2, 33),
                nod(30, 1).and(waddle(14, 0.06, 2)),
                ring(1, 0.22),
                shake(28, 1).and(hopsAt(0.2, 20)),
                spin(2));
        feet("SNIFFER", "the Sniffle Shuffle: a long happy sniff, a big slow turn, a wag of joy", 1.1,
                waddle(20, 0.26, 1).and(nod(18, 1)),
                still().with(Act.SCENT),
                turn(0, 180).and(nod(20, 1)),
                turn(180, 360).and(hopsAt(0.24, 10, 30)),
                waddle(18, 0.14, 1).with(Act.HAPPY),
                slide(0.27).and(hops(0.24, 20)).and(nod(22, 1)),
                still().with(Act.SNIFF),
                waddle(22, 0.26, 1).and(hopsAt(0.24, 20)));
        feet("HOGLIN", "the Stompy Hog: stomp, stomp, turn about, shake those bristles", 1.6,
                hops(0.18, 10),
                shake(34, 2),
                turn(0, 180).and(hops(0.18, 20)),
                turn(180, 360).and(hops(0.18, 20)),
                peck(0.22).and(hopsAt(0.18, 25)),
                waddle(24, 0.22, 1).and(hopsAt(0.2, 0, 20)),
                back(0.3).and(shake(28, 2)),
                spin(1).then(hops(0.18, 20)));
        feet("STRIDER", "the Lava Wobble: long legs, a big wobble and a dizzy turn", 1.2,
                waddle(34, 0.24, 1),
                peck(0.12).and(shake(24, 1)),
                ring(1, 0.28),
                hops(0.26, 20).and(waddle(24, 0.18, 1)),
                waddle(20, 0.15, 2),
                ring(-1, 0.28),
                turn(0, 360).and(breathe(0.05)),
                slide(0.26).and(hopsAt(0.24, 10, 30)));
        // ---- the pond, the beach and the sea -------------------------------------------------------------------------
        slow("TURTLE", "the Slow, Slow Waltz: one whole turn in eight seconds, and very proud of it", 1.1,
                bow(-25),
                turn(0, 90).and(nod(10, 1)),
                turn(90, 180).and(nod(10, 1)),
                turn(180, 270).and(nod(10, 1)),
                turn(270, 360).and(nod(10, 1)),
                waddle(14, 0.18, 1),
                shake(20, 1).then(bow(-25)),
                slide(0.26).and(nod(-18, 1)));
        feet("FROG", "the Croak and Leap: cheeks out, croak, croak, a great leap, and out comes the tongue", 1.1,
                waddle(16, 0.08, 1).and(hopsAt(0.16, 13, 29)).with(Act.CROAK, 0, 1.4).with(Act.CROAK, 1.6, 3),
                hopsAt(0.3, 0, 20).with(Act.LEAP, 0, 0.9).with(Act.LEAP, 2, 2.9).and(waddle(20, 0.08, 1)),
                hopsAt(0.3, 0, 20).with(Act.LEAP, 0, 0.9).with(Act.LEAP, 2, 2.9).and(turn(0, 360)),
                waddle(18, 0.06, 2).with(Act.TONGUE, 0, 1.5).and(hopsAt(0.22, 25)),
                waddle(28, 0.13, 1),
                square().and(hopsAt(0.16, 13, 29)).with(Act.CROAK, 0, 1.4).with(Act.CROAK, 1.6, 3),
                hops(0.3, 10).with(Act.LEAP).and(square()),
                peck(0.12).with(Act.TONGUE, 1, 2.5));
        feet("AXOLOTL", "the Oopsy Daisy: a wiggle, a swoon on its back, and it was only joking", 1.3,
                waddle(26, 0.09, 2),
                still().with(Act.PLAY_DEAD, 0, 3),
                hopsAt(0.22, 0).and(spin(1)),
                bow(-30).and(bob(0.25, 1)),
                waddle(34, 0.14, 1).and(bob(0.15, 2)),
                ring(1, 0.24),
                still().with(Act.PLAY_DEAD, 0, 2),
                spin(-2));
        fins("SQUID", "the Eight-Arm Pulse: up like an umbrella opening, and once head over heels", 1.2,
                pump(0.5, 1),
                pump(0.35, 2),
                pump(0.5, 2),
                bob(0.6, 1),
                pump(0.35, 2),
                pump(0.55, 1),
                pump(0.3, 2).and(breathe(0.05)),
                pump(0.45, 2));
        fins("GLOW_SQUID", "the Night-Light Ribbon: lying in the water, round and round after its own light", 1.4,
                spiral(1, 0.32, 0.12),
                spiral(1, 0.32, -0.12),
                eight(0.32),
                ring(2, 0.26),
                spiral(-1, 0.32, 0.12),
                ring(-2, 0.26),
                eight(-0.32),
                spiral(1, 0.32, 0.2));
        fins("COD", "the Cod Shimmy: a plain fish with a very quick wiggle, and then it swims backwards", 1.3,
                waddle(26, 0.1, 2),
                ring(1, 0.26),
                bob(0.4, 2).and(waddle(14, 0.03, 2)),
                waddle(24, 0.09, 2).and(bob(0.2, 1)),
                back(0.32),
                spin(1).and(bob(0.3, 1)),
                waddle(30, 0.1, 2).and(bob(0.3, 1)),
                slide(0.3).and(bob(-0.25, 2)));
        fins("SALMON", "the Upstream Leap: up, up, up, and a dive back down", 1.2,
                bob(0.55, 1),
                back(-0.26),
                bob(0.55, 2),
                waddle(26, 0.14, 1),
                turn(0, 180).and(bob(0.4, 1)),
                turn(180, 360).and(bob(-0.3, 1)),
                bob(0.5, 2).and(waddle(12, 0.06, 2)),
                ring(1, 0.24));
        fins("TROPICAL_FISH", "the Coral Conga: darting left, darting right, colours everywhere", 1.4,
                flit(0.26),
                square().and(bob(0.3, 1)),
                waddle(40, 0.14, 1),
                spin(2).and(bob(0.2, 1)),
                flit(-0.26).and(bob(0.25, 2)),
                eight(0.24),
                bob(-0.35, 2).and(waddle(20, 0.08, 2)),
                ring(2, 0.16));
        fins("PUFFERFISH", "the Balloon Beat: puff, and small, and puff, and small", 1.3,
                bob(0.2, 2).with(Act.PUFF, 0, 1).with(Act.PUFF, 2, 3),
                spin(1),
                bob(0.25, 2).with(Act.PUFF),
                waddle(26, 0.09, 1),
                ring(1, 0.2).with(Act.PUFF, 0, 4),
                back(0.26).and(waddle(18, 0.05, 2)),
                spin(-1).with(Act.PUFF),
                bob(-0.25, 1).and(waddle(20, 0.08, 2)));
        fins("TADPOLE", "the Tiddler Twist: round and round after its own tiny tail, and pop, pop, pop", 1.6,
                waddle(38, 0.08, 2),
                ring(2, 0.18),
                hops(0.3, 10).and(waddle(26, 0.05, 2)),
                spin(2),
                spin(-2).and(bob(0.3, 1)),
                eight(0.2),
                ring(-2, 0.2).and(bob(0.3, 2)),
                hops(0.3, 20).and(spin(1)));
        fins("DOLPHIN", "the Splash Twirl: a nod, a laugh, a dive and a corkscrew", 1.2,
                nod(-35, 1),
                spiral(1, 0.26, 0.4),
                bow(45).and(bob(-0.4, 1)),
                bow(-50).and(bob(0.5, 1)),
                spin(2),
                waddle(26, 0.18, 1),
                nod(-35, 1).and(back(0.3)),
                spiral(-1, 0.26, 0.4).and(nod(20, 1)));
        fins("NAUTILUS", "the Shell Jig: puffs backward, bobs forward, round about its shell", 1.2,
                peck(-0.16).and(bob(0.2, 1)),
                back(-0.3).and(bob(0.3, 2)),
                spin(1),
                bob(0.4, 2).and(nod(-16, 1)),
                waddle(24, 0.18, 1),
                ring(1, 0.26).and(bob(0.25, 2)),
                shake(18, 1).and(bob(-0.25, 1)),
                spin(-1).and(bob(0.35, 1)));
        fins("ZOMBIE_NAUTILUS", "the Seaweed Swirl: a sleepy sway, as weed does in the tide", 1.6,
                slide(0.32).and(shake(30, 1)),
                bob(-0.5, 1).and(nod(28, 1)),
                turn(0, 180).and(bob(-0.25, 1)),
                turn(180, 360).and(bob(0.25, 1)),
                spiral(-1, 0.3, -0.4),
                waddle(36, 0.3, 1),
                back(0.32).and(nod(24, 1)),
                slide(0.32).and(bob(-0.3, 2)));
        // ---- in the air ----------------------------------------------------------------------------------------------
        wings("BEE", "the Waggle Dance: an eight in the air, as real bees tell where the flowers are", 1.3,
                eight(0.26),
                waddle(24, 0.08, 2).and(bob(0.3, 1)),
                eight(0.26).and(bob(0.2, 2)),
                bob(0.45, 1).with(Act.BARREL, 1, 3),
                ring(1, 0.24).and(bob(0.3, 2)),
                eight(-0.26),
                spin(2).and(bob(0.4, 1)),
                waddle(30, 0.08, 2).with(Act.BARREL, 2, 4));
        wings("BAT", "the Midnight Flutter: loops, dips and a somersault nearly", 1.4,
                bob(-0.35, 2),
                ring(1, 0.26).and(bob(-0.3, 2)),
                waddle(34, 0.14, 1).and(bob(-0.25, 2)),
                spin(2).and(bob(-0.3, 1)),
                eight(0.26).and(bob(-0.3, 1)),
                slide(0.26).and(bob(-0.35, 2)),
                ring(-2, 0.18).and(bob(-0.25, 1)),
                square().and(bob(-0.25, 2)));
        wings("ALLAY", "the Fairy Reel: arms up, the dance it does by a jukebox, round on tiptoe", 1.2,
                bob(0.25, 2).with(Act.FAIRY),
                ring(1, 0.22).with(Act.FAIRY),
                waddle(26, 0.11, 1).and(bob(0.2, 2)).with(Act.FAIRY),
                spin(1).and(bob(0.4, 1)),
                bob(0.25, 2).and(nod(16, 1)).with(Act.FAIRY),
                ring(-1, 0.22).with(Act.FAIRY),
                bow(35),
                spin(2).and(bob(0.45, 1)));
        wings("HAPPY_GHAST", "the Cloud Lullaby: a great soft bob and a turn as slow as a cloud", 1.3,
                bob(0.5, 1),
                turn(0, 90).and(bob(0.3, 1)),
                turn(90, 180).and(bob(0.3, 1)),
                turn(180, 270).and(bob(0.3, 1)),
                turn(270, 360).and(bob(0.3, 1)),
                waddle(10, 0.22, 1).and(bob(0.2, 2)),
                peck(0.12).and(bob(0.5, 1)),
                slide(0.3).and(bob(0.25, 2)));
        // ---- and one that is no animal in any book -------------------------------------------------------------------
        feet("SULFUR_CUBE", "the Jelly Boing: squash, stretch and boing, on every beat", 1.2,
                hops(0.26, 10),
                waddle(20, 0.08, 1).and(breathe(0.06)).and(hops(0.16, 10)),
                hops(0.24, 10).and(square()),
                waddle(20, 0.12, 2),
                hops(0.3, 20).and(breathe(0.05)).and(waddle(18, 0.1, 1)),
                spin(2),
                hopsAt(0.3, 0, 20).and(turn(0, 360)),
                slide(0.2).and(hops(0.2, 10)));
        // ---- the little ones: a chick has no neck to peck with, and a cub can't sit up yet ---------------------------
        little("CHICKEN", Map.of(
                4, peck(0.17).and(waddle(16, 0.03, 2)).and(hopsAt(0.18, 30))));
        little("AXOLOTL", Map.of(
                4, waddle(24, 0.1, 2).and(hops(0.16, 20)).and(bob(0.2, 1))));
        little("PANDA", Map.of(
                3, waddle(30, 0.09, 2).and(hopsAt(0.2, 20))));
        little("POLAR_BEAR", Map.of(
                4, slide(0.3).and(hops(0.2, 10))));
    }

    /** For an animal nobody has thought of yet: a bit of everything every animal can do. */
    static final Dance GENERAL = new Dance("", "the Happy Hello: a sway, a hop, a turn and a nod", Body.FEET, 1.2,
            spin(1).then(bow(45).and(waddle(16, 0.08, 1))),
            waddle(22, 0.14, 1),
            peck(0.12).and(nod(22, 1)),
            hops(0.22, 20).and(bob(0.2, 2)).and(waddle(14, 0.1, 1)),
            spin(1),
            slide(0.3).and(hopsAt(0.2, 0, 20)),
            waddle(30, 0.08, 2).and(bob(0.15, 1)),
            ring(1, 0.22),
            peck(-0.14).and(hopsAt(0.22, 5, 25)));

    /** The dance of a kind of animal ({@code EntityType} name): its own, or {@link #GENERAL}. */
    static Dance of(String kind) {
        Dance own = kind == null ? null : ALL.get(kind);
        return own == null ? GENERAL : own;
    }

    /** The dance of a grown one or a little one of that kind. */
    static Dance of(String kind, boolean baby) {
        Dance little = baby && kind != null ? LITTLE.get(kind) : null;
        return little == null ? of(kind) : little;
    }

    /** Every kind's own dance. */
    static Collection<Dance> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    /** The kind it is made for. */
    String kind() {
        return kind;
    }

    /** What it is called, and what it looks like, for a grown-up. */
    String title() {
        return title;
    }

    Body body() {
        return body;
    }

    /** How high its own call is sung (1: as it always sounds). */
    float voice() {
        return voice;
    }

    /** What to do in tick {@code t} of its eight bars, one after another (round and round). */
    Step step(long t) {
        return steps.get((int) Math.floorMod(t, (long) steps.size()));
    }

    /** One of its eight bars (1 to 8). */
    DanceFigure bar(int one) {
        return t -> step((one - 1L) * DanceFigure.BAR + t);
    }

    /** What to do in tick {@code t} of the last bar. */
    Step finale(int t) {
        return last.get(Math.max(0, Math.min(DanceFigure.BAR - 1, t)));
    }
}
