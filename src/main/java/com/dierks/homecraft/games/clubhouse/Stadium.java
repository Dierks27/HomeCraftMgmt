package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.sound.Noise;
import com.dierks.homecraft.football.sound.Speaker;
import com.dierks.homecraft.football.stage3d.FieldStage;
import com.dierks.homecraft.football.stage3d.Stage3d;
import com.dierks.homecraft.football.stage3d.Tableau;
import com.dierks.homecraft.football.tv.Beside;
import com.dierks.homecraft.football.tv.FootballTv;
import com.dierks.homecraft.football.tv.Picture;
import com.dierks.homecraft.football.tv.Screen;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.football.tv.TvStage;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.world.Cushions;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.pack.StadiumArt;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.WeatherType;
import org.bukkit.block.Biome;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Going to the game: whoever has the Parlor's football clicks the ball on its bar and sits in the stands of a full-size stadium
 * ({@link StadiumPlan}), where the game that is on the big screen is played by men as large as life. It follows the same
 * moment as the screen ({@link Beside}) and decides nothing about the game. A cushion in the hand takes him from one seat to the next
 * ({@link StadiumPlan.Stand}: at midfield, high up, behind either goal), and the last one is kept for next time. A stool in the hand, the
 * lit door behind the seats and a button of the remote take him back to where he sat.
 *
 * <p>He stays a visitor of the Clubhouse all the while, so his things, a lost connection and a restart are as safe as in there. And it is
 * as secret as the Parlor: {@link ParlorGuard} counts it as a part of it, and nobody else is ever told of anything in it. But it is
 * no place for games of chance: {@code GamesService.inParlor} is false there.
 *
 * <p>With nobody in it there is not one entity, no loaded chunk and no packet. Main thread only.
 */
final class Stadium implements Beside {

    /** The kit's action, and the taps. */
    static final String ACTION = "stadium_back";
    static final String ANOTHER = "stadium_seat";
    static final String TAP_GO = "stadium:go";
    static final String TAP_BACK = "stadium:back";
    /** So long he waits for the place to be there, and the place for somebody to come, ticks. */
    private static final int PATIENCE = 20 * 5;
    private static final int LINGERS = 20 * 20;
    /** And so long he sits in a stadium where nothing is on, and is counted as on his way after he has picked a game. */
    private static final int NOTHING_ON = 20 * 60;
    private static final int PICKING = 20 * 120;
    private static final int RESTS = 20 * 60;
    /** Chunks one must see to have all of the stands from behind a goal, whatever the server sends elsewhere. From the beginning on: what is gone for a moment as he changes his seat is a hole. */
    private static final int SEES = 11;
    /** In the dark at most so long as he comes, and so long of it with all of the building there, ticks. */
    private static final int DARK = 20 * 6;
    private static final int BUILDS = 25;
    /** From one change of seats to the next, ticks: one click is never two. */
    private static final int CHANGES = 6;

    /** Where he was in the Parlor; {@code sat}: on a stool, and that is its place. */
    private record From(boolean sat, Location at) {
    }

    private static final class Trip {
        int waited;
        boolean ready;
    }

    private final Clubhouse club;
    private final ParlorFootball football;
    private final FootballTv tv;
    private final Map<UUID, From> from = new HashMap<>();
    private final Map<UUID, Trip> trips = new HashMap<>();
    /** Clicked on the ball with nothing on: as soon as a game is, he goes. Ticks left. */
    private final Map<UUID, Integer> picking = new HashMap<>();
    /** Whose light and weather are the stadium's now. */
    private final Map<UUID, Sky> lit = new HashMap<>();
    /** Who came just now: he hears nothing for a moment, so that his murmur begins anew out here. */
    private final Map<UUID, Integer> fresh = new HashMap<>();
    /** Who is in there but still in the dark, and for how many ticks at most: till his computer was sent all of the building, and has built it. */
    private final Map<UUID, Integer> dark = new HashMap<>();
    private List<Player> inside = List.of();
    private final Set<Long> chunks = new HashSet<>();
    private final Entity[] seats = new Entity[StadiumPlan.seats(ClubhouseSettings.defaults().stadiumBox()).size()];
    private StadiumDress dress;
    private Stage3d field;
    private Screen board;
    private final Interaction[] doors = new Interaction[StadiumPlan.Stand.values().length];
    /** When he changed his seat last. */
    private final Map<UUID, Integer> changed = new HashMap<>();
    private final Tableau now = new Tableau();
    private String playing = "";
    private final BarBall ball;
    private int idle;
    private int lingers;
    private int ticks;
    private String trouble = "";
    /** After something went wrong it is left alone for so many ticks. */
    private int rests;
    /** Whose seat is which, from the moment he is on his way till he sits on it: two who come together get two. */
    private final Map<Integer, UUID> taken = new HashMap<>();

