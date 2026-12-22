package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.HomeCraftManagementBackfill;
import com.dierks.homecraft.config.GamesConfig;
import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.gen.LayoutFixtures;
import com.dierks.homecraft.gui.games.SkillTiles;
import com.dierks.homecraft.gui.games.hideseek.HideSeekLayout;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.66.0, Hide and Seek's two new picture choices and what they mean (the owner: "we need much better finders and much
 * better hiders"; "when you find someone, they go onto your team. Is that the way you intended?"; of the hints: it
 * "makes the hide and seek too easy"; and "She does need things a bit tougher than we have been building"): the skill
 * level (Easy as it was, Normal the default, Hard), the hints each level gives, what someone found does, the screen's
 * pictures, and the settings: their defaults, their ranges, and an older config getting the new keys with comments.
 */
class HideLevelsTest {

    private static final UUID DAD = UUID.nameUUIDFromBytes("dad".getBytes());
    private static final UUID LILAH = UUID.nameUUIDFromBytes("lilah".getBytes());
    private static final UUID PIP = UUID.nameUUIDFromBytes("pip".getBytes());

    // ---- the levels ----------------------------------------------------------------------------------------------

    @Test
    void normalIsTheDefaultAndEasyIsWhatItWas() {
        assertEquals(SkillLevel.NORMAL, SkillLevel.DEFAULT, "a new screen starts a step up from the old game");
        HideSeekSettings d = HideSeekSettings.defaults();
        assertEquals(SkillLevel.NORMAL, d.skill());
        assertTrue(d.foundHelps(), "the found help look, as it was, unless the screen says otherwise");
        HideSeekSettings.Level easy = d.level(SkillLevel.EASY);
        assertFalse(easy.sweep(), "Easy's looker wanders, as before");
        assertEquals(1.6, easy.speed(), "at 1.6 blocks a second, as before");
        assertEquals(2.0, easy.reach());
        assertEquals(easy.reach(), easy.view(), "no wider view");
        assertEquals(0, easy.hearing());
        assertEquals(0, easy.moves(), "its hiders never move");
        assertEquals(easy, d.level(null), "no level said: Easy");
        HideSeekSettings.Level normal = d.level(SkillLevel.NORMAL);
        HideSeekSettings.Level hard = d.level(SkillLevel.HARD);
        assertTrue(normal.sweep() && hard.sweep(), "Normal and Hard search room by room");
        assertTrue(normal.speed() >= easy.speed() * 1.5, "Normal is noticeably faster than Easy");
        assertTrue(hard.speed() >= normal.speed() + 0.5 && hard.speed() >= 2 * easy.speed(), "Hard faster again");
        assertTrue(hard.speed() < HideRules.PERSON, "but never as fast as a person walks");
        assertTrue(HideSeekSettings.SWEEP_SPEED_MAX < HideRules.PERSON, "whatever config says");
        assertTrue(HideRules.perTick(99, HideRules.SWEEP_MAX) * 20 < HideRules.PERSON);
        assertEquals(hard.speed() / 20, HideRules.perTick(hard.speed(), HideRules.SWEEP_MAX), 1e-12);
        assertTrue(normal.view() > easy.view() && hard.view() > normal.view(), "a wider view each level");
        assertEquals(0, normal.hearing(), "only Hard listens");
        assertTrue(hard.hearing() > 0);
        assertTrue(hard.moves() > normal.moves() && normal.moves() > 0, "a couple of sneaks at most");
        assertTrue(hard.moves() <= 2);
        assertEquals(SkillLevel.EASY, SkillLevel.EASY.easier());
        assertEquals(SkillLevel.NORMAL, SkillLevel.HARD.easier());
        assertEquals(SkillLevel.HARD, SkillLevel.of(" Hard "));
        assertNull(SkillLevel.of("expert"));
    }

