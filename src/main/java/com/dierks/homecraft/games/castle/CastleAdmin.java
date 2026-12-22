package com.dierks.homecraft.games.castle;

import com.dierks.homecraft.games.GameAdmin;
import com.dierks.homecraft.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code /hcm games castle status|rebuild|claim [confirm]|tp}: what the castle is doing, check it against its plan now,
 * claim its box, and go and look (the playroom's {@code /hcm games lava}, for the castle).
 *
 * <ul>
 *   <li>{@code status}: the plan, who is in, the builds and why it is closed.</li>
 *   <li>{@code rebuild}: check it against its plan and put back anything that differs, once it is empty; a closed castle
 *       opens again this way.</li>
 *   <li>{@code claim}: whether the box is claimed. {@code claim confirm} claims it even with blocks in it (the next build
 *       clears them) and opens it again.</li>
 *   <li>{@code tp}: onto the plaza to look round, as an admin (not a visit, nothing taken); only once it is built.</li>
 * </ul>
 * The framework checks {@code hcm.games.admin} and runs this inside the game's guard.
 */
final class CastleAdmin implements GameAdmin {

    /** The word after {@code /hcm games}. */
    static final String NAME = "castle";
    /** Its subcommands, in help order. */
    static final List<String> SUBS = List.of("status", "rebuild", "claim", "tp");
    static final List<String> HELP = List.of("&e/hcm games castle status|rebuild|claim [confirm]|tp &7- Rosebell Castle:"
            + " what it is doing, check it against its plan, claim its box, go and look");
    /** Refused while it isn't built and checked: there may be nothing to stand on. */
    static final String TP_NOT_BUILT = "&cThe castle isn't built and checked yet. See /hcm games castle status (and"
            + " /hcm games castle rebuild).";

    private final Castle game;

    CastleAdmin(Castle game) {
        this.game = game;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void handle(CommandSender sender, String[] args) {
        String sub = args == null || args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("tp")) {
            tp(sender);
            return;
        }
        for (String line : lines(game.service(), sub, args, closedWhy())) {
            sender.sendMessage(Text.of(line));
        }
    }

    /** Why the game isn't running, for status: the framework's reason. */
    private String closedWhy() {
        try {
            String why = game.games().closedReason(game);
            return why == null || why.isBlank() ? "it is switched off (games.castle.enabled)" : why;
        } catch (RuntimeException e) {
            return "it is switched off";
        }
    }

    /**
     * What a subcommand answers ({@code &}-coded lines), with no server needed.
     *
     * @param s         the running castle, or {@code null} while the game is off
     * @param closedWhy why it isn't running
     */
    static List<String> lines(CastleService s, String sub, String[] args, String closedWhy) {
        List<String> out = new ArrayList<>();
        switch (sub) {
            case "status" -> {
                out.add("&d" + CastleText.NAME);
                if (s == null) {
                    out.add("&7Not running: " + closedWhy);
                } else {
                    for (String line : s.statusLines()) {
                        out.add("&7" + line);
                    }
                }
            }
            case "rebuild" -> out.add(s == null ? notRunning(closedWhy) : s.requestRebuild());
            case "claim" -> {
                if (s == null) {
                    out.add(notRunning(closedWhy));
                } else {
                    out.addAll(s.claim(args != null && args.length > 1 && args[1].equalsIgnoreCase("confirm")));
                }
            }
            default -> out.addAll(HELP);
        }
        return out;
    }

    private static String notRunning(String why) {
        return "&cRosebell Castle isn't running: " + why + ".";
    }

    /** Why an admin can't be put in the castle now, or {@code null} when they can. */
    static String tpRefusal(CastleService s, boolean worldLoaded, String closedWhy) {
        if (s == null) {
            return notRunning(closedWhy);
        }
        return s.site() == null || !worldLoaded || !s.verified() ? TP_NOT_BUILT : null;
    }

    /** Onto the plaza, as an admin: a plain teleport, refused while in a game or while the castle isn't checked. */
    private void tp(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(Text.of("&cOnly a player can go there."));
            return;
        }
        if (game.games().sessions().session(p) != null) {
            p.sendMessage(Text.of("&cLeave your game first (/hcm leave)."));
            return;
        }
        CastleService s = game.service();
        World w = s == null || s.world().isEmpty() ? null : Bukkit.getWorld(s.world());
        String why = tpRefusal(s, w != null, closedWhy());
        if (why != null) {
            p.sendMessage(Text.of(why));
            return;
        }
        CastleSite.Spot at = s.site().arrival(0);
        p.teleport(new Location(w, at.x(), at.y(), at.z(), at.yaw(), at.pitch()));
        p.sendMessage(Text.of("&aYou're at Rosebell Castle &7(looking round as an admin, not visiting)."));
    }

    @Override
    public List<String> tab(CommandSender sender, String[] args) {
        List<String> out = new ArrayList<>();
        String last = args == null || args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args == null || args.length <= 1) {
            for (String s : SUBS) {
                if (s.startsWith(last)) {
                    out.add(s);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("claim") && "confirm".startsWith(last)) {
            out.add("confirm");
        }
        return out;
    }

    @Override
    public List<String> help() {
        return HELP;
    }
}
