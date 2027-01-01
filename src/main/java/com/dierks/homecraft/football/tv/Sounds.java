package com.dierks.homecraft.football.tv;

import com.dierks.homecraft.football.feed.Tape;
import com.dierks.homecraft.football.show.Show;
import org.bukkit.entity.Player;

import java.util.Collection;

/** What is to be heard with the picture; {@link FootballTv} tells it what is on, and knows no more of it. */
public interface Sounds {

    /** Every tick: who hears it, and where the screen hangs. Nobody: silence at once, and the wall may be null. */
    void hear(Collection<? extends Player> now, TvStage.Wall wall);

    /**
     * A showing begins.
     *
     * @param from  the second of the show it would begin at
     * @param round 1 the first time, 2 when the play is shown again, and so on
     * @return the second to begin it at, never later than {@code from}
     */
    double begins(Tape tape, int index, Show show, double from, int round);

    /** The picture is at this second. */
    void at(double t);

    // ---- a whole game that goes on by itself -------------------------------------------------------------------------

    /** Somebody comes in while this scene is on already: the stadium from that second on, and no word about it. */
    default void joins(Tape tape, int index, Show show, double from) {
    }

    /** Nobody plays from this second on, for nobody knows how long. {@code index}: the play shown last, -1 before the first. */
    default void waits(Tape tape, int index, double from) {
    }

    /** The final score is on the screen. */
    default void ends(Tape tape) {
    }

    /** Something sweeps over the screen. @param loud 0 to 1 */
    default void whoosh(double loud) {
    }

    /** How loud the murmur is, 0 to 1, from its next piece on. */
    default void murmur(double loud) {
    }

    /** How fast the picture goes. 0: it stands still and is silent; at any other speed than 1 nobody talks. */
    default void pace(double now) {
    }

    /** Another play than the next one was asked for: what still sounds of the old one stops, the murmur goes on. */
    void cut();

    /** What Hank is saying just now, or "". */
    String words();

    /** A television without a loudspeaker. */
    Sounds NONE = new Sounds() {
        @Override
        public void hear(Collection<? extends Player> now, TvStage.Wall wall) {
        }

        @Override
        public double begins(Tape tape, int index, Show show, double from, int round) {
            return from;
        }

        @Override
        public void at(double t) {
        }

        @Override
        public void cut() {
        }

        @Override
        public String words() {
            return "";
        }
    };
}
