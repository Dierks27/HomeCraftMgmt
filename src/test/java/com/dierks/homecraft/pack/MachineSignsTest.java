package com.dierks.homecraft.pack;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hall's three new pictures ({@link MachineSigns}); what every painted machine must be is {@link MachineArtTest}'s. */
class MachineSignsTest {

    private static final Set<String> NAMES = Set.of("door_party", "door_bar", "door_dress");

    @Test
    void paintsTheWholeFamily() {
        Map<String, Function<String, MachineModel>> out = new LinkedHashMap<>();
        MachineSigns.add(out);
        assertEquals(NAMES, out.keySet());
        for (String n : NAMES) {
            assertTrue(ClubModels.named(n) != null && MachineArt.json(n) != null, n);
            assertEquals(ClubModels.Kind.DOOR, ClubModels.named(n).kind(), n);
        }
        assertEquals("door_party", ClubModels.party().name());
        assertEquals("door_bar", ClubModels.bar().name());
        assertEquals("door_dress", ClubModels.dress().name());
    }

    /** They hang over a way through, so they have an underside; and they fill their block, to be seen from across the hall. */
    @Test
    void seenFromBelowAndFromAfar() throws IOException {
        MachineView view = new MachineView(PackModels.files(Set.of(), Set.of()), null);
        for (String name : NAMES) {
            assertTrue(view.quads(name).stream().anyMatch(q -> q.normal()[1] < -0.9 && q.p()[0][1] < 1), name
                    + " has an underside");
            double[] low = {99, 99};
            double[] high = {-99, -99};
            for (MachineView.Quad q : view.quads(name)) {
                for (double[] p : q.p()) {
                    for (int i = 0; i < 2; i++) {
                        low[i] = Math.min(low[i], p[i]);
                        high[i] = Math.max(high[i], p[i]);
                    }
                }
            }
            assertTrue(high[0] - low[0] > 12 && high[1] - low[1] > 14, name + " is big");
        }
    }

    /** Without the pack each still shows something of its own, and nothing anyone would ask to eat. */
    @Test
    void theirStandInsAreThemselves() {
        Set<Material> all = new HashSet<>();
        for (String n : NAMES) {
            Material m = ClubModels.named(n).fallback();
            assertTrue(all.add(m), n);
        }
        assertEquals(Set.of(Material.RED_MUSHROOM_BLOCK, Material.DRAGON_BREATH, Material.LEATHER_CHESTPLATE), all);
    }
}
