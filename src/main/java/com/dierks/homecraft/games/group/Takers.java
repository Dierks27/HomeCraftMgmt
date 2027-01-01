package com.dierks.homecraft.games.group;

import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.Game;
import com.dierks.homecraft.games.GamesService;
import com.dierks.homecraft.games.castle.Castle;
import com.dierks.homecraft.games.clubhouse.HideSeekGroup;
import com.dierks.homecraft.games.golf.GolfCourse;
import com.dierks.homecraft.games.golf.GolfGroup;
import com.dierks.homecraft.games.golf.MiniGolf;
import com.dierks.homecraft.games.hideout.OutGroup;
import com.dierks.homecraft.games.hub.Hub;
import com.dierks.homecraft.games.lava.FloorIsLava;
import com.dierks.homecraft.games.lava.rules.LavaMode;
import com.dierks.homecraft.games.snow.SnowRound;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.games.trial.Course;
import com.dierks.homecraft.games.trial.PartyLobby;
import com.dierks.homecraft.games.trial.TimeTrials;
import com.dierks.homecraft.games.trial.TrialKind;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.gui.games.lava.LavaGroupMenu;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * How each kind of game takes a group (0.68.0): one {@link PlayTogether.Taker} per {@link GroupCatalog.Kind}, each a
 * thin layer over the game's own entry points, and the catalog read from what is open now. Every call into a game
 * runs inside that game's guard, so a bug there closes that game and never playing together.
 */
final class Takers {

    private final PlayTogether together;

    Takers(PlayTogether together) {
        this.together = together;
    }

    private GamesService games() {
        return together.games();
    }

    private TimeTrials trials() {
        Game g = games().game(GroupCatalog.TRIALS);
        return g instanceof TimeTrials t && games().enabled(t) ? t : null;
    }

    private MiniGolf golf() {
        Game g = games().game(GroupCatalog.GOLF);
        return g instanceof MiniGolf m && games().enabled(m) ? m : null;
    }

    private SnowballFight snow() {
        Game g = games().game(GroupCatalog.SNOWBALL);
        return g instanceof SnowballFight s && games().enabled(s) ? s : null;
    }

    private FloorIsLava lava() {
        Game g = games().game(GroupCatalog.LAVA);
        return g instanceof FloorIsLava l && games().enabled(l) ? l : null;
    }

    private Castle castle() {
        return Castle.running(games());
    }

    private Game floors() {
        Game g = games().game(GroupCatalog.FLOORS);
        return g != null && games().enabled(g) ? g : null;
    }

    // ---- the catalog ------------------------------------------------------------------------------------

    List<GroupCatalog.Entry> catalog() {
        GroupCatalog.Source source = new GroupCatalog.Source() {
            @Override
            public List<GroupCatalog.Course> courses() {
                TimeTrials t = trials();
                List<GroupCatalog.Course> out = new ArrayList<>();
                if (t != null) {
                    for (Course c : games().guard(t, t::openCourses, List.<Course>of())) {
                        out.add(new GroupCatalog.Course(c.id(), c.name(), c.kind() == TrialKind.DROPPER,
                                GroupCatalog.courseIcon(c.id(), c.kind(), c.tier()),
                                GroupCatalog.stars(c.id(), c.kind(), c.tier())));
                    }
                }
                return out;
            }

            @Override
            public List<GroupCatalog.Course> golf() {
                MiniGolf m = Takers.this.golf();
                List<GroupCatalog.Course> out = new ArrayList<>();
                if (m != null) {
                    for (GolfCourse c : games().guard(m, m::playable, List.<GolfCourse>of())) {
                        out.add(new GroupCatalog.Course(c.id(), "Mini Golf: " + c.name(), false,
                                GroupCatalog.golfIcon(c.id(), out.size())));
                    }
                }
                return out;
            }

            @Override
            public GroupCatalog.Room hideSeek() {
                return HideSeekGroup.on(games()) ? new GroupCatalog.Room(true, HideSeekGroup.why(games()))
                        : GroupCatalog.Room.OFF;
            }

            @Override
            public GroupCatalog.Room hideOutside() {
                return OutGroup.on(games()) ? new GroupCatalog.Room(true, OutGroup.why(games())) : GroupCatalog.Room.OFF;
            }

            @Override
            public GroupCatalog.Room snowball() {
                SnowballFight s = snow();
                if (s == null || !games().guard(s, s::season, false)) {
                    return GroupCatalog.Room.OFF; // out of season: no tile at all
                }
                if (!Hub.offered(games())) {
                    return new GroupCatalog.Room(true, "the Hub is closed");
                }
                return new GroupCatalog.Room(true, s.arena() == null ? "its snowy square isn't ready yet" : null);
            }

            @Override
            public GroupCatalog.Room lava() {
                FloorIsLava l = Takers.this.lava();
                if (l == null) {
                    return GroupCatalog.Room.OFF;
                }
                return new GroupCatalog.Room(true, l.ready() ? null : "the playroom is being tidied up",
                        games().settings(FloorIsLava.SPEC).maxPlayers());
            }

            @Override
            public GroupCatalog.Room floors() {
                return Takers.this.floors() == null ? GroupCatalog.Room.OFF : GroupCatalog.Room.READY;
            }

            @Override
            public GroupCatalog.Room castle() {
                Castle c = Takers.this.castle();
                if (c == null) {
                    return GroupCatalog.Room.OFF;
                }
                return new GroupCatalog.Room(true, c.ready() ? null : "the castle is being polished",
                        games().settings(Castle.SPEC).maxPlayers());
            }
        };
        TimeTrials t = trials();
        int raceMax = t == null ? Groups.LIMIT : t.settings().partyMax();
        return GroupCatalog.build(source, Math.min(raceMax, together.groups().max()),
                Math.min(GolfGroup.MAX, together.groups().max()), together.groups().max());
    }

