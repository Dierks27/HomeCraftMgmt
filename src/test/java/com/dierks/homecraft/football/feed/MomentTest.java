package com.dierks.homecraft.football.feed;

import com.dierks.homecraft.football.Play;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** "Third quarter, 7:42": the way a play is told of. */
class MomentTest {

    @Test
    void howPeopleWriteIt() {
        Moment m = new Moment(3, 462);
        for (String s : List.of("q3 7:42", "Q3 7:42", "3 7:42", "3rd 7:42", "3q 7:42", "q3, 7:42", " quarter 3 07:42 ", "3rd quarter 7:42", "q3-7:42", "q3 @ 7:42")) {
            assertEquals(m, Moment.parse(s), s);
        }
        assertEquals(new Moment(5, 300), Moment.parse("ot 5:00"));
        assertEquals(new Moment(6, 300), Moment.parse("OT2 5:00"));
        assertEquals(new Moment(1, 900), Moment.parse("1 15:00"));
        assertEquals(new Moment(2, 9), Moment.parse("2nd :09"));
        for (String s : new String[]{null, "", "touchdown", "7:42", "q3", "0 5:00", "q3 7:62", "q3 17:00", "12", "q3 7.42", "45 7:42"}) {
            assertNull(Moment.parse(s), s);
        }
    }

    @Test
    void theNearestPlay() {
        Tape t = GameReader.game(FootballFiles.read(FootballFiles.CLOSE));
        int asked = 0;
        for (int i = 0; i < t.plays().size(); i++) {
            Play p = t.plays().get(i);
            if (p.kind().acted()) {
                Play found = t.plays().get(Moment.parse(p.quarter() + " " + p.clock()).nearest(t));
                assertEquals(p.quarter() + " " + p.clock(), found.quarter() + " " + found.clock());
                assertTrue(found.kind().acted());
                asked++;
            }
        }
        assertTrue(asked > 100);
        // a few seconds beside it is good enough, and it never leaves the quarter
        Play p = t.plays().get(new Moment(3, 462).nearest(t));
        assertEquals(3, p.quarter());
        assertEquals(462, Moment.clock(p.clock()), 45);
        assertEquals(0, new Moment(1, 900).nearest(t));
        assertEquals(4, t.plays().get(new Moment(4, 0).nearest(t)).quarter());
        assertEquals(-1, new Moment(5, 300).nearest(t), "no overtime in that game");
        assertTrue(new Moment(5, 300).nearest(GameReader.game(FootballFiles.read(FootballFiles.OVERTIME))) > 0);
    }

    @Test
    void aClockThatIsNone() {
        assertEquals(-1, Moment.clock(null));
        assertEquals(-1, Moment.clock("Final"));
        assertEquals(9, Moment.clock("0:09"));
        assertEquals(-1, new Moment(1, 900).nearest(GameReader.game(FootballFiles.until(FootballFiles.CLOSE, 0, "pre").toString())));
    }
}
