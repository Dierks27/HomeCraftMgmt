package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.games.castle.Castle;
import com.dierks.homecraft.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /hcm castle rules [chapter]}: how the games of Rosebell Castle are played, as a book to read aloud: the one that lies
 * open in the castle itself. For everybody, anywhere, in a game too: it is only shown, and nothing is given. (What an admin
 * does with the castle is {@code /hcm games castle}.)
 */
public final class CastleCommand {

    static final String HELP = "&e/hcm castle rules &7- how to play in Rosebell Castle: a book to read aloud";

    private CastleCommand() {
    }

    static String usage() {
        return "Usage: /hcm castle rules [" + String.join("|", Castle.chapters()) + "]";
    }

    /** What is wrong with the words of {@code /hcm castle ...} ({@code args[0]} is "castle"), or {@code null}. */
    static String argsError(String[] args) {
        if (args.length < 2) {
            return null; // the same book
        }
        boolean chapter = args.length < 3 || Castle.chapters().contains(args[2].toLowerCase(Locale.ROOT));
        return args.length <= 3 && args[1].equalsIgnoreCase("rules") && chapter ? null : usage();
    }

    /** {@code /hcm castle ...}: {@code args[0]} is "castle". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        String problem = argsError(args);
        if (problem != null) {
            sender.sendMessage(Text.of("&c" + problem));
        } else if (!(sender instanceof Player player)) {
            sender.sendMessage(Text.of("&cThe book opens on a player's screen."));
        } else {
            Castle.rules(plugin, player, args.length < 3 ? null : args[2]);
        }
    }

    /** Tab: {@code rules}, and then its chapters. */
    static List<String> complete(String[] args) {
        List<String> words = args.length == 2 ? List.of("rules") : args.length == 3 && args[1].equalsIgnoreCase("rules")
                ? Castle.chapters() : List.of();
        List<String> out = new ArrayList<>(words);
        out.removeIf(w -> !w.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT)));
        return out;
    }
}
