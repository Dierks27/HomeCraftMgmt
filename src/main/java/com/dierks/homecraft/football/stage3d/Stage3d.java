package com.dierks.homecraft.football.stage3d;

import org.bukkit.entity.Player;

import java.util.Collection;

/**
 * A field with men on it somewhere in a world, as big as its {@link Place} says. Only those it is shown to are ever told of it,
 * nothing of it is saved, and {@link #remove} takes all of it away. All on the main thread.
 */
public interface Stage3d {

    /** What a man is made of: one figure for each way he holds himself, or six parts that swing. */
    enum Men { FIGURES, PARTS }

    Place place();

    /** Is all of it still there? */
    boolean alive();

    /** Puts everything there, seen by nobody yet; the teams' colours are asked of the first moment. */
    void raise(Tableau first);

    /** Shows it to these and nobody else. */
    void viewers(Collection<? extends Player> now);

    /** @param glide ticks to glide from where things are, or 0: everything is there at once */
    void draw(Tableau now, int glide);

    void remove();

    /** How many things stand there, for the tests and the status. */
    int entities();

    /** A field nobody sees: for a test, and until the real one is there. */
    static Stage3d none(Place place) {
        return new Stage3d() {
            private boolean up;

            @Override
            public Place place() {
                return place;
            }

            @Override
            public boolean alive() {
                return up;
            }

            @Override
            public void raise(Tableau first) {
                up = true;
            }

            @Override
            public void viewers(Collection<? extends Player> now) {
            }

            @Override
            public void draw(Tableau now, int glide) {
            }

            @Override
            public void remove() {
                up = false;
            }

            @Override
            public int entities() {
                return 0;
            }
        };
    }
}
