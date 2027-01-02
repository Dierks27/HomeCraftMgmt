package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.sound.Hank;
import com.dierks.homecraft.football.sound.Knobs;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.football.tv.Deck.By;
import com.dierks.homecraft.games.Game;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * What is on, and the buttons for it.
 *
 * <pre>
 *  rows 1-2  the teams, and live, rewound, a replay, or stopped
 *  row 3     27 five minutes back · 28 the last big play · 30 a play back · 31 pause · 32 next play · 33 go live
 *  row 4     36 the sound · 37 softer · 38 louder · 40-42 Hank: as ever, seldom, not at all
 *  row 5     45 the scores he missed · 48 the little field on its table · 49 close · 50 to the stadium, or back to the bar · 51 big plays: spoilers
 * </pre>
 */
public final class RemoteTv extends RemoteScreen {

    /** Left and right of the button that closes the screen ({@link com.dierks.homecraft.gui.MenuStyle#EXIT}). */
    static final int FIELD = 48;
    static final int TRIP = 50;

    public RemoteTv(HomeCraftManagement plugin, Game game, Player viewer, Remote remote) {
        super(plugin, game, viewer, null, remote, "This TV");
    }

    @Override
    protected void paint() {
        Deck deck = remote.deck();
        Deck.Status s = deck.status();
        Tile t = remote.on() ? remote.game(s.game()) : null;
        if (t == null) {
            wide(12, 3, 2, fixed("is_off", Material.BLACK_CONCRETE, remote.on() ? "&eOne moment..." : "&7It is off", "&eClick: the games"),
                    e -> go(new RemoteGames(plugin, game, viewer, remote, 0)));
        } else {
            Consumer<InventoryClickEvent> page = e -> go(new RemoteGame(plugin, game, viewer, () -> new RemoteTv(plugin, game, viewer, remote).open(viewer), remote, t));
            boolean soon = t.when() == Tile.When.SOON && s.quarter() == 0;
            String click = soon ? "&eClick: this game" : "&eClick: kickoff and quarters";
            helmet(9, t, Side.AWAY, page, "&7" + t.title(), click);
            helmet(12, t, Side.HOME, page, "&7" + t.title(), click);
            wide(15, 3, 2, state(s, t), page);
            if (!soon) { // before the kickoff there is nothing to go to
                attempt(27, 1, fixed("five", Material.SPECTRAL_ARROW, "&e5 minutes back", "&7Of the game's clock.",
                                s.replay() ? "&7It goes on from there." : "&7It goes on from there, and catches up in the breaks."),
                        () -> deck.back(By.MINUTES, 5));
                attempt(28, 1, fixed("big", Material.NETHER_STAR, "&eThe last big play", "&7Once more, and on from there.", "&7Again: the one before it."), () -> deck.back(By.BIG, 0));
                attempt(30, 1, fixed("back", Material.ARROW, "&eA play back"), () -> deck.back(By.PLAY, 0));
                pause(31);
                attempt(32, 1, fixed("next", Material.ARROW, "&eNext play", s.live() ? "&7There is none yet: this is live." : "&7At once."), () -> deck.forward(By.PLAY, 0));
                if (s.rewound()) {
                    attempt(33, 3, s.replay() ? fixed("stopped", Material.YELLOW_CONCRETE, "&6&lGo on", "&7Back to where you were.")
                            : fixed("live", Material.RED_CONCRETE, "&c&lGo live", "&7Now it is " + s.behind() + " minutes of the game behind."), deck::goLive);
                }
            }
            int missed = remote.missed();
            if (missed > 0) {
                attempt(45, 3, fixed("missed", Material.PURPLE_CONCRETE, "&d&lWhat you missed", "&7" + missed + (missed == 1 ? " score" : " scores")
                        + " you did not see.", "&eClick: show me"), () -> {
                    viewer.closeInventory();
                    return remote.seeMissed();
                });
            }
            if (!soon) {
                spoilers(51, t, () -> new RemoteTv(plugin, game, viewer, remote).open(viewer));
            }
        }
        Remote.Way way = remote.way(viewer);
        if (way == Remote.Way.BACK || way == Remote.Way.THERE && remote.on()) {
            boolean there = way == Remote.Way.THERE;
            button(TRIP, fixed(there ? "stadium" : "bar", there ? Material.GRASS_BLOCK : Material.OAK_STAIRS, there ? "&a&lGo to the game" : "&6&lBack to the bar",
                    there ? "&7Sit in the stands." : "&7Onto your stool."), () -> {
                viewer.closeInventory();
                remote.travel(viewer);
            });
        }
        if (remote.fieldThere()) {
            boolean field = remote.field();
            button(FIELD, fixed(field ? "field_on" : "field", field ? Material.LIME_CARPET : Material.LIGHT_GRAY_CARPET, field ? "&aThe little field is on" : "&7The little field is off",
                    "&7On its table behind the chairs.", field ? "&eClick: off" : "&eClick: on"), () -> remote.field(!field));
        }
        Knobs k = remote.knobs();
        button(36, k.on() ? fixed("sound_on", Material.BELL, "&aThe sound is on", "&7Volume " + k.volume() + " of 100", "&eClick: silent")
                : fixed("sound_off", Material.GRAY_WOOL, "&7The sound is off", "&eClick: on"), () -> remote.turn(is -> is.sound(!k.on())));
        volume(37, 38);
        boolean less = k.hank() && k.talk() == Hank.Talk.LESS;
        hank(40, "hank", k.hank() && !less, "&eHank talks", "&7About 1 play in 6.", is -> is.talk(Hank.Talk.NORMAL));
        hank(41, "hank_less", less, "&eHank talks seldom", "&7About 1 play in 9.", is -> is.talk(Hank.Talk.LESS));
        hank(42, "hank_off", !k.hank(), "&eHank is quiet", "&7Only the stadium.", is -> is.hank(false));
    }

