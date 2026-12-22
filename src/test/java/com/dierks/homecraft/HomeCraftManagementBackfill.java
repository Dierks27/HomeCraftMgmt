package com.dierks.homecraft;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/**
 * The plugin's config backfill ({@link HomeCraftManagement#backfillConfig(FileConfiguration, FileConfiguration)}, which
 * is package-private) for tests in other packages: the leaves the bundled file ships that {@code current} lacks are
 * added with their comments; what was added comes back.
 */
public final class HomeCraftManagementBackfill {

    private HomeCraftManagementBackfill() {
    }

    public static List<String> backfill(FileConfiguration current, FileConfiguration bundled) {
        return HomeCraftManagement.backfillConfig(current, bundled);
    }
}