    Stadium(Clubhouse club, ParlorFootball football, FootballTv tv) {
        this.club = club;
        this.football = football;
        this.tv = tv;
        this.ball = new BarBall(club);
    }

    // ---- where it is -------------------------------------------------------------------------------------------------------

    private StadiumRoom room() {
        return club.stadiumRoom();
    }

    private World world() {
        ClubhouseRoom r = club.liveRoom();
        return r == null || !r.open() ? null : Bukkit.getWorld(r.world());
    }

    private Box box() {
        return room().box();
    }

    /** Does it stand, and is the way to it open? */
    boolean ready() {
        return club.settings().stadium() && room() != null && room().open() && world() != null;
    }

    /** Is somebody in it now, a visitor or not? */
    boolean in(Player p) {
        return ready() && in(p.getWorld().getName(), p.getX(), p.getY(), p.getZ());
    }

    boolean in(String world, double x, double y, double z) {
        StadiumRoom r = room();
        ClubhouseRoom house = club.liveRoom();
        return r != null && r.open() && house != null && world.equalsIgnoreCase(house.world()) && r.box().contains(x, y, z);
    }

    // ---- there and back ----------------------------------------------------------------------------------------------------

    /** The ball on the bar. With nothing on he picks a game first, and is taken there as soon as it is. */
    void tapped(Player p) {
        if (!ready() || !football.remote().has(p) && !ParlorFootball.may(p)) {
            return;
        }
        if (!tv.on()) {
            picking.put(p.getUniqueId(), PICKING);
            football.remote().open(p);
            return;
        }
        go(p);
    }

    void go(Player p) {
        if (!ready() || !ParlorFootball.may(p) || in(p) || trips.containsKey(p.getUniqueId())) {
            return;
        }
        if (!pack(p)) {
            p.sendMessage(Text.of("&7The stadium is made of our pictures: take the server's resource pack first, then click the ball again."));
            return;
        }
        picking.remove(p.getUniqueId());
        p.closeInventory();
        trips.put(p.getUniqueId(), new Trip());
        p.playSound(p.getLocation(), org.bukkit.Sound.ITEM_TRIDENT_RIPTIDE_1, SoundCategory.PLAYERS, 0.35f, 1.5f);
        p.sendActionBar(Text.of("&aOff to the stadium..."));
        load();
    }

