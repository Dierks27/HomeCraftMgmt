package com.dierks.homecraft.football.sound;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimelineTest {

    @Test
    void eachOnceInOrderAlsoWhenTheClockJumps() {
        Clip clip = new Clip("long_1", Clip.Kind.LONG, "Well.", 1);
        Noise roar = new Noise(4, Noise.What.ROAR, 1, 1);
        Noise kick = new Noise(-1, Noise.What.KICK, 1, 1);
        Timeline t = new Timeline(List.of(roar, kick), List.of(new Hank.Say(clip, 5, true)));
        assertEquals(List.of(), t.until(-1.1));
        assertEquals(List.of(new Timeline.Crowds(kick)), t.until(-1));
        assertEquals(List.of(), t.until(-1));
        assertEquals(List.of(new Timeline.Crowds(roar), new Timeline.Whistle(5)), t.until(6));
        assertEquals(List.of(new Timeline.Word(5 + Hank.WHISTLE, clip, true)), t.until(100));
        assertEquals(List.of(), t.until(1000));
    }
}
