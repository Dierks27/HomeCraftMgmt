package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.food.FoodTag;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.63.0, the six crops ({@link Crop}) against the Kitchen's contract ({@link FoodTag}): the same ids in the same order,
 * seeds ids by {@link FoodTag#seedsOf}, short English names, one vanilla base each that no two share, that neither the
 * market (by type) nor a Kitchen recipe (plain) takes, and (for the seeds) no two look alike; tomatoes, lettuce, corn
 * and strawberries eaten raw, rice and chilis not; and a stand-in look for every stage.
 */
class CropTest {

    /** What the market's catalog buys and sells by type (a crop on one of these would sell as it). */
    private static final Set<Material> MARKET = Set.of(Material.WHEAT, Material.CARROT, Material.POTATO);
    /**
     * What the Kitchen's recipes take plain, or its own dishes are made of, as its branch has them (its
     * {@code FoodCatalogTest} checks the real list after the merge): a produce base must be none of these, or the
     * recipe book could fill a tomato where an apple goes.
     */
    private static final Set<Material> KITCHEN_PLAIN = Set.of(Material.APPLE, Material.SWEET_BERRIES, Material.SUGAR,
            Material.GOLDEN_CARROT, Material.GLOW_BERRIES, Material.WHEAT, Material.CARROT, Material.RED_DYE,
            Material.BROWN_DYE, Material.HONEYCOMB, Material.SNOWBALL, Material.COCOA_BEANS, Material.EGG,
            Material.DRIED_KELP, Material.BONE_MEAL, Material.MAGMA_CREAM, Material.CLAY_BALL);
    private static final Pattern BLOCK = Pattern.compile("minecraft:[a-z_]+(\\[[a-z_]+=[a-z0-9_]+(,[a-z_]+=[a-z0-9_]+)*\\])?");

    @Test
    void theContractsIdsInItsOrder() {
        assertEquals(FoodTag.PRODUCE, Crop.ids());
        for (Crop c : Crop.values()) {
            assertEquals(FoodTag.seedsOf(c.id()), c.seedsId());
            assertSame(c, Crop.of(c.id()));
            assertSame(c, Crop.of(c.seedsId()));
            assertSame(c, Crop.byProduce(c.id()));
            assertSame(c, Crop.bySeeds(c.seedsId()));
            assertNull(Crop.byProduce(c.seedsId()), "a seed is not produce");
            assertNull(Crop.bySeeds(c.id()), "produce is not a seed");
        }
        assertNull(Crop.of("dragonfruit"));
        assertNull(Crop.of(null));
        assertEquals("chili_pepper_seeds", Crop.CHILI_PEPPER.seedsId());
    }

    @Test
    void shortEnglishNames() {
        assertEquals(List.of("Tomato", "Lettuce", "Corn", "Rice", "Strawberry", "Chili Pepper"),
                java.util.Arrays.stream(Crop.values()).map(Crop::displayName).toList());
        assertEquals("Tomato Seeds", Crop.TOMATO.seedsName());
    }

    @Test
    void basesVanillaDoesNothingWith() {
        // The owner, of JEI: "since we use a honey jar for the jam, all the recipes that show the honey jar also show you
        // can use the jam"; a beetroot tomato showed under beetroot soup the same way. VanillaUsesTest holds every base
        // to the real server's list; here, that each crop has its own.
        assertEquals(Material.MUSIC_DISC_CHIRP, Crop.TOMATO.produceBase());
        assertEquals(Material.MUSIC_DISC_FAR, Crop.LETTUCE.produceBase());
        assertEquals(Material.MUSIC_DISC_CREATOR, Crop.CORN.produceBase());
        assertEquals(Material.MUSIC_DISC_STRAD, Crop.RICE.produceBase());
        assertEquals(Material.MUSIC_DISC_MELLOHI, Crop.STRAWBERRY.produceBase());
        assertEquals(Material.MUSIC_DISC_LAVA_CHICKEN, Crop.CHILI_PEPPER.produceBase());
        Set<Material> produce = new HashSet<>();
        Set<Material> seeds = new HashSet<>();
        for (Crop c : Crop.values()) {
            assertTrue(produce.add(c.produceBase()), "one base each: " + c);
            assertTrue(seeds.add(c.seedsBase()), "no two seeds look alike: " + c);
            assertFalse(MARKET.contains(c.produceBase()), c + " would sell to the market as " + c.produceBase());
            assertFalse(KITCHEN_PLAIN.contains(c.produceBase()), c + " would fill a Kitchen recipe's " + c.produceBase());
            assertFalse(MARKET.contains(c.seedsBase()), c + "'s seeds would sell as " + c.seedsBase());
            assertTrue(c.produceBase().name().startsWith("MUSIC_DISC_"), c + ": a disc that plays nothing");
            assertTrue(c.seedsBase().name().endsWith("_BANNER_PATTERN"), c + "'s seed packet is a sheet of paper");
            assertFalse(c.seedsBase().name().endsWith("_SEEDS"), c + "'s seeds would go in a composter");
            assertFalse(c.produceBase().name().endsWith("_DYE"), c + " would dye a sheep");
        }
        Set<Material> both = new HashSet<>(produce);
        both.retainAll(seeds);
        assertTrue(both.isEmpty(), "a crop and a seed packet never share a base");
    }

    /** A disc under a tomato plays in no jukebox and a pattern under a seed packet prints on no banner. */
    @Test
    void theItemsStripTheirBase() throws Exception {
        String src = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/com/dierks/homecraft/food/farm/CropItems.java"));
        assertTrue(src.contains("return plain(item);"), "produce and seeds both end stripped");
        assertTrue(src.contains("Bases.inert(item);"), "a disc's song and a pattern's print come off");
        assertTrue(src.contains("return Bases.stack(item, Bases.FULL);"), "and they stack by sixty-four");
        assertEquals(2, src.split("return plain\\(item\\);", -1).length - 1, "the produce and the seeds");
    }

    @Test
    void someAreEatenRaw() {
        for (Crop c : Crop.values()) {
            boolean raw = c == Crop.TOMATO || c == Crop.LETTUCE || c == Crop.CORN || c == Crop.STRAWBERRY;
            assertEquals(raw, c.edibleRaw(), c.id());
            if (raw) {
                assertTrue(c.nutrition() >= 1 && c.nutrition() <= 2, c + ": lightly, like raw veg");
                assertTrue(c.saturation() > 0 && c.saturation() <= 1.2f, c + ": light");
            }
        }
    }

    @Test
    void onlyRiceWantsWater() {
        for (Crop c : Crop.values()) {
            assertEquals(c == Crop.RICE, c.wantsWater(), c.id());
        }
    }

    @Test
    void aStandInLookForEveryStage() {
        for (Crop c : Crop.values()) {
            Crop.Look l = c.look();
            assertEquals(Crop.STAGES, l.blocks().size(), c.id());
            assertEquals(Crop.STAGES, l.height().size(), c.id());
            assertEquals(Crop.STAGES, l.width().size(), c.id());
            for (int s = 0; s < Crop.STAGES; s++) {
                assertTrue(BLOCK.matcher(l.block(s)).matches(), c + " " + s + ": " + l.block(s));
                assertTrue(l.height(s) > 0 && l.height(s) <= 2, c + " " + s);
                assertTrue(l.width(s) > 0 && l.width(s) <= 1, c + " " + s);
                if (s < Crop.RIPE) {
                    assertNull(l.fruitAt(s), "only the ripe plant shows fruit");
                }
            }
            assertTrue(l.fruitAt(Crop.RIPE) != null || l.block(Crop.RIPE).contains("age=3")
                            || l.block(Crop.RIPE).contains("age=7") || l.block(Crop.RIPE).contains("leaves"),
                    c + ": the ripe stand-in shows it is ripe");
        }
        assertEquals(Material.APPLE, Crop.TOMATO.look().fruitAt(Crop.RIPE), "a red apple in the ripe tomato");
        assertTrue(Crop.CORN.look().height(Crop.RIPE) > 1.2, "corn grows tall");
        assertNotNull(Crop.STRAWBERRY.look().block(Crop.RIPE));
    }

    @Test
    void picking() {
        assertEquals(Set.of(Crop.TOMATO, Crop.STRAWBERRY, Crop.CHILI_PEPPER),
                java.util.Arrays.stream(Crop.values()).filter(Crop::regrows).collect(java.util.stream.Collectors.toSet()));
        for (Crop c : Crop.values()) {
            assertTrue(c.pickBackTo() == 0 || c.pickBackTo() == Crop.FLOWERING, c.id());
            assertTrue(c.pickMin() >= 1 && c.pickMax() >= c.pickMin(), c.id());
            assertTrue(c.produceMax() >= c.pickMax() || c.regrows(), c + ": breaking gives at least picking");
        }
    }
}
