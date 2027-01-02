package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.BallBand.Sound;
import com.dierks.homecraft.games.castle.BallRules.Colour;
import com.dierks.homecraft.games.castle.BallRules.Event;
import com.dierks.homecraft.games.castle.BallRules.Phase;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.Tune.Voice;
import com.dierks.homecraft.pack.CastleBallArt;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The ball, danced with the feet ({@link BallRules} has its rules, {@link Tune} its music, {@link BallBand} plays it).
 *
 * <p>Three frogs sit on the stage, each with its own instrument: tap one and its tune begins to hum, two couples in gowns
 * waltz round the floor, and a tile glows with a pair of dancing shoes on it. Whoever stands on it dances: every right step
 * plays the next phrase of the tune and lights one of the chandelier's twelve lamps. On the turtle the next tile always
 * glows. On the rabbit and the fox an eye opens over the frog, "look", and flies to the next few tiles, one by one, each
 * with the note its phrase begins with; and then the shoes hang over the frog: "your turn". A wrong tile only boops, and
 * what is left is shown again; a tap on the frog shows it again too, but on the fox that costs one of the three bells that
 * hang over it. That it does is said by a third picture beside the shoes, an eye with an arrow round it. When all lamps are lit the middle turns to gold, and a
 * step on it is the finale: the end of the tune once more with bells, petals, colours running round the floor, and at the
 * last chord everybody bows to whoever danced.
 *
 * <p>Two pictures say all one needs, and each only ever one thing: <b>the shoes</b> stand where somebody is to step, and
 * <b>the eye</b> is where there is something to see. The shoes come hopping to their tile, from the frog or from the feet they are
 * for, so a tile behind somebody's back is found; while nobody comes they do so again every few seconds. (What glows here is
 * no secret: hidden things are the hunt's.)
 *
 * <p>For two, hers are pink with a heart and his are blue with a star, turned about the middle of the floor: she goes one
 * way and he the other. A tile that is right stays lit under whoever got there first, until both are.
 *
 * <p>When everybody has run off in the middle of it the couples go and the music ends; whoever comes back finds the lamps lit
 * that were, and is shown what is next.
 *
 * <p>With no ball on, the floor is there to play with: a tile glows under every foot and sounds a note of its own.
 */
final class RoyalBall implements CastleRoom {

    static final String FROG = "frog:";
    /** A tap on one of the couples, and one on the dance floor. */
    static final String DANCER = "dancer:";
    static final String FLOOR = "floor";
    /** The couples' ring: so far from the middle of the floor, clear of the stage, the walls and the hostess. */
    static final double RING = 6.1;
    /** Bars to go once round it; half a turn a bar. */
    private static final double ROUND = 22;
    /** Half of the way between two who waltz. */
    private static final double APART = 0.43;
    /** From the last chord until the couples go (ticks). */
    static final int BOWING = 110;
    /** The chandelier's foot over the floor, and where it hangs: before the stage, where everybody on the floor sees it. */
    private static final double HANGS = 5.6;
    private static final double BEFORE = 6.2;
    /** Its chain, up to the ceiling. */
    private static final double CHAIN = 2.2;
    private static final double FROG_SIZE = 1.9;
    /** Over a frog: where its picture hangs. */
    private static final double SIGN = 1.75;
    /** Two pictures over a frog: each so far to its side. */
    private static final double ASIDE = 0.42;
    /** The fox's bells, over that picture. */
    private static final double BELLS_UP = 0.95;
    /** A tap on that picture is a tap on its frog. */
    static final double TAP_HIGH = 2.7;
    /** The eye over a tile that is shown. */
    private static final double EYE = 0.95;
    /** From a step until the next pattern may begin, and until the turtle's next tile may glow (ticks). */
    private static final int BREATH = 10;
    private static final int BREATH_EASY = 16;
    /** The shoes hop so far, in so many ticks. */
    private static final double HOP = 1.6;
    private static final int HOP_TICKS = 9;
    /** Nobody has come to a glowing tile for so long: the shoes come for them again. */
    static final int INVITE = 160;
    /** Somebody who moved less than this since a moment ago stands still. */
    private static final double STILL = 0.25;
    /** The notes of the nine tiles when nobody dances: five of the scale, over and over, so any two sound well. */
    private static final int[] SCALE = {57, 60, 62, 65, 67, 69, 72, 74, 77};

    /**
     * The couples, two at a ball, and other two at the next: a lady in a gown (the even ones), a gentleman in the suit that
     * goes with it. No capes: they waltz too close for that. Whoever has the pack sees eight people with faces and hair of
     * their own ({@code people.CastlePeople}) in the same clothes.
     */
    static final List<List<Body>> DANCERS = List.of(
            List.of(Body.person("noor", "dress_blue", "tiara_silver", "shoes_glass").known("ball_blue"),
                    Body.gentleman("kai", "suit_midnight", "hat_top", "shoes_spats").known("ball_midnight"),
                    Body.person("zuri", "dress_pink", "crown_gold", "shoes_ruby").known("ball_pink"),
                    Body.gentleman("efe", "suit_rose", "shoes_patent").known("ball_rose")),
            List.of(Body.person("alex", "dress_yellow", "crown_flower", "shoes_gold").known("ball_yellow"),
                    Body.gentleman("steve", "suit_dinner", "shoes_patent").known("ball_dinner"),
                    Body.person("ari", "dress_rainbow", "tiara_star", "shoes_ruby").known("ball_rainbow"),
                    Body.gentleman("kai", "suit_rainbow", "hat_straw", "shoes_brogue").known("ball_straw")));
    private static final int COUPLED = 4;

    private final CastleKit kit;
    private final CastleSet set;
    private final BallRules rules;
    private final BallBand band = new BallBand();
    private final LevelStand stand;
    /** How hard this ball is, as it began; {@code null} while there is none. */
    private CastleLevels.Round round;

