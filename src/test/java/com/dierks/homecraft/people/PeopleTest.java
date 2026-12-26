package com.dierks.homecraft.people;

import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcSkin;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.util.Transformation;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeopleTest {

    /** The owner: "Please don't change Pip as she has really grown to like him. Every time she sees him she says hi to him." */
    @Test
    void pipIsPip() {
        CpuPlayer pip = CpuRoster.byKey("pip");
        assertEquals("Pip", pip.name());
        assertEquals(new NpcSkin.BuiltIn("sunny", false), pip.skin(), "the skin every client has, on the wide model");
        assertEquals("entity/player/wide/sunny", ((NpcSkin.BuiltIn) pip.skin()).texturePath());
        assertSame(pip, CpuRoster.ALL.get(0));
        assertNull(People.get("pip"), "nobody paints another Pip");
        for (Person p : People.ALL) {
            assertFalse(p.id().toLowerCase().contains("pip"), p.id());
        }
        for (String path : PackModels.files(Set.of(), Set.of()).keySet()) {
            assertFalse(path.contains("/people/pip") || path.contains("person_pip") || path.contains("player/wide/sunny"), path);
        }
    }

    @Test
    void everybodyHasANameOfTheirOwn() {
        Set<String> seen = new HashSet<>();
        for (Person p : People.ALL) {
            assertTrue(p.id().matches("[a-z_]+"), p.id());
            assertTrue(seen.add(p.id()), p.id());
            assertSame(p, People.get(p.id()));
        }
        assertNull(People.get("nobody"));
    }

    @Test
    void whatRidesOnSomebodyStandsOnTheirGround() {
        for (double size : new double[]{1, 1.15, 0.5}) {
            double height = 1.8 * size;
            Transformation t = PeopleLooks.place(size, height);
            double middle = height + t.getTranslation().y; // over the ground: the model's own middle, eight pixels up
            assertEquals(8 * size * 0.9375 / 16, middle, 1e-5);
            assertEquals(size * 0.9375, t.getScale().y, 1e-5, "one unit of the model is one of the player's pixels");
        }
    }
}
