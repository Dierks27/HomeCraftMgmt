package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.unicorn.UnicornService;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

/**
 * {@code /hcm unicorn}: call your unicorn (the same as its flute; {@link UnicornService#USE}); and for admins (hcm.admin)
 * {@code give <player>}, {@code take <player>}, {@code hungry <player>} and {@code ouch <player>} (it needs its doctor now),
 * {@code dismiss [player|all]} and {@code status}. The words are checked
 * before the plugin is touched ({@link #argsError}).
 */
public final class UnicornCommand {

    static final String USAGE = "Usage: /hcm unicorn | /hcm unicorn give|take|hungry|ouch <player> | /hcm unicorn dismiss"
            + " [player|all] | /hcm unicorn status";

    private UnicornCommand() {
    }

    /** What is wrong with the words of {@code /hcm unicorn ...} ({@code args[0]} is "unicorn"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null; // a call
        }
        return switch (args[1].toLowerCase(Locale.ROOT)) {
            case "give", "take", "hungry", "ouch" -> args.length == 3 ? null : USAGE;
            case "dismiss" -> args.length <= 3 ? null : USAGE;
            case "status" -> args.length == 2 ? null : USAGE;
            default -> USAGE;
        };
    }

    /** Whether these words are an admin's (everything but the bare call and a player's own {@code dismiss}). */
    static boolean adminWords(String[] args) {
        return args.length >= 2 && !(args.length == 2 && args[1].equalsIgnoreCase("dismiss"));
    }

    /** {@code /hcm unicorn ...}: {@code args[0]} is "unicorn". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        if (adminWords(args) && !sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        UnicornService unicorns = plugin.unicorns();
        if (unicorns == null) {
            sender.sendMessage(Text.of("&cUnicorns aren't running."));
            return;
        }
        if (args.length < 2 || !adminWords(args)) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Text.of("&cOnly a player has a unicorn to call. " + USAGE));
                return;
            }
            if (!sender.hasPermission(UnicornService.USE)) {
                sender.sendMessage(Text.of("&cYou don't have permission."));
                return;
            }
            if (args.length < 2) {
                unicorns.call(player);
            } else if (unicorns.dismiss(player.getUniqueId())) {
                player.sendMessage(Text.of("&dYour unicorn trots off. &7Call it again any time."));
            } else {
                player.sendMessage(Text.of("&7Your unicorn isn't out."));
            }
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "status" -> {
                for (String line : unicorns.statusLines()) {
                    sender.sendMessage(Text.of(line));
                }
            }
            case "dismiss" -> {
                if (args[2].equalsIgnoreCase("all")) {
                    sender.sendMessage(Text.of("&aSent away &f" + unicorns.dismissAll("an admin") + " &aunicorn(s)."));
                    return;
                }
                OfflinePlayer target = WardrobeCommand.who(args[2]);
                if (target == null) {
                    sender.sendMessage(Text.of("&cNobody called " + args[2] + " has been here."));
                } else if (unicorns.dismiss(target.getUniqueId())) {
                    sender.sendMessage(Text.of("&aSent &f" + target.getName() + "&a's unicorn away."));
                } else {
                    sender.sendMessage(Text.of("&7" + target.getName() + "'s unicorn isn't out."));
                }
            }
            case "hungry", "ouch" -> {
                Player target = Bukkit.getPlayerExact(args[2]);
                sender.sendMessage(Text.of(target != null && unicorns.needs(target, args[1].equalsIgnoreCase("hungry"))
                        ? "&aDone. &7Anything a horse eats, or a potion that heals, makes it well."
                        : "&7" + args[2] + " has no unicorn out, or it needs something already."));
            }
            default -> {
                boolean give = args[1].equalsIgnoreCase("give");
                OfflinePlayer target = WardrobeCommand.who(args[2]);
                if (target == null) {
                    sender.sendMessage(Text.of("&cNobody called " + args[2] + " has been here."));
                    return;
                }
                try {
                    boolean changed = give ? unicorns.give(target.getUniqueId()) : unicorns.take(target.getUniqueId());
                    sender.sendMessage(Text.of(changed ? (give ? "&aGave &f" + target.getName() + " &aa unicorn."
                            : "&aTook &f" + target.getName() + "&a's unicorn back.") : "&7Nothing changed: "
                            + target.getName() + (give ? " has a unicorn already." : " has no unicorn.")));
                    if (give && unicorns.fluteWaits(target.getUniqueId())) {
                        sender.sendMessage(Text.of("&7They are in a game now: the Unicorn Flute is in their things when"
                                + " they come home."));
                    }
                } catch (SQLException | RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Unicorn: the give/take for " + args[2] + " couldn't be"
                            + " written", e);
                    sender.sendMessage(Text.of("&cThat couldn't be saved (see the console)."));
                }
            }
        }
    }

    /** The tab list for {@code /hcm unicorn ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        boolean admin = sender.hasPermission("hcm.admin");
        if (args.length == 2) {
            for (String s : admin ? List.of("give", "take", "hungry", "ouch", "dismiss", "status") : List.of("dismiss")) {
                if (s.startsWith(typed)) {
                    out.add(s);
                }
            }
        } else if (admin && args.length == 3 && !args[1].equalsIgnoreCase("status")) {
            if (args[1].equalsIgnoreCase("dismiss") && "all".startsWith(typed)) {
                out.add("all");
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(typed)) {
                    out.add(p.getName());
                }
            }
        }
        return out;
    }
}