    // ---- line-ups (a race's or golf's setup step follows the group) ---------------------------------------

    /** The group changed: the line-up its leader hosts (if it is still gathering) holds exactly its members. */
    void lineUp(Groups.Group g) {
        PartyLobby l = games().parties().of(g.leader());
        if (l == null) {
            for (UUID m : g.members()) {
                PartyLobby theirs = games().parties().of(m);
                if (theirs != null && theirs.state() == PartyLobby.State.OPEN && theirs.host(g.leader())) {
                    l = theirs; // the leader went and another member leads: the line-up is theirs now
                    break;
                }
            }
        }
        if (l == null || l.state() != PartyLobby.State.OPEN) {
            return;
        }
        l.host(g.leader());
        games().parties().lineUp(l.kind(), l.course(), g.leader(), l.max(), g.members());
    }

    /**
     * Before a new line-up: whoever of {@code ids} is still held by the line-up of a race or a round that they are
     * not in any more (they left it, or finished, while others play on) comes out of it. Without this a child who
     * gave up on a race could start nothing until it ended.
     */
    void letGo(List<UUID> ids) {
        for (UUID id : ids) {
            PartyLobby l = games().parties().of(id);
            if (l == null || l.state() != PartyLobby.State.PLAYING) {
                continue;
            }
            if (l.kind() == PartyLobby.Kind.GOLF) {
                if (!inGame(id, GroupCatalog.GOLF)) {
                    games().parties().leave(id);
                }
            } else if (!inGame(id, GroupCatalog.TRIALS)) {
                TimeTrials t = trials();
                if (t == null) {
                    games().parties().leave(id);
                } else {
                    games().guard(t, () -> t.party().leftGroup(id));
                }
            }
        }
    }

    /**
     * Who ends the race, drop or round {@code coming} are in: {@code leader}, who hosts its line-up from now on when
     * the group has passed to them since its Go. Someone else in it when the leader isn't. {@code null}: none is on.
     */
    private Player ender(PartyLobby.Kind kind, Player leader, List<UUID> coming) {
        for (UUID id : coming) {
            PartyLobby l = games().parties().of(id);
            if (l != null && l.kind() == kind && l.state() == PartyLobby.State.PLAYING) {
                return l.host(leader.getUniqueId()) ? leader : games().online(l.host());
            }
        }
        return null;
    }

    /**
     * {@code id} left their group: out of a line-up that is still gathering (never out of a game that is on, but for the
     * round outside, which has no way out of its own world).
     */
    void leftGroup(UUID id) {
        OutGroup.leave(games(), id);
        PartyLobby l = games().parties().of(id);
        if (l != null && l.state() == PartyLobby.State.OPEN) {
            games().parties().leave(id);
        }
    }

    private boolean playing(PartyLobby.Kind kind, Groups.Pick pick, List<UUID> coming) {
        for (UUID id : coming) {
            PartyLobby l = games().parties().of(id);
            if (l != null && l.kind() == kind && l.course().equalsIgnoreCase(pick.ref())
                    && l.state() == PartyLobby.State.PLAYING) {
                return true;
            }
        }
        return false;
    }

