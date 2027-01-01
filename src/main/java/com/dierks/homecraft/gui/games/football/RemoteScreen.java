package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.sound.Knobs;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.football.tv.Kit;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.ClickHold;
import com.dierks.homecraft.gui.games.GameMenu;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.RemoteArt;
import com.dierks.homecraft.util.Sounds;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The remote's screens (54 slots each), from the thing in the hand in the Parlor. Painted buttons, up to three slots wide and
 * two high ({@link RemoteArt}); without the pack the same slots hold plain things with their names.
 *
 * <pre>
 *  row 0     0-1 Games · 6-7 This TV · 8 on and off
 *  row 5     46 softer · 47 louder · 49 back or close
 * </pre>
 *
 * <p>Nothing tells how a finished game went, nor how one stands that is on, but {@link RemoteBig}, which opens only through a
 * button that says so.
 */
abstract class RemoteScreen extends GameMenu {

    static final int GAMES = 0;
    static final int TV = 6;
    static final int POWER = 8;
    static final int SOFTER = 46;
    static final int LOUDER = 47;
    private static final int STEP = 10;
    /** What is on may change by itself, so the screen is painted again so often, ticks. */
    private static final int AGAIN = 20;

    protected final Remote remote;
    private final boolean draws;

    RemoteScreen(HomeCraftManagement plugin, Game game, Player viewer, Runnable back, Remote remote, String part) {
        super(plugin, null, viewer, back); // of no game: a button that fails closes this screen and not the whole Clubhouse
        this.remote = remote;
        this.draws = Menus.draws(plugin, viewer);
        init(54, screenTitle("Remote", part));
    }

    /** The screen's own buttons. */
    protected abstract void paint();

    @Override
    protected final void build() {
        fill();
        boolean games = this instanceof RemoteGames;
        boolean tv = this instanceof RemoteTv;
        wide(GAMES, 2, 1, fixed(games ? "games_on" : "games", Material.BOOKSHELF, "&a&lGames", "&7What is on now, last week,", "&7and what comes."),
                games ? null : e -> go(new RemoteGames(plugin, game, viewer, remote, 0)));
        wide(TV, 2, 1, fixed(tv ? "tv_on" : "tv", Material.PAINTING, "&9&lThis TV", "&7Stop, back, on, the sound", "&7and Hank."),
                tv ? null : e -> go(new RemoteTv(plugin, game, viewer, remote)));
        boolean on = remote.on();
        String again = on ? "" : remote.again();
        button(POWER, fixed(on ? "power_on" : "power", on ? Material.LIME_DYE : Material.GRAY_DYE, on ? "&aOn" : "&7Off",
                again.isEmpty() ? new String[]{on ? "&eClick: off" : "&eClick: the games"} : new String[]{"&7" + again, "&eClick: on"}), () -> {
            if (!remote.power(viewer, !on)) {
                go(new RemoteGames(plugin, game, viewer, remote, 0)); // nothing to go on with: pick one
            }
        });
        paint();
        set(MenuStyle.EXIT, back != null ? fixed("return", Material.ARROW, "&bBack") : fixed("close", Material.BARRIER, "&cClose"), e -> {
            if (back != null) {
                back.run();
            } else {
                viewer.closeInventory();
            }
        });
    }

    @Override
    public void open(Player player) {
        hold(ClickHold.SETTLE_MS); // the second half of a double click was meant for the screen before
        super.open(player);
        ticker(AGAIN, () -> {
            if (remote.may(viewer)) {
                refresh();
            } else {
                viewer.closeInventory();
            }
        });
    }

    /** Another of the remote's screens. */
    protected void go(RemoteScreen other) {
        click();
        other.open(viewer);
    }

