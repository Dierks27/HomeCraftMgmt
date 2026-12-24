package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.castle.CastleSite.Area;
import com.dierks.homecraft.games.castle.CastleSite.Spot;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Everything a {@link CastleRoom} is made with. A new activity is one class:
 *
 * <pre>{@code
 * final class RoyalBall implements CastleRoom {
 *     private final CastleKit kit;
 *     private final CastleSet set;
 *
 *     RoyalBall(CastleKit kit) {
 *         this.kit = kit;
 *         this.set = kit.set();                       // its props, figures and "in a moment"
 *         kit.taps().answer("frog:", tap -> ...);     // what a tap on its things does
 *     }
 *     public CastleActivity activity() { return CastleActivity.BALL; }  // Lady Thimble may lead somebody to it
 *     public void second() { set.props().put(...); }                    // what should stand, said once a second
 *     public void left(UUID player) { ... }                             // wait for them no more
 *     public void stop() { ... }                                        // forget the round (what stands goes by itself)
 *                                                                       // visitors may still be in, and it can come twice
 * }
 * }</pre>
 * and when a round is won, {@code kit.evening().finished(players, activity(), level)}: the flower, the rose, the count, the
 * tokens are all behind that one call.
 */
final class CastleKit {

    private final Supplier<CastleSite> site;
    private final Supplier<List<Player>> visitors;
    private final CastleStage stage;
    private final CastleHands hands;
    private final CastleTaps taps;
    private final CastleLevels levels;
    private final CastleScreens screens;
    private final Random random;
    private final List<CastleSet> sets = new ArrayList<>();
    private CastleEvening evening;
    private final CastleSeats seats;
    private final CastleStory story = new CastleStory();
    private Supplier<CastleSettings> settings = CastleSettings::defaults;
    private LadyThimble hostess;

    CastleKit(Supplier<CastleSite> site, Supplier<List<Player>> visitors, CastleStage stage, CastleTaps taps,
              CastleLevels levels, CastleScreens screens, Random random) {
        this.site = site;
        this.visitors = visitors;
        this.stage = stage;
        this.hands = new CastleHands(stage);
        this.taps = taps;
        this.levels = levels;
        levels.visitors(() -> visitors.get().stream().map(Player::getUniqueId).toList());
        this.screens = screens;
        this.random = random;
        this.evening = new CastleEvening(this);
        this.seats = new CastleSeats(this);
    }

    /** Every named place, in the world. Never null while anybody visits. */
    CastleSite site() {
        return site.get();
    }

    /** Sounds, sparkles, lids and bells, what is on a head, where a player stands. */
    CastleStage stage() {
        return stage;
    }

    /** What each visitor carries, whichever room it is of. */
    CastleHands hands() {
        return hands;
    }

    CastleTaps taps() {
        return taps;
    }

    /** How hard each activity is. */
    CastleLevels levels() {
        return levels;
    }

    /** The one call an activity makes when it is done. */
    CastleEvening evening() {
        return evening;
    }

    /** What was begun and not finished: each activity says how far it is. */
    CastleStory story() {
        return story;
    }

    /** Every cushion one can sit on, and who sits where. */
    CastleSeats seats() {
        return seats;
    }

    /** The screens with pictures to choose from. */
    CastleScreens screens() {
        return screens;
    }

    /** The castle's settings as they are now ({@code games.castle}). */
    CastleSettings settings() {
        return settings.get();
    }

    void settings(Supplier<CastleSettings> settings) {
        this.settings = settings;
    }

    /** Lady Thimble, for something she does herself ({@link LadyThimble#attend}); {@code null} when nobody made her. */
    LadyThimble hostess() {
        return hostess;
    }

    void hostess(LadyThimble lady) {
        this.hostess = lady;
    }

    Random random() {
        return random;
    }

    /** A new set of things that stand, for whoever asks to keep. */
    CastleSet set() {
        CastleSet s = new CastleSet(stage, taps);
        sets.add(s);
        return s;
    }

    /** Everybody visiting now. */
    List<Player> visitors() {
        return visitors.get();
    }

    /** The visitors in one part of the castle now. */
    List<Player> visitors(Area area) {
        List<Player> out = new ArrayList<>();
        for (Player p : visitors()) {
            Spot at = stage.where(p);
            if (at != null && site().area(at.x(), at.y(), at.z()) == area) {
                out.add(p);
            }
        }
        return out;
    }

    /** The visitor nearest to {@code spot} within {@code far} blocks over the floor and 4 up or down, or {@code null}. */
    Player nearest(Spot spot, double far) {
        Player best = null;
        double least = far;
        for (Player p : visitors()) {
            Spot at = stage.where(p);
            if (at != null && Math.abs(at.y() - spot.y()) <= 4 && at.from(spot) <= least) {
                least = at.from(spot);
                best = p;
            }
        }
        return best;
    }

    // ---- the castle's --------------------------------------------------------------------------------------------------------

    void tick() {
        List.copyOf(sets).forEach(CastleSet::tick);
    }

    void second() {
        List.copyOf(sets).forEach(CastleSet::second);
    }

    /** Whatever anybody left standing goes, what anybody chose too, and every lid is down. */
    void clear() {
        sets.forEach(CastleSet::clear);
        hands.clear();
        levels.clear();
        stage.lidsDown();
    }
}
