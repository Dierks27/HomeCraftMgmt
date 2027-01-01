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

/**
 * What is on, and the buttons for it.
 *
 * <pre>
 *  rows 1-2  the teams, and live, rewound, a replay, or stopped
 *  row 3     27 five minutes back · 28 the last big play · 30 a play back · 31 pause · 32 next play · 33 go live
 *  row 4     36 the sound · 37 softer · 38 louder · 40-42 Hank: as ever, seldom, not at all
 *  row 5     45 the scores he missed · 51 big plays: spoilers
 * </pre>
 */
public final class RemoteTv extends RemoteScreen {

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
            helmet(9, t, Side.AWAY, page, "&7" + t.title(), "&eClick: kickoff and quarters");
            helmet(12, t, Side.HOME, page, "&7" + t.title(), "&eClick: kickoff and quarters");
            wide(15, 3, 2, state(s, t), page);
            attempt(27, 1, fixed("five", Material.SPECTRAL_ARROW, "&e5 minutes back", "&7Of the game's clock. It goes on from", "&7there, and catches up in the breaks."),
                    () -> deck.back(By.MINUTES, 5));
            attempt(28, 1, fixed("big", Material.NETHER_STAR, "&eThe last big play", "&7Once more, and on from there.", "&7Again: the one before it."), () -> deck.back(By.BIG, 0));
            attempt(30, 1, fixed("back", Material.ARROW, "&eA play back"), () -> deck.back(By.PLAY, 0));
            pause(31);
            attempt(32, 1, fixed("next", Material.ARROW, "&eNext play", s.live() ? "&7There is none yet: this is live." : "&7At once."), () -> deck.forward(By.PLAY, 0));
            if (s.rewound()) {
                attempt(33, 3, s.replay() ? fixed("stopped", Material.YELLOW_CONCRETE, "&6&lGo on", "&7Back to where you were.")
                        : fixed("live", Material.RED_CONCRETE, "&c&lGo live", "&7Now it is " + s.behind() + " minutes of the game behind."), deck::goLive);
            }
            if (deck.missed() > 0) {
                attempt(45, 3, fixed("missed", Material.PURPLE_CONCRETE, "&d&lWhat you missed", "&7" + deck.missed() + (deck.missed() == 1 ? " score" : " scores")
                        + " while you were away.", "&eClick: see it, then live"), () -> {
                    viewer.closeInventory();
                    return deck.seeMissed();
                });
            }
            spoilers(51, t, () -> new RemoteTv(plugin, game, viewer, remote).open(viewer));
        }
        Knobs k = remote.knobs();
        button(36, k.on() ? fixed("sound_on", Material.BELL, "&aThe sound is on", "&7Volume " + k.volume() + " of 100", "&eClick: silent")
                : fixed("sound_off", Material.GRAY_WOOL, "&7The sound is off", "&eClick: on"), () -> remote.turn(k.sound(!k.on())));
        volume(37, 38);
        boolean less = k.hank() && k.talk() == Hank.Talk.LESS;
        hank(40, "hank", k.hank() && !less, "&eHank talks", "&7About 1 play in 6.", k.talk(Hank.Talk.NORMAL));
        hank(41, "hank_less", less, "&eHank talks seldom", "&7About 1 play in 9.", k.talk(Hank.Talk.LESS));
        hank(42, "hank_off", !k.hank(), "&eHank is quiet", "&7Only the stadium.", k.hank(false));
    }

    private void hank(int slot, String picture, boolean is, String name, String lore, Knobs then) {
        button(slot, fixed(picture + (is ? "_on" : ""), is ? Material.LIME_DYE : Material.LIGHT_GRAY_DYE, name, lore, is ? "&aThat is how it is now." : "&eClick"),
                () -> remote.turn(then));
    }

    private ItemStack state(Deck.Status s, Tile t) {
        String click = "&eClick: kickoff and quarters";
        if (s.paused()) {
            return fixed("is_paused", Material.YELLOW_CONCRETE, "&6&lStopped", click);
        }
        if (s.replay()) {
            return fixed("is_replay", Material.WHITE_CONCRETE, "&f&lThe whole game once more", click);
        }
        if (s.rewound()) {
            return fixed("is_behind", Material.PURPLE_CONCRETE, "&d&lYou went back", "&7It catches up in the breaks.", click);
        }
        return t.when() == Tile.When.SOON ? fixed("is_soon", Material.CLOCK, "&b&lComing up", "&7It starts by itself.", click)
                : fixed("is_live", Material.RED_CONCRETE, "&c&lLive", click);
    }
}
