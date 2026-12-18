package com.dierks.homecraft.food.farm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 0.63.0, the orphan sweep ({@link FarmService#leftovers}): a plant's entities are never saved with their chunk, so any
 * farm entity that loads with a chunk (a crash between a save and its removal, an older build) is a leftover and goes,
 * even one naming a plant that is still there (it is shown afresh); the entities standing for plants now, and every
 * entity that isn't the farm's, are left alone.
 */
class FarmSweepTest {

    private record E(UUID id, Plant.Pos tag) {
    }

    @Test
    void onlyFarmEntitiesNotStandingNowGo() {
        Plant.Pos here = new Plant.Pos("world", 1, 64, 1);
        E standing = new E(UUID.randomUUID(), here);
        E leftover = new E(UUID.randomUUID(), here);
        E stray = new E(UUID.randomUUID(), new Plant.Pos("world", 9, 64, 9));
        E cow = new E(UUID.randomUUID(), null);
        List<E> gone = FarmService.leftovers(List.of(standing, leftover, stray, cow), E::id, E::tag,
                Set.of(standing.id()));
        assertEquals(List.of(leftover, stray), gone);
    }

    @Test
    void nothingStandingAfterACrashMeansEveryFarmEntityGoes() {
        E a = new E(UUID.randomUUID(), new Plant.Pos("world", 1, 64, 1));
        E b = new E(UUID.randomUUID(), new Plant.Pos("world", 2, 64, 1));
        E pig = new E(UUID.randomUUID(), null);
        assertEquals(List.of(a, b), FarmService.leftovers(List.of(a, pig, b), E::id, E::tag, Set.of()));
    }

    @Test
    void theTagReadsBack() {
        Plant.Pos p = new Plant.Pos("world_the_end", -120, -7, 33);
        assertEquals(p, Plant.Pos.parse(p.toString()));
        Plant.Pos odd = new Plant.Pos("my:world", 1, 2, 3);
        assertEquals(odd, Plant.Pos.parse(odd.toString()), "a world name with a colon in it");
        assertEquals(null, Plant.Pos.parse("nonsense"));
        assertEquals(null, Plant.Pos.parse("world:1:x:3"));
        assertEquals(null, Plant.Pos.parse(null));
        assertEquals(new Plant.Chunk("world", -8, 2), new Plant.Pos("world", -120, 0, 33).chunk());
    }
}
