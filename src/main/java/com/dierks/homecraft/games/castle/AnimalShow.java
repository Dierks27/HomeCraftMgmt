package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Burst;
import com.dierks.homecraft.games.castle.CastleStage.Gesture;
import com.dierks.homecraft.games.castle.ShowDance.Part;
import com.dierks.homecraft.games.castle.ShowMusic.Piece;
import com.dierks.homecraft.games.castle.Troupe.Dancer;
import com.dierks.homecraft.pack.CastleShowArt;
import com.dierks.homecraft.pack.CastleSound;
import com.dierks.homecraft.wand.DanceFigure;
import com.dierks.homecraft.wand.DanceFigure.Act;
import com.dierks.homecraft.wand.DanceFigure.Show;
import com.dierks.homecraft.wand.DanceFigure.Step;
import com.dierks.homecraft.wand.DanceTroupe;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The dancing animals: a whole troupe in tutus and bow ties that dances in the ballroom, and nobody has to do anything for it
 * ({@link Troupe} says who they are, {@link ShowDance} how they dance, {@link ShowMusic} to what).
 *
 * <p><b>How it begins.</b> Across from the door stands a toy theatre, and on its boards a very small pig in a tutu turns round
 * and round. A tap on it, and the troupe comes in by the door, two by two. When a ball is over the theatre hops and rings by
 * itself: there is more to see.
 *
 * <p><b>What one can do in it.</b> A tap on an animal, and it has the next solo, with a star over its head until then. Whoever
 * jumps makes them all jump, in a ring that runs out from there. Whoever stands in the middle has it turn to gold, and is danced
 * round. They make way for everybody. And a tap on the theatre goes straight on to the can-can and the bow.
 *
 * <p><b>What it leaves alone.</b> It lights no rose, pays nothing and is counted nowhere: it is a show. While a ball is danced
 * (or one that was left waits for whoever comes back) its curtain is shut, and while it is on a frog that is tapped only croaks
 * along. A ball nobody has danced a step of yet gives way to it: small hands tap a frog in passing. When nobody is left in the
 * ballroom it is over.
 */
final class AnimalShow implements CastleRoom {

    /** A tap on the theatre, and one on a dancer. */
    static final String THEATRE = "theatre";
    static final String DANCER = "troupe:";
    /** From the middle of the floor: across from the door, against the east wall. */
    private static final double ACROSS = 7.72;
    private static final double DOWN = 2.0;
    private static final double SCALE = 1.5;
    /** The pig on its boards. */
    private static final double SMALL = 1;
    private static final String PIG = "star";
    /** Nobody has been in the ballroom for so long: they stop (ticks). */
    static final int ALONE = 200;
    /** The curtain is shut for so long after a show. */
    static final int REST = 70;
    /**
     * What is heard waits so long for what is seen (ticks): a client walks an animal to where it has got to in three steps, so
     * every hop is seen that much later than it is danced here.
     */
    static final int SEEN = 3;
    /** After a ball the roses are looked at first: so much later the theatre calls. */
    static final int ROSES = CastleEvening.ROSES + 10;
    /** Somebody else has to be nearer by so much before the troupe turns its front to them. */
    private static final double NEARER = 1.5;
    /** How many solos there are in a show at most. */
    static final int SOLOS = 6;
    /** So near their place they dance; further off they run, and look where they run. */
    private static final double NEAR = 0.7;
    private static final double PULL = 0.05;
    /** How near a dancer comes to somebody, over half its own width. */
    private static final double WAY = 0.75;
    /** They don't all jump again for so long after a jump. */
    private static final int AGAIN = 9;

    private static final Step NOTHING = new Step(0, 0, 0, 0, 0, 0, 0, null, null);

    private final CastleKit kit;
    private final CastleSet set;
    private final RoyalBall ball;

