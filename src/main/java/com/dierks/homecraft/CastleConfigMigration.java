package com.dierks.homecraft;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Config revision 30: outfits are shown in Rosebell Castle too ({@code dressup.show_in} gains {@code castle}).
 *
 * <p><b>Why a step.</b> The backfill adds keys, never entries to a list the file already has, so without this a princess
 * whose server had the Wardrobe before the castle would arrive there with no dress on.
 *
 * <p><b>Only where the list is still about the lobbies.</b> A list that has the Clubhouse gains the castle once; one the
 * owner emptied, or took the Clubhouse out of, says "nobody is dressed in a game", and stays as it is. A file without the
 * list (it never had the Wardrobe) gets this version's from the backfill. The list's comment is refreshed while it is
 * still the plugin's own words.
 */
final class CastleConfigMigration {

    /** The config revision this step brings: {@code HomeCraftManagement.CONFIG_REVISION} 30. */
    static final int REVISION = 30;
    static final String KEY = "dressup.show_in";
    static final String ADDED = "Config migration: dressup.show_in gains castle (outfits are shown in Rosebell Castle).";

    /** The list's comment as 0.66.0 to 0.68.0 shipped it. */
    static final List<String> SHIPPED = List.of(
            "The games an outfit is also SHOWN in (by packets only: a game's inventory is never touched).",
            "Only the Clubhouse and the Hub are sensible here; in every other game nobody is dressed.");

    private CastleConfigMigration() {
    }

    /** Revision 30 on {@code c} (defaults-free). A second run changes nothing. */
    static void apply(FileConfiguration c, List<String> log) {
        if (!c.isList(KEY)) {
            return;
        }
        List<String> list = new ArrayList<>(c.getStringList(KEY));
        if (has(list, "clubhouse") && !has(list, "castle")) {
            list.add("castle");
            List<String> comments = c.getComments(KEY);
            List<String> inline = c.getInlineComments(KEY);
            c.set(KEY, list);
            YamlConfiguration bundled = SHIPPED.equals(comments) ? ArcadeConfigMigration.bundled() : null;
            c.setComments(KEY, bundled == null ? comments : bundled.getComments(KEY));
            c.setInlineComments(KEY, inline);
            log.add(ADDED);
        }
    }

    private static boolean has(List<String> list, String game) {
        return list.stream().anyMatch(s -> s != null && s.trim().equalsIgnoreCase(game));
    }
}
