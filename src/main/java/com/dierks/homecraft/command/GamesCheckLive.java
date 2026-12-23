package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.config.PluginConfig;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.RestartHold;
import com.dierks.homecraft.games.VoidWorld;
import com.dierks.homecraft.games.arena.ArenaRegions;
import com.dierks.homecraft.games.arena.ArenaService;
import com.dierks.homecraft.games.arena.FallingFloors;
import com.dierks.homecraft.games.arena.FallingFloorsSettings;
import com.dierks.homecraft.games.gen.DailyCourses;
import com.dierks.homecraft.games.gen.DailySettings;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.gen.api.Edition;
import com.dierks.homecraft.games.gen.api.GenCopy;
import com.dierks.homecraft.games.gen.api.GenTag;
import com.dierks.homecraft.games.gen.api.Slots;
import com.dierks.homecraft.games.gen.engine.BukkitWorldPort;
import com.dierks.homecraft.games.gen.engine.GenAdminKeys;
import com.dierks.homecraft.games.gen.engine.GenService;
import com.dierks.homecraft.games.gen.engine.KeptPlot;
import com.dierks.homecraft.games.gen.engine.OldAreas;
import com.dierks.homecraft.games.gen.engine.Regions;
import com.dierks.homecraft.mini.MiniDef;
import com.dierks.homecraft.mini.MiniService;
import com.dierks.homecraft.storage.GamesDao;
import com.dierks.homecraft.storage.GenMetaDao;
import com.dierks.homecraft.web.ArcadeFeed;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The live server's facts for {@link GamesCheck}: the config, the worlds, Multiverse, the Fresh
 * Courses engine, the course rows and the website feed, each read and nothing written.
 *
 * <p>Multiverse is a soft dependency and is only ever read: a world's game mode through its API by
 * reflection (Multiverse-Core 5, then 4), then from Multiverse-Core's {@code worlds.yml}
 * ({@link MvGameMode}); and Multiverse-Inventories' groups and game-mode setting from its own files.
 * Whatever can't be read comes back as "can't tell", and the check says what to look at by hand. The
 * website's {@code /api/arcade} is built in memory the way the dashboard builds it (every open game's
 * entries, the Scratch Ticket, prizes, packs, achievements), with each game's {@code feed} called
 * directly, not through the games' guard, so a feed that throws is reported
 * instead of switching its game off.
 */
final class GamesCheckLive implements GamesCheck.Facts {

    /** How long the check still says an old area was emptied (two weeks). */
    static final long OLD_NEWS_MS = 14L * 24 * 60 * 60 * 1000;

    private final HomeCraftManagement plugin;

    GamesCheckLive(HomeCraftManagement plugin) {
        this.plugin = plugin;
    }

    private GamesService games() {
        return plugin.games();
    }

    private GamesConfig.Parsed config() {
        GamesService g = games();
        return g != null ? g.config() : plugin.config().games();
    }

    @Override
    public boolean serviceUp() {
        return games() != null;
    }

    @Override
    public boolean gamesEnabled() {
        GamesConfig.Parsed c = config();
        return c != null && c.enabled();
    }

    @Override
    public List<String> economyWorlds() {
        PluginConfig.Worlds w = plugin.config().worlds();
        return w == null ? List.of() : w.economyEnabled();
    }

    @Override
    public List<String> gamesWorlds() {
        GamesConfig.Parsed c = config();
        return c == null ? List.of() : c.common().worlds();
    }

    @Override
    public boolean worldLoaded(String world) {
        return world != null && Bukkit.getWorld(world) != null;
    }

