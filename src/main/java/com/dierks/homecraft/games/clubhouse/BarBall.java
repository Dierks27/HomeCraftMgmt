package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.world.WorldEntities;
import com.dierks.homecraft.pack.StadiumArt;
import com.dierks.homecraft.util.Keys;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.List;

/**
 * The football on the Parlor's bar, on a tee, turning slowly: the way to the stadium ({@link Stadium}). Only whoever may go there
 * ever sees it or can click it.
 */
final class BarBall {

    /** Its place on the counter, between two stools. */
    static final int ROW = ClubhousePlanner.MAIN_Z + 17;
    private static final float SIZE = 0.62f;
    /** Ticks for a quarter of a turn. */
    private static final int QUARTER = 40;

    private final Clubhouse club;
    private final Viewers shown;
    private ItemDisplay ball;
    private Interaction tap;
    private int quarter;

    BarBall(Clubhouse club) {
        this.club = club;
        this.shown = new Viewers(club.plugin());
    }

    /** Twice a second. @param may who may go there and is in the Parlor now */
    void show(World w, ClubhouseRoom house, Collection<? extends Player> may) {
        if (may.isEmpty() || house.site() == null) {
            remove();
            return;
        }
        double x = house.site().box().minX() + SecretParlor.BAR_X + 0.5;
        double y = house.site().box().minY() + SecretParlor.FLOOR + 2;
        double z = house.site().box().minZ() + ROW + 0.5;
        if (ball == null || !ball.isValid() || !tap.isValid()) {
            remove();
            Location at = new Location(w, x, y, z);
            if (!w.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) {
                return;
            }
            ball = w.spawn(at, ItemDisplay.class, e -> {
                hide(e);
                e.setBillboard(Display.Billboard.FIXED);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                e.setItemStack(StadiumDress.StadiumItems.of(StadiumArt.BALL, List.of()));
                e.setTransformation(turned());
            });
            tap = w.spawn(at, Interaction.class, e -> {
                hide(e);
                e.setInteractionWidth(0.8f);
                e.setInteractionHeight(0.75f);
                e.setResponsive(true);
                e.getPersistentDataContainer().set(Keys.CLUB_TAP, PersistentDataType.STRING, Stadium.TAP_GO);
            });
        }
        shown.only(may, List.of(ball, tap));
    }

    private void hide(Entity e) {
        e.setVisibleByDefault(false); // first: nobody ever hears of it but those it is shown to
        WorldEntities.tag(e, club, null);
        e.setPersistent(false);
    }

    private Transformation turned() {
        return new Transformation(new Vector3f(0, SIZE / 2, 0), new Quaternionf().rotateY((float) (quarter * Math.PI / 2)), new Vector3f(SIZE), new Quaternionf());
    }

    void turn(int ticks) {
        if (ball != null && ticks % QUARTER == 0) {
            quarter++;
            ball.setInterpolationDelay(0);
            ball.setInterpolationDuration(QUARTER);
            ball.setTransformation(turned());
        }
    }

    void remove() {
        if (ball != null) {
            ball.remove();
            tap.remove();
        }
        ball = null;
        tap = null;
        shown.clear();
    }
}
