package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.EndReason;
import com.dierks.homecraft.games.GamesBench;
import com.dierks.homecraft.games.NoPush;
import com.dierks.homecraft.games.Refusal;
import com.dierks.homecraft.games.clubhouse.ClubBench;
import com.dierks.homecraft.games.clubhouse.ClubDoor;
import com.dierks.homecraft.games.clubhouse.ClubVisits;
import com.dierks.homecraft.games.clubhouse.Clubhouse;
import com.dierks.homecraft.games.clubhouse.ClubhouseSettings;
import com.dierks.homecraft.games.world.Session;
import com.dierks.homecraft.games.world.SessionBench;
import com.dierks.homecraft.util.Text;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Coming into the castle and going home, every way, on the real rails: the framework's real castle and its real
 * {@link CastleVisits} over the world sessions' own state machine ({@link SessionBench}) and the Clubhouse's door
 * ({@link ClubBench}), with a castle built on a fake world. Whichever way somebody leaves, they are where they came from
 * with their things, the castle waits for nobody, and a room that has something standing about is told once that they left
 * and, after the last one, to put it away.
 */
class CastleVisitsTest {

    private static final List<String> THINGS = List.of("diamond x3", "sword:own");

    private GamesBench bench;
    private SessionBench rail;
    private ClubBench club;
    private Castle castle;
    private CastleService service;
    private CastleVisits visits;
    private FakeCastleHost host;
    private final Map<UUID, Player> online = new LinkedHashMap<>();
    /** What a room of the castle was told. */
    private final List<String> room = new ArrayList<>();
    /** Who reaches further than anywhere else, and who was told to get up before they went. */
    private final Set<UUID> farReach = new HashSet<>();
    private final Set<UUID> stoodUp = new HashSet<>();
    private Player lilah;
    private Player dad;
    private Player gran;

    private boolean clubThere = true;
    private boolean refuseMove;
    private Refusal closed;

    /** The server the visits see, on the rail. */
    private final class Rail implements CastleVisits.Live {

        private static SessionBench.Spot spot(String world, CastleSite.Spot at) {
            return new SessionBench.Spot(world, at.x(), at.y(), at.z());
        }

        @Override
        public ClubDoor club() {
            return clubThere ? club.door() : null;
        }

        @Override
        public Player player(UUID id) {
            return online.get(id);
        }

        @Override
        public boolean world(String name) {
            return host.worlds.containsKey(name);
        }

        @Override
        public Refusal closed() {
            return closed;
        }

        @Override
        public boolean enter(Player p, String world, CastleSite.Spot at, Consumer<Player> in) {
            return rail.enter(p.getUniqueId(), castle, CastleService.REF, spot(world, at), in) == null;
        }

        @Override
        public boolean move(Player p, String world, CastleSite.Spot at, Consumer<Boolean> there) {
            return !refuseMove && rail.teleport(p.getUniqueId(), spot(world, at), there);
        }

        @Override
        public Session session(Player p) {
            return rail.session(p.getUniqueId());
        }

        @Override
        public void leave(Player p, EndReason why) {
            rail.leave(p.getUniqueId(), why);
        }

        @Override
        public void tell(Player p, String line) {
            p.sendMessage(Text.of(line));
        }

        @Override
        public void refuse(Player p, String line) {
            tell(p, line);
        }

        @Override
        public void refuse(Player p, Refusal why) {
            tell(p, "refused: " + why);
        }

        @Override
        public void welcome(Player p, boolean fromClub) {
            farReach.add(id(p));
            rail.stripKit(p.getUniqueId());
            rail.putKit(p.getUniqueId(), Castle.HOME_SLOT, "kit:castle:home:" + (fromClub ? "clubhouse" : "home"));
        }

        @Override
        public void rise(Player p) {
            assertTrue(visits.inside(p), "while the session is still the castle's");
            stoodUp.add(id(p));
        }

        @Override
        public void calm(Player p) {
        }

        @Override
        public void forget(UUID id) {
            farReach.remove(id); // Castle.forget: the longer arm goes with the visit
        }
    }