    @Override
    public String gameMode(String world) {
        Plugin mv = Bukkit.getPluginManager().getPlugin("Multiverse-Core");
        if (mv == null || !mv.isEnabled()) {
            return null;
        }
        // Multiverse-Core 5: MultiverseCoreApi.get().getWorldManager(), then getWorld(name) -> Option<MultiverseWorld>
        // (vavr shaded under its own package) and getLoadedWorld(name)
        try {
            Class<?> api = Class.forName("org.mvplugins.multiverse.core.MultiverseCoreApi", true,
                    mv.getClass().getClassLoader());
            String mode = MvGameMode.fromWorldManager(MvGameMode.call(api.getMethod("get").invoke(null),
                    "getWorldManager"), world);
            if (mode != null) {
                return mode;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // not Multiverse-Core 5
        }
        // Multiverse-Core 4: getMVWorldManager().getMVWorld(name).getGameMode().
        try {
            String mode = MvGameMode.name(MvGameMode.call(MvGameMode.call(MvGameMode.call(mv, "getMVWorldManager"),
                    "getMVWorld", world), "getGameMode"));
            if (mode != null) {
                return mode;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // not Multiverse-Core 4
        }
        // the last resort: Multiverse-Core 5's own file
        return MvGameMode.fromWorldsFile(yaml(new File(mv.getDataFolder(), "worlds.yml")), world);
    }

    @Override
    public GamesCheck.MvInv mvInventories() {
        Plugin inv = Bukkit.getPluginManager().getPlugin("Multiverse-Inventories");
        if (inv == null) {
            return null;
        }
        File folder = inv.getDataFolder();
        return GamesCheck.readMvInv(yaml(new File(folder, "groups.yml")), yaml(new File(folder, "config.yml")));
    }

    @Override
    public com.dierks.homecraft.util.Bedrock.State bedrock() {
        return com.dierks.homecraft.util.Bedrock.state();
    }

    @Override
    public boolean bedrockUnknownIds() {
        return com.dierks.homecraft.util.Bedrock.unknownFloodgateIds();
    }

    @Override
    public List<Object> restartTimes() {
        return GamesCheck.restartTimes(plugin.getConfig()); // the owner's value, never the jar's in its place
    }

    @Override
    public String restartStatus() {
        long now = plugin.clock().nowMillis();
        GamesService g = games();
        if (g != null) {
            return g.restartHold().status(now);
        }
        GamesConfig.Common c = config().common();
        return new RestartHold(c.restartTimes(), plugin.clock().zone(), c.restartHoldMinutes()).status(now);
    }

    @Override
    public GamesCheck.Fresh fresh() {
        GamesConfig.Parsed cfg = config();
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        ZoneId zone = plugin.clock().zone();
        Edition ed = st.edition(zone, weekStart());
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        boolean listed = cfg.common().worlds().stream().anyMatch(w -> w.equalsIgnoreCase(world));
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        GenService engine = engine();
        long now = plugin.clock().nowMillis();

        List<DailySettings.SlotConfig> all = new ArrayList<>(st.slots());
        all.addAll(st.archive().classics());
        List<DailySettings.SlotConfig> used = new ArrayList<>();
        for (DailySettings.SlotConfig c : all) {
            if ((c.enabled() || Slots.isClassic(c.id())) && c.placed()) {
                used.add(c);
            }
        }
        List<Regions.Area> built = Regions.handBuilt(rows());
        Regions.WorldFacts facts = w == null ? null : new Regions.WorldFacts(w.getName(), true,
                w.getMinHeight(), w.getMaxHeight(), new BukkitWorldPort(plugin, w).border(),
                new BukkitWorldPort(plugin, w).spawn(), st.safeSpot());
        List<GamesCheck.Region> regions = new ArrayList<>();
        // WP-D fix, and WP-CH: the arena's box and the Clubhouse's, as Fresh Courses' vet and keep see them
        List<Regions.Extra> extraBoxes = new ArrayList<>(DailyCourses.extraBoxes(st, cfg.settings(FallingFloors.SPEC),
                cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC),
                cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC),
                cfg.settings(com.dierks.homecraft.games.castle.Castle.SPEC)));
        extraBoxes.addAll(com.dierks.homecraft.games.clubhouse.Clubhouse.townExtra(games())); // and what stands under it
        for (DailySettings.SlotConfig c : all) {
            Slots.Def def = Slots.any(c.id());
            if (def == null) {
                continue;
            }
            if (!c.placed()) { // its origin is only a placeholder: nothing about it can be checked
                regions.add(unplaced(def, GenCopy.slotName(def, st.cadenceDays()), c.held()));
                continue;
            }
            List<String> problems = new ArrayList<>();
            if (facts != null) {
                problems.addAll(Regions.worldProblems(def, c.origin(), c.halfGap(), facts));
            }
            String apart = Regions.apartProblem(c, used);
            if (apart != null) {
                problems.add(apart);
            }
            String near = Regions.handBuiltProblem(def, c.origin(), c.halfGap(), world, built);
            if (near != null) {
                problems.add(near);
            }
            // the arena's or the Clubhouse's box
            String extra = Regions.extrasProblem(def, c.origin(), c.halfGap(), extraBoxes);
            if (extra != null) {
                problems.add(extra);
            }
            regions.add(new GamesCheck.Region(def.id(), GenCopy.slotName(def, st.cadenceDays()), Slots.isClassic(def.id()),
                    c.enabled(), problems, Regions.describe(def, c.origin(), c.halfGap())));
        }

        List<GamesCheck.SlotFact> slots = null;
        List<GamesCheck.OldArea> old = new ArrayList<>();
        String next = null;
        if (engine != null) {
            slots = new ArrayList<>();
            for (GenService.SlotReport r : engine.report()) {
                Slots.Def def = Slots.any(r.id());
                String holds = null;
                if (r.classic() && r.current() && r.live() != null) {
                    GenTag t = r.live();
                    Slots.Def orig = Slots.past(t.slot());
                    String code = engine.code(t);
                    holds = (code == null ? "" : code + " ") + "(" + (orig == null ? t.slot() : orig.name()) + ", "
                            + GenCopy.editionDates(t.cadence(), t.day()) + ")";
                }
                slots.add(new GamesCheck.SlotFact(r.id(), def == null ? r.id() : GenCopy.slotName(def, st.cadenceDays()),
                        r.classic(), r.wanted(), r.problem(), r.claimed(), r.live() != null, r.current(), r.building(),
                        r.lastError(), r.healFailed(), holds, r.moving()));
            }
            long at = engine.nextChangeAt();
            if (at > 0) {
                next = GenCopy.whenDated(at, zone) + " (in " + GenCopy.span(at - now) + ")";
            }
            List<OldAreas.Area> standing = engine.oldAreas();
            for (OldAreas.Area a : standing) {
                if (a.state() == OldAreas.State.EMPTIED) {
                    continue; // emptied, only waiting to be known on disk (F09): its record below says so
                }
                Slots.Def def = Slots.any(a.slot());
                String name = def == null ? a.slot() : GenCopy.slotName(def, st.cadenceDays());
                old.add(new GamesCheck.OldArea(a.slot(), name, GamesCheck.OldState.valueOf(a.state().name()), a.where(),
                        a.detail(), a.percent(), 0, 0));
            }
            for (Map.Entry<String, OldAreas.Retired> e : engine.retiredAreas().entrySet()) {
                OldAreas.Retired r = e.getValue();
                if (now - r.at() > OLD_NEWS_MS) {
                    continue; // old news: the check stops saying it after two weeks
                }
                Slots.Def def = Slots.any(e.getKey());
                String name = def == null ? e.getKey() : GenCopy.slotName(def, st.cadenceDays());
                old.add(new GamesCheck.OldArea(e.getKey(), name, GamesCheck.OldState.EMPTIED,
                        Regions.describeClaim(r.claim()), r.firstLeft().isEmpty() ? null : r.firstLeft().get(0), 100,
                        r.removed(), r.left(), OldAreas.stillGuarded(standing, e.getKey(), r.claim())));
            }
        } else if (st.enabled()) {
            long at = ed.nextChangeAt(now);
            next = GenCopy.whenDated(at, zone) + " (in " + GenCopy.span(at - now) + ")";
        }
        return new GamesCheck.Fresh(st.enabled() && cfg.enabled(), st.cadenceName(),
                GenCopy.schedule(ed.cadenceDays(), ed.rebuildDay(), null), world, w != null, listed, regions, slots,
                next, st.archive().keepProblem() != null ? st.archive().keepProblem()
                : Regions.keepExtrasProblem(st.archive().keep(), extraBoxes), // or it crowds the arena or the Clubhouse
                st.archive().keep().describe() + ", " + st.archive().keep().maxPlots() + " plots",
                facts == null ? null : Regions.keepWorldProblems(st.archive().keep(), facts), // each plot fits
                old); // the old areas a move left, and the ones emptied lately
    }

