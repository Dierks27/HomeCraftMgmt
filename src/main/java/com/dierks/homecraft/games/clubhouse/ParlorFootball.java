package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.football.Play;
import com.dierks.homecraft.football.feed.FootballFeed;
import com.dierks.homecraft.football.feed.Game;
import com.dierks.homecraft.football.feed.Moment;
import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.feed.Team;
import com.dierks.homecraft.football.show.Choreographer;
import com.dierks.homecraft.football.sound.Clips;
import com.dierks.homecraft.football.sound.Hank;
import com.dierks.homecraft.football.sound.Knobs;
import com.dierks.homecraft.football.sound.Speaker;
import com.dierks.homecraft.football.tv.Deck;
import com.dierks.homecraft.football.tv.FootballTv;
import com.dierks.homecraft.football.tv.LiveShow;
import com.dierks.homecraft.football.tv.Mark;
import com.dierks.homecraft.football.tv.Screen;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.football.tv.TvStage;
import com.dierks.homecraft.games.chance.sportsbook.ScoreScreens;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Real football games on the Parlor's big screen ({@link FootballTv}), and the owner's command for it, {@code /hcm games
 * clubhouse football ...}. It is part of the Parlor, so nothing tells of it outside: who has not got its permission or may
 * not go in there gets the answer any unknown word gets, the screen and its sound are only ever sent to players who are in
 * there, and with nobody in there it is taken down.
 */
final class ParlorFootball {

