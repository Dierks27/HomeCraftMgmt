package com.dierks.homecraft.people;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Tells one viewer that a mannequin has another skin than everybody else sees. Bukkit can do that for equipment
 * ({@code sendEquipmentChange}) but not for a skin, so the game's own packet is made here, by name: the server keeps the
 * vanilla skin, and only a viewer with the pack, whose client has the painted one, is sent it.
 *
 * <p>The profile's value is read off a second mannequin that is made but never put in the world. Anything missing or
 * different in a later version throws, and {@link PeopleLooks} then leaves everybody as they are without the pack.
 */
final class SkinPacket {

    private final Method handle;
    private final Object value;
    private final Constructor<?> packet;
    private Method playerHandle;
    private java.lang.reflect.Field connection;
    private Method send;

    /**
     * What to send for {@code profile}.
     *
     * @param like any mannequin in a world
     */
    SkinPacket(Mannequin like, ResolvableProfile profile) throws ReflectiveOperationException {
        Mannequin donor = like.getWorld().createEntity(like.getLocation(), Mannequin.class);
        donor.setProfile(profile);
        handle = donor.getClass().getMethod("getHandle");
        Object entity = handle.invoke(donor);
        Object data = entity.getClass().getMethod("getEntityData").invoke(entity);
        Object found = null;
        for (Object v : values(data)) {
            Object held = v.getClass().getMethod("value").invoke(v);
            if (held != null && held.getClass().getName().contains("ResolvableProfile")) {
                found = v;
            }
        }
        if (found == null) {
            throw new NoSuchFieldException("a mannequin's profile");
        }
        value = found;
        packet = Class.forName("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket", true,
                entity.getClass().getClassLoader()).getConstructor(int.class, List.class);
    }

    /** Every value the donor has: Paper's own way, or else the game's (a profile that was set is one that isn't the default). */
    private static List<?> values(Object data) throws ReflectiveOperationException {
        Method all;
        try {
            all = data.getClass().getMethod("packAll");
        } catch (NoSuchMethodException e) {
            all = data.getClass().getMethod("getNonDefaultValues");
        }
        return all.invoke(data) instanceof List<?> l ? l : List.of();
    }

    /** Tell {@code viewer} that the entity of this number has the skin. The connection takes a packet from any thread. */
    synchronized void send(Player viewer, int entity) throws ReflectiveOperationException {
        if (send == null) {
            playerHandle = viewer.getClass().getMethod("getHandle");
            Object player = playerHandle.invoke(viewer);
            connection = player.getClass().getField("connection");
            for (Method m : connection.getType().getMethods()) {
                if (m.getName().equals("send") && m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isAssignableFrom(packet.getDeclaringClass())) {
                    send = m;
                }
            }
            if (send == null) {
                throw new NoSuchMethodException("send(packet)");
            }
        }
        send.invoke(connection.get(playerHandle.invoke(viewer)), packet.newInstance(entity, List.of(value)));
    }
}