    @BeforeEach
    void setUp() {
        CastleSettings settings = new CastleSettings(true, CastleSettings.ORIGIN, 2, 60, true, true, 2, 6);
        bench = new GamesBench(GamesBench.at(2026, 12, 22, 15, 0), List.of(Clubhouse.SPEC, Castle.SPEC), "clubhouse",
                ClubhouseSettings.defaults(), "castle", settings);
        rail = new SessionBench(bench.games(), bench.dao());
        club = new ClubBench(bench.games(), rail, new NoPush(() -> null), online::get, () -> List.copyOf(online.keySet()));
        castle = (Castle) bench.games().game(Castle.SPEC.id());
        host = new FakeCastleHost(new FakeWorldPort(FakeCastleHost.WORLD));
        service = new CastleService(host);
        host.onBack = castle::sendOut;
        service.start();
        for (int i = 0; i < 3000 && !service.open(); i++) {
            service.check();
            host.now += 50;
            service.tick();
        }
        assertTrue(service.open(), service.statusLines().toString());
        visits = castle.bench(service, new Rail(), new CastleRoom() {
            @Override
            public void came(Player player) {
                room.add("came " + player.getName());
            }

            @Override
            public void left(UUID player) {
                room.add("left " + online.get(player).getName());
            }

            @Override
            public void stop() {
                room.add("stop");
            }
        });
        lilah = someone("Lilah");
        dad = someone("Dad");
        gran = someone("Gran");
    }

    private Player someone(String name) {
        Player p = bench.player(name);
        online.put(p.getUniqueId(), p);
        rail.body(p, new SessionBench.Spot("world", 100 + 4 * online.size(), 64, 100), "SURVIVAL",
                THINGS.toArray(new String[0]));
        return p;
    }

    private static UUID id(Player p) {
        return p.getUniqueId();
    }

    /** Everything on its way lands. */
    private void arrive() {
        for (int i = 0; i < 4; i++) {
            rail.steps(2);
            rail.arriveAll();
        }
    }

    private void visit(Player p) {
        assertTrue(castle.visit(p), bench.heard(id(p)));
        arrive();
        assertTrue(service.visiting(id(p)), p.getName() + " is in");
        assertTrue(farReach.contains(id(p)));
        assertTrue(CastleSettings.defaults().box().contains(rail.place(id(p)).x(), rail.place(id(p)).y(),
                rail.place(id(p)).z()), "in the castle's garden: " + rail.place(id(p)));
        assertEquals(1, rail.items(id(p)).size(), "with the castle's item only: " + rail.items(id(p)));
    }

    private void inTheClub(Player p) {
        assertNull(club.enter(id(p), ClubVisits.Kind.VISIT, false));
        assertTrue(club.visits().in(id(p)));
    }

    /** Home, once, with everything they had, and nobody in the castle waits for them. */
    private void home(Player p) {
        assertTrue(rail.home(id(p)), p.getName() + " is home: " + rail.session(id(p)) + rail.logged());
        assertEquals("world", rail.place(id(p)).world());
        assertEquals(THINGS, rail.items(id(p)), "with their things, once");
        assertFalse(service.visiting(id(p)));
        assertFalse(rail.holdsKit(id(p)));
        assertFalse(farReach.contains(id(p)), "their arms are as long as anywhere");
    }

    /** In the Clubhouse again, as its visitor, with its kit. */
    private void backInTheClub(Player p) {
        assertEquals("clubhouse", rail.session(id(p)).gameId(), "the session is the Clubhouse's again");
        assertTrue(club.visits().in(id(p)));
        assertFalse(service.visiting(id(p)));
        assertFalse(farReach.contains(id(p)), "their arms are as long as anywhere");
        assertFalse(rail.items(id(p)).stream().anyMatch(i -> i.startsWith("kit:castle")), "without the castle's item");
        rail.leave(id(p), EndReason.FINISH);
        arrive();
        home(p);
    }

    // ---- from home ---------------------------------------------------------------------------------------------------

    @Test
    void fromHomeAndHomeAgain() {
        visit(lilah);
        assertEquals(List.of("kit:castle:home:home"), rail.items(id(lilah)));
        assertFalse(castle.visit(lilah), "she is in already");
        castle.sendBack(lilah);
        arrive();
        home(lilah);
        assertEquals(List.of("came Lilah", "left Lilah", "stop"), room);
        castle.sendBack(lilah);
        assertEquals(3, room.size(), "sending back someone who isn't in does nothing");
        visit(lilah);
        assertEquals(4, room.size(), "and she can come again");
    }

