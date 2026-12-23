package com.dierks.homecraft.games.gen;

import com.dierks.homecraft.games.gen.api.Slots;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;

/**
 * Config revision 31: three Droppers, and no easy one. The Dropper has 8 levels in wide shafts now, the Deep Dropper and
 * the Endless Dropper are new, and nobody played the Easy one.
 *
 * <ul>
 *   <li>The Dropper's mix: one still exactly what a version shipped ({@link #OLD_MIXES}) becomes the new
 *       {@code MPHTSGPX}, with one INFO line. Any other is the owner's own and stays, with one WARN naming the command. A
 *       missing one is left to the backfill.</li>
 *   <li>The Easy Dropper's entry and its two rewards go: the course is retired ({@link Slots#RETIRED}), and a leftover
 *       would only be a switch that does nothing. (A leftover is ignored, not warned about.)</li>
 *   <li>The two new courses, switched on, and their rewards are the backfill's.</li>
 * </ul>
 * The Dropper's and Classic Dropper's areas move in the same revision ({@link GamesAreaMigration}); a mix set by command
 * lives in the database ({@link RetiredSlots}).
 *
 * <p>Pure on a {@link FileConfiguration}; runs before the database opens ({@code migrateConfig}).
 */
public final class DroppersMigration {

    /** The config revision this step is ({@code HomeCraftManagement.CONFIG_REVISION} is at least this). */
    public static final int REVISION = 31;

    /** What the versions before this one shipped as the Dropper's mix, newest first. */
    public static final List<String> OLD_MIXES = List.of(DropperMixMigration.NEW_MIX, DropperMixMigration.OLD_MIX);

    private DroppersMigration() {
    }

    /**
     * Revision 31's step on the on-disk file (defaults-free).
     *
     * @return whether {@code c} changed
     */
    public static boolean apply(FileConfiguration c, List<String> log) {
        boolean changed = mix(c, log);
        for (Slots.Def d : Slots.RETIRED) {
            for (String path : List.of(".slots.", ".rewards.clear_weekly.", ".rewards.clear_daily.")) {
                String key = GamesAreaMigration.FRESH + path + d.id();
                if (c.get(key, null) != null) {
                    c.set(key, null);
                    changed = true;
                }
            }
        }
        return changed;
    }

    private static boolean mix(FileConfiguration c, List<String> log) {
        Slots.Def d = Slots.FRESH_DROPPER;
        if (!(c.get(DropperMixMigration.ENTRY, null) instanceof ConfigurationSection s)) {
            return false; // missing (the backfill writes the shipped entry), or a bare switch
        }
        Object raw = s.get("mix", null);
        if (raw == null) {
            return false;
        }
        String mix = raw instanceof String t ? t.trim().toUpperCase(Locale.ROOT) : "";
        if (mix.equals(d.tierOrMix())) {
            return false;
        }
        if (OLD_MIXES.contains(mix)) {
            s.set("mix", d.tierOrMix());
            log.add("Config migration: the Dropper's shipped mix " + mix + " becomes " + d.tierOrMix() + ": 8 levels in"
                    + " wider shafts, with new kinds of drop. The Deep Dropper and the Endless Dropper are new, and the Easy"
                    + " Dropper is retired; everything earned on it stays.");
            return true;
        }
        log.add(LayoutGuard.WARN + "Config migration: kept your own " + DropperMixMigration.KEY + " " + raw + " for "
                + d.name() + ". The shipped mix is " + d.tierOrMix() + " now: /hcm games gen mix " + d.id() + " "
                + d.tierOrMix() + " sets it, from the next build.");
        return false;
    }
}
