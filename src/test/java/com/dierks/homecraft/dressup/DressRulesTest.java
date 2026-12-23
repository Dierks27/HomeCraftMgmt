package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.DressRules.Act;
import com.dierks.homecraft.dressup.DressRules.Buy;
import com.dierks.homecraft.dressup.DressRules.Click;
import com.dierks.homecraft.dressup.DressRules.Report;
import com.dierks.homecraft.dressup.DressRules.Facts;
import com.dierks.homecraft.dressup.DressRules.Look;
import com.dierks.homecraft.dressup.DressRules.Mode;
import com.dierks.homecraft.dressup.DressRules.State;
import com.dierks.homecraft.dressup.Piece.Kind;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dress-up's rules with no server: where an outfit is worn, shown or left alone; what each armour slot should look
 * like; and the rule that keeps real armour safe: whatever is in a player's things, making them match an outfit (or
 * taking dress-up out again) never moves, makes, copies or deletes a real item.
 */
class DressRulesTest {

    private static final Set<String> SHOW = Set.of("clubhouse", "hub");
    private static final Piece GOLD = DressCatalog.get("crown_gold");
    private static final Piece PINK = DressCatalog.get("dress_pink");
    private static final Piece BLUE = DressCatalog.get("dress_blue");
    private static final Piece RUBY = DressCatalog.get("shoes_ruby");
    private static final Piece FAIRY = DressCatalog.get("wings_fairy");

    // ---- where -----------------------------------------------------------------------------------------------------

    @Test
    void anOutfitIsWornAtHomeShownInTheLobbiesAndLeftAloneInAGame() {
        assertEquals(Mode.WORN, DressRules.mode(true, false, null, true, false, true, SHOW));
        assertEquals(Mode.SHOWN, DressRules.mode(true, false, "clubhouse", false, true, true, SHOW));
        assertEquals(Mode.SHOWN, DressRules.mode(true, false, "hub", false, true, true, SHOW));
        assertEquals(Mode.SHOWN, DressRules.mode(true, false, "castle", false, true, true,
                DressSettings.DEFAULTS.showIn()), "a princess has her dress on in the castle");
        assertEquals(Mode.HANDS_OFF, DressRules.mode(true, false, "parkour", false, true, true, SHOW),
                "a race's inventory is the race's, and nobody is dressed in it");
        assertEquals(Mode.HANDS_OFF, DressRules.mode(true, false, "clubhouse", false, true, true, Set.of()),
                "show_in emptied: not shown in the Clubhouse either");
        assertEquals(Mode.HANDS_OFF, DressRules.mode(true, false, null, false, false, true, SHOW),
                "on the way back from a game (their things aren't back yet)");
        assertEquals(Mode.HANDS_OFF, DressRules.mode(true, true, null, true, false, true, SHOW), "dead");
        assertEquals(Mode.CLEAN, DressRules.mode(false, false, null, true, false, true, SHOW), "switched off");
        assertEquals(Mode.CLEAN, DressRules.mode(true, false, null, true, false, false, SHOW), "not a dress-up world");
        assertEquals(Mode.CLEAN, DressRules.mode(true, false, null, true, true, true, SHOW),
                "an admin standing in a Games world outside a session");
        assertEquals(Mode.HANDS_OFF, DressRules.mode(false, false, "clubhouse", false, true, true, SHOW),
                "switched off: a session's inventory is still never touched");
    }

    @Test
    void everyoneIsLeftCleanBeforeThePluginThatSavesInventoriesDisables() {
        assertTrue(DressRules.savesInventories("Multiverse-Inventories"));
        assertTrue(DressRules.savesInventories("multiverse-inventories"));
        assertFalse(DressRules.savesInventories("Multiverse-Core"), "only the one that saves every player's things");
        assertFalse(DressRules.savesInventories("HomeCraftManagement"));
        assertFalse(DressRules.savesInventories(null));
    }