    @Test
    void twoComeAndTheRoomsStopWhenTheLastOneGoes() {
        visit(lilah);
        visit(dad);
        assertFalse(castle.visit(gran), "two is this castle's most");
        assertTrue(bench.heard(id(gran)).contains("full"), bench.heard(id(gran)));
        home(gran);
        castle.sendBack(dad);
        arrive();
        home(dad);
        assertEquals(List.of("came Lilah", "came Dad", "left Dad"), room, "Lilah is still at it");
        castle.sendBack(lilah);
        arrive();
        assertEquals(List.of("left Lilah", "stop"), room.subList(3, 5));
        assertEquals(5, room.size());
    }

    @Test
    void whoeverArrivesAtACastleThatFilledUpGoesHomeAtOnce() {
        assertTrue(castle.visit(lilah));
        assertTrue(castle.visit(dad));
        assertTrue(castle.visit(gran), "there was room when she set off");
        arrive();
        assertEquals(2, service.visitors().size());
        home(gran);
        assertTrue(bench.heard(id(gran)).contains("full"), bench.heard(id(gran)));
        assertFalse(room.contains("came Gran"), "the rooms never saw her");
    }

    @Test
    void quittingIsLeaving() {
        visit(lilah);
        castle.onQuit(lilah);
        rail.quit(id(lilah));
        assertEquals(List.of("came Lilah", "left Lilah", "stop"), room, "once, though the session ends too");
        assertEquals(List.of(), service.visitors());
        rail.joined(id(lilah));
        arrive();
        home(lilah);
    }

    // ---- from the Clubhouse ----------------------------------------------------------------------------------------------

    @Test
    void fromTheClubhouseAndBackToIt() {
        inTheClub(lilah);
        rail.deliver(id(lilah), "mini:new");
        visit(lilah);
        assertFalse(club.visits().in(id(lilah)), "out of the Clubhouse");
        assertEquals(List.of("kit:castle:home:clubhouse"), rail.items(id(lilah)), "the kit says where it goes");
        castle.sendBack(lilah);
        arrive();
        assertEquals("clubhouse", rail.session(id(lilah)).gameId());
        assertTrue(club.visits().in(id(lilah)));
        assertTrue(bench.heard(id(lilah)).contains("Back in the Clubhouse"), bench.heard(id(lilah)));
        assertEquals(List.of("came Lilah", "left Lilah", "stop"), room, "the rooms heard it, though no session ended");
        assertEquals(Set.of(id(lilah)), stoodUp, "nobody is handed over sitting");
        assertTrue(farReach.isEmpty(), "their arms are as long as anywhere");
        rail.leave(id(lilah), EndReason.FINISH);
        arrive();
        List<String> all = new ArrayList<>(THINGS);
        all.add("mini:new");
        assertEquals(all, rail.items(id(lilah)), "what she was given meanwhile is hers too");
        visit(lilah);
        castle.sendBack(lilah);
        arrive();
        assertTrue(rail.home(id(lilah)), "from home this time, so home: the Clubhouse is forgotten");
    }

    @Test
    void aMoveThatIsRefusedLeavesHerInTheClubhouse() {
        inTheClub(lilah);
        refuseMove = true;
        assertFalse(castle.visit(lilah));
        assertEquals(1, club.door().handedBack.get(id(lilah)));
        assertTrue(bench.heard(id(lilah)).contains("Couldn't take you"), bench.heard(id(lilah)));
        assertEquals(List.of(), room);
        backInTheClub(lilah);
    }

    @Test
    void aMoveThatFailsOnTheWayLeavesHerInTheClubhouse() {
        inTheClub(lilah);
        rail.chunksLoaded(false);
        assertTrue(castle.visit(lilah), "on her way");
        assertEquals("castle", rail.session(id(lilah)).gameId());
        assertFalse(service.visiting(id(lilah)), "not there yet");
        rail.failTrip();
        rail.chunksLoaded(true);
        arrive();
        assertEquals(1, club.door().handedBack.get(id(lilah)));
        assertEquals(List.of(), room);
        backInTheClub(lilah);
        visit(lilah);
        assertEquals(List.of("kit:castle:home:home"), rail.items(id(lilah)), "and nothing remembers the failed trip");
    }

