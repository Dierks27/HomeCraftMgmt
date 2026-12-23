package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.arcade.TokenService;
import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.FeedWriter;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.games.GameCatalog;
import com.dierks.homecraft.games.GameContext;
import com.dierks.homecraft.games.GameKind;
import com.dierks.homecraft.games.GameSpec;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.GeneratedCourses;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.RewardKind;
import com.dierks.homecraft.games.ScoreResult;
import com.dierks.homecraft.games.Scores;
import com.dierks.homecraft.games.SkillRewards;
import com.dierks.homecraft.games.cup.live.CupLink;
import com.dierks.homecraft.games.gen.api.GenBoards;
import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.dropper.DropMarks;
import com.dierks.homecraft.games.gen.dropper.DropRules;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.games.world.WorldSessions;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.daily.DailyLookup;
import com.dierks.homecraft.gui.games.daily.DailyText;
import com.dierks.homecraft.gui.games.trial.CourseListMenu;
import com.dierks.homecraft.gui.games.trial.CourseMenu;
import com.dierks.homecraft.gui.games.trial.ResultMenu;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.storage.GenMetaDao;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Time Trials (spec §11, R2.15, R3.3, R3.7, R3.10, R3.13): parkour, elytra and boat courses in the
 * Games world, built by admins with {@code /hcm games course} and kept in the database.
 *
 * <p><b>Each course is its own game.</b> It has its own tile on the Courses tab, its own
 * {@code /hcm play} id (a {@link Playable} that pays under its kind's ledger source), its own
 * all-time and weekly boards and its own first-clear reward. This class is the one engine that
 * runs them all; the maths — checkpoints in order, the finish time between two ticks, the fall
 * rule, the speed checks — is in plain classes ({@link Progress}, {@link FairPlay}) that are
 * tested without a server.
 *
 * <p><b>A run.</b> {@code /hcm play <course>} (or Start on the course screen) runs the gate, then
 * a world session takes the player to the start with only the course kit — "Back to checkpoint",
 * rockets and an elytra on an elytra course, a boat of their own on a boat course, and "Leave
 * game". A 3-2-1 countdown holds them still without teleporting them (a player on foot keeps
 * looking around; a boat is held at zero speed), and the clock starts on the tick it ends. Every
 * move is checked as the segment it really is, so a fast one clears each checkpoint it passes
 * through and can't skip one. Going wrong — a fall on a parkour course, a landing or water on an
 * elytra course, getting out of the boat, someone else moving the player, the void — sends the
 * run back to its last checkpoint; the clock keeps running.
 *
 * <p><b>Fair play.</b> The session already keeps the player's things out and their game mode on
 * adventure. On top of it, flying, a changed game mode, any potion effect, or a changed walk speed
 * or movement attribute voids the run the moment it is seen, and at the finish a run quicker than
 * the course's shortest time, or a leg faster than the kind allows (legs a server stall touched
 * aside), doesn't count either. A run whose course changed layout while it ran records nothing
 * (its time belongs to a course that's gone). Test runs record nothing ever.
 *
 * <p><b>The finish.</b> The time goes onto the course's all-time board and this week's board;
 * the player reads the time, their best and the record (with who holds it); the rewards are paid
 * through {@link SkillRewards} — first clear, best this week, course of the week, today's pick —
 * and the session sends them home. Once they're there, a small result screen offers "Play again".
 * 0.38.3: a Start may go through the Clubhouse first, and a solo finish come back to it with the result
 * screen there ({@link ClubSolo}); with the Clubhouse off, everything here is exactly as before.
 *
 * <p>Everything live here — runs, boats — is in memory and cleaned up with the session: boats are
 * never saved with the world, and any left by a crash are swept when the game starts.
 *
 * <p><b>Fresh courses</b> (GEN-SPEC §5, R6, the weekly addendum). Fresh Courses writes its parkour,
 * Sky Rings and ice boat courses as ordinary rows with a {@code gen:} tag, and this engine runs them
 * unchanged; only a few things differ. A generated course is open only while the Fresh Courses
 * engine vouches for its blocks ({@code GamesService#generated()}, the gate), and it comes first on
 * the Courses tab. A finish on the layout before the one now live still counts while that layout
 * stands (the "still standing" rule,
 * {@link FairPlay#stale(Course, int, Course, java.util.function.Predicate)}). Its time goes on that
 * set's own board, it earns stars for the Star Chart, and it pays the first finish of its set
 * instead of the week's best ({@link TrialFinish}). A course recalled into a Classics slot plays on
 * its original set's board. The words follow the cadence ("this week", "today"). And a Sky Rings
 * run's first fall-reset tells the player how to open their wings.
 */
public final class TimeTrials implements Game, com.dierks.homecraft.games.cpu.WorldNpcs.Host {

    /** Built: the game follows its config switch. */
    static final boolean IMPLEMENTED = true;

    public static final GameSpec<TimeTrialsSettings> SPEC = new GameSpec<>("trials", GameKind.TRIAL,
            TimeTrialsSettings.KEYS, TimeTrialsSettings.defaults(), TimeTrialsSettings::parse,
            TimeTrials::new, null);

    /** The countdown: "3", "2", "1" a second apart, then "Go!". */
    static final int COUNTDOWN_TICKS = 60;
    /** The clock on the action bar is redrawn this often. */
    static final int CLOCK_EVERY = 4;
    /** Ticks a quiet checkpoint's line keeps the action bar before the clock line comes back (1.5 s). */
    static final int QUIET_HOLD = 30;
    /** A quiet checkpoint's ping is this loud (a normal one is 0.6). */
    static final float SOFT_PING = 0.3f;
    /** Two send-backs closer than this are one (a double click, one fall seen twice). */
    static final long RESET_GAP = 10;
    /** A held sneak in a boat sends the run back at most this often. */
    static final long DISMOUNT_GAP = 40;
    /** How long the run waits for its own teleport before trying again. */
    static final long WAIT_TICKS = 60;
    /** Moved by someone else and not sent back within this long: send it back now. */
    static final long SUSPEND_TICKS = 20;
    /** Rockets in a hand-built elytra course's kit, back to this many at every checkpoint. */
    static final int ROCKETS = 3;
    /** Sky Rings' word on a ring's title for a glide after it: no rocket. */
    static final String LEG_GLIDE = "glide";
    /** For a climb after it (a white ring above): one rocket, fired early, nose up. */
    static final String LEG_CLIMB = "CLIMB: rocket, nose up";
    /** For a level leg after it: a fast flyer makes it with none, a slow one burns one. */
    static final String LEG_LEVEL = "level: fast or rocket";
    /** Where the elytra kit's rockets go. */
    static final int ROCKET_SLOT = 1;
    /**
     * Ticks the ring guide's arrow stays off a flyer after a command: a player who carries anything can't be moved to
     * another world, and the command may be such a move.
     */
    static final int QUIET_COMMAND = 40;
    /** The result screen waits up to this many checks, this far apart, for the player to be home. */
    static final int RESULT_TRIES = 30;
    static final long RESULT_EVERY = 10;
    /** A teleport this close to the one the run asked for is the run's own. */
    private static final double MATCH = 0.05;
    /** MOUNTAIN-V21-SPEC D18: the snow kicked up where a boat lands off a hop, and off a Big Drop (particles). */
    static final int SNOW_HOP = 6;
    static final int SNOW_BIG = 14;
    /** D18: a run's landings puff snow at most this often (half a second, in nanos). */
    static final long SNOW_EVERY = 500_000_000L;
    /** D18: the puff's spread across the ice and up from it (blocks), and its particles' speed. */
    private static final double SNOW_SPREAD = 0.35;
    private static final double SNOW_RISE = 0.05;
    private static final double SNOW_SPEED = 0.08;
    /** The modifiers ({@link FairPlay#foreign}) the console has noted, as "attribute key": one note each a start. */
    private static final Set<String> MODIFIERS_NOTED = ConcurrentHashMap.newKeySet();

    /** The general rules, shown on the course list. */
    private static final List<String> RULES = List.of(
            "Race from the start to the finish.",
            "Reach every checkpoint in order.",
            "Go wrong and you're back at your last checkpoint.",
            "The clock keeps running, so beat your best time!");

    private final GameContext ctx;
    private final CourseStore store;
    private final CourseAdmin admin;
    /** Player → their run (at most one each: a player is in at most one session). */
    private final Map<UUID, TrialRun> runs = new HashMap<>();
    /** Boat → its rider, so a boat's move finds its run at once. */
    private final Map<UUID, UUID> boats = new HashMap<>();
    /** Every course, read once and again after each edit; {@code null} = read on next use. */
    private List<Course> cache;
    private long lastReadError;
    /** When the last trial tick ran ({@code System.nanoTime()}; 0 = none yet), to see server stalls. */
    private long lastTick;
    /** The Dropper's hooks (EVENTS-DROPPER-SPEC §B.1.7): every dropper rule is in DropperRun. */
    private final DropperHooks drops = new DropperHooks(this);
    // ---- WP-R1: race mode, warm-ups and party races live in their own classes; these are hooks ----
    private final RaceMode race = new RaceMode(this);
    private final Warmups warmups = new Warmups(this);
    private final PartyRaces party = new PartyRaces(this);
    // ---- WP-CH: ride along (one passenger in the back of a boat); its logic is in Riders ----
    private Riders riders = new Riders(RideAlong.live(this));

    /** WP-ADM: an admin's test runs of a Fresh Courses preview ("Play again" plays the preview again). */
    private final PreviewTests previews = new PreviewTests();
    /** Stage 2: the fastest clean solo run on each course since the restart, for the NPC racers' ghosts. */
    private final RunTrails trails = new RunTrails();
    /** Stage 2: NPC players in party races (their lobbies, their racers and their bodies). */
    private final PartyNpcs partyNpcs = new PartyNpcs(this);
    /** Sky Rings: the rings' chunks held while someone flies them. */
    private final RingChunks ringChunks = new RingChunks(RingChunks.server(() -> games().plugin()));
    /** An elytra course's flyer is shown the next ring: its light, and the arrow to it. */
    final RingGuide ringGuide;
    /** MOUNTAIN-V21-SPEC D17: how far Ice Boats really fly off a Mountain Run's drops (it measures, nothing more). */
    private final FlightRecorder flights;
    /** D18: the snow block's data for the landing's puff, made on first use (no server in a test). */
    private BlockData snowData;
    /** D18: a puff failed once and was logged; later failures are quiet. */
    private boolean snowFailed;

    public TimeTrials(GameContext ctx) {
        this(ctx, null);
    }

    /** @param rings what the next ring's lights are put into, or {@code null} for the server (a test has its own) */
    TimeTrials(GameContext ctx, RingGuide.Stage rings) {
        this.ctx = ctx;
        this.ringGuide = new RingGuide(rings == null ? new LiveRingStage(this) : rings);
        this.store = new CourseStore(() -> ctx.games().dao(), line -> log().warning(line));
        this.admin = new CourseAdmin(this);
        this.flights = new FlightRecorder(new FlightStore());
    }

    /**
     * What a finished run showed, for the result screen.
     *
     * @param courseId     the course
     * @param courseName   its name
     * @param ms           the time
     * @param counted      recorded and rewarded
     * @param test         an admin's test run
     * @param reason       why it didn't count (or, for a test, wouldn't have), or {@code null}
     * @param personalBest a new best
     * @param record       a new course record
     * @param best         the player's best on the course after this run, or {@code null}
     * @param earned       tokens paid
     * @param daily        what a Fresh course's run showed besides, or {@code null} (hand-built)
     * @param bonks        a dropper run's bonks (EVENTS-DROPPER-SPEC §B.1.1), or -1 for any other course
     */
    public record Result(String courseId, String courseName, long ms, boolean counted, boolean test, String reason,
                         boolean personalBest, boolean record, Long best, int earned, Daily daily, int bonks) {

        /** A result with no Dropper bonk count (any course but a dropper: {@code bonks} -1). */
        public Result(String courseId, String courseName, long ms, boolean counted, boolean test, String reason,
                      boolean personalBest, boolean record, Long best, int earned, Daily daily) {
            this(courseId, courseName, ms, counted, test, reason, personalBest, record, best, earned, daily, -1);
        }

        /** A Dropper finished in company, past a level or two they were carried along (it has no time). */
        public boolean helped() {
            return !counted && !test && DropperRun.CARRIED.equals(reason);
        }

        /** Whether it was a dropper run (its bonks are counted). */
        public boolean dropper() {
            return bonks >= 0;
        }

        /** A hand-built course's result. */
        public Result(String courseId, String courseName, long ms, boolean counted, boolean test, String reason,
                      boolean personalBest, boolean record, Long best, int earned) {
            this(courseId, courseName, ms, counted, test, reason, personalBest, record, best, earned, null);
        }
    }

    /**
     * What a Fresh course's run showed (GEN-SPEC §5.4).
     *
     * @param board     the set's own board ("this week's best"), which the result screen reads
     * @param stars     the stars it earned (0 when it didn't count)
     * @param weekStars the Star Chart total after it, or -1 when not known
     * @param goldMs    the layout's 3-star time
     * @param silverMs  its 2-star time
     * @param cadence   the words the screen uses ({@link GenCopy#words}): the set's length in days
     *                  ("this week", "today"), or {@link GenCopy#CLASSIC} for a recalled course
     * @param code      the course's code ("HARD-40"), or {@code null}
     * @param cleanNeeded whether the next star needs a run with no bonks ({@link TrialFinish.Summary#cleanNeeded})
     */
    public record Daily(String board, int stars, long weekStars, long goldMs, long silverMs, int cadence,
                        String code, boolean cleanNeeded) {

        /** A set's run whose next star is a matter of time alone. */
        public Daily(String board, int stars, long weekStars, long goldMs, long silverMs, int cadence, String code) {
            this(board, stars, weekStars, goldMs, silverMs, cadence, code, false);
        }

        /** A weekly set with no code (the shape before cadences). */
        public Daily(String board, int stars, long weekStars, long goldMs, long silverMs) {
            this(board, stars, weekStars, goldMs, silverMs, 7, null);
        }
    }

    // ---- the Game ---------------------------------------------------------------------------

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
        return "Time Trials";
    }

    @Override
    public TokenService.Source source() {
        return TokenService.Source.GAMES_PARKOUR;
    }

    @Override
    public boolean configEnabled() {
        return settings().enabled() && IMPLEMENTED;
    }

    @Override
    public List<String> rules() {
        return RULES;
    }

    @Override
    public ItemStack tile(Player viewer) {
        int n = openCourses().size();
        List<String> lore = new ArrayList<>();
        for (String line : RULES.subList(0, 3)) {
            lore.add("&7" + line);
        }
        lore.add("&eClick to see the courses");
        return Menus.icon(Material.FEATHER, "&e" + name() + " &7- " + n + " course" + (n == 1 ? "" : "s"),
                lore.toArray(new String[0]));
    }

    /** The course list. */
    @Override
    public void open(Player player, Runnable back) {
        new CourseListMenu(ctx.plugin(), this, player, back).open(player);
    }

    @Override
    public GameAdmin admin() {
        return admin;
    }

    /** One tile per open course on the Courses tab, easiest first. */
    @Override
    public List<GameTile> tiles(Player viewer) {
        List<Face> faces = faces(viewer);
        List<GameTile> out = new ArrayList<>(faces.size());
        for (int i = 0; i < faces.size(); i++) {
            Face f = faces.get(i);
            out.add(new GameTile(Tab.COURSES, f.item(), f.course(), i));
        }
        return out;
    }

    /** What every open course's tile shows, easiest first, for one build of the Games screen. */
    List<Face> faces(Player viewer) {
        List<Course> open = openCourses();
        return faces(viewer, open, courseOfWeek(open));
    }

    /**
     * What the tiles of {@code courses} show, in order, for one screen build (the Games screen's open
     * courses, a page of the course list): the Weekly Cup is read through one {@link CupLink.Tiles} for
     * all of them (fx2-C #5), so the viewer's hidden-Cup choice and balance are read once a screen, not
     * once a course. Not kept past the build.
     */
    public List<Face> faces(Player viewer, List<Course> courses, String courseOfWeek) {
        CupLink.Tiles cups = CupLink.tiles(games(), viewer); // the Weekly Cup's reads shared by every tile
        List<Face> out = new ArrayList<>(courses.size());
        for (Course c : courses) {
            out.add(face(viewer, c, courseOfWeek, cups));
        }
        return out;
    }

    /**
     * What a course's tile shows before it is an item: its course, icon, NAME, lore, and its glint
     * ({@code null}: none set). Kept apart from the item so a screen's reads can be tested (an item
     * needs a server).
     */
    public record Face(String course, Material icon, String name, List<String> lore, Boolean glint, int number) {

        /** A tile with no number on it. */
        public Face(String course, Material icon, String name, List<String> lore, Boolean glint) {
            this(course, icon, name, lore, glint, 1);
        }

        /** The tile. */
        public ItemStack item() {
            ItemStack i = Menus.icon(icon, name, lore.toArray(new String[0]));
            if (number > 1) {
                i.editMeta(m -> m.setMaxStackSize(64)); // a bucket holds no number of its own
                Menus.count(i, number);
            }
            return glint == null ? i : Menus.glint(i, glint);
        }
    }

    /** Every open course, each paying under its kind's own ledger source. */
    @Override
    public Collection<Playable> playables() {
        List<Playable> out = new ArrayList<>();
        for (Course c : openCourses()) {
            out.add(new Playable(c.id(), c.name(), this, c.kind().source(), c.tier().id()));
        }
        return out;
    }

    /**
     * Start a course. From a screen (there is somewhere to go back to) it opens the course's own
     * screen first — rules, your best, the record, Start; from a command, a sign or an NPC it
     * starts at once.
     */
    @Override
    public boolean play(Player player, String playableId, Runnable back) {
        Course c = openCourse(playableId);
        if (c == null) {
            return false;
        }
        if (back != null) {
            new CourseMenu(ctx.plugin(), this, c, player, back).open(player);
            return true;
        }
        if (warmups.offer(player, c)) { // WP-R1 (D3): "Warm up (3:00)" or "Go straight to the timed run"
            return true;
        }
        return begin(player, c, false);
    }

    /**
     * One {@code /api/arcade} entry per open course: its kind, tier and record (no names unless
     * allowed), and the board behind it for its {@code top} list. A Fresh course's record is its
     * set's board's, with the set's first and last day, cadence, when the next set is due and its
     * star times (never its seed, rev or half; the course code and short seed come from Fresh
     * Courses' own {@code fresh}). A course recalled into a Classics slot has no next set: its
     * {@code classic} window says when it goes.
     */
    @Override
    public void feed(FeedWriter out) {
        TimeTrialsSettings s = settings();
        java.util.Map<String, Object> firstFinish = new java.util.LinkedHashMap<>();
        for (Tier tier : Tier.values()) {
            firstFinish.put(tier.id(), s.firstClearFor(tier.id()));
        }
        java.util.Map<String, Object> rules = new java.util.LinkedHashMap<>();
        rules.put("firstFinish", firstFinish);
        rules.put("dailyCap", s.dailyCap());
        out.rule("trials", rules); // what a course pays, from the settings it pays by
        List<Course> open = new ArrayList<>(openCourses());
        open.sort(Comparator.comparing(Course::id));
        for (Course c : open) {
            if (EndlessScores.is(c)) { // no time and no star times: its board counts levels
                GenTag t = c.gen();
                out.course(c.id(), c.name(), c.kind().id(), c.tier().id(), null, null, null, new FeedWriter.Daily(
                        t.date().toString(), games().generated().nextChangeAt(), null, null, t.cadence(),
                        t.date().plusDays(t.cadence() - 1L).toString()));
                out.board(c.id(), EndlessScores.GAME, EndlessScores.best(t), false, EndlessScores.UNIT);
                continue;
            }
            String board = board(c);
            GamesDao.ScoreRow r = recordOn(board);
            Long ms = r == null ? null : r.score();
            Long at = r == null ? null : r.at();
            String who = r != null && out.showNames() ? holder(r.player()) : null;
            if (c.generated()) {
                GenTag t = c.gen();
                out.course(c.id(), c.name(), c.kind().id(), c.tier().id(), ms, at, who, new FeedWriter.Daily(
                        t.date().toString(), t.recalled() ? 0 : games().generated().nextChangeAt(),
                        t.goldMs() > 0 ? t.goldMs() : null, t.silverMs() > 0 ? t.silverMs() : null, t.cadence(),
                        t.date().plusDays(t.cadence() - 1L).toString()));
            } else {
                out.course(c.id(), c.name(), c.kind().id(), c.tier().id(), ms, at, who);
            }
            out.board(c.id(), id(), board, true, "ms");
        }
    }

    /** Sweep leftover boats, read the courses afresh, and hook the moves, glides and boats. */
    @Override
    public void start() {
        cache = null;
        lastTick = 0;
        WorldEntities.sweep(this);
        GamesService g = games();
        g.on(this, PlayerMoveEvent.class, EventPriority.HIGH, true, this::hold);
        g.on(this, PlayerMoveEvent.class, EventPriority.MONITOR, true, this::moved);
        g.on(this, VehicleMoveEvent.class, EventPriority.MONITOR, false, this::boatMoved);
        g.on(this, PlayerTeleportEvent.class, EventPriority.MONITOR, true, this::teleported);
        g.on(this, EntityToggleGlideEvent.class, EventPriority.MONITOR, true, this::glide);
        g.on(this, VehicleExitEvent.class, EventPriority.MONITOR, false,
                e -> triedToLeave(e.isCancelled(), e.getExited(), e.getVehicle()));
        g.on(this, EntityDismountEvent.class, EventPriority.MONITOR, false,
                e -> triedToLeave(e.isCancelled(), e.getEntity(), e.getDismounted()));
        g.on(this, PlayerCommandPreprocessEvent.class, EventPriority.LOWEST, true,
                e -> ringGuide.quiet(e.getPlayer().getUniqueId(), QUIET_COMMAND));
        g.on(this, EntityDamageEvent.class, EventPriority.MONITOR, false, drops::hurt); // a dropper's bonk
        g.on(this, BlockFromToEvent.class, EventPriority.LOW, true, drops::flow); // a dropper's pools never flow out
        g.every(this, 1, 1, this::tick);
        party.start(); // WP-R1 (D4)
        riders.boarded(this::hadRider); // WP-CH: a run with a rider at any point (#12)
    }

    /** The framework ends the sessions; here the boats go and the runs are forgotten. */
    @Override
    public void stop() {
        race.stop(); // WP-R1
        party.stop();
        dropsTogether.stop();
        riders.stop(); // WP-CH
        for (TrialRun run : new ArrayList<>(runs.values())) {
            Player p = online(run.player); // guarded: never a throw out of a stop (and no server in a test)
            flightsEnd(run, false);
            removeBoat(run, p);
            drops.end(run, p);
        }
        runs.clear();
        ringChunks.releaseAll();
        ringGuide.stop();
        boats.clear();
        cache = null;
        lastTick = 0;
        trails.clear(); // stage 2: recorded runs are memory only
        partyNpcs.clear();
    }

    @Override
    public void onQuit(Player player) {
        party.quit(player); // WP-R1: a disconnect is a DNF, and the party passes on
        race.left(player, EndReason.DISCONNECT);
        warmups.forget(player); // WP-R1 (D3): a warm-up chosen before the quit never carries over
        end(player);
    }

    @Override
    public void onSessionEnd(Player player, EndReason reason) {
        race.left(player, reason); // WP-R1: RaceLink.left
        end(player);
        riders.sessionEnded(player.getUniqueId()); // WP-CH: a driver's rider goes too; a rider's driver carries on
    }

    /** Fell out of the world, or someone else moved the player a little way: back to the last checkpoint. */
    @Override
    public void onVoid(Player player) {
        TrialRun run = runs.get(player.getUniqueId());
        if (run != null && race.onVoid(player, run)) { // WP-R1: a parked racer goes back to the stand
            return;
        }
        if (run != null && run.drop != null && drops.bonk(player, run, DropperRules.Why.VOID)) {
            return; // a dropper's bonk: back to the top of this level
        }
        if (run != null && run.running() && sendBack(player, run, 0)) {
            wingsTip(player, run);
        }
    }

    @Override
    public void onKitUse(Player player, String action, boolean leftClick) {
        TrialRun run = runs.get(player.getUniqueId());
        if (run == null || drops.kit(player, run, action)) {
            return;
        }
        switch (action) {
            case "checkpoint" -> {
                if (run.running()) {
                    sendBack(player, run, RESET_GAP);
                } else if (run.phase == TrialRun.Phase.COUNTDOWN) {
                    player.sendActionBar(Text.of("&7Wait for the countdown."));
                }
            }
            case "firework" -> player.sendActionBar(Text.of("&7Rockets work while you glide."));
            case Warmup.TIMED -> warmups.timed(player, run); // WP-R1 (D3)
            case Warmup.READY -> warmups.ready(player, run);
            default -> {
                // the elytra and anything else: nothing to do
            }
        }
    }

    // ---- courses ----------------------------------------------------------------------------

    /** The live settings (read on every use, never cached across a reload). */
    public TimeTrialsSettings settings() {
        return ctx.games().settings(SPEC);
    }

    /** Every course, open or not, by id. */
    List<Course> courses() {
        if (cache == null) {
            try {
                cache = List.copyOf(store.load());
            } catch (SQLException e) {
                long now = System.currentTimeMillis();
                if (now - lastReadError > 60_000) {
                    lastReadError = now;
                    log().log(Level.SEVERE, "Time trials: could not read the courses", e);
                }
                return List.of();
            }
        }
        return cache;
    }

    /** A course by id (any case), open or not, or {@code null}. */
    public Course course(String id) {
        if (id == null) {
            return null;
        }
        for (Course c : courses()) {
            if (c.id().equalsIgnoreCase(id.trim())) {
                return c;
            }
        }
        return null;
    }

    /**
     * The courses players can play: open, complete, in a Games world and — for a daily course —
     * vouched for by the Fresh Courses engine (the gate, GEN-SPEC R5). Daily courses first, in
     * slot order; then easiest first, then by name.
     */
    public List<Course> openCourses() {
        return open(courses(), this::gamesWorld, games().generated());
    }

    /**
     * {@link #openCourses()} as a pure filter, so a test can hand it the real rows and the real
     * Fresh Courses gate: every course of {@code courses} that is open, complete, in a Games world
     * and, when generated, {@code gate}-vouched, in {@link #sorted} order.
     */
    public static List<Course> open(Collection<Course> courses, Predicate<String> gamesWorld, GeneratedCourses gate) {
        List<Course> out = new ArrayList<>();
        for (Course c : courses) {
            if (c.enabled() && c.ready() && gamesWorld.test(c.world()) && gate.live(c.id(), c.gen())
                    && DropperLayout.problems(c).isEmpty()) { // a malformed dropper never opens
                out.add(c);
            }
        }
        return sorted(out);
    }

    /** Daily courses first, in slot order ({@link Slots#ALL}); then easiest first, then by name, then id. */
    static List<Course> sorted(List<Course> courses) {
        List<Course> out = new ArrayList<>(courses);
        out.sort(Comparator.comparingInt(TimeTrials::dailyOrder).thenComparing((Course c) -> c.tier().ordinal())
                .thenComparing(c -> c.name().toLowerCase(Locale.ROOT)).thenComparing(Course::id));
        return out;
    }

    /** Where a course sorts among the daily ones: its slot's place, after them all when hand-built. */
    private static int dailyOrder(Course c) {
        if (!c.generated()) {
            return Integer.MAX_VALUE;
        }
        int i = Slots.ids().indexOf(c.id());
        return i < 0 ? Slots.ALL.size() : i;
    }

    /**
     * The board a course's times go on: a Fresh course's set board ({@code gfresh:<slot>:<edition>},
     * "this week's best"; a recalled course's is its original set's, with its old records), else its
     * all-time board.
     */
    public static String board(Course c) {
        return c.generated() ? GenBoards.day(c.gen()) : Scores.course(c.id());
    }

    /**
     * What a course's first clear is kept under: its id, or a Fresh course's slot (so a recalled
     * course never adds a first clear beyond its slot's once-ever one).
     */
    public static String firstClearId(Course c) {
        return c.generated() ? c.gen().slot() : c.id();
    }

    /** An open course by id, or {@code null}. */
    public Course openCourse(String id) {
        String now = id == null ? null : Slots.now(id).trim(); // a retired course's successor
        for (Course c : openCourses()) {
            if (now != null && c.id().equalsIgnoreCase(now)) {
                return c;
            }
        }
        return null;
    }

    /** Read the courses again (after an edit). */
    void forget() {
        cache = null;
    }

    @Override
    public void coursesChanged() {
        forget();
    }

    CourseStore store() {
        return store;
    }

    /** Whether {@code world} is listed in {@code games.worlds}. */
    boolean gamesWorld(String world) {
        for (String w : games().config().common().worlds()) {
            if (w != null && w.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Why {@code id} can't name a new course, or {@code null} when it can: course ids share
     * {@code /hcm play} with the games, their other names, the words it keeps for itself and
     * every world game's courses.
     */
    String clash(String id) throws SQLException {
        if (!TrialText.validId(id)) {
            return "A course id is 2-32 lower-case letters, digits or _, starting with a letter.";
        }
        if (GameCatalog.taken(id)) {
            return "'" + id + "' is a game's id, or a word /hcm play keeps for itself.";
        }
        if (TrialText.keptWord(id)) {
            return "'" + id + "' is a word /hcm games feature keeps for itself.";
        }
        if (games().game(id) != null) {
            return "'" + id + "' is another name for a game.";
        }
        if (store.taken(id)) {
            return "There's already a course called '" + id + "'.";
        }
        if (games().resolve(id) != null) {
            return "'" + id + "' already opens something with /hcm play.";
        }
        return null;
    }

    /** This week's course among the open ones: the pinned one, or the week's pick. */
    public String courseOfWeek() {
        return courseOfWeek(openCourses());
    }

    private String courseOfWeek(List<Course> open) {
        List<String> ids = new ArrayList<>();
        String pinned = null;
        for (Course c : open) {
            if (EndlessScores.is(c)) {
                continue; // it has no finish to pay for
            }
            ids.add(c.id());
            if (c.pinned()) {
                pinned = c.id();
            }
        }
        return CourseOfWeek.pick(ids, weekKey(), pinned);
    }

    /** Whether {@code courseId} is today's featured pick: by its own id, or the whole game pinned. */
    public boolean featured(String courseId) {
        return featured(games().featured()::isFeatured, courseId);
    }

    /**
     * Whether {@code courseId} is today's pick, asking {@code isFeatured} about a play id: the
     * course by its own id, or every course when the game itself ({@code trials}) is the pick.
     */
    static boolean featured(Predicate<String> isFeatured, String courseId) {
        return isFeatured.test(courseId) || isFeatured.test(SPEC.id());
    }

    /** This week's key (the same week as the weekly quests, {@code DailyLookup.weekStart}: the Clubhouse's boards too). */
    long weekKey() {
        // the framework's clock: the plugin's, live
        return games().clock().weekKey(com.dierks.homecraft.gui.games.daily.DailyLookup.weekStart(ctx.plugin()));
    }

    private long today() {
        return games().clock().dayKey();
    }

    // ---- what the screens show --------------------------------------------------------------

    /** A course's tile: "River Run (Boat · Medium) - best 1:02.3", its rules, the record, what it pays. */
    public ItemStack courseTile(Player viewer, Course c, String courseOfWeek) {
        return face(viewer, c, courseOfWeek, CupLink.tiles(games(), viewer)).item();
    }

    /**
     * What {@link #courseTile(Player, Course, String)} shows, with the Weekly Cup read through
     * {@code cups}, one {@link CupLink.Tiles} for every tile of a screen (fx2-C #5).
     */
    private Face face(Player viewer, Course c, String courseOfWeek, CupLink.Tiles cups) {
        if (c.generated()) {
            return dailyFace(viewer, c, courseOfWeek, cups);
        }
        Long best = best(viewer, c.id());
        GamesDao.ScoreRow record = record(c.id());
        List<String> lore = new ArrayList<>();
        for (String line : rulesFor(c)) {
            lore.add("&7" + line);
        }
        lore.add(recordLine(record, viewer));
        int first = firstClear(c);
        if (first > 0 && !firstClearDone(viewer, c)) {
            lore.add("&7First finish: &6" + TrialText.tokens(first));
        }
        if (c.id().equals(courseOfWeek)) {
            lore.add("&6★ Course of the week");
        }
        CupLink.Tile cup = cups.tile(c); // Weekly Cup: read once for the lore and the NAME
        lore.addAll(cup.lines());
        lore.add("&eClick to play");
        return new Face(c.id(), icon(c.kind()), "&e" + c.name() + " &7(" + TrialText.label(c) + ") &7- "
                + (c.kind() == TrialKind.DROPPER ? TrialText.levels(DropperLayout.levels(c)) + " · " : "") // a kept dropper
                + (best == null ? "no time yet" : "best " + TrialText.time(best)) + cup.suffix(), lore, null);
    }

    /**
     * A Fresh course's tile (GEN-SPEC §5.4): "&amp;aEasy Parkour &amp;7- ★★☆ &amp;a(new this week)
     * &amp;8· &amp;7Course code EASY-4", its star times, your best and the set's best, and what its
     * first finish in the set pays. A course recalled into a Classics slot says it is a classic:
     * "&amp;6Classic: Hard Parkour (week of 5 Oct)", its code and that its old records are the ones
     * to beat.
     */
    private Face dailyFace(Player viewer, Course c, String courseOfWeek, CupLink.Tiles cups) {
        if (EndlessScores.is(c)) {
            return endlessFace(viewer, c);
        }
        GenTag t = c.gen();
        GamesService g = games();
        int cadence = GenCopy.words(t); // a Classic's board holds its original set's times: no "this week"
        int stars = DailyLookup.stars(g, viewer.getUniqueId(), t);
        String code = DailyLookup.code(g, t);
        List<String> lore = new ArrayList<>();
        if (t.recalled()) {
            lore.add("&7Its old records are the ones to beat.");
        } else {
            lore.add("&7" + GenCopy.schedule(cadence, DailyLookup.edition(g).rebuildDay(), null) + ".");
        }
        for (String line : rulesFor(c)) {
            lore.add("&7" + line);
        }
        lore.add(DailyText.starTimes(t.goldMs(), t.silverMs()));
        String board = board(c);
        Long best = bestOn(viewer, board);
        lore.add(DailyText.yourBest(cadence, best == null ? null : TrialText.time(best)));
        lore.add(setBestLine(recordOn(board), viewer, cadence));
        String first = DailyText.firstFinish(cadence, DailyLookup.freshClear(g, t),
                DailyLookup.freshClearPaid(g, viewer.getUniqueId(), id(), t));
        if (first != null) {
            lore.add(first);
        }
        if (c.id().equals(courseOfWeek)) {
            lore.add("&6★ Course of the week");
        }
        CupLink.Tile cup = cups.tile(c); // Weekly Cup: read once for the lore and the NAME
        lore.addAll(cup.lines());
        lore.add("&eClick to play");
        String fact = tileFact(c, cadence, stars);
        String name = t.recalled() ? "&6" + classicName(t, c.name()) + " &7- " + fact
                : DailyText.tabName(Slots.past(t.slot()), c.name(), fact, DailyLookup.current(g, t.slot()), cadence);
        return new Face(c.id(), icon(c), name + DailyLookup.codeSuffix(code) + cup.suffix(), lore, stars >= 3,
                DropperLook.number(c.id(), 0));
    }

    /** The Endless Dropper's tile: how deep the viewer has been, on it and in its NAME, and the records as levels. */
    private Face endlessFace(Player viewer, Course c) {
        GenTag t = c.gen();
        EndlessRecords r = EndlessRecords.read(games(), viewer.getUniqueId(), t);
        List<String> lore = new ArrayList<>();
        for (String line : rulesFor(c)) {
            lore.add("&7" + line);
        }
        lore.addAll(r.lines(t.cadence(), viewer.getUniqueId(), this::holder));
        lore.add("&eClick to play");
        String name = DailyText.tabName(Slots.past(t.slot()), c.name(), r.deepest() > 0 ? EndlessScores.level(r.deepest())
                : "how deep can you get?", DailyLookup.current(games(), t.slot()), t.cadence());
        return new Face(c.id(), icon(c), name + DailyLookup.codeSuffix(DailyLookup.code(games(), t)), lore, true,
                DropperLook.number(c.id(), r.deepest()));
    }

    /**
     * The key fact in a Fresh course's Courses-tab NAME, before the Weekly Cup's and the code's tails
     * (Bedrock shows lore only on tap-and-hold): a Dropper's levels ("3 levels · ★★☆", EVENTS-DROPPER-SPEC
     * §B.1.8), the Ice Boat Mountain Run's drops ("5 drops · ★★☆", COURSE-VARIETY-SPEC §5.2), then the
     * player's stars in this set, or that they have no time in it yet. A flat loop, a kept course and any
     * other trial say their stars alone, as they always did. Pure, so the NAME is pinned without a server.
     *
     * @param cadence the set's cadence words ({@link GenCopy#words})
     * @param stars   the player's best stars on it in this set (0 = none yet)
     */
    static String tileFact(Course c, int cadence, int stars) {
        return (c.kind() == TrialKind.DROPPER ? DailyText.levels(DropperLayout.levels(c)) + " · " : BoatHype.fact(c))
                + DailyText.trialFact(cadence, stars);
    }

    /**
     * A recalled course's full name from its tag ("Classic: Hard Parkour (week of 5 Oct)", with
     * "(re-made)" when its row says so): the row's name may be cut to fit.
     */
    public static String classicName(GenTag t, String rowName) {
        Slots.Def d = Slots.past(t.slot());
        return GenCopy.classicName(d == null ? rowName : GenCopy.slotName(d, t.cadence()), t.cadence(), t.day(),
                rowName != null && rowName.contains("(re-made)"));
    }

    /**
     * "&amp;7This week's best: 0:58.1 by Alex" on a Fresh course, or that nobody has finished it yet
     * in this set (the words follow the set's cadence).
     */
    public String setBestLine(GamesDao.ScoreRow record, Player viewer, int cadence) {
        if (record == null) {
            return DailyText.setBest(cadence, null, null, false);
        }
        boolean yours = viewer != null && viewer.getUniqueId().equals(record.player());
        return DailyText.setBest(cadence, TrialText.time(record.score()), yours ? null : holder(record.player()),
                yours);
    }

    /** "&amp;7Record: 0:58.1 by Alex", or that there isn't one yet. */
    public String recordLine(GamesDao.ScoreRow record, Player viewer) {
        if (record == null) {
            return "&7No record yet - set one!";
        }
        boolean yours = viewer != null && viewer.getUniqueId().equals(record.player());
        return "&7Record: &f" + TrialText.time(record.score())
                + (yours ? " &7(yours)" : " &7by &f" + holder(record.player()));
    }

    /** The item course {@code c} shows: a Fresh Dropper its own ({@link DropperLook}), else its kind's. */
    public static Material icon(Course c) {
        return DropperLook.plain(c.id(), icon(c.kind()));
    }

    /** The item a kind of course shows. */
    public static Material icon(TrialKind kind) {
        return switch (kind) {
            case PARKOUR -> Material.FEATHER;
            case ELYTRA -> Material.ELYTRA;
            case BOAT -> Material.OAK_BOAT;
            case DROPPER -> Material.WATER_BUCKET;
        };
    }

    /** The player's best time on a course (a Fresh course: on its set's board), or {@code null}. */
    public Long best(Player player, String courseId) {
        Course c = course(courseId);
        return bestOn(player, c == null ? Scores.course(courseId) : board(c));
    }

    /** The course record (a Fresh course: its set's best), or {@code null}. */
    public GamesDao.ScoreRow record(String courseId) {
        Course c = course(courseId);
        return recordOn(c == null ? Scores.course(courseId) : board(c));
    }

    /** The player's best time on one board, or {@code null}. */
    public Long bestOn(Player player, String board) {
        return games().scores().best(player.getUniqueId(), id(), board);
    }

    /** The best time on one board, or {@code null}. */
    public GamesDao.ScoreRow recordOn(String board) {
        return games().scores().record(id(), board, true);
    }

    /** This week's best on a course, or {@code null}. */
    public GamesDao.ScoreRow weekRecord(String courseId) {
        return games().scores().record(id(), Scores.week(courseId, weekKey()), true);
    }

    /** A record holder's name (names are fine in game), or "someone". */
    public String holder(UUID player) {
        try {
            OfflinePlayer p = Bukkit.getOfflinePlayer(player);
            String name = p.getName();
            return name == null ? "someone" : name;
        } catch (RuntimeException e) {
            return "someone";
        }
    }

    /** The first-clear reward for a course's tier. */
    public int firstClear(Course c) {
        return settings().firstClearFor(c.tier().id());
    }

    /** Whether the player has had a course's first-clear reward (a Fresh course's: its slot's). */
    public boolean firstClearDone(Player player, Course c) {
        try {
            return games().dao().rewardPaid(player.getUniqueId(), id(), RewardKind.FIRST_CLEAR,
                    SkillRewards.firstClearRef(firstClearId(c)));
        } catch (SQLException e) {
            log().warning("Could not read time-trial rewards: " + e.getMessage());
            return false;
        }
    }

    /** The server-wide featured bonus. */
    public int featuredBonus() {
        return games().config().common().featuredBonus();
    }

    /** A course's all-time board (a Fresh course: its set's board). */
    public void showScores(Player player, String courseId, Runnable back) {
        Course c = course(courseId);
        if (EndlessScores.is(c)) {
            games().screens().scores(player, this, EndlessScores.best(c.gen()), false, back);
            return;
        }
        games().screens().scores(player, this, c == null ? Scores.course(courseId) : board(c), true, back);
    }

    /** The live Fresh Courses gate and figures ({@code GamesService#generated()}). */
    public GeneratedCourses generated() {
        return games().generated();
    }

    /** Whether the player is back from their last world game (a "Play again" waits for this). */
    public boolean home(Player player) {
        return sessions().home(player);
    }

    /** Start from the course screen: the gate, then the run. */
    public void startFromScreen(Player player, String courseId) {
        Refusal r = games().canOpen(player, this);
        if (r != null) {
            games().tell(player, r);
            return;
        }
        Course c = openCourse(courseId);
        if (c == null) {
            games().tell(player, Refusal.of("That course is closed right now."));
            return;
        }
        if (warmups.offer(player, c)) { // WP-R1 (D3)
            return;
        }
        begin(player, c, false);
    }

    /** "Play again" on the result screen: the same course (a test again, for a test). */
    public void again(Player player, Result result) {
        if (result.test()) {
            Runnable preview = previews.again(player.getUniqueId()); // WP-ADM: a preview's test, again
            if (preview != null && player.hasPermission("hcm.games.admin")) {
                preview.run();
                return;
            }
            Course c = course(result.courseId());
            if (c != null && player.hasPermission("hcm.games.admin")) {
                startTest(player, c);
            }
            return;
        }
        games().open(player, result.courseId(), null);
    }

    /**
     * 0.38.3: the Clubhouse's Go now (or its countdown) for a course: the gate again, the course, the warm-up
     * choice carried across the trip, then the start (from the Clubhouse now: a hand-out).
     */
    public void fromLobby(Player player, String courseId, boolean warmUp) {
        Course c = openCourse(courseId);
        if (c == null) {
            games().tell(player, Refusal.of("That course is closed right now."));
            return;
        }
        Refusal r = games().canOpen(player, this);
        if (r != null) {
            games().tell(player, r);
            return;
        }
        if (warmUp && Warmup.offered(settings(), false, c.kind())) {
            warmups.want(player.getUniqueId(), c.id());
        }
        begin(player, c, false);
    }

    /** Whether "Play again" is lit: home, or in the Clubhouse (handed out from there, 0.38.3). */
    public boolean playAgainReady(Player player) {
        return home(player) || inClubhouse(player);
    }

    /** Whether the player is in the Clubhouse now (0.38.3: the result screen's way out reads "Back to the courses"). */
    public boolean inClubhouse(Player player) {
        return player != null && ClubSolo.inClubhouse(games(), player.getUniqueId());
    }

    /**
     * 0.38.3: Leave game partway through a run that was handed out from the Clubhouse goes back there (the
     * session kept, handed to the Clubhouse); any other run ends, and home, as always.
     */
    @Override
    public boolean onLeaveItem(Player player) {
        TrialRun run = runs.get(player.getUniqueId());
        return run != null && ClubSolo.leftToClub(this, player, run);
    }

    // ---- starting a run -----------------------------------------------------------------------

    /** An admin's test run: any complete course, open or not; records nothing. */
    void startTest(Player player, Course c) {
        previews.forget(player.getUniqueId()); // WP-ADM: "Play again" is this course's now
        if (!games().enabled(this)) {
            player.sendMessage(Text.of("&cTime trials are closed &7- games.enabled and games.trials.enabled must be on."));
            return;
        }
        Refusal r = games().canOpen(player, this);
        if (r != null) {
            games().tell(player, r);
            return;
        }
        List<String> problems = c.problems(games().config().common().worlds());
        if (!problems.isEmpty()) {
            player.sendMessage(Text.of("&cCan't test " + c.id() + " yet: &7" + String.join("; ", problems)));
            return;
        }
        begin(player, c, true);
    }

    /**
     * WP-ADM ({@code /hcm games gen test}): an admin's test run on a Fresh Courses preview, a course
     * with no row that stands in its slot's spare half. The same test run as any other (its start,
     * checkpoints, finish, clock and kit, the Dropper's practice drop offered), recording nothing;
     * "Play again" runs {@code again}.
     */
    public void testPreview(Player player, Course preview, Runnable again) {
        startTest(player, preview);
        previews.started(player.getUniqueId(), again);
    }

    /** Take the player to the course's start in a world session; the run begins when they're in. */
    boolean begin(Player player, Course course, boolean test) {
        World world = course.ready() ? Bukkit.getWorld(course.world()) : null;
        if (world == null) {
            games().tell(player, Refusal.of("That course isn't ready right now."));
            warmups.forget(player);
            return false;
        }
        if (race.refuseSolo(player, course.id())) { // WP-R1: a course held for a race
            warmups.forget(player);
            return false;
        }
        Boolean viaClub = ClubSolo.begin(this, player, course, test); // 0.38.3: from, or through, the Clubhouse
        if (viaClub != null) {
            if (!viaClub) {
                warmups.forget(player);
            }
            return viaClub;
        }
        Course.Spot s = course.start();
        Location start = new Location(world, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
        boolean in = sessions().enter(player, this, course.id(), start, p -> ready(p, course, test));
        if (!in) {
            warmups.forget(player);
        }
        return in;
    }

    /**
     * 0.68.0, a drop together: straight to the Dropper's first ledge, from home (a session of their own) or from the
     * Clubhouse (a hand-out), never through the Clubhouse's waiting room, a warm-up choice or a practice drop. The
     * run made there joins the group's drop ({@link DropsTogether#take}). False (told why) when they can't come.
     */
    boolean beginTogether(Player player, Course course) {
        World world = course.ready() ? Bukkit.getWorld(course.world()) : null;
        if (world == null) {
            games().tell(player, Refusal.of("That course isn't ready right now."));
            return false;
        }
        if (race.refuseSolo(player, course.id())) {
            return false;
        }
        warmups.forget(player);
        com.dierks.homecraft.games.clubhouse.ClubDoor club = com.dierks.homecraft.games.clubhouse.Clubhouse.door(games());
        if (club != null && club.seatable(player.getUniqueId())) {
            Refusal r = ClubSolo.seat(club, player, this, course.id(), course.world(), () -> sessions().entryRefusal(this),
                    q -> readyFromClub(q, course));
            if (r != null) {
                games().tell(player, r);
                return false;
            }
            return true;
        }
        Course.Spot s = course.start();
        Location start = new Location(world, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
        return sessions().enter(player, this, course.id(), start, p -> ready(p, course, false));
    }

    /** The Dropper's group mode (0.68.0). */
    public DropsTogether dropsTogether() {
        return dropsTogether;
    }

    private final DropsTogether dropsTogether = new DropsTogether(this);

    /** In, saved, cleared: the kit, the boat, and the countdown. */
    private void ready(Player p, Course course, boolean test) {
        end(p);
        TrialRun run = new TrialRun(p.getUniqueId(), course, test, COUNTDOWN_TICKS + 1);
        run.together = dropsTogether.take(p.getUniqueId());
        runs.put(p.getUniqueId(), run);
        loadSplits(run); // 0.38.4
        arm(p, run, true);
    }

    /**
     * 0.38.4: the player's best run's checkpoint times on this layout ({@link Splits}), for the checkpoint line's
     * "+0.4 s": one indexed row on the main thread, as {@link #best} is; a read that fails leaves the run without
     * them (a split is decoration).
     */
    private void loadSplits(TrialRun run) {
        try {
            run.bestSplits = games().dao().splits(run.player, run.course.id(), run.layout);
        } catch (SQLException e) {
            log().fine("Could not read " + run.player + "'s splits on " + run.course.id() + ": " + e.getMessage());
        }
    }

    /**
     * 0.38.3: the run for a player just handed over from the Clubhouse ({@link ClubSolo#seat}): made first, then
     * the run's own teleport to the start (a boat is seated there by its re-seat, as a race seat's is), then
     * {@link #ready}'s kit, lines, Dropper and warm-up. False when the teleport couldn't be made: the run is
     * forgotten, and the caller hands them back to the Clubhouse.
     */
    boolean readyFromClub(Player p, Course course) {
        end(p);
        TrialRun run = new TrialRun(p.getUniqueId(), course, false, COUNTDOWN_TICKS + 1);
        run.fromClub = true;
        run.together = dropsTogether.take(p.getUniqueId());
        runs.put(p.getUniqueId(), run);
        loadSplits(run); // 0.38.4
        Location start = backTo(run, -1);
        run.lastReset = Bukkit.getCurrentTick(); // arms the countdown's hold: sent again if the move never lands
        if (start == null || !move(p, run, start)) {
            end(p);
            return false;
        }
        arm(p, run, false);
        return true;
    }

    /**
     * A new run's kit, its boat (seated where the player stands when {@code seatHere}; a hand-out's re-seat
     * seats it at the start), its lines, the Dropper's offer and the warm-up chosen.
     */
    private void arm(Player p, TrialRun run, boolean seatHere) {
        Course course = run.course;
        boolean test = run.test;
        giveKit(p, course, run.fromClub);
        ringChunks.arm(p.getUniqueId(), course); // Sky Rings: its rings in memory before they come into view
        p.setFallDistance(0f);
        if (course.kind() == TrialKind.BOAT && seatHere) {
            seat(p, run, p.getLocation());
        }
        p.sendMessage(Text.of("&b" + course.name() + " &7(" + TrialText.label(course) + ")"
                + (test ? " &d- test run: nothing is recorded" : "")));
        int n = course.checkpoints().size();
        p.sendMessage(Text.of(EndlessScores.is(course) ? DropperText.ENDLESS_READY
                : course.kind() == TrialKind.DROPPER ? DropperText.ready(DropperLayout.levels(course))
                : n == 0 ? "&7Get to the finish. Ready..."
                : course.elytra() != null ? ringsReady(course)
                : "&7Reach " + TrialText.checkpoints(n) + " in order, then the finish. Ready..."));
        if (course.kind() == TrialKind.DROPPER) {
            run.drop = drops.start(p, run); // not collidable, and the practice drop's offer
        }
        warmups.begin(p, run); // WP-R1 (D3): the warm-up chosen, if any (never on a Dropper)
    }

    /**
     * The course kit; {@code fromClub} (0.38.3) says under Leave game where its second click goes (back to the
     * Clubhouse for a run handed out from it, else home: {@code ClubhouseText.leaveLore}).
     */
    void giveKit(Player p, Course course, boolean fromClub) {
        TrialKind kind = course.kind();
        if (kind == TrialKind.DROPPER) {
            drops.giveKit(p, DropperRun.Kit.DROP, fromClub);
            return;
        }
        // a race seat or a Clubhouse hand-out gives this kit mid-session: every item goes in with
        // KitItems.put, over nothing that arrived meanwhile (final gate #16)
        PlayerInventory inv = p.getInventory();
        KitItems.put(inv, 0, KitItems.item(this, "checkpoint", Material.RECOVERY_COMPASS, "&eBack to checkpoint",
                "&7Takes you back to your last checkpoint.", "&7The clock keeps running."));
        if (kind == TrialKind.ELYTRA) {
            KitItems.put(inv, ROCKET_SLOT, rockets(course, kitRockets(course)));
            ItemStack wings = KitItems.item(this, "elytra", Material.ELYTRA, "&bElytra", "&7Glide through the rings.");
            ItemMeta meta = wings.getItemMeta();
            if (meta != null) {
                meta.setUnbreakable(true);
                wings.setItemMeta(meta);
            }
            KitItems.put(inv, KitItems.CHESTPLATE, wings);
        }
        KitItems.put(inv, 8, KitItems.item(this, "leave", Material.OAK_DOOR, "&cLeave game",
                com.dierks.homecraft.games.clubhouse.ClubhouseText.leaveLore(fromClub)));
        inv.setHeldItemSlot(0);
    }

    /** {@code amount} of the kit's rockets, with {@code course}'s lore. */
    private ItemStack rockets(Course course, int amount) {
        ItemStack r = KitItems.item(this, "firework", Material.FIREWORK_ROCKET, "&6Rockets &7- click while gliding",
                rocketLore(course).toArray(new String[0]));
        r.setAmount(amount);
        return r;
    }

    /**
     * The rockets a run starts with: Sky Rings' budget for the whole course, else {@value #ROCKETS} (a hand-built
     * elytra course, which fills them back at every ring).
     */
    static int kitRockets(Course course) {
        return course.elytra() != null ? course.elytra().rockets() : ROCKETS;
    }

    /** The rocket stack's lore: Sky Rings says it is all there is; a hand-built course that it comes back. */
    static List<String> rocketLore(Course course) {
        if (course.elytra() != null) {
            return List.of("&7" + course.elytra().rockets() + " for the whole course.", "&7No refills at the rings.",
                    "&7Back to checkpoint gives you only what you still need.");
        }
        return List.of("&7A boost while you glide.", "&7Back to " + ROCKETS + " at every ring.");
    }

    /**
     * The rockets every timed run starts on, whatever came before it: Sky Rings' whole budget; 0 elsewhere (a
     * hand-built elytra course fills them back at every ring, and the other kinds have none).
     */
    static int goRockets(Course course) {
        return course.kind() == TrialKind.ELYTRA && course.elytra() != null ? kitRockets(course) : 0;
    }

    /**
     * Sky Rings: the stack back to the whole budget ({@link #goRockets}) as a timed run starts, so nothing spent
     * before it carries in: a warm-up's flying and its resets' top-ups, a race's grid, the last race of a Race
     * Night. Called back at the start for the 3-2-1 ({@link #toStart}), at a race's re-grid
     * ({@code RaceMode.regrid}) and at every Go, solo or raced. Nothing on any other course.
     */
    void fullRockets(Player p, Course course) {
        topUp(p, course, goRockets(course));
    }

    /** Whether reaching a ring fills the rockets back: only on an elytra course without Sky Rings' budget. */
    static boolean refillsAtRings(Course course) {
        return course.kind() == TrialKind.ELYTRA && course.elytra() == null;
    }

    /**
     * What going back to checkpoint {@code last} (-1 = the start) tops Sky Rings' rockets up to: what the rest
     * of the course still needs from there ({@code need[last + 1]}), never above it; 0 without a budget.
     */
    static int topUpTo(Course course, int last) {
        Course.Elytra e = course.elytra();
        if (e == null || e.need().isEmpty()) {
            return 0;
        }
        int i = Math.max(0, Math.min(last + 1, e.need().size() - 1));
        return Math.max(0, e.need().get(i));
    }

    /** Whether {@code it} is this game's kit rocket stack. */
    private boolean kitRocket(ItemStack it) {
        return "firework".equals(KitItems.action(it)) && id().equals(KitItems.gameId(it));
    }

    /** Top the rockets back up to {@value #ROCKETS} (a hand-built elytra course). */
    private void refillRockets(Player p, Course course) {
        PlayerInventory inv = p.getInventory();
        refill(KitItems.slots(inv), inv.getSize(), this::kitRocket, it -> {
            it.setAmount(ROCKETS);
            return it;
        }, () -> rockets(course, ROCKETS));
    }

    /** Sky Rings: top the rockets up to {@code floor} if the player has fewer, never above what they hold. */
    private void topUp(Player p, Course course, int floor) {
        PlayerInventory inv = p.getInventory();
        topUp(KitItems.slots(inv), inv.getSize(), this::kitRocket, ItemStack::getAmount, (it, n) -> {
            it.setAmount(n);
            return it;
        }, n -> rockets(course, n), floor);
    }

    /** The kit rockets the player holds now, wherever they are. */
    int rocketsLeft(Player p) {
        PlayerInventory inv = p.getInventory();
        return rocketsLeft(KitItems.slots(inv), inv.getSize(), this::kitRocket, ItemStack::getAmount);
    }

    /** The rockets in {@code inv}: every kit rocket stack's {@code amount}, added up. */
    static <I> int rocketsLeft(KitItems.Slots<I> inv, int size, Predicate<I> rockets, ToIntFunction<I> amount) {
        int n = 0;
        for (int i = 0; i < size; i++) {
            I it = inv.get(i);
            if (!inv.empty(it) && rockets.test(it)) {
                n += amount.applyAsInt(it);
            }
        }
        return n;
    }

    /**
     * Sky Rings' reset: the rocket stack raised to {@code floor} where it is when it holds fewer, a fresh one of
     * {@code floor} in {@link #ROCKET_SLOT} when there is none (as {@link #refill} puts it), and nothing at all
     * when it already holds that many or {@code floor} is 0. So a reset never gives more than the rest of the
     * course needs, and a player who saved rockets keeps them.
     */
    static <I> void topUp(KitItems.Slots<I> inv, int size, Predicate<I> rockets, ToIntFunction<I> amount,
                          BiFunction<I, Integer, I> withAmount, IntFunction<I> fresh, int floor) {
        if (floor <= 0 || rocketsLeft(inv, size, rockets, amount) >= floor) {
            return;
        }
        refill(inv, size, rockets, it -> withAmount.apply(it, floor), () -> fresh.apply(floor));
    }

    /**
     * Top the rockets up: the kit's rocket stack wherever it is ({@code full} of it), or a {@code fresh}
     * one in {@link #ROCKET_SLOT}. Once the rockets are used that slot is the first empty one, where an
     * auction win or a Mini lands mid-run: it moves aside, never overwritten (final gate #16).
     */
    static <I> void refill(KitItems.Slots<I> inv, int size, Predicate<I> rockets, UnaryOperator<I> full,
                           Supplier<I> fresh) {
        for (int i = 0; i < size; i++) {
            I it = inv.get(i);
            if (!inv.empty(it) && rockets.test(it)) {
                KitItems.put(inv, i, full.apply(it));
                return;
            }
        }
        KitItems.put(inv, ROCKET_SLOT, fresh.get());
    }

    // ---- the tick: countdowns, clocks and the fair-play watch ---------------------------------

    private void tick() {
        long nanos = System.nanoTime();
        FairPlay.Stall stall = FairPlay.stall(lastTick, nanos);
        lastTick = nanos;
        race.sweepArrivals(); // WP-R1: a racer whose entry was dropped on the way in never holds a race up
        if (++riderTicks % 20 == 0) {
            riders.second(); // WP-CH: a rider out of the boat is put back
            dropsTogether.second(); // 0.68.0: a drop together that is over
        }
        if (runs.isEmpty()) {
            return;
        }
        ringGuide.tick();
        long now = Bukkit.getCurrentTick();
        for (TrialRun run : new ArrayList<>(runs.values())) {
            Player p = Bukkit.getPlayer(run.player);
            Session s = p == null ? null : sessions().session(p);
            if (s == null || !id().equals(s.gameId())) {
                runs.remove(run.player);
                flightsEnd(run, false); // D17
                race.gone(run, p); // WP-R1
                removeBoat(run, p);
                drops.end(run, p);
                ringChunks.release(run.player);
                ringGuide.end(run.player);
                trails.drop(run.player); // stage 2
                continue;
            }
            if (stall != null && run.running()) {
                run.stalls.add(stall); // the moves handled in its wake were timed late: no leg check across it
            }
            if (s.phase() != Session.Phase.ACTIVE) {
                ringGuide.end(run.player);
                continue;
            }
            run.ticks++;
            ringGuide.tick(p, run);
            if (run.race != null && race.tick(p, run, now)) { // WP-R1: the grid, the stand, called off
                continue;
            }
            record(p, run); // stage 2: where a counted solo run goes, for the NPC racers' ghosts
            switch (run.phase) {
                case COUNTDOWN -> countdown(p, run, now);
                case RUNNING -> running(p, run, now);
                case DONE -> {
                    // waiting for the session to end
                }
            }
        }
    }

    private void countdown(Player p, TrialRun run, long now) {
        switch (hold(run, now)) {
            case WAIT -> {
                return; // the run's own move to the start is still on its way: the 3-2-1 begins at the line
            }
            case AGAIN -> {
                toStart(p, run); // our teleport never came: sent again, as running() does
                return;
            }
            case NONE -> {
                // at the start: count
            }
        }
        if (drops.countdown(p, run)) {
            return; // a dropper's practice drop is offered, or on: no 3-2-1 yet
        }
        boolean boat = run.course.kind() == TrialKind.BOAT;
        if (boat) {
            if (seated(p, run)) {
                run.boat.setVelocity(new Vector());
            } else if (now >= run.reseatUntil) {
                seat(p, run, p.getLocation());
            }
        }
        int left = --run.countdown;
        if (left > 0 && left % 20 == 0) {
            title(p, "&e" + (left / 20), "&7Get ready", 20);
            ping(p, 1.0f);
        }
        if (left > 0) {
            return;
        }
        Point here = position(p, run);
        Point start = run.drop != null ? run.drop.startPoint() : run.course.start().point(); // endless: its flag's ledge
        double off = boat ? here.flatDistance(start) : here.distance(start);
        if (off > FairPlay.START_RADIUS) {
            run.countdown = COUNTDOWN_TICKS + 1;
            p.sendMessage(Text.of("&eStay at the start until it says Go! &7Counting again."));
            toStart(p, run);
            return;
        }
        fullRockets(p, run.course); // Sky Rings: Go on the whole budget, whatever the 3-2-1 saw
        run.progress = new Progress(run.course, here, System.nanoTime());
        run.goNanos = run.progress.startNanos();
        run.phase = TrialRun.Phase.RUNNING;
        title(p, "&aGo!", "", 15);
        ping(p, 2.0f);
        watch(p, run);
    }

    /** What the 3-2-1 does this tick about the run's own teleport ({@link #hold}). */
    enum Hold {
        /** Not waiting on one: count. */
        NONE,
        /** Still on its way: nothing counts, the full 3-2-1 begins once it lands. */
        WAIT,
        /** It never came ({@value #WAIT_TICKS} ticks): sent to the start again. */
        AGAIN
    }

    /**
     * 0.38.3: the 3-2-1 waits while the run's own teleport to the start is on its way. A hand-out from the
     * Clubhouse ({@link #readyFromClub}) makes the run and then moves the player some 576 blocks, usually into
     * an unloaded chunk, so the move is async and lands ticks later; until it does the countdown stays at its
     * full length (so the "3" is never shown in the Clubhouse, no boat is seated there, and the whole 3-2-1 is
     * had at the line), and one that never lands is sent again after {@value #WAIT_TICKS} ticks, as
     * {@link #running} does. A start from home ran its countdown only after the session's move had landed,
     * and still does. Pure, for the tests.
     */
    static Hold hold(TrialRun run, long now) {
        if (!run.suspended || run.expect == null) {
            return Hold.NONE;
        }
        run.countdown = COUNTDOWN_TICKS + 1;
        return now - run.lastReset >= WAIT_TICKS ? Hold.AGAIN : Hold.WAIT;
    }

    private void running(Player p, TrialRun run, long now) {
        if (run.warmup && warmups.tick(p, run, now)) { // WP-R1 (D3): its time ran out
            return;
        }
        watch(p, run);
        drops.running(p, run);
        if (run.suspended) {
            long waited = now - run.lastReset;
            if (waited >= (run.expect == null ? SUSPEND_TICKS : WAIT_TICKS)) {
                sendBack(p, run, 0); // moved by someone else and not sent back yet, or our teleport never came
            }
        } else if (run.backDue) {
            if (sendBack(p, run, RESET_GAP)) { // clears backDue only once it really sends them back
                wingsTip(p, run);
            }
        } else if (run.course.kind() == TrialKind.BOAT && now >= run.reseatUntil && !seated(p, run)) {
            sendBack(p, run, RESET_GAP);
        }
        String way = ringGuide.word(p); // an arrow there waits for no line
        if (run.phase == TrialRun.Phase.RUNNING && run.ticks % CLOCK_EVERY == 0
                && (run.ticks >= run.barHold || !way.isEmpty())) {
            p.sendActionBar(Text.of(way + (run.warmup ? warmups.bar(run, now) // WP-R1 (D3)
                    : run.drop != null ? run.drop.clockLine(System.nanoTime())
                    : clockLine(run, run.course.elytra() != null ? rocketsLeft(p) : -1))));
        }
    }

    /**
     * The fair-play watch, at Go and on every tick: flying, a changed game mode, a potion effect,
     * a changed walk speed or a boosted movement attribute — the run won't count, and the player
     * hears it once.
     */
    void watch(Player p, TrialRun run) {
        if (run.voided != null || run.warmup) { // WP-R1 (D3): nothing in a warm-up counts anyway
            return;
        }
        String why = voidWhy(p);
        if (why != null) {
            run.voided = why;
            p.sendMessage(Text.of("&cThis run won't count &7- " + why + ". Finish it for fun, or use Leave game."));
            Sounds.miss(p);
            logVoid(p, run, why);
        }
    }

    /**
     * A void's one console line, once a run (run.voided is set by then): who, where, why, when it fired ("at Go"
     * or "3.2 s in", from the player's own Go: {@link TrialRun#sinceGoMs}) and whether they were sprinting, then
     * everything the watch read. The watch runs inside the
     * tick loop, so a diagnostic that fails says so on that same line and never breaks the run.
     */
    private void logVoid(Player p, TrialRun run, String why) {
        String what = (run.race != null ? "race" : "run") + " on " + run.course.id() + " won't count - " + why;
        try {
            log().info("Time trials: " + p.getName() + (Bedrock.is(p) ? " (Bedrock)" : "") + "'s " + what + " ("
                    + FairPlay.when(run.sinceGoMs(System.nanoTime())) + ", sprinting "
                    + (p.isSprinting() ? "yes" : "no") + ") | " + String.join(" | ", movementState(p)));
        } catch (RuntimeException | LinkageError e) {
            log().info("Time trials: " + p.getName() + "'s " + what + " (its details could not be read: " + e + ")");
        }
    }

    /**
     * The watch's reason, with what exactly tripped it: "your game mode changed (survival)", "flying (flight
     * allowed)", "a potion effect (minecraft:speed 1 for 11999 ticks)", "your movement changed
     * (minecraft:movement_speed 0.156, over 0.13; base 0.1; minecraft:sprinting 0.3 multiply_scalar_1;
     * someplugin:boost 0.2 multiply_scalar_1)"; {@code null} when the run is fine.
     */
    static String voidWhy(Player p) {
        if (p.getGameMode() != GameMode.ADVENTURE) {
            return FairPlay.GAME_MODE + " (" + p.getGameMode().name().toLowerCase(Locale.ROOT) + ")";
        }
        if (p.getAllowFlight() || p.isFlying()) {
            return FairPlay.FLYING + (p.isFlying() ? "" : " (flight allowed)");
        }
        if (!p.getActivePotionEffects().isEmpty()) {
            return FairPlay.EFFECT + " (" + effects(p) + ")";
        }
        FairPlay.Finding f = FairPlay.finding(p.getWalkSpeed(), movementStats(p));
        return f == null ? null : f.line();
    }

    /** "minecraft:speed 1 for 11999 ticks, minecraft:night_vision 0 for ever". */
    private static String effects(Player p) {
        List<String> out = new ArrayList<>();
        for (org.bukkit.potion.PotionEffect e : p.getActivePotionEffects()) {
            out.add(e.getType().getKey() + " " + e.getAmplifier() + " for "
                    + (e.isInfinite() ? "ever" : e.getDuration() + " ticks"));
        }
        return String.join(", ", out);
    }

    /**
     * Everything the fair-play watch reads on {@code p}, a line each ({@code /hcm games movement} and a void's log
     * line): game mode, flight and sprinting; walk speed; effects; each watched attribute's base (and the player's
     * own), value (and the most an honest run has: {@link FairPlay#mark}, the only one for gravity), VOIDS when it
     * is boosted past that ({@link FairPlay#boost}), and every modifier on it (id, amount, operation); then every
     * other attribute that carries a modifier ("not watched"); then the verdict the watch would give now.
     */
    public static List<String> movementState(Player p) {
        List<String> out = new ArrayList<>();
        out.add((Bedrock.is(p) ? "Bedrock" : "Java") + ", game mode " + p.getGameMode().name().toLowerCase(Locale.ROOT)
                + ", allow flight " + p.getAllowFlight() + ", flying " + p.isFlying() + ", sprinting " + p.isSprinting()
                + ", sneaking " + p.isSneaking());
        out.add("walk speed " + FairPlay.num(p.getWalkSpeed()) + " (usual " + FairPlay.num(FairPlay.DEFAULT_WALK_SPEED)
                + "), fly speed " + FairPlay.num(p.getFlySpeed()));
        out.add("effects: " + (p.getActivePotionEffects().isEmpty() ? "none" : effects(p)));
        for (Attribute a : io.papermc.paper.registry.RegistryAccess.registryAccess()
                .getRegistry(io.papermc.paper.registry.RegistryKey.ATTRIBUTE)) {
            AttributeInstance in = p.getAttribute(a);
            if (in == null) {
                continue;
            }
            String key = a.getKey().toString();
            Double usual = FairPlay.PLAYER_BASES.get(key);
            if (usual == null && in.getModifiers().isEmpty()) {
                continue; // not watched and untouched
            }
            FairPlay.Stat st = stat(a, in);
            StringBuilder line = new StringBuilder(key).append(" base ").append(FairPlay.num(st.base()));
            if (usual == null) {
                line.append(" (not watched), value ").append(FairPlay.num(st.value()));
            } else {
                line.append(" (own ").append(FairPlay.num(usual)).append("), value ").append(FairPlay.num(st.value()))
                        .append(FairPlay.bothWays(key) ? " (only " : " (at most ")
                        .append(FairPlay.num(FairPlay.mark(key))).append(')');
                if (FairPlay.boost(st) != null) {
                    line.append(" VOIDS");
                }
            }
            for (FairPlay.Modifier m : st.modifiers()) {
                line.append("; ").append(m.key()).append(' ').append(FairPlay.num(m.amount())).append(' ')
                        .append(m.operation().toLowerCase(Locale.ROOT));
            }
            out.add(line.toString());
        }
        String why = voidWhy(p);
        out.add("the watch now: " + (why == null ? "fine" : why));
        return out;
    }

    /**
     * The movement attributes the watch reads: base, value and every modifier, judged on the values
     * ({@link FairPlay#boost}), so no key and no sprint flag is read. A modifier under any key but vanilla's sprint
     * or powder snow ({@link FairPlay#foreign}) is noted on the console once a key, boost or not, so whatever
     * another plugin or a datapack puts on a player is named the first time a run sees it.
     */
    private static List<FairPlay.Stat> movementStats(Player p) {
        List<FairPlay.Stat> out = new ArrayList<>(5);
        for (Attribute a : List.of(Attribute.MOVEMENT_SPEED, Attribute.JUMP_STRENGTH, Attribute.STEP_HEIGHT,
                Attribute.GRAVITY, Attribute.SAFE_FALL_DISTANCE)) {
            AttributeInstance in = p.getAttribute(a);
            if (in == null) {
                continue;
            }
            FairPlay.Stat st = stat(a, in);
            for (FairPlay.Modifier m : FairPlay.foreign(st)) {
                if (MODIFIERS_NOTED.add(st.key() + " " + m.key())) {
                    Logger.getLogger("HomeCraftManagement").info("Time trials: " + p.getName()
                            + (Bedrock.is(p) ? " (Bedrock)" : "") + " carries " + m.key() + " "
                            + FairPlay.num(m.amount()) + " " + m.operation().toLowerCase(Locale.ROOT) + " on "
                            + st.key() + " (not vanilla's sprint or powder snow); the fair-play watch voids a run only"
                            + " when it boosts the value past an honest run's (noted once a key)");
                }
            }
            out.add(st);
        }
        return out;
    }

    /** One attribute as the pure rules read it: its key, base, value and modifiers. */
    private static FairPlay.Stat stat(Attribute a, AttributeInstance in) {
        return new FairPlay.Stat(a.getKey().toString(), in.getBaseValue(), in.getValue(), modifiers(in));
    }

    /** An attribute's modifiers as the pure rules read them: key, Bukkit operation, amount. */
    private static List<FairPlay.Modifier> modifiers(AttributeInstance in) {
        List<FairPlay.Modifier> out = new ArrayList<>();
        for (AttributeModifier m : in.getModifiers()) {
            out.add(new FairPlay.Modifier(m.getKey().toString(), m.getOperation().name(), m.getAmount()));
        }
        return out;
    }

    /** "0:21.4 · 2/5 checkpoints", or "on to the finish!"; {@code rockets} for Sky Rings, else -1. */
    private static String clockLine(TrialRun run, int rockets) {
        String time = TrialText.time(run.elapsedMs(System.nanoTime()));
        String where = clockWhere(run.course, run.progress.reachedCheckpoints(), run.progress.checkpoints(), rockets);
        String head = run.test ? "&dTest &e" : run.voided != null ? "&c" : "&e";
        return head + time + " &7· " + where + (run.voided != null ? " &8(won't count)" : "");
    }

    /**
     * The clock line's part after the time: "2/5 checkpoints" or "on to the finish!"; on an elytra course
     * "7/19 rings"; on Sky Rings "on to the gold ring!" after the last, and the rockets held, "7/19 rings ·
     * 5 rockets" ({@code rockets} -1: not said).
     */
    static String clockWhere(Course course, int got, int of, int rockets) {
        boolean budget = course.elytra() != null;
        String where = got >= of ? (budget ? "on to the gold ring!" : "on to the finish!")
                : got + "/" + of + (course.kind() == TrialKind.ELYTRA ? " rings" : " checkpoints");
        return budget && rockets >= 0 ? where + " &7· &6" + rocketCount(rockets) : where;
    }

    // ---- moves ------------------------------------------------------------------------------

    /**
     * The countdown holds a player on foot still, but lets them look around. The hold is the framework's
     * ({@code sessions().hold}), armed as the session's own: a changed {@code to} of the game's own is a
     * PLUGIN teleport nobody armed, a void a tick later, and on the countdown's last tick that void came
     * after Go (a phantom bonk on a timed Dropper run, "Back to the start" on the rest: final gate #14).
     */
    private void hold(PlayerMoveEvent e) {
        if (runs.isEmpty()) {
            return;
        }
        if (holds(runs.get(e.getPlayer().getUniqueId()), e.hasExplicitlyChangedPosition())) {
            sessions().hold(e);
        }
    }

    /** Whether a move of the run's player is held: a step on foot during the countdown (not a practice drop). */
    static boolean holds(TrialRun run, boolean stepped) {
        return run != null && stepped && run.phase == TrialRun.Phase.COUNTDOWN && run.course.kind() != TrialKind.BOAT
                && (run.drop == null || !run.drop.letsGo());
    }

    private void moved(PlayerMoveEvent e) {
        if (runs.isEmpty()) {
            return;
        }
        Player p = e.getPlayer();
        TrialRun run = runs.get(p.getUniqueId());
        if (run != null && run.drop != null) {
            drops.moved(p, run, e.getTo()); // splashes, hops and the floor: DropperRun
            return;
        }
        if (run == null || !run.running() || run.suspended || run.course.kind() == TrialKind.BOAT) {
            return;
        }
        Location to = e.getTo();
        if (!advance(p, run, to)) {
            return;
        }
        Point at = point(to);
        double floor = FairPlay.fallY(run.course, run.progress.lastCheckpoint(), settings().fallDepth());
        if (!Double.isNaN(floor) && at.y() < floor) {
            run.backDue = true;
        } else if (run.course.kind() == TrialKind.ELYTRA && p.isInWater() && !FairPlay.safeLanding(run.course, at)) {
            run.backDue = true;
        }
    }

    private void boatMoved(VehicleMoveEvent e) {
        if (boats.isEmpty()) {
            return;
        }
        UUID rider = boats.get(e.getVehicle().getUniqueId());
        TrialRun run = rider == null ? null : runs.get(rider);
        Player p = rider == null ? null : Bukkit.getPlayer(rider);
        if (run == null || p == null || !run.running() || run.suspended || !seated(p, run)) {
            return;
        }
        Location to = e.getTo();
        flight(p, run, e.getFrom(), to); // D17: before the move can end the run at the finish
        if (!advance(p, run, to)) {
            return;
        }
        // Mountain Run v2: the leg's own floor, a few blocks under the ice (MOUNTAIN-V2-SPEC §12); anything else:
        // the course's fall height, as before
        double floor = FairPlay.boatFloor(run.course, run.progress.lastCheckpoint());
        if (!Double.isNaN(floor) && to.getY() < floor) {
            run.backDue = true;
        }
    }

    /**
     * The flight recorder (MOUNTAIN-V21-SPEC D17): a boat's move on a Mountain Run v2 (boat planner algo 4 on,
     * {@link FlightRecorder#records}), the record begun at the run's first move with the clock running. A few
     * doubles of arithmetic and nothing allocated; it changes nothing about the ride. Its landings puff snow
     * ({@link #landingSnow}, D18).
     */
    private void flight(Player p, TrialRun run, Location from, Location to) {
        if (run.flight == null) {
            if (!FlightRecorder.records(run.course)) {
                return;
            }
            run.flight = flights.start(Bedrock.is(p), run.course, (f, x, y, z, d) -> landingSnow(run, x, y, z, d));
        }
        run.flight.move(from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ(),
                Bukkit.getCurrentTick());
    }

    /**
     * The run's flight record ends ({@code finished}: at the finish; else it left, was replaced or the game
     * stopped): one INFO line for the console, the edition and the course, never the player's name. Once.
     *
     * @return the run's summary, or {@code null} when it had no record (or its line was written already)
     */
    FlightRecorder.Summary flightsEnd(TrialRun run, boolean finished) {
        FlightRecorder.Run f = run.flight;
        if (f == null) {
            return null;
        }
        run.flight = null;
        FlightRecorder.Summary s = flights.close(f, finished);
        log().info(s.line());
        return s;
    }

    /**
     * A boat came down off a Mountain Run's drop (MOUNTAIN-V21-SPEC D18, {@link FlightRecorder.Landing}): a small
     * puff of kicked-up snow on the ice where it landed, {@link #snowPuff} particles, seen by the players near
     * it. Nothing else: no sound, no action bar, no title. At most one a run every half a second, and none while
     * the run is being put back or moved or once it is over ({@link #snowDue}). It never breaks a run: a failure
     * is logged once.
     *
     * <p><b>Why the snow block's BLOCK particle</b> (block crack), not SNOWFLAKE: it is what vanilla itself shows
     * where anything lands (the landed-on block's crack particles, kicked up and falling back), so a puff of it
     * reads as snow spray off the ice, not an effect; and Geyser draws it on Bedrock as Bedrock's own crack
     * particle of the same block. SNOWFLAKE is powder snow's drifting flake: it floats down rather than sprays
     * up, and what Bedrock shows for it is less sure.
     */
    void landingSnow(TrialRun run, double x, double y, double z, int d) {
        landingSnow(run, x, y, z, d, System.nanoTime());
    }

    /** {@link #landingSnow(TrialRun, double, double, double, int)} at {@code now} ({@code System.nanoTime()}). */
    void landingSnow(TrialRun run, double x, double y, double z, int d, long now) {
        if (!snowDue(run, now)) {
            return;
        }
        run.snowAt = now;
        try {
            World w = Bukkit.getWorld(run.course.world());
            if (w == null) {
                return;
            }
            if (snowData == null) {
                snowData = Material.SNOW_BLOCK.createBlockData();
            }
            w.spawnParticle(Particle.BLOCK, x, y + 0.1, z, snowPuff(d), SNOW_SPREAD, SNOW_RISE, SNOW_SPREAD,
                    SNOW_SPEED, snowData);
        } catch (RuntimeException | LinkageError e) {
            if (!snowFailed) {
                snowFailed = true;
                log().warning("Ice Boat landing snow failed (said once; the runs go on): " + e);
            }
        }
    }

    /**
     * Whether a landing at {@code nanos} may puff snow (D18): on a Mountain Run v2 only, while the run rides (not
     * after the finish, not while it is being put back or moved by anyone), and half a second or more after its
     * last puff.
     */
    static boolean snowDue(TrialRun run, long nanos) {
        return run != null && FlightRecorder.records(run.course) && run.running() && !run.suspended
                && run.expect == null && !run.backDue && nanos - run.snowAt >= SNOW_EVERY;
    }

    /** The puff's size: {@value #SNOW_HOP} particles off a hop, {@value #SNOW_BIG} off a Big Drop. */
    static int snowPuff(int d) {
        return d >= 2 ? SNOW_BIG : SNOW_HOP;
    }

    /**
     * The finish summary's quiet line on a Mountain Run v2 (D18): "&amp;7Best jump: &amp;f12.4 blocks", the run's
     * longest flight measured cleanly ({@link FlightRecorder.Summary#best}); {@code null} (no line) when it has
     * none, or no record at all (any other course).
     */
    static String bestJump(FlightRecorder.Summary s) {
        if (s == null || Double.isNaN(s.best())) {
            return null;
        }
        return "&7Best jump: &f" + FlightRecorder.tenth(s.best()) + " blocks";
    }

    /** The flight recorder's lines for {@code /hcm games boat flights} (D17). */
    List<String> flightLines() {
        return flights.lines();
    }

    /**
     * {@code /hcm games boat flights} (MOUNTAIN-V21-SPEC D17): the Ice Boat jumps measured on Mountain Run rides,
     * inside Time Trials' guard; a plain line when Time Trials isn't there.
     */
    public static List<String> flightLines(GamesService games) {
        TimeTrials t = games != null && games.game(SPEC.id()) instanceof TimeTrials tt ? tt : null;
        if (t == null) {
            return List.of("&7Time Trials isn't running, so no Ice Boat jumps have been measured.");
        }
        return games.guard(t, t::flightLines, List.of("&cThe flight recorder couldn't be read - check the console."));
    }

    /**
     * Where the flight recorder keeps the all-time longest jumps: {@code hcm_meta} under
     * {@value FlightRecorder#KEY}, on the main thread like every DAO. No database (a test), or one that fails:
     * nothing is read or written, and a failed write is a warning.
     */
    private final class FlightStore implements FlightRecorder.Store {

        private GenMetaDao meta() {
            HomeCraftManagement plugin = ctx.plugin();
            return plugin == null || plugin.database() == null ? null : new GenMetaDao(plugin.database());
        }

        @Override
        public String get(String key) {
            try {
                GenMetaDao meta = meta();
                return meta == null ? null : meta.get(key);
            } catch (SQLException | RuntimeException e) {
                log().warning("Ice Boat flights: could not read " + key + ": " + e.getMessage());
                return null;
            }
        }

        @Override
        public void set(String key, String value) {
            try {
                GenMetaDao meta = meta();
                if (meta != null) {
                    meta.set(key, value);
                }
            } catch (SQLException | RuntimeException e) {
                log().warning("Ice Boat flights: could not keep " + key + ": " + e.getMessage());
            }
        }
    }

    /**
     * Feed one move to the run's progress: checkpoints reached are announced, the finish ends the
     * run.
     *
     * @return whether the run is still going
     */
    private boolean advance(Player p, TrialRun run, Location to) {
        if (to.getWorld() == null || !to.getWorld().getName().equals(run.course.world())) {
            return true;
        }
        for (Progress.Reached r : run.progress.move(point(to), System.nanoTime())) {
            if (r.finish()) {
                finish(p, run, r.nanos());
                return false;
            }
            reached(p, run, r.index());
        }
        return true;
    }

    private void reached(Player p, TrialRun run, int index) {
        announce(p, run, index);
        ringGuide.through(p);
        if (refillsAtRings(run.course)) { // Sky Rings hands out the whole run's rockets at the start, none here
            refillRockets(p, run.course);
        }
    }

    /**
     * What a racer sees and hears reaching checkpoint {@code index} (0-based): the title "Checkpoint 3 of 10 -
     * 0:21.4" (with its big word, {@link #checkpointBig}) and a ping; on a Mountain Run v2's quiet checkpoints
     * (MOUNTAIN-V2-SPEC §12, {@link BoatHype#loud}) the action-bar line "Checkpoint 37/74 · 1:12.4" instead,
     * held {@value #QUIET_HOLD} ticks before the clock line comes back, and a soft ping. A flying course is always
     * told on the action bar ({@link #ringBar}): the next ring lights up ahead just then, and a title would stand
     * across it.
     */
    static void announce(Player p, TrialRun run, int index) {
        int of = run.course.checkpoints().size();
        String time = TrialText.time(run.elapsedMs(run.progress.times()[index]))
                + Splits.deltaText(run.bestSplits, Splits.soFar(run), index, run.race != null, run.warmup); // 0.38.4
        float pitch = 1.4f + 0.4f * (index + 1) / Math.max(1, of);
        boolean flying = run.course.kind() == TrialKind.ELYTRA;
        if (!flying && BoatHype.loud(run.course, index)) {
            title(p, checkpointBig(run.course, index), "&aCheckpoint " + (index + 1) + " of " + of + " &7- " + time, 25);
            ping(p, pitch);
            return;
        }
        try {
            p.sendActionBar(Text.of(flying ? ringBar(run.course, index, time) : BoatHype.quietBar(index, of, time)));
        } catch (RuntimeException | LinkageError ignored) {
            // a line is decoration
        }
        run.barHold = run.ticks + QUIET_HOLD;
        if (flying) {
            ping(p, pitch);
        } else {
            ping(p, pitch, SOFT_PING);
        }
    }

    /**
     * The action-bar line through ring {@code index} (0-based) of flying course {@code c}: "Ring 10/19 · 1:07.3 ·
     * glide" on Sky Rings, "Checkpoint 2/3 · 0:21.4" on a hand-built one.
     */
    static String ringBar(Course c, int index, String time) {
        String next = nextLeg(c, index);
        return "&a" + (c.elytra() == null ? "Checkpoint " : "Ring ") + (index + 1) + "/" + c.checkpoints().size()
                + " &7· " + time + (next.isEmpty() ? "" : " &7· &f" + next);
    }

    /**
     * The big title as a racer reaches checkpoint {@code index} (0-based) of {@code c}, over the small
     * "Checkpoint 3 of 10 - 0:21.4": "&amp;aFinal drop!" at the checkpoint before a Mountain Run's last
     * lip when the gold finish comes right after it, where the layout's FINAL DROP! sign stands
     * (COURSE-VARIETY-SPEC §5.2, {@link BoatHype#finalDrop}), nothing anywhere else, so every other
     * course reads as it always did.
     */
    static String checkpointBig(Course c, int index) {
        return BoatHype.checkpointTitle(c, index);
    }

    /**
     * Sky Rings: what the leg after checkpoint {@code index} (0-based) is, for that ring's line, from the course's
     * {@code legs} ({@link #LEG_GLIDE}, {@link #LEG_CLIMB}, {@link #LEG_LEVEL}); {@code ""} on any other course.
     */
    static String nextLeg(Course c, int index) {
        if (c == null || c.elytra() == null || index < 0 || index >= c.elytra().legs().length()) {
            return "";
        }
        return switch (c.elytra().legs().charAt(index)) {
            case 'G' -> LEG_GLIDE;
            case 'L' -> LEG_CLIMB;
            case 'F' -> LEG_LEVEL;
            default -> "";
        };
    }

    /**
     * Sky Rings' line as a run is armed: "Fly 19 rings, the pink one next, then the gold ring. 8 rockets for the whole run,
     * none at the rings."
     */
    static String ringsReady(Course c) {
        return "&7Fly " + c.checkpoints().size() + " rings, the pink one next, then the gold ring. " + kitRockets(c)
                + " rockets for the whole run, none at the rings.";
    }

    /**
     * A course's rules for its screens: its kind's, with an elytra course's rockets line told as this course
     * hands them out (Sky Rings: the whole run's, and what a white ring means).
     */
    public static List<String> rulesFor(Course c) {
        if (EndlessScores.is(c)) {
            return DropperText.ENDLESS_RULES;
        }
        List<String> rules = c.kind().rules();
        if (c.kind() != TrialKind.ELYTRA || c.elytra() == null || rules.size() < 2) {
            return rules;
        }
        List<String> out = new ArrayList<>(rules);
        out.set(1, kitRockets(c) + " rockets for the whole run: a white ring means climb.");
        return List.copyOf(out);
    }

    /** The run's own teleport arrived (moves count again from there); anyone else's suspends it. */
    void teleported(PlayerTeleportEvent e) {
        if (runs.isEmpty()) {
            return;
        }
        TrialRun run = runs.get(e.getPlayer().getUniqueId());
        if (run == null) {
            return;
        }
        ringGuide.moved(run.player);
        Location to = e.getTo();
        if (run.expect != null && to.getWorld() != null && to.getWorld().equals(run.expect.getWorld())
                && to.distance(run.expect) <= MATCH) {
            run.expect = null;
            run.suspended = false;
            if (run.progress != null) {
                run.progress.jump(point(to), System.nanoTime());
            }
            return;
        }
        if (run.running() && e.getCause() != PlayerTeleportEvent.TeleportCause.DISMOUNT) {
            run.suspended = true; // nothing counts from where they were put; the run sends them back
            run.lastReset = Bukkit.getCurrentTick();
            if (run.flight != null) {
                run.flight.drop(); // D17: a flight in the air when they were moved is no flight
            }
        }
    }

    /** An elytra run that lands (or hits water) outside a checkpoint goes back to its last one. */
    private void glide(EntityToggleGlideEvent e) {
        if (runs.isEmpty() || e.isGliding() || !(e.getEntity() instanceof Player p)) {
            return;
        }
        TrialRun run = runs.get(p.getUniqueId());
        if (run == null || !run.running() || run.suspended || run.course.kind() != TrialKind.ELYTRA) {
            return;
        }
        if (!FairPlay.safeLanding(run.course, point(p.getLocation()))) {
            run.backDue = true;
        }
    }

    /** Getting out of the race boat (the guard keeps them in): back to the last checkpoint. */
    private void triedToLeave(boolean cancelled, Entity who, Entity vehicle) {
        if (boats.isEmpty() || !cancelled || !(who instanceof Player p)) {
            return;
        }
        TrialRun run = runs.get(p.getUniqueId());
        if (run == null || run.boat == null || !run.boat.getUniqueId().equals(vehicle.getUniqueId())) {
            return;
        }
        if (run.running()) {
            if (Bukkit.getCurrentTick() - run.lastReset >= DISMOUNT_GAP) {
                run.backDue = true;
            }
        } else if (run.phase == TrialRun.Phase.COUNTDOWN) {
            p.sendActionBar(Text.of("&7Wait for the countdown."));
        }
    }

    // ---- going back ---------------------------------------------------------------------------

    /**
     * Send the run back to its last checkpoint (or the start), facing the next one; the clock
     * keeps running. Nothing between here and there counts: moves are held until the teleport
     * lands.
     *
     * @param gap ignore this if the run went back fewer ticks ago than this (0 = always)
     * @return whether the player was sent back
     */
    private boolean sendBack(Player p, TrialRun run, long gap) {
        long now = Bukkit.getCurrentTick();
        if (gap > 0 && now - run.lastReset < gap) {
            return false;
        }
        if (run.drop != null) {
            run.backDue = false;
            return drops.back(p, run); // the top of the level it is on
        }
        run.backDue = false;
        run.lastReset = now;
        trails.broken(run.player); // stage 2: a run put back is never an NPC's ghost
        int last = run.progress == null ? -1 : run.progress.lastCheckpoint();
        Location at = race.reseat(run, backTo(run, last)); // WP-R1: clear of the other race boats
        if (at == null || !move(p, run, at)) {
            return false;
        }
        int had = -1;
        int have = -1;
        if (run.course.kind() == TrialKind.ELYTRA) {
            if (run.course.elytra() != null) { // Sky Rings: up to what the rest needs, never above
                had = rocketsLeft(p);
                topUp(p, run.course, topUpTo(run.course, last));
                have = rocketsLeft(p);
            } else {
                refillRockets(p, run.course);
            }
            Location here = p.getLocation();
            if (last >= 0 && here.getWorld() != null && here.getWorld().equals(at.getWorld())
                    && here.distance(at) < 1) {
                p.setGliding(true); // a ring hangs in the air: carry on gliding from it
            }
        }
        p.sendActionBar(Text.of(backLine(run.course, last, had, have)));
        ping(p, 0.8f);
        return true;
    }

    /**
     * The action bar after going back to checkpoint {@code last} (-1 = the start): "Back to checkpoint 3", or on
     * Sky Rings "Back to ring 7 · 5 rockets", the count only when the top-up changed it ({@code had} to
     * {@code have}).
     */
    static String backLine(Course course, int last, int had, int have) {
        if (course.elytra() == null) {
            return last >= 0 ? "&eBack to checkpoint " + (last + 1) : "&eBack to the start";
        }
        return (last >= 0 ? "&eBack to ring " + (last + 1) : "&eBack to the start")
                + (have != had && have >= 0 ? " &7· &6" + rocketCount(have) : "");
    }

    /** "1 rocket", "5 rockets". */
    static String rocketCount(int n) {
        return n + (n == 1 ? " rocket" : " rockets");
    }

    /**
     * Sky Rings (GEN-SPEC §4.2): the first time a run falls back, how to open the wings — the one
     * thing a young flyer can't guess. Once per run.
     */
    private static void wingsTip(Player p, TrialRun run) {
        if (!run.wingsTip && wingsTipFor(run.course)) {
            run.wingsTip = true;
            p.sendMessage(Text.of(GenCopy.WINGS_TIP));
        }
    }

    /** Whether a course gets the wings tip: a generated elytra course (Sky Rings). */
    static boolean wingsTipFor(Course c) {
        return c != null && c.generated() && c.kind() == TrialKind.ELYTRA;
    }

    /**
     * Back to the start for another countdown. On Sky Rings the stack is full again too: a warm-up's flying
     * (and its resets' top-ups) never carries into the timed run.
     */
    void toStart(Player p, TrialRun run) {
        if (run.drop != null) {
            drops.back(p, run); // a Dropper's start is a ledge: the Endless Dropper's may be a flag's
            return;
        }
        Location at = backTo(run, -1);
        if (at != null) {
            run.lastReset = Bukkit.getCurrentTick();
            move(p, run, at);
        }
        fullRockets(p, run.course);
    }

    /** The run's own teleport (a re-seat for a boat), marked so it isn't taken for anyone else's. */
    boolean move(Player p, TrialRun run, Location at) {
        if (run.flight != null) {
            run.flight.drop(); // D17: a reset (or back to the start) ends no flight
        }
        run.expect = at;
        run.suspended = true;
        boolean ok = run.course.kind() == TrialKind.BOAT ? reseat(p, run, at) : sessions().teleport(p, at);
        if (!ok) {
            run.expect = null;
            run.suspended = false;
            return false;
        }
        if (run.course.kind() != TrialKind.BOAT) {
            p.setVelocity(new Vector());
            p.setFallDistance(0f);
        }
        return true;
    }

    /** Where going back to checkpoint {@code last} (-1 = the start) puts the player, facing onward. */
    Location backTo(TrialRun run, int last) {
        World w = Bukkit.getWorld(run.course.world());
        Course c = run.course;
        if (w == null || c.start() == null) {
            return null;
        }
        if (last < 0 || last >= c.checkpoints().size()) {
            Course.Spot s = c.start();
            return new Location(w, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
        }
        Course.Mark m = c.checkpoints().get(last);
        return new Location(w, m.x(), m.y(), m.z(), c.resetYaw(last), 0f);
    }

    // ---- boats --------------------------------------------------------------------------------

    /** Seat the player in a fresh boat of their own at {@code at}. */
    void seat(Player p, TrialRun run, Location at) {
        removeBoat(run, p);
        World w = at.getWorld();
        if (w == null) {
            return;
        }
        OakBoat boat = w.spawn(at, OakBoat.class, b -> WorldEntities.tag(b, this, p.getUniqueId()));
        run.boat = boat;
        boats.put(boat.getUniqueId(), p.getUniqueId());
        boat.addPassenger(p);
        // Seated: done. Not seated (another plugin stopped the spawn or the ride): try again in a second, not every tick.
        run.reseatUntil = seated(p, run) ? 0 : Bukkit.getCurrentTick() + 20;
        if (seated(p, run)) {
            riders.seated(p, boat, run.course.id()); // WP-CH: the rider behind the driver, on every seat
        }
    }

    /** Re-seat (R3.13): our own dismount, the old boat gone, our teleport, a new boat, seated. */
    private boolean reseat(Player p, TrialRun run, Location at) {
        run.reseatUntil = Bukkit.getCurrentTick() + WAIT_TICKS;
        sessions().ownDismount(p, () -> removeBoat(run, p));
        if (!sessions().teleport(p, at)) {
            run.reseatUntil = 0;
            return false;
        }
        seatWhenThere(p, run, at, 10);
        return true;
    }

    /** Seat the player once their teleport has landed (at once when the chunk was loaded). */
    private void seatWhenThere(Player p, TrialRun run, Location at, int tries) {
        if (runs.get(p.getUniqueId()) != run || !p.isOnline()) {
            return;
        }
        Location here = p.getLocation();
        if (here.getWorld() != null && here.getWorld().equals(at.getWorld()) && here.distance(at) < 1) {
            seat(p, run, at);
            return;
        }
        if (tries > 0) {
            games().later(this, 3, () -> seatWhenThere(p, run, at, tries - 1));
        }
    }

    static boolean seated(Player p, TrialRun run) {
        return run.boat != null && run.boat.isValid() && run.boat.getPassengers().contains(p);
    }

    /** Remove the run's boat (never dropped as an item), letting its rider out as our own dismount. */
    void removeBoat(TrialRun run, Player p) {
        Entity b = run.boat;
        if (b == null) {
            return;
        }
        run.boat = null;
        boats.remove(b.getUniqueId());
        if (run.flight != null) {
            run.flight.drop(); // D17: out of the boat, the open flight is dropped
        }
        Runnable boatGone = () -> {
            b.eject();
            b.remove();
        };
        Player rider = p == null ? null : riders.riderIn(b, p.getUniqueId()); // WP-CH: their getting out is ours too
        Runnable gone = rider == null ? boatGone : () -> sessions().ownDismount(rider, boatGone);
        if (p != null && p.isOnline()) {
            sessions().ownDismount(p, gone);
        } else {
            gone.run();
        }
    }

    // ---- the finish -------------------------------------------------------------------------

    void finish(Player p, TrialRun run, long nanos) {
        switch (RaceRun.route(run)) { // WP-R1: a warm-up lap (D3) and a race's line never reach the normal finish
            case WARMUP_LAP -> {
                warmups.lap(p, run, nanos);
                return;
            }
            case RACE -> {
                race.finish(p, run, nanos, bestJump(flightsEnd(run, true))); // D17, D18
                return;
            }
            default -> {
                // a solo run: as it always was
            }
        }
        String jump = bestJump(flightsEnd(run, true)); // D17, D18
        run.phase = TrialRun.Phase.DONE;
        ringChunks.release(run.player); // Sky Rings: flown, its rings needn't stay in memory for this run
        long ms = run.elapsedMs(nanos);
        boolean stale = FairPlay.stale(run.course, run.layout, course(run.course.id()), games().generated()::standing);
        TimeTrialsSettings s = settings();
        int tooFast = FairPlay.tooFast(run.course, run.progress.startNanos(), run.progress.times(),
                run.progress.reachedTargets(), run.stalls);
        FairPlay.Verdict verdict = FairPlay.judge(run.test, run.voided, stale, ms,
                run.course.minSecondsOr(s.minSeconds()), tooFast);
        verdict = FairPlay.explained(verdict, run.course, run.progress.startNanos(), run.progress.times(), tooFast, ms,
                run.course.minSecondsOr(s.minSeconds())); // which leg, how fast: the line and the log say
        verdict = withRider(p, run, verdict); // WP-CH: rider_runs_count false makes a ride just for fun
        verdict = DropperHooks.judged(run, verdict); // 0.68.0: carried along in a drop together: no time
        String name = run.course.name();
        GenTag tag = run.course.gen();
        String code = tag == null ? null : DailyLookup.code(games(), tag);
        p.sendMessage(Text.of("&b" + name + ": &f" + TrialText.time(ms)));
        if (jump != null) {
            p.sendMessage(Text.of(jump)); // D18: a Mountain Run's longest jump, quietly
        }
        if (code != null) {
            p.sendMessage(Text.of("&7" + GenCopy.courseCode(code))); // so players can ask for it back
        }
        TrialFinish.Summary summary = TrialFinish.Summary.NONE;
        switch (verdict.kind()) {
            case TEST -> {
                p.sendMessage(Text.of("&dTest run &7- nothing was recorded. " + (verdict.reason() == null
                        ? "It would have counted." : "It wouldn't have counted: " + verdict.reason() + ".")
                        + topLeg(run)));
                title(p, "&a" + TrialText.time(ms), "&dTest run", 40);
                sound(() -> Sounds.received(p));
            }
            case VOID, STALE -> {
                if (run.drop != null && run.drop.carried()) {
                    // 0.68.0: carried along in a drop together: never a red "didn't count" for a small child
                    if (DropperRun.CARRIED.equals(verdict.reason()) && run.drop.helpedFinish()) {
                        summary = TrialFinish.helped(finishedRun(run, ms, s), ledger(p, run, s, ms));
                    }
                    p.sendMessage(Text.of(summary.stars() > 0 ? DropperText.HELPED_STAR : DropperText.HELPED));
                    title(p, DropperText.HELPED_TITLE, summary.stars() > 0
                            ? com.dierks.homecraft.games.gen.api.Stars.text(summary.stars()) : DropperText.HELPED_SUBTITLE, 50);
                    sound(() -> Sounds.received(p));
                    break;
                }
                log().info("Time trials: " + p.getName() + (Bedrock.is(p) ? " (Bedrock)" : "") + "'s run on "
                        + run.course.id() + " in " + TrialText.time(ms) + " didn't count - " + verdict.reason());
                p.sendMessage(Text.of("&cThat run didn't count. &7(" + verdict.reason() + ")"));
                title(p, "&f" + TrialText.time(ms), "&cThat run didn't count", 40);
                sound(() -> Sounds.miss(p));
            }
            case COUNTED -> summary = settleCounted(p, run, ms, verdict);
        }
        drops.finished(p, run, ms, verdict.counts(), summary.stars(), summary.bonkCapped()); // bonks, the splash, a clean drop
        Long best = verdict.counts() ? bestOn(p, board(run.course)) : null;
        Daily daily = tag == null ? null : new Daily(board(run.course), summary.stars(), summary.weekStars(),
                tag.goldMs(), tag.silverMs(), GenCopy.words(tag), code, summary.cleanNeeded());
        Result result = new Result(run.course.id(), name, ms, verdict.counts(), run.test, verdict.reason(),
                summary.course().personalBest(), summary.course().record(), best, summary.earned(), daily,
                run.drop == null ? -1 : run.drop.bonks());
        UUID id = p.getUniqueId();
        games().later(this, 1, () -> {
            Player q = Bukkit.getPlayer(id);
            Session session = q == null ? null : sessions().session(q);
            if (session != null && id().equals(session.gameId())) {
                if (ClubSolo.back(this, q, run, result)) {
                    return; // 0.38.3: back to the Clubhouse, and their results there
                }
                if (result.record() && result.counted()) {
                    com.dierks.homecraft.util.Fireworks.spawn(q.getLocation(), 0); // 0.38.4: a record at home: a harmless burst
                }
                sessions().leave(q, EndReason.FINISH);
            }
        });
        showResult(id, result, RESULT_TRIES);
    }

    /**
     * A Mountain Run v2 test run's physics readout (MOUNTAIN-V2-SPEC §12, §14 R1): " Top leg speed 38 b/s."
     * ({@link FairPlay#topLegSpeed}); {@code ""} on any other course, whose test summary reads as before.
     */
    static String topLeg(TrialRun run) {
        if (!BoatHype.mountainV2(run.course) || run.progress == null) {
            return "";
        }
        return topLegLine(FairPlay.topLegSpeed(run.course, run.progress.startNanos(), run.progress.times(),
                run.progress.reachedTargets(), run.stalls));
    }

    /** " Top leg speed 38 b/s." for {@code speed} blocks a second, rounded. */
    static String topLegLine(double speed) {
        return " Top leg speed " + Math.round(speed) + " b/s.";
    }

    /**
     * A counted run recorded and paid: the boards, the rewards and what they tell the quests
     * ({@link TrialFinish}), then its Cup time. A solo run's finish and a party race's finish (WP-R1,
     * D4: each racer's run is also a normal counted run, once) both come through here, so anything a
     * counted run does belongs here. A Race Night heat never does.
     */
    TrialFinish.Summary settleCounted(Player p, TrialRun run, long ms, FairPlay.Verdict verdict) {
        TimeTrialsSettings s = settings();
        TrialFinish.Summary summary = TrialFinish.settle(verdict, finishedRun(run, ms, s), ledger(p, run, s, ms));
        settledSplits(p, run, ms, summary); // 0.38.4
        keepTrail(p, run, ms); // stage 2: the fastest clean solo run, for the NPC racers' ghosts (memory only)
        // The Weekly Cup (WP-C): a counted, timed run, solo or a party race's. A Race Night heat never
        // comes here (RaceMode.finish: its start is a grid spot), so it never sets a Cup time.
        CupLink.finished(games(), p, run.course, ms, verdict, run.warmup);
        return summary;
    }

    /**
     * 0.38.4: a counted solo run's splits ({@link Splits}): the finish's sentence against the best run's, and on a
     * personal best the run's checkpoint times stored for the next run (keyed on the course AND its layout). A
     * race's run is never compared or stored: its course is the raced one (laps), whose targets differ. A voided
     * run never reaches here, so a bad run never overwrites a best.
     */
    private void settledSplits(Player p, TrialRun run, long ms, TrialFinish.Summary summary) {
        if (run.race != null) {
            return;
        }
        long[] now = Splits.fromRun(run, ms);
        String line = Splits.finishLine(run.bestSplits, now);
        if (line != null) {
            p.sendMessage(Text.of(line));
        }
        if (summary.course().personalBest()) {
            try {
                games().dao().saveSplits(p.getUniqueId(), run.course.id(), run.layout, now, games().clock().nowMillis());
            } catch (SQLException e) {
                log().log(Level.WARNING, "Could not save " + p.getName() + "'s splits on " + run.course.id(), e);
            }
        }
    }

    /**
     * What a counted run tells the quests and achievements (EXTRAS E4, through the guarded
     * {@code GamesService#tellProgress}; {@link TrialFinish#settle} calls it once, last, for a counted
     * run only): the course finished, and on a Fresh course the stars it added, the week's top goal
     * and a whole set finished ({@link DailyLookup#freshProgress}).
     */
    private void progress(Player p, Course c, TrialFinish.Run run, TrialFinish.Summary summary) {
        boolean record = summary.course().record();
        com.dierks.homecraft.games.clubhouse.FamilyWeek.scored(games(), p.getUniqueId(), com.dierks.homecraft.games.clubhouse.FamilyWeekRules.runPoints(summary.course().personalBest(), summary.week().record(), record)); // 0.38.4: the family week (a record is the week's best too: 1 + 2 + 3 + 5)
        games().tellProgress(g -> g.courseFinished(p, c.id(), c.generated(), record));
        TrialFinish.Daily d = run.daily();
        if (d != null && d.tag() != null) {
            DailyLookup.freshProgress(games(), p, d.tag(), summary.added(), d.weekKey(), d.goals());
        }
    }

    TrialFinish.Run finishedRun(TrialRun run, long ms, TimeTrialsSettings s) {
        Course c = run.course;
        TrialFinish.Daily daily = null;
        if (c.generated()) { // the set of the layout the run started on (GEN-SPEC §3.1), the week of today
            GenTag t = c.gen();
            GeneratedCourses g = games().generated();
            long week = DailyLookup.weekKey(games());
            daily = new TrialFinish.Daily(t, week, g.dailyClear(t.slot(), t.cadence()), g.goals(week));
        }
        return new TrialFinish.Run(c.id(), c.name(), ms, today(), weekKey(), c.id().equals(courseOfWeek()),
                featured(c.id()), s.firstClearFor(c.tier().id()), s.weeklyBestBonus(), s.courseOfWeekBonus(),
                featuredBonus(), daily, run.drop == null ? -1 : run.drop.bonks(), c.kind() == TrialKind.DROPPER
                && DropRules.cleanForGold(DropMarks.mix(c)));
    }

    /**
     * The Endless Dropper: {@code p} landed {@code level}, and it counts: its third of the course's first finish, once
     * a set ({@link EndlessScores#share}), whole or not at all, under Time Trials' cap like every first finish.
     */
    void endlessShare(Player p, TrialRun run, int level) {
        GenTag t = run.course.gen();
        int tokens = EndlessScores.share(level, games().generated().dailyClear(t.slot(), t.cadence()));
        if (tokens <= 0 || !games().generated().standing(t)) {
            return;
        }
        games().rewards().payWhole(p, this, run.course.kind().source(), RewardKind.DAILY_CLEAR,
                EndlessScores.shareRef(t, level), tokens, settings().dailyCap(), run.course.name() + ": "
                        + EndlessScores.level(level) + " " + GenCopy.when(t.cadence()), DropperText.SHARE_LIMIT);
    }

    /** Where a counted run is recorded and paid: the scores, the finish lines, the capped rewards. */
    TrialFinish.Ledger ledger(Player p, TrialRun run, TimeTrialsSettings s, long ms) {
        return new TrialFinish.Ledger() {
            @Override
            public ScoreResult submit(String board, long time) {
                return games().scores().submit(p.getUniqueId(), id(), board, time, true);
            }

            @Override
            public void announce(ScoreResult course, ScoreResult week, boolean firstFinish) {
                announceTo(p, run.course, ms, course, week, firstFinish);
            }

            @Override
            public boolean firstClearPaid() {
                return firstClearDone(p, run.course);
            }

            @Override
            public int pay(RewardKind kind, String ref, int tokens, String detail) {
                return games().rewards().pay(p, TimeTrials.this, run.course.kind().source(), kind, ref, tokens,
                        s.dailyCap(), detail);
            }

            @Override
            public int payWhole(RewardKind kind, String ref, int tokens, String detail) {
                GenTag t = run.course.gen();
                return games().rewards().payWhole(p, TimeTrials.this, run.course.kind().source(), kind, ref, tokens,
                        s.dailyCap(), detail, GenCopy.clearLimit(GenCopy.words(t)));
            }

            @Override
            public GamesDao.StarsAdded addStars(String dayBoard, String weekBoard, int stars) {
                return DailyLookup.addStars(games(), p.getUniqueId(), dayBoard, weekBoard, stars);
            }

            @Override
            public void finished(TrialFinish.Run counted, TrialFinish.Summary summary) {
                progress(p, run.course, counted, summary);
            }

            @Override
            public void stars(int stars, GamesDao.StarsAdded added, boolean cleanNeeded) {
                GenTag t = run.course.gen();
                p.sendMessage(Text.of(DailyText.trialFinish(stars, t == null ? 0 : t.goldMs(),
                        t == null ? 0 : t.silverMs(), added == null ? -1 : added.weekTotal(), cleanNeeded)));
            }

            @Override
            public int payGoal(String ref, int tokens, String detail) {
                return DailyLookup.payGoal(games(), p, ref, tokens, detail);
            }
        };
    }

    /** The finish lines: your best, the record (and who holds it), this week's best. */
    private void announceTo(Player p, Course c, long ms, ScoreResult course, ScoreResult week, boolean firstFinish) {
        if (c.generated()) {
            announceDaily(p, c, ms, course, firstFinish);
            return;
        }
        String sub;
        if (course.personalBest()) {
            p.sendMessage(Text.of(TrialText.bestLine(c.name(), course.previous(), firstFinish)));
            sub = "&eNew best!";
        } else {
            String yours = course.previous() == null ? "" : TrialText.time(course.previous());
            p.sendMessage(Text.of("&7Your best: &f" + yours));
            sub = "&7Your best: " + yours;
        }
        if (course.record()) {
            p.sendMessage(Text.of("&6★ New course record!"));
            sub = "&6Course record!";
        } else {
            p.sendMessage(Text.of(recordLine(record(c.id()), p)));
        }
        if (week.record() && !course.record()) {
            p.sendMessage(Text.of("&e★ Best time this week!"));
        }
        title(p, "&a" + TrialText.time(ms), sub, 40);
        try {
            if (course.personalBest() || week.record()) {
                Sounds.won(p);
            } else {
                Sounds.received(p);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration (and has no registry off a server): the finish is recorded all the same
        }
    }

    /**
     * A Fresh course's finish lines: your best in this set, the set's best (and who holds it) on
     * its own board, in the set's words ("this week", "today"; a Classic's "on this course", its
     * board being its original set's). The stars line follows
     * ({@link TrialFinish}), then the course code.
     */
    private void announceDaily(Player p, Course c, long ms, ScoreResult set, boolean firstFinish) {
        int cadence = GenCopy.words(c.gen());
        String sub;
        if (set.personalBest()) {
            p.sendMessage(Text.of(set.previous() == null && firstFinish ? TrialText.bestLine(c.name(), null, true)
                    : DailyText.newBest(cadence, set.previous() == null ? null : TrialText.time(set.previous()))));
            sub = "&e" + GenCopy.yourBest(cadence) + "!";
        } else {
            String yours = set.previous() == null ? null : TrialText.time(set.previous());
            p.sendMessage(Text.of(DailyText.yourBest(cadence, yours)));
            sub = yours == null ? "" : "&7" + GenCopy.yourBest(cadence) + ": " + yours;
        }
        if (set.record()) {
            p.sendMessage(Text.of("&6★ " + GenCopy.bestOf(cadence) + " time!"));
            sub = "&6" + GenCopy.bestOf(cadence) + "!";
        } else {
            p.sendMessage(Text.of(setBestLine(recordOn(board(c)), p, cadence)));
        }
        title(p, "&a" + TrialText.time(ms), sub, 40);
        sound(() -> {
            if (set.personalBest()) {
                Sounds.won(p);
            } else {
                Sounds.received(p);
            }
        });
    }

    /** Once the player is home (the return teleport done), the result screen with "Play again". */
    private void showResult(UUID id, Result result, int tries) {
        games().later(this, RESULT_EVERY, () -> {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                return;
            }
            if (!home(p)) {
                if (tries > 0 && !ClubSolo.inClubhouse(games(), id)) {
                    showResult(id, result, tries - 1); // in the Clubhouse (0.38.3) their results opened there
                }
                return;
            }
            InventoryType open = p.getOpenInventory().getType();
            if (open == InventoryType.CRAFTING || open == InventoryType.CREATIVE) {
                new ResultMenu(ctx.plugin(), this, result, p).open(p);
            }
        });
    }

    // ---- helpers ------------------------------------------------------------------------------

    /** Forget the player's run (their session ended, or they left). */
    void end(Player player) {
        TrialRun run = runs.remove(player.getUniqueId());
        if (run != null) {
            flightsEnd(run, false); // D17: a no-op after the finish wrote its line
            removeBoat(run, player);
            drops.end(run, player);
        }
        ringChunks.release(player.getUniqueId());
        ringGuide.end(player.getUniqueId());
        trails.drop(player.getUniqueId()); // stage 2: a run that ended unfinished is never a ghost
    }

    /** Race mode's server side (WP-R1). */
    RaceMode raceMode() {
        return race;
    }

    /** WP-CH: ride along (one passenger in the back of a boat). */
    Riders riders() {
        return riders;
    }

    /**
     * A test's own ride along (over a fake server) in place of the live one, wired as {@link #start}
     * wires it (a rider sitting down latches the driver's run's {@code hadRider}).
     */
    void riders(Riders test) {
        this.riders = test;
        test.boarded(this::hadRider);
    }

    private long riderTicks;

    /** WP-CH: a run with a rider aboard is just for fun while {@code rider_runs_count} is false. */
    FairPlay.Verdict withRider(Player p, FairPlay.Verdict verdict) {
        return withRider(p, null, verdict);
    }

    /**
     * {@link #withRider(Player, FairPlay.Verdict)} for {@code run}: a rider aboard at any point of it
     * counts (latched on the run), not only one aboard at the line.
     */
    FairPlay.Verdict withRider(Player p, TrialRun run, FairPlay.Verdict verdict) {
        if (verdict.counts() && justForFun(p, run)) {
            return new FairPlay.Verdict(FairPlay.Kind.VOID, Riders.FUN_ONLY);
        }
        return verdict;
    }

    /**
     * WP-CH: whether the run is just for fun: {@code rider_runs_count} is false and a rider rode in
     * it (at any point: {@link TrialRun#hadRider}, or aboard now).
     */
    boolean justForFun(Player p, TrialRun run) {
        return !settings().riderRunsCount() && ((run != null && run.hadRider) || riders.funOnly(p.getUniqueId(), false));
    }

    /** A rider sat down behind {@code driver}: their run had a rider (latched). */
    private void hadRider(UUID driver) {
        TrialRun r = driver == null ? null : runs.get(driver);
        if (r != null) {
            r.hadRider = true;
        }
    }

    /** The warm-ups (WP-R1, D3). */
    Warmups warmups() {
        return warmups;
    }

    /** Whether the player is on a run now (racing, warming up, or parked on a race's stand). WP-CH. */
    public boolean onRun(UUID player) {
        return player != null && run(player) != null;
    }

    /**
     * The player's live run, or {@code null} (the Dropper's fall-damage hook finds it here; race mode
     * and warm-ups work on it).
     */
    TrialRun run(UUID player) {
        return runs.get(player);
    }

    /** Replace the player's run (race mode's re-grid: a new course from a new spot, the same race). */
    void replaceRun(TrialRun run) {
        TrialRun old = runs.put(run.player, run);
        if (old != null && old != run) {
            flightsEnd(old, false); // D17: the old run's record ends with it
        }
    }

    /** Every live run. */
    Collection<TrialRun> liveRuns() {
        return runs.values();
    }

    /**
     * Stage 2: a tick of a counted solo run (not a race, a warm-up, a test or the Dropper) hands its position to
     * {@link RunTrails}. It only reads: a run is exactly what it always was, and a problem here never touches it.
     */
    private void record(Player p, TrialRun run) {
        if (run.phase != TrialRun.Phase.RUNNING || run.progress == null || run.race != null || run.warmup
                || run.test || run.drop != null || run.voided != null || run.course.kind() == TrialKind.DROPPER) {
            return;
        }
        try {
            Entity where = run.boat != null && run.boat.isValid() ? run.boat : p;
            Location at = where.getLocation();
            Location look = p.getLocation();
            trails.sample(run.player, run.course.id(), run.layout, run.progress.startNanos(),
                    run.elapsedMs(System.nanoTime()), at.getX(), at.getY(), at.getZ(), look.getYaw(), look.getPitch());
        } catch (RuntimeException | LinkageError e) {
            trails.drop(run.player);
        }
    }

    /** Stage 2: a counted solo run's recording is kept if it is the fastest clean one ({@link RunTrails}). */
    private void keepTrail(Player p, TrialRun run, long ms) {
        if (run.race != null || run.warmup || run.progress == null) {
            trails.drop(run.player);
            return;
        }
        try {
            long[] times = Splits.fromRun(run, ms);
            Point end = position(p, run);
            trails.finished(run.player, run.course.id(), run.layout, ms, times, end.x(), end.y(), end.z());
        } catch (RuntimeException | LinkageError e) {
            trails.drop(run.player);
        }
    }

    /** Stage 2: the run Time Trials recorded on {@code course} as laid out now, for an NPC's ghost, or null. */
    public RunTrails.Trail trail(Course course) {
        return course == null ? null : trails.best(course.id(), course.layoutHash());
    }

    /** Stage 2: the recorded runs (for a test, and the admins' status). */
    RunTrails trails() {
        return trails;
    }

    /** Stage 2: NPC players in party races. */
    public PartyNpcs partyNpcs() {
        return partyNpcs;
    }

    /** Stage 2: NPC players in party races ({@link PartyNpcs}). */
    @Override
    public com.dierks.homecraft.games.cpu.WorldNpcs npcs() {
        return partyNpcs;
    }

    /** Where the run is: the boat on a boat course, the player's feet otherwise. */
    static Point position(Player p, TrialRun run) {
        Entity where = run.boat != null && run.boat.isValid() ? run.boat : p;
        return point(where.getLocation());
    }

    // ---- race mode (EVENTS-DROPPER-SPEC §A.4.11, EVENTS-OWNER-DECISIONS D3-D4) ------------------
    //
    // The C1 contract Race Night (WP-R2) and party races (WP-R1) code against. WP-R1 built the
    // bodies in RaceMode (the race runs), Warmups (D3) and PartyRaces (D4); a run without a race and
    // without a warm-up is byte for byte the run it always was.

    /** What the race-mode entry points threw until WP-R1 built them (kept for the contract). */
    public static final String NOT_BUILT = "not built yet";

    /**
     * Start {@code courseId} after the warm-up choice (D3): "Warm up (3:00)" first, or "Go straight to
     * the timed run". The gate runs again, as for Start.
     */
    public void startRun(Player player, String courseId, boolean warmUp) {
        warmups.choose(player, courseId, warmUp);
    }

    /** "Race with friends" on a course screen, or {@code /hcm play race <course>} (D4): the party's lobby. */
    public void raceWithFriends(Player player, String courseId, Runnable back) {
        Course c = openCourse(courseId);
        com.dierks.homecraft.games.group.PlayTogether together =
                com.dierks.homecraft.games.group.PlayTogether.of(games());
        if (c == null || together == null) {
            games().tell(player, Refusal.of(c == null ? "That course is closed right now."
                    : "Playing together is switched off right now."));
            return;
        }
        // 0.68.0: "Play together" on a course is a pick on the Play together screen: the group's, or theirs alone
        boolean dropper = c.kind() == TrialKind.DROPPER;
        com.dierks.homecraft.games.group.GroupCatalog.Entry entry = new com.dierks.homecraft.games.group.GroupCatalog.Entry(
                dropper ? com.dierks.homecraft.games.group.GroupCatalog.Kind.DROPPER
                        : com.dierks.homecraft.games.group.GroupCatalog.Kind.RACE,
                id(), c.id(), c.name(), icon(c.kind()).name(), 1, settings().partyMax(), null);
        games().guard(together, () -> together.tap(player, entry, back));
    }

    /** Whether {@code player} is paired as someone's rider (riding in the back seat instead of racing). */
    public boolean isRider(UUID player) {
        return riders.isRider(player);
    }

    /** The party races (D4), for their screens. */
    public PartyRaces party() {
        return party;
    }

    /**
     * Seat a racer: a {@code trials} session with ref = {@code base}'s id at the {@code grid} spot (a
     * fresh tagged oak boat on a boat course), held until {@code link.goTick()}. The run is judged
     * against {@code raced} (the base course from the grid spot, with its laps) but its staleness
     * against {@code base} and the still-standing rule; at the line it calls {@code link.finished},
     * and only when {@link RaceLink#normalRun()} also the course's normal finish. With a shared
     * warm-up ({@link RaceLink#warmupUntil()}) the racer starts on free laps instead.
     *
     * @param stand where finishers wait (a viewing stand), or {@code null}: finishers go home
     * @return why the racer can't be seated (not standing still and safe, in another game, a restart
     *         due), or {@code null} when they are on the grid
     */
    public Refusal race(Player p, Course base, Course raced, Course.Spot grid, Location stand, RaceLink link) {
        return race.race(p, base, raced, grid, stand, link);
    }

    /** The next race: a new boat on the racer's new {@code grid} spot, held to the link's next {@code goTick}. */
    public void regrid(Player p, Course raced, Course.Spot grid) {
        race.regrid(p, raced, grid);
    }

    /** A racer is done for this race: the boat goes, the run's own teleport takes them to the stand, the run idles. */
    public void park(Player p) {
        race.park(p);
    }

    /** End a racer's race run: home with their things, reading {@code line} (colour codes allowed). */
    public void endRace(UUID racer, EndReason why, String line) {
        race.endRace(racer, why, line);
    }

    /**
     * WP-CH: end a racer's race run into the Clubhouse (their session handed there in place), reading
     * {@code line}; home as {@link #endRace} when the Clubhouse can't take them.
     */
    public void endRaceToClubhouse(UUID racer, EndReason why, String line) {
        race.endRace(racer, why, line, true);
    }

    /**
     * Hold a course for a race: new solo runs and party races on it are refused with {@code line}
     * until {@link #release}, and a party race already on it is called off (its racers go home with a
     * clear line; nothing unfinished counts). {@code holder} is the race (a course is held by at most
     * one). Holds are memory only and a Time Trials stop drops them: the holder reserves again on its
     * next tick (Race Night does, every step while it needs the track), which is idempotent.
     *
     * @return false when another holder has it
     */
    public boolean reserve(String courseId, Object holder, String line) {
        boolean held = race.holds().reserve(courseId, holder, line);
        if (held) {
            party.callOff(courseId, null); // WP-R1: a party race on a held track is called off, its racers home
        }
        return held;
    }

    /** Let the course go again (only its own holder can). */
    public void release(String courseId, Object holder) {
        race.holds().release(courseId, holder);
    }

    /**
     * Who is on a solo run on {@code courseId} now (not racing): Race Night warms them that it needs
     * the track, then ends their runs (EVENTS-DROPPER-SPEC §A.1).
     */
    public List<UUID> soloRunners(String courseId) {
        List<UUID> out = new ArrayList<>();
        for (TrialRun run : runs.values()) {
            if (run.race == null && courseId != null && run.course.id().equalsIgnoreCase(courseId.trim())) {
                out.add(run.player);
            }
        }
        return out;
    }

    static Point point(Location l) {
        return new Point(l.getX(), l.getY(), l.getZ());
    }

    static void title(Player p, String big, String small, int stayTicks) {
        try {
            p.showTitle(Title.title(Text.of(big), Text.of(small), Title.Times.times(Duration.ZERO,
                    Duration.ofMillis(stayTicks * 50L), Duration.ofMillis(200))));
        } catch (RuntimeException | LinkageError ignored) {
            // a title is decoration
        }
    }

    /** A sound is decoration (and has no registry off a server): it never stops a finish. */
    private static void sound(Runnable play) {
        try {
            play.run();
        } catch (RuntimeException | LinkageError ignored) {
            // the finish is recorded all the same
        }
    }

    /** The player if online, or {@code null} (never a throw: no server in a test). */
    private static Player online(UUID id) {
        try {
            return id == null ? null : Bukkit.getPlayer(id);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    static void ping(Player p, float pitch) {
        ping(p, pitch, 0.6f);
    }

    /** {@link #ping(Player, float)} at {@code volume} (a quiet checkpoint's is {@link #SOFT_PING}). */
    static void ping(Player p, float pitch, float volume) {
        try {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, volume, pitch);
        } catch (RuntimeException | LinkageError ignored) {
            // a sound is decoration
        }
    }

    GamesService games() {
        return ctx.games();
    }

    HomeCraftManagement plugin() {
        return ctx.plugin();
    }

    WorldSessions sessions() {
        return ctx.games().sessions();
    }

    Logger log() {
        HomeCraftManagement plugin = ctx.plugin();
        return plugin != null ? plugin.getLogger() : Logger.getLogger("HomeCraftManagement");
    }
}
