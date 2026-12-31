package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.angel.AngelRules;
import com.dierks.homecraft.angel.SnowAngels;
import com.dierks.homecraft.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /hcm angel}: lie down in the snow before you and make a snow angel ({@link SnowAngels#USE}); and for admins
 * (hcm.admin) {@code clear [blocks]} (every angel this near, 8 unless said) and {@code status}.
 */
public final class AngelCommand {

    static final String USAGE = "Usage: /hcm angel | /hcm angel clear [blocks] | /hcm angel status";
    static final int NEAR = 8;
    static final int FAR = 200;

    private AngelCommand() {
    }

    /** What is wrong with the words of {@code /hcm angel ...} ({@code args[0]} is "angel"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null;
        }
        return switch (args[1].toLowerCase(Locale.ROOT)) {
            case "status" -> args.length == 2 ? null : USAGE;
            case "clear" -> args.length == 2 || args.length == 3 && args[2].matches("[0-9]{1,3}")
                    && Integer.parseInt(args[2]) <= FAR ? null : USAGE;
            default -> USAGE;
        };
    }

    /** {@code /hcm angel ...}: {@code args[0]} is "angel". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        if (args.length >= 2 && !sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
            return;
        }
        SnowAngels angels = plugin.angels();
        if (angels == null) {
            sender.sendMessage(Text.of("&cSnow angels aren't running."));
            return;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("status")) {
            angels.statusLines().forEach(l -> sender.sendMessage(Text.of(l)));
            return;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.of("&cOnly a player can lie down in the snow. " + USAGE));
            return;
        }
        if (args.length >= 2) {
            int near = args.length == 3 ? Integer.parseInt(args[2]) : NEAR;
            int n = angels.clear(p.getLocation(), near);
            p.sendMessage(Text.of("&aSwept away &f" + n + " &asnow angel(s) within " + near + " blocks."));
            return;
        }
        AngelRules.No no = angels.ask(p);
        if (no != null && !no.words().isEmpty()) {
            p.sendActionBar(Text.of("&b" + no.words()));
        }
    }

    /** The tab list for {@code /hcm angel ...}. */
    static List<String> complete(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 2 && sender.hasPermission("hcm.admin")) {
            for (String s : List.of("clear", "status")) {
                if (s.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