    @Test
    void theHintsAreEasysOnlyALateGiggleOnNormalAndNoneOnHard() {
        long after = 45_000;
        long every = 15_000;
        long total = 180_000;
        // Easy: exactly the old rule
        for (long seeking : new long[]{0, 44_999, 45_000, 60_000, 119_999, 120_000, 127_500, 179_000}) {
            for (long last : new long[]{-1, 45_000, 105_000, 120_000}) {
                assertEquals(HideRules.hintNow(seeking, last, after, every, total),
                        HideRules.hintNow(SkillLevel.EASY, seeking, last, after, every, total), "Easy as it was");
            }
        }
        assertTrue(HideRules.warmer(SkillLevel.EASY, true), "Easy plays warmer-and-colder");
        assertFalse(HideRules.warmer(SkillLevel.EASY, false), "unless config turned it off");
        // Normal: no note; a giggle only in the last third, half as often as Easy's first ones
        assertFalse(HideRules.warmer(SkillLevel.NORMAL, true), "no warmer-and-colder on Normal");
        assertFalse(HideRules.hintNow(SkillLevel.NORMAL, 60_000, -1, after, every, total), "nothing at one minute");
        assertFalse(HideRules.hintNow(SkillLevel.NORMAL, 119_999, -1, after, every, total), "nothing before the last third");
        assertTrue(HideRules.hintNow(SkillLevel.NORMAL, 120_000, -1, after, every, total), "a giggle in the last third");
        assertFalse(HideRules.hintNow(SkillLevel.NORMAL, 149_999, 120_000, after, every, total));
        assertTrue(HideRules.hintNow(SkillLevel.NORMAL, 150_000, 120_000, after, every, total), "then every 30 seconds");
        int easy = 0;
        int normal = 0;
        long lastEasy = -1;
        long lastNormal = -1;
        for (long t = 0; t < total; t += 50) {
            if (HideRules.hintNow(SkillLevel.EASY, t, lastEasy, after, every, total)) {
                easy++;
                lastEasy = t;
            }
            if (HideRules.hintNow(SkillLevel.NORMAL, t, lastNormal, after, every, total)) {
                normal++;
                lastNormal = t;
            }
            assertFalse(HideRules.hintNow(SkillLevel.HARD, t, -1, after, every, total), "Hard never hints");
        }
        assertEquals(2, normal, "two giggles in a three-minute round on Normal");
        assertTrue(easy >= 4 * normal, "Easy giggles far more: " + easy);
        assertFalse(HideRules.warmer(SkillLevel.HARD, true), "no warmer-and-colder on Hard");
        assertEquals(HideRules.hintNow(1, -1, 0, every, total), HideRules.hintNow(null, 1, -1, 0, every, total));
    }

    @Test
    void aLookerSeesFurtherAheadThanBehindAndHearsOnlyAWalker() {
        assertTrue(HideRules.inView(2.0, false, 2.0, 5.5), "within its reach, whichever way it faces");
        assertFalse(HideRules.inView(2.1, false, 2.0, 5.5), "behind it, further off: not seen");
        assertTrue(HideRules.inView(5.5, true, 2.0, 5.5), "in front of it, within its view");
        assertFalse(HideRules.inView(5.6, true, 2.0, 5.5));
        assertTrue(HideRules.inView(1.9, true, 2.0, 2.0) && !HideRules.inView(2.1, true, 2.0, 2.0),
                "Easy: its reach is its view");
        WalkGrid.Point at = new WalkGrid.Point(0.5, 64, 0.5);
        assertTrue(HideSight.inFront(at, 0f, new WalkGrid.Point(0.5, 64, 5.5), HideRules.VIEW_HALF), "yaw 0 looks south");
        assertFalse(HideSight.inFront(at, 0f, new WalkGrid.Point(0.5, 64, -4.5), HideRules.VIEW_HALF), "not north");
        assertTrue(HideSight.inFront(at, 90f, new WalkGrid.Point(-4.5, 64, 0.5), HideRules.VIEW_HALF), "yaw 90: west");
        assertTrue(HideSight.inFront(at, 0f, new WalkGrid.Point(4.5, 64, 2.5), HideRules.VIEW_HALF), "63 degrees off: seen");
        assertFalse(HideSight.inFront(at, 0f, new WalkGrid.Point(4.5, 64, 0.6), HideRules.VIEW_HALF), "89 off: not");
        assertTrue(HideSight.inFront(at, 0f, new WalkGrid.Point(0.6, 64, 0.4), 10), "on top of it");
        assertTrue(HideRules.heard(8.0, 4.3, false, 8.0), "a walker eight blocks off");
        assertFalse(HideRules.heard(8.1, 4.3, false, 8.0));
        assertFalse(HideRules.heard(3.0, 0.5, false, 8.0), "a shuffle is not heard");
        assertFalse(HideRules.heard(4.1, 1.3, true, 8.0), "sneaking: only at half the distance");
        assertTrue(HideRules.heard(4.0, 1.3, true, 8.0));
        assertFalse(HideRules.heard(0.5, 4.3, false, 0), "hearing 0: never");
    }