    @Test
    void takingDressUpOutIsSafeOnAnyInventory() {
        // the quit, the stop and the save before Multiverse-Inventories clean without asking where the player is, so
        // with nothing wanted the look-over must only ever delete placeholders and give armour its own look back
        Look head = DressRules.looks(Outfit.NONE.with(GOLD)).get(EquipmentSlot.HEAD);
        for (boolean draws : new boolean[]{true, false}) {
            assertEquals(Act.KEEP, DressRules.plan(null, draws, Facts.EMPTY));
            assertEquals(Act.KEEP, DressRules.plan(null, draws, Facts.armour(false)), "a game's kit, real armour");
            assertEquals(Act.KEEP, DressRules.plan(null, draws, Facts.armour(true)));
            assertEquals(Act.KEEP, DressRules.plan(null, draws, Facts.OTHER), "an elytra, a kit item, a prize hat");
            assertEquals(Act.REMOVE, DressRules.plan(null, draws, Facts.placeholder(head.key(), true, true)));
            assertEquals(Act.REMOVE, DressRules.plan(null, draws, Facts.placeholder(head.key(), false, false)));
            assertEquals(Act.UNSKIN, DressRules.plan(null, draws, Facts.skinned("dress_pink", false)));
        }
        assertEquals(Act.KEEP, DressRules.stray(Facts.armour(false)));
        assertEquals(Act.KEEP, DressRules.stray(Facts.OTHER));
        assertEquals(Act.KEEP, DressRules.stray(Facts.EMPTY));
    }

    /**
     * The game takes a quarter off a falling anvil's, block's or dripstone's damage for anything at all in the helmet
     * slot. With only a paper crown there, what is left after that must be what a bare head would take.
     */
    @Test
    void aPaperCrownIsNoHardHat() {
        for (double damage : new double[]{0, 0.5, 1, 6, 20, 40}) {
            for (double already : new double[]{0, 2, 6}) {
                double bare = Math.max(0, damage - already);
                double crowned = Math.max(0, DressRules.asBareHeaded(damage, already) - already) * DressRules.HARD_HAT;
                assertEquals(bare, crowned, 1e-9, damage + " after " + already);
            }
        }
        assertEquals(8.0, DressRules.asBareHeaded(6, 0), 1e-9);
        assertEquals(6.0, DressRules.asBareHeaded(6, 6), 1e-9, "nothing new: nothing added");
        assertEquals(8.0, DressRules.asBareHeaded(6, -1), 1e-9);
    }

    // ---- off with a click ------------------------------------------------------------------------------------------

    @Test
    void aClickOnAPieceTakesItOffAndArmourMakesItMakeWay() {
        for (State there : new State[]{State.PLACEHOLDER, State.SKINNED}) {
            assertEquals(Click.TAKE_OFF, DressRules.click(there, false, false), "an empty hand, a shift-click, the drop key");
            assertEquals(Click.MAKE_WAY, DressRules.click(there, true, true), "a real helmet on its way in");
            assertEquals(Click.REFUSE, DressRules.click(there, true, false), "a flower on the cursor goes on no head");
        }
        for (State there : new State[]{State.EMPTY, State.ARMOUR, State.OTHER}) {
            for (boolean coming : new boolean[]{true, false}) {
                assertEquals(Click.LEAVE, DressRules.click(there, coming, coming), "nothing of dress-up's: vanilla's own click");
            }
        }
    }

    @Test
    void aDressComesOffWholeAndTheWingsWithTheNextClick() {
        Outfit all = Outfit.NONE.with(GOLD).with(PINK).with(RUBY).with(FAIRY);
        assertEquals(Kind.HEAD, DressRules.offAt(EquipmentSlot.HEAD, all));
        assertEquals(Kind.SHOES, DressRules.offAt(EquipmentSlot.FEET, all));
        assertEquals(Kind.DRESS, DressRules.offAt(EquipmentSlot.LEGS, all));
        assertEquals(Kind.DRESS, DressRules.offAt(EquipmentSlot.CHEST, all));
        Outfit bare = all.without(Kind.DRESS);
        assertNull(DressRules.looks(bare).get(EquipmentSlot.LEGS), "off the legs too");
        assertEquals("wings_fairy", DressRules.looks(bare).get(EquipmentSlot.CHEST).key(), "the wings stay");
        assertEquals(Kind.WINGS, DressRules.offAt(EquipmentSlot.CHEST, bare));
        assertNull(DressRules.offAt(EquipmentSlot.LEGS, bare));
        assertNull(DressRules.offAt(EquipmentSlot.CHEST, bare.without(Kind.WINGS)));
        assertNull(DressRules.offAt(EquipmentSlot.HAND, all));
        assertNull(DressRules.offAt(EquipmentSlot.HEAD, null));
        // whatever is on and whichever slot is clicked, clicking it empties it in the end, and only what shows there goes
        for (Outfit o : new Outfit[]{all, bare, Outfit.NONE.with(PINK), Outfit.NONE.with(GOLD).with(FAIRY)}) {
            for (EquipmentSlot slot : DressRules.SLOTS) {
                Outfit now = o;
                int clicks = 0;
                for (Kind off = DressRules.offAt(slot, now); off != null; off = DressRules.offAt(slot, now)) {
                    assertNotNull(DressRules.looks(now).get(slot), "a piece that comes off here shows here");
                    now = now.without(off);
                    assertTrue(++clicks <= 2);
                }
                assertNull(DressRules.looks(now).get(slot), slot + " of " + o);
            }
        }
    }

