package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.chance.sportsbook.Sportsbook;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.util.Keys;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * The Clubhouse's side rooms in the world (0.41.0, the owner: rooms Lilah, four, can use on her own with a controller).
 * Everything here is a picture, a sound or sparkles; text is only ever an extra for the adults.
 *
 * <ul>
 *   <li><b>The Arcade Room's cabinets</b>: one per game of the kid set ({@link KidSet}), each an Interaction entity
 *       (so a left click and a right click both register, on a controller too) and the game's cabinet model. A tap
 *       goes through {@code /hcm play}'s own entry point and gate ({@link GamesService#openKid}): Classic at once,
 *       never today's scored try. The tap chimes and sparkles; a win or a new best ({@link GamesService.Cheer}) plays
 *       a fanfare and a burst at that cabinet.</li>
 *   <li><b>The Trophy Room's cups</b> ({@link TrophyShelf}): a gold, silver or bronze cup on each pedestal with its
 *       holder's head beside it and a small label for the adults. A cup that changes hands bursts with a fanfare
 *       ("getting a trophy"). Walking in, your own cups shimmer for a few seconds, for your eyes only.</li>
 *   <li><b>The door signs</b>: the Arcade Room's joystick and the Trophy Room's cup over their archways.</li>
 * </ul>
 *
 * <p><b>Models or stand-ins, per player.</b> Every model is an item display carrying {@code item_model hcm:<name>}
 * ({@link ClubModels}); each has a vanilla stand-in (a jukebox-and-note-block cabinet with the game's Games-screen icon
 * floating over it, an ingot for a cup, a lever or a totem for a sign). Both are hidden by default; a player who has
 * loaded the pack (CraftBridge is running and took HCM's source, and their last pack status is "loaded") is shown the
 * models, anyone else the stand-ins, so nobody ever sees the missing-texture cube. Checked once a second.
 *
 * <p>Every entity is a game entity ({@link WorldEntities#tag}): never saved, swept at every start, made again only
 * where it changed (its place, its game, its cup or its holder), and only in a loaded chunk.
 */
final class SideRooms {

    /** How high over a cabinet's floor its stand-in icon floats, and its label. */
    static final double ICON_UP = 2.9;
    static final double LABEL_UP = 2.2;
    /**
     * A holder's head (0.41.1): drawn {@value #HEAD_SCALE} times, and how far over its pedestal's top the display stands.
     * With the {@code NONE} transform a player head's model (half a block cube) sits wholly <i>under</i> the display's
     * point, so 0.41.0's 0.3 left it half inside the block ("the heads are half in the block").
     */
    static final float HEAD_SCALE = 1.0f;

    /** How far over its block's top a head's display stands so the head rests on the top, drawn at {@code scale}. */
    static double headUp(float scale) {
        return 0.5 * scale;
    }

    /** A trophy's label over its pedestal top, and how long a walker's shimmer lasts (seconds). */
    static final double CUP_LABEL_UP = 1.3;
    static final int SHIMMER_SECONDS = 8;
    /** Two taps of one cabinet closer than this are one (a right click sends two packets; a left one may too). */
    static final long TAP_MS = 700;
    /** A cheer is played at the cabinet the player tapped, if they are this near it. */
    static final double CHEER_REACH = 16;

    private final Clubhouse club;
    /** What is up now, by slot ("cab:snake", "door:arcade", "cup:4"). */
    private final Map<String, Shown> shown = new HashMap<>();
    /** Each player's view as last set: models or stand-ins, for this player object, at this generation. */
    private final Map<UUID, Applied> applied = new HashMap<>();
    private long generation;
    private final Map<UUID, Long> tapAt = new HashMap<>();
    private final Map<UUID, Tapped> tapped = new HashMap<>();
    private final Map<UUID, Long> cheerAt = new HashMap<>();
    /** Who was in the Trophy Room at the last second, and how many seconds of shimmer each has left. */
    private final Set<UUID> inTrophy = new HashSet<>();
    private final Map<UUID, Integer> shimmer = new HashMap<>();
    private List<TrophyShelf.Cup> cups = List.of();
    private List<ClubhousePlanner.Pedestal> pedestals = List.of();
    private final Set<String> warned = new HashSet<>();
    /** 0.56.0: each wall board's live text (the Sports Board's lines), and what it last said. */
    private final Map<String, UUID> boardText = new HashMap<>();
    private final Map<String, String> boardSaid = new HashMap<>();

    /** One slot's entities: what it shows, and which are the model's, the stand-in's or everyone's. */
    private record Shown(String sig, List<UUID> all, List<UUID> models, List<UUID> plain) {
    }

    private record Applied(Object player, boolean models, long generation) {
    }

    private record Tapped(String game, Location at, long when) {
    }

    SideRooms(Clubhouse club) {
        this.club = club;
    }

    // ---- once a second -------------------------------------------------------------------------------

    /** Once a second while the room is open: draw what changed, set each player's view, shimmer. */
    void second(ClubhouseRoom room, long now) {
        World w = room == null ? null : Bukkit.getWorld(room.world());
        if (w == null) {
            remove();
            return;
        }
        ClubhouseSettings s = club.settings();
        Set<String> keep = new HashSet<>();
        if (s.arcadeRoom()) {
            List<String> games = kidSet(room.hand() ? room.handCabinetGames() : s.arcadeGames());
            List<ClubhouseRoom.Cabinet> cabs;
            ClubhousePlanner.Place3 lava = null; // The Floor Is Lava's cabinet
            if (room.hand()) {
                cabs = room.cabinetPlaces(games);
                lava = lavaPlace(room);
            } else {
                // plan 11: the listed games, The Floor Is Lava's cabinet, then every other open cabinet game, once each
                cabs = room.cabinetPlaces(KidSet.fill(games, moreKidGames(), lavaOn() ? LAVA_GAME : null,
                        room.generatedCabinetPlaces().size()));
            }
            for (int n = 0; n < cabs.size(); n++) {
                ClubhouseRoom.Cabinet c = cabs.get(n);
                if (c.game().equals(LAVA_GAME)) {
                    lava = c.at();
                    continue;
                }
                if (c.at().equals(lava)) {
                    continue; // an owner-built room's cabinet where its lava cabinet stands
                }
                String key = "cab:" + n;
                keep.add(key);
                put(w, key, c.game() + "@" + c.at(), c.at(), () -> cabinet(w, c.game(), c.at(), null));
            }
            ClubhousePlanner.Place3 lavaAtNow = lava;
            if (lava != null) {
                keep.add(LAVA_KEY);
                put(w, LAVA_KEY, LAVA_GAME + "@" + lava, lava, () -> cabinet(w, LAVA_GAME, lavaAtNow, LAVA_TAP));
            }
            lavaAt = lava;
        } else {
            lavaAt = null;
        }
        for (String which : ClubhouseRoom.DOORS) {
            boolean arcade = which.equals("arcade");
            ClubhousePlanner.Place3 at = (arcade ? s.arcadeRoom() : s.trophyRoom()) ? room.doorSign(which) : null;
            if (at != null) {
                String key = "door:" + which;
                keep.add(key);
                ClubModels.Model m = WaySigns.archway(room.hand() ? null : room.box(), arcade);
                put(w, key, m.name() + "@" + at, at, () -> door(w, m, at, room.hand() ? 1f
                            : ClubhousePlanner.doorScale(room.box())));
            }
        }
        for (WaySigns.Sign sign : room.waySigns()) { // plan 20: a picture at the bar, the mirror, the way to the cups
            if (sign.what().equals(WaySigns.DRESS) && !mirrorOn()) {
                continue; // never a picture of something that isn't there
            }
            String key = "door:" + sign.what();
            keep.add(key);
            put(w, key, sign.what() + "@" + sign.at(), sign.at(), () -> door(w, sign.model(), sign.at(), sign.size()));
        }
        List<TrophyShelf.Cup> nowCups = List.of();
        if (s.trophyRoom()) {
            pedestals = room.pedestals();
            nowCups = TrophyShelf.cups(club.fame(), pedestals.size());
            boolean photo = club.photoOnPodium(); // 0.42.0: the podium's cups and heads step down for "Photo time!"
            Set<Integer> filled = new HashSet<>();
            for (TrophyShelf.Cup c : nowCups) {
                if (photo && c.slot() < TrophyShelf.PODIUM) {
                    continue;
                }
                filled.add(c.slot());
                ClubhousePlanner.Pedestal p = pedestals.get(c.slot());
                String key = "cup:" + c.slot();
                keep.add(key);
                put(w, key, c + "@" + p, p.trophy(), () -> cup(w, c, p));
            }
            // 0.42.0: an empty record pedestal has a little glass case, "the next trophy goes here"; 0.69.0: an empty
            // step of the podium too (a week with two players left 3rd's bare), but not while people stand there
            for (int slot = photo ? TrophyShelf.PODIUM : 0; slot < pedestals.size(); slot++) {
                if (!filled.contains(slot)) {
                    ClubhousePlanner.Pedestal p = pedestals.get(slot);
                    String key = "case:" + slot;
                    keep.add(key);
                    ClubhousePlanner.Place3 at = cupMiddle(slot, p); // on the podium, the middle of its step
                    put(w, key, "case@" + at, at, () -> glassCase(w, at));
                }
            }
            for (int slot : TrophyShelf.won(cups, nowCups)) {
                ClubhousePlanner.Pedestal p = pedestals.get(slot);
                trophyBurst(w, loc(w, p.trophy(), 0.6));
            }
        } else {
            pedestals = List.of();
        }
        cups = nowCups;
        upstairs(room, w, s, keep);
        for (String key : new ArrayList<>(shown.keySet())) {
            if (!keep.contains(key)) {
                take(shown.remove(key));
            }
        }
        views(w);
        shimmer(room, w);
        arcadeSounds(room, w);
        arcadeGuests(room, w);
        secretVisitors(room, w);
        parlorGuests(room, w);
        gates(w);
    }

    // ---- The Floor Is Lava's cabinet ------------------------------------------------------------------

    /** The game the Arcade Room's lava cabinet starts, its slot's key and what its tap target carries. */
    static final String LAVA_GAME = "floor_is_lava";
    static final String LAVA_KEY = "lava";
    static final String LAVA_TAP = "lava";
    /** How far in front of its cabinet a player back from the playroom stands. */
    static final double LAVA_BACK = 1.5;
    /** Where the lava cabinet stands now, or {@code null} for none. */
    private ClubhousePlanner.Place3 lavaAt;

    /**
     * Which of the generated Arcade Room's cabinet places The Floor Is Lava's cabinet takes: the one right after the
     * listed games ({@link KidSet#fill}; before plan 11 the first one that only repeated a game), so it stays where
     * 0.45.0 put it. -1 when every place has a listed game of its own.
     *
     * @param games  how many games the kid set has
     * @param places the room's cabinet places
     */
    static int lavaIndex(int games, int places) {
        return places > 0 && games >= 0 && games < places ? games : -1;
    }

    /** Whether The Floor Is Lava is there and open (its cabinet stands only then). */
    private boolean lavaOn() {
        Game g = club.games().game(LAVA_GAME);
        return g != null && club.games().enabled(g);
    }

    /**
     * Plan 11: the cabinet games that fill the generated room's places after the listed ones and the lava cabinet:
     * every arcade cabinet game this server has open, in {@link KidSet#CABINET_GAMES}' order.
     */
    private List<String> moreKidGames() {
        List<String> out = new ArrayList<>();
        for (String id : KidSet.CABINET_GAMES) {
            Game g = club.games().game(id);
            if (g != null && g.kind() == GameKind.CABINET && club.games().enabled(g)) {
                out.add(id);
            }
        }
        for (String id : KidSet.KID_SCREENS) { // 0.57.0: Picture Bingo takes a spare place too (every kid game a cabinet)
            Game g = club.games().game(id);
            if (g != null && club.games().enabled(g)) {
                out.add(id);
            }
        }
        return out;
    }

    /**
     * Where an owner-built room's lava cabinet stands: where the owner put it ({@code /hcm games clubhouse cabinet
     * floor_is_lava}). {@code null} while The Floor Is Lava is off, or there is no place for it. (The generated room's
     * is one of its places: {@link KidSet#fill}.)
     */
    private ClubhousePlanner.Place3 lavaPlace(ClubhouseRoom room) {
        if (!lavaOn()) {
            return null;
        }
        List<ClubhouseRoom.Cabinet> places = room.cabinetPlaces(List.of(LAVA_GAME));
        return places.isEmpty() ? null : places.get(0).at();
    }

    /**
     * Where a player back from the playroom stands: {@value #LAVA_BACK} blocks in front of the lava cabinet, facing
     * it; {@code null} while there is none.
     */
    ClubhouseSite.Spot lavaSpot() {
        ClubhousePlanner.Place3 at = lavaAt;
        if (at == null) {
            return null;
        }
        double rad = Math.toRadians(at.yaw());
        return new ClubhouseSite.Spot(at.x() - Math.sin(rad) * LAVA_BACK, at.y(), at.z() + Math.cos(rad) * LAVA_BACK,
                WallBoards.snap(at.yaw() + 180f));
    }

    // ---- 0.43.0: ways in only their own players see ------------------------------------------------------

    /**
     * Entities seen only by players with every one of some permissions (the secret room's door, the Game Parlor's
     * star): the permissions, joined by {@code +}.
     */
    private final Map<UUID, String> gatedBy = new HashMap<>();
    /** Each player's gated entities shown to them now. */
    private final Map<UUID, Set<UUID>> gateShown = new HashMap<>();

    /** A way in nobody sees but the players with {@code permissions}, all of them ({@link #gates}). */
    private void gated(Entity e, String permissions) {
        WorldEntities.tag(e, club, null);
        e.setVisibleByDefault(false);
        gatedBy.put(e.getUniqueId(), permissions);
    }

    /** Whether {@code has} grants every permission of {@code permissions} ("a+b"). */
    static boolean allOf(String permissions, java.util.function.Predicate<String> has) {
        for (String one : permissions.split("\\+")) {
            if (!one.isBlank() && !has.test(one)) {
                return false;
            }
        }
        return true;
    }

    /** Show each gated way in to the players allowed it, and hide it from the rest (a permission can change). */
    private void gates(World w) {
        gatedBy.keySet().removeIf(id -> Bukkit.getEntity(id) == null);
        for (Player p : w.getPlayers()) {
            Set<UUID> mine = gateShown.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
            mine.retainAll(gatedBy.keySet());
            for (Map.Entry<UUID, String> g : gatedBy.entrySet()) {
                boolean may = allOf(g.getValue(), p::hasPermission);
                if (may && mine.add(g.getKey())) {
                    show(p, g.getKey(), true);
                } else if (!may && mine.remove(g.getKey())) {
                    show(p, g.getKey(), false);
                }
            }
        }
    }

    // ---- 0.43.0: upstairs ------------------------------------------------------------------------------

    /** The secret room's star and door, the Game Parlor's doors and machines. */
    private void upstairs(ClubhouseRoom room, World w, ClubhouseSettings s, Set<String> keep) {
        if (s.secretRoom()) {
            ClubhousePlanner.Place3 in = room.secretDoor(); // 0.45.0: the dark door is the secret room's
            if (in != null) {
                keep.add("sdoor");
                // plan 17: in the grown wing a tiny door at the back of the Mini World's cave (half size: a door to
                // whoever is small there)
                boolean tiny = room.miniWorld() != null && room.miniWorld().contains(in.x() + 0.5, in.y(), in.z() + 0.5);
                put(w, "sdoor", "sdoor@" + in + (tiny ? "#tiny" : ""), in,
                        () -> tiny ? tinyDoor(w, in, "secret:in", SECRET_PERMISSION)
                                : door(w, in, "secret:in", SECRET_PERMISSION));
            }
            ClubhousePlanner.Place3 out = room.secretExit();
            if (out != null) {
                keep.add("sexit");
                put(w, "sexit", "sexit@" + out, out, () -> door(w, out, "secret:out", null));
            }
        }
        if (s.parlor()) {
            ClubhousePlanner.Place3 in = room.parlorStar(); // 0.52.1: a secret book is the Parlor's way in
            if (in != null) {
                keep.add("pstar");
                put(w, "pstar", "pbook@" + in, in, () -> secretBook(w, in, "parlor:in", PARLOR_WAY_IN));
            }
            ClubhousePlanner.Place3 out = room.parlorExit();
            if (out != null) {
                keep.add("pexit");
                put(w, "pexit", "pexit@" + out, out, () -> door(w, out, "parlor:out", null));
            }
            List<ClubhouseRoom.Cabinet> machines = room.parlorMachines();
            for (int n = 0; n < machines.size(); n++) {
                ClubhouseRoom.Cabinet m = machines.get(n);
                Game g = club.games().game(m.game());
                if (g == null) {
                    continue; // a game not built on this server
                }
                boolean board = ClubhousePlanner.PARLOR_BOARD_GAMES.contains(g.id());
                if ((ClubhousePlanner.PARLOR_ROW_GAMES.contains(g.id()) || board) && !club.games().enabled(g)) {
                    continue; // The back row's slot machines (and a wall board) stand only while their game is open
                }
                String key = "mach:" + n;
                keep.add(key);
                // A pot machine's label says what its pot holds, so the machine is drawn again when it changes
                String label = club.games().guard(g, g::machineLabel, g.name());
                String sig = m.game() + "@" + m.at() + (label.equals(g.name()) ? "" : "#" + label);
                // plan 13: a board game an owner-built room placed is drawn as a board, at the board's own size
                put(w, key, sig, m.at(), board ? () -> wallBoard(w, new ClubhousePlanner.Board(m.game(), m.at(),
                        ClubhousePlanner.BOARD_W, ClubhousePlanner.BOARD_H)) : () -> machine(w, m.game(), m.at()));
            }
            // plan 13: the generated Parlor's wall boards (the sportsbook's), each only while its game is there and open
            List<ClubhousePlanner.Board> boards = room.parlorBoards();
            for (int n = 0; n < boards.size(); n++) {
                ClubhousePlanner.Board bd = boards.get(n);
                Game g = club.games().game(bd.game());
                if (g == null || !club.games().enabled(g)) {
                    continue;
                }
                String key = "board:" + n;
                keep.add(key);
                String label = club.games().guard(g, g::machineLabel, g.name());
                String sig = bd + (label.equals(g.name()) ? "" : "#" + label);
                put(w, key, sig, bd.at(), () -> wallBoard(w, bd));
                if (g instanceof Sportsbook sb) { // 0.56.0: tonight's games on the board, kept up to date
                    // 0.57.1 (the owner: "The games should rotate through, they only show the first 4-5 games"): every
                    // game on the board, WALL_GAMES at a time, the next page every WALL_PAGE_SECONDS
                    List<String> every = club.games().guard(g, () -> sb.wallText(WALL_ALL), List.<String>of());
                    liveLines(bd.game(), bd.at(), wallPage(every, (int) (boardSeconds++ / WALL_PAGE_SECONDS), WALL_GAMES));
                }
            }
            ClubhousePlanner.Place3 booth = room.parlorTicket(); // 0.46.1: the Scratch Ticket is the Parlor's
            if (booth != null && club.ticketOpen()) {
                keep.add("pticket");
                put(w, "pticket", "ticket@" + booth, booth, () -> machine(w, ClubhousePlanner.TICKET, booth));
            }
        }
    }

    /**
     * 0.52.1: the secret book (the owner: "make it much harder to find"): nothing drawn at all, only a tap target that
     * fills the book's block (a hair bigger, so a click on the book's face is a click on it), for players with
     * {@code permissions}. Only a crouched tap opens the way ({@link #tappedUp}).
     */
    private Shown secretBook(World w, ClubhousePlanner.Place3 at, String tap, String permissions) {
        List<UUID> all = new ArrayList<>();
        Location centre = new Location(w, Math.floor(at.x()) + 0.5, Math.floor(at.y()) - 0.01, Math.floor(at.z()) + 0.5);
        Entity target = tapTarget(w, centre, 1.04f, 1.02f, tap);
        gated(target, permissions);
        all.add(target.getUniqueId());
        return new Shown(tap, all, List.of(), List.of());
    }

    /**
     * A door you tap (a dark-oak door against the wall, two high), to {@code tap}; with {@code permissions}, only the
     * players who have them all see it ({@code null}: everyone).
     */
    private Shown door(World w, ClubhousePlanner.Place3 at, String tap, String permissions) {
        List<UUID> all = new ArrayList<>();
        String facing = facing(at.yaw());
        double bx = doorX(at.x());
        double bz = Math.floor(at.z());
        for (int half = 0; half < 2; half++) {
            String data = "minecraft:dark_oak_door[facing=" + facing + ",half=" + (half == 0 ? "lower" : "upper")
                    + ",hinge=left,open=false,powered=false]";
            int h = half;
            all.add(w.spawn(new Location(w, bx, at.y() + h, bz), BlockDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setBlock(Bukkit.createBlockData(data));
                if (permissions != null) {
                    gated(e, permissions);
                }
            }).getUniqueId());
        }
        Entity target = tapTarget(w, new Location(w, bx + 0.5, at.y(), bz + 0.5), 1.0f, 2.0f, tap);
        if (permissions != null) {
            gated(target, permissions);
        }
        all.add(target.getUniqueId());
        return new Shown(tap, all, List.of(), List.of());
    }

    /**
     * The west side of a door at {@code x}: its block's; 0.69.0: a place right between two blocks (the trophy hall's
     * middle line) has the door's middle there.
     */
    static double doorX(double x) {
        return x == Math.rint(x) ? x - 0.5 : Math.floor(x);
    }

    /** 0.61.0: how big the Mini World's tiny secret door is (of a door). */
    static final float TINY_DOOR = 0.5f;

    /**
     * 0.61.0, the secret room's door in the Mini World's cave: a dark-oak door at half size against the cave's back
     * (its block's {@code facing} side away), with a tap target its own size. Its tap is the dark door's.
     */
    private Shown tinyDoor(World w, ClubhousePlanner.Place3 at, String tap, String permissions) {
        List<UUID> all = new ArrayList<>();
        String facing = facing(at.yaw());
        double bx = Math.floor(at.x());
        double bz = Math.floor(at.z());
        // a door's panel is on the side its facing is away from; along that side, the half-size door is centred
        boolean alongZ = facing.equals("east") || facing.equals("west");
        float off = (1 - TINY_DOOR) / 2;
        float px = facing.equals("west") ? 1 - TINY_DOOR : alongZ ? 0 : off;
        float pz = facing.equals("north") ? 1 - TINY_DOOR : alongZ ? off : 0;
        for (int half = 0; half < 2; half++) {
            String data = "minecraft:dark_oak_door[facing=" + facing + ",half=" + (half == 0 ? "lower" : "upper")
                    + ",hinge=left,open=false,powered=false]";
            float up = half * TINY_DOOR;
            all.add(w.spawn(new Location(w, bx, at.y(), bz), BlockDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setBlock(Bukkit.createBlockData(data));
                e.setTransformation(new Transformation(new Vector3f(px, up, pz), new Quaternionf(),
                        new Vector3f(TINY_DOOR, TINY_DOOR, TINY_DOOR), new Quaternionf()));
                if (permissions != null) {
                    gated(e, permissions);
                }
            }).getUniqueId());
        }
        Entity target = tapTarget(w, new Location(w, bx + 0.5, at.y(), bz + 0.5), 0.8f, 1.1f, tap);
        if (permissions != null) {
            gated(target, permissions);
        }
        all.add(target.getUniqueId());
        return new Shown(tap, all, List.of(), List.of());
    }

    /** A Game Parlor machine: its model or stand-in, its label, its tap target (the games of chance's own gate). */
    private Shown machine(World w, String gameId, ClubhousePlanner.Place3 at) {
        ClubModels.Model m = ClubModels.machineFor(gameId);
        List<UUID> models = new ArrayList<>();
        List<UUID> plain = new ArrayList<>();
        List<UUID> all = new ArrayList<>();
        boolean table = m != null && m.kind() == ClubModels.Kind.TROPHY;
        // 0.44.2: a table game's tap reaches from the floor up over its cards (the table itself, or the cards)
        all.add(tapTarget(w, loc(w, at, table ? -1.02 : 0), table ? 1.1f : 1.0f, table ? 1.9f : 2.0f,
                "machine:" + gameId).getUniqueId());
        if (m != null) {
            models.add(model(w, m, loc(w, at, m.up())).getUniqueId());
            plain.add(w.spawn(loc(w, at, table ? 0.35 : ICON_UP - 0.6), ItemDisplay.class, e -> {
                hidden(e);
                e.setItemStack(new ItemStack(m.fallback()));
                e.setBillboard(Display.Billboard.CENTER);
                e.setTransformation(faceOut(m.fallback(), table ? 0.6f : 1.0f));
                e.setBrightness(new Display.Brightness(15, 15));
            }).getUniqueId());
            if (!table) {
                double bx = Math.floor(at.x());
                double bz = Math.floor(at.z());
                plain.add(block(w, new Location(w, bx, at.y(), bz), Material.DARK_OAK_PLANKS).getUniqueId());
                plain.add(block(w, new Location(w, bx, at.y() + 1, bz), Material.WAXED_CUT_COPPER).getUniqueId());
            }
        }
        Game g = club.games().game(gameId);
        String name = g != null ? club.games().guard(g, g::machineLabel, g.name())
                : ClubhousePlanner.TICKET.equals(gameId) ? "Scratch Ticket" : gameId;
        all.add(label(w, loc(w, at, table ? 0.9 : LABEL_UP), "&a" + name, 0.5f)
                .getUniqueId());
        all.addAll(models);
        all.addAll(plain);
        return new Shown(gameId, all, models, plain);
    }

    /** Plan 13: how far over its floor a wall board's bottom edge is, its most height, and its thickness. */
    static final double BOARD_UP = 1.0;
    static final double BOARD_TOP = 2.95;
    static final double BOARD_THICK = 0.06;

    /**
     * Plan 13: a game's big board on a Parlor wall ({@link ClubhousePlanner.Board}; the sportsbook's), drawn from its
     * place and size alone. Its look is its model's ({@link ClubModels#machineFor}, for players who have the pack;
     * without one a plain dark board on the wall is the stand-in for everyone, and it is the stand-in for players
     * without the pack too). A row of tap targets over its face, one a block, each opens {@code machine:<game>} (the
     * games of chance's own gate), and its name hangs over it.
     */
    private Shown wallBoard(World w, ClubhousePlanner.Board bd) {
        String gameId = bd.game();
        ClubhousePlanner.Place3 at = bd.at();
        int width = bd.width();
        int height = bd.height();
        // 0.56.0: a wall board is the dark board, for everyone, with its live lines on it (a cabinet-sized model in
        // front of a seven-wide wall read as one machine standing in an empty space)
        ClubModels.Model m = null;
        List<UUID> models = new ArrayList<>();
        List<UUID> plain = new ArrayList<>();
        List<UUID> all = new ArrayList<>();
        double[] g = boardBox(at, width, height);
        for (int s = 0; s < width; s++) {
            double off = s - (width - 1) / 2.0;
            all.add(tapTarget(w, new Location(w, g[6] + g[8] * off, at.y(), g[7] + g[9] * off), 1.0f,
                    (float) (BOARD_UP + g[4] + 0.05), "machine:" + gameId).getUniqueId());
        }
        BlockDisplay dark = w.spawn(new Location(w, g[0], g[1], g[2]), BlockDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            if (m != null) {
                e.setVisibleByDefault(false); // the stand-in: shown to players without the pack (views)
            }
            e.setBlock(Material.BLACK_CONCRETE.createBlockData());
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f((float) g[3], (float) g[4], (float) g[5]), new Quaternionf()));
        });
        (m != null ? plain : all).add(dark.getUniqueId());
        if (m != null) {
            models.add(model(w, m, loc(w, at, m.up())).getUniqueId());
        }
        Game game = club.games().game(gameId);
        String name = game != null ? club.games().guard(game, game::machineLabel, game.name()) : gameId;
        if (bd.named()) {
            all.add(label(w, new Location(w, g[6] + g[10] * 0.15, at.y() + BOARD_UP + g[4] + 0.15,
                    g[7] + g[11] * 0.15), "&a" + name, 0.6f).getUniqueId());
        }
        if (game instanceof Sportsbook) {
            TextDisplay text = w.spawn(new Location(w, g[6] - g[10] * (0.5 - BOARD_THICK - 0.02), at.y() + BOARD_UP + 0.1,
                    g[7] - g[11] * (0.5 - BOARD_THICK - 0.02), WallBoards.snap(at.yaw()), 0f), TextDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setBillboard(Display.Billboard.FIXED); // flat on the board, facing into the room
                e.setTransformation(scale(BOARD_TEXT_SCALE));
                e.setLineWidth(BOARD_LINE_WIDTH);
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setBrightness(new Display.Brightness(15, 15));
                e.setAlignment(TextDisplay.TextAlignment.CENTER);
                e.text(Component.text("Loading tonight's games…", NamedTextColor.GRAY));
            });
            boardText.put(gameId, text.getUniqueId());
            boardSaid.remove(gameId);
            all.add(text.getUniqueId());
        }
        all.addAll(models);
        all.addAll(plain);
        return new Shown(gameId, all, models, plain);
    }

    /** 0.56.0: how many of tonight's games the Sports Board's wall shows, the text's size and its widest line. */
    static final int WALL_GAMES = 5;
    /** 0.57.1: the most games the wall pages through, and the seconds each page stays up. */
    static final int WALL_ALL = 60;
    static final int WALL_PAGE_SECONDS = 8;
    /** 0.57.1: seconds the Sports Board's wall has been drawn (its page turns with them). */
    private long boardSeconds;

    /**
     * 0.57.1: page {@code page} (round and round) of the wall's {@code lines} ({@link Sportsbook#wallText}: a heading,
     * then two lines a game), {@code per} games a page, the heading saying which page it is ("2/7") when there is more
     * than one. A board with no games (one line, "No games ...") is shown as it is (pure).
     */
    static List<String> wallPage(List<String> lines, int page, int per) {
        if (lines == null || lines.size() <= 1 + 2 * per) {
            return lines;
        }
        int games = (lines.size() - 1) / 2;
        int pages = (games + per - 1) / per;
        int p = Math.floorMod(page, pages);
        List<String> out = new ArrayList<>();
        out.add(lines.get(0) + "  (" + (p + 1) + "/" + pages + ")");
        int from = 1 + 2 * per * p;
        out.addAll(lines.subList(from, Math.min(lines.size(), from + 2 * per)));
        return out;
    }
    static final float BOARD_TEXT_SCALE = 0.5f;
    static final int BOARD_LINE_WIDTH = 520;
    /** About how tall one line of the board's text is, in blocks, at size 1. */
    static final double LINE_HIGH = 0.25;

    /**
     * 0.56.0: put {@code lines} on board {@code gameId}'s face when they changed, centred up and down on the board.
     * Team names are shown as they are (never read as colour codes: "Texas A&M").
     */
    private void liveLines(String gameId, ClubhousePlanner.Place3 at, List<String> lines) {
        UUID id = boardText.get(gameId);
        Entity e = id == null ? null : Bukkit.getEntity(id);
        if (!(e instanceof TextDisplay text) || lines == null || lines.isEmpty()) {
            return;
        }
        String said = String.join("\n", lines);
        if (said.equals(boardSaid.get(gameId))) {
            return;
        }
        boardSaid.put(gameId, said);
        text.text(boardComponent(lines));
        Location l = text.getLocation();
        l.setY(at.y() + BOARD_UP + textBottom(lines.size()));
        text.teleport(l);
    }

    /** How far over the board's bottom edge {@code n} lines start, so they sit in its middle (pure). */
    static double textBottom(int n) {
        double tall = n * LINE_HIGH * BOARD_TEXT_SCALE;
        return Math.max(0.08, (BOARD_TOP - tall) / 2);
    }

    /** The board's lines: the heading in gold, each game in white, its sides and what $10 gives back in green. */
    static Component boardComponent(List<String> lines) {
        Component out = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Component c = i == 0 ? Component.text(line, NamedTextColor.GOLD).decorate(TextDecoration.BOLD)
                    : line.startsWith("  ") ? Component.text(line.strip(), NamedTextColor.GREEN)
                    : Component.text(line, NamedTextColor.WHITE);
            out = out.append(i == 0 ? c : Component.newline().append(c));
        }
        return out;
    }

    /**
     * A wall board's geometry (pure): its dark slab's min corner (0-2) and size (3-5), the middle of the column in
     * front of the wall it stands in (6, 7), the along-the-wall step (8, 9) and the way out from the wall (10, 11).
     * The board hangs {@value #BOARD_UP} over the floor, at most {@value #BOARD_TOP} high, flat on the wall behind its
     * place ({@code at} faces away from that wall), {@code width} blocks along it centred on the place.
     */
    static double[] boardBox(ClubhousePlanner.Place3 at, int width, int height) {
        double rad = Math.toRadians(WallBoards.snap(at.yaw()));
        double fx = Math.round(-Math.sin(rad));
        double fz = Math.round(Math.cos(rad));
        double ax = Math.abs(fz);
        double az = Math.abs(fx);
        double bx = Math.floor(at.x()) + 0.5;
        double bz = Math.floor(at.z()) + 0.5;
        double wallX = bx - fx * 0.5;
        double wallZ = bz - fz * 0.5;
        double sx = ax * width + Math.abs(fx) * BOARD_THICK;
        double sz = az * width + Math.abs(fz) * BOARD_THICK;
        double sy = Math.min(height, BOARD_TOP);
        double cx = wallX + fx * BOARD_THICK / 2;
        double cz = wallZ + fz * BOARD_THICK / 2;
        return new double[]{cx - sx / 2, at.y() + BOARD_UP, cz - sz / 2, sx, sy, sz, bx, bz, ax, az, fx, fz};
    }

    /** An Interaction you tap (either click), carrying what the tap does. */
    private Interaction tapTarget(World w, Location at, float width, float height, String tap) {
        return w.spawn(at, Interaction.class, e -> {
            WorldEntities.tag(e, club, null);
            e.setInteractionWidth(width);
            e.setInteractionHeight(height);
            e.setResponsive(true);
            e.getPersistentDataContainer().set(Keys.CLUB_TAP, PersistentDataType.STRING, tap);
        });
    }

    private static String facing(float yaw) {
        float y = WallBoards.snap(yaw);
        return y == 0f ? "south" : y == 90f ? "west" : y == 180f ? "north" : "east";
    }

    /** What an upstairs tap target does, or {@code null} for any other entity. */
    static String tapOf(Entity e) {
        if (!(e instanceof Interaction) || Keys.CLUB_TAP == null) {
            return null;
        }
        return e.getPersistentDataContainer().get(Keys.CLUB_TAP, PersistentDataType.STRING);
    }

    /**
     * An upstairs tap: the star takes a player with {@code hcm.clubhouse.secretroom} into the secret room (a whoosh
     * and sparkles), anyone else gets nothing at all (it stays decoration, so it stays secret); the doors take a
     * player through (the parlor's only with {@code hcm.games.chance}); a machine opens its game of chance through the
     * games' own entry point and gate.
     */
    void tappedUp(Player p, Entity e, long now) {
        String tap = tapOf(e);
        if (tap == null || p == null) {
            return;
        }
        Long last = tapAt.get(p.getUniqueId());
        if (last != null && now - last < TAP_MS) {
            return;
        }
        tapAt.put(p.getUniqueId(), now);
        ClubhouseRoom room = club.room();
        if (room == null || RaceShow.TAP.equals(tap) && club.remoteOverTable(p)) {
            return;
        }
        switch (tap) {
            case "secret:in" -> {
                if (!SecretShelf.mayEnter(p.hasPermission(SECRET_PERMISSION))) {
                    return; // nothing at all: no message, no sound
                }
                whoosh(p);
                club.moveTo(p, room.secretArrival());
                club.ownSize(p); // 0.75.1: with the potion in them too they were a mouse in the trophy hall
                whoosh(p);
            }
            case "secret:out" -> {
                whoosh(p);
                club.moveTo(p, room.secretReturn());
            }
            case "parlor:in" -> {
                if (!allOf(PARLOR_WAY_IN, p::hasPermission)) {
                    return; // nothing at all: no message, no sound
                }
                if (HideAndSeek.roundOn(club.games())) {
                    return; // plan 20: whoever hides crouches, and may tap a book: in a round it is one like any other
                }
                if (!p.isSneaking()) {
                    return; // 0.52.1: only a crouched tap opens it; a plain tap on the book does nothing at all
                }
                p.playSound(e.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.9f, 0.8f);
                p.playSound(p.getLocation(), Sound.BLOCK_WOODEN_DOOR_OPEN, 0.8f, 0.7f);
                club.moveTo(p, room.parlorArrival());
                club.parlorGuard().entered(p); // no name tag through the floor, not even for a second
            }
            case "parlor:out" -> {
                p.playSound(p.getLocation(), Sound.BLOCK_WOODEN_DOOR_CLOSE, 0.8f, 1.0f);
                club.moveTo(p, room.parlorReturn());
                club.parlorLeft(p.getUniqueId());
            }
            case Stadium.TAP_GO -> club.football().stadium().tapped(p);
            case Stadium.TAP_BACK -> club.football().stadium().back(p);
            case MiniField.TAP -> club.fieldTapped(p);
            case RaceShow.KID_TAP -> {
                // plan 11, the Arcade Room's race table: a chime and sparkles, then the racers' screen through
                // /hcm play's own entry point and gate (a free skill game: never the games of chance's gate)
                Location at = e.getLocation().add(0, 1.2, 0);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
                p.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, 0.6, 0.4, 0.6, 0.0);
                if (club.games().game(com.dierks.homecraft.games.kidrace.KidRaces.SPEC.id())
                        instanceof com.dierks.homecraft.games.kidrace.KidRaces kid) {
                    kid.guest(p.getUniqueId()); // in the room now, for this tap
                }
                club.games().open(p, com.dierks.homecraft.games.kidrace.KidRaces.SPEC.id(), null);
            }
            case LAVA_TAP -> {
                // one tap, nothing to choose or read: a chime and sparkles, then straight into Little
                Location at = e.getLocation().add(0, 1.2, 0);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
                p.spawnParticle(Particle.SMALL_FLAME, at.clone().add(0, 1.0, 0), 8, 0.3, 0.25, 0.3, 0.01);
                p.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, 0.4, 0.6, 0.4, 0.0);
                com.dierks.homecraft.games.lava.FloorIsLava.kidTap(club.games(), p);
            }
            default -> {
                if (tap.startsWith("machine:")) {
                    if (!p.hasPermission(com.dierks.homecraft.games.PlayGate.PERMISSION_CHANCE)) {
                        return; // never an error wall: the machine just doesn't answer
                    }
                    if (ParlorGuard.may(p)
                            && room.inParlor(p.getWorld().getName(), p.getX(), p.getY(), p.getZ())) {
                        club.games().parlorGuest(p.getUniqueId()); // in now, for this tap's gate
                    }
                    String what = tap.substring("machine:".length());
                    if (ClubhousePlanner.TICKET.equals(what)) {
                        club.ticketBooth(p); // 0.46.1
                    } else {
                        club.games().open(p, what, null);
                    }
                }
            }
        }
    }

    /** The secret room's permission (0.43.0; everyone's since 0.44.2). */
    static final String SECRET_PERMISSION = "hcm.clubhouse.secretroom";
    /**
     * The Game Parlor's permission (0.45.0, the owner: "make a permission that I can set for folks. Right now keep it
     * open for everyone but later have the option to lock it down"): everyone's until it is taken away.
     */
    static final String PARLOR_PERMISSION = "hcm.clubhouse.parlor";
    /** What the Parlor's star needs: its own permission, and the games of chance's (a child without it never sees it). */
    static final String PARLOR_WAY_IN = PARLOR_PERMISSION + "+" + com.dierks.homecraft.games.PlayGate.PERMISSION_CHANCE;

    private static void whoosh(Player p) {
        p.playSound(p.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.8f, 1.3f);
        p.spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 20, 0.4, 0.7, 0.4, 0.04);
    }

    /**
     * The players standing in the Game Parlor, told to the games (their gate lets chance through there, and what is heard
     * there goes to them alone); plan 20: nobody else may be in there ({@link ParlorGuard}).
     */
    private void parlorGuests(ClubhouseRoom room, World w) {
        java.util.function.Predicate<Player> stadium = p -> club.football() != null && club.football().stadium().in(p);
        List<UUID> in = club.parlorGuard().second(w.getPlayers(), ParlorGuard.Where.of(room, stadium), club::outOfParlor);
        in.removeIf(id -> { // in the stands nobody plays a game of chance
            Player p = org.bukkit.Bukkit.getPlayer(id);
            return p != null && stadium.test(p);
        });
        club.games().parlorGuests(in);
        if (room.parlorStar() != null && ++keysAt % ParlorKeys.EVERY == 0) {
            for (String name : ParlorKeys.tell(org.bukkit.Bukkit.getOnlinePlayers(), id -> keysTold(room, id), id -> {
                keysTold.add(id);
                try {
                    room.meta(ParlorKeys.TOLD + id, "1");
                } catch (Exception e) {
                    // not kept: read again after the next restart
                }
            }, (admin, line) -> admin.sendMessage(Text.of(line)))) {
                club.plugin().getLogger().info("[Parlor] told the admins that " + name + " can open the secret Game Parlor");
            }
        }
    }

    private int keysAt;
    private final Set<UUID> keysTold = new HashSet<>();

    /** Whether the admins have read that {@code id} can open the Parlor (when that can't be read now: not again now). */
    private boolean keysTold(ClubhouseRoom room, UUID id) {
        if (!keysTold.contains(id)) {
            try {
                if (room.meta(ParlorKeys.TOLD + id) == null) {
                    return false;
                }
            } catch (Exception e) {
                return true;
            }
            keysTold.add(id);
        }
        return true;
    }

    // ---- the secret room's own trophies, one set per visitor -------------------------------------------

    /** Each visitor's trophies in the secret room: their entities (seen by them alone). */
    private final Map<UUID, List<UUID>> secretShown = new HashMap<>();
    /** Visitors whose trophies are being read. */
    private final Set<UUID> secretReading = new HashSet<>();

    /** Who is in the secret room: their own trophies drawn as they come in, taken down as they go. */
    private void secretVisitors(ClubhouseRoom room, World w) {
        Set<UUID> in = new HashSet<>();
        for (Player p : w.getPlayers()) {
            if (room.inSecretRoom(w.getName(), p.getX(), p.getY(), p.getZ())) {
                in.add(p.getUniqueId());
                if (!secretShown.containsKey(p.getUniqueId()) && secretReading.add(p.getUniqueId())) {
                    readSecret(p, room);
                }
            }
        }
        for (UUID id : new ArrayList<>(secretShown.keySet())) {
            if (!in.contains(id)) {
                for (UUID e : secretShown.remove(id)) {
                    Entity x = Bukkit.getEntity(e);
                    if (x != null) {
                        x.remove();
                    }
                }
            }
        }
    }

    /** Read the visitor's bests off the main thread, then draw them on it. */
    private void readSecret(Player p, ClubhouseRoom room) {
        UUID id = p.getUniqueId();
        org.bukkit.plugin.Plugin plugin = club.plugin();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<com.dierks.homecraft.storage.GamesDao.Mine> rows;
            String seen;
            try {
                rows = club.games().dao().scoresOf(id);
                seen = room.meta(SEEN_KEY + id);
            } catch (Exception e) {
                rows = null; // 0.45.0: not read: nothing is drawn or marked seen (it wiped the list before)
                seen = null;
            }
            List<com.dierks.homecraft.storage.GamesDao.Mine> got = rows;
            String seenText = seen;
            Bukkit.getScheduler().runTask(plugin, () -> {
                secretReading.remove(id);
                Player q = Bukkit.getPlayer(id);
                if (q != null && club.room() == room && room.inSecretRoom(q.getWorld().getName(), q.getX(), q.getY(),
                        q.getZ())) {
                    drawSecret(q, room, got, seenText);
                }
            });
        });
    }

    /** What is behind the visitor's name over their big cup: a deep blue plate. */
    static final int NAME_BACK = 0xE0101A66;

    /** 0.69.0: a part of what stands on a ledge's empty place: a little gold foot with a small glass case on it. */
    record Waiting(Material block, double up, float wide, float high) {
    }

    static final List<Waiting> WAITING = List.of(new Waiting(Material.GOLD_BLOCK, 0, 0.44f, 0.06f),
            new Waiting(Material.GLASS, 0.06, 0.36f, 0.42f));

    /** Where a visitor's seen trophies are kept (their keys), under {@code gen.clubhouse.}. */
    static final String SEEN_KEY = ClubhouseRoom.META_PREFIX + "secret.seen.";

    private void drawSecret(Player p, ClubhouseRoom room, List<com.dierks.homecraft.storage.GamesDao.Mine> rows,
                            String seenText) {
        World w = p.getWorld();
        GamesService games = club.games();
        boolean read = rows != null;
        List<SecretShelf.Trophy> trophies = SecretShelf.trophies(rows, new SecretShelf.Games() {
            @Override
            public GameKind kind(String game) {
                Game g = games.game(game);
                return g == null ? null : g.kind();
            }

            @Override
            public String name(String game) {
                Game g = games.game(game);
                return g == null ? game : g.name();
            }

            @Override
            public int medal(String game, String board, long score) {
                return games.game(game) instanceof com.dierks.homecraft.games.cabinet.CabinetGame c
                        ? c.medalFor(board, score) : 0;
            }
        });
        List<ClubhousePlanner.Place3> shelf = room.secretShelf();
        boolean models;
        try {
            models = sees(p);
        } catch (RuntimeException | LinkageError e) {
            models = false;
        }
        List<UUID> mine = new ArrayList<>();
        Set<String> fresh = new HashSet<>();
        for (SecretShelf.Trophy t : SecretShelf.fresh(trophies, SecretShelf.seen(seenText))) {
            fresh.add(t.key());
        }
        boolean ledges = room.secretOnLedges();
        double topRow = shelf.stream().mapToDouble(ClubhousePlanner.Place3::y).max().orElse(0);
        double lowRow = shelf.stream().mapToDouble(ClubhousePlanner.Place3::y).min().orElse(0);
        Map<String, Material> icons = new HashMap<>(); // one read of a game's tile, not one a trophy
        List<SecretShelf.Trophy> drawn = new ArrayList<>();
        for (int n = 0; n < trophies.size() && n < shelf.size(); n++) {
            SecretShelf.Trophy t = trophies.get(n);
            ClubhousePlanner.Place3 at = shelf.get(n);
            drawn.add(t);
            ClubModels.Model m = ClubModels.trophy(t.metal());
            // 0.45.0: the upper ledge has one block under the glass roof: a grand cup is no taller than that there
            boolean upper = ledges && topRow > lowRow && at.y() == topRow;
            float size = t.big() ? (upper ? 0.95f : 1.25f) : 0.85f;
            boolean useModel = models;
            mine.add(w.spawn(loc(w, at, useModel ? m.up() * size : 0.45), ItemDisplay.class, e -> {
                hidden(e);
                if (useModel) {
                    e.setItemStack(modelItem(m));
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    e.setRotation(at.yaw(), 0f);
                } else {
                    e.setItemStack(new ItemStack(m.fallback()));
                    e.setBillboard(Display.Billboard.VERTICAL);
                }
                e.setTransformation(useModel ? scale(size) : faceOut(m.fallback(), size));
            }).getUniqueId());
            Game g = t.game() == null ? null : games.game(t.game());
            if (g != null) { // the game's Games-screen icon by its trophy: which game it is, with no reading
                Material icon = icons.computeIfAbsent(t.game(), k -> {
                    try {
                        return g.tile(p).getType();
                    } catch (RuntimeException ex) {
                        return Material.AIR;
                    }
                });
                if (icon != Material.AIR) {
                    // 0.45.0: beside the trophy on its ledge (over it, it was inside the ledge above or the roof)
                    Location il = ledges ? side(loc(w, at, 0.3), SECRET_ICON_SIDE) : loc(w, at, 1.15 * size + 0.1);
                    mine.add(w.spawn(il, ItemDisplay.class, e -> {
                        hidden(e);
                        e.setItemStack(new ItemStack(icon));
                        e.setBillboard(Display.Billboard.CENTER);
                        e.setTransformation(scale(0.35f));
                    }).getUniqueId());
                }
            }
            // 0.44.2: a plaque on the ledge's front, under the trophy, big enough to read (it was under the ledge's
            // top, inside the block, where nobody could see it)
            // 0.45.0: an owner-built room has no ledge (its trophies stand on the floor): the label goes over the trophy
            Location ll = ledges ? out(loc(w, at, SECRET_LABEL_UP), SECRET_LABEL_OUT) : loc(w, at, 1.15 * size + 0.55);
            mine.add(w.spawn(ll, TextDisplay.class, e -> {
                hidden(e);
                if (ledges) {
                    e.setBillboard(Display.Billboard.FIXED); // flat on the plank's edge, facing into the room
                    e.setRotation(at.yaw(), 0f);
                } else {
                    e.setBillboard(Display.Billboard.CENTER);
                }
                e.setTransformation(scale(SECRET_LABEL_SCALE));
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
                e.setAlignment(TextDisplay.TextAlignment.CENTER);
                e.text(Text.of(t.label()));
            }).getUniqueId());
            if (fresh.contains(t.key())) { // new since last time: a burst, a fanfare, a shimmer, for them
                Location l = loc(w, at, 0.6);
                p.spawnParticle(Particle.TOTEM_OF_UNDYING, l, 25, 0.25, 0.4, 0.25, 0.25);
                p.spawnParticle(Particle.END_ROD, l, 10, 0.3, 0.4, 0.3, 0.01);
            }
        }
        for (int n = drawn.size(); ledges && n < shelf.size(); n++) { // 0.69.0: a place still empty waits for its trophy
            for (Waiting part : WAITING) {
                Location at = loc(w, shelf.get(n), part.up());
                mine.add(w.spawn(at.subtract(part.wide() / 2, 0, part.wide() / 2), BlockDisplay.class, e -> {
                    hidden(e);
                    e.setRotation(0f, 0f);
                    e.setBlock(part.block().createBlockData());
                    e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(part.wide(),
                            part.high(), part.wide()), new Quaternionf()));
                }).getUniqueId());
            }
        }
        if (drawn.stream().anyMatch(t -> fresh.contains(t.key()))) {
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
        }
        ClubhousePlanner.Place3 centre = room.secretCentre();
        if (centre != null) { // the room is theirs: a grand gold cup on the middle pedestal, their name over it
            // 0.50.0 (the owner: "Maybe just a big trophy there instead?"): it was their own head, two sizes up
            ClubModels.Model grand = ClubModels.trophy(1);
            boolean useModel = models;
            mine.add(w.spawn(loc(w, centre, useModel ? grand.up() * CENTRE_CUP : 0.6), ItemDisplay.class, e -> {
                hidden(e);
                if (useModel) {
                    e.setItemStack(modelItem(grand));
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    e.setRotation(centre.yaw(), 0f);
                    e.setTransformation(scale(CENTRE_CUP));
                } else {
                    e.setItemStack(new ItemStack(grand.fallback()));
                    e.setBillboard(Display.Billboard.VERTICAL);
                    e.setTransformation(faceOut(grand.fallback(), 1.2f));
                }
                e.setBrightness(new Display.Brightness(15, 15));
            }).getUniqueId());
            mine.add(w.spawn(loc(w, centre, CENTRE_CUP + 0.3), TextDisplay.class, e -> { // over the cup
                hidden(e);
                e.setBillboard(Display.Billboard.CENTER);
                e.setTransformation(scale(0.8f));
                e.setDefaultBackground(false);
                e.setBackgroundColor(Color.fromARGB(NAME_BACK)); // 0.69.0: it reads before the sunrise and the ledges too
                e.setBrightness(new Display.Brightness(15, 15));
                e.setShadowed(true);
                e.setAlignment(TextDisplay.TextAlignment.CENTER);
                e.text(Text.of("&6\u2605 &f&l" + p.getName() + " &6\u2605"));
            }).getUniqueId());
        }
        for (UUID e : mine) {
            show(p, e, true); // theirs alone
        }
        secretShown.put(p.getUniqueId(), mine);
        if (!read) {
            return; // nothing was read: nothing is marked seen
        }
        String seenNow = SecretShelf.seenText(SecretShelf.seen(seenText), drawn);
        Bukkit.getScheduler().runTaskAsynchronously(club.plugin(), () -> {
            try {
                room.meta(SEEN_KEY + p.getUniqueId(), seenNow);
            } catch (Exception ignored) {
                // a new trophy just bursts again next time
            }
        });
    }

    /** 0.42.0: now and then a soft arcade chime for whoever is in the Arcade Room (every few seconds, a random note). */
    private void arcadeSounds(ClubhouseRoom room, World w) {
        if (!club.settings().arcadeRoom() || ++arcadeBeat % ARCADE_BEAT != 0) {
            return;
        }
        Sound[] notes = {Sound.BLOCK_NOTE_BLOCK_CHIME, Sound.BLOCK_NOTE_BLOCK_BELL, Sound.BLOCK_NOTE_BLOCK_BIT,
                Sound.BLOCK_NOTE_BLOCK_XYLOPHONE};
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        for (Player p : w.getPlayers()) {
            if (room.inArcadeRoom(w.getName(), p.getX(), p.getY(), p.getZ())) {
                p.playSound(p.getLocation(), notes[r.nextInt(notes.length)], 0.25f, 0.6f + r.nextFloat() * 1.2f);
            }
        }
    }

    /** Plan 11: who is in the Arcade Room, told to its kid race (only they may enter it, and it is run for them). */
    private void arcadeGuests(ClubhouseRoom room, World w) {
        if (!(club.games().game(com.dierks.homecraft.games.kidrace.KidRaces.SPEC.id())
                instanceof com.dierks.homecraft.games.kidrace.KidRaces kid)) {
            return;
        }
        List<UUID> in = new ArrayList<>();
        if (club.settings().arcadeRoom() || room.hand()) {
            for (Player p : w.getPlayers()) {
                if (room.inArcadeRoom(w.getName(), p.getX(), p.getY(), p.getZ())) {
                    in.add(p.getUniqueId());
                }
            }
        }
        kid.guests(in);
    }

    /** Every this many seconds, an arcade chime. */
    static final int ARCADE_BEAT = 5;
    private int arcadeBeat;

    /** The kid set for {@code ids}: arcade cabinet games only, never a game of chance (each refusal said once). */
    private List<String> kidSet(List<String> ids) {
        GamesService g = club.games();
        Function<String, GameKind> kinds = id -> {
            Game game = g.game(id);
            return game == null ? null : game.kind();
        };
        return KidSet.resolve(ids, kinds, ClubhousePlanner.CABINETS, line -> {
            if (warned.add(line)) {
                club.log().warning("Clubhouse: " + line);
            }
        });
    }

    /** Draw slot {@code key} unless it already shows {@code sig} and every entity is alive; asked, never loaded. */
    private void put(World w, String key, String sig, ClubhousePlanner.Place3 at, java.util.function.Supplier<Shown> make) {
        Shown s = shown.get(key);
        if (s != null && s.sig().equals(sig) && alive(s, w)) {
            return;
        }
        if (!w.isChunkLoaded((int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4)) {
            if (s != null && !s.sig().equals(sig)) {
                take(shown.remove(key)); // a moved slot's old entities don't linger while the new chunk isn't loaded
            }
            return;
        }
        if (s != null) {
            take(s);
        }
        Shown made = make.get();
        // 0.41.1: kept under the signature it was asked for, so the next second finds it as it is. 0.41.0 kept the
        // maker's own label (a game id, a model name), which never matched: every slot was made again every second,
        // and the doors, cups and cabinets flashed
        shown.put(key, new Shown(sig, made.all(), made.models(), made.plain()));
        generation++;
    }

    /** Whether slot {@code sig} would be kept as it is (for the tests): its signature is the one asked for. */
    static boolean keeps(String asked, String stored) {
        return asked != null && asked.equals(stored);
    }

    // ---- the entities --------------------------------------------------------------------------------

    /**
     * A cabinet: the tap target, the model, the stand-in (two blocks and the floating icon), the adults' label. Its tap
     * plays {@code gameId} as a kid's cabinet game, or, with {@code clubTap} (The Floor Is Lava's cabinet), does what
     * {@link #tappedUp} says for it.
     */
    private Shown cabinet(World w, String gameId, ClubhousePlanner.Place3 at, String clubTap) {
        ClubModels.Model m = ClubModels.cabinetFor(gameId);
        List<UUID> models = new ArrayList<>();
        List<UUID> plain = new ArrayList<>();
        List<UUID> all = new ArrayList<>();
        Interaction tap = clubTap != null ? tapTarget(w, loc(w, at, 0), 1.0f, 2.0f, clubTap)
                : w.spawn(loc(w, at, 0), Interaction.class, e -> {
                    WorldEntities.tag(e, club, null);
                    e.setInteractionWidth(1.0f);
                    e.setInteractionHeight(2.0f);
                    e.setResponsive(true);
                    e.getPersistentDataContainer().set(Keys.KID_CABINET, PersistentDataType.STRING, gameId);
                });
        all.add(tap.getUniqueId());
        models.add(model(w, m, loc(w, at, m.up())).getUniqueId());
        double bx = Math.floor(at.x());
        double bz = Math.floor(at.z());
        plain.add(block(w, new Location(w, bx, at.y(), bz), Material.JUKEBOX).getUniqueId());
        plain.add(block(w, new Location(w, bx, at.y() + 1, bz), Material.NOTE_BLOCK).getUniqueId());
        plain.add(w.spawn(loc(w, at, ICON_UP), ItemDisplay.class, e -> {
            hidden(e);
            e.setItemStack(new ItemStack(m.fallback()));
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(faceOut(m.fallback(), 1.0f));
            e.setBrightness(new Display.Brightness(15, 15));
        }).getUniqueId());
        Game g = club.games().game(gameId);
        all.add(label(w, loc(w, at, LABEL_UP), "&b" + (g == null ? gameId : g.name()), 0.5f).getUniqueId());
        all.addAll(models);
        all.addAll(plain);
        return new Shown(gameId, all, models, plain);
    }

    /** Whether the dress-up mirror may stand in the Clubhouse ({@code dressup.mirror}). */
    private boolean mirrorOn() {
        com.dierks.homecraft.dressup.DressService d = club.plugin() == null ? null : club.plugin().wardrobe();
        return d != null && d.settings().enabled() && d.settings().mirror();
    }

    /** What a sign is without the pack: its item, a tunic dyed the dress's pink. */
    private static ItemStack standIn(ClubModels.Model m) {
        ItemStack it = new ItemStack(m.fallback());
        if (it.getItemMeta() instanceof org.bukkit.inventory.meta.LeatherArmorMeta meta) {
            meta.setColor(org.bukkit.Color.fromRGB(0xFF86C4));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** A door sign: the model, drawn {@code size} times its own size, or its stand-in (a lever: a joystick; a totem). */
    private Shown door(World w, ClubModels.Model m, ClubhousePlanner.Place3 at, float size) {
        List<UUID> models = List.of(model(w, m, loc(w, at, 0), size).getUniqueId());
        List<UUID> plain = List.of(w.spawn(loc(w, at, 0), ItemDisplay.class, e -> {
            hidden(e);
            e.setItemStack(standIn(m));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(scale(1.6f * size));
            e.setRotation(at.yaw(), 0f);
            e.setBrightness(new Display.Brightness(15, 15));
        }).getUniqueId());
        List<UUID> all = new ArrayList<>(models);
        all.addAll(plain);
        return new Shown(m.name(), all, models, plain);
    }

    /** A cup on its pedestal: the model or its ingot, the holder's head beside it, and the adults' label. */
    private Shown cup(World w, TrophyShelf.Cup c, ClubhousePlanner.Pedestal p) {
        ClubModels.Model m = c.model();
        List<UUID> models = List.of(model(w, m, loc(w, p.trophy(), m.up())).getUniqueId());
        List<UUID> plain = List.of(w.spawn(loc(w, p.trophy(), 0.5), ItemDisplay.class, e -> {
            hidden(e);
            e.setItemStack(new ItemStack(m.fallback()));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setTransformation(faceOut(m.fallback(), 0.9f));
            e.setBrightness(new Display.Brightness(15, 15));
        }).getUniqueId());
        List<UUID> all = new ArrayList<>(models);
        all.addAll(plain);
        if (c.id() != null) {
            all.add(w.spawn(loc(w, p.head(), headUp(HEAD_SCALE)), ItemDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setItemStack(head(c.id()));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                stillHead(e, p.head().yaw()); // 0.50.0: into the room, still
                e.setTransformation(headTurn(HEAD_SCALE));
                e.setBrightness(new Display.Brightness(15, 15));
            }).getUniqueId());
        }
        all.add(label(w, loc(w, cupMiddle(c.slot(), p), CUP_LABEL_UP), c.label(), cupLabelSize(c.slot())).getUniqueId());
        return new Shown(c.toString(), all, models, plain);
    }

    /** 0.69.0: the podium's names are read from the door: bigger, 1st's the biggest, over the middle of its step. */
    static float cupLabelSize(int slot) {
        return slot == 0 ? 0.9f : slot < TrophyShelf.PODIUM ? 0.8f : 0.45f;
    }

    /** Where a cup's label or an empty glass case stands: the pedestal's own, or on the podium the middle of the step. */
    static ClubhousePlanner.Place3 cupMiddle(int slot, ClubhousePlanner.Pedestal p) {
        ClubhousePlanner.Place3 c = p.trophy();
        ClubhousePlanner.Place3 h = p.head();
        return slot >= TrophyShelf.PODIUM ? p.label() : new ClubhousePlanner.Place3((c.x() + h.x()) / 2, c.y(),
                (c.z() + h.z()) / 2, c.yaw());
    }

    /** An empty pedestal's little glass case (0.42.0), where its trophy stands. */
    private Shown glassCase(World w, ClubhousePlanner.Place3 at) {
        BlockDisplay b = w.spawn(new Location(w, at.x() - 0.3, at.y(), at.z() - 0.3),
                BlockDisplay.class, e -> {
                    WorldEntities.tag(e, club, null);
                    e.setBlock(Material.GLASS.createBlockData());
                    e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.6f, 0.7f,
                            0.6f), new Quaternionf()));
                });
        return new Shown("case", List.of(b.getUniqueId()), List.of(), List.of());
    }

    /** A model's display: {@code item_model hcm:<name>}, drawn as built ({@code NONE}), its north side to its yaw. */
    private ItemDisplay model(World w, ClubModels.Model m, Location at) {
        return model(w, m, at, 1f);
    }

    private ItemDisplay model(World w, ClubModels.Model m, Location at, float size) {
        return w.spawn(at, ItemDisplay.class, e -> {
            hidden(e);
            e.setItemStack(modelItem(m));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setTransformation(scale(m.scale() * size));
            e.setRotation(at.getYaw(), 0f);
        });
    }

    /** The item a model's display carries: a plain paper drawn as {@code hcm:<name>}. */
    static ItemStack modelItem(ClubModels.Model m) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setItemModel(NamespacedKey.fromString(m.id()));
            it.setItemMeta(meta);
        }
        return it;
    }

    private BlockDisplay block(World w, Location at, Material type) {
        return w.spawn(at, BlockDisplay.class, e -> {
            hidden(e);
            e.setBlock(type.createBlockData());
        });
    }

    private TextDisplay label(World w, Location at, String text, float size) {
        return w.spawn(at, TextDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            e.setBillboard(Display.Billboard.CENTER);
            e.setTransformation(scale(size));
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.text(Text.of(text));
        });
    }

    /** A game entity nobody sees until their view is set ({@link #views}). */
    private void hidden(Entity e) {
        WorldEntities.tag(e, club, null);
        e.setVisibleByDefault(false);
    }

    private static ItemStack head(UUID id) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(id));
            head.setItemMeta(skull);
        }
        return head;
    }

    // ---- 0.50.0: heads that look into the room and keep still ------------------------------------------

    /**
     * The owner (0.50.0): "they don't all look at you, instead they do the same movement as you do. So they mimic you"
     * ("when I look left, they look to their left, my right"), then "the heads will look into the room and stay still
     * ... is the simplest and maybe the best". 0.44.2's heads were billboards, which turn with the camera's angle:
     * every head turned as the player turned. Now each is fixed, its face (a head item turned half round by
     * {@link #headTurn}) toward {@code yaw}: into the room.
     */
    /** How big the secret room's centre cup is drawn (its model is a block tall). */
    static final float CENTRE_CUP = 1.8f;

    static void stillHead(ItemDisplay e, float yaw) {
        e.setBillboard(Display.Billboard.FIXED);
        e.setRotation(yaw, 0f);
    }

    /**
     * 0.61.0: a billboarded stand-in's transformation: a mob or player head is turned round ({@link #headTurn}) so its
     * face, not the back of its head, is toward whoever looks; anything else just scaled.
     */
    static Transformation faceOut(Material m, float s) {
        return m != null && ClubDecor.isHead(m.name()) ? headTurn(s) : scale(s);
    }

    /**
     * A head's transformation (0.44.2): scaled, and turned half round. A billboarded display shows its back (+Z) to
     * whoever looks, and a head item's face is on its other side, so without the turn everyone saw the back of the head.
     */
    static Transformation headTurn(float s) {
        return new Transformation(new Vector3f(), new Quaternionf().rotateY((float) Math.PI), new Vector3f(s, s, s),
                new Quaternionf());
    }

    private static Transformation scale(float s) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf());
    }

    /**
     * The secret room's trophy plaques: just in front of the ledge's face (its middle is 0.5 from the trophy's), a
     * little under the ledge's top, and their size.
     */
    static final double SECRET_LABEL_OUT = 0.52;
    static final double SECRET_LABEL_UP = -0.42;
    static final float SECRET_LABEL_SCALE = 0.42f;

    /** How far beside its trophy, along the ledge, a game's icon sits. */
    static final double SECRET_ICON_SIDE = 0.6;

    /** {@code l} moved {@code by} blocks to the right of the way its yaw faces (along the wall, for a ledge's place). */
    static Location side(Location l, double by) {
        double rad = Math.toRadians(l.getYaw());
        return l.clone().add(-Math.cos(rad) * by, 0, -Math.sin(rad) * by);
    }

    /** {@code l} moved {@code by} blocks the way its yaw faces (into the room, for a place facing it). */
    static Location out(Location l, double by) {
        double rad = Math.toRadians(l.getYaw());
        return l.clone().add(-Math.sin(rad) * by, 0, Math.cos(rad) * by);
    }

    private static Location loc(World w, ClubhousePlanner.Place3 at, double up) {
        return new Location(w, at.x(), at.y() + up, at.z(), at.yaw(), 0f);
    }

    private static boolean alive(Shown s, World w) {
        for (UUID id : s.all()) {
            Entity e = Bukkit.getEntity(id);
            if (e == null || !e.isValid() || !e.getWorld().equals(w)) {
                return false;
            }
        }
        return true;
    }

    private static void take(Shown s) {
        if (s == null) {
            return;
        }
        for (UUID id : s.all()) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) {
                e.remove();
            }
        }
    }

    /** Everything comes down (the room closed, moved or stopped). */
    void remove() {
        for (Shown s : shown.values()) {
            take(s);
        }
        shown.clear();
        for (List<UUID> ids : secretShown.values()) {
            for (UUID e : ids) {
                Entity x = Bukkit.getEntity(e);
                if (x != null) {
                    x.remove();
                }
            }
        }
        secretShown.clear();
        gatedBy.clear();
        gateShown.clear();
        if (club.games() != null) {
            club.games().parlorGuests(List.of());
        }
        club.parlorGuard().stop();
        applied.clear();
        lavaAt = null;
        cups = List.of();
        pedestals = List.of();
        inTrophy.clear();
        shimmer.clear();
    }

    /** How many slots are up (cabinets, signs and cups), for the status. */
    int count() {
        return shown.size();
    }

    // ---- who sees the models -------------------------------------------------------------------------

    /**
     * Whether a player sees the models (pure): HCM's models are in CraftBridge's pack, and their last pack status is
     * "loaded". Declined, failed, not answered yet or no CraftBridge: the stand-ins.
     */
    static boolean seesModels(boolean packOn, PlayerResourcePackStatusEvent.Status status) {
        return packOn && status == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED;
    }

    /** 0.63.1: whether {@code p} sees the models, as {@link PackModels#drawsFor(Player)} says (CraftBridge asked first). */
    private boolean sees(Player p) {
        PackModels pm = club.plugin() == null ? null : club.plugin().packModels();
        return pm != null && pm.active() && pm.drawsFor(p);
    }

    private boolean packOn() {
        PackModels pm = club.plugin() == null ? null : club.plugin().packModels();
        return pm != null && pm.active();
    }

    /** Each player in the room's world: the models or the stand-ins shown, where it changed. */
    private void views(World w) {
        boolean packOn = packOn();
        for (Player p : w.getPlayers()) {
            boolean models;
            try {
                models = packOn && sees(p);
            } catch (RuntimeException | LinkageError e) {
                models = false;
            }
            Applied was = applied.get(p.getUniqueId());
            if (was != null && was.player() == p && was.models() == models && was.generation() == generation) {
                continue;
            }
            for (Shown s : shown.values()) {
                for (UUID id : s.models()) {
                    show(p, id, models);
                }
                for (UUID id : s.plain()) {
                    show(p, id, !models);
                }
            }
            applied.put(p.getUniqueId(), new Applied(p, models, generation));
        }
    }

    private void show(Player p, UUID id, boolean on) {
        Entity e = Bukkit.getEntity(id);
        if (e == null) {
            return;
        }
        if (on) {
            p.showEntity(club.plugin(), e);
        } else {
            p.hideEntity(club.plugin(), e);
        }
    }

    /** A player left: their view is set again when they come back. */
    void forget(UUID id) {
        applied.remove(id);
        gateShown.remove(id);
        tapAt.remove(id);
        tapped.remove(id);
        cheerAt.remove(id);
        inTrophy.remove(id);
        shimmer.remove(id);
    }

    // ---- taps and cheers -----------------------------------------------------------------------------

    /** The game a cabinet's tap target plays, or {@code null} for any other entity. */
    static String cabinetGame(Entity e) {
        if (!(e instanceof Interaction) || Keys.KID_CABINET == null) {
            return null;
        }
        return e.getPersistentDataContainer().get(Keys.KID_CABINET, PersistentDataType.STRING);
    }

    /**
     * A cabinet was tapped (either click): a chime and sparkles, then the game, through {@code /hcm play}'s entry
     * point and gate, in Classic at once ({@link GamesService#openKid}).
     */
    void tapped(Player p, Entity e, long now) {
        String gameId = cabinetGame(e);
        if (gameId == null || p == null) {
            return;
        }
        Long last = tapAt.get(p.getUniqueId());
        if (last != null && now - last < TAP_MS) {
            return; // the same tap's other packet
        }
        tapAt.put(p.getUniqueId(), now);
        Location at = e.getLocation().add(0, 1.2, 0);
        tapped.put(p.getUniqueId(), new Tapped(gameId, at, now));
        p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.9f, 1.4f);
        p.spawnParticle(Particle.NOTE, at.clone().add(0, 1.0, 0), 6, 0.35, 0.25, 0.35, 1.0);
        p.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, 0.4, 0.6, 0.4, 0.0);
        club.games().openKid(p, gameId);
    }

    /**
     * A cabinet game was won or set a new best: a fanfare and a burst at the cabinet the player tapped for it, if they
     * tapped one and are still near it (a win at the Games screen elsewhere isn't cheered here).
     */
    void cheered(GamesService.Cheer c, long now) {
        Player p = c.player();
        Tapped t = p == null ? null : tapped.get(p.getUniqueId());
        if (t == null || !t.game().equals(c.gameId()) || t.at().getWorld() != p.getWorld()
                || t.at().distance(p.getLocation()) > CHEER_REACH) {
            return;
        }
        Long last = cheerAt.get(p.getUniqueId());
        if (last != null && now - last < 1_500) {
            return; // a win that is also a new best is one cheer
        }
        cheerAt.put(p.getUniqueId(), now);
        World w = t.at().getWorld();
        w.playSound(t.at(), c.best() ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.0f);
        w.spawnParticle(Particle.FIREWORK, t.at().clone().add(0, 1.2, 0), 40, 0.4, 0.5, 0.4, 0.08);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, t.at(), 30, 0.4, 0.8, 0.4, 0.3);
    }

    /** A cup changed hands: a fanfare and a golden burst at it, for everyone near. */
    private static void trophyBurst(World w, Location at) {
        w.playSound(at, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 40, 0.3, 0.6, 0.3, 0.35);
        w.spawnParticle(Particle.FIREWORK, at.clone().add(0, 0.8, 0), 20, 0.3, 0.3, 0.3, 0.05);
    }

    /** Whoever just walked into the Trophy Room: their own cups shimmer, for them alone, for a few seconds. */
    private void shimmer(ClubhouseRoom room, World w) {
        Set<UUID> now = new HashSet<>();
        for (Player p : w.getPlayers()) {
            if (room.inTrophyRoom(w.getName(), p.getX(), p.getY(), p.getZ())) {
                now.add(p.getUniqueId());
                if (!inTrophy.contains(p.getUniqueId())) {
                    List<Integer> mine = TrophyShelf.mine(cups, p.getUniqueId());
                    if (!mine.isEmpty()) {
                        shimmer.put(p.getUniqueId(), SHIMMER_SECONDS);
                        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
                    }
                }
            }
        }
        inTrophy.clear();
        inTrophy.addAll(now);
        for (Map.Entry<UUID, Integer> e : new ArrayList<>(shimmer.entrySet())) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || !now.contains(e.getKey()) || e.getValue() <= 0) {
                shimmer.remove(e.getKey());
                continue;
            }
            shimmer.put(e.getKey(), e.getValue() - 1);
            for (int slot : TrophyShelf.mine(cups, e.getKey())) {
                if (slot < pedestals.size()) {
                    Location at = loc(w, pedestals.get(slot).trophy(), 0.6);
                    p.spawnParticle(Particle.END_ROD, at, 8, 0.3, 0.4, 0.3, 0.01);
                    p.spawnParticle(Particle.WAX_ON, at, 6, 0.35, 0.45, 0.35, 0.0);
                }
            }
        }
    }

    /** For the status line: "3 cabinets, 2 door signs, 5 cups". */
    String statusLine() {
        int cab = 0;
        int doors = 0;
        int cupsUp = 0;
        for (String k : shown.keySet()) {
            int colon = k.indexOf(':');
            String kind = (colon < 0 ? k : k.substring(0, colon)).toLowerCase(Locale.ROOT);
            switch (kind) {
                case "cab", "mach", LAVA_KEY -> cab++;
                case "door", "star", "sexit", "pdoor", "pexit", "sdoor", "pstar" -> doors++;
                default -> cupsUp++;
            }
        }
        return cab + " cabinet" + (cab == 1 ? "" : "s") + ", " + doors + " door sign" + (doors == 1 ? "" : "s") + ", "
                + cupsUp + " cup" + (cupsUp == 1 ? "" : "s") + (packOn() ? " (models in the pack)"
                : " (vanilla stand-ins: no CraftBridge pack)");
    }
}
