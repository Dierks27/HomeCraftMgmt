package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;
import com.dierks.homecraft.pack.ClubModels;

import java.util.ArrayList;
import java.util.List;

/**
 * The pictures that show a child who can't read the way about the tall Clubhouse (plan 20), besides the two over the
 * archways ({@link ClubhousePlanner#door}): a pink bottle at the bar's silly drinks, a princess dress at the Rose Corner's
 * mirror, and a small gold cup over the mouth of the Mini World's cave, where the tiny door goes up to the trophy hall. A
 * lower house has none of them. Pure: {@link SideRooms} hangs them.
 */
final class WaySigns {

    static final String BAR = "bar";
    static final String DRESS = "dress";
    static final String CUPS = "cups";

    /** The bottle hangs farthest from the arrivals' way: a little larger. */
    static final float BAR_SIZE = 1.25f;

    /** One picture: what it points to, its model, its middle and the way it looks, how much larger than its own size. */
    record Sign(String what, ClubModels.Model model, ClubhousePlanner.Place3 at, float size) {
    }

    private WaySigns() {
    }

    /** The pictures of the house in {@code box}, with {@code rooms} built: each only with the room it points to. */
    static List<Sign> of(Box box, ClubhousePlanner.Rooms rooms) {
        List<Sign> out = new ArrayList<>();
        if (!ClubhousePlanner.high(box)) {
            return out;
        }
        out.add(new Sign(BAR, ClubModels.bar(), GrandHall.barSign(box), BAR_SIZE));
        out.add(new Sign(DRESS, ClubModels.dress(), GrandHall.roseSign(box), 1f));
        if (rooms.secret()) {
            out.add(new Sign(CUPS, ClubModels.door(false), KidsWing.cupSign(box), KidsWing.CUP_SIGN));
        }
        return out;
    }

    /**
     * The picture over the archway of the house in {@code box}: the joystick, or for the Party Room the giant toadstool of
     * its Mini World (its cups are in the trophy hall upstairs). A wing at its old size still has the cups in that room, and
     * the cup over its archway; so does a room the owner built ({@code null}).
     */
    static ClubModels.Model archway(Box box, boolean arcade) {
        return arcade || box == null || !ClubhousePlanner.grown(box) ? ClubModels.door(arcade) : ClubModels.party();
    }
}
