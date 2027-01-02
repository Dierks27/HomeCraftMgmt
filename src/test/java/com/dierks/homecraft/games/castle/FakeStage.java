package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A {@link CastleStage} that writes everything down: what stands where and who sees it, every sound and sparkle, what is
 * in each hand. With it a room of the castle runs whole in a test, on the real plan, tick by tick ({@link #run}), and
 * tapped as a player taps ({@link #tap}). {@link #standing} is empty when nothing was left behind.
 *
 * <p>For the rooms still to come: {@code new FakeStage()}, {@link #join} somebody, make the room with {@link #kit} and
 * {@link #add} it.
 */
final class FakeStage implements CastleStage, CastleScreens {

    /** Something that stands now. */
    static final class Standing {
        Thing thing;
        Spot at;
        Body body;
        Pose pose = Pose.STAND;
        /** As on the server: settled when it is put there, whatever it is drawn as later. */
        boolean everyone;
        final Set<Player> seenBy = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /** A sound, a sparkle, a wave, a lid, a wobble or a bell, and where ({@code null}: only for one player). */
    record Heard(String what, Spot at) {
    }

    /** A sound, when, how loud and how high: what one would hear. */
    record Sounded(long at, String sound, double volume, double pitch) {
    }

    final List<Sounded> sounded = new ArrayList<>();

    /** A firework, and when. */
    record Rocket(long at, Spot where, Burst how, int[] colours) {
    }

    final List<Rocket> rockets = new ArrayList<>();

    static final CastleSite SITE = CastlePlanner.plan(CastleSettings.defaults().box());
    private static final Map<Cell, String> BLOCKS = SITE.blocks();

    /** What shows somebody with a flower in their hand where to go: one over the gate, two over the garden. */
    static final int FLOWER = 3;

    final Map<UUID, Standing> standing = new LinkedHashMap<>();
    final List<Heard> heard = new ArrayList<>();
    final List<Player> players = new ArrayList<>();
    final Map<Player, Spot> where = new IdentityHashMap<>();
    final Set<Player> pack = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    final Map<UUID, String> hands = new HashMap<>();
    /** What is on each head from {@link #hat}. */
    final Map<UUID, Material> hats = new HashMap<>();
    /** The crown each was lent, and how many lost tiaras each has found (three: the Rose Tiara is theirs). */
    final Map<UUID, String> crowns = new HashMap<>();
    final Map<UUID, Integer> tiaras = new HashMap<>();
    /** What each (by name) has on from the Wardrobe (nobody named here: the Pink Dress), and who can't dress up at all. */
    final Map<String, List<String>> outfits = new HashMap<>();
    final Set<String> undressed = new HashSet<>();
    /** What was said over a hotbar. */
    final List<String> told = new ArrayList<>();
    /** Who was told that the Rose Tiara is theirs. */
    final List<UUID> kept = new ArrayList<>();
    /** The chests and hat boxes whose lids are up. */
    final Set<Cell> lids = new HashSet<>();
    final Map<UUID, Map<String, Long>> counters = new HashMap<>();
    /** Which picture of the next screen is tapped, or -1: none. */
    int wishTapped = -1;
    final List<String> screens = new ArrayList<>();
    /** Whether anything can be put there (a chunk that isn't loaded). */
    boolean loaded = true;
    boolean storeBroken;
    /** The evening as it is kept: what a castle that starts again finds. */
    String evening;
    /** How often it was written. */
    int written;
    /** The last visits, as they are kept. */
    String visits;
    final CastleEvening.Store story = new CastleEvening.Store() {
        @Override
        public String load() throws Exception {
            if (storeBroken) {
                throw new Exception("no database");
            }
            return visits;
        }

        @Override
        public void save(String line) throws Exception {
            if (storeBroken) {
                throw new Exception("no database");
            }
            visits = line;
        }
    };
    long day = 20_000;
    /** What the evening said in the server's log. */
    final List<String> logged = new ArrayList<>();
    private final java.util.logging.Logger log = java.util.logging.Logger.getAnonymousLogger();
    /** Whether the seats have their cushions here, for whoever looks at them. */
    boolean cushioned;
    /** Whether this server has cushions of its own; who presses a key to walk; who reaches as far as a block. */
    boolean cushions;
    final Set<UUID> walking = new HashSet<>();
    final Set<UUID> reaching = new HashSet<>();
    /** Where whoever sits sits. */
    final Map<UUID, Spot> seats = new HashMap<>();
    /** What each sees for a sky ({@code null}: the world's own), and the tokens each was given. */
    final Map<UUID, Long> skies = new HashMap<>();
    final Map<UUID, List<CastleActivity>> rewards = new HashMap<>();
    /** The most that ever stood at once. */
    int most;
    long now = 1_000_000;
    private int ticks;

    final CastleTaps taps = new CastleTaps(null);
    final List<CastleRoom> rooms = new ArrayList<>();
    final CastleKit kit = new CastleKit(() -> SITE, () -> players, this, taps, new CastleLevels(new CastleLevels.Store() {
        @Override
        public Map<String, Long> load(UUID player) throws Exception {
            if (storeBroken) {
                throw new Exception("no database");
            }
            return counters.getOrDefault(player, Map.of());
        }

        @Override
        public void set(UUID player, String key, long value) throws Exception {
            if (storeBroken) {
                throw new Exception("no database");
            }
            counters.computeIfAbsent(player, id -> new HashMap<>()).put(key, value);
        }
    }), this, new Random(0));

    FakeStage() {
        this(7);
    }

    /** With the luck of {@code seed}. */
    FakeStage(long seed) {
        kit.random().setSeed(seed);
        kit.levels().littles(false); // these tests are of whole games; those of somebody's first one say so
        kit.story().keep(story, () -> now, java.util.logging.Logger::getAnonymousLogger); // {@link #logged} is the evening's
        rooms.add(kit.story());
        rooms.add(kit.evening());
        CastleSeats seats = kit.seats();
        rooms.add(new CastleRoom() { // one sits as in the castle; the cushions themselves only where a test asks for them
            @Override
            public void tick() {
                seats.tick();
            }

            @Override
            public void second() {
                if (cushioned) {
                    seats.second();
                }
            }

            @Override
            public void left(UUID player) {
                seats.left(player);
            }

            @Override
            public void stop() {
                seats.stop();
            }
        });
        kit.evening().after(a -> rooms.stream().anyMatch(r -> r.busy() && (a == null || r.activity() == a)));
        log.setUseParentHandlers(false);
        log.addHandler(new java.util.logging.Handler() {
            @Override
            public void publish(java.util.logging.LogRecord r) {
                logged.add(r.getLevel() + " " + r.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        kit.evening().keep(new CastleEvening.Store() {
            @Override
            public String load() throws Exception {
                if (storeBroken) {
                    throw new Exception("no database");
                }
                return evening;
            }

            @Override
            public void save(String line) throws Exception {
                if (storeBroken) {
                    throw new Exception("no database");
                }
                evening = line;
                written++;
            }
        }, () -> day, () -> log);
    }

    // ---- the castle's part --------------------------------------------------------------------------------------------------

    <R extends CastleRoom> R add(R room) {
        rooms.add(room);
        return room;
    }

    static Player player(String name) {
        UUID id = UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return (Player) Proxy.newProxyInstance(FakeStage.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) ->
                switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "getName", "toString" -> name;
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == a[0];
                    default -> throw new UnsupportedOperationException("a room asked a player for " + m.getName()
                            + ": ask the stage");
                });
    }

    /** Somebody comes in and stands on the plaza. */
    Player join(String name, boolean withPack) {
        Player p = player(name);
        if (withPack) {
            pack.add(p);
        }
        where.put(p, SITE.arrival(players.size()));
        players.add(p);
        rooms.forEach(r -> r.came(p));
        return p;
    }

    /** They are gone, whatever way; after the last one everything is put away, as the castle does it. */
    void leave(Player p) {
        players.remove(p);
        where.remove(p);
        hands.remove(p.getUniqueId());
        hats.remove(p.getUniqueId());
        kit.levels().forget(p.getUniqueId());
        rooms.forEach(r -> r.left(p.getUniqueId()));
        if (players.isEmpty()) {
            rooms.forEach(CastleRoom::stop);
            kit.clear();
        }
        if (seats.containsKey(p.getUniqueId())) {
            throw new AssertionError(p + " is gone and still sits there");
        }
    }

    /**
     * The castle stops with whoever is in still in it (a reload, a failure): the rooms are told only that. Afterwards
     * {@link #standing} and {@link #lids} must be empty; {@link #players} are gone too, as their sessions end.
     */
    void castleStops() {
        rooms.forEach(CastleRoom::stop);
        kit.clear();
        if (!seats.isEmpty()) {
            throw new AssertionError("somebody still sits there");
        }
        players.clear();
        where.clear();
        hands.clear();
        hats.clear();
    }

    void walk(Player p, double x, double y, double z) {
        where.put(p, new Spot(SITE.box().minX() + x, SITE.box().minY() + y, SITE.box().minZ() + z, 0, 0));
    }

    /** So many ticks go by, with their seconds. */
    void run(int n) {
        for (int i = 0; i < n; i++) {
            ticks++;
            now += 50;
            if (players.isEmpty()) {
                if (ticks % 20 == 0) {
                    kit.evening().retry();
                }
                continue;
            }
            kit.tick();
            rooms.forEach(CastleRoom::tick);
            if (ticks % 20 == 0) {
                kit.second();
                rooms.forEach(CastleRoom::second);
            }
            most = Math.max(most, standing.size());
        }
    }

    /** A tap on {@code key}, landing at {@code at}, more than half a second after the last one. */
    void tap(Player p, String key, Spot at) {
        run(11);
        taps.press(p, key, at, null, now);
    }

    void tap(Player p, String key) {
        tap(p, key, where(p));
    }

    /** They choose an animal at a stand ({@code level.ball:2}): one tap, and one more on "play this one" where that comes. */
    void choose(Player p, String key) {
        tap(p, key);
        int colon = key.indexOf(':') + 1;
        String play = key.substring(0, colon) + (LevelStand.PLAY + Integer.parseInt(key.substring(colon)));
        run(LevelStand.REST + 1);
        if (taps.marks().containsValue(play)) {
            tap(p, play);
        }
    }

    // ---- what stands -----------------------------------------------------------------------------------------------------------

    @Override
    public UUID stand(Thing thing, Spot at) {
        if (!loaded) {
            return null;
        }
        if (thing instanceof Cushion && !cushions) {
            throw new AssertionError("this server has no cushions");
        }
        Standing s = new Standing();
        s.thing = thing;
        s.at = at;
        s.body = thing instanceof Body b ? b : null;
        s.everyone = thing instanceof Shown d && d.everyone();
        UUID id = UUID.randomUUID();
        standing.put(id, s);
        return id;
    }

    @Override
    public boolean stands(UUID id) {
        return standing.containsKey(id);
    }

    @Override
    public void away(UUID id) {
        standing.remove(id);
        carried.remove(id);
    }

    @Override
    public void move(UUID id, Spot to, int ticks) {
        if (carried.containsKey(id)) {
            throw new AssertionError("it would get off");
        }
        standing.get(id).at = to;
        carried.forEach((thing, on) -> {
            Standing s = on.equals(id) ? standing.get(thing) : null;
            if (s != null) {
                s.at = new Spot(to.x(), to.y() + SADDLE, to.z(), s.at.yaw(), s.at.pitch());
            }
        });
    }

    @Override
    public void reshape(UUID id, Shown now, int ticks) {
        standing.get(id).thing = now;
    }

    @Override
    public void dress(UUID id, Body now) {
        standing.get(id).body = now;
    }

    /** What each animal is doing of its own kind's now. */
    final Map<UUID, com.dierks.homecraft.wand.DanceFigure.Act> acts = new HashMap<>();

    @Override
    public boolean told(UUID id) {
        return ticks % 3 == 0;
    }

    /** What is carried, and by whom. */
    final Map<UUID, UUID> carried = new HashMap<>();

    @Override
    public double[] mount(UUID thing, UUID animal) {
        Standing s = standing.get(thing);
        Standing on = standing.get(animal);
        carried.put(thing, animal);
        s.at = new Spot(on.at.x(), on.at.y() + SADDLE, on.at.z(), s.at.yaw(), s.at.pitch());
        return new double[]{0, SADDLE, 0};
    }

    /** So high over its feet an animal here carries what it carries. */
    static final double SADDLE = 0.8;

    @Override
    public double rises(UUID animal, com.dierks.homecraft.wand.DanceFigure.Act act) {
        return 0;
    }

    @Override
    public void turn(UUID id, float yaw, float pitch, int ticks) {
        Standing s = standing.get(id);
        if (!carried.containsKey(id)) {
            throw new AssertionError("nobody carries it");
        }
        s.at = new Spot(s.at.x(), s.at.y(), s.at.z(), yaw, pitch);
    }

    @Override
    public void spring(UUID id) {
        heard.add(new Heard("spring", standing.get(id).at));
    }

    @Override
    public void gesture(UUID id, com.dierks.homecraft.wand.DanceFigure.Act act, Gesture how) {
        if (how == Gesture.ENDS) {
            acts.remove(id, act);
        } else {
            acts.put(id, act);
        }
    }

    @Override
    public void pose(UUID id, Pose pose) {
        standing.get(id).pose = pose;
    }

    @Override
    public void wave(UUID id) {
        heard.add(new Heard("wave", standing.get(id).at));
    }

    @Override
    public boolean cushions() {
        return cushions;
    }

    @Override
    public List<Player> viewers() {
        return List.copyOf(players);
    }

    @Override
    public boolean draws(Player player) {
        return pack.contains(player);
    }

    @Override
    public void show(Player player, UUID id, boolean seen) {
        if (seen) {
            standing.get(id).seenBy.add(player);
        } else {
            standing.get(id).seenBy.remove(player);
        }
    }

    @Override
    public Spot where(Player player) {
        return where.get(player);
    }

    @Override
    public boolean moves(Player player) {
        return walking.contains(player.getUniqueId());
    }

    @Override
    public void reach(Player player, boolean far) {
        if (far) {
            reaching.add(player.getUniqueId());
        } else {
            reaching.remove(player.getUniqueId());
        }
    }

    @Override
    public void hold(Player player, String art, String name) {
        if (art == null) {
            hands.remove(player.getUniqueId());
        } else {
            hands.put(player.getUniqueId(), art);
        }
    }

    @Override
    public void hat(Player player, Material hat, String name) {
        if (hat == null) {
            hats.remove(player.getUniqueId());
        } else {
            hats.put(player.getUniqueId(), hat);
        }
    }

    @Override
    public List<String> outfit(Player player) {
        return outfits.getOrDefault(player.getName(), List.of("dress_pink"));
    }

    @Override
    public boolean dresses(Player player) {
        return !undressed.contains(player.getName());
    }

    @Override
    public void tell(Player player, String words) {
        told.add(player.getName() + ": " + words);
    }

    @Override
    public boolean owns(Player player, String piece) {
        return "tiara_rose".equals(piece) && tiaras.getOrDefault(player.getUniqueId(), 0) >= 3;
    }

    @Override
    public Prize hunted(Player player) {
        if (owns(player, "tiara_rose")) {
            return null;
        }
        int n = tiaras.merge(player.getUniqueId(), 1, Integer::sum);
        return new Prize(n, 3, n == 3);
    }

    @Override
    public void crown(Player player, String piece, boolean keep) {
        if (hats.containsKey(player.getUniqueId())) {
            throw new AssertionError("a crown under a " + hats.get(player.getUniqueId()));
        }
        crowns.put(player.getUniqueId(), piece);
        if (keep) {
            if (!"tiara_rose".equals(piece)) {
                throw new AssertionError("only the Rose Tiara is kept, not " + piece);
            }
            kept.add(player.getUniqueId());
        }
    }

    @Override
    public void uncrown(UUID player) {
        crowns.remove(player);
    }

    @Override
    public void reward(Player player, CastleActivity activity) {
        rewards.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(activity);
    }

    @Override
    public boolean sit(Player player, Spot at) {
        if (seats.containsKey(player.getUniqueId())) {
            return false;
        }
        seats.put(player.getUniqueId(), at);
        where.put(player, at.plus(0, -0.6, 0));
        return true;
    }

    @Override
    public boolean sits(UUID player) {
        return seats.containsKey(player);
    }

    @Override
    public void sway(UUID player, Spot to, int ticks) {
        seats.computeIfPresent(player, (id, was) -> to);
    }

    @Override
    public void rise(UUID player, Spot to) {
        seats.remove(player);
        for (Player p : players) {
            if (to != null && p.getUniqueId().equals(player)) {
                where.put(p, to);
            }
        }
    }

    @Override
    public void sky(Player player, long time) {
        if (!players.contains(player)) {
            throw new AssertionError("a sky for somebody who isn't here");
        }
        if (time < 0 || time >= 24_000) {
            throw new AssertionError("no such time of day: " + time);
        }
        skies.put(player.getUniqueId(), time);
    }

    @Override
    public void daylight(UUID player) {
        skies.remove(player);
    }

    @Override
    public void firework(Spot at, Burst how, int... colours) {
        if (!SITE.box().contains(at.x(), at.y(), at.z()) || colours.length == 0) {
            throw new AssertionError("a firework outside the castle: " + at);
        }
        heard.add(new Heard("firework", at));
        rockets.add(new Rocket(now, at, how, colours));
    }

    @Override
    public void sound(Spot at, String sound, double volume, double pitch) {
        check(sound, pitch);
        heard.add(new Heard(sound, at));
        sounded.add(new Sounded(now, sound, volume, pitch));
    }

    @Override
    public void sound(Player player, String sound, double volume, double pitch) {
        check(sound, pitch);
        heard.add(new Heard(sound, null));
        sounded.add(new Sounded(now, sound, volume, pitch));
    }

    private static void check(String sound, double pitch) {
        if (!sound.matches("(hcm_castle:)?[a-z_.]+") || pitch < 0.5 || pitch > 2) {
            throw new AssertionError("no such sound: " + sound + " at " + pitch);
        }
    }

    @Override
    public void sparkle(Spot at, Particle what, int count, double spread, double speed) {
        if (what.getDataType() != Void.class) {
            throw new AssertionError(what + " needs more than a place");
        }
        heard.add(new Heard(what.name(), at));
    }

    @Override
    public void crumbs(Spot at, Material material, int count) {
        heard.add(new Heard("crumbs", at));
    }

    /** What stands in the plan there; a lid, a vase or a bell that isn't one is a mistake. */
    private static void there(Cell at, String... blocks) {
        String is = BLOCKS.getOrDefault(at, "nothing");
        for (String b : blocks) {
            if (is.startsWith("minecraft:" + b)) {
                return;
            }
        }
        throw new AssertionError("no " + String.join(" or ", blocks) + " at " + at + " but " + is);
    }

    private static Spot middle(Cell at) {
        return new Spot(at.x() + 0.5, at.y(), at.z() + 0.5, 0, 0);
    }

    @Override
    public void lid(Cell at, boolean open) {
        there(at, "chest", "pink_shulker_box");
        if (open ? lids.add(at) : lids.remove(at)) {
            heard.add(new Heard(open ? "lid.open" : "lid.close", middle(at)));
        }
    }

    @Override
    public void wobble(Cell at) {
        there(at, "decorated_pot");
        heard.add(new Heard("wobble", middle(at)));
    }

    @Override
    public void ring(Cell at) {
        there(at, "bell");
        heard.add(new Heard("bell", middle(at)));
    }

    @Override
    public void lidsDown() {
        lids.clear();
    }

    // ---- the screens --------------------------------------------------------------------------------------------------------------

    @Override
    public void askWish(Player player, List<TeaRules.Food> choices, Consumer<TeaRules.Food> then) {
        screens.add("wish");
        if (wishTapped >= 0) {
            then.accept(choices.get(wishTapped % choices.size()));
        }
    }

    @Override
    public void wardrobe(Player player, com.dierks.homecraft.dressup.WardrobePage page) {
        screens.add("wardrobe" + (page == null ? "" : " " + page));
    }

    @Override
    public void read(Player player, CastleBook.Chapter chapter) {
        screens.add("book" + (chapter == null ? "" : " " + chapter.id()));
    }

    // ---- questions ------------------------------------------------------------------------------------------------------------------

    /** The models (or plain things) this player sees now. */
    List<String> sees(Player p) {
        List<String> out = new ArrayList<>();
        for (Standing s : standing.values()) {
            if (s.thing instanceof Shown shown && (s.everyone || s.seenBy.contains(p))) {
                out.add(shown.model() != null ? shown.model().substring("hcm:".length()) : shown.material().name());
            }
        }
        return out;
    }

    long count(Class<? extends Thing> kind) {
        return standing.values().stream().filter(s -> kind.isInstance(s.thing)).count();
    }

    Set<String> sounds() {
        Set<String> out = new HashSet<>();
        heard.forEach(h -> out.add(h.what()));
        return out;
    }
}