    /** How many shows there were: other colours and another guest each time. */
    private int shows;
    private Part part;
    /** The piece that plays and the tick of it; where the part that was broken off for a solo goes on. */
    private Piece music;
    private int at;
    private Part after;
    private int afterAt;
    private int solos;
    private int alone = -1;
    private final List<Integer> asked = new ArrayList<>();
    private List<Dancer> troupe = List.of();
    private final List<Dancing> dancing = new ArrayList<>();
    private boolean guest;
    /** Which way the troupe has its front, and who stands there. */
    private Spot middle;
    private UUID front;
    /** Ticks with nobody in the ballroom; ticks until the curtain opens again. */
    private int empty;
    private int shut;
    /** Somebody tapped the theatre in that moment already: with the curtain it all begins again. */
    private boolean oncemore;
    private int ticks;
    private int seconds;
    private int jumped;
    private boolean golden;
    private final Map<UUID, double[]> heights = new HashMap<>();

    AnimalShow(CastleKit kit, RoyalBall ball) {
        this.kit = kit;
        this.set = kit.set();
        this.ball = ball;
        ball.show(this);
        kit.taps().answer(THEATRE, tap -> theatre());
        kit.taps().answer(DANCER, tap -> tapped(tap.number()));
    }

    /** Whether they are dancing, or on their way in or out. */
    boolean on() {
        return part != null;
    }

    /** What nothing else should talk over: the bell waits, a while at least. */
    @Override
    public boolean busy() {
        return on();
    }

    /** For the tests. */
    Part part() {
        return part;
    }

    int alone() {
        return alone;
    }

    // ---- the theatre -----------------------------------------------------------------------------------------------------------

    private Spot floor() {
        return kit.site().spot("waltz").turned(0);
    }

    Spot stands() {
        return floor().plus(ACROSS, 0, DOWN).turned(90);
    }

    private Spot boards() {
        return stands().plus(0, CastleShowArt.BOARDS * SCALE, 0);
    }

    /** Whether a tap on it begins the show now. */
    private boolean open() {
        return !on() && ball.yields() && shut <= 0;
    }

    private void stand() {
        if (!on() && kit.visitors(Area.BALLROOM).isEmpty() && kit.visitors(Area.HALL).isEmpty()) { // nobody is where one sees it
            set.props().take("theatre");
            set.props().take("theatre.tap");
            set.props().take("theatre.curtain");
            set.figures().remove(PIG);
            return;
        }
        Spot at = stands();
        set.props().put("theatre", Prop.art("castle_theatre", at).scale(SCALE).light(15));
        set.props().tap("theatre.tap", at.ahead(0.2, 0), 2.1, 2.9, THEATRE);
        boolean shows = on() || open();
        if (shows) {
            set.props().take("theatre.curtain");
            if (set.figures().get(PIG) == null) {
                Figure pig = set.figures().add(PIG, Body.animal(EntityType.PIG, SMALL).young(), boards()).tap(THEATRE, 0.5, 0.6).swift();
                double s = 0.72 * SMALL;
                pig.wear("tutu", Prop.art("castle_tutu_pink", new Spot(0, 0, 0, 0, 12)).scale(s).shift(0, -CastleShowArt.MIDDLE * s, 0)
                        .light(15), 0.32 * SMALL, -0.1 * SMALL);
                kit.stage().sparkle(boards().plus(0, 0.5, 0), Particle.CHERRY_LEAVES, 6, 0.3, 0);
            }
        } else {
            set.props().put("theatre.curtain", Prop.art("castle_theatre_curtain", at.ahead(CastleShowArt.FOOTLIGHTS * SCALE, 0)
                    .plus(0, CastleShowArt.BOARDS * SCALE, 0)).scale(SCALE).light(15));
            set.figures().remove(PIG);
        }
    }

    /** The pig on the boards: round and round, and a little hop to the music, or now and then without any. */
    private void pig() {
        Figure pig = set.figures().get(PIG);
        if (pig == null) {
            return;
        }
        double turn = ticks * 4.5;
        Spot at = boards().turned(turn);
        pig.place(at.plus(0.06 * Math.cos(Math.toRadians(turn)), 0, 0.06 * Math.sin(Math.toRadians(turn))));
        if (on() ? at(0) : ticks % 80 == 0) {
            pig.hop(1);
        }
    }

    /** What the theatre plays to itself when somebody is near: a music box, one little phrase. */
    private static final int[] BOX = {81, 86, 90, 88, 86, 90, 81};

