package com.dierks.homecraft.football.remote;

import com.dierks.homecraft.football.Play.Side;
import com.dierks.homecraft.football.tv.Mark;
import com.dierks.homecraft.pack.RemoteArt.Big;

/** What picture and whose colours a big play has on the remote, out of the few words that are told of it. Pure. */
public final class Rundown {

    private Rundown() {
    }

    public static Big kind(Mark m) {
        String w = m.words();
        if (w.startsWith("touchdown")) {
            return Big.TOUCHDOWN;
        }
        if (w.startsWith("safety")) {
            return Big.SAFETY;
        }
        if (w.contains("blocked")) {
            return Big.BLOCKED;
        }
        if (w.startsWith("field goal")) {
            return Big.FIELD_GOAL;
        }
        if (w.startsWith("interception") || w.endsWith(" lost")) {
            return Big.TURNOVER;
        }
        return w.startsWith("stopped") || w.startsWith("missed") || w.startsWith("sack") ? Big.STOP : Big.LONG;
    }

    /** The team that made it: the one with the ball, or those who took it away, stopped it, or brought a kick back. */
    public static Side maker(Mark m) {
        if (m.td() != Side.NONE) {
            return m.td();
        }
        boolean kick = switch (m.kind()) {
            case KICKOFF, PUNT -> true;
            default -> false;
        };
        boolean others = switch (kind(m)) {
            case TOUCHDOWN, FIELD_GOAL -> false;
            case TURNOVER -> !kick; // a kick that is lost is lost by those who were to catch it
            case LONG -> kick;
            case STOP, SAFETY, BLOCKED -> true;
        };
        return others ? m.offense().other() : m.offense();
    }

    /** "Q1" to "Q4", or "OT": the word on the button. */
    public static String quarter(Mark m) {
        return m.quarter() <= 4 ? "Q" + m.quarter() : "OT";
    }
}
