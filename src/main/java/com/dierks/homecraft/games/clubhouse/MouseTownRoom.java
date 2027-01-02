package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

/**
 * Mouse Town's box under the great house ({@link MouseTown}), {@link ClaimedBox claimed} once the house over it stands. An
 * owner-built Clubhouse, a lower one and one without its Party Room have none. It goes wherever the house goes.
 */
final class MouseTownRoom extends ClaimedBox {

    static final String CLAIM_KEY = ClubhouseRoom.META_PREFIX + "mice.claim";

    MouseTownRoom(RoomHost host, ClubhouseSettings settings) {
        super(host, settings.miceBox(), "Mouse Town", CLAIM_KEY);
    }

    /** Whether {@code room} is a house that has a town: the great one, HCM's own, its Party Room built. */
    static boolean wanted(ClubhouseRoom room) {
        return room != null && room.open() && !room.hand() && room.site() != null && ClubhousePlanner.high(room.site().box())
                && room.miniWorld() != null;
    }

    @Override
    boolean belongs(ClubhouseRoom room) {
        return wanted(room);
    }

    @Override
    Box where(ClubhouseRoom room) {
        return MouseTown.under(room.site().box());
    }

    @Override
    ClubhouseSite plan(Box box) {
        return MouseTown.plan(box);
    }

    @Override
    String ready() {
        return "open (" + box().describe() + ", " + TownPlaces.PLACES.size() + " hiding places)";
    }
}