    /** Come and see: it is open at once, and when the roses have been seen it hops, and rings. */
    void invites() {
        if (on() || !ball.rests()) {
            return;
        }
        shut = 0;
        stand();
        set.after(ROSES, () -> {
            if (!open() || !ball.rests()) {
                return; // somebody has begun something meanwhile
            }
            call(1);
            for (int i = 0; i < 8; i++) { // and petals run over the floor to it
                Spot from = floor().plus(0, 0.5, 0);
                Spot to = stands().plus(-0.8, 0.9, 0);
                double k = i / 7.0;
                set.after(4 + 3 * i, () -> kit.stage().sparkle(new Spot(from.x() + (to.x() - from.x()) * k, from.y() + (to.y() - from.y()) * k,
                        from.z() + (to.z() - from.z()) * k, 0, 0), Particle.CHERRY_LEAVES, 5, 0.2, 0));
            }
        });
    }

    private void call(double loud) {
        for (int i = 0; i < BOX.length; i++) {
            int n = BOX[i];
            set.after(1 + 5 * i, () -> {
                if (!on()) {
                    kit.stage().sound(stands(), Tune.Voice.CHIME.sound(), 0.5 * loud, Tune.Voice.CHIME.pitch(n));
                }
            });
        }
        set.props().bounce("theatre");
        kit.stage().sparkle(stands().plus(-0.6, 2.5, 0), Particle.NOTE, 2, 0.3, 0);
    }

    private void theatre() {
        if (!on()) {
            if (open()) {
                begin();
            } else { // a ball first, and here it goes on; or a moment's rest
                oncemore = shut > 0 && ball.yields();
                set.props().bounce("theatre.curtain");
                kit.stage().sound(stands(), "block.wool.hit", 0.9, 0.8);
                ball.calls();
            }
        } else if (part == Part.STEP || part == Part.DRUMS || part == Part.ROUND || part == Part.SOLO) {
            set.props().bounce("theatre");
            kit.stage().sound(stands(), "block.bell.use", 0.7, 1.4);
            asked.clear();
            stars();
            if (!guest) {
                comes();
            }
            play(Part.GALOP);
        } else {
            set.props().bounce("theatre");
            if (part == Part.BOW || part == Part.AWAY) { // once more, please: as soon as they are out
                oncemore = true;
                kit.stage().sound(stands(), "block.amethyst_block.chime", 0.8, 1.3);
            }
        }
    }

    // ---- the show -----------------------------------------------------------------------------------------------------------------

    private void begin() {
        over();
        troupe = Troupe.at(shows++);
        for (int i = 0; i < Troupe.ALL; i++) {
            dancing.add(new Dancing(i, troupe.get(i)));
        }
        middle = floor();
        front = null;
        oncemore = false;
        ball.gives();
        ball.hush();
        set.props().bounce("theatre");
        kit.stage().sound(stands(), "block.amethyst_block.chime", 1, 1.3);
        kit.stage().sparkle(stands().plus(-0.6, 1.4, 0), Particle.END_ROD, 10, 0.5, 0.03);
        play(Part.ENTRY);
        stand();
    }

    private void play(Part next) {
        part = next;
        at = 0;
        music = next == Part.SOLO ? ShowMusic.solo(shows * 3 + solos) : next.music;
        alone = -1;
        set.props().take("light");
        look();
        if (next == Part.BOW) {
            applause(1);
        }
    }

    /** Somebody has the next solo: whoever plays is broken off after this bar, and goes on where it was. */
    private void solo(int i, Part then, int from) {
        after = then;
        afterAt = from;
        play(Part.SOLO);
        solos++;
        alone = i;
        Dancing d = dancing.get(i);
        d.moves = DanceTroupe.solo(d.who.kind(), d.who.baby(), ShowMusic.SOLO_BARS - 1, kit.random());
        set.props().grow("light", Prop.art("castle_tile_gold", floor().turned(Math.rint(middle.yaw() / 90) * 90).plus(0, 0.045, 0)).light(15));
    }

