package com.dierks.homecraft.food;

import com.dierks.craftbridge.api.CraftBridgeJei;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 0.64.0, the Kitchen told to JEI through CraftBridge's {@code CraftBridgeJei} service, reached by name: nothing happens
 * without CraftBridge, with one older than 0.20 (no such class) or with no service registered; with the service, it is
 * told the food id key, the items, every recipe's slots, and asked to send again only when players are on.
 */
class KitchenJeiTest {

    /** A CraftBridge that writes down what it is told. */
    static final class Fake implements CraftBridgeJei {
        final List<String> calls = new ArrayList<>();
        Collection<NamespacedKey> keys;
        Function<Player, ? extends Collection<ItemStack>> items;
        final Map<NamespacedKey, List<? extends Collection<ItemStack>>> recipes = new LinkedHashMap<>();
        final List<NamespacedKey> removed = new ArrayList<>();
        int refreshes;

        @Override
        public void registerIdentity(Plugin plugin, Collection<NamespacedKey> keys) {
            calls.add("identity");
            this.keys = keys;
        }

        @Override
        public void registerItems(Plugin plugin, Function<Player, ? extends Collection<ItemStack>> items) {
            calls.add("items");
            this.items = items;
        }

        @Override
        public void describeRecipe(Plugin plugin, NamespacedKey recipe, List<? extends Collection<ItemStack>> slots) {
            calls.add("recipe");
            if (slots == null) {
                removed.add(recipe);
                recipes.remove(recipe);
            } else {
                recipes.put(recipe, slots);
            }
        }

        @Override
        public void requestRefresh() {
            calls.add("refresh");
            refreshes++;
        }
    }

    private static NamespacedKey key(String path) {
        return new NamespacedKey("homecraftmanagement", path);
    }

    private static final ClassLoader HERE = KitchenJeiTest.class.getClassLoader();

    @Test
    void withoutCraftBridgeNothingHappens() {
        assertNull(KitchenJei.link(null, api -> new Fake()), "no CraftBridge on the server");
        assertNull(KitchenJei.link(HERE, null));
    }

    @Test
    void aCraftBridgeBefore020HasNoSuchService() throws Exception {
        boolean[] asked = {false};
        try (URLClassLoader old = new URLClassLoader(new URL[0], null)) {
            assertNull(KitchenJei.link(old, api -> {
                asked[0] = true;
                return new Fake();
            }), "the class isn't there: skipped");
        }
        assertFalse(asked[0], "and Bukkit's services are never asked");
        assertEquals("com.dierks.craftbridge.api.CraftBridgeJei", KitchenJei.API);
        assertEquals("CraftBridge", KitchenJei.CRAFTBRIDGE);
    }

    @Test
    void theClassButNoServiceRegistered() {
        assertNull(KitchenJei.link(HERE, api -> null), "CraftBridge's JEI side is switched off: skipped");
        assertNull(KitchenJei.link(HERE, api -> {
            throw new IllegalStateException("services not up");
        }), "whatever goes wrong asking is 'none'");
    }

    @Test
    void theServiceIsToldEverything() throws Exception {
        Fake fake = new Fake();
        Class<?>[] askedFor = {null};
        KitchenJei.Link link = KitchenJei.link(HERE, api -> {
            askedFor[0] = api;
            return fake;
        });
        assertNotNull(link);
        assertSame(CraftBridgeJei.class, askedFor[0], "asked for by its class, loaded through CraftBridge's loader");
        Function<Player, Collection<ItemStack>> items = p -> List.of();
        Map<NamespacedKey, List<List<ItemStack>>> recipes = new LinkedHashMap<>();
        recipes.put(key("food_brownie"), List.of(List.of(), List.of(), List.of()));
        recipes.put(key("food_pizza_smoker"), List.of(List.of()));
        int n = KitchenJei.tell(link, null, List.of(key("food")), items, recipes, List.of(), false);
        assertEquals(2, n);
        assertEquals(List.of(key("food")), List.copyOf(fake.keys), "a stack is a Kitchen item by its food id");
        assertSame(items, fake.items, "the items, as each player sees them");
        assertEquals(List.of(key("food_brownie"), key("food_pizza_smoker")), List.copyOf(fake.recipes.keySet()));
        assertEquals(3, fake.recipes.get(key("food_brownie")).size(), "one entry a part, in the parts' order");
        assertEquals(0, fake.refreshes, "on enable nothing is sent again: nobody is on");
        assertEquals(List.of("identity", "items", "recipe", "recipe"), fake.calls);
    }

    @Test
    void aReloadTakesBackWhatIsGoneAndAsksToSendAgain() throws Exception {
        Fake fake = new Fake();
        KitchenJei.Link link = KitchenJei.link(HERE, api -> fake);
        Map<NamespacedKey, List<List<ItemStack>>> first = new LinkedHashMap<>();
        first.put(key("food_taco"), List.of(List.of()));
        first.put(key("food_pizza_smoker"), List.of(List.of()));
        KitchenJei.tell(link, null, List.of(key("food")), p -> List.of(), first, List.of(), false);
        // the taco is left out (kitchen.disabled) and the config reloaded with players on
        Map<NamespacedKey, List<List<ItemStack>>> second = new LinkedHashMap<>();
        second.put(key("food_pizza_smoker"), List.of(List.of()));
        int n = KitchenJei.tell(link, null, List.of(key("food")), p -> List.of(), second, first.keySet(), true);
        assertEquals(1, n);
        assertEquals(List.of(key("food_taco")), fake.removed, "the taco's description is taken back, the pizza's kept");
        assertEquals(List.of(key("food_pizza_smoker")), List.copyOf(fake.recipes.keySet()));
        assertEquals(1, fake.refreshes, "and the players' JEI is sent the list again");
        assertEquals("refresh", fake.calls.getLast(), "last, after everything is registered");
    }

