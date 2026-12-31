package com.dierks.homecraft.dressup;

import com.dierks.homecraft.dressup.Piece.Kind;
import com.dierks.homecraft.pack.ClubModels;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.PackModels;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Wardrobe's catalog: every piece has an id of its own, a kind (so a slot), a way to be got (a starter, a price or
 * a goal, exactly one), its pictures and its worn files in the pack; and the Wardrobe's screen has a place for each.
 */
class DressCatalogTest {

    private static final Map<String, byte[]> FILES = PackModels.files(Set.of(), Set.of());

    @Test
    void everyPieceHasAnIdOfItsOwnAndAName() {
        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Piece p : DressCatalog.ALL) {
            assertTrue(p.id().matches("[a-z]+_[a-z]+"), p.id());
            assertTrue(ids.add(p.id()), "twice: " + p.id());
            assertTrue(names.add(p.name()), "two pieces called " + p.name());
            assertFalse(p.name().isBlank());
            assertNotNull(p.kind(), p.id());
            assertNotNull(p.plain(), p.id() + " has a vanilla stand-in");
            assertEquals(p, DressCatalog.get(p.id()));
            assertEquals(p, DressCatalog.get(p.id().toUpperCase()), "ids are read without case");
        }
        assertEquals(DressCatalog.ALL.size(), DressCatalog.ids().size());
        assertNull(DressCatalog.get("no_such"));
        assertNull(DressCatalog.get(null));
    }

    @Test
    void whatWasAskedForIsThere() {
        // crowns and tiaras: gold, silver, flower, star, the tall princess hat; dresses in several colours; shoes; wings
        for (String id : List.of("crown_gold", "tiara_silver", "crown_flower", "tiara_star", "hat_princess", "tiara_rose", "bow_pink",
                "dress_pink", "dress_purple", "dress_blue", "dress_yellow", "dress_green", "dress_rainbow",
                "shoes_ruby", "shoes_glass", "shoes_gold", "wings_fairy", "wings_butterfly")) {
            assertNotNull(DressCatalog.get(id), id);
        }
        for (int[] n : new int[][]{{7, 6, 3, 2}, {6, 8, 4, 3}}) {
            WardrobePage page = n[1] == 6 ? WardrobePage.PRINCESS : WardrobePage.GENTLEMAN;
            for (Kind k : Kind.values()) {
                assertEquals(n[k.ordinal()], DressCatalog.of(k, page).size(), page + " " + k);
            }
        }
        for (Piece p : DressCatalog.PRINCESS) {
            assertTrue(p.id().startsWith(switch (p.kind()) {
                case HEAD -> "";
                case DRESS -> "dress_";
                case SHOES -> "shoes_";
                case WINGS -> "wings_";
            }), p.id());
            assertEquals(WardrobePage.PRINCESS, DressCatalog.page(p));
            assertFalse(DressCatalog.suit(p) || DressCatalog.cape(p), p.id());
        }
    }

    @Test
    void aGentlemanHasSuitsHatsShoesAndCapesAndNoDress() {
        // "Dad isn't going to wear a dress. So I'm going to need a bunch of handsome tuxedo type of things"
        for (String id : List.of("suit_tuxedo", "suit_dinner", "suit_midnight", "suit_prince", "suit_velvet", "suit_rose",
                "suit_rainbow", "suit_starlight", "hat_top", "crown_king", "hat_bowler", "hat_straw", "monocle_gold",
                "moustache_curly", "shoes_patent", "shoes_spats", "shoes_riding", "shoes_brogue", "cape_opera",
                "cape_royal", "cape_starlight")) {
            assertNotNull(DressCatalog.get(id), id);
            assertEquals(WardrobePage.GENTLEMAN, DressCatalog.page(DressCatalog.get(id)), id);
        }
        assertEquals(21, DressCatalog.GENTLEMAN.size());
        assertEquals(DressCatalog.PRINCESS.size() + DressCatalog.GENTLEMAN.size(), DressCatalog.ALL.size());
        for (Piece p : DressCatalog.GENTLEMAN) {
            assertTrue(p.id().startsWith(switch (p.kind()) {
                case HEAD -> "";
                case DRESS -> "suit_";
                case SHOES -> "shoes_";
                case WINGS -> "cape_";
            }), p.id());
            // CraftBridge Client looks for a real skirt on every equipment asset whose name begins with dress_
            assertFalse(p.id().startsWith("dress_"), p.id());
            assertEquals(p.kind() == Kind.DRESS, DressCatalog.suit(p), p.id());
            assertEquals(p.kind() == Kind.WINGS, DressCatalog.cape(p), p.id());
        }
        for (String prize : List.of("hat_bunny", "hat_panda", "hat_fox", "hat_penguin", "hat_frog", "hat_cake",
                "hat_creeper", "hat_dragon")) {
            assertNull(DressCatalog.get(prize), "the Prize Counter's hats have their own ids");
        }
    }

    @Test
    void everyPieceIsGotExactlyOneWay() {
        int starters = 0;
        for (Piece p : DressCatalog.ALL) {
            int ways = (p.starter() ? 1 : 0) + (p.price() > 0 ? 1 : 0) + (p.goal() != null ? 1 : 0);
            assertEquals(1, ways, p.id() + ": a starter, a price or a goal");
            assertEquals(p.price() > 0, p.sold(), p.id());
            assertTrue(p.price() >= 0 && p.price() <= 100, p.id() + " is modestly priced: " + p.price());
            starters += p.starter() ? 1 : 0;
        }
        assertEquals(4, starters, "one crown and one dress for her, a tuxedo and its shoes for him");
        assertTrue(DressCatalog.get(DressCatalog.STARTER_SUIT).starter());
        assertTrue(DressCatalog.suit(DressCatalog.get(DressCatalog.STARTER_SUIT)));
        assertTrue(DressCatalog.get(DressCatalog.STARTER_SHOES).starter());
        assertEquals(Kind.SHOES, DressCatalog.get(DressCatalog.STARTER_SHOES).kind());
        assertTrue(DressCatalog.get(DressCatalog.STARTER_HEAD).starter());
        assertEquals(Kind.HEAD, DressCatalog.get(DressCatalog.STARTER_HEAD).kind());
        assertTrue(DressCatalog.get(DressCatalog.STARTER_DRESS).starter());
        assertEquals(Kind.DRESS, DressCatalog.get(DressCatalog.STARTER_DRESS).kind());
    }

    @Test
    void everyGoalEarnsOnePieceAndHasAPicture() {
        Set<Piece> earned = new HashSet<>();
        for (Goal g : Goal.values()) {
            Piece p = DressCatalog.earnedBy(g);
            assertNotNull(p, g + " earns something");
            assertEquals(g, p.goal());
            assertTrue(earned.add(p));
            assertNotNull(g.picture(), g + " has a picture for the Wardrobe");
            assertTrue(g.target() >= 1 && g.target() <= 200, g + " is a small goal: " + g.target());
            assertFalse(g.words().isBlank());
            assertEquals(g, Goal.of(g.id()));
        }
        long withGoal = DressCatalog.ALL.stream().filter(p -> p.goal() != null).count();
        assertEquals(Goal.values().length, withGoal, "one piece a goal");
        assertEquals(1, Goal.MIRROR.target(), "the first look in the mirror");
        assertNull(Goal.of("nope"));
    }

    @Test
    void everyPieceHasItsPicturesAndItsWornFilesInThePack() {
        for (Piece p : DressCatalog.ALL) {
            String id = p.id();
            assertTrue(FILES.containsKey(ClubModels.itemPath(id)), id + "'s item definition");
            assertTrue(FILES.containsKey(DressArt.iconPath(id)), id + "'s picture");
            assertTrue(FILES.containsKey(ClubModels.itemPath(id + "_shadow")), id + "'s silhouette");
            assertEquals("hcm:" + id, p.modelId());
            assertEquals("hcm:" + id + "_shadow", p.shadowModelId());
            switch (p.kind()) {
                case HEAD -> {
                    assertTrue(FILES.containsKey(DressArt.wornModelPath(id + "_worn")), id + "'s 3D model");
                    assertTrue(FILES.containsKey(DressArt.sheetPath(id)), id + "'s 3D model's texture");
                }
                case DRESS -> {
                    assertTrue(FILES.containsKey(DressArt.equipmentPath(id)), id + "'s equipment asset");
                    assertTrue(FILES.containsKey(DressArt.layerPath("humanoid", id)));
                    assertTrue(FILES.containsKey(DressArt.layerPath("humanoid_leggings", id)));
                }
                case SHOES -> {
                    assertTrue(FILES.containsKey(DressArt.equipmentPath(id)));
                    assertTrue(FILES.containsKey(DressArt.layerPath("humanoid", id)));
                }
                case WINGS -> {
                    assertTrue(FILES.containsKey(DressArt.equipmentPath(id)));
                    assertTrue(FILES.containsKey(DressArt.layerPath("wings", id)));
                }
                default -> throw new AssertionError(p.kind());
            }
        }
    }

    @Test
    void everyOutfitsLooksNameAssetsThatAreInThePack() {
        // every dress with every wings (and without), every shoes: whatever is worn, its asset is a file
        for (Piece dress : DressCatalog.of(Kind.DRESS)) {
            for (Piece wings : DressCatalog.of(Kind.WINGS)) {
                Outfit o = Outfit.NONE.with(dress).with(wings);
                DressRules.Look chest = DressRules.looks(o).get(EquipmentSlot.CHEST);
                assertTrue(FILES.containsKey(DressArt.equipmentPath(chest.asset())), chest.asset());
                assertTrue(FILES.containsKey(DressArt.equipmentPath(chest.noWings())), chest.noWings());
            }
        }
        for (Piece p : DressCatalog.ALL) {
            for (DressRules.Look look : DressRules.looks(Outfit.NONE.with(p)).values()) {
                if (look.asset() != null) {
                    assertTrue(FILES.containsKey(DressArt.equipmentPath(look.asset())), look.asset());
                } else {
                    assertEquals(EquipmentSlot.HEAD, look.slot(), "only a head piece is drawn as its item model");
                }
            }
        }
    }

    @Test
    void theWardrobesScreenHasAPlaceForEverything() {
        Set<Piece> shown = new HashSet<>();
        for (WardrobePage page : WardrobePage.values()) {
            Map<Piece, Integer> slots = WardrobeLayout.slots(page);
            shown.addAll(slots.keySet());
            Set<Integer> used = new HashSet<>(List.of(WardrobeLayout.OFF, WardrobeLayout.UNICORN, WardrobeLayout.TOKENS,
                    WardrobeLayout.EXIT, WardrobeLayout.PAGE, WardrobeLayout.MAKE_MIRROR));
            assertEquals(6, used.size());
            for (Kind k : Kind.values()) {
                assertTrue(used.add(WardrobeLayout.row(k)), k + "'s own row");
                assertEquals(0, WardrobeLayout.row(k) % 9, "a row starts at the left edge");
                assertFalse(page.title(k).isBlank());
            }
            for (Map.Entry<Piece, Integer> e : slots.entrySet()) {
                int slot = e.getValue();
                assertTrue(slot >= 0 && slot < WardrobeLayout.SIZE, e.getKey().id());
                assertTrue(used.add(slot), e.getKey().id() + " shares slot " + slot);
                assertEquals(WardrobeLayout.row(e.getKey().kind()) / 9, slot / 9,
                        e.getKey().id() + " is in its kind's row");
            }
        }
        assertEquals(new HashSet<>(DressCatalog.ALL), shown, "every piece is on a page");
        assertEquals(53, WardrobeLayout.PAGE, "the page turns at the bottom right, on both pages");
        assertEquals(com.dierks.homecraft.gui.MenuStyle.exitSlot(WardrobeLayout.SIZE), WardrobeLayout.EXIT,
                "the way out is where every HCM screen has it");
        Set<Integer> ask = new HashSet<>(List.of(WardrobeLayout.ASK_PIECE, WardrobeLayout.ASK_PRICE,
                WardrobeLayout.ASK_YES, WardrobeLayout.ASK_NO, WardrobeLayout.GOAL_DO, WardrobeLayout.GOAL_ARROW,
                WardrobeLayout.GOAL_PIECE, WardrobeLayout.EXIT));
        assertEquals(8, ask.size(), "nothing on a piece's own page shares a slot");
        Set<Integer> make = new HashSet<>(List.of(WardrobeLayout.RECIPE_ARROW, WardrobeLayout.RECIPE_MADE,
                WardrobeLayout.RECIPE_HOW, WardrobeLayout.RECIPE_HOW + 1, WardrobeLayout.RECIPE_HOW + 2,
                WardrobeLayout.EXIT));
        for (int i = 0; i < 9; i++) {
            make.add(WardrobeLayout.RECIPE_GRID + i / 3 * 9 + i % 3);
        }
        assertEquals(15, make.size(), "nor on the page that shows how to make a mirror");
        assertTrue(WardrobeLayout.ASK_YES % 9 < WardrobeLayout.ASK_NO % 9, "yes on the left, no on the right");
    }

    @Test
    void herPageIsExactlyWhereItWas() {
        Map<String, Integer> was = Map.ofEntries(Map.entry("crown_gold", 1), Map.entry("tiara_silver", 2),
                Map.entry("crown_flower", 3), Map.entry("tiara_star", 4), Map.entry("hat_princess", 5),
                Map.entry("tiara_rose", 6), Map.entry("bow_pink", 7), Map.entry("dress_pink", 10), Map.entry("dress_purple", 11),
                Map.entry("dress_blue", 12), Map.entry("dress_yellow", 13), Map.entry("dress_green", 14),
                Map.entry("dress_rainbow", 15), Map.entry("shoes_ruby", 19), Map.entry("shoes_glass", 20),
                Map.entry("shoes_gold", 21), Map.entry("wings_fairy", 28), Map.entry("wings_butterfly", 29));
        Map<String, Integer> now = new java.util.HashMap<>();
        WardrobeLayout.slots(WardrobePage.PRINCESS).forEach((p, slot) -> now.put(p.id(), slot));
        assertEquals(was, now, "she knows where each of her things is, and can't read");
        assertEquals(List.of(0, 9, 18, 27, 8, 40, 45, 49), List.of(WardrobeLayout.HEAD_ROW, WardrobeLayout.DRESS_ROW,
                WardrobeLayout.SHOES_ROW, WardrobeLayout.WINGS_ROW, WardrobeLayout.OFF, WardrobeLayout.UNICORN,
                WardrobeLayout.TOKENS, WardrobeLayout.EXIT));
        assertEquals(WardrobePage.PRINCESS, WardrobePage.of(0));
        assertEquals(WardrobePage.GENTLEMAN, WardrobePage.of(1));
        assertEquals(WardrobePage.PRINCESS, WardrobePage.of(9), "a page nobody knows is hers");
        assertEquals(WardrobePage.PRINCESS, WardrobePage.PRINCESS.other().other());
    }

    @Test
    void aSuitTakesADresssPlaceAndACapeTheWings() {
        Outfit o = Outfit.of(List.of("dress_pink", "wings_fairy", "crown_gold"));
        o = o.with(DressCatalog.get("suit_tuxedo")).with(DressCatalog.get("cape_opera"));
        assertEquals(Set.of("suit_tuxedo", "cape_opera", "crown_gold"), o.ids(), "mixed as they like");
        DressRules.Look legs = DressRules.looks(o).get(EquipmentSlot.LEGS);
        assertEquals("suit_tuxedo", legs.asset(), "trousers");
        assertEquals("suit_tuxedo__cape_opera", DressRules.looks(o).get(EquipmentSlot.CHEST).asset());
    }

    @Test
    void anOutfitHoldsOnePieceOfAKind() {
        Piece gold = DressCatalog.get("crown_gold");
        Piece star = DressCatalog.get("tiara_star");
        Piece pink = DressCatalog.get("dress_pink");
        Outfit o = Outfit.NONE.with(gold).with(pink);
        assertTrue(o.has(gold) && o.has(pink));
        Outfit swapped = o.with(star);
        assertTrue(swapped.has(star));
        assertFalse(swapped.has(gold), "a second crown takes the first one's place");
        assertTrue(o.has(gold), "an outfit never changes; with() gives a new one");
        assertEquals(Set.of("tiara_star", "dress_pink"), swapped.ids());
        assertEquals(swapped, Outfit.of(List.of("dress_pink", "tiara_star")));
        assertTrue(swapped.without(Kind.HEAD).without(Kind.DRESS).empty());
        assertEquals(Outfit.NONE, Outfit.of(List.of("no_such", "")), "an id nobody knows is no piece");
        assertEquals(1, Outfit.of(List.of("crown_gold", "tiara_star")).ids().size(), "two of a kind: one is on");
    }
}