    /** The frog that plays, or -1; and which ball this is, so nothing meant for the last one touches the next. */
    private int frog = -1;
    private int ball;
    /** How often couples have come: they take turns from one ball to the next, and from one visit to the next. */
    private int turns;
    /** Who tapped the frog, and everybody who has danced or tapped it since. */
    private UUID caller;
    private final Set<UUID> part = new HashSet<>();
    /** What is being shown: these steps, the one it is at (or one of the two below), and ticks since that. */
    private List<Integer> showing = List.of();
    private int showAt = WAITS;
    private int showTick;
    private static final int WAITS = -2;
    /** The eye has opened over the frog; with the next bar it flies. */
    private static final int LOOK = -1;
    /** A chime for a tile that is shown while the music plays, with this tick's notes. */
    private boolean chime;
    /** Shoes on their way, and how long those that have come stand there with nobody in them. */
    private final Map<Colour, Lead> leads = new EnumMap<>(Colour.class);
    private final Map<Colour, Integer> alone = new EnumMap<>(Colour.class);
    /** Where somebody was when they last moved. */
    private final Map<UUID, Spot> anchors = new HashMap<>();
    /** Who heard the frogs already, and how often they still croak for the others. */
    private final Set<UUID> greeted = new HashSet<>();
    private int croaks;
    /** The finale: the beats danced through, and the ticks since the bow (-1: not yet). */
    private int wave;
    private int bowed = -1;
    private int ticks;
    private int seconds;
    /** The tile each player stood on last, or -1. */
    private final Map<UUID, Integer> feet = new HashMap<>();
    /** Which way a coloured tile was turned when it was lit, and which tile that was. */
    private final Map<Colour, Spot> lit = new EnumMap<>(Colour.class);
    private Spot gold;
    /** How often each tile flashed, so an older flash doesn't put out a newer one. */
    private final Map<Integer, Integer> flashes = new HashMap<>();

    RoyalBall(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
        this.rules = new BallRules(kit.random());
        this.stand = new LevelStand(kit, set, CastleActivity.BALL);
        kit.taps().answer(FROG, tap -> frog(tap.player(), tap.number()));
        kit.taps().answer(DANCER, tap -> dancer(tap.number()));
        kit.taps().answer(FLOOR, tap -> tapped(tap.player()));
    }

    @Override
    public CastleActivity activity() {
        return CastleActivity.BALL;
    }

    /** The dancing animals have the floor in between; {@code null} where there are none. */
    private AnimalShow show;

    void show(AnimalShow animals) {
        show = animals;
    }

    /** Whether the floor is free: no ball is on, and none waits for whoever left it. */
    boolean rests() {
        return rules.phase() == Phase.REST;
    }

    /** Whether the animals may have the floor: it is free, or nobody has danced a step of this ball yet (small hands tap frogs). */
    boolean yields() {
        return rests() || !rules.asleep() && rules.step() == 0;
    }

    /** They come: a ball that was only called for is over. */
    void gives() {
        if (!rests()) {
            goodbye();
            over();
        }
    }

    /** What is still to be danced first: the frog that plays hops, and the shoes come from it once more. */
    void calls() {
        Figure f = frog < 0 ? null : set.figures().get(name(frog));
        if (f != null && rules.playing() && !rules.asleep()) {
            f.hop(2);
            croak(frog, 1.3);
            if (rules.phase() != Phase.SHOW) {
                come(seat(frog).plus(0, 1, 0.8));
            }
        }
    }

    /** After a ball there is more to see. */
    private void invites() {
        if (show != null) {
            show.invites();
        }
    }

    private boolean animals() {
        return show != null && show.on();
    }

    /** The animals begin: nothing over the frogs says "tap me". */
    void hush() {
        signs();
    }

    /** A frog plays for them. */
    void plays(int n) {
        Figure f = set.figures().get(name(n));
        if (f != null) {
            f.hop(1);
            set.props().bounce("plays." + n);
        }
    }

    /** The finale, up to the last bow. */
    @Override
    public boolean busy() {
        return rules.phase() == Phase.FINALE;
    }

    /** For the tests. */
    BallRules rules() {
        return rules;
    }

    BallBand band() {
        return band;
    }

    // ---- places ----------------------------------------------------------------------------------------------------------------

    private static final int WIDE = 3;

    /** The middle of a tile, its picture upright for somebody at the south. */
    Spot tile(int n) {
        Cell c = kit.site().tiles().get(n);
        return new Spot(c.x() + WIDE / 2.0, c.y(), c.z() + WIDE / 2.0, 0, 0);
    }

    /** The tile somebody stands on, or -1: a hand's breadth at its edge belongs to nobody. */
    int tileAt(Spot at) {
        Cell c = kit.site().tiles().get(0);
        double x = (at.x() - c.x()) / WIDE;
        double z = (at.z() - c.z()) / WIDE;
        double edge = 0.07;
        if (x < 0 || z < 0 || x >= 3 || z >= 3 || at.y() < c.y() - 0.6 || at.y() > c.y() + 2.6
                || x % 1 < edge || x % 1 > 1 - edge || z % 1 < edge || z % 1 > 1 - edge) {
            return -1;
        }
        return (int) x + 3 * (int) z;
    }

    private Spot seat(int n) {
        Cell c = kit.site().frogs().get(n);
        return new Spot(c.x() + 0.5, c.y() - 0.5, c.z() + 0.4, 0, 0); // the stage is half a block high
    }

    private Spot chandelier() {
        return kit.site().spot("waltz").plus(0, HANGS, -BEFORE).turned(0);
    }

    private Spot lamp(int n) {
        double[] at = CastleBallArt.lamp(n);
        return chandelier().plus(at[0], at[1], at[2]);
    }

    private static String name(int n) {
        return "frog." + n;
    }

    private Spot sign(int n) {
        return seat(n).plus(0, SIGN, 0);
    }

    private Tune tune() {
        return Tune.ALL.get(Math.max(0, frog));
    }

    // ---- the frogs --------------------------------------------------------------------------------------------------------------

    private static Body body(int n) {
        return Body.animal(EntityType.FROG, FROG_SIZE).with(e -> {
            if (e instanceof Frog f) {
                f.setVariant(n == 0 ? Frog.Variant.COLD : n == 1 ? Frog.Variant.TEMPERATE : Frog.Variant.WARM);
            }
        });
    }

