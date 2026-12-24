package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Cell;
import com.dierks.homecraft.games.castle.CastleSite.Peek;
import com.dierks.homecraft.games.castle.CastleSite.PeekPlace;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.castle.CastleWalk.Stand;
import com.dierks.homecraft.games.gen.api.BlockOp;
import com.dierks.homecraft.games.gen.api.Box;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rosebell Castle on paper: pinned by its hash; every block a block of this API, written with its whole state and
 * inside the box; and walked, as a four-year-old would walk it, without a jump: from where she arrives to every room,
 * the bed, both home doors, every stool, dance tile, flower bed, gift place and beside every one of the thirty places
 * to look in, and back again from anywhere she can get to. Nobody can walk or hop past the hedge, no floor is dark, the
 * castle is seen from the arrival spot, and the hostess's ways stay on level floor.
 */
class CastlePlannerTest {

    private static final Box BOX = CastleSettings.defaults().box();
    private static final CastleSite SITE = CastlePlanner.plan(BOX);
    private static final CastleBuilder DRAWN = CastlePlanner.drawn(BOX);
    private static final Map<Cell, String> BLOCKS = SITE.blocks();

    // ---- the plan ------------------------------------------------------------------------------------------------

    @Test
    void theGoldenHashPinsTheCastle() {
        assertEquals("d95b987e1c5d", SITE.plan().hash(), "the castle is pinned: a change is a decision (and, once it has"
                + " shipped, a new CastlePlanner.ALGO)");
        assertEquals(5, CastlePlanner.ALGO, "0.70.0 shipped 1 (9b1a2e566ab4), 0.75.2 shipped 4 (4f7c98b4df5a)");
        assertEquals(SITE.plan().hash(), CastlePlanner.plan(BOX).plan().hash(), "the same box, the same castle");
        assertEquals(CastlePlanner.SLOT, SITE.plan().slot());
        assertEquals(List.of(80, 64, 96), List.of(BOX.sizeX(), BOX.sizeY(), BOX.sizeZ()));
        Box moved = BOX.translate(32, 8, -16);
        CastleSite there = CastlePlanner.plan(moved);
        assertNotEquals(SITE.plan().hash(), there.plan().hash(), "a hash names the blocks where they stand");
        assertEquals(SITE.plan().ops().size(), there.plan().ops().size(), "the same castle, moved");
        assertEquals(SITE.arrival(0).x() + 32, there.arrival(0).x(), "and its places with it");
        assertTrue(SITE.plan().ops().size() < 60_000, "a build of a few minutes at most: " + SITE.plan().ops().size());
        assertThrows(IllegalArgumentException.class, () -> CastlePlanner.plan(null));
        assertThrows(IllegalArgumentException.class, () -> CastlePlanner.plan(Box.sized(0, 64, 0, 64, 64, 96)));
    }

    /** Which properties a block's whole state has, for every kind the castle is built of that has any. */
    private static final Map<String, String> PROPERTIES = Map.ofEntries(Map.entry("_stairs", "facing,half,shape,waterlogged"),
            Map.entry("_slab", "type,waterlogged"), Map.entry("_fence", "east,north,south,waterlogged,west"),
            Map.entry("_pane", "east,north,south,waterlogged,west"), Map.entry("_leaves", "distance,persistent,waterlogged"),
            Map.entry("_log", "axis"), Map.entry("_wood", "axis"), Map.entry("quartz_pillar", "axis"),
            Map.entry("_froglight", "axis"), Map.entry("hay_block", "axis"), Map.entry("grass_block", "snowy"),
            Map.entry("barrier", "waterlogged"), Map.entry("light", "level,waterlogged"),
            Map.entry("iron_chain", "axis,waterlogged"), Map.entry("lightning_rod", "facing,powered,waterlogged"),
            Map.entry("lantern", "hanging,waterlogged"), Map.entry("_candle", "candles,lit,waterlogged"),
            Map.entry("_wall_banner", "facing"), Map.entry("_petals", "facing,flower_amount"),
            Map.entry("wildflowers", "facing,flower_amount"), Map.entry("_door", "facing,half,hinge,open,powered"),
            Map.entry("_bed", "facing,occupied,part"), Map.entry("bell", "attachment,facing,powered"),
            Map.entry("lectern", "facing,has_book,powered"), Map.entry("end_rod", "facing"),
            Map.entry("chiseled_bookshelf", "facing,slot_0_occupied,slot_1_occupied,slot_2_occupied,slot_3_occupied,"
                    + "slot_4_occupied,slot_5_occupied"), Map.entry("decorated_pot", "cracked,facing,waterlogged"),
            Map.entry("chest", "facing,type,waterlogged"), Map.entry("_shulker_box", "facing"));