    /** A service that isn't the one HCM knows (a method missing) is an error to the caller, which stops and says so. */
    @Test
    void aServiceOfAnotherShapeIsAnErrorNotASilentHalf() {
        KitchenJei.Link odd = new KitchenJei.Link(Runnable.class, (Runnable) () -> {
        });
        assertThrows(ReflectiveOperationException.class, () -> KitchenJei.tell(odd, null, List.of(), p -> List.of(),
                Map.of(), List.of(), false));
    }

    @Test
    void whatJeiLists() {
        List<String> all = KitchenJei.listed(id -> true);
        assertEquals(FoodCatalog.ids().size() + 2 * FoodTag.PRODUCE.size() + 1, all.size());
        assertTrue(all.containsAll(FoodCatalog.ids()), "every dish and ingredient");
        assertTrue(all.containsAll(FoodTag.PRODUCE), "the crops' produce");
        assertTrue(all.contains("tomato_seeds") && all.contains("chili_pepper_seeds"), "their seed packets: in no recipe");
        assertTrue(all.contains(CookbookItem.ID), "and the Cookbook");
        assertEquals(all.size(), new java.util.HashSet<>(all).size(), "each once");
        List<String> noTaco = KitchenJei.listed(id -> !id.equals("taco"));
        assertFalse(noTaco.contains("taco"), "a food left out is not listed");
        assertTrue(noTaco.contains("tomato"));
    }

    @Test
    void wiredAfterEveryRegistration() throws Exception {
        String service = KitchenPicturesTest.source("food/KitchenService.java");
        int register = service.indexOf("void registerRecipes() {");
        int selfCheck = service.indexOf("selfCheck();", register);
        int sync = service.indexOf("jei.sync(registered, ", selfCheck);
        assertTrue(register >= 0 && selfCheck > register && sync > selfCheck, "after the recipes are registered");
        String jei = KitchenPicturesTest.source("food/KitchenJei.java");
        assertTrue(jei.contains("List.of(Keys.FOOD)"), "the food id is the identity");
        assertTrue(jei.contains("KitchenItems.look(id, 1, draws)"), "each item in the asking player's look");
        assertTrue(jei.contains("ItemStack item = KitchenItems.make(p.food(), 1);"), "a tagged part as the item itself");
        assertFalse(service.contains("import com.dierks.craftbridge") || jei.contains("import com.dierks.craftbridge"),
                "CraftBridge is never a compile dependency");
    }

    @Test
    void theSameListIsNotSentToPlayersTwice() {
        // /hcm reload with nothing about the Kitchen changed: CraftBridge is told again, the players are not
        KitchenJei.Told told = new KitchenJei.Told();
        assertTrue(told.resend(true, false, List.of("recipes", "items")), "the first time, with someone online");
        assertFalse(told.resend(true, false, List.of("recipes", "items")), "the same again: nobody is sent it");
        assertFalse(told.resend(true, false, List.of("recipes", "items")), "nor at the reload after that");
        assertTrue(told.resend(true, false, List.of("recipes", "other items")), "something changed");
        assertFalse(told.resend(true, false, List.of("recipes", "other items")), "and then it is the same again");
    }

    @Test
    void nobodyOnlineIsSentNothingAndTheNextReloadDoesNotMakeUpForIt() {
        KitchenJei.Told told = new KitchenJei.Told();
        assertFalse(told.resend(false, false, List.of("recipes", "items")), "on enable: nobody is on");
        assertFalse(told.resend(false, true, List.of("recipes", "other items")), "nobody to send a change to");
        // whoever joins after that is sent everything on joining; a reload then with nothing changed sends nothing
        assertFalse(told.resend(true, false, List.of("recipes", "other items")));
    }

    /**
     * {@code kitchen.book_pictures} switched off and {@code /hcm reload}: every Kitchen recipe goes on the server again
     * with a plain result, while what CraftBridge is told (the slots, the list in both looks) is word for word the same.
     * CraftBridge 0.20.1 builds a player's exact recipes from the server's and sends them only when asked, so it is
     * asked whenever the recipes changed, as it was at every reload before the same list stopped being sent twice.
     */
    @Test
    void recipesPutOnTheServerAgainAreSentAlthoughTheListIsTheSame() {
        KitchenJei.Told told = new KitchenJei.Told();
        Object same = List.of("recipes", "items");
        assertTrue(told.resend(true, false, same));
        assertTrue(told.resend(true, true, List.of("recipes", "items")), "the recipes changed under the same list");
        assertFalse(told.resend(true, false, List.of("recipes", "items")), "the reload after it changes nothing");
        assertTrue(told.resend(true, true, List.of("recipes", "other items")), "both at once is still one asking");
    }

    @Test
    void theKitchenSaysWhetherItsRecipesChanged() throws Exception {
        // wiring that needs a server to run: what the ledger did to the Kitchen's recipes reaches the decision above
        String service = KitchenPicturesTest.source("food/KitchenService.java");
        assertTrue(service.contains("jei.sync(registered, !Bukkit.getOnlinePlayers().isEmpty(), done.changed());"));
        String jei = KitchenPicturesTest.source("food/KitchenJei.java");
        assertTrue(jei.contains("lastTold.resend(playersOnline, recipesChanged, told(recipes))"));
    }
}