    // ---- the two choices -----------------------------------------------------------------------------------------

    @Test
    void theSetupKeepsBothChoicesForTheNextRound() {
        HideLobby fresh = new HideLobby(true);
        assertEquals(SkillLevel.NORMAL, fresh.skill(), "a new setup: Normal");
        assertTrue(fresh.foundHelps(), "and the found help");
        HideLobby l = new HideLobby(true, SkillLevel.EASY, false);
        assertEquals(SkillLevel.EASY, l.skill(), "or what config says");
        assertFalse(l.foundHelps());
        l.join(DAD, "Dad");
        l.join(LILAH, "Lilah");
        l.skill(SkillLevel.HARD);
        l.foundHelps(true);
        l.skill(null);
        assertEquals(SkillLevel.HARD, l.skill(), "kept");
        l.started(DAD); // a round was played
        l.leave(DAD);
        assertEquals(SkillLevel.HARD, l.skill(), "the next round's screen shows the last choice");
        assertTrue(l.foundHelps());
        assertEquals(SkillLevel.NORMAL, new HideLobby(false, null, true).skill());
    }

    private static HideRound round(boolean foundHelps, SkillLevel skill) {
        return new HideRound(HideArea.PARTY, new HideRound.Cast(DAD, "Dad", false), List.of(
                new HideRound.Cast(LILAH, "Lilah", false), new HideRound.Cast(PIP, "Pip", true)), 0, 1_000, 60_000,
                5_000, foundHelps, skill);
    }

    @Test
    void someoneFoundHelpsLookOrSitsOutAsTheScreenSaid() {
        HideRound helps = round(true, SkillLevel.NORMAL);
        helps.tick(1_000);
        helps.find(LILAH, DAD, 2_000);
        assertTrue(helps.foundHelps());
        assertTrue(helps.canFind(LILAH), "found, she helps look");
        assertFalse(helps.watching(LILAH), "she isn't sitting out");
        assertEquals(SkillLevel.NORMAL, helps.skill());

        HideRound sits = round(false, SkillLevel.HARD);
        assertFalse(sits.watching(LILAH), "still hiding");
        sits.tick(1_000);
        sits.find(LILAH, DAD, 2_000);
        assertFalse(sits.canFind(LILAH), "found, she can't find anyone");
        assertTrue(sits.watching(LILAH), "she sits out and watches");
        assertEquals(List.of(DAD), sits.finders().stream().map(HideRound.Member::id).toList(), "only the looker looks");
        assertFalse(sits.watching(DAD), "the looker isn't sitting out");
        assertTrue(sits.in(LILAH), "she is still in the round: back in the next one");
        assertEquals(HideRound.Role.FOUND, sits.member(LILAH).role());
        // the looker leaves: the seeking is handed to her, and she is up again
        sits.leave(DAD, 3_000);
        assertEquals(LILAH, sits.seeker());
        assertFalse(sits.watching(LILAH), "she looks now");
        assertTrue(sits.canFind(LILAH));
        // the round over: nobody is kept anywhere
        sits.find(PIP, LILAH, 4_000);
        assertEquals(HideRound.Phase.END, sits.phase());
        HideRound over = round(false, SkillLevel.EASY);
        over.tick(1_000);
        over.find(LILAH, DAD, 2_000);
        over.find(PIP, DAD, 3_000);
        assertFalse(over.watching(LILAH), "the round over: free to go");
        assertEquals(SkillLevel.EASY, new HideRound(HideArea.PARTY, new HideRound.Cast(DAD, "Dad", false),
                List.of(new HideRound.Cast(LILAH, "Lilah", false)), 0, 1, 1, 1, true).skill(), "no level said: Easy");
    }

    private static final UUID SUNNY = UUID.nameUUIDFromBytes("sunny".getBytes());

