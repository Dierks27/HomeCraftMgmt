package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleFigures.Figure;
import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleStage.Body;
import com.dierks.homecraft.games.castle.CastleStage.Burst;
import com.dierks.homecraft.games.castle.TeaRules.Answer;
import com.dierks.homecraft.games.castle.TeaRules.Course;
import com.dierks.homecraft.games.castle.TeaRules.Food;
import com.dierks.homecraft.games.castle.TeaRules.Guest;
import com.dierks.homecraft.games.castle.TeaRules.Phase;
import com.dierks.homecraft.pack.CastleArt;
import com.dierks.homecraft.pack.CastleTeaArt;
import org.bukkit.DyeColor;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * The castle's dinner in the Tea Room, for one or more, played by tapping pictures ({@link TeaRules} has its rules).
 *
 * <p>A teapot waits on a bare table. Five taps lay it; animals hop onto the stools, each in a tiny crown, and a silver lid
 * hops in the middle. Tap it, and clouds over the guests show the dishes they would like, the same little models that stand
 * on the sideboard. Tap a dish and it is in your hand; tap a guest, its cloud, its stool or its place at the table, and it
 * eats, hops and is happy, or shakes its head and giggles. Course after course, each with dishes of its own; then a cake
 * for each of you, three bites, and a clink of the cups, with petals.
 *
 * <p><b>How hard it is</b> can be seen from anywhere: the turtle, the rabbit or the fox stands in the middle of the table,
 * and the cloth has its colour. On the fox the guests tell their wishes once, one after another, and three golden bells
 * stand on the table: ring one, and they all say it again. The row of pictures over the sideboard is the menu: what was
 * served is bright, what comes now hops; and over the furthest course somebody ever served on the fox there is a small
 * crown, for them to see.
 *
 * <p>For two there is a chair over every free stool (not on the fox): tap one and choose something from pictures, and the
 * wish floats over your head for the other to bring.
 *
 * <p>Whatever is tapped answers, and points on when it is not its turn: a dish before the table is laid makes the teapot
 * hop, a guest tapped with an empty hand on the turtle makes the dish it wants hop on the sideboard, and a cake that is
 * eaten shows whose isn't. Nothing points on the rabbit or the fox, where the thinking is.
 *
 * <p>What stands on the table is said anew once a second from the rules alone, so nothing can be left lying about and
 * whoever comes in late sees it as it is. A party nobody is at for {@value #EMPTY_SECONDS} seconds clears itself away.
 */
final class TeaParty implements CastleRoom {

    /** The fox's bells, the cake that may be had instead of another course, and a place at the table (its number: a stool). */
    static final String TEABELL = "teabell:";
    static final String TEACAKE = "teacake";
    static final String PLACE = "place:";
    /** The furthest course of the fox's somebody ever served ({@link CastleLevels#note}). */
    static final String BEST = "tea.best";

    /** Nobody in the room for so long: the table is cleared. */
    static final int EMPTY_SECONDS = 180;
    /** The goodbye after the cheers (ticks). */
    static final int GOODBYE = 160;
    static final int CHEERING = 50;
    /** Nearer the sideboard than this, the wishes close (rabbit). */
    static final double AT_SIDEBOARD = 2.3;
    /** The fox's guests tell their wishes only while somebody who plays is so near the table's middle, to see them all. */
    static final double AT_TABLE = 6.5;
    /** But after so long under the lid they tell them to whoever is there (ms). */
    static final long LID_PATIENCE_MS = 60_000;
    /** A plate's middle from the table's, and where the cup stands beside it. */
    static final double PLATE = 1.72;
    private static final int CHEW = 12;
    /** The same food tapped again after so long goes back on the sideboard; sooner it was only a second tap (ms). */
    static final long PUT_BACK_MS = 2000;
    /** Changing seats takes so long (ticks). */
    private static final int SWAP = 24;

    /**
     * How a guest sits: its body, how many cushions it needs to look over the table, how far ahead of the stool's middle,
     * where its crown goes (over its feet, ahead of its middle, how big), and how high its wish floats over the cushions.
     */
    private record Look(Body body, int cushions, double ahead, double crownUp, double crownAhead, double crown, double wish,
                        String voice) {
    }

    private static final Map<Guest, Look> LOOKS = Map.of(
            Guest.PIG, new Look(Body.animal(EntityType.PIG, 1.5).young(), 1, 0.05, 0.92, 0.37, 0.72, 1.25, "entity.pig.ambient"),
            Guest.CAT, new Look(Body.animal(EntityType.CAT, 1.7).young().with(e -> {
                if (e instanceof Cat c) {
                    c.setCatType(Cat.Type.CALICO);
                    c.setSitting(true);
                }
            }), 1, 0.15, 0.76, 0.34, 0.68, 1.05, "entity.cat.ambient"),
            Guest.LAMB, new Look(Body.animal(EntityType.SHEEP, 1.4).young().with(e -> {
                if (e instanceof Sheep s) {
                    s.setColor(DyeColor.WHITE);
                }
            }), 1, 0.05, 1.12, 0.3, 0.62, 1.45, "entity.sheep.ambient"),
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
    /** The cloth lies this thick on the table. */
    private static final double TOP = 0.055;
    /** What stands to the west and to the east of the table's middle does so this far from it. */
    private static final double BESIDE = 0.72;
    private static final double STAND = 0.72;
    private static final double LID = 0.95;
    private static final double FOOD_ON_PLATE = 0.62;
    /** The cloths of the turtle, the rabbit and the fox. */
    private static final List<String> CLOTHS = List.of("mint", "pink", "peach");
    /** The menu's picture for a course of each kind; a feast has a star. */
    private static final Map<TeaRules.Kind, String> MENU = Map.of(TeaRules.Kind.STARTER, Food.TOMATO_SOUP.art(),
            TeaRules.Kind.MAIN, Food.PIZZA.art(), TeaRules.Kind.DRINK, Food.LEMONADE.art(), TeaRules.Kind.SWEET,
            Food.DONUT.art());
    private static final double MENU_APART = 1.05;
    private static final int[] GOLD = {0xFFD94F, 0xFFF3B0};

    private final CastleKit kit;
    private final CastleSet set;
    private final LongSupplier clock;
    private final TeaRules rules;
    private final LevelStand stand;
    /** How hard this party is, as it began; {@code null} until the table is laid. */
    private CastleLevels.Round round;
    /** What each player carries. */
    private final Map<UUID, Food> hands = new HashMap<>();
    /** Who is by the sideboard now. */
    private final Set<UUID> fetching = new HashSet<>();
    /** When each last tapped the food they carry. */
    private final Map<UUID, Long> taken = new HashMap<>();
    /** What was just served at a seat and is still being eaten. */
    private final Map<Integer, Serving> eating = new HashMap<>();
    /** The guests that sit on their cushions: only over them a cloud shows. */
    private final Set<Guest> seated = EnumSet.noneOf(Guest.class);
    /** The wishes each player sees open, as last looked. */
    private final Map<UUID, Set<Integer>> reading = new HashMap<>();
    /** Until when a cup is in the air, by its stool (ticks). */
    private final Map<Integer, Integer> lifted = new HashMap<>();
    private Phase shown = Phase.BARE;
    /** Whose turn it was to tell, as last looked, and how many have. */
    private int teller = -1;
    private int told;
    private long lidSince;
    private int empty;
    private int ticks;
    private int seconds;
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
        this.stand = new LevelStand(kit, set, CastleActivity.TEA, this::chosen);
        CastleTaps taps = kit.taps();
        taps.answer(CastleSite.TABLE, this::table);
        taps.answer(CastleSite.FOOD, tap -> take(tap.player(), tap.number()));
        taps.answer(CastleSite.SEAT, tap -> seat(tap.player(), tap.number()));
        taps.answer(TEABELL, tap -> ring(tap.player(), tap.number()));
        taps.answer(TEACAKE, tap -> cakeNow(tap.player()));
        taps.answer(PLACE, tap -> place(tap.player(), tap.number()));
        taps.answer(CastleTaps.VISITOR, tap -> {
            int seat = tap.on() == null ? -1 : rules.place(tap.on().getUniqueId());
            if (seat >= 0 && tap.on().getUniqueId().equals(rules.guest(seat)) && rules.phase() == Phase.SERVING) {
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

    // ---- how hard -------------------------------------------------------------------------------------------------------------

    /** How hard it is now, or will be when the table is laid. */
    private SkillLevel level() {
        return settled() ? rules.level() : kit.levels().next(CastleActivity.TEA);
    }

    private boolean settled() {
        return rules.phase() != Phase.BARE && rules.phase() != Phase.LAYING;
    }

    /** Somebody tapped an animal on the stand: the cloth follows, and a gentler one may count at once. */
    private void chosen() {
        gentler();
        show();
    }

    private void gentler() {
        if (round != null) {
            rules.gentler(kit.levels().now(round), clock.getAsLong());
        }
    }

    /** Whether {@code p} only helps: whatever they do wrong costs nothing. */
    private boolean helper(Player p) {
        return round != null && kit.levels().helper(p.getUniqueId(), round, kit.visitors(Area.TEA_ROOM).stream()
                .map(Player::getUniqueId).toList());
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

    private Spot sideboard(int n) {
        CastleSite.Cell c = kit.site().foods().get(n);
        return new Spot(c.x() + 0.5, c.y(), c.z() + 0.5, -90, 0);
    }

    /** Where a guest sits: on its cushions. */
    private Spot perch(int seat, Look look) {
        return stool(seat).ahead(look.ahead(), 0).plus(0, look.cushions() * CUSHION, 0);
    }

    private static String name(Guest guest) {
        return "guest." + guest.name().toLowerCase(Locale.ROOT);
    }

    private static String cushions(Guest guest) {
        return "cushion." + guest.name().toLowerCase(Locale.ROOT) + ".";
    }

    /** Whoever sits there, when it is an animal. */
    private Figure figure(int seat) {
        Guest g = rules.animal(seat);
        return g == null ? null : set.figures().get(name(g));
    }

    private int seatOf(Guest guest) {
        for (int i = 0; i < TeaRules.SEATS; i++) {
            if (rules.animal(i) == guest) {
                return i;
            }
        }
        return -1;
    }

    /** Whether every guest sits. */
    private boolean allSeated() {
        for (int i = 0; i < TeaRules.SEATS; i++) {
            if (rules.animal(i) != null && !seated.contains(rules.animal(i))) {
                return false;
            }
        }
        return true;
    }

    // ---- taps ------------------------------------------------------------------------------------------------------------------

    /** A tap on the table, or on anything on it: whatever it is for now. */
    private void table(CastleTaps.Tap tap) {
        Player p = tap.player();
        switch (rules.phase()) {
            case BARE, LAYING -> lay(p);
            case LID -> lift(p);
            case SERVING -> {
                int seat = nearest(tap.at());
                if (seat >= 0) {
                    offer(p, seat);
                } else {
                    clatter(tap.at());
                }
            }
            case CAKE -> bite(p, tap.at());
            case CHEERS -> clink(p, tap.at());
            case TELLING, SWAP -> kit.stage().sound(p, "block.note_block.hat", 0.5, 1.6); // look: they are telling you
            case CLEARING, OVER -> clatter(tap.at());
        }
    }

    /** A tap on a place at the table, on whatever stands or lies there: its guest's, or for everybody alike. */
    private void place(Player p, int seat) {
        if (seat >= 0 && seat < TeaRules.SEATS && rules.phase() == Phase.SERVING) {
            offer(p, seat);
        } else if (seat >= 0 && seat < TeaRules.SEATS) {
            table(new CastleTaps.Tap(p, CastleSite.TABLE, plate(seat), null));
        }
    }

    /** A bite of their own cake, whichever they tapped. */
    private void bite(Player p, Spot tapped) {
        UUID id = p.getUniqueId();
        int left = rules.bite(id, clock.getAsLong());
        if (left < 0) {
            waiting("cake.", tapped);
            return;
        }
        Spot at = plate(rules.place(id));
        kit.stage().sound(at, "entity.generic.eat", 0.8, 1.1 + 0.1 * left);
        kit.stage().crumbs(at.plus(0, 0.35, 0), CastleArt.get("castle_cake_3").material(), 8);
        if (left == 0) {
            kit.stage().sparkle(at.plus(0, 0.6, 0), Particle.HEART, 3, 0.25, 0);
        }
        show();
    }

    /** Their own cup goes up towards the middle, clinks, and comes down on its plate again. */
    private void clink(Player p, Spot tapped) {
        UUID id = p.getUniqueId();
        if (!rules.clink(id, clock.getAsLong())) {
            waiting("cheers.", tapped);
            return;
        }
        int seat = rules.place(id);
        kit.stage().sound(seat < 0 ? middle() : plate(seat), "item.armor.equip_chain", 0.6, 1.8);
        if (seat >= 0) {
            String cup = "cheers." + seat;
            Spot at = cup(seat);
            Spot up = at.facing(middle()).ahead(0.4, 0).plus(0, 0.5, 0).turned(at.yaw());
            lifted.put(seat, ticks + 24);
            set.props().glide(cup, up, 7);
            set.after(14, () -> set.props().glide(cup, at, 8));
        }
        set.after(7, () -> {
            kit.stage().sound(middle(), "block.note_block.bell", 1, 1.6);
            kit.stage().sound(middle(), "block.amethyst_block.chime", 1, 1.4);
            if (seat >= 0) {
                kit.stage().sparkle(plate(seat).plus(0, 0.9, 0), Particle.END_ROD, 5, 0.15, 0.02);
            }
        });
        show();
    }

    /** Where the last cup stands: on the plate, where the cake stood. */
    private Spot cup(int seat) {
        return plate(seat).plus(0, 0.07, 0);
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
        List<String> things = new ArrayList<>(List.of("teapot", "stand", "candles", "bell.0", "bell.1", "bell.2"));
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
        SkillLevel level = kit.levels().next(CastleActivity.TEA);
        int laid = rules.lay(p.getUniqueId(), level, clock.getAsLong());
        if (laid == 0) {
            return;
        }
        if (laid == TeaRules.LAYING) {
            round = kit.levels().begin(CastleActivity.TEA); // settled, for everybody
        }
        kit.stage().sound(middle(), laid == 1 ? "block.wool.place" : laid == 5 ? "item.flintandsteel.use"
                : "block.decorated_pot.place", 0.8, 1.2);
        kit.stage().sound(middle(), "block.note_block.chime", 0.7, 0.8 + laid * 0.2);
        kit.stage().sparkle(middle().plus(0, 0.3, 0), Particle.HAPPY_VILLAGER, 6, 0.8, 0);
        show();
    }

    /** The lid: up it goes, or it rattles while somebody is still on the way or nobody is there to be told. */
    private void lift(Player p) {
        long now = clock.getAsLong();
        rules.stirred(p.getUniqueId(), now);
        if (allSeated() && (rules.level() != SkillLevel.HARD || listens() || now - lidSince >= LID_PATIENCE_MS)) {
            rules.lift(now);
            show();
        } else {
            set.props().bounce("lid");
            kit.stage().sound(middle(), "item.armor.equip_chain", 0.8, 1.6);
            kit.stage().sound(middle(), "block.note_block.chime", 0.7, 1.2);
        }
    }

    /** Whether somebody who plays the fox stands where they can see all the guests, and isn't choosing already. */
    private boolean listens() {
        for (Player p : kit.visitors(Area.TEA_ROOM)) {
            Spot at = kit.stage().where(p);
            if (at.from(middle()) <= AT_TABLE && !nearSideboard(at) && !helper(p)) {
                return true;
            }
        }
        return false;
    }

    private boolean nearSideboard(Spot at) {
        return at.x() - sideboard(0).x() < AT_SIDEBOARD;
    }

    /** One of the fox's three bells. */
    private void ring(Player p, int n) {
        boolean helper = helper(p);
        Answer a = rules.ring(p.getUniqueId(), helper, clock.getAsLong());
        Spot at = bell(Math.max(0, Math.min(TeaRules.BELLS - 1, n)));
        if (a == Answer.SHOWN) {
            kit.stage().sound(at, "block.bell.use", 1, 1.5);
            kit.stage().sparkle(at.plus(0, 0.5, 0), Particle.WAX_ON, 8, 0.4, 0);
        } else if (a == Answer.HUSH && rules.bells() == 0 && !helper) {
            kit.stage().sound(at, "block.note_block.basedrum", 0.8, 0.7); // a dull tock
        } else {
            kit.stage().sound(at, "block.note_block.bell", 0.7, 1.7);
        }
        swing();
        if (a == Answer.HUSH && helper) {
            everybody(1);
        }
        show();
    }

    private void swing() {
        for (int i = 0; i < TeaRules.BELLS; i++) {
            set.props().bounce("bell." + i);
        }
    }

    /** Every guest hops. */
    private void everybody(int times) {
        for (Guest g : seated) {
            Figure f = set.figures().get(name(g));
            if (f != null) {
                f.hop(times);
            }
        }
    }

    /** The cake on the west side of the table: enough of the courses. */
    private void cakeNow(Player p) {
        if (rules.cakeNow(p.getUniqueId(), helper(p), clock.getAsLong())) {
            show();
        } else {
            set.props().bounce("teacake");
            kit.stage().sound(middle(), "block.note_block.chime", 0.7, 1.4);
        }
    }

    /** A dish from the sideboard, into the hand (another one: instead of the last; the same again: back). */
    private void take(Player p, int n) {
        if (n < 0 || n >= rules.board().size()) {
            return;
        }
        UUID id = p.getUniqueId();
        long now = clock.getAsLong();
        rules.stirred(id, now);
        set.props().bounce("food." + n);
        set.props().bounce("cover." + n);
        Food f = rules.board().get(n);
        if (rules.phase() != Phase.SERVING || f == null) {
            kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4); // nobody is hungry yet
            if (!settled() || rules.phase() == Phase.LID) {
                set.after(8, this::call); // that comes first
            }
            return;
        }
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

    /** The teapot, or the lid, hops and chimes: here is where it begins. */
    private void call() {
        set.props().bounce(rules.phase() == Phase.LID ? "lid" : "teapot");
        kit.stage().sound(middle(), "block.note_block.chime", 0.8, 1.2);
        kit.stage().sparkle(middle().plus(0, 1.1, 0), Particle.HAPPY_VILLAGER, 4, 0.3, 0);
    }

    /** That dish hops on the sideboard, three times: this is the one, over there. */
    private void point(Food f) {
        int n = rules.board().indexOf(f);
        if (n < 0) {
            return;
        }
        Spot at = sideboard(n);
        for (int i = 0; i < 3; i++) {
            set.after(8 + i * 12, () -> {
                set.props().bounce("food." + n);
                kit.stage().sound(at, "block.note_block.chime", 0.8, 1.5);
                kit.stage().sparkle(at.plus(0, 0.7, 0), Particle.HAPPY_VILLAGER, 2, 0.2, 0);
            });
        }
    }

    /** A tap on a stool, or on whoever is on it. */
    private void seat(Player p, int seat) {
        UUID id = p.getUniqueId();
        // one's own stool: to think again about one's wish, or to make one while a course is served
        boolean mine = rules.place(id) == seat && two() && rules.maySit(id, seat) && !hands.containsKey(id)
                && (rules.phase() == Phase.SERVING || id.equals(rules.guest(seat)));
        if (chair(seat) && rules.maySit(id, seat) || mine) {
            putBack(p); // a guest is waited on
            kit.stage().sound(p, "ui.button.click", 0.4, 1.4);
            int course = rules.course();
            List<Food> dishes = rules.board().stream().filter(Objects::nonNull).toList();
            kit.screens().askWish(p, dishes, food -> sit(p, seat, food, course));
        } else if (rules.phase() == Phase.SERVING) {
            offer(p, seat);
        } else { // laying the table, lifting the lid, eating cake and lifting a cup go from any stool as well
            table(new CastleTaps.Tap(p, CastleSite.TABLE, stool(seat), null));
        }
    }

    /** Whether a chair to sit down on hangs over this stool: whoever taps it may, whatever they carry. */
    private boolean chair(int seat) {
        return rules.free(seat) && two() && rules.level() != SkillLevel.HARD
                && (rules.phase() == Phase.LID || rules.phase() == Phase.SERVING);
    }

    private void sit(Player p, int seat, Food food, int course) {
        if (rules.course() == course && rules.wish(p.getUniqueId(), seat, food, clock.getAsLong())) {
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
        int bells = rules.bells();
        Answer a = rules.offer(id, seat, food, helper(p), clock.getAsLong());
        Figure f = figure(seat);
        Spot face = f != null ? f.at().plus(0, 0.6, 0) : stool(seat).plus(0, 1.2, 0);
        Guest animal = rules.animal(seat);
        String voice = animal == null ? "block.note_block.bit" : LOOKS.get(animal).voice();
        if (f != null && a != Answer.NOTHING) {
            Spot them = kit.stage().where(p);
            if (them != null && a != Answer.RIGHT) {
                f.face(them);
                set.after(30, () -> back(animal));
            }
        }
        switch (a) {
            case RIGHT -> {
                hands.remove(id);
                kit.hands().empty(p, this);
                eat(seat, food, animal, face, voice);
            }
            case WRONG -> {
                giggle(f, face, voice);
                if (rules.bells() < bells) { // that was a bell
                    kit.stage().sound(bell(rules.bells()), "block.bell.use", 0.7, 0.9);
                }
            }
            case ENDED -> { // for half a second nobody says a word; the rest is in turned()
                if (f != null) {
                    f.shake();
                }
                kit.stage().sound(p, "block.note_block.basedrum", 1, 0.6);
            }
            case SHOWN -> {
                kit.stage().sound(face, "block.note_block.chime", 0.6, 1.3);
                if (f != null) {
                    f.hop(1);
                }
                if (food == null && rules.level() != SkillLevel.HARD && (rules.level() == SkillLevel.EASY || rules.helped())) {
                    point(rules.wants(seat).get(0));
                }
            }
            case HUSH -> { // it has said so once: there are the bells
                if (f != null) {
                    f.shake();
                }
                kit.stage().sound(face, voice, 0.7, 1.2);
                swing();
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

    /** Not that one: nobody minds. */
    private void giggle(Figure f, Spot face, String voice) {
        if (f != null) {
            f.shake();
        }
        kit.stage().sound(face, voice, 1, 1.7);
        kit.stage().sound(face, "block.note_block.bit", 0.7, 1.5);
        set.after(3, () -> kit.stage().sound(face, "block.note_block.bit", 0.7, 1.3));
        set.after(6, () -> kit.stage().sound(face, "block.note_block.bit", 0.7, 1.5));
    }

    /** It turns to the table again. */
    private void back(Guest guest) {
        Figure f = guest == null ? null : set.figures().get(name(guest));
        if (f != null && !f.going()) {
            f.face(middle());
        }
    }

    /** Right: munching, crumbs, a hop, hearts; the food is on the plate meanwhile. */
    private void eat(int seat, Food food, Guest guest, Spot face, String voice) {
        Serving now = new Serving(food);
        eating.put(seat, now); // whatever was on the plate still is eaten up
        set.props().take("served." + seat);
        Spot plate = plate(seat);
        Figure f = guest == null ? null : set.figures().get(name(guest));
        kit.stage().sound(face, "block.note_block.chime", 0.9, 1.6);
        back(guest);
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

    // ---- every tick, every second -------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        ticks++;
        Phase phase = rules.phase();
        if (!settled() || phase == Phase.CAKE || phase == Phase.CHEERS || phase == Phase.OVER || ticks % 2 != 0) {
            return;
        }
        int[] swap = rules.tick(clock.getAsLong(), allSeated() && !kit.visitors(Area.TEA_ROOM).isEmpty());
        if (swap != null) {
            swap(swap[0], swap[1]);
        }
        if (rules.phase() != phase || swap != null) {
            show();
        } else if (phase == Phase.TELLING) {
            tells();
            wishes();
        } else if (phase == Phase.SERVING && ticks % 4 == 0) {
            for (Player p : kit.visitors()) {
                Spot at = kit.stage().where(p);
                boolean near = at != null && kit.site().area(at.x(), at.y(), at.z()) == Area.TEA_ROOM && nearSideboard(at);
                if (near && fetching.add(p.getUniqueId())) {
                    rules.atSideboard(p.getUniqueId());
                } else if (!near) {
                    fetching.remove(p.getUniqueId());
                }
            }
            wishes();
        }
    }

    /** The next one's turn: it hops up and says it. */
    private void tells() {
        int seat = rules.telling(clock.getAsLong());
        if (seat != teller) {
            teller = seat;
            Figure f = seat < 0 ? null : figure(seat);
            if (f != null) {
                f.hop(1);
                kit.stage().sound(f.at(), LOOKS.get(rules.animal(seat)).voice(), 1, 1.3);
                kit.stage().sound(f.at(), "block.note_block.chime", 0.9, 0.9 + 0.2 * Math.min(5, told++));
            }
        }
    }

    @Override
    public void second() {
        seconds++;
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
        gentler();
        stand.second(kit.site().spot("tea_level"));
        show();
        if (!here.isEmpty()) {
            beckon();
        }
    }

    /** Whatever is meant next hops a little: the lid, the cake that may be had, the cups, and the drum with the last bell gone. */
    private void beckon() {
        boolean even = seconds % 2 == 0;
        switch (rules.phase()) {
            case LID -> {
                if (even && set.props().has("lid")) {
                    set.props().bounce("lid");
                    kit.stage().sound(middle(), "item.armor.equip_chain", 0.3, 1.8);
                } else {
                    set.props().bounce("teacake");
                }
            }
            case SERVING -> {
                if (even && rules.level() == SkillLevel.HARD && rules.bells() == 0 && !rules.helped()) {
                    kit.stage().sound(middle(), "block.note_block.basedrum", 0.5, 0.8);
                }
            }
            case CHEERS -> {
                for (int seat = 0; even && seat < TeaRules.SEATS; seat++) {
                    UUID id = player(seat);
                    if (id != null && !rules.clinked(id) && set.props().has("cheers." + seat)) {
                        String cup = "cheers." + seat;
                        Spot at = cup(seat);
                        set.props().glide(cup, at.plus(0, 0.16, 0), 4);
                        int s = seat;
                        set.after(5, () -> {
                            if (!lifted.containsKey(s)) {
                                set.props().glide(cup, at, 3); // it always lands
                            }
                        });
                    }
                }
            }
            default -> {
            }
        }
        if (even && settled()) {
            set.props().bounce("menu." + rules.finishedCourses());
        }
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
        sideboard();
        menu();
        guests();
        wishes();
    }

    /** The party has come to its next step. */
    private void turned(Phase was, Phase now) {
        switch (now) {
            case LID -> {
                lidSince = clock.getAsLong();
                kit.stage().sound(middle(), "item.armor.equip_chain", 0.8, 1.2);
            }
            case TELLING -> {
                teller = -1;
                told = 0;
                uncover(was, false);
            }
            case SERVING -> {
                fetching.clear(); // whoever stands there has to remember from now on
                uncover(was, true);
            }
            case CLEARING -> served();
            case CAKE -> {
                put(hands.keySet());
                uncover(was, false);
                kit.stage().sound(middle(), "entity.player.levelup", 0.6, 1.5);
            }
            case CHEERS -> kit.stage().sound(middle(), "block.amethyst_block.chime", 1, 1.1); // the cups are coming
            case OVER -> over();
            default -> {
            }
        }
    }

    /** The big lid flies up and is gone, when it was on; and with {@code all} the small ones, so there are the dishes. */
    private void uncover(Phase was, boolean all) {
        Prop lid = set.props().get("lid");
        if (was == Phase.LID && lid != null) {
            fly("lid", lid);
            kit.stage().sound(middle(), "item.armor.equip_chain", 1, 1.6);
            kit.stage().sparkle(middle().plus(0, 0.6, 0), Particle.POOF, 6, 0.25, 0.02);
        }
        for (int n = 0; all && n < rules.board().size(); n++) {
            Prop cover = set.props().get("cover." + n);
            if (cover != null) {
                fly("cover." + n, cover);
            }
        }
        if (all) {
            kit.stage().sound(sideboard(4), "item.armor.equip_chain", 0.8, 1.4);
            kit.stage().sound(middle(), "block.note_block.bell", 0.8, 1.5);
        }
    }

    private void fly(String name, Prop lid) {
        String away = "fly." + name;
        set.props().take(name);
        set.props().put(away, lid);
        set.after(1, () -> {
            set.props().glide(away, lid.at().plus(0, 1.1, 0), 9);
            set.props().size(away, lid.scale() * 0.2, 9);
        });
        set.after(10, () -> set.props().take(away));
    }

    /** What anybody carries goes back. */
    private void put(Set<UUID> whose) {
        for (UUID id : List.copyOf(whose)) {
            hands.remove(id);
            empties(id);
        }
    }

    /** A course is done (or the last bell was spent): everybody is happy. */
    private void served() {
        put(hands.keySet());
        Spot m = middle();
        if (rules.ended()) {
            set.after(10, () -> {
                kit.stage().sound(m, "block.bell.use", 1, 0.5);
                kit.stage().sound(m, "block.bell.resonate", 1, 0.8);
                everybody(4);
                for (Guest g : seated) {
                    kit.stage().sound(m, LOOKS.get(g).voice(), 0.8, 1.6);
                }
            });
            for (int i = 0; i < rules.finishedCourses(); i++) { // one for every course they had
                int n = i;
                set.after(14 + i * 7, () -> firework(n, CastleEvening.COLOURS[n % CastleEvening.COLOURS.length]));
            }
            return;
        }
        everybody(2);
        kit.stage().sound(m, "block.decorated_pot.place", 0.8, 1.4);
        for (int i = 0; i < 4; i++) {
            double pitch = new double[]{1, 1.26, 1.5, 2}[i];
            set.after(1 + i * 3, () -> kit.stage().sound(m, "block.note_block.bell", 0.8, pitch));
        }
        int done = rules.finishedCourses();
        set.after(4, () -> set.props().bounce("menu." + (done - 1)));
        if (rules.level() != SkillLevel.HARD) {
            return;
        }
        if (done == TeaRules.FOX_DONE) { // as good as finished, whatever comes now
            kit.evening().beat(CastleActivity.TEA, SkillLevel.HARD);
        }
        if (done == TeaRules.courses(SkillLevel.HARD).size()) { // all of it!
            for (int i = 0; i < 6; i++) {
                int n = i;
                set.after(6 + i * 7, () -> firework(n, GOLD));
            }
            for (Player p : kit.visitors(Area.TEA_ROOM)) {
                kit.stage().sound(p, "ui.toast.challenge_complete", 0.8, 1);
            }
        }
        for (Player p : kit.visitors()) {
            UUID id = p.getUniqueId();
            if (rules.earned().contains(id) && kit.levels().noted(id, BEST) < done) {
                kit.levels().note(id, BEST, done);
                set.after(16, () -> kit.stage().sound(p, "entity.player.levelup", 0.6, 1.6));
                set.after(18, () -> set.props().bounce("best." + (done - 1)));
            }
        }
    }

    private void firework(int n, int... colours) {
        double a = n * Math.PI * 2 / 5;
        kit.stage().firework(middle().plus(Math.sin(a) * 1.6, 3.6, Math.cos(a) * 1.6), n % 2 == 0 ? Burst.STAR : Burst.BALL,
                colours);
    }

    private Spot bell(int n) {
        return middle().plus(BESIDE, TOP, (n - 1) * 0.42).turned(-90);
    }

    private void table() {
        CastleProps props = set.props();
        int laid = rules.laid();
        Phase phase = rules.phase();
        SkillLevel level = level();
        Spot m = middle();
        if (laid >= 1) {
            props.grow("cloth", Prop.art("castle_cloth_" + CLOTHS.get(level.ordinal()), m.plus(0, 0.01, 0))
                    .scale(CastleTeaArt.CLOTH_SCALE));
        } else {
            props.take("cloth");
        }
        // the teapot makes room for the cakes, and for the cake that may be had instead of another course
        boolean cake = phase == Phase.LID && rules.cakeWaits();
        Spot west = m.plus(-BESIDE, TOP, 0);
        if (cake) {
            props.take("teapot");
            props.grow("teacake", Prop.art("castle_cake_3", west).scale(0.8).light(15));
            props.tap("teacake", west, 0.68, 1, TEACAKE);
        } else {
            props.take("teacake");
            props.put("teapot", laid >= 4 ? Prop.art("castle_teapot", west.turned(-90)).scale(0.55)
                    : Prop.art("castle_teapot", m.turned(-90).plus(0, laid >= 1 ? TOP : 0, 0)));
        }
        if (!settled()) {
            props.tap("table.tap", m, 1.1, 1.1, CastleSite.TABLE); // aiming at the teapot is aiming at the table
        } else {
            props.take("table.tap"); // it would be in the way of whoever sits behind it
        }
        boolean lid = phase == Phase.LID && allSeated();
        Spot centre = m.plus(0, TOP, 0);
        if (lid) {
            props.grow("lid", Prop.art("castle_lid", centre).scale(LID));
            props.tap("lid.tap", m, 0.68, 0.9, CastleSite.TABLE);
        } else {
            props.take("lid");
            props.take("lid.tap");
        }
        if (laid >= 4 && !lid) {
            props.grow("stand", Prop.art("castle_cake_stand", centre).scale(STAND));
        } else {
            props.take("stand");
        }
        if (laid >= 1) { // how hard it is, for everybody to see: on top of whatever is in the middle
            props.put("medal", Prop.art(LevelStand.art(level), lid ? centre.plus(0, CastleTeaArt.LID_HIGH * LID, 0)
                    : laid >= 4 ? centre.plus(0, CastleTeaArt.STAND_HIGH * STAND, 0) : m.plus(BESIDE, TOP, 0)).scale(0.45)
                    .upright().light(15));
        } else {
            props.take("medal");
        }
        boolean bells = laid >= 5 && level == SkillLevel.HARD;
        if (laid >= 5 && !bells) {
            props.put("candles", Prop.art(phase == Phase.OVER ? "castle_candles" : "castle_candles_lit",
                    m.plus(BESIDE, TOP, 0).turned(-90)).scale(0.95));
        } else {
            props.take("candles");
        }
        for (int i = 0; i < TeaRules.BELLS; i++) {
            if (!bells) {
                props.take("bell." + i);
                continue;
            }
            Spot at = bell(i);
            boolean up = i < rules.bells();
            props.put("bell." + i, Prop.art("castle_bell", up ? at : new Spot(at.x() + 0.12, at.y() + 0.13, at.z(), at.yaw(), -80))
                    .scale(0.55).light(up ? 15 : 4));
            props.tap("bell." + i, at, 0.42, 0.7, TEABELL + i);
        }
        lifted.values().removeIf(t -> t <= ticks);
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            String whose = whose(seat);
            Spot plate = plate(seat);
            UUID player = player(seat);
            if (whose != null && laid >= 2) {
                props.put("plate." + seat, Prop.art("castle_plate_" + whose, plate).scale(1.15));
            } else {
                props.take("plate." + seat);
            }
            if (whose != null && settled()) { // whatever stands or lies there is the place
                props.tap("place." + seat, plate, 0.9, 0.9, PLACE + seat);
            } else {
                props.take("place." + seat);
            }
            boolean cheers = (phase == Phase.CHEERS || phase == Phase.OVER) && player != null;
            if (whose != null && laid >= 3 && !cheers) {
                props.put("cup." + seat, Prop.art("castle_cup_" + whose, plate.ahead(-0.18, 0.56)).scale(0.72));
            } else {
                props.take("cup." + seat);
            }
            if (!cheers) {
                props.take("cheers." + seat);
            } else if (!lifted.containsKey(seat)) { // a big one, where the cake stood
                Prop cup = Prop.art("castle_cup_" + whose, cup(seat)).scale(1.2);
                props.grow("cheers." + seat, rules.clinked(player) ? cup.light(11) : cup.light(15));
            }
            Serving served = eating.get(seat);
            if (served != null) {
                if (!props.has("served." + seat)) {
                    props.put("served." + seat, Prop.art(served.food.art(), plate.plus(0, 0.06, 0)).scale(FOOD_ON_PLATE));
                }
            } else {
                props.take("served." + seat);
            }
            int slices = player == null ? 0 : rules.cake(player);
            if (slices > 0) {
                props.put("cake." + seat, Prop.art("castle_cake_" + slices, plate.plus(0, 0.06, 0)).scale(0.85));
            } else {
                props.take("cake." + seat);
            }
            // a chair to sit down on, for whoever would rather be waited on
            if (chair(seat)) {
                int n = seat;
                props.put("chair." + seat, Prop.art("castle_chair", stool(seat).plus(0, 0.75, 0)).scale(0.8).upright().light(15)
                        .only(p -> rules.maySit(p.getUniqueId(), n)));
                props.tap("chair." + seat, stool(seat), 0.9, 1.5, CastleSite.SEAT + seat);
            } else {
                props.take("chair." + seat);
            }
        }
    }

    /** The sideboard: this course's dishes, under lids until they may be taken; with no meal on, the six sweets. */
    private void sideboard() {
        Phase phase = rules.phase();
        boolean covered = phase == Phase.LID || phase == Phase.TELLING || phase == Phase.SWAP;
        boolean dishes = phase == Phase.SERVING || phase == Phase.CLEARING;
        List<Food> sweets = Food.of(TeaRules.Kind.SWEET);
        for (int n = 0; n < rules.board().size(); n++) {
            Food f = covered || dishes ? rules.board().get(n) : n >= 1 && n <= sweets.size() ? sweets.get(n - 1) : null;
            if (f != null && covered) {
                set.props().grow("cover." + n, Prop.art("castle_lid", sideboard(n)).scale(0.85));
            } else {
                set.props().take("cover." + n);
            }
            if (f != null && !covered) {
                set.props().put("food." + n, Prop.art(f.art(), sideboard(n)).scale(1.05));
            } else {
                set.props().take("food." + n);
            }
        }
    }

    /** The menu over the sideboard: a picture for each course, and the crown over the best each of them ever came to. */
    private void menu() {
        SkillLevel level = level();
        List<Course> courses = TeaRules.courses(level);
        Phase phase = rules.phase();
        boolean on = phase == Phase.LID || phase == Phase.TELLING || phase == Phase.SWAP || phase == Phase.SERVING;
        Spot last = sideboard(rules.board().size() - 1);
        double z = (sideboard(0).z() + last.z()) / 2;
        int most = TeaRules.courses(SkillLevel.HARD).size();
        for (int i = 0; i < most; i++) {
            if (i >= courses.size()) {
                set.props().take("menu." + i);
                set.props().take("best." + i);
                continue;
            }
            Spot at = new Spot(last.x(), last.y() + 2, z + ((courses.size() - 1) / 2.0 - i) * MENU_APART, -90, 0);
            TeaRules.Kind kind = courses.get(i).kind();
            boolean bright = i < rules.finishedCourses() || on && i == rules.finishedCourses();
            set.props().put("menu." + i, Prop.art(kind == null ? "castle_menu_star" : MENU.get(kind), at).scale(0.7)
                    .light(bright ? 15 : 7));
            int n = i + 1;
            if (level == SkillLevel.HARD && kit.visitors().stream().anyMatch(p -> best(p) == n)) {
                set.props().grow("best." + i, Prop.art("castle_crown", at.plus(0, 0.78, 0)).scale(0.7).light(15)
                        .only(p -> best(p) == n));
            } else {
                set.props().take("best." + i);
            }
        }
    }

    private long best(Player p) {
        return kit.levels().noted(p.getUniqueId(), BEST);
    }

    /** Whose stool this is, a guest's or a player's, as the colour of their things; {@code null}: nobody's. */
    private String whose(int seat) {
        if (rules.phase() != Phase.BARE && rules.forGuest(seat, level())) {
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

    /** The animals come when the course needs them: one after the other, a leap from behind their stool onto it. */
    private void guests() {
        if (!settled() || rules.phase() == Phase.OVER) {
            return;
        }
        int n = 0;
        for (int seat : new int[]{2, 3, 0, 1}) {
            Guest g = rules.animal(seat);
            if (g != null && set.figures().get(name(g)) == null) {
                arrive(seat, g, n++);
            }
        }
    }

    private void arrive(int seat, Guest guest, int nth) {
        Look look = LOOKS.get(guest);
        Spot floor = stool(seat).ahead(-1.4, 0).plus(0, -STOOL, 0);
        cushion(seat, guest);
        Figure f = set.figures().add(name(guest), look.body(), floor).wear("castle_crown", look.crownUp(), look.crownAhead(),
                look.crown());
        kit.stage().sparkle(floor.plus(0, 0.5, 0), Particle.POOF, 6, 0.2, 0.02);
        f.hop(1 + nth);
        set.after(10 + nth * 10, () -> {
            if (set.figures().get(name(guest)) == f) {
                kit.stage().sound(floor, look.voice(), 1, 1.3);
                f.leap(perch(seat, look), 0.7, 12, () -> landed(guest));
            }
        });
    }

    private void cushion(int seat, Guest guest) {
        for (int c = 0; c < LOOKS.get(guest).cushions(); c++) {
            set.props().put(cushions(guest) + c, Prop.art("castle_cushion", stool(seat).ahead(0.14, 0).plus(0, c * CUSHION, 0)));
        }
    }

    /** It sits, wherever that is now. */
    private void landed(Guest guest) {
        int seat = seatOf(guest);
        Figure f = set.figures().get(name(guest));
        if (seat < 0 || f == null) {
            return;
        }
        Look look = LOOKS.get(guest);
        cushion(seat, guest);
        f.tap(CastleSite.SEAT + seat, 1.0, look.wish() + 1.05); // its cloud is it as well
        f.face(middle());
        f.hop(1);
        kit.stage().sound(f.at(), "block.wool.place", 0.7, 1.2);
        seated.add(guest);
        show();
    }

    /** These two have changed seats: slowly across, for everybody to follow. */
    private void swap(int a, int b) {
        for (int seat : new int[]{a, b}) {
            Guest g = rules.animal(seat);
            Figure f = g == null ? null : set.figures().get(name(g));
            if (f == null) {
                continue;
            }
            seated.remove(g);
            set.props().takeAll(cushions(g));
            kit.stage().sound(f.at(), LOOKS.get(g).voice(), 1, 1.5);
            kit.stage().sound(f.at(), "entity.firework_rocket.launch", 0.4, 1.6);
            f.leap(perch(seat, LOOKS.get(g)), seat == a ? 1.2 : 2.2, SWAP, () -> landed(g)); // one over the other
        }
    }

    /** The clouds: a wish to be seen, or a little lid for each dish while it is shut; each player sees them as it is for them. */
    private void wishes() {
        for (int n = 0; n < TeaRules.SEATS; n++) {
            int seat = n;
            CastleProps props = set.props();
            String key = "wish." + seat;
            List<Food> wants = rules.wants(seat);
            Guest animal = rules.animal(seat);
            if (wants.isEmpty() || animal != null && !seated.contains(animal)) {
                props.takeAll(key);
                continue;
            }
            Spot at = animal != null ? perch(seat, LOOKS.get(animal)).plus(0, LOOKS.get(animal).wish(), 0) : over(seat);
            Predicate<Player> reads = p -> rules.open(seat, p.getUniqueId(), clock.getAsLong());
            double wide = wants.size() == 1 ? 1.05 : wants.size() == 2 ? 1.35 : 1.7;
            double apart = wants.size() == 2 ? 0.72 : 0.54;
            cloud(key + ".cloud", Prop.art("castle_wish", at.turned(0)).scale(wide).only(reads), animal == null);
            cloud(key + ".shut", Prop.art("castle_wish_lids_" + wants.size(), at.turned(0)).scale(0.8).only(reads.negate()),
                    animal == null);
            for (int i = 0; i < 3; i++) {
                String food = key + ".food" + i;
                if (i < wants.size()) {
                    double side = ((wants.size() - 1) / 2.0 - i) * apart;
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
                        && (rules.animal(seat) == null || seated.contains(rules.animal(seat)))) {
                    open.add(seat);
                } else if (reading.getOrDefault(p.getUniqueId(), Set.of()).contains(seat) && !rules.wants(seat).isEmpty()) {
                    closed = true;
                }
            }
            reading.put(p.getUniqueId(), open);
            if (closed) {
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
        SkillLevel level = rules.level();
        boolean counts = level != SkillLevel.HARD || rules.finishedCourses() >= TeaRules.FOX_DONE;
        kit.evening().finished(done, CastleActivity.TEA, counts ? level : null);
        if (counts && round != null) {
            done.forEach(p -> kit.levels().finished(p.getUniqueId(), round, level));
        }
        Spot m = middle();
        if (level != SkillLevel.HARD) {
            kit.stage().sound(m, "block.candle.extinguish", 1, 1);
            kit.stage().sparkle(m.plus(BESIDE, 0.9, 0), Particle.SMOKE, 6, 0.15, 0.01);
        }
        double[] tune = {1, 1.26, 1.5, 2};
        for (int i = 0; i < tune.length; i++) {
            double pitch = tune[i];
            set.after(6 + i * 5, () -> kit.stage().sound(m, "block.note_block.bell", 1, pitch));
        }
        for (int i = 0; i < 6; i++) {
            set.after(1 + i * 15, () -> kit.stage().sparkle(m.plus(0, 4, 0), Particle.CHERRY_LEAVES, 25, 2.2, 0));
        }
        put(hands.keySet());
        int n = 0;
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            Guest g = rules.animal(seat);
            Figure f = figure(seat);
            if (f != null) {
                f.hop(4);
                int s = seat;
                set.after(80 + 12 * n++, () -> goodbye(g, s));
            }
        }
        set.after(GOODBYE, this::clear);
    }

    private void goodbye(Guest guest, int seat) {
        Figure f = set.figures().get(name(guest));
        if (f != null) {
            Spot floor = stool(seat).ahead(-1.4, 0).plus(0, -STOOL, 0);
            f.leap(floor, 0.6, 12, () -> {
                kit.stage().sparkle(floor.plus(0, 0.5, 0), Particle.POOF, 8, 0.25, 0.02);
                set.figures().remove(name(guest));
                set.props().takeAll(cushions(guest));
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
        put(hands.keySet());
        forget();
        set.clear();
        if (!kit.visitors().isEmpty()) {
            second();
        }
    }

    private void forget() {
        rules.clear();
        round = null;
        hands.clear();
        fetching.clear();
        taken.clear();
        eating.clear();
        seated.clear();
        reading.clear();
        lifted.clear();
        shown = Phase.BARE;
        teller = -1;
        told = 0;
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