    /**
     * What is put on last is what shows: once the pieces that hide a slot are off, armour there is drawn as armour. And a
     * piece that came off stays off: the look-over puts back only what the outfit has.
     */
    @Test
    void armourPutOnByHandLooksLikeArmourAndNothingComesBackByItself() {
        Outfit all = Outfit.NONE.with(GOLD).with(PINK).with(RUBY).with(FAIRY);
        for (EquipmentSlot slot : DressRules.SLOTS) {
            Outfit now = all;
            for (Kind kind : DressRules.hiding(slot)) {
                now = now.without(kind);
            }
            Look left = DressRules.looks(now).get(slot);
            assertNull(left, "nothing hides " + slot);
            for (boolean draws : new boolean[]{true, false}) {
                assertEquals(Act.KEEP, DressRules.plan(left, draws, Facts.armour(false)));
                assertEquals(Act.UNSKIN, DressRules.plan(left, draws, Facts.skinned("dress_pink", false)));
                assertEquals(Act.KEEP, DressRules.plan(left, draws, Facts.EMPTY), "an empty slot stays empty");
                assertEquals(Act.REMOVE, DressRules.plan(left, draws, Facts.placeholder("crown_gold", draws, true)));
            }
        }
        assertEquals(Set.of("crown_gold", "shoes_ruby"), all.without(Kind.DRESS).without(Kind.WINGS).ids(),
                "a chestplate sends the dress and the wings away, not the crown and the shoes");
        assertEquals(List.of(), DressRules.hiding(EquipmentSlot.HAND));
    }

    /** In creative the client reports by itself where things went: what came off a slot turns up a second time. */
    @Test
    void creativeMakesNoSecondChestplate() {
        for (boolean from : new boolean[]{true, false}) {
            assertEquals(Report.REFUSE, DressRules.report(State.SKINNED, from, false),
                    "a shift-click or the drop key took the dress off: the chestplate under it stayed on");
            assertEquals(Report.LEAVE, DressRules.report(State.SKINNED, from, true), "really swapped out by another");
            for (boolean out : new boolean[]{true, false}) {
                for (State real : new State[]{State.EMPTY, State.ARMOUR, State.OTHER}) {
                    assertEquals(Report.LEAVE, DressRules.report(real, from, out));
                }
                assertEquals(Report.EMPTY, DressRules.report(State.PLACEHOLDER, true, out),
                        "the helmet went from here onto the head: it isn't here any more");
                assertEquals(Report.REFUSE, DressRules.report(State.PLACEHOLDER, false, out), "a crown is no item");
            }
        }
    }

    // ---- making way, and showing by packets ------------------------------------------------------------------------

    @Test
    void aPlaceholderIsAnEmptySlotToWhoeverPutsARealItemThere() {
        // a grave handing armour back, a Prize Counter hat going on: the slot is free, and the item overwrites it
        assertTrue(DressRules.free(Facts.EMPTY));
        assertTrue(DressRules.free(null));
        assertTrue(DressRules.free(Facts.placeholder("crown_gold", true, true)));
        assertTrue(DressRules.free(Facts.placeholder("crown_gold", false, false)), "anyone's, either look");
        assertFalse(DressRules.free(Facts.skinned("dress_pink", false)), "restyled armour is real armour: it is on");
        assertFalse(DressRules.free(Facts.armour(false)));
        assertFalse(DressRules.free(Facts.OTHER), "an elytra, a pumpkin, a hat");
    }

    @Test
    void aViewerWhosePackStateComesToMatchIsSentTheRealSlotsAgain() {
        for (boolean wearer : new boolean[]{true, false}) {
            assertEquals(DressRules.Show.LOOK, DressRules.showAtHome(wearer, !wearer, false));
            assertEquals(DressRules.Show.LOOK, DressRules.showAtHome(wearer, !wearer, true), "again every pass");
            assertEquals(DressRules.Show.NOTHING, DressRules.showAtHome(wearer, wearer, false),
                    "the slots as the server sends them are right");
            assertEquals(DressRules.Show.REAL, DressRules.showAtHome(wearer, wearer, true),
                    "their pack finished loading while a third player is still sent the stand-ins: no stale look");
        }
    }