    @Test
    void whoeverQuitsOnTheWayIsForgotten() {
        inTheClub(lilah);
        rail.chunksLoaded(false);
        assertTrue(castle.visit(lilah));
        castle.onQuit(lilah);
        rail.quit(id(lilah));
        rail.arriveAll();
        rail.chunksLoaded(true);
        rail.joined(id(lilah));
        arrive();
        home(lilah);
        assertEquals(List.of(), room);
        visit(lilah);
        castle.sendBack(lilah);
        arrive();
        home(lilah);
    }

    @Test
    void theRestartHoldAndAnotherWorldAreAskedBeforeAnythingIsTaken() {
        inTheClub(lilah);
        List<String> kit = rail.items(id(lilah));
        closed = Refusal.CLOSED;
        assertFalse(castle.visit(lilah));
        assertEquals(kit, rail.items(id(lilah)));
        assertNull(club.door().handedOut.get(id(lilah)), "never handed out");
        backInTheClub(lilah);
    }

    @Test
    void whenTheClubhouseCantTakeHerSheGoesHome() {
        inTheClub(lilah);
        visit(lilah);
        club.door().open = false;
        castle.sendBack(lilah);
        arrive();
        home(lilah);
        inTheClub(dad);
        visit(dad);
        clubThere = false;
        castle.sendBack(dad);
        arrive();
        home(dad);
        assertEquals(List.of("came Lilah", "left Lilah", "stop", "came Dad", "left Dad", "stop"), room);
    }

    // ---- everybody out -----------------------------------------------------------------------------------------------------

    @Test
    void aMinuteBeforeARestartEveryoneGoesHomeNotToTheClubhouse() {
        inTheClub(lilah);
        visit(lilah);
        visit(dad);
        assertEquals(List.of(lilah, dad), visits.second(false), "an ordinary second");
        assertEquals(List.of(), visits.second(true));
        arrive();
        home(lilah);
        home(dad);
        assertTrue(bench.heard(id(lilah)).contains("restarts in a minute"), bench.heard(id(lilah)));
        assertEquals(Set.of(id(lilah), id(dad)), stoodUp);
        assertEquals(List.of("left Lilah", "left Dad", "stop"), room.subList(2, room.size()));
    }

    /** Their session began to end somewhere the castle wasn't told: the rooms hear it from the next second. */
    @Test
    void aSessionThatEndsElsewhereIsNoticedAndTheRoomsPutAway() {
        visit(lilah);
        rail.chunksLoaded(false);
        rail.leave(id(lilah), EndReason.WORLD_CHANGE);
        assertNotEquals(Session.Phase.ACTIVE, rail.session(id(lilah)) == null ? null : rail.session(id(lilah)).phase());
        visits.second(false);
        assertEquals(List.of("came Lilah", "left Lilah", "stop"), room);
        rail.chunksLoaded(true);
        arrive();
        visits.second(false);
        assertEquals(3, room.size(), "once");
        home(lilah);
    }

    @Test
    void aCastleThatClosesOrMovesSendsEveryoneBackAndTheRoomsHearIt() {
        inTheClub(lilah);
        visit(lilah);
        visit(dad);
        visits.allOut(); // as a changed origin does, before the new castle starts
        assertEquals(List.of("left Lilah", "left Dad", "stop"), room.subList(2, room.size()));
        assertEquals(List.of(), service.visitors());
        arrive();
        home(dad);
        backInTheClub(lilah);
    }

    @Test
    void switchedOffWithSomebodyInSheIsHomeWithHerThings() {
        visit(lilah);
        rail.leave(id(lilah), EndReason.GAME_OFF); // the framework's order: the sessions, then the game
        castle.stop();
        arrive();
        assertTrue(rail.home(id(lilah)));
        assertEquals(THINGS, rail.items(id(lilah)));
        assertTrue(room.containsAll(List.of("left Lilah", "stop")), room.toString());
        assertFalse(castle.visit(dad), "and nobody comes in");
        assertTrue(bench.heard(id(dad)).contains("isn't open"), bench.heard(id(dad)));
    }

    /**
     * A reload or a failure: a room is told to stop while the castle still stands (the hunt puts its lids down by the
     * site's places), once, and one that can't stop keeps none of the others from it.
     */
    @Test
    void aCastleThatStopsAsksEveryRoomWhileItStillStands() {
        CastleRoom broken = new CastleRoom() {
            @Override
            public void stop() {
                room.add("broken");
                throw new IllegalStateException("a mistake in one room");
            }
        };
        CastleRoom asks = new CastleRoom() {
            @Override
            public void stop() {
                room.add("stop with " + castle.service().site().peeks().size() + " places and "
                        + castle.service().visitors().size() + " in");
            }
        };
        visits = castle.bench(service, new Rail(), broken, asks);
        castle.stop();
        assertEquals(List.of("broken", "stop with 30 places and 0 in"), room);
        castle.stop();
        assertEquals(2, room.size(), "there is no castle to stop any more");
    }

