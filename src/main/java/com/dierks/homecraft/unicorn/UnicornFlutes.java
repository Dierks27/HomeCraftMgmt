package com.dierks.homecraft.unicorn;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.dressup.DressService;
import com.dierks.homecraft.games.clubhouse.HideAndSeek;
import com.dierks.homecraft.games.clubhouse.HideShow;
import com.dierks.homecraft.games.hideout.HideOutside;
import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.FluteArt;
import com.dierks.homecraft.pack.FluteArt.Said;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.util.TokenPrizes;
import com.dierks.homecraft.util.Whereabouts;
import com.dierks.homecraft.wand.WandItem;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Unicorn Flute in its owner's things, its tune, and the pictures it speaks in.
 *
 * <p><b>Always there.</b> Once a second everybody's things are looked at ({@link UnicornRules#flute}): whoever has a
 * unicorn and is at home without a flute is given one. However they came home (out of a game, a crash, the castle, a
 * death, a gift while they were away), the next look finds them. A game's things are the game's: nothing is given or
 * taken until they are home from all of them and their own things are back.
 *
 * <p><b>What it says</b> is a picture over the hot bar ({@link FluteArt.Said}) with the words for a grown-up under it. It
 * waits for a closed screen, the news of the flute also until the pack is loaded. What was said in a game is dropped
 * at home, and the other way round.
 *
 * <p><b>In a round of Hide and Seek</b> it says nothing by itself, and what it had just said goes when the round begins
 * ({@link #still}): the line over the hot bar is the round's. Played there it answers on that line ({@link #sayPlaying}).
 */
final class UnicornFlutes {

    /** Somebody is home once this many looks (seconds) in a row have found them there. */
    private static final int HOME_LOOKS = 2;
    /** Whoever isn't drawn the pack after this many looks at home has none; until then it may still be loading. */
    private static final int PACK_LOOKS = 30;
    /** A picture stays this long (seconds). */
    private static final int SAID_FOR = 5;

    /** A picture still being shown: the words on each side of its middle, and for how many seconds more. */
    private static final class Saying {
        final Said said;
        final String before;
        final String after;
        /** Whether they were at home when it was said. */
        final boolean home;
        int left = SAID_FOR;

        Saying(Said said, String before, String after, boolean home) {
            this.said = said;
            this.before = before;
            this.after = after;
            this.home = home;
        }
    }

    private final HomeCraftManagement plugin;
    private final DressService wardrobe;
    private final Map<UUID, Integer> looksHome = new HashMap<>();
    private final Map<UUID, Saying> saying = new HashMap<>();
    /** Who has been told that their bag is too full for it. */
    private final Set<UUID> toldFull = new HashSet<>();

    UnicornFlutes(HomeCraftManagement plugin, DressService wardrobe) {
        this.plugin = plugin;
        this.wardrobe = wardrobe;
    }

    // ---- at home -----------------------------------------------------------------------------------------------------

    /** Home from every game, and in no Games world. */
    private boolean atHome(Player p) {
        return Whereabouts.homeFromGames(plugin, p) && !Whereabouts.gamesWorld(plugin, p.getWorld());
    }

    /** Whether {@code p} has been home for a moment: their own things are back, they have arrived, and no round is on. */
    boolean settled(Player p) {
        return looksHome.getOrDefault(p.getUniqueId(), 0) >= HOME_LOOKS && atHome(p) && round(p) == null;
    }

    /** What shows {@code p} the round of Hide and Seek they are in, or {@code null}: in none. */
    HideShow round(Player p) {
        HideShow outside = HideOutside.showOf(plugin.games(), p.getUniqueId());
        return outside != null ? outside : HideAndSeek.showOf(plugin.games(), p.getUniqueId());
    }

    /** Whether {@code p} sees the game: the pack is loaded (a client covers everything while it loads), or never will be. */
    boolean sees(Player p) {
        return wardrobe.draws(p) || looksHome.getOrDefault(p.getUniqueId(), 0) >= PACK_LOOKS;
    }

    /** Whether {@code p} has a screen open. */
    static boolean busy(Player p) {
        InventoryType open = p.getOpenInventory().getType();
        return open != InventoryType.CRAFTING && open != InventoryType.CREATIVE;
    }

    // ---- once a second -----------------------------------------------------------------------------------------------

    /** One look at {@code p}'s things: one flute, drawn the way they can draw it, or none for who has no unicorn. */
    void look(Player p, boolean on) {
        UUID id = p.getUniqueId();
        boolean home = atHome(p);
        looksHome.put(id, home ? Math.min(looksHome.getOrDefault(id, 0) + 1, PACK_LOOKS) : 0);
        speak(p, home);
        var inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (UnicornItems.old(item)) {
                inv.setItem(i, UnicornItems.call(wardrobe.draws(p))); // a horn from before the flutes
                sayFlute(p);
            } else if (UnicornItems.isCall(item)) {
                ItemStack copy = item.clone();
                if (UnicornItems.withModel(copy, wardrobe.draws(p))) {
                    inv.setItem(i, copy);
                }
            }
        }
        boolean owns = wardrobe.ownsUnicorn(id);
        switch (UnicornRules.flute(wardrobe.ready(id), owns, on, settled(p),
                !p.isDead() && p.getGameMode() != GameMode.SPECTATOR, has(p))) {
            case TAKE -> clear(inv);
            case GIVE -> give(p);
            default -> {
                for (int spare : UnicornRules.spareFlutes(Arrays.asList(inv.getContents()), UnicornItems::isCall, true)) {
                    inv.setItem(spare, null); // a second one: a Creative copy
                }
            }
        }
    }

    void forget(UUID id) {
        looksHome.remove(id);
        saying.remove(id);
        toldFull.remove(id);
    }

    // ---- having one --------------------------------------------------------------------------------------------------

    /** Whether {@code p} carries a flute: in the bag, the off hand, on the cursor or in their crafting square. */
    boolean has(Player p) {
        if (UnicornItems.isCall(p.getItemOnCursor())) {
            return true;
        }
        Inventory top = p.getOpenInventory().getTopInventory();
        return Arrays.stream(p.getInventory().getContents()).anyMatch(UnicornItems::isCall)
                || top.getType() == InventoryType.CRAFTING
                && Arrays.stream(top.getContents()).anyMatch(UnicornItems::isCall);
    }

    /** Put a flute in {@code p}'s things, who is at home without one: into the hot bar, where they find it. */
    private void give(Player p) {
        PlayerInventory inv = p.getInventory();
        boolean[] free = new boolean[36];
        boolean[] may = new boolean[36];
        for (int i = 0; i < 36; i++) {
            ItemStack item = inv.getItem(i);
            free[i] = item == null || item.getType().isAir();
            may[i] = !free[i] && !TokenPrizes.is(item) && !WandItem.is(item);
        }
        UnicornRules.Place place = UnicornRules.place(free, may, inv.getHeldItemSlot());
        if (place == null) {
            if (toldFull.add(p.getUniqueId())) {
                say(p, Said.BAG_FULL, "Your bag is full!", "Make room for your flute.");
                p.playSound(p.getLocation(), Sound.ITEM_BUNDLE_INSERT_FAIL, 0.8f, 1f);
            }
            return;
        }
        if (place.moved() >= 0) {
            inv.setItem(place.moved(), inv.getItem(place.slot()));
        }
        inv.setItem(place.slot(), UnicornItems.call(wardrobe.draws(p)));
        toldFull.remove(p.getUniqueId());
        clear(p.getEnderChest()); // one put away there is this one
        sayFlute(p);
    }

    /** Here it is. */
    private void sayFlute(Player p) {
        say(p, Said.FLUTE, "Your Unicorn Flute!", "Right-click to play it.");
        p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.2f);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
    }

    static void clear(Inventory inv) {
        for (int slot : UnicornRules.spareFlutes(Arrays.asList(inv.getContents()), UnicornItems::isCall, false)) {
            inv.setItem(slot, null);
        }
    }

    // ---- the tune ----------------------------------------------------------------------------------------------------

    /** {@code p} plays the tune: everybody near hears it, and each note flies up from them. */
    void play(Player p) {
        for (FluteTune.Note n : FluteTune.NOTES) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!p.isConnected() || p.isDead() || round(p) != null) {
                    return; // and in a round it would say where they hide
                }
                Location at = p.getEyeLocation();
                at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.9f, n.pitch());
                at.add(at.getDirection().setY(0).multiply(0.5)).add(Math.sin(n.at()) * 0.35, 0.25, Math.cos(n.at()) * 0.35);
                note(at, n);
                at.getWorld().spawnParticle(Particle.DUST, at, 2, 0.12, 0.12, 0.12, 0, new Particle.DustOptions(
                        Color.fromRGB(UnicornService.SPARKLE[n.step() % UnicornService.SPARKLE.length]), 0.8f));
            }, n.at() + 1L);
        }
    }

    /** One note in its colour at {@code at}. */
    static void note(Location at, FluteTune.Note n) {
        at.getWorld().spawnParticle(Particle.NOTE, at, 0, n.colour(), 0, 0, 1);
    }

    // ---- what it says ------------------------------------------------------------------------------------------------

    /** Say {@code said} to {@code p}: its picture over the middle of the words. Nothing in a round. */
    void say(Player p, Said said, String before, String after) {
        if (round(p) != null) {
            return;
        }
        boolean home = atHome(p);
        saying.put(p.getUniqueId(), new Saying(said, before, after, home));
        speak(p, home);
    }

    /** What {@code p} was being told is no news any more. */
    void hush(Player p, Said... said) {
        Saying s = saying.get(p.getUniqueId());
        if (s != null && List.of(said).contains(s.said)) {
            saying.remove(p.getUniqueId());
        }
    }

    /**
     * A round begins: whatever it was telling {@code p}, or has just told them, is gone at once. News of the flute itself,
     * told only once (the pack was still loading, a screen was open), waits for the end of the round ({@link #speak}).
     */
    void still(Player p) {
        Saying s = saying.remove(p.getUniqueId());
        if (s != null && ofTheFlute(s.said)) {
            saying.put(p.getUniqueId(), new Saying(s.said, s.before, s.after, s.home));
        }
        p.sendActionBar(Component.empty());
    }

    /** Whether {@code p} is being told something. */
    boolean speaking(Player p) {
        return saying.containsKey(p.getUniqueId());
    }

    /** Whether it is {@code said}. */
    boolean says(Player p, Said said) {
        Saying s = saying.get(p.getUniqueId());
        return s != null && s.said == said;
    }

    /** {@code said} stays up as long as this is asked. @return whether it is what {@code p} is being told */
    boolean stays(Player p, Said said) {
        if (!says(p, said)) {
            return false;
        }
        saying.get(p.getUniqueId()).left = SAID_FOR;
        return true;
    }

    /** It is at home, and that is where the flute calls it. */
    void sayAtHome(Player p) {
        String[] words = halves(UnicornRules.No.AT_HOME);
        say(p, Said.AT_HOME, words[0], words[1]);
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.6f, 1.2f);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1f);
    }

    /** First the game: in a round over the round's own line, and once until it is gone. Nobody else hears it. */
    void sayPlaying(Player p) {
        String[] words = halves(UnicornRules.No.PLAYING);
        HideShow round = round(p);
        if (round == null) {
            say(p, Said.WAITS, words[0], words[1]);
        } else if (!round.aside(p, line -> over(line, words[0], wardrobe.draws(p)))) {
            return;
        }
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.5f, 0.9f);
    }

    /** The picture of {@link Said#WAITS} over the round's {@code line} with {@code words} behind it; or over them alone. */
    static Component over(String line, String words, boolean draws) {
        int half = words.indexOf(' ');
        return line.isEmpty() ? line(Said.WAITS, words.substring(0, half), words.substring(half + 1), draws)
                : line(Said.WAITS, line, (draws ? " " : "") + "&d" + words, draws);
    }

    private static String[] halves(UnicornRules.No no) {
        return no.words().split("(?<=!) ", 2);
    }

    /** News of the flute itself: it is here, or there is no room for it. */
    static boolean ofTheFlute(Said said) {
        return said == Said.FLUTE || said == Said.BAG_FULL;
    }

    private void speak(Player p, boolean home) {
        Saying s = saying.get(p.getUniqueId());
        if (s == null || s.home == home && (busy(p) || round(p) != null || ofTheFlute(s.said) && !sees(p))) {
            return;
        }
        if (s.home != home || s.left-- <= 0) {
            saying.remove(p.getUniqueId());
            return;
        }
        p.sendActionBar(line(s.said, s.before, s.after, wardrobe.draws(p)));
    }

    /** The picture between the words, taking no room there; without the pack, two plain signs before them. */
    static Component line(Said said, String before, String after, boolean draws) {
        if (!draws) {
            String signs = switch (said) {
                case AT_HOME -> "\u265E \u2302";
                case GO_OUTSIDE -> "\u2302 \u2192 \u2600";
                case FLUTE -> "\u266A \u266B";
                case BAG_FULL -> "\u266A \u2716";
                case GOODBYE -> "\u265E \u2192 \u2728";
                case COMES -> "\u266A \u2192 \u265E";
                case HUNGRY -> "\u265E \u2615";
                case OUCH -> "\u265E \u2764";
                case WAITS -> "\u265E \u231B";
            };
            return Text.of("&e" + signs + " &d" + before + " " + after);
        }
        return Component.empty().append(Text.of("&d" + before + " "))
                .append(Component.text(said.text(), NamedTextColor.WHITE).font(Key.key(ClubModels.NS, FluteArt.FONT))
                        .shadowColor(ShadowColor.none()))
                .append(Text.of("&d" + after));
    }
}
