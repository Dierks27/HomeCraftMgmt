package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.CookbookItem;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.food.KitchenService;
import com.dierks.homecraft.gui.food.CookbookMenu;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /hcm cookbook} (0.64.0): the picture Cookbook, for everyone ({@value #USE}); and
 * {@code /hcm cookbook give <player> [amount]} for admins (hcm.admin): the Cookbook item, drawn by the pack for a
 * player whose pack loaded. The words are checked before the plugin is touched ({@link #argsError}).
 */
public final class CookbookCommand {

    /** The permission to open the Cookbook (everyone has it). */
    public static final String USE = "hcm.cookbook.use";
    static final String USAGE = "Usage: /hcm cookbook | /hcm cookbook give <player> [amount]";
    /** The most one give hands out. */
    static final int MAX = 64;

    private CookbookCommand() {
    }

    /** What is wrong with the words of {@code /hcm cookbook ...} ({@code args[0]} is "cookbook"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null; // the screen
        }
        if (!args[1].equalsIgnoreCase("give")) {
            return USAGE;
        }
        if (args.length < 3 || args.length > 4) {
            return USAGE;
        }
        if (args.length == 4) {
            try {
                int n = Integer.parseInt(args[3]);
                if (n < 1 || n > MAX) {
                    return "The amount is 1-" + MAX + ".";
                }
            } catch (NumberFormatException e) {
                return "'" + args[3] + "' is not a number.";
            }
        }
        return null;
    }

    /** {@code /hcm cookbook ...}: {@code args[0]} is "cookbook". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        boolean give = args.length >= 2;
        if (give && !sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        if (!give) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Text.of("&cThe Cookbook is a screen - open it in game. " + USAGE));
                return;
            }
            if (!sender.hasPermission(USE)) {
                sender.sendMessage(Text.of("&cYou don't have permission."));
                return;
            }
            CookbookMenu.open(plugin, player, null);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Text.of("&c" + args[2] + " isn't online."));
            return;
        }
        int n = args.length == 4 ? Integer.parseInt(args[3]) : 1;
        KitchenService kitchen = plugin.kitchen();
        boolean draws = kitchen != null && kitchen.draws(target);
        for (int i = 0; i < n; i++) {
            ItemStack book = KitchenItems.look(CookbookItem.ID, 1, draws);
            Map<Integer, ItemStack> over = target.getInventory().addItem(book);
            for (ItemStack o : over.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), o);
            }
        }
        sender.sendMessage(Text.of("&aGave &f" + n + " Cookbook" + (n == 1 ? "" : "s") + " &ato &f" + target.getName()
                + "&a."));
    }

    /** The tab list for {@code /hcm cookbook ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("hcm.admin")) {
            return out;
        }
        if (args.length == 2) {
            if ("give".startsWith(args[1].toLowerCase(Locale.ROOT))) {
                out.add("give");
            }
        } else if (args.length == 3 && args[1].equalsIgnoreCase("give")) {
            String typed = args[2].toLowerCase(Locale.ROOT);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(typed)) {
                    out.add(p.getName());
                }
            }
        }
        return out;
    }
}