    /** They are always there, on their lily pads, each with its instrument; a tap on that is a tap on its frog. */
    private void frogs() {
        for (int n = 0; n < Tune.ALL.size(); n++) {
            Spot at = seat(n);
            set.props().put("lily." + n, Prop.art("castle_lily", at.plus(0, 0.01, 0)).scale(0.95));
            if (set.figures().get(name(n)) == null) {
                Figure f = set.figures().add(name(n), body(n), at.plus(0, 0.09, 0)).tap(FROG + n, 1.6, TAP_HIGH);
                f.wear(n == 0 ? "castle_top_hat" : n == 1 ? "castle_crown" : "castle_bow", 0.9, 0.16, n == 1 ? 0.85 : 0.72);
            }
            set.props().put("plays." + n, switch (n) {
                case 0 -> Prop.art("castle_pipes", at.plus(1.15, 0, 0.35).turned(-12)).scale(0.8);
                case 1 -> Prop.art("castle_harp", at.plus(1.15, 0, 0.1).turned(-12)).scale(1);
                default -> Prop.art("castle_xylophone", at.plus(0, 0, 1.02)).scale(0.95);
            });
            set.props().tap("plays.tap." + n, n == 2 ? at.plus(0, 0, 1.02) : at.plus(1.2, 0, 0.2), n == 2 ? 1.1 : 0.75,
                    n == 2 ? 0.8 : 1.5, FROG + n);
        }
    }

    /**
     * A picture over each frog: its note while they wait for somebody to choose; then the shoes over the one that plays, for
     * as long as somebody is to step somewhere. While there is something to see the eye is there instead ({@link #look}),
     * and until that begins the frog just plays.
     */
    private void signs() {
        Phase phase = rules.asleep() ? Phase.REST : rules.phase();
        boolean shows = phase == Phase.SHOW && !rules.single();
        for (int n = 0; n < Tune.ALL.size(); n++) {
            String art = animals() ? null : phase == Phase.REST ? "castle_note" : n != frog || shows && showAt >= LOOK ? null
                    : shows || phase == Phase.FINALE ? "castle_note"
                    : rules.dancer(Colour.BLUE) != null && !rules.two() ? "castle_shoes_blue" : "castle_shoes_pink";
            if (art == null) {
                set.props().take("sign." + n);
            } else {
                boolean asks = n == frog && rules.asks();
                set.props().put("sign." + n, Prop.art(art, sign(n)).shift(asks ? -ASIDE : 0, 0, 0)
                        .scale(art.equals("castle_note") ? 0.62 : asks ? 0.8 : 0.95).upright().light(15));
            }
        }
        if (rules.asks() && !rules.asleep()) { // tap me, and you see it once more
            set.props().grow("again", Prop.art("castle_again", sign(frog)).shift(ASIDE, 0, 0).scale(0.7).upright().light(15));
        } else {
            set.props().take("again");
        }
    }

    private void croak(int n, double pitch) {
        kit.stage().sound(seat(n), "entity.frog.ambient", 0.9, pitch);
    }

    private void frog(Player p, int n) {
        if (n < 0 || n >= Tune.ALL.size()) {
            return;
        }
        Figure f = set.figures().get(name(n));
        if (f != null) {
            f.hop(1);
        }
        croak(n, 1 + 0.2 * n);
        Phase phase = rules.phase();
        if (rules.asleep() || animals()) {
            return; // tapped through the door: come in; and for the animals it plays already
        }
        if (phase == Phase.REST || n != frog && rules.step() == 0 && phase != Phase.FINALE) {
            begin(p, n);
        } else if (n == frog) { // where was it?
            if (phase == Phase.CALL) {
                caller = p.getUniqueId();
                call(); // nobody has danced yet: as it is chosen now
                medal();
            }
            int bells = rules.bells();
            boolean asks = rules.level() != SkillLevel.HARD || !helpers().contains(p.getUniqueId()); // a small hand likes frogs
            BallRules.What what = asks ? rules.again() : null;
            bells(bells);
            if (what == BallRules.What.SHOW) {
                show();
            } else if (asks && phase == Phase.DANCE && rules.level() == SkillLevel.HARD) {
                kit.stage().sound(seat(n), "block.note_block.basedrum", 0.8, 0.7); // a dull tock: there is no bell left
            } else {
                come(seat(n).plus(0, 1, 0.8));
            }
            floor();
            signs();
            set.props().bounce("sign." + n);
        } else if (f != null) { // after this one
            f.shake();
            Figure plays = set.figures().get(name(frog));
            if (plays != null) {
                set.after(10, () -> plays.hop(2));
            }
        }
    }

    /** Dancers are asked for: how hard it is, for everybody, and how long. */
    private void call() {
        round = kit.levels().begin(CastleActivity.BALL);
        List<UUID> here = kit.visitors(Area.BALLROOM).stream().map(Player::getUniqueId).toList();
        rules.call(round.level(), here.size(), kit.levels().little(CastleActivity.BALL, round.level(), here));
        part.add(caller);
    }

    /** Who only helps in the fox's ball ({@link CastleLevels#helper}). */
    private Set<UUID> helpers() {
        if (round == null || rules.level() != SkillLevel.HARD) {
            return Set.of();
        }
        List<UUID> here = kit.visitors(Area.BALLROOM).stream().map(Player::getUniqueId).toList();
        Set<UUID> out = new HashSet<>(here);
        out.removeIf(id -> !kit.levels().helper(id, round, here));
        return out;
    }

    /** The fox's bells over the frog that plays, dark ones lying down; there were {@code before} a moment ago. */
    private void bells(int before) {
        for (int i = 0; i < BallRules.BELLS; i++) {
            String name = "bell." + i;
            if (frog < 0 || rules.level() != SkillLevel.HARD || !rules.playing() || rules.asleep()) {
                set.props().take(name);
                continue;
            }
            boolean up = i < rules.bells();
            set.props().put(name, Prop.art("castle_bell", sign(frog).plus(0, BELLS_UP, 0)).shift((1 - i) * 0.42, 0, 0).scale(up ? 0.6 : 0.4)
                    .upright().light(up ? 15 : 3));
            if (rules.bells() < before) {
                set.props().bounce(name);
            }
        }
        if (rules.bells() < before) {
            kit.stage().sound(seat(Math.max(0, frog)), "block.bell.use", 0.8, 1.3);
        }
    }

    /** How hard this ball is, for everybody to see: the animal on the stage, beside the frog that plays. */
    private void medal() {
        if (rules.phase() == Phase.REST || rules.asleep()) {
            set.props().take("medal");
        } else {
            set.props().put("medal", Prop.art(LevelStand.art(rules.level()), seat(frog).plus(-1, 0, 0.3)).scale(0.7).upright()
                    .light(15));
        }
    }

