package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.games.Game;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * One game: where to begin. Nothing here tells how it stands; the big plays are behind a button that says what it is.
 *
 * <pre>
 *  rows 1-2  9 and 12 the teams · 15 watch live, go on, or play it
 *  row 3     27 from the kickoff · 31-34 a quarter
 *  row 4     36 go on where you stopped (of one that is on) · 42 big plays: spoilers
 * </pre>
 */
public final class RemoteGame extends RemoteScreen {

    static final int BIG = 15;
    static final int KICKOFF = 27;
    static final int QUARTERS = 31;
    static final int STOPPED = 36;
    static final int SPOILERS = 42;

    private final String id;
    private Tile tile;

    public RemoteGame(HomeCraftManagement plugin, Game game, Player viewer, Runnable back, Remote remote, Tile tile) {
        super(plugin, game, viewer, back, remote, "Pick a start");
        this.id = tile.id();
        this.tile = tile;
    }

    @Override
    protected void paint() {
        Tile now = remote.game(id);
        tile = now == null ? tile : now;
        boolean live = tile.when() == Tile.When.LIVE;
        helmet(9, tile, Side.AWAY, null, "&7" + tile.title());
        helmet(12, tile, Side.HOME, null, "&7" + tile.title());
        String stopped = "&7You stopped in the " + quarter(tile.seen().quarter()) + ".";
        boolean on = remote.on() && id.equals(remote.deck().status().game());
        if (tile.when() == Tile.When.OFF) {
            wide(BIG, 3, 2, fixed("is_not", Material.GRAY_CONCRETE, "&7&lNot played", "&7It is put off, or called off."), null);
        } else if (live) {
            wide(BIG, 3, 2, fixed("watch_live", Material.RED_CONCRETE, "&c&lWatch live", "&7As it happens, two plays back."), e -> watch(id, Deck.Start.LIVE, ""));
        } else if (tile.when() == Tile.When.SOON) {
            wide(BIG, 3, 2, fixed("waits", Material.CLOCK, "&b&lWait for it", "&7It starts by itself."), e -> watch(id, Deck.Start.LIVE, ""));
        } else if (on && tile.begun()) {
            wide(BIG, 3, 2, fixed("go_on", Material.YELLOW_CONCRETE, "&6&lGo on", "&7It is on now."), e -> {
                click();
                remote.deck().pause(false);
                viewer.closeInventory();
            });
        } else if (tile.begun()) {
            wide(BIG, 3, 2, fixed("go_on", Material.YELLOW_CONCRETE, "&6&lGo on", stopped), e -> watch(id, Deck.Start.PLAY, tile.seen().play()));
        } else {
            wide(BIG, 3, 2, fixed("play_it", Material.LIME_CONCRETE, "&a&lPlay it", "&7The whole game, from the kickoff."), e -> watch(id, Deck.Start.KICKOFF, ""));
        }
        if (tile.when() == Tile.When.LIVE || tile.when() == Tile.When.REPLAY) {
            wide(KICKOFF, 3, 1, fixed("kickoff", Material.LIME_CONCRETE, "&a&lFrom the kickoff", live ? "&7All of it. It catches up in the breaks." : "&7All of it."),
                    e -> watch(id, Deck.Start.KICKOFF, ""));
            for (int q = 1; q <= 4; q++) {
                int quarter = q;
                boolean there = !live || q <= tile.quarter();
                wide(QUARTERS + q - 1, 1, 1, fixed("q" + q + (there ? "" : "_not"), there ? Material.BLUE_CONCRETE : Material.GRAY_CONCRETE,
                        (there ? "&b" : "&7") + "The " + quarter(q), there ? "&7Its first play." : "&7Not played yet."), !there ? null : e -> {
                    click();
                    remote.quarter(viewer, id, quarter);
                    viewer.closeInventory();
                });
            }
            if (live && tile.begun() && !on) {
                wide(STOPPED, 3, 1, fixed("stopped", Material.YELLOW_CONCRETE, "&6&lGo on where you stopped", stopped),
                        e -> watch(id, Deck.Start.PLAY, tile.seen().play()));
            }
            spoilers(SPOILERS, tile, () -> new RemoteGame(plugin, game, viewer, back, remote, tile).open(viewer));
        }
        volume(SOFTER, LOUDER);
    }

    /** "2nd quarter" */
    static String quarter(int q) {
        return q > 4 ? "overtime" : q <= 1 ? "1st quarter" : q == 2 ? "2nd quarter" : q == 3 ? "3rd quarter" : "4th quarter";
    }
}
