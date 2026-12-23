package com.dierks.homecraft.games.trial;

import com.dierks.homecraft.games.gen.api.Palette;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a flyer is shown, tick by tick, with no server: a fake stage keeps every light that stands. Pinned here: the
 * next ring is always the one lit, the ring after it more quietly, and a flown one goes out; the arrow comes when the
 * next ring leaves the screen and goes when it is back; a missed ring stays the only one lit until they turn; each
 * flyer has their own; and nothing is left standing however a flight ends.
 */
class RingGuideTest {

    /** Three rings north to south, then the gold one off to the west. */
    private static final Course COURSE = new Course("fresh_rings", TrialKind.ELYTRA, "Sky Rings", Tier.EASY, "games",
            new Course.Spot(0, 200, 0, 0, 0),
            List.of(new Course.Mark(0, 200, 100, 7), new Course.Mark(0, 200, 200, 7), new Course.Mark(0, 200, 300, 7)),
            new Course.Mark(-100, 200, 300, 7), 100.0, 5, true, false, 1, null, new Course.Elytra(4, List.of(0), "GGG"));

    private static final class Stage implements RingGuide.Stage {
        final Set<Object> standing = new HashSet<>();
        final List<String> said = new ArrayList<>();
        final List<Player> riders = new ArrayList<>();
        boolean draws = true;
        Lamp next;
        Lamp after;
        Pointer arrow;

        final class Lamp implements RingGuide.Light {
            final RingWay.Hoop ring;
            final Point anchor;
            boolean up = true;
            boolean flared;
            int beats;
            boolean wide;
            List<Player> riding = List.of();

            Lamp(RingWay.Hoop ring, Point anchor) {
                this.ring = ring;
                this.anchor = anchor;
                standing.add(this);
            }

            @Override
            public boolean up() {
                return up;
            }

            @Override
            public void flare() {
                flared = true;
            }

            @Override
            public void beat(boolean wide) {
                beats++;
                this.wide = wide;
            }

            @Override
            public void share(List<Player> riding) {
                this.riding = List.copyOf(riding);
            }

            @Override
            public void remove() {
                standing.remove(this);
            }
        }

        final class Pointer implements RingGuide.Arrow {
            double steer = Double.NaN;
            boolean up = true;
            List<Player> riding = List.of();

            Pointer() {
                standing.add(this);
            }

            @Override
            public boolean up() {
                return up;
            }

            @Override
            public void point(double steer) {
                this.steer = steer;
            }

            @Override
            public void share(List<Player> riding) {
                this.riding = List.copyOf(riding);
            }

            @Override
            public void remove() {
                standing.remove(this);
                arrow = null;
            }
        }

        @Override
        public RingGuide.Light light(Player p, Point anchor, RingWay.Hoop ring, boolean isNext) {
            Lamp l = new Lamp(ring, anchor);
            if (isNext) {
                next = l;
            } else {
                after = l;
            }
            return l;
        }

        @Override
        public RingGuide.Arrow arrow(Player p) {
            return arrow = new Pointer();
        }

        @Override
        public void through(Player p) {
            said.add("through");
        }

        @Override
        public void past(Player p) {
            said.add("past");
        }

        @Override
        public void trail(Player p, Point eye, Point to) {
            said.add("trail");
        }

        @Override
        public void dust(Player p, RingWay.Hoop ring) {
            said.add("dust " + (int) ring.at().z());
        }

        @Override
        public boolean draws(Player p) {
            return draws;
        }

        @Override
        public double reach(Player p) {
            return 96;
        }

        @Override
        public List<Player> riding(Player p) {
            return riders;
        }
    }

    /** One flyer on the course, moved by hand. */
    private static final class Flyer {
        final World world;
        final UUID id = UUID.randomUUID();
        final TrialRun run;
        final Player player;
        final RingGuide guide;
        Location at;

        Flyer(RingGuide guide, Course course) {
            this.guide = guide;
            this.world = world("games");
            this.run = new TrialRun(id, course, false, 60);
            this.at = new Location(world, 0, 200, 0, 0, 0);
            this.player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                    (proxy, m, args) -> switch (m.getName()) {
                        case "getUniqueId" -> id;
                        case "getEyeLocation", "getLocation" -> at.clone();
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> id.hashCode();
                        default -> null;
                    });
        }

        void go() {
            run.phase = TrialRun.Phase.RUNNING;
            run.progress = new Progress(run.course, TimeTrials.point(at), 0);
        }

