package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.TeaRules.Answer;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Guest;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import com.dierks.homecraft.pack.CastleArt;
import com.dierks.homecraft.pack.CastleTeaArt;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * The tea party in the Tea Room, for one or more, played by tapping pictures ({@link TeaRules} has its rules).
 *
 * <p>A teapot waits on a bare table. Five taps lay it; animals hop onto the stools, each in a tiny crown, and a cloud over
 * each shows the food it would like, the same little model that stands on the sideboard. Tap a food and it is in your
 * hand; tap a guest, its stool or the plate before it, and it eats, hops and is happy, or shakes its head and giggles.
 * Then there is a cake for each of you, three bites, and a clink of the cups, with petals.
 *
 * <p>For two there is a chair over every free stool: tap one and choose something from pictures, and the wish floats over
 * your head for the other to bring.
 *
 * <p>Whatever is tapped answers, and points on when it is not its turn: a food before the table is laid makes the teapot
 * hop, a guest tapped with an empty hand on the turtle makes the food it wants hop on the sideboard, and a cake that is
 * eaten shows whose isn't. Nothing points on the rabbit or the fox, where the thinking is.
 *
 * <p>What stands on the table is said anew once a second from the rules alone, so nothing can be left lying about and
 * whoever comes in late sees it as it is. A party nobody is at for {@value #EMPTY_SECONDS} seconds clears itself away.
 */
final class TeaParty implements CastleRoom {

    /** Nobody in the room for so long: the table is cleared. */
    static final int EMPTY_SECONDS = 180;
    /** The goodbye after the cheers (ticks). */
    static final int GOODBYE = 160;
    static final int CHEERING = 50;
    /** Nearer the sideboard than this, the wishes close (rabbit, fox). */
    static final double AT_SIDEBOARD = 2.3;
    /** A plate's middle from the table's, and where the cup stands beside it. */
    static final double PLATE = 1.72;
    private static final int CHEW = 12;
    /** The same food tapped again after so long goes back on the sideboard; sooner it was only a second tap (ms). */
    static final long PUT_BACK_MS = 2000;

    /**
     * How a guest sits: its body, how many cushions it needs to look over the table, how far ahead of the stool's middle,
     * where its crown goes (over its feet, ahead of its middle, how big), and how high its wish floats over the cushions.
     */
    private record Look(Body body, int cushions, double ahead, double crownUp, double crownAhead, double crown, double wish,
                        String voice) {
    }

    private static final Map<Guest, Look> LOOKS = Map.of(
            Guest.FOX, new Look(Body.animal(EntityType.FOX, 1.5).young().with(e -> {
                if (e instanceof Fox f) {
                    f.setFoxType(Fox.Type.RED);
                    f.setSitting(true);
                }
            }), 1, 0.2, 0.83, 0.23, 0.75, 1.15, "entity.fox.ambient"),
            Guest.CAT, new Look(Body.animal(EntityType.CAT, 1.7).young().with(e -> {
                if (e instanceof Cat c) {
                    c.setCatType(Cat.Type.CALICO);
                    c.setSitting(true);
                }
            }), 1, 0.15, 0.76, 0.34, 0.68, 1.05, "entity.cat.ambient"),
            Guest.RABBIT, new Look(Body.animal(EntityType.RABBIT, 1.5).young().with(e -> {
                if (e instanceof Rabbit r) {
                    r.setRabbitType(Rabbit.Type.BLACK_AND_WHITE);
                }
            }), 1, 0.2, 0.84, 0.3, 0.55, 1.35, "entity.rabbit.ambient"),
            Guest.PANDA, new Look(Body.animal(EntityType.PANDA, 1.5).young(), 1, 0.05, 0.75, 0.5, 0.8, 1.1,
                    "entity.panda.pre_sneeze"),
            Guest.FROG, new Look(Body.animal(EntityType.FROG, 1.4), 2, 0.2, 0.68, 0.14, 0.6, 0.95, "entity.frog.ambient"),
            Guest.PARROT, new Look(Body.animal(EntityType.PARROT, 1.5).with(e -> {
                if (e instanceof Parrot p) {
                    p.setVariant(Parrot.Variant.RED);
                    p.setSitting(true);
                }
            }), 1, 0.2, 0.98, 0.33, 0.42, 1.4, "entity.parrot.ambient"),
            Guest.CHICK, new Look(Body.animal(EntityType.CHICKEN, 2.1).young(), 2, 0.15, 0.78, 0.1, 0.55, 1.0,
                    "entity.chicken.ambient"),
            Guest.AXOLOTL, new Look(Body.animal(EntityType.AXOLOTL, 1.8).young(), 2, 0.2, 0.33, 0.34, 0.6, 0.85,
                    "entity.axolotl.idle_air"));

    /** A cushion's height, and how high a stool's seat is. */
    private static final double CUSHION = 0.3;
    private static final double STOOL = 0.5;

    private final CastleKit kit;
    private final CastleSet set;
    private final LongSupplier clock;
    private final TeaRules rules;
    private final LevelStand stand;
    /** What each player carries. */
    private final Map<UUID, Food> hands = new HashMap<>();
    /** Who is by the sideboard now. */
    private final Set<UUID> fetching = new HashSet<>();
    /** When each last tapped the food they carry. */
    private final Map<UUID, Long> taken = new HashMap<>();
    /** What was just served at a seat and is still being eaten. */
    private final Map<Integer, Serving> eating = new HashMap<>();
    /** The seats whose animal has landed on its cushions: only now does its wish show. */
    private final Set<Integer> seated = new HashSet<>();
    /** The wishes each player sees open, as last looked. */
    private final Map<UUID, Set<Integer>> reading = new HashMap<>();
    private Phase shown = Phase.BARE;
    private int cloth;
    private int empty;
    private int ticks;
    /** When it was over. */
    private int over;

    /** One food served: the same object as long as it is that one that is being eaten. */
    private static final class Serving {
        final Food food;

        Serving(Food food) {
            this.food = food;
        }
    }

    /** @param clock now (ms) */
    TeaParty(CastleKit kit, LongSupplier clock) {
        this.kit = kit;
        this.set = kit.set();
        this.clock = clock;
        this.rules = new TeaRules(kit.random());
        this.stand = new LevelStand(kit, set, CastleActivity.TEA);
        CastleTaps taps = kit.taps();
        taps.answer(CastleSite.TABLE, this::table);
        taps.answer(CastleSite.FOOD, tap -> take(tap.player(), tap.number()));
        taps.answer(CastleSite.SEAT, tap -> seat(tap.player(), tap.number()));
        taps.answer(CastleTaps.VISITOR, tap -> {
            int seat = tap.on() == null ? -1 : rules.place(tap.on().getUniqueId());
            if (seat >= 0 && tap.on().getUniqueId().equals(rules.guest(seat))) {
                offer(tap.player(), seat);
            }
        });
    }

    @Override
    public CastleActivity activity() {
        return CastleActivity.TEA;
    }

    /** While everybody cheers; the animals' goodbye may well have a rose over it. */
    @Override
    public boolean busy() {
        return rules.phase() == Phase.OVER && ticks - over < CHEERING;
    }

    /** For the tests. */
    TeaRules rules() {
        return rules;
    }

    Food hand(UUID player) {
        return hands.get(player);
    }

    // ---- places --------------------------------------------------------------------------------------------------------------

    /** The middle of the table's top. */
    private Spot middle() {
        return kit.site().spot("table");
    }

    /** A stool's seat, facing the table. */
    private Spot stool(int seat) {
        CastleSite.Seat s = kit.site().stools().get(seat);
        return new Spot(s.at().x() + 0.5, s.at().y() + STOOL, s.at().z() + 0.5, 0, 0).facing(middle());
    }

    /** The plate before a stool, its near side to whoever sits there. */
    private Spot plate(int seat) {
        Spot m = middle();
        Spot s = stool(seat);
        double far = m.from(s);
        return new Spot(m.x() + (s.x() - m.x()) / far * PLATE, m.y() + TOP, m.z() + (s.z() - m.z()) / far * PLATE, 0, 0)
                .facing(s);
    }

    /** The cloth lies this thick on the table. */
    private static final double TOP = 0.055;

    private Spot sideboard(int n) {
        CastleSite.Cell c = kit.site().foods().get(n);
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, -90, 0);
    }

    /** Where a guest sits: on its cushions. */
    private Spot perch(int seat, Look look) {
        return stool(seat).ahead(look.ahead(), 0).plus(0, look.cushions() * CUSHION, 0);
    }

    private static String name(int seat) {
        return "guest." + seat;
    }

    // ---- taps ------------------------------------------------------------------------------------------------------------------

    /** A tap on the table, or on the teapot: whatever it is for now. */
    private void table(CastleTaps.Tap tap) {
        Player p = tap.player();
        UUID id = p.getUniqueId();
        switch (rules.phase()) {
            case BARE, LAYING -> lay(p);
            case SERVING -> {
                int seat = nearest(tap.at());
                if (seat >= 0) {
                    offer(p, seat);
                } else {
                    clatter(tap.at());
                }
            }
            case CAKE -> {
                int left = rules.bite(id, clock.getAsLong());
                if (left >= 0) {
                    Spot at = plate(rules.place(id));
                    kit.stage().sound(at, "entity.generic.eat", 0.8, 1.1 + 0.1 * left);
                    kit.stage().crumbs(at.plus(0, 0.35, 0), CastleArt.get("castle_cake_3").material(), 8);
                    if (left == 0) {
                        kit.stage().sparkle(at.plus(0, 0.6, 0), Particle.HEART, 3, 0.25, 0);
                    }
                    show();
                } else {
                    waiting("cake.", tap.at());
                }
            }
            case CHEERS -> {
                if (rules.clink(id, clock.getAsLong())) {
                    int seat = rules.place(id);
                    kit.stage().sound(seat < 0 ? middle() : plate(seat), "block.note_block.bell", 1, 1.6);
                    kit.stage().sound(middle(), "block.amethyst_block.chime", 1, 1.4);
                    if (seat >= 0) {
                        set.props().bounce("cup." + seat);
                        kit.stage().sparkle(plate(seat).plus(0, 0.5, 0), Particle.END_ROD, 5, 0.15, 0.02);
                    }
                    show();
                } else {
                    waiting("cheers.", tap.at());
                }
            }
            case OVER -> {
            }
        }
    }

    /** Done already: whoever isn't has a cake or a cup that hops. */
    private void waiting(String what, Spot at) {
        boolean any = false;
        for (UUID id : rules.waitedFor()) {
            int seat = rules.place(id);
            if (set.props().has(what + seat)) {
                set.props().bounce(what + seat);
                kit.stage().sound(plate(seat), "block.note_block.chime", 0.6, 1.2);
                any = true;
            }
        }
        if (!any) {
            clatter(at);
        }
    }

    /** A tap that means nothing now: the pot, the cakes or whatever is nearest on the table hops and clinks. */
    private void clatter(Spot at) {
        String best = null;
        double least = Double.MAX_VALUE;
        List<String> things = new ArrayList<>(List.of("teapot", "stand", "candles"));
        for (int i = 0; i < TeaRules.SEATS; i++) {
            things.add("plate." + i);
        }
        for (String t : things) {
            Prop p = set.props().get(t);
            if (p != null && p.at().from(at) < least) {
                least = p.at().from(at);
                best = t;
            }
        }
        if (best != null) {
            set.props().bounce(best);
            kit.stage().sound(set.props().get(best).at(), "block.amethyst_block.hit", 0.8, 1.5);
        }
    }

    /** The stool whose plate a tap on the table was nearest to, or -1 when it was in the middle. */
    private int nearest(Spot at) {
        int best = -1;
        double least = 1.1;
        for (int i = 0; i < TeaRules.SEATS; i++) {
            if (!rules.wants(i).isEmpty() && plate(i).from(at) < least) {
                least = plate(i).from(at);
                best = i;
            }
        }
        return best;
    }

    private void lay(Player p) {
        UUID id = p.getUniqueId();
        long now = clock.getAsLong();
        if (rules.phase() == Phase.BARE) {
            cloth = (cloth + 1 + kit.random().nextInt(CastleTeaArt.CLOTHS.size() - 1)) % CastleTeaArt.CLOTHS.size();
        }
        SkillLevel level = kit.levels().level(id, CastleActivity.TEA);
        for (Player other : kit.visitors(Area.TEA_ROOM)) { // her first party is the turtle's, whoever taps the pot
            SkillLevel theirs = kit.levels().level(other.getUniqueId(), CastleActivity.TEA);
            level = theirs.ordinal() < level.ordinal() ? theirs : level;
        }
        int laid = rules.lay(id, level, now);
        if (laid == 0) {
            return;
        }
        kit.stage().sound(middle(), laid == 1 ? "block.wool.place" : laid == 5 ? "item.flintandsteel.use"
                : "block.decorated_pot.place", 0.8, 1.2);
        kit.stage().sound(middle(), "block.note_block.chime", 0.7, 0.8 + laid * 0.2);
        kit.stage().sparkle(middle().plus(0, 0.3, 0), Particle.HAPPY_VILLAGER, 6, 0.8, 0);
        show();
    }

    /** A food from the sideboard, into the hand (another one: instead of the last; the same again: back). */
    private void take(Player p, int n) {
        if (n < 0 || n >= Food.values().length) {
            return;
        }
        UUID id = p.getUniqueId();
        long now = clock.getAsLong();
        rules.stirred(id, now);
        set.props().bounce("food." + n);
        if (rules.phase() != Phase.SERVING) {
            kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4); // nobody is hungry yet
            if (rules.phase() == Phase.BARE || rules.phase() == Phase.LAYING) {
                set.after(8, this::call); // that comes first
            }
            return;
        }
        Food f = Food.values()[n];
        Long last = taken.put(id, now);
        if (f == hands.get(id)) {
            if (last != null && now - last >= PUT_BACK_MS) {
                putBack(p);
            } else {
                kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4); // it is in her hand already
            }
            return;
        }
        if (!kit.hands().give(p, this, f.art(), f.label(), false, () -> hands.remove(id))) {
            kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4); // their hand is full: a jewel to be hidden
            return;
        }
        hands.put(id, f);
        rules.atSideboard(id); // whose it was has to be remembered
        kit.stage().sound(p, "entity.item.pickup", 0.6, 1.2);
    }

    /** What they carry is on the sideboard again. */
    private void putBack(Player p) {
        if (hands.remove(p.getUniqueId()) != null) {
            kit.hands().empty(p, this);
            kit.stage().sound(p, "entity.item.pickup", 0.6, 0.8);
        }
    }

    /** The teapot hops and chimes: here is where it begins. */
    private void call() {
        set.props().bounce("teapot");
        kit.stage().sound(middle(), "block.note_block.chime", 0.8, 1.2);
        kit.stage().sparkle(middle().plus(0, 1.1, 0), Particle.HAPPY_VILLAGER, 4, 0.3, 0);
    }

    /** That food hops on the sideboard, three times: this is the one, over there. */
    private void point(Food f) {
        Spot at = sideboard(f.ordinal());
        for (int i = 0; i < 3; i++) {
            set.after(8 + i * 12, () -> {
                set.props().bounce("food." + f.ordinal());
                kit.stage().sound(at, "block.note_block.chime", 0.8, 1.5);
                kit.stage().sparkle(at.plus(0, 0.7, 0), Particle.HAPPY_VILLAGER, 2, 0.2, 0);
            });
        }
    }

    /** A tap on a stool, or on whoever is on it. */
    private void seat(Player p, int seat) {
        UUID id = p.getUniqueId();
        // one's own stool: to think again about one's wish, or to make one while tea is served
        boolean mine = rules.place(id) == seat && two() && rules.maySit(id, seat) && !hands.containsKey(id)
                && (rules.phase() == Phase.SERVING || id.equals(rules.guest(seat)));
        if (chair(seat) || mine) {
            putBack(p); // a guest is waited on
            kit.stage().sound(p, "ui.button.click", 0.4, 1.4);
            kit.screens().askWish(p, food -> sit(p, seat, food));
        } else if (rules.phase() == Phase.SERVING) {
            offer(p, seat);
        } else { // laying the table, eating cake and lifting a cup go from any stool as well
            table(new CastleTaps.Tap(p, CastleSite.TABLE, stool(seat), null));
        }
    }

    /** Whether a chair to sit down on hangs over this stool: whoever taps it may, whatever they carry. */
    private boolean chair(int seat) {
        return rules.free(seat) && two() && (rules.phase() == Phase.LAYING || rules.phase() == Phase.SERVING);
    }

    private void sit(Player p, int seat, Food food) {
        if (rules.wish(p.getUniqueId(), seat, food, clock.getAsLong())) {
            kit.stage().sound(stool(seat), "block.wool.place", 0.8, 1);
            kit.stage().sound(stool(seat), "block.note_block.chime", 0.8, 1.4);
            show();
        } else {
            kit.stage().sound(p, "block.note_block.bass", 0.6, 0.8);
        }
    }

    /** Whether there are two at tea: a chair for one is no good without somebody to bring them something. */
    private boolean two() {
        return kit.visitors(Area.TEA_ROOM).size() >= 2;
    }

    /** What is in the hand, for whoever sits there. */
    private void offer(Player p, int seat) {
        UUID id = p.getUniqueId();
        Food food = hands.get(id);
        Answer a = rules.offer(id, seat, food, clock.getAsLong());
        Figure f = set.figures().get(name(seat));
        Spot face = f != null ? f.at().plus(0, 0.6, 0) : stool(seat).plus(0, 1.2, 0);
        Guest animal = rules.animal(seat);
        String voice = animal == null ? "block.note_block.bit" : LOOKS.get(animal).voice();
        if (f != null && a != Answer.NOTHING) {
            Spot them = kit.stage().where(p);
            if (them != null && a != Answer.RIGHT) {
                f.face(them);
                set.after(30, () -> back(seat));
            }
        }
        switch (a) {
            case RIGHT -> {
                hands.remove(id);
                kit.hands().empty(p, this);
                eat(seat, food, f, face, voice);
            }
            case WRONG -> { // a giggle: nothing is lost
                if (f != null) {
                    f.shake();
                }
                kit.stage().sound(face, voice, 1, 1.7);
                kit.stage().sound(face, "block.note_block.bit", 0.7, 1.5);
                set.after(3, () -> kit.stage().sound(face, "block.note_block.bit", 0.7, 1.3));
                set.after(6, () -> kit.stage().sound(face, "block.note_block.bit", 0.7, 1.5));
            }
            case SHOWN -> {
                kit.stage().sound(face, "block.note_block.chime", 0.6, 1.3);
                if (f != null) {
                    f.hop(1);
                }
                if (food == null && (rules.level() == SkillLevel.EASY || rules.helped())) {
                    point(rules.wants(seat).get(0));
                }
            }
            case NOTHING -> {
                if (f != null) { // happy already
                    f.hop(1);
                    kit.stage().sparkle(face, Particle.HEART, 1, 0.2, 0);
                    kit.stage().sound(face, voice, 0.7, 1.4);
                } else {
                    clatter(plate(seat));
                }
            }
        }
        show();
    }

    /** It turns to the table again. */
    private void back(int seat) {
        Figure f = set.figures().get(name(seat));
        if (f != null) {
            f.face(middle());
        }
    }

    /** Right: munching, crumbs, a hop, hearts; the food is on the plate meanwhile. */
    private void eat(int seat, Food food, Figure f, Spot face, String voice) {
        Serving now = new Serving(food);
        eating.put(seat, now); // whatever was on the plate still is eaten up
        set.props().take("served." + seat);
        Spot plate = plate(seat);
        kit.stage().sound(face, "block.note_block.chime", 0.9, 1.6);
        back(seat);
        for (int i = 1; i <= 3; i++) {
            int bite = i;
            set.after(i * CHEW, () -> {
                if (eating.get(seat) != now) {
                    return;
                }
                kit.stage().sound(plate, food.drink() ? "entity.generic.drink" : "entity.generic.eat", 0.8, 1.2);
                kit.stage().crumbs(plate.plus(0, 0.4, 0), CastleArt.get(food.art()).material(), 6);
                set.props().size("served." + seat, FOOD_ON_PLATE * (1 - bite * 0.22), 4);
                if (f != null) {
                    f.nod();
                }
            });
        }
        set.after(4 * CHEW, () -> {
            if (!eating.remove(seat, now)) {
                return;
            }
            kit.stage().sparkle(face.plus(0, 0.4, 0), Particle.HEART, 5, 0.3, 0);
            kit.stage().sound(face, voice, 1, 1.4);
            if (f != null) {
                f.hop(2);
            }
            show();
        });
    }

    private static final double FOOD_ON_PLATE = 0.62;

    // ---- every tick, every second -------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        ticks++;
        if (rules.phase() != Phase.SERVING) {
            return;
        }
        if (ticks % 4 == 0) {
            for (Player p : kit.visitors()) {
                Spot at = kit.stage().where(p);
                boolean near = at != null && kit.site().area(at.x(), at.y(), at.z()) == Area.TEA_ROOM
                        && at.x() - sideboard(0).x() < AT_SIDEBOARD;
                if (near && fetching.add(p.getUniqueId())) {
                    rules.atSideboard(p.getUniqueId());
                } else if (!near) {
                    fetching.remove(p.getUniqueId());
                }
            }
            wishes();
        }
    }

    @Override
    public void second() {
        List<UUID> here = new ArrayList<>();
        kit.visitors(Area.TEA_ROOM).forEach(p -> here.add(p.getUniqueId()));
        if (rules.phase() != Phase.BARE) {
            empty = here.isEmpty() ? empty + 1 : 0;
            if (empty >= EMPTY_SECONDS) {
                clear();
            } else if (!here.isEmpty()) {
                rules.present(here, clock.getAsLong());
            }
        } else if (ticks % 40 < 20 && !here.isEmpty()) { // it is ready when you are
            kit.stage().sparkle(middle().plus(0, 1.1, 0), Particle.HAPPY_VILLAGER, 1, 0.3, 0);
            set.props().bounce("teapot");
        }
        for (Food f : Food.values()) {
            set.props().put("food." + f.ordinal(), Prop.art(f.art(), sideboard(f.ordinal())).scale(1.05));
        }
        stand.second(kit.site().spot("tea_level"));
        show();
    }

    // ---- what is to be seen ----------------------------------------------------------------------------------------------------------

    /** The table, the guests and their wishes as the rules have them now. */
    private void show() {
        Phase phase = rules.phase();
        if (phase != shown) {
            Phase was = shown;
            shown = phase;
            turned(was, phase);
        }
        table();
        guests();
        wishes();
    }

    /** The party has come to its next step. */
    private void turned(Phase was, Phase now) {
        if (now == Phase.CAKE) {
            kit.stage().sound(middle(), "entity.player.levelup", 0.6, 1.5);
        }
        if (now == Phase.CHEERS) {
            kit.stage().sound(middle(), "block.amethyst_block.chime", 1, 1.1); // the cups are coming
        }
        if (now == Phase.OVER) {
            over();
        }
    }

    private void table() {
        CastleProps props = set.props();
        int laid = rules.laid();
        Phase phase = rules.phase();
        Spot m = middle();
        if (laid >= 1) {
            props.grow("cloth", Prop.art("castle_cloth_" + CastleTeaArt.CLOTHS.get(cloth), m.plus(0, 0.01, 0))
                    .scale(CastleTeaArt.CLOTH_SCALE));
        } else {
            props.take("cloth");
        }
        // the teapot makes room for the cakes
        Spot pot = m.turned(-90);
        props.put("teapot", laid >= 4 ? Prop.art("castle_teapot", pot.plus(-0.9, TOP, 0)).scale(0.55)
                : Prop.art("castle_teapot", pot.plus(0, laid >= 1 ? TOP : 0, 0)));
        if (phase == Phase.BARE || phase == Phase.LAYING) {
            props.tap("table.tap", m, 1.1, 1.1, CastleSite.TABLE); // aiming at the teapot is aiming at the table
        } else {
            props.take("table.tap"); // it would be in the way of whoever sits behind it
        }
        if (laid >= 4) {
            props.grow("stand", Prop.art("castle_cake_stand", m.plus(0, TOP, 0)).scale(0.72));
        } else {
            props.take("stand");
        }
        if (laid >= 5) {
            props.put("candles", Prop.art(phase == Phase.OVER ? "castle_candles" : "castle_candles_lit",
                    m.plus(0.9, TOP, 0).turned(-90)).scale(0.95));
        } else {
            props.take("candles");
        }
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            String whose = whose(seat);
            Spot plate = plate(seat);
            if (whose != null && laid >= 2) {
                props.put("plate." + seat, Prop.art("castle_plate_" + whose, plate).scale(1.15));
            } else {
                props.take("plate." + seat);
            }
            if (whose != null && laid >= 3) {
                Prop cup = Prop.art("castle_cup_" + whose, plate.ahead(-0.18, 0.56)).scale(0.72);
                boolean mine = phase == Phase.CHEERS && player(seat) != null && !rules.clinked(player(seat));
                props.put("cup." + seat, mine ? cup.light(15) : cup);
                if (mine) {
                    props.grow("cheers." + seat, Prop.art("castle_cup_" + whose, plate.plus(0, 0.75, 0)).scale(1.2).upright()
                            .light(15));
                } else {
                    props.take("cheers." + seat);
                }
            } else {
                props.take("cup." + seat);
                props.take("cheers." + seat);
            }
            Serving served = eating.get(seat);
            if (served != null) {
                if (!props.has("served." + seat)) {
                    props.put("served." + seat, Prop.art(served.food.art(), plate.plus(0, 0.06, 0)).scale(FOOD_ON_PLATE));
                }
            } else {
                props.take("served." + seat);
            }
            int cake = player(seat) == null ? 0 : rules.cake(player(seat));
            if (cake > 0) {
                props.put("cake." + seat, Prop.art("castle_cake_" + cake, plate.plus(0, 0.06, 0)).scale(0.85));
            } else {
                props.take("cake." + seat);
            }
            // a chair to sit down on, for whoever would rather be waited on
            if (chair(seat)) {
                props.put("chair." + seat, Prop.art("castle_chair", stool(seat).plus(0, 0.75, 0)).scale(0.8).upright().light(15));
                props.tap("chair." + seat, stool(seat), 0.9, 1.5, CastleSite.SEAT + seat);
            } else {
                props.take("chair." + seat);
            }
        }
    }

    /** Whose stool this is, a guest's or a player's, as the colour of their things; {@code null}: nobody's. */
    private String whose(int seat) {
        if (rules.animal(seat) != null) {
            return "white";
        }
        List<UUID> all = rules.players();
        int n = 0;
        for (UUID id : all) {
            if (rules.place(id) >= 0) {
                n++;
                if (rules.place(id) == seat) {
                    return n == 1 ? "pink" : n == 2 ? "blue" : "white";
                }
            }
        }
        return null;
    }

    private UUID player(int seat) {
        for (UUID id : rules.players()) {
            if (rules.place(id) == seat) {
                return id;
            }
        }
        return null;
    }

    /** The animals come when the table is laid: one after the other, a leap from behind their stool onto it. */
    private void guests() {
        if (rules.phase() == Phase.BARE || rules.phase() == Phase.LAYING || rules.phase() == Phase.OVER) {
            return;
        }
        int n = 0;
        for (int seat : new int[]{2, 3, 0, 1}) {
            Guest g = rules.animal(seat);
            if (g == null) {
                continue;
            }
            Look look = LOOKS.get(g);
            for (int c = 0; c < look.cushions(); c++) {
                set.props().put("cushion." + seat + "." + c, Prop.art("castle_cushion", stool(seat).ahead(0.14, 0)
                        .plus(0, c * CUSHION, 0)));
            }
            if (set.figures().get(name(seat)) == null) {
                arrive(seat, look, n);
            }
            n++;
        }
    }

    private void arrive(int seat, Look look, int nth) {
        Spot floor = stool(seat).ahead(-1.4, 0).plus(0, -STOOL, 0);
        Spot on = perch(seat, look);
        Figure f = set.figures().add(name(seat), look.body(), floor).wear("castle_crown", look.crownUp(), look.crownAhead(),
                look.crown());
        kit.stage().sparkle(floor.plus(0, 0.5, 0), Particle.POOF, 6, 0.2, 0.02);
        f.hop(1 + nth);
        set.after(10 + nth * 10, () -> {
            if (set.figures().get(name(seat)) == f) {
                kit.stage().sound(floor, look.voice(), 1, 1.3);
                f.leap(on, 0.7, 12, () -> {
                    f.tap(CastleSite.SEAT + seat, 1.0, 1.2);
                    f.hop(1);
                    kit.stage().sound(on, "block.wool.place", 0.7, 1.2);
                    seated.add(seat);
                    rules.showAll(seat, clock.getAsLong()); // time to look begins now
                    fetching.forEach(rules::atSideboard);
                    wishes();
                });
            }
        });
    }

    /** The clouds: a wish to be seen, or three dots where one has closed; each player sees them as it is for them. */
    private void wishes() {
        for (int n = 0; n < TeaRules.SEATS; n++) {
            int seat = n;
            CastleProps props = set.props();
            String key = "wish." + seat;
            List<Food> wants = rules.phase() == Phase.SERVING ? rules.wants(seat) : List.of();
            Guest animal = rules.animal(seat);
            if (wants.isEmpty() || animal != null && !seated.contains(seat)) {
                props.takeAll(key);
                continue;
            }
            Spot at = animal != null ? perch(seat, LOOKS.get(animal)).plus(0, LOOKS.get(animal).wish(), 0) : over(seat);
            Predicate<Player> reads = p -> rules.open(seat, p.getUniqueId(), clock.getAsLong());
            double wide = wants.size() > 1 ? 1.35 : 1.05;
            cloud(key + ".cloud", Prop.art("castle_wish", at.turned(0)).scale(wide).only(reads), animal == null);
            cloud(key + ".shut", Prop.art("castle_wish_shut", at.turned(0)).scale(0.7).only(reads.negate()), animal == null);
            for (int i = 0; i < 2; i++) {
                String food = key + ".food" + i;
                if (i < wants.size()) {
                    double side = wants.size() == 1 ? 0 : i == 0 ? 0.36 : -0.36;
                    cloud(food, Prop.art(wants.get(i).art(), at.turned(0)).scale(0.62)
                            .shift(side, 0.62 * wide - 0.22, 0.2 * wide).only(reads), animal == null);
                } else {
                    props.take(food);
                }
            }
        }
        for (Player p : kit.visitors()) { // a soft plop for whoever one closes to
            Set<Integer> open = new HashSet<>();
            boolean closed = false;
            for (int seat = 0; seat < TeaRules.SEATS; seat++) {
                if (rules.open(seat, p.getUniqueId(), clock.getAsLong())
                        && (rules.animal(seat) == null || seated.contains(seat))) {
                    open.add(seat);
                } else if (reading.getOrDefault(p.getUniqueId(), Set.of()).contains(seat) && !rules.wants(seat).isEmpty()) {
                    closed = true;
                }
            }
            reading.put(p.getUniqueId(), open);
            if (closed && rules.phase() == Phase.SERVING) {
                kit.stage().sound(p, "entity.item.pickup", 0.35, 0.7);
            }
        }
    }

    /** A piece of a cloud, bright and turned to whoever looks; one over a player glides along with them. */
    private void cloud(String name, Prop prop, boolean glides) {
        if (glides) {
            set.props().glide(name, prop.at(), 4);
        }
        set.props().put(name, prop.upright().light(15));
    }

    /** Over the head of a player who sits as a guest, while they are near their stool; else over the stool. */
    private Spot over(int seat) {
        UUID id = rules.guest(seat);
        for (Player p : kit.visitors()) {
            if (p.getUniqueId().equals(id)) {
                Spot at = kit.stage().where(p);
                if (at != null && at.from(stool(seat)) < 5) {
                    return new Spot(at.x(), at.y() + 2.15, at.z(), 0, 0);
                }
            }
        }
        return stool(seat).plus(0, 1.3, 0);
    }

    // ---- the end ----------------------------------------------------------------------------------------------------------------------------

    /** Cheers! The count first, then the show: petals, bells, everybody hops, and the animals go home. */
    private void over() {
        over = ticks;
        List<Player> done = new ArrayList<>();
        Set<UUID> earned = rules.earned();
        for (Player p : kit.visitors()) {
            if (earned.contains(p.getUniqueId())) {
                done.add(p);
            }
        }
        kit.evening().finished(done, CastleActivity.TEA);
        Spot m = middle();
        kit.stage().sound(m, "block.candle.extinguish", 1, 1);
        kit.stage().sparkle(m.plus(0.9, 0.9, 0), Particle.SMOKE, 6, 0.15, 0.01);
        double[] tune = {1, 1.26, 1.5, 2};
        for (int i = 0; i < tune.length; i++) {
            double pitch = tune[i];
            set.after(6 + i * 5, () -> kit.stage().sound(m, "block.note_block.bell", 1, pitch));
        }
        for (int i = 0; i < 6; i++) {
            set.after(1 + i * 15, () -> kit.stage().sparkle(m.plus(0, 4, 0), Particle.CHERRY_LEAVES, 25, 2.2, 0));
        }
        hands.keySet().forEach(this::empties);
        hands.clear();
        int n = 0;
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            Figure f = set.figures().get(name(seat));
            if (f != null) {
                f.hop(4);
                int s = seat;
                set.after(80 + 12 * n++, () -> goodbye(s));
            }
        }
        set.after(GOODBYE, this::clear);
    }

    private void goodbye(int seat) {
        Figure f = set.figures().get(name(seat));
        if (f != null) {
            Spot floor = stool(seat).ahead(-1.4, 0).plus(0, -STOOL, 0);
            f.leap(floor, 0.6, 12, () -> {
                kit.stage().sparkle(floor.plus(0, 0.5, 0), Particle.POOF, 8, 0.25, 0.02);
                set.figures().remove(name(seat));
                set.props().takeAll("cushion." + seat);
            });
        }
    }

    private void empties(UUID id) {
        for (Player p : kit.visitors()) {
            if (p.getUniqueId().equals(id)) {
                kit.hands().empty(p, this);
            }
        }
    }

    /** A bare table with a teapot again, and whatever anybody carried is back on the sideboard. */
    private void clear() {
        hands.keySet().forEach(this::empties);
        forget();
        set.clear();
        if (!kit.visitors().isEmpty()) {
            second();
        }
    }

    private void forget() {
        rules.clear();
        hands.clear();
        fetching.clear();
        taken.clear();
        eating.clear();
        seated.clear();
        reading.clear();
        shown = Phase.BARE;
        empty = 0;
    }

    @Override
    public void left(UUID player) {
        hands.remove(player);
        kit.hands().left(player);
        taken.remove(player);
        fetching.remove(player);
        reading.remove(player);
        rules.left(player, clock.getAsLong());
        if (!kit.visitors().isEmpty()) {
            show();
        }
    }

    @Override
    public void stop() {
        forget();
    }
}
