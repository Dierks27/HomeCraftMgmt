package com.dierks.homecraft.games;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.world.Session;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.reflect.RecordComponent;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The ordered checks before any play (spec §4.1, R1.10, R3.9). One gate for every game, so no
 * game can forget a limit, and the order is the order a player is told things in:
 * <ol start="0">
 *   <li>in a world session, only that session's game ("Finish your game first"); in the Clubhouse, also the
 *       courses, mini golf and the cabinets (0.38.3), and anything else is "That one isn't played in the
 *       Clubhouse";</li>
 *   <li>{@code games.enabled}, the game's own switch, not failed;</li>
 *   <li>{@code hcm.games.play}, and {@code hcm.games.chance} for a game of chance;</li>
 *   <li>an economy world, a {@code games.worlds} world or a {@code games.play_worlds} world;</li>
 *   <li>games of chance only: Take a break's pause;</li>
 *   <li>games of chance only: the click cooldown (silent);</li>
 *   <li>games of chance only: the game's {@code daily_limit};</li>
 *   <li>games of chance only: the day's token limit (own, parent/admin, server) with this stake;</li>
 *   <li>the balance covers the stake.</li>
 * </ol>
 * Opening a screen runs steps 0-4 ({@link #open}); putting tokens in runs all of them
 * ({@link #check}); putting MORE in mid-round (a Double, a Coin Flip confirm) re-runs 2, 4, 7 and
 * 8 for the extra amount at the moment of the debit ({@link #extra}).
 *
 * <p>Checking never starts the cooldown — a screen may ask the gate whether to light a button as
 * often as it likes. The cooldown starts when tokens actually go in: {@link ChanceRounds} calls
 * {@link #clicked} after every play it settles or opens.
 *
 * <p>If Take a break or today's plays can't be read, a game of chance is refused ("Games of
 * chance are closed right now") rather than let through: it fails closed.
 *
 * <p>A game with one set price in dollars ({@link Game#setPrice()}: The Motherlode, Farm Slots) is played for
 * money only. Tokens are refused outright, and its price is checked as the Parlor checks any amount that is not built
 * from the chips (may play for money here, the day's money limit, the balance), never against the chips' shape.
 */
public final class PlayGate {

    /** The click cooldown never goes below this, whatever {@code games.click_cooldown_ms} says. */
    public static final long COOLDOWN_FLOOR_MS = 250;
    /** Every game. */
    public static final String PERMISSION_PLAY = "hcm.games.play";
    /** Games of chance (and the Scratch Ticket, Crates and token Card Packs). */
    public static final String PERMISSION_CHANCE = Breaks.PERMISSION_CHANCE;

    private final GamesService games;
    /** Player → when tokens last went into a game of chance (the cooldown). */
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public PlayGate(GamesService games) {
        this.games = games;
    }

    /** Steps 0-4: may the player open this game's screen? {@code null} = yes. */
    public Refusal open(Player player, Game game) {
        Refusal r = basics(player, game);
        if (r == null && chance(game)) {
            Breaks.Today today = today(player);
            r = today == null ? Refusal.CHANCE_CLOSED : pause(today);
        }
        return r;
    }

    /** Every step, for putting {@code stake} tokens in. {@code null} = go ahead. */
    public Refusal check(Player player, Game game, int stake) {
        return check(player, game, stake, false);
    }

    /**
     * Every step, for putting {@code stake} in: tokens, or (0.46.0, {@code money}) dollars in the Game Parlor. For
     * money, steps 7 and 8 are the Parlor's own ({@link Parlor#check}: may play for money here, the day's money
     * limit, the balance); everything before them is the same.
     */
    public Refusal check(Player player, Game game, int stake, boolean money) {
        Refusal r = basics(player, game);
        if (r != null) {
            return r;
        }
        if (money) {
            if (!chance(game)) {
                return Parlor.MONEY_CLOSED;
            }
            Breaks.Today today = today(player);
            if (today == null) {
                return Refusal.CHANCE_CLOSED;
            }
            r = pause(today);
            if (r == null) {
                r = cooldown(player);
            }
            if (r == null) {
                r = dailyLimit(player, game);
            }
            if (r != null) {
                return r;
            }
            // A machine's own set price is not the chips' to make; every other money check still runs
            int price = game.setPrice();
            if (price > 0 && stake != price) {
                return Parlor.MONEY_CLOSED;
            }
            return games.parlor().check(player, stake, price <= 0);
        }
        if (game.setPrice() > 0) {
            return Parlor.MONEY_ONLY; // A set-price machine never takes tokens
        }
        if (chance(game)) {
            Breaks.Today today = today(player);
            if (today == null) {
                return Refusal.CHANCE_CLOSED;
            }
            r = pause(today);
            if (r == null) {
                r = cooldown(player);
            }
            if (r == null) {
                r = dailyLimit(player, game);
            }
            if (r == null && today.over(stake)) {
                r = Refusal.personalLimit(today.limit());
            }
            if (r != null) {
                return r;
            }
        }
        return balance(player, stake);
    }

    /** Steps 2, 4, 7 and 8 for {@code extra} more tokens mid-round. {@code null} = go ahead. */
    public Refusal extra(Player player, Game game, int extra) {
        return extra(player, game, extra, false);
    }

    /** {@link #extra(Player, Game, int)}, or (0.46.0, {@code money}) for {@code extra} more dollars in the Parlor. */
    public Refusal extra(Player player, Game game, int extra, boolean money) {
        Refusal r = permission(player, game);
        if (r != null) {
            return r;
        }
        if (money) {
            Breaks.Today today = today(player);
            if (today == null) {
                return Refusal.CHANCE_CLOSED;
            }
            r = pause(today);
            return r != null ? r : games.parlor().check(player, extra, false);
        }
        if (chance(game)) {
            Breaks.Today today = today(player);
            if (today == null) {
                return Refusal.CHANCE_CLOSED;
            }
            r = pause(today);
            if (r == null && today.over(extra)) {
                r = Refusal.personalLimit(today.limit());
            }
            if (r != null) {
                return r;
            }
        }
        return balance(player, extra);
    }

    /**
     * Start the click cooldown: tokens just went into a game of chance. {@link ChanceRounds} does
     * this for every play it settles or opens; a game that moves tokens another way (Coin Flip's
     * two-player flip) calls it itself.
     */
    public void clicked(Player player) {
        if (player != null) {
            lastClick.put(player.getUniqueId(), games.host().clock().nowMillis());
        }
    }

    /** Forget the player's cooldown (they left). */
    void forget(UUID player) {
        lastClick.remove(player);
    }

    /**
     * Whether games may be played in this world: an economy world, a {@code games.worlds} world
     * (the world games' own) or a {@code games.play_worlds} world (a hub, say).
     */
    public boolean worldAllowed(World world) {
        if (world == null) {
            return false;
        }
        if (games.host().economyWorld(world)) {
            return true;
        }
        GamesConfig.Common common = games.config().common();
        return named(common.worlds(), world.getName()) || named(common.playWorlds(), world.getName());
    }

    /**
     * A game's {@code daily_limit} from its live settings (every game of chance's settings record
     * has one), or -1 when it has none.
     */
    public int dailyLimit(Game game) {
        GameSpec<?> spec = games.spec(game.id());
        if (spec == null) {
            return -1;
        }
        Object v = component(games.config().settings(spec), "dailyLimit");
        return v instanceof Integer n ? n : -1;
    }

    // ---- the steps ----------------------------------------------------------------------------

    /** Steps 0-3, every game. */
    private Refusal basics(Player player, Game game) {
        Refusal r = session(player, game);
        if (r == null) {
            r = open(game);
        }
        if (r == null) {
            r = permission(player, game);
        }
        if (r == null) {
            r = world(player);
        }
        return r;
    }

    /** The Clubhouse's game id (pinned to {@code Clubhouse.SPEC} by PlayGateTest). */
    public static final String CLUBHOUSE = "clubhouse";
    /**
     * The course games a Clubhouse visitor may open from its Games item (0.38.3): Time Trials, Fresh Courses
     * and the Weekly Cup (pinned to their specs by PlayGateTest). Their starts hand the visitor out from the
     * Clubhouse; any start with no Clubhouse way still stops at the session's own entry (IN_SESSION). The Floor
     * Is Lava is here too: its cabinet in the Arcade Room, and its tile from the Games item, hand the visitor out
     * to its playroom and bring them back.
     */
    static final Set<String> FROM_CLUBHOUSE = Set.of("trials", "fresh_courses", "cup", "floor_is_lava",
            "kid_races", // 0.54.0: the Arcade Room's own race (the live test found its table refused: "isn't played")
            "kid_bingo", // 0.57.0: the Arcade Room's Picture Bingo, from its cabinet
            "hide_seek", // 0.61.0: Hide and Seek, from its post in the Party Room or its Little ones tile
            "hide_outside", // Hide and Seek outside: whoever asks for it in here goes home for it first
            "group", // 0.68.0: the Play together screen, from the Clubhouse's kit
            "castle"); // Rosebell Castle: its visitor is handed out to it and comes back

    /** The Hub's game id (pinned to {@code Hub.SPEC} by PlayGateTest). */
    public static final String HUB = "hub";
    /**
     * 0.62.0: the games a Hub visitor may open while visiting: the Snowball Fight, played in the Hub itself (pinned to
     * its spec by PlayGateTest). Anything else waits until they leave, as before.
     */
    static final Set<String> FROM_HUB = Set.of("snowball", "group", // 0.68.0: and the Play together screen
            "hide_outside"); // which takes whoever taps it home first

    /**
     * Step 0: a player in a world session may only use that session's game; in the Clubhouse, also the
     * courses, mini golf and the cabinets (0.38.3: courses and golf are handed out from there, a cabinet is
     * played on its screen right there).
     */
    private Refusal session(Player player, Game game) {
        boolean inParlor = games.inParlor(player.getUniqueId());
        Refusal r = session(games.sessions().session(player), game, inParlor);
        if (r == null && chance(game) && !inParlor && games.parlor().onlyHere()) {
            return Parlor.ONLY_HERE; // 0.46.0: the games of chance are the Parlor's while it is there
        }
        return r;
    }

    /** {@link #session(Player, Game)} over the player's session, or {@code null} for none (pure, tested). */
    static Refusal session(Session s, Game game) {
        return session(s, game, false);
    }

    /**
     * {@link #session(Session, Game)}, and (0.43.0) a Clubhouse visitor in the Game Parlor may also open a game of
     * chance there: only there, and every later step (the permission, Take a break, the limits, the cooldown) still
     * runs.
     */
    static Refusal session(Session s, Game game, boolean inParlor) {
        if (s == null || s.gameId().equals(game.id())) {
            return null;
        }
        if (HUB.equals(s.gameId()) && FROM_HUB.contains(game.id())) {
            return null; // 0.62.0: the Snowball Fight is played in the Hub
        }
        if (!CLUBHOUSE.equals(s.gameId())) {
            return Refusal.IN_SESSION;
        }
        if (inParlor && game.kind().chance()) {
            return null;
        }
        return fromClubhouse(game) ? null : Refusal.NOT_IN_CLUBHOUSE;
    }

    /**
     * Whether a Clubhouse visitor may open {@code game} there: the cabinets, mini golf and the course games.
     * Games of luck, Falling Floors and Race Night wait until they leave (one plain line).
     */
    static boolean fromClubhouse(Game game) {
        return game.kind() == GameKind.CABINET || game.kind() == GameKind.GOLF || FROM_CLUBHOUSE.contains(game.id());
    }

    /** Step 1: the games, the game's own switch, and not failed. */
    private Refusal open(Game game) {
        if (games.failed(game)) {
            return Refusal.BROKEN;
        }
        return games.enabled(game) ? null : Refusal.CLOSED;
    }

    /** Step 2: the permissions (never more detail: a parent may have switched it off). */
    private static Refusal permission(Player player, Game game) {
        if (!player.hasPermission(PERMISSION_PLAY)) {
            return Refusal.NO_GAMES;
        }
        return chance(game) && !player.hasPermission(PERMISSION_CHANCE) ? Refusal.NO_CHANCE : null;
    }

    /** Step 3: the world. */
    private Refusal world(Player player) {
        return worldAllowed(player.getWorld()) ? null : Refusal.WORLD;
    }

    /** Step 4: Take a break's pause. */
    private Refusal pause(Breaks.Today today) {
        return today.paused(games.host().clock().nowMillis())
                ? Refusal.paused(Breaks.untilText(games.host().clock(), today.pausedUntil())) : null;
    }

    /** Step 5: the click cooldown, silent. */
    private Refusal cooldown(Player player) {
        Long last = lastClick.get(player.getUniqueId());
        if (last == null) {
            return null;
        }
        long gap = Math.max(COOLDOWN_FLOOR_MS, games.config().common().clickCooldownMs());
        return games.host().clock().nowMillis() - last < gap ? Refusal.SILENT : null;
    }

    /** Step 6: the game's own daily limit, counted from today's rounds. */
    private Refusal dailyLimit(Player player, Game game) {
        int limit = dailyLimit(game);
        if (limit < 0) {
            return null;
        }
        try {
            int plays = games.dao().playsToday(player.getUniqueId(), game.id(), games.host().clock().dayKey());
            return plays >= limit ? Refusal.dailyLimit(game.name()) : null;
        } catch (SQLException e) {
            games.host().logger().log(Level.SEVERE, "Could not count today's " + game.id() + " plays", e);
            return Refusal.CHANCE_CLOSED;
        }
    }

    /** Step 8: the balance. */
    private Refusal balance(Player player, int stake) {
        if (stake <= 0) {
            return null;
        }
        int have = games.host().balance(player.getUniqueId());
        return have < stake ? Refusal.needMore(stake - have) : null;
    }

    private Breaks.Today today(Player player) {
        Breaks breaks = games.breaks();
        return breaks == null ? null : breaks.today(player.getUniqueId());
    }

    private static boolean chance(Game game) {
        return game.kind().chance();
    }

    private static boolean named(List<String> worlds, String name) {
        for (String w : worlds) {
            if (w != null && w.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A record component's value by name ({@code dailyLimit}, {@code stakes}), or {@code null}.
     * Each game's settings record is its own type; the framework reads the few components every
     * game of chance shares by name rather than making every owner implement an interface.
     */
    static Object component(Object record, String name) {
        if (record == null || !record.getClass().isRecord()) {
            return null;
        }
        for (RecordComponent c : record.getClass().getRecordComponents()) {
            if (c.getName().equals(name)) {
                try {
                    return c.getAccessor().invoke(record);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
