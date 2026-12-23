package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.EveningRules.Inside;
import com.dierks.homecraft.games.SkillLevel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What an evening leaves behind: roses, flowers, golden bushes and gifts, and the one line it is all kept in. */
class EveningRulesTest {

    private static final UUID LILAH = new UUID(0, 1);
    private static final UUID DAD = new UUID(0, 2);
    private final Random random = new Random(5);
    private EveningRules e = new EveningRules();

    /** The server stops here and starts again. */
    private void again() {
        String line = e.write();
        e = EveningRules.read(line);
        assertEquals(line, e.write(), "nothing is lost and nothing is new");
    }

    private void evening() {
        for (CastleActivity a : CastleActivity.values()) {
            e.finished(List.of(LILAH), a, random);
        }
    }

    @Test
    void threeRosesOneBell() {
        assertFalse(e.ready() || e.ring(1), "nothing is done yet");
        assertTrue(e.finished(List.of(LILAH, DAD), CastleActivity.TEA, random));
        assertFalse(e.finished(List.of(LILAH), CastleActivity.TEA, random), "her second tea party: a flower, and no new rose");
        again();
        assertEquals(2, e.flowers(LILAH));
        assertEquals(1, e.flowers(DAD));
        assertFalse(e.nextEvening(), "a rose stays lit until all three are");
        assertTrue(e.lit(CastleActivity.TEA));
        e.finished(List.of(DAD), CastleActivity.BALL, random);
        assertFalse(e.ring(1));
        e.finished(List.of(DAD), CastleActivity.TIARA, random);
        again();
        assertTrue(e.ready());
        assertFalse(e.nextEvening(), "the bell waits, over days if need be");
        assertTrue(e.ring(1));
        again();
        assertFalse(e.ready() || e.ring(1), "once an evening");
        assertTrue(e.rung() && e.nextEvening());
        again();
        assertFalse(e.rung() || e.nextEvening());
        assertEquals(0, e.roses().size());
    }

    @Test
    void aBoxADayAndEachIsOpenedOnce() {
        List<Inside> got = new ArrayList<>();
        for (int day = 1; day <= 5; day++) {
            for (int twice = 0; twice < 2; twice++) {
                evening();
                assertEquals(twice == 0, e.brings(day));
                e.ring(day);
                again();
                e.nextEvening();
            }
            assertEquals(1, e.boxes(), "the second bell of a day brings none");
            got.add(e.open(List.of(LILAH), random));
            again();
            assertNull(e.open(List.of(LILAH), random), "it is open");
            assertEquals(day, e.gifts());
        }
        assertEquals(List.of(Inside.GIFT, Inside.GIFT, Inside.GIFT, Inside.GIFT, Inside.GIFT), got);
        for (int day = 6; day < 6 + EveningRules.GOLD; day++) {
            evening();
            e.ring(day);
            e.nextEvening();
            assertEquals(Inside.BUSH, e.open(List.of(LILAH), random), "all five are there: a golden bush");
        }
        assertEquals(EveningRules.GOLD, e.gold());
        e.plantAll(LILAH);
        int has = e.flowers(LILAH);
        evening();
        e.ring(99);
        assertEquals(Inside.FLOWERS, e.open(List.of(LILAH, DAD), random), "and then a flower for each of them");
        assertEquals(has + 4, e.flowers(LILAH));
        assertEquals(1, e.flowers(DAD));
        assertEquals(EveningRules.GIFTS, e.gifts());
    }

    @Test
    void boxesNobodyOpenedWait() {
        evening();
        e.ring(1);
        e.nextEvening();
        evening();
        e.ring(2);
        again();
        assertEquals(2, e.boxes(), "yesterday's and today's");
        e.open(List.of(), random);
        e.open(List.of(), random);
        assertEquals(2, e.gifts());
    }