    /** Back to the bar: onto his stool when nobody else has it, else where he stood. */
    void back(Player p) {
        if (!in(p)) {
            return;
        }
        From f = from.remove(p.getUniqueId());
        ClubhouseRoom r = club.liveRoom();
        own(p);
        p.leaveVehicle();
        p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_WOODEN_DOOR_OPEN, SoundCategory.PLAYERS, 0.7f, 0.9f);
        p.getInventory().setHeldItemSlot(0); // the stool is gone from his hand
        if (!ParlorGuard.may(p)) {
            club.outOfParlor(p);
            return;
        }
        Location at = f == null ? null : f.at;
        if (at != null && r.inParlorWalls(at.getWorld().getName(), at.getX(), at.getY(), at.getZ())) {
            // a step beside his stool first: somebody else may have it now
            club.moveTo(p, new ClubhouseSite.Spot(f.sat ? at.getX() - 1 : at.getX(), f.sat ? Math.floor(at.getY()) + 0.1 : at.getY(), at.getZ(), at.getYaw()));
        } else {
            club.moveTo(p, r.parlorArrival());
        }
        club.parlorGuard().entered(p);
        if (f != null && f.sat) {
            stool(p, at, 20);
        }
    }

    /** Onto the cushion there, as soon as it lies there again: with nobody in the room it may have been gone. {@code tries}: every third tick. */
    private void stool(Player p, Location at, int tries) {
        Bukkit.getScheduler().runTaskLater(club.plugin(), () -> {
            if (!p.isOnline() || p.isInsideVehicle() || p.isSneaking() || !p.getWorld().equals(at.getWorld()) || p.getLocation().distanceSquared(at) > 4) {
                return; // he is off somewhere already
            }
            Entity seat = at.getWorld().getNearbyEntities(at, 0.6, 0.8, 0.6, ClubCushions::ours).stream().findFirst().orElse(null);
            if (seat == null && tries > 0) {
                stool(p, at, tries - 1);
            } else if (seat != null && seat.isEmpty()) {
                seat.addPassenger(p);
            }
        }, 3);
    }

    private static Location at(Player p, Entity vehicle) {
        Location at = vehicle == null ? p.getLocation() : vehicle.getLocation();
        at.setYaw(p.getLocation().getYaw());
        return at;
    }

    /** Onto that seat, as soon as he is there. {@code tries}: every second tick. */
    private void later(Player p, int place, String words, int tries) {
        Bukkit.getScheduler().runTaskLater(club.plugin(), () -> {
            Entity seat = seats[place];
            if (!p.getUniqueId().equals(taken.get(place))) {
                return; // he is off to another one
            }
            if (!p.isOnline() || p.isInsideVehicle() || !in(p) || seat != null && !seat.isEmpty()) {
                taken.remove(place);
            } else if (seat != null && seat.isValid() && p.getLocation().distanceSquared(seat.getLocation()) < 36 && seat.addPassenger(p) || tries <= 0) {
                taken.remove(place);
                Bukkit.getScheduler().runTaskLater(club.plugin(), () -> p.sendActionBar(Text.of(words)), 2); // over the game's own word of how to get up
            } else {
                later(p, place, words, tries - 1);
            }
        }, 2);
    }

    /** All the chunks of its box are loaded, each kept as soon as it is there. */
    private void load() {
        World w = world();
        Box b = box();
        lingers = LINGERS;
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++) {
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                int x = cx;
                int z = cz;
                if (chunks.add(key(x, z))) {
                    w.getChunkAtAsync(x, z).thenAccept(c -> {
                        if (chunks.contains(key(x, z)) && club.plugin().isEnabled()) {
                            w.addPluginChunkTicket(x, z, club.plugin());
                        }
                    });
                }
            }
        }
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private boolean loaded(World w) {
        for (long k : chunks) {
            if (!w.isChunkLoaded((int) (k >> 32), (int) k)) {
                return false;
            }
        }
        return !chunks.isEmpty();
    }

    private void unload() {
        World w = world();
        for (long k : chunks) {
            if (w != null) {
                w.removePluginChunkTicket((int) (k >> 32), (int) k, club.plugin());
            }
        }
        chunks.clear();
    }

    /** Whoever waits for the place is taken there when it is, or stays. */
    private void trips(World w) {
        for (Iterator<Map.Entry<UUID, Trip>> it = trips.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Trip> e = it.next();
            Player p = Bukkit.getPlayer(e.getKey());
            Trip t = e.getValue();
            if (p == null || !ParlorFootball.may(p) || !football.remote().inParlor(p)) {
                it.remove();
            } else if (t.ready && loaded(w)) {
                it.remove();
                arrive(p, w);
            } else if (loaded(w)) {
                t.ready = true; // what stands there is put up in this tick, and he comes in the next
            } else if (++t.waited > PATIENCE) {
                it.remove();
                p.sendActionBar(Text.of("&7The stadium isn't ready just now. Click the ball again in a moment."));
            }
        }
    }

    private void arrive(Player p, World w) {
        Entity vehicle = p.getVehicle();
        from.put(p.getUniqueId(), new From(vehicle != null && ClubCushions.ours(vehicle), at(p, vehicle)));
        p.leaveVehicle();
        fresh.put(p.getUniqueId(), 3);
        StadiumPlan.Stand there = best(p);
        light(p);
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, DARK + 20, 0, false, false, false));
        dark.put(p.getUniqueId(), DARK);
        // a server sends what is near first, and behind a goal the other end is far: so he waits for it in the middle (dark)
        boolean far = there == StadiumPlan.Stand.LEFT || there == StadiumPlan.Stand.RIGHT;
        int seat = far ? -1 : take(p, there);
        if (far) {
            club.moveTo(p, StadiumPlan.stand(box(), StadiumPlan.Stand.LOW), there.pitch);
        }
        if (!in(p)) { // somebody did not let him
            from.remove(p.getUniqueId());
            taken.values().remove(p.getUniqueId());
            own(p);
            return;
        }
        List<Player> here = new ArrayList<>(inside);
        here.add(p);
        inside = here; // from this very tick on: else all of it would be taken down behind the last trip, his seat too
        club.parlorGuard().entered(p); // no name tag, no dot on anybody's bar, not even for a second
        if (!far) {
            sits(p, seat, WELCOME);
        }
        if (football.knobs().on() && tv.on()) {
            p.playSound(p.getLocation().add((far ? StadiumPlan.Stand.LOW : there).ahead().multiply(4)).add(0, 1, 0), Speaker.NAME + Noise.What.CLAP.name, SoundCategory.RECORDS, football.knobs().volume() / 100f * 0.8f, 1f);
        }
    }

    private static final String WELCOME = "&aEnjoy the game!";

    /** As soon as all of the building was sent to him he sits where he sat last; a moment later the light goes on. */
    private void dark() {
        for (Player p : inside) {
            Integer n = dark.get(p.getUniqueId());
            if (n == null) {
                continue;
            }
            if (n <= 0) {
                dark.remove(p.getUniqueId());
                p.removePotionEffect(PotionEffectType.BLINDNESS);
                continue;
            }
            boolean now = n > BUILDS && n < DARK - 5 && sent(p);
            dark.put(p.getUniqueId(), now ? BUILDS : n - 1);
            if (!now && n != BUILDS + 1) {
                continue;
            }
            StadiumPlan.Stand s = best(p);
            if (!p.isInsideVehicle() && !taken.containsValue(p.getUniqueId()) && free(s) >= 0) {
                sits(p, take(p, s), WELCOME);
            }
        }
    }

    private boolean sent(Player p) {
        for (long k : chunks) {
            if (!p.isChunkSent(org.bukkit.Chunk.getChunkKey((int) (k >> 32), (int) k))) {
                return false;
            }
        }
        return true;
    }

    // ---- one seat and another ----------------------------------------------------------------------------------------------

    /** Where he sat last, whenever that was. */
    private static StadiumPlan.Stand likes(Player p) {
        return StadiumPlan.Stand.of(p.getPersistentDataContainer().get(Keys.STADIUM_SEAT, PersistentDataType.STRING));
    }

    /** The box he likes best, or the next one that has a seat for him. */
    private StadiumPlan.Stand best(Player p) {
        StadiumPlan.Stand likes = likes(p);
        StadiumPlan.Stand s = likes;
        while (free(s) < 0 && s.next() != likes) {
            s = s.next();
        }
        return free(s) < 0 ? likes : s;
    }

    /** Which box he is in now; midfield when he is in none. */
    private StadiumPlan.Stand where(Player p) {
        StadiumPlan.Stand s = StadiumPlan.where(box(), p.getX(), p.getY(), p.getZ());
        return s == null ? StadiumPlan.Stand.LOW : s;
    }

    /** The first free seat of that box, two beside each other first, or -1. */
    private int free(StadiumPlan.Stand s) {
        List<StadiumPlan.Seat> places = StadiumPlan.seats(box());
        for (int i = 0; i < seats.length; i++) {
            if (places.get(i).stand() == s && seats[i] != null && seats[i].isValid() && seats[i].isEmpty() && !taken.containsKey(i)) {
                return i;
            }
        }
        return -1;
    }

    /** To a seat there, or into its box when none is free; from now on it is his. @return the seat or -1 */
    private int take(Player p, StadiumPlan.Stand s) {
        int seat = free(s);
        ClubhouseSite.Spot to = StadiumPlan.stand(box(), s);
        if (seat >= 0) {
            taken.values().remove(p.getUniqueId());
            taken.put(seat, p.getUniqueId());
            StadiumPlan.Seat at = StadiumPlan.seats(box()).get(seat);
            to = new ClubhouseSite.Spot(at.x(), at.y() + 0.2, at.z(), at.yaw());
        }
        club.moveTo(p, to, s.pitch);
        return seat;
    }

    private void sits(Player p, int seat, String words) {
        if (seat >= 0) {
            later(p, seat, words, 15);
        } else {
            p.sendActionBar(Text.of(words));
        }
    }

    /** The cushion in his hand: to the next place that has a seat for him. What he hears goes on. */
    void another(Player p) {
        if (!in(p) || !ParlorGuard.may(p) || dress == null || dark.containsKey(p.getUniqueId()) || ticks - changed.getOrDefault(p.getUniqueId(), -CHANGES) < CHANGES) {
            return;
        }
        StadiumPlan.Stand was = where(p);
        StadiumPlan.Stand s = was.next();
        while (s != was && free(s) < 0) {
            s = s.next();
        }
        if (s == was) {
            p.sendActionBar(Text.of("&7Every other seat is taken just now."));
            return;
        }
        changed.put(p.getUniqueId(), ticks);
        p.leaveVehicle();
        int seat = take(p, s);
        if (where(p) != s) { // somebody did not let him
            taken.values().remove(p.getUniqueId());
            return;
        }
        sits(p, seat, s.words);
        p.getPersistentDataContainer().set(Keys.STADIUM_SEAT, PersistentDataType.STRING, s.name().toLowerCase(java.util.Locale.ROOT));
        p.playSound(p, org.bukkit.Sound.BLOCK_WOOL_PLACE, SoundCategory.PLAYERS, 0.6f, 1.1f);
    }

    /** Where the stool and the cushion lie in his bar: the first two slots that are free. {@code remote}: where that lies, or -1. */
    static List<Integer> slots(int remote, boolean call, boolean trip) {
        List<Integer> free = new ArrayList<>(List.of(4, 3, 5, 2, 1)); // the last two only when all the others are in use
        if (call) {
            free.remove((Integer) 4);
        }
        if (trip) {
            free.removeAll(List.of(3, 5));
        }
        free.remove((Integer) remote);
        return free;
    }

    // ---- every tick --------------------------------------------------------------------------------------------------------

    /** Every tick, before the television's. Whatever goes wrong here takes only the stadium down. */
    void tick(ClubhouseRoom house) {
        if (rests > 0) {
            rests--;
            return;
        }
        try {
            turn(house);
        } catch (RuntimeException | LinkageError e) {
            rests = RESTS;
            if (!trouble.equals(String.valueOf(e))) { // the same is told once
                trouble = String.valueOf(e);
                club.log().log(Level.WARNING, "Football: something went wrong in the stadium; it is tried again every minute", e);
            }
            close();
        }
    }

    private void turn(ClubhouseRoom house) {
        World w = ready() ? world() : null;
        if (w == null) {
            if (!inside.isEmpty() || dress != null || !chunks.isEmpty()) {
                close();
            }
            ball.remove();
            return;
        }
        ticks++;
        List<Player> here = new ArrayList<>();
        Box b = box();
        for (Player p : w.getPlayers()) {
            if (b.contains(p.getX(), p.getY(), p.getZ())) {
                here.add(p);
            }
        }
        for (Player p : inside) {
            if (!here.contains(p)) {
                own(p);
            }
        }
        inside = here;
        fresh.replaceAll((id, n) -> n - 1);
        fresh.values().removeIf(n -> n <= 0);
        picked();
        trips(w);
        if (ticks % 10 == 0) {
            ball.show(w, house, football.allowed(w));
        }
        ball.turn(ticks);
        if (inside.isEmpty() && trips.isEmpty()) {
            if (dress != null) {
                strike();
            }
            if (!chunks.isEmpty() && --lingers <= 0) {
                unload();
            }
            return;
        }
        lingers = LINGERS;
        load();
        if (!loaded(w)) {
            return;
        }
        set(w);
        dress.viewers(may(), this::where);
        for (Player p : inside) {
            light(p);
        }
        dark();
        falls();
        home();
    }

    /** Those in it who may be: whoever may not is put out by {@link ParlorGuard} within a second, and sees nothing till then. */
    private List<Player> may() {
        return inside.stream().filter(p -> p.isOnline() && ParlorGuard.may(p)).toList();
    }

    /** He clicked on the ball, and now a game is on. */
    private void picked() {
        for (Iterator<Map.Entry<UUID, Integer>> it = picking.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            Player p = Bukkit.getPlayer(e.getKey());
            e.setValue(e.getValue() - 1);
            if (p == null || e.getValue() <= 0 || !football.remote().inParlor(p)) {
                it.remove();
            } else if (tv.running()) {
                it.remove();
                Bukkit.getScheduler().runTask(club.plugin(), () -> go(p));
            }
        }
    }

    /** The seats, the door and the dress, if they are not there. */
    private void set(World w) {
        if (dress == null || !dress.alive()) {
            if (dress != null) {
                dress.remove();
            }
            unplay();
            dress = new StadiumDress(club.plugin(), e -> WorldEntities.tag(e, club, null), w, box());
            dress.raise();
        }
        EntityType type = Cushions.type();
        List<StadiumPlan.Seat> places = StadiumPlan.seats(box());
        for (int i = 0; i < seats.length && type != null; i++) {
            if (seats[i] == null || !seats[i].isValid()) {
                StadiumPlan.Seat s = places.get(i);
                int n = 1000 + i;
                seats[i] = Cushions.spawn(w, new Location(w, s.x(), s.y(), s.z(), s.yaw(), 0f), type, Cushions.dye("BLUE"),
                        c -> c.getPersistentDataContainer().set(Keys.CLUB_SEAT, PersistentDataType.INTEGER, n));
            }
        }
        for (StadiumPlan.Stand s : StadiumPlan.Stand.values()) {
            if (doors[s.ordinal()] != null && doors[s.ordinal()].isValid()) {
                continue;
            }
            ClubhouseSite.Spot foot = StadiumPlan.door(box(), s);
            double in = Math.toRadians(foot.yaw()); // half a step out of the wall, to whoever stands before it
            Location at = new Location(w, foot.x() + 0.45 * Math.sin(in), foot.y(), foot.z() - 0.45 * Math.cos(in));
            doors[s.ordinal()] = w.spawn(at, Interaction.class, e -> {
                e.setVisibleByDefault(true);
                WorldEntities.tag(e, club, null);
                e.setPersistent(false);
                e.setInteractionWidth(2f);
                e.setInteractionHeight(2f);
                e.setResponsive(true);
                e.getPersistentDataContainer().set(Keys.CLUB_TAP, PersistentDataType.STRING, TAP_BACK);
            });
        }
    }

    /** Its light and weather, for him alone. */
    private void light(Player p) {
        Sky sky = tv.on() && tv.sky() != null ? tv.sky() : Sky.DAY;
        if (lit.put(p.getUniqueId(), sky) == sky) {
            return;
        }
        p.setPlayerTime(switch (sky) {
            case SUNSET -> 12_500;
            case NIGHT -> 18_000;
            default -> 6_000;
        }, false);
        p.setPlayerWeather(sky == Sky.RAIN ? WeatherType.DOWNFALL : WeatherType.CLEAR); // rain would fall among the flakes
        if (p.getViewDistance() < SEES) {
            p.setViewDistance(SEES);
        }
    }

    /** His own light and weather again. */
    private void own(Player p) {
        if (lit.remove(p.getUniqueId()) != null) {
            p.removePotionEffect(PotionEffectType.BLINDNESS);
            p.resetPlayerTime();
            p.resetPlayerWeather();
            p.setViewDistance(p.getWorld().getViewDistance());
        }
        fresh.remove(p.getUniqueId());
        dark.remove(p.getUniqueId());
    }

    /** Flakes before each one's eyes; and drops where no rain falls by itself. */
    private void falls() {
        if (ticks % 2 != 0) {
            return;
        }
        for (Player p : inside) {
            Sky sky = lit.get(p.getUniqueId());
            boolean dry = Biome.THE_VOID.equals(p.getWorld().getBiome(p.getLocation()));
            if (sky != Sky.SNOW && !(sky == Sky.RAIN && dry)) {
                continue;
            }
            Vector ahead = p.getLocation().getDirection().setY(0);
            Location at = p.getEyeLocation().add(ahead.lengthSquared() < 0.01 ? new Vector() : ahead.normalize().multiply(7)).add(0, 4, 0);
            if (sky == Sky.SNOW) {
                p.spawnParticle(Particle.SNOWFLAKE, at, 40, 7, 3.5, 7, 0.02);
            } else {
                p.spawnParticle(Particle.FALLING_WATER, at, 40, 7, 2, 7, 0);
            }
        }
    }

    /** With nothing on he is taken back after a while. */
    private void home() {
        idle = tv.on() || inside.isEmpty() ? 0 : idle + 1;
        if (idle > NOTHING_ON) {
            idle = 0;
            for (Player p : List.copyOf(inside)) {
                p.sendMessage(Text.of("&7The game is over, and everybody has gone home. Back to the bar!"));
                back(p);
            }
        }
    }

    // ---- the game ----------------------------------------------------------------------------------------------------------

    @Override
    public Collection<? extends Player> watching() {
        return dress == null ? List.of() : may().stream().filter(p -> !fresh.containsKey(p.getUniqueId())).toList();
    }

    @Override
    public boolean elsewhere() {
        return true;
    }

    /** Does he hear the game out here, and not from the big screen? */
    boolean inside(Player p) {
        return inside.contains(p);
    }

    @Override
    public void draw(Picture picture, int glide) {
        if (dress == null) {
            return;
        }
        picture.tableau(now);
        World w = world();
        String both = now.away.id() + " " + now.home.id();
        boolean anew = field == null || !field.alive() || board == null || !board.alive() || !both.equals(playing);
        if (anew) {
            unplay();
            playing = both;
            field = new FieldStage(club.plugin(), e -> WorldEntities.tag(e, club, null), this::pack, w, StadiumPlan.field(box()), Stage3d.Men.PARTS);
            field.raise(now);
            board = TvStage.board(club.plugin(), e -> WorldEntities.tag(e, club, null), this::pack, wall(w));
            board.raise(picture);
            dress.game(now);
        }
        Collection<? extends Player> eyes = may();
        field.viewers(eyes);
        board.viewers(eyes);
        field.draw(now, anew ? 0 : glide);
        board.draw(picture, anew ? 0 : glide);
        dress.draw(now, now.empty && tv.live() != null && tv.live().ended());
        sparks(w, eyes);
    }

    private boolean cheered;
    /** So many moments more the sky sparkles, in the hosts' colours: they have scored. */
    private int sparks;

    private void sparks(World w, Collection<? extends Player> eyes) {
        sparks = now.homeCheers && !cheered ? 40 : Math.max(0, sparks - 1);
        cheered = now.homeCheers;
        if (sparks == 0 || sparks % 4 != 0) {
            return;
        }
        int n = sparks / 4;
        Location at = new Location(w, box().minX() + 24 + n * 53 % 128, box().minY() + 27 + n * 7 % 12, box().minZ() + 4 + n * 5 % 12);
        Color colour = Color.fromRGB(n % 2 == 0 ? now.homeKit.shirt() : now.homeKit.second());
        for (Player p : eyes) {
            p.spawnParticle(Particle.FIREWORK, at, 24, 0.3, 0.3, 0.3, 0.22, null, true);
            p.spawnParticle(Particle.DUST, at, 50, 2.6, 2.6, 2.6, 0, new Particle.DustOptions(colour, 4f), true);
        }
    }

    private TvStage.Wall wall(World w) {
        return new TvStage.Wall(w, box().minX() + StadiumPlan.FIELD[0], box().minY() + StadiumPlan.BOARD_FOOT + StadiumPlan.BOARD_HIGH / 2, box().minZ() + StadiumPlan.BOARD_Z, 0f,
                StadiumPlan.BOARD_WIDE, StadiumPlan.BOARD_HIGH);
    }

    /** Nothing is on, or nobody is there: an empty field under lights, or nothing at all. */
    @Override
    public void down() {
        unplay();
        if (dress != null && dress.up()) {
            dress.nobody();
        }
    }

    private void unplay() {
        if (field != null) {
            field.remove();
            field = null;
        }
        if (board != null) {
            board.remove();
            board = null;
        }
        playing = "";
    }

    /** All of it is taken away but the blocks. */
    private void strike() {
        unplay();
        if (dress != null) {
            dress.remove();
            dress = null;
        }
        for (int i = 0; i < seats.length; i++) {
            if (seats[i] != null) {
                seats[i].eject();
                seats[i].remove();
                seats[i] = null;
            }
        }
        for (int i = 0; i < doors.length; i++) {
            if (doors[i] != null) {
                doors[i].remove();
                doors[i] = null;
            }
        }
    }

    /** He is no visitor any more, however he went. */
    void gone(UUID id, Player p) {
        from.remove(id);
        trips.remove(id);
        picking.remove(id);
        fresh.remove(id);
        dark.remove(id);
        changed.remove(id);
        taken.values().remove(id);
        if (p != null) {
            own(p);
        }
        lit.remove(id);
    }

    /** The room closes, the plugin stops, or something went wrong: all of it is taken down, and whoever is in it has his own light again. */
    void close() {
        for (Player p : inside) {
            own(p);
        }
        inside = List.of();
        trips.clear();
        picking.clear();
        from.clear();
        taken.clear();
        strike();
        ball.remove();
        unload();
    }

    // ---- what the others ask -----------------------------------------------------------------------------------------------

    private boolean pack(Player p) {
        PackModels models = club.plugin().packModels();
        return models == null || !models.active() || models.drawsFor(p);
    }

    /** The little stool in his bar. */
    ItemStack item(Player p) {
        ItemStack it = KitItems.item(club, ACTION, Material.OAK_STAIRS, "&6&lBack to the bar", "&7Click anywhere.");
        if (pack(p)) {
            it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL,
                    net.kyori.adventure.key.Key.key(com.dierks.homecraft.pack.DressArt.modelId(StadiumArt.STOOL)));
        }
        return it;
    }

    /** The cushion beside it. */
    ItemStack cushion(Player p) {
        ItemStack it = KitItems.item(club, ANOTHER, Material.BLUE_CARPET, "&b&lAnother seat", "&7Click: midfield, high up,", "&7left goal, right goal.");
        if (pack(p)) {
            it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL,
                    net.kyori.adventure.key.Key.key(com.dierks.homecraft.pack.DressArt.modelId(StadiumArt.CUSHION)));
        }
        return it;
    }

    String statusLine() {
        StadiumRoom r = room();
        return !club.settings().stadium() ? "the stadium: switched off (games.clubhouse.parlor.stadium)"
                : r == null ? "the stadium: none" : r.statusLine() + (r.open() ? ", " + inside.size() + " in it, "
                + (dress == null ? 0 : dress.entities() + (field == null ? 0 : field.entities())) + " things" : "") + (trouble.isEmpty() ? "" : "; last trouble: " + trouble);
    }
}
