package com.dierks.homecraft.wand;

import com.dierks.homecraft.pack.WandArt;
import com.dierks.homecraft.wand.Spell.Quest;
import org.bukkit.Material;

import java.util.List;

/**
 * Where everything stands on the wand's two screens ({@code gui.wand}), as plain numbers and names (no server), so the
 * layouts can be tested: the spell wheel and the Spell School. Both are six rows of pictures and no words: a tile's
 * name is only for the grown-up whose mouse is on it.
 */
public final class WandScreens {

    /** Both screens are six rows. */
    public static final int SIZE = 54;
    /** The way out (the bottom row's middle, as on every HomeCraft screen). */
    public static final int EXIT = 49;

    // ---- the spell wheel ---------------------------------------------------------------------------------------------

    /**
     * The wheel: a ring of fourteen tiles round the middle of the screen, clockwise from the top left. The spells take
     * them in the Spell School's order, each spell always the same tile: the ring is full with fourteen.
     */
    public static final int[] RING = {11, 12, 13, 14, 15, 24, 33, 42, 41, 40, 39, 38, 29, 20};
    /** In the middle of the ring: the spell chosen now, shimmering. */
    public static final int CHOSEN = 22;
    /** Under it: the wand itself. */
    public static final int WAND = 31;

    /** In the corner: the emotes' pictures (Pip waves), for whoever has the wand in her hand all day. */
    public static final int EMOTES = 45;

    /** In the other corner: an eye, Hide and Seek right where she stands. */
    public static final int HIDE = 53;

    /** The wheel's tile for {@code spell}. */
    public static int ringSlot(Spell spell) {
        return RING[spell.ordinal()];
    }

    /** The door to the Spell School: over the ring, top middle, where the School itself has its picture. */
    public static int schoolSlot() {
        return HEAD;
    }

    // ---- the Spell School --------------------------------------------------------------------------------------------

    /** The School's own picture, top middle. */
    public static final int HEAD = 4;
    /** The spells in order, two rows of seven: learned ones bright, the next one shimmering, the rest silhouettes. */
    public static final int[] SHELF = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
    /** The quest in pictures: what to do it with, what to do (as many as its goal), an arrow, and the spell it earns. */
    public static final int QUEST_WITH = 28;
    public static final int QUEST_WHAT = 29;
    public static final int QUEST_ARROW = 31;
    public static final int QUEST_PRIZE = 33;
    /** The progress bar's row: its first slot. */
    public static final int BAR_ROW = 36;

    /** The School's tile for {@code spell}. */
    public static int shelfSlot(Spell spell) {
        return SHELF[spell.ordinal()];
    }

    /** The progress bar's slots for a quest of {@code goal}: {@link WandRules#barLength} stars, in the row's middle. */
    public static int[] bar(int goal) {
        int len = WandRules.barLength(goal);
        int first = BAR_ROW + (9 - len) / 2;
        int[] out = new int[len];
        for (int i = 0; i < len; i++) {
            out[i] = first + i;
        }
        return out;
    }

    /**
     * One picture on a screen.
     *
     * @param model  the pack's picture for eyes that draw HCM's pack ({@code hcm:<model>}), or null for a vanilla item
     * @param plain  the vanilla item: the picture itself, or the stand-in without the pack
     * @param amount how many (the number on the tile)
     */
    public record Pic(String model, Material plain, int amount) {
    }

    /**
     * A quest as two pictures: what you do it with and what you do, the second as many as its goal. Cast a spell: the
     * wand with that spell on, and the spell. Feed animals: wheat, and a cow. Jump: a slime block, and a rabbit's foot.
     * Pick flowers: a dandelion, and a poppy.
     */
    public static List<Pic> questPics(Quest quest) {
        int n = Math.max(1, Math.min(64, quest.goal()));
        return switch (quest.kind()) {
            case CAST -> {
                Spell s = Spell.byId(quest.spell());
                yield s == null ? List.of(new Pic(WandArt.WAND, Material.STICK, 1), new Pic(null, Material.BARRIER, n))
                        : List.of(new Pic(s.wandPicture(), Material.STICK, 1), new Pic(s.picture(), s.plain(), n));
            }
            case FEED -> List.of(new Pic(null, Material.WHEAT, 1), new Pic(null, Material.COW_SPAWN_EGG, n));
            case JUMP -> List.of(new Pic(null, Material.SLIME_BLOCK, 1), new Pic(null, Material.RABBIT_FOOT, n));
            case PICK_FLOWER -> List.of(new Pic(null, Material.DANDELION, 1), new Pic(null, Material.POPPY, n));
        };
    }

    private WandScreens() {
    }
}