    private static List<UUID> ids(List<Player> players) {
        List<UUID> out = new ArrayList<>();
        for (Player p : players) {
            out.add(p.getUniqueId());
        }
        return out;
    }

    private boolean inGame(UUID id, String gameId) {
        Player p = games().online(id);
        Session s = p == null ? null : games().sessions().session(p);
        return s != null && gameId.equals(s.gameId());
    }

    private boolean anyIn(List<UUID> coming, String gameId) {
        for (UUID id : coming) {
            if (inGame(id, gameId)) {
                return true;
            }
        }
        return false;
    }

    private List<String> namesIn(List<UUID> coming, String gameId) {
        List<String> out = new ArrayList<>();
        for (UUID id : coming) {
            if (inGame(id, gameId)) {
                out.add(PlayTogether.name(id));
            }
        }
        return out;
    }

    // ---- the takers -------------------------------------------------------------------------------------

    PlayTogether.Taker of(Groups.Pick pick) {
        if (pick == null) {
            return null;
        }
        GroupCatalog.Kind kind;
        try {
            kind = GroupCatalog.Kind.valueOf(pick.kind());
        } catch (IllegalArgumentException e) {
            return null;
        }
        return switch (kind) {
            case RACE, DROPPER -> trials() == null ? null : course;
            case GOLF -> golf() == null ? null : golfRound;
            case HIDE_SEEK -> HideSeekGroup.on(games()) ? hideSeek : null;
            case HIDE_OUT -> OutGroup.on(games()) ? hideOutside : null;
            case SNOWBALL -> snow() == null ? null : snowball;
            case LAVA -> lava() == null ? null : lavaRoom;
            case FLOORS -> floors() == null ? null : fallingFloors;
            case CASTLE -> castle() == null ? null : castleVisit;
        };
    }

    /** A race, or a drop together: the line-up's screen, then its own start from home or the Clubhouse. */
    private final PlayTogether.Taker course = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.FREE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            TimeTrials t = trials();
            letGo(members);
            games().guard(t, () -> {
                String no = t.party().lineUp(leader, pick.ref(), members);
                if (no != null) {
                    together.refuse(leader, no);
                    return;
                }
                t.party().openLobby(leader, back);
            });
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            TimeTrials t = trials();
            if (t == null) {
                return "That course is closed right now.";
            }
            letGo(ids(ready));
            return games().guard(t, () -> {
                List<UUID> racers = ids(ready);
                racers.removeIf(id -> t.isRider(id)); // someone riding in the back of a boat isn't racing
                String no = t.party().lineUp(leader, pick.ref(), racers);
                if (no == null) {
                    no = t.party().startProblem(leader);
                }
                if (no != null) {
                    return no;
                }
                t.party().start(leader);
                return t.party().busy(leader.getUniqueId()) ? null : ""; // "": its own refusal was told
            }, "That course is taking a break.");
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            TimeTrials t = trials();
            if (t == null) {
                return false;
            }
            for (UUID id : coming) {
                if (t.party().busy(id)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            TimeTrials t = trials();
            Player by = t == null ? null : ender(PartyLobby.Kind.RACE, leader, coming);
            return by != null && games().guard(t, () -> t.party().endNow(by), false);
        }

        @Override
        public List<String> still(Groups.Pick pick, List<UUID> coming) {
            TimeTrials t = trials();
            if (t == null) {
                return List.of();
            }
            for (UUID id : coming) {
                PartyLobby l = t.party().lobby(id);
                if (l != null) {
                    return games().guard(t, () -> t.party().stillRacing(l), List.<String>of());
                }
            }
            return List.of();
        }
    };

