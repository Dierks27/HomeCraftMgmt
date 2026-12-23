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
        for (String id : List.of("crown_gold", "tiara_silver", "crown_flower", "tiara_star", "hat_princess", "tiara_rose",
                "dress_pink", "dress_purple", "dress_blue", "dress_yellow", "dress_green", "dress_rainbow",
                "shoes_ruby", "shoes_glass", "shoes_gold", "wings_fairy", "wings_butterfly")) {
            assertNotNull(DressCatalog.get(id), id);
        }
        assertEquals(6, DressCatalog.of(Kind.HEAD).size());
        assertEquals(6, DressCatalog.of(Kind.DRESS).size());
        assertEquals(3, DressCatalog.of(Kind.SHOES).size());
        assertEquals(2, DressCatalog.of(Kind.WINGS).size());
        for (Piece p : DressCatalog.ALL) {
            assertTrue(p.id().startsWith(switch (p.kind()) {
                case HEAD -> "";
                case DRESS -> "dress_";
                case SHOES -> "shoes_";
                case WINGS -> "wings_";
            }), p.id());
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
        assertEquals(2, starters, "she starts with one crown and one dress");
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
        Map<Piece, Integer> slots = WardrobeLayout.slots();
        assertEquals(DressCatalog.ALL.size(), slots.size());
        Set<Integer> used = new HashSet<>(List.of(WardrobeLayout.OFF, WardrobeLayout.UNICORN, WardrobeLayout.TOKENS,
                WardrobeLayout.EXIT, WardrobeLayout.MAKE_MIRROR));
        assertEquals(5, used.size());
        for (Kind k : Kind.values()) {
            assertTrue(used.add(WardrobeLayout.row(k)), k + "'s own row");
            assertEquals(0, WardrobeLayout.row(k) % 9, "a row starts at the left edge");
        }
        for (Map.Entry<Piece, Integer> e : slots.entrySet()) {
            int slot = e.getValue();
            assertTrue(slot >= 0 && slot < WardrobeLayout.SIZE, e.getKey().id());
            assertTrue(used.add(slot), e.getKey().id() + " shares slot " + slot);
            assertEquals(WardrobeLayout.row(e.getKey().kind()) / 9, slot / 9, e.getKey().id() + " is in its kind's row");
        }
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
