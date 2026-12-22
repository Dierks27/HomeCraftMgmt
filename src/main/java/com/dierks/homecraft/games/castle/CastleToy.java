package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import com.dierks.homecraft.games.clubhouse.CastleToySpot;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The toy castle in the Clubhouse, one tap to the real one: the model on its little island, a cherry-pink sparkle, and a
 * tap box over it. It stands while somebody is near it and the castle is open, and is gone otherwise.
 *
 * <p>It is the one thing of the castle's that stands somewhere else, so it has a set of its own ({@link CastleSet}), which
 * {@link Castle} ticks whether or not anybody visits the castle: while nobody is in the Clubhouse that is one look a second.
 */
final class CastleToy {

    static final String KEY = "toy";
    /** Somebody this near its place, and it stands (blocks): the whole of the Clubhouse. */
    static final double NEAR = 60;
    static final double SCALE = 1.1;

    private final CastleStage stage;
    private final CastleSet set;
    private final Supplier<CastleToySpot.Place> place;
    private int seconds;

    /**
     * @param place where it goes, or {@code null} while there is no place or the castle isn't open
     * @param go    takes somebody to the castle
     */
    CastleToy(CastleStage stage, CastleTaps taps, Supplier<CastleToySpot.Place> place, Consumer<Player> go) {
        this.stage = stage;
        this.set = new CastleSet(stage, taps);
        this.place = place;
        taps.anyone(KEY, tap -> {
            stage.sound(tap.player(), "block.amethyst_block.chime", 0.9, 1.2);
            set.props().bounce(KEY);
            go.accept(tap.player());
        });
    }

    void tick() {
        set.tick();
    }

    void second() {
        CastleToySpot.Place p = place.get();
        Spot at = p == null ? null : new Spot(p.x(), p.y(), p.z(), p.yaw(), 0);
        if (at == null || !near(at)) {
            set.clear();
            return;
        }
        set.props().put(KEY, Prop.art("castle_toy", at).scale(SCALE).light(15));
        set.props().tap(KEY, at, CastleToySpot.TAP_W, CastleToySpot.TAP_H, KEY);
        set.props().second();
        if (++seconds % 3 == 0) {
            stage.sparkle(at.plus(0, 1.6, 0), Particle.CHERRY_LEAVES, 2, 0.5, 0);
        }
    }

    private boolean near(Spot at) {
        for (Player v : stage.viewers()) {
            Spot w = stage.where(v);
            if (w != null && w.from(at) <= NEAR) {
                return true;
            }
        }
        return false;
    }

    void clear() {
        set.clear();
    }
}