    @Test
    void everyBlockIsABlockOfThisApiWrittenWithItsWholeState() {
        for (String state : SITE.plan().palette()) {
            assertTrue(state.startsWith("minecraft:"), state);
            String id = CastleBuilder.id(state).substring("minecraft:".length());
            assertNotNull(Material.getMaterial(id.toUpperCase(Locale.ROOT)), "a block of this API: " + state);
            String want = "";
            for (Map.Entry<String, String> e : PROPERTIES.entrySet()) {
                if (e.getKey().startsWith("_") ? id.endsWith(e.getKey()) : id.equals(e.getKey())
                        || id.equals("waxed_" + e.getKey())) {
                    want = e.getValue();
                }
            }
            String has = !state.contains("[") ? "" : Arrays.stream(state.substring(state.indexOf('[') + 1,
                    state.length() - 1).split(",")).map(kv -> kv.substring(0, kv.indexOf('='))).sorted()
                    .collect(Collectors.joining(","));
            assertEquals(want, has, "the whole state is written: " + state);
            if (id.endsWith("_leaves")) {
                assertTrue(state.contains("persistent=true"), "leaves that never wither: " + state);
            }
            assertFalse(id.contains("sand") || id.contains("gravel") || id.contains("concrete_powder"),
                    "nothing that falls: " + state);
            assertNotEquals("water", id, "water only in half slabs, where it can't run");
        }
    }

    @Test
    void everyBlockIsInsideTheBoxOnceAndEveryPlaceToo() {
        Set<Cell> seen = new HashSet<>();
        for (BlockOp op : SITE.plan().ops()) {
            assertTrue(BOX.contains(op.x(), op.y(), op.z()), "inside the box: " + op);
            assertTrue(seen.add(new Cell(op.x(), op.y(), op.z())), "once: " + op);
        }
        for (Cell c : SITE.taps().keySet()) {
            assertTrue(BOX.contains(c.x(), c.y(), c.z()), "a tap inside the box: " + c);
            assertNotNull(BLOCKS.get(c), "a tap is on a real block (an unseen barrier will do): " + c + " "
                    + SITE.taps().get(c));
        }
        List<Spot> spots = new ArrayList<>(SITE.arrivals());
        SITE.ways().forEach(spots::addAll);
        spots.addAll(SITE.roses());
        SITE.spotNames().forEach(n -> spots.add(SITE.spot(n)));
        for (Spot s : spots) {
            assertTrue(BOX.contains(s.x(), s.y(), s.z()), "a place inside the box: " + s);
        }
    }

    /**
     * Whatever needs something under or over it has it, as the game asks: nothing hangs in mid-air, and nothing pops off
     * as an item when a block beside it changes.
     */
    @Test
    void whatHangsHangsFromSomethingAndWhatGrowsStandsOnWhatItLivesOn() {
        Set<String> earth = Set.of("grass_block", "moss_block", "coarse_dirt", "dirt");
        int lanterns = 0;
        int plants = 0;
        for (int x = 0; x < CastlePlanner.SIZE_X; x++) {
            for (int z = 0; z < CastlePlanner.SIZE_Z; z++) {
                for (int y = 1; y < CastlePlanner.SIZE_Y - 1; y++) {
                    String s = DRAWN.get(x, y, z);
                    if (s == null) {
                        continue;
                    }
                    String id = CastleBuilder.id(s);
                    String at = s + " at " + x + "," + y + "," + z;
                    String over = DRAWN.get(x, y + 1, z);
                    String under = DRAWN.get(x, y - 1, z);
                    if ("true".equals(CastleBuilder.prop(s, "hanging")) || id.equals("iron_chain")) {
                        assertTrue(CastleBlocks.full(over) || over != null && (over.startsWith("iron_chain")
                                || CastleBuilder.id(over).endsWith("_fence") || "bottom".equals(CastleBuilder.prop(over, "half"))
                                || "bottom".equals(CastleBuilder.prop(over, "type"))), at + " hangs from " + over);
                        lanterns++;
                    } else if (id.equals("spore_blossom")) {
                        assertTrue(CastleBlocks.full(over), at + " hangs from " + over);
                    } else if (id.equals("lantern")) {
                        assertTrue(CastleBlocks.full(under) || under != null && CastleBuilder.id(under).endsWith("_fence"),
                                at + " stands on " + under);
                    } else if (id.equals("flowering_azalea") || id.equals("short_grass") || id.equals("pink_petals")
                            || id.equals("wildflowers") || id.endsWith("_tulip") && !id.startsWith("potted_")
                            || Set.of("allium", "azure_bluet", "oxeye_daisy", "lily_of_the_valley").contains(id)) {
                        assertTrue(under != null && earth.contains(CastleBuilder.id(under)), at + " grows on " + under);
                        plants++;
                    } else if (id.startsWith("potted_") || id.endsWith("candle") || id.endsWith("_carpet")) {
                        assertNotNull(under, at + " stands on nothing");
                    }
                }
            }
        }
        assertTrue(lanterns > 40 && plants > 300, lanterns + " that hang, " + plants + " that grow");
    }

