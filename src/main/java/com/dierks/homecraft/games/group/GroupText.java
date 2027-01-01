package com.dierks.homecraft.games.group;

import java.util.List;

/** What playing together says (0.68.0), in one place: every key fact is in an item NAME, for Bedrock. */
public final class GroupText {

    public static final String NAME = "Play together";

    public static final List<String> RULES = List.of("One group for every game: pick a picture,",
            "and everyone goes there together.", "Family comes along by itself; friends",
            "get a short countdown and \"Not this one\".", "Leave any time: the red door, or /hcm group leave.");

    private GroupText() {
    }

    /** The Together tab's first tile: "&amp;dPlay together &amp;7- you and 1 other". */
    public static String tile(int groupSize) {
        return "&d" + NAME + " &7- " + (groupSize <= 1 ? "pick a game for your group"
                : "you and " + (groupSize - 1) + " other" + (groupSize == 2 ? "" : "s"));
    }

    /** A game tile's name: its name, and how many it takes. */
    public static String entryName(GroupCatalog.Entry e) {
        if (e.why() != null) {
            return "&7" + e.name() + " &8- " + e.why();
        }
        return "&a" + e.name() + " &7- up to " + e.max();
    }

    /** What sort of game a tile is, in a word or two (its first lore line). */
    public static String kindLine(GroupCatalog.Kind kind) {
        return switch (kind) {
            case RACE -> "&7A race: one 3-2-1 for everyone.";
            case DROPPER -> "&7Drop together: whoever lands waits for the others.";
            case GOLF -> "&7Mini golf: everyone plays the same hole.";
            case HIDE_SEEK -> "&7In the Clubhouse's Party Room.";
            case HIDE_OUT -> "&7At home, right where you stand.";
            case SNOWBALL -> "&7In the Hub.";
            case LAVA -> "&7In its playroom.";
            case FLOORS -> "&7In its arena.";
            case CASTLE -> "&7A visit to the castle together.";
        };
    }
}
