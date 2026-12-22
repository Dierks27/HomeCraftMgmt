package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.gui.wand.SpellWheelMenu;
import com.dierks.homecraft.util.Text;
import com.dierks.homecraft.wand.Spell;
import com.dierks.homecraft.wand.WandRules;
import com.dierks.homecraft.wand.WandService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * {@code /hcm wand}: the spell wheel, for everyone ({@value WandService#USE}); and for admins (hcm.admin)
 * {@code give <player>} (a Magic Wand, drawn by the pack for a player whose pack loaded; refused, with a line saying
 * so, when the player has no free slot: a wand is never dropped on the ground),
 * {@code unlock <player> <spell|all>} (teach a spell without its quest), {@code reset <player>} (back to the two
 * starting spells) and {@code status [player]}. The words are checked before the plugin is touched
 * ({@link #argsError}).
 */
public final class WandCommand {

    static final List<String> VERBS = List.of("give", "unlock", "reset", "status");
    static final String USAGE = "Usage: /hcm wand | /hcm wand give <player> | unlock <player> <spell|all> | reset"
            + " <player> | status [player]";

    private WandCommand() {
    }

    /** What is wrong with the words of {@code /hcm wand ...} ({@code args[0]} is "wand"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null; // the wheel
        }
        String verb = args[1].toLowerCase(Locale.ROOT);
        switch (verb) {
            case "give", "reset" -> {
                return args.length == 3 ? null : USAGE;
            }
            case "status" -> {
                return args.length <= 3 ? null : USAGE;
            }
            case "unlock" -> {
                if (args.length != 4) {
                    return USAGE;
                }
                if (!args[3].equalsIgnoreCase("all") && Spell.byId(args[3]) == null) {
                    return "No spell '" + args[3].toLowerCase(Locale.ROOT) + "'. The spells are " + String.join(", ",
                            Spell.ids()) + " (or all).";
                }
                return null;
            }
            default -> {
                return USAGE;
            }
        }
    }

    /** {@code /hcm wand ...}: {@code args[0]} is "wand". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        boolean admin = args.length >= 2;
        if (admin && !sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        WandService wand = plugin.wand();
        if (wand == null) {
            sender.sendMessage(Text.of("&cThe Magic Wand isn't running."));
            return;
        }
        if (!admin) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Text.of("&cThe spell wheel is a screen - open it in game. " + USAGE));
                return;
            }
            if (!sender.hasPermission(WandService.USE)) {
                sender.sendMessage(Text.of("&cYou don't have permission."));
                return;
            }
            if (!SpellWheelMenu.open(plugin, player)) {
                sender.sendMessage(Text.of("&7The Magic Wand doesn't work here."));
            }
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "give" -> give(wand, sender, args[2]);
            case "unlock" -> unlock(wand, sender, args[2], args[3]);
            case "reset" -> reset(wand, sender, args[2]);
            default -> status(wand, sender, args.length >= 3 ? args[2] : null);
        }
    }

    private static void give(WandService wand, CommandSender sender, String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            sender.sendMessage(Text.of("&c" + name + " isn't online."));
            return;
        }
        if (!WandRules.givesInto(target.getInventory().firstEmpty())) {
            // never onto the ground: a wand given into a full inventory would lie at her feet without her knowing
            sender.sendMessage(Text.of("&c" + target.getName() + " has no free slot, so no wand was given (it is never"
                    + " dropped on the ground). Free a slot and give it again."));
            return;
        }
        ItemStack item = wand.wandFor(target);
        Map<Integer, ItemStack> over = target.getInventory().addItem(item);
        if (!over.isEmpty()) {
            sender.sendMessage(Text.of("&cThe wand did not fit in " + target.getName() + "'s inventory; nothing was"
                    + " given."));
            return;
        }
        wand.settle(target);
        sender.sendMessage(Text.of("&aGave a &dMagic Wand &ato &f" + target.getName() + "&a."
                + (wand.settings().enabled() ? "" : " &7(wand.enabled is off: it does nothing until it is on)")));
    }

    /** A player by name: online, or one the server has seen. Null (and a line to the sender) for nobody. */
    private static UUID who(CommandSender sender, String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        OfflinePlayer seen = Bukkit.getOfflinePlayerIfCached(name);
        if (seen == null) {
            sender.sendMessage(Text.of("&cNo player '" + name + "' has been on this server."));
            return null;
        }
        return seen.getUniqueId();
    }

    private static void unlock(WandService wand, CommandSender sender, String name, String what) {
        UUID id = who(sender, name);
        if (id == null) {
            return;
        }
        List<Spell> teach = new ArrayList<>();
        if (what.equalsIgnoreCase("all")) {
            teach.addAll(List.of(Spell.values()));
        } else {
            teach.add(Spell.byId(what));
        }
        List<String> taught = new ArrayList<>();
        for (Spell s : teach) {
            if (wand.teach(id, s)) {
                taught.add(s.id());
            }
        }
        sender.sendMessage(Text.of(taught.isEmpty() ? "&7" + name + " knows " + (teach.size() == 1
                ? teach.getFirst().id() : "every spell") + " already."
                : "&a" + name + " learned &f" + String.join(", ", taught) + "&a."));
    }

    private static void reset(WandService wand, CommandSender sender, String name) {
        UUID id = who(sender, name);
        if (id == null) {
            return;
        }
        wand.reset(id);
        List<String> starters = new ArrayList<>();
        for (Spell s : Spell.starters()) {
            starters.add(s.id());
        }
        sender.sendMessage(Text.of("&a" + name + "'s spell book is new again: &f" + String.join(", ", starters)
                + "&a."));
    }

    private static void status(WandService wand, CommandSender sender, String name) {
        for (Component line : wand.status()) {
            sender.sendMessage(line);
        }
        if (name == null) {
            return;
        }
        UUID id = who(sender, name);
        if (id != null) {
            for (Component line : wand.status(id, name)) {
                sender.sendMessage(line);
            }
        }
    }

    /** The tab list for {@code /hcm wand ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("hcm.admin")) {
            return out;
        }
        if (args.length == 2) {
            match(out, args[1], VERBS);
        } else if (args.length == 3 && VERBS.contains(args[1].toLowerCase(Locale.ROOT))) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            match(out, args[2], names);
        } else if (args.length == 4 && args[1].equalsIgnoreCase("unlock")) {
            List<String> spells = new ArrayList<>(Spell.ids());
            spells.add("all");
            match(out, args[3], spells);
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