    /** She is back in the Clubhouse in the middle of a tick: what was put away stays away. */
    @Test
    void whoeverGoesInTheMiddleOfATickTakesTheRestOfItWithThem() {
        CastleRoom ball = new CastleRoom() {
            @Override
            public void tick() {
                room.add("tick");
            }

            @Override
            public void stop() {
                room.add("stop");
            }
        };
        visits = castle.bench(service, new Rail(), ball);
        inTheClub(lilah);
        visit(lilah);
        castle.tick(service, p -> { });
        assertEquals(List.of("tick"), room);
        castle.tick(service, castle::sendBack);
        assertEquals(List.of("tick", "stop"), room, "the petals closed: nothing after that");
        castle.tick(service, p -> { });
        assertEquals(2, room.size());
        backInTheClub(lilah);
        // and one room that sends the last one home keeps the rooms after it quiet
        room.clear();
        CastleRoom door = new CastleRoom() {
            @Override
            public void tick() {
                castle.sendOut(id(lilah));
            }
        };
        visits = castle.bench(service, new Rail(), door, ball);
        visit(lilah);
        castle.tick(service, p -> { });
        assertEquals(List.of("stop"), room);
    }

    // ---- someone without a visit ------------------------------------------------------------------------------------------------

    private static Block block(int x, int y, int z) {
        World w = (World) Proxy.newProxyInstance(CastleVisitsTest.class.getClassLoader(), new Class<?>[]{World.class},
                (p, m, a) -> m.getName().equals("getName") ? FakeCastleHost.WORLD : null);
        return (Block) Proxy.newProxyInstance(CastleVisitsTest.class.getClassLoader(), new Class<?>[]{Block.class},
                (p, m, a) -> switch (m.getName()) {
                    case "getWorld" -> w;
                    case "getX" -> x;
                    case "getY" -> y;
                    case "getZ" -> z;
                    case "getType" -> Material.PINK_BED;
                    default -> null;
                });
    }

    private PlayerInteractEvent click(CastleTaps taps, Player p, Action a, Block b) {
        PlayerInteractEvent e = new PlayerInteractEvent(p, a, null, b, BlockFace.UP, EquipmentSlot.HAND);
        taps.clicked(e);
        return e;
    }

    /** /hcm games castle tp gives no session: the bed must not become Dad's spawn, nor a pot give up its flower. */
    @Test
    void somebodyWithoutAVisitUsesNoBlockHere() {
        CastleTaps taps = new CastleTaps(castle);
        List<String> tapped = new ArrayList<>();
        taps.answer(CastleSite.BED, tap -> tapped.add(tap.player().getName()));
        int x = CastleSettings.ORIGIN.get(0);
        int y = CastleSettings.ORIGIN.get(1);
        int z = CastleSettings.ORIGIN.get(2);
        Block bed = block(x + 14, y + 38, z + 25);
        assertEquals(Event.Result.DENY, click(taps, dad, Action.RIGHT_CLICK_BLOCK, bed).useInteractedBlock());
        Block pot = block(x + 37, y + 17, z + 53);
        assertEquals(Event.Result.DENY, click(taps, dad, Action.RIGHT_CLICK_BLOCK, pot).useInteractedBlock());
        assertNotEquals(Event.Result.DENY, click(taps, dad, Action.LEFT_CLICK_BLOCK, bed).useInteractedBlock());
        assertNotEquals(Event.Result.DENY, click(taps, dad, Action.RIGHT_CLICK_BLOCK, block(x - 3, y + 38, z + 25))
                .useInteractedBlock(), "beside the castle's box a block is a block");
        assertEquals(List.of(), tapped, "a tap is a visitor's");
        visit(lilah);
        assertEquals(Event.Result.DENY, click(taps, lilah, Action.RIGHT_CLICK_BLOCK, bed).useInteractedBlock());
        assertEquals(List.of("Lilah"), tapped);
    }
}
