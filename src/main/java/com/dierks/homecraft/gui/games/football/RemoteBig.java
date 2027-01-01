package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.remote.Guide;
import com.dierks.homecraft.football.remote.Rundown;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.football.tv.Mark;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.pack.RemoteArt;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The big plays of a game, the newest first, each a button in the colours of the team that made it: a click starts the TV
 * right there. It spoils, and only whoever clicked on the word gets here.
 *
 * <pre>
 *  rows 1-4  a play each, three slots wide
 *  row 5     45 and 53 pages
 * </pre>
 */
public final class RemoteBig extends RemoteScreen {

    private final Tile tile;
    private int page;

    public RemoteBig(HomeCraftManagement plugin, Game game, Player viewer, Runnable back, Remote remote, Tile tile) {
        super(plugin, game, viewer, back, remote, "Big plays");
        this.tile = tile;
    }

    @Override
    protected void paint() {
        FootballFeed.Answer<List<Mark>> told = remote.deck().rundown(tile.id());
        List<Mark> all = told.value() == null ? List.of() : new ArrayList<>(told.value()).reversed();
        if (all.isEmpty()) {
            set(31, Menus.icon(Material.CLOCK, told.value() != null ? "&eNo big play so far" : told.words().isEmpty() ? "&eOne moment..." : "&e" + told.words()), null);
        }
        int pages = Guide.pages(all.size());
        page = Math.min(page, pages - 1);
        List<Mark> here = Guide.page(all, page);
        for (int i = 0; i < here.size(); i++) {
            Mark m = here.get(i);
            Side by = Rundown.maker(m);
            List<String> words = new ArrayList<>(List.of(Rundown.kind(m).word(), Rundown.quarter(m)));
            words.addAll(RemoteArt.clock(m.clock()));
            play(Guide.slot(i), colour(tile, by), words, plain(Rundown.kind(m)), "&f" + m.line(), e -> begin(m),
                    "&7" + team(tile, by).full(), "&eClick: watch it, and on from there");
        }
        if (page > 0) {
            button(MenuStyle.PREV, fixed("left", Material.ARROW, "&fNewer ones", "&7Page " + page + " of " + pages), () -> page--);
        }
        if (page < pages - 1) {
            button(MenuStyle.NEXT, fixed("right", Material.ARROW, "&fOlder ones", "&7Page " + (page + 2) + " of " + pages), () -> page++);
        }
        volume(SOFTER, LOUDER);
    }

    private void begin(Mark m) {
        Deck deck = remote.deck();
        if (tile.id().equals(deck.status().game()) && deck.from(m.play())) {
            click();
            viewer.closeInventory();
        } else {
            watch(tile.id(), Deck.Start.PLAY, m.play());
        }
    }

    private static Material plain(RemoteArt.Big kind) {
        return switch (kind) {
            case TOUCHDOWN -> Material.NETHER_STAR;
            case FIELD_GOAL -> Material.YELLOW_BANNER;
            case TURNOVER -> Material.ENDER_PEARL;
            case LONG -> Material.ARROW;
            case STOP, BLOCKED -> Material.SHIELD;
            case SAFETY -> Material.GREEN_BANNER;
        };
    }
}