    @Test
    void theMirrorsFigureIsSentEverySlotSoAPieceTakenOffGoes() {
        // crown and wings, no dress: the wings are only ever a packet (no vanilla stand-in is really worn for them)
        Map<EquipmentSlot, Look> on = DressRules.looks(Outfit.NONE.with(GOLD).with(FAIRY));
        Map<EquipmentSlot, String> sent = DressRules.everySlot(on, Look::key, "air");
        assertEquals(Map.of(EquipmentSlot.HEAD, "crown_gold", EquipmentSlot.CHEST, "wings_fairy",
                EquipmentSlot.LEGS, "air", EquipmentSlot.FEET, "air"), sent);
        // the wings come off: the chest is sent empty, not left out (left out, the viewer keeps seeing wings)
        Map<EquipmentSlot, String> off = DressRules.everySlot(DressRules.looks(Outfit.NONE.with(GOLD)), Look::key,
                "air");
        assertEquals("air", off.get(EquipmentSlot.CHEST));
        assertEquals(4, off.size());
        assertEquals(Set.copyOf(DressRules.SLOTS), off.keySet());
        // a look with no item to show is sent empty too, and nothing at all is four empty slots
        assertEquals("air", DressRules.everySlot(on, l -> null, "air").get(EquipmentSlot.HEAD));
        assertEquals(4, DressRules.everySlot(Map.of(), Look::key, "air").size());
        assertEquals(4, DressRules.everySlot(null, Look::key, "air").size());
    }

    // ---- looks -----------------------------------------------------------------------------------------------------

    @Test
    void aDressIsTheChestAndTheLegsAndWingsRideOnTheChest() {
        Map<EquipmentSlot, Look> looks = DressRules.looks(Outfit.NONE.with(GOLD).with(PINK).with(RUBY).with(FAIRY));
        assertEquals(Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET),
                looks.keySet());
        assertNull(looks.get(EquipmentSlot.HEAD).asset(), "a crown is its item's 3D model, not an armour layer");
        assertEquals("crown_gold", looks.get(EquipmentSlot.HEAD).key());
        assertEquals("dress_pink__wings_fairy", looks.get(EquipmentSlot.CHEST).asset());
        assertEquals("dress_pink", looks.get(EquipmentSlot.CHEST).noWings());
        assertEquals("dress_pink", looks.get(EquipmentSlot.LEGS).asset());
        assertEquals("shoes_ruby", looks.get(EquipmentSlot.FEET).asset());
        assertEquals("dress_pink", looks.get(EquipmentSlot.CHEST).skinKey(true), "trimmed armour: the dress, no wings");
        assertEquals("dress_pink__wings_fairy", looks.get(EquipmentSlot.CHEST).skinKey(false));