    /** Mini golf together. */
    private final PlayTogether.Taker golfRound = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.FREE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            MiniGolf m = golf();
            letGo(members);
            games().guard(m, () -> {
                String no = m.together().lineUp(leader, pick.ref(), members);
                if (no != null) {
                    together.refuse(leader, no);
                    return;
                }
                m.together().openLobby(leader, back);
            });
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            MiniGolf m = golf();
            if (m == null) {
                return "That course is closed right now.";
            }
            letGo(ids(ready));
            return games().guard(m, () -> {
                String no = m.together().lineUp(leader, pick.ref(), ids(ready));
                if (no != null) {
                    return no;
                }
                m.together().start(leader);
                PartyLobby l = m.together().party(leader.getUniqueId());
                return l != null && l.state() == PartyLobby.State.PLAYING ? null : "";
            }, "Mini golf is taking a break.");
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            return playing(PartyLobby.Kind.GOLF, pick, coming);
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            MiniGolf m = golf();
            Player by = m == null ? null : ender(PartyLobby.Kind.GOLF, leader, coming);
            return by != null && games().guard(m, () -> m.together().endNow(by), false);
        }

        @Override
        public List<String> still(Groups.Pick pick, List<UUID> coming) {
            MiniGolf m = golf();
            if (m == null) {
                return List.of();
            }
            for (UUID id : coming) {
                PartyLobby l = m.together().party(id);
                if (l != null) {
                    return m.together().stillPlaying(l);
                }
            }
            return List.of();
        }
    };

    /** Hide and Seek: everyone into the Clubhouse, into its setup together, and its own picture screen. */
    private final PlayTogether.Taker hideSeek = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.CLUBHOUSE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            together.go(leader); // its setup is in the Clubhouse: everyone goes there first
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            if (together.replay(leader.getUniqueId()) && HideSeekGroup.again(games(), leader, ready)) {
                return null; // Play again: a new round with the setup as it was
            }
            return HideSeekGroup.arrive(games(), leader, ready, () -> together.open(leader, null)) ? null
                    : "A round of Hide and Seek is on - join the next one from its post.";
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            if (HideSeekGroup.roundOn(games(), coming)) {
                launch.sawRound = true;
                return true;
            }
            return !launch.sawRound && onScreen(launch.leader, GroupCatalog.HIDE_SEEK);
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            return HideSeekGroup.end(games(), coming);
        }
    };

    /** Hide and Seek outside: where the leader stands at home, with their own picture screen first. */
    private final PlayTogether.Taker hideOutside = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.HOME;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            together.go(leader);
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            PlayTogether.Launch launch = together.launch(leader.getUniqueId());
            List<UUID> sitOut = new ArrayList<>(together.members(leader.getUniqueId()));
            sitOut.removeAll(launch == null ? sitOut : launch.coming()); // who only couldn't come in time is waited for
            if (together.replay(leader.getUniqueId()) && OutGroup.again(games(), leader, sitOut)) {
                return null; // Play again, or a member's wish: a round at once, with everything as it is chosen
            }
            return OutGroup.arrive(games(), leader, sitOut, () -> together.open(leader, null));
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            if (OutGroup.roundOn(games(), coming)) {
                launch.sawRound = true;
                return true;
            }
            return onScreen(launch.leader, GroupCatalog.HIDE_OUT) // its own screen comes back after each round
                    || OutGroup.coming(games(), launch.leader);
        }

        @Override
        public boolean screenAfter() {
            return false; // they have closed its own, or ended it: they are at home
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            return OutGroup.end(games(), coming);
        }
    };

    /** The Snowball Fight: everyone into the Hub, into its setup together, and its own picture screen. */
    private final PlayTogether.Taker snowball = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.HUB;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            together.go(leader);
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            SnowballFight s = snow();
            if (s == null) {
                return "The Snowball Fight is closed right now.";
            }
            return games().guard(s, () -> {
                if (roundOn(s)) {
                    return "A snowball fight is on - join the next one at the snowman.";
                }
                for (Player p : ready) {
                    s.join(p);
                }
                if (together.replay(leader.getUniqueId()) && s.go(leader)) {
                    return null; // Play again: a new fight with the setup as it was
                }
                s.open(leader, () -> together.open(leader, null));
                return null;
            }, "The Snowball Fight is taking a break.");
        }

        private boolean roundOn(SnowballFight s) {
            return s.round() != null && s.round().phase() != SnowRound.Phase.DONE;
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            SnowballFight s = snow();
            if (s != null && games().guard(s, () -> roundOn(s) && in(s, coming), false)) {
                launch.sawRound = true;
                return true;
            }
            return !launch.sawRound && onScreen(launch.leader, GroupCatalog.SNOWBALL);
        }

        private boolean in(SnowballFight s, List<UUID> ids) {
            return s.round().members().stream().anyMatch(m -> ids.contains(m.id())); // those who left aren't listed
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            SnowballFight s = snow();
            return s != null && games().guard(s, () -> {
                if (!roundOn(s) || !in(s, coming)) {
                    return false;
                }
                s.endNow(true);
                return true;
            }, false);
        }
    };

    /** The Floor Is Lava: the leader picks one of three pictures, and everyone goes to the playroom for it. */
    private final PlayTogether.Taker lavaRoom = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.FREE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            FloorIsLava l = lava();
            if (LavaMode.of(pick.ref()) != null) {
                together.go(leader); // Play again: the same mode
                return;
            }
            if (together.plugin() != null) {
                new LavaGroupMenu(together.plugin(), together, l, leader, back).open(leader);
            }
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            FloorIsLava l = lava();
            LavaMode mode = LavaMode.of(pick.ref());
            if (l == null || mode == null) {
                return "The Floor Is Lava is closed right now.";
            }
            return games().guard(l, () -> {
                boolean any = false;
                for (Player p : ready) {
                    boolean in = l.groupPlay(p, mode);
                    any |= in;
                    if (!in && p.getUniqueId().equals(leader.getUniqueId())) {
                        return ""; // told why
                    }
                }
                return any ? null : "";
            }, "The Floor Is Lava is taking a break.");
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            return anyIn(coming, GroupCatalog.LAVA);
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            FloorIsLava l = lava();
            if (l == null) {
                return false;
            }
            for (UUID id : coming) {
                Player p = games().online(id);
                if (p != null && inGame(id, GroupCatalog.LAVA)) {
                    games().guard(l, () -> l.sendBack(p));
                }
            }
            return true;
        }

        @Override
        public List<String> still(Groups.Pick pick, List<UUID> coming) {
            return namesIn(coming, GroupCatalog.LAVA);
        }
    };

    /** Falling Floors: everyone from home, each through its own way in. */
    private final PlayTogether.Taker fallingFloors = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.HOME;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            together.go(leader);
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            boolean any = false;
            for (Player p : ready) {
                games().open(p, GroupCatalog.FLOORS, null);
                any |= inGame(p.getUniqueId(), GroupCatalog.FLOORS); // it may have refused them (and said why)
            }
            return any ? null : "";
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            return anyIn(coming, GroupCatalog.FLOORS);
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            for (UUID id : coming) {
                Player p = games().online(id);
                if (p != null && inGame(id, GroupCatalog.FLOORS)) {
                    games().sessions().leave(p, EndReason.FINISH);
                }
            }
            return true;
        }

        @Override
        public List<String> still(Groups.Pick pick, List<UUID> coming) {
            return namesIn(coming, GroupCatalog.FLOORS);
        }
    };

    /** Rosebell Castle: everyone goes, from wherever they are; the visit is on while anyone who came is still in it. */
    private final PlayTogether.Taker castleVisit = new PlayTogether.Taker() {
        @Override
        public PlayTogether.Place place() {
            return PlayTogether.Place.FREE;
        }

        @Override
        public void setup(Player leader, Groups.Pick pick, List<UUID> members, Runnable back) {
            together.go(leader); // nothing to choose
        }

        @Override
        public String start(Player leader, Groups.Pick pick, List<Player> ready) {
            Castle c = castle();
            if (c == null) {
                return "The castle is closed right now.";
            }
            return games().guard(c, () -> {
                boolean any = false;
                for (Player p : ready) {
                    boolean in = c.groupPlay(p);
                    any |= in;
                    if (!in && p.getUniqueId().equals(leader.getUniqueId())) {
                        return ""; // told why
                    }
                }
                return any ? null : "";
            }, "The castle is taking a break.");
        }

        @Override
        public boolean running(Groups.Pick pick, List<UUID> coming, PlayTogether.Launch launch) {
            return anyIn(coming, GroupCatalog.CASTLE);
        }

        @Override
        public boolean end(Player leader, Groups.Pick pick, List<UUID> coming) {
            Castle c = castle();
            if (c == null) {
                return false;
            }
            for (UUID id : coming) {
                Player p = games().online(id);
                if (p != null && inGame(id, GroupCatalog.CASTLE)) {
                    games().guard(c, () -> c.sendBack(p));
                }
            }
            return true;
        }

        @Override
        public List<String> still(Groups.Pick pick, List<UUID> coming) {
            return namesIn(coming, GroupCatalog.CASTLE);
        }
    };

    /** Whether {@code id} is looking at one of {@code gameId}'s own screens (its setup, before its round). */
    private boolean onScreen(UUID id, String gameId) {
        Player p = games().online(id);
        Game on = p == null ? null : com.dierks.homecraft.gui.games.GameMenu.gameOnScreen(p);
        return on != null && gameId.equals(on.id());
    }
}
