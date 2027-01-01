package com.dierks.homecraft.gui.games.football;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.football.remote.Guide;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.gui.MenuStyle;
import com.dierks.homecraft.pack.RemoteArt;
import com.dierks.homecraft.pack.RemoteArt.End;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The games as buttons: on now, then last week's, then those to come ({@link Guide}), twelve to a page.
 *
 * <pre>
 *  rows 1-4  a game each, three slots wide
 *  row 5     45 and 53 pages · 51 pause
 * </pre>
 */
public final class RemoteGames extends RemoteScreen {

    private static final int PAUSE = 51;
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("EEEE, MMM d, h:mm a", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE", Locale.US);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm", Locale.US);

    private int page;

    public RemoteGames(HomeCraftManagement plugin, Game game, Player viewer, Remote remote, int page) {
        super(plugin, game, viewer, null, remote, "Games");
        this.page = page;
    }

    @Override
    protected void paint() {
        List<Tile> all = remote.games();
        int pages = Guide.pages(all.size());
        page = Math.min(page, pages - 1);
        List<Tile> here = Guide.page(all, page);
        for (int i = 0; i < here.size(); i++) {
            Tile t = here.get(i);
            List<String> lore = new ArrayList<>();
            if (t.kickoff() > 0) {
                lore.add("&7" + LONG.format(at(t)));
            }
            lore.addAll(says(t));
            game(Guide.slot(i), t, words(t), plain(t), e -> {
                if (t.when() == Tile.When.OFF) {
                    return;
                }
                if (t.when() == Tile.When.LIVE || t.begun() || e.isRightClick()) {
                    go(new RemoteGame(plugin, game, viewer, () -> new RemoteGames(plugin, game, viewer, remote, page).open(viewer), remote, t));
                } else {
                    watch(t.id(), t.when() == Tile.When.REPLAY ? Deck.Start.KICKOFF : Deck.Start.LIVE, "");
                }
            }, lore.toArray(String[]::new));
        }
        if (here.isEmpty()) {
            String why = remote.noGames();
            set(31, com.dierks.homecraft.gui.Menus.icon(Material.CLOCK, "&e" + (why.isEmpty() ? "No games this week" : why)), null);
        }
        if (page > 0) {
            button(MenuStyle.PREV, fixed("left", Material.ARROW, "&fMore games", "&7Page " + page + " of " + pages), () -> page--);
        }
        if (page < pages - 1) {
            button(MenuStyle.NEXT, fixed("right", Material.ARROW, "&fMore games", "&7Page " + (page + 2) + " of " + pages), () -> page++);
        }
        volume(SOFTER, LOUDER);
        if (remote.on()) {
            pause(PAUSE);
        }
    }

    private ZonedDateTime at(Tile t) {
        return Instant.ofEpochMilli(t.kickoff()).atZone(remote.zone());
    }

    /** What a click does, and how far it was watched: in quarters, for more would tell. */
    private static List<String> says(Tile t) {
        String stopped = "&eYou stopped in the " + RemoteGame.quarter(t.seen().quarter()) + ".";
        return switch (t.when()) {
            case LIVE -> List.of("&c&lOn now", "&eClick: how you want to watch it");
            case SOON -> List.of("&eClick: wait for it, it starts by itself");
            case OFF -> List.of("&7It is not played.");
            case REPLAY -> t.begun() ? List.of("&7The whole game, about 45 minutes", stopped, "&eClick: go on, or from the kickoff")
                    : List.of("&7The whole game, about 45 minutes", t.seen().done() ? "&aWatched." : "&7Not watched yet.", "&eClick: play it",
                    "&eRight click: quarters and big plays");
        };
    }

    private List<String> words(Tile t) {
        List<String> out = new ArrayList<>(List.of(code(t.away()), code(t.home()), end(t).word()));
        boolean now = t.when() == Tile.When.LIVE;
        // the time of one that comes within a day, for the others the day
        boolean time = t.when() == Tile.When.SOON && t.kickoff() > 0 && t.kickoff() < remote.now() + 20 * 3_600_000L;
        out.add(now || time || t.kickoff() <= 0 ? "" : DAY.format(at(t)).toUpperCase(Locale.ROOT));
        out.addAll(time ? RemoteArt.clock(TIME.format(at(t))) : List.of("", "", "", ""));
        out.add(t.id().equals(remote.deck().status().game()) ? RemoteArt.FRAMED : "");
        return out;
    }

    static End end(Tile t) {
        return switch (t.when()) {
            case LIVE -> End.LIVE;
            case SOON -> End.SOON;
            case OFF -> End.OFF;
            case REPLAY -> t.seen().done() ? End.SEEN : !t.begun() ? End.REPLAY
                    : End.valueOf("HALF" + Math.clamp(t.seen().quarter(), 1, 4));
        };
    }

    private static Material plain(Tile t) {
        return switch (t.when()) {
            case LIVE -> Material.RED_CONCRETE;
            case SOON -> Material.CLOCK;
            case OFF -> Material.GRAY_DYE;
            case REPLAY -> t.seen().done() ? Material.LIME_DYE : t.begun() ? Material.YELLOW_DYE : Material.WHITE_DYE;
        };
    }
}