    /** What comes when this part is over. */
    private void next() {
        switch (part) {
            case ENTRY -> play(Part.STEP);
            case STEP -> play(Part.DRUMS);
            case DRUMS -> play(Part.ROUND);
            case ROUND -> { // somebody has one in any case
                if (asked.isEmpty() && solos == 0) {
                    solo((shows * 3 + 1) % (Troupe.DANCERS + 1), Part.GALOP, 0);
                } else if (!asked.isEmpty()) {
                    solo(asked.remove(0), Part.GALOP, 0);
                } else {
                    play(Part.GALOP);
                }
            }
            case SOLO -> {
                applause(0.5);
                Dancing d = dancing.get(alone);
                d.figure.takeOff("star");
                if (!asked.isEmpty() && solos < SOLOS) {
                    solo(asked.remove(0), after, afterAt);
                } else {
                    Part then = after;
                    int from = afterAt;
                    play(then);
                    at = from;
                }
            }
            case GALOP -> play(Part.BOW);
            case BOW -> play(Part.AWAY);
            case AWAY -> {
                over();
                shut = REST;
                stand();
            }
        }
    }

    /** Everything away: nobody dances any more. */
    private void over() {
        for (Dancing d : dancing) {
            set.figures().remove(d.who.id());
        }
        dancing.clear();
        troupe = List.of();
        part = null;
        music = null;
        alone = -1;
        after = null;
        solos = 0;
        asked.clear();
        guest = false;
        empty = 0;
        set.props().take("light");
        set.props().take("gold");
        golden = false;
    }

    /** The guest comes, with a great leap out of a cloud of petals before the stage. */
    private void comes() {
        guest = true;
        Dancing d = dancing.get(Troupe.GUEST);
        Spot from = floor().plus(0, 0, -7.4);
        d.appears(from);
        d.up = 0.3;
        d.speed = 0.62;
        kit.stage().sparkle(from.plus(0, 1, 0), Particle.CHERRY_LEAVES, 50, 1.2, 0);
        kit.stage().sparkle(from.plus(0, 1, 0), Particle.POOF, 14, 0.8, 0.04);
        kit.stage().sparkle(from.plus(0, 1.4, 0), Particle.END_ROD, 24, 1, 0.06);
        say(d, 1);
    }

    /**
     * The front of the troupe is where whoever watches stands: the one nearest to the middle, but not somebody in it; and of
     * two who are about as near the one it was before, or it would turn to and fro. It turns there for a new part, and after
     * every other bar; for less than 40 degrees it does not trouble itself.
     */
    private void look() {
        Spot floor = floor();
        Spot to = null;
        UUID who = null;
        double least = Double.MAX_VALUE;
        for (Player p : kit.visitors(Area.BALLROOM)) {
            Spot w = kit.stage().where(p);
            double far = w.from(floor);
            if (far > 2.6 && far - (p.getUniqueId().equals(front) ? NEARER : 0) < least) {
                least = far - (p.getUniqueId().equals(front) ? NEARER : 0);
                to = w;
                who = p.getUniqueId();
            }
        }
        if (to == null) {
            return;
        }
        front = who;
        double yaw = floor.facing(to).yaw();
        if (Math.abs(DanceTroupe.turned(0, yaw - middle.yaw(), 180)) > 40) {
            middle = floor.turned(yaw);
        }
    }

    // ---- taps -----------------------------------------------------------------------------------------------------------------------

    private void tapped(int i) {
        if (i < 0 || i >= dancing.size()) {
            return;
        }
        Dancing d = dancing.get(i);
        if (d.figure == null) {
            return;
        }
        d.jump(0.3);
        say(d, 0.9);
        kit.stage().sparkle(d.now().plus(0, d.who.high() + 0.3, 0), Particle.HEART, 3, 0.25, 0);
        boolean may = part == Part.ENTRY || part == Part.STEP || part == Part.DRUMS || part == Part.ROUND || part == Part.SOLO;
        if (may && i != alone && !asked.contains(i) && solos + asked.size() < SOLOS) {
            asked.add(i);
            stars();
            hear(Tune.Voice.CHIME, 88, 0.6);
        }
    }

    /** A star over everybody who is to have a solo. */
    private void stars() {
        for (Dancing d : dancing) {
            if (d.figure != null) {
                boolean star = asked.contains(d.i);
                if (star != d.star) {
                    d.star = star;
                    if (star) {
                        d.figure.wear("star", Prop.art("castle_star", d.figure.at()).scale(0.65).upright().light(15), d.who.high() + 0.3, 0);
                    } else {
                        d.figure.takeOff("star");
                    }
                }
            }
        }
    }

