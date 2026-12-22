package com.dierks.homecraft.food.farm;

import com.dierks.homecraft.pack.CropArt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 0.63.0: what a growing plant is in the world: never a block (the farmland under it stays farmland, and nothing of
 * vanilla's looks is changed), only display entities, made when its chunk loads and taken away when it unloads. None is
 * ever saved with the chunk ({@code setPersistent(false)}), and each carries {@code hcm:farm_plant} (its plant's place),
 * so one that turns up anyway (a crash between a save and a removal) is swept when its chunk loads.
 *
 * <ul>
 *   <li><b>The picture</b>, for a player whose pack loaded: an item display of {@code hcm:crop_<id>_<stage>}
 *   ({@link CropArt}, vanilla's crop model with the plant's picture), hidden from everyone else.</li>
 *   <li><b>The stand-in</b>, for everyone else (no pack yet, declined, Bedrock): a block display of a vanilla crop block
 *   ({@link Crop.Look}), and on the ripe plant its produce's base item floating in it (an apple in the ripe tomato), both
 *   hidden from a player who sees the picture.</li>
 *   <li><b>The hit box</b>: an interaction entity the plant's size, which takes the clicks (left: break it; right: pick
 *   it, or bone meal).</li>
 * </ul>
 *
 * <p>Each player is sent only the look they see ({@code showEntity} / {@code hideEntity}, as the ball pit's balls), set
 * when the display is made, when they join or change worlds, and when their pack's answer comes.
 */
final class PlantViews {

    /** The fruit's size and the hit box's width. */
    static final float FRUIT_SCALE = 0.42f;
    static final float HIT_WIDTH = 0.9f;
    /** The hit box's height per stage (corn's stretched by its height). */
    static final float[] HIT_HEIGHT = {0.3f, 0.5f, 0.75f, 0.9f};

    private final Plugin plugin;
    private final NamespacedKey key;

    PlantViews(Plugin plugin, NamespacedKey key) {
        this.plugin = plugin;
        this.key = key;
    }

    /** One plant's entities, while its chunk is loaded. */
    static final class View {
        final Plant.Pos pos;
        ItemDisplay model;
        BlockDisplay plain;
        ItemDisplay fruit;
        Interaction hit;
        /** 0.64.3: the plant's label for a look-at mod (Jade), unseen, inside the farmland's block. */
        ItemDisplay label;
        int stage = -1;
        /** Whether the label's item carries the pack's picture (HCM's models are in the pack). */
        boolean labelModel;

        View(Plant.Pos pos) {
            this.pos = pos;
        }

        /** Every entity it has now. */
        List<Entity> entities() {
            List<Entity> out = new ArrayList<>(5);
            for (Entity e : new Entity[]{model, plain, fruit, hit, label}) {
                if (e != null) {
                    out.add(e);
                }
            }
            return out;
        }

        /** Whether its entities are all still there (an admin's {@code /kill} takes them). */
        boolean whole() {
            return hit != null && hit.isValid() && plain != null && plain.isValid()
                    && (model == null || model.isValid()) && (fruit == null || fruit.isValid())
                    && (label == null || label.isValid());
        }
    }

    /** Whether {@code e} is one of the farm's entities, and whose place it says. */
    Plant.Pos tagOf(Entity e) {
        if (e == null || key == null) {
            return null;
        }
        try {
            return Plant.Pos.parse(e.getPersistentDataContainer().get(key, PersistentDataType.STRING));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    // ---- making and changing --------------------------------------------------------------------------------------

    /** The entities of {@code p} (as it is now) in {@code w}; {@code models}: HCM's pack is in CraftBridge's. */
    View spawn(World w, Plant p, boolean models) {
        View v = new View(p.pos());
        int stage = p.stage();
        Crop crop = p.crop();
        if (models) {
            v.model = w.spawn(new Location(w, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), ItemDisplay.class, e -> {
                mark(e, p.pos());
                e.setVisibleByDefault(false); // first: only players who draw HCM's pack are shown it
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                e.setItemStack(modelItem(crop, stage));
                e.setTransformation(modelTransform(crop, stage));
            });
        }
        v.plain = w.spawn(new Location(w, p.x(), p.y(), p.z()), BlockDisplay.class, e -> {
            mark(e, p.pos());
            e.setBlock(block(crop, stage));
            e.setTransformation(plainTransform(crop, stage));
        });
        v.hit = w.spawn(new Location(w, p.x() + 0.5, p.y(), p.z() + 0.5), Interaction.class, e -> {
            mark(e, p.pos());
            e.setInteractionWidth(HIT_WIDTH);
            e.setInteractionHeight(hitHeight(crop, stage));
            e.setResponsive(true);
            // No name on the hit box (0.65.1). 0.64.2 gave it the crop's name, and the game then floated that name
            // in the world, large, over whichever plant was looked at; Jade never read it (it skips interaction
            // entities) and has the label below instead.
        });
        v.labelModel = models;
        try {
            // Jade shows a block as the item of a display entity inside that block's cube ("datapack blocks"), and it
            // skips interaction entities, so the name on the hit box above never reaches it. The label sits in the
            // middle of the farmland's block, drawn at no size: looking at the soil a plant grows in shows the crop.
            v.label = w.spawn(new Location(w, p.x() + 0.5, p.y() - 0.5, p.z() + 0.5), ItemDisplay.class, e -> {
                mark(e, p.pos());
                e.setItemStack(labelItem(crop, stage, models));
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0f, 0f, 0f),
                        new Quaternionf()));
            });
        } catch (RuntimeException ex) {
            v.label = null; // a label is a nicety: the plant stands without it
        }
        v.stage = stage;
        fruit(w, v, crop, stage);
        return v;
    }

    /** {@code v} shows {@code p}'s stage now; true when a fruit was made (its players must be set). */
    boolean update(World w, View v, Plant p) {
        int stage = p.stage();
        if (stage == v.stage) {
            return false;
        }
        Crop crop = p.crop();
        if (v.model != null && v.model.isValid()) {
            v.model.setItemStack(modelItem(crop, stage));
            v.model.setTransformation(modelTransform(crop, stage));
        }
        if (v.plain != null && v.plain.isValid()) {
            v.plain.setBlock(block(crop, stage));
            v.plain.setTransformation(plainTransform(crop, stage));
        }
        if (v.hit != null && v.hit.isValid()) {
            v.hit.setInteractionHeight(hitHeight(crop, stage));
        }
        if (v.label != null && v.label.isValid()) {
            v.label.setItemStack(labelItem(crop, stage, v.labelModel));
        }
        v.stage = stage;
        return fruit(w, v, crop, stage);
    }

    /** The ripe plant's fruit made, or an unripe one's taken away; true when one was made. */
    private boolean fruit(World w, View v, Crop crop, int stage) {
        Material f = crop.look().fruitAt(stage);
        if (f == null) {
            if (v.fruit != null) {
                v.fruit.remove();
                v.fruit = null;
            }
            return false;
        }
        if (v.fruit != null && v.fruit.isValid()) {
            return false;
        }
        double up = 0.45 * crop.look().height(stage);
        v.fruit = w.spawn(new Location(w, v.pos.x() + 0.5, v.pos.y() + up, v.pos.z() + 0.5), ItemDisplay.class,
                e -> {
                    mark(e, v.pos);
                    e.setItemStack(new ItemStack(f));
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                            new Vector3f(FRUIT_SCALE, FRUIT_SCALE, FRUIT_SCALE), new Quaternionf()));
                });
        return true;
    }

    /** All of {@code v}'s entities taken away. */
    static void remove(View v) {
        for (Entity e : v.entities()) {
            try {
                e.remove();
            } catch (RuntimeException ignored) {
                // already gone
            }
        }
        v.model = null;
        v.plain = null;
        v.fruit = null;
        v.hit = null;
        v.label = null;
    }

    /** {@code p} sees {@code v} as the picture ({@code models}) or as the stand-in. */
    void show(Player p, View v, boolean models) {
        try {
            if (v.model != null) {
                if (models) {
                    p.showEntity(plugin, v.model);
                } else {
                    p.hideEntity(plugin, v.model);
                }
            }
            for (Entity e : new Entity[]{v.plain, v.fruit}) {
                if (e == null) {
                    continue;
                }
                if (models) {
                    p.hideEntity(plugin, e);
                } else {
                    p.showEntity(plugin, e);
                }
            }
        } catch (RuntimeException ignored) {
            // a player leaving: their view is set again when they come back
        }
    }

    private void mark(Entity e, Plant.Pos pos) {
        e.setPersistent(false);
        e.setSilent(true);
        e.getPersistentDataContainer().set(key, PersistentDataType.STRING, pos.toString());
    }

    // ---- the looks (pure but for the item and block they make) ------------------------------------------------------

    /** The picture's item: the crop's seeds drawn as {@code hcm:crop_<id>_<stage>}. */
    static ItemStack modelItem(Crop crop, int stage) {
        ItemStack it = new ItemStack(crop.seedsBase());
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(CropArt.modelId(crop.id(), stage)));
        return com.dierks.homecraft.food.Bases.inert(it); // only a picture: nothing of the item underneath
    }

    /** Jade's own mark on an item that stands for a server-made block ({@code $jade:stack} in its custom data). */
    static final String JADE_STACK = "$jade:stack";

    /**
     * 0.64.3, the label's item: the crop's produce, named for the plant ("Lettuce", "Lettuce (ripe)"), with Jade's mark
     * so Jade picks it over anything else in the block, and with the pack's picture when HCM's models are in the pack
     * (Jade draws it as the icon). It carries no food id: it is never anyone's item.
     */
    static ItemStack labelItem(Crop crop, int stage, boolean models) {
        ItemStack it;
        try {
            it = Bukkit.getItemFactory().createItemStack(crop.produceBase().getKey() + "[minecraft:custom_data={\""
                    + JADE_STACK + "\":{id:\"" + com.dierks.homecraft.pack.PackModels.MOD_NAMESPACE + ":" + crop.id()
                    + "\"}}]");
        } catch (RuntimeException | LinkageError e) {
            it = new ItemStack(crop.produceBase()); // without the mark Jade still takes an item with a model
        }
        org.bukkit.inventory.meta.ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.itemName(net.kyori.adventure.text.Component.text(labelName(crop, stage)));
            it.setItemMeta(meta);
        }
        if (models) {
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(com.dierks.homecraft.pack.FoodArt.modelId(crop.id())));
        }
        // last, after the meta: the label is a name and a picture, with nothing of the item underneath (its base is
        // the produce's, a music disc: no song's name under the crop's in a look-at mod's box)
        return com.dierks.homecraft.food.Bases.inert(it);
    }

    /** The label's words (pure): the crop, and "(ripe)" once it is. */
    static String labelName(Crop crop, int stage) {
        return crop.displayName() + (stage >= Crop.RIPE ? " (ripe)" : "");
    }

    /** The stand-in's block. */
    static BlockData block(Crop crop, int stage) {
        try {
            return Bukkit.createBlockData(crop.look().block(stage));
        } catch (IllegalArgumentException e) {
            return Material.SHORT_GRASS.createBlockData();
        }
    }

    /** How tall the picture is drawn (corn grows tall; a stand-in's shrinking never squashes the picture). */
    static float modelHeight(Crop crop, int stage) {
        return (float) Math.max(1.0, crop.look().height(stage));
    }

    /**
     * How far the picture is let down: farmland is a sixteenth short of a block, and the pack's plant model
     * ({@code pack.CropArt#PARENT}) starts at the bottom of its own block (vanilla's crop model, used until 0.65.1,
     * had this sixteenth built in).
     */
    static final float SINK = 1 / 16f;

    /** The picture: a block's size, standing on the farmland (its middle is the display's place). */
    static Transformation modelTransform(Crop crop, int stage) {
        float h = modelHeight(crop, stage);
        return new Transformation(new Vector3f(0, (h - 1) / 2f - SINK, 0), new Quaternionf(), new Vector3f(1, h, 1),
                new Quaternionf());
    }

    /** The stand-in: the block, narrowed about its middle and stretched up from the ground. */
    static Transformation plainTransform(Crop crop, int stage) {
        float wd = (float) crop.look().width(stage);
        float h = (float) crop.look().height(stage);
        return new Transformation(new Vector3f((1 - wd) / 2f, 0, (1 - wd) / 2f), new Quaternionf(),
                new Vector3f(wd, h, wd), new Quaternionf());
    }

    /** The hit box's height. */
    static float hitHeight(Crop crop, int stage) {
        return HIT_HEIGHT[Math.max(0, Math.min(Crop.RIPE, stage))] * modelHeight(crop, stage);
    }

    /** The uuids of {@code v}'s entities. */
    static List<UUID> ids(View v) {
        List<UUID> out = new ArrayList<>(4);
        for (Entity e : v.entities()) {
            out.add(e.getUniqueId());
        }
        return out;
    }
}