    /** A tap on a frog: its tune hums, the couples come, and the shoes hop from the frog to where it begins. */
    private void begin(Player p, int n) {
        boolean going = rules.phase() != Phase.REST;
        ball++;
        frog = n;
        caller = p.getUniqueId();
        clearFloor();
        set.props().takeAll("lamp.");
        rules.rest();
        part.clear();
        call();
        if (!going) { // small hands try all three frogs: that is one ball, not three that were left
            kit.story().begins(CastleActivity.BALL, rules.level(), part);
        }
        band.begin(tune());
        kit.stage().sparkle(seat(n).plus(0, 1.6, 0), Particle.NOTE, 4, 0.4, 0);
        if (!going) {
            couples();
        }
        tapsOnTheFloor();
        come(seat(n).plus(0, 1, 0.8));
        floor();
        signs();
        medal();
        bells(rules.bells());
    }

    private void tapsOnTheFloor() {
        set.props().tap("floor.tap", tile(BallRules.MIDDLE), 3 * WIDE, 0.35, FLOOR);
    }

    // ---- the couples ------------------------------------------------------------------------------------------------------------

    private void couples() {
        List<Body> now = DANCERS.get(turns++ % DANCERS.size());
        for (int i = 0; i < COUPLED; i++) {
            Spot at = waltz(i, 0);
            set.figures().add("dancer." + i, now.get(i), at).tap(DANCER + i, 0.8, 1.95);
            kit.stage().sparkle(at.plus(0, 1, 0), Particle.CHERRY_LEAVES, 12, 0.4, 0);
        }
    }

    /**
     * Where dancer {@code i} is after so many bars: two by two face to face, turning half round with the sun every bar,
     * while the pair goes round the floor against it, as a waltz goes; and up a little on the second beat.
     */
    Spot waltz(int i, double bars) {
        double way = Math.PI * 2 * bars / ROUND + (i / 2) * Math.PI + 0.6;
        double turn = Math.PI * bars + (i % 2) * Math.PI + (i / 2) * 0.9;
        double up = 0.07 * Math.sin(Math.PI * (bars % 1));
        Spot middle = kit.site().spot("waltz").plus(Math.cos(way) * RING, up, -Math.sin(way) * RING);
        return middle.plus(Math.cos(turn) * APART, 0, Math.sin(turn) * APART).facing(middle);
    }

    /** Somebody taps one of them: a curtsey in the middle of the waltz. */
    private void dancer(int i) {
        Figure f = set.figures().get("dancer." + i);
        if (f != null) {
            f.bow();
            boolean lady = i % 2 == 0;
            kit.stage().sound(f.at(), lady ? "block.note_block.bell" : "block.note_block.harp", lady ? 0.6 : 0.9,
                    lady ? 1.2 + 0.1 * i : 0.9);
            kit.stage().sparkle(f.at().plus(0, 2.1, 0), Particle.HEART, 1, 0.2, 0);
        }
    }

    private void waltzing() {
        double bars = band.bars();
        for (int i = 0; i < COUPLED; i++) {
            Figure f = set.figures().get("dancer." + i);
            if (f != null) {
                f.place(waltz(i, bars));
            }
        }
    }

    private void goodbye() {
        for (int i = 0; i < COUPLED; i++) {
            Figure f = set.figures().get("dancer." + i);
            if (f != null) {
                kit.stage().sparkle(f.at().plus(0, 1, 0), Particle.CHERRY_LEAVES, 16, 0.5, 0);
                set.figures().remove("dancer." + i);
            }
        }
    }

    // ---- the music ----------------------------------------------------------------------------------------------------------------

    /** Hall and garden hear it a little, the nearer the more; in the room it is the same everywhere. */
    static final double FAR = 28;

    private void hear(Sound s) {
        hear(s.voice().sound(), s.volume(), s.voice().pitch(s.note()));
    }