    /** A helper looks, everyone real is found and sits out: the round ends, with the helpers still hidden shown. */
    @Test
    void aFoundChildIsNotKeptWaitingWhileHelpersLookForHelpers() {
        for (boolean helps : new boolean[]{false, true}) {
            HideRound r = new HideRound(HideArea.PARTY, new HideRound.Cast(SUNNY, "Sunny", true), List.of(
                    new HideRound.Cast(LILAH, "Lilah", false), new HideRound.Cast(DAD, "Dad", false),
                    new HideRound.Cast(PIP, "Pip", true)), 0, 1_000, 180_000, 5_000, helps, SkillLevel.NORMAL);
            r.tick(1_000);
            r.find(LILAH, SUNNY, 5_000);
            assertTrue(r.tick(5_050).isEmpty(), "Dad still hides: the round goes on");
            r.find(DAD, SUNNY, 9_000);
            // the chair and "Found you!" stay in front of whoever was found last before anything else happens
            for (long t : new long[]{9_050, 10_500, 9_000 + HideRound.FOUND_SHOW_MS - 1}) {
                assertTrue(r.tick(t).isEmpty(), "just found: the round goes on at " + t);
                assertEquals(HideRound.Phase.SEEK, r.phase());
                assertEquals(!helps, r.watching(DAD));
            }
            List<HideRound.Event> ev = r.tick(9_000 + HideRound.FOUND_SHOW_MS);
            if (helps) {
                assertTrue(ev.isEmpty(), "they help look for Pip: the round goes on");
                assertFalse(r.satOut(LILAH), "helping isn't sitting out");
                continue;
            }
            assertEquals(List.of(HideRound.Event.Kind.ENDED), ev.stream().map(HideRound.Event::kind).toList());
            assertEquals(HideRound.Outcome.TIME_UP, r.outcome(), "Pip shows where he hid");
            assertFalse(r.watching(LILAH), "and nobody is kept on the dance floor");
            assertTrue(r.satOut(LILAH) && r.satOut(DAD), "they were found: not told they won");
            assertFalse(r.satOut(PIP) || r.satOut(SUNNY), "Pip was never found, and Sunny looked");
        }
        // the picture is as long as the wait
        assertEquals(HideRound.FOUND_SHOW_MS, HideAndSeek.PICTURE_TICKS * 50L);
        // the last one still hidden leaves long after the other was found: nothing to wait for
        HideRound left = new HideRound(HideArea.PARTY, new HideRound.Cast(SUNNY, "Sunny", true), List.of(
                new HideRound.Cast(LILAH, "Lilah", false), new HideRound.Cast(DAD, "Dad", false),
                new HideRound.Cast(PIP, "Pip", true)), 0, 1_000, 180_000, 5_000, false, SkillLevel.NORMAL);
        left.tick(1_000);
        left.find(LILAH, SUNNY, 5_000);
        left.leave(DAD, 60_000);
        assertEquals(1, left.tick(60_050).size(), "only helpers left: over at once");
        // a real looker still looks for the helpers, whoever sits out
        HideRound dadLooks = round(false, SkillLevel.NORMAL);
        dadLooks.tick(1_000);
        dadLooks.find(LILAH, DAD, 2_000);
        assertTrue(dadLooks.tick(2_050).isEmpty(), "Dad is playing: he looks for Pip");
    }

    /** The looker's connection drops with only a helper found: a helper who came to hide never looks, so it ends. */
    @Test
    void aFoundHelperIsNeverHandedTheLooking() {
        HideRound r = round(true, SkillLevel.NORMAL);
        r.tick(1_000);
        r.find(PIP, DAD, 2_000);
        List<HideRound.Event> ev = r.leave(DAD, 3_000);
        assertEquals(List.of(HideRound.Event.Kind.ENDED), ev.stream().map(HideRound.Event::kind).toList());
        assertEquals(HideRound.Outcome.TOO_FEW, r.outcome(), "Lilah isn't left waiting for nobody");
    }

    // ---- the screen ----------------------------------------------------------------------------------------------