    // ---- what players can see (LAYOUT-SPEC §5.1) ----

    /**
     * Every Games world's ground, the view distance the server really uses in the world the games build
     * in (the largest of its view and send distances and every online player's send distance there;
     * the server's view distance when it isn't loaded), and every place the games build or put players
     * there: each Fresh course's and Classic's halves where config puts them (a course that is on or
     * claimed), each kept course's stored plot, the Clubhouse's and Falling Floors' boxes (on or claimed,
     * the Clubhouse not in hand mode), the Race Night stands set for kept and hand-built courses there,
     * the world's spawn and the safe spot. Read-only.
     */
    @Override
    public SightCheck.Facts sight() {
        GamesConfig.Parsed cfg = config();
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        List<SightCheck.Ground> grounds = new ArrayList<>();
        for (String name : cfg.common().worlds()) {
            World gw = Bukkit.getWorld(name);
            grounds.add(new SightCheck.Ground(name, gw != null, gw != null && VoidWorld.ours(gw.getGenerator()),
                    gw == null ? null : footed(gw)));
        }
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        int view;
        String why;
        if (w == null) {
            view = Bukkit.getViewDistance();
            why = "the server's view distance; " + (world.isBlank() ? "there is no Games world"
                    : world + " isn't loaded");
        } else {
            int players = 0;
            int theirs = 0;
            for (org.bukkit.entity.Player p : w.getPlayers()) {
                players++;
                theirs = Math.max(theirs, p.getSendViewDistance());
            }
            view = Math.max(Math.max(w.getViewDistance(), w.getSendViewDistance()), theirs);
            why = w.getName() + "'s view distance " + w.getViewDistance() + ", its send distance "
                    + w.getSendViewDistance() + (players == 0 ? ", nobody there now"
                    : ", and the " + players + " player" + (players == 1 ? "" : "s") + " there (up to " + theirs + ")");
        }
        return new SightCheck.Facts(world, view, why, world.isBlank() ? List.of() : places(cfg, st, world, w), grounds,
                keptSince());
    }

    /** The day the layout check kept 0.35's spots ({@code LayoutGuard}), or {@code null}: the new layout. */
    private String keptSince() {
        try {
            com.dierks.homecraft.games.gen.LayoutGuard.Stamp stamp = com.dierks.homecraft.games.gen.LayoutGuard.Stamp
                    .parse(new GenMetaDao(plugin.database()).get(com.dierks.homecraft.games.gen.LayoutGuard.STAMP_KEY));
            return stamp != null && stamp.decision() == com.dierks.homecraft.games.gen.LayoutGuard.Decision.LEGACY
                    ? stamp.day() : null;
        } catch (SQLException | RuntimeException e) {
            return null;
        }
    }

