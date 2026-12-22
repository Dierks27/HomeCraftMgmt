package com.dierks.homecraft.pack;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Arcade Room's cabinets ({@link MachineArcade}); {@link MachineArtTest} holds them to everything all machines are. */
class MachineArcadeTest {

    private static Map<String, Function<String, MachineModel>> makers() {
        Map<String, Function<String, MachineModel>> out = new LinkedHashMap<>();
        MachineArcade.add(out);
        return out;
    }

    /** No arcade cabinet is left a plain box, and none of these costs more to draw than a room can bear. */
    @Test
    void everyCabinetIsPainted() {
        assertEquals(9, makers().size());
        List<String> plain = ClubModels.all().stream().map(ClubModels.Model::name)
                .filter(n -> n.startsWith("cabinet") && !MachineArt.names().contains(n)).toList();
        assertTrue(plain.isEmpty(), "still plain boxes: " + plain);
        makers().forEach((name, make) -> {
            int boxes = make.apply(name).size();
            assertTrue(boxes <= 180, name + ": " + boxes + " boxes");
        });
    }

    /** The same pictures every time: a changed byte would make every player load the pack again. */
    @Test
    void theyAreTheSameEveryTime() {
        Map<String, byte[]> all = MachineArt.pictures(Set.of(), Set.of());
        makers().forEach((name, make) -> {
            MachineModel again = make.apply(name);
            assertEquals(MachineArt.json(name), again.json());
            again.pictures().forEach((path, png) -> assertTrue(Arrays.equals(png, all.get(path)), path));
        });
    }
}
