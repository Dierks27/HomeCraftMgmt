package com.dierks.homecraft.wand;

import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Show;
import com.dierks.homecraft.wand.DancePhrase.Part;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.dierks.homecraft.wand.DanceFigure.back;
import static com.dierks.homecraft.wand.DanceFigure.backOff;
import static com.dierks.homecraft.wand.DanceFigure.behind;
import static com.dierks.homecraft.wand.DanceFigure.bob;
import static com.dierks.homecraft.wand.DanceFigure.bow;
import static com.dierks.homecraft.wand.DanceFigure.boxStep;
import static com.dierks.homecraft.wand.DanceFigure.breathe;
import static com.dierks.homecraft.wand.DanceFigure.chacha;
import static com.dierks.homecraft.wand.DanceFigure.clover;
import static com.dierks.homecraft.wand.DanceFigure.creep;
import static com.dierks.homecraft.wand.DanceFigure.dart;
import static com.dierks.homecraft.wand.DanceFigure.dizzy;
import static com.dierks.homecraft.wand.DanceFigure.doubleTake;
import static com.dierks.homecraft.wand.DanceFigure.eight;
import static com.dierks.homecraft.wand.DanceFigure.headRoll;
import static com.dierks.homecraft.wand.DanceFigure.hopForward;
import static com.dierks.homecraft.wand.DanceFigure.hopSide;
import static com.dierks.homecraft.wand.DanceFigure.hops;
import static com.dierks.homecraft.wand.DanceFigure.hopsAt;
import static com.dierks.homecraft.wand.DanceFigure.loop;
import static com.dierks.homecraft.wand.DanceFigure.look;
import static com.dierks.homecraft.wand.DanceFigure.moonwalk;
import static com.dierks.homecraft.wand.DanceFigure.moves;
import static com.dierks.homecraft.wand.DanceFigure.nod;
import static com.dierks.homecraft.wand.DanceFigure.peck;
import static com.dierks.homecraft.wand.DanceFigure.peekaboo;
import static com.dierks.homecraft.wand.DanceFigure.pump;
import static com.dierks.homecraft.wand.DanceFigure.ring;
import static com.dierks.homecraft.wand.DanceFigure.rise;
import static com.dierks.homecraft.wand.DanceFigure.rock;
import static com.dierks.homecraft.wand.DanceFigure.scratch;
import static com.dierks.homecraft.wand.DanceFigure.shake;
import static com.dierks.homecraft.wand.DanceFigure.shrink;
import static com.dierks.homecraft.wand.DanceFigure.sides;
import static com.dierks.homecraft.wand.DanceFigure.sink;
import static com.dierks.homecraft.wand.DanceFigure.slide;
import static com.dierks.homecraft.wand.DanceFigure.spin;
import static com.dierks.homecraft.wand.DanceFigure.stairs;
import static com.dierks.homecraft.wand.DanceFigure.stepTouch;
import static com.dierks.homecraft.wand.DanceFigure.still;
import static com.dierks.homecraft.wand.DanceFigure.sway;
import static com.dierks.homecraft.wand.DanceFigure.ticktock;
import static com.dierks.homecraft.wand.DanceFigure.to;
import static com.dierks.homecraft.wand.DanceFigure.turn;
import static com.dierks.homecraft.wand.DanceFigure.waddle;
import static com.dierks.homecraft.wand.DanceFigure.windUp;
import static com.dierks.homecraft.wand.DanceFigure.wrongWay;
import static com.dierks.homecraft.wand.DanceFigure.zigzag;

/**
 * Every kind's box of moves, all of its own kind ({@link DancePhrase}). {@link DanceMix} draws each dance out of it, so
 * no two are alike. The eight bars in {@link Dance} are in it, named by their number: {@code "*1 2-4 !5"} means bar 1 is
 * one to open with, 2 to 4 stay together, and 5 is a big one for the end. Under them the moves made for the box alone.
 * The last ones of a kind are its surprises: about one dance in ten has one.
 */
final class DanceMoves {

    private static final Map<String, List<DancePhrase>> ALL = new LinkedHashMap<>();
    /** The little ones that do a bar or two otherwise. */
    private static final Map<String, List<DancePhrase>> LITTLE = new HashMap<>();

    private DanceMoves() {
    }

    // ---- how a box is written ----------------------------------------------------------------------------------------

    private static DancePhrase open(String name, DanceFigure... bars) {
        return new DancePhrase(name, Part.OPEN, List.of(bars));
    }

    private static DancePhrase move(String name, DanceFigure... bars) {
        return new DancePhrase(name, Part.MOVE, List.of(bars));
    }

    private static DancePhrase big(String name, DanceFigure... bars) {
        return new DancePhrase(name, Part.BIG, List.of(bars));
    }

    private static DancePhrase rare(String name, DanceFigure... bars) {
        return new DancePhrase(name, Part.RARE, List.of(bars));
    }

    private static void box(String kind, String own, DancePhrase... more) {
        ALL.put(kind, box(Dance.of(kind), own, more));
        if (Dance.of(kind, true) != Dance.of(kind)) {
            LITTLE.put(kind, box(Dance.of(kind, true), own, more));
        }
    }

    private static List<DancePhrase> box(Dance dance, String own, DancePhrase... more) {
        List<DancePhrase> out = new ArrayList<>();
        for (String word : own.split(" ")) {
            Part part = word.startsWith("*") ? Part.OPEN : word.startsWith("!") ? Part.BIG : Part.MOVE;
            String[] fromTo = (part == Part.MOVE ? word : word.substring(1)).split("-");
            List<DanceFigure> bars = new ArrayList<>();
            for (int bar = Integer.parseInt(fromTo[0]); bar <= Integer.parseInt(fromTo[fromTo.length - 1]); bar++) {
                bars.add(dance.bar(bar));
            }
            out.add(new DancePhrase("bar " + String.join("-", fromTo), part, bars));
        }
        out.addAll(List.of(more));
        return List.copyOf(out);
    }

    // ---- jokes more than one kind can tell, each in its own words ----------------------------------------------------

    /** It opens its mouth and somebody else's word comes out. Who said that? And then its own, very firmly. */
    private static DanceFigure[] says(Show word) {
        return new DanceFigure[]{hopsAt(0.18, 12).and(look(0, -28)).and(waddle(12, 0.07, 1)).show(word, 1, 2),
                doubleTake(55).and(hopsAt(0.2, 30)).show(Show.CALL, 3, 4)};
    }

    /** It makes a noise it didn't mean to, and looks round for who that was. */
    private static DanceFigure[] oops(Show noise) {
        return new DanceFigure[]{hopsAt(0.14, 11).and(look(0, 22)).and(waddle(12, 0.07, 1)).show(noise, 1, 2), doubleTake(65)};
    }

    /** The magic lifts it softly into the air, once about, and sets it down again. */
    private static DanceFigure[] floats() {
        return new DanceFigure[]{turn(0, 180).and(rise(0.85)).show(Show.FLOAT),
                turn(180, 360).and(sink(0.85)).show(Show.FLOAT)};
    }

    /** Three heavy steps to the drum. */
    private static DanceFigure stomps(double speed, double side) {
        return waddle(16, side, 1).and(hops(speed, 10)).show(Show.STOMP, 0.4, 0.8).show(Show.STOMP, 1.4, 1.8)
                .show(Show.STOMP, 2.4, 2.8);
    }

    /** No, no, and then all the same: yes, yes. */
    private static DanceFigure no() {
        return moves(5, to(0, 0, 38, 0), to(0, 0, -38, 0), to(0, 0, 38, 0), to(0, 0, 0, 0), to(0, 0.06, 0, 36),
                to(0, 0, 0, 0), to(0, 0.06, 0, 36), to(0, 0, 0, 0));
    }

    /** A long neck goes down floor by floor, and up to the top in one go. */
    private static DanceFigure lift() {
        return moves(5, to(0, 0, 0, 16), to(0, 0, 0, 34), to(0, 0, 0, 55), to(0, 0, 0, -35), to(0, 0, 0, 0));
    }

    /** Down and up and down and up, to the beat. */
    private static DanceFigure upAndDown(Act act) {
        return still().with(act, 0, 1).with(act, 2, 3);
    }

