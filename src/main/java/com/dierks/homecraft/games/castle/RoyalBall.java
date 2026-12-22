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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The ball, danced with the feet ({@link BallRules} has its rules, {@link Tune} its music, {@link BallBand} plays it).
 *
 * <p>Three frogs sit on the stage, each with its own instrument: tap one and its tune begins to hum, two couples in gowns
 * waltz round the floor, and a tile glows with a pair of dancing shoes on it. Whoever stands on it dances: every right step
 * plays the next phrase of the tune and lights one of the chandelier's twelve lamps. On the turtle the next tile always
 * glows. On the rabbit and the fox an eye over the frog says "look": the shoes dance the next few steps, tile by tile, each
 * with the note its phrase begins with, and then the shoes hang over the frog: "your turn". A wrong tile only boops, and
 * what is left is shown again; a tap on the frog shows it again too. When all lamps are lit the middle turns to gold, and a
 * step on it is the finale: the end of the tune once more with bells, petals, colours running round the floor, and at the
 * last chord everybody bows to whoever danced.
 *
 * <p>For two, hers are pink with a heart and his are blue with a star, turned about the middle of the floor: she goes one
 * way and he the other. A tile that is right stays lit under whoever got there first, until both are.
 *
 * <p>With no ball on, the floor is there to play with: a tile glows under every foot and sounds a note of its own.
 */
final class RoyalBall implements CastleRoom {

    static final String FROG = "frog:";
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
    /** The notes of the nine tiles when nobody dances: five of the scale, over and over, so any two sound well. */
    private static final int[] SCALE = {57, 60, 62, 65, 67, 69, 72, 74, 77};

    /** The couples: a gown and a crown each, and their own faces. */
    private static final List<Body> DANCERS = List.of(Body.person("noor", "dress_blue", "tiara_silver", "shoes_glass"),
            Body.person("sunny", "dress_yellow", "crown_flower", "shoes_gold"),
            Body.person("zuri", "dress_pink", "crown_gold", "shoes_ruby"),
            Body.person("ari", "dress_green", "tiara_star", "shoes_gold"));

    private final CastleKit kit;
    private final CastleSet set;
    private final BallRules rules;
    private final BallBand band = new BallBand();
    private final LevelStand stand;

