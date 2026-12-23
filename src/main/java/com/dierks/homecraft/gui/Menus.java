package com.dierks.homecraft.gui;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.pack.FoodArt;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Small helpers for building GUI icons and formatting. The house style they follow (titles, where Back, How to play
 * and the page arrows go, lore width) is {@link MenuStyle} (0.59.0).
 */
public final class Menus {

    public static final ItemStack FILLER = icon(Material.GRAY_STAINED_GLASS_PANE, " ");

    private Menus() {
    }

    /**
     * A "Your balance: $X" info icon for shopping GUIs. Rebuilt each time the menu
     * refreshes, so it reflects the player's live Vault balance after every trade.
     */
    public static ItemStack balance(HomeCraftManagement plugin, Player player) {
        return icon(Material.GOLD_INGOT, "&6Your balance", money(plugin, plugin.economy().balance(player)));
    }

    /**
     * A money figure, in the one colour money is allowed to be.
     *
     * <p>Gold means "this is an amount of money" and nothing else; the LABEL carries which way it
     * is flowing ("&amp;7You pay: ", "&amp;7You get: "). Prices used to be green in the Store, red in the
     * Market, white at checkout, aqua in the auction house and gold in the Marketplace — and the
     * red one was the sell price, painted the same colour as OUT OF STOCK and every error, which
     * told a child that the number making her richer was a kind of breakage.
     */
    public static String money(HomeCraftManagement plugin, double amount) {
        return "&6" + plugin.economy().format(amount);
    }

    /**
     * An icon with an '&amp;'-coded name and lore lines. 0.59.0: each lore line is wrapped at
     * {@link MenuStyle#LORE_WIDTH} letters ({@link #lore}), so a long rule never runs across the screen.
     */
    public static ItemStack icon(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.of(name));
            if (lore.length > 0) {
                meta.lore(lore(lore));
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /** 0.59.0: lore lines as components, each wrapped at {@link MenuStyle#LORE_WIDTH} ({@link MenuStyle#wrap}). */
    public static List<net.kyori.adventure.text.Component> lore(String... lore) {
        List<net.kyori.adventure.text.Component> lines = new ArrayList<>(lore.length);
        for (String line : lore) {
            for (String part : MenuStyle.wrap(line, MenuStyle.LORE_WIDTH)) {
                lines.add(Text.of(part));
            }
        }
        return lines;
    }

    /**
     * 0.59.0: an icon made elsewhere (a game's own tile) with its lore re-wrapped at {@link MenuStyle#LORE_WIDTH}: a
     * copy, the original untouched. Lines already short enough come back exactly as they were.
     */
    public static ItemStack tidy(ItemStack icon) {
        if (icon == null) {
            return null;
        }
        ItemStack out = icon.clone();
        ItemMeta meta = out.getItemMeta();
        if (meta == null || meta.lore() == null) {
            return out;
        }
        net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer amp =
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand();
        List<net.kyori.adventure.text.Component> lines = new ArrayList<>();
        boolean changed = false;
        for (net.kyori.adventure.text.Component c : meta.lore()) {
            String legacy = amp.serialize(c);
            List<String> parts = MenuStyle.wrap(legacy, MenuStyle.LORE_WIDTH);
            if (parts.size() == 1) {
                lines.add(c);
            } else {
                changed = true;
                for (String part : parts) {
                    lines.add(Text.of(part));
                }
            }
        }
        if (changed) {
            meta.lore(lines);
            out.setItemMeta(meta);
        }
        return out;
    }

    /** 0.59.0: the way-out tile: "&amp;cBack" when there is somewhere to go back to, else "&amp;cClose". */
    public static ItemStack exit(boolean back) {
        return icon(Material.BARRIER, back ? "&cBack" : "&cClose");
    }

    /** 0.68.1: whether {@code viewer} is drawn HCM's own pictures now (their pack loaded; never Bedrock). */
    public static boolean draws(HomeCraftManagement plugin, Player viewer) {
        PackModels pack = plugin == null ? null : plugin.packModels();
        return pack != null && pack.drawsFor(viewer);
    }

    /**
     * 0.68.1: {@code icon} drawn as {@code model} ({@code hcm:<name>}) for a viewer whose pack loaded; as it is for
     * everyone else, and when {@code model} is null. Changes {@code icon} in place.
     */
    public static ItemStack painted(HomeCraftManagement plugin, Player viewer, ItemStack icon, String model) {
        if (model != null && draws(plugin, viewer)) {
            icon.setData(DataComponentTypes.ITEM_MODEL, Key.key(model));
        }
        return icon;
    }

    /**
     * 0.68.1: the way out ({@link #exit(boolean)}) as {@code viewer} sees it: the pack's painted buttons (the blue Back,
     * the red Close, the Cookbook's own), or the plain barrier without the pack. Every screen a child uses asks here.
     */
    public static ItemStack exit(HomeCraftManagement plugin, Player viewer, boolean back) {
        return exit(plugin, viewer, exit(back), back);
    }

    /** {@link #exit(HomeCraftManagement, Player, boolean)} for a way out with words of its own ({@code button}). */
    public static ItemStack exit(HomeCraftManagement plugin, Player viewer, ItemStack button, boolean back) {
        return painted(plugin, viewer, button, FoodArt.modelId(back ? FoodArt.BACK : FoodArt.CLOSE));
    }

    /** 0.59.0: the previous-page arrow ({@link MenuStyle#PREV}), saying which page it goes to (1-based). */
    public static ItemStack prevPage(int page, int pages) {
        return icon(Material.ARROW, "&f◀ Previous page", "&7Page " + page + " of " + pages);
    }

    /** 0.59.0: the next-page arrow ({@link MenuStyle#NEXT}), saying which page it goes to (1-based). */
    public static ItemStack nextPage(int page, int pages) {
        return icon(Material.ARROW, "&fNext page ▶", "&7Page " + page + " of " + pages);
    }

    /**
     * Force the enchantment shimmer on or off.
     *
     * <p>Always pass an explicit value rather than leaving the override unset. Some materials
     * glint on their own — {@link Material#NETHER_STAR} and {@link Material#ENCHANTED_BOOK} among
     * them — so an unset override would leave such a tile shimmering permanently, and a glint used
     * to mean "selected" would be telling a lie on the one tab that is always on screen.
     */
    public static ItemStack glint(ItemStack item, boolean on) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setEnchantmentGlintOverride(on);
            item.setItemMeta(meta);
        }
        return item;
    }

    /**
     * Put a number on the icon as its stack count.
     *
     * <p>The only text an inventory tile shows without a hover. Useful when a row of otherwise
     * identical buttons differ by a magnitude — three red panes are three red panes until one of
     * them says 64.
     */
    public static ItemStack count(ItemStack item, int amount) {
        item.setAmount(Math.max(1, Math.min(64, amount)));
        return item;
    }

    /**
     * Put an exact number on the icon, up to 99 (the most a stack can say). A greater one is not put there at all: a stack
     * that says 64 for 512 tokens is wrong (the owner: "we both had 65 tokens or something like that"), so the screen says
     * it in words that can be seen without a hover, such as its title.
     */
    public static ItemStack exact(ItemStack item, int amount) {
        int shown = MenuStyle.shownExactly(amount);
        if (shown > 64) {
            item.editMeta(m -> m.setMaxStackSize(99));
        }
        item.setAmount(shown);
        return item;
    }

    /** Format a real-time remaining duration (ms) as e.g. "1d 3h", "2h 5m", "45s". */
    public static String duration(long millis) {
        if (millis <= 0) {
            return "now";
        }
        long seconds = millis / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        }
        return secs + "s";
    }
}
