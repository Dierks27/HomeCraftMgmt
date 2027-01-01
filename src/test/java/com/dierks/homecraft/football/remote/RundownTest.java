package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.Play.Kind;
import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.tv.Mark;
import com.dierks.homecraft.pack.RemoteArt.Big;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RundownTest {

    private static void is(Big kind, Side by, Kind k, String words) {
        Mark m = new Mark("1", 2, "7:56", k, Side.HOME, words.startsWith("touchdown") ? by : Side.NONE, words, false, true);
        assertEquals(kind, Rundown.kind(m), words);
        assertEquals(by, Rundown.maker(m), words);
    }

    /** The home side had the ball in all of them: whose colours has the button? */
    @Test
    void eachHasItsPictureAndTheColoursOfThoseWhoMadeIt() {
        is(Big.TOUCHDOWN, Side.HOME, Kind.PASS, "touchdown, Chase 13 yards");
        is(Big.TOUCHDOWN, Side.AWAY, Kind.INTERCEPTION, "touchdown after an interception, Hamilton 98 yards");
        is(Big.TOUCHDOWN, Side.HOME, Kind.FUMBLE, "touchdown after a fumble, Brown 2 yards");
        is(Big.TOUCHDOWN, Side.AWAY, Kind.KICKOFF, "touchdown on a kickoff, Jones 99 yards");
        is(Big.FIELD_GOAL, Side.HOME, Kind.FIELD_GOAL, "field goal, 31 yards");
        is(Big.BLOCKED, Side.AWAY, Kind.FIELD_GOAL, "field goal blocked");
        is(Big.BLOCKED, Side.AWAY, Kind.PUNT, "punt blocked");
        is(Big.TURNOVER, Side.AWAY, Kind.INTERCEPTION, "interception, Hamilton");
        is(Big.TURNOVER, Side.AWAY, Kind.FUMBLE, "fumble lost");
        is(Big.TURNOVER, Side.HOME, Kind.PUNT, "punt lost");
        is(Big.LONG, Side.HOME, Kind.RUN, "run, Henry 44 yards");
        is(Big.LONG, Side.AWAY, Kind.PUNT, "punt brought back, Wallace 31 yards");
        is(Big.STOP, Side.AWAY, Kind.INCOMPLETE, "stopped on fourth down");
        is(Big.SAFETY, Side.AWAY, Kind.SACK, "safety");
    }

    @Test
    void theQuarterOnTheButton() {
        assertEquals("Q3", Rundown.quarter(new Mark("1", 3, "", Kind.RUN, Side.HOME, Side.NONE, "", false, true)));
        assertEquals("OT", Rundown.quarter(new Mark("1", 6, "", Kind.RUN, Side.HOME, Side.NONE, "", false, true)));
    }
}