    /** What looks like a place to look in is one: the five kinds of block stand nowhere else. */
    @Test
    void thirtyPeekPlacesSixOfEachAndNoneOfTheirBlocksAnywhereElse() {
        assertEquals(30, SITE.peeks().size());
        Map<Peek, Integer> kinds = new TreeMap<>();
        Map<Area, Integer> areas = new TreeMap<>();
        for (PeekPlace p : SITE.peeks()) {
            kinds.merge(p.kind(), 1, Integer::sum);
            areas.merge(p.area(), 1, Integer::sum);
            assertEquals("minecraft:" + p.kind().block(), CastleBuilder.id(BLOCKS.get(p.at())), "its block: " + p);
            assertEquals(p.area(), SITE.area(p.at().x() + 0.5, p.at().y(), p.at().z() + 0.5), "in its part: " + p);
        }
        assertEquals(Map.of(Peek.BUSH, 6, Peek.CASE, 6, Peek.VASE, 6, Peek.HAT_BOX, 6, Peek.CHEST, 6), kinds);
        assertEquals(Map.of(Area.HALL, 5, Area.TEA_ROOM, 5, Area.BALLROOM, 5, Area.GALLERY, 5, Area.TOWER_ROOM, 4,
                Area.GARDEN, 6), areas);
        Set<String> theirs = Arrays.stream(Peek.values()).map(p -> "minecraft:" + p.block()).collect(Collectors.toSet());
        long all = BLOCKS.values().stream().filter(s -> theirs.contains(CastleBuilder.id(s))).count();
        assertEquals(30, all, "none of the five blocks stands anywhere else");
        for (PeekPlace p : SITE.peeks()) {
            if (p.kind() == Peek.HAT_BOX || p.kind() == Peek.CHEST) {
                assertNull(BLOCKS.get(new Cell(p.at().x(), p.at().y() + 1, p.at().z())), "room for the lid of " + p);
            }
        }
    }

    @Test
    void everyTapHasItsOwnMeaningAndTheNumbersAddUp() {
        Map<String, Integer> n = new TreeMap<>();
        for (String key : SITE.taps().values()) {
            n.merge(key.contains(":") ? key.substring(0, key.indexOf(':') + 1) : key, 1, Integer::sum);
        }
        assertEquals(42, n.remove(CastleSite.BENCH), "somewhere to sit in every room but the stair");
        assertEquals(42, SITE.benches().size());
        assertEquals(Map.of(CastleSite.HOME, 8, CastleSite.BED, 6, CastleSite.BELL, 1, CastleSite.PEDESTAL, 2,
                CastleSite.TABLE, 21, CastleSite.FOOD, 8, CastleSite.SEAT, 6, CastleSite.PEEK, 30, CastleSite.FLOWER, 30,
                CastleSite.GARDEN, 2 * (7 * 11 - 15 + 4)), n);
        assertEquals(6, SITE.tips().size(), "a flag for every tower");
        assertEquals(6, SITE.stools().size());
        assertEquals(8, SITE.foods().size());
        assertEquals(9, SITE.tiles().size());
        assertEquals(3, SITE.frogs().size());
        assertEquals(30, new HashSet<>(SITE.flowers()).size());
        assertEquals(5, new HashSet<>(SITE.gifts()).size());
        assertEquals(3, SITE.roses().size());
        assertEquals(EveningRules.GOLD, new HashSet<>(SITE.bushes()).size());
        for (Spot s : SITE.bushes()) {
            Cell c = new Cell((int) Math.floor(s.x()), (int) s.y(), (int) Math.floor(s.z()));
            assertNull(BLOCKS.get(c), "nothing grows where a golden bush comes: " + c + " " + BLOCKS.get(c));
            assertTrue(walked(c.x() - BOX.minX(), c.z() - BOX.minZ(), CastlePlanner.FEET), "and it can be walked to: " + c);
        }
        for (Spot s : SITE.friends()) {
            assertTrue(BOX.contains(s.x(), s.y(), s.z()) && s.from(SITE.spot("balcony")) > 6);
            for (int i = 0; i < 18; i++) {
                Cell c = new Cell((int) Math.floor(s.x()) + i % 3 - 1, (int) s.y() - 1 + i / 9, (int) Math.floor(s.z()) + i / 3 % 3 - 1);
                assertNull(BLOCKS.get(c), "the animals' clouds are in the open air: " + c + " " + BLOCKS.get(c));
            }
        }
        for (Spot s : SITE.friends()) {
            Cell c = new Cell((int) Math.floor(s.x()), (int) Math.floor(s.y()) + 1, (int) Math.floor(s.z()));
            assertEquals("minecraft:" + CastleBlocks.LIGHT, BLOCKS.get(c), "they are seen at night: " + c);
        }
        for (Cell c : SITE.foods()) {
            assertEquals("minecraft:" + CastleBlocks.BARRIER, BLOCKS.get(c), "an unseen cell over the sideboard");
        }
        assertNull(SITE.tap(BOX.minX(), BOX.minY(), BOX.minZ()));
    }

