package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.Dish;
import com.dierks.homecraft.food.FoodCatalog;
import com.dierks.homecraft.food.FoodTag;
import com.dierks.homecraft.food.KitchenItems;
import com.dierks.homecraft.food.KitchenRecipe;
import com.dierks.homecraft.food.KitchenRecipes;
import com.dierks.homecraft.food.KitchenService;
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
 * {@code /hcm food} (0.63, the Kitchen), admin only (hcm.admin): {@code list} shows every food and ingredient by group
 * with its id, how it is made and its treat; {@code give <player> <id> [n]} hands one out (a dish, or the crops' produce),
 * drawn by the pack for a player whose pack loaded. The permission and the word are checked before the plugin is touched.
 */
public final class FoodCommand {

    static final List<String> VERBS = List.of("list", "give");
    static final String USAGE = "Usage: /hcm food list | /hcm food give <player> <id> [amount]";
    /** The most one give hands out. */
    static final int MAX = 576;

    private FoodCommand() {
    }

    /** {@code /hcm food ...}: {@code args[0]} is "food". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String verb = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        switch (verb) {
            case "list" -> list(plugin, sender);
            case "give" -> give(plugin, sender, args);
            default -> sender.sendMessage(Text.of("&c" + USAGE));
        }
    }

    /** Every id {@code give} takes: the dishes and the produce. */
    static List<String> giveable() {
        List<String> out = new ArrayList<>(FoodCatalog.ids());
        out.addAll(FoodTag.PRODUCE);
        return out;
    }

    /** How a dish is made, in a few words: "craft: dough, tomato_sauce, cheese" or "cook (furnace, smoker): raw_pizza". */
    static String howMade(String id) {
        List<String> ways = new ArrayList<>();
        for (KitchenRecipe r : KitchenRecipes.making(id)) {
            List<String> parts = new ArrayList<>();
            for (KitchenRecipe.Part p : r.parts()) {
                parts.add(p.tagged() ? p.food() : p.toString().toLowerCase(Locale.ROOT));
            }
            if (r.kind() == KitchenRecipe.Kind.CRAFT) {
                ways.add("craft: " + String.join(", ", parts));
            } else {
                List<String> at = new ArrayList<>();
                for (KitchenRecipe.Station s : KitchenRecipe.Station.values()) {
                    if (r.stations().contains(s)) {
                        at.add(s.word());
                    }
                }
                ways.add("cook (" + String.join(", ", at) + "): " + parts.getFirst());
            }
        }
        return ways.isEmpty() ? "grown" : String.join("; ", ways);
    }

    private static void list(HomeCraftManagement plugin, CommandSender sender) {
        var k = plugin.config().kitchen();
        sender.sendMessage(Text.of("&6The Kitchen &7- " + (k.enabled() ? "&aon" : "&coff &7(kitchen.enabled)")
                + "&7, treats " + (k.effects() ? "&aon" : "&coff") + "&7. " + FoodCatalog.foods().size()
                + " foods, " + FoodCatalog.of(Dish.Group.INGREDIENT).size() + " ingredients."));
        for (Dish.Group g : Dish.Group.values()) {
            sender.sendMessage(Text.of("&e" + g.name().charAt(0) + g.name().substring(1).toLowerCase(Locale.ROOT)
                    + ":"));
            for (Dish d : FoodCatalog.of(g)) {
                String treat = d.treat() == null ? "" : " &d+" + d.treat().effect() + " " + d.treat().seconds() + "s";
                String off = k.disabled().contains(d.id()) ? " &c(left out)" : "";
                sender.sendMessage(Text.of(" &f" + d.id() + " &8- &7" + howMade(d.id()) + treat + off));
            }
        }
        sender.sendMessage(Text.of("&7Produce: &f" + String.join(", ", FoodTag.PRODUCE)));
    }

    private static void give(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Text.of("&c" + USAGE));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Text.of("&c" + args[2] + " isn't online."));
            return;
        }
        String id = args[3].toLowerCase(Locale.ROOT);
        if (!giveable().contains(id)) {
            sender.sendMessage(Text.of("&cNo food '" + id + "'. &7/hcm food list shows the ids."));
            return;
        }
        int n = 1;
        if (args.length >= 5) {
            try {
                n = Integer.parseInt(args[4]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Text.of("&c'" + args[4] + "' is not a number."));
                return;
            }
        }
        n = Math.max(1, Math.min(MAX, n));
        KitchenService kitchen = plugin.kitchen();
        int left = n;
        while (left > 0) {
            ItemStack one = KitchenItems.make(id, 1);
            if (one == null) {
                sender.sendMessage(Text.of("&cCouldn't make " + id + "."));
                return;
            }
            int stack = Math.min(left, one.getMaxStackSize());
            ItemStack item = KitchenItems.make(id, stack);
            if (kitchen != null) {
                kitchen.lookFor(target, item);
            }
            Map<Integer, ItemStack> over = target.getInventory().addItem(item);
            for (ItemStack o : over.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), o);
            }
            left -= stack;
        }
        sender.sendMessage(Text.of("&aGave &f" + n + " " + id + " &ato &f" + target.getName() + "&a."));
    }

    /** The tab list for {@code /hcm food ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("hcm.admin")) {
            return out;
        }
        if (args.length == 2) {
            match(out, args[1], VERBS);
        } else if (args.length == 3 && args[1].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            match(out, args[2], names);
        } else if (args.length == 4 && args[1].equalsIgnoreCase("give")) {
            match(out, args[3], giveable());
        } else if (args.length == 5 && args[1].equalsIgnoreCase("give")) {
            match(out, args[4], List.of("1", "16", "64"));
        }
        return out;
    }

    private static void match(List<String> out, String typed, List<String> options) {
        String t = typed.toLowerCase(Locale.ROOT);
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(t)) {
                out.add(o);
            }
        }
    }
}