    static final String WORD = "football";
    static final String PERMISSION = "hcm.football";
    static final List<String> VERBS = List.of("list", "watch", "back", "forward", "big", "live", "missed", "pause", "resume", "faster", "slower", "show", "plays", "next", "previous", "sky", "sound", "hank", "table", "stadium", "stop");
    static final List<String> AWAY = List.of("go", "back", "seat", "rebuild", "status");
    static final List<String> HOW_FAR = List.of("5", "10", "15", "play", "quarter", "score", "big", "start");
    static final List<String> SKIES = List.of("auto", "day", "sunset", "night", "rain", "snow");
    /** In the games' own little table: the game that is on by itself, to take it up again after a restart. */
    static final String LIVE_KEY = ClubhouseRoom.META_PREFIX + "football_live";
    static final List<String> SOUNDS = List.of("on", "off", "test", "100", "70", "40");
    static final List<String> TALKS = List.of("on", "off", "more", "less", "normal");
    /** In the games' own little table: how the television is set, and what Hank remembers. */
    static final String SOUND_KEY = ClubhouseRoom.META_PREFIX + "football_sound";
    static final String EVENING_KEY = ClubhouseRoom.META_PREFIX + "football_evening";
    /** How many plays {@code plays} tells at a time. */
    private static final int PAGE = 12;
    private static final int BIG_ONES = 10;
    private static final String SAY = "/hcm games clubhouse football ";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US);

    static final List<String> USAGE = List.of(
            "&6Football on the big screen &7(only you and whoever is in the Parlor)",
            "&e/hcm games clubhouse football watch [team|number] &7- a game by itself, from before its kickoff to the end; without a"
                    + " word the one that is on now, or the next one. A finished one is played from its kickoff, and only that one"
                    + " knows &efaster&7, &eslower&7 and &enext",
            "&e/hcm games clubhouse football back [5|10|15|play|quarter|score|big|start] &7- rewind: so many minutes of the game's clock"
                    + " (no word: 5), or to the play, quarter, score or big play before; it goes on from there by itself",
            "&e/hcm games clubhouse football forward [the same words] &7- the other way, as far as they have played",
            "&e/hcm games clubhouse football big &7- the big plays so far; click one to go there",
            "&e/hcm games clubhouse football live &7- back to now. &emissed &7- the scores you were not there for, then live",
            "&e/hcm games clubhouse football pause|resume &7- a game that is on is behind afterwards, and catches up by itself",            "&e/hcm games clubhouse football list [yyyymmdd] &7- this week's games, or a day's; click one to watch it",
            "&e/hcm games clubhouse football show <game> q3 7:51 &7- the play at that quarter and clock, again and again. A game is"
                    + " its number on the list, a team of this week, or ESPN's id",
            "&e/hcm games clubhouse football show <game> [play|word] &7- a play by its number, or the first one with that word, like"
                    + " touchdown, punt or timeout",
            "&e/hcm games clubhouse football plays [from] &7- the plays of that game",
            "&e/hcm games clubhouse football next|previous|stop",
            "&e/hcm games clubhouse football sky auto|day|sunset|night|rain|snow &7- auto: as late as it was when they played",
            "&e/hcm games clubhouse football sound on|off|0-100|test &7- the stadium and the announcer; everybody has his own sliders too:"
                    + " Jukebox for the stadium, Voice for Hank",
            "&e/hcm games clubhouse football hank on|off|more|less|normal &7- how much Hank \"Whistle\" Dugan talks",
            "&e/hcm games clubhouse football stadium go|back|seat|status|rebuild &7- the full-size stadium; the ball on the bar takes one there,"
                    + " the stool in the hand back",
            "&e/hcm games clubhouse football table [on|off|here|clear] &7- the little field: on or off, or on the floor before you",
            "&8" + Choreographer.HONEST);

    private final Clubhouse club;
    private final FootballTv tv;
    private final Speaker speaker;
    private final ParlorRemote remote;
    /** The same game full size, for whoever goes there from the bar. */
    private final Stadium stadium;
    /** The little field on its table. */
    private final MiniField mini;
    /** Where its knobs are kept; null until they were read. */
    private ClubhouseRoom keeps;
    /** The games last listed, so that "show 3" works. */
    private List<Game> listed = List.of();
    /** Somebody waits for a list that was still on its way: until when it is looked for, in ticks. */
    private Runnable waiting;
    private int patience;
    /** What is written in {@link #LIVE_KEY}; null: not looked up since the room is open. */
    private String kept;

    ParlorFootball(Clubhouse club) {
        this.club = club;
        this.speaker = new Speaker(System::currentTimeMillis, this::hasPack, Clips.all(), evening -> keep(EVENING_KEY, evening));
        this.tv = new FootballTv(task -> {
            try {
                Bukkit.getScheduler().runTaskAsynchronously(club.plugin(), task);
            } catch (IllegalPluginAccessException e) {
                throw new RejectedExecutionException(e); // the server is going down
            }
        }, club.log(), club.plugin().getDataFolder().toPath().resolve(WORD), speaker);
        this.remote = new ParlorRemote(club, this, tv);
        this.mini = new MiniField(club, this::hasPack);
        tv.beside(mini);
        this.stadium = new Stadium(club, this, tv);
        tv.beside(stadium);
        speaker.out(stadium::inside);
    }

    Stadium stadium() {
        return stadium;
    }

    /** Who is in the Parlor now and may use the football. */
    List<Player> allowed(World w) {
        return w.getPlayers().stream().filter(p -> remote.inParlor(p) && may(p)).toList();
    }

    /** The same in the hand. */
    ParlorRemote remote() {
        return remote;
    }

    MiniField mini() {
        return mini;
    }

    Knobs knobs() {
        return speaker.knobs();
    }

    /** Who can't have our sounds is not sent any; when nobody can be asked he is. */
    private boolean hasPack(Player p) {
        PackModels pack = club.plugin().packModels();
        return pack == null || !pack.active() || pack.drawsFor(p);
    }

    private void remember(ClubhouseRoom room) {
        if (keeps != null || room == null) {
            return;
        }
        keeps = room;
        try {
            speaker.remember(room.meta(SOUND_KEY), room.meta(EVENING_KEY));
            remote.remember(room.meta(ParlorRemote.SEEN_KEY));
        } catch (Exception e) {
            club.log().log(Level.WARNING, "Football: could not read how the television was set", e);
        }
    }

    void keep(String key, String value) {
        if (keeps == null) {
            return;
        }
        try {
            keeps.meta(key, value);
        } catch (Exception e) {
            club.log().log(Level.WARNING, "Football: could not save " + key, e);
        }
    }

    /** The owner's own: its permission, and (a player) allowed into the Parlor. */
    static boolean may(CommandSender who) {
        return who.hasPermission(PERMISSION) && (!(who instanceof Player p) || ParlorGuard.may(p));
    }

    // ---- the screen --------------------------------------------------------------------------------------------------

    /** Every tick, whether the room is open or not. Whatever goes wrong with the football: the Clubhouse stays open. */
    void tick(ClubhouseRoom room) {
        try {
            turnOn(room);
        } catch (RuntimeException | LinkageError e) {
            trips(e);
        }
    }

    /** It is told of in the log and the screen goes off; the game that was on is taken up again, but not over and over. */
    private void trips(Throwable e) {
        club.log().log(Level.SEVERE, "Football: something went wrong, the screen was switched off", e);
        long now = System.currentTimeMillis();
        boolean again = now - tripped > AGAIN;
        tripped = now;
        try {
            stop();
        } catch (RuntimeException | LinkageError worse) {
            club.log().log(Level.SEVERE, "Football: and it could not even be switched off", worse);
        }
        kept = again ? null : "?";
    }

    /** A screen that went off by a fault comes back by itself, when the last time is so long ago; milliseconds. */
    private static final long AGAIN = 10 * 60_000;
    private long tripped;

    private void turnOn(ClubhouseRoom room) {
        if (waiting != null && patience-- % 10 == 0) {
            waiting.run();
        }
        remember(room);
        World w = room == null || !room.open() || room.videoWall() == null ? null : Bukkit.getWorld(room.world());
        List<Player> there = new ArrayList<>();
        if (w != null) {
            for (Player p : w.getPlayers()) {
                Location l = p.getLocation();
                if (room.inParlorWalls(w.getName(), l.getX(), l.getY(), l.getZ()) && ParlorGuard.may(p)) {
                    there.add(p);
                }
            }
        }
        List<Player> in = tv.on() || speaker.testing() ? new ArrayList<>(there) : new ArrayList<>();
        if (w != null) {
            keep(room);
        }
        stadium.tick(room);
        mini.look(w == null ? null : room, there);
        tv.tick(in, new FootballTv.Stages() {
            @Override
            public Screen make() {
                return stage(w, room.videoWall());
            }

            @Override
            public TvStage.Wall wall() {
                return w == null ? null : ParlorFootball.wall(w, room.videoWall());
            }
        });
        in.addAll(stadium.watching()); // and who sits in the stands
        remote.tick(in);
        if (!in.isEmpty() && tv.live() != null) {
            missed(remote.offered(tv.live().offer()), in);
        }
        if (!tv.on()) { // nothing is on but the test
            speaker.hear(in, w == null ? null : wall(w, room.videoWall()));
        }
    }

    /** The game that is on is written down, and after a restart it is taken up again. */
    private void keep(ClubhouseRoom room) {
        try {
            if (kept == null) {
                String was = room.meta(LIVE_KEY);
                kept = was == null ? "" : was;
                String[] words = kept.split(" ", 2);
                if (!tv.on() && words[0].matches("\\d{1,15}")) {
                    tv.watch(words[0], club.games().clock().zone(), true, words.length > 1 ? words[1] : "", s -> {
                    });
                }
            }
            LiveShow live = tv.live();
            String now = live == null || live.over() ? "" : (tv.status().game() + " " + live.kept()).trim();
            if (!now.equals(kept) && (live == null || live.tape() != null)) {
                kept = now;
                room.meta(LIVE_KEY, now);
            }
        } catch (Exception e) {
            kept = kept == null ? "" : kept;
            club.log().log(java.util.logging.Level.WARNING, "Football: could not keep which game is on", e);
        }
    }

    private void watch(String id, Consumer<String> say) {
        say.accept("&7Getting the game...");
        remote.fresh();
        tv.watch(id, club.games().clock().zone(), false, "", say);
    }

    private TvStage stage(World w, int[] v) {
        if (!w.isChunkLoaded(v[0] >> 4, v[2] >> 4) || !w.isChunkLoaded(v[3] >> 4, v[5] >> 4)) {
            return null;
        }
        return new TvStage(club.plugin(), e -> WorldEntities.tag(e, club, null), this::hasPack, wall(w, v));
    }

    /** The wall's face looks west into the room ({@link ClubhousePlanner#videoWall}). */
    static TvStage.Wall wall(World w, int[] v) {
        return new TvStage.Wall(w, v[0], (v[1] + v[4] + 1) / 2.0, (v[2] + v[5] + 1) / 2.0, 90f, v[5] - v[2] + 1, v[4] - v[1] + 1);
    }

    /**
     * The other screens' scores without the one of the game that is on up there: a finished one's end would stand right under
     * its own first quarter. With the remote, whose buttons tell nothing, without every game that was not watched to its end.
     */
    List<ScoreScreens.Item> others(List<ScoreScreens.Item> scores) {
        List<ScoreScreens.Item> all = tv.on() ? without(scores, tv::shows) : scores;
        return club.settings().remote() ? without(all, (away, home) -> !remote.tells(away, home)) : all;
    }

    static List<ScoreScreens.Item> without(List<ScoreScreens.Item> scores, BiPredicate<String, String> shown) {
        return scores.stream().filter(s -> !(s.league().contains("NFL") && shown.test(s.away(), s.home()))).toList();
    }

    /** Somebody presses a button: nobody waits for what was typed before. */
    void forget() {
        waiting = null;
    }

    /** Somebody has switched it off: it does not come back by itself after a restart. */
    void off() {
        stop();
        kept = "?"; // whatever is written there: nothing any more
    }

    void stop() {
        waiting = null;
        remote.stop();
        kept = null;
        tv.stop();
        mini.stop();
        speaker.cut();
        speaker.hear(List.of(), null);
    }

    void close() {
        stop();
        stadium.close();
        tv.close();
    }

    // ---- the command -------------------------------------------------------------------------------------------------

    /** {@code args} from the word football on. */
    void command(CommandSender who, String[] args, ClubhouseRoom room) {
        try {
            does(who, args, room);
        } catch (RuntimeException | LinkageError e) {
            trips(e);
            who.sendMessage(Text.of("&cThat went wrong (the server's log says how). &7Try it once more."));
        }
    }

    private void does(CommandSender who, String[] args, ClubhouseRoom room) {
        Consumer<String> say = line -> who.sendMessage(Text.of(line));
        String verb = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        String a = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
        waiting = null;
        if (verb.equals("watch") || verb.equals("show")) {
            remote.stop(); // nor for a quarter somebody clicked on
        }
        switch (verb) {
            case "list" -> {
                if (!a.matches("|\\d{8}")) {
                    say.accept("&cA day is written like 20261227.");
                    return;
                }
                patience = 20 * 20;
                say.accept("&7Looking for the games...");
                waiting = () -> list(a, who, say);
            }
            case "watch" -> {
                if (room == null || room.videoWall() == null) {
                    say.accept("&cThere is no big screen: that needs the Parlor HCM builds.");
                    return;
                }
                String id = game(a);
                if (id != null) {
                    watch(id, say);
                } else if (a.isEmpty() || a.matches("[a-z].*|49ers")) {
                    patience = 20 * 20;
                    waiting = () -> byTeam(a, g -> watch(g.id(), say), true, say);
                } else {
                    say.accept("&cWhich game? &7Its number from &efootball list&7, a team, or nothing for the one that is on.");
                }
            }
            case "back", "forward" -> wind(verb.equals("back"), a, who, say);
            case "big" -> {
                if (a.isEmpty()) {
                    big(who, say);
                } else if (tv.from(a)) {
                    went(who);
                } else {
                    say.accept("&7That play is not there any more.");
                }
            }
            case "live" -> say.accept(tv.goLive() ? tv.live().replay() ? "&aBack to where you were." : "&aLive again." : tv.live() == null ? NOTHING : "&7It goes on as it is.");
            case "missed" -> {
                if (remote.seeMissed()) {
                    went(who);
                } else {
                    say.accept(tv.live() == null ? NOTHING : "&7You have missed no score.");
                }
            }
            case "pause", "resume" -> {
                tv.pause(verb.equals("pause"));
                say.accept(tv.live() == null ? NOTHING : tv.live().paused() ? "&aIt stands still. &e" + SAY + "resume" : "&aIt goes on.");
            }
            case "faster", "slower" -> {
                LiveShow live = tv.live();
                if (live == null || !live.replay()) {
                    say.accept(live == null ? NOTHING : "&7Only a finished game can do that.");
                } else {
                    say.accept("&a" + (int) live.pace(verb.equals("faster")) + " times as fast.");
                }
            }
            case "show" -> {
                if (room == null || room.videoWall() == null) {
                    say.accept("&cThere is no big screen: that needs the Parlor HCM builds.");
                    return;
                }
                String rest = args.length > 3 ? String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length)) : "";
                if (a.matches("[a-z].*")) { // a team: which game is it this week?
                    patience = 20 * 20;
                    waiting = () -> byTeam(a, g -> show(g.id(), rest, say), false, say);
                    return;
                }
                String id = game(a);
                if (id == null) {
                    say.accept("&cWhich game? &7Its number from &efootball list&7, a team, or the game's id.");
                    return;
                }
                show(id, rest, say);
            }
            case "sky" -> {
                if (!SKIES.contains(a)) {
                    say.accept("&cWhich sky? &7" + String.join(", ", SKIES));
                    return;
                }
                tv.sky(a.equals("auto") ? null : Sky.valueOf(a.toUpperCase(Locale.ROOT)));
                say.accept("&aThe sky over the stadium: " + a + ".");
            }
            case "sound" -> sound(a, say, room);
            case "hank" -> hank(a, say, room);
            case "table" -> say.accept(mini.command(a, who, room));
            case "next", "previous" -> {
                if (!tv.step(verb.equals("next") ? 1 : -1, say)) {
                    say.accept("&7Nothing is on. &e/hcm games clubhouse football show <game>");
                }
            }
            case "stadium" -> stadium(a, who, say);
            case "plays" -> plays(a, say);
            case "stop" -> {
                boolean was = tv.on();
                off();
                say.accept(was ? "&aThe big screen is off." : "&7It is off already.");
            }
            default -> USAGE.forEach(say);
        }
    }

    private void stadium(String a, CommandSender who, Consumer<String> say) {
        switch (a) {
            case "go", "back", "seat" -> {
                if (!(who instanceof Player p)) {
                    say.accept("&cOnly a player can go there.");
                } else if (a.equals("back")) {
                    stadium.back(p);
                } else if (a.equals("seat") && stadium.in(p)) {
                    stadium.another(p);
                } else if (!stadium.ready() || !remote.inParlor(p)) {
                    say.accept(stadium.ready() ? "&7It is a way from the Parlor's bar: go there first." : "&7" + stadium.statusLine());
                } else {
                    stadium.go(p);
                }
            }
            case "rebuild" -> {
                if (club.stadiumRoom() != null) {
                    club.stadiumRoom().again();
                }
                say.accept("&aIts box is checked and built again, whatever is in it. &7" + stadium.statusLine());
            }
            case "", "status" -> say.accept("&7" + stadium.statusLine());
            default -> say.accept("&cWhat about it? &7" + String.join(", ", AWAY));
        }
    }

    private static final String NOTHING = "&7Nothing is on. &e" + SAY + "watch";

    private void wind(boolean back, String a, CommandSender who, Consumer<String> say) {
        if (tv.live() == null) {
            say.accept(NOTHING);
            return;
        }
        boolean minutes = a.isEmpty() || a.matches("\\d{1,2}") && Integer.parseInt(a) > 0;
        if (!minutes && !HOW_FAR.contains(a)) {
            say.accept("&cHow far? &7" + String.join(", ", HOW_FAR));
            return;
        }
        Deck.By by = minutes ? Deck.By.MINUTES : Deck.By.valueOf(a.toUpperCase(Locale.ROOT));
        int n = a.isEmpty() || !minutes ? 5 : Integer.parseInt(a);
        boolean went = back ? tv.back(by, n) : tv.forward(by, n);
        if (back && a.isEmpty()) {
            big(who, say); // first, or its lines push the way back to live out of sight
        }
        if (went) {
            went(who);
        } else {
            say.accept(back ? "&7There is nothing before it." : "&7That is as far as they have played.");
        }
    }

    /** Where it is now, and the way back. */
    private void went(CommandSender who) {
        String at = tv.live().heading();
        who.sendMessage(Text.of(at.isEmpty() ? "&aLive again." : "&aOn from " + at + ". ").append(at.isEmpty() ? Component.empty()
                : click(tv.live().replay() ? "&e[back to where you were]" : "&e[go on live]", "live")));
    }

    private static Component click(String words, String verb) {
        return Text.of(words).hoverEvent(HoverEvent.showText(Text.of("&eClick"))).clickEvent(ClickEvent.runCommand(SAY + verb));
    }

    /** The big plays so far, the newest first, each to be clicked. */
    private void big(CommandSender who, Consumer<String> say) {
        List<Mark> all = tv.big();
        if (all.isEmpty()) {
            say.accept(tv.live() == null ? NOTHING : "&7No big play so far.");
            return;
        }
        say.accept("&6Big plays so far &7(click one to go there)");
        for (Mark m : all.subList(0, Math.min(BIG_ONES, all.size()))) {
            who.sendMessage(click("&e" + m.when() + " &f" + m.words(), "big " + m.play()));
        }
    }

    /** Somebody was away, and is told how much he has missed, but not who scored. */
    private void missed(int scores, List<Player> in) {
        for (Player p : in) {
            if (scores > 0 && may(p)) {
                p.sendMessage(Text.of("&7You missed &f" + scores + (scores == 1 ? " score" : " scores") + "&7. ")
                        .append(click("&e[watch " + (scores == 1 ? "it" : "them") + "]", "missed")).append(Text.of(" ")).append(click("&e[go on live]", "live")));
            }
        }
    }

    private void sound(String a, Consumer<String> say, ClubhouseRoom room) {
        remember(room);
        Knobs k = speaker.knobs();
        switch (a) {
            case "" -> {
            }
            case "on", "off" -> turn(k.sound(a.equals("on")));
            case "test" -> {
                if (!k.on()) {
                    say.accept("&cThe sound is off. &e/hcm games clubhouse football sound on");
                    return;
                }
                if (k.volume() == 0) {
                    say.accept("&cThe volume is 0. &e/hcm games clubhouse football sound " + Knobs.AS_NEW.volume());
                    return;
                }
                String words = speaker.test();
                say.accept("&aWhoever is in the Parlor hears the crowd now, and in three seconds a roar" + (words.isEmpty() ? "." : ": &fHank: \"" + words + "\""));
                return;
            }
            default -> {
                if (!a.matches("\\d{1,3}") || Integer.parseInt(a) > 100) {
                    say.accept("&cOn, off, test or a volume from 0 to 100.");
                    return;
                }
                turn(k.volume(Integer.parseInt(a)));
            }
        }
        say.accept("&a" + speaker.knobs().sound());
    }

    private void hank(String a, Consumer<String> say, ClubhouseRoom room) {
        remember(room);
        Knobs k = speaker.knobs();
        Hank.Talk talk = switch (a) {
            case "more" -> k.talk().more();
            case "less" -> k.talk().less();
            case "normal" -> Hank.Talk.NORMAL;
            default -> null;
        };
        if (talk != null) {
            boolean end = k.hank() && talk == k.talk() && !a.equals("normal");
            turn(k.talk(talk));
            say.accept((end ? "&7That is as " + (a.equals("more") ? "much" : "little") + " as he can. &a" : "&a") + speaker.knobs().talks());
            return;
        }
        if (a.equals("on") || a.equals("off")) {
            turn(k.hank(a.equals("on")));
        } else if (!a.isEmpty()) {
            say.accept("&cOn, off, more, less or normal.");
            return;
        }
        say.accept("&a" + speaker.knobs().talks() + (speaker.knobs().on() ? "" : " But the sound is off."));
    }

    void turn(Knobs to) {
        speaker.turn(to);
        keep(SOUND_KEY, to.text());
    }

    private void show(String id, String rest, Consumer<String> say) {
        say.accept("&7Getting the game...");
        Moment when = Moment.parse(rest);
        boolean number = rest.matches("\\d{1,4}");
        if (when != null) {
            tv.show(id, when, say);
        } else {
            tv.show(id, number ? Integer.parseInt(rest) : 0, number ? "" : rest, say);
        }
    }

    /**
     * The game of that team on this week's list, or on the one last shown. What was known of this week days ago is no answer:
     * then the new list is waited for.
     *
     * @param stays when the internet is away it is looked for until it is there again: he has said it once, and that is enough
     */
    private void byTeam(String team, Consumer<Game> then, boolean stays, Consumer<String> say) {
        List<Game> week = tv.games("").value();
        if (!tv.fresh("")) {
            if (patience > 0) {
                return;
            }
            if (stays) {
                say.accept("&cThe games can't be reached just now. &7It is tried again by itself.");
                patience = Integer.MAX_VALUE;
                return;
            }
        }
        waiting = null;
        Game g = pick(team, week == null ? List.of() : week, listed, System.currentTimeMillis());
        if (g == null) {
            say.accept(week == null ? "&cThe games can't be reached just now." : team.isEmpty() ? "&7No game is on, and none is coming this week."
                    : "&cNo game of theirs this week. &7See &efootball list&7.");
            return;
        }
        then.accept(g);
    }

    /** Without a word the one that is on now, or the next one; a team's game of this week, or else the one on the list last shown. */
    static Game pick(String team, List<Game> week, List<Game> listed, long now) {
        Game g = team.isEmpty() ? now(week, now) : of(week, team);
        return g != null || team.isEmpty() ? g : of(listed, team);
    }

    /** The game that is on now (the one that began last), else the next one; null when there is none. */
    static Game now(List<Game> games, long now) {
        Game best = null;
        for (Game g : games) {
            boolean on = g.state() == Tape.State.ON;
            if (!on && (g.state() != Tape.State.BEFORE || g.kickoff() < now - 6 * 3_600_000L)) {
                continue;
            }
            boolean was = best != null && best.state() == Tape.State.ON;
            if (best == null || on && !was || on == was && (on ? g.kickoff() > best.kickoff() : g.kickoff() < best.kickoff())) {
                best = g;
            }
        }
        return best;
    }

    /** By a team's short code or its name, "cin" or "bengals"; null when there is none. */
    static Game of(List<Game> games, String team) {
        for (Game g : games) {
            for (Team t : List.of(g.away(), g.home())) {
                if (t.is(team) || t.name().replace(" ", "").equalsIgnoreCase(team)) {
                    return g;
                }
            }
        }
        return null;
    }

    /** A number from the list last shown, or the feed's own id. */
    private String game(String a) {
        if (!a.matches("\\d{1,15}")) {
            return null;
        }
        if (a.length() <= 3) {
            int n = Integer.parseInt(a);
            return n >= 1 && n <= listed.size() ? listed.get(n - 1).id() : null;
        }
        return a;
    }

    private void list(String day, CommandSender who, Consumer<String> say) {
        FootballFeed.Answer<List<Game>> a = tv.games(day);
        if (!tv.fresh(day) && (patience > 0 || a.value() == null)) {
            if (patience <= 0) {
                waiting = null;
                say.accept("&c" + (a.words().isEmpty() ? "The games can't be reached just now." : a.words()));
            }
            return;
        }
        waiting = null;
        listed = a.value();
        if (listed.isEmpty()) {
            say.accept("&7No games then.");
        }
        for (int i = 0; i < listed.size(); i++) {
            Game g = listed.get(i);
            who.sendMessage(Text.of(line(i + 1, g, tv.shows(g.away().code(), g.home().code()), club.games().clock().zone()))
                    .hoverEvent(HoverEvent.showText(Text.of("&eClick to watch it")))
                    .clickEvent(ClickEvent.runCommand("/hcm games clubhouse football watch " + g.id())));
        }
        if (!a.words().isEmpty()) {
            say.accept("&7" + a.words());
        }
    }

    /**
     * One game; the score only of one that is on: a finished one's would spoil it.
     *
     * @param shown it is on the big screen, which may not be there yet
     */
    static String line(int n, Game g, boolean shown, ZoneId zone) {
        String how = switch (g.state()) {
            case BEFORE -> g.kickoff() > 0 ? "&7starts " + WHEN.format(Instant.ofEpochMilli(g.kickoff()).atZone(zone)) : "&7not started";
            case ON -> shown ? "&aon the big screen" : "&aon now &7" + g.away().code() + " " + g.awayScore() + ", " + g.home().code() + " " + g.homeScore();
            case OVER -> "&7finished";
            case OFF -> "&7not played";
        };
        return "&e" + n + " &f" + g.title() + " &8- " + how + " &8(" + g.id() + ")";
    }

    private void plays(String from, Consumer<String> say) {
        Tape t = tv.tape();
        if (t == null) {
            say.accept("&7Nothing is on. &e/hcm games clubhouse football show <game>");
            return;
        }
        int first = Math.max(1, from.matches("\\d{1,4}") ? Integer.parseInt(from) : tv.number() - 2);
        int last = tv.live() == null ? t.plays().size() : tv.live().furthest() + 1; // no more than was shown
        if (last == 0) {
            say.accept("&7No play has been on yet.");
        }
        for (int i = first; i < first + PAGE && i <= last; i++) {
            Play p = t.plays().get(i - 1);
            say.accept((i == tv.number() ? "&a> " : "&e") + i + " &f" + p.text());
        }
    }

    List<String> tab(String[] args) {
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> from = new ArrayList<>();
        if (args.length == 2) {
            from.addAll(VERBS);
        } else if (args.length == 3 && (args[1].equalsIgnoreCase("show") || args[1].equalsIgnoreCase("watch"))) {
            for (int i = 1; i <= listed.size(); i++) {
                from.add(String.valueOf(i));
            }
        } else if (args.length == 4 && args[1].equalsIgnoreCase("show")) {
            from.addAll(List.of("q1", "q2", "q3", "q4", "touchdown", "kickoff", "punt", "field goal", "sacked", "intercepted", "timeout"));
        } else if (args.length == 3 && (args[1].equalsIgnoreCase("back") || args[1].equalsIgnoreCase("forward"))) {
            from.addAll(HOW_FAR);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("sky")) {
            from.addAll(SKIES);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("sound")) {
            from.addAll(SOUNDS);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("stadium")) {
            from.addAll(AWAY);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("table")) {
            from.addAll(List.of("on", "off", "here", "clear"));
        } else if (args.length == 3 && args[1].equalsIgnoreCase("hank")) {
            from.addAll(TALKS);
        }
        from.removeIf(s -> !s.startsWith(last));
        return from;
    }
}
