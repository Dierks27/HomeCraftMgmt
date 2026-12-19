package com.dierks.craftbridge.api;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * TEST ONLY: a copy of the signatures of CraftBridge 0.20.0's JEI service, under its real name, so
 * {@code food.KitchenJeiTest} can reach it by name exactly as HCM does on a server. HCM never compiles against
 * CraftBridge; this file is not in the plugin.
 */
public interface CraftBridgeJei {

    void registerIdentity(Plugin plugin, Collection<NamespacedKey> keys);

    void registerItems(Plugin plugin, Function<Player, ? extends Collection<ItemStack>> items);

    void describeRecipe(Plugin plugin, NamespacedKey recipe, List<? extends Collection<ItemStack>> slots);

    void requestRefresh();
}
