package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.cpu.CpuLevel;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuPlayers;
import com.dierks.homecraft.games.cpu.NpcBodies;
import com.dierks.homecraft.games.cpu.WorldNpcs;
import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Hide and Seek's NPC helpers (0.61.0): the NPC players who hide in a round, or seek in it, as mannequins (the NPC
 * players' own bodies, {@link NpcBodies}), moved here once a tick inside the NPC players' guard ({@link WorldNpcs}).
 *
 * <ul>
 *   <li><b>Hiding.</b> Each comes out by the start post and walks (the Clubhouse's own walk grid, {@link WalkGrid}) to
 *   its hiding spot ({@link HideSpots}) while the seeker counts, and crouches there. In the Mini World it is small, as
 *   a player is. Found, it stands up and waves. If the time runs out it glows where it hid, so everyone sees the spot.</li>
 *   <li><b>Seeking.</b> It stands facing the wall while everyone hides, then looks: an Easy one wanders slowly, mostly
 *   from hiding place to hiding place ({@link NpcSeeker}); a Normal or Hard one searches room by room, the hiding spots
 *   first ({@link SweepSeeker}), faster (never as fast as a person), and spots a hider further off when it is facing them
 *   ({@link HideRules#inView}). A Hard one also listens: a hider who walks or runs near it is heard (one who sneaks, only
 *   very near), and it stops, turns and goes to look there. It finds someone only when it can see them: a ray from its
 *   eyes through the real blocks, and no closed curtain in between ({@link HideCovers}). Before a curtain it stops a
 *   moment, lifts it and looks in ({@link SweepRun}). It is never told where anybody is.</li>
 *   <li>On Normal and Hard <b>a hider</b> still hidden may sneak to another spot when a looker comes close with no line to
 *   it ({@link HideRules#sneakNow}, {@link HideSneak}): once a round on Normal, twice on Hard, crouched, without a sound,
 *   freezing the moment anyone could see it.</li>
 * </ul>
 * The hiding spots are the great house's own ({@link HidePlaces}), dealt like cards ({@link HideDeck}), or worked out from
 * an older room ({@link HideNooks}). Somebody found steps out and waves; when the found sit out they walk home to the dance
 * floor then.
 *
 * <p>NPCs never touch money or tokens: nothing here pays anyone. Their name tags are hidden with the players' (the game's
 * team, {@link HideTags}). Main thread only.
 */
final class HideNpcs implements WorldNpcs {

    /** The NPC players' word for where an NPC in Hide and Seek is (never in two games at once). */
    static final String WHERE = "hide_seek";
    /** How often (ticks) the NPC seeker checks who it can see. */
    static final int SEE_EVERY = 4;
    /** A found NPC waves this many times. */
    static final int WAVES = 3;


    /**
     * A helper behind a closed curtain, door or lid is this big until it opens: a place is a block wide, and a pair of broad
     * shoulders, a sleeve or a hat would stick out through its picture and give them away.
     */
    static final double SNUG = 0.72;

    /** What a hider's walk is for. */
    private enum Going {
        /** To its first spot, while everyone hides. */
        SPOT,
        /** To another spot, crouched, unseen. */
        SNEAK,
        /** Home to the dance floor, found, to sit out. */
        HOME,
        /** Out from behind its curtain, found (or the time up), to wave. */
        OUT
    }

    /** One NPC in the round. */
    private static final class Body {
        final CpuPlayer npc;
        final boolean seeker;
        HideNooks.Nook spot;
        Going going = Going.SPOT;
        HideNooks.Nook to;
        int sneaks;
        long sneakedAt = -1;
        HideSneak.Walk sneak;
        boolean home;
        WalkGrid.Point at;
        float yaw;
        RegularWalk walk;
        int look;
        float lookFrom;
        /** Its size now ({@link #sizeOf}). */
        double size = 1;
        boolean tagged;
        int waves;
        boolean glowing;
        int looks;

        Body(CpuPlayer npc, boolean seeker, HideNooks.Nook spot) {
            this.npc = npc;
            this.seeker = seeker;
            this.spot = spot;
        }

        String key() {
            return "hide:" + npc.key();
        }
    }

    private final HideAndSeek game;
    private final SplittableRandom rng = new SplittableRandom();
    private final Map<UUID, Body> cast = new LinkedHashMap<>();
    private NpcBodies bodies;
    private CpuPlayers npcs;
    private HideRound round;
    private SweepSeeker sweep;
    private SweepRun run;
    private HideSight sight;
    private HideSeekSettings.Level level = new HideSeekSettings.Level(false, 1.6, 2.0, 2.0, 0, 0);
    private List<HideNooks.Nook> pool = List.of();
    private List<WalkGrid.Cell> homeCells = List.of();
    /** The last few things a helper did that a grown-up may want to read (the status). */
    private final java.util.ArrayDeque<String> notes = new java.util.ArrayDeque<>();
    private RegularWays ways;
    /** Plan 20: the hiding places' curtains, as they hang now, the house they are in, and where a sneak may go. */
    private HideCovers covers = HideCovers.NONE;
    private Box box;
    private WalkGrid grid;
    private List<HideNooks.Nook> sneakTo = List.of();
    /** How long a found helper's curtain stays open, and one a looker lifts (ticks). */
    static final int FLUNG_TICKS = 70;
    static final int LIFT_TICKS = 40;
    private NamespacedKey miniKey;
    private long ticks;
    /** The tick a helper last searched for a way to sneak off (it is the dear part: one a tick). */
    private long searchedAt = -1;

    HideNpcs(HideAndSeek game) {
        this.game = game;
    }

    // ---- the round's NPCs --------------------------------------------------------------------------------------

    /**
     * A round starts with these NPCs in it (each already claimed by the game): {@code seeker} seeks ({@code null}: a
     * player does), each of {@code hiders} hides at its spot. Their bodies come at the next tick.
     *
     * @param level what this round's helpers do (its skill level's)
     * @param pool  the area's hiding spots (a sneak's choices, a sweep's first places)
     */
    void begin(HideRound r, CpuPlayers c, CpuPlayer seeker, Map<CpuPlayer, HideNooks.Nook> hiders, ClubhouseSite site,
               List<Box> area, HideSeekSettings.Level level, List<HideNooks.Nook> pool) {
        clear();
        round = r;
        npcs = c;
        this.level = level;
        this.pool = List.copyOf(pool);
        Box box = site.box();
        ways = RegularWays.seek(site);
        WalkGrid grid = ways.grid();
        covers = game.covers();
        sight = HideSight.of(site.plan(), game.miniWorld()).with(covers);
        this.box = box;
        this.grid = grid;
        sneakTo = new ArrayList<>(pool);
        if (covers.any()) { // each a chance to be tried first, but nobody sneaks to where a shoe shows
            sneakTo.removeIf(n -> n.place() != null && n.place().level() == SkillLevel.EASY || n.potion());
            java.util.Collections.shuffle(sneakTo, new java.util.Random(rng.nextLong()));
        }
        homeCells = homeCells(grid, box);
        WalkGrid.Point post = postPoint(box);
        if (seeker != null) {
            Body b = new Body(seeker, true, null);
            ClubhouseSite.Spot s = HideSpots.count(box);
            b.at = new WalkGrid.Point(s.x(), s.y(), s.z());
            b.yaw = s.yaw();
            cast.put(seeker.id(), b);
            List<WalkGrid.Cell> cells = areaCells(ways, box, area);
            LookerBrain brain;
            if (level.sweep()) {
                sweep = new SweepSeeker(cells, pool, sight, level.view(), new java.util.Random(rng.nextLong()),
                        r.skill() == SkillLevel.HARD);
                brain = sweep;
            } else {
                brain = new NpcSeeker(cells, pool, new java.util.Random(rng.nextLong()));
            }
            run = new SweepRun(brain, covers, ways, b.at, b.yaw, level.speed(), level.hearing());
        }
        for (Map.Entry<CpuPlayer, HideNooks.Nook> e : hiders.entrySet()) {
            Body b = new Body(e.getKey(), false, e.getValue());
            b.at = post;
            b.yaw = HideSpots.POST_YAW;
            WalkGrid.Point to = e.getValue().point();
            List<RegularWalk.Leg> legs = ways.route(post, to, null);
            if (legs == null) {
                b.at = to;
            } else {
                b.walk = new RegularWalk(legs, b.yaw);
            }
            cast.put(e.getKey().id(), b);
        }
    }

    /** The places on the dance floor a found helper walks home to (the walk grid's cells in {@link HideSpots#watch}). */
    static List<WalkGrid.Cell> homeCells(WalkGrid grid, Box box) {
        Box home = HideSpots.watch(box);
        ClubhouseSite.Spot c = HideSpots.count(box);
        int floor = grid.floor(grid.at(c.x(), c.y(), c.z()));
        List<WalkGrid.Cell> out = new ArrayList<>();
        for (WalkGrid.Cell cell : grid.cellsOf(floor)) {
            if (!cell.seat() && home.contains(cell.cx(), cell.h(), cell.cz())) {
                out.add(cell);
            }
        }
        out.sort((a, b) -> a.x() != b.x() ? Integer.compare(a.x(), b.x()) : Integer.compare(a.z(), b.z()));
        return out;
    }

    /** The cells an NPC seeker may look at: the party floor's floor of the grid inside the area, no seats. */
    static List<WalkGrid.Cell> areaCells(WalkGrid grid, Box box, List<Box> area) {
        return areaCells(new RegularWays(grid, null, null, null), box, area);
    }

    /** {@link #areaCells(WalkGrid, Box, List)}, with the floors {@code ways}' stairs lead to. */
    static List<WalkGrid.Cell> areaCells(RegularWays ways, Box box, List<Box> area) {
        WalkGrid grid = ways.grid();
        ClubhouseSite.Spot c = HideSpots.count(box);
        WalkGrid.Cell start = grid.at(c.x(), c.y(), c.z());
        List<WalkGrid.Cell> out = new ArrayList<>();
        if (grid.floor(start) < 0) {
            return out;
        }
        for (int floor : ways.floorsFrom(start)) {
            for (WalkGrid.Cell cell : grid.cellsOf(floor)) {
                if (!cell.seat() && HideArea.contains(area, cell.cx(), cell.h(), cell.cz())) {
                    out.add(cell);
                }
            }
        }
        out.sort((a, b) -> a.x() != b.x() ? Integer.compare(a.x(), b.x())
                : a.z() != b.z() ? Integer.compare(a.z(), b.z()) : Integer.compare(a.y(), b.y()));
        return out;
    }

    private static WalkGrid.Point postPoint(Box box) {
        ClubhousePlanner.Place3 p = HideSpots.post(box);
        return new WalkGrid.Point(p.x(), p.y(), p.z());
    }

    /** Where NPC {@code id}'s body stands now (its feet), or {@code null}. */
    WalkGrid.Point where(UUID id) {
        Body b = cast.get(id);
        return b == null ? null : b.at;
    }

    /** The mannequin of NPC {@code id}, or {@code null}. */
    Mannequin body(UUID id) {
        Body b = cast.get(id);
        return b == null || bodies == null ? null : bodies.body(b.key());
    }

    /** Which NPC in the round {@code e} is the body of, or {@code null}. */
    UUID npcOf(Entity e) {
        if (e == null || bodies == null) {
            return null;
        }
        for (Map.Entry<UUID, Body> b : cast.entrySet()) {
            Mannequin m = bodies.body(b.getValue().key());
            if (m != null && m.getUniqueId().equals(e.getUniqueId())) {
                return b.getKey();
            }
        }
        return null;
    }

    /**
     * NPC {@code id} was found: it stands up, steps out from behind its curtain and waves (and then, when the found sit
     * out, walks home).
     */
    void found(UUID id) {
        Body b = cast.get(id);
        if (b != null) {
            b.walk = null;
            b.sneak = null;
            b.to = null;
            b.waves = WAVES;
            stepOut(b);
        }
    }

    /** Out of the place it is in, to the block before it. */
    private void stepOut(Body b) {
        HidePlace p = covers.any() ? covers.behind(b.at) : null;
        List<RegularWalk.Leg> legs = p == null ? null : ways.route(b.at, p.outside(box), null);
        if (legs != null) {
            b.walk = new RegularWalk(legs, b.yaw);
            b.going = Going.OUT;
        }
    }

    /** The spot NPC {@code id} hides in now (the one it is sneaking to, while it sneaks), or {@code null}. */
    HideNooks.Nook nook(UUID id) {
        Body b = cast.get(id);
        return b == null ? null : b.to != null ? b.to : b.spot;
    }

    /** How many times NPC {@code id} has sneaked to another spot this round. */
    int sneaks(UUID id) {
        Body b = cast.get(id);
        return b == null ? 0 : b.sneaks;
    }

    private void note(String line) {
        notes.addLast(line);
        while (notes.size() > 6) {
            notes.removeFirst();
        }
    }

    /** The time is up: every NPC still hidden comes out and glows. */
    void reveal() {
        for (Body b : cast.values()) {
            HideRound.Member m = round == null ? null : round.member(b.npc.id());
            if (!b.seeker && m != null && m.role() == HideRound.Role.HIDER) {
                b.glowing = true;
                b.waves = WAVES;
                stepOut(b);
            }
        }
    }

    // ---- WorldNpcs ---------------------------------------------------------------------------------------------

    @Override
    public void tick(CpuPlayers c, long tick) {
        npcs = c;
        ticks++;
        if (bodies == null) {
            bodies = new NpcBodies(c);
        }
        HideRound r = game.round();
        World w = game.world();
        if (r == null || r != round || r.phase() == HideRound.Phase.DONE || w == null) {
            if (!cast.isEmpty() || bodies.size() > 0) {
                clear();
            }
            return;
        }
        for (Body b : new ArrayList<>(cast.values())) {
            HideRound.Member m = r.member(b.npc.id());
            if (m == null || m.role() == HideRound.Role.OUT) {
                gone(b, w);
                continue;
            }
            if (b.seeker && m.role() == HideRound.Role.SEEKER) {
                seek(b, r, w);
            } else {
                hide(b, m, r, w);
            }
            show(b, m, r, w);
        }
        if (ticks % 20 == 0) {
            bodies.views(w);
        }
    }

    /** The seeker: still while counting, then a slow look about, finding whoever it gets near and can see. */
    private void seek(Body b, HideRound r, World w) {
        if (r.phase() == HideRound.Phase.COUNT) {
            return; // facing the wall, counting
        }
        if (r.phase() != HideRound.Phase.SEEK) {
            if (r.phase() == HideRound.Phase.END && r.outcome() == HideRound.Outcome.ALL_FOUND && ticks % 12 == 0) {
                bodies.swing(b.key()); // a cheer
            }
            return;
        }
        if (run != null) {
            sweep(b, r, w, game.now());
        }
    }

    /**
     * A seeker's tick ({@link SweepRun} walks it, pure). Here are its sounds, the curtains it lifts, its ears' news once a
     * second, and whoever it finds.
     */
    private void sweep(Body b, HideRound r, World w, long now) {
        SweepRun.Did did = SweepRun.Did.NOTHING;
        if (ticks % 20 == 0) {
            Map<UUID, SweepRun.Hider> hidden = new LinkedHashMap<>();
            for (HideRound.Member h : r.hidden()) {
                WalkGrid.Point p = game.feet(h);
                if (p != null) {
                    hidden.put(h.id(), new SweepRun.Hider(p, game.sneaking(h)));
                }
            }
            did = run.listen(hidden);
        }
        SweepRun.Did moved = run.tick(ticks);
        b.at = run.at();
        b.yaw = run.yaw();
        Location at = loc(w, b.at, b.yaw).add(0, 1.4, 0);
        if (did == SweepRun.Did.HEARD) {
            w.playSound(at, Sound.ENTITY_VILLAGER_AMBIENT, 0.7f, 1.7f); // "hm?"
            w.spawnParticle(Particle.NOTE, at.clone().add(0, 0.7, 0), 1, 0.1, 0.1, 0.1, 1.0);
            note(b.npc.name() + " heard something");
        } else if (moved == SweepRun.Did.LIFTED) {
            game.open(run.lifted(), LIFT_TICKS);
            bodies.swing(b.key());
            w.playSound(at, Sound.BLOCK_WOOL_STEP, 0.9f, 1.3f);
        } else if (moved == SweepRun.Did.ARRIVED) {
            w.playSound(at, Sound.ENTITY_FOX_SNIFF, 0.9f, 1.1f + rng.nextFloat() * 0.3f);
        }
        if (ticks % SEE_EVERY == 0) {
            spot(b, r, w, now);
        }
    }

    /**
     * Whoever the seeker is near enough to and can see is found: within its reach whichever way it faces, or (Normal,
     * Hard) within its view in front of it ({@link HideRules#inView}); always with a clear line to them.
     */
    private void spot(Body b, HideRound r, World w, long now) {
        Mannequin m = bodies.body(b.key());
        Location eye = m != null ? m.getEyeLocation() : loc(w, b.at, b.yaw).add(0, 1.6, 0);
        for (HideRound.Member h : r.hidden()) {
            WalkGrid.Point feet = game.feet(h);
            BoundingBox box = game.boxOf(h);
            if (feet == null || box == null || Math.abs(feet.y() - b.at.y()) > HideRules.NPC_UP) {
                continue;
            }
            double dist = Math.hypot(feet.x() - b.at.x(), feet.z() - b.at.z());
            boolean front = HideSight.inFront(b.at, b.yaw, feet, HideRules.VIEW_HALF);
            if (HideRules.inView(dist, front, level.reach(), level.view()) && seen(w, eye, box, m, covers)) {
                game.npcFound(h.id(), b.npc.id());
                return; // one at a time: a cheer each
            }
        }
    }

    /**
     * Whether a ray from {@code eye} reaches {@code box}'s middle, top or bottom without a block in the way, nor (plan 20)
     * a closed curtain.
     */
    static boolean seen(World w, Location eye, BoundingBox box, Entity self, HideCovers covers) {
        Vector from = eye.toVector();
        double cy = box.getCenterY();
        double[] ys = {cy, box.getMaxY() - 0.1, box.getMinY() + 0.15};
        for (double y : ys) {
            Vector to = new Vector(box.getCenterX(), y, box.getCenterZ());
            Vector dir = to.clone().subtract(from);
            double len = dir.length();
            if (len < 0.05) {
                return true;
            }
            if (covers.stops(from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ())) {
                continue;
            }
            RayTraceResult hit = w.rayTraceBlocks(eye, dir.normalize(), len, FluidCollisionMode.NEVER, true);
            if (hit == null || hit.getHitBlock() == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * A hider: walks to its spot while everyone hides, then crouches there; on Normal and Hard it may sneak to another
     * spot unseen; found, it stands and waves, and walks home when the found sit out.
     */
    private void hide(Body b, HideRound.Member m, HideRound r, World w) {
        boolean hidden = m.role() == HideRound.Role.HIDER;
        if (b.sneak != null) {
            sneakOn(b, r, w, hidden);
        } else if (b.walk != null && (b.going == Going.HOME || b.going == Going.OUT)) {
            b.walk.step();
            b.at = new WalkGrid.Point(b.walk.x(), b.walk.y(), b.walk.z());
            b.yaw = b.walk.yaw();
            if (b.walk.done()) {
                b.walk = null;
                b.yaw = b.going == Going.OUT ? b.yaw : 0f; // facing the room
            }
        } else if (b.walk != null) {
            if (r.phase() == HideRound.Phase.COUNT && ticks % 10 == 0 && crowded(b, r)) {
                elsewhere(b);
            }
            if (r.phase() == HideRound.Phase.COUNT || r.phase() == HideRound.Phase.SEEK) {
                b.walk.step();
                b.at = new WalkGrid.Point(b.walk.x(), b.walk.y(), b.walk.z());
                b.yaw = b.walk.yaw();
                if (b.walk.done() || (r.phase() == HideRound.Phase.SEEK && hidden && r.seeking(game.now()) > 1_000)) {
                    WalkGrid.Point end = b.walk.end();
                    b.at = end; // the seeking has started: it is there
                    b.walk = null;
                    b.yaw = RegularSpots.wrap(b.yaw + 180f); // backs into its spot, facing out
                }
            }
        } else if (hidden && r.phase() == HideRound.Phase.COUNT && ticks % 10 == 0 && crowded(b, r)) {
            elsewhere(b); // a child came in after it: this place is hers
        } else if (hidden && level.moves() > 0 && r.phase() == HideRound.Phase.SEEK && ticks % 10 == 0) {
            sneakOff(b, r, w);
        }
        if (b.waves > 0 && ticks % 10 == 0) {
            bodies.swing(b.key());
            b.waves--;
            if (b.waves == 0 && !hidden && !r.foundHelps() && r.phase() == HideRound.Phase.SEEK && !b.home) {
                goHome(b);
            }
        }
    }

    /** Whether a real hider is in {@code b}'s place, or right beside it. */
    private boolean crowded(Body b, HideRound r) {
        if (b.spot == null || b.spot.place() == null) {
            return false;
        }
        WalkGrid.Point at = b.spot.point();
        for (HideRound.Member m : r.hidden()) {
            WalkGrid.Point p = m.npc() ? null : game.feet(m);
            if (p != null && (b.spot.place().holds(box, p.x(), p.y(), p.z())
                    || Math.abs(p.y() - at.y()) < 2 && Math.hypot(p.x() - at.x(), p.z() - at.z()) < 1.5)) {
                return true;
            }
        }
        return false;
    }

    /** Another place for {@code b}, while everyone hides. */
    private void elsewhere(Body b) {
        List<HideNooks.Nook> taken = new ArrayList<>();
        for (Body o : cast.values()) {
            if (!o.seeker && o.spot != null) {
                taken.add(o.spot);
            }
        }
        HideNooks.Nook to = game.another(pool, taken);
        List<RegularWalk.Leg> legs = to == null ? null : ways.route(b.at, to.point(), null);
        if (legs != null) {
            b.spot = to;
            b.walk = new RegularWalk(legs, b.yaw);
        }
    }

    /** Where everyone who may find a hider stands now (their feet): real players and the NPC seeker. */
    private List<WalkGrid.Point> lookers(HideRound r) {
        List<WalkGrid.Point> out = new ArrayList<>();
        for (HideRound.Member f : r.finders()) {
            WalkGrid.Point p = game.feet(f);
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /** Whether any real looker has a clear line (the live ray, whichever way they face) to {@code body}. */
    private boolean watched(HideRound r, World w, Mannequin body) {
        if (body == null) {
            return false;
        }
        for (HideRound.Member f : r.finders()) {
            if (f.npc()) {
                Mannequin eyes = body(f.id());
                if (eyes != null && seen(w, eyes.getEyeLocation(), body.getBoundingBox(), eyes, covers)) {
                    return true;
                }
                continue;
            }
            org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(f.id());
            if (p != null && p.getWorld() == w && seen(w, p.getEyeLocation(), body.getBoundingBox(), p, covers)) {
                return true;
            }
        }
        return false;
    }

    /** A helper still hidden thinks about sneaking off: only by {@link HideRules#sneakNow}, only with an unseen way. */
    private void sneakOff(Body b, HideRound r, World w) {
        List<WalkGrid.Point> lookers = lookers(r);
        if (lookers.isEmpty()) {
            return;
        }
        long now = game.now();
        double nearest = HideSneak.nearest(b.at, lookers);
        long since = b.sneakedAt < 0 ? Long.MAX_VALUE : now - b.sneakedAt;
        if (b.sneaks >= level.moves() || nearest > HideRules.SNEAK_NEAR) {
            return; // the cheap half first
        }
        boolean seen = HideSneak.seen(sight, b.at, lookers) || watched(r, w, bodies.body(b.key()));
        if (!HideRules.sneakNow(seen, nearest, b.sneaks, level.moves(), since, r.seeking(now))) {
            return;
        }
        List<HideNooks.Nook> taken = new ArrayList<>();
        for (Body o : cast.values()) {
            if (o != b && !o.seeker) {
                if (o.spot != null) {
                    taken.add(o.spot);
                }
                if (o.to != null) {
                    taken.add(o.to);
                }
            }
        }
        if (b.spot != null) {
            taken.add(b.spot);
        }
        if (searchedAt == ticks) {
            return; // one search for a way a tick, whoever wants one: this helper thinks again in half a second
        }
        searchedAt = ticks;
        for (HideRound.Member m : r.hidden()) { // nor where a child hides
            WalkGrid.Point p = m.npc() ? null : game.feet(m);
            for (HideNooks.Nook n : p == null ? List.<HideNooks.Nook>of() : sneakTo) {
                if (Math.hypot(n.point().x() - p.x(), n.point().z() - p.z()) < HideNooks.APART) {
                    taken.add(n);
                }
            }
        }
        HideSneak.Plan plan = HideSneak.where(sneakTo, b.at, taken, lookers, ways, sight);
        if (plan == null) {
            b.sneakedAt = now - HideRules.SNEAK_WAIT_MS + 3_000; // nowhere to go unseen: think again in three seconds
            return;
        }
        b.sneak = new HideSneak.Walk(plan.route(), b.yaw, sight);
        b.going = Going.SNEAK;
        b.to = plan.to();
        b.sneaks++;
        note(b.npc.name() + " sneaks to " + plan.to().name() + " (a looker " + Math.round(nearest * 10) / 10.0
                + " blocks off, no line to it)");
    }

    /** A sneaking helper's tick: a step only while nobody has a line to it, or to where the step would take it. */
    private void sneakOn(Body b, HideRound r, World w, boolean hidden) {
        if (!hidden || r.phase() != HideRound.Phase.SEEK) {
            b.sneak = null; // found on the way, or the round over
            b.to = null;
            return;
        }
        HideSneak.Walk.Did did = b.sneak.tick(lookers(r), watched(r, w, bodies.body(b.key())));
        b.at = b.sneak.at();
        b.yaw = b.sneak.yaw();
        switch (did) {
            case ARRIVED -> settle(b, true);
            case GAVE_UP -> settle(b, false); // it can't get on: it hides where it is
            default -> {
            }
        }
    }

    /** A sneak is over: at its new spot ({@code there}), or stopped on the way. */
    private void settle(Body b, boolean there) {
        b.sneak = null;
        if (there && b.to != null) {
            b.spot = b.to;
            b.yaw = RegularSpots.wrap(b.yaw + 180f);
        } else {
            note(b.npc.name() + " stopped on the way (someone could see it) and hides where it is");
        }
        b.to = null;
        b.sneakedAt = game.now();
    }

    /** A found helper walks home to the dance floor to sit out (a place of its own there). */
    private void goHome(Body b) {
        b.home = true;
        if (homeCells.isEmpty() || ways == null) {
            return;
        }
        int at = Math.floorMod(b.npc.key().hashCode(), homeCells.size());
        for (int n = 0; n < homeCells.size(); n++) {
            WalkGrid.Cell cell = homeCells.get((at + n * 7) % homeCells.size());
            boolean free = true;
            for (Body o : cast.values()) {
                free &= o == b || o.at == null || Math.hypot(o.at.x() - cell.cx(), o.at.z() - cell.cz()) > 1.2;
            }
            List<RegularWalk.Leg> legs = free ? ways.route(b.at, RegularWays.centre(cell), null) : null;
            if (legs != null) {
                b.walk = new RegularWalk(legs, b.yaw);
                b.going = Going.HOME;
                return;
            }
        }
    }

    /** Its body where it is now, the size it should be, its name tag hidden, glowing when revealed. */
    private void show(Body b, HideRound.Member m, HideRound r, World w) {
        boolean crouched = !b.seeker && b.walk == null
                && m.role() == HideRound.Role.HIDER && r.phase() != HideRound.Phase.END;
        Mannequin body = bodies.place(b.key(), b.npc, CpuLevel.EASY, loc(w, b.at, b.yaw),
                crouched ? Pose.SNEAKING : Pose.STANDING, false, false);
        if (body == null) {
            return;
        }
        if (!b.tagged) {
            b.tagged = game.tags().on(body.getUniqueId().toString());
            body.setCustomNameVisible(false);
        }
        // small where a player is (the Mini World, Mouse Town), in a hole one block high, and all the way to one it hides in
        boolean small = sight != null && sight.scale(b.at) < 1 || !b.seeker && b.spot != null && b.spot.potion() && !b.home;
        double size = sizeOf(small, crouched, covers, b.at);
        if (size != b.size) {
            if (small || b.size == PartyRoom.MINI) { // (nothing tells of one that only makes itself thin)
                w.spawnParticle(small ? Particle.WAX_ON : Particle.WAX_OFF, loc(w, b.at, 0).add(0, 0.5, 0), 8, 0.2,
                        0.4, 0.2, 0.0);
            }
            size(body, size);
            b.size = size;
        }
        if (b.glowing != body.isGlowing()) {
            body.setGlowing(b.glowing);
        }
    }

    /**
     * How big a helper is: the Mini World's size where a player would have it; {@link #SNUG} while it crouches behind
     * something closed, where nobody sees it; else its own.
     */
    static double sizeOf(boolean small, boolean crouched, HideCovers covers, WalkGrid.Point at) {
        return small ? PartyRoom.MINI : crouched && covers.shuts(at) ? SNUG : 1;
    }

    /** This size on a mannequin: a transient modifier of its own, as a player's. */
    private void size(Mannequin m, double size) {
        if (miniKey == null) {
            miniKey = game.games().plugin() == null ? null : new NamespacedKey(game.games().plugin(), "hide_seek_mini");
        }
        AttributeInstance a = miniKey == null ? null : m.getAttribute(Attribute.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(miniKey);
        if (size != 1) {
            a.addTransientModifier(new AttributeModifier(miniKey, size - 1,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
        }
    }

    /** NPC {@code b} goes home: a puff where it stood, its body down, its name tag back, free for other games. */
    private void gone(Body b, World w) {
        if (w != null && b.at != null) {
            w.spawnParticle(Particle.POOF, loc(w, b.at, 0).add(0, 0.8, 0), 12, 0.25, 0.5, 0.25, 0.02);
        }
        down(b);
        cast.remove(b.npc.id());
    }

    private void down(Body b) {
        if (bodies != null) {
            Mannequin m = bodies.body(b.key());
            if (m != null) {
                game.tags().off(m.getUniqueId().toString(), null);
            }
            bodies.remove(b.key());
        }
        if (npcs != null) {
            npcs.release(b.npc, WHERE);
        }
    }

    private static Location loc(World w, WalkGrid.Point p, float yaw) {
        return new Location(w, p.x(), p.y(), p.z(), yaw, 0f);
    }

    /** Every NPC goes home (the round over, the game stopping, the NPC players switched off). */
    @Override
    public void clear() {
        World w = game.world();
        for (Body b : new ArrayList<>(cast.values())) {
            gone(b, w);
        }
        cast.clear();
        if (bodies != null) {
            bodies.clear();
        }
        round = null;
        sweep = null;
        run = null;
        sight = null;
        pool = List.of();
        homeCells = List.of();
        sneakTo = List.of();
        covers = HideCovers.NONE;
        notes.clear();
        ways = null;
    }

    /** Whether NPC {@code id} has a body in this round now (the NPC players are on and it is drawn). */
    boolean present(UUID id) {
        return cast.containsKey(id);
    }

    @Override
    public String statusLine() {
        if (cast.isEmpty()) {
            return "Hide and Seek: no NPC in a round";
        }
        List<String> who = new ArrayList<>();
        for (Body b : cast.values()) {
            who.add(b.npc.name() + (b.seeker ? " (looking" + (sweep == null ? "" : ", " + sweep.left() + " places left"
                    + (sweep.sweeps() > 0 ? ", time round " + (sweep.sweeps() + 1) : "")) + ")"
                    : b.spot == null ? "" : " (" + (b.home ? "home" : b.to != null ? "sneaking to " + b.to.name()
                    : b.spot.name()) + (b.sneaks > 0 ? "; sneaked " + b.sneaks : "") + ")"));
        }
        return "Hide and Seek NPCs: " + String.join(", ", who) + (notes.isEmpty() ? "" : " - " + String.join("; ", notes));
    }
}