    @Test
    void theTwoChoicesArePicturesOnTheTopRow() {
        Set<Integer> used = new HashSet<>();
        used.add(HideSeekLayout.HEADER);
        for (int s : new int[]{HideSeekLayout.SEEK_LABEL, HideSeekLayout.ME, HideSeekLayout.SOMEONE,
                HideSeekLayout.HELPER, HideSeekLayout.PLAYERS_LABEL, HideSeekLayout.AREA_LABEL}) {
            assertTrue(used.add(s));
        }
        for (int s : HideSeekLayout.PLAYERS) {
            assertTrue(used.add(s));
        }
        for (int s : HideSeekLayout.HELPERS) {
            assertTrue(used.add(s));
        }
        for (int s : HideSeekLayout.AREAS) {
            assertTrue(used.add(s));
        }
        for (int s = HideSeekLayout.BIG_FROM; s <= HideSeekLayout.BIG_TO; s++) {
            assertTrue(used.add(s));
        }
        assertTrue(used.add(48) && used.add(49), "How to play and All done");
        Set<String> pictures = new HashSet<>();
        for (SkillLevel level : SkillLevel.values()) {
            int slot = HideSeekLayout.skillSlot(level);
            assertTrue(slot >= 0 && slot < 9, "on the top row: " + slot);
            assertTrue(used.add(slot), level + " has a place of its own");
            assertTrue(pictures.add(SkillTiles.picture(level)), level + " has a picture of its own");
            assertTrue(com.dierks.homecraft.gui.MenuStyle.visible(SkillTiles.name(level)) <= 40, "a short name");
            assertFalse(HideSeekLayout.skillLore(level).isEmpty(), "and a line for the grown-up");
            for (String line : HideSeekLayout.skillLore(level)) {
                assertTrue(com.dierks.homecraft.gui.MenuStyle.visible(line) <= 40, "short: " + line);
            }
        }
        assertTrue(HideSeekLayout.skillSlot(SkillLevel.EASY) < HideSeekLayout.skillSlot(SkillLevel.NORMAL)
                && HideSeekLayout.skillSlot(SkillLevel.NORMAL) < HideSeekLayout.skillSlot(SkillLevel.HARD),
                "easy to hard, left to right");
        assertEquals(List.of(1, 2, 3), List.of(SkillLevel.EASY.number(), SkillLevel.NORMAL.number(),
                SkillLevel.HARD.number()), "one, two, three of its animal");
        for (boolean helps : new boolean[]{true, false}) {
            int slot = HideSeekLayout.foundSlot(helps);
            assertTrue(slot >= 0 && slot < 9 && used.add(slot), "the found choice has a place of its own: " + slot);
            assertTrue(pictures.add(HideSeekLayout.foundPicture(helps)), "and a picture of its own");
            assertTrue(com.dierks.homecraft.gui.MenuStyle.visible(HideSeekLayout.foundName(helps)) <= 40);
        }
        assertTrue(HideSeekLayout.SKILLS[2] < HideSeekLayout.HEADER && HideSeekLayout.FOUND_HELPS > HideSeekLayout.HEADER,
                "the helpers' choice left of the game's picture, the found's right of it");
        assertFalse(HideText.WATCH_NOW.toLowerCase().contains("lose"));
        for (String s : List.of(HideText.WATCH_NOW, HideText.WATCH_HERE, HideText.WATCH_TITLE)) {
            assertTrue(com.dierks.homecraft.gui.MenuStyle.visible(s) <= 40, "short: " + s);
        }
    }

    // ---- the settings --------------------------------------------------------------------------------------------

