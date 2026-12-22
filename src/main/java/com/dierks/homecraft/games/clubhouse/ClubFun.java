package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.arcade.christmas.ChristmasFun;
import com.dierks.homecraft.arcade.christmas.ChristmasFun.Hint;
import com.dierks.homecraft.arcade.christmas.ChristmasFun.Plate;
import com.dierks.homecraft.arcade.christmas.ChristmasFunService;
import com.dierks.homecraft.arcade.christmas.ChristmasItems;
import com.dierks.homecraft.arcade.christmas.ChristmasService;
import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.util.Fireworks;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The little Christmas events in the Clubhouse (0.66.0): the Elf ({@link ClubElf}), Rudolph's reindeer hunt and Santa's
 * plate ({@link ChristmasFunDecor}, drawn by {@link ClubDecor} with the rest of Christmas's decoration), their taps, the
 * sparkles only one player sees (a reindeer they have found, their own treat on the plate, a thank-you waiting), and the
 * short jingle and picture hint for a player coming in. What each gives is {@link ChristmasFunService}'s.
 *
 * <p><b>No reading needed.</b> A find is a jingle, a hop, confetti; the reindeer counter is red dots that fill in; the
 * hint at the door is pictures floating in front of the player for a few seconds (the Elf's own red cap, Rudolph's
 * nose, a present, a cookie). The plate asks for nothing: a tap leaves a cookie. The few words are for the grown-up
 * beside her.
 *
 * <p><b>Nothing leads to a hiding place</b>: no sound or sparkle comes from the Elf or from a reindeer not yet found.
 *
 * <p><b>Trouble</b> in one piece is that piece's alone: one WARN, and the Elf, the reindeer, the plate or the hint
 * rests for a minute while the room (and the rest of Christmas) carries on. Main thread only.
 */
final class ClubFun {

    /** The pieces, each resting by itself after trouble. */
    static final int ELF = 0;
    static final int DEER = 1;
    static final int COOKIES = 2;
    static final int HINT = 3;
    private static final String[] PIECES = {"the Elf", "the reindeer hunt", "Santa's plate", "the hint at the door"};
    /** The hint comes this long after a player is first seen in the room, and its pictures stay this long. */
    static final long HINT_AFTER_MS = 3_000;
    static final long ICON_MS = 4_500;
    /** How near a found reindeer shows its little mark to the one who found it (blocks). */
    static final double MARK_REACH = 4.5;

    private final Clubhouse club;
    private final ClubDecor decor;
    private final ClubElf elf;
    private final long[] restUntil = new long[PIECES.length];
    private final String[] trouble = new String[PIECES.length];
    private final Map<UUID, Long> entered = new HashMap<>();
    private final List<Icon> icons = new ArrayList<>();
    private ChristmasFunService.State state = ChristmasFunService.State.NONE;
    private ClubhouseSite siteOf;
    private Map<Long, String> blocks = Map.of();
    private long now;
    private int beat;

    /** A hint's picture in the air, until it goes. */
    private record Icon(UUID id, long until) {
    }

    ClubFun(Clubhouse club, ClubDecor decor) {
        this.club = club;
        this.decor = decor;
        this.elf = new ClubElf(club);
    }

    private ChristmasFunService service() {
        return club.plugin() == null ? null : club.plugin().christmasFun();
    }

    private boolean resting(int piece) {
        return now < restUntil[piece];
    }

    private void trouble(int piece, Throwable e) {
        restUntil[piece] = now + 60_000;
        String what = String.valueOf(e);
        if (!what.equals(trouble[piece])) {
            trouble[piece] = what;
            club.log().log(java.util.logging.Level.WARNING, "Clubhouse: Christmas's " + PIECES[piece] + " went wrong;"
                    + " the room stays open and it is tried again in a minute", e);
        }
        if (piece == ELF) {
            try {
                elf.remove();
            } catch (RuntimeException | LinkageError ignored) {
                // a game entity left behind is swept at the next start
            }
        }
    }

    /** The room's blocks by place, worked out once a room. */
    private Map<Long, String> blocks(ClubhouseRoom room) {
        if (room.site() != siteOf) {
            siteOf = room.site();
            blocks = RegularSpots.blocks(siteOf.plan());
        }
        return blocks;
    }

    // ---- what is drawn --------------------------------------------------------------------------------------------

    /** The reindeer and Santa's plate for {@code room} now (the Elf is a mannequin of its own). */
    List<ClubhousePlanner.Prop> props(ClubhouseRoom room) {
        List<ClubhousePlanner.Prop> out = new ArrayList<>();
        if (room == null || room.site() == null) {
            return out;
        }
        Box box = room.site().box();
        if (state.reindeer() && !resting(DEER)) {
            try {
                out.addAll(ChristmasFunDecor.deer(blocks(room), box));
            } catch (RuntimeException | LinkageError e) {
                trouble(DEER, e);
            }
        }
        if (state.plate() != Plate.NONE && !resting(COOKIES)) {
            try {
                out.addAll(ChristmasFunDecor.plate(blocks(room), box, state.plate() == Plate.MORNING, state.treats()));
            } catch (RuntimeException | LinkageError e) {
                trouble(COOKIES, e);
            }
        }
        return out;
    }

    /** Once a second while the room is open and HCM's own ({@code ours}), with the visitors in it. */
    void second(ClubhouseRoom room, boolean ours, long at, Collection<Player> visitors, ChristmasService.View view) {
        now = at;
        beat++;
        ChristmasFunService s = service();
        try {
            state = s == null || !ours ? ChristmasFunService.State.NONE : s.state();
        } catch (RuntimeException e) {
            state = ChristmasFunService.State.NONE;
        }
        World w = !ours ? null : Bukkit.getWorld(room.world());
        if (w == null || s == null) {
            elf.remove();
            clearIcons();
            return;
        }
        Box box = room.site().box();
        if (!resting(ELF)) {
            try {
                ChristmasFunDecor.Place want = !state.elf() ? null
                        : ChristmasFunDecor.elfSpot(blocks(room), box, state.day(), s.elfNudge());
                elf.second(w, box, want, !visitors.isEmpty());
            } catch (RuntimeException | LinkageError e) {
                trouble(ELF, e);
            }
        }
        if (state.reindeer() && !resting(DEER) && (beat & 1) == 0) {
            try {
                marks(room, box, s, visitors);
            } catch (RuntimeException | LinkageError e) {
                trouble(DEER, e);
            }
        }
        if (state.plate() != Plate.NONE && !resting(COOKIES)) {
            try {
                plateSparkle(room, box, s, visitors);
            } catch (RuntimeException | LinkageError e) {
                trouble(COOKIES, e);
            }
        }
        if (!resting(HINT)) {
            try {
                hints(room, box, s, visitors, view);
            } catch (RuntimeException | LinkageError e) {
                trouble(HINT, e);
            }
        }
    }

    /** Every tick: the Elf's hop, and the hint's pictures going. */
    void tick(long at) {
        now = at;
        if (!resting(ELF)) {
            try {
                elf.tick(at);
            } catch (RuntimeException | LinkageError e) {
                trouble(ELF, e);
            }
        }
        if (!icons.isEmpty()) {
            for (Iterator<Icon> it = icons.iterator(); it.hasNext(); ) {
                Icon i = it.next();
                if (at >= i.until()) {
                    take(i.id());
                    it.remove();
                }
            }
        }
    }

    /** A reindeer a visitor has found shows them (and only them) a little green mark when they are near it. */
    private void marks(ClubhouseRoom room, Box box, ChristmasFunService s, Collection<Player> visitors) {
        List<ChristmasFunDecor.Place> places = ChristmasFunDecor.deerPlaces(blocks(room), box);
        for (Player p : visitors) {
            ChristmasFunService.Mine m = s.mine(p.getUniqueId());
            if (m == null || m.deer() == 0) {
                continue;
            }
            Location l = p.getLocation();
            for (int n = 0; n < places.size(); n++) {
                ChristmasFunDecor.Place at = places.get(n);
                if (at == null || !ChristmasFun.found(m.deer(), n)) {
                    continue;
                }
                double x = box.minX() + at.x();
                double y = box.minY() + at.y();
                double z = box.minZ() + at.z();
                if (l.distanceSquared(new Location(l.getWorld(), x, y, z)) <= MARK_REACH * MARK_REACH) {
                    p.spawnParticle(Particle.HAPPY_VILLAGER, x, y + 1.25, z, 1, 0.05, 0.05, 0.05, 0);
                }
            }
        }
    }

    /** A visitor's own treat on the plate sparkles for them; on Christmas morning the plate does, for a thank-you waiting. */
    private void plateSparkle(ClubhouseRoom room, Box box, ChristmasFunService s, Collection<Player> visitors) {
        ChristmasFunDecor.Place at = ChristmasFunDecor.plate(blocks(room), box);
        if (at == null) {
            return;
        }
        for (Player p : visitors) {
            Location l = p.getLocation();
            if (!ChristmasDecor.insideMain(box, l.getX(), l.getY(), l.getZ())) {
                continue;
            }
            ChristmasFunService.Mine m = s.mine(p.getUniqueId());
            if (m == null || m.treat() <= 0) {
                continue;
            }
            if (state.plate() == Plate.OUT) {
                double[] top = ChristmasFunDecor.treatTop(blocks(room), box, state.treats(), p.getUniqueId());
                if (top != null) {
                    p.spawnParticle(Particle.WAX_ON, top[0], top[1], top[2], 2, 0.08, 0.08, 0.08, 0);
                }
            } else if (!m.thanked()) {
                p.spawnParticle(Particle.WAX_ON, box.minX() + at.x(), box.minY() + at.y() + 0.45, box.minZ() + at.z(),
                        4, 0.2, 0.15, 0.2, 0);
            }
        }
    }

    // ---- the hint at the door -------------------------------------------------------------------------------------

    private void hints(ClubhouseRoom room, Box box, ChristmasFunService s, Collection<Player> visitors,
                       ChristmasService.View view) {
        entered.keySet().removeIf(id -> visitors.stream().noneMatch(p -> p.getUniqueId().equals(id)));
        for (Player p : visitors) {
            UUID id = p.getUniqueId();
            Long since = entered.get(id);
            if (since == null) {
                entered.put(id, now);
                continue;
            }
            if (since < 0 || now - since < HINT_AFTER_MS) {
                continue;
            }
            entered.put(id, -1L); // once a visit
            if (!s.settings().hint()) {
                continue;
            }
            ChristmasFunService.Mine m = s.mine(id);
            if (m == null) {
                continue;
            }
            boolean elfHere = state.elf() && elf.place() != null;
            // all eight found but the nose still owed (no room for it) is something to do too: the hint stays
            int left = state.reindeer() ? ChristmasFun.reindeerToDo(m.deer(), m.nose()) : 0;
            boolean plateHere = ChristmasFunDecor.plate(blocks(room), box) != null;
            List<Hint> hints = ChristmasFun.hints(view.presents() && view.unopened().contains(id), view.santa(),
                    plateHere && state.plate() == Plate.MORNING && m.treat() > 0 && !m.thanked(),
                    elfHere && !m.elf(), left, plateHere && state.plate() == Plate.OUT && m.treat() <= 0);
            if (hints.isEmpty()) {
                continue;
            }
            ChristmasService.jingle(p, p.getLocation());
            List<ItemStack> pictures = new ArrayList<>();
            for (Hint h : hints) {
                pictures.add(picture(h, s.draws(p)));
            }
            showIcons(p, pictures);
            if (hints.contains(Hint.REINDEER)) {
                p.sendActionBar(Text.of(ChristmasFun.dots(m.deer())));
            }
        }
    }

    /**
     * A hint's picture: a present, Santa's sack, a cookie (the thank-you waiting, or the plate that is out: what a tap
     * leaves on it, nothing to bring), the cap the Elf wears ({@link ClubElf#cap}), Rudolph's nose (as the pack draws
     * it for a player whose pack loaded, {@code draws}).
     */
    static ItemStack picture(Hint h, boolean draws) {
        return switch (h) {
            case PRESENT -> new ItemStack(Material.RED_SHULKER_BOX);
            case SANTA -> new ItemStack(Material.RED_BUNDLE);
            case THANKS, COOKIES -> new ItemStack(Material.COOKIE);
            case ELF -> ClubElf.cap();
            case REINDEER -> ChristmasItems.nose(0, draws);
        };
    }

    /** Pictures in a row in front of {@code p}, at their eyes' height, for them alone, for a few seconds. */
    private void showIcons(Player p, List<ItemStack> pictures) {
        Location eye = p.getEyeLocation();
        World w = eye.getWorld();
        double yaw = Math.toRadians(eye.getYaw());
        Vector ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector side = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
        double far = 1.8;
        RayTraceResult hit = w.rayTraceBlocks(eye, ahead, far + 0.4, FluidCollisionMode.NEVER, true);
        if (hit != null) {
            far = Math.max(0.6, hit.getHitPosition().distance(eye.toVector()) - 0.4);
        }
        int n = pictures.size();
        for (int i = 0; i < n; i++) {
            Location at = eye.clone().add(ahead.clone().multiply(far)).add(side.clone().multiply((i - (n - 1) / 2.0)
                    * 0.5 * far / 1.8)).add(0, -0.05, 0);
            at.setYaw(0f);
            at.setPitch(0f);
            ItemStack item = pictures.get(i);
            float size = (float) (0.4 * far / 1.8);
            ItemDisplay d = w.spawn(at, ItemDisplay.class, e -> {
                WorldEntities.tag(e, club, null);
                e.setVisibleByDefault(false);
                e.setItemStack(item);
                e.setBillboard(Display.Billboard.CENTER);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(size, size, size), new Quaternionf()));
            });
            p.showEntity(club.plugin(), d);
            icons.add(new Icon(d.getUniqueId(), now + ICON_MS));
        }
    }

    private static void take(UUID id) {
        Entity e = Bukkit.getEntity(id);
        if (e != null) {
            e.remove();
        }
    }

    private void clearIcons() {
        for (Icon i : icons) {
            take(i.id());
        }
        icons.clear();
    }

    // ---- taps -----------------------------------------------------------------------------------------------------

    /** What a tap on {@code e} is: {@link #ELF}, {@link #DEER}, {@link #COOKIES}, or {@code -1} for none of them. */
    int pieceOf(Entity e) {
        if (elf.is(e)) {
            return ELF;
        }
        String key = decor.keyOf(e);
        if (ChristmasFunDecor.deerOf(key) >= 0) {
            return DEER;
        }
        return ChristmasFunDecor.isPlate(key) ? COOKIES : -1;
    }

    /** {@code p} tapped {@code e}, one of ours ({@link #pieceOf}), once. */
    void tapped(Player p, Entity e, int piece, long at) {
        now = at;
        ChristmasFunService s = service();
        if (s == null || resting(piece)) {
            return;
        }
        try {
            switch (piece) {
                case ELF -> elfTap(p, s);
                case DEER -> deerTap(p, s, ChristmasFunDecor.deerOf(decor.keyOf(e)), e.getLocation());
                default -> plateTap(p, s, e.getLocation());
            }
        } catch (RuntimeException | LinkageError ex) {
            trouble(piece, ex);
        }
    }

    private void elfTap(Player p, ChristmasFunService s) {
        Location head = elf.head();
        Location at = head == null ? p.getLocation() : head;
        switch (s.elfFound(p)) {
            case FOUND -> {
                elf.hop(p, now);
                ChristmasService.jingle(p, at);
                p.playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.7f);
                confetti(at);
                p.sendMessage(Text.of("&aYou found the elf! &fA candy cane for you. &7It hides somewhere new tomorrow."));
            }
            case ALREADY -> {
                elf.wave(p);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.5f, 1.4f);
                p.sendActionBar(Text.of("&fThe elf waves! &7It hides somewhere new tomorrow."));
            }
            case NO_ROOM -> {
                elf.wave(p);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
                p.sendMessage(Text.of("&fThe elf has a candy cane for you! &7Make room in your pockets first."));
            }
            default -> {
            }
        }
    }

    private void deerTap(Player p, ChristmasFunService s, int n, Location where) {
        ChristmasFunService.DeerTap t = s.deerFound(p, n);
        Location at = where.clone().add(0, 0.6, 0);
        String name = n >= 0 && n < ChristmasFun.NAMES.size() ? ChristmasFun.NAMES.get(n) : "a reindeer";
        switch (t.what()) {
            case NEW -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.2f);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.6f);
                p.spawnParticle(Particle.HAPPY_VILLAGER, at, 12, 0.3, 0.3, 0.3, 0);
                p.spawnParticle(Particle.END_ROD, at, 8, 0.2, 0.3, 0.2, 0.02);
                counter(p, t.mask(), "&fYou found &c" + name + "&f!");
            }
            case ALREADY -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.4f, 1.0f);
                p.sendActionBar(Text.of(ChristmasFun.dots(t.mask())));
            }
            case ALL -> {
                ChristmasService.jingle(p, at);
                p.playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                confetti(at);
                Fireworks.burstInView(p);
                counter(p, t.mask(), "&c&lAll eight reindeer!");
                p.sendMessage(Text.of("&c&lAll eight reindeer! &fRudolph's Red Nose is yours to keep."));
            }
            case NO_ROOM -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
                p.sendMessage(Text.of("&fAll eight reindeer! &7Make room in your pockets, then tap one again."));
            }
            default -> {
            }
        }
    }

    /** The picture counter, big on the screen for a moment and on the action bar, with a line under it. */
    private static void counter(Player p, long mask, String line) {
        String dots = ChristmasFun.dots(mask);
        p.showTitle(Title.title(Text.of(dots), Text.of(line),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2200), Duration.ofMillis(500))));
        p.sendActionBar(Text.of(dots));
    }

    private void plateTap(Player p, ChristmasFunService s, Location where) {
        Location at = where.clone().add(0, 0.4, 0);
        switch (s.plateTap(p)) {
            case LEFT -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.3f);
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.7f, 1.7f);
                at.getWorld().spawnParticle(Particle.HEART, at, 5, 0.25, 0.15, 0.25, 0);
                p.sendActionBar(Text.of("&fA treat for Santa! &7Come back and tap the plate on Christmas morning."));
            }
            case ALREADY -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.4f, 1.2f);
                p.spawnParticle(Particle.WAX_ON, at, 6, 0.2, 0.1, 0.2, 0);
                p.sendActionBar(Text.of("&fYour treat is waiting for Santa."));
            }
            case THANKED -> {
                ChristmasService.jingle(p, at);
                p.playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                confetti(at);
                p.showTitle(Title.title(Text.of("&c&lThank you!"), Text.of("&fLove, Santa"),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))));
                p.sendMessage(Text.of("&c&lSanta&f: Thank you for the treat! &7He left something for you."));
            }
            case THANKED_ALREADY, NOTHING_LEFT -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BELL, 0.4f, 1.0f);
                p.sendActionBar(Text.of("&fSanta ate every crumb!"));
            }
            case NO_ROOM -> {
                p.playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1.0f);
                p.sendMessage(Text.of("&fSanta left something for you! &7Make room in your pockets first."));
            }
            default -> {
            }
        }
    }

    /** Confetti, for everyone near. */
    private static void confetti(Location at) {
        World w = at.getWorld();
        w.spawnParticle(Particle.FIREWORK, at, 20, 0.25, 0.25, 0.25, 0.08);
        Color[] colours = {Color.RED, Color.LIME, Color.YELLOW, Color.AQUA, Color.FUCHSIA, Color.ORANGE};
        for (Color c : colours) {
            w.spawnParticle(Particle.DUST, at, 6, 0.4, 0.4, 0.4, 0, new Particle.DustOptions(c, 1.1f));
        }
    }

    // ---- going ----------------------------------------------------------------------------------------------------

    /** {@code id} left the Clubhouse: hinted again next time. */
    void gone(UUID id) {
        entered.remove(id);
        ChristmasFunService s = service();
        if (s != null) {
            s.gone(id);
        }
    }

    /** Everything of ours that isn't {@link ClubDecor}'s comes down (the room closed or moved, the Clubhouse stopped). */
    void remove() {
        try {
            elf.remove();
            clearIcons();
        } catch (RuntimeException | LinkageError ignored) {
            // swept at the next start
        }
        entered.clear();
        state = ChristmasFunService.State.NONE;
        siteOf = null;
        blocks = Map.of();
    }

    // ---- for the admins ---------------------------------------------------------------------------------------------

    /** For the admins' status: one line a piece. */
    List<String> statusLines(ClubhouseRoom room) {
        List<String> out = new ArrayList<>();
        boolean ours = room != null && room.open() && !room.hand() && room.site() != null;
        if (!ours) {
            out.add("The Elf, the reindeer and Santa's plate are only in HCM's own Clubhouse, while it is open.");
            return out;
        }
        Box box = room.site().box();
        Map<Long, String> b = blocks(room);
        ChristmasFunService s = service();
        List<ChristmasFunDecor.Place> spots = ChristmasFunDecor.elfSpots(b, box);
        ChristmasFunDecor.Place spot = !state.elf() || s == null ? null
                : ChristmasFunDecor.elfSpot(b, box, state.day(), s.elfNudge());
        out.add("The Elf: " + (resting(ELF) ? "resting after trouble" : spot == null ? "not hiding today"
                : "hiding " + spot.name() + " (" + where(box, spot) + "; place " + (spots.indexOf(spot) + 1) + " of "
                + spots.size() + ")" + (elf.place() == null ? ", shown when someone comes in" : "")));
        int deer = 0;
        for (ChristmasFunDecor.Place p : ChristmasFunDecor.deerPlaces(b, box)) {
            deer += p == null ? 0 : 1;
        }
        out.add("Reindeer: " + (resting(DEER) ? "resting after trouble" : !state.reindeer() ? "not out"
                : deerStatus(deer)));
        out.add("Santa's plate: " + (resting(COOKIES) ? "resting after trouble" : state.plate() == Plate.NONE ? "not out"
                : ChristmasFunDecor.plate(b, box) == null ? "no table for it in this room"
                : (state.plate() == Plate.OUT ? "out, taking treats" : "Christmas morning: crumbs and thank-yous") + ", "
                + state.treats().size() + " treat(s) left"));
        return out;
    }

    /**
     * How many reindeer stand in the room, for the admins' status: plainly, and in red, when fewer than eight do (a
     * saved room with every place of one blocked), since the hunt can then never be finished.
     */
    static String deerStatus(int standing) {
        if (standing >= ChristmasFun.REINDEER) {
            return standing + " hidden in the Clubhouse";
        }
        return "&conly " + standing + " of " + ChristmasFun.REINDEER + " have a place in this room, so nobody can find"
                + " all eight. &7/hcm christmas reindeer where &7says which has none";
    }

    /** Where each reindeer is, for an admin. */
    List<String> deerLines(ClubhouseRoom room) {
        List<String> out = new ArrayList<>();
        if (room == null || room.site() == null) {
            return out;
        }
        Box box = room.site().box();
        List<ChristmasFunDecor.Place> places = ChristmasFunDecor.deerPlaces(blocks(room), box);
        for (int n = 0; n < places.size(); n++) {
            ChristmasFunDecor.Place p = places.get(n);
            out.add(ChristmasFun.NAMES.get(n) + ": " + (p == null ? "no place in this room" : p.name() + " ("
                    + where(box, p) + ")"));
        }
        return out;
    }

    private static String where(Box box, ChristmasFunDecor.Place p) {
        return String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", box.minX() + p.x(), box.minY() + p.y(),
                box.minZ() + p.z());
    }
}
