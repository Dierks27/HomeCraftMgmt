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
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Cat;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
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
 * stand on the table: ring one, and they all say it again. The row of pictures over the sideboard is the menu, at the front
 * edge of a small shelf no longer than it, so that all of each is seen from everywhere: what was
 * served is bright, what comes now hops; and over the furthest course somebody ever served on the fox there is a small
 * crown, for them to see.
 *
 * <p>Every stool has a cushion ({@link CastleSeats}): a tap on a free one sits down, at any moment, and that is your place;
 * from there one sees the wishes, lifts the lid, rings, eats and clinks, and any key gets up again. For two there is more to it
 * (not on the fox): whoever sits down with an empty hand chooses something from pictures, and the wish floats over their head for
 * the other to bring.
 *
 * <p>Whatever is tapped answers, and points on when it is not its turn: a dish before the table is laid makes the teapot
 * hop, a guest tapped with an empty hand on the turtle makes the dish it wants hop on the sideboard, and a cake that is
 * eaten shows whose isn't. Nothing points on the rabbit or the fox, where the thinking is.
 *
 * <p>On the fox a small fox stands at the place of everybody who plays it, and a small turtle at the place of a
 * {@linkplain CastleLevels#helper helper}, whose mistakes are free; choosing the fox at the stand makes it a fox too.
 *
 * <p>What stands on the table is said anew once a second from the rules alone, so nothing can be left lying about and
 * whoever comes in late sees it as it is. When nobody has been at the party for
 * {@value #EMPTY_SECONDS} seconds the table is cleared ({@link #sleep}) and time stands still for it: whoever comes back finds
 * the meal where it was, the guests come in again, and what they would like is shown once more.
 */
final class TeaParty implements CastleRoom {

    /** The fox's bells, the cake that may be had instead of another course, and a place at the table (its number: a stool). */
    static final String TEABELL = "teabell:";
    static final String TEACAKE = "teacake";
    static final String PLACE = "place:";
    /** The furthest course of the fox's somebody ever served ({@link CastleLevels#note}). */
    static final String BEST = "tea.best";

    /** Nobody in the room for so long: the table is cleared until somebody comes back. */
    static final int EMPTY_SECONDS = 15;
    /** The goodbye after the cheers (ticks). */
    static final int GOODBYE = 160;
    static final int CHEERING = 50;
    /** Nearer the sideboard than this, the wishes close (rabbit). */
    static final double AT_SIDEBOARD = 2.3;
    /** The fox's guests tell their wishes only while somebody who plays is so near the table's middle, to see them all. */
    static final double AT_TABLE = 6.5;
    /** But after so long under the lid they tell them to whoever is there (ms). */
    static final long LID_PATIENCE_MS = 60_000;
    /** Whoever has been out of the room for so long has no say in the meal that is on, until they are back (ms). */
    static final long AWAY_MS = 60_000;
    /** A plate's middle from the table's, and where the cup stands beside it. */
    static final double PLATE = 1.72;
    private static final int CHEW = 12;
    /** The same food tapped again after so long goes back on the sideboard; sooner it was only a second tap (ms). */
    static final long PUT_BACK_MS = 2000;
    /** Changing seats takes so long (ticks). */
    private static final int SWAP = 24;

    /**
     * How a guest sits: its body, how many cushions more it needs to look over the table, how far ahead of the stool's middle,
     * where its crown goes (over its feet, ahead of its middle, how big), and how high its wish floats over the cushions.
     */
    private record Look(Body body, int cushions, double ahead, double crownUp, double crownAhead, double crown, double wish,
                        String voice) {
    }

    private static final Map<Guest, Look> LOOKS = Map.of(
            Guest.PIG, new Look(Body.animal(EntityType.PIG, 1.5).young(), 0, 0.05, 0.92, 0.37, 0.72, 1.25, "entity.pig.ambient"),
            Guest.CAT, new Look(Body.animal(EntityType.CAT, 1.7).young().with(e -> {
                if (e instanceof Cat c) {
                    c.setCatType(Cat.Type.CALICO);
                    c.setSitting(true);
                }
            }), 0, 0.15, 0.76, 0.34, 0.68, 1.05, "entity.cat.ambient"),
            Guest.LAMB, new Look(Body.animal(EntityType.SHEEP, 1.4).young().with(e -> {
                if (e instanceof Sheep s) {
                    s.setColor(DyeColor.WHITE);
                }
            }), 0, 0.05, 1.12, 0.3, 0.62, 1.45, "entity.sheep.ambient"),
            Guest.PANDA, new Look(Body.animal(EntityType.PANDA, 1.5).young(), 0, 0.05, 0.75, 0.5, 0.8, 1.1,
                    "entity.panda.pre_sneeze"),
            Guest.FROG, new Look(Body.animal(EntityType.FROG, 1.4), 1, 0.2, 0.68, 0.14, 0.6, 0.95, "entity.frog.ambient"),
            Guest.PARROT, new Look(Body.animal(EntityType.PARROT, 1.5).with(e -> {
                if (e instanceof Parrot p) {
                    p.setVariant(Parrot.Variant.RED);
                    p.setSitting(true);
                }
            }), 0, 0.2, 0.98, 0.33, 0.42, 1.4, "entity.parrot.ambient"),
            Guest.CHICK, new Look(Body.animal(EntityType.CHICKEN, 2.1).young(), 1, 0.15, 0.78, 0.1, 0.55, 1.0,
                    "entity.chicken.ambient"),
            Guest.AXOLOTL, new Look(Body.animal(EntityType.AXOLOTL, 1.8).young(), 1, 0.2, 0.33, 0.34, 0.6, 0.85,
                    "entity.axolotl.idle_air"));

    /** One more cushion for a small guest is so high; it lies on the stool's own. */
    private static final double CUSHION = 0.3;
    private static final double STOOL = CastleSeats.TOP;
    /** The cloth lies this thick on the table. */
    private static final double TOP = 0.055;
    /** What stands to the west and to the east of the table's middle does so this far from it. */
    static final double BESIDE = 0.69;
    /** How wide each of the three tap boxes in the middle is, and one round a place; none reaches into another. */
    static final double MIDDLE_BOX = 0.68;
    static final double PLACE_BOX = 1.0;
    static final double GUEST_BOX = 1.3;
    private static final double STAND = 0.72;
    private static final double LID = 0.95;
    /** The animal in the middle while there is something to be told: on the cloth, and no higher than whoever sits there looks. */
    private static final double MEDAL_LOW = 0.6;
    private static final double FOOD_ON_PLATE = 0.62;
    /** How big a plate, a bowl or a doily is drawn. */
    private static final double SETTING = 1.15;
    /** The cloths of the turtle, the rabbit and the fox. */
    private static final List<String> CLOTHS = List.of("mint", "pink", "peach");
    /** The menu's picture for a course of each kind; a feast has a star. */
    private static final Map<TeaRules.Kind, String> MENU = Map.of(TeaRules.Kind.STARTER, Food.TOMATO_SOUP.art(),
            TeaRules.Kind.MAIN, Food.PIZZA.art(), TeaRules.Kind.DRINK, Food.LEMONADE.art(), TeaRules.Kind.SWEET,
            Food.DONUT.art());
    private static final double MENU_APART = 1.05;
    private static final double MENU_SCALE = 0.7;
    /** The menu's shelf: over the dishes' floor, how thick, and how far it comes out from the wall. */
    static final double SHELF_UP = 1.08;
    static final double SHELF_THICK = 0.1;
    static final double SHELF_DEEP = 0.62;
    /** What lies at a place for a course of each kind, and how high a dish stands on it. */
    private static final Map<TeaRules.Kind, String> SETTINGS = Map.of(TeaRules.Kind.STARTER, "bowl", TeaRules.Kind.MAIN, "plate",
            TeaRules.Kind.DRINK, "doily", TeaRules.Kind.SWEET, "dessert");
    private static final String FEAST = "feast";
    /** The small animal at each player's place on the fox. */
    private static final double FOX_HERE = 0.3;
    private static final double TURTLE_HERE = 0.34;
    /** How long somebody has sat before the pictures to choose from come. */
    private static final int ASK = 10;
    private static final int STARS = 6;
    /** Where the wish of a player begins, over their feet: clear of a princess's tall hat. */
    private static final double OVER_HEAD = 2.75;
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
    /** When each was last seen in the room. */
    private final Map<UUID, Long> atTea = new HashMap<>();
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
    /** What lies at each place now ({@link #SETTINGS}), once the first course has begun. */
    private final String[] settings = new String[TeaRules.SEATS];
    /** Who sat down before there was anything to wish for: they are asked at the next lid. And who has wished before. */
    private final Set<UUID> later = new HashSet<>();
    private final Set<UUID> wishers = new HashSet<>();
    /** How high each guest's tap box is, as last made. */
    private final Map<Guest, Double> boxes = new EnumMap<>(Guest.class);
    private Phase shown = Phase.BARE;
    /** Whose turn it was to tell, as last looked, and how many have. */
    private int teller = -1;
    private int told;
    private long lidSince;
    private int empty;
    /** Since when nobody is at the party that is on (ms), or -1; for how long nobody was at one so far. */
    private long asleep = -1;
    private long slept;
    /** They are back, and once the guests sit it is shown again what there is to do. */
    private boolean again;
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
        taps.answer(CastleSite.FOOD, tap -> take(tap.player(), aimed(kit.site().foods(), kit.stage().where(tap.player()), tap.at(),
                tap.number())));
        taps.answer(CastleSite.SEAT, tap -> seat(tap.player(), tap.number()));
        taps.answer(TEABELL, tap -> ring(tap.player(), tap.number()));
        taps.answer(TEACAKE, tap -> cakeNow(tap.player()));
        taps.answer(PLACE, tap -> place(tap.player(), tap.number()));
        kit.seats().tea(seat -> Objects.requireNonNullElse(whose(seat), "white"), id -> {
            rules.stood(id);
            show();
        });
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

    /** For the tests: everything it shows. */
    CastleProps props() {
        return set.props();
    }

    /** For the tests. */
    TeaRules rules() {
        return rules;
    }

    Food hand(UUID player) {
        return hands.get(player);
    }

    /** The party's own time (ms): it stands still while nobody is there. */
    private long now() {
        return (asleep >= 0 ? asleep : clock.getAsLong()) - slept;
    }

    // ---- how hard -------------------------------------------------------------------------------------------------------------

    /** How hard it is now, or will be when the table is laid. */
    private SkillLevel level() {
        return settled() ? rules.level() : kit.levels().next(CastleActivity.TEA);
    }

    /** What is served, or would be if the table were laid now. */
    private List<Course> courses() {
        return settled() ? rules.courses() : little() ? TeaRules.LITTLE : TeaRules.courses(level());
    }

    /** Whether it is the first dinner for everybody in the room. */
    private boolean little() {
        return kit.levels().little(CastleActivity.TEA, kit.levels().next(CastleActivity.TEA),
                kit.visitors(Area.TEA_ROOM).stream().map(Player::getUniqueId).toList());
    }

    private boolean settled() {
        return rules.phase() != Phase.BARE && rules.phase() != Phase.LAYING;
    }

    /** Somebody tapped an animal on the stand: the cloth follows, and a gentler one may count at once. */
    private void chosen() {
        wake();
        gentler();
        show();
    }

    private void gentler() {
        if (round == null || !rules.playing()) {
            return;
        }
        SkillLevel was = rules.level();
        rules.gentler(kit.levels().now(round, about()), now());
        if (rules.phase() == Phase.LID && rules.level() != was) { // another course than the one that was laid for
            Arrays.fill(settings, setting(rules.courses().get(rules.course())));
        }
    }

    /** Whether {@code p} only helps: whatever they do wrong costs nothing. */
    private boolean helper(Player p) {
        return helper(p.getUniqueId());
    }

    private boolean helper(UUID id) {
        return round != null && kit.levels().helper(id, round, about());
    }

    /** Whoever is at tea, or has only just stepped out: the meal is as much theirs as before. */
    private List<UUID> about() {
        long now = now();
        return kit.visitors().stream().map(Player::getUniqueId).filter(id -> now - atTea.getOrDefault(id, now - AWAY_MS) < AWAY_MS)
                .toList();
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

    /** What lies at a place: for the course that is on, or the first one while the table is laid. */
    private String setting(int seat) {
        return settings[seat] != null ? settings[seat] : setting(courses().get(0));
    }

    private static String setting(Course c) {
        return c.kind() == null ? FEAST : SETTINGS.get(c.kind());
    }

    /** Where a dish stands at a place: on what lies there. */
    private Spot on(int seat) {
        return plate(seat).plus(0, CastleTeaArt.surface(setting(seat)) * SETTING, 0);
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
            case LID -> {
                if (rules.cakeWaits() && middle().plus(-BESIDE, 0, 0).from(tap.at()) < 0.5) {
                    cakeNow(p);
                } else {
                    lift(p);
                }
            }
            case SERVING -> {
                int seat = nearest(tap.at());
                int bell = rules.level() != SkillLevel.HARD ? -1 : nearestBell(tap.at());
                if (seat >= 0 && bell >= 0) { // between the two: the nearer
                    seat = plate(seat).from(tap.at()) < bell(bell).from(tap.at()) ? seat : -1;
                }
                if (seat >= 0) {
                    offer(p, seat);
                } else if (bell >= 0) {
                    ring(p, bell);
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
        if (seat < 0 || seat >= TeaRules.SEATS) {
            return;
        }
        if (p.getUniqueId().equals(player(seat)) && again(seat)) {
            putBack(p);
            menu(p, seat);
        } else if (rules.phase() == Phase.SERVING) {
            offer(p, seat);
        } else {
            table(new CastleTaps.Tap(p, CastleSite.TABLE, plate(seat), null));
        }
    }

    /** Whether a tap on this place means something now: a guest waits there, or somebody's cake or cup stands there. */
    private boolean meant(int seat) {
        UUID player = player(seat);
        return again(seat) || switch (rules.phase()) {
            case SERVING -> !rules.wants(seat).isEmpty();
            case CAKE -> player != null && rules.cake(player) > 0;
            case CHEERS, OVER -> player != null;
            default -> false;
        };
    }

    /** Whether whoever has this place has wished for something before, and may again: there is another course. */
    private boolean again(int seat) {
        UUID player = player(seat);
        return player != null && wishers.contains(player) && rules.guest(seat) == null && mayWish(player, seat);
    }

    private boolean mayWish(UUID id, int seat) {
        return two() && rules.maySit(id, seat);
    }

    /** A bite of their own cake, whichever they tapped. */
    private void bite(Player p, Spot tapped) {
        UUID id = p.getUniqueId();
        int left = rules.bite(id, now());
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
        if (!rules.clink(id, now())) {
            waiting("cheers.", tapped);
            return;
        }
        int seat = rules.place(id);
        kit.stage().sound(seat < 0 ? middle() : plate(seat), "item.armor.equip_chain", 0.6, 1.8);
        if (seat >= 0) {
            String cup = "cheers." + seat;
            Spot at = cup(seat);
            Spot up = at.facing(middle()).ahead(0.4, 0).plus(0, 0.5, 0).turned(at.yaw());
            lifted.put(seat, ticks + 20);
            set.props().glide(cup, up, 6);
            set.after(12, () -> set.props().glide(cup, at, 6));
        }
        set.after(6, () -> {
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
        return on(seat);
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

    private int nearestBell(Spot at) {
        int best = -1;
        double least = 0.5;
        for (int i = 0; i < TeaRules.BELLS; i++) {
            if (bell(i).from(at) < least) {
                least = bell(i).from(at);
                best = i;
            }
        }
        return best;
    }

    private void lay(Player p) {
        SkillLevel level = kit.levels().next(CastleActivity.TEA);
        int laid = rules.lay(p.getUniqueId(), level, little(), now());
        if (laid == 0) {
            return;
        }
        if (laid == 1) {
            kit.story().begins(CastleActivity.TEA, level, rules.part());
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

    /**
     * The lid: up it goes, or it rattles while somebody is still on the way or nobody is there to be told. The fox's is lifted
     * by whoever plays, who then looks; a small hand is always the first there, and the wishes come only once.
     */
    private void lift(Player p) {
        long now = now();
        rules.stirred(p.getUniqueId(), now);
        if (allSeated() && (rules.level() != SkillLevel.HARD || !helper(p) && listens() || now - lidSince >= LID_PATIENCE_MS)) {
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
        if (rules.phase() == Phase.LID) { // from the east stools the bells stand before the lid, and there is nothing to ask yet
            swing();
            lift(p);
            return;
        }
        boolean helper = helper(p);
        Answer a = rules.ring(p.getUniqueId(), helper, now());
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

    /** The cake on the west side of the table: enough of the courses. The first tap only asks: this, or what is under the lid? */
    private void cakeNow(Player p) {
        if (rules.cakeNow(p.getUniqueId(), helper(p), now())) {
            show();
        } else {
            set.props().bounce("teacake");
            kit.stage().sound(middle(), "block.note_block.chime", 0.7, 1.4);
            set.after(8, () -> {
                if (rules.phase() == Phase.LID) {
                    set.props().bounce("lid");
                    kit.stage().sound(middle(), "item.armor.equip_chain", 0.8, 1.6);
                }
            });
        }
    }

    /**
     * Which dish somebody at {@code eye} aimed at when the tap landed at {@code at}, in the cell of dish {@code n}. The dishes
     * stand in unseen blocks side by side, so whoever looks along the sideboard taps the block of the one before.
     */
    static int aimed(List<CastleSite.Cell> dishes, Spot eye, Spot at, int n) {
        if (n < 0 || n >= dishes.size() || eye == null) {
            return n;
        }
        CastleSite.Cell c = dishes.get(n);
        double dx = at.x() - eye.x();
        if (Math.abs(at.x() - c.x() - 0.5) > 0.51 || Math.abs(at.z() - c.z() - 0.5) > 0.51 || dx > -0.1) {
            return n; // it says nothing about where it landed
        }
        double z = at.z() + (at.z() - eye.z()) / dx * (c.x() + 0.5 - at.x()); // on the line through the middle of them all
        int aimed = (int) Math.floor(z) - dishes.get(0).z();
        return Math.abs(aimed - n) <= 2 && aimed >= 0 && aimed < dishes.size() ? aimed : n;
    }

    /** A dish from the sideboard, into the hand (another one: instead of the last; the same again: back). */
    private void take(Player p, int n) {
        if (n < 0 || n >= rules.board().size()) {
            return;
        }
        UUID id = p.getUniqueId();
        long now = now();
        rules.stirred(id, now);
        set.props().bounce("food." + n);
        set.props().bounce("cover." + n);
        Food f = rules.board().get(n);
        if (rules.phase() != Phase.SERVING || f == null) {
            kit.stage().sound(p, "block.note_block.hat", 0.6, 1.4); // nobody is hungry yet
            if (!settled() || rules.phase() == Phase.LID) {
                set.after(8, this::call); // that comes first
            } else if (rules.waitedFor().contains(id)) {
                set.after(8, () -> yours(id)); // there is cake for you, over there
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
        kit.seats().up(id); // off with it, to whoever wants it
        rules.atSideboard(id); // whose it was has to be remembered
        kit.stage().sound(p, "entity.item.pickup", 0.6, 1.2);
    }

    /** Their own cake, or their own cup, hops and chimes. */
    private void yours(UUID id) {
        int seat = rules.place(id);
        for (String what : List.of("cake.", "cheers.")) {
            if (set.props().has(what + seat)) {
                set.props().hop(what + seat);
                kit.stage().sound(plate(seat), "block.note_block.chime", 0.8, 1.2);
                kit.stage().sparkle(plate(seat).plus(0, 0.9, 0), Particle.HAPPY_VILLAGER, 4, 0.2, 0);
            }
        }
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

    /**
     * A tap on a cushion, or on whoever is on it. A guest is served, whoever taps it; on one's own cushion or a free one one sits
     * down, whatever is going on and whatever is in the hand, and does nothing else with the same tap.
     */
    private void seat(Player p, int seat) {
        UUID id = p.getUniqueId();
        if (seat < 0 || seat >= TeaRules.SEATS) {
            return;
        }
        if (kit.seats().stool(id) == seat) {
            if (mayWish(id, seat)) { // to think again about one's wish, or to make one
                putBack(p);
                menu(p, seat);
            } else {
                kit.seats().hop(seat);
            }
        } else if (kit.seats().on(seat) == null && rules.mayRest(id, seat)) {
            sit(p, seat);
        } else if (rules.phase() == Phase.SERVING) {
            offer(p, seat);
        } else { // laying the table, lifting the lid, eating cake and lifting a cup go from a guest's stool as well
            table(new CastleTaps.Tap(p, CastleSite.TABLE, stool(seat), null));
        }
    }

    /** They sit down, and that is their place: cake and cup come along. With an empty hand they are asked what they would like. */
    private void sit(Player p, int seat) {
        UUID id = p.getUniqueId();
        if (!kit.seats().sit(p, seat)) {
            return;
        }
        rules.sit(id, seat, now());
        if (hands.containsKey(id)) {
            later.remove(id);
        } else if (rules.phase() == Phase.LID || rules.phase() == Phase.SERVING) {
            set.after(ASK, () -> ask(p));
        } else {
            later.add(id); // there is nothing to choose from yet
        }
        show();
        for (int i = 0; i < TeaRules.SEATS; i++) {
            kit.seats().cushion(i); // in its new colour
        }
    }

    /** Whoever still sits there with an empty hand and hasn't wished for anything chooses something, when there is somebody to bring it. */
    private void ask(Player p) {
        UUID id = p.getUniqueId();
        int seat = kit.seats().stool(id);
        if (seat >= 0 && seat == rules.place(id) && !hands.containsKey(id) && rules.guest(seat) == null && mayWish(id, seat)) {
            menu(p, seat);
        }
    }

    private void menu(Player p, int seat) {
        kit.stage().sound(p, "ui.button.click", 0.4, 1.4);
        int course = rules.course();
        List<Food> dishes = rules.board().stream().filter(Objects::nonNull).toList();
        kit.screens().askWish(p, dishes, food -> wish(p, seat, food, course));
    }

    private void wish(Player p, int seat, Food food, int course) {
        if (rules.course() == course && rules.wish(p.getUniqueId(), seat, food, now())) {
            wishers.add(p.getUniqueId());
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
        Answer a = rules.offer(id, seat, food, helper(p), now());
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
        Spot plate = on(seat);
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
        if (asleep >= 0) {
            if (kit.visitors(Area.TEA_ROOM).isEmpty()) {
                return;
            }
            wake();
        }
        if (again && (!settled() || allSeated())) {
            again = false;
            rules.back(now());
            show();
        } else if (again) {
            return; // first they all sit down
        }
        Phase phase = rules.phase();
        if (!settled() || phase == Phase.CAKE || phase == Phase.CHEERS || phase == Phase.OVER || ticks % 2 != 0) {
            return;
        }
        int reminded = rules.byItself();
        int[] swap = rules.tick(now(), allSeated() && !kit.visitors(Area.TEA_ROOM).isEmpty(), listens());
        if (rules.phase() == Phase.SERVING && rules.byItself() > reminded) { // look, this is what we would like
            everybody(1);
            kit.stage().sound(middle(), "block.note_block.chime", 0.9, 1.3);
        }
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
        int seat = rules.telling(now());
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
        here.forEach(id -> atTea.put(id, now()));
        if (rules.phase() != Phase.BARE) {
            empty = here.isEmpty() ? empty + 1 : 0;
            if (empty >= EMPTY_SECONDS && asleep < 0 && rules.phase() != Phase.OVER) {
                if (rules.part().isEmpty()) { // whoever was at it has gone home: it waits for nobody
                    clear();
                } else {
                    sleep();
                }
            } else if (!here.isEmpty()) {
                rules.present(here, now());
            }
        } else if (ticks % 40 < 20 && !here.isEmpty()) { // it is ready when you are
            kit.stage().sparkle(middle().plus(0, 1.1, 0), Particle.HAPPY_VILLAGER, 1, 0.3, 0);
            set.props().bounce("teapot");
        }
        if (asleep < 0) {
            gentler();
        }
        stand.second(kit.site().spot("tea_level"));
        show();
        story(!here.isEmpty());
        if (!here.isEmpty()) {
            beckon();
        }
    }

    /** How far it is, for the grown-ups' list and for whoever offers to go on with it. */
    private void story(boolean there) {
        if (rules.phase() == Phase.BARE) {
            return;
        }
        String course = "course " + Math.min(rules.course() + 1, courses().size()) + " of " + courses().size();
        kit.story().goes(CastleActivity.TEA, level(), rules.part(), switch (rules.phase()) {
            case BARE, LAYING -> "while laying the table";
            case LID -> "before " + course;
            case TELLING, SWAP, SERVING -> "in " + course;
            case CLEARING -> "after " + course;
            case CAKE -> "at the cake";
            case CHEERS, OVER -> "at the cheers";
        }, there);
    }

    /** They have all run off: a bare table with a teapot, and no guests. The rules know where the meal was. */
    private void sleep() {
        put(hands.keySet());
        set.clear();
        seated.clear();
        eating.clear();
        reading.clear();
        lifted.clear();
        boxes.clear();
        fetching.clear();
        teller = -1;
        asleep = clock.getAsLong();
    }

    /** Somebody is back: the meal goes on where it was; {@link #tick} shows once more what there is to do. */
    private void wake() {
        if (asleep < 0) {
            return;
        }
        slept += clock.getAsLong() - asleep;
        asleep = -1;
        again = true;
        empty = 0;
        kit.stage().sound(middle(), "block.note_block.chime", 0.9, 1.2);
        show();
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
                for (int seat = 0; even && seat < TeaRules.SEATS; seat++) {
                    if (again(seat)) { // what would you like this time?
                        set.props().hop("plate." + seat);
                        kit.stage().sound(plate(seat), "block.note_block.chime", 0.5, 1.6);
                    }
                }
            }
            case SERVING -> {
                if (even && rules.level() == SkillLevel.HARD && rules.bells() == 0 && !rules.helped()) {
                    kit.stage().sound(middle(), "block.note_block.basedrum", 0.5, 0.8);
                } else if (even && set.props().has("again")) { // ring me, and you see it once more
                    swing();
                    set.props().bounce("again");
                    kit.stage().sound(bell(1), "block.note_block.bell", 0.4, 1.7);
                }
            }
            case CHEERS -> {
                for (int seat = 0; even && seat < TeaRules.SEATS; seat++) {
                    UUID id = player(seat);
                    if (id != null && !rules.clinked(id) && !lifted.containsKey(seat)) {
                        set.props().hop("cheers." + seat);
                    }
                }
            }
            default -> {
            }
        }
        if (even && settled()) {
            set.props().bounce("menu." + rules.finishedCourses());
        }
        if (even && set.props().has("star.0") && rules.bells() > 0) {
            kit.stage().sparkle(bell(seconds / 2 % rules.bells()).plus(0, 0.4, 0), Particle.WAX_ON, 2, 0.12, 0);
        }
    }

    // ---- what is to be seen ----------------------------------------------------------------------------------------------------------

    /** The table, the guests and their wishes as the rules have them now. */
    private void show() {
        if (asleep >= 0) {
            set.props().put("teapot", Prop.art("castle_teapot", middle().turned(-90)));
            sideboard();
            menu();
            return;
        }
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
        if (settled() && !rules.playing() && round != null) {
            kit.levels().over(round); // what is tapped over the cake is for the next one
        }
        switch (now) {
            case LID -> {
                lidSince = now();
                Arrays.fill(settings, setting(rules.courses().get(rules.course())));
                for (Player p : kit.visitors(Area.TEA_ROOM)) {
                    if (later.remove(p.getUniqueId())) {
                        set.after(ASK, () -> ask(p));
                    }
                }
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
                Arrays.fill(settings, "plate");
                later.clear();
                for (int seat = 0; seat < TeaRules.SEATS; seat++) { // come and sit down
                    if (rules.animal(seat) == null && kit.seats().on(seat) == null) {
                        kit.seats().hop(seat);
                    }
                }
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
        next();
        if (rules.ended()) {
            set.after(10, () -> {
                kit.stage().sound(m, "block.bell.use", 1, 0.5);
                kit.stage().sound(m, "block.bell.resonate", 1, 0.8);
                everybody(4);
                for (Guest g : seated) {
                    Figure f = set.figures().get(name(g));
                    if (f != null) {
                        f.shake(); // they laugh
                    }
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
            rules.earned().forEach(id -> kit.levels().finished(id, round, SkillLevel.HARD));
            set.after(16, () -> {
                set.props().hop("menu.fox");
                kit.stage().sound(m, "ui.toast.challenge_complete", 0.6, 1.3);
            });
        }
        if (done == TeaRules.courses(SkillLevel.HARD).size()) { // all of it!
            for (int i = 0; i < 3; i++) {
                int n = i;
                set.after(6 + i * 10, () -> firework(n, GOLD));
            }
            for (int i = 0; i < 12; i++) { // it rains gold
                set.after(4 + i * 5, () -> {
                    for (int k = 0; k < 4; k++) {
                        double a = kit.random().nextDouble() * Math.PI * 2;
                        double far = Math.sqrt(kit.random().nextDouble()) * 3;
                        kit.stage().crumbs(m.plus(Math.sin(a) * far, 3.4, Math.cos(a) * far), Material.GOLD_BLOCK, 3);
                    }
                });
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

    /** The places are laid for what comes next, one after the other, with a clatter. */
    private void next() {
        List<Course> all = rules.courses();
        String to = rules.ended() || rules.course() + 1 >= all.size() ? "plate" : setting(all.get(rules.course() + 1));
        int n = 0;
        for (int i = 0; i < TeaRules.SEATS; i++) {
            int seat = i;
            if (set.props().has("plate." + seat) && !to.equals(setting(seat))) {
                set.after(16 + 6 * n++, () -> lay(seat, to));
            }
        }
    }

    private void lay(int seat, String to) {
        if (rules.phase() != Phase.CLEARING) {
            return; // it lies there already
        }
        if (eating.containsKey(seat)) { // not from under somebody's dinner
            set.after(4, () -> lay(seat, to));
            return;
        }
        settings[seat] = to;
        set.props().take("plate." + seat);
        show();
        kit.stage().sound(plate(seat), "block.decorated_pot.place", 0.6, 1.5);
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
            props.tap("teacake", west, MIDDLE_BOX, 0.7, TEACAKE); // no higher: whoever aims at the lid behind it wants no cake yet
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
            props.tap("lid.tap", m, MIDDLE_BOX, 1.1, CastleSite.TABLE); // and the animal on it
        } else {
            props.take("lid");
            props.take("lid.tap");
        }
        boolean told = phase == Phase.TELLING || phase == Phase.SWAP || phase == Phase.SERVING || phase == Phase.CLEARING;
        if (laid >= 4 && !lid && !told) { // or whoever sits opposite a guest couldn't see its wish
            props.grow("stand", Prop.art("castle_cake_stand", centre).scale(STAND));
        } else {
            props.take("stand");
        }
        if (laid >= 1) { // how hard it is, for everybody to see: on top of whatever is in the middle
            props.put("medal", Prop.art(LevelStand.art(level), lid ? centre.plus(0, CastleTeaArt.LID_HIGH * LID, 0)
                    : told ? centre : laid >= 4 ? centre.plus(0, CastleTeaArt.STAND_HIGH * STAND, 0) : m.plus(BESIDE, TOP, 0))
                    .scale(told ? MEDAL_LOW : 0.45)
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
                props.take("ring." + i);
                continue;
            }
            Spot at = bell(i);
            boolean up = i < rules.bells();
            props.put("bell." + i, Prop.art("castle_bell", up ? at : new Spot(at.x() + 0.12, at.y() + 0.13, at.z(), at.yaw(), -80))
                    .scale(0.55).light(up ? 15 : 4));
            if (phase == Phase.CAKE || phase == Phase.CHEERS || phase == Phase.OVER) {
                props.take("ring." + i); // they have nothing more to say: whoever taps here wants cake
            } else {
                props.tap("ring." + i, at, 0.42, 0.6, TEABELL + i);
            }
        }
        if (rules.hints(now())) {
            props.grow("again", Prop.art("castle_again", bell(1).plus(0, 0.62, 0)).scale(0.42).upright().light(15));
        } else {
            props.take("again");
        }
        lifted.values().removeIf(t -> t <= ticks);
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            String whose = whose(seat);
            Spot plate = plate(seat);
            UUID player = player(seat);
            String lies = setting(seat);
            if (whose != null && laid >= 2) {
                props.grow("plate." + seat, Prop.art("castle_" + lies + "_" + whose, plate).scale(SETTING));
            } else {
                props.take("plate." + seat);
            }
            boolean cheers = (phase == Phase.CHEERS || phase == Phase.OVER) && player != null;
            int slices = player == null ? 0 : rules.cake(player);
            if (whose != null && meant(seat)) { // whatever stands or lies there is the place; no higher than that, or it hides the place behind it
                props.tap("place." + seat, plate, PLACE_BOX, cheers ? 0.65 : slices > 0 ? 0.7 : eating.containsKey(seat) ? 0.8
                        : CastleArt.high("castle_" + lies + "_" + whose) * SETTING + 0.02, PLACE + seat);
            } else {
                props.take("place." + seat);
            }
            if (whose != null && laid >= 3 && !cheers) {
                props.put("cup." + seat, Prop.art("castle_cup_" + whose, plate.ahead(-0.18, 0.56)).scale(0.72));
            } else {
                props.take("cup." + seat);
            }
            if (player != null && bells && rules.playing()) { // who plays the fox, and whose mistakes are free
                boolean helps = helper(player);
                if (helps == (props.get("plays." + seat) != null && props.get("plays." + seat).scale() == FOX_HERE)) {
                    props.take("plays." + seat); // another animal than before: it grows there
                }
                props.grow("plays." + seat, Prop.art(LevelStand.art(helps ? SkillLevel.EASY : SkillLevel.HARD),
                        plate.ahead(0.08, -0.5)).scale(helps ? TURTLE_HERE : FOX_HERE).light(15));
            } else {
                props.take("plays." + seat);
            }
            if (!cheers) {
                props.take("cheers." + seat);
            } else if (!lifted.containsKey(seat)) { // a big one, where the cake stood
                Prop cup = Prop.art("castle_cup_" + whose, cup(seat)).scale(1.2);
                props.grow("cheers." + seat, rules.clinked(player) ? cup : cup.light(15));
            }
            Serving served = eating.get(seat);
            if (served != null) {
                if (!props.has("served." + seat)) {
                    props.put("served." + seat, Prop.art(served.food.art(), on(seat)).scale(FOOD_ON_PLATE));
                }
            } else {
                props.take("served." + seat);
            }
            if (slices > 0) {
                props.grow("cake." + seat, Prop.art("castle_cake_" + slices, on(seat)).scale(0.85));
            } else {
                props.take("cake." + seat);
            }
        }
        boolean feast = settled() && phase != Phase.CAKE && phase != Phase.CHEERS && phase != Phase.OVER
                && courses().get(Math.min(rules.course(), courses().size() - 1)).kind() == null;
        for (int i = 0; i < STARS; i++) { // a midnight feast: under the glass roof the stars come out
            if (feast) {
                double a = Math.PI * 2 * i / STARS + 0.3;
                props.grow("star." + i, Prop.art("castle_star", m.plus(Math.sin(a) * 3.2, 4.6 + i % 2 * 0.7, Math.cos(a) * 3.2)).scale(0.9)
                        .upright().light(15));
            } else {
                props.take("star." + i);
            }
        }
    }

    /** The sideboard: this course's dishes, under lids until they may be taken; with no meal on, the six sweets. */
    private void sideboard() {
        Phase phase = rules.phase();
        boolean covered = phase == Phase.LID || phase == Phase.TELLING || phase == Phase.SWAP;
        boolean dishes = phase == Phase.SERVING || phase == Phase.CLEARING;
        if (asleep >= 0) {
            covered = false;
            dishes = false;
        }
        List<Food> sweets = Food.of(TeaRules.Kind.SWEET);
        for (int n = 0; n < rules.board().size(); n++) {
            Food f = covered || dishes ? rules.board().get(n) : n >= 1 && n <= sweets.size() ? sweets.get(n - 1) : null;
            if (f != null && covered) {
                set.props().grow("cover." + n, Prop.art("castle_lid", sideboard(n)).scale(0.85));
            } else {
                set.props().take("cover." + n);
            }
            if (f != null && !covered) {
                set.props().put("food." + n, Prop.art(f.art(), sideboard(n)).scale(Math.min(1.05, (SHELF_UP - 0.04) / high(f.art()))));
            } else {
                set.props().take("food." + n);
            }
        }
    }

    /** How high a model is: no dish is as high as the shelf over it. */
    private static double high(String art) {
        return CastleArt.get(art).cubes().stream().mapToDouble(CastleArt.Cube::y1).max().orElse(16) / 16;
    }

    /** The menu over the sideboard: a picture for each course, and the crown over the best each of them ever came to. */
    private void menu() {
        SkillLevel level = level();
        List<Course> courses = courses();
        Phase phase = rules.phase();
        boolean on = phase == Phase.LID || phase == Phase.TELLING || phase == Phase.SWAP || phase == Phase.SERVING;
        Spot last = sideboard(rules.board().size() - 1);
        double z = (sideboard(0).z() + last.z()) / 2;
        int most = TeaRules.courses(SkillLevel.HARD).size();
        if (level != SkillLevel.HARD) {
            set.props().take("menu.fox");
        }
        for (int i = 0; i < most; i++) {
            if (i >= courses.size()) {
                set.props().take("menu." + i);
                set.props().take("shelf." + i);
                set.props().take("best." + i);
                continue;
            }
            Spot edge = new Spot(last.x() - 0.5 + SHELF_DEEP, last.y() + SHELF_UP + SHELF_THICK,
                    z + ((courses.size() - 1) / 2.0 - i) * MENU_APART, -90, 0);
            set.props().put("shelf." + i, Prop.item(Material.CHERRY_PLANKS, edge.plus(-SHELF_DEEP / 2, -SHELF_THICK, 0))
                    .stretch(MENU_APART, SHELF_THICK, SHELF_DEEP));
            TeaRules.Kind kind = courses.get(i).kind();
            String art = kind == null ? "castle_menu_star" : MENU.get(kind);
            Spot at = edge.ahead(-front(art, MENU_SCALE), 0);
            boolean bright = i < rules.finishedCourses() || on && i == rules.finishedCourses();
            set.props().put("menu." + i, Prop.art(art, at).scale(MENU_SCALE)
                    .light(bright ? 15 : 7));
            int n = i + 1;
            if (level == SkillLevel.HARD && n == TeaRules.FOX_DONE) {
                goal(edge, rules.finishedCourses() >= n);
            }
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

    /** How far a model comes forward from its middle: so far from the shelf's edge it stands, and nothing of it is hidden. */
    private static double front(String art, double scale) {
        return CastleArt.get(art).cubes().stream().mapToDouble(c -> 8 - c.z0()).max().orElse(0) / 16 * scale;
    }

    /** After the course that makes the fox's count: a fox of stone, until it is done. */
    private void goal(Spot edge, boolean done) {
        String art = LevelStand.art(SkillLevel.HARD) + (done ? "" : "_grey");
        set.props().put("menu.fox", Prop.art(art, edge.ahead(-front(art, 0.5), MENU_APART / 2)).scale(0.5).light(done ? 15 : 9));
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
        for (int seat : new int[]{2, 3, 0, 1, 4, 5}) {
            Guest g = rules.animal(seat);
            if (g != null && set.figures().get(name(g)) == null) {
                arrive(seat, g, n++);
            }
        }
        for (Guest g : List.copyOf(seated)) { // one that gave its stool to somebody without cake
            Figure f = set.figures().get(name(g));
            if (f != null && seatOf(g) < 0) {
                seated.remove(g);
                f.hop(1);
                set.after(8, () -> goodbye(g, stoolAt(f.at())));
            }
        }
    }

    /** The stool nearest to {@code at}. */
    private int stoolAt(Spot at) {
        int best = 0;
        for (int i = 1; i < TeaRules.SEATS; i++) {
            if (stool(i).from(at) < stool(best).from(at)) {
                best = i;
            }
        }
        return best;
    }

    private void arrive(int seat, Guest guest, int nth) {
        Look look = LOOKS.get(guest);
        Spot floor = stool(seat).ahead(-1.4, 0).plus(0, -STOOL, 0);
        UUID there = kit.seats().on(seat);
        if (there != null) { // somebody without a place of their own at this table: the guest has it now
            kit.seats().up(there);
        }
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
            Spot at = stool(seat).ahead(0.14, 0).plus(0, c * CUSHION, 0);
            set.props().put(cushions(guest) + c, Prop.art("castle_cushion", at));
            set.props().tap(cushions(guest) + c, at, 0.75, CUSHION, CastleSite.SEAT + seat);
        }
    }

    /** It sits, wherever that is now. */
    private void landed(Guest guest) {
        int seat = seatOf(guest);
        Figure f = set.figures().get(name(guest));
        if (seat < 0 || f == null) {
            return;
        }
        cushion(seat, guest);
        boxes.remove(guest);
        box(guest, seat);
        f.face(middle());
        f.hop(1);
        kit.stage().sound(f.at(), "block.wool.place", 0.7, 1.2);
        seated.add(guest);
        show();
    }

    /** A tap on a guest is a tap on its cloud as well, however big that is. */
    private void box(Guest guest, int seat) {
        Figure f = set.figures().get(name(guest));
        double high = LOOKS.get(guest).wish() + CastleTeaArt.CLOUD_HIGH * wide(Math.max(1, rules.wants(seat).size()));
        if (f != null && high > boxes.getOrDefault(guest, 0.0)) {
            boxes.put(guest, high);
            f.tap(CastleSite.SEAT + seat, GUEST_BOX, high);
        }
    }

    /** How big a cloud with so many dishes in it is drawn. */
    private static double wide(int dishes) {
        return dishes == 1 ? 1.05 : dishes == 2 ? 1.35 : 1.7;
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
            Predicate<Player> reads = p -> rules.open(seat, p.getUniqueId(), now());
            double wide = wide(wants.size());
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
        for (int seat = 0; seat < TeaRules.SEATS; seat++) {
            Guest animal = rules.animal(seat);
            UUID sits = rules.guest(seat);
            if (animal != null && seated.contains(animal)) {
                box(animal, seat);
            } else if (sits != null && !rules.wants(seat).isEmpty() && kit.seats().stool(sits) == seat) { // their thought is them as well
                set.props().tap("wish." + seat + ".tap", over(seat), GUEST_BOX, CastleTeaArt.CLOUD_HIGH * wide(1), CastleSite.SEAT + seat);
            } else {
                set.props().take("wish." + seat + ".tap");
            }
        }
        for (Player p : kit.visitors()) { // a soft plop for whoever one closes to
            Set<Integer> open = new HashSet<>();
            boolean closed = false;
            for (int seat = 0; seat < TeaRules.SEATS; seat++) {
                if (rules.open(seat, p.getUniqueId(), now())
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
                    return new Spot(at.x(), at.y() + OVER_HEAD, at.z(), 0, 0);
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
        SkillLevel counts = rules.counts();
        kit.evening().finished(done, CastleActivity.TEA, counts);
        if (counts != null && counts != SkillLevel.HARD && round != null) { // the fox's is written down when it was done
            done.forEach(p -> kit.levels().finished(p.getUniqueId(), round, counts));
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
        for (Player p : kit.visitors()) { // whoever sits there still has their place at the next one
            int stool = kit.seats().stool(p.getUniqueId());
            if (stool >= 0 && rules.sit(p.getUniqueId(), stool, now())) {
                later.add(p.getUniqueId());
            }
        }
        if (!kit.visitors().isEmpty()) {
            second();
        }
    }

    private void forget() {
        rules.clear();
        asleep = -1;
        again = false;
        kit.story().gone(CastleActivity.TEA);
        round = null;
        hands.clear();
        fetching.clear();
        taken.clear();
        eating.clear();
        seated.clear();
        reading.clear();
        lifted.clear();
        Arrays.fill(settings, null);
        later.clear();
        wishers.clear();
        boxes.clear();
        shown = Phase.BARE;
        teller = -1;
        told = 0;
        empty = 0;
    }

    @Override
    public void left(UUID player) {
        hands.remove(player);
        kit.hands().left(player);
        atTea.remove(player);
        taken.remove(player);
        fetching.remove(player);
        reading.remove(player);
        later.remove(player);
        wishers.remove(player);
        rules.left(player, now());
        if (asleep >= 0 && rules.part().isEmpty()) { // nobody comes back for it
            clear();
        } else if (!kit.visitors().isEmpty()) {
            show();
        }
    }

    @Override
    public void stop() {
        forget();
    }
}
