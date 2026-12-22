package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.pack.DressArt;
import org.bukkit.inventory.EquipmentSlot;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Wardrobe's rules, as plain functions with no server, so each is pinned by a test in one place.
 *
 * <p><b>How a cosmetic and real armour share a slot.</b> Dress-up never moves, copies, hides or stores a real item. In
 * each of the four armour slots it does exactly one of three things:
 * <ul>
 *   <li><b>The slot is empty</b>: it puts a <i>placeholder</i> there, an item of its own that is worth nothing (no
 *   armour, can't break, can't be enchanted, tagged and bound to its wearer) and looks like the piece. A placeholder is
 *   only ever made in an empty armour slot and only ever deleted; it makes way the moment real armour is put on, is
 *   never in a death's drops, and one found anywhere else is deleted.</li>
 *   <li><b>The slot holds plain armour</b> (a helmet, chestplate, leggings or boots nobody has restyled): the armour
 *   stays where it is and is only <i>drawn as</i> the piece (its {@code equippable}'s look is changed and it is
 *   tagged). Its protection, enchantments and wear are untouched, because it is the same item; any click on it, a drop
 *   or a death puts its own look back first, so what leaves the slot is always the plain item.</li>
 *   <li><b>The slot holds anything else</b> (an elytra, a pumpkin, a Prize Counter hat): nothing. The piece stays chosen
 *   and shows again when the slot is free.</li>
 * </ul>
 * So the real items in an inventory are the same before and after any number of changes of outfit ({@link #reconcile}
 * only edits how one looks, and makes or deletes placeholders), and there is no second, hidden set of armour to exploit.
 */
public final class DressRules {

    private DressRules() {
    }

    // ---- where dress-up is on ----------------------------------------------------------------------------------------

    /** What dress-up does for a player where they are now. */
    public enum Mode {
        /** At home: the outfit is worn in the armour slots ({@link #reconcile}). */
        WORN,
        /** In a games lobby (the Clubhouse, the Hub): the inventory is the game's and is not touched; the outfit is only
         *  shown, by equipment packets, in armour slots the game leaves empty. */
        SHOWN,
        /** Not here: anything of dress-up's in the inventory is taken out again. */
        CLEAN,
        /** Hands off: the inventory is a game's, on its way back from one, or a dead player's. Nothing is touched. */
        HANDS_OFF
    }

    /**
     * What dress-up does for a player now.
     *
     * @param enabled       {@code dressup.enabled}
     * @param dead          the player is dead (their things are the death's)
     * @param sessionGame   the id of the world game they are in ({@code clubhouse}, {@code hub}, a race), or null
     * @param homeFromGames no session and nothing sending them back ({@code Whereabouts})
     * @param gamesWorld    they stand in a Games world
     * @param worldAllowed  the world is one of dress-up's ({@code dressup.worlds}; empty: the economy's)
     * @param showIn        the world games an outfit is shown in ({@code dressup.show_in})
     */
    public static Mode mode(boolean enabled, boolean dead, String sessionGame, boolean homeFromGames, boolean gamesWorld,
                            boolean worldAllowed, Set<String> showIn) {
        if (dead) {
            return Mode.HANDS_OFF;
        }
        if (sessionGame != null) {
            return enabled && showIn != null && showIn.contains(sessionGame) ? Mode.SHOWN : Mode.HANDS_OFF;
        }
        if (!homeFromGames) {
            return Mode.HANDS_OFF;
        }
        if (!enabled || gamesWorld || !worldAllowed) {
            return Mode.CLEAN;
        }
        return Mode.WORN;
    }

    // ---- what each armour slot should look like ------------------------------------------------------------------

    /**
     * What one armour slot should look like.
     *
     * @param slot    the armour slot
     * @param key     what a placeholder or a restyled item is tagged with: the equipment asset's name, or the head
     *                piece's id
     * @param icon    the piece whose name and picture the item carries
     * @param asset   the equipment asset ({@code hcm:<asset>}) that draws it worn, or null on the head (a head piece is
     *                drawn as its item model)
     * @param noWings the same without wings: what trimmed armour is drawn as (a trim on a wings layer has no texture),
     *                or null when the look is wings alone
     * @param standIn whether a player without the pack sees something for it (wings alone have no vanilla stand-in)
     */
    public record Look(EquipmentSlot slot, String key, Piece icon, String asset, String noWings, boolean standIn) {

        /** The key real armour is restyled with: without wings when it is trimmed; null when nothing can be drawn. */
        public String skinKey(boolean trimmed) {
            return trimmed && slot == EquipmentSlot.CHEST ? noWings : key;
        }
    }

    /** The armour slots dress-up uses. */
    public static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET);

    /** What each armour slot should look like for an outfit (no entry: nothing). */
    public static Map<EquipmentSlot, Look> looks(Outfit o) {
        Map<EquipmentSlot, Look> out = new EnumMap<>(EquipmentSlot.class);
        if (o == null) {
            return out;
        }
        Piece head = o.get(Kind.HEAD);
        Piece dress = o.get(Kind.DRESS);
        Piece shoes = o.get(Kind.SHOES);
        Piece wings = o.get(Kind.WINGS);
        if (head != null) {
            out.put(EquipmentSlot.HEAD, new Look(EquipmentSlot.HEAD, head.id(), head, null, head.id(), true));
        }
        if (dress != null || wings != null) {
            String asset = DressArt.chestAsset(dress == null ? null : dress.id(), wings == null ? null : wings.id());
            out.put(EquipmentSlot.CHEST, new Look(EquipmentSlot.CHEST, asset, dress != null ? dress : wings, asset,
                    dress == null ? null : dress.id(), dress != null));
        }
        if (dress != null) {
            out.put(EquipmentSlot.LEGS, new Look(EquipmentSlot.LEGS, dress.id(), dress, dress.id(), dress.id(), true));
        }
        if (shoes != null) {
            out.put(EquipmentSlot.FEET, new Look(EquipmentSlot.FEET, shoes.id(), shoes, shoes.id(), shoes.id(), true));
        }
        return out;
    }

    // ---- one slot ----------------------------------------------------------------------------------------------------

    /** What an item is, to dress-up. */
    public enum State {
        /** Nothing. */
        EMPTY,
        /** One of dress-up's own placeholders. */
        PLACEHOLDER,
        /** Real armour drawn as a piece. */
        SKINNED,
        /** Plain real armour of the slot it is in: it can be drawn as a piece. */
        ARMOUR,
        /** Anything else: left alone. */
        OTHER
    }

    /**
     * What dress-up reads off an item.
     *
     * @param state   what it is
     * @param key     a placeholder's or a restyled item's look ({@link Look#key}), else null
     * @param pack    a placeholder's look: the pack's (true) or the vanilla stand-in (false)
     * @param mine    a placeholder: whether it is bound to the player holding it
     * @param trimmed real armour: whether it has an armour trim
     */
    public record Facts(State state, String key, boolean pack, boolean mine, boolean trimmed) {

        public static final Facts EMPTY = new Facts(State.EMPTY, null, false, false, false);
        public static final Facts OTHER = new Facts(State.OTHER, null, false, false, false);

        public static Facts placeholder(String key, boolean pack, boolean mine) {
            return new Facts(State.PLACEHOLDER, key, pack, mine, false);
        }

        public static Facts skinned(String key, boolean trimmed) {
            return new Facts(State.SKINNED, key, false, false, trimmed);
        }

        public static Facts armour(boolean trimmed) {
            return new Facts(State.ARMOUR, null, false, false, trimmed);
        }
    }

    /** What to do with one armour slot. */
    public enum Act {
        /** Nothing. */
        KEEP,
        /** Put a placeholder in the (empty) slot. */
        PLACE,
        /** Delete the placeholder there and put the right one in. */
        REPLACE,
        /** Delete the placeholder there. */
        REMOVE,
        /** Draw the armour there as the piece. */
        SKIN,
        /** Put the armour's own look back. */
        UNSKIN
    }

    /**
     * What to do with an armour slot holding {@code have} when it should look like {@code want} (null: nothing) for a
     * wearer who is drawn the pack's art or not.
     */
    public static Act plan(Look want, boolean draws, Facts have) {
        boolean placeable = want != null && (draws || want.standIn());
        switch (have.state()) {
            case EMPTY:
                return placeable ? Act.PLACE : Act.KEEP;
            case PLACEHOLDER:
                if (!placeable) {
                    return Act.REMOVE;
                }
                return have.mine() && have.pack() == draws && want.key().equals(have.key()) ? Act.KEEP : Act.REPLACE;
            case SKINNED: {
                String key = want == null || !draws ? null : want.skinKey(have.trimmed());
                if (key == null) {
                    return Act.UNSKIN;
                }
                return key.equals(have.key()) ? Act.KEEP : Act.SKIN;
            }
            case ARMOUR:
                return want != null && draws && want.skinKey(have.trimmed()) != null ? Act.SKIN : Act.KEEP;
            default:
                return Act.KEEP;
        }
    }

    /** What to do with an item anywhere but an armour slot: a placeholder is deleted, restyled armour gets its look back. */
    public static Act stray(Facts have) {
        return switch (have.state()) {
            case PLACEHOLDER -> Act.REMOVE;
            case SKINNED -> Act.UNSKIN;
            default -> Act.KEEP;
        };
    }

    // ---- a whole inventory -----------------------------------------------------------------------------------------

    /**
     * A player's things as {@link #reconcile} sees them, so the same loop runs on a server and in a test.
     *
     * @param <I> an item
     */
    public interface Things<I> {

        /** What is in an armour slot (null or empty: nothing). */
        I armour(EquipmentSlot slot);

        void armour(EquipmentSlot slot, I item);

        /** How many other places there are: the bag, the hot bar, the off hand, the cursor. */
        int others();

        I other(int index);

        void other(int index, I item);

        Facts facts(EquipmentSlot slot, I item);

        /** A new placeholder for a look, or null when there is none to make. */
        I placeholder(Look look, boolean draws);

        /** {@code real} drawn as the look's {@code key}: the same item, restyled and tagged. */
        I skinned(I real, Look look, String key);

        /** {@code item} with its own look back and its tag off: the same item. */
        I unskinned(I item);
    }

    /**
     * Make a player's things match {@code want} (what each armour slot should look like; empty to take dress-up out):
     * each armour slot by {@link #plan}, everything else by {@link #stray}. A real item is never moved, made or deleted:
     * it is restyled where it lies, or left.
     *
     * @return how many places changed
     */
    public static <I> int reconcile(Things<I> things, Map<EquipmentSlot, Look> want, boolean draws) {
        int changed = 0;
        for (EquipmentSlot slot : SLOTS) {
            I item = things.armour(slot);
            Look look = want == null ? null : want.get(slot);
            Facts have = things.facts(slot, item);
            switch (plan(look, draws, have)) {
                case PLACE, REPLACE -> {
                    things.armour(slot, things.placeholder(look, draws));
                    changed++;
                }
                case REMOVE -> {
                    things.armour(slot, null);
                    changed++;
                }
                case SKIN -> {
                    I plain = have.state() == State.SKINNED ? things.unskinned(item) : item;
                    things.armour(slot, things.skinned(plain, look, look.skinKey(have.trimmed())));
                    changed++;
                }
                case UNSKIN -> {
                    things.armour(slot, things.unskinned(item));
                    changed++;
                }
                default -> {
                }
            }
        }
        for (int i = 0; i < things.others(); i++) {
            I item = things.other(i);
            switch (stray(things.facts(null, item))) {
                case REMOVE -> {
                    things.other(i, null);
                    changed++;
                }
                case UNSKIN -> {
                    things.other(i, things.unskinned(item));
                    changed++;
                }
                default -> {
                }
            }
        }
        return changed;
    }

    // ---- owning and wearing ------------------------------------------------------------------------------------------

    /** Whether a player has a piece: a starter is everyone's, anything else needs its row. */
    public static boolean owns(Piece piece, Set<String> rows) {
        return piece != null && (piece.starter() || (rows != null && rows.contains(piece.id())));
    }

    /** Why a piece can't be put on, or null when it can: it must be owned. */
    public static String wearRefusal(Piece piece, Set<String> rows) {
        if (piece == null) {
            return "No such piece.";
        }
        return owns(piece, rows) ? null : "That isn't yours yet.";
    }

    /** How a buy ends. */
    public enum Buy {
        /** Bought: the row and the tokens in one write. */
        BOUGHT,
        /** Theirs already: nothing charged. */
        OWNED,
        /** Not for sale (earned by a goal, or its price is 0). */
        NOT_SOLD,
        /** Not enough tokens: nothing charged. */
        SHORT,
        /** The write failed: nothing charged. */
        FAILED
    }

    /** Whether a buy can go to the database at all: the piece is sold and not owned yet. */
    public static Buy buyCheck(Piece piece, int price, Set<String> rows) {
        if (piece == null || price <= 0) {
            return Buy.NOT_SOLD;
        }
        return owns(piece, rows) ? Buy.OWNED : null;
    }

    /** How far a goal is: {@code done} of {@code target}, never over it. */
    public static int progress(long count, int target) {
        return (int) Math.max(0, Math.min(target, count));
    }

    /** Whether a goal's count has reached its target. */
    public static boolean reached(long count, int target) {
        return target > 0 && count >= target;
    }
}