    /** The frog that plays, or -1; and which ball this is, so nothing meant for the last one touches the next. */
    private int frog = -1;
    private int ball;
    /** What is being shown: these steps, the one it is at (-1: it waits for the music) and the tick of that. */
    private List<Integer> showing = List.of();
    private int showAt;
    private int showTick;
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
    }

    @Override
    public CastleActivity activity() {
        return CastleActivity.BALL;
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

    /** They are always there, on their lily pads, each with its instrument. */
    private void frogs() {
        for (int n = 0; n < Tune.ALL.size(); n++) {
            Spot at = seat(n);
            set.props().put("lily." + n, Prop.art("castle_lily", at.plus(0, 0.01, 0)).scale(0.95));
            if (set.figures().get(name(n)) == null) {
                Figure f = set.figures().add(name(n), body(n), at.plus(0, 0.09, 0)).tap(FROG + n, 1.6, 1.5);
                f.wear(n == 0 ? "castle_top_hat" : n == 1 ? "castle_crown" : "castle_bow", 0.9, 0.16, n == 1 ? 0.85 : 0.72);
            }
            set.props().put("plays." + n, switch (n) {
                case 0 -> Prop.art("castle_pipes", at.plus(1.15, 0, 0.35).turned(-12)).scale(0.8);
                case 1 -> Prop.art("castle_harp", at.plus(1.15, 0, 0.1).turned(-12)).scale(1);
                default -> Prop.art("castle_xylophone", at.plus(0, 0, 1.02)).scale(0.95);
            });
        }
    }

    /** A picture over each frog: its note while they wait for somebody to choose; then the eye or the shoes, over the one. */
    private void signs() {
        Phase phase = rules.phase();
        for (int n = 0; n < Tune.ALL.size(); n++) {
            String art = phase == Phase.REST ? "castle_note" : n != frog ? null : phase == Phase.GOLD || phase == Phase.FINALE
                    ? "castle_note" : phase == Phase.SHOW && !rules.single() ? "castle_eye" : "castle_shoes_pink";
            if (art == null) {
                set.props().take("sign." + n);
            } else {
                double size = art.equals("castle_eye") ? 1.05 : art.equals("castle_note") ? 0.62 : 0.95;
                set.props().put("sign." + n, Prop.art(art, seat(n).plus(0, 1.75, 0)).scale(size).upright().light(15));
            }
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
        if (phase == Phase.REST || phase == Phase.CALL
                || n != frog && rules.step() == 0 && phase != Phase.FINALE) {
            begin(p, n);
        } else if (n == frog) { // show me again
            if (rules.again()) {
                show();
                floor();
            } else {
                for (Colour c : Colour.values()) {
                    set.props().bounce("go." + id(c));
                    set.props().bounce("shoes." + id(c));
                }
                set.props().bounce("go.gold");
            }
        } else if (f != null) { // after this one
            f.shake();
            Figure plays = set.figures().get(name(frog));
            if (plays != null) {
                set.after(10, () -> plays.hop(2));
            }
        }
    }

    /** A tap on a frog: its tune hums, the couples come, and the place to begin glows. */
    private void begin(Player p, int n) {
        SkillLevel level = kit.levels().level(p.getUniqueId(), CastleActivity.BALL);
        for (Player other : kit.visitors(Area.BALLROOM)) { // it goes by the gentlest, whoever taps the frog
            SkillLevel theirs = kit.levels().level(other.getUniqueId(), CastleActivity.BALL);
            level = theirs.ordinal() < level.ordinal() ? theirs : level;
        }
        boolean going = rules.phase() != Phase.REST;
        ball++;
        frog = n;
        clearFloor();
        set.props().takeAll("lamp.");
        rules.call(level);
        band.begin(tune());
        kit.stage().sparkle(seat(n).plus(0, 1.6, 0), Particle.NOTE, 4, 0.4, 0);
        if (!going) {
            couples();
        }
        floor();
        signs();
    }

    // ---- the couples ------------------------------------------------------------------------------------------------------------

    private void couples() {
        for (int i = 0; i < DANCERS.size(); i++) {
            Spot at = waltz(i, 0);
            set.figures().add("dancer." + i, DANCERS.get(i), at);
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

    private void waltzing() {
        double bars = band.bars();
        for (int i = 0; i < DANCERS.size(); i++) {
            Figure f = set.figures().get("dancer." + i);
            if (f != null) {
                f.place(waltz(i, bars));
            }
        }
    }

    private void goodbye() {
        for (int i = 0; i < DANCERS.size(); i++) {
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
        Spot from = kit.site().spot("waltz");
        for (Player p : kit.visitors()) {
            Spot at = kit.stage().where(p);
            if (at == null) {
                continue;
            }
            double loud = kit.site().area(at.x(), at.y(), at.z()) == Area.BALLROOM ? 1
                    : 0.45 * (1 - (at.from(from) + 2 * Math.abs(at.y() - from.y())) / FAR);
            if (loud > 0.03) {
                kit.stage().sound(p, s.voice().sound(), s.volume() * loud, s.voice().pitch(s.note()));
            }
        }
    }

    // ---- every tick -----------------------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        ticks++;
        Map<UUID, Integer> room = new HashMap<>();
        for (Player p : kit.visitors(Area.BALLROOM)) {
            room.put(p.getUniqueId(), tileAt(kit.stage().where(p)));
        }
        feet(room);
        if (rules.phase() == Phase.REST) {
            return;
        }
        for (Event e : rules.tick(room)) {
            happened(e, room);
        }
        band.tick().forEach(this::hear);
        if (rules.phase() == Phase.REST) {
            return;
        }
        if (band.downbeat()) {
            Figure f = set.figures().get(name(frog));
            if (f != null) {
                f.hop(1);
            }
            for (Colour c : Colour.values()) {
                set.props().bounce("shoes." + id(c));
            }
        }
        if (rules.phase() == Phase.SHOW) {
            shows();
        }
        if (rules.phase() == Phase.FINALE) {
            finale();
        } else {
            waltzing();
        }
    }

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
        List<Player> here = kit.visitors(Area.BALLROOM);
        if (rules.phase() == Phase.REST) {
            if (seconds % 2 == 0 && !here.isEmpty()) { // one after the other: choose me
                int n = seconds / 2 % Tune.ALL.size();
                Figure f = set.figures().get(name(n));
                if (f != null) {
                    f.hop(1);
                    set.props().bounce("sign." + n);
                    kit.stage().sound(seat(n), "entity.frog.ambient", 0.35, 1 + 0.2 * n);
                }
            }
            return;
        }
        for (Player p : here) {
            if (rules.phase() == Phase.CALL || rules.colour(p.getUniqueId()) != null) {
                rules.gentler(kit.levels().level(p.getUniqueId(), CastleActivity.BALL));
            }
        }
        for (int n = 0; n < rules.step(); n++) {
            set.props().put("lamp." + n, light(n));
        }
        floor();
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
            case HELP -> hear(band.ping());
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
                kit.stage().sound(tile(BallRules.MIDDLE), "block.amethyst_block.chime", 1, 1.2);
                kit.stage().sparkle(tile(BallRules.MIDDLE).plus(0, 0.6, 0), Particle.END_ROD, 14, 0.9, 0.02);
            }
            case FINISHED -> finished();
            case ENDED -> {
                goodbye();
                over();
            }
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
        set.props().grow("lamp." + n, light(n));
        kit.stage().sparkle(lamp(n).plus(0, 0.4, 0), Particle.END_ROD, 5, 0.15, 0.02);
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

    /** What glows until somebody steps on it, as the rules have it now. */
    private void floor() {
        Phase phase = rules.phase();
        for (Colour c : Colour.values()) {
            boolean there = rules.there(c);
            int at = phase == Phase.CALL ? rules.start(c) : phase == Phase.DANCE && (rules.glows() || there)
                    ? rules.target(c) : -1;
            String go = "go." + id(c);
            String shoes = "shoes." + id(c);
            if (at >= 0) {
                Spot spot = turned(at, c);
                if (!set.props().has(go)) {
                    kit.stage().sparkle(spot.plus(0, 0.3, 0), Particle.END_ROD, 4, 0.8, 0.01);
                }
                set.props().put(go, glow(id(c), spot));
                if (there) {
                    set.props().take(shoes);
                } else {
                    set.props().put(shoes, shoes(c, spot.turned(spot.yaw() + 180), p -> true));
                }
            } else {
                set.props().take(go);
                if (phase != Phase.SHOW || waiting()) {
                    set.props().take(shoes);
                }
            }
        }
        if (phase == Phase.GOLD || phase == Phase.FINALE) {
            set.props().put("go.gold", glow("gold", turnedGold()));
        } else {
            set.props().take("go.gold");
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

    /** Whoever isn't dancing has a white tile under their feet; with no ball on, it sounds a note as well. */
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
            boolean dances = phase == Phase.FINALE || phase != Phase.REST && rules.colour(id) != null;
            int show = dances ? -1 : t;
            if (feet.getOrDefault(id, -1) == show) {
                return;
            }
            feet.put(id, show);
            if (show < 0) {
                set.props().take("foot." + id);
                return;
            }
            set.props().put("foot." + id, glow("white", tile(show)));
            if (phase == Phase.REST) {
                hear(new Sound(Voice.VIBES, SCALE[show], 0.8));
            }
        });
    }

    private void clearFloor() {
        for (String s : List.of("go.", "shoes.", "show.", "flash.", "wave.")) {
            set.props().takeAll(s);
        }
        lit.clear();
        gold = null;
        flashes.clear();
        showing = List.of();
        wave = 0;
        bowed = -1;
    }

    // ---- showing the way --------------------------------------------------------------------------------------------------------------

    /** What is left of this group is to be shown, as soon as the music is ready for it. */
    private void show() {
        showing = rules.todo();
        showAt = -1;
        showTick = 0;
        set.props().takeAll("show.");
        lit.clear();
    }

    /** Whether nothing is shown yet: the music plays on. */
    private boolean waiting() {
        return showAt < 0;
    }

    private void shows() {
        showTick++;
        Tune tune = tune();
        if (showAt < 0) {
            boolean one = rules.single();
            if (band.left() > (one ? tune.bar() : 0) || showTick < 16) {
                return;
            }
            if (one) { // the turtle's tile just glows, while the phrase before it comes to its end
                rules.shown();
                floor();
                signs();
                return;
            }
            showAt = 0;
            showTick = 0;
            signs();
        }
        if (showTick == 0) {
            int s = showing.get(showAt);
            band.show(s);
            Predicate<Player> who = p -> rules.shownTo(s, p.getUniqueId());
            for (Colour c : Colour.values()) {
                if (rules.dancer(c) != null) {
                    steps(c, tile(rules.tile(s, c)), who);
                }
            }
        } else if (showTick == tune.bar() * 3 / 4) {
            set.props().takeAll("show.");
        } else if (showTick >= tune.bar()) {
            showTick = -1;
            if (++showAt >= showing.size()) { // now you
                showing = List.of();
                showAt = -1;
                set.props().takeAll("shoes.");
                rules.shown();
                croak(frog, 1.4);
                floor();
                signs();
            }
        }
    }

    /** The shoes dance to a tile, and it glows. */
    private void steps(Colour c, Spot to, Predicate<Player> who) {
        String shoes = "shoes." + id(c);
        Player p = player(rules.dancer(c));
        Spot at = p == null ? null : kit.stage().where(p);
        Prop was = set.props().get(shoes);
        Spot from = was != null ? was.at() : at != null ? at : to;
        Spot toes = from.from(to) < 0.3 ? to.turned(from.yaw()) : new Spot(to.x(), to.y(), to.z(), from.facing(to).yaw(), 0);
        if (was == null) {
            set.props().grow(shoes, shoes(c, toes, who));
        } else {
            set.props().put(shoes, was.only(who));
            set.props().glide(shoes, toes.plus(0, 0.1, 0), 6);
        }
        Spot turned = to.turned(Math.rint((at == null ? 0 : to.facing(at).yaw()) / 90) * 90);
        set.props().grow("show." + id(c), glow(id(c), turned).only(who));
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
        kit.evening().finished(players, CastleActivity.BALL); // before any show, so nothing can take it from them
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
            if (ticks % tune().beat() == 0) { // colours run round the floor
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
        } else if (bowed % 5 == 0 && bowed < 60) {
            kit.stage().sparkle(middle.plus(0, 5, 0), Particle.CHERRY_LEAVES, 10, 2.4, 0);
        }
    }

    /** The last chord: everybody turns to whoever danced, and bows. */
    private void bow(Spot middle) {
        bowed = 0;
        set.props().takeAll("wave.");
        for (int i = 0; i < DANCERS.size(); i++) {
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
        frog = -1;
        signs();
    }

    // ---- leaving -------------------------------------------------------------------------------------------------------------------------

    @Override
    public void left(UUID player) {
        rules.left(player);
        feet.remove(player);
        set.props().take("foot." + player);
    }

    @Override
    public void stop() {
        ball++;
        rules.rest();
        band.end();
        frog = -1;
        showing = List.of();
        showAt = -1;
        showTick = 0;
        wave = 0;
        bowed = -1;
        gold = null;
        feet.clear();
        lit.clear();
        flashes.clear();
    }
}
