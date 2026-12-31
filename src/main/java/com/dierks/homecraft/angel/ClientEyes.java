package com.dierks.homecraft.angel;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The two packets of {@link AwayCamera}, made by name because Bukkit has neither for somebody who isn't a spectator: "look
 * through this entity", and the byte of an entity's flags with the "invisible" one set, about the player to the player alone,
 * so that their own hand isn't in the picture. Only their own client ever hears it; the server's player stays as they are.
 * (An emote's figure stands in somebody's place the same way, for each viewer alone: {@link #seen}.)
 */
public final class ClientEyes implements AwayCamera.Client<Entity> {

    private static final String GAME = "net.minecraft.network.protocol.game.";
    private static final byte UNSEEN = 0x20;

    private Method handle;
    private Field connection;
    private Method send;
    private Constructor<?> camera;
    private Constructor<?> data;
    private Constructor<?> value;
    private Object bytes;

    @Override
    public boolean here(UUID player) {
        Player p = Bukkit.getPlayer(player);
        return p != null && p.isOnline() && p.getGameMode() != GameMode.SPECTATOR;
    }

    /** Everything is looked up before anything is sent, so a server that is different is found out at once. */
    private void find(Player p) throws ReflectiveOperationException {
        if (value != null) {
            return;
        }
        ClassLoader game = p.getClass().getClassLoader();
        handle = p.getClass().getMethod("getHandle");
        Object player = handle.invoke(p);
        connection = player.getClass().getField("connection");
        Class<?> look = Class.forName(GAME + "ClientboundSetCameraPacket", true, game);
        for (Constructor<?> c : look.getConstructors()) {
            if (c.getParameterCount() == 1 && c.getParameterTypes()[0].isInstance(player)) {
                camera = c;
            }
        }
        for (Method m : connection.getType().getMethods()) {
            if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(look)) {
                send = m;
            }
        }
        if (camera == null || send == null) {
            throw new NoSuchMethodException("the camera packet");
        }
        data = Class.forName(GAME + "ClientboundSetEntityDataPacket", true, game).getConstructor(int.class, List.class);
        bytes = Class.forName("net.minecraft.network.syncher.EntityDataSerializers", true, game).getField("BYTE").get(null);
        value = Class.forName("net.minecraft.network.syncher.SynchedEntityData$DataValue", true, game).getConstructors()[0];
    }

    private void send(Player p, Object packet) throws ReflectiveOperationException {
        send.invoke(connection.get(handle.invoke(p)), packet);
    }

    @Override
    public void look(UUID player, Entity through) throws ReflectiveOperationException {
        Player p = Bukkit.getPlayer(player);
        if (p == null) {
            return;
        }
        find(p);
        Entity e = through == null ? p : through;
        send(p, camera.newInstance(e.getClass().getMethod("getHandle").invoke(e)));
    }

    @Override
    public void hand(UUID player, boolean shown) throws ReflectiveOperationException {
        Player p = Bukkit.getPlayer(player);
        if (p == null) {
            return;
        }
        seen(p, p, shown);
        // what they hold is drawn without the hand as well. Their client alone is told that it is empty, and then all of it
        // again; a creative client would make it real, so there it stays in the picture
        if (shown) {
            p.updateInventory();
        } else if (p.getGameMode() != GameMode.CREATIVE) {
            ItemStack none = new ItemStack(Material.AIR);
            p.sendEquipmentChange(p, Map.of(EquipmentSlot.HAND, none, EquipmentSlot.OFF_HAND, none));
        }
    }

    /** Tell {@code viewer} alone that {@code who} is invisible, or as they really are. */
    public void seen(Player viewer, Entity who, boolean shown) throws ReflectiveOperationException {
        find(viewer);
        byte flags = flags(who.getClass().getMethod("getHandle").invoke(who));
        Object told = value.newInstance(0, bytes, shown ? flags : (byte) (flags | UNSEEN));
        send(viewer, data.newInstance(who.getEntityId(), List.of(told)));
    }

    /** An entity's own flags now (on fire, sneaking, ...): the first of what the server tells about any entity. */
    private static byte flags(Object entity) throws ReflectiveOperationException {
        Object all = entity.getClass().getMethod("getEntityData").invoke(entity);
        Method values;
        try {
            values = all.getClass().getMethod("packAll");
        } catch (NoSuchMethodException e) {
            values = all.getClass().getMethod("getNonDefaultValues");
        }
        if (values.invoke(all) instanceof List<?> l) {
            for (Object v : l) {
                if ((int) v.getClass().getMethod("id").invoke(v) == 0
                        && v.getClass().getMethod("value").invoke(v) instanceof Byte b) {
                    return b;
                }
            }
        }
        return 0; // none set
    }

    @Override
    public void remove(Entity camera) {
        camera.remove();
    }
}