    // ---- sounds ------------------------------------------------------------------------------------------------------------------------

    private void hear(Tune.Voice v, int note, double volume) {
        ball.hear(v.sound(), volume, v.pitch(v.near(note)));
    }

    private void say(Dancing d, double volume) {
        kit.stage().sound(d.now(), d.who.voice(), volume, Math.min(2, d.who.pitch() * (0.95 + 0.1 * kit.random().nextDouble())));
    }

    /** Hands clapping for them, for whoever has the pack; for anybody else the villagers cheer. */
    private void applause(double loud) {
        for (Player p : kit.visitors(Area.BALLROOM)) {
            if (kit.stage().draws(p)) {
                kit.stage().sound(p, loud < 1 ? CastleSound.CLAPS : CastleSound.APPLAUSE, loud < 1 ? 0.5 : 0.8, 1);
            } else {
                kit.stage().sound(p, "entity.villager.celebrate", 0.6 * loud, 1.2);
            }
        }
    }

    /** A note for a foot on the floor: the nearest to {@code note} that goes with what plays now. */
    int near(int note) {
        if (music == null) {
            return note;
        }
        int best = note;
        int least = 99;
        for (int c : music.chord(at - SEEN)) {
            int n = note + Math.floorMod(c - note + 6, 12) - 6;
            if (Math.abs(n - note) < least && Tune.Voice.VIBES.can(n)) {
                least = Math.abs(n - note);
                best = n;
            }
        }
        return best;
    }

    /** What a figure is seen and heard with, for those that can be at a ball. */
    private void cue(Dancing d, Show show) {
        Spot s = d.now();
        switch (show) {
            case CALL -> say(d, 0.9);
            case STOMP -> kit.stage().sound(s, "block.note_block.basedrum", 0.6, 0.8);
            case BOING -> kit.stage().sound(s, "entity.slime.jump", 0.6, 1.5);
            case TADA -> kit.stage().sparkle(s.plus(0, 1, 0), Particle.FIREWORK, 12, 0.4, 0.08);
            case RATTLE -> kit.stage().sound(s, "block.note_block.xylophone", 0.3, 1.2);
            case PETALS, CONFETTI, HEART, RAINBOW, STARS -> confetti(s.plus(0, d.who.high() + 0.5, 0), 8);
            default -> {
                // not in company
            }
        }
    }

    private static final Material[] PAPERS = {Material.PINK_CONCRETE, Material.YELLOW_CONCRETE, Material.LIGHT_BLUE_CONCRETE,
            Material.LIME_CONCRETE, Material.MAGENTA_CONCRETE, Material.ORANGE_CONCRETE, Material.WHITE_CONCRETE};

    private void confetti(Spot s, int many) {
        for (int k = 0; k < 2; k++) {
            kit.stage().crumbs(s.plus(kit.random().nextDouble() - 0.5, 0, kit.random().nextDouble() - 0.5),
                    PAPERS[kit.random().nextInt(PAPERS.length)], many / 2);
        }
    }

    // ---- every tick ----------------------------------------------------------------------------------------------------------------------

    /** Whether the music is on beat {@code n} (of four) of a bar in this tick. */
    private boolean at(int n) {
        return music != null && at % music.bar() == n * music.bar() / 4;
    }

    private int length() {
        return part == Part.AWAY ? ShowDance.AWAY : music.length();
    }

