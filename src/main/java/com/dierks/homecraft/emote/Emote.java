package com.dierks.homecraft.emote;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Every move there is, in the order of the pictures. What the body does is {@link EmoteMoves}; what is heard and seen with it
 * is {@link EmoteBeats}; its picture is {@code pack.EmoteArt}'s.
 */
public enum Emote {
    FLEX("flex", "Flex", Material.IRON_CHESTPLATE),
    CHEER("cheer", "Hooray!", Material.FIREWORK_ROCKET),
    KISS("kiss", "Blow a Kiss", Material.POPPY),
    WAVE("wave", "Wave", Material.FEATHER),
    CLAP("clap", "Clap", Material.NOTE_BLOCK),
    /** In a skirt it is {@link #CURTSY}. */
    BOW("bow", "Bow", Material.GOLDEN_HELMET),
    TWIRL("twirl", "Twirl", Material.ENDER_PEARL),
    DANCE("dance", "Silly Dance", Material.JUKEBOX),
    LAUGH("laugh", "Laugh", Material.SLIME_BALL),
    FIVE("highfive", "High Five", Material.RABBIT_FOOT),
    HUG("hug", "Hug", Material.CAKE),
    // not to be picked: what a skirt makes of a bow, how a kiss is caught, and a hug alone
    CURTSY("curtsy", "Curtsy", Material.GOLDEN_HELMET),
    CATCH("catch", "Catch", Material.POPPY),
    /** A hug nobody came for: the arms close round oneself. */
    SNUG("snug", "Hug Yourself", Material.CAKE);

    private final String id;
    private final String title;
    private final Material plain;

    Emote(String id, String title, Material plain) {
        this.id = id;
        this.title = title;
        this.plain = plain;
    }

    /** Its word in {@code /hcm emote} and in the pack. */
    public String id() {
        return id;
    }

    /** For whoever reads. */
    public String title() {
        return title;
    }

    /** What its tile is without the pack. */
    public Material plain() {
        return plain;
    }

    /** Whether it is on the screen and in the command. */
    public boolean picked() {
        return this != CURTSY && this != CATCH && this != SNUG;
    }

    /** Whether it takes two: it is held out until somebody comes. */
    public boolean two() {
        return this == FIVE || this == HUG;
    }

    /** What it is for somebody in a skirt, or not. */
    public Emote dressed(boolean skirt) {
        return this == BOW && skirt ? CURTSY : this;
    }

    /** Those with a picture, in the screen's order. */
    public static List<Emote> all() {
        List<Emote> out = new ArrayList<>();
        for (Emote e : values()) {
            if (e.picked()) {
                out.add(e);
            }
        }
        return out;
    }

    /** One that can be picked, by its word ({@code five} and {@code curtsy} do as well), or null. */
    public static Emote byId(String word) {
        String w = word == null ? "" : word.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        if (w.equals("five")) {
            return FIVE;
        }
        for (Emote e : values()) {
            if (e.id.equals(w)) {
                return e == CURTSY ? BOW : e.picked() ? e : null;
            }
        }
        return null;
    }
}