    // ---- walking ---------------------------------------------------------------------------------------------------

    private static int ox(double x) {
        return (int) Math.floor(x) - BOX.minX();
    }

    private static int oz(double z) {
        return (int) Math.floor(z) - BOX.minZ();
    }

    private static boolean walked(int x, int z, double feet) {
        for (Stand s : SITE.reach()) {
            if (s.x() == x && s.z() == z && Math.abs(s.y() - feet) < 0.1) {
                return true;
            }
        }
        return false;
    }

    private static boolean beside(int x, int z, double feet) {
        return walked(x + 1, z, feet) || walked(x - 1, z, feet) || walked(x, z + 1, feet) || walked(x, z - 1, feet);
    }

    @Test
    void everyRoomIsWalkedToWithoutAJump() {
        for (Spot s : SITE.arrivals()) {
            assertTrue(walked(ox(s.x()), oz(s.z()), s.y() - BOX.minY()), "an arrival spot: " + s);
            assertEquals(180, s.yaw(), "facing the castle");
        }
        for (String name : List.of("hall", "tea_room", "ballroom", "gallery", "tower_room", "balcony", "unicorn",
                "waltz")) {
            Spot s = SITE.spot(name);
            assertNotNull(s, name);
            assertTrue(walked(ox(s.x()), oz(s.z()), s.y() - BOX.minY()), "she walks to: " + name);
        }
        int b = BOX.minY();
        for (CastleSite.Seat s : SITE.stools()) {
            assertTrue(beside(s.at().x() - BOX.minX(), s.at().z() - BOX.minZ(), 16), "beside a stool: " + s);
        }
        for (Cell t : SITE.tiles()) {
            for (int i = 0; i < 9; i++) {
                assertTrue(walked(t.x() - BOX.minX() + i % 3, t.z() - BOX.minZ() + i / 3, 16), "a dance tile: " + t);
            }
        }
        for (Cell c : SITE.flowers()) {
            assertTrue(walked(c.x() - BOX.minX(), c.z() - BOX.minZ(), 16), "a flower bed: " + c);
        }
        for (Cell c : SITE.gifts()) {
            assertNull(BLOCKS.get(c), "room for a gift: " + c);
            assertTrue(walked(c.x() - BOX.minX(), c.z() - BOX.minZ(), c.y() - b), "a gift's place: " + c);
        }
        Cell box = SITE.cell("gift_box");
        assertTrue(walked(box.x() - BOX.minX(), box.z() - BOX.minZ(), box.y() - b), "the gift box's place");
        for (PeekPlace p : SITE.peeks()) {
            assertTrue(beside(p.at().x() - BOX.minX(), p.at().z() - BOX.minZ(), p.at().y() - b), "beside " + p);
        }
        for (Cell c : SITE.foods()) {
            assertTrue(walked(c.x() - BOX.minX() + 1, c.z() - BOX.minZ(), 16), "in front of a food: " + c);
        }
        for (Map.Entry<Cell, String> e : SITE.taps().entrySet()) {
            if (Set.of(CastleSite.HOME, CastleSite.BED, CastleSite.BELL, CastleSite.PEDESTAL, CastleSite.TABLE)
                    .contains(e.getValue())) {
                Cell c = e.getKey();
                boolean near = false;
                for (Stand s : SITE.reach()) {
                    near |= Math.hypot(s.x() - (c.x() - BOX.minX()), s.z() - (c.z() - BOX.minZ())) <= 2.9
                            && Math.abs(s.y() - (c.y() - b)) <= 2;
                }
                assertTrue(near, "in arm's reach: " + e);
            }
        }
    }

