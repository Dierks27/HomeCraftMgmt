package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.SkillLevel;
import com.dierks.homecraft.games.castle.CastleStory.Played;
import com.dierks.homecraft.games.castle.CastleStory.Visit;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is kept of the last visits, how a grown-up reads it, and what waits to be gone on with. */
class CastleStoryTest {

    private static final ZoneId HOME = ZoneId.of("America/Chicago");

    private final String[] kept = {null};
    private final long[] now = {1_798_072_800_000L}; // Dec 23 2026, 18:40 in Chicago
    private final CastleStory story = new CastleStory();

    private void start(CastleStory s) {
        s.keep(new CastleEvening.Store() {
            @Override
            public String load() {
                return kept[0];
            }

            @Override
            public void save(String line) {
                kept[0] = line;
            }
        }, () -> now[0], () -> java.util.logging.Logger.getLogger("test"));
    }

    private static final UUID LILAH = FakeStage.player("Lilah").getUniqueId();

    private void goes(CastleStory s, CastleActivity a, SkillLevel l, String where, int seconds) {
        s.begins(a, l, List.of(LILAH));
        for (int i = 0; i < seconds; i++) {
            s.goes(a, l, List.of(LILAH), where, true);
        }
        s.goes(a, l, List.of(LILAH), where, false);
    }

    @Test
    void aGrownUpReadsWhatHappened() {
        start(story);
        story.came(FakeStage.player("Lilah"));
        goes(story, CastleActivity.TEA, SkillLevel.EASY, "at the cheers", 185);
        story.finished(CastleActivity.TEA, SkillLevel.EASY, List.of(LILAH));
        goes(story, CastleActivity.BALL, SkillLevel.NORMAL, "at step 4 of 12", 70);
        goes(story, CastleActivity.TIARA, SkillLevel.EASY, "before looking anywhere", 9);
        now[0] += 35 * 60_000;
        assertTrue(story.lines(null, HOME).get(0).startsWith("Lilah, Dec 23 18:40, 35 min: "), "while she is still in it: "
                + story.lines(null, HOME));
        assertNull(kept[0]);
        story.left(LILAH);
        List<String> lines = story.lines(null, HOME);
        assertEquals("Lilah, Dec 23 18:40, 35 min: tea party finished after 3:05 (turtle); ball stopped at step 4 of 12 after 1:10"
                + " (rabbit); crown game stopped before looking anywhere after 0:09 (turtle)", lines.get(0));
        assertEquals("In the last 1 visit:", lines.get(1));
        assertEquals("tea party: begun 1x, finished 1x", lines.get(2));
        assertEquals("ball: begun 1x, finished 0x, most often stopped at step 4 of 12 (1x)", lines.get(3));
        assertEquals("last visit: " + lines.get(0), story.last(HOME));
        // another day, after a restart: still there, for her alone or for everybody
        CastleStory later = new CastleStory();
        start(later);
        assertEquals(lines, later.lines("lilah", HOME));
        assertEquals(List.of("No visit of Dad's is known."), later.lines("Dad", HOME));
        assertEquals("Nobody has been in the castle yet.", new CastleStory().lines(null, HOME).get(0));
    }

    @Test
    void onlyTheLastVisitsAreKept() {
        start(story);
        for (int i = 0; i < CastleStory.KEPT + 15; i++) {
            story.came(FakeStage.player("Lilah"));
            goes(story, CastleActivity.BALL, SkillLevel.EASY, "at step " + i % 7 + " of 12", 3);
            now[0] += 60_000;
            story.left(LILAH);
            story.stop();
        }
        List<Visit> all = CastleStory.read(kept[0]);
        assertEquals(CastleStory.KEPT, all.size());
        assertEquals(now[0] - 60_000, all.get(all.size() - 1).came());
        assertTrue(kept[0].length() < 40 * 80, "it is small: " + kept[0].length());
        assertEquals(all, CastleStory.read(CastleStory.write(all)));
        assertEquals(List.of(new Visit(5, 6, "Dad", List.of(new Played(CastleActivity.TEA, SkillLevel.HARD, true, 7, "x, y")))),
                CastleStory.read("nonsense\n5|6|Dad|tea,hard,1,7,x, y;dance,hard,1,7,x\n\n"), "what isn't known is left out");
    }

    @Test
    void itIsOfferedToNobodyWhoWasntInIt() {
        UUID dad = FakeStage.player("Dad").getUniqueId();
        start(story);
        story.came(FakeStage.player("Lilah"));
        goes(story, CastleActivity.BALL, SkillLevel.EASY, "at step 4 of 12", 20);
        story.begins(CastleActivity.TEA, SkillLevel.EASY, List.of(dad));
        story.finished(CastleActivity.TEA, SkillLevel.EASY, List.of(dad));
        assertFalse(story.offers(), "it is hers");
        story.left(LILAH);
        assertEquals(List.of(), story.waiting(), "and it waits for nobody when she has gone home");
    }

    @Test
    void whatWasLeftIsOfferedOnceAndOnlyAfterSomethingElse() {
        goes(story, CastleActivity.BALL, SkillLevel.EASY, "at step 4 of 12", 20);
        assertEquals(List.of(CastleActivity.BALL), story.waiting());
        assertFalse(story.offers(), "she has only just run off");
        story.begins(CastleActivity.TEA, SkillLevel.EASY, List.of(LILAH));
        assertEquals(List.of(CastleActivity.TEA), story.playing());
        story.finished(CastleActivity.TEA, SkillLevel.EASY, List.of(LILAH));
        assertTrue(story.offers());
        story.begins(CastleActivity.TIARA, SkillLevel.EASY, List.of(LILAH));
        assertFalse(story.offers(), "she is at the next one already: nobody calls her away from it");
        story.gone(CastleActivity.TIARA);
        assertTrue(story.offers());
        assertEquals(CastleActivity.BALL, story.offer());
        assertNull(story.offer());
        story.begins(CastleActivity.TEA, SkillLevel.EASY, List.of(LILAH));
        story.finished(CastleActivity.TEA, SkillLevel.EASY, List.of(LILAH));
        assertFalse(story.offers(), "never again");
        assertTrue(story.open(CastleActivity.BALL), "but it waits all the same");
        story.gone(CastleActivity.BALL);
        assertFalse(story.open(CastleActivity.BALL));
    }
}