    private void hank(int slot, String picture, boolean is, String name, String lore, UnaryOperator<Knobs> then) {
        button(slot, fixed(picture + (is ? "_on" : ""), is ? Material.LIME_DYE : Material.LIGHT_GRAY_DYE, name, lore, is ? "&aThat is how it is now." : "&eClick"),
                () -> remote.turn(then));
    }

    private ItemStack state(Deck.Status s, Tile t) {
        String click = t.when() == Tile.When.SOON ? "&eClick: this game" : "&eClick: kickoff and quarters";
        if (s.paused()) {
            return fixed("is_paused", Material.YELLOW_CONCRETE, "&6&lStopped", click);
        }
        if (s.replay()) {
            return remote.over() ? fixed("is_over", Material.WHITE_CONCRETE, "&f&lIt is over", click)
                    : fixed("is_replay", Material.WHITE_CONCRETE, "&f&lA finished game", "&7All of it, and nothing tells how it ends.", click);
        }
        if (s.rewound()) {
            return fixed("is_behind", Material.PURPLE_CONCRETE, "&d&lYou went back", "&7It catches up in the breaks.", click);
        }
        if (remote.over()) {
            return fixed("is_over", Material.WHITE_CONCRETE, "&f&lIt is over", click);
        }
        if (t.when() == Tile.When.OFF) {
            return fixed("is_not", Material.GRAY_CONCRETE, "&7&lNot played", "&7It is put off, or called off.");
        }
        if (!s.live()) { // a play alone, or nothing yet
            return s.quarter() > 0 ? fixed("is_replay", Material.WHITE_CONCRETE, "&f&lOne play, again and again", click)
                    : fixed("is_getting", Material.CLOCK, "&eOne moment...", click);
        }
        return t.when() == Tile.When.SOON ? fixed("is_soon", Material.CLOCK, "&b&lComing up", "&7It starts by itself.", click)
                : fixed("is_live", Material.RED_CONCRETE, "&c&lLive", click);
    }
}
