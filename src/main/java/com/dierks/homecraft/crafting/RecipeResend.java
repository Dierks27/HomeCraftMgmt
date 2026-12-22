package com.dierks.homecraft.crafting;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.function.Function;
import java.util.logging.Level;

/**
 * After a {@code /hcm reload} that did change HCM's recipes, with players online: what goes to the players, once.
 *
 * <ol>
 *   <li>{@code Bukkit.updateRecipes()}, once. Paper 26.2 and 26.3 already send the recipes on every change, so this is
 *       one send too many there; it stays as the one call that keeps a player's recipe book right on a build that does
 *       not.</li>
 *   <li>CraftBridge's JEI recipe sync is asked to send its own copy again ({@code RecipeSyncFeature.resyncNow()},
 *       reached by name: CraftBridge is never a compile dependency). JEI on Fabric throws away the server's recipes
 *       whenever a recipe update arrives that CraftBridge's payload did not come before, and the sends above are such
 *       updates; after one the owner's JEI said "This Paper server does not provide recipes to JEI". CraftBridge 0.20.1
 *       only sends again by itself when the number of recipes changes, which a changed recipe does not do. Asked last,
 *       so its payload and the recipes after it are the last thing a client gets.</li>
 * </ol>
 * A reload that changes no recipe never comes here: nothing is sent at all.
 */
public final class RecipeResend {

    /** CraftBridge's plugin name and its JEI recipe sync's class. */
    static final String CRAFTBRIDGE = "CraftBridge";
    static final String SYNC = "com.dierks.craftbridge.jei.RecipeSyncFeature";

    private RecipeResend() {
    }

    /** The two steps above. */
    public static void afterChange(Plugin plugin) {
        try {
            Bukkit.updateRecipes();
        } catch (RuntimeException | LinkageError e) {
            // a server without the call sends the recipes on each change anyway
        }
        Plugin cb = Bukkit.getPluginManager().getPlugin(CRAFTBRIDGE);
        if (cb == null || !cb.isEnabled()) {
            return;
        }
        try {
            Integer told = resync(cb.getClass().getClassLoader(), type -> feature(cb, type));
            if (told != null) {
                plugin.getLogger().info("Recipes changed: CraftBridge sent its JEI recipes again to " + told
                        + " client(s).");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.FINE, "Recipes changed: CraftBridge's JEI recipe sync could not be asked", e);
        }
    }

    private static Object feature(Plugin cb, Class<?> type) {
        try {
            return cb.getClass().getMethod("feature", Class.class).invoke(cb, type);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Ask the recipe sync to send again (pure but for the feature): how many clients it told, or {@code null} when
     * there is nothing to ask (no such class in this CraftBridge, or the feature is off).
     *
     * @param craftBridge CraftBridge's class loader
     * @param features    CraftBridge's feature of a class ({@code CraftBridgePlugin#feature}), or null
     */
    static Integer resync(ClassLoader craftBridge, Function<Class<?>, Object> features)
            throws ReflectiveOperationException {
        Class<?> type;
        try {
            type = Class.forName(SYNC, true, craftBridge);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
        Object feature = features.apply(type);
        if (feature == null) {
            return null;
        }
        Object told = type.getMethod("resyncNow").invoke(feature);
        return told instanceof Integer n ? n : Integer.valueOf(0);
    }
}
