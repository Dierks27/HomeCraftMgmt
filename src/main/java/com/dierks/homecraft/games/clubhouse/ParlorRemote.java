package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.remote.Guide;
import com.dierks.homecraft.football.remote.Seen;
import com.dierks.homecraft.football.remote.Tile;
import com.dierks.homecraft.football.sound.Knobs;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.football.tv.FootballTv;
import com.dierks.homecraft.football.tv.LiveShow;
import com.dierks.homecraft.games.world.KitItems;
import com.dierks.homecraft.gui.Menus;
import com.dierks.homecraft.gui.games.football.Remote;
import com.dierks.homecraft.gui.games.football.RemoteGames;
import com.dierks.homecraft.gui.games.football.RemoteTv;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.RemoteArt;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * The remote control of the Parlor's big screen. It is a piece of the Clubhouse's kit ({@link KitItems}), so it can't be dropped,
 * put away, doubled or carried home; {@link Clubhouse} hands it out with the rest while {@link #has} says so: in the Parlor, to
 * whoever may use the football, and to nobody else. What its screens ask is answered here; the television itself is only
 * spoken to through {@link Deck}.
 */
final class ParlorRemote implements Remote {

    /** The kit's action. */
    static final String ACTION = "remote";
    static final String NAME = "&b&lRemote";
    /** In the games' own little table: how far each game was watched. */
    static final String SEEN_KEY = ClubhouseRoom.META_PREFIX + "football_seen";
    /** How long a quarter's first play is looked for, ticks. */
    private static final int PATIENCE = 20 * 20;

    private final Clubhouse club;
    private final ParlorFootball football;
    private final FootballTv tv;
    private Seen seen = new Seen();
    /** A quarter to begin with whose first play isn't known yet. */
    private Runnable waiting;
    private int patience;

    ParlorRemote(Clubhouse club, ParlorFootball football, FootballTv tv) {
        this.club = club;
        this.football = football;
        this.tv = tv;
    }

    // ---- the thing in the hand -----------------------------------------------------------------------------------------

    /** Whether he has it in the bar now. */
    boolean has(Player p) {
        ClubhouseRoom r = club.liveRoom();
        return club.settings().remote() && r != null && r.open() && r.videoWall() != null && inside(r, p) && ParlorFootball.may(p);
    }

    private static boolean inside(ClubhouseRoom r, Player p) {
        Location l = p.getLocation();
        return r.inParlorWalls(p.getWorld().getName(), l.getX(), l.getY(), l.getZ());
    }

    /**
     * Its slot: the first one, which only the leader of a party race has something else in; then one of the two that stand free
     * unless a trip begins.
     *
     * @param party the race's button is there
     * @param trip  Go now and Stay here are there
     * @param call  Watch live, or Hide and Seek's bell, is there
     * @return -1 when the whole bar is in use
     */
    static int slot(boolean party, boolean trip, boolean call) {
        return !party ? 0 : !trip ? 5 : !call ? 4 : -1;
    }

    ItemStack item(Player p) {
        ItemStack it = KitItems.item(club, ACTION, Material.REPEATER, NAME, "&7Click anywhere: the games,", "&7and the buttons for the big TV.");
        if (Menus.draws(club.plugin(), p)) {
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(RemoteArt.REMOTE)));
        }
        return it;
    }

    /** A click with it, or on the wall: what is on, else the games. */
    void open(Player p) {
        if (!may(p)) {
            return;
        }
        if (on()) {
            new RemoteTv(club.plugin(), club, p, this).open(p);
        } else {
            new RemoteGames(club.plugin(), club, p, this, 0).open(p);
        }
    }

    /** Is that block a piece of the wall the picture hangs on? */
    static boolean onWall(int[] v, String world, Block b) {
        return v != null && b.getWorld().getName().equals(world) && between(b.getX(), v[0], v[3]) && between(b.getY(), v[1], v[4]) && between(b.getZ(), v[2], v[5]);
    }

    private static boolean between(int at, int a, int b) {
        return at >= Math.min(a, b) && at <= Math.max(a, b);
    }

    // ---- as time goes by -----------------------------------------------------------------------------------------------

    void remember(String text) {
        seen = Seen.parse(text);
    }

    /** Every tick. @param in who is in there */
    void tick(Collection<Player> in) {
        if (waiting != null && patience-- % 10 == 0) {
            waiting.run();
        }
        LiveShow live = tv.live();
        if (in.isEmpty() || live == null || live.tape() == null || live.tape().plays().isEmpty()) {
            return;
        }
        String game = tv.status().game();
        int far = live.furthest();
        if (live.ended() ? seen.end(game) : far >= 0 && live.ready() != null
                && seen.at(game, live.tape().plays().get(far).id(), live.tape().plays().get(far).quarter())) {
            football.keep(SEEN_KEY, seen.text());
        }
    }

    void stop() {
        waiting = null;
    }

    // ---- what the screens ask ------------------------------------------------------------------------------------------

    @Override
    public boolean may(Player p) {
        return p.isOnline() && has(p);
    }

    @Override
    public List<Tile> games() {
        List<List<Game>> lists = new ArrayList<>();
        FootballFeed.Answer<List<Game>> now = tv.games("");
        FootballFeed.Answer<List<Game>> last = tv.lastWeek();
        if (last.value() != null) {
            lists.add(last.value());
        }
        if (now.value() != null) {
            lists.add(now.value());
        }
        return Guide.tiles(lists, seen, now(), club.settings().remoteDays());
    }

    @Override
    public Tile game(String id) {
        for (Tile t : games()) {
            if (t.id().equals(id)) {
                return t;
            }
        }
        Tape t = tv.live() == null || !tv.status().game().equals(id) ? null : tv.live().tape();
        return t == null ? null : new Tile(id, t.away(), t.home(), t.kickoff(), switch (t.state()) {
            case ON -> Tile.When.LIVE;
            case BEFORE -> Tile.When.SOON;
            case OVER -> Tile.When.REPLAY;
            case OFF -> Tile.When.OFF;
        }, Math.clamp(t.quarter(), 1, 4), seen.of(id));
    }

    @Override
    public String noGames() {
        FootballFeed.Answer<List<Game>> now = tv.games("");
        return now.value() != null ? "" : now.mood() == FootballFeed.Mood.WAITING ? "One moment..." : now.words();
    }

    @Override
    public ZoneId zone() {
        return club.games().clock().zone();
    }

    @Override
    public long now() {
        return System.currentTimeMillis();
    }

    @Override
    public Deck deck() {
        return tv;
    }

    @Override
    public void start(Player by, String game, Deck.Start where, String play) {
        waiting = null;
        if (tv.live() != null && tv.live().tape() != null && game.equals(tv.status().game()) && there(where, play)) {
            return;
        }
        tv.start(game, where, play, zone(), says(by));
    }

    /** The game is on already: it only goes there, and nothing of it is read anew. */
    private boolean there(Deck.Start where, String play) {
        return switch (where) {
            case LIVE -> tv.goLive() || !tv.status().replay();
            case KICKOFF -> tv.back(Deck.By.START, 0);
            case PLAY -> tv.from(play);
        };
    }

    /** What the television says to him: over the bar, for the picture tells the rest. */
    private static Consumer<String> says(Player by) {
        return line -> by.sendActionBar(Text.of(line));
    }

    @Override
    public void quarter(Player by, String game, int quarter) {
        patience = PATIENCE;
        says(by).accept("&7Getting the game...");
        waiting = () -> {
            String play = tv.opening(game, quarter);
            if (play == null && patience > 0) {
                return;
            }
            waiting = null;
            if (play == null || play.isEmpty()) {
                says(by).accept(play == null ? "&cThat game can't be reached just now." : "&7That quarter has not begun.");
            } else {
                start(by, game, Deck.Start.PLAY, play);
            }
        };
    }

    @Override
    public boolean on() {
        return tv.on();
    }

    @Override
    public boolean power(Player by) {
        if (tv.on()) {
            football.off();
            return true;
        }
        List<Tile> all = games();
        Tile t = all.stream().filter(g -> g.when() == Tile.When.LIVE).findFirst().orElse(null);
        t = t != null ? t : all.stream().filter(g -> g.id().equals(seen.last()) && g.begun()).findFirst().orElse(null);
        if (t == null) {
            return false;
        }
        boolean goesOn = t.when() == Tile.When.REPLAY;
        start(by, t.id(), goesOn ? Deck.Start.PLAY : Deck.Start.LIVE, goesOn ? t.seen().play() : "");
        return true;
    }

    @Override
    public Knobs knobs() {
        return football.knobs();
    }

    @Override
    public void turn(Knobs to) {
        football.turn(to);
    }
}