    protected void click() {
        viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.4f, 1.2f);
    }

    // ---- buttons -------------------------------------------------------------------------------------------------------

    /** A button over several slots: its picture hangs in the first, and every one of them is it. */
    protected void wide(int slot, int cols, int rows, ItemStack it, Consumer<InventoryClickEvent> onClick) {
        ItemStack rest = it;
        if (draws) {
            rest = it.clone();
            rest.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(RemoteArt.NONE)));
            rest.unsetData(DataComponentTypes.CUSTOM_MODEL_DATA);
        }
        for (int i = 0; i < cols * rows; i++) {
            press(slot + i / cols * 9 + i % cols, i == 0 ? it : rest, onClick);
        }
    }

    /** A click from somebody who has left the room does nothing. */
    private void press(int slot, ItemStack it, Consumer<InventoryClickEvent> onClick) {
        set(slot, it, onClick == null ? null : e -> {
            if (remote.may(viewer)) {
                onClick.accept(e);
            } else {
                viewer.closeInventory();
            }
        });
    }

    /** A button of one slot; the screen stays and is painted anew. */
    protected void button(int slot, ItemStack it, Runnable onClick) {
        press(slot, it, e -> {
            click();
            hold(ClickHold.SETTLE_MS);
            onClick.run();
            refresh();
        });
    }

    /** A button that may find nothing to do. */
    protected void attempt(int slot, int cols, ItemStack it, java.util.function.BooleanSupplier does) {
        wide(slot, cols, 1, it, e -> {
            if (does.getAsBoolean()) {
                click();
            } else {
                Sounds.refused(viewer);
            }
            refresh();
        });
    }

    /** One of the ready pictures ({@link RemoteArt#fixed}). */
    protected ItemStack fixed(String picture, Material plain, String name, String... lore) {
        return made(RemoteArt.fixed(picture), plain, List.of(), null, name, lore);
    }

    private ItemStack made(String model, Material plain, List<String> words, int[] colours, String name, String... lore) {
        ItemStack it = Menus.icon(plain, name, lore);
        if (draws) {
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
            it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false); // some of the plain things shimmer by themselves
            if (colours != null) {
                List<Color> c = new ArrayList<>(colours.length);
                for (int rgb : colours) {
                    c.add(Color.fromRGB(rgb));
                }
                it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addColors(c).addStrings(words).build());
            }
        }
        return it;
    }

    // ---- teams ---------------------------------------------------------------------------------------------------------

    /** A team's colour on a button; the visitors' is their second one when it looks like the hosts'. */
    protected static int colour(Tile t, Side side) {
        return side == Side.AWAY ? Kit.strip(Kit.home(t.away()), Kit.home(t.home())) : Kit.home(t.home()).shirt();
    }

    protected static Team team(Tile t, Side side) {
        return side == Side.AWAY ? t.away() : t.home();
    }

    protected static String code(Team t) {
        return RemoteArt.team(t.code());
    }

    protected void helmet(int slot, Tile t, Side side, Consumer<InventoryClickEvent> onClick, String... lore) {
        Kit kit = Kit.home(team(t, side));
        int ground = colour(t, side);
        // on its own colour a stripe would not be seen
        int stripe = near(kit.second(), kit.helmet()) ? near(kit.shirt(), kit.helmet()) ? 0xF4F4F4 : kit.shirt() : kit.second();
        ItemStack it = made(side == Side.AWAY ? RemoteArt.HELMET : RemoteArt.HELMET_LEFT, Material.LEATHER_HELMET, List.of(code(team(t, side))),
                RemoteArt.helmet(ground, Kit.ink(ground), kit.helmet(), stripe), "&f&l" + team(t, side).name(), lore);
        it = dyed(it, ground);
        it.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                DataComponentTypes.DYED_COLOR, DataComponentTypes.ATTRIBUTE_MODIFIERS).build()); // a button, no armour
        wide(slot, 3, 2, it, onClick);
    }

    private static boolean near(int a, int b) {
        int far = 0;
        for (int i = 0; i < 24; i += 8) {
            far += Math.abs((a >> i & 255) - (b >> i & 255));
        }
        return far < 90;
    }

    private ItemStack dyed(ItemStack it, int rgb) {
        if (!draws && it.getItemMeta() instanceof LeatherArmorMeta m) {
            m.setColor(Color.fromRGB(rgb));
            it.setItemMeta(m);
        }
        return it;
    }

    /** A game's button, three slots wide; without the pack two helmets in the teams' colours and what it is. */
    protected void game(int slot, Tile t, List<String> words, Material plain, Consumer<InventoryClickEvent> onClick, String... lore) {
        int away = colour(t, Side.AWAY);
        int home = colour(t, Side.HOME);
        String name = "&f&l" + t.title();
        if (draws) {
            wide(slot, 3, 1, made(RemoteArt.GAME, plain, words, RemoteArt.game(away, home, Kit.ink(away), Kit.ink(home)), name, lore), onClick);
            return;
        }
        press(slot, dyed(Menus.icon(Material.LEATHER_HELMET, name, lore), away), onClick);
        press(slot + 1, dyed(Menus.icon(Material.LEATHER_HELMET, name, lore), home), onClick);
        press(slot + 2, Menus.icon(plain, name, lore), onClick);
    }

    /** A big play's button, three slots wide. */
    protected void play(int slot, int ground, List<String> words, Material plain, String name, Consumer<InventoryClickEvent> onClick, String... lore) {
        wide(slot, 3, 1, made(RemoteArt.PLAY, plain, words, RemoteArt.play(ground, Kit.ink(ground)), name, lore), onClick);
    }

    // ---- what several screens have ---------------------------------------------------------------------------------------

    protected void volume(int softer, int louder) {
        Knobs k = remote.knobs();
        String now = k.on() ? "&7Volume " + k.volume() + " of 100" : "&7The sound is off";
        attempt(softer, 1, fixed("softer", Material.BROWN_DYE, "&eSofter", now), () -> {
            remote.turn(is -> is.softer(STEP));
            return k.on() && k.volume() > 0;
        });
        attempt(louder, 1, fixed("louder", Material.YELLOW_DYE, "&eLouder", now), () -> {
            remote.turn(is -> is.volume(is.volume() + STEP));
            return k.volume() < 100;
        });
    }

    protected void pause(int slot) {
        Deck.Status s = remote.deck().status();
        attempt(slot, 1, s.paused() ? fixed("resume", Material.LIME_CONCRETE, "&aGo on") : fixed("pause", Material.YELLOW_CONCRETE, "&ePause",
                s.replay() ? "&7It waits for you." : "&7It waits, and catches up later."), () -> {
            hold(ClickHold.SETTLE_MS);
            return remote.deck().pause(!s.paused());
        });
    }

    /** It comes on: the screen closes, so that one sees it. */
    protected void watch(String game, Deck.Start where, String play) {
        click();
        remote.start(viewer, game, where, play);
        viewer.closeInventory();
    }

    /** The one door to what happened. */
    protected void spoilers(int slot, Tile t, Runnable back) {
        wide(slot, 3, 1, fixed("spoiler", Material.TRIPWIRE_HOOK, "&e&lBig plays &c&lSPOILERS", t.when() == Tile.When.LIVE
                ? "&7What happened so far, newest first." : "&7What happened, newest first.", "&7It tells who scored.", "&eClick: show me"),
                e -> go(new RemoteBig(plugin, game, viewer, back, remote, t)));
    }
}