    @Test
    void fromAnywhereSheCanGetToSheCanWalkBack() {
        Set<Stand> stuck = new HashSet<>(SITE.reach());
        stuck.removeAll(SITE.walk().back(new Stand(40, 87, 16)));
        assertEquals(Set.of(), stuck, "no way in without a way out");
        assertTrue(SITE.reach().size() > 4_500, "the garden and seven floors: " + SITE.reach().size());
    }

    /** Neither a walk nor any number of jumps leads past the hedge, onto a roof, or over the balcony's rail. */
    @Test
    void nobodyGetsPastTheHedgeOrOntoARoof() {
        Map<Integer, Integer> heights = new TreeMap<>();
        for (int x = 0; x < CastlePlanner.SIZE_X; x++) {
            for (int z = 0; z < CastlePlanner.SIZE_Z; z++) {
                boolean out = CastlePlanner.oval(x, z) > 1 || CastlePlanner.rim(x, z);
                for (double f : SITE.walk().hopped(x, z)) {
                    assertFalse(out, "outside the hedge: " + x + "," + f + "," + z);
                    heights.merge((int) f, 1, Integer::sum);
                    Area a = CastlePlanner.area(x + 0.5, f, z + 0.5);
                    double most = a == Area.GALLERY ? 32 : a == Area.TOWER_ROOM ? 41 : a == Area.STAIR ? 38 : 21;
                    assertTrue(f <= most, "as high as the furniture, no higher: " + x + "," + f + "," + z + " " + a);
                }
                if (CastlePlanner.rim(x, z)) {
                    for (int y = 17; y <= 19; y++) {
                        assertEquals("barrier[waterlogged=false]", DRAWN.get(x, y, z), "the unseen wall has no gap at " + x
                                + "," + y + "," + z);
                    }
                }
            }
        }
        for (int x = 17; x <= 23; x++) { // the balcony is railed to over a jump's height, all round
            for (int z = 38; z <= 40; z++) {
                if (x == 17 || x == 23 || z == 40) {
                    for (int y = 38; y <= 41; y++) {
                        assertNotNull(DRAWN.get(x, y, z), "the rail at " + x + "," + y + "," + z);
                    }
                }
            }
        }
        assertTrue(SITE.mayStand(BOX.minX() + 40.5, BOX.minY() + 16, BOX.minZ() + 87.5), "the plaza is a floor");
        assertTrue(SITE.mayStand(BOX.minX() + 23.5, BOX.minY() + 17, BOX.minZ() + 44.5), "so is the tea table's top");
        assertTrue(SITE.mayStand(BOX.minX() + 22.5, BOX.minY() + 38, BOX.minZ() + 26), "beside the rail round the stair");
        assertTrue(SITE.mayStand(BOX.minX() + 37.5, BOX.minY() + 17.5, BOX.minZ() + 63.5), "balancing on the bridge's rail");
        assertTrue(SITE.mayStand(BOX.minX() + 48, BOX.minY() + 16, BOX.minZ() + 82.3), "in the pink door");
        assertFalse(SITE.mayStand(BOX.minX() + 26.5, BOX.minY() + 26, BOX.minZ() + 35.5), "the tea room's battlements");
        assertFalse(SITE.mayStand(BOX.minX() + 29.5, BOX.minY() + 35, BOX.minZ() + 32.5), "the passage's roof");
        assertFalse(SITE.mayStand(BOX.minX() + 60.5, BOX.minY() + 31, BOX.minZ() + 52.9), "the ballroom's");
        assertFalse(SITE.mayStand(BOX.minX() + 60.5, BOX.minY() + 21, BOX.minZ() + 72.5), "the stable's");
        assertFalse(SITE.mayStand(BOX.minX() + 40.5, BOX.minY() + 44, BOX.minZ() + 42.5), "the hall's roof is not");
        assertFalse(SITE.mayStand(BOX.minX() + 31.5, BOX.minY() + 36, BOX.minZ() + 40.5), "nor the battlements");
        assertFalse(SITE.mayStand(BOX.minX() + 0.5, BOX.minY() + 16, BOX.minZ() + 0.5), "nor the sky beside the island");
    }