        /** Fly to ({@code x}, {@code z}) in steps of 1.5, looking along {@code yaw}. */
        void fly(double x, double z, float yaw) {
            double d = Math.hypot(x - at.getX(), z - at.getZ());
            int n = (int) Math.ceil(d / 1.5);
            double dx = (x - at.getX()) / Math.max(1, n);
            double dz = (z - at.getZ()) / Math.max(1, n);
            for (int i = 0; i < n; i++) {
                at = new Location(world, at.getX() + dx, 200, at.getZ() + dz, yaw, 0);
                for (Progress.Reached r : run.progress.move(TimeTrials.point(at), 0)) {
                    if (!r.finish()) {
                        guide.through(player);
                    }
                }
                tick();
            }
        }

        void look(float yaw, int ticks) {
            at.setYaw(yaw);
            for (int i = 0; i < ticks; i++) {
                tick();
            }
        }

        void tick() {
            guide.tick();
            guide.tick(player, run);
        }
    }

    private static World world(String name) {
        return (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
                (proxy, m, args) -> switch (m.getName()) {
                    case "getName" -> name;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> name.hashCode();
                    default -> null;
                });
    }

    private final Stage stage = new Stage();
    private final RingGuide guide = new RingGuide(stage);

    @Test
    void theLightIsAlwaysOnTheNextRingAndTheOneAfterIsMarkedToo() {
        Flyer f = new Flyer(guide, COURSE);
        f.tick();
        assertEquals(100, stage.next.ring.at().z(), "before Go already: the first ring");
        assertEquals(200, stage.after.ring.at().z());
        f.go();
        f.fly(0, 95, 0);
        Stage.Lamp first = stage.next;
        assertEquals(1, stage.said.stream().filter("through"::equals).count(), "one answer");
        assertEquals(200, stage.next.ring.at().z(), "the light jumped on");
        assertEquals(300, stage.after.ring.at().z());
        assertFalse(first.flared);
        f.fly(0, 294, 0);
        assertTrue(stage.next.ring.at().x() == -100 && stage.next.ring.yaw() == 90, "the gold ring, facing its flight");
        assertEquals(1, stage.standing.stream().filter(o -> o instanceof Stage.Lamp l && l.flared).count(),
                "the flown ring flares");
        f.look(90, RingGuide.FLARE_FOR + 1);
        assertEquals(Set.of(stage.next), stage.standing, "then goes out; no ring comes after the last");
        assertFalse(stage.said.contains("past"), "nothing was missed");
        f.fly(-93, 300, 90);
        assertTrue(f.run.progress.finished());
        assertEquals(Set.of(), stage.standing, "flown: every light is gone");
    }

    @Test
    void theArrowComesWhenTheRingLeavesTheScreenAndGoesWhenItIsBack() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.look(0, 20);
        assertNull(stage.arrow, "the ring is ahead: nothing in the way of it");
        f.look(-90, 2);
        assertNull(stage.arrow, "a quick glance aside: not yet");
        f.look(-90, 6);
        assertNotNull(stage.arrow);
        assertEquals(0, stage.arrow.steer, 1, "looking east, the ring south: turn right");
        assertTrue(stage.said.contains("trail"), "and a trail runs there");
        f.look(90, 4);
        assertEquals(180, Math.abs(stage.arrow.steer), 1, "looking west: turn left");
        f.look(0, 1);
        assertNull(stage.arrow, "back on the screen: gone at once, so it never points past the ring");
        stage.said.clear();
        f.look(0, 12);
        assertEquals(List.of(), stage.said, "and quiet again");
    }

    @Test
    void slidingOutOfSightAtTheRingItselfBringsNoArrow() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.at = new Location(f.world, 5, 200, 90, 0, 0);
        f.look(-70, 12);
        assertNull(stage.arrow, "they are at it");
    }

    @Test
    void aRingFlownPastIsSaidAndStaysTheOnlyOneLitUntilTheyTurn() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.fly(20, 100, 0);
        assertFalse(stage.said.contains("past"));
        f.fly(20, 150, 0);
        assertEquals(1, stage.said.stream().filter("past"::equals).count(), "told once");
        assertEquals(100, stage.next.ring.at().z(), "the missed one is still the next");
        assertFalse(stage.standing.contains(stage.after), "and no other light leads on");
        assertTrue(stage.next.beats > 0, "it beats");
        assertNotNull(stage.arrow, "and the arrow points back");
        f.fly(20, 115, 180);
        assertTrue(stage.standing.contains(stage.after), "turned back: as before");
        f.run.lastReset = 1;
        f.fly(0, 95, 160);
        assertEquals(200, stage.next.ring.at().z(), "through it after all");
    }

    @Test
    void putBackAtTheLastRingItAllStartsAfresh() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.fly(0, 100, 0);
        f.fly(40, 260, 0);
        assertTrue(stage.said.contains("past") && stage.arrow != null);
        f.run.suspended = true; // the game's own teleport is on its way
        f.tick();
        assertNull(stage.arrow, "nothing rides a player who is moved");
        f.at = new Location(f.world, 0, 200, 100, 0, 0);
        f.run.progress.jump(TimeTrials.point(f.at), 0);
        f.run.suspended = false;
        stage.said.clear();
        f.look(0, 20);
        assertEquals(200, stage.next.ring.at().z());
        assertTrue(stage.standing.contains(stage.after), "the ring after it is marked again");
        assertEquals(0, stage.next.beats, "and the next one stands still at its own size");
        assertEquals(Set.of(stage.next, stage.after), stage.standing);
        assertTrue(stage.next.anchor.distance(new Point(0, 200, 100)) < 96, "hung where they are");
        assertFalse(stage.said.contains("past"));
        assertNull(stage.arrow);
    }

    /** Put {@code f} back at ring 1, facing ring 2, by a teleport that lands between two ticks. */
    private static void landsBackAtRingOne(Flyer f) {
        f.at = new Location(f.world, 0, 200, 100, 0, 0);
        f.run.progress.jump(TimeTrials.point(f.at), 0);
        f.guide.moved(f.id);
    }

    @Test
    void putBackBetweenTwoTicksNobodyIsToldToTurnBack() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.fly(0, 160, 0); // 60 of the 100 blocks to ring 2, then a landing
        landsBackAtRingOne(f);
        f.look(0, 60);
        assertFalse(stage.said.contains("past"), "the jump back is no flight past the ring: " + stage.said);
        assertEquals(Set.of(stage.next, stage.after), stage.standing, "both rings are lit, no arrow");
        assertEquals(200, stage.next.ring.at().z());
        assertEquals(0, stage.next.beats);
        f.fly(0, 195, 0);
        assertEquals(300, stage.next.ring.at().z(), "and on it goes");
        assertFalse(stage.said.contains("past"));
    }

    @Test
    void aMissEndsWhenTheyArePutBackBetweenTwoTicks() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.fly(0, 100, 0);
        f.fly(40, 260, 0);
        assertTrue(stage.said.contains("past") && stage.arrow != null);
        landsBackAtRingOne(f);
        stage.said.clear();
        f.tick();
        assertEquals(Set.of(stage.next, stage.after), stage.standing, "at once: no arrow, both rings lit");
        f.look(0, 20);
        assertEquals(0, stage.next.beats, "the hoop beats no more");
        assertEquals(List.of(), stage.said);
        f.fly(20, 200, 0);
        f.fly(20, 250, 0);
        assertEquals(1, stage.said.stream().filter("past"::equals).count(), "a new miss is told again");
    }

    @Test
    void timeTrialsTellsTheGuideOfItsOwnTeleportAndOfAnyOther() {
        TimeTrials trials = new TimeTrials(null, stage);
        Flyer f = new Flyer(trials.ringGuide, COURSE);
        trials.replaceRun(f.run);
        f.go();
        f.fly(0, 160, 0);
        Location from = f.at;
        f.at = new Location(f.world, 0, 200, 100, 0, 0);
        f.run.expect = f.at; // sendBack, and its teleport landing before the guide's next tick
        f.run.suspended = true;
        trials.teleported(new PlayerTeleportEvent(f.player, from, f.at));
        assertFalse(f.run.suspended, "the run's own");
        f.look(0, 30);
        assertFalse(stage.said.contains("past"), "starts afresh: " + stage.said);
        assertEquals(Set.of(stage.next, stage.after), stage.standing);
    }

    @Test
    void theLightsFollowAFlyerWhoIsFarAwayAndComeBackWhenTheyAreLost() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.tick();
        f.fly(-300, 0, 90);
        assertTrue(stage.next.anchor.distance(new Point(-300, 200, 0)) <= 111, "near enough to be sent");
        assertEquals(100, stage.next.ring.at().z(), "still the ring where it is");
        assertTrue(stage.standing.size() <= 3, "the old lights went");
        Stage.Lamp was = stage.next;
        was.up = false; // its chunk went
        f.look(90, RingGuide.LOOK_EVERY * 3);
        assertTrue(stage.next != was && !stage.standing.contains(was) && stage.standing.contains(stage.next));
    }

    @Test
    void nothingStaysHoweverTheFlightEnds() {
        List<java.util.function.Consumer<Flyer>> ends = List.of(
                f -> guide.end(f.id), // leaving, a quit
                f -> guide.stop(), // a reload
                f -> {
                    f.run.phase = TrialRun.Phase.DONE;
                    f.tick();
                },
                f -> {
                    f.run.phase = TrialRun.Phase.PARKED; // a race's stand
                    f.tick();
                },
                f -> {
                    f.at = new Location(world("survival"), 0, 70, 0);
                    f.tick();
                });
        for (var end : ends) {
            Flyer f = new Flyer(guide, COURSE);
            f.go();
            f.fly(0, 100, 0);
            f.look(180, 10);
            assertTrue(stage.standing.size() >= 3 && stage.arrow != null, "lights and an arrow stand");
            end.accept(f);
            assertEquals(Set.of(), stage.standing, "nothing stands");
            assertEquals(0, guide.flights());
        }
    }

    @Test
    void anotherRunOfTheSamePlayerBeginsAtItsOwnFirstRing() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.fly(0, 200, 0);
        assertEquals(300, stage.next.ring.at().z());
        f.run.progress = new Progress(COURSE, TimeTrials.point(f.at), 0); // a warm-up lap round again
        f.tick();
        assertEquals(100, stage.next.ring.at().z());
        TrialRun other = new TrialRun(f.id, COURSE, false, 60); // a race's re-grid
        guide.tick(f.player, other);
        assertEquals(100, stage.next.ring.at().z());
        assertEquals(1, guide.flights());
        assertEquals(2, stage.standing.size());
    }

    @Test
    void eachFlyerHasTheirOwnAndARiderInTheirViewSharesIt() {
        Flyer a = new Flyer(guide, COURSE);
        Flyer b = new Flyer(guide, COURSE);
        a.go();
        b.go();
        a.tick();
        b.tick();
        a.fly(0, 100, 0);
        Stage.Lamp hers = stage.next;
        assertEquals(200, hers.ring.at().z());
        stage.riders.add(b.player);
        b.look(0, RingGuide.LOOK_EVERY);
        assertEquals(2, guide.flights());
        guide.end(b.id);
        assertTrue(stage.standing.contains(hers), "one flight's end leaves the other's lights");
        a.look(0, RingGuide.LOOK_EVERY);
        assertEquals(List.of(b.player), hers.riding, "who rides along sees what the flyer sees");
        while (guide.ticks() % RingGuide.LOOK_EVERY != 0) {
            a.tick(); // just looked after: the next time is far off
        }
        a.run.progress.reachNext(0);
        a.tick();
        assertEquals(300, stage.next.ring.at().z());
        assertEquals(List.of(b.player), stage.next.riding, "a new light at once, not at the next look");
        assertEquals(List.of(b.player), stage.after.riding);
        a.look(-90, RingGuide.SETTLE + 1);
        assertEquals(List.of(b.player), stage.arrow.riding, "and the arrow too");
        assertEquals(1, guide.flights());
    }

    @Test
    void aClientWithoutDisplaysHasDustAndAnArrowOnTheClockLine() {
        stage.draws = false;
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.look(-90, 12);
        assertEquals(Set.of(), stage.standing);
        assertTrue(stage.said.contains("dust 100"));
        assertEquals("&d&l→ ", guide.word(f.player));
        f.look(0, 12);
        assertEquals("", guide.word(f.player));
        stage.draws = true;
        f.look(-90, 12);
        assertEquals("", guide.word(f.player), "a Java client has the arrow itself");
    }

    @Test
    void aCommandTakesTheArrowOffForAWhile() {
        Flyer f = new Flyer(guide, COURSE);
        f.go();
        f.look(-90, 10);
        assertNotNull(stage.arrow);
        guide.quiet(f.id, 40);
        assertNull(stage.arrow, "they carry nothing while a command may move them");
        f.look(-90, 38);
        assertNull(stage.arrow);
        f.look(-90, 10);
        assertNotNull(stage.arrow, "and it is back");
    }

    @Test
    void theLightsAreOfNoColourARingIsBuiltIn() {
        List<String> rings = new ArrayList<>(Palette.RAINBOW);
        rings.addAll(List.of(Palette.FINISH, Palette.TOWER));
        for (Material m : List.of(LiveRingStage.NEXT, LiveRingStage.AFTER)) {
            assertFalse(rings.contains("minecraft:" + m.name().toLowerCase(Locale.ROOT)), m + " is a ring's own colour");
        }
        assertNotEquals(LiveRingStage.NEXT, LiveRingStage.AFTER);
    }

    @Test
    void onlyFlightsAreGuided() {
        for (TrialKind k : TrialKind.values()) {
            Course c = new Course("c", k, "C", Tier.EASY, "games", COURSE.start(), COURSE.checkpoints(), COURSE.finish(),
                    null, null, true, false, 1);
            assertEquals(k == TrialKind.ELYTRA, RingGuide.guides(new TrialRun(UUID.randomUUID(), c, false, 60)),
                    k + " (a hand-built elytra course too)");
        }
        TrialRun coming = new TrialRun(UUID.randomUUID(), COURSE, false, 60);
        coming.suspended = true;
        assertFalse(RingGuide.guides(coming), "still on the way to the start");
    }
}
