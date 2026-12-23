package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.BallArt;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The generated room's decoration that isn't blocks (0.42.0; {@link ClubhousePlanner#decor}): the Feast Pot on its
 * table, the bar's bottles and glasses, the jukebox's records, the putting green's flag, ball and putter, and the
 * Arcade Room's prizes. Each is one display, a game entity ({@link WorldEntities#tag}): never saved, swept at every
 * start, made once and left alone while it stands (only a chunk unload or a moved room makes one again), so nothing
 * flickers. Steam rises from the Feast Pot while anyone is in. Nothing here can be taken, broken or tapped.
 *
 * <p>An owner-built room has none (its decoration is the owner's). A saved room (edit mode) keeps them where the
 * generated room has them.
 *
 * <p><b>0.61.0, the ball pit's balls</b> ({@code hcm:ball_<colour>}, {@link BallArt}) are drawn by HCM's pack. Each ball
 * is two displays in one place, both hidden until a player's view is set ({@link #views}): its model, shown to players
 * whose pack loaded ({@link PackModels#drawsFor(Player)}), and a firework star of its colour, shown to everyone else.
 * Each player is sent only the one they see, so a client draws the pit's hundred-odd balls once; {@link BallPit} moves
 * the two together.
 */
final class ClubDecor {

    private final Clubhouse club;
    private final Map<String, Shown> shown = new HashMap<>();
    private int beat;

    /** A decoration standing: its display, and (0.61.0, a ball) its stand-in for players without the pack, or null. */
    private record Shown(ClubhousePlanner.Prop prop, UUID id, UUID plain) {
    }

    /** 0.61.0: each player's view of the balls as last set: who they were, model or stand-in, at which generation. */
    private record Applied(Player player, boolean models, int generation) {
    }

    private final Map<UUID, Applied> applied = new HashMap<>();
    /** Goes up whenever a ball's displays are made again: every view is set again. */
    private int generation;
    /** 0.62.0: decoration that comes and goes with the date (Christmas's), for a room ({@code null}: none). */
    private java.util.function.Function<ClubhouseRoom, List<ClubhousePlanner.Prop>> extra;
    /** 0.62.0: each twinkling light's brightness as last set (true: full). */
    private final Map<String, Boolean> twinkled = new HashMap<>();

    ClubDecor(Clubhouse club) {
        this.club = club;
    }

    /** 0.62.0: decoration by the date for the room open now, drawn with the room's own (Christmas, {@link ChristmasDecor}). */
    void extra(java.util.function.Function<ClubhouseRoom, List<ClubhousePlanner.Prop>> more) {
        this.extra = more;
    }

    /** The room's own decoration and (0.62.0) the date's. */
    private List<ClubhousePlanner.Prop> props(ClubhouseRoom room) {
        if (room == null) {
            return List.of();
        }
        List<ClubhousePlanner.Prop> own = room.decor();
        List<ClubhousePlanner.Prop> more = List.of();
        if (extra != null && !own.isEmpty()) { // only in HCM's own room (an owner-built one has no decor of ours)
            try {
                more = extra.apply(room);
            } catch (RuntimeException e) {
                more = List.of(); // the date's decoration is never the room's trouble
            }
        }
        if (more.isEmpty()) {
            return own;
        }
        List<ClubhousePlanner.Prop> all = new java.util.ArrayList<>(own);
        all.addAll(more);
        return all;
    }

    /** Once a second while the room is open. */
    void second(ClubhouseRoom room, boolean anyoneIn) {
        List<ClubhousePlanner.Prop> props = props(room);
        World w = room == null ? null : Bukkit.getWorld(room.world());
        if (w == null || props.isEmpty()) {
            remove();
            return;
        }
        Set<String> keep = new HashSet<>();
        for (ClubhousePlanner.Prop p : props) {
            keep.add(p.key());
            Shown s = shown.get(p.key());
            Entity e = s == null ? null : Bukkit.getEntity(s.id());
            Entity plain = s == null || s.plain() == null ? null : Bukkit.getEntity(s.plain());
            boolean whole = e != null && e.isValid() && (s.plain() == null || (plain != null && plain.isValid()));
            if (s != null && s.prop().equals(p) && whole) {
                continue; // as it is
            }
            if (!w.isChunkLoaded((int) Math.floor(p.x()) >> 4, (int) Math.floor(p.z()) >> 4)) {
                continue;
            }
            // whatever stood here comes down first: both displays of a ball, and an old one that changed (0.61.0: the
            // pit's old apples and chorus fruit, made again as balls)
            if (e != null) {
                e.remove();
            }
            if (plain != null) {
                plain.remove();
            }
            Shown made = spawn(w, p);
            if (made != null) {
                shown.put(p.key(), made);
                if (made.plain() != null) {
                    generation++;
                }
            }
        }
        for (String key : new HashSet<>(shown.keySet())) {
            if (!keep.contains(key)) {
                take(shown.remove(key));
            }
        }
        views(w);
        beat++; // every second (0.45.0: it only moved with someone in, so the shelves were stocked each second)
        if (beat % SHELF_EVERY == 0 && !room.editing()) {
            stockBar(room, w);
        }
        bob(room, w);
        twinkle(anyoneIn); // 0.62.0: the Christmas lights
        sails(anyoneIn);
        // a little steam off the Feast Pot while anyone is in, every other second
        Shown pot = shown.get("feast.pot");
        potTap(w, pot == null ? null : pot.prop());
        if (anyoneIn && pot != null && (beat & 1) == 0) {
            w.spawnParticle(Particle.WHITE_SMOKE, pot.prop().x(), pot.prop().y() + pot.prop().sy(), pot.prop().z(), 2, 0.08, 0.05,
                    0.08, 0.005);
        }
    }

    private Shown spawn(World w, ClubhousePlanner.Prop p) {
        BallArt.Ball ball = p.block() ? null : BallArt.named(p.what());
        if (ball != null) { // 0.61.0: the pack's ball and its stand-in, both hidden until each player's view is set
            Entity model = item(w, p, ballModel(ball), true);
            Entity plain = item(w, p, ballStandIn(ball), true);
            return new Shown(p, model.getUniqueId(), plain.getUniqueId());
        }
        Entity made = entity(w, p);
        return made == null ? null : new Shown(p, made.getUniqueId(), null);
    }

    private Entity entity(World w, ClubhousePlanner.Prop p) {
        if (!p.block() && "label".equals(p.look())) {
            return label(w, p); // 0.62.0: a name over a present or under a stocking
        }
        if (!p.block() && "tap".equals(p.look())) {
            return tap(w, p); // 0.62.0: a present's tap target
        }
        if (!p.block() && "panel".equals(p.look())) {
            return panel(w, p); // plan 20: a hiding place's patch of colour
        }
        if (p.block() && p.what().startsWith("minecraft:")) {
            return state(w, p); // plan 20: a block written whole
        }
        Material m = Material.matchMaterial(p.what());
        if (m == null) {
            return null;
        }
        if (p.block()) {
            boolean lit = lit(p.look());
            String look = shape(p.look());
            if ("diamond".equals(look)) {
                // 0.59.0: a bunting flag, turned on its corner about its middle (its place is its middle)
                return w.spawn(new Location(w, p.x(), p.y(), p.z(), p.yaw(), 0f), BlockDisplay.class, e -> {
                    WorldEntities.tag(e, club, null);
                    e.setBlock(m.createBlockData());
                    e.setTransformation(diamond(p.sx(), p.sy(), p.sz()));
                    bright(e, lit);
                });
            }
            if ("turn".equals(look)) {
                // 0.62.0: standing on its place by its middle, turned about the upright (the tree's tiers, a present)
                return w.spawn(new Location(w, p.x(), p.y(), p.z()), BlockDisplay.class, e -> {
                    WorldEntities.tag(e, club, null);
                    e.setBlock(m.createBlockData());
                    e.setTransformation(turned(p.yaw(), p.sx(), p.sy(), p.sz()));
                    bright(e, lit);
                });
            }
            return w.spawn(new Location(w, p.x(), p.y(), p.z()), BlockDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setBlock(m.createBlockData());
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(p.sx(), p.sy(), p.sz()), new Quaternionf()));
                bright(e, lit);
            });
        }
        return item(w, p, new ItemStack(m), false);
    }

    /** An item display of {@code item} as prop {@code p} says; {@code hidden}: nobody sees it until {@link #views}. */
    private ItemDisplay item(World w, ClubhousePlanner.Prop p, ItemStack item, boolean hidden) {
        return w.spawn(new Location(w, p.x(), p.y(), p.z(), p.yaw(), 0f), ItemDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            if (hidden) {
                e.setVisibleByDefault(false);
            }
            e.setItemStack(item);
            Quaternionf left = new Quaternionf();
            switch (p.look()) {
                case "face" -> {
                    e.setBillboard(Display.Billboard.VERTICAL);
                    if (isHead(p.what())) {
                        // 0.61.0 (the owner: the heads in the kids' room's display case face the wrong way): a
                        // billboard shows its back (+Z) to whoever looks, and a head's face is on its other side
                        left.rotateY((float) Math.PI);
                    }
                }
                case "ball" -> e.setBillboard(Display.Billboard.CENTER); // plan 13: round from above too (the ball pit)
                case "flat" -> left.rotateX((float) (-Math.PI / 2)); // lying on the table
                case "lean" -> left.rotateZ((float) Math.toRadians(20)); // leaning on the green's edge
                default -> {
                }
            }
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setRotation(p.yaw(), 0f);
            e.setTransformation(new Transformation(new Vector3f(), left, new Vector3f(p.sx(), p.sy(), p.sz()),
                    new Quaternionf()));
        });
    }

    /** Plan 20: a block display of a state written whole ("minecraft:oak_log[axis=y]"), any of the block looks. */
    private Entity state(World w, ClubhousePlanner.Prop p) {
        org.bukkit.block.data.BlockData data = Bukkit.createBlockData(p.what());
        boolean lit = lit(p.look());
        String look = shape(p.look());
        boolean turns = "diamond".equals(look) || "sail".equals(look);
        return w.spawn(new Location(w, p.x(), p.y(), p.z(), turns ? p.yaw() : 0f, 0f), BlockDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            e.setBlock(data);
            e.setTransformation(switch (look) {
                case "diamond" -> diamond(p.sx(), p.sy(), p.sz());
                case "sail" -> sail(p.sx(), p.sy(), p.sz(), 0);
                case "turn" -> turned(p.yaw(), p.sx(), p.sy(), p.sz());
                default -> new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(p.sx(), p.sy(), p.sz()),
                        new Quaternionf());
            });
            bright(e, lit);
        });
    }

    /**
     * Plan 20: a flat patch of colour ({@code what}: {@code #AARRGGBB}), {@code sx} x {@code sy}, its bottom's middle on
     * the place, facing {@code yaw}: a text display with nothing but its background, which the game draws from the front
     * alone.
     */
    private org.bukkit.entity.TextDisplay panel(World w, ClubhousePlanner.Prop p) {
        return w.spawn(new Location(w, p.x(), p.y(), p.z(), p.yaw(), 0f), org.bukkit.entity.TextDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            e.text(net.kyori.adventure.text.Component.text(" "));
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB((int) Long.parseLong(p.what().substring(1), 16)));
            e.setTransformation(patch(p.sx(), p.sy()));
            e.setViewRange(PATCH_SEEN); // from across the house nobody misses a button
        });
    }

    /** How far a patch of colour is drawn: this much of a display's usual 64 blocks. */
    static final float PATCH_SEEN = 0.45f;

    /** One space's background is an eighth of a block wide, a quarter high and a tenth of its width off its middle (pure). */
    static Transformation patch(float wide, float high) {
        return new Transformation(new Vector3f(-0.1f * wide, 0, 0), new Quaternionf(), new Vector3f(8 * wide, 4 * high, 1),
                new Quaternionf());
    }

    /** Plan 20: a bar about its middle, turned {@code degrees} on its face (a windmill's sails; pure). */
    static Transformation sail(float sx, float sy, float sz, double degrees) {
        Quaternionf turn = new Quaternionf().rotateZ((float) Math.toRadians(degrees));
        Vector3f middle = turn.transform(new Vector3f(sx / 2, sy / 2, sz / 2));
        return new Transformation(middle.negate(), turn, new Vector3f(sx, sy, sz), new Quaternionf());
    }

    /** How long a windmill's sails take for {@value #SAIL_STEP} degrees (seconds). */
    static final int SAIL_EVERY = 2;
    static final int SAIL_STEP = 30;

    /** Plan 20: the windmill's sails go round, slowly, while anyone is in (whoever stands in the mill or not). */
    private void sails(boolean anyoneIn) {
        if (!anyoneIn || beat % SAIL_EVERY != 0) {
            return;
        }
        for (Shown s : shown.values()) {
            ClubhousePlanner.Prop p = s.prop();
            if ("sail".equals(p.look()) && Bukkit.getEntity(s.id()) instanceof BlockDisplay d) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(SAIL_EVERY * 20);
                d.setTransformation(sail(p.sx(), p.sy(), p.sz(), (beat / SAIL_EVERY) * SAIL_STEP % 360));
            }
        }
    }

    /** 0.62.0: whether a block decoration's look is lit ({@code "turn+lit"}): drawn at full brightness, day or night. */
    static boolean lit(String look) {
        return look != null && look.endsWith("+lit");
    }

    /** 0.62.0: a block decoration's look without its {@code +lit}. */
    static String shape(String look) {
        return lit(look) ? look.substring(0, look.length() - "+lit".length()) : look;
    }

    private static void bright(Display d, boolean lit) {
        if (lit) {
            d.setBrightness(new Display.Brightness(15, 15));
        }
    }

    /**
     * 0.62.0: a block {@code sx} x {@code sy} x {@code sz} standing on the display's place by its middle, turned
     * {@code yaw} degrees about the upright (pure): the display draws {@code turn * (scale * v) + shift}, so the shift is
     * the turned half-footprint taken back.
     */
    static Transformation turned(float yaw, float sx, float sy, float sz) {
        Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(-yaw));
        Vector3f half = turn.transform(new Vector3f(sx / 2, 0, sz / 2));
        return new Transformation(half.negate(), turn, new Vector3f(sx, sy, sz), new Quaternionf());
    }

    /** 0.62.0: a name in the air (legacy colour codes), turned to whoever looks, readable day or night. */
    private org.bukkit.entity.TextDisplay label(World w, ClubhousePlanner.Prop p) {
        return w.spawn(new Location(w, p.x(), p.y(), p.z()), org.bukkit.entity.TextDisplay.class, e -> {
            WorldEntities.tag(e, club, null);
            e.text(com.dierks.homecraft.util.Text.of(p.what()));
            e.setBillboard(Display.Billboard.CENTER);
            e.setDefaultBackground(false);
            e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            e.setShadowed(true);
            e.setSeeThrough(false);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(p.sx(), p.sy(), p.sz()), new Quaternionf()));
        });
    }

    /** 0.62.0: a tap target {@code sx} wide and {@code sy} high, its bottom's middle on the place. */
    private org.bukkit.entity.Interaction tap(World w, ClubhousePlanner.Prop p) {
        return w.spawn(new Location(w, p.x(), p.y(), p.z()), org.bukkit.entity.Interaction.class, i -> {
            WorldEntities.tag(i, club, null);
            i.setInteractionWidth(p.sx());
            i.setInteractionHeight(p.sy());
            i.setResponsive(true);
        });
    }

    /**
     * 0.62.0: the Christmas lights twinkle while anyone is in: each second about one in four is dimmed, a different few
     * each time ({@link #twinkleOn}); only a light that changes is sent. With nobody in, they are left as they are.
     */
    private void twinkle(boolean anyoneIn) {
        if (!anyoneIn) {
            return;
        }
        int n = 0;
        for (Map.Entry<String, Shown> e : shown.entrySet()) {
            if (!e.getKey().startsWith(ChristmasDecor.LIGHT)) {
                continue;
            }
            boolean on = twinkleOn(n++, beat);
            if (Boolean.valueOf(on).equals(twinkled.get(e.getKey()))) {
                continue;
            }
            if (Bukkit.getEntity(e.getValue().id()) instanceof Display d) {
                d.setBrightness(on ? new Display.Brightness(15, 15) : new Display.Brightness(4, 4));
                twinkled.put(e.getKey(), on);
            }
        }
        twinkled.keySet().retainAll(shown.keySet());
    }

    /** Whether light {@code n} shines full at second {@code beat} (pure): about three in four, a different few each time. */
    static boolean twinkleOn(int n, int beat) {
        return Math.floorMod(n * 5 + beat * 3 + (n * n) % 7, 4) != 0;
    }

    /** 0.62.0: the key of the decoration {@code e} is (or is part of), or {@code null}. */
    String keyOf(Entity e) {
        if (e == null) {
            return null;
        }
        UUID id = e.getUniqueId();
        for (Map.Entry<String, Shown> s : shown.entrySet()) {
            if (id.equals(s.getValue().id()) || id.equals(s.getValue().plain())) {
                return s.getKey();
            }
        }
        return null;
    }

    /** Whether a decor item is a mob or player head (its face is on the side a billboard turns away; pure). */
    static boolean isHead(String material) {
        return material != null && (material.endsWith("_HEAD") || material.endsWith("_SKULL"));
    }

    /**
     * A block {@code sx} x {@code sy} x {@code sz} turned a quarter of the way round on its face (45 degrees about the
     * z axis), its middle on the display's place: the display draws {@code turn * (scale * v) + shift}, so the shift is
     * the turned middle taken back to the place (pure).
     */
    static Transformation diamond(float sx, float sy, float sz) {
        Quaternionf turn = new Quaternionf().rotateZ((float) (Math.PI / 4));
        Vector3f middle = turn.transform(new Vector3f(sx / 2, sy / 2, sz / 2));
        return new Transformation(middle.negate(), turn, new Vector3f(sx, sy, sz), new Quaternionf());
    }

    /**
     * 0.61.0: a ball drawn by HCM's pack ({@code item_model hcm:ball_<colour>} on a plain paper): only players whose pack
     * loaded are shown it.
     */
    static ItemStack ballModel(BallArt.Ball ball) {
        ItemStack it = new ItemStack(Material.PAPER);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setItemModel(NamespacedKey.fromString(ball.modelId()));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** 0.61.0: a ball for a player without the pack: a firework star tinted the ball's colour (round, and not food). */
    static ItemStack ballStandIn(BallArt.Ball ball) {
        ItemStack it = new ItemStack(BallArt.FALLBACK);
        if (it.getItemMeta() instanceof FireworkEffectMeta meta) {
            meta.setEffect(FireworkEffect.builder().withColor(Color.fromRGB(ball.rgb())).build());
            it.setItemMeta(meta);
        }
        return it;
    }

    /**
     * 0.61.0: each player in the room's world is shown either every ball's model (their pack loaded) or every ball's
     * stand-in, and the other hidden; set again only when that changes, when they come back, or when a ball is made
     * again.
     */
    private void views(World w) {
        if (club.plugin() == null) {
            return;
        }
        PackModels pack = club.plugin().packModels();
        Set<UUID> here = new HashSet<>();
        for (Player p : w.getPlayers()) {
            here.add(p.getUniqueId());
            boolean models = pack != null && pack.drawsFor(p);
            Applied was = applied.get(p.getUniqueId());
            if (was != null && was.player() == p && was.models() == models && was.generation() == generation) {
                continue;
            }
            for (Shown s : shown.values()) {
                if (s.plain() != null) {
                    show(p, s.id(), models);
                    show(p, s.plain(), !models);
                }
            }
            applied.put(p.getUniqueId(), new Applied(p, models, generation));
        }
        applied.keySet().retainAll(here); // anyone away is set again when they come back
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

    /** A decoration's displays come down (both of a ball's). */
    private static void take(Shown s) {
        if (s == null) {
            return;
        }
        Entity e = Bukkit.getEntity(s.id());
        if (e != null) {
            e.remove();
        }
        Entity plain = s.plain() == null ? null : Bukkit.getEntity(s.plain());
        if (plain != null) {
            plain.remove();
        }
    }

    /**
     * A display standing now: its decoration and its entity, and (0.61.0, a ball) its stand-in for players without the
     * pack, or {@code null}.
     */
    record Placed(ClubhousePlanner.Prop prop, UUID id, UUID plain) {
    }

    /** 0.59.0: the displays standing now whose key starts with {@code prefix} (the ball pit's balls: {@link BallPit}). */
    java.util.List<Placed> placed(String prefix) {
        java.util.List<Placed> out = new java.util.ArrayList<>();
        for (Map.Entry<String, Shown> e : shown.entrySet()) {
            if (e.getKey().startsWith(prefix)) {
                out.add(new Placed(e.getValue().prop(), e.getValue().id(), e.getValue().plain()));
            }
        }
        return out;
    }

    /**
     * The Feast Pot's tap target (0.42.0: the real pot, fed from the saved home inventory): an interaction box over
     * the pot, made with it and taken down with it.
     */
    private void potTap(World w, ClubhousePlanner.Prop pot) {
        Entity e = potTap == null ? null : Bukkit.getEntity(potTap);
        if (pot == null) {
            if (e != null) {
                e.remove();
            }
            potTap = null;
            potAt = null;
            return;
        }
        Location at = new Location(w, pot.x(), pot.y() - 0.05, pot.z());
        if (e != null && e.isValid() && at.equals(potAt)) {
            return;
        }
        if (e != null) {
            e.remove();
        }
        if (!w.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
            potTap = null; // 0.45.0: made when its chunk is back (it was spawned again every second while unloaded)
            potAt = null;
            return;
        }
        potAt = at;
        potTap = w.spawn(at, org.bukkit.entity.Interaction.class, i -> {
            WorldEntities.tag(i, club, null);
            i.setInteractionWidth(Math.max(0.9f, pot.sx() + 0.2f));
            i.setInteractionHeight(Math.max(0.9f, pot.sy() + 0.3f));
            i.setResponsive(true);
        }).getUniqueId();
    }

    private UUID potTap;
    private Location potAt;

    /** Whether {@code e} is the Feast Pot's tap target. */
    boolean isPot(Entity e) {
        return e != null && potTap != null && potTap.equals(e.getUniqueId());
    }

    /** The bar's shelves are looked at this often (seconds). */
    static final int SHELF_EVERY = 10;

    /**
     * The back bar's shelves (0.44.2, the owner: "We should place those into the shelves not have them just
     * floating"): each shelf block holds three bottles of its own (honey, potions of a few colours, a bottle o'
     * enchanting, an empty glass), put on every empty place (a rebuild empties a shelf). A shelf block that isn't
     * there is left alone, and nothing is stocked in edit mode. Nobody can take them: {@link Clubhouse} refuses a use of any shelf in the
     * room.
     */
    void stockBar(ClubhouseRoom room, World w) {
        List<int[]> shelves = room.barShelves();
        for (int n = 0; n < shelves.size(); n++) {
            int[] at = shelves.get(n);
            if (!w.isChunkLoaded(at[0] >> 4, at[2] >> 4)) {
                continue;
            }
            org.bukkit.block.Block b = w.getBlockAt(at[0], at[1], at[2]);
            if (!(b.getState() instanceof org.bukkit.block.Shelf shelf)) {
                continue;
            }
            org.bukkit.inventory.Inventory onShelf = shelf.getInventory();
            for (int slot = 0; slot < Math.min(3, onShelf.getSize()); slot++) {
                ItemStack have = onShelf.getItem(slot);
                if (have == null || have.getType().isAir()) {
                    // only an empty place: never over the owner's own item (a shelf block's, nobody's inventory)
                    onShelf.setItem(slot, bottle(n * 3 + slot));
                }
            }
        }
        stockStand(room, w); // 0.61.0
    }

    /**
     * 0.61.0: the Party Room's balloons bob, a few hundredths of a block up and back down, each balloon by itself, while
     * someone is in the Party Room (every two seconds, the display's own interpolation drawing the move: nothing is sent
     * while nobody is there to see it).
     */
    private void bob(ClubhouseRoom room, World w) {
        if ((beat & 1) != 0 || room.miniWorld() == null) {
            return;
        }
        boolean anyone = false;
        for (org.bukkit.entity.Player p : w.getPlayers()) {
            if (ClubhousePlanner.inTrophy(room.box(), p.getX(), p.getY(), p.getZ())) {
                anyone = true;
                break;
            }
        }
        if (!anyone) {
            return;
        }
        for (Shown s : shown.values()) {
            ClubhousePlanner.Prop p = s.prop();
            if (!ClubhousePlanner.balloonPart(p.key()) || !(Bukkit.getEntity(s.id()) instanceof BlockDisplay d)) {
                continue;
            }
            boolean up = ((beat / 2) + Math.floorMod(ClubhousePlanner.balloonOf(p.key()).hashCode(), 2)) % 2 == 0;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ClubhousePlanner.BALLOON_BOB_TICKS);
            d.setTransformation(new Transformation(new Vector3f(0, up ? ClubhousePlanner.BALLOON_BOB : 0f, 0),
                    new Quaternionf(), new Vector3f(p.sx(), p.sy(), p.sz()), new Quaternionf()));
        }
    }

    /**
     * 0.61.0, the shrink-bottle stand by the Mini World's doorways: its shelf holds three pink bottles, put on every empty
     * place, as the bar's shelves are stocked. Each one is the bar's tiny drink ({@link BarDrinks#drinkTiny}).
     */
    private static void stockStand(ClubhouseRoom room, World w) {
        int[] at = room.stand();
        if (at == null || !w.isChunkLoaded(at[0] >> 4, at[2] >> 4)) {
            return;
        }
        if (!(w.getBlockAt(at[0], at[1], at[2]).getState() instanceof org.bukkit.block.Shelf shelf)) {
            return;
        }
        org.bukkit.inventory.Inventory onShelf = shelf.getInventory();
        for (int slot = 0; slot < Math.min(3, onShelf.getSize()); slot++) {
            ItemStack have = onShelf.getItem(slot);
            if (have == null || have.getType().isAir()) {
                ItemStack pink = new ItemStack(Material.POTION);
                if (pink.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta) {
                    meta.setBasePotionType(org.bukkit.potion.PotionType.REGENERATION);
                    pink.setItemMeta(meta);
                }
                onShelf.setItem(slot, pink);
            }
        }
    }

    /** The bottle for shelf slot {@code i}: a fixed mix, the same every time. */
    static ItemStack bottle(int i) {
        int pick = Math.floorMod(i * 7 + 3, 8);
        Material m = switch (pick) {
            case 0 -> Material.HONEY_BOTTLE;
            case 1 -> Material.EXPERIENCE_BOTTLE;
            case 2 -> Material.GLASS_BOTTLE;
            default -> Material.POTION;
        };
        ItemStack item = new ItemStack(m);
        if (m == Material.POTION && item.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta) {
            org.bukkit.potion.PotionType[] colours = {org.bukkit.potion.PotionType.HEALING,
                    org.bukkit.potion.PotionType.SWIFTNESS, org.bukkit.potion.PotionType.FIRE_RESISTANCE,
                    org.bukkit.potion.PotionType.LEAPING, org.bukkit.potion.PotionType.NIGHT_VISION};
            meta.setBasePotionType(colours[Math.floorMod(i, colours.length)]);
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Everything comes down (the room closed, moved or stopped). */
    void remove() {
        Entity tap = potTap == null ? null : Bukkit.getEntity(potTap);
        if (tap != null) {
            tap.remove();
        }
        potTap = null;
        potAt = null;
        for (Shown s : shown.values()) {
            take(s);
        }
        shown.clear();
        applied.clear();
        twinkled.clear();
        generation++;
    }

    int count() {
        return shown.size();
    }
}