    static {
        // ---- the farm ------------------------------------------------------------------------------------------------
        box("CHICKEN", "*1 2 *3 4 5 !6 7 8",
                open("toddle, toddle, stop", waddle(34, 0.12, 1).then(still())),
                open("tail to the crowd", behind(26, 0.08)),
                move("two steps here, two steps there", stepTouch(0.26)),
                move("the cha-cha-chick", chacha(0.26)),
                move("scratching in the dust", scratch(0.16, 45)),
                move("backwards, very elegant", moonwalk(0.3)),
                move("so dizzy", dizzy()),
                big("wiggle, wiggle, and up", windUp(30, 0.12, 0.28)),
                big("hop left, hop right", hopSide(0.24, 0.24)),
                big("three brave hops", hopForward(0.32, 0.26)),
                rare("it says moo", says(Show.MOO)),
                rare("a chick that flies", floats()));
        box("COW", "*1 2 3 !4 5 6 *7 8",
                open("side step, side step", stepTouch(0.28).and(nod(16, 1))),
                move("chewing, round and round", headRoll(22, 28, 2)),
                move("tail to the crowd, and swish", behind(16, 0.1)),
                move("rocking like a cradle", rock(0.18, 22, 1)),
                move("the cha-cha-moo", chacha(0.24)),
                move("moo to the left, moo to the right", doubleTake(50).show(Show.CALL, 0, 1).show(Show.CALL, 2, 3)),
                big("stomp, stomp, stomp", stomps(0.18, 0.14)),
                big("a wobble that grows and grows", windUp(24, 0.16, 0.24)),
                open("nodding to you, and to you", sides(42, 26)),
                big("the cow that jumps over the moon", hopForward(0.33, 0.28)),
                rare("a burp, and who was that", oops(Show.BURP)),
                rare("it says meow", says(Show.MEOW)));
        box("MOOSHROOM", "*1 2 !3 4 5 6 7 8",
                open("boing to the left, boing to the right", hopSide(0.22, 0.22).show(Show.BOING, 0, 0.3)
                        .show(Show.BOING, 2, 2.3)),
                open("swaying in the wind", sway(0.24, 26)),
                move("a mushroom hides", peekaboo(0.22)),
                move("tail to the crowd", behind(18, 0.08)),
                move("little box, little step", boxStep(0.24)),
                move("the head goes round", headRoll(45, 40, 2)),
                big("squash, squash, boing", peck(0.14).and(breathe(0.07)).and(hopsAt(0.28, 30)).show(Show.BOING, 3, 3.4)),
                big("a wobble that grows and grows", windUp(26, 0.12, 0.26)),
                open("such a proud little mushroom", bow(-35).and(hopsAt(0.24, 5, 25))),
                big("boing, boing, boing, and home", hopForward(0.32, 0.28).show(Show.BOING, 0, 0.3).show(Show.BOING, 1, 1.3)
                        .show(Show.BOING, 2, 2.3)),
                rare("it shakes itself and flowers fall", shake(30, 2).show(Show.PETALS),
                        spin(1).show(Show.PETALS)),
                rare("so bouncy that it floats", floats()));
        box("PIG", "*1 2 3 4 !5 6 7 8",
                open("look at my curly tail", behind(28, 0.09)),
                open("snuffle here, snuffle there", stepTouch(0.24).and(nod(34, 1))),
                move("a mud bath: roll, roll", headRoll(35, 30, 2).and(sway(0.1, 0))),
                move("so dizzy", dizzy()),
                move("trot in a zigzag", zigzag(0.18, 0.24)),
                move("the nose up, how nice it smells", bow(-35)),
                move("back and forth in the mud", rock(0.2, 25, 2)),
                big("wiggle, wiggle, wheee", windUp(28, 0.12, 0.28).show(Show.CALL, 3, 4)),
                big("jumping over puddles", hopForward(0.32, 0.24)),
                open("trotting round a puddle", boxStep(0.25)),
                big("hop here, hop there, and squeak", hopSide(0.26, 0.26).show(Show.CALL, 3, 4)),
                rare("pigs can fly", floats()),
                rare("a toot, and who was that", oops(Show.TOOT)));
        box("SHEEP", "*1 *2 3 4 5 7 8",
                open("hop over the fence, and back", hopSide(0.24, 0.24)),
                move("tail to the crowd", behind(20, 0.07)),
                move("side by side with nobody", stepTouch(0.26)),
                move("counting sheep, tick, tock", ticktock(22, 0.05)),
                move("a woolly sway", sway(0.22, 20).and(breathe(0.03))),
                big("the cha-cha-baa", chacha(0.22).show(Show.CALL, 2, 3)),
                move("where is everybody", doubleTake(60)),
                big("wool wobble, and boing", windUp(26, 0.12, 0.26).show(Show.BOING, 3, 3.4)),
                big("three jumps for three little lambs", hopForward(0.3, 0.26)),
                open("a nibble on the left, a nibble on the right", sides(42, 38)),
                big("so small without its wool, and boing", shrink(0.3).and(waddle(16, 0.06, 1)).and(hopsAt(0.28, 30))
                        .show(Show.BOING, 3, 3.4)),
                rare("counting itself to sleep", bow(35).show(Show.SNORE, 1, 3),
                        look(0, -25).and(hopsAt(0.26, 2)).show(Show.CALL, 0, 1)),
                rare("it says woof", says(Show.WOOF)));
        box("GOAT", "1 *2 3 4 5 6 7 !8",
                open("from rock to rock", hopSide(0.28, 0.28)),
                move("a run-up, and stop", creep(0.33).with(Act.HEAD_DOWN, 0, 2)),
                move("tail to the crowd", behind(20, 0.08)),
                open("horns left, horns right", ticktock(35, 0.04)),
                move("such a proud head", headRoll(42, -38, 2)),
                move("zigzag down the mountain", zigzag(0.2, 0.24)),
                move("who are you looking at", doubleTake(60)),
                big("three leaps up the hill", hopForward(0.33, 0.3)),
                big("butt, butt, butt", rock(0.26, 10, 2).with(Act.HEAD_DOWN, 0, 3.4).show(Show.STOMP, 0.5, 0.9)
                        .show(Show.STOMP, 2.5, 2.9)),
                open("hello up there, hello down there", bow(-35).then(bow(42))),
                big("straight up, and straight up again", hopsAt(0.3, 2, 22).and(shake(22, 1))),
                rare("a burp, and who was that", oops(Show.BURP)),
                rare("on the highest mountain", floats()));
        box("RABBIT", "1 2 3 *4 5 6 !7 8",
                open("hippety, hoppety", hopSide(0.26, 0.24)),
                open("ears wiggle, and jump", shake(18, 1).then(hopsAt(0.3, 4))),
                move("look at my fluffy tail", behind(26, 0.07)),
                move("a hare that hides", peekaboo(0.28)),
                move("ears to the left, ears to the right", doubleTake(65).and(hopsAt(0.2, 15))),
                move("zigzag through the clover", zigzag(0.22, 0.24)),
                move("thump, thump with the foot", still().and(hopsAt(0.1, 0, 5, 20, 25)).show(Show.STOMP, 0, 0.2)
                        .show(Show.STOMP, 0.5, 0.7).show(Show.STOMP, 2, 2.2).show(Show.STOMP, 2.5, 2.7)),
                big("three great leaps", hopForward(0.34, 0.3)),
                big("wound up like a spring", windUp(28, 0.1, 0.3).show(Show.BOING, 3, 3.4)),
                open("into the burrow, and out of the burrow", shrink(0.34).and(waddle(12, 0.04, 1))),
                big("a leap and a look, a leap and a look", hopsAt(0.3, 0, 20).and(sides(62, -10))),
                rare("out of the hat, ta-daa", peekaboo(0.3).show(Show.STARS, 0, 2.4),
                        hops(0.24, 20).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)),
                rare("a binky as high as the moon", floats()));
        // ---- pets ----------------------------------------------------------------------------------------------------
        box("WOLF", "*1 *2 3 *4 5 6 7 !8",
                move("wag, wag, wag", behind(30, 0.1)),
                move("sit, up, sit, up", upAndDown(Act.SIT)),
                move("play with me", rock(0.2, 30, 2).show(Show.CALL, 3, 4)),
                move("here, boy, and there, boy", stepTouch(0.28)),
                move("what was that noise", doubleTake(60).with(Act.TILT, 0, 3)),
                move("following a trail", creep(0.32).and(nod(30, 1))),
                move("so dizzy from its tail", dizzy()),
                big("jumping for the ball", hopForward(0.33, 0.28)),
                big("so happy it can't hold still", windUp(32, 0.12, 0.28).show(Show.CALL, 3, 4)),
                open("one ear for you, one ear for you", sides(45, -15).with(Act.TILT, 0, 1.6).with(Act.TILT, 2, 3.6)),
                big("sneaking up on a leaf, and jump", moves(6, to(0, -0.15, 0, 25), to(0, -0.15, 0, 30), to(0, 0.3, 0, 10),
                        to(0, 0, 0, 0)).and(waddle(14, 0.04, 1)).and(hopsAt(0.28, 20))),
                rare("it says meow", says(Show.MEOW)),
                rare("sitting there and loving everybody", still().with(Act.SIT).show(Show.HEART),
                        still().with(Act.SIT, 0, 2).and(shake(20, 1)).show(Show.HEART)));
        box("CAT", "1 *2 3 !4 5 6 7 8",
                open("on velvet paws, and stop", creep(0.32).with(Act.SNEAK, 0, 3)),
                move("tail to the crowd, of course", behind(16, 0.08)),
                move("sit, up, sit, up", upAndDown(Act.SIT)),
                open("after a mouse, left, right", dart(0.2)),
                move("I am so beautiful", headRoll(45, -35, 2)),
                move("did somebody say tuna", doubleTake(60)),
                move("a bow with a stretch", bow(35).then(bow(-30))),
                big("wiggle, wiggle, pounce", windUp(16, 0.08, 0.3).with(Act.SNEAK, 0, 3)),
                big("hop on the sofa, hop off", hopSide(0.26, 0.28)),
                open("a look over this shoulder, and that one", sides(75, -12)),
                big("oh, a cucumber", moves(5, to(0, 0.12, 0, 25), to(0, 0.16, 0, 35), to(0, -0.2, 0, -15), to(0, 0, 0, 0))
                        .and(hopsAt(0.3, 20)).show(Show.CALL, 2, 3)),
                rare("it says woof", says(Show.WOOF)),
                rare("purring hearts", still().with(Act.LIE).show(Show.HEART),
                        still().with(Act.LIE, 0, 3).show(Show.PURR)));
        box("OCELOT", "*1 2-3 4 5 6 7 !8",
                open("a shadow in the grass", creep(0.33).with(Act.SNEAK, 0, 3)),
                open("spots to the left, spots to the right", sway(0.26, 28).with(Act.SNEAK, 0, 3.5)),
                move("tail to the crowd", behind(18, 0.08)),
                move("it was never here", peekaboo(0.26)),
                move("a rustle, where", doubleTake(65)),
                big("zigzag through the bushes", zigzag(0.22, 0.26)),
                move("like a clock in the jungle", ticktock(30, 0.05)),
                move("round a tree and dizzy", dizzy()),
                big("low, low, and leap", windUp(18, 0.08, 0.3).with(Act.SNEAK, 0, 3)),
                big("from branch to branch", hopSide(0.28, 0.3)),
                open("eyes to the left, eyes to the right", sides(62, 8).with(Act.SNEAK, 0, 3.5)),
                big("a great leap, and it was only a leaf", moves(6, to(0, -0.15, 0, 10), to(0, -0.15, 0, 20),
                        to(0, 0.33, 0, 0), to(0, 0, 0, 0)).and(waddle(12, 0.04, 1)).and(hopsAt(0.3, 20)).with(Act.SNEAK, 0, 1.9)),
                rare("it says peep", says(Show.PEEP)),
                rare("ta-daa", spin(1).show(Show.STARS), bow(-35).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)));
        box("PARROT", "*1 *2 3 4 5 6 7 !8",
                move("sit, up, sit, up", upAndDown(Act.SIT)),
                move("a nod to the left, a nod to the right", stepTouch(0.24).and(nod(38, 1))),
                open("the head all the way round", headRoll(50, 35, 2)),
                move("show me your feathers", behind(24, 0.08)),
                move("like a pirate's clock", ticktock(40, 0.05)),
                move("the cha-cha-squawk", chacha(0.22).show(Show.CALL, 2, 3)),
                move("who's a pretty bird", doubleTake(65)),
                big("winding up the engine", windUp(34, 0.1, 0.3)),
                big("along the pirate's arm", hopSide(0.26, 0.26)),
                open("good day, and good day to you", sides(48, 34).show(Show.CALL, 0, 0.5)),
                big("flap, flap, flap, and still here", hops(0.3, 10).and(nod(-18, 1))),
                rare("it can do them all", look(0, -25).and(hopsAt(0.18, 10)).show(Show.MOO, 1, 2).show(Show.OINK, 2.4, 3),
                        doubleTake(50).and(hopsAt(0.2, 30)).show(Show.WOOF, 0, 1).show(Show.MEOW, 1.5, 2.5)
                                .show(Show.CALL, 3, 4)),
                rare("a rainbow for a rainbow bird", nod(35, 1).and(waddle(16, 0.06, 1)).show(Show.RAINBOW), spin(1).show(Show.RAINBOW)));
        // ---- horses and those one rides ------------------------------------------------------------------------------
        box("HORSE", "1 *2 *3 4 5 6 !7 8",
                move("side pass, as at a show", stepTouch(0.3).and(nod(10, 1))),
                open("a toss of the mane", headRoll(35, -30, 2)),
                move("tail to the crowd, and swish", behind(14, 0.09)),
                move("rocking horse", rock(0.22, 24, 2)),
                move("counting with the hoof", still().and(nod(18, 1)).show(Show.STOMP, 0.5, 0.8)
                        .show(Show.STOMP, 1.5, 1.8).show(Show.STOMP, 2.5, 2.8)),
                move("the little box at the riding school", boxStep(0.25)),
                big("over the first fence, and the next", hopForward(0.34, 0.28)),
                big("up, down, and up", still().with(Act.REAR, 0, 1.2).with(Act.REAR, 2, 3.2)),
                open("trot, trot, on the spot", hops(0.14, 10).and(waddle(16, 0.1, 1))),
                big("up for you, and up for you", sides(42, 0).with(Act.REAR, 0, 1.3).with(Act.REAR, 2, 3.3)),
                rare("a rainbow over the horse", still().with(Act.REAR, 0, 2).show(Show.RAINBOW),
                        spin(1).show(Show.RAINBOW)),
                rare("it says peep", says(Show.PEEP)));
        box("DONKEY", "*1 2 3 4 5 6 7 !8",
                open("hee to the left, haw to the right", stepTouch(0.26).with(Act.BRAY, 0, 1).with(Act.BRAY, 2, 3)),
                move("no, no, yes", no()),
                move("tail to the crowd", behind(20, 0.09)),
                open("the ears go round", headRoll(28, 24, 2)),
                move("carrying nothing, and tired of it", creep(0.3)),
                move("rock, rock, donkey rock", rock(0.2, 28, 2)),
                move("a carrot, where", doubleTake(60)),
                big("kick up the heels", windUp(24, 0.12, 0.28).with(Act.BRAY, 3, 3.8)),
                big("up on two legs, hee-haw", nod(-12, 1).with(Act.REAR, 0, 2.6)),
                open("good morning left, good morning right", sides(46, -24).with(Act.BRAY, 0, 1).with(Act.BRAY, 2, 3)),
                big("it won't, it won't, it does", backOff(0.34).and(hopsAt(0.28, 22))),
                rare("a toot, and who was that", oops(Show.TOOT)),
                rare("it says baa", says(Show.BAA)));
        box("MULE", "*1 *2 3 4 !5 6 7 8",
                open("I will, I won't, I will, I won't", ticktock(40, 0.04)),
                move("one step for you, and one back", creep(0.34)),
                move("tail to the crowd, that's what I think", behind(14, 0.08)),
                move("maybe to the side", stepTouch(0.34)),
                move("thinking about it", headRoll(20, 28, 1)),
                move("the little box", boxStep(0.24)),
                move("rocking, but only because it wants to", rock(0.2, 22, 1)),
                big("all right then: hop, hop, hop", hopForward(0.32, 0.24)),
                big("stomp, stomp, stomp, no", stomps(0.16, 0.1)),
                open("no. No. NO. And hop", shake(45, 1).show(Show.CALL, 0, 0.5), hopsAt(0.28, 0, 20).and(turn(0, 360))),
                move("somebody pulls, and it won't come", back(0.34).and(bow(-38)).with(Act.BRAY, 1, 2)
                        .with(Act.BRAY, 2.5, 3.5)),
                big("up to the left, up to the right", sides(48, 0).with(Act.REAR, 0, 1.3).with(Act.REAR, 2, 3.3)),
                big("kick up the heels, right at everybody", peekaboo(0).and(hopsAt(0.26, 9, 18))),
                move("off it goes, and changes its mind", wrongWay(0.24)),
                open("nose up: no. Nose down: no", bow(-32).then(bow(34))),
                rare("it says yes", nod(35, 1).show(Show.CALL, 0, 0.5), hops(0.24, 20).show(Show.CONFETTI)
                        .show(Show.TADA, 0, 0.5)),
                rare("a burp, and who was that", oops(Show.BURP)));
        box("SKELETON_HORSE", "*1 2 3 !4 5 6 7 8",
                open("xylophone solo", waddle(22, 0.08, 2).show(Show.RATTLE, 0, 1).show(Show.RATTLE, 2, 3)),
                move("bones like clockwork", ticktock(32, 0.06)),
                open("the skull goes round", headRoll(40, 30, 2)),
                move("a tail without a tail", behind(12, 0.07)),
                move("side step, clack, side step, clack", stepTouch(0.28).show(Show.RATTLE, 0, 0.5)
                        .show(Show.RATTLE, 2, 2.5)),
                move("where did I leave my skin", doubleTake(65)),
                move("peekaboo, it's only me", peekaboo(0.24)),
                big("a rattle that grows and grows", windUp(20, 0.08, 0.28).show(Show.RATTLE, 3, 3.8)),
                big("three light hops, nothing to carry", hopForward(0.33, 0.28)),
                open("a knock on the ribs, this side and that", sides(42, 22).show(Show.RATTLE, 0.6, 1.6)
                        .show(Show.RATTLE, 2.6, 3.6)),
                big("it falls to pieces, and is whole again", shrink(0.3).and(waddle(14, 0.06, 1)).and(hopsAt(0.24, 30))
                        .show(Show.RATTLE, 0, 1).show(Show.RATTLE, 3, 3.6)),
                rare("light as a ghost", floats()),
                rare("it says cluck", says(Show.CLUCK)));
        box("ZOMBIE_HORSE", "*1 2-4 5 *6 !7 8",
                move("tick, and, tock", ticktock(28, 0.08)),
                move("the head falls to one side, to the other", headRoll(40, 34, 1)),
                move("tail to the crowd, slowly", behind(12, 0.08)),
                move("three steps, and forgot why", creep(0.32)),
                move("rock-a-bye", rock(0.2, 26, 1)),
                open("one, two, cha, cha, oops", chacha(0.26)),
                move("so dizzy", dizzy()),
                move("a step to the left, and which was left", stepTouch(0.28)),
                big("late again: hop, hop", hopSide(0.24, 0.24)),
                big("it remembers how to gallop", windUp(22, 0.14, 0.28)),
                open("hello to you, and who are you", sides(44, 30)),
                big("half a gallop", hopForward(0.33, 0.24)),
                rare("asleep standing up", bow(45).show(Show.SNORE, 1, 3),
                        look(0, -30).and(hopsAt(0.28, 2)).show(Show.CALL, 0, 1)),
                rare("flowers in its mane", waddle(18, 0.14, 1).show(Show.PETALS), spin(1).show(Show.PETALS)));
        box("CAMEL", "*1 2-4 5 6 7 8",
                open("a ship on the sand", sway(0.3, 20).and(nod(12, 1))),
                move("long legs, long steps", stepTouch(0.36)),
                move("chewing something nice", headRoll(22, 28, 2)),
                move("tail to the crowd", behind(12, 0.1)),
                move("eyelashes left, eyelashes right", sides(55, -14)),
                move("over the dune and back", rock(0.26, 20, 1)),
                open("the head all the way round", headRoll(38, 30, 1)),
                big("a wobble from hump to hoof", windUp(22, 0.18, 0)),
                move("the nose to the sun, the nose to the sand", bow(-35).then(bow(35))),
                move("one, two, cha-cha-camel", chacha(0.27)),
                open("a gallop, and not one inch forward", hops(0.2, 10).with(Act.DASH)),
                big("three leaps over the sand", hopForward(0.36, 0.28).with(Act.DASH)),
                big("a leap for you, and a leap for you", hopSide(0.35, 0.28).with(Act.DASH)),
                move("a leap all the way round", hopsAt(0.28, 2, 22).and(turn(0, 360)).with(Act.DASH)),
                move("on its knees, and the head goes round and round", still().with(Act.SIT),
                        headRoll(40, 34, 2).with(Act.SIT), look(0, -20)),
                move("it set out the wrong way", wrongWay(0)),
                big("a hop, and the nose to the sun", hopsAt(0.26, 4, 24).and(bow(-38))),
                rare("a burp on its knees", still().with(Act.SIT).show(Show.BURP, 1, 2),
                        still().with(Act.SIT, 0, 2).and(shake(30, 1)), still()),
                rare("rain in the desert, and a rainbow", nod(-25, 1).show(Show.RAINBOW),
                        sway(0.26, 18).show(Show.RAINBOW)));
        box("CAMEL_HUSK", "*1 2 3 4-6 7 8",
                open("a sandstorm, very small", waddle(20, 0.16, 1).show(Show.SAND)),
                move("dust to the left, dust to the right", stepTouch(0.36).show(Show.SAND, 0, 0.6)
                        .show(Show.SAND, 2, 2.6)),
                move("the old head goes round", headRoll(30, 28, 1)),
                move("tail to the crowd", behind(10, 0.09)),
                move("a mirage, there, no, there", doubleTake(55)),
                open("creaking like a gate", ticktock(18, 0.06)),
                move("over the dune and back", rock(0.24, 20, 1)),
                big("a shiver from hump to hoof", windUp(18, 0.16, 0).show(Show.SAND, 2, 3.4)),
                move("one, two, cha-cha-dust", chacha(0.27).show(Show.SAND, 2, 3.4)),
                move("nose up, nose down", bow(-35).then(bow(38))),
                open("the bones remember how to gallop", hops(0.2, 10).with(Act.DASH).show(Show.RATTLE, 0, 1)
                        .show(Show.RATTLE, 2, 3)),
                big("over three dunes in a cloud of dust", hopForward(0.36, 0.28).with(Act.DASH).show(Show.SAND, 0, 3)),
                big("a leap left, a leap right, all dust", hopSide(0.35, 0.28).with(Act.DASH).show(Show.SAND)),
                move("a cough, and out comes the desert", hopsAt(0.16, 5, 15).and(nod(42, 1)).show(Show.TOOT, 0.5, 1)
                        .show(Show.SAND, 1, 3)),
                move("it set out the wrong way", wrongWay(0)),
                move("so very old: down, down, and a nap", moves(7, to(0, 0, 0, 14), to(0, 0, 0, 28),
                        to(0, 0, 0, 45), to(0, 0, 0, 0)).and(sway(0.12, 0)).show(Show.SNORE, 2, 3)),
                big("stomp, stomp, and dust everywhere", stomps(0.2, 0.18)),
                rare("a frog in its throat", says(Show.RIBBIT)),
                rare("asleep on its knees", still().with(Act.SIT).show(Show.SNORE, 1, 3),
                        still().with(Act.SIT, 0, 2), look(0, -25).show(Show.CALL, 0, 1)));
        box("LLAMA", "*1 *2 3 !4 5 6 7 8",
                open("the neck goes all the way round", headRoll(50, 40, 1)),
                move("and round, and round, faster", headRoll(35, 30, 3)),
                move("look left, look right, I am tall", doubleTake(65)),
                move("a drum solo with the neck", ticktock(38, 0.03)),
                move("tail to the crowd", behind(18, 0.08)),
                move("side step, nose up", stepTouch(0.34).and(nod(-22, 1))),
                move("rocking, neck and all", rock(0.2, 35, 1)),
                big("hums, wobbles, jumps", windUp(24, 0.12, 0.28).show(Show.CALL, 3, 4)),
                big("a caravan of one", hopForward(0.32, 0.24)),
                open("up goes the nose, and pah", moves(6, to(0, 0, 0, -32), to(0, 0, 0, -32), to(0, 0.1, 0, 10),
                        to(0, 0, 0, 0)).show(Show.SPIT, 2, 2.5)),
                big("pah to the left, pah to the right", sides(55, -8).and(hopsAt(0.2, 4, 24)).show(Show.SPIT, 0.6, 1)
                        .show(Show.SPIT, 2.6, 3)),
                move("the neck is a lift: second floor, first floor, cellar", lift()),
                move("hop, hop, hop, and the head says no", hops(0.22, 10).and(shake(38, 1))),
                big("so high, and twice round", hops(0.26, 20).and(headRoll(50, 38, 2))),
                move("it set out the wrong way", wrongWay(0.22)),
                rare("a sneeze of confetti", bow(-40).show(Show.CALL, 2, 2.5),
                        bow(35).show(Show.CONFETTI).show(Show.TOOT, 0, 0.5)),
                rare("it says baa", says(Show.BAA)));
        box("TRADER_LLAMA", "*1 2-5 6 !7 *8",
                open("bells on the blanket", ticktock(20, 0.05).show(Show.RATTLE, 0, 1)),
                move("a look at the wares, here and there", doubleTake(60)),
                move("the tassels at the back", behind(22, 0.09)),
                move("box step round the market", boxStep(0.25)),
                move("the neck goes round", headRoll(45, 35, 1)),
                move("what will you give me", bow(-30).and(slide(0.2))),
                move("the cha-cha-caravan", chacha(0.26)),
                move("the carpets are heavy", rock(0.22, 24, 1)),
                move("this blanket? never", no()),
                big("on tiptoe, to see who is coming", hopsAt(0.22, 5, 15, 25).and(bow(-35))),
                big("a good bargain", hopSide(0.26, 0.24)),
                big("tassels, tassels, whee", windUp(28, 0.12, 0.28)),
                open("a bell for every hop", hops(0.2, 10).and(nod(16, 1)).show(Show.RATTLE, 0, 1).show(Show.RATTLE, 2, 3)),
                move("so little for it? pah", moves(6, to(0, 0, 0, -30), to(0, 0, 40, -20), to(0, 0.1, 0, 10),
                        to(0, 0, 0, 0)).show(Show.SPIT, 2, 2.5)),
                move("what is under the counter", lift()),
                big("hop, and look, hop, and look", hopsAt(0.26, 0, 20).and(sides(55, -10))),
                move("it has left the shop", wrongWay(0.22)),
                rare("the great sale, ta-daa", spin(1).show(Show.STARS),
                        nod(25, 1).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)),
                rare("hearts for every customer", sway(0.24, 20).show(Show.HEART), nod(20, 1).show(Show.HEART)));
        // ---- the woods, the snow and the wild ------------------------------------------------------------------------
        box("FOX", "*1 2 3 *4 5 6 !7 8",
                open("the bushy tail", behind(28, 0.1)),
                move("tiptoe to the henhouse", creep(0.33).with(Act.SNEAK, 0, 3)),
                move("nobody saw me", doubleTake(65)),
                move("sit, up, sit, up", upAndDown(Act.SIT)),
                move("a fox in a box", boxStep(0.25)),
                move("zigzag, nobody can follow", zigzag(0.22, 0.26)),
                big("foxtrot", chacha(0.26)),
                move("gone, and here again", peekaboo(0.28)),
                big("pounce left, pounce right", hopSide(0.28, 0.28).and(nod(35, 1)).with(Act.POUNCE, 0, 0.8)
                        .with(Act.POUNCE, 2, 2.8)),
                open("one ear for the hen, one for the farmer", sides(62, -8).with(Act.TILT, 0, 1.5).with(Act.TILT, 2, 3.5)),
                big("a leap over its own tail", peekaboo(0).and(hopsAt(0.3, 4, 25)).with(Act.POUNCE, 0.4, 1.3)
                        .with(Act.POUNCE, 2.5, 3.4)),
                rare("head first in the snow", moves(5, to(0, 0.1, 0, -25), to(0, 0.2, 0, 58), to(0.03, 0.2, 14, 58),
                        to(-0.03, 0.2, -14, 58), to(0.03, 0.2, 14, 58), to(-0.03, 0.2, -14, 58), to(0, 0.2, 0, 58),
                        to(0, 0, 0, 0)).and(hopsAt(0.3, 0)).with(Act.POUNCE, 0, 0.8).with(Act.FACEPLANT, 0.8, 3.6)
                        .show(Show.SNOW, 0.9, 2), waddle(26, 0.06, 2).show(Show.SNOW, 0, 1.5), doubleTake(60)),
                rare("curled up and fast asleep", still().with(Act.NAP).show(Show.SNORE, 1, 3),
                        hopsAt(0.28, 22).with(Act.NAP, 0, 2)));
        box("PANDA", "*1 !2 *3 !4 5 !6 8",
                open("side to side with a full tummy", sway(0.28, 24)),
                move("tail to the crowd, a white pom-pom", behind(22, 0.09)),
                move("on its bottom, and up, and down", upAndDown(Act.SIT)),
                move("is there more bamboo", doubleTake(55)),
                open("rocking on its paws", rock(0.2, 25, 1)),
                move("the round head goes round", headRoll(45, 38, 2)),
                move("so dizzy from rolling", dizzy()),
                big("a tummy wobble, and hop", windUp(24, 0.14, 0.22)),
                open("rolling to the left, rolling to the right", sway(0.33, 0).and(hopsAt(0.2, 1, 8, 16, 24))
                        .with(Act.ROLL, 0, 3.5)),
                move("round and round, flat on its back", turn(0, 360).with(Act.ON_BACK, 0, 3.5)),
                move("round and round on its bottom", turn(0, 360).with(Act.SIT, 0, 3.6)),
                big("no, no, I won't. Oh, all right", waddle(24, 0.07, 1).then(still()).and(hopsAt(0.26, 24))
                        .with(Act.POUT, 0, 2.2)),
                open("a sulk, first of all", waddle(20, 0.06, 1).with(Act.POUT, 0, 1.6).and(hopsAt(0.2, 20, 30))),
                move("on its back, all four in the air, and hop", waddle(20, 0.04, 2).and(hopsAt(0.26, 28))
                        .with(Act.ON_BACK, 0, 2.6)),
                big("a somersault to the front", moves(12, to(0, 0.33, 0, 0), to(0, 0, 0, 0)).and(hopsAt(0.2, 1, 8, 16))
                        .with(Act.ROLL, 0, 3)),
                rare("a sneeze full of flowers", still().with(Act.SNEEZE, 0, 2.2).show(Show.PETALS, 1, 4),
                        spin(1).show(Show.PETALS)),
                rare("on its back, full of love", still().with(Act.ON_BACK).show(Show.HEART),
                        still().with(Act.ON_BACK, 0, 2.5).show(Show.HEART)));
        box("POLAR_BEAR", "*1 *2 3 !4 5 6 7 8",
                open("skating left, skating right", slide(0.32).and(sway(0, 24))),
                move("tail to the crowd, brrr", behind(16, 0.09)),
                big("a careful paw on the ice", creep(0.33)),
                move("fish, here, there", doubleTake(55)),
                open("rocking on an ice floe", rock(0.24, 20, 1)),
                move("the nose goes round", headRoll(42, 36, 2)),
                move("bear steps", stepTouch(0.3)),
                move("it slipped", dizzy()),
                big("stomp, stomp, stomp", stomps(0.18, 0.16)),
                big("shaking off the snow", windUp(26, 0.12, 0.22).show(Show.SNOW, 1, 3.5)),
                open("a big paw for you, a big paw for you", sides(42, 0).and(hopsAt(0.22, 0, 20))),
                rare("it snows, and it waltzes", waddle(18, 0.12, 1).with(Act.REAR, 0, 3.6).show(Show.SNOW),
                        spin(1).show(Show.SNOW)),
                rare("it says meow", says(Show.MEOW)));
        box("ARMADILLO", "*1 !2-4 5 6 7 8",
                open("trip, trap, stop", waddle(28, 0.12, 1).then(still())),
                move("the armour from behind", behind(20, 0.07)),
                move("a bug, a bug, a bug", scratch(0.14, 40)),
                open("sniffing in a circle", headRoll(26, 32, 2)),
                move("two steps and wait", stepTouch(0.26)),
                move("anybody there", doubleTake(60)),
                move("backwards in armour", moonwalk(0.3)),
                move("round like its own ball", dizzy()),
                big("clickety-clack", ticktock(24, 0.05).show(Show.RATTLE, 0, 1)),
                big("a wobble, and boing", windUp(26, 0.1, 0.28).show(Show.BOING, 3, 3.4)),
                big("hop, little tank", hopSide(0.24, 0.24)),
                open("on tiptoe, but it clanks", creep(0.33).show(Show.RATTLE, 0, 0.5).show(Show.RATTLE, 1, 1.5)),
                big("three hops and a clank", hopForward(0.32, 0.26).show(Show.RATTLE, 2, 3)),
                rare("a ball that floats", still().with(Act.BALL), turn(0, 180).and(rise(0.85)).with(Act.BALL)
                        .show(Show.FLOAT), turn(180, 360).and(sink(0.85)).with(Act.BALL).show(Show.FLOAT), still()),
                rare("it says cluck", says(Show.CLUCK)));
        box("SNIFFER", "*1 *2 3-4 !5 6 7 8",
                move("the long back from behind", behind(10, 0.12)),
                move("this flower, or that", stepTouch(0.32).and(nod(24, 1))),
                open("the great nose goes round", headRoll(38, 34, 1)),
                move("a carpet in the wind", rock(0.26, 16, 1)),
                move("what smells so good", doubleTake(45)),
                move("three steps after the nose", creep(0.34)),
                big("a wobble all the way back", windUp(18, 0.18, 0.2)),
                big("stomp on all six", stomps(0.16, 0.18)),
                open("a sniff to the left, a sniff to the right", sides(45, 20).with(Act.SNIFF, 0.2, 1.8)
                        .with(Act.SNIFF, 2.2, 3.8)),
                big("so glad that it hops", hops(0.24, 20).with(Act.HAPPY)),
                move("glad to the left, glad to the right", sway(0.34, 30).with(Act.HAPPY)),
                move("such a smell, and a-choo", hopsAt(0.26, 24).and(moves(5, to(0, 0, 0, -10), to(0, 0, 0, -30),
                        to(0, 0, 0, 40), to(0, 0, 0, 0))).with(Act.SCENT, 0, 2).show(Show.PETALS, 2.4, 3.4)),
                move("it followed its nose the wrong way", wrongWay(0.2)),
                rare("it digs, and flowers come out", still().with(Act.DIG).show(Show.PETALS, 2, 4),
                        still().with(Act.DIG, 0, 1.5).with(Act.HAPPY, 2.4, 4).show(Show.PETALS)),
                rare("it says peep", says(Show.PEEP)));
        box("HOGLIN", "*1 *2 3-4 5 !6 7 8",
                move("the bristles from behind", behind(18, 0.1)),
                move("tusks left, tusks right", ticktock(30, 0.08)),
                open("shoving the ground", rock(0.28, 0, 2)),
                move("stamp to the side", stepTouch(0.32).show(Show.STOMP, 0.4, 0.7).show(Show.STOMP, 2.4, 2.7)),
                move("light on its feet, for once", chacha(0.26)),
                move("who said bacon", doubleTake(60)),
                move("it charges, it thinks again", creep(0.34)),
                big("stomp, stomp, stomp", stomps(0.2, 0.18)),
                big("a grunt, a wobble, a leap", windUp(28, 0.16, 0.26).show(Show.CALL, 3, 4)),
                open("tusks up, tusks up", waddle(14, 0.1, 1).with(Act.TOSS, 0, 1).with(Act.TOSS, 2, 3)),
                big("a stomp, a toss, a stomp, a toss", hopsAt(0.22, 0, 20).with(Act.TOSS, 1, 2).with(Act.TOSS, 3, 4)
                        .show(Show.STOMP, 0.8, 1.1).show(Show.STOMP, 2.8, 3.1)),
                move("up the hill, and there it stands", creep(0.35).with(Act.TOSS, 2, 3)),
                big("a leap left, a leap right, and mind the tusks", hopSide(0.34, 0.26).with(Act.TOSS, 3, 4)),
                move("a pirouette, very heavy", hops(0.2, 10).and(turn(0, 360))),
                move("it charged the wrong way", wrongWay(0.24).show(Show.STOMP, 2.8, 3.2)),
                rare("a tiny little oink", says(Show.OINK)),
                rare("a heart of gold", sway(0.26, 24).show(Show.HEART), hops(0.18, 20).show(Show.HEART)));
        box("STRIDER", "*1 2 3 !4 5 6 7 *8",
                move("the long legs from behind", behind(22, 0.12)),
                open("hot, hot, hot", ticktock(18, 0.1)),
                move("one foot in, one foot out", stepTouch(0.32)),
                move("wading with care", creep(0.34)),
                move("it lost its way", dizzy()),
                move("where is it warm", doubleTake(60)),
                move("like a lantern in the wind", sway(0.32, 28)),
                move("the lava cha-cha", chacha(0.26)),
                big("knees up, one, two, three", hopForward(0.34, 0.26)),
                big("a wobble that grows and grows", windUp(34, 0.18, 0.28)),
                open("hello up here, hello up there", sides(48, 0).and(hopsAt(0.2, 0, 20))),
                big("hot feet, hot feet, hot feet", hops(0.18, 8).and(waddle(22, 0.12, 1))),
                rare("walking on nothing at all", floats()),
                rare("it says cluck", says(Show.CLUCK)));
        // ---- the pond, the beach and the sea -------------------------------------------------------------------------
        box("TURTLE", "1 *2-5 *6 7 8",
                move("the shell from behind", behind(8, 0.05)),
                open("in, out, slowly", rock(0.16, 22, 1)),
                move("one step, and a rest", stepTouch(0.33)),
                move("is it over yet", doubleTake(45)),
                move("up the beach, three steps", creep(0.35)),
                move("the tide comes, the tide goes", sway(0.35, 24)),
                move("wild, for a turtle", chacha(0.27)),
                big("a wobble, and a tiny hop", windUp(28, 0.14, 0.2)),
                big("proud, very proud", bow(-35).and(back(0.16))),
                open("one hop, far too small, and so proud", hopsAt(0.18, 6).and(moves(7, to(0, 0, 0, 14), to(0, 0, 0, -32),
                        to(0, 0, 0, -32), to(0, 0, 0, 0)))),
                move("all of it into the shell, and out again", shrink(0.34).and(waddle(10, 0.03, 1))),
                move("it set out the wrong way", wrongWay(0)),
                big("a drum solo on the shell", waddle(22, 0.12, 1).and(hopsAt(0.12, 0, 10, 20, 25, 30))
                        .show(Show.STOMP, 0, 0.2).show(Show.STOMP, 1, 1.2).show(Show.STOMP, 2, 2.2)
                        .show(Show.STOMP, 2.5, 2.7).show(Show.STOMP, 3, 3.2)),
                big("ready, steady, and all of a hand's breadth", windUp(20, 0.08, 0),
                        moves(6, to(0, 0.35, 0, -20), to(0, 0.35, 0, -30), to(0, 0.35, 0, -30), to(0, 0, 0, 0))
                                .show(Show.WHOOSH, 0, 0.3)),
                move("hop, and a very long rest", hopsAt(0.2, 0, 30).and(sides(40, 0))),
                move("the great turtle twirl", hops(0.16, 10).and(turn(0, 360))),
                open("good day. And, to you, good day", sides(46, -16)),
                big("one jump, as high as a daisy", moves(7, to(0, 0, 0, 22), to(0, 0, 0, 22), to(0, 0.1, 0, -30), to(0, 0, 0, 0))
                        .and(hopsAt(0.26, 18))),
                rare("a turtle that flies", floats()),
                rare("turbo", spin(2).show(Show.WHOOSH, 0, 0.5).show(Show.STARS, 1, 4), doubleTake(60)),
                rare("a little nap", bow(30).show(Show.SNORE, 1, 3), look(0, -25).show(Show.CALL, 0, 1)));
        box("FROG", "*1 *2 3 !4 5 6 7 8",
                open("from lily pad to lily pad", hopSide(0.28, 0.26)),
                move("a look from behind", behind(20, 0.08)),
                move("croak, hop, croak, hop", hopsAt(0.26, 10, 30).with(Act.CROAK, 0, 1).with(Act.CROAK, 2, 3)),
                move("it was a stone all the time", peekaboo(0.28)),
                move("feet left, feet right", stepTouch(0.26)),
                move("after a fly", zigzag(0.22, 0.26)),
                move("so dizzy", dizzy()),
                move("a swamp sway", sway(0.26, 30)),
                big("three leaps to the pond", hopForward(0.34, 0.3).with(Act.LEAP, 0, 2.8)),
                big("wound up like a toy", windUp(30, 0.1, 0.3).show(Show.BOING, 3, 3.4)),
                open("a hop and a croak, a hop and a croak", hopsAt(0.28, 0, 20).with(Act.CROAK, 1, 2).with(Act.CROAK, 3, 4)),
                big("a fly, snap, a fly, snap", sides(52, 0).with(Act.TONGUE, 0.6, 1.5).with(Act.TONGUE, 2.6, 3.5)),
                rare("it says moo", says(Show.MOO)),
                rare("the biggest bubble in the pond", still().with(Act.CROAK).show(Show.BUBBLES),
                        hopsAt(0.3, 0, 20).with(Act.LEAP, 0, 3).show(Show.BUBBLES)));
        box("AXOLOTL", "*1 *2 3 4 5 6 7 8",
                open("a smile to every side", sway(0.26, 34)),
                move("the tail from behind", behind(28, 0.08)),
                move("up the stairs and down again", stairs(0.35).and(waddle(12, 0.05, 1))),
                move("walking along the bottom", stepTouch(0.26)),
                move("gills to the left, gills to the right", ticktock(30, 0.06)),
                move("it follows a bubble", zigzag(0.2, 0.26)),
                move("backwards, smiling", moonwalk(0.3)),
                big("wiggle, wiggle, whee", windUp(34, 0.12, 0.26).and(bob(0.2, 1))),
                big("poor me, no, hello", sway(0.1, 16).with(Act.PLAY_DEAD, 0, 2).and(hopsAt(0.24, 24))),
                big("splish, splash, splosh", hopSide(0.26, 0.24)),
                open("up and down, and a wave with the gills", bob(0.25, 2).and(waddle(26, 0.09, 1))),
                big("three hops to the bubble", hopForward(0.32, 0.24)),
                rare("a swoon full of love", still().with(Act.PLAY_DEAD).show(Show.HEART),
                        waddle(26, 0.09, 2).show(Show.HEART)),
                rare("it says moo", says(Show.MOO)));
        box("SQUID", "*1 2 3 4 6 7 8",
                open("a jellyfish waltz", sway(0.28, 30).and(bob(0.4, 2))),
                move("up the stairs and whoosh", stairs(0.6)),
                move("down the stairs and whoosh", stairs(-0.5)),
                move("eight arms from behind", behind(26, 0.09)),
                open("a clover leaf", clover(0.3).and(bob(0.2, 1))),
                move("tick, tock, tentacle", ticktock(30, 0.08)),
                move("one tide in, one tide out", rock(0.3, 0, 1).and(bob(0.3, 2))),
                big("tickly, ticklier, ticklish", windUp(38, 0.14, 0).and(bob(0.35, 1))),
                big("open, shut, open, shut", bob(0.35, 4)),
                big("the eight-arm cha-cha", chacha(0.26).and(bob(0.2, 2))),
                big("the umbrella in a storm", zigzag(0.22, 0.2).and(bob(0.45, 1))),
                open("a loop with all eight arms", loop(0.3, 0.6)),
                rare("rainbow ink", bob(0.5, 1).show(Show.RAINBOW), sway(0.26, 24).show(Show.RAINBOW)),
                rare("a bubble bath", bob(0.4, 2).show(Show.BUBBLES), spin(1).show(Show.BUBBLES)));
        box("GLOW_SQUID", "*1 2 *3 4 5 6 7 8",
                move("up the stairs with the light on", stairs(0.6)),
                move("into the deep, step by step", stairs(-0.5)),
                open("a firefly's clover", clover(0.3)),
                move("the light behind", behind(26, 0.09)),
                move("a lantern in the wind", sway(0.3, 30).and(bob(0.25, 1))),
                move("blink, blink, blink", ticktock(32, 0.08).and(bob(0.2, 2))),
                big("brighter and brighter", windUp(38, 0.14, 0).show(Show.STARS, 2, 4)),
                big("on, off, on, off", pump(0.45, 2)),
                big("a comet", zigzag(0.24, 0.2).and(bob(0.4, 1))),
                big("the midnight cha-cha", chacha(0.26).and(bob(0.2, 2))),
                open("a loop of light", loop(0.32, 0.62)),
                rare("a sky full of stars", bob(0.5, 1).show(Show.STARS), spin(1).and(bob(0.3, 1)).show(Show.STARS)),
                rare("a heart in the dark", bob(0.3, 1).show(Show.HEART), sway(0.2, 20).show(Show.HEART)));
        box("COD", "*1 2 3 *4 5 6 7 8",
                open("here, no, there", dart(0.26)),
                move("up the stairs and whoosh", stairs(0.4)),
                move("a very plain clover", clover(0.28)),
                move("the tail from behind", behind(34, 0.08)),
                move("tick, tock, cod", ticktock(34, 0.07)),
                move("with the tide", sway(0.28, 30)),
                move("dizzy, as fish get", dizzy()),
                big("the wiggle that grows", windUp(44, 0.12, 0).and(bob(0.25, 1))),
                big("a flying fish, nearly", bob(0.4, 2)),
                big("the cha-cha-cod", chacha(0.26)),
                big("escaped from the net", zigzag(0.24, 0.22).and(bob(0.25, 1))),
                rare("it says moo", says(Show.MOO)),
                open("loop the loop", loop(0.32, 0.6)),
                move("after its own tail", ring(3, 0.14)),
                big("jump, little fish, jump", hopSide(0.3, 0.3)),
                move("such a small cod, and such a big one", shrink(0.36).and(waddle(30, 0.07, 2))),
                big("down it sinks, and it was only joking", stairs(-0.55).show(Show.BUBBLES, 3, 4)),
                move("the shoal went the other way", wrongWay(0.2)),
                rare("fizzy water", bob(0.3, 2).show(Show.BUBBLES), spin(1).show(Show.BUBBLES)));
        box("SALMON", "*1 *2 3 4 5-6 7 8",
                move("up the waterfall, step by step", stairs(0.55)),
                open("against the stream, left, right", dart(0.26)),
                move("the tail from behind", behind(30, 0.09)),
                move("zigzag round the rocks", zigzag(0.24, 0.24)),
                move("resting in the current", sway(0.28, 24)),
                move("a whirlpool, oh", dizzy()),
                move("a clover in the brook", clover(0.28).and(bob(0.2, 1))),
                big("wound up for the big leap", windUp(36, 0.12, 0).and(bob(0.45, 1))),
                big("up, and up, and down it dives", bob(0.55, 1).then(bob(-0.35, 1))),
                big("the river cha-cha", chacha(0.26).and(bob(0.2, 2))),
                open("a loop, only for practice", loop(0.34, 0.65)),
                big("three leaps up the falls", hopForward(0.33, 0.3)),
                rare("a leap through the rainbow", bob(0.6, 1).show(Show.RAINBOW), bob(0.5, 2).show(Show.RAINBOW)),
                rare("it made it, ta-daa", spin(1).and(bob(0.4, 1)).show(Show.STARS),
                        bob(0.3, 2).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)));
        box("TROPICAL_FISH", "1 2 *3 4 5 *6 7 8",
                move("in and out of the coral", dart(0.26)),
                open("a flower in the sea", clover(0.3)),
                move("show me your stripes", behind(36, 0.09)),
                move("up the reef, step by step", stairs(0.4)),
                move("tick, tock, on the reef", ticktock(36, 0.08)),
                move("palm trees in the wind", sway(0.3, 32)),
                move("hide in the coral", peekaboo(0).and(bob(-0.2, 1))),
                big("a party fish winds up", windUp(44, 0.13, 0).and(bob(0.3, 1))),
                big("a wave lifts it up, and up again", bob(0.5, 2)),
                big("the carnival cha-cha", chacha(0.26).and(bob(0.2, 2))),
                big("zigzag, catch me", zigzag(0.24, 0.2).and(bob(0.2, 2))),
                open("a loop round a coral", loop(0.3, 0.5).and(waddle(24, 0.03, 1))),
                rare("confetti in the sea", eight(0.24).show(Show.CONFETTI),
                        bob(0.3, 2).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)),
                rare("fizzy water", clover(0.28).show(Show.BUBBLES), spin(1).show(Show.BUBBLES)));
        box("PUFFERFISH", "*1 2 !3 4 5 6 7 8",
                open("big, small, big, small", bob(0.15, 2).with(Act.PUFF, 0, 1).with(Act.PUFF, 2, 3)),
                move("a balloon on a string", sway(0.28, 20).with(Act.PUFF)),
                move("the prickles from behind", behind(28, 0.08)),
                move("up the stairs, puff, puff", stairs(0.4).with(Act.PUFF, 2, 3.8)),
                open("quick, while it is small", dart(0.26)),
                move("a clover with prickles", clover(0.26)),
                move("tick, tock, puff", ticktock(28, 0.06).with(Act.PUFF, 2.5, 3.8)),
                move("zigzag for beginners", zigzag(0.24, 0.2)),
                big("bigger, bigger, pop", windUp(34, 0.1, 0).with(Act.PUFF, 2, 3.8).show(Show.BUBBLES, 3, 4)),
                big("the smallest cha-cha in the sea", chacha(0.24).and(bob(0.2, 2))),
                big("a bouncing ball", bob(0.35, 4).with(Act.PUFF)),
                open("a puff to the left, a puff to the right", sway(0.3, 26).with(Act.PUFF, 0.4, 1.6).with(Act.PUFF, 2.4, 3.6)),
                rare("it lets the air out", bob(0.2, 1).with(Act.PUFF),
                        zigzag(0.24, 0.2).and(bob(0.35, 2)).show(Show.TOOT, 0, 1).show(Show.BUBBLES, 1, 3), doubleTake(55)),
                rare("a big prickly heart", bob(0.2, 1).with(Act.PUFF).show(Show.HEART),
                        sway(0.2, 18).with(Act.PUFF, 0, 3.5).show(Show.HEART)));
        box("TADPOLE", "*1 2 3 4 5 *6 7 8",
                move("here, there, everywhere", dart(0.26)),
                move("up the stairs, so small", stairs(0.35)),
                move("a tail, and that is all", behind(42, 0.08)),
                move("lost its brothers", doubleTake(65)),
                move("tick, tock, tiddle", ticktock(40, 0.06)),
                open("a clover for luck", clover(0.24)),
                move("no legs, no hurry", sway(0.26, 36)),
                move("zigzag through the weed", zigzag(0.22, 0.22)),
                move("so dizzy", dizzy()),
                big("the tail winds up", windUp(50, 0.1, 0).and(bob(0.25, 1))),
                big("the tiddly cha-cha", chacha(0.26)),
                big("hopping, as it will one day", bob(0.3, 4)),
                open("loop the loop, all tail", loop(0.3, 0.5)),
                move("three times after its tail", ring(3, 0.12)),
                move("smaller than small", shrink(0.36).and(waddle(36, 0.06, 2))),
                big("practising: hop left, hop right", hopSide(0.28, 0.3)),
                move("it swam the wrong way", wrongWay(0.2)),
                rare("a deep, deep ribbit", says(Show.RIBBIT)),
                rare("tiny bubbles", bob(0.25, 2).show(Show.BUBBLES), ring(1, 0.2).show(Show.BUBBLES)));
        box("DOLPHIN", "*1 2 3 4 5 6 7 8",
                open("a wave to the left, a wave to the right", sway(0.32, 32).and(bob(0.3, 2))),
                move("backwards on its tail", back(0.32).and(bow(-50))),
                move("the nose goes round", headRoll(40, 40, 1)),
                move("up the stairs and splash", stairs(0.55)),
                move("the tail from behind", behind(18, 0.1)),
                move("ball on the nose, left, right", ticktock(24, 0.07).and(nod(-30, 1))),
                open("in and out of the waves", rock(0.3, 40, 2).and(bob(0.2, 2))),
                big("a somersault, nearly", bob(0.6, 1).and(rock(0.2, 50, 1))),
                big("laughing out loud", nod(-40, 1).and(waddle(16, 0.08, 2)).show(Show.CALL, 0, 1)
                        .show(Show.CALL, 2, 3)),
                big("through the hoop, and the next one", bob(0.5, 2).and(zigzag(0.2, 0.24))),
                open("a loop, as on the poster", loop(0.35, 0.65)),
                big("a jump for a fish, and for another fish", hopSide(0.3, 0.3)),
                rare("a ring of bubbles", bow(-35).show(Show.BUBBLES), spin(2).show(Show.BUBBLES)),
                rare("the great show, ta-daa", bob(0.6, 1).show(Show.STARS), bow(45).show(Show.CONFETTI)
                        .show(Show.TADA, 0, 0.5)));
        box("NAUTILUS", "*1 2 3 4 5 6 7 8",
                open("puff, puff, puff, backwards", creep(-0.33).and(bob(0.15, 2))),
                move("up the stairs and whoosh", stairs(0.45)),
                move("the stripes from behind", behind(18, 0.1)),
                move("a submarine waltz", sway(0.3, 26).and(bob(0.2, 2))),
                move("tick, tock in the shell", ticktock(26, 0.07)),
                move("periscope up, look round", doubleTake(60).and(bob(0.3, 1))),
                open("a clover on the sea bed", clover(0.3)),
                big("the engine starts", windUp(28, 0.14, 0).and(bob(0.35, 1)).show(Show.BUBBLES, 2, 3.5)),
                big("the cha-cha-shell", chacha(0.26).and(bob(0.2, 2))),
                big("rolling in the waves", rock(0.28, 30, 2).and(bob(0.3, 2))),
                open("round like a wheel", loop(0.3, 0.55)),
                big("bumper boats", hopForward(0.34, 0.28).show(Show.BOING, 2, 2.4)),
                rare("a bubbly burp", hopsAt(0.14, 11).and(look(0, 22)).show(Show.BURP, 1, 1.5)
                        .show(Show.BUBBLES, 1.5, 4), doubleTake(65)),
                rare("all ahead full, ta-daa", spin(1).show(Show.BUBBLES), bob(0.4, 2).show(Show.CONFETTI)
                        .show(Show.TADA, 0, 0.5)));
        box("ZOMBIE_NAUTILUS", "*1 *2 3-4 5 6 7 8",
                move("up it floats, and forgets why", stairs(0.4)),
                move("down, down, asleep, up", stairs(-0.4).and(nod(20, 1))),
                move("weeds from behind", behind(14, 0.1)),
                move("rust goes tick, tock", ticktock(20, 0.07)),
                move("was there something", doubleTake(55)),
                open("a slow clover", clover(0.3).and(nod(14, 1))),
                move("rock-a-bye in the deep", rock(0.28, 24, 1).and(bob(0.2, 1))),
                big("it wakes up, a little more, and more", windUp(26, 0.16, 0).and(bob(0.3, 1))),
                big("the drowsy cha-cha", chacha(0.26)),
                big("a wave picks it up", bob(0.45, 2).and(nod(24, 1))),
                open("a loop in its sleep", loop(0.28, 0.45).and(nod(14, 1))),
                big("fast asleep, and awake with a start", stairs(-0.35).and(hopsAt(0.3, 30)).show(Show.SNORE, 0, 2)),
                rare("snoring bubbles", bow(30).show(Show.SNORE, 0, 2).show(Show.BUBBLES, 2, 4),
                        bob(0.2, 1).show(Show.BUBBLES)),
                rare("it says baa", says(Show.BAA)));
        // ---- in the air ----------------------------------------------------------------------------------------------
        box("BEE", "*1 *2 3 !4 5 6 7 !8",
                open("a clover, what else", clover(0.32)),
                move("from flower to flower", dart(0.26).and(bob(0.15, 2))),
                move("the stripes from behind", behind(30, 0.08)),
                move("up the stairs and bzzz", stairs(0.5)),
                move("tick, tock, honey o'clock", ticktock(32, 0.07)),
                move("a drunken bumble", sway(0.3, 30).and(bob(0.3, 2))),
                move("zigzag home", zigzag(0.24, 0.26)),
                move("too much nectar", dizzy()),
                move("the honey-comb box", boxStep(0.25).and(bob(0.2, 1))),
                big("buzz, buzzer, buzzest", windUp(38, 0.12, 0).and(bob(0.4, 1)).show(Show.BUZZ, 2, 3)),
                open("a loop over the meadow", loop(0.33, 0.6)),
                big("a barrel roll to the left, and to the right", sway(0.34, 20).with(Act.BARREL, 0, 3.6)),
                rare("a heart in the air", eight(0.28).show(Show.HEART), bob(0.3, 1).show(Show.HEART)),
                rare("it says moo", says(Show.MOO)),
                rare("flower rain", clover(0.3).show(Show.PETALS), spin(1).show(Show.PETALS)));
        box("BAT", "*1 2 3 4 *5 6 7 8",
                move("left, right, where am I", dart(0.26).and(bob(-0.15, 2))),
                big("down the stairs and up", stairs(-0.45)),
                move("a clover in the moonlight", clover(0.32)),
                move("the wings from behind", behind(30, 0.09)),
                move("tick, tock, midnight", ticktock(34, 0.08)),
                open("like a leaf in the wind", sway(0.32, 34).and(bob(-0.3, 2))),
                move("boo", peekaboo(0).and(bob(-0.3, 1))),
                move("it flew against something", dizzy()),
                big("flap, flapper, flappest", windUp(42, 0.12, 0).and(bob(-0.35, 1))),
                big("zigzag round the moon", zigzag(0.24, 0.24).and(bob(-0.3, 2))),
                big("the vampire's cha-cha", chacha(0.26).and(bob(-0.15, 2))),
                open("a loop round the moon", loop(0.32, -0.5)),
                // (it needs a beat to fly to where it can hang, and hangs quite still there)
                rare("asleep upside down", waddle(20, 0.05, 1).then(still()).with(Act.NAP, 1, 4).show(Show.SNORE, 1.5, 3.5),
                        moves(5, to(0, 0, 0, 0), to(0, 0, 0, 0), to(0, 0, 0, 0), to(0, 0, 0, 0), to(0.05, 0, 62, 0),
                                to(-0.05, 0, -62, 0), to(0, 0, 0, 0), to(0, 0, 0, 0)).with(Act.NAP, 0, 2)),
                rare("it says woof", says(Show.WOOF)));
        box("ALLAY", "*1 2 3 4 *5 6 7 8",
                open("up the stairs of the castle", stairs(0.45)),
                move("a clover for a wish", clover(0.3).with(Act.FAIRY)),
                move("the little wings from behind", behind(26, 0.08)),
                move("a curtsy to the left, a curtsy to the right", stepTouch(0.28).and(nod(24, 1))),
                move("a leaf in the wind", sway(0.3, 26).and(bob(0.3, 1))),
                move("the music box", ticktock(24, 0.05).with(Act.FAIRY)),
                move("lost something, here, there", doubleTake(60)),
                big("a wish that grows and grows", windUp(32, 0.1, 0).and(bob(0.5, 1)).show(Show.STARS, 2.5, 4)),
                big("the fairy cha-cha", chacha(0.26).and(bob(0.2, 2)).with(Act.FAIRY)),
                big("over the hills", rock(0.28, 25, 1).and(bob(0.4, 2))),
                open("a loop, and not a hair out of place", loop(0.3, 0.55)),
                big("from star to star", hopSide(0.3, 0.3).show(Show.STARS)),
                rare("fairy dust", spin(1).and(bob(0.5, 1)).with(Act.FAIRY).show(Show.STARS),
                        bob(0.25, 2).with(Act.FAIRY).show(Show.STARS)),
                rare("cherry blossom", ring(1, 0.22).with(Act.FAIRY).show(Show.PETALS),
                        bow(35).show(Show.PETALS)));
        box("HAPPY_GHAST", "*1 *2-5 6 7 8",
                open("drifting left, drifting right", sway(0.3, 14).and(bob(0.3, 2))),
                move("a cloud goes upstairs", stairs(0.6)),
                move("and downstairs", stairs(-0.4)),
                move("a giant clover", clover(0.28)),
                move("the biggest back in the world", behind(6, 0.06)),
                move("in with the breeze, out with the breeze", rock(0.3, 0, 1).and(bob(0.25, 1))),
                move("a cloud in a box", boxStep(0.25).and(bob(0.2, 1))),
                move("a deep breath, and out", breathe(0.03).and(bob(0.4, 1))),
                big("a giggle from top to toe", windUp(14, 0.12, 0).and(bob(0.4, 1)).show(Show.CALL, 3, 3.5)),
                big("bouncing on the wind", bob(0.35, 4)),
                big("the cloud cha-cha", chacha(0.24).and(bob(0.3, 1))),
                open("a loop as slow as the moon", loop(0.3, 0.6)),
                open("rocked by the wind", sway(0.34, 20).and(bob(0.25, 1))),
                big("a hop in the sky, and one more", hopSide(0.3, 0.28)),
                rare("a rainbow over the cloud", bob(0.5, 1).show(Show.RAINBOW), sway(0.26, 12).show(Show.RAINBOW)),
                rare("the cloud lets it snow", waddle(8, 0.16, 1).show(Show.SNOW), bob(0.4, 1).show(Show.SNOW)));
        // ---- and one that is no animal in any book -------------------------------------------------------------------
        box("SULFUR_CUBE", "*1 *2 3 4 !5 6 7 8",
                open("boing here, boing there", hopSide(0.28, 0.28).show(Show.BOING, 0, 0.3).show(Show.BOING, 2, 2.3)),
                move("jelly on a plate", waddle(24, 0.08, 2).and(breathe(0.05))),
                move("this side is the back", behind(24, 0.09)),
                move("a box does a box step", boxStep(0.25)),
                move("a cube hides behind itself", peekaboo(0.28)),
                move("tick, tock, wobble", ticktock(30, 0.07)),
                move("sliding on its own slime", slide(0.32).and(breathe(0.03))),
                move("the wibble-wobble", sway(0.26, 34).and(breathe(0.05))),
                big("wibble, wobble, BOING", windUp(32, 0.12, 0.3).show(Show.BOING, 3, 3.4)),
                big("three boings and a slide", hopForward(0.34, 0.3).show(Show.BOING, 0, 0.3).show(Show.BOING, 1, 1.3)
                        .show(Show.BOING, 2, 2.3)),
                open("it melts, and here it is again", shrink(0.36).and(waddle(16, 0.05, 1)).show(Show.BOING, 3, 3.4)),
                big("boing to you, and boing to you", sides(48, 0).and(hops(0.3, 10)).show(Show.BOING, 0, 0.3)
                        .show(Show.BOING, 2, 2.3)),
                rare("a boing that doesn't come down", floats()),
                rare("a jelly full of confetti", breathe(0.07).and(waddle(20, 0.07, 2)).show(Show.CONFETTI, 3, 4),
                        hops(0.28, 10).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)));
    }

    /** For an animal nobody has thought of yet: what every animal can do. */
    private static final List<DancePhrase> GENERAL = box(Dance.GENERAL, "*1 2 !3 4 5 6 7 8",
            open("two steps here, two steps there", stepTouch(0.24)),
            move("tail to the crowd", behind(20, 0.07)),
            move("the cha-cha", chacha(0.24)),
            open("the little box", boxStep(0.22)),
            move("tick, tock", ticktock(26, 0.05)),
            move("who was that", doubleTake(55)),
            big("a wiggle that grows and grows", windUp(26, 0.12, 0.22)),
            big("hop left, hop right", hopSide(0.22, 0.2)),
            open("hello to you, and to you", sides(46, 0)),
            big("three hops to the front", hopForward(0.28, 0.22)),
            rare("a rainbow", sway(0.2, 20).show(Show.RAINBOW), spin(1).show(Show.RAINBOW)),
            rare("ta-daa", spin(1).show(Show.STARS), nod(25, 1).show(Show.CONFETTI).show(Show.TADA, 0, 0.5)));

    /** The box of a kind ({@code EntityType} name), or what every animal can do. */
    static List<DancePhrase> of(String kind) {
        return of(kind, false);
    }

    /** The box of a grown one or a little one of that kind. */
    static List<DancePhrase> of(String kind, boolean baby) {
        List<DancePhrase> own = kind == null ? null : ALL.get(kind);
        return own == null ? GENERAL : baby ? LITTLE.getOrDefault(kind, own) : own;
    }
}
