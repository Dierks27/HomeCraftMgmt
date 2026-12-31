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
import com.dierks.homecraft.football.tv.FootballTv;
import com.dierks.homecraft.football.tv.Sky;
import com.dierks.homecraft.football.tv.TvStage;
import com.dierks.homecraft.games.chance.sportsbook.ScoreScreens;
import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.util.Text;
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
    static final List<String> VERBS = List.of("list", "show", "plays", "next", "previous", "sky", "sound", "hank", "stop");
    static final List<String> SKIES = List.of("auto", "day", "sunset", "night", "rain", "snow");
    static final List<String> SOUNDS = List.of("on", "off", "test", "100", "70", "40");
    static final List<String> TALKS = List.of("on", "off", "more", "less", "normal");
    /** In the games' own little table: how the television is set, and what Hank remembers. */
    static final String SOUND_KEY = ClubhouseRoom.META_PREFIX + "football_sound";
    static final String EVENING_KEY = ClubhouseRoom.META_PREFIX + "football_evening";
    /** How many plays {@code plays} tells at a time. */
    private static final int PAGE = 12;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US);

    static final List<String> USAGE = List.of(
            "&6Football on the big screen &7(only you and whoever is in the Parlor)",
            "&e/hcm games clubhouse football list [yyyymmdd] &7- this week's games, or a day's",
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
            "&8" + Choreographer.HONEST);

    private final Clubhouse club;
    private final FootballTv tv;
    private final Speaker speaker;
    /** Where its knobs are kept; null until they were read. */
    private ClubhouseRoom keeps;
    /** The games last listed, so that "show 3" works. */
    private List<Game> listed = List.of();
    /** Somebody waits for a list that was still on its way: until when it is looked for, in ticks. */
    private Runnable waiting;
    private int patience;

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
        } catch (Exception e) {
            club.log().log(Level.WARNING, "Football: could not read how the television was set", e);
        }
    }

    private void keep(String key, String value) {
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

    /** Every tick, whether the room is open or not. */
    void tick(ClubhouseRoom room) {
        if (waiting != null && patience-- % 10 == 0) {
            waiting.run();
        }
        remember(room);
        World w = room == null || !room.open() || room.videoWall() == null ? null : Bukkit.getWorld(room.world());
        List<Player> in = new ArrayList<>();
        if (w != null && (tv.on() || speaker.testing())) {
            for (Player p : w.getPlayers()) {
                Location l = p.getLocation();
                if (room.inParlorWalls(w.getName(), l.getX(), l.getY(), l.getZ()) && ParlorGuard.may(p)) {
                    in.add(p);
                }
            }
        }
        tv.tick(in, () -> stage(w, room.videoWall()));
        if (!tv.on()) { // nothing is on but the test
            speaker.hear(in, w == null ? null : wall(w, room.videoWall()));
        }
    }

    private TvStage stage(World w, int[] v) {
        if (!w.isChunkLoaded(v[0] >> 4, v[2] >> 4) || !w.isChunkLoaded(v[3] >> 4, v[5] >> 4)) {
            return null;
        }
        return new TvStage(club.plugin(), e -> WorldEntities.tag(e, club, null), wall(w, v));
    }

    /** The wall's face looks west into the room ({@link ClubhousePlanner#videoWall}). */
    static TvStage.Wall wall(World w, int[] v) {
        return new TvStage.Wall(w, v[0], (v[1] + v[4] + 1) / 2.0, (v[2] + v[5] + 1) / 2.0, 90f, v[5] - v[2] + 1, v[4] - v[1] + 1);
    }

    /**
     * The other screens' scores without the one of the game that is on up there: a finished one's end would stand right under
     * its own first quarter.
     */
    List<ScoreScreens.Item> others(List<ScoreScreens.Item> scores) {
        return tv.on() ? without(scores, tv::shows) : scores;
    }

    static List<ScoreScreens.Item> without(List<ScoreScreens.Item> scores, BiPredicate<String, String> shown) {
        return scores.stream().filter(s -> !(s.league().contains("NFL") && shown.test(s.away(), s.home()))).toList();
    }

    void stop() {
        waiting = null;
        tv.stop();
        speaker.cut();
        speaker.hear(List.of(), null);
    }

    void close() {
        stop();
        tv.close();
    }

    // ---- the command -------------------------------------------------------------------------------------------------

    /** {@code args} from the word football on. */
    void command(CommandSender who, String[] args, ClubhouseRoom room) {
        Consumer<String> say = line -> who.sendMessage(Text.of(line));
        String verb = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        String a = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
        waiting = null;
        switch (verb) {
            case "list" -> {
                if (!a.matches("|\\d{8}")) {
                    say.accept("&cA day is written like 20261227.");
                    return;
                }
                patience = 20 * 20;
                say.accept("&7Looking for the games...");
                waiting = () -> list(a, say);
            }
            case "show" -> {
                if (room == null || room.videoWall() == null) {
                    say.accept("&cThere is no big screen: that needs the Parlor HCM builds.");
                    return;
                }
                String rest = args.length > 3 ? String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length)) : "";
                if (a.matches("[a-z].*")) { // a team: which game is it this week?
                    patience = 20 * 20;
                    waiting = () -> byTeam(a, rest, say);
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
            case "next", "previous" -> {
                if (!tv.step(verb.equals("next") ? 1 : -1, say)) {
                    say.accept("&7Nothing is on. &e/hcm games clubhouse football show <game>");
                }
            }
            case "plays" -> plays(a, say);
            case "stop" -> {
                boolean was = tv.on();
                stop();
                say.accept(was ? "&aThe big screen is off." : "&7It is off already.");
            }
            default -> USAGE.forEach(say);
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

    private void turn(Knobs to) {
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

    /** The game of that team on this week's list, or on the one last shown. */
    private void byTeam(String team, String rest, Consumer<String> say) {
        Game g = of(listed, team);
        FootballFeed.Answer<List<Game>> a = g != null ? null : tv.games("");
        if (g == null && a.value() == null && patience > 0) {
            return;
        }
        waiting = null;
        g = g != null ? g : a.value() == null ? null : of(a.value(), team);
        if (g == null) {
            say.accept(a.value() == null ? "&cThe games can't be reached just now." : "&cNo game of theirs this week. &7See &efootball list&7.");
            return;
        }
        show(g.id(), rest, say);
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

    private void list(String day, Consumer<String> say) {
        FootballFeed.Answer<List<Game>> a = tv.games(day);
        if (a.value() == null) {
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
            say.accept(line(i + 1, listed.get(i), club.games().clock().zone()));
        }
        if (!a.words().isEmpty()) {
            say.accept("&7" + a.words());
        }
    }

    /** One game; the score only of one that is on: a finished one's would spoil it. */
    static String line(int n, Game g, ZoneId zone) {
        String how = switch (g.state()) {
            case BEFORE -> g.kickoff() > 0 ? "&7starts " + WHEN.format(Instant.ofEpochMilli(g.kickoff()).atZone(zone)) : "&7not started";
            case ON -> "&aon now &7" + g.away().code() + " " + g.awayScore() + ", " + g.home().code() + " " + g.homeScore();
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
        for (int i = first; i < first + PAGE && i <= t.plays().size(); i++) {
            Play p = t.plays().get(i - 1);
            say.accept((i == tv.number() ? "&a> " : "&e") + i + " &f" + p.text());
        }
    }

    List<String> tab(String[] args) {
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> from = new ArrayList<>();
        if (args.length == 2) {
            from.addAll(VERBS);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("show")) {
            for (int i = 1; i <= listed.size(); i++) {
                from.add(String.valueOf(i));
            }
        } else if (args.length == 4 && args[1].equalsIgnoreCase("show")) {
            from.addAll(List.of("q1", "q2", "q3", "q4", "touchdown", "kickoff", "punt", "field goal", "sacked", "intercepted", "timeout"));
        } else if (args.length == 3 && args[1].equalsIgnoreCase("sky")) {
            from.addAll(SKIES);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("sound")) {
            from.addAll(SOUNDS);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("hank")) {
            from.addAll(TALKS);
        }
        from.removeIf(s -> !s.startsWith(last));
        return from;
    }
}
