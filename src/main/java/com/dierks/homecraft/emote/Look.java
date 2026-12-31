package com.dierks.homecraft.emote;

import com.dierks.homecraft.angel.SkinTints;
import com.dierks.homecraft.angel.SkinTints.Clothes;
import com.dierks.homecraft.angel.SkinTints.Outer;
import com.dierks.homecraft.angel.SkinTints.Skin;
import com.dierks.homecraft.dressup.Worn;
import com.dierks.homecraft.emote.Pose.Part;
import com.dierks.homecraft.pack.AngelArt.Limb;
import com.dierks.homecraft.pack.DressArt;
import com.dierks.homecraft.pack.EmoteArt;
import com.dierks.homecraft.pack.PackModels;
import com.dierks.homecraft.people.Person;
import com.destroystokyo.paper.ClientOption;
import com.destroystokyo.paper.SkinParts;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a figure of somebody is made of: an item for every part of the body, in their own colours and clothes.
 *
 * @param slim  three-pixel arms
 * @param parts each part's item
 * @param skirt a dress's wide skirt ({@code skirt_blue}), or null
 * @param wings wings or a cape, or null
 * @param crown what is on the head, or null; {@code helmet}: it is a head itself and sits round theirs
 */
record Look(boolean slim, Map<Part, ItemStack> parts, String skirt, String wings, ItemStack crown, boolean helmet) {

    /** A player, in their own skin. {@code pieces} are the Wardrobe's on chest, legs and feet ({@link Worn#ids}). */
    static Look of(Player p, Skin skin, Worn worn, String[] pieces) {
        Outer o = outer(p);
        Clothes none = Clothes.NONE; // the clothes go round the body as pictures of their own
        List<String> words = new ArrayList<>();
        for (String s : pieces) {
            words.add(s == null ? "" : s);
        }
        boolean slim = skin.slim();
        int[] right = SkinTints.arm(skin, o, none, true);
        int[] left = SkinTints.arm(skin, o, none, false);
        Map<Part, ItemStack> parts = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            Limb l = EmoteArt.limb(part, slim);
            int[] tints = switch (part) {
                case HEAD -> SkinTints.head(skin, o);
                case BODY -> SkinTints.body(skin, o, none);
                case ARM_R, FORE_R -> SkinTints.half(l, right);
                case ARM_L, FORE_L -> SkinTints.half(l, left);
                case LEG_R, SHIN_R -> SkinTints.half(l, SkinTints.leg(skin, o, none, true));
                case LEG_L, SHIN_L -> SkinTints.half(l, SkinTints.leg(skin, o, none, false));
            };
            List<Color> colours = new ArrayList<>(tints.length);
            for (int c : tints) {
                colours.add(Color.fromRGB(c));
            }
            ItemStack it = item(EmoteArt.part(part, slim));
            it.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
                    CustomModelData.customModelData().addColors(colours).addStrings(words).build());
            parts.put(part, it);
        }
        ItemStack head = worn.head();
        String type = head == null ? "" : head.getType().name();
        return new Look(slim, parts, worn.skirt(), worn.wings(), head, type.endsWith("_HEAD") || type.endsWith("_SKULL"));
    }

    /** One of ours, in their painted skin. */
    static Look of(Person who) {
        Map<Part, ItemStack> parts = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            parts.put(part, item(EmoteArt.part(part, who)));
        }
        String dress = skirted(who) ? "skirt_" + who.chest().substring(6) : null;
        return new Look(who.slim(), parts, dress != null && names().contains(dress) ? dress : null, null,
                who.head() ? item(who.headModel()) : null, false);
    }

    /** Whether this one wears a wide skirt: she curtsies. */
    static boolean skirted(Person who) {
        return who.chest() != null && who.chest().startsWith("dress_");
    }

    private static Set<String> names;

    private static Set<String> names() {
        if (names == null) {
            names = new HashSet<>(PackModels.modelNames());
        }
        return names;
    }

    static ItemStack item(String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(DressArt.modelId(model)));
        return it;
    }

    /** Which parts of their skin's second layer they show. */
    private static Outer outer(Player p) {
        try {
            SkinParts s = p.getClientOption(ClientOption.SKIN_PARTS);
            return new Outer(s.hasHatsEnabled(), s.hasJacketEnabled(), s.hasRightSleeveEnabled(), s.hasLeftSleeveEnabled(),
                    s.hasRightPantsEnabled(), s.hasLeftPantsEnabled());
        } catch (RuntimeException e) {
            return Outer.ALL;
        }
    }
}
