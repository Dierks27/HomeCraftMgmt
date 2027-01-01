package com.dierks.homecraft.games.hideout;

import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code games.hide_outside}: as shipped, and junk is clamped. */
class OutSettingsTest {

    @Test
    void shipsAtTheEndAsItsDefaults() {
        List<String> warns = new ArrayList<>();
        YamlConfiguration c = LayoutFixtures.bundled();
        assertEquals(OutSettings.defaults(), GamesConfig.parse(c, warns::add).settings(HideOutside.SPEC));
        assertEquals(List.of(), warns);
        List<String> blocks = new ArrayList<>(c.getConfigurationSection("games").getKeys(false));
        assertEquals("hide_outside", blocks.get(blocks.size() - 1));
        assertEquals(OutSettings.KEYS, new ArrayList<>(c.getConfigurationSection("games.hide_outside").getKeys(false)));
    }

    @Test
    void junkIsClampedAndNeverThrows() {
        Map<String, Object> junk = new LinkedHashMap<>();
        junk.put("worlds", "World");
        junk.put("small", 2);
        junk.put("large", 500);
        junk.put("count_seconds", "soon");
        junk.put("max_helpers", 9);
        junk.put("find_reach", 99);
        OutSettings s = OutSettings.parse(new GamesConfig.Node("games.hide_outside", junk, w -> { }), OutSettings.defaults());
        assertEquals(List.of("world"), s.worlds());
        assertEquals(8, s.reach(OutSettings.Size.SMALL));
        assertEquals(64, s.reach(OutSettings.Size.LARGE));
        assertEquals(30_000, s.countMs());
        assertEquals(3, s.maxHelpers());
        assertEquals(6, s.findReach());
        assertEquals(240_000, s.seekMs(OutSettings.Size.MIDDLE));
    }
}
