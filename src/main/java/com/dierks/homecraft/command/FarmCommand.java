package com.dierks.homecraft.command;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.food.farm.Crop;
import com.dierks.homecraft.food.farm.CropItems;
import com.dierks.homecraft.food.farm.FarmService;
import com.dierks.homecraft.food.farm.FarmSettings;
import com.dierks.homecraft.food.farm.Plant;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /hcm farm} (0.63.0), the Kitchen's farm, for admins (hcm.admin):
 * <ul>
 *   <li>{@code give <player> <seed|produce> <id> [n]}: seeds or produce of a crop ({@code tomato}, ...);</li>
 *   <li>{@code status}: the settings, and how many plants of each crop at each stage, and how many are standing;</li>
 *   <li>{@code grow [radius]}: every plant within the radius (8 if not given) grows one stage, to try the farm out.
 *       Around whoever runs it; the console (or anyone) can say where instead: {@code grow <player> [radius]} or
 *       {@code grow <world> <x> <y> <z> [radius]} ({@link #growTarget}).</li>
 * </ul>
 * The permission and the words are checked before the farm is touched.
 */
public final class FarmCommand {

    static final List<String> VERBS = List.of("give", "status", "grow");
    static final List<String> KINDS = List.of("seed", "produce");
    static final String USAGE = "Usage: /hcm farm give <player> <seed|produce> <id> [n] | status | grow [radius]"
            + " | grow <player> [radius] | grow <world> <x> <y> <z> [radius]";
    static final String GROW_USAGE = "Usage: /hcm farm grow [radius], /hcm farm grow <player> [radius] or"
            + " /hcm farm grow <world> <x> <y> <z> [radius]";
    /** What the console is told when it doesn't say where. */
    static final String GROW_WHERE = "From the console say where: /hcm farm grow <player> [radius] or"
            + " /hcm farm grow <world> <x> <y> <z> [radius].";
    static final int MAX_GIVE = 64 * 9;
    static final double DEFAULT_RADIUS = 8;
    static final double MAX_RADIUS = 64;

    private FarmCommand() {
    }

    /** {@code /hcm farm ...}: {@code args[0]} is "farm". */
    public static void handle(HomeCraftManagement plugin, CommandSender sender, String[] args) {
        if (!sender.hasPermission("hcm.admin")) {
            sender.sendMessage(Text.of("&cYou don't have permission."));
            return;
        }
        String verb = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (!VERBS.contains(verb)) {
            sender.sendMessage(Text.of("&c" + USAGE));
            return;
        }
        String wrong = argsError(verb, args);
        if (wrong != null) {
            sender.sendMessage(Text.of("&c" + wrong));
            return;
        }
        if (verb.equals("give")) {
            give(sender, args);
            return;
        }
        FarmService farm = plugin.farm();
        if (farm == null) {
            sender.sendMessage(Text.of("&cThe farm is not running."));
            return;
        }
        if (verb.equals("status")) {
            for (String line : status(farm)) {
                sender.sendMessage(Text.of(line));
            }
            return;
        }
        GrowTarget target = growTarget(args);
        Location at;
        String where = "";
        if (target.here()) {
            at = locationOf(sender);
            if (at == null) {
                sender.sendMessage(Text.of("&c" + GROW_WHERE));
                return;
            }
        } else if (target.player() != null) {
            Player to = Bukkit.getPlayerExact(target.player());
            if (to == null) {
                sender.sendMessage(Text.of("&c" + target.player() + " isn't online. " + GROW_USAGE));
                return;
            }
            at = to.getLocation();
            where = " near " + to.getName();
        } else {
            World w = Bukkit.getWorld(target.world());
            if (w == null) {
                List<String> names = new ArrayList<>();
                for (World each : Bukkit.getWorlds()) {
                    names.add(each.getName());
                }
                sender.sendMessage(Text.of("&cNo world '" + target.world() + "'. Worlds: " + String.join(", ", names)
                        + "."));
                return;
            }
            at = new Location(w, target.x(), target.y(), target.z());
            where = " around " + fmt(target.x()) + " " + fmt(target.y()) + " " + fmt(target.z()) + " in " + w.getName();
        }
        int grown = 0;
        int ripe = 0;
        for (Plant plant : farm.near(at, target.radius())) {
            if (farm.grow(plant)) {
                grown++;
            } else {
                ripe++;
            }
        }
        sender.sendMessage(Text.of("&aGrew &f" + grown + "&a plant" + (grown == 1 ? "" : "s") + " one stage"
                + (ripe > 0 ? " &7(" + ripe + " already ripe)" : "") + "&a" + where + "."));
    }

    /**
     * Where a sender stands: a player, a command block, or whoever a command is run as. Null for the console, and that
     * is what Paper hands a plugin's command under {@code execute as <player> run ...} too (the plugin is given the
     * console, not the player it runs as): from the console the player or the place is named.
     */
    private static Location locationOf(CommandSender sender) {
        if (sender instanceof org.bukkit.command.ProxiedCommandSender proxied) {
            Location callee = locationOf(proxied.getCallee());
            return callee != null ? callee : locationOf(proxied.getCaller());
        }
        if (sender instanceof org.bukkit.entity.Entity e) {
            return e.getLocation();
        }
        if (sender instanceof org.bukkit.command.BlockCommandSender block) {
            return block.getBlock().getLocation().add(0.5, 0.5, 0.5);
        }
        return null;
    }

    /**
     * Where {@code grow} looks (pure): around whoever runs it ({@link #here}), around a player, or around a spot in a
     * world.
     *
     * @param player the player to look around, or null
     * @param world  the world of the spot, or null
     * @param radius how far, in blocks
     */
    record GrowTarget(String player, String world, double x, double y, double z, double radius) {

        /** Around whoever runs the command. */
        boolean here() {
            return player == null && world == null;
        }
    }

    /**
     * The words after {@code grow} (pure), by how many there are: none, here; one, a radius if it is a number and a
     * player's name if not; two, a player and a radius; four or five, a world, x, y, z and maybe a radius. A player
     * whose name is all digits is named with the two-word form.
     *
     * @return the target, or a String saying what is wrong
     */
    private static Object parseGrow(String[] args) {
        int n = args.length - 2;
        if (n <= 0) {
            return new GrowTarget(null, null, 0, 0, 0, DEFAULT_RADIUS);
        }
        if (n == 1) {
            Double r = number(args[2]);
            if (r == null) {
                return new GrowTarget(args[2], null, 0, 0, 0, DEFAULT_RADIUS);
            }
            Object radius = radius(args[2]);
            return radius instanceof Double d ? new GrowTarget(null, null, 0, 0, 0, d) : radius;
        }
        if (n == 2) {
            Object radius = radius(args[3]);
            return radius instanceof Double d ? new GrowTarget(args[2], null, 0, 0, 0, d) : radius;
        }
        if (n == 4 || n == 5) {
            double[] at = new double[3];
            for (int i = 0; i < 3; i++) {
                Double v = number(args[3 + i]);
                if (v == null) {
                    return "A place is a world and three numbers (x y z), not '" + args[3 + i] + "'.";
                }
                at[i] = v;
            }
            Object radius = n == 5 ? radius(args[6]) : (Object) DEFAULT_RADIUS;
            return radius instanceof Double d ? new GrowTarget(null, args[2], at[0], at[1], at[2], d) : radius;
        }
        return GROW_USAGE;
    }

    /** The target of valid {@code grow} words ({@link #argsError} said nothing); here, at the usual radius, otherwise. */
    static GrowTarget growTarget(String[] args) {
        return parseGrow(args) instanceof GrowTarget t ? t : new GrowTarget(null, null, 0, 0, 0, DEFAULT_RADIUS);
    }

    /** A radius word as a Double, or a String saying what is wrong with it. */
    private static Object radius(String word) {
        Double r = number(word);
        if (r == null) {
            return "The radius is a number of blocks, not '" + word + "'.";
        }
        if (!(r > 0 && r <= MAX_RADIUS)) {
            return "The radius is 1 to " + (int) MAX_RADIUS + " blocks.";
        }
        return r;
    }

    private static Double number(String word) {
        try {
            double v = Double.parseDouble(word);
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    /** What is wrong with the words of {@code verb}, or null (pure). */
    static String argsError(String verb, String[] args) {
        switch (verb) {
            case "give" -> {
                if (args.length < 5 || args.length > 6) {
                    return "Usage: /hcm farm give <player> <seed|produce> <id> [n]";
                }
                if (!KINDS.contains(kind(args[3]))) {
                    return "Give a seed or produce, not '" + args[3] + "'.";
                }
                if (Crop.byProduce(args[4].toLowerCase(Locale.ROOT)) == null) {
                    return "No crop '" + args[4] + "'. Crops: " + String.join(", ", Crop.ids()) + ".";
                }
                if (args.length == 6) {
                    int n = parseInt(args[5]);
                    if (n < 1 || n > MAX_GIVE) {
                        return "Give 1 to " + MAX_GIVE + ", not '" + args[5] + "'.";
                    }
                }
                return null;
            }
            case "grow" -> {
                return parseGrow(args) instanceof String wrong ? wrong : null;
            }
            case "status" -> {
                return args.length > 2 ? "Usage: /hcm farm status" : null;
            }
            default -> {
                return USAGE;
            }
        }
    }

    /** "seeds" and "seed" are both a seed; "produce" (or "crop") the produce. */
    static String kind(String word) {
        String w = word == null ? "" : word.toLowerCase(Locale.ROOT);
        return switch (w) {
            case "seed", "seeds" -> "seed";
            case "produce", "crop", "food" -> "produce";
            default -> w;
        };
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void give(CommandSender sender, String[] args) {
        Player to = Bukkit.getPlayerExact(args[2]);
        if (to == null) {
            sender.sendMessage(Text.of("&c" + args[2] + " isn't online."));
            return;
        }
        Crop crop = Crop.byProduce(args[4].toLowerCase(Locale.ROOT));
        int n = args.length == 6 ? parseInt(args[5]) : 1;
        boolean seeds = kind(args[3]).equals("seed");
        int left = n;
        while (left > 0) {
            int now = Math.min(64, left);
            ItemStack it = seeds ? CropItems.seeds(crop, now) : CropItems.produce(crop, now);
            for (ItemStack over : to.getInventory().addItem(it).values()) {
                to.getWorld().dropItemNaturally(to.getLocation(), over);
            }
            left -= now;
        }
        String what = n + " " + (seeds ? crop.seedsName() : crop.displayName());
        sender.sendMessage(Text.of("&aGave &f" + to.getName() + " " + what + "&a."));
    }

    /** The status lines. */
    static List<String> status(FarmService farm) {
        List<String> out = new ArrayList<>();
        FarmSettings s = farm.settings();
        out.add("&6Farm &7- " + (s.enabled() ? "&aon" : "&coff") + "&7, ripe in about &f" + fmt(s.growMinutes())
                + " min&7, worlds: &f" + (s.worlds().isEmpty() ? "the economy's" : String.join(", ", s.worlds())));
        out.add("&7Seeds from grass &f" + pct(s.grassChance()) + "&7, tall grass &f" + pct(s.tallGrassChance())
                + "&7, village chests &f" + pct(s.villageChestChance()) + "&7; rice needs water: &f"
                + (s.riceNeedsWater() ? "yes" : "no") + "&7; picking: &f" + (s.rightClickHarvest() ? "on" : "off"));
        Map<Crop, int[]> census = farm.census();
        int total = 0;
        for (Map.Entry<Crop, int[]> e : census.entrySet()) {
            int[] st = e.getValue();
            int n = 0;
            for (int v : st) {
                n += v;
            }
            total += n;
            if (n > 0) {
                out.add("&7  " + e.getKey().displayName() + ": &f" + n + " &7(sprout " + st[0] + ", leafy " + st[1]
                        + ", flowering " + st[2] + ", ripe " + st[3] + ")");
            }
        }
        int[] standing = farm.standing();
        out.add("&7Plants: &f" + total + "&7, " + standing[0] + " in loaded chunks (" + standing[1] + " entities)"
                + (farm.worlds().isEmpty() ? "" : ", in " + String.join(", ", farm.worlds())));
        return out;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static String pct(double v) {
        return fmt(v * 100) + "%";
    }

    /** Tab completion after {@code /hcm farm}. */
    public static List<String> complete(CommandSender sender, String[] args) {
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
        } else if (args.length == 3 && args[1].equalsIgnoreCase("grow")) {
            List<String> words = new ArrayList<>(List.of("4", "8", "16"));
            for (Player p : Bukkit.getOnlinePlayers()) {
                words.add(p.getName());
            }
            for (World w : Bukkit.getWorlds()) {
                words.add(w.getName());
            }
            match(out, args[2], words);
        } else if (args.length == 4 && args[1].equalsIgnoreCase("grow") && Bukkit.getWorld(args[2]) == null) {
            match(out, args[3], List.of("4", "8", "16")); // after a player's name: the radius
        } else if (args.length == 4 && args[1].equalsIgnoreCase("give")) {
            match(out, args[3], KINDS);
        } else if (args.length == 5 && args[1].equalsIgnoreCase("give")) {
            match(out, args[4], Crop.ids());
        } else if (args.length == 6 && args[1].equalsIgnoreCase("give")) {
            match(out, args[5], List.of("1", "16", "64"));
        }
        return out;
    }

    private static void match(List<String> out, String prefix, List<String> words) {
        String p = prefix.toLowerCase(Locale.ROOT);
        for (String w : words) {
            if (w.toLowerCase(Locale.ROOT).startsWith(p)) {
                out.add(w);
            }
        }
    }
}
