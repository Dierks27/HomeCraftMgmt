package com.dierks.homecraft.wand;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Magic Wand's spells (the owner: "She is going into her princess phase ... She takes her little magic wand
 * everywhere!!"). Every spell is harmless: a picture in the air, a gentle nudge, or a change that puts itself back.
 * None places a block, hurts anything, helps in a fight or works in an HCM game.
 *
 * <p>Lilah is four and can't read, so a spell is its picture ({@code pack.WandArt}: {@code hcm:wand_<id>}), its colour
 * and its one symbol on the action bar. The order here is the order of the Spell School: three are known from the start
 * (Sparkle, Bubbles and Dance), each of the others is learned by its little picture quest ({@link Quest}), one at a time.
 *
 * <p>A spell is stored by its {@link #id()} (what a player has learned) and its {@link #number()} (the one chosen); both
 * stay as they are for good. A new spell goes at the end with the next number.
 */
public enum Spell {

    /** A trail of stars along where she points. */
    SPARKLE("sparkle", 1, "Sparkle", "\u2726", "&e", 0xFFD93B, Touch.NOTHING, 1.0, Material.NETHER_STAR, null),
    /** Bubbles that float up and pop, and wash off whatever other spell is on somebody ({@link WandWash}). */
    BUBBLES("bubbles", 2, "Bubbles", "\u25CB", "&b", 0x7FD8FF, Touch.NOTHING, 2.0, Material.HEART_OF_THE_SEA, null),
    /** Flowers come up on the grass for a little while, and fade. */
    BLOOM("bloom", 3, "Bloom", "\u273F", "&d", 0xFF7FBF, Touch.NOTHING, 3.0, Material.PINK_TULIP,
            Quest.cast("sparkle", 9)),
    /** Butterflies flutter about. */
    BUTTERFLIES("butterflies", 4, "Butterflies", "\u2740", "&5", 0xB37BFF, Touch.NOTHING, 4.0, Material.ALLIUM,
            Quest.cast("bloom", 3)),
    /** A firework burst that hurts nobody. */
    FIREWORKS("fireworks", 5, "Fireworks", "\u273A", "&c", 0xFF5A4F, Touch.NOTHING, 3.0, Material.FIREWORK_ROCKET,
            Quest.cast("bubbles", 9)),
    /** A sheep turns every colour for a minute, then is its own colour again. */
    RAINBOW_SHEEP("rainbow_sheep", 6, "Rainbow Sheep", "\u2601", "&a", 0x6BD46B, Touch.ANIMAL, 5.0,
            Material.PINK_WOOL, Quest.of(Quest.Kind.FEED, 2)),
    /** A gentle hop and a slow, feathery fall. */
    FLOAT("float", 7, "Float", "\u2191", "&f", 0xDDF3FF, Touch.SELF, 8.0, Material.FEATHER,
            Quest.of(Quest.Kind.JUMP, 9)),
    /** The animals nearby do a happy little hop. */
    HAPPY_HOP("happy_hop", 8, "Happy Hop", "\u2665", "&c", 0xFF6F91, Touch.NOTHING, 4.0, Material.RABBIT_FOOT,
            Quest.cast("rainbow_sheep", 3)),
    /** A crop grows one stage (a treat: its cooldown is long). */
    GROW("grow", 9, "Grow", "\u2618", "&2", 0x4CAF50, Touch.WORLD, 30.0, Material.WHEAT,
            Quest.of(Quest.Kind.PICK_FLOWER, 5)),
    /** A little snow flurry. */
    SNOW("snow", 10, "Snow", "\u2744", "&f", 0xCDEBFF, Touch.NOTHING, 6.0, Material.SNOWBALL,
            Quest.cast("grow", 3)),
    /** A rainbow across the view in front of her. */
    RAINBOW("rainbow", 11, "Rainbow", "\u2600", "&6", 0xFFA53B, Touch.NOTHING, 6.0, Material.GLOWSTONE_DUST,
            Quest.cast("fireworks", 9)),
    /** An animal, or she herself, is tiny for a little while. */
    TINY("tiny", 12, "Tiny", "\u25BC", "&9", 0x5B8DEF, Touch.SIZE, 5.0, Material.BROWN_MUSHROOM,
            Quest.cast("happy_hop", 5)),
    /** An animal, or she herself, is a giant for a little while. */
    GIANT("giant", 13, "Giant", "\u25B2", "&4", 0xE0453A, Touch.SIZE, 5.0, Material.RED_MUSHROOM,
            Quest.cast("tiny", 5)),
    /**
     * One animal, any animal, dances for a little while, a dance of its own kind ({@link Dance}). Known from the start
     * although it came last: whoever has a wand has it at once, wherever they are in the School.
     */
    DANCE("dance", 14, "Dance", "\u266A", "&3", 0x2FC9BC, Touch.ANIMAL, 1.5, Material.NOTE_BLOCK, null);

    /** What a spell changes, which decides what it has to ask first ({@link WandRules}). */
    public enum Touch {
        /** Nothing: particles, sounds, display entities that fade. Allowed wherever the wand is. */
        NOTHING,
        /** The caster only (a hop, a slow fall). */
        SELF,
        /** An animal, for a little while (a sheep's colour, a dance): only where the caster could build. */
        ANIMAL,
        /** An animal's or the caster's size, for a little while: an animal only where the caster could build. */
        SIZE,
        /** The world (a crop a stage older): only where the caster could build, and only for a builder. */
        WORLD
    }

    /**
     * How a spell is learned: one small thing a four-year-old can do, shown as pictures with a progress bar. No quest
     * asks for more steps than the bar has stars ({@link WandRules#BAR_MAX}), so every single step lights one more
     * star: she can't read "7 of 20", and a step that changes nothing on the bar looks like a step that didn't count.
     *
     * @param kind  what is counted
     * @param spell the spell to cast, for {@link Kind#CAST}; otherwise null
     * @param goal  how many times
     */
    public record Quest(Kind kind, String spell, int goal) {

        /** What a quest counts. */
        public enum Kind {
            /** Casts of {@link Quest#spell} that did something. */
            CAST,
            /** Animals fed (a cow with wheat, a pig with a carrot): each time one falls in love. */
            FEED,
            /** Jumps. */
            JUMP,
            /** Flowers picked. */
            PICK_FLOWER
        }

        public Quest {
            goal = Math.max(1, goal);
        }

        static Quest cast(String spell, int goal) {
            return new Quest(Kind.CAST, spell, goal);
        }

        static Quest of(Kind kind, int goal) {
            return new Quest(kind, null, goal);
        }

        /** The quest in a few words, for the grown-up who hovers over the picture. */
        public String words() {
            return switch (kind) {
                case CAST -> {
                    Spell s = Spell.byId(spell);
                    yield "Cast " + (s == null ? spell : s.display()) + " " + goal + " times";
                }
                case FEED -> goal == 1 ? "Feed an animal" : "Feed " + goal + " animals";
                case JUMP -> "Jump " + goal + " times";
                case PICK_FLOWER -> "Pick " + goal + " flowers";
            };
        }
    }

    private final String id;
    private final int number;
    private final String display;
    private final String glyph;
    private final String colour;
    private final int rgb;
    private final Touch touch;
    private final double cooldown;
    private final Material plain;
    private final Quest quest;

    Spell(String id, int number, String display, String glyph, String colour, int rgb, Touch touch, double cooldown,
          Material plain, Quest quest) {
        this.id = id;
        this.number = number;
        this.display = display;
        this.glyph = glyph;
        this.colour = colour;
        this.rgb = rgb;
        this.touch = touch;
        this.cooldown = cooldown;
        this.plain = plain;
        this.quest = quest;
    }

    /** Its id: lowercase snake case, in the config, the database and its pictures' names. */
    public String id() {
        return id;
    }

    /** Its number, 1 and up, never reused: how the chosen spell is stored. */
    public int number() {
        return number;
    }

    /** Its name, for a grown-up's hover and the commands. */
    public String display() {
        return display;
    }

    /** Its one symbol on the action bar (a character below U+FFFF, so Bedrock draws it too). */
    public String glyph() {
        return glyph;
    }

    /** Its colour as an '&amp;' code. */
    public String colour() {
        return colour;
    }

    /** Its colour as RGB: the wand's star, its particles. */
    public int rgb() {
        return rgb;
    }

    public Touch touch() {
        return touch;
    }

    /** Its shipped cooldown in seconds ({@code wand.spells.<id>.cooldown_seconds}). */
    public double cooldown() {
        return cooldown;
    }

    /** The vanilla item that stands in for its picture for a player without HCM's pack. */
    public Material plain() {
        return plain;
    }

    /** How it is learned, or null for a spell known from the start. */
    public Quest quest() {
        return quest;
    }

    /** Whether it is known from the start. */
    public boolean starter() {
        return quest == null;
    }

    /** Its picture's name in the pack ({@code hcm:wand_<id>}). */
    public String picture() {
        return "wand_" + id;
    }

    /** Its mystery silhouette's name ({@code hcm:wand_<id>_shadow}): what the Spell School shows before it is next. */
    public String shadow() {
        return "wand_" + id + "_shadow";
    }

    /** The wand's own picture while this spell is chosen ({@code hcm:magic_wand_<id>}). */
    public String wandPicture() {
        return "magic_wand_" + id;
    }

    /** Its symbol and name for the action bar, '&amp;'-coded. */
    public String banner() {
        return colour + "&l" + glyph + " &r" + colour + display;
    }

    /** The spell of an id (any case), or null. */
    public static Spell byId(String id) {
        if (id == null) {
            return null;
        }
        String want = id.trim().toLowerCase(Locale.ROOT);
        for (Spell s : values()) {
            if (s.id.equals(want)) {
                return s;
            }
        }
        return null;
    }

    /** The spell of a stored number, or null. */
    public static Spell byNumber(long number) {
        for (Spell s : values()) {
            if (s.number == number) {
                return s;
            }
        }
        return null;
    }

    /** Every spell's id, in the Spell School's order. */
    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Spell s : values()) {
            out.add(s.id);
        }
        return out;
    }

    /** The spells known from the start, in order. */
    public static List<Spell> starters() {
        List<Spell> out = new ArrayList<>();
        for (Spell s : values()) {
            if (s.starter()) {
                out.add(s);
            }
        }
        return out;
    }
}
