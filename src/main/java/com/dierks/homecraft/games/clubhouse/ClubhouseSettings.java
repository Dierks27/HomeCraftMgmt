package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.engine.Regions;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Clubhouse's settings: {@code games.clubhouse} (CLUBHOUSE-SPEC §5). Ships ON: the room builds
 * itself in an empty box, and nothing happens while {@code games.enabled} is false.
 *
 * <p>{@link #defaults()} is the single source of the shipped values: the bundled config.yml block
 * parses to exactly it without a WARN ({@code GamesConfigTest}). {@link #parse} reads each key over
 * the defaults and never throws. Unlike a game's usual block, a key that can't be read is NOT junk
 * that closes the Clubhouse: it logs one WARN and uses its shipped value (§5: "an unreadable block
 * logs a WARN and uses the defaults"). Only {@code enabled} itself fails closed, as every games
 * switch does (the framework's rule), and so does {@code origin}, where the room stands (the shipped
 * corner in its place would be a second room); then every flow behaves exactly as it did before.
 *
 * @param enabled        the Clubhouse's own switch (it also needs {@code games.enabled})
 * @param origin         the box's min corner {x, y, z}; x and z on the 16-block grid
 * @param maxMinutes     a visitor with no race or party going is sent home after this long; 0: never
 * @param partyAfter     party racers come back to the Clubhouse after the race, instead of home
 * @param raceNightAfter everyone at the track goes to the Clubhouse at the end of Race Night
 * @param golfAfter      a golf-together group goes to the Clubhouse when its round ends
 * @param soloFirst      0.38.3: a course's or a round of golf's Start goes through the Clubhouse first, and on
 *                       to it after {@code firstSeconds} (or "Go now")
 * @param soloAfter      0.38.3: a solo run's finish, or a round alone's end, comes back to the Clubhouse with the
 *                       player's own results, instead of home
 * @param firstSeconds   0.38.3: how long the Clubhouse waits before taking a player on (1-30 s)
 * @param boards         0.38.3: the walls' boards (this week's best, now playing, my stats); the results board
 *                       shows either way
 * @param arcadeRoom     0.41.0: the Arcade Room, off the Foyer: a cabinet for each of {@code arcadeGames}, tap to
 *                       play Classic
 * @param arcadeGames    0.41.0: the Arcade Room's cabinets, game ids in order (at most
 *                       {@value ClubhousePlanner#CABINETS}); a game of chance is refused when the room is drawn
 * @param trophyRoom     0.41.0: the Trophy Room, off the Foyer: the all-time records and last week's top three as
 *                       trophies, each with its holder's head
 * @param secretRoom     0.43.0: the secret trophy room over the Trophy Room (a tap on its gold star takes a player
 *                       with {@code hcm.clubhouse.secretroom} in): each visitor's own trophies
 * @param parlor         0.43.0: the Game Parlor over the Arcade Room, through a door in the 19th Hole: the games of
 *                       chance as machines you tap
 * @param miniDrinkSeconds 0.61.0: how long the bar's tiny drink lasts at most while its drinker is in the Party Room's
 *                       Mini World (from the drink; it ends as they leave it, or after the bar's 20 seconds outside)
 * @param remote         whoever may use the Parlor's football has its remote in the bar while in there
 * @param remoteDays     how many days a finished game keeps its button on it
 * @param stadium        the football on the Parlor's bar takes whoever may use the football to a seat in a stadium, where the
 *                       game that is on is played full size; {@code stadiumOrigin} its corner
 */
public record ClubhouseSettings(boolean enabled, List<Integer> origin, int maxMinutes, boolean partyAfter,
                                boolean raceNightAfter, boolean golfAfter, boolean soloFirst, boolean soloAfter,
                                int firstSeconds, boolean boards, boolean arcadeRoom, List<String> arcadeGames,
                                boolean trophyRoom, boolean secretRoom, boolean parlor, int miniDrinkSeconds,
                                boolean remote, int remoteDays, boolean stadium, List<Integer> stadiumOrigin) {

    /** The leaves under {@code games.clubhouse}, in config order. */
    public static final List<String> KEYS = List.of("enabled", "origin", "max_minutes", "party_after",
            "race_night_after", "golf_after", "solo_first", "solo_after", "first_seconds", "boards",
            "arcade_room.enabled", "arcade_room.games", "trophy_room.enabled", "trophy_room.mini_drink_seconds",
            "secret_room.enabled", "parlor.enabled", "parlor.remote", "parlor.remote_days", "parlor.stadium", "parlor.stadium_origin");
    /** How old a finished football game may be and still have a button on the Parlor's remote (days), shipped. */
    public static final int REMOTE_DAYS = 8;
    /** 0.61.0: the tiny drink's longest in the Mini World (s), shipped, and its range. */
    public static final int MINI_DRINK_SECONDS = 60;
    public static final int MINI_DRINK_MIN = 20;
    public static final int MINI_DRINK_MAX = 300;

    /** 0.41.0 to 0.60.0's fifteen settings, with 0.61.0's tiny drink in the Mini World at its shipped length. */
    public ClubhouseSettings(boolean enabled, List<Integer> origin, int maxMinutes, boolean partyAfter,
                             boolean raceNightAfter, boolean golfAfter, boolean soloFirst, boolean soloAfter,
                             int firstSeconds, boolean boards, boolean arcadeRoom, List<String> arcadeGames,
                             boolean trophyRoom, boolean secretRoom, boolean parlor) {
        this(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, soloFirst, soloAfter, firstSeconds,
                boards, arcadeRoom, arcadeGames, trophyRoom, secretRoom, parlor, MINI_DRINK_SECONDS);
    }

    /** The sixteen settings before the remote, with it as it is shipped. */
    public ClubhouseSettings(boolean enabled, List<Integer> origin, int maxMinutes, boolean partyAfter,
                             boolean raceNightAfter, boolean golfAfter, boolean soloFirst, boolean soloAfter,
                             int firstSeconds, boolean boards, boolean arcadeRoom, List<String> arcadeGames,
                             boolean trophyRoom, boolean secretRoom, boolean parlor, int miniDrinkSeconds) {
        this(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, soloFirst, soloAfter, firstSeconds,
                boards, arcadeRoom, arcadeGames, trophyRoom, secretRoom, parlor, miniDrinkSeconds, true, REMOTE_DAYS, true, STADIUM_ORIGIN);
    }

    /**
     * The Arcade Room's shipped cabinets (0.41.0): the games a four-year-old plays on her own with a controller.
     * Creeper Sweeper and Ore Merge ask for reading and strategy, Snake for quick turns, Connect Four is best with
     * someone; any of them may be added. A game of chance never is.
     */
    public static final List<String> KID_GAMES = List.of("whack_a_zombie", "simon_says", "mini_match", "tic_tac_toe");

    /** The shipped wait before a player is taken on from the Clubhouse (s). */
    public static final int FIRST_SECONDS = 5;

    /**
     * The box's size (§1): 32 x 16 x 64, fixed by the plan (plan 13; 0.41.0 to plan 12 it was 32 x 16 x 48, before that
     * 32 x 16 x 32). The main room is its first 32 rows ({@link #mainBox}), the side rooms' wing its last 30: the 16
     * rows 0.41.0 claimed ({@link #annexBox}) and the 14 plan 13 added, claimed on their own ({@link #wingBox}). Every
     * other games area keeps clear of the whole box, rooms on or off, unless those 16 rows would crowd it: then the
     * Clubhouse keeps its old size ({@link #oldBox}; {@link ClubhouseRegions#reach}).
     */
    public static final int SIZE_X = 32;
    public static final int SIZE_Y = 16;
    public static final int SIZE_Z = ClubhousePlanner.MAIN_Z + ClubhousePlanner.ANNEX_Z;
    /**
     * Plan 17: the box's height with the high Parlor ({@link #highBox}): the {@value #SIZE_Y} rows of the room before and
     * the 14 over them, claimed on their own ({@link #loftBox}). A server that can't take those 14 rows keeps the room
     * at {@value #SIZE_Y} high (plan 16's Parlor).
     */
    public static final int HIGH_Y = ClubhousePlanner.HIGH_Y;
    /** Plan 19: its height with the trophy hall's dome ({@link #domeBox}); without those rows the hall has a low ceiling. */
    public static final int DOME_Y = ClubhousePlanner.DOME_Y;
    /** The stadium's shipped corner: hundreds of blocks from everything else there is, so nobody ever sees it from anywhere. */
    public static final List<Integer> STADIUM_ORIGIN = List.of(8960, 112, 8544);

    /** The stadium's box ({@link StadiumPlan}), claimed on its own. */
    public Box stadiumBox() {
        return Box.sized(stadiumOrigin.get(0), stadiumOrigin.get(1), stadiumOrigin.get(2), StadiumPlan.SIZE_X, StadiumPlan.SIZE_Y,
                StadiumPlan.SIZE_Z);
    }

    /** The box's depth before plan 13 (the main room and a 16-row wing). */
    public static final int OLD_SIZE_Z = ClubhousePlanner.MAIN_Z + ClubhousePlanner.OLD_ANNEX_Z;

    /**
     * The shipped corner (LAYOUT-SPEC §1.5): south of the courses' west column, 576 blocks from every
     * shipped Fresh Courses area, the Classics, the kept courses' area and the Falling Floors arena,
     * so from the room none of them can be seen ({@code ClubhouseRegionsTest} and
     * {@code ShippedLayoutTest} pin it).
     */
    public static final List<Integer> ORIGIN = List.of(6080, 160, 8544);

    public ClubhouseSettings {
        origin = List.copyOf(origin == null ? ORIGIN : origin);
        arcadeGames = List.copyOf(arcadeGames == null ? KID_GAMES : arcadeGames);
        stadiumOrigin = List.copyOf(stadiumOrigin == null ? STADIUM_ORIGIN : stadiumOrigin);
    }

    /** 0.38.2's six settings, with 0.38.3's at their shipped values (the tests that build a room use it). */
    public ClubhouseSettings(boolean enabled, List<Integer> origin, int maxMinutes, boolean partyAfter,
                             boolean raceNightAfter, boolean golfAfter) {
        this(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, true, true, FIRST_SECONDS, true);
    }

    /** 0.38.3's ten settings, with 0.41.0's side rooms at their shipped values. */
    public ClubhouseSettings(boolean enabled, List<Integer> origin, int maxMinutes, boolean partyAfter,
                             boolean raceNightAfter, boolean golfAfter, boolean soloFirst, boolean soloAfter,
                             int firstSeconds, boolean boards) {
        this(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, soloFirst, soloAfter, firstSeconds,
                boards, true, KID_GAMES, true, true, true);
    }

    /** These settings with the side rooms {@code arcade} and {@code trophy} on or off (tests). */
    public ClubhouseSettings withRooms(boolean arcade, boolean trophy) {
        // the upstairs room over each follows it here (the tests' shape): the secret room the Trophy Room's, the
        // parlor the Arcade Room's
        return new ClubhouseSettings(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, soloFirst,
                soloAfter, firstSeconds, boards, arcade, arcadeGames, trophy, trophy && secretRoom, arcade && parlor,
                miniDrinkSeconds, remote, remoteDays, stadium, stadiumOrigin);
    }

    /** {@code max_minutes} until 0.85.0. It sent the owner home in the middle of a football game. */
    static final int SHIPPED_ONCE = 30;

    /** The rooms the plan builds, from the switches (0.43.0: the two upstairs too). */
    public ClubhousePlanner.Rooms rooms() {
        return new ClubhousePlanner.Rooms(arcadeRoom, trophyRoom, secretRoom, parlor);
    }

    /**
     * The shipped settings: on, at {@link #ORIGIN}, no time limit, back to the Clubhouse after everything, the
     * courses and golf through it ({@value #FIRST_SECONDS} s), and its boards.
     */
    public static ClubhouseSettings defaults() {
        return new ClubhouseSettings(true, ORIGIN, 0, true, true, true, true, true, FIRST_SECONDS, true, true,
                KID_GAMES, true, true, true);
    }

    /**
     * Read {@code games.clubhouse} over {@code d}; never throws, and a bad value is its shipped one, except
     * {@code origin}: one that can't be read closes the Clubhouse until it is fixed (one WARN,
     * {@link GamesConfig.Node#invalid}). The shipped corner isn't where a server that kept 0.35's spots,
     * or an owner who moved the room, built it: the room would read it as a move and build a second
     * Clubhouse there, leaving the first standing.
     */
    public static ClubhouseSettings parse(GamesConfig.Node n, ClubhouseSettings d) {
        boolean enabled = n.enabled(d.enabled());
        GamesConfig.Node k = lenient(n);
        List<Integer> origin = n.intList("origin", d.origin(), -Regions.MAX_XZ, Regions.MAX_XZ, 3);
        if (origin != d.origin()) {
            int x = Math.floorDiv(origin.get(0), 16) * 16;
            int z = Math.floorDiv(origin.get(2), 16) * 16;
            int y = (int) k.clamp("origin", origin.get(1), Regions.MIN_Y, Regions.MAX_Y - SIZE_Y + 1, false);
            if (x != origin.get(0) || z != origin.get(2)) {
                k.warn(k.key("origin") + " " + origin + " is not on the 16-block grid - using [" + x + ", " + y
                        + ", " + z + "]");
            }
            origin = List.of(x, y, z);
        }
        int maxMinutes = k.whole("max_minutes", d.maxMinutes(), 0, 24 * 60);
        if (maxMinutes == SHIPPED_ONCE) {
            maxMinutes = 0; // it stands in every config.yml older than 0.85.1, and nobody chose it
        }
        boolean partyAfter = k.bool("party_after", d.partyAfter());
        boolean raceNightAfter = k.bool("race_night_after", d.raceNightAfter());
        boolean golfAfter = k.bool("golf_after", d.golfAfter());
        boolean soloFirst = k.bool("solo_first", d.soloFirst());
        boolean soloAfter = k.bool("solo_after", d.soloAfter());
        int firstSeconds = k.whole("first_seconds", d.firstSeconds(), 1, 30);
        boolean boards = k.bool("boards", d.boards());
        GamesConfig.Node arcade = k.child("arcade_room");
        boolean arcadeRoom = arcade.bool("enabled", d.arcadeRoom());
        List<String> arcadeGames = kidGames(arcade, arcade.stringList("games", d.arcadeGames()));
        boolean trophyRoom = k.child("trophy_room").bool("enabled", d.trophyRoom());
        int miniDrink = k.child("trophy_room").whole("mini_drink_seconds", d.miniDrinkSeconds(), MINI_DRINK_MIN,
                MINI_DRINK_MAX);
        boolean secretRoom = k.child("secret_room").bool("enabled", d.secretRoom());
        boolean parlor = k.child("parlor").bool("enabled", d.parlor());
        boolean remote = k.child("parlor").bool("remote", d.remote());
        int remoteDays = k.child("parlor").whole("remote_days", d.remoteDays(), 1, 21);
        GamesConfig.Node there = k.child("parlor");
        List<Integer> stadiumOrigin = there.intList("stadium_origin", d.stadiumOrigin(), -Regions.MAX_XZ, Regions.MAX_XZ, 3);
        if (stadiumOrigin != d.stadiumOrigin()) {
            stadiumOrigin = List.of(Math.floorDiv(stadiumOrigin.get(0), 16) * 16, (int) there.clamp("stadium_origin", stadiumOrigin.get(1),
                    Regions.MIN_Y, Regions.MAX_Y - StadiumPlan.SIZE_Y + 1, false), Math.floorDiv(stadiumOrigin.get(2), 16) * 16);
        }
        return new ClubhouseSettings(enabled, origin, maxMinutes, partyAfter, raceNightAfter, golfAfter, soloFirst,
                soloAfter, firstSeconds, boards, arcadeRoom, arcadeGames, trophyRoom, secretRoom, parlor, miniDrink,
                remote, remoteDays, k.child("parlor").bool("stadium", d.stadium()), stadiumOrigin);
    }

    /**
     * The Arcade Room's list as read: ids lower-cased, each once, at most {@value ClubhousePlanner#CABINETS} (one WARN
     * for the rest). Whether each is a cabinet game (never a game of chance) is checked when the room is drawn, where
     * the games are known ({@code ArcadeRoom#kidSet}).
     */
    static List<String> kidGames(GamesConfig.Node n, List<String> raw) {
        List<String> out = new java.util.ArrayList<>();
        for (String id : raw) {
            String g = id.trim().toLowerCase(java.util.Locale.ROOT);
            if (!g.isEmpty() && !out.contains(g)) {
                out.add(g);
            }
        }
        if (out.size() > ClubhousePlanner.CABINETS) {
            n.warn(n.key("games") + " has " + out.size() + " games; the Arcade Room has " + ClubhousePlanner.CABINETS
                    + " cabinets - using the first " + ClubhousePlanner.CABINETS);
            out = out.subList(0, ClubhousePlanner.CABINETS);
        }
        return List.copyOf(out);
    }

    /**
     * A node over the same values whose junk only WARNs: the value that can't be read falls back to
     * its shipped one, and the Clubhouse stays open.
     */
    private static GamesConfig.Node lenient(GamesConfig.Node n) {
        Map<String, Object> raw = new LinkedHashMap<>();
        for (String key : n.keys()) {
            raw.put(key, n.raw(key));
        }
        String closes = " - " + n.path() + " is off until it is fixed";
        return new GamesConfig.Node(n.path(), raw, line -> n.warn(line.endsWith(closes)
                ? line.substring(0, line.length() - closes.length()) + " - using its shipped value" : line));
    }

    /** The whole box (§1): 32 x 16 x 64 from {@link #origin}, the main room and the side rooms' grown wing. */
    public Box box() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), SIZE_X, SIZE_Y, SIZE_Z);
    }

    /**
     * Plan 17: the whole box with the high Parlor, 32 x {@value #HIGH_Y} x 64: {@link #box} and the rows over it
     * ({@link #loftBox}).
     */
    public Box highBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), SIZE_X, HIGH_Y, SIZE_Z);
    }

    /**
     * Plan 17: the 14 rows over {@link #box} (its whole footprint, 32 x 14 x 64): claimed on their own, once the wing's
     * new rows are. Only the upstairs rises into them; over the main room they stay air.
     */
    public Box loftBox() {
        return Box.sized(origin.get(0), origin.get(1) + SIZE_Y, origin.get(2), SIZE_X, HIGH_Y - SIZE_Y, SIZE_Z);
    }

    /** Plan 19: the tallest box, 32 x {@value #DOME_Y} x 64: {@link #highBox} and the trophy hall's dome over it. */
    public Box domeBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), SIZE_X, DOME_Y, SIZE_Z);
    }

    /**
     * Plan 19: the rows over {@link #highBox} (its whole footprint): claimed on their own, once the loft's rows are. Only
     * the attic's trophy hall rises into them; over everything else they stay air.
     */
    public Box domeRows() {
        return Box.sized(origin.get(0), origin.get(1) + HIGH_Y, origin.get(2), SIZE_X, DOME_Y - HIGH_Y, SIZE_Z);
    }

    /** Mouse Town's box ({@link MouseTown}): right under the house, as wide and as long, claimed on its own. */
    public Box miceBox() {
        return MouseTown.under(mainBox());
    }

    /** Plan 13: the box at its old size, 32 x 16 x 48 (the wing's first 16 rows): a room that can't take its new rows. */
    public Box oldBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), SIZE_X, SIZE_Y, OLD_SIZE_Z);
    }

    /** Plan 13: the 16 rows the wing grew by, south of {@link #annexBox}: claimed on their own. */
    public Box wingBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2) + OLD_SIZE_Z, SIZE_X, SIZE_Y,
                ClubhousePlanner.WING_Z);
    }

    /** The main room's box (0.41.0): the box's first 32 rows, 32 x 16 x 32, what the Clubhouse was before. */
    public Box mainBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2), SIZE_X, SIZE_Y, ClubhousePlanner.MAIN_Z);
    }

    /**
     * The side rooms' first box (0.41.0): the 16 rows south of the main room, claimed on their own then and still (its
     * claim is unchanged by plan 13, whose 16 more rows are {@link #wingBox}).
     */
    public Box annexBox() {
        return Box.sized(origin.get(0), origin.get(1), origin.get(2) + ClubhousePlanner.MAIN_Z, SIZE_X, SIZE_Y,
                ClubhousePlanner.OLD_ANNEX_Z);
    }

    /** Whether the Clubhouse is on after anything at all (for the check's summary). */
    public boolean anyAfter() {
        return partyAfter || raceNightAfter || golfAfter;
    }
}
