package com.dierks.homecraft.dressup;

import com.destroystokyo.paper.ClientOption;
import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.pack.MirrorArt;
import com.dierks.homecraft.util.Bedrock;
import com.dierks.homecraft.util.LookName;
import com.dierks.homecraft.util.Sounds;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MainHand;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * The mirrors in people's houses (the owner: "Is there a way to craft the mirror? Because she's certainly going to want one
 * of those in her house"): crafted ({@link MirrorItem}), put against a wall or in the middle of a room looking one of four
 * ways, tapped for the Wardrobe, and taken down again.
 *
 * <p><b>It is a real mirror.</b> Whoever stands before it sees themselves: their own skin, what they really have on (a
 * costume, armour, both), what they hold, crouching when they crouch, hopping when they hop, and turning as they turn, so
 * a twirl shows the back of the dress. It is a little smaller than they are, as if further back in the glass, because it
 * stands in a closed case and nothing of it may ever come out ({@link MirrorRoom}): so wings are drawn flat at its back
 * ({@link MirrorWings}), a crouch in a skirt is a curtsy, and of what they hold only a flower is in the glass. Two people before one mirror each see themselves, because each reflection is a
 * figure of its own that only the right eyes are shown; somebody further off sees whoever is nearest to the glass. With
 * nobody there it is just glass. Somebody dressed up who steps before it is greeted with a sparkle, and a twirl with more.
 *
 * <p><b>What stands there.</b> Three barriers, one on the other, so nobody walks, builds or pours water into it and no
 * explosion, piston or fire moves it; and round them the mirror as they see it: a frame and a closed case, the pack's
 * or a plain one ({@link MirrorCase}), and
 * for a player on Bedrock (whose game draws no displays) a pillar of blue glass, which only they are told of. None of the
 * entities is ever saved: they are put up when their chunk is there and somebody is near.
 *
 * <p><b>How it is remembered.</b> In the chunk itself ({@link MirrorPlace#write}), not in the database: a chunk is saved
 * with its blocks and its mirrors in one piece, and a player's things about as often, so after a crash a mirror is a
 * block like any other. Nothing invisible is left standing without its mirror, and no mirror is doubled.
 *
 * <p><b>Who may.</b> Putting one up and taking one down are a {@link BlockPlaceEvent} and a {@link BlockBreakEvent} like any
 * block's, so Towny, WorldGuard and the Games worlds' own guard have their say, and {@code ProtectionService} besides.
 * It is taken down by crouching and hitting it, so that a small child who hits it only opens the Wardrobe. Anyone may look
 * and tap.
 *
 * <p>Main thread only. Owned by {@link DressService}, which sends it the taps and hits on its entities.
 */
public final class HouseMirrors implements Listener {

    /** The mirrors of a chunk, in the chunk's own data. */
    static final NamespacedKey MARK = DressItems.key("house_mirrors");
    /** The parts are put up while somebody is this near, and a Bedrock player is told of the glass (blocks). */
    static final double SEEN = 64;
    static final double GLASS = 40;
    /** The tap target: a little bigger than the barriers all round, so it is met before them. */
    static final float TAP_W = 1.36f;
    static final float TAP_H = 3.02f;
    /** How often the reflections move, and how often it is looked who stands before a mirror (ticks). */
    static final long MOVE_TICKS = 2;
    static final int LOOK_EVERY = 3;
    /** Somebody is greeted again after this long away from every mirror (ms). */
    static final long GREET_AGAIN = 20_000;

    /** A Bedrock player is told of the glass again this often (seconds): a chunk that arrives late, or a click, undoes it. */
    static final int GLASS_AGAIN = 3;

    /** Somebody's figure in one mirror. */
    private static final class Figure {
        final Mannequin body;
        final Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
        final MirrorWings wings;
        final Set<UUID> shownTo = new HashSet<>();
        MirrorPlace.Image at;
        /** Where its body points: the game turns a head first, and its body after it. */
        float points;
        /** Whether a wide skirt is drawn on it, for somebody or other. */
        boolean skirt;
        /** Whether a hat with a wide brim is drawn on it, for somebody or other. */
        boolean brim;

        Figure(Mannequin body, MirrorPlace.Image at) {
            this.body = body;
            this.at = at;
            this.points = at.yaw();
            this.wings = new MirrorWings(body.getLocation());
        }

        void remove() {
            body.remove();
            wings.remove();
        }

        /** How far its body is turned from looking straight out of a mirror. */
        double turned(MirrorPlace m) {
            return MirrorPlace.wrap(points - m.spot().yaw());
        }
    }

    /** One mirror whose chunk is loaded. */
    private static final class Standing {
        final World world;
        final MirrorPlace place;
        MirrorCase frame;
        Interaction tap;
        /** Which Bedrock players have been told of the glass. */
        final Set<UUID> glass = new HashSet<>();
        final Map<UUID, Figure> figures = new HashMap<>();

        Standing(World world, MirrorPlace place) {
            this.world = world;
            this.place = place;
        }

        boolean up() {
            return tap != null && tap.isValid() && frame != null && frame.standing();
        }

        Location middle() {
            return new Location(world, place.x() + 0.5, place.y() + 1.5, place.z() + 0.5);
        }
    }

    private final HomeCraftManagement plugin;
    private final DressService service;
    private final Map<UUID, List<Standing>> worlds = new HashMap<>();
    private final Map<UUID, Twirl> twirls = new HashMap<>();
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    /** Who put a mirror up a moment ago: when, and when they last held the button down since (ms). */
    private final Map<UUID, long[]> putUp = new HashMap<>();
    private int ticks;
    private int seconds;
    /** While this asks the other plugins about a block of its own, its own handlers stand back. */
    private boolean asking;

    HouseMirrors(HomeCraftManagement plugin, DressService service) {
        this.plugin = plugin;
        this.service = service;
    }

    // ---- life ----------------------------------------------------------------------------------------------------------

    /** Every chunk that is loaded already is read (after the leftovers of a crash have been swept). */
    void start() {
        for (World w : Bukkit.getWorlds()) {
            read(w);
        }
    }

    /** Everything that isn't a block comes down; the mirrors stand in their chunks. */
    void stop() {
        for (List<Standing> all : worlds.values()) {
            for (Standing s : all) {
                down(s);
            }
        }
        worlds.clear();
        twirls.clear();
        lastSeen.clear();
        putUp.clear();
    }

    private void read(World w) {
        for (Chunk c : w.getLoadedChunks()) {
            read(c);
        }
    }

    private void read(Chunk c) {
        String words = c.getPersistentDataContainer().get(MARK, PersistentDataType.STRING);
        if (words == null) {
            return;
        }
        List<Standing> here = worlds.computeIfAbsent(c.getWorld().getUID(), k -> new ArrayList<>());
        for (MirrorPlace m : MirrorPlace.read(words)) {
            if (m.x() >> 4 == c.getX() && m.z() >> 4 == c.getZ() && here.stream().noneMatch(s -> s.place.equals(m))) {
                here.add(new Standing(c.getWorld(), m));
            }
        }
    }

    /** Write a chunk's mirrors into it: the ones there now, with {@code add}, without {@code gone}. */
    private static void mark(Chunk c, MirrorPlace add, MirrorPlace gone) {
        var pdc = c.getPersistentDataContainer();
        List<MirrorPlace> all = MirrorPlace.read(pdc.get(MARK, PersistentDataType.STRING));
        all.removeIf(m -> m.equals(gone) || m.equals(add));
        if (add != null) {
            all.add(add);
        }
        if (all.isEmpty()) {
            pdc.remove(MARK);
        } else {
            pdc.set(MARK, PersistentDataType.STRING, MirrorPlace.write(all));
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        read(e.getChunk());
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent e) {
        read(e.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldUnload(WorldUnloadEvent e) {
        List<Standing> all = worlds.remove(e.getWorld().getUID());
        if (all != null) {
            all.forEach(HouseMirrors::down);
        }
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent e) {
        List<Standing> all = worlds.get(e.getWorld().getUID());
        if (all == null) {
            return;
        }
        Chunk c = e.getChunk();
        for (Iterator<Standing> it = all.iterator(); it.hasNext(); ) {
            Standing s = it.next();
            if (s.place.x() >> 4 == c.getX() && s.place.z() >> 4 == c.getZ()) {
                down(s);
                it.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        twirls.remove(id);
        lastSeen.remove(id);
        putUp.remove(id);
        for (List<Standing> all : worlds.values()) {
            for (Standing s : all) {
                if (s.frame != null) {
                    s.frame.forget(id);
                }
                s.glass.remove(id);
                Figure f = s.figures.remove(id);
                if (f != null) {
                    f.remove();
                }
                s.figures.values().forEach(o -> {
                    o.shownTo.remove(id);
                    o.wings.forget(id);
                });
            }
        }
    }

    // ---- which one -------------------------------------------------------------------------------------------------------

    /** Whether {@code e} is a part of one of these. */
    boolean is(Entity e) {
        return at(e) != null;
    }

    private Standing at(Entity e) {
        if (e == null || !ClubMirror.ours(e)) {
            return null;
        }
        for (Standing s : worlds.getOrDefault(e.getWorld().getUID(), List.of())) {
            if (e.equals(s.tap) || s.frame != null && s.frame.has(e)
                    || s.figures.values().stream().anyMatch(f -> f.body.equals(e) || f.wings.is(e))) {
                return s;
            }
        }
        return null;
    }

    private Standing at(Block b) {
        if (b == null || b.getType() != Material.BARRIER) {
            return null;
        }
        for (Standing s : worlds.getOrDefault(b.getWorld().getUID(), List.of())) {
            if (s.place.has(b.getX(), b.getY(), b.getZ())) {
                return s;
            }
        }
        return null;
    }

    /** How many stand in loaded chunks (for the admin's status). */
    public String statusLine() {
        int n = 0;
        for (List<Standing> all : worlds.values()) {
            n += all.size();
        }
        return "mirrors in houses: " + n + " where somebody is" + (service.settings().houseMirror() ? ""
                : " (no more can be made: dressup.house_mirror is off)");
    }

    // ---- putting one up --------------------------------------------------------------------------------------------------

    /**
     * The mirror is put down like a block. On the floor it stands there and looks at whoever put it down; against a wall it
     * looks away from the wall, and put high up on the wall it slides down to the floor. HIGH, as HCM's other blocks: it is
     * only decided here whether it may, and it stands once nobody else has said no ({@link #onPlaced}).
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (asking || !MirrorItem.is(e.getItemInHand())) {
            return;
        }
        Player p = e.getPlayer();
        Block at = e.getBlockPlaced();
        MirrorPlace place = place(p, at, e.getBlockAgainst());
        String no = refusal(p, at.getWorld(), place, at);
        if (no != null) {
            e.setCancelled(true);
            p.sendMessage(Text.of("&d" + no));
            Sounds.refused(p);
            return;
        }
        if (place.y() == at.getY()) {
            return;
        }
        // lower down than where the block went: that block is taken back, and the mirror is put up in a tick
        e.setCancelled(true);
        EquipmentSlot hand = e.getHand();
        Block against = e.getBlockAgainst();
        Bukkit.getScheduler().runTask(plugin, () -> lower(p, place, at.getWorld(), against, hand));
    }

    /** Where the mirror goes when the block it is made of went to {@code at}, against {@code against}. */
    private static MirrorPlace place(Player p, Block at, Block against) {
        MirrorPlace m = MirrorPlace.facing(at.getX(), at.getY(), at.getZ(), p.getYaw());
        BlockFace face = against.getFace(at);
        if (face != null && face.getModY() == 0 && Math.abs(face.getModX()) + Math.abs(face.getModZ()) == 1
                && against.getType().isSolid()) {
            m = new MirrorPlace(at.getX(), at.getY(), at.getZ(), face.getModX(), face.getModZ());
        }
        int y = at.getY();
        for (int down = 0; down < MirrorPlace.HIGH; down++) {
            if (!open(at.getWorld().getBlockAt(at.getX(), y - 1, at.getZ()))) {
                return new MirrorPlace(m.x(), y, m.z(), m.outX(), m.outZ());
            }
            y--;
        }
        return m; // no floor near: it hangs on the wall where it was put
    }

    /** Whether there is room for it in this block: air, or what a block replaces when it is put there. */
    private static boolean open(Block b) {
        return b.getType().isAir() || (b.isReplaceable() && !b.isLiquid());
    }

    /**
     * Why the mirror can't stand there, or null when it can. What is in the way shows itself to the player. {@code placed}
     * is the block being put down for it, which is there already (null: none is).
     */
    private String refusal(Player p, World w, MirrorPlace m, Block placed) {
        if (!service.settings().makesMirrors()) {
            return "The Wardrobe is closed.";
        }
        Material floor = w.getBlockAt(m.x(), m.y() - 1, m.z()).getType();
        if (Tag.WOOL_CARPETS.isTagged(floor) || floor == Material.MOSS_CARPET || floor == Material.PALE_MOSS_CARPET) {
            return "The mirror would float over the carpet. Take up that one piece of carpet first.";
        }
        List<Block> inTheWay = new ArrayList<>();
        for (int up = 0; up < MirrorPlace.HIGH; up++) {
            if (m.y() + up >= w.getMaxHeight()) {
                return "It's too high up here.";
            }
            Block b = w.getBlockAt(m.x(), m.y() + up, m.z());
            if (!open(b) && !b.equals(placed)) {
                inTheWay.add(b);
            }
        }
        if (!inTheWay.isEmpty()) {
            point(p, inTheWay);
            return "The mirror is three blocks tall. It needs more room above it.";
        }
        for (Standing s : worlds.getOrDefault(w.getUID(), List.of())) {
            if (s.place.crowds(m)) {
                return "That's too close to the other mirror. Leave a block between them.";
            }
        }
        for (int[] at : m.beside()) {
            Block b = w.getBlockAt(at[0], at[1], at[2]);
            if (b.getType().isOccluding()) {
                inTheWay.add(b);
            }
        }
        if (!inTheWay.isEmpty()) {
            point(p, inTheWay);
            return "The mirror needs a little room on both sides. Try one step over.";
        }
        BoundingBox box = new BoundingBox(m.x(), m.y(), m.z(), m.x() + 1, m.y() + MirrorPlace.HIGH, m.z() + 1).expand(-0.01);
        for (Entity e : w.getNearbyEntities(box)) {
            if (e instanceof LivingEntity) {
                return e.equals(p) ? "You're standing in its place. Take one step back." : "Somebody is standing there.";
            }
        }
        if (plugin.config().respectTownPerms() && !plugin.protection().canBuild(p, new Location(w, m.x(), m.y(), m.z()))) {
            return "You can't build here.";
        }
        return null;
    }

    /** Little red sparks on the blocks that are in the way, for the one who was told no. */
    private static void point(Player p, List<Block> blocks) {
        Particle.DustOptions red = new Particle.DustOptions(org.bukkit.Color.fromRGB(0xFF4060), 1.2f);
        for (Block b : blocks) {
            p.spawnParticle(Particle.DUST, b.getLocation().add(0.5, 0.5, 0.5), 14, 0.36, 0.36, 0.36, 0, red);
        }
    }

    /** Nobody said no: the mirror stands. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaced(BlockPlaceEvent e) {
        if (asking || !e.canBuild() || !MirrorItem.is(e.getItemInHand())) {
            return;
        }
        Block at = e.getBlockPlaced();
        raise(e.getPlayer(), at.getWorld(), place(e.getPlayer(), at, e.getBlockAgainst()));
    }

    /** Put on the wall above its place: the same question is asked about the block it really goes to. */
    private void lower(Player p, MirrorPlace m, World w, Block against, EquipmentSlot hand) {
        ItemStack held = p.getInventory().getItem(hand);
        if (!p.isOnline() || !MirrorItem.is(held) || refusal(p, w, m, null) != null) {
            return;
        }
        Block foot = w.getBlockAt(m.x(), m.y(), m.z());
        BlockState was = foot.getState();
        foot.setType(MirrorItem.BASE, false);
        BlockPlaceEvent ask = new BlockPlaceEvent(foot, was, against, held.clone(), p, true, hand);
        if (!ask(ask) || ask.isCancelled() || !ask.canBuild()) {
            was.update(true, false);
            Sounds.refused(p);
            return;
        }
        raise(p, w, m);
        if (p.getGameMode() != GameMode.CREATIVE) {
            held = p.getInventory().getItem(hand);
            held.setAmount(held.getAmount() - 1);
            p.getInventory().setItem(hand, held.getAmount() > 0 ? held : null);
        }
        p.swingHand(hand);
        w.playSound(foot.getLocation().add(0.5, 0.5, 0.5), Sound.BLOCK_AMETHYST_BLOCK_PLACE, 1f, 1f);
    }

    /** Ask every other plugin about a block of ours. @return false when asking went wrong (then it is a no) */
    private boolean ask(Event e) {
        asking = true;
        try {
            Bukkit.getPluginManager().callEvent(e);
            return true;
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Wardrobe: couldn't ask whether a mirror may stand", ex);
            return false;
        } finally {
            asking = false;
        }
    }

    private void raise(Player p, World w, MirrorPlace m) {
        for (int up = 0; up < MirrorPlace.HIGH; up++) {
            w.getBlockAt(m.x(), m.y() + up, m.z()).setType(Material.BARRIER, false);
        }
        mark(w.getChunkAt(m.x() >> 4, m.z() >> 4), m, null);
        Standing s = new Standing(w, m);
        worlds.computeIfAbsent(w.getUID(), k -> new ArrayList<>()).add(s);
        second(s); // its parts, and who sees which
        if (s.up()) {
            look(s);
        }
        // the game sends the three barriers at the end of this tick: the glass goes after them
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player o : s.world.getPlayers()) {
                glass(s, o, true);
            }
        }, 2L);
        long now = System.currentTimeMillis();
        putUp.put(p.getUniqueId(), new long[]{now, now});
        sparkle(s, 26);
        w.playSound(s.middle(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        p.sendMessage(Text.of("&dYour mirror is up! &7Tap it for the Wardrobe. To take it down, crouch and hit it."));
    }

    // ---- taking one down -------------------------------------------------------------------------------------------------

    /** A crouching hit by somebody who may build here: the mirror comes down and is an item again. */
    private void takeDown(Standing s, Player p) {
        MirrorPlace m = s.place;
        Block foot = s.world.getBlockAt(m.x(), m.y(), m.z());
        BlockBreakEvent ask = new BlockBreakEvent(foot, p);
        boolean may = p.getGameMode() != GameMode.ADVENTURE && (!plugin.config().respectTownPerms()
                || plugin.protection().canBuild(p, foot.getLocation()));
        if (!may || !ask(ask) || ask.isCancelled()) {
            p.sendActionBar(Text.of("&dYou can't take this mirror down."));
            Sounds.refused(p);
            return;
        }
        boolean give = p.getGameMode() != GameMode.CREATIVE || !carries(p);
        gone(s, give);
    }

    private static boolean carries(Player p) {
        for (ItemStack it : p.getInventory().getContents()) {
            if (MirrorItem.is(it)) {
                return true;
            }
        }
        return false;
    }

    /** The mirror is no more: its mark, its blocks and its parts, and (once) the item where it stood. */
    private void gone(Standing s, boolean give) {
        List<Standing> all = worlds.get(s.world.getUID());
        if (all == null || !all.remove(s)) {
            return;
        }
        MirrorPlace m = s.place;
        mark(s.world.getChunkAt(m.x() >> 4, m.z() >> 4), null, m);
        for (int up = 0; up < MirrorPlace.HIGH; up++) {
            Block b = s.world.getBlockAt(m.x(), m.y() + up, m.z());
            if (b.getType() == Material.BARRIER) {
                b.setType(Material.AIR, true);
            }
        }
        down(s);
        Location at = s.middle();
        if (give) {
            s.world.dropItem(at.clone().subtract(0, 0.9, 0), KitchenItems.look(MirrorItem.ID, 1, pictured()));
        }
        s.world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_BREAK, 1f, 1.1f);
        s.world.spawnParticle(Particle.WAX_OFF, at, 24, 0.5, 1, 0.5, 0);
    }

    /** Whether a mirror nobody in particular holds carries the pack's picture (a drop, the recipe's result). */
    public boolean pictured() {
        return plugin.wand() != null && plugin.wand().pictured();
    }

    // ---- taps ------------------------------------------------------------------------------------------------------------

    /** A right-click on a part of a mirror. @return whether it was one of these */
    boolean tapped(Entity e, Player p) {
        Standing s = at(e);
        if (s == null) {
            return false;
        }
        tapped(p);
        return true;
    }

    private void tapped(Player p) {
        // the button that put it up is often still held down, and each tick of it is a tap on the new mirror
        long[] up = putUp.get(p.getUniqueId());
        if (up != null) {
            long now = System.currentTimeMillis();
            if (MirrorRoom.stillHeld(now - up[0], now - up[1])) {
                up[1] = now;
                return;
            }
            putUp.remove(p.getUniqueId());
        }
        if (service.on(p)) { // off, or off for them: the mirror is only a mirror
            ClubMirror.open(plugin, service, p);
        }
    }

    /** A hit on a part of a mirror. @return whether it was one of these */
    boolean hit(Entity e, Player p) {
        Standing s = at(e);
        if (s == null) {
            return false;
        }
        if (p != null) {
            hit(s, p);
        }
        return true;
    }

    /** Crouching takes it down; somebody at it with a pickaxe is told how; any other hit is a tap. */
    private void hit(Standing s, Player p) {
        Material held = p.getInventory().getItemInMainHand().getType();
        if (p.isSneaking()) {
            takeDown(s, p);
        } else if (Tag.ITEMS_PICKAXES.isTagged(held) || Tag.ITEMS_AXES.isTagged(held)) {
            p.sendActionBar(Text.of("&dCrouch and hit the mirror to take it down"));
        } else {
            tapped(p);
        }
    }

    /** A tap or a hit from further off than an entity can be reached meets the barriers. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        Standing s = at(e.getClickedBlock());
        if (s == null) {
            return;
        }
        e.setCancelled(true);
        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            hit(s, e.getPlayer());
        } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getHand() == EquipmentSlot.HAND) {
            tapped(e.getPlayer());
        }
        Player p = e.getPlayer();
        if (Bedrock.is(p)) { // a refused click sends them the barrier it was on
            Bukkit.getScheduler().runTaskLater(plugin, () -> glass(s, p, true), 2L);
        }
    }

    /** In creative a hit breaks a barrier at once: never one of these. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!asking && at(e.getBlock()) != null) {
            e.setCancelled(true);
        }
    }

    /** What is crafted is in the crafter's own look from the start. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent e) {
        ItemStack made = e.getInventory().getResult();
        if (MirrorItem.is(made) && e.getView().getPlayer() instanceof Player p) {
            e.getInventory().setResult(KitchenItems.look(MirrorItem.ID, made.getAmount(), service.draws(p)));
        }
    }

    // ---- the parts -------------------------------------------------------------------------------------------------------

    private void build(Standing s) {
        down(s);
        s.frame = new MirrorCase(s.world, s.place.spot());
        s.tap = s.world.spawn(new Location(s.world, s.place.x() + 0.5, s.place.y(), s.place.z() + 0.5), Interaction.class,
                i -> {
                    MirrorFrame.tag(i, "tap");
                    i.setInteractionWidth(TAP_W);
                    i.setInteractionHeight(TAP_H);
                    i.setResponsive(true);
                });
    }

    /** Its parts and reflections go (its blocks stay). */
    private static void down(Standing s) {
        if (s.frame != null) {
            s.frame.remove();
            s.frame = null;
        }
        if (s.tap != null) {
            s.tap.remove();
            s.tap = null;
        }
        s.figures.values().forEach(Figure::remove);
        s.figures.clear();
        s.glass.clear();
    }

    /** Once a second: every mirror near somebody stands as it should, and everybody sees the frame they can draw. */
    void second() {
        seconds++;
        for (List<Standing> all : worlds.values()) {
            for (Standing s : List.copyOf(all)) {
                try {
                    second(s);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Wardrobe: the mirror at " + s.place + " in " + s.world.getName()
                            + " couldn't be looked after", e);
                }
            }
        }
    }

    private void second(Standing s) {
        MirrorPlace m = s.place;
        if (!s.world.isChunkLoaded(m.x() >> 4, m.z() >> 4)) {
            return;
        }
        for (int up = 0; up < MirrorPlace.HIGH; up++) {
            if (s.world.getBlockAt(m.x(), m.y() + up, m.z()).getType() != Material.BARRIER) {
                gone(s, true); // somebody's world editing took a part of it: the rest comes down with it
                return;
            }
        }
        Location mid = s.middle();
        List<Player> near = new ArrayList<>();
        for (Player p : s.world.getPlayers()) {
            if (p.getLocation().distanceSquared(mid) <= SEEN * SEEN) {
                near.add(p);
            }
        }
        if (near.isEmpty()) {
            return;
        }
        if (!s.up()) {
            if (!mid.getChunk().isEntitiesLoaded()) {
                return;
            }
            build(s);
        }
        for (Player p : near) {
            s.frame.show(plugin, p, service.draws(p));
            glass(s, p, seconds % GLASS_AGAIN == 0);
        }
    }

    /**
     * A Bedrock player's game draws no displays: they are told the barriers are blue glass, when they come near and
     * {@code again} whenever the game may have sent them the barriers since.
     */
    private void glass(Standing s, Player p, boolean again) {
        if (!Bedrock.is(p)) {
            return;
        }
        List<Standing> here = worlds.get(s.world.getUID());
        if (here == null || !here.contains(s) || !p.isOnline() || !p.getWorld().equals(s.world)
                || p.getLocation().distanceSquared(s.middle()) > GLASS * GLASS) {
            s.glass.remove(p.getUniqueId());
        } else if (s.glass.add(p.getUniqueId()) || again) {
            for (int up = 0; up < MirrorPlace.HIGH; up++) {
                p.sendBlockChange(new Location(s.world, s.place.x(), s.place.y() + up, s.place.z()),
                        Material.LIGHT_BLUE_STAINED_GLASS.createBlockData());
            }
        }
    }

    // ---- the reflections -------------------------------------------------------------------------------------------------

    /** Every other tick: the reflections move with their people; a few times a second it is looked who is there. */
    void tick() {
        ticks++;
        for (List<Standing> all : worlds.values()) {
            for (Standing s : all) {
                if (!s.up()) {
                    continue;
                }
                try {
                    if (ticks % LOOK_EVERY == 0) {
                        look(s);
                    }
                    for (Map.Entry<UUID, Figure> f : s.figures.entrySet()) {
                        Player p = Bukkit.getPlayer(f.getKey());
                        if (p != null) {
                            move(s, p, f.getValue());
                        }
                    }
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Wardrobe: a reflection at " + s.place + " went wrong", e);
                    s.figures.values().forEach(Figure::remove);
                    s.figures.clear();
                }
            }
        }
    }

    /** Whether {@code p} has a reflection in {@code s} now. */
    private boolean reflected(Standing s, Player p) {
        if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.isInvisible()
                || p.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
            return false;
        }
        Location l = p.getLocation();
        if (!s.place.before(l.getX(), l.getY(), l.getZ(), s.figures.containsKey(p.getUniqueId()))) {
            return false;
        }
        // not through a wall: from their eyes to just in front of the glass
        return p.hasLineOfSight(MirrorFrame.point(s.world, s.place.spot(), 0, 1.4, 1.1));
    }

    /** Who stands before the mirror, and who sees whom in it. */
    private void look(Standing s) {
        Location mid = s.middle();
        List<Player> around = new ArrayList<>();
        List<Player> before = new ArrayList<>();
        for (Player p : s.world.getPlayers()) {
            if (p.getLocation().distanceSquared(mid) > 32 * 32) {
                continue;
            }
            around.add(p);
            if (reflected(s, p)) {
                before.add(p);
            }
        }
        for (Iterator<Map.Entry<UUID, Figure>> it = s.figures.entrySet().iterator(); it.hasNext(); ) {
            var f = it.next();
            if (!f.getValue().body.isValid() || !f.getValue().wings.valid()
                    || before.stream().noneMatch(p -> p.getUniqueId().equals(f.getKey()))) {
                f.getValue().remove();
                it.remove();
            }
        }
        long now = System.currentTimeMillis();
        for (Player p : before) {
            Figure f = s.figures.get(p.getUniqueId());
            if (f == null) {
                f = figure(s, p);
                s.figures.put(p.getUniqueId(), f);
                greet(s, p, now);
            }
            lastSeen.put(p.getUniqueId(), now);
            wear(s, p, f);
        }
        before.sort(java.util.Comparator.comparingDouble(p -> p.getLocation().distanceSquared(mid)));
        for (Player viewer : around) {
            // their own if they have one, else whoever is nearest to the glass (and not hidden from them)
            Player seen = s.figures.containsKey(viewer.getUniqueId()) ? viewer : null;
            for (int i = 0; seen == null && i < before.size(); i++) {
                seen = viewer.canSee(before.get(i)) ? before.get(i) : null;
            }
            for (Map.Entry<UUID, Figure> f : s.figures.entrySet()) {
                boolean show = seen != null && f.getKey().equals(seen.getUniqueId());
                if (show && f.getValue().shownTo.add(viewer.getUniqueId())) {
                    viewer.showEntity(plugin, f.getValue().body);
                } else if (!show && f.getValue().shownTo.remove(viewer.getUniqueId())) {
                    viewer.hideEntity(plugin, f.getValue().body);
                }
                f.getValue().wings.show(plugin, viewer, show && service.draws(viewer));
            }
            if (seen != null && !seen.equals(viewer) && service.draws(seen) != service.draws(viewer)) {
                Figure f = s.figures.get(seen.getUniqueId());
                Map<EquipmentSlot, ItemStack> theirs = service.asSeen(seen, service.draws(viewer));
                theirs.put(EquipmentSlot.CHEST, DressItems.wingless(theirs.get(EquipmentSlot.CHEST)));
                if (!service.draws(viewer)) { // nor a picture in a hand that they can't draw
                    theirs.put(EquipmentSlot.HAND, plain(f.worn.get(EquipmentSlot.HAND)));
                    theirs.put(EquipmentSlot.OFF_HAND, plain(f.worn.get(EquipmentSlot.OFF_HAND)));
                }
                DressService.send(viewer, f.body, theirs);
            }
        }
    }

    /** {@code held} as somebody without the pack sees it: as its own item where the pack has a picture for it. */
    private static ItemStack plain(ItemStack held) {
        if (held == null) {
            return new ItemStack(Material.AIR);
        }
        ItemStack settled = KitchenItems.settled(held, false);
        if (settled != null) {
            return settled;
        }
        var model = held.getType().isAir() ? null : held.getData(DataComponentTypes.ITEM_MODEL);
        if (model == null || !model.namespace().equals("hcm")) {
            return held;
        }
        ItemStack out = held.clone();
        out.resetData(DataComponentTypes.ITEM_MODEL);
        return out;
    }

    /** {@code p}'s figure, put where their reflection is; nobody is shown it yet. */
    private Figure figure(Standing s, Player p) {
        MirrorPlace.Image i = image(s, p, false, false);
        Mannequin m = s.world.spawn(new Location(s.world, i.x(), i.y(), i.z(), i.yaw(), i.pitch()), Mannequin.class, made -> {
            MirrorFrame.tag(made, "reflection");
            made.setVisibleByDefault(false);
            made.setInvulnerable(true);
            made.setImmovable(true);
            made.setGravity(false);
            made.setSilent(true);
            made.setCollidable(false);
            made.setCanPickupItems(false);
            made.setRemoveWhenFarAway(false);
            made.setDescription(Component.empty());
            LookName.give(made, "&dWardrobe Mirror");
            try {
                made.setProfile(ResolvableProfile.resolvableProfile(p.getPlayerProfile()));
                made.setSkinParts(p.getClientOption(ClientOption.SKIN_PARTS));
            } catch (RuntimeException e) {
                // no skin to be had: the plain figure in their clothes
            }
            // what is in the right hand is on the right in a mirror: the figure facing them holds it in its left
            made.setMainHand(p.getMainHand() == MainHand.RIGHT ? MainHand.LEFT : MainHand.RIGHT);
        });
        return new Figure(m, i);
    }

    private static MirrorPlace.Image image(Standing s, Player p, boolean wings, boolean curtsy) {
        Location l = p.getLocation();
        return s.place.image(l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch(), wings, curtsy);
    }

    private static boolean elytra(Player p) {
        ItemStack chest = p.getInventory().getChestplate();
        return chest != null && chest.getType() == Material.ELYTRA;
    }

    /** Whether {@code p} crouches in something that is too wide for it in the mirror: then the figure curtsies. */
    private static boolean curtsies(Player p, Figure f) {
        return p.isSneaking() && (f.skirt || f.wings.worn() || elytra(p));
    }

    private void move(Standing s, Player p, Figure f) {
        boolean curtsy = curtsies(p, f);
        MirrorPlace.Image i = image(s, p, f.wings.worn(), curtsy);
        if (!i.equals(f.at)) {
            f.at = i;
            f.points = MirrorRoom.body(f.points, i.yaw());
            f.body.teleport(new Location(s.world, i.x(), i.y(), i.z(), i.yaw(), i.pitch()));
            f.body.setRotation(i.yaw(), i.pitch());
        }
        Pose pose = p.isSneaking() && !curtsy ? Pose.SNEAKING : Pose.STANDING;
        if (f.body.getPose() != pose) {
            f.body.setPose(pose, true);
        }
        AttributeInstance mine = p.getAttribute(Attribute.SCALE);
        AttributeInstance theirs = f.body.getAttribute(Attribute.SCALE);
        // tiny before the mirror is tiny in it; never too big for the case
        double scale = (mine == null ? 1 : Math.min(1, mine.getValue())) * (elytra(p) ? MirrorRoom.ELYTRA
                : f.brim ? MirrorRoom.BRIM : MirrorRoom.SCALE);
        if (theirs != null && Math.abs(theirs.getBaseValue() - scale) > 0.001) {
            theirs.setBaseValue(scale);
        }
        f.wings.follow(new Location(s.world, i.x(), i.y(), i.z()), f.points, s.place.spot().yaw(), scale);
        Twirl twirl = twirls.computeIfAbsent(p.getUniqueId(), k -> new Twirl());
        if (twirl.look(p.getYaw(), System.currentTimeMillis()) && dressed(p)) {
            twirled(s, p, f);
        }
    }

    /** The figure wears what its player does, as they see it; the wings are drawn apart. */
    private void wear(Standing s, Player p, Figure f) {
        Map<EquipmentSlot, ItemStack> pack = service.asSeen(p, true); // as whoever draws the pack sees them
        f.wings.wear(DressItems.wings(pack.get(EquipmentSlot.CHEST)));
        f.skirt = DressItems.dressed(pack.get(EquipmentSlot.CHEST)) || DressItems.dressed(pack.get(EquipmentSlot.LEGS));
        f.brim = MirrorRoom.brimmed(DressItems.headPiece(pack.get(EquipmentSlot.HEAD)));
        Map<EquipmentSlot, ItemStack> now = service.asSeen(p, service.draws(p));
        now.put(EquipmentSlot.CHEST, DressItems.wingless(now.get(EquipmentSlot.CHEST)));
        boolean straight = MirrorRoom.straight(f.turned(s.place));
        now.put(EquipmentSlot.HAND, held(p.getInventory().getItemInMainHand(), straight));
        now.put(EquipmentSlot.OFF_HAND, held(p.getInventory().getItemInOffHand(), straight));
        for (Map.Entry<EquipmentSlot, ItemStack> e : now.entrySet()) {
            if (!Objects.equals(f.worn.get(e.getKey()), e.getValue())) {
                ItemStack copy = e.getValue().clone();
                f.worn.put(e.getKey(), copy);
                f.body.getEquipment().setItem(e.getKey(), copy, true);
            }
        }
    }

    /**
     * What is in a hand in the mirror: a small flower, while they look into it. A sword, a wand or a tool reaches as far
     * from its hand as the case is deep, and a hand that is empty is better than one that sticks out of the glass.
     */
    private static ItemStack held(ItemStack it, boolean straight) {
        return straight && Tag.SMALL_FLOWERS.isTagged(it.getType()) ? it : new ItemStack(Material.AIR);
    }

    /** They wave, their reflection waves (while it looks straight out: an arm to the side would leave the case). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent e) {
        for (Standing s : worlds.getOrDefault(e.getPlayer().getWorld().getUID(), List.of())) {
            Figure f = s.figures.get(e.getPlayer().getUniqueId());
            if (f != null && MirrorRoom.straight(f.turned(s.place))) {
                f.body.swingMainHand();
            }
        }
    }

    // ---- a little magic --------------------------------------------------------------------------------------------------

    private boolean dressed(Player p) {
        return !service.outfit(p.getUniqueId()).empty() && service.on(p);
    }

    /** Somebody dressed up steps before a mirror for the first time in a while: it lights up a little. */
    private void greet(Standing s, Player p, long now) {
        Long last = lastSeen.get(p.getUniqueId());
        if (!dressed(p) || (last != null && now - last < GREET_AGAIN)) {
            return;
        }
        sparkle(s, 14);
        p.playSound(s.middle(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.6f);
    }

    /** Sparkles round the frame. */
    private static void sparkle(Standing s, int n) {
        var spot = s.place.spot();
        for (int i = 0; i < n; i++) {
            double t = (double) i / n * 2 - 1; // up one side, over the top, down the other
            double along = Math.max(-0.8, Math.min(0.8, t * 2.1));
            double up = Math.abs(t) < 0.38 ? 2.75 : 2.75 * (1 - Math.abs(t)) / 0.62;
            s.world.spawnParticle(i % 2 == 0 ? Particle.END_ROD : Particle.WAX_OFF,
                    MirrorFrame.point(s.world, spot, along, Math.max(0.1, up), 1.25), 1, 0.05, 0.05, 0.05, 0.005);
        }
    }

    /** Once round in a costume before the mirror: petals and sparkles, here and in the glass. */
    private void twirled(Standing s, Player p, Figure f) {
        Location at = p.getLocation();
        for (int i = 0; i < 20; i++) { // a ring round them, never in their eyes
            double a = Math.PI * 2 * i / 20;
            s.world.spawnParticle(i % 2 == 0 ? Particle.CHERRY_LEAVES : Particle.END_ROD, at.getX() + Math.cos(a) * 1.1,
                    at.getY() + 0.3 + (i % 5) * 0.2, at.getZ() + Math.sin(a) * 1.1, 1, 0.05, 0.1, 0.05, 0.01);
        }
        Location there = f.body.getLocation();
        s.world.spawnParticle(Particle.CHERRY_LEAVES, there.clone().add(0, 1.9, 0), 8, 0.3, 0.1, 0.1, 0);
        s.world.spawnParticle(Particle.END_ROD, there.clone().add(0, 0.9, 0), 12, 0.35, 0.6, 0.1, 0.01);
        float[] notes = {1.0f, 1.26f, 1.5f, 2.0f};
        for (int i = 0; i < notes.length; i++) {
            float note = notes[i];
            Bukkit.getScheduler().runTaskLater(plugin, () -> s.world.playSound(p.getLocation(),
                    Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, note), 1L + i * 2L);
        }
    }
}
