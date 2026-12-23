package com.dierks.homecraft.games.gen;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.FeedWriter;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.RestartHold;
import com.dierks.homecraft.games.RewardKind;
import com.dierks.homecraft.games.SkillRewards;
import com.dierks.homecraft.games.arena.ArenaRegions;
import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.arena.FallingFloorsSettings;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseRegions;
import com.dierks.homecraft.games.clubhouse.ClubhouseSettings;
import com.dierks.homecraft.games.event.RaceNight;
import com.dierks.homecraft.games.gen.admin.GenAdmin;
import com.dierks.homecraft.games.gen.api.DailyStars;
import com.dierks.homecraft.games.gen.api.Edition;
import com.dierks.homecraft.games.gen.api.GenBoards;
import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.gen.api.Planner;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.boat.BoatPlanner;
import com.dierks.homecraft.games.gen.dropper.DropperPlanner;
import com.dierks.homecraft.games.gen.engine.BukkitWorldPort;
import com.dierks.homecraft.games.gen.engine.FreshFeed;
import com.dierks.homecraft.games.gen.engine.GenHost;
import com.dierks.homecraft.games.gen.engine.GenRegionGuard;
import com.dierks.homecraft.games.gen.engine.GenService;
import com.dierks.homecraft.games.gen.engine.GenStore;
import com.dierks.homecraft.games.gen.engine.Person;
import com.dierks.homecraft.games.gen.engine.PlannerThread;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.games.gen.engine.WorldPort;
import com.dierks.homecraft.games.gen.golf.GolfPlanner;
import com.dierks.homecraft.games.gen.parkour.ParkourPlanner;
import com.dierks.homecraft.games.gen.rings.RingsPlanner;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Fresh Courses (GEN-SPEC §0, §5.4 and the weekly addendum): parkour in three tiers, Sky Rings, the
 * big golf course and Tiny Golf (and, switched on, the ice boat and the two droppers), built by the plugin itself — a new set every week by default
 * ({@code games.fresh.cadence}: weekly, daily, or every few days), the same for everyone, each with
 * its own board, and 1 to 3 stars per course per set for the weekly Star Chart.
 *
 * <p><b>Why it is a game.</b> Being in {@link com.dierks.homecraft.games.GameCatalog} gives it
 * everything the framework gives a game for free: its {@code games.fresh} block parsed like every
 * other (junk closes only it), its guard (anything it throws switches off only Fresh Courses — and
 * with it the gate, so no generated course opens that nothing vouches for), its tasks and listeners
 * registered and removed with it, a tile, and a line in {@code /hcm games status}. Its id is
 * {@code fresh_courses}; its settings block is {@code games.fresh}.
 *
 * <p><b>What it is not.</b> The courses themselves are ordinary {@code game_courses} rows that Time
 * Trials and Mini Golf run unchanged; this game only builds them and says, through
 * {@link GamesService#generated()}, which of them may be played ({@link GenService}). Its own screen
 * lists the current courses; {@code /hcm play fresh_parkour_tiers} opens the parkour level picker.
 *
 * <p><b>The words follow the cadence.</b> Its tile and rules say "every Monday", "every day" or
 * "every 3 days" as configured ({@link GenCopy}); nothing here says "daily" or "today" on its own.
 *
 * <p>Ships off ({@code games.fresh.enabled: false}): switching it on and {@code /hcm reload} is all
 * the owner does; the first set is up within a few minutes.
 */
public final class DailyCourses implements Game {

    /** Built: the game follows its config switch. */
    static final boolean IMPLEMENTED = true;

    public static final GameSpec<DailySettings> SPEC = new GameSpec<>(Slots.DAILY, GameKind.TRIAL,
            DailySettings.KEYS, DailySettings.defaults(), DailySettings::parse, DailyCourses::new, null);

    /** The rules at the shipped (weekly) cadence, on the tile and the screen ({@link #rules(int, DayOfWeek)}). */
    static final List<String> RULES = rules(Edition.DEFAULT_CADENCE, DayOfWeek.MONDAY);

    private final GameContext ctx;
    private final GenAdmin admin;
    private GenService engine;
    private PlannerThread planner;

    public DailyCourses(GameContext ctx) {
        this.ctx = ctx;
        this.admin = new GenAdmin(() -> engine, log(), this::testPreview);
    }

    // ---- the Game ---------------------------------------------------------------------------------

    @Override
    public String id() {
        return SPEC.id();
    }

    @Override
    public GameKind kind() {
        return SPEC.kind();
    }

    @Override
    public String name() {
        return GenCopy.NAME;
    }

    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_DAILY;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled() && IMPLEMENTED;
    }

    @Override
    public List<String> rules() {
        Edition ed = edition();
        return rules(ed.cadenceDays(), ed.rebuildDay());
    }

    /** The rules for an N-day cadence starting on {@code rebuildDay}: when they change comes first. */
    static List<String> rules(int cadence, DayOfWeek rebuildDay) {
        return List.of(
                GenCopy.schedule(cadence, rebuildDay, null) + ": parkour, Sky Rings and golf.",
                "The same courses for everyone.",
                "Finish for a star, go faster for more!",
                "Fill your Star Chart every week.");
    }

    /** Never today's pick: its courses are picked on their own. */
    @Override
    public boolean featurable() {
        return false;
    }

    @Override
    public ItemStack tile(Player viewer) {
        Edition ed = edition();
        List<String> lore = new ArrayList<>();
        for (String line : rules(ed.cadenceDays(), ed.rebuildDay())) {
            lore.add("&7" + line);
        }
        GenService e = engine;
        if (e != null && e.nextChangeAt() > 0) {
            lore.add(GenCopy.newIn(e.nextChangeAt() - games().clock().nowMillis()));
        }
        lore.add("&eClick to see " + GenCopy.current(ed.cadenceDays()).toLowerCase(java.util.Locale.ROOT));
        return Menus.icon(Material.CLOCK, GenCopy.tile(ed.cadenceDays(), ed.rebuildDay()),
                lore.toArray(new String[0]));
    }

    /** One tile on the Courses tab and one on the Golf tab, both opening the Fresh Courses screen. */
    @Override
    public List<GameTile> tiles(Player viewer) {
        ItemStack icon = tile(viewer);
        return List.of(new GameTile(Tab.COURSES, icon, id(), 0), new GameTile(Tab.GOLF, icon.clone(), id(), 1));
    }

    /** The Fresh Courses screen (the current set). */
    @Override
    public void open(Player player, Runnable back) {
        games().screens().today(player, back);
    }

    /** {@code fresh_parkour_tiers}: the parkour level picker. */
    @Override
    public Collection<Playable> playables() {
        return List.of(new Playable(Slots.DAILY_PARKOUR, "Parkour Levels", this, TokenService.Source.GAMES_DAILY, ""));
    }

    @Override
    public boolean play(Player player, String playableId, Runnable back) {
        if (!Slots.DAILY_PARKOUR.equalsIgnoreCase(playableId == null ? "" : playableId.trim())) {
            return false;
        }
        games().screens().parkourTiers(player, back);
        return true;
    }

    @Override
    public GameAdmin admin() {
        return admin;
    }

    /**
     * The Star Chart (this week's best total, a name only when the feed may show names), and what
     * the archive says (GEN-SPEC-KEEP §8): each live course's {@code fresh} object (its course code
     * and short seed), each Classics slot's {@code classic} window, and {@code freshHistory} for a
     * writer that publishes it ({@link FeedWriter#wantsHistory}: the website's, not a screen's). The
     * courses' own entries are written by Time Trials and Mini Golf; the feed puts these with them.
     */
    @Override
    public void feed(FeedWriter out) {
        Edition ed = edition();
        long week = ed.weekKey(ed.day(games().clock().nowMillis()));
        GamesDao.ScoreRow r = games().scores().record(GenBoards.GAME, GenBoards.week(week), false);
        out.starChart(LocalDate.ofEpochDay(week).toString(), r == null ? null : r.score(),
                r != null && out.showNames() ? holder(r.player()) : null);
        GenService e = engine;
        if (e == null) {
            return;
        }
        out.rule("freshSet", freshSet(ed));
        for (Slots.Def d : Slots.ALL) {
            FreshFeed.Fresh f = e.fresh(d.id());
            if (f != null) {
                out.fresh(d.id(), f);
            }
        }
        for (Slots.Def d : Slots.CLASSICS) {
            FreshFeed.Classic c = e.classic(d.id());
            if (c != null) {
                out.classic(d.id(), c);
            }
        }
        if (out.wantsHistory()) { // only the website's feed: the archive costs two queries a course
            out.freshHistory(e.freshHistory(out.showNames()));
        }
    }

    /**
     * When a new set goes up, for the website's {@code rules.freshSet}: {@code everyDays} (the cadence),
     * {@code at} ({@code "Mon 04:00"} when the sets change on one weekday, that is a cadence of whole
     * weeks; else the time alone, {@code "04:00"}) and {@code zone} ({@code clock.time_zone}).
     */
    static java.util.Map<String, Object> freshSet(Edition ed) {
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("everyDays", ed.cadenceDays());
        String at = String.format(java.util.Locale.ROOT, "%02d:%02d", ed.rollover().getHour(),
                ed.rollover().getMinute());
        if (ed.cadenceDays() % 7 == 0) {
            java.time.DayOfWeek day = ed.rebuildDay() != null ? ed.rebuildDay() : ed.weekStart();
            if (day != null) {
                at = day.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH) + " " + at;
            }
        }
        out.put("at", at);
        out.put("zone", ed.zone().getId());
        return out;
    }

    @Override
    public List<String> statusLines() {
        GenService e = engine;
        return e == null ? List.of("not running") : e.summary();
    }

    /**
     * Start the engine: it reads every live course (all closed until checked), installs itself as
     * the gate, keeps the areas, and checks every live half a tick from now, when the worlds are up.
     */
    @Override
    public void start() {
        stopEngine();
        planner = new PlannerThread();
        engine = new GenService(new LiveHost(planner), planners());
        engine.start();
        GamesService g = games();
        g.generated(engine);
        GenService running = engine;
        GenRegionGuard.register(g, this, running::guardArea, running::wetArea, log());
        // F09/F12: when what the engine emptied or checked is known to be on disk
        g.on(this, org.bukkit.event.world.WorldSaveEvent.class, org.bukkit.event.EventPriority.MONITOR, false,
                e -> running.worldSaved(e.getWorld().getName()));
        g.every(this, 1, 1, running::tick);
        g.every(this, 20, 20, running::check);
        g.later(this, 1, running::worldsReady);
        // "New courses this week!" once per player per set (EXTRAS E2), on the same one-second beat.
        NewCoursesNudge nudge = NewCoursesNudge.live(g, () -> running, this::settings);
        g.every(this, 20, 20, nudge::tickSafely);
    }

    /** Stop the engine; the gate goes with it (the framework already hands out NONE once closed). */
    @Override
    public void stop() {
        stopEngine();
    }

    /** ENG03: how long after a join the engine looks (the saved-state recovery's own look is one tick after it). */
    static final long JOIN_LOOK_TICKS = 3;

    /**
     * ENG03: a moment after a join (after the saved-state recovery has had its turn, which sends anyone with a row
     * home), the engine is asked about the player: if they logged out where Fresh Courses has emptied since, with
     * nothing under them now, it moves them to safety before they fall ({@link GenService#joined}). Not for anyone
     * flying or watching, or in a game or on the way home from one.
     */
    @Override
    public void onJoin(Player player) {
        UUID id = player.getUniqueId();
        games().later(this, JOIN_LOOK_TICKS, () -> {
            Player p = Bukkit.getPlayer(id);
            GenService e = engine;
            if (e == null || p == null || !p.isOnline() || p.isFlying()
                    || p.getGameMode() == org.bukkit.GameMode.SPECTATOR || !games().sessions().home(p)) {
                return;
            }
            Location l = p.getLocation();
            e.joined(new Person(id, p.getName(), l.getWorld() == null ? "" : l.getWorld().getName(), l.getX(),
                    l.getY(), l.getZ(), null, null));
        });
    }

    private void stopEngine() {
        if (engine != null) {
            GenService e = engine;
            engine = null;
            try {
                e.stop();
            } finally {
                games().generated(null); // only Fresh Courses installs one
            }
        }
        if (planner != null) {
            planner.shutdown();
            planner = null;
        }
    }

    // ---- for the course engines and the screens (WP4) ---------------------------------------------

    /** The live settings (read on every use). */
    public DailySettings settings() {
        return ctx.games().settings(SPEC);
    }

    /**
     * The Falling Floors arena's box, one of those Fresh Courses keeps its slots and keep area apart
     * from ({@link #extraBoxes}): as configured ({@code games.falling_floors.origin}), on or off, since
     * its blocks may stand. None when the settings can't be read.
     */
    public static List<Regions.Extra> arenaExtras(FallingFloorsSettings ff) {
        try {
            return ff == null ? List.of() : List.of(new Regions.Extra(ArenaRegions.NAME, ff.box()));
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    /**
     * Every box Fresh Courses keeps its slots and keep area apart from ({@link GenHost#extras}, and
     * {@code /hcm games check}): the Falling Floors arena ({@link #arenaExtras}) and the Clubhouse's
     * generated room ({@link ClubhouseRegions#extras}, {@code games.clubhouse.origin}), each as
     * configured, on or off, since its blocks may stand. A box whose settings can't be read is left out.
     */
    public static List<Regions.Extra> extraBoxes(FallingFloorsSettings ff, ClubhouseSettings clubhouse) {
        List<Regions.Extra> out = new ArrayList<>(arenaExtras(ff));
        out.addAll(ClubhouseRegions.extras(clubhouse)); // WP-CH: the Clubhouse's box
        return List.copyOf(out);
    }

    /**
     * {@link #extraBoxes(FallingFloorsSettings, ClubhouseSettings)}, and The Floor Is Lava's playroom
     * ({@code games.floor_is_lava.origin}) after them, as configured, on or off.
     */
    public static List<Regions.Extra> extraBoxes(FallingFloorsSettings ff, ClubhouseSettings clubhouse,
                                                 com.dierks.homecraft.games.lava.LavaSettings lava) {
        List<Regions.Extra> out = new ArrayList<>(extraBoxes(ff, clubhouse));
        out.addAll(com.dierks.homecraft.games.lava.LavaRegions.extras(lava));
        return List.copyOf(out);
    }

    /**
     * Plan 13: {@link #extraBoxes(FallingFloorsSettings, ClubhouseSettings, com.dierks.homecraft.games.lava.LavaSettings)}
     * with the Clubhouse as far as it may reach ({@link #clubhouseExtras}): its grown wing only where it crowds none
     * of these, so a slot or the keep area its 16 new rows would crowd is never closed by them (the Clubhouse keeps its
     * old size there instead).
     */
    public static List<Regions.Extra> extraBoxes(DailySettings fresh, FallingFloorsSettings ff,
                                                 ClubhouseSettings clubhouse,
                                                 com.dierks.homecraft.games.lava.LavaSettings lava) {
        List<Regions.Extra> out = new ArrayList<>(arenaExtras(ff));
        out.addAll(clubhouseExtras(fresh, ff, clubhouse, lava));
        out.addAll(com.dierks.homecraft.games.lava.LavaRegions.extras(lava));
        return List.copyOf(out);
    }

    /**
     * {@link #extraBoxes(DailySettings, FallingFloorsSettings, ClubhouseSettings, com.dierks.homecraft.games.lava.LavaSettings)}
     * and Rosebell Castle's box ({@code games.castle.origin}) after them, but only where the castle itself fits among all
     * of these ({@link com.dierks.homecraft.games.castle.CastleRegions#extras}): it never closes a neighbour.
     */
    public static List<Regions.Extra> extraBoxes(DailySettings fresh, FallingFloorsSettings ff,
                                                 ClubhouseSettings clubhouse,
                                                 com.dierks.homecraft.games.lava.LavaSettings lava,
                                                 com.dierks.homecraft.games.castle.CastleSettings castle) {
        List<Regions.Extra> out = new ArrayList<>(extraBoxes(fresh, ff, clubhouse, lava));
        out.addAll(com.dierks.homecraft.games.castle.CastleRegions.extras(castle, fresh, ff, clubhouse, lava));
        return List.copyOf(out);
    }

    /**
     * Plan 13: the Clubhouse's box as every other games area keeps apart from it ({@link ClubhouseRegions#reach}):
     * its whole box when its grown wing keeps clear of Fresh Courses ({@code fresh}), the arena and the lava playroom
     * as configured, else its old box. Any of these whose settings can't be read ({@code null}) is left out.
     */
    public static List<Regions.Extra> clubhouseExtras(DailySettings fresh, FallingFloorsSettings ff,
                                                      ClubhouseSettings clubhouse,
                                                      com.dierks.homecraft.games.lava.LavaSettings lava) {
        List<Regions.Extra> others = new ArrayList<>(arenaExtras(ff));
        try {
            others.addAll(lava == null ? List.of() : com.dierks.homecraft.games.lava.LavaRegions.extras(lava));
        } catch (RuntimeException e) {
            // unreadable: nothing to keep apart from
        }
        return ClubhouseRegions.extras(clubhouse, fresh, others);
    }

    /** The running engine, or {@code null} while Fresh Courses is off. */
    public GenService engine() {
        return engine;
    }

    /**
     * {@code /hcm games gen test} (WP-ADM): Time Trials' test run on a preview, inside Time Trials'
     * guard, so anything it throws closes only Time Trials, as a test run from its own command would.
     */
    private void testPreview(Player player, com.dierks.homecraft.games.trial.Course course, Runnable again) {
        GamesService g = games();
        if (!(g.game(TimeTrials.SPEC.id()) instanceof TimeTrials trials) || g.failed(trials)) {
            player.sendMessage(Text.of("&cTime trials are closed right now, so there's nothing to run it with."));
            return;
        }
        g.guard(trials, () -> trials.testPreview(player, course, again));
    }

    /**
     * The schedule: {@code clock.time_zone}, {@code games.fresh.cadence}, {@code rebuild_at},
     * {@code rebuild_day} (the quests' week start when empty), and the quests' week.
     */
    public Edition edition() {
        return settings().edition(games().clock().zone(), weekStart());
    }

    /**
     * Tokens for the first counted finish of {@code slotId} in an edition, at the configured cadence
     * ({@code games.fresh.rewards}: between the daily and weekly tables).
     */
    public int dailyClear(String slotId) {
        GenService e = engine;
        return e != null ? e.dailyClear(slotId) : settings().dailyClear(slotId);
    }

    /**
     * Tokens for the first counted finish of {@code slotId} in an edition of {@code cadence} days:
     * what a finish pays, with the run's own {@code tag.cadence()}, so a layout kept over a cadence
     * change pays by the edition it is.
     */
    public int dailyClear(String slotId, int cadence) {
        GenService e = engine;
        return e != null ? e.dailyClear(slotId, cadence) : settings().dailyClear(slotId, cadence);
    }

    /**
     * The Star Chart goals of the week starting {@code weekKey}: the cadence's goals and tokens
     * ({@code star_goals}), never above 80% of what the week can give, and fixed for the week once
     * the engine has handed them out ({@link GenService#goals}): pay and show only these. With the
     * engine off they are worked out from the settings (nothing generated can be finished then).
     */
    public List<DailyStars.Goal> goals(long weekKey) {
        GenService e = engine;
        if (e != null) {
            return e.goals(weekKey);
        }
        DailySettings st = settings();
        int on = 0;
        for (DailySettings.SlotConfig c : st.slots()) {
            on += c.enabled() && !c.def().endless() ? 1 : 0; // the Endless Dropper gives no stars
        }
        return st.starGoals(DailyStars.weekMax(on, Math.max(1, edition().startsInWeek(weekKey))));
    }

    /**
     * Pay the weekly Star Chart goals a counted run has reached (each goal's own tokens, once a week
     * each, all or nothing under {@code daily_cap}): the course engines call this with what
     * {@code GamesDao.addStars} returned. Every goal the week's total has reached is offered
     * ({@link DailyStars#reached}), so a goal the day's caps held back is paid by a later run that
     * week; its once-a-week ref keeps it from being paid twice.
     *
     * @param weekKey the Star Chart week the run counts in
     * @return the goals paid by this run, smallest first
     */
    public List<Integer> starGoals(Player player, GamesDao.StarsAdded added, long weekKey) {
        if (added == null) {
            return List.of();
        }
        DailySettings st = settings();
        List<DailyStars.Goal> goals = goals(weekKey);
        List<Integer> paid = new ArrayList<>();
        for (int goal : DailyStars.reached(added.weekTotal(), DailyStars.stars(goals))) {
            int tokens = DailyStars.tokens(goals, goal);
            if (tokens > 0 && games().rewards().payWhole(player, this, TokenService.Source.GAMES_DAILY,
                    RewardKind.MILESTONE, SkillRewards.milestoneRef(GenBoards.week(weekKey), goal), tokens,
                    st.dailyCap(), "Star Chart: " + goal + " stars this week", GenCopy.GOAL_LIMIT) > 0) {
                paid.add(goal);
            }
        }
        return paid;
    }

    // ---- helpers ----------------------------------------------------------------------------------

    private GamesService games() {
        return ctx.games();
    }

    private HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    private Logger log() {
        return plugin() == null ? Logger.getLogger("HomeCraftMgmt") : plugin().getLogger();
    }

    private DayOfWeek weekStart() {
        try {
            var quests = plugin() == null ? null : plugin().config().quests();
            if (quests != null && quests.weekStartsOn() != null) {
                return quests.weekStartsOn();
            }
        } catch (RuntimeException e) {
            // the default week
        }
        return DayOfWeek.MONDAY;
    }

    private static String holder(UUID player) {
        try {
            OfflinePlayer p = Bukkit.getOfflinePlayer(player);
            return p.getName() == null ? "someone" : p.getName();
        } catch (RuntimeException e) {
            return "someone";
        }
    }

    /** Every generator's planner, by its id. */
    static Map<String, Planner> planners() {
        Map<String, Planner> out = new LinkedHashMap<>();
        for (Planner p : List.<Planner>of(new ParkourPlanner(), new RingsPlanner(), new GolfPlanner(),
                new BoatPlanner(), new DropperPlanner())) {
            out.put(p.id(), p);
        }
        return out;
    }

    /** The engine's view of the running server. */
    private final class LiveHost implements GenHost {
        private final PlannerThread thread;
        private final Map<String, BukkitWorldPort> ports = new HashMap<>();
        private final Map<String, World> portWorlds = new HashMap<>();
        private GenStore store;

        LiveHost(PlannerThread thread) {
            this.thread = thread;
        }

        @Override
        public long now() {
            return games().clock().nowMillis();
        }

        /** ENG-R3-00: the JVM's start, which a plugin or {@code /hcm} reload doesn't move (the clock is the system's). */
        @Override
        public long bootedAt() {
            return java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime();
        }

        @Override
        public long nanoTime() {
            return System.nanoTime();
        }

        @Override
        public Logger logger() {
            return log();
        }

        @Override
        public DailySettings settings() {
            return DailyCourses.this.settings();
        }

        @Override
        public List<Regions.Extra> extras() {
            List<Regions.Extra> out = new ArrayList<>(extraBoxes(DailyCourses.this.settings(),
                    games().settings(FallingFloors.SPEC), games().settings(Clubhouse.SPEC),
                    games().settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC),
                    games().settings(com.dierks.homecraft.games.castle.Castle.SPEC)));
            out.addAll(Clubhouse.townExtra(games())); // Mouse Town under the Clubhouse, once it stands
            return out;
        }

        @Override
        public RestartHold restartHold() {
            return games().restartHold();
        }

        @Override
        public boolean raceNightOn() {
            // a random Ice Boat week is the Winding Road while Race Night is on (MOUNTAIN-V2-SPEC §5.1, F05)
            return games().settings(RaceNight.SPEC).enabled();
        }

        @Override
        public ZoneId zone() {
            return games().clock().zone();
        }

        @Override
        public DayOfWeek weekStart() {
            return DailyCourses.this.weekStart();
        }

        @Override
        public List<String> gamesWorlds() {
            return games().config().common().worlds();
        }

        @Override
        public int fallDepth() {
            return games().settings(TimeTrials.SPEC).fallDepth();
        }

        @Override
        public WorldPort world(String name) {
            World w = name == null || name.isBlank() ? null : Bukkit.getWorld(name);
            if (w == null) {
                return null;
            }
            String key = w.getName();
            if (portWorlds.get(key) != w) {
                portWorlds.put(key, w);
                ports.put(key, new BukkitWorldPort(plugin(), w));
            }
            return ports.get(key);
        }

        @Override
        public GenStore store() {
            if (store == null) {
                store = GenStore.of(plugin().database());
            }
            return store;
        }

        @Override
        public Executor planner() {
            return thread;
        }

        @Override
        public void coursesChanged(String gameId) {
            games().coursesChanged(gameId);
        }

        @Override
        public List<Person> people() {
            List<Person> out = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                Location l = p.getLocation();
                Session s = games().sessions().session(p);
                out.add(new Person(p.getUniqueId(), p.getName(), l.getWorld() == null ? "" : l.getWorld().getName(),
                        l.getX(), l.getY(), l.getZ(), s == null ? null : s.gameId(), s == null ? null : s.ref()));
            }
            return out;
        }

        @Override
        public boolean anyoneOnline() {
            return !Bukkit.getOnlinePlayers().isEmpty();
        }

        @Override
        public double mspt() {
            return Bukkit.getAverageTickTime();
        }

        @Override
        public void tell(UUID player, String line) {
            Player p = Bukkit.getPlayer(player);
            if (p != null) {
                p.sendMessage(Text.of(line));
            }
        }

        @Override
        public void actionBar(UUID player, String line) {
            Player p = Bukkit.getPlayer(player);
            if (p != null) {
                p.sendActionBar(Text.of(line));
            }
        }

        @Override
        public void endRun(UUID player) {
            Player p = Bukkit.getPlayer(player);
            if (p != null && games().sessions().session(p) != null) {
                games().sessions().leave(p, EndReason.ADMIN);
            }
        }

        @Override
        public void move(UUID player, String world, double x, double y, double z) {
            Player p = Bukkit.getPlayer(player);
            World w = Bukkit.getWorld(world);
            if (p != null && w != null) {
                Location at = p.getLocation();
                p.teleport(new Location(w, x, y, z, at.getYaw(), at.getPitch()));
            }
        }

        @Override
        public boolean playIdTaken(String id) {
            return games().game(id) != null || games().resolve(id) != null;
        }

        @Override
        public String playerName(UUID player) {
            return holder(player);
        }

        /** MOUNTAIN-V21-SPEC D14: the server's own slipperiness of the boat planner's blocks; null on any throw. */
        @Override
        public float[] iceFacts() {
            try {
                return new float[]{Material.PACKED_ICE.getSlipperiness(), Material.ICE.getSlipperiness(),
                        Material.BLUE_ICE.getSlipperiness(), Material.SNOW_BLOCK.getSlipperiness(),
                        Material.SMOOTH_SANDSTONE.getSlipperiness()};
            } catch (RuntimeException | LinkageError e) {
                return null;
            }
        }
    }
}
