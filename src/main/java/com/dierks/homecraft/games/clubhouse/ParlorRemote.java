package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.Play;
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
import com.dierks.homecraft.football.tv.Mark;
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
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.UnaryOperator;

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
    /** So long after he has got it the lists of games are fetched, ticks. */
    private static final int FETCHING = 20 * 15;

    private final Clubhouse club;
    private final ParlorFootball football;
    private final FootballTv tv;
    private Seen seen = new Seen();
    /** A quarter to begin with whose first play isn't known yet. */
    private Runnable waiting;
    private int patience;
    private int fetching;
    /** The games as last told; null before that. */
    private List<Tile> known;
    /** How far the game that was put on last was watched before that, until the scores he missed are counted. */
    private Seen.Stop before = Seen.Stop.NEVER;
    /** The scores he missed, and the first of them when he knows those before it. */
    private int missed;
    private String firstMissed = "";

    ParlorRemote(Clubhouse club, ParlorFootball football, FootballTv tv) {
        this.club = club;
        this.football = football;
        this.tv = tv;
    }

    // ---- the thing in the hand -----------------------------------------------------------------------------------------

    /** Whether he has it in the bar now. */
    boolean has(Player p) {
        ClubhouseRoom r = club.liveRoom();
        return club.settings().remote() && r != null && r.open() && r.videoWall() != null && (inside(r, p) || football.stadium().in(p)) && ParlorFootball.may(p);
    }

    /** Is he within the Parlor's own walls? */
    boolean inParlor(Player p) {
        ClubhouseRoom r = club.liveRoom();
        return r != null && inside(r, p);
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
        fetching = FETCHING; // the games are there before he opens it, and no longer change places then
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
        if (fetching > 0 && fetching-- % 10 == 0 && !games().isEmpty()) {
            fetching = 0;
        }
        LiveShow live = tv.live();
        if (in.isEmpty() || live == null || live.ready() == null || live.tape().plays().isEmpty()) {
            return;
        }
        String game = tv.status().game();
        if (live.ended() ? seen.end(game, live.tape()) : live.index() >= 0 && seen.at(game, live.tape(), live.index(), live.rewound())) {
            football.keep(SEEN_KEY, seen.text());
        }
    }

    /**
     * Scores were played without him.
     *
     * @param told how many the television counts; a game put on anew it counts from the kickoff
     * @return how many he really has not seen
     */
    int offered(int told) {
        if (told <= 0) {
            before = tv.live().tape() == null ? before : Seen.Stop.NEVER;
            return 0;
        }
        missed = told;
        firstMissed = "";
        Tape t = tv.live().tape();
        int from = Seen.furthest(before, t);
        before = Seen.Stop.NEVER;
        if (from >= 0) {
            List<String> after = t.plays().subList(from + 1, Math.max(from, tv.live().index()) + 1).stream().map(Play::id).toList();
            List<String> scores = tv.rundown(tv.status().game()).value().stream().filter(Mark::score).map(Mark::play).filter(after::contains).toList();
            missed = scores.size();
            firstMissed = missed == 0 || missed == told ? "" : scores.getFirst();
        }
        return missed;
    }

    /** May the other screens in there tell how that game stands or ended? Only when it was watched to its end here. */
    boolean tells(String away, String home) {
        return told(known, seen, away, home);
    }

    /**
     * The same two may meet again a week later, and the other screens don't say which of the games they mean: then all of them
     * that have begun must have been watched.
     *
     * @param games null while none is known: then nothing is told
     */
    static boolean told(List<Tile> games, Seen seen, String away, String home) {
        List<Tile> begun = games == null ? List.of() : games.stream().filter(t -> (t.when() == Tile.When.LIVE || t.when() == Tile.When.REPLAY)
                && t.away().is(away) && t.home().is(home)).toList();
        return !begun.isEmpty() && begun.stream().allMatch(t -> seen.of(t.id()).done());
    }

    /** Nobody waits for a quarter any more. */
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
        FootballFeed.Answer<List<Game>> now = tv.games("");
        FootballFeed.Answer<List<Game>> last = tv.lastWeek();
        if (now.value() == null && now.mood() == FootballFeed.Mood.WAITING || last.value() == null && last.mood() == FootballFeed.Mood.WAITING) {
            return List.of(); // half the games would change places when the others come
        }
        List<List<Game>> lists = new ArrayList<>();
        if (last.value() != null) {
            lists.add(last.value());
        }
        if (now.value() != null) {
            lists.add(now.value());
        }
        known = Guide.tiles(lists, seen, now(), club.settings().remoteDays());
        return known;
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
        return now.mood() == FootballFeed.Mood.WAITING || tv.lastWeek().mood() == FootballFeed.Mood.WAITING ? "One moment..." : now.value() != null ? "" : now.words();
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
        football.forget();
        waiting = null; // nor for a quarter of another game
        if (tv.live() != null && tv.live().tape() != null && game.equals(tv.status().game()) && there(where, play)) {
            by.sendActionBar(Component.empty());
            return;
        }
        by.sendActionBar(Text.of(GETTING));
        Seen.Stop was = seen.of(game);
        fresh();
        tv.start(game, where, play, zone(), line -> {
            by.sendActionBar(Component.empty()); // the picture tells the rest
            if (line.startsWith("&c")) {
                by.sendMessage(Text.of(line));
            }
        });
        before = was;
    }

    private static final String GETTING = "&7Getting the game...";

    /** Another game is put on, by whomever. */
    void fresh() {
        before = Seen.Stop.NEVER;
        missed = 0;
        firstMissed = "";
    }

    /** The game is on already: it only goes there, and nothing of it is read anew. */
    private boolean there(Deck.Start where, String play) {
        return switch (where) {
            case LIVE -> tv.goLive() || !tv.status().replay();
            case KICKOFF -> tv.back(Deck.By.START, 0);
            case PLAY -> tv.from(play);
        };
    }

    @Override
    public void quarter(Player by, String game, int quarter) {
        football.forget();
        patience = PATIENCE;
        waiting = () -> {
            if (!may(by)) {
                waiting = null;
                return;
            }
            String play = tv.opening(game, quarter);
            if (play == null && patience > 0) {
                by.sendActionBar(Text.of(GETTING));
                return;
            }
            waiting = null;
            if (play == null || play.isEmpty()) {
                by.sendActionBar(Component.empty());
                by.sendMessage(Text.of(play == null ? "&cThat game can't be reached just now." : "&7That quarter has not begun."));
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
    public boolean over() {
        return tv.live() != null && tv.live().ended();
    }

    @Override
    public boolean power(Player by, boolean on) {
        if (!on) {
            football.off();
            return true;
        }
        Tile t = tv.on() ? null : next(games(), seen.last());
        if (t != null) {
            start(by, t.id(), goesOn(t) ? Deck.Start.PLAY : Deck.Start.LIVE, goesOn(t) ? t.seen().play() : "");
        }
        return t != null || tv.on(); // somebody else was quicker
    }

    @Override
    public String again() {
        Tile t = next(games(), seen.last());
        return t == null ? "" : t.title() + (goesOn(t) ? ", on from where you stopped" : ", live as it is now");
    }

    /** What comes on again: what was on last, unless it was watched to its end; else what is on now; null for neither. */
    static Tile next(List<Tile> all, String last) {
        return all.stream().filter(t -> t.id().equals(last) && (t.when() == Tile.When.LIVE || t.when() == Tile.When.REPLAY && t.begun())).findFirst()
                .orElseGet(() -> all.stream().filter(t -> t.when() == Tile.When.LIVE).findFirst().orElse(null));
    }

    /** From where he stopped, and not as it is now? A game that is on only when he was behind in it by choice. */
    static boolean goesOn(Tile t) {
        return t.begun() && (t.when() == Tile.When.REPLAY || t.seen().behind());
    }

    @Override
    public int missed() {
        return Math.min(missed, tv.missed());
    }

    @Override
    public boolean seeMissed() {
        boolean seen = missed > 0 && (firstMissed.isEmpty() ? tv.seeMissed() : tv.from(firstMissed));
        missed = seen ? 0 : missed; // he sees them now: the button has done its work
        return seen;
    }

    @Override
    public Way way(Player p) {
        Stadium s = football.stadium();
        return s.in(p) ? Way.BACK : s.ready() && inParlor(p) ? Way.THERE : Way.NONE;
    }

    @Override
    public void travel(Player p) {
        switch (way(p)) {
            case THERE -> football.stadium().go(p);
            case BACK -> football.stadium().back(p);
            case NONE -> {
            }
        }
    }

    @Override
    public boolean fieldThere() {
        return football.mini().there();
    }

    @Override
    public boolean field() {
        return football.mini().on();
    }

    @Override
    public void field(boolean on) {
        football.mini().on(on);
    }

    @Override
    public Knobs knobs() {
        return football.knobs();
    }

    @Override
    public void turn(UnaryOperator<Knobs> how) {
        football.turn(how.apply(football.knobs()));
    }
}
