package com.dierks.homecraft.emote;

/** One moment of a move, for the pictures of the screen ({@code pack.EmotePainter}). */
public final class EmoteStills {

    private EmoteStills() {
    }

    public static Pose at(Emote e, double tick) {
        return EmoteMoves.body(e).at(tick);
    }
}
