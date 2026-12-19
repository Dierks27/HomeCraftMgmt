package com.dierks.homecraft.food;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.gui.food.CookbookMenu;
import com.dierks.homecraft.util.Whereabouts;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * 0.64.0: a right-click with the Cookbook ({@link CookbookItem}) opens the picture Cookbook. When it opens is
 * {@link CookbookItem#opens} (pure): never in an HCM game, and a crafting table, a furnace or a chest still answers its
 * own tap. The click is cancelled, so the book is never used up, shelved in a chiseled bookshelf or put anywhere.
 */
public final class CookbookListener implements Listener {

    private final HomeCraftManagement plugin;

    public CookbookListener(HomeCraftManagement plugin) {
        this.plugin = plugin;
    }

    // Not ignoreCancelled: Bukkit marks a right-click on the air as cancelled from the start (as the Card Binder's).
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (!CookbookItem.is(item) || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        Player p = event.getPlayer();
        Block clicked = action == Action.RIGHT_CLICK_BLOCK ? event.getClickedBlock() : null;
        boolean hcmBlock = clicked != null && plugin.blockService().at(clicked.getLocation()).isPresent();
        if (!CookbookItem.opens(true, Whereabouts.inGameSession(plugin, p), clicked == null ? null : clicked.getType(),
                p.isSneaking(), hcmBlock)) {
            return;
        }
        event.setCancelled(true); // never shelved, never used on the block
        if (event.getHand() == EquipmentSlot.OFF_HAND && CookbookItem.is(p.getInventory().getItemInMainHand())) {
            return; // the main hand's own click opened it
        }
        if (!CookbookMenu.reading(p)) {
            CookbookMenu.open(plugin, p, null);
        }
    }
}