    void hear(String sound, double volume, double pitch) {
        Spot from = kit.site().spot("waltz");
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            if (at == null) {
                continue;
            }
            double loud = kit.site().area(at.x(), at.y(), at.z()) == Area.BALLROOM ? 1
                    : 0.45 * (1 - (at.from(from) + 2 * Math.abs(at.y() - from.y())) / FAR);
            if (loud > 0.03) {
                kit.stage().sound(p, sound, volume * loud, pitch);
            }
        }
    }

    // ---- every tick -----------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        ticks++;
        Map<UUID, Integer> room = new HashMap<>();
        Set<UUID> moving = new HashSet<>();
        for (Player p : kit.visitors(Area.BALLROOM)) {
            Spot at = kit.stage().where(p);
            room.put(p.getUniqueId(), tileAt(at));
            Spot was = anchors.get(p.getUniqueId());
            if (was == null || was.from(at) > STILL) {
                anchors.put(p.getUniqueId(), at);
                moving.add(p.getUniqueId());
            }
        }
        anchors.keySet().retainAll(room.keySet());
        feet(room);
        if (rules.phase() == Phase.REST) {
            return;
        }
        rules.helpers(helpers());
        int bells = rules.bells();
        SkillLevel level = rules.level();
        List<Event> events = rules.tick(room, moving);
        if (rules.bells() != bells || rules.level() != level) { // a mistake, on the fox
            bells(rules.level() == level ? bells : 0);
            medal();
        }
        for (Event e : events) {
            happened(e, room);
        }
        if (rules.asleep()) {
            return;
        }
        if (rules.phase() == Phase.SHOW) {
            shows(); // before the band plays, so a tile lights with the first beat of its bar
        }
        band.tick().forEach(this::hear);
        if (chime) {
            chime = false;
            hear(new Sound(Voice.CHIME, band.ping().note(), 0.35));
        }
        if (rules.phase() == Phase.REST) {
            return;
        }
        if (band.downbeat()) {
            Figure f = set.figures().get(name(frog));
            if (f != null) {
                f.hop(1);
            }
            if (rules.phase() == Phase.SHOW && !rules.single()) {
                set.props().bounce("sign." + frog);
            }
            set.props().bounce("again");
            for (Colour c : Colour.values()) {
                if (!leads.containsKey(c)) {
                    set.props().bounce("shoes." + id(c));
                }
                if (rules.phase() == Phase.CALL && rules.there(c)) { // right so: the other one may come
                    set.props().bounce("go." + id(c));
                }
            }
        }
        coming();
        if (rules.phase() == Phase.FINALE) {
            finale();
        } else {
            waltzing();
        }
    }

    /** With no ball on, a frog croaks for whoever comes in, and then only this often (seconds, even). */
    static final int CROAK = 20;

    @Override
    public void second() {
        seconds++;
        Spot hang = chandelier();
        set.props().put("chandelier", Prop.art("castle_chandelier", hang).scale(CastleBallArt.CHANDELIER_SCALE).light(13));
        for (int i = 0; i < 2; i++) {
            set.props().put("chain." + i, Prop.art("castle_chain", hang.plus(0, 3 + i * CHAIN, 0)).scale(CHAIN / 2).light(13));
        }
        frogs();
        signs();
        stand.second(kit.site().spot("waltz").plus(-7.9, 0, 0.1).turned(-90));
        medal();
        List<Player> here = kit.visitors(Area.BALLROOM);
        List<UUID> ids = here.stream().map(Player::getUniqueId).toList();
        greeted.retainAll(ids);
        if (greeted.addAll(ids)) { // somebody new: each says it once
            croaks = Tune.ALL.size();
        }
        story();
        if (rules.phase() == Phase.REST || rules.asleep()) {
            if (seconds % 2 == 0 && !here.isEmpty() && !animals()) { // one after the other: choose me
                int n = seconds / 2 % Tune.ALL.size();
                Figure f = set.figures().get(name(n));
                if (f != null) {
                    f.hop(1);
                    set.props().bounce("sign." + n);
                    if (croaks > 0 || seconds % CROAK == 0) {
                        croaks--;
                        kit.stage().sound(seat(n), "entity.frog.ambient", 0.35, 1 + 0.2 * n);
                    }
                }
            }
            return;
        }
        if (round != null && rules.playing()) {
            rules.gentler(kit.levels().now(round));
        }
        bells(rules.bells());
        for (int n = 0; n < lamps(rules.step()); n++) {
            set.props().put("lamp." + n, light(n));
        }
        if (rules.phase() == Phase.GOLD && seconds % 2 == 0) {
            kit.stage().sparkle(tile(BallRules.MIDDLE).plus(0, 0.5, 0), Particle.END_ROD, 5, 0.9, 0.01);
        }
        floor();
    }

    /** So many of the chandelier's lamps are lit after so many steps: all of them after the last. */
    private int lamps(int steps) {
        return steps * BallRules.STEPS / rules.steps();
    }

    /** How far it is, for the grown-ups' list and for whoever offers to go on with it. */
    private void story() {
        for (Colour c : Colour.values()) {
            if (rules.dancer(c) != null && player(rules.dancer(c)) != null) {
                part.add(rules.dancer(c));
            }
        }
        if (rules.phase() != Phase.REST) {
            String at = rules.phase() == Phase.GOLD ? "before the golden tile" : rules.step() == 0 ? "before the first step"
                    : "at step " + (rules.step() + 1) + " of " + rules.steps();
            kit.story().goes(CastleActivity.BALL, rules.level(), part, at, !kit.visitors(Area.BALLROOM).isEmpty());
        }
    }

    private Prop light(int n) {
        return Prop.art("castle_lamp", lamp(n)).scale(CastleBallArt.LAMP_SCALE).light(15);
    }

    // ---- what happens -----------------------------------------------------------------------------------------------------------------

    private void happened(Event e, Map<UUID, Integer> room) {
        switch (e.what()) {
            case BEGIN -> {
                hear(band.ping());
                croak(frog, 1.3);
                flash(e.tile(), id(rules.colour(e.who())), 14);
            }
            case THERE -> hear(new Sound(Voice.CHIME, band.ping().note(), 0.4));
            case STEP -> step(room);
            case WRONG -> { // a boop, and nothing is lost
                kit.stage().sound(tile(e.tile()), "block.note_block.bass", 0.9, 0.8);
                set.after(3, () -> kit.stage().sound(tile(e.tile()), "block.note_block.bass", 0.9, 0.6));
                flash(e.tile(), "grey", 14);
                Figure f = set.figures().get(name(frog));
                if (f != null) {
                    f.shake();
                }
                croak(frog, 0.7);
            }
            case HELP -> hear(band.ping()); // and the shoes come
            case SHOW -> show();
            case JOINED -> {
                hear(band.ping());
                Player p = player(e.who());
                if (p != null) {
                    kit.stage().sparkle(kit.stage().where(p).plus(0, 2.1, 0), Particle.HEART, 3, 0.3, 0);
                }
            }
            case GONE -> {
            }
            case GOLD -> {
                if (round != null) {
                    kit.levels().over(round); // what is tapped from now on is for the next one
                }
                bells(rules.bells());
                kit.stage().sound(tile(BallRules.MIDDLE), "block.amethyst_block.chime", 1, 1.2);
                kit.stage().sparkle(tile(BallRules.MIDDLE).plus(0, 0.6, 0), Particle.END_ROD, 14, 0.9, 0.02);
            }
            case FINISHED -> finished();
            case ENDED -> {
                goodbye();
                over();
                invites();
            }
            case ASLEEP -> {
                if (part.isEmpty()) { // whoever danced has gone home: it waits for nobody
                    goodbye();
                    over();
                } else {
                    sleep();
                }
            }
            case AWAKE -> wake();
        }
        floor();
        signs();
    }

    private Player player(UUID id) {
        for (Player p : kit.visitors()) {
            if (p.getUniqueId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** A right step: the next phrase, the next lamp, and the tile shines. */
    private void step(Map<UUID, Integer> room) {
        int n = rules.step() - 1;
        hear(band.ping());
        band.play(n);
        for (int k = lamps(n); k < lamps(n + 1); k++) {
            set.props().grow("lamp." + k, light(k));
            kit.stage().sparkle(lamp(k).plus(0, 0.4, 0), Particle.END_ROD, 5, 0.15, 0.02);
        }
        for (Colour c : Colour.values()) {
            UUID who = rules.dancer(c);
            int on = who == null ? -1 : room.getOrDefault(who, -1);
            if (on >= 0) {
                flash(on, id(c), 14);
                kit.stage().sparkle(tile(on).plus(0, 0.3, 0), Particle.CHERRY_LEAVES, 6, 0.7, 0);
            }
        }
    }

    // ---- the floor ---------------------------------------------------------------------------------------------------------------------

    private static String id(Colour c) {
        return c.name().toLowerCase(Locale.ROOT);
    }

    /** Coloured tiles that lie over one another never flicker: each kind has its own height. */
    private Prop glow(String colour, Spot at) {
        double up = switch (colour) {
            case "white" -> 0.004;
            case "grey" -> 0.016;
            case "blue" -> 0.028;
            case "pink" -> 0.034;
            default -> 0.04;
        };
        return Prop.art("castle_tile_" + colour, at.plus(0, up, 0)).light(15);
    }

    /** Turned to whoever it is for, by quarters. */
    private Spot turned(int tile, Colour c) {
        Spot at = tile(tile);
        Spot was = lit.get(c);
        if (was != null && was.x() == at.x() && was.z() == at.z()) {
            return was;
        }
        UUID id = rules.dancer(c);
        Player p = id == null ? null : player(id);
        Spot from = p == null ? kit.site().spot("waltz").plus(0, 0, -9) : kit.stage().where(p);
        Spot now = at.turned(Math.rint(at.facing(from).yaw() / 90) * 90);
        lit.put(c, now);
        return now;
    }

    /** Where somebody of this colour is to step now, or -1. */
    private int wanted(Colour c) {
        Phase phase = rules.phase();
        int start = rules.start(c);
        return start >= 0 ? start : phase == Phase.GOLD || phase == Phase.DANCE && (rules.glows(c) || rules.there(c))
                ? rules.target(c) : -1;
    }

    /** Who sees that: a place that is still open is only for those who don't dance yet. */
    private Predicate<Player> whom(Colour c) {
        return p -> rules.phase() == Phase.CALL || rules.dancer(c) != null || rules.colour(p.getUniqueId()) == null;
    }

    /** What glows until somebody steps on it, as the rules have it now, and the shoes on it until they do. */
    private void floor() {
        if (rules.asleep()) {
            return;
        }
        for (Colour c : Colour.values()) {
            int at = wanted(c);
            boolean there = rules.there(c);
            boolean golden = rules.phase() == Phase.GOLD;
            String go = "go." + id(c);
            if (at < 0 || there) {
                set.props().take("shoes." + id(c));
                leads.remove(c);
                alone.remove(c);
            }
            if (at < 0 || golden) {
                set.props().take(go);
            }
            if (at < 0) {
                continue;
            }
            Spot spot = golden ? turnedGold() : turned(at, c);
            if (!golden) {
                if (!set.props().has(go)) {
                    kit.stage().sparkle(spot.plus(0, 0.3, 0), Particle.END_ROD, 4, 0.8, 0.01);
                }
                set.props().put(go, glow(id(c), spot).only(whom(c)));
            }
            if (!there) {
                stands(c, golden && rules.two() ? beside(spot, c == Colour.PINK ? 0.75 : -0.75) : spot);
            }
        }
        if (rules.phase() == Phase.GOLD || rules.phase() == Phase.FINALE) {
            set.props().put("go.gold", glow("gold", turnedGold()));
        } else {
            set.props().take("go.gold");
        }
    }

    /** So far to one side of a spot. */
    private static Spot beside(Spot at, double side) {
        Spot s = at.turned(at.yaw() + 90).ahead(side, 0);
        return new Spot(s.x(), s.y(), s.z(), at.yaw(), 0);
    }

    // ---- the shoes ---------------------------------------------------------------------------------------------------------------------

    /** Shoes on their way to a tile. */
    private static final class Lead {
        final Spot from;
        final Spot to;
        final int hops;
        int tick;

        Lead(Spot from, Spot to) {
            this.from = from;
            this.to = to;
            this.hops = Math.max(1, (int) Math.round(from.from(to) / HOP));
        }

        /** Where they are, toes ahead. */
        Spot at() {
            double k = (double) tick / (hops * HOP_TICKS);
            double up = 0.4 * Math.sin(Math.PI * (k * hops % 1));
            return new Spot(from.x() + (to.x() - from.x()) * k, from.y() + (to.y() - from.y()) * k + up + 0.1,
                    from.z() + (to.z() - from.z()) * k, from.facing(to).yaw(), 0);
        }
    }

    /** The shoes stand on this tile, or are on their way: when it is a new one, from the feet they are for. */
    private void stands(Colour c, Spot spot) {
        Spot at = spot.turned(spot.yaw() + 180);
        Lead lead = leads.get(c);
        Prop was = set.props().get("shoes." + id(c));
        boolean here = was != null && was.at().from(at) < 0.01;
        if (lead != null && lead.to.from(at) < 0.01) {
            return; // they come
        }
        if (here) {
            set.props().put("shoes." + id(c), shoes(c, at, whom(c)));
        } else {
            lead(c, whose(c), at);
        }
    }

    private void lead(Colour c, Spot from, Spot to) {
        leads.remove(c);
        alone.put(c, 0);
        if (from == null || from.from(to) < 1) {
            set.props().put("shoes." + id(c), shoes(c, to, whom(c)));
            return;
        }
        Lead lead = new Lead(from, to);
        leads.put(c, lead);
        set.props().take("shoes." + id(c));
        set.props().put("shoes." + id(c), shoes(c, lead.at().plus(0, -0.1, 0), whom(c)));
    }

    /** Whoever steps nowhere yet is shown the way again, from here. */
    private void come(Spot from) {
        for (Colour c : Colour.values()) {
            int at = wanted(c);
            if (at >= 0 && !rules.there(c)) {
                boolean golden = rules.phase() == Phase.GOLD;
                Spot spot = golden ? turnedGold() : turned(at, c);
                spot = golden && rules.two() ? beside(spot, c == Colour.PINK ? 0.75 : -0.75) : spot;
                lead(c, from == null ? whose(c) : from, spot.turned(spot.yaw() + 180));
            }
        }
    }

    /** The feet these shoes are for: the dancer's; before anybody dances the caller's are the pink ones. */
    private Spot whose(Colour c) {
        UUID id = rules.dancer(c);
        if (id != null) {
            Player p = player(id);
            return p == null ? null : kit.stage().where(p);
        }
        Spot found = null;
        for (Player p : kit.visitors(Area.BALLROOM)) {
            Spot at = kit.stage().where(p);
            int on = tileAt(at);
            if (rules.colour(p.getUniqueId()) != null || on >= 0 && (on == rules.start(Colour.PINK)
                    || on == rules.start(Colour.BLUE))) {
                continue;
            }
            if (found == null || p.getUniqueId().equals(caller) == (c == Colour.PINK)) {
                found = at;
            }
        }
        return found;
    }

    /** Every tick: the shoes hop on; and where they have stood for a while they come once more. */
    private void coming() {
        for (Colour c : Colour.values()) {
            String shoes = "shoes." + id(c);
            Lead lead = leads.get(c);
            if (lead != null) {
                lead.tick++;
                if (lead.tick >= lead.hops * HOP_TICKS) {
                    leads.remove(c);
                    set.props().glide(shoes, shoes(c, lead.to, whom(c)).at(), 1);
                } else {
                    set.props().glide(shoes, lead.at(), 1);
                }
                if (lead.tick % HOP_TICKS == 0) {
                    kit.stage().sound(lead.at(), "block.wool.step", 0.5, 1.5);
                }
            } else if (set.props().has(shoes) && alone.merge(c, 1, Integer::sum) >= INVITE) {
                Prop stand = set.props().get(shoes);
                lead(c, whose(c), stand.at().plus(0, -0.1, 0));
            }
        }
    }

    /** A tap on the floor: it wants feet, so the shoes come and show it. */
    private void tapped(Player p) {
        hear(rules.phase() == Phase.REST ? new Sound(Voice.VIBES, SCALE[BallRules.MIDDLE], 0.6) : band.foot(BallRules.MIDDLE));
        boolean two = rules.dancer(Colour.PINK) == null && rules.dancer(Colour.BLUE) == null;
        for (Colour c : Colour.values()) {
            boolean theirs = two || rules.colour(p.getUniqueId()) == null || c == rules.colour(p.getUniqueId());
            Prop stand = set.props().get("shoes." + id(c));
            if (theirs && stand != null && !leads.containsKey(c)) {
                lead(c, kit.stage().where(p), stand.at().plus(0, -0.1, 0));
            }
            set.props().bounce("eye." + id(c));
        }
    }

    private Spot turnedGold() {
        if (gold == null) {
            Colour c = rules.dancer(Colour.PINK) != null ? Colour.PINK : Colour.BLUE;
            gold = turned(BallRules.MIDDLE, c);
        }
        return gold;
    }

    private Prop shoes(Colour c, Spot at, Predicate<Player> only) {
        return Prop.art("castle_shoes_" + id(c), at.plus(0, 0.1, 0)).scale(1.5).light(15).only(only);
    }

    /** A tile lights up for a moment. */
    private void flash(int tile, String colour, int ticks) {
        String name = "flash." + tile;
        int n = flashes.merge(tile, 1, Integer::sum);
        set.props().put(name, glow(colour, tile(tile)));
        set.after(ticks, () -> {
            if (flashes.getOrDefault(tile, 0) == n) {
                set.props().take(name);
            }
        });
    }

    /**
     * Everybody has a white tile under their feet: the floor feels them, whatever else goes on. It sounds a note as well,
     * with no ball on, and softly in the ball while nobody is to step anywhere by heart.
     */
    private void feet(Map<UUID, Integer> room) {
        feet.keySet().removeIf(id -> {
            if (!room.containsKey(id)) {
                set.props().take("foot." + id);
                return true;
            }
            return false;
        });
        Phase phase = rules.phase();
        room.forEach((id, t) -> {
            int show = phase == Phase.FINALE ? -1 : t;
            if (feet.getOrDefault(id, -1) == show) {
                return;
            }
            feet.put(id, show);
            if (show < 0) {
                set.props().take("foot." + id);
                return;
            }
            set.props().put("foot." + id, glow("white", tile(show)));
            if (phase == Phase.REST && animals()) { // in tune with what they dance to
                hear(new Sound(Voice.VIBES, this.show.near(SCALE[show]), 0.35));
            } else if (phase == Phase.REST) {
                hear(new Sound(Voice.VIBES, SCALE[show], 0.8));
            } else if (phase != Phase.DANCE) {
                hear(band.foot(show));
            }
        });
    }

    private void clearFloor() {
        for (String s : List.of("go.", "shoes.", "show.", "eye.", "flash.", "wave.")) {
            set.props().takeAll(s);
        }
        lit.clear();
        gold = null;
        flashes.clear();
        leads.clear();
        alone.clear();
        showing = List.of();
        showAt = WAITS;
        chime = false;
        wave = 0;
        bowed = -1;
    }

    // ---- showing the way --------------------------------------------------------------------------------------------------------------

    /**
     * What is left of this group is to be shown. The turtle's next tile glows when the phrase before it comes to its end. A
     * pattern begins with the next bar, whatever still plays: first the eye opens over the frog, a bar long, and then it
     * flies from tile to tile, a bar each.
     */
    private void show() {
        showing = rules.todo();
        showAt = WAITS;
        showTick = 0;
        set.props().takeAll("show.");
        set.props().takeAll("eye.");
        lit.clear();
    }

    private void shows() {
        showTick++;
        Tune tune = tune();
        if (rules.single()) {
            if (showTick >= BREATH_EASY && band.left() <= tune.bar()) {
                rules.shown();
                floor();
                signs();
            }
        } else if (!band.bar() || showAt == WAITS && showTick < BREATH) {
            if (showAt >= 0 && showTick == tune.bar() * 3 / 4) {
                set.props().takeAll("show.");
            }
        } else {
            showTick = 0;
            if (++showAt == LOOK) {
                look();
            } else if (showAt < showing.size()) {
                shows(showing.get(showAt));
            } else { // now you
                showing = List.of();
                showAt = WAITS;
                set.props().takeAll("show.");
                set.props().takeAll("eye.");
                rules.shown();
                croak(frog, 1.4);
                floor();
                signs();
                set.props().bounce("sign." + frog);
            }
        }
    }

    /** The eye opens over the frog: one for each colour that is shown. */
    private void look() {
        signs();
        for (Colour c : Colour.values()) {
            if (rules.dancer(c) != null) {
                Spot at = sign(frog).plus(!rules.two() ? 0 : c == Colour.PINK ? -0.6 : 0.6, 0, 0);
                set.props().grow("eye." + id(c), Prop.art("castle_eye", at).scale(1.05).upright().light(15).only(p -> true));
            }
        }
        croak(frog, 1.6);
    }

    /** One step is shown: its tile glows, and the eye flies there. */
    private void shows(int s) {
        rules.showing(s);
        if (!band.show(s)) {
            chime = true;
        }
        Predicate<Player> who = p -> rules.shownTo(s, p.getUniqueId());
        set.props().takeAll("show.");
        for (Colour c : Colour.values()) {
            UUID id = rules.dancer(c);
            if (id == null) {
                set.props().take("eye." + id(c));
                continue;
            }
            Spot to = tile(rules.tile(s, c));
            Prop eye = set.props().get("eye." + id(c));
            if (eye != null) {
                set.props().put("eye." + id(c), eye.only(who));
                set.props().glide("eye." + id(c), to.plus(0, EYE, 0), 7);
            }
            Player p = player(id);
            Spot at = p == null ? null : kit.stage().where(p);
            Spot turned = to.turned(Math.rint((at == null ? 0 : to.facing(at).yaw()) / 90) * 90);
            set.props().grow("show." + id(c), glow(id(c), turned).only(who));
        }
    }

    // ---- the finale ----------------------------------------------------------------------------------------------------------------------

    private void finished() {
        List<Player> players = new ArrayList<>();
        for (UUID id : rules.danced()) {
            Player p = player(id);
            if (p != null) {
                players.add(p);
            }
        }
        kit.evening().finished(players, CastleActivity.BALL, rules.level()); // before any show, so nothing can take it from them
        if (round != null && kit.levels().now(round) == rules.level()) { // not when the fox's became the rabbit's
            players.forEach(p -> kit.levels().finished(p.getUniqueId(), round, rules.level()));
        }
        hear(band.ping());
        band.finale();
        wave = 0;
        bowed = -1;
    }

    private static final String[] COLOURS = {"pink", "white", "blue", "white"};
    /** The tiles round the middle, one after the other. */
    private static final int[] ROUND_THE_MIDDLE = {0, 1, 2, 5, 8, 7, 6, 3};

    private void finale() {
        Spot middle = tile(BallRules.MIDDLE);
        if (bowed < 0) {
            waltzing();
            if (band.onBeat()) { // colours run round the floor
                wave++;
                for (int i = 0; i < ROUND_THE_MIDDLE.length; i++) {
                    String name = "wave." + ROUND_THE_MIDDLE[i];
                    set.props().put(name, glow(COLOURS[(i + wave) % COLOURS.length], tile(ROUND_THE_MIDDLE[i])));
                }
            }
            if (ticks % 4 == 0) {
                kit.stage().sparkle(middle.plus(kit.random().nextDouble() * 12 - 6, 6.5, kit.random().nextDouble() * 12 - 6),
                        Particle.CHERRY_LEAVES, 4, 1.2, 0);
            }
            if (band.done()) {
                bow(middle);
            }
            return;
        }
        if (++bowed == BOWING) {
            goodbye();
            over();
            invites();
        } else if (bowed % 5 == 0 && bowed < 60) {
            kit.stage().sparkle(middle.plus(0, 5, 0), Particle.CHERRY_LEAVES, 10, 2.4, 0);
        }
    }

    /** The last chord: everybody turns to whoever danced, and bows. */
    private void bow(Spot middle) {
        bowed = 0;
        set.props().takeAll("wave.");
        for (int i = 0; i < COUPLED; i++) {
            Figure f = set.figures().get("dancer." + i);
            if (f != null) {
                Spot at = f.at();
                f.place(new Spot(at.x(), middle.y(), at.z(), at.yaw(), 0).facing(middle));
                set.after(4, f::bow);
                set.after(60, f::wave);
            }
        }
        for (int n = 0; n < Tune.ALL.size(); n++) {
            Figure f = set.figures().get(name(n));
            if (f != null) {
                f.bow();
            }
        }
        set.after(34, () -> croak(1, 1.3));
        kit.stage().sparkle(middle.plus(0, 1.2, 0), Particle.HEART, 8, 1.6, 0);
        kit.stage().sparkle(middle.plus(0, 1, 0), Particle.END_ROD, 20, 1.4, 0.04);
        floor();
    }

    /** They have all run off: no music, no couples, nothing on the floor. The rules know where it was. */
    private void sleep() {
        goodbye();
        band.end();
        clearFloor();
        set.props().takeAll("lamp.");
        set.props().take("floor.tap");
        bells(rules.bells());
        medal();
    }

    /** Somebody is back: everything that was there is there again; what is next is shown by itself. */
    private void wake() {
        band.begin(tune());
        turns--; // the same two couples
        couples();
        tapsOnTheFloor();
        for (int n = 0; n < lamps(rules.step()); n++) {
            set.props().grow("lamp." + n, light(n));
        }
        bells(rules.bells());
        medal();
        croak(frog, 1.3);
        hear(band.ping());
    }

    /** The ball is over: the lamps go to sleep one after the other. */
    private void over() {
        int now = ball;
        for (int n = 0; n < BallRules.STEPS; n++) {
            String lamp = "lamp." + n;
            set.after(1 + 4 * n, () -> {
                if (ball == now) {
                    set.props().take(lamp);
                }
            });
        }
        clearFloor();
        rules.rest();
        band.end();
        kit.story().gone(CastleActivity.BALL);
        frog = -1;
        caller = null;
        part.clear();
        set.props().take("floor.tap");
        set.props().takeAll("bell.");
        signs();
    }

    // ---- leaving -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void left(UUID player) {
        rules.left(player);
        feet.remove(player);
        anchors.remove(player);
        greeted.remove(player);
        set.props().take("foot." + player);
        part.remove(player);
        if (rules.asleep() && part.isEmpty()) { // nobody comes back for it
            over();
        }
    }

    @Override
    public void stop() {
        ball++;
        rules.rest();
        band.end();
        frog = -1;
        caller = null;
        part.clear();
        showing = List.of();
        showAt = WAITS;
        showTick = 0;
        chime = false;
        leads.clear();
        alone.clear();
        anchors.clear();
        greeted.clear();
        croaks = 0;
        wave = 0;
        bowed = -1;
        gold = null;
        feet.clear();
        lit.clear();
        flashes.clear();
    }
}
