package com.dierks.homecraft.crafting;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * The running server as {@link RecipeLedger} uses it, and the print of a recipe's result.
 *
 * <p>On Paper 26.2 and 26.3 every {@code addRecipe} and every successful {@code removeRecipe} already sends the tags,
 * the recipes and the recipe book to every player (read from both servers' code), so nothing here asks for a resend.
 * Paper 26.3 has {@code Server#addRecipes(Iterable)} and {@code #removeRecipes(Iterable)}, which do that once for the
 * lot; HCM compiles against 26.2, which hasn't, so they are found by name and used where they are.
 */
public final class BukkitRecipes implements RecipeLedger.Server<Recipe> {

    private static final MethodHandle ADD_ALL = find("addRecipes");
    private static final MethodHandle REMOVE_ALL = find("removeRecipes");

    private static MethodHandle find(String name) {
        try {
            return MethodHandles.publicLookup().findVirtual(org.bukkit.Server.class, name,
                    MethodType.methodType(boolean.class, Iterable.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public boolean present(NamespacedKey key) {
        try {
            return Bukkit.getRecipe(key) != null;
        } catch (RuntimeException e) {
            return true; // it is there, the server just can't show it as a Bukkit recipe
        }
    }

    @Override
    public boolean add(Recipe recipe) {
        return Bukkit.addRecipe(recipe);
    }

    @Override
    public boolean remove(NamespacedKey key) {
        return Bukkit.removeRecipe(key);
    }

    @Override
    public boolean bulk() {
        return ADD_ALL != null && REMOVE_ALL != null;
    }

    @Override
    public void addAll(List<Recipe> recipes) {
        call(ADD_ALL, recipes);
    }

    @Override
    public void removeAll(List<NamespacedKey> keys) {
        call(REMOVE_ALL, keys);
    }

    private static void call(MethodHandle method, Iterable<?> what) {
        try {
            boolean ignored = (boolean) method.invoke(Bukkit.getServer(), what);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    @Override
    public boolean stopping() {
        try {
            return Bukkit.isStopping();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * What makes a recipe's result this item, for {@link RecipeLedger.Want#print}: the item itself, but a head by its
     * skin and not by its profile's id. {@code util.Heads} gives every head it builds a new random id, so two builds of
     * the same Personal Computer are never equal as items, and comparing them would put every skinned block's recipe
     * on the server again at each reload. {@link RecipeSelfTest} checks at every start-up that each of the plugin's
     * recipes, built twice, does give equal prints.
     */
    public static Object print(ItemStack item) {
        if (item == null) {
            return "nothing";
        }
        ItemStack copy = item.clone();
        try {
            if (copy.getItemMeta() instanceof SkullMeta skull && skull.getPlayerProfile() != null) {
                PlayerProfile profile = skull.getPlayerProfile();
                TreeSet<String> skin = new TreeSet<>();
                for (ProfileProperty p : profile.getProperties()) {
                    skin.add(p.getName() + "=" + p.getValue());
                }
                skull.setPlayerProfile(null);
                copy.setItemMeta(skull);
                return List.of(copy, new ArrayList<>(skin));
            }
        } catch (RuntimeException | LinkageError e) {
            return item.clone(); // compared as it is: put on again at each reload, never left stale
        }
        return copy;
    }
}
