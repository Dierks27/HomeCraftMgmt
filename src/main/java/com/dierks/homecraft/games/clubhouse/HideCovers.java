package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What the hiding places' curtains, doors and leaves hide just now (plan 20; pure): every closed cover ends a line of
 * sight that comes to it from outside, as its picture does for a player's eyes; an open one, and one whose picture isn't
 * there, hides nothing. Hide and Seek asks it on top of the world's own blocks, so nobody is ever found through a curtain
 * and nobody is hidden by one that isn't drawn.
 */
final class HideCovers {

    /** A house with no covers at all. */
    static final HideCovers NONE = new HideCovers(null, List.of());

    private final Box box;
    private final List<HidePlace> places;
    private final Set<String> open = new HashSet<>();
    private final Set<String> missing = new HashSet<>();

    HideCovers(Box box, List<HidePlace> places) {
        this.box = box;
        this.places = List.copyOf(places);
    }

    /** The covers of the house {@code site}, all closed. */
    static HideCovers of(ClubhouseSite site) {
        List<HidePlace> all = HidePlaces.of(site);
        return all.isEmpty() ? NONE : new HideCovers(site.box(), all);
    }

    Box box() {
        return box;
    }

    List<HidePlace> places() {
        return places;
    }

    /** Whether there is anything to hide behind but blocks. */
    boolean any() {
        return !places.isEmpty();
    }

    /** {@code key}'s cover is open now, or shut again. */
    void open(String key, boolean on) {
        if (box != null) { // (a house with none has nobody's state to keep)
            if (on) {
                open.add(key);
            } else {
                open.remove(key);
            }
        }
    }

    /** The picture of {@code key} is gone (a chunk away, just loading) or back. */
    void missing(String key, boolean gone) {
        if (box != null) {
            if (gone) {
                missing.add(key);
            } else {
                missing.remove(key);
            }
        }
    }

    /** Whether {@code p} is closed now. */
    boolean closed(HidePlace p) {
        return p.closed() && !open.contains(p.key()) && !missing.contains(p.key());
    }

    /** Whether a closed cover ends the line from {@code a} to {@code b} (the world's own places). */
    boolean stops(double ax, double ay, double az, double bx, double by, double bz) {
        if (places.isEmpty()) {
            return false;
        }
        double x = box.minX();
        double y = box.minY();
        double z = box.minZ();
        for (HidePlace p : places) {
            if (!closed(p)) {
                continue;
            }
            for (HidePlace.Cover c : p.covers()) {
                if (c.stops(ax - x, ay - y, az - z, bx - x, by - y, bz - z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The place with something closed before it that feet at {@code p} are in, or {@code null}. */
    HidePlace behind(WalkGrid.Point p) {
        for (HidePlace h : places) {
            if (h.closed() && h.holds(box, p.x(), p.y(), p.z())) {
                return h;
            }
        }
        return null;
    }

    /** Whether feet at {@code p} are in a place that is closed now. */
    boolean shuts(WalkGrid.Point p) {
        HidePlace h = behind(p);
        return h != null && closed(h);
    }
}