    @Test
    void anAdminPutsBackWhatTryingItOutUsed() {
        evening();
        e.ring(1);
        e.open(List.of(DAD), random);
        e.nextEvening();
        e.gifts(0);
        again();
        assertEquals(0, e.gifts());
        evening();
        e.ring(1);
        assertEquals(1, e.boxes(), "and it is a day with a box again");
        e.gifts(9);
        assertEquals(5, e.gifts());
    }

    @Test
    void aFlowerGrowsWhereItIsPlantedForGood() {
        assertFalse(e.plant(LILAH, 3), "she has none");
        e.finished(List.of(LILAH), CastleActivity.TEA, random);
        e.finished(List.of(LILAH), CastleActivity.TEA, random);
        char first = e.flower(LILAH);
        assertFalse(e.plant(LILAH, -1) || e.plant(LILAH, 30));
        assertTrue(e.plant(LILAH, 3));
        assertEquals(first, e.bed(3));
        assertNotEquals(first, e.flower(LILAH), "never two of a kind in a row");
        assertFalse(e.plant(LILAH, 3), "that bed is taken");
        again();
        assertEquals(first, e.bed(3));
        assertEquals(List.of(0), e.plantAll(LILAH), "the first free bed, when she goes home with it");
        assertEquals(List.of(), e.plantAll(LILAH));
        assertEquals(2, e.planted());
        assertFalse(e.bloom());
    }

    @Test
    void aFullGardenBloomsAndNoFlowerIsLost() {
        for (int i = 0; i < 32; i++) {
            e.finished(List.of(LILAH), CastleActivity.BALL, random);
        }
        assertEquals(30, e.plantAll(LILAH).size());
        again();
        assertTrue(e.full());
        assertEquals(2, e.flowers(LILAH), "no bed for these: they are still hers");
        assertTrue(e.bloom());
        again();
        assertEquals(1, e.gold());
        assertEquals(0, e.planted());
        assertFalse(e.bloom(), "once");
        assertEquals(List.of(0, 1), e.plantAll(LILAH));
        for (int i = 0; i < 20; i++) {
            for (int k = 0; k < 30; k++) {
                e.finished(List.of(DAD), CastleActivity.BALL, random);
            }
            e.plantAll(DAD);
            e.bloom();
        }
        assertEquals(EveningRules.GOLD, e.gold(), "never more than there is room for");
    }

    @Test
    void whatItDoesNotKnowIsLeftOutAndNeverTheRest() {
        for (String line : new String[]{null, "", ";;=;", "nonsense"}) {
            assertEquals(new EveningRules().write(), EveningRules.read(line).write());
        }
        EveningRules r = EveningRules.read("later=7;roses=tea,opera,,ball;rung=2;day=soon;boxes=-4;gifts=12;gold=x;beds=ab?z.g;owed=" + LILAH
                + ":ab!c,nobody:a,:b," + DAD);
        assertEquals(2, r.roses().size());
        assertEquals(List.of(0, 5, 0), List.of(r.boxes(), r.gifts(), r.gold()));
        assertEquals("ab...g", "" + r.bed(0) + r.bed(1) + r.bed(2) + r.bed(3) + r.bed(4) + r.bed(5));
        assertEquals(3, r.flowers(LILAH));
        assertEquals(0, r.flowers(DAD));
        assertTrue(r.brings(0) && !r.rung());
    }

    @Test
    void whatHappenedWhileItCouldNotBeReadComesOnTop() {
        e = EveningRules.read("roses=tea;rung=0;day=5;boxes=1;gifts=4;gold=2;beds=a.b;owed=" + LILAH + ":a");
        EveningRules since = EveningRules.read("roses=ball;rung=0;day=;boxes=0;gifts=2;gold=0;beds=c;owed=" + LILAH + ":b");
        e.add(since);
        assertEquals(2, e.roses().size());
        assertEquals(List.of(1, 5, 3), List.of(e.boxes(), e.gifts(), e.gold()), "a sixth gift is a golden bush");
        assertEquals("acb", "" + e.bed(0) + e.bed(1) + e.bed(2));
        assertEquals(2, e.flowers(LILAH));
        assertFalse(e.brings(5));
    }

