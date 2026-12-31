package com.dierks.homecraft.football.tv;

import org.bukkit.entity.Player;

import java.util.Collection;

/** Whatever a {@link Picture} is drawn on: the {@link TvStage}, or nothing at all in a test. */
public interface Screen {

    TvStage.Wall wall();

    /** Is all of it still there? */
    boolean alive();

    void raise(Picture picture);

    /** Shows it to these and nobody else. */
    void viewers(Collection<? extends Player> now);

    /** @param glide ticks to glide from where things are, or 0: everything is there at once */
    void draw(Picture picture, int glide);

    void remove();
}
