package com.dierks.homecraft.games.clubhouse;

import com.dierks.homecraft.games.gen.api.Box;

import java.util.function.BooleanSupplier;

/**
 * The stadium's box ({@link StadiumPlan}), {@link ClaimedBox claimed} far from everything once the house stands with the Parlor
 * that leads to it, and when nothing else is being built.
 */
final class StadiumRoom extends ClaimedBox {

    static final String CLAIM_KEY = ClubhouseRoom.META_PREFIX + "stadium.claim";

    private final ClubhouseSettings settings;
    private final BooleanSupplier turn;

    /** @param turn is it its turn: is Mouse Town done? */
    StadiumRoom(RoomHost host, ClubhouseSettings settings, BooleanSupplier turn) {
        super(host, settings.stadiumBox(), "the stadium", CLAIM_KEY);
        this.settings = settings;
        this.turn = turn;
    }

    @Override
    boolean belongs(ClubhouseRoom room) {
        return settings.stadium() && room != null && room.open() && !room.hand() && room.videoWall() != null;
    }

    @Override
    boolean turn(ClubhouseRoom room) {
        return turn.getAsBoolean();
    }

    @Override
    Box where(ClubhouseRoom room) {
        return settings.stadiumBox();
    }

    @Override
    ClubhouseSite plan(Box box) {
        return StadiumPlan.plan(box);
    }

    @Override
    String ready() {
        return "open (" + box().describe() + ")";
    }
}