    @Override
    public void tick() {
        ticks++;
        if (shut > 0 && --shut == 0) {
            stand();
            if (oncemore && open()) {
                begin();
            }
            oncemore = false;
        }
        pig();
        if (!on()) {
            return;
        }
        List<Player> here = kit.visitors(Area.BALLROOM);
        empty = here.isEmpty() ? empty + 1 : 0;
        if (empty > ALONE) { // for nobody
            dancing.forEach(Dancing::petals);
            over();
            stand();
            return;
        }
        if (at >= length()) {
            next();
            if (!on()) {
                return;
            }
        } else if (!asked.isEmpty() && solos < SOLOS && (part == Part.STEP || part == Part.ROUND) && at > 0
                && at % (2 * music.bar()) == 0) { // in the middle of it, after a phrase
            solo(asked.remove(0), part, at);
            stars();
        }
        if (music != null) {
            List<ShowMusic.Heard> now = music.at(at);
            if (!now.isEmpty()) {
                set.after(SEEN, () -> now.forEach(s -> ball.hear(s.sound(), s.volume(), s.pitch())));
            }
        }
        if (music != null && at > 0 && at % (2 * music.bar()) == 0 && !(part == Part.GALOP && ShowDance.wheels(at))) {
            look(); // she has gone elsewhere: there is their front now
        }
        if (at(0) || at(2)) {
            ball.plays(ticks / 10 % 3);
        }
        if (part == Part.DRUMS && at == 54 && !guest) {
            comes();
        }
        List<Spot> people = new ArrayList<>();
        for (Player p : here) {
            people.add(kit.stage().where(p));
        }
        jumps(here);
        inTheMiddle(people);
        Spot lady = kit.hostess() == null ? null : kit.hostess().stands();
        if (lady != null) { // she waits by the door, where they come in
            people.add(lady);
        }
        dancing.forEach(d -> d.tick(people));
        glitter();
        at++;
    }

    /** Petals at a turn in the music, and at the end everything there is. */
    private void glitter() {
        Spot over = floor().plus(kit.random().nextDouble() * 12 - 6, 5.5, kit.random().nextDouble() * 12 - 6);
        if (part == Part.GALOP && at >= music.length() / 2 && ticks % 3 == 0) {
            confetti(over, 10);
        } else if (part == Part.BOW) {
            if (ticks % 2 == 0) {
                confetti(over, 14);
                kit.stage().sparkle(over, Particle.CHERRY_LEAVES, 3, 1.2, 0);
            }
            if (at % 24 == 4 && at < 100) {
                int n = at / 24;
                double a = n * 2.3 + 0.7;
                kit.stage().firework(floor().plus(Math.cos(a) * 4, 7, Math.sin(a) * 4), n % 2 == 0 ? Burst.STAR : Burst.SPARKS,
                        CastleEvening.COLOURS[n % CastleEvening.COLOURS.length], CastleEvening.COLOURS[(n + 2) % CastleEvening.COLOURS.length]);
            }
        } else if (part == Part.ROUND && at(0)) {
            kit.stage().sparkle(over, Particle.CHERRY_LEAVES, 8, 1.6, 0);
        } else if (part == Part.SOLO && ticks % 6 == 0) {
            kit.stage().sparkle(floor().plus(0, 3.4, 0), Particle.END_ROD, 1, 0.6, 0.01);
        }
    }

    /** Whoever jumps makes everybody jump: the nearest first, and so on out to the last. */
    private void jumps(List<Player> here) {
        heights.keySet().removeIf(id -> here.stream().noneMatch(p -> p.getUniqueId().equals(id)));
        for (Player p : here) {
            Spot w = kit.stage().where(p);
            double[] was = heights.computeIfAbsent(p.getUniqueId(), id -> new double[]{w.y(), 1});
            double rises = w.y() - was[0];
            boolean leaves = rises > 0.2 && rises < 1.1 && was[1] > 0; // off the ground just now: a step up is a whole half block too,
            was[0] = w.y();                                          // and they jump for that as well
            was[1] = Math.abs(rises) < 1e-4 ? 1 : 0;
            if (leaves && ticks - jumped >= AGAIN && part != Part.AWAY) {
                jumped = ticks;
                for (Dancing d : dancing) {
                    if (d.figure != null) {
                        d.echo = ticks + 1 + (int) Math.round(d.now().from(w) * 1.3);
                    }
                }
                for (int k = 0; k < 3; k++) {
                    int n = near(66) + 12 + 12 * (k / 2);
                    int step = k;
                    set.after(1 + 2 * k, () -> hear(Tune.Voice.CHIME, n + 7 * (step % 2), 0.35));
                }
            }
        }
    }