    @Test
    void theBundledConfigIsTheDefaultsAndEveryNewKeyIsClamped() throws Exception {
        YamlConfiguration bundled = LayoutFixtures.bundled();
        assertEquals(HideSeekSettings.KEYS, new ArrayList<>(bundled.getConfigurationSection("games.hide_seek")
                .getKeys(false)), "every key shipped, in order");
        GamesConfig.Parsed parsed = GamesConfig.parse(bundled, w -> { });
        assertEquals(HideSeekSettings.defaults(), parsed.settings(HideAndSeek.SPEC), "the bundled file is the defaults");
        assertEquals("normal", bundled.getString("games.hide_seek.skill"));
        HideSeekSettings d = HideSeekSettings.defaults();
        List<String> warns = new ArrayList<>();
        HideSeekSettings read = HideSeekSettings.parse(new GamesConfig.Node("games.hide_seek", Map.of(
                "normal_speed", 0.1, "hard_speed", 9.0, "normal_view", 0.5, "hard_view", 50, "hard_hearing", 99,
                "normal_moves", -1, "hard_moves", 12, "skill", "HARD", "found_helps", false), warns::add), d);
        assertEquals(HideSeekSettings.SWEEP_SPEED_MIN, read.normalSpeed());
        assertEquals(HideSeekSettings.SWEEP_SPEED_MAX, read.hardSpeed(), "never as fast as a person");
        assertEquals(HideSeekSettings.VIEW_MIN, read.normalView());
        assertEquals(HideSeekSettings.VIEW_MAX, read.hardView());
        assertEquals(HideSeekSettings.HEARING_MAX, read.hardHearing());
        assertEquals(0, read.normalMoves());
        assertEquals(HideSeekSettings.MOVES_MAX, read.hardMoves());
        assertEquals(7, warns.size(), "one WARN each: " + warns);
        assertEquals(SkillLevel.HARD, read.skill(), "any case");
        assertFalse(read.foundHelps(), "a new screen starts with the found sitting out");
        warns.clear();
        HideSeekSettings junk = HideSeekSettings.parse(new GamesConfig.Node("games.hide_seek", Map.of("skill",
                "impossible"), warns::add), d);
        assertEquals(SkillLevel.NORMAL, junk.skill(), "a word that is no level: the default");
        assertEquals(1, warns.size(), warns.toString());
        assertTrue(warns.get(0).startsWith("games.hide_seek.skill"), warns.get(0));
        // an old config's values still mean what they meant: they are Easy's
        HideSeekSettings old = HideSeekSettings.parse(new GamesConfig.Node("games.hide_seek", Map.of("npc_speed", 1.2,
                "npc_reach", 3.0, "found_helps", false, "warmer_colder", false), w -> { }), d);
        assertEquals(1.2, old.level(SkillLevel.EASY).speed(), "npc_speed is Easy's pace");
        assertEquals(3.0, old.level(SkillLevel.EASY).reach());
        assertEquals(3.0, old.level(SkillLevel.HARD).reach(), "npc_reach is every level's");
        assertEquals(3.5, old.level(SkillLevel.NORMAL).view(), "a view is never less than the reach");
        assertFalse(old.foundHelps(), "found_helps: what a new screen starts on");
        assertFalse(HideRules.warmer(SkillLevel.EASY, old.warmerColder()));
    }

    /** An owner's config from 0.65 (no skill keys) gets them through the backfill, each with its comment. */
    @Test
    void anOlderConfigGetsTheNewKeysWithTheirComments() {
        List<String> fresh = List.of("skill", "normal_speed", "hard_speed", "normal_view", "hard_view", "hard_hearing",
                "normal_moves", "hard_moves");
        YamlConfiguration old = LayoutFixtures.bundled();
        for (String key : fresh) {
            old.set("games.hide_seek." + key, null);
        }
        old.set("games.hide_seek.found_helps", false); // the owner's own
        old.set("games.hide_seek.npc_speed", 1.2);
        old = LayoutFixtures.reread(old);
        assertFalse(old.contains("games.hide_seek.skill"), "as 0.65 had it");
        Object revision = old.get("config_revision");
        List<String> added = HomeCraftManagementBackfill.backfill(old, LayoutFixtures.bundled());
        List<String> want = new ArrayList<>();
        fresh.forEach(k -> want.add("games.hide_seek." + k));
        assertEquals(want, added, "the new keys, nothing else");
        assertEquals(revision, old.get("config_revision"), "no config revision: they ride the backfill");
        YamlConfiguration after = LayoutFixtures.reread(old);
        for (String key : fresh) {
            assertFalse(after.getComments("games.hide_seek." + key).isEmpty(), key + " is explained");
        }
        assertFalse(after.getBoolean("games.hide_seek.found_helps"), "the owner's own value is kept");
        assertEquals(1.2, after.getDouble("games.hide_seek.npc_speed"));
        HideSeekSettings s = GamesConfig.parse(after, w -> { }).settings(HideAndSeek.SPEC);
        assertEquals(SkillLevel.NORMAL, s.skill(), "a new screen starts on Normal after the update");
        assertFalse(s.foundHelps());
        assertEquals(HideSeekSettings.defaults().hardSpeed(), s.hardSpeed());
        assertTrue(String.join("\n", LayoutFixtures.bundled().getComments("games.hide_seek")).contains("0.66.0"),
                "the block's header says what is new");
    }
}
