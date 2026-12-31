package com.dierks.homecraft.emote;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerRulesTest {

    @Test
    void pipAlwaysAnswersTheOthersMostly() {
        assertTrue(AnswerRules.answers(true, 0.99));
        assertTrue(AnswerRules.answers(false, 0.5));
        assertFalse(AnswerRules.answers(false, 0.8));
    }

    @Test
    void whatTheyDoBack() {
        assertEquals(Emote.WAVE, AnswerRules.answer(Emote.WAVE, false, false, 0));
        assertEquals(Emote.CLAP, AnswerRules.answer(Emote.FLEX, false, false, 0));
        assertEquals(Emote.FLEX, AnswerRules.answer(Emote.FLEX, false, false, 0.9), "one time in three: me too");
        assertEquals(Emote.CATCH, AnswerRules.answer(Emote.KISS, false, true, 0));
        assertEquals(Emote.HUG, AnswerRules.answer(Emote.HUG, true, false, 0));
        assertEquals(Emote.CURTSY, AnswerRules.answer(Emote.BOW, true, false, 0));
        assertEquals(Emote.BOW, AnswerRules.answer(Emote.CURTSY, false, false, 0));
    }

    /** What needs legs isn't done from a chair. */
    @Test
    void fromAChair() {
        Set<Emote> legs = EnumSet.of(Emote.BOW, Emote.CURTSY, Emote.DANCE, Emote.TWIRL, Emote.HUG, Emote.FIVE);
        for (Emote e : Emote.values()) {
            for (double dice : new double[]{0, 0.99}) {
                assertFalse(legs.contains(AnswerRules.answer(e, true, true, dice)), e.id());
            }
        }
    }

    /** The hand that catches is up when the heart comes. */
    @Test
    void aKissIsCaughtWhenItIsThere() {
        assertEquals(AnswerRules.HEART_THERE, AnswerRules.after(Emote.KISS) + 6);
        assertTrue(AnswerRules.after(Emote.WAVE) > 5 && AnswerRules.after(Emote.WAVE) < 25);
        assertTrue(AnswerRules.EACH >= 100);
    }

    /** Whoever asks while another is answered gets theirs: also a hug, while their arms are still open. */
    @Test
    void twoWhoAskAtOnce() {
        for (Emote asked : Emote.values()) {
            for (double dice : new double[]{0, 0.99}) {
                Emote back = AnswerRules.answer(asked, true, false, dice);
                int busy = AnswerRules.after(asked) + EmoteAct.START + EmoteMoves.body(back).length() + 3;
                assertTrue(busy <= AnswerRules.after(Emote.WAVE) + AnswerRules.NEXT, asked + ": " + busy);
                if (asked.two()) {
                    assertTrue(busy < EmoteAct.START + EmoteMoves.offer(asked) + EmoteAct.WAIT, asked + ": " + busy);
                }
            }
        }
    }
}