    /** The middle turns to gold under somebody who stands there, and they have hearts about them. */
    private void inTheMiddle(List<Spot> people) {
        Spot by = null;
        for (Spot p : people) {
            if (ball.tileAt(p) == BallRules.MIDDLE) {
                by = p;
            }
        }
        if ((by != null && part != Part.SOLO) != golden) { // in a solo it is gold already
            golden = !golden;
            if (golden) {
                set.props().put("gold", Prop.art("castle_tile_gold", ball.tile(BallRules.MIDDLE).turned(Math.rint(by.facing(middle).yaw() / 90) * 90)
                        .plus(0, 0.05, 0)).light(15));
            } else {
                set.props().take("gold");
            }
        }
        if (by != null && at(0)) {
            kit.stage().sparkle(by.plus(0, 2.1, 0), Particle.HEART, 2, 0.4, 0);
        }
    }

    // ---- one of them ---------------------------------------------------------------------------------------------------------------------

    /** One dancer on the floor: it goes to its place, makes way, does its figure there, and comes down again when it has hopped. */
    private final class Dancing {
        final int i;
        final Dancer who;
        Figure figure;
        /** Where it is, its steps left out; how far it is turned; how high it is, and how fast it goes up. */
        private Spot base;
        private double yaw;
        private double up;
        private double speed;
        private int step = -1;
        private List<DanceFigure> moves = List.of();
        private Act act;
        private Show cue;
        private boolean star;
        private int echo;

        Dancing(int i, Dancer who) {
            this.i = i;
            this.who = who;
        }

        Spot now() {
            return figure == null ? floor() : figure.at();
        }

        void appears(Spot where) {
            base = where;
            yaw = where.yaw();
            figure = set.figures().add(who.id(), Troupe.body(who, shows - 1), where)
                    .tap(DANCER + i, Math.max(0.9, who.wide()), Math.max(0.9, who.high())).swift();
            Troupe.dress(figure, who);
            set.after(3, () -> petals());
        }

        void petals() {
            if (figure != null) {
                kit.stage().sparkle(figure.at().plus(0, 0.7, 0), Particle.CHERRY_LEAVES, 10, 0.4, 0);
            }
        }

        void jump(double how) {
            if (up <= 0) {
                speed = Math.max(speed, how);
            }
        }

        void tick(List<Spot> people) {
            if (figure == null) {
                if (i != Troupe.GUEST && part == Part.ENTRY && at >= ShowDance.enters(i) || part != Part.ENTRY && i != Troupe.GUEST && part != Part.AWAY) {
                    appears(ShowDance.door(floor()).turned(-90));
                } else {
                    return;
                }
            }
            if (part == Part.AWAY && ShowDance.gone(i, at, floor())) {
                petals();
                act(null);
                set.figures().remove(who.id());
                figure = null;
                base = null;
                return;
            }
            Spot goal = ShowDance.goal(i, part, at, middle, floor(), alone);
            for (Spot p : people) {
                goal = aside(goal, p);
            }
            boolean runs = go(goal);
            Step s = figure(runs);
            turn(runs, goal, s);
            hop(s);
            act(runs && s.act() == Act.REAR ? null : s.act());
            if (s.show() != cue) {
                cue = s.show();
                if (cue != null) {
                    Show what = cue;
                    set.after(SEEN, () -> cue(this, what));
                }
            }
            double stride = DanceTroupe.stride(who.wide());
            // a client turns an animal's body only while it gets about, however little: so it is never quite still
            double alive = 0.014 * Math.sin(ticks * 0.9 + i);
            Spot front = base.turned(goal.yaw());
            Spot to = front.ahead(s.z() * stride, -s.x() * stride + alive);
            figure.place(new Spot(to.x(), base.y() + up, to.z(), (float) yaw, (float) Math.max(-40, Math.min(48, s.pitch()))));
        }

        /** Nobody is run into: a place where somebody stands is beside them. */
        private Spot aside(Spot goal, Spot p) {
            double least = WAY + who.wide() / 2;
            double far = goal.from(p);
            if (far >= least || Math.abs(p.y() - goal.y()) > 2) {
                return goal;
            }
            Spot out = far < 0.05 ? p.turned(middle.yaw() + 180) : p.facing(goal);
            Spot to = out.ahead(least, 0);
            return new Spot(to.x(), goal.y(), to.z(), goal.yaw(), 0);
        }