        Map<EquipmentSlot, Look> wingsOnly = DressRules.looks(Outfit.NONE.with(FAIRY));
        assertEquals(Set.of(EquipmentSlot.CHEST), wingsOnly.keySet());
        assertEquals("wings_fairy", wingsOnly.get(EquipmentSlot.CHEST).asset());
        assertFalse(wingsOnly.get(EquipmentSlot.CHEST).standIn(), "vanilla has nothing that looks like wings alone");
        assertNull(wingsOnly.get(EquipmentSlot.CHEST).skinKey(true));
        assertTrue(DressRules.looks(Outfit.NONE).isEmpty());
        assertTrue(DressRules.looks(null).isEmpty());
        assertFalse(DressRules.looks(Outfit.NONE.with(PINK)).containsKey(EquipmentSlot.FEET), "a dress has no shoes");
    }

    // ---- one slot --------------------------------------------------------------------------------------------------

    @Test
    void oneSlot() {
        Look chest = DressRules.looks(Outfit.NONE.with(PINK).with(FAIRY)).get(EquipmentSlot.CHEST);
        Look wings = DressRules.looks(Outfit.NONE.with(FAIRY)).get(EquipmentSlot.CHEST);
        // an empty slot gets a placeholder; nothing wanted, nothing put
        assertEquals(Act.PLACE, DressRules.plan(chest, true, Facts.EMPTY));
        assertEquals(Act.PLACE, DressRules.plan(chest, false, Facts.EMPTY), "the vanilla stand-in without the pack");
        assertEquals(Act.KEEP, DressRules.plan(null, true, Facts.EMPTY));
        assertEquals(Act.KEEP, DressRules.plan(wings, false, Facts.EMPTY), "wings alone, no pack: nothing to show");
        assertEquals(Act.PLACE, DressRules.plan(wings, true, Facts.EMPTY));
        // a placeholder stays while it is right, and is swapped or deleted when it isn't
        assertEquals(Act.KEEP, DressRules.plan(chest, true, Facts.placeholder(chest.key(), true, true)));
        assertEquals(Act.REPLACE, DressRules.plan(chest, true, Facts.placeholder("dress_blue", true, true)));
        assertEquals(Act.REPLACE, DressRules.plan(chest, false, Facts.placeholder(chest.key(), true, true)),
                "the pack went away: the stand-in instead");
        assertEquals(Act.REPLACE, DressRules.plan(chest, true, Facts.placeholder(chest.key(), true, false)),
                "somebody else's placeholder is never worn");
        assertEquals(Act.REMOVE, DressRules.plan(null, true, Facts.placeholder(chest.key(), true, true)));
        // real armour is drawn as the piece where it lies, and gets its own look back when the piece comes off
        assertEquals(Act.SKIN, DressRules.plan(chest, true, Facts.armour(false)));
        assertEquals(Act.KEEP, DressRules.plan(chest, false, Facts.armour(false)),
                "without the pack real armour looks like itself");
        assertEquals(Act.KEEP, DressRules.plan(null, true, Facts.armour(false)));
        assertEquals(Act.KEEP, DressRules.plan(chest, true, Facts.skinned(chest.key(), false)));
        assertEquals(Act.SKIN, DressRules.plan(chest, true, Facts.skinned("dress_blue", false)));
        assertEquals(Act.SKIN, DressRules.plan(chest, true, Facts.skinned(chest.key(), true)),
                "a trim was added: the wings come off it");
        assertEquals(Act.UNSKIN, DressRules.plan(null, true, Facts.skinned(chest.key(), false)));
        assertEquals(Act.UNSKIN, DressRules.plan(chest, false, Facts.skinned(chest.key(), false)));
        assertEquals(Act.KEEP, DressRules.plan(wings, true, Facts.armour(true)), "trimmed armour can't carry wings");
        assertEquals(Act.UNSKIN, DressRules.plan(wings, true, Facts.skinned("wings_fairy", true)));
        // anything else in the slot (an elytra, a pumpkin, a Prize Counter hat) is never touched
        for (Look want : new Look[]{chest, wings, null}) {
            assertEquals(Act.KEEP, DressRules.plan(want, true, Facts.OTHER));
            assertEquals(Act.KEEP, DressRules.plan(want, false, Facts.OTHER));
        }
        // anywhere but an armour slot
        assertEquals(Act.REMOVE, DressRules.stray(Facts.placeholder("x", true, true)));
        assertEquals(Act.UNSKIN, DressRules.stray(Facts.skinned("x", false)));
        assertEquals(Act.KEEP, DressRules.stray(Facts.armour(false)));
        assertEquals(Act.KEEP, DressRules.stray(Facts.OTHER));
        assertEquals(Act.KEEP, DressRules.stray(Facts.EMPTY));
    }

    // ---- a whole inventory: nothing duplicated, nothing lost ----------------------------------------------------------

    /** A test item: a real thing (with an identity) or a placeholder. */
    private static final class Item {
        final String real; // null: a placeholder
        final EquipmentSlot fits; // the armour slot plain armour goes in, or null (a sword, an elytra)
        final boolean trimmed;
        String skin; // drawn as this piece now
        String key; // a placeholder's key
        boolean pack;
        boolean mine;

        Item(String real, EquipmentSlot fits, boolean trimmed) {
            this.real = real;
            this.fits = fits;
            this.trimmed = trimmed;
        }
    }

    /** A test inventory. */
    private static final class Things implements DressRules.Things<Item> {
        final Map<EquipmentSlot, Item> armour = new EnumMap<>(EquipmentSlot.class);
        final Item[] others = new Item[12];
        int made;

        @Override
        public Item armour(EquipmentSlot slot) {
            return armour.get(slot);
        }

        @Override
        public void armour(EquipmentSlot slot, Item item) {
            if (item == null) {
                armour.remove(slot);
            } else {
                armour.put(slot, item);
            }
        }

        @Override
        public int others() {
            return others.length;
        }

        @Override
        public Item other(int index) {
            return others[index];
        }

        @Override
        public void other(int index, Item item) {
            others[index] = item;
        }

        @Override
        public Facts facts(EquipmentSlot slot, Item item) {
            if (item == null) {
                return Facts.EMPTY;
            }
            if (item.real == null) {
                return Facts.placeholder(item.key, item.pack, item.mine);
            }
            if (item.skin != null) {
                return Facts.skinned(item.skin, item.trimmed);
            }
            return item.fits != null && (slot == null || item.fits == slot) ? Facts.armour(item.trimmed) : Facts.OTHER;
        }

        @Override
        public Item placeholder(Look look, boolean draws) {
            made++;
            Item p = new Item(null, null, false);
            p.key = look.key();
            p.pack = draws;
            p.mine = true;
            return p;
        }

        @Override
        public Item skinned(Item real, Look look, String key) {
            assertNotNull(real.real, "only a real item is ever restyled");
            real.skin = key;
            return real;
        }

        @Override
        public Item unskinned(Item item) {
            item.skin = null;
            return item;
        }

        /** Where every real item is, by identity. */
        Map<Item, String> whereReal() {
            Map<Item, String> out = new HashMap<>(); // an Item is equal only to itself
            for (Map.Entry<EquipmentSlot, Item> e : armour.entrySet()) {
                if (e.getValue().real != null) {
                    assertNull(out.put(e.getValue(), e.getKey().name()), "one item in two places");
                }
            }
            for (int i = 0; i < others.length; i++) {
                if (others[i] != null && others[i].real != null) {
                    assertNull(out.put(others[i], "other " + i), "one item in two places");
                }
            }
            return out;
        }

        int placeholders() {
            int n = 0;
            for (Item i : armour.values()) {
                n += i.real == null ? 1 : 0;
            }
            for (Item i : others) {
                n += i != null && i.real == null ? 1 : 0;
            }
            return n;
        }

        boolean anySkinned() {
            for (Item i : armour.values()) {
                if (i.skin != null) {
                    return true;
                }
            }
            for (Item i : others) {
                if (i != null && i.skin != null) {
                    return true;
                }
            }
            return false;
        }
    }

    private static Things random(Random rng) {
        Things t = new Things();
        int n = 0;
        for (EquipmentSlot slot : DressRules.SLOTS) {
            switch (rng.nextInt(6)) {
                case 0 -> t.armour.put(slot, new Item("armour" + n++, slot, false));
                case 1 -> t.armour.put(slot, new Item("trimmed" + n++, slot, true));
                case 2 -> t.armour.put(slot, new Item("elytra or pumpkin" + n++, null, false));
                case 3 -> { // a placeholder left from before (a crash, another outfit, somebody else's)
                    Item p = new Item(null, null, false);
                    p.key = rng.nextBoolean() ? "dress_pink" : "crown_gold";
                    p.pack = rng.nextBoolean();
                    p.mine = rng.nextBoolean();
                    t.armour.put(slot, p);
                }
                case 4 -> { // armour still restyled from before
                    Item a = new Item("restyled" + n++, slot, rng.nextBoolean());
                    a.skin = rng.nextBoolean() ? "dress_blue" : "dress_pink__wings_fairy";
                    t.armour.put(slot, a);
                }
                default -> {
                }
            }
        }
        for (int i = 0; i < t.others.length; i++) {
            switch (rng.nextInt(7)) {
                case 0 -> t.others[i] = new Item("sword" + n++, null, false);
                case 1 -> t.others[i] = new Item("spare armour" + n++,
                        DressRules.SLOTS.get(rng.nextInt(4)), rng.nextBoolean());
                case 2 -> { // a placeholder that got out of its slot
                    Item p = new Item(null, null, false);
                    p.key = "shoes_ruby";
                    p.mine = rng.nextBoolean();
                    t.others[i] = p;
                }
                case 3 -> { // restyled armour that got out of its slot
                    Item a = new Item("loose restyled" + n++, DressRules.SLOTS.get(rng.nextInt(4)), false);
                    a.skin = "dress_green";
                    t.others[i] = a;
                }
                default -> {
                }
            }
        }
        return t;
    }

    private static Outfit randomOutfit(Random rng) {
        Outfit o = Outfit.NONE;
        for (Kind k : Kind.values()) {
            List<Piece> of = DressCatalog.of(k);
            if (rng.nextInt(3) > 0) {
                o = o.with(of.get(rng.nextInt(of.size())));
            }
        }
        return o;
    }

    @Test
    void whateverIsInTheInventoryNoRealItemIsMovedMadeOrLost() {
        Random rng = new Random(20261222L);
        for (int round = 0; round < 3000; round++) {
            Things t = random(rng);
            Map<Item, String> before = t.whereReal();
            // a few changes of outfit and of pack, as a session of play would bring
            for (int step = 0; step < 4; step++) {
                Outfit outfit = randomOutfit(rng);
                boolean draws = rng.nextBoolean();
                Map<EquipmentSlot, Look> want = DressRules.looks(outfit);
                DressRules.reconcile(t, want, draws);
                assertEquals(before, t.whereReal(), "every real item is where it was (round " + round + ")");
                assertEquals(0, DressRules.reconcile(t, want, draws), "looked over twice: nothing more to do");
                for (EquipmentSlot slot : DressRules.SLOTS) {
                    Item in = t.armour.get(slot);
                    Look look = want.get(slot);
                    if (in != null && in.real == null) { // a placeholder: only the right one, only in its slot
                        assertNotNull(look, "a placeholder with nothing to show");
                        assertEquals(look.key(), in.key);
                        assertTrue(in.mine);
                        assertEquals(draws, in.pack);
                    }
                    if (in != null && in.skin != null) {
                        assertTrue(draws, "armour is only restyled for a wearer with the pack");
                        assertEquals(look.skinKey(in.trimmed), in.skin);
                    }
                    if (in == null) {
                        assertTrue(look == null || !(draws || look.standIn()), slot + " should show " + look);
                    }
                }
                for (Item other : t.others) {
                    assertTrue(other == null || (other.real != null && other.skin == null),
                            "nothing of dress-up's lies outside the armour slots");
                }
            }
            // and out again (a quit, a death, dress-up switched off): exactly what was real is left, as it was
            DressRules.reconcile(t, Map.of(), false);
            assertEquals(before, t.whereReal());
            assertEquals(0, t.placeholders(), "no placeholder is left behind");
            assertFalse(t.anySkinned(), "every armour has its own look back");
            assertEquals(0, DressRules.reconcile(t, Map.of(), false));
        }
    }

    @Test
    void realArmourAndADressShareASlot() {
        Things t = new Things();
        Item diamond = new Item("diamond chestplate", EquipmentSlot.CHEST, false);
        t.armour.put(EquipmentSlot.CHEST, diamond);
        Map<EquipmentSlot, Look> want = DressRules.looks(Outfit.NONE.with(GOLD).with(PINK));
        assertEquals(3, DressRules.reconcile(t, want, true), "a crown and a skirt put on, the chestplate restyled");
        assertSame(diamond, t.armour.get(EquipmentSlot.CHEST), "the very same chestplate is still worn");
        assertEquals("dress_pink", diamond.skin);
        assertEquals(2, t.made, "a placeholder for the head and one for the legs; none for the chest");
        // she swaps to the blue dress: the same chestplate, drawn blue
        DressRules.reconcile(t, DressRules.looks(Outfit.NONE.with(GOLD).with(BLUE)), true);
        assertSame(diamond, t.armour.get(EquipmentSlot.CHEST));
        assertEquals("dress_blue", diamond.skin);
        // she takes the chestplate off (the click handler gives it its look back first): the slot gets a placeholder
        t.armour.remove(EquipmentSlot.CHEST);
        diamond.skin = null;
        t.others[0] = diamond;
        DressRules.reconcile(t, DressRules.looks(Outfit.NONE.with(GOLD).with(BLUE)), true);
        assertNull(t.armour.get(EquipmentSlot.CHEST).real, "the empty slot shows the dress");
        assertSame(diamond, t.others[0]);
        // without the pack the chestplate is never restyled, so nobody ever sees a broken model
        Things plain = new Things();
        Item iron = new Item("iron chestplate", EquipmentSlot.CHEST, false);
        plain.armour.put(EquipmentSlot.CHEST, iron);
        DressRules.reconcile(plain, want, false);
        assertNull(iron.skin);
    }

    // ---- owning, wearing, buying -------------------------------------------------------------------------------------

    @Test
    void whatIsWornMustBeOwned() {
        assertTrue(DressRules.owns(GOLD, Set.of()), "everyone has the starters, with no row");
        assertTrue(DressRules.owns(PINK, null));
        assertFalse(DressRules.owns(BLUE, Set.of()));
        assertTrue(DressRules.owns(BLUE, Set.of("dress_blue")));
        assertFalse(DressRules.owns(null, Set.of()));
        assertNull(DressRules.wearRefusal(GOLD, Set.of()));
        assertNotNull(DressRules.wearRefusal(BLUE, Set.of()));
        assertNull(DressRules.wearRefusal(BLUE, Set.of("dress_blue")));
        assertNotNull(DressRules.wearRefusal(null, Set.of()));
    }

    @Test
    void aBuyIsCheckedBeforeTheDatabase() {
        assertNull(DressRules.buyCheck(BLUE, 40, Set.of()), "sold and not theirs: on to the database");
        assertEquals(Buy.OWNED, DressRules.buyCheck(BLUE, 40, Set.of("dress_blue")));
        assertEquals(Buy.NOT_SOLD, DressRules.buyCheck(BLUE, 0, Set.of()), "its price set to 0");
        assertEquals(Buy.NOT_SOLD, DressRules.buyCheck(null, 40, Set.of()));
        assertEquals(Buy.OWNED, DressRules.buyCheck(GOLD, 10, Set.of()), "a starter is theirs already");
    }

    @Test
    void aGoalsCount() {
        assertEquals(0, DressRules.progress(-3, 10));
        assertEquals(4, DressRules.progress(4, 10));
        assertEquals(10, DressRules.progress(99, 10), "never over its target");
        assertFalse(DressRules.reached(9, 10));
        assertTrue(DressRules.reached(10, 10));
        assertTrue(DressRules.reached(11, 10));
        assertFalse(DressRules.reached(5, 0));
        List<Goal> withPieces = new ArrayList<>();
        for (Goal g : Goal.values()) {
            if (DressCatalog.earnedBy(g) != null) {
                withPieces.add(g);
            }
        }
        assertEquals(List.of(Goal.values()), withPieces);
    }

    @Test
    void anEarnedPieceNeverLandsOnWhatTheOtherIsWearing() {
        Piece top = DressCatalog.get("hat_top");
        Piece star = DressCatalog.get("tiara_star");
        Piece rose = DressCatalog.get(DressCatalog.ROSE_TIARA);
        Outfit hers = Outfit.of(List.of("crown_gold", "dress_pink"));
        Outfit his = Outfit.of(List.of("suit_tuxedo", "shoes_patent"));
        assertFalse(DressRules.goesOn(top, hers), "her first tea party doesn't put a top hat over her crown");
        assertTrue(DressRules.goesOn(top, his));
        assertTrue(DressRules.goesOn(top, Outfit.NONE));
        assertTrue(DressRules.goesOn(top, Outfit.of(List.of("shoes_brogue"))), "nothing of the princess's on");
        assertTrue(DressRules.goesOn(top, his.with(DressCatalog.get("crown_gold"))), "a suit says whose it is");
        assertFalse(DressRules.goesOn(top, Outfit.of(List.of("shoes_ruby"))));
        assertTrue(DressRules.goesOn(star, hers));
        assertTrue(DressRules.goesOn(star, Outfit.NONE));
        assertFalse(DressRules.goesOn(star, his), "nor a tiara on a gentleman's top hat");
        assertTrue(DressRules.goesOn(rose, his), "the crowning promises the Rose Tiara to whoever found it");
        assertTrue(DressRules.goesOn(rose, hers));
        assertFalse(DressRules.goesOn(null, hers));
    }

    @Test
    void aTiaraEarnedAtTheCastlesMirrorIsNotPutOnWhoeverCameForATuxedo() {
        Piece star = DressCatalog.get("tiara_star");
        assertFalse(DressRules.goesOnAtMirror(star, Outfit.NONE, WardrobePage.GENTLEMAN), "he tapped the tuxedo");
        assertFalse(DressRules.goesOnAtMirror(star, Outfit.NONE, null), "or Lady Thimble");
        assertTrue(DressRules.goesOnAtMirror(star, Outfit.NONE, WardrobePage.PRINCESS), "she tapped the dress");
        assertTrue(DressRules.goesOnAtMirror(star, Outfit.of(List.of("dress_pink")), null), "the mirror upstairs");
        assertFalse(DressRules.goesOnAtMirror(star, Outfit.of(List.of("suit_tuxedo")), null));
    }
}
