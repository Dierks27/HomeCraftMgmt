package com.dierks.homecraft.people;

import com.dierks.homecraft.games.cpu.CpuLevel;
import com.dierks.homecraft.games.cpu.CpuPersonality;
import com.dierks.homecraft.games.cpu.CpuPlayer;
import com.dierks.homecraft.games.cpu.CpuRoster;
import com.dierks.homecraft.games.cpu.NpcSkin;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.util.Transformation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeopleTest {

    /**
     * The owner: "Every time she sees him she says hi to him", and: "if you are simply improving and not making him a stranger
     * you can rework him". So the pack draws him finer, and all he is without it stays: skin, name, settings. An owner's own
     * skin for him wins.
     */
    @Test
    void pipIsPip() {
        CpuPlayer pip = CpuRoster.byKey("pip");
        assertEquals("Pip", pip.name());
        assertEquals(new NpcSkin.BuiltIn("sunny", false), pip.skin(), "the skin every client has, on the wide model");
        assertEquals("entity/player/wide/sunny", ((NpcSkin.BuiltIn) pip.skin()).texturePath());
        assertSame(pip, CpuRoster.ALL.get(0));
        assertEquals(CpuPersonality.CHATTY, pip.personality());
        assertEquals(CpuLevel.EASY, pip.level());
        Person drawn = Regulars.of(pip, pip.skin());
        assertSame(People.get("pip"), drawn);
        assertFalse(drawn.slim(), "his wide arms");
        assertFalse(drawn.body() || drawn.hand(), "nothing on him or in his hand that he hasn't always had");
        assertNull(drawn.chest());
        assertNull(drawn.legs());
        assertNull(drawn.feet());
        assertNull(Regulars.of(pip, new NpcSkin.BuiltIn("steve", false)), "the owner's own choice for him wins");
        assertNull(Regulars.of(pip, new NpcSkin.Account("Somebody")));
        for (Person p : People.ALL) {
            assertTrue(p == drawn || !p.id().toLowerCase().contains("pip"), p.id() + ": there is one Pip");
        }
        for (String path : PackModels.files(Set.of(), Set.of()).keySet()) {
            assertFalse(path.contains("player/wide/sunny"), path + ": the built-in skin itself is nobody's to repaint");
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
            Transformation t = PeopleLooks.place(size);
            double middle = 1.8 * size + t.getTranslation().y; // over the ground: the model's own middle, eight pixels up
            assertEquals(8 * size * 0.9375 / 16, middle, 1e-5);
            assertEquals(size * 0.9375, t.getScale().y, 1e-5, "one unit of the model is one of the player's pixels");
        }
    }

    /** Three wait; the look doesn't get through to one of them: they are asked again later, and the others are not forgotten. */
    @Test
    void whoIsNotReachedIsAskedAgainAndTheOthersAreToldAllTheSame() {
        Map<UUID, Integer> soon = new HashMap<>();
        for (int i = 0; i < 3; i++) {
            soon.put(new UUID(0, i), PeopleLooks.SOON);
        }
        UUID lost = new UUID(0, 1);
        List<UUID> asked = new ArrayList<>();
        for (int tick = 1; tick <= PeopleLooks.SOON + PeopleLooks.LATER; tick++) {
            PeopleLooks.due(soon, id -> {
                asked.add(id);
                return id.equals(lost) && asked.size() <= 3 ? PeopleLooks.LATER : 0;
            });
            assertEquals(tick < PeopleLooks.SOON ? 0 : tick < PeopleLooks.SOON + PeopleLooks.LATER ? 3 : 4, asked.size());
        }
        assertEquals(lost, asked.get(3));
        assertTrue(soon.isEmpty());
    }
}
