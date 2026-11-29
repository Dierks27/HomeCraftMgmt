package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.pack.BallArt;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.61.0, real ball-pit balls (the owner: "Is there any way we can recolor the balls so we don't have to use apples in
 * the ball pit? I ask because Lilah keeps asking if we can eat them."): every ball in the pit is one of HCM's seven
 * plastic balls, nothing in the pit is food or looks like it for a player with the pack or without, and {@link BallPit}
 * still scatters and rolls back each ball, its model and its stand-in together.
 */
class BallPitBallsTest {

    private static final Box BOX = ClubhouseSettings.defaults().box();

    /**
     * Food, and things a small child would take for it. {@code Material.isEdible()} needs a running server (it asks the
     * item registry), so the edible items are named here: everything vanilla eats or drinks, and a cake, a cookie or a
     * pie as well.
     */
    private static final Set<String> FOOD = Set.of("APPLE", "GOLDEN_APPLE", "ENCHANTED_GOLDEN_APPLE", "CHORUS_FRUIT",
            "COOKIE", "MELON_SLICE", "GLISTERING_MELON_SLICE", "SWEET_BERRIES", "GLOW_BERRIES", "BREAD", "CARROT",
            "GOLDEN_CARROT", "POTATO", "BAKED_POTATO", "POISONOUS_POTATO", "BEETROOT", "BEETROOT_SOUP",
            "MUSHROOM_STEW", "RABBIT_STEW", "SUSPICIOUS_STEW", "DRIED_KELP", "HONEY_BOTTLE", "PUMPKIN_PIE", "CAKE",
            "BEEF", "COOKED_BEEF", "PORKCHOP", "COOKED_PORKCHOP", "CHICKEN", "COOKED_CHICKEN", "MUTTON",
            "COOKED_MUTTON", "RABBIT", "COOKED_RABBIT", "COD", "COOKED_COD", "SALMON", "COOKED_SALMON",
            "TROPICAL_FISH", "PUFFERFISH", "ROTTEN_FLESH", "SPIDER_EYE", "MILK_BUCKET", "OMINOUS_BOTTLE", "POTION",
            "EGG", "SUGAR", "COCOA_BEANS", "MELON", "PUMPKIN");
    /** Round vanilla items that are no food: what a ball may be for a player without the pack. */
    private static final Set<Material> ROUND = Set.of(Material.FIREWORK_STAR, Material.SNOWBALL, Material.SLIME_BALL,
            Material.MAGMA_CREAM, Material.HEART_OF_THE_SEA, Material.ENDER_PEARL, Material.FIRE_CHARGE,
            Material.CLAY_BALL);

    private static List<ClubhousePlanner.Prop> balls() {
        return ClubhousePlanner.decor(BOX, ClubhousePlanner.Rooms.BOTH).stream()
                .filter(p -> p.key().startsWith("arcade.ball.")).toList();
    }

    @Test
    void everyBallIsAPlasticBallInEveryColour() {
        List<ClubhousePlanner.Prop> balls = balls();
        assertTrue(balls.size() >= 100, "still full: " + balls.size());
        Map<String, Integer> colours = new HashMap<>();
        for (ClubhousePlanner.Prop p : balls) {
            BallArt.Ball b = BallArt.named(p.what());
            assertNotNull(b, "one of HCM's balls: " + p);
            assertEquals(b.modelId(), p.what());
            assertEquals("ball", p.look(), "turned wholly to whoever looks: round from every side");
            assertFalse(p.block());
            colours.merge(b.colour(), 1, Integer::sum);
        }
        assertEquals(Set.of("red", "yellow", "blue", "green", "orange", "pink", "purple"), colours.keySet());
        for (Map.Entry<String, Integer> c : colours.entrySet()) {
            assertTrue(c.getValue() >= balls.size() / 7 - 6 && c.getValue() <= balls.size() / 7 + 6,
                    "every colour mixed in about evenly: " + colours);
        }
    }

    @Test
    void nothingInThePitIsFood() {
        assertTrue(ROUND.contains(BallArt.FALLBACK), "without the pack, a round thing: " + BallArt.FALLBACK);
        assertFalse(FOOD.contains(BallArt.FALLBACK.name()), "and never food");
        for (String what : ClubhousePlanner.BALLS) {
            assertFalse(FOOD.contains(what), what);
            assertNull(Material.matchMaterial(what), "a ball of the pack, not a vanilla item: " + what);
            assertNotNull(BallArt.named(what), what);
        }
        for (ClubhousePlanner.Prop p : balls()) {
            assertFalse(FOOD.contains(p.what().toUpperCase(java.util.Locale.ROOT)), "no food in the pit: " + p);
        }
        // the old pit's apples and chorus fruit are gone for good
        List<String> what = balls().stream().map(ClubhousePlanner.Prop::what).toList();
        assertFalse(what.contains("APPLE"));
        assertFalse(what.contains("CHORUS_FRUIT"));
    }

    // ---- moving them -----------------------------------------------------------------------------------------------

    /** A display that only notes where it was sent: an ItemDisplay as a proxy, no server. */
    private static final class Fake {
        final UUID id = UUID.randomUUID();
        final List<double[]> to = new ArrayList<>();
        int duration = -1;
        boolean valid = true;
        final ItemDisplay entity = (ItemDisplay) Proxy.newProxyInstance(ItemDisplay.class.getClassLoader(),
                new Class<?>[]{ItemDisplay.class}, (proxy, m, args) -> switch (m.getName()) {
                    case "getUniqueId" -> id;
                    case "isValid" -> valid;
                    case "setTeleportDuration" -> {
                        duration = (Integer) args[0];
                        yield null;
                    }
                    case "teleport" -> {
                        Location l = (Location) args[0];
                        to.add(new double[]{l.getX(), l.getY(), l.getZ()});
                        yield true;
                    }
                    case "getYaw", "getPitch" -> 0f;
                    case "hashCode" -> id.hashCode();
                    case "equals" -> proxy == args[0];
                    case "toString" -> "fake " + id;
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    @Test
    void aBallsModelAndItsStandInMoveTogether() {
        Fake model = new Fake();
        Fake plain = new Fake();
        Map<UUID, Entity> world = Map.of(model.id, model.entity, plain.id, plain.entity);
        ClubhousePlanner.Prop prop = balls().get(0);
        Map<UUID, BallPit.Ball> balls = BallPit.balls(List.of(new ClubDecor.Placed(prop, model.id, plain.id)));
        BallPit.Ball b = balls.get(model.id);
        assertEquals(plain.id, b.plain(), "the stand-in rides with its ball");
        assertEquals(prop.sx() / 2.0, b.r(), 1e-9);
        Box pit = ClubhousePlanner.ballPitInside(BOX);
        double[] to = BallPit.pushed(pit, b.r(), b.x(), b.y(), b.z(), b.x() - 0.4, b.z(), 0.3, 0.5);
        assertNotNull(to, "a body beside it pushes it");
        assertTrue(BallPit.move(world::get, null, b, to[0], to[1], to[2], BallPit.PUSH_TICKS));
        for (Fake f : List.of(model, plain)) {
            assertEquals(1, f.to.size());
            assertEquals(to[0], f.to.get(0)[0], 1e-9);
            assertEquals(to[1], f.to.get(0)[1], 1e-9);
            assertEquals(to[2], f.to.get(0)[2], 1e-9);
            assertEquals(BallPit.PUSH_TICKS, f.duration, "slid there, not jumped");
        }
        // and it rolls back to its place, both of them
        assertTrue(BallPit.move(world::get, null, b, b.x(), b.y(), b.z(), BallPit.BACK_TICKS));
        for (Fake f : List.of(model, plain)) {
            assertEquals(2, f.to.size());
            assertEquals(prop.x(), f.to.get(1)[0], 1e-9);
            assertEquals(prop.y(), f.to.get(1)[1], 1e-9);
            assertEquals(prop.z(), f.to.get(1)[2], 1e-9);
            assertEquals(BallPit.BACK_TICKS, f.duration);
        }
        assertTrue(to[0] > b.x(), "pushed away from the body on its west");
    }

    @Test
    void aBallWithAMissingDisplayStillMovesWhatIsThere() {
        Fake model = new Fake();
        Fake plain = new Fake();
        plain.valid = false;
        Map<UUID, Entity> world = new HashMap<>(Map.of(model.id, model.entity, plain.id, plain.entity));
        BallPit.Ball b = new BallPit.Ball(model.id, plain.id, 1, 2, 3, 0.25);
        assertTrue(BallPit.move(world::get, null, b, 1.1, 2, 3, 4));
        assertEquals(1, model.to.size());
        assertEquals(0, plain.to.size(), "a gone display isn't moved");
        world.clear();
        assertFalse(BallPit.move(world::get, null, b, 1.1, 2, 3, 4), "neither there: not counted as a move");
        assertFalse(BallPit.move(world::get, null, null, 1, 2, 3, 4));
        // a plain decoration (no stand-in) moves as before
        Fake only = new Fake();
        assertTrue(BallPit.move(Map.<UUID, Entity>of(only.id, only.entity)::get, null,
                new BallPit.Ball(only.id, null, 0, 0, 0, 0.25), 0.5, 0, 0, 4));
        assertEquals(1, only.to.size());
    }

    @Test
    void theCostStaysWhereItWas() {
        assertEquals(24, BallPit.MOVES, "at most 24 balls a tick, however many displays a ball has");
        assertEquals(8.0, BallPit.NEAR, "only with a player near");
        Set<UUID> ids = new HashSet<>();
        List<ClubDecor.Placed> placed = new ArrayList<>();
        for (ClubhousePlanner.Prop p : balls()) {
            UUID a = UUID.randomUUID();
            UUID c = UUID.randomUUID();
            ids.add(a);
            placed.add(new ClubDecor.Placed(p, a, c));
        }
        Map<UUID, BallPit.Ball> balls = BallPit.balls(placed);
        assertEquals(ids, balls.keySet(), "one ball each, by its own display");
    }
}