        /** A bit nearer to its place. @return whether it is still on its way there */
        private boolean go(Spot goal) {
            double far = base.from(goal);
            double most = switch (part) {
                case ENTRY, AWAY -> ShowDance.WALK * 1.9;
                case GALOP -> 0.3;
                case SOLO -> 0.22;
                default -> i == Troupe.GUEST && up > 0 ? 0.42 : 0.2;
            };
            double k = far < 1e-3 ? 0 : Math.min(1, Math.min(most, Math.max(PULL, far * 0.3)) / far);
            base = new Spot(base.x() + (goal.x() - base.x()) * k, floor().y(), base.z() + (goal.z() - base.z()) * k, base.yaw(), 0);
            return far > NEAR;
        }

        /** What the dance has for it in this tick. */
        private Step figure(boolean runs) {
            if (i == alone) {
                int bar = at / ShowMusic.WAND_BAR;
                int t = at % ShowMusic.WAND_BAR;
                DanceFigure f = bar == 0 ? DanceFigure.hopsAt(0.26, 0, 10, 20, 30) : moves.get(Math.min(moves.size(), bar) - 1);
                return take(f, t);
            }
            if (part == Part.AWAY) {
                return take(ShowDance.figure(i, part, 0), at % 40);
            }
            int bar = music.bar();
            int late = ShowDance.late(i, part, at / bar);
            int t = at - late;
            if (t < 0 || t / bar < at / bar && i != Troupe.CHICK) {
                step = -1;
                return NOTHING;
            }
            Step s = take(ShowDance.figure(i, part, t / bar), t % bar * DanceFigure.BAR / bar);
            return runs ? new Step(0, 0, 0, 0, 0, 0, s.hop(), s.act(), s.show()) : s;
        }

        /** Tick {@code t} of a figure; a hop on a tick that was stepped over is not lost. */
        private Step take(DanceFigure f, int t) {
            Step s = f.at(t);
            double hop = s.hop();
            for (int k = t <= step ? 0 : step + 1; k < t; k++) {
                hop = Math.max(hop, f.at(k).hop());
            }
            step = t;
            return hop == s.hop() ? s : new Step(s.x(), s.y(), s.z(), s.yaw(), s.pitch(), s.squash(), hop, s.act(), s.show());
        }

        /** It looks where it runs; at its place it looks where the dance has it look. */
        private void turn(boolean runs, Spot goal, Step s) {
            yaw = DanceTroupe.turned(yaw, runs ? base.facing(goal).yaw() : goal.yaw() + s.yaw(), runs ? 14 : 26);
        }

        private void hop(Step s) {
            if (echo == ticks && up > 0) {
                echo++; // it is in the air just now: as soon as it is down
            } else if (echo == ticks) {
                jump(0.33);
                if (i % 3 == 0) {
                    kit.stage().sparkle(now().plus(0, who.high() + 0.2, 0), Particle.NOTE, 1, 0.2, 0);
                }
            }
            if (s.hop() > 0) {
                jump(s.hop() * (who.baby() ? 1 : Math.max(0.9, Math.min(1.1, Math.sqrt(who.high())))));
                figure.spring();
            }
            if (up > 0 || speed > 0) { // as the game lets an animal fall
                up = Math.max(0, up + speed);
                speed = up <= 0 ? 0 : (speed - 0.08) * 0.98;
            }
        }

        private void act(Act now) {
            if (now == act) {
                if (now != null) {
                    figure.gesture(now, Gesture.GOES_ON);
                }
                return;
            }
            if (act != null) {
                figure.gesture(act, Gesture.ENDS);
                if (act == Act.REAR && who.rears()) {
                    Troupe.shift(figure, who, false);
                }
            }
            act = now;
            if (now != null) {
                figure.gesture(now, Gesture.BEGINS);
                if (now == Act.REAR && who.rears()) {
                    Troupe.shift(figure, who, true);
                    say(this, 0.6);
                }
            }
        }
    }

    // ---- every second, and the end -------------------------------------------------------------------------------------------------------------

    @Override
    public void second() {
        seconds++;
        stand();
        if (open() && ball.rests() && seconds % 14 == 0 && kit.nearest(floor(), 12) != null && !kit.visitors(Area.BALLROOM).isEmpty()) {
            call(0.4);
        }
    }

    @Override
    public void left(UUID player) {
        heights.remove(player);
    }

    @Override
    public void stop() {
        over();
        shut = 0;
        oncemore = false;
        heights.clear();
    }
}
