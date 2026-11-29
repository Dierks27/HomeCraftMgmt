package com.dierks.homecraft.games.clubhouse;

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
 *   <li><b>Seeking.</b> It stands facing the wall while everyone hides, then looks about slowly
 *   ({@link HideRules#npcPerTick}, under half a person's walk): a place in the area ({@link NpcSeeker}), a sniff and a
 *   look round, the next place. It finds someone when it gets within {@code npc_reach} of them along the floor and can
 *   see them (a ray from its eyes). Nobody ever sees it walk through a hedge: it only walks the grid.</li>
 * </ul>
 * NPCs never touch money or tokens: nothing here pays anyone. Their name tags are hidden with the players' (the game's
 * team, {@link HideTags}). Main thread only.
 */
final class HideNpcs implements WorldNpcs {

    /** The NPC players' word for where an NPC in Hide and Seek is (never in two games at once). */
    static final String WHERE = "hide_seek";
    /** How often (ticks) the NPC seeker checks who it can see. */
    static final int SEE_EVERY = 4;
    /** A found NPC waves this many times. */
    static final int WAVES = 3;

    /** One NPC in the round. */
    private static final class Body {
        final CpuPlayer npc;
        final boolean seeker;
        final HideSpots.Spot spot;
        WalkGrid.Point at;
        float yaw;
        RegularWalk walk;
        int look;
        float lookFrom;
        boolean small;
        boolean tagged;
        int waves;
        boolean glowing;
        int looks;

        Body(CpuPlayer npc, boolean seeker, HideSpots.Spot spot) {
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
    private NpcSeeker brain;
    private RegularWays ways;
    private NamespacedKey miniKey;
    private long ticks;

    HideNpcs(HideAndSeek game) {
        this.game = game;
    }

    // ---- the round's NPCs --------------------------------------------------------------------------------------

    /**
     * A round starts with these NPCs in it (each already claimed by the game): {@code seeker} seeks ({@code null}: a
     * player does), each of {@code hiders} hides at its spot. Their bodies come at the next tick.
     */
    void begin(HideRound r, CpuPlayers c, CpuPlayer seeker, Map<CpuPlayer, HideSpots.Spot> hiders, ClubhouseSite site,
               List<Box> area) {
        clear();
        round = r;
        npcs = c;
        Box box = site.box();
        WalkGrid grid = WalkGrid.of(site.plan(), List.of());
        ways = new RegularWays(grid, null, null, null);
        WalkGrid.Point post = postPoint(box);
        if (seeker != null) {
            Body b = new Body(seeker, true, null);
            ClubhouseSite.Spot s = HideSpots.count(box);
            b.at = new WalkGrid.Point(s.x(), s.y(), s.z());
            b.yaw = s.yaw();
            cast.put(seeker.id(), b);
            brain = new NpcSeeker(areaCells(grid, box, area), new java.util.Random(rng.nextLong()));
        }
        for (Map.Entry<CpuPlayer, HideSpots.Spot> e : hiders.entrySet()) {
            Body b = new Body(e.getKey(), false, e.getValue());
            b.at = post;
            b.yaw = HideSpots.POST_YAW;
            WalkGrid.Point to = HideSpots.point(box, e.getValue());
            WalkGrid.Cell end = grid.at(to);
            List<RegularWalk.Leg> legs = end == null ? null
                    : ways.route(post, new WalkGrid.Point(to.x(), end.h(), to.z()), null);
            if (legs == null) {
                b.at = end == null ? to : RegularWays.centre(end);
            } else {
                b.walk = new RegularWalk(legs, b.yaw);
            }
            cast.put(e.getKey().id(), b);
        }
    }

    /** The cells an NPC seeker may look at: the party floor's floor of the grid inside the area, no seats. */
    static List<WalkGrid.Cell> areaCells(WalkGrid grid, Box box, List<Box> area) {
        ClubhouseSite.Spot c = HideSpots.count(box);
        int floor = grid.floor(grid.at(c.x(), c.y(), c.z()));
        List<WalkGrid.Cell> out = new ArrayList<>();
        if (floor < 0) {
            return out;
        }
        for (WalkGrid.Cell cell : grid.cellsOf(floor)) {
            if (!cell.seat() && HideArea.contains(area, cell.cx(), cell.h(), cell.cz())) {
                out.add(cell);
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

    /** NPC {@code id} was found: it stands up and waves. */
    void found(UUID id) {
        Body b = cast.get(id);
        if (b != null) {
            b.walk = null;
            b.waves = WAVES;
        }
    }

    /** The time is up: every NPC still hidden glows where it hid. */
    void reveal() {
        for (Body b : cast.values()) {
            HideRound.Member m = round == null ? null : round.member(b.npc.id());
            if (!b.seeker && m != null && m.role() == HideRound.Role.HIDER) {
                b.glowing = true;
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
                hide(b, m, r);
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
        long now = game.now();
        if (b.walk != null) {
            b.walk.step();
            b.at = new WalkGrid.Point(b.walk.x(), b.walk.y(), b.walk.z());
            b.yaw = b.walk.yaw();
            if (b.walk.done()) {
                b.walk = null;
                b.look = brain == null ? 20 : brain.lookTicks();
                b.lookFrom = b.yaw;
                b.looks++;
                Location at = loc(w, b.at, b.yaw).add(0, 1.4, 0);
                w.playSound(at, Sound.ENTITY_FOX_SNIFF, 0.9f, 1.1f + rng.nextFloat() * 0.3f);
                if (b.looks % 2 == 0) {
                    w.playSound(at, Sound.ENTITY_VILLAGER_AMBIENT, 0.6f, 1.6f); // "hmm?"
                }
            }
        } else if (b.look > 0) {
            b.look--;
            b.yaw = RegularSpots.wrap(b.lookFrom + (float) (55 * Math.sin(b.look / 7.0)));
        } else if (brain != null) {
            List<WalkGrid.Point> hidden = new ArrayList<>();
            for (HideRound.Member h : r.hidden()) {
                WalkGrid.Point p = game.feet(h);
                if (p != null) {
                    hidden.add(p);
                }
            }
            WalkGrid.Cell to = brain.next(b.at, r.progress(now), hidden);
            List<RegularWalk.Leg> legs = to == null ? null : ways.route(b.at, RegularWays.centre(to), null);
            if (legs == null) {
                b.look = 10; // nowhere to go from here this time: look about, then try another place
                b.lookFrom = b.yaw;
            } else {
                b.walk = new RegularWalk(legs, b.yaw, HideRules.npcPerTick(game.settings().npcSpeed()));
            }
        }
        if (ticks % SEE_EVERY == 0) {
            spot(b, r, w, now);
        }
    }

    /** Whoever the seeker is near enough to and can see is found. */
    private void spot(Body b, HideRound r, World w, long now) {
        Mannequin m = bodies.body(b.key());
        Location eye = m != null ? m.getEyeLocation() : loc(w, b.at, b.yaw).add(0, 1.6, 0);
        double reach = game.settings().npcReach();
        for (HideRound.Member h : r.hidden()) {
            WalkGrid.Point feet = game.feet(h);
            BoundingBox box = game.boxOf(h);
            if (feet == null || box == null) {
                continue;
            }
            if (HideRules.near(b.at.x(), b.at.y(), b.at.z(), feet.x(), feet.y(), feet.z(), reach, HideRules.NPC_UP)
                    && seen(w, eye, box, m)) {
                game.npcFound(h.id(), b.npc.id());
                return; // one at a time: a cheer each
            }
        }
    }

    /** Whether a ray from {@code eye} reaches {@code box}'s middle, top or bottom without a block in the way. */
    static boolean seen(World w, Location eye, BoundingBox box, Entity self) {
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
            RayTraceResult hit = w.rayTraceBlocks(eye, dir.normalize(), len, FluidCollisionMode.NEVER, true);
            if (hit == null || hit.getHitBlock() == null) {
                return true;
            }
        }
        return false;
    }

    /** A hider: walks to its spot while everyone hides, then crouches there; found, it stands and waves. */
    private void hide(Body b, HideRound.Member m, HideRound r) {
        if (b.walk != null) {
            if (r.phase() == HideRound.Phase.COUNT || r.phase() == HideRound.Phase.SEEK) {
                b.walk.step();
                b.at = new WalkGrid.Point(b.walk.x(), b.walk.y(), b.walk.z());
                b.yaw = b.walk.yaw();
                if (b.walk.done() || (r.phase() == HideRound.Phase.SEEK && m.role() == HideRound.Role.HIDER
                        && r.seeking(game.now()) > 1_000)) {
                    WalkGrid.Point end = b.walk.end();
                    b.at = end; // the seeking has started: it is there
                    b.walk = null;
                    b.yaw = RegularSpots.wrap(b.yaw + 180f); // backs into its spot, facing out
                }
            }
        }
        if (b.waves > 0 && ticks % 10 == 0) {
            bodies.swing(b.key());
            b.waves--;
        }
    }

    /** Its body where it is now, the size it should be, its name tag hidden, glowing when revealed. */
    private void show(Body b, HideRound.Member m, HideRound r, World w) {
        boolean crouched = !b.seeker && b.walk == null && m.role() == HideRound.Role.HIDER
                && r.phase() != HideRound.Phase.END;
        Mannequin body = bodies.place(b.key(), b.npc, CpuLevel.EASY, loc(w, b.at, b.yaw),
                crouched ? Pose.SNEAKING : Pose.STANDING, false, false);
        if (body == null) {
            return;
        }
        if (!b.tagged) {
            b.tagged = game.tags().on(body.getUniqueId().toString());
            body.setCustomNameVisible(false);
        }
        Box mini = game.miniWorld();
        boolean small = mini != null && mini.contains(b.at.x(), b.at.y() + 0.1, b.at.z());
        if (small != b.small) {
            size(body, small);
            b.small = small;
            w.spawnParticle(small ? Particle.WAX_ON : Particle.WAX_OFF, loc(w, b.at, 0).add(0, 0.5, 0), 8, 0.2,
                    0.4, 0.2, 0.0);
        }
        if (b.glowing != body.isGlowing()) {
            body.setGlowing(b.glowing);
        }
    }

    /** The Mini World's size on a mannequin: a transient modifier of its own, as a player's. */
    private void size(Mannequin m, boolean small) {
        if (miniKey == null) {
            miniKey = game.games().plugin() == null ? null : new NamespacedKey(game.games().plugin(), "hide_seek_mini");
        }
        AttributeInstance a = miniKey == null ? null : m.getAttribute(Attribute.SCALE);
        if (a == null) {
            return;
        }
        a.removeModifier(miniKey);
        if (small) {
            a.addTransientModifier(new AttributeModifier(miniKey, PartyRoom.MINI - 1,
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
        brain = null;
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
            who.add(b.npc.name() + (b.seeker ? " (looking)" : b.spot == null ? "" : " (" + b.spot.name() + ")"));
        }
        return "Hide and Seek NPCs: " + String.join(", ", who);
    }
}