    /** Whatever is done in whatever order, with a restart after any step: nothing disappears and nothing comes from nowhere. */
    @Test
    void everythingAddsUpOverManyDays() {
        for (int seed = 0; seed < 200; seed++) {
            Random r = new Random(seed);
            e = new EveningRules();
            int flowers = 0;
            int finales = 0;
            int opened = 0;
            int bushes = 0;
            int blooms = 0;
            int days = 0;
            long last = -1;
            for (int step = 0; step < 400; step++) {
                long day = step / 20;
                UUID who = r.nextBoolean() ? LILAH : DAD;
                switch (r.nextInt(6)) {
                    case 0, 1 -> {
                        e.finished(List.of(who), CastleActivity.values()[r.nextInt(3)], r);
                        flowers++;
                    }
                    case 2 -> e.plant(who, r.nextInt(30));
                    case 3 -> {
                        if (e.ring(day)) {
                            finales++;
                            days += last == day ? 0 : 1;
                            last = day;
                        }
                    }
                    case 4 -> {
                        Inside in = e.open(List.of(who), r);
                        opened += in == null ? 0 : 1;
                        bushes += in == Inside.BUSH ? 1 : 0;
                        flowers += in == Inside.FLOWERS ? 1 : 0;
                    }
                    default -> {
                        e.nextEvening();
                        if (r.nextInt(4) == 0) {
                            e.plantAll(who);
                        }
                        blooms += e.bloom() ? 1 : 0;
                    }
                }
                again();
                assertEquals(flowers, e.planted() + e.flowers(LILAH) + e.flowers(DAD) + 30 * blooms, "seed " + seed + " step " + step);
                assertEquals(days, opened + e.boxes());
                assertEquals(Math.min(5, opened), e.gifts());
                assertEquals(Math.min(8, blooms + bushes), e.gold());
                assertTrue(finales >= days);
            }
        }
    }

    /** Lines written before anybody counted levels read as they always did; the masks survive whatever happens to a line. */
    @Test
    void theFinishedLevelsAreKept() {
        EveningRules old = EveningRules.read("roses=tea,ball;rung=0;day=20000;boxes=1;gifts=2;gold=3;beds=" + "a".repeat(30) + ";owed=");
        assertTrue(old.lit(CastleActivity.TEA) && old.lit(CastleActivity.BALL));
        assertEquals(2, old.gifts());
        for (CastleActivity a : CastleActivity.values()) {
            assertTrue(old.beaten(a).isEmpty());
        }
        assertTrue(old.beat(CastleActivity.TEA, SkillLevel.EASY));
        assertFalse(old.beat(CastleActivity.TEA, SkillLevel.EASY), "only once new");
        assertTrue(old.beat(CastleActivity.TEA, SkillLevel.HARD));
        assertTrue(old.write().endsWith(";beaten=tea:5,ball:0,tiara:0"), old.write());
        EveningRules again = EveningRules.read(old.write());
        assertEquals(java.util.Set.of(SkillLevel.EASY, SkillLevel.HARD), again.beaten(CastleActivity.TEA));
        assertEquals(old.write(), again.write());
        EveningRules since = new EveningRules();
        since.beat(CastleActivity.TEA, SkillLevel.NORMAL);
        since.beat(CastleActivity.TIARA, SkillLevel.EASY);
        again.add(since);
        assertEquals(3, again.beaten(CastleActivity.TEA).size());
        assertEquals(java.util.Set.of(SkillLevel.EASY), again.beaten(CastleActivity.TIARA));
        assertTrue(again.words().contains("tea:7"));
        EveningRules bad = EveningRules.read("beaten=tea:x,ball:9,tiara:-1,cake:3,:2,tea");
        for (CastleActivity a : CastleActivity.values()) {
            assertTrue(bad.beaten(a).isEmpty());
        }
        again.nextEvening();
        assertEquals(3, again.beaten(CastleActivity.TEA).size(), "for ever");
    }
}
