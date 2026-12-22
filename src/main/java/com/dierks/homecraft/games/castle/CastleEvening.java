package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleProps.Prop;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What finishing something means. An activity makes one call, {@link #finished}, and knows nothing more about it.
 *
 * <p><b>For now</b> that is a cheer, the count that ends the gentle first go ({@link CastleLevels#done}), and that
 * activity's rose in the hall window, which stays lit until all three are and the castle is empty. The flower to plant,
 * the tokens, the evening sky, the bell and the gifts belong in here too, and come later without any activity changing.
 */
final class CastleEvening implements CastleRoom {

    private final CastleKit kit;
    private final CastleSet set;
    private final Set<CastleActivity> lit = EnumSet.noneOf(CastleActivity.class);

    CastleEvening(CastleKit kit) {
        this.kit = kit;
        this.set = kit.set();
    }

    /**
     * {@code players} finished {@code activity} together: once each, whoever is still visiting. Call it at the moment it
     * is done, before any show, so a restart in the middle of the show loses nothing.
     */
    void finished(Collection<Player> players, CastleActivity activity) {
        if (players.isEmpty()) {
            return;
        }
        boolean first = lit.add(activity);
        for (Player p : players) {
            kit.levels().done(p.getUniqueId(), activity);
            Spot at = kit.stage().where(p);
            if (at != null) {
                kit.stage().sparkle(at.plus(0, 2.2, 0), Particle.CHERRY_LEAVES, 30, 1.2, 0);
                kit.stage().sparkle(at.plus(0, 1.6, 0), Particle.HEART, 3, 0.5, 0);
            }
            kit.stage().sound(p, "entity.player.levelup", 0.5, 1.6);
        }
        roses();
        if (first && set.props().has(rose(activity))) {
            set.props().bounce(rose(activity));
        }
    }

    /** Whether this activity's rose is lit. */
    boolean lit(CastleActivity activity) {
        return lit.contains(activity);
    }

    /** The first of these whose rose isn't lit, or {@code null} when they all are. */
    CastleActivity next(List<CastleActivity> offered) {
        for (CastleActivity a : offered) {
            if (!lit.contains(a)) {
                return a;
            }
        }
        return null;
    }

    private static String rose(CastleActivity a) {
        return "rose." + a.id();
    }

    /** The three roses before the hall's round window. */
    private void roses() {
        List<Spot> places = kit.site().roses();
        for (CastleActivity a : CastleActivity.values()) {
            boolean on = lit.contains(a);
            Prop p = Prop.art(on ? "castle_rose_lit" : "castle_rose", places.get(a.ordinal()).plus(0, 0.6, 0)).scale(2.2);
            set.props().put(rose(a), on ? p.light(15) : p);
        }
    }

    @Override
    public void second() {
        roses();
    }

    @Override
    public void stop() {
        if (lit.size() == CastleActivity.values().length) {
            lit.clear(); // the next evening begins
        }
    }
}
