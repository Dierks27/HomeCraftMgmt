package com.dierks.homecraft.courier;

import com.dierks.homecraft.HomeCraftManagement;
import com.dierks.homecraft.courier.BuildingTemplate.BiomeGroup;
import com.dierks.homecraft.people.People;
import com.dierks.homecraft.people.PeopleLooks;
import com.dierks.homecraft.people.Person;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.profile.PlayerTextures;

import java.util.Locale;

/**
 * How whoever waits for a parcel looks: a person dressed for the country, one for each {@link BiomeGroup}. Without the pack a
 * skin every client has, in dyed leather; with it somebody of HCM's own ({@code people.CastlePeople#CUSTOMERS}).
 *
 * <p>They are saved with their chunk like the villager they once were, so who they are is written on them, and {@link #look}
 * is asked again and again: after a restart, or when their chunk is back, nobody has put their look on yet.
 */
final class Customer {

    /** On the figure: whose look it has ({@code hcm_person:door_taiga}). */
    private static final String TAG = "hcm_person:";

    /** One country's plain clothes: a default skin's name, the colours of hat, coat and trousers, and what is in the hand: the trade. */
    record Plain(String face, int hat, int coat, int trousers, Material hand) {
    }

    private Customer() {
    }

    /** The person of this country, by {@code people.People}'s name. */
    static String id(BiomeGroup group) {
        return "door_" + group.name().toLowerCase(Locale.ROOT);
    }

    static Plain plain(BiomeGroup group) {
        return switch (group) {
            case DESERT -> new Plain("wide/steve", 0xF0DDB4, 0xE8D2A4, 0xD8BE8A, Material.SADDLE);
            case SAVANNA -> new Plain("slim/ari", 0xF2A32C, 0xD8402E, 0xF2A32C, Material.WHITE_WOOL);
            case TAIGA -> new Plain("wide/steve", 0x3F6E35, 0x4F7A3A, 0x6B4528, Material.BOW);
            case SNOWY -> new Plain("slim/alex", 0xF5F2EC, 0x3F7FC0, 0x55405E, Material.LANTERN);
            case PLAINS -> new Plain("slim/alex", 0xE8C66E, 0xD8574A, 0x7FA552, Material.CARROT);
        };
    }

    /** Dress a new figure, before it is in the world: plainly, for everybody. */
    static void dress(Mannequin m, BiomeGroup group) {
        Plain p = plain(group);
        m.setProfile(ResolvableProfile.resolvableProfile().skinPatch(s -> s.body(Key.key("minecraft", "entity/player/" + p.face))
                .model(p.face.startsWith("wide/") ? PlayerTextures.SkinModel.CLASSIC : PlayerTextures.SkinModel.SLIM)).build());
        m.setDescription(Component.empty());
        m.getEquipment().setItem(EquipmentSlot.HEAD, leather(Material.LEATHER_HELMET, p.hat), true);
        m.getEquipment().setItem(EquipmentSlot.CHEST, leather(Material.LEATHER_CHESTPLATE, p.coat), true);
        m.getEquipment().setItem(EquipmentSlot.LEGS, leather(Material.LEATHER_LEGGINGS, p.trousers), true);
        m.getEquipment().setItem(EquipmentSlot.FEET, leather(Material.LEATHER_BOOTS, 0x6B4528), true);
        m.getEquipment().setItem(EquipmentSlot.HAND, new ItemStack(p.hand), true);
        m.addScoreboardTag(TAG + id(group));
    }

    private static ItemStack leather(Material what, int rgb) {
        ItemStack it = new ItemStack(what);
        it.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(Color.fromRGB(rgb)));
        return it;
    }

    /** Their own look, to whoever has the pack; nothing when they have it already. */
    static void look(HomeCraftManagement plugin, Mannequin m) {
        PeopleLooks looks = plugin.people();
        if (looks == null || looks.has(m.getUniqueId())) {
            return;
        }
        for (String tag : m.getScoreboardTags()) {
            Person who = tag.startsWith(TAG) ? People.get(tag.substring(TAG.length())) : null;
            if (who != null) {
                for (Entity old : m.getPassengers()) { // nothing rides on them but what is put there now
                    old.remove();
                }
                looks.wear(m, who, e -> { });
                return;
            }
        }
    }
}