    /** The places of {@link #sight()} in {@code world} ({@code w} when it is loaded). */
    private List<SightCheck.Place> places(GamesConfig.Parsed cfg, DailySettings st, String world, World w) {
        List<SightCheck.Place> out = new ArrayList<>();
        java.util.Map<String, GenService.SlotReport> engine = new java.util.HashMap<>();
        GenService running = engine();
        if (running != null) {
            for (GenService.SlotReport r : running.report()) {
                engine.put(r.id(), r);
            }
        }
        java.util.Map<String, String> meta;
        try {
            meta = new GenMetaDao(plugin.database()).like("gen.");
        } catch (SQLException | RuntimeException e) {
            meta = java.util.Map.of();
        }
        List<DailySettings.SlotConfig> all = new ArrayList<>(st.slots());
        all.addAll(st.archive().classics());
        for (DailySettings.SlotConfig c : all) {
            Slots.Def def = c.def();
            GenService.SlotReport r = engine.get(c.id());
            boolean stands = r != null ? r.wanted() || r.claimed() : c.enabled() && st.enabled();
            List<Box> halves = def == null ? List.of() : Regions.halves(c);
            if (def != null && !c.placed()) {
                // config can't say where it is (or it is held): it stands where it was claimed, if anywhere (GenService)
                halves = claimedHalves(def, meta.get(GenAdminKeys.claim(def.id())), world);
                stands = !halves.isEmpty();
            }
            if (def == null || !stands) {
                continue;
            }
            SightCheck.Kind kind = Slots.isClassic(def.id()) ? SightCheck.Kind.CLASSIC : SightCheck.Kind.SLOT;
            for (Box half : halves) {
                out.add(new SightCheck.Place(kind, def.id(), GenCopy.slotName(def, st.cadenceDays()), half));
            }
        }
        for (java.util.Map.Entry<String, String> e : meta.entrySet()) {
            int n = GenAdminKeys.plotOf(e.getKey());
            KeptPlot p = n < 1 ? null : KeptPlot.parse(n, e.getValue());
            if (p != null && p.world().equalsIgnoreCase(world)) {
                out.add(new SightCheck.Place(SightCheck.Kind.KEPT, Integer.toString(n), "the kept course \""
                        + p.courseId() + "\" (plot " + n + ")", p.box(), p.courseId()));
            }
        }
        out.addAll(stands(world));
        com.dierks.homecraft.games.clubhouse.ClubhouseSettings cs =
                cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC);
        GamesService g = games();
        Game club = g == null ? null : g.game(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC.id());
        boolean hand = club instanceof com.dierks.homecraft.games.clubhouse.Clubhouse c && c.running() && c.handBuilt();
        String clubClaim = meta.get(com.dierks.homecraft.games.clubhouse.ClubhouseRoom.CLAIM_KEY);
        // a block that can't be read (its origin, say) is closed: the room stands where it was claimed
        Box clubBox = cfg.readable(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC.id()) ? cs.box()
                : claimedBox(clubClaim, world);
        if (!hand && clubBox != null && (cfg.enabled() && cs.enabled() || clubClaim != null)) {
            out.add(new SightCheck.Place(SightCheck.Kind.CLUBHOUSE,
                    com.dierks.homecraft.games.clubhouse.ClubhouseRegions.NAME, "the Clubhouse", clubBox));
        }
        FallingFloorsSettings ff = cfg.settings(FallingFloors.SPEC);
        String arenaClaim = meta.get(ArenaService.CLAIM_KEY);
        Box arenaBox = cfg.readable(FallingFloors.SPEC.id()) ? ff.box() : claimedBox(arenaClaim, world);
        if (arenaBox != null && (cfg.enabled() && ff.enabled() || arenaClaim != null)) {
            out.add(new SightCheck.Place(SightCheck.Kind.ARENA, ArenaRegions.NAME, "Falling Floors", arenaBox));
        }
        com.dierks.homecraft.games.lava.LavaSettings lava = cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC);
        String lavaClaim = meta.get(com.dierks.homecraft.games.lava.LavaService.CLAIM_KEY);
        Box lavaBox = cfg.readable(com.dierks.homecraft.games.lava.FloorIsLava.SPEC.id()) ? lava.box()
                : claimedBox(lavaClaim, world);
        if (lavaBox != null && (cfg.enabled() && lava.enabled() || lavaClaim != null)) {
            out.add(new SightCheck.Place(SightCheck.Kind.LAVA, com.dierks.homecraft.games.lava.LavaRegions.NAME,
                    "The Floor Is Lava", lavaBox));
        }
        com.dierks.homecraft.games.castle.CastleSettings castle = cfg.settings(com.dierks.homecraft.games.castle.Castle.SPEC);
        String castleClaim = meta.get(com.dierks.homecraft.games.castle.CastleService.CLAIM_KEY);
        Box castleBox = cfg.readable(com.dierks.homecraft.games.castle.Castle.SPEC.id()) ? castle.box()
                : claimedBox(castleClaim, world);
        if (castleBox != null && (cfg.enabled() && castle.enabled() || castleClaim != null)) {
            out.add(new SightCheck.Place(SightCheck.Kind.CASTLE, com.dierks.homecraft.games.castle.CastleRegions.NAME,
                    com.dierks.homecraft.games.castle.CastleText.NAME, castleBox));
        }
        if (w != null) {
            org.bukkit.Location s = w.getSpawnLocation();
            out.add(new SightCheck.Place(SightCheck.Kind.SPAWN, "spawn", "the spawn of " + w.getName(),
                    new Box(s.getBlockX(), s.getBlockY(), s.getBlockZ(), s.getBlockX(), s.getBlockY(), s.getBlockZ())));
        }
        double[] safe = st.safeSpot();
        if (safe != null) {
            int x = (int) Math.floor(safe[0]);
            int y = (int) Math.floor(safe[1]);
            int z = (int) Math.floor(safe[2]);
            out.add(new SightCheck.Place(SightCheck.Kind.SAFE_SPOT, "safe_spot", "the safe spot (games.fresh.safe_spot)",
                    new Box(x, y, z, x, y, z)));
        }
        return out;
    }

    /**
     * The area line of a slot whose config doesn't place it: its spot can't be read ({@link GenService#UNPLACED}),
     * or it is held where it was built because config.yml couldn't be saved at the update ({@code held}, the
     * engine's own reason: ENG04).
     */
    static GamesCheck.Region unplaced(Slots.Def def, String name, String held) {
        return new GamesCheck.Region(def.id(), name, Slots.isClassic(def.id()), true,
                List.of(held != null ? held : GenService.UNPLACED), "where it was built", held != null);
    }

    /**
     * The halves of a slot config doesn't place (unreadable, or held) as they stand: where its claim says, in
     * {@code world}, at the sizes the claim RECORDED (ENG04: a held 0.36 boat is 128 x 16 x 128, never today's
     * 480 x 176 x 640 at its old spot); today's sizes only for a claim that names none. None when it isn't claimed
     * there.
     */
    static List<Box> claimedHalves(Slots.Def def, String claim, String world) {
        int[] at = Regions.claimOrigin(claim);
        if (at == null || !world.equalsIgnoreCase(Regions.claimWorld(claim))) {
            return List.of();
        }
        List<Box> recorded = Regions.claimHalves(claim);
        return recorded != null ? recorded : Regions.halves(def, at, Regions.claimGap(claim));
    }

    /**
     * The box a Clubhouse or arena claim ({@code world,x,y,z,sx,sy,sz}) names in {@code world}, or
     * {@code null} when it names none there.
     */
    static Box claimedBox(String claim, String world) {
        String[] p = claim == null ? new String[0] : claim.split(",");
        if (p.length != 7 || !p[0].trim().equalsIgnoreCase(world)) {
            return null;
        }
        try {
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) {
                v[i] = Integer.parseInt(p[i + 1].trim());
            }
            return v[3] < 1 || v[4] < 1 || v[5] < 1 ? null : Box.sized(v[0], v[1], v[2], v[3], v[4], v[5]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * The Race Night stands admins set for the kept and hand-built courses in {@code world}
     * ({@link SightCheck#stands}); none when they can't be read.
     */
    private List<SightCheck.Place> stands(String world) {
        try {
            GamesService g = games();
            GamesDao dao = g != null ? g.dao() : new GamesDao(plugin.database());
            java.util.Map<String, com.dierks.homecraft.games.trial.Course> courses = new java.util.HashMap<>();
            for (GamesDao.CourseRow row : dao.courses(Slots.GAME_TRIALS)) {
                com.dierks.homecraft.games.trial.Course c = com.dierks.homecraft.games.trial.CourseCodec
                        .decode(row.id(), row.data()).course();
                if (c != null) {
                    courses.put(row.id(), c);
                }
            }
            java.util.Map<String, String> meta = new com.dierks.homecraft.storage.EventDao(plugin.database(), dao)
                    .metaLike(com.dierks.homecraft.storage.EventDao.META + "stand.");
            return SightCheck.stands(meta, courses, world);
        } catch (SQLException | RuntimeException e) {
            return List.of();
        }
    }

    /**
     * Whether anything stands under {@code w}'s spawn, all the way down: a void world with no platform
     * lets someone arriving there fall. {@code null} when it can't be read.
     */
    private static Boolean footed(World w) {
        try {
            org.bukkit.Location s = w.getSpawnLocation();
            for (int y = s.getBlockY() - 1; y >= w.getMinHeight(); y--) {
                if (!w.getBlockAt(s.getBlockX(), y, s.getBlockZ()).getType().isAir()) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- end what players can see ----

    // ---- Falling Floors (EVENTS-DROPPER-SPEC §C.2 WP-F) ----

    /** Falling Floors from its config, the world, the claim and the running arena; read-only. */
    @Override
    public ArenaCheck.Facts arena() {
        GamesConfig.Parsed cfg = config();
        FallingFloorsSettings ff = cfg.settings(FallingFloors.SPEC);
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        Box box = ff.box();
        List<String> problems = List.of();
        if (w != null) {
            BukkitWorldPort port = new BukkitWorldPort(plugin, w);
            boolean listed = cfg.common().worlds().stream().anyMatch(x -> x.equalsIgnoreCase(w.getName()));
            List<Regions.Extra> others = new ArrayList<>(DailyCourses.clubhouseExtras(st, ff,
                    cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC),
                    cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC))); // WP-CH: apart from the Clubhouse
            others.addAll(castleBox(cfg));
            problems = ArenaRegions.problems(box, st, others,
                    Regions.handBuilt(rows()), new Regions.WorldFacts(w.getName(), listed, w.getMinHeight(),
                            w.getMaxHeight(), port.border(), port.spawn(), st.safeSpot()));
        }
        ArenaCheck.Claim claim;
        try {
            String c = new GenMetaDao(plugin.database()).get(ArenaService.CLAIM_KEY);
            claim = c == null ? ArenaCheck.Claim.UNCLAIMED
                    : c.equals(ArenaService.claimText(world, box)) ? ArenaCheck.Claim.CLAIMED : ArenaCheck.Claim.MOVED;
        } catch (SQLException | RuntimeException e) {
            claim = ArenaCheck.Claim.UNKNOWN;
        }
        GamesService g = games();
        Game game = g == null ? null : g.game(FallingFloors.SPEC.id());
        FallingFloors running = game instanceof FallingFloors f && f.running() ? f : null;
        return new ArenaCheck.Facts(cfg.enabled() && ff.enabled(), world, w != null, box.describe(), problems, claim,
                running == null ? null : running.closedWhy(), running != null && running.ready(), ff.roundSeconds(),
                cfg.common().restartTimes().isEmpty() ? 0 : cfg.common().restartHoldMinutes());
    }

    // ---- end Falling Floors ----

    // ---- The Floor Is Lava ----

    /** The Floor Is Lava from its config, the world, the claim and the running playroom; read-only. */
    @Override
    public LavaCheck.Facts lava() {
        GamesConfig.Parsed cfg = config();
        com.dierks.homecraft.games.lava.LavaSettings ls = cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC);
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        Box box = ls.box();
        List<String> problems = List.of();
        if (w != null) {
            BukkitWorldPort port = new BukkitWorldPort(plugin, w);
            boolean listed = cfg.common().worlds().stream().anyMatch(x -> x.equalsIgnoreCase(w.getName()));
            // apart from the arena and the Clubhouse, as its own host checks before it builds
            List<Regions.Extra> others = new ArrayList<>(DailyCourses.arenaExtras(cfg.settings(FallingFloors.SPEC)));
            others.addAll(DailyCourses.clubhouseExtras(st, cfg.settings(FallingFloors.SPEC),
                    cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC), ls));
            others.addAll(castleBox(cfg));
            problems = com.dierks.homecraft.games.lava.LavaRegions.problems(box, st, others, Regions.handBuilt(rows()),
                    new Regions.WorldFacts(w.getName(), listed, w.getMinHeight(), w.getMaxHeight(), port.border(),
                            port.spawn(), st.safeSpot()));
        }
        ArenaCheck.Claim claim;
        try {
            String c = new GenMetaDao(plugin.database()).get(com.dierks.homecraft.games.lava.LavaService.CLAIM_KEY);
            claim = c == null ? ArenaCheck.Claim.UNCLAIMED
                    : com.dierks.homecraft.games.lava.LavaService.claimedOrGrowing(c, world, box) // 0.57.0: it grows
                    ? ArenaCheck.Claim.CLAIMED : ArenaCheck.Claim.MOVED;
        } catch (SQLException | RuntimeException e) {
            claim = ArenaCheck.Claim.UNKNOWN;
        }
        GamesService g = games();
        Game game = g == null ? null : g.game(com.dierks.homecraft.games.lava.FloorIsLava.SPEC.id());
        com.dierks.homecraft.games.lava.FloorIsLava running =
                game instanceof com.dierks.homecraft.games.lava.FloorIsLava f && f.running() ? f : null;
        com.dierks.homecraft.games.clubhouse.ClubhouseSettings cs =
                cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC);
        boolean arcade = cfg.enabled() && cs.enabled() && cs.arcadeRoom();
        return new LavaCheck.Facts(cfg.enabled() && ls.enabled(), world, w != null, box.describe(), problems, claim,
                running == null ? null : running.closedWhy(), running != null && running.ready(), arcade,
                cs.arcadeGames().size() < com.dierks.homecraft.games.clubhouse.ClubhousePlanner.CABINETS);
    }

    // ---- end The Floor Is Lava ----

    // ---- Rosebell Castle ----

    /** Its box as its neighbours' own checks see it: only where the castle itself fits among them. */
    private static List<Regions.Extra> castleBox(GamesConfig.Parsed cfg) {
        return com.dierks.homecraft.games.castle.CastleRegions.extras(
                cfg.settings(com.dierks.homecraft.games.castle.Castle.SPEC), cfg.settings(DailyCourses.SPEC),
                cfg.settings(FallingFloors.SPEC), cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC),
                cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC));
    }

    /** Rosebell Castle from its config, the world, the claim and the running castle; read-only. */
    @Override
    public CastleCheck.Facts castle() {
        GamesConfig.Parsed cfg = config();
        com.dierks.homecraft.games.castle.CastleSettings s = cfg.settings(com.dierks.homecraft.games.castle.Castle.SPEC);
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        Box box = s.box();
        List<String> problems = List.of();
        if (w != null) {
            BukkitWorldPort port = new BukkitWorldPort(plugin, w);
            boolean listed = cfg.common().worlds().stream().anyMatch(x -> x.equalsIgnoreCase(w.getName()));
            // apart from everything else, as its own host checks before it builds
            List<Regions.Extra> others = com.dierks.homecraft.games.castle.CastleRegions.others(st,
                    cfg.settings(FallingFloors.SPEC), cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC),
                    cfg.settings(com.dierks.homecraft.games.lava.FloorIsLava.SPEC));
            problems = com.dierks.homecraft.games.castle.CastleRegions.problems(box, st, others, Regions.handBuilt(rows()),
                    new Regions.WorldFacts(w.getName(), listed, w.getMinHeight(), w.getMaxHeight(), port.border(),
                            port.spawn(), st.safeSpot()));
        }
        ArenaCheck.Claim claim;
        try {
            String c = new GenMetaDao(plugin.database()).get(com.dierks.homecraft.games.castle.CastleService.CLAIM_KEY);
            claim = c == null ? ArenaCheck.Claim.UNCLAIMED
                    : c.equals(com.dierks.homecraft.games.castle.CastleService.claimText(world, box))
                    ? ArenaCheck.Claim.CLAIMED : ArenaCheck.Claim.MOVED;
        } catch (SQLException | RuntimeException e) {
            claim = ArenaCheck.Claim.UNKNOWN;
        }
        com.dierks.homecraft.games.castle.Castle running = com.dierks.homecraft.games.castle.Castle.running(games());
        return new CastleCheck.Facts(cfg.enabled() && s.enabled(), world, w != null, box.describe(), problems, claim,
                running == null ? null : running.closedWhy(), running != null && running.ready());
    }

    // ---- end Rosebell Castle ----

    // ---- the Clubhouse (WP-CH) ----

    /** The Clubhouse from its config, the world, the claim and the running room; read-only. */
    @Override
    public ClubhouseCheck.Facts clubhouse() {
        GamesConfig.Parsed cfg = config();
        com.dierks.homecraft.games.clubhouse.ClubhouseSettings cs =
                cfg.settings(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC);
        DailySettings st = cfg.settings(DailyCourses.SPEC);
        String world = st.world().isBlank() ? (cfg.common().worlds().isEmpty() ? "" : cfg.common().worlds().get(0))
                : st.world();
        World w = world.isBlank() ? null : Bukkit.getWorld(world);
        Box box = cs.mainBox(); // 0.41.0: the main room's box is the claim's; the side rooms' is checked on its own
        List<String> problems = List.of();
        List<String> annexProblems = List.of();
        if (w != null) {
            BukkitWorldPort port = new BukkitWorldPort(plugin, w);
            boolean listed = cfg.common().worlds().stream().anyMatch(x -> x.equalsIgnoreCase(w.getName()));
            List<Regions.Extra> arena = new ArrayList<>(DailyCourses.arenaExtras(cfg.settings(FallingFloors.SPEC)));
            arena.addAll(castleBox(cfg));
            Regions.WorldFacts facts = new Regions.WorldFacts(w.getName(), listed, w.getMinHeight(), w.getMaxHeight(),
                    port.border(), port.spawn(), st.safeSpot());
            List<Regions.Area> handBuilt = Regions.handBuilt(rows());
            problems = com.dierks.homecraft.games.clubhouse.ClubhouseRegions.problems(box, st, arena, handBuilt, facts);
            if (cs.rooms().any()) {
                annexProblems = com.dierks.homecraft.games.clubhouse.ClubhouseRegions.problems(cs.annexBox(), st, arena,
                        handBuilt, facts);
            }
        }
        ArenaCheck.Claim claim;
        try {
            String c = new GenMetaDao(plugin.database()).get(com.dierks.homecraft.games.clubhouse.ClubhouseRoom.CLAIM_KEY);
            claim = c == null ? ArenaCheck.Claim.UNCLAIMED
                    : c.equals(com.dierks.homecraft.games.clubhouse.ClubhouseRoom.claimText(world, box))
                    ? ArenaCheck.Claim.CLAIMED : ArenaCheck.Claim.MOVED;
        } catch (SQLException | RuntimeException e) {
            claim = ArenaCheck.Claim.UNKNOWN;
        }
        GamesService g = games();
        Game game = g == null ? null : g.game(com.dierks.homecraft.games.clubhouse.Clubhouse.SPEC.id());
        com.dierks.homecraft.games.clubhouse.Clubhouse running =
                game instanceof com.dierks.homecraft.games.clubhouse.Clubhouse c && c.running() ? c : null;
        boolean hand = running != null && running.handBuilt();
        String handWorld = hand ? running.handWorld() : null;
        boolean handListed = handWorld != null && cfg.common().worlds().stream().anyMatch(x -> x.equalsIgnoreCase(handWorld));
        List<String> refused = new java.util.ArrayList<>();
        if (cs.arcadeRoom() && g != null) {
            com.dierks.homecraft.games.clubhouse.KidSet.resolve(cs.arcadeGames(), id -> {
                Game k = g.game(id);
                return k == null ? null : k.kind();
            }, com.dierks.homecraft.games.clubhouse.ClubhousePlanner.CABINETS, refused::add);
        }
        return new ClubhouseCheck.Facts(cfg.enabled() && cs.enabled(), hand, world, w != null, box.describe(),
                hand ? List.of() : problems, claim, running == null ? null : running.closedWhy(),
                running != null && running.ready(), running == null ? List.of() : running.handSpots(),
                running != null && running.handComplete(), handWorld, !hand || handListed, cs.rooms().any(),
                hand ? List.of() : annexProblems, running == null ? null : running.sideRooms(), refused);
    }

    // ---- end the Clubhouse ----

    @Override
    public GamesCheck.RaceNight raceNight() {
        GamesService g = games();
        if (g == null || !(g.game(com.dierks.homecraft.games.event.RaceNight.SPEC.id())
                instanceof com.dierks.homecraft.games.event.RaceNight r)) {
            return null;
        }
        List<GamesCheck.RaceNightLine> lines = new ArrayList<>();
        for (com.dierks.homecraft.games.event.RaceNight.Check c : g.guard(r, r::check,
                List.<com.dierks.homecraft.games.event.RaceNight.Check>of())) {
            lines.add(new GamesCheck.RaceNightLine(c.what(), c.fix()));
        }
        return new GamesCheck.RaceNight(r.switchedOn(), lines);
    }

    @Override
    public List<GamesCheck.Course> courses() {
        List<String> worlds = gamesWorlds();
        List<GamesCheck.Course> out = new ArrayList<>();
        for (GamesDao.CourseRow row : rows()) {
            if (Regions.hasGen(row.data())) {
                continue; // Fresh Courses' own: checked above
            }
            if (Slots.GAME_GOLF.equals(row.game())) {
                com.dierks.homecraft.games.golf.GolfCourse g;
                try {
                    g = com.dierks.homecraft.games.golf.CourseCodec.fromRow(row);
                } catch (RuntimeException e) {
                    out.add(new GamesCheck.Course(row.id(), true, row.world(), row.enabled(), worldLoaded(row.world()),
                            List.of("it can't be read (" + e.getMessage() + ")")));
                    continue;
                }
                out.add(new GamesCheck.Course(g.id(), true, g.world(), row.enabled(), worldLoaded(g.world()),
                        g.problems(worlds)));
            } else if (Slots.GAME_TRIALS.equals(row.game())) {
                com.dierks.homecraft.games.trial.Course c = null;
                try {
                    c = com.dierks.homecraft.games.trial.CourseCodec.decode(row.id(), row.data()).course();
                } catch (RuntimeException ignored) {
                    // reported below
                }
                if (c == null) {
                    out.add(new GamesCheck.Course(row.id(), false, row.world(), row.enabled(), worldLoaded(row.world()),
                            List.of("it can't be read")));
                    continue;
                }
                out.add(new GamesCheck.Course(c.id(), false, c.world(), row.enabled(), worldLoaded(c.world()),
                        c.problems(worlds), offGround(c)));
            }
        }
        return out;
    }

    /**
     * A hand-built parkour course's points that aren't on a block ({@code trial/Footing}), read from its world;
     * none while the world isn't loaded, or when it can't be read.
     */
    private static List<String> offGround(com.dierks.homecraft.games.trial.Course c) {
        World w = c.world().isBlank() ? null : Bukkit.getWorld(c.world());
        if (w == null) {
            return List.of();
        }
        try {
            return com.dierks.homecraft.games.trial.Footing.offGround(c,
                    (x, y, z) -> w.getBlockAt(x, y, z).getType().isSolid());
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    @Override
    public GamesCheck.Web web() {
        PluginConfig.WebDashboard dash = plugin.config().webDashboard();
        if (dash == null || !dash.enabled()) {
            return new GamesCheck.Web(false, false, null, 0, 0);
        }
        boolean token = dash.feedToken() != null && !dash.feedToken().isBlank();
        long now = plugin.clock().nowMillis();
        GamesService g = games();
        // as /api/arcade builds it, top lists included (MarketDashboardServer.arcadeJson)
        ArcadeFeed feed = new ArcadeFeed(plugin.getConfig().getBoolean("web.dashboard.arcade_show_names", false),
                g == null ? 0 : g.config().common().feedTop(),
                g == null ? null : com.dierks.homecraft.web.MarketDashboardServer.topBoards(g));
        String error = null;
        if (g != null && g.config().enabled()) {
            feed.common(g.config().common());
            for (Game game : g.games()) {
                if (!g.enabled(game)) {
                    continue;
                }
                try {
                    game.feed(feed); // directly, not through the guard: a failure is reported, the game stays open
                } catch (RuntimeException | LinkageError e) {
                    error = game.id() + "'s entry failed (" + e + ")";
                    break;
                }
            }
        }
        if (error != null) {
            return new GamesCheck.Web(true, token, error, feed.rows().size(), 0);
        }
        try {
            PluginConfig.Arcade arcade = plugin.config().arcade();
            String json;
            if (arcade == null || !arcade.enabled()) {
                json = feed.json(now, null, null, null, null, null);
            } else {
                ArcadeFeed.Scratch scratch = plugin.arcade() == null ? null
                        : ArcadeFeed.scratch(arcade.lotto(), plugin.arcade().pot());
                List<ArcadeFeed.PrizeRow> prizes = List.of();
                if (plugin.prizes() != null) {
                    List<PluginConfig.Prize> visible = new ArrayList<>();
                    for (PluginConfig.PrizeTab tab : PluginConfig.PrizeTab.values()) {
                        for (PluginConfig.Prize p : plugin.prizes().visible(tab)) {
                            // the +1 Home is only ever offered through the homes service, as on /api/arcade
                            if (p.type() != PluginConfig.PrizeType.HOME_SLOT || plugin.homes() != null) {
                                visible.add(p);
                            }
                        }
                    }
                    prizes = ArcadeFeed.prizes(visible);
                }
                List<ArcadeFeed.PackRow> packs = List.of();
                MiniService minis = plugin.miniService();
                if (plugin.packs() != null) {
                    packs = ArcadeFeed.packs(plugin.packs().packs(), id -> {
                        MiniDef def = minis == null ? null : minis.def(id);
                        return def == null ? null : def.rarity();
                    });
                }
                List<ArcadeFeed.AchievementRow> achievements = plugin.achievements() == null ? List.of()
                        : ArcadeFeed.achievements(plugin.achievements().all());
                feed.holidays(ArcadeFeed.holidays(plugin.config().holidayShows(), plugin.clock().today(),
                        plugin.clock().zone()));
                json = feed.json(now, null, scratch, prizes, packs, achievements);
            }
            return new GamesCheck.Web(true, token, null, feed.rows().size(), json.getBytes(StandardCharsets.UTF_8).length);
        } catch (RuntimeException | LinkageError e) {
            return new GamesCheck.Web(true, token, e.toString(), feed.rows().size(), 0);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------

    private GenService engine() {
        GamesService g = games();
        if (g == null) {
            return null;
        }
        Game game = g.game(Slots.DAILY);
        return game instanceof DailyCourses dc && g.enabled(game) ? dc.engine() : null;
    }

    private DayOfWeek weekStart() {
        PluginConfig.Quests q = plugin.config().quests();
        return q == null || q.weekStartsOn() == null ? DayOfWeek.MONDAY : q.weekStartsOn();
    }

    /** Every course row (time trials and golf), read-only; empty when they can't be read. */
    private List<GamesDao.CourseRow> rows() {
        GamesService g = games();
        GamesDao dao = g != null ? g.dao() : new GamesDao(plugin.database());
        List<GamesDao.CourseRow> out = new ArrayList<>();
        try {
            out.addAll(dao.courses(Slots.GAME_TRIALS));
            out.addAll(dao.courses(Slots.GAME_GOLF));
        } catch (SQLException e) {
            throw new IllegalStateException("the course rows can't be read: " + e.getMessage(), e);
        }
        return out;
    }

    /** A YAML file, or {@code null} when it is missing or can't be read. */
    private static YamlConfiguration yaml(File file) {
        if (!file.isFile()) {
            return null;
        }
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file);
            return y;
        } catch (Exception e) {
            return null;
        }
    }
}
