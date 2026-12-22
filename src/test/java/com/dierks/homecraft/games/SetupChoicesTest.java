package com.dierks.homecraft.games;

import com.dierks.homecraft.games.GamesKit.Fake;
import com.dierks.homecraft.games.GamesKit.Host;
import com.dierks.homecraft.games.clubhouse.HideAndSeek;
import com.dierks.homecraft.games.clubhouse.HideSeekSettings;
import com.dierks.homecraft.games.snow.SnowballFight;
import com.dierks.homecraft.games.snow.SnowballSettings;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.68.0: the picture choices on a setup screen (the skill level, and what someone found does) are kept when everyone
 * leaves. A parent picks Easy, they go home, the child comes back on her own, taps the post and Go: still Easy. She
 * can't read, so nobody would notice it changed.
 */
class SetupChoicesTest {

    @Test
    void hideAndSeekKeepsTheLastChoicesWhenEveryoneLeaves() throws Exception {
        Host host = new Host(GamesKit.at(2026, 12, 20, 17, 0));
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, 60), "hide_seek", HideSeekSettings.defaults());
        try {
            GamesService games = GamesKit.service(host, List.of(HideAndSeek.SPEC));
            HideAndSeek hide = (HideAndSeek) games.game("hide_seek");
            Fake dad = new Fake("Dad");
            Fake lilah = new Fake("Lilah");
            assertEquals(SkillLevel.NORMAL, hide.skill(), "nobody has picked: config's");
            assertTrue(hide.foundHelps());
            hide.join(dad.player);
            hide.skill(dad.player, SkillLevel.EASY);
            hide.foundHelps(dad.player, false);
            assertEquals(SkillLevel.EASY, hide.skill());
            hide.onQuit(dad.player);
            assertNull(hide.lobby(), "everyone gone: no setup");
            assertEquals(SkillLevel.EASY, hide.skill(), "what the screen shows before anyone joins");
            hide.join(lilah.player);
            assertNotNull(hide.lobby());
            assertEquals(SkillLevel.EASY, hide.lobby().skill(), "a new setup: still Easy");
            assertFalse(hide.lobby().foundHelps(), "and the found still sit out");
            hide.stop();
            assertEquals(SkillLevel.NORMAL, hide.skill(), "a reload starts on config's");
            assertTrue(hide.foundHelps());
        } finally {
            host.connection.close();
        }
    }

    @Test
    void theSnowballFightKeepsTheLastLevelWhenEveryoneLeaves() throws Exception {
        Host host = new Host(GamesKit.at(2026, 12, 20, 17, 0));
        host.config = GamesKit.config(GamesKit.common(true, 1000, 600, 60), "snowball", SnowballSettings.defaults());
        try {
            GamesService games = GamesKit.service(host, List.of(SnowballFight.SPEC));
            SnowballFight snow = (SnowballFight) games.game("snowball");
            Fake dad = new Fake("Dad");
            Fake lilah = new Fake("Lilah");
            assertEquals(SkillLevel.NORMAL, snow.skill(), "nobody has picked: config's");
            snow.join(dad.player);
            snow.skill(dad.player, SkillLevel.EASY);
            snow.onQuit(dad.player);
            assertNull(snow.lobby(), "everyone gone: no setup");
            snow.join(lilah.player);
            assertEquals(SkillLevel.EASY, snow.lobby().skill(), "a new setup: still Easy");
            snow.stop();
            assertEquals(SkillLevel.NORMAL, snow.skill(), "a reload starts on config's");
        } finally {
            host.connection.close();
        }
    }
}