    // ---- light, sight, level ways ------------------------------------------------------------------------------------------

    @Test
    void noFloorIsDark() {
        byte[] light = DRAWN.blockLight();
        for (Stand s : SITE.reach()) {
            assertTrue(CastlePlanner.brightness(DRAWN, light, s) >= CastlePlanner.wanted(s), "too dark at " + s + ": "
                    + CastlePlanner.brightness(DRAWN, light, s) + " of " + CastlePlanner.wanted(s));
        }
        assertEquals(8, CastlePlanner.LIT_IN);
        assertEquals(4, CastlePlanner.LIT_OUT);
    }

    /** Whether an eye sees a point: nothing but glass, rails and unseen blocks on the line between them. */
    private static boolean sees(double[] a, double[] c) {
        double far = Math.sqrt(Math.pow(c[0] - a[0], 2) + Math.pow(c[1] - a[1], 2) + Math.pow(c[2] - a[2], 2));
        int n = (int) (far * 16);
        for (int i = 1; i < n; i++) {
            double t = (double) i / n;
            if ((1 - t) * far < 1.2) {
                return true;
            }
            String s = DRAWN.get((int) Math.floor(a[0] + (c[0] - a[0]) * t), (int) Math.floor(a[1] + (c[1] - a[1]) * t),
                    (int) Math.floor(a[2] + (c[2] - a[2]) * t));
            if (CastleBlocks.opaque(s)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void theCastleIsSeenFromTheArrivalSpotAndTheGardenFromTheBalcony() {
        double[] eye = {40.5, 17.62, 87.5};
        assertTrue(sees(eye, new double[]{20.5, 60.5, 28.5}), "the great tower's golden ball");
        assertTrue(sees(eye, new double[]{20.5, 39.5, 40.5}), "its balcony");
        assertTrue(sees(eye, new double[]{40.5, 21.5, 30.9}), "the rose window, straight through the gate");
        assertTrue(sees(eye, new double[]{47.9, 17, 82.9}), "the pink door home");
        double[] balcony = {20.5, 39.62, 39.6};
        assertTrue(sees(balcony, new double[]{40.5, 17, 86}), "from the balcony, the plaza");
    }

    @Test
    void theHostesssWaysAndTheWaltzRingAreLevelAndClear() {
        assertEquals(4, SITE.ways().size());
        for (List<Spot> way : SITE.ways()) {
            for (int i = 0; i + 1 < way.size(); i++) {
                Spot a = way.get(i);
                Spot c = way.get(i + 1);
                assertTrue(SITE.walk().level(a.x() - BOX.minX(), a.z() - BOX.minZ(), c.x() - BOX.minX(),
                        c.z() - BOX.minZ(), 16, 0.35), "clear for her: " + a + " to " + c);
            }
        }
        for (int d = 0; d < 360; d++) {
            double x = 57.5 + 6.4 * Math.cos(Math.toRadians(d));
            double z = 40.5 + 6.4 * Math.sin(Math.toRadians(d));
            assertTrue(SITE.walk().level(x, z, x, z, 16, 0.3), "the waltz ring at " + d);
        }
    }

    /** No outdoor flower or lamp hides a place to tap, and every stair climbs in half steps only. */
    @Test
    void theWindingStairRisesInHalfStepsOnItsOuterLane() {
        double last = 0;
        int steps = 0;
        double start = Math.atan2(4, 7);
        for (int k = 0; k <= 720 * 2; k++) {
            double a = start + Math.toRadians(k / 2.0);
            int dx = (int) Math.round(5.9 * Math.cos(a));
            int dz = (int) Math.round(5.9 * Math.sin(a));
            List<Double> hs = CastlePlanner.winding(dx, dz);
            if (hs.isEmpty()) {
                continue;
            }
            double best = 99;
            for (double h : hs) {
                if (Math.abs(h - last) < Math.abs(best - last)) {
                    best = h;
                }
            }
            assertTrue(Math.abs(best - last) <= 0.5 + 1e-9, "never more than half a block: " + last + " to " + best);
            steps += best > last ? 1 : 0;
            last = best;
        }
        assertEquals(22, last, "two turns, eleven blocks each");
        assertTrue(steps >= 40, steps + " half steps");
        assertEquals(new TreeSet<>(Set.of(0.0, 11.0, 22.0)), new TreeSet<>(CastlePlanner.winding(6, 3)),
                "level landings at the doors");
    }
}
