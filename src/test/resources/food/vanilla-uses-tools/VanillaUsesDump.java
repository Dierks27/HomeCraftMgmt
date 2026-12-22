/*
 * VanillaUsesDump: a one-off Paper plugin that writes down what the running server does with every item, for
 * make_list.py (beside this file) to turn into food/vanilla-uses-<version>.tsv. Not part of HomeCraftManagement and
 * never shipped; it sits in the test resources so the list can be made again when the server moves to a new Minecraft.
 *
 * It reads the server's own tables (fuel, compost, brewing, default components, item classes), so it is compiled
 * against the server jar, not the API. With S the folder of a Paper server that has started once:
 *
 *   CP="$S/versions/<version>/paper-<version>.jar:$(find $S/libraries -name '*.jar' | tr '\n' ':')"
 *   mkdir -p out/dump && javac -nowarn -d out -cp "$CP" VanillaUsesDump.java
 *   printf "name: VanillaUsesDump\nversion: '1'\nmain: dump.VanillaUsesDump\napi-version: '<version>'\n" > out/plugin.yml
 *   (cd out && jar cf ../VanillaUsesDump.jar .)
 *
 * Put the jar in a plugins folder of its own (no other plugin, so only vanilla's recipes are listed), start the server
 * (java -jar paper.jar nogui --plugins <that folder>), wait for "DUMP DONE" in the log and stop it. The four files are
 * in <that folder>/VanillaUsesDump/.
 */
package dump;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.*;

public final class VanillaUsesDump extends JavaPlugin {
    @Override
    public void onEnable() {
        Bukkit.getScheduler().runTask(this, this::run);
    }

    private static boolean declares(Class<?> c, String name) {
        for (Class<?> k = c; k != null && k != Item.class; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getName().equals(name)) return true;
            }
        }
        return false;
    }

    private void run() {
        try {
            MinecraftServer server = MinecraftServer.getServer();
            var brewing = server.potionBrewing();
            var fuel = server.fuelValues();
            getDataFolder().mkdirs();
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(getDataFolder().toPath().resolve("items.tsv")))) {
                w.println("id\tclass\tblock\tstack\tfuel\tcompost\tbrewIngredient\tbrewContainerIngredient\tbrewPotionIngredient\toverrides\tcomponents");
                for (Item item : BuiltInRegistries.ITEM) {
                    ItemStack s = new ItemStack(item);
                    String id = BuiltInRegistries.ITEM.getKey(item).toString();
                    List<String> comps = new ArrayList<>();
                    DataComponentMap map = item.components();
                    for (TypedDataComponent<?> c : map) {
                        comps.add(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.type()).getPath());
                    }
                    Collections.sort(comps);
                    List<String> over = new ArrayList<>();
                    for (String n : List.of("use", "useOn", "interactLivingEntity", "finishUsingItem", "getName", "inventoryTick", "releaseUsing", "overrideOtherStackedOnMe", "overrideStackedOnOther", "onUseTick", "hurtEnemy", "mineBlock")) {
                        if (declares(item.getClass(), n)) over.add(n);
                    }
                    w.println(id + "\t" + item.getClass().getSimpleName() + "\t" + (item instanceof BlockItem) + "\t"
                            + s.getMaxStackSize() + "\t" + fuel.burnDuration(s) + "\t"
                            + ComposterBlock.COMPOSTABLES.getOrDefault(item, 0f) + "\t" + brewing.isIngredient(s) + "\t"
                            + brewing.isContainerIngredient(s) + "\t" + brewing.isPotionIngredient(s) + "\t"
                            + String.join(",", over) + "\t" + String.join(",", comps));
                }
            }
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(getDataFolder().toPath().resolve("repair.tsv")))) {
                for (Item item : BuiltInRegistries.ITEM) {
                    var rep = item.components().get(DataComponents.REPAIRABLE);
                    if (rep != null) {
                        List<String> with = new ArrayList<>();
                        rep.items().forEach(h -> with.add(BuiltInRegistries.ITEM.getKey(h.value()).toString()));
                        w.println(BuiltInRegistries.ITEM.getKey(item) + "\t" + String.join(",", with));
                    }
                }
            }
            // brewing containers + what a brewing stand's bottle slots take
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(getDataFolder().toPath().resolve("brewing.txt")))) {
                for (var f : brewing.getClass().getDeclaredFields()) {
                    f.setAccessible(true);
                    Object v = f.get(brewing);
                    w.println(f.getName() + " = " + v);
                }
                var be = new net.minecraft.world.level.block.entity.BrewingStandBlockEntity(net.minecraft.core.BlockPos.ZERO,
                        net.minecraft.world.level.block.Blocks.BREWING_STAND.defaultBlockState());
                be.setLevel(server.overworld());
                for (Item item : BuiltInRegistries.ITEM) {
                    ItemStack s = new ItemStack(item);
                    for (int slot = 0; slot < 5; slot++) {
                        boolean ok;
                        try { ok = be.canPlaceItem(slot, s); } catch (Throwable t) { ok = false; w.println("ERR " + t); }
                        if (ok) w.println("slot " + slot + " takes " + BuiltInRegistries.ITEM.getKey(item));
                    }
                }
            }
            // every registered recipe's inputs through the Bukkit API
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(getDataFolder().toPath().resolve("recipes.tsv")))) {
                for (Iterator<Recipe> it = Bukkit.recipeIterator(); it.hasNext(); ) {
                    Recipe r = it.next();
                    String key = r instanceof org.bukkit.Keyed k ? k.getKey().toString() : "?";
                    List<RecipeChoice> choices = new ArrayList<>();
                    if (r instanceof org.bukkit.inventory.ShapedRecipe s) choices.addAll(s.getChoiceMap().values());
                    else if (r instanceof org.bukkit.inventory.ShapelessRecipe s) choices.addAll(s.getChoiceList());
                    else if (r instanceof org.bukkit.inventory.CookingRecipe<?> c) choices.add(c.getInputChoice());
                    else if (r instanceof org.bukkit.inventory.StonecuttingRecipe c) choices.add(c.getInputChoice());
                    else if (r instanceof org.bukkit.inventory.SmithingRecipe c) {
                        choices.add(c.getBase()); choices.add(c.getAddition());
                        if (c instanceof org.bukkit.inventory.SmithingTransformRecipe t) choices.add(t.getTemplate());
                        if (c instanceof org.bukkit.inventory.SmithingTrimRecipe t) choices.add(t.getTemplate());
                    } else if (r instanceof org.bukkit.inventory.TransmuteRecipe t) { choices.add(t.getInput()); choices.add(t.getMaterial()); }
                    Set<String> mats = new TreeSet<>();
                    for (RecipeChoice c : choices) {
                        if (c instanceof RecipeChoice.MaterialChoice m) m.getChoices().forEach(x -> mats.add(x.getKey().toString()));
                        else if (c instanceof RecipeChoice.ExactChoice e) e.getChoices().forEach(x -> mats.add(x.getType().getKey() + "*"));
                        else if (c != null) mats.add("?" + c.getClass().getSimpleName());
                    }
                    w.println(key + "\t" + r.getClass().getSimpleName() + "\t" + String.join(",", mats));
                }
            }
            getLogger().info("DUMP DONE");
        } catch (Throwable t) {
            getLogger().log(java.util.logging.Level.SEVERE, "DUMP FAILED", t);
        }
    }
}
